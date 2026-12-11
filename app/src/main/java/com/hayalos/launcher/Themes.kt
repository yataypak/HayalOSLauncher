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
import androidx.compose.ui.draw.drawBehind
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
    val dockStyle: Int = 0,
    val homeLayout: Int = 0
) {
    fun shape(extra: Dp = 0.dp): Shape = if (cut) CutCornerShape(corner + extra) else RoundedCornerShape(corner + extra)
}

// Yedi tema aynı ana ekran yapısını kullanır; yalnızca renk paleti değişir.
 // İlk yedi kimlik korunarak eski tercihlerin sırası mümkün olduğunca korunur.

private val SapphireFamily = Hues("Safir", Color(0xFF78BBD5), Color(0xFF365D7A), Color(0xFFC2E6EF))
private val AmethystFamily = Hues("Ametist", Color(0xFFB19BD8), Color(0xFF5F4E80), Color(0xFFE0D5F1))
private val SageFamily = Hues("Adaçayı", Color(0xFF80B99B), Color(0xFF3E6652), Color(0xFFC8E2D1))
private val RoseFamily = Hues("Gül", Color(0xFFD58FA5), Color(0xFF74495A), Color(0xFFF0C9D3))
private val AmberFamily = Hues("Kehribar", Color(0xFFD4AF76), Color(0xFF765C39), Color(0xFFF0DEB8))

/** Yeni temalar mevcut ana ekran ölçülerini, şekillerini ve dock düzenini aynen kullanır. */
private fun visualTheme(id: String, title: String, tagline: String, hues: Hues, layout: Int = 0) = AppTheme(
    id, title, tagline, hues, Color(0xCC151D2B),
    hues.a.copy(alpha = 0.38f), hues.b.copy(alpha = 0.24f),
    16.dp, false, FontWeight.Bold, false, light = false, tile = 2, dockStyle = 2, homeLayout = layout
)

private val CuratedThemeArtworkIds = setOf(
    "cosmic-horizon", "polar-aurora", "neon-future", "moon-sky",
    "mystic-circle", "fantasy-world", "anime-dream", "enchanted-forest",
    "wildlife-heart", "mountain-lake", "ancient-temple", "city-stories",
    "love-story", "cinema-night", "crimson-horror", "sakura-spring",
    "cartoon-world", "history-traces", "game-arena", "sunset-horizon"
)
fun AppTheme.hasCuratedThemeArtwork(): Boolean = id in CuratedThemeArtworkIds

