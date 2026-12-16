package com.sinjartv.rstv

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Search screen for the bottom bar. Filters the channels already visible in the current
 * tab set by name; it does not fetch anything new.
 */
@Composable
internal fun RamiSearchContent(
    channels: List<RSTVChannel>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onPlay: (RSTVChannel) -> Unit,
    onToggleFavorite: (RSTVChannel) -> Unit,
    isFavorite: (RSTVChannel) -> Boolean,
    modifier: Modifier = Modifier
) {
    val query = searchQuery.trim()
    val results = if (query.isEmpty()) emptyList()
    else channels.filter { it.name.contains(query, ignoreCase = true) }.take(200)

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text("البحث", color = Color(0xFFF7F3E8), fontSize = 21.sp)
        Spacer(Modifier.size(10.dp))
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            leadingIcon = { Icon(Icons.Outlined.Search, null) },
            placeholder = { Text("ابحث عن قناة بالاسم") }
        )
        Spacer(Modifier.size(12.dp))
        when {
            query.isEmpty() -> Text("اكتب اسم القناة لتظهر النتائج.", color = Color(0xFF9A9A9A), fontSize = 13.sp)
            results.isEmpty() -> Text("لا توجد نتائج لـ \"$query\".", color = Color(0xFF9A9A9A), fontSize = 13.sp)
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(results, key = { RemotePlaylistMerger.canonicalStreamKey(it.streamUrl, it.httpHeaders) }) { channel ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onPlay(channel) }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(channel.name, color = Color(0xFFF7F3E8), fontSize = 15.sp, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        IconButton(onClick = { onToggleFavorite(channel) }) {
                            Icon(
                                if (isFavorite(channel)) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "المفضلة"
                            )
                        }
                    }
                }
            }
        }
    }
}
