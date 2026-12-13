package com.hayalos.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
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
    HayTvReadySource("tr-official-free", "Türkiye • Ulusal TV + EPG", "Türkiye kanalları, yayın sağlığı, logolar ve eşleşen XMLTV rehberi", "Türkiye",
        "https://dearbulut.github.io/iptv/api/v1/by-country/tr.json", "github.com/dearbulut/iptv",
        "Kanal ve yayın adresleri M3U yerine JSON API üzerinden alınır. Rehber, kanal kimlikleriyle eşleşen XMLTV kaynağından yüklenir. Yalnızca açık ve erişilebilir akışlar gösterilir.", type = "nexus", icon = Icons.Rounded.Flag),
    HayTvReadySource("tr-language", "Türkçe yayınlar", "Türkçe dilindeki ulusal ve uluslararası kanallar", "Türkiye",
        "https://dearbulut.github.io/iptv/api/v1/by-language/tur.json", "github.com/dearbulut/iptv",
        "Türkçe yayınlar JSON API üzerinden alınır; ülke filtresi yerine yayın dili kullanılır. Rehber eşleşmesi bulunan kanallarda XMLTV program bilgisi gösterilir.", type = "nexus", icon = Icons.Rounded.Language),
    HayTvReadySource("tr-radio", "Türkiye • Radyo dizini", "Radio Browser üzerinden Türkiye istasyonları ve akış bilgileri", "Türkiye",
        "https://de1.api.radio-browser.info/json/stations/search?countrycode=TR&limit=500&hidebroken=true&order=votes&reverse=true", "github.com/RadioBrowser",
        "İstasyonlar M3U yerine doğrudan JSON radyo dizininden keşfedilir. Radyo yayınlarında ortak bir XMLTV program rehberi bulunmadığından mevcutsa istasyon/akış metaverisi kullanılır.", type = "radio-browser", icon = Icons.Rounded.Radio),
    HayTvReadySource("verified-world", "Doğrulanmış ücretsiz kanallar", "Son 48 saatte çalıştığı kontrol edilen küresel yayınlar", "Uluslararası",
        "https://nexonic-technologies.github.io/nexonic-iptv/playlists/verified.m3u", "github.com/nexonic-technologies/nexonic-iptv",
        "Çalışma kontrolü, yayın haklarının kesin hukuki teyidi değildir. Liste yayıncıların ücretsiz sunduğu akışları derlediğini bildirir; bölgesel kısıtlar uygulanabilir.", icon = Icons.Rounded.Verified),
    HayTvReadySource("open-movies", "Açık lisanslı filmler", "Kamu malı veya açık lisanslı ücretsiz video kataloğu", "Açık içerik",
        "https://nexonic-technologies.github.io/nexonic-iptv/playlists/vod/movies.m3u", "github.com/nexonic-technologies/nexonic-iptv",
        "Bu katalog açık lisans/kamu malı içerik olarak tanımlanır. Her içerikte belirtilen lisans ve kullanım koşulları geçerlidir.", icon = Icons.Rounded.Movie),
    HayTvReadySource("open-series", "Açık lisanslı diziler", "Ücretsiz ve açık lisanslı seri içerikleri", "Açık içerik",
        "https://nexonic-technologies.github.io/nexonic-iptv/playlists/vod/series.m3u", "github.com/nexonic-technologies/nexonic-iptv",
        "Bu katalog açık lisans/kamu malı içerik olarak tanımlanır. Her içerikte belirtilen lisans ve kullanım koşulları geçerlidir.", icon = Icons.Rounded.Theaters),
    HayTvReadySource("free-tv-community", "Free-TV • Ücretsiz yayın seçkisi", "Ücretsiz yayın kriterleriyle topluluk tarafından derlenir", "Topluluk listeleri",
        "https://raw.githubusercontent.com/Free-TV/IPTV/master/playlist.m3u8", "github.com/Free-TV/IPTV",
        "Proje yalnızca resmî olarak ücretsiz sunulan kanalları hedeflediğini belirtir. Bu üçüncü taraf topluluk listesindeki her akışın güncel hak durumunu HayalOS ayrıca garanti etmez.", icon = Icons.Rounded.Groups),
    HayTvReadySource("legal-free-live", "Legal Free IPTV • Canlı TV", "Yayıncıların ücretsiz sunduğu canlı yayın bağlantıları", "Topluluk listeleri",
        "https://biskyt.github.io/legalFreeIPTVplaylist/live.m3u", "github.com/biskyt/legalFreeIPTVplaylist",
        "Proje, yalnızca hak sahiplerinin ücretsiz sunduğu akışlara bağlantı verdiğini ve kanal başına hukuki dayanak/kanıt yayımladığını bildirir. HayalOS dış kaynağı ayrıca denetleyemez.", icon = Icons.Rounded.GppGood),
    HayTvReadySource("gitlab-iptv-org", "IPTV-Org • GitLab arşivi", "Ülke ve kategoriye göre topluluk yayın listeleri", "Topluluk listeleri",
        "https://iptv-org.gitlab.io/iptv/index.country.m3u", "gitlab.com/iptv-org/iptv",
        "Bu arşiv kullanıcı katkılı yayın bağlantıları içerir. Depoda bulunması veya ücretsiz erişim, her kanalın yeniden kullanım hakkını kanıtlamaz. İçe aktarmadan önce kanalın yayıncı koşullarını ayrıca doğrula.", icon = Icons.Rounded.Code),
    HayTvReadySource("iptv-org-world", "IPTV-Org • Dünya listesi", "Küresel yayın kataloğu; ülke ve dil etiketleri", "Topluluk listeleri",
        "https://iptv-org.github.io/iptv/index.m3u", "github.com/iptv-org/iptv",
        "Topluluk tarafından derlenen bağlantı listesidir. Kanalın erişilebilir olması yayın hakkı vermez; bölgesel kısıtları ve yayıncı şartlarını kontrol et.", icon = Icons.Rounded.Public),
    HayTvReadySource("iptv-org-country", "IPTV-Org • Ülkelere göre", "Ülke bazında ayrılmış yayın listeleri", "Topluluk listeleri",
        "https://iptv-org.github.io/iptv/index.country.m3u", "github.com/iptv-org/iptv",
        "Ülke etiketlerine göre gruplanmış topluluk listesidir. Her akışın yasal durumu ayrıca doğrulanmalıdır.", icon = Icons.Rounded.Flag),
    HayTvReadySource("iptv-org-language", "IPTV-Org • Dillere göre", "Yayın diline göre düzenlenmiş küresel liste", "Topluluk listeleri",
        "https://iptv-org.github.io/iptv/index.language.m3u", "github.com/iptv-org/iptv",
        "Dil etiketlerine göre gruplanmış topluluk listesidir; belirli bir ülkedeki kanallarla sınırlı değildir.", icon = Icons.Rounded.Language),
    HayTvReadySource("iptv-org-category", "IPTV-Org • Kategoriler", "Haber, spor, belgesel, müzik ve diğer kategoriler", "Topluluk listeleri",
        "https://iptv-org.github.io/iptv/index.category.m3u", "github.com/iptv-org/iptv",
        "Kategori bazlı topluluk listesidir. Üçüncü taraf akışların kullanılabilirliği ve yayın hakları değişebilir.", icon = Icons.Rounded.Category),
    HayTvReadySource("iptv-org-news", "IPTV-Org • Haber", "Haber kategorisindeki yayınlar", "Topluluk listeleri",
        "https://iptv-org.github.io/iptv/categories/news.m3u", "github.com/iptv-org/iptv",
        "Kategori filtresidir; yalnızca yayıncı tarafından ücretsiz ve bulunduğun bölgede izlenmesine izin verilen akışları kullan.", icon = Icons.Rounded.Newspaper),
    HayTvReadySource("iptv-org-sports", "IPTV-Org • Spor", "Spor kategorisindeki yayınlar", "Topluluk listeleri",
        "https://iptv-org.github.io/iptv/categories/sports.m3u", "github.com/iptv-org/iptv",
        "Kategori filtresidir; spor yayınları için bölgesel ve abonelik kısıtları olabilir.", icon = Icons.Rounded.Sports),
    HayTvReadySource("iptv-org-docs", "IPTV-Org • Belgesel", "Belgesel kategorisindeki yayınlar", "Topluluk listeleri",
        "https://iptv-org.github.io/iptv/categories/documentary.m3u", "github.com/iptv-org/iptv",
        "Kategori filtresidir; her kanalın yayın ve kullanım koşulları geçerlidir.", icon = Icons.Rounded.Explore),
    HayTvReadySource("iptv-org-kids", "IPTV-Org • Çocuk", "Çocuk ve aile kategorisindeki yayınlar", "Topluluk listeleri",
        "https://iptv-org.github.io/iptv/categories/kids.m3u", "github.com/iptv-org/iptv",
        "Kategori filtresidir; içerik sınıflandırması kaynak topluluğundan gelir, ebeveyn denetimi yerine geçmez.", icon = Icons.Rounded.ChildCare),
    HayTvReadySource("iptv-org-music", "IPTV-Org • Müzik", "Müzik kategorisindeki yayınlar", "Topluluk listeleri",
        "https://iptv-org.github.io/iptv/categories/music.m3u", "github.com/iptv-org/iptv",
        "Kategori filtresidir; yayıncıların bölgesel erişim ve kullanım şartları geçerlidir.", icon = Icons.Rounded.MusicNote),
    HayTvReadySource("iptv-org-movies", "IPTV-Org • Film", "Film kategorisindeki yayınlar", "Topluluk listeleri",
        "https://iptv-org.github.io/iptv/categories/movies.m3u", "github.com/iptv-org/iptv",
        "Bu liste film kategorisindeki akış bağlantılarını toplar; telif veya izleme izni garantisi vermez.", icon = Icons.Rounded.Movie)
)

