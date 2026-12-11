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
    fun shape(extra: Dp = 0.dp): Shape = if (ThemeDesigns.containsKey(id)) themeDesignShape(id, "card", corner + extra) else if (cut) CutCornerShape(corner + extra) else RoundedCornerShape(corner + extra)
}

// Yedi tema aynı ana ekran yapısını kullanır; yalnızca renk paleti değişir.
 // İlk yedi kimlik korunarak eski tercihlerin sırası mümkün olduğunca korunur.
val Themes = listOf(
    AppTheme("midnight", "RENKLİ", "Varsayılan renkli palet", Hues("Renkli", Color(0xFFFFC36B), Color(0xFFB66A37), Color(0xFFFFE0A0)), Color(0xCC151D2B), Color(0x66FFC36B), Color(0x33B66A37), 16.dp, false, FontWeight.Bold, false, light = false, tile = 2, dockStyle = 2),
    AppTheme("aurora", "MONOKROM", "Grafit ve gümüş tonları", Hues("Monokrom", Color(0xFFC4CDD5), Color(0xFF65717D), Color(0xFFE5E9ED)), Color(0xCC151D2B), Color(0x66C4CDD5), Color(0x3365717D), 16.dp, false, FontWeight.Bold, false, light = false, tile = 2, dockStyle = 2),
    AppTheme("ember", "OKYANUS MAVİSİ", "Derin mavi ve açık okyanus tonları", Hues("Okyanus Mavisi", Color(0xFF55B9E8), Color(0xFF1B658F), Color(0xFFB2E6FA)), Color(0xCC151D2B), Color(0x6655B9E8), Color(0x331B658F), 16.dp, false, FontWeight.Bold, false, light = false, tile = 2, dockStyle = 2),
    AppTheme("mosaic-ruby", "KRALİYET MORU", "Asil mor ve lavanta tonları", Hues("Kraliyet Moru", Color(0xFFB59CFF), Color(0xFF6544A5), Color(0xFFDED0FF)), Color(0xCC151D2B), Color(0x66B59CFF), Color(0x336544A5), 16.dp, false, FontWeight.Bold, false, light = false, tile = 2, dockStyle = 2),
    AppTheme("mosaic-violet", "ZÜMRÜT YEŞİLİ", "Canlı zümrüt ve koyu yeşil tonları", Hues("Zümrüt Yeşili", Color(0xFF49D69A), Color(0xFF176B55), Color(0xFFB9F4D6)), Color(0xCC151D2B), Color(0x6649D69A), Color(0x33176B55), 16.dp, false, FontWeight.Bold, false, light = false, tile = 2, dockStyle = 2),
    AppTheme("horizon", "BORDO", "Derin bordo ve yakut tonları", Hues("Bordo", Color(0xFFF06A82), Color(0xFF8E2744), Color(0xFFFFC0CC)), Color(0xCC151D2B), Color(0x66F06A82), Color(0x338E2744), 16.dp, false, FontWeight.Bold, false, light = false, tile = 2, dockStyle = 2),
    AppTheme("atlas", "TURKUAZ", "Turkuaz ve deniz camı tonları", Hues("Turkuaz", Color(0xFF48D5CF), Color(0xFF187C80), Color(0xFFB5F6EF)), Color(0xCC151D2B), Color(0x6648D5CF), Color(0x33187C80), 16.dp, false, FontWeight.Bold, false, light = false, tile = 2, dockStyle = 2),

    // Yeni premium TV temaları: mevcut tema kimliklerine dokunmadan ayrı seçenekler.
    AppTheme("hayal-reference-one", "HAYALOS SIGNATURE", "Referans 01 • Üst gezinme, sinematik afiş ve alt dock", Hues("Signature", Color(0xFFD6BD83), Color(0xFF35465B), Color(0xFFECE2CA)), Color(0xD90A101B), Color(0x66D6BD83), Color(0x3335465B), 18.dp, false, FontWeight.SemiBold, true, light = false, tile = 3, dockStyle = 2),
    AppTheme("hayal-reference-two", "HAYALOS ATELIER", "Referans 02 • Arama odaklı, geniş afişli ana ekran", Hues("Atelier", Color(0xFFC6D0DC), Color(0xFF40536B), Color(0xFFE6D9BC)), Color(0xD90A101B), Color(0x66C6D0DC), Color(0x3340536B), 18.dp, false, FontWeight.SemiBold, true, light = false, tile = 3, dockStyle = 2),
    AppTheme("hayal-nova", "NOVA PRIME", "Geniş sinematik vitrin ve dengeli uygulama rafları", Hues("Nova", Color(0xFFD7C18F), Color(0xFF46566B), Color(0xFFEDE5D5)), Color(0xD90A101B), Color(0x66D7C18F), Color(0x3346566B), 20.dp, false, FontWeight.SemiBold, true, light = false, tile = 3, dockStyle = 2),
    AppTheme("hayal-aether", "AETHER GLASS", "Buzlu cam paneller ve ferah modüler alanlar", Hues("Aether", Color(0xFFB9C9D8), Color(0xFF405A72), Color(0xFFE3EAF0)), Color(0xD90C1520), Color(0x66B9C9D8), Color(0x33405A72), 22.dp, false, FontWeight.Medium, true, light = false, tile = 3, dockStyle = 2),
    AppTheme("hayal-noir", "NOIR LUXE", "OLED siyahı ve ölçülü şampanya vurguları", Hues("Noir", Color(0xFFD0B57C), Color(0xFF4A4032), Color(0xFFE9DFC9)), Color(0xE607090D), Color(0x66D0B57C), Color(0x334A4032), 16.dp, false, FontWeight.SemiBold, true, light = false, tile = 2, dockStyle = 2),
    AppTheme("hayal-cinematic", "CINEMATIC", "Afiş merkezli sinema ve medya keşif düzeni", Hues("Cinematic", Color(0xFFD3BC88), Color(0xFF4B5360), Color(0xFFE8E0D2)), Color(0xD909101A), Color(0x66D3BC88), Color(0x334B5360), 18.dp, false, FontWeight.SemiBold, true, light = false, tile = 3, dockStyle = 2),
    AppTheme("hayal-glass", "SIGNATURE GLASS", "Katmanlı yüzeyler ve sade yatay gezinme", Hues("Glass", Color(0xFFBAC9D7), Color(0xFF3E5268), Color(0xFFE5EBF1)), Color(0xCC111B28), Color(0x66BAC9D7), Color(0x333E5268), 24.dp, false, FontWeight.Medium, true, light = false, tile = 3, dockStyle = 2),
    AppTheme("hayal-editorial", "EDITORIAL", "Editoryal başlıklar ve raf odaklı düzen", Hues("Editorial", Color(0xFFD3C19C), Color(0xFF5B5144), Color(0xFFECE5D8)), Color(0xD90E1117), Color(0x66D3C19C), Color(0x335B5144), 12.dp, false, FontWeight.SemiBold, true, light = false, tile = 1, dockStyle = 1),
    AppTheme("hayal-horizon", "HORIZON", "Yatay içerik akışı ve geniş odak alanları", Hues("Horizon", Color(0xFFB7C4D2), Color(0xFF344D67), Color(0xFFE3E8EE)), Color(0xD9091421), Color(0x66B7C4D2), Color(0x33344D67), 20.dp, false, FontWeight.SemiBold, true, light = false, tile = 3, dockStyle = 2),
    AppTheme("hayal-control", "CONTROL", "Dengeli gezinme ve bilgi panelleri", Hues("Control", Color(0xFFC6C9C8), Color(0xFF4B5558), Color(0xFFE7E7E1)), Color(0xD90C1115), Color(0x66C6C9C8), Color(0x334B5558), 14.dp, false, FontWeight.Medium, true, light = false, tile = 2, dockStyle = 1),

    // 30 yeni dünya teması: ilk 15 klasik aile, ikinci 15 referans ailesi.
    AppTheme("world-cosmos", "COSMOS", "Uzay ve galaksi", Hues("COSMOS", Color(0xFF8A6CFF), Color(0xFF30236F), Color(0xFFD8D0FF)), Color(0xD90A1018), Color(0x668A6CFF), Color(0x3330236F), 12.dp, true, FontWeight.Bold, true, light = false, tile = 0, dockStyle = 0),
    AppTheme("world-wild-nature", "WILD NATURE", "Yabanıl doğa", Hues("WILD NATURE", Color(0xFF8BCB78), Color(0xFF28583B), Color(0xFFD7F0C8)), Color(0xD90A1018), Color(0x668BCB78), Color(0x3328583B), 16.dp, false, FontWeight.SemiBold, false, light = false, tile = 1, dockStyle = 1),
    AppTheme("world-living", "LIVING", "Sıcak yaşam alanları", Hues("LIVING", Color(0xFFE5A76B), Color(0xFF80512F), Color(0xFFFFE0B8)), Color(0xD90A1018), Color(0x66E5A76B), Color(0x3380512F), 20.dp, false, FontWeight.Medium, true, light = false, tile = 2, dockStyle = 2),
    AppTheme("world-nexus-tech", "NEXUS TECH", "Teknoloji ve yapay zekâ", Hues("NEXUS TECH", Color(0xFF39D7E8), Color(0xFF145A70), Color(0xFFC6F8FF)), Color(0xD90A1018), Color(0x6639D7E8), Color(0x33145A70), 24.dp, false, FontWeight.Bold, false, light = false, tile = 3, dockStyle = 0),
    AppTheme("world-ancient-world", "ANCIENT WORLD", "Tarih ve antik uygarlıklar", Hues("ANCIENT WORLD", Color(0xFFC9A66B), Color(0xFF76502D), Color(0xFFF0DDB7)), Color(0xD90A1018), Color(0x66C9A66B), Color(0x3376502D), 8.dp, true, FontWeight.SemiBold, true, light = false, tile = 0, dockStyle = 1),
    AppTheme("world-movie-studio", "MOVIE STUDIO", "Sinema stüdyosu", Hues("MOVIE STUDIO", Color(0xFFE85C54), Color(0xFF702B32), Color(0xFFFFD0C8)), Color(0xD90A1018), Color(0x66E85C54), Color(0x33702B32), 12.dp, false, FontWeight.Medium, false, light = false, tile = 1, dockStyle = 2),
    AppTheme("world-anime-world", "ANIME WORLD", "Özgün anime estetiği", Hues("ANIME WORLD", Color(0xFFF28CC8), Color(0xFF743A78), Color(0xFFFFD7F0)), Color(0xD90A1018), Color(0x66F28CC8), Color(0x33743A78), 16.dp, false, FontWeight.Bold, true, light = false, tile = 2, dockStyle = 0),
    AppTheme("world-gameverse", "GAMEVERSE", "Oyun evreni", Hues("GAMEVERSE", Color(0xFF79A8FF), Color(0xFF294A92), Color(0xFFD6E5FF)), Color(0xD90A1018), Color(0x6679A8FF), Color(0x33294A92), 20.dp, false, FontWeight.SemiBold, false, light = false, tile = 3, dockStyle = 1),
    AppTheme("world-art-gallery", "ART GALLERY", "Sanat galerisi", Hues("ART GALLERY", Color(0xFFE2C47D), Color(0xFF75613B), Color(0xFFFFF0C8)), Color(0xD90A1018), Color(0x66E2C47D), Color(0x3375613B), 24.dp, true, FontWeight.Medium, true, light = false, tile = 0, dockStyle = 2),
    AppTheme("world-love-story", "LOVE STORY", "Romantik atmosfer", Hues("LOVE STORY", Color(0xFFF28AA4), Color(0xFF873C59), Color(0xFFFFD6E0)), Color(0xD90A1018), Color(0x66F28AA4), Color(0x33873C59), 8.dp, false, FontWeight.Bold, false, light = false, tile = 1, dockStyle = 0),
    AppTheme("world-emotions", "EMOTIONS", "Duygular ve renkler", Hues("EMOTIONS", Color(0xFFA99AE8), Color(0xFF514A82), Color(0xFFE4DEFF)), Color(0xD90A1018), Color(0x66A99AE8), Color(0x33514A82), 12.dp, false, FontWeight.SemiBold, true, light = false, tile = 2, dockStyle = 1),
    AppTheme("world-ocean-deep", "OCEAN DEEP", "Derin okyanus", Hues("OCEAN DEEP", Color(0xFF48BBD0), Color(0xFF155B70), Color(0xFFC5F5FA)), Color(0xD90A1018), Color(0x6648BBD0), Color(0x33155B70), 16.dp, false, FontWeight.Medium, false, light = false, tile = 3, dockStyle = 2),
    AppTheme("world-landscape", "LANDSCAPE", "Manzara ve ufuk", Hues("LANDSCAPE", Color(0xFFD5A86D), Color(0xFF6D583F), Color(0xFFF4E0C4)), Color(0xD90A1018), Color(0x66D5A86D), Color(0x336D583F), 20.dp, true, FontWeight.Bold, true, light = false, tile = 0, dockStyle = 0),
    AppTheme("world-four-seasons", "FOUR SEASONS", "Dört mevsim", Hues("FOUR SEASONS", Color(0xFF8FC8A2), Color(0xFF3F6655), Color(0xFFD9F2E1)), Color(0xD90A1018), Color(0x668FC8A2), Color(0x333F6655), 24.dp, false, FontWeight.SemiBold, false, light = false, tile = 1, dockStyle = 1),
    AppTheme("world-dreamscape", "DREAMSCAPE", "Düşsel atmosfer", Hues("DREAMSCAPE", Color(0xFFB69CFF), Color(0xFF57458A), Color(0xFFE9DEFF)), Color(0xD90A1018), Color(0x66B69CFF), Color(0x3357458A), 8.dp, false, FontWeight.Medium, true, light = false, tile = 2, dockStyle = 2),
    AppTheme("world-cosmic-cinema", "COSMIC CINEMA", "Kozmik sinema vitrini", Hues("COSMIC CINEMA", Color(0xFFA58BFF), Color(0xFF463B82), Color(0xFFE2D8FF)), Color(0xD90A1018), Color(0x66A58BFF), Color(0x33463B82), 12.dp, false, FontWeight.Bold, false, light = false, tile = 3, dockStyle = 0),
    AppTheme("world-forest-retreat", "FOREST RETREAT", "Orman sığınağı", Hues("FOREST RETREAT", Color(0xFF7FB88A), Color(0xFF244D38), Color(0xFFD0EBD5)), Color(0xD90A1018), Color(0x667FB88A), Color(0x33244D38), 16.dp, true, FontWeight.SemiBold, true, light = false, tile = 0, dockStyle = 1),
    AppTheme("world-future-city", "FUTURE CITY", "Geleceğin şehri", Hues("FUTURE CITY", Color(0xFF54C9D9), Color(0xFF174D62), Color(0xFFC7F6FA)), Color(0xD90A1018), Color(0x6654C9D9), Color(0x33174D62), 20.dp, false, FontWeight.Medium, false, light = false, tile = 1, dockStyle = 2),
    AppTheme("world-imperial-history", "IMPERIAL HISTORY", "İmparatorluklar tarihi", Hues("IMPERIAL HISTORY", Color(0xFFD5B47A), Color(0xFF70512F), Color(0xFFF5E4C4)), Color(0xD90A1018), Color(0x66D5B47A), Color(0x3370512F), 24.dp, false, FontWeight.Bold, true, light = false, tile = 2, dockStyle = 0),
    AppTheme("world-anime-neon", "ANIME NEON", "Neon anime dünyası", Hues("ANIME NEON", Color(0xFFF06BC8), Color(0xFF692A78), Color(0xFFFFD5F4)), Color(0xD90A1018), Color(0x66F06BC8), Color(0x33692A78), 8.dp, false, FontWeight.SemiBold, false, light = false, tile = 3, dockStyle = 1),
    AppTheme("world-game-arena", "GAME ARENA", "Rekabetçi oyun arenası", Hues("GAME ARENA", Color(0xFFF28C58), Color(0xFF743B2B), Color(0xFFFFDCC8)), Color(0xD90A1018), Color(0x66F28C58), Color(0x33743B2B), 12.dp, true, FontWeight.Medium, true, light = false, tile = 0, dockStyle = 2),
    AppTheme("world-cinema-noir", "CINEMA NOIR", "Kara film estetiği", Hues("CINEMA NOIR", Color(0xFFB8BEC8), Color(0xFF414852), Color(0xFFE7EAF0)), Color(0xD90A1018), Color(0x66B8BEC8), Color(0x33414852), 16.dp, false, FontWeight.Bold, false, light = false, tile = 1, dockStyle = 0),
    AppTheme("world-modern-art", "MODERN ART", "Modern sanat", Hues("MODERN ART", Color(0xFFE6A2C4), Color(0xFF75445D), Color(0xFFF9DDEA)), Color(0xD90A1018), Color(0x66E6A2C4), Color(0x3375445D), 20.dp, false, FontWeight.SemiBold, true, light = false, tile = 2, dockStyle = 1),
    AppTheme("world-romance", "ROMANCE", "Zarif romantizm", Hues("ROMANCE", Color(0xFFD98FA7), Color(0xFF713C50), Color(0xFFF8D9E2)), Color(0xD90A1018), Color(0x66D98FA7), Color(0x33713C50), 24.dp, false, FontWeight.Medium, false, light = false, tile = 3, dockStyle = 2),
    AppTheme("world-blue-planet", "BLUE PLANET", "Mavi gezegen", Hues("BLUE PLANET", Color(0xFF5DA9E8), Color(0xFF234C78), Color(0xFFD4E9FF)), Color(0xD90A1018), Color(0x665DA9E8), Color(0x33234C78), 8.dp, true, FontWeight.Bold, true, light = false, tile = 0, dockStyle = 0),
    AppTheme("world-mountain-peak", "MOUNTAIN PEAK", "Dağ zirveleri", Hues("MOUNTAIN PEAK", Color(0xFFA6B9C7), Color(0xFF465B6A), Color(0xFFE0EAF0)), Color(0xD90A1018), Color(0x66A6B9C7), Color(0x33465B6A), 12.dp, false, FontWeight.SemiBold, false, light = false, tile = 1, dockStyle = 1),
    AppTheme("world-autumn-mood", "AUTUMN MOOD", "Sonbahar renkleri", Hues("AUTUMN MOOD", Color(0xFFD18A4D), Color(0xFF75482A), Color(0xFFF5D2A8)), Color(0xD90A1018), Color(0x66D18A4D), Color(0x3375482A), 16.dp, false, FontWeight.Medium, true, light = false, tile = 2, dockStyle = 2),
    AppTheme("world-winter-aurora", "WINTER AURORA", "Kutup ışıkları", Hues("WINTER AURORA", Color(0xFF83C7D9), Color(0xFF345B83), Color(0xFFD8F4FF)), Color(0xD90A1018), Color(0x6683C7D9), Color(0x33345B83), 20.dp, false, FontWeight.Bold, false, light = false, tile = 3, dockStyle = 0),
    AppTheme("world-spring-bloom", "SPRING BLOOM", "İlkbahar çiçekleri", Hues("SPRING BLOOM", Color(0xFFA6CF8B), Color(0xFF4D7545), Color(0xFFE2F3D6)), Color(0xD90A1018), Color(0x66A6CF8B), Color(0x334D7545), 24.dp, true, FontWeight.SemiBold, true, light = false, tile = 0, dockStyle = 1),
    AppTheme("world-summer-escape", "SUMMER ESCAPE", "Yaz ve sahil", Hues("SUMMER ESCAPE", Color(0xFFE6B96C), Color(0xFF79602F), Color(0xFFFFF0C8)), Color(0xD90A1018), Color(0x66E6B96C), Color(0x3379602F), 8.dp, false, FontWeight.Medium, false, light = false, tile = 1, dockStyle = 2),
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
                    Text(ThemeDesigns[baseTheme.id]?.let { "${it.accentMark}  ${displayTitle.uppercase()}" } ?: displayTitle, color = if (baseTheme.id == "midnight") Ink.text else panelTheme.hues.a, fontSize = if (ThemeDesigns.containsKey(baseTheme.id)) 11.sp else 12.sp, fontWeight = FontWeight.Bold, letterSpacing = if (ThemeDesigns.containsKey(baseTheme.id)) 1.6.sp else 0.sp, modifier = Modifier.weight(1f), maxLines = 1)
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
