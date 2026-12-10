import test from "node:test";
import assert from "node:assert/strict";
import { normalizeCatalog, summarize, playback, safeVideo, handleRequest } from "./ramitv-worker-candidate.js";

const sample = {
  "1": [
    { url: "https://archive.org/download/demo/video.mp4", type: "mp4", duration: 120, title: "sample" },
    { url: "https://archive.org/download/demo/second.mp4", type: "mp4", duration: 180 }
  ],
  "_meta": { "1": { name: "قناة تجريبية", enabled: true, published: true, adminActivated: true, adminActivationProof: "admin-toggle-v1", logoUrl: null } }
};

const testEnv = () => ({
  ADMIN_PIN: "123456",
  ADMIN_SESSION_SECRET: "unit-test-session-secret-with-more-than-32-bytes",
  ADMIN_LOGIN_LIMITER: { limit: async () => ({ success: true }) },
  GITHUB_TOKEN: "unit-test-github-token"
});
async function login(env) {
  const response = await handleRequest(new Request("https://worker.test/admin/session", {
    method: "POST",
    headers: { "content-type": "application/json" },
    body: JSON.stringify({ pin: "123456" })
  }), env);
  assert.equal(response.status, 200);
  const body = await response.json();
  assert.equal(body.success, true);
  return body.token;
}

