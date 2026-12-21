package com.hayalos.launcher

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

/**
 * Ortak görünüm modeli. Her kayıt tema + bileşen anahtarıyla saklanır;
 * böylece bir temadaki düzenleme diğer temalara taşınmaz.
 */
data class ThemeElementAppearance(
    val background: Int = 0x332A3548,
    val foreground: Int = 0xFFFFFFFF.toInt(),
    val border: Int = 0x667E9AB8,
    val radius: Int = 2,
    val width: Int = 2,
    val height: Int = 2,
    val shadow: Int = 1,
    val glow: Int = 0,
    val animation: Int = 0,
    val font: Int = 0,
    val iconPack: Int = 0,
    val backgroundPack: Int = 0,
    val borderWidth: Int = 1,
    val textSize: Int = 2,
    val overlay: Int = 0,
    val artworkFit: Int = 0,
    val artworkPositionX: Int = 2,
    val artworkPositionY: Int = 2,
    val textAlignment: Int = 0,
    val textPositionY: Int = 2,
    val textPadding: Int = 2,
    val titleAlignment: Int = 0,
    val subtitleAlignment: Int = 0,
    val titleTextSize: Int = 2,
    val subtitleTextSize: Int = 1,
    val shadowColor: Int = 0xFF000000.toInt(),
    val glowColor: Int = 0xFF75D8FF.toInt(),
    val borderStyle: Int = 0,
    val titlePositionY: Int = 2,
    val subtitlePositionY: Int = 2,
    val artworkZoom: Int = 2
)

fun themeElementBackgroundBrush(appearance: ThemeElementAppearance, base: Color, accent: Color): Brush =
    when (appearance.backgroundPack.coerceIn(0, 5)) {
        1 -> Brush.linearGradient(listOf(base.copy(alpha = .42f), Color.White.copy(alpha = .12f), accent.copy(alpha = .28f)))
        2 -> Brush.linearGradient(listOf(base, accent.copy(alpha = .72f), base.copy(alpha = .88f)))
        3 -> Brush.linearGradient(listOf(base.copy(alpha = .96f), base.copy(alpha = .96f)))
        4 -> Brush.linearGradient(listOf(accent.copy(alpha = .82f), base, accent.copy(alpha = .48f)))
        5 -> Brush.linearGradient(listOf(Color(0xFF243B55).copy(alpha = .94f), accent.copy(alpha = .52f), Color(0xFF30234D).copy(alpha = .94f)))
        else -> Brush.linearGradient(listOf(base, base))
    }

fun themeElementBorderBrush(appearance: ThemeElementAppearance, base: Color, accent: Color): Brush =
    when (appearance.borderStyle.coerceIn(0, 3)) {
        1 -> Brush.horizontalGradient(listOf(base, accent, base))
        2 -> Brush.linearGradient(listOf(base.copy(alpha = .55f), Color.White.copy(alpha = .28f), base.copy(alpha = .55f)))
        3 -> Brush.sweepGradient(listOf(base, accent, Color.White.copy(alpha = .72f), base))
        else -> Brush.linearGradient(listOf(base, base))
    }

fun themeElementIconTint(appearance: ThemeElementAppearance, defaultTint: Color, accent: Color): Color =
    when (appearance.iconPack.coerceIn(0, 5)) {
        1 -> defaultTint.copy(alpha = .72f)
        2 -> accent
        3 -> Color.White
        4 -> accent.copy(alpha = .78f)
        5 -> accent.copy(alpha = .98f)
        else -> defaultTint
    }

fun themeElementFontFamily(appearance: ThemeElementAppearance): FontFamily =
    when (appearance.font.coerceIn(0, 4)) {
        1 -> FontFamily.SansSerif
        2 -> FontFamily.Serif
        3 -> FontFamily.Monospace
        4 -> FontFamily.Cursive
        else -> FontFamily.Default
    }

@Composable
fun themeElementSizeScale(appearance: ThemeElementAppearance): Modifier =
    Modifier.graphicsLayer {
        scaleX = 0.85f + appearance.width.coerceIn(0, 4) * 0.075f
        scaleY = 0.85f + appearance.height.coerceIn(0, 4) * 0.075f
    }

@Composable
fun themeElementMotion(appearance: ThemeElementAppearance): Modifier {
    if (appearance.animation == 0) return Modifier
    val transition = rememberInfiniteTransition(label = "hayalos-element-motion")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500), repeatMode = RepeatMode.Reverse),
        label = "hayalos-element-phase"
    )
    return when (appearance.animation.coerceIn(0, 4)) {
        1 -> Modifier.graphicsLayer { alpha = .88f + phase * .12f }
        2 -> Modifier.graphicsLayer { scaleX = .97f + phase * .06f; scaleY = .97f + phase * .06f }
        3 -> Modifier.graphicsLayer { translationX = (phase - .5f) * 5.dp.toPx() }
        4 -> Modifier.graphicsLayer { alpha = .72f + phase * .28f; scaleX = .98f + phase * .04f; scaleY = .98f + phase * .04f }
        else -> Modifier
    }
}

object ThemeElementAppearancePrefs {
    private const val FILE = "hayalos_theme_element_appearance"
    private val cache = mutableStateMapOf<String, ThemeElementAppearance>()

    private fun key(themeId: String, elementId: String) =
        "${themeId.ifBlank { "default" }}::${elementId.ifBlank { "element" }}"

