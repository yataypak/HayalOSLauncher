package com.hayalos.launcher

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import org.json.JSONArray
import org.json.JSONObject

private enum class BeleTab(val label: String) {
    HOME("Ana panel"), CHANNELS("Kanallar"), MOVIES("Filmler"), SERIES("Diziler"),
    FAVORITES("Favoriler"), PLAYLISTS("Listelerim"), GUIDE("TV rehberi"), RADIO("Radyo"), SOURCES("Kaynaklar"), SETTINGS("IPTV ayarları")
}

@Composable
internal fun LiveTvExperience(
    rawEntries: List<IptvEntry>, sources: List<IptvSource>, programs: List<IptvProgram>, nowMillis: Long, activeSourceId: String, settingsOnly: Boolean = false,
    favorites: Set<String>, loading: Boolean, error: String, sourceTestId: String, sourceTestMessage: String, onBack: () -> Unit,
    onAddSource: () -> Unit, onCreateSource: (IptvSource) -> Unit, onUpdateSource: (IptvSource) -> Unit, onRefresh: () -> Unit, onSelectSource: (String) -> Unit,
    onEditSource: (IptvSource) -> Unit, onTestSource: (IptvSource) -> Unit,
    onRefreshSource: (String) -> Unit, sourceHealth: Map<String, String>, onToggleSourceEnabled: (IptvSource) -> Unit,
    onRemoveSource: (String) -> Unit, onLoadEpisodes: (IptvEntry) -> Unit, onPlay: (IptvEntry) -> Unit,
    onFavorite: (String, String) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("hayalos_beletv", android.content.Context.MODE_PRIVATE) }
    var channelOverrides by remember { mutableStateOf(readChannelOverrides(prefs.getString("channel_overrides", "{}").orEmpty())) }
    var editingChannel by remember { mutableStateOf<IptvEntry?>(null) }
    var editName by rememberSaveable { mutableStateOf("") }
    var editLogo by rememberSaveable { mutableStateOf("") }
    var editStream by rememberSaveable { mutableStateOf("") }
    var editNumber by rememberSaveable { mutableStateOf("") }
    var editCountry by rememberSaveable { mutableStateOf("") }
    var editCategory by rememberSaveable { mutableStateOf("") }
    var editCategoryExpanded by remember { mutableStateOf(false) }
    val entries = remember(rawEntries, channelOverrides) {
        rawEntries.map { item ->
            val changes = channelOverrides[item.sourceId + "|" + item.id].orEmpty()
            item.copy(
                name = changes["name"] ?: item.name,
                logo = changes["logo"] ?: item.logo,
                streamUrl = changes["streamUrl"] ?: item.streamUrl,
                channelNumber = changes["channelNumber"] ?: item.channelNumber,
                country = changes["country"] ?: item.country
            )
        }
    }
    var tab by rememberSaveable { mutableStateOf(if (settingsOnly) BeleTab.SETTINGS else if (prefs.getBoolean("start_favorites", false)) BeleTab.FAVORITES else BeleTab.HOME) }
    var search by rememberSaveable { mutableStateOf("") }
    var guideSearch by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("Tümü") }
    var sourceFilter by rememberSaveable { mutableStateOf("Tümü") }
    var countryFilter by rememberSaveable { mutableStateOf("Tümü") }
    var sortMode by rememberSaveable { mutableStateOf("Varsayılan") }
    var selectedSeries by remember { mutableStateOf<IptvEntry?>(null) }
    var categoriesVisible by rememberSaveable { mutableStateOf(true) }
    var radioFavorites by remember { mutableStateOf(prefs.getStringSet("radio_favorites", emptySet()).orEmpty()) }
    var radioBlackout by remember { mutableStateOf(prefs.getBoolean("radio_blackout", true)) }
    var startFavorites by remember { mutableStateOf(prefs.getBoolean("start_favorites", false)) }
    var sleepTimer by remember { mutableIntStateOf(prefs.getInt("sleep_timer", 0)) }
    var playlists by remember { mutableStateOf(readBelePlaylists(prefs.getString("custom_playlists", "{}").orEmpty())) }
    var activePlaylist by rememberSaveable { mutableStateOf("") }
    var playlistName by rememberSaveable { mutableStateOf("") }
    var playlistBuilder by rememberSaveable { mutableStateOf(false) }
    var selectedForPlaylist by remember { mutableStateOf(setOf<String>()) }
    var bulkSelectMode by rememberSaveable { mutableStateOf(false) }
    var selectedChannelKeys by remember { mutableStateOf(setOf<String>()) }
    var customCategories by remember { mutableStateOf(prefs.getStringSet("custom_categories", emptySet()).orEmpty().toList()) }
    var categoryAssignments by remember { mutableStateOf(readCategoryMap(prefs.getString("category_assignments", "{}").orEmpty())) }
    var categoryLabels by remember { mutableStateOf(readCategoryMap(prefs.getString("category_labels", "{}").orEmpty())) }
    var categoryOrder by remember { mutableStateOf(prefs.getString("category_order", "").orEmpty().split("\\n").filter { it.isNotBlank() }) }
    var categoryDialogTarget by remember { mutableStateOf<String?>(null) }
    var categoryNameDraft by rememberSaveable { mutableStateOf("") }
    var categoryCreateMode by remember { mutableStateOf(false) }
    var categoryMoveExpanded by remember { mutableStateOf(false) }
    var hiddenChannelKeys by remember { mutableStateOf(prefs.getStringSet("hidden_channel_keys", emptySet()).orEmpty()) }
    var showHiddenChannels by rememberSaveable { mutableStateOf(false) }
    var channelOrder by remember { mutableStateOf(readStringList(prefs.getString("channel_order", "[]").orEmpty())) }
    var recentKeys by remember { mutableStateOf(prefs.getStringSet("recent_live_items", emptySet()).orEmpty().toList()) }
    var recentRadioKeys by remember { mutableStateOf(prefs.getStringSet("recent_radio_items", emptySet()).orEmpty().toList()) }
    val accent = LocalTheme.current.hues.a
    val panel = Color(0xFF121C29)
    val muted = Color(0xFF91A0B2)
    val radios = remember(entries) { entries.filter { it.kind == "live" && (it.name + " " + it.group).contains(Regex("(?i)radio|radyo|fm|am")) } }
    val tv = remember(entries, radios) { entries.filter { it.kind == "live" && it !in radios } }
    val catalog = when (tab) {
        BeleTab.MOVIES -> entries.filter { it.kind == "movie" }
        BeleTab.SERIES -> if (selectedSeries == null) entries.filter { it.kind == "series" } else entries.filter { it.kind == "episode" && it.seriesId == selectedSeries?.seriesId && it.sourceId == selectedSeries?.sourceId }
        BeleTab.RADIO -> radios
        BeleTab.FAVORITES -> entries.filter { IptvVault.isFavorite(favorites, it.id, it.sourceId) || (it.sourceId + "|" + it.id) in radioFavorites }
        BeleTab.PLAYLISTS -> if (playlistBuilder || activePlaylist.isBlank()) entries else entries.filter { (it.sourceId + "|" + it.id) in playlists[activePlaylist].orEmpty() }
        else -> tv
    }
    val categoryFor: (IptvEntry) -> String = { item ->
        categoryAssignments[item.sourceId + "|" + item.id] ?: item.group.ifBlank { "Diğer" }
    }
    val groups = remember(catalog, categoryAssignments, customCategories, categoryOrder) {
        val all = (catalog.map { categoryFor(it) } + customCategories).distinct()
        listOf("Tümü") + all.sortedWith(compareBy<String> {
            val index = categoryOrder.indexOf(it)
            if (index < 0) Int.MAX_VALUE else index
        }.thenBy { it.lowercase() })
    }
    val countries = remember(catalog) { listOf("Tümü") + catalog.map { it.country.trim() }.filter { it.isNotBlank() }.distinct().sorted() }
    val recentItems = remember(entries, recentKeys) { recentKeys.mapNotNull { key -> entries.firstOrNull { it.sourceId + "|" + it.id == key } }.filter { it.kind == "live" && it !in radios } }
    val recentRadios = remember(entries, recentRadioKeys) { recentRadioKeys.mapNotNull { key -> entries.firstOrNull { it.sourceId + "|" + it.id == key } }.filter { it in radios } }
    val favoriteTv = remember(entries, favorites) { tv.filter { IptvVault.isFavorite(favorites, it.id, it.sourceId) } }
    val playAndRemember: (IptvEntry) -> Unit = { item ->
        val key = item.sourceId + "|" + item.id
        if (item in radios) {
            recentRadioKeys = (listOf(key) + recentRadioKeys.filterNot { it == key }).take(12)
            prefs.edit().putStringSet("recent_radio_items", recentRadioKeys.toSet()).apply()
        } else {
            recentKeys = (listOf(key) + recentKeys.filterNot { it == key }).take(12)
            prefs.edit().putStringSet("recent_live_items", recentKeys.toSet()).apply()
        }
        onPlay(item)
    }
    val visible = remember(catalog, search, category, sourceFilter, countryFilter, sortMode, hiddenChannelKeys, showHiddenChannels, channelOrder) {
        val filtered = catalog.filter { item ->
            val key = item.sourceId + "|" + item.id
            (showHiddenChannels == (key in hiddenChannelKeys)) &&
            (search.isBlank() || item.name.contains(search, true) || item.group.contains(search, true) || item.channelNumber.contains(search, true)) &&
            (category == "Tümü" || categoryFor(item) == category) &&
            (sourceFilter == "Tümü" || item.sourceId == sourceFilter) &&
            (countryFilter == "Tümü" || item.country.equals(countryFilter, true))
        }
        when (sortMode) {
            "A-Z" -> filtered.sortedBy { it.name.lowercase() }
            "Z-A" -> filtered.sortedByDescending { it.name.lowercase() }
            "Kategori" -> filtered.sortedWith(compareBy<IptvEntry> { it.group.lowercase() }.thenBy { it.name.lowercase() })
            "Kanal no" -> filtered.sortedWith(compareBy<IptvEntry> { it.channelNumber.toDoubleOrNull() ?: Double.MAX_VALUE }.thenBy { it.name.lowercase() })
            "Özel" -> filtered.sortedBy { item ->
                val index = channelOrder.indexOf(item.sourceId + "|" + item.id)
                if (index < 0) Int.MAX_VALUE else index
            }
            else -> filtered
        }
    }
    val duplicateNames = remember(catalog) { catalog.groupingBy { it.sourceId + "|" + it.name.trim().lowercase() }.eachCount().filterValues { it > 1 }.keys }
    val duplicateUrls = remember(catalog) { catalog.filter { it.streamUrl.isNotBlank() }.groupingBy { it.sourceId + "|" + normalizedIptvStreamUrl(it.streamUrl) }.eachCount().filterValues { it > 1 }.keys }
    BackHandler { onBack() }

    Box(Modifier.fillMaxSize().background(Color(0xFF080D14))) {
        Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("HAYALOS  /  CANLI TV", color = accent, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                    Text("Televizyon", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black)
                }
                Text(entries.size.toString() + " içerik  •  " + sources.size + " kaynak", color = muted, fontSize = 10.sp)
                IconButton(onClick = onRefresh, enabled = !loading) {
                    if (loading) CircularProgressIndicator(Modifier.size(18.dp), color = accent, strokeWidth = 2.dp)
                    else Icon(Icons.Rounded.Refresh, "Yenile", tint = Color.White)
                }
                IconButton(onClick = onBack) { Icon(Icons.Rounded.Close, "Kapat", tint = Color.White) }
            }
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(panel).padding(5.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                BeleTab.values().forEach { item ->
                    val active = tab == item
                    Box(Modifier.weight(1f).clip(RoundedCornerShape(8.dp))
                        .background(if (active) accent else Color.Transparent)
                        .clickable { tab = item; category = "Tümü"; selectedSeries = null }.padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center) {
                        Text(item.label, color = if (active) Color.Black else Color.White, fontSize = 9.sp,
                            fontWeight = if (active) FontWeight.Black else FontWeight.Medium, maxLines = 1)
                    }
                }
            }
            when (tab) {
                BeleTab.HOME -> {
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1.5f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            val hero = recentItems.firstOrNull() ?: tv.firstOrNull()
                            Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(17.dp))
                                .background(Brush.linearGradient(listOf(Color(0xFF203A50), Color(0xFF101722))))) {
                                if (hero != null && hero.logo.isNotBlank()) AsyncImage(model = hero.logo, contentDescription = hero.name,
                                    modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xEE080D14)))))
                                Column(Modifier.align(Alignment.BottomStart).padding(22.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    Text("CANLI YAYIN", color = accent, fontWeight = FontWeight.Black, fontSize = 10.sp)
                                    Text(hero?.name ?: "Kanallarını keşfet", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black)
                                    Text("Favoriler, TV rehberi ve kaynakların tek ekranda.", color = Color.White.copy(.8f), fontSize = 11.sp)
                                    Button(onClick = { hero?.let(playAndRemember) }, enabled = hero != null,
                                        colors = ButtonDefaults.buttonColors(containerColor = accent)) {
                                        Icon(Icons.Rounded.PlayArrow, null); Text("ŞİMDİ İZLE")
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                HomeTile("KANALLAR", tv.size.toString(), Modifier.weight(1f)) { tab = BeleTab.CHANNELS }
                                HomeTile("RADYO", radios.size.toString(), Modifier.weight(1f)) { tab = BeleTab.RADIO }
                                HomeTile("FAVORİLER", favoriteTv.size.toString(), Modifier.weight(1f)) { tab = BeleTab.FAVORITES }
                                HomeTile("REHBER", programs.size.toString(), Modifier.weight(1f)) { tab = BeleTab.GUIDE }
                            }
                            if (sources.isNotEmpty()) {
                                Text("KAYNAKLARIM", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    items(sources, key = { "home-source|" + it.id }) { src ->
                                        val count = entries.count { it.sourceId == src.id }
                                        Column(Modifier.width(145.dp).clip(RoundedCornerShape(9.dp)).background(panel)
                                            .clickable { sourceFilter = src.id; tab = BeleTab.CHANNELS }.padding(10.dp)) {
                                            Text(src.name, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                            Text(src.type.uppercase() + " • " + count + " içerik", color = muted, fontSize = 8.sp)
                                            val testing = sourceTestId == src.id
                                            val testPassed = sourceTestMessage.contains("bağlantı başarılı", true)
                                            val testRunning = sourceTestMessage.contains("kontrol ediliyor", true)
                                            Text(when {
                                                testing && testRunning -> "BAĞLANTI TEST EDİLİYOR"
                                                sourceTestId == src.id && testPassed -> "BAĞLANTI BAŞARILI"
                                                sourceTestId == src.id && sourceTestMessage.isNotBlank() -> "TEST SONUCU: HATA"
                                                src.id == activeSourceId -> "ETKİN KAYNAK • TEST BEKLİYOR"
                                                else -> "TEST BEKLİYOR"
                                            }, color = when {
                                                testing && testRunning -> accent
                                                sourceTestId == src.id && testPassed -> Color(0xFF7BDFA5)
                                                sourceTestId == src.id && sourceTestMessage.isNotBlank() -> Color(0xFFFF8A80)
                                                else -> muted
                                            }, fontSize = 8.sp, fontWeight = FontWeight.Black, maxLines = 1)
                                            if (sourceTestId == src.id && !testRunning && sourceTestMessage.isNotBlank()) {
                                                Text(sourceTestMessage, color = muted, fontSize = 7.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(15.dp)).background(panel).padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("SON İZLENENLER", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                Spacer(Modifier.weight(1f))
                                Text(recentItems.size.toString(), color = muted, fontSize = 9.sp)
                            }
                            if (recentItems.isEmpty()) {
                                Text("İzlediğin kanallar burada görünecek.", color = muted, fontSize = 9.sp)
                            } else {
                                LazyColumn(Modifier.weight(1f, fill = false)) {
                                    items(recentItems.take(6), key = { "recent|" + it.sourceId + "|" + it.id }) { item ->
                                        EntryRow(item, accent, muted) { playAndRemember(item) }
                                    }
                                }
                            }
                            Divider(color = Color.White.copy(.10f))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("FAVORİ KANALLAR", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                Spacer(Modifier.weight(1f))
                                Text(favoriteTv.size.toString(), color = muted, fontSize = 9.sp)
                            }
                            if (favoriteTv.isEmpty()) Text("Favori kanal eklediğinde burada görünecek.", color = muted, fontSize = 9.sp)
                            else LazyColumn(Modifier.weight(1f, fill = false)) {
                                items(favoriteTv.take(5), key = { "fav|" + it.sourceId + "|" + it.id }) { item ->
                                    EntryRow(item, accent, muted) { playAndRemember(item) }
                                }
                            }
                            Divider(color = Color.White.copy(.10f))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("SON DİNLENEN RADYOLAR", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                Spacer(Modifier.weight(1f))
                                Text(recentRadios.size.toString(), color = muted, fontSize = 9.sp)
                            }
                            if (recentRadios.isEmpty()) Text("Dinlediğin radyolar burada görünecek.", color = muted, fontSize = 9.sp)
                            else LazyColumn(Modifier.weight(1f, fill = false)) {
                                items(recentRadios.take(3), key = { "radio|" + it.sourceId + "|" + it.id }) { item ->
                                    EntryRow(item, accent, muted) { playAndRemember(item) }
                                }
                            }
                        }
                    }
                }
                BeleTab.CHANNELS, BeleTab.MOVIES, BeleTab.SERIES, BeleTab.FAVORITES, BeleTab.PLAYLISTS, BeleTab.RADIO -> {
                    if (tab == BeleTab.PLAYLISTS) {
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(panel).padding(9.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                OutlinedTextField(playlistName, { playlistName = it }, Modifier.weight(1f), singleLine = true,
                                    label = { Text("Yeni liste adı") }, placeholder = { Text("Örn. Spor kanallarım") })
                                Button(onClick = { playlistBuilder = true; activePlaylist = ""; selectedForPlaylist = emptySet() },
                                    colors = ButtonDefaults.buttonColors(containerColor = accent)) { Text("OLUŞTUR") }
                                if (playlistBuilder) TextButton(onClick = {
                                    val name = playlistName.trim()
                                    if (name.isNotBlank() && selectedForPlaylist.isNotEmpty()) {
                                        playlists = playlists + (name to selectedForPlaylist)
                                        prefs.edit().putString("custom_playlists", writeBelePlaylists(playlists)).apply()
                                        activePlaylist = name
                                        playlistBuilder = false
                                        playlistName = ""
                                        selectedForPlaylist = emptySet()
                                    }
                                }) { Text("KAYDET") }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                playlists.keys.sorted().forEach { name ->
                                    TextButton(onClick = { activePlaylist = name; playlistBuilder = false; selectedForPlaylist = emptySet() }) {
                                        Text(if (activePlaylist == name && !playlistBuilder) "✓ $name" else name, color = accent, fontSize = 9.sp)
                                    }
                                }
                                if (activePlaylist.isNotBlank() && !playlistBuilder) TextButton(onClick = {
                                    playlists = playlists - activePlaylist
                                    prefs.edit().putString("custom_playlists", writeBelePlaylists(playlists)).apply()
                                    activePlaylist = ""
                                }) { Text("LİSTEYİ SİL", color = Color(0xFFFF8A80), fontSize = 8.sp) }
                            }
                            Text(if (playlistBuilder) "Listene eklemek istediğin kanalları/içerikleri seç." else if (activePlaylist.isBlank()) "Kendi listen için OLUŞTUR'a dokun." else "$activePlaylist • ${playlists[activePlaylist].orEmpty().size} içerik", color = muted, fontSize = 9.sp)
                        }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(search, { search = it }, Modifier.weight(1f), singleLine = true,
                            placeholder = { Text("Ara…") }, leadingIcon = { Icon(Icons.Rounded.Search, null) })
                        if (sources.size > 1) {
                            var expanded by remember { mutableStateOf(false) }
                            Box {
                                OutlinedButton(onClick = { expanded = true }) { Text(if (sourceFilter == "Tümü") "Kaynak" else sources.firstOrNull { it.id == sourceFilter }?.name ?: "Kaynak") }
                                DropdownMenu(expanded, { expanded = false }) {
                                    DropdownMenuItem(text = { Text("Tümü") }, onClick = { sourceFilter = "Tümü"; expanded = false })
                                    sources.forEach { src -> DropdownMenuItem(text = { Text(src.name) }, onClick = { sourceFilter = src.id; expanded = false }) }
                                }
                            }
                        }
                        var sortExpanded by remember { mutableStateOf(false) }
                        Box {
                            OutlinedButton(onClick = { sortExpanded = true }) {
                                Icon(Icons.Rounded.Sort, null)
                                Text(sortMode)
                            }
                            DropdownMenu(expanded = sortExpanded, onDismissRequest = { sortExpanded = false }) {
                                listOf("Varsayılan", "Kanal no", "A-Z", "Z-A", "Kategori", "Özel").forEach { mode ->
                                    DropdownMenuItem(text = { Text(mode) }, onClick = {
                                        sortMode = mode
                                        if (mode == "Özel") {
                                            val merged = (channelOrder + catalog.map { it.sourceId + "|" + it.id }).distinct()
                                            channelOrder = merged
                                            prefs.edit().putString("channel_order", writeStringList(merged)).apply()
                                        }
                                        sortExpanded = false
                                    })
                                }
                            }
                        }
                        if (countries.size > 1) {
                            var countryExpanded by remember { mutableStateOf(false) }
                            Box {
                                OutlinedButton(onClick = { countryExpanded = true }) { Text(if (countryFilter == "Tümü") "Ülke" else countryFilter) }
                                DropdownMenu(countryExpanded, { countryExpanded = false }) {
                                    countries.forEach { country ->
                                        DropdownMenuItem(text = { Text(country) }, onClick = {
                                            countryFilter = country
                                            countryExpanded = false
                                        })
                                    }
                                }
                            }
                        }
                        if (tab == BeleTab.CHANNELS || tab == BeleTab.FAVORITES) {
                            OutlinedButton(onClick = {
                                bulkSelectMode = !bulkSelectMode
                                selectedChannelKeys = emptySet()
                            }) { Icon(Icons.Rounded.Checklist, null); Text(if (bulkSelectMode) "Seçimi kapat" else "Çoklu seç") }
                            OutlinedButton(onClick = {
                                showHiddenChannels = !showHiddenChannels
                                selectedChannelKeys = emptySet()
                            }) {
                                Icon(if (showHiddenChannels) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, null)
                                Text(if (showHiddenChannels) "Gizlenenler" else "Gizlenenleri göster")
                            }
                        }
                        OutlinedButton(onClick = { categoriesVisible = !categoriesVisible }) { Icon(Icons.Rounded.FilterList, null); Text("Filtre") }
                        if (tab == BeleTab.RADIO) OutlinedButton(onClick = {
                            radioBlackout = !radioBlackout; prefs.edit().putBoolean("radio_blackout", radioBlackout).apply()
                        }) { Text(if (radioBlackout) "Ekranı aç" else "Karart") }
                    }
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (categoriesVisible) Column(Modifier.width(190.dp).fillMaxHeight().clip(RoundedCornerShape(13.dp)).background(panel).padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("KATEGORİLER", color = muted, fontSize = 9.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                                IconButton(onClick = {
                                    categoryDialogTarget = null
                                    categoryNameDraft = ""
                                    categoryCreateMode = true
                                }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.Add, "Kategori oluştur", tint = accent)
                                }
                            }
                            LazyColumn { items(groups) { group ->
                                val groupCount = if (group == "Tümü") catalog.size else catalog.count { categoryFor(it) == group }
                                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(7.dp))
                                    .background(if (category == group) accent.copy(.16f) else Color.Transparent)
                                    .clickable { category = group }.padding(horizontal = 6.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically) {
                                    Text(categoryLabels[group] ?: group, color = if (category == group) accent else Color.White,
                                        fontSize = 10.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(groupCount.toString(), color = muted, fontSize = 8.sp)
                                    IconButton(onClick = {
                                        categoryDialogTarget = group
                                        categoryNameDraft = categoryLabels[group] ?: group
                                        categoryCreateMode = false
                                    }, modifier = Modifier.size(27.dp)) {
                                        Icon(Icons.Rounded.Edit, "Kategori adını düzenle", tint = muted, modifier = Modifier.size(13.dp))
                                    }
                                    IconButton(onClick = {
                                        val current = groups.filter { it != "Tümü" }
                                        val index = current.indexOf(group)
                                        if (index > 0) {
                                            val reordered = current.toMutableList().apply {
                                                removeAt(index); add(index - 1, group)
                                            }
                                            categoryOrder = reordered
                                            prefs.edit().putString("category_order", reordered.joinToString("\\n")).apply()
                                        }
                                    }, modifier = Modifier.size(25.dp), enabled = groups.filter { it != "Tümü" }.indexOf(group) > 0) {
                                        Icon(Icons.Rounded.KeyboardArrowUp, "Yukarı taşı", tint = muted, modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(onClick = {
                                        val current = groups.filter { it != "Tümü" }
                                        val index = current.indexOf(group)
                                        if (index >= 0 && index < current.lastIndex) {
                                            val reordered = current.toMutableList().apply {
                                                removeAt(index); add(index + 1, group)
                                            }
                                            categoryOrder = reordered
                                            prefs.edit().putString("category_order", reordered.joinToString("\\n")).apply()
                                        }
                                    }, modifier = Modifier.size(25.dp), enabled = groups.filter { it != "Tümü" }.indexOf(group) < groups.filter { it != "Tümü" }.lastIndex) {
                                        Icon(Icons.Rounded.KeyboardArrowDown, "Aşağı taşı", tint = muted, modifier = Modifier.size(16.dp))
                                    }
                                }
                            } }
                        }
                        Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(13.dp)).background(panel).padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(if (selectedSeries != null && tab == BeleTab.SERIES) selectedSeries!!.name else tab.label.uppercase(), color = Color.White, fontWeight = FontWeight.Black, fontSize = 12.sp)
                                if (selectedSeries != null && tab == BeleTab.SERIES) TextButton(onClick = { selectedSeries = null; category = "Tümü" }) { Text("DİZİLERE DÖN", color = accent, fontSize = 8.sp) }
                                Spacer(Modifier.weight(1f)); Text(visible.size.toString() + " sonuç" +
                                    if (duplicateNames.isNotEmpty() || duplicateUrls.isNotEmpty()) " • " +
                                        (duplicateNames.size + duplicateUrls.size) + " yinelenen kayıt" else "", color = muted, fontSize = 9.sp)
                            }
                            if (bulkSelectMode && selectedChannelKeys.isNotEmpty()) {
                                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(selectedChannelKeys.size.toString() + " kanal seçildi", color = accent, fontSize = 9.sp, modifier = Modifier.weight(1f))
                                    TextButton(onClick = {
                                        visible.filter { (it.sourceId + "|" + it.id) in selectedChannelKeys && it.kind == "live" && !IptvVault.isFavorite(favorites, it.id, it.sourceId) }
                                            .forEach { onFavorite(it.id, it.sourceId) }
                                        selectedChannelKeys = emptySet()
                                        bulkSelectMode = false
                                    }) { Text("FAVORİLERE EKLE") }
                                    if (tab == BeleTab.FAVORITES) TextButton(onClick = {
                                        visible.filter { (it.sourceId + "|" + it.id) in selectedChannelKeys && it.kind == "live" && IptvVault.isFavorite(favorites, it.id, it.sourceId) }
                                            .forEach { onFavorite(it.id, it.sourceId) }
                                        selectedChannelKeys = emptySet()
                                        bulkSelectMode = false
                                    }) { Text("FAVORİLERDEN ÇIKAR") }
                                    val selectedLiveKeys = visible.filter {
                                        (it.sourceId + "|" + it.id) in selectedChannelKeys && it.kind == "live"
                                    }.map { it.sourceId + "|" + it.id }.toSet()
                                    if (selectedLiveKeys.isNotEmpty()) {
                                        val allSelectedHidden = selectedLiveKeys.all { it in hiddenChannelKeys }
                                        TextButton(onClick = {
                                            val nextHidden = if (allSelectedHidden) hiddenChannelKeys - selectedLiveKeys else hiddenChannelKeys + selectedLiveKeys
                                            hiddenChannelKeys = nextHidden
                                            prefs.edit().putStringSet("hidden_channel_keys", nextHidden).apply()
                                            selectedChannelKeys = emptySet()
                                            bulkSelectMode = false
                                        }) {
                                            Text(if (allSelectedHidden) "GİZLİLERİ GÖSTER" else "SEÇİLENLERİ GİZLE")
                                        }
                                    }
                                    TextButton(onClick = { selectedChannelKeys = emptySet() }) { Text("TEMİZLE") }
                                    Box {
                                        TextButton(onClick = { categoryMoveExpanded = true }) { Text("KATEGORİYE TAŞI") }
                                        DropdownMenu(categoryMoveExpanded, { categoryMoveExpanded = false }) {
                                            customCategories.forEach { target ->
                                                DropdownMenuItem(text = { Text(categoryLabels[target] ?: target) }, onClick = {
                                                    val next = categoryAssignments.toMutableMap()
                                                    selectedChannelKeys.forEach { next[it] = target }
                                                    categoryAssignments = next
                                                    prefs.edit().putString("category_assignments", writeCategoryMap(next)).apply()
                                                    selectedChannelKeys = emptySet()
                                                    categoryMoveExpanded = false
                                                    bulkSelectMode = false
                                                })
                                            }
                                        }
                                    }
                                }
                            }
                            if (loading) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = accent) }
                            else if (visible.isEmpty()) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(if (error.isNotBlank()) Icons.Rounded.CloudOff else Icons.Rounded.LiveTv, null,
                                        tint = if (error.isNotBlank()) Color(0xFFFF8A80) else muted, modifier = Modifier.size(30.dp))
                                    Text(if (error.isNotBlank()) "Kaynak yüklenemedi" else "Henüz içerik yok",
                                        color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text(if (error.isNotBlank()) error else "Kaynak ekleyebilir veya listeyi yenileyebilirsin.",
                                        color = muted, fontSize = 10.sp, maxLines = 3)
                                    if (error.isNotBlank()) OutlinedButton(onClick = onRefresh) { Icon(Icons.Rounded.Refresh, null); Text("TEKRAR DENE") }
                                }
                            } else LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                items(visible, key = { it.sourceId + "|" + it.id }) { item ->
                                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(Color(0xFF1A2736)),
                                        verticalAlignment = Alignment.CenterVertically) {
                                        if (bulkSelectMode && (tab == BeleTab.CHANNELS || tab == BeleTab.FAVORITES)) {
                                            val key = item.sourceId + "|" + item.id
                                            Checkbox(checked = key in selectedChannelKeys, onCheckedChange = { checked ->
                                                selectedChannelKeys = if (checked) selectedChannelKeys + key else selectedChannelKeys - key
                                            })
                                        }
                                        if (item.channelNumber.isNotBlank()) Text(item.channelNumber, color = accent, fontSize = 9.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(start = 8.dp))
                                        EntryRow(item, accent, muted, Modifier.weight(1f)) {
                                            if (tab == BeleTab.PLAYLISTS && playlistBuilder) {
                                                val key = item.sourceId + "|" + item.id
                                                selectedForPlaylist = if (key in selectedForPlaylist) selectedForPlaylist - key else selectedForPlaylist + key
                                            } else if (item.kind == "series") { selectedSeries = item; onLoadEpisodes(item) } else playAndRemember(item)
                                        }
                                        if (tab == BeleTab.PLAYLISTS && playlistBuilder) {
                                            Checkbox(checked = (item.sourceId + "|" + item.id) in selectedForPlaylist, onCheckedChange = { checked ->
                                                val key = item.sourceId + "|" + item.id
                                                selectedForPlaylist = if (checked) selectedForPlaylist + key else selectedForPlaylist - key
                                            })
                                        }
                                        val itemKey = item.sourceId + "|" + item.id
                                        val duplicateByName = (item.sourceId + "|" + item.name.trim().lowercase()) in duplicateNames
                                        val duplicateByUrl = item.streamUrl.isNotBlank() &&
                                            (item.sourceId + "|" + normalizedIptvStreamUrl(item.streamUrl)) in duplicateUrls
                                        if (duplicateByName || duplicateByUrl) {
                                            Text(if (duplicateByUrl) "URL TEKRAR" else "AD TEKRAR",
                                                color = Color(0xFFFFC36B), fontSize = 7.sp, fontWeight = FontWeight.Black)
                                        }
                                        if (item.kind == "live" && (tab == BeleTab.CHANNELS || tab == BeleTab.FAVORITES)) {
                                            if (tab == BeleTab.CHANNELS) {
                                                val orderIndex = channelOrder.indexOf(itemKey)
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    IconButton(enabled = sortMode == "Özel" && orderIndex > 0, onClick = {
                                                        val next = channelOrder.toMutableList()
                                                        if (orderIndex > 0) {
                                                            val moved = next.removeAt(orderIndex)
                                                            next.add(orderIndex - 1, moved)
                                                            channelOrder = next
                                                            prefs.edit().putString("channel_order", writeStringList(next)).apply()
                                                        }
                                                    }, modifier = Modifier.size(30.dp)) {
                                                        Icon(Icons.Rounded.KeyboardArrowUp, "Kanalı yukarı taşı", tint = if (sortMode == "Özel" && orderIndex > 0) accent else muted)
                                                    }
                                                    IconButton(enabled = sortMode == "Özel" && orderIndex >= 0 && orderIndex < channelOrder.lastIndex, onClick = {
                                                        val next = channelOrder.toMutableList()
                                                        if (orderIndex >= 0 && orderIndex < next.lastIndex) {
                                                            val moved = next.removeAt(orderIndex)
                                                            next.add(orderIndex + 1, moved)
                                                            channelOrder = next
                                                            prefs.edit().putString("channel_order", writeStringList(next)).apply()
                                                        }
                                                    }, modifier = Modifier.size(30.dp)) {
                                                        Icon(Icons.Rounded.KeyboardArrowDown, "Kanalı aşağı taşı", tint = if (sortMode == "Özel" && orderIndex >= 0 && orderIndex < channelOrder.lastIndex) accent else muted)
                                                    }
                                                }
                                            }
                                            IconButton(onClick = {
                                                val nextHidden = if (itemKey in hiddenChannelKeys) hiddenChannelKeys - itemKey else hiddenChannelKeys + itemKey
                                                hiddenChannelKeys = nextHidden
                                                prefs.edit().putStringSet("hidden_channel_keys", nextHidden).apply()
                                            }) {
                                                Icon(if (itemKey in hiddenChannelKeys) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                                    if (itemKey in hiddenChannelKeys) "Gizlemeyi kaldır" else "Kanalı gizle",
                                                    tint = if (itemKey in hiddenChannelKeys) accent else muted)
                                            }
                                        }
                                        if (item.kind == "live" && (tab == BeleTab.CHANNELS || tab == BeleTab.FAVORITES)) {
                                            IconButton(onClick = {
                                                editingChannel = item
                                                editName = item.name
                                                editLogo = item.logo
                                                editStream = item.streamUrl
                                                editNumber = item.channelNumber
                                                editCountry = item.country
                                                editCategory = categoryFor(item)
                                            }) { Icon(Icons.Rounded.Edit, "Kanalı düzenle", tint = accent) }
                                        }
                                        IconButton(onClick = {
                                            if (tab == BeleTab.RADIO) {
                                                radioFavorites = if ((item.sourceId + "|" + item.id) in radioFavorites) radioFavorites - (item.sourceId + "|" + item.id) else radioFavorites + (item.sourceId + "|" + item.id)
                                                prefs.edit().putStringSet("radio_favorites", radioFavorites).apply()
                                            } else onFavorite(item.id, item.sourceId)
                                        }) { Icon(Icons.Rounded.Favorite, null, tint = if (IptvVault.isFavorite(favorites, item.id, item.sourceId) || (item.sourceId + "|" + item.id) in radioFavorites) accent else muted) }
                                    }
                                }
                            }
                        }
                    }
                }
                BeleTab.GUIDE -> {
                    Column(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(panel).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("ELEKTRONİK TV REHBERİ", color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp)
                                Text("Şu anki yayınlar ve sıradaki programlar", color = muted, fontSize = 9.sp)
                            }
                            Text(programs.size.toString() + " program", color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedTextField(
                            value = guideSearch,
                            onValueChange = { guideSearch = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            placeholder = { Text("Kanal veya program ara…") },
                            leadingIcon = { Icon(Icons.Rounded.Search, null) }
                        )
                        val guideChannels = tv.filter { channel ->
                            guideSearch.isBlank() ||
                                channel.name.contains(guideSearch, true) ||
                                programs.any { program ->
                                    program.channelId.equals(channel.epgId.ifBlank { channel.name }, true) &&
                                        program.title.contains(guideSearch, true)
                                }
                        }
                        if (guideChannels.isEmpty()) {
                            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                                Text(if (tv.isEmpty()) "Önce bir IPTV kaynağı ekleyip kanalları yükle." else "Aramayla eşleşen kanal veya program bulunamadı.",
                                    color = muted, fontSize = 11.sp)
                            }
                        } else {
                            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                items(guideChannels, key = { "guide|" + it.sourceId + "|" + it.id }) { channel ->
                                    val guideId = channel.epgId.ifBlank { channel.name }
                                    val schedule = programs.filter { it.channelId.equals(guideId, true) }
                                        .sortedBy { it.startMillis }
                                    val current = schedule.firstOrNull { nowMillis >= it.startMillis && nowMillis < it.endMillis }
                                    val upcoming = schedule.filter { it.startMillis >= (current?.endMillis ?: nowMillis) }.take(3)
                                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp))
                                        .background(Color.White.copy(.035f)).clickable { onPlay(channel) }.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                            if (channel.logo.isNotBlank()) {
                                                AsyncImage(model = channel.logo, contentDescription = null,
                                                    modifier = Modifier.size(34.dp).clip(RoundedCornerShape(6.dp)),
                                                    contentScale = androidx.compose.ui.layout.ContentScale.Fit)
                                                Spacer(Modifier.width(8.dp))
                                            }
                                            Column(Modifier.weight(1f)) {
                                                Text(channel.name, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(if (current != null) "ŞİMDİ YAYINDA" else if (schedule.isEmpty()) "EPG bilgisi yok" else "ŞU ANDA YAYIN YOK",
                                                    color = if (current != null) accent else muted, fontSize = 8.sp, fontWeight = FontWeight.Black)
                                            }
                                            Text("İZLE  ›", color = accent, fontSize = 9.sp, fontWeight = FontWeight.Black)
                                        }
                                        if (current != null) {
                                            val duration = (current.endMillis - current.startMillis).coerceAtLeast(1L)
                                            val progress = ((nowMillis - current.startMillis).toFloat() / duration.toFloat()).coerceIn(0f, 1f)
                                            Text(current.title, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(4.dp),
                                                color = accent, trackColor = Color.White.copy(.12f))
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(android.text.format.DateFormat.format("HH:mm", current.startMillis).toString(), color = muted, fontSize = 8.sp)
                                                Text("%" + (progress * 100).toInt(), color = accent, fontSize = 8.sp)
                                                Text(android.text.format.DateFormat.format("HH:mm", current.endMillis).toString(), color = muted, fontSize = 8.sp)
                                            }
                                        } else if (schedule.isEmpty()) {
                                            Text("Bu kanal için eşleşen program verisi bulunamadı.", color = muted, fontSize = 9.sp)
                                        }
                                        upcoming.forEach { program ->
                                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                                Text(android.text.format.DateFormat.format("HH:mm", program.startMillis).toString(),
                                                    color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.width(42.dp))
                                                Text(program.title, color = Color.White.copy(.82f), fontSize = 9.sp,
                                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                BeleTab.SOURCES -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("KAYNAK MERKEZİ", color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp)
                            Text("M3U • Xtream • JSON • Dosya • Stremio", color = muted, fontSize = 9.sp)
                        }
                        Button(onClick = onAddSource, colors = ButtonDefaults.buttonColors(containerColor = accent)) {
                            Icon(Icons.Rounded.Add, null); Text("KAYNAK EKLE")
                        }
                    }
                    LazyColumn(Modifier.weight(1f)) {
                        items(sources, key = { it.id }) { src ->
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(panel).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.PlaylistPlay, null, tint = accent)
                                Column(Modifier.weight(1f).padding(horizontal = 9.dp)) {
                                    Text(src.name, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text(src.type.uppercase() + if (src.id == activeSourceId) " • SEÇİLİ" else "", color = muted, fontSize = 8.sp)
                                    Text(if (src.enabled) "ETKİN" else "DEVRE DIŞI", color = if (src.enabled) Color(0xFF65D6A2) else Color(0xFFE6A35C), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                    sourceHealth[src.id]?.let { Text("Son durum: $it", color = muted, fontSize = 8.sp, maxLines = 2) }
                                    if (sourceTestId == src.id) Text(sourceTestMessage, color = accent, fontSize = 8.sp)
                                }
                                TextButton(onClick = { onSelectSource(src.id); onRefresh() }, enabled = src.enabled) { Text("AÇ") }
                                TextButton(onClick = { onRefreshSource(src.id) }, enabled = src.enabled) { Text("YENİLE") }
                                TextButton(onClick = { onTestSource(src) }) { Text("TEST") }
                                TextButton(onClick = { onToggleSourceEnabled(src) }) { Text(if (src.enabled) "KAPAT" else "ETKİNLEŞTİR") }
                                TextButton(onClick = { onEditSource(src) }) { Text("DÜZENLE") }
                                TextButton(onClick = { onRemoveSource(src.id) }) { Text("SİL") }
                            }
                        }
                    }
                }
                BeleTab.SETTINGS -> {
                    Column(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(panel).padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("OYNATMA TERCİHLERİ", color = Color.White, fontWeight = FontWeight.Black)
                        SettingLine("Açılışta favorileri göster", startFavorites) {
                            startFavorites = it; prefs.edit().putBoolean("start_favorites", it).apply()
                        }
                        SettingLine("Radyo ekran karartma", radioBlackout) {
                            radioBlackout = it; prefs.edit().putBoolean("radio_blackout", it).apply()
                        }
                        Text("Uyku zamanlayıcısı", color = muted, fontSize = 10.sp)
                        Row { listOf(0, 15, 30, 60, 90).forEach { n ->
                            TextButton(onClick = { sleepTimer = n; prefs.edit().putInt("sleep_timer", n).apply() }) {
                                Text(if (sleepTimer == n) "[" + n + "]" else n.toString(), color = if (sleepTimer == n) accent else Color.White)
                            }
                        } }
                        Text("Kaynakları ve erişim bilgilerini cihazında güvenli tut. Yalnızca izleme hakkına sahip olduğun yayınları ekle.",
                            color = muted, fontSize = 9.sp)
                    }
                }
            }
        }
        if (editingChannel != null) {
            AlertDialog(
                onDismissRequest = { editingChannel = null },
                title = { Text("Kanalı düzenle") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        OutlinedTextField(editName, { editName = it }, label = { Text("Kanal adı") }, singleLine = true)
                        OutlinedTextField(editLogo, { editLogo = it }, label = { Text("Logo URL") }, singleLine = true)
                        OutlinedTextField(editStream, { editStream = it }, label = { Text("Yayın URL") }, singleLine = true)
                        OutlinedTextField(editNumber, { editNumber = it }, label = { Text("Kanal numarası") }, singleLine = true)
                        OutlinedTextField(editCountry, { editCountry = it }, label = { Text("Ülke") }, singleLine = true)
                        Box {
                            OutlinedButton(onClick = { editCategoryExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                                Text("Kategori: " + editCategory, maxLines = 1)
                            }
                            DropdownMenu(expanded = editCategoryExpanded, onDismissRequest = { editCategoryExpanded = false }) {
                                (listOf("Varsayılan") + customCategories).distinct().forEach { option ->
                                    DropdownMenuItem(text = { Text(if (option == "Varsayılan") "Kaynak kategorisi" else categoryLabels[option] ?: option) }, onClick = {
                                        editCategory = option
                                        editCategoryExpanded = false
                                    })
                                }
                            }
                        }
                        Text("Bu düzenlemeler uygulamada saklanır; kaynak listesinin kendisini değiştirmez.", color = muted, fontSize = 10.sp)
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val item = editingChannel
                        if (item != null && editName.isNotBlank()) {
                            val key = item.sourceId + "|" + item.id
                            val next = channelOverrides.toMutableMap()
                            next[key] = mapOf(
                                "name" to editName.trim(),
                                "logo" to editLogo.trim(),
                                "streamUrl" to editStream.trim(),
                                "channelNumber" to editNumber.trim(),
                                "country" to editCountry.trim()
                            )
                            channelOverrides = next
                            prefs.edit().putString("channel_overrides", writeChannelOverrides(next)).apply()
                            val assignments = categoryAssignments.toMutableMap()
                            if (editCategory.isBlank() || editCategory == "Varsayılan") assignments.remove(key)
                            else assignments[key] = editCategory
                            categoryAssignments = assignments
                            prefs.edit().putString("category_assignments", writeCategoryMap(assignments)).apply()
                        }
                        editingChannel = null
                    }) { Text("KAYDET") }
                },
                dismissButton = { TextButton(onClick = { editingChannel = null }) { Text("İPTAL") } }
            )
        }
        if (categoryCreateMode || categoryDialogTarget != null) {
            AlertDialog(
                onDismissRequest = {
                    categoryCreateMode = false
                    categoryDialogTarget = null
                },
                title = { Text(if (categoryCreateMode) "Yeni kategori" else "Kategori adını düzenle") },
                text = {
                    OutlinedTextField(
                        value = categoryNameDraft,
                        onValueChange = { categoryNameDraft = it },
                        singleLine = true,
                        label = { Text("Kategori adı") }
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        val name = categoryNameDraft.trim()
                        if (name.isNotBlank()) {
                            if (categoryCreateMode) {
                                if (name !in customCategories && name !in groups) {
                                    customCategories = customCategories + name
                                    prefs.edit().putStringSet("custom_categories", customCategories.toSet()).apply()
                                }
                            } else {
                                val target = categoryDialogTarget
                                if (target != null && name != target) {
                                    val next = categoryLabels.toMutableMap().apply { put(target, name) }
                                    categoryLabels = next
                                    prefs.edit().putString("category_labels", writeCategoryMap(next)).apply()
                                } else if (target != null) {
                                    val next = categoryLabels.toMutableMap().apply { remove(target) }
                                    categoryLabels = next
                                    prefs.edit().putString("category_labels", writeCategoryMap(next)).apply()
                                }
                            }
                        }
                        categoryCreateMode = false
                        categoryDialogTarget = null
                    }) { Text("KAYDET") }
                },
                dismissButton = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val target = categoryDialogTarget
                        if (!categoryCreateMode && target != null && target in customCategories) {
                            TextButton(onClick = {
                                customCategories = customCategories - target
                                prefs.edit().putStringSet("custom_categories", customCategories.toSet()).apply()
                                val nextAssignments = categoryAssignments.filterValues { it != target }
                                categoryAssignments = nextAssignments
                                prefs.edit().putString("category_assignments", writeCategoryMap(nextAssignments)).apply()
                                val nextLabels = categoryLabels - target
                                categoryLabels = nextLabels
                                prefs.edit().putString("category_labels", writeCategoryMap(nextLabels)).apply()
                                if (category == target) category = "Tümü"
                                categoryDialogTarget = null
                            }) { Text("SİL", color = Color(0xFFFF8A80)) }
                        }
                        TextButton(onClick = {
                            categoryCreateMode = false
                            categoryDialogTarget = null
                        }) { Text("İPTAL") }
                    }
                }
            )
        }
    }
}

