package com.sinjartv.rstv

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/** Every logo position the admin can choose. Must match the Worker. */
val RAMI_LOGO_POSITIONS = listOf("top_left", "top_right", "above_clock", "above_live")

/** Every logo motion the admin can choose. Must match the Worker's allow-list. */
val RAMI_LOGO_MOTIONS = listOf("none", "shine", "glint", "flip", "spin", "drop", "breathe", "wipe", "swing", "animated_brand")

val RAMI_LOGO_MOTION_LABELS = linkedMapOf(
    "none" to "بدون",
    "shine" to "بريق ذهبي يمر داخل الشعار",
    "glint" to "لمعة بيضاء سريعة",
    "flip" to "قلب ثلاثي الأبعاد",
    "spin" to "دوران ثم توقف",
    "drop" to "هبوط ثم استقرار",
    "breathe" to "تنفس ناعم",
    "wipe" to "ظهور بالمسح من اليسار",
    "swing" to "تأرجح ناعم",
    "animated_brand" to "شعار متحرك ROYAL HD و RAMİ TV"
)

fun normalizeLogoMotion(value: String?): String =
    if (value != null && value in RAMI_LOGO_MOTIONS) value else "none"

/** One repeating cycle of 0..1 shared by every logo motion. */
@Composable
fun rememberLogoMotionPhase(mode: String): Float {
    val transition = rememberInfiniteTransition(label = "ramiLogoMotion")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Restart),
        label = "ramiLogoMotionPhase"
    )
    return if (mode == "none") 0f else phase
}

private fun easeOut(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return 1f - (1f - x) * (1f - x)
}

/**
 * Applies the chosen motion to a logo. `phase` is 0..1 from rememberLogoMotionPhase.
 * Light sweeps are drawn inside the logo's own shape (SrcAtop), so they never cover the background.
 */
fun Modifier.channelLogoMotion(mode: String, phase: Float): Modifier {
    val sweepPosition: Float? = when (mode) {
        "shine" -> if (phase < 0.55f) phase / 0.55f else null
        "glint" -> if (phase < 0.2f) phase / 0.2f else null
        else -> null
    }
    val sweepColor = if (mode == "glint") Color.White else Color(0xFFFFD76A)
    val sweepWidth = if (mode == "glint") 0.12f else 0.35f
    val transform = this.graphicsLayer {
        compositingStrategy = if (sweepPosition != null) CompositingStrategy.Offscreen else CompositingStrategy.Auto
        when (mode) {
            "flip" -> rotationY = 360f * easeOut(phase / 0.6f)
            "spin" -> rotationZ = 360f * easeOut(phase / 0.6f)
            "drop" -> translationY = -(1f - easeOut(phase / 0.4f)) * 24.dp.toPx()
            "wipe" -> {
            val p = (phase / 0.3f).coerceIn(0f, 1f)
            translationX = -(1f - easeOut(p)) * 40.dp.toPx()
            alpha = p
        }
        "swing" -> rotationZ = 9f * sin(2.0 * PI * phase).toFloat()
        "breathe" -> {
                val k = 1f + 0.04f * sin(2.0 * PI * phase).toFloat()
                scaleX = k; scaleY = k
            }
        }
    }
    if (sweepPosition == null) return transform
    return transform.drawWithContent {
        drawContent()
        val band = size.width * sweepWidth
        val x = -band + (size.width + band * 2f) * sweepPosition
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, sweepColor.copy(alpha = 0.95f), Color.Transparent),
                start = Offset(x, 0f),
                end = Offset(x + band, size.height)
            ),
            blendMode = BlendMode.SrcAtop
        )
    }
}
