package com.hayalos.launcher

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.consume
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

object WidgetLayoutState {
    val order = mutableStateListOf<String>()
    val sizes = mutableStateMapOf<String, Int>()
    private var loaded = false
    private val defaults = listOf("clock", "weather", "prayer", "media", "system", "favorites", "recent", "quick", "analog", "calendar", "world", "notes", "timer")

    fun load(context: Context) {
        if (loaded) return
        val prefs = context.getSharedPreferences("hayalos_widget_layout", Context.MODE_PRIVATE)
        val saved = prefs.getString("order", null)?.split(",")?.filter { it in defaults }.orEmpty()
        order.clear()
        order.addAll((saved + defaults).distinct())
        defaults.forEach { sizes[it] = prefs.getInt("size.$it", 1).coerceIn(1, 2) }
        loaded = true
    }

    private fun save(context: Context) {
        context.getSharedPreferences("hayalos_widget_layout", Context.MODE_PRIVATE).edit()
            .putString("order", order.joinToString(",")).apply()
    }

    fun move(context: Context, key: String, delta: Int) {
        val from = order.indexOf(key)
        val to = (from + delta).coerceIn(0, order.lastIndex)
        if (from < 0 || from == to) return
        val item = order.removeAt(from)
        order.add(to, item)
        save(context)
    }

    fun cycleSize(context: Context, key: String) {
        val next = if ((sizes[key] ?: 1) == 1) 2 else 1
        sizes[key] = next
        context.getSharedPreferences("hayalos_widget_layout", Context.MODE_PRIVATE).edit().putInt("size.$key", next).apply()
    }
}

private fun widgetEnabled(cfg: Cfg, key: String): Boolean = when (key) {
    "clock" -> cfg.wClock.value
    "weather" -> cfg.wWeather.value
    "prayer" -> cfg.wPrayer.value
    "media" -> cfg.wMedia.value
    "system" -> cfg.wSystem.value
    "favorites" -> cfg.wFav.value
    "recent" -> cfg.wRecent.value
    "quick" -> cfg.wQuick.value
    "analog" -> cfg.wAnalog.value
    "calendar" -> cfg.wCalendar.value
    "world" -> cfg.wWorld.value
    "notes" -> cfg.wNote.value
    "timer" -> cfg.wTimer.value
    else -> false
}

private fun widgetTitle(key: String): String = when (key) {
    "clock" -> "Saat ve tarih"
    "weather" -> "Hava durumu"
    "prayer" -> "Namaz vakitleri"
    "media" -> "Şu an çalıyor"
    "system" -> "Sistem durumu"
    "favorites" -> "Favoriler"
    "recent" -> "Son uygulamalar"
    "quick" -> "Hızlı erişim"
    "analog" -> "Analog saat"
    "calendar" -> "Takvim"
    "world" -> "Dünya saati"
    "notes" -> "Kişisel not"
    "timer" -> "Zamanlayıcı"
    else -> key
}

@Composable
private fun StudioWidget(key: String, ui: UiCtx, modifier: Modifier) {
    when (key) {
        "clock" -> Panel(modifier, "Saat ve tarih") { ClockBlock(ui, 34.sp, dateSize = 10.sp) }
        "weather" -> WeatherPanel(ui, modifier)
        "prayer" -> PrayerPanel(ui, modifier)
        "media" -> MediaPanel(ui, modifier)
        "system" -> SystemPanel(ui, modifier)
        "favorites" -> AppRowPanel(ui, "Favoriler", ui.favorites, "Henüz favori yok.", modifier, 36.dp)
        "recent" -> AppRowPanel(ui, "Son uygulamalar", ui.recents, "Henüz uygulama açılmadı.", modifier, 36.dp)
        "quick" -> QuickPanel(ui, modifier)
        "analog" -> AnalogClockPanel(modifier)
        "calendar" -> CalendarPanel(modifier)
        "world" -> WorldClockPanel(modifier)
        "notes" -> NotesPanel(ui, modifier)
        "timer" -> TimerPanel(ui, modifier)
    }
}

/** Dokunmatik ekranda uzun basıp sürükleyerek sırala; TV kumandasında Boyut düğmesiyle kartı büyüt/küçült. */
@Composable
fun StudioHome(ui: UiCtx) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { WidgetLayoutState.load(context) }
    val visible = WidgetLayoutState.order.filter { widgetEnabled(ui.cfg, it) }
    Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            BrandMark()
            Text("STUDIO • Uzun bas ve sürükle", color = LocalTheme.current.hues.a, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            StatusIcons(ui)
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(visible, key = { it }, span = { key -> GridItemSpan(if ((WidgetLayoutState.sizes[key] ?: 1) == 2) maxLineSpan else 1) }) { key ->
                val size = WidgetLayoutState.sizes[key] ?: 1
                var dragDistance = 0f
                Box(
                    Modifier.height(if (size == 2) 230.dp else 145.dp)
                        .pointerInput(key, visible) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { dragDistance = 0f },
                                onDragEnd = { dragDistance = 0f },
                                onDragCancel = { dragDistance = 0f },
                                onDrag = { change, amount ->
                                    change.consume()
                                    dragDistance += if (abs(amount.x) > abs(amount.y)) amount.x else amount.y
                                    if (abs(dragDistance) > 72f) {
                                        WidgetLayoutState.move(context, key, if (dragDistance > 0f) 1 else -1)
                                        dragDistance = 0f
                                    }
                                }
                            )
                        }
                ) {
                    StudioWidget(key, ui, Modifier.fillMaxSize())
                }
                // Boyut kontrolü ayrı bir satırda gösterilir; kumanda odağıyla kullanılabilir.
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Text(widgetTitle(key), color = Ink.muted, fontSize = 8.sp)
                    GlassButton(if (size == 2) "Küçült" else "Büyüt", Icons.Rounded.AspectRatio) {
                        WidgetLayoutState.cycleSize(context, key)
                    }
                }
            }
        }
        if (ui.cfg.wDock.value) DockBar(ui, Modifier.fillMaxWidth().height(60.dp), 38.dp)
    }
}
