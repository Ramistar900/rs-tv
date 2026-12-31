package com.sinjartv.rstv

import com.rami.client.remote.RoyalRemoteServerEndpoint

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
    val serverTimeMs: Long,
    val scheduled: Boolean = false,
    val scheduleKey: String = ""
)

internal data class RamiAdScene(
    val id: String,
    val type: String,
    val title: String,
    val durationSeconds: Int,
    val backgroundColor: String,
    val textColor: String,
    val text: String,
    val subtitle: String,
    val fontSize: Int,
    val alignment: String,
    val verticalPosition: String,
    val mediaUrl: String?,
    val rows: List<List<String>>,
    val headerRow: Boolean,
    val cellBackground: String,
    val headerBackground: String
)

internal data class RamiTvAdminChannel(
    val channel: String,
    val enabled: Boolean,
    val activationRequired: Boolean = false,
    val videoCount: Int,
    val channelType: String = "video",
    val sceneCount: Int = 0,
    val name: String = "",
    val logoUrl: String? = null,
    val logoSizeDp: Int = 96,
    val logoPosition: String = "top_right",
    val logoAnimation: String = "none",
    val tickerBackground: String = "black",
    val tickerShape: String = "rounded",
    val tickerText: String = "",
    val tickerTextSizeSp: Int = 14,
    val tickerEnabled: Boolean = true,
    val liveTagEnabled: Boolean = true,
    val liveTagMode: String = "live",
    val logo2Url: String? = null,
    val logo2SizeDp: Int = 80,
    val logo2Position: String = "top_left",
    val logo2Animation: String = "none",
    val clockTransparent: Boolean = false,
    val liveTransparent: Boolean = false,
    val clockEnabled: Boolean = true,
    val clockBackground: String = "black",
    val clockTextColor: String = "white",
    val clockShape: String = "rounded",
    val clockTextSizeSp: Int = 13,
    val schedule: List<RamiTvProgrammeSlot> = emptyList()
)

internal data class RamiTvProgrammeSlot(
    val videoIndex: Int,
    val startTime: String,
    val weekdays: List<Int> = (0..6).toList()
)

/**
 * Read-only client for the shared RAMI TV Worker.
 * Channel metadata is fetched on app start and periodically at a low rate.
 * Playback metadata is fetched once when a viewer opens a RAMI TV channel.
 */
internal object RamiTvCloudCatalog {
    private const val DEFAULT_WORKER_BASE = "https://ramitv.taimd359.workers.dev"
    private val workerBase: String
        get() = RoyalRemoteServerEndpoint.catalogWorkerUrl
            .takeIf { it.startsWith("https://", ignoreCase = true) }
            ?.trimEnd('/')
            ?: DEFAULT_WORKER_BASE
    private const val MAX_RESPONSE_CHARS = 1_000_000

    private fun isStableVcdnUri(uri: URI): Boolean {
        val host = uri.host?.lowercase().orEmpty()
        val stablePath = Regex(
            "^/vcdn/play/[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$",
            RegexOption.IGNORE_CASE
        ).matches(uri.path.orEmpty())
        val configuredWorkerHost = runCatching { URI(workerBase).host?.lowercase() }.getOrNull()
        return host == configuredWorkerHost && stablePath &&
            uri.rawQuery == null && uri.rawFragment == null && (uri.port == -1 || uri.port == 443)
    }

    private fun isSupportedMediaUri(uri: URI): Boolean {
        val host = uri.host?.lowercase().orEmpty()
        val archiveUrl = host == "archive.org" || host.endsWith(".archive.org")
        return uri.scheme.equals("https", true) && uri.userInfo == null &&
            (uri.port == -1 || uri.port == 443) &&
            (archiveUrl || isStableVcdnUri(uri))
    }

