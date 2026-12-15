package com.hayalos.launcher

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class TopIconAppearance(val shape: Int = 1, val color: Int = 0, val size: Int = 2, val ring: Boolean = true)

object TopIconAppearancePrefs {
    private val cache = mutableStateMapOf<String, TopIconAppearance>()
    private val loaded = mutableSetOf<String>()
    private val palette = listOf(
        Color(0xFFFFD36F), Color(0xFF75D8FF), Color(0xFFC5A2FF),
        Color(0xFF72DDAA), Color(0xFFFF9288), Color(0xFFFFFFFF),
        Color(0xFFFF6EAA), Color(0xFF8FA8FF)
    )
    private val scales = listOf(.72f, .86f, 1f, 1.14f, 1.28f)

    fun get(context: Context, key: String): TopIconAppearance {
        if (loaded.add(key)) {
            val p = context.getSharedPreferences("hayalos_top_icon_appearance", Context.MODE_PRIVATE)
            cache[key] = TopIconAppearance(
                p.getInt("${key}_shape", 1).coerceIn(0, 3),
                p.getInt("${key}_color", 0).coerceIn(0, palette.size),
                p.getInt("${key}_size", 2).coerceIn(0, scales.lastIndex),
                p.getBoolean("${key}_ring", true)
            )
        }
        return cache[key] ?: TopIconAppearance()
    }

    fun set(context: Context, key: String, value: TopIconAppearance) {
        cache[key] = value
        context.getSharedPreferences("hayalos_top_icon_appearance", Context.MODE_PRIVATE).edit()
            .putInt("${key}_shape", value.shape)
            .putInt("${key}_color", value.color)
            .putInt("${key}_size", value.size)
            .putBoolean("${key}_ring", value.ring)
            .apply()
    }

    fun tint(context: Context, key: String, fallback: Color): Color {
        val color = get(context, key).color
        return if (color == 0) fallback else palette[color - 1]
    }

    fun scale(context: Context, key: String): Float = scales[get(context, key).size]

    fun ring(context: Context, key: String): Boolean = get(context, key).ring

    fun shape(context: Context, key: String): Shape = when (get(context, key).shape) {
        0 -> CircleShape
        1 -> RoundedCornerShape(10.dp)
        2 -> RoundedCornerShape(2.dp)
        else -> CutCornerShape(7.dp)
    }

    fun reset(context: Context, key: String) = set(context, key, TopIconAppearance())
    fun clearCache() {
        cache.clear()
        loaded.clear()
    }
}

