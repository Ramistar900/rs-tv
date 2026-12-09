package com.sinjartv.rstv

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
 * Bottom news strip in the reference style: navy gradient bar with gold rules,
 * a clock panel (time over city), scrolling ticker text and a gold "مباشر" tag.
 * Clock, ticker and tag are each shown or hidden independently.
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
    val goldRule = Brush.horizontalGradient(listOf(GoldDeep, GoldLight, GoldDeep))
    val timeColor = if (clockTextColor == "gold") GoldLight else Color.White
    val showStrip = clockEnabled || tickerEnabled
    // Laid out left-to-right regardless of the app's RTL setting.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(modifier = modifier.fillMaxWidth()) {
            if (showStrip) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(Modifier.fillMaxWidth().height(2.dp).background(goldRule))
                    Row(
                        modifier = Modifier.fillMaxWidth().height(50.dp).background(barBrush),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (clockEnabled) {
                            Column(
                                modifier = Modifier.fillMaxHeight().width(132.dp)
                                    .background(Brush.verticalGradient(listOf(ClockPanelTop, ClockPanelBottom)))
                                    .padding(start = 12.dp, end = 8.dp),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(time, color = timeColor, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                Text("سوريا", color = GoldLight.copy(alpha = 0.9f), fontSize = 10.sp)
                            }
                            Box(Modifier.fillMaxHeight().width(2.dp).background(goldRule))
                        }
                        if (tickerEnabled) {
                            Text(
                                tickerText.ifBlank { "معاينة الشريط الإخباري" },
                                color = Color.White,
                                fontSize = tickerTextSizeSp.coerceIn(12, 22).sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                modifier = Modifier.weight(1f).padding(horizontal = 16.dp).basicMarquee(
                                    iterations = Int.MAX_VALUE,
                                    initialDelayMillis = 10_000,
                                    velocity = 34.dp
                                )
                            )
                        }
                    }
                }
            }
            if (liveTagEnabled) {
                Box(
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = (-12).dp, y = (-24).dp)
                        .background(goldRule, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Text("مباشر", color = NavyText, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