    fun loadChannels(context: android.content.Context? = null): List<RSTVChannel> {
        val root = runCatching { requestJson("$workerBase/api/channels") }.getOrElse { networkError ->
            val cachedJson = context?.getSharedPreferences("rami_tv_cloud_catalog", android.content.Context.MODE_PRIVATE)
                ?.getString("channels_json", null)
                ?: throw networkError
            JSONObject(cachedJson)
        }
        require(root.optBoolean("success")) { "RAMI TV catalog request failed" }
        val workerTimeOffsetMs = root.optLong("serverTimeMs", System.currentTimeMillis()) - System.currentTimeMillis()
        if (context != null) {
            context.getSharedPreferences("rami_tv_cloud_catalog", android.content.Context.MODE_PRIVATE)
                .edit().putString("channels_json", root.toString()).apply()
        }
        val channelArray = root.optJSONArray("channels")
        val channelObject = root.optJSONObject("channels")
        val entries = if (channelArray != null) {
            (0 until channelArray.length()).mapNotNull { index ->
                channelArray.optJSONObject(index)?.let { it.optString("channel") to it }
            }
        } else {
            channelObject?.keys()?.asSequence()?.mapNotNull { id ->
                channelObject.optJSONObject(id)?.let { id to it }
            }?.toList().orEmpty()
        }
        return entries.mapNotNull { (id, item) ->
            val channelType = item.optString("channelType", "video")
            val sceneCount = item.optInt("sceneCount", 0)
            if (channelType == "ad_scene" && sceneCount <= 0) return@mapNotNull null
            if (channelType != "ad_scene" && item.optInt("videoCount", 0) <= 0) return@mapNotNull null
            val numericId = id.toIntOrNull() ?: return@mapNotNull null
            RSTVChannel(
                name = item.optString("name", "RAMİ TV $numericId"),
                tvgId = if (channelType == "ad_scene") "rami-ad-scene-$numericId" else "rami-cloud-$numericId",
                group = "RAMİ TV",
                logoUrl = item.optString("logoUrl").takeIf { it.startsWith("https://") },
                streamUrl = if (channelType == "ad_scene") "$workerBase/api/channel/$numericId/scenes"
                    else "$workerBase/api/channel/$numericId",
                logoSizeDp = item.optInt("logoSizeDp", 96).coerceIn(48, 180),
                logoPosition = item.optString("logoPosition")
                    .takeIf { it in setOf("top_left", "top_right", "above_clock") } ?: "top_right",
                logoAnimation = item.optString("logoAnimation", "none"),
                tickerBackground = item.optString("tickerBackground", "black"),
                tickerShape = item.optString("tickerShape", "rounded"),
                tickerText = item.optString("tickerText", ""),
                tickerTextSizeSp = item.optInt("tickerTextSizeSp", 14).coerceIn(10, 28),
                tickerEnabled = item.optBoolean("tickerEnabled", true),
                liveTagEnabled = item.optBoolean("liveTagEnabled", true),
                liveTagMode = item.optString("liveTagMode", "live").let { if (it == "rerun") "rerun" else "live" },
                logo2Url = item.optString("logo2Url").takeIf { it.startsWith("https://") },
                logo2SizeDp = item.optInt("logo2SizeDp", 80),
                logo2Position = item.optString("logo2Position", "top_left"),
                logo2Animation = item.optString("logo2Animation", "none"),
                clockTransparent = item.optBoolean("clockTransparent", false),
                liveTransparent = item.optBoolean("liveTransparent", false),
                clockEnabled = item.optBoolean("clockEnabled", true),
                clockBackground = item.optString("clockBackground", "black"),
                clockTextColor = item.optString("clockTextColor", "white"),
                clockShape = item.optString("clockShape", "rounded"),
                clockTextSizeSp = item.optInt("clockTextSizeSp", 13).coerceIn(9, 22),
                serverTimeOffsetMs = workerTimeOffsetMs,
                sourceIds = if (channelType == "ad_scene") setOf("rami-ad-scene") else setOf("rami-cloud-tv"),
                sourceNames = setOf("RAMİ TV"),
                sourceProviders = setOf("RAMİ TV")
            )
        }.sortedBy { it.tvgId?.removePrefix("rami-cloud-")?.toIntOrNull() ?: Int.MAX_VALUE }
    }

