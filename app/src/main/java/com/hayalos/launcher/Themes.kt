package com.hayalos.launcher

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Her tema yalnızca renk değil; şekil, yüzey, saat ve dock biçimi de değiştirir. */
data class AppTheme(
    val id: String,
    val title: String,
    val tagline: String,
    val hues: Hues,
    val panelFill: Color,
    val border1: Color,
    val border2: Color,
    val corner: Dp,
    val cut: Boolean,
    val clockWeight: FontWeight,
    val dockPill: Boolean,
    val light: Boolean = false,
    val tile: Int = 0,
    val dockStyle: Int = 0
) {
    fun shape(extra: Dp = 0.dp): Shape = if (cut) CutCornerShape(corner + extra) else RoundedCornerShape(corner + extra)
}

// Yedi tema aynı ana ekran yapısını kullanır; yalnızca renk paleti değişir.
 // İlk yedi kimlik korunarak eski tercihlerin sırası mümkün olduğunca korunur.
val Themes = listOf(
    AppTheme("midnight", "RENKLİ", "Varsayılan renkli palet", Hues("Renkli", Color(0xFFFFC36B), Color(0xFFB66A37), Color(0xFFFFE0A0)), Color(0xCC151D2B), Color(0x66FFC36B), Color(0x33B66A37), 16.dp, false, FontWeight.Bold, false, light = false, tile = 2, dockStyle = 2),
    AppTheme("aurora", "MONOKROM", "Grafit ve gümüş tonları", Hues("Kobalt", Color(0xFF1769B5), Color(0xFF0B315A), Color(0xFF8CCBFA)), Color(0xCC151D2B), Color(0x661769B5), Color(0x330B315A), 16.dp, false, FontWeight.Bold, false, light = false, tile = 2, dockStyle = 2),
    AppTheme("ember", "OKYANUS MAVİSİ", "Derin mavi ve açık okyanus tonları", Hues("Lacivert", Color(0xFF3157A5), Color(0xFF182D5A), Color(0xFFA9BDF4)), Color(0xCC151D2B), Color(0x663157A5), Color(0x33182D5A), 16.dp, false, FontWeight.Bold, false, light = false, tile = 2, dockStyle = 2),
    AppTheme("mosaic-ruby", "KRALİYET MORU", "Asil mor ve lavanta tonları", Hues("Mor", Color(0xFF7434B5), Color(0xFF3D1C63), Color(0xFFC99AF2)), Color(0xCC151D2B), Color(0x667434B5), Color(0x333D1C63), 16.dp, false, FontWeight.Bold, false, light = false, tile = 2, dockStyle = 2),
    AppTheme("mosaic-violet", "ZÜMRÜT YEŞİLİ", "Canlı zümrüt ve koyu yeşil tonları", Hues("Yeşil", Color(0xFF078B78), Color(0xFF06483F), Color(0xFF8FE3D3)), Color(0xCC151D2B), Color(0x66078B78), Color(0x3306483F), 16.dp, false, FontWeight.Bold, false, light = false, tile = 2, dockStyle = 2),
    AppTheme("horizon", "BORDO", "Derin bordo ve yakut tonları", Hues("Kızıl", Color(0xFFB71936), Color(0xFF651020), Color(0xFFF19AAA)), Color(0xCC151D2B), Color(0x66B71936), Color(0x33651020), 16.dp, false, FontWeight.Bold, false, light = false, tile = 2, dockStyle = 2),
    AppTheme("atlas", "TURKUAZ", "Turkuaz ve deniz camı tonları", Hues("Deniz", Color(0xFF267C9B), Color(0xFF123F52), Color(0xFF9AD7E8)), Color(0xCC151D2B), Color(0x66267C9B), Color(0x33123F52), 16.dp, false, FontWeight.Bold, false, light = false, tile = 2, dockStyle = 2),
    AppTheme("glass-label", "CAM ETİKET", "Ana tema görünümü ve cam efektli kategori etiketleri", Hues("Renkli", Color(0xFFFFC36B), Color(0xFFB66A37), Color(0xFFFFE0A0)), Color(0xCC151D2B), Color(0x66FFC36B), Color(0x33B66A37), 16.dp, false, FontWeight.Bold, false, light = false, tile = 2, dockStyle = 2),
    AppTheme("orbit", "ORBIT", "Uzay atmosferli sinematik merkez arayüzü", Hues("Nebula", Color(0xFFC99BFF), Color(0xFF45CFC5), Color(0xFFFF91D7)), Color(0xCC101020), Color(0x66C99BFF), Color(0x3345CFC5), 24.dp, false, FontWeight.Medium, true, light = false, tile = 2, dockStyle = 2),
    AppTheme("minimal-white", "MİNİMAL BEYAZ", "Kırık beyaz, taş grisi ve yumuşak füme tonlarında sade arayüz", Hues("Taş", Color(0xFF65788C), Color(0xFFB9C3CE), Color(0xFF344252)), Color(0xFFF7F8FA), Color(0x1F65788C), Color(0x1465788C), 18.dp, false, FontWeight.Medium, false, light = true, tile = 1, dockStyle = 1),
    AppTheme("aether-glass", "AETHER GLASS", "Kozmik mavi, buzlu cam ve Dünya ufku", Hues("Aether", Color(0xFF36BFFF), Color(0xFF063B79), Color(0xFFB8E8FF)), Color(0xCC071D3A), Color(0xAA35BFFF), Color(0x663B8DDB), 22.dp, false, FontWeight.Medium, true, light = false, tile = 2, dockStyle = 2),
    AppTheme("noir-luxe", "NOIR LUXE", "Siyah ve altın şehir gecesi", Hues("Noir", Color(0xFFFFD477), Color(0xFF3B2810), Color(0xFFFFE8AD)), Color(0xE6100D09), Color(0xAAE5B85C), Color(0x66A87828), 18.dp, false, FontWeight.Medium, true, light = false, tile = 2, dockStyle = 2),
    AppTheme("blank-studio", "BOŞ STÜDYO", "Sıfırdan kendi ana ekranını tasarla", Hues("Studio", Color(0xFF7B65FF), Color(0xFF182C4A), Color(0xFF8DE1FF)), Color(0xFF080D17), Color(0x887B65FF), Color(0x448DE1FF), 18.dp, false, FontWeight.Medium, false, light = false, tile = 2, dockStyle = 2)
)

