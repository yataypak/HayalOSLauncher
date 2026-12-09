package com.hayalos.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
    SETTINGS("Ayarlar", Icons.Rounded.Settings), BACKUPS("Yedekler", Icons.Rounded.Backup)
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


    val topRoutes = listOf(LiveRoute.LIVE, LiveRoute.MOVIES, LiveRoute.SERIES, LiveRoute.FAVORITES, LiveRoute.SOURCES, LiveRoute.BACKUPS)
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
        Column(Modifier.width(if(compact) 62.dp else 218.dp).fillMaxHeight()
            .clip(RoundedCornerShape(20.dp)).background(panelBg).padding(if(compact) 7.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(Modifier.fillMaxWidth().height(58.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center) {
                Icon(Icons.Rounded.LiveTv, null, tint=accent, modifier=Modifier.size(27.dp))
                if(!compact) {
                    Spacer(Modifier.width(9.dp))
                    Column {
                        Text("HAYALOS", color=Color.White, fontSize=17.sp, fontWeight=FontWeight.Black, letterSpacing=1.5.sp)
                        Text("CANLI TV", color=accent, fontSize=8.sp, fontWeight=FontWeight.Bold, letterSpacing=2.sp)
                    }
                }
            }
            Text(if(compact) "TÜR" else "ÜLKE / KATEGORİ", color=mutedText, fontSize=8.sp, fontWeight=FontWeight.Black, letterSpacing=1.sp)
            LiveCategoryItem("Tümü", Icons.Rounded.Apps, group=="Tümü", compact, accent) { group="Tümü" }
            if(route == LiveRoute.LIVE || route == LiveRoute.MOVIES || route == LiveRoute.SERIES || route == LiveRoute.FAVORITES) {
                LazyColumn(Modifier.weight(1f), verticalArrangement=Arrangement.spacedBy(5.dp)) {
                    items(categoryGroups) { category ->
                        val icon = when {
                            category.contains("spor",true) -> Icons.Rounded.SportsSoccer
                            category.contains("haber",true) -> Icons.Rounded.Newspaper
                            category.contains("belgesel",true) -> Icons.Rounded.Public
                            category.contains("çocuk",true) -> Icons.Rounded.ChildCare
                            category.contains("film",true) -> Icons.Rounded.Movie
                            category.contains("dizi",true) -> Icons.Rounded.VideoLibrary
                            category.contains("müzik",true) -> Icons.Rounded.MusicNote
                            else -> Icons.Rounded.Folder
                        }
                        LiveCategoryItem(category, icon, group==category, compact, accent) { group=category }
                    }
                }
            } else Spacer(Modifier.weight(1f))
            LiveCategoryItem("Ana sayfa", Icons.Rounded.ArrowBack, false, compact, accent, onClick=onBack)
        }

        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth().height(if(compact) 48.dp else 58.dp), verticalAlignment=Alignment.CenterVertically,
                horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                topRoutes.forEach { item ->
                    LiveTopTab(item.title.uppercase(), item.icon, route==item, compact, accent) {
                        route=item; search=""; group="Tümü"; sourceFilter="Tümü"; selectedSeries=null
                    }
                }
                Spacer(Modifier.weight(1f))
                if(route != LiveRoute.SOURCES && route != LiveRoute.SETTINGS && route != LiveRoute.BACKUPS) {
                    OutlinedTextField(search, { search=it }, Modifier.width(if(compact) 112.dp else 190.dp).height(48.dp),
                        singleLine=true, placeholder={ Text("Ara",fontSize=10.sp) },
                        leadingIcon={ Icon(Icons.Rounded.Search,null,modifier=Modifier.size(16.dp)) })
                }
                LiveAction("YENİLE", Icons.Rounded.Refresh, accent, onRefresh)
            }

            when(route) {
                LiveRoute.SOURCES -> {
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(panelBg).padding(15.dp),
                        verticalAlignment=Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("KAYNAK MERKEZİ", color=Color.White, fontSize=15.sp, fontWeight=FontWeight.Black)
                            Text("${sources.size} kayıtlı bağlantı • M3U / Xtream / JSON", color=mutedText, fontSize=9.sp)
                            if(sourceTestMessage.isNotBlank()) Text(sourceTestMessage, color=accent, fontSize=9.sp)
                        }
                        LiveAction("KAYNAK EKLE", Icons.Rounded.Add, accent) { showSourceWizard=true }
                    }
                    if(sources.isEmpty()) LiveEmpty("Henüz kaynak eklenmedi","M3U veya Xtream bağlantısı ekleyerek içerik kütüphaneni oluştur.","Kaynak ekle") { showSourceWizard=true }
                    else LazyColumn(verticalArrangement=Arrangement.spacedBy(9.dp)) {
                        items(sources,key={it.id}) { src ->
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp))
                                .background(if(src.id==activeSourceId) themeColor(Color(0xFF1C3049), LocalTheme.current) else panelBg)
                                .border(1.dp,if(src.id==activeSourceId) accent else Color.White.copy(alpha=.07f),RoundedCornerShape(15.dp))
                                .padding(13.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Rounded.Storage,null,tint=accent,modifier=Modifier.size(27.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(src.name,color=Color.White,fontSize=12.sp,fontWeight=FontWeight.Bold)
                                    Text("${src.type.uppercase()} • ${src.address}",color=mutedText,fontSize=9.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                                }
                                LiveAction(if(src.id==activeSourceId) "ETKİN" else "SEÇ",null,accent) { onSelectSource(src.id) }
                                LiveAction("TEST",Icons.Rounded.WifiTethering,accent) { onTestSource(src) }
                                LiveAction("DÜZENLE",Icons.Rounded.Edit,accent) { editingSource=src; sourceKind=src.type; sourceTitle=src.name; sourceUrl=src.address; sourceUser=src.username; sourcePass=src.password; sourceEpg=src.epgUrl; sourceUserAgent=src.userAgent; sourceReferer=src.referer; sourceHeaders=src.customHeaders; sourceTimeout=src.timeoutSeconds.toString(); sourceError=""; showSourceWizard=true }
                                LiveAction("SİL",Icons.Rounded.Delete,Color(0xFFFF9292)) { pendingDeleteSource=src }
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
                        Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                            LiveAction("KAYNAKLARI YÖNET",Icons.Rounded.Storage,accent) { route=LiveRoute.SOURCES }
                            LiveAction("KAYNAK EKLE",Icons.Rounded.Add,accent) { showSourceWizard=true }
                        }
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
                            if(sources.isEmpty()) "KAYNAK EKLE" else null) { showSourceWizard=true }
                        else if(route==LiveRoute.LIVE) {
                            LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                                items(visible,key={it.sourceId+"|"+it.id}) { item ->
                                    val current = programs.firstOrNull { p ->
                                        (if(item.epgId.isNotBlank()) p.channelId.equals(item.epgId,true) else p.channelId.equals(item.name.trim(),true)) &&
                                            nowMillis>=p.startMillis && nowMillis<p.endMillis
                                    }
                                    val next = programs.filter { p ->
                                        (if(item.epgId.isNotBlank()) p.channelId.equals(item.epgId,true) else p.channelId.equals(item.name.trim(),true)) &&
                                            p.startMillis >= (current?.endMillis ?: nowMillis)
                                    }.minByOrNull { it.startMillis }
                                    Row(Modifier.fillMaxWidth().height(if(compact) 66.dp else 76.dp)
                                        .clip(RoundedCornerShape(13.dp)).background(if(previewKey==item.sourceId+"|"+item.id) themeColor(Color(0xFF20344D), LocalTheme.current) else panelBg)
                                        .border(if(previewKey==item.sourceId+"|"+item.id) 1.5.dp else 1.dp,if(previewKey==item.sourceId+"|"+item.id) accent else Color.White.copy(alpha=.06f),RoundedCornerShape(13.dp))
                                        .clickable { previewKey=item.sourceId+"|"+item.id; selectedChannelDetail=item }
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
                                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(panelBg)
                                        .border(1.dp,Color.White.copy(alpha=.07f),RoundedCornerShape(15.dp))
                                        .clickable {
                                            previewKey=item.sourceId+"|"+item.id
                                            if(item.kind=="series") { selectedSeries=item; onLoadEpisodes(item) } else onPlay(item)
                                        }.padding(8.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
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
            if(showSourceWizard) {
                AlertDialog(
                    onDismissRequest = { showSourceWizard = false; editingSource = null; sourceError = "" },
                    containerColor = themeColor(Color(0xFF111C2A), LocalTheme.current),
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


@Composable private fun LiveTopTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    compact: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Row(Modifier.height(if(compact) 38.dp else 42.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(if(selected || focused) accent.copy(alpha=.19f) else Color.White.copy(alpha=.045f))
        .border(if(selected || focused) 1.5.dp else 1.dp, if(selected || focused) accent else Color.White.copy(alpha=.07f), RoundedCornerShape(12.dp))
        .onFocusChanged { focused=it.isFocused }
        .clickable(onClick=onClick)
        .padding(horizontal=if(compact) 7.dp else 12.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        Icon(icon,null,tint=if(selected || focused) accent else Color(0xFFB1BED0),modifier=Modifier.size(15.dp))
        if(!compact) Text(label,color=Color.White,fontSize=9.sp,fontWeight=FontWeight.Bold,maxLines=1)
    }
}

@Composable private fun LiveCategoryItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    compact: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().height(if(compact) 43.dp else 39.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(if(selected || focused) accent.copy(alpha=.17f) else Color.Transparent)
        .border(if(selected || focused) 1.dp else 0.dp,if(selected || focused) accent else Color.Transparent,RoundedCornerShape(10.dp))
        .onFocusChanged { focused=it.isFocused }.clickable(onClick=onClick)
        .padding(horizontal=if(compact) 0.dp else 9.dp),
        verticalAlignment=Alignment.CenterVertically,
        horizontalArrangement=if(compact) Arrangement.Center else Arrangement.spacedBy(9.dp)) {
        Icon(icon,null,tint=if(selected || focused) accent else Color(0xFF9EADC2),modifier=Modifier.size(17.dp))
        if(!compact) Text(label,color=if(selected || focused) Color.White else Color(0xFFB7C4D5),fontSize=9.sp,
            fontWeight=if(selected) FontWeight.Bold else FontWeight.Medium,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}
@Composable private fun LiveNav(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, selected: Boolean, compact: Boolean, accent: Color, focusRequester: FocusRequester? = null, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Row(Modifier.then(focusRequester?.let { Modifier.focusRequester(it) } ?: Modifier)
        .fillMaxWidth().height(45.dp).onFocusChanged { focused = it.isFocused }
        .clip(RoundedCornerShape(11.dp)).background(if(selected || focused) themeColor(Color(0xFF203A51), LocalTheme.current) else Color.Transparent)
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
    Column(Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)).background(themeColor(Color(0xFF111C2A), LocalTheme.current)).padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(Icons.Rounded.LiveTv, null, tint = Color(0xFF64D9C7), modifier = Modifier.size(40.dp))
        Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Text(message, color = Color(0xFF91A2B8), fontSize = 10.sp)
        if(action != null) LiveAction(action, Icons.Rounded.Add, Color(0xFF64D9C7), onAction)
    }
}
