package com.sinjartv.rstv

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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

private val BroadcastRed = Color(0xFFE11D2E)
private val ClockDark = Color(0xFF070B14)

private fun broadcastBarColor(name: String): Color = when (name) {
    "red" -> Color(0xFF9E1B24)
    "blue" -> Color(0xFF123F78)
    "green" -> Color(0xFF17633E)
    "gold" -> Color(0xFF8A6818)
    "purple" -> Color(0xFF553078)
    else -> Color(0xDD101010)
}

/**
 * Broadcast-style lower third, matching the news-channel layout:
 * a headline band with a red rule, then a bottom strip holding the clock
 * (with a LIVE badge), a red "عاجل" label and the scrolling ticker text.
 */
@Composable
fun RamiBroadcastBar(
    channelName: String,
    time: String,
    clockEnabled: Boolean,
    clockTextColor: String,
    tickerEnabled: Boolean,
    tickerText: String,
    tickerBackground: String,
    tickerTextSizeSp: Int,
    modifier: Modifier = Modifier
) {
    val bar = broadcastBarColor(tickerBackground)
    val timeColor = if (clockTextColor == "gold") Color(0xFFFFD66B) else Color.White
    // Bar content is laid out left-to-right regardless of the app's RTL setting.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(modifier = modifier.fillMaxWidth()) {
            if (tickerEnabled) {
                Box(
                    modifier = Modifier.fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(bar, bar.copy(alpha = 0.7f))))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        channelName.ifBlank { "بث مباشر" },
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                Box(Modifier.fillMaxWidth().height(3.dp).background(BroadcastRed))
            }
            if (clockEnabled || tickerEnabled) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(40.dp).background(bar),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (clockEnabled) {
                        Box(
                            modifier = Modifier.fillMaxHeight().width(118.dp).background(ClockDark)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Box(
                                modifier = Modifier.align(Alignment.TopStart)
                                    .background(BroadcastRed, RoundedCornerShape(2.dp))
                                    .padding(horizontal = 4.dp, vertical = 0.dp)
                            ) {
                                Text("LIVE", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            }
                            Row(
                                modifier = Modifier.align(Alignment.BottomStart),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(time, color = timeColor, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                Text("سوريا", color = Color.White.copy(alpha = 0.85f), fontSize = 10.sp)
                            }
                        }
                    }
                    if (tickerEnabled) {
                        Box(
                            modifier = Modifier.fillMaxHeight().background(BroadcastRed).padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("عاجل", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            tickerText.ifBlank { "معاينة الشريط الإخباري" },
                            color = Color.White,
                            fontSize = tickerTextSizeSp.coerceIn(12, 22).sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            modifier = Modifier.weight(1f).padding(horizontal = 10.dp).basicMarquee(
                                iterations = Int.MAX_VALUE,
                                initialDelayMillis = 10_000,
                                velocity = 34.dp
                            )
                        )
                    }
                }
            }
        }
    }
}
