package com.hayalos.launcher

import android.content.Context
import android.widget.Toast
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Slider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object ClockAppearancePrefs {
    val style = mutableIntStateOf(0)
    val color = mutableIntStateOf(-1)
    val size = mutableIntStateOf(1)
    val position = mutableIntStateOf(1)
    private var loaded = false
    fun load(context: Context) {
        if (loaded) return
        val p = context.getSharedPreferences("hayalos_clock_appearance", Context.MODE_PRIVATE)
        style.intValue = p.getInt("style", 0).coerceIn(0, 49)
        color.intValue = p.getInt("color", -1).coerceIn(-1, 13)
        size.intValue = p.getInt("size", 1).coerceIn(0, 3)
        position.intValue = p.getInt("position", 1).coerceIn(0, 2)
        loaded = true
    }
    fun sizeScale(): Float = when (size.intValue) { 0 -> 0.78f; 2 -> 1.18f; 3 -> 1.38f; else -> 1f }
    fun set(context: Context, key: String, value: Int) {
        val v = when (key) { "style" -> value.coerceIn(0, 49); "color" -> value.coerceIn(-1, 13); "size" -> value.coerceIn(0, 3); else -> value.coerceIn(0, 2) }
        when (key) { "style" -> style.intValue = v; "color" -> color.intValue = v; "size" -> size.intValue = v; "position" -> position.intValue = v }
        context.getSharedPreferences("hayalos_clock_appearance", Context.MODE_PRIVATE).edit().putInt(key, v).apply()
    }
}

val ClockStyleNames = listOf(
    "Dijital • Klasik", "Dijital • Aralıklı", "Dijital • Minimal", "Dijital • Yıldızlı", "Dijital • Köşeli",
    "Dijital • Bölmeli", "Dijital • Noktalı", "Dijital • Eğik", "Dijital • Retro", "Dijital • İnce",
    "Analog • Klasik", "Analog • Roma", "Analog • Minimal", "Analog • Neon", "Analog • Modern",
    "Analog • Altın", "Analog • Teknik", "Analog • Çift halka", "Analog • Beyaz", "Analog • Renkli",
    "Analog • Gümüş", "Analog • Koyu kadran", "Analog • İnce çizgi", "Analog • Kalın çizgi", "Analog • İndeks",
    "Analog • Dört yön", "Analog • Romen sade", "Analog • Çift indeks", "Analog • Açık kadran", "Analog • Gece",
    "Analog • Klasik altın", "Analog • Mavi çerçeve", "Analog • Yeşil çerçeve", "Analog • Mor çerçeve", "Analog • Mercan",
    "Analog • Kronograf", "Analog • Çift dakika", "Analog • Nokta indeks", "Analog • Çizgi indeks", "Analog • Minimal halka",
    "Dijital • Saniyeli", "Dijital • 12 saat", "Dijital • Nokta ayraç", "Dijital • Eğik ayraç", "Dijital • Çizgi ayraç",
    "Dijital • Geniş", "Dijital • Kompakt", "Dijital • Köşeli parantez", "Dijital • Retro LED", "Dijital • Cyber"
)

