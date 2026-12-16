package com.sinjartv.rstv

import android.os.Bundle
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand

/** Commands for the shared cloud/IPTV playback session. */
@OptIn(UnstableApi::class)
internal object RamiPlaybackCommands {
    private const val ACTION_PLAY_IPTV = "com.sinjartv.rstv.action.PLAY_IPTV"

    val PLAY_IPTV = SessionCommand(ACTION_PLAY_IPTV, Bundle.EMPTY)

    fun playIptv(
        controller: MediaController?,
        streamUrl: String,
        headers: Map<String, String> = emptyMap(),
        liveMode: Boolean = true,
        positionMs: Long = 0L
    ): Boolean {
        if (controller == null || !streamUrl.startsWith("https://")) return false
        val headerBundle = Bundle().apply {
            headers.forEach { (key, value) -> putString(key, value) }
        }
        val args = Bundle().apply {
            putString("stream_url", streamUrl)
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
        startPositionMs: Long,
        mediaTypes: List<String> = emptyList()
    ): Boolean {
        val validUrls = streamUrls.filter { it.startsWith("https://") }
        if (controller == null || validUrls.isEmpty() || validUrls.size != streamUrls.size) return false
        if (mediaTypes.isNotEmpty() && (mediaTypes.size != validUrls.size ||
                mediaTypes.any { it !in setOf("mp4", "webm", "hls") })) return false
        val args = Bundle().apply {
            putString("stream_url", validUrls.first())
            putStringArrayList("stream_urls", ArrayList(validUrls))
            putStringArrayList("media_types", ArrayList(mediaTypes))
            putBundle("headers", Bundle.EMPTY)
            putBoolean("live_mode", false)
            putLong("position_ms", startPositionMs.coerceAtLeast(0L))
        }
        controller.sendCustomCommand(PLAY_IPTV, args)
        return true
    }
}
