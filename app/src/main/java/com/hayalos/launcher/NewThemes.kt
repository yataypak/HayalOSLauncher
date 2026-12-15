package com.hayalos.launcher

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.geometry.Offset
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.delay
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
private fun ThemeMediaShelf(title: String, items: List<IptvHomeItem>, modifier: Modifier, ui: UiCtx) {
    val context = LocalContext.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title.uppercase(), color = LocalTheme.current.hues.a, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
            Spacer(Modifier.weight(1f))
            Text(if (items.isEmpty()) "Katalog bekleniyor" else "${items.size} içerik", color = Ink.muted, fontSize = 8.sp)
        }
        if (items.isEmpty()) {
            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)).background(themeColor(Color(0x221FFFFFFF), LocalTheme.current)), contentAlignment = Alignment.CenterStart) {
                Text("İçeriklerin burada görünmesi için IPTV kaynağı ekleyip listeyi yenile.", color = Ink.muted, fontSize = 9.sp, modifier = Modifier.padding(12.dp))
            }
        } else {
            LazyRow(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(items, key = { it.sourceId + "_" + it.id }) { item ->
                    var focused by remember(item.sourceId + item.id) { mutableStateOf(false) }
                    Column(
                        Modifier.width(154.dp).fillMaxHeight()
                            .onFocusChanged { focused = it.isFocused }
                            .clip(RoundedCornerShape(13.dp))
                            .background(if (focused) themeColor(Color(0xEE42688C), LocalTheme.current) else themeColor(Color(0x99131E2D), LocalTheme.current))
                            .border(if (focused) 3.dp else 1.dp, if (focused) Color.White else themeColor(Color(0x334FFFFFFF), LocalTheme.current), RoundedCornerShape(13.dp))
                            .clickable {
                                IptvHomeContentRepository.requestOpen(context, item.sourceId, item.id)
                                ui.go("iptv")
                            }.focusable()
                            .padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(9.dp)).background(themeColor(Color(0xFF202D40), LocalTheme.current)), contentAlignment = Alignment.Center) {
                            if (item.logo.startsWith("https://") || item.logo.startsWith("http://")) {
                                AsyncImage(model = item.logo, contentDescription = item.title, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            } else {
                                Text(if (item.kind == "live") "CANLI TV" else if (item.kind == "series") "DİZİ" else "FİLM", color = LocalTheme.current.hues.a, fontSize = 11.sp, fontWeight = FontWeight.Black)
                            }
                        }
                        Text(item.title, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text(item.sourceName, color = Ink.muted, fontSize = 7.sp, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun HorizonHome(ui: UiCtx) {
    val c = ui.cfg
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
            HLogo(40.dp); Spacer(Modifier.width(18.dp))
            Column {
                Text("HORIZON", color = LocalTheme.current.hues.a, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
                if (c.wClock.value) ClockBlock(ui, 34.sp, dateSize = 9.sp)
            }
            Spacer(Modifier.weight(1f))
            if (c.wWeather.value) WeatherPanel(ui, Modifier.width(190.dp).height(58.dp))
            StatusIcons(ui)
        }
        if (c.wContinue.value) ContinueWatchingPanel(ui, Modifier.fillMaxWidth().weight(.9f))
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (c.wFav.value) AppRowPanel(ui, "Sık kullandıkların", ui.favorites, "Henüz favori eklenmedi.", Modifier.weight(1f).fillMaxHeight(), 42.dp)
            if (c.wRecent.value) AppRowPanel(ui, "Son açılanlar", ui.recents, "Henüz uygulama açılmadı.", Modifier.weight(1f).fillMaxHeight(), 42.dp)
        }
        if (c.wDock.value) DockBar(ui, Modifier.fillMaxWidth().height(58.dp), 38.dp)
    }
}

@Composable
fun AtlasHome(ui: UiCtx) {
    val c = ui.cfg
    val context = LocalContext.current
    val media = remember(context) { IptvHomeContentRepository.read(context) }
    val films = media.filter { it.kind == "movie" || it.kind == "series" }.take(18)
    val live = media.filter { it.kind == "live" }.take(18)
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().height(42.dp), verticalAlignment = Alignment.CenterVertically) {
            HLogo(38.dp); Spacer(Modifier.width(12.dp))
            Column { Text("ATLAS", color = LocalTheme.current.hues.a, fontSize = 11.sp, letterSpacing = 4.sp); Text("Keşfet • İzle • Devam et", color = Ink.muted, fontSize = 9.sp) }
            Spacer(Modifier.weight(1f)); if (c.wClock.value) ClockBlock(ui, 22.sp); StatusIcons(ui)
        }
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1.5f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (c.wContinue.value) ContinueWatchingPanel(ui, Modifier.weight(.9f).fillMaxWidth())
                ThemeMediaShelf("Filmler ve diziler", films, Modifier.weight(1.1f).fillMaxWidth(), ui)
                ThemeMediaShelf("Canlı TV kanalları", live, Modifier.weight(1f).fillMaxWidth(), ui)
            }
            Column(Modifier.weight(.72f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (c.wWeather.value) WeatherPanel(ui, Modifier.weight(1f).fillMaxWidth())
                if (c.wPrayer.value) PrayerPanel(ui, Modifier.weight(1.1f).fillMaxWidth(), fullDashboard = true)
                if (c.wDock.value) DockBar(ui, Modifier.fillMaxWidth().height(58.dp), 36.dp)
            }
        }
    }
}

@Composable
fun ZenHome(ui: UiCtx) {
    val c = ui.cfg
    Column(Modifier.fillMaxSize().padding(horizontal = 34.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth().height(58.dp), verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("ZEN", color = LocalTheme.current.hues.a, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
                Text("Sade. Sessiz. Sana ait.", color = Ink.muted, fontSize = 9.sp)
            }
            Spacer(Modifier.width(20.dp))
            if (c.wClock.value) ClockBlock(ui, 32.sp, dateSize = 9.sp)
            Spacer(Modifier.weight(1f))
            if (c.wWeather.value) WeatherPanel(ui, Modifier.width(176.dp).height(54.dp))
            StatusIcons(ui)
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            if (c.wContinue.value) ContinueWatchingPanel(ui, Modifier.weight(1.25f).fillMaxHeight())
            if (c.wMedia.value) MediaPanel(ui, Modifier.weight(1f).fillMaxHeight())
        }
        if (c.wFav.value) AppRowPanel(ui, "Favorilerin", ui.favorites, "Henüz favori eklenmedi.", Modifier.fillMaxWidth().height(104.dp), 40.dp)
        if (c.wDock.value) DockBar(ui, Modifier.fillMaxWidth().height(54.dp), 36.dp)
    }
}

@Composable
fun CinemaHome(ui: UiCtx) {
    val c = ui.cfg
    val context = LocalContext.current
    val media = remember(context) { IptvHomeContentRepository.read(context) }
    val films = media.filter { it.kind == "movie" || it.kind == "series" }.take(24)
    val live = media.filter { it.kind == "live" }.take(24)
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
            HLogo(34.dp); Spacer(Modifier.width(12.dp))
            Column { Text("HAYALOS CINEMA", color = LocalTheme.current.hues.a, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp); Text("Film • Dizi • Canlı yayın", color = Ink.muted, fontSize = 8.sp) }
            Spacer(Modifier.weight(1f)); if (c.wClock.value) ClockBlock(ui, 20.sp); StatusIcons(ui)
        }
        if (c.wContinue.value) ContinueWatchingPanel(ui, Modifier.fillMaxWidth().weight(.82f))
        ThemeMediaShelf("Sana özel film ve diziler", films, Modifier.fillMaxWidth().weight(1.12f), ui)
        ThemeMediaShelf("Canlı yayınlar", live, Modifier.fillMaxWidth().weight(1.05f), ui)
        Row(Modifier.fillMaxWidth().height(56.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (c.wRecent.value) AppRowPanel(ui, "Uygulamalar", ui.recents, "Uygulama yok.", Modifier.weight(1f).fillMaxHeight(), 30.dp)
            if (c.wDock.value) DockBar(ui, Modifier.weight(1.5f).fillMaxHeight(), 34.dp)
        }
    }
}

@Composable
fun VatanHome(ui: UiCtx) {
    val c = ui.cfg
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(Modifier.fillMaxWidth().height(46.dp), verticalAlignment = Alignment.CenterVertically) {
            HLogo(36.dp)
            Column(Modifier.padding(start = 10.dp)) {
                Text("HAYALOS • VATAN", color = LocalTheme.current.hues.a, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                Text("Birlik • Kültür • Değerler", color = Ink.muted, fontSize = 9.sp)
            }
            Spacer(Modifier.weight(1f)); StatusIcons(ui)
        }
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (c.wPrayer.value) PrayerPanel(ui, Modifier.weight(1.1f).fillMaxWidth(), fullDashboard = true)
                if (c.wQuran.value) QuranWidgetPanel(ui, Modifier.weight(1f).fillMaxWidth())
            }
            Column(Modifier.weight(1.15f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (c.wClock.value) Panel(Modifier.fillMaxWidth(), "GÜNÜN") { ClockBlock(ui, 40.sp, dateSize = 10.sp) }
                if (c.wWeather.value) WeatherPanel(ui, Modifier.weight(.9f).fillMaxWidth())
                if (c.wFav.value) AppRowPanel(ui, "Favori uygulamalar", ui.favorites, "Henüz favori yok.", Modifier.weight(1f).fillMaxWidth(), 38.dp)
            }
        }
        if (c.wDock.value) DockBar(ui, Modifier.fillMaxWidth().height(58.dp), 38.dp)
    }
}

