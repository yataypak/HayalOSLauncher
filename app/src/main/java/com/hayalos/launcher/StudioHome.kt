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
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

object ClockAppearancePrefs {
    val style = mutableIntStateOf(0) // 0 klasik, 1 aralıklı, 2 minimal
    val color = mutableIntStateOf(-1) // -1 tema rengi
    val size = mutableIntStateOf(1) // 0 küçük, 1 normal, 2 büyük, 3 çok büyük
    val position = mutableIntStateOf(1) // 0 sola, 1 orta, 2 sağa
    private var loaded = false

    fun load(context: Context) {
        if (loaded) return
        val p = context.getSharedPreferences("hayalos_clock_appearance", Context.MODE_PRIVATE)
        style.intValue = p.getInt("style", 0).coerceIn(0, 19)
        color.intValue = p.getInt("color", -1).coerceIn(-1, 5)
        size.intValue = p.getInt("size", 1).coerceIn(0, 3)
        position.intValue = p.getInt("position", 1).coerceIn(0, 2)
        loaded = true
    }
    fun sizeScale(): Float = when (size.intValue) { 0 -> 0.78f; 2 -> 1.18f; 3 -> 1.38f; else -> 1f }
    fun set(context: Context, key: String, value: Int) {
        val v = when (key) {
            "style" -> value.coerceIn(0, 19)
            "color" -> value.coerceIn(-1, 5)
            "size" -> value.coerceIn(0, 3)
            else -> value.coerceIn(0, 2)
        }
        when (key) {
            "style" -> style.intValue = v
            "color" -> color.intValue = v
            "size" -> size.intValue = v
            "position" -> position.intValue = v
        }
        context.getSharedPreferences("hayalos_clock_appearance", Context.MODE_PRIVATE).edit().putInt(key, v).apply()
    }
}

fun defaultWidgetsForTheme(themeId: String): Set<String> = when (themeId) {
    "cosmic" -> setOf("analog", "calendar", "world", "notes", "timer", "news", "sports", "exchange", "appcards", "quran", "continue")
    "obsidian" -> setOf("media", "quick", "analog", "calendar", "world", "notes", "timer", "system", "news", "sports", "exchange", "appcards", "quran", "continue")
    "cyber" -> setOf("media", "analog", "calendar", "world", "notes", "timer", "news", "sports", "exchange", "appcards", "quran")
    "quantum" -> setOf("quick", "analog", "world", "notes", "timer", "news", "sports", "exchange", "appcards", "quran")
    "nebula" -> setOf("calendar", "world", "notes", "timer", "analog", "news", "sports", "exchange", "appcards", "quran")
    "aurora" -> setOf("quick", "analog", "news", "sports", "exchange", "appcards", "quran")
    "sunset" -> setOf("system", "recent", "favorites", "quick", "world", "timer", "news", "sports", "exchange", "appcards", "quran")
    "ocean" -> setOf("calendar", "notes", "quick", "news", "sports", "exchange", "appcards", "quran")
    "crimson" -> setOf("prayer", "favorites", "calendar", "world", "analog", "news", "sports", "exchange", "appcards", "quran")
    "sakura" -> setOf("media", "recent", "favorites", "system", "quick", "world", "notes", "timer", "news", "sports", "exchange", "appcards", "quran")
    "studio" -> setOf("clock", "weather", "prayer", "quran", "media", "continue", "system", "favorites", "recent", "quick", "analog", "calendar", "world", "notes", "timer", "news", "sports", "exchange", "appcards")
    "horizon" -> setOf("news", "sports", "exchange", "appcards")
    "atlas" -> setOf("media", "continue", "favorites", "recent", "calendar", "news", "sports", "exchange", "appcards")
    "zen" -> setOf("continue", "calendar", "notes", "news", "sports", "exchange")
    "cinema" -> setOf("prayer", "quran", "appcards", "news", "sports", "exchange")
    "vatan" -> setOf("media", "continue", "news", "sports", "exchange")
    "appletv" -> setOf("quran", "news", "sports", "exchange", "appcards")
    "webos" -> setOf("quran", "calendar", "news", "sports", "exchange", "appcards")
    "googletv" -> setOf("quran", "system", "news", "sports", "exchange", "appcards")
    "firetv" -> setOf("media", "quran", "news", "sports", "exchange", "appcards")
    "tizen" -> setOf("quran", "system", "news", "sports", "exchange", "appcards")
    "prime" -> setOf("continue", "quran", "news", "sports", "exchange", "appcards")
    "aether" -> setOf("continue", "quran", "news", "sports", "exchange", "appcards")
    "noirluxe" -> setOf("continue", "quran", "news", "sports", "exchange", "appcards")
    else -> setOf("clock", "weather", "prayer", "quran", "media", "continue", "system", "favorites", "recent", "quick", "analog", "calendar", "world", "notes", "timer", "news", "sports", "exchange", "appcards")
}

