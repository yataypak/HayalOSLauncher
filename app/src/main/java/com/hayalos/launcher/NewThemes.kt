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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
