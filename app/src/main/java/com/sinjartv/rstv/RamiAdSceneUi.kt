package com.sinjartv.rstv

import android.widget.ImageView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.bumptech.glide.Glide
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch

private fun sceneColor(value: String, fallback: Color): Color =
    runCatching { Color(android.graphics.Color.parseColor(value)) }.getOrDefault(fallback)

@Composable
internal fun RamiAdSceneRenderer(
    channelId: String,
    player: Player?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var scenes by remember(channelId) { mutableStateOf<List<RamiAdScene>>(emptyList()) }
    var loadError by remember(channelId) { mutableStateOf<String?>(null) }
    var sceneIndex by remember(channelId) { mutableStateOf(0) }

    LaunchedEffect(channelId) {
        runCatching { withContext(Dispatchers.IO) { RamiTvCloudCatalog.loadAdScenes(channelId) } }
            .onSuccess { scenes = it; loadError = null }
            .onFailure { loadError = it.message ?: "تعذر تحميل مشاهد القناة الإعلانية" }
    }

    val scene = scenes.getOrNull(sceneIndex)
    LaunchedEffect(channelId, sceneIndex, scene?.durationSeconds, player) {
        if (scene == null) return@LaunchedEffect
        if (scene.type == "video" && scene.mediaUrl != null) {
            if (player != null) {
                player.stop()
                player.clearMediaItems()
                player.setMediaItem(MediaItem.fromUri(scene.mediaUrl))
                player.prepare()
                player.playWhenReady = true
            }
        } else {
            player?.stop()
            player?.clearMediaItems()
        }
        delay(scene.durationSeconds * 1000L)
        if (scenes.isNotEmpty()) sceneIndex = (sceneIndex + 1) % scenes.size
    }

    DisposableEffect(channelId, player) {
        onDispose {
            player?.stop()
            player?.clearMediaItems()
        }
    }

    Box(modifier = modifier.fillMaxSize().background(scene?.let { sceneColor(it.backgroundColor, Color(0xFF08090C)) } ?: Color.Black), contentAlignment = Alignment.Center) {
        when {
            scene == null && loadError != null -> Text(loadError.orEmpty(), color = Color.White, textAlign = TextAlign.Center)
            scene == null -> Text("جارٍ تحميل القناة الإعلانية…", color = Color.White)
            scene.type == "image" || scene.type == "gif" -> {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { viewContext ->
                        ImageView(viewContext).apply {
                            scaleType = ImageView.ScaleType.FIT_CENTER
                            Glide.with(this).load(scene.mediaUrl).into(this)
                        }
                    },
                    update = { view -> Glide.with(view).load(scene.mediaUrl).into(view) }
                )
            }
            scene.type == "video" && player == null -> Text(
                "مشغل الفيديو غير متاح حالياً",
                color = Color.White,
                textAlign = TextAlign.Center
            )
            scene.type == "video" -> AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { viewContext ->
                    PlayerView(viewContext).apply {
                        this.player = player
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        keepScreenOn = true
                    }
                },
                update = { view -> view.player = player; view.useController = false }
            )
            scene.type == "table" -> Column(
                modifier = Modifier.fillMaxWidth(0.92f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (scene.title.isNotBlank()) Text(scene.title, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterHorizontally))
                scene.rows.forEachIndexed { rowIndex, cells ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        cells.forEach { cell ->
                            Box(
                                modifier = Modifier.weight(1f).background(
                                    if (scene.headerRow && rowIndex == 0) sceneColor(scene.headerBackground, Color(0xFFB89445))
                                    else sceneColor(scene.cellBackground, Color(0xFF202020)),
                                    RoundedCornerShape(5.dp)
                                ).padding(horizontal = 8.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(cell, color = sceneColor(scene.textColor, Color.White), fontSize = scene.fontSize.coerceIn(12, 64).sp, fontWeight = if (scene.headerRow && rowIndex == 0) FontWeight.Bold else FontWeight.Medium, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }
            else -> Column(
                modifier = Modifier.fillMaxWidth(0.86f).align(
                    when (scene.verticalPosition) {
                        "top" -> Alignment.TopCenter
                        "bottom" -> Alignment.BottomCenter
                        else -> Alignment.Center
                    }
                ).padding(vertical = 28.dp),
                horizontalAlignment = when (scene.alignment) {
                    "start" -> Alignment.Start
                    "end" -> Alignment.End
                    else -> Alignment.CenterHorizontally
                },
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                if (scene.title.isNotBlank()) Text(scene.title, color = sceneColor(scene.textColor, Color.White), fontSize = (scene.fontSize + 8).coerceAtMost(96).sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                if (scene.text.isNotBlank()) Text(scene.text, color = sceneColor(scene.textColor, Color.White), fontSize = scene.fontSize.coerceIn(12, 96).sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                if (scene.subtitle.isNotBlank()) Text(scene.subtitle, color = sceneColor(scene.textColor, Color.White).copy(alpha = 0.82f), fontSize = 20.sp, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
internal fun RamiAdSceneAdminPanel(
    sessionToken: String,
    onSaved: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val scenes = remember { mutableStateListOf<RamiAdScene>() }
    var channelId by remember { mutableStateOf("21") }
    var channelName by remember { mutableStateOf("RAMI الإعلانية") }
    var sceneType by remember { mutableStateOf("text") }
    var sceneTitle by remember { mutableStateOf("") }
    var sceneText by remember { mutableStateOf("") }
    var sceneSubtitle by remember { mutableStateOf("") }
    var mediaUrl by remember { mutableStateOf("") }
    var duration by remember { mutableStateOf("15") }
    var fontSize by remember { mutableStateOf("32") }
    var tableText by remember { mutableStateOf("الوقت | البرنامج\n18:00 | الأخبار\n19:00 | معلومات التطبيق") }
    var status by remember { mutableStateOf("أنشئ القناة الإعلانية أو أدخل رقمها، ثم أضف المشاهد وحدد مدة كل مشهد.") }
    var busy by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFF211D12)), shape = RoundedCornerShape(14.dp)) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("إدارة قناة RAMI الإعلانية", color = Color(0xFFE3D1A0), fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Text("قناة مشاهد مستقلة • مدة كل مشهد حسب اختيارك", color = Color.LightGray, fontSize = 11.sp)
            OutlinedTextField(value = channelId, onValueChange = { channelId = it.filter(Char::isDigit).take(6) }, label = { Text("رقم القناة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = channelName, onValueChange = { channelName = it.take(80) }, label = { Text("اسم القناة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(enabled = !busy && sessionToken.length >= 32, onClick = {
                    busy = true
                    scope.launch {
                        runCatching { withContext(Dispatchers.IO) { RamiTvCloudCatalog.createChannel(sessionToken, channelName, "ad_scene") } }
                            .onSuccess { channelId = it; status = "تم إنشاء قناة المشاهد الإعلانية رقم $it." }
                            .onFailure { status = it.message ?: "تعذر إنشاء القناة" }
                        busy = false
                    }
                }, modifier = Modifier.weight(1f)) { Text("إنشاء قناة إعلانية") }
                Button(enabled = !busy && sessionToken.length >= 32 && channelId.isNotBlank(), onClick = {
                    busy = true
                    scope.launch {
                        runCatching { withContext(Dispatchers.IO) { RamiTvCloudCatalog.loadAdminAdScenes(sessionToken, channelId) } }
                            .onSuccess { scenes.clear(); scenes.addAll(it); status = "تم تحميل ${it.size} مشهد." }
                            .onFailure { status = it.message ?: "تعذر تحميل المشاهد" }
                        busy = false
                    }
                }, modifier = Modifier.weight(1f)) { Text("تحميل المشاهد") }
            }
            Text("نوع المشهد", color = Color.White, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("text" to "كتابة", "table" to "جدول", "image" to "صورة", "gif" to "GIF", "video" to "فيديو").forEach { (value, label) ->
                    TextButton(onClick = { sceneType = value }) { Text(if (sceneType == value) "✓ $label" else label, color = if (sceneType == value) Color(0xFFE3D1A0) else Color.LightGray, fontSize = 10.sp) }
                }
            }
            OutlinedTextField(value = sceneTitle, onValueChange = { sceneTitle = it.take(120) }, label = { Text("عنوان المشهد") }, modifier = Modifier.fillMaxWidth())
            if (sceneType == "text") {
                OutlinedTextField(value = sceneText, onValueChange = { sceneText = it.take(4000) }, label = { Text("النص الرئيسي") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                OutlinedTextField(value = sceneSubtitle, onValueChange = { sceneSubtitle = it.take(1000) }, label = { Text("النص الفرعي") }, modifier = Modifier.fillMaxWidth())
            }
            if (sceneType == "image" || sceneType == "gif" || sceneType == "video") {
                OutlinedTextField(value = mediaUrl, onValueChange = { mediaUrl = it.take(2048) }, label = { Text("رابط HTTPS للصورة أو GIF أو الفيديو") }, modifier = Modifier.fillMaxWidth())
            }
            if (sceneType == "table") {
                Text("حرّر كل خلية: كل سطر يمثل صفاً، وافصل الخلايا بعلامة |", color = Color.LightGray, fontSize = 11.sp)
                OutlinedTextField(value = tableText, onValueChange = { tableText = it.take(6000) }, label = { Text("محتوى خلايا الجدول") }, modifier = Modifier.fillMaxWidth(), minLines = 5)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = duration, onValueChange = { duration = it.filter(Char::isDigit).take(5) }, label = { Text("مدة المشهد بالثواني") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = fontSize, onValueChange = { fontSize = it.filter(Char::isDigit).take(2) }, label = { Text("حجم الخط") }, modifier = Modifier.weight(1f), singleLine = true)
            }
            if (sceneType == "video") Text("الفيديوهات قصيرة فقط: الحد الأقصى 300 ثانية (5 دقائق).", color = Color(0xFFE3D1A0), fontSize = 10.sp)
            Button(enabled = !busy && (duration.toIntOrNull() ?: 0) in 1..86400 && (sceneType != "video" || (duration.toIntOrNull() ?: 0) <= 300) && (sceneType !in setOf("image", "gif", "video") || mediaUrl.startsWith("https://")) && (sceneType != "table" || tableText.isNotBlank()) && (sceneType != "text" || sceneText.isNotBlank()), onClick = {
                val rows = if (sceneType == "table") tableText.lines().filter { it.isNotBlank() }.map { it.split("|").map(String::trim) } else emptyList()
                val equalRows = rows.isEmpty() || rows.all { it.size == rows.first().size }
                if (!equalRows) {
                    status = "تأكد أن كل صف يحتوي العدد نفسه من الخلايا."
                } else {
                    scenes.add(RamiAdScene(
                        id = "scene-${scenes.size + 1}", type = sceneType, title = sceneTitle,
                        durationSeconds = duration.toInt(), backgroundColor = "#08090C", textColor = "#FFFFFF",
                        text = sceneText, subtitle = sceneSubtitle, fontSize = (fontSize.toIntOrNull() ?: 32).coerceIn(12, 96),
                        alignment = "center", verticalPosition = "center", mediaUrl = mediaUrl.takeIf { sceneType in setOf("image", "gif", "video") },
                        rows = rows, headerRow = true, cellBackground = "#202020", headerBackground = "#B89445"
                    ))
                    status = "أضيف المشهد إلى القائمة. اضغط حفظ لإرساله إلى القناة."
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("إضافة المشهد إلى التسلسل") }
            scenes.forEachIndexed { index, scene ->
                Row(modifier = Modifier.fillMaxWidth().background(Color(0xFF151515), RoundedCornerShape(8.dp)).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${index + 1}. ${scene.title.ifBlank { scene.type }} • ${scene.durationSeconds} ثانية", color = Color.White, modifier = Modifier.weight(1f), fontSize = 11.sp)
                    TextButton(onClick = {
                        sceneType = scene.type
                        sceneTitle = scene.title
                        sceneText = scene.text
                        sceneSubtitle = scene.subtitle
                        mediaUrl = scene.mediaUrl.orEmpty()
                        duration = scene.durationSeconds.toString()
                        fontSize = scene.fontSize.toString()
                        tableText = scene.rows.joinToString("\n") { row -> row.joinToString(" | ") }
                        scenes.removeAt(index)
                        status = "عدّل بيانات المشهد ثم أضفه إلى التسلسل من جديد."
                    }) { Text("تعديل", color = Color(0xFFE3D1A0)) }
                    TextButton(onClick = { scenes.removeAt(index) }) { Text("حذف", color = Color(0xFFE3D1A0)) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(enabled = !busy && sessionToken.length >= 32 && channelId.matches(Regex("[1-9][0-9]{0,5}")) && scenes.isNotEmpty(), onClick = {
                    busy = true
                    scope.launch {
                        runCatching { withContext(Dispatchers.IO) { RamiTvCloudCatalog.saveAdScenes(sessionToken, channelId, scenes.toList()) } }
                            .onSuccess { status = it; onSaved() }
                            .onFailure { status = it.message ?: "تعذر حفظ المشاهد" }
                        busy = false
                    }
                }, modifier = Modifier.weight(1f)) { Text("حفظ المشاهد") }
                Button(enabled = !busy && sessionToken.length >= 32 && channelId.matches(Regex("[1-9][0-9]{0,5}")) && scenes.isNotEmpty(), onClick = {
                    busy = true
                    scope.launch {
                        runCatching { withContext(Dispatchers.IO) {
                            RamiTvCloudCatalog.saveAdScenes(sessionToken, channelId, scenes.toList())
                            RamiTvCloudCatalog.setChannelEnabled(sessionToken, channelId, true)
                        } }.onSuccess { status = "تم حفظ المشاهد وتفعيل القناة للمشاهدين."; onSaved() }
                            .onFailure { status = it.message ?: "تعذر تفعيل القناة" }
                        busy = false
                    }
                }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB89445))) { Text("حفظ وتفعيل") }
            }
            Text(status, color = Color.LightGray, fontSize = 11.sp)
        }
    }
}
