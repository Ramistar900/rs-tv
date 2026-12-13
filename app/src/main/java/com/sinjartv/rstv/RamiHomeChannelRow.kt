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
    onPlay: () -> Unit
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
        Text(
            number.toString().padStart(2, '0'),
            color = AccentGold,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(44.dp)
        )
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
        }
        Spacer(Modifier.width(10.dp))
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
    }
}