private fun defaultWidgetWidth(key: String): Int = when (key) { "news", "sports", "exchange" -> 520; "prayer", "quran" -> 360; "continue" -> 340; "appcards" -> 280; else -> 218 }

private fun defaultWidgetHeight(themeId: String, key: String): Int = when (key) {
    "news", "sports", "exchange" -> 54
    "prayer", "quran" -> 160
    "continue" -> 116
    "appcards" -> 132
    else -> if (themeId == "studio") 145 else 86
}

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
    private var loadedTheme: String? = null
    private val io = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val defaults = listOf("clock", "weather", "prayer", "quran", "media", "continue", "system", "favorites", "recent", "quick", "analog", "calendar", "world", "notes", "timer", "news", "sports", "exchange", "appcards")

    fun load(context: Context, themeId: String, defaultVisible: Set<String> = defaultWidgetsForTheme(themeId)) {
        if (loadedTheme == themeId) return
        val prefs = context.getSharedPreferences("hayalos_widget_layout", Context.MODE_PRIVATE)
        val saved = prefs.getString("order.$themeId", null)?.split(",")?.filter { it in defaults }.orEmpty()
        order.clear()
        order.addAll((saved + defaults).distinct())
        defaults.forEach { sizes[it] = prefs.getInt("size.$themeId.$it", 1).coerceIn(1, 2); customWidths[it] = prefs.contains("width.$themeId.$it"); customHeights[it] = prefs.contains("height.$themeId.$it"); widths[it] = prefs.getInt("width.$themeId.$it", defaultWidgetWidth(it)).let { saved -> if (it in setOf("news", "sports", "exchange") && saved == 218) 520 else if (it in setOf("prayer", "quran") && saved == 218) 360 else if (it == "continue" && saved == 218) 340 else saved }.coerceIn(80, 640); heights[it] = prefs.getInt("height.$themeId.$it", defaultWidgetHeight(themeId, it)).let { saved -> if (it in setOf("news", "sports", "exchange") && saved == 86) 54 else if (it in setOf("prayer", "quran") && saved == 86) 160 else if (it == "continue" && saved == 86) 116 else if (it == "appcards" && saved == 86) 132 else saved }.coerceIn(50, 360) }
        val savedVisible = prefs.getString("visible.$themeId", null)?.split(",")?.toSet()
        visibility.clear()
        defaults.forEach { visibility[it] = if (savedVisible == null) it in defaultVisible else it in savedVisible }
        defaults.forEach { accents[it] = prefs.getInt("accent.$themeId.$it", -1); shapes[it] = prefs.getInt("shape.$themeId.$it", 0).coerceIn(0, 3); surfaceAlpha[it] = prefs.getFloat("surfaceAlpha.$themeId.$it", 0.16f).coerceIn(0f, 1f); surfaceEnabled[it] = prefs.getBoolean("surfaceEnabled.$themeId.$it", true); customTitles[it] = prefs.getString("title.$themeId.$it", "") ?: ""; contentScales[it] = prefs.getFloat("contentScale.$themeId.$it", 1f).coerceIn(0.7f, 1.5f) }
        loadedTheme = themeId
        io.launch {
            val values = HayalSettingsRepository(context).configValues().first()
            if (loadedTheme != themeId) return@launch
            val storedOrder = if (prefs.contains("order.$themeId")) null else
                (values["order.$themeId"] as? String ?: values["widget_order_$themeId"] as? String)
            if (!storedOrder.isNullOrBlank()) {
                order.clear()
                order.addAll((storedOrder.split(",").filter { it in defaults } + defaults).distinct())
            }
            val visibleKey = "visible.$themeId"
            if (!prefs.contains(visibleKey)) {
                val storedVisible = values[visibleKey] as? String
                if (storedVisible != null) defaults.forEach { visibility[it] = it in storedVisible.split(",").toSet() }
            }
            defaults.forEach { key ->
                val sizeKey = "size.$themeId.$key"
                val storedSize = if (prefs.contains(sizeKey)) null else
                    (values[sizeKey] as? Int ?: values["widget_size_${themeId}_$key"] as? Int)
                if (storedSize != null) sizes[key] = storedSize.coerceIn(1, 2)

                val widthKey = "width.$themeId.$key"
                if (!prefs.contains(widthKey)) (values[widthKey] as? Int)?.let {
                    customWidths[key] = true
                    widths[key] = (if (key in setOf("news", "sports", "exchange") && it == 218) 520 else if (key in setOf("prayer", "quran") && it == 218) 360 else if (key == "continue" && it == 218) 340 else it).coerceIn(80, 640)
                }
                val heightKey = "height.$themeId.$key"
                if (!prefs.contains(heightKey)) (values[heightKey] as? Int)?.let {
                    customHeights[key] = true
                    heights[key] = (if (key in setOf("news", "sports", "exchange") && it == 86) 54 else if (key in setOf("prayer", "quran") && it == 86) 160 else if (key == "continue" && it == 86) 116 else if (key == "appcards" && it == 86) 132 else it).coerceIn(50, 360)
                }
                val accentKey = "accent.$themeId.$key"
                if (!prefs.contains(accentKey)) (values[accentKey] as? Int)?.let { accents[key] = it }
                val shapeKey = "shape.$themeId.$key"
                if (!prefs.contains(shapeKey)) (values[shapeKey] as? Int)?.let { shapes[key] = it.coerceIn(0, 3) }
                val alphaKey = "surfaceAlpha.$themeId.$key"
                if (!prefs.contains(alphaKey)) (values[alphaKey] as? Float)?.let { surfaceAlpha[key] = it.coerceIn(0f, 1f) }
                val enabledKey = "surfaceEnabled.$themeId.$key"
                if (!prefs.contains(enabledKey)) (values[enabledKey] as? Boolean)?.let { surfaceEnabled[key] = it }
            }
        }
    }

    private fun save(context: Context, themeId: String) {
        context.getSharedPreferences("hayalos_widget_layout", Context.MODE_PRIVATE).edit()
            .putString("order.$themeId", order.joinToString(","))
            .putString("visible.$themeId", visibility.filterValues { it }.keys.joinToString(","))
            .apply()
        val snapshot = defaults.associateWith { sizes[it] ?: 1 }
        io.launch { HayalSettingsRepository(context).setWidgetLayout(themeId, order.joinToString(","), snapshot) }
    }

    fun move(context: Context, themeId: String, key: String, delta: Int) {
        moveTo(context, themeId, key, order.indexOf(key) + delta)
    }

    /** Sürükleme sırasında yalnızca ekranda görünen widget'lar arasında yer değiştirir. */
    fun moveVisible(context: Context, themeId: String, key: String, delta: Int, visibleKeys: Set<String>) {
        val visibleOrder = order.filter { it in visibleKeys }
        val fromVisible = visibleOrder.indexOf(key)
        val toVisible = (fromVisible + delta).coerceIn(0, visibleOrder.lastIndex)
        if (fromVisible < 0 || fromVisible == toVisible) return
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
        visibility[key] = !(visibility[key] ?: false)
        save(context, themeId)
    }

    fun isVisible(key: String): Boolean = visibility[key] == true

    fun width(key: String): Int = widths[key] ?: 218
    fun height(key: String): Int = heights[key] ?: 145
    fun title(key: String): String = customTitles[key].orEmpty()
    fun setTitle(context: Context, themeId: String, key: String, value: String) {
        val clean = value.take(32)
        customTitles[key] = clean
        context.getSharedPreferences("hayalos_widget_layout", Context.MODE_PRIVATE).edit().putString("title.$themeId.$key", clean).apply()
    }
    fun contentScale(key: String): Float = contentScales[key] ?: 1f
    fun setContentScale(context: Context, themeId: String, key: String, value: Float) {
        val scale = value.coerceIn(0.7f, 1.5f)
        contentScales[key] = scale
        context.getSharedPreferences("hayalos_widget_layout", Context.MODE_PRIVATE).edit().putFloat("contentScale.$themeId.$key", scale).apply()
    }

    fun resize(context: Context, themeId: String, key: String, width: Int? = null, height: Int? = null) {
        if (width != null) { widths[key] = width.coerceIn(80, 640); customWidths[key] = true }
        if (height != null) { heights[key] = height.coerceIn(50, 360); customHeights[key] = true }
        context.getSharedPreferences("hayalos_widget_layout", Context.MODE_PRIVATE).edit()
            .putInt("width.$themeId.$key", widths[key] ?: 218)
            .putInt("height.$themeId.$key", heights[key] ?: 145).apply()
    }

    fun accent(key: String): Int = accents[key] ?: -1
    fun alpha(key: String): Float = if (surfaceEnabled[key] == false) 0f else rawAlpha(key)
    fun rawAlpha(key: String): Float = surfaceAlpha[key] ?: 0.16f
    fun setSurface(context: Context, themeId: String, key: String, enabled: Boolean, alpha: Float) {
        surfaceEnabled[key] = enabled
        surfaceAlpha[key] = alpha.coerceIn(0f, 1f)
        context.getSharedPreferences("hayalos_widget_layout", Context.MODE_PRIVATE).edit()
            .putBoolean("surfaceEnabled.$themeId.$key", enabled)
            .putFloat("surfaceAlpha.$themeId.$key", alpha.coerceIn(0f, 1f)).apply()
    }

    fun cycleAccent(context: Context, themeId: String, key: String) {
        val current = accents[key] ?: -1
        val next = if (current >= Palettes.lastIndex) -1 else current + 1
        accents[key] = next
        context.getSharedPreferences("hayalos_widget_layout", Context.MODE_PRIVATE).edit().putInt("accent.$themeId.$key", next).apply()
    }

    fun cycleShape(context: Context, themeId: String, key: String) {
        val next = ((shapes[key] ?: 0) + 1) % 4
        shapes[key] = next
        context.getSharedPreferences("hayalos_widget_layout", Context.MODE_PRIVATE).edit().putInt("shape.$themeId.$key", next).apply()
    }

    fun cycleSize(context: Context, themeId: String, key: String) {
        val next = if ((sizes[key] ?: 1) == 1) 2 else 1
        sizes[key] = next
        context.getSharedPreferences("hayalos_widget_layout", Context.MODE_PRIVATE).edit().putInt("size.$themeId.$key", next).apply()
        save(context, themeId)
    }

    fun reset(context: Context, themeId: String, defaultVisible: Set<String> = defaultWidgetsForTheme(themeId)) {
        order.clear()
        order.addAll(defaults)
        defaults.forEach { sizes[it] = 1; widths[it] = defaultWidgetWidth(it); heights[it] = defaultWidgetHeight(themeId, it); visibility[it] = it in defaultVisible; accents[it] = -1; shapes[it] = 0; surfaceAlpha[it] = 0.16f; surfaceEnabled[it] = true }
        val prefs = context.getSharedPreferences("hayalos_widget_layout", Context.MODE_PRIVATE)
        prefs.edit().putString("order.$themeId", order.joinToString(",")).putString("visible.$themeId", visibility.filterValues { it }.keys.joinToString(",")).apply()
        prefs.edit().also { e -> defaults.forEach { e.putInt("size.$themeId.$it", 1); e.remove("width.$themeId.$it"); e.remove("height.$themeId.$it"); e.putInt("accent.$themeId.$it", -1); e.putInt("shape.$themeId.$it", 0); e.putBoolean("surfaceEnabled.$themeId.$it", true); e.putFloat("surfaceAlpha.$themeId.$it", 0.16f); customWidths[it] = false; customHeights[it] = false }; e.apply() }
        val migratedKeys = buildSet {
            add("order.$themeId"); add("visible.$themeId")
            defaults.forEach { key ->
                add("size.$themeId.$key"); add("width.$themeId.$key"); add("height.$themeId.$key")
                add("accent.$themeId.$key"); add("shape.$themeId.$key")
                add("surfaceAlpha.$themeId.$key"); add("surfaceEnabled.$themeId.$key")
            }
        }
        io.launch { HayalSettingsRepository(context).removeConfigValues(migratedKeys) }
        save(context, themeId)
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
    val compactMobile = LocalConfiguration.current.screenWidthDp < 600
    val menuDensity = if (compactMobile) Density(baseDensity.density * 0.62f, baseDensity.fontScale / 0.62f) else baseDensity
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        CompositionLocalProvider(LocalDensity provides menuDensity) {
        Column(
            Modifier.fillMaxWidth(0.88f).widthIn(max = 300.dp).heightIn(max = 560.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xF2101828)).verticalScroll(rememberScrollState()).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(customTitle.ifBlank { defaultTitle }, color = Ink.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(value = customTitle, onValueChange = { customTitle = it.take(32); WidgetLayoutState.setTitle(context, themeId, key, customTitle) }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Widget başlığı") }, placeholder = { Text(defaultTitle) })
            Text("Basılı tutup sürükle: taşı • Kumandada OK uzun bas: düzenle", color = Ink.muted, fontSize = 9.sp)
            Text("Genişlik: ${WidgetLayoutState.width(key)} dp", color = Ink.muted, fontSize = 10.sp)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                GlassButton("−", Icons.Rounded.Remove) { WidgetLayoutState.resize(context, themeId, key, width = WidgetLayoutState.width(key) - 16) }
                Slider(value = WidgetLayoutState.width(key).toFloat(), onValueChange = { WidgetLayoutState.resize(context, themeId, key, width = it.toInt()) }, valueRange = 80f..640f, modifier = Modifier.weight(1f))
                GlassButton("+", Icons.Rounded.Add) { WidgetLayoutState.resize(context, themeId, key, width = WidgetLayoutState.width(key) + 16) }
            }
            Text("İçerik ölçeği: %${(WidgetLayoutState.contentScale(key) * 100).toInt()}", color = Ink.muted, fontSize = 10.sp)
            Slider(value = WidgetLayoutState.contentScale(key), onValueChange = { WidgetLayoutState.setContentScale(context, themeId, key, it) }, valueRange = 0.7f..1.5f)
            Text("Yükseklik: ${WidgetLayoutState.height(key)} dp", color = Ink.muted, fontSize = 10.sp)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                GlassButton("−", Icons.Rounded.Remove) { WidgetLayoutState.resize(context, themeId, key, height = WidgetLayoutState.height(key) - 12) }
                Slider(value = WidgetLayoutState.height(key).toFloat(), onValueChange = { WidgetLayoutState.resize(context, themeId, key, height = it.toInt()) }, valueRange = 50f..360f, modifier = Modifier.weight(1f))
                GlassButton("+", Icons.Rounded.Add) { WidgetLayoutState.resize(context, themeId, key, height = WidgetLayoutState.height(key) + 12) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GlassButton("Renk", Icons.Rounded.Tune, Modifier.weight(1f)) { WidgetLayoutState.cycleAccent(context, themeId, key) }
                GlassButton("Şekil", Icons.Rounded.AspectRatio, Modifier.weight(1f)) { WidgetLayoutState.cycleShape(context, themeId, key) }
            }
            GlassButton(if (WidgetLayoutState.alpha(key) > 0f) "Kart arka planını kapat" else "Kart arka planını aç", Icons.Rounded.Tune, Modifier.fillMaxWidth()) {
                WidgetLayoutState.setSurface(context, themeId, key, WidgetLayoutState.alpha(key) <= 0f, WidgetLayoutState.rawAlpha(key).takeIf { it > 0f } ?: 0.16f)
            }
            Text("Arka plan saydamlığı: %${(WidgetLayoutState.rawAlpha(key) * 100).toInt()}", color = Ink.muted, fontSize = 10.sp)
            Slider(value = WidgetLayoutState.rawAlpha(key), onValueChange = { WidgetLayoutState.setSurface(context, themeId, key, true, it) }, valueRange = 0f..1f)
            val moveColumns = (LocalConfiguration.current.screenWidthDp / 218).coerceAtLeast(1)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                GlassButton("←", Icons.Rounded.KeyboardArrowLeft, Modifier.weight(1f)) { WidgetLayoutState.moveDirectional(context, themeId, key, -1, 0, moveColumns) }
                GlassButton("↑", Icons.Rounded.KeyboardArrowUp, Modifier.weight(1f)) { WidgetLayoutState.moveDirectional(context, themeId, key, 0, -1, moveColumns) }
                GlassButton("↓", Icons.Rounded.KeyboardArrowDown, Modifier.weight(1f)) { WidgetLayoutState.moveDirectional(context, themeId, key, 0, 1, moveColumns) }
                GlassButton("→", Icons.Rounded.KeyboardArrowRight, Modifier.weight(1f)) { WidgetLayoutState.moveDirectional(context, themeId, key, 1, 0, moveColumns) }
            }
            if (key == "clock") {
                ClockAppearancePrefs.load(context)
                val styles = listOf("Dijital • Klasik", "Dijital • Aralıklı", "Dijital • Minimal", "Dijital • Neon", "Dijital • Çerçeveli", "Dijital • Bölmeli", "Dijital • Noktalı", "Dijital • Kompakt", "Dijital • Retro", "Dijital • İnce", "Analog • Klasik", "Analog • Roma", "Analog • Minimal", "Analog • Neon", "Analog • Modern", "Analog • Altın", "Analog • Teknik", "Analog • Çift halka", "Analog • Beyaz", "Analog • Renkli")
                val colors = listOf("Tema rengi", "Beyaz", "Altın", "Buz mavisi", "Zümrüt", "Mor", "Mercan")
                val sizes = listOf("Küçük", "Normal", "Büyük", "Çok büyük")
                val positions = listOf("Sola yakın", "Orta", "Sağa yakın")
                GlassButton("Saat görünümü: ${styles[ClockAppearancePrefs.style.intValue]}", Icons.Rounded.Tune, Modifier.fillMaxWidth()) {
                    ClockAppearancePrefs.set(context, "style", (ClockAppearancePrefs.style.intValue + 1) % styles.size)
                }
                GlassButton("Saat rengi: ${colors[ClockAppearancePrefs.color.intValue + 1]}", Icons.Rounded.Tune, Modifier.fillMaxWidth()) {
                    ClockAppearancePrefs.set(context, "color", if (ClockAppearancePrefs.color.intValue >= 5) -1 else ClockAppearancePrefs.color.intValue + 1)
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
                "prayer" -> PrayerSettingsContent()
                "quran" -> GlassButton("Kur’an okuyucuyu aç", Icons.Rounded.MenuBook, Modifier.fillMaxWidth()) { onDismiss(); ui.go("quran") }
                "quick" -> GlassButton("Hızlı ayarları aç", Icons.Rounded.Tune, Modifier.fillMaxWidth()) { onDismiss(); ui.quick() }
                "weather" -> GlassButton("Hava durumu şehri: ${ui.city.name}", Icons.Rounded.Public, Modifier.fillMaxWidth()) {
                    ui.cfg.cycle("city", ui.cfg.city, Cities.size)
                }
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
                    WidgetLayoutState.toggleVisibility(context, themeId, key)
                    onDismiss()
                }
                GlassButton("Tamam", Icons.Rounded.Stop, Modifier.weight(1f), onClick = onDismiss)
            }
        }
        }
    }
}

