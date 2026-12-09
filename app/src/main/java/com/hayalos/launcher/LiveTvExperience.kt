package com.hayalos.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay

private enum class LiveRoute(val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    LIVE("Canlı TV", Icons.Rounded.LiveTv), GUIDE("TV Rehberi", Icons.Rounded.Tv),
    MOVIES("Filmler", Icons.Rounded.Movie), SERIES("Diziler", Icons.Rounded.VideoLibrary),
    FAVORITES("Favoriler", Icons.Rounded.Favorite), SOURCES("Kaynak Merkezi", Icons.Rounded.Storage),
    SETTINGS("Ayarlar", Icons.Rounded.Settings)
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
    var route by remember { mutableStateOf(if(settingsOnly) LiveRoute.SETTINGS else LiveRoute.LIVE) }
    var search by remember { mutableStateOf("") }
    var group by remember { mutableStateOf("Tümü") }
    var sourceFilter by remember { mutableStateOf("Tümü") }
    var sortAscending by remember { mutableStateOf(true) }
    var previewKey by remember { mutableStateOf("") }
    var showSourceWizard by remember { mutableStateOf(false) }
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
    val accent = LocalTheme.current.hues.a
    val context = LocalContext.current
    val sideNavFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(120)
        runCatching { sideNavFocusRequester.requestFocus() }
    }
    var autoPlay by remember { mutableStateOf(IptvPreferences.autoPlay(context)) }
    var autoNext by remember { mutableStateOf(IptvPreferences.autoNext(context)) }
    var autoReconnect by remember { mutableStateOf(IptvPreferences.autoReconnect(context)) }
    var fillScreen by remember { mutableStateOf(IptvPreferences.fillScreen(context)) }
    var hideAdult by remember { mutableStateOf(IptvPreferences.hideAdult(context)) }
    var zapInfo by remember { mutableStateOf(IptvPreferences.zapInfo(context)) }
    var bufferProfile by remember { mutableStateOf(IptvPreferences.bufferProfile(context)) }
    val compact = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 700
    val active = sources.firstOrNull { it.id == activeSourceId }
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

    Row(Modifier.fillMaxSize().background(Color(0xFF070B12))
        .background(Brush.horizontalGradient(listOf(Color(0xFF102034), Color(0xFF070B12))))
        .padding(if (compact) 8.dp else 18.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(Modifier.width(if (compact) 58.dp else 205.dp).fillMaxHeight()
            .clip(RoundedCornerShape(20.dp)).background(Color(0xFF101A28)).padding(9.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.fillMaxWidth().height(65.dp), contentAlignment = Alignment.Center) {
                if (compact) Icon(Icons.Rounded.LiveTv, null, tint = accent, modifier = Modifier.size(27.dp))
                else Column(Modifier.fillMaxWidth().padding(start = 8.dp)) {
                    Text("HAYAL", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                    Text("LIVE EXPERIENCE", color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                }
            }
            LiveRoute.entries.forEachIndexed { index, item ->
                LiveNav(item.title, item.icon, route == item, compact, accent,
                    focusRequester = if (index == 0) sideNavFocusRequester else null) {
                    route = item; search = ""; group = "Tümü"; sourceFilter = "Tümü"
                }
            }
            Spacer(Modifier.weight(1f))
            LiveNav("Ana sayfa", Icons.Rounded.ArrowBack, false, compact, accent, onClick = onBack)
        }
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth().height(58.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(route.title.uppercase(), color = Color.White, fontSize = if(compact) 17.sp else 23.sp,
                        fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                    Text(active?.name ?: "Yayın kütüphanen", color = Color(0xFF91A2B8), fontSize = 10.sp)
                }
                if(route != LiveRoute.SOURCES && route != LiveRoute.SETTINGS) {
                    OutlinedTextField(search, { search = it }, Modifier.width(if(compact) 145.dp else 250.dp).height(52.dp),
                        singleLine = true, placeholder = { Text("Ara...", fontSize = 11.sp) },
                        leadingIcon = { Icon(Icons.Rounded.Search, null, modifier = Modifier.size(17.dp)) })
                }
                LiveAction("Yenile", Icons.Rounded.Refresh, accent, onRefresh)
            }
            when(route) {
                LiveRoute.SOURCES -> {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("KAYNAK KÜTÜPHANESİ", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(sources.size.toString() + " bağlantı", color = Color(0xFF91A2B8), fontSize = 10.sp)
                            if(sourceTestMessage.isNotBlank()) Text(sourceTestMessage, color = if(sourceTestMessage.contains("başarılı", true)) Color(0xFF6FCDBB) else Color(0xFFFFB0A8), fontSize = 9.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        LiveAction("Kaynak ekle", Icons.Rounded.Add, accent) { showSourceWizard = true }
                    }
                    if(sources.isEmpty()) LiveEmpty("Kaynak bulunamadı", "M3U veya Xtream bağlantını ekleyerek yayın kütüphaneni oluştur.", "Kaynak ekle") { showSourceWizard = true }
                    else LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        items(sources, key = { it.id }) { src ->
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp))
                                .background(if(src.id == activeSourceId) Color(0xFF1B3044) else Color(0xFF111C2A))
                                .border(1.dp, if(src.id == activeSourceId) accent else Color.White.copy(alpha=.08f), RoundedCornerShape(15.dp))
                                .padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                Icon(Icons.Rounded.Storage, null, tint = accent, modifier = Modifier.size(25.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(src.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text(src.type.uppercase() + " • " + src.address, color = Color(0xFF91A2B8), fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                LiveAction(if(src.id == activeSourceId) "Etkin" else "Kullan", null, accent) { onSelectSource(src.id) }
                                LiveAction(if(sourceTestId == src.id) "Test ediliyor…" else "Bağlantıyı test et", null, accent) { onTestSource(src) }
                                LiveAction("Düzenle", null, accent) { editingSource = src; sourceKind = src.type; sourceTitle = src.name; sourceUrl = src.address; sourceUser = src.username; sourcePass = src.password; sourceEpg = src.epgUrl; sourceUserAgent = src.userAgent; sourceReferer = src.referer; sourceHeaders = src.customHeaders; sourceTimeout = src.timeoutSeconds.toString(); sourceError = ""; showSourceWizard = true }
                                LiveAction("Sil", null, Color(0xFFFF8989)) { pendingDeleteSource = src }
                            }
                        }
                    }
                }
                LiveRoute.SETTINGS -> Column(Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF111C2A)).padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("YAYIN SİSTEMİ", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text("Etkin kaynak: " + (active?.name ?: "Seçilmedi"), color = Color(0xFFB8C5D5), fontSize = 12.sp)
                    Text("OYNATMA DAVRANIŞI", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LiveAction("Otomatik oynat: " + if(autoPlay) "Açık" else "Kapalı", null, accent) { autoPlay = !autoPlay; IptvPreferences.setAutoPlay(context, autoPlay) }
                        LiveAction("Sonraki bölüm: " + if(autoNext) "Açık" else "Kapalı", null, accent) { autoNext = !autoNext; IptvPreferences.setAutoNext(context, autoNext) }
                        LiveAction("Otomatik bağlan: " + if(autoReconnect) "Açık" else "Kapalı", null, accent) { autoReconnect = !autoReconnect; IptvPreferences.setAutoReconnect(context, autoReconnect) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LiveAction("Ekrana sığdır: " + if(fillScreen) "Açık" else "Kapalı", null, accent) { fillScreen = !fillScreen; IptvPreferences.setFillScreen(context, fillScreen) }
                        LiveAction("Yetişkin içeriği gizle: " + if(hideAdult) "Açık" else "Kapalı", null, accent) { hideAdult = !hideAdult; IptvPreferences.setHideAdult(context, hideAdult) }
                        LiveAction("Kanal bilgisi: " + if(zapInfo) "Açık" else "Kapalı", null, accent) { zapInfo = !zapInfo; IptvPreferences.setZapInfo(context, zapInfo) }
                    }
                    Text("ARABELLEK PROFİLİ", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("fast" to "Hızlı", "balanced" to "Dengeli", "stable" to "Kararlı").forEach { item ->
                            LiveAction(item.second + if(bufferProfile == item.first) " ✓" else "", null, accent) {
                                bufferProfile = item.first; IptvPreferences.setBufferProfile(context, bufferProfile)
                            }
                        }
                    }
                    Text("Kaynak adresi, EPG bağlantısı, kullanıcı bilgileri ve istek başlıkları Kaynak Merkezi üzerinden yönetilir.",
                        color = Color(0xFF91A2B8), fontSize = 10.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LiveAction("Kaynak merkezi", Icons.Rounded.Storage, accent) { route = LiveRoute.SOURCES }
                        LiveAction("Yeni kaynak", Icons.Rounded.Add, accent) { showSourceWizard = true }
                    }
                }
                else -> {
                    if(selectedSeries != null) {
                        LiveSeriesDetail(
                            series = selectedSeries!!,
                            episodes = visible,
                            loading = loading,
                            accent = accent,
                            onBack = { selectedSeries = null },
                            onPlay = onPlay
                        )
                    } else if(route == LiveRoute.GUIDE) {
                        LiveGuideTimeline(
                            entries = visible,
                            programs = programs,
                            nowMillis = nowMillis,
                            accent = accent,
                            onPlay = onPlay
                        )
                    } else {
                    if(groups.size > 1 || sources.size > 1) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if(groups.size > 1) LazyRow(
                                modifier = Modifier.fillMaxWidth().focusGroup(),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                contentPadding = PaddingValues(end = 8.dp)
                            ) {
                                items(groups) { g -> LiveChip(g, group == g, accent) { group = g } }
                            }
                            if(sources.size > 1) LazyRow(
                                modifier = Modifier.fillMaxWidth().focusGroup(),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                contentPadding = PaddingValues(end = 8.dp)
                            ) {
                                item { LiveChip("Tüm kaynaklar", sourceFilter == "Tümü", accent) { sourceFilter = "Tümü" } }
                                items(sources, key = { it.id }) { src ->
                                    LiveChip(src.name, sourceFilter == src.id, accent) { sourceFilter = src.id }
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        LiveAction(if(sortAscending) "A → Z" else "Z → A", Icons.Rounded.SortByAlpha, accent) {
                            sortAscending = !sortAscending
                        }
                    }
                    if(loading) LiveEmpty("Kütüphane yükleniyor", "Kaynak içerikleri hazırlanıyor.", null, {})
                    else if(error.isNotBlank()) LiveEmpty("Bağlantı sorunu", error, "Yeniden dene", onRefresh)
                    else if(visible.isEmpty()) LiveEmpty(
                        if(route == LiveRoute.GUIDE) "EPG programı bulunamadı" else "İçerik bulunamadı",
                        if(route == LiveRoute.GUIDE) "Program akışını görüntülemek için EPG bağlantısı eklenmiş bir kaynak seç." else "Seçili kaynakta bu bölüm için içerik bulunamadı.",
                        if(sources.isEmpty()) "Kaynak ekle" else null) { showSourceWizard = true }
                    else Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1.1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(when(route) {
                                LiveRoute.LIVE -> "KANALLAR"
                                LiveRoute.GUIDE -> "YAYIN AKIŞI"
                                LiveRoute.MOVIES -> "FİLM KÜTÜPHANESİ"
                                LiveRoute.SERIES -> "DİZİ KÜTÜPHANESİ"
                                else -> "FAVORİLER"
                            }, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                items(visible, key = { it.sourceId + "|" + it.id }) { e ->
                                    val selected = previewKey == e.sourceId + "|" + e.id
                                    Row(Modifier.fillMaxWidth().height(if(compact) 58.dp else 68.dp)
                                        .onFocusChanged { if(it.isFocused) previewKey = e.sourceId + "|" + e.id }
                                        .clip(RoundedCornerShape(13.dp)).background(if(selected) Color(0xFF1A3045) else Color(0xFF111C2A))
                                        .border(if(selected) 2.dp else 1.dp, if(selected) accent else Color.White.copy(alpha=.06f), RoundedCornerShape(13.dp))
                                        .clickable {
                                            previewKey = e.sourceId + "|" + e.id
                                            if (e.kind == "live") selectedChannelDetail = e else onPlay(e)
                                        }.padding(9.dp), verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                        Box(Modifier.size(43.dp).clip(RoundedCornerShape(9.dp)).background(Color(0xFF08121D)), contentAlignment = Alignment.Center) {
                                            if(e.logo.isNotBlank()) AsyncImage(e.logo, e.name, Modifier.fillMaxSize().padding(4.dp))
                                            else Icon(if(e.kind == "live") Icons.Rounded.LiveTv else Icons.Rounded.Movie, null, tint = accent)
                                        }
                                        Column(Modifier.weight(1f)) {
                                            Text(e.name, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            val currentProgram = if(route == LiveRoute.GUIDE || route == LiveRoute.LIVE) programs.firstOrNull { p ->
                                                (if(e.epgId.isNotBlank()) p.channelId.equals(e.epgId, true) else p.channelId.equals(e.name.trim(), true)) &&
                                                    nowMillis >= p.startMillis && nowMillis < p.endMillis
                                            } else null
                                            val nextProgram = if(route == LiveRoute.GUIDE || route == LiveRoute.LIVE) programs.filter { p ->
                                                (if(e.epgId.isNotBlank()) p.channelId.equals(e.epgId, true) else p.channelId.equals(e.name.trim(), true)) &&
                                                    p.startMillis >= (currentProgram?.endMillis ?: nowMillis)
                                            }.minByOrNull { it.startMillis } else null
                                            Text(if(route == LiveRoute.GUIDE || route == LiveRoute.LIVE) currentProgram?.title ?: "Şu anda program bilgisi yok" else e.group.ifBlank { e.kind.uppercase() },
                                                color = Color(0xFF91A2B8), fontSize = 9.sp, maxLines = 1)
                                            if((route == LiveRoute.GUIDE || route == LiveRoute.LIVE) && nextProgram != null) Text("Sonraki: " + nextProgram.title,
                                                color = Color(0xFF6FCDBB), fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            if((route == LiveRoute.GUIDE || route == LiveRoute.LIVE) && currentProgram != null) {
                                                val progress = ((nowMillis - currentProgram.startMillis).toFloat() /
                                                    (currentProgram.endMillis - currentProgram.startMillis).coerceAtLeast(1L)).coerceIn(0f, 1f)
                                                Box(Modifier.fillMaxWidth().height(3.dp).clip(CircleShape).background(Color.White.copy(alpha=.12f))) {
                                                    Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(accent, CircleShape))
                                                }
                                            }
                                        }
                                        LiveAction(if(IptvVault.isFavorite(favorites, e.id, e.sourceId)) "★" else "☆", null, Color(0xFFFFD36F)) { onFavorite(e.id, e.sourceId) }
                                    }
                                }
                            }
                        }
                        if(!compact) {
                            val item = visible.firstOrNull { it.sourceId + "|" + it.id == previewKey } ?: visible.first()
                            Column(Modifier.weight(.9f).fillMaxHeight().clip(RoundedCornerShape(19.dp))
                                .background(Brush.verticalGradient(listOf(Color(0xFF20364C), Color(0xFF101A28))))
                                .padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(if(item.kind == "live") "ŞİMDİ YAYINDA" else "İÇERİK DETAYI", color = accent, fontSize = 9.sp, fontWeight = FontWeight.Black)
                                Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(13.dp)).background(Color(0xFF08121D)), contentAlignment = Alignment.Center) {
                                    if(item.logo.isNotBlank()) AsyncImage(item.logo, item.name, Modifier.fillMaxSize().padding(24.dp))
                                    else Icon(Icons.Rounded.LiveTv, null, tint = accent, modifier = Modifier.size(48.dp))
                                }
                                Text(item.name, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                                Text(item.description.ifBlank { item.group.ifBlank { "HayalOS yayın kütüphanesi" } }, color = Color(0xFFB0BDCC), fontSize = 10.sp, maxLines = 3)
                                if(item.kind == "live") {
                                    val itemKey = item.epgId.ifBlank { item.name.trim() }
                                    val nowProgram = programs.firstOrNull { it.channelId.equals(itemKey, true) && nowMillis >= it.startMillis && nowMillis < it.endMillis }
                                    val upcoming = programs.filter { it.channelId.equals(itemKey, true) && it.startMillis >= (nowProgram?.endMillis ?: nowMillis) }.minByOrNull { it.startMillis }
                                    Text("ŞU ANDA", color = accent, fontSize = 8.sp, fontWeight = FontWeight.Black)
                                    Text(nowProgram?.title ?: "Güncel yayın bilgisi yok", color = Color.White, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    if(nowProgram != null) {
                                        val progress = ((nowMillis-nowProgram.startMillis).toFloat() / (nowProgram.endMillis-nowProgram.startMillis).coerceAtLeast(1L)).coerceIn(0f,1f)
                                        Box(Modifier.fillMaxWidth().height(3.dp).clip(CircleShape).background(Color.White.copy(alpha=.12f))) {
                                            Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(accent, CircleShape))
                                        }
                                    }
                                    Text("SIRADAKİ: " + (upcoming?.title ?: "Program bilgisi yok"), color = Color(0xFF91A2B8),
                                        fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    LiveAction("Kanal bilgisi", Icons.Rounded.Info, accent) { selectedChannelDetail = item }
                                }
                                LiveAction(if(item.kind == "live") "Şimdi izle" else if(item.kind == "series") "Dizi detayları" else "Oynat",
                                    Icons.Rounded.PlayArrow, accent) {
                                    if(item.kind == "series" && item.seriesId.isNotBlank()) {
                                        selectedSeries = item
                                        onLoadEpisodes(item)
                                    } else onPlay(item)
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
                    containerColor = Color(0xFF111C2A),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.size(46.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF08121D)), contentAlignment = Alignment.Center) {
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
                    containerColor = Color(0xFF111C2A),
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
            if(showSourceWizard) {
                AlertDialog(
                    onDismissRequest = { showSourceWizard = false; editingSource = null; sourceError = "" },
                    containerColor = Color(0xFF111C2A),
                    title = { Text(if(editingSource == null) "Yeni yayın kaynağı" else "Kaynağı düzenle", color = Color.White, fontWeight = FontWeight.Bold) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Bağlantı türü", color = Color(0xFFB7C5D5), fontSize = 11.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("m3u" to "M3U", "xtream" to "Xtream", "json" to "JSON").forEach { pair ->
                                    LiveAction(pair.second, null, accent) { sourceKind = pair.first }
                                }
                            }
                            OutlinedTextField(sourceTitle, { sourceTitle = it }, label = { Text("Kaynak adı") }, singleLine = true)
                            OutlinedTextField(sourceUrl, { sourceUrl = it }, label = { Text(if(sourceKind == "xtream") "Sunucu adresi" else if(sourceKind == "stalker") "Portal adresi" else "M3U / JSON adresi") }, singleLine = true)
                            if(sourceKind == "xtream") {
                                OutlinedTextField(sourceUser, { sourceUser = it }, label = { Text("Kullanıcı adı") }, singleLine = true)
                                OutlinedTextField(sourcePass, { sourcePass = it }, label = { Text("Şifre") }, singleLine = true)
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
                                address.isBlank() || (!validUrl && sourceKind != "json") -> sourceError = "Geçerli bir http:// veya https:// adresi gir."
                                sourceKind == "xtream" && (sourceUser.isBlank() || sourcePass.isBlank()) -> sourceError = "Xtream kullanıcı adı ve şifresi gerekli."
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
                        }) { Text("Kaynağı ekle", color = accent) }
                    },
                    dismissButton = { TextButton(onClick = { showSourceWizard = false }) { Text("Vazgeç", color = Color.White) } }
                )
            }
        }
    }
}

@Composable private fun LiveNav(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, selected: Boolean, compact: Boolean, accent: Color, focusRequester: FocusRequester? = null, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Row(Modifier.then(focusRequester?.let { Modifier.focusRequester(it) } ?: Modifier)
        .fillMaxWidth().height(45.dp).onFocusChanged { focused = it.isFocused }
        .clip(RoundedCornerShape(11.dp)).background(if(selected || focused) Color(0xFF203A51) else Color.Transparent)
        .border(if(selected || focused) 1.dp else 0.dp, if(selected || focused) accent else Color.Transparent, RoundedCornerShape(11.dp))
        .clickable(onClick = onClick).padding(horizontal = if(compact) 0.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = if(compact) Arrangement.Center else Arrangement.Start) {
        Icon(icon, null, tint = if(selected || focused) accent else Color(0xFF9BAABD), modifier = Modifier.size(19.dp))
        if(!compact) { Spacer(Modifier.width(9.dp)); Text(label, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold) }
    }
}
@Composable private fun LiveAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector?, accent: Color, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Row(Modifier.height(36.dp).clip(RoundedCornerShape(9.dp)).background(if(focused) accent.copy(alpha=.2f) else Color.White.copy(alpha=.06f))
        .border(if(focused) 2.dp else 1.dp, if(focused) accent else Color.White.copy(alpha=.08f), RoundedCornerShape(9.dp))
        .onFocusChanged { focused = it.isFocused }.clickable(onClick = onClick).padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        if(icon != null) Icon(icon, null, tint = accent, modifier = Modifier.size(14.dp))
        Text(label, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
@Composable private fun LiveChip(label: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(Modifier.clip(CircleShape).background(if(selected || focused) accent.copy(alpha=.2f) else Color.White.copy(alpha=.05f))
        .border(1.dp, if(selected || focused) accent else Color.White.copy(alpha=.08f), CircleShape)
        .onFocusChanged { focused = it.isFocused }.clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 7.dp)) {
        Text(label, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
    }
}
@Composable private fun LiveEmpty(title: String, message: String, action: String?, onAction: () -> Unit) {
    Column(Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)).background(Color(0xFF111C2A)).padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(Icons.Rounded.LiveTv, null, tint = Color(0xFF64D9C7), modifier = Modifier.size(40.dp))
        Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Text(message, color = Color(0xFF91A2B8), fontSize = 10.sp)
        if(action != null) LiveAction(action, Icons.Rounded.Add, Color(0xFF64D9C7), onAction)
    }
}
