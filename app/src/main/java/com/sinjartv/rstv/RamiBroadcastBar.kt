package com.sinjartv.rstv

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import android.graphics.Bitmap
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

private val GoldLight = Color(0xFFF3D98C)
private val TabTextColor = Color(0xFF2A1C05)

/** The strip artwork was measured on a 16:9 frame that is 756 units tall. */
private const val FRAME_HEIGHT_UNITS = 756f

/**
 * Bottom news strip drawn from the supplied artwork. Everything is positioned in units of the
 * frame height, so it keeps the same proportions on any screen. Clock (Damascus / Greenwich
 * alternating every 10 seconds, pulsing), scrolling ticker (left to right) and LIVE / rerun tab
 * (pulsing) can each be shown or hidden independently.
 */
@Composable
fun RamiBroadcastBar(
    clockEnabled: Boolean,
    clockTextColor: String,
    tickerEnabled: Boolean,
    tickerText: String,
    tickerTextSizeSp: Int,
    liveTagEnabled: Boolean,
    liveTagMode: String,
    clockTransparent: Boolean = false,
    liveTransparent: Boolean = false,
    serverTimeOffsetMs: Long = 0L,
    tickerLogoUrl: String? = null,
    modifier: Modifier = Modifier
) {
    val timeColor = if (clockTextColor == "gold") GoldLight else Color.White
    val tickerLogo = rememberRamiLogoBitmap(tickerLogoUrl)

    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(serverTimeOffsetMs) {
        while (true) {
            nowMs = System.currentTimeMillis() + serverTimeOffsetMs
            delay(1000L - (System.currentTimeMillis() % 1000L))
        }
    }
    val showGreenwich = (nowMs / 10_000L) % 2L == 1L
    val clockZone = if (showGreenwich) "UTC" else "Asia/Damascus"
    val clockLabel = if (showGreenwich) "غرينتش" else "دمشق"
    val clockText = SimpleDateFormat("HH:mm", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone(clockZone) }
        .format(Date(nowMs))

    // Only the colon pulses; the digits stay still.
    val colonAlpha = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        while (true) {
            colonAlpha.snapTo(0.15f)
            colonAlpha.animateTo(1f, tween(durationMillis = 700))
            delay(300L)
        }
    }
    val tabTransition = rememberInfiniteTransition(label = "live-tab")
    val tabAlpha by tabTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(durationMillis = 900), repeatMode = RepeatMode.Reverse),
        label = "live-tab-alpha"
    )
    val tabLabel = if (liveTagMode == "rerun") "إعادة" else "مباشر"

    // Keep the artwork's left-to-right layout regardless of the app's RTL setting.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
            val unit: Dp = maxHeight / FRAME_HEIGHT_UNITS
            val fullWidth: Dp = maxWidth
            val stripHeight = unit * 389f
            val clockWidth = unit * 121f
            val tabWidth = unit * 154f
            val barStart: Dp = if (clockEnabled) clockWidth else 0.dp

            Box(modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().height(stripHeight)) {
                if (tickerEnabled) {
                    Image(
                        painter = painterResource(R.drawable.rami_strip_bar),
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.offset(x = barStart, y = unit * 296f)
                            .width(fullWidth - barStart).height(unit * 93f)
                    )
                    val tickerStart = barStart + unit * 6f
                    val tickerEnd = fullWidth
                    val tickerWidth = (tickerEnd - tickerStart).coerceAtLeast(0.dp)
                    ScrollingTicker(
                        logo = tickerLogo,
                        text = tickerText.ifBlank { "معاينة الشريط الإخباري" },
                        fontSize = (unit.value * 22f * tickerTextSizeSp.coerceIn(10, 28) / 14f).coerceAtLeast(13f).sp,
                        modifier = Modifier.offset(x = tickerStart, y = unit * 330f)
                            .width(tickerWidth).height(unit * 38f)
                    )
                }
                if (clockEnabled) {
                    if (!clockTransparent) {
                        Image(
                            painter = painterResource(R.drawable.rami_strip_clock),
                            contentDescription = null,
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.offset(x = 0.dp, y = unit * 296f).size(width = clockWidth, height = unit * 93f)
                        )
                    }
                    // Time and zone name share one column, centred in the clock panel, so the label sits directly under the digits.
                    Box(
                        modifier = Modifier.offset(x = 0.dp, y = unit * 296f).size(width = clockWidth, height = unit * 93f),
                        contentAlignment = Alignment.Center
                    ) {
                        val clockParts = clockText.split(":")
                        val digitStyle = androidx.compose.ui.text.TextStyle(fontSize = (unit.value * 22f).coerceAtLeast(14f).sp, fontWeight = FontWeight.Bold)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(clockParts.getOrElse(0) { "" }, color = timeColor, style = digitStyle)
                                Text(":", color = timeColor.copy(alpha = colonAlpha.value), style = digitStyle)
                                Text(clockParts.getOrElse(1) { "" }, color = timeColor, style = digitStyle)
                            }
                            Text(
                                clockLabel,
                                color = GoldLight,
                                fontSize = (unit.value * 13f).coerceAtLeast(10f).sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                if (liveTagEnabled) {
                    Box(
                        modifier = Modifier.offset(x = fullWidth - tabWidth, y = unit * 286f)
                            .size(width = tabWidth, height = unit * 45f),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!liveTransparent) {
                            Image(
                                painter = painterResource(R.drawable.rami_strip_tab),
                                contentDescription = null,
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Text(
                            tabLabel,
                            color = TabTextColor.copy(alpha = if (liveTagMode == "rerun") 1f else tabAlpha),
                            fontSize = (unit.value * 16f).coerceAtLeast(12f).sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/** Replaces each "&" in the ticker text with the channel logo; other characters stay as they are. */
private fun tickerAnnotated(text: String, logo: Bitmap?): AnnotatedString = buildAnnotatedString {
    text.forEach { ch ->
        if (ch == '&' && logo != null) appendInlineContent("logo", "&") else append(ch)
    }
}

private fun tickerInlineContent(logo: Bitmap?, fontSize: TextUnit): Map<String, InlineTextContent> =
    if (logo == null) emptyMap() else mapOf(
        "logo" to InlineTextContent(
            Placeholder(fontSize * 1.4f, fontSize * 1.4f, PlaceholderVerticalAlign.Center)
        ) {
            Image(bitmap = logo.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize())
        }
    )

/** Text that travels from the left edge of the bar to the right edge and starts again. */
@Composable
private fun ScrollingTicker(logo: Bitmap?, text: String, fontSize: TextUnit, modifier: Modifier) {
    var boxPx by remember { mutableStateOf(0) }
    var textPx by remember { mutableStateOf(0) }
    val transition = rememberInfiniteTransition(label = "ticker")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(durationMillis = 24_000, easing = LinearEasing), repeatMode = RepeatMode.Restart),
        label = "ticker-progress"
    )
    Box(
        modifier = modifier.clipToBounds().onSizeChanged { boxPx = it.width },
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = remember(text, logo) { tickerAnnotated(text, logo) },
            inlineContent = remember(logo, fontSize) { tickerInlineContent(logo, fontSize) },
            style = TextStyle(textDirection = TextDirection.Rtl),
            color = Color.White,
            fontSize = fontSize,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .wrapContentWidth(align = Alignment.Start, unbounded = true)
                .onSizeChanged { textPx = it.width }
                .offset { IntOffset((-textPx + progress * (boxPx + textPx)).roundToInt(), 0) }
        )
    }
}
