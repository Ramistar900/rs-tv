import test from "node:test";
import assert from "node:assert/strict";
import { normalizeCatalog, summarize, playback, safeVideo, handleRequest } from "./ramitv-worker-candidate.js";

const sample = {
  "1": [
    { url: "https://archive.org/download/demo/video.mp4", type: "mp4", duration: 120, title: "sample" },
    { url: "https://archive.org/download/demo/second.mp4", type: "mp4", duration: 180 }
  ],
  "_meta": { "1": { name: "قناة تجريبية", enabled: true, logoUrl: null } }
};

test("normalizes the existing numeric-key Gist format and keeps metadata", () => {
  const catalog = normalizeCatalog(sample);
  assert.equal(catalog["1"].length, 2);
  assert.equal(catalog._meta["1"].name, "قناة تجريبية");
});

test("ignores channel IDs outside 1..20", () => {
  const catalog = normalizeCatalog({ "1": [], "21": [{ url: "https://archive.org/a.mp4", duration: 2 }] });
  assert.deepEqual(Object.keys(catalog), ["1"]);
});

test("summarizes active shared channels in the existing array response shape", () => {
  const result = summarize(normalizeCatalog(sample));
  assert.equal(result.channels.length, 1);
  assert.equal(result.channels[0].channel, "1");
  assert.equal(result.channels[0].videoCount, 2);
  assert.equal(result.channels[0].totalDuration, 300);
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

test("admin endpoints reject unauthenticated requests before reading the Gist", async () => {
  const response = await handleRequest(
    new Request("https://worker.test/admin/channel/1", { method: "POST", body: "{}" }),
    { ADMIN_TOKEN: "test-token" }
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
  const env = { ADMIN_TOKEN: "unit-test-admin-token", GITHUB_TOKEN: "unit-test-github-token" };
  const call = async (path, method, body = {}) => handleRequest(
    new Request("https://worker.test" + path, {
      method,
      headers: { authorization: "Bearer unit-test-admin-token", "content-type": "application/json" },
      body: method === "DELETE" ? undefined : JSON.stringify(body)
    }),
    env
  );
  try {
    let response = await call("/admin/channel/1", "POST", {
      action: "append",
      video: { url: "https://archive.org/download/demo/third.mp4", duration: 30, type: "mp4" }
    });
    assert.equal(response.status, 200);
    assert.equal(gist["1"].length, 3);

    response = await call("/admin/channel/1/videos/0", "PATCH", { title: "edited title" });
    assert.equal(response.status, 200);
    assert.equal(gist["1"][0].title, "edited title");

    response = await call("/admin/channel/1/videos/2", "DELETE");
    assert.equal(response.status, 200);
    assert.equal(gist["1"].length, 2);

    response = await call("/admin/channel/2", "PATCH", { name: "New channel" });
    assert.equal(response.status, 404);

    response = await call("/admin/channels", "POST", { channel: 2, name: "New channel" });
    assert.equal(response.status, 200);
    assert.equal(gist._meta["2"].name, "New channel");

    response = await call("/admin/channel/2", "DELETE");
    assert.equal(response.status, 200);
    assert.equal(gist["2"], undefined);
    assert.equal(writes.length, 5);
    assert.ok(writes.every(write => write.authorization === "Bearer unit-test-github-token"));
  } finally {
    globalThis.fetch = originalFetch;
  }
});