@Composable
fun ContinueWatchingPanel(ui: UiCtx, modifier: Modifier = Modifier) {
    val media = ui.live.media
    val last = ui.live.lastMedia
    Panel(modifier, "KALDIĞIN YERDEN DEVAM ET") {
        if (media == null && last == null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.History, null, tint = LocalTheme.current.hues.a, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(9.dp))
                Column {
                    Text("Son izlenen içerik bekleniyor", color = Ink.text, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("Desteklenen uygulamaların medya oturumu paylaştığı içerikler burada saklanır.", color = Ink.muted, fontSize = 8.sp, maxLines = 2)
                }
            }
        } else {
            val title = media?.title ?: last?.title.orEmpty()
            val artist = media?.artist ?: last?.artist.orEmpty()
            val app = media?.app ?: last?.app.orEmpty()
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Box(Modifier.size(54.dp).background(LocalTheme.current.hues.a.copy(alpha = .15f), RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) {
                    if (media?.art != null) androidx.compose.foundation.Image(media.art, null, Modifier.fillMaxSize())
                    else Icon(Icons.Rounded.PlayArrow, null, tint = LocalTheme.current.hues.a, modifier = Modifier.size(28.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(title, color = Ink.text, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                    Text(listOf(artist, app).filter { it.isNotBlank() }.joinToString(" • "), color = Ink.muted, fontSize = 8.sp, maxLines = 1)
                    Text(if (media?.playing == true) "Şu anda oynatılıyor" else "Devam etmeye hazır", color = LocalTheme.current.hues.a, fontSize = 8.sp)
                }
                FocusBox(Modifier.size(38.dp), RoundedCornerShape(19.dp), onClick = {
                    if (media != null) runCatching { media.controller.transportControls.play() }
                    else last?.let { saved -> ui.apps.firstOrNull { it.pkg == saved.packageName }?.let { app -> ui.open(app) } }
                }) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.PlayArrow, null, tint = LocalTheme.current.hues.a) }
                }
            }
        }
    }
}


@Composable
private fun TvOsGlassSurface(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(themeColor(Color(0xAA34465F), LocalTheme.current), themeColor(Color(0x66202B3D), LocalTheme.current), themeColor(Color(0x553D5270), LocalTheme.current))))
            .border(1.dp, Brush.linearGradient(listOf(themeColor(Color(0x99FFFFFF), LocalTheme.current), themeColor(Color(0x228CCBFF), LocalTheme.current), themeColor(Color(0x44FFFFFF), LocalTheme.current))), RoundedCornerShape(24.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content
    )
}

