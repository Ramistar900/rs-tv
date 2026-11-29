/**
 * RAMI TV shared channel API and authenticated Gist administration.
 *
 * Worker secrets required before deployment:
 *   GITHUB_TOKEN  - GitHub token with permission to edit Gists
 *   ADMIN_TOKEN   - long random secret used by the administration screen
 *
 * Optional Worker variable:
 *   GIST_ID       - defaults to the current RAMI TV Gist ID below
 *
 * Public endpoints:
 *   GET  /health
 *   GET  /api/channels
 *   GET  /api/channel/{number}
 *   GET  /{number}
 *   GET  /{number}.m3u8  (redirects to the active HLS source)
 *
 * Authenticated administration:
 *   POST /admin/channel/{number}
 *     { "action":"create" }
 *     { "action":"append", "video":{"url":"https://archive.org/...mp4","duration":22245,"type":"mp4"} }
 *     { "action":"replace", "videos":[ ... ] }
 *     { "action":"remove", "index":0 }
 *     { "action":"delete" }
 *
 * tv.json remains a simple object keyed by channel number:
 * {
 *   "1": [
 *     { "url":"https://archive.org/download/.../video.mp4", "duration":22245, "type":"mp4" }
 *   ],
 *   "2": [
 *     { "url":"https://archive.org/download/.../master.m3u8", "duration":900, "type":"hls" }
 *   ]
 * }
 *
 * Media is played directly from Archive.org. This Worker does not proxy
 * large MP4 files or HLS segments.
 */

const DEFAULT_GIST_ID = "061b27eb6e7edb76a637021ae66e600e";
const GIST_FILENAME = "tv.json";
const RAW_GIST_URL =
  "https://gist.githubusercontent.com/Ramistar900/" +
  DEFAULT_GIST_ID + "/raw/tv.json";

const JSON_CACHE_SECONDS = 10;
const MAX_JSON_BYTES = 65536;
const MAX_VIDEOS_PER_CHANNEL = 500;
const MAX_DURATION_SECONDS = 604800;

const CORS_HEADERS = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "GET, HEAD, POST, OPTIONS",
  "Access-Control-Allow-Headers": "Authorization, Content-Type",
  "Access-Control-Expose-Headers": "Cache-Control, ETag"
};

class HttpError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

function response(request, body, status = 200, extra = {}) {
  const headers = new Headers(CORS_HEADERS);
  for (const [key, value] of Object.entries(extra)) {
    headers.set(key, value);
  }
  return new Response(request.method === "HEAD" ? null : body, {
    status,
    headers
  });
}

function jsonResponse(request, value, status = 200, cache = "no-store") {
  return response(
    request,
    JSON.stringify(value),
    status,
    {
      "Content-Type": "application/json; charset=utf-8",
      "Cache-Control": cache
    }
  );
}

function isAllowedMediaUrl(value) {
  try {
    const parsed = new URL(value);
    return parsed.protocol === "https:" &&
      (parsed.hostname === "archive.org" ||
       parsed.hostname.endsWith(".archive.org")) &&
      !parsed.username &&
      !parsed.password;
  } catch (_) {
    return false;
  }
}

function inferType(video) {
  if (video.type !== undefined && video.type !== null) {
    const declared = String(video.type).trim().toLowerCase();
    if (declared === "mp4" || declared === "hls") return declared;
    throw new HttpError(422, "Media type must be mp4 or hls");
  }
  return new URL(video.url).pathname.toLowerCase().endsWith(".m3u8")
    ? "hls"
    : "mp4";
}

function validateVideo(video) {
  if (!video || typeof video.url !== "string" ||
      !isAllowedMediaUrl(video.url)) {
    throw new HttpError(422, "Video URL must be a valid HTTPS Archive.org URL");
  }

  const duration = Number(video.duration);
  if (!Number.isFinite(duration) ||
      duration <= 0 ||
      duration > MAX_DURATION_SECONDS) {
    throw new HttpError(422, "Video duration is invalid");
  }

  return {
    url: video.url,
    duration,
    type: inferType(video),
    ...(typeof video.title === "string" ? { title: video.title.slice(0, 160) } : {})
  };
}

