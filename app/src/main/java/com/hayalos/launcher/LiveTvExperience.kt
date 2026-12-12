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
import androidx.compose.ui.focus.focusRequester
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
import coil.compose.AsyncImage
import kotlinx.coroutines.delay

private enum class LiveRoute(val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    HOME("Ana panel", Icons.Rounded.Home), LIVE("Kanallar", Icons.Rounded.LiveTv), GUIDE("TV Rehberi", Icons.Rounded.Tv),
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
    var sourceFilter by remember { mutableStateOf("Tümü") }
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
    val accent = LocalTheme.current.hues.a
    val context = LocalContext.current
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
                LiveRoute.LIVE, LiveRoute.GUIDE -> e.kind == "live"
                LiveRoute.MOVIES -> e.kind == "movie"
                LiveRoute.SERIES -> e.kind == "series"
                LiveRoute.FAVORITES -> IptvVault.isFavorite(favorites, e.id, e.sourceId)
                else -> true
            }
            kind && (search.isBlank() || e.name.contains(search, true) || e.group.contains(search, true)) &&
                (group == "Tümü" || e.group.equals(group, true)) &&
                (sourceFilter == "Tümü" || e.sourceId == sourceFilter)
        }
        if (sortAscending) filtered.sortedBy { it.name.lowercase() } else filtered.sortedByDescending { it.name.lowercase() }
    }
    val groups = remember(entries, route) {
        listOf("Tümü") + entries.filter { e ->
            when(route) {
                LiveRoute.LIVE, LiveRoute.GUIDE -> e.kind == "live"
                LiveRoute.MOVIES -> e.kind == "movie"
                LiveRoute.SERIES -> e.kind == "series"
                else -> false
            }
        }.map { it.group.ifBlank { "Diğer" } }.distinct().sorted()
    }


    val topRoutes = listOf(LiveRoute.HOME, LiveRoute.LIVE, LiveRoute.MOVIES, LiveRoute.SERIES, LiveRoute.FAVORITES, LiveRoute.SETTINGS)
    val routeKind = when(route) {
        LiveRoute.LIVE, LiveRoute.GUIDE -> "live"
        LiveRoute.MOVIES -> "movie"
        LiveRoute.SERIES -> "series"
        else -> ""
    }
    val categoryGroups = remember(groups, route) { groups.filter { it != "Tümü" } }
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

            if (route == LiveRoute.LIVE || route == LiveRoute.MOVIES || route == LiveRoute.SERIES || route == LiveRoute.FAVORITES) {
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
                                Text("${sources.size} kaynak • ${entries.count { it.kind == "live" }} kanal • ${entries.count { it.kind == "movie" }} film • ${entries.count { it.kind == "series" }} dizi",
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
                                val homeChannels = entries.filter { it.kind == "live" }.take(8)
                                if (homeChannels.isEmpty()) {
                                    LiveEmpty("Henüz kanal yok", "Hazır açık yayın listelerinden birini ekleyerek başlayabilirsin.", "KAYNAK EKLE") {
                                        route = LiveRoute.SOURCES; showReadySourcePicker = true
                                    }
                                } else {
                                    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        items(homeChannels, key = { it.sourceId + "|" + it.id }) { item ->
                                            FocusBox(Modifier.fillMaxWidth().height(48.dp), RoundedCornerShape(9.dp), onClick = { onPlay(item) }) { focused ->
                                                Row(Modifier.fillMaxSize().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Icon(Icons.Rounded.LiveTv, null, tint = if (focused) accent else mutedText, modifier = Modifier.size(17.dp))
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
                                LiveAction("HAZIR KAYNAK KATALOĞU", Icons.Rounded.Public, accent) {
                                    route = LiveRoute.SOURCES; showReadySourcePicker = true
                                }
                            }
                        }
                    }
                }

                LiveRoute.SOURCES -> {
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                                .background(Brush.horizontalGradient(listOf(themeColor(Color(0xFF1C3554), LocalTheme.current), panelBg)))
                                .border(1.dp, accent.copy(alpha = .35f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("KAYNAK MERKEZİ", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                                Text("Yayınlarını ekle, düzenle ve içerik türüne göre yönet", color = mutedText, fontSize = 9.sp)
                                if (sourceTestMessage.isNotBlank()) Text(sourceTestMessage, color = accent, fontSize = 9.sp, maxLines = 1)
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("${sources.size} KAYNAK BAĞLI", color = Color(0xFF8FE5CE), fontSize = 9.sp, fontWeight = FontWeight.Black)
                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    LiveAction("HAZIR EKLE", Icons.Rounded.Bolt, accent) { showReadySourcePicker = true }
                                    LiveAction("YENİ KAYNAK", Icons.Rounded.Add, accent) { showSourceWizard = true }
                                }
                            }
                        }

                        Text("KAYNAK TÜRÜ SEÇ", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = .8.sp)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SourceTypeCard("M3U / M3U8", "Dosya veya bağlantı", Icons.Rounded.PlaylistPlay, accent, Modifier.weight(1f)) {
                                sourceKind = "m3u"; sourceTitle = ""; sourceUrl = ""; editingSource = null; showSourceWizard = true
                            }
                            SourceTypeCard("XTREAM CODES", "Sunucu + hesap", Icons.Rounded.Dns, accent, Modifier.weight(1f)) {
                                sourceKind = "xtream"; sourceTitle = ""; sourceUrl = ""; editingSource = null; showSourceWizard = true
                            }
                            SourceTypeCard("JSON", "Katalog / API", Icons.Rounded.Code, accent, Modifier.weight(1f)) {
                                sourceKind = "json"; sourceTitle = ""; sourceUrl = ""; editingSource = null; showSourceWizard = true
                            }
                            SourceTypeCard("TEKİL YAYIN URL", "HLS / DASH / MP4", Icons.Rounded.Link, accent, Modifier.weight(1f)) {
                                sourceKind = "url"; sourceTitle = ""; sourceUrl = ""; editingSource = null; showSourceWizard = true
                            }
                        }

                        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(
                                Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(15.dp))
                                    .background(panelBg).border(1.dp, Color.White.copy(alpha = .07f), RoundedCornerShape(15.dp))
                                    .padding(11.dp).verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text("HAZIR KAYNAK KATALOĞU", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black)
                                        Text("Açık yayın listeleri • GitHub ve GitLab depolarından içe aktar", color = mutedText, fontSize = 8.sp)
                                    }
                                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        listOf("Tümü", "Açık yayınlar", "M3U / M3U8", "Xtream", "Stremio", "Cloudstream", "Nuvio", "TiviMate", "GitHub", "GitLab", "JSON", "İş akışları").forEach { filter ->
                                            LiveChip(filter.uppercase(), catalogFilter == filter, accent) { catalogFilter = filter }
                                        }
                                    }
                                }
                                if (catalogFilter in setOf("Tümü", "GitHub", "Açık yayınlar")) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CatalogSourceCard(
                                            "IPTV-ORG", "Dünya kanalları", "Açık yayın listesi • M3U",
                                            Icons.Rounded.Public, accent, Modifier.weight(1f)
                                        ) {
                                            val ready = IptvSource(
                                                id = java.util.UUID.randomUUID().toString(),
                                                name = "IPTV-ORG • Dünya",
                                                type = "m3u",
                                                address = "https://iptv-org.github.io/iptv/index.m3u"
                                            )
                                            onCreateSource(ready); onSelectSource(ready.id); route = LiveRoute.SOURCES
                                        }
                                        CatalogSourceCard(
                                            "IPTV-ORG TÜRKİYE", "Türkiye kanalları", "Ülke listesi • M3U",
                                            Icons.Rounded.LiveTv, accent, Modifier.weight(1f)
                                        ) {
                                            val ready = IptvSource(
                                                id = java.util.UUID.randomUUID().toString(),
                                                name = "IPTV-ORG • Türkiye",
                                                type = "m3u",
                                                address = "https://iptv-org.github.io/iptv/countries/tr.m3u"
                                            )
                                            onCreateSource(ready); onSelectSource(ready.id); route = LiveRoute.SOURCES
                                        }
                                    }
                                }
                                if (catalogFilter in setOf("Tümü", "GitHub", "GitLab")) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CatalogSourceCard(
                                            "GITHUB / GITLAB", "Depodan içe aktar", "Raw M3U, M3U8 veya JSON bağlantısı",
                                            Icons.Rounded.Code, accent, Modifier.weight(1f)
                                        ) {
                                            sourceKind = "m3u"; sourceTitle = "Depo listesi"; sourceUrl = ""
                                            editingSource = null; showSourceWizard = true
                                        }
                                        CatalogSourceCard(
                                            "YEREL DOSYA", "Cihazdan seç", ".m3u • .m3u8 • .json",
                                            Icons.Rounded.FolderOpen, accent, Modifier.weight(1f)
                                        ) { sourceFilePicker.launch(arrayOf("*/*")) }
                                    }
                                }

                                if (catalogFilter in setOf("Tümü", "GitHub", "GitLab", "Açık yayınlar")) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CatalogSourceCard(
                                            "ÜLKE LİSTELERİ", "Ülkeye göre kanallar", "iptv-org • index.country.m3u",
                                            Icons.Rounded.Flag, accent, Modifier.weight(1f)
                                        ) {
                                            val ready = IptvSource(java.util.UUID.randomUUID().toString(), "IPTV-ORG • Ülke listeleri", "m3u", "https://iptv-org.github.io/iptv/index.country.m3u")
                                            onCreateSource(ready); onSelectSource(ready.id); route = LiveRoute.SOURCES
                                        }
                                        CatalogSourceCard(
                                            "KATEGORİ LİSTELERİ", "Spor, haber, belgesel", "iptv-org • index.category.m3u",
                                            Icons.Rounded.Category, accent, Modifier.weight(1f)
                                        ) {
                                            val ready = IptvSource(java.util.UUID.randomUUID().toString(), "IPTV-ORG • Kategoriler", "m3u", "https://iptv-org.github.io/iptv/index.category.m3u")
                                            onCreateSource(ready); onSelectSource(ready.id); route = LiveRoute.SOURCES
                                        }
                                        CatalogSourceCard(
                                            "DİL LİSTELERİ", "Yayın diline göre", "iptv-org • index.language.m3u",
                                            Icons.Rounded.Language, accent, Modifier.weight(1f)
                                        ) {
                                            val ready = IptvSource(java.util.UUID.randomUUID().toString(), "IPTV-ORG • Diller", "m3u", "https://iptv-org.github.io/iptv/index.language.m3u")
                                            onCreateSource(ready); onSelectSource(ready.id); route = LiveRoute.SOURCES
                                        }
                                    }
                                }
                                if (catalogFilter in setOf("Tümü", "GitLab", "Açık yayınlar")) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CatalogSourceCard(
                                            "GITLAB • DÜNYA", "Açık kanal arşivi", "iptv-org GitLab aynası • M3U",
                                            Icons.Rounded.Cloud, accent, Modifier.weight(1f)
                                        ) {
                                            val ready = IptvSource(java.util.UUID.randomUUID().toString(), "IPTV-ORG GitLab • Dünya", "m3u", "https://iptv-org.gitlab.io/iptv/index.m3u")
                                            onCreateSource(ready); onSelectSource(ready.id); route = LiveRoute.SOURCES
                                        }
                                        CatalogSourceCard(
                                            "GITLAB • ÜLKELER", "Ülke bazlı yayınlar", "iptv-org GitLab aynası • M3U",
                                            Icons.Rounded.Public, accent, Modifier.weight(1f)
                                        ) {
                                            val ready = IptvSource(java.util.UUID.randomUUID().toString(), "IPTV-ORG GitLab • Ülkeler", "m3u", "https://iptv-org.gitlab.io/iptv/index.country.m3u")
                                            onCreateSource(ready); onSelectSource(ready.id); route = LiveRoute.SOURCES
                                        }
                                    }
                                }
                                if (catalogFilter in setOf("Tümü", "Açık yayınlar", "M3U / M3U8")) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CatalogSourceCard(
                                            "LEGAL FREE IPTV", "Ücretsiz ve açık yayınlar", "Canlı TV + açık lisanslı VOD • M3U",
                                            Icons.Rounded.Verified, accent, Modifier.weight(1f)
                                        ) {
                                            val ready = IptvSource(
                                                id = java.util.UUID.randomUUID().toString(),
                                                name = "Legal Free IPTV • Açık yayınlar",
                                                type = "m3u",
                                                address = "https://biskyt.github.io/legalFreeIPTVplaylist/playlist.m3u"
                                            )
                                            onCreateSource(ready); onSelectSource(ready.id); route = LiveRoute.SOURCES
                                        }
                                        CatalogSourceCard(
                                            "IPTV NEXUS • TÜRKİYE", "Kontrol edilen açık kanallar", "Ülke listesi • M3U",
                                            Icons.Rounded.Public, accent, Modifier.weight(1f)
                                        ) {
                                            val ready = IptvSource(
                                                id = java.util.UUID.randomUUID().toString(),
                                                name = "IPTV Nexus • Türkiye",
                                                type = "m3u",
                                                address = "https://dearbulut.github.io/iptv/playlists/country/tr.m3u"
                                            )
                                            onCreateSource(ready); onSelectSource(ready.id); route = LiveRoute.SOURCES
                                        }
                                    }
                                }
                                if (catalogFilter in setOf("Tümü", "Stremio")) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CatalogSourceCard(
                                            "STREMIO EKLENTİSİ", "Manifest adresi ekle", "manifest.json • katalog / meta / stream",
                                            Icons.Rounded.Extension, accent, Modifier.weight(1f)
                                        ) {
                                            sourceKind = "stremio"; sourceTitle = "Stremio eklentisi"; sourceUrl = ""
                                            editingSource = null; showSourceWizard = true
                                        }
                                        CatalogSourceCard(
                                            "STREMIO RESMİ KATALOĞU", "Eklenti dizinini incele", "Stremio tarafından yayımlanan eklenti listesi",
                                            Icons.Rounded.OpenInNew, accent, Modifier.weight(1f)
                                        ) {
                                            runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/Stremio/stremio-official-addons"))) }
                                        }
                                    }
                                }
                                if (catalogFilter in setOf("Tümü", "Cloudstream")) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CatalogSourceCard(
                                            "CLOUDSTREAM • RESMİ", "Eklenti deposunu aç", "repo.json • Cloudstream uzantıları; M3U değildir",
                                            Icons.Rounded.Extension, accent, Modifier.weight(1f)
                                        ) {
                                            runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://raw.githubusercontent.com/recloudstream/extensions/master/repo.json"))) }
                                        }
                                        CatalogSourceCard(
                                            "CLOUDSTREAM • KAYNAK KODU", "GitHub deposunu incele", "Sağlayıcı eklentileri ve derleme iş akışları",
                                            Icons.Rounded.Code, accent, Modifier.weight(1f)
                                        ) {
                                            runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/recloudstream/extensions"))) }
                                        }
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CatalogSourceCard(
                                            "CLOUDSTREAM • KISA KOD", "Resmî depoyu CloudStream'e ekle", "cspr • 0094 • repo.json",
                                            Icons.Rounded.Extension, accent, Modifier.weight(1f)
                                        ) {
                                            val deepLink = android.net.Uri.parse("cloudstreamrepo://raw.githubusercontent.com/recloudstream/extensions/master/repo.json")
                                            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, deepLink)
                                            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                            runCatching { context.startActivity(intent) }
                                        }
                                        CatalogSourceCard(
                                            "CLOUDSTREAM • İŞ AKIŞLARI", "Derleme ve yayın geçmişi", "Resmî uzantı deposu Actions",
                                            Icons.Rounded.AccountTree, accent, Modifier.weight(1f)
                                        ) {
                                            runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/recloudstream/extensions/actions"))) }
                                        }
                                    }
                                }
                                if (catalogFilter in setOf("Tümü", "Nuvio")) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CatalogSourceCard(
                                            "NUVIO • ANDROID TV", "Resmî açık kaynak deposu", "Nuvio kendi kaynak sistemini kullanır; bu Git deposu M3U değildir.",
                                            Icons.Rounded.Tv, accent, Modifier.weight(1f)
                                        ) {
                                            runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/NuvioMedia/NuvioTV"))) }
                                        }
                                        CatalogSourceCard(
                                            "NUVIO • KAYNAK MODELİ", "Kendi kaynaklarını yönet", "Desteklenen Stremio manifestleri Stremio türünde ayrıca eklenebilir.",
                                            Icons.Rounded.Source, accent, Modifier.weight(1f)
                                        ) {
                                            sourceKind = "stremio"; sourceTitle = "Stremio uyumlu kaynak"; sourceUrl = ""
                                            editingSource = null; showSourceWizard = true
                                        }
                                    }
                                }
                                if (catalogFilter in setOf("Tümü", "TiviMate")) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CatalogSourceCard(
                                            "TIVIMATE • M3U / M3U8", "Oynatma listesi ekle", "Kendi listen veya açık lisanslı ücretsiz liste",
                                            Icons.Rounded.PlaylistPlay, accent, Modifier.weight(1f)
                                        ) {
                                            sourceKind = "m3u"; sourceTitle = "TiviMate M3U listesi"; sourceUrl = ""
                                            editingSource = null; showSourceWizard = true
                                        }
                                        CatalogSourceCard(
                                            "TIVIMATE • XTREAM", "Kendi sağlayıcı hesabın", "Sunucu + kullanıcı adı + parola; hesap bilgisi paylaşılmaz.",
                                            Icons.Rounded.VpnKey, accent, Modifier.weight(1f)
                                        ) {
                                            sourceKind = "xtream"; sourceTitle = "TiviMate Xtream hesabı"; sourceUrl = ""
                                            editingSource = null; showSourceWizard = true
                                        }
                                    }
                                }
                                if (catalogFilter in setOf("Tümü", "GitHub", "GitLab", "JSON")) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CatalogSourceCard(
                                            "IPTV-ORG JSON STREAMS", "Hazır yayın verisi", "api/streams.json • başlık + yayın URL + kalite",
                                            Icons.Rounded.Code, accent, Modifier.weight(1f)
                                        ) {
                                            val ready = IptvSource(java.util.UUID.randomUUID().toString(), "IPTV-ORG • JSON Streams", "json", "https://iptv-org.github.io/api/streams.json")
                                            onCreateSource(ready); onSelectSource(ready.id); route = LiveRoute.SOURCES
                                        }
                                        CatalogSourceCard(
                                            "JSON KATALOG / API", "Kendi JSON adresini ekle", "name, title, url, stream_url, group alanları",
                                            Icons.Rounded.Code, accent, Modifier.weight(1f)
                                        ) {
                                            sourceKind = "json"; sourceTitle = "JSON katalog"; sourceUrl = ""
                                            editingSource = null; showSourceWizard = true
                                        }
                                    }
                                }
                                if (catalogFilter in setOf("Tümü", "İş akışları")) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CatalogSourceCard(
                                            "GITHUB • IPTV-ORG", "Kaynak ve otomasyon iş akışları", "Depo, liste üretimi ve CI geçmişi",
                                            Icons.Rounded.AccountTree, accent, Modifier.weight(1f)
                                        ) {
                                            runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/iptv-org/iptv/actions"))) }
                                        }
                                        CatalogSourceCard(
                                            "GITLAB • IPTV-ORG", "Depo ve pipeline geçmişi", "GitLab aynası • M3U üretim akışları",
                                            Icons.Rounded.AccountTree, accent, Modifier.weight(1f)
                                        ) {
                                            runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://gitlab.com/iptv-org/iptv/-/pipelines"))) }
                                        }
                                    }
                                }
                                if (catalogFilter in setOf("Tümü", "M3U / M3U8")) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CatalogSourceCard(
                                            "M3U / M3U8 LİNKİ", "Ağ üzerinden ekle", "HTTPS bağlantısı veya uzantısız playlist URL",
                                            Icons.Rounded.Link, accent, Modifier.weight(1f)
                                        ) {
                                            sourceKind = "m3u"; sourceTitle = "M3U / M3U8 listesi"; sourceUrl = ""
                                            editingSource = null; showSourceWizard = true
                                        }
                                        CatalogSourceCard(
                                            "M3U / M3U8 DOSYASI", "Cihazdan içe aktar", ".m3u veya .m3u8",
                                            Icons.Rounded.FolderOpen, accent, Modifier.weight(1f)
                                        ) { sourceFilePicker.launch(arrayOf("*/*")) }
                                    }
                                }
                                if (catalogFilter in setOf("Tümü", "Xtream")) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CatalogSourceCard(
                                            "XTREAM HESABI", "Kendi sağlayıcı bilgilerin", "Sunucu + kullanıcı adı + parola • özel hesap",
                                            Icons.Rounded.VpnKey, accent, Modifier.weight(1f)
                                        ) {
                                            sourceKind = "xtream"; sourceTitle = "Xtream hesabım"; sourceUrl = ""
                                            editingSource = null; showSourceWizard = true
                                        }
                                        CatalogSourceCard(
                                            "HAZIR M3U / M3U8", "URL veya dosyadan içe aktar", "GitHub, GitLab, web adresi veya yerel dosya",
                                            Icons.Rounded.PlaylistPlay, accent, Modifier.weight(1f)
                                        ) {
                                            sourceKind = "m3u"; sourceTitle = "M3U listesi"; sourceUrl = ""
                                            editingSource = null; showSourceWizard = true
                                        }
                                    }
                                }
                                Text("Kaynak türleri ayrı çalışır: M3U/M3U8 ve Xtream IPTV içindir; Stremio manifestleri katalog/eklenti protokolüdür; CloudStream repo.json yalnızca CloudStream'e aktarılır. Nuvio'nun kendi depo ve kaynak sistemi HayalOS'a otomatik içe aktarılmaz. Hazır Xtream hesapları veya izinsiz ücretli yayın bilgileri dağıtılmaz; yalnızca kendi hesabını ekle. Açık yayınlarda bağlantı ve bölge kısıtları değişebilir.",
                                    color = mutedText, fontSize = 8.sp)
                            }

                            Column(
                                Modifier.width(if (compact) 150.dp else 218.dp).fillMaxHeight()
                                    .clip(RoundedCornerShape(15.dp)).background(panelBg)
                                    .border(1.dp, Color.White.copy(alpha = .07f), RoundedCornerShape(15.dp)).padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Text("ETKİN KAYNAKLAR", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black)
                                Text("İzlemek istediğin kaynağı seç", color = mutedText, fontSize = 8.sp)
                                if (sources.isEmpty()) {
                                    Spacer(Modifier.height(12.dp))
                                    Icon(Icons.Rounded.Storage, null, tint = accent, modifier = Modifier.size(26.dp))
                                    Text("Henüz kaynak eklenmedi", color = mutedText, fontSize = 9.sp)
                                } else {
                                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(sources, key = { it.id }) { src ->
                                            var sourceFocused by remember(src.id) { mutableStateOf(false) }
                                            Column(
                                                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                                    .background(if (src.id == activeSourceId) accent.copy(alpha = .15f) else if (sourceFocused) accent.copy(alpha = .11f) else Color.White.copy(alpha = .035f))
                                                    .border(if (sourceFocused) 2.dp else 1.dp, if (sourceFocused || src.id == activeSourceId) accent else Color.White.copy(alpha = .07f), RoundedCornerShape(10.dp))
                                                    .clickable { onSelectSource(src.id) }
                                                    .onFocusChanged { sourceFocused = it.isFocused }
                                                    .focusable()
                                                    .padding(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Rounded.Storage, null, tint = if (src.id == activeSourceId) accent else mutedText, modifier = Modifier.size(13.dp))
                                                    Spacer(Modifier.width(5.dp))
                                                    Text(src.name, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                                Text("${src.type.uppercase()} • ${if (src.id == activeSourceId) "ETKİN" else "KULLANILABİLİR"}",
                                                    color = if (src.id == activeSourceId) accent else mutedText, fontSize = 7.sp)
                                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    LiveAction(if (sourceTestId == src.id) "KONTROL..." else "TEST", Icons.Rounded.WifiTethering, accent) { if (sourceTestId != src.id) onTestSource(src) }
                                                    LiveAction("DÜZENLE", Icons.Rounded.Edit, accent) {
                                                        editingSource=src; sourceKind=src.type; sourceTitle=src.name; sourceUrl=src.address
                                                        sourceUser=src.username; sourcePass=src.password; sourceEpg=src.epgUrl
                                                        sourceUserAgent=src.userAgent; sourceReferer=src.referer; sourceHeaders=src.customHeaders
                                                        sourceTimeout=src.timeoutSeconds.toString(); sourceError=""; showSourceWizard=true
                                                    }
                                                    LiveAction("SİL", Icons.Rounded.Delete, Color(0xFFFF9292)) { pendingDeleteSource=src }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DestinationCard("TV KANALLARI", "${entries.count { it.kind == "live" }} kanal", Icons.Rounded.LiveTv, accent, Modifier.weight(1f)) { route = LiveRoute.LIVE }
                            DestinationCard("FİLMLER", "${entries.count { it.kind == "movie" }} film", Icons.Rounded.Movie, accent, Modifier.weight(1f)) { route = LiveRoute.MOVIES }
                            DestinationCard("DİZİLER", "${entries.count { it.kind == "series" }} dizi", Icons.Rounded.VideoLibrary, accent, Modifier.weight(1f)) { route = LiveRoute.SERIES }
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
                                Text(when(route) { LiveRoute.LIVE -> "KANAL LİSTELERİ"; LiveRoute.MOVIES -> "FİLM LİSTELERİ"; LiveRoute.SERIES -> "DİZİ LİSTELERİ"; else -> "FAVORİLER" },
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
                        else if(route==LiveRoute.LIVE) {
                            LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                                items(visible,key={it.sourceId+"|"+it.id}) { item ->
                                    var channelFocused by remember(item.sourceId + "|" + item.id) { mutableStateOf(false) }
                                    val current = programs.firstOrNull { p ->
                                        (if(item.epgId.isNotBlank()) p.channelId.equals(item.epgId,true) else p.channelId.equals(item.name.trim(),true)) &&
                                            nowMillis>=p.startMillis && nowMillis<p.endMillis
                                    }
                                    val next = programs.filter { p ->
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
                                            if(item.logo.isNotBlank()) AsyncImage(item.logo,item.name,Modifier.fillMaxSize().padding(5.dp))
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
                                modifier=Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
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
                val readyItems = LiveTvReadyCatalog.items.filter {
                    readyCategory == "Tümü" || it.category == readyCategory
                }
                AlertDialog(
                    onDismissRequest = { showReadySourcePicker = false },
                    containerColor = themeColor(Color(0xFF111C2A), LocalTheme.current),
                    title = { Text("Hazır kaynak ve uygulama kataloğu", color = Color.White, fontWeight = FontWeight.Bold) },
                    text = {
                        Column(
                            Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "Açık M3U listeleri doğrudan HayalOS'a eklenir. Diğer uygulamaların kendi depo biçimleri harici uygulamada açılır; desteklenmeyen biçimler oynatılabilir kaynak gibi kaydedilmez.",
                                color = Color(0xFF9EADC2), fontSize = 9.sp
                            )
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                listOf("Tümü", "Canlı TV", "Film / Dizi", "Uygulama depoları").forEach { category ->
                                    LiveChip(category.uppercase(), readyCategory == category, accent) {
                                        readyCategory = category
                                    }
                                }
                            }
                            readyItems.forEach { item ->
                                FocusBox(
                                    Modifier.fillMaxWidth().heightIn(min = 58.dp),
                                    RoundedCornerShape(11.dp),
                                    onClick = {
                                        if (item.canImport) {
                                            val ready = IptvSource(
                                                id = java.util.UUID.randomUUID().toString(),
                                                name = item.title,
                                                type = item.sourceType,
                                                address = item.address
                                            )
                                            onCreateSource(ready)
                                            onSelectSource(ready.id)
                                            route = LiveRoute.SOURCES
                                            showReadySourcePicker = false
                                        } else {
                                            val intent = android.content.Intent(
                                                android.content.Intent.ACTION_VIEW,
                                                android.net.Uri.parse(item.externalUrl)
                                            ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                            runCatching { context.startActivity(intent) }
                                        }
                                    }
                                ) { focused ->
                                    Row(
                                        Modifier.fillMaxSize().clip(RoundedCornerShape(11.dp))
                                            .background(if (focused) accent.copy(alpha = .18f) else Color.White.copy(alpha = .045f))
                                            .border(1.dp, if (focused) accent else Color.White.copy(alpha = .08f), RoundedCornerShape(11.dp))
                                            .padding(horizontal = 11.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            if (item.canImport) Icons.Rounded.PlaylistAdd else Icons.Rounded.OpenInNew,
                                            null, tint = accent, modifier = Modifier.size(19.dp)
                                        )
                                        Spacer(Modifier.width(9.dp))
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(item.title, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            Text(item.description, color = Color(0xFF9EADC2), fontSize = 8.sp, maxLines = 2)
                                            Text(
                                                if (item.canImport) "HAYALOS'A EKLE • ${item.protocol}" else "DIŞ BAĞLANTI • ${item.protocol}",
                                                color = accent, fontSize = 7.sp, fontWeight = FontWeight.Black
                                            )
                                        }
                                        Icon(
                                            if (item.canImport) Icons.Rounded.AddCircle else Icons.Rounded.ChevronRight,
                                            null, tint = accent, modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showReadySourcePicker = false }) { Text("Kapat", color = accent) }
                    }
                )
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
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf("m3u" to "M3U / M3U8", "xtream" to "Xtream", "json" to "JSON", "stremio" to "Stremio", "url" to "Tekil URL")) { pair ->
                                    LiveAction((if (sourceKind == pair.first) "✓ " else "") + pair.second, null, accent) { sourceKind = pair.first }
                                }
                            }
                            OutlinedTextField(sourceTitle, { sourceTitle = it }, label = { Text("Kaynak adı") }, singleLine = true)
                            OutlinedTextField(sourceUrl, { sourceUrl = it }, label = { Text(if(sourceKind == "xtream") "Sunucu adresi" else if(sourceKind == "stremio") "manifest.json adresi" else if(sourceKind == "url") "Yayın adresi (HLS / DASH / MP4)" else if(sourceKind == "json") "JSON / Raw URL" else "M3U / M3U8 / Raw URL") }, singleLine = true)
                            if(sourceKind == "xtream") {
                                OutlinedTextField(sourceUser, { sourceUser = it }, label = { Text("Kullanıcı adı") }, singleLine = true)
                                OutlinedTextField(sourcePass, { sourcePass = it }, label = { Text("Şifre") }, singleLine = true,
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
