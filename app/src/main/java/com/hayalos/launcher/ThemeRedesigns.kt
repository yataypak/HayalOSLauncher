package com.hayalos.launcher

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 22 ayrı Smart TV ana ekranı. Her tasarım farklı gezinme hiyerarşisi,
 * içerik önceliği ve ekran yerleşimi kullanır. İlk iki ana tema bu yönlendirmenin dışındadır.
 */
@Composable
fun ThemeRedesignHome(ui: UiCtx, theme: AppTheme) {
    when (theme.id) {
        "aether" -> StarwayHome(ui)
        "tvos26" -> GlassGardenHome(ui)
        "noirluxe" -> NightJewelHome(ui)
        "studio" -> LightStudioHome(ui)
        "obsidian" -> ObsidianThroneHome(ui)
        "cyber" -> NeonHorizonHome(ui)
        "quantum" -> SunCrownHome(ui)
        "aurora" -> PolarLightHome(ui)
        "sunset" -> EmberHome(ui)
        "ocean" -> BlueDepthHome(ui)
        "crimson" -> RubyNightHome(ui)
        "sakura" -> CherryBreezeHome(ui)
        "horizon" -> CitySilhouetteHome(ui)
        "atlas" -> TitaniumArmorHome(ui)
        "zen" -> GreenOasisHome(ui)
        "cinema" -> PurpleDuskHome(ui)
        "vatan" -> RedBannerHome(ui)
        "appletv" -> PearlPalaceHome(ui)
        "webos" -> ColorPrismHome(ui)
        "googletv" -> MosaicGardenHome(ui)
        "firetv" -> SparkHome(ui)
        "tizen" -> LightBeamHome(ui)
        else -> StarwayHome(ui)
    }
}

private fun themeCategories(themeId: String): List<String> = when (themeId) {
    "aether" -> listOf("Galaksi", "Yıldızlar", "Görevler")
    "tvos26" -> listOf("İzle", "Kanallar", "Kütüphane")
    "noirluxe" -> listOf("Seçkinler", "Müzik", "Koleksiyon")
    "studio" -> listOf("Çalışma", "Araçlar", "Düzen")
    "obsidian" -> listOf("Merkez", "Sistem", "Kısayollar")
    "cyber" -> listOf("Oyunlar", "Performans", "Yayın")
    "quantum" -> listOf("Keşif", "Gündem", "Yaşam")
    "aurora" -> listOf("Doğa", "Günlük", "Rotalar")
    "sunset" -> listOf("Canlı", "Trend", "Favoriler")
    "ocean" -> listOf("Filmler", "Diziler", "Devam et")
    "crimson" -> listOf("Uygulamalar", "Kontrol", "Son açılan")
    "sakura" -> listOf("Günün seçkisi", "Rahatla", "Koleksiyon")
    "horizon" -> listOf("Şehir", "Bilgi", "Servisler")
    "atlas" -> listOf("Sistem", "Cihazlar", "Araçlar")
    "zen" -> listOf("Günlük", "Huzur", "Kısayollar")
    "cinema" -> listOf("Filmler", "Diziler", "Fragmanlar")
    "vatan" -> listOf("Canlı yayın", "Uygulamalar", "Favoriler")
    "appletv" -> listOf("İzlemeye devam", "Orijinaller", "Kütüphane")
    "webos" -> listOf("Uygulamalar", "Girişler", "İçerikler")
    "googletv" -> listOf("Sizin için", "Filmler", "Diziler")
    "firetv" -> listOf("Keşfet", "Oyunlar", "Uygulamalar")
    "tizen" -> listOf("TV", "Kaynaklar", "Uygulamalar")
    else -> listOf("Keşfet", "Canlı", "Favoriler")
}

private fun themeFrameMetrics(themeId: String): Triple<Dp, Dp, Dp> = when (themeId) {
    "aether" -> Triple(24.dp, 14.dp, 10.dp)
    "tvos26" -> Triple(30.dp, 16.dp, 12.dp)
    "noirluxe" -> Triple(20.dp, 12.dp, 8.dp)
    "studio" -> Triple(22.dp, 12.dp, 9.dp)
    "obsidian" -> Triple(16.dp, 10.dp, 8.dp)
    "cyber" -> Triple(14.dp, 10.dp, 7.dp)
    "quantum" -> Triple(26.dp, 14.dp, 11.dp)
    "aurora" -> Triple(28.dp, 16.dp, 11.dp)
    "sunset" -> Triple(22.dp, 12.dp, 9.dp)
    "ocean" -> Triple(24.dp, 14.dp, 10.dp)
    "crimson" -> Triple(16.dp, 10.dp, 7.dp)
    "sakura" -> Triple(30.dp, 16.dp, 12.dp)
    "horizon" -> Triple(18.dp, 12.dp, 8.dp)
    "atlas" -> Triple(14.dp, 10.dp, 7.dp)
    "zen" -> Triple(32.dp, 18.dp, 14.dp)
    "cinema" -> Triple(18.dp, 10.dp, 8.dp)
    "vatan" -> Triple(20.dp, 12.dp, 9.dp)
    "appletv" -> Triple(30.dp, 16.dp, 12.dp)
    "webos" -> Triple(18.dp, 12.dp, 8.dp)
    "googletv" -> Triple(22.dp, 12.dp, 9.dp)
    "firetv" -> Triple(16.dp, 10.dp, 7.dp)
    "tizen" -> Triple(24.dp, 14.dp, 10.dp)
    else -> Triple(24.dp, 14.dp, 10.dp)
}

