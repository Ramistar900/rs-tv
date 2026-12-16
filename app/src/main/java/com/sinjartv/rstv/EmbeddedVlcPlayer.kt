package com.sinjartv.rstv

import android.content.Context
import android.net.Uri
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.util.VLCVideoLayout

/**
 * Small, screen-scoped VLC fallback for RAMI WebM items that Media3 cannot decode.
 * The normal IPTV/RAMI player remains the Media3 session; VLC is only opened after
 * an explicit WebM playback error and is released with its view.
 */
internal class EmbeddedVlcPlayer(context: Context) : AutoCloseable {
    private val libVlc = LibVLC(
        context.applicationContext,
        arrayListOf("--no-video-title-show", "--network-caching=2000")
    )
    private val mediaPlayer = MediaPlayer(libVlc)
    private var attachedLayout: VLCVideoLayout? = null
    private var released = false
    private var errorListener: ((String) -> Unit)? = null

    init {
        mediaPlayer.setEventListener { event ->
            if (event.type == MediaPlayer.Event.EncounteredError) {
                errorListener?.invoke("تعذر تشغيل WebM بواسطة VLC")
            }
        }
    }

    fun setOnErrorListener(listener: ((String) -> Unit)?) {
        errorListener = listener
    }

    fun attach(layout: VLCVideoLayout) {
        check(!released)
        if (attachedLayout === layout) return
        mediaPlayer.detachViews()
        mediaPlayer.attachViews(layout, null, false, false)
        attachedLayout = layout
    }

    fun play(url: String, positionMs: Long) {
        check(!released)
        require(url.startsWith("https://", ignoreCase = true)) { "VLC fallback accepts HTTPS only" }
        val media = Media(libVlc, Uri.parse(url))
        try {
            media.setHWDecoderEnabled(true, false)
            media.addOption(":network-caching=2000")
            media.addOption(":http-user-agent=SINJAR-TV Android TV")
            mediaPlayer.setMedia(media)
        } finally {
            media.release()
        }
        mediaPlayer.play()
        if (positionMs > 0L) mediaPlayer.setTime(positionMs.coerceAtLeast(0L))
    }

    override fun close() {
        if (released) return
        released = true
        errorListener = null
        runCatching { mediaPlayer.stop() }
        runCatching { mediaPlayer.detachViews() }
        attachedLayout = null
        mediaPlayer.setEventListener(null)
        mediaPlayer.release()
        libVlc.release()
    }
}