@Composable
private fun TvOsActionChip(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Row(
        Modifier.onFocusChanged { focused = it.isFocused }
            .clip(RoundedCornerShape(22.dp))
            .background(if (focused) themeColor(Color(0xDD527BA8), LocalTheme.current) else themeColor(Color(0x663B4B62), LocalTheme.current))
            .border(if (focused) 3.dp else 1.dp, if (focused) Color.White else themeColor(Color(0x55FFFFFF), LocalTheme.current), RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .focusable()
            .padding(horizontal = 13.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(15.dp))
        Text(label, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun TvOsAppTile(app: TvApp, ui: UiCtx, compact: Boolean = false) {
    var focused by remember(app.pkg) { mutableStateOf(false) }
    Column(
        Modifier.width(if (compact) 76.dp else 102.dp)
            .onFocusChanged { focused = it.isFocused }
            .clip(RoundedCornerShape(if (compact) 19.dp else 25.dp))
            .background(Brush.linearGradient(if (focused) listOf(themeColor(Color(0xCC527BA8), LocalTheme.current), themeColor(Color(0xAA385C82), LocalTheme.current)) else listOf(themeColor(Color(0xAA526783), LocalTheme.current), themeColor(Color(0x66304058), LocalTheme.current))))
            .border(if (focused) 3.dp else 1.dp, if (focused) Color.White else themeColor(Color(0x44FFFFFF), LocalTheme.current), RoundedCornerShape(if (compact) 19.dp else 25.dp))
            .clickable { ui.open(app) }
            .focusable()
            .padding(horizontal = 8.dp, vertical = if (compact) 8.dp else 11.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        androidx.compose.foundation.Image(
            rememberAppIcon(app), app.label,
            Modifier.size(if (compact) 38.dp else 54.dp).clip(RoundedCornerShape(15.dp))
        )
        Text(app.label, color = Color.White, fontSize = if (compact) 8.sp else 9.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
fun TvOs26Home(ui: UiCtx) {
    val context = LocalContext.current
    val advancedPrefs = remember(context) { AdvancedPrefs(context) }
    val dockRows = advancedPrefs.dockRowsFor("tvos26").coerceIn(1, 3)
    val featured = (ui.favorites + ui.top + ui.recents + ui.apps).distinctBy { it.pkg }.take(18)
    val media = ui.live.media
    val lastMedia = ui.live.lastMedia

    Column(
        Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("HAYALOS", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.5.sp)
                Text("tvOS 26  •  LIQUID GLASS", color = themeColor(Color(0xFFB8D9FF), LocalTheme.current), fontSize = 8.sp, letterSpacing = 2.sp)
            }
            Spacer(Modifier.weight(1f))
            if (ui.cfg.wClock.value) ClockBlock(ui, 25.sp, dateSize = 9.sp)
            Spacer(Modifier.width(14.dp))
            TvOsActionChip("Ara", Icons.Rounded.Search) { ui.go("search") }
            TvOsActionChip("Tüm Uygulamalar", Icons.Rounded.Apps) { ui.goApps("Tümü") }
            TvOsActionChip("Kontrol", Icons.Rounded.Tune) { ui.go("control") }
        }

        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            TvOsGlassSurface(Modifier.weight(1.72f).fillMaxHeight()) {
                Text("SİZİN İÇİN", color = themeColor(Color(0xFFB9D8FA), LocalTheme.current), fontSize = 9.sp, letterSpacing = 2.5.sp, fontWeight = FontWeight.Bold)
                Text(greeting(), color = themeColor(Color(0xFFDCEBFA), LocalTheme.current), fontSize = 15.sp)
                Text("Eğlence dünyana\nhoş geldin.", color = Color.White, fontSize = 31.sp, lineHeight = 36.sp, fontWeight = FontWeight.SemiBold)
                Text("Uygulamalarını keşfet, kaldığın yerden devam et.", color = themeColor(Color(0xFFC3D1E1), LocalTheme.current), fontSize = 10.sp)
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    TvOsActionChip("Uygulamaları keşfet", Icons.Rounded.PlayArrow) { ui.goApps("Tümü") }
                    TvOsActionChip("Son açılanlar", Icons.Rounded.History) { ui.go("recent") }
                }
                Spacer(Modifier.height(3.dp))
                Text("ÖNE ÇIKAN UYGULAMALAR", color = themeColor(Color(0xFFB9D8FA), LocalTheme.current), fontSize = 8.sp, letterSpacing = 2.sp)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    items(featured.take(9), key = { it.pkg }) { app -> TvOsAppTile(app, ui) }
                }
            }

            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TvOsGlassSurface(Modifier.weight(1f).fillMaxWidth()) {
                    Text("ŞİMDİ OYNUYOR", color = themeColor(Color(0xFFB9D8FA), LocalTheme.current), fontSize = 9.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                    if (media != null || lastMedia != null) {
                        val title = media?.title ?: lastMedia?.title.orEmpty()
                        val artist = media?.artist ?: lastMedia?.artist.orEmpty()
                        val appName = media?.app ?: lastMedia?.app.orEmpty()
                        Text(title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
                        Text(listOf(artist, appName).filter { it.isNotBlank() }.joinToString("  •  "), color = themeColor(Color(0xFFC3D1E1), LocalTheme.current), fontSize = 9.sp, maxLines = 1)
                        Spacer(Modifier.weight(1f))
                        TvOsActionChip(if (media?.playing == true) "Oynatılıyor" else "Devam et", Icons.Rounded.PlayArrow) {
                            if (media != null) runCatching { media.controller.transportControls.play() }
                            else lastMedia?.let { saved -> ui.apps.firstOrNull { it.pkg == saved.packageName }?.let(ui.open) }
                        }
                    } else {
                        Text("İzlemeye hazır mısın?", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Text("Desteklenen medya uygulamalarındaki içeriklerin burada kendi tvOS kartında görünür.", color = themeColor(Color(0xFFC3D1E1), LocalTheme.current), fontSize = 9.sp)
                        Spacer(Modifier.weight(1f))
                        TvOsActionChip("Uygulamaları aç", Icons.Rounded.PlayArrow) { ui.goApps("Tümü") }
                    }
                }
                TvOsGlassSurface(Modifier.weight(.82f).fillMaxWidth()) {
                    Text("HIZLI KONTROLLER", color = themeColor(Color(0xFFB9D8FA), LocalTheme.current), fontSize = 9.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                    TvOsActionChip("Kontrol Merkezi", Icons.Rounded.Tune) { ui.go("control") }
                    TvOsActionChip("Son Uygulamalar", Icons.Rounded.History) { ui.go("recent") }
                    TvOsActionChip("Ayarlar", Icons.Rounded.Settings) { ui.go("settings") }
                }
            }
        }

        TvOsGlassSurface(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("TVOS DOCK", color = themeColor(Color(0xFFB9D8FA), LocalTheme.current), fontSize = 8.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text("$dockRows satır • Kişisel uygulama rafı", color = themeColor(Color(0xFFCAD8E8), LocalTheme.current), fontSize = 8.sp)
            }
            val dockApps = ui.dock.take(15)
            val perRow = (dockApps.size + dockRows - 1) / dockRows
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                (0 until dockRows).forEach { row ->
                    val rowApps = dockApps.drop(row * perRow).take(perRow)
                    if (rowApps.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            rowApps.forEach { app -> TvOsAppTile(app, ui, compact = true) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppleTvHome(ui: UiCtx) {
    val c = ui.cfg
    Column(Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
            HLogo(34.dp); Spacer(Modifier.width(12.dp))
            Text("APPLE TV • HAYALOS", color = LocalTheme.current.hues.a, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Spacer(Modifier.weight(1f)); if (c.wClock.value) ClockBlock(ui, 22.sp); StatusIcons(ui)
        }
        if (c.wContinue.value) ContinueWatchingPanel(ui, Modifier.fillMaxWidth().weight(1.05f))
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (c.wFav.value) AppRowPanel(ui, "Favori uygulamalar", ui.favorites, "Favori uygulama eklemek için uygulamaya uzun bas.", Modifier.weight(1f).fillMaxHeight(), 54.dp)
            if (c.wRecent.value) AppRowPanel(ui, "Son açılanlar", ui.recents, "Son kullanılan uygulamalar burada görünür.", Modifier.weight(1f).fillMaxHeight(), 54.dp)
        }
        Row(Modifier.fillMaxWidth().height(90.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            if (c.wWeather.value) WeatherPanel(ui, Modifier.weight(1f).fillMaxHeight())
            if (c.wPrayer.value) PrayerPanel(ui, Modifier.weight(1f).fillMaxHeight())
            if (c.wMedia.value) MediaPanel(ui, Modifier.weight(1f).fillMaxHeight())
        }
        if (c.wDock.value) DockBar(ui, Modifier.fillMaxWidth().height(58.dp), 38.dp)
    }
}

@Composable
fun WebOsHome(ui: UiCtx) {
    val c = ui.cfg
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
            HLogo(32.dp)
            Column(Modifier.padding(start = 10.dp)) {
                Text("webOS • HAYALOS", color = LocalTheme.current.hues.a, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text("Akıllı uygulama rafı", color = Ink.muted, fontSize = 9.sp)
            }
            Spacer(Modifier.weight(1f)); StatusIcons(ui)
        }
        Panel(Modifier.fillMaxWidth().weight(1f), "HIZLI UYGULAMALAR") {
            val apps = (ui.favorites + ui.top + ui.apps).distinctBy { it.pkg }.take(12)
            if (apps.isEmpty()) Text("Kurulu uygulamalar bulunamadı.", color = Ink.muted, fontSize = 11.sp)
            else LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                items(apps.take(12), key = { it.pkg }) { app -> AppTile(app, ui, 58.dp) }
            }
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (c.wContinue.value) ContinueWatchingPanel(ui, Modifier.weight(1.2f).fillMaxHeight())
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (c.wWeather.value) WeatherPanel(ui, Modifier.weight(1f).fillMaxWidth())
                if (c.wPrayer.value) PrayerPanel(ui, Modifier.weight(1f).fillMaxWidth())
            }
        }
        Row(Modifier.fillMaxWidth().height(76.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (c.wRecent.value) AppRowPanel(ui, "Son kullanılan", ui.recents, "Henüz uygulama yok.", Modifier.weight(1f).fillMaxHeight(), 32.dp)
            if (c.wMedia.value) MediaPanel(ui, Modifier.weight(1f).fillMaxHeight())
            if (c.wQuick.value) QuickPanel(ui, Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@Composable
fun GoogleTvHome(ui: UiCtx) {
    val c = ui.cfg
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(Modifier.fillMaxWidth().height(42.dp), verticalAlignment = Alignment.CenterVertically) {
            HLogo(32.dp); Spacer(Modifier.width(12.dp))
            Text("GOOGLE TV • HAYALOS", color = LocalTheme.current.hues.a, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f)); StatusIcons(ui)
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1.45f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (c.wContinue.value) ContinueWatchingPanel(ui, Modifier.weight(1f).fillMaxWidth())
                if (c.wFav.value) AppRowPanel(ui, "Sana özel uygulamalar", ui.favorites + ui.top, "Uygulamalarını favoriye ekle.", Modifier.weight(1f).fillMaxWidth(), 42.dp)
            }
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (c.wWeather.value) WeatherPanel(ui, Modifier.weight(.8f).fillMaxWidth())
                if (c.wPrayer.value) PrayerPanel(ui, Modifier.weight(1.2f).fillMaxWidth(), fullDashboard = true)
            }
        }
        Row(Modifier.fillMaxWidth().height(88.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (c.wRecent.value) AppRowPanel(ui, "Devam ettiklerin", ui.recents, "Son açtığın uygulamalar burada.", Modifier.weight(1f).fillMaxHeight(), 34.dp)
            if (c.wMedia.value) MediaPanel(ui, Modifier.weight(1f).fillMaxHeight())
            if (c.wDock.value) DockBar(ui, Modifier.weight(1.4f).fillMaxHeight(), 34.dp)
        }
    }
}

@Composable
fun FireTvHome(ui: UiCtx) {
    val c = ui.cfg
    Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.width(190.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            HLogo(44.dp)
            Text("FIRE TV STYLE", color = LocalTheme.current.hues.a, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            if (c.wClock.value) ClockBlock(ui, 32.sp, dateSize = 9.sp)
            if (c.wWeather.value) WeatherPanel(ui, Modifier.fillMaxWidth())
            if (c.wPrayer.value) PrayerPanel(ui, Modifier.fillMaxWidth(), list = true)
            if (c.wDock.value) DockBar(ui, Modifier.fillMaxWidth().weight(1f), 34.dp)
        }
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            if (c.wContinue.value) ContinueWatchingPanel(ui, Modifier.fillMaxWidth().weight(1f))
            if (c.wFav.value) AppRowPanel(ui, "Uygulamalarım", ui.favorites + ui.top, "Favori uygulamalarını ekle.", Modifier.fillMaxWidth().weight(1f), 52.dp)
            if (c.wRecent.value) AppRowPanel(ui, "Son kullanılanlar", ui.recents, "Henüz uygulama açılmadı.", Modifier.fillMaxWidth().weight(.8f), 42.dp)
        }
    }
}

@Composable
fun TizenHome(ui: UiCtx) {
    val c = ui.cfg
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
            HLogo(34.dp)
            Text("SAMSUNG TIZEN • HAYALOS", color = LocalTheme.current.hues.a, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 10.dp))
            Spacer(Modifier.weight(1f)); StatusIcons(ui); if (c.wClock.value) ClockBlock(ui, 20.sp)
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1.2f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (c.wContinue.value) ContinueWatchingPanel(ui, Modifier.weight(1f).fillMaxWidth())
                if (c.wMedia.value) MediaPanel(ui, Modifier.weight(.7f).fillMaxWidth())
            }
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (c.wWeather.value) WeatherPanel(ui, Modifier.weight(.8f).fillMaxWidth())
                if (c.wPrayer.value) PrayerPanel(ui, Modifier.weight(1.2f).fillMaxWidth(), fullDashboard = true)
            }
        }
        if (c.wFav.value) AppRowPanel(ui, "Uygulama şeridi", (ui.favorites + ui.top + ui.apps).distinctBy { it.pkg }, "Uygulama bulunamadı.", Modifier.fillMaxWidth().height(104.dp), 42.dp)
        if (c.wDock.value) DockBar(ui, Modifier.fillMaxWidth().height(54.dp), 36.dp)
    }
}


/**
 * NOVA PRIME — widescreen-first premium TV home.
 * Large cinematic welcome surface, readable app shelf and restrained smart panels.
 */
@Composable
fun NovaPrimeHome(ui: UiCtx) {
    val c = ui.cfg
    val h = LocalTheme.current.hues
    val featuredApps = (ui.favorites + ui.top + ui.recents + ui.apps)
        .distinctBy { it.pkg }
        .take(16)

    Column(
        Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().height(52.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HLogo(38.dp)
            Spacer(Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("NOVA PRIME", color = h.a, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                Text("Eğlence dünyana hoş geldin", color = Ink.muted, fontSize = 9.sp)
            }
            Spacer(Modifier.weight(1f))
            if (c.wClock.value) ClockBlock(ui, 25.sp, dateSize = 9.sp)
            Spacer(Modifier.width(18.dp))
            StatusIcons(ui)
        }

        Row(
            Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(
                Modifier.weight(2.05f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    Modifier.weight(1f).fillMaxWidth()
                        .background(
                            Brush.linearGradient(listOf(
                                themeColor(Color(0xFF172A3C), LocalTheme.current),
                                themeColor(Color(0xFF101B2A), LocalTheme.current),
                                themeColor(Color(0xFF211D2A), LocalTheme.current)
                            )),
                            RoundedCornerShape(26.dp)
                        )
                        .padding(24.dp)
                ) {
                    Column(
                        Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("HAYALOS • SMART ENTERTAINMENT", color = h.a, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.2.sp)
                            Text(
                                greeting() + ",",
                                color = themeColor(Color(0xFFE9EDF3), LocalTheme.current),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                "Ekranının keyfini\nçıkar.",
                                color = Color.White,
                                fontSize = 35.sp,
                                lineHeight = 39.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Uygulamalarına, içeriklerine ve günlük bilgilerine tek bir merkezden ulaş.",
                                color = themeColor(Color(0xFFB8C4D2), LocalTheme.current),
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlassButton("Uygulamaları keşfet", Icons.Rounded.PlayArrow) { ui.goApps("Tümü") }
                            Text("PREMIUM TV EXPERIENCE", color = themeColor(Color(0xFFB8C4D2), LocalTheme.current), fontSize = 8.sp, letterSpacing = 1.4.sp)
                        }
                    }
                    Box(
                        Modifier.align(Alignment.TopEnd).size(104.dp)
                            .background(
                                Brush.radialGradient(listOf(h.a.copy(alpha = 0.24f), Color.Transparent)),
                                RoundedCornerShape(52.dp)
                            )
                    )
                }

                Panel(Modifier.fillMaxWidth().height(132.dp), "UYGULAMALARIN") {
                    if (featuredApps.isEmpty()) {
                        Text("Uygulamalar yükleniyor…", color = Ink.muted, fontSize = 11.sp)
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(featuredApps, key = { it.pkg }) { app ->
                                AppTile(app, ui, 58.dp)
                            }
                        }
                    }
                }
            }

            Column(
                Modifier.weight(0.92f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (c.wWeather.value) {
                    WeatherPanel(ui, Modifier.fillMaxWidth().weight(0.9f), forecast = true)
                }
                if (c.wPrayer.value) {
                    PrayerPanel(ui, Modifier.fillMaxWidth().weight(1.1f), fullDashboard = true)
                }
                if (c.wMedia.value) {
                    MediaPanel(ui, Modifier.fillMaxWidth().height(82.dp))
                }
            }
        }

        if (c.wDock.value) {
            DockBar(ui, Modifier.fillMaxWidth().height(60.dp), 40.dp)
        }
    }
}


/** AETHER GLASS — kozmik mavi, buzlu cam katmanları ve geniş uygulama rafı. */
@Composable
fun AetherGlassHome(ui: UiCtx) {
    val c = ui.cfg
    val h = LocalTheme.current.hues
    val apps = (ui.favorites + ui.top + ui.recents + ui.apps).distinctBy { it.pkg }.take(14)
    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            HLogo(36.dp)
            Spacer(Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("AETHER GLASS", color = h.a, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.8.sp)
                Text("HayalOS • Akıllı eğlence merkezi", color = Ink.muted, fontSize = 9.sp)
            }
            Spacer(Modifier.weight(1f))
            if (c.wClock.value) ClockBlock(ui, 25.sp, dateSize = 9.sp)
            Spacer(Modifier.width(14.dp))
            StatusIcons(ui)
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(2.25f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f).fillMaxWidth().background(
                    Brush.linearGradient(listOf(themeColor(Color(0xCC12365D), LocalTheme.current), themeColor(Color(0xAA0B1B35), LocalTheme.current), themeColor(Color(0x882E4D79), LocalTheme.current))),
                    RoundedCornerShape(26.dp)
                ).padding(24.dp)) {
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("HAYALOS • BEYOND THE SCREEN", color = h.a, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                            Text(greeting() + ",", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Light)
                            Text("Yeni dünyaları keşfet.\nEğlencenin merkezine geç.", color = themeColor(Color(0xFFD7E8FA), LocalTheme.current), fontSize = 15.sp, lineHeight = 21.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlassButton("Keşfet", Icons.Rounded.PlayArrow) { ui.goApps("Tümü") }
                            Text("✦   Kişisel eğlence alanın", color = themeColor(Color(0xFFB8DFFF), LocalTheme.current), fontSize = 11.sp)
                        }
                    }
                }
                Panel(Modifier.fillMaxWidth().height(112.dp), "Uygulamalar", "Tümünü gör", { ui.goApps("Tümü") }, pad = 10.dp) {
                    if (apps.isEmpty()) Text("Uygulamalar burada görünecek.", color = Ink.muted, fontSize = 10.sp)
                    else LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) { items(apps, key = { it.pkg }) { AppTile(it, ui, 54.dp) } }
                }
            }
            Column(Modifier.weight(0.92f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (c.wWeather.value) WeatherPanel(ui, Modifier.weight(0.9f).fillMaxWidth(), forecast = true)
                if (c.wPrayer.value) PrayerPanel(ui, Modifier.weight(1.1f).fillMaxWidth())
                if (c.wMedia.value) MediaPanel(ui, Modifier.fillMaxWidth().height(76.dp))
            }
        }
        if (c.wDock.value) DockBar(ui, Modifier.fillMaxWidth().height(56.dp), 38.dp)
    }
}

/** NOIR LUXE — OLED siyahı, sıcak altın vurgular ve editoryal sinema düzeni. */
@Composable
fun NoirLuxeHome(ui: UiCtx) {
    val c = ui.cfg
    val h = LocalTheme.current.hues
    Column(Modifier.fillMaxSize().padding(horizontal = 26.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            HLogo(34.dp)
            Spacer(Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("NOIR  /  LUXE", color = h.a, fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 3.4.sp)
                Text("Daha rafine bir izleme deneyimi", color = Ink.muted, fontSize = 9.sp)
            }
            Spacer(Modifier.weight(1f))
            StatusIcons(ui)
            Spacer(Modifier.width(18.dp))
            if (c.wClock.value) ClockBlock(ui, 26.sp, dateSize = 9.sp)
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(Modifier.weight(2f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1f).fillMaxWidth().background(
                    Brush.linearGradient(listOf(themeColor(Color(0xFF292116), LocalTheme.current), themeColor(Color(0xFF11100E), LocalTheme.current), themeColor(Color(0xFF080808), LocalTheme.current))),
                    RoundedCornerShape(18.dp)
                ).padding(26.dp)) {
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                        Text("HAYALOS  •  PRIVATE CINEMA", color = h.a, fontSize = 9.sp, letterSpacing = 2.4.sp, fontWeight = FontWeight.Bold)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Zarafetin\nyeni ekranı.", color = themeColor(Color(0xFFF5F0E7), LocalTheme.current), fontSize = 30.sp, fontWeight = FontWeight.Light, lineHeight = 34.sp)
                            Text("Seçkin içerikler, tek bir kusursuz deneyimde.", color = themeColor(Color(0xFFC9C0B2), LocalTheme.current), fontSize = 12.sp)
                        }
                        GlassButton("Keşfet", Icons.Rounded.PlayArrow) { ui.goApps("Tümü") }
                    }
                }
                Row(Modifier.fillMaxWidth().height(104.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (c.wFav.value) AppRowPanel(ui, "Seçkin uygulamalar", ui.favorites, noFav, Modifier.weight(1.2f).fillMaxHeight(), 42.dp, "Tümünü gör") { ui.goApps("Favoriler") }
                    if (c.wRecent.value) AppRowPanel(ui, "Son izlenenler", ui.recents, noRecent, Modifier.weight(1f).fillMaxHeight(), 42.dp)
                }
            }
            Column(Modifier.weight(0.95f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (c.wWeather.value) WeatherPanel(ui, Modifier.weight(0.9f).fillMaxWidth())
                if (c.wPrayer.value) PrayerPanel(ui, Modifier.weight(1.1f).fillMaxWidth())
                if (c.wMedia.value) MediaPanel(ui, Modifier.fillMaxWidth().height(76.dp))
            }
        }
        if (c.wDock.value) DockBar(ui, Modifier.fillMaxWidth().height(56.dp), 38.dp)
    }
}


/**
 * Mevcut afiş bölümünün sınırları içinde eşit iki sütunlu medya keşif alanı.
 * Sol: değişken medya afişi ve yayın uygulamaları. Sağ: üç satır, satır başına üç içerik.
 */
@Composable
private fun AutoAppShowcaseBanner(ui: UiCtx, modifier: Modifier = Modifier) {
    val media = ui.live.media
    val last = ui.live.lastMedia
    val sourceApps = (ui.favorites + ui.top + ui.recents + ui.apps)
        .distinctBy { it.pkg }
        .filter { app ->
            val key = (app.label + " " + app.pkg).lowercase()
            listOf("netflix", "disney", "prime", "amazon", "exxen", "stremio", "cloudstream",
                "nuvi", "inat", "tv mate", "tvmate", "youtube", "tiktok", "facebook",
                "instagram", "twitter", "x.com").any { key.contains(it) }
        }

    Row(
        modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                Modifier.weight(1f).fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.linearGradient(listOf(themeColor(Color(0xFF263D59), LocalTheme.current), themeColor(Color(0xFF101923), LocalTheme.current), themeColor(Color(0xFF172B42), LocalTheme.current))))
                    .border(1.dp, themeColor(Color(0x44FFFFFF), LocalTheme.current), RoundedCornerShape(20.dp))
                    .clickable {
                        val packageName = last?.packageName
                        packageName?.let { pkg -> ui.apps.firstOrNull { it.pkg == pkg }?.let(ui.open) }
                    }
                    .focusable()
                    .padding(14.dp)
            ) {
                if (media?.art != null) {
                    androidx.compose.foundation.Image(
                        media.art, null,
                        Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp))
                    )
                    Box(Modifier.fillMaxSize().background(
                        Brush.verticalGradient(listOf(themeColor(Color(0x11000000), LocalTheme.current), themeColor(Color(0xDD07111D), LocalTheme.current)))
                    ))
                }
                Column(
                    Modifier.align(Alignment.BottomStart).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text("ÖNE ÇIKAN İÇERİK", color = themeColor(Color(0xFFB9D8FA), LocalTheme.current), fontSize = 8.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                    Text(
                        media?.title ?: last?.title ?: "Medya keşfet",
                        color = Color.White, fontSize = 20.sp, lineHeight = 23.sp,
                        fontWeight = FontWeight.Bold, maxLines = 2
                    )
                    Text(
                        media?.app ?: last?.app ?: "Bağlı uygulamalardaki içerikler burada görünecek",
                        color = themeColor(Color(0xFFD0DCE9), LocalTheme.current), fontSize = 9.sp, maxLines = 1
                    )
                }
                if (media == null && last == null) {
                    Icon(Icons.Rounded.PlayArrow, null, tint = themeColor(Color(0xFFB9D8FA), LocalTheme.current),
                        modifier = Modifier.align(Alignment.Center).size(48.dp))
                }
            }

            Column(
                Modifier.fillMaxWidth().height(88.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(themeColor(Color(0xCC142235), LocalTheme.current))
                    .border(1.dp, themeColor(Color(0x33FFFFFF), LocalTheme.current), RoundedCornerShape(16.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text("İÇERİK UYGULAMALARI", color = themeColor(Color(0xFFB9D8FA), LocalTheme.current), fontSize = 8.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
                if (sourceApps.isEmpty()) {
                    Text("Desteklenen yayın veya video uygulaması bulunamadı.", color = themeColor(Color(0xFFD0DCE9), LocalTheme.current), fontSize = 9.sp, maxLines = 2)
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(sourceApps, key = { it.pkg }) { app -> TvOsAppTile(app, ui, compact = true) }
                    }
                }
            }
        }

        Column(
            Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MediaDiscoveryRow(Modifier.weight(1f), "SON EKLENEN FİLMLER", emptyHint = "Film kataloğu bağlandığında içerikler burada listelenecek.")
            MediaDiscoveryRow(Modifier.weight(1f), "SON EKLENEN DİZİLER", emptyHint = "Dizi kataloğu bağlandığında içerikler burada listelenecek.")
            MediaDiscoveryRow(
                Modifier.weight(1f), "SON İZLENEN İÇERİKLER",
                titles = listOfNotNull(media?.title, last?.title).distinct().take(3),
                emptyHint = "Desteklenen medya oturumlarından gelen izleme geçmişi burada görünecek."
            )
        }
    }
}