val Themes = listOf(
    AppTheme("midnight", "RENKLİ", "Varsayılan renkli palet", Hues("Renkli", Color(0xFFFFC36B), Color(0xFFB66A37), Color(0xFFFFE0A0)), Color(0xCC151D2B), Color(0x66FFC36B), Color(0x33B66A37), 16.dp, false, FontWeight.Bold, false, light = false, tile = 2, dockStyle = 2),
    AppTheme("aurora", "MONOKROM", "Grafit ve gümüş tonları", Hues("Monokrom", Color(0xFFC4CDD5), Color(0xFF65717D), Color(0xFFE5E9ED)), Color(0xCC151D2B), Color(0x66C4CDD5), Color(0x3365717D), 16.dp, false, FontWeight.Bold, false, light = false, tile = 2, dockStyle = 2),
    AppTheme("ember", "OKYANUS MAVİSİ", "Derin mavi ve açık okyanus tonları", Hues("Okyanus Mavisi", Color(0xFF55B9E8), Color(0xFF1B658F), Color(0xFFB2E6FA)), Color(0xCC151D2B), Color(0x6655B9E8), Color(0x331B658F), 16.dp, false, FontWeight.Bold, false, light = false, tile = 2, dockStyle = 2),
    AppTheme("mosaic-ruby", "KRALİYET MORU", "Asil mor ve lavanta tonları", Hues("Kraliyet Moru", Color(0xFFB59CFF), Color(0xFF6544A5), Color(0xFFDED0FF)), Color(0xCC151D2B), Color(0x66B59CFF), Color(0x336544A5), 16.dp, false, FontWeight.Bold, false, light = false, tile = 2, dockStyle = 2),
    AppTheme("mosaic-violet", "ZÜMRÜT YEŞİLİ", "Canlı zümrüt ve koyu yeşil tonları", Hues("Zümrüt Yeşili", Color(0xFF49D69A), Color(0xFF176B55), Color(0xFFB9F4D6)), Color(0xCC151D2B), Color(0x6649D69A), Color(0x33176B55), 16.dp, false, FontWeight.Bold, false, light = false, tile = 2, dockStyle = 2),
    AppTheme("horizon", "BORDO", "Derin bordo ve yakut tonları", Hues("Bordo", Color(0xFFF06A82), Color(0xFF8E2744), Color(0xFFFFC0CC)), Color(0xCC151D2B), Color(0x66F06A82), Color(0x338E2744), 16.dp, false, FontWeight.Bold, false, light = false, tile = 2, dockStyle = 2),
    AppTheme("atlas", "TURKUAZ", "Turkuaz ve deniz camı tonları", Hues("Turkuaz", Color(0xFF48D5CF), Color(0xFF187C80), Color(0xFFB5F6EF)), Color(0xCC151D2B), Color(0x6648D5CF), Color(0x33187C80), 16.dp, false, FontWeight.Bold, false, light = false, tile = 2, dockStyle = 2)
) + listOf(
    // Safir mavi: sakin renk, uzay, aurora, gelecek, gökyüzü.
    visualTheme("sapphire-calm", "SAFİR SÜKÛNETİ", "Safir ailesi • Sade renk görünümü", SapphireFamily),
    visualTheme("cosmic-horizon", "KOZMİK UFUK", "Uzay • Gezegenler ve yıldızlar", SapphireFamily, 1),
    visualTheme("polar-aurora", "KUTUP IŞIĞI", "Gökyüzü • Yumuşak aurora dalgaları", SapphireFamily, 2),
    visualTheme("neon-future", "SİBER GELECEK", "Gelecek • Neon şehir ve perspektif", SapphireFamily, 3),
    visualTheme("moon-sky", "AY IŞIĞI", "Gökyüzü • Ay ve yıldızlar", SapphireFamily),

    // Ametist mor: mistik, fantastik ve anime evreni.
    visualTheme("lavender-calm", "LAVANTA SİSİ", "Ametist ailesi • Sade renk görünümü", AmethystFamily),
    visualTheme("mystic-circle", "MİSTİK DAİRE", "Mistik • Geometrik ışık halkaları", AmethystFamily, 4),
    visualTheme("fantasy-world", "FANTASTİK DİYAR", "Fantastik • Dağlar ve büyülü ay", AmethystFamily, 5),
    visualTheme("anime-dream", "ANİME RÜYASI", "Anime • Rüya gökyüzü ve şehir", AmethystFamily),
    visualTheme("enchanted-forest", "BÜYÜLÜ ORMAN", "Fantastik • Orman ve ateş böcekleri", AmethystFamily, 6),

    // Adaçayı yeşil: doğa, hayvanlar, manzara, tarih ve insan.
    visualTheme("sage-calm", "ADAÇAYI HUZURU", "Adaçayı ailesi • Sade renk görünümü", SageFamily),
    visualTheme("wildlife-heart", "YABAN HAYATI", "Hayvanlar • Orman ve geyik silüetleri", SageFamily),
    visualTheme("mountain-lake", "DAĞ GÖLÜ", "Doğa • Dağ ve göl manzarası", SageFamily, 7),
    visualTheme("ancient-temple", "ANTİK TAPINAK", "Tarih • Antik mimari silüeti", SageFamily, 8),
    visualTheme("city-stories", "YAŞAM ŞEHRİ", "İnsanlar • Şehir ve insan silüetleri", SageFamily),

    // Gül pembe: aşk, sinema, korku ve anime.
    visualTheme("rose-calm", "GÜL KURUSU", "Gül ailesi • Sade renk görünümü", RoseFamily),
    visualTheme("love-story", "AŞK HİKÂYESİ", "Aşk • Yumuşak kalp ışıkları", RoseFamily),
    visualTheme("cinema-night", "SİNEMA GECESİ", "Sinema • Işık huzmeleri ve film şeridi", RoseFamily, 9),
    visualTheme("crimson-horror", "KIZIL KORKU", "Korku • Ay, sis ve kale silüeti", RoseFamily),
    visualTheme("sakura-spring", "SAKURA BAHARI", "Anime • Sakura yaprakları", RoseFamily),

    // Kehribar: çizgi dünya, tarih, oyun ve manzara.
    visualTheme("champagne-calm", "ŞAMPANYA IŞIĞI", "Kehribar ailesi • Sade renk görünümü", AmberFamily),
    visualTheme("cartoon-world", "ÇİZGİ DÜNYA", "Çizgi film • Bulutlar ve renkli tepeler", AmberFamily),
    visualTheme("history-traces", "TARİHİN İZLERİ", "Tarih • Piramitler ve sütunlar", AmberFamily),
    visualTheme("game-arena", "OYUN ARENASI", "Oyun • Piksel dokusu ve enerji alanı", AmberFamily, 10),
    visualTheme("sunset-horizon", "GÜN BATIMI", "Manzara • Sıcak ufuk ve dağlar", AmberFamily),

    // Yeni HayalOS TV serisi: ilk iki yerleşim referans ekranlardan, diğerleri özgün düzenlerden türetilir.
    visualTheme("hayal-reference-one", "HAYALOS SIGNATURE", "Referans 01 • Üst gezinme ve sinematik içerik rafları", Hues("Signature", Color(0xFFD8B978), Color(0xFF344B68), Color(0xFFE9DFC6)), 11),
    visualTheme("hayal-reference-two", "HAYALOS ATELIER", "Referans 02 • Arama odaklı premium ana ekran", Hues("Atelier", Color(0xFFC9D1DA), Color(0xFF40546B), Color(0xFFE7D8B5)), 12),
    visualTheme("hayal-nova", "NOVA PRIME", "Geniş sinematik karşılama ve dengeli uygulama rafı", Hues("Nova", Color(0xFFD6C08E), Color(0xFF42546A), Color(0xFFECE5D7)), 13),
    visualTheme("hayal-aether", "AETHER GLASS", "Buzlu cam yüzeyler ve ferah modüler paneller", Hues("Aether", Color(0xFFB8C8D7), Color(0xFF405C78), Color(0xFFE2EAF0)), 14),
    visualTheme("hayal-noir", "NOIR LUXE", "OLED siyahı ve ölçülü şampanya vurguları", Hues("Noir", Color(0xFFD0B47A), Color(0xFF4A4032), Color(0xFFE8DCC4)), 15),
    visualTheme("hayal-cinematic", "CINEMATIC", "Afiş merkezli sinema ve medya keşif düzeni", Hues("Cinematic", Color(0xFFD1B77F), Color(0xFF4B5260), Color(0xFFE8E0D1)), 16),
    visualTheme("hayal-glass", "SIGNATURE GLASS", "Şeffaf katmanlar ve geniş içerik alanları", Hues("Glass", Color(0xFFB9C8D8), Color(0xFF3E5268), Color(0xFFE5EBF1)), 17),
    visualTheme("hayal-editorial", "EDITORIAL", "Editoryal başlıklar ve sade uygulama şeridi", Hues("Editorial", Color(0xFFD3C19C), Color(0xFF5B5144), Color(0xFFECE5D8)), 18),
    visualTheme("hayal-horizon", "HORIZON", "Yatay raflar ve geniş odak alanları", Hues("Horizon", Color(0xFFB7C4D2), Color(0xFF344D67), Color(0xFFE3E8EE)), 19),
    visualTheme("hayal-control", "CONTROL", "Düzenli gezinme ve bilgi panelleri", Hues("Control", Color(0xFFC6C9C8), Color(0xFF4B5558), Color(0xFFE7E7E1)), 20)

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
                    .themeSurfaceArtwork(baseTheme, 1)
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
                    .then(if (baseTheme.hasCuratedThemeArtwork()) Modifier.themeSurfaceArtwork(baseTheme, 1) else Modifier)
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


/** Sade temalarda yalnızca renk; sahne temalarında içerik yazılarını bastırmayan hafif illüstrasyon. */
private fun DrawScope.drawThemeScene(scene: String, accent: Color, deep: Color, soft: Color, phase: Float) {
    val w = size.width
    val h = size.height
    fun mountain(y: Float, peak: Float, color: Color, alpha: Float) {
        val p = Path().apply {
            moveTo(0f, y); lineTo(w * .22f, y - peak * .82f); lineTo(w * .40f, y - peak * .18f)
            lineTo(w * .62f, y - peak); lineTo(w * .82f, y - peak * .28f); lineTo(w, y - peak * .68f)
            lineTo(w, h); lineTo(0f, h); close()
        }
        drawPath(p, color.copy(alpha = alpha))
    }
    fun pine(x: Float, ground: Float, scale: Float, color: Color) {
        drawRect(color.copy(alpha = .18f), Offset(x - scale * .04f, ground - scale * .30f), Size(scale * .08f, scale * .30f))
        repeat(3) { level ->
            val top = ground - scale * (.30f + level * .21f)
            val half = scale * (.24f - level * .04f)
            val p = Path().apply { moveTo(x, top - scale * .26f); lineTo(x - half, top + scale * .12f); lineTo(x + half, top + scale * .12f); close() }
            drawPath(p, color.copy(alpha = .17f + level * .02f))
        }
    }
    fun cloud(x: Float, y: Float, scale: Float, color: Color) {
        val tint = color.copy(alpha = .10f)
        drawCircle(tint, scale * .23f, Offset(x - scale * .20f, y))
        drawCircle(tint, scale * .30f, Offset(x, y - scale * .09f))
        drawCircle(tint, scale * .22f, Offset(x + scale * .23f, y))
        drawRect(tint, Offset(x - scale * .22f, y - scale * .01f), Size(scale * .46f, scale * .20f))
    }
    when (scene) {
        "cosmos" -> {
            stars(phase, .44f, soft)
            blob(accent, w * .78f, h * .28f, h * .46f, .12f)
            planet(w * .78f, h * .34f, h * .18f, accent, deep, true)
        }
        "aurora" -> {
            stars(phase, .23f, soft)
            repeat(3) { i ->
                val y = h * (.36f + i * .15f)
                val p = Path().apply { moveTo(-w * .06f, y + h * .22f); cubicTo(w * .22f, y - h * .38f, w * .58f, y + h * .46f, w * 1.08f, y - h * .16f) }
                drawPath(p, Brush.linearGradient(listOf(accent.copy(alpha = .035f), soft.copy(alpha = .13f), deep.copy(alpha = .07f))), style = Stroke(h * .09f))
            }
        }
        "future" -> {
            stars(phase, .16f, soft)
            for (i in 0..10) {
                val x = w * i / 10f
                drawLine(accent.copy(alpha = .10f), Offset(x, h * .47f), Offset(w * (.5f + (i - 5) * .17f), h), h * .0025f)
            }
            for (i in 0..7) drawLine(deep.copy(alpha = .16f), Offset(0f, h * (.55f + i * .06f)), Offset(w, h * (.55f + i * .06f)), h * .002f)
            drawCircle(accent.copy(alpha = .12f), h * .19f, Offset(w * .78f, h * .34f))
            for (i in 0..10) {
                val bh = h * (.12f + (i % 4) * .055f)
                drawRect(deep.copy(alpha = .22f), Offset(w * (.08f + i * .085f), h - bh), Size(w * .035f, bh))
            }
        }
        "moon" -> {
            stars(phase, .34f, soft)
            drawCircle(soft.copy(alpha = .25f), h * .22f, Offset(w * .78f, h * .29f))
            drawCircle(deep.copy(alpha = .82f), h * .205f, Offset(w * .84f, h * .25f))
        }
        "mystic" -> {
            val center = Offset(w * .77f, h * .48f)
            for (i in 0..4) drawCircle(accent.copy(alpha = .12f - i * .012f), h * (.30f - i * .045f), center, style = Stroke(h * .004f))
            val p = Path().apply { moveTo(center.x, center.y - h * .25f); lineTo(center.x - h * .23f, center.y + h * .18f); lineTo(center.x + h * .23f, center.y + h * .18f); close() }
            drawPath(p, soft.copy(alpha = .14f), style = Stroke(h * .006f))
            stars(phase, .20f, soft)
        }
        "fantasy" -> {
            stars(phase, .29f, soft)
            drawCircle(soft.copy(alpha = .14f), h * .16f, Offset(w * .79f, h * .30f))
            mountain(h * .86f, h * .56f, deep, .22f)
            mountain(h * .93f, h * .36f, accent, .15f)
        }
        "anime" -> {
            drawCircle(soft.copy(alpha = .14f), h * .25f, Offset(w * .78f, h * .39f))
            drawCircle(accent.copy(alpha = .11f), h * .31f, Offset(w * .78f, h * .39f), style = Stroke(h * .012f))
            for (i in 0..12) {
                val x = w * (.38f + i * .052f)
                val bh = h * (.12f + (i % 4) * .055f)
                drawRect(deep.copy(alpha = .19f), Offset(x, h - bh), Size(w * .035f, bh))
                for (j in 0..2) drawRect(soft.copy(alpha = .15f), Offset(x + w * .009f, h - bh + h * (.03f + j * .045f)), Size(w * .008f, h * .012f))
            }
            stars(phase, .18f, soft)
        }
        "enchanted" -> {
            mountain(h * .88f, h * .27f, deep, .18f)
            for (i in 0..12) pine(w * (.08f + i * .075f), h * (.90f - (i % 3) * .035f), h * (.25f + (i % 4) * .045f), deep)
            for (i in 0..18) drawCircle(soft.copy(alpha = .24f), h * .004f, Offset(w * ((i * 37 % 97) / 100f), h * ((i * 19 % 75) / 100f)))
        }
        "wildlife" -> {
            mountain(h * .94f, h * .26f, deep, .17f)
            for (i in 0..8) pine(w * (.12f + i * .10f), h * .93f, h * (.24f + (i % 3) * .05f), deep)
            for (i in 0..1) {
                val x = w * (.58f + i * .16f); val y = h * .82f; val s = h * .12f
                drawOval(accent.copy(alpha = .20f), Offset(x, y), Size(s * 1.35f, s * .45f))
                drawCircle(accent.copy(alpha = .20f), s * .20f, Offset(x + s * 1.28f, y + s * .02f))
                for (leg in 0..3) drawLine(accent.copy(alpha = .19f), Offset(x + s * (.18f + leg * .25f), y + s * .32f), Offset(x + s * (.16f + leg * .25f), y + s * .82f), s * .055f)
                drawLine(accent.copy(alpha = .20f), Offset(x + s * 1.38f, y - s * .12f), Offset(x + s * 1.52f, y - s * .42f), s * .035f)
            }
        }
        "mountains" -> {
            mountain(h * .78f, h * .50f, deep, .22f)
            mountain(h * .88f, h * .36f, accent, .16f)
            drawRect(deep.copy(alpha = .13f), Offset(0f, h * .83f), Size(w, h * .17f))
            for (i in 0..9) drawLine(soft.copy(alpha = .10f), Offset(w * (.35f + i * .035f), h * .86f), Offset(w * (.24f + i * .055f), h * (.87f + (i % 3) * .025f)), h * .003f)
        }
        "ruins" -> {
            val arch = Path().apply { moveTo(w * .52f, h * .46f); cubicTo(w * .58f, h * .18f, w * .76f, h * .18f, w * .82f, h * .46f) }
            drawPath(arch, accent.copy(alpha = .15f), style = Stroke(h * .018f))
            for (i in 0..3) {
                val x = w * (.54f + i * .09f)
                drawRect(deep.copy(alpha = .19f), Offset(x, h * .42f), Size(w * .035f, h * .43f))
                drawRect(soft.copy(alpha = .14f), Offset(x - w * .012f, h * .40f), Size(w * .06f, h * .035f))
            }
            drawRect(deep.copy(alpha = .19f), Offset(w * .48f, h * .88f), Size(w * .43f, h * .045f))
        }
        "people" -> {
            for (i in 0..10) {
                val bh = h * (.16f + (i % 4) * .07f); val x = w * (.12f + i * .075f)
                drawRect(deep.copy(alpha = .18f), Offset(x, h - bh), Size(w * .052f, bh))
                for (j in 0..2) drawRect(soft.copy(alpha = .13f), Offset(x + w * .012f, h - bh + h * (.04f + j * .05f)), Size(w * .009f, h * .014f))
            }
            for (i in 0..3) {
                val x = w * (.52f + i * .09f); val y = h * .77f
                drawCircle(accent.copy(alpha = .23f), h * .027f, Offset(x, y))
                drawRect(accent.copy(alpha = .18f), Offset(x - h * .018f, y + h * .03f), Size(h * .036f, h * .13f))
                drawLine(accent.copy(alpha = .18f), Offset(x, y + h * .15f), Offset(x - h * .04f, y + h * .23f), h * .012f)
                drawLine(accent.copy(alpha = .18f), Offset(x, y + h * .15f), Offset(x + h * .04f, y + h * .23f), h * .012f)
            }
        }
        "love" -> {
            for (i in 0..9) {
                val x = w * (.48f + (i % 5) * .105f); val y = h * (.22f + (i / 5) * .30f); val r = h * (.035f + (i % 3) * .012f)
                val p = Path().apply {
                    moveTo(x, y + r * .65f)
                    cubicTo(x - r * 1.65f, y - r * .25f, x - r * .95f, y - r * 1.3f, x, y - r * .48f)
                    cubicTo(x + r * .95f, y - r * 1.3f, x + r * 1.65f, y - r * .25f, x, y + r * .65f)
                    close()
                }
                drawPath(p, accent.copy(alpha = .13f))
            }
        }
        "cinema" -> {
            drawCircle(accent.copy(alpha = .12f), h * .28f, Offset(w * .77f, h * .36f))
            val beam = Path().apply { moveTo(w * .72f, h * .18f); lineTo(w * .95f, h * .78f); lineTo(w * .56f, h * .78f); close() }
            drawPath(beam, soft.copy(alpha = .06f))
            for (side in 0..1) {
                val x = if (side == 0) w * .04f else w * .94f
                drawRect(deep.copy(alpha = .20f), Offset(x, 0f), Size(w * .035f, h))
                for (i in 0..7) drawRoundRect(soft.copy(alpha = .15f), Offset(x + w * .008f, h * (.04f + i * .12f)), Size(w * .018f, h * .055f), androidx.compose.ui.geometry.CornerRadius(h * .008f))
            }
        }
        "horror" -> {
            drawCircle(soft.copy(alpha = .16f), h * .18f, Offset(w * .78f, h * .30f))
            drawCircle(deep.copy(alpha = .84f), h * .16f, Offset(w * .83f, h * .25f))
            val p = Path().apply {
                moveTo(w * .48f, h * .90f); lineTo(w * .48f, h * .58f); lineTo(w * .54f, h * .58f)
                lineTo(w * .54f, h * .48f); lineTo(w * .59f, h * .58f); lineTo(w * .66f, h * .58f)
                lineTo(w * .66f, h * .42f); lineTo(w * .71f, h * .58f); lineTo(w * .77f, h * .58f)
                lineTo(w * .77f, h * .50f); lineTo(w * .82f, h * .58f); lineTo(w * .88f, h * .58f)
                lineTo(w * .88f, h * .90f); close()
            }
            drawPath(p, deep.copy(alpha = .25f))
        }
        "sakura" -> {
            for (i in 0..22) {
                val x = w * ((i * 43 % 97) / 100f); val y = h * ((i * 29 % 88) / 100f)
                rotate((i * 31f + phase * 3f) % 360f, Offset(x, y)) {
                    drawOval(soft.copy(alpha = .14f), Offset(x - h * .014f, y - h * .035f), Size(h * .028f, h * .07f))
                }
            }
            drawCircle(accent.copy(alpha = .11f), h * .22f, Offset(w * .82f, h * .34f))
        }
        "cartoon" -> {
            cloud(w * .70f, h * .30f, h * .75f, soft)
            cloud(w * .90f, h * .45f, h * .55f, accent)
            mountain(h * .90f, h * .28f, accent, .11f)
            for (i in 0..8) drawCircle(soft.copy(alpha = .12f), h * (.018f + (i % 2) * .01f), Offset(w * (.45f + i * .06f), h * (.16f + (i % 3) * .10f)))
        }
        "history" -> {
            val pyramid = Path().apply { moveTo(w * .50f, h * .40f); lineTo(w * .88f, h * .88f); lineTo(w * .28f, h * .88f); close() }
            drawPath(pyramid, accent.copy(alpha = .14f))
            for (i in 0..2) {
                val x = w * (.12f + i * .10f)
                drawRect(deep.copy(alpha = .18f), Offset(x, h * .55f), Size(w * .035f, h * .34f))
                drawRect(soft.copy(alpha = .13f), Offset(x - w * .012f, h * .52f), Size(w * .06f, h * .04f))
            }
            drawLine(soft.copy(alpha = .12f), Offset(w * .08f, h * .91f), Offset(w * .94f, h * .91f), h * .009f)
        }
        "gaming" -> {
            for (i in 0..12) for (j in 0..5) if ((i + j) % 3 == 0) {
                drawRect(accent.copy(alpha = .14f), Offset(w * (.45f + i * .035f), h * (.16f + j * .11f)), Size(w * .018f, h * .035f))
            }
            drawCircle(soft.copy(alpha = .12f), h * .16f, Offset(w * .77f, h * .54f), style = Stroke(h * .014f))
            drawLine(accent.copy(alpha = .20f), Offset(w * .70f, h * .54f), Offset(w * .84f, h * .54f), h * .012f)
            drawLine(accent.copy(alpha = .20f), Offset(w * .77f, h * .47f), Offset(w * .77f, h * .61f), h * .012f)
        }
        "sunset" -> {
            drawCircle(accent.copy(alpha = .18f), h * .22f, Offset(w * .76f, h * .42f))
            drawCircle(soft.copy(alpha = .12f), h * .27f, Offset(w * .76f, h * .42f), style = Stroke(h * .012f))
            mountain(h * .82f, h * .42f, deep, .19f)
            mountain(h * .92f, h * .28f, accent, .13f)
            for (i in 0..4) drawLine(soft.copy(alpha = .08f), Offset(w * .60f, h * (.61f + i * .045f)), Offset(w * .91f, h * (.61f + i * .045f)), h * .004f)
        }
    }
}

@Composable
fun ThemePreviewSwatch(theme: AppTheme, modifier: Modifier = Modifier) {
    val background = remember(theme.id) { tvThemeBackground(theme.id) }
    Canvas(modifier) {
        drawRect(if (theme.id == "midnight") background.base else themeColor(background.base, theme))
        background.glows.forEach { glow ->
            val center = Offset(size.width * glow.x, size.height * glow.y)
            val radius = size.width * glow.radius
            val color = if (theme.id == "midnight") glow.color else themeColor(glow.color, theme)
            drawCircle(Brush.radialGradient(listOf(color.copy(alpha = .34f), Color.Transparent), center, radius), radius, center)
        }
        drawThemeScene(background.scene, theme.hues.a, theme.hues.b, theme.hues.c, .8f)
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0x7703070D))))
    }
}


