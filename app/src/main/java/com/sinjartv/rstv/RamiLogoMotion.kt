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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** Every logo motion the admin can choose. Must match the Worker's allow-list. */
val RAMI_LOGO_MOTIONS = listOf(
    "none", "float", "pulse", "slide", "sway", "zoom",
    "fade", "blink", "bounce", "flip", "shake"
)

val RAMI_LOGO_MOTION_LABELS = linkedMapOf(
    "none" to "بدون",
    "float" to "عائم",
    "pulse" to "نبض",
    "slide" to "انزلاق",
    "sway" to "تأرجح",
    "zoom" to "تكبير",
    "fade" to "شفافية",
    "blink" to "وميض",
    "bounce" to "قفز",
    "flip" to "دوران",
    "shake" to "اهتزاز"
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
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "ramiLogoMotionPhase"
    )
    return if (mode == "none") 0f else phase
}

/** Applies the chosen motion to a logo. `phase` is 0..1 from rememberLogoMotionPhase. */
fun Modifier.channelLogoMotion(mode: String, phase: Float): Modifier = this.graphicsLayer {
    val wave = sin(2.0 * PI * phase).toFloat()          // -1..1
    val unit = 0.5f + 0.5f * wave                        // 0..1
    when (mode) {
        "float" -> { translationY = wave * 8.dp.toPx() }
        "bounce" -> { translationY = -abs(wave) * 12.dp.toPx() }
        "slide" -> {
            val travel = 2f * phase - 1f                       // -1 -> 1, left to right
            translationX = travel * 14.dp.toPx()
            alpha = 1f - 0.5f * abs(travel)
        }
        "shake" -> { translationX = sin(2.0 * PI * phase * 6).toFloat() * 3.dp.toPx() }
        "pulse" -> { val k = 1f + 0.07f * unit; scaleX = k; scaleY = k }
        "zoom" -> { val k = 0.85f + 0.25f * unit; scaleX = k; scaleY = k }
        "sway" -> { rotationZ = wave * 6f }
        "flip" -> { rotationY = 360f * phase }
        "fade" -> { alpha = 0.35f + 0.65f * unit }
        "blink" -> { alpha = if (phase < 0.5f) 1f else 0.2f }
    }
}