@Composable
internal fun HayTvSourceCenter(
    onClose: () -> Unit,
    onImport: (String, String, String, String, String, String) -> Unit,
    onPickFile: () -> Unit,
    selectedFileUri: String,
    loading: Boolean,
    error: String
) {
    var section by remember { mutableStateOf("Hazır kaynaklar") }
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isTelevisionDevice = remember(context) { context.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_LEANBACK) }
    val firstSectionFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { kotlinx.coroutines.yield(); runCatching { firstSectionFocusRequester.requestFocus() } }
    var category by remember { mutableStateOf("Tümü") }
    var search by remember { mutableStateOf("") }
    var sourceName by remember { mutableStateOf("Kişisel IPTV Kaynağım") }
    var address by remember { mutableStateOf("") }
    var customFormat by remember { mutableStateOf("m3u") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var epg by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf<HayTvReadySource?>(null) }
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

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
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
                    IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, "Kapat", tint = Color.White) }
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xB9161925)).border(1.dp, line, RoundedCornerShape(16.dp)).padding(5.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("Hazır kaynaklar" to Icons.Rounded.AutoAwesome, "M3U / URL" to Icons.Rounded.Link, "Xtream" to Icons.Rounded.AccountCircle, "Stalker / MAC" to Icons.Rounded.Router, "Enigma2" to Icons.Rounded.Router, "TVHeadend" to Icons.Rounded.Router, "Dosya" to Icons.Rounded.FolderOpen, "GitHub / GitLab" to Icons.Rounded.Code).forEach { (label, icon) ->
                        val selected = section == label
                        var focused by remember(label) { mutableStateOf(false) }
                        Row(Modifier.then(if (label == "Hazır kaynaklar") Modifier.focusRequester(firstSectionFocusRequester) else Modifier)
                            .onFocusChanged { focused = it.isFocused }
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (selected) Color(0xFF6D4AC5) else if (focused) Color(0x553F3470) else Color.Transparent)
                            .border(if (focused) 1.5.dp else if (selected) 1.dp else 1.dp, if (focused) Color.White.copy(.9f) else if (selected) Color(0xFF9D7BE8) else Color.Transparent, RoundedCornerShape(11.dp))
                            .clickable { section = label }.focusable().padding(vertical = 11.dp, horizontal = 4.dp),
                            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            Icon(icon, null, tint = Color.White, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(label, color = Color.White, fontSize = 10.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                when (section) {
                    "Hazır kaynaklar" -> Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Hazır yayın katalogları", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Text("Kaynağı seç, + düğmesine bas ve içe aktar.", color = muted, fontSize = 11.sp)
                            }
                            Icon(Icons.Rounded.Security, null, tint = Color(0xFF61D6B1), modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            listOf("Tümü", "Türkiye", "Uluslararası", "Açık içerik", "Topluluk listeleri").forEach { item ->
                                FilterChip(selected = category == item, onClick = { category = item }, label = { Text(item, fontSize = 9.sp) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFF5C3E9E), selectedLabelColor = Color.White, labelColor = muted))
                            }
                        }
                        OutlinedTextField(value = search, onValueChange = { search = it }, modifier = Modifier.fillMaxWidth().hideHayTvKeyboardOnFocus(isTelevisionDevice, keyboardController),
                            placeholder = { Text("Kaynak veya kanal listesi ara…", color = muted) }, leadingIcon = { Icon(Icons.Rounded.Search, null, tint = muted) }, singleLine = true,
                            colors = fieldColors)
                        Spacer(Modifier.height(9.dp))
                        val visible = hayTvReadySources.filter { (category == "Tümü" || it.group == category) && (search.isBlank() || it.title.contains(search, true) || it.subtitle.contains(search, true) || it.repository.contains(search, true)) }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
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
                                        Text(item.group.uppercase(), color = Color(0xFF69D6B3), fontSize = 8.sp, fontWeight = FontWeight.Bold)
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
                            OutlinedTextField(value = sourceName, onValueChange = { sourceName = it }, modifier = Modifier.fillMaxWidth().hideHayTvKeyboardOnFocus(isTelevisionDevice, keyboardController), label = { Text("Kaynak adı") }, singleLine = true,
                                colors = fieldColors)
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
                                        FilterChip(selected = customFormat == value, onClick = { customFormat = value }, label = { Text(label, fontSize = 10.sp) })
                                    }
                                }
                                Text(
                                    when (customFormat) {
                                        "m3u" -> "M3U/M3U8: kanal listesi bağlantısı. M3U8, HLS yayınlarında da kullanılan liste uzantısıdır."
                                        "url" -> "Tekil yayın: oynatılabilir doğrudan HTTP(S) adresi."
                                        "rtsp" -> "RTSP/RTSPS: IP kamera, uydu alıcısı veya RTSP sunucusunun doğrudan rtsp:// adresi."
                                        "hls" -> "HLS: yayıncının verdiği .m3u8 akış adresini gir."
                                        "dash" -> "MPEG-DASH: yayıncının verdiği .mpd akış adresini gir."
                                        "json" -> "JSON: name/title ve url/stream_url/link alanları bulunan katalog."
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
                                OutlinedTextField(value = address, onValueChange = { address = it }, modifier = Modifier.fillMaxWidth().heightIn(min = if (isRepo) 88.dp else 56.dp).hideHayTvKeyboardOnFocus(isTelevisionDevice, keyboardController),
                                    label = { Text(if (isRepo) "GitHub / GitLab raw URL veya dosya bağlantısı" else if (isXtream || isStalker || isEnigma2 || isTvHeadend) "Portal / Sunucu adresi" else "M3U / JSON / HLS URL") },
                                    minLines = if (isRepo) 2 else 1, maxLines = if (isRepo) 4 else 1,
                                    colors = fieldColors)
                            }
                            if (isEnigma2 || isTvHeadend) {
                                OutlinedTextField(value = username, onValueChange = { username = it }, modifier = Modifier.fillMaxWidth().hideHayTvKeyboardOnFocus(isTelevisionDevice, keyboardController), label = { Text(if (isEnigma2) "OpenWebif kullanıcı adı (isteğe bağlı)" else "TVHeadend kullanıcı adı (isteğe bağlı)") }, singleLine = true, colors = fieldColors)
                                OutlinedTextField(value = password, onValueChange = { password = it }, modifier = Modifier.fillMaxWidth().hideHayTvKeyboardOnFocus(isTelevisionDevice, keyboardController), label = { Text(if (isEnigma2) "OpenWebif şifresi (isteğe bağlı)" else "TVHeadend şifresi (isteğe bağlı)") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), colors = fieldColors)
                                Text(if (isEnigma2) "Kanal listesi /web/getallservices XML servisinden alınır. Akışlar alıcının 8001 portundan açılır; Basic Auth yayın isteklerine de uygulanır. Güvenlik için yalnızca yerel ağ/VPN üzerinden eriş; OpenWebif'i internete doğrudan açma." else "Kanal listesi /playlist/channels uç noktasından alınır. XMLTV EPG adresini ayrıca ekleyebilirsin; Basic Auth yayın isteklerine de uygulanır. Kimlik bilgilerini yalnızca güvendiğin yerel ağ/VPN sunucusuna gönder.", color = Color(0xFFB9A7E8), fontSize = 11.sp)
                            }
                            if (isXtream) {
                                OutlinedTextField(value = username, onValueChange = { username = it }, modifier = Modifier.fillMaxWidth().hideHayTvKeyboardOnFocus(isTelevisionDevice, keyboardController), label = { Text("Kullanıcı adı") }, singleLine = true, colors = fieldColors)
                                OutlinedTextField(value = password, onValueChange = { password = it }, modifier = Modifier.fillMaxWidth().hideHayTvKeyboardOnFocus(isTelevisionDevice, keyboardController), label = { Text("Şifre") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), colors = fieldColors)
                            }
                            if (isStalker) {
                                OutlinedTextField(value = username, onValueChange = { username = it.uppercase() }, modifier = Modifier.fillMaxWidth().hideHayTvKeyboardOnFocus(isTelevisionDevice, keyboardController), label = { Text("Cihaza tanımlı MAC adresi") }, placeholder = { Text("AA:BB:CC:DD:EE:FF") }, singleLine = true, colors = fieldColors)
                                Text("Stalker portal sürümüne ve sağlayıcı MAC yetkisine bağlıdır. Her portal aynı MAG API uç noktalarını sunmayabilir.", color = Color(0xFFB9A7E8), fontSize = 11.sp)
                            }
                            OutlinedTextField(value = epg, onValueChange = { epg = it }, modifier = Modifier.fillMaxWidth().hideHayTvKeyboardOnFocus(isTelevisionDevice, keyboardController), label = { Text("EPG / XMLTV adresi (isteğe bağlı)") }, singleLine = true, colors = fieldColors)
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
        AlertDialog(onDismissRequest = { pending = null }, containerColor = Color(0xFF171522),
            icon = { Icon(Icons.Rounded.GppMaybe, null, tint = Color(0xFFFFC66D)) },
            title = { Text("Yayın ve telif sorumluluğu", color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(item.title + " kaynağını HayTv Player'a eklemek üzeresin.", color = Color.White)
                Text(item.note, color = Color(0xFFD5D0E3), fontSize = 12.sp)
                Text("HayalOS yayınları barındırmaz veya yeniden yayımlamaz; bağlantıyı üçüncü taraf kaynaktan alır. Ücretsiz erişim, her kullanım veya yeniden dağıtım için otomatik telif izni anlamına gelmez. Yalnızca bulunduğun ülkede izleme ve kullanma hakkına sahip olduğun yayınları ekle. Yayın sahibi talebi, bölge kısıtı ve kullanım şartları geçerlidir.", color = Color(0xFFE8DDBF), fontSize = 11.sp)
                Text("Kaynak: " + item.repository, color = Color(0xFFB9A7E8), fontSize = 10.sp)
            } },
            confirmButton = { TextButton(onClick = { pending = null; onImport(item.title, item.url, item.type, "", "", "") }) { Text("Anladım • Kaynağı ekle", color = Color(0xFFBDA4FF)) } },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("Vazgeç", color = Color.White) } })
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
                "hls", "dash" -> "url"
                "txt" -> "m3u"
                else -> customFormat
            }
        }
        val url = if (section == "Dosya") selectedFileUri else address.trim()
        AlertDialog(onDismissRequest = { customConsent = false }, containerColor = Color(0xFF171522),
            icon = { Icon(Icons.Rounded.GppMaybe, null, tint = Color(0xFFFFC66D)) },
            title = { Text("Kaynak eklemeden önce", color = Color.White) },
            text = { Text("Bu kaynağın yayınlarını kullanma ve izleme hakkına sahip olduğunu onaylamalısın. Üçüncü taraf M3U/JSON dosyaları veya hesaplar telif ihlali içerebilir. HayalOS kaynak sağlayıcısı değildir; izinsiz yayınları doğrulayamaz. Yasal sorumluluk, kaynağı ekleyen ve kullanan kişiye aittir. Yalnızca yetkili olduğun kaynaklarla devam et.", color = Color(0xFFD5D0E3), fontSize = 12.sp) },
            confirmButton = { TextButton(onClick = { customConsent = false; onImport(sourceName.ifBlank { "Kişisel IPTV Kaynağım" }, url, type, username.trim(), password, epg.trim()) }) { Text("Onaylıyorum • Devam et", color = Color(0xFFBDA4FF)) } },
            dismissButton = { TextButton(onClick = { customConsent = false }) { Text("Vazgeç", color = Color.White) } })
    }
}