private fun themeHeroShape(themeId: String): androidx.compose.ui.graphics.Shape = when (themeId) {
    "aether" -> RoundedCornerShape(28.dp)
    "tvos26" -> RoundedCornerShape(34.dp)
    "noirluxe" -> androidx.compose.foundation.shape.CutCornerShape(8.dp)
    "studio" -> RoundedCornerShape(topStart = 26.dp, topEnd = 8.dp, bottomStart = 8.dp, bottomEnd = 26.dp)
    "obsidian" -> androidx.compose.foundation.shape.CutCornerShape(4.dp)
    "cyber" -> androidx.compose.foundation.shape.CutCornerShape(12.dp)
    "quantum" -> RoundedCornerShape(topStart = 30.dp, topEnd = 6.dp, bottomStart = 6.dp, bottomEnd = 30.dp)
    "aurora" -> RoundedCornerShape(32.dp)
    "sunset" -> androidx.compose.foundation.shape.CutCornerShape(18.dp)
    "ocean" -> RoundedCornerShape(24.dp)
    "crimson" -> androidx.compose.foundation.shape.CutCornerShape(6.dp)
    "sakura" -> RoundedCornerShape(36.dp)
    "horizon" -> RoundedCornerShape(10.dp)
    "atlas" -> androidx.compose.foundation.shape.CutCornerShape(5.dp)
    "zen" -> RoundedCornerShape(40.dp)
    "cinema" -> androidx.compose.foundation.shape.CutCornerShape(3.dp)
    "vatan" -> RoundedCornerShape(14.dp)
    "appletv" -> RoundedCornerShape(32.dp)
    "webos" -> androidx.compose.foundation.shape.CutCornerShape(topStart = 18.dp, topEnd = 4.dp, bottomStart = 4.dp, bottomEnd = 18.dp)
    "googletv" -> RoundedCornerShape(18.dp)
    "firetv" -> androidx.compose.foundation.shape.CutCornerShape(9.dp)
    "tizen" -> RoundedCornerShape(topStart = 24.dp, topEnd = 10.dp, bottomStart = 10.dp, bottomEnd = 24.dp)
    else -> RoundedCornerShape(22.dp)
}

@Composable
private fun ScreenFrame(ui: UiCtx, title: String, subtitle: String, content: @Composable ColumnScope.() -> Unit) {
    val theme = LocalTheme.current
    val h = theme.hues
    val metrics = themeFrameMetrics(theme.id)
    Column(Modifier.fillMaxSize().padding(horizontal = metrics.first, vertical = metrics.second), verticalArrangement = Arrangement.spacedBy(metrics.third)) {
        Row(Modifier.fillMaxWidth().height(38.dp).focusGroup(), verticalAlignment = Alignment.CenterVertically) {
            BrandMark(30.dp)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, color = h.a, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                Text(subtitle, color = Ink.muted, fontSize = 8.sp, maxLines = 1)
            }
            Spacer(Modifier.weight(1f))
            GlassButton("Favoriler", Icons.Rounded.Star, Modifier.height(32.dp)) { ui.goApps("Favoriler") }
            GlassButton("Uygulamalar", Icons.Rounded.Apps, Modifier.height(32.dp)) { ui.goApps("Tümü") }
            GlassButton("Medya", Icons.Rounded.PlayArrow, Modifier.height(32.dp)) { ui.go("nowplaying") }
            GlassButton("Ayarlar", Icons.Rounded.Settings, Modifier.height(32.dp)) { ui.go("settings") }
            StatusIcons(ui)
        }
        Row(Modifier.fillMaxWidth().height(30.dp).focusGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("KATEGORİ", color = h.a.copy(alpha = .82f), fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
            themeCategories(theme.id).forEachIndexed { index, category ->
                GlassButton(category, Icons.Rounded.Apps, Modifier.height(27.dp)) {
                    when (index) {
                        0 -> ui.goApps("Tümü")
                        1 -> ui.go("nowplaying")
                        else -> ui.goApps("Favoriler")
                    }
                }
            }
            Spacer(Modifier.weight(1f))
        }
        content(this)
    }
}