val HayalMainDockPalette = listOf(
    Color(0xFFE32636), Color(0xFFB71936), Color(0xFF1769B5), Color(0xFF3157A5),
    Color(0xFF078B78), Color(0xFF174A91), Color(0xFF7434B5), Color(0xFFB58A28),
    Color(0xFF267C9B), Color(0xFF8A315B)
)

val LocalTheme = compositionLocalOf { Themes[0] }
val LocalGlass = compositionLocalOf { 1f }
val LocalFocusGrow = compositionLocalOf { 1.05f }
val LocalBrandName = compositionLocalOf { "HAYALOS" }
val LocalBrandMark = compositionLocalOf { "H" }
val LocalBrandTagline = compositionLocalOf { "BEYOND THE SCREEN" }

/** Cam Etiket, ana temanın tüm temel yüzey ve renk davranışını aynen kullanır. */
fun AppTheme.isBaseVisualTheme(): Boolean = id == "midnight" || id == "glass-label"

/** Temaya ait cam yüzey. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    title: String? = null,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    titleAction: (@Composable () -> Unit)? = null,
    pad: Dp = 11.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val baseTheme = LocalTheme.current
    val isTvOs = baseTheme.id == "tvos26"
    val context = LocalContext.current
    val widgetKey = widgetKeyForPanelTitle(title)
    val displayTitle = widgetKey?.let { key ->
        WidgetLayoutState.title(key).ifBlank { title.orEmpty() }
    } ?: title.orEmpty()
    val accentIndex = widgetKey?.let { WidgetLayoutState.accent(it) } ?: -1
    val shapeIndex = widgetKey?.let { WidgetLayoutState.shapes[it] ?: 0 } ?: 0
    val corner = when (shapeIndex) { 1 -> 16.dp; 2 -> 30.dp; 3 -> 6.dp; else -> 18.dp }
    val palette = if (baseTheme.isBaseVisualTheme() && accentIndex >= 0) Palettes[accentIndex.coerceIn(0, Palettes.lastIndex)] else null
    val chosenAlpha = if (widgetKey != null) WidgetLayoutState.alpha(widgetKey) else baseTheme.panelFill.alpha.coerceIn(0f, 1f)
    val panelTheme = when {
        palette != null -> baseTheme.copy(
            hues = palette,
            panelFill = palette.a.copy(alpha = chosenAlpha),
            border1 = palette.a.copy(alpha = 0f),
            border2 = palette.b.copy(alpha = 0f),
            corner = corner,
            cut = shapeIndex == 1
        )
        isTvOs -> baseTheme.copy(
            panelFill = Color(0x553B4B62).copy(alpha = chosenAlpha),
            border1 = Color(0x77FFFFFF).copy(alpha = chosenAlpha),
            border2 = Color(0x448CCBFF).copy(alpha = chosenAlpha),
            corner = corner,
            cut = shapeIndex == 1
        )
        else -> baseTheme.copy(
            panelFill = baseTheme.panelFill.copy(alpha = chosenAlpha),
            border1 = baseTheme.border1.copy(alpha = 0f),
            border2 = baseTheme.border2.copy(alpha = 0f),
            corner = corner,
            cut = shapeIndex == 1
        )
    }
    var editing by remember(widgetKey, baseTheme.id) { mutableStateOf(false) }
    val panelAppearanceId = "panel.${title?.hashCode() ?: 0}"
    var showPanelAppearance by remember(panelAppearanceId, baseTheme.id) { mutableStateOf(false) }
    val panelAppearance = ThemeElementAppearancePrefs.get(context, baseTheme.id, panelAppearanceId, defaultRadius = 2)
    // Kart, bir üst widget tarafından zaten yönetiliyorsa ikinci bir düzenleme katmanı ekleme.
    val hasOuterEditor = LocalWidgetEditorHost.current != null
    val screen = LocalConfiguration.current
    val sizedModifier = if (widgetKey != null) modifier
        .then(if (WidgetLayoutState.customWidths[widgetKey] == true) {
            val maxWidth = (screen.screenWidthDp - 28).coerceAtLeast(120).coerceAtMost(640)
            Modifier.requiredWidth(WidgetLayoutState.width(widgetKey).coerceAtMost(maxWidth).dp)
        } else Modifier)
        .then(if (WidgetLayoutState.customHeights[widgetKey] == true) {
            val maxHeight = (screen.screenHeightDp - 180).coerceAtLeast(72).coerceAtMost(360)
            Modifier.requiredHeight(WidgetLayoutState.height(widgetKey).coerceAtMost(maxHeight).dp)
        } else Modifier)
        else modifier
    val panelInputModifier = when {
        widgetKey != null && !hasOuterEditor -> sizedModifier.combinedClickable(onClick = {}, onLongClick = { editing = true })
        widgetKey == null -> sizedModifier.combinedClickable(onClick = {}, onLongClick = { showPanelAppearance = true })
        else -> sizedModifier
    }
    CompositionLocalProvider(LocalTheme provides panelTheme) {
        val cardModifier = run {
            val surfaceShape = if (panelAppearance.radius != 2) RoundedCornerShape((panelAppearance.radius.coerceIn(0, 5) * 4).dp) else panelTheme.shape()
            val surfaceAlpha = chosenAlpha.coerceIn(0f, 1f)
            val defaultBrush = Brush.linearGradient(
                listOf(
                    themeColor(Color(0xAA34465F), panelTheme).copy(alpha = surfaceAlpha),
                    themeColor(Color(0x66202B3D), panelTheme).copy(alpha = surfaceAlpha),
                    themeColor(Color(0x553D5270), panelTheme).copy(alpha = surfaceAlpha)
                )
            )
            val panelBase = if (panelAppearance.background != 0x332A3548) Color(panelAppearance.background) else panelTheme.panelFill
            val panelBrush = when {
                panelAppearance.backgroundPack > 0 -> themeElementBackgroundBrush(panelAppearance, panelBase, panelTheme.hues.a)
                panelAppearance.background != 0x332A3548 -> Brush.linearGradient(listOf(panelBase, panelBase.copy(alpha = .82f)))
                else -> defaultBrush
            }
            val panelBorderBrush = if (panelAppearance.border != 0x667E9AB8) {
                Brush.linearGradient(listOf(Color(panelAppearance.border), Color(panelAppearance.border)))
            } else Brush.linearGradient(
                listOf(
                    panelTheme.hues.a.copy(alpha = 0.48f * surfaceAlpha),
                    themeColor(Color.White.copy(alpha = 0.16f), panelTheme).copy(alpha = surfaceAlpha),
                    panelTheme.hues.b.copy(alpha = 0.32f * surfaceAlpha)
                )
            )
            panelInputModifier.then(themeElementMotion(panelAppearance)).then(themeElementSizeScale(panelAppearance)).clip(surfaceShape)
                .background(panelBrush, surfaceShape)
                .border(1.dp, panelBorderBrush, surfaceShape)
        }
        Column(cardModifier.padding(pad)) {
            if (title != null) {
                Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(displayTitle,
                        color = if (panelAppearance.foreground != 0xFFFFFFFF.toInt()) Color(panelAppearance.foreground) else if (baseTheme.isBaseVisualTheme()) Ink.text else panelTheme.hues.a,
                        fontSize = 12.sp, fontFamily = themeElementFontFamily(panelAppearance),
                        fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1)
                    if (actionText != null && onAction != null) {
                        FocusBox(Modifier, RoundedCornerShape(10.dp), onClick = onAction) { focused ->
                            Text(actionText + " →", color = if (focused) Ink.text else panelTheme.hues.a, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp), maxLines = 1)
                        }
                    }
                    titleAction?.invoke()
                }
            }
            content()
        }
    }
    if (editing && widgetKey != null) {
        LocalUiCtx.current?.let { ui -> WidgetEditDialog(widgetKey, ui, context, baseTheme.id) { editing = false } }
    }
    if (showPanelAppearance && widgetKey == null) ThemeElementAppearanceDialog(
        themeId = baseTheme.id,
        elementId = panelAppearanceId,
        title = title ?: "Panel",
        onDismiss = { showPanelAppearance = false },
        defaultRadius = 2
    )
}

private fun widgetKeyForPanelTitle(title: String?): String? {
    val value = title.orEmpty().lowercase()
    return when {
        "namaz" in value -> "prayer"
        "kur'an" in value || "kuran" in value -> "quran"
        "haber" in value -> "news"
        "spor" in value || "futbol" in value -> "sports"
        "döviz" in value || "piyasa" in value -> "exchange"
        "takvim" in value || "calendar" in value -> "calendar"
        "dünya saati" in value -> "world"
        "analog" in value -> "analog"
        "bugün" in value || "günün" in value || "saat" in value || "clock" in value -> "clock"
        "hava" in value -> "weather"
        "not" in value -> "notes"
        "zamanlayıcı" in value || "timer" in value -> "timer"
        "favori" in value -> "favorites"
        "son uygulama" in value -> "recent"
        "kaldığın yerden" in value || "devam et" in value -> "continue"
        "şu an çalıyor" in value || "oynatılıyor" in value || "medya" in value -> "media"
        "hızlı erişim" in value -> "quick"
        "hızlı uygulamalar" in value || "uygulama akışı" in value || "uygulama kart" in value || "uygulamaların" in value || value == "uygulamalar" -> "appcards"
        "sistem" in value -> "system"
        else -> null
    }
}

// ───────────────────────── Logo ─────────────────────────
@Composable
fun HLogo(size: Dp, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(id = R.drawable.ic_hayalos),
        contentDescription = "HayalOS",
        modifier = modifier.size(size)
    )
}

// ───────────────────────── Gezegen çizimi ─────────────────────────
private fun DrawScope.planet(cx: Float, cy: Float, r: Float, c1: Color, c2: Color, ring: Boolean) {
    drawCircle(Brush.radialGradient(listOf(c1.copy(alpha = 0.35f), Color.Transparent), Offset(cx, cy), r * 1.6f), r * 1.6f, Offset(cx, cy))
    drawCircle(Brush.radialGradient(listOf(c1, c2, Color(0xFF05060F)), Offset(cx - r * 0.35f, cy - r * 0.35f), r * 1.5f), r, Offset(cx, cy))
    drawCircle(Color.White.copy(alpha = 0.35f), r, Offset(cx, cy), style = Stroke(r * 0.015f))
    if (ring) {
        rotate(-18f, Offset(cx, cy)) {
            drawOval(c1.copy(alpha = 0.85f), Offset(cx - r * 1.7f, cy - r * 0.34f), Size(r * 3.4f, r * 0.68f), style = Stroke(r * 0.05f))
            drawOval(c2.copy(alpha = 0.5f), Offset(cx - r * 1.45f, cy - r * 0.27f), Size(r * 2.9f, r * 0.54f), style = Stroke(r * 0.03f))
        }
    }
}

private val starField: List<FloatArray> by lazy {
    val r = kotlin.random.Random(11)
    List(140) { floatArrayOf(r.nextFloat(), r.nextFloat(), 0.5f + r.nextFloat() * 1.7f, r.nextFloat() * 6.28f) }
}

private fun DrawScope.stars(t: Float, alpha: Float, tint: Color = Color.White) {
    starField.forEach { s ->
        val tw = 0.5f + 0.5f * sin(t * 3f + s[3])
        drawCircle(tint.copy(alpha = alpha * (0.25f + 0.75f * tw)), s[2] * 0.9f, Offset(s[0] * size.width, s[1] * size.height))
    }
}

private fun DrawScope.blob(c: Color, cx: Float, cy: Float, r: Float, a: Float) {
    drawCircle(Brush.radialGradient(listOf(c.copy(alpha = a), Color.Transparent), Offset(cx, cy), r), r, Offset(cx, cy))
}

/** Tema değişiminde odak ve ana ekran ağacını yeniden kurmadan arka planı yumuşakça geçir. */
@Composable
fun ThemeBackground(theme: AppTheme, animate: Boolean, motionSpeed: Int = 1) {
    Crossfade(targetState = theme.id, animationSpec = tween(durationMillis = 420), label = "themeBackground") { targetId ->
        val targetTheme = remember(targetId) { Themes.firstOrNull { it.id == targetId } ?: theme }
        ThemeBackgroundCanvas(targetTheme, animate, motionSpeed)
    }
}