    fun get(context: Context, themeId: String, elementId: String, defaultRadius: Int = 2): ThemeElementAppearance {
        val key = key(themeId, elementId)
        val p = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        val prefix = key + "."
        cache[key]?.let { cached ->
            val radiusMarker = prefix + "radius_explicit"
            val radiusExplicit = if (p.contains(radiusMarker)) p.getBoolean(radiusMarker, false)
                else p.contains(prefix + "radius") && p.getInt(prefix + "radius", 2) != 2
            return if (radiusExplicit) cached else cached.copy(radius = defaultRadius.coerceIn(0, 5))
        }
        return cache.getOrPut(key) {
            ThemeElementAppearance(
                background = p.getInt(prefix + "background", 0x332A3548),
                foreground = p.getInt(prefix + "foreground", 0xFFFFFFFF.toInt()),
                border = p.getInt(prefix + "border", 0x667E9AB8),
                radius = if (p.contains(prefix + "radius_explicit")) {
                    if (p.getBoolean(prefix + "radius_explicit", false)) p.getInt(prefix + "radius", defaultRadius).coerceIn(0, 5) else defaultRadius.coerceIn(0, 5)
                } else if (p.contains(prefix + "radius") && p.getInt(prefix + "radius", 2) != 2) {
                    p.getInt(prefix + "radius", defaultRadius).coerceIn(0, 5)
                } else defaultRadius.coerceIn(0, 5),
                width = p.getInt(prefix + "width", 2),
                height = p.getInt(prefix + "height", 2),
                shadow = p.getInt(prefix + "shadow", 1),
                glow = p.getInt(prefix + "glow", 0),
                animation = p.getInt(prefix + "animation", 0),
                font = p.getInt(prefix + "font", 0),
                iconPack = p.getInt(prefix + "iconPack", 0),
                backgroundPack = p.getInt(prefix + "backgroundPack", 0),
                borderWidth = p.getInt(prefix + "borderWidth", 1),
                textSize = p.getInt(prefix + "textSize", 2),
                overlay = p.getInt(prefix + "overlay", 0),
                artworkFit = p.getInt(prefix + "artworkFit", 0),
                artworkPositionX = p.getInt(prefix + "artworkPositionX", 2),
                artworkPositionY = p.getInt(prefix + "artworkPositionY", 2),
                textAlignment = p.getInt(prefix + "textAlignment", 0),
                textPositionY = p.getInt(prefix + "textPositionY", 2),
                textPadding = p.getInt(prefix + "textPadding", 2),
                titleAlignment = p.getInt(prefix + "titleAlignment", 0),
                subtitleAlignment = p.getInt(prefix + "subtitleAlignment", 0),
                titleTextSize = p.getInt(prefix + "titleTextSize", p.getInt(prefix + "textSize", 2)),
                subtitleTextSize = p.getInt(prefix + "subtitleTextSize", p.getInt(prefix + "textSize", 2)),
                shadowColor = p.getInt(prefix + "shadowColor", 0xFF000000.toInt()),
                glowColor = p.getInt(prefix + "glowColor", 0xFF75D8FF.toInt()),
                borderStyle = p.getInt(prefix + "borderStyle", 0),
                titlePositionY = p.getInt(prefix + "titlePositionY", 2),
                subtitlePositionY = p.getInt(prefix + "subtitlePositionY", 2),
                artworkZoom = p.getInt(prefix + "artworkZoom", 2)
            )
        }
    }

    private val appearanceProperties = listOf(
        "background", "foreground", "border", "radius", "width", "height", "shadow", "glow",
        "animation", "font", "iconPack", "backgroundPack", "borderWidth", "textSize", "overlay", "artworkFit", "artworkPositionX", "artworkPositionY", "textAlignment", "textPositionY", "textPadding", "titleAlignment", "subtitleAlignment", "titleTextSize", "subtitleTextSize", "shadowColor", "glowColor", "borderStyle", "titlePositionY", "subtitlePositionY", "artworkZoom"
    )

    private fun defaultPropertyValue(property: String): Int = when (property) {
        "background" -> 0x332A3548
        "foreground" -> 0xFFFFFFFF.toInt()
        "border" -> 0x667E9AB8
        "radius" -> 2
        "width", "height" -> 2
        "shadow" -> 1
        "glow", "animation", "font", "iconPack", "backgroundPack", "overlay" -> 0
        "borderWidth" -> 1
        "textSize" -> 2
        "artworkFit" -> 0
        "artworkPositionX", "artworkPositionY" -> 2
        "textAlignment" -> 0
        "textPositionY", "textPadding", "titleAlignment", "subtitleAlignment", "borderStyle" -> 0
        "titleTextSize" -> 2
        "subtitleTextSize" -> 2
        "shadowColor" -> 0xFF000000.toInt()
        "glowColor" -> 0xFF75D8FF.toInt()
        "titlePositionY", "subtitlePositionY", "artworkZoom" -> 2
        else -> 0
    }

    fun isPropertyCustomized(context: Context, themeId: String, elementId: String, property: String): Boolean {
        val prefix = key(themeId, elementId) + "."
        val p = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        val marker = prefix + property + "_explicit"
        if (p.contains(marker)) return p.getBoolean(marker, false)
        val valueKey = prefix + property
        return p.contains(valueKey) && p.getInt(valueKey, defaultPropertyValue(property)) != defaultPropertyValue(property)
    }

    fun isCustomized(context: Context, themeId: String, elementId: String): Boolean =
        appearanceProperties.any { isPropertyCustomized(context, themeId, elementId, it) }

