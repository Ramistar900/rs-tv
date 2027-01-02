const LOGO_POSITIONS = ["top_left", "top_right", "above_clock", "above_live"];
const LOGO_MOTIONS = ["none", "shine", "glint", "flip", "spin", "drop", "breathe", "wipe", "swing", "animated_brand"];

/** Normalises the second logo and the transparency options. Shared by every read and write path. */
function overlayFields(source) {
  const logo2Url = typeof source?.logo2Url === "string" && source.logo2Url.startsWith("https://")
    ? source.logo2Url.slice(0, 2048) : null;
  return {
    logo2Url,
    logo2SizeDp: Math.max(48, Math.min(180, Number(source?.logo2SizeDp) || 80)),
    logo2Position: LOGO_POSITIONS.includes(source?.logo2Position) ? source.logo2Position : "top_left",
    logo2Animation: LOGO_MOTIONS.includes(source?.logo2Animation) ? source.logo2Animation : "none",
    clockTransparent: source?.clockTransparent === true,
    liveTransparent: source?.liveTransparent === true,
  };
}
/**
 * RAMI TV Worker candidate.
 * Deploy only after isolated tests and explicit approval.
 * Secrets expected at runtime: ADMIN_PIN, GITHUB_TOKEN, and ADMIN_SESSION_SECRET or the existing ADMIN_TOKEN.
 * ADMIN_TOKEN is only an HMAC key fallback; it is never accepted as an API bearer token.
 * Admin access uses short-lived HMAC-signed sessions; the raw PIN is never an API bearer token.
 * The existing Gist is read-only during tests; writes happen only on authenticated
 * /admin routes when this candidate is deliberately deployed.
 */
const GIST_ID = "061b27eb6e7edb76a637021ae66e600e";
const GIST_FILE = "tv.json";
const GIST_RAW = "https://gist.githubusercontent.com/Ramistar900/" + GIST_ID + "/raw/tv.json";
const GIST_API = "https://api.github.com/gists/" + GIST_ID;
const WORKER_BASE = "https://ramitv.taimd359.workers.dev";
const MAX_LOGO_BASE64_CHARS = 480 * 1024;
const MAX_BODY_BYTES = 512 * 1024;
const MAX_VIDEOS_PER_CHANNEL = 500;
const MAX_AD_SCENES_PER_CHANNEL = 100;
const CHANNEL_MIN = 1;
const CHANNEL_MAX = 999999;