@Composable
fun TopIconAppearanceDialog(
    iconKey: String,
    title: String,
    onDismiss: () -> Unit,
    onAdvanced: (() -> Unit)? = null
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val appearance = TopIconAppearancePrefs.get(context, iconKey)
    val shapeNames = listOf("Daire", "Yuvarlak", "Kare", "Kesik")
    val colorNames = listOf("Otomatik", "Altın", "Buz", "Mor", "Yeşil", "Mercan", "Beyaz", "Pembe", "Mavi")
    val sizeNames = listOf("Çok küçük", "Küçük", "Normal", "Büyük", "Çok büyük")
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth(.94f).widthIn(max = 430.dp).clip(RoundedCornerShape(18.dp))
                .background(Color(0xF0141D2C))
                .border(1.dp, Color(0x6675CFFF), RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("$title İKON AYARLARI", color = Color.White, fontSize = androidx.compose.ui.unit.TextUnit.Unspecified)
            Text("Şekil", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                shapeNames.forEachIndexed { index, name ->
                    FocusBox(Modifier.weight(1f).size(54.dp), TopIconAppearancePrefs.shape(context, iconKey).let { if (index == 0) CircleShape else RoundedCornerShape(8.dp) },
                        selected = appearance.shape == index, onClick = {
                            TopIconAppearancePrefs.set(context, iconKey, appearance.copy(shape = index))
                        }) { focused ->
                        Box(Modifier.fillMaxWidth().padding(4.dp).background(if (focused || appearance.shape == index) Color(0x334FC7D8) else Color.Transparent), contentAlignment = Alignment.Center) {
                            Text(name, color = Color.White)
                        }
                    }
                }
            }
            Text("Renk", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                colorNames.forEachIndexed { index, name ->
                    val swatch = if (index == 0) Color(0xFF9EACC0) else listOf(
                        Color(0xFFFFD36F), Color(0xFF75D8FF), Color(0xFFC5A2FF),
                        Color(0xFF72DDAA), Color(0xFFFF9288), Color.White,
                        Color(0xFFFF6EAA), Color(0xFF8FA8FF)
                    )[index - 1]
                    FocusBox(Modifier.weight(1f).size(27.dp), CircleShape, selected = appearance.color == index, onClick = {
                        TopIconAppearancePrefs.set(context, iconKey, appearance.copy(color = index))
                    }) { focused ->
                        Box(Modifier.fillMaxWidth().padding(3.dp).clip(CircleShape).background(swatch)
                            .border(if (focused || appearance.color == index) 2.dp else 0.dp, Color.White, CircleShape))
                    }
                }
            }
            Text("Arka plan halkası", color = Color(0xFFB8C7D9))
            FocusBox(Modifier.fillMaxWidth().size(36.dp), RoundedCornerShape(9.dp), selected = appearance.ring, onClick = {
                TopIconAppearancePrefs.set(context, iconKey, appearance.copy(ring = !appearance.ring))
            }) { Text(if (appearance.ring) "AÇIK  •  Dokununca kapat" else "KAPALI  •  Dokununca aç", color = Color.White) }
            Text("Boyut: ${sizeNames[appearance.size]}", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FocusBox(Modifier.weight(1f).size(34.dp), RoundedCornerShape(8.dp), onClick = {
                    TopIconAppearancePrefs.set(context, iconKey, appearance.copy(size = (appearance.size - 1).coerceAtLeast(0)))
                }) { Text("−", color = Color.White) }
                FocusBox(Modifier.weight(1f).size(34.dp), RoundedCornerShape(8.dp), onClick = {
                    TopIconAppearancePrefs.set(context, iconKey, appearance.copy(size = (appearance.size + 1).coerceAtMost(4)))
                }) { Text("+", color = Color.White) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                FocusBox(Modifier.weight(1f).size(34.dp), RoundedCornerShape(8.dp), onClick = { TopIconAppearancePrefs.reset(context, iconKey) }) {
                    Text("Sıfırla", color = Color(0xFFB8C7D9))
                }
                if (onAdvanced != null) {
                    FocusBox(Modifier.weight(1f).size(34.dp), RoundedCornerShape(8.dp), onClick = onAdvanced) {
                        Text("Gelişmiş", color = Color(0xFF75D8FF))
                    }
                }
                FocusBox(Modifier.weight(1f).size(34.dp), RoundedCornerShape(8.dp), onClick = onDismiss) {
                    Text("Tamam", color = Color.White)
                }
            }
        }
    }
}