@Composable
fun ClockAppearanceDialog(ui: UiCtx, onDismiss: () -> Unit) {
    val context = LocalContext.current
    ClockAppearancePrefs.load(context)
    val theme = LocalTheme.current
    val swatches = listOf(theme.hues.a, Color.White, Color(0xFFFFD479), Color(0xFF72D8FF), Color(0xFF79E0B0), Color(0xFFC8A6FF), Color(0xFFFF8D83), Color(0xFF55D6C2), Color(0xFF5D8DFF), Color(0xFFB7A0FF), Color(0xFFFFA45B), Color(0xFFFF78B7), Color(0xFFFF5252), Color(0xFFB9C2CF), Color(0xFFE4E85B))
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxWidth(.90f).widthIn(max = 980.dp).heightIn(max = 760.dp).clip(RoundedCornerShape(22.dp)).background(themeColor(Color(0xF0121A2E), theme)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("SAAT TASARIMLARI", color = theme.hues.a, fontSize = 15.sp, fontWeight = FontWeight.Black)
                    Text("50 farklı saat biçiminden birini seç", color = Ink.muted, fontSize = 9.sp)
                }
                FocusBox(Modifier.size(34.dp), RoundedCornerShape(9.dp), onClick = onDismiss) { focused ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("✕", color = if (focused) Color.White else theme.hues.a, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                }
            }
            Row(Modifier.fillMaxWidth().height(76.dp).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.045f)), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                ClockBlock(ui, size = 22.sp, dateSize = 7.sp, editable = false, forceDate = true, compactDate = true)
            }
            LazyVerticalGrid(columns = GridCells.Adaptive(minSize = 145.dp), modifier = Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(ClockStyleNames.size) { index ->
                    val selected = ClockAppearancePrefs.style.intValue == index
                    FocusBox(Modifier.fillMaxWidth().height(43.dp), RoundedCornerShape(9.dp), selected = selected, onClick = { ClockAppearancePrefs.set(context, "style", index) }) { focused ->
                        Box(Modifier.fillMaxSize().padding(horizontal = 7.dp), contentAlignment = Alignment.CenterStart) {
                            Text("${index + 1}. ${ClockStyleNames[index]}", color = if (focused || selected) Color.White else themeColor(Color(0xFFD5DFEC), theme), fontSize = 8.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
                        }
                    }
                }
            }
            Text("SAAT RENGİ", color = theme.hues.a, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                swatches.forEachIndexed { index, swatch ->
                    val value = index - 1
                    FocusBox(Modifier.weight(1f).height(30.dp), RoundedCornerShape(8.dp), selected = ClockAppearancePrefs.color.intValue == value, onClick = { ClockAppearancePrefs.set(context, "color", value) }) { focused ->
                        Box(Modifier.fillMaxSize().padding(4.dp).clip(CircleShape).background(swatch), contentAlignment = Alignment.Center) {
                            if (ClockAppearancePrefs.color.intValue == value) Text("✓", color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                FocusBox(Modifier.weight(1f).height(34.dp), RoundedCornerShape(9.dp), onClick = { ClockAppearancePrefs.set(context, "size", (ClockAppearancePrefs.size.intValue + 1) % 4) }) { focused ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Boyut: " + listOf("Küçük", "Normal", "Büyük", "Çok büyük")[ClockAppearancePrefs.size.intValue], color = if (focused) Color.White else Ink.text, fontSize = 8.sp) }
                }
                FocusBox(Modifier.weight(1f).height(34.dp), RoundedCornerShape(9.dp), onClick = { ClockAppearancePrefs.set(context, "position", (ClockAppearancePrefs.position.intValue + 1) % 3) }) { focused ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Konum: " + listOf("Sol", "Orta", "Sağ")[ClockAppearancePrefs.position.intValue], color = if (focused) Color.White else Ink.text, fontSize = 8.sp) }
                }
            }
        }
    }
}

val HayalWidgetKeys = listOf(
    "clock", "weather", "prayer", "quran", "system", "media", "continue",
    "recent", "favorites", "quick", "analog", "calendar", "world", "notes",
    "timer", "news", "sports", "exchange", "appcards"
)

fun defaultWidgetsForTheme(themeId: String): Set<String> = setOf("prayer", "quran")

private fun defaultWidgetWidth(key: String): Int = when (key) {
    "prayer", "quran" -> 440
    "weather", "media", "system", "news", "sports", "exchange" -> 300
    else -> 240
}

private fun defaultWidgetHeight(themeId: String, key: String): Int = when (key) {
    "prayer", "quran" -> 230
    "news", "sports", "exchange" -> 160
    "timer" -> 104
    else -> 132
}

private fun layoutScope(themeId: String): String = "shared"

object WidgetLayoutState {
    val order = mutableStateListOf<String>()
    val sizes = mutableStateMapOf<String, Int>()
    val widths = mutableStateMapOf<String, Int>()
    val heights = mutableStateMapOf<String, Int>()
    val customWidths = mutableStateMapOf<String, Boolean>()
    val customHeights = mutableStateMapOf<String, Boolean>()
    val visibility = mutableStateMapOf<String, Boolean>()
    val accents = mutableStateMapOf<String, Int>()
    val shapes = mutableStateMapOf<String, Int>()
    val surfaceAlpha = mutableStateMapOf<String, Float>()
    val surfaceEnabled = mutableStateMapOf<String, Boolean>()
    val customTitles = mutableStateMapOf<String, String>()
    val contentScales = mutableStateMapOf<String, Float>()
    val alignments = mutableStateMapOf<String, Int>()
    private var loadedTheme: String? = null
    private val io = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val defaults = HayalWidgetKeys

    fun load(context: Context, themeId: String, defaultVisible: Set<String> = defaultWidgetsForTheme(themeId)) {
        if (loadedTheme == layoutScope(themeId)) return
        val prefs = context.getSharedPreferences("hayalos_widget_layout", Context.MODE_PRIVATE)
        if (!prefs.contains("order.shared")) {
            val legacyIds = listOf(themeId, "midnight", "aurora", "ember", "mosaic-ruby", "mosaic-violet", "horizon", "atlas", "zen", "cinema", "vatan", "mosaic-glass")
            val sourceId = legacyIds.distinct().firstOrNull { prefs.contains("order.$it") }
            if (sourceId != null && sourceId != "shared") {
                val editor = prefs.edit()
                fun copyValue(from: String, to: String) {
                    when (val value = prefs.all[from]) {
                        is String -> editor.putString(to, value)
                        is Int -> editor.putInt(to, value)
                        is Float -> editor.putFloat(to, value)
                        is Boolean -> editor.putBoolean(to, value)
                        is Long -> editor.putLong(to, value)
                    }
                }
                copyValue("order.$sourceId", "order.shared")
                copyValue("visible.$sourceId", "visible.shared")
                defaults.forEach { key ->
                    listOf("size", "width", "height", "alignment", "contentScale", "title", "accent", "shape", "surfaceAlpha", "surfaceEnabled")
                        .forEach { field -> copyValue("$field.$sourceId.$key", "$field.shared.$key") }
                }
                editor.apply()
            }
        }
        val saved = prefs.getString("order.shared", null)?.split(",")?.filter { it in defaults }.orEmpty()
        order.clear()
        order.addAll((saved + defaults).distinct())
        defaults.forEach { key ->
            sizes[key] = prefs.getInt("size.${layoutScope(themeId)}.$key", 1).coerceIn(1, 2)
            alignments[key] = prefs.getInt("alignment.${layoutScope(themeId)}.$key", 1).coerceIn(0, 2)
            customWidths[key] = prefs.contains("width.${layoutScope(themeId)}.$key")
            customHeights[key] = prefs.contains("height.${layoutScope(themeId)}.$key")
            widths[key] = prefs.getInt("width.${layoutScope(themeId)}.$key", defaultWidgetWidth(key)).coerceIn(120, 640)
            heights[key] = prefs.getInt("height.${layoutScope(themeId)}.$key", defaultWidgetHeight(themeId, key)).coerceIn(72, 360)
        }
        val savedVisible = prefs.getString("visible.${layoutScope(themeId)}", null)?.split(",")?.toSet()
        visibility.clear()
        defaults.forEach { visibility[it] = if (savedVisible == null) it in defaultVisible else it in savedVisible }
        defaults.forEach { accents[it] = prefs.getInt("accent.${layoutScope(themeId)}.$it", -1); shapes[it] = prefs.getInt("shape.${layoutScope(themeId)}.$it", 0).coerceIn(0, 3); surfaceAlpha[it] = prefs.getFloat("surfaceAlpha.${layoutScope(themeId)}.$it", 0.16f).coerceIn(0f, 1f); surfaceEnabled[it] = prefs.getBoolean("surfaceEnabled.${layoutScope(themeId)}.$it", true); customTitles[it] = prefs.getString("title.${layoutScope(themeId)}.$it", "") ?: ""; contentScales[it] = prefs.getFloat("contentScale.${layoutScope(themeId)}.$it", 1f).coerceIn(0.7f, 1.5f) }
        loadedTheme = layoutScope(themeId)
        io.launch {
            val values = try {
                HayalSettingsRepository(context).configValues().first()
            } catch (cancel: kotlinx.coroutines.CancellationException) {
                throw cancel
            } catch (_: Exception) {
                // DataStore okunamazsa SharedPreferences'tan yüklenen güvenli varsayılanlarla devam et.
                emptyMap()
            }
            // Compose durumları yalnızca ana iş parçacığında güncellenir.
            withContext(Dispatchers.Main.immediate) {
                if (loadedTheme != layoutScope(themeId)) return@withContext
                val storedOrder = if (prefs.contains("order.${layoutScope(themeId)}")) null else
                    (values["order.${layoutScope(themeId)}"] as? String ?: values["widget_order_${layoutScope(themeId)}"] as? String)
                if (!storedOrder.isNullOrBlank()) {
                    order.clear()
                    order.addAll((storedOrder.split(",").filter { it in defaults } + defaults).distinct())
                }
                val visibleKey = "visible.${layoutScope(themeId)}"
                if (!prefs.contains(visibleKey)) {
                    val storedVisible = values[visibleKey] as? String
                    if (storedVisible != null) defaults.forEach { visibility[it] = it in storedVisible.split(",").toSet() }
                }
                defaults.forEach { key ->
                    val sizeKey = "size.${layoutScope(themeId)}.$key"
                    val storedSize = if (prefs.contains(sizeKey)) null else
                        (values[sizeKey] as? Int ?: values["widget_size_${themeId}_$key"] as? Int)
                    if (storedSize != null) sizes[key] = storedSize.coerceIn(1, 2)

                    val widthKey = "width.${layoutScope(themeId)}.$key"
                    if (!prefs.contains(widthKey)) (values[widthKey] as? Int)?.let {
                        customWidths[key] = true
                        widths[key] = (if (key in setOf("news", "sports", "exchange") && it == 218) 520 else if (key in setOf("prayer", "quran") && it == 218) 360 else if (key == "continue" && it == 218) 340 else it).coerceIn(80, 640)
                    }
                    val heightKey = "height.${layoutScope(themeId)}.$key"
                    if (!prefs.contains(heightKey)) (values[heightKey] as? Int)?.let {
                        customHeights[key] = true
                        heights[key] = (if (key in setOf("news", "sports", "exchange") && it == 86) 54 else if (key in setOf("prayer", "quran") && it == 86) 160 else if (key == "continue" && it == 86) 116 else if (key == "appcards" && it == 86) 132 else it).coerceIn(50, 360)
                    }
                    val accentKey = "accent.${layoutScope(themeId)}.$key"
                    if (!prefs.contains(accentKey)) (values[accentKey] as? Int)?.let { accents[key] = it }
                    val shapeKey = "shape.${layoutScope(themeId)}.$key"
                    if (!prefs.contains(shapeKey)) (values[shapeKey] as? Int)?.let { shapes[key] = it.coerceIn(0, 3) }
                    val alphaKey = "surfaceAlpha.${layoutScope(themeId)}.$key"
                    if (!prefs.contains(alphaKey)) (values[alphaKey] as? Float)?.let { surfaceAlpha[key] = it.coerceIn(0f, 1f) }
                    val enabledKey = "surfaceEnabled.${layoutScope(themeId)}.$key"
                    if (!prefs.contains(enabledKey)) (values[enabledKey] as? Boolean)?.let { surfaceEnabled[key] = it }
                }
            }
        }
    }

    private fun save(context: Context, themeId: String) {
        val editor = context.getSharedPreferences("hayalos_widget_layout", Context.MODE_PRIVATE).edit()
            .putString("order.${layoutScope(themeId)}", order.filter { it in defaults }.distinct().joinToString(","))
            .putString("visible.${layoutScope(themeId)}", visibility.filterValues { it }.keys.joinToString(","))
        defaults.forEach { key ->
            editor.putInt("size.${layoutScope(themeId)}.$key", sizes[key] ?: 1)
                .putInt("width.${layoutScope(themeId)}.$key", width(key))
                .putInt("height.${layoutScope(themeId)}.$key", height(key))
                .putFloat("contentScale.${layoutScope(themeId)}.$key", contentScale(key))
                .putInt("alignment.${layoutScope(themeId)}.$key", alignments[key] ?: 1)
                .putString("title.${layoutScope(themeId)}.$key", title(key))
                .putInt("accent.${layoutScope(themeId)}.$key", accent(key))
                .putInt("shape.${layoutScope(themeId)}.$key", shapes[key] ?: 0)
                .putFloat("surfaceAlpha.${layoutScope(themeId)}.$key", rawAlpha(key))
                .putBoolean("surfaceEnabled.${layoutScope(themeId)}.$key", surfaceEnabled[key] != false)
        }
        editor.apply()
        val snapshot = defaults.associateWith { sizes[it] ?: 1 }
        io.launch {
            try {
                HayalSettingsRepository(context).setWidgetLayout(layoutScope(themeId), order.joinToString(","), snapshot)
            } catch (cancel: kotlinx.coroutines.CancellationException) {
                throw cancel
            } catch (_: Exception) {
                // SharedPreferences kaydı zaten tamamlandı; DataStore hatası uygulamayı düşürmemeli.
            }
        }
    }

    fun saveForAlignment(context: Context, themeId: String) {
        val editor = context.getSharedPreferences("hayalos_widget_layout", Context.MODE_PRIVATE).edit()
        defaults.forEach { key -> editor.putInt("alignment.${layoutScope(themeId)}.$key", (alignments[key] ?: 1).coerceIn(0, 2)) }
        editor.apply()
    }

    fun move(context: Context, themeId: String, key: String, delta: Int) {
        moveTo(context, themeId, key, order.indexOf(key) + delta)
    }

    /** Sürükleme sırasında yalnızca ekranda görünen widget'lar arasında yer değiştirir. */
    fun moveVisible(context: Context, themeId: String, key: String, delta: Int, visibleKeys: Set<String>) {
        val visibleOrder = order.filter { it in visibleKeys }
        val fromVisible = visibleOrder.indexOf(key)
        if (fromVisible < 0 || visibleOrder.isEmpty()) return
        val toVisible = (fromVisible + delta).coerceIn(0, visibleOrder.lastIndex)
        if (fromVisible == toVisible) return
        val targetKey = visibleOrder[toVisible]
        val from = order.indexOf(key)
        val target = order.indexOf(targetKey)
        if (from < 0 || target < 0) return
        order[from] = targetKey
        order[target] = key
        save(context, themeId)
    }

    fun moveDirectional(context: Context, themeId: String, key: String, dx: Int, dy: Int, columns: Int) {
        val from = order.indexOf(key)
        if (from < 0) return
        val count = columns.coerceAtLeast(1)
        val row = from / count
        val column = from % count
        val targetRow = (row + dy).coerceAtLeast(0)
        val targetColumn = (column + dx).coerceIn(0, count - 1)
        moveTo(context, themeId, key, targetRow * count + targetColumn)
    }

    /** Seçilen widget grubunu, kendi sırasını koruyarak görünür yerleşimde birlikte taşır. */
    fun moveVisibleGroup(context: Context, themeId: String, keys: Set<String>, delta: Int, visibleKeys: Set<String>) {
        if (keys.isEmpty() || delta == 0) return
        val visibleOrder = order.filter { it in visibleKeys }.toMutableList()
        val selected = keys intersect visibleOrder.toSet()
        if (selected.isEmpty()) return
        repeat(kotlin.math.abs(delta)) {
            val indices = visibleOrder.indices.filter { visibleOrder[it] in selected }
            val ordered = if (delta < 0) indices else indices.asReversed()
            ordered.forEach { index ->
                val target = index + if (delta < 0) -1 else 1
                if (target in visibleOrder.indices && visibleOrder[target] !in selected) {
                    val item = visibleOrder[index]
                    visibleOrder[index] = visibleOrder[target]
                    visibleOrder[target] = item
                }
            }
        }
        val positions = order.indices.filter { order[it] in visibleKeys }
        positions.forEachIndexed { index, position -> order[position] = visibleOrder[index] }
        save(context, themeId)
    }

    fun moveVisibleDirectional(
        context: Context, themeId: String, key: String, dx: Int, dy: Int,
        columns: Int, visibleKeys: Set<String>
    ) {
        val visibleOrder = order.filter { it in visibleKeys }
        val from = visibleOrder.indexOf(key)
        if (from < 0) return
        val count = columns.coerceAtLeast(1)
        val row = from / count
        val column = from % count
        val targetRow = (row + dy).coerceAtLeast(0)
        val targetColumn = (column + dx).coerceIn(0, count - 1)
        val target = (targetRow * count + targetColumn).coerceIn(0, visibleOrder.lastIndex)
        if (target == from) return
        val targetKey = visibleOrder[target]
        val sourceIndex = order.indexOf(key)
        val targetIndex = order.indexOf(targetKey)
        if (sourceIndex < 0 || targetIndex < 0) return
        order[sourceIndex] = targetKey
        order[targetIndex] = key
        save(context, themeId)
    }

    private fun moveTo(context: Context, themeId: String, key: String, target: Int) {
        val from = order.indexOf(key)
        val to = target.coerceIn(0, order.lastIndex)
        if (from < 0 || from == to) return
        val item = order.removeAt(from)
        order.add(to, item)
        save(context, themeId)
    }

    fun toggleVisibility(context: Context, themeId: String, key: String) {
        if (key !in defaults) return
        if (key !in order) order.add(key)
        visibility[key] = !(visibility[key] ?: false)
        save(context, themeId)
    }

    fun setVisibility(context: Context, themeId: String, key: String, visible: Boolean) {
        if (key !in defaults) return
        if (key !in order) order.add(key)
        visibility[key] = visible
        save(context, themeId)
    }

    fun isVisible(key: String): Boolean = visibility[key] == true

    fun width(key: String): Int = widths[key] ?: 218
    fun height(key: String): Int = heights[key] ?: 145
    fun title(key: String): String = customTitles[key].orEmpty()
    fun setTitle(context: Context, themeId: String, key: String, value: String) {
        val clean = value.take(32)
        customTitles[key] = clean
        context.getSharedPreferences("hayalos_widget_layout", Context.MODE_PRIVATE).edit().putString("title.${layoutScope(themeId)}.$key", clean).apply()
    }
    fun contentScale(key: String): Float = contentScales[key] ?: 1f
    fun setContentScale(context: Context, themeId: String, key: String, value: Float) {
        val scale = value.coerceIn(0.7f, 1.5f)
        contentScales[key] = scale
        context.getSharedPreferences("hayalos_widget_layout", Context.MODE_PRIVATE).edit().putFloat("contentScale.${layoutScope(themeId)}.$key", scale).apply()
    }

    fun resize(context: Context, themeId: String, key: String, width: Int? = null, height: Int? = null) {
        if (key !in defaults) return
        if (width != null) { widths[key] = width.coerceIn(120, 640); customWidths[key] = true }
        if (height != null) { heights[key] = height.coerceIn(72, 360); customHeights[key] = true }
        context.getSharedPreferences("hayalos_widget_layout", Context.MODE_PRIVATE).edit()
            .putInt("width.${layoutScope(themeId)}.$key", widths[key] ?: defaultWidgetWidth(key))
            .putInt("height.${layoutScope(themeId)}.$key", heights[key] ?: defaultWidgetHeight(themeId, key))
            .apply()
    }

    /** Yalnızca seçilen widget'ın görünüm ve boyut ayarlarını varsayılana döndürür. */
    fun resetWidget(context: Context, themeId: String, key: String) {
        if (key !in defaults) return
        sizes[key] = 1
        widths[key] = defaultWidgetWidth(key)
        heights[key] = defaultWidgetHeight(themeId, key)
        customWidths[key] = false
        customHeights[key] = false
        accents[key] = -1
        shapes[key] = 0
        surfaceAlpha[key] = 0.16f
        surfaceEnabled[key] = true
        customTitles[key] = ""
        contentScales[key] = 1f
        alignments[key] = 1
        val prefs = context.getSharedPreferences("hayalos_widget_layout", Context.MODE_PRIVATE)
        prefs.edit()
            .remove("width.${layoutScope(themeId)}.$key")
            .remove("height.${layoutScope(themeId)}.$key")
            .putInt("size.${layoutScope(themeId)}.$key", 1)
            .putInt("accent.${layoutScope(themeId)}.$key", -1)
            .putInt("shape.${layoutScope(themeId)}.$key", 0)
            .putFloat("surfaceAlpha.${layoutScope(themeId)}.$key", 0.16f)
            .putBoolean("surfaceEnabled.${layoutScope(themeId)}.$key", true)
            .putString("title.${layoutScope(themeId)}.$key", "")
            .putFloat("contentScale.${layoutScope(themeId)}.$key", 1f)
            .putInt("alignment.${layoutScope(themeId)}.$key", 1)
            .apply()
        io.launch {
            runCatching {
                HayalSettingsRepository(context).removeConfigValues(
                    setOf("width.${layoutScope(themeId)}.$key", "height.${layoutScope(themeId)}.$key")
                )
            }
        }
    }

    fun accent(key: String): Int = accents[key] ?: -1
    fun alpha(key: String): Float = if (surfaceEnabled[key] == false) 0f else rawAlpha(key)
    fun rawAlpha(key: String): Float = surfaceAlpha[key] ?: 0.16f
    fun setSurface(context: Context, themeId: String, key: String, enabled: Boolean, alpha: Float) {
        surfaceEnabled[key] = enabled
        surfaceAlpha[key] = alpha.coerceIn(0f, 1f)
        context.getSharedPreferences("hayalos_widget_layout", Context.MODE_PRIVATE).edit()
            .putBoolean("surfaceEnabled.${layoutScope(themeId)}.$key", enabled)
            .putFloat("surfaceAlpha.${layoutScope(themeId)}.$key", alpha.coerceIn(0f, 1f)).apply()
    }

    fun cycleSurfaceAlpha(context: Context, themeId: String, key: String) {
        if (key !in defaults) return
        val levels = listOf(0f, 0.15f, 0.30f, 0.50f, 0.75f, 1f)
        val current = if (surfaceEnabled[key] == false) 0f else rawAlpha(key)
        val next = levels.firstOrNull { it > current + 0.02f } ?: 0f
        setSurface(context, themeId, key, next > 0f, next)
    }

    fun adjustAllContentScales(context: Context, themeId: String, delta: Float) {
        defaults.forEach { key ->
            setContentScale(context, themeId, key, (contentScale(key) + delta).coerceIn(0.7f, 1.5f))
        }
    }

    fun cycleAccent(context: Context, themeId: String, key: String) {
        val current = accents[key] ?: -1
        val next = if (current >= Palettes.lastIndex) -1 else current + 1
        accents[key] = next
        context.getSharedPreferences("hayalos_widget_layout", Context.MODE_PRIVATE).edit().putInt("accent.${layoutScope(themeId)}.$key", next).apply()
    }

    fun cycleShape(context: Context, themeId: String, key: String) {
        val next = ((shapes[key] ?: 0) + 1) % 4
        shapes[key] = next
        context.getSharedPreferences("hayalos_widget_layout", Context.MODE_PRIVATE).edit().putInt("shape.${layoutScope(themeId)}.$key", next).apply()
    }

    fun cycleSize(context: Context, themeId: String, key: String) {
        if (key !in defaults) return
        val next = if ((sizes[key] ?: 1) == 1) 2 else 1
        sizes[key] = next
        val factor = if (next == 2) 1.25f else 0.8f
        resize(
            context, themeId, key,
            width = (width(key) * factor).toInt(),
            height = (height(key) * factor).toInt()
        )
        save(context, themeId)
    }

    fun reset(context: Context, themeId: String, defaultVisible: Set<String> = defaultWidgetsForTheme(themeId)) {
        order.clear()
        order.addAll(defaults)
        defaults.forEach {
            sizes[it] = 1
            widths[it] = defaultWidgetWidth(it)
            heights[it] = defaultWidgetHeight(themeId, it)
            visibility[it] = it in defaultVisible
            accents[it] = -1
            shapes[it] = 0
            surfaceAlpha[it] = 0.16f
            surfaceEnabled[it] = true
            customWidths[it] = false
            customHeights[it] = false
            customTitles[it] = ""
            contentScales[it] = 1f
            alignments[it] = 1
        }
        val prefs = context.getSharedPreferences("hayalos_widget_layout", Context.MODE_PRIVATE)
        prefs.edit().putString("order.${layoutScope(themeId)}", order.joinToString(",")).putString("visible.${layoutScope(themeId)}", visibility.filterValues { it }.keys.joinToString(",")).apply()
        prefs.edit().also { e -> defaults.forEach { e.putInt("size.${layoutScope(themeId)}.$it", 1); e.putInt("alignment.${layoutScope(themeId)}.$it", 1); e.remove("width.${layoutScope(themeId)}.$it"); e.remove("height.${layoutScope(themeId)}.$it"); e.remove("title.${layoutScope(themeId)}.$it"); e.putFloat("contentScale.${layoutScope(themeId)}.$it", 1f); e.putInt("accent.${layoutScope(themeId)}.$it", -1); e.putInt("shape.${layoutScope(themeId)}.$it", 0); e.putBoolean("surfaceEnabled.${layoutScope(themeId)}.$it", true); e.putFloat("surfaceAlpha.${layoutScope(themeId)}.$it", 0.16f); customWidths[it] = false; customHeights[it] = false }; e.apply() }
        val migratedKeys = buildSet {
            add("order.${layoutScope(themeId)}"); add("visible.${layoutScope(themeId)}")
            defaults.forEach { key ->
                add("size.${layoutScope(themeId)}.$key"); add("width.${layoutScope(themeId)}.$key"); add("height.${layoutScope(themeId)}.$key")
                add("accent.${layoutScope(themeId)}.$key"); add("shape.${layoutScope(themeId)}.$key")
                add("surfaceAlpha.${layoutScope(themeId)}.$key"); add("surfaceEnabled.${layoutScope(themeId)}.$key")
            }
        }
        // Sıfırlama sonrasında save() çağrısı varsayılan genişlik/yükseklikleri
        // yeniden SharedPreferences'a yazar ve özel boyut bayraklarını yanlışlıkla açık bırakır.
        // Yerleşim SharedPreferences'ta zaten kaydedildi; eski DataStore anahtarlarını kaldırmak yeterli.
        io.launch { HayalSettingsRepository(context).removeConfigValues(migratedKeys) }
    }
}

@Composable
fun WidgetEditDialog(
    key: String,
    ui: UiCtx,
    context: Context,
    themeId: String,
    onDismiss: () -> Unit
) {
    val defaultTitle = widgetTitle(key)
    var customTitle by remember(key, themeId) { mutableStateOf(WidgetLayoutState.title(key)) }
    var feedSources by remember(key, themeId) {
        mutableStateOf(context.getSharedPreferences("hayalos_feed_sources", Context.MODE_PRIVATE)
            .getString(if (key == "sports") "sports" else "news", "") ?: "")
    }
    val baseDensity = LocalDensity.current
    val screenConfig = LocalConfiguration.current
    val compactMobile = screenConfig.screenWidthDp < 600
    val maxWidgetHeight = if (screenConfig.screenHeightDp < 760) 150f else 260f
    val currentWidgetHeight = WidgetLayoutState.height(key).coerceIn(72, maxWidgetHeight.toInt())
    val menuDensity = if (compactMobile) Density(baseDensity.density * 0.62f, baseDensity.fontScale / 0.62f) else baseDensity
    // TV kumandasında düzenleme penceresi açıldığında odak, alttaki ekranda kalmasın.
    val dialogInitialFocus = remember(key, themeId) { FocusRequester() }
    LaunchedEffect(key, themeId) {
        kotlinx.coroutines.delay(120)
        runCatching { dialogInitialFocus.requestFocus() }
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        CompositionLocalProvider(LocalDensity provides menuDensity) {
        Column(
            Modifier.fillMaxWidth(0.88f).widthIn(max = 300.dp).heightIn(max = 560.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(themeColor(Color(0xF2101828), LocalTheme.current)).verticalScroll(rememberScrollState()).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(customTitle.ifBlank { defaultTitle }, color = Ink.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(value = customTitle, onValueChange = { customTitle = it.take(32); WidgetLayoutState.setTitle(context, themeId, key, customTitle) }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Widget başlığı") }, placeholder = { Text(defaultTitle) })
            Text("Basılı tutup sürükle: taşı • Kumandada OK uzun bas: düzenle", color = Ink.muted, fontSize = 9.sp)
            Text("Genişlik: ${WidgetLayoutState.width(key)} dp", color = Ink.muted, fontSize = 10.sp)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                GlassButton("−", Icons.Rounded.Remove, Modifier.focusRequester(dialogInitialFocus)) { WidgetLayoutState.resize(context, themeId, key, width = WidgetLayoutState.width(key) - 16) }
                Slider(value = WidgetLayoutState.width(key).toFloat(), onValueChange = { WidgetLayoutState.resize(context, themeId, key, width = it.toInt()) }, valueRange = 120f..640f, modifier = Modifier.weight(1f))
                GlassButton("+", Icons.Rounded.Add) { WidgetLayoutState.resize(context, themeId, key, width = WidgetLayoutState.width(key) + 16) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Hassas ayar", color = Ink.muted, fontSize = 9.sp, modifier = Modifier.weight(1f))
                GlassButton("−4 dp", Icons.Rounded.Remove) { WidgetLayoutState.resize(context, themeId, key, width = WidgetLayoutState.width(key) - 4) }
                GlassButton("+4 dp", Icons.Rounded.Add) { WidgetLayoutState.resize(context, themeId, key, width = WidgetLayoutState.width(key) + 4) }
            }
            Text("İçerik ölçeği: %${(WidgetLayoutState.contentScale(key) * 100).toInt()}", color = Ink.muted, fontSize = 10.sp)
            Slider(value = WidgetLayoutState.contentScale(key), onValueChange = { WidgetLayoutState.setContentScale(context, themeId, key, it) }, valueRange = 0.7f..1.5f)
            Text("Yükseklik: ${currentWidgetHeight} dp", color = Ink.muted, fontSize = 10.sp)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                GlassButton("−", Icons.Rounded.Remove) { WidgetLayoutState.resize(context, themeId, key, height = (currentWidgetHeight - 12).coerceAtLeast(72)) }
                Slider(value = currentWidgetHeight.toFloat(), onValueChange = { WidgetLayoutState.resize(context, themeId, key, height = it.toInt()) }, valueRange = 72f..maxWidgetHeight, modifier = Modifier.weight(1f))
                GlassButton("+", Icons.Rounded.Add) { WidgetLayoutState.resize(context, themeId, key, height = (currentWidgetHeight + 12).coerceAtMost(maxWidgetHeight.toInt())) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Hassas ayar", color = Ink.muted, fontSize = 9.sp, modifier = Modifier.weight(1f))
                GlassButton("−4 dp", Icons.Rounded.Remove) { WidgetLayoutState.resize(context, themeId, key, height = (WidgetLayoutState.height(key) - 4).coerceAtLeast(72)) }
                GlassButton("+4 dp", Icons.Rounded.Add) { WidgetLayoutState.resize(context, themeId, key, height = (WidgetLayoutState.height(key) + 4).coerceAtMost(maxWidgetHeight.toInt())) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GlassButton("Renk", Icons.Rounded.Tune, Modifier.weight(1f)) { WidgetLayoutState.cycleAccent(context, themeId, key) }
                GlassButton("Şekil", Icons.Rounded.AspectRatio, Modifier.weight(1f)) { WidgetLayoutState.cycleShape(context, themeId, key) }
            }
            GlassButton("Bu widget'ı varsayılana döndür", Icons.Rounded.Tune, Modifier.fillMaxWidth()) {
                WidgetLayoutState.resetWidget(context, themeId, key)
                customTitle = ""
            }
            GlassButton(if (WidgetLayoutState.alpha(key) > 0f) "Kart arka planını kapat" else "Kart arka planını aç", Icons.Rounded.Tune, Modifier.fillMaxWidth()) {
                WidgetLayoutState.setSurface(context, themeId, key, WidgetLayoutState.alpha(key) <= 0f, WidgetLayoutState.rawAlpha(key).takeIf { it > 0f } ?: 0.16f)
            }
            Text("Arka plan saydamlığı: %${(WidgetLayoutState.rawAlpha(key) * 100).toInt()}", color = Ink.muted, fontSize = 10.sp)
            Slider(value = WidgetLayoutState.rawAlpha(key), onValueChange = { WidgetLayoutState.setSurface(context, themeId, key, true, it) }, valueRange = 0f..1f)
            if (key == "clock") {
                ClockAppearancePrefs.load(context)
                val styles = ClockStyleNames
                val colors = listOf("Tema rengi", "Beyaz", "Altın", "Buz mavisi", "Zümrüt", "Mor", "Mercan", "Turkuaz", "Safir", "Lavanta", "Turuncu", "Pembe", "Kırmızı", "Gümüş", "Limon")
                val sizes = listOf("Küçük", "Normal", "Büyük", "Çok büyük")
                val positions = listOf("Sola yakın", "Orta", "Sağa yakın")
                GlassButton("Saat görünümü: ${styles[ClockAppearancePrefs.style.intValue]}", Icons.Rounded.Tune, Modifier.fillMaxWidth()) {
                    ClockAppearancePrefs.set(context, "style", (ClockAppearancePrefs.style.intValue + 1) % styles.size)
                }
                GlassButton("Saat rengi: ${colors[ClockAppearancePrefs.color.intValue + 1]}", Icons.Rounded.Tune, Modifier.fillMaxWidth()) {
                    ClockAppearancePrefs.set(context, "color", if (ClockAppearancePrefs.color.intValue >= 13) -1 else ClockAppearancePrefs.color.intValue + 1)
                }
                GlassButton("Saat boyutu: ${sizes[ClockAppearancePrefs.size.intValue]}", Icons.Rounded.AspectRatio, Modifier.fillMaxWidth()) {
                    ClockAppearancePrefs.set(context, "size", (ClockAppearancePrefs.size.intValue + 1) % sizes.size)
                }
                GlassButton("Saat konumu: ${positions[ClockAppearancePrefs.position.intValue]}", Icons.Rounded.Tune, Modifier.fillMaxWidth()) {
                    ClockAppearancePrefs.set(context, "position", (ClockAppearancePrefs.position.intValue + 1) % positions.size)
                }
                Text("Tarih görünümü Ayarlar > Saat ve Tarih bölümünden açılıp kapatılır.", color = Ink.muted, fontSize = 9.sp)
            }
            when (key) {
                "notes" -> GlassButton("Not içeriğini düzenle", Icons.Rounded.Edit, Modifier.fillMaxWidth()) { onDismiss(); ui.editNote() }
                "appcards" -> GlassButton("Uygulama kartlarını yönet", Icons.Rounded.Apps, Modifier.fillMaxWidth()) { onDismiss(); ui.goApps("Tümü") }
                "prayer" -> Text("Namaz şehri, müezzin sesi ve vakit bildirimleri Ayarlar bölümündeki Namaz ve ezan ayarlarından yönetilir.", color = Ink.muted, fontSize = 9.sp)
                "quran" -> GlassButton("Kur’an okuyucuyu aç", Icons.Rounded.MenuBook, Modifier.fillMaxWidth()) { onDismiss(); ui.go("quran") }
                "quick" -> GlassButton("Hızlı ayarları aç", Icons.Rounded.Tune, Modifier.fillMaxWidth()) { onDismiss(); ui.quick() }
                "weather" -> Text("Hava durumu şehri Ayarlar > Ana ekran bölümünden yönetilir.", color = Ink.muted, fontSize = 9.sp)
                "news", "sports", "exchange" -> {
                    if (key == "news" || key == "sports") {
                        Text(if (key == "news") "Haber RSS kaynakları (her satıra bir RSS/Atom adresi). Boş bırakırsan Türkiye haber kaynakları otomatik kullanılır." else "Spor RSS/Atom kaynakları (her satıra bir adres). Boş bırakırsan otomatik futbol skorları kullanılır.", color = Ink.muted, fontSize = 9.sp)
                        OutlinedTextField(value = feedSources, onValueChange = { feedSources = it }, modifier = Modifier.fillMaxWidth().height(100.dp), placeholder = { Text("https://…/rss.xml") }, textStyle = androidx.compose.ui.text.TextStyle(color = Ink.text, fontSize = 9.sp), maxLines = 5)
                        GlassButton("Akış adreslerini kaydet", Icons.Rounded.Tune, Modifier.fillMaxWidth()) {
                            context.getSharedPreferences("hayalos_feed_sources", Context.MODE_PRIVATE).edit()
                                .putString(if (key == "sports") "sports" else "news", feedSources.lines().map { it.trim() }.filter { it.startsWith("https://") || it.startsWith("http://") }.distinct().take(10).joinToString("\n"))
                                .apply()
                            Toast.makeText(context, "Akış kaynakları kaydedildi. Yenileme aralığında uygulanacak.", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GlassButton("Kaldır", Icons.Rounded.Delete, Modifier.weight(1f)) {
                    ui.cfg.setWidgetEnabled(key, false)
                    WidgetLayoutState.setVisibility(context, themeId, key, false)
                    onDismiss()
                }
                GlassButton("Tamam", Icons.Rounded.Stop, Modifier.weight(1f), onClick = onDismiss)
            }
        }
        }
    }
}

@Composable
private fun StudioAction(icon: ImageVector, onClick: () -> Unit) {
    val hues = LocalTheme.current.hues
    FocusBox(Modifier.size(28.dp), CircleShape, onClick = onClick) { focused ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = if (focused) hues.a else Ink.text, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun WidgetAddDialog(
    ui: UiCtx,
    context: Context,
    themeId: String,
    hiddenKeys: List<String>,
    onDismiss: () -> Unit
) {
    // TV'de pencere açıldığında odak arka ekranda kalırsa ilk seçim kumandayla
    // yapılamıyor. İlk ekleme düğmesine, liste boşsa kapatma düğmesine odak ver.
    val firstActionFocus = remember(themeId, hiddenKeys.firstOrNull()) { FocusRequester() }
    LaunchedEffect(themeId, hiddenKeys.firstOrNull()) {
        kotlinx.coroutines.delay(120)
        runCatching { firstActionFocus.requestFocus() }
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.fillMaxWidth(0.88f).widthIn(max = 420.dp).heightIn(max = 420.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(themeColor(Color(0xF2101828), LocalTheme.current))
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Widget ekle", color = Ink.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text("Ana ekranda göstermek istediğin bileşeni seç. Kapalı özellikler gerekiyorsa otomatik etkinleştirilir.", color = Ink.muted, fontSize = 10.sp)
            if (hiddenKeys.isEmpty()) {
                Text("Eklenebilecek başka widget yok. Tüm widget'lar ana ekranda etkin.", color = Ink.muted, fontSize = 11.sp)
            } else {
                hiddenKeys.forEach { key ->
                    val enabled = widgetEnabled(ui.cfg, key)
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.045f)).padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(widgetTitle(key), color = Ink.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Text(if (enabled) "Etkin • Ana ekranda gizli" else "Özellik kapalı • Ekleme sırasında etkinleştirilecek", color = Ink.muted, fontSize = 8.sp)
                        }
                        GlassButton(
                            if (enabled) "Ekle" else "Etkinleştir",
                            Icons.Rounded.Add,
                            modifier = if (key == hiddenKeys.firstOrNull()) Modifier.focusRequester(firstActionFocus) else Modifier
                        ) {
                            ui.cfg.setWidgetEnabled(key, true)
                            WidgetLayoutState.setVisibility(context, themeId, key, true)
                        }
                    }
                }
            }
            GlassButton(
                "Tamam", Icons.Rounded.Stop,
                Modifier.fillMaxWidth().then(if (hiddenKeys.isEmpty()) Modifier.focusRequester(firstActionFocus) else Modifier),
                onClick = onDismiss
            )
        }
    }
}

fun widgetEnabled(cfg: Cfg, key: String): Boolean = when (key) {
    // Modül kapalıysa ilgili widget'lar gizlenir; kullanıcı yerleşimi korunur.
    "clock" -> cfg.moduleLifestyle.value && cfg.wClock.value
    "weather" -> cfg.moduleLifestyle.value && cfg.wWeather.value
    "calendar" -> cfg.moduleLifestyle.value && cfg.wCalendar.value
    "world" -> cfg.moduleLifestyle.value && cfg.wWorld.value
    "notes" -> cfg.moduleLifestyle.value && cfg.wNote.value
    "timer" -> cfg.moduleLifestyle.value && cfg.wTimer.value
    "prayer" -> cfg.modulePrayer.value && cfg.wPrayer.value
    "quran" -> cfg.modulePrayer.value && cfg.wQuran.value
    "news" -> cfg.moduleNews.value && cfg.wNews.value
    "sports" -> cfg.moduleSports.value && cfg.wSports.value
    "exchange" -> cfg.moduleFinance.value && cfg.wExchange.value
    "media" -> cfg.moduleMedia.value && cfg.wMedia.value
    "continue" -> cfg.moduleMedia.value && cfg.wContinue.value
    "system" -> cfg.wSystem.value
    "favorites" -> cfg.wFav.value
    "recent" -> cfg.wRecent.value
    "quick" -> cfg.wQuick.value
    "analog" -> cfg.moduleLifestyle.value && cfg.wAnalog.value
    "appcards" -> cfg.wAppCards.value
    else -> false
}

fun widgetTitle(key: String): String = when (key) {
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
    "news" -> "Haberler / RSS"
    "sports" -> "Spor sonuçları"
    "exchange" -> "Döviz kurları"
    "appcards" -> "Uygulama özellik kartları"
    "quran" -> "Kur’an-ı Kerim"
    "continue" -> "Kaldığın yerden devam et"
    else -> key
}

@Composable
fun WidgetLongPressHost(
    key: String,
    ui: UiCtx,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    if (!enabled || LocalWidgetEditorHost.current != null) { content(); return }
    val context = LocalContext.current
    val themeId = LocalTheme.current.id
    var editing by remember(key, themeId) { mutableStateOf(false) }
    val baseTheme = LocalTheme.current
    val accentIndex = WidgetLayoutState.accent(key)
    val shapeIndex = WidgetLayoutState.shapes[key] ?: 0
    val shapeCorner = when (shapeIndex) { 1 -> 16.dp; 2 -> 30.dp; 3 -> 6.dp; else -> 18.dp }
    val shape = if (shapeIndex == 1) CutCornerShape(shapeCorner) else RoundedCornerShape(shapeCorner)
    val palette = if (accentIndex >= 0) Palettes[accentIndex.coerceIn(0, Palettes.lastIndex)] else null
    val surfaceAlpha = WidgetLayoutState.alpha(key)
    val widgetTheme = if (palette != null) baseTheme.copy(
        hues = palette,
        panelFill = palette.a.copy(alpha = surfaceAlpha),
        border1 = palette.a.copy(alpha = (surfaceAlpha * 0.9f).coerceIn(0f, 1f)),
        border2 = palette.b.copy(alpha = (surfaceAlpha * 0.6f).coerceIn(0f, 1f)),
        corner = shapeCorner,
        cut = shapeIndex == 1
    ) else baseTheme.copy(
        panelFill = baseTheme.panelFill.copy(alpha = surfaceAlpha),
        border1 = baseTheme.border1.copy(alpha = surfaceAlpha),
        border2 = baseTheme.border2.copy(alpha = (surfaceAlpha * 0.65f).coerceIn(0f, 1f)),
        corner = shapeCorner,
        cut = shapeIndex == 1
    )
    val baseHeight = if (themeId == "studio") 145f else 86f
    CompositionLocalProvider(LocalWidgetEditorHost provides key, LocalTheme provides widgetTheme) {
        FocusBox(if (key == "clock") modifier.wrapContentWidth() else modifier, shape, onLongClick = { editing = true }, onClick = {}) {
            if (key == "clock") Box(Modifier.wrapContentWidth()) { content() }
            else ScaledWidgetContent(218f, baseHeight, key, content)
        }
    }
    if (editing) WidgetEditDialog(key, ui, context, themeId) { editing = false }
}

@Composable
fun StudioWidget(key: String, ui: UiCtx, modifier: Modifier, fullDetail: Boolean = false) {
    val baseTheme = LocalTheme.current
    val accentIndex = WidgetLayoutState.accent(key)
    val shapeIndex = WidgetLayoutState.shapes[key] ?: 0
    val shapeCorner = when (shapeIndex) { 1 -> 16.dp; 2 -> 30.dp; 3 -> 6.dp; else -> if(baseTheme.isParchmentTheme()) 8.dp else if(baseTheme.isArtReferenceTheme() || baseTheme.isSignatureTheme()) 9.dp else 18.dp }
    val cardShape = if (shapeIndex == 1) CutCornerShape(shapeCorner) else RoundedCornerShape(shapeCorner)
    val palette = if (accentIndex >= 0) Palettes[accentIndex.coerceIn(0, Palettes.lastIndex)] else null
    val surfaceAlpha = WidgetLayoutState.alpha(key)
    val widgetTheme = if (palette != null) baseTheme.copy(
        hues = palette,
        panelFill = palette.a.copy(alpha = surfaceAlpha),
        border1 = palette.a.copy(alpha = (surfaceAlpha * 0.9f).coerceIn(0f, 1f)),
        border2 = palette.b.copy(alpha = (surfaceAlpha * 0.6f).coerceIn(0f, 1f)),
        corner = shapeCorner,
        cut = shapeIndex == 1
    ) else baseTheme.copy(
        panelFill = baseTheme.panelFill.copy(alpha = surfaceAlpha),
        border1 = baseTheme.border1.copy(alpha = surfaceAlpha),
        border2 = baseTheme.border2.copy(alpha = (surfaceAlpha * 0.65f).coerceIn(0f, 1f)),
        corner = shapeCorner,
        cut = shapeIndex == 1
    )
    val widgetModifier = modifier.clip(cardShape)
    CompositionLocalProvider(LocalWidgetEditorHost provides key, LocalTheme provides widgetTheme) {
        val content: @Composable () -> Unit = {
            when (key) {
        "clock" -> Panel(widgetModifier, WidgetLayoutState.title(key).ifBlank { "Saat ve tarih" }) { ClockBlock(ui, 34.sp, dateSize = 10.sp, editable = false) }
        "weather" -> WeatherPanel(ui, widgetModifier, forecast = fullDetail || WidgetLayoutState.height("weather") >= 110, editable = false, title = WidgetLayoutState.title(key).ifBlank { "Hava durumu" })
        "prayer" -> Column(widgetModifier) { if(!baseTheme.isArtReferenceTheme()) Text(WidgetLayoutState.title(key).ifBlank { "Namaz vakitleri" }, color = LocalTheme.current.hues.a, fontSize = 11.sp, fontWeight = FontWeight.Bold); PrayerPanel(ui, Modifier.weight(1f).fillMaxWidth(), editable = false, fullDashboard = true, expanded = fullDetail || WidgetLayoutState.height("prayer") >= 210) }
        "media" -> MediaPanel(ui, widgetModifier, editable = false)
        "system" -> SystemPanel(ui, widgetModifier, editable = false)
        "favorites" -> AppRowPanel(ui, "Favoriler", ui.favorites, "Henüz favori yok.", widgetModifier, 36.dp)
        "recent" -> AppRowPanel(ui, "Son uygulamalar", ui.recents, "Henüz uygulama açılmadı.", widgetModifier, 36.dp)
        "quick" -> QuickPanel(ui, widgetModifier, editable = false)
        "analog" -> AnalogClockPanel(widgetModifier)
        "calendar" -> CalendarPanel(widgetModifier)
        "world" -> WorldClockPanel(widgetModifier, fullDetail = fullDetail)
        "notes" -> NotesPanel(ui, widgetModifier, fullDetail = fullDetail)
        "timer" -> TimerPanel(ui, widgetModifier, fullDetail = fullDetail)
        "news" -> FeedPanel(WidgetLayoutState.title("news").ifBlank { "Haberler • BBC Türkçe RSS" }, ui.live.newsFeed, widgetModifier, expanded = fullDetail || WidgetLayoutState.height("news") >= 110, fullDetail = fullDetail)
        "sports" -> FeedPanel(WidgetLayoutState.title("sports").ifBlank { "Futbol • ESPN" }, ui.live.sportsFeed, widgetModifier, expanded = fullDetail || WidgetLayoutState.height("sports") >= 110, fullDetail = fullDetail)
        "exchange" -> FeedPanel(WidgetLayoutState.title("exchange").ifBlank { "Döviz • EUR bazlı" }, ui.live.exchangeFeed, widgetModifier, expanded = fullDetail || WidgetLayoutState.height("exchange") >= 110, fullDetail = fullDetail)
        "appcards" -> AppWidgetsPanel(ui, widgetModifier)
        "quran" -> QuranWidgetPanel(ui, widgetModifier, expanded = fullDetail || WidgetLayoutState.height("quran") >= 210)
        "continue" -> MediaPanel(ui, widgetModifier, editable = false)
            }
        }
        if (fullDetail) content() else ScaledWidgetContent(defaultWidgetWidth(key).toFloat(), defaultWidgetHeight(LocalTheme.current.id, key).toFloat(), key, content)
    }
}

@Composable
private fun ScaledWidgetContent(baseWidth: Float, baseHeight: Float, key: String? = null, content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val scale = minOf(
            maxWidth.value / baseWidth.coerceAtLeast(1f),
            maxHeight.value / baseHeight.coerceAtLeast(1f)
        ).coerceIn(0.30f, 1.45f) * (key?.let { WidgetLayoutState.contentScale(it) } ?: 1f)
        CompositionLocalProvider(LocalDensity provides Density(density.density * scale, density.fontScale)) {
            Box(Modifier.fillMaxSize()) { content() }
        }
    }
}

/** Dokunmatik ekranda uzun basıp sürükleyerek sırala; TV kumandasında Boyut düğmesiyle kartı büyüt/küçült. */
@Composable
private fun StudioHomeContent(ui: UiCtx, onBack: () -> Unit) {
    val context = LocalContext.current
    val themeId = LocalTheme.current.id
    val screenWidthDp = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
    val columns = ((screenWidthDp - 28 + 8) / 218).coerceAtLeast(1)
    val maxWidgetWidth = (screenWidthDp - 44).coerceIn(120, 640)
    var editingWidget by remember { mutableStateOf<String?>(null) }
    var showWidgetPicker by remember { mutableStateOf(false) }
    var showResetLayout by remember { mutableStateOf(false) }
    var layoutProfile by remember(themeId) { mutableStateOf("standart") }
    var widgetCategory by remember { mutableStateOf("Tümü") }
    var selectedWidgets by remember(themeId, layoutProfile) { mutableStateOf(setOf<String>()) }
    val layoutId = "${layoutScope(themeId)}.$layoutProfile"
    LaunchedEffect(layoutId) { WidgetLayoutState.load(context, layoutId) }
    val visible = WidgetLayoutState.order.filter { WidgetLayoutState.isVisible(it) && widgetEnabled(ui.cfg, it) }
    val categorizedVisible = visible.filter { key ->
        when (widgetCategory) {
            "Bilgi" -> key in setOf("clock", "weather", "prayer", "quran", "calendar", "world", "news", "sports", "exchange")
            "Medya" -> key in setOf("media", "continue", "recent", "favorites", "appcards")
            "Araçlar" -> key in setOf("system", "quick", "analog", "notes", "timer")
            else -> true
        }
    }
    val hiddenWidgetKeys = HayalWidgetKeys.filter { key -> key !in visible }
    Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            GlassButton("Geri", Icons.Rounded.KeyboardArrowLeft, onClick = onBack)
            HLogo(34.dp)
            Text("STUDIO • Düzenle: kalem • Uzun bas: taşı / düzenle • + / −: boyut", color = LocalTheme.current.hues.a, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            StatusIcons(ui)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton("Widget ekle", Icons.Rounded.Add) { showWidgetPicker = true }
            GlassButton("Varsayılan düzen", Icons.Rounded.Tune) { showResetLayout = true }
            Text(hiddenWidgetKeys.size.toString() + " widget kullanılabilir", color = Ink.muted, fontSize = 9.sp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("YERLEŞİM", color = Ink.muted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
            GlassButton("Standart", Icons.Rounded.Apps, selected = layoutProfile == "standart") { layoutProfile = "standart" }
            GlassButton("Sinema", Icons.Rounded.AspectRatio, selected = layoutProfile == "sinema") { layoutProfile = "sinema" }
            GlassButton("Minimal", Icons.Rounded.Tune, selected = layoutProfile == "minimal") { layoutProfile = "minimal" }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf("Tümü", "Bilgi", "Medya", "Araçlar").forEach { category ->
                GlassButton(category, Icons.Rounded.Tune, selected = widgetCategory == category) { widgetCategory = category }
            }
        }
        val categorySelection = categorizedVisible.toSet()
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${(selectedWidgets intersect categorySelection).size} / ${categorizedVisible.size} seçili", color = LocalTheme.current.hues.a, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            GlassButton("Bu kategoriyi seç", Icons.Rounded.Add) {
                selectedWidgets = selectedWidgets + categorySelection
            }
            GlassButton("Seçimi temizle", Icons.Rounded.Stop) { selectedWidgets = emptySet() }
        }
        if (selectedWidgets.isNotEmpty()) {
            val groupKeys = selectedWidgets intersect categorySelection
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassButton("Sola", Icons.Rounded.KeyboardArrowLeft) { WidgetLayoutState.moveVisibleGroup(context, layoutId, groupKeys, -1, categorySelection) }
                GlassButton("Sağa", Icons.Rounded.KeyboardArrowRight) { WidgetLayoutState.moveVisibleGroup(context, layoutId, groupKeys, 1, categorySelection) }
                GlassButton("Yukarı", Icons.Rounded.KeyboardArrowUp) { WidgetLayoutState.moveVisibleGroup(context, layoutId, groupKeys, -columns, categorySelection) }
                GlassButton("Aşağı", Icons.Rounded.KeyboardArrowDown) { WidgetLayoutState.moveVisibleGroup(context, layoutId, groupKeys, columns, categorySelection) }
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(210.dp),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categorizedVisible, key = { it }, span = { key -> GridItemSpan(if (WidgetLayoutState.width(key).coerceAtMost(maxWidgetWidth) > 210) maxLineSpan else 1) }) { key ->
                val customWidth = WidgetLayoutState.width(key).coerceIn(120, maxWidgetWidth)
                val customHeight = WidgetLayoutState.height(key)
                val visibleWidgetKeys = visible.toSet()
                // Keep the grid cell capped to the saved width so the clock and other cards
                // visibly respond to the width controls instead of stretching back to the row.
                val horizontalAlignment = when (WidgetLayoutState.alignments[key] ?: 1) { 0 -> Alignment.Start; 2 -> Alignment.End; else -> Alignment.CenterHorizontally }
                Column(Modifier.fillMaxWidth().wrapContentWidth(horizontalAlignment).width(customWidth.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    FocusBox(
                        Modifier.width(customWidth.dp).height(customHeight.dp)
                            .pointerInput(key, layoutId) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val longPress = awaitLongPressOrCancellation(down.id)
                                    if (longPress != null) {
                                        var dragX = 0f
                                        var dragY = 0f
                                        var moved = false
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                            if (!change.pressed) break
                                            dragX += change.position.x - change.previousPosition.x
                                            dragY += change.position.y - change.previousPosition.y
                                            if (maxOf(abs(dragX), abs(dragY)) > 48.dp.toPx()) {
                                                val horizontal = abs(dragX) >= abs(dragY)
                                                WidgetLayoutState.moveVisibleDirectional(
                                                    context, layoutId, key,
                                                    dx = if (horizontal) if (dragX > 0f) 1 else -1 else 0,
                                                    dy = if (!horizontal) if (dragY > 0f) 1 else -1 else 0,
                                                    columns = columns,
                                                    visibleKeys = visibleWidgetKeys
                                                )
                                                dragX = 0f
                                                dragY = 0f
                                                moved = true
                                            }
                                            change.consume()
                                        }
                                        if (!moved) editingWidget = key
                                    }
                                }
                            },
                        onLongClick = { editingWidget = key },
                        onClick = {}
                    ) { _ ->
                        StudioWidget(key, ui, Modifier.fillMaxSize())
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text(widgetTitle(key), color = Ink.muted, fontSize = 8.sp, modifier = Modifier.weight(1f), maxLines = 1)
                        GlassButton("Hizala", Icons.Rounded.Tune) { WidgetLayoutState.alignments[key] = ((WidgetLayoutState.alignments[key] ?: 1) + 1) % 3; WidgetLayoutState.saveForAlignment(context, layoutId) }
                        // Widget'lar seçilerek grup hâlinde taşınabilir.
                        StudioAction(if (key in selectedWidgets) Icons.Rounded.Stop else Icons.Rounded.Add) {
                            selectedWidgets = if (key in selectedWidgets) selectedWidgets - key else selectedWidgets + key
                        }
                        // Düzenleme yalnızca uzun basışa bağlı kalmasın: TV kumandasında
                        // odaklanıp OK ile açılabilen görünür bir işlem de sun.
                        StudioAction(Icons.Rounded.Edit) { editingWidget = key }
                        StudioAction(Icons.Rounded.KeyboardArrowLeft) { WidgetLayoutState.moveVisibleDirectional(context, layoutId, key, -1, 0, columns, visibleWidgetKeys) }
                        StudioAction(Icons.Rounded.KeyboardArrowUp) { WidgetLayoutState.moveVisibleDirectional(context, layoutId, key, 0, -1, columns, visibleWidgetKeys) }
                        StudioAction(Icons.Rounded.KeyboardArrowDown) { WidgetLayoutState.moveVisibleDirectional(context, layoutId, key, 0, 1, columns, visibleWidgetKeys) }
                        StudioAction(Icons.Rounded.KeyboardArrowRight) { WidgetLayoutState.moveVisibleDirectional(context, layoutId, key, 1, 0, columns, visibleWidgetKeys) }
                        StudioAction(Icons.Rounded.Remove) { WidgetLayoutState.resize(context, layoutId, key, width = WidgetLayoutState.width(key) - 16, height = WidgetLayoutState.height(key) - 8) }
                        StudioAction(Icons.Rounded.Add) { WidgetLayoutState.resize(context, layoutId, key, width = WidgetLayoutState.width(key) + 16, height = WidgetLayoutState.height(key) + 8) }
                    }
                }
            }
        }
        if (visible.isEmpty()) {
            Box(Modifier.fillMaxWidth().height(64.dp), contentAlignment = Alignment.Center) {
                Text("Widget'ları Ayarlar bölümündeki ilgili özellikleri etkinleştirerek ana ekrana ekleyebilirsin.", color = Ink.muted, fontSize = 11.sp)
            }
        } else if (categorizedVisible.isEmpty()) {
            Box(Modifier.fillMaxWidth().height(64.dp), contentAlignment = Alignment.Center) {
                Text("Bu kategoride gösterilecek etkin widget yok.", color = Ink.muted, fontSize = 11.sp)
            }
        }
        if (ui.cfg.wDock.value) DockBar(ui, Modifier.fillMaxWidth().height(60.dp), 38.dp)
    }
    if (showWidgetPicker) {
        WidgetAddDialog(ui, context, layoutId, hiddenWidgetKeys) { showWidgetPicker = false }
    }
    if (showResetLayout) {
        val resetDialogFocus = remember { FocusRequester() }
        LaunchedEffect(Unit) {
            delay(120)
            runCatching { resetDialogFocus.requestFocus() }
        }
        Dialog(onDismissRequest = { showResetLayout = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Column(
                Modifier.fillMaxWidth(0.82f).widthIn(max = 340.dp).clip(RoundedCornerShape(18.dp))
                    .background(themeColor(Color(0xF2101828), LocalTheme.current)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Widget düzenini sıfırla?", color = Ink.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("Widget sırası, boyutları, renkleri ve görünürlükleri bu tema için varsayılan hâline döner. Uygulama özelliklerinin açık/kapalı durumu değişmez.", color = Ink.muted, fontSize = 10.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassButton("Vazgeç", Icons.Rounded.Stop, Modifier.weight(1f).focusRequester(resetDialogFocus)) { showResetLayout = false }
                    GlassButton("Sıfırla", Icons.Rounded.Tune, Modifier.weight(1f)) {
                        WidgetLayoutState.reset(context, layoutId)
                        showResetLayout = false
                    }
                }
            }
        }
    }
    editingWidget?.let { key ->
        WidgetEditDialog(key, ui, context, layoutId) { editingWidget = null }
    }
}

@Composable
fun StudioHome(ui: UiCtx, onBack: () -> Unit) {
    if (ui.live.dockOrientation == DockOrientation.VERTICAL && ui.cfg.wDock.value) {
        Row(Modifier.fillMaxSize().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DockRail(ui, Modifier.width(66.dp).fillMaxHeight(), 38.dp)
            CompositionLocalProvider(LocalHideDock provides true) {
                Box(Modifier.weight(1f).fillMaxSize()) { StudioHomeContent(ui, onBack) }
            }
        }
    } else StudioHomeContent(ui, onBack)
}
