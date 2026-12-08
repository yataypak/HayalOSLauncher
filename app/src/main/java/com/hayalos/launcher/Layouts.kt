package com.hayalos.launcher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import coil.compose.AsyncImage
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeLayout(ui: UiCtx, theme: AppTheme) {
    // Tema yalnızca paleti değiştirir; ana ekran geometrisi bütün temalarda aynıdır.
    HayalMediaHome(ui)
}

private fun greeting(): String {
    val h = SimpleDateFormat("H", Locale.US).format(Date()).toInt()
    return when { h < 6 -> "İyi geceler"; h < 12 -> "Günaydın"; h < 18 -> "İyi günler"; else -> "İyi akşamlar" }
}

private const val noFav = "Henüz favori yok. Bir uygulamaya uzun bas veya Menü tuşuna bas."
private const val noRecent = "Uygulama açtıkça burada görünür."

@Composable
private fun TopBar(ui: UiCtx, modifier: Modifier = Modifier, theme: Boolean = true) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        BrandMark()
        Spacer(Modifier.weight(1f))
        StatusIcons(ui)
        if (theme) { Spacer(Modifier.width(8.dp)); ThemeChip(ui) }
    }
}

@Composable
private fun Big(ui: UiCtx, content: @Composable () -> Unit) { content() }

// ───────────── COSMIC INFINITY ─────────────
@Composable
private fun CosmicHome(ui: UiCtx) {
    val c = ui.cfg
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TopBar(ui, Modifier.fillMaxWidth().height(40.dp))
        Row(Modifier.fillMaxWidth().height(100.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (c.wClock.value) ClockBlock(ui, 54.sp, Modifier.weight(1.3f), 13.sp)
            if (c.wWeather.value) WeatherPanel(ui, Modifier.weight(0.9f).fillMaxHeight())
            if (c.wPrayer.value) PrayerPanel(ui, Modifier.weight(1.1f).fillMaxHeight())
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HeroBanner("Dünyaların ötesinde yeni bir deneyim", "BEYOND THE SCREEN", "Keşfet", { ui.goApps("Tümü") }, Modifier.weight(2.2f).fillMaxHeight())
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (c.wMedia.value) MediaPanel(ui, Modifier.fillMaxWidth().weight(1f))
                if (c.wQuick.value) QuickPanel(ui, Modifier.fillMaxWidth())
            }
        }
        if (c.wDock.value) DockBar(ui, Modifier.fillMaxWidth().height(60.dp), 40.dp)
        Row(Modifier.fillMaxWidth().height(94.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (c.wSystem.value) SystemPanel(ui, Modifier.weight(1f).fillMaxHeight())
            if (c.wRecent.value) AppRowPanel(ui, "Son uygulamalar", ui.recents, noRecent, Modifier.weight(1.2f).fillMaxHeight(), 34.dp, "Tümünü gör") { ui.goApps("Son kullanılan") }
            if (c.wFav.value) AppRowPanel(ui, "Favoriler", ui.favorites, noFav, Modifier.weight(1.2f).fillMaxHeight(), 34.dp, "Tümünü gör") { ui.goApps("Favoriler") }
        }
    }
}

