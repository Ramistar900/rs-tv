package com.sinjartv.rstv

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

private val AdmBg = Color(0xFF0B0F17)
private val AdmCard = Color(0xFF141A26)
private val AdmCardBorder = Color(0xFF243044)
private val AdmCyan = Color(0xFF22C5E6)
private val AdmGreen = Color(0xFF2BC48A)
private val AdmText = Color(0xFFF2F5F9)
private val AdmMuted = Color(0xFF8A94A6)
private val AdmRed = Color(0xFFE5484D)
private const val AdmWorkerLogoBase = "https://ramitv.taimd359.workers.dev/logo/"

/** Draft of every editable setting of one channel. Saved only when the admin presses save. */
private data class RamiAdminDraft(
    val name: String,
    val logoUrl: String,
    val logoSize: Int,
    val logoPosition: String,
    val logoMotion: String,
    val tickerOn: Boolean,
    val tickerText: String,
    val tickerSize: Int,
    val clockOn: Boolean,
    val clockColor: String,
    val liveOn: Boolean,
    val liveMode: String,
    val clockTransparent: Boolean,
    val liveTransparent: Boolean,
    val logo2Url: String,
    val logo2Size: Int,
    val logo2Position: String,
    val logo2Motion: String,
    val scheduleTime: String,
    val scheduleVideo: Int,
    val scheduleDays: Set<Int>
)

private fun RamiTvAdminChannel.toDraft(): RamiAdminDraft {
    val slot = schedule.firstOrNull()
    return RamiAdminDraft(
        name = name,
        logoUrl = logoUrl.orEmpty(),
        logoSize = logoSizeDp,
        logoPosition = logoPosition,
        logoMotion = logoAnimation,
        tickerOn = tickerEnabled,
        tickerText = tickerText,
        tickerSize = tickerTextSizeSp,
        clockOn = clockEnabled,
        clockColor = clockTextColor,
        liveOn = liveTagEnabled,
        liveMode = liveTagMode,
        clockTransparent = clockTransparent,
        liveTransparent = liveTransparent,
        logo2Url = logo2Url.orEmpty(),
        logo2Size = logo2SizeDp,
        logo2Position = logo2Position,
        logo2Motion = logo2Animation,
        scheduleTime = slot?.startTime ?: "10:00",
        scheduleVideo = slot?.videoIndex ?: 0,
        scheduleDays = slot?.weekdays?.toSet() ?: (0..6).toSet()
    )
}