@Composable
private fun HeroSurface(ui: UiCtx, title: String, detail: String, action: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val theme = LocalTheme.current
    val h = theme.hues
    val shape = themeHeroShape(theme.id)
    val motion = tvTileMotion(theme.id)
    val featuredApp = ui.top.firstOrNull() ?: ui.apps.firstOrNull()
    FocusBox(modifier, shape, onClick = onClick) { focused ->
        val focusScale by animateFloatAsState(if (focused) motion.scale else 1f, animationSpec = tween(motion.duration), label = "hero-focus-scale")
        val focusLift by animateFloatAsState(if (focused) -motion.lift else 0f, animationSpec = tween(motion.duration), label = "hero-focus-lift")
        Box(
            Modifier.fillMaxSize().graphicsLayer { scaleX = focusScale; scaleY = focusScale; translationY = focusLift * density }
                .clip(shape)
                .border(if (focused) 2.dp else 1.dp, h.a.copy(alpha = if (focused) .95f else .22f), shape)
                .background(Brush.linearGradient(listOf(h.a.copy(alpha = if (focused) .38f else .22f), h.b.copy(alpha = .16f), Color(0xFF0A1020))))
        ) {
            if (featuredApp != null) {
                Image(
                    featuredApp.icon,
                    contentDescription = featuredApp.label,
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 24.dp).size(104.dp)
                        .graphicsLayer { alpha = if (focused) 1f else .76f; scaleX = if (focused) 1.06f else 1f; scaleY = if (focused) 1.06f else 1f }
                )
            }
            Column(Modifier.align(Alignment.CenterStart).padding(20.dp).fillMaxWidth(.72f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("ÖNE ÇIKAN • HAYALOS TV", color = h.a, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text(title, color = Ink.text, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2)
                Text(detail, color = Ink.muted, fontSize = 10.sp, maxLines = 2)
                if (featuredApp != null) Text("Hızlı erişim: ${featuredApp.label}", color = Ink.text.copy(alpha = .82f), fontSize = 9.sp, maxLines = 1)
                Text("▶  $action", color = h.a, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AppShelf(ui: UiCtx, title: String, apps: List<TvApp>, modifier: Modifier = Modifier, iconSize: androidx.compose.ui.unit.Dp = 46.dp) {
    val normalizedTitle = title.lowercase()
    val visibilityKey = when {
        listOf("favor", "koleksiyon", "seçki", "sık kullandık", "seçtikler").any { it in normalizedTitle } -> "favorites"
        listOf("son açılan", "son kullanılan", "son uygulama").any { it in normalizedTitle } -> "recent"
        else -> null
    }
    if (visibilityKey == null || widgetEnabled(ui.cfg, visibilityKey)) {
        AppRowPanel(ui, title, apps, "Uygulamalar burada görünecek.", modifier, iconSize, "Tümünü gör") {
            ui.goApps(if (visibilityKey == "favorites") "Favoriler" else "Tümü")
        }
    }
}

@Composable
private fun BottomDock(ui: UiCtx, height: androidx.compose.ui.unit.Dp = 54.dp) {
    if (ui.cfg.wDock.value) DockBar(ui, Modifier.fillMaxWidth().height(height), 36.dp)
}

@Composable
private fun StarwayHome(ui: UiCtx) = ScreenFrame(ui, "YILDIZ YOLU", "Uzayın derinliğinde kişisel eğlence merkezi") {
    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1.7f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            HeroSurface(ui, "Keşfetmeye hazır mısın?", "Film, dizi ve uygulamalar tek bir yıldız haritasında.", "Keşfet", Modifier.weight(1f).fillMaxWidth()) { ui.goApps("Tümü") }
            AppShelf(ui, "Yıldızların • Favoriler", ui.favorites, Modifier.fillMaxWidth().height(104.dp))
        }
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (widgetEnabled(ui.cfg, "clock")) ClockBlock(ui, 42.sp, Modifier.fillMaxWidth(), 10.sp)
            if (widgetEnabled(ui.cfg, "weather")) WeatherPanel(ui, Modifier.weight(1f).fillMaxWidth())
            if (widgetEnabled(ui.cfg, "quick")) QuickPanel(ui, Modifier.fillMaxWidth())
        }
    }
    BottomDock(ui)
}

@Composable
private fun GlassGardenHome(ui: UiCtx) = ScreenFrame(ui, "CAM BAHÇE", "Şeffaf katmanlar • sade ve akıcı gezinme") {
    if (widgetEnabled(ui.cfg, "clock") || widgetEnabled(ui.cfg, "weather")) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (widgetEnabled(ui.cfg, "clock")) ClockBlock(ui, 32.sp, Modifier.weight(1f), 9.sp)
        if (widgetEnabled(ui.cfg, "weather")) WeatherPanel(ui, Modifier.width(220.dp).height(76.dp))
    }
    HeroSurface(ui, "Sizin için seçtiklerimiz", "İzlemeye kaldığınız yerden devam edin.", "Devam et", Modifier.fillMaxWidth().weight(1f)) { ui.go("continue") }
    AppShelf(ui, "Uygulamalar", ui.top + ui.favorites, Modifier.fillMaxWidth().height(108.dp), 50.dp)
    BottomDock(ui, 50.dp)
}

@Composable
private fun NightJewelHome(ui: UiCtx) = ScreenFrame(ui, "GECE MÜCEVHERİ", "OLED siyahı üzerinde seçkin ve sakin TV deneyimi") {
    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(greeting().uppercase(), color = LocalTheme.current.hues.a, fontSize = 10.sp, letterSpacing = 3.sp)
            if (widgetEnabled(ui.cfg, "clock")) ClockBlock(ui, 76.sp, Modifier.fillMaxWidth(), 12.sp, shadow = true)
            Text("EĞLENCE, ZARİF BİR DOKUNUŞLA", color = Ink.muted, fontSize = 9.sp, letterSpacing = 1.5.sp)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            HeroSurface(ui, "Öne çıkan içerik", "Bu akşam ne izlemek istersiniz?", "Kütüphaneyi aç", Modifier.fillMaxWidth().weight(1f)) { ui.goApps("Tümü") }
            if (widgetEnabled(ui.cfg, "media")) MediaPanel(ui, Modifier.fillMaxWidth().height(84.dp))
            if (widgetEnabled(ui.cfg, "weather")) WeatherPanel(ui, Modifier.fillMaxWidth().height(70.dp))
        }
    }
    AppShelf(ui, "Değerli koleksiyonunuz", ui.favorites, Modifier.fillMaxWidth().height(100.dp))
    BottomDock(ui)
}