@Composable
private fun MediaDiscoveryRow(
    modifier: Modifier = Modifier,
    heading: String,
    titles: List<String> = emptyList(),
    emptyHint: String
) {
    Column(
        modifier.fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(themeColor(Color(0xCC142235), LocalTheme.current))
            .border(1.dp, themeColor(Color(0x33FFFFFF), LocalTheme.current), RoundedCornerShape(16.dp))
            .padding(9.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(heading, color = themeColor(Color(0xFFB9D8FA), LocalTheme.current), fontSize = 8.sp, letterSpacing = 1.1.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(3) { index ->
                Column(
                    Modifier.weight(1f).fillMaxHeight()
                        .clip(RoundedCornerShape(9.dp))
                        .background(themeColor(Color(0xFF26384D), LocalTheme.current))
                        .padding(5.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        if (titles.getOrNull(index) != null) Icons.Rounded.PlayArrow else Icons.Rounded.Apps,
                        null, tint = themeColor(Color(0xFFB9D8FA), LocalTheme.current), modifier = Modifier.size(18.dp)
                    )
                    Text(
                        titles.getOrNull(index) ?: if (index == 0) emptyHint else "Kaynak bekleniyor",
                        color = Color.White, fontSize = 7.sp, maxLines = 2,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }
}

/** Sinematik TV ana ekranı: geniş otomatik afiş, medya ve zengin namaz paneli. */
@Composable
fun CinematicTvHome(ui: UiCtx) {
    val c = ui.cfg
    Column(Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth().height(46.dp), verticalAlignment = Alignment.CenterVertically) {
            HLogo(34.dp)
            Spacer(Modifier.width(13.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("HAYALOS", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                Text("CINEMATIC HOME", color = LocalTheme.current.hues.a, fontSize = 8.sp, letterSpacing = 2.5.sp)
            }
            Spacer(Modifier.weight(1f))
            if (c.wClock.value) ClockBlock(ui, 24.sp, dateSize = 9.sp)
            Spacer(Modifier.width(14.dp))
            StatusIcons(ui)
        }
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            AutoAppShowcaseBanner(ui, Modifier.weight(1.65f).fillMaxHeight())
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (c.wContinue.value) ContinueWatchingPanel(ui, Modifier.weight(1.05f).fillMaxWidth())
                else Panel(Modifier.weight(1.05f).fillMaxWidth(), "MEDYA MERKEZİ") {
                    Text("İzlemeye hazır mısın?", color = Ink.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text("Medya uygulamalarındaki içeriklerin burada görünür.", color = Ink.muted, fontSize = 10.sp)
                }
                if (c.wWeather.value) WeatherPanel(ui, Modifier.weight(.62f).fillMaxWidth())
                if (c.wPrayer.value) PrayerPanel(ui, Modifier.weight(1.2f).fillMaxWidth(), fullDashboard = true, expanded = true)
            }
        }
        Row(Modifier.fillMaxWidth().height(62.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (c.wDock.value) DockBar(ui, Modifier.weight(1f).fillMaxHeight(), 42.dp)
            GlassButton("Ara", Icons.Rounded.Search) { ui.go("search") }
            GlassButton("Kontrol", Icons.Rounded.Tune) { ui.go("control") }
            GlassButton("Ayarlar", Icons.Rounded.Settings) { ui.go("settings") }
        }
    }
}


@Composable
private fun ControlRoomProfile() {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("hayalos_control_room_profile", android.content.Context.MODE_PRIVATE) }
    var photoUri by remember { androidx.compose.runtime.mutableStateOf(prefs.getString("photo_uri", null)) }
    var displayName by remember { androidx.compose.runtime.mutableStateOf(prefs.getString("display_name", "") ?: "") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            photoUri = uri.toString()
            prefs.edit().putString("photo_uri", photoUri).apply()
        }
    }
    val profileBitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, photoUri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                photoUri?.let { saved ->
                    context.contentResolver.openInputStream(Uri.parse(saved))?.use { stream ->
                        BitmapFactory.decodeStream(stream)?.asImageBitmap()
                    }
                }
            }.getOrNull()
        }
    }
    val loadedProfileBitmap = profileBitmap
    Column(
        Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Box(
            Modifier.size(100.dp)
                .clip(RoundedCornerShape(27.dp))
                .background(themeColor(Color(0xFF142B35), LocalTheme.current))
                .border(2.dp, LocalTheme.current.hues.a.copy(alpha = .85f), RoundedCornerShape(27.dp))
                .clickable { picker.launch(arrayOf("image/*")) },
            contentAlignment = Alignment.Center
        ) {
            if (loadedProfileBitmap != null) {
                Image(
                    bitmap = loadedProfileBitmap,
                    contentDescription = "Profil fotoğrafı",
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(25.dp)),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                )
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("＋", color = LocalTheme.current.hues.a, fontSize = 28.sp, fontWeight = FontWeight.Light)
                    Text("FOTOĞRAF EKLE", color = Color.White.copy(alpha = .8f), fontSize = 7.sp, letterSpacing = 1.sp)
                }
            }
        }
        BasicTextField(
            value = displayName,
            onValueChange = {
                displayName = it.take(32)
                prefs.edit().putString("display_name", displayName).apply()
            },
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 3.dp),
            decorationBox = { inner ->
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (displayName.isBlank()) {
                        Text("İsim veya marka yaz", color = themeColor(Color(0xFF91A6AE), LocalTheme.current), fontSize = 10.sp)
                    }
                    inner()
                }
            }
        )
        Text("DÜZENLEMEK İÇİN SEÇ", color = LocalTheme.current.hues.a.copy(alpha = .72f), fontSize = 6.sp, letterSpacing = 1.1.sp)
    }
}