/** Top-level admin: channel list with real search, filters, publish switch and settings entry. */
@Composable
fun RamiAdminRedesign(
    adminSessionToken: String,
    onClose: () -> Unit,
    onCloudCatalogChanged: () -> Unit,
    onOpenAdvanced: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var channels by remember { mutableStateOf<List<RamiTvAdminChannel>>(emptyList()) }
    var openId by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("جارٍ تحميل القنوات من الخادم…") }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }
    var showCreate by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }

    suspend fun fetchChannels(): List<RamiTvAdminChannel> =
        withContext(Dispatchers.IO) { RamiTvCloudCatalog.loadAdminChannels(adminSessionToken).distinctBy { it.channel } }

    fun reload() {
        scope.launch {
            runCatching { fetchChannels() }
                .onSuccess { channels = it; status = "تم تحميل ${it.size} قناة من الخادم." }
                .onFailure { status = it.message ?: "تعذر تحميل القنوات" }
        }
    }

    fun runAction(action: suspend () -> String) {
        scope.launch {
            busy = true
            runCatching { withContext(Dispatchers.IO) { action() } }
                .onSuccess { status = it; channels = runCatching { fetchChannels() }.getOrDefault(channels); onCloudCatalogChanged() }
                .onFailure { status = it.message ?: "حدث خطأ أثناء التنفيذ" }
            busy = false
        }
    }

    LaunchedEffect(adminSessionToken) { reload() }

    val open = channels.firstOrNull { it.channel == openId }
    if (open != null) {
        RamiAdminChannelSettings(
            channel = open,
            adminSessionToken = adminSessionToken,
            onBack = { openId = null },
            onSaved = { updated -> channels = channels.map { if (it.channel == updated.channel) updated else it }; onCloudCatalogChanged() },
            onCatalogChanged = { reload(); onCloudCatalogChanged() },
            onOpenAdvanced = onOpenAdvanced
        )
        return
    }

    val total = channels.size
    val published = channels.count { it.enabled }
    val hidden = total - published
    val filtered = channels.filter { ch ->
        val matchesQuery = query.isBlank() || ch.channel.contains(query.trim()) ||
            ch.name.contains(query.trim(), ignoreCase = true)
        val matchesFilter = when (filter) {
            "on" -> ch.enabled
            "off" -> !ch.enabled
            "video" -> ch.channelType != "ad_scene"
            "ad_scene" -> ch.channelType == "ad_scene"
            else -> true
        }
        matchesQuery && matchesFilter
    }

    Column(Modifier.fillMaxSize().background(AdmBg).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Outlined.ChevronRight, "إغلاق", tint = AdmText) }
            Column(Modifier.weight(1f)) {
                Text("إدارة وإعدادات القنوات", color = AdmText, fontSize = 18.sp, fontWeight = FontWeight.Black)
                Text("التحكم في القنوات (${if (total == 0) 0 else 1} إلى $total)", color = AdmMuted, fontSize = 11.sp)
            }
            IconButton(onClick = { reload() }, enabled = !busy) { Icon(Icons.Outlined.Refresh, "تحديث من الخادم", tint = AdmCyan) }
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it.take(60) },
            placeholder = { Text("بحث عن قناة بالاسم أو الرقم", color = AdmMuted) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = { newName = ""; showCreate = true },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AdmCyan, contentColor = AdmBg)
        ) {
            Icon(Icons.Outlined.Add, null)
            Spacer(Modifier.width(6.dp))
            Text("إضافة قناة جديدة", fontWeight = FontWeight.Bold)
        }
        Text("إجمالي القنوات: $total  •  منشورة: $published  •  مخفية: $hidden", color = AdmMuted, fontSize = 11.sp)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("all" to "الكل ($total)", "on" to "منشورة ($published)", "off" to "مخفية ($hidden)", "video" to "قنوات فيديو", "ad_scene" to "قنوات إعلانية")) { (key, label) ->
                AdmChoice(label = label, selected = filter == key) { filter = key }
            }
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (filtered.isEmpty()) {
                item { Text(if (channels.isEmpty()) status else "لا توجد قنوات تطابق البحث أو الفلتر.", color = AdmMuted, fontSize = 12.sp) }
            }
            items(filtered, key = { it.channel }) { ch ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { openId = ch.channel },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, AdmCardBorder),
                    colors = CardDefaults.cardColors(containerColor = AdmCard)
                ) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(38.dp).background(AdmCyan.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(ch.channel, color = AdmCyan, fontWeight = FontWeight.Black, fontSize = 14.sp)
                        }
                        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                            Text(ch.name.ifBlank { "RAMI TV ${ch.channel}" }, color = AdmText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(
                                if (ch.channelType == "ad_scene") "قناة إعلانية • ${ch.sceneCount} مشهد" else "قناة فيديو • ${ch.videoCount} فيديو",
                                color = AdmMuted, fontSize = 11.sp
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Switch(
                                checked = ch.enabled,
                                enabled = !busy,
                                onCheckedChange = { on ->
                                    runAction { RamiTvCloudCatalog.setChannelEnabled(adminSessionToken, ch.channel, on); if (on) "تم نشر القناة ${ch.channel}." else "تم إخفاء القناة ${ch.channel}." }
                                },
                                colors = SwitchDefaults.colors(checkedTrackColor = AdmGreen)
                            )
                            Text(if (ch.enabled) "منشورة" else "مخفية", color = if (ch.enabled) AdmGreen else AdmMuted, fontSize = 10.sp)
                        }
                        IconButton(onClick = { openId = ch.channel }) { Icon(Icons.Outlined.Settings, "إعدادات", tint = AdmMuted) }
                    }
                }
            }
        }
        Text(status, color = AdmMuted, fontSize = 11.sp)
        OutlinedButton(onClick = onOpenAdvanced, modifier = Modifier.fillMaxWidth()) {
            Text("المشاهد الإعلانية والأدوات المتقدمة", color = AdmCyan)
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("قناة جديدة") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it.take(80) },
                    label = { Text("اسم القناة (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showCreate = false
                    val name = newName.trim().ifBlank { null }
                    runAction { RamiTvCloudCatalog.createChannel(adminSessionToken, name) }
                }) { Text("إنشاء") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("إلغاء") } }
        )
    }
}

