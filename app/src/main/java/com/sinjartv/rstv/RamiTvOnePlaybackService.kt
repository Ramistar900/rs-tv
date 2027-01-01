package com.sinjartv.rstv

import android.content.Intent
import java.net.URI
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.UnrecognizedInputFormatException
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

/**
 * Owns the single network-based IPTV playback engine.
 * Supports HTTP-backed HLS and progressive streams while preserving playlist request headers.
 */
@OptIn(UnstableApi::class)
class RamiTvOnePlaybackService : MediaSessionService() {
    private data class ActiveIptvRequest(
        val streamUrl: String,
        val headers: Map<String, String>,
        var hlsFallbackAttempted: Boolean = false
    )

    private var iptvPlayer: ExoPlayer? = null
    private var iptvSession: MediaSession? = null
    private var activeIptvRequest: ActiveIptvRequest? = null

    override fun onCreate() {
        super.onCreate()
        val player = buildPlayer()
        iptvPlayer = player
        player.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                val request = activeIptvRequest ?: return
                val unsupportedInput = generateSequence(error as Throwable?) { it.cause }
                    .any { it is UnrecognizedInputFormatException }
                if (!CloudMediaUrlClassifier.shouldTryHlsFallback(
                        request.streamUrl,
                        request.hlsFallbackAttempted,
                        unsupportedInput
                    )
                ) {
                    activeIptvRequest = null
                    return
                }

                // Some broadcasters expose an extensionless URL that redirects to an HLS
                // manifest. Media3 chooses the extractor from the original URL before the
                // redirect, so retry once with an explicit HLS MIME type when progressive
                // extraction proves that the response is not a progressive media file.
                request.hlsFallbackAttempted = true
                val fallbackFactory = createMediaSourceFactory(request.headers)
                player.setMediaSource(
                    fallbackFactory.createMediaSource(mediaItemFor(request.streamUrl, forceHls = true))
                )
                player.prepare()
                player.play()
            }
        })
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

    private fun buildPlayer(): ExoPlayer {
        val mediaSourceFactory = createMediaSourceFactory(emptyMap())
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

    /**
     * A browser-like User-Agent and redirect support are important for public IPTV hosts.
     * Keep per-channel EXTHTTP/EXTVLCOPT headers and apply them to both manifests and segments.
     */
    private fun createMediaSourceFactory(channelHeaders: Map<String, String>): DefaultMediaSourceFactory {
        val userAgent = channelHeaders.entries
            .firstOrNull { it.key.equals("User-Agent", ignoreCase = true) }
            ?.value
            ?: Util.getUserAgent(this, "RS TV")
        val requestHeaders = linkedMapOf("Accept" to "*/*").apply {
            channelHeaders.filterKeys { !it.equals("User-Agent", ignoreCase = true) }
                .forEach { (key, value) -> put(key, value) }
        }
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(userAgent)
            .setDefaultRequestProperties(requestHeaders)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(30_000)
            .setAllowCrossProtocolRedirects(true)
        return DefaultMediaSourceFactory(DefaultDataSource.Factory(this, httpFactory))
    }

    private fun mediaItemFor(streamUrl: String, forceHls: Boolean = false): MediaItem =
        MediaItem.Builder()
            .setUri(streamUrl)
            .apply {
                if (forceHls || CloudMediaUrlClassifier.isHlsPlaylistUrl(streamUrl)) {
                    setMimeType(MimeTypes.APPLICATION_M3U8)
                }
            }
            .build()

    private fun isSupportedStreamUrl(value: String): Boolean = runCatching {
        val uri = URI(value.trim())
        val scheme = uri.scheme?.lowercase()
        (scheme == "http" || scheme == "https") &&
            !uri.host.isNullOrBlank() &&
            uri.rawUserInfo == null
    }.getOrDefault(false)

    private fun playIptv(args: Bundle) {
        val streamUrl = args.getString(KEY_STREAM_URL)?.takeIf(::isSupportedStreamUrl)
        val playlistUrls = args.getStringArrayList(KEY_STREAM_URLS).orEmpty()
        require(
            if (playlistUrls.isEmpty()) streamUrl != null
            else playlistUrls.size <= 500 && playlistUrls.all(::isSupportedStreamUrl)
        ) { "Invalid IPTV stream URL or playlist" }

        val headersBundle = args.getBundle(KEY_HEADERS) ?: Bundle.EMPTY
        val headers = buildMap {
            for (key in headersBundle.keySet()) {
                val value = headersBundle.getString(key)
                if (!key.isNullOrBlank() && value != null && value.isNotBlank()) put(key, value)
            }
        }
        val player = iptvPlayer ?: throw IllegalStateException("IPTV player is unavailable")
        val positionMs = args.getLong(KEY_POSITION_MS, 0L).coerceAtLeast(0L)
        val sourceFactory = createMediaSourceFactory(headers)

        if (playlistUrls.isNotEmpty()) {
            activeIptvRequest = null
            player.repeatMode = Player.REPEAT_MODE_ALL
            player.setMediaSources(
                playlistUrls.map { sourceFactory.createMediaSource(mediaItemFor(it)) },
                0,
                positionMs
            )
        } else {
            val requestedUrl = requireNotNull(streamUrl)
            activeIptvRequest = ActiveIptvRequest(requestedUrl, headers)
            player.repeatMode = Player.REPEAT_MODE_OFF
            player.setMediaSource(sourceFactory.createMediaSource(mediaItemFor(requestedUrl)), positionMs)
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
        activeIptvRequest = null
        playbackPreferences().edit().putString(KEY_ACTIVE_TYPE, TYPE_STOPPED).apply()
        iptvPlayer?.pause()
        iptvPlayer?.stop()
        iptvPlayer?.clearMediaItems()
        stopSelf()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        activeIptvRequest = null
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
        private const val KEY_HEADERS = "headers"
        private const val KEY_POSITION_MS = "position_ms"
        private const val TYPE_IPTV = "iptv"
        private const val TYPE_STOPPED = "stopped"
        private const val IPTV_SESSION_ID = "rs-tv-iptv"
    }
}