/** Kontrol odası: sabit sol gezinme, bilgi panelleri ve geniş uygulama rafı. */
@Composable
fun ControlRoomHome(ui: UiCtx) {
    val c = ui.cfg
    Row(Modifier.fillMaxSize().padding(18.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(
            Modifier.width(174.dp).fillMaxHeight()
                .clip(RoundedCornerShape(22.dp))
                .background(themeColor(Color(0xCC08151C), LocalTheme.current))
                .border(1.dp, themeColor(Color(0x3358D6C8), LocalTheme.current), RoundedCornerShape(22.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ControlRoomProfile()
            Spacer(Modifier.height(4.dp))
            GlassButton("Ana ekran", Icons.Rounded.Apps, Modifier.fillMaxWidth()) { ui.go("home") }
            GlassButton("Ara", Icons.Rounded.Search, Modifier.fillMaxWidth()) { ui.go("search") }
            GlassButton("Kontrol merkezi", Icons.Rounded.Tune, Modifier.fillMaxWidth()) { ui.go("control") }
            // Döviz kartı, menü ile ayarlar arasındaki tüm boşluğu kullanır.
            ForexRatesWidget(Modifier.fillMaxWidth().weight(1f), compact = true)
            GlassButton("Ayarlar", Icons.Rounded.Settings, Modifier.fillMaxWidth()) { ui.go("settings") }
        }
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Row(Modifier.fillMaxWidth().height(54.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.width(112.dp), verticalArrangement = Arrangement.Center) {
                    Text("MERHABA", color = LocalTheme.current.hues.a, fontSize = 8.sp, letterSpacing = 2.5.sp)
                    Text(greeting(), color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
                }
                BreakingNewsTicker(ui, Modifier.weight(1f))
                Spacer(Modifier.weight(0.2f))
                if (c.wClock.value) ClockBlock(ui, 28.sp, dateSize = 9.sp)
                StatusIcons(ui)
            }
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                AutoAppShowcaseBanner(ui, Modifier.weight(1.35f).fillMaxHeight())
                Column(Modifier.weight(.82f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (c.wWeather.value) WeatherPanel(ui, Modifier.weight(.9f).fillMaxWidth(), forecast = true)
                    if (c.wPrayer.value) PrayerPanel(ui, Modifier.weight(1.25f).fillMaxWidth(), fullDashboard = true, expanded = true)
                    if (c.wQuran.value) QuranWidgetPanel(ui, Modifier.weight(1.1f).fillMaxWidth())
                }
            }
            Row(Modifier.fillMaxWidth().height(58.dp)) {
                if (c.wDock.value) DockBar(ui, Modifier.fillMaxWidth().fillMaxHeight(), 38.dp)
            }
        }
    }
}


/* Orbit'in yörüngesindeki kartlar gerçek film/dizi kataloğundan beslenir. */
@Composable
private fun OrbitFloatingMediaCard(item: IptvHomeItem, ui: UiCtx, accent: Color, compact: Boolean) {
    val context = LocalContext.current
    Box(Modifier.fillMaxWidth().height(if (compact) 58.dp else 78.dp)
        .clip(RoundedCornerShape(14.dp))
        .background(Brush.linearGradient(listOf(accent.copy(alpha = .38f), Color(0xDD111827), accent.copy(alpha = .24f))))
        .border(1.dp, accent.copy(alpha = .62f), RoundedCornerShape(14.dp))
        .clickable {
            IptvHomeContentRepository.requestOpen(context, item.sourceId, item.id)
            ui.go("iptv")
        }) {
        if (item.logo.startsWith("https://") || item.logo.startsWith("http://")) {
            AsyncImage(model = item.logo, contentDescription = item.title, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color(0xAA070A12), Color(0x22101420), Color(0xCC070A12)))))
        }
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(item.title, color = Color.White, fontSize = if (compact) 8.sp else 10.sp,
                fontWeight = FontWeight.SemiBold, maxLines = 2)
            Text(listOf(item.kind.uppercase(), item.releaseYear, item.genre).filter { it.isNotBlank() }.joinToString(" • "),
                color = Color(0xFFD4D9E4), fontSize = 7.sp, maxLines = 1)
        }
    }
}

