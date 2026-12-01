package com.sinjartv.rstv

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

internal fun isSupportedRamiTvMediaUrl(mediaUrl: String): Boolean {
    val uri = runCatching { URI(mediaUrl) }.getOrNull() ?: return false
    val host = uri.host?.lowercase().orEmpty()
    val archiveHost = host == "archive.org" || host.endsWith(".archive.org")
    val stableWorkerHosts = setOf(
        "ramitv.taimd359.workers.dev",
        "rami-tv-worker-test-20261129.taimd359.workers.dev"
    )
    val stableVcdnPath = Regex("^/vcdn/play/[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$", RegexOption.IGNORE_CASE)
    val stableVcdn = host in stableWorkerHosts && stableVcdnPath.matches(uri.path.orEmpty()) &&
        uri.rawQuery == null && uri.rawFragment == null
    return uri.scheme.equals("https", true) && uri.userInfo == null && uri.port == -1 &&
        (archiveHost || stableVcdn)
}

internal fun ramiTvMediaType(mediaUrl: String): String {
    val uri = runCatching { URI(mediaUrl) }.getOrNull() ?: return "mp4"
    val host = uri.host?.lowercase().orEmpty()
    return if (uri.path.orEmpty().lowercase().endsWith(".m3u8") ||
        host == "ramitv.taimd359.workers.dev" ||
        host == "rami-tv-worker-test-20261129.taimd359.workers.dev") "hls" else "mp4"
}

/**
 * Parse both supported public Worker catalog response shapes:
 * - object keyed by channel number (new Worker)
 * - array of channel summaries (currently deployed Worker)
 */
internal fun parseRamiTvCloudChannelIds(root: JSONObject): List<String> {
    fun validChannelId(raw: String): String? =
        raw.toIntOrNull()?.takeIf { it in 1..20 }?.toString()
    require(root.optBoolean("success")) { "RAMI TV catalog request failed" }
    val objectChannels = root.optJSONObject("channels")
    val arrayChannels = root.optJSONArray("channels")
    val ids = when {
        objectChannels != null -> objectChannels.keys().asSequence()
            .filter { id ->
                validChannelId(id) != null &&
                    (objectChannels.optJSONObject(id)?.optInt("videoCount", 0) ?: 0) > 0
            }
            .toList()
        arrayChannels != null -> (0 until arrayChannels.length()).mapNotNull { index ->
            val item = arrayChannels.optJSONObject(index) ?: return@mapNotNull null
            val numericId = validChannelId(item.optString("channel"))
                ?: return@mapNotNull null
            numericId.takeIf { item.optInt("videoCount", 0) > 0 }?.toString()
        }
        else -> emptyList()
    }
    return ids.mapNotNull(::validChannelId)
        .distinct()
        .sortedBy { it.toInt() }
}

internal data class RamiTvCloudVideo(
    val url: String,
    val durationSeconds: Double,
    val type: String,
    val title: String
)

internal data class RamiTvCloudPlayback(
    val channelId: String,
    val videos: List<RamiTvCloudVideo>,
    val itemIndex: Int,
    val offsetSeconds: Double,
    val serverTimeMs: Long
)

/**
 * Read-only client for the shared RAMI TV Worker.
 * Channel metadata is fetched on app start and periodically at a low rate.
 * Playback metadata is fetched once when a viewer opens a RAMI TV channel.
 */
internal object RamiTvCloudCatalog {
    private const val WORKER_BASE = "https://ramitv.taimd359.workers.dev"
    private const val MAX_RESPONSE_CHARS = 1_000_000

    fun loadChannels(): List<RSTVChannel> {
        val root = requestJson("$WORKER_BASE/api/channels")
        return parseRamiTvCloudChannelIds(root).map { id ->
            val numericId = id.toInt()
            RSTVChannel(
                name = "RAMİ TV $numericId",
                tvgId = "rami-cloud-$numericId",
                group = "RAMİ TV",
                logoUrl = null,
                streamUrl = "$WORKER_BASE/api/channel/$numericId",
                sourceIds = setOf("rami-cloud-tv"),
                sourceNames = setOf("RAMİ TV"),
                sourceProviders = setOf("RAMİ TV")
            )
        }
    }

