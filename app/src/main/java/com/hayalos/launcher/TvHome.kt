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
