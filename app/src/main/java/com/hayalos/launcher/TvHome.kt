package com.hayalos.launcher

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * One consistent 16:9 TV home, replacing the old collection of phone-like theme layouts.
 * Navigation, spotlight, app rails, widgets and dock follow the remote-first TV Launcher pattern.
 */
@Composable
fun ReferenceTvHome(ui: UiCtx, theme: AppTheme) {
    HayalTvHome(ui, theme)
}


/**
 * HayalOS TV — tek, kumanda odaklı ana ekran mimarisi.
 * Eski tema ekranlarından bağımsız yeni yerleşim: geniş spotlight,
 * sağ hızlı erişim paneli ve altta uygulama rafı.
 */
@Composable
private fun HayalTvHome(ui: UiCtx, theme: AppTheme) {
    val context = LocalContext.current
    val apps = (ui.favorites + ui.top + ui.recents + ui.apps).distinctBy { it.pkg }.take(18)
    val featured = ui.top.firstOrNull() ?: ui.favorites.firstOrNull() ?: ui.apps.firstOrNull()
    LaunchedEffect(theme.id) { WidgetLayoutState.load(context, theme.id, setOf("prayer", "quran")) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxHeight < 760.dp
        val leftWidth = if (compact) 142.dp else 158.dp
        Row(
            Modifier.fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF101D31), Color(0xFF080F1D), Color(0xFF050A13))))
                .padding(horizontal = 18.dp, vertical = if (compact) 8.dp else 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(
                Modifier.width(leftWidth).fillMaxHeight().background(Color(0xAA0C1728), RoundedCornerShape(22.dp))
                    .padding(horizontal = 9.dp, vertical = 12.dp).focusGroup(),
                verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 11.dp)
            ) {
                HLogo(40.dp, Modifier.align(Alignment.CenterHorizontally))
                Text("HAYALOS", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Black, letterSpacing = 1.6.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
                Spacer(Modifier.height(3.dp))
                GlassButton("Ana Ekran", Icons.Rounded.Home, Modifier.fillMaxWidth().height(42.dp), selected = true) { ui.go("home") }
                GlassButton("Uygulamalar", Icons.Rounded.Apps, Modifier.fillMaxWidth().height(42.dp)) { ui.goApps("Tümü") }
                GlassButton("Kütüphane", Icons.Rounded.PlayArrow, Modifier.fillMaxWidth().height(42.dp)) { ui.go("nowplaying") }
                GlassButton("Favoriler", Icons.Rounded.Star, Modifier.fillMaxWidth().height(42.dp)) { ui.goApps("Favoriler") }
                Spacer(Modifier.weight(1f))
                GlassButton("Ayarlar", Icons.Rounded.Settings, Modifier.fillMaxWidth().height(42.dp)) { ui.go("settings") }
                Text("Hızlı ve sade TV deneyimi", color = Color(0xFF8295AD), fontSize = 8.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
            }

            Column(
                Modifier.weight(1f).fillMaxHeight().focusGroup(),
                verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 9.dp)
            ) {
                Row(Modifier.fillMaxWidth().height(if (compact) 48.dp else 56.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (widgetEnabled(ui.cfg, "clock")) ClockBlock(ui, if (compact) 28.sp else 32.sp, dateSize = 9.sp)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(greeting(), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text("HayalOS akıllı televizyon", color = Color(0xFF9EACC0), fontSize = 9.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    if (widgetEnabled(ui.cfg, "prayer")) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text("NAMAZ VAKTİ", color = Color(0xFFFFD27A), fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            Text(ui.city.name, color = Color.White, fontSize = 10.sp)
                        }
                        Spacer(Modifier.width(10.dp))
                    }
                    StatusIcons(ui)
                    Spacer(Modifier.width(8.dp))
                    ThemeChip(ui)
                }

                FocusBox(
                    Modifier.fillMaxWidth().weight(if (compact) 1.25f else 1.45f),
                    RoundedCornerShape(24.dp),
                    onClick = { if (featured != null) ui.open(featured) else ui.goApps("Tümü") }
                ) { focused ->
                    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF263F60).copy(alpha = if (focused) .96f else .78f), Color(0xFF182B43), Color(0xFF101725))))) {
                        Box(Modifier.align(Alignment.TopEnd).padding(18.dp).size(if (compact) 92.dp else 128.dp).background(Color(0x337FB8FF), RoundedCornerShape(28.dp)))
                        if (featured != null) Image(featured.icon, featured.label, Modifier.align(Alignment.CenterEnd).padding(end = 34.dp).size(if (compact) 78.dp else 108.dp))
                        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth(.78f).padding(if (compact) 18.dp else 24.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("ÖNE ÇIKAN", color = Color(0xFF9BC8FF), fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
                            Text(featured?.label ?: "Uygulamalarını keşfet", color = Color.White, fontSize = if (compact) 25.sp else 32.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Favori uygulamalarına ve içeriklerine tek tuşla ulaş.", color = Color(0xFFD1DCEB), fontSize = 11.sp, maxLines = 1)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GlassButton("Şimdi Aç", Icons.Rounded.PlayArrow, Modifier.height(34.dp)) { if (featured != null) ui.open(featured) else ui.goApps("Tümü") }
                                GlassButton("Tüm Uygulamalar", Icons.Rounded.Apps, Modifier.height(34.dp)) { ui.goApps("Tümü") }
                            }
                        }
                    }
                }

                Row(Modifier.fillMaxWidth().height(if (compact) 98.dp else 116.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("ÖNE ÇIKAN UYGULAMALAR", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                        Spacer(Modifier.height(7.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            items(apps.take(8), key = { it.pkg }) { app ->
                                FocusBox(Modifier.width(if (compact) 88.dp else 102.dp).height(if (compact) 68.dp else 82.dp), RoundedCornerShape(15.dp), onLongClick = { ui.sheet(app) }, onClick = { ui.open(app) }) { isFocused ->
                                    Box(Modifier.fillMaxSize().background(if (isFocused) Color(0xFFEAF2FF) else Color(0xCC14243A), RoundedCornerShape(15.dp)).border(1.dp, if (isFocused) Color(0xFF9CCBFF) else Color(0x447FA7D8), RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) {
                                        Image(app.icon, app.label, Modifier.size(if (compact) 34.dp else 42.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                Text("ŞU ANDA ÇALIYOR", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                Box(Modifier.fillMaxWidth().weight(if (compact) .78f else .9f)) {
                    StudioWidget("media", ui, Modifier.fillMaxSize())
                }

                Row(Modifier.fillMaxWidth().height(if (compact) 104.dp else 132.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    if (widgetEnabled(ui.cfg, "prayer")) {
                        Box(Modifier.weight(1.15f).fillMaxHeight().clip(RoundedCornerShape(17.dp)).background(Color(0xCC17263A))) {
                            StudioWidget("prayer", ui, Modifier.fillMaxSize())
                        }
                    }
                    if (widgetEnabled(ui.cfg, "quran")) {
                        Box(Modifier.weight(.85f).fillMaxHeight().clip(RoundedCornerShape(17.dp)).background(Color(0xCC302719))) {
                            StudioWidget("quran", ui, Modifier.fillMaxSize())
                        }
                    }
                }

                if (ui.cfg.wDock.value && !LocalHideDock.current) {
                    DockBar(ui, Modifier.fillMaxWidth().height(if (compact) 42.dp else 48.dp), if (compact) 30.dp else 36.dp)
                }
            }
        }
    }
}

@Composable
private fun CinemaTvHome(ui: UiCtx, theme: AppTheme) {
    val c = ui.cfg
    val featured = ui.top.firstOrNull() ?: ui.favorites.firstOrNull() ?: ui.apps.firstOrNull()
    val apps = (ui.favorites + ui.top + ui.recents + ui.apps).distinctBy { it.pkg }.take(24)

    // 720p TV panellerinde alt dock ve widget satırı kesilmesin; yüksek çözünürlükte
    // mevcut ferah yerleşim korunsun.
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxHeight < 760.dp
        Column(
            Modifier.fillMaxSize().padding(horizontal = if (compact) 22.dp else 30.dp, vertical = if (compact) 8.dp else 16.dp).focusGroup(),
            verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
        ) {
        Row(
            Modifier.fillMaxWidth().height(if (compact) 36.dp else 42.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HLogo(34.dp)
            Spacer(Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text("HAYALOS TV", color = theme.hues.a, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text(greeting() + " • Akıllı TV ana ekranı", color = Ink.muted, fontSize = 9.sp)
            }
            Spacer(Modifier.weight(1f))
            if (widgetEnabled(c, "clock")) ClockBlock(ui, 25.sp, dateSize = 8.sp)
            Spacer(Modifier.width(14.dp))
            StatusIcons(ui)
            Spacer(Modifier.width(8.dp))
            ThemeChip(ui)
        }

        Row(
            Modifier.fillMaxWidth().height(if (compact) 30.dp else 34.dp).focusGroup(),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassButton("Keşfet", Icons.Rounded.Home, Modifier.height(32.dp), selected = true) { ui.goApps("Tümü") }
            GlassButton("Uygulamalar", Icons.Rounded.Apps, Modifier.height(32.dp)) { ui.goApps("Tümü") }
            GlassButton("Favoriler", Icons.Rounded.Star, Modifier.height(32.dp)) { ui.goApps("Favoriler") }
            GlassButton("Medya", Icons.Rounded.PlayArrow, Modifier.height(32.dp)) { ui.go("nowplaying") }
            GlassButton("Ayarlar", Icons.Rounded.Settings, Modifier.height(32.dp)) { ui.go("settings") }
        }

        FocusBox(
            Modifier.fillMaxWidth().height(if (compact) 132.dp else 166.dp),
            RoundedCornerShape(24.dp),
            onClick = { if (featured != null) ui.open(featured) else ui.goApps("Tümü") }
        ) { focused ->
            Box(
                Modifier.fillMaxSize().background(
                    Brush.linearGradient(
                        listOf(
                            theme.hues.a.copy(alpha = if (focused) 0.34f else 0.22f),
                            theme.hues.b.copy(alpha = 0.18f),
                            Color(0xFF101722)
                        )
                    )
                )
            ) {
                Column(
                    Modifier.align(Alignment.CenterStart).fillMaxWidth(0.72f).padding(start = 22.dp, top = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text("ÖNE ÇIKAN UYGULAMA", color = theme.hues.a, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text(
                        featured?.label ?: "Uygulamalarını keşfet",
                        color = Color.White,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        if (featured != null) "Kaldığın yerden devam et • hızlı erişim" else "Yüklü uygulamalarını tek ekranda yönet",
                        color = Color(0xFFCBD5E1),
                        fontSize = 11.sp,
                        maxLines = 2
                    )
                    Text("OK  •  Aç", color = theme.hues.a, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                if (featured != null) {
                    Image(
                        featured.icon,
                        contentDescription = featured.label,
                        modifier = Modifier.align(Alignment.CenterEnd).padding(end = 34.dp).size(104.dp)
                    )
                }
            }
        }

        AppRowPanel(
            ui,
            "Uygulamalar",
            apps,
            "Yüklü uygulama bulunamadı.",
            Modifier.fillMaxWidth().height(if (compact) 100.dp else 126.dp),
            size = 58.dp,
            action = "Tümünü gör",
            onAction = { ui.goApps("Tümü") }
        )

        ThemeExtraWidgets(ui, theme, compact)

        if (c.wDock.value && !LocalHideDock.current) {
            DockBar(ui, Modifier.fillMaxWidth().height(if (compact) 48.dp else 56.dp), if (compact) 34.dp else 40.dp)
        }
        }
    }
}

@Composable
private fun AuroraTvHome(ui: UiCtx, theme: AppTheme) {
    val apps = (ui.favorites + ui.top + ui.recents + ui.apps).distinctBy { it.pkg }.take(24)
    val featured = ui.top.firstOrNull() ?: ui.favorites.firstOrNull() ?: ui.apps.firstOrNull()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxHeight < 760.dp
        Row(Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.width(132.dp).fillMaxHeight().background(Color(0xAA0B1D1B), RoundedCornerShape(22.dp)).padding(10.dp).focusGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HLogo(40.dp, Modifier.align(Alignment.CenterHorizontally))
                Text("AURORA", color = theme.hues.a, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                GlassButton("Ana sayfa", Icons.Rounded.Home, Modifier.fillMaxWidth()) { ui.go("home") }
                GlassButton("Uygulamalar", Icons.Rounded.Apps, Modifier.fillMaxWidth()) { ui.goApps("Tümü") }
                GlassButton("Favoriler", Icons.Rounded.Star, Modifier.fillMaxWidth()) { ui.goApps("Favoriler") }
                GlassButton("Medya", Icons.Rounded.PlayArrow, Modifier.fillMaxWidth()) { ui.go("nowplaying") }
                Spacer(Modifier.weight(1f))
                GlassButton("Ayarlar", Icons.Rounded.Settings, Modifier.fillMaxWidth()) { ui.go("settings") }
            }
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth().height(42.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("KEŞFET", color = theme.hues.a, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Text(greeting(), color = Ink.muted, fontSize = 9.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    if (widgetEnabled(ui.cfg, "clock")) ClockBlock(ui, 22.sp, dateSize = 8.sp)
                    StatusIcons(ui)
                    ThemeChip(ui)
                }
                FocusBox(Modifier.fillMaxWidth().height(if (compact) 132.dp else 174.dp), RoundedCornerShape(26.dp), onClick = { if (featured != null) ui.open(featured) else ui.goApps("Tümü") }) { focused ->
                    Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(theme.hues.a.copy(alpha = if (focused) .34f else .2f), Color(0xFF102622), Color(0xFF0A1418))))) {
                        Column(Modifier.align(Alignment.CenterStart).fillMaxWidth(.72f).padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("SANA ÖZEL", color = theme.hues.a, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(featured?.label ?: "Uygulamalarını keşfet", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Favorilerin ve son kullandıkların tek yerde", color = Color(0xFFCBD5D1), fontSize = 11.sp)
                            Text("OK  •  Başlat", color = theme.hues.a, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        if (featured != null) Image(featured.icon, featured.label, Modifier.align(Alignment.CenterEnd).padding(end = 24.dp).size(96.dp))
                    }
                }
                AppRowPanel(ui, "Hızlı erişim", apps, "Yüklü uygulama bulunamadı.", Modifier.fillMaxWidth().height(if (compact) 90.dp else 116.dp), size = 54.dp, action = "Tümü", onAction = { ui.goApps("Tümü") })
                ThemeExtraWidgets(ui, theme, compact)
                if (ui.cfg.wDock.value && ui.live.dockOrientation != DockOrientation.VERTICAL) DockBar(ui, Modifier.fillMaxWidth().height(48.dp), 34.dp)
            }
        }
    }
}

@Composable
private fun MosaicTvHome(ui: UiCtx, theme: AppTheme) {
    val apps = (ui.favorites + ui.top + ui.recents + ui.apps).distinctBy { it.pkg }.take(8)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxHeight < 760.dp
        Column(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 10.dp).focusGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
                HLogo(34.dp)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("MOSAIC", color = theme.hues.a, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                    Text("Uygulama panon", color = Ink.muted, fontSize = 9.sp)
                }
                Spacer(Modifier.weight(1f))
                if (widgetEnabled(ui.cfg, "clock")) ClockBlock(ui, 22.sp, dateSize = 8.sp)
                StatusIcons(ui)
                ThemeChip(ui)
            }
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FocusBox(Modifier.weight(1.1f).fillMaxHeight(), RoundedCornerShape(8.dp), onClick = { ui.goApps("Tümü") }) { focused ->
                    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(theme.hues.a.copy(alpha = if (focused) .36f else .22f), Color(0xFF251914), Color(0xFF100E0D))))) {
                        Column(Modifier.align(Alignment.BottomStart).padding(18.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("KÜTÜPHANE", color = theme.hues.a, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text("Tüm uygulamalar", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black)
                            Text("${ui.apps.size} uygulama • OK ile göz at", color = Color(0xFFE5D5CA), fontSize = 10.sp)
                        }
                    }
                }
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    apps.take(4).chunked(2).forEach { pair ->
                        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { app ->
                                FocusBox(Modifier.weight(1f).fillMaxHeight(), RoundedCornerShape(8.dp), onClick = { ui.open(app) }) { focused ->
                                    Box(Modifier.fillMaxSize().background(if (focused) theme.hues.a.copy(alpha = .25f) else Color(0xAA211A16)).padding(10.dp)) {
                                        Image(app.icon, app.label, Modifier.align(Alignment.Center).size(if (compact) 36.dp else 48.dp))
                                        Text(app.label, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.align(Alignment.BottomStart))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().height(40.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton("Uygulamalar", Icons.Rounded.Apps, Modifier.weight(1f)) { ui.goApps("Tümü") }
                GlassButton("Favoriler", Icons.Rounded.Star, Modifier.weight(1f)) { ui.goApps("Favoriler") }
                GlassButton("Medya", Icons.Rounded.PlayArrow, Modifier.weight(1f)) { ui.go("nowplaying") }
                GlassButton("Ayarlar", Icons.Rounded.Settings, Modifier.weight(1f)) { ui.go("settings") }
            }
            ThemeExtraWidgets(ui, theme, compact)
            if (ui.cfg.wDock.value && !LocalHideDock.current) DockBar(ui, Modifier.fillMaxWidth().height(46.dp), 32.dp)
        }
    }
}