// ───────────── OBSIDIAN LUXURY ─────────────
@Composable
private fun ObsidianHome(ui: UiCtx) {
    val c = ui.cfg
    val h = LocalTheme.current.hues
    Column(Modifier.fillMaxSize().padding(horizontal = 34.dp, vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TopBar(ui, Modifier.fillMaxWidth())
        Column(Modifier.fillMaxWidth().weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            if (c.wClock.value) ClockBlock(ui, 104.sp, Modifier.fillMaxWidth(), 13.sp)
            Text(greeting() + ".", color = h.a, fontSize = 13.sp, letterSpacing = 3.sp)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (c.wWeather.value) WeatherPanel(ui, Modifier.width(210.dp))
                if (c.wPrayer.value) PrayerPanel(ui, Modifier.width(210.dp))
            }
        }
        Row(Modifier.fillMaxWidth().height(112.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (c.wFav.value) AppRowPanel(ui, "Favoriler", ui.favorites, noFav, Modifier.weight(1f).fillMaxHeight(), 46.dp)
            if (c.wRecent.value) AppRowPanel(ui, "Son kullanılanlar", ui.recents, noRecent, Modifier.weight(1f).fillMaxHeight(), 46.dp)
        }
        if (c.wDock.value) DockBar(ui, Modifier.fillMaxWidth().height(58.dp), 38.dp)
    }
}

// ───────────── CYBER DIMENSION ─────────────
@Composable
private fun CyberHome(ui: UiCtx) {
    val c = ui.cfg
    val h = LocalTheme.current.hues
    Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
            BrandMark(); Spacer(Modifier.width(16.dp))
            if (c.wClock.value) ClockBlock(ui, 24.sp, dateSize = 8.sp)
            Spacer(Modifier.weight(1f)); StatusIcons(ui); Spacer(Modifier.width(8.dp)); ThemeChip(ui)
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(2.3f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.fillMaxWidth().weight(1f).padding(start = 6.dp), verticalArrangement = Arrangement.Center) {
                    Text("HAYALOS", color = Ink.text, fontSize = 40.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
                    Text("BEYOND THE SCREEN", color = h.a, fontSize = 13.sp, letterSpacing = 4.sp, fontWeight = FontWeight.SemiBold)
                }
                Panel(Modifier.fillMaxWidth(), greeting() + "!", "Tümü", { ui.goApps("Tümü") }) {
                    val list = (ui.favorites + ui.top + ui.apps).distinctBy { it.pkg }.take(14)
                    if (list.isEmpty()) Text("Uygulama bulunamadı.", color = Ink.muted, fontSize = 10.sp)
                    else LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { items(list, key = { it.pkg }) { AppTile(it, ui, 48.dp) } }
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (c.wWeather.value) WeatherPanel(ui, Modifier.fillMaxWidth(), forecast = true)
                if (c.wPrayer.value) PrayerPanel(ui, Modifier.fillMaxWidth().weight(1f))
            }
        }
        Row(Modifier.fillMaxWidth().height(104.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (c.wFav.value) AppRowPanel(ui, "Favoriler", ui.favorites, noFav, Modifier.weight(1f).fillMaxHeight(), 40.dp)
            if (c.wRecent.value) AppRowPanel(ui, "Son kullanılanlar", ui.recents, noRecent, Modifier.weight(1.1f).fillMaxHeight(), 40.dp)
            if (c.wSystem.value) SystemPanel(ui, Modifier.weight(0.9f).fillMaxHeight())
        }
        Row(Modifier.fillMaxWidth().height(60.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (c.wDock.value) DockBar(ui, Modifier.weight(3f).fillMaxHeight(), 38.dp)
            if (c.wQuick.value) QuickPanel(ui, Modifier.weight(1.3f).fillMaxHeight())
        }
    }
}

// ───────────── QUANTUM GLASS ─────────────
@Composable
private fun QuantumHome(ui: UiCtx) {
    val c = ui.cfg
    Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TopBar(ui, Modifier.fillMaxWidth().height(44.dp))
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.width(190.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (c.wClock.value) Panel(Modifier.fillMaxWidth()) { ClockBlock(ui, 40.sp, Modifier.fillMaxWidth(), 10.sp) }
                if (c.wCalendar.value) CalendarPanel(Modifier.fillMaxWidth().weight(1f))
            }
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.fillMaxWidth().weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text("HAYALOS", color = Ink.text, fontSize = 40.sp, letterSpacing = 8.sp, fontWeight = FontWeight.Bold,
                        style = androidx.compose.ui.text.TextStyle(shadow = androidx.compose.ui.graphics.Shadow(androidx.compose.ui.graphics.Color(0x99000000), androidx.compose.ui.geometry.Offset(0f, 3f), 12f)))
                    Text("C O S M I C   I N F I N I T Y", color = Ink.text, fontSize = 12.sp)
                    Text(greeting() + " • Beyond the screen", color = Ink.text.copy(alpha = 0.9f), fontSize = 11.sp)
                }
                Row(Modifier.fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (c.wFav.value) AppRowPanel(ui, "Favori uygulamalar", ui.favorites, noFav, Modifier.weight(2.2f).fillMaxHeight(), 40.dp, "Tümünü gör") { ui.goApps("Favoriler") }
                    if (c.wMedia.value) MediaPanel(ui, Modifier.weight(1.2f).fillMaxHeight())
                }
            }
            Column(Modifier.width(180.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (c.wWeather.value) WeatherPanel(ui, Modifier.fillMaxWidth())
                if (c.wPrayer.value) PrayerPanel(ui, Modifier.fillMaxWidth().weight(1f))
            }
        }
        Row(Modifier.fillMaxWidth().height(88.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (c.wRecent.value) AppRowPanel(ui, "Son uygulamalar", ui.recents, noRecent, Modifier.weight(1f).fillMaxHeight(), 34.dp, "Tümünü gör") { ui.goApps("Son kullanılan") }
            AppRowPanel(ui, "Öne çıkanlar", ui.top, "Kullandıkça öne çıkanlar burada.", Modifier.weight(1.3f).fillMaxHeight(), 34.dp)
            if (c.wSystem.value) SystemPanel(ui, Modifier.weight(1f).fillMaxHeight())
        }
        if (c.wDock.value) DockBar(ui, Modifier.fillMaxWidth().height(56.dp), 38.dp)
    }
}

