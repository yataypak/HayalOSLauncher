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

// 19.12.2026 onaylanan mat lacivert ana görünüm.
private val mainSignatureTheme = AppTheme("midnight", "HayalOS", "Mat lacivert • ana görünüm", Hues("HayalOS", Color(0xFF91CDDC), Color(0xFF142536), Color(0xFFE8D0A0)), Color(0xFF1B2B3B), Color(0xFF718798), Color(0xFF33485C), 9.dp, false, FontWeight.SemiBold, false, light = false, tile = 0, dockStyle = 1)

internal data class SignatureSkin(val theme: AppTheme, val base: Color, val palette: List<Color>)
private fun signatureSkin(id: String, title: String, description: String, base: Long, panel: Long, accent: Long, secondary: Long, outline: Long, p1: Long, p2: Long, p3: Long, p4: Long, p5: Long, light: Boolean): SignatureSkin {
    val colors = listOf(p1,p2,p3,p4,p5).map { Color(it) }
    val palette = colors + colors.map { androidx.compose.ui.graphics.lerp(it, Color(outline), .30f) }
    return SignatureSkin(mainSignatureTheme.copy(id=id,title=title,tagline=description,hues=Hues(title,Color(accent),Color(base),Color(secondary)),panelFill=Color(panel),border1=Color(outline),border2=androidx.compose.ui.graphics.lerp(Color(panel),Color(outline),.40f),light=light), Color(base), palette)
}
internal val SignatureSkins = listOf(
    signatureSkin("skin-nature", "Doğa", "Orman ve toprak", 0xFF13291F, 0xFF203C2D, 0xFFA8D4A2, 0xFF9AAE79, 0xFF6A997C, 0xFF50785A, 0xFF65894E, 0xFF87985D, 0xFF827457, 0xFF537F79, light = false),
    signatureSkin("skin-love", "Aşk", "Gül ve mürdüm", 0xFF291522, 0xFF402638, 0xFFF1AAC5, 0xFFF2D1BD, 0xFFBD789B, 0xFF995D7A, 0xFFA56E89, 0xFFAD858C, 0xFF986A71, 0xFF745E8E, light = false),
    signatureSkin("skin-islamic", "İslami", "Zümrüt ve altın", 0xFF102A27, 0xFF203C37, 0xFFB4D9BA, 0xFFE3C88B, 0xFF799D82, 0xFF4C8772, 0xFF648D79, 0xFF9E884F, 0xFF728766, 0xFF567B86, light = false),
    signatureSkin("skin-space", "Uzay", "Yıldızlar ve yörünge", 0xFF10142E, 0xFF242943, 0xFFB5B9F5, 0xFFB7DCEB, 0xFF7D87C2, 0xFF6263A0, 0xFF5D77AD, 0xFF7763A0, 0xFF477E9C, 0xFF8E729F, light = false),
    signatureSkin("skin-light", "Light", "Fildişi ve grafit", 0xFFE6EDF3, 0xFFF5F8FC, 0xFF315E83, 0xFF8A6038, 0xFF7895AD, 0xFF527B9C, 0xFF598C80, 0xFF8B779C, 0xFFAB7958, 0xFF6D83A5, light = true),
    signatureSkin("skin-tech", "Teknoloji", "Grafit ve turkuaz", 0xFF102329, 0xFF20383D, 0xFF84D7D3, 0xFF9DBBE2, 0xFF5C9C9F, 0xFF397E89, 0xFF537F9F, 0xFF5C9090, 0xFF64856E, 0xFF7789AA, light = false),
    signatureSkin("skin-art", "Sanat", "Mat boya ve tuval", 0xFF30252C, 0xFF48363C, 0xFFE7B8A8, 0xFFF2D0A1, 0xFFB78E9C, 0xFFA26A73, 0xFF7C85A5, 0xFFA99066, 0xFF638B89, 0xFF976F9C, light = false),
    signatureSkin("skin-animals", "Hayvanlar", "Safari ve doğal tonlar", 0xFF29291E, 0xFF3D3F2E, 0xFFD2D7A0, 0xFFE2C197, 0xFF9DA276, 0xFF7E8456, 0xFFA28859, 0xFF708B72, 0xFFA17B60, 0xFF667E85, light = false),
    signatureSkin("skin-history", "Tarih", "Taş ve bronz", 0xFF2C231C, 0xFF403329, 0xFFE3CBA4, 0xFFE5B981, 0xFFA78B6F, 0xFF917451, 0xFFA28D68, 0xFF85766C, 0xFF8D8260, 0xFF9D6E62, light = false),
    signatureSkin("skin-gs", "Galatasaray", "Sarı ve kırmızı", 0xFF301B21, 0xFF452831, 0xFFF0C873, 0xFFE69B8E, 0xFFB88969, 0xFFAC645D, 0xFFAF8A4C, 0xFF8E5664, 0xFF9D7658, 0xFFC09259, light = false),
    signatureSkin("skin-fb", "Fenerbahçe", "Sarı ve lacivert", 0xFF12213B, 0xFF253654, 0xFFE6CB7B, 0xFFA6BCE1, 0xFF8B9FC5, 0xFF617CA9, 0xFFA99558, 0xFF728BB8, 0xFFB2A16D, 0xFF506D9A, light = false),
    signatureSkin("skin-bjk", "Beşiktaş", "Siyah ve beyaz", 0xFF15191D, 0xFF292E34, 0xFFD7DCE1, 0xFFB0C0C7, 0xFF858F9B, 0xFF6E7987, 0xFF929AA4, 0xFF65777C, 0xFF9A9B97, 0xFF7B8493, light = false),
    signatureSkin("skin-ts", "Trabzonspor", "Bordo ve mavi", 0xFF242337, 0xFF39334B, 0xFFA9D4E8, 0xFFE1A5B5, 0xFF8A91B3, 0xFF8A536E, 0xFF587FA5, 0xFFA66B83, 0xFF6C94AD, 0xFF776B94, light = false),
    signatureSkin("skin-sunset", "Gün Batımı", "Mercan ve amber", 0xFF322225, 0xFF4A3338, 0xFFF2BD9B, 0xFFE7A68C, 0xFFC29280, 0xFFAD7562, 0xFFBB8C53, 0xFF9A677B, 0xFF837CA1, 0xFFAD806E, light = false),
    signatureSkin("skin-sea", "Sahil", "Okyanus ve kum", 0xFF102D38, 0xFF224451, 0xFFA2DBDF, 0xFFE3D0A5, 0xFF79A6AB, 0xFF4B8C9F, 0xFF609E9C, 0xFF8E9C7C, 0xFF6284AA, 0xFF97A6A0, light = false),
).associateBy { it.theme.id }
val Themes = listOf(mainSignatureTheme) + SignatureSkins.values.map { it.theme }
internal fun unifiedThemeIndex(index: Int, artCatalog: Boolean = false): Int = if (artCatalog) index.coerceIn(0, Themes.lastIndex) else 0
internal fun signatureLayoutId(id: String): String = if (id == "midnight" || id in SignatureSkins) "midnight" else id

