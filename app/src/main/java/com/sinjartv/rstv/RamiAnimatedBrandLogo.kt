package com.sinjartv.rstv

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.VideoSize

/** Bundled animated brand (ROYAL HD / RAMİ TV, alternating). Its artwork is 765 × 185 units. */
const val RAMI_ANIMATED_BRAND_ASPECT = 765f / 185f
private const val RAMI_ANIMATED_BRAND_ASSET = "file:///android_asset/rami_royal_logo.html"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun RamiAnimatedBrandLogo(modifier: Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                settings.javaScriptEnabled = true
                webViewClient = WebViewClient()
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false
                loadUrl(RAMI_ANIMATED_BRAND_ASSET)
            }
        },
        onRelease = { it.destroy() }
    )
}

/**
 * Current video aspect ratio (width / height) including pixel ratio, or null before the first frame
 * or when there is no player. Used to place overlay logos inside the picture, not in letterbox bars.
 */
@Composable
fun rememberPlayerVideoAspect(player: Player?): Float? {
    var aspect by remember(player) { mutableStateOf<Float?>(null) }
    DisposableEffect(player) {
        if (player == null) {
            aspect = null
            onDispose { }
        } else {
            fun read(size: VideoSize) {
                aspect = if (size.width > 0 && size.height > 0) {
                    size.width * size.pixelWidthHeightRatio / size.height
                } else {
                    null
                }
            }
            read(player.videoSize)
            val listener = object : Player.Listener {
                override fun onVideoSizeChanged(videoSize: VideoSize) = read(videoSize)
            }
            player.addListener(listener)
            onDispose { player.removeListener(listener) }
        }
    }
    return aspect
}