@Composable
fun WidgetAppearanceDialog(key: String, context: Context, themeId: String, onDismiss: () -> Unit) {
    val baseDensity = LocalDensity.current
    val compactMobile = LocalConfiguration.current.screenWidthDp < 600
    val menuDensity = if (compactMobile) Density(baseDensity.density * 0.62f, baseDensity.fontScale / 0.62f) else baseDensity
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        CompositionLocalProvider(LocalDensity provides menuDensity) {
        Column(Modifier.fillMaxWidth(0.92f).widthIn(max = 330.dp).background(Color(0xF2101828), RoundedCornerShape(18.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(widgetTitle(key), color = Ink.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text("Kartı uzun basarak açtığın bu menüden görünümü ve ölçüyü değiştirebilirsin.", color = Ink.muted, fontSize = 10.sp)
            Text("Genişlik: ${WidgetLayoutState.width(key)} dp", color = Ink.muted, fontSize = 10.sp)
            Slider(value = WidgetLayoutState.width(key).toFloat(), onValueChange = { WidgetLayoutState.resize(context, themeId, key, width = it.toInt()) }, valueRange = 80f..640f)
            Text("Yükseklik: ${WidgetLayoutState.height(key)} dp", color = Ink.muted, fontSize = 10.sp)
            Slider(value = WidgetLayoutState.height(key).toFloat(), onValueChange = { WidgetLayoutState.resize(context, themeId, key, height = it.toInt()) }, valueRange = 50f..360f)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton("Renk", Icons.Rounded.Tune, Modifier.weight(1f)) { WidgetLayoutState.cycleAccent(context, themeId, key) }
                GlassButton("Şekil", Icons.Rounded.AspectRatio, Modifier.weight(1f)) { WidgetLayoutState.cycleShape(context, themeId, key) }
            }
            GlassButton(if (WidgetLayoutState.alpha(key) > 0f) "Arka planı kapat" else "Arka planı aç", Icons.Rounded.Tune, Modifier.fillMaxWidth()) {
                WidgetLayoutState.setSurface(context, themeId, key, WidgetLayoutState.alpha(key) <= 0f, WidgetLayoutState.rawAlpha(key).takeIf { it > 0f } ?: 0.16f)
            }
            Text("Arka plan saydamlığı: %${(WidgetLayoutState.rawAlpha(key) * 100).toInt()}", color = Ink.muted, fontSize = 10.sp)
            Slider(value = WidgetLayoutState.rawAlpha(key), onValueChange = { WidgetLayoutState.setSurface(context, themeId, key, true, it) }, valueRange = 0f..1f)
            GlassButton("Kapat", Icons.Rounded.Stop, Modifier.fillMaxWidth(), onClick = onDismiss)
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
    "appcards" -> true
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
    if (!enabled) { content(); return }
    val context = LocalContext.current
    val themeId = LocalTheme.current.id
    var editing by remember(key, themeId) { mutableStateOf(false) }
    val baseTheme = LocalTheme.current
    val accentIndex = WidgetLayoutState.accent(key)
    val shapeIndex = WidgetLayoutState.shapes[key] ?: 0
    val shapeCorner = when (shapeIndex) { 1 -> 16.dp; 2 -> 30.dp; 3 -> 6.dp; else -> 18.dp }
    val shape = if (shapeIndex == 1) CutCornerShape(shapeCorner) else RoundedCornerShape(shapeCorner)
    val palette = if (accentIndex >= 0) Palettes[accentIndex.coerceIn(0, Palettes.lastIndex)] else null
    val widgetTheme = if (palette != null) baseTheme.copy(
        hues = palette,
        panelFill = palette.a.copy(alpha = 0.18f),
        border1 = palette.a.copy(alpha = 0.72f),
        border2 = palette.b.copy(alpha = 0.48f),
        corner = shapeCorner,
        cut = shapeIndex == 1
    ) else baseTheme.copy(corner = shapeCorner, cut = shapeIndex == 1)
    val baseHeight = if (themeId == "studio") 145f else 86f
    CompositionLocalProvider(LocalTheme provides widgetTheme) {
        FocusBox(if (key == "clock") modifier.wrapContentWidth() else modifier, shape, onLongClick = { editing = true }, onClick = { /* Tek OK seçimi düzenleme menüsünü açmaz; widget içi kontroller kullanılabilir. */ }) {
            if (key == "clock") Box(Modifier.wrapContentWidth()) { content() }
            else ScaledWidgetContent(218f, baseHeight, key, content)
        }
    }
    if (editing) WidgetEditDialog(key, ui, context, themeId) { editing = false }
}

@Composable
fun StudioWidget(key: String, ui: UiCtx, modifier: Modifier) {
    val baseTheme = LocalTheme.current
    val accentIndex = WidgetLayoutState.accent(key)
    val shapeIndex = WidgetLayoutState.shapes[key] ?: 0
    val shapeCorner = when (shapeIndex) { 1 -> 16.dp; 2 -> 30.dp; 3 -> 6.dp; else -> 18.dp }
    val cardShape = if (shapeIndex == 1) CutCornerShape(shapeCorner) else RoundedCornerShape(shapeCorner)
    val palette = if (accentIndex >= 0) Palettes[accentIndex.coerceIn(0, Palettes.lastIndex)] else null
    val widgetTheme = if (palette != null) baseTheme.copy(
        hues = palette,
        panelFill = palette.a.copy(alpha = 0.18f),
        border1 = palette.a.copy(alpha = 0.72f),
        border2 = palette.b.copy(alpha = 0.48f),
        corner = shapeCorner,
        cut = shapeIndex == 1
    ) else baseTheme.copy(corner = shapeCorner, cut = shapeIndex == 1)
    val widgetModifier = modifier.clip(cardShape)
    CompositionLocalProvider(LocalTheme provides widgetTheme) {
        ScaledWidgetContent(defaultWidgetWidth(key).toFloat(), defaultWidgetHeight(LocalTheme.current.id, key).toFloat(), key) {
            when (key) {
        "clock" -> Panel(widgetModifier, WidgetLayoutState.title(key).ifBlank { "Saat ve tarih" }) { ClockBlock(ui, 34.sp, dateSize = 10.sp, editable = false) }
        "weather" -> WeatherPanel(ui, widgetModifier, forecast = WidgetLayoutState.height("weather") >= 110, editable = false, title = WidgetLayoutState.title(key).ifBlank { "Hava durumu" })
        "prayer" -> Column(widgetModifier) { Text(WidgetLayoutState.title(key).ifBlank { "Namaz vakitleri" }, color = LocalTheme.current.hues.a, fontSize = 11.sp, fontWeight = FontWeight.Bold); PrayerPanel(ui, Modifier.weight(1f).fillMaxWidth(), editable = false, fullDashboard = true, expanded = WidgetLayoutState.height("prayer") >= 210) }
        "media" -> MediaPanel(ui, widgetModifier, editable = false)
        "system" -> SystemPanel(ui, widgetModifier, editable = false)
        "favorites" -> AppRowPanel(ui, "Favoriler", ui.favorites, "Henüz favori yok.", widgetModifier, 36.dp)
        "recent" -> AppRowPanel(ui, "Son uygulamalar", ui.recents, "Henüz uygulama açılmadı.", widgetModifier, 36.dp)
        "quick" -> QuickPanel(ui, widgetModifier, editable = false)
        "analog" -> AnalogClockPanel(widgetModifier)
        "calendar" -> CalendarPanel(widgetModifier)
        "world" -> WorldClockPanel(widgetModifier)
        "notes" -> NotesPanel(ui, widgetModifier)
        "timer" -> TimerPanel(ui, widgetModifier)
        "news" -> FeedPanel(WidgetLayoutState.title("news").ifBlank { "Haberler • BBC Türkçe RSS" }, ui.live.newsFeed, widgetModifier, expanded = WidgetLayoutState.height("news") >= 110)
        "sports" -> FeedPanel(WidgetLayoutState.title("sports").ifBlank { "Futbol • ESPN" }, ui.live.sportsFeed, widgetModifier, expanded = WidgetLayoutState.height("sports") >= 110)
        "exchange" -> FeedPanel(WidgetLayoutState.title("exchange").ifBlank { "Döviz • EUR bazlı" }, ui.live.exchangeFeed, widgetModifier, expanded = WidgetLayoutState.height("exchange") >= 110)
        "appcards" -> AppWidgetsPanel(ui, widgetModifier)
        "quran" -> QuranWidgetPanel(ui, widgetModifier, expanded = WidgetLayoutState.height("quran") >= 210)
        "continue" -> ContinueWatchingPanel(ui, widgetModifier)
            }
        }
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
private fun StudioHomeContent(ui: UiCtx) {
    val context = LocalContext.current
    val themeId = LocalTheme.current.id
    val columns = (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp / 218).coerceAtLeast(1)
    var editingWidget by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(themeId) { WidgetLayoutState.load(context, themeId) }
    val visible = WidgetLayoutState.order.filter { WidgetLayoutState.isVisible(it) && widgetEnabled(ui.cfg, it) }
    Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            HLogo(34.dp)
            Text("STUDIO • Uzun bas: düzenle • + / −: boyut", color = LocalTheme.current.hues.a, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            StatusIcons(ui)
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(210.dp),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(visible, key = { it }, span = { key -> GridItemSpan(if (WidgetLayoutState.width(key) > 210) maxLineSpan else 1) }) { key ->
                val customWidth = WidgetLayoutState.width(key)
                val customHeight = WidgetLayoutState.height(key)
                val visibleWidgetKeys = visible.toSet()
                // Keep the grid cell capped to the saved width so the clock and other cards
                // visibly respond to the width controls instead of stretching back to the row.
                Column(Modifier.widthIn(max = customWidth.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    FocusBox(
                        Modifier.width(customWidth.dp).height(customHeight.dp)
                            .pointerInput(key, themeId) {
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
                                                    context, themeId, key,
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
                        onLongClick = null,
                        onClick = { editingWidget = key }
                    ) { _ ->
                        StudioWidget(key, ui, Modifier.fillMaxSize())
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text(widgetTitle(key), color = Ink.muted, fontSize = 8.sp, modifier = Modifier.weight(1f), maxLines = 1)
                        StudioAction(Icons.Rounded.KeyboardArrowUp) { WidgetLayoutState.move(context, themeId, key, -1) }
                        StudioAction(Icons.Rounded.KeyboardArrowDown) { WidgetLayoutState.move(context, themeId, key, 1) }
                        StudioAction(Icons.Rounded.Remove) { WidgetLayoutState.resize(context, themeId, key, width = WidgetLayoutState.width(key) - 16, height = WidgetLayoutState.height(key) - 8) }
                        StudioAction(Icons.Rounded.Add) { WidgetLayoutState.resize(context, themeId, key, width = WidgetLayoutState.width(key) + 16, height = WidgetLayoutState.height(key) + 8) }
                    }
                }
            }
        }
        if (visible.isEmpty()) {
            FocusBox(Modifier.fillMaxWidth().height(64.dp), onLongClick = { ui.go("widgets") }, onClick = { ui.go("widgets") }) { focused ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("＋  Widget eklemek için dokun veya kumandada basılı tut", color = if (focused) LocalTheme.current.hues.a else Ink.muted, fontSize = 11.sp)
                }
            }
        }
        if (ui.cfg.wDock.value) DockBar(ui, Modifier.fillMaxWidth().height(60.dp), 38.dp)
    }
    editingWidget?.let { key ->
        WidgetEditDialog(key, ui, context, themeId) { editingWidget = null }
    }
}

@Composable
fun StudioHome(ui: UiCtx) {
    if (ui.live.dockOrientation == DockOrientation.VERTICAL && ui.cfg.wDock.value) {
        Row(Modifier.fillMaxSize().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DockRail(ui, Modifier.width(66.dp).fillMaxHeight(), 38.dp)
            CompositionLocalProvider(LocalHideDock provides true) {
                Box(Modifier.weight(1f).fillMaxSize()) { StudioHomeContent(ui) }
            }
        }
    } else StudioHomeContent(ui)
}