function validatePlaylist(playlist, channelNumber) {
  if (!Array.isArray(playlist) || playlist.length === 0) {
    throw new HttpError(404, "Channel not found: " + channelNumber);
  }
  if (playlist.length > MAX_VIDEOS_PER_CHANNEL) {
    throw new HttpError(422, "Channel has too many videos");
  }
  return playlist.map(validateVideo);
}

function normalizeChannels(data) {
  if (!data || typeof data !== "object" || Array.isArray(data)) {
    throw new HttpError(502, "tv.json must contain a JSON object");
  }
  const source = data.channels &&
    typeof data.channels === "object" &&
    !Array.isArray(data.channels) ? data.channels : data;

  const channels = {};
  for (const [key, value] of Object.entries(source)) {
    if (!/^\\d+$/.test(key)) continue;
    if (!Array.isArray(value)) {
      throw new HttpError(502, "Channel " + key + " must contain a video array");
    }
    channels[String(Number(key))] = value;
  }
  return channels;
}

async function loadPublicChannels() {
  let upstream;
  try {
    upstream = await fetch(RAW_GIST_URL, {
      headers: { "Accept": "application/json" },
      cf: { cacheEverything: true, cacheTtl: JSON_CACHE_SECONDS }
    });
  } catch (_) {
    throw new HttpError(502, "Unable to reach RAMI TV channel data");
  }

  if (!upstream.ok) {
    throw new HttpError(502, "Channel data source returned HTTP " + upstream.status);
  }

  let parsed;
  try {
    parsed = await upstream.json();
  } catch (_) {
    throw new HttpError(502, "tv.json is not valid JSON");
  }
  return normalizeChannels(parsed);
}

function calculatePlayback(videos, serverTimeMs) {
  const totalDuration = videos.reduce((sum, item) => sum + item.duration, 0);
  if (!Number.isFinite(totalDuration) || totalDuration <= 0) {
    throw new HttpError(422, "Channel total duration is invalid");
  }

  const epochSeconds = serverTimeMs / 1000;
  let position = ((epochSeconds % totalDuration) + totalDuration) % totalDuration;
  let itemIndex = videos.length - 1;

  for (let i = 0; i < videos.length; i += 1) {
    if (position < videos[i].duration) {
      itemIndex = i;
      break;
    }
    position -= videos[i].duration;
  }

  return {
    itemIndex,
    offsetSeconds: position,
    totalDuration,
    current: videos[itemIndex]
  };
}

function channelPayload(channelNumber, rawPlaylist, serverTimeMs) {
  const videos = validatePlaylist(rawPlaylist, channelNumber);
  const playback = calculatePlayback(videos, serverTimeMs);
  return {
    channel: channelNumber,
    type: playback.current.type,
    url: playback.current.url,
    playbackUrl: playback.current.url,
    title: playback.current.title || "",
    itemIndex: playback.itemIndex,
    offsetSeconds: playback.offsetSeconds,
    duration: playback.current.duration,
    totalDuration: playback.totalDuration,
    serverTimeMs,
    syncEpochSeconds: serverTimeMs / 1000,
    nextItemIndex: (playback.itemIndex + 1) % videos.length,
    videoCount: videos.length,
    videos
  };
}

function safeEqual(a, b) {
  if (typeof a !== "string" || typeof b !== "string" || a.length !== b.length) {
    return false;
  }
  let diff = 0;
  for (let i = 0; i < a.length; i += 1) {
    diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  }
  return diff === 0;
}

function authorized(request, env) {
  const expected = env.ADMIN_TOKEN;
  const header = request.headers.get("Authorization") || "";
  const supplied = header.startsWith("Bearer ") ? header.slice(7) : "";
  return typeof expected === "string" &&
    expected.length >= 32 &&
    safeEqual(supplied, expected);
}

function gistId(env) {
  return env.GIST_ID || DEFAULT_GIST_ID;
}

