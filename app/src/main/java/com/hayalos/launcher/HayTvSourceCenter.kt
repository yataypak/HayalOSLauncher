@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
package com.hayalos.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

private data class HayTvReadySource(
    val id: String, val title: String, val subtitle: String, val group: String,
    val url: String, val repository: String, val note: String,
    val type: String = "m3u", val icon: ImageVector = Icons.Rounded.LiveTv
)

private val hayTvReadySources = listOf(
    HayTvReadySource("blender-cc", "Blender • Açık lisanslı kısa filmler", "Big Buck Bunny ve Tears of Steel • CC BY 3.0", "Açık içerik", HAYALOS_OPEN_FILMS.address, "studio.blender.org/films/", "Blender Foundation yapımları; atıf, özgün jenerik ve lisans koşulları korunur. YouTube gömülü oynatıcı yayıncı izinlerine tabidir.", type="open-films", icon=Icons.Rounded.Movie),
    HayTvReadySource("tr-official-free", "Türkiye • Ulusal TV + EPG", "Üçüncü taraf Türkiye TV dizini • lisans doğrulaması gerekli", "Türkiye",
        "https://dearbulut.github.io/iptv/api/v1/by-country/tr.json", "github.com/dearbulut/iptv",
        "Kanal ve yayın adresleri M3U yerine JSON API üzerinden alınır. Rehber, kanal kimlikleriyle eşleşen XMLTV kaynağından yüklenir. Erişilebilirlik kontrolü telif izni değildir.", type = "nexus", icon = Icons.Rounded.Flag),
    HayTvReadySource("tr-language", "Türkçe yayınlar", "Türkçe dilindeki ulusal ve uluslararası kanallar", "Türkiye",
        "https://dearbulut.github.io/iptv/api/v1/by-language/tur.json", "github.com/dearbulut/iptv",
        "Türkçe yayınlar JSON API üzerinden alınır; ülke filtresi yerine yayın dili kullanılır. Rehber eşleşmesi bulunan kanallarda XMLTV program bilgisi gösterilir.", type = "nexus", icon = Icons.Rounded.Language),
    HayTvReadySource("tr-radio", "Türkiye • Radyo dizini", "Radio Browser üzerinden Türkiye istasyonları ve akış bilgileri", "Türkiye",
        "https://de1.api.radio-browser.info/json/stations/search?countrycode=TR&limit=500&hidebroken=true&order=votes&reverse=true", "github.com/RadioBrowser",
        "İstasyonlar M3U yerine doğrudan JSON radyo dizininden keşfedilir. Radyo yayınlarında ortak bir XMLTV program rehberi bulunmadığından mevcutsa istasyon/akış metaverisi kullanılır.", type = "radio-browser", icon = Icons.Rounded.Radio),
    HayTvReadySource("verified-world", "Nexus • Çalışan dünya kanalları", "Üçüncü taraf küresel TV dizini • telif onayı gerekli", "Uluslararası",
        "https://dearbulut.github.io/iptv/api/v1/channels.online.json", "github.com/dearbulut/iptv",
        "Kanal, logo, yayın adresi ve sağlık bilgileri JSON API üzerinden alınır. EPG eşleşmesi bulunan kanalların program rehberi ayrıca yüklenir.", type = "nexus", icon = Icons.Rounded.Verified),
    HayTvReadySource("open-movies", "Harici film dizini", "Üçüncü taraf VOD dizini • içerik lisansları doğrulanmadı", "Açık içerik",
        "https://nexonic-technologies.github.io/nexonic-iptv/playlists/vod/movies.m3u", "github.com/nexonic-technologies/nexonic-iptv",
        "Kataloğun açık lisans iddiası HayalOS tarafından tek tek doğrulanmış değildir. Her eserin lisansını ve bölgesel kullanım iznini kontrol et.", icon = Icons.Rounded.Movie),
    HayTvReadySource("open-series", "Harici dizi dizini", "Üçüncü taraf dizi dizini • içerik lisansları doğrulanmadı", "Açık içerik",
        "https://nexonic-technologies.github.io/nexonic-iptv/playlists/vod/series.m3u", "github.com/nexonic-technologies/nexonic-iptv",
        "Kataloğun açık lisans iddiası HayalOS tarafından tek tek doğrulanmış değildir. Her eserin lisansını ve bölgesel kullanım iznini kontrol et.", icon = Icons.Rounded.Theaters),
    HayTvReadySource("iptv-org-country", "Nexus • Türkiye kanalları", "Türkiye ulusal ve yerel TV kataloğu", "Türkiye",
        "https://dearbulut.github.io/iptv/api/v1/by-country/tr.json", "github.com/dearbulut/iptv",
        "Türkiye kanalları M3U yerine JSON API üzerinden çekilir; kanal kimliği XMLTV rehberiyle eşleştirilir.", type = "nexus", icon = Icons.Rounded.Flag),
    HayTvReadySource("iptv-org-language", "Nexus • Türkçe yayınlar", "Türkçe yayın yapan ulusal ve uluslararası kanallar", "Türkiye",
        "https://dearbulut.github.io/iptv/api/v1/by-language/tur.json", "github.com/dearbulut/iptv",
        "Türkçe yayın kataloğu JSON API üzerinden alınır. Rehber eşleşmesi bulunan kanallarda program bilgisi gösterilir.", type = "nexus", icon = Icons.Rounded.Language),
    HayTvReadySource("iptv-org-news", "Nexus • Haber kanalları", "Haber kategorisindeki ulusal ve uluslararası kanallar", "Uluslararası",
        "https://dearbulut.github.io/iptv/api/v1/by-category/news.json", "github.com/dearbulut/iptv",
        "Haber kanalları JSON API üzerinden alınır; akış sağlık bilgisi ve EPG eşleşmesi korunur.", type = "nexus", icon = Icons.Rounded.Newspaper),
    HayTvReadySource("iptv-org-sports", "Nexus • Spor kanalları", "Spor kategorisindeki kanallar", "Uluslararası",
        "https://dearbulut.github.io/iptv/api/v1/by-category/sports.json", "github.com/dearbulut/iptv",
        "Spor kanalları M3U olmadan JSON API üzerinden listelenir.", type = "nexus", icon = Icons.Rounded.Sports),
    HayTvReadySource("iptv-org-docs", "Nexus • Belgesel kanalları", "Belgesel yayınları", "Uluslararası",
        "https://dearbulut.github.io/iptv/api/v1/by-category/documentary.json", "github.com/dearbulut/iptv",
        "Belgesel kanalları JSON API üzerinden alınır.", type = "nexus", icon = Icons.Rounded.Explore),
    HayTvReadySource("iptv-org-kids", "Nexus • Çocuk kanalları", "Çocuk ve aile yayınları", "Uluslararası",
        "https://dearbulut.github.io/iptv/api/v1/by-category/kids.json", "github.com/dearbulut/iptv",
        "Çocuk kanalları JSON API üzerinden alınır; içerik sınıflandırması ebeveyn denetimi yerine geçmez.", type = "nexus", icon = Icons.Rounded.ChildCare),
    HayTvReadySource("iptv-org-music", "Nexus • Müzik kanalları", "Müzik yayınları", "Uluslararası",
        "https://dearbulut.github.io/iptv/api/v1/by-category/music.json", "github.com/dearbulut/iptv",
        "Müzik kanalları JSON API üzerinden alınır.", type = "nexus", icon = Icons.Rounded.MusicNote),
    HayTvReadySource("iptv-org-movies", "Nexus • Film kanalları", "Film kategorisindeki TV kanalları", "Uluslararası",
        "https://dearbulut.github.io/iptv/api/v1/by-category/movies.json", "github.com/dearbulut/iptv",
        "Film kanalları JSON API üzerinden alınır; bu seçenek isteğe bağlı M3U film/dizi listelerinden ayrıdır.", type = "nexus", icon = Icons.Rounded.Movie)
)