private fun readStringList(raw: String): List<String> = runCatching {
    val array = JSONArray(raw)
    (0 until array.length()).mapNotNull { array.optString(it).takeIf(String::isNotBlank) }
}.getOrDefault(emptyList())

private fun writeStringList(values: List<String>): String = JSONArray(values).toString()

private fun normalizedIptvStreamUrl(raw: String): String {
    val value = raw.trim()
    return runCatching {
        val uri = android.net.Uri.parse(value)
        val scheme = uri.scheme?.lowercase().orEmpty()
        val host = uri.host?.lowercase().orEmpty()
        if (host.isBlank()) value.trimEnd('/')
        else buildString {
            if (scheme.isNotBlank()) append(scheme).append("://")
            append(host)
            if (uri.port != -1) append(":").append(uri.port)
            append(uri.encodedPath.orEmpty().trimEnd('/'))
            uri.encodedQuery?.let { append("?").append(it) }
        }
    }.getOrDefault(value.trimEnd('/'))
}

@Composable
private fun HomeTile(title: String, value: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val accent = LocalTheme.current.hues.a
    Column(modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xFF121C29)).clickable(onClick = onClick).padding(11.dp)) {
        Text(value, color = accent, fontSize = 18.sp, fontWeight = FontWeight.Black)
        Text(title, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun EntryRow(item: IptvEntry, accent: Color, muted: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically) {
        if (item.logo.isNotBlank()) AsyncImage(model = item.logo, contentDescription = item.name,
            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(7.dp)), contentScale = androidx.compose.ui.layout.ContentScale.Fit)
        else Box(Modifier.size(38.dp).clip(RoundedCornerShape(7.dp)).background(Color(0xFF263548)), contentAlignment = Alignment.Center) {
            Icon(if (item.kind == "live") Icons.Rounded.LiveTv else Icons.Rounded.Movie, null, tint = accent)
        }
        Column(Modifier.weight(1f).padding(start = 9.dp)) {
            Text(item.name, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(item.group.ifBlank { item.kind.uppercase() }, color = muted, fontSize = 8.sp, maxLines = 1)
        }
        if (item.kind == "live") Text("CANLI", color = Color(0xFFFF716A), fontSize = 8.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun SettingLine(title: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!value) }, verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Color.White, fontSize = 11.sp, modifier = Modifier.weight(1f))
        Switch(checked = value, onCheckedChange = onChange)
    }
}