data class TopMenuFrameAppearance(
    val background: Boolean = true, val outline: Boolean = true,
    val radius: Int = 2, val opacity: Int = 2, val outlineWidth: Int = 1
)
object TopMenuFramePrefs {
    private const val FILE = "hayalos_top_menu_frame"
    private val cached = mutableStateOf<TopMenuFrameAppearance?>(null)
    fun get(context: Context): TopMenuFrameAppearance {
        cached.value?.let { return it }
        val p = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        return TopMenuFrameAppearance(
            p.getBoolean("background", true), p.getBoolean("outline", true),
            p.getInt("radius", 2).coerceIn(0, 4), p.getInt("opacity", 2).coerceIn(0, 4),
            p.getInt("outlineWidth", 1).coerceIn(0, 3)
        ).also { cached.value = it }
    }
    fun set(context: Context, value: TopMenuFrameAppearance) {
        cached.value = value
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putBoolean("background", value.background).putBoolean("outline", value.outline)
            .putInt("radius", value.radius).putInt("opacity", value.opacity)
            .putInt("outlineWidth", value.outlineWidth).apply()
    }
    fun reset(context: Context) {
        cached.value = TopMenuFrameAppearance()
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().clear().apply()
    }
    fun clearCache() { cached.value = null }
}
@Composable
fun TopMenuFrameAppearanceDialog(onDismiss: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val a = TopMenuFramePrefs.get(context)
    val radii = listOf(8, 16, 24, 30, 40)
    val opacity = listOf(.04f, .10f, .16f, .23f, .32f)
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth(.94f).widthIn(max = 430.dp).clip(RoundedCornerShape(18.dp))
            .background(Color(0xF0141D2C)).border(1.dp, Color(0x6675CFFF), RoundedCornerShape(18.dp))
            .padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("ÜST MENÜ ÇERÇEVE AYARLARI", color = Color.White)
            FocusBox(Modifier.fillMaxWidth().size(36.dp), RoundedCornerShape(8.dp), selected = a.background, onClick = {
                TopMenuFramePrefs.set(context, a.copy(background = !a.background))
            }) { Text(if (a.background) "Menü zemini: AÇIK" else "Menü zemini: KAPALI", color = Color.White) }
            FocusBox(Modifier.fillMaxWidth().size(36.dp), RoundedCornerShape(8.dp), selected = a.outline, onClick = {
                TopMenuFramePrefs.set(context, a.copy(outline = !a.outline))
            }) { Text(if (a.outline) "Dış çerçeve: AÇIK" else "Dış çerçeve: KAPALI", color = Color.White) }
            Text("Köşe yuvarlaklığı: ${radii[a.radius]} dp", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                FocusBox(Modifier.weight(1f).size(32.dp), RoundedCornerShape(7.dp), onClick = { TopMenuFramePrefs.set(context, a.copy(radius = (a.radius - 1).coerceAtLeast(0))) }) { Text("−", color = Color.White) }
                FocusBox(Modifier.weight(1f).size(32.dp), RoundedCornerShape(7.dp), onClick = { TopMenuFramePrefs.set(context, a.copy(radius = (a.radius + 1).coerceAtMost(4))) }) { Text("+", color = Color.White) }
            }
            Text("Zemin saydamlığı: ${(opacity[a.opacity] * 100).toInt()}%", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                FocusBox(Modifier.weight(1f).size(32.dp), RoundedCornerShape(7.dp), onClick = { TopMenuFramePrefs.set(context, a.copy(opacity = (a.opacity - 1).coerceAtLeast(0))) }) { Text("−", color = Color.White) }
                FocusBox(Modifier.weight(1f).size(32.dp), RoundedCornerShape(7.dp), onClick = { TopMenuFramePrefs.set(context, a.copy(opacity = (a.opacity + 1).coerceAtMost(4))) }) { Text("+", color = Color.White) }
            }
            Text("Çerçeve kalınlığı: ${a.outlineWidth + 1}", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                FocusBox(Modifier.weight(1f).size(32.dp), RoundedCornerShape(7.dp), onClick = { TopMenuFramePrefs.set(context, a.copy(outlineWidth = (a.outlineWidth - 1).coerceAtLeast(0))) }) { Text("−", color = Color.White) }
                FocusBox(Modifier.weight(1f).size(32.dp), RoundedCornerShape(7.dp), onClick = { TopMenuFramePrefs.set(context, a.copy(outlineWidth = (a.outlineWidth + 1).coerceAtMost(3))) }) { Text("+", color = Color.White) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FocusBox(Modifier.weight(1f).size(34.dp), RoundedCornerShape(8.dp), onClick = { TopMenuFramePrefs.reset(context) }) { Text("Sıfırla", color = Color(0xFFB8C7D9)) }
                FocusBox(Modifier.weight(1f).size(34.dp), RoundedCornerShape(8.dp), onClick = onDismiss) { Text("Tamam", color = Color.White) }
            }
        }
    }
}