/** Temaya özel canlı arka plan çizimi. */
@Composable
private fun ThemeBackgroundCanvas(theme: AppTheme, animate: Boolean, motionSpeed: Int) {
    val transition = rememberInfiniteTransition(label = "tvThemeGlow")
    val animated = if (animate) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(intArrayOf(110000, 70000, 42000)[motionSpeed.coerceIn(0, 2)], easing = LinearEasing)),
            label = "tvThemeDrift"
        )
    } else null
    val t = animated?.value ?: 0.8f
    val background = tvThemeBackground(theme.id)
    Canvas(Modifier.fillMaxSize()) {
        drawRect(if (theme.isBaseVisualTheme()) background.base else themeColor(background.base, theme))
        background.glows.forEachIndexed { index, glow ->
            val drift = if (animate) sin(t + index * 1.7f) * 0.018f else 0f
            val center = Offset(size.width * (glow.x + drift), size.height * glow.y)
            val radius = size.width * glow.radius
            drawCircle(
                Brush.radialGradient(
                    colors = listOf(
                        (if (theme.isBaseVisualTheme()) glow.color else themeColor(glow.color, theme)).copy(alpha = 0.38f),
                        (if (theme.isBaseVisualTheme()) glow.color else themeColor(glow.color, theme)).copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )
        }
        drawRect(
            Brush.verticalGradient(
                colors = listOf(Color.Transparent, if (theme.light) themeColor(Color(0x223A5068), theme) else themeColor(Color(0xB804070D), theme)),
                startY = size.height * 0.52f,
                endY = size.height
            )
        )
    }
}

/** Hero banner: gezegen sahnesi + marka yazısı. */
@Composable
fun HeroBanner(title: String, subtitle: String, cta: String, onCta: () -> Unit, modifier: Modifier = Modifier) {
    val t = LocalTheme.current
    val h = t.hues
    val shape = t.shape()
    Box(modifier.clip(shape).border(1.dp, Brush.linearGradient(listOf(t.border1, t.border2)), shape)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val hh = size.height
            drawRect(Brush.linearGradient(listOf(themeColor(Color(0xFF06081A), t), themeColor(Color(0xFF14123A), t), themeColor(Color(0xFF0A1F4A), t))))
            blob(h.b, w * 0.2f, hh * 0.7f, w * 0.5f, 0.35f)
            stars(1.2f, 0.9f)
            planet(w * 0.86f, hh * 0.88f, hh * 0.62f, h.a, h.b, true)
        }
        Column(Modifier.align(Alignment.CenterStart).padding(start = 22.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = Ink.text.copy(alpha = 0.9f), fontSize = 12.sp)
            Text(LocalBrandName.current, color = Ink.text, fontSize = 30.sp, letterSpacing = 4.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(subtitle, color = h.a, fontSize = 9.sp, letterSpacing = 3.sp)
            Spacer(Modifier.height(8.dp))
            GlassButton(cta, Icons.Rounded.PlayArrow, onClick = onCta)
        }
    }
}