function json(data, status = 200, extraHeaders = {}) {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "cache-control": "no-store",
      ...corsHeaders(),
      ...extraHeaders
    }
  });
}
function corsHeaders() {
  return {
    "access-control-allow-origin": "*",
    "access-control-allow-methods": "GET,POST,PATCH,DELETE,OPTIONS",
    "access-control-allow-headers": "Authorization,Content-Type,Accept",
    "access-control-max-age": "86400"
  };
}
function channelId(value) {
  if (!/^[1-9]\d{0,5}$/.test(String(value))) return null;
  return String(value);
}
function safeVideo(value) {
  if (!value || typeof value !== "object" || Array.isArray(value)) throw new Error("بيانات الفيديو غير صالحة");
  const url = String(value.url || "").trim();
  let parsed;
  try { parsed = new URL(url); } catch { throw new Error("رابط الفيديو غير صالح"); }
  const host = parsed.hostname.toLowerCase();
  const archiveUrl = host === "archive.org" || host.endsWith(".archive.org");
  const stableVcdnHosts = new Set([
    "rami-tv-worker-test-20261129.taimd359.workers.dev",
    "ramitv.taimd359.workers.dev"
  ]);
  const vcdnMatch = parsed.pathname.match(/^\/vcdn\/play\/([0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12})$/i);
  const stableVcdnUrl = stableVcdnHosts.has(host) && Boolean(vcdnMatch) && !parsed.search && !parsed.hash;
  if (parsed.protocol !== "https:" || parsed.username || parsed.password || parsed.port ||
      !(archiveUrl || stableVcdnUrl)) {
    throw new Error("يجب استخدام رابط HTTPS مباشر من Archive.org أو رابط VCDN الثابت المعتمد");
  }
  const duration = Number(value.duration);
  if (!Number.isFinite(duration) || duration <= 0 || duration > 7 * 24 * 60 * 60) throw new Error("مدة الفيديو غير صالحة");
  const inferred = stableVcdnUrl || parsed.pathname.toLowerCase().endsWith(".m3u8") ? "hls" : "mp4";
  const type = String(value.type || inferred).toLowerCase();
  if (type !== "mp4" && type !== "hls") throw new Error("نوع الفيديو يجب أن يكون mp4 أو hls");
  return {
    ...value,
    url,
    type,
    duration,
    ...(value.title ? { title: String(value.title).slice(0, 160) } : {})
  };
}
function safeAdScene(value, index) {
  if (!value || typeof value !== "object" || Array.isArray(value)) throw new Error("مشهد الإعلان غير صالح");
  const type = String(value.type || "");
  if (!["image", "gif", "video", "text", "table"].includes(type)) throw new Error("نوع المشهد غير مدعوم");
  const durationSeconds = Number(value.durationSeconds);
  if (!Number.isInteger(durationSeconds) || durationSeconds < 1 || durationSeconds > 86400)
    throw new Error("مدة المشهد يجب أن تكون بين ثانية و24 ساعة");
  if (type === "video" && durationSeconds > 300)
    throw new Error("الفيديو الإعلاني يجب ألا يتجاوز 5 دقائق");
  const scene = {
    id: String(value.id || ("scene-" + (index + 1))).slice(0, 64),
    type,
    title: String(value.title || "").slice(0, 120),
    durationSeconds,
    backgroundColor: String(value.backgroundColor || "#08090C").slice(0, 24),
    textColor: String(value.textColor || "#FFFFFF").slice(0, 24),
    text: String(value.text || "").slice(0, 4000),
    subtitle: String(value.subtitle || "").slice(0, 1000),
    fontSize: Math.max(12, Math.min(96, Number(value.fontSize) || 32)),
    alignment: ["start", "center", "end"].includes(value.alignment) ? value.alignment : "center",
    verticalPosition: ["top", "center", "bottom"].includes(value.verticalPosition) ? value.verticalPosition : "center"
  };
  if (["image", "gif", "video"].includes(type)) {
    const mediaUrl = String(value.mediaUrl || "").trim();
    let parsed;
    try { parsed = new URL(mediaUrl); } catch { throw new Error("رابط وسائط المشهد غير صالح"); }
    if (parsed.protocol !== "https:" || parsed.username || parsed.password || parsed.port)
      throw new Error("يجب أن يكون رابط الوسائط HTTPS آمناً");
    if (type === "video") {
      const host = parsed.hostname.toLowerCase();
      if (!(host === "archive.org" || host.endsWith(".archive.org")))
        throw new Error("الفيديو القصير يجب أن يكون من Archive.org حالياً");
    }
    scene.mediaUrl = mediaUrl.slice(0, 2048);
  }
  if (type === "table") {
    if (!Array.isArray(value.rows) || value.rows.length < 1 || value.rows.length > 20)
      throw new Error("الجدول يجب أن يحتوي من صف واحد إلى 20 صفاً");
    const width = Math.max(...value.rows.map(row => Array.isArray(row) ? row.length : 0));
    if (width < 1 || width > 10 || value.rows.some(row => !Array.isArray(row) || row.length !== width))
      throw new Error("أعمدة الجدول غير متساوية أو تجاوزت 10 أعمدة");
    scene.rows = value.rows.map(row => row.map(cell => String(cell ?? "").slice(0, 160)));
    scene.headerRow = value.headerRow !== false;
    scene.cellBackground = String(value.cellBackground || "#202020").slice(0, 24);
    scene.headerBackground = String(value.headerBackground || "#B89445").slice(0, 24);
  }
  return scene;
}
function normalizeAdScenes(value) {
  if (value === undefined || value === null) return [];
  if (!Array.isArray(value) || value.length > MAX_AD_SCENES_PER_CHANNEL)
    throw new Error("عدد مشاهد القناة الإعلانية غير صالح");
  return value.map(safeAdScene);
}
function normalizeCatalog(input) {
  if (!input || typeof input !== "object" || Array.isArray(input)) throw new Error("صيغة كتالوج القنوات غير صالحة");
  // Preserve unrelated catalog fields so an admin write cannot erase legacy metadata.
  const out = JSON.parse(JSON.stringify(input));
  out._meta = input._meta && typeof input._meta === "object" && !Array.isArray(input._meta)
    ? { ...input._meta }
    : {};
  // Normalize only channel keys that actually exist; no fixed 20-channel limit.
  const channelIds = new Set([
    ...Object.keys(input).filter(key => /^[1-9]\d{0,5}$/.test(key)),
    ...Object.keys(out._meta).filter(key => /^[1-9]\d{0,5}$/.test(key))
  ]);
  for (const id of channelIds) {
    const raw = input[id];
    const list = raw === undefined ? [] :
      (Array.isArray(raw) ? raw : (raw && Array.isArray(raw.videos) ? raw.videos : null));
    if (!list) throw new Error("قائمة فيديوهات القناة " + id + " غير صالحة");
    if (list.length > MAX_VIDEOS_PER_CHANNEL) throw new Error("عدد فيديوهات القناة " + id + " تجاوز الحد");
    out[id] = list.map(safeVideo);
    const meta = out._meta[id];
    const legacyChannelMeta = raw && typeof raw === "object" && !Array.isArray(raw)
      ? Object.fromEntries(Object.entries(raw).filter(([key]) => key !== "videos"))
      : {};
    out._meta[id] = {
      ...legacyChannelMeta,
      ...(meta && typeof meta === "object" && !Array.isArray(meta) ? meta : {}),
      name: String(meta?.name || legacyChannelMeta.name || ("RAMI TV " + id)).slice(0, 80),
      logoUrl: meta?.logoUrl ? String(meta.logoUrl).slice(0, 2048) :
        (legacyChannelMeta.logoUrl ? String(legacyChannelMeta.logoUrl).slice(0, 2048) : null),
      logoSizeDp: Math.max(48, Math.min(180, Number(meta?.logoSizeDp) || 96)),
      logoPosition: LOGO_POSITIONS.includes(meta?.logoPosition) ? meta.logoPosition : "top_right",
      logoAnimation: LOGO_MOTIONS.includes(meta?.logoAnimation) ? meta.logoAnimation : "none",
      tickerBackground: ["black", "red", "blue", "green", "gold", "purple"].includes(meta?.tickerBackground) ? meta.tickerBackground : "black",
      tickerShape: ["square", "rounded", "pill"].includes(meta?.tickerShape) ? meta.tickerShape : "rounded",
      tickerText: typeof meta?.tickerText === "string" ? meta.tickerText.slice(0, 1000) : "",
      tickerTextSizeSp: Math.max(10, Math.min(28, Number(meta?.tickerTextSizeSp) || 14)),
      tickerEnabled: meta?.tickerEnabled !== false,
      liveTagEnabled: meta?.liveTagEnabled !== false,
      liveTagMode: meta?.liveTagMode === "rerun" ? "rerun" : "live",
      ...overlayFields(meta),
      clockEnabled: meta?.clockEnabled !== false,
      clockBackground: ["black", "red", "blue", "green", "gold", "purple"].includes(meta?.clockBackground) ? meta.clockBackground : "black",
      clockTextColor: ["white", "gold"].includes(meta?.clockTextColor) ? meta.clockTextColor : "white",
      clockShape: ["square", "rounded", "pill"].includes(meta?.clockShape) ? meta.clockShape : "rounded",
      clockTextSizeSp: Math.max(9, Math.min(22, Number(meta?.clockTextSizeSp) || 13)),
      schedule: normalizeProgrammeSchedule(meta?.schedule),
      channelType: meta?.channelType === "ad_scene" ? "ad_scene" : "video",
      scenes: normalizeAdScenes(meta?.scenes),
      // Old enabled flags may have come from automatic provisioning, not explicit publication.
      // Only the dedicated published=true field makes a channel visible to viewers.
      // Legacy flags are not proof of a deliberate admin action. Only the private
      // marker written by an authenticated explicit publish operation grants visibility.
      // Surface old admin-enabled metadata to the admin UI as a one-time
      // reactivation prompt. It is diagnostic only and NEVER grants viewer visibility.
      activationRequired: meta?.adminActivationProof !== "admin-toggle-v1" &&
        meta?.adminActivated === true && meta?.enabled === true && meta?.published === true,
      adminActivationProof: meta?.adminActivationProof === "admin-toggle-v1" ? "admin-toggle-v1" : null,
      adminActivated: meta?.adminActivationProof === "admin-toggle-v1",
      published: meta?.adminActivationProof === "admin-toggle-v1" && meta?.published === true,
      enabled: meta?.adminActivationProof === "admin-toggle-v1" && meta?.published === true
    };
  }
  return out;
}
async function verifyViewerPublication(env, id, enabled) {
  // First verify the authoritative stored state, then verify the actual public
  // viewer read path. GitHub's raw Gist CDN can lag briefly after a PATCH, so
  // retry uncached public reads instead of reporting a false success.
  const persisted = await fetchCanonicalCatalog(env);
  const persistedVisible = summarize(persisted).channels.some(item => item.channel === id);
  if (persistedVisible !== enabled) return persistedVisible;
  const delays = [0, 250, 500, 1000, 1500, 2000, 2500];
  let viewerVisible = null;
  for (let attempt = 0; attempt < delays.length; attempt++) {
    if (delays[attempt] > 0) await new Promise(resolve => setTimeout(resolve, delays[attempt]));
    const viewerCatalog = await fetchCatalog(env);
    viewerVisible = summarize(viewerCatalog).channels.some(item => item.channel === id);
    if (viewerVisible === enabled) return viewerVisible;
  }
  return viewerVisible;
}

async function fetchCanonicalCatalog(env) {
  // Admin reads must come from GitHub's canonical Gist API, not the raw CDN.
  // The raw endpoint may lag after PATCH and Cloudflare Cache API entries are
  // local to a PoP, which can make an admin see stale state and overwrite it.
  if (!env.GITHUB_TOKEN) throw new Error("GITHUB_TOKEN غير مضبوط في Worker");
  const response = await fetch(GIST_API, {
    headers: {
      "authorization": "Bearer " + env.GITHUB_TOKEN,
      "accept": "application/vnd.github+json",
      "user-agent": "RAMI-TV-Worker"
    },
    cf: { cacheTtl: 0 }
  });
  if (!response.ok) throw new Error("تعذر قراءة الكتالوج المحفوظ من GitHub (" + response.status + ")");
  const gist = await response.json();
  const content = gist.files?.[GIST_FILE]?.content;
  if (typeof content !== "string" || !content.trim()) throw new Error("ملف كتالوج RAMI TV غير موجود في التخزين");
  let parsed;
  try { parsed = JSON.parse(content); } catch { throw new Error("نسخة الكتالوج المحفوظة غير صالحة"); }
  return normalizeCatalog(parsed);
}

