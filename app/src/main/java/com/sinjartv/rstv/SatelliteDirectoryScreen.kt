package com.sinjartv.rstv

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.SatelliteAlt
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject
import java.util.Locale

private val SatelliteScreenBackground = Color(0xFF080B12)
private val SatelliteCardBackground = Color(0xFF151C29)
private val SatelliteCardRaised = Color(0xFF202B3A)
private val SatelliteGold = Color(0xFFD6B45A)
private val SatelliteText = Color(0xFFF7F3E8)
private val SatelliteMuted = Color(0xFFAAAEB8)
private val SatelliteGreen = Color(0xFF65C994)

private data class SatelliteGroupData(
    val id: String,
    val name: String,
    val position: String,
    val channelCount: Int,
    val transmissionCount: Int,
    val physicalSatellites: List<SatellitePhysicalData>,
    val channels: List<SatelliteChannelData>
)

private data class SatellitePhysicalData(
    val name: String,
    val status: String,
    val channelCount: Int,
    val transmissionCount: Int,
    val note: String?
)

private data class SatelliteChannelData(
    val id: String,
    val name: String,
    val country: String,
    val category: String,
    val satellite: String,
    val orbitalPosition: String,
    val frequencyMhz: Double,
    val polarisation: String,
    val symbolRate: Int?,
    val fec: String,
    val standard: String,
    val modulation: String,
    val languageCodes: List<String>,
    val serviceId: Int?,
    val videoPid: Int?,
    val streams: List<SatelliteInternetStream>
)

private data class SatelliteInternetStream(
    val channelName: String,
    val url: String,
    val tier: String,
    val packagePath: String
)

private object SatelliteDirectoryAsset {
    fun read(context: Context): Pair<String?, List<SatelliteGroupData>> {
        val json = context.assets.open("satellite-fta-directory.json")
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        val root = JSONObject(json)
        val generatedAt = root.optString("generated_at_utc").takeIf { it.isNotBlank() }
        val groups = root.optJSONArray("satellites") ?: return generatedAt to emptyList()
        val parsed = buildList {
            for (index in 0 until groups.length()) {
                val group = groups.optJSONObject(index) ?: continue
                val physical = group.optJSONArray("satellites")
                val physicalList = buildList {
                    if (physical != null) for (pageIndex in 0 until physical.length()) {
                        val page = physical.optJSONObject(pageIndex) ?: continue
                        add(
                            SatellitePhysicalData(
                                name = page.optString("name", "قمر صناعي"),
                                status = page.optString("status", "has_free_tv_services"),
                                channelCount = page.optInt("channel_count"),
                                transmissionCount = page.optInt("transmission_count"),
                                note = page.optString("note").takeIf { it.isNotBlank() && it != "null" }
                            )
                        )
                    }
                }
                val channelArray = group.optJSONArray("channels")
                val channelList = buildList {
                    if (channelArray != null) for (channelIndex in 0 until channelArray.length()) {
                        val item = channelArray.optJSONObject(channelIndex) ?: continue
                        val languages = item.optJSONArray("language_codes")
                        val languageList = buildList {
                            if (languages != null) for (languageIndex in 0 until languages.length()) {
                                languages.optString(languageIndex).takeIf { it.isNotBlank() }?.let(::add)
                            }
                        }
                        val streamsArray = item.optJSONArray("internet_streams")
                        val streamList = buildList {
                            if (streamsArray != null) for (streamIndex in 0 until streamsArray.length()) {
                                val stream = streamsArray.optJSONObject(streamIndex) ?: continue
                                val url = stream.optString("url")
                                if (url.startsWith("https://")) {
                                    add(
                                        SatelliteInternetStream(
                                            channelName = stream.optString("channel_name", item.optString("name")),
                                            url = url,
                                            tier = stream.optString("tier", "community"),
                                            packagePath = stream.optString("package")
                                        )
                                    )
                                }
                            }
                        }
                        add(
                            SatelliteChannelData(
                                id = item.optString("id", "channel-$channelIndex"),
                                name = item.optString("name", "قناة غير معروفة"),
                                country = item.optString("country").takeIf { it.isNotBlank() && it != "null" } ?: "غير محدد",
                                category = item.optString("category").takeIf { it.isNotBlank() && it != "null" } ?: "غير مصنف",
                                satellite = item.optString("satellite"),
                                orbitalPosition = item.optString("orbital_position"),
                                frequencyMhz = item.optDouble("frequency_mhz"),
                                polarisation = item.optString("polarisation", "—"),
                                symbolRate = item.optInt("symbol_rate").takeIf { it > 0 },
                                fec = item.optString("fec", "—"),
                                standard = item.optString("standard", "—"),
                                modulation = item.optString("modulation", "—"),
                                languageCodes = languageList,
                                serviceId = item.optInt("service_id").takeIf { it > 0 },
                                videoPid = item.optInt("video_pid").takeIf { it > 0 },
                                streams = streamList
                            )
                        )
                    }
                }
                add(
                    SatelliteGroupData(
                        id = group.optString("id"),
                        name = group.optString("name"),
                        position = group.optString("position"),
                        channelCount = group.optInt("channel_count", channelList.size),
                        transmissionCount = group.optInt("transmission_count"),
                        physicalSatellites = physicalList,
                        channels = channelList
                    )
                )
            }
        }
        return generatedAt to parsed
    }
}