/** Settings of one channel: live preview on top, one card per feature, save and revert at the bottom. */
@Composable
private fun RamiAdminChannelSettings(
    channel: RamiTvAdminChannel,
    adminSessionToken: String,
    onBack: () -> Unit,
    onSaved: (RamiTvAdminChannel) -> Unit,
    onCatalogChanged: () -> Unit,
    onOpenAdvanced: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var draft by remember(channel.channel) { mutableStateOf(channel.toDraft()) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var videos by remember(channel.channel) { mutableStateOf<List<RamiTvCloudVideo>>(emptyList()) }
    var newVideoUrl by remember { mutableStateOf("") }
    var newVideoSeconds by remember { mutableStateOf("21600") }

    fun update(change: RamiAdminDraft.() -> RamiAdminDraft) { draft = draft.change() }

    LaunchedEffect(channel.channel) {
        if (channel.channelType == "video") {
            runCatching { withContext(Dispatchers.IO) { RamiTvCloudCatalog.loadAdminVideos(adminSessionToken, channel.channel) } }
                .onSuccess { videos = it }
        }
    }

    fun runAction(action: suspend () -> String) {
        scope.launch {
            busy = true
            runCatching { withContext(Dispatchers.IO) { action() } }
                .onSuccess { status = it; onCatalogChanged() }
                .onFailure { status = it.message ?: "حدث خطأ أثناء التنفيذ" }
            busy = false
        }
    }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                busy = true
                runCatching {
                    withContext(Dispatchers.IO) {
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "ملف الصورة غير صالح" }
                        var sample = 1
                        while (maxOf(bounds.outWidth / sample, bounds.outHeight / sample) > 1024) sample *= 2
                        val source = context.contentResolver.openInputStream(uri)?.use {
                            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
                        } ?: throw IllegalStateException("تعذر قراءة الصورة")
                        val scale = minOf(1f, 512f / maxOf(source.width, source.height).toFloat())
                        val bitmap = if (scale < 1f) android.graphics.Bitmap.createScaledBitmap(
                            source, (source.width * scale).toInt().coerceAtLeast(1), (source.height * scale).toInt().coerceAtLeast(1), true
                        ) else source
                        val bytes = try {
                            ByteArrayOutputStream().use { out ->
                                bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 82, out)
                                out.toByteArray()
                            }
                        } finally {
                            if (bitmap !== source) bitmap.recycle()
                            source.recycle()
                        }
                        require(bytes.size <= 350 * 1024) { "حجم الشعار بعد الضغط أكبر من 350KB" }
                        RamiTvCloudCatalog.uploadChannelLogo(adminSessionToken, channel.channel, "image/jpeg", Base64.encodeToString(bytes, Base64.NO_WRAP))
                    }
                }.onSuccess {
                    invalidateRamiLogos()
                    update { copy(logoUrl = AdmWorkerLogoBase + channel.channel) }
                    status = "تم رفع الشعار. اضغط حفظ التغييرات لتثبيته."
                }.onFailure { status = it.message ?: "تعذر رفع الشعار" }
                busy = false
            }
        }
    }

    val isDirty = draft != channel.toDraft()

    Column(Modifier.fillMaxSize().background(AdmBg)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Outlined.ChevronRight, "رجوع", tint = AdmText) }
            Column(Modifier.weight(1f)) {
                Text("إعدادات تراكيب البث", color = AdmText, fontSize = 17.sp, fontWeight = FontWeight.Black)
                Text("قناة ${channel.channel} • ${draft.name.ifBlank { "بدون اسم" }}", color = AdmMuted, fontSize = 11.sp)
            }
            Switch(
                checked = channel.enabled,
                enabled = !busy,
                onCheckedChange = { on ->
                    runAction {
                        RamiTvCloudCatalog.setChannelEnabled(adminSessionToken, channel.channel, on)
                        if (on) "تم نشر القناة ${channel.channel}." else "تم إخفاء القناة ${channel.channel}."
                    }
                },
                colors = SwitchDefaults.colors(checkedTrackColor = AdmGreen)
            )
        }

        LazyColumn(
            Modifier.weight(1f).padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("معاينة البث المباشر", color = AdmMuted, fontSize = 11.sp)
                    RamiAdminBroadcastStagePreview(
                        channelName = draft.name,
                        logoUrl = draft.logoUrl,
                        logoSizeDp = draft.logoSize,
                        logoPosition = draft.logoPosition,
                        logoAnimation = draft.logoMotion,
                        tickerEnabled = draft.tickerOn,
                        liveTagEnabled = draft.liveOn,
                        liveTagMode = draft.liveMode,
                        tickerText = draft.tickerText,
                        tickerBackground = channel.tickerBackground,
                        tickerShape = channel.tickerShape,
                        tickerTextSizeSp = draft.tickerSize,
                        clockEnabled = draft.clockOn,
                        clockBackground = channel.clockBackground,
                        clockTextColor = draft.clockColor,
                        clockShape = channel.clockShape,
                        clockTextSizeSp = channel.clockTextSizeSp,
                        logo2Url = draft.logo2Url,
                        logo2SizeDp = draft.logo2Size,
                        logo2Position = draft.logo2Position,
                        logo2Animation = draft.logo2Motion,
                        clockTransparent = draft.clockTransparent,
                        liveTransparent = draft.liveTransparent
                    )
                }
            }

            item {
                AdmCard(title = "الشعار", subtitle = "يظهر فوق الفيديو في الزاوية التي تختارها") {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { logoPicker.launch(arrayOf("image/*")) }, enabled = !busy) {
                            Icon(Icons.Outlined.UploadFile, null)
                            Spacer(Modifier.width(6.dp))
                            Text("رفع شعار")
                        }
                        if (draft.logoUrl.isNotBlank()) {
                            TextButton(
                                onClick = {
                                    invalidateRamiLogos()
                                    runAction { RamiTvCloudCatalog.removeChannelLogo(adminSessionToken, channel.channel) }
                                    update { copy(logoUrl = "") }
                                },
                                enabled = !busy
                            ) { Icon(Icons.Outlined.Delete, null, tint = AdmRed); Text("إزالة", color = AdmRed) }
                        }
                    }
                    AdmLabel("الموضع")
                    AdmChoiceRow(
                        options = listOf("top_left" to "أعلى اليسار", "top_right" to "أعلى اليمين", "above_clock" to "فوق الساعة", "above_live" to "فوق مباشر"),
                        selected = draft.logoPosition
                    ) { key -> update { copy(logoPosition = key) } }
                    AdmLabel("الحجم: ${draft.logoSize} dp")
                    Slider(
                        value = draft.logoSize.toFloat(),
                        onValueChange = { v -> update { copy(logoSize = v.toInt()) } },
                        valueRange = 40f..180f
                    )
                    AdmLabel("الحركة")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(RAMI_LOGO_MOTIONS) { key ->
                            AdmChoice(label = RAMI_LOGO_MOTION_LABELS[key] ?: key, selected = draft.logoMotion == key) { update { copy(logoMotion = key) } }
                        }
                    }
                }
            }

            item {
                AdmCard(title = "الشعار الثاني", subtitle = "شعار إضافي برابط HTTPS عام، بموضع وحركة مستقلين") {
                    OutlinedTextField(
                        value = draft.logo2Url,
                        onValueChange = { v -> update { copy(logo2Url = v.trim()) } },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("رابط الشعار الثاني (https)") },
                        enabled = !busy
                    )
                    if (draft.logo2Url.isNotBlank() && !draft.logo2Url.startsWith("https://")) {
                        Text("الرابط يجب أن يبدأ بـ https://", color = AdmRed, fontSize = 12.sp)
                    }
                    AdmLabel("الموضع")
                    AdmChoiceRow(
                        options = listOf("top_left" to "أعلى اليسار", "top_right" to "أعلى اليمين", "above_clock" to "فوق الساعة", "above_live" to "فوق مباشر"),
                        selected = draft.logo2Position
                    ) { key -> update { copy(logo2Position = key) } }
                    AdmLabel("الحجم: ${draft.logo2Size} dp")
                    Slider(
                        value = draft.logo2Size.toFloat(),
                        onValueChange = { v -> update { copy(logo2Size = v.toInt()) } },
                        valueRange = 48f..180f
                    )
                    AdmLabel("الحركة")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(RAMI_LOGO_MOTIONS) { key ->
                            AdmChoice(label = RAMI_LOGO_MOTION_LABELS[key] ?: key, selected = draft.logo2Motion == key) { update { copy(logo2Motion = key) } }
                        }
                    }
                    if (draft.logo2Url.isNotBlank()) {
                        TextButton(onClick = { update { copy(logo2Url = "") } }, enabled = !busy) {
                            Icon(Icons.Outlined.Delete, null, tint = AdmRed)
                            Text("إزالة الشعار الثاني", color = AdmRed)
                        }
                    }
                }
            }

            item {
                AdmCard(
                    title = "الشريط الإخباري",
                    subtitle = "إيقاف الشريط يخفيه مع مربعه كاملاً",
                    trailing = {
                        Switch(checked = draft.tickerOn, onCheckedChange = { v -> update { copy(tickerOn = v) } }, colors = SwitchDefaults.colors(checkedTrackColor = AdmGreen))
                    }
                ) {
                    OutlinedTextField(
                        value = draft.tickerText,
                        onValueChange = { v -> update { copy(tickerText = v.take(1000)) } },
                        label = { Text("نص الشريط") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    AdmLabel("حجم الخط: ${draft.tickerSize}")
                    Slider(
                        value = draft.tickerSize.toFloat(),
                        onValueChange = { v -> update { copy(tickerSize = v.toInt().coerceIn(10, 28)) } },
                        valueRange = 10f..28f
                    )
                }
            }

            item {
                AdmCard(
                    title = "الساعة",
                    subtitle = "تتبدل كل 10 ثوانٍ بين توقيت دمشق وغرينتش",
                    trailing = {
                        Switch(checked = draft.clockOn, onCheckedChange = { v -> update { copy(clockOn = v) } }, colors = SwitchDefaults.colors(checkedTrackColor = AdmGreen))
                    }
                ) {
                    AdmLabel("لون الأرقام")
                    AdmChoiceRow(options = listOf("white" to "أبيض", "gold" to "ذهبي"), selected = draft.clockColor) { key -> update { copy(clockColor = key) } }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("خلفية شفافة (بدون مربع الساعة)", modifier = Modifier.weight(1f))
                        Switch(checked = draft.clockTransparent, onCheckedChange = { v -> update { copy(clockTransparent = v) } }, colors = SwitchDefaults.colors(checkedTrackColor = AdmGreen))
                    }
                }
            }

            item {
                AdmCard(
                    title = "شارة مباشر",
                    subtitle = "النص ينبض والمربع ثابت",
                    trailing = {
                        Switch(checked = draft.liveOn, onCheckedChange = { v -> update { copy(liveOn = v) } }, colors = SwitchDefaults.colors(checkedTrackColor = AdmGreen))
                    }
                ) {
                    AdmLabel("النص")
                    AdmChoiceRow(options = listOf("live" to "مباشر", "rerun" to "إعادة"), selected = draft.liveMode) { key -> update { copy(liveMode = key) } }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("خلفية شفافة (بدون مربع المباشر)", modifier = Modifier.weight(1f))
                        Switch(checked = draft.liveTransparent, onCheckedChange = { v -> update { copy(liveTransparent = v) } }, colors = SwitchDefaults.colors(checkedTrackColor = AdmGreen))
                    }
                }
            }

            item {
                AdmCard(title = "جدول البرامج", subtitle = "بتوقيت دمشق") {
                    OutlinedTextField(
                        value = draft.scheduleTime,
                        onValueChange = { v -> update { copy(scheduleTime = v.filter { it.isDigit() || it == ':' }.take(5)) } },
                        label = { Text("وقت البداية HH:mm") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    AdmLabel("أيام البث")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0 to "ن", 1 to "ث", 2 to "ر", 3 to "خ", 4 to "ج", 5 to "س", 6 to "ح").forEach { (day, label) ->
                            AdmChoice(label = label, selected = day in draft.scheduleDays) {
                                update { copy(scheduleDays = if (day in scheduleDays) scheduleDays - day else scheduleDays + day) }
                            }
                        }
                    }
                }
            }

            if (channel.channelType == "video") {
                item {
                    AdmCard(title = "الفيديوهات", subtitle = "${videos.size} فيديو في القناة") {
                        videos.forEachIndexed { index, video ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${index + 1}. ${video.url.take(40)}…", color = AdmText, fontSize = 11.sp, modifier = Modifier.weight(1f))
                                IconButton(onClick = {
                                    runAction { RamiTvCloudCatalog.removeAdminVideo(adminSessionToken, channel.channel, index) }
                                    videos = videos.filterIndexed { i, _ -> i != index }
                                }, enabled = !busy) { Icon(Icons.Outlined.Delete, "حذف", tint = AdmRed) }
                            }
                        }
                        OutlinedTextField(newVideoUrl, { newVideoUrl = it.take(2048) }, label = { Text("رابط HTTPS للفيديو") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(
                            newVideoSeconds,
                            { newVideoSeconds = it.filter { c -> c.isDigit() || c == '.' }.take(10) },
                            label = { Text("المدة بالثواني") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(
                            onClick = {
                                val seconds = newVideoSeconds.toDoubleOrNull() ?: 21600.0
                                val url = newVideoUrl.trim()
                                runAction { RamiTvCloudCatalog.appendVideo(adminSessionToken, channel.channel, url, seconds) }
                                newVideoUrl = ""
                                scope.launch {
                                    runCatching { withContext(Dispatchers.IO) { RamiTvCloudCatalog.loadAdminVideos(adminSessionToken, channel.channel) } }
                                        .onSuccess { videos = it }
                                }
                            },
                            enabled = !busy && newVideoUrl.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) { Icon(Icons.Outlined.Add, null); Spacer(Modifier.width(6.dp)); Text("إضافة الفيديو") }
                    }
                }
            } else {
                item {
                    AdmCard(title = "المشاهد الإعلانية", subtitle = "${channel.sceneCount} مشهد") {
                        OutlinedButton(onClick = onOpenAdvanced, modifier = Modifier.fillMaxWidth()) { Text("إدارة المشاهد في الأدوات المتقدمة") }
                    }
                }
            }

            if (status.isNotBlank()) {
                item { Text(status, color = AdmMuted, fontSize = 11.sp) }
            }
        }

        Row(
            Modifier.fillMaxWidth().background(AdmCard).padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(onClick = { draft = channel.toDraft(); status = "تم التراجع إلى آخر إعدادات محفوظة." }, enabled = !busy && isDirty) {
                Text("تراجع")
            }
            Button(
                onClick = {
                    val d = draft
                    scope.launch {
                        busy = true
                        val scheduleChanged = d.scheduleTime != channel.toDraft().scheduleTime ||
                            d.scheduleVideo != channel.toDraft().scheduleVideo || d.scheduleDays != channel.toDraft().scheduleDays
                        val slots = if (scheduleChanged) {
                            listOf(RamiTvProgrammeSlot(videoIndex = d.scheduleVideo, startTime = d.scheduleTime, weekdays = d.scheduleDays.sorted()))
                        } else channel.schedule
                        val result = runCatching {
                            withContext(Dispatchers.IO) {
                                if (d.name.isNotBlank() && d.name != channel.name) RamiTvCloudCatalog.saveChannelName(adminSessionToken, channel.channel, d.name)
                                RamiTvCloudCatalog.saveLogoSettings(
                                    adminSessionToken, channel.channel, d.logoUrl.takeIf { it.isNotBlank() }, d.logoSize, d.logoPosition, d.logoMotion
                                )
                                RamiTvCloudCatalog.saveClockSettings(
                                    adminSessionToken, channel.channel, d.clockOn, channel.clockBackground, d.clockColor, channel.clockShape, channel.clockTextSizeSp
                                )
                                RamiTvCloudCatalog.saveOverlaySettings(
                                    adminSessionToken, channel.channel, d.logo2Url.takeIf { it.isNotBlank() }, d.logo2Size, d.logo2Position,
                                    d.logo2Motion, d.clockTransparent, d.liveTransparent
                                )
                                RamiTvCloudCatalog.saveBroadcastSettings(
                                    adminSessionToken, channel.channel, slots, d.logoMotion, channel.tickerBackground, channel.tickerShape,
                                    d.tickerText, d.tickerSize, d.tickerOn, d.liveOn, d.liveMode
                                )
                                // Read the catalogue back and confirm the server now holds what was saved.
                                RamiTvCloudCatalog.loadAdminChannels(adminSessionToken).firstOrNull { it.channel == channel.channel }
                            }
                        }
                        result.onSuccess { saved ->
                            if (saved != null) {
                                val matches = saved.logoPosition == d.logoPosition && saved.logoAnimation == d.logoMotion &&
                                    saved.tickerEnabled == d.tickerOn && saved.tickerText == d.tickerText &&
                                    saved.clockEnabled == d.clockOn && saved.liveTagEnabled == d.liveOn && saved.liveTagMode == d.liveMode
                                status = if (matches) "تم الحفظ، وتأكدنا أن الخادم يحمل التغييرات."
                                else "تم الحفظ، لكن الخادم ما زال يعرض قيماً قديمة. أعد الحفظ بعد ثوانٍ."
                                onSaved(saved)
                            }
                            onCatalogChanged()
                        }.onFailure { status = it.message ?: "تعذر حفظ الإعدادات" }
                        busy = false
                    }
                },
                enabled = !busy && isDirty,
                modifier = Modifier.weight(1f).height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AdmCyan, contentColor = AdmBg)
            ) {
                Icon(Icons.Outlined.Save, null)
                Spacer(Modifier.width(6.dp))
                Text(if (isDirty) "حفظ التغييرات" else "لا توجد تغييرات", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AdmCard(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, AdmCardBorder),
        colors = CardDefaults.cardColors(containerColor = AdmCard)
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, color = AdmText, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    if (subtitle != null) Text(subtitle, color = AdmMuted, fontSize = 11.sp)
                }
                trailing?.invoke()
            }
            content()
        }
    }
}

@Composable
private fun AdmLabel(text: String) {
    Text(text, color = AdmMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
}

@Composable
private fun AdmChoice(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .background(if (selected) AdmCyan.copy(alpha = 0.18f) else Color.Transparent, RoundedCornerShape(50))
            .border(1.dp, if (selected) AdmCyan else AdmCardBorder, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(label, color = if (selected) AdmCyan else AdmMuted, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
    }
}

@Composable
private fun <T> AdmChoiceRow(
    options: List<Pair<T, String>>,
    selected: T,
    onPick: (T) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (key, label) ->
            AdmChoice(label = label, selected = key == selected) { onPick(key) }
        }
    }
}