// ───────────── NEBULA ─────────────
@Composable
private fun NebulaHome(ui: UiCtx) {
    val c = ui.cfg
    Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().height(42.dp), verticalAlignment = Alignment.CenterVertically) {
            BrandMark(); Spacer(Modifier.width(14.dp))
            if (c.wClock.value) ClockBlock(ui, 24.sp, dateSize = 8.sp)
            Spacer(Modifier.weight(1f)); StatusIcons(ui); Spacer(Modifier.width(8.dp)); ThemeChip(ui)
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HeroBanner("Sonsuz bir deneyim, sınırsız olasılıklar", "BEYOND THE SCREEN", "Keşfet", { ui.goApps("Tümü") }, Modifier.weight(3f).fillMaxHeight())
            if (c.wPrayer.value) PrayerPanel(ui, Modifier.weight(1f).fillMaxHeight(), list = true)
        }
        Row(Modifier.fillMaxWidth().height(100.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (c.wFav.value) AppRowPanel(ui, "Favori uygulamalar", ui.favorites, noFav, Modifier.weight(3f).fillMaxHeight(), 42.dp, "Tümünü gör") { ui.goApps("Favoriler") }
            if (c.wMedia.value) MediaPanel(ui, Modifier.weight(1.3f).fillMaxHeight())
        }
        Row(Modifier.fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (c.wWeather.value) WeatherPanel(ui, Modifier.weight(1f).fillMaxHeight())
            if (c.wRecent.value) AppRowPanel(ui, "Son uygulamalar", ui.recents, noRecent, Modifier.weight(1.3f).fillMaxHeight(), 34.dp, "Tümünü gör") { ui.goApps("Son kullanılan") }
            if (c.wSystem.value) SystemPanel(ui, Modifier.weight(1.2f).fillMaxHeight())
            if (c.wQuick.value) QuickPanel(ui, Modifier.weight(1.1f).fillMaxHeight())
        }
        if (c.wDock.value) DockBar(ui, Modifier.fillMaxWidth().height(54.dp), 36.dp)
    }
}

