package com.sinjartv.rstv

import android.content.Intent
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

/**
 * Owns the single network-based IPTV playback engine.
 * RAMI TV playlists are supplied by Worker and contain HTTPS video URLs only.
 */
@OptIn(UnstableApi::class)
class RamiTvOnePlaybackService : MediaSessionService() {
    private var iptvPlayer: ExoPlayer? = null
    private var iptvSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val player = buildPlayer()
        iptvPlayer = player
        iptvSession = MediaSession.Builder(this, player)
            .setId(IPTV_SESSION_ID)
            .setCallback(object : MediaSession.Callback {
                override fun onConnect(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo
                ): MediaSession.ConnectionResult {
                    val commands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                        .buildUpon()
                        .add(RamiPlaybackCommands.PLAY_IPTV)
                        .build()
                    return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                        .setAvailableSessionCommands(commands)
                        .build()
                }

                override fun onCustomCommand(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo,
                    customCommand: SessionCommand,
                    args: Bundle
                ): ListenableFuture<SessionResult> {
                    return if (customCommand.customAction == RamiPlaybackCommands.PLAY_IPTV.customAction) {
                        runCatching { playIptv(args) }
                            .fold(
                                onSuccess = { Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS)) },
                                onFailure = { Futures.immediateFuture(SessionResult(SessionResult.RESULT_ERROR_BAD_VALUE)) }
                            )
                    } else {
                        Futures.immediateFuture(SessionResult(SessionResult.RESULT_ERROR_NOT_SUPPORTED))
                    }
                }
            })
            .build()
        addSession(iptvSession!!)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = iptvSession

    /**
     * Player tuned for RAMI TV cloud streams: starts after a short buffer, keeps a deeper
     * buffer against stalls, and retries slow or dropped network reads instead of stopping.
     */
    private fun buildPlayer(): ExoPlayer {
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("SINJAR-TV Android TV RAMI")
            .setConnectTimeoutMs(20_000)
            .setReadTimeoutMs(30_000)
            .setAllowCrossProtocolRedirects(true)
        val mediaSourceFactory = DefaultMediaSourceFactory(DefaultDataSource.Factory(this, httpFactory))
            .setLoadErrorHandlingPolicy(DefaultLoadErrorHandlingPolicy(8))
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 30_000,
                /* maxBufferMs = */ 90_000,
                /* bufferForPlaybackMs = */ 1_000,
                /* bufferForPlaybackAfterRebufferMs = */ 3_000
            )
            .build()
        return ExoPlayer.Builder(this)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .build()
    }

    private fun playIptv(args: Bundle) {
        val streamUrl = args.getString(KEY_STREAM_URL)
            ?.takeIf { it.startsWith("https://") }
            ?: throw IllegalArgumentException("Invalid IPTV stream URL")
        val headersBundle = args.getBundle(KEY_HEADERS) ?: Bundle.EMPTY
        val headers = buildMap {
            for (key in headersBundle.keySet()) {
                val value = headersBundle.getString(key)
                if (!key.isNullOrBlank() && value != null && value.isNotBlank()) put(key, value)
            }
        }
        val player = iptvPlayer ?: throw IllegalStateException("IPTV player is unavailable")
        val playlistUrls = args.getStringArrayList(KEY_STREAM_URLS).orEmpty()
        val playlistTypes = args.getStringArrayList(KEY_MEDIA_TYPES).orEmpty()
        val positionMs = args.getLong(KEY_POSITION_MS, 0L).coerceAtLeast(0L)

        if (playlistUrls.isNotEmpty()) {
            require(playlistUrls.size <= 500 && playlistUrls.all { it.startsWith("https://") }) {
                "Invalid cloud RAMI TV playlist"
            }
            require(playlistTypes.isEmpty() || (
                playlistTypes.size == playlistUrls.size &&
                    playlistTypes.all { it in setOf("mp4", "webm", "hls") }
            )) { "Invalid cloud RAMI TV media types" }
            player.repeatMode = Player.REPEAT_MODE_ALL
            player.setMediaItems(playlistUrls.mapIndexed { index, streamUrl ->
                val declaredType = playlistTypes.getOrNull(index)
                val mimeType = when (declaredType) {
                    "webm" -> MimeTypes.VIDEO_WEBM
                    "mp4" -> MimeTypes.VIDEO_MP4
                    "hls" -> MimeTypes.APPLICATION_M3U8
                    else -> if (CloudMediaUrlClassifier.isHlsPlaylistUrl(streamUrl)) {
                        MimeTypes.APPLICATION_M3U8
                    } else null
                }
                MediaItem.Builder()
                    .setUri(streamUrl)
                    .apply { mimeType?.let(::setMimeType) }
                    .build()
            }, 0, positionMs)
        } else {
            val httpFactory = DefaultHttpDataSource.Factory()
                .setUserAgent("SINJAR-TV Android TV RAMI")
                .setConnectTimeoutMs(20_000)
                .setReadTimeoutMs(30_000)
                .setAllowCrossProtocolRedirects(true)
                .setDefaultRequestProperties(headers)
            val sourceFactory = DefaultMediaSourceFactory(DefaultDataSource.Factory(this, httpFactory))
            val mediaSource = sourceFactory.createMediaSource(MediaItem.fromUri(streamUrl))
            player.repeatMode = Player.REPEAT_MODE_OFF
            player.setMediaSource(mediaSource, positionMs)
        }

        playbackPreferences().edit().putString(KEY_ACTIVE_TYPE, TYPE_IPTV).apply()
        player.prepare()
        player.play()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val keepInBackground = getSharedPreferences(SETTINGS_PREFS, MODE_PRIVATE)
            .getBoolean(KEY_KEEP_BACKGROUND, false)
        if (keepInBackground) {
            super.onTaskRemoved(rootIntent)
            return
        }
        playbackPreferences().edit().putString(KEY_ACTIVE_TYPE, TYPE_STOPPED).apply()
        iptvPlayer?.pause()
        iptvPlayer?.stop()
        iptvPlayer?.clearMediaItems()
        stopSelf()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        iptvSession?.release()
        iptvSession = null
        iptvPlayer?.release()
        iptvPlayer = null
        super.onDestroy()
    }

    private fun playbackPreferences() = getSharedPreferences(PLAYBACK_PREFS, MODE_PRIVATE)

    companion object {
        const val SETTINGS_PREFS = "rs_tv_playback_settings"
        const val KEY_KEEP_BACKGROUND = "keep_playing_in_background"

        private const val PLAYBACK_PREFS = "rs_tv_playback_state"
        private const val KEY_ACTIVE_TYPE = "active_media_type"
        private const val KEY_STREAM_URL = "stream_url"
        private const val KEY_STREAM_URLS = "stream_urls"
        private const val KEY_MEDIA_TYPES = "media_types"
        private const val KEY_HEADERS = "headers"
        private const val KEY_POSITION_MS = "position_ms"
        private const val TYPE_IPTV = "iptv"
        private const val TYPE_STOPPED = "stopped"
        private const val IPTV_SESSION_ID = "rs-tv-iptv"
    }
}