data class ShelfTitleAppearance(
    val background: Boolean = true,
    val outline: Boolean = true,
    val iconBackground: Boolean = true,
    val radius: Int = 2,
    val opacity: Int = 2,
    val accent: Int = -1,
    val railWidth: Int = 2,
    val cardWidth: Int = 2,
    val cardHeight: Int = 2,
    val categoryHeight: Int = 2,
    val titleSize: Int = 2,
    val iconSize: Int = 2,
    val categoryTextSize: Int = 2,
    val titleTextColor: Int = 9,
    val categoryColor: Int = -1,
    val titleIcon: Int = -1,
    val showCategoryDots: Boolean = true,
    val iconColor: Int = 9,
    val categoryBackground: Boolean = true,
    val categoryOutline: Boolean = true,
    val categoryRadius: Int = 2,
    val cardRadius: Int = 2,
    val cardOverlay: Boolean = true,
    val cardOutline: Boolean = true,
    val cardTextSize: Int = 2,
    val cardGap: Int = 2,
    val titleOverride: String = "",
    val cardColor: Int = -1,
    val cardTextColor: Int = 9,
    val categoryTextColor: Int = 9
)

object ShelfTitleAppearancePrefs {
    private const val FILE = "hayalos_shelf_title_appearance"
    private val cache = mutableStateMapOf<String, ShelfTitleAppearance>()
    private val loaded = mutableSetOf<String>()
    fun get(context: Context, key: String): ShelfTitleAppearance {
        if (loaded.add(key)) {
            val p = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            cache[key] = ShelfTitleAppearance(
                p.getBoolean("${key}_background", true),
                p.getBoolean("${key}_outline", true),
                p.getBoolean("${key}_iconBackground", true),
                p.getInt("${key}_radius", 2).coerceIn(0, 4),
                p.getInt("${key}_opacity", 2).coerceIn(0, 4),
                p.getInt("${key}_accent", -1).coerceIn(-1, 9),
                p.getInt("${key}_railWidth", 2).coerceIn(0, 4),
                p.getInt("${key}_cardWidth", 2).coerceIn(0, 4),
                p.getInt("${key}_cardHeight", 2).coerceIn(0, 4),
                p.getInt("${key}_categoryHeight", 2).coerceIn(0, 4),
                p.getInt("${key}_titleSize", 2).coerceIn(0, 4),
                p.getInt("${key}_iconSize", 2).coerceIn(0, 4),
                p.getInt("${key}_categoryTextSize", 2).coerceIn(0, 4),
                p.getInt("${key}_titleTextColor", 9).coerceIn(0, 9),
                p.getInt("${key}_categoryColor", -1).coerceIn(-1, 9),
                p.getInt("${key}_titleIcon", -1).coerceIn(-1, 7),
                p.getBoolean("${key}_showCategoryDots", true),
                p.getInt("${key}_iconColor", 9).coerceIn(0, 9),
                p.getBoolean("${key}_categoryBackground", true),
                p.getBoolean("${key}_categoryOutline", true),
                p.getInt("${key}_categoryRadius", 2).coerceIn(0, 4),
                p.getInt("${key}_cardRadius", 2).coerceIn(0, 4),
                p.getBoolean("${key}_cardOverlay", true),
                p.getBoolean("${key}_cardOutline", true),
                p.getInt("${key}_cardTextSize", 2).coerceIn(0, 4),
                p.getInt("${key}_cardGap", 2).coerceIn(0, 4),
                p.getString("${key}_titleOverride", "") ?: "",
                p.getInt("${key}_cardColor", -1).coerceIn(-1, 9),
                p.getInt("${key}_cardTextColor", 9).coerceIn(0, 9),
                p.getInt("${key}_categoryTextColor", 9).coerceIn(0, 9)
            )
        }
        return cache[key] ?: ShelfTitleAppearance()
    }
    fun set(context: Context, key: String, a: ShelfTitleAppearance) {
        cache[key] = a
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putBoolean("${key}_background", a.background)
            .putBoolean("${key}_outline", a.outline)
            .putBoolean("${key}_iconBackground", a.iconBackground)
            .putInt("${key}_radius", a.radius)
            .putInt("${key}_opacity", a.opacity)
            .putInt("${key}_accent", a.accent)
            .putInt("${key}_railWidth", a.railWidth)
            .putInt("${key}_cardWidth", a.cardWidth)
            .putInt("${key}_cardHeight", a.cardHeight)
            .putInt("${key}_categoryHeight", a.categoryHeight)
            .putInt("${key}_titleSize", a.titleSize)
            .putInt("${key}_iconSize", a.iconSize)
            .putInt("${key}_categoryTextSize", a.categoryTextSize)
            .putInt("${key}_titleTextColor", a.titleTextColor)
            .putInt("${key}_categoryColor", a.categoryColor)
            .putInt("${key}_titleIcon", a.titleIcon)
            .putBoolean("${key}_showCategoryDots", a.showCategoryDots)
            .putInt("${key}_iconColor", a.iconColor)
            .putBoolean("${key}_categoryBackground", a.categoryBackground)
            .putBoolean("${key}_categoryOutline", a.categoryOutline)
            .putInt("${key}_categoryRadius", a.categoryRadius)
            .putInt("${key}_cardRadius", a.cardRadius)
            .putBoolean("${key}_cardOverlay", a.cardOverlay)
            .putBoolean("${key}_cardOutline", a.cardOutline)
            .putInt("${key}_cardTextSize", a.cardTextSize)
            .putInt("${key}_cardGap", a.cardGap)
            .putString("${key}_titleOverride", a.titleOverride)
            .putInt("${key}_cardColor", a.cardColor)
            .putInt("${key}_cardTextColor", a.cardTextColor)
            .putInt("${key}_categoryTextColor", a.categoryTextColor).apply()
    }
    fun reset(context: Context, key: String) {
        set(context, key, ShelfTitleAppearance())
    }
    fun clearCache() {
        cache.clear()
        loaded.clear()
    }
}

