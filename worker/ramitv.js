/**
 * RAMI TV shared channel API
 *
 * Source of truth: the latest tv.json file in the configured GitHub Gist.
 * The Worker returns channel metadata and a UTC-derived playback position.
 * Media bytes are served directly by the approved source (Archive.org);
 * this Worker does not proxy large MP4 files or HLS segments.
 *
 * Endpoints:
 *   GET /health
 *   GET /api/channels
 *   GET /api/channel/{number}
 *   GET /{number}
 *   GET /{number}.m3u8   (HLS compatibility redirect only)
 *
 * tv.json format:
 * {
 *   "1": [{ "url": "https://archive.org/...", "duration": 22245, "type": "mp4" }],
 *   "2": [{ "url": "https://archive.org/...", "duration": 900, "type": "hls" }]
 * }
 */

addEventListener("fetch", event => {
  event.respondWith(handleRequest(event.request));
});

const TV_JSON =
  "https://gist.githubusercontent.com/Ramistar900/061b27eb6e7edb76a637021ae66e600e/raw/tv.json";

const JSON_CACHE_SECONDS = 15;
const RESPONSE_CACHE_SECONDS = 30;
const MAX_VIDEO_DURATION_SECONDS = 604800; // 7 days
const MAX_VIDEOS_PER_CHANNEL = 500;

const CORS_HEADERS = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "GET, HEAD, OPTIONS",
  "Access-Control-Allow-Headers": "Content-Type",
  "Access-Control-Expose-Headers": "ETag, Cache-Control"
};

class HttpError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

function makeResponse(request, body, status = 200, extraHeaders = {}) {
  const headers = new Headers(CORS_HEADERS);

  for (const [key, value] of Object.entries(extraHeaders)) {
    headers.set(key, value);
  }

  return new Response(request.method === "HEAD" ? null : body, {
    status,
    headers
  });
}

function jsonResponse(request, data, status = 200) {
  return makeResponse(
    request,
    JSON.stringify(data),
    status,
    {
      "Content-Type": "application/json; charset=utf-8",
      "Cache-Control": "public, max-age=" + RESPONSE_CACHE_SECONDS
    }
  );
}

function isAllowedMediaUrl(value) {
  try {
    const parsed = new URL(value);

    return (
      parsed.protocol === "https:" &&
      (
        parsed.hostname === "archive.org" ||
        parsed.hostname.endsWith(".archive.org")
      ) &&
      !parsed.username &&
      !parsed.password
    );
  } catch (_) {
    return false;
  }
}

function mediaTypeFor(video) {
  if (video.type !== undefined && video.type !== null) {
    const declared = String(video.type).trim().toLowerCase();

    if (declared === "mp4" || declared === "hls") {
      return declared;
    }

    throw new HttpError(422, "Unsupported media type");
  }

  const pathname = new URL(video.url).pathname.toLowerCase();
  return pathname.endsWith(".m3u8") ? "hls" : "mp4";
}

function normalizeChannels(data) {
  if (!data || typeof data !== "object" || Array.isArray(data)) {
    throw new HttpError(502, "Invalid tv.json object");
  }

  const source =
    data.channels &&
    typeof data.channels === "object" &&
    !Array.isArray(data.channels)
      ? data.channels
      : data;

  const entries = Object.entries(source)
    .filter(([key, value]) => /^\\d+$/.test(key) && Array.isArray(value))
    .sort((a, b) => Number(a[0]) - Number(b[0]));

  if (entries.length === 0) {
    throw new HttpError(502, "tv.json contains no numbered channels");
  }

  return entries;
}

async function loadChannels() {
  let upstream;

  try {
    upstream = await fetch(TV_JSON, {
      headers: {
        "Accept": "application/json"
      },
      cf: {
        cacheEverything: true,
        cacheTtl: JSON_CACHE_SECONDS
      }
    });
  } catch (_) {
    throw new HttpError(502, "Unable to reach the channel data source");
  }

  if (!upstream.ok) {
    throw new HttpError(502, "tv.json source returned HTTP " + upstream.status);
  }

  let data;

  try {
    data = await upstream.json();
  } catch (_) {
    throw new HttpError(502, "tv.json is not valid JSON");
  }

  return normalizeChannels(data);
}

function validateVideos(playlist, channelNumber) {
  if (!Array.isArray(playlist) || playlist.length === 0) {
    throw new HttpError(404, "Channel not found: " + channelNumber);
  }

  if (playlist.length > MAX_VIDEOS_PER_CHANNEL) {
    throw new HttpError(422, "Too many videos in channel " + channelNumber);
  }

  return playlist.map((video, index) => {
    if (!video || typeof video.url !== "string" ||
        !isAllowedMediaUrl(video.url)) {
      throw new HttpError(
        422,
        "Invalid media URL in channel " + channelNumber +
          " at item " + (index + 1)
      );
    }

    const duration = Number(video.duration);

    if (
      !Number.isFinite(duration) ||
      duration <= 0 ||
      duration > MAX_VIDEO_DURATION_SECONDS
    ) {
      throw new HttpError(
        422,
        "Invalid duration in channel " + channelNumber +
          " at item " + (index + 1)
      );
    }

    return {
      url: video.url,
      type: mediaTypeFor(video),
      duration,
      title: typeof video.title === "string" ? video.title : ""
    };
  });
}