    fun loadPlayback(channelId: String): RamiTvCloudPlayback {
        require(channelId.toIntOrNull()?.let { it in 1..20 && channelId == it.toString() } == true) { "Invalid RAMI TV channel ID (allowed: 1-20)" }
        val startedAtMs = System.currentTimeMillis()
        val root = requestJson("$WORKER_BASE/api/channel/$channelId")
        val receivedAtMs = System.currentTimeMillis()
        require(root.optBoolean("success")) { root.optString("error", "RAMI TV playback unavailable") }

        val array = root.optJSONArray("videos")
            ?: throw IllegalStateException("RAMI TV playlist is missing")
        require(array.length() in 1..500) { "RAMI TV playlist size is invalid" }

        val videos = buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val mediaUrl = item.optString("url").trim()
                val duration = item.optDouble("duration", Double.NaN)
                val type = item.optString("type", "mp4").lowercase()
                require(isSupportedRamiTvMediaUrl(mediaUrl)) { "Unsupported RAMI TV media host" }
                require(duration.isFinite() && duration > 0.0) { "Invalid RAMI TV video duration" }
                require(type == "mp4" || type == "hls") { "Unsupported RAMI TV media type" }
                add(RamiTvCloudVideo(mediaUrl, duration, type, item.optString("title")))
            }
        }
        require(videos.isNotEmpty()) { "RAMI TV playlist is empty" }

        val index = root.optInt("itemIndex", -1)
        require(index in videos.indices) { "RAMI TV current item is invalid" }

        // Add approximately half the request round-trip time to compensate for
        // network transit without relying on the device wall clock being correct.
        val networkDelaySeconds = ((receivedAtMs - startedAtMs).coerceAtLeast(0L) / 2.0) / 1000.0
        var adjustedIndex = index
        var adjustedOffset = root.optDouble("offsetSeconds", 0.0) + networkDelaySeconds
        var guard = 0
        while (adjustedOffset >= videos[adjustedIndex].durationSeconds && guard < videos.size) {
            adjustedOffset -= videos[adjustedIndex].durationSeconds
            adjustedIndex = (adjustedIndex + 1) % videos.size
            guard++
        }

        return RamiTvCloudPlayback(
            channelId = channelId,
            videos = videos,
            itemIndex = adjustedIndex,
            offsetSeconds = adjustedOffset.coerceAtLeast(0.0),
            serverTimeMs = root.optLong("serverTimeMs", 0L)
        )
    }

    fun appendVideo(
        adminToken: String,
        channelId: String,
        mediaUrl: String,
        durationSeconds: Double
    ): String {
        require(adminToken.length >= 32) { "رمز إدارة Worker غير صالح" }
        require(channelId.toIntOrNull()?.let { it in 1..20 && channelId == it.toString() } == true) { "رقم القناة يجب أن يكون من 1 إلى 20" }
        require(isSupportedRamiTvMediaUrl(mediaUrl)) {
            "استخدم رابط HTTPS من Archive.org أو رابط VCDN الثابت المعتمد"
        }
        require(durationSeconds.isFinite() && durationSeconds > 0.0) {
            "مدة الفيديو غير صالحة"
        }

        val payload = JSONObject().apply {
            put("action", "append")
            put("video", JSONObject().apply {
                put("url", mediaUrl)
                put("duration", durationSeconds)
                put("type", ramiTvMediaType(mediaUrl))
            })
        }
        val connection = (URL("$WORKER_BASE/admin/channel/$channelId").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 15_000
            doOutput = true
            setRequestProperty("Authorization", "Bearer $adminToken")
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
        }
        try {
            connection.outputStream.use {
                it.write(payload.toString().toByteArray(Charsets.UTF_8))
            }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            require(body.length <= 16_384) { "Worker response is too large" }
            val result = runCatching { JSONObject(body) }.getOrNull()
            if (status !in 200..299 || result?.optBoolean("success") != true) {
                throw IllegalStateException(result?.optString("error")?.takeIf { it.isNotBlank() }
                    ?: "Worker HTTP $status")
            }
            return "تمت إضافة الفيديو إلى RAMİ TV $channelId"
        } finally {
            connection.disconnect()
        }
    }

    private fun requestJson(address: String): JSONObject {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 12_000
            useCaches = false
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Cache-Control", "no-cache")
        }
        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            require(body.length <= MAX_RESPONSE_CHARS) { "RAMI TV response is too large" }
            require(status in 200..299) { "RAMI TV Worker HTTP $status: $body" }
            return JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }
}