// ───────────── AURORA (kutu ızgarası) ─────────────
@Composable
private fun AuroraHome(ui: UiCtx) {
    val c = ui.cfg
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TopBar(ui, Modifier.fillMaxWidth().height(40.dp))
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (c.wClock.value) ClockBlock(ui, 70.sp, Modifier.fillMaxWidth(), 13.sp)
                Text(greeting() + ", HayalOS'a hoş geldin", color = LocalTheme.current.hues.a, fontSize = 12.sp)
                if (c.wWeather.value) WeatherPanel(ui, Modifier.fillMaxWidth(), forecast = true)
                if (c.wPrayer.value) PrayerPanel(ui, Modifier.fillMaxWidth().weight(1f))
            }
            Column(Modifier.weight(1.8f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (c.wFav.value) AppRowPanel(ui, "Favoriler", ui.favorites, noFav, Modifier.weight(1f).fillMaxHeight(), 40.dp)
                    if (c.wRecent.value) AppRowPanel(ui, "Son kullanılan", ui.recents, noRecent, Modifier.weight(1f).fillMaxHeight(), 40.dp)
                }
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (c.wCalendar.value) CalendarPanel(Modifier.weight(1f).fillMaxHeight())
                    if (c.wWorld.value) WorldClockPanel(Modifier.weight(0.9f).fillMaxHeight())
                    if (c.wSystem.value) SystemPanel(ui, Modifier.weight(1f).fillMaxHeight())
                }
                Row(Modifier.fillMaxWidth().height(86.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (c.wMedia.value) MediaPanel(ui, Modifier.weight(1.2f).fillMaxHeight())
                    if (c.wNote.value) NotesPanel(ui, Modifier.weight(1f).fillMaxHeight())
                    if (c.wTimer.value) TimerPanel(ui, Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
        if (c.wDock.value) DockBar(ui, Modifier.fillMaxWidth().height(58.dp), 38.dp)
    }
}

// ───────────── SUNSET DRIFT (dergi düzeni, büyük kartlar) ─────────────
@Composable
private fun SunsetHome(ui: UiCtx) {
    val c = ui.cfg
    val h = LocalTheme.current.hues
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TopBar(ui, Modifier.fillMaxWidth().height(40.dp))
        Row(Modifier.fillMaxWidth().height(130.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            if (c.wClock.value) ClockBlock(ui, 92.sp, Modifier.weight(1.6f), 15.sp, shadow = true)
            if (c.wWeather.value) WeatherPanel(ui, Modifier.weight(1f).fillMaxHeight())
            if (c.wAnalog.value) AnalogClockPanel(Modifier.size(120.dp))
        }
        Panel(Modifier.fillMaxWidth().weight(1f), "Sana özel • " + greeting(), "Tümü", { ui.goApps("Tümü") }) {
            val list = (ui.favorites + ui.top + ui.recents + ui.apps).distinctBy { it.pkg }.take(14)
            if (list.isEmpty()) Text("Uygulama bulunamadı.", color = Ink.muted, fontSize = 10.sp)
            else LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxHeight()) {
                items(list, key = { it.pkg }) { AppTile(it, ui, 74.dp) }
            }
        }
        Row(Modifier.fillMaxWidth().height(98.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (c.wPrayer.value) PrayerPanel(ui, Modifier.weight(1f).fillMaxHeight())
            if (c.wCalendar.value) CalendarPanel(Modifier.weight(1f).fillMaxHeight())
            if (c.wNote.value) NotesPanel(ui, Modifier.weight(1f).fillMaxHeight())
            if (c.wMedia.value) MediaPanel(ui, Modifier.weight(1.2f).fillMaxHeight())
        }
        if (c.wDock.value) DockBar(ui, Modifier.fillMaxWidth().height(58.dp), 40.dp)
    }
}

// ───────────── MIDNIGHT OCEAN (dikey dock) ─────────────
@Composable
private fun OceanHome(ui: UiCtx) {
    val c = ui.cfg
    Row(Modifier.fillMaxSize().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (c.wDock.value) DockRail(ui, Modifier.width(66.dp).fillMaxHeight(), 40.dp)
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
                if (c.wClock.value) ClockBlock(ui, 28.sp, dateSize = 9.sp)
                Spacer(Modifier.weight(1f)); StatusIcons(ui); Spacer(Modifier.width(8.dp)); ThemeChip(ui)
            }
            Row(Modifier.fillMaxWidth().height(120.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (c.wAnalog.value) AnalogClockPanel(Modifier.size(120.dp))
                if (c.wWeather.value) WeatherPanel(ui, Modifier.weight(1.3f).fillMaxHeight(), forecast = true)
                if (c.wPrayer.value) PrayerPanel(ui, Modifier.weight(1f).fillMaxHeight())
            }
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (c.wFav.value) AppRowPanel(ui, "Favoriler", ui.favorites, noFav, Modifier.weight(2f).fillMaxHeight(), 52.dp, "Tümünü gör") { ui.goApps("Favoriler") }
                if (c.wMedia.value) MediaPanel(ui, Modifier.weight(1.2f).fillMaxHeight())
            }
            Row(Modifier.fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (c.wRecent.value) AppRowPanel(ui, "Son uygulamalar", ui.recents, noRecent, Modifier.weight(1.3f).fillMaxHeight(), 36.dp)
                if (c.wWorld.value) WorldClockPanel(Modifier.weight(0.9f).fillMaxHeight())
                if (c.wTimer.value) TimerPanel(ui, Modifier.weight(1f).fillMaxHeight())
                if (c.wSystem.value) SystemPanel(ui, Modifier.weight(1f).fillMaxHeight())
            }
        }
    }
}

// ───────────── CRIMSON FORGE (konsol, üst dock) ─────────────
@Composable
private fun CrimsonHome(ui: UiCtx) {
    val c = ui.cfg
    val h = LocalTheme.current.hues
    Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BrandMark()
            if (c.wDock.value) DockBar(ui, Modifier.weight(1f).fillMaxHeight(), 36.dp)
            StatusIcons(ui)
        }
        Panel(Modifier.fillMaxWidth().weight(1f), "OYNA  •  " + greeting().uppercase(), "Tümü", { ui.goApps("Tümü") }) {
            val list = (ui.favorites + ui.top + ui.recents + ui.apps).distinctBy { it.pkg }.take(16)
            if (list.isEmpty()) Text("Uygulama bulunamadı.", color = Ink.muted, fontSize = 10.sp)
            else LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxHeight()) {
                items(list, key = { it.pkg }) { AppTile(it, ui, 86.dp) }
            }
        }
        Row(Modifier.fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (c.wClock.value) Panel(Modifier.weight(1.2f).fillMaxHeight()) { ClockBlock(ui, 44.sp, Modifier.fillMaxWidth(), 11.sp) }
            if (c.wWeather.value) WeatherPanel(ui, Modifier.weight(1f).fillMaxHeight())
            if (c.wSystem.value) SystemPanel(ui, Modifier.weight(1f).fillMaxHeight())
            if (c.wMedia.value) MediaPanel(ui, Modifier.weight(1.2f).fillMaxHeight())
        }
        Row(Modifier.fillMaxWidth().height(80.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (c.wRecent.value) AppRowPanel(ui, "Son oynanan", ui.recents, noRecent, Modifier.weight(1.4f).fillMaxHeight(), 30.dp)
            if (c.wTimer.value) TimerPanel(ui, Modifier.weight(1f).fillMaxHeight())
            if (c.wNote.value) NotesPanel(ui, Modifier.weight(1f).fillMaxHeight())
            if (c.wQuick.value) QuickPanel(ui, Modifier.weight(1.1f).fillMaxHeight())
        }
    }
}

