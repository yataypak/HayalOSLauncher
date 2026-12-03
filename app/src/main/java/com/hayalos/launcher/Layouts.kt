package com.hayalos.launcher

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.Alignment
import androidx.compose.material3.Text
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ThemeExtraWidgets(ui: UiCtx, theme: AppTheme, compact: Boolean = false) {
    val context = LocalContext.current
    LaunchedEffect(theme.id) { WidgetLayoutState.load(context, theme.id, defaultWidgetsForTheme(theme.id)) }
    var editingWidget by remember { mutableStateOf<String?>(null) }
    val visible = WidgetLayoutState.order.filter { WidgetLayoutState.isVisible(it) && widgetEnabled(ui.cfg, it) }
    if (visible.isEmpty()) return
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 2.dp)) {
        LazyRow(
            Modifier.focusRestorer().focusGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(visible, key = { it }) { key ->
                val customWidth = WidgetLayoutState.width(key)
                val customHeight = WidgetLayoutState.height(key)
                val visibleWidgetKeys = visible.toSet()
                FocusBox(
                    Modifier.width(customWidth.coerceIn(380, 520).dp).height(if (compact) customHeight.coerceIn(150, 180).dp else customHeight.coerceIn(210, 280).dp)
                        .pointerInput(key, theme.id) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val longPress = awaitLongPressOrCancellation(down.id)
                                if (longPress != null) {
                                    var dragDistance = 0f
                                    var moved = false
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!change.pressed) break
                                        dragDistance += change.position.x - change.previousPosition.x
                                        if (abs(dragDistance) > 48.dp.toPx()) {
                                            WidgetLayoutState.moveVisible(context, theme.id, key, if (dragDistance > 0f) 1 else -1, visibleWidgetKeys)
                                            dragDistance = 0f
                                            moved = true
                                        }
                                        change.consume()
                                    }
                                    if (!moved) editingWidget = key
                                }
                            }
                        },
                    onLongClick = { editingWidget = key },
                    onClick = {}
                ) {
                    StudioWidget(key, ui, Modifier.fillMaxSize())
                }
            }
        }
    }
    editingWidget?.let { key ->
        WidgetEditDialog(key, ui, context, theme.id) { editingWidget = null }
    }
}

@Composable
fun HomeLayout(ui: UiCtx, theme: AppTheme) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val narrow = maxWidth < 900.dp
        val railWidth = if (narrow) 76.dp else 112.dp
        Row(
            Modifier.fillMaxSize().padding(if (narrow) 4.dp else 8.dp).focusGroup(),
            horizontalArrangement = Arrangement.spacedBy(if (narrow) 5.dp else 9.dp)
        ) {
            Column(
                Modifier.width(railWidth).fillMaxHeight().padding(vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(if (narrow) 5.dp else 7.dp)
            ) {
                GlassButton("Ana ekran", Icons.Rounded.Home, Modifier.fillMaxWidth().height(if (narrow) 46.dp else 52.dp)) { ui.go("home") }
                GlassButton("Canlı TV", Icons.Rounded.LiveTv, Modifier.fillMaxWidth().height(if (narrow) 46.dp else 52.dp)) { ui.go("iptv") }
                GlassButton("Uygulamalar", Icons.Rounded.Apps, Modifier.fillMaxWidth().height(if (narrow) 46.dp else 52.dp)) { ui.goApps("Tümü") }
                Spacer(Modifier.weight(1f))
                GlassButton("Ayarlar", Icons.Rounded.Settings, Modifier.fillMaxWidth().height(if (narrow) 46.dp else 52.dp)) { ui.go("settings") }
            }
            if (ui.live.dockOrientation == DockOrientation.VERTICAL && ui.cfg.wDock.value) {
                DockRail(ui, Modifier.width(if (narrow) 54.dp else 70.dp).fillMaxHeight(), if (narrow) 36.dp else 42.dp)
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    CompositionLocalProvider(LocalHideDock provides true) {
                        ReferenceTvHome(ui, theme)
                    }
                }
            } else {
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    ReferenceTvHome(ui, theme)
                }
            }
        }
    }
}