function calculatePlayback(videos, nowMs) {
  const totalDuration = videos.reduce(
    (sum, video) => sum + video.duration,
    0
  );

  if (!Number.isFinite(totalDuration) || totalDuration <= 0) {
    throw new HttpError(422, "Invalid total channel duration");
  }

  const epochSeconds = nowMs / 1000;
  let position = ((epochSeconds % totalDuration) + totalDuration) %
    totalDuration;

  let itemIndex = videos.length - 1;

  for (let index = 0; index < videos.length; index += 1) {
    if (position < videos[index].duration) {
      itemIndex = index;
      break;
    }

    position -= videos[index].duration;
  }

  return {
    itemIndex,
    offsetSeconds: position,
    current: videos[itemIndex],
    totalDuration
  };
}

function buildChannelPayload(channelNumber, playlist, nowMs) {
  const videos = validateVideos(playlist, channelNumber);
  const playback = calculatePlayback(videos, nowMs);

  return {
    channel: channelNumber,
    videos,
    type: playback.current.type,
    url: playback.current.url,
    playbackUrl: playback.current.url,
    title: playback.current.title,
    itemIndex: playback.itemIndex,
    offsetSeconds: playback.offsetSeconds,
    duration: playback.current.duration,
    totalDuration: playback.totalDuration,
    serverTimeMs: nowMs,
    syncEpochSeconds: nowMs / 1000,
    videoCount: videos.length,
    nextItemIndex: (playback.itemIndex + 1) % videos.length
  };
}

async function handleRequest(request) {
  const url = new URL(request.url);

  if (request.method === "OPTIONS") {
    return makeResponse(request, null, 204);
  }

  if (request.method !== "GET" && request.method !== "HEAD") {
    return makeResponse(
      request,
      "Method not allowed",
      405,
      { "Allow": "GET, HEAD, OPTIONS" }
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

  let channelNumber = null;
  let hlsCompatibilityRequest = false;

  if (url.pathname === "/api/channels") {
    try {
      const entries = await loadChannels();
      const nowMs = Date.now();
      const channels = {};
      const errors = {};

      for (const [number, playlist] of entries) {
        try {
          channels[number] = buildChannelPayload(number, playlist, nowMs);
        } catch (error) {
          errors[number] = error.message || "Invalid channel";
        }
      }

      return jsonResponse(request, {
        success: true,
        serverTimeMs: nowMs,
        channels,
        errors
      });
    } catch (error) {
      const status = error instanceof HttpError ? error.status : 502;
      return makeResponse(request, error.message || "Channel data error", status);
    }
  }

  const apiMatch = url.pathname.match(/^\\/api\\/channel\\/(\\d+)\\/?$/);
  const hlsMatch = url.pathname.match(/^\\/(?:stream\\/)?(\\d+)\\.m3u8$/i);
  const numericMatch = url.pathname.match(/^\\/(?:stream\\/)?(\\d+)\\/?$/);

  if (apiMatch) {
    channelNumber = apiMatch[1];
  } else if (hlsMatch) {
    channelNumber = hlsMatch[1];
    hlsCompatibilityRequest = true;
  } else if (numericMatch) {
    channelNumber = numericMatch[1];
  }

  if (channelNumber === null) {
    if (url.pathname === "/") {
      return makeResponse(
        request,
        "RAMI TV Worker is running. Use /api/channels or /api/channel/1",
        200,
        { "Content-Type": "text/plain; charset=utf-8" }
      );
    }

    return makeResponse(request, "Not found", 404);
  }

  try {
    const entries = await loadChannels();
    const channelEntry = entries.find(([number]) => number === channelNumber);

    if (!channelEntry) {
      throw new HttpError(404, "Channel not found: " + channelNumber);
    }

    const payload = buildChannelPayload(
      channelNumber,
      channelEntry[1],
      Date.now()
    );

    if (hlsCompatibilityRequest) {
      if (payload.type !== "hls") {
        throw new HttpError(
          415,
          "This channel item is MP4. Use /api/channel/" + channelNumber
        );
      }

      return makeResponse(request, null, 307, {
        "Location": payload.playbackUrl,
        "Cache-Control": "no-store"
      });
    }

    return jsonResponse(request, {
      success: true,
      ...payload
    });
  } catch (error) {
    const status = error instanceof HttpError ? error.status : 502;
    return makeResponse(
      request,
      error.message || "Channel playback error",
      status,
      { "Content-Type": "text/plain; charset=utf-8" }
    );
  }
}