@Composable
fun ShelfTitleAppearanceDialog(
    shelfKey: String,
    title: String,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val a = ShelfTitleAppearancePrefs.get(context, shelfKey)
    val radii = listOf(4, 8, 12, 18, 24)
    val opacities = listOf(8, 14, 20, 28, 38)
    val swatches = listOf(
        Color(0xFFFFD36F), Color(0xFF75D8FF), Color(0xFFC5A2FF), Color(0xFF72DDAA),
        Color(0xFFFF9288), Color(0xFFFF6EAA), Color(0xFF8FA8FF), Color(0xFF65D6C4),
        Color(0xFFFFB86B), Color(0xFFE6EDF7)
    )
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth(.94f).widthIn(max = 430.dp)
            .verticalScroll(rememberScrollState())
            .clip(RoundedCornerShape(18.dp)).background(Color(0xF0141D2C))
            .border(1.dp, Color(0x6675CFFF), RoundedCornerShape(18.dp))
            .padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("RAF BAŞLIK AYARLARI", color = Color.White)
            OutlinedTextField(
                value = a.titleOverride,
                onValueChange = { ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(titleOverride = it.take(28))) },
                singleLine = true,
                label = { Text("Raf başlığını yeniden adlandır") }
            )
            FocusBox(Modifier.fillMaxWidth().size(36.dp), RoundedCornerShape(8.dp),
                selected = a.background, onClick = {
                    ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(background = !a.background))
                }) { Text(if (a.background) "Başlık zemini: AÇIK" else "Başlık zemini: KAPALI", color = Color.White) }
            FocusBox(Modifier.fillMaxWidth().size(36.dp), RoundedCornerShape(8.dp),
                selected = a.outline, onClick = {
                    ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(outline = !a.outline))
                }) { Text(if (a.outline) "Dış çerçeve: AÇIK" else "Dış çerçeve: KAPALI", color = Color.White) }
            FocusBox(Modifier.fillMaxWidth().size(36.dp), RoundedCornerShape(8.dp),
                selected = a.iconBackground, onClick = {
                    ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(iconBackground = !a.iconBackground))
                }) { Text(if (a.iconBackground) "İkon arka planı: AÇIK" else "İkon arka planı: KAPALI", color = Color.White) }
            Text("Köşe yuvarlaklığı: ${radii[a.radius]} dp", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FocusBox(Modifier.weight(1f).size(32.dp), RoundedCornerShape(7.dp), onClick = {
                    ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(radius = (a.radius - 1).coerceAtLeast(0)))
                }) { Text("−", color = Color.White) }
                FocusBox(Modifier.weight(1f).size(32.dp), RoundedCornerShape(7.dp), onClick = {
                    ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(radius = (a.radius + 1).coerceAtMost(4)))
                }) { Text("+", color = Color.White) }
            }
            Text("Zemin opaklığı: ${opacities[a.opacity]}%", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FocusBox(Modifier.weight(1f).size(32.dp), RoundedCornerShape(7.dp), onClick = {
                    ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(opacity = (a.opacity - 1).coerceAtLeast(0)))
                }) { Text("−", color = Color.White) }
                FocusBox(Modifier.weight(1f).size(32.dp), RoundedCornerShape(7.dp), onClick = {
                    ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(opacity = (a.opacity + 1).coerceAtMost(4)))
                }) { Text("+", color = Color.White) }
            }
            val dimensions = listOf(0.75f, 0.88f, 1f, 1.14f, 1.28f)
            @Composable fun adjustRow(label: String, value: Int, update: (Int) -> Unit) {
                Text("$label: ${listOf("Çok küçük", "Küçük", "Normal", "Büyük", "Çok büyük")[value]}", color = Color(0xFFB8C7D9))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FocusBox(Modifier.weight(1f).size(30.dp), RoundedCornerShape(7.dp), onClick = { update((value - 1).coerceAtLeast(0)) }) { Text("−", color = Color.White) }
                    FocusBox(Modifier.weight(1f).size(30.dp), RoundedCornerShape(7.dp), onClick = { update((value + 1).coerceAtMost(4)) }) { Text("+", color = Color.White) }
                }
            }
            adjustRow("Raf genişliği", a.railWidth) { ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(railWidth = it)) }
            adjustRow("Kart genişliği", a.cardWidth) { ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(cardWidth = it)) }
            adjustRow("Kart yüksekliği", a.cardHeight) { ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(cardHeight = it)) }
            adjustRow("Kategori şeridi yüksekliği", a.categoryHeight) { ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(categoryHeight = it)) }
            adjustRow("Başlık yazı boyutu", a.titleSize) { ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(titleSize = it)) }
            adjustRow("Raf ikonu boyutu", a.iconSize) { ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(iconSize = it)) }
            adjustRow("Kategori yazı boyutu", a.categoryTextSize) { ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(categoryTextSize = it)) }
            adjustRow("Kart başlık yazı boyutu", a.cardTextSize) { ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(cardTextSize = it)) }
            adjustRow("Kartlar arası boşluk", a.cardGap) { ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(cardGap = it)) }
            adjustRow("Kart köşe yuvarlaklığı", a.cardRadius) { ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(cardRadius = it)) }
            adjustRow("Kategori köşe yuvarlaklığı", a.categoryRadius) { ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(categoryRadius = it)) }
            FocusBox(Modifier.fillMaxWidth().size(34.dp), RoundedCornerShape(8.dp), selected = a.categoryBackground, onClick = {
                ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(categoryBackground = !a.categoryBackground))
            }) { Text(if (a.categoryBackground) "Kategori arka planı: AÇIK" else "Kategori arka planı: KAPALI", color = Color.White) }
            FocusBox(Modifier.fillMaxWidth().size(34.dp), RoundedCornerShape(8.dp), selected = a.categoryOutline, onClick = {
                ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(categoryOutline = !a.categoryOutline))
            }) { Text(if (a.categoryOutline) "Kategori çerçevesi: AÇIK" else "Kategori çerçevesi: KAPALI", color = Color.White) }
            FocusBox(Modifier.fillMaxWidth().size(34.dp), RoundedCornerShape(8.dp), selected = a.cardOverlay, onClick = {
                ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(cardOverlay = !a.cardOverlay))
            }) { Text(if (a.cardOverlay) "Kart görsel karartması: AÇIK" else "Kart görsel karartması: KAPALI", color = Color.White) }
            FocusBox(Modifier.fillMaxWidth().size(34.dp), RoundedCornerShape(8.dp), selected = a.cardOutline, onClick = {
                ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(cardOutline = !a.cardOutline))
            }) { Text(if (a.cardOutline) "Kart çerçevesi: AÇIK" else "Kart çerçevesi: KAPALI", color = Color.White) }
            FocusBox(Modifier.fillMaxWidth().size(34.dp), RoundedCornerShape(8.dp), selected = a.showCategoryDots, onClick = {
                ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(showCategoryDots = !a.showCategoryDots))
            }) { Text(if (a.showCategoryDots) "Kategori renk işaretleri: AÇIK" else "Kategori renk işaretleri: KAPALI", color = Color.White) }
            Text("Raf ikonu rengi", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                swatches.forEachIndexed { index, color ->
                    FocusBox(Modifier.weight(1f).size(24.dp), CircleShape, selected = a.iconColor == index, onClick = {
                        ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(iconColor = index))
                    }) { Box(Modifier.fillMaxWidth().padding(3.dp).clip(CircleShape).background(color)) }
                }
            }
                        Text("Raf başlık ikonu", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("Otomatik", "Film", "TV", "Dizi", "Yıldız", "Oynat", "Video", "Radyo").forEachIndexed { index, name ->
                    FocusBox(Modifier.weight(1f).size(30.dp), RoundedCornerShape(7.dp), selected = a.titleIcon == index - 1, onClick = {
                        ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(titleIcon = index - 1))
                    }) { Text(name, color = Color.White, fontSize = 8.sp) }
                }
            }
            Text("Kategori yazı rengi", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                swatches.forEachIndexed { index, color ->
                    FocusBox(Modifier.weight(1f).size(24.dp), CircleShape, selected = a.categoryTextColor == index, onClick = {
                        ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(categoryTextColor = index))
                    }) { Box(Modifier.fillMaxWidth().padding(3.dp).clip(CircleShape).background(color)) }
                }
            }
            Text("Kart başlık yazı rengi", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                swatches.forEachIndexed { index, color ->
                    FocusBox(Modifier.weight(1f).size(24.dp), CircleShape, selected = a.cardTextColor == index, onClick = {
                        ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(cardTextColor = index))
                    }) { Box(Modifier.fillMaxWidth().padding(3.dp).clip(CircleShape).background(color)) }
                }
            }
            Text("Kart arka plan / vurgu rengi", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                FocusBox(Modifier.weight(1f).size(24.dp), CircleShape, selected = a.cardColor == -1, onClick = {
                    ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(cardColor = -1))
                }) { Text("O", color = Color.White, fontSize = 9.sp) }
                swatches.forEachIndexed { index, color ->
                    FocusBox(Modifier.weight(1f).size(24.dp), CircleShape, selected = a.cardColor == index, onClick = {
                        ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(cardColor = index))
                    }) { Box(Modifier.fillMaxWidth().padding(3.dp).clip(CircleShape).background(color)) }
                }
            }
                        Text("Kategori şeridi rengi", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                FocusBox(Modifier.weight(1f).size(25.dp), CircleShape, selected = a.categoryColor == -1, onClick = {
                    ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(categoryColor = -1))
                }) { Text("O", color = Color.White, fontSize = 9.sp) }
                swatches.forEachIndexed { index, color ->
                    FocusBox(Modifier.weight(1f).size(25.dp), CircleShape, selected = a.categoryColor == index, onClick = {
                        ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(categoryColor = index))
                    }) { Box(Modifier.fillMaxWidth().padding(3.dp).clip(CircleShape).background(color)) }
                }
            }
            Text("Başlık yazı rengi", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                swatches.forEachIndexed { index, color ->
                    FocusBox(Modifier.weight(1f).size(26.dp), CircleShape, selected = a.titleTextColor == index, onClick = {
                        ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(titleTextColor = index))
                    }) { Box(Modifier.fillMaxWidth().padding(3.dp).clip(CircleShape).background(color)) }
                }
            }
            Text("Raf vurgu rengi", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                FocusBox(Modifier.weight(1f).size(26.dp), CircleShape, selected = a.accent == -1, onClick = {
                    ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(accent = -1))
                }) { Text("O", color = Color.White) }
                swatches.forEachIndexed { index, color ->
                    FocusBox(Modifier.weight(1f).size(26.dp), CircleShape, selected = a.accent == index, onClick = {
                        ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(accent = index))
                    }) { Box(Modifier.fillMaxWidth().padding(3.dp).clip(CircleShape).background(color)) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FocusBox(Modifier.weight(1f).size(34.dp), RoundedCornerShape(8.dp), onClick = {
                    ShelfTitleAppearancePrefs.reset(context, shelfKey)
                }) { Text("Sıfırla", color = Color(0xFFB8C7D9)) }
                FocusBox(Modifier.weight(1f).size(34.dp), RoundedCornerShape(8.dp), onClick = onDismiss) {
                    Text("Tamam", color = Color.White)
                }
            }
        }
    }
}


