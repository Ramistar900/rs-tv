package com.sinjartv.rstv

import java.net.URI
import java.util.Locale

/**
 * Identifies HLS media URLs before Media3 chooses a media source.
 * Stable VCDN URLs intentionally have no .m3u8 suffix; their Worker endpoint
 * redirects to a signed HLS playlist, so their MIME type must be explicit.
 */
internal object CloudMediaUrlClassifier {
    private val stableVcdnPath = Regex(
        "^/vcdn/play/[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$",
        RegexOption.IGNORE_CASE
    )

    fun isHlsPlaylistUrl(value: String): Boolean {
        val uri = runCatching { URI(value) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true) || uri.userInfo != null) return false
        val path = uri.path.orEmpty().lowercase(Locale.ROOT)
        if (path.endsWith(".m3u8")) return true
        return uri.host.equals("ramitv.taimd359.workers.dev", ignoreCase = true) &&
            stableVcdnPath.matches(uri.path.orEmpty())
    }
}
