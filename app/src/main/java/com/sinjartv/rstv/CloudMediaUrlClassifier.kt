package com.sinjartv.rstv

import java.net.URI
import java.util.Locale

/**
 * Identifies HLS media URLs before Media3 chooses a media source.
 * HLS playlists may be served over either HTTP or HTTPS; the URL scheme must
 * not prevent Media3 from selecting its HLS media source.
 */
internal object CloudMediaUrlClassifier {
    private val stableVcdnPath = Regex(
        "^/vcdn/play/[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$",
        RegexOption.IGNORE_CASE
    )

    fun isHlsPlaylistUrl(value: String): Boolean {
        val uri = runCatching { URI(value.trim()) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        if ((scheme != "http" && scheme != "https") ||
            uri.host.isNullOrBlank() ||
            uri.userInfo != null
        ) return false

        val path = uri.path.orEmpty().lowercase(Locale.ROOT)
        if (path.endsWith(".m3u8")) return true
        return uri.host.equals("ramitv.taimd359.workers.dev", ignoreCase = true) &&
            stableVcdnPath.matches(uri.path.orEmpty())
    }

    /**
     * Extensionless broadcaster URLs can redirect to HLS. If Media3's progressive
     * extractor explicitly rejects the response, retry once as HLS; never loop retries
     * and never reinterpret a URL already identified as HLS.
     */
    fun shouldTryHlsFallback(
        streamUrl: String,
        fallbackAlreadyAttempted: Boolean,
        unsupportedProgressiveInput: Boolean
    ): Boolean =
        !fallbackAlreadyAttempted &&
            unsupportedProgressiveInput &&
            !isHlsPlaylistUrl(streamUrl)
}
