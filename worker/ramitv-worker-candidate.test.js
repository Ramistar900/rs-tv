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