test("catalog reads bypass Cloudflare fetch caching to guarantee read-after-write consistency", async () => {
  const originalFetch = globalThis.fetch;
  let capturedInit = null;
  globalThis.fetch = async (input, init = {}) => {
    if (String(input).startsWith("https://gist.githubusercontent.com/")) {
      capturedInit = init;
      return new Response(JSON.stringify(sample), { status: 200, headers: { "content-type": "application/json" } });
    }
    throw new Error("Unexpected fetch: " + String(input));
  };
  try {
    const response = await handleRequest(new Request("https://worker.test/api/channels"), {});
    assert.equal(response.status, 200);
    assert.equal(response.headers.get("cache-control"), "no-store",
      "the mutable public channel list must never be cached by browsers or the CDN");
    assert.equal(capturedInit?.cf?.cacheTtl, 0);
    assert.equal(capturedInit?.cache, undefined, "do not combine Request cache: no-store with Cloudflare cacheTtl: 0");
    assert.equal(capturedInit?.headers?.["cache-control"], "no-cache, no-store");
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test("viewer catalogue bypasses per-PoP caches so publish and hide changes propagate", async () => {
  const originalFetch = globalThis.fetch;
  const requested = [];
  let gist = JSON.parse(JSON.stringify(sample));
  globalThis.fetch = async (input, init = {}) => {
    const address = String(input);
    if (address.startsWith("https://gist.githubusercontent.com/")) {
      requested.push({ address, init });
      return new Response(JSON.stringify(gist), { status: 200, headers: { "content-type": "application/json" } });
    }
    if (address === "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e" && (!init.method || init.method === "GET")) {
      return new Response(JSON.stringify({ files: { "tv.json": { content: JSON.stringify(gist) } } }), { status: 200 });
    }
    if (address === "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e" && init.method === "PATCH") {
      gist = JSON.parse(JSON.parse(init.body).files["tv.json"].content);
      return new Response("{}", { status: 200 });
    }
    throw new Error("Unexpected fetch: " + address);
  };
  try {
    const publicList = () => handleRequest(new Request("https://worker.test/api/channels"), {});
    let response = await publicList();
    assert.equal(response.status, 200);
    assert.equal((await response.json()).channels.length, 1);
    gist._meta["1"] = { ...gist._meta["1"], adminActivationProof: null, published: false };
    response = await publicList();
    assert.equal(response.status, 200);
    assert.equal((await response.json()).channels.length, 0, "a hide must not be masked by a stale edge cache");
    gist._meta["1"] = { ...gist._meta["1"], adminActivationProof: "admin-toggle-v1", published: true };
    response = await publicList();
    assert.equal(response.status, 200);
    assert.equal((await response.json()).channels.length, 1, "a publish must appear on the next uncached read");
    assert.equal(requested.length, 3, "every public catalogue request must reach the shared source");
    assert.notEqual(requested[0].address, requested[1].address, "each read must use a unique cache key");
    assert.equal(requested[0].init.cf.cacheTtl, 0);
    assert.equal(requested[0].init.cf.cacheEverything, false);
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test("normalizes the existing numeric-key Gist format and keeps metadata", () => {
  const catalog = normalizeCatalog(sample);
  assert.equal(catalog["1"].length, 2);
  assert.equal(catalog._meta["1"].name, "قناة تجريبية");
});

test("preserves unknown legacy fields and supports channel IDs above 20 without provisioning phantom slots", () => {
  const legacy = { url: "https://archive.org/a.mp4", duration: 2, type: "mp4" };
  const catalog = normalizeCatalog({ "1": [], "21": [legacy], "1000": [], "legacy_note": { keep: true } });
  assert.deepEqual(catalog["21"], [legacy]);
  assert.ok(Array.isArray(catalog["1000"]));
  assert.equal(["1", "21", "1000"].filter(key => Array.isArray(catalog[key])).length, 3);
  assert.deepEqual(catalog.legacy_note, { keep: true });
});

test("does not publish a channel merely because it has videos when no enable flag is set", () => {
  const catalog = normalizeCatalog({
    "1": sample["1"],
    "_meta": { "1": { name: "Unpublished channel" } }
  });
  assert.equal(catalog._meta["1"].published, false);
  assert.equal(summarize(catalog).channels.length, 0);
});

test("legacy enabled flags do not publish channels without an explicit published=true", () => {
  const catalog = normalizeCatalog({
    "1": sample["1"],
    "2": [],
    "_meta": {
      "1": { name: "RAMI TV 1", enabled: true },
      "2": { name: "Empty channel", enabled: true }
    }
  });
  assert.equal(catalog._meta["1"].published, false);
  assert.equal(catalog._meta["1"].enabled, false);
  assert.equal(summarize(catalog).channels.length, 0);
});

test("legacy channel-object enabled flags stay hidden until explicitly published", () => {
  const catalog = normalizeCatalog({
    "1": {
      name: "Legacy object channel",
      enabled: true,
      videos: sample["1"]
    }
  });
  assert.equal(catalog._meta["1"].name, "Legacy object channel");
  assert.equal(catalog._meta["1"].published, false);
  assert.equal(summarize(catalog).channels.length, 0);
});

test("a legacy published=true channel without the explicit admin marker remains hidden", () => {
  const catalog = normalizeCatalog({
    "1": sample["1"],
    "_meta": {
      "1": { name: "Legacy auto published", enabled: true, published: true }
    }
  });
  assert.equal(catalog._meta["1"].adminActivated, false);
  assert.equal(catalog._meta["1"].published, false);
  assert.equal(summarize(catalog).channels.length, 0);
});

test("an explicit published=false overrides a legacy enabled=true flag", () => {
  const catalog = normalizeCatalog({
    "1": sample["1"],
    "_meta": { "1": { name: "Explicitly hidden", enabled: true, published: false } }
  });
  assert.equal(catalog._meta["1"].published, false);
  assert.equal(summarize(catalog).channels.length, 0);
});

test("summarizes active shared channels in the existing array response shape", () => {
  const result = summarize(normalizeCatalog(sample));
  assert.equal(result.channels.length, 1);
  assert.equal(result.channels[0].channel, "1");
  assert.equal(result.channels[0].videoCount, 2);
  assert.equal(result.channels[0].totalDuration, 300);
});

test("viewer playback endpoint hides a channel until admin explicitly publishes it", async () => {
  const originalFetch = globalThis.fetch;
  const hiddenCatalog = {
    "1": sample["1"],
    "_meta": { "1": { name: "Hidden", enabled: false } }
  };
  globalThis.fetch = async input => {
    assert.ok(String(input).startsWith("https://gist.githubusercontent.com/"));
    return new Response(JSON.stringify(hiddenCatalog), {
      status: 200,
      headers: { "content-type": "application/json" }
    });
  };
  try {
    const response = await handleRequest(new Request("https://worker.test/api/channel/1"), {});
    assert.equal(response.status, 404);
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test("keeps the playback fields consumed by the Android client", () => {
  const result = playback(normalizeCatalog(sample), "1", 301_000);
  for (const field of ["success", "channel", "videos", "itemIndex", "offsetSeconds", "serverTimeMs", "syncEpochSeconds", "nextItemIndex"]) {
    assert.ok(Object.hasOwn(result, field), "missing " + field);
  }
  assert.equal(result.videos.length, 2);
  assert.ok(result.itemIndex >= 0 && result.itemIndex < 2);
});

test("rejects non-Archive hosts and unsupported protocols", () => {
  assert.throws(() => safeVideo({ url: "https://example.com/file.mp4", duration: 10 }));
  assert.throws(() => safeVideo({ url: "http://archive.org/file.mp4", duration: 10 }));
});

test("accepts both direct Archive MP4/HLS links and the stable VCDN HLS link", () => {
  assert.equal(safeVideo({
    url: "https://archive.org/download/demo/movie.mp4",
    duration: 60
  }).type, "mp4");
  assert.equal(safeVideo({
    url: "https://archive.org/download/demo/live.m3u8",
    duration: 60
  }).type, "hls");
  assert.equal(safeVideo({
    url: "https://ramitv.taimd359.workers.dev/vcdn/play/15870cbf-2629-4eb5-b054-efbd6ed75f92",
    duration: 60
  }).type, "hls");
});


test("VCDN stable playback resolves a fresh signed HLS URL through a no-cache redirect", async () => {
  const originalFetch = globalThis.fetch;
  const videoId = "15870cbf-2629-4eb5-b054-efbd6ed75f92";
  const signedUrl = "https://cdn.vcdn.me/stream/" + videoId + "/providers/provider/master.m3u8?token=temporary";
  let requestedUrl = null;
  let cacheOptions = null;
  globalThis.fetch = async (input, init = {}) => {
    requestedUrl = String(input);
    cacheOptions = init.cf;
    return new Response(JSON.stringify({ streamUrl: signedUrl }), {
      status: 200,
      headers: { "content-type": "application/json" }
    });
  };
  try {
    const response = await handleRequest(new Request("https://worker.test/vcdn/play/" + videoId), {});
    assert.equal(requestedUrl, "https://embed.vcdn.me/api/bff/player-config/" + videoId);
    assert.equal(cacheOptions.cacheTtl, 0);
    assert.equal(response.status, 302);
    assert.equal(response.headers.get("location"), signedUrl);
    assert.match(response.headers.get("cache-control"), /no-store/);
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test("VCDN stable playback rejects a stream URL outside the approved CDN path", async () => {
  const originalFetch = globalThis.fetch;
  globalThis.fetch = async () => new Response(JSON.stringify({
    streamUrl: "https://evil.example/stream/15870cbf-2629-4eb5-b054-efbd6ed75f92/master.m3u8"
  }), { status: 200, headers: { "content-type": "application/json" } });
  try {
    const response = await handleRequest(
      new Request("https://worker.test/vcdn/play/15870cbf-2629-4eb5-b054-efbd6ed75f92"),
      {}
    );
    assert.equal(response.status, 502);
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test("VCDN lookup requires the Worker secret and never exposes it", async () => {
  const response = await handleRequest(
    new Request("https://worker.test/vcdn/video/15870cbf-2629-4eb5-b054-efbd6ed75f92"),
    {}
  );
  assert.equal(response.status, 503);
  assert.equal((await response.json()).error, "VCDN_API_KEY secret is not configured");
});

test("VCDN lookup returns the provider HLS URL using the secret server-side", async () => {
  const originalFetch = globalThis.fetch;
  let requestHeaders;
  globalThis.fetch = async (input, init = {}) => {
    assert.equal(String(input), "https://cdn.vcdn.me/api/v1/videos/15870cbf-2629-4eb5-b054-efbd6ed75f92");
    requestHeaders = new Headers(init.headers);
    return new Response(JSON.stringify({
      id: "15870cbf-2629-4eb5-b054-efbd6ed75f92",
      status: "ready",
      playback_url: "https://stream.vcdn.me/demo/master.m3u8",
      embed_url: "https://embed.vcdn.me/embed/demo"
    }), { status: 200, headers: { "content-type": "application/json" } });
  };
  try {
    const response = await handleRequest(
      new Request("https://worker.test/vcdn/video/15870cbf-2629-4eb5-b054-efbd6ed75f92"),
      { VCDN_API_KEY: "unit-test-vcdn-secret" }
    );
    assert.equal(response.status, 200);
    assert.equal(requestHeaders.get("X-API-Key"), "unit-test-vcdn-secret");
    const body = await response.json();
    assert.equal(body.playbackUrl, "https://stream.vcdn.me/demo/master.m3u8");
    assert.equal(JSON.stringify(body).includes("unit-test-vcdn-secret"), false);
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test("VCDN lookup rejects a successful API response without a direct playback URL", async () => {
  const originalFetch = globalThis.fetch;
  globalThis.fetch = async () => new Response(JSON.stringify({
    id: "15870cbf-2629-4eb5-b054-efbd6ed75f92",
    status: "ready",
    embed_url: "https://embed.vcdn.me/embed/demo"
  }), { status: 200, headers: { "content-type": "application/json" } });
  try {
    const response = await handleRequest(
      new Request("https://worker.test/vcdn/video/15870cbf-2629-4eb5-b054-efbd6ed75f92"),
      { VCDN_API_KEY: "unit-test-vcdn-secret" }
    );
    assert.equal(response.status, 422);
    const body = await response.json();
    assert.equal(body.success, false);
    assert.equal(body.error.includes("direct HLS"), true);
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test("PIN login creates a signed short-lived session without returning the PIN", async () => {
  const env = testEnv();
  const token = await login(env);
  assert.ok(token.length >= 40);
  assert.equal(token.includes("123456"), false);
  const parts = token.split(".");
  assert.equal(parts.length, 2);
  assert.ok(parts.every(part => /^[A-Za-z0-9_-]+$/.test(part)));
});

test("PIN login rejects an incorrect PIN and applies the Worker rate limit", async () => {
  const env = testEnv();
  const wrongPin = await handleRequest(new Request("https://worker.test/admin/session", {
    method: "POST",
    headers: { "content-type": "application/json" },
    body: JSON.stringify({ pin: "000000" })
  }), env);
  assert.equal(wrongPin.status, 401);

  env.ADMIN_LOGIN_LIMITER = { limit: async () => ({ success: false }) };
  const limited = await handleRequest(new Request("https://worker.test/admin/session", {
    method: "POST",
    headers: { "content-type": "application/json" },
    body: JSON.stringify({ pin: "123456" })
  }), env);
  assert.equal(limited.status, 429);
  assert.equal(limited.headers.get("retry-after"), "60");
});

test("PIN login fails closed when the Worker session secrets are missing", async () => {
  const env = testEnv();
  delete env.ADMIN_PIN;
  const response = await handleRequest(new Request("https://worker.test/admin/session", {
    method: "POST",
    headers: { "content-type": "application/json" },
    body: JSON.stringify({ pin: "123456" })
  }), env);
  assert.equal(response.status, 503);
});

test("admin endpoints reject unauthenticated requests before reading the Gist", async () => {
  const response = await handleRequest(
    new Request("https://worker.test/admin/channel/1", { method: "POST", body: "{}" }),
    testEnv()
  );
  assert.equal(response.status, 401);
  const body = await response.json();
  assert.equal(body.success, false);
});


test("the legacy ADMIN_TOKEN is never accepted directly as an admin bearer token", async () => {
  const env = testEnv();
  env.ADMIN_TOKEN = "legacy-admin-token-that-is-long-enough";
  const response = await handleRequest(new Request("https://worker.test/admin/catalog", {
    method: "GET",
    headers: { authorization: "Bearer " + env.ADMIN_TOKEN }
  }), env);
  assert.equal(response.status, 401);
});

test("tampered signed admin sessions are rejected before any catalog access", async () => {
  const env = testEnv();
  const token = await login(env);
  const [payloadPart, signaturePart] = token.split(".");
  const replacement = signaturePart.startsWith("A") ? "B" : "A";
  const tampered = payloadPart + "." + replacement + signaturePart.slice(1);
  const response = await handleRequest(new Request("https://worker.test/admin/catalog", {
    method: "GET",
    headers: { authorization: "Bearer " + tampered }
  }), env);
  assert.equal(response.status, 401);
});

test("authenticated admin CRUD writes only through the mocked Gist API", async () => {
  const originalFetch = globalThis.fetch;
  const writes = [];
  let gist = { "1": sample["1"], "_meta": { ...sample._meta } };
  gist._meta["1"] = {
    ...(gist._meta["1"] || {}),
    logoUrl: "https://ramitv.taimd359.workers.dev/logo/1",
    schedule: [
      { videoIndex: 1, startTime: "10:00", weekdays: [0, 1] },
      { videoIndex: 2, startTime: "12:00", weekdays: [2, 3] }
    ]
  };
  globalThis.fetch = async (input, init = {}) => {
    const address = String(input);
    if (address.startsWith("https://gist.githubusercontent.com/")) {
      return new Response(JSON.stringify(gist), { status: 200, headers: { "content-type": "application/json" } });
    }
    if (address === "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e" && (!init.method || init.method === "GET")) {
      return new Response(JSON.stringify({ files: { "tv.json": { content: JSON.stringify(gist) } } }), { status: 200, headers: { "content-type": "application/json" } });
    }
    if (address === "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e" && init.method === "PATCH") {
      const payload = JSON.parse(init.body);
      gist = JSON.parse(payload.files["tv.json"].content);
      writes.push({ authorization: new Headers(init.headers).get("authorization"), gist, files: payload.files });
      return new Response("{}", { status: 200 });
    }
    throw new Error("Unexpected test fetch: " + address);
  };
  const env = testEnv();
  const token = await login(env);
  const call = async (path, method, body = {}) => handleRequest(
    new Request("https://worker.test" + path, {
      method,
      headers: { authorization: `Bearer ${token}`, "content-type": "application/json" },
      body: method === "GET" || method === "HEAD" || method === "DELETE" ? undefined : JSON.stringify(body)
    }),
    env
  );
  try {
    let response = await call("/admin/channel/1", "GET");
    assert.equal(response.status, 200);
    let channelBody = await response.json();
    assert.equal(channelBody.videoCount, 2);
    assert.equal(channelBody.videos[0].url, sample["1"][0].url);

    response = await call("/admin/channel/1", "PATCH", { logoUrl: null });
    assert.equal(response.status, 200);
    assert.equal(gist._meta["1"].logoUrl, null);
    assert.equal(writes.at(-1).files["logo-1.json"], null, "clearing an uploaded logo must remove its stored Gist file");

    response = await call("/admin/channel/1", "POST", {
      action: "append",
      video: { url: "https://archive.org/download/demo/third.mp4", duration: 30, type: "mp4" }
    });
    assert.equal(response.status, 200);
    assert.equal(gist["1"].length, 3);

    // Retrying the same app request must not create a duplicate video.
    response = await call("/admin/channel/1", "POST", {
      action: "append",
      video: { url: "https://archive.org/download/demo/third.mp4", duration: 30, type: "mp4" }
    });
    assert.equal(response.status, 200);
    assert.equal((await response.json()).alreadyExists, true);
    assert.equal(gist["1"].length, 3);

    response = await call("/admin/channel/1/videos/0", "PATCH", { title: "edited title" });
    assert.equal(response.status, 200);
    assert.equal(gist["1"][0].title, "edited title");

    response = await call("/admin/channel/1/videos/reorder", "POST", { order: [2, 0, 1] });
    assert.equal(response.status, 200);
    assert.equal(gist["1"][0].url, "https://archive.org/download/demo/third.mp4");
    assert.deepEqual(gist._meta["1"].schedule.map(slot => slot.videoIndex), [2, 0]);
    response = await call("/admin/channel/1/videos/reorder", "POST", { order: [0, 0, 1] });
    assert.equal(response.status, 400);

    response = await call("/admin/channel/1/videos/2", "DELETE");
    assert.equal(response.status, 200);
    assert.equal(gist["1"].length, 2);
    assert.deepEqual(gist._meta["1"].schedule.map(slot => slot.videoIndex), [0],
      "deleting a scheduled video removes its slot and preserves later video references");

    response = await call("/admin/channels", "POST", { channel: 2, name: "New channel" });
    assert.equal(response.status, 200);
    response = await call("/admin/channel/2", "PATCH", { name: "New channel" });
    assert.equal(response.status, 200);
    assert.equal(gist._meta["2"].name, "New channel");
    assert.equal(gist._meta["2"].published, false);

    response = await call("/admin/channel/2", "POST", { action: "setEnabled", enabled: true });
    assert.equal(response.status, 409, "an empty channel must never report successful publication");
    assert.equal(gist._meta["2"].published, false);
    gist["2"].push({ url: "https://archive.org/download/demo/channel2.mp4", duration: 15, type: "mp4" });

    response = await call("/admin/channel/2", "POST", { action: "setEnabled", enabled: true });
    assert.equal(response.status, 200);
    const enabledBody = await response.json();
    assert.equal(enabledBody.viewerVisible, true);
    assert.equal(gist._meta["2"].published, true);
    assert.equal(gist._meta["2"].adminActivated, true);
    response = await handleRequest(new Request("https://worker.test/api/channels"), env);
    assert.equal(response.status, 200);
    const publicBody = await response.json();
    assert.equal(publicBody.channels.some(item => item.channel === "2"), true,
      "a channel must appear in the public viewer list immediately after enabling");

    response = await call("/admin/channel/2", "POST", { action: "setEnabled", enabled: false });
    assert.equal(response.status, 200);
    assert.equal(gist._meta["2"].published, false);
    assert.equal(gist._meta["2"].adminActivated, false);
    assert.equal(gist._meta["2"].adminActivationProof, null);
    assert.equal(gist["2"].length, 1, "hiding a channel must preserve its videos");

    response = await call("/admin/channels", "POST", { channel: 2, name: "Duplicate channel" });
    assert.equal(response.status, 409);

    response = await call("/admin/channel/2", "DELETE");
    assert.equal(response.status, 405);
    assert.equal(gist["2"].length, 1, "closing a channel slot must not erase its playlist");
    assert.equal(writes.length, 9);
    assert.ok(writes.every(write => write.authorization === "Bearer unit-test-github-token"));
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test("admin append accepts UTF-8 BOM and surrounding whitespace in JSON requests", async () => {
  const originalFetch = globalThis.fetch;
  let gist = { "1": [] };
  globalThis.fetch = async (input, init = {}) => {
    const address = String(input);
    if (address.startsWith("https://gist.githubusercontent.com/")) {
      return new Response(JSON.stringify(gist), { status: 200, headers: { "content-type": "application/json" } });
    }
    if (address === "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e" && (!init.method || init.method === "GET")) {
      return new Response(JSON.stringify({ files: { "tv.json": { content: JSON.stringify(gist) } } }), { status: 200, headers: { "content-type": "application/json" } });
    }
    if (address === "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e" && init.method === "PATCH") {
      gist = JSON.parse(JSON.parse(init.body).files["tv.json"].content);
      return new Response("{}", { status: 200 });
    }
    throw new Error("Unexpected test fetch: " + address);
  };
  try {
    const env = testEnv();
    const token = await login(env);
    const response = await handleRequest(new Request("https://worker.test/admin/channel/1", {
      method: "POST",
      headers: { authorization: `Bearer ${token}`, "content-type": "application/json; charset=utf-8" },
      body: "\uFEFF  " + JSON.stringify({
        action: "append",
        video: { url: "https://archive.org/download/demo/bom.mp4", duration: 30, type: "mp4" }
      }) + "  "
    }), env);
    assert.equal(response.status, 200);
    assert.equal(gist["1"].length, 1);
    assert.equal(gist["1"][0].url, "https://archive.org/download/demo/bom.mp4");
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test("admin catalog initialization creates 20 ready slots and preserves all prior channel data", async () => {
  const originalFetch = globalThis.fetch;
  const existingVideo = { url: "https://archive.org/download/demo/kept.mp4", type: "mp4", duration: 90 };
  let gist = { "1": [existingVideo], "_meta": { "1": { name: "Existing One", enabled: true, customFlag: "keep" } }, "legacy_note": "preserve me" };
  let writes = 0;
  globalThis.fetch = async (input, init = {}) => {
    const address = String(input);
    if (address.startsWith("https://gist.githubusercontent.com/")) {
      return new Response(JSON.stringify(gist), { status: 200, headers: { "content-type": "application/json" } });
    }
    if (address === "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e" && (!init.method || init.method === "GET")) {
      return new Response(JSON.stringify({ files: { "tv.json": { content: JSON.stringify(gist) } } }), { status: 200, headers: { "content-type": "application/json" } });
    }
    if (address === "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e" && init.method === "PATCH") {
      gist = JSON.parse(JSON.parse(init.body).files["tv.json"].content);
      writes++;
      return new Response("{}", { status: 200 });
    }
    throw new Error("Unexpected test fetch: " + address);
  };
  const env = testEnv();
  const token = await login(env);
  const call = (path, method) => handleRequest(new Request("https://worker.test" + path, {
    method,
    headers: { authorization: `Bearer ${token}`, "content-type": "application/json" },
    body: method === "GET" ? undefined : "{}"
  }), env);
  try {
    let response = await call("/admin/catalog", "GET");
    assert.equal(response.status, 200);
    let body = await response.json();
    assert.equal(body.channelCount, 1);
    assert.deepEqual(body.channels.map(item => item.channel), ["1"]);
    assert.ok(body.channels.every(item => item.ready));
    assert.equal(body.channels.find(item => item.channel === "1").videoCount, 1);

    response = await call("/admin/catalog/initialize", "POST");
    assert.equal(response.status, 200);
    body = await response.json();
    assert.equal(body.initialized, true);
    assert.equal(body.preservedExistingContent, true);
    assert.equal(body.channels.length, 20);
    assert.equal(gist["1"].length, 1);
    assert.equal(gist["1"][0].url, existingVideo.url);
    assert.equal(gist.legacy_note, "preserve me");
    assert.equal(gist._meta["1"].name, "Existing One");
    assert.equal(gist._meta["1"].customFlag, "keep");
    assert.equal(writes, 1);
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test("admin catalog initialization accepts a genuinely empty POST body", async () => {
  const originalFetch = globalThis.fetch;
  const existingVideo = { url: "https://archive.org/download/demo/kept.mp4", type: "mp4", duration: 90 };
  let gist = { "1": [existingVideo] };
  let writes = 0;
  globalThis.fetch = async (input, init = {}) => {
    const address = String(input);
    if (address.startsWith("https://gist.githubusercontent.com/")) {
      return new Response(JSON.stringify(gist), { status: 200, headers: { "content-type": "application/json" } });
    }
    if (address === "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e" && (!init.method || init.method === "GET")) {
      return new Response(JSON.stringify({ files: { "tv.json": { content: JSON.stringify(gist) } } }), { status: 200, headers: { "content-type": "application/json" } });
    }
    if (address === "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e" && init.method === "PATCH") {
      gist = JSON.parse(JSON.parse(init.body).files["tv.json"].content);
      writes++;
      return new Response("{}", { status: 200 });
    }
    throw new Error("Unexpected test fetch: " + address);
  };
  try {
    const env = testEnv();
    const token = await login(env);
    const response = await handleRequest(new Request("https://worker.test/admin/catalog/initialize", {
      method: "POST",
      headers: { authorization: `Bearer ${token}` }
    }), env);
    assert.equal(response.status, 200);
    const body = await response.json();
    assert.equal(body.channelCount, 20);
    assert.equal(body.channels[0].channel, "1");
    assert.equal(body.channels[19].channel, "20");
    assert.equal(body.preservedExistingContent, true);
    assert.equal(gist["1"][0].url, existingVideo.url);
    assert.equal(writes, 1);
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test("admin catalog initialization refuses to write when Gist cannot be read", async () => {
  const originalFetch = globalThis.fetch;
  let writes = 0;
  globalThis.fetch = async (input, init = {}) => {
    if (String(input) === "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e" && (!init.method || init.method === "GET")) {
      return new Response("not found", { status: 404 });
    }
    if (String(input) === "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e" && init.method === "PATCH") {
      writes++;
      return new Response("{}", { status: 200 });
    }
    throw new Error("Unexpected test fetch");
  };
  try {
    const env = testEnv();
    const token = await login(env);
    const response = await handleRequest(new Request("https://worker.test/admin/catalog/initialize", {
      method: "POST",
      headers: { authorization: `Bearer ${token}`, "content-type": "application/json" },
      body: "{}"
    }), env);
    assert.equal(response.status, 400);
    assert.equal(writes, 0);
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test("round-trips legacy channel objects and extended video fields without dropping metadata", () => {
  const legacy = {
    "1": {
      name: "Legacy channel title",
      logo: "https://archive.org/logo.png",
      videos: [{
        url: "https://archive.org/download/demo/extended.mp4",
        type: "mp4",
        duration: 42,
        title: "Extended",
        poster: "https://archive.org/poster.jpg",
        schedule: { weekdays: [1, 3], start: "10:00" },
        providerMetadata: { sourceId: "abc123" }
      }]
    }
  };
  const catalog = normalizeCatalog(legacy);
  assert.equal(catalog._meta["1"].name, "Legacy channel title");
  assert.equal(catalog._meta["1"].logo, "https://archive.org/logo.png");
  assert.deepEqual(catalog["1"][0].schedule, legacy["1"].videos[0].schedule);
  assert.deepEqual(catalog["1"][0].providerMetadata, legacy["1"].videos[0].providerMetadata);
  assert.equal(catalog["1"][0].poster, legacy["1"].videos[0].poster);
});


test("normalizes per-channel logo size and position safely", () => {
  const catalog = normalizeCatalog({
    "1": sample["1"],
    "_meta": { "1": { published: true, logoUrl: "https://worker.test/logo/1", logoSizeDp: 240, logoPosition: "top_left" } }
  });
  assert.equal(catalog._meta["1"].logoSizeDp, 180);
  assert.equal(catalog._meta["1"].logoPosition, "top_left");
  const defaults = normalizeCatalog({ "1": sample["1"] });
  assert.equal(defaults._meta["1"].logoSizeDp, 96);
  assert.equal(defaults._meta["1"].logoPosition, "top_right");
});

test("logo endpoint returns uploaded image bytes from shared Gist storage", async () => {
  const originalFetch = globalThis.fetch;
  const base64 = Buffer.from([137, 80, 78, 71, 1, 2, 3]).toString("base64");
  globalThis.fetch = async input => {
    assert.equal(String(input), "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e");
    return new Response(JSON.stringify({
      files: { "logo-2.json": { content: JSON.stringify({ mime: "image/png", base64 }) } }
    }), { status: 200, headers: { "content-type": "application/json" } });
  };
  try {
    const response = await handleRequest(new Request("https://worker.test/logo/2"), {});
    assert.equal(response.status, 200);
    assert.equal(response.headers.get("content-type"), "image/png");
    assert.deepEqual(Array.from(new Uint8Array(await response.arrayBuffer())), [137, 80, 78, 71, 1, 2, 3]);
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test("authenticated logo upload stores image and channel metadata in the shared Gist", async () => {
  const originalFetch = globalThis.fetch;
  const base64 = Buffer.from([255, 216, 255, 1, 2]).toString("base64");
  let catalog = { "1": [], "2": [], "3": [], "_meta": { "3": { name: "RAMI TV 3", enabled: false, published: false } } };
  let gistPatch = null;
  globalThis.fetch = async (input, init = {}) => {
    const address = String(input);
    if (address.startsWith("https://gist.githubusercontent.com/")) {
      return new Response(JSON.stringify(catalog), { status: 200, headers: { "content-type": "application/json" } });
    }
    if (address === "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e" && (!init.method || init.method === "GET")) {
      return new Response(JSON.stringify({ files: { "tv.json": { content: JSON.stringify(catalog) } } }), { status: 200, headers: { "content-type": "application/json" } });
    }
    if (address === "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e" && init.method === "PATCH") {
      gistPatch = JSON.parse(init.body);
      catalog = JSON.parse(gistPatch.files["tv.json"].content);
      return new Response("{}", { status: 200 });
    }
    throw new Error("Unexpected fetch: " + address);
  };
  try {
    const env = testEnv();
    const token = await login(env);
    const response = await handleRequest(new Request("https://worker.test/admin/channel/3", {
      method: "POST",
      headers: { "Authorization": `Bearer ${token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ action: "uploadLogo", mime: "image/jpeg", base64 })
    }), env);
    const result = await response.json();
    assert.equal(response.status, 200);
    assert.equal(result.success, true);
    assert.equal(result.logoUrl, "https://ramitv.taimd359.workers.dev/logo/3");
    assert.equal(JSON.parse(gistPatch.files["logo-3.json"].content).base64, base64);
    assert.ok(gistPatch.files["tv.json"]);
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test("creates sequential RAMI channel IDs beyond 20 and keeps them in the shared catalogue", async () => {
  const originalFetch = globalThis.fetch;
  let gist = { "1": [], "20": [], "legacy_note": "preserve" };
  globalThis.fetch = async (input, init = {}) => {
    const address = String(input);
    if (address.startsWith("https://gist.githubusercontent.com/")) {
      return new Response(JSON.stringify(gist), { status: 200, headers: { "content-type": "application/json" } });
    }
    if (address === "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e" && (!init.method || init.method === "GET")) {
      return new Response(JSON.stringify({ files: { "tv.json": { content: JSON.stringify(gist) } } }), { status: 200, headers: { "content-type": "application/json" } });
    }
    if (address === "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e" && init.method === "PATCH") {
      gist = JSON.parse(JSON.parse(init.body).files["tv.json"].content);
      return new Response("{}", { status: 200 });
    }
    throw new Error("Unexpected test fetch: " + address);
  };
  try {
    const env = testEnv();
    const token = await login(env);
    const response = await handleRequest(new Request("https://worker.test/admin/channels", {
      method: "POST",
      headers: { authorization: `Bearer ${token}`, "content-type": "application/json" },
      body: JSON.stringify({ name: "Channel 21" })
    }), env);
    assert.equal(response.status, 200);
    assert.equal((await response.json()).channel, "21");
    assert.deepEqual(gist["21"], []);
    assert.equal(gist._meta["21"].name, "Channel 21");
    assert.equal(gist._meta["21"].published, false);
    assert.equal(gist.legacy_note, "preserve");
    const visible = summarize(normalizeCatalog({
      ...gist,
      "21": [{ url: "https://archive.org/download/demo/21.mp4", duration: 30, type: "mp4" }],
      _meta: { ...gist._meta, "21": { ...gist._meta["21"], adminActivated: true, adminActivationProof: "admin-toggle-v1", published: true } }
    }));
    assert.equal(visible.channels.some(item => item.channel === "21"), true);
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test("channel metadata updates preserve unknown legacy fields", async () => {
  const originalFetch = globalThis.fetch;
  let gist = {
    "1": sample["1"],
    "_meta": {
      "1": {
        name: "RAMI TV 1",
        enabled: true,
        published: true,
        adminActivated: true,
        customLegacySetting: { keep: true }
      }
    }
  };
  globalThis.fetch = async (input, init = {}) => {
    const address = String(input);
    if (address.startsWith("https://gist.githubusercontent.com/")) {
      return new Response(JSON.stringify(gist), {
        status: 200,
        headers: { "content-type": "application/json" }
      });
    }
    if (address === "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e" && (!init.method || init.method === "GET")) {
      return new Response(JSON.stringify({ files: { "tv.json": { content: JSON.stringify(gist) } } }), { status: 200, headers: { "content-type": "application/json" } });
    }
    if (address === "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e" && init.method === "PATCH") {
      gist = JSON.parse(JSON.parse(init.body).files["tv.json"].content);
      return new Response("{}", { status: 200 });
    }
    throw new Error("Unexpected fetch: " + address);
  };
  try {
    const env = testEnv();
    const token = await login(env);
    const response = await handleRequest(new Request("https://worker.test/admin/channel/1", {
      method: "PATCH",
      headers: {
        authorization: `Bearer ${token}`,
        "content-type": "application/json"
      },
      body: JSON.stringify({
        name: "قناة التحقق الكاملة",
        logoSizeDp: 120, logoPosition: "above_clock", logoAnimation: "shine",
        tickerText: "أخبار سوريا", tickerTextSizeSp: 22, tickerEnabled: false,
        tickerBackground: "gold", tickerShape: "pill",
        clockEnabled: false, clockBackground: "purple", clockTextColor: "gold",
        clockShape: "square", clockTextSizeSp: 19,
        schedule: [{ videoIndex: 1, startTime: "18:45", weekdays: [0, 2, 4] }]
      })
    }), {
      ...env
    });
    assert.equal(response.status, 200);
    assert.deepEqual(gist._meta["1"].customLegacySetting, { keep: true });
    assert.equal(gist._meta["1"].logoSizeDp, 120);
    assert.equal(gist._meta["1"].logoPosition, "above_clock");
    assert.equal(gist._meta["1"].tickerText, "أخبار سوريا");
    assert.equal(gist._meta["1"].tickerTextSizeSp, 22);
    assert.equal(gist._meta["1"].tickerEnabled, false);
    assert.equal(gist._meta["1"].tickerBackground, "gold");
    assert.equal(gist._meta["1"].tickerShape, "pill");
    assert.equal(gist._meta["1"].logoAnimation, "shine");
    assert.equal(gist._meta["1"].clockEnabled, false);
    assert.equal(gist._meta["1"].clockBackground, "purple");
    assert.equal(gist._meta["1"].clockTextColor, "gold");
    assert.equal(gist._meta["1"].clockShape, "square");
    assert.equal(gist._meta["1"].clockTextSizeSp, 19);
    assert.deepEqual(gist._meta["1"].schedule, [{ videoIndex: 1, startTime: "18:45", weekdays: [0, 2, 4] }]);
    assert.equal(gist._meta["1"].published, false, "legacy published flags must be revoked until explicitly re-enabled");
    assert.equal(gist._meta["1"].adminActivationProof, null);
  } finally {
    globalThis.fetch = originalFetch;
  }
});


test("seeds twenty independent admin channel sections without replacing existing channel media", async () => {
  const originalFetch = globalThis.fetch;
  let gist = { "1": sample["1"], "_meta": { "1": { name: "Existing", enabled: false, published: false } }, legacy_note: "keep" };
  globalThis.fetch = async (input, init = {}) => {
    const address = String(input);
    if (address.startsWith("https://gist.githubusercontent.com/")) {
      return new Response(JSON.stringify(gist), { status: 200, headers: { "content-type": "application/json" } });
    }
    if (address === "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e" && (!init.method || init.method === "GET")) {
      return new Response(JSON.stringify({ files: { "tv.json": { content: JSON.stringify(gist) } } }), { status: 200, headers: { "content-type": "application/json" } });
    }
    if (address === "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e" && init.method === "PATCH") {
      gist = JSON.parse(JSON.parse(init.body).files["tv.json"].content);
      return new Response("{}", { status: 200 });
    }
    throw new Error("Unexpected fetch: " + address);
  };
  try {
    const env = testEnv();
    const token = await login(env);
    const response = await handleRequest(new Request("https://worker.test/admin/catalog/initialize", {
      method: "POST", headers: { authorization: `Bearer ${token}` }
    }), env);
    assert.equal(response.status, 200);
    assert.equal(gist["1"].length, 2);
    assert.equal(gist._meta["1"].name, "Existing");
    assert.equal(gist.legacy_note, "keep");
    for (let id = 1; id <= 20; id++) {
      assert.ok(Array.isArray(gist[String(id)]));
      assert.ok(gist._meta[String(id)]);
    }
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test("normalizes ticker settings and the clock logo position", () => {
  const catalog = normalizeCatalog({
    "1": sample["1"],
    "_meta": { "1": {
      published: true,
      adminActivated: true,
      adminActivationProof: "admin-toggle-v1",
      tickerText: "أخبار سوريا",
      tickerTextSizeSp: 24,
      tickerEnabled: false,
      logoPosition: "above_clock"
    } }
  });
  assert.equal(catalog._meta["1"].tickerText, "أخبار سوريا");
  assert.equal(catalog._meta["1"].tickerTextSizeSp, 24);
  assert.equal(catalog._meta["1"].tickerEnabled, false);
  assert.equal(catalog._meta["1"].logoPosition, "above_clock");
  const visible = summarize(catalog).channels[0];
  assert.equal(visible.tickerText, "أخبار سوريا");
  assert.equal(visible.tickerTextSizeSp, 24);
  assert.equal(visible.tickerEnabled, false);
});

test("clamps oversized ticker settings and ignores invalid logo placement", () => {
  const catalog = normalizeCatalog({
    "1": sample["1"],
    "_meta": { "1": {
      published: true, adminActivationProof: "admin-toggle-v1",
      tickerText: "x".repeat(1200),
      tickerTextSizeSp: 80,
      logoPosition: "under_video"
    } }
  });
  assert.equal(catalog._meta["1"].tickerText.length, 1000);
  assert.equal(catalog._meta["1"].tickerTextSizeSp, 28);
  assert.equal(catalog._meta["1"].logoPosition, "top_right");
});

test("normalizes Damascus schedule and fixed broadcast style settings", () => {
  const catalog = normalizeCatalog({
    "1": sample["1"],
    "_meta": { "1": {
      schedule: [{ videoIndex: 1, startTime: "17:30", weekdays: [0, 2, 6] }],
      logoAnimation: "shine", tickerBackground: "gold", tickerShape: "pill",
      clockEnabled: false, clockBackground: "purple", clockTextColor: "gold",
      clockShape: "square", clockTextSizeSp: 19
    } }
  });
  assert.deepEqual(catalog._meta["1"].schedule, [
    { videoIndex: 1, startTime: "17:30", weekdays: [0, 2, 6] }
  ]);
  assert.equal(catalog._meta["1"].logoAnimation, "shine");
  assert.equal(catalog._meta["1"].tickerBackground, "gold");
  assert.equal(catalog._meta["1"].tickerShape, "pill");
  assert.equal(catalog._meta["1"].clockEnabled, false);
  assert.equal(catalog._meta["1"].clockBackground, "purple");
  assert.equal(catalog._meta["1"].clockTextColor, "gold");
  assert.equal(catalog._meta["1"].clockShape, "square");
  assert.equal(catalog._meta["1"].clockTextSizeSp, 19);
});

test("scheduled playback calculates elapsed offset to the exact second", () => {
  const catalog = normalizeCatalog({
    "1": sample["1"],
    "_meta": { "1": {
      schedule: [{ videoIndex: 1, startTime: "17:00", weekdays: [6] }]
    } }
  });
  const result = playback(catalog, "1", Date.parse("2026-12-05T14:00:59Z"));
  assert.equal(result.scheduled, true);
  assert.equal(result.itemIndex, 1);
  assert.equal(result.offsetSeconds, 59);
  assert.equal(result.scheduleKey, "6:17:00:1");
});

test("schedule key changes when the same video is scheduled in a new slot", () => {
  const catalog = normalizeCatalog({
    "1": sample["1"],
    "_meta": { "1": {
      schedule: [
        { videoIndex: 1, startTime: "17:00", weekdays: [6] },
        { videoIndex: 1, startTime: "18:00", weekdays: [6] }
      ]
    } }
  });
  const first = playback(catalog, "1", Date.parse("2026-12-05T14:30:00Z"));
  const second = playback(catalog, "1", Date.parse("2026-12-05T15:00:00Z"));
  assert.equal(first.itemIndex, second.itemIndex);
  assert.notEqual(first.scheduleKey, second.scheduleKey);
  assert.equal(second.offsetSeconds, 0);
});

test("selects scheduled video using Damascus 24-hour clock and English digits", () => {
  const catalog = normalizeCatalog({
    "1": sample["1"],
    "_meta": { "1": {
      published: true, adminActivationProof: "admin-toggle-v1",
      schedule: [{ videoIndex: 1, startTime: "17:00", weekdays: [6] }]
    } }
  });
  const result = playback(catalog, "1", Date.parse("2026-12-05T15:00:00Z"));
  assert.equal(result.scheduled, true);
  assert.equal(result.itemIndex, 1);
  assert.equal(result.timezone, "Asia/Damascus");
  assert.equal(result.clockTime, "18:00");
  assert.equal(result.clockLabel, "سوريا");
  assert.match(result.clockTime, /^[0-9]{2}:[0-9]{2}$/);
});

test("falls back to synchronized playlist when no Damascus schedule applies", () => {
  const catalog = normalizeCatalog({
    "1": sample["1"],
    "_meta": { "1": {
      schedule: [{ videoIndex: 1, startTime: "19:00", weekdays: [6] }]
    } }
  });
  const result = playback(catalog, "1", Date.parse("2026-12-05T15:00:00Z"));
  assert.equal(result.scheduled, false);
});


test("normalizes an independent advertising scene channel without requiring a video playlist", () => {
  const catalog = normalizeCatalog({
    "21": [],
    "_meta": { "21": {
      name: "RAMI Advertising",
      channelType: "ad_scene",
      adminActivated: true,
      published: true,
      adminActivationProof: "admin-toggle-v1",
      scenes: [
        { id: "welcome", type: "text", text: "Welcome", durationSeconds: 12 },
        { id: "program-grid", type: "table", durationSeconds: 30,
          rows: [["الوقت", "البرنامج"], ["18:00", "الأخبار"]], headerRow: true }
      ]
    } }
  });
  const summary = summarize(catalog);
  assert.equal(summary.channels.length, 1);
  assert.equal(summary.channels[0].channel, "21");
  assert.equal(summary.channels[0].channelType, "ad_scene");
  assert.equal(summary.channels[0].sceneCount, 2);
  assert.equal(summary.channels[0].videoCount, 0);
  assert.equal(catalog._meta["21"].scenes[1].rows[1][1], "الأخبار");
});

test("rejects invalid advertising scene durations, unsupported types and malformed tables", () => {
  assert.throws(() => normalizeCatalog({
    "21": [],
    "_meta": { "21": { channelType: "ad_scene", scenes: [{ type: "text", durationSeconds: 0 }] } }
  }));
  assert.throws(() => normalizeCatalog({
    "21": [],
    "_meta": { "21": { channelType: "ad_scene", scenes: [{ type: "unknown", durationSeconds: 10 }] } }
  }));
  assert.throws(() => normalizeCatalog({
    "21": [],
    "_meta": { "21": { channelType: "ad_scene", scenes: [{
      type: "video", durationSeconds: 301, mediaUrl: "https://archive.org/download/demo/clip.mp4"
    }] } }
  }));
  assert.throws(() => normalizeCatalog({
    "21": [],
    "_meta": { "21": { channelType: "ad_scene", scenes: [{
      type: "table", durationSeconds: 10, rows: [["A", "B"], ["C"]]
    }] } }
  }));
});

test("public advertising scenes endpoint returns scene data only for a published ad-scene channel", async () => {
  const originalFetch = globalThis.fetch;
  const catalog = {
    "21": [],
    "_meta": { "21": {
      name: "RAMI Advertising", channelType: "ad_scene", adminActivated: true, adminActivationProof: "admin-toggle-v1", published: true,
      scenes: [{ id: "grid", type: "table", durationSeconds: 25, rows: [["A", "B"], ["1", "2"]] }]
    } }
  };
  globalThis.fetch = async input => {
    assert.ok(String(input).startsWith("https://gist.githubusercontent.com/"));
    return new Response(JSON.stringify(catalog), { status: 200, headers: { "content-type": "application/json" } });
  };
  try {
    const response = await handleRequest(new Request("https://worker.test/api/channel/21/scenes"), {});
    assert.equal(response.status, 200);
    const body = await response.json();
    assert.equal(body.channelType, "ad_scene");
    assert.equal(body.scenes[0].durationSeconds, 25);
    const videoResponse = await handleRequest(new Request("https://worker.test/api/channel/21"), {});
    assert.equal(videoResponse.status, 409);
  } finally {
    globalThis.fetch = originalFetch;
  }
});


test("authenticated admin can save and publish the advertising scene playlist without adding videos", async () => {
  const originalFetch = globalThis.fetch;
  let gist = { "21": [], "_meta": { "21": { name: "RAMI الإعلانية", channelType: "ad_scene", enabled: false, published: false } } };
  globalThis.fetch = async (input, init = {}) => {
    const address = String(input);
    if (address.startsWith("https://gist.githubusercontent.com/")) {
      return new Response(JSON.stringify(gist), { status: 200, headers: { "content-type": "application/json" } });
    }
    if (address === "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e" && (!init.method || init.method === "GET")) {
      return new Response(JSON.stringify({ files: { "tv.json": { content: JSON.stringify(gist) } } }), { status: 200, headers: { "content-type": "application/json" } });
    }
    if (address === "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e" && init.method === "PATCH") {
      gist = JSON.parse(JSON.parse(init.body).files["tv.json"].content);
      return new Response("{}", { status: 200 });
    }
    throw new Error("Unexpected fetch: " + address);
  };
  try {
    const env = testEnv();
    const token = await login(env);
    const scenes = [
      { id: "notice", type: "text", title: "تعريف", text: "RAMI TV", durationSeconds: 14 },
      { id: "schedule", type: "table", title: "البرامج", durationSeconds: 35,
        rows: [["الوقت", "البرنامج"], ["18:00", "الأخبار"]] }
    ];
    const response = await handleRequest(new Request("https://worker.test/admin/channel/21", {
      method: "PATCH",
      headers: { authorization: `Bearer ${token}`, "content-type": "application/json" },
      body: JSON.stringify({ channelType: "ad_scene", scenes, enabled: true })
    }), env);
    assert.equal(response.status, 200);
    assert.equal(gist["21"].length, 0);
    assert.equal(gist._meta["21"].channelType, "ad_scene");
    assert.equal(gist._meta["21"].published, true);
    assert.equal(gist._meta["21"].scenes.length, 2);
    assert.equal(gist._meta["21"].scenes[1].durationSeconds, 35);
  } finally {
    globalThis.fetch = originalFetch;
  }
});


test("authenticated admin can read saved advertising scenes before the channel is published", async () => {
  const originalFetch = globalThis.fetch;
  const gist = {
    "21": [],
    "_meta": { "21": { name: "RAMI الإعلانية", channelType: "ad_scene", enabled: false, published: false,
      scenes: [{ id: "draft", type: "text", text: "Draft scene", durationSeconds: 20 }] } }
  };
  globalThis.fetch = async (input, init = {}) => {
    const address = String(input);
    if (address.startsWith("https://gist.githubusercontent.com/")) {
      return new Response(JSON.stringify(gist), { status: 200, headers: { "content-type": "application/json" } });
    }
    if (address === "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e" && (!init.method || init.method === "GET")) {
      return new Response(JSON.stringify({ files: { "tv.json": { content: JSON.stringify(gist) } } }), { status: 200, headers: { "content-type": "application/json" } });
    }
    throw new Error("Unexpected fetch: " + address);
  };
  try {
    const env = testEnv();
    const token = await login(env);
    const response = await handleRequest(new Request("https://worker.test/admin/channel/21/scenes", {
      method: "GET", headers: { authorization: `Bearer ${token}` }
    }), env);
    assert.equal(response.status, 200);
    const body = await response.json();
    assert.equal(body.scenes[0].text, "Draft scene");
    const publicResponse = await handleRequest(new Request("https://worker.test/api/channel/21/scenes"), env);
    assert.equal(publicResponse.status, 404);
  } finally {
    globalThis.fetch = originalFetch;
  }
});


test("legacy activation is shown to admins as requiring confirmation but remains hidden from viewers", () => {
  const catalog = normalizeCatalog({
    "1": sample["1"], "2": sample["1"],
    "_meta": {
      "1": { enabled: true, published: true, adminActivated: true },
      "2": { enabled: true, published: true, adminActivated: true, adminActivationProof: "old-or-forged" }
    }
  });
  assert.equal(catalog._meta["1"].activationRequired, true);
  assert.equal(catalog._meta["2"].activationRequired, true);
  assert.equal(catalog._meta["1"].published, false);
  assert.equal(catalog._meta["2"].published, false);
  assert.equal(summarize(catalog).channels.length, 0);
});

test("only authenticated explicit enable grants the activation proof; disabling revokes it", async () => {
  const originalFetch = globalThis.fetch;
  let gist = { "1": sample["1"], "_meta": { "1": { enabled: true, published: true, adminActivated: true } } };
  let staleSnapshot = JSON.stringify(gist);
  let staleReadsRemaining = 0;
  let writeOccurred = false;
  globalThis.fetch = async (input, init = {}) => {
    const address = String(input);
    if (address.startsWith("https://gist.githubusercontent.com/")) {
      if (writeOccurred && staleReadsRemaining > 0) {
        staleReadsRemaining--;
        return new Response(staleSnapshot, { status: 200, headers: { "content-type": "application/json" } });
      }
      return new Response(JSON.stringify(gist), { status: 200, headers: { "content-type": "application/json" } });
    }
    if (address === "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e" && (!init.method || init.method === "GET")) {
      return new Response(JSON.stringify({ files: { "tv.json": { content: JSON.stringify(gist) } } }), { status: 200, headers: { "content-type": "application/json" } });
    }
    if (address === "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e" && init.method === "PATCH") {
      staleSnapshot = JSON.stringify(gist);
      gist = JSON.parse(JSON.parse(init.body).files["tv.json"].content);
      writeOccurred = true;
      staleReadsRemaining = 2;
      return new Response("{}", { status: 200 });
    }
    throw new Error("Unexpected fetch: " + address);
  };
  try {
    const env = testEnv();
    const token = await login(env);
    let response = await handleRequest(new Request("https://worker.test/api/channels"), env);
    assert.equal((await response.json()).channels.length, 0);
    response = await handleRequest(new Request("https://worker.test/admin/channel/1", {
      method: "PATCH", headers: { authorization: `Bearer ${token}`, "content-type": "application/json" },
      body: JSON.stringify({ name: "Metadata-only edit" })
    }), env);
    assert.equal(response.status, 200);
    assert.equal(gist._meta["1"].published, false);
    assert.equal(gist._meta["1"].adminActivationProof, null);
    response = await handleRequest(new Request("https://worker.test/admin/channel/1", {
      method: "POST", headers: { authorization: `Bearer ${token}`, "content-type": "application/json" },
      body: JSON.stringify({ action: "setEnabled", enabled: true })
    }), env);
    assert.equal(response.status, 200,
      "publication must wait through two stale raw-CDN reads and succeed only after the real viewer list updates");
    assert.equal(staleReadsRemaining, 0, "the viewer endpoint must retry stale raw-CDN snapshots");
    assert.equal(gist._meta["1"].adminActivationProof, "admin-toggle-v1");
    response = await handleRequest(new Request("https://worker.test/api/channels"), env);
    assert.equal((await response.json()).channels.some(item => item.channel === "1"), true);
    response = await handleRequest(new Request("https://worker.test/admin/channel/1", {
      method: "POST", headers: { authorization: `Bearer ${token}`, "content-type": "application/json" },
      body: JSON.stringify({ action: "setEnabled", enabled: false })
    }), env);
    assert.equal(response.status, 200);
    assert.equal(gist._meta["1"].adminActivationProof, null);
    response = await handleRequest(new Request("https://worker.test/api/channels"), env);
    assert.equal((await response.json()).channels.length, 0);
  } finally { globalThis.fetch = originalFetch; }
});