    fun set(
        context: Context, themeId: String, elementId: String, value: ThemeElementAppearance,
        explicitRadius: Boolean? = null, explicitBorderWidth: Boolean? = null, explicitOverlay: Boolean? = null,
        explicitProperties: Set<String>? = null
    ) {
        val key = key(themeId, elementId)
        val prefix = key + "."
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putInt(prefix + "background", value.background)
            .putInt(prefix + "foreground", value.foreground)
            .putInt(prefix + "border", value.border)
            .putInt(prefix + "radius", value.radius.coerceIn(0, 5))
            .putInt(prefix + "width", value.width.coerceIn(0, 4))
            .putInt(prefix + "height", value.height.coerceIn(0, 4))
            .putInt(prefix + "shadow", value.shadow.coerceIn(0, 3))
            .putInt(prefix + "glow", value.glow.coerceIn(0, 3))
            .putInt(prefix + "animation", value.animation.coerceIn(0, 4))
            .putInt(prefix + "font", value.font.coerceIn(0, 4))
            .putInt(prefix + "iconPack", value.iconPack.coerceIn(0, 5))
            .putInt(prefix + "backgroundPack", value.backgroundPack.coerceIn(0, 5))
            .putInt(prefix + "borderWidth", value.borderWidth.coerceIn(0, 4))
            .putInt(prefix + "textSize", value.textSize.coerceIn(0, 4))
            .putInt(prefix + "overlay", value.overlay.coerceIn(0, 4))
            .putInt(prefix + "artworkFit", value.artworkFit.coerceIn(0, 3))
            .putInt(prefix + "artworkPositionX", value.artworkPositionX.coerceIn(0, 4))
            .putInt(prefix + "artworkPositionY", value.artworkPositionY.coerceIn(0, 4))
            .putInt(prefix + "textAlignment", value.textAlignment.coerceIn(0, 2))
            .putInt(prefix + "textPositionY", value.textPositionY.coerceIn(0, 2))
            .putInt(prefix + "textPadding", value.textPadding.coerceIn(0, 4))
            .putInt(prefix + "titleAlignment", value.titleAlignment.coerceIn(0, 2))
            .putInt(prefix + "subtitleAlignment", value.subtitleAlignment.coerceIn(0, 2))
            .putInt(prefix + "titleTextSize", value.titleTextSize.coerceIn(0, 4))
            .putInt(prefix + "subtitleTextSize", value.subtitleTextSize.coerceIn(0, 4))
            .putInt(prefix + "shadowColor", value.shadowColor)
            .putInt(prefix + "glowColor", value.glowColor)
            .putInt(prefix + "borderStyle", value.borderStyle.coerceIn(0, 3))
            .putInt(prefix + "titlePositionY", value.titlePositionY.coerceIn(0, 4))
            .putInt(prefix + "subtitlePositionY", value.subtitlePositionY.coerceIn(0, 4))
            .putInt(prefix + "artworkZoom", value.artworkZoom.coerceIn(0, 4))
            .apply {
                val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                val radiusMarker = prefix + "radius_explicit"
                val borderMarker = prefix + "borderWidth_explicit"
                val overlayMarker = prefix + "overlay_explicit"
                if (explicitRadius != null) putBoolean(radiusMarker, explicitRadius)
                else if (!prefs.contains(radiusMarker)) putBoolean(radiusMarker, prefs.contains(prefix + "radius") && prefs.getInt(prefix + "radius", 2) != 2)
                if (explicitBorderWidth != null) putBoolean(borderMarker, explicitBorderWidth)
                else if (!prefs.contains(borderMarker)) putBoolean(borderMarker, prefs.contains(prefix + "borderWidth") && prefs.getInt(prefix + "borderWidth", 1) != 1)
                if (explicitOverlay != null) putBoolean(overlayMarker, explicitOverlay)
                else if (!prefs.contains(overlayMarker)) putBoolean(overlayMarker, prefs.contains(prefix + "overlay") && prefs.getInt(prefix + "overlay", 0) > 0)
                listOf("titleAlignment", "subtitleAlignment", "titleTextSize", "subtitleTextSize", "shadowColor", "glowColor", "borderStyle", "titlePositionY", "subtitlePositionY", "artworkZoom").forEach { property ->
                    val marker = prefix + property + "_explicit"
                    if (!prefs.contains(marker)) putBoolean(marker, false)
                }
                explicitProperties.orEmpty().forEach { property ->
                    val overriddenBySpecialMarker =
                        (property == "radius" && explicitRadius != null) ||
                        (property == "borderWidth" && explicitBorderWidth != null) ||
                        (property == "overlay" && explicitOverlay != null)
                    if (!overriddenBySpecialMarker && property in appearanceProperties) {
                        putBoolean(prefix + property + "_explicit", true)
                    }
                }
            }
            .apply()
        cache[key] = value
    }

    fun resetProperty(context: Context, themeId: String, elementId: String, property: String) {
        if (property !in appearanceProperties) return
        val key = key(themeId, elementId)
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().apply {
            remove(key + "." + property)
            remove(key + "." + property + "_explicit")
            when (property) {
                "radius" -> remove(key + ".radius_explicit")
                "borderWidth" -> remove(key + ".borderWidth_explicit")
                "overlay" -> remove(key + ".overlay_explicit")
            }
        }.apply()
        cache.remove(key)
    }

    fun reset(context: Context, themeId: String, elementId: String) {
        val key = key(themeId, elementId)
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().apply {
            (appearanceProperties + appearanceProperties.map { it + "_explicit" } +
                listOf("radius_explicit", "borderWidth_explicit", "overlay_explicit"))
                .forEach { remove(key + "." + it) }
        }.apply()
        cache.remove(key)
    }

    fun clearCache() = cache.clear()
}