function githubHeaders(env) {
  if (!env.GITHUB_TOKEN) {
    throw new HttpError(503, "Worker secret GITHUB_TOKEN is not configured");
  }
  return {
    "Authorization": "Bearer " + env.GITHUB_TOKEN,
    "Accept": "application/vnd.github+json",
    "X-GitHub-Api-Version": "2022-11-28",
    "Content-Type": "application/json"
  };
}

async function readGistForUpdate(env) {
  const res = await fetch("https://api.github.com/gists/" + gistId(env), {
    headers: githubHeaders(env)
  });
  if (!res.ok) {
    throw new HttpError(502, "Unable to read the channel Gist (HTTP " + res.status + ")");
  }

  const gist = await res.json();
  const file = gist.files && gist.files[GIST_FILENAME];
  if (!file) throw new HttpError(502, "tv.json was not found in the configured Gist");

  let content = file.content;
  if (file.truncated || typeof content !== "string") {
    if (!file.raw_url) throw new HttpError(502, "Gist tv.json content is unavailable");
    const raw = await fetch(file.raw_url, { cf: { cacheTtl: 0 } });
    if (!raw.ok) throw new HttpError(502, "Unable to download full tv.json");
    content = await raw.text();
  }

  if (content.length > MAX_JSON_BYTES) {
    throw new HttpError(413, "tv.json is too large for this administration endpoint");
  }

  let parsed;
  try {
    parsed = JSON.parse(content);
  } catch (_) {
    throw new HttpError(502, "Existing tv.json is invalid JSON");
  }

  const channels = normalizeChannels(parsed);
  return { gist, channels };
}

async function writeGist(env, channels) {
  const content = JSON.stringify(channels, null, 2);
  if (content.length > MAX_JSON_BYTES) {
    throw new HttpError(413, "Updated tv.json exceeds the configured size limit");
  }

  const res = await fetch("https://api.github.com/gists/" + gistId(env), {
    method: "PATCH",
    headers: githubHeaders(env),
    body: JSON.stringify({
      files: {
        [GIST_FILENAME]: { content }
      }
    })
  });

  if (!res.ok) {
    throw new HttpError(502, "GitHub rejected the tv.json update (HTTP " + res.status + ")");
  }

  return true;
}

async function readRequestJson(request) {
  const length = Number(request.headers.get("Content-Length") || 0);
  if (length > MAX_JSON_BYTES) {
    throw new HttpError(413, "Request body is too large");
  }

  const text = await request.text();
  if (text.length > MAX_JSON_BYTES) {
    throw new HttpError(413, "Request body is too large");
  }

  try {
    return JSON.parse(text);
  } catch (_) {
    throw new HttpError(400, "Request body must be valid JSON");
  }
}

async function handleAdmin(request, env, channelNumber) {
  if (!authorized(request, env)) {
    return jsonResponse(request, { success: false, error: "Unauthorized" }, 401);
  }

  if (!env.GITHUB_TOKEN) {
    return jsonResponse(request, {
      success: false,
      error: "GITHUB_TOKEN secret is not configured"
    }, 503);
  }

  const body = await readRequestJson(request);
  const action = String(body.action || "").toLowerCase();

  if (!["create", "append", "replace", "remove", "delete"].includes(action)) {
    throw new HttpError(400, "Unsupported administration action");
  }

  const { channels } = await readGistForUpdate(env);
  const exists = Object.prototype.hasOwnProperty.call(channels, channelNumber);

  if (action === "create") {
    if (exists) throw new HttpError(409, "Channel already exists");
    channels[channelNumber] = [];
  } else if (action === "delete") {
    if (!exists) throw new HttpError(404, "Channel not found");
    delete channels[channelNumber];
  } else if (action === "append") {
    if (!exists) channels[channelNumber] = [];
    const current = channels[channelNumber];
    if (current.length >= MAX_VIDEOS_PER_CHANNEL) {
      throw new HttpError(422, "Channel video limit reached");
    }
    current.push(validateVideo(body.video));
  } else if (action === "replace") {
    channels[channelNumber] = validatePlaylist(body.videos, channelNumber);
  } else if (action === "remove") {
    if (!exists || !Array.isArray(channels[channelNumber])) {
      throw new HttpError(404, "Channel not found");
    }
    const index = Number(body.index);
    if (!Number.isInteger(index) || index < 0 || index >= channels[channelNumber].length) {
      throw new HttpError(400, "Invalid video index");
    }
    channels[channelNumber].splice(index, 1);
  }

  await writeGist(env, channels);

  return jsonResponse(request, {
    success: true,
    action,
    channel: channelNumber,
    videoCount: Array.isArray(channels[channelNumber])
      ? channels[channelNumber].length
      : 0,
    updatedAt: new Date().toISOString()
  }, 200);
}

