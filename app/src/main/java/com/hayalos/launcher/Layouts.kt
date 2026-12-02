package com.hayalos.launcher

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun ThemeHomeContent(ui: UiCtx, theme: AppTheme) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val baseDensity = LocalDensity.current
        val compactScale = minOf(maxWidth.value / 1280f, maxHeight.value / 720f).coerceIn(0.32f, 1.12f)
        CompositionLocalProvider(
            LocalDensity provides Density(baseDensity.density * compactScale, baseDensity.fontScale)
        ) {
            when (theme.id) {
                "studio" -> StudioHome(ui)
                "cinematic" -> CinematicTvHome(ui)
                "controlroom" -> ControlRoomHome(ui)
                else -> Column(Modifier.fillMaxSize().focusRestorer().focusGroup()) {
                    Box(Modifier.weight(1f).fillMaxWidth().focusGroup()) {
                        when (theme.id) {
                            "obsidian" -> ObsidianHome(ui)
                            "cyber" -> CyberHome(ui)
                            "quantum" -> QuantumHome(ui)
                            "nebula" -> NebulaHome(ui)
                            "aurora" -> AuroraHome(ui)
                            "sunset" -> SunsetHome(ui)
                            "ocean" -> OceanHome(ui)
                            "crimson" -> CrimsonHome(ui)
                            "sakura" -> SakuraHome(ui)
                            "horizon" -> HorizonHome(ui)
                            "atlas" -> AtlasHome(ui)
                            "zen" -> ZenHome(ui)
                            "cinema" -> CinemaHome(ui)
                            "vatan" -> VatanHome(ui)
                            "appletv" -> AppleTvHome(ui)
                            "webos" -> WebOsHome(ui)
                            "googletv" -> GoogleTvHome(ui)
                            "firetv" -> FireTvHome(ui)
                            "tizen" -> TizenHome(ui)
                            "prime" -> NovaPrimeHome(ui)
                            "aether" -> AetherGlassHome(ui)
                            "noirluxe" -> NoirLuxeHome(ui)
                            "tvos26" -> TvOs26Home(ui)
                            else -> CosmicHome(ui)
                        }
                    }
                    // tvOS owns its complete home composition; never append the shared widget strip.
                    if (theme.id !in setOf("tvos26", "cinematic", "controlroom")) ThemeExtraWidgets(ui, theme)
                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun ThemeExtraWidgets(ui: UiCtx, theme: AppTheme) {
    val context = LocalContext.current
    LaunchedEffect(theme.id) { WidgetLayoutState.load(context, theme.id, defaultWidgetsForTheme(theme.id)) }
    var editingWidget by remember { mutableStateOf<String?>(null) }
    val visible = WidgetLayoutState.order.filter { WidgetLayoutState.isVisible(it) && widgetEnabled(ui.cfg, it) }
    if (visible.isEmpty()) {
        FocusBox(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 5.dp).height(58.dp),
            onLongClick = { ui.go("widgets") }, onClick = { ui.go("widgets") }) { focused ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("＋  Widget eklemek için dokun veya kumandada basılı tut", color = if (focused) LocalTheme.current.hues.a else Ink.muted, fontSize = 10.sp)
            }
        }
        return
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 3.dp)) {
        LazyRow(Modifier.focusRestorer().focusGroup(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            items(visible, key = { it }) { key ->
                val customWidth = WidgetLayoutState.width(key)
                val customHeight = WidgetLayoutState.height(key)
                val visibleWidgetKeys = visible.toSet()
                FocusBox(
                    Modifier.width(customWidth.dp).height(customHeight.dp)
                        .pointerInput(key, theme.id) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val longPress = awaitLongPressOrCancellation(down.id)
                                if (longPress != null) {
                                    var dragDistance = 0f
                                    var moved = false
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!change.pressed) break
                                        dragDistance += change.position.x - change.previousPosition.x
                                        if (abs(dragDistance) > 48.dp.toPx()) {
                                            WidgetLayoutState.moveVisible(context, theme.id, key, if (dragDistance > 0f) 1 else -1, visibleWidgetKeys)
                                            dragDistance = 0f
                                            moved = true
                                        }
                                        change.consume()
                                    }
                                    if (!moved) editingWidget = key
                                }
                            }
                        },
                    // Android TV kumandasında uzun OK/Enter basışı da düzenleyiciyi açar.
                    onLongClick = { editingWidget = key },
                    onClick = {}
                ) {
                    StudioWidget(key, ui, Modifier.fillMaxSize())
                }
            }
            item {
                FocusBox(Modifier.width(170.dp).height(86.dp), onLongClick = { ui.go("widgets") }, onClick = { ui.go("widgets") }) { focused ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("＋  Widget ekle", color = if (focused) LocalTheme.current.hues.a else Ink.text, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
    editingWidget?.let { key ->
        WidgetEditDialog(key, ui, context, theme.id) { editingWidget = null }
    }
}

@Composable
fun HomeLayout(ui: UiCtx, theme: AppTheme) {
    if (theme.id !in setOf("ocean", "tvos26", "cinematic", "controlroom") && ui.live.dockOrientation == DockOrientation.VERTICAL && ui.cfg.wDock.value) {
        Row(Modifier.fillMaxSize().padding(8.dp).focusGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DockRail(ui, Modifier.width(66.dp).fillMaxHeight(), 38.dp)
            CompositionLocalProvider(LocalHideDock provides true) {
                Box(Modifier.weight(1f).fillMaxHeight()) { ThemeHomeContent(ui, theme) }
            }
        }
    } else {
        ThemeHomeContent(ui, theme)
    }
}

fun greeting(): String {
    val h = SimpleDateFormat("H", Locale.US).format(Date()).toInt()
    return when { h < 6 -> "İyi geceler"; h < 12 -> "Günaydın"; h < 18 -> "İyi günler"; else -> "İyi akşamlar" }
}

const val noFav = "Henüz favori yok. Bir uygulamaya uzun bas veya Menü tuşuna bas."
const val noRecent = "Uygulama açtıkça burada görünür."

@Composable
private fun TopBar(ui: UiCtx, modifier: Modifier = Modifier, theme: Boolean = true) {
    BoxWithConstraints(modifier) {
        val compact = maxWidth < 460.dp
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            HLogo(if (compact) 26.dp else 32.dp)
            Spacer(Modifier.weight(1f))
            if (!compact) StatusIcons(ui)
            if (theme) {
                Spacer(Modifier.width(if (compact) 3.dp else 8.dp))
                if (compact) {
                    GlassButton("Tema ▾", Icons.Rounded.Apps) { ui.cfg.cycle("theme", ui.cfg.theme, Themes.size) }
                } else ThemeChip(ui)
            }
        }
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
        BreakingNewsTicker(ui, Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth().height(100.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (c.wClock.value) ClockBlock(ui, 54.sp, Modifier.widthIn(max = 220.dp), 13.sp)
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
        Row(Modifier.fillMaxWidth().height(94.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (c.wSystem.value) SystemPanel(ui, Modifier.weight(1f).fillMaxHeight())
            if (c.wRecent.value) AppRowPanel(ui, "Son uygulamalar", ui.recents, noRecent, Modifier.weight(1.2f).fillMaxHeight(), 34.dp, "Tümünü gör") { ui.goApps("Son kullanılan") }
            if (c.wFav.value) AppRowPanel(ui, "Favoriler", ui.favorites, noFav, Modifier.weight(1.2f).fillMaxHeight(), 34.dp, "Tümünü gör") { ui.goApps("Favoriler") }
        }
        if (c.wDock.value) DockBar(ui, Modifier.fillMaxWidth().height(60.dp), 40.dp)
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
            Text(greeting() + ".", color = h.a, fontSize = 13.sp, letterSpacing = 3.sp)
            BreakingNewsTicker(ui, Modifier.fillMaxWidth())
            if (c.wClock.value) ClockBlock(ui, 104.sp, Modifier.fillMaxWidth(), 13.sp)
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
            HLogo(32.dp); Spacer(Modifier.width(16.dp))
            if (c.wClock.value) ClockBlock(ui, 24.sp, dateSize = 8.sp)
            Spacer(Modifier.weight(1f)); StatusIcons(ui); Spacer(Modifier.width(8.dp)); ThemeChip(ui)
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(2.3f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.fillMaxWidth().weight(1f).padding(start = 6.dp), verticalArrangement = Arrangement.Center) {
                    HLogo(88.dp)
                    Text("BEYOND THE SCREEN", color = h.a, fontSize = 13.sp, letterSpacing = 4.sp, fontWeight = FontWeight.SemiBold)
                }
                Panel(Modifier.fillMaxWidth(), greeting() + "!", "Tümü", { ui.goApps("Tümü") }) {
                    val list = (ui.favorites + ui.top + ui.apps).distinctBy { it.pkg }.take(14)
                    if (list.isEmpty()) Text("Uygulama bulunamadı.", color = Ink.muted, fontSize = 10.sp)
                    else LazyRow(Modifier.focusGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) { items(list, key = { it.pkg }) { AppTile(it, ui, 48.dp) } }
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
                    HLogo(88.dp)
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
            HLogo(32.dp); Spacer(Modifier.width(14.dp))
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
                Text(greeting() + ", HayalOS'a hoş geldin", color = LocalTheme.current.hues.a, fontSize = 12.sp)
                BreakingNewsTicker(ui, Modifier.fillMaxWidth())
                if (c.wClock.value) ClockBlock(ui, 70.sp, Modifier.fillMaxWidth(), 13.sp)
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
            if (c.wClock.value) ClockBlock(ui, 92.sp, Modifier.widthIn(max = 300.dp), 15.sp, shadow = true)
            if (c.wWeather.value) WeatherPanel(ui, Modifier.weight(1f).fillMaxHeight())
            if (c.wAnalog.value) AnalogClockPanel(Modifier.size(120.dp))
        }
        Panel(Modifier.fillMaxWidth().weight(1f), "Sana özel • " + greeting(), "Tümü", { ui.goApps("Tümü") }) {
            val list = (ui.favorites + ui.top + ui.recents + ui.apps).distinctBy { it.pkg }.take(14)
            if (list.isEmpty()) Text("Uygulama bulunamadı.", color = Ink.muted, fontSize = 10.sp)
            else LazyRow(Modifier.fillMaxHeight().focusGroup(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
        if (c.wDock.value && ui.live.dockOrientation == DockOrientation.VERTICAL) DockRail(ui, Modifier.width(66.dp).fillMaxHeight(), 40.dp)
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
            if (c.wDock.value && ui.live.dockOrientation != DockOrientation.VERTICAL) DockBar(ui, Modifier.fillMaxWidth().height(56.dp), 38.dp)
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
            HLogo(32.dp)
            if (c.wDock.value) DockBar(ui, Modifier.weight(1f).fillMaxHeight(), 36.dp)
            StatusIcons(ui)
        }
        Panel(Modifier.fillMaxWidth().weight(1f), "OYNA  •  " + greeting().uppercase(), "Tümü", { ui.goApps("Tümü") }) {
            val list = (ui.favorites + ui.top + ui.recents + ui.apps).distinctBy { it.pkg }.take(16)
            if (list.isEmpty()) Text("Uygulama bulunamadı.", color = Ink.muted, fontSize = 10.sp)
            else LazyRow(Modifier.fillMaxHeight().focusGroup(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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
            BreakingNewsTicker(ui, Modifier.fillMaxWidth())
            Text(greeting() + " ✿", color = h.a, fontSize = 14.sp, letterSpacing = 2.sp)
        }
        Panel(Modifier.fillMaxWidth(), pad = 8.dp) {
            val list = (ui.favorites + ui.top + ui.recents + ui.apps).distinctBy { it.pkg }.take(14)
            if (list.isEmpty()) Text("Uygulama bulunamadı.", color = Ink.muted, fontSize = 10.sp)
            else LazyRow(Modifier.focusGroup(), horizontalArrangement = Arrangement.spacedBy(10.dp)) { items(list, key = { it.pkg }) { AppTile(it, ui, 58.dp) } }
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