async function fetchCatalog(env) {
  // The viewer catalogue is mutable admin state. Never use per-PoP Cache API
  // entries here: invalidating one Worker location cannot clear every other PoP,
  // which caused hidden channels to remain visible and newly published channels
  // to remain missing on other devices. A unique query key plus cacheTtl:0 forces
  // an uncached read of the shared raw Gist for every catalogue request.
  const address = GIST_RAW + "?rami_tv_catalog=" + Date.now() + "-" + Math.random().toString(36).slice(2);
  const response = await fetch(address, {
    headers: {
      "accept": "application/json",
      "cache-control": "no-cache, no-store"
    },
    cf: { cacheTtl: 0, cacheEverything: false }
  });
  if (!response.ok) throw new Error("تعذر قراءة كتالوج القنوات (" + response.status + ")");
  return normalizeCatalog(await response.json());
}
function channelMeta(catalog, id) {
  return catalog._meta?.[id] || { name: "RAMI TV " + id, logoUrl: null, enabled: false, published: false, adminActivated: false };
}
function summarize(catalog) {
  const channels = [];
  const invalidChannels = [];
  const channelIds = Object.keys(catalog).filter(id => /^[1-9]\d{0,5}$/.test(id)).sort((a, b) => Number(a) - Number(b));
  for (const id of channelIds) {
    if (!catalog[id]) continue;
    const videos = catalog[id];
    const meta = channelMeta(catalog, id);
    const isAdScene = meta.channelType === "ad_scene" && Array.isArray(meta.scenes) && meta.scenes.length > 0;
    if (!videos.length && !isAdScene) continue;
    if (meta.adminActivationProof !== "admin-toggle-v1" || meta.published !== true) continue;
    channels.push({
      channelType: isAdScene ? "ad_scene" : "video",
      sceneCount: isAdScene ? meta.scenes.length : 0,
      channel: id,
      name: meta.name,
      logoUrl: meta.logoUrl,
      logoSizeDp: meta.logoSizeDp,
      logoPosition: meta.logoPosition,
      logoAnimation: meta.logoAnimation,
      tickerBackground: meta.tickerBackground,
      tickerShape: meta.tickerShape,
      tickerText: meta.tickerText,
      tickerTextSizeSp: meta.tickerTextSizeSp,
      tickerEnabled: meta.tickerEnabled,
      liveTagEnabled: meta.liveTagEnabled,
      liveTagMode: meta.liveTagMode === "rerun" ? "rerun" : "live",
      ...overlayFields(meta),
      clockEnabled: meta.clockEnabled,
      clockBackground: meta.clockBackground,
      clockTextColor: meta.clockTextColor,
      clockShape: meta.clockShape,
      clockTextSizeSp: meta.clockTextSizeSp,
      videoCount: videos.length,
      totalDuration: videos.reduce((sum, item) => sum + item.duration, 0)
    });
  }
  return { channels, invalidChannels, serverTimeMs: Date.now() };
}
function normalizeProgrammeSchedule(value) {
  if (value === undefined || value === null) return [];
  if (!Array.isArray(value) || value.length > MAX_VIDEOS_PER_CHANNEL) throw new Error("جدول البرامج غير صالح");
  return value.map(entry => {
    if (!entry || typeof entry !== "object" || Array.isArray(entry)) throw new Error("موعد البرنامج غير صالح");
    const videoIndex = Number(entry.videoIndex);
    const startTime = String(entry.startTime || "");
    const weekdays = entry.weekdays === undefined ? [0, 1, 2, 3, 4, 5, 6] : entry.weekdays;
    if (!Number.isInteger(videoIndex) || videoIndex < 0 || videoIndex >= MAX_VIDEOS_PER_CHANNEL ||
        !/^(?:[01]\d|2[0-3]):[0-5]\d$/.test(startTime) ||
        !Array.isArray(weekdays) || weekdays.length < 1 ||
        weekdays.some(day => !Number.isInteger(day) || day < 0 || day > 6)) {
      throw new Error("يجب تحديد فيديو ووقت صحيح بنظام 24 ساعة وأيام الأسبوع");
    }
    return { videoIndex, startTime, weekdays: [...new Set(weekdays)].sort() };
  }).sort((a, b) => a.startTime.localeCompare(b.startTime));
}
function damascusClock(nowMs) {
  const parts = new Intl.DateTimeFormat("en-GB", {
    timeZone: "Asia/Damascus", weekday: "short", hour: "2-digit", minute: "2-digit",
    second: "2-digit", hourCycle: "h23", numberingSystem: "latn"
  }).formatToParts(new Date(nowMs));
  const get = type => parts.find(part => part.type === type)?.value || "";
  const weekdays = ["Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"];
  const hour = Number(get("hour"));
  const minute = Number(get("minute"));
  const second = Number(get("second"));
  return {
    day: weekdays.indexOf(get("weekday")),
    time: get("hour") + ":" + get("minute"),
    secondsOfDay: hour * 3600 + minute * 60 + second
  };
}
function playback(catalog, id, nowMs = Date.now()) {
  const videos = catalog[id] || [];
  if (!videos.length) return null;
  const totalDuration = videos.reduce((sum, item) => sum + item.duration, 0);
  const syncEpochSeconds = nowMs / 1000;
  const playlistOffsetSeconds = totalDuration > 0 ? (syncEpochSeconds % totalDuration) : 0;
  const meta = channelMeta(catalog, id);
  const clock = damascusClock(nowMs);
  const todaysSchedule = normalizeProgrammeSchedule(meta.schedule)
    .filter(entry => entry.weekdays.includes(clock.day) && entry.videoIndex < videos.length);
  let activeSchedule = null;
  for (const entry of todaysSchedule) if (entry.startTime <= clock.time) activeSchedule = entry;
  let itemIndex = 0;
  let remaining = playlistOffsetSeconds;
  let scheduled = false;
  if (activeSchedule) {
    itemIndex = activeSchedule.videoIndex;
    const [hour, minute] = activeSchedule.startTime.split(":").map(Number);
    const scheduleStartSeconds = hour * 3600 + minute * 60;
    const elapsedSeconds = Math.max(0, clock.secondsOfDay - scheduleStartSeconds);
    remaining = elapsedSeconds % videos[itemIndex].duration;
    scheduled = true;
  } else {
    while (itemIndex < videos.length - 1 && remaining >= videos[itemIndex].duration) {
      remaining -= videos[itemIndex].duration;
      itemIndex++;
    }
  }
  const offsetSeconds = Math.min(remaining, Math.max(0, videos[itemIndex].duration - 1));
  const nextItemIndex = (itemIndex + 1) % videos.length;
  return {
    success: true,
    channel: id,
    type: videos[itemIndex].type,
    url: videos[itemIndex].url,
    playbackUrl: videos[itemIndex].url,
    itemIndex,
    offsetSeconds,
    duration: videos[itemIndex].duration,
    title: videos[itemIndex].title || ("RAMI TV " + id),
    videos,
    playbackItems: videos,
    playlistOffsetSeconds,
    totalDuration,
    serverTimeMs: nowMs,
    syncEpochSeconds,
    nextItemIndex,
    nextItem: videos[nextItemIndex],
    videoCount: videos.length,
    scheduled,
    scheduleKey: scheduled
      ? clock.day + ":" + activeSchedule.startTime + ":" + activeSchedule.videoIndex
      : "playlist",
    timezone: "Asia/Damascus",
    clockTime: clock.time,
    clockLabel: "سوريا",
    logoAnimation: meta.logoAnimation,
    tickerBackground: meta.tickerBackground,
    tickerShape: meta.tickerShape
  };
}
function stableStringify(value) {
  if (Array.isArray(value)) return "[" + value.map(stableStringify).join(",") + "]";
  if (value && typeof value === "object") {
    return "{" + Object.keys(value).sort().map(key =>
      JSON.stringify(key) + ":" + stableStringify(value[key])
    ).join(",") + "}";
  }
  return JSON.stringify(value);
}
async function writeCatalog(env, catalog, extraFiles = {}) {
  if (!env.GITHUB_TOKEN) throw new Error("GITHUB_TOKEN غير مضبوط في Worker");
  const expected = normalizeCatalog(catalog);
  const response = await fetch(GIST_API, {
    method: "PATCH",
    headers: {
      "authorization": "Bearer " + env.GITHUB_TOKEN,
      "accept": "application/vnd.github+json",
      "content-type": "application/json",
      "user-agent": "RAMI-TV-Worker"
    },
    body: JSON.stringify({ files: { [GIST_FILE]: { content: JSON.stringify(expected, null, 2) }, ...extraFiles } })
  });
  if (!response.ok) throw new Error("تعذر حفظ الكتالوج (" + response.status + ")");
  // A successful HTTP write is not enough for the admin UI to claim success.
  // Read the canonical Gist API immediately and verify every persisted field,
  // including metadata, schedules, scenes and the complete video playlist.
  const persisted = await fetchCanonicalCatalog(env);
  if (stableStringify(persisted) !== stableStringify(expected)) {
    throw new Error("وصل طلب الحفظ إلى GitHub لكن القيم المحفوظة لا تطابق التعديلات؛ لم نعلن نجاح العملية.");
  }
  // Viewer reads never use the Cache API: fetchCatalog sends a unique query key
  // with cacheTtl:0, so there is no cached copy to invalidate here.
}
async function readBody(request) {
  const bytes = await request.arrayBuffer();
  if (bytes.byteLength > MAX_BODY_BYTES) throw new Error("حجم الطلب كبير جداً");
  let text;
  try {
    // Decode with the broadly supported TextDecoder signature, then verify a byte-for-byte
    // UTF-8 round trip so malformed input is still rejected without editor-specific typings.
    const input = new Uint8Array(bytes);
    text = new TextDecoder("utf-8").decode(input);
    const encoded = new TextEncoder().encode(text);
    const hasBom = input.length >= 3 && input[0] === 0xef && input[1] === 0xbb && input[2] === 0xbf;
    const original = hasBom ? input.subarray(3) : input;
    if (encoded.length !== original.length || encoded.some((byte, index) => byte !== original[index])) {
      throw new Error("Invalid UTF-8");
    }
  } catch (_) {
    throw new Error("ترميز JSON غير صالح؛ أرسل UTF-8");
  }
  // Accept a UTF-8 BOM and harmless surrounding whitespace from mobile clients,
  // curl, and automation runners before parsing the JSON payload.
  text = text.replace(/^\uFEFF/, "").trim();
  if (!text) return {};
  try { return JSON.parse(text); } catch {
    throw new Error("JSON غير صالح (Content-Type: " +
      (request.headers.get("content-type") || "غير محدد") +
      "؛ حجم البيانات: " + bytes.byteLength + " بايت)");
  }
}
function base64UrlEncode(bytes) {
  let binary = "";
  for (const byte of bytes) binary += String.fromCharCode(byte);
  return btoa(binary).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");
}
function base64UrlDecode(value) {
  const normalized = value.replace(/-/g, "+").replace(/_/g, "/");
  const binary = atob(normalized + "=".repeat((4 - normalized.length % 4) % 4));
  return Uint8Array.from(binary, char => char.charCodeAt(0));
}
function constantTimeEqual(left, right) {
  const a = new TextEncoder().encode(String(left));
  const b = new TextEncoder().encode(String(right));
  let difference = a.length ^ b.length;
  const length = Math.max(a.length, b.length);
  for (let index = 0; index < length; index++) {
    difference |= (a[index] || 0) ^ (b[index] || 0);
  }
  return difference === 0;
}
async function sessionKey(env) {
  const secret = String(env.ADMIN_SESSION_SECRET || env.ADMIN_TOKEN || "");
  if (secret.length < 32) throw new Error("ADMIN_SESSION_SECRET is not configured securely");
  return crypto.subtle.importKey(
    "raw",
    new TextEncoder().encode(secret),
    { name: "HMAC", hash: "SHA-256" },
    false,
    ["sign", "verify"]
  );
}
async function issueAdminSession(env) {
  const now = Math.floor(Date.now() / 1000);
  const payload = base64UrlEncode(new TextEncoder().encode(JSON.stringify({
    sub: "rami-admin",
    iat: now,
    exp: now + 4 * 60 * 60
  })));
  const key = await sessionKey(env);
  const signature = new Uint8Array(await crypto.subtle.sign(
    "HMAC", key, new TextEncoder().encode(payload)
  ));
  return payload + "." + base64UrlEncode(signature);
}
async function authorized(request, env) {
  const header = request.headers.get("authorization") || "";
  const match = header.match(/^Bearer ([A-Za-z0-9_-]+\.[A-Za-z0-9_-]+)$/);
  if (!match) return false;
  try {
    const [payloadPart, signaturePart] = match[1].split(".");
    const payload = JSON.parse(new TextDecoder().decode(base64UrlDecode(payloadPart)));
    const now = Math.floor(Date.now() / 1000);
    if (payload.sub !== "rami-admin" || !Number.isInteger(payload.exp) ||
        !Number.isInteger(payload.iat) || payload.exp <= now ||
        payload.iat > now + 60 || payload.exp - payload.iat > 4 * 60 * 60) return false;
    const key = await sessionKey(env);
    return await crypto.subtle.verify(
      "HMAC", key, base64UrlDecode(signaturePart), new TextEncoder().encode(payloadPart)
    );
  } catch {
    return false;
  }
}
async function createAdminSession(request, env) {
  const configuredSessionSecret = String(env.ADMIN_SESSION_SECRET || env.ADMIN_TOKEN || "");
  if (!env.ADMIN_PIN || !/^\d{6}$/.test(String(env.ADMIN_PIN)) ||
      configuredSessionSecret.length < 32) {
    return json({ success: false, error: "إعداد مصادقة الإدارة غير مكتمل على Worker" }, 503);
  }
  if (!env.ADMIN_LOGIN_LIMITER || typeof env.ADMIN_LOGIN_LIMITER.limit !== "function") {
    return json({ success: false, error: "حماية محاولات الدخول غير مفعلة على Worker" }, 503);
  }
  const clientIp = request.headers.get("cf-connecting-ip") || "unknown";
  let allowance;
  try {
    allowance = await env.ADMIN_LOGIN_LIMITER.limit({ key: clientIp });
  } catch {
    return json({ success: false, error: "تعذر التحقق من حد محاولات الدخول" }, 503);
  }
  if (!allowance?.success) {
    return json({ success: false, error: "محاولات كثيرة؛ انتظر دقيقة ثم أعد المحاولة" }, 429, {
      "retry-after": "60"
    });
  }
  let body;
  try {
    body = await readBody(request);
  } catch {
    return json({ success: false, error: "طلب تسجيل الدخول غير صالح" }, 400);
  }
  const pin = body && typeof body === "object" && typeof body.pin === "string" ? body.pin : "";
  if (!/^\d{6}$/.test(pin) || !constantTimeEqual(pin, String(env.ADMIN_PIN))) {
    return json({ success: false, error: "رمز PIN غير صحيح" }, 401);
  }
  try {
    const token = await issueAdminSession(env);
    return json({ success: true, token, expiresInSeconds: 4 * 60 * 60 }, 200, {
      "cache-control": "no-store"
    });
  } catch {
    return json({ success: false, error: "تعذر إنشاء جلسة الإدارة" }, 503);
  }
}
async function adminRoute(request, env, url, parts) {
  if (!(await authorized(request, env))) return json({ success: false, error: "Unauthorized" }, 401);
  const method = request.method;

  // These catalog endpoints have no payload. Avoid parsing an empty POST body,
  // which can be stripped by clients or intermediaries.
  if (parts.length === 2 && parts[1] === "catalog" && method === "GET") {
    const catalog = await fetchCanonicalCatalog(env);
    const channels = Object.keys(catalog)
      .filter(id => /^[1-9]\d{0,5}$/.test(id))
      .sort((a, b) => Number(a) - Number(b))
      .map(id => {
        const meta = channelMeta(catalog, id);
        return { channel: id, name: meta.name, logoUrl: meta.logoUrl, logoSizeDp: meta.logoSizeDp,
          logoPosition: meta.logoPosition, logoAnimation: meta.logoAnimation,
          tickerBackground: meta.tickerBackground, tickerShape: meta.tickerShape,
          tickerText: meta.tickerText, tickerTextSizeSp: meta.tickerTextSizeSp, tickerEnabled: meta.tickerEnabled, liveTagEnabled: meta.liveTagEnabled,
      liveTagMode: meta.liveTagMode === "rerun" ? "rerun" : "live",
          ...overlayFields(meta), clockEnabled: meta.clockEnabled, clockBackground: meta.clockBackground,
          clockTextColor: meta.clockTextColor, clockShape: meta.clockShape, clockTextSizeSp: meta.clockTextSizeSp,
          schedule: meta.schedule, channelType: meta.channelType, sceneCount: meta.scenes.length,
          scenes: meta.scenes, enabled: meta.published === true,
          activationRequired: meta.activationRequired === true,
          videoCount: catalog[id].length, ready: true };
      });
    return json({ success: true, channelCount: channels.length, channels });
  }
  if (parts.length === 3 && parts[1] === "catalog" && parts[2] === "initialize" && method === "POST") {
    const catalog = await fetchCanonicalCatalog(env);
    catalog._meta ||= {};
    for (let number = 1; number <= 20; number++) {
      const id = String(number);
      if (!catalog[id]) catalog[id] = [];
      if (!catalog._meta[id]) catalog._meta[id] = {
        name: "RAMI TV " + id, logoUrl: null, logoAnimation: "none",
        tickerBackground: "black", tickerShape: "rounded", tickerText: "",
        tickerTextSizeSp: 14, tickerEnabled: true, liveTagEnabled: true, liveTagMode: "live",
        ...overlayFields({}), clockEnabled: true, clockBackground: "black", clockTextColor: "white",
        clockShape: "rounded", clockTextSizeSp: 13, schedule: [],
        enabled: false, published: false, adminActivated: false
      };
    }
    await writeCatalog(env, catalog);
    const channels = Object.keys(catalog).filter(id => /^[1-9]\d{0,5}$/.test(id))
      .sort((a, b) => Number(a) - Number(b))
      .map(id => {
        const meta = channelMeta(catalog, id);
        return { channel: id, name: meta.name, enabled: meta.published === true, videoCount: catalog[id].length, ready: true };
      });
    return json({ success: true, initialized: true, channelCount: channels.length, preservedExistingContent: true, channels });
  }

  const body = await readBody(request);
  const catalog = await fetchCanonicalCatalog(env);
  // POST /admin/channels { channel, name? }
  if (parts.length === 2 && parts[1] === "channels" && method === "POST") {
    const requested = body.channel === undefined || body.channel === null || body.channel === "" ? null : channelId(body.channel);
    if (body.channel !== undefined && body.channel !== null && body.channel !== "" && !requested)
      return json({ success: false, error: "رقم القناة يجب أن يكون بين 1 و999999" }, 400);
    const existingIds = Object.keys(catalog).filter(key => /^[1-9]\d{0,5}$/.test(key)).map(Number);
    const id = requested || String(Math.max(0, ...existingIds) + 1);
    if (Number(id) > CHANNEL_MAX) return json({ success: false, error: "تم بلوغ الحد العملي لأرقام القنوات (999999)" }, 400);
    if (catalog[id]) return json({ success: false, error: "القناة موجودة بالفعل" }, 409);
    catalog[id] = [];
    catalog._meta ||= {};
    const channelType = body.channelType === "ad_scene" ? "ad_scene" : "video";
    catalog._meta[id] = { name: String(body.name || ("RAMI TV " + id)).slice(0, 80), logoUrl: null,
      logoAnimation: "none", tickerBackground: "black", tickerShape: "rounded",
      tickerText: "", tickerTextSizeSp: 14, tickerEnabled: true, liveTagEnabled: true, liveTagMode: "live",
      ...overlayFields({}), clockEnabled: true, clockBackground: "black", clockTextColor: "white",
      clockShape: "rounded", clockTextSizeSp: 13, schedule: [],
      channelType, scenes: [], enabled: false, published: false, adminActivated: false };
    await writeCatalog(env, catalog);
    return json({ success: true, channel: id });
  }
  const id = channelId(parts[2]);
  if (!id) return json({ success: false, error: "رقم القناة يجب أن يكون بين 1 و999999" }, 400);
  if (method === "DELETE" && parts.length === 3) {
    return json({ success: false, error: "لا تحذف القناة حتى لا تفقد روابطها؛ أوقف نشرها بدلاً من ذلك" }, 405);
  }
  if (method === "PATCH" && parts.length === 3) {
    if (!catalog[id]) return json({ success: false, error: "القناة غير موجودة" }, 404);
    catalog._meta ||= {};
    const old = channelMeta(catalog, id);
    catalog._meta[id] = {
      // Preserve metadata written by older admin tools or future app versions.
      ...old,
      name: body.name === undefined ? old.name : String(body.name).trim().slice(0, 80),
      logoUrl: body.logoUrl === undefined ? old.logoUrl : (body.logoUrl ? String(body.logoUrl).slice(0, 2048) : null),
      logoSizeDp: body.logoSizeDp === undefined ? old.logoSizeDp : Math.max(48, Math.min(180, Number(body.logoSizeDp) || 96)),
      logoPosition: body.logoPosition === undefined ? old.logoPosition : (LOGO_POSITIONS.includes(body.logoPosition) ? body.logoPosition : "top_right"),
      logoAnimation: body.logoAnimation === undefined ? old.logoAnimation : (LOGO_MOTIONS.includes(body.logoAnimation) ? body.logoAnimation : "none"),
      tickerBackground: body.tickerBackground === undefined ? old.tickerBackground : (["black", "red", "blue", "green", "gold", "purple"].includes(body.tickerBackground) ? body.tickerBackground : "black"),
      tickerShape: body.tickerShape === undefined ? old.tickerShape : (["square", "rounded", "pill"].includes(body.tickerShape) ? body.tickerShape : "rounded"),
      tickerText: body.tickerText === undefined ? old.tickerText : String(body.tickerText).slice(0, 1000),
      tickerTextSizeSp: body.tickerTextSizeSp === undefined ? old.tickerTextSizeSp : Math.max(10, Math.min(28, Number(body.tickerTextSizeSp) || 14)),
      tickerEnabled: body.tickerEnabled === undefined ? old.tickerEnabled !== false : body.tickerEnabled === true,
      liveTagEnabled: body.liveTagEnabled === undefined ? old.liveTagEnabled !== false : body.liveTagEnabled === true,
      liveTagMode: body.liveTagMode === undefined ? (old.liveTagMode === "rerun" ? "rerun" : "live") : (body.liveTagMode === "rerun" ? "rerun" : "live"),
      clockEnabled: body.clockEnabled === undefined ? old.clockEnabled !== false : body.clockEnabled === true,
      ...overlayFields({
        logo2Url: body.logo2Url === undefined ? old.logo2Url : body.logo2Url,
        logo2SizeDp: body.logo2SizeDp === undefined ? old.logo2SizeDp : body.logo2SizeDp,
        logo2Position: body.logo2Position === undefined ? old.logo2Position : body.logo2Position,
        logo2Animation: body.logo2Animation === undefined ? old.logo2Animation : body.logo2Animation,
        clockTransparent: body.clockTransparent === undefined ? old.clockTransparent : body.clockTransparent,
        liveTransparent: body.liveTransparent === undefined ? old.liveTransparent : body.liveTransparent,
      }),
      clockBackground: body.clockBackground === undefined ? old.clockBackground : (["black", "red", "blue", "green", "gold", "purple"].includes(body.clockBackground) ? body.clockBackground : "black"),
      clockTextColor: body.clockTextColor === undefined ? old.clockTextColor : (["white", "gold"].includes(body.clockTextColor) ? body.clockTextColor : "white"),
      clockShape: body.clockShape === undefined ? old.clockShape : (["square", "rounded", "pill"].includes(body.clockShape) ? body.clockShape : "rounded"),
      clockTextSizeSp: body.clockTextSizeSp === undefined ? old.clockTextSizeSp : Math.max(9, Math.min(22, Number(body.clockTextSizeSp) || 13)),
      schedule: body.schedule === undefined ? old.schedule : normalizeProgrammeSchedule(body.schedule),
      channelType: body.channelType === undefined ? old.channelType : (body.channelType === "ad_scene" ? "ad_scene" : "video"),
      scenes: body.scenes === undefined ? old.scenes : normalizeAdScenes(body.scenes),
      // The admin toggle is the only way to publish a channel to viewers.
      // Metadata edits never create publication permission. Only an explicit
      // enabled=true in this authenticated admin request can grant the proof.
      adminActivationProof: body.enabled === true ? "admin-toggle-v1" :
        (body.enabled === false ? null : (old.adminActivationProof === "admin-toggle-v1" ? "admin-toggle-v1" : null)),
      adminActivated: body.enabled === true || (body.enabled === undefined && old.adminActivationProof === "admin-toggle-v1"),
      published: body.enabled === undefined ? (old.adminActivationProof === "admin-toggle-v1" && old.published === true) : Boolean(body.enabled),
      enabled: body.enabled === undefined ? (old.adminActivationProof === "admin-toggle-v1" && old.published === true) : Boolean(body.enabled)
    };
    const removeUploadedLogo = body.logoUrl === null &&
      old.logoUrl === WORKER_BASE + "/logo/" + id;
    await writeCatalog(env, catalog, removeUploadedLogo ? { ["logo-" + id + ".json"]: null } : {});
    return json({ success: true, channel: id, metadata: catalog._meta[id] });
  }
  if (!catalog[id]) return json({ success: false, error: "القناة غير موجودة" }, 404);
  if (method === "POST" && parts.length === 3 && body.action === "uploadLogo") {
    const encoded = String(body.base64 || "");
    const mime = String(body.mime || "image/jpeg").toLowerCase();
    if (!["image/jpeg", "image/png", "image/webp"].includes(mime) ||
        !encoded || encoded.length > MAX_LOGO_BASE64_CHARS ||
        !/^[A-Za-z0-9+/]+={0,2}$/.test(encoded)) {
      return json({ success: false, error: "صورة الشعار غير صالحة أو أكبر من الحد المسموح (350KB)" }, 400);
    }
    const old = channelMeta(catalog, id);
    const logoUrl = WORKER_BASE + "/logo/" + id;
    catalog._meta[id] = { ...old, logoUrl };
    await writeCatalog(env, catalog, {
      ["logo-" + id + ".json"]: { content: JSON.stringify({ mime, base64: encoded }) }
    });
    return json({ success: true, channel: id, logoUrl, logoSizeDp: old.logoSizeDp, logoPosition: old.logoPosition });
  }
  const videos = catalog[id];
  if (method === "GET" && parts.length === 4 && parts[3] === "scenes") {
    const meta = channelMeta(catalog, id);
    if (meta.channelType !== "ad_scene") return json({ success: false, error: "Not an advertising scene channel" }, 409);
    return json({ success: true, channel: id, channelType: "ad_scene", scenes: meta.scenes || [] });
  }
  if (method === "GET" && parts.length === 3) {
    return json({ success: true, channel: id, metadata: channelMeta(catalog, id), videos, videoCount: videos.length });
  }
  if (method === "POST" && parts.length === 5 && parts[3] === "videos" && parts[4] === "reorder") {
    const order = body.order;
    if (!Array.isArray(order) || order.length !== videos.length ||
        order.some(index => !Number.isInteger(index) || index < 0 || index >= videos.length) ||
        new Set(order).size !== videos.length) {
      return json({ success: false, error: "ترتيب الفيديوهات غير صالح" }, 400);
    }
    const reordered = order.map(index => videos[index]);
    catalog[id] = reordered;
    catalog._meta ||= {};
    const oldMeta = channelMeta(catalog, id);
    const remappedSchedule = normalizeProgrammeSchedule(oldMeta.schedule)
      .map(slot => ({ ...slot, videoIndex: order.indexOf(slot.videoIndex) }))
      .filter(slot => slot.videoIndex >= 0);
    catalog._meta[id] = { ...oldMeta, schedule: remappedSchedule };
    await writeCatalog(env, catalog);
    return json({ success: true, channel: id, videoCount: reordered.length });
  }
  const videoIndex = parts.length >= 5 && parts[3] === "videos" ? Number(parts[4]) : null;
  if (method === "POST" && parts.length === 3) {
    if (body.action === "setEnabled" && typeof body.enabled === "boolean") {
      catalog._meta ||= {};
      const old = channelMeta(catalog, id);
      const hasPublishableContent = old.channelType === "ad_scene"
        ? Array.isArray(old.scenes) && old.scenes.length > 0
        : Array.isArray(catalog[id]) && catalog[id].length > 0;
      if (body.enabled && !hasPublishableContent) {
        return json({ success: false, error: "لا يمكن نشر قناة فارغة؛ أضف فيديو أو مشهداً إعلانياً أولاً." }, 409);
      }
      catalog._meta[id] = { ...old, adminActivationProof: body.enabled ? "admin-toggle-v1" : null,
        adminActivated: body.enabled, published: body.enabled, enabled: body.enabled };
      await writeCatalog(env, catalog);
      // Verify the public catalogue after Gist propagation. A single raw-CDN
      // read is not authoritative immediately after PATCH, so retry uncached reads.
      const viewerVisible = await verifyViewerPublication(env, id, body.enabled);
      if (viewerVisible !== body.enabled) {
        return json({ success: false, error: body.enabled
          ? "تم حفظ طلب التفعيل، لكن ظهور القناة للمشاهدين لم يتأكد بعد. أعد المحاولة بعد اكتمال مزامنة الكتالوج."
          : "تم حفظ طلب الإخفاء، لكن اختفاء القناة من قائمة المشاهدين لم يتأكد بعد. أعد المحاولة بعد اكتمال المزامنة." }, 503);
      }
      return json({ success: true, channel: id, enabled: body.enabled, published: body.enabled, viewerVisible });
    }
    // Backward-compatible contract used by current Android client.
    if (body.action !== "append" || !body.video) return json({ success: false, error: "إجراء الإدارة غير مدعوم" }, 400);
    if (videos.length >= MAX_VIDEOS_PER_CHANNEL) return json({ success: false, error: "وصلت القناة إلى الحد الأقصى للفيديوهات" }, 400);
    const candidate = safeVideo(body.video);
    const existingIndex = videos.findIndex(item => item.url === candidate.url);
    if (existingIndex >= 0) {
      return json({ success: true, channel: id, videoCount: videos.length, alreadyExists: true, videoIndex: existingIndex });
    }
    videos.push(candidate);
    await writeCatalog(env, catalog);
    return json({ success: true, channel: id, videoCount: videos.length, alreadyExists: false });
  }
  if (method === "POST" && parts.length === 4 && parts[3] === "videos") {
    if (videos.length >= MAX_VIDEOS_PER_CHANNEL) return json({ success: false, error: "وصلت القناة إلى الحد الأقصى للفيديوهات" }, 400);
    const candidate = safeVideo(body.video || body);
    const existingIndex = videos.findIndex(item => item.url === candidate.url);
    if (existingIndex >= 0) {
      return json({ success: true, channel: id, videoIndex: existingIndex, videoCount: videos.length, alreadyExists: true });
    }
    videos.push(candidate);
    await writeCatalog(env, catalog);
    return json({ success: true, channel: id, videoIndex: videos.length - 1, videoCount: videos.length, alreadyExists: false });
  }
  if (videoIndex !== null && Number.isInteger(videoIndex) && videoIndex >= 0 && videoIndex < videos.length) {
    if (method === "PATCH") {
      videos[videoIndex] = safeVideo({ ...videos[videoIndex], ...body });
      await writeCatalog(env, catalog);
      return json({ success: true, channel: id, videoIndex });
    }
    if (method === "DELETE") {
      videos.splice(videoIndex, 1);
      catalog._meta ||= {};
      const oldMeta = channelMeta(catalog, id);
      const adjustedSchedule = normalizeProgrammeSchedule(oldMeta.schedule)
        .filter(slot => slot.videoIndex !== videoIndex)
        .map(slot => ({ ...slot, videoIndex: slot.videoIndex > videoIndex ? slot.videoIndex - 1 : slot.videoIndex }));
      catalog._meta[id] = { ...oldMeta, schedule: adjustedSchedule };
      await writeCatalog(env, catalog);
      return json({ success: true, channel: id, videoIndex, videoCount: videos.length });
    }
  }
  return json({ success: false, error: "مسار الإدارة غير موجود" }, 404);
}
async function vcdnStablePlayback(env, videoId) {
  if (!/^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i.test(videoId)) {
    return json({ success: false, error: "Invalid VCDN video ID" }, 400);
  }
  let response;
  try {
    response = await fetch("https://embed.vcdn.me/api/bff/player-config/" + encodeURIComponent(videoId), {
      headers: { "Accept": "application/json" },
      cf: { cacheTtl: 0, cacheEverything: false }
    });
  } catch (_) {
    return json({ success: false, error: "Unable to reach VCDN playback configuration" }, 502);
  }
  let config;
  try { config = await response.json(); } catch (_) {
    return json({ success: false, error: "VCDN returned an invalid playback configuration", upstreamStatus: response.status }, 502);
  }
  if (!response.ok) {
    return json({ success: false, error: "VCDN could not create a playback session", upstreamStatus: response.status }, response.status === 404 ? 404 : 502);
  }
  const streamUrl = config.streamUrl || config.playbackUrl ||
    (Array.isArray(config.playbackSources) ? config.playbackSources.find(item => item && item.status === "ready" && item.streamUrl)?.streamUrl : null);
  let parsed;
  try { parsed = new URL(streamUrl); } catch (_) {
    return json({ success: false, error: "VCDN did not return a valid stream URL" }, 502);
  }
  if (parsed.protocol !== "https:" || parsed.hostname !== "cdn.vcdn.me" ||
      !parsed.pathname.startsWith("/stream/" + videoId + "/providers/") ||
      !/\.m3u8$/i.test(parsed.pathname)) {
    return json({ success: false, error: "VCDN returned an unexpected stream URL" }, 502);
  }
  return new Response(null, {
    status: 302,
    headers: {
      "location": parsed.toString(),
      "cache-control": "no-store, no-cache, must-revalidate",
      "access-control-allow-origin": "*",
      "access-control-allow-methods": "GET,OPTIONS"
    }
  });
}

