package com.sinjartv.rstv

import androidx.compose.foundation.Image
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val GoldLight = Color(0xFFF3D98C)

/**
 * Bottom news strip built from the supplied artwork (rami_strip_clock / _bar / _tab,
 * cut from the 1344x389 reference with the weather panel removed). Live text is drawn
 * at the artwork's own positions. Clock, ticker and LIVE tab are shown or hidden
 * independently; the bar stretches to the full width when the clock is hidden.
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
    val timeColor = if (clockTextColor == "gold") GoldLight else Color.White
    // Keep the artwork's left-to-right layout regardless of the app's RTL setting.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
            // The artwork is 1344 x 389 px. Every position below is in those pixels.
            val unit = maxWidth.value / 1344f
            fun px(v: Float): Dp = (unit * v).dp

            Box(modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().height(px(389f))) {
                if (tickerEnabled) {
                    val barX = if (clockEnabled) 121f else 0f
                    val barW = if (clockEnabled) 1223f else 1344f
                    Image(
                        painter = painterResource(R.drawable.rami_strip_bar),
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.offset(x = px(barX), y = px(296f)).size(width = px(barW), height = px(93f))
                    )
                    val fontPx = 22f * tickerTextSizeSp.coerceIn(10, 28) / 14f
                    Box(
                        modifier = Modifier.offset(x = px(240f), y = px(330f)).size(width = px(1060f), height = px(38f)),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            tickerText.ifBlank { "معاينة الشريط الإخباري" },
                            color = Color.White,
                            fontSize = (unit * fontPx).sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            modifier = Modifier.basicMarquee(
                                iterations = Int.MAX_VALUE,
                                initialDelayMillis = 10_000,
                                velocity = 34.dp
                            )
                        )
                    }
                }
                if (clockEnabled) {
                    Image(
                        painter = painterResource(R.drawable.rami_strip_clock),
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.offset(x = px(0f), y = px(296f)).size(width = px(121f), height = px(93f))
                    )
                    Box(
                        modifier = Modifier.offset(x = px(0f), y = px(316f)).size(width = px(121f), height = px(36f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(time, color = timeColor, fontSize = (unit * 30f).sp, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier.offset(x = px(0f), y = px(349f)).size(width = px(121f), height = px(20f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("سوريا", color = GoldLight.copy(alpha = 0.9f), fontSize = (unit * 13f).sp)
                    }
                }
                if (liveTagEnabled) {
                    Image(
                        painter = painterResource(R.drawable.rami_strip_tab),
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.offset(x = px(1190f), y = px(286f)).size(width = px(154f), height = px(45f))
                    )
                }
            }
        }
    }
}