async function handleRequest(request, env) {
  const url = new URL(request.url);

  if (request.method === "OPTIONS") {
    return response(request, null, 204);
  }

  const adminMatch = url.pathname.match(/^\\/admin\\/channel\\/(\\d+)\\/?$/);
  if (adminMatch && request.method === "POST") {
    try {
      return await handleAdmin(request, env, String(Number(adminMatch[1])));
    } catch (error) {
      const status = error instanceof HttpError ? error.status : 502;
      return jsonResponse(request, {
        success: false,
        error: error.message || "Administration failed"
      }, status);
    }
  }

  if (request.method !== "GET" && request.method !== "HEAD") {
    return response(
      request,
      "Method not allowed",
      405,
      { "Allow": "GET, HEAD, POST, OPTIONS" }
    );
  }

  if (url.pathname === "/health") {
    return jsonResponse(request, {
      success: true,
      service: "RAMI TV Worker",
      status: "running",
      serverTimeMs: Date.now()
    });
  }

  try {
    const channels = await loadPublicChannels();

    if (url.pathname === "/api/channels") {
      const now = Date.now();
      const result = {};
      const errors = {};

      for (const [number, playlist] of Object.entries(channels)) {
        try {
          result[number] = channelPayload(number, playlist, now);
        } catch (error) {
          errors[number] = error.message || "Invalid channel";
        }
      }

      return jsonResponse(request, {
        success: true,
        serverTimeMs: now,
        channels: result,
        errors
      }, 200, "no-store");
    }

    const apiMatch = url.pathname.match(/^\\/api\\/channel\\/(\\d+)\\/?$/);
    const hlsMatch = url.pathname.match(/^\\/(?:stream\\/)?(\\d+)\\.m3u8$/i);
    const numericMatch = url.pathname.match(/^\\/(?:stream\\/)?(\\d+)\\/?$/);

    const channelNumber =
      (apiMatch && String(Number(apiMatch[1]))) ||
      (hlsMatch && String(Number(hlsMatch[1]))) ||
      (numericMatch && String(Number(numericMatch[1])));

    if (!channelNumber) {
      if (url.pathname === "/") {
        return response(
          request,
          "RAMI TV Worker is running. Use /api/channels or /api/channel/1",
          200,
          { "Content-Type": "text/plain; charset=utf-8" }
        );
      }
      return response(request, "Not found", 404);
    }

    const playlist = channels[channelNumber];
    if (!Array.isArray(playlist) || playlist.length === 0) {
      throw new HttpError(404, "Channel not found: " + channelNumber);
    }

    const payload = channelPayload(channelNumber, playlist, Date.now());

    if (hlsMatch) {
      if (payload.type !== "hls") {
        throw new HttpError(415, "This channel item is MP4; use /api/channel/" + channelNumber);
      }
      return response(request, null, 307, {
        "Location": payload.playbackUrl,
        "Cache-Control": "no-store"
      });
    }

    return jsonResponse(request, {
      success: true,
      ...payload
    }, 200, "no-store");
  } catch (error) {
    const status = error instanceof HttpError ? error.status : 502;
    return jsonResponse(request, {
      success: false,
      error: error.message || "Channel request failed"
    }, status);
  }
}

export default {
  async fetch(request, env, ctx) {
    return handleRequest(request, env);
  }
};
