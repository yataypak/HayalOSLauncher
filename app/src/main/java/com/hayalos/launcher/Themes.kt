package com.hayalos.launcher

import androidx.compose.animation.Crossfade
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

// Eight restrained TV background presets adapted from the MIT-licensed TV Launcher project.
// The home-screen layout stays consistent; only the background glow palette changes.
val Themes = listOf(
    AppTheme("midnight", "MIDNIGHT", "Gece laciverti • sakin mavi ışık",
        Hues("Midnight", Color(0xFF9ABEFF), Color(0xFF5478C7), Color(0xFFC2D7FF)),
        Color(0xCC151D2A), Color(0x665C83C8), Color(0x333B568A), 24.dp, false, FontWeight.SemiBold, true),
    AppTheme("aurora", "AURORA", "Kuzey ışıkları • zümrüt ve mor",
        Hues("Aurora", Color(0xFF78E2C1), Color(0xFF8D7BDF), Color(0xFF65BBD0)),
        Color(0xCC102322), Color(0x6678E2C1), Color(0x338D7BDF), 24.dp, false, FontWeight.Medium, true),
    AppTheme("ember", "EMBER", "Kömür siyahı • sıcak kor ışığı",
        Hues("Ember", Color(0xFFFFAD7A), Color(0xFFC75B45), Color(0xFFFFD18A)),
        Color(0xCC261612), Color(0x66FFAD7A), Color(0x33C75B45), 24.dp, false, FontWeight.SemiBold, true),
    AppTheme("lagoon", "LAGOON", "Derin deniz • turkuaz ve mavi",
        Hues("Lagoon", Color(0xFF63D5E8), Color(0xFF287DAA), Color(0xFF86C9F4)),
        Color(0xCC102431), Color(0x6663D5E8), Color(0x33287DAA), 24.dp, false, FontWeight.Medium, true),
    AppTheme("orchid", "ORCHID", "Gece moru • orkide ve erguvan",
        Hues("Orchid", Color(0xFFD19BFF), Color(0xFF9256B9), Color(0xFFFFA8D5)),
        Color(0xCC25172D), Color(0x66D19BFF), Color(0x339256B9), 24.dp, false, FontWeight.Medium, true),
    AppTheme("forest", "FOREST", "Orman yeşili • doğal zümrüt",
        Hues("Forest", Color(0xFF8BD99A), Color(0xFF3D8C61), Color(0xFFC5D98C)),
        Color(0xCC14251B), Color(0x668BD99A), Color(0x333D8C61), 24.dp, false, FontWeight.Medium, true),
    AppTheme("sunset", "SUNSET", "Alacakaranlık • kehribar ve mercan",
        Hues("Sunset", Color(0xFFFFC080), Color(0xFFE56F79), Color(0xFFC69BFF)),
        Color(0xCC281A28), Color(0x66FFC080), Color(0x33E56F79), 24.dp, false, FontWeight.SemiBold, true),
    AppTheme("graphite", "GRAPHITE", "OLED grafit • nötr metalik tonlar",
        Hues("Graphite", Color(0xFFE0E5EC), Color(0xFF8E9AA9), Color(0xFFBCC6D3)),
        Color(0xCC1B1D21), Color(0x66E0E5EC), Color(0x338E9AA9), 24.dp, false, FontWeight.Medium, true)
)

val LocalTheme = compositionLocalOf { Themes[0] }
val LocalGlass = compositionLocalOf { 1f }
val LocalFocusGrow = compositionLocalOf { 1.05f }
val LocalBrandName = compositionLocalOf { "HAYALOS" }
val LocalBrandMark = compositionLocalOf { "H" }
val LocalBrandTagline = compositionLocalOf { "BEYOND THE SCREEN" }

