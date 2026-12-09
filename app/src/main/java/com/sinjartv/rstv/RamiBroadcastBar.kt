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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val GoldAccent = Color(0xFFE2BE6A)
private val ClockPanel = Color(0xFF060C18)
private val LiveNavy = Color(0xFF0B1A33)

private fun broadcastBarColor(name: String): Color = when (name) {
    "red" -> Color(0xFF7A1420)
    "blue" -> Color(0xFF0E2A52)
    "green" -> Color(0xFF14432C)
    "gold" -> Color(0xFF5C4612)
    "purple" -> Color(0xFF3E2360)
    else -> Color(0xFF07090F)
}

/**
 * Bottom broadcast strip: clock panel, scrolling ticker and a gold "مباشر" tag.
 * Each part is shown or hidden independently.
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
    val bar = broadcastBarColor(tickerBackground)
    val timeColor = if (clockTextColor == "gold") GoldAccent else Color.White
    val showStrip = clockEnabled || tickerEnabled
    // Laid out left-to-right regardless of the app's RTL setting.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(modifier = modifier.fillMaxWidth()) {
            if (showStrip) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(Modifier.fillMaxWidth().height(2.dp).background(GoldAccent))
                    Row(
                        modifier = Modifier.fillMaxWidth().height(46.dp).background(bar),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (clockEnabled) {
                            Column(
                                modifier = Modifier.fillMaxHeight().width(124.dp)
                                    .background(ClockPanel, RoundedCornerShape(topEnd = 10.dp))
                                    .padding(horizontal = 10.dp),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(time, color = timeColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                Text("سوريا", color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp)
                            }
                        }
                        if (tickerEnabled) {
                            Text(
                                tickerText.ifBlank { "معاينة الشريط الإخباري" },
                                color = Color.White,
                                fontSize = tickerTextSizeSp.coerceIn(12, 22).sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                modifier = Modifier.weight(1f).padding(horizontal = 14.dp).basicMarquee(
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
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = (-12).dp, y = (-22).dp)
                        .background(GoldAccent, RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                        .padding(horizontal = 14.dp, vertical = 3.dp)
                ) {
                    Text("مباشر", color = LiveNavy, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
