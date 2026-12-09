package com.sinjartv.rstv

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val GoldLight = Color(0xFFF3D98C)
private val GoldDeep = Color(0xFFC79A45)
private val ClockPanelTop = Color(0xFF13284A)
private val ClockPanelBottom = Color(0xFF060D1C)
private val NavyText = Color(0xFF0A1830)

private fun broadcastBarColors(name: String): Pair<Color, Color> = when (name) {
    "red" -> Color(0xFF8E1B2A) to Color(0xFF4A0C15)
    "blue" -> Color(0xFF1B3D6E) to Color(0xFF0A1A33)
    "green" -> Color(0xFF1B6040) to Color(0xFF0B3322)
    "gold" -> Color(0xFF7A5A18) to Color(0xFF3D2C0A)
    "purple" -> Color(0xFF4E2D7E) to Color(0xFF261440)
    else -> Color(0xFF14171F) to Color(0xFF06070B)
}

/**
 * Bottom news strip laid out as fractions of the 16:9 video frame, so it keeps the
 * reference proportions on any screen: a tall clock panel on the left, a shorter
 * scrolling ticker bar beside it, and a gold "مباشر" tab sitting on the bar's right end.
 * Clock, ticker and tab are each shown or hidden independently.
 */
@Composable
fun RamiBroadcastBar(
    time: String,
    clockEnabled: Boolean,
    clockTextColor: String,
    tickerEnabled: Boolean,
    tickerText: String,
    tickerBackground: String,
    tickerTextSizeSp: Int,
    liveTagEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val (barTop, barBottom) = broadcastBarColors(tickerBackground)
    val barBrush = Brush.verticalGradient(listOf(barTop, barBottom))
    val panelBrush = Brush.verticalGradient(listOf(ClockPanelTop, ClockPanelBottom))
    val goldRule = Brush.horizontalGradient(listOf(GoldDeep, GoldLight, GoldDeep))
    val timeColor = if (clockTextColor == "gold") GoldLight else Color.White
    // Laid out left-to-right regardless of the app's RTL setting.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
            // Reference proportions, measured against the frame (1344x756 reference).
            val barH = maxHeight * 0.066f
            val panelH = maxHeight * 0.116f
            val panelW = maxWidth * 0.16f
            val tagH = maxHeight * 0.045f
            val tagW = maxWidth * 0.09f
            val tickerSp = (maxHeight.value * 0.042f * tickerTextSizeSp.coerceIn(10, 28) / 14f)
                .coerceIn(10f, 28f).sp
            val timeSp = (maxHeight.value * 0.075f).coerceIn(14f, 44f).sp
            val labelSp = (maxHeight.value * 0.03f).coerceIn(8f, 16f).sp
            val panelStart = if (clockEnabled) panelW else 0.dp

            if (tickerEnabled) {
                Box(
                    modifier = Modifier.align(Alignment.BottomStart)
                        .padding(start = panelStart)
                        .fillMaxWidth()
                        .height(barH)
                        .background(barBrush)
                ) {
                    Box(Modifier.align(Alignment.TopStart).fillMaxWidth().height(2.dp).background(goldRule))
                    Text(
                        tickerText.ifBlank { "معاينة الشريط الإخباري" },
                        color = Color.White,
                        fontSize = tickerSp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        modifier = Modifier.align(Alignment.CenterStart).fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .basicMarquee(
                                iterations = Int.MAX_VALUE,
                                initialDelayMillis = 10_000,
                                velocity = 34.dp
                            )
                    )
                }
            }

            if (clockEnabled) {
                Column(
                    modifier = Modifier.align(Alignment.BottomStart)
                        .width(panelW)
                        .height(panelH)
                        .background(panelBrush),
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(Modifier.fillMaxWidth().height(2.dp).background(goldRule))
                    Text(
                        time,
                        color = timeColor,
                        fontSize = timeSp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 12.dp)
                    )
                    Text(
                        "سوريا",
                        color = GoldLight.copy(alpha = 0.9f),
                        fontSize = labelSp,
                        modifier = Modifier.padding(start = 12.dp)
                    )
                }
            }

            if (liveTagEnabled) {
                Box(
                    modifier = Modifier.align(Alignment.BottomEnd)
                        .offset(y = -barH)
                        .width(tagW)
                        .height(tagH)
                        .background(goldRule, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "مباشر",
                        color = NavyText,
                        fontSize = (tagH.value * 0.5f).coerceIn(9f, 20f).sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