/** Temaya ait cam yüzey. */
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
    val widgetKey = if (isTvOs) null else widgetKeyForPanelTitle(title)
    val accentIndex = widgetKey?.let { WidgetLayoutState.accent(it) } ?: -1
    val shapeIndex = widgetKey?.let { WidgetLayoutState.shapes[it] ?: 0 } ?: 0
    val corner = when (shapeIndex) { 1 -> 16.dp; 2 -> 30.dp; 3 -> 6.dp; else -> 18.dp }
    val palette = if (accentIndex >= 0) Palettes[accentIndex.coerceIn(0, Palettes.lastIndex)] else null
    val chosenAlpha = if (widgetKey != null) WidgetLayoutState.alpha(widgetKey) else baseTheme.panelFill.alpha.coerceIn(0f, 1f)
    val panelTheme = if (isTvOs) baseTheme.copy(
        panelFill = Color(0x553B4B62), border1 = Color(0x77FFFFFF),
        border2 = Color(0x448CCBFF), corner = 24.dp, cut = false
    ) else if (palette != null) baseTheme.copy(hues = palette,
        panelFill = palette.a.copy(alpha = chosenAlpha), border1 = palette.a.copy(alpha = 0f),
        border2 = palette.b.copy(alpha = 0f), corner = corner, cut = shapeIndex == 1)
        else baseTheme.copy(panelFill = baseTheme.panelFill.copy(alpha = chosenAlpha),
            border1 = baseTheme.border1.copy(alpha = 0f), border2 = baseTheme.border2.copy(alpha = 0f),
            corner = corner, cut = shapeIndex == 1)
    var editing by remember(widgetKey, baseTheme.id) { mutableStateOf(false) }
    // Widget/card surfaces are intentionally clean: no card fill, frame, shadow or glass blur.
    val sizedModifier = if (widgetKey != null) modifier
        .then(if (WidgetLayoutState.customWidths[widgetKey] == true) Modifier.widthIn(max = WidgetLayoutState.width(widgetKey).dp) else Modifier)
        .then(if (WidgetLayoutState.customHeights[widgetKey] == true) Modifier.heightIn(max = WidgetLayoutState.height(widgetKey).dp) else Modifier)
        else modifier
    val longPressModifier = if (widgetKey != null) sizedModifier.pointerInput(widgetKey, baseTheme.id) {
        detectTapGestures(onLongPress = { editing = true })
    } else sizedModifier
    CompositionLocalProvider(LocalTheme provides panelTheme) {
        val cardModifier = if (isTvOs) {
            longPressModifier.clip(RoundedCornerShape(24.dp))
                .background(Brush.linearGradient(listOf(Color(0xAA34465F), Color(0x66304058), Color(0x553D5270))))
                .border(1.dp, Brush.linearGradient(listOf(Color(0x99FFFFFF), Color(0x228CCBFF))), RoundedCornerShape(24.dp))
        } else {
            val surfaceShape = panelTheme.shape()
            val surfaceAlpha = chosenAlpha.coerceIn(0.25f, 1f)
            longPressModifier.clip(surfaceShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            panelTheme.hues.a.copy(alpha = 0.13f * surfaceAlpha),
                            Color(0xCC1D2939).copy(alpha = surfaceAlpha),
                            Color(0xAA121B28).copy(alpha = surfaceAlpha)
                        )
                    )
                )
                .border(
                    1.dp,
                    Brush.linearGradient(
                        listOf(
                            panelTheme.hues.a.copy(alpha = 0.38f),
                            Color.White.copy(alpha = 0.12f),
                            panelTheme.hues.b.copy(alpha = 0.22f)
                        )
                    ),
                    surfaceShape
                )
        }
        Column(cardModifier.padding(pad)) {
            if (title != null) {
                Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(title, color = Ink.text, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1)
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
        WidgetAppearanceDialog(widgetKey, context, baseTheme.id) { editing = false }
    }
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
        "saat" in value || "clock" in value -> "clock"
        "hava" in value -> "weather"
        "not" in value -> "notes"
        "zamanlayıcı" in value || "timer" in value -> "timer"
        "favori" in value -> "favorites"
        "son uygulama" in value -> "recent"
        "sistem" in value -> "system"
        "medya" in value -> "media"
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
fun ThemeBackground(theme: AppTheme, animate: Boolean) {
    Crossfade(targetState = theme.id, animationSpec = tween(durationMillis = 420), label = "themeBackground") { targetId ->
        val targetTheme = remember(targetId) { Themes.firstOrNull { it.id == targetId } ?: theme }
        ThemeBackgroundCanvas(targetTheme, animate)
    }
}

/** Temaya özel canlı arka plan çizimi. */
@Composable
private fun ThemeBackgroundCanvas(theme: AppTheme, animate: Boolean) {
    val transition = rememberInfiniteTransition(label = "tvThemeGlow")
    val animated = if (animate) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(70000, easing = LinearEasing)),
            label = "tvThemeDrift"
        )
    } else null
    val t = animated?.value ?: 0.8f
    val background = tvThemeBackground(theme.id)
    Canvas(Modifier.fillMaxSize()) {
        drawRect(background.base)
        background.glows.forEachIndexed { index, glow ->
            val drift = if (animate) sin(t + index * 1.7f) * 0.018f else 0f
            val center = Offset(size.width * (glow.x + drift), size.height * glow.y)
            val radius = size.width * glow.radius
            drawCircle(
                Brush.radialGradient(
                    colors = listOf(
                        glow.color.copy(alpha = 0.38f),
                        glow.color.copy(alpha = 0.16f),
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
                colors = listOf(Color.Transparent, Color(0xB804070D)),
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
            drawRect(Brush.linearGradient(listOf(Color(0xFF06081A), Color(0xFF14123A), Color(0xFF0A1F4A))))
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
