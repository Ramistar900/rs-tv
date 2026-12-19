package com.sinjartv.rstv

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxScope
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

private const val OVERLAY_FRAME_UNITS = 756f

/**
 * Draws up to two channel logos over the video. Positions are measured in the same units as
 * the news strip (frame height / 756), so they stay aligned with the clock, LIVE tab and ticker:
 *  - top_left / top_right: inside the top corners, with a comfortable margin.
 *  - above_clock: centred above the clock panel.
 *  - above_live: centred above the LIVE tab.
 * Each logo runs its own motion. A logo that has no bitmap yet is simply not drawn.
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
    modifier: Modifier = Modifier
) {
    val screenWidthDp = LocalConfiguration.current.screenWidthDp.toFloat()
    val screenHeightDp = LocalConfiguration.current.screenHeightDp.toFloat()
    val phase1 = rememberLogoMotionPhase(normalizeLogoMotion(logo1Animation))
    val phase2 = rememberLogoMotionPhase(normalizeLogoMotion(logo2Animation))

    BoxWithConstraints(modifier = modifier.clipToBounds()) {
        val unit: Dp = maxHeight / OVERLAY_FRAME_UNITS
        if (logo1Bitmap != null) {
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
                sizeDp = logo2SizeDp.coerceIn(40, 180).toFloat().coerceAtMost(screenWidthDp * 0.2f).coerceAtMost(screenHeightDp * 0.2f),
                motion = normalizeLogoMotion(logo2Animation),
                phase = phase2,
                unit = unit
            )
        }
    }
}

@Composable
private fun BoxScope.PlacedLogo(
    bitmap: Bitmap,
    position: String,
    sizeDp: Float,
    motion: String,
    phase: Float,
    unit: Dp
) {
    val size: Dp = sizeDp.dp
    val placement: Modifier = when (position) {
        // Top corners keep a comfortable margin instead of touching the edge.
        "top_right" -> Modifier.align(Alignment.TopEnd).padding(top = maxOf(unit * 24f, 12.dp), end = maxOf(unit * 24f, 12.dp))
        // Clock panel: 60.5 units from the left edge; its top sits 93 units above the frame's
        // bottom, so the logo's bottom edge is lifted 101 units to leave a small gap.
        "above_clock" -> Modifier.align(Alignment.BottomStart).offset(x = unit * 60.5f - size / 2, y = -(unit * 101f))
        // LIVE tab: centre 77 units from the right; its top sits 103 units above the bottom edge.
        "above_live" -> Modifier.align(Alignment.BottomEnd).offset(x = size / 2 - unit * 77f, y = -(unit * 111f))
        else -> Modifier.align(Alignment.TopStart).padding(top = unit * 24f, start = unit * 24f)
    }
    Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = "شعار القناة",
        contentScale = ContentScale.Fit,
        modifier = placement.size(size).channelLogoMotion(motion, phase)
    )
}
