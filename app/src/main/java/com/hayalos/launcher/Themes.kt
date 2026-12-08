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

// On TV teması: özgün ana tema, beş tek renkli palet ve beş ayrı yerleşim.
 // Eski kimlikler korunur; kayıtlı kullanıcı tema tercihleri bozulmaz.
val Themes = listOf(
    AppTheme("midnight", "MOSAIC • KEHRİBAR", "Ana tema • özgün Mosaic görünümü",
        Hues("Amber", Color(0xFFFFC36B), Color(0xFFB66A37), Color(0xFFFFE0A0)),
        Color(0xCC211713), Color(0x66FFC36B), Color(0x33B66A37), 12.dp, true, FontWeight.Bold, false,
        light = false, tile = 2, dockStyle = 2),
    AppTheme("aurora", "ANTRASİT", "Ana yerleşim • tek renkli grafit ve çelik tonları",
        Hues("Antrasit", Color(0xFFC4CDD5), Color(0xFF65717D), Color(0xFFE5E9ED)),
        Color(0xCC14191E), Color(0x88C4CDD5), Color(0x4465717D), 14.dp, false, FontWeight.Bold, false,
        light = false, tile = 2, dockStyle = 2),
    AppTheme("ember", "KIZIL", "Ana yerleşim • tek renkli kızıl ve bordo tonları",
        Hues("Kızıl", Color(0xFFFF5268), Color(0xFF9D203A), Color(0xFFFFAAB4)),
        Color(0xCC240D14), Color(0x88FF5268), Color(0x449D203A), 14.dp, false, FontWeight.Bold, false,
        light = false, tile = 2, dockStyle = 2),
    AppTheme("mosaic-ruby", "MERCAN", "Ana yerleşim • tek renkli mercan tonları",
        Hues("Mercan", Color(0xFFFF8A72), Color(0xFFC94F57), Color(0xFFFFC1A8)),
        Color(0xCC281713), Color(0x88FF8A72), Color(0x44C94F57), 16.dp, false, FontWeight.Bold, false,
        light = false, tile = 2, dockStyle = 2),
    AppTheme("mosaic-violet", "İSLAMİ YEŞİL", "Ana yerleşim • tek renkli zümrüt ve yeşil tonları",
        Hues("İslami Yeşil", Color(0xFF4CCB86), Color(0xFF176B46), Color(0xFFA6E8C1)),
        Color(0xCC0B2016), Color(0x884CCB86), Color(0x44176B46), 16.dp, false, FontWeight.Bold, false,
        light = false, tile = 2, dockStyle = 2),
    AppTheme("horizon", "HORIZON", "Ferah minimalist düzen • geniş saat, favoriler ve son kullanılanlar",
        Hues("Horizon", Color(0xFF69D6E8), Color(0xFF287F9A), Color(0xFFB3F2F0)),
        Color(0xCC10212B), Color(0x6669D6E8), Color(0x33287F9A), 18.dp, false, FontWeight.Bold, true,
        light = false, tile = 1, dockStyle = 1),
    AppTheme("atlas", "ATLAS", "Medya merkezi • devam et, film-dizi kartları ve canlı TV rafları",
        Hues("Atlas", Color(0xFFFFC56E), Color(0xFF9A682F), Color(0xFFFFE2A6)),
        Color(0xCC211B12), Color(0x66FFC56E), Color(0x33B8792E), 16.dp, false, FontWeight.Bold, true,
        light = false, tile = 1, dockStyle = 1),
    AppTheme("zen", "ZEN", "Sakin minimalist görünüm • geniş boşluklar ve sade medya kontrolleri",
        Hues("Zen", Color(0xFF9BD6B2), Color(0xFF4D9877), Color(0xFFC7E9D2)),
        Color(0xCC132019), Color(0x669BD6B2), Color(0x334D9877), 22.dp, false, FontWeight.Medium, true,
        light = false, tile = 0, dockStyle = 0),
    AppTheme("cinema", "CINEMA", "Sinematik medya merkezi • film, dizi ve canlı TV kart rafları",
        Hues("Cinema", Color(0xFFFF9A6A), Color(0xFFB84A35), Color(0xFFFFD0A0)),
        Color(0xCC21120E), Color(0x66FF9A6A), Color(0x33B84A35), 22.dp, false, FontWeight.Bold, true,
        light = false, tile = 1, dockStyle = 1),
    AppTheme("vatan", "VATAN", "Yaşam odaklı düzen • namaz, Kur'an ve favori rafları",
        Hues("Vatan", Color(0xFF7CD7A4), Color(0xFF2F8D5D), Color(0xFFC0EBD0)),
        Color(0xCC102016), Color(0x667CD7A4), Color(0x332F8D5D), 16.dp, false, FontWeight.Bold, true,
        light = false, tile = 1, dockStyle = 1),
    AppTheme("mosaic-glass", "CAM GLASS", "Ana yerleşim • tek renkli buzlu cam ve gümüş tonları",
        Hues("Cam Glass", Color(0xFFB8DCE8), Color(0xFF628A9A), Color(0xFFE4F6FA)),
        Color(0xCC17242B), Color(0x88B8DCE8), Color(0x44628A9A), 18.dp, false, FontWeight.Bold, false,
        light = false, tile = 2, dockStyle = 2)
)

