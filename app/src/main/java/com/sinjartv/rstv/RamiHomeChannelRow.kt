package com.sinjartv.rstv

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Gold accent used by the redesigned live screen. */
internal val AccentGold = Color(0xFFD9B45A)

/**
 * One channel row of the redesigned live list: gold number on the right side of the card
 * (RTL), name and group in the middle, and the channel's own logo on the left. The active
 * channel gets a gold border and a "now watching" subtitle. No viewer counts or quality badges
 * are shown, because the app does not know them.
 */
@Composable
internal fun HomeChannelRow(
    number: Int,
    channel: RSTVChannel,
    active: Boolean,
    onPlay: () -> Unit,
    progress: Float? = null
) {
    val logo = rememberRamiLogoBitmap(channel.logoUrl)
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0xFF15151C))
            .border(1.dp, if (active) AccentGold else Color(0xFF2A2A33), shape)
            .clickable(onClick = onPlay)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (logo != null) {
            Image(
                bitmap = logo.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(width = 56.dp, height = 40.dp)
            )
        } else {
            Spacer(Modifier.size(width = 56.dp, height = 40.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                channel.name,
                color = Color(0xFFF7F3E8),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                if (active) "الآن • مباشر" else (channel.group?.takeIf { it.isNotBlank() } ?: "مباشر"),
                color = if (active) AccentGold else Color(0xFF9A9A9A),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (progress != null) {
                Spacer(Modifier.height(6.dp))
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)),
                    color = AccentGold,
                    trackColor = Color(0xFF2A2A33)
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(
            number.toString().padStart(2, '0'),
            color = AccentGold,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(44.dp)
        )
    }
}

/**
 * Current programme card shown under the player. It only appears when the guide has a
 * programme for the channel right now, so nothing is invented when no guide is loaded.
 */
@Composable
internal fun ProgrammeHeroCard(programme: GuideProgramme, nowMillis: Long) {
    val fmt = java.text.SimpleDateFormat("HH:mm", java.util.Locale.US).apply {
        timeZone = java.util.TimeZone.getTimeZone("Asia/Damascus")
    }
    val total = (programme.endMillis - programme.startMillis).coerceAtLeast(1L)
    val progress = ((nowMillis - programme.startMillis).toFloat() / total).coerceIn(0f, 1f)
    val remainingMinutes = ((programme.endMillis - nowMillis) / 60_000L).coerceAtLeast(0L)
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0xFF15151C))
            .border(1.dp, AccentGold.copy(alpha = 0.6f), shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            programme.title,
            color = Color(0xFFF7F3E8),
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            "${fmt.format(java.util.Date(programme.startMillis))} - ${fmt.format(java.util.Date(programme.endMillis))}  •  الآن مباشر  •  متبقي $remainingMinutes دقيقة",
            color = Color(0xFF9A9A9A),
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        androidx.compose.material3.LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
            color = AccentGold,
            trackColor = Color(0xFF2A2A33)
        )
    }
}

/** Progress (0..1) of the programme on air now, or null when the guide has nothing for this channel. */
internal fun currentProgrammeProgress(channel: RSTVChannel, programmes: List<GuideProgramme>): Float? {
    val tvgId = channel.tvgId?.takeIf { it.isNotBlank() } ?: return null
    val now = System.currentTimeMillis()
    val programme = programmes.firstOrNull { it.channelId == tvgId && it.startMillis <= now && it.endMillis > now } ?: return null
    val total = (programme.endMillis - programme.startMillis).coerceAtLeast(1L)
    return ((now - programme.startMillis).toFloat() / total).coerceIn(0f, 1f)
}