/* Orbit ve Minimal Beyaz: diğer temalardan bağımsız, tema kimliğine özel ana ekranlar. */
@Composable
fun OrbitThemeHome(ui: UiCtx) {
    val context = LocalContext.current
    val media = ui.live.media
    val catalog = remember(context) { IptvHomeContentRepository.read(context) }
    val orbitItems = catalog.filter { it.kind == "movie" || it.kind == "series" }.distinctBy { it.id }.take(5)
    val posterTitle = media?.title ?: ui.live.lastMedia?.title
    val posterUrl by produceState<String?>(null, posterTitle) {
        value = withContext(Dispatchers.IO) { posterTitle?.let { HayalPosterRepository.findPoster(context, it) } }
    }
    val recents = (ui.favorites + ui.recents + ui.apps).distinctBy { it.pkg }
    val videoApps = recents.filter { app ->
        val key = (app.label + " " + app.pkg).lowercase()
        listOf("netflix", "disney", "prime", "amazon", "youtube", "exxen", "stremio", "hulu", "cloudstream", "inat", "tvmate").any(key::contains)
    }.take(8)
    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF05050B))) {
        val narrow = maxWidth < 760.dp
        val portrait = maxHeight > maxWidth
        Column(Modifier.fillMaxSize().padding(if (portrait || narrow) 8.dp else 18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (portrait) {
                Row(Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(24.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF252633), Color(0xFF11121B), Color(0xFF080910))))
                    .border(1.dp, Color(0x446F718D), RoundedCornerShape(24.dp)).padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf("⌂" to "Ana ekran", "▣" to "Canlı TV", "⌕" to "Ara", "◇" to "Oyunlar", "▱" to "Kütüphane", "⚙" to "Ayarlar").forEachIndexed { index, pair ->
                        FocusBox(Modifier.size(34.dp), RoundedCornerShape(18.dp), onClick = {
                            when (index) { 0 -> ui.go("home"); 1 -> ui.go("haytv"); 2 -> ui.go("search"); 3 -> ui.go("games"); 4 -> ui.go("apps"); else -> ui.go("settings") }
                        }) { focused ->
                            Box(Modifier.fillMaxSize().background(if (focused || index == 0) Color(0x665D4B82) else Color.Transparent, RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) {
                                Text(pair.first, color = if (focused || index == 0) Color(0xFFE7D5FF) else Color(0xFFADB0C0), fontSize = 19.sp)
                            }
                        }
                    }
                }
            }
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!portrait) {
                Column(
                    Modifier.width(if (narrow) 48.dp else 64.dp).fillMaxHeight()
                        .clip(RoundedCornerShape(28.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF252633), Color(0xFF11121B), Color(0xFF080910))))
                        .border(1.dp, Color(0x446F718D), RoundedCornerShape(28.dp))
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    listOf("⌂" to "Ana ekran", "▣" to "Canlı TV", "⌕" to "Ara", "◇" to "Oyunlar", "▱" to "Kütüphane", "⚙" to "Ayarlar").forEachIndexed { index, pair ->
                        FocusBox(Modifier.size(if (narrow) 34.dp else 42.dp), RoundedCornerShape(22.dp), onClick = {
                            when (index) { 0 -> ui.go("home"); 1 -> ui.go("haytv"); 2 -> ui.go("search"); 3 -> ui.go("games"); 4 -> ui.go("apps"); else -> ui.go("settings") }
                        }) { focused ->
                            Box(Modifier.fillMaxSize().background(if (focused || index == 0) Color(0x665D4B82) else Color.Transparent, RoundedCornerShape(22.dp)), contentAlignment = Alignment.Center) {
                                Text(pair.first, color = if (focused || index == 0) Color(0xFFE7D5FF) else Color(0xFFADB0C0), fontSize = 21.sp)
                            }
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Text("ORBIT", color = Color(0xFFB4A3D2), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth().height(42.dp), verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.weight(1f))
                    Box(Modifier.size(if (narrow) 27.dp else 34.dp).clip(RoundedCornerShape(50))
                        .background(Brush.linearGradient(listOf(Color(0xFF655B7B), Color(0xFF242333))))
                        .border(1.dp, Color(0x668F7BB7), RoundedCornerShape(50)), contentAlignment = Alignment.Center) {
                        Text("A", color = Color(0xFFE8DDF7), fontSize = 10.sp, fontWeight = FontWeight.Medium)
                    }
                    if (ui.cfg.wWeather.value) WeatherPanel(ui, Modifier.width(if (narrow) 100.dp else 150.dp).height(38.dp), editable = false)
                    Spacer(Modifier.width(8.dp))
                    if (ui.cfg.wClock.value) ClockBlock(ui, if (narrow) 14.sp else 18.sp, dateSize = 7.sp)
                }
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    val orbitContentWidth = maxWidth
                    val orbitContentHeight = maxHeight
                    val cardWidth = if (narrow) orbitContentWidth * .78f else orbitContentWidth * .40f
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                            val cx = size.width * .5f; val cy = size.height * .48f
                            val r = minOf(size.width, size.height) * .36f
                            drawCircle(Brush.radialGradient(listOf(Color(0x665C3C9B), Color.Transparent), Offset(cx, cy), r * 1.8f), r * 1.8f, Offset(cx, cy))
                            drawOval(Color(0x557C6AAE), topLeft = Offset(size.width * .04f, size.height * .20f),
                                size = androidx.compose.ui.geometry.Size(size.width * .92f, size.height * .60f),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.2.dp.toPx()))
                            repeat(4) { i ->
                                drawCircle(Color(0x778F7BC0).copy(alpha = .48f - i * .075f), r * (1f - i * .15f), Offset(cx, cy),
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = (2.2f + i * .8f).dp.toPx()))
                            }
                        }
                        Box(Modifier.width(cardWidth).fillMaxHeight(.64f).clip(RoundedCornerShape(22.dp))
                            .background(Brush.linearGradient(listOf(Color(0xFF24223A), Color(0xFF111827), Color(0xFF332442))))
                            .border(1.dp, Color(0x88B9A0E5), RoundedCornerShape(22.dp))) {
                            if (media?.art != null) Image(media.art, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            else if (posterUrl != null) AsyncImage(model = posterUrl, contentDescription = posterTitle, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            else if (orbitItems.getOrNull(4)?.logo?.startsWith("http") == true) AsyncImage(model = orbitItems[4].logo, contentDescription = orbitItems[4].title, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xCC080B16), Color(0x22202B46), Color(0xDD080B16)))))
                            Column(Modifier.fillMaxSize().padding(if (narrow) 9.dp else 15.dp), verticalArrangement = Arrangement.SpaceBetween) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("İZLEMEYE DEVAM ET", color = Color(0xFFD1C0E8), fontSize = 8.sp, letterSpacing = 1.1.sp)
                                    Text(media?.title ?: ui.live.lastMedia?.title ?: orbitItems.getOrNull(4)?.title ?: "Orbit", color = Color.White, fontSize = if (narrow) 17.sp else 25.sp, fontWeight = FontWeight.Medium, maxLines = 2)
                                    Text(media?.artist ?: media?.app ?: orbitItems.getOrNull(4)?.let { listOf(it.releaseYear, it.genre).filter(String::isNotBlank).joinToString(" • ") }.orEmpty().ifBlank { "Kaldığın yerden devam et" }, color = Color(0xFFD0D3E0), fontSize = 8.sp)
                                }
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    FocusBox(Modifier.size(if (narrow) 29.dp else 36.dp).clip(RoundedCornerShape(50)).background(Color(0xFFECEAF3)),
                                        RoundedCornerShape(50), onClick = {
                                            if (media != null) runCatching { media.controller.transportControls.play() }
                                            else orbitItems.getOrNull(4)?.let { IptvHomeContentRepository.requestOpen(context, it.sourceId, it.id); ui.go("iptv") }
                                        }) {
                                        Icon(Icons.Rounded.PlayArrow, null, tint = Color(0xFF202033), modifier = Modifier.size(19.dp))
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(orbitItems.getOrNull(4)?.title ?: "Devam et", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                        Text(media?.app ?: orbitItems.getOrNull(4)?.releaseYear ?: "Film • Dizi", color = Color(0xFFD0D3E0), fontSize = 7.sp)
                                    }
                                    Box(Modifier.clip(RoundedCornerShape(20.dp)).background(Color(0x553D3653)).padding(horizontal = 8.dp, vertical = 5.dp)) {
                                        Text(if (media != null) "ŞİMDİ" else "▶", color = Color(0xFFF2EAFB), fontSize = 8.sp)
                                    }
                                }
                            }
                        }
                        if (!narrow) {
                            Column(Modifier.align(Alignment.CenterStart).width(orbitContentWidth * .22f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                orbitItems.take(2).forEach { item -> OrbitFloatingMediaCard(item, ui, Color(0xFF69C9C5), narrow) }
                                if (orbitItems.isEmpty()) Text("Film ve dizilerin burada görünür.", color = Color(0xFFB5C5D5), fontSize = 9.sp)
                            }
                            Column(Modifier.align(Alignment.CenterEnd).width(orbitContentWidth * .22f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                orbitItems.drop(2).take(2).forEach { item -> OrbitFloatingMediaCard(item, ui, Color(0xFFC69BEA), narrow) }
                                if (orbitItems.size <= 2) Text("Kütüphanen", color = Color(0xFFC8BFD4), fontSize = 9.sp)
                            }
                        }
                    }
                }
                var selectedMood by remember { mutableIntStateOf(0) }
                Row(Modifier.fillMaxWidth().height(if (narrow) 46.dp else 54.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    val moods = listOf("☾  Bu Gece", "♧  Aile", "◎  Odak", "⌁  Spor")
                    moods.forEachIndexed { i, label ->
                        FocusBox(Modifier.padding(horizontal = 3.dp).clip(RoundedCornerShape(22.dp))
                            .background(if (selectedMood == i) Color(0xFFE4D4F6) else Color(0x332C2940))
                            .border(1.dp, Color(0x447F7197), RoundedCornerShape(22.dp))
                            .padding(horizontal = if (narrow) 8.dp else 14.dp, vertical = 8.dp),
                            RoundedCornerShape(22.dp), onClick = { selectedMood = i }) {
                            Text(label, color = if (selectedMood == i) Color(0xFF302342) else Color(0xFFD9D2E7), fontSize = if (narrow) 8.sp else 9.sp)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().height(if (narrow) 22.dp else 28.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(4.dp)).background(Color(0x553D3457))) {
                        Box(Modifier.fillMaxWidth((selectedMood + 1) / 4f).fillMaxHeight().clip(RoundedCornerShape(4.dp))
                            .background(Brush.horizontalGradient(listOf(Color(0xFF9A7CCB), Color(0xFFE4B6F4)))))
                    }
                    Text("✦  Ruh hâli: ${listOf("Rahat Gece", "Aile Zamanı", "Odak", "Enerji")[selectedMood]}", color = Color(0xFFB9A7D5), fontSize = if (narrow) 7.sp else 9.sp)
                    Box(Modifier.size(if (narrow) 30.dp else 42.dp).clip(RoundedCornerShape(50))
                        .background(Brush.radialGradient(listOf(Color(0xFFE9D8FF), Color(0xFF73559B), Color(0x332B2142))))
                        .border(1.dp, Color(0x99C6A5EA), RoundedCornerShape(50))
                        .clickable { ui.go("search") }, contentAlignment = Alignment.Center) {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                            listOf(7, 12, 19, 25, 17, 11, 6).forEach { bar ->
                                Box(Modifier.width(2.dp).height((if (narrow) bar * .65f else bar.toFloat()).dp)
                                    .clip(RoundedCornerShape(3.dp)).background(Color(0xFFF5E8FF)))
                            }
                        }
                    }
                }

            }
            }
        }
    }
}

