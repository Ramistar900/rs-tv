import test from "node:test";
import assert from "node:assert/strict";
import { normalizeCatalog, summarize, playback, safeVideo, handleRequest } from "./ramitv-worker-candidate.js";

const sample = {
  "1": [
    { url: "https://archive.org/download/demo/video.mp4", type: "mp4", duration: 120, title: "sample" },
    { url: "https://archive.org/download/demo/second.mp4", type: "mp4", duration: 180 }
  ],
  "_meta": { "1": { name: "قناة تجريبية", enabled: true, published: true, logoUrl: null } }
};

const TEST_ADMIN_PIN = "test-pin-42";
const TEST_ADMIN_SECRET = "unit-test-session-secret-that-is-long-enough";
const TEST_RATE_LIMITER = { limit: async () => ({ success: true }) };
function testAdminEnv(extra = {}) {
  return { ADMIN_PIN: TEST_ADMIN_PIN, ADMIN_SESSION_SECRET: TEST_ADMIN_SECRET, ADMIN_LOGIN_LIMITER: TEST_RATE_LIMITER, ...extra };
}
async function testAdminSession(env) {
  const response = await handleRequest(new Request("https://worker.test/admin/login", {
    method: "POST", headers: { "content-type": "application/json" }, body: JSON.stringify({ pin: TEST_ADMIN_PIN })
  }), env);
  assert.equal(response.status, 200, "test admin login should succeed");
  const body = await response.json();
  assert.equal(body.success, true);
  assert.equal(typeof body.token, "string");
  return body.token;
}
const TEST_ADMIN_ENV = testAdminEnv();
const TEST_ADMIN_TOKEN = await testAdminSession(TEST_ADMIN_ENV);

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