@Composable
private fun MobileHomeLayout(ui: UiCtx, theme: AppTheme, phone: Boolean) {
    val mediaApps = ui.apps.filter { it.kind == Kind.VIDEO || it.kind == Kind.MUSIC }
        .sortedWith(compareByDescending<TvApp> { ui.store.counts[it.pkg] ?: 0 }
            .thenBy { it.label.lowercase(Locale("tr")) })
    val quickApps = (ui.favorites + ui.recents + mediaApps + ui.apps)
        .distinctBy { it.pkg }.take(if (phone) 12 else 20)
    val media = ui.live.media
    val side = if (phone) 16.dp else 26.dp
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = side, vertical = 14.dp)
            .widthIn(max = 900.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF243B5A)),
                contentAlignment = Alignment.Center
            ) {
                Text("H", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text("HayalOS", color = Ink.text, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text(greeting(), color = Ink.muted, fontSize = 11.sp)
            }
            if (widgetEnabled(ui.cfg, "clock")) ClockBlock(ui, if (phone) 22.sp else 26.sp, dateSize = 9.sp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton("Ana sayfa", Icons.Rounded.Home, Modifier.weight(1f)) { ui.go("home") }
            GlassButton("Uygulamalar", Icons.Rounded.Apps, Modifier.weight(1f)) { ui.goApps("Tümü") }
            GlassButton("Ayarlar", Icons.Rounded.Settings, Modifier.weight(1f)) { ui.go("settings") }
        }
        GlassButton("Canlı TV", Icons.Rounded.LiveTv, Modifier.fillMaxWidth()) { ui.go("iptv") }

        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF111D2E)).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("ŞİMDİ OYNATILIYOR", color = Color(0xFFFFD36F), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            if (media != null) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (media.art != null) {
                        androidx.compose.foundation.Image(
                            media.art, contentDescription = media.title,
                            Modifier.size(if (phone) 76.dp else 96.dp).clip(RoundedCornerShape(12.dp))
                        )
                    } else {
                        Box(Modifier.size(if (phone) 76.dp else 96.dp).clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF263B56)), contentAlignment = Alignment.Center) {
                            Text("▶", color = Color.White, fontSize = 26.sp)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(media.title, color = Ink.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                        Text(media.artist.ifBlank { media.app }, color = Ink.muted, fontSize = 11.sp, maxLines = 2)
                        Text(media.app, color = Color(0xFF9EACC0), fontSize = 10.sp)
                    }
                }
                MediaPanel(ui, Modifier.fillMaxWidth(), editable = false)
            } else {
                Text(
                    if (!ui.live.mediaPermission) "Medya bilgilerini göstermek için Bildirim erişimini etkinleştir."
                    else "Bir müzik veya video uygulamasında içerik oynatıldığında desteklenen kapak ve başlık bilgisi burada görünür.",
                    color = Ink.muted, fontSize = 11.sp
                )
                GlassButton("Medya ve izin ayarları", Icons.Rounded.PlayArrow) { ui.go("nowplaying") }
            }
        }

        if (ui.cfg.moduleLifestyle.value && ui.cfg.wWeather.value) {
            WeatherPanel(ui, Modifier.fillMaxWidth(), editable = false)
        }
        if (ui.cfg.modulePrayer.value && ui.cfg.wPrayer.value) {
            PrayerPanel(ui, Modifier.fillMaxWidth(), editable = false)
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("MEDYA UYGULAMALARIN", color = Ink.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text(mediaApps.size.toString(), color = Ink.muted, fontSize = 11.sp)
            }
            if (mediaApps.isEmpty()) {
                Text("Yüklü medya uygulaması bulunamadı.", color = Ink.muted, fontSize = 11.sp)
            } else {
                mediaApps.chunked(if (phone) 3 else 5).forEach { group ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        group.forEach { app -> Box(Modifier.weight(1f)) { AppTile(app, ui, size = if (phone) 42.dp else 50.dp) } }
                        repeat((if (phone) 3 else 5) - group.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("SIK KULLANILAN UYGULAMALAR", color = Ink.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            quickApps.chunked(if (phone) 3 else 5).forEach { group ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    group.forEach { app -> Box(Modifier.weight(1f)) { AppTile(app, ui, size = if (phone) 42.dp else 50.dp) } }
                    repeat((if (phone) 3 else 5) - group.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }

        ThemeExtraWidgets(ui, theme, compact = true)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton("Bildirimler", Icons.Rounded.Apps, Modifier.weight(1f)) { ui.go("notif") }
            GlassButton("Medya merkezi", Icons.Rounded.PlayArrow, Modifier.weight(1f)) { ui.go("nowplaying") }
        }
        Spacer(Modifier.height(12.dp))
    }
}

fun greeting(): String {
    val hour = SimpleDateFormat("H", Locale.US).format(Date()).toInt()
    return when {
        hour < 6 -> "İyi geceler"
        hour < 12 -> "Günaydın"
        hour < 18 -> "İyi günler"
        else -> "İyi akşamlar"
    }
}

const val noFav = "Henüz favori yok. Bir uygulamaya uzun bas veya Menü tuşuna bas."
const val noRecent = "Uygulama açtıkça burada görünür."