@Composable
fun MinimalWhiteThemeHome(ui: UiCtx) {
    val c = ui.cfg
    val context = LocalContext.current
    val media = ui.live.media
    val catalog = remember(context) { IptvHomeContentRepository.read(context) }
    val continueItems = catalog.filter { it.kind == "movie" || it.kind == "series" }.distinctBy { it.id }.take(3)
    val posterTitle = media?.title ?: ui.live.lastMedia?.title
    val posterUrl by produceState<String?>(null, posterTitle) {
        value = withContext(Dispatchers.IO) { posterTitle?.let { HayalPosterRepository.findPoster(context, it) } }
    }
    val allApps = (ui.favorites + ui.recents + ui.apps).distinctBy { it.pkg }
    val suggestions = allApps.filter { app ->
        val key = (app.label + " " + app.pkg).lowercase()
        listOf("disney", "netflix", "youtube", "spotify", "prime", "amazon", "exxen", "stremio", "hulu").any(key::contains)
    }.take(8)
    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFFF8F9FB))) {
        val narrow = maxWidth < 760.dp
        Column(Modifier.fillMaxSize().padding(horizontal = if (narrow) 12.dp else 28.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(Modifier.fillMaxWidth().height(42.dp), verticalAlignment = Alignment.CenterVertically) {
                if (c.wClock.value) ClockBlock(ui, if (narrow) 20.sp else 26.sp, dateSize = 8.sp)
                Spacer(Modifier.weight(1f))
                LazyRow(Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    items(listOf("Ana Ekran", "Keşfet", "Kütüphane", "Uygulamalar", "Ayarlar")) { label ->
                        val i = listOf("Ana Ekran", "Keşfet", "Kütüphane", "Uygulamalar", "Ayarlar").indexOf(label)
                        FocusBox(Modifier.padding(horizontal = 3.dp).clip(RoundedCornerShape(20.dp)).background(if (i == 0) Color(0xFFE5E8EC) else Color.Transparent).padding(horizontal = if (narrow) 5.dp else 12.dp, vertical = 7.dp), RoundedCornerShape(20.dp), onClick = {
                            when (i) { 0 -> ui.go("home"); 1 -> ui.goApps("Tümü"); 2 -> ui.go("recent"); 3 -> ui.go("apps"); else -> ui.go("settings") }
                        }) { focused ->
                            Text(label, color = if (focused) Color(0xFF17202A) else Color(0xFF606A74), fontSize = if (narrow) 8.sp else 11.sp, fontWeight = if (focused) FontWeight.SemiBold else FontWeight.Normal)
                        }
                    }
                }
                Box(Modifier.size(28.dp).clip(RoundedCornerShape(50)).background(Color(0xFFE9ECEF)), contentAlignment = Alignment.Center) { Text("A", color = Color(0xFF66717B), fontSize = 11.sp) }
            }
            Row(Modifier.fillMaxWidth().height(if (narrow) 90.dp else 128.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (c.wWeather.value) {
                    Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(18.dp)).background(Color(0xFFF0F1F3)).padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        Text("Hava Durumu", color = Color(0xFF707983), fontSize = 10.sp)
                        val weather = ui.live.weather
                        if (weather != null) {
                            Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${weather.temp}°", color = Color(0xFF343A40), fontSize = if (narrow) 25.sp else 38.sp, fontWeight = FontWeight.Light)
                                    Text(wxText(weather.code), color = Color(0xFF343A40), fontSize = 9.sp)
                                    Text(ui.city.name, color = Color(0xFF69737D), fontSize = 8.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text("Y: ${weather.days.firstOrNull()?.max ?: weather.temp}°", color = Color(0xFF5C6670), fontSize = 7.sp)
                                        Text("D: ${weather.days.firstOrNull()?.min ?: weather.temp}°", color = Color(0xFF5C6670), fontSize = 7.sp)
                                    }
                                }
                                AnimatedWeatherGlyph(weather.code, Color(0xFF7D8790), Modifier.size(if (narrow) 36.dp else 58.dp))
                            }
                        } else {
                            Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                Text(if (ui.live.weatherFailed) "Hava verisi alınamadı" else "Hava yükleniyor…", color = Color(0xFF606A74), fontSize = 10.sp)
                            }
                        }
                    }
                }
                if (!narrow) {
                    Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(18.dp)).background(Color(0xFFF0F1F3)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Takvim", color = Color(0xFF707983), fontSize = 10.sp)
                        Text(SimpleDateFormat("MMMM yyyy", Locale("tr")).format(Date()).replaceFirstChar { it.uppercase() }, color = Color(0xFF20262D), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        val calendar = java.util.Calendar.getInstance()
                        val today = calendar.get(java.util.Calendar.DAY_OF_MONTH)
                        val firstDay = (calendar.clone() as java.util.Calendar).apply { set(java.util.Calendar.DAY_OF_MONTH, 1) }
                        val offset = (firstDay.get(java.util.Calendar.DAY_OF_WEEK) + 5) % 7
                        val daysInMonth = firstDay.getActualMaximum(java.util.Calendar.DAY_OF_MONTH)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz").forEach { day ->
                                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { Text(day, color = Color(0xFF7C858E), fontSize = 7.sp) }
                            }
                        }
                        repeat(6) { week ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                repeat(7) { weekday ->
                                    val day = week * 7 + weekday - offset + 1
                                    Box(Modifier.weight(1f).height(14.dp).clip(RoundedCornerShape(20.dp))
                                        .background(if (day == today && day in 1..daysInMonth) Color(0xFFDDE8F3) else Color.Transparent),
                                        contentAlignment = Alignment.Center) {
                                        Text(if (day in 1..daysInMonth) day.toString() else "", color = Color(0xFF28313A), fontSize = 8.sp)
                                    }
                                }
                            }
                        }
                        Text("• Bugün: $today", color = Color(0xFF606A74), fontSize = 8.sp)
                    }
                }
            }
            Text("İzlemeye Devam Et", color = Color(0xFF242B32), fontSize = if (narrow) 14.sp else 18.sp, fontWeight = FontWeight.Medium)
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                repeat(if (narrow) 2 else 3) { index ->
                    val catalogItem = continueItems.getOrNull(index)
                    val title = when (index) {
                        0 -> ui.live.media?.title ?: ui.live.lastMedia?.title ?: catalogItem?.title ?: "Son izlenen içerik"
                        else -> catalogItem?.title ?: suggestions.getOrNull(index - 1)?.label ?: "Medya kitaplığın"
                    }
                    Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(16.dp)).background(Color(0xFFF0F1F3))
                        .clickable {
                            if (index == 0 && ui.live.media != null) runCatching { ui.live.media!!.controller.transportControls.play() }
                            else if (catalogItem != null) {
                                IptvHomeContentRepository.requestOpen(context, catalogItem.sourceId, catalogItem.id)
                                ui.go("iptv")
                            } else suggestions.getOrNull((index - 1).coerceAtLeast(0))?.let(ui.open) ?: ui.go("recent")
                        }.padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(12.dp)).background(Color(0xFFDDE2E7)), contentAlignment = Alignment.Center) {
                            val art = ui.live.media?.art
                            val fallbackApp = suggestions.getOrNull(index)
                            if (art != null && index == 0) Image(art, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            else if (catalogItem?.logo?.startsWith("http") == true) AsyncImage(model = catalogItem.logo, contentDescription = catalogItem.title, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            else if (index == 0 && posterUrl != null) AsyncImage(model = posterUrl, contentDescription = posterTitle, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            else if (fallbackApp != null) Image(rememberAppIcon(fallbackApp), fallbackApp.label, Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)))
                            else Text("▶", color = Color(0xFF77838E), fontSize = 22.sp)
                        }
                        Text(title, color = Color(0xFF222A31), fontSize = 10.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                        Text(if (index == 0 && media != null) "Devam et" else listOf(catalogItem?.releaseYear, catalogItem?.genre).filterNotNull().filter { it.isNotBlank() }.joinToString(" • ").ifBlank { if (index == 0) "Devam et" else "Kütüphaneyi aç" }, color = Color(0xFF69747E), fontSize = 8.sp, maxLines = 1)
                    }
                }
            }
            Text("Önerilenler", color = Color(0xFF242B32), fontSize = if (narrow) 14.sp else 18.sp, fontWeight = FontWeight.Medium)
            if (suggestions.isNotEmpty()) {
                LazyRow(Modifier.fillMaxWidth().height(if (narrow) 62.dp else 86.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(suggestions, key = { it.pkg }) { app ->
                        Column(Modifier.width(if (narrow) 92.dp else 148.dp).fillMaxHeight().clip(RoundedCornerShape(14.dp)).background(Color(0xFFF0F1F3)).clickable { ui.open(app) }.padding(7.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Image(rememberAppIcon(app), app.label, Modifier.size(if (narrow) 28.dp else 38.dp).clip(RoundedCornerShape(8.dp)))
                            Text(app.label, color = Color(0xFF20262D), fontSize = 10.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                        }
                    }
                }
            } else {
                Text("Öneriler, cihazında yüklü uyumlu uygulamalardan oluşturulur.", color = Color(0xFF737E88), fontSize = 9.sp)
            }
            if (c.wDock.value) DockBar(ui, Modifier.fillMaxWidth().height(if (narrow) 48.dp else 54.dp), 34.dp)
        }
    }
}
