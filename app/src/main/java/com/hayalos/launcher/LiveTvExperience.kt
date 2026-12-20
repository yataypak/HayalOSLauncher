@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.hayalos.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import java.util.Locale
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private fun isRadioEntry(entry: IptvEntry): Boolean =
    entry.sourceId.equals("radio-browser", true) || entry.id.startsWith("radio:", true) || entry.group.contains("radyo", true) || entry.group.contains("radio", true)

private enum class LiveRoute(val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    HOME("Ana panel", Icons.Rounded.Home), LIVE("Kanallar", Icons.Rounded.LiveTv), RADIO("Radyolar", Icons.Rounded.MusicNote), GUIDE("TV Rehberi", Icons.Rounded.Tv),
    MOVIES("Filmler", Icons.Rounded.Movie), SERIES("Diziler", Icons.Rounded.VideoLibrary),
    FAVORITES("Favoriler", Icons.Rounded.Favorite), SOURCES("Kaynak Merkezi", Icons.Rounded.Storage),
    SETTINGS("IPTV ayarları", Icons.Rounded.Settings), BACKUPS("Yedekler", Icons.Rounded.Backup)
}

@Composable
internal fun LiveTvExperience(
    entries: List<IptvEntry>, sources: List<IptvSource>, programs: List<IptvProgram>, nowMillis: Long, activeSourceId: String, settingsOnly: Boolean = false,
    favorites: Set<String>, loading: Boolean, error: String, sourceTestId: String, sourceTestMessage: String, onBack: () -> Unit,
    onAddSource: () -> Unit, onCreateSource: (IptvSource) -> Unit, onUpdateSource: (IptvSource) -> Unit, onRefresh: () -> Unit, onSelectSource: (String) -> Unit,
    onEditSource: (IptvSource) -> Unit, onTestSource: (IptvSource) -> Unit,
    onRemoveSource: (String) -> Unit, onLoadEpisodes: (IptvEntry) -> Unit, onPlay: (IptvEntry) -> Unit,
    onFavorite: (String, String) -> Unit
) {
    var route by remember { mutableStateOf(if(settingsOnly) LiveRoute.SETTINGS else LiveRoute.HOME) }
    var search by remember { mutableStateOf("") }
    var group by remember { mutableStateOf("Tümü") }
    var homeChannelGroup by remember { mutableStateOf("Tümü") }
    var sourceFilter by remember { mutableStateOf("Tümü") }
    var sourceSearch by rememberSaveable { mutableStateOf("") }
    val filteredSources = remember(sources, sourceSearch) {
        sources.filter { sourceSearch.isBlank() ||
            it.name.contains(sourceSearch, true) || it.type.contains(sourceSearch, true) ||
            it.address.contains(sourceSearch, true)
        }
    }
    var sortAscending by remember { mutableStateOf(true) }
    var previewKey by remember { mutableStateOf("") }
    var showSourceWizard by remember { mutableStateOf(false) }
    var showReadySourcePicker by remember { mutableStateOf(false) }
    var editingSource by remember { mutableStateOf<IptvSource?>(null) }
    var selectedSeries by remember { mutableStateOf<IptvEntry?>(null) }
    var selectedChannelDetail by remember { mutableStateOf<IptvEntry?>(null) }
    var pendingDeleteSource by remember { mutableStateOf<IptvSource?>(null) }
    var sourceKind by remember { mutableStateOf("m3u") }
    var sourceTitle by remember { mutableStateOf("") }
    var sourceUrl by remember { mutableStateOf("") }
    var sourceUser by remember { mutableStateOf("") }
    var sourcePass by remember { mutableStateOf("") }
    var sourceEpg by remember { mutableStateOf("") }
    var sourceUserAgent by remember { mutableStateOf("") }
    var sourceReferer by remember { mutableStateOf("") }
    var sourceHeaders by remember { mutableStateOf("") }
    var sourceTimeout by remember { mutableStateOf("20") }
    var sourceError by remember { mutableStateOf("") }
    var catalogFilter by remember { mutableStateOf("Tümü") }
    var readyCategory by remember { mutableStateOf("Tümü") }
    var readySearch by rememberSaveable { mutableStateOf("") }
    val accent = LocalTheme.current.hues.a
    val context = LocalContext.current
    var pluginRepoInput by rememberSaveable { mutableStateOf("") }
    var pluginRepoMessage by remember { mutableStateOf("") }
    var pluginRepoBusy by remember { mutableStateOf(false) }
    var savedPluginRepositories by remember { mutableStateOf(LiveTvPluginRepositories.read(context)) }
    var discoveredPluginRepositories by remember { mutableStateOf(emptyList<LiveTvPluginRepository>()) }
    val pluginRepoScope = rememberCoroutineScope()
    fun verifyPluginRepository(value: String) {
        val address = value.trim()
        if (address.isBlank()) {
            pluginRepoMessage = "Depo URL'si veya kısa kod yaz."
            return
        }
        if (pluginRepoBusy) return
        pluginRepoBusy = true
        pluginRepoMessage = "Depo belgesi denetleniyor..."
        pluginRepoScope.launch {
            try {
                val inspection = LiveTvPluginRepositories.inspect(address)
                LiveTvPluginRepositories.save(context, inspection.repository)
                savedPluginRepositories = LiveTvPluginRepositories.read(context)
                if (inspection.repository.format == "JSON listesi") {
                    discoveredPluginRepositories = inspection.discoveredRepositories
                }
                pluginRepoMessage = "Doğrulandı: ${inspection.repository.name} • ${inspection.repository.platform} • ${inspection.repository.providerCount} kayıt. Depo kaydedildi; sağlayıcı çalıştırma motoru henüz etkin değil."
            } catch (error: Exception) {
                pluginRepoMessage = error.message ?: "Depo doğrulanamadı."
            } finally {
                pluginRepoBusy = false
            }
        }
    }
    fun copyPluginRepositoryAddress(value: String) {
        val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("HayalOS depo adresi", value))
        android.widget.Toast.makeText(context, "Depo adresi kopyalandı", android.widget.Toast.LENGTH_SHORT).show()
    }
    val sourcePickerFirstFocus = remember { FocusRequester() }
    LaunchedEffect(showReadySourcePicker, readyCategory) {
        if (showReadySourcePicker) {
            delay(120)
            runCatching { sourcePickerFirstFocus.requestFocus() }
        }
    }
    var autoPlay by remember { mutableStateOf(IptvPreferences.autoPlay(context)) }
    var autoNext by remember { mutableStateOf(IptvPreferences.autoNext(context)) }
    var autoReconnect by remember { mutableStateOf(IptvPreferences.autoReconnect(context)) }
    var fillScreen by remember { mutableStateOf(IptvPreferences.fillScreen(context)) }
    var hideAdult by remember { mutableStateOf(IptvPreferences.hideAdult(context)) }
    var zapInfo by remember { mutableStateOf(IptvPreferences.zapInfo(context)) }
    var bufferProfile by remember { mutableStateOf(IptvPreferences.bufferProfile(context)) }
    val compact = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 700
    var sidebarCollapsed by rememberSaveable { mutableStateOf(false) }
    val sidebarCompact = compact || sidebarCollapsed
    val active = sources.firstOrNull { it.id == activeSourceId }
    val sourceFilePicker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val fileSource = IptvSource(
                id = java.util.UUID.randomUUID().toString(),
                name = uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "Yerel liste" } ?: "Yerel liste",
                type = "file",
                address = uri.toString()
            )
            onCreateSource(fileSource)
            route = LiveRoute.SOURCES
        }
    }
    val visible = if(selectedSeries != null) {
        entries.filter { it.kind == "episode" && it.seriesId == selectedSeries?.seriesId && it.sourceId == selectedSeries?.sourceId }
    } else remember(entries, route, search, group, favorites, sourceFilter, sortAscending) {
        val filtered = entries.filter { e ->
            val kind = when(route) {
                LiveRoute.LIVE, LiveRoute.GUIDE -> e.kind == "live" && !isRadioEntry(e)
                LiveRoute.RADIO -> e.kind == "live" && isRadioEntry(e)
                LiveRoute.MOVIES -> e.kind == "movie"
                LiveRoute.SERIES -> e.kind == "series"
                LiveRoute.FAVORITES -> IptvVault.isFavorite(favorites, e.id, e.sourceId)
                else -> true
            }
            kind && (search.isBlank() || e.name.contains(search, true) || e.group.contains(search, true)) &&
                (group == "Tümü" || e.group.ifBlank { "Diğer" }.equals(group, true)) &&
                (sourceFilter == "Tümü" || e.sourceId == sourceFilter)
        }
        if (sortAscending) filtered.sortedBy { it.name.lowercase() } else filtered.sortedByDescending { it.name.lowercase() }
    }
    val groups = remember(entries, route) {
        listOf("Tümü") + entries.filter { e ->
            when(route) {
                LiveRoute.LIVE, LiveRoute.GUIDE -> e.kind == "live" && !isRadioEntry(e)
                LiveRoute.RADIO -> e.kind == "live" && isRadioEntry(e)
                LiveRoute.MOVIES -> e.kind == "movie"
                LiveRoute.SERIES -> e.kind == "series"
                else -> false
            }
        }.map { it.group.ifBlank { "Diğer" } }.distinct().sorted()
    }


    val topRoutes = listOf(LiveRoute.HOME, LiveRoute.LIVE, LiveRoute.RADIO, LiveRoute.MOVIES, LiveRoute.SERIES, LiveRoute.FAVORITES, LiveRoute.SETTINGS)
    val routeKind = when(route) {
        LiveRoute.LIVE, LiveRoute.GUIDE, LiveRoute.RADIO -> "live"
        LiveRoute.MOVIES -> "movie"
        LiveRoute.SERIES -> "series"
        else -> ""
    }
    val categoryGroups = remember(groups, route) { groups.filter { it != "Tümü" } }
    val homeChannels = remember(entries) { entries.filter { it.kind == "live" && !isRadioEntry(it) } }
    val radioCount = remember(entries) { entries.count { it.kind == "live" && isRadioEntry(it) } }
    val homeChannelGroups = remember(homeChannels) { listOf("Tümü") + homeChannels.map { it.group.ifBlank { "Diğer" } }.distinct().sorted() }
    val homeVisibleChannels = remember(homeChannels, homeChannelGroup) { if (homeChannelGroup == "Tümü") homeChannels.take(8) else homeChannels.filter { it.group.ifBlank { "Diğer" }.equals(homeChannelGroup, true) }.take(8) }
    val selectedItem = visible.firstOrNull { it.sourceId + "|" + it.id == previewKey } ?: visible.firstOrNull()
    val pageBg = themeColor(Color(0xFF080D18), LocalTheme.current)
    val panelBg = themeColor(Color(0xFF111B2B), LocalTheme.current)
    val mutedText = Color(0xFF9EADC2)

    Row(Modifier.fillMaxSize().background(pageBg)
        .background(Brush.horizontalGradient(listOf(themeColor(Color(0xFF101D32), LocalTheme.current), pageBg)))
        .padding(if(compact) 8.dp else 18.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Spacer(Modifier.width(0.dp))

        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth().height(if(compact) 48.dp else 58.dp), verticalAlignment=Alignment.CenterVertically,
                horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                topRoutes.forEach { item ->
                    LiveTopTab(item.title.uppercase(), item.icon, route==item, compact, accent) {
                        route=item; search=""; group="Tümü"; sourceFilter="Tümü"; selectedSeries=null
                    }
                }
                Spacer(Modifier.weight(1f))
                if(route != LiveRoute.SOURCES && route != LiveRoute.SETTINGS && route != LiveRoute.BACKUPS && route != LiveRoute.HOME) {
                    OutlinedTextField(search, { search=it }, Modifier.width(if(compact) 112.dp else 190.dp).height(48.dp),
                        singleLine=true, placeholder={ Text("Ara",fontSize=10.sp) },
                        leadingIcon={ Icon(Icons.Rounded.Search,null,modifier=Modifier.size(16.dp)) })
                }
                if (route != LiveRoute.SOURCES) {
                    LiveAction("KAYNAKLAR", Icons.Rounded.Storage, accent) { route = LiveRoute.SOURCES }
                }
                LiveAction("YENİLE", Icons.Rounded.Refresh, accent, onRefresh)
            }

            if (route == LiveRoute.LIVE || route == LiveRoute.RADIO || route == LiveRoute.MOVIES || route == LiveRoute.SERIES || route == LiveRoute.FAVORITES) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LiveChip("TÜMÜ", group == "Tümü", accent) { group = "Tümü" }
                    categoryGroups.forEach { category ->
                        val label = localizedLiveCategory(category).first
                        LiveChip(label.uppercase(), group == category, accent) { group = category }
                    }
                }
            }

            when(route) {
                LiveRoute.HOME -> {
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            Modifier.fillMaxWidth().height(if (compact) 118.dp else 154.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Brush.horizontalGradient(listOf(Color(0xFF243F60), Color(0xFF111B2B))))
                                .border(1.dp, accent.copy(alpha = .35f), RoundedCornerShape(20.dp))
                                .padding(if (compact) 14.dp else 22.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("HAYALOS • IPTV MERKEZİ", color = accent, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.4.sp)
                                Text("Eğlence tek ekranda.", color = Color.White, fontSize = if (compact) 18.sp else 25.sp, fontWeight = FontWeight.Black)
                                Text("Canlı yayınlarını, film ve dizi kataloglarını yönet.", color = mutedText, fontSize = 10.sp)
                                Text("${sources.size} kaynak • ${entries.count { it.kind == "live" && !isRadioEntry(it) }} kanal • $radioCount radyo • ${entries.count { it.kind == "movie" }} film • ${entries.count { it.kind == "series" }} dizi",
                                    color = Color.White.copy(alpha = .78f), fontSize = 9.sp)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.End) {
                                LiveAction("KAYNAK EKLE", Icons.Rounded.Add, accent) { route = LiveRoute.SOURCES; showReadySourcePicker = true }
                                LiveAction("KANALLARI AÇ", Icons.Rounded.LiveTv, accent) { route = LiveRoute.LIVE; group = "Tümü" }
                            }
                        }
                        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(Modifier.weight(1.35f).fillMaxHeight().clip(RoundedCornerShape(16.dp))
                                .background(panelBg).border(1.dp, Color.White.copy(alpha = .07f), RoundedCornerShape(16.dp))
                                .padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("KANALLAR", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                    Spacer(Modifier.weight(1f))
                                    LiveAction("TÜMÜ", Icons.Rounded.ChevronRight, accent) { route = LiveRoute.LIVE }
                                }
                                if (homeChannels.isEmpty()) {
                                    LiveEmpty("Henüz kanal yok", "Hazır açık yayın listelerinden birini ekleyerek başlayabilirsin.", "KAYNAK EKLE") {
                                        route = LiveRoute.SOURCES; showReadySourcePicker = true
                                    }
                                } else {
                                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        homeChannelGroups.forEach { category ->
                                            LiveChip(category.uppercase(), homeChannelGroup == category, accent) { homeChannelGroup = category }
                                        }
                                    }
                                    LazyColumn(Modifier.weight(1f).focusRestorer(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        items(homeVisibleChannels, key = { it.sourceId + "|" + it.id + "|" + it.kind + "|" + it.seriesId }) { item ->
                                            FocusBox(Modifier.fillMaxWidth().height(48.dp), RoundedCornerShape(9.dp), onClick = { onPlay(item) }) { focused ->
                                                Row(Modifier.fillMaxSize().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Box(Modifier.size(28.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF08121D)), contentAlignment = Alignment.Center) {
                                                        val logoUrl = hayChannelLogoUrl(item)
                                                        if (logoUrl.isNotBlank()) AsyncImage(logoUrl, item.name, Modifier.fillMaxSize().padding(2.dp),
                                                            contentScale = androidx.compose.ui.layout.ContentScale.Fit)
                                                        else Icon(Icons.Rounded.LiveTv, null, tint = if (focused) accent else mutedText, modifier = Modifier.size(17.dp))
                                                    }
                                                    Text(item.name, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold,
                                                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                                    Text("İZLE", color = accent, fontSize = 7.sp, fontWeight = FontWeight.Black)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(16.dp))
                                .background(panelBg).border(1.dp, Color.White.copy(alpha = .07f), RoundedCornerShape(16.dp))
                                .padding(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                Text("FİLM VE DİZİ KÜTÜPHANESİ", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                Text("${entries.count { it.kind == "movie" }} film", color = mutedText, fontSize = 10.sp)
                                LiveAction("FİLMLERİ GÖR", Icons.Rounded.Movie, accent) { route = LiveRoute.MOVIES }
                                Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = .08f)))
                                Text("${entries.count { it.kind == "series" }} dizi", color = mutedText, fontSize = 10.sp)
                                LiveAction("DİZİLERİ GÖR", Icons.Rounded.VideoLibrary, accent) { route = LiveRoute.SERIES }
                                Spacer(Modifier.weight(1f))
                                Text("Hazır canlı yayın, film ve dizi listeleri tek kaynak ekleme penceresinde.",
                                    color = mutedText, fontSize = 8.sp, lineHeight = 12.sp)
                            }
                        }
                    }
                }

                LiveRoute.SOURCES -> {
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                                .background(Brush.horizontalGradient(listOf(Color(0xFF243F60), panelBg)))
                                .border(1.dp, accent.copy(alpha = .32f), RoundedCornerShape(20.dp))
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(Modifier.size(48.dp).clip(RoundedCornerShape(15.dp)).background(accent.copy(alpha = .16f)),
                                contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Storage, null, tint = accent, modifier = Modifier.size(25.dp))
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("KAYNAK MERKEZİ", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                                Text("Hazır listeler ve kendi bağlantıların tek yerde. Seçtiğin kaynak HayalOS içinde yüklenir.",
                                    color = mutedText, fontSize = 9.sp, maxLines = 2)
                                Text("${sources.size} kayıtlı kaynak • ${entries.size} içerik",
                                    color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                if (sourceTestMessage.isNotBlank()) Text(sourceTestMessage, color = Color(0xFF8FE5CE), fontSize = 8.sp, maxLines = 1)
                            }
                            LiveAction("KAYNAK EKLE", Icons.Rounded.Add, accent) { showReadySourcePicker = true }
                            LiveAction("YENİLE", Icons.Rounded.Refresh, accent, onRefresh)
                        }

                        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(
                                Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(17.dp))
                                    .background(panelBg).border(1.dp, Color.White.copy(alpha = .07f), RoundedCornerShape(17.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("KAYITLI KAYNAKLAR", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                    Spacer(Modifier.weight(1f))
                                    Text("${sources.size} kaynak", color = mutedText, fontSize = 8.sp)
                                }
                                OutlinedTextField(
                                    value = sourceSearch,
                                    onValueChange = { sourceSearch = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    label = { Text("Kaynak ara: ad, tür veya adres") },
                                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = accent) }
                                )
                                if (sources.isEmpty()) {
                                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                        LiveEmpty(
                                            "Henüz kaynak eklenmedi",
                                            "Hazır açık yayınlardan birini seç veya kendi M3U, Xtream, JSON ya da Stremio bağlantını ekle.",
                                            "KAYNAK EKLE"
                                        ) { showReadySourcePicker = true }
                                    }
                                } else {
                                    LazyColumn(Modifier.weight(1f).fillMaxWidth().focusRestorer(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (filteredSources.isEmpty()) {
                                            item { LiveEmpty("Kaynak bulunamadı", "Arama ifadesini değiştir veya yeni kaynak ekle.", "ARAMAYI TEMİZLE") { sourceSearch = "" } }
                                        }
                                        items(filteredSources, key = { it.id }) { src ->
                                            var sourceFocused by remember(src.id) { mutableStateOf(false) }
                                            Column(
                                                Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp))
                                                    .background(
                                                        when {
                                                            src.id == activeSourceId -> accent.copy(alpha = .15f)
                                                            sourceFocused -> accent.copy(alpha = .10f)
                                                            else -> Color.White.copy(alpha = .035f)
                                                        }
                                                    )
                                                    .border(
                                                        if (sourceFocused) 2.dp else 1.dp,
                                                        if (sourceFocused || src.id == activeSourceId) accent else Color.White.copy(alpha = .08f),
                                                        RoundedCornerShape(13.dp)
                                                    )
                                                    .onFocusChanged { sourceFocused = it.isFocused }
                                                    .focusable()
                                                    .clickable { onSelectSource(src.id) }
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalArrangement = Arrangement.spacedBy(7.dp)
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                                    Box(Modifier.size(35.dp).clip(RoundedCornerShape(10.dp))
                                                        .background(accent.copy(alpha = .13f)), contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            when (src.type.lowercase()) {
                                                                "stremio" -> Icons.Rounded.Extension
                                                                "xtream" -> Icons.Rounded.Dns
                                                                "json" -> Icons.Rounded.Code
                                                                "file" -> Icons.Rounded.FolderOpen
                                                                else -> Icons.Rounded.PlaylistPlay
                                                            },
                                                            null, tint = accent, modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        Text(src.name, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                                                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        Text(
                                                            "${src.type.uppercase()} • ${entries.count { it.sourceId == src.id }} içerik • ${entries.count { it.sourceId == src.id && it.kind == "live" }} TV • ${entries.count { it.sourceId == src.id && it.kind == "movie" }} film • ${entries.count { it.sourceId == src.id && it.kind == "series" }} dizi",
                                                            color = if (src.id == activeSourceId) accent else mutedText, fontSize = 7.sp
                                                        )
                                                    }
                                                    if (src.id == activeSourceId) Text("AKTİF", color = Color(0xFF8FE5CE), fontSize = 7.sp, fontWeight = FontWeight.Black)
                                                }
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    LiveAction(if (sourceTestId == src.id) "KONTROL..." else "TEST ET", Icons.Rounded.WifiTethering, accent) {
                                                        if (sourceTestId != src.id) onTestSource(src)
                                                    }
                                                    LiveAction("DÜZENLE", Icons.Rounded.Edit, accent) {
                                                        editingSource = src
                                                        sourceKind = src.type
                                                        sourceTitle = src.name
                                                        sourceUrl = src.address
                                                        sourceUser = src.username
                                                        sourcePass = src.password
                                                        sourceEpg = src.epgUrl
                                                        sourceUserAgent = src.userAgent
                                                        sourceReferer = src.referer
                                                        sourceHeaders = src.customHeaders
                                                        sourceTimeout = src.timeoutSeconds.toString()
                                                        sourceError = ""
                                                        showSourceWizard = true
                                                    }
                                                    LiveAction("SİL", Icons.Rounded.Delete, Color(0xFFFF9292)) { pendingDeleteSource = src }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            Column(
                                Modifier.width(if (compact) 168.dp else 230.dp).fillMaxHeight()
                                    .clip(RoundedCornerShape(17.dp)).background(panelBg)
                                    .border(1.dp, Color.White.copy(alpha = .07f), RoundedCornerShape(17.dp)).padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.Tune, null, tint = accent, modifier = Modifier.size(23.dp))
                                Text("KAYNAK DURUMU", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black)
                                Text("Etkin kaynak", color = mutedText, fontSize = 8.sp)
                                Text(active?.name ?: "Seçilmedi", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                                val activeEntries = entries.filter { it.sourceId == activeSourceId }
                                val activePrograms = programs.count { it.sourceId.equals(activeSourceId, true) }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Column(Modifier.weight(1f).clip(RoundedCornerShape(9.dp)).background(Color.White.copy(alpha = .045f)).padding(8.dp)) {
                                        Text(activeEntries.size.toString(), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black)
                                        Text("İÇERİK", color = mutedText, fontSize = 7.sp)
                                    }
                                    Column(Modifier.weight(1f).clip(RoundedCornerShape(9.dp)).background(Color.White.copy(alpha = .045f)).padding(8.dp)) {
                                        Text(activePrograms.toString(), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black)
                                        Text("EPG PROGRAMI", color = mutedText, fontSize = 7.sp)
                                    }
                                }
                                Text("TV ${activeEntries.count { it.kind == "live" }}  •  Film ${activeEntries.count { it.kind == "movie" }}  •  Dizi ${activeEntries.count { it.kind == "series" }}",
                                    color = mutedText, fontSize = 8.sp, maxLines = 2)
                                Text(if (active?.epgUrl?.isNotBlank() == true) "EPG: ÖZEL REHBER TANIMLI" else "EPG: OTOMATİK / KAYNAK REHBERİ",
                                    color = if (activePrograms > 0) Color(0xFF8FE5CE) else mutedText, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                                Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = .09f)))
                                Text("DESTEKLENEN BİÇİMLER", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Black)
                                Text("M3U / M3U8", color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text("Xtream Codes • Stalker / MAG", color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text("Enigma2 • TVHeadend", color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text("Stremio • JSON / yerel dosya", color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.weight(1f))
                                if (active != null) {
                                    LiveAction("İÇERİKLERİ GÖR", Icons.Rounded.VideoLibrary, accent) { route = LiveRoute.HOME }
                                    LiveAction("EPG REHBERİNİ AÇ", Icons.Rounded.Event, accent) { route = LiveRoute.GUIDE }
                                }
                                Text("Kaynağı seç, test et, düzenle veya kaldır. Kaynak seçimi yalnızca bu kaynağın içeriklerini etkinleştirir.",
                                    color = mutedText, fontSize = 8.sp, lineHeight = 12.sp)
                            }
                        }
                    }
                }
                LiveRoute.BACKUPS -> {
                    Column(Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp)).background(panelBg).padding(if(compact) 16.dp else 26.dp),
                        verticalArrangement=Arrangement.spacedBy(14.dp)) {
                        Icon(Icons.Rounded.Backup,null,tint=accent,modifier=Modifier.size(34.dp))
                        Text("YEDEKLEME MERKEZİ",color=Color.White,fontSize=19.sp,fontWeight=FontWeight.Black)
                        Text("Kaynak bağlantıları cihazda Android Keystore ile şifrelenerek saklanır. Yedek dışa/içe aktarma için güvenli dosya aktarımı bu ekranda yönetilecek.",color=mutedText,fontSize=11.sp)
                        LiveAction("KAYNAKLARI YÖNET",Icons.Rounded.Storage,accent) { route=LiveRoute.SOURCES }
                        Text("Kayıtlı kaynak: ${sources.size}   •   İçerik: ${entries.size}   •   Favori: ${favorites.size}",color=Color.White,fontSize=11.sp,fontWeight=FontWeight.Bold)
                        Text("Not: Kaynak parolaları dışa aktarım yapılmadan önce ayrıca korunmalıdır.",color=Color(0xFFFFD17A),fontSize=9.sp)
                    }
                }
                LiveRoute.SETTINGS -> Column(Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)).background(panelBg).padding(22.dp),
                    verticalArrangement=Arrangement.spacedBy(14.dp)) {
                    Text("YAYIN SİSTEMİ",color=Color.White,fontSize=14.sp,fontWeight=FontWeight.Bold)
                    Text("Etkin kaynak: ${active?.name ?: "Seçilmedi"}",color=mutedText,fontSize=12.sp)
                    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        LiveAction("Otomatik oynat: ${if(autoPlay) "Açık" else "Kapalı"}",null,accent) { autoPlay=!autoPlay; IptvPreferences.setAutoPlay(context,autoPlay) }
                        LiveAction("Sonraki bölüm: ${if(autoNext) "Açık" else "Kapalı"}",null,accent) { autoNext=!autoNext; IptvPreferences.setAutoNext(context,autoNext) }
                        LiveAction("Otomatik bağlan: ${if(autoReconnect) "Açık" else "Kapalı"}",null,accent) { autoReconnect=!autoReconnect; IptvPreferences.setAutoReconnect(context,autoReconnect) }
                    }
                    LiveAction("Kaynak merkezi",Icons.Rounded.Storage,accent) { route=LiveRoute.SOURCES }
                }
                else -> {
                    if(selectedSeries != null) {
                        LiveSeriesDetail(series=selectedSeries!!,episodes=visible,loading=loading,accent=accent,
                            onBack={selectedSeries=null},onPlay=onPlay)
                    } else if(route == LiveRoute.GUIDE) {
                        LiveGuideTimeline(entries=visible,programs=programs,nowMillis=nowMillis,accent=accent,onPlay=onPlay)
                    } else {
                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(when(route) { LiveRoute.LIVE -> "KANAL LİSTELERİ"; LiveRoute.RADIO -> "RADYO LİSTELERİ"; LiveRoute.MOVIES -> "FİLM LİSTELERİ"; LiveRoute.SERIES -> "DİZİ LİSTELERİ"; else -> "FAVORİLER" },
                                    color=Color.White,fontSize=13.sp,fontWeight=FontWeight.Black,letterSpacing=1.sp)
                                Text("${visible.size} içerik • ${active?.name ?: "Tüm kaynaklar"}",color=mutedText,fontSize=9.sp)
                            }
                            if(sources.size>1) LiveChip("Tüm kaynaklar",sourceFilter=="Tümü",accent) { sourceFilter="Tümü" }
                            sources.forEach { src -> if(sources.size>1) LiveChip(src.name,sourceFilter==src.id,accent) { sourceFilter=src.id } }
                            LiveAction(if(sortAscending) "A–Z" else "Z–A",Icons.Rounded.SortByAlpha,accent) { sortAscending=!sortAscending }
                        }

                        if(selectedItem != null) {
                            val heroItem = selectedItem!!
                            Row(Modifier.fillMaxWidth().height(if(compact) 82.dp else 112.dp)
                                .clip(RoundedCornerShape(17.dp))
                                .background(Brush.horizontalGradient(listOf(Color(0xFF263B58),themeColor(Color(0xFF111B2B), LocalTheme.current))))
                                .border(1.dp,Color.White.copy(alpha=.10f),RoundedCornerShape(17.dp))
                                .clickable {
                                    if(heroItem.kind=="series") { selectedSeries=heroItem; onLoadEpisodes(heroItem) }
                                    else onPlay(heroItem)
                                }.padding(10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(13.dp)) {
                                Box(Modifier.width(if(compact) 62.dp else 118.dp).fillMaxHeight()
                                    .clip(RoundedCornerShape(11.dp)).background(themeColor(Color(0xFF07111E), LocalTheme.current)),contentAlignment=Alignment.Center) {
                                    if(heroItem.logo.isNotBlank()) AsyncImage(heroItem.logo,heroItem.name,Modifier.fillMaxSize(),
                                        contentScale=androidx.compose.ui.layout.ContentScale.Crop)
                                    else Icon(if(heroItem.kind=="live") Icons.Rounded.LiveTv else Icons.Rounded.Movie,null,tint=accent,modifier=Modifier.size(30.dp))
                                }
                                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                                    Text(if(heroItem.kind=="live") "ŞİMDİ CANLI" else "ÖNE ÇIKAN İÇERİK",
                                        color=accent,fontSize=8.sp,fontWeight=FontWeight.Black,letterSpacing=1.sp)
                                    Text(heroItem.name,color=Color.White,fontSize=if(compact) 12.sp else 16.sp,fontWeight=FontWeight.Black,
                                        maxLines=1,overflow=TextOverflow.Ellipsis)
                                    Text(heroItem.description.ifBlank { heroItem.group.ifBlank { active?.name ?: "HayalOS içerik kütüphanesi" } },
                                        color=mutedText,fontSize=9.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                                }
                                LiveAction(if(heroItem.kind=="live") "İZLE" else "AÇ",Icons.Rounded.PlayArrow,accent) {
                                    if(heroItem.kind=="series") { selectedSeries=heroItem; onLoadEpisodes(heroItem) } else onPlay(heroItem)
                                }
                            }
                        }
                        if(loading) LiveEmpty("Kütüphane hazırlanıyor","Kaynak içerikleri yükleniyor.",null,{})
                        else if(error.isNotBlank()) LiveEmpty("Bağlantı sorunu",error,"YENİDEN DENE",onRefresh)
                        else if(visible.isEmpty()) LiveEmpty("İçerik bulunamadı",
                            if(sources.isEmpty()) "Önce Kaynak bölümünden bir IPTV kaynağı ekle." else "Bu kategori için içerik bulunamadı.",
                            if(sources.isEmpty()) "KAYNAKLARI AÇ" else null) { route=LiveRoute.SOURCES }
                        else if(route==LiveRoute.LIVE || route==LiveRoute.RADIO) {
                            LazyColumn(Modifier.weight(1f).focusRestorer(),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                                items(visible,key={it.sourceId+"|"+it.id+"|"+it.kind+"|"+it.seriesId}) { item ->
                                    var channelFocused by remember(item.sourceId + "|" + item.id) { mutableStateOf(false) }
                                    val current = programs.firstOrNull { p ->
                                        p.sourceId.equals(item.sourceId, true) &&
                                            (if(item.epgId.isNotBlank()) p.channelId.equals(item.epgId,true) else p.channelId.equals(item.name.trim(),true)) &&
                                            nowMillis>=p.startMillis && nowMillis<p.endMillis
                                    }
                                    val next = programs.filter { p ->
                                        p.sourceId.equals(item.sourceId, true) &&
                                            (if(item.epgId.isNotBlank()) p.channelId.equals(item.epgId,true) else p.channelId.equals(item.name.trim(),true)) &&
                                            p.startMillis >= (current?.endMillis ?: nowMillis)
                                    }.minByOrNull { it.startMillis }
                                    Row(Modifier.fillMaxWidth().height(if(compact) 66.dp else 76.dp)
                                        .clip(RoundedCornerShape(13.dp)).background(if(previewKey==item.sourceId+"|"+item.id) themeColor(Color(0xFF20344D), LocalTheme.current) else if(channelFocused) accent.copy(alpha=.12f) else panelBg)
                                        .border(if(channelFocused) 2.dp else if(previewKey==item.sourceId+"|"+item.id) 1.5.dp else 1.dp,if(channelFocused || previewKey==item.sourceId+"|"+item.id) accent else Color.White.copy(alpha=.06f),RoundedCornerShape(13.dp))
                                        .clickable { previewKey=item.sourceId+"|"+item.id; selectedChannelDetail=item }
                                        .onFocusChanged { channelFocused = it.isFocused }
                                        .focusable()
                                        .padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                                        Box(Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)).background(themeColor(Color(0xFF08121D), LocalTheme.current)),contentAlignment=Alignment.Center) {
                                            val logoUrl = hayChannelLogoUrl(item)
                                            if(logoUrl.isNotBlank()) AsyncImage(logoUrl,item.name,Modifier.fillMaxSize().padding(4.dp),
                                                contentScale=androidx.compose.ui.layout.ContentScale.Fit)
                                            else Icon(Icons.Rounded.LiveTv,null,tint=accent,modifier=Modifier.size(23.dp))
                                        }
                                        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                                            Text(item.name,color=Color.White,fontSize=12.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis)
                                            Text(current?.title ?: item.group.ifBlank { "Canlı yayın" },color=mutedText,fontSize=9.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                                            if(current!=null) {
                                                val progress=((nowMillis-current.startMillis).toFloat()/(current.endMillis-current.startMillis).coerceAtLeast(1L)).coerceIn(0f,1f)
                                                Box(Modifier.fillMaxWidth().height(3.dp).clip(CircleShape).background(Color.White.copy(alpha=.12f))) {
                                                    Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(accent,CircleShape))
                                                }
                                            }
                                        }
                                        if(next!=null) Text("SONRAKI  ${next.title}",color=mutedText,fontSize=8.sp,maxLines=1,modifier=Modifier.widthIn(max=170.dp))
                                        LiveAction(if(IptvVault.isFavorite(favorites,item.id,item.sourceId)) "★" else "☆",null,Color(0xFFFFD36F)) { onFavorite(item.id,item.sourceId) }
                                        LiveAction("İZLE",Icons.Rounded.PlayArrow,accent) { onPlay(item) }
                                    }
                                }
                            }
                        } else {
                            LazyVerticalGrid(columns=GridCells.Adaptive(if(compact) 112.dp else 166.dp),
                                modifier=Modifier.weight(1f).focusRestorer(),verticalArrangement=Arrangement.spacedBy(12.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                                gridItems(visible,key={it.sourceId+"|"+it.id}) { item ->
                                    var posterFocused by remember(item.sourceId + "|" + item.id) { mutableStateOf(false) }
                                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp))
                                        .background(if(posterFocused) accent.copy(alpha=.13f) else panelBg)
                                        .border(if(posterFocused) 2.dp else 1.dp,if(posterFocused) accent else Color.White.copy(alpha=.07f),RoundedCornerShape(15.dp))
                                        .clickable {
                                            previewKey=item.sourceId+"|"+item.id
                                            if(item.kind=="series") { selectedSeries=item; onLoadEpisodes(item) } else onPlay(item)
                                        }.onFocusChanged { posterFocused = it.isFocused }
                                        .focusable()
                                        .padding(8.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                                        Box(Modifier.fillMaxWidth().aspectRatio(2f/3f).clip(RoundedCornerShape(10.dp)).background(themeColor(Color(0xFF08121D), LocalTheme.current)),contentAlignment=Alignment.Center) {
                                            if(item.logo.isNotBlank()) AsyncImage(item.logo,item.name,Modifier.fillMaxSize(),contentScale=androidx.compose.ui.layout.ContentScale.Crop)
                                            else Icon(if(item.kind=="series") Icons.Rounded.VideoLibrary else Icons.Rounded.Movie,null,tint=accent,modifier=Modifier.size(32.dp))
                                        }
                                        Text(item.name,color=Color.White,fontSize=10.sp,fontWeight=FontWeight.Bold,maxLines=2,overflow=TextOverflow.Ellipsis)
                                        Text(listOf(item.releaseYear,item.genre.ifBlank { item.group }).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { item.kind.uppercase() },
                                            color=mutedText,fontSize=8.sp,maxLines=1)
                                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                                            Text(if(item.kind=="series") "DETAYLAR" else "OYNAT",color=accent,fontSize=8.sp,fontWeight=FontWeight.Black)
                                            Spacer(Modifier.weight(1f))
                                            LiveAction(if(IptvVault.isFavorite(favorites,item.id,item.sourceId)) "★" else "☆",null,Color(0xFFFFD36F)) { onFavorite(item.id,item.sourceId) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
            selectedChannelDetail?.let { channel ->
                val channelKey = channel.epgId.ifBlank { channel.name.trim() }
                val channelPrograms = programs.filter { it.channelId.equals(channelKey, true) }.sortedBy { it.startMillis }
                val currentProgram = channelPrograms.firstOrNull { nowMillis >= it.startMillis && nowMillis < it.endMillis }
                val nextProgram = channelPrograms.firstOrNull { it.startMillis >= (currentProgram?.endMillis ?: nowMillis) }
                val sourceName = sources.firstOrNull { it.id == channel.sourceId }?.name ?: "Kaynak bilgisi yok"
                AlertDialog(
                    onDismissRequest = { selectedChannelDetail = null },
                    containerColor = themeColor(Color(0xFF111C2A), LocalTheme.current),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.size(46.dp).clip(RoundedCornerShape(10.dp)).background(themeColor(Color(0xFF08121D), LocalTheme.current)), contentAlignment = Alignment.Center) {
                                if (channel.logo.isNotBlank()) AsyncImage(channel.logo, channel.name, Modifier.fillMaxSize().padding(4.dp))
                                else Icon(Icons.Rounded.LiveTv, null, tint = accent, modifier = Modifier.size(24.dp))
                            }
                            Column {
                                Text(channel.name, color = Color.White, fontWeight = FontWeight.Bold)
                                Text(listOf(channel.group, sourceName).filter { it.isNotBlank() }.joinToString(" • "),
                                    color = Color(0xFF91A2B8), fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("ŞU ANDA", color = accent, fontSize = 9.sp, fontWeight = FontWeight.Black)
                            Text(currentProgram?.title ?: "EPG üzerinden güncel program bilgisi bulunamadı.",
                                color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            if (currentProgram != null) {
                                val progress = ((nowMillis - currentProgram.startMillis).toFloat() /
                                    (currentProgram.endMillis - currentProgram.startMillis).coerceAtLeast(1L)).coerceIn(0f, 1f)
                                Text("${java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date(currentProgram.startMillis))} – ${java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date(currentProgram.endMillis))}",
                                    color = Color(0xFF91A2B8), fontSize = 9.sp)
                                Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = .12f))) {
                                    Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(accent, CircleShape))
                                }
                            }
                            Text("SIRADAKİ PROGRAM", color = accent, fontSize = 9.sp, fontWeight = FontWeight.Black)
                            Text(nextProgram?.let { "${it.title}  •  ${java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date(it.startMillis))}" }
                                ?: "Sıradaki program bilgisi bulunamadı.", color = Color(0xFFB8C5D5), fontSize = 10.sp)
                            if (channel.description.isNotBlank()) Text(channel.description, color = Color(0xFFB8C5D5), fontSize = 10.sp)
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { selectedChannelDetail = null; onPlay(channel) }) {
                            Text("Şimdi izle", color = accent)
                        }
                    },
                    dismissButton = {
                        Row {
                            TextButton(onClick = { onFavorite(channel.id, channel.sourceId) }) {
                                Text(if (IptvVault.isFavorite(favorites, channel.id, channel.sourceId)) "★ Favoride" else "☆ Favori",
                                    color = Color(0xFFFFD36F))
                            }
                            TextButton(onClick = { previewKey = channel.sourceId + "|" + channel.id; route = LiveRoute.GUIDE; selectedChannelDetail = null }) {
                                Text("Rehber", color = Color.White)
                            }
                            TextButton(onClick = { selectedChannelDetail = null }) { Text("Kapat", color = Color.White) }
                        }
                    }
                )
            }
            if(pendingDeleteSource != null) {
                val target = pendingDeleteSource!!
                AlertDialog(
                    onDismissRequest = { pendingDeleteSource = null },
                    containerColor = themeColor(Color(0xFF111C2A), LocalTheme.current),
                    title = { Text("Kaynağı sil?", color = Color.White, fontWeight = FontWeight.Bold) },
                    text = { Text("${target.name} kaynağı ve bu kaynağa bağlı kayıtlı yayın listesi kaldırılacak. Bu işlem geri alınamaz.", color = Color(0xFFB7C5D5)) },
                    confirmButton = {
                        TextButton(onClick = { onRemoveSource(target.id); pendingDeleteSource = null }) {
                            Text("Kaynağı sil", color = Color(0xFFFF8989))
                        }
                    },
                    dismissButton = { TextButton(onClick = { pendingDeleteSource = null }) { Text("Vazgeç", color = Color.White) } }
                )
            }
            if (showReadySourcePicker) {
                val readyItems = LiveTvReadyCatalog.items.filter { item ->
                    val haystack = (item.title + " " + item.description + " " + item.category + " " + item.protocol).lowercase(Locale("tr", "TR"))
                    val regionMatch = when (readyCategory) {
                        "Türkiye" -> listOf("türkiye", "turkiye", "turkish", "turkey", "ulusal", "yerel").any { haystack.contains(it) }
                        "Uluslararası" -> listOf("international", "global", "world", "dünya", "dunya", "europe", "usa", "uk").any { haystack.contains(it) }
                        "Açık içerik" -> listOf("open", "free", "public", "ücretsiz", "ucretsiz", "açık", "acik").any { haystack.contains(it) }
                        else -> true
                    }
                    (readyCategory == "Tümü" || readyCategory == "Eklenti depoları" || regionMatch) &&
                        (readySearch.isBlank() || haystack.contains(readySearch.trim().lowercase(Locale("tr", "TR"))))
                }
                Dialog(
                    onDismissRequest = { showReadySourcePicker = false },
                    properties = DialogProperties(usePlatformDefaultWidth = false)
                ) {
                    Column(
                        Modifier.fillMaxWidth(.96f).widthIn(max = 1120.dp).fillMaxHeight(.92f)
                            .clip(RoundedCornerShape(24.dp))
                            .background(themeColor(Color(0xFF0B1422), LocalTheme.current))
                            .border(1.dp, Color.White.copy(alpha = .13f), RoundedCornerShape(24.dp))
                            .padding(if (compact) 12.dp else 18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                            Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(accent.copy(alpha = .17f)),
                                contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.AddToQueue, null, tint = accent, modifier = Modifier.size(24.dp))
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("KAYNAK EKLE", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Black, letterSpacing = .8.sp)
                                Text("Hazır yayın listeleri ve kendi bağlantın tek pencerede", color = mutedText, fontSize = 9.sp)
                            }
                            OutlinedTextField(
                                value = readySearch,
                                onValueChange = { readySearch = it },
                                modifier = Modifier.width(if (compact) 150.dp else 245.dp).height(48.dp),
                                singleLine = true,
                                placeholder = { Text("Kaynak ara...", fontSize = 9.sp) },
                                leadingIcon = { Icon(Icons.Rounded.Search, null, modifier = Modifier.size(16.dp)) }
                            )
                            Text(
                                if (readyCategory == "Eklenti depoları") "${savedPluginRepositories.size} DEPO"
                                else "${readyItems.size} KAYNAK",
                                color = accent, fontSize = 8.sp, fontWeight = FontWeight.Black
                            )
                            LiveAction("KAPAT", Icons.Rounded.Close, accent) { showReadySourcePicker = false }
                        }

                        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(
                                Modifier.width(if (compact) 112.dp else 174.dp).fillMaxHeight()
                                    .clip(RoundedCornerShape(15.dp)).background(panelBg)
                                    .border(1.dp, Color.White.copy(alpha = .07f), RoundedCornerShape(15.dp))
                                    .padding(if (compact) 6.dp else 9.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text("KATEGORİLER", color = mutedText, fontSize = 8.sp, fontWeight = FontWeight.Black,
                                    letterSpacing = .7.sp, modifier = Modifier.padding(horizontal = 5.dp, vertical = 5.dp))
                                listOf("Tümü", "Türkiye", "Uluslararası", "Açık içerik", "Eklenti depoları").forEach { category ->
                                    LiveCategoryItem(
                                        category,
                                        when (category) {
                                            "Türkiye" -> Icons.Rounded.Flag
                                            "Uluslararası" -> Icons.Rounded.Public
                                            "Açık içerik" -> Icons.Rounded.Public
                                            "Eklenti depoları" -> Icons.Rounded.Extension
                                            else -> Icons.Rounded.Apps
                                        },
                                        readyCategory == category, compact, accent
                                    ) { readyCategory = category }
                                }
                                Spacer(Modifier.weight(1f))
                                Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = .08f)))
                                Text(if (readyCategory == "Eklenti depoları") "DEPO YÖNETİMİ" else "HAYALOS OYNATMA",
                                    color = accent, fontSize = 7.sp, fontWeight = FontWeight.Black)
                                Text(
                                    if (readyCategory == "Eklenti depoları") "CloudStream • Nuvio • GitHub • GitLab"
                                    else "M3U • Xtream • Stremio • JSON",
                                    color = mutedText, fontSize = 8.sp, lineHeight = 12.sp
                                )
                                Text(
                                    if (readyCategory == "Eklenti depoları") "Adresler doğrulanır ve kaydedilir; sağlayıcı motoru henüz etkin değil."
                                    else "Seçilen kaynak doğrudan uygulama kütüphanene eklenir.",
                                    color = mutedText, fontSize = 7.sp, lineHeight = 11.sp
                                )
                            }

                            if (readyCategory == "Eklenti depoları") {
                                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text("CLOUDSTREAM + NUVIO DEPO MERKEZİ", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                            Text("GitHub / GitLab manifestini denetler ve cihazına kaydeder. Bu işlem tek başına eklenti kodunu çalıştırmaz.", color = mutedText, fontSize = 8.sp)
                                        }
                                        Text("${savedPluginRepositories.size} KAYITLI", color = accent, fontSize = 8.sp, fontWeight = FontWeight.Black)
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedTextField(
                                            value = pluginRepoInput,
                                            onValueChange = { pluginRepoInput = it },
                                            modifier = Modifier.weight(1f).then(
                                                if (readyCategory == "Eklenti depoları") Modifier.focusRequester(sourcePickerFirstFocus) else Modifier
                                            ),
                                            singleLine = true,
                                            label = { Text("Depo URL'si / kısa kod") },
                                            placeholder = { Text("Örn. ptnuvio, cspr veya owner/repo") }
                                        )
                                        LiveAction(
                                            if (pluginRepoBusy) "KONTROL..." else "DEPOYU DOĞRULA + KAYDET",
                                            Icons.Rounded.Verified,
                                            accent
                                        ) { verifyPluginRepository(pluginRepoInput) }
                                    }
                                    Text(
                                        "Kısayollar: cspr • 0094 • ptnuvio • ptnuvio-js • admknight • Yek5353",
                                        color = mutedText, fontSize = 8.sp
                                    )
                                    if (pluginRepoMessage.isNotBlank()) {
                                        Text(pluginRepoMessage, color = if (pluginRepoBusy) accent else Color(0xFFB9D8C8), fontSize = 8.sp, lineHeight = 12.sp)
                                    }
                                    LazyColumn(Modifier.weight(1f).fillMaxWidth().focusRestorer(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                        item {
                                            Text("ÖNERİLEN HAZIR DEPOLAR", color = accent, fontSize = 8.sp, fontWeight = FontWeight.Black)
                                        }
                                        items(LiveTvPluginRepositories.featured, key = { it.id }) { repository ->
                                            Row(
                                                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                                    .background(Color.White.copy(alpha = .045f))
                                                    .border(1.dp, Color.White.copy(alpha = .08f), RoundedCornerShape(12.dp))
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(9.dp)
                                            ) {
                                                Box(Modifier.size(34.dp).clip(RoundedCornerShape(9.dp)).background(accent.copy(alpha = .14f)), contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        if (repository.platform.contains("NUVIO")) Icons.Rounded.Extension else Icons.Rounded.Code,
                                                        null, tint = accent, modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(repository.name, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text(repository.shortCode + " • " + repository.platform, color = accent, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                                                    Text(repository.address, color = mutedText, fontSize = 6.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text(repository.description, color = mutedText, fontSize = 7.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                }
                                                LiveAction("KOPYALA", Icons.Rounded.ContentCopy, mutedText) {
                                                    copyPluginRepositoryAddress(repository.address)
                                                }
                                                LiveAction(
                                                    if (pluginRepoBusy) "BEKLE" else "DOĞRULA",
                                                    Icons.Rounded.Verified,
                                                    accent
                                                ) {
                                                    pluginRepoInput = repository.shortCode
                                                    verifyPluginRepository(repository.address)
                                                }
                                            }
                                        }
                                        if (discoveredPluginRepositories.isNotEmpty()) {
                                            item {
                                                Text(
                                                    "TOPLULUK DİZİNİNDEN BULUNAN DEPOLAR • ${discoveredPluginRepositories.size}",
                                                    color = accent, fontSize = 8.sp, fontWeight = FontWeight.Black,
                                                    modifier = Modifier.padding(top = 5.dp)
                                                )
                                            }
                                            items(discoveredPluginRepositories, key = { it.id }) { repository ->
                                                Row(
                                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                                        .background(Color.White.copy(alpha = .035f))
                                                        .border(1.dp, Color.White.copy(alpha = .07f), RoundedCornerShape(10.dp))
                                                        .padding(horizontal = 9.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        Text(repository.name, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        Text(repository.platform, color = accent, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                                                        Text(repository.address, color = mutedText, fontSize = 6.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    }
                                                    LiveAction("KOPYALA", Icons.Rounded.ContentCopy, mutedText) {
                                                        copyPluginRepositoryAddress(repository.address)
                                                    }
                                                    LiveAction("DOĞRULA", Icons.Rounded.Verified, accent) {
                                                        pluginRepoInput = repository.address
                                                        verifyPluginRepository(repository.address)
                                                    }
                                                }
                                            }
                                        }
                                        if (savedPluginRepositories.isNotEmpty()) {
                                            item {
                                                Text("KAYDEDİLEN DEPOLAR", color = accent, fontSize = 8.sp, fontWeight = FontWeight.Black,
                                                    modifier = Modifier.padding(top = 5.dp))
                                            }
                                            items(savedPluginRepositories, key = { it.id }) { repository ->
                                                Row(
                                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                                        .background(panelBg).border(1.dp, Color.White.copy(alpha = .07f), RoundedCornerShape(10.dp))
                                                        .padding(horizontal = 9.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        Text(repository.name, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                                        Text("${repository.platform} • ${repository.providerCount} kayıt • ${repository.format}", color = mutedText, fontSize = 7.sp)
                                                        Text(repository.address, color = mutedText, fontSize = 6.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    }
                                                    LiveAction("KOPYALA", Icons.Rounded.ContentCopy, mutedText) {
                                                        copyPluginRepositoryAddress(repository.address)
                                                    }
                                                    LiveAction("SİL", Icons.Rounded.Delete, Color(0xFFFF9292)) {
                                                        LiveTvPluginRepositories.remove(context, repository.id)
                                                        savedPluginRepositories = LiveTvPluginRepositories.read(context)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        when (readyCategory) {
                                            "Canlı TV" -> "HAZIR CANLI TV LİSTELERİ"
                                            "Filmler" -> "HAZIR FİLM KAYNAKLARI"
                                            "Diziler" -> "HAZIR DİZİ KAYNAKLARI"
                                            else -> "TÜM HAZIR KAYNAKLAR"
                                        },
                                        color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black
                                    )
                                    Spacer(Modifier.weight(1f))
                                    Text("${readyItems.size} sonuç", color = mutedText, fontSize = 8.sp)
                                }
                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(if (compact) 145.dp else 218.dp),
                                    modifier = Modifier.weight(1f).fillMaxWidth().focusRestorer(),
                                    contentPadding = PaddingValues(3.dp),
                                    verticalArrangement = Arrangement.spacedBy(9.dp),
                                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                                ) {
                                    gridItems(readyItems, key = { it.address }) { item ->
                                        val itemIcon = when {
                                            item.sourceType == "stremio" -> Icons.Rounded.Extension
                                            item.sourceType == "xtream" -> Icons.Rounded.Dns
                                            item.category == "Canlı TV" -> Icons.Rounded.LiveTv
                                            item.category == "Filmler" -> Icons.Rounded.Movie
                                            item.category == "Diziler" -> Icons.Rounded.VideoLibrary
                                            else -> Icons.Rounded.PlaylistPlay
                                        }
                                        val cardBringIntoView = remember { BringIntoViewRequester() }
                                        FocusBox(
                                            Modifier.fillMaxWidth().heightIn(min = if (compact) 94.dp else 104.dp)
                                                .bringIntoViewRequester(cardBringIntoView)
                                                .onFocusChanged { state ->
                                                    if (state.isFocused) pluginRepoScope.launch {
                                                        delay(70)
                                                        runCatching { cardBringIntoView.bringIntoView() }
                                                    }
                                                }
                                                .then(if (item == readyItems.firstOrNull()) Modifier.focusRequester(sourcePickerFirstFocus) else Modifier),
                                            RoundedCornerShape(14.dp),
                                            onClick = {
                                                val existing = sources.firstOrNull {
                                                    it.type == item.sourceType && it.address.trimEnd('/') == item.address.trimEnd('/') &&
                                                        it.username == item.username && it.password == item.password
                                                }
                                                val ready = existing ?: IptvSource(
                                                    id = java.util.UUID.randomUUID().toString(),
                                                    name = item.title,
                                                    type = item.sourceType,
                                                    address = item.address,
                                                    username = item.username,
                                                    password = item.password
                                                )
                                                if (existing == null) onCreateSource(ready)
                                                onSelectSource(ready.id)
                                                route = LiveRoute.SOURCES
                                                showReadySourcePicker = false
                                            }
                                        ) { focused ->
                                            Column(
                                                Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp))
                                                    .background(if (focused) accent.copy(alpha = .17f) else Color.White.copy(alpha = .045f))
                                                    .border(
                                                        if (focused) 2.dp else 1.dp,
                                                        if (focused) accent else Color.White.copy(alpha = .08f),
                                                        RoundedCornerShape(14.dp)
                                                    )
                                                    .padding(if (compact) 8.dp else 11.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                                    Box(Modifier.size(29.dp).clip(RoundedCornerShape(9.dp))
                                                        .background(accent.copy(alpha = .15f)), contentAlignment = Alignment.Center) {
                                                        Icon(itemIcon, null, tint = accent, modifier = Modifier.size(16.dp))
                                                    }
                                                    Spacer(Modifier.width(7.dp))
                                                    Text(item.protocol.uppercase(), color = accent, fontSize = 7.sp, fontWeight = FontWeight.Black)
                                                    Spacer(Modifier.weight(1f))
                                                    Box(Modifier.size(26.dp).clip(CircleShape)
                                                        .background(if (focused) Color.White else accent.copy(alpha = .16f)),
                                                        contentAlignment = Alignment.Center) {
                                                        Icon(Icons.Rounded.Add, null,
                                                            tint = if (focused) Color(0xFF111827) else accent,
                                                            modifier = Modifier.size(19.dp))
                                                    }
                                                }
                                                Text(item.title, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold,
                                                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                Text(item.description, color = mutedText, fontSize = 7.sp, maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis)
                                                Spacer(Modifier.weight(1f))
                                                Text("HAYALOS'A EKLE", color = if (focused) Color.White else accent,
                                                    fontSize = 7.sp, fontWeight = FontWeight.Black, letterSpacing = .5.sp)
                                            }
                                        }
                                    }
                                }
                            }
                            }
                        }

                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .background(panelBg).border(1.dp, Color.White.copy(alpha = .07f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("KENDİ KAYNAĞINI EKLE", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Black)
                                Spacer(Modifier.weight(1f))
                                Text("URL, hesap veya cihaz dosyası", color = mutedText, fontSize = 7.sp)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                SourceTypeCard("M3U / M3U8", "URL veya liste", Icons.Rounded.PlaylistPlay, accent, Modifier.weight(1f)) {
                                    sourceKind = "m3u"; sourceTitle = ""; sourceUrl = ""; editingSource = null
                                    showReadySourcePicker = false; showSourceWizard = true
                                }
                                SourceTypeCard("XTREAM", "Sunucu + hesap", Icons.Rounded.Dns, accent, Modifier.weight(1f)) {
                                    sourceKind = "xtream"; sourceTitle = ""; sourceUrl = ""; editingSource = null
                                    showReadySourcePicker = false; showSourceWizard = true
                                }
                                SourceTypeCard("STREMIO", "Manifest adresi", Icons.Rounded.Extension, accent, Modifier.weight(1f)) {
                                    sourceKind = "stremio"; sourceTitle = ""; sourceUrl = ""; editingSource = null
                                    showReadySourcePicker = false; showSourceWizard = true
                                }
                                SourceTypeCard("JSON", "Katalog / API", Icons.Rounded.Code, accent, Modifier.weight(1f)) {
                                    sourceKind = "json"; sourceTitle = ""; sourceUrl = ""; editingSource = null
                                    showReadySourcePicker = false; showSourceWizard = true
                                }
                                SourceTypeCard("DOSYA", "M3U / JSON", Icons.Rounded.FolderOpen, accent, Modifier.weight(1f)) {
                                    showReadySourcePicker = false
                                    sourceFilePicker.launch(arrayOf("*/*"))
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                SourceTypeCard("STALKER / MAG", "Portal + MAC", Icons.Rounded.Tv, accent, Modifier.weight(1f)) {
                                    sourceKind = "stalker"; sourceTitle = ""; sourceUrl = ""; sourceUser = "00:1A:79:00:00:00"; sourcePass = ""; editingSource = null
                                    showReadySourcePicker = false; showSourceWizard = true
                                }
                                SourceTypeCard("ENIGMA2", "Bouquet URL", Icons.Rounded.Storage, accent, Modifier.weight(1f)) {
                                    sourceKind = "enigma2"; sourceTitle = ""; sourceUrl = ""; sourceUser = ""; sourcePass = ""; editingSource = null
                                    showReadySourcePicker = false; showSourceWizard = true
                                }
                                SourceTypeCard("TVHEADEND", "Sunucu URL", Icons.Rounded.Dns, accent, Modifier.weight(1f)) {
                                    sourceKind = "tvheadend"; sourceTitle = ""; sourceUrl = ""; sourceUser = ""; sourcePass = ""; editingSource = null
                                    showReadySourcePicker = false; showSourceWizard = true
                                }
                            }
                        }
                        Text(
                            "M3U, Xtream, Stalker/MAG, Enigma2, TVHeadend, Stremio ve JSON kaynakları desteklenir. CloudStream/Nuvio eklenti depoları ise sağlayıcı motoru tamamlanana kadar yalnızca doğrulanıp kaydedilir.",
                            color = mutedText, fontSize = 7.sp, lineHeight = 10.sp
                        )
                    }
                }
            }
            if(showSourceWizard) {
                AlertDialog(
                    onDismissRequest = { showSourceWizard = false; editingSource = null; sourceError = "" },
                    containerColor = themeColor(Color(0xFF111C2A), LocalTheme.current),
                    title = { Text(if(editingSource == null) "Yeni yayın kaynağı" else "Kaynağı düzenle", color = Color.White, fontWeight = FontWeight.Bold) },
                    text = {
                        Column(
                            Modifier.heightIn(max = 500.dp).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Bağlantı türü", color = Color(0xFFB7C5D5), fontSize = 11.sp)
                            LazyRow(Modifier.focusRestorer().focusGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf("m3u" to "M3U / M3U8", "xtream" to "Xtream", "stalker" to "Stalker / MAG", "enigma2" to "Enigma2", "tvheadend" to "TVHeadend", "json" to "JSON", "stremio" to "Stremio", "url" to "Tekil URL")) { pair ->
                                    LiveAction((if (sourceKind == pair.first) "✓ " else "") + pair.second, null, accent) { sourceKind = pair.first }
                                }
                            }
                            OutlinedTextField(sourceTitle, { sourceTitle = it }, label = { Text("Kaynak adı") }, singleLine = true)
                            OutlinedTextField(sourceUrl, { sourceUrl = it }, label = { Text(when(sourceKind) {
                                "xtream", "tvheadend" -> "Sunucu adresi"
                                "stalker" -> "Stalker portal adresi"
                                "enigma2" -> "Enigma2 bouquet / OpenWebif adresi"
                                "stremio" -> "manifest.json adresi"
                                "url" -> "Yayın adresi (HLS / DASH / MP4)"
                                "json" -> "JSON / Raw URL"
                                else -> "M3U / M3U8 / Raw URL"
                            }) }, singleLine = true)
                            if(sourceKind in setOf("xtream", "stalker", "tvheadend", "enigma2")) {
                                OutlinedTextField(sourceUser, { sourceUser = it }, label = { Text(if (sourceKind == "stalker") "Cihaz MAC adresi" else "Kullanıcı adı (isteğe bağlı)") }, singleLine = true)
                                if (sourceKind != "stalker") OutlinedTextField(sourcePass, { sourcePass = it }, label = { Text("Şifre (isteğe bağlı)") }, singleLine = true,
                                    visualTransformation = PasswordVisualTransformation())
                            }
                            OutlinedTextField(sourceEpg, { sourceEpg = it }, label = { Text("EPG / XMLTV adresi (isteğe bağlı)") }, singleLine = true)
                            OutlinedTextField(sourceUserAgent, { sourceUserAgent = it }, label = { Text("User-Agent (isteğe bağlı)") }, singleLine = true)
                            OutlinedTextField(sourceReferer, { sourceReferer = it }, label = { Text("Referer (isteğe bağlı)") }, singleLine = true)
                            OutlinedTextField(sourceHeaders, { sourceHeaders = it }, label = { Text("Ek HTTP başlıkları (Her satıra bir başlık)") }, minLines = 2, maxLines = 3)
                            OutlinedTextField(sourceTimeout, { sourceTimeout = it.filter(Char::isDigit).take(2) }, label = { Text("Bağlantı zaman aşımı (saniye)") }, singleLine = true)
                            if(sourceError.isNotBlank()) Text(sourceError, color = Color(0xFFFF9696), fontSize = 10.sp)
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            val address = sourceUrl.trim()
                            val validUrl = address.startsWith("http://", true) || address.startsWith("https://", true)
                            when {
                                address.isBlank() || !validUrl -> sourceError = "Geçerli bir http:// veya https:// adresi gir."
                                sourceKind == "xtream" && (sourceUser.isBlank() || sourcePass.isBlank()) -> sourceError = "Xtream kullanıcı adı ve şifresi gerekli."
                                sourceKind == "stalker" && !Regex("^[0-9A-Fa-f]{2}(:[0-9A-Fa-f]{2}){5}$").matches(sourceUser.trim()) -> sourceError = "Stalker için MAC adresi AA:BB:CC:DD:EE:FF biçiminde olmalı."
                                sourceKind == "stremio" && !address.substringBefore('?').endsWith("/manifest.json", true) -> sourceError = "Stremio adresi manifest.json ile bitmeli."
                                sourceEpg.isNotBlank() && !(sourceEpg.startsWith("http://", true) || sourceEpg.startsWith("https://", true)) -> sourceError = "EPG adresi http:// veya https:// ile başlamalı."
                                else -> {
                                    val cleanAddress = if(sourceKind == "xtream") {
                                        val uri = runCatching { android.net.Uri.parse(address) }.getOrNull()
                                        if(uri != null && uri.host != null) {
                                            val path = uri.path.orEmpty().removeSuffix("/player_api.php").removeSuffix("/get.php").trimEnd('/')
                                            android.net.Uri.Builder().scheme(uri.scheme).encodedAuthority(uri.encodedAuthority).encodedPath(path).build().toString().trimEnd('/')
                                        } else address.trimEnd('/')
                                    } else address
                                    val previous = editingSource
                                    val updated = IptvSource(
                                        id = previous?.id ?: java.util.UUID.randomUUID().toString(),
                                        name = sourceTitle.trim().ifBlank { sourceKind.uppercase() + " kaynağı" },
                                        type = sourceKind, address = cleanAddress,
                                        username = sourceUser.trim(), password = sourcePass,
                                        epgUrl = sourceEpg.trim(),
                                        userAgent = sourceUserAgent.trim(),
                                        referer = sourceReferer.trim(),
                                        customHeaders = sourceHeaders.trim(),
                                        timeoutSeconds = (sourceTimeout.toIntOrNull() ?: 20).coerceIn(5, 60)
                                    )
                                    if(previous == null) onCreateSource(updated) else onUpdateSource(updated)
                                    editingSource = null
                                    sourceTitle = ""; sourceUrl = ""; sourceUser = ""; sourcePass = ""; sourceEpg = ""; sourceUserAgent = ""; sourceReferer = ""; sourceHeaders = ""; sourceTimeout = "20"; sourceError = ""
                                    showSourceWizard = false
                                }
                            }
                        }) { Text(if (editingSource == null) "Kaynağı ekle" else "Değişiklikleri kaydet", color = accent) }
                    },
                    dismissButton = { TextButton(onClick = { showSourceWizard = false }) { Text("Vazgeç", color = Color.White) } }
                )
            }
        }



@Composable
private fun SourceTypeCard(
    title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color, modifier: Modifier = Modifier, onClick: () -> Unit
) {
    FocusBox(modifier, RoundedCornerShape(12.dp), onClick = onClick) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(19.dp))
            Text(title, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Black, maxLines = 1)
            Text(subtitle, color = Color(0xFF9EADC2), fontSize = 7.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun CatalogSourceCard(
    title: String, subtitle: String, detail: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector, accent: Color,
    modifier: Modifier = Modifier, onClick: () -> Unit
) {
    FocusBox(modifier, RoundedCornerShape(12.dp), onClick = onClick) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(title, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Black, maxLines = 1)
            }
            Text(subtitle, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(detail, color = Color(0xFF9EADC2), fontSize = 7.sp, maxLines = 2)
            Text("İNCELE  •  EKLE", color = accent, fontSize = 7.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun DestinationCard(
    title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color, modifier: Modifier = Modifier, onClick: () -> Unit
) {
    FocusBox(modifier, RoundedCornerShape(10.dp), onClick = onClick) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(17.dp))
            Column {
                Text(title, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Black)
                Text(subtitle, color = Color(0xFF9EADC2), fontSize = 7.sp)
            }
        }
    }
}

private fun localizedLiveCategory(raw: String): Pair<String, String?> {
    val key = raw.trim().lowercase()
    val countries = mapOf(
        "tr" to ("Türkiye" to "🇹🇷"), "turkey" to ("Türkiye" to "🇹🇷"), "türkiye" to ("Türkiye" to "🇹🇷"),
        "us" to ("ABD" to "🇺🇸"), "usa" to ("ABD" to "🇺🇸"), "united states" to ("ABD" to "🇺🇸"),
        "gb" to ("Birleşik Krallık" to "🇬🇧"), "uk" to ("Birleşik Krallık" to "🇬🇧"), "united kingdom" to ("Birleşik Krallık" to "🇬🇧"),
        "de" to ("Almanya" to "🇩🇪"), "germany" to ("Almanya" to "🇩🇪"),
        "fr" to ("Fransa" to "🇫🇷"), "france" to ("Fransa" to "🇫🇷"),
        "it" to ("İtalya" to "🇮🇹"), "italy" to ("İtalya" to "🇮🇹"),
        "es" to ("İspanya" to "🇪🇸"), "spain" to ("İspanya" to "🇪🇸"),
        "ru" to ("Rusya" to "🇷🇺"), "russia" to ("Rusya" to "🇷🇺"),
        "nl" to ("Hollanda" to "🇳🇱"), "netherlands" to ("Hollanda" to "🇳🇱"),
        "gr" to ("Yunanistan" to "🇬🇷"), "greece" to ("Yunanistan" to "🇬🇷"),
        "az" to ("Azerbaycan" to "🇦🇿"), "azerbaijan" to ("Azerbaycan" to "🇦🇿"),
        "jp" to ("Japonya" to "🇯🇵"), "japan" to ("Japonya" to "🇯🇵"),
        "kr" to ("Güney Kore" to "🇰🇷"), "south korea" to ("Güney Kore" to "🇰🇷"),
        "cn" to ("Çin" to "🇨🇳"), "china" to ("Çin" to "🇨🇳"),
        "br" to ("Brezilya" to "🇧🇷"), "brazil" to ("Brezilya" to "🇧🇷"),
        "ca" to ("Kanada" to "🇨🇦"), "canada" to ("Kanada" to "🇨🇦"),
        "au" to ("Avustralya" to "🇦🇺"), "australia" to ("Avustralya" to "🇦🇺"),
        "in" to ("Hindistan" to "🇮🇳"), "india" to ("Hindistan" to "🇮🇳"),
        "pk" to ("Pakistan" to "🇵🇰"), "pakistan" to ("Pakistan" to "🇵🇰"),
        "ua" to ("Ukrayna" to "🇺🇦"), "ukraine" to ("Ukrayna" to "🇺🇦"),
        "pt" to ("Portekiz" to "🇵🇹"), "portugal" to ("Portekiz" to "🇵🇹")
    )
    countries[key]?.let { return it }
    val categories = mapOf(
        "news" to "Haber", "sports" to "Spor", "sport" to "Spor", "movies" to "Filmler",
        "movie" to "Filmler", "series" to "Diziler", "kids" to "Çocuk", "children" to "Çocuk",
        "documentary" to "Belgesel", "documentaries" to "Belgesel", "music" to "Müzik",
        "entertainment" to "Eğlence", "education" to "Eğitim", "general" to "Genel",
        "lifestyle" to "Yaşam", "travel" to "Gezi", "business" to "İş Dünyası",
        "weather" to "Hava Durumu", "classic" to "Klasik", "animation" to "Animasyon",
        "comedy" to "Komedi", "drama" to "Dram", "action" to "Aksiyon",
        "thriller" to "Gerilim", "romance" to "Romantik", "horror" to "Korku",
        "religious" to "Dini", "science" to "Bilim", "family" to "Aile"
    )
    categories[key]?.let { return it to null }
    val flagCode = Regex("(?i)\\b([a-z]{2})\\b").find(key)?.groupValues?.get(1)
    if (flagCode != null && countries[flagCode] != null) return countries.getValue(flagCode)
    val title = raw.replace('_', ' ').replace('-', ' ').trim()
        .replace(Regex("\\s+"), " ")
    return title to null
}

@Composable private fun LiveTopTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    compact: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    FocusBox(
        modifier = Modifier.height(if (compact) 38.dp else 42.dp),
        shape = RoundedCornerShape(12.dp),
        selected = selected,
        onClick = onClick
    ) { focused ->
        Row(
            Modifier.padding(horizontal = if (compact) 7.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, null, tint = if (focused || selected) accent else Color(0xFFB1BED0), modifier = Modifier.size(15.dp))
            if (!compact) Text(label, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable private fun LiveCategoryItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    compact: Boolean,
    accent: Color,
    flag: String? = null,
    onClick: () -> Unit
) {
    FocusBox(
        modifier = Modifier.fillMaxWidth().height(if (compact) 43.dp else 39.dp),
        shape = RoundedCornerShape(10.dp),
        selected = selected,
        onClick = onClick
    ) { focused ->
        Row(
            Modifier.fillMaxSize().padding(horizontal = if (compact) 0.dp else 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (compact) Arrangement.Center else Arrangement.spacedBy(9.dp)
        ) {
            if (flag != null) Text(flag, fontSize = 14.sp)
            else Icon(icon, null, tint = if (selected || focused) accent else Color(0xFF9EADC2), modifier = Modifier.size(17.dp))
            if (!compact) Text(
                label, color = if (selected || focused) Color.White else Color(0xFFB7C4D5),
                fontSize = 9.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable private fun LiveNav(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    compact: Boolean,
    accent: Color,
    focusRequester: FocusRequester? = null,
    onClick: () -> Unit
) {
    val requestModifier = focusRequester?.let { Modifier.focusRequester(it) } ?: Modifier
    FocusBox(
        modifier = requestModifier.fillMaxWidth().height(45.dp),
        shape = RoundedCornerShape(11.dp),
        selected = selected,
        onClick = onClick
    ) { focused ->
        Row(
            Modifier.fillMaxSize().padding(horizontal = if (compact) 0.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (compact) Arrangement.Center else Arrangement.Start
        ) {
            Icon(icon, null, tint = if (selected || focused) accent else Color(0xFF9BAABD), modifier = Modifier.size(19.dp))
            if (!compact) { Spacer(Modifier.width(9.dp)); Text(label, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable private fun LiveAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector?, accent: Color, onClick: () -> Unit) {
    FocusBox(
        modifier = Modifier.height(36.dp),
        shape = RoundedCornerShape(9.dp),
        onClick = onClick
    ) { focused ->
        Row(
            Modifier.padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (icon != null) Icon(icon, null, tint = if (focused) accent else accent.copy(alpha = .9f), modifier = Modifier.size(14.dp))
            Text(label, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable private fun LiveChip(label: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    FocusBox(
        modifier = Modifier,
        shape = CircleShape,
        selected = selected,
        onClick = onClick
    ) {
        Box(Modifier.padding(horizontal = 12.dp, vertical = 7.dp)) {
            Text(label, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable private fun LiveEmpty(title: String, message: String, action: String?, onAction: () -> Unit) {
    Column(Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)).background(themeColor(Color(0xFF111C2A), LocalTheme.current)).padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(Icons.Rounded.LiveTv, null, tint = Color(0xFF64D9C7), modifier = Modifier.size(40.dp))
        Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Text(message, color = Color(0xFF91A2B8), fontSize = 10.sp)
        if(action != null) LiveAction(action, Icons.Rounded.Add, Color(0xFF64D9C7), onAction)
    }
}