@Composable
fun ThemeElementAppearanceDialog(
    themeId: String,
    elementId: String,
    title: String,
    onDismiss: () -> Unit,
    defaultRadius: Int = 2,
    previewModel: Any? = null
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    HayalDialogFocusGuard("appearance_${themeId}_${elementId}")
    var appearance by remember(themeId, elementId, defaultRadius) {
        mutableStateOf(ThemeElementAppearancePrefs.get(context, themeId, elementId, defaultRadius))
    }
    val palette = listOf(
        0xFFFFFFFF.toInt(), 0xFF111827.toInt(), 0xFF202B3D.toInt(),
        0xFF00B8D9.toInt(), 0xFF6D5DFB.toInt(), 0xFFFFB547.toInt(),
        0xFF36C98F.toInt(), 0xFFE45B83.toInt(), 0xFF9B6BFF.toInt(),
        0xFF5C7899.toInt(), 0xFF000000.toInt()
    )
    val fonts = listOf("Tema varsayılanı", "Sans", "Serif", "Monospace", "El yazısı")
    val icons = listOf("Tema varsayılanı", "Sade", "Vurgu rengi", "Tek renk", "Yumuşak renk", "Neon vurgu")
    val backgrounds = listOf("Tema varsayılanı", "Cam", "Degrade", "Mat", "Parlak", "Aurora")
    val animations = listOf("Kapalı", "Yumuşak", "Yakınlaşma", "Kayma", "Işıma")
    val paletteNames = listOf("Beyaz", "Gece", "Lacivert", "Turkuaz", "Mor", "Altın", "Yeşil", "Mercan", "Lila", "Çelik", "Siyah")
    val stylePresets = listOf(
        "Tema uyumlu" to appearance.copy(background = 0x332A3548, foreground = 0xFFFFFFFF.toInt(), border = 0x667E9AB8, shadow = 1, glow = 0, animation = 0, font = 0, iconPack = 0, backgroundPack = 0, borderWidth = 1, textSize = 2, overlay = 0, artworkFit = 0),
        "Minimal" to appearance.copy(background = 0xFF17202D.toInt(), foreground = 0xFFF3F6FA.toInt(), border = 0x337E9AB8, shadow = 0, glow = 0, animation = 0, iconPack = 1, backgroundPack = 3, borderWidth = 1, textSize = 2, overlay = 0, artworkFit = 0),
        "Cam" to appearance.copy(background = 0x663B5875, foreground = 0xFFFFFFFF.toInt(), border = 0x8875D8FF.toInt(), shadow = 2, glow = 1, animation = 1, iconPack = 2, backgroundPack = 1, borderWidth = 2, textSize = 2, overlay = 2, artworkFit = 0),
        "Neon" to appearance.copy(background = 0xFF17152B.toInt(), foreground = 0xFFFFFFFF.toInt(), border = 0xFFB56CFF.toInt(), shadow = 2, glow = 3, animation = 4, iconPack = 5, backgroundPack = 4, borderWidth = 3, textSize = 3, overlay = 3, artworkFit = 0),
        "Aurora" to appearance.copy(background = 0xFF17243A.toInt(), foreground = 0xFFFFFFFF.toInt(), border = 0xFF63DCC6.toInt(), shadow = 2, glow = 2, animation = 2, iconPack = 4, backgroundPack = 5, borderWidth = 2, textSize = 2, overlay = 2, artworkFit = 0),
        "Mat" to appearance.copy(background = 0xFF202630.toInt(), foreground = 0xFFE5EAF0.toInt(), border = 0x667E8A9A, shadow = 0, glow = 0, animation = 0, iconPack = 3, backgroundPack = 3, borderWidth = 1, textSize = 2, overlay = 1, artworkFit = 0)
    )
    val isContentCard = elementId.startsWith("shelf.") || elementId.startsWith("media.") || elementId.startsWith("iptv.")
    val elementLabel = when {
        elementId.startsWith("top.") -> "Üst menü öğesi"
        elementId.startsWith("dock.") -> "Dock düğmesi"
        elementId.startsWith("shelf-category.") -> "Raf kategori etiketi"
        elementId.startsWith("shelf-action.") -> "Raf işlem düğmesi"
        elementId.startsWith("shelf.") -> "Raf içerik kartı"
        elementId.startsWith("app.") -> "Uygulama kartı"
        elementId.startsWith("media.") -> "Medya kartı"
        elementId.startsWith("iptv.") -> "TV / Film / Dizi kartı"
        elementId.startsWith("button.") -> "Buton"
        else -> "Seçili arayüz bileşeni"
    }

    fun update(
        value: ThemeElementAppearance,
        explicitRadius: Boolean? = null,
        explicitOverlay: Boolean? = null,
        forceExplicit: Boolean = false
    ) {
        val changedProperties = mutableSetOf<String>()
        if (appearance.background != value.background) changedProperties += "background"
        if (appearance.foreground != value.foreground) changedProperties += "foreground"
        if (appearance.border != value.border) changedProperties += "border"
        if (appearance.radius != value.radius) changedProperties += "radius"
        if (appearance.width != value.width) changedProperties += "width"
        if (appearance.height != value.height) changedProperties += "height"
        if (appearance.shadow != value.shadow) changedProperties += "shadow"
        if (appearance.glow != value.glow) changedProperties += "glow"
        if (appearance.animation != value.animation) changedProperties += "animation"
        if (appearance.font != value.font) changedProperties += "font"
        if (appearance.iconPack != value.iconPack) changedProperties += "iconPack"
        if (appearance.backgroundPack != value.backgroundPack) changedProperties += "backgroundPack"
        if (appearance.borderWidth != value.borderWidth) changedProperties += "borderWidth"
        if (appearance.textSize != value.textSize) changedProperties += "textSize"
        if (appearance.overlay != value.overlay) changedProperties += "overlay"
        if (appearance.artworkFit != value.artworkFit) changedProperties += "artworkFit"
        if (appearance.artworkPositionX != value.artworkPositionX) changedProperties += "artworkPositionX"
        if (appearance.artworkPositionY != value.artworkPositionY) changedProperties += "artworkPositionY"
        if (appearance.textAlignment != value.textAlignment) changedProperties += "textAlignment"
        if (appearance.textPositionY != value.textPositionY) changedProperties += "textPositionY"
        if (appearance.textPadding != value.textPadding) changedProperties += "textPadding"
        if (appearance.titleAlignment != value.titleAlignment) changedProperties += "titleAlignment"
        if (appearance.subtitleAlignment != value.subtitleAlignment) changedProperties += "subtitleAlignment"
        if (appearance.titleTextSize != value.titleTextSize) changedProperties += "titleTextSize"
        if (appearance.subtitleTextSize != value.subtitleTextSize) changedProperties += "subtitleTextSize"
        if (appearance.shadowColor != value.shadowColor) changedProperties += "shadowColor"
        if (appearance.glowColor != value.glowColor) changedProperties += "glowColor"
        if (appearance.borderStyle != value.borderStyle) changedProperties += "borderStyle"
        if (appearance.titlePositionY != value.titlePositionY) changedProperties += "titlePositionY"
        if (appearance.subtitlePositionY != value.subtitlePositionY) changedProperties += "subtitlePositionY"
        if (appearance.artworkZoom != value.artworkZoom) changedProperties += "artworkZoom"
        val radiusChanged = appearance.radius != value.radius
        val borderWidthChanged = appearance.borderWidth != value.borderWidth
        val overlayChanged = appearance.overlay != value.overlay
        appearance = value
        ThemeElementAppearancePrefs.set(
            context, themeId, elementId, value,
            explicitRadius = explicitRadius ?: if (radiusChanged) true else null,
            explicitBorderWidth = if (borderWidthChanged) true else null,
            explicitOverlay = explicitOverlay ?: if (overlayChanged) true else null,
            explicitProperties = if (forceExplicit) setOf(
                "background", "foreground", "border", "radius", "width", "height", "shadow", "glow",
                "animation", "font", "iconPack", "backgroundPack", "borderWidth", "textSize", "overlay", "artworkFit", "artworkPositionX", "artworkPositionY", "textAlignment", "textPositionY", "textPadding", "titleAlignment", "subtitleAlignment", "titleTextSize", "subtitleTextSize", "shadowColor", "glowColor", "borderStyle", "titlePositionY", "subtitlePositionY", "artworkZoom"
            ) else changedProperties
        )
    }
    @Composable
    fun inheritButton(property: String, label: String = "Tema ayarını kullan") {
        if (ThemeElementAppearancePrefs.isPropertyCustomized(context, themeId, elementId, property)) {
            FocusBox(Modifier.fillMaxWidth().height(28.dp), RoundedCornerShape(7.dp),
                onClick = {
                    ThemeElementAppearancePrefs.resetProperty(context, themeId, elementId, property)
                    appearance = ThemeElementAppearancePrefs.get(context, themeId, elementId, defaultRadius)
                }) {
                Text(label, color = Color(0xFFB9C8DA), fontSize = 9.sp)
            }
        }
    }

    @Composable
    fun step(label: String, value: Int, names: List<String>, change: (Int) -> Unit) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, color = Color(0xFFEAF1FA), fontSize = 11.sp)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FocusBox(Modifier.weight(1f).height(32.dp), RoundedCornerShape(7.dp),
                    onClick = { change((value - 1).coerceAtLeast(0)) }) { Text("−", color = Color.White) }
                Text(names.getOrElse(value) { names.last() }+"  ("+(value+1)+"/"+names.size+")", color = Color(0xFFEAF1FA), fontSize = 12.sp)
                FocusBox(Modifier.weight(1f).height(32.dp), RoundedCornerShape(7.dp),
                    onClick = { change((value + 1).coerceAtMost(names.lastIndex)) }) { Text("+", color = Color.White) }
            }
        }
    }

    var appearanceGroup by remember(elementId,themeId){mutableStateOf(0)}
    val appearanceGroups=listOf("Hazır tasarımlar","Renkler","Boyut ve köşeler","Çerçeve ve başlık","Görsel konumu","Gölge ve animasyon","Yazı, ikon ve arka plan")
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.fillMaxWidth(.92f).widthIn(max = 900.dp).heightIn(max = 820.dp)
                .clip(RoundedCornerShape(18.dp)).background(Color(0xF2111826), RoundedCornerShape(18.dp))
                .border(1.dp, Color(0x8875D8FF), RoundedCornerShape(18.dp))
                .padding(20.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("$title · Görünüm ayarları", color = Color.White, fontSize = 17.sp)
            Text("Alan: $elementLabel  •  Tema: $themeId", color = Color(0xFF91A6C0), fontSize = 10.sp)
            Text("Bu penceredeki değişiklikler yalnızca seçili öğeye uygulanır. Renk, boyut ve efektleri aşağıdaki önizlemeden takip edebilirsin.", color = Color(0xFFB9C8DA), fontSize = 10.sp)
            Text("CANLI ÖNİZLEME • DEĞİŞİKLİKLER ANINDA UYGULANIR", color = Color(0xFF75D8FF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            appearanceGroups.withIndex().toList().chunked(3).forEach{row->
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    row.forEach{(i,name)->FocusBox(Modifier.weight(1f).height(36.dp),RoundedCornerShape(8.dp),selected=appearanceGroup==i,onClick={appearanceGroup=i}){focused->Text(name,color=Color.White,fontSize=11.sp,maxLines=2)}}
                    repeat(3-row.size){Spacer(Modifier.weight(1f))}
                }
            }
            if(appearanceGroup==0){
            Text("HAZIR TASARIMLAR", color = Color(0xFF75D8FF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text("Tek dokunuşla görünüm uygula; ardından renk, boyut ve efektleri ayrıca değiştirebilirsin.",
                color = Color(0xFFB9C8DA), fontSize = 9.sp)
            stylePresets.chunked(3).forEach { presetRow ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    presetRow.forEach { (name, preset) ->
                        FocusBox(Modifier.weight(1f).height(54.dp), RoundedCornerShape(9.dp),
                            selected = appearance == preset,
                            onClick = {
                                if (name == "Tema uyumlu") {
                                    ThemeElementAppearancePrefs.reset(context, themeId, elementId)
                                    appearance = ThemeElementAppearance(radius = defaultRadius.coerceIn(0, 5))
                                } else update(preset, forceExplicit = true)
                            }) { focused ->
                            Column(Modifier.fillMaxSize().clip(RoundedCornerShape(9.dp))
                                .background(themeElementBackgroundBrush(preset, Color(preset.background), Color(0xFF75D8FF)))
                                .border(if (focused) 2.dp else 1.dp,
                                    if (focused) Color.White else Color(preset.border), RoundedCornerShape(9.dp))
                                .padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center) {
                                Text("✦", color = Color(preset.foreground), fontSize = 16.sp)
                                Text(name, color = Color(preset.foreground), fontSize = 8.sp,
                                    fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                        }
                    }
                    repeat(3 - presetRow.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            }
            val previewShape = RoundedCornerShape(listOf(0, 6, 12, 20, 28, 50)[appearance.radius.coerceIn(0, 5)].dp)
            val previewFont = themeElementFontFamily(appearance)
            val previewBorderBrush = when (appearance.borderStyle.coerceIn(0, 3)) {
                1 -> Brush.horizontalGradient(listOf(Color(appearance.border), Color(appearance.glowColor), Color(appearance.border)))
                2 -> Brush.linearGradient(listOf(Color(appearance.border).copy(alpha = .55f), Color.White.copy(alpha = .28f), Color(appearance.border).copy(alpha = .55f)))
                3 -> Brush.sweepGradient(listOf(Color(appearance.border), Color(appearance.glowColor), Color(appearance.shadowColor), Color(appearance.border)))
                else -> Brush.linearGradient(listOf(Color(appearance.border), Color(appearance.border)))
            }
            Box(Modifier.fillMaxWidth(.55f + appearance.width.coerceIn(0,4)*.11f).height(62.dp * (0.70f + appearance.height.coerceIn(0, 4) * 0.15f))
                .then(themeElementMotion(appearance))
                .then(if (appearance.shadow > 0) Modifier.shadow((appearance.shadow * 2).dp, previewShape, ambientColor = Color(appearance.shadowColor), spotColor = Color(appearance.shadowColor)) else Modifier)
                .then(if (appearance.glow > 0) Modifier.shadow((appearance.glow * 4).dp, previewShape, clip = false,
                    ambientColor = Color(appearance.glowColor).copy(alpha = .58f),
                    spotColor = Color(appearance.glowColor).copy(alpha = .72f)) else Modifier)
                .clip(previewShape)
                .background(themeElementBackgroundBrush(appearance, Color(appearance.background), Color(0xFF75D8FF)), previewShape)
                .border(appearance.borderWidth.coerceIn(0, 4).dp, previewBorderBrush, previewShape)
                .padding(10.dp), contentAlignment = Alignment.Center) {
                if (previewModel != null) {
                    AsyncImage(
                        model = previewModel,
                        contentDescription = title,
                        modifier = Modifier.fillMaxSize().graphicsLayer { val zoom = 0.8f + appearance.artworkZoom.coerceIn(0, 4) * 0.1f; scaleX = zoom; scaleY = zoom },
                        alignment = androidx.compose.ui.BiasAlignment(
                            (appearance.artworkPositionX.coerceIn(0, 4) - 2) * 0.5f,
                            (appearance.artworkPositionY.coerceIn(0, 4) - 2) * 0.5f
                        ),
                        contentScale = when (appearance.artworkFit) {
                            2 -> androidx.compose.ui.layout.ContentScale.Fit
                            3 -> androidx.compose.ui.layout.ContentScale.FillBounds
                            else -> androidx.compose.ui.layout.ContentScale.Crop
                        }
                    )
                }
                if (appearance.overlay > 0) {
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = listOf(0f, .10f, .18f, .28f, .40f)[appearance.overlay.coerceIn(0, 4)])))
                }
                if (!ThemeElementAppearancePrefs.isPropertyCustomized(context, themeId, elementId, "overlay")) {
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .72f)))))
                }
                Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = when (appearance.textPositionY.coerceIn(0, 2)) {
                        0 -> Alignment.TopStart
                        1 -> Alignment.CenterStart
                        else -> Alignment.BottomStart
                    }
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(listOf(3, 5, 7, 9, 12)[appearance.textPadding.coerceIn(0, 4)].dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = when (appearance.textAlignment.coerceIn(0, 2)) {
                            1 -> Arrangement.Center
                            2 -> Arrangement.End
                            else -> Arrangement.Start
                        }
                    ) {
                        if (previewModel == null) Text("✦", color = themeElementIconTint(appearance, Color(appearance.foreground), Color(0xFF75D8FF)), fontSize = 18.sp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(title, color = Color(appearance.foreground),
                                fontSize = listOf(7, 8, 9, 10, 11)[(if (ThemeElementAppearancePrefs.isPropertyCustomized(context, themeId, elementId, "titleTextSize")) appearance.titleTextSize else appearance.textSize).coerceIn(0, 4)].sp,
                                fontFamily = previewFont, maxLines = 1, modifier = Modifier.fillMaxWidth().offset(y = ((appearance.titlePositionY.coerceIn(0, 4) - 2) * 3).dp),
                                textAlign = when ((if (ThemeElementAppearancePrefs.isPropertyCustomized(context, themeId, elementId, "titleAlignment")) appearance.titleAlignment else appearance.textAlignment).coerceIn(0, 2)) { 1 -> androidx.compose.ui.text.style.TextAlign.Center; 2 -> androidx.compose.ui.text.style.TextAlign.End; else -> androidx.compose.ui.text.style.TextAlign.Start })
                            Text("Alt başlık", color = Color(appearance.foreground).copy(alpha = .78f),
                                fontSize = listOf(6, 7, 8, 9, 10)[(if (ThemeElementAppearancePrefs.isPropertyCustomized(context, themeId, elementId, "subtitleTextSize")) appearance.subtitleTextSize else appearance.textSize).coerceIn(0, 4)].sp,
                                fontFamily = previewFont, maxLines = 1, modifier = Modifier.fillMaxWidth().offset(y = ((appearance.subtitlePositionY.coerceIn(0, 4) - 2) * 3).dp),
                                textAlign = when ((if (ThemeElementAppearancePrefs.isPropertyCustomized(context, themeId, elementId, "subtitleAlignment")) appearance.subtitleAlignment else appearance.textAlignment).coerceIn(0, 2)) { 1 -> androidx.compose.ui.text.style.TextAlign.Center; 2 -> androidx.compose.ui.text.style.TextAlign.End; else -> androidx.compose.ui.text.style.TextAlign.Start })
                        }
                    }
                }
            }
            @Composable fun colorOptions(label: String, selected: Int, change: (Int) -> Unit) {
                val selectedIndex = palette.indexOf(selected)
                val selectedName = paletteNames.getOrElse(selectedIndex) { "Özel renk" }
                Text("$label  •  Seçili: $selectedName  (#${selected.toUInt().toString(16).uppercase().takeLast(6)})",
                    color = Color(0xFFEAF1FA), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                palette.withIndex().toList().chunked(5).forEach { rowColors ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowColors.forEach { (index, color) ->
                            FocusBox(Modifier.weight(1f).height(58.dp), RoundedCornerShape(8.dp),
                                selected = selected == color, onClick = { change(color) }) { focused ->
                                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center) {
                                    Box(Modifier.fillMaxWidth(.82f).height(24.dp)
                                        .background(Color(color), RoundedCornerShape(6.dp))
                                        .border(if (selected == color || focused) 2.dp else 1.dp,
                                            if (selected == color || focused) Color.White else Color.White.copy(alpha = .35f),
                                            RoundedCornerShape(6.dp)))
                                    Text(paletteNames[index], color = Color.White, fontSize = 10.sp,
                                        fontWeight = if (selected == color) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1)
                                }
                            }
                        }
                        repeat(5 - rowColors.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            if(appearanceGroup==1){
            Text("RENKLER", color = Color(0xFF75D8FF), fontSize = 10.sp)
            colorOptions("Arka plan rengi", appearance.background) { update(appearance.copy(background = it)) }
            inheritButton("background")
            colorOptions("Yazı / ikon rengi", appearance.foreground) { update(appearance.copy(foreground = it)) }
            inheritButton("foreground")
            colorOptions("Çerçeve rengi", appearance.border) { update(appearance.copy(border = it)) }
            inheritButton("border")
            if (isContentCard) {
                colorOptions("Gölge rengi", appearance.shadowColor) { update(appearance.copy(shadowColor = it)) }
                inheritButton("shadowColor")
                colorOptions("Işıma rengi", appearance.glowColor) { update(appearance.copy(glowColor = it)) }
                inheritButton("glowColor")
            }
            }
            if(appearanceGroup==2){
            Text("BOYUT VE ŞEKİL", color = Color(0xFF75D8FF), fontSize = 10.sp)
            step("Köşe / şekil", appearance.radius, listOf("Keskin", "Az yuvarlak", "Yuvarlak", "Oval", "Hap", "Tam yuvarlak")) { update(appearance.copy(radius = it)) }
            if (elementId.startsWith("shelf.")) {
                FocusBox(Modifier.fillMaxWidth().height(30.dp), RoundedCornerShape(7.dp),
                    onClick = { update(appearance.copy(radius = defaultRadius.coerceIn(0, 5)), explicitRadius = false) }) {
                    Text("Genel raf köşe ayarını kullan", color = Color(0xFFB9C8DA), fontSize = 9.sp)
                }
            }
            step("Genişlik", appearance.width, listOf("Çok dar", "Dar", "Normal", "Geniş", "Çok geniş")) { update(appearance.copy(width = it)) }
            inheritButton("width")
            step("Yükseklik", appearance.height, listOf("Çok kısa", "Kısa", "Normal", "Uzun", "Çok uzun")) { update(appearance.copy(height = it)) }
            inheritButton("height")
            }
            if(appearanceGroup==3){
            Text("ÇERÇEVE VE YAZI", color = Color(0xFF75D8FF), fontSize = 10.sp)
            step("Çerçeve kalınlığı", appearance.borderWidth, listOf("Kapalı", "İnce", "Normal", "Kalın", "Çok kalın")) { update(appearance.copy(borderWidth = it)) }
            inheritButton("borderWidth")
            if (isContentCard) {
                step("Çerçeve stili", appearance.borderStyle, listOf("Düz", "Renk geçişli", "Cam", "Işıltılı")) { update(appearance.copy(borderStyle = it)) }
                inheritButton("borderStyle")
            }
            step("Yazı boyutu", appearance.textSize, listOf("Çok küçük", "Küçük", "Normal", "Büyük", "Çok büyük")) { update(appearance.copy(textSize = it)) }
            inheritButton("textSize")
            step("Yazı hizası", appearance.textAlignment, listOf("Sola", "Ortala", "Sağa")) { update(appearance.copy(textAlignment = it)) }
            inheritButton("textAlignment")
            if (isContentCard) {
            step("Başlık hizası", appearance.titleAlignment, listOf("Sola", "Ortala", "Sağa")) { update(appearance.copy(titleAlignment = it)) }
            inheritButton("titleAlignment")
            step("Alt başlık hizası", appearance.subtitleAlignment, listOf("Sola", "Ortala", "Sağa")) { update(appearance.copy(subtitleAlignment = it)) }
            inheritButton("subtitleAlignment")
            step("Başlık boyutu", appearance.titleTextSize, listOf("Çok küçük", "Küçük", "Normal", "Büyük", "Çok büyük")) { update(appearance.copy(titleTextSize = it)) }
            inheritButton("titleTextSize")
            step("Başlık dikey konumu", appearance.titlePositionY, listOf("Daha yukarı", "Yukarı", "Normal", "Aşağı", "Daha aşağı")) { update(appearance.copy(titlePositionY = it)) }
            inheritButton("titlePositionY")
            step("Alt başlık boyutu", appearance.subtitleTextSize, listOf("Çok küçük", "Küçük", "Normal", "Büyük", "Çok büyük")) { update(appearance.copy(subtitleTextSize = it)) }
            inheritButton("subtitleTextSize")
            step("Alt başlık dikey konumu", appearance.subtitlePositionY, listOf("Daha yukarı", "Yukarı", "Normal", "Aşağı", "Daha aşağı")) { update(appearance.copy(subtitlePositionY = it)) }
            inheritButton("subtitlePositionY")
            }
            step("Yazı bloğu dikey konumu", appearance.textPositionY, listOf("Üst", "Orta", "Alt")) { update(appearance.copy(textPositionY = it)) }
            inheritButton("textPositionY")
            step("Yazı kenar boşluğu", appearance.textPadding, listOf("Çok dar", "Dar", "Normal", "Geniş", "Çok geniş")) { update(appearance.copy(textPadding = it)) }
            inheritButton("textPadding")
            step("Kapak karartma", appearance.overlay, listOf("Yok", "Çok hafif", "Hafif", "Orta", "Sinematik")) { update(appearance.copy(overlay = it)) }
            step("Afiş görsel yerleşimi", appearance.artworkFit, listOf("Otomatik", "Kırp / kapla", "Tamamını sığdır", "Esnet")) { update(appearance.copy(artworkFit = it)) }
            inheritButton("artworkFit")
            }
            if(appearanceGroup==4){
            Text("GÖRSEL KONUMLANDIRMA", color = Color(0xFF75D8FF), fontSize = 10.sp)
            step("Yatay konum", appearance.artworkPositionX, listOf("En sol", "Sol", "Orta", "Sağ", "En sağ")) { update(appearance.copy(artworkPositionX = it)) }
            inheritButton("artworkPositionX")
            step("Dikey konum", appearance.artworkPositionY, listOf("En üst", "Üst", "Orta", "Alt", "En alt")) { update(appearance.copy(artworkPositionY = it)) }
            if (isContentCard) {
                step("Görsel yakınlaştırma", appearance.artworkZoom, listOf("Uzaklaştır", "Biraz uzak", "Normal", "Yakınlaştır", "Daha yakın")) { update(appearance.copy(artworkZoom = it)) }
                inheritButton("artworkZoom")
            }
            inheritButton("artworkPositionY")
            if (elementId.startsWith("shelf.")) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    FocusBox(Modifier.weight(1f).height(30.dp), RoundedCornerShape(7.dp),
                        onClick = { update(appearance.copy(overlay = 0), explicitOverlay = false) }) {
                        Text("Raf ayarını kullan", color = Color(0xFFB9C8DA), fontSize = 8.sp)
                    }
                    FocusBox(Modifier.weight(1f).height(30.dp), RoundedCornerShape(7.dp),
                        onClick = { update(appearance.copy(overlay = 0), explicitOverlay = true) }) {
                        Text("Bu kartta karartma yok", color = Color(0xFFB9C8DA), fontSize = 8.sp)
                    }
                }
            }
            }
            if(appearanceGroup==5){
            Text("DERİNLİK VE HAREKET", color = Color(0xFF75D8FF), fontSize = 10.sp)
            step("Gölge", appearance.shadow, listOf("Kapalı", "Hafif", "Orta", "Belirgin")) { update(appearance.copy(shadow = it)) }
            inheritButton("shadow")
            step("Işıma", appearance.glow, listOf("Kapalı", "Hafif", "Orta", "Güçlü")) { update(appearance.copy(glow = it)) }
            inheritButton("glow")
            step("Animasyon", appearance.animation, animations) { update(appearance.copy(animation = it)) }
            inheritButton("animation")
            }
            if(appearanceGroup==6){
            Text("YAZI VE HAZIR PAKETLER", color = Color(0xFF75D8FF), fontSize = 10.sp)
            Text("YAZI TİPİ ÖNİZLEMELERİ", color = Color(0xFFB9C8DA), fontSize = 9.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                fonts.forEachIndexed { index, name ->
                    FocusBox(Modifier.weight(1f).height(58.dp), RoundedCornerShape(8.dp),
                        selected = appearance.font == index, onClick = { update(appearance.copy(font = index)) }) { focused ->
                        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center) {
                            Text("Aa", color = if (focused) Color.White else Color(0xFFB9C8DA),
                                fontSize = 15.sp, fontFamily = themeElementFontFamily(appearance.copy(font = index)))
                            Text(name, color = Color.White, fontSize = 8.sp, maxLines = 1)
                        }
                    }
                }
            }
            Text("HAZIR İKON PAKETLERİ", color = Color(0xFFB9C8DA), fontSize = 9.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("●", "✦", "◆", "◉", "◈", "✧").forEachIndexed { index, glyph ->
                    FocusBox(Modifier.weight(1f).height(58.dp), RoundedCornerShape(8.dp),
                        selected = appearance.iconPack == index, onClick = { update(appearance.copy(iconPack = index)) }) { focused ->
                        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center) {
                            Text(glyph, color = themeElementIconTint(appearance.copy(iconPack = index),
                                if (focused) Color.White else Color(0xFFB9C8DA), Color(0xFF75D8FF)), fontSize = 17.sp)
                            Text(icons[index], color = Color.White, fontSize = 9.sp, maxLines = 2)
                        }
                    }
                }
            }
            Text("HAZIR ARKA PLANLAR", color = Color(0xFFB9C8DA), fontSize = 9.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                backgrounds.forEachIndexed { index, name ->
                    val sample = when (index) {
                        1 -> Brush.linearGradient(listOf(Color(0xFF527A9D), Color(0x6675D8FF), Color(0xFF17283C)))
                        2 -> Brush.linearGradient(listOf(Color(0xFF4B3C8A), Color(0xFF167C91), Color(0xFF15213B)))
                        3 -> Brush.linearGradient(listOf(Color(0xFF202630), Color(0xFF10151D)))
                        4 -> Brush.linearGradient(listOf(Color(0xFFFFC66D), Color(0xFF9C4D84), Color(0xFF244E8A)))
                        else -> Brush.linearGradient(listOf(Color(0xFF102F4D), Color(0xFF286C75), Color(0xFF382A69)))
                    }
                    FocusBox(Modifier.weight(1f).height(58.dp), RoundedCornerShape(8.dp),
                        selected = appearance.backgroundPack == index, onClick = { update(appearance.copy(backgroundPack = index)) }) { focused ->
                        Column(Modifier.fillMaxSize().padding(3.dp), horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center) {
                            Box(Modifier.fillMaxWidth().height(23.dp).clip(RoundedCornerShape(4.dp))
                                .background(sample).border(if (focused) 1.5.dp else .5.dp, Color.White.copy(alpha = .65f), RoundedCornerShape(4.dp)))
                            Text(name, color = Color.White, fontSize = 9.sp, maxLines = 2)
                        }
                    }
                }
            }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FocusBox(Modifier.weight(1f).height(38.dp), RoundedCornerShape(8.dp),
                    onClick = { ThemeElementAppearancePrefs.reset(context, themeId, elementId); appearance = ThemeElementAppearance(radius = defaultRadius.coerceIn(0, 5)) }) {
                    Text("Varsayılana dön", color = Color(0xFFB9C8DA), fontSize = 10.sp)
                }
                FocusBox(Modifier.weight(1f).height(38.dp), RoundedCornerShape(8.dp), onClick = onDismiss) {
                    Text("Tamam", color = Color.White, fontSize = 10.sp)
                }
            }
        }
    }
}