// ───────────── SAKURA (zen, yuvarlak kartlar) ─────────────
@Composable
private fun SakuraHome(ui: UiCtx) {
    val c = ui.cfg
    val h = LocalTheme.current.hues
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TopBar(ui, Modifier.fillMaxWidth().height(40.dp))
        Column(Modifier.fillMaxWidth().weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            if (c.wClock.value) ClockBlock(ui, 96.sp, Modifier.fillMaxWidth(), 14.sp)
            Text(greeting() + " ✿", color = h.a, fontSize = 14.sp, letterSpacing = 2.sp)
        }
        Panel(Modifier.fillMaxWidth(), pad = 8.dp) {
            val list = (ui.favorites + ui.top + ui.recents + ui.apps).distinctBy { it.pkg }.take(14)
            if (list.isEmpty()) Text("Uygulama bulunamadı.", color = Ink.muted, fontSize = 10.sp)
            else LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) { items(list, key = { it.pkg }) { AppTile(it, ui, 58.dp) } }
        }
        Row(Modifier.fillMaxWidth().height(100.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (c.wWeather.value) WeatherPanel(ui, Modifier.weight(1f).fillMaxHeight())
            if (c.wPrayer.value) PrayerPanel(ui, Modifier.weight(1f).fillMaxHeight())
            if (c.wCalendar.value) CalendarPanel(Modifier.weight(1f).fillMaxHeight())
            if (c.wAnalog.value) AnalogClockPanel(Modifier.size(100.dp))
        }
        if (c.wDock.value) DockBar(ui, Modifier.fillMaxWidth().height(60.dp), 40.dp)
    }
}