val LocalTheme = compositionLocalOf { Themes[0] }
val LocalGlass = compositionLocalOf { 1f }
val LocalFocusGrow = compositionLocalOf { 1.05f }
val LocalBrandName = compositionLocalOf { "HAYALOS" }
val LocalBrandMark = compositionLocalOf { "H" }
val LocalBrandTagline = compositionLocalOf { "BEYOND THE SCREEN" }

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
    val palette = if (baseTheme.id == "midnight" && accentIndex >= 0) Palettes[accentIndex.coerceIn(0, Palettes.lastIndex)] else null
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
    val panelInputModifier = if (widgetKey != null && !hasOuterEditor) {
        sizedModifier.combinedClickable(onClick = {}, onLongClick = { editing = true })
    } else sizedModifier
    CompositionLocalProvider(LocalTheme provides panelTheme) {
        val cardModifier = run {
            val surfaceShape = panelTheme.shape()
            val surfaceAlpha = chosenAlpha.coerceIn(0f, 1f)
            if (isTvOs) {
                panelInputModifier.clip(surfaceShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                panelTheme.hues.a.copy(alpha = 0.55f * surfaceAlpha),
                                themeColor(Color(0x66304058), panelTheme).copy(alpha = surfaceAlpha),
                                panelTheme.hues.b.copy(alpha = 0.38f * surfaceAlpha)
                            )
                        )
                    )
                    .border(
                        1.dp,
                        Brush.linearGradient(
                            listOf(
                                panelTheme.hues.a.copy(alpha = 0.60f * surfaceAlpha),
                                themeColor(Color.White.copy(alpha = 0.14f), panelTheme).copy(alpha = surfaceAlpha)
                            )
                        ),
                        surfaceShape
                    )
            } else {
                panelInputModifier.clip(surfaceShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                panelTheme.hues.a.copy(alpha = 0.13f * surfaceAlpha),
                                themeColor(Color(0xCC1D2939), panelTheme).copy(alpha = surfaceAlpha),
                                themeColor(Color(0xAA121B28), panelTheme).copy(alpha = surfaceAlpha)
                            )
                        )
                    )
                    .border(
                        1.dp,
                        Brush.linearGradient(
                            listOf(
                                panelTheme.hues.a.copy(alpha = 0.38f * surfaceAlpha),
                                themeColor(Color.White.copy(alpha = 0.12f), panelTheme).copy(alpha = surfaceAlpha),
                                panelTheme.hues.b.copy(alpha = 0.22f * surfaceAlpha)
                            )
                        ),
                        surfaceShape
                    )
            }
        }
        Column(cardModifier.padding(pad)) {
            if (title != null) {
                Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(displayTitle, color = if (baseTheme.id == "midnight") Ink.text else panelTheme.hues.a, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1)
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
        drawRect(if (theme.id == "midnight") background.base else themeColor(background.base, theme))
        background.glows.forEachIndexed { index, glow ->
            val drift = if (animate) sin(t + index * 1.7f) * 0.018f else 0f
            val center = Offset(size.width * (glow.x + drift), size.height * glow.y)
            val radius = size.width * glow.radius
            drawCircle(
                Brush.radialGradient(
                    colors = listOf(
                        (if (theme.id == "midnight") glow.color else themeColor(glow.color, theme)).copy(alpha = 0.38f),
                        (if (theme.id == "midnight") glow.color else themeColor(glow.color, theme)).copy(alpha = 0.16f),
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
