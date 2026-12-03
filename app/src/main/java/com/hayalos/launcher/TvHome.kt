package com.hayalos.launcher

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
    val apps = (ui.favorites + ui.top + ui.recents + ui.apps).distinctBy { it.pkg }.take(24)
    val featured = ui.top.firstOrNull() ?: ui.favorites.firstOrNull() ?: ui.apps.firstOrNull()
    val quickApps = (ui.favorites + ui.recents + ui.apps).distinctBy { it.pkg }.take(4)

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxHeight < 760.dp
        val sidePadding = if (compact) 22.dp else 34.dp
        Column(
            Modifier.fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF101B2A), Color(0xFF080D16), Color(0xFF070A10))))
                .padding(horizontal = sidePadding, vertical = if (compact) 8.dp else 14.dp)
                .focusGroup(),
            verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 10.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().height(if (compact) 38.dp else 46.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HLogo(if (compact) 32.dp else 38.dp)
                Spacer(Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text("HAYALOS", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black, letterSpacing = 2.4.sp)
                    Text("TELEVİZYON DENEYİMİ", color = theme.hues.a, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
                }
                Spacer(Modifier.weight(1f))
                if (widgetEnabled(ui.cfg, "clock")) ClockBlock(ui, if (compact) 21.sp else 25.sp, dateSize = 8.sp)
                Spacer(Modifier.width(14.dp))
                StatusIcons(ui)
                Spacer(Modifier.width(8.dp))
                ThemeChip(ui)
            }

            Row(
                Modifier.fillMaxWidth().height(if (compact) 34.dp else 40.dp).focusGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassButton("Keşfet", Icons.Rounded.Home, Modifier.height(34.dp), selected = true) { ui.go("home") }
                GlassButton("Uygulamalar", Icons.Rounded.Apps, Modifier.height(34.dp)) { ui.goApps("Tümü") }
                GlassButton("Favoriler", Icons.Rounded.Star, Modifier.height(34.dp)) { ui.goApps("Favoriler") }
                GlassButton("Medya", Icons.Rounded.PlayArrow, Modifier.height(34.dp)) { ui.go("nowplaying") }
                Spacer(Modifier.weight(1f))
                GlassButton("Ayarlar", Icons.Rounded.Settings, Modifier.height(34.dp)) { ui.go("settings") }
            }

            Row(
                Modifier.fillMaxWidth().weight(1f, fill = true),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FocusBox(
                    Modifier.weight(1.72f).fillMaxHeight(),
                    RoundedCornerShape(28.dp),
                    onClick = { if (featured != null) ui.open(featured) else ui.goApps("Tümü") }
                ) { focused ->
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFF25476A).copy(alpha = if (focused) .92f else .72f),
                                    Color(0xFF172A43),
                                    Color(0xFF101722)
                                )
                            )
                        )
                    ) {
                        Box(
                            Modifier.align(Alignment.TopEnd).padding(22.dp)
                                .size(if (compact) 94.dp else 132.dp)
                                .background(theme.hues.a.copy(alpha = if (focused) .22f else .12f), RoundedCornerShape(30.dp))
                        )
                        if (featured != null) {
                            Image(featured.icon, featured.label, Modifier.align(Alignment.CenterEnd).padding(end = if (compact) 28.dp else 42.dp).size(if (compact) 82.dp else 112.dp))
                        }
                        Column(
                            Modifier.align(Alignment.BottomStart).fillMaxWidth(.78f).padding(if (compact) 18.dp else 26.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("HIZLI BAŞLAT", color = theme.hues.a, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
                            Text(
                                featured?.label ?: "Uygulamalarını keşfet",
                                color = Color.White,
                                fontSize = if (compact) 23.sp else 30.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                if (featured != null) "En sevdiğin içeriğe tek tuşla ulaş" else "Tüm uygulamalarını tek ekrandan yönet",
                                color = Color(0xFFD4DFEC),
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                            Text("OK  ·  Aç", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Column(
                    Modifier.weight(1f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("HIZLI ERİŞİM", color = Color(0xFFB8C7D9), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
                    quickApps.forEach { app ->
                        FocusBox(
                            Modifier.fillMaxWidth().weight(1f),
                            RoundedCornerShape(18.dp),
                            onClick = { ui.open(app) }
                        ) { focused ->
                            Row(
                                Modifier.fillMaxSize().background(
                                    if (focused) theme.hues.a.copy(alpha = .24f) else Color(0xAA182333),
                                    RoundedCornerShape(18.dp)
                                ).padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(app.icon, app.label, Modifier.size(if (compact) 30.dp else 38.dp))
                                Spacer(Modifier.width(12.dp))
                                Text(app.label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    if (quickApps.isEmpty()) {
                        Box(Modifier.fillMaxWidth().weight(1f).background(Color(0xAA182333), RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) {
                            Text("Uygulamalar burada görünecek", color = Color(0xFFB8C7D9), fontSize = 10.sp)
                        }
                    }
                }
            }

            AppRowPanel(
                ui,
                "Uygulama koleksiyonun",
                apps,
                "Yüklü uygulama bulunamadı.",
                Modifier.fillMaxWidth().height(if (compact) 94.dp else 116.dp),
                size = if (compact) 52.dp else 62.dp,
                action = "Tümünü gör",
                onAction = { ui.goApps("Tümü") }
            )

            ThemeExtraWidgets(ui, theme, compact)

            if (ui.cfg.wDock.value && !LocalHideDock.current) {
                DockBar(ui, Modifier.fillMaxWidth().height(if (compact) 44.dp else 50.dp), if (compact) 32.dp else 38.dp)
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