private fun satelliteLanguageLabel(code: String): String = when (code.lowercase(Locale.ROOT)) {
    "ara" -> "العربية"
    "eng" -> "الإنجليزية"
    "fra" -> "الفرنسية"
    "ger", "deu" -> "الألمانية"
    "tur" -> "التركية"
    "kur" -> "الكردية"
    "fas", "per" -> "الفارسية"
    "rus" -> "الروسية"
    "spa" -> "الإسبانية"
    "ita" -> "الإيطالية"
    "por" -> "البرتغالية"
    "pol" -> "البولندية"
    "ukr" -> "الأوكرانية"
    "heb" -> "العبرية"
    "gre" -> "اليونانية"
    "hin" -> "الهندية"
    "urd" -> "الأردية"
    "zho", "chi" -> "الصينية"
    "jpn" -> "اليابانية"
    "kor" -> "الكورية"
    else -> code.uppercase(Locale.ROOT)
}

@Composable
internal fun SatelliteDirectoryScreen(
    onBack: () -> Unit,
    onPlay: (RSTVChannel) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val loaded = remember(context) {
        runCatching { SatelliteDirectoryAsset.read(context) }
    }
    val snapshot = loaded.getOrNull()
    val groups = snapshot?.second.orEmpty()
    var selectedGroupId by remember(groups) {
        mutableStateOf(groups.firstOrNull()?.id.orEmpty())
    }
    var search by remember { mutableStateOf("") }
    var selectedCountry by remember { mutableStateOf("الكل") }
    var selectedCategory by remember { mutableStateOf("الكل") }
    var selectedLanguage by remember { mutableStateOf("الكل") }
    var frequencyFilter by remember { mutableStateOf("") }
    val selectedGroup = groups.firstOrNull { it.id == selectedGroupId } ?: groups.firstOrNull()

    val countries = remember(selectedGroup) {
        listOf("الكل") + selectedGroup?.channels.orEmpty().map { it.country }.distinct().sorted()
    }
    val categories = remember(selectedGroup) {
        listOf("الكل") + selectedGroup?.channels.orEmpty().map { it.category }.distinct().sorted()
    }
    val languages = remember(selectedGroup) {
        listOf("الكل") + selectedGroup?.channels.orEmpty()
            .flatMap { it.languageCodes }.distinct().sorted()
    }
    val filteredChannels = remember(
        selectedGroup, search, selectedCountry, selectedCategory, selectedLanguage, frequencyFilter
    ) {
        selectedGroup?.channels.orEmpty().filter { channel ->
            val searchText = search.trim()
            val frequencyText = frequencyFilter.trim().replace(',', '.')
            val searchMatches = searchText.isBlank() ||
                channel.name.contains(searchText, ignoreCase = true) ||
                channel.country.contains(searchText, ignoreCase = true) ||
                channel.category.contains(searchText, ignoreCase = true) ||
                String.format(Locale.US, "%.2f", channel.frequencyMhz).contains(searchText, ignoreCase = true) ||
                channel.languageCodes.any { satelliteLanguageLabel(it).contains(searchText, ignoreCase = true) }
            val frequencyMatches = frequencyText.isBlank() ||
                String.format(Locale.US, "%.2f", channel.frequencyMhz).contains(frequencyText, ignoreCase = true)
            searchMatches && frequencyMatches &&
                (selectedCountry == "الكل" || channel.country == selectedCountry) &&
                (selectedCategory == "الكل" || channel.category == selectedCategory) &&
                (selectedLanguage == "الكل" || selectedLanguage in channel.languageCodes)
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = SatelliteScreenBackground,
        contentColor = SatelliteText
    ) {
        if (snapshot == null) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("تعذّر تحميل دليل الأقمار", color = SatelliteText, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(
                    "ملف دليل الترددات غير موجود داخل هذا الإصدار. أعد تحديث الدليل أو ثبّت إصدارًا يحتوي على بياناته.",
                    color = SatelliteMuted,
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(16.dp))
                OutlinedButton(onClick = onBack) { Text("رجوع") }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(onClick = onBack) {
                            Icon(Icons.Outlined.ArrowBack, contentDescription = null)
                            Spacer(Modifier.width(5.dp))
                            Text("رجوع")
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("دليل الأقمار الصناعية", color = SatelliteGold, fontSize = 21.sp, fontWeight = FontWeight.Black)
                            Text("قنوات تلفزيونية مجانية • بيانات استقبال فعلية", color = SatelliteMuted, fontSize = 11.sp)
                        }
                        Icon(Icons.Outlined.SatelliteAlt, contentDescription = null, tint = SatelliteGold, modifier = Modifier.size(30.dp))
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        groups.forEach { group ->
                            val selected = group.id == selectedGroup?.id
                            if (selected) {
                                Button(
                                    onClick = {
                                        selectedGroupId = group.id
                                        selectedCountry = "الكل"
                                        selectedCategory = "الكل"
                                        selectedLanguage = "الكل"
                                        frequencyFilter = ""
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = SatelliteGold, contentColor = Color(0xFF17130A))
                                ) {
                                    Text("${group.name} ${group.position}", fontWeight = FontWeight.Bold)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        selectedGroupId = group.id
                                        selectedCountry = "الكل"
                                        selectedCategory = "الكل"
                                        selectedLanguage = "الكل"
                                        frequencyFilter = ""
                                    }
                                ) { Text("${group.name} ${group.position}", color = SatelliteText) }
                            }
                        }
                    }
                }
                selectedGroup?.let { group ->
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = SatelliteCardBackground),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(group.name + " • " + group.position, color = SatelliteGold, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                Text(
                                    "${group.channelCount} قناة فريدة • ${group.transmissionCount} عملية بث/تردد",
                                    color = SatelliteText,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "التحديث: ${snapshot.first ?: "غير محدد"} UTC • المصدر: KingOfSat",
                                    color = SatelliteMuted,
                                    fontSize = 10.sp
                                )
                                group.physicalSatellites.forEach { physical ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            physical.name,
                                            modifier = Modifier.weight(1f),
                                            color = SatelliteText,
                                            fontSize = 11.sp
                                        )
                                        Text(
                                            if (physical.channelCount == 0) "لا توجد قنوات TV مجانية" else "${physical.channelCount} قناة",
                                            color = if (physical.channelCount == 0) SatelliteMuted else SatelliteGreen,
                                            fontSize = 10.sp
                                        )
                                    }
                                    if (!physical.note.isNullOrBlank()) {
                                        Text(physical.note, color = SatelliteMuted, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Tune, contentDescription = null, tint = SatelliteGold)
                            Spacer(Modifier.width(6.dp))
                            Text("البحث والتصفية", color = SatelliteGold, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text("اسم القناة أو البلد أو الفئة أو التردد") },
                            colors = satelliteFieldColors()
                        )
                        Spacer(Modifier.height(7.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SatelliteFilterDropdown(
                                label = "الدولة",
                                value = selectedCountry,
                                options = countries,
                                modifier = Modifier.weight(1f),
                                onSelect = { selectedCountry = it }
                            )
                            SatelliteFilterDropdown(
                                label = "الفئة",
                                value = selectedCategory,
                                options = categories,
                                modifier = Modifier.weight(1f),
                                onSelect = { selectedCategory = it }
                            )
                        }
                        Spacer(Modifier.height(7.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            SatelliteFilterDropdown(
                                label = "اللغة",
                                value = selectedLanguage,
                                options = languages,
                                modifier = Modifier.weight(1f),
                                displayValue = { if (it == "الكل") it else satelliteLanguageLabel(it) },
                                onSelect = { selectedLanguage = it }
                            )
                            OutlinedTextField(
                                value = frequencyFilter,
                                onValueChange = { frequencyFilter = it.filter { char -> char.isDigit() || char == '.' || char == ',' } },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                label = { Text("تردد MHz") },
                                colors = satelliteFieldColors()
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "النتائج: ${filteredChannels.size} من ${group.channels.size} قناة",
                            color = SatelliteMuted,
                            fontSize = 11.sp
                        )
                    }
                    if (filteredChannels.isEmpty()) {
                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = SatelliteCardBackground)) {
                                Text(
                                    if (group.channels.isEmpty()) "لا توجد قنوات تلفزيونية مجانية مسجلة حاليًا لهذا الموقع." else "لا توجد نتائج مطابقة للبحث والتصفية.",
                                    modifier = Modifier.padding(18.dp),
                                    color = SatelliteMuted
                                )
                            }
                        }
                    } else {
                        items(filteredChannels, key = { "${group.id}-${it.id}-${it.frequencyMhz}-${it.polarisation}" }) { channel ->
                            SatelliteChannelCard(channel = channel, onPlay = onPlay)
                        }
                    }
                    item {
                        Text(
                            "ملاحظة: FTA تعني مجانية عبر الاستقبال الفضائي. لا تعني توفر بث عبر الإنترنت أو حق إعادة التوزيع. زر التشغيل يظهر فقط عند وجود رابط IPTV مباشر مطابق بالاسم من حزمة هذا القمر.",
                            color = SatelliteMuted,
                            fontSize = 10.sp,
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SatelliteFilterDropdown(
    label: String,
    value: String,
    options: List<String>,
    modifier: Modifier = Modifier,
    displayValue: (String) -> String = { it },
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 9.dp)
        ) {
            Column(horizontalAlignment = Alignment.Start) {
                Text(label, color = SatelliteMuted, fontSize = 9.sp)
                Text(displayValue(value), color = SatelliteText, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(displayValue(option)) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun satelliteFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = SatelliteText,
    unfocusedTextColor = SatelliteText,
    focusedBorderColor = SatelliteGold,
    unfocusedBorderColor = SatelliteMuted.copy(alpha = 0.55f),
    focusedLabelColor = SatelliteGold,
    unfocusedLabelColor = SatelliteMuted,
    cursorColor = SatelliteGold
)

@Composable
private fun SatelliteChannelCard(
    channel: SatelliteChannelData,
    onPlay: (RSTVChannel) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SatelliteCardBackground),
        shape = RoundedCornerShape(15.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text(
                channel.name,
                color = SatelliteText,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                listOf(channel.country, channel.category, channel.satellite).filter { it.isNotBlank() }.joinToString(" • "),
                color = SatelliteMuted,
                fontSize = 10.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                SatelliteValueChip("${String.format(Locale.US, "%.2f", channel.frequencyMhz)} MHz")
                SatelliteValueChip(channel.polarisation)
                SatelliteValueChip(channel.symbolRate?.let { "$it kS/s" } ?: "SR —")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                SatelliteValueChip("FEC ${channel.fec}")
                SatelliteValueChip(channel.standard)
                SatelliteValueChip(channel.modulation)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (channel.languageCodes.isEmpty()) "اللغة غير محددة" else channel.languageCodes.joinToString(" • ") { satelliteLanguageLabel(it) },
                    modifier = Modifier.weight(1f),
                    color = SatelliteMuted,
                    fontSize = 10.sp
                )
                Text("FTA • TV", color = SatelliteGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Text(
                "SID ${channel.serviceId ?: "—"} • VPID ${channel.videoPid ?: "—"}",
                color = SatelliteMuted,
                fontSize = 9.sp
            )
            if (channel.streams.isEmpty()) {
                Text(
                    "لا يتوفر رابط IPTV مباشر موثّق — استخدم بيانات الاستقبال الفضائي أعلاه.",
                    color = SatelliteMuted,
                    fontSize = 10.sp
                )
            } else {
                channel.streams.forEach { stream ->
                    val tierLabel = if (stream.tier == "official") "مصدر رسمي" else "مصدر مجتمعي"
                    Button(
                        onClick = {
                            onPlay(
                                RSTVChannel(
                                    name = channel.name,
                                    tvgId = null,
                                    group = "القنوات الفضائية",
                                    logoUrl = null,
                                    country = channel.country,
                                    contentRating = null,
                                    streamUrl = stream.url,
                                    sourceIds = setOf("satellite-fta-${channel.orbitalPosition}-${stream.tier}"),
                                    sourceNames = setOf("دليل الأقمار الصناعية"),
                                    sourceProviders = setOf(tierLabel)
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = SatelliteGold, contentColor = Color(0xFF17130A))
                    ) {
                        Text("تشغيل عبر الإنترنت • $tierLabel", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SatelliteValueChip(value: String) {
    Surface(
        color = SatelliteCardRaised,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            value,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            color = SatelliteText,
            fontSize = 10.sp
        )
    }
}
