package com.sinjartv.rstv

import android.os.Bundle
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import java.net.URI

/** Commands for the shared cloud/IPTV playback session. */
@OptIn(UnstableApi::class)
internal object RamiPlaybackCommands {
    private const val ACTION_PLAY_IPTV = "com.sinjartv.rstv.action.PLAY_IPTV"

    val PLAY_IPTV = SessionCommand(ACTION_PLAY_IPTV, Bundle.EMPTY)

    private fun normalizeStreamUrl(value: String): String? {
        val normalized = value.trim()
        if (normalized.isEmpty()) return null
        return runCatching {
            val uri = URI(normalized)
            val scheme = uri.scheme?.lowercase()
            normalized.takeIf {
                (scheme == "http" || scheme == "https") &&
                    !uri.host.isNullOrBlank() &&
                    uri.rawUserInfo == null
            }
        }.getOrNull()
    }

    fun playIptv(
        controller: MediaController?,
        streamUrl: String,
        headers: Map<String, String> = emptyMap(),
        liveMode: Boolean = true,
        positionMs: Long = 0L
    ): Boolean {
        val normalizedUrl = normalizeStreamUrl(streamUrl) ?: return false
        if (controller == null) return false
        val headerBundle = Bundle().apply {
            headers.forEach { (key, value) -> putString(key, value) }
        }
        val args = Bundle().apply {
            putString("stream_url", normalizedUrl)
            putBundle("headers", headerBundle)
            putBoolean("live_mode", liveMode)
            putLong("position_ms", positionMs.coerceAtLeast(0L))
        }
        controller.sendCustomCommand(PLAY_IPTV, args)
        return true
    }

    fun playIptvPlaylist(
        controller: MediaController?,
        streamUrls: List<String>,
        startPositionMs: Long
    ): Boolean {
        val validUrls = streamUrls.mapNotNull(::normalizeStreamUrl)
        if (controller == null || validUrls.isEmpty() || validUrls.size != streamUrls.size) return false
        val args = Bundle().apply {
            putString("stream_url", validUrls.first())
            putStringArrayList("stream_urls", ArrayList(validUrls))
            putBundle("headers", Bundle.EMPTY)
            putBoolean("live_mode", false)
            putLong("position_ms", startPositionMs.coerceAtLeast(0L))
        }
        controller.sendCustomCommand(PLAY_IPTV, args)
        return true
    }
}