val HayalMainDockPalette = listOf(
    Color(0xFF985666), Color(0xFF86596B), Color(0xFF497EA1), Color(0xFF516C9B),
    Color(0xFF3D8176), Color(0xFF476F96), Color(0xFF766195), Color(0xFF8F7B4D),
    Color(0xFF447C92), Color(0xFF825A7C)
)

val LocalTheme = compositionLocalOf { Themes[0] }
val LocalGlass = compositionLocalOf { 1f }
val LocalFocusGrow = compositionLocalOf { 1.05f }
val LocalBrandName = compositionLocalOf { "HAYALOS" }
val LocalBrandMark = compositionLocalOf { "H" }
val LocalBrandTagline = compositionLocalOf { "BEYOND THE SCREEN" }

/** Cam Etiket, ana temanın tüm temel yüzey ve renk davranışını aynen kullanır. */
fun AppTheme.isBaseVisualTheme(): Boolean = id == "midnight"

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
            val surfaceShape = if (panelAppearance.radius != 2) RoundedCornerShape((panelAppearance.radius.coerceIn(0, 5) * 4).dp) else if(panelTheme.isParchmentTheme()) RoundedCornerShape(8.dp) else if(panelTheme.isArtReferenceTheme()) RoundedCornerShape(12.dp) else panelTheme.shape()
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
                else -> if (panelTheme.isArtReferenceTheme() || panelTheme.isSignatureTheme()) hayalSurfaceBrush(panelTheme) else defaultBrush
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
                .artFrame(panelTheme)
        }
        Column(cardModifier.padding(pad)) {
            if (title != null) {
                Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(displayTitle,
                        color = if (panelAppearance.foreground != 0xFFFFFFFF.toInt()) Color(panelAppearance.foreground) else if (panelTheme.isArtReferenceTheme() || panelTheme.isSignatureTheme()) homeInk(panelTheme) else if (baseTheme.isBaseVisualTheme()) Ink.text else panelTheme.hues.a,
                        fontSize = 12.sp, fontFamily = if(panelTheme.isArtReferenceTheme() && panelAppearance.font == 0) artTitleFont(panelTheme) else themeElementFontFamily(panelAppearance),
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
    if (theme.isArtReferenceTheme() || theme.isSignatureTheme()) { UnifiedHomeBackdrop(theme); return }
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