/** Ana ekranın ortak yerleşimi: yedi tema aynı ölçü ve bileşenleri, yalnızca palet farklılığını kullanır. */
@Composable
private fun HayalMediaHome(ui: UiCtx) {
    val feed = rememberIptvHomeFeed()
    var suOpen by remember { mutableStateOf(false) }
    val featured = feed.movies.firstOrNull()

    Column(
        Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        HomeHeader(ui, Modifier.fillMaxWidth().height(42.dp), onSu = { suOpen = true })
        HomeInfoStrip(ui, Modifier.fillMaxWidth().height(108.dp))

        Row(Modifier.fillMaxWidth().weight(1.08f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FeatureHero(
                item = featured,
                loading = feed.loading,
                configured = feed.configured,
                modifier = Modifier.weight(1.55f).fillMaxHeight(),
                onOpen = { if (featured != null) ui.go("iptv_resume:movie:" + featured.id) else ui.go("iptv_movie") },
                onAddSource = { ui.go("iptv_settings") }
            )
            ContinuePanel(
                items = feed.continueItems,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                onOpen = { item -> ui.go("iptv_resume:" + item.kind + ":" + item.id) },
                onBrowse = { ui.go("iptv_movie") }
            )
        }

        Column(Modifier.fillMaxWidth().weight(1.65f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            MediaShelf("FİLMLER", "SİNEMA", feed.movies, feed.loading, feed.configured,
                feed.error.ifBlank { "Film kataloğu için IPTV kaynağı ekleyin." },
                Modifier.weight(1f), { ui.go("iptv_movie") }, { item -> ui.go("iptv_resume:movie:" + item.id) }, { ui.go("iptv_settings") })
            MediaShelf("DİZİLER", "DİZİ", feed.series, feed.loading, feed.configured,
                feed.error.ifBlank { "Dizi kataloğu için IPTV kaynağı ekleyin." },
                Modifier.weight(1f), { ui.go("iptv_series") }, { ui.go("iptv_series") }, { ui.go("iptv_settings") })
            MediaShelf("KANALLAR", "CANLI", feed.channels, feed.loading, feed.configured,
                feed.error.ifBlank { "Canlı kanallar için IPTV kaynağı ekleyin." },
                Modifier.weight(1f), { ui.go("iptv") }, { item -> ui.go("iptv_resume:live:" + item.id) }, { ui.go("iptv_settings") })
        }

        if (ui.cfg.wDock.value) DockBar(ui, Modifier.fillMaxWidth().height(52.dp), 34.dp)
    }

    if (suOpen) SuAssistantDialog(ui) { suOpen = false }
}

@Composable
private fun HomeHeader(ui: UiCtx, modifier: Modifier, onSu: () -> Unit) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        BrandMark(36.dp)
        Spacer(Modifier.width(16.dp))
        HomeNavItem("ANA", true, Modifier) { ui.go("home") }
        HomeNavItem("CANLI TV", false, Modifier) { ui.go("iptv") }
        HomeNavItem("UYGULAMALAR", false, Modifier) { ui.goApps("Tümü") }
        HomeNavItem("HAYSTORE", false, Modifier, icon = Icons.Rounded.Redeem) { ui.goApps("Tümü") }
        HomeNavItem("OYUN", false, Modifier) { ui.goApps("Oyun") }
        HomeNavItem("AYARLAR", false, Modifier) { ui.go("settings") }
        Spacer(Modifier.weight(1f))
        FocusBox(Modifier.width(112.dp).height(31.dp), RoundedCornerShape(8.dp), onClick = { ui.go("search") }) { focused ->
            Text("Q  Arama...", color = if (focused) Ink.text else Ink.muted, fontSize = 10.sp,
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 8.dp), maxLines = 1)
        }
        Spacer(Modifier.width(5.dp))
        FocusBox(Modifier.size(34.dp), CircleShape, onClick = onSu) { focused ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("SU", color = if (focused) Ink.text else LocalTheme.current.hues.a,
                    fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                if (focused) Box(Modifier.fillMaxSize().border(1.dp, LocalTheme.current.hues.a, CircleShape))
            }
        }
        Spacer(Modifier.width(6.dp))
        StatusIcons(ui, showSettings = false)
    }
}

@Composable
private fun HomeNavItem(
    label: String,
    selected: Boolean,
    modifier: Modifier,
    icon: ImageVector? = null,
    onClick: () -> Unit
) {
    val h = LocalTheme.current.hues
    FocusBox(modifier.height(36.dp), RoundedCornerShape(7.dp), selected = selected, onClick = onClick) { focused ->
        Column(Modifier.padding(horizontal = 9.dp).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (icon != null) Icon(icon, null, tint = if (focused || selected) h.a else Ink.muted, modifier = Modifier.size(12.dp))
                Text(label, color = if (focused || selected) Ink.text else Ink.muted, fontSize = 9.sp,
                    fontWeight = if (selected || focused) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
            }
            Spacer(Modifier.height(3.dp))
            Box(Modifier.width(if (selected || focused) 22.dp else 8.dp).height(2.dp)
                .clip(CircleShape).background(if (selected || focused) h.a else Color.Transparent))
        }
    }
}

@Composable
private fun HomeInfoStrip(ui: UiCtx, modifier: Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
        if (ui.cfg.wWeather.value) WeatherPanel(ui, Modifier.weight(1.65f).fillMaxHeight(), forecast = true)
        Panel(Modifier.weight(0.58f).fillMaxHeight(), pad = 8.dp) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                Text("ALTIN", color = LocalTheme.current.hues.a, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                Text("—", color = Ink.text, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text("Fiyat kaynağı yok", color = Ink.muted, fontSize = 8.sp, maxLines = 1)
            }
        }
        if (ui.cfg.wPrayer.value) PrayerPanel(ui, Modifier.weight(0.9f).fillMaxHeight())
        if (ui.cfg.wClock.value) {
            Panel(Modifier.weight(0.72f).fillMaxHeight(), pad = 9.dp) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    ClockBlock(ui, 27.sp, Modifier.fillMaxWidth(), 9.sp)
                }
            }
        }
    }
}