@Composable
internal fun HayTvSourceCenter(
    onClose: () -> Unit,
    onImport: (String, String, String, String, String, String, HayTvPortalProfile) -> Unit,
    onPortalTest: (IptvSource) -> Unit,
    onPickFile: () -> Unit,
    selectedFileUri: String,
    savedSources: List<IptvSource>,
    activeSourceId: String,
    loading: Boolean,
    error: String,
    onSelectSource: (IptvSource) -> Unit,
    onEditSource: (IptvSource) -> Unit,
    onDeleteSource: (IptvSource) -> Unit
) {
    var section by remember { mutableStateOf("Kaynaklar") }
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isTelevisionDevice = remember(context) { context.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_LEANBACK) }
    val firstSectionFocusRequester = remember { FocusRequester() }
    var category by remember { mutableStateOf("Tümü") }
    var search by remember { mutableStateOf("") }
    var sourceName by remember { mutableStateOf("Kişisel IPTV Kaynağım") }
    var address by remember { mutableStateOf("") }
    var customFormat by remember { mutableStateOf("m3u") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var epg by remember { mutableStateOf("") }
    var portalProfile by remember { mutableStateOf(HayTvPortalProfile()) }
    var pending by remember { mutableStateOf<HayTvReadySource?>(null) }
    var acceptedRights by remember(pending){mutableStateOf(false)}
    var customConsent by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    val muted = Color(0xFFB8BDCE)
    val accent = Color(0xFFAA80FF)
    val panel = Color(0xE8171A27)
    val line = Color.White.copy(.12f)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
        focusedBorderColor = accent, unfocusedBorderColor = line,
        focusedLabelColor = accent, unfocusedLabelColor = muted,
        focusedPlaceholderColor = muted, unfocusedPlaceholderColor = muted,
        cursorColor = accent
    )

    HayTvDialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        LaunchedEffect(Unit) { kotlinx.coroutines.delay(120); runCatching { firstSectionFocusRequester.requestFocus() } }
        Surface(Modifier.fillMaxSize(), color = Color(0xFF080A12)) {
            Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF17132A), Color(0xFF080A12), Color(0xFF090D17))))) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(46.dp).clip(RoundedCornerShape(15.dp)).background(Brush.linearGradient(listOf(Color(0xFF8B5CF6), Color(0xFF4F46A5)))), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.PlaylistAdd, null, tint = Color.White, modifier = Modifier.size(25.dp))
                    }
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        Text("HAYTV KAYNAK MERKEZİ", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                        Text("Hazır yayınlar • Kişisel listeler • Hesaplar", color = muted, fontSize = 11.sp)
                    }
                    HayTvIconButton(onClick = onClose) { Icon(Icons.Rounded.Close, "Kapat", tint = Color.White) }
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xB9161925)).border(1.dp, line, RoundedCornerShape(16.dp)).padding(5.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("Kaynaklar" to Icons.Rounded.Layers, "Hazır kaynaklar" to Icons.Rounded.AutoAwesome, "M3U / URL" to Icons.Rounded.Link, "Xtream" to Icons.Rounded.AccountCircle, "Stalker / MAC" to Icons.Rounded.Router, "Enigma2" to Icons.Rounded.Router, "TVHeadend" to Icons.Rounded.Router, "Dosya" to Icons.Rounded.FolderOpen, "GitHub / GitLab" to Icons.Rounded.Code).forEach { (label, icon) ->
                        val selected = section == label
                        var focused by remember(label) { mutableStateOf(false) }
                        Row(Modifier.then(if (label == "Kaynaklar") Modifier.focusRequester(firstSectionFocusRequester) else Modifier)
                            .onFocusChanged { focused = it.isFocused }
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (selected) Color(0xFF6D4AC5) else if (focused) Color(0x553F3470) else Color.Transparent)
                            .border(if (focused) 1.5.dp else if (selected) 1.dp else 1.dp, if (focused) Color.White.copy(.9f) else if (selected) Color(0xFF9D7BE8) else Color.Transparent, RoundedCornerShape(11.dp))
                            .clickable { section = label }.padding(vertical = 11.dp, horizontal = 4.dp),
                            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            Icon(icon, null, tint = Color.White, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(label, color = Color.White, fontSize = 10.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                when (section) {
                    "Kaynaklar" -> Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Kaynak kitaplığın", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                                Text("Kayıtlı yayınlarını yönet, etkin kaynağı değiştir veya yenisini ekle.", color = muted, fontSize = 11.sp)
                            }
                            Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFF263D39)) {
                                Row(Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.VerifiedUser, null, tint = Color(0xFF69D6B3), modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("${savedSources.size} KAYNAK", color = Color(0xFF8CE0C2), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .background(Brush.horizontalGradient(listOf(Color(0xFF332252), Color(0xFF1A2033))))
                            .border(1.dp, Color(0xFF8E6AD4).copy(.45f), RoundedCornerShape(16.dp))
                            .clickable { section = "M3U / URL" }.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFF704CC5)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Add, null, tint = Color.White, modifier = Modifier.size(24.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Yeni kaynak ekle", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text("M3U, Xtream, URL, dosya, GitHub / GitLab ve diğer bağlantılar", color = muted, fontSize = 10.sp)
                            }
                            Icon(Icons.Rounded.ChevronRight, null, tint = Color.White)
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("KAYITLI KAYNAKLAR", color = muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        if (savedSources.isEmpty()) {
                            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(15.dp), color = panel) {
                                Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Rounded.PlaylistAdd, null, tint = accent, modifier = Modifier.size(30.dp))
                                    Spacer(Modifier.height(7.dp))
                                    Text("Henüz kayıtlı kaynak yok", color = Color.White, fontWeight = FontWeight.SemiBold)
                                    Text("Yukarıdaki düğmeyle ilk yayın kaynağını ekleyebilirsin.", color = muted, fontSize = 11.sp)
                                }
                            }
                        } else {
                            LazyColumn(Modifier.focusRestorer(), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                                items(savedSources, key = { it.id }) { item ->
                                    var rowFocused by remember(item.id) { mutableStateOf(false) }
                                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp))
                                        .background(if (rowFocused) Color(0xFF29213F) else panel)
                                        .border(if (rowFocused) 1.7.dp else 1.dp, if (rowFocused) Color.White else line, RoundedCornerShape(15.dp))
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically) {
                                        Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF33264F)), contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.LiveTv, null, tint = accent, modifier = Modifier.size(20.dp))
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(item.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(item.type.uppercase() + if (item.id == activeSourceId) " • ETKİN" else " • KAYITLI",
                                                color = if (item.id == activeSourceId) Color(0xFF69D6B3) else muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                        }
                                        HayTvTextButton(onClick = {
                                            if(item.id in HAYALOS_BUILTIN_IPTV_SOURCES.map{it.id}&&!HayTvSourceConsent.builtInAllowed(context,item))pending=HayTvReadySource(item.id,item.name,"Hazır yayın dizini","Türkiye",item.address,"Yayın sağlayıcısı / katalog","Kullanım iznini kontrol et.",item.type)
                                            else onSelectSource(item)
                                        }, enabled = !loading,
                                            modifier = Modifier.onFocusChanged { rowFocused = it.isFocused }) {
                                            Text(if (item.id == activeSourceId) "Açık" else "Seç", color = accent, fontWeight = FontWeight.Bold)
                                        }
                                        if (item.type == "stalker") {
                                            HayTvTextButton(onClick = { onPortalTest(item) }, enabled = !loading) { Text("Test", color = accent) }
                                        }
                                        if (!item.id.startsWith("hayalos-builtin-")&&item.id!=HAYALOS_OPEN_FILMS.id) {
                                            HayTvIconButton(onClick = { onEditSource(item) }, enabled = !loading) {
                                                Icon(Icons.Rounded.Edit, "Düzenle", tint = muted)
                                            }
                                            HayTvIconButton(onClick = { onDeleteSource(item) }, enabled = !loading) {
                                                Icon(Icons.Rounded.DeleteOutline, "Sil", tint = Color(0xFFFF9292))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    "Hazır kaynaklar" -> Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Hazır yayın katalogları", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Text("Lisanslı içerik ve onay gerektiren harici dizinler. + ile ekle.", color = muted, fontSize = 11.sp)
                            }
                            Icon(Icons.Rounded.Security, null, tint = Color(0xFF61D6B1), modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            listOf("Tümü", "Türkiye", "Uluslararası", "Açık içerik").forEach { item ->
                                FilterChip(modifier = Modifier.hayTvFocusOutline(), selected = category == item, onClick = { category = item }, label = { Text(item, fontSize = 9.sp) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFF5C3E9E), selectedLabelColor = Color.White, labelColor = muted))
                            }
                        }
                        val (sourceSearchEditing, sourceSearchGate) = rememberTvKeyboardGate()
                        OutlinedTextField(value = search, onValueChange = { search = it }, readOnly = !sourceSearchEditing, modifier = Modifier.fillMaxWidth().then(sourceSearchGate),
                            placeholder = { Text("Kaynak veya kanal listesi ara…", color = muted) }, leadingIcon = { Icon(Icons.Rounded.Search, null, tint = muted) }, singleLine = true,
                            colors = fieldColors)
                        TvTextEditActions(search, onValueChange = { search = it })
                        Spacer(Modifier.height(9.dp))
                        if(category=="Tümü"||category=="Türkiye"||category=="Uluslararası"){
                            Text("Resmî yayıncı bağlantıları • kendi sayfasında açılır",color=muted,fontSize=11.sp)
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(5.dp)){
                                listOf("TRT canlı yayın" to "https://www.trt.net.tr/","TRT Radyo" to "https://radyo.trt.net.tr/","NASA Live" to "https://www.nasa.gov/live/").forEach{(title,link)->
                                    HayTvTextButton(onClick={runCatching{uriHandler.openUri(link)}}){Text(title,color=accent,fontSize=11.sp)}
                                }
                            }
                            Text("Yayıncıların kendi siteleri; HayPlayer akışına izinsiz aktarılmaz.",color=muted,fontSize=10.sp)
                        }
                        val visible = hayTvReadySources.filter { (category == "Tümü" || it.group == category) && (search.isBlank() || it.title.contains(search, true) || it.subtitle.contains(search, true) || it.repository.contains(search, true)) }
                        LazyColumn(Modifier.focusRestorer(), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                            items(visible, key = { it.id }) { item ->
                                var addFocused by remember(item.id) { mutableStateOf(false) }
                                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp))
                                    .background(if (addFocused) Color(0xFF29213F) else panel)
                                    .border(if (addFocused) 2.dp else 1.dp, if (addFocused) accent else line, RoundedCornerShape(17.dp))
                                    .padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFF33264F)), contentAlignment = Alignment.Center) {
                                        Icon(item.icon, null, tint = accent, modifier = Modifier.size(22.dp))
                                    }
                                    Spacer(Modifier.width(11.dp))
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(item.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(item.subtitle, color = muted, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text(item.repository, color = Color(0xFF9D8BC8), fontSize = 9.sp, maxLines = 1, modifier = Modifier.clickable { runCatching { uriHandler.openUri("https://" + item.repository) } })
                                        Text(if(item.type=="open-films")"CC BY 3.0 • ATIF GEREKLİ" else "HARİCİ DİZİN • İZİN KONTROLÜ", color = if(item.type=="open-films")Color(0xFF69D6B3)else Color(0xFFFFC66D), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(Modifier.width(7.dp))
                                    FilledIconButton(onClick = { pending = item }, enabled = !loading, modifier = Modifier.onFocusChanged { addFocused = it.isFocused }, colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color(0xFF704CC5), contentColor = Color.White)) {
                                        Icon(Icons.Rounded.Add, "Kaynağı ekle")
                                    }
                                }
                            }
                            if (visible.isEmpty()) item { Text("Bu bölümde eşleşen kaynak bulunamadı.", color = muted, modifier = Modifier.padding(20.dp)) }
                        }
                    }
                    else -> {
                        val isXtream = section == "Xtream"
                        val isStalker = section == "Stalker / MAC"
                        val isFile = section == "Dosya"
                        val isEnigma2 = section == "Enigma2"
                        val isTvHeadend = section == "TVHeadend"
                        val isRepo = section == "GitHub / GitLab"
                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                            Text(when { isXtream -> "Xtream hesabını bağla"; isStalker -> "Stalker / MAG portalını bağla"; isEnigma2 -> "Enigma2 / OpenWebif alıcısını bağla"; isTvHeadend -> "TVHeadend sunucusunu bağla"; isFile -> "Cihazından liste dosyası ekle"; isRepo -> "GitHub / GitLab veya başka depo bağlantısı"; else -> "Kendi yayın adresini ekle" }, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                            Text(when { isXtream -> "Servis sağlayıcının verdiği sunucu adresi ve hesap bilgilerini gir."; isStalker -> "Portal adresini ve sağlayıcının cihazına tanımladığı MAC adresini gir. Yalnızca yetkili olduğun portalı kullan."; isEnigma2 -> "Enigma2 alıcının OpenWebif adresini gir. Örnek: http://192.168.1.20. Gerekliyse Webif kullanıcı adı ve şifresini ekle. Alıcı aynı ağda ve erişilebilir olmalı."; isTvHeadend -> "TVHeadend sunucu adresini gir. HayTv /playlist/channels M3U listesini alır; gerekiyorsa HTTP kullanıcı adı ve şifresini ekle. Örnek: http://192.168.1.30:9981."; isFile -> "M3U, M3U8, JSON, TXT, ZIP veya Enigma2 .tv/.radio bouquet dosyanı seç."; isRepo -> "Depodaki dosyanın ham (raw) bağlantısını veya dosya sayfası adresini yapıştır."; else -> "M3U/M3U8 oynatma listesi, JSON/TXT katalogu veya tekil HLS (.m3u8) ve MPEG-DASH (.mpd) yayın bağlantısı ekleyebilirsin." }, color = muted, fontSize = 12.sp)
                            val (sourceNameEditing, sourceNameGate) = rememberTvKeyboardGate()
                            OutlinedTextField(value = sourceName, onValueChange = { sourceName = it }, readOnly = !sourceNameEditing, modifier = Modifier.fillMaxWidth().then(sourceNameGate), label = { Text("Kaynak adı") }, singleLine = true,
                                colors = fieldColors)
                            TvTextEditActions(sourceName, onValueChange = { sourceName = it })
                            if (section == "M3U / URL") {
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(
                                        "m3u" to "M3U / M3U8",
                                        "url" to "Tekil yayın",
                                        "rtsp" to "RTSP",
                                        "hls" to "HLS",
                                        "dash" to "DASH",
                                        "json" to "JSON",
                                        "txt" to "TXT listesi",
                                        "archive" to "ZIP bağlantısı",
                                        "stremio" to "Stremio"
                                    ).forEach { (value, label) ->
                                        FilterChip(modifier = Modifier.hayTvFocusOutline(), selected = customFormat == value, onClick = { customFormat = value }, label = { Text(label, fontSize = 10.sp) })
                                    }
                                }
                                Text(
                                    when (customFormat) {
                                        "m3u" -> "M3U/M3U8: kanal listesi bağlantısı veya #EXTM3U ile başlayan liste metni."
                                        "url" -> "Tekil yayın: oynatılabilir doğrudan HTTP(S) adresi."
                                        "rtsp" -> "RTSP: Yetkili olduğun IP kamera, uydu alıcısı veya RTSP sunucusunun doğrudan rtsp:// adresi."
                                        "hls" -> "HLS: yayıncının verdiği .m3u8 akış adresini gir."
                                        "dash" -> "MPEG-DASH: yayıncının verdiği .mpd akış adresini gir."
                                        "json" -> "JSON: URL veya name/title ve url/stream_url/link alanları bulunan JSON içeriğini yapıştır."
                                        "txt" -> "TXT: her satıra bir URL veya Kanal Adı|URL yaz."
                                        "archive" -> "ZIP bağlantısı: içinde M3U/M3U8, JSON, TXT veya Enigma2 bouquet dosyası bulunan arşivin doğrudan indirme adresi."
                                        "stremio" -> "Stremio: eklentinin manifest.json adresini gir; katalog/akış desteği aranır."
                                        else -> ""
                                    },
                                    color = Color(0xFFB9A7E8), fontSize = 10.sp
                                )
                            }
                            if (isFile) {
                                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(panel).border(1.dp, line, RoundedCornerShape(14.dp)).clickable(onClick = onPickFile).padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.FolderOpen, null, tint = accent)
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(if (selectedFileUri.isBlank()) "Dosya seç" else "Dosya seçildi", color = Color.White, fontWeight = FontWeight.SemiBold)
                                        Text(if (selectedFileUri.isBlank()) "Android dosya seçicisini aç" else selectedFileUri.substringAfterLast('/'), color = muted, fontSize = 10.sp, maxLines = 1)
                                    }
                                    Icon(Icons.Rounded.ChevronRight, null, tint = muted)
                                }
                            } else {
                                val (addressEditing, addressGate) = rememberTvKeyboardGate()
                                OutlinedTextField(value = address, onValueChange = { address = it }, readOnly = !addressEditing, modifier = Modifier.fillMaxWidth().heightIn(min = if (isRepo) 88.dp else 56.dp).then(addressGate),
                                    label = { Text(if (isRepo) "GitHub / GitLab raw URL veya dosya bağlantısı" else if (isXtream || isStalker || isEnigma2 || isTvHeadend) "Portal / Sunucu adresi" else "M3U / JSON / HLS URL") },
                                    minLines = if (isRepo || section == "M3U / URL" && customFormat in setOf("m3u", "json", "txt")) 2 else 1, maxLines = if (isRepo || section == "M3U / URL" && customFormat in setOf("m3u", "json", "txt")) 6 else 1,
                                    colors = fieldColors)
                                TvTextEditActions(address, onValueChange = { address = it })
                            }
                            if (isEnigma2 || isTvHeadend) {
                                val (receiverUserEditing, receiverUserGate) = rememberTvKeyboardGate()
                                OutlinedTextField(value = username, onValueChange = { username = it }, readOnly = !receiverUserEditing, modifier = Modifier.fillMaxWidth().then(receiverUserGate), label = { Text(if (isEnigma2) "OpenWebif kullanıcı adı (isteğe bağlı)" else "TVHeadend kullanıcı adı (isteğe bağlı)") }, singleLine = true, colors = fieldColors)
                                TvTextEditActions(username, onValueChange = { username = it })
                                val (receiverPasswordEditing, receiverPasswordGate) = rememberTvKeyboardGate()
                                OutlinedTextField(value = password, onValueChange = { password = it }, readOnly = !receiverPasswordEditing, modifier = Modifier.fillMaxWidth().then(receiverPasswordGate), label = { Text(if (isEnigma2) "OpenWebif şifresi (isteğe bağlı)" else "TVHeadend şifresi (isteğe bağlı)") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), colors = fieldColors)
                                Text(if (isEnigma2) "Kanal listesi /web/getallservices XML servisinden alınır. Akışlar alıcının 8001 portundan açılır; Basic Auth yayın isteklerine de uygulanır. Güvenlik için yalnızca yerel ağ/VPN üzerinden eriş; OpenWebif'i internete doğrudan açma." else "Kanal listesi /playlist/channels uç noktasından alınır. XMLTV EPG adresini ayrıca ekleyebilirsin; Basic Auth yayın isteklerine de uygulanır. Kimlik bilgilerini yalnızca güvendiğin yerel ağ/VPN sunucusuna gönder.", color = Color(0xFFB9A7E8), fontSize = 11.sp)
                            }
                            if (isXtream) {
                                val (xtreamUserEditing, xtreamUserGate) = rememberTvKeyboardGate()
                                OutlinedTextField(value = username, onValueChange = { username = it }, readOnly = !xtreamUserEditing, modifier = Modifier.fillMaxWidth().then(xtreamUserGate), label = { Text("Kullanıcı adı") }, singleLine = true, colors = fieldColors)
                                TvTextEditActions(username, onValueChange = { username = it })
                                val (xtreamPasswordEditing, xtreamPasswordGate) = rememberTvKeyboardGate()
                                OutlinedTextField(value = password, onValueChange = { password = it }, readOnly = !xtreamPasswordEditing, modifier = Modifier.fillMaxWidth().then(xtreamPasswordGate), label = { Text("Şifre") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), colors = fieldColors)
                            }
                            if (isStalker) {
                                val (stalkerMacEditing, stalkerMacGate) = rememberTvKeyboardGate()
                                OutlinedTextField(value = username, onValueChange = { username = it.uppercase() }, readOnly = !stalkerMacEditing, modifier = Modifier.fillMaxWidth().then(stalkerMacGate), label = { Text("Cihaza tanımlı MAC adresi") }, placeholder = { Text("AA:BB:CC:DD:EE:FF") }, singleLine = true, colors = fieldColors)
                                TvTextEditActions(username, onValueChange = { username = it.uppercase() })
                                HayTvPortalProfileFields(portalProfile, { portalProfile = it }, isTelevisionDevice, keyboardController)
                                Text("Stalker / Ministra portal uyumluluğu sağlayıcı yetkisine bağlıdır. Yalnızca sağlayıcının verdiği cihaz bilgilerini gir.", color = Color(0xFFB9A7E8), fontSize = 11.sp)
                                HayTvTextButton(onClick = { onPortalTest(IptvSource(id = "portal-test", name = sourceName, type = "stalker", address = address.trim(), username = username.trim(), epgUrl = epg.trim(), portalModel = portalProfile.model, portalSerial = portalProfile.serial, portalDeviceId = portalProfile.deviceId, portalTimeZone = portalProfile.zone)) }, enabled = !loading && address.isNotBlank() && username.isNotBlank()) { Text("Bağlantıyı test et") }
                            }
                            val (epgEditing, epgGate) = rememberTvKeyboardGate()
                            OutlinedTextField(value = epg, onValueChange = { epg = it }, readOnly = !epgEditing, modifier = Modifier.fillMaxWidth().then(epgGate), label = { Text("EPG / XMLTV adresi (isteğe bağlı)") }, singleLine = true, colors = fieldColors)
                            TvTextEditActions(epg, onValueChange = { epg = it })
                            if (isRepo) Text("GitHub blob/raw, GitLab -/blob/-/raw ve desteklenen kısa depo/dosya yolları içe aktarımda ham dosya adresine dönüştürülür. Depodaki M3U, M3U8, JSON veya TXT dosyasının doğrudan dosya bağlantısını kullan.", color = Color(0xFFB9A7E8), fontSize = 11.sp)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(onClick = { customConsent = true }, enabled = !loading && (if (isFile) selectedFileUri.startsWith("content://") else address.isNotBlank()) && (!isXtream || (username.isNotBlank() && password.isNotBlank())) && (!isStalker || username.isNotBlank()),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF704CC5))) {
                                    Icon(Icons.Rounded.CloudDownload, null); Spacer(Modifier.width(7.dp)); Text("İçe aktar")
                                }
                                if (loading) CircularProgressIndicator(Modifier.size(22.dp), color = accent, strokeWidth = 2.dp)
                            }
                            if (error.isNotBlank()) Text(error, color = Color(0xFFFF9A9A), fontSize = 12.sp)
                            Spacer(Modifier.height(24.dp))
                        }
                    }
                }
            }
        }
    }

    pending?.let { item ->
        HayTvAlertDialog(onDismissRequest = { pending = null }, containerColor = Color(0xFF171522),
            icon = { Icon(Icons.Rounded.GppMaybe, null, tint = Color(0xFFFFC66D)) },
            title = { Text("Yayın ve telif sorumluluğu", color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(item.title + " kaynağını HayTv Player'a eklemek üzeresin.", color = Color.White)
                Text(item.note, color = Color(0xFFD5D0E3), fontSize = 12.sp)
                Text("HayalOS yayınları barındırmaz veya yeniden yayımlamaz; bağlantıyı üçüncü taraf kaynaktan alır. Ücretsiz erişim, her kullanım veya yeniden dağıtım için otomatik telif izni anlamına gelmez. Yalnızca bulunduğun ülkede izleme ve kullanma hakkına sahip olduğun yayınları ekle. Yayın sahibi talebi, bölge kısıtı ve kullanım şartları geçerlidir.", color = Color(0xFFE8DDBF), fontSize = 11.sp)
                Text("Kaynak: " + item.repository, color = Color(0xFFB9A7E8), fontSize = 10.sp)
                Text("Kayıt, kopyalama ve paylaşım ayrı izin gerektirebilir. Hak sahibi bildirimi halinde bağlantılar kaldırılabilir. Bu onay HayalOS’un kanuni yükümlülüklerini ortadan kaldırmaz.",color=muted,fontSize=11.sp)
                Row(verticalAlignment=Alignment.CenterVertically){Checkbox(checked=acceptedRights,onCheckedChange={acceptedRights=it});Text("Kullanım hakkını kontrol ettim ve koşulları kabul ediyorum.",color=Color.White,fontSize=12.sp)}
            } },
            confirmButton = { HayTvTextButton(enabled=acceptedRights,onClick = { HayTvSourceConsent.accept(context,item.url,item.type); pending = null; onImport(item.title, item.url, item.type, "", "", "", HayTvPortalProfile()) }) { Text("Anladım • Kaynağı ekle", color = Color(0xFFBDA4FF)) } },
            dismissButton = { HayTvTextButton(onClick = { pending = null }) { Text("Vazgeç", color = Color.White) } })
    }
    if (customConsent) {
        val type = when (section) {
            "Xtream" -> "xtream"
            "Stalker / MAC" -> "stalker"
            "Dosya" -> "file"
            "Enigma2" -> "enigma2"
            "TVHeadend" -> "tvheadend"
            "GitHub / GitLab" -> when {
                address.substringBefore("?").endsWith(".json", true) -> "json"
                address.substringBefore("?").endsWith(".zip", true) -> "archive"
                else -> "m3u"
            }
            else -> when (customFormat) {
                else -> customFormat
            }
        }
        val url = if (section == "Dosya") selectedFileUri else address.trim()
        HayTvAlertDialog(onDismissRequest = { customConsent = false }, containerColor = Color(0xFF171522),
            icon = { Icon(Icons.Rounded.GppMaybe, null, tint = Color(0xFFFFC66D)) },
            title = { Text("Kaynak eklemeden önce", color = Color.White) },
            text = { Text("Bu kaynağın yayınlarını kullanma ve izleme hakkına sahip olduğunu onaylamalısın. Üçüncü taraf M3U/JSON dosyaları veya hesaplar telif ihlali içerebilir. HayalOS kaynak sağlayıcısı değildir; izinsiz yayınları doğrulayamaz. Kendi eklediğin kaynakları hukuka uygun kullanmakla sorumlusun; bu durum HayalOS’un kanuni yükümlülüklerini kaldırmaz. Yalnızca yetkili olduğun kaynaklarla devam et.", color = Color(0xFFD5D0E3), fontSize = 12.sp) },
            confirmButton = { HayTvTextButton(onClick = { HayTvSourceConsent.accept(context,url,type); customConsent = false; onImport(sourceName.ifBlank { "Kişisel IPTV Kaynağım" }, url, type, if (type in setOf("xtream", "stalker", "enigma2", "tvheadend")) username.trim() else "", if (type in setOf("xtream", "enigma2", "tvheadend")) password else "", epg.trim(), if (type == "stalker") portalProfile else HayTvPortalProfile()) }) { Text("Onaylıyorum • Devam et", color = Color(0xFFBDA4FF)) } },
            dismissButton = { HayTvTextButton(onClick = { customConsent = false }) { Text("Vazgeç", color = Color.White) } })
    }
}

