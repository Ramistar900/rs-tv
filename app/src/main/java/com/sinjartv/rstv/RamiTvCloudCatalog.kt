package com.sinjartv.rstv

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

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
        require(root.optBoolean("success")) { "RAMI TV catalog request failed" }
        // Accept both the current Worker catalog contract (an object keyed by
        // channel number) and the older deployed Worker response (an array of
        // { channel, videoCount, totalDuration } summaries).
        val objectChannels = root.optJSONObject("channels")
        val arrayChannels = root.optJSONArray("channels")
        val channelIds = when {
            objectChannels != null -> objectChannels.keys().asSequence()
                .filter { id ->
                    id.toIntOrNull()?.let { it > 0 } == true &&
                        (objectChannels.optJSONObject(id)?.optInt("videoCount", 0) ?: 0) > 0
                }
                .toList()
            arrayChannels != null -> (0 until arrayChannels.length()).mapNotNull { index ->
                val item = arrayChannels.optJSONObject(index) ?: return@mapNotNull null
                val numericId = item.optString("channel").toIntOrNull()
                    ?.takeIf { it > 0 } ?: return@mapNotNull null
                numericId.takeIf { item.optInt("videoCount", 0) > 0 }?.toString()
            }
            else -> emptyList()
        }

        return channelIds.distinct()
            .mapNotNull { id ->
                val numericId = id.toIntOrNull() ?: return@mapNotNull null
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
            .sortedBy { it.tvgId?.removePrefix("rami-cloud-")?.toIntOrNull() ?: Int.MAX_VALUE }
            .toList()
    }

    fun loadPlayback(channelId: String): RamiTvCloudPlayback {
        require(channelId.matches(Regex("\\d{1,6}"))) { "Invalid RAMI TV channel ID" }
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
                val uri = runCatching { URI(mediaUrl) }.getOrNull()
                    ?: throw IllegalArgumentException("Invalid RAMI TV media URL")
                val host = uri.host?.lowercase().orEmpty()
                require(uri.scheme.equals("https", true) &&
                    (host == "archive.org" || host.endsWith(".archive.org")) &&
                    uri.userInfo == null) { "Unsupported RAMI TV media host" }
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
        require(channelId.matches(Regex("\\d{1,6}"))) { "رقم القناة غير صالح" }
        val uri = runCatching { URI(mediaUrl) }.getOrNull()
            ?: throw IllegalArgumentException("رابط الفيديو غير صالح")
        val host = uri.host?.lowercase().orEmpty()
        require(uri.scheme.equals("https", true) &&
            (host == "archive.org" || host.endsWith(".archive.org")) &&
            uri.userInfo == null) { "استخدم رابط HTTPS مباشر من Archive.org" }
        require(durationSeconds.isFinite() && durationSeconds > 0.0) {
            "مدة الفيديو غير صالحة"
        }

        val payload = JSONObject().apply {
            put("action", "append")
            put("video", JSONObject().apply {
                put("url", mediaUrl)
                put("duration", durationSeconds)
                put("type", if (uri.path.orEmpty().lowercase().endsWith(".m3u8")) "hls" else "mp4")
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
