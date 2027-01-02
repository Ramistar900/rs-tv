package com.sinjartv.rstv

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player

private const val OVERLAY_FRAME_UNITS = 756f

/**
 * Draws up to two channel logos over the picture. Positions are measured in the same units as
 * the news strip (picture height / 756), so they stay aligned with the clock, LIVE tab and ticker.
 * When [player] reports a video size, the overlay is limited to the picture itself (the rectangle
 * the video occupies), so logos never sit in letterbox bars.
 *  - top_left / top_right: inside the top corners, with a comfortable margin.
 *  - above_clock: centred above the clock panel.
 *  - above_live: centred above the LIVE tab.
 * Each logo runs its own motion. A logo that has no bitmap yet is simply not drawn, except the
 * bundled animated brand (motion "animated_brand"), which needs no bitmap.
 */
@Composable
fun RamiOverlayLogos(
    logo1Bitmap: Bitmap?,
    logo1Position: String,
    logo1SizeDp: Int,
    logo1Animation: String,
    logo2Bitmap: Bitmap?,
    logo2Position: String,
    logo2SizeDp: Int,
    logo2Animation: String,
    modifier: Modifier = Modifier,
    player: Player? = null
) {
    val screenWidthDp = LocalConfiguration.current.screenWidthDp.toFloat()
    val phase1 = rememberLogoMotionPhase(normalizeLogoMotion(logo1Animation))
    val phase2 = rememberLogoMotionPhase(normalizeLogoMotion(logo2Animation))
    val videoAspect = rememberPlayerVideoAspect(player)

    Box(modifier = modifier.clipToBounds(), contentAlignment = Alignment.Center) {
        // Largest rectangle with the picture's shape that fits the frame; the full frame until the size is known.
        val pictureModifier = if (videoAspect != null) Modifier.aspectRatio(videoAspect) else Modifier.fillMaxSize()
        BoxWithConstraints(modifier = pictureModifier.clipToBounds()) {
            val unit: Dp = maxHeight / OVERLAY_FRAME_UNITS
            if (logo1Bitmap != null || normalizeLogoMotion(logo1Animation) == ANIMATED_BRAND) {
                PlacedLogo(
                    bitmap = logo1Bitmap,
                    position = logo1Position,
                    sizeDp = logo1SizeDp.coerceIn(40, 180).toFloat().coerceAtMost(screenWidthDp * 0.2f),
                    motion = normalizeLogoMotion(logo1Animation),
                    phase = phase1,
                    unit = unit
                )
            }
            if (logo2Bitmap != null) {
                PlacedLogo(
                    bitmap = logo2Bitmap,
                    position = logo2Position,
                    sizeDp = logo2SizeDp.coerceIn(40, 180).toFloat().coerceAtMost(screenWidthDp * 0.2f),
                    motion = normalizeLogoMotion(logo2Animation),
                    phase = phase2,
                    unit = unit
                )
            }
        }
    }
}

@Composable
private fun BoxScope.PlacedLogo(
    bitmap: Bitmap?,
    position: String,
    sizeDp: Float,
    motion: String,
    phase: Float,
    unit: Dp
) {
    val size: Dp = sizeDp.dp
    val animated = motion == ANIMATED_BRAND
    // The animated brand is wider than a square logo: its width is 2.5 × the chosen size.
    val width: Dp = if (animated) size * 2.5f else size
    val height: Dp = if (animated) width / RAMI_ANIMATED_BRAND_ASPECT else size
    val placement: Modifier = when (position) {
        // Top corners keep a comfortable margin instead of touching the edge.
        "top_right" -> Modifier.align(Alignment.TopEnd).padding(top = unit * 24f, end = unit * 24f)
        // Clock panel: 60.5 units from the left edge; its top sits 93 units above the frame's
        // bottom, so the logo's bottom edge is lifted 101 units to leave a small gap.
        "above_clock" -> Modifier.align(Alignment.BottomStart).offset(x = unit * 60.5f - width / 2, y = -(unit * 101f))
        // LIVE tab: centre 77 units from the right; its top sits 103 units above the bottom edge.
        "above_live" -> Modifier.align(Alignment.BottomEnd).offset(x = width / 2 - unit * 77f, y = -(unit * 111f))
        else -> Modifier.align(Alignment.TopStart).padding(top = unit * 24f, start = unit * 24f)
    }
    if (animated) {
        RamiAnimatedBrandLogo(modifier = placement.size(width = width, height = height))
    } else if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "شعار القناة",
            contentScale = ContentScale.Fit,
            modifier = placement.size(size).channelLogoMotion(motion, phase)
        )
    }
}

private const val ANIMATED_BRAND = "animated_brand"