@Composable
private fun LightStudioHome(ui: UiCtx) = ScreenFrame(ui, "IŞIK ATÖLYESİ", "Kişisel TV çalışma alanınız • düzenlenebilir kartlar") {
    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HeroSurface(ui, "Kendi alanını oluştur", "Favorilerini, araçlarını ve içeriklerini bir arada tut.", "Düzenle", Modifier.fillMaxWidth().weight(1f)) { ui.go("widgets") }
            if (widgetEnabled(ui.cfg, "favorites")) AppShelf(ui, "Favoriler", ui.favorites, Modifier.fillMaxWidth().height(105.dp))
        }
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (widgetEnabled(ui.cfg, "clock")) ClockBlock(ui, 36.sp, Modifier.fillMaxWidth().height(80.dp))
            if (widgetEnabled(ui.cfg, "weather")) WeatherPanel(ui, Modifier.weight(1f).fillMaxWidth())
            if (widgetEnabled(ui.cfg, "system")) SystemPanel(ui, Modifier.fillMaxWidth().height(90.dp))
        }
    }
    BottomDock(ui)
}

@Composable
private fun ObsidianThroneHome(ui: UiCtx) = ScreenFrame(ui, "OBSİDYEN TAHTI", "Güçlü kontrast • geniş odak alanları") {
    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.width(190.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HeroSurface(ui, "ANA SAYFA", "Kütüphanenize geçin.", "Aç", Modifier.fillMaxWidth().weight(1f)) { ui.goApps("Tümü") }
            if (widgetEnabled(ui.cfg, "quick")) QuickPanel(ui, Modifier.fillMaxWidth())
        }
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            AppShelf(ui, "Sık kullandıklarınız", ui.favorites, Modifier.fillMaxWidth().height(112.dp), 52.dp)
            AppShelf(ui, "Son açılanlar", ui.recents, Modifier.fillMaxWidth().height(112.dp), 48.dp)
            if (widgetEnabled(ui.cfg, "media")) MediaPanel(ui, Modifier.fillMaxWidth().weight(1f))
        }
    }
    BottomDock(ui)
}