@Composable
private fun FeatureHero(
    item: IptvHomeItem?,
    loading: Boolean,
    configured: Boolean,
    modifier: Modifier,
    onOpen: () -> Unit,
    onAddSource: () -> Unit
) {
    val h = LocalTheme.current.hues
    FocusBox(modifier, CutCornerShape(12.dp), onClick = onOpen) {
        Box(Modifier.fillMaxSize()) {
            Canvas(Modifier.fillMaxSize()) {
                drawRect(Brush.linearGradient(listOf(Color(0xFF11151F), h.b.copy(alpha = 0.72f), Color(0xFF07090F)),
                    start = Offset.Zero, end = Offset(size.width, size.height)))
                drawCircle(h.a.copy(alpha = 0.24f), size.height * 0.76f, Offset(size.width * 0.78f, size.height * 0.48f))
                drawCircle(h.c.copy(alpha = 0.18f), size.height * 0.42f, Offset(size.width * 0.92f, size.height * 0.22f))
                drawLine(h.a.copy(alpha = 0.24f), Offset(size.width * 0.34f, 0f), Offset(size.width, size.height), size.height * 0.09f)
                drawRect(Brush.horizontalGradient(listOf(Color(0xEE07090F), Color.Transparent)), size = size)
            }
            if (!item?.logo.isNullOrBlank()) {
                AsyncImage(model = item?.logo, contentDescription = item?.title,
                    modifier = Modifier.fillMaxHeight().fillMaxWidth(0.48f).align(Alignment.CenterEnd),
                    contentScale = ContentScale.Crop)
                Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color(0xFF080A10), Color.Transparent))))
            }
            Column(Modifier.align(Alignment.CenterStart).fillMaxWidth(0.72f).padding(start = 22.dp, end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(if (item != null) "ÖNE ÇIKAN FİLM" else "HAYALOS SİNEMA",
                    color = h.a, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.2.sp)
                Text(item?.title ?: "Ekranının yeni merkezi", color = Ink.text, fontSize = 27.sp,
                    fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(when {
                    item != null -> item.group.ifBlank { "Film kataloğundan seçildi" }
                    loading -> "İçerikler yükleniyor…"
                    !configured -> "Film, dizi ve kanal listeni bağla."
                    else -> "Kaynağında henüz film bulunamadı."
                }, color = Ink.text.copy(alpha = 0.72f), fontSize = 10.sp, maxLines = 2)
                Spacer(Modifier.height(5.dp))
                GlassButton(if (configured) "Filmleri keşfet" else "Kaynak ekle",
                    Icons.Rounded.PlayArrow, onClick = if (configured) onOpen else onAddSource)
            }
            Text("HAYALOS  •  TV", color = Ink.text.copy(alpha = 0.5f), fontSize = 8.sp,
                letterSpacing = 1.8.sp, modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp))
        }
    }
}

