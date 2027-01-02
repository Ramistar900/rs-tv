package com.sinjartv.rstv

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.util.VLCVideoLayout

/**
 * Native LibVLC fallback surface. Media3 remains the normal player; this view is
 * mounted only after Media3 has exhausted its own HLS retry for the selected URL.
 *
 * LibVLC 3 supports User-Agent and Referer at engine level. It does not provide a
 * general per-request arbitrary-header API, so do not silently drop other headers.
 */
@Composable
internal fun LibVlcFallbackView(
    streamUrl: String,
    httpHeaders: Map<String, String>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val unsupportedHeaders = remember(httpHeaders) {
        httpHeaders.keys.filterNot { key ->
            key.equals("User-Agent", ignoreCase = true) ||
                key.equals("Referer", ignoreCase = true) ||
                key.equals("Referrer", ignoreCase = true)
        }
    }
    val userAgent = httpHeaders.entries
        .firstOrNull { it.key.equals("User-Agent", ignoreCase = true) }
        ?.value
    val referer = httpHeaders.entries.firstOrNull {
        it.key.equals("Referer", ignoreCase = true) ||
            it.key.equals("Referrer", ignoreCase = true)
    }?.value

    val options = remember(userAgent, referer) {
        ArrayList<String>().apply {
            add("--network-caching=3000")
            add("--live-caching=3000")
            add("--no-video-title-show")
            userAgent?.takeIf(String::isNotBlank)?.let { add("--http-user-agent=$it") }
            referer?.takeIf(String::isNotBlank)?.let { add("--http-referrer=$it") }
        }
    }
    val libVlc = remember(context, options) { LibVLC(context, options) }
    val mediaPlayer = remember(libVlc) { MediaPlayer(libVlc) }
    var videoLayout by remember { mutableStateOf<VLCVideoLayout?>(null) }
    var playbackMessage by remember(streamUrl) { mutableStateOf("جارٍ تهيئة محرك VLC الأصلي...") }

    DisposableEffect(libVlc, mediaPlayer) {
        onDispose {
            runCatching { mediaPlayer.stop() }
            runCatching { mediaPlayer.detachViews() }
            runCatching { mediaPlayer.release() }
            runCatching { libVlc.release() }
        }
    }

    DisposableEffect(mediaPlayer, videoLayout, streamUrl, unsupportedHeaders) {
        val layout = videoLayout
        if (layout != null && unsupportedHeaders.isEmpty()) {
            runCatching {
                mediaPlayer.attachViews(layout, null, false, false)
                mediaPlayer.setEventListener { event ->
                    when (event.type) {
                        MediaPlayer.Event.Buffering ->
                            playbackMessage = "جارٍ تحميل البث عبر VLC..."
                        MediaPlayer.Event.Playing ->
                            playbackMessage = "يعمل الآن عبر محرك VLC"
                        MediaPlayer.Event.EncounteredError ->
                            playbackMessage = "تعذر على VLC فتح هذا المصدر أو أن الخادم رفض الطلب."
                    }
                }
                val media = Media(libVlc, Uri.parse(streamUrl))
                mediaPlayer.media = media
                media.release()
                mediaPlayer.play()
            }.onFailure {
                playbackMessage = "تعذر تهيئة محرك VLC: ${it.javaClass.simpleName}"
            }
        }
        onDispose {
            if (layout != null) {
                runCatching { mediaPlayer.stop() }
                runCatching { mediaPlayer.detachViews() }
            }
        }
    }

    Box(modifier = modifier.background(Color.Black)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { viewContext ->
                VLCVideoLayout(viewContext).also { videoLayout = it }
            },
            update = { view ->
                if (videoLayout !== view) videoLayout = view
            }
        )
        if (unsupportedHeaders.isNotEmpty()) {
            Text(
                text = "تعذر استخدام VLC لهذه القناة لأن مصدرها يتطلب ترويسات HTTP إضافية غير مدعومة في LibVLC 3: ${unsupportedHeaders.joinToString()}",
                color = Color.White,
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.Center).padding(16.dp)
            )
        } else {
            Text(
                text = playbackMessage,
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 10.sp,
                modifier = Modifier.align(Alignment.BottomCenter).padding(8.dp)
            )
        }
    }
}