internal data class HayTvPortalProfile(
    val model: String = "MAG250",
    val serial: String = "",
    val deviceId: String = "",
    val zone: String = "Europe/Istanbul"
)

@Composable
internal fun HayTvPortalProfileFields(
    profile: HayTvPortalProfile,
    onChange: (HayTvPortalProfile) -> Unit,
    television: Boolean,
    keyboard: androidx.compose.ui.platform.SoftwareKeyboardController?
) {
    Text("Yetkili cihaz profili", color = Color.White, fontSize = 12.sp)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        listOf("MAG250", "MAG254", "MAG256", "MAG322", "MAG324", "MAG420", "MAG424").forEach { model ->
            FilterChip(modifier = Modifier.hayTvFocusOutline(), selected = profile.model == model, onClick = { onChange(profile.copy(model = model)) }, label = { Text(model) })
        }
    }
    OutlinedTextField(value = profile.serial, onValueChange = { onChange(profile.copy(serial = it.trim().take(128))) },
        modifier = Modifier.fillMaxWidth().hideHayTvKeyboardOnFocus(television, keyboard), singleLine = true,
        label = { Text("Sağlayıcının verdiği seri numarası (isteğe bağlı)") })
    OutlinedTextField(value = profile.deviceId, onValueChange = { onChange(profile.copy(deviceId = it.trim().take(256))) },
        modifier = Modifier.fillMaxWidth().hideHayTvKeyboardOnFocus(television, keyboard), singleLine = true,
        label = { Text("Yetkili cihaz kimliği (isteğe bağlı)") },
        visualTransformation = PasswordVisualTransformation())
    OutlinedTextField(value = profile.zone, onValueChange = { onChange(profile.copy(zone = it.take(80))) },
        modifier = Modifier.fillMaxWidth().hideHayTvKeyboardOnFocus(television, keyboard), singleLine = true,
        label = { Text("Portal saat dilimi (örn. Europe/Istanbul)") })
}