@Composable
private fun NeonHorizonHome(ui: UiCtx) = ScreenFrame(ui, "NEON UFUK", "Hızlı erişim • oyun ve uygulama odaklı arayüz") {
    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1.4f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HeroSurface(ui, "OYUN MODU", "Oyunlarınıza ve performans araçlarına anında ulaşın.", "Uygulamaları aç", Modifier.fillMaxWidth().weight(1f)) { ui.goApps("Tümü") }
            AppShelf(ui, "Hızlı başlat", ui.top + ui.favorites, Modifier.fillMaxWidth().height(100.dp), 42.dp)
        }
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (widgetEnabled(ui.cfg, "system")) SystemPanel(ui, Modifier.fillMaxWidth().height(100.dp))
            if (widgetEnabled(ui.cfg, "recent")) AppShelf(ui, "Son kullanılanlar", ui.recents, Modifier.fillMaxWidth().weight(1f))
            if (widgetEnabled(ui.cfg, "quick")) QuickPanel(ui, Modifier.fillMaxWidth())
        }
    }
    BottomDock(ui, 48.dp)
}

@Composable
private fun SunCrownHome(ui: UiCtx) = ScreenFrame(ui, "GÜNEŞ TACI", "Öne çıkan içerikler ve kişisel öneriler") {
    HeroSurface(ui, "Bugünün seçkisi", "En sevdiğiniz uygulamalara ve içeriklere tek noktadan ulaşın.", "Keşfet", Modifier.fillMaxWidth().weight(1f)) { ui.goApps("Tümü") }
    Row(Modifier.fillMaxWidth().height(116.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        if (widgetEnabled(ui.cfg, "clock")) ClockBlock(ui, 38.sp, Modifier.weight(1f), 9.sp)
        if (widgetEnabled(ui.cfg, "weather")) WeatherPanel(ui, Modifier.weight(1f).fillMaxHeight())
        if (widgetEnabled(ui.cfg, "prayer")) PrayerPanel(ui, Modifier.weight(1f).fillMaxHeight())
    }
    AppShelf(ui, "Kişisel seçkiler", ui.favorites, Modifier.fillMaxWidth().height(100.dp))
    BottomDock(ui)
}

@Composable
private fun PolarLightHome(ui: UiCtx) = ScreenFrame(ui, "KUTUP IŞIĞI", "Yumuşak geçişler • ferah ve dengeli görünüm") {
    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1.2f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (widgetEnabled(ui.cfg, "clock")) ClockBlock(ui, 58.sp, Modifier.fillMaxWidth().height(110.dp), 11.sp)
            HeroSurface(ui, "İyi akşamlar", "Dinlenmek için bir şeyler seçin.", "İzlemeye başla", Modifier.fillMaxWidth().weight(1f)) { ui.goApps("Tümü") }
            AppShelf(ui, "Favoriler", ui.favorites, Modifier.fillMaxWidth().height(100.dp))
        }
        Column(Modifier.weight(.8f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            if (widgetEnabled(ui.cfg, "weather")) WeatherPanel(ui, Modifier.weight(1f).fillMaxWidth(), forecast = true)
            if (widgetEnabled(ui.cfg, "prayer")) PrayerPanel(ui, Modifier.weight(1f).fillMaxWidth())
        }
    }
    BottomDock(ui)
}

@Composable
private fun EmberHome(ui: UiCtx) = ScreenFrame(ui, "KOR ATEŞİ", "Canlı içerik akışı • güçlü yatay keşif") {
    if (widgetEnabled(ui.cfg, "news")) BreakingNewsTicker(ui, Modifier.fillMaxWidth())
    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        HeroSurface(ui, "Şimdi keşfet", "Yeni içerikler, favori uygulamalar ve canlı akışlar.", "Tüm uygulamalar", Modifier.weight(1.5f).fillMaxHeight()) { ui.goApps("Tümü") }
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (widgetEnabled(ui.cfg, "media")) MediaPanel(ui, Modifier.fillMaxWidth().weight(1f))
            if (widgetEnabled(ui.cfg, "weather")) WeatherPanel(ui, Modifier.fillMaxWidth())
            if (widgetEnabled(ui.cfg, "quick")) QuickPanel(ui, Modifier.fillMaxWidth())
        }
    }
    AppShelf(ui, "Sıcak favoriler", ui.favorites, Modifier.fillMaxWidth().height(96.dp))
    BottomDock(ui)
}

