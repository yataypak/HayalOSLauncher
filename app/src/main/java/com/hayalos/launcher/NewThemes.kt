package com.hayalos.launcher

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun HorizonHome(ui: UiCtx) {
    val c = ui.cfg
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            HLogo(34.dp); Spacer(Modifier.width(16.dp))
            if (c.wClock.value) ClockBlock(ui, 28.sp, dateSize = 9.sp)
            Spacer(Modifier.weight(1f)); StatusIcons(ui)
        }
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1.6f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (c.wContinue.value) ContinueWatchingPanel(ui, Modifier.weight(1f).fillMaxWidth())
                if (c.wQuran.value) QuranWidgetPanel(ui, Modifier.weight(1f).fillMaxWidth())
            }
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (c.wWeather.value) WeatherPanel(ui, Modifier.weight(1f).fillMaxWidth())
                if (c.wPrayer.value) PrayerPanel(ui, Modifier.weight(1.2f).fillMaxWidth(), fullDashboard = true)
            }
        }
        Row(Modifier.fillMaxWidth().height(86.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (c.wRecent.value) AppRowPanel(ui, "Son kullanılanlar", ui.recents, "Henüz uygulama açılmadı.", Modifier.weight(1f).fillMaxHeight(), 34.dp)
            if (c.wFav.value) AppRowPanel(ui, "Favoriler", ui.favorites, "Henüz favori yok.", Modifier.weight(1f).fillMaxHeight(), 34.dp)
        }
        if (c.wDock.value) DockBar(ui, Modifier.fillMaxWidth().height(58.dp), 38.dp)
    }
}

@Composable
fun AtlasHome(ui: UiCtx) {
    val c = ui.cfg
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            HLogo(40.dp); Spacer(Modifier.width(12.dp))
            Column { Text("ATLAS", color = LocalTheme.current.hues.a, fontSize = 10.sp, letterSpacing = 4.sp); Text("Eğlence ve yaşam merkezi", color = Ink.muted, fontSize = 9.sp) }
            Spacer(Modifier.weight(1f)); StatusIcons(ui)
        }
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1.15f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (c.wClock.value) Panel(Modifier.weight(.8f).fillMaxWidth(), "BUGÜN") { ClockBlock(ui, 54.sp, dateSize = 12.sp) }
                if (c.wWeather.value) WeatherPanel(ui, Modifier.weight(1f).fillMaxWidth(), forecast = true)
            }
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (c.wPrayer.value) PrayerPanel(ui, Modifier.weight(1.25f).fillMaxWidth(), fullDashboard = true)
                if (c.wQuran.value) QuranWidgetPanel(ui, Modifier.weight(1f).fillMaxWidth())
            }
        }
        if (c.wDock.value) DockBar(ui, Modifier.fillMaxWidth().height(64.dp), 42.dp)
    }
}

@Composable
fun ZenHome(ui: UiCtx) {
    val c = ui.cfg
    Column(Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("SAKİN • DENGELİ • ODAKLI", color = LocalTheme.current.hues.a, fontSize = 9.sp, letterSpacing = 3.sp)
                if (c.wClock.value) ClockBlock(ui, 42.sp, dateSize = 10.sp)
            }
            Spacer(Modifier.weight(1f)); StatusIcons(ui)
        }
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (c.wQuran.value) QuranWidgetPanel(ui, Modifier.weight(1.05f).fillMaxHeight())
            if (c.wPrayer.value) PrayerPanel(ui, Modifier.weight(1f).fillMaxHeight(), list = true, fullDashboard = true)
        }
        Row(Modifier.fillMaxWidth().height(82.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (c.wWeather.value) WeatherPanel(ui, Modifier.weight(1f).fillMaxHeight())
            if (c.wMedia.value) MediaPanel(ui, Modifier.weight(1.25f).fillMaxHeight())
        }
        if (c.wDock.value) DockBar(ui, Modifier.fillMaxWidth().height(54.dp), 36.dp)
    }
}