@Composable
private fun ContinuePanel(
    items: List<IptvHomeItem>,
    modifier: Modifier,
    onOpen: (IptvHomeItem) -> Unit,
    onBrowse: () -> Unit
) {
    Panel(modifier, "İZLEMEYE DEVAM ET", "Tümünü gör", onBrowse, pad = 9.dp) {
        if (items.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Henüz devam eden içerik yok.", color = Ink.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text("Film veya dizi izlemeye başladığında burada görünür.", color = Ink.muted, fontSize = 9.sp, textAlign = TextAlign.Center)
                    GlassButton("İçerikleri aç", Icons.Rounded.Movie, onClick = onBrowse)
                }
            }
        } else {
            LazyVerticalGrid(columns = GridCells.Fixed(3), modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(5.dp), horizontalArrangement = Arrangement.spacedBy(5.dp),
                userScrollEnabled = false) {
                gridItems(items) { item ->
                    FocusBox(Modifier.fillMaxWidth().height(67.dp), RoundedCornerShape(7.dp), onClick = { onOpen(item) }) { focused ->
                        Column(Modifier.fillMaxSize().padding(5.dp), verticalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (item.logo.isNotBlank()) {
                                    AsyncImage(item.logo, item.title, Modifier.size(28.dp).clip(RoundedCornerShape(4.dp)), contentScale = ContentScale.Crop)
                                } else {
                                    Box(Modifier.size(28.dp).clip(RoundedCornerShape(4.dp)).background(LocalTheme.current.hues.b.copy(alpha = 0.35f)),
                                        contentAlignment = Alignment.Center) {
                                        Text(item.title.take(1).uppercase(), color = Ink.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Spacer(Modifier.width(5.dp))
                                Text(item.title, color = if (focused) Ink.text else Ink.muted, fontSize = 8.sp,
                                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            Box(Modifier.fillMaxWidth().height(3.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f))) {
                                Box(Modifier.fillMaxWidth(item.progressPct / 100f).fillMaxHeight()
                                    .clip(CircleShape).background(LocalTheme.current.hues.a))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaShelf(
    title: String,
    sideLabel: String,
    items: List<IptvHomeItem>,
    loading: Boolean,
    configured: Boolean,
    emptyText: String,
    modifier: Modifier,
    onOpen: () -> Unit,
    onItem: (IptvHomeItem) -> Unit,
    onAddSource: () -> Unit
) {
    val h = LocalTheme.current.hues
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(25.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
            Text(sideLabel, color = h.a, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp,
                modifier = Modifier.graphicsLayer { rotationZ = -90f }.width(82.dp), textAlign = TextAlign.Center)
        }
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(Modifier.fillMaxWidth().height(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).height(1.dp).background(h.a.copy(alpha = 0.38f)))
                Text(title, color = Ink.text, fontSize = 9.sp, fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp, modifier = Modifier.padding(horizontal = 10.dp))
                Box(Modifier.weight(1f).height(1.dp).background(h.b.copy(alpha = 0.38f)))
                FocusBox(Modifier.padding(start = 5.dp), CutCornerShape(4.dp), onClick = onOpen) { focused ->
                    Text("TÜMÜ  ›", color = if (focused) Ink.text else h.a, fontSize = 8.sp,
                        fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                }
            }
            if (items.isEmpty()) {
                Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (loading) "İçerikler yükleniyor…" else emptyText,
                        color = Ink.muted, fontSize = 9.sp, modifier = Modifier.weight(1f),
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (!configured && !loading) GlassButton("Kaynak ekle", Icons.Rounded.LiveTv, onClick = onAddSource)
                }
            } else {
                val categories = items.map { it.group.trim() }.filter { it.isNotBlank() }.distinct().take(4)
                if (categories.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth().height(14.dp), horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        categories.forEach { category ->
                            Box(Modifier.clip(CutCornerShape(4.dp))
                                .background(Brush.horizontalGradient(listOf(h.a.copy(alpha = 0.18f), h.b.copy(alpha = 0.10f))))
                                .padding(horizontal = 7.dp, vertical = 1.dp)) {
                                Text(category.uppercase(), color = h.a, fontSize = 7.sp, fontWeight = FontWeight.Bold,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Box(Modifier.weight(1f).height(1.dp)
                            .background(Brush.horizontalGradient(listOf(h.a.copy(alpha = 0.45f), h.b.copy(alpha = 0.24f), Color.Transparent))))
                    }
                }
                LazyRow(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    items(items, key = { it.id }) { item ->
                        FocusBox(Modifier.width(132.dp).fillMaxHeight(), CutCornerShape(7.dp), onClick = { onItem(item) }) { focused ->
                            Box(Modifier.fillMaxSize()) {
                                Canvas(Modifier.fillMaxSize()) {
                                    drawRect(Brush.linearGradient(listOf(h.b.copy(alpha = 0.78f), Color(0xFF11141D), Color(0xFF080A10)),
                                        start = Offset.Zero, end = Offset(size.width, size.height)))
                                    drawCircle(h.a.copy(alpha = 0.18f), size.height * 0.72f, Offset(size.width * 0.82f, size.height * 0.25f))
                                    drawLine(h.c.copy(alpha = 0.18f), Offset(0f, size.height * 0.78f),
                                        Offset(size.width, size.height * 0.2f), size.height * 0.07f)
                                }
                                if (item.logo.isNotBlank()) {
                                    AsyncImage(model = item.logo, contentDescription = item.title,
                                        modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xE6000000)))))
                                }
                                Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(7.dp)) {
                                    Text(item.group.ifBlank { title }, color = h.a, fontSize = 7.sp, maxLines = 1)
                                    Text(item.title, color = if (focused) Color.White else Ink.text, fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
private fun SuAssistantDialog(ui: UiCtx, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Panel(Modifier.width(310.dp), "SU ASİSTANI  •  HIZLI ERİŞİM", pad = 16.dp) {
            Text("HayalOS'ta yapmak istediğin işlemi seç.", color = Ink.muted, fontSize = 10.sp)
            Spacer(Modifier.height(8.dp))
            GlassButton("Uygulama ara", Icons.Rounded.Search, Modifier.fillMaxWidth()) { onDismiss(); ui.go("search") }
            Spacer(Modifier.height(5.dp))
            GlassButton("Canlı TV", Icons.Rounded.LiveTv, Modifier.fillMaxWidth()) { onDismiss(); ui.go("iptv") }
            Spacer(Modifier.height(5.dp))
            GlassButton("Ayarlar", Icons.Rounded.Settings, Modifier.fillMaxWidth()) { onDismiss(); ui.go("settings") }
            Spacer(Modifier.height(5.dp))
            GlassButton("Güncelleme Merkezi", Icons.Rounded.Apps, Modifier.fillMaxWidth()) { onDismiss(); ui.go("update") }
        }
    }
}