async function vcdnVideoLookup(env, videoId) {
  if (!env.VCDN_API_KEY) {
    return json({ success: false, error: "VCDN_API_KEY secret is not configured" }, 503);
  }
  if (!/^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i.test(videoId)) {
    return json({ success: false, error: "Invalid VCDN video ID" }, 400);
  }

  let upstream;
  try {
    upstream = await fetch("https://cdn.vcdn.me/api/v1/videos/" + encodeURIComponent(videoId), {
      method: "GET",
      headers: {
        "X-API-Key": env.VCDN_API_KEY,
        "Accept": "application/json"
      }
    });
  } catch (_) {
    return json({ success: false, error: "Unable to reach VCDN API" }, 502);
  }

  let payload;
  try {
    payload = await upstream.json();
  } catch (_) {
    return json({ success: false, error: "VCDN returned a non-JSON response", upstreamStatus: upstream.status }, 502);
  }

  if (!upstream.ok) {
    return json({
      success: false,
      error: "VCDN API rejected the video lookup",
      upstreamStatus: upstream.status,
      upstreamMessage: typeof payload.message === "string" ? payload.message.slice(0, 240) : null
    }, upstream.status === 404 ? 404 : 502);
  }

  const data = payload && typeof payload.data === "object" && payload.data ? payload.data : payload;
  const playback = data && typeof data.playback === "object" && data.playback ? data.playback : {};
  const sources = data.playback_sources ?? payload.playback_sources ?? null;
  const candidates = [
    data.playback_url, data.playbackUrl, data.legacy_playback_url,
    playback.hls, playback.url, playback.m3u8,
    payload.playback_url, payload.playbackUrl, payload.legacy_playback_url
  ];
  const collectUrls = (value, depth = 0) => {
    if (depth > 5 || value == null) return [];
    if (typeof value === "string") return /^https:\/\//i.test(value) ? [value] : [];
    if (Array.isArray(value)) return value.flatMap(item => collectUrls(item, depth + 1));
    if (typeof value === "object") return Object.entries(value).flatMap(([key, item]) =>
      /url|hls|m3u8|playback|source|manifest/i.test(key) ? collectUrls(item, depth + 1) : []);
    return [];
  };
  candidates.push(...collectUrls(sources));
  const uniqueCandidates = [...new Set(candidates.filter(value => typeof value === "string" && /^https:\/\//i.test(value)))];
  const legacyPlaybackUrl = typeof data.legacy_playback_url === "string" && /^https:\/\//i.test(data.legacy_playback_url)
    ? data.legacy_playback_url : null;
  const playbackUrl = uniqueCandidates.find(value => /\.m3u8(?:[?#]|$)/i.test(value)) ||
    uniqueCandidates.find(value => /stream|playback|manifest/i.test(value)) ||
    legacyPlaybackUrl || null;
  const embedUrl = data.embed_url || data.embedUrl || payload.embed_url || payload.embedUrl || null;

  if (!playbackUrl) {
    return json({
      success: false,
      error: "VCDN video is ready but no direct HLS URL was found in its playback fields",
      upstreamStatus: upstream.status,
      videoStatus: data.status || payload.status || null,
      playbackSourcesType: Array.isArray(sources) ? "array" : typeof sources,
      playbackSourcesKeys: sources && typeof sources === "object" ? Object.keys(sources).slice(0, 20) : [],
      legacyPlaybackUrlPresent: Boolean(data.legacy_playback_url),
      ingestHlsPreviewAvailable: Boolean(data.ingest_hls_preview_available),
      responseKeys: Object.keys(data || {}).slice(0, 30)
    }, 422);
  }

  let embedInspection = null;
  if (typeof embedUrl === "string" && /^https:\/\/embed\.vcdn\.me\//i.test(embedUrl)) {
    try {
      const pageResponse = await fetch(embedUrl, { headers: { "Accept": "text/html" } });
      const html = await pageResponse.text();
      const scriptPaths = [...html.matchAll(/<script[^>]+src=["']([^"']+)["']/gi)]
        .map(match => new URL(match[1], embedUrl).toString()).slice(0, 8);
      const htmlMedia = [...html.matchAll(/(?:src|href)=["']([^"']+\.(?:m3u8|mp4|mpd)(?:\?[^"']*)?)["']/gi)]
        .map(match => new URL(match[1], embedUrl).toString()).slice(0, 20);
      const bffPaths = {
        config: "/api/bff/player-config/" + encodeURIComponent(videoId),
        playback: "/api/bff/playback/" + encodeURIComponent(videoId)
      };
      const bffResults = {};
      for (const [name, path] of Object.entries(bffPaths)) {
        try {
          const response = await fetch(new URL(path, "https://embed.vcdn.me").toString(), {
            headers: { "Accept": "application/json, */*" }
          });
          const bodyText = await response.text();
          let body = null;
          try { body = JSON.parse(bodyText); } catch (_) {}
          bffResults[name] = { status: response.status, contentType: response.headers.get("content-type"), body: body ?? bodyText.slice(0, 6000) };
        } catch (error) {
          bffResults[name] = { error: String(error && error.message || error).slice(0, 240) };
        }
      }
      const htmlContextTerms = ["playbackPath", "configUrl", "videoRef", "playback", "manifest", "__next_f.push"];
      const htmlContexts = [];
      for (const term of htmlContextTerms) {
        let at = -1;
        let count = 0;
        while ((at = html.indexOf(term, at + 1)) >= 0 && count++ < 5) {
          htmlContexts.push({ term, text: html.slice(Math.max(0, at - 350), Math.min(html.length, at + 900)) });
        }
      }
      const inlineScripts = [...html.matchAll(/<script[^>]*>([\s\S]*?)<\/script>/gi)]
        .map(match => match[1]).filter(value => value && value.length > 0).map(value => value.slice(0, 120000));
      const inlinePlaybackRefs = [];
      for (const script of inlineScripts) {
        for (const value of script.split(/["']/)) {
          if (value.startsWith("/") || value.includes("playback") || value.includes("manifest") || value.includes("configUrl")) {
            inlinePlaybackRefs.push(value.slice(0, 260));
          }
        }
      }
      const scriptFindings = [];
      for (const scriptUrl of scriptPaths.slice(0, 8)) {
        try {
          const scriptResponse = await fetch(scriptUrl);
          const scriptText = (await scriptResponse.text()).slice(0, 800000);
          const urls = [...new Set((scriptText.match(/https?:\\?\/\\?\/[^"'\\s<>]+/g) || [])
            .map(value => value.replace(/\\\//g, "/").replace(/[),;]+$/, ""))
            .filter(value => /vcdn|m3u8|mp4|manifest|playback|stream/i.test(value)))].slice(0, 20);
          const mediaRefs = [...new Set((scriptText.match(/[^"'\\s<>]{0,120}(?:m3u8|mp4|masterUrl|playbackUrl|manifest)[^"'\\s<>]{0,180}/gi) || []))].slice(0, 20);
          const contextTerms = ["Could not load playback manifest", "playbackPath", "playbackPath:", "playbackPath=", "videoRef", "fetch(", "XMLHttpRequest", "manifestUrl", "playback_sources", "masterUrl", "sourceUrl"];
          const contexts = [];
          for (const term of contextTerms) {
            let at = -1;
            let count = 0;
            while ((at = scriptText.indexOf(term, at + 1)) >= 0 && count++ < 3) {
              contexts.push({ term, text: scriptText.slice(Math.max(0, at - 260), Math.min(scriptText.length, at + 520)) });
            }
          }
          const routeRefs = [...new Set(scriptText.split(/["']/).filter(value => value.startsWith("/") || value.startsWith("http") || value.includes("manifest") || value.includes("playback") || value.includes("stream") || value.includes("api/")).map(value => value.slice(0, 260)))].slice(0, 50);
          const playbackPathContexts = [];
          let playbackAt = -1;
          while ((playbackAt = scriptText.indexOf("playbackPath", playbackAt + 1)) >= 0 && playbackPathContexts.length < 12) {
            playbackPathContexts.push(scriptText.slice(Math.max(0, playbackAt - 900), Math.min(scriptText.length, playbackAt + 1500)));
          }
          if (urls.length || mediaRefs.length || contexts.length || routeRefs.length) scriptFindings.push({ scriptUrl, status: scriptResponse.status, urls, mediaRefs, contexts: contexts.slice(0, 18), playbackPathContexts, routeRefs });
        } catch (error) {
          scriptFindings.push({ scriptUrl, error: String(error && error.message || error).slice(0, 160) });
        }
      }
      embedInspection = {
        status: pageResponse.status,
        contentType: pageResponse.headers.get("content-type"),
        htmlLength: html.length,
        title: (() => {
          const start = html.toLowerCase().indexOf("<title");
          if (start < 0) return null;
          const openEnd = html.indexOf(">", start);
          const close = html.toLowerCase().indexOf("</title>", openEnd + 1);
          return openEnd >= 0 && close > openEnd
            ? html.slice(openEnd + 1, close).replace(/<[^>]+>/g, "").slice(0, 160)
            : null;
        })(),
        scriptPaths,
        htmlMedia,
        bffResults,
        htmlContexts,
        inlinePlaybackRefs: [...new Set(inlinePlaybackRefs)].slice(0, 60),
        scriptFindings
      };
    } catch (error) {
      embedInspection = { error: String(error && error.message || error).slice(0, 240) };
    }
  }

  let playbackProbe = null;
  try {
    const probeResponse = await fetch(playbackUrl, {
      method: "GET",
      headers: { "Range": "bytes=0-1023" }
    });
    playbackProbe = {
      status: probeResponse.status,
      ok: probeResponse.ok,
      contentType: probeResponse.headers.get("content-type"),
      contentLength: probeResponse.headers.get("content-length"),
      acceptRanges: probeResponse.headers.get("accept-ranges"),
      contentRange: probeResponse.headers.get("content-range"),
      finalUrl: probeResponse.url || playbackUrl
    };
    if (probeResponse.body) await probeResponse.body.cancel();
  } catch (error) {
    playbackProbe = { error: String(error && error.message || error).slice(0, 240) };
  }

  return json({
    success: true,
    videoId,
    videoStatus: data.status || payload.status || null,
    playbackUrl,
    embedUrl,
    diagnostic: {
      playbackSources: sources,
      legacyPlaybackUrl: data.legacy_playback_url || null,
      playbackReady: data.playback_ready ?? null,
      ingestHlsPreviewAvailable: data.ingest_hls_preview_available ?? null,
      playbackProbe,
      embedInspection
    }
  });
}

async function handleRequest(request, env) {
  const url = new URL(request.url);
  if (request.method === "OPTIONS") return new Response(null, { status: 204, headers: corsHeaders() });
  const logoMatch = url.pathname.match(/^\/logo\/([1-9]\d{0,5})$/);
  if (logoMatch && request.method === "GET") {
    try {
      const response = await fetch(GIST_API, { headers: { "Accept": "application/vnd.github+json", "User-Agent": "RAMI-TV-Worker" } });
      if (!response.ok) return json({ success: false, error: "Logo storage unavailable" }, 502);
      const gist = await response.json();
      const file = gist.files?.["logo-" + logoMatch[1] + ".json"];
      if (!file || typeof file.content !== "string") return json({ success: false, error: "Logo not found" }, 404);
      const stored = JSON.parse(file.content);
      const binary = atob(stored.base64);
      const bytes = Uint8Array.from(binary, char => char.charCodeAt(0));
      if (bytes.byteLength > 350 * 1024) return json({ success: false, error: "Logo too large" }, 413);
      return new Response(bytes, { headers: { "content-type": stored.mime, "cache-control": "public, max-age=300", "access-control-allow-origin": "*" } });
    } catch (error) {
      return json({ success: false, error: error.message || "Logo unavailable" }, 502);
    }
  }
  const stableVcdnMatch = url.pathname.match(/^\/vcdn\/play\/([^/]+)$/);
  if (stableVcdnMatch && request.method === "GET") {
    return vcdnStablePlayback(env, decodeURIComponent(stableVcdnMatch[1]));
  }
  const vcdnMatch = url.pathname.match(/^\/vcdn\/video\/([^/]+)$/);
  if (vcdnMatch && request.method === "GET") {
    return vcdnVideoLookup(env, decodeURIComponent(vcdnMatch[1]));
  }
  if (url.pathname === "/health" && request.method === "GET") {
    return json({ success: true, service: "RAMI TV Worker", status: "running", serverTimeMs: Date.now() });
  }
  if (url.pathname === "/api/channels" && request.method === "GET") {
    try {
      const catalog = await fetchCatalog(env);
      const result = summarize(catalog);
      // Channel publication is mutable admin state. fetchCatalog reads the Gist
      // with a unique query key and cacheTtl:0, so enable/hide changes are visible
      // on the next request without any cache invalidation.
      return json({ success: true, ...result, channelCount: result.channels.length, serverTimeMs: Date.now() });
    } catch (error) {
      return json({ success: false, error: error.message || "Catalog unavailable" }, 502);
    }
  }
  const sceneMatch = url.pathname.match(/^\/api\/channel\/([^/]+)\/scenes$/);
  if (sceneMatch && request.method === "GET") {
    const id = channelId(sceneMatch[1]);
    if (!id) return json({ success: false, error: "Invalid channel" }, 400);
    try {
      const catalog = await fetchCatalog(env);
      const meta = channelMeta(catalog, id);
      if (meta.channelType !== "ad_scene" || !meta.scenes.length || meta.published !== true)
        return json({ success: false, error: "Advertising scene channel unavailable" }, 404);
      return json({ success: true, channel: id, channelType: "ad_scene", scenes: meta.scenes, serverTimeMs: Date.now() });
    } catch (error) {
      return json({ success: false, error: error.message || "Scene playback unavailable" }, 502);
    }
  }
  const playbackMatch = url.pathname.match(/^\/api\/channel\/([^/]+)$/);
  if (playbackMatch && request.method === "GET") {
    const id = channelId(playbackMatch[1]);
    if (!id) return json({ success: false, error: "Invalid channel" }, 400);
    try {
      const catalog = await fetchCatalog(env);
      const meta = channelMeta(catalog, id);
      if (meta.channelType === "ad_scene") return json({ success: false, error: "Use the advertising scenes endpoint" }, 409);
      if (!catalog[id] || !catalog[id].length || meta.published !== true) {
        return json({ success: false, error: "Channel unavailable" }, 404);
      }
      return json(playback(catalog, id));
    } catch (error) {
      return json({ success: false, error: error.message || "Playback unavailable" }, 502);
    }
  }
  if (url.pathname === "/admin/session" && request.method === "POST") {
    return createAdminSession(request, env);
  }
  if (url.pathname.startsWith("/admin/")) {
    try {
      return await adminRoute(request, env, url, url.pathname.split("/").filter(Boolean));
    } catch (error) {
      return json({ success: false, error: error.message || "Admin operation failed" }, 400);
    }
  }
  return json({ success: false, error: "Not Found" }, 404);
}
export default { fetch: handleRequest };
export { handleRequest, normalizeCatalog, summarize, playback, safeVideo };