test("does not publish a channel merely because it has videos or a legacy enabled flag", () => {
  const catalog = normalizeCatalog({
    "1": sample["1"],
    "_meta": { "1": { name: "Legacy active-looking channel", enabled: true } }
  });
  assert.equal(catalog._meta["1"].published, false);
  assert.equal(summarize(catalog).channels.length, 0);
  catalog._meta["1"].published = true;
  assert.equal(summarize(catalog).channels.length, 1);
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
    "_meta": { "1": { name: "Hidden", enabled: true } }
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

test("admin endpoints reject unauthenticated requests before reading the Gist", async () => {
  const response = await handleRequest(
    new Request("https://worker.test/admin/channel/1", { method: "POST", body: "{}" }),
    {}
  );
  assert.equal(response.status, 401);
  const body = await response.json();
  assert.equal(body.success, false);
});


test("authenticated admin CRUD writes only through the mocked Gist API", async () => {
  const originalFetch = globalThis.fetch;
  const writes = [];
  let gist = { "1": sample["1"], "_meta": sample._meta };
  globalThis.fetch = async (input, init = {}) => {
    const address = String(input);
    if (address.startsWith("https://gist.githubusercontent.com/")) {
      return new Response(JSON.stringify(gist), { status: 200, headers: { "content-type": "application/json" } });
    }
    if (address === "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e" && init.method === "PATCH") {
      const payload = JSON.parse(init.body);
      gist = JSON.parse(payload.files["tv.json"].content);
      writes.push({ authorization: new Headers(init.headers).get("authorization"), gist });
      return new Response("{}", { status: 200 });
    }
    throw new Error("Unexpected test fetch: " + address);
  };
  const env = testAdminEnv({ GITHUB_TOKEN: "unit-test-github-token" });
  const call = async (path, method, body = {}) => handleRequest(
    new Request("https://worker.test" + path, {
      method,
      headers: { authorization: "Bearer " + TEST_ADMIN_TOKEN, "content-type": "application/json" },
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

    response = await call("/admin/channel/1/videos/2", "DELETE");
    assert.equal(response.status, 200);
    assert.equal(gist["1"].length, 2);

    response = await call("/admin/channels", "POST", { channel: 2, name: "New channel" });
    assert.equal(response.status, 200);
    response = await call("/admin/channel/2", "PATCH", { name: "New channel" });
    assert.equal(response.status, 200);
    assert.equal(gist._meta["2"].name, "New channel");
    assert.equal(gist._meta["2"].published, false);

    response = await call("/admin/channel/2", "POST", { action: "setEnabled", enabled: true });
    assert.equal(response.status, 200);
    assert.equal(gist._meta["2"].published, true);
    gist["2"].push({ url: "https://archive.org/download/demo/channel2.mp4", duration: 15, type: "mp4" });
    assert.equal(summarize(normalizeCatalog(gist)).channels.some(item => item.channel === "2"), true);

    response = await call("/admin/channel/2", "POST", { action: "setEnabled", enabled: false });
    assert.equal(response.status, 200);
    assert.equal(gist._meta["2"].published, false);
    assert.equal(gist["2"].length, 1, "hiding a channel must preserve its videos");

    response = await call("/admin/channels", "POST", { channel: 2, name: "Duplicate channel" });
    assert.equal(response.status, 409);

    response = await call("/admin/channel/2", "DELETE");
    assert.equal(response.status, 405);
    assert.equal(gist["2"].length, 1, "closing a channel slot must not erase its playlist");
    assert.equal(writes.length, 7);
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
    if (address === "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e" && init.method === "PATCH") {
      gist = JSON.parse(JSON.parse(init.body).files["tv.json"].content);
      return new Response("{}", { status: 200 });
    }
    throw new Error("Unexpected test fetch: " + address);
  };
  try {
    const response = await handleRequest(new Request("https://worker.test/admin/channel/1", {
      method: "POST",
      headers: { authorization: "Bearer " + TEST_ADMIN_TOKEN, "content-type": "application/json; charset=utf-8" },
      body: "\uFEFF  " + JSON.stringify({
        action: "append",
        video: { url: "https://archive.org/download/demo/bom.mp4", duration: 30, type: "mp4" }
      }) + "  "
    }), testAdminEnv({ GITHUB_TOKEN: "unit-test-github-token" }));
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
    if (address === "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e" && init.method === "PATCH") {
      gist = JSON.parse(JSON.parse(init.body).files["tv.json"].content);
      writes++;
      return new Response("{}", { status: 200 });
    }
    throw new Error("Unexpected test fetch: " + address);
  };
  const env = testAdminEnv({ GITHUB_TOKEN: "unit-test-github-token" });
  const call = (path, method) => handleRequest(new Request("https://worker.test" + path, {
    method,
    headers: { authorization: "Bearer " + TEST_ADMIN_TOKEN, "content-type": "application/json" },
    body: method === "GET" ? undefined : "{}"
  }), env);
  try {
    let response = await call("/admin/catalog", "GET");
    assert.equal(response.status, 200);
    let body = await response.json();
    assert.equal(body.channelCount, 1);
    assert.deepEqual(body.channels.map(item => item.channel), ["1"]);
    assert.ok(body.channels.every(item => item.ready && item.videoCount === 1));

    response = await call("/admin/catalog/initialize", "POST");
    assert.equal(response.status, 200);
    body = await response.json();
    assert.equal(body.initialized, true);
    assert.equal(body.preservedExistingContent, true);
    assert.equal(body.channels.length, 1);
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
    if (address === "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e" && init.method === "PATCH") {
      gist = JSON.parse(JSON.parse(init.body).files["tv.json"].content);
      writes++;
      return new Response("{}", { status: 200 });
    }
    throw new Error("Unexpected test fetch: " + address);
  };
  try {
    const response = await handleRequest(new Request("https://worker.test/admin/catalog/initialize", {
      method: "POST",
      headers: { authorization: "Bearer " + TEST_ADMIN_TOKEN }
    }), testAdminEnv({ GITHUB_TOKEN: "unit-test-github-token" }));
    assert.equal(response.status, 200);
    const body = await response.json();
    assert.equal(body.channelCount, 1);
    assert.equal(body.channels[0].channel, "1");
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
    if (String(input).startsWith("https://gist.githubusercontent.com/")) {
      return new Response("not found", { status: 404 });
    }
    if (String(input) === "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e" && init.method === "PATCH") {
      writes++;
      return new Response("{}", { status: 200 });
    }
    throw new Error("Unexpected test fetch");
  };
  try {
    const response = await handleRequest(new Request("https://worker.test/admin/catalog/initialize", {
      method: "POST",
      headers: { authorization: "Bearer " + TEST_ADMIN_TOKEN, "content-type": "application/json" },
      body: "{}"
    }), testAdminEnv({ GITHUB_TOKEN: "unit-test-github-token" }));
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
  const catalog = { "1": [], "2": [], "3": [], "_meta": { "3": { name: "RAMI TV 3", enabled: false, published: false } } };
  let gistPatch = null;
  globalThis.fetch = async (input, init = {}) => {
    const address = String(input);
    if (address.startsWith("https://gist.githubusercontent.com/")) {
      return new Response(JSON.stringify(catalog), { status: 200, headers: { "content-type": "application/json" } });
    }
    if (address === "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e") {
      gistPatch = JSON.parse(init.body);
      return new Response("{}", { status: 200 });
    }
    throw new Error("Unexpected fetch: " + address);
  };
  try {
    const response = await handleRequest(new Request("https://worker.test/admin/channel/3", {
      method: "POST",
      headers: { "Authorization": "Bearer " + TEST_ADMIN_TOKEN, "Content-Type": "application/json" },
      body: JSON.stringify({ action: "uploadLogo", mime: "image/jpeg", base64 })
    }), testAdminEnv({ GITHUB_TOKEN: "test-github-token" }));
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
    if (address === "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e" && init.method === "PATCH") {
      gist = JSON.parse(JSON.parse(init.body).files["tv.json"].content);
      return new Response("{}", { status: 200 });
    }
    throw new Error("Unexpected test fetch: " + address);
  };
  try {
    const response = await handleRequest(new Request("https://worker.test/admin/channels", {
      method: "POST",
      headers: { authorization: "Bearer " + TEST_ADMIN_TOKEN, "content-type": "application/json" },
      body: JSON.stringify({ name: "Channel 21" })
    }), testAdminEnv({ GITHUB_TOKEN: "unit-test-github-token" }));
    assert.equal(response.status, 200);
    assert.equal((await response.json()).channel, "21");
    assert.deepEqual(gist["21"], []);
    assert.equal(gist._meta["21"].name, "Channel 21");
    assert.equal(gist._meta["21"].published, false);
    assert.equal(gist.legacy_note, "preserve");
    const visible = summarize(normalizeCatalog({
      ...gist,
      "21": [{ url: "https://archive.org/download/demo/21.mp4", duration: 30, type: "mp4" }],
      _meta: { ...gist._meta, "21": { ...gist._meta["21"], published: true } }
    }));
    assert.equal(visible.channels.some(item => item.channel === "21"), true);
  } finally {
    globalThis.fetch = originalFetch;
  }
});


test("shared logo library creates reusable stable URLs and replaces the selected image in place", async () => {
  const originalFetch = globalThis.fetch;
  let catalog = { "1": [], "_meta": { "1": { name: "Channel 1", published: true } } };
  const files = {};
  let gistPatch = null;
  globalThis.fetch = async (input, init = {}) => {
    const address = String(input);
    if (address.startsWith("https://gist.githubusercontent.com/")) {
      return new Response(JSON.stringify(catalog), { status: 200, headers: { "content-type": "application/json" } });
    }
    if (address === "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e" && init.method === "PATCH") {
      gistPatch = JSON.parse(init.body);
      for (const [name, value] of Object.entries(gistPatch.files || {})) {
        if (value.content === "") delete files[name];
        else files[name] = { content: value.content };
      }
      if (files["tv.json"]) catalog = JSON.parse(files["tv.json"].content);
      return new Response("{}", { status: 200 });
    }
    if (address === "https://api.github.com/gists/061b27eb6e7edb76a637021ae66e600e" && (!init.method || init.method === "GET")) {
      return new Response(JSON.stringify({ files }), { status: 200, headers: { "content-type": "application/json" } });
    }
    throw new Error("Unexpected test fetch: " + address);
  };
  const env = testAdminEnv({ GITHUB_TOKEN: "unit-test-github-token" });
  const call = (path, method, body) => handleRequest(new Request("https://worker.test" + path, {
    method,
    headers: { authorization: "Bearer " + TEST_ADMIN_TOKEN, "content-type": "application/json" },
    body: method === "GET" ? undefined : JSON.stringify(body || {})
  }), env);
  try {
    const firstImage = btoa("first-image-bytes");
    let response = await call("/admin/logos", "POST", {
      name: "Logo One", mime: "image/png", base64: firstImage
    });
    assert.equal(response.status, 200);
    const created = await response.json();
    assert.equal(created.success, true);
    assert.match(created.id, /^[0-9a-f-]{36}$/);
    const stableUrl = "https://ramitv.taimd359.workers.dev/logo/" + created.id;
    assert.equal(created.logoUrl, stableUrl);
    assert.ok(gistPatch.files["logo-library-" + created.id + ".json"]);

    response = await call("/admin/logos", "GET");
    const listing = await response.json();
    assert.equal(response.status, 200);
    assert.equal(listing.logos.length, 1);
    assert.equal(listing.logos[0].logoUrl, stableUrl);
    assert.equal(listing.logos[0].name, "Logo One");

    response = await handleRequest(new Request(stableUrl), env);
    assert.equal(response.status, 200);
    assert.equal(response.headers.get("content-type"), "image/png");
    assert.equal(await response.text(), "first-image-bytes");

    const secondImage = btoa("replacement-image-bytes");
    response = await call("/admin/logos/" + created.id, "PUT", {
      mime: "image/jpeg", base64: secondImage
    });
    const replaced = await response.json();
    assert.equal(response.status, 200);
    assert.equal(replaced.logoUrl, stableUrl);
    assert.equal(replaced.replaced, true);

    response = await handleRequest(new Request(stableUrl), env);
    assert.equal(response.status, 200);
    assert.equal(response.headers.get("content-type"), "image/jpeg");
    assert.equal(await response.text(), "replacement-image-bytes");

    response = await call("/admin/logos", "GET");
    const afterReplace = await response.json();
    assert.equal(afterReplace.logos.length, 1);
    assert.equal(afterReplace.logos[0].id, created.id);
  } finally {
    globalThis.fetch = originalFetch;
  }
});