private fun readBelePlaylists(raw: String): Map<String, Set<String>> = runCatching {
    val root = JSONObject(raw)
    root.keys().asSequence().associateWith { name ->
        val array = root.optJSONArray(name) ?: JSONArray()
        (0 until array.length()).mapNotNull { array.optString(it).takeIf(String::isNotBlank) }.toSet()
    }
}.getOrDefault(emptyMap())

private fun writeBelePlaylists(playlists: Map<String, Set<String>>): String = JSONObject().apply {
    playlists.forEach { (name, ids) -> put(name, JSONArray(ids.toList())) }
}.toString()


private fun readChannelOverrides(raw: String): Map<String, Map<String, String>> = runCatching {
    val root = JSONObject(raw)
    root.keys().asSequence().associateWith { key ->
        val item = root.optJSONObject(key) ?: JSONObject()
        item.keys().asSequence().associateWith { field -> item.optString(field) }
    }
}.getOrDefault(emptyMap())

private fun writeChannelOverrides(values: Map<String, Map<String, String>>): String = JSONObject().apply {
    values.forEach { (key, fields) -> put(key, JSONObject(fields)) }
}.toString()

private fun readCategoryMap(raw: String): Map<String, String> = runCatching {
    val root = JSONObject(raw)
    root.keys().asSequence().associateWith { root.optString(it) }.filterValues { it.isNotBlank() }
}.getOrDefault(emptyMap())

private fun writeCategoryMap(values: Map<String, String>): String = JSONObject().apply {
    values.forEach { (key, value) -> put(key, value) }
}.toString()