object ShelfCategoryLabelPrefs {
    private const val FILE = "hayalos_shelf_category_labels"
    private fun key(shelf: String, original: String) = "${shelf}_${original.hashCode()}"
    fun get(context: Context, shelf: String, original: String): String =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(key(shelf, original), null)
            ?.takeIf { it.isNotBlank() } ?: original
    fun set(context: Context, shelf: String, original: String, value: String) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putString(key(shelf, original), value.trim()).apply()
    }
    fun reset(context: Context, shelf: String, original: String) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().remove(key(shelf, original)).apply()
    }
}

@Composable
fun ShelfCategoryRenameDialog(
    shelfKey: String,
    originalName: String,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var value by remember(originalName) {
        mutableStateOf(ShelfCategoryLabelPrefs.get(context, shelfKey, originalName))
    }
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth(.94f).widthIn(max = 400.dp)
            .clip(RoundedCornerShape(16.dp)).background(Color(0xF0141D2C))
            .border(1.dp, Color(0x6675CFFF), RoundedCornerShape(16.dp))
            .padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("KATEGORİ ADINI DÜZENLE", color = Color.White)
            OutlinedTextField(value = value, onValueChange = { value = it.take(32) },
                singleLine = true, label = { Text("Yeni kategori adı") })
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                FocusBox(Modifier.weight(1f).size(36.dp), RoundedCornerShape(8.dp), onClick = {
                    ShelfCategoryLabelPrefs.reset(context, shelfKey, originalName)
                    onDismiss()
                }) { Text("Varsayılana dön", color = Color(0xFFB8C7D9)) }
                FocusBox(Modifier.weight(1f).size(36.dp), RoundedCornerShape(8.dp), onClick = {
                    if (value.isNotBlank()) ShelfCategoryLabelPrefs.set(context, shelfKey, originalName, value)
                    onDismiss()
                }) { Text("Kaydet", color = Color.White) }
            }
        }
    }
}