@Composable
private fun BlueDepthHome(ui: UiCtx) = ScreenFrame(ui, "MAVİ DERİNLİK", "Derin mavi • içerik kütüphanesi merkezli düzen") {
    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HeroSurface(ui, "İzlemeye devam et", "Kaldığınız yerden sürdürün.", "Devam et", Modifier.fillMaxWidth().weight(1f)) { ui.go("continue") }
            if (widgetEnabled(ui.cfg, "recent")) AppShelf(ui, "Son uygulamalar", ui.recents, Modifier.fillMaxWidth().height(96.dp))
        }
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (widgetEnabled(ui.cfg, "media")) MediaPanel(ui, Modifier.fillMaxWidth().weight(1f))
            if (widgetEnabled(ui.cfg, "weather")) WeatherPanel(ui, Modifier.fillMaxWidth().height(90.dp))
        }
    }
    AppShelf(ui, "Uygulama iskelesi", ui.favorites + ui.top, Modifier.fillMaxWidth().height(105.dp))
    BottomDock(ui)
}

@Composable
private fun RubyNightHome(ui: UiCtx) = ScreenFrame(ui, "YAKUT GECE", "Kırmızı vurgu • güçlü odak ve net hiyerarşi") {
    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.weight(1.25f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HeroSurface(ui, "Favori dünyanız", "En sık kullandığınız uygulamalar bir adım uzakta.", "Favorileri aç", Modifier.fillMaxWidth().weight(1f)) { ui.goApps("Favoriler") }
            AppShelf(ui, "Favoriler", ui.favorites, Modifier.fillMaxWidth().height(106.dp))
        }
        Column(Modifier.weight(.85f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (widgetEnabled(ui.cfg, "clock")) ClockBlock(ui, 40.sp, Modifier.fillMaxWidth().height(100.dp))
            if (widgetEnabled(ui.cfg, "prayer")) PrayerPanel(ui, Modifier.weight(1f).fillMaxWidth())
            if (widgetEnabled(ui.cfg, "system")) SystemPanel(ui, Modifier.fillMaxWidth().height(90.dp))
        }
    }
    BottomDock(ui)
}

@Composable
private fun CherryBreezeHome(ui: UiCtx) = ScreenFrame(ui, "KİRAZ ESİNTİSİ", "Hafif, sade ve büyük odak kartları") {
    Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HeroSurface(ui, "Merhaba", "Bugün ne izlemek istersiniz?", "Keşfet", Modifier.weight(1.2f).fillMaxHeight()) { ui.goApps("Tümü") }
            Column(Modifier.weight(.8f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (widgetEnabled(ui.cfg, "clock")) ClockBlock(ui, 44.sp, Modifier.fillMaxWidth().weight(1f))
                if (widgetEnabled(ui.cfg, "weather")) WeatherPanel(ui, Modifier.fillMaxWidth().weight(1f))
            }
        }
        AppShelf(ui, "Sizin uygulamalarınız", ui.favorites + ui.top, Modifier.fillMaxWidth().height(108.dp), 50.dp)
    }
    BottomDock(ui)
}

@Composable
private fun CitySilhouetteHome(ui: UiCtx) = ScreenFrame(ui, "KENT SİLÜETİ", "Mimari ızgara • bilgi ve uygulamalar dengede") {
    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth().height(104.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (widgetEnabled(ui.cfg, "clock")) ClockBlock(ui, 34.sp, Modifier.weight(1f), 9.sp)
                if (widgetEnabled(ui.cfg, "weather")) WeatherPanel(ui, Modifier.weight(1f).fillMaxHeight())
            }
            HeroSurface(ui, "Şehrin ritmi, evinizin ekranında", "Günün araçlarına ve eğlenceye hızlı geçiş.", "Başla", Modifier.fillMaxWidth().weight(1f)) { ui.goApps("Tümü") }
            AppShelf(ui, "Uygulama sırası", ui.favorites, Modifier.fillMaxWidth().height(94.dp))
        }
        Column(Modifier.width(220.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (widgetEnabled(ui.cfg, "prayer")) PrayerPanel(ui, Modifier.weight(1f).fillMaxWidth())
            if (widgetEnabled(ui.cfg, "system")) SystemPanel(ui, Modifier.fillMaxWidth().height(100.dp))
            if (widgetEnabled(ui.cfg, "quick")) QuickPanel(ui, Modifier.fillMaxWidth())
        }
    }
    BottomDock(ui)
}

@Composable
private fun TitaniumArmorHome(ui: UiCtx) = ScreenFrame(ui, "TİTANYUM ZIRH", "Keskin çizgiler • kompakt ve verimli TV paneli") {
    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.width(170.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (widgetEnabled(ui.cfg, "clock")) ClockBlock(ui, 34.sp, Modifier.fillMaxWidth().height(86.dp))
            if (widgetEnabled(ui.cfg, "system")) SystemPanel(ui, Modifier.weight(1f).fillMaxWidth())
            if (widgetEnabled(ui.cfg, "quick")) QuickPanel(ui, Modifier.fillMaxWidth())
        }
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AppShelf(ui, "Hızlı erişim", ui.favorites + ui.top, Modifier.fillMaxWidth().height(110.dp), 48.dp)
            HeroSurface(ui, "Kontrol merkezi", "Sisteminizi ve içeriklerinizi tek ekrandan yönetin.", "Aç", Modifier.fillMaxWidth().weight(1f)) { ui.go("settings") }
            if (widgetEnabled(ui.cfg, "recent")) AppShelf(ui, "Son açılanlar", ui.recents, Modifier.fillMaxWidth().height(92.dp))
        }
    }
    BottomDock(ui, 48.dp)
}