    fun loadAdScenes(channelId: String): List<RamiAdScene> {
        require(channelId.matches(Regex("\\d{1,6}"))) { "Invalid RAMI advertising channel ID" }
        val root = requestJson("$workerBase/api/channel/$channelId/scenes")
        require(root.optBoolean("success")) { root.optString("error", "RAMI advertising scenes unavailable") }
        require(root.optString("channelType") == "ad_scene") { "This channel is not an advertising scene channel" }
        val array = root.optJSONArray("scenes") ?: throw IllegalStateException("Advertising scenes are missing")
        require(array.length() in 1..100) { "Advertising scene count is invalid" }
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val type = item.optString("type")
                require(type in setOf("image", "gif", "video", "text", "table")) { "Unsupported advertising scene type" }
                val duration = item.optInt("durationSeconds", 0)
                require(duration in 1..86400)
                if (type == "video") require(duration <= 300) { "Invalid advertising scene duration" }
                if (type == "video") require(duration <= 300) { "Advertising videos must be 5 minutes or shorter" }
                val rowsArray = item.optJSONArray("rows")
                val rows = if (rowsArray == null) emptyList() else buildList {
                    for (rowIndex in 0 until rowsArray.length()) {
                        val row = rowsArray.optJSONArray(rowIndex) ?: continue
                        add((0 until row.length()).map { row.optString(it) })
                    }
                }
                val mediaUrl = item.optString("mediaUrl").takeIf { it.startsWith("https://") }
                if (type in setOf("image", "gif", "video")) require(mediaUrl != null) { "Scene media URL is missing" }
                if (type == "table") require(rows.isNotEmpty() && rows.all { it.size == rows.first().size }) { "Scene table is invalid" }
                add(RamiAdScene(
                    id = item.optString("id", "scene-${index + 1}"),
                    type = type,
                    title = item.optString("title"),
                    durationSeconds = duration,
                    backgroundColor = item.optString("backgroundColor", "#08090C"),
                    textColor = item.optString("textColor", "#FFFFFF"),
                    text = item.optString("text"),
                    subtitle = item.optString("subtitle"),
                    fontSize = item.optInt("fontSize", 32).coerceIn(12, 96),
                    alignment = item.optString("alignment", "center"),
                    verticalPosition = item.optString("verticalPosition", "center"),
                    mediaUrl = mediaUrl,
                    rows = rows,
                    headerRow = item.optBoolean("headerRow", true),
                    cellBackground = item.optString("cellBackground", "#202020"),
                    headerBackground = item.optString("headerBackground", "#B89445")
                ))
            }
        }.also { require(it.isNotEmpty()) { "Advertising scene playlist is empty" } }
    }

    fun loadAdminAdScenes(sessionToken: String, channelId: String): List<RamiAdScene> {
        require(sessionToken.length >= 32) { "جلسة الإدارة غير صالحة" }
        require(channelId.matches(Regex("[1-9]\\d{0,5}"))) { "رقم القناة غير صالح" }
        val root = requestAdminJson("$workerBase/admin/channel/$channelId/scenes", sessionToken, "GET")
        require(root.optBoolean("success")) { root.optString("error", "تعذر تحميل مشاهد القناة") }
        require(root.optString("channelType") == "ad_scene") { "هذه ليست قناة إعلانية" }
        val array = root.optJSONArray("scenes") ?: throw IllegalStateException("مشاهد القناة غير موجودة")
        require(array.length() <= 100) { "عدد المشاهد غير صالح" }
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val type = item.optString("type")
                require(type in setOf("image", "gif", "video", "text", "table"))
                val duration = item.optInt("durationSeconds", 0)
                require(duration in 1..86400)
                val rowsArray = item.optJSONArray("rows")
                val rows = if (rowsArray == null) emptyList() else buildList {
                    for (rowIndex in 0 until rowsArray.length()) {
                        val row = rowsArray.optJSONArray(rowIndex) ?: continue
                        add((0 until row.length()).map { row.optString(it) })
                    }
                }
                add(RamiAdScene(
                    id = item.optString("id", "scene-${index + 1}"),
                    type = type,
                    title = item.optString("title"),
                    durationSeconds = duration,
                    backgroundColor = item.optString("backgroundColor", "#08090C"),
                    textColor = item.optString("textColor", "#FFFFFF"),
                    text = item.optString("text"),
                    subtitle = item.optString("subtitle"),
                    fontSize = item.optInt("fontSize", 32).coerceIn(12, 96),
                    alignment = item.optString("alignment", "center"),
                    verticalPosition = item.optString("verticalPosition", "center"),
                    mediaUrl = item.optString("mediaUrl").takeIf { it.startsWith("https://") },
                    rows = rows,
                    headerRow = item.optBoolean("headerRow", true),
                    cellBackground = item.optString("cellBackground", "#202020"),
                    headerBackground = item.optString("headerBackground", "#B89445")
                ))
            }
        }
    }

    fun saveAdScenes(sessionToken: String, channelId: String, scenes: List<RamiAdScene>): String {
        require(sessionToken.length >= 32) { "جلسة الإدارة غير صالحة" }
        require(channelId.matches(Regex("[1-9]\\d{0,5}"))) { "رقم القناة غير صالح" }
        require(scenes.size in 1..100) { "أضف مشهداً واحداً على الأقل" }
        val payload = org.json.JSONArray()
        scenes.forEach { scene ->
            require(scene.type in setOf("image", "gif", "video", "text", "table"))
            require(scene.durationSeconds in 1..86400)
            if (scene.type == "video") require(scene.durationSeconds <= 300) { "الفيديو الإعلاني يجب ألا يتجاوز 5 دقائق" }
            payload.put(JSONObject().apply {
                put("id", scene.id)
                put("type", scene.type)
                put("title", scene.title)
                put("durationSeconds", scene.durationSeconds)
                put("backgroundColor", scene.backgroundColor)
                put("textColor", scene.textColor)
                put("text", scene.text)
                put("subtitle", scene.subtitle)
                put("fontSize", scene.fontSize)
                put("alignment", scene.alignment)
                put("verticalPosition", scene.verticalPosition)
                scene.mediaUrl?.let { put("mediaUrl", it) }
                if (scene.type == "table") {
                    put("rows", org.json.JSONArray().apply {
                        scene.rows.forEach { row -> put(org.json.JSONArray(row)) }
                    })
                    put("headerRow", scene.headerRow)
                    put("cellBackground", scene.cellBackground)
                    put("headerBackground", scene.headerBackground)
                }
            })
        }
        val result = requestAdminJson(
            "$workerBase/admin/channel/$channelId", sessionToken, "PATCH",
            JSONObject().put("channelType", "ad_scene").put("scenes", payload)
        )
        require(result.optBoolean("success")) { result.optString("error", "تعذر حفظ مشاهد القناة") }
        return "تم حفظ ${scenes.size} مشهد إعلاني للقناة $channelId"
    }

    fun loadPlayback(channelId: String): RamiTvCloudPlayback {
        require(channelId.matches(Regex("\\d{1,6}"))) { "Invalid RAMI TV channel ID" }
        val startedAtMs = System.currentTimeMillis()
        val root = requestJson("$workerBase/api/channel/$channelId")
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
                require(isSupportedMediaUri(uri)) { "Unsupported RAMI TV media host" }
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
            serverTimeMs = root.optLong("serverTimeMs", 0L),
            scheduled = root.optBoolean("scheduled", false),
            scheduleKey = root.optString("scheduleKey")
        )
    }


    fun createAdminSession(pin: String): String {
        require(pin.matches(Regex("\\d{6}"))) { "أدخل رمز PIN المكوّن من 6 أرقام" }
        val payload = JSONObject().put("pin", pin)
        val connection = (URL("$workerBase/admin/session").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 15_000
            doOutput = true
            useCaches = false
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
                throw IllegalStateException(
                    result?.optString("error")?.takeIf { it.isNotBlank() } ?: "Worker HTTP $status"
                )
            }
            return result.optString("token").also {
                require(it.length >= 40) { "لم يُرجع Worker جلسة إدارة صالحة" }
            }
        } finally {
            connection.disconnect()
        }
    }

    fun saveLogoSettings(sessionToken: String, channelId: String, logoUrl: String?, sizeDp: Int, position: String, animation: String = "none"): String {
        require(sessionToken.length >= 32) { "جلسة الإدارة غير صالحة" }
        require(channelId.matches(Regex("[1-9]\\d{0,5}"))) { "رقم القناة يجب أن يكون بين 1 و999999" }
        require(logoUrl == null || (logoUrl.startsWith("https://") && logoUrl.length <= 2048)) { "أدخل رابط صورة HTTPS عاماً" }
        require(sizeDp in 48..180) { "حجم الشعار يجب أن يكون بين 48 و180" }
        require(position in RAMI_LOGO_POSITIONS) { "موضع الشعار غير صالح" }
        require(animation in RAMI_LOGO_MOTIONS) { "حركة الشعار غير صالحة" }
        val payload = JSONObject()
            .put("logoSizeDp", sizeDp)
            .put("logoPosition", position)
            .put("logoAnimation", animation)
        // Omit logoUrl when no new URL is supplied so existing channel artwork is preserved.
        if (logoUrl != null) payload.put("logoUrl", logoUrl)
        val result = requestAdminJson(
            "$workerBase/admin/channel/$channelId", sessionToken, "PATCH", payload
        )
        require(result.optBoolean("success")) { "تعذر حفظ إعدادات الشعار" }
        return "تم حفظ إعدادات شعار RAMİ TV $channelId"
    }

    fun saveOverlaySettings(
        sessionToken: String,
        channelId: String,
        logo2Url: String?,
        logo2SizeDp: Int,
        logo2Position: String,
        logo2Animation: String,
        clockTransparent: Boolean,
        liveTransparent: Boolean
    ): String {
        require(sessionToken.length >= 32) { "جلسة الإدارة غير صالحة" }
        require(channelId.matches(Regex("[1-9]\\d{0,5}"))) { "رقم القناة يجب أن يكون بين 1 و999999" }
        require(logo2Url == null || (logo2Url.startsWith("https://") && logo2Url.length <= 2048)) { "أدخل رابط صورة HTTPS عاماً للشعار الثاني" }
        require(logo2SizeDp in 48..180) { "حجم الشعار الثاني يجب أن يكون بين 48 و180" }
        require(logo2Position in RAMI_LOGO_POSITIONS) { "موضع الشعار الثاني غير صالح" }
        require(logo2Animation in RAMI_LOGO_MOTIONS) { "حركة الشعار الثاني غير صالحة" }
        val payload = JSONObject()
            .put("logo2Url", logo2Url ?: JSONObject.NULL)
            .put("logo2SizeDp", logo2SizeDp)
            .put("logo2Position", logo2Position)
            .put("logo2Animation", logo2Animation)
            .put("clockTransparent", clockTransparent)
            .put("liveTransparent", liveTransparent)
        val result = requestAdminJson("$workerBase/admin/channel/$channelId", sessionToken, "PATCH", payload)
        require(result.optBoolean("success")) { result.optString("error", "تعذر حفظ إعدادات الشعار الثاني والشفافية") }
        return "تم حفظ إعدادات الشعار الثاني والشفافية"
    }

    fun removeChannelLogo(sessionToken: String, channelId: String): String {
        require(sessionToken.length >= 32) { "جلسة الإدارة غير صالحة" }
        require(channelId.matches(Regex("[1-9]\\d{0,5}"))) { "رقم القناة غير صالح" }
        val payload = JSONObject().put("logoUrl", JSONObject.NULL)
        val result = requestAdminJson("$workerBase/admin/channel/$channelId", sessionToken, "PATCH", payload)
        require(result.optBoolean("success")) { result.optString("error", "تعذر إزالة الشعار") }
        return "تمت إزالة شعار القناة $channelId"
    }

    fun uploadChannelLogo(sessionToken: String, channelId: String, mime: String, base64: String): String {
        require(sessionToken.length >= 32) { "جلسة الإدارة غير صالحة" }
        require(channelId.matches(Regex("[1-9]\\d{0,5}"))) { "رقم القناة يجب أن يكون بين 1 و999999" }
        val payload = JSONObject().put("action", "uploadLogo").put("mime", mime).put("base64", base64)
        val result = requestAdminJson("$workerBase/admin/channel/$channelId", sessionToken, "POST", payload)
        require(result.optBoolean("success")) { result.optString("error", "تعذر رفع الشعار") }
        return "تم رفع شعار RAMİ TV $channelId إلى التخزين المشترك"
    }

    fun initializeAdminCatalog(sessionToken: String): String {
        require(sessionToken.length >= 32) { "جلسة الإدارة غير صالحة" }
        val result = requestAdminJson("$workerBase/admin/catalog/initialize", sessionToken, "POST", JSONObject())
        require(result.optBoolean("success")) { result.optString("error", "تعذرت تهيئة أقسام القنوات") }
        return "تم تجهيز أقسام القنوات العشرين مع الحفاظ على الفيديوهات الحالية"
    }

    fun loadAdminChannels(sessionToken: String): List<RamiTvAdminChannel> {
        require(sessionToken.length >= 32) { "جلسة الإدارة غير صالحة" }
        val root = requestAdminJson("$workerBase/admin/catalog", sessionToken, "GET")
        require(root.optBoolean("success")) { "تعذر تحميل حالة القنوات" }
        val array = root.optJSONArray("channels") ?: return emptyList()
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                add(RamiTvAdminChannel(
                    channel = item.optString("channel"),
                    enabled = item.optBoolean("enabled", false),
                    activationRequired = item.optBoolean("activationRequired", false),
                    videoCount = item.optInt("videoCount", 0),
                    channelType = item.optString("channelType", "video"),
                    sceneCount = item.optInt("sceneCount", 0),
                    name = item.optString("name", "RAMİ TV " + item.optString("channel")),
                    logoUrl = item.optString("logoUrl").takeIf { it.startsWith("https://") },
                    logoSizeDp = item.optInt("logoSizeDp", 96).coerceIn(48, 180),
                    logoPosition = item.optString("logoPosition").takeIf { it in setOf("top_left", "top_right", "above_clock") } ?: "top_right",
                    logoAnimation = item.optString("logoAnimation", "none"),
                    tickerBackground = item.optString("tickerBackground", "black"),
                    tickerShape = item.optString("tickerShape", "rounded"),
                    tickerText = item.optString("tickerText", ""),
                    tickerTextSizeSp = item.optInt("tickerTextSizeSp", 14).coerceIn(10, 28),
                    tickerEnabled = item.optBoolean("tickerEnabled", true),
                    liveTagEnabled = item.optBoolean("liveTagEnabled", true),
                liveTagMode = item.optString("liveTagMode", "live").let { if (it == "rerun") "rerun" else "live" },
                logo2Url = item.optString("logo2Url").takeIf { it.startsWith("https://") },
                logo2SizeDp = item.optInt("logo2SizeDp", 80),
                logo2Position = item.optString("logo2Position", "top_left"),
                logo2Animation = item.optString("logo2Animation", "none"),
                clockTransparent = item.optBoolean("clockTransparent", false),
                liveTransparent = item.optBoolean("liveTransparent", false),
                    clockEnabled = item.optBoolean("clockEnabled", true),
                    clockBackground = item.optString("clockBackground", "black"),
                    clockTextColor = item.optString("clockTextColor", "white"),
                    clockShape = item.optString("clockShape", "rounded"),
                    clockTextSizeSp = item.optInt("clockTextSizeSp", 13).coerceIn(9, 22),
                    schedule = item.optJSONArray("schedule")?.let { slots ->
                        (0 until slots.length()).mapNotNull { slotIndex ->
                            slots.optJSONObject(slotIndex)?.let { slot ->
                                RamiTvProgrammeSlot(
                                    slot.optInt("videoIndex", -1),
                                    slot.optString("startTime"),
                                    slot.optJSONArray("weekdays")?.let { days ->
                                        (0 until days.length()).map { days.optInt(it) }
                                    } ?: (0..6).toList()
                                )
                            }
                        }
                    }.orEmpty()
                ))
            }
        }
    }

    fun createChannel(sessionToken: String, name: String? = null, channelType: String = "video"): String {
        require(sessionToken.length >= 32) { "جلسة الإدارة غير صالحة" }
        require(channelType == "video" || channelType == "ad_scene") { "نوع القناة غير صالح" }
        val payload = JSONObject().put("channelType", channelType)
        if (!name.isNullOrBlank()) payload.put("name", name.trim().take(80))
        val result = requestAdminJson("$workerBase/admin/channels", sessionToken, "POST", payload)
        require(result.optBoolean("success")) { result.optString("error", "تعذر إنشاء القناة") }
        return result.optString("channel").also {
            require(it.matches(Regex("[1-9]\\d{0,5}"))) { "رقم القناة المستلم غير صالح" }
        }
    }

    fun loadAdminVideos(sessionToken: String, channelId: String): List<RamiTvCloudVideo> {
        require(sessionToken.length >= 32) { "جلسة الإدارة غير صالحة" }
        require(channelId.matches(Regex("[1-9]\\d{0,5}"))) { "رقم القناة غير صالح" }
        val root = requestAdminJson("$workerBase/admin/channel/$channelId", sessionToken, "GET")
        val array = root.optJSONArray("videos") ?: return emptyList()
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val url = item.optString("url").takeIf { it.startsWith("https://") } ?: continue
                val duration = item.optDouble("duration", 0.0)
                val type = item.optString("type", "mp4")
                if (duration > 0.0 && type in setOf("mp4", "hls")) {
                    add(RamiTvCloudVideo(url, duration, type, item.optString("title")))
                }
            }
        }
    }

    fun reorderAdminVideos(sessionToken: String, channelId: String, order: List<Int>): String {
        require(sessionToken.length >= 32) { "جلسة الإدارة غير صالحة" }
        require(channelId.matches(Regex("[1-9]\\d{0,5}"))) { "رقم القناة غير صالح" }
        require(order.isNotEmpty() && order.distinct().size == order.size && order.all { it >= 0 })
        val payload = JSONObject().put("order", org.json.JSONArray(order))
        val result = requestAdminJson("$workerBase/admin/channel/$channelId/videos/reorder", sessionToken, "POST", payload)
        require(result.optBoolean("success")) { result.optString("error", "تعذر إعادة ترتيب الفيديوهات") }
        return "تم حفظ ترتيب فيديوهات القناة $channelId"
    }

    fun removeAdminVideo(sessionToken: String, channelId: String, index: Int): String {
        require(sessionToken.length >= 32) { "جلسة الإدارة غير صالحة" }
        require(channelId.matches(Regex("[1-9]\\d{0,5}"))) { "رقم القناة غير صالح" }
        require(index >= 0) { "رقم الفيديو غير صالح" }
        val result = requestAdminJson(
            "$workerBase/admin/channel/$channelId/videos/$index", sessionToken, "DELETE"
        )
        require(result.optBoolean("success")) { result.optString("error", "تعذر حذف الفيديو") }
        return "تم حذف الفيديو من القناة $channelId"
    }

    fun updateAdminVideo(
        sessionToken: String,
        channelId: String,
        index: Int,
        mediaUrl: String,
        durationSeconds: Double
    ): String {
        require(sessionToken.length >= 32) { "جلسة الإدارة غير صالحة" }
        require(channelId.matches(Regex("[1-9]\\d{0,5}"))) { "رقم القناة غير صالح" }
        require(index >= 0) { "رقم الفيديو غير صالح" }
        val uri = runCatching { URI(mediaUrl) }.getOrNull() ?: throw IllegalArgumentException("رابط الفيديو غير صالح")
        require(isSupportedMediaUri(uri)) { "استخدم رابط MP4 أو M3U8 من Archive.org أو رابط VCDN الثابت المعتمد" }
        require(durationSeconds.isFinite() && durationSeconds > 0.0) { "مدة الفيديو غير صالحة" }
        verifyPlayableMediaUrl(mediaUrl)
        val type = if (isStableVcdnUri(uri) || uri.path.orEmpty().lowercase().endsWith(".m3u8")) "hls" else "mp4"
        val payload = JSONObject()
            .put("url", mediaUrl)
            .put("duration", durationSeconds)
            .put("type", type)
        val result = requestAdminJson(
            "$workerBase/admin/channel/$channelId/videos/$index", sessionToken, "PATCH", payload
        )
        require(result.optBoolean("success")) { result.optString("error", "تعذر تعديل الفيديو") }
        return "تم تحديث الفيديو رقم ${index + 1} في القناة $channelId"
    }

    fun saveChannelName(sessionToken: String, channelId: String, name: String): String {
        require(sessionToken.length >= 32) { "جلسة الإدارة غير صالحة" }
        require(channelId.matches(Regex("[1-9]\\d{0,5}"))) { "رقم القناة غير صالح" }
        require(name.trim().isNotEmpty()) { "اكتب اسم القناة" }
        val result = requestAdminJson(
            "$workerBase/admin/channel/$channelId", sessionToken, "PATCH",
            JSONObject().put("name", name.trim().take(80))
        )
        require(result.optBoolean("success")) { result.optString("error", "تعذر حفظ اسم القناة") }
        return "تم حفظ اسم القناة $channelId"
    }

    fun saveClockSettings(
        sessionToken: String,
        channelId: String,
        enabled: Boolean,
        background: String,
        textColor: String,
        shape: String,
        textSizeSp: Int
    ): String {
        require(sessionToken.length >= 32) { "جلسة الإدارة غير صالحة" }
        require(channelId.matches(Regex("[1-9]\\d{0,5}"))) { "رقم القناة غير صالح" }
        require(background in setOf("black", "red", "blue", "green", "gold", "purple"))
        require(textColor in setOf("white", "gold"))
        require(shape in setOf("square", "rounded", "pill"))
        require(textSizeSp in 9..22)
        val payload = JSONObject()
            .put("clockEnabled", enabled)
            .put("clockBackground", background)
            .put("clockTextColor", textColor)
            .put("clockShape", shape)
            .put("clockTextSizeSp", textSizeSp)
        val result = requestAdminJson("$workerBase/admin/channel/$channelId", sessionToken, "PATCH", payload)
        require(result.optBoolean("success")) { result.optString("error", "تعذر حفظ إعدادات الساعة") }
        return "تم حفظ إعدادات ساعة دمشق للقناة $channelId"
    }

    fun saveBroadcastSettings(
        sessionToken: String,
        channelId: String,
        schedule: List<RamiTvProgrammeSlot>,
        logoAnimation: String,
        tickerBackground: String,
        tickerShape: String,
        tickerText: String,
        tickerTextSizeSp: Int,
        tickerEnabled: Boolean,
        liveTagEnabled: Boolean = true,
        liveTagMode: String = "live"
    ): String {
        require(sessionToken.length >= 32) { "جلسة الإدارة غير صالحة" }
        require(channelId.matches(Regex("[1-9]\\d{0,5}"))) { "رقم القناة غير صالح" }
        require(logoAnimation in RAMI_LOGO_MOTIONS)
        require(tickerBackground in setOf("black", "red", "blue", "green", "gold", "purple"))
        require(tickerShape in setOf("square", "rounded", "pill"))
        require(tickerText.length <= 1000)
        require(tickerTextSizeSp in 10..28)
        val scheduleJson = org.json.JSONArray()
        schedule.forEach { slot ->
            require(slot.videoIndex >= 0 && slot.startTime.matches(Regex("(?:[01]\\d|2[0-3]):[0-5]\\d")))
            require(slot.weekdays.isNotEmpty() && slot.weekdays.all { it in 0..6 })
            scheduleJson.put(JSONObject().apply {
                put("videoIndex", slot.videoIndex)
                put("startTime", slot.startTime)
                put("weekdays", org.json.JSONArray(slot.weekdays.distinct().sorted()))
            })
        }
        val payload = JSONObject().apply {
            put("schedule", scheduleJson)
            put("logoAnimation", logoAnimation)
            put("tickerBackground", tickerBackground)
            put("tickerShape", tickerShape)
            put("tickerText", tickerText)
            put("tickerTextSizeSp", tickerTextSizeSp)
            put("tickerEnabled", tickerEnabled)
            put("liveTagEnabled", liveTagEnabled)
            require(liveTagMode in setOf("live", "rerun"))
            put("liveTagMode", liveTagMode)
        }
        val result = requestAdminJson("$workerBase/admin/channel/$channelId", sessionToken, "PATCH", payload)
        require(result.optBoolean("success")) { result.optString("error", "تعذر حفظ إعدادات البث") }
        return "تم حفظ جدول البرامج ومظهر البث للقناة $channelId بتوقيت سوريا"
    }

    fun setChannelEnabled(sessionToken: String, channelId: String, enabled: Boolean): String {
        require(sessionToken.length >= 32) { "جلسة الإدارة غير صالحة" }
        require(channelId.matches(Regex("[1-9]\\d{0,5}"))) { "رقم القناة يجب أن يكون بين 1 و999999" }
        val result = requestAdminJson(
            "$workerBase/admin/channel/$channelId", sessionToken, "POST",
            JSONObject().put("action", "setEnabled").put("enabled", enabled)
        )
        require(result.optBoolean("success")) { result.optString("error", "تعذر تحديث القناة") }
        require(result.has("enabled") && result.optBoolean("enabled") == enabled) {
            "الخادم لم يؤكد حالة التفعيل المطلوبة؛ لم نعرض رسالة نجاح."
        }
        require(result.has("viewerVisible") && result.optBoolean("viewerVisible") == enabled) {
            "تم حفظ الطلب لكن قائمة المشاهدين لم تؤكد ظهور القناة. حدّث الخادم قبل إعادة المحاولة."
        }
        val publicRoot = requestJson("$workerBase/api/channels")
        require(publicRoot.optBoolean("success")) { "تعذر التحقق من قائمة القنوات العامة بعد التفعيل." }
        val publicChannels = publicRoot.optJSONArray("channels")
        val visible = publicChannels != null && (0 until publicChannels.length()).any { index ->
            publicChannels.optJSONObject(index)?.optString("channel") == channelId
        }
        check(visible == enabled) {
            if (enabled) "تم حفظ التفعيل، لكن القناة لم تظهر في قائمة المشاهدين بعد. لم نعتبر العملية ناجحة."
            else "تم طلب إخفاء القناة، لكن القائمة العامة ما زالت تعرضها."
        }
        return if (enabled) "تم تفعيل القناة $channelId والتحقق من ظهورها للمشاهدين"
        else "تم إخفاء القناة $channelId والتحقق من اختفائها دون حذف فيديوهاتها"
    }

    /**
     * Toggles publication using the state the server currently holds, never a
     * possibly stale list kept in the UI. Sending a value derived from stale UI
     * state can publish a channel that is meant to be hidden, or hide one that
     * is meant to be shown.
     */
    fun toggleChannelEnabled(sessionToken: String, channelId: String): String {
        val current = loadAdminChannels(sessionToken)
            .firstOrNull { it.channel == channelId }
            ?: throw IllegalStateException("القناة $channelId غير موجودة على الخادم؛ حدّث القائمة وأعد المحاولة.")
        return setChannelEnabled(sessionToken, channelId, !current.enabled)
    }

    fun appendVideo(
        sessionToken: String,
        channelId: String,
        mediaUrl: String,
        durationSeconds: Double
    ): String {
        require(sessionToken.length >= 32) { "جلسة الإدارة غير صالحة" }
        require(channelId.matches(Regex("[1-9]\\d{0,5}"))) { "رقم القناة يجب أن يكون بين 1 و999999" }
        val uri = runCatching { URI(mediaUrl) }.getOrNull()
            ?: throw IllegalArgumentException("رابط الفيديو غير صالح")
        val stableVcdnUrl = isStableVcdnUri(uri)
        require(isSupportedMediaUri(uri)) {
            "استخدم رابط MP4 أو M3U8 من Archive.org أو رابط VCDN الثابت المعتمد"
        }
        require(durationSeconds.isFinite() && durationSeconds > 0.0) {
            "مدة الفيديو غير صالحة"
        }

        verifyPlayableMediaUrl(mediaUrl)
        val mediaType = if (stableVcdnUrl || uri.path.orEmpty().lowercase().endsWith(".m3u8")) "hls" else "mp4"
        val payload = JSONObject().apply {
            put("action", "append")
            put("video", JSONObject().apply {
                put("url", mediaUrl)
                put("duration", durationSeconds)
                put("type", mediaType)
            })
        }
        val connection = (URL("$workerBase/admin/channel/$channelId").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 15_000
            doOutput = true
            setRequestProperty("Authorization", "Bearer $sessionToken")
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
                val message = result?.optString("error")?.takeIf { it.isNotBlank() }
                    ?: "Worker HTTP $status"
                throw IllegalStateException(
                    if (status == 401) "انتهت جلسة الإدارة؛ أغلق اللوحة ثم أدخل PIN مجدداً" else message
                )
            }
            return if (result.optBoolean("alreadyExists")) {
                "هذا الفيديو موجود مسبقاً في RAMİ TV $channelId؛ لم تتم إضافة نسخة مكررة"
            } else {
                "تمت إضافة الفيديو إلى RAMİ TV $channelId"
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun verifyPlayableMediaUrl(mediaUrl: String) {
        val connection = (URL(mediaUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = 15_000
            readTimeout = 20_000
            useCaches = false
            setRequestProperty("User-Agent", "SINJAR TV")
            setRequestProperty("Range", "bytes=0-63")
        }
        try {
            val status = connection.responseCode
            require(status in 200..299) {
                "تعذر الوصول إلى الفيديو (HTTP $status). تحقق من صلاحية الرابط أو إتاحته للعامة."
            }
            val sample = ByteArray(64)
            val count = connection.inputStream.use { it.read(sample) }
            require(count > 0) { "الرابط لا يعيد أي بيانات؛ لم تتم إضافة الفيديو." }
            val prefix = String(sample, 0, count, Charsets.UTF_8).trimStart().lowercase()
            val contentType = connection.contentType.orEmpty().lowercase()
            require(
                !contentType.contains("text/html") &&
                    !contentType.contains("application/json") &&
                    !prefix.startsWith("<html") &&
                    !prefix.startsWith("<!doctype") &&
                    !prefix.startsWith("{\"")
            ) {
                "الرابط يعرض صفحة ويب أو بيانات JSON وليس ملف فيديو مباشراً."
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun requestAdminJson(
        address: String,
        sessionToken: String,
        method: String,
        payload: JSONObject? = null
    ): JSONObject {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 10_000
            readTimeout = 15_000
            useCaches = false
            setRequestProperty("Authorization", "Bearer $sessionToken")
            setRequestProperty("Accept", "application/json")
            if (payload != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
        }
        try {
            if (payload != null) {
                connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            require(body.length <= 16_384) { "Worker response is too large" }
            val result = runCatching { JSONObject(body) }.getOrNull()
            if (status !in 200..299 || result?.optBoolean("success") != true) {
                val message = result?.optString("error")?.takeIf { it.isNotBlank() }
                    ?: "Worker HTTP $status"
                throw IllegalStateException(
                    if (status == 401) "انتهت جلسة الإدارة؛ أغلق اللوحة ثم أدخل PIN مجدداً" else message
                )
            }
            return result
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
