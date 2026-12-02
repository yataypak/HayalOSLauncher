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

val Themes = listOf(
    // İlk iki temel tema mevcut kullanıcı alışkanlıklarını korumak için aynen bırakıldı.
    AppTheme("cinematic", "HAYALOS CINEMATIC", "Sinematik vitrin • büyük içerik alanı",
        Hues("Cinematic", Color(0xFFE8C98E), Color(0xFF83B9E8), Color(0xFFB7A4F5)),
        Color(0xE609111C), Color(0x66E8C98E), Color(0x4483B9E8), 24.dp, false, FontWeight.SemiBold, true, false, 0, 2),
    AppTheme("controlroom", "HAYALOS CONTROL ROOM", "TV kontrol paneli • sol gezinme",
        Hues("Control Room", Color(0xFF58D6C8), Color(0xFF79A9FF), Color(0xFFFFC36B)),
        Color(0xF00A1720), Color(0x8858D6C8), Color(0x4479A9FF), 14.dp, false, FontWeight.Bold, false, false, 2, 5),

    AppTheme("aether", "HAYALOS ASTRA VEIL", "Yıldız tozu • derin uzay ve buz mavisi ışık",
        Hues("Astra Veil", Color(0xFF8EDBFF), Color(0xFF477FE8), Color(0xFFC4B6FF)),
        Color(0xF0071428), Color(0x668EDBFF), Color(0x44477FE8), 22.dp, false, FontWeight.SemiBold, true, false, 1, 2),
    AppTheme("tvos26", "HAYALOS GLASSWAVE", "Akışkan cam • geniş ve ferah TV kartları",
        Hues("Glasswave", Color(0xFFA7D8FF), Color(0xFF729EFF), Color(0xFFD0C2FF)),
        Color(0xE6112035), Color(0x77FFFFFF), Color(0x558CCBFF), 26.dp, false, FontWeight.SemiBold, true, false, 1, 2),
    AppTheme("noirluxe", "HAYALOS VELVET NOIR", "Grafit siyahı • şampanya altını ve lüks yüzeyler",
        Hues("Velvet Noir", Color(0xFFE9C887), Color(0xFF9B7548), Color(0xFFF5E6C5)),
        Color(0xF00B0A0A), Color(0x88E9C887), Color(0x449B7548), 18.dp, false, FontWeight.Bold, false, false, 2, 3),
    AppTheme("studio", "HAYALOS NOVA FORGE", "Yaratıcı stüdyo • turkuaz ve sıcak amber",
        Hues("Nova Forge", Color(0xFF65E2D0), Color(0xFF6E9FFF), Color(0xFFFFC078)),
        Color(0xF00B1720), Color(0x7765E2D0), Color(0x446E9FFF), 20.dp, false, FontWeight.SemiBold, true, false, 0, 1),
    AppTheme("obsidian", "HAYALOS ONYX PRIME", "Derin obsidyen • mor kristal ve elektrik mavisi",
        Hues("Onyx Prime", Color(0xFFC2A2FF), Color(0xFF579BFF), Color(0xFF69E5D7)),
        Color(0xF0050710), Color(0x77C2A2FF), Color(0x44579BFF), 12.dp, false, FontWeight.Bold, false, false, 3, 4),
    AppTheme("cyber", "HAYALOS NEON CIRCUIT", "Dijital devreler • kontrollü neon ve keskin hatlar",
        Hues("Neon Circuit", Color(0xFF59F0D5), Color(0xFF8B78FF), Color(0xFFFF78B7)),
        Color(0xF007101A), Color(0x8859F0D5), Color(0x448B78FF), 10.dp, true, FontWeight.Bold, false, false, 2, 5),
    AppTheme("quantum", "HAYALOS SOLARIS", "Kozmik gün batımı • bakır, mercan ve gece laciverdi",
        Hues("Solaris", Color(0xFFFFC58E), Color(0xFF8E9FE0), Color(0xFFFF8E79)),
        Color(0xEF17172A), Color(0x77FFC58E), Color(0x448E9FE0), 20.dp, false, FontWeight.SemiBold, true, false, 0, 2),
    AppTheme("aurora", "HAYALOS BOREALIS", "Kuzey ışıkları • zümrüt, camgöbeği ve lavanta",
        Hues("Borealis", Color(0xFF72EAC4), Color(0xFF70C8FF), Color(0xFFC0A9FF)),
        Color(0xF006171B), Color(0x6672EAC4), Color(0x4470C8FF), 24.dp, false, FontWeight.SemiBold, true, false, 1, 2),
    AppTheme("sunset", "HAYALOS EMBERGLOW", "Kızıl ufuk • sıcak amber ve erguvan geçişleri",
        Hues("Emberglow", Color(0xFFFFB66D), Color(0xFFFF668F), Color(0xFFD99BFF)),
        Color(0xF01B1024), Color(0x77FFB66D), Color(0x44FF668F), 22.dp, false, FontWeight.SemiBold, true, false, 0, 2),
    AppTheme("ocean", "HAYALOS ABYSS BLUE", "Okyanus derinliği • safir ve lagün tonları",
        Hues("Abyss Blue", Color(0xFF62D4FF), Color(0xFF2879C8), Color(0xFF77E8D5)),
        Color(0xF005172A), Color(0x7762D4FF), Color(0x442879C8), 24.dp, false, FontWeight.SemiBold, true, false, 1, 2),
    AppTheme("crimson", "HAYALOS RUBY DUSK", "Yakut kırmızısı • koyu bordo ve sıcak şampanya",
        Hues("Ruby Dusk", Color(0xFFFF6378), Color(0xFFB52D58), Color(0xFFFFC17E)),
        Color(0xF016080F), Color(0x88FF6378), Color(0x44B52D58), 14.dp, true, FontWeight.Bold, false, false, 2, 4),
    AppTheme("sakura", "HAYALOS KASUMI", "Pudra pembe • orkide ve yumuşak inci ışığı",
        Hues("Kasumi", Color(0xFFFFB5D6), Color(0xFFC68BFF), Color(0xFFFFE8EF)),
        Color(0xF0191122), Color(0x77FFB5D6), Color(0x44C68BFF), 26.dp, false, FontWeight.SemiBold, true, false, 0, 2),
    AppTheme("horizon", "HAYALOS SKYLINE", "Mimari minimalizm • buz mavisi ve çelik",
        Hues("Skyline", Color(0xFF78DDEB), Color(0xFF579FCF), Color(0xFFA9BFFF)),
        Color(0xF0091A29), Color(0x6678DDEB), Color(0x44579FCF), 16.dp, false, FontWeight.Medium, false, false, 1, 1),
    AppTheme("atlas", "HAYALOS TITANIUM", "Fırçalanmış metal • bazalt ve bronz",
        Hues("Titanium", Color(0xFFD9B991), Color(0xFF8EA7B8), Color(0xFFE5DED2)),
        Color(0xF0192028), Color(0x77D9B991), Color(0x448EA7B8), 10.dp, true, FontWeight.Bold, false, false, 2, 4),
    AppTheme("zen", "HAYALOS VERDANT", "Doğal dinginlik • orman yeşili ve adaçayı",
        Hues("Verdant", Color(0xFF9BE0B0), Color(0xFF63C2B5), Color(0xFFE9DDAA)),
        Color(0xF009211C), Color(0x779BE0B0), Color(0x4463C2B5), 28.dp, false, FontWeight.Medium, true, false, 0, 1),
    AppTheme("cinema", "HAYALOS AFTERGLOW", "Gece gösterimi • mürekkep siyahı ve erik ışığı",
        Hues("Afterglow", Color(0xFFE6B9FF), Color(0xFFB77BA7), Color(0xFFFFD89A)),
        Color(0xF0070811), Color(0x77E6B9FF), Color(0x44B77BA7), 8.dp, true, FontWeight.Bold, false, false, 3, 4),
    AppTheme("vatan", "HAYALOS SCARLET CREST", "Kırmızı-beyaz kontrast • güçlü ve sade TV görünümü",
        Hues("Scarlet Crest", Color(0xFFFF5268), Color(0xFFF4F5F7), Color(0xFFFFB9C4)),
        Color(0xF019080E), Color(0x88FF5268), Color(0x55F4F5F7), 16.dp, false, FontWeight.Bold, false, false, 2, 4),
    AppTheme("appletv", "HAYALOS OPAL", "İnci camı • sakin premium vitrin ve geniş boşluklar",
        Hues("Opal", Color(0xFFA9D4FF), Color(0xFF819BFF), Color(0xFFD1C5FF)),
        Color(0xF00A1422), Color(0x77A9D4FF), Color(0x44819BFF), 28.dp, false, FontWeight.SemiBold, true, false, 0, 2),
    AppTheme("webos", "HAYALOS PRISMATIC", "Renk spektrumu • mor, fuşya ve canlı cam yüzeyler",
        Hues("Prismatic", Color(0xFFD5A2FF), Color(0xFF9585FF), Color(0xFFFFA8CF)),
        Color(0xF0171028), Color(0x77D5A2FF), Color(0x449585FF), 24.dp, false, FontWeight.SemiBold, true, false, 1, 2),
    AppTheme("googletv", "HAYALOS MOSAIC", "Keşif vitrini • dengeli çok renkli vurgu sistemi",
        Hues("Mosaic", Color(0xFF8EC4FF), Color(0xFFFFC17C), Color(0xFFC2ACFF)),
        Color(0xF0101C2B), Color(0x778EC4FF), Color(0x44FFC17C), 20.dp, false, FontWeight.SemiBold, true, false, 0, 2),
    AppTheme("firetv", "HAYALOS IGNITE", "Ateş turuncusu • koyu grafit ve canlı aksiyon vurgusu",
        Hues("Ignite", Color(0xFFFFAC69), Color(0xFF63C3DE), Color(0xFFFFD99A)),
        Color(0xF0091017), Color(0x88FFAC69), Color(0x4463C3DE), 12.dp, false, FontWeight.Bold, false, false, 2, 3),
    AppTheme("tizen", "HAYALOS LUMEN", "Temiz ışık • berrak mavi ve mint yeşili",
        Hues("Lumen", Color(0xFF8CCBFF), Color(0xFF64DCCB), Color(0xFFFFD18B)),
        Color(0xF0091928), Color(0x778CCBFF), Color(0x4464DCCB), 18.dp, false, FontWeight.SemiBold, true, false, 0, 1)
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
            longPressModifier.clip(panelTheme.shape())
                .background(panelTheme.panelFill.copy(alpha = chosenAlpha))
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
    val inf = rememberInfiniteTransition(label = "themeBg")
    // Animasyon kapalıyken sonsuz geçiş üretme; düşük donanımlı TV'lerde yükü azalt.
    val tAnim = if (animate) {
        inf.animateFloat(0f, (2 * PI).toFloat(), infiniteRepeatable(tween(70000, easing = LinearEasing)), label = "bgT")
    } else {
        remember { androidx.compose.runtime.mutableFloatStateOf(0.8f) }
    }
    val h = theme.hues
    Canvas(Modifier.fillMaxSize()) {
        val t = if (animate) tAnim.value else 0.8f
        val w = size.width; val hh = size.height
        when (theme.id) {
            "cinematic" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF050A12), Color(0xFF101D2D), Color(0xFF05080E))))
                blob(Color(0xFFB88D50), w * (0.82f + 0.02f * sin(t)), hh * 0.20f, w * 0.44f, 0.13f)
                blob(Color(0xFF3C78A8), w * 0.18f, hh * 0.82f, w * 0.48f, 0.14f)
                drawLine(Color(0x44E8C98E), Offset(w * 0.06f, hh * 0.16f), Offset(w * 0.94f, hh * 0.16f), 1f)
            }
            "controlroom" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF06151B), Color(0xFF0B2028), Color(0xFF071017))))
                blob(Color(0xFF1D8E83), w * (0.12f + 0.018f * sin(t)), hh * 0.18f, w * 0.42f, 0.13f)
                blob(Color(0xFF315C9C), w * 0.92f, hh * 0.90f, w * 0.42f, 0.12f)
                val grid = Color(0x1258D6C8)
                for (i in 0..20) drawLine(grid, Offset(w * i / 20f, 0f), Offset(w * i / 20f, hh), 1f)
                for (i in 0..12) drawLine(grid, Offset(0f, hh * i / 12f), Offset(w, hh * i / 12f), 1f)
            }
            "aether" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF020916), Color(0xFF071D3B), Color(0xFF030A18))))
                stars(t, 0.72f, Color(0xFFB9E5FF))
                blob(Color(0xFF287BDA), w * (0.72f + 0.025f * sin(t)), hh * 0.28f, w * 0.42f, 0.26f)
                blob(Color(0xFF65CFFF), w * 0.20f, hh * 0.78f, w * 0.48f, 0.14f)
                drawLine(Color(0x5578CFFF), Offset(0f, hh * 0.74f), Offset(w, hh * 0.74f), 1.2f)
            }
            "tvos26" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF07101F), Color(0xFF142B49), Color(0xFF050A14))))
                blob(Color(0xFF4D8FD8), w * (0.78f + 0.018f * sin(t)), hh * 0.22f, w * 0.50f, 0.20f)
                blob(Color(0xFF8A75C8), w * 0.12f, hh * 0.82f, w * 0.46f, 0.13f)
                blob(Color(0xFF69C8D8), w * 0.52f, hh * 1.08f, w * 0.58f, 0.10f)
                for (i in 0..18) {
                    val x = w * i / 18f
                    drawLine(Color(0x0FFFFFFF), Offset(x, hh * 0.12f), Offset(x, hh * 0.88f), 0.7f)
                }
                drawLine(Color(0x44FFFFFF), Offset(w * 0.06f, hh * 0.18f), Offset(w * 0.94f, hh * 0.18f), 1f)
            }
            "noirluxe" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF050505), Color(0xFF11100E), Color(0xFF050505))))
                blob(Color(0xFFE8C47D), w * (0.86f + 0.025f * sin(t)), hh * 0.16f, w * 0.48f, 0.12f)
                blob(Color(0xFF9C7945), w * 0.12f, hh * 0.92f, w * 0.42f, 0.10f)
                val sweep = Path().apply {
                    moveTo(0f, hh * 0.78f); cubicTo(w * 0.25f, hh * 0.58f, w * 0.58f, hh * 0.98f, w, hh * 0.62f)
                    lineTo(w, hh * 0.67f); cubicTo(w * 0.58f, hh * 1.02f, w * 0.25f, hh * 0.64f, 0f, hh * 0.83f); close()
                }
                drawPath(sweep, Brush.horizontalGradient(listOf(Color.Transparent, Color(0x66E8C47D), Color.Transparent)))
                drawLine(Color(0x55E8C47D), Offset(w * 0.08f, hh * 0.18f), Offset(w * 0.92f, hh * 0.18f), 1f)
            }
            "prime" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF07111D), Color(0xFF101C2B), Color(0xFF080D16))))
                blob(Color(0xFFE8C98E), w * (0.82f + 0.018f * sin(t)), hh * 0.18f, w * 0.42f, 0.10f)
                blob(Color(0xFF8CB9D8), w * 0.18f, hh * 0.72f, w * 0.46f, 0.10f)
                drawLine(Color(0x448CB9D8), Offset(w * 0.06f, hh * 0.20f), Offset(w * 0.94f, hh * 0.20f), 1f)
            }
            "obsidian" -> {
                drawRect(Color(0xFF030304))
                blob(h.a, w * 0.5f, -hh * 0.1f, w * 0.7f, 0.10f)
                blob(h.c, w * (0.8f + 0.03f * sin(t)), hh * 1.05f, w * 0.5f, 0.07f)
                drawLine(h.a.copy(alpha = 0.25f), Offset(w * 0.1f, hh * 0.16f), Offset(w * 0.9f, hh * 0.16f), 1f)
            }
            "cyber" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF040918), Color(0xFF0A0F2B), Color(0xFF050818))))
                blob(h.a, w * (0.2f + 0.1f * cos(t)), hh * 0.25f, w * 0.5f, 0.22f)
                blob(h.b, w * (0.85f + 0.05f * sin(t)), hh * 0.3f, w * 0.45f, 0.22f)
                blob(h.c, w * 0.5f, hh * 1.0f, w * 0.55f, 0.16f)
                val gc = h.a.copy(alpha = 0.07f)
                for (i in 0..24) drawLine(gc, Offset(w * i / 24f, 0f), Offset(w * i / 24f, hh), 1f)
                for (i in 0..14) drawLine(gc, Offset(0f, hh * i / 14f), Offset(w, hh * i / 14f), 1f)
                val sy = hh * (0.5f + 0.5f * sin(t * 2f))
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, h.a.copy(alpha = 0.06f), Color.Transparent), sy - 40f, sy + 40f), Offset(0f, sy - 40f), Size(w, 80f))
            }
            "quantum" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF1E3F8A), Color(0xFF5E86C9), Color(0xFFF2B27F), Color(0xFFE88A64)), 0f, hh * 0.72f))
                val sx = w * 0.55f; val sy = hh * 0.40f
                blob(Color(0xFFFFE2B0), sx, sy, w * 0.35f, 0.65f)
                drawCircle(Color(0xFFFFF4DA), w * 0.012f, Offset(sx, sy))
                blob(Color.White, w * (0.3f + 0.05f * sin(t)), hh * 0.2f, w * 0.3f, 0.10f)
                val back = Path().apply {
                    moveTo(0f, hh * 0.66f); lineTo(w * 0.16f, hh * 0.52f); lineTo(w * 0.28f, hh * 0.60f)
                    lineTo(w * 0.50f, hh * 0.34f); lineTo(w * 0.62f, hh * 0.50f); lineTo(w * 0.80f, hh * 0.40f)
                    lineTo(w, hh * 0.60f); lineTo(w, hh * 0.72f); lineTo(0f, hh * 0.72f); close()
                }
                drawPath(back, Brush.verticalGradient(listOf(Color(0xFF8C9CC8), Color(0xFF3D4A7A)), hh * 0.34f, hh * 0.72f))
                drawRect(Brush.verticalGradient(listOf(Color(0xFF26395F), Color(0xFF101B35)), hh * 0.72f, hh), Offset(0f, hh * 0.72f), Size(w, hh * 0.28f))
                drawRect(Brush.verticalGradient(listOf(Color(0x33050A1A), Color(0xEE050A1A)), hh * 0.28f, hh), Offset(0f, hh * 0.28f), Size(w, hh * 0.72f))
            }
            "aurora" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF020A10), Color(0xFF06222A), Color(0xFF04141C))))
                stars(t, 0.6f)
                val cols = listOf(h.a, h.b, h.c)
                for (i in 0..2) {
                    val base = hh * (0.22f + 0.13f * i)
                    val p = Path()
                    p.moveTo(0f, 0f)
                    var x = 0f
                    while (x <= w + 20f) {
                        p.lineTo(x, base + hh * 0.07f * sin(x / w * 5f + t * (1f + i) + i * 2f) + hh * 0.03f * sin(x / w * 11f - t * 2f))
                        x += 16f
                    }
                    p.lineTo(w, 0f); p.close()
                    drawPath(p, Brush.verticalGradient(listOf(Color.Transparent, cols[i].copy(alpha = 0.30f), Color.Transparent), base - hh * 0.25f, base + hh * 0.12f))
                }
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC02080C)), hh * 0.5f, hh), Offset(0f, hh * 0.5f), Size(w, hh * 0.5f))
            }
            "sunset" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF1B0B3A), Color(0xFF6A1B6E), Color(0xFFE8456B), Color(0xFFFFA24D)), 0f, hh * 0.78f))
                blob(Color(0xFFFFE0A0), w * 0.5f, hh * 0.72f, w * 0.45f, 0.55f)
                drawCircle(Brush.verticalGradient(listOf(Color(0xFFFFF1C2), Color(0xFFFFA24D)), hh * 0.5f, hh * 0.78f), hh * 0.2f, Offset(w * 0.5f, hh * 0.72f))
                for (i in 0..2) {
                    val y = hh * (0.74f + 0.07f * i)
                    val p = Path(); p.moveTo(0f, hh); var x = 0f
                    while (x <= w + 20f) { p.lineTo(x, y + hh * 0.012f * sin(x / w * (5f + i * 2) + t * (1f + i * 0.5f) + i)); x += 16f }
                    p.lineTo(w, hh); p.close()
                    drawPath(p, Color(0xFF1E0A32).copy(alpha = 0.55f + 0.15f * i))
                }
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0xAA12051F)), hh * 0.45f, hh), Offset(0f, hh * 0.45f), Size(w, hh * 0.55f))
            }
            "ocean" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF031530), Color(0xFF05295A), Color(0xFF02101F))))
                for (i in 0..3) {
                    val x0 = w * (0.15f + 0.22f * i) + w * 0.03f * sin(t + i)
                    val ray = Path(); ray.moveTo(x0, 0f); ray.lineTo(x0 + w * 0.10f, 0f); ray.lineTo(x0 + w * 0.28f, hh); ray.lineTo(x0 - w * 0.04f, hh); ray.close()
                    drawPath(ray, Brush.verticalGradient(listOf(h.a.copy(alpha = 0.10f), Color.Transparent), 0f, hh * 0.8f))
                }
                for (i in 0..2) {
                    val y = hh * (0.80f + 0.07f * i)
                    val p = Path(); p.moveTo(0f, hh); var x = 0f
                    while (x <= w + 20f) { p.lineTo(x, y + hh * 0.015f * sin(x / w * (6f + i * 2) + t * (1.5f + i) + i)); x += 14f }
                    p.lineTo(w, hh); p.close()
                    drawPath(p, h.b.copy(alpha = 0.14f + 0.06f * i))
                }
                stars(t, 0.25f, h.a)
            }
            "crimson" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF080204), Color(0xFF14050A), Color(0xFF060102))))
                blob(h.a, w * 0.1f, hh * 0.9f, w * 0.5f, 0.22f)
                blob(h.b, w * 0.95f, hh * 0.1f, w * 0.4f, 0.14f)
                val sc = h.a.copy(alpha = 0.06f)
                for (i in -3..14) {
                    val x = w * i / 12f + w * 0.02f * sin(t)
                    drawLine(sc, Offset(x, hh), Offset(x + hh * 0.5f, 0f), 2f)
                }
                for (i in 0..39) {
                    val k = starField[i]
                    val y = hh - ((k[1] + t * 0.08f * (0.5f + k[2] * 0.3f)) % 1f) * hh
                    drawCircle(h.b.copy(alpha = 0.5f * (1f - y / hh)), k[2] * 0.9f, Offset(k[0] * w + 12f * sin(t * 2f + k[3]), y))
                }
            }
            "sakura" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF1A0B2E), Color(0xFF3D1A4F), Color(0xFF6B2C5E), Color(0xFF2A1238))))
                blob(h.a, w * 0.8f, hh * 0.2f, w * 0.45f, 0.30f)
                blob(h.b, w * 0.15f, hh * 0.7f, w * 0.5f, 0.25f)
                drawCircle(Color(0xFFFFE9F2).copy(alpha = 0.9f), hh * 0.07f, Offset(w * 0.82f, hh * 0.2f))
                for (i in 0..44) {
                    val k = starField[i]
                    val y = ((k[1] + t * 0.05f * (0.6f + k[2] * 0.3f)) % 1f) * hh
                    val x = k[0] * w + w * 0.03f * sin(t * 2f + k[3])
                    rotate(degrees = (t * 60f + k[3] * 40f) % 360f, pivot = Offset(x, y)) {
                        drawOval(h.a.copy(alpha = 0.65f), Offset(x - k[2] * 3.5f, y - k[2] * 1.8f), Size(k[2] * 7f, k[2] * 3.6f))
                    }
                }
            }
            "horizon" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF061626), Color(0xFF0A2C43), Color(0xFF050D1A))))
                blob(h.a, w * (0.18f + 0.04f * sin(t)), hh * 0.22f, w * 0.42f, 0.23f)
                blob(h.b, w * (0.78f + 0.05f * cos(t)), hh * 0.62f, w * 0.48f, 0.18f)
                for (i in 0..5) drawLine(h.a.copy(alpha = 0.08f), Offset(0f, hh * (0.55f + i * 0.06f)), Offset(w, hh * (0.55f + i * 0.06f)), 1f)
            }
            "atlas" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF171D25), Color(0xFF34302A), Color(0xFF101820))))
                blob(h.a, w * 0.18f, hh * 0.1f, w * 0.5f, 0.18f)
                blob(h.b, w * (0.82f + 0.04f * sin(t)), hh * 0.75f, w * 0.5f, 0.15f)
                drawLine(h.a.copy(alpha = 0.22f), Offset(w * 0.06f, hh * 0.18f), Offset(w * 0.94f, hh * 0.18f), 2f)
            }
            "zen" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF071C19), Color(0xFF17382E), Color(0xFF0B211E))))
                blob(h.a, w * 0.5f, hh * 0.15f, w * 0.65f, 0.16f)
                blob(h.b, w * (0.82f + 0.02f * sin(t)), hh * 0.9f, w * 0.4f, 0.10f)
                for (i in 0..5) drawOval(h.a.copy(alpha = 0.06f), Offset(w * (0.1f + i * 0.12f), hh * 0.25f), Size(w * 0.16f, hh * 0.42f), style = Stroke(2f))
            }
            "cinema" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF030409), Color(0xFF17111A), Color(0xFF05060A))))
                blob(h.a, w * (0.5f + 0.02f * sin(t)), hh * 0.65f, w * 0.65f, 0.12f)
                for (i in 0..8) drawLine(Color(0x22FFFFFF), Offset(w * i / 8f, 0f), Offset(w * i / 8f, hh), 1f)
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0xAA000000))), Offset(0f, hh * 0.55f), Size(w, hh * 0.45f))
            }
            "vatan" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF17060B), Color(0xFF3A1019), Color(0xFF10070D))))
                blob(Color(0xFFFF233F), w * 0.18f, hh * 0.32f, w * 0.52f, 0.20f)
                blob(Color(0xFFF5F5F5), w * 0.88f, hh * 0.7f, w * 0.48f, 0.09f)
                drawLine(Color(0x55FFFFFF), Offset(w * 0.08f, hh * 0.18f), Offset(w * 0.92f, hh * 0.18f), 1.5f)
            }
            "appletv" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF060A13), Color(0xFF101A2A), Color(0xFF05070D))))
                blob(h.b, w * 0.78f, hh * 0.28f, w * 0.55f, 0.20f)
                blob(h.a, w * 0.18f, hh * 0.62f, w * 0.42f, 0.10f)
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0xDD05070D)), hh * 0.38f, hh), Offset(0f, hh * 0.38f), Size(w, hh * 0.62f))
            }
            "webos" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF160D28), Color(0xFF24133B), Color(0xFF080C18))))
                blob(h.a, w * (0.18f + 0.04f * sin(t)), hh * 0.25f, w * 0.48f, 0.22f)
                blob(h.b, w * (0.84f + 0.04f * cos(t)), hh * 0.62f, w * 0.48f, 0.18f)
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC070A14)), hh * 0.52f, hh), Offset(0f, hh * 0.52f), Size(w, hh * 0.48f))
            }
            "googletv" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF101A2A), Color(0xFF15263B), Color(0xFF080F1A))))
                blob(h.a, w * 0.24f, hh * 0.24f, w * 0.46f, 0.18f)
                blob(h.b, w * 0.78f, hh * 0.48f, w * 0.46f, 0.16f)
                stars(t, 0.18f)
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0xE6080F1A)), hh * 0.48f, hh), Offset(0f, hh * 0.48f), Size(w, hh * 0.52f))
            }
            "firetv" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF05070A), Color(0xFF111820), Color(0xFF05070A))))
                blob(h.a, w * 0.12f, hh * 0.18f, w * 0.48f, 0.20f)
                blob(h.b, w * 0.90f, hh * 0.72f, w * 0.42f, 0.11f)
                for (i in 0..8) drawLine(Color(0x14FFFFFF), Offset(w * i / 8f, hh * 0.12f), Offset(w * i / 8f, hh * 0.88f), 1f)
            }
            "tizen" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF071321), Color(0xFF10253A), Color(0xFF07101D))))
                blob(h.a, w * 0.82f, hh * 0.18f, w * 0.46f, 0.17f)
                blob(h.b, w * 0.18f, hh * 0.72f, w * 0.42f, 0.12f)
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0xD907101D)), hh * 0.55f, hh), Offset(0f, hh * 0.55f), Size(w, hh * 0.45f))
            }
            "studio" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF04121A), Color(0xFF0A1D2A), Color(0xFF06101C))))
                blob(h.a, w * (0.18f + 0.04f * sin(t)), hh * 0.15f, w * 0.42f, 0.16f)
                blob(h.b, w * (0.82f + 0.04f * cos(t)), hh * 0.72f, w * 0.45f, 0.18f)
                val grid = h.a.copy(alpha = 0.045f)
                for (i in 0..20) drawLine(grid, Offset(w * i / 20f, 0f), Offset(w * i / 20f, hh), 1f)
                for (i in 0..12) drawLine(grid, Offset(0f, hh * i / 12f), Offset(w, hh * i / 12f), 1f)
                stars(t, 0.24f, h.a)
            }
            "nebula" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF0B0720), Color(0xFF1B0F44), Color(0xFF0A0A22))))
                blob(h.a, w * (0.18f + 0.08f * cos(t)), hh * 0.30f, w * 0.5f, 0.30f)
                blob(h.b, w * (0.60f + 0.10f * sin(t)), hh * 0.15f, w * 0.55f, 0.32f)
                blob(h.c, w * (0.90f + 0.04f * cos(t)), hh * 0.65f, w * 0.45f, 0.26f)
                stars(t, 0.8f)
                planet(w * 0.93f, hh * 0.98f, hh * 0.32f, Color(0xFFB07BFF), Color(0xFF3A2A8A), false)
            }
            else -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF040716), Color(0xFF0A1230), Color(0xFF080C20))))
                blob(h.a, w * (0.22f + 0.10f * cos(t)), hh * 0.28f, w * 0.5f, 0.22f)
                blob(h.b, w * (0.70f + 0.08f * sin(t)), hh * 0.30f, w * 0.5f, 0.28f)
                blob(h.c, w * 0.45f, hh * 1.0f, w * 0.6f, 0.20f)
                stars(t, 0.9f)
                planet(w * 0.97f, hh * 0.32f, hh * 0.36f, Color(0xFF5DB8FF), Color(0xFF3B2C8F), true)
            }
        }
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