@Composable
private fun GreenOasisHome(ui: UiCtx) = ScreenFrame(ui, "YEŞİL VAHA", "Dingin ana ekran • az öğe, kolay erişim") {
    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(Modifier.fillMaxWidth(.86f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (widgetEnabled(ui.cfg, "clock")) ClockBlock(ui, 64.sp, Modifier.fillMaxWidth(), 12.sp)
            Text(greeting(), color = LocalTheme.current.hues.a, fontSize = 12.sp, letterSpacing = 2.sp)
            HeroSurface(ui, "Sakinliğin keyfini çıkarın", "Favori uygulamanıza geçin veya yeni bir şey keşfedin.", "Keşfet", Modifier.fillMaxWidth().height(116.dp)) { ui.goApps("Tümü") }
            AppShelf(ui, "Seçtikleriniz", ui.favorites, Modifier.fillMaxWidth().height(100.dp))
        }
    }
    BottomDock(ui)
}

@Composable
private fun PurpleDuskHome(ui: UiCtx) = ScreenFrame(ui, "MOR ALACAKARANLIK", "Sinema salonu düzeni • geniş içerik vitrini") {
    HeroSurface(ui, "Bu akşamın filmi", "Büyük ekranda sürükleyici bir deneyime hazır olun.", "Medya merkezini aç", Modifier.fillMaxWidth().weight(1f)) { ui.go("media") }
    Row(Modifier.fillMaxWidth().height(112.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (widgetEnabled(ui.cfg, "media")) MediaPanel(ui, Modifier.weight(1.1f).fillMaxHeight())
        if (widgetEnabled(ui.cfg, "clock")) ClockBlock(ui, 38.sp, Modifier.weight(.8f), 9.sp)
        if (widgetEnabled(ui.cfg, "weather")) WeatherPanel(ui, Modifier.weight(1f).fillMaxHeight())
    }
    AppShelf(ui, "Eğlence uygulamaları", ui.favorites + ui.top, Modifier.fillMaxWidth().height(100.dp))
    BottomDock(ui)
}

@Composable
private fun RedBannerHome(ui: UiCtx) = ScreenFrame(ui, "KIZIL SANCAK", "Güçlü ve net • uzaktan kumanda için geniş hedefler") {
    HeroSurface(ui, "HAYALOS'A HOŞ GELDİNİZ", "Tüm uygulamalarınız ve günlük araçlarınız burada.", "Uygulamaları aç", Modifier.fillMaxWidth().weight(1f)) { ui.goApps("Tümü") }
    Row(Modifier.fillMaxWidth().height(116.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (widgetEnabled(ui.cfg, "favorites")) AppShelf(ui, "Favoriler", ui.favorites, Modifier.weight(1.4f).fillMaxHeight(), 48.dp)
        if (widgetEnabled(ui.cfg, "recent")) AppShelf(ui, "Son kullanılanlar", ui.recents, Modifier.weight(1f).fillMaxHeight(), 42.dp)
    }
    BottomDock(ui)
}

@Composable
private fun PearlPalaceHome(ui: UiCtx) = ScreenFrame(ui, "İNCİ SARAYI", "Premium keşif • temiz tipografi ve ferah alan") {
    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1.3f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            HeroSurface(ui, "Sizin için", "Kaldığınız yerden devam edin ve yeni içerikler keşfedin.", "Devam et", Modifier.fillMaxWidth().weight(1f)) { ui.go("continue") }
            AppShelf(ui, "Favori uygulamalar", ui.favorites, Modifier.fillMaxWidth().height(104.dp), 50.dp)
        }
        Column(Modifier.weight(.7f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            if (widgetEnabled(ui.cfg, "clock")) ClockBlock(ui, 42.sp, Modifier.fillMaxWidth().height(94.dp))
            if (widgetEnabled(ui.cfg, "weather")) WeatherPanel(ui, Modifier.weight(1f).fillMaxWidth())
            if (widgetEnabled(ui.cfg, "quick")) QuickPanel(ui, Modifier.fillMaxWidth())
        }
    }
    BottomDock(ui)
}

@Composable
private fun ColorPrismHome(ui: UiCtx) = ScreenFrame(ui, "RENK PRİZMASI", "Uygulama odaklı • canlı renk blokları ve hızlı geçiş") {
    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AppShelf(ui, "Uygulamalarım", ui.apps.take(12), Modifier.fillMaxWidth().weight(1f), 52.dp)
            AppShelf(ui, "Favoriler", ui.favorites, Modifier.fillMaxWidth().height(96.dp))
        }
        Column(Modifier.weight(.8f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HeroSurface(ui, "Keşfet", "Yeni uygulamalar ve eğlence.", "Tümünü aç", Modifier.fillMaxWidth().weight(1f)) { ui.goApps("Tümü") }
            if (widgetEnabled(ui.cfg, "weather")) WeatherPanel(ui, Modifier.fillMaxWidth().height(88.dp))
            if (widgetEnabled(ui.cfg, "clock")) ClockBlock(ui, 36.sp, Modifier.fillMaxWidth().height(82.dp))
        }
    }
    BottomDock(ui)
}

