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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.media3.common.Player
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
    progress: Float? = null,
    favorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null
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
        if (onToggleFavorite != null) {
            androidx.compose.material3.IconButton(onClick = onToggleFavorite) {
                androidx.compose.material3.Icon(
                    imageVector = if (favorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (favorite) "إزالة من المفضلة" else "إضافة إلى المفضلة",
                    tint = if (favorite) AccentGold else Color(0xFF8A8A96)
                )
            }
        }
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


/** Same as [currentProgrammeProgress], but reads a pre-grouped guide so each row does not scan every programme. */
internal fun currentProgrammeProgressFrom(
    channel: RSTVChannel,
    programmesByChannel: Map<String, List<GuideProgramme>>
): Float? {
    val tvgId = channel.tvgId?.takeIf { it.isNotBlank() } ?: return null
    val candidates = programmesByChannel[tvgId] ?: return null
    val now = System.currentTimeMillis()
    val programme = candidates.firstOrNull { it.startMillis <= now && it.endMillis > now } ?: return null
    val total = (programme.endMillis - programme.startMillis).coerceAtLeast(1L)
    return ((now - programme.startMillis).toFloat() / total).coerceIn(0f, 1f)
}

/** Programme on air now for a channel, or null when the guide has nothing for it. */
internal fun currentProgramme(channel: RSTVChannel, programmes: List<GuideProgramme>): GuideProgramme? {
    val tvgId = channel.tvgId?.takeIf { it.isNotBlank() } ?: return null
    val now = System.currentTimeMillis()
    return programmes.firstOrNull { it.channelId == tvgId && it.startMillis <= now && it.endMillis > now }
}

/** Tracks whether the player is buffering, so the gold spinner shows while a channel loads. */
@Composable
internal fun rememberPlayerIsBuffering(player: Player): State<Boolean> {
    val state = remember(player) { mutableStateOf(player.playbackState == Player.STATE_BUFFERING) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                state.value = playbackState == Player.STATE_BUFFERING
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    return state
}

/** Tracks whether the player is playing, so the play/pause icon stays correct. */
@Composable
internal fun rememberPlayerIsPlaying(player: Player): State<Boolean> {
    val state = remember(player) { mutableStateOf(player.isPlaying) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                state.value = isPlaying
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    return state
}

/**
 * Controls drawn over the bottom edge of the player: play/pause, mute, the clock with the
 * programme end time (when the guide has it), and fullscreen. Each button does its job on the player.
 */
@Composable
internal fun RamiPlayerControls(
    player: Player,
    programme: GuideProgramme?,
    onFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPlaying by rememberPlayerIsPlaying(player)
    var muted by remember { mutableStateOf(false) }
    val fmt = java.text.SimpleDateFormat("HH:mm", java.util.Locale.US).apply {
        timeZone = java.util.TimeZone.getTimeZone("Asia/Damascus")
    }
    val nowText = fmt.format(java.util.Date())
    val timeText = programme?.let { "$nowText / ${fmt.format(java.util.Date(it.endMillis))}" } ?: nowText
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000))))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = { if (player.isPlaying) player.pause() else player.play() }) {
            Icon(
                if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                contentDescription = if (isPlaying) "إيقاف مؤقت" else "تشغيل",
                tint = Color.White
            )
        }
        IconButton(onClick = {
            muted = !muted
            player.volume = if (muted) 0f else 1f
        }) {
            Icon(
                if (muted) Icons.Outlined.VolumeOff else Icons.Outlined.VolumeUp,
                contentDescription = if (muted) "تشغيل الصوت" else "كتم الصوت",
                tint = Color.White
            )
        }
        Text(timeText, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onFullscreen) {
            Icon(Icons.Outlined.Fullscreen, contentDescription = "ملء الشاشة", tint = Color.White)
        }
    }
}