/** Tema illüstrasyonunu menü, kart, raf ve dock yüzeylerine taşır. */
fun Modifier.themeSurfaceArtwork(theme: AppTheme, variant: Int = 0): Modifier = this.drawBehind {
    val bg = tvThemeBackground(theme.id)
    drawThemeScene(bg.scene, theme.hues.a, theme.hues.b, theme.hues.c, .8f)
    when (variant % 4) {
        0 -> drawLine(theme.hues.a.copy(alpha = .17f), Offset(size.width * .08f, size.height * .12f), Offset(size.width * .92f, size.height * .12f), size.height * .006f)
        1 -> drawCircle(theme.hues.a.copy(alpha = .12f), size.minDimension * .28f, Offset(size.width * .86f, size.height * .18f), style = Stroke(size.minDimension * .012f))
        2 -> drawLine(theme.hues.c.copy(alpha = .15f), Offset(size.width * .08f, size.height * .88f), Offset(size.width * .92f, size.height * .88f), size.height * .008f)
        else -> for (i in 0..4) drawLine(theme.hues.a.copy(alpha = .09f), Offset(size.width * (.68f + i * .055f), 0f), Offset(size.width * (.62f + i * .055f), size.height), size.height * .008f)
    }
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
        drawThemeScene(background.scene, theme.hues.a, theme.hues.b, theme.hues.c, t)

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