@Composable
private fun MosaicGardenHome(ui: UiCtx) = ScreenFrame(ui, "MOZAİK BAHÇE", "Keşif panosu • farklı boyutlarda bilgi kartları") {
    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HeroSurface(ui, "Keşfet", "Sizin için hazırlanan içerikler.", "Aç", Modifier.fillMaxWidth().weight(1f)) { ui.goApps("Tümü") }
            if (widgetEnabled(ui.cfg, "favorites")) AppShelf(ui, "Favoriler", ui.favorites, Modifier.fillMaxWidth().height(94.dp))
        }
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (widgetEnabled(ui.cfg, "clock")) ClockBlock(ui, 30.sp, Modifier.weight(1f), 8.sp)
                if (widgetEnabled(ui.cfg, "weather")) WeatherPanel(ui, Modifier.weight(1f).fillMaxHeight())
            }
            if (widgetEnabled(ui.cfg, "media")) MediaPanel(ui, Modifier.fillMaxWidth().weight(1f))
            if (widgetEnabled(ui.cfg, "system")) SystemPanel(ui, Modifier.fillMaxWidth().height(82.dp))
        }
    }
    BottomDock(ui)
}

@Composable
private fun SparkHome(ui: UiCtx) = ScreenFrame(ui, "KIVILCIM", "Hızlı yayın • canlı TV ve uygulama kısayolları") {
    if (widgetEnabled(ui.cfg, "news")) BreakingNewsTicker(ui, Modifier.fillMaxWidth())
    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.weight(1.4f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HeroSurface(ui, "Canlı eğlence", "Yayın, video ve oyun uygulamalarınıza geçin.", "Başlat", Modifier.fillMaxWidth().weight(1f)) { ui.goApps("Tümü") }
            AppShelf(ui, "Hızlı başlatıcı", ui.favorites + ui.top, Modifier.fillMaxWidth().height(100.dp))
        }
        Column(Modifier.weight(.8f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (widgetEnabled(ui.cfg, "clock")) ClockBlock(ui, 38.sp, Modifier.fillMaxWidth().height(86.dp))
            if (widgetEnabled(ui.cfg, "quick")) QuickPanel(ui, Modifier.fillMaxWidth())
            if (widgetEnabled(ui.cfg, "system")) SystemPanel(ui, Modifier.weight(1f).fillMaxWidth())
        }
    }
    BottomDock(ui, 48.dp)
}

@Composable
private fun LightBeamHome(ui: UiCtx) = ScreenFrame(ui, "IŞIK HÜZMESİ", "Dengeli akıllı TV paneli • kolay erişilebilir bölümler") {
    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth().height(104.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (widgetEnabled(ui.cfg, "clock")) ClockBlock(ui, 34.sp, Modifier.weight(1f), 8.sp)
                if (widgetEnabled(ui.cfg, "weather")) WeatherPanel(ui, Modifier.weight(1f).fillMaxHeight())
            }
            AppShelf(ui, "Uygulamalar", ui.favorites + ui.top, Modifier.fillMaxWidth().weight(1f), 48.dp)
        }
        Column(Modifier.width(220.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HeroSurface(ui, "Kontrol", "TV deneyiminizi yönetin.", "Ayarlar", Modifier.fillMaxWidth().weight(1f)) { ui.go("settings") }
            if (widgetEnabled(ui.cfg, "prayer")) PrayerPanel(ui, Modifier.fillMaxWidth().weight(1f))
            if (widgetEnabled(ui.cfg, "quick")) QuickPanel(ui, Modifier.fillMaxWidth())
        }
    }
    BottomDock(ui)
}