@Composable
fun CinemaHome(ui: UiCtx) {
    val c = ui.cfg
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(Modifier.fillMaxWidth().height(42.dp), verticalAlignment = Alignment.CenterVertically) {
            HLogo(34.dp); Spacer(Modifier.width(12.dp))
            Text("HAYALOS CINEMA", color = LocalTheme.current.hues.a, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
            Spacer(Modifier.weight(1f)); if (c.wClock.value) ClockBlock(ui, 22.sp); StatusIcons(ui)
        }
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1.55f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (c.wContinue.value) ContinueWatchingPanel(ui, Modifier.weight(1f).fillMaxWidth())
                if (c.wRecent.value) AppRowPanel(ui, "Son açılan uygulamalar", ui.recents, "Henüz uygulama açılmadı.", Modifier.weight(.8f).fillMaxWidth(), 38.dp)
            }
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (c.wFav.value) AppRowPanel(ui, "Yayın platformları", ui.favorites, "Henüz favori yok.", Modifier.weight(1f).fillMaxWidth(), 40.dp)
                if (c.wWeather.value) WeatherPanel(ui, Modifier.weight(.8f).fillMaxWidth())
            }
        }
        if (c.wDock.value) DockBar(ui, Modifier.fillMaxWidth().height(62.dp), 40.dp)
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
fun TvOs26Home(ui: UiCtx) {
    val c = ui.cfg
    val h = LocalTheme.current.hues
    val context = LocalContext.current
    val advancedPrefs = remember(context) { AdvancedPrefs(context) }
    val dockRows = advancedPrefs.dockRowsFor("tvos26")
    val apps = (ui.favorites + ui.top + ui.recents + ui.apps).distinctBy { it.pkg }.take(14)
    Column(
        Modifier.fillMaxSize().padding(horizontal = 26.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            HLogo(34.dp)
            Spacer(Modifier.width(13.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("HAYALOS", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                Text("LIQUID GLASS • TVOS 26 EDITION", color = h.a, fontSize = 8.sp, letterSpacing = 1.6.sp)
            }
            Spacer(Modifier.weight(1f))
            if (c.wClock.value) ClockBlock(ui, 25.sp, dateSize = 9.sp)
            Spacer(Modifier.width(10.dp))
            GlassButton("Ara", Icons.Rounded.Search) { ui.go("search") }
            GlassButton("Uygulamalar", Icons.Rounded.Apps) { ui.goApps("Tümü") }
            Spacer(Modifier.width(10.dp))
            StatusIcons(ui)
        }
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1.72f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                if (c.wContinue.value) ContinueWatchingPanel(ui, Modifier.weight(1.15f).fillMaxWidth())
                Panel(Modifier.weight(.85f).fillMaxWidth(), "UYGULAMALAR • FAVORİLER") {
                    if (apps.isEmpty()) {
                        Text("Uygulamalar yüklendikçe burada görünecek.", color = Ink.muted, fontSize = 11.sp)
                    } else {
                        LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(apps, key = { it.pkg }) { app -> AppTile(app, ui, 54.dp) }
                        }
                    }
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                if (c.wWeather.value) WeatherPanel(ui, Modifier.weight(.82f).fillMaxWidth(), forecast = true)
                if (c.wPrayer.value) PrayerPanel(ui, Modifier.weight(1.12f).fillMaxWidth(), fullDashboard = true)
                if (c.wMedia.value) MediaPanel(ui, Modifier.weight(.72f).fillMaxWidth())
            }
        }
        Row(Modifier.fillMaxWidth().height(78.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            if (c.wRecent.value) AppRowPanel(ui, "SON AÇILANLAR", ui.recents, "Son açılan uygulamalar burada görünür.", Modifier.weight(1f).fillMaxHeight(), 32.dp)
            if (c.wFav.value) AppRowPanel(ui, "HIZLI ERİŞİM", ui.favorites, "Favori uygulamalarını buraya ekleyebilirsin.", Modifier.weight(1f).fillMaxHeight(), 32.dp)
        }
        if (c.wDock.value) DockBar(ui, Modifier.fillMaxWidth().height(when (dockRows) { 3 -> 88.dp; 2 -> 72.dp; else -> 58.dp }), 38.dp)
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
                                Color(0xFF172A3C),
                                Color(0xFF101B2A),
                                Color(0xFF211D2A)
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
                                color = Color(0xFFE9EDF3),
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
                                color = Color(0xFFB8C4D2),
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlassButton("Uygulamaları keşfet", Icons.Rounded.PlayArrow) { ui.goApps("Tümü") }
                            Text("PREMIUM TV EXPERIENCE", color = Color(0xFFB8C4D2), fontSize = 8.sp, letterSpacing = 1.4.sp)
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
                    Brush.linearGradient(listOf(Color(0xCC12365D), Color(0xAA0B1B35), Color(0x882E4D79))),
                    RoundedCornerShape(26.dp)
                ).padding(24.dp)) {
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("HAYALOS • BEYOND THE SCREEN", color = h.a, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                            Text(greeting() + ",", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Light)
                            Text("Yeni dünyaları keşfet.\nEğlencenin merkezine geç.", color = Color(0xFFD7E8FA), fontSize = 15.sp, lineHeight = 21.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlassButton("Keşfet", Icons.Rounded.PlayArrow) { ui.goApps("Tümü") }
                            Text("✦   Kişisel eğlence alanın", color = Color(0xFFB8DFFF), fontSize = 11.sp)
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
                    Brush.linearGradient(listOf(Color(0xFF292116), Color(0xFF11100E), Color(0xFF080808))),
                    RoundedCornerShape(18.dp)
                ).padding(26.dp)) {
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                        Text("HAYALOS  •  PRIVATE CINEMA", color = h.a, fontSize = 9.sp, letterSpacing = 2.4.sp, fontWeight = FontWeight.Bold)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Zarafetin\nyeni ekranı.", color = Color(0xFFF5F0E7), fontSize = 30.sp, fontWeight = FontWeight.Light, lineHeight = 34.sp)
                            Text("Seçkin içerikler, tek bir kusursuz deneyimde.", color = Color(0xFFC9C0B2), fontSize = 12.sp)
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
