package com.hayalos.launcher

import android.app.Activity
import android.graphics.BitmapFactory
import android.content.Context
import android.content.Intent
import android.content.ContextWrapper
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import android.view.KeyEvent as AndroidKeyEvent
import android.widget.Toast
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.hayalos.launcher.service.HayalNotificationListener
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

val TrLocale = Locale("tr")

fun orderApps(list: List<TvApp>, cfg: Cfg, store: Store): List<TvApp> {
    val sorted = when (cfg.sort.intValue.coerceIn(0, 6)) {
        1 -> list.sortedWith(compareByDescending<TvApp> { store.counts[it.pkg] ?: 0 }.thenBy { it.label.lowercase(TrLocale) })
        2 -> list.sortedWith(compareByDescending<TvApp> { store.last[it.pkg] ?: 0L }.thenBy { it.label.lowercase(TrLocale) })
        3 -> list.sortedWith(compareByDescending<TvApp> { it.label.lowercase(TrLocale) }.thenBy { it.pkg })
        4 -> list.sortedWith(compareByDescending<TvApp> { it.installed }.thenBy { it.label.lowercase(TrLocale) })
        5 -> list.sortedWith(compareBy<TvApp> { it.installed }.thenBy { it.label.lowercase(TrLocale) })
        6 -> list.sortedWith(compareBy<TvApp> { store.counts[it.pkg] ?: 0 }.thenBy { it.label.lowercase(TrLocale) })
        else -> list.sortedBy { it.label.lowercase(TrLocale) }
    }
    return if (cfg.favFirst.value) sorted.sortedByDescending { it.pkg in store.favorites } else sorted
}

// ───────────────────────── Açılış animasyonu ─────────────────────────
private val bootParticles: List<FloatArray> by lazy {
    val r = kotlin.random.Random(5)
    List(90) { floatArrayOf(r.nextFloat() * 6.2832f, 0.35f + r.nextFloat() * 0.65f, 0.8f + r.nextFloat() * 2f) }
}

@Composable
fun BootScreen() {
    val h = LocalTheme.current.hues
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) { p.animateTo(1f, tween(1800, easing = LinearEasing)) }
    Box(Modifier.fillMaxSize().background(Color(0xFF050609))) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val hh = size.height
            val cx = w / 2; val cy = hh / 2
            val v = p.value
            val conv = (v / 0.5f).coerceIn(0f, 1f)
            val ease = 1f - (1f - conv) * (1f - conv)
            val maxR = maxOf(w, hh) * 0.55f
            drawCircle(Brush.radialGradient(listOf(h.a.copy(alpha = 0.22f * (1f - v * 0.35f)), Color.Transparent), Offset(cx, cy), maxR * 0.34f), maxR * 0.34f, Offset(cx, cy))
            drawCircle(h.a.copy(alpha = 0.16f + 0.18f * ease), maxR * (0.13f + 0.06f * ease), Offset(cx, cy), style = androidx.compose.ui.graphics.drawscope.Stroke(2.2.dp.toPx()))
            drawCircle(h.b.copy(alpha = 0.12f + 0.18f * ease), maxR * (0.19f + 0.05f * ease), Offset(cx, cy), style = androidx.compose.ui.graphics.drawscope.Stroke(1.4.dp.toPx()))
            bootParticles.forEach { s ->
                val d = s[1] * maxR * (1f - ease)
                val col = if (s[2] > 1.6f) h.a else h.b
                drawCircle(col.copy(alpha = 0.9f * (1f - 0.6f * ease)), s[2].dp.toPx(), Offset(cx + cos(s[0]) * d, cy + sin(s[0]) * d))
            }
            if (v > 0.55f) {
                val k = (v - 0.55f) / 0.45f
                val r = k * maxR * 1.4f
                drawCircle(h.a.copy(alpha = (1f - k).coerceIn(0f, 1f)), r, Offset(cx, cy), style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx()))
                drawCircle(h.b.copy(alpha = (0.7f - k).coerceIn(0f, 1f)), r * 0.7f, Offset(cx, cy), style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
            }
        }
        Column(
            Modifier.align(Alignment.Center).graphicsLayer {
                val reveal = ((p.value - 0.34f) / 0.34f).coerceIn(0f, 1f)
                alpha = reveal
                scaleX = 0.82f + 0.18f * reveal
                scaleY = 0.82f + 0.18f * reveal
            },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HLogo(120.dp)
            Spacer(Modifier.height(10.dp))
            Text(LocalBrandName.current, color = Ink.text, fontSize = 26.sp, letterSpacing = 4.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(LocalBrandTagline.current, color = h.a, fontSize = 10.sp, letterSpacing = 3.sp, maxLines = 1)
        }
    }
}

// ───────────────────────── Ortak parçalar ─────────────────────────
@Composable
fun PageHeader(title: String, subtitle: String, onBack: () -> Unit, right: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        HLogo(36.dp)
        Spacer(Modifier.width(8.dp))
        Column {
            Text(title, color = Ink.text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Ink.muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.weight(1f))
        right()
        Spacer(Modifier.width(8.dp))
        GlassButton("Ana ekran", Icons.Rounded.Home, onClick = onBack)
    }
}

data class SRow(val title: String, val desc: String, val value: String, val onClick: () -> Unit)

@Composable
fun SettingsList(rows: List<SRow>, modifier: Modifier = Modifier) {
    val h = LocalTheme.current.hues
    LazyColumn(modifier.focusGroup(), verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
        items(rows) { r ->
            FocusBox(Modifier.fillMaxWidth(), RoundedCornerShape(14.dp), onClick = r.onClick) { f ->
                Row(Modifier.padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(r.title, color = Ink.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(r.desc, color = Ink.muted, fontSize = 10.sp)
                    }
                    if (r.value == "Açık" || r.value == "Kapalı") {
                        val enabled = r.value == "Açık"
                        Box(
                            Modifier.width(38.dp).height(20.dp).clip(CircleShape)
                                .background(if (enabled) h.a.copy(alpha = 0.9f) else Ink.line.copy(alpha = 0.85f)),
                            contentAlignment = if (enabled) Alignment.CenterEnd else Alignment.CenterStart
                        ) {
                            Box(Modifier.padding(3.dp).size(14.dp).clip(CircleShape).background(Color.White))
                        }
                    } else {
                        Text(r.value, color = if (f) h.a else Ink.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
    }
}

fun onOff(b: Boolean) = if (b) "Açık" else "Kapalı"

// ───────────────────────── Uygulama menüsü ─────────────────────────
@Composable
fun AppSheet(
    app: TvApp, store: Store, onDismiss: () -> Unit, onOpen: () -> Unit, onRename: () -> Unit,
    onInfo: () -> Unit, onRemove: () -> Unit
) {
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(80); try { fr.requestFocus() } catch (_: Exception) {} }
    val fav = app.pkg in store.favorites
    val inDock = app.pkg in store.dock
    val inAppWidgets = app.pkg in store.appWidgets
    val hidden = app.pkg in store.hidden
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.fillMaxWidth(0.92f).widthIn(max = 330.dp).heightIn(max = 470.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xF2101828))
                .padding(18.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Image(app.icon, null, Modifier.size(56.dp))
            Text(app.label, color = Ink.text, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(app.pkg, color = Ink.muted, fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            GlassButton("Aç", Icons.Rounded.PlayArrow, Modifier.fillMaxWidth().focusRequester(fr), onClick = onOpen)
            GlassButton(if (fav) "Favorilerden çıkar" else "Favorilere ekle", if (fav) Icons.Rounded.Star else Icons.Rounded.StarBorder, Modifier.fillMaxWidth()) { store.toggleFav(app.pkg); onDismiss() }
            GlassButton(if (inDock) "Dock'tan çıkar" else "Dock'a ekle", Icons.Rounded.Apps, Modifier.fillMaxWidth()) { store.toggleDock(app.pkg); onDismiss() }
            GlassButton(if (inAppWidgets) "Uygulama kartını kaldır" else "Uygulama kartı oluştur", Icons.Rounded.Dashboard, Modifier.fillMaxWidth()) { store.toggleAppWidget(app.pkg); onDismiss() }
            if (inDock) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GlassButton("← Sola taşı", Icons.Rounded.Apps, Modifier.weight(1f)) { store.moveDock(app.pkg, -1) }
                GlassButton("Sağa taşı →", Icons.Rounded.Apps, Modifier.weight(1f)) { store.moveDock(app.pkg, 1) }
            }
            GlassButton("Yeniden adlandır", Icons.Rounded.Edit, Modifier.fillMaxWidth(), onClick = onRename)
            GlassButton(if (hidden) "Göster" else "Gizle", if (hidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, Modifier.fillMaxWidth()) { store.toggleHidden(app.pkg); onDismiss() }
            GlassButton("Uygulama bilgisi", Icons.Rounded.Info, Modifier.fillMaxWidth(), onClick = onInfo)
            GlassButton("Kaldır (sistem ekranı)", Icons.Rounded.Delete, Modifier.fillMaxWidth(), onClick = onRemove)
        }
    }
}

@Composable
fun RenameDialog(app: TvApp, store: Store, original: String, onDismiss: () -> Unit) {
    val h = LocalTheme.current.hues
    var text by remember { mutableStateOf(store.names[app.pkg] ?: original) }
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(120); try { fr.requestFocus() } catch (_: Exception) {} }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxWidth(0.92f).widthIn(max = 360.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xF2101828)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Uygulama adı", color = Ink.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text("Yalnızca HayalOS içinde görünür. Orijinal uygulama değişmez.", color = Ink.muted, fontSize = 10.sp)
            OutlinedTextField(
                value = text, onValueChange = { text = it }, singleLine = true, modifier = Modifier.fillMaxWidth().focusRequester(fr),
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Ink.text, unfocusedTextColor = Ink.text, focusedBorderColor = h.a, unfocusedBorderColor = Ink.line, cursorColor = h.a)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton("Kaydet", Icons.Rounded.Edit) { store.rename(app.pkg, text); onDismiss() }
                GlassButton("Varsayılan ad", Icons.Rounded.Home) { store.rename(app.pkg, ""); onDismiss() }
            }
        }
    }
}

// ───────────────────────── Uygulama merkezi ─────────────────────────
val AppTabs = listOf("Tümü", "Kullanıcı", "Sistem", "Oyun", "Medya", "Favoriler", "Son kullanılan", "Son yüklenen", "Gizli")

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AppsPage(ui: UiCtx, all: List<TvApp>, initialTab: String, onBack: () -> Unit) {
    val cfg = ui.cfg; val store = ui.store
    val iconSizes = listOf(36, 44, 52, 60)
    val gridSizes = listOf(100, 116, 132, 148)
    val appIconDp = iconSizes[cfg.appIconSize.intValue.coerceIn(0, iconSizes.lastIndex)].dp
    val appGridDp = gridSizes[cfg.appGridSize.intValue.coerceIn(0, gridSizes.lastIndex)].dp
    var tab by rememberSaveable { mutableStateOf(if (initialTab in AppTabs) initialTab else "Tümü") }
    val sortNames = listOf("A–Z", "En çok kullanılan", "Son kullanılan", "Z–A", "Yeni yüklenen", "Eski yüklenen", "En az kullanılan")
    val visible = all.filter { app ->
        app.pkg !in store.hidden && !(tab == "Tümü" && cfg.appHideSystemApps.value && app.system)
    }
    val list = when (tab) {
        "Kullanıcı" -> orderApps(visible.filter { !it.system }, cfg, store)
        "Sistem" -> orderApps(visible.filter { it.system }, cfg, store)
        "Oyun" -> orderApps(visible.filter { it.kind == Kind.GAME }, cfg, store)
        "Medya" -> orderApps(visible.filter { it.kind == Kind.VIDEO || it.kind == Kind.MUSIC }, cfg, store)
        "Favoriler" -> orderApps(visible.filter { it.pkg in store.favorites }, cfg, store)
        "Son kullanılan" -> visible.filter { (store.last[it.pkg] ?: 0L) > 0L }.sortedByDescending { store.last[it.pkg] ?: 0L }
        "Son yüklenen" -> visible.sortedByDescending { it.installed }
        "Gizli" -> orderApps(all.filter { it.pkg in store.hidden }, cfg, store)
        else -> orderApps(visible, cfg, store)
    }
    val h = LocalTheme.current.hues
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp)) {
        PageHeader("Uygulama merkezi", list.size.toString() + " uygulama • uzun bas veya Menü tuşu: seçenekler", onBack) {
            GlassButton("Sıralama: " + sortNames[cfg.sort.intValue.coerceIn(0, sortNames.lastIndex)], Icons.Rounded.Tune) { cfg.cycle("sort", cfg.sort, 7) }
            Spacer(Modifier.width(8.dp))
            GlassButton("Ara", Icons.Rounded.Search) { ui.go("search") }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 8.dp).focusRestorer().focusGroup()) {
            items(AppTabs) { t -> GlassButton(t, Icons.Rounded.Apps, selected = tab == t) { tab = t } }
        }
        if (list.isEmpty()) Text(
            when (tab) { "Favoriler" -> "Henüz favori yok."; "Son kullanılan" -> "Henüz uygulama açılmadı."; "Gizli" -> "Gizli uygulama yok."; else -> "Bu kategoride uygulama yok." },
            color = Ink.muted, fontSize = 12.sp
        )
        LazyVerticalGrid(
            columns = GridCells.Adaptive(appGridDp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(5.dp)
        ) {
            items(list, key = { it.pkg }) { app ->
                FocusBox(Modifier.fillMaxWidth().aspectRatio(1.05f), LocalTheme.current.shape(-6.dp), onLongClick = { ui.sheet(app) }, onClick = { ui.open(app) }) { f ->
                    Column(Modifier.fillMaxSize().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Image(app.icon, null, Modifier.size(appIconDp))
                        if (cfg.appShowLabels.value) {
                            Spacer(Modifier.height(6.dp))
                            Text(app.label, color = if (f) Ink.text else Ink.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                        }
                        if (cfg.appShowUsageCount.value) {
                            Text("Açılma: ${store.counts[app.pkg] ?: 0}", color = Ink.muted, fontSize = 8.sp, maxLines = 1)
                        }
                    }
                    if (cfg.appShowFavoriteMarks.value && app.pkg in store.favorites) Icon(Icons.Rounded.Star, null, tint = h.a, modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(13.dp))
                    if (cfg.appShowNewBadge.value && app.installed > 0L && System.currentTimeMillis() - app.installed in 0L..604_800_000L) {
                        Text("YENİ", color = h.a, fontSize = 8.sp, modifier = Modifier.align(Alignment.TopStart).padding(6.dp))
                    }
                }
            }
        }
    }
}

// ───────────────────────── Son uygulamalar değiştiricisi ─────────────────────────
@Composable
fun RecentAppsPage(ui: UiCtx, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val store = ui.store
    val recent = if (store.guestMode) emptyList() else ui.apps
        .distinctBy { it.pkg }
        .filter { (store.last[it.pkg] ?: 0L) > 0L }
        .sortedWith(compareByDescending<TvApp> { store.last[it.pkg] ?: 0L }.thenBy { it.label.lowercase(TrLocale) })
    val timeFormat = remember { SimpleDateFormat("dd MMM • HH:mm", TrLocale) }
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp)) {
        PageHeader("Açık / son uygulamalar", if (store.guestMode) "Misafir oturumunda kişisel geçmiş gizlidir" else "${recent.size} son kullanılan uygulama", onBack) {
            if (recent.isNotEmpty()) GlassButton("Geçmişi temizle", Icons.Rounded.Delete) { store.clearUsage() }
        }
        Panel(Modifier.fillMaxWidth()) {
            Text("Bu liste HayalOS üzerinden açılan son uygulamaları gösterir. Android TV güvenlik kuralları diğer uygulamaları arka plandan zorla kapatmaya izin vermez; Durdur düğmesi ilgili uygulamanın sistem bilgi ekranını açar. Buradan 'Zorla durdur' seçebilirsin.", color = Ink.muted, fontSize = 10.sp)
        }
        if (recent.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Apps, null, tint = LocalTheme.current.hues.a, modifier = Modifier.size(42.dp))
                    Text(if (store.guestMode) "Misafir oturumunda uygulama geçmişi gösterilmez." else "Henüz açılmış uygulama yok.", color = Ink.muted, fontSize = 13.sp)
                    if (!store.guestMode) GlassButton("Uygulamalara göz at", Icons.Rounded.Apps) { ui.goApps("Tümü") }
                }
            }
        } else {
            LazyColumn(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 18.dp)) {
                items(recent, key = { it.pkg }) { app ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        FocusBox(Modifier.weight(1f).height(76.dp), RoundedCornerShape(22.dp),
                            onLongClick = { ui.sheet(app) }, onClick = { ui.open(app) }) { focused ->
                            Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Image(app.icon, null, Modifier.size(48.dp))
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(app.label, color = Ink.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(timeFormat.format(Date(store.last[app.pkg] ?: 0L)), color = Ink.muted, fontSize = 10.sp)
                                }
                                Text((store.counts[app.pkg] ?: 0).toString() + " açılış", color = if (focused) LocalTheme.current.hues.a else Ink.muted, fontSize = 10.sp)
                                Spacer(Modifier.width(12.dp))
                                Icon(Icons.Rounded.PlayArrow, null, tint = if (focused) LocalTheme.current.hues.a else Ink.muted)
                            }
                        }
                        GlassButton("Durdur", Icons.Rounded.Settings) {
                            runCatching {
                                ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                                    .setData(android.net.Uri.parse("package:${app.pkg}"))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }.onFailure {
                                Toast.makeText(ctx, "Uygulama bilgi ekranı açılamadı.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            }
        }
    }
}

// ───────────────────────── Arama ─────────────────────────
@Composable
fun SearchPage(ui: UiCtx, apps: List<TvApp>, onBack: () -> Unit) {
    val h = LocalTheme.current.hues
    var q by rememberSaveable { mutableStateOf("") }
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(150); try { fr.requestFocus() } catch (_: Exception) {} }
    val normalizedQuery = q.trim()
    val results = remember(apps, normalizedQuery) {
        if (normalizedQuery.isBlank()) apps.distinctBy { it.pkg }
        else apps.distinctBy { it.pkg }
            .filter { it.label.contains(normalizedQuery, ignoreCase = true) }
            .sortedWith(compareBy<TvApp> { if (it.label.startsWith(normalizedQuery, ignoreCase = true)) 0 else 1 }.thenBy { it.label.lowercase(TrLocale) })
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp)) {
        PageHeader("Ara", "Uygulama adını yaz", onBack)
        OutlinedTextField(
            value = q, onValueChange = { q = it }, singleLine = true,
            modifier = Modifier.fillMaxWidth(0.6f).focusRequester(fr),
            placeholder = { Text("Uygulama ara…") },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Ink.text, unfocusedTextColor = Ink.text,
                focusedBorderColor = h.a, unfocusedBorderColor = Ink.line, cursorColor = h.a,
                focusedPlaceholderColor = Ink.muted, unfocusedPlaceholderColor = Ink.muted,
                focusedLeadingIconColor = h.a, unfocusedLeadingIconColor = Ink.muted
            )
        )
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(0.6f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (normalizedQuery.isBlank()) "${results.size} uygulama" else "${results.size} sonuç", color = Ink.muted, fontSize = 10.sp)
            if (q.isNotEmpty()) GlassButton("Temizle", Icons.Rounded.Delete) { q = "" }
        }
        Spacer(Modifier.height(6.dp))
        if (results.isEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("“$normalizedQuery” için sonuç bulunamadı.", color = Ink.muted, fontSize = 12.sp)
                Text("Uygulama adının bir bölümünü deneyebilirsin.", color = Ink.muted, fontSize = 10.sp)
            }
        } else LazyVerticalGrid(
            columns = GridCells.Adaptive(120.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(5.dp)
        ) {
            items(results, key = { it.pkg }) { app ->
                FocusBox(Modifier.fillMaxWidth().aspectRatio(1.05f), LocalTheme.current.shape(-6.dp), onLongClick = { ui.sheet(app) }, onClick = { ui.open(app) }) { f ->
                    Column(Modifier.fillMaxSize().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Image(app.icon, null, Modifier.size(50.dp))
                        Spacer(Modifier.height(6.dp))
                        Text(app.label, color = if (f) Ink.text else Ink.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

// ───────────────────────── Bildirimler ─────────────────────────
@Composable
fun NotifPage(ui: UiCtx, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val h = LocalTheme.current.hues
    var list by remember { mutableStateOf(HayalNotificationListener.items.toList().distinctBy { it.key }.sortedByDescending { it.time }) }
    var listenerConnected by remember { mutableStateOf(HayalNotificationListener.connected) }
    LaunchedEffect(Unit) {
        HayalNotificationListener.restore(ctx)
        while (true) {
            list = HayalNotificationListener.items.toList().distinctBy { it.key }.sortedByDescending { it.time }
            listenerConnected = HayalNotificationListener.connected
            delay(800)
        }
    }
    val fmt = remember { SimpleDateFormat("HH:mm", Locale.US) }
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp)) {
        PageHeader("Bildirim merkezi", "${list.size} bildirim • ${if (listenerConnected) "canlı bağlantı" else "bildirim erişimi bekleniyor"}", onBack) {
            GlassButton("Temizle", Icons.Rounded.Delete) { HayalNotificationListener.clearAll(); list = emptyList() }
            Spacer(Modifier.width(8.dp))
            GlassButton("Erişim izni", Icons.Rounded.Notifications) { ui.go("permissions") }
        }
        if (!listenerConnected) Panel(Modifier.fillMaxWidth()) {
            Text("Canlı bildirim bağlantısı kapalı. İzin ve Erişim Merkezi'nden 'HayalOS Bildirim Köprüsü' erişimini etkinleştir; ardından bu ekrana dönüp Yenile'ye bas.", color = Ink.muted, fontSize = 11.sp)
            GlassButton("Bildirim erişimini ayarla", Icons.Rounded.Notifications) { ui.go("permissions") }
        }
        if (list.isEmpty()) Text("Henüz bildirim alınmadı. Bazı Android TV cihazları uygulama bildirimlerini sistem genelinde göstermeyebilir.", color = Ink.muted, fontSize = 12.sp)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(list, key = { it.key }) { n ->
                val app = ui.apps.firstOrNull { it.pkg == n.packageName }
                Panel(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        when {
                            n.image != null -> {
                                Image(n.image.asImageBitmap(), null, Modifier.size(62.dp).clip(RoundedCornerShape(10.dp)))
                                Spacer(Modifier.width(10.dp))
                            }
                            app != null -> { Image(app.icon, null, Modifier.size(30.dp)); Spacer(Modifier.width(10.dp)) }
                        }
                        Column(Modifier.weight(1f)) {
                            Text(n.title, color = Ink.text, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(n.body, color = Ink.muted, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text((app?.label ?: n.packageName), color = h.a, fontSize = 9.sp)
                        }
                        Text(fmt.format(Date(n.time)), color = Ink.muted, fontSize = 10.sp)
                        FocusBox(Modifier.size(28.dp), CircleShape, onClick = {
                            HayalNotificationListener.dismiss(n.key)
                            list = list.filterNot { it.key == n.key }
                        }) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Close, "Bildirimi sil", tint = h.a, modifier = Modifier.size(15.dp))
                            }
                        }
                        GlassButton("Aç", Icons.Rounded.PlayArrow) {
                            val opened = HayalNotificationListener.openNotification(n.key)
                            if (!opened) runCatching {
                                ctx.packageManager.getLaunchIntentForPackage(n.packageName)?.let { ctx.startActivity(it) }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ───────────────────────── Kontrol merkezi ─────────────────────────
@Composable
private fun CCTile(title: String, sub: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, onClick: () -> Unit) {
    val h = LocalTheme.current.hues
    FocusBox(modifier, LocalTheme.current.shape(-4.dp), onClick = onClick) { f ->
        Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Icon(icon, null, tint = if (f) h.a else Ink.text, modifier = Modifier.size(24.dp))
            Column {
                Text(title, color = Ink.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(sub, color = Ink.muted, fontSize = 9.sp, maxLines = 1)
            }
        }
    }
}

@Composable
fun ControlCenterPage(ui: UiCtx, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val audio = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var vol by remember { mutableIntStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC) * 100 / audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)) }
    val s = ui.live.stats
    fun setVol(dir: Int) {
        try { audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir, AudioManager.FLAG_SHOW_UI) } catch (_: Exception) {}
        vol = audio.getStreamVolume(AudioManager.STREAM_MUSIC) * 100 / audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp).verticalScroll(rememberScrollState())) {
        PageHeader("Kontrol merkezi", "Menü tuşu ile her yerden açılır • işlemler cihaz yetkilerine göre çalışır", onBack)
        val tiles = listOf<Triple<String, String, Pair<androidx.compose.ui.graphics.vector.ImageVector, () -> Unit>>>(
            Triple("Wi‑Fi", s.net, Icons.Rounded.Wifi to { ui.system(Settings.ACTION_WIFI_SETTINGS) }),
            Triple("Bluetooth", when (ui.live.bluetooth) { true -> "Açık"; false -> "Kapalı"; null -> "Desteklenmiyor" }, Icons.Rounded.Bluetooth to { ui.system(Settings.ACTION_BLUETOOTH_SETTINGS) }),
            Triple("Ses +", "%$vol", Icons.Rounded.VolumeUp to { setVol(AudioManager.ADJUST_RAISE) }),
            Triple("Ses −", "%$vol", Icons.Rounded.VolumeDown to { setVol(AudioManager.ADJUST_LOWER) }),
            Triple("Ekran", "Çözünürlük ve görüntü", Icons.Rounded.Tune to { ui.system(Settings.ACTION_DISPLAY_SETTINGS) }),
            Triple("Uygulama yönetimi", "Android uygulamaları", Icons.Rounded.Apps to { ui.system(Settings.ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS) }),
            Triple("Depolama", s.storageText, Icons.Rounded.Storage to { ui.system(Settings.ACTION_INTERNAL_STORAGE_SETTINGS) }),
            Triple("Ekran koruyucu", "Sistem ayarı", Icons.Rounded.Dashboard to { ui.system("android.settings.DREAM_SETTINGS") }),
            Triple("Tema değiştir", LocalTheme.current.title, Icons.Rounded.Dashboard to { ui.cfg.cycle("theme", ui.cfg.theme, Themes.size) }),
            Triple("Bildirimler", ui.live.notifCount.toString() + " bildirim", Icons.Rounded.Notifications to { ui.go("notif") }),
            Triple("Açık uygulamalar", "Son kullanılanları yönet", Icons.Rounded.Apps to { ui.go("recent") }),
            Triple("Rahatsız Etmeyin", "Bildirim sessizliği ayarları", Icons.Rounded.Notifications to { ui.system(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS) }),
            Triple("RAM ve performans", s.ramText, Icons.Rounded.Storage to { ui.go("perf") }),
            Triple("TV girişleri", "HDMI ve TV kaynakları", Icons.Rounded.Tune to { ui.system("android.settings.TV_SETTINGS") }),
            Triple("Kumanda eşleme", "Kısa / uzun / çoklu basış", Icons.Rounded.Tune to { ui.go("advanced_remote") }),
            Triple("Cihaz güvenliği", "PIN ve Secure ADB", Icons.Rounded.Settings to { ui.go("advanced_security") }),
            Triple("Android ayarları", "Tüm sistem ayarları", Icons.Rounded.Settings to { ui.system(Settings.ACTION_SETTINGS) })
        )
        tiles.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth().height(84.dp).padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (t, sub, ic) -> CCTile(t, sub, ic.first, Modifier.weight(1f).fillMaxHeight(), ic.second) }
            }
        }
        Panel(Modifier.fillMaxWidth(), "Sistem bilgisi") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                MiniRing(s.ramPct, "RAM", 64.dp)
                MiniRing(s.storagePct, "Depolama", 64.dp)
                ui.live.battery?.let { MiniRing(it, "Pil", 64.dp) }
                Column {
                    Text(deviceName(), color = Ink.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")", color = Ink.muted, fontSize = 10.sp)
                    Text("Bellek: " + s.ramText, color = Ink.muted, fontSize = 10.sp)
                    Text("USB aygıt: " + ui.live.usb, color = Ink.muted, fontSize = 10.sp)
                    Text("HayalOS " + BuildConfig.VERSION_NAME, color = Ink.muted, fontSize = 10.sp)
                }
            }
        }
        MarketPulsePanel()
    }
}


@Composable
private fun MarketPulsePanel() {
    var snapshot by remember { mutableStateOf<MarketSnapshot?>(null) }
    var groupIndex by remember { mutableIntStateOf(0) }
    var loadFailed by remember { mutableStateOf(false) }
    var refreshKey by remember { mutableIntStateOf(0) }
    LaunchedEffect(refreshKey) {
        while (true) {
            val latest = withContext(Dispatchers.IO) { fetchMarketSnapshot() }
            if (latest != null) { snapshot = latest; loadFailed = false }
            else if (snapshot == null) loadFailed = true
            delay(120_000L)
        }
    }
    LaunchedEffect(Unit) {
        while (true) { delay(7_200L); groupIndex = (groupIndex + 1) % 3 }
    }
    val titles = listOf("ALTIN PİYASASI", "KRİPTO PİYASASI", "BORSA İSTANBUL")
    val subtitles = listOf("Değerli metaller • TL bazında", "Önde gelen coinler • TL", "BIST şirketleri • son işlem fiyatı")
    val accent = when (groupIndex) {
        0 -> Color(0xFFFFD36A); 1 -> Color(0xFFB99BFF); else -> Color(0xFF79B8FF)
    }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(Color(0xF014202E), Color(0xF00B1522), Color(0xF01A1B2C))))
            .border(1.dp, accent.copy(alpha = 0.30f), RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("PİYASA RADARI", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
                Text(titles[groupIndex] + "  •  " + subtitles[groupIndex], color = accent, fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(if (snapshot != null) "GÜNCEL VERİ" else if (loadFailed) "BAĞLANTI BEKLENİYOR" else "VERİ ALINIYOR",
                    color = if (snapshot != null) Color(0xFF80E0B1) else Color(0xFFFFC66D), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                FocusBox(Modifier.height(22.dp).width(66.dp), RoundedCornerShape(7.dp), onClick = { refreshKey++ }) { focused ->
                    Row(Modifier.fillMaxSize().background(if (focused) Color.White.copy(alpha = .12f) else Color.Transparent),
                        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Refresh, null, tint = accent, modifier = Modifier.size(11.dp))
                        Text("YENİLE", color = accent, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("DÖVİZ KURLARI", color = Color(0xFF74D6C5), fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.1.sp)
            Spacer(Modifier.width(7.dp))
            Text("USD • EUR • GBP • CHF / TL", color = Color(0xFF9BAABD), fontSize = 7.sp)
        }
        Spacer(Modifier.height(6.dp))
        val forexEntries = snapshot?.forex.orEmpty()
        if (forexEntries.isEmpty()) {
            Box(Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(12.dp)).background(Color(0x221D2A3A)),
                contentAlignment = Alignment.Center) {
                Text(if (loadFailed) "Döviz verisi alınamadı • bağlantı yeniden denenecek" else "Döviz kurları yükleniyor…",
                    color = Color(0xFFB9C5D4), fontSize = 9.sp)
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                forexEntries.take(4).forEach { quote -> MarketQuoteTile(quote, Color(0xFF74D6C5), Modifier.weight(1f)) }
            }
        }
        Spacer(Modifier.height(10.dp))
        Crossfade(targetState = groupIndex, animationSpec = tween(720), label = "market-group-fade") { active ->
            val activeEntries = when (active) {
                0 -> snapshot?.gold.orEmpty()
                1 -> snapshot?.crypto.orEmpty()
                else -> snapshot?.stocks.orEmpty()
            }
            if (activeEntries.isEmpty()) {
                Box(Modifier.fillMaxWidth().height(66.dp), contentAlignment = Alignment.Center) {
                    Text(if (loadFailed) "Piyasa verisine şu anda ulaşılamıyor. Yeniden denenecek." else "Güncel piyasa verileri yükleniyor…",
                        color = Color(0xFFB9C5D4), fontSize = 10.sp, textAlign = TextAlign.Center)
                }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    activeEntries.take(4).forEach { quote -> MarketQuoteTile(quote, accent, Modifier.weight(1f)) }
                }
            }
        }
        Spacer(Modifier.height(7.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(3) { index ->
                    Box(Modifier.width(if (index == groupIndex) 17.dp else 5.dp).height(4.dp).clip(CircleShape)
                        .background(if (index == groupIndex) accent else Color.White.copy(alpha = 0.24f)))
                }
            }
            Spacer(Modifier.weight(1f))
            Text(snapshot?.let { "Son kontrol: " + SimpleDateFormat("HH:mm", Locale("tr")).format(Date(it.fetchedAt)) } ?: "İnternet bağlantısı gerekir",
                color = Color(0xFF8998AA), fontSize = 7.sp)
        }
    }
}

@Composable
fun ForexRatesWidget(modifier: Modifier = Modifier, compact: Boolean = false) {
    var snapshot by remember { mutableStateOf<MarketSnapshot?>(null) }
    var failed by remember { mutableStateOf(false) }
    var marketIndex by remember { mutableIntStateOf(0) }
    var refreshKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(refreshKey) {
        while (true) {
            val latest = withContext(Dispatchers.IO) { fetchMarketSnapshot() }
            if (latest != null) { snapshot = latest; failed = false }
            else if (snapshot == null) failed = true
            delay(60_000L)
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(6_000L)
            marketIndex = (marketIndex + 1) % 4
        }
    }

    val titles = listOf("DÖVİZ KURLARI", "ALTIN PİYASASI", "KRİPTO / BITCOIN", "BORSA İSTANBUL")
    val subtitles = listOf("USD • EUR • GBP • CHF", "Gram • Çeyrek • Ons", "Bitcoin • Ethereum • önde gelen coinler", "BIST hisse senetleri")
    val entries = when (marketIndex) {
        0 -> snapshot?.forex.orEmpty()
        1 -> snapshot?.gold.orEmpty()
        2 -> snapshot?.crypto.orEmpty()
        else -> snapshot?.stocks.orEmpty()
    }
    val accent = when (marketIndex) {
        0 -> Color(0xFF74D6C5)
        1 -> Color(0xFFFFD36A)
        2 -> Color(0xFFB99BFF)
        else -> Color(0xFF79B8FF)
    }

    Column(
        modifier.fillMaxWidth().then(if (compact) Modifier.fillMaxHeight() else Modifier)
            .clip(RoundedCornerShape(if (compact) 13.dp else 16.dp))
            .background(Brush.linearGradient(listOf(Color(0xF0182D3B), Color(0xF0101D2B))))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(if (compact) 13.dp else 16.dp))
            .padding(horizontal = if (compact) 9.dp else 12.dp, vertical = if (compact) 9.dp else 8.dp),
        verticalArrangement = if (compact) Arrangement.SpaceEvenly else Arrangement.spacedBy(6.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(titles[marketIndex], color = accent, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.7.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(if (snapshot != null) "● CANLI" else if (failed) "ÇEVRİMDIŞI" else "…",
                    color = if (snapshot != null) Color(0xFF80E0B1) else Color(0xFFFFC66D), fontSize = 7.sp, fontWeight = FontWeight.Bold)
                FocusBox(Modifier.size(22.dp), CircleShape, onClick = { refreshKey++ }) { focused ->
                    Box(Modifier.fillMaxSize().background(if (focused) Color.White.copy(alpha = .16f) else Color.Transparent), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Refresh, "Piyasayı yenile", tint = accent, modifier = Modifier.size(13.dp))
                    }
                }
            }
        }
        Text(subtitles[marketIndex], color = Color(0xFF8FA6B8), fontSize = 6.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Crossfade(targetState = marketIndex, animationSpec = tween(380), label = "forex-market-rotation") { active ->
            val activeEntries = when (active) {
                0 -> snapshot?.forex.orEmpty()
                1 -> snapshot?.gold.orEmpty()
                2 -> snapshot?.crypto.orEmpty()
                else -> snapshot?.stocks.orEmpty()
            }
            if (activeEntries.isEmpty()) {
                Box(Modifier.fillMaxWidth().height(if (compact) 60.dp else 48.dp), contentAlignment = Alignment.Center) {
                    Text(if (failed) "Piyasa verisi alınamadı; yeniden denenecek" else "Veriler yükleniyor…",
                        color = Color(0xFFB9C5D4), fontSize = 8.sp, textAlign = TextAlign.Center)
                }
            } else if (compact) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    activeEntries.take(4).forEach { quote ->
                        Row(Modifier.fillMaxWidth().height(22.dp).clip(RoundedCornerShape(7.dp))
                            .background(Color(0x33263849)).padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text(quote.symbol.ifBlank { quote.name }, color = Color(0xFF9EB6C8), fontSize = 7.sp,
                                fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(String.format(Locale("tr", "TR"), "%,.2f ₺", quote.price), color = Color.White, fontSize = 8.sp,
                                fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            Spacer(Modifier.width(4.dp))
                            Text(quote.changePct?.let { String.format(Locale("tr", "TR"), "%+.1f%%", it) } ?: "—",
                                color = when { quote.changePct == null -> Color(0xFFB5C0CF); quote.changePct >= 0 -> Color(0xFF73D9A5); else -> Color(0xFFFF8585) },
                                fontSize = 6.sp, maxLines = 1)
                        }
                    }
                }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    activeEntries.take(4).forEach { quote -> MarketQuoteTile(quote, accent, Modifier.weight(1f)) }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            repeat(4) { index ->
                Box(Modifier.padding(horizontal = 2.dp).width(if (index == marketIndex) 13.dp else 4.dp)
                    .height(3.dp).clip(CircleShape).background(if (index == marketIndex) accent else Color.White.copy(alpha = 0.25f)))
            }
            Spacer(Modifier.width(6.dp))
            Text(snapshot?.let { SimpleDateFormat("HH:mm", Locale("tr")).format(Date(it.fetchedAt)) + " • 6 sn" } ?: "Veri bekleniyor",
                color = Color(0xFF8FA6B8), fontSize = 6.sp, maxLines = 1)
        }
    }
}

@Composable
private fun MarketQuoteTile(quote: MarketQuote, accent: Color, modifier: Modifier = Modifier) {
    val changeColor = when {
        quote.changePct == null -> Color(0xFFB5C0CF)
        quote.changePct >= 0.0 -> Color(0xFF73D9A5)
        else -> Color(0xFFFF8585)
    }
    Column(modifier.height(72.dp).clip(RoundedCornerShape(13.dp))
        .background(Brush.linearGradient(listOf(Color(0xFF243448), Color(0xFF172334))))
        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(13.dp))
        .padding(horizontal = 9.dp, vertical = 7.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(23.dp).clip(CircleShape).background(accent.copy(alpha = 0.17f)), contentAlignment = Alignment.Center) {
                Text(quote.icon, color = accent, fontSize = if (quote.icon.length > 2) 7.sp else 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f)) {
                Text(quote.name, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(quote.symbol, color = Color(0xFF9BAABD), fontSize = 7.sp, maxLines = 1)
            }
        }
        Text(String.format(Locale("tr", "TR"), "%,.2f ₺", quote.price), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        Text(quote.changePct?.let { String.format(Locale("tr", "TR"), "%+.2f%%", it) } ?: "Referans kur",
            color = changeColor, fontSize = 8.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}


// ───────────────────────── Widget Studio ─────────────────────────
@Composable
fun WidgetStudioPage(ui: UiCtx, onBack: () -> Unit) {
    val c = ui.cfg
    val context = LocalContext.current
    val themeId = LocalTheme.current.id
    LaunchedEffect(themeId) { WidgetLayoutState.load(context, themeId, defaultWidgetsForTheme(themeId)) }

    val catalog = listOf(
        Triple("clock", "Saat ve tarih", "Cihaz saati ve tarih bilgisi"),
        Triple("weather", "Hava durumu", "Open-Meteo • şehir: ${ui.city.name}"),
        Triple("prayer", "Namaz vakitleri", "Diyanet yöntemi • şehir: ${Cities[PrayerPrefs.city(context)].name} • günlük/haftalık/aylık"),
        Triple("quran", "Kur’an-ı Kerim", "114 sûre • Arapça metin • Türkçe meal • sesli okuma"),
        Triple("system", "Sistem durumu", "RAM, depolama, pil ve ağ"),
        Triple("media", "Şu an çalıyor", "MediaSession ve bildirim erişimi"),
        Triple("continue", "Kaldığın yerden devam et", "Son medya oturumundan devam et"),
        Triple("recent", "Son uygulamalar", "Son açılan uygulamalar"),
        Triple("favorites", "Favoriler", "Favori uygulamalar"),
        Triple("quick", "Hızlı erişim", "Wi‑Fi, Bluetooth, ekran ve ses"),
        Triple("analog", "Analog saat", "Canlı analog saat"),
        Triple("calendar", "Takvim", "Aylık takvim"),
        Triple("world", "Dünya saati", "İstanbul, Londra, New York, Tokyo ve Dubai"),
        Triple("notes", "Kişisel not", "Ana ekranda düzenlenebilir not"),
        Triple("timer", "Zamanlayıcı", "5 / 10 / 15 / 30 dakika"),
        Triple("news", "Haberler / RSS", "BBC Türkçe akışı ve çevrimdışı önbellek"),
        Triple("sports", "Spor sonuçları", "ESPN futbol skorları ve fikstür"),
        Triple("exchange", "Döviz kurları", "EUR bazlı USD, TRY ve GBP"),
        Triple("appcards", "Uygulama özellik kartları", "Uygulamalar bölümünden kişisel uygulama kartı oluştur"),
     )
    fun enabled(key: String): Boolean = WidgetLayoutState.isVisible(key)
    fun toggle(key: String) { WidgetLayoutState.toggleVisibility(context, themeId, key) }
    val orderedCatalog = WidgetLayoutState.order.mapNotNull { savedKey -> catalog.firstOrNull { it.first == savedKey } } +
        catalog.filter { item -> item.first !in WidgetLayoutState.order }

    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PageHeader("Widget Studio", "${themeId.uppercase()} • Widget ekle, kaldır, sırala ve boyutlandır", onBack) {
            GlassButton("Studio teması", Icons.Rounded.Dashboard) {
                c.setInt("theme", c.theme, Themes.indexOfFirst { it.id == "studio" }.coerceAtLeast(0))
            }
        }
        Panel(Modifier.fillMaxWidth(), "Aktif tema") {
            Text("Yaptığın değişiklikler yalnızca $themeId teması için kaydedilir. Bir widget'ı kapatmak kaldırır; yeniden açmak tekrar ekler.", color = Ink.muted, fontSize = 10.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GlassButton("Varsayılan düzene dön", Icons.Rounded.Tune) { WidgetLayoutState.reset(context, themeId, defaultWidgetsForTheme(themeId)) }
                GlassButton("Tüm widget'ları aç", Icons.Rounded.Apps) { catalog.forEach { if (!enabled(it.first)) toggle(it.first) } }
            }
        }
        androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(orderedCatalog, key = { it.first }) { item ->
                val key = item.first
                Panel(Modifier.fillMaxWidth(), item.second, pad = 8.dp) {
                    Text(item.third, color = Ink.muted, fontSize = 9.sp)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(if (enabled(key)) "Ana ekranda" else "Kitaplıkta", color = if (enabled(key)) LocalTheme.current.hues.a else Ink.muted, fontSize = 9.sp, modifier = Modifier.weight(1f))
                        GlassButton(if (enabled(key)) "Kaldır" else "Ekle", if (enabled(key)) Icons.Rounded.Delete else Icons.Rounded.Apps) { toggle(key) }
                        GlassButton("↑", Icons.Rounded.Tune) { WidgetLayoutState.move(context, themeId, key, -1) }
                        GlassButton("↓", Icons.Rounded.Tune) { WidgetLayoutState.move(context, themeId, key, 1) }
                        GlassButton(if ((WidgetLayoutState.sizes[key] ?: 1) == 1) "Büyüt" else "Küçült", Icons.Rounded.Tune) { WidgetLayoutState.cycleSize(context, themeId, key) }
                        GlassButton("Renk", Icons.Rounded.Tune) { WidgetLayoutState.cycleAccent(context, themeId, key) }
                    }
                }
            }
        }
        Text("Dock görünürlüğü ve yönü de aktif tema ayarlarından bağımsız yönetilir.", color = Ink.muted, fontSize = 9.sp)
    }
}

// ───────────────────────── Yedekleme ─────────────────────────
private fun backupFile(ctx: Context): File = File(ctx.getExternalFilesDir(null) ?: ctx.filesDir, "hayalos-backup.json")

fun exportBackup(ctx: Context): String? = try {
    val options = ctx.getSharedPreferences("hayalos_backup_options", Context.MODE_PRIVATE)
    val file = backupFile(ctx)
    file.writeText(
        HayalBackup.create(
            ctx,
            includeWidgets = options.getBoolean("include_widgets", true),
            includePrayer = options.getBoolean("include_prayer", true),
            includeFeedSources = options.getBoolean("include_feeds", true),
            includeUpdates = options.getBoolean("include_updates", true),
            includeDockAppearance = options.getBoolean("include_dock", true),
            includeIcons = options.getBoolean("include_icons", true),
            includeContinueMedia = options.getBoolean("include_continue", true),
            includeContentUpdates = options.getBoolean("include_content_updates", true)
        )
    )
    file.absolutePath
} catch (_: Exception) { null }

/** Yeni tam yedek biçimini kullanır; eski v3 yedeklerini de içe aktarabilir. */
fun importBackup(ctx: Context): Boolean {
    return try {
        val file = backupFile(ctx)
        if (!file.exists()) return false
        val root = JSONObject(file.readText())
        if (root.optString("application") == "com.hayalos.launcher") {
            HayalBackup.restore(ctx, root.toString())
        } else {
            if (root.optString("app") != "HayalOS") return false
            val prefs = root.getJSONObject("prefs")
            val values = mutableMapOf<String, Any>()
            prefs.keys().forEach { key ->
                val item = prefs.getJSONObject(key)
                when (item.getString("t")) {
                    "i" -> values[key] = item.getInt("v")
                    "l" -> values[key] = item.getLong("v")
                    "b" -> values[key] = item.getBoolean("v")
                    "s" -> values[key] = item.getString("v")
                    "set" -> {
                        val array = item.getJSONArray("v")
                        values[key] = (0 until array.length()).map { array.getString(it) }.toSet()
                    }
                }
            }
            val editor = ctx.getSharedPreferences("hayalos_v2", Context.MODE_PRIVATE).edit().clear()
            values.forEach { (key, value) ->
                when (value) {
                    is Int -> editor.putInt(key, value)
                    is Long -> editor.putLong(key, value)
                    is Boolean -> editor.putBoolean(key, value)
                    is String -> editor.putString(key, value)
                    is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toSet())
                }
            }
            editor.commit() && runCatching {
                kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
                    HayalSettingsRepository(ctx).restoreConfigValues(values)
                    HayalBackup.syncLibrary(ctx, values)
                }
            }.isSuccess
        }
    } catch (_: Exception) { false }
}

private fun Context.findActivity(): Activity? {
    var c = this
    while (c is ContextWrapper) { if (c is Activity) return c; c = c.baseContext }
    return null
}

// ───────────────────────── Tuş test ekranı ─────────────────────────
@Composable
fun KeyTestPage(onBack: () -> Unit) {
    val log = remember { mutableStateListOf<String>() }
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(100); try { fr.requestFocus() } catch (_: Exception) {} }
    Column(
        Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp)
            .onPreviewKeyEvent { e ->
                if (e.key == Key.Back) false else {
                    val n = e.nativeKeyEvent
                    log.add(0, AndroidKeyEvent.keyCodeToString(n.keyCode) + " (" + n.keyCode + ") • scan " + n.scanCode + " • " + (if (e.type == KeyEventType.KeyDown) "BAS" else "BIRAK"))
                    while (log.size > 14) log.removeAt(log.lastIndex)
                    true
                }
            }
            .focusRequester(fr).focusable()
    ) {
        PageHeader("Tuş test ekranı", "Kumandada bir tuşa bas • Geri tuşu çıkar", onBack)
        if (log.isEmpty()) Text("Henüz tuş basılmadı.", color = Ink.muted, fontSize = 12.sp)
        log.forEachIndexed { i, l -> Text(l, color = if (i == 0) LocalTheme.current.hues.a else Ink.muted, fontSize = if (i == 0) 18.sp else 12.sp, fontWeight = if (i == 0) FontWeight.Bold else FontWeight.Normal) }
    }
}

// ───────────────────────── Varsayılan ana ekran ─────────────────────────
private fun isHayalOsDefaultHome(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= 29) {
        val manager = context.getSystemService(android.app.role.RoleManager::class.java)
        if (manager?.isRoleAvailable(android.app.role.RoleManager.ROLE_HOME) == true) {
            return manager.isRoleHeld(android.app.role.RoleManager.ROLE_HOME)
        }
    }
    val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    val resolved = context.packageManager.resolveActivity(homeIntent, 0)
    return resolved?.activityInfo?.packageName == context.packageName
}

private fun requestHayalOsHomeRole(context: Context) {
    try {
        if (Build.VERSION.SDK_INT >= 29) {
            val manager = context.getSystemService(android.app.role.RoleManager::class.java)
            if (manager != null && manager.isRoleAvailable(android.app.role.RoleManager.ROLE_HOME)) {
                if (manager.isRoleHeld(android.app.role.RoleManager.ROLE_HOME)) {
                    Toast.makeText(context, "HayalOS zaten varsayılan ana ekran.", Toast.LENGTH_SHORT).show()
                } else {
                    context.startActivity(manager.createRequestRoleIntent(android.app.role.RoleManager.ROLE_HOME))
                }
            } else {
                context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
            }
        } else {
            context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
        }
    } catch (_: Exception) {
        Toast.makeText(context, "Varsayılan ana ekran ayarları açılamadı. Cihaz ayarlarından HayalOS'u seç.", Toast.LENGTH_LONG).show()
    }
}

private fun isAmazonFireDevice(): Boolean {
    return Build.MANUFACTURER.equals("Amazon", ignoreCase = true) ||
        Build.BRAND.equals("Amazon", ignoreCase = true) ||
        Build.DEVICE.startsWith("aft", ignoreCase = true)
}

// ───────────────────────── Ayarlar ─────────────────────────
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun SettingsPage(ui: UiCtx, all: List<TvApp>, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val c = ui.cfg
    val store = ui.store
    val advanced = remember { AdvancedPrefs(ctx) }
    val settingsRepository = remember { HayalSettingsRepository(ctx) }
    val scope = rememberCoroutineScope()
    val tabs = listOf("Görünüm", "Ana ekran", "Widget'ler", "Uygulamalar", "Dock", "Akıllı sahneler", "Profiller ve güvenlik", "Kumanda", "Ses ve medya", "Bildirimler", "İzinler", "Güncellemeler", "Yedekleme", "Sistem", "IPTV / Akış", "Oyunlar")
    var tab by rememberSaveable { mutableIntStateOf(1) }
    val glassNames = listOf("Düşük", "Orta", "Yüksek")
    val sizeNames = listOf("Küçük", "Orta", "Büyük")
    val activeTheme = Themes[c.theme.intValue.coerceIn(0, Themes.size - 1)]
    LaunchedEffect(activeTheme.id) {
        WidgetLayoutState.load(ctx, activeTheme.id, defaultWidgetsForTheme(activeTheme.id))
    }
    var automaticUpdateCheck by remember {
        mutableStateOf(ctx.getSharedPreferences("hayalos_update", Context.MODE_PRIVATE).getBoolean("auto_check", true))
    }
    var updateSettingsRevision by remember { mutableIntStateOf(0) }
    val updateCheckInterval = remember(updateSettingsRevision) { HayalUpdateNotifier.checkIntervalMinutes(ctx) }
    val updateWifiOnly = remember(updateSettingsRevision) { HayalUpdateNotifier.wifiOnly(ctx) }
    val updateNotifications = remember(updateSettingsRevision) { HayalUpdateNotifier.notificationsEnabled(ctx) }
    val updateCheckOnStartup = remember(updateSettingsRevision) { HayalUpdateNotifier.checkOnStartup(ctx) }
    val notificationPrefs = remember(ctx) { ctx.getSharedPreferences("hayalos_notifications", Context.MODE_PRIVATE) }
    var notificationSettingsRevision by remember { mutableIntStateOf(0) }
    val headsUpEnabled = remember(notificationSettingsRevision) { notificationPrefs.getBoolean("heads_up_enabled", true) }
    val notificationDuration = remember(notificationSettingsRevision) { notificationPrefs.getInt("duration_seconds", 6).coerceIn(3, 15) }
    val notificationIconVisible = remember(notificationSettingsRevision) { notificationPrefs.getBoolean("show_app_icon", true) }
    val notificationBodyVisible = remember(notificationSettingsRevision) { notificationPrefs.getBoolean("show_body_preview", true) }
    val notificationBodyMaxLines = remember(notificationSettingsRevision) { notificationPrefs.getInt("body_max_lines", 2).coerceIn(1, 4) }
    val notificationCardOpacity = remember(notificationSettingsRevision) { notificationPrefs.getInt("card_opacity", 95).coerceIn(65, 100) }
    val notificationCardPosition = remember(notificationSettingsRevision) { notificationPrefs.getString("card_position", "top_end") ?: "top_end" }
    val backupOptions = remember(ctx) { ctx.getSharedPreferences("hayalos_backup_options", Context.MODE_PRIVATE) }
    var backupSettingsRevision by remember { mutableIntStateOf(0) }
    val backupWidgets = remember(backupSettingsRevision) { backupOptions.getBoolean("include_widgets", true) }
    val backupPrayer = remember(backupSettingsRevision) { backupOptions.getBoolean("include_prayer", true) }
    val backupFeeds = remember(backupSettingsRevision) { backupOptions.getBoolean("include_feeds", true) }
    val backupUpdates = remember(backupSettingsRevision) { backupOptions.getBoolean("include_updates", true) }
    val backupDock = remember(backupSettingsRevision) { backupOptions.getBoolean("include_dock", true) }
    val backupIcons = remember(backupSettingsRevision) { backupOptions.getBoolean("include_icons", true) }
    val backupContinue = remember(backupSettingsRevision) { backupOptions.getBoolean("include_continue", true) }
    val backupContentUpdates = remember(backupSettingsRevision) { backupOptions.getBoolean("include_content_updates", true) }
    fun toggleBackupOption(key: String, current: Boolean) {
        backupOptions.edit().putBoolean(key, !current).apply()
        backupSettingsRevision++
    }
    var iptvSettingsRevision by remember { mutableIntStateOf(0) }
    val iptvAutoPlay = remember(iptvSettingsRevision) { IptvPreferences.autoPlay(ctx) }
    val iptvAutoNext = remember(iptvSettingsRevision) { IptvPreferences.autoNext(ctx) }
    val iptvAutoReconnect = remember(iptvSettingsRevision) { IptvPreferences.autoReconnect(ctx) }
    val iptvTurkish = remember(iptvSettingsRevision) { IptvPreferences.preferTurkish(ctx) }
    val iptvFillScreen = remember(iptvSettingsRevision) { IptvPreferences.fillScreen(ctx) }
    val iptvZapInfo = remember(iptvSettingsRevision) { IptvPreferences.zapInfo(ctx) }
    val iptvHideAdult = remember(iptvSettingsRevision) { IptvPreferences.hideAdult(ctx) }
    val iptvSortAz = remember(iptvSettingsRevision) { IptvPreferences.sortAz(ctx) }
    val iptvBufferProfile = remember(iptvSettingsRevision) { IptvPreferences.bufferProfile(ctx) }
    val iptvRefreshMinutes = remember(iptvSettingsRevision) { IptvPreferences.refreshMinutes(ctx) }
    var gameSettingsRevision by remember { mutableIntStateOf(0) }
    val gameCardSize = remember(gameSettingsRevision) { HayalGamePrefs.cardSize(ctx) }
    val gameShowDescriptions = remember(gameSettingsRevision) { HayalGamePrefs.showDescriptions(ctx) }
    val gameShowCategories = remember(gameSettingsRevision) { HayalGamePrefs.showCategories(ctx) }
    val gameShowPlayerCount = remember(gameSettingsRevision) { HayalGamePrefs.showPlayerCount(ctx) }
    val gameMemoryPairs = remember(gameSettingsRevision) { HayalGamePrefs.memoryPairs(ctx) }
    val gameFourTileChance = remember(gameSettingsRevision) { HayalGamePrefs.fourTileChance(ctx) }
    var soundSettingsRevision by remember { mutableIntStateOf(0) }
    val soundStandardLevel = remember(soundSettingsRevision) { advanced.soundLevel("standard") }
    val soundCinemaLevel = remember(soundSettingsRevision) { advanced.soundLevel("cinema") }
    val soundNightLevel = remember(soundSettingsRevision) { advanced.soundLevel("night") }
    val soundDialogueLevel = remember(soundSettingsRevision) { advanced.soundLevel("dialogue") }
    val soundMusicLevel = remember(soundSettingsRevision) { advanced.soundLevel("music") }
    val dockAppearancePrefs = remember(ctx) { ctx.getSharedPreferences("hayalos_dock_appearance", Context.MODE_PRIVATE) }
    var dockSettingsRevision by remember { mutableIntStateOf(0) }
    val dockSource = remember(dockSettingsRevision) { dockAppearancePrefs.getString("source", "smart") ?: "smart" }
    val dockMaxItems = remember(dockSettingsRevision) { dockAppearancePrefs.getInt("maxItems", 9).coerceIn(4, 16) }
    val dockSourceLabel = when (dockSource) {
        "favorites" -> "Yalnızca favoriler"
        "recent" -> "Son kullanılanlar"
        "popular" -> "En çok açılanlar"
        "all" -> "Tüm uygulamalar"
        else -> "Akıllı öneriler"
    }
    fun widgetSetting(key: String, title: String, description: String, enabled: Boolean, update: (Boolean) -> Unit): SRow {
        val moduleEnabled = when (key) {
            "clock", "weather", "calendar", "world", "notes", "timer", "analog" -> c.moduleLifestyle.value
            "prayer", "quran" -> c.modulePrayer.value
            "news" -> c.moduleNews.value
            "sports" -> c.moduleSports.value
            "exchange" -> c.moduleFinance.value
            "media", "continue" -> c.moduleMedia.value
            else -> true
        }
        val shown = WidgetLayoutState.isVisible(key) && enabled && moduleEnabled
        return SRow(title, description, onOff(shown)) {
            val next = !shown
            if (next && !moduleEnabled) {
                when (key) {
                    "clock", "weather", "calendar", "world", "notes", "timer", "analog" ->
                        c.setModuleEnabled("lifestyle", c.moduleLifestyle, true)
                    "prayer", "quran" -> c.setModuleEnabled("prayer", c.modulePrayer, true)
                    "news" -> c.setModuleEnabled("news", c.moduleNews, true)
                    "sports" -> c.setModuleEnabled("sports", c.moduleSports, true)
                    "exchange" -> c.setModuleEnabled("finance", c.moduleFinance, true)
                    "media", "continue" -> c.setModuleEnabled("media", c.moduleMedia, true)
                }
            }
            if (WidgetLayoutState.isVisible(key) != next) {
                WidgetLayoutState.toggleVisibility(ctx, activeTheme.id, key)
            }
            update(next)
        }
    }
    // Android'in resmi Settings intent'leri: üretici/Android sürümünde bulunmayanlar güvenli uyarı verir.
    fun batchShortcutRows(section: Int): List<SRow> {
        val shortcuts: Map<Int, List<Triple<String, String, String>>> = mapOf(
            1 to listOf(
                Triple("Gece ekranı ve mavi ışık filtresi", "Android destekliyorsa gece ekranı renk sıcaklığını yönetir", "android.settings.NIGHT_DISPLAY_SETTINGS"),
                Triple("Altyazı biçimlendirme", "Altyazı boyutu, renk ve arka planını sistemde düzenler", "android.settings.CAPTIONING_SETTINGS"),
                Triple("Otomatik ekran döndürme", "Telefon/tablet cihazlarda otomatik döndürme tercihlerini açar", "android.settings.AUTO_ROTATE_SETTINGS"),
                Triple("Haftanın ilk günü", "Takvim uygulamaları için sistemde haftanın ilk gününü seçer", "android.settings.FIRST_DAY_OF_WEEK_SETTINGS"),
                Triple("Ölçü birimi sistemi", "Metrik veya emperyal ölçü tercihlerini yönetir", "android.settings.MEASUREMENT_SYSTEM_SETTINGS"),
                Triple("Sıcaklık birimi", "Desteklenen sistemlerde Celsius/Fahrenheit tercihini değiştirir", "android.settings.TEMPERATURE_UNIT_SETTINGS")
            ),
            2 to listOf(
                Triple("Bölgesel tercihler", "Tarih, sayı ve bölgesel biçim tercihlerini sistemde yönetir", "android.settings.REGIONAL_PREFERENCES_SETTINGS"),
                Triple("Ülke ve bölge seçimi", "Android'in sunduğu bölge ayarlarını açar", "android.settings.REGION_SETTINGS"),
                Triple("Ana saat dilimi", "Destekleyen cihazlarda ev saat dilimini belirler", "android.settings.HOME_TIME_ZONE_SETTINGS"),
                Triple("Sistem arama tercihleri", "Android'in genel arama sağlayıcısı ayarlarını açar", "android.search.action.SEARCH_SETTINGS"),
                Triple("Uygulama arama ayarları", "Cihaz destekliyorsa uygulama araması tercihlerini yönetir", "android.settings.APP_SEARCH_SETTINGS"),
                Triple("Hızlı başlatma kısayolları", "Sistemin sunduğu hızlı başlatma kısayollarını yapılandırır", "android.settings.QUICK_LAUNCH_SETTINGS"),
                Triple("Kişisel sözlük", "Sistem klavyesinde kayıtlı kelimeleri yönetir", "android.settings.USER_DICTIONARY_SETTINGS"),
                Triple("Tarih biçimi ve bölgesel takvim", "Android tarih ve takvim biçimi seçeneklerini açar", "android.settings.DATE_SETTINGS")
            ),
            3 to listOf(
                Triple("Hızlı erişim cüzdanı", "Destekleyen cihazlarda kilit ekranı cüzdan kısayolunu yönetir", "android.settings.QUICK_ACCESS_WALLET_SETTINGS"),
                Triple("VR bildirim dinleyicileri", "Sanal gerçeklik bildirim erişimi ayarlarını açar", "android.settings.VR_LISTENER_SETTINGS"),
                Triple("WebView sağlayıcısı", "Destekleyen Android sürümlerinde sistem WebView sağlayıcısını seçer", "android.settings.WEBVIEW_SETTINGS"),
                Triple("Sistem güncelleme ekranı", "Üreticinin Android sistem güncelleme sayfasını açar", "android.settings.SYSTEM_UPDATE_SETTINGS"),
                Triple("Hafıza kartı yönetimi", "microSD veya çıkarılabilir depolama ayarlarını açar", "android.settings.MEMORY_CARD_SETTINGS")
            ),
            4 to listOf(
                Triple("Uygulama tercihleri", "Yüklü uygulamaların sistem genelindeki yönetim ayarlarını açar", "android.settings.APPLICATION_SETTINGS"),
                Triple("Varsayılan açılma bağlantıları", "HayalOS uygulamasının desteklenen bağlantı açma tercihlerini yönetir", "pkg:android.settings.APP_OPEN_BY_DEFAULT_SETTINGS"),
                Triple("Uygulama kullanım ayrıntıları", "HayalOS için sunulan kullanım erişimi ayrıntılarını açar", "pkg:android.settings.APP_USAGE_SETTINGS"),
                Triple("HayalOS uygulama dili", "Android destekliyorsa uygulamaya özel dil seçimini açar", "pkg:android.settings.APP_LOCALE_SETTINGS"),
                Triple("Uygulama baloncuk bildirimleri", "HayalOS için baloncuk bildirim tercihlerini açar", "pkg:android.settings.APP_NOTIFICATION_BUBBLE_SETTINGS"),
                Triple("Öne çıkarılmış bildirim izinleri", "Android sürümü destekliyorsa önemli bildirim yetkilerini açar", "pkg:android.settings.APP_NOTIFICATION_PROMOTION_SETTINGS"),
                Triple("Bildirim gönderen uygulamalar", "Bildirim oluşturan uygulamaların sistem listesini gösterir", "android.settings.ALL_APPS_NOTIFICATION_SETTINGS")
            ),
            5 to listOf(
                Triple("Fiziksel klavye düzeni", "USB veya Bluetooth klavyenin donanım düzenini yapılandırır", "android.settings.HARD_KEYBOARD_SETTINGS"),
                Triple("Klavye dil ve alt düzenleri", "Etkin giriş yöntemlerinin dil ve alt düzenlerini yönetir", "android.settings.INPUT_METHOD_SUBTYPE_SETTINGS"),
                Triple("Sesli giriş sağlayıcısı", "Desteklenen cihazlarda sesli giriş yöntemlerini seçer", "android.settings.VOICE_INPUT_SETTINGS"),
                Triple("Otomatik doldurma hizmeti", "Android destekliyorsa otomatik doldurma sağlayıcısı seçimini açar", "pkg:android.settings.REQUEST_SET_AUTOFILL_SERVICE"),
                Triple("Çevre birimi özelleştirme", "Üretici destekliyorsa kumanda ve bağlı çevre birimi özelleştirmelerini yönetir", "android.settings.MANAGE_PERIPHERAL_CUSTOMIZATION"),
                Triple("Kısayol başlatıcı tercihleri", "Sistem hızlı başlatma kısayolları için yönetim ekranını açar", "android.settings.QUICK_LAUNCH_SETTINGS"),
                Triple("Klavye sözlük yönetimi", "Kullanıcı tarafından eklenen kelime ve düzeltmeleri açar", "android.settings.USER_DICTIONARY_SETTINGS")
            ),
            6 to listOf(
                Triple("Otomatik Rahatsız Etmeyin kuralları", "Zaman ve etkinlik tabanlı otomatik sessiz mod kurallarını yönetir", "android.settings.ACTION_CONDITION_PROVIDER_SETTINGS"),
                Triple("Rahatsız Etmeyin öncelikleri", "İzin verilen arama, alarm ve bildirim önceliklerini ayarlar", "android.settings.ZEN_MODE_PRIORITY_SETTINGS"),
                Triple("Gece ekranı sahnesi", "Cihazın yerleşik gece ekranı filtresini açar", "android.settings.NIGHT_DISPLAY_SETTINGS"),
                Triple("Pil tasarrufu sahnesi", "Android enerji tasarrufu modunun sistem seçeneklerini açar", "android.settings.BATTERY_SAVER_SETTINGS"),
                Triple("Ebeveyn gözetimi ayarları", "Üretici veya Android sürümü destekliyorsa gözetim ayarlarını açar", "android.settings.SUPERVISION_SETTINGS")
            ),
            7 to listOf(
                Triple("Uygulama kilidi", "Üretici arayüzü sunuyorsa uygulama kilidi yönetimini açar", "android.settings.APP_LOCK_SETTINGS"),
                Triple("Biyometrik kayıt", "Desteklenen cihazlarda parmak izi veya biyometrik kayıt ekranını açar", "android.settings.BIOMETRIC_ENROLL"),
                Triple("Kimlik bilgisi sağlayıcısı", "Android destekliyorsa kimlik bilgisi sağlayıcı izinlerini yönetir", "pkg:android.settings.CREDENTIAL_PROVIDER"),
                Triple("Gözetim ve aile denetimi", "Cihazda sunulan aile/gözetim ayarlarını açar", "android.settings.SUPERVISION_SETTINGS"),
                Triple("Kişi erişim yönetimi", "Android destekliyorsa kişi yönetim izinlerini gösterir", "android.settings.MANAGE_CONTACTS"),
                Triple("Asistan ses erişimi", "Destekleyen Android sürümlerinde asistan ses erişimini yönetir", "pkg:android.settings.MANAGE_ASSISTANT_AUDIO"),
                Triple("Gelişmiş bellek koruması", "Destekleyen Android sürümlerinde bellek koruma ayarlarını açar", "android.settings.ADVANCED_MEMORY_PROTECTION_SETTINGS"),
                Triple("Biyometrik ve ekran kilidi", "Üretici güvenlik ekranını destekliyorsa kilit yöntemlerini yönetir", "android.settings.SECURITY_SETTINGS")
            ),
            8 to listOf(
                Triple("Donanım klavye ayarı", "Kumandaya bağlı USB/Bluetooth klavye düzenini açar", "android.settings.HARD_KEYBOARD_SETTINGS"),
                Triple("Giriş yöntemi alt düzenleri", "Klavye dili ve tuş düzeni seçeneklerini gösterir", "android.settings.INPUT_METHOD_SUBTYPE_SETTINGS"),
                Triple("Sesli komut girişi", "Uygun cihazlarda sesli giriş sağlayıcılarını yönetir", "android.settings.VOICE_INPUT_SETTINGS"),
                Triple("Kullanıcı klavye sözlüğü", "Kumanda ile kullanılan klavyenin kişisel sözlüğünü düzenler", "android.settings.USER_DICTIONARY_SETTINGS"),
                Triple("NFC cihaz ayarları", "NFC donanımı bulunan cihazlarda NFC ayarlarını açar", "android.settings.NFC_SETTINGS"),
                Triple("NFC paylaşım ayarları", "Destekleyen cihazlarda NFC üzerinden paylaşım ayarlarını açar", "android.settings.NFCSHARING_SETTINGS"),
                Triple("Temassız ödeme seçenekleri", "NFC ödeme donanımı ve servisi varsa tercihleri açar", "android.settings.NFC_PAYMENT_SETTINGS")
            ),
            9 to listOf(
                Triple("Hızlı ses paneli", "Android destekliyorsa kompakt sistem ses panelini açar", "android.settings.panel.action.VOLUME"),
                Triple("Altyazı ve işitme desteği", "Video altyazısı ve işitme erişilebilirliği seçeneklerini yönetir", "android.settings.CAPTIONING_SETTINGS"),
                Triple("Sesli giriş ayarları", "Sesli giriş hizmeti ve giriş yöntemlerini sistemde yönetir", "android.settings.VOICE_INPUT_SETTINGS"),
                Triple("Gece ekranı ve renk filtresi", "Gece görüntü filtresi ayarlarını açar", "android.settings.NIGHT_DISPLAY_SETTINGS"),
                Triple("Ses çıkış paneli", "Cihaz destekliyorsa ses/çıkış hızlı ayar panelini açar", "android.settings.panel.action.VOLUME")
            ),
            10 to listOf(
                Triple("Bildirim asistanı", "Android destekliyorsa bildirim asistanı hizmetlerini yönetir", "android.settings.NOTIFICATION_ASSISTANT_SETTINGS"),
                Triple("Otomatik sessiz mod kuralları", "Bildirim ve sessiz mod için otomatik kural listesini açar", "android.settings.ACTION_CONDITION_PROVIDER_SETTINGS"),
                Triple("Uygulama baloncukları", "Android destekliyorsa uygulama bildirim baloncuklarını yapılandırır", "pkg:android.settings.APP_NOTIFICATION_BUBBLE_SETTINGS"),
                Triple("Önemli bildirim görünümü", "Destekleyen sürümlerde öne çıkarılmış bildirim izinlerini açar", "pkg:android.settings.APP_NOTIFICATION_PROMOTION_SETTINGS"),
                Triple("Bildirim gönderen uygulama listesi", "Bildirimleri olan uygulamaların sistem listesini gösterir", "android.settings.ALL_APPS_NOTIFICATION_SETTINGS"),
                Triple("Rahatsız Etmeyin öncelik listesi", "Öncelikli bildirim ve arama kurallarını düzenler", "android.settings.ZEN_MODE_PRIORITY_SETTINGS"),
                Triple("Bildirim yönetimi", "Android'in genel bildirim yönetimi ekranını açar", "android.settings.ALL_APPS_NOTIFICATION_SETTINGS")
            ),
            11 to listOf(
                Triple("Bilinmeyen kaynaklardan kurulum", "HayalOS için harici APK yükleme iznini kullanıcı onayına açar", "pkg:android.settings.MANAGE_UNKNOWN_APP_SOURCES"),
                Triple("Tam ekran bildirim izni", "Destekleyen Android sürümlerinde tam ekran bildirim yetkisini yönetir", "pkg:android.settings.MANAGE_APP_USE_FULL_SCREEN_INTENT"),
                Triple("Pil optimizasyonu istisnası iste", "HayalOS arka plan görevleri için pil istisnası isteğini açar", "pkg:android.settings.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS"),
                Triple("Arka plan veri kısıtlaması", "HayalOS için arka plan veri kısıtlaması ekranını açar", "pkg:android.settings.IGNORE_BACKGROUND_DATA_RESTRICTIONS_SETTINGS"),
                Triple("Otomatik doldurma izni", "Destekleyen sistemlerde otomatik doldurma hizmeti seçimini açar", "pkg:android.settings.REQUEST_SET_AUTOFILL_SERVICE"),
                Triple("Medya yönetim izni", "Android destekliyorsa medya yönetim izni ekranını açar", "pkg:android.settings.REQUEST_MANAGE_MEDIA"),
                Triple("Medya yönlendirme izni", "Desteklenen cihazlarda medya yönlendirme izin ekranını açar", "pkg:android.settings.REQUEST_MEDIA_ROUTING_CONTROL"),
                Triple("Tüm dosya erişimi", "HayalOS için özel dosya yönetimi iznini açar", "pkg:android.settings.MANAGE_APP_ALL_FILES_ACCESS_PERMISSION"),
                Triple("Tüm uygulamaların dosya erişimi", "Android'in tüm dosya erişimi yetkisi listesini görüntüler", "android.settings.MANAGE_ALL_FILES_ACCESS_PERMISSION")
            ),
            12 to listOf(
                Triple("Android sistem güncellemesi", "TV üreticisinin sistem yazılımı güncelleme sayfasını açar", "android.settings.SYSTEM_UPDATE_SETTINGS"),
                Triple("Mevzuat ve cihaz sertifikaları", "Üretici sunuyorsa cihaz mevzuat bilgilerini gösterir", "android.settings.SHOW_REGULATORY_INFO"),
                Triple("Sistem sürümü ve yapı numarası", "Android cihaz bilgileri ekranını açar", "android.settings.DEVICE_INFO_SETTINGS"),
                Triple("Güncelleme güvenlik tercihleri", "Android sistem güvenliği ayarlarına yönlendirir", "android.settings.SECURITY_SETTINGS")
            ),
            13 to listOf(
                Triple("Yeni hesap ekle", "Desteklenen hesap sağlayıcılarını Android'e ekleme ekranını açar", "android.settings.ADD_ACCOUNT_SETTINGS"),
                Triple("Hesap ve eşitleme seçenekleri", "Cihaz hesaplarının eşitleme ayarlarını açar", "android.settings.SYNC_SETTINGS"),
                Triple("Yedekleme ve gizlilik merkezi", "Google/Android yedekleme ve gizlilik ayarlarına yönlendirir", "android.settings.PRIVACY_SETTINGS"),
                Triple("Hesap eşitleme yönetimi", "Sistem hesaplarının senkronizasyon sayfasını açar", "android.settings.SYNC_SETTINGS")
            ),
            14 to listOf(
                Triple("Uçak modu", "Destekleyen cihazlarda uçak modu sistem ayarlarını açar", "android.settings.AIRPLANE_MODE_SETTINGS"),
                Triple("Mobil erişim noktası ve APN", "Telefon/tablet cihazlarda erişim noktası adlarını yönetir", "android.settings.APN_SETTINGS"),
                Triple("Veri dolaşımı", "Mobil şebeke bulunan cihazlarda dolaşım seçeneklerini açar", "android.settings.DATA_ROAMING_SETTINGS"),
                Triple("Hafıza kartı depolaması", "Çıkarılabilir depolama birimlerini yönetir", "android.settings.MEMORY_CARD_SETTINGS"),
                Triple("Şebeke operatörü", "Mobil bağlantı destekleniyorsa operatör seçimini açar", "android.settings.NETWORK_OPERATOR_SETTINGS"),
                Triple("NFC yönetimi", "NFC donanımı bulunan cihazlarda sistem ayarlarını açar", "android.settings.NFC_SETTINGS"),
                Triple("Kablosuz ve bağlantı merkezi", "Wi-Fi, Bluetooth ve mobil ağ seçeneklerini tek ekranda açar", "android.settings.WIRELESS_SETTINGS"),
                Triple("Android sistem araması", "Sistem ayarları arama sayfasını destekleyen cihazlarda açar", "android.settings.APP_SEARCH_SETTINGS")
            ),
            15 to listOf(
                Triple("Wi-Fi statik IP", "IPTV ağı için desteklenen Wi-Fi statik IP ayarlarını açar", "android.settings.WIFI_IP_SETTINGS"),
                Triple("VPN uygulama istisnaları", "HayalOS VPN hizmeti varsa uygulama istisnalarını yönetir", "pkg:android.settings.VPN_APP_EXCLUSION_SETTINGS"),
                Triple("Kablosuz bağlantı ayarları", "Wi-Fi ve diğer kablosuz bağlantıları sistemde yönetir", "android.settings.WIRELESS_SETTINGS"),
                Triple("Ağ ve veri kullanımı", "Destekleyen cihazlarda uygulama ve ağ veri kullanımını gösterir", "android.settings.DATA_USAGE_SETTINGS"),
                Triple("Mobil veri dolaşımı", "Mobil ağ bulunan cihazlarda dolaşım tercihlerini açar", "android.settings.DATA_ROAMING_SETTINGS")
            ),
            16 to listOf(
                Triple("NFC donanımı", "Oyun aksesuarları veya NFC kumanda bulunan cihazlarda ayarları açar", "android.settings.NFC_SETTINGS"),
                Triple("Bluetooth bağlantı yöneticisi", "Bluetooth oyun kolu ve kablosuz aksesuar eşleştirmesini açar", "android.settings.BLUETOOTH_SETTINGS"),
                Triple("Oyun aksesuarı özelleştirme", "Üretici desteği varsa bağlı çevre birimi ayarlarını açar", "android.settings.MANAGE_PERIPHERAL_CUSTOMIZATION"),
                Triple("Oyun ekranı ve görüntü", "TV ekranı, çözünürlük ve görüntü seçeneklerine yönlendirir", "android.settings.DISPLAY_SETTINGS"),
                Triple("Geliştirici ve grafik tanılama", "Android geliştirici seçeneklerini cihaz desteğine göre açar", "android.settings.APPLICATION_DEVELOPMENT_SETTINGS")
            )
        )
        return shortcuts[section].orEmpty().map { entry ->
            SRow(entry.first, entry.second, "Ayarı aç") {
                val packageScoped = entry.third.startsWith("pkg:")
                val action = if (packageScoped) entry.third.removePrefix("pkg:") else entry.third
                runCatching {
                    val intent = Intent(action)
                    if (packageScoped) intent.data = android.net.Uri.parse("package:${ctx.packageName}")
                    ctx.startActivity(intent)
                }.onFailure {
                    Toast.makeText(ctx, "${entry.first}: Bu Android sürümü veya cihaz bu ayar ekranını sunmuyor.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val rows = when (tab) {
        0 -> emptyList()
        1 -> listOf(
            SRow("Tema", activeTheme.tagline, activeTheme.title) { c.cycle("theme", c.theme, Themes.size) },
            SRow("Panel şeffaflığı", "Cam yüzey yoğunluğu", glassNames[c.glass.intValue.coerceIn(0, 2)]) { c.cycle("glass", c.glass, 3) },
            SRow("Kumanda odak büyümesi", "Seçili kartın büyüme miktarı", sizeNames[c.focusGrow.intValue.coerceIn(0, 2)]) { c.cycle("focusGrow", c.focusGrow, 3) },
            SRow("Yazı boyutu", "Arayüz metin ölçeği", if (c.bigText.value) "Büyük" else "Standart") { c.flip("bigText", c.bigText) },
            SRow("Animasyonlar", "Arka plan ve ekran geçişleri", onOff(c.anim.value)) { c.flip("anim", c.anim) },
            SRow("Açılış animasyonu", "Logo, ışık halkası ve parçacık girişi", onOff(c.boot.value)) { c.flip("boot", c.boot) },
            SRow("Performans tasarrufu", "Animasyon ve arka plan yükünü azaltır; düşük güçlü cihazlarda akıcılığı artırmayı hedefler", onOff(c.lite.value)) { c.setBool("lite", c.lite, !c.lite.value) },
            SRow("Widget kart renkleri ve şekilleri", "Her widget için vurgu rengi, köşe biçimi ve yüzey saydamlığını ayarlar", "Düzenle") { ui.go("widgets") },
            SRow("Duvar kâğıdı", "Ana ekran arka planını seç ve görseli değiştir", "Wallpaper Center") { ui.go("wallpaper") },
            SRow("Android ekran ayarları", "Çözünürlük, ekran yenileme ve görüntü seçeneklerini açar", "Aç") { ui.system(Settings.ACTION_DISPLAY_SETTINGS) },
            SRow("Erişilebilirlik ve metin", "Sistem yazı boyutu, büyütme ve okunabilirlik seçeneklerini açar", "Aç") { ui.system(Settings.ACTION_ACCESSIBILITY_SETTINGS) },
            SRow("Ekran koruyucu", "Desteklenen Android TV cihazlarında ekran koruyucu seçeneklerini açar", "Yönet") { ui.system(Settings.ACTION_DREAM_SETTINGS) },
            SRow("Renk ve görüntü kalibrasyonu", "TV üreticisinin sunduğu renk, kontrast ve görüntü ayarlarına yönlendirir", "Aç") { ui.system(Settings.ACTION_DISPLAY_SETTINGS) },
            SRow("Ekran zaman aşımı", "Cihaz destekliyorsa ekranın kapanma süresini sistem ayarlarından değiştirir", "Ayarla") { ui.system(Settings.ACTION_DISPLAY_SETTINGS) },
            SRow("Ekran yakınlaştırma", "Sistem büyütme ve ekran ölçekleme seçeneklerini açar", "Aç") { ui.system(Settings.ACTION_ACCESSIBILITY_SETTINGS) },
            SRow("Altyazı görünümü", "Android altyazı boyutu ve biçim seçeneklerini açar", "Aç") { ui.system(Settings.ACTION_ACCESSIBILITY_SETTINGS) },
            SRow("Renk düzeltme", "Renk düzeltme ve renk filtreleri için erişilebilirlik ayarlarını açar", "Aç") { ui.system(Settings.ACTION_ACCESSIBILITY_SETTINGS) },
            SRow("Hareket azaltma", "HayalOS animasyonlarını kapatarak arayüz hareketini azaltır", onOff(!c.anim.value)) { c.setBool("anim", c.anim, !c.anim.value) },
            SRow("Düşük görsel yük profili", "Saydamlığı ve odak büyümesini azaltıp düşük güçlü cihazlarda sade görünüm sağlar", onOff(c.lite.value)) { c.perfSaver() }
        )
        2 -> listOf(
            SRow("Saat biçimi", "Ana ekrandaki saat için 24 veya 12 saat gösterimi", if (c.clock24.value) "24 saat" else "12 saat") { c.flip("clock24", c.clock24) },
            SRow("Tarih gösterimi", "Ana ekrandaki saat alanında tarihi göster veya gizle", onOff(c.showDate.value)) { c.flip("showDate", c.showDate) },
            SRow("Widget görünürlüğü ve yerleşimi", "Ana ekrana hangi kartların ekleneceğini, boyutunu ve sırasını düzenler", "Düzenle") { ui.go("widgets") },
            SRow("Favori uygulama önceliği", "Uygulama rafı ve listelerinde favorileri üst sıralara alır", onOff(c.favFirst.value)) { c.flip("favFirst", c.favFirst) },
            SRow("Hava durumu şehri", "Hava durumu widget'ının veri aldığı şehri sırayla değiştirir", ui.city.name) { c.cycle("city", c.city, Cities.size) },
            SRow("Ana ekran önizlemesi", "Seçili tema, widget yerleşimi ve dock görünümünü ana ekranda görüntüle", "Ana ekran") { onBack() },
            SRow("Varsayılan ana ekran olarak ayarla", "Android HOME rolü için sistem onay ekranını açar; seçim kullanıcı onayıyla yapılır", "Ayarla") { requestHayalOsHomeRole(ctx) },
            SRow("Ana ekranı yeniden yükle", "Uygulama simgesi önbelleğini temizler ve uygulama listesini yeniden tarar", "Yenile") { ui.reload() }
        )
        3 -> listOf(
            SRow("Widget Studio", "Widget ekle/kaldır, konumlandır, genişlik ve yüksekliği ayarla", "Düzenle") { ui.go("widgets") },
            SRow("Sistem durumu ayrıntıları", "Sistem Durumu kartında RAM, depolama ve pil göstergelerini göster veya sade ağ görünümüne geç", onOff(c.showStats.value)) { c.flip("showStats", c.showStats) },
            widgetSetting("clock", "Saat ve tarih", "Dijital/analog saati ana ekrana ekler veya kaldırır", c.wClock.value) { c.setBool("wClock", c.wClock, it) },
            widgetSetting("weather", "Hava durumu", "Seçili şehre ait sıcaklık ve hava koşullarını gösterir", c.wWeather.value) { c.setBool("wWeather", c.wWeather, it) },
            widgetSetting("prayer", "Namaz vakitleri", "Günlük vakitleri ve sonraki vakti gösterir", c.wPrayer.value) { c.setBool("wPrayer", c.wPrayer, it) },
            widgetSetting("quran", "Kur’an-ı Kerim", "Ayet, sure ve Türkçe meal kartını gösterir", c.wQuran.value) { c.setBool("wQuran", c.wQuran, it) },
            widgetSetting("system", "Sistem durumu", "RAM, depolama, pil ve ağ özetini gösterir", c.wSystem.value) { c.setBool("wSystem", c.wSystem, it) },
            widgetSetting("media", "Şu an çalıyor", "Android medya oturumundan oynatma bilgilerini gösterir", c.wMedia.value) { c.setBool("wMedia", c.wMedia, it) },
            widgetSetting("continue", "Kaldığın yerden devam et", "Desteklenen medya oturumlarının son içeriğine dönüş sağlar", c.wContinue.value) { c.setBool("wContinue", c.wContinue, it) },
            widgetSetting("recent", "Son uygulamalar", "Son açılan uygulamalara hızlı erişim sağlar", c.wRecent.value) { c.setBool("wRecent", c.wRecent, it) },
            widgetSetting("favorites", "Favoriler", "Favori uygulamaları yatay kart olarak gösterir", c.wFav.value) { c.setBool("wFav", c.wFav, it) },
            widgetSetting("quick", "Hızlı erişim", "Wi‑Fi, Bluetooth, ekran ve ses ayarlarına kısayol verir", c.wQuick.value) { c.setBool("wQuick", c.wQuick, it) },
            widgetSetting("analog", "Analog saat", "Ana ekrana analog saat kartı ekler", c.wAnalog.value) { c.setBool("wAnalog", c.wAnalog, it) },
            widgetSetting("calendar", "Takvim", "Aylık takvim görünümünü ekler", c.wCalendar.value) { c.setBool("wCalendar", c.wCalendar, it) },
            widgetSetting("world", "Dünya saati", "İstanbul, Londra, New York, Tokyo ve Dubai saatlerini gösterir", c.wWorld.value) { c.setBool("wWorld", c.wWorld, it) },
            widgetSetting("notes", "Kişisel not", "Düzenlenebilir kısa not kartını gösterir", c.wNote.value) { c.setBool("wNote", c.wNote, it) },
            widgetSetting("timer", "Zamanlayıcı", "Kısa süreli geri sayım kartını ekler", c.wTimer.value) { c.setBool("wTimer", c.wTimer, it) },
            widgetSetting("news", "Haberler / RSS", "Etkin RSS kaynaklarından haber başlıklarını gösterir", c.wNews.value) { c.setBool("wNews", c.wNews, it) },
            widgetSetting("sports", "Spor sonuçları", "Etkin spor akışından skor ve fikstür başlıklarını gösterir", c.wSports.value) { c.setBool("wSports", c.wSports, it) },
            widgetSetting("exchange", "Döviz kurları", "Desteklenen para birimlerinin güncel kur özetini gösterir", c.wExchange.value) { c.setBool("wExchange", c.wExchange, it) },
            SRow("Uygulama özellik kartları", "Uygulama merkezinde seçtiğin uygulama kartlarını ana ekrana ekler", onOff(WidgetLayoutState.isVisible("appcards"))) {
                WidgetLayoutState.toggleVisibility(ctx, activeTheme.id, "appcards")
            },
            SRow("Yaşam modülü", "Saat, hava, takvim, not ve dünya saati widget'larını birlikte yönetir", onOff(c.moduleLifestyle.value)) { c.setModuleEnabled("lifestyle", c.moduleLifestyle, !c.moduleLifestyle.value) },
            SRow("Namaz ve Kur’an modülü", "Namaz vakitleri ve Kur’an widget'larını birlikte etkinleştirir", onOff(c.modulePrayer.value)) { c.setModuleEnabled("prayer", c.modulePrayer, !c.modulePrayer.value) },
            SRow("Haber akışı modülü", "Haber RSS widget'larının ana ekranda gösterilmesini yönetir", onOff(c.moduleNews.value)) { c.setModuleEnabled("news", c.moduleNews, !c.moduleNews.value) },
            SRow("Spor akışı modülü", "Spor sonuçları widget'larının ana ekranda gösterilmesini yönetir", onOff(c.moduleSports.value)) { c.setModuleEnabled("sports", c.moduleSports, !c.moduleSports.value) },
            SRow("Finans modülü", "Döviz ve finans widget'larının ana ekranda gösterilmesini yönetir", onOff(c.moduleFinance.value)) { c.setModuleEnabled("finance", c.moduleFinance, !c.moduleFinance.value) },
            SRow("Medya modülü", "Şu an çalıyor ve kaldığın yerden devam widget'larının görünürlüğünü yönetir", onOff(c.moduleMedia.value)) { c.setModuleEnabled("media", c.moduleMedia, !c.moduleMedia.value) },
            SRow("Namaz ve ezan ayarları", "Şehir, müezzin sesi ve vakit bildirimlerini düzenler", "Ayarla") { ui.go("prayer_settings") }
        ) + listOf(
            "clock" to "Saat ve tarih", "weather" to "Hava durumu", "prayer" to "Namaz vakitleri",
            "quran" to "Kur’an-ı Kerim", "system" to "Sistem durumu", "media" to "Şu an çalıyor",
            "continue" to "Kaldığın yerden devam", "recent" to "Son uygulamalar", "favorites" to "Favoriler",
            "quick" to "Hızlı erişim", "analog" to "Analog saat", "calendar" to "Takvim",
            "world" to "Dünya saati", "notes" to "Kişisel not", "timer" to "Zamanlayıcı",
            "news" to "Haberler", "sports" to "Spor sonuçları", "exchange" to "Döviz kurları",
            "appcards" to "Uygulama kartları"
        ).map { (key, label) ->
            SRow("$label kart saydamlığı", "Yalnızca $label widget kartının arka plan ve kenarlık saydamlığını değiştirir", "%${(WidgetLayoutState.alpha(key) * 100).toInt()}") {
                WidgetLayoutState.cycleSurfaceAlpha(ctx, activeTheme.id, key)
            }
        } + listOf(
            SRow("Tüm widget içeriklerini büyüt", "19 widget'ın içerik ölçeğini birlikte %10 artırır; her kartın sınırları korunur", "Büyüt") {
                WidgetLayoutState.adjustAllContentScales(ctx, activeTheme.id, 0.1f)
            },
            SRow("Tüm widget içeriklerini küçült", "19 widget'ın içerik ölçeğini birlikte %10 azaltır; alt sınır %70'tir", "Küçült") {
                WidgetLayoutState.adjustAllContentScales(ctx, activeTheme.id, -0.1f)
            }
        )
        4 -> {
            val hidden = all.filter { it.pkg in store.hidden }
            listOf(
                SRow("Uygulama merkezi", "Yüklü uygulamalar ve kategoriler", "Aç") { ui.goApps("Tümü") },
                SRow("Uygulama sıralaması", "A–Z, Z–A, en çok/az kullanılan, son kullanılan veya yüklenme tarihine göre sırala", listOf("A–Z", "En çok kullanılan", "Son kullanılan", "Z–A", "Yeni yüklenen", "Eski yüklenen", "En az kullanılan")[c.sort.intValue.coerceIn(0, 6)]) { c.cycle("sort", c.sort, 7) },
                SRow("Uygulama simge boyutu", "Uygulama Merkezi kartlarındaki simgeyi küçükten büyüğe değiştir", listOf("36 dp", "44 dp", "52 dp", "60 dp")[c.appIconSize.intValue.coerceIn(0, 3)]) { c.cycle("appIconSize", c.appIconSize, 4) },
                SRow("Uygulama kartı yoğunluğu", "Ekrana sığan kart sayısını dört kademede ayarlar", listOf("Çok sık", "Sık", "Dengeli", "Geniş")[c.appGridSize.intValue.coerceIn(0, 3)]) { c.cycle("appGridSize", c.appGridSize, 4) },
                SRow("Uygulama adlarını göster", "Uygulama simgelerinin altında adlarını göster veya gizle", onOff(c.appShowLabels.value)) { c.setGlobalBool("appShowLabels", c.appShowLabels, !c.appShowLabels.value) },
                SRow("Favori yıldızlarını göster", "Favori uygulama kartlarının köşesindeki yıldız işaretini yönet", onOff(c.appShowFavoriteMarks.value)) { c.setGlobalBool("appShowFavoriteMarks", c.appShowFavoriteMarks, !c.appShowFavoriteMarks.value) },
                SRow("Sistem uygulamalarını gizle", "Yalnızca Tümü sekmesinden ön yüklü sistem uygulamalarını kaldırır; Sistem sekmesini etkilemez", onOff(c.appHideSystemApps.value)) { c.setGlobalBool("appHideSystemApps", c.appHideSystemApps, !c.appHideSystemApps.value) },
                SRow("Yeni uygulama işareti", "Son 7 gün içinde yüklenen uygulama kartlarında YENİ etiketi gösterir", onOff(c.appShowNewBadge.value)) { c.setGlobalBool("appShowNewBadge", c.appShowNewBadge, !c.appShowNewBadge.value) },
                SRow("Kullanım sayacını göster", "Uygulama kartında HayalOS üzerinden kaç kez açıldığını gösterir", onOff(c.appShowUsageCount.value)) { c.setGlobalBool("appShowUsageCount", c.appShowUsageCount, !c.appShowUsageCount.value) },
                SRow("Favorileri öne al", "Uygulama listelerinde favori önceliği", onOff(c.favFirst.value)) { c.flip("favFirst", c.favFirst) },
                SRow("Favorileri yönet", "${store.favorites.size} uygulama", "Aç") { ui.goApps("Favoriler") },
                SRow("Açık / son uygulamaları yönet", "Son kullanılan uygulamalar ve sistemden durdurma", "Aç") { ui.go("recent") },
                SRow("Kullanım geçmişini temizle", "HayalOS sayaçlarını sıfırlar", "Temizle") { store.clearUsage() },
                SRow("Favorileri temizle", "Favori listesini sıfırlar", "Temizle") { store.clearFavorites() },
                SRow("Özel adları sıfırla", "${store.names.size} özel ad", "Sıfırla") { store.names.keys.toList().forEach { store.rename(it, "") } },
                SRow("Icon Studio", "Uygulama simgelerine özel görsel ata", "Aç") { ui.go("icons") },
                SRow("Android uygulama yöneticisi", "Sistem uygulamaları, depolama ve uygulama izinlerini Android ayarlarında yönet", "Aç") { ui.system(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS) },
                SRow("HayalOS uygulama bildirimleri", "Bu uygulamanın Android bildirim kanal ve izinlerini aç", "Yönet") {
                    runCatching {
                        ctx.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName))
                    }.onFailure { ui.system(Settings.ACTION_APPLICATION_DETAILS_SETTINGS) }
                }
            ) + hidden.map { app -> SRow(app.label, app.pkg, "Gizliden çıkar") { store.toggleHidden(app.pkg) } }
        }
        5 -> listOf(
            SRow("Dock görünüm stili", "Tema varsayılanı, cam, neon, minimal veya macOS görünümünü uygular", listOf("Tema varsayılanı", "Cam", "Neon", "Minimal", "macOS Dock")[dockAppearancePrefs.getInt("visualStyle", 0).coerceIn(0, 4)]) {
                dockAppearancePrefs.edit().putInt("visualStyle", (dockAppearancePrefs.getInt("visualStyle", 0) + 1) % 5).apply()
                dockSettingsRevision++
            },
            SRow("Dock Tümü kısayolu", "Dock üzerindeki tüm uygulamalar düğmesini gösterir veya gizler", if (dockAppearancePrefs.getBoolean("showAllButton", true)) "Açık" else "Kapalı") {
                dockAppearancePrefs.edit().putBoolean("showAllButton", !dockAppearancePrefs.getBoolean("showAllButton", true)).apply()
                dockSettingsRevision++
            },
            SRow("Dikey dock logosu", "Dikey dock'un üst kısmındaki HayalOS logosunu gösterir veya gizler", if (dockAppearancePrefs.getBoolean("showBrandMark", true)) "Açık" else "Kapalı") {
                dockAppearancePrefs.edit().putBoolean("showBrandMark", !dockAppearancePrefs.getBoolean("showBrandMark", true)).apply()
                dockSettingsRevision++
            },
            SRow("Dock simge boyutu", "Dock uygulama simgelerini büyüt veya küçült", "${(ctx.getSharedPreferences("hayalos_dock_appearance", android.content.Context.MODE_PRIVATE).getFloat("iconScale", 1f) * 100).toInt()}%") {
                val p = ctx.getSharedPreferences("hayalos_dock_appearance", android.content.Context.MODE_PRIVATE)
                val v = p.getFloat("iconScale", 1f); p.edit().putFloat("iconScale", if (v >= 1.45f) .65f else v + .15f).apply(); dockSettingsRevision++
            },
            SRow("Dock simge aralığı", "Uygulama simgeleri arasındaki boşluk", "${ctx.getSharedPreferences("hayalos_dock_appearance", android.content.Context.MODE_PRIVATE).getInt("itemGap", 4)} dp") {
                val p = ctx.getSharedPreferences("hayalos_dock_appearance", android.content.Context.MODE_PRIVATE)
                val v = p.getInt("itemGap", 4); p.edit().putInt("itemGap", if (v >= 16) 0 else v + 4).apply(); dockSettingsRevision++
            },
            SRow("Dock uygulama adları", "Simge altında uygulama adlarını göster", if (dockAppearancePrefs.getBoolean("showLabels", false)) "Açık" else "Kapalı") {
                dockAppearancePrefs.edit().putBoolean("showLabels", !dockAppearancePrefs.getBoolean("showLabels", false)).apply(); dockSettingsRevision++
            },
            SRow("Dock arka plan saydamlığı", "Dock zeminini tamamen kaldırabilir veya saydamlaştırabilirsin", "${(dockAppearancePrefs.getFloat("backgroundAlpha", .72f) * 100).toInt()}%") {
                val v = dockAppearancePrefs.getFloat("backgroundAlpha", .72f)
                dockAppearancePrefs.edit().putFloat("backgroundAlpha", if (v >= .95f) 0f else (v + .2f).coerceAtMost(1f)).apply(); dockSettingsRevision++
            },
            SRow("Dock uygulama kaynağı", "Akıllı öneri, favori, son kullanılan, en çok açılan veya tüm uygulama listesini kullanır", dockSourceLabel) {
                val modes = listOf("smart", "favorites", "recent", "popular", "all")
                val next = modes[(modes.indexOf(dockSource).coerceAtLeast(0) + 1) % modes.size]
                dockAppearancePrefs.edit().putString("source", next).apply()
                dockSettingsRevision++
            },
            SRow("Dock uygulama sınırı", "Dock'ta gösterilecek en fazla uygulama sayısını belirler", "$dockMaxItems uygulama") {
                val limits = listOf(4, 6, 8, 9, 10, 12, 16)
                val index = limits.indexOf(dockMaxItems).coerceAtLeast(0)
                dockAppearancePrefs.edit().putInt("maxItems", limits[(index + 1) % limits.size]).apply()
                dockSettingsRevision++
            },
            SRow("Dock odak büyümesi", "Kumandayla seçilen simgenin büyüme oranını yatay ve dikey dock'ta ayarlar", "${(dockAppearancePrefs.getFloat("focusScale", 1.10f) * 100).toInt()}%") {
                val options = listOf(1.00f, 1.05f, 1.10f, 1.15f, 1.20f, 1.25f, 1.30f)
                val current = dockAppearancePrefs.getFloat("focusScale", 1.10f)
                val index = options.indexOfFirst { kotlin.math.abs(it - current) < 0.01f }.coerceAtLeast(0)
                dockAppearancePrefs.edit().putFloat("focusScale", options[(index + 1) % options.size]).apply()
                dockSettingsRevision++
            },
            SRow("Dock kenarlığı", "Dock yüzeyinin çevresindeki çerçeveyi gösterir veya gizler", onOff(dockAppearancePrefs.getBoolean("showBorder", true))) {
                dockAppearancePrefs.edit().putBoolean("showBorder", !dockAppearancePrefs.getBoolean("showBorder", true)).apply()
                dockSettingsRevision++
            },
            SRow("Dock köşe yuvarlaklığı", "Dock köşe biçimini otomatik veya 8–44 dp aralığında ayarlar", when (val radius = dockAppearancePrefs.getInt("roundness", -1)) {
                -1 -> "Otomatik"
                else -> "${radius.coerceIn(0, 44)} dp"
            }) {
                val options = listOf(-1, 8, 14, 20, 28, 36, 44)
                val current = dockAppearancePrefs.getInt("roundness", -1)
                val index = options.indexOf(current).coerceAtLeast(0)
                dockAppearancePrefs.edit().putInt("roundness", options[(index + 1) % options.size]).apply()
                dockSettingsRevision++
            },
            SRow("Dock iç boşluğu", "Dock kartının kenar içi boşluğunu ayarlar; otomatik mod tema ölçülerini kullanır", when (val padding = dockAppearancePrefs.getInt("dockPadding", -1)) {
                -1 -> "Otomatik"
                else -> "${padding.coerceIn(0, 32)} dp"
            }) {
                val options = listOf(-1, 4, 8, 12, 16, 20, 24, 28, 32)
                val current = dockAppearancePrefs.getInt("dockPadding", -1)
                val index = options.indexOf(current).coerceAtLeast(0)
                val next = options[(index + 1) % options.size]
                dockAppearancePrefs.edit().putInt("dockPadding", next).putInt("railPadding", if (next < 0) 6 else next).apply()
                dockSettingsRevision++
            },
            SRow("Dock uygulamalarını yönet", "${store.dock.size} özel uygulama • ana ekranda uzun basarak sırala", "Uygulamalar") { ui.goApps("Tümü") },
            SRow("Dock'u varsayılana döndür", "Özel dock sırasını temizle", "Sıfırla") { store.clearDock() }
        )
        6 -> listOf(
            SRow("Sinema sahnesi", "Kızıl tema ve sade widget düzeni uygular", "Uygula") { c.applyPreset("cinema") },
            SRow("Oyun sahnesi", "Cyber tema ve belirgin kumanda odağı uygular", "Uygula") { c.applyPreset("game") },
            SRow("Gece sahnesi", "Koyu görünüm ve azaltılmış hareket uygular", "Uygula") { c.applyPreset("night") },
            SRow("Minimal sahne", "Sade ana ekran widget düzeni uygular", "Uygula") { c.applyPreset("minimal") },
            SRow("Tasarruf sahnesi", "Animasyon, açılış efekti ve görsel yükü azaltır", "Uygula") { c.applyPreset("saver") },
            SRow("Varsayılan sahne", "Tema ve temel görünüm tercihlerini varsayılana döndürür", "Uygula") { c.applyPreset("default") },
            SRow("Çalışma sahnesi", "Saat, takvim, favoriler ve temel kısayolları öne çıkarır; eğlence akışlarını gizler", "Uygula") { c.applyPreset("work") },
            SRow("Aile sahnesi", "Hava durumu, takvim, namaz vakitleri ve Kur’an kartlarını birlikte açar", "Uygula") { c.applyPreset("family") },
            SRow("Haber ve finans sahnesi", "Haber, spor ve döviz widget'larını tek ekranda toplar", "Uygula") { c.applyPreset("news") },
            SRow("Spor sahnesi", "Spor sonuçları ve medya devam kartlarını öne çıkarır", "Uygula") { c.applyPreset("sports") },
            SRow("Müzik sahnesi", "Şu an çalıyor ve kaldığın yerden devam et kartlarını öne çıkarır", "Uygula") { c.applyPreset("music") },
            SRow("Seyahat sahnesi", "Hava durumu, dünya saati ve takvim kartlarını öne çıkarır", "Uygula") { c.applyPreset("travel") },
            SRow("Odak sahnesi", "Hareketi ve dikkat dağıtan kartları azaltır; sade ana ekran bırakır", "Uygula") { c.applyPreset("focus") },
            SRow("Okuma sahnesi", "Kur’an, kişisel not, takvim ve saat kartlarını birlikte gösterir", "Uygula") { c.applyPreset("reading") },
            SRow("Sunum sahnesi", "Büyük yazı, yüksek kontrastlı panel ve temiz ana ekran düzeni uygular", "Uygula") { c.applyPreset("presentation") },
            SRow("Sahne bileşenleri", "Haber, spor, finans ve yaşam modüllerini ayrı ayrı düzenle", "Modüller") { ui.go("modules") }
        )
        7 -> (listOf(
            SRow("Profiller ve ebeveyn PIN'i", "Ana kullanıcı, çocuk, misafir ve izinli uygulamalar", "Yönet") { ui.go("advanced") },
            SRow("Çocuk profili izin listesi", "Çocuk hesabında açılmasına izin verilen uygulamaları seç", "Uygulamaları seç") { ui.go("advanced") },
            SRow("Misafir profili", "Kişisel kullanım geçmişini göstermeyen geçici profil seçeneklerini yönet", "Profiller") { ui.go("advanced") },
            SRow("PIN ve kilit güvenliği", "Ebeveyn PIN'i ve hatalı deneme korumasını düzenle", "Güvenlik") { ui.go("advanced") },
            SRow("Cihaz güvenliği", "Secure ADB ve HDMI/TV girişlerini cihaz desteğine göre yönet", "Yönet") { ui.go("advanced_security") }
        ) + listOf(
            Triple("video", "Çocuk: video ve yayın uygulamalarını engelle", "YouTube, Netflix ve bilinen video oynatıcı paketlerini çocuk profilinde kapatır"),
            Triple("browser", "Çocuk: web tarayıcılarını engelle", "Chrome, Firefox, Brave ve bilinen tarayıcı paketlerini çocuk profilinde kapatır"),
            Triple("social", "Çocuk: sosyal ağları engelle", "Bilinen sosyal ağ uygulamalarının çocuk profilinde açılmasını engeller"),
            Triple("stores", "Çocuk: uygulama mağazalarını engelle", "Play Store ve bilinen üretici mağazalarını çocuk profilinde kapatır"),
            Triple("settings", "Çocuk: sistem ayarlarını engelle", "Android ve Android TV sistem ayarları uygulamalarını çocuk profilinde kapatır"),
            Triple("messaging", "Çocuk: mesajlaşma uygulamalarını engelle", "Bilinen mesajlaşma uygulamalarını çocuk profilinde kapatır"),
            Triple("files", "Çocuk: dosya yöneticilerini engelle", "Bilinen dosya yöneticilerinin çocuk profilinde açılmasını engeller"),
            Triple("vpn", "Çocuk: VPN uygulamalarını engelle", "Bilinen VPN uygulamalarının çocuk profilinde açılmasını engeller"),
            Triple("shopping", "Çocuk: alışveriş uygulamalarını engelle", "Bilinen alışveriş ve pazar yeri uygulamalarının açılmasını engeller"),
            Triple("games", "Çocuk: oyun uygulamalarını engelle", "Bilinen mobil oyunların çocuk profilinde açılmasını engeller"),
            Triple("music", "Çocuk: müzik uygulamalarını engelle", "Bilinen müzik ve ses akışı uygulamalarını kapatır"),
            Triple("finance", "Çocuk: finans uygulamalarını engelle", "Bilinen ödeme, yatırım ve kripto uygulamalarını kapatır"),
            Triple("remote", "Çocuk: uzaktan erişim uygulamalarını engelle", "Bilinen uzaktan masaüstü ve destek uygulamalarını kapatır"),
            Triple("casting", "Çocuk: yayın ve ekran aktarma uygulamalarını engelle", "Bilinen yayın ve ekran aktarma uygulamalarını kapatır"),
            Triple("email", "Çocuk: e-posta uygulamalarını engelle", "Bilinen e-posta uygulamalarını çocuk profilinde kapatır"),
            Triple("education", "Çocuk: eğitim uygulamalarını engelle", "Bilinen eğitim uygulamalarını çocuk profilinde kapatır"),
            Triple("news", "Çocuk: haber uygulamalarını engelle", "Bilinen haber ve gündem uygulamalarını kapatır"),
            Triple("cloud", "Çocuk: bulut depolama uygulamalarını engelle", "Bilinen bulut dosya ve yedekleme uygulamalarını kapatır"),
            Triple("photos", "Çocuk: fotoğraf düzenleme uygulamalarını engelle", "Bilinen fotoğraf, video düzenleme ve tasarım uygulamalarını kapatır"),
            Triple("travel", "Çocuk: seyahat uygulamalarını engelle", "Bilinen harita, ulaşım ve konaklama uygulamalarını kapatır"),
            Triple("health", "Çocuk: sağlık ve fitness uygulamalarını engelle", "Bilinen sağlık ve aktivite takip uygulamalarını kapatır"),
            Triple("productivity", "Çocuk: üretkenlik uygulamalarını engelle", "Bilinen ofis, görev ve ekip çalışma uygulamalarını kapatır"),
            Triple("voice", "Çocuk: sesli asistanları engelle", "Bilinen sesli asistan uygulamalarını kapatır"),
            Triple("shopping_media", "Çocuk: podcast ve müzik servislerini engelle", "Bilinen podcast ve müzik servislerini kapatır")
        ).map { (key, title, description) ->
            SRow(title, description, onOff(advanced.childCategoryBlocked(key))) {
                advanced.toggleChildCategory(key)
            }
        } + advanced.childAppCatalog.map { (appName, packageName) ->
                SRow("Çocuk: $appName uygulamasını engelle", "Paket: $packageName. Yalnızca çocuk profilinde açılmasını engeller", onOff(advanced.childAppBlocked(packageName))) {
                    advanced.toggleChildApp(packageName)
                }
            })
        8 -> listOf(
            SRow("Kumanda tuş eşleme", "Desteklenen özel tuşlara kısa, uzun ve çoklu basış eylemi ata", "Yönet") { ui.go("advanced_remote") },
            SRow("Kumanda profilleri", "Android TV ve tanımlı kumanda profilleri arasından uygun olanı seç", "Profiller") { ui.go("advanced_remote") },
            SRow("İki tuş kombinasyonları", "İki fiziksel tuşa birlikte basıldığında çalışacak eylemleri tanımla", "Kombinasyonlar") { ui.go("advanced_remote") },
            SRow("Sistem açık uygulama pencereleri", "Atadığın tuşla Android TV'nin gerçek uygulama değiştiricisini açmak için erişilebilirlik izni", "İzin ver") { ui.system(Settings.ACTION_ACCESSIBILITY_SETTINGS) },
            SRow("Tuş test ekranı", "Tuş kodu ve scancode değerlerini görüntüleyerek kumanda tuşlarını sınar", "Test et") { ui.go("keytest") },
            SRow("Bluetooth giriş aygıtları", "Bluetooth kumanda, klavye ve oyun kolu eşleştirme ekranını açar", "Aygıtları yönet") { ui.system(Settings.ACTION_BLUETOOTH_SETTINGS) }
        )
        9 -> listOf(
            SRow("Ses profili", "Standart, sinema, gece, diyalog veya müzik ses seviyesini seçer", advanced.soundProfile) { val choices = listOf("standard", "cinema", "night", "dialogue", "music"); val next = choices[(choices.indexOf(advanced.soundProfile) + 1).mod(choices.size)]; advanced.setSoundProfile(ctx, next) },
            SRow("Standart profil ses seviyesi", "Standart ses profili etkin olduğunda cihaz medya sesini bu yüzdeye ayarlar", "$soundStandardLevel%") {
                advanced.setSoundLevel(ctx, "standard", if (soundStandardLevel >= 100) 10 else soundStandardLevel + 10); soundSettingsRevision++
            },
            SRow("Sinema profil ses seviyesi", "Sinema profili etkin olduğunda cihaz medya sesini bu yüzdeye ayarlar", "$soundCinemaLevel%") {
                advanced.setSoundLevel(ctx, "cinema", if (soundCinemaLevel >= 100) 10 else soundCinemaLevel + 10); soundSettingsRevision++
            },
            SRow("Gece profil ses seviyesi", "Gece profili için düşük ses sınırını belirler", "$soundNightLevel%") {
                advanced.setSoundLevel(ctx, "night", if (soundNightLevel >= 100) 10 else soundNightLevel + 10); soundSettingsRevision++
            },
            SRow("Diyalog profil ses seviyesi", "Konuşma odaklı profil etkin olduğunda kullanılacak medya sesini ayarlar", "$soundDialogueLevel%") {
                advanced.setSoundLevel(ctx, "dialogue", if (soundDialogueLevel >= 100) 10 else soundDialogueLevel + 10); soundSettingsRevision++
            },
            SRow("Müzik profil ses seviyesi", "Müzik profili etkin olduğunda kullanılacak medya sesini ayarlar", "$soundMusicLevel%") {
                advanced.setSoundLevel(ctx, "music", if (soundMusicLevel >= 100) 10 else soundMusicLevel + 10); soundSettingsRevision++
            },
            SRow("Açılış sesi", "HayalOS açılırken kısa ses efektini çalar veya susturur", onOff(advanced.bootSound)) { advanced.changeBootSound(!advanced.bootSound) },
            SRow("Android ses ayarları", "Sistem ses seviyesi, çıkış ve ses cihazı seçeneklerini açar", "Aç") { ui.system(Settings.ACTION_SOUND_SETTINGS) },
            SRow("Medya bildirim erişimi", "Desteklenen uygulamaların oynatma bilgisini okuyabilmek için bildirim erişimini açar", "İzinler") { ui.go("permissions") },
            SRow("Medya merkezi", "Aktif MediaSession ve oynatma kontrollerini gösterir", "Aç") { ui.go("nowplaying") }
        )
        10 -> listOf(
            SRow("Bildirim merkezi", "${ui.live.notifCount} bildirimi HayalOS içinde görüntüler", "Aç") { ui.go("notif") },
            SRow("Ekran üstü bildirim kartı", "Yeni bildirim geldiğinde TV ve mobil ekranda kısa önizleme gösterir", onOff(headsUpEnabled)) {
                notificationPrefs.edit().putBoolean("heads_up_enabled", !headsUpEnabled).apply()
                notificationSettingsRevision++
            },
            SRow("Bildirim kartı süresi", "Ekran üstü bildirim kartının açık kalacağı süre", "$notificationDuration saniye") {
                val options = listOf(3, 5, 6, 8, 10, 12, 15)
                val index = options.indexOf(notificationDuration).coerceAtLeast(0)
                notificationPrefs.edit().putInt("duration_seconds", options[(index + 1) % options.size]).apply()
                notificationSettingsRevision++
            },
            SRow("Bildirim uygulama simgesi", "Ekran üstü kartında uygulama simgesini veya bildirim görselini gösterir", onOff(notificationIconVisible)) {
                notificationPrefs.edit().putBoolean("show_app_icon", !notificationIconVisible).apply()
                notificationSettingsRevision++
            },
            SRow("Bildirim metin önizlemesi", "Ekran üstü kartında bildirim gövdesini gösterir veya gizler", onOff(notificationBodyVisible)) {
                notificationPrefs.edit().putBoolean("show_body_preview", !notificationBodyVisible).apply()
                notificationSettingsRevision++
            },
            SRow("Bildirim kartı konumu", "Ekran üstü bildirim kartının ekranda açılacağı köşeyi seçer", when (notificationCardPosition) {
                "top_start" -> "Sol üst"
                "bottom_start" -> "Sol alt"
                "bottom_end" -> "Sağ alt"
                else -> "Sağ üst"
            }) {
                val positions = listOf("top_end", "top_start", "bottom_end", "bottom_start")
                val index = positions.indexOf(notificationCardPosition).coerceAtLeast(0)
                notificationPrefs.edit().putString("card_position", positions[(index + 1) % positions.size]).apply()
                notificationSettingsRevision++
            },
            SRow("Bildirim kartı saydamlığı", "Kart zeminini %65 ile %100 arasında ayarlar", "$notificationCardOpacity%") {
                val values = listOf(65, 75, 85, 95, 100)
                val index = values.indexOf(notificationCardOpacity).coerceAtLeast(0)
                notificationPrefs.edit().putInt("card_opacity", values[(index + 1) % values.size]).apply()
                notificationSettingsRevision++
            },
            SRow("Bildirim metin satır sınırı", "Önizlemede gösterilecek en fazla bildirim gövdesi satırını belirler", "$notificationBodyMaxLines satır") {
                val next = if (notificationBodyMaxLines >= 4) 1 else notificationBodyMaxLines + 1
                notificationPrefs.edit().putInt("body_max_lines", next).apply()
                notificationSettingsRevision++
            },
            SRow("Bildirim dinleme erişimi", "Medya ve bildirim kartları için Android bildirim erişimi ekranını açar", "Yönet") { ui.system(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) },
            SRow("Rahatsız Etmeyin", "Sessiz mod ve öncelikli bildirim izinlerini yönetir", "Ayarlar") { ui.system(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS) },
            SRow("Uygulama bildirimleri", "HayalOS bildirim kanallarını ve izinlerini Android ekranında yönetir", "Yönet") {
                runCatching { ctx.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)) }
                    .onFailure { ui.system(Settings.ACTION_APPLICATION_DETAILS_SETTINGS) }
            },
            SRow("Tüm bildirim ayarları", "Cihazdaki uygulamaların bildirim davranışlarını açar", "Android ayarları") { ui.system("android.settings.NOTIFICATION_SETTINGS") }
        ) + advanced.childAppCatalog.map { (appName, packageName) ->
            SRow("$appName bildirimlerini sustur", "Yalnızca bu uygulamanın HayalOS bildirim kartlarını ve geçmişini gizler", onOff(com.hayalos.launcher.service.HayalNotificationListener.isPackageMuted(ctx, packageName))) {
                com.hayalos.launcher.service.HayalNotificationListener.togglePackageMuted(ctx, packageName)
                notificationSettingsRevision++
            }
        }
        11 -> listOf(
            SRow("TV uygulamalarından poster ve öneriler", if (android.os.Build.VERSION.SDK_INT >= 23 && ctx.checkSelfPermission("android.permission.READ_TV_LISTINGS") == android.content.pm.PackageManager.PERMISSION_GRANTED) "TV içerik erişimi açık" else "Destekleyen TV uygulamalarının yayınladığı kartları okur", if (android.os.Build.VERSION.SDK_INT >= 23 && ctx.checkSelfPermission("android.permission.READ_TV_LISTINGS") == android.content.pm.PackageManager.PERMISSION_GRANTED) "Açık" else "İzin ver") {
                val activity = ctx.findActivity()
                if (activity != null) activity.requestPermissions(arrayOf("android.permission.READ_TV_LISTINGS"), 4310)
                else Toast.makeText(ctx, "İzin isteği açılamadı. TV ayarlarından HayalOS izinlerini kontrol et.", Toast.LENGTH_LONG).show()
            },
            SRow("Bildirim dinleme izni", "Medya oturumu başlıkları ve bildirim kartları için erişimi yönetir", "Aç") { ui.system(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) },
            SRow("Erişilebilirlik izni", "Sistem uygulama değiştirici ve desteklenen TV kısayolları için erişimi yönetir", "Aç") { ui.system(Settings.ACTION_ACCESSIBILITY_SETTINGS) },
            SRow("Konum ayarları", "Hava durumu ve konum kullanan hizmetler için cihaz konumunu yönetir", "Aç") { ui.system(Settings.ACTION_LOCATION_SOURCE_SETTINGS) },
            SRow("Pil optimizasyonu", "Android'in arka plan kısıtlamalarını ve pil optimizasyonu istisnalarını görüntüler", "Aç") { ui.system(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS) },
            SRow("Kesin alarm izni", "Namaz vakti ve zamanlanmış bildirimlerin kesin zamanlaması için Android erişimini yönet", "İzinleri aç") {
                runCatching { ctx.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, android.net.Uri.parse("package:" + ctx.packageName))) }
                    .onFailure { ui.system(Settings.ACTION_APPLICATION_DETAILS_SETTINGS) }
            },
            SRow("Tüm dosyalara erişim", "Yalnızca desteklenen yedek ve yerel dosya işlemleri için Android özel dosya erişimini yönet", "İzinleri aç") {
                runCatching { ctx.startActivity(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, android.net.Uri.parse("package:" + ctx.packageName))) }
                    .onFailure { ui.system(Settings.ACTION_APPLICATION_DETAILS_SETTINGS) }
            },
            SRow("Diğer uygulamaların üzerinde gösterme", "HayalOS'un desteklenen kayan panelleri ve ekran üstü bildirimleri için özel erişimi yönet", if (Build.VERSION.SDK_INT >= 23 && Settings.canDrawOverlays(ctx)) "Açık" else "İzinleri aç") {
                if (Build.VERSION.SDK_INT >= 23) runCatching { ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:${ctx.packageName}"))) }
                    .onFailure { ui.system(Settings.ACTION_APPLICATION_DETAILS_SETTINGS) }
            },
            SRow("Sistem ayarlarını değiştirme", "Desteklenen cihazlarda parlaklık ve sistem tercihlerini değiştirme erişimini yönet", if (Build.VERSION.SDK_INT >= 23 && Settings.System.canWrite(ctx)) "Açık" else "İzinleri aç") {
                if (Build.VERSION.SDK_INT >= 23) runCatching { ctx.startActivity(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, android.net.Uri.parse("package:${ctx.packageName}"))) }
                    .onFailure { ui.system(Settings.ACTION_APPLICATION_DETAILS_SETTINGS) }
            },
            SRow("Uygulama kullanım erişimi", "Uygulama kullanım istatistikleri ve son kullanılanlar için Android özel erişim ekranını aç", "Ayarları aç") { ui.system(Settings.ACTION_USAGE_ACCESS_SETTINGS) },
            SRow("İzin ve erişim merkezi", "Bildirim, konum, medya ve dosya erişimlerinin mevcut durumunu kontrol eder", "Yönet") { ui.go("permissions") },
            SRow("HayalOS uygulama bilgisi", "Android uygulama izinleri, depolama ve bildirim ayarlarını açar", "Uygulama bilgisi") {
                runCatching { ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:${ctx.packageName}"))) }
                    .onFailure { ui.system(Settings.ACTION_SETTINGS) }
            }
        )
        12 -> listOf(
            SRow("Update Center", "Yeni GitHub sürümlerini kontrol et, sürüm notlarını incele ve onaylayarak kur", "Aç") { ui.go("update") },
            SRow("Otomatik güncelleme kontrolü", "İnternet varken yeni HayalOS yayınlarını arka planda kontrol eder", onOff(automaticUpdateCheck)) {
                automaticUpdateCheck = !automaticUpdateCheck
                HayalUpdateNotifier.setAutomaticCheck(ctx, automaticUpdateCheck)
            },
            SRow("Güncelleme kontrol sıklığı", "Yeni sürüm kontrolünü WorkManager ile seçilen aralıkta planlar", "$updateCheckInterval dakika") {
                val options = listOf(15, 30, 60, 180, 360, 720, 1440)
                val index = options.indexOf(updateCheckInterval).coerceAtLeast(0)
                HayalUpdateNotifier.setCheckIntervalMinutes(ctx, options[(index + 1) % options.size])
                updateSettingsRevision++
            },
            SRow("Yalnızca Wi-Fi ile denetle", "Etkinse güncelleme kontrolü ölçülü/mobil bağlantıda çalışmaz", onOff(updateWifiOnly)) {
                HayalUpdateNotifier.setWifiOnly(ctx, !updateWifiOnly)
                updateSettingsRevision++
            },
            SRow("Yeni sürüm bildirimi", "Yeni HayalOS sürümü bulunduğunda bildirim gösterir", onOff(updateNotifications)) {
                HayalUpdateNotifier.setNotificationsEnabled(ctx, !updateNotifications)
                updateSettingsRevision++
            },
            SRow("Uygulama açılışında kontrol", "Otomatik kontrol açıkken launcher başlarken bir kez sürüm arar", onOff(updateCheckOnStartup)) {
                HayalUpdateNotifier.setCheckOnStartup(ctx, !updateCheckOnStartup)
                updateSettingsRevision++
            },
            SRow("Güncellemeleri elle denetle", "Güncelleme merkezini açarak mevcut yayınları hemen kontrol et", "Kontrol et") { ui.go("update") }
        )
        13 -> listOf(
            SRow("Ayarları dışa aktar", "Aşağıda seçtiğin kategorileri JSON yedeğine kaydeder", "Dışa aktar") { val path = exportBackup(ctx); Toast.makeText(ctx, if (path != null) "Seçilen ayarlarla yedek yazıldı: $path" else "Yedek alınamadı", Toast.LENGTH_LONG).show() },
            SRow("Widget yerleşimini yedekle", "Widget boyutu, sırası, görünürlüğü ve tema yerleşimini yedeğe ekler", onOff(backupWidgets)) { toggleBackupOption("include_widgets", backupWidgets) },
            SRow("Namaz ve Kur'an ayarlarını yedekle", "Şehir, vakit ve ilgili tercihleri yedeğe ekler", onOff(backupPrayer)) { toggleBackupOption("include_prayer", backupPrayer) },
            SRow("Haber ve RSS kaynaklarını yedekle", "Kullanıcının eklediği haber akışı kaynaklarını yedeğe ekler", onOff(backupFeeds)) { toggleBackupOption("include_feeds", backupFeeds) },
            SRow("Güncelleme tercihlerini yedekle", "Otomatik kontrol ve güncelleme tercihlerini yedeğe ekler", onOff(backupUpdates)) { toggleBackupOption("include_updates", backupUpdates) },
            SRow("Dock görünümünü yedekle", "Dock stili, logo ve kısayol tercihlerini yedeğe ekler", onOff(backupDock)) { toggleBackupOption("include_dock", backupDock) },
            SRow("Özel simgeleri yedekle", "Icon Studio ile kaydedilen simge görsellerini ve eşleştirmelerini yedeğe ekler", onOff(backupIcons)) { toggleBackupOption("include_icons", backupIcons) },
            SRow("Devam et medya tercihlerini yedekle", "Kaldığın yerden devam et kartının desteklenen kayıtlarını yedeğe ekler", onOff(backupContinue)) { toggleBackupOption("include_continue", backupContinue) },
            SRow("İçerik güncelleme tercihlerini yedekle", "Akış kataloglarının yerel kontrol tercihlerini yedeğe ekler; indirilen medya dosyaları eklenmez", onOff(backupContentUpdates)) { toggleBackupOption("include_content_updates", backupContentUpdates) },
            SRow("Yedekten geri yükle", "Doğrulanmış JSON yedeğindeki mevcut kategorileri geri yükler; yedekte bulunmayan kategorilere dokunmaz", "İçe aktar") { if (importBackup(ctx)) { Toast.makeText(ctx, "Yedek geri yüklendi; uygulama yenileniyor.", Toast.LENGTH_SHORT).show(); ctx.findActivity()?.recreate() } else Toast.makeText(ctx, "Yedek bulunamadı veya bozuk.", Toast.LENGTH_LONG).show() },
            SRow("Android yedekleme ve gizlilik", "Cihazın Google yedekleme, gizlilik ve sistem geri yükleme seçeneklerini açar", "Android ayarları") { ui.system(Settings.ACTION_PRIVACY_SETTINGS) }
        )
        15 -> listOf(
            SRow("IPTV / Akış Merkezi", "M3U, M3U8 bağlantısı, yerel liste dosyası ve Xtream hesabı yönetimini açar", "Aç") { ui.go("iptv_settings") },
            SRow("Canlı TV", "Kanal, film ve dizi akışlarını açar", "Başlat") { ui.go("iptv") },
            SRow("Otomatik oynatma", "Bir kanal veya içerik seçildiğinde oynatmayı otomatik başlatır", onOff(iptvAutoPlay)) {
                IptvPreferences.setAutoPlay(ctx, !iptvAutoPlay); iptvSettingsRevision++
            },
            SRow("Sonraki bölümü otomatik oynat", "Dizi bölümü tamamlandığında sıradaki bölümü başlatır", onOff(iptvAutoNext)) {
                IptvPreferences.setAutoNext(ctx, !iptvAutoNext); iptvSettingsRevision++
            },
            SRow("Yayın kesilince yeniden bağlan", "Bağlantı hatasından sonra oynatıcı yeniden bağlanma denemelerini etkinleştirir", onOff(iptvAutoReconnect)) {
                IptvPreferences.setAutoReconnect(ctx, !iptvAutoReconnect); iptvSettingsRevision++
            },
            SRow("Türkçe ses ve altyazı önceliği", "Desteklenen akışlarda Türkçe altyazı ve ses izlerini tercih eder", onOff(iptvTurkish)) {
                IptvPreferences.setPreferTurkish(ctx, !iptvTurkish); iptvSettingsRevision++
            },
            SRow("Ekranı doldur", "Görüntüyü ekranı dolduracak şekilde büyütür; kenarlardan kırpma olabilir", onOff(iptvFillScreen)) {
                IptvPreferences.setFillScreen(ctx, !iptvFillScreen); iptvSettingsRevision++
            },
            SRow("Kanal değiştirme bilgisini göster", "Kanal değiştirildiğinde kısa bilgi bandı gösterir", onOff(iptvZapInfo)) {
                IptvPreferences.setZapInfo(ctx, !iptvZapInfo); iptvSettingsRevision++
            },
            SRow("Yetişkin içerik gruplarını gizle", "İçerik listelerinde yetişkin olarak sınıflandırılan grupları filtreler", onOff(iptvHideAdult)) {
                IptvPreferences.setHideAdult(ctx, !iptvHideAdult); iptvSettingsRevision++
            },
            SRow("Kanalları A–Z sırala", "Sağlayıcı sırası yerine kanal ve içerik adlarına göre alfabetik listeler", onOff(iptvSortAz)) {
                IptvPreferences.setSortAz(ctx, !iptvSortAz); iptvSettingsRevision++
            },
            SRow("Oynatıcı tampon profili", "Hızlı kanal geçişi, dengeli önbellek veya zayıf ağ kararlılığı arasında seçim yapar", when (iptvBufferProfile) {
                "fast" -> "Hızlı zap"
                "stable" -> "Zayıf ağ"
                else -> "Dengeli"
            }) {
                val profiles = listOf("fast", "balanced", "stable")
                val index = profiles.indexOf(iptvBufferProfile).coerceAtLeast(0)
                IptvPreferences.setBufferProfile(ctx, profiles[(index + 1) % profiles.size])
                iptvSettingsRevision++
            },
            SRow("EPG ve liste yenileme aralığı", "IPTV ekranı açıkken seçili listeyi otomatik yeniler", when (iptvRefreshMinutes) {
                15 -> "15 dakika"
                30 -> "30 dakika"
                60 -> "1 saat"
                else -> "Kapalı"
            }) {
                val intervals = listOf(0, 15, 30, 60)
                val index = intervals.indexOf(iptvRefreshMinutes).coerceAtLeast(0)
                IptvPreferences.setRefreshMinutes(ctx, intervals[(index + 1) % intervals.size])
                iptvSettingsRevision++
            },
            SRow("Ağ bağlantısını kontrol et", "Yayın listesi ve EPG yüklenmiyorsa cihaz ağ ayarlarını aç", "Ağ ayarları") { ui.system(Settings.ACTION_WIFI_SETTINGS) },
            SRow("Uygulama izinleri", "Yerel M3U dosyası veya medya kaynağı erişiminde Android izinlerini kontrol et", "İzinler") { ui.go("permissions") },
            SRow("Oynatıcı ve kaynak ayarları", "M3U, M3U8, Xtream, EPG ve oynatıcı tercihlerini düzenle", "Yönet") { ui.go("iptv_settings") }
        )
        16 -> listOf(
            SRow("Oyun Merkezi", "Kumanda ve dokunmatik destekli tekli ve iki kişilik oyunları açar", "Başlat") { ui.go("games") },
            SRow("Oyun kartı boyutu", "Oyun seçim ekranındaki kartların genişliğini ve ekrana sığan oyun sayısını ayarlar", when {
                gameCardSize <= 130 -> "Küçük"
                gameCardSize <= 160 -> "Orta"
                gameCardSize <= 190 -> "Büyük"
                else -> "Geniş"
            }) {
                val sizes = listOf(120, 140, 155, 180, 200, 220)
                val index = sizes.indexOf(gameCardSize).coerceAtLeast(0)
                HayalGamePrefs.setCardSize(ctx, sizes[(index + 1) % sizes.size])
                gameSettingsRevision++
            },
            SRow("Oyun açıklamalarını göster", "Oyun kartlarındaki kısa oynanış açıklamasını görüntüler", onOff(gameShowDescriptions)) {
                HayalGamePrefs.setShowDescriptions(ctx, !gameShowDescriptions); gameSettingsRevision++
            },
            SRow("Oyun kategorilerini göster", "Bulmaca, strateji ve zihin gibi oyun türlerini kartlarda gösterir", onOff(gameShowCategories)) {
                HayalGamePrefs.setShowCategories(ctx, !gameShowCategories); gameSettingsRevision++
            },
            SRow("Oyuncu sayısını göster", "Tek veya iki oyunculu bilgisini oyun kartlarında gösterir", onOff(gameShowPlayerCount)) {
                HayalGamePrefs.setShowPlayerCount(ctx, !gameShowPlayerCount); gameSettingsRevision++
            },
            SRow("Hafıza Kartları eş sayısı", "Bir oyunda bulunacak sembol çiftlerini ayarlar", "$gameMemoryPairs çift") {
                val options = listOf(4, 6, 8)
                val index = options.indexOf(gameMemoryPairs).coerceAtLeast(0)
                HayalGamePrefs.setMemoryPairs(ctx, options[(index + 1) % options.size])
                gameSettingsRevision++
            },
            SRow("2048 dört taşı çıkma olasılığı", "Yeni taş üretiminde 4 değerli taşın çıkma oranını ayarlar", "%$gameFourTileChance") {
                val options = listOf(0, 10, 20, 30, 40, 50)
                val index = options.indexOf(gameFourTileChance).coerceAtLeast(0)
                HayalGamePrefs.setFourTileChance(ctx, options[(index + 1) % options.size])
                gameSettingsRevision++
            },
            SRow("Bluetooth oyun kumandası", "Bluetooth oyun kolu ve kumanda eşleştirme ekranını açar", "Bağla") { ui.system(Settings.ACTION_BLUETOOTH_SETTINGS) },
            SRow("Bluetooth klavye ve kumanda", "Bluetooth klavye, oyun kolu veya kumanda eşleştirme ekranını açar", "Bağla") { ui.system(Settings.ACTION_BLUETOOTH_SETTINGS) },
            SRow("Oyun görüntü ayarları", "Cihazın ekran ve görüntü çıkış seçeneklerini açar", "Görüntü") { ui.system(Settings.ACTION_DISPLAY_SETTINGS) }
        )
        14 -> listOf(
            SRow(
                "Varsayılan ana ekran uygulaması",
                if (isHayalOsDefaultHome(ctx)) "HayalOS şu anda varsayılan HOME uygulaması." else "Home tuşu ve cihaz açılışında HayalOS'u kullan.",
                if (isHayalOsDefaultHome(ctx)) "Etkin" else "Seç"
            ) { requestHayalOsHomeRole(ctx) },
            SRow(
                "Fire TV Home yönlendirme yardımcısı",
                if (isAmazonFireDevice()) "Fire OS 7/8: Amazon ana ekranı açıldığında HayalOS'u öne getirir. Erişilebilirlik iznini elle etkinleştir." else "Fire TV Stick'te Fire OS 7/8 için isteğe bağlı erişilebilirlik yönlendirmesi.",
                "Kurulum"
            ) {
                try { ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                catch (_: Exception) { Toast.makeText(ctx, "Erişilebilirlik ayarları açılamadı.", Toast.LENGTH_LONG).show() }
            },
            SRow("Modüler özellik yönetimi", "Haber, spor, döviz, medya ve widget gruplarını aç veya kapat", "Yönet") { ui.go("modules") },
            SRow("Haber ve spor yenileme aralığı", "Arka plan haber, spor ve döviz sorgularının bekleme süresini belirler", "${c.feedRefreshMinutes.intValue} dk") {
                val steps = listOf(5, 10, 15, 30, 60)
                val index = steps.indexOf(c.feedRefreshMinutes.intValue).coerceAtLeast(0)
                c.setInt("feedRefreshMinutes", c.feedRefreshMinutes, steps[(index + 1) % steps.size])
            },
            SRow("Düşük bellek modu", "Widget ve akış arka plan işlerinin kaynak kullanımını azaltır", onOff(c.lite.value)) { c.setBool("lite", c.lite, !c.lite.value) },
            SRow("Android görüntü ayarları", "Ekran çözünürlüğü, yazı ölçeği ve görüntü davranışını açar", "Aç") { ui.system(Settings.ACTION_DISPLAY_SETTINGS) },
            SRow("Android ağ ayarları", "Wi‑Fi, Ethernet ve bağlantı durumunu Android ayarlarında yönetir", "Aç") { ui.system(Settings.ACTION_WIFI_SETTINGS) },
            SRow("Tarih ve saat", "Sistem saati, tarih, saat dilimi ve otomatik zaman ayarlarını açar", "Aç") { ui.system(Settings.ACTION_DATE_SETTINGS) },
            SRow("Dil ve bölge", "Sistem dili ve bölgesel tercihleri Android ayarlarında yönetir", "Aç") { ui.system(Settings.ACTION_LOCALE_SETTINGS) },
            SRow("Klavye ve giriş yöntemleri", "TV klavyesi, ekran klavyesi ve giriş yöntemlerini yönetir", "Aç") { ui.system(Settings.ACTION_INPUT_METHOD_SETTINGS) },
            SRow("Pil tasarrufu", "Desteklenen cihazlarda enerji tasarrufu ve pil kullanım ayarlarını açar", "Aç") { ui.system(Settings.ACTION_BATTERY_SAVER_SETTINGS) },
            SRow("Güvenlik ve ekran kilidi", "Cihaz güvenliği, kilit ve güvenilirlik ayarlarını Android'de açar", "Aç") { ui.system(Settings.ACTION_SECURITY_SETTINGS) },
            SRow("Depolama yönetimi", "Dahili depolama alanı ve kullanılan alan ayrıntılarını gösterir", "Aç") { ui.system(Settings.ACTION_INTERNAL_STORAGE_SETTINGS) },
            SRow("Geliştirici seçenekleri", "Yalnızca geliştirici araçlarını destekleyen cihazlarda açılır", "Aç") { ui.system(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS) },
            SRow("Uygulama kullanım erişimi", "Desteklenen cihazlarda uygulamaların kullanım erişimi iznini yönet", "Android ayarları") { ui.system(Settings.ACTION_USAGE_ACCESS_SETTINGS) },
            SRow("Pil optimizasyonu istisnaları", "Android'in pil optimizasyonu dışında tutulabilecek uygulamaları yönet", "Android ayarları") { ui.system(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS) },
            SRow("Diğer uygulamaların üzerinde gösterme", "Yüzen pencere ve ekran üstü izinlerini uygulama bazında yönet", "İzinler") {
                runCatching { ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:" + ctx.packageName))) }
                    .onFailure { ui.system(Settings.ACTION_APPLICATION_DETAILS_SETTINGS) }
            },
            SRow("VPN ve özel ağ bağlantıları", "Cihazdaki VPN profillerini ve özel ağ bağlantılarını yönet", "Ağ ayarları") { ui.system(Settings.ACTION_VPN_SETTINGS) },
            SRow("Cihaz hakkında", "Android sürümü, model ve cihaz yazılımı bilgilerini açar", "Aç") { ui.system(Settings.ACTION_DEVICE_INFO_SETTINGS) },
            SRow("Varsayılan uygulamalar", "Varsayılan açıcı, tarayıcı ve desteklenen sistem uygulamalarını yönetir", "Aç") { ui.system(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS) },
            SRow("Hesap eşitleme", "Cihazda kayıtlı hesapların senkronizasyon ayarlarını açar", "Aç") { ui.system(Settings.ACTION_SYNC_SETTINGS) },
            SRow("Ses çıkışı ve efekt ayarları", "Cihazın ses seviyesi, çıkış ve ses efektleri için Android ses ayarlarını açar", "Ses ayarları") { ui.system(Settings.ACTION_SOUND_SETTINGS) },
            SRow("Kablosuz ekran ve yayın", "Desteklenen Android cihazlarda kablosuz ekran ve yayın bağlantılarını yönetir", "Yayın ayarları") { ui.system(Settings.ACTION_CAST_SETTINGS) },
            SRow("Yazdırma hizmetleri", "Android cihazdaki yazdırma servislerini ve yazıcı bağlantılarını yönetir", "Yazdırma") { ui.system(Settings.ACTION_PRINT_SETTINGS) },
            SRow("Gizlilik ve izin denetimi", "Android gizlilik paneli ve uygulama veri erişimi kontrollerini açar", "Gizlilik") { ui.system(Settings.ACTION_PRIVACY_SETTINGS) },
            SRow("Bluetooth cihazları", "Bluetooth kulaklık, hoparlör, klavye ve kumanda eşleştirme ayarlarını açar", "Bluetooth") { ui.system(Settings.ACTION_BLUETOOTH_SETTINGS) },
            SRow("Konum hizmetleri", "Android cihazın konum servislerini ve uygulama konum erişimlerini yönetir", "Konum") { ui.system(Settings.ACTION_LOCATION_SOURCE_SETTINGS) },
            SRow("Yüklü uygulamaları yönet", "Uygulama bilgileri, depolama ve sistem uygulaması yönetim ekranını açar", "Uygulamalar") { ui.system(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS) },
            SRow("Veri kullanımı", "Desteklenen cihazlarda mobil ağ ve veri kullanım ayrıntılarını görüntüler", "Veri kullanımı") { ui.system(Settings.ACTION_DATA_USAGE_SETTINGS) },
            SRow("Ekran koruyucu ayarları", "Android TV'nin uyku ve ekran koruyucu seçeneklerini açar", "Aç") { ui.system(Settings.ACTION_DREAM_SETTINGS) },
            SRow("Performance Lab", "RAM, açılış süresi ve performans profilini ölçer", "Aç") { ui.go("perf") },
            SRow("HayalOS kullanım kılavuzu", "Tüm özellikler, ayarlar ve kumanda kullanımı adım adım", "Aç") { ui.go("guide") },
            SRow("Hakkımızda", "HayalOS'un amacı, sürümü ve temel özellikleri", "Görüntüle") { ui.go("about") },
            SRow("İletişim ve geri bildirim", "Hata bildir, öneri gönder ve GitHub projesine ulaş", "Aç") { ui.go("contact") },
            SRow("Sistem durumu", deviceName() + " • Android " + Build.VERSION.RELEASE, "HayalOS " + BuildConfig.VERSION_NAME) {}
        )
        else -> listOf(
            SRow("Varsayılan ana ekran uygulaması", "HayalOS'u cihazın HOME uygulaması olarak seç", "Seç") { if (Build.VERSION.SDK_INT >= 29) { val role = ctx.getSystemService(android.app.role.RoleManager::class.java); if (role?.isRoleAvailable(android.app.role.RoleManager.ROLE_HOME) == true) ctx.startActivity(role.createRequestRoleIntent(android.app.role.RoleManager.ROLE_HOME)) else ui.system(Settings.ACTION_HOME_SETTINGS) } else ui.system(Settings.ACTION_HOME_SETTINGS) },
            SRow("Performance Lab", "RAM, açılış süresi ve performans profili", "Aç") { ui.go("perf") },
            SRow("Tüm Android ayarları", "Cihazın sistem ayarlarını aç", "Aç") { ui.system(Settings.ACTION_SETTINGS) },
            SRow("HayalOS ayarlarını sıfırla", "Launcher tercihlerini varsayılana döndür", "Sıfırla") { c.reset(); store.resetAll() },
            SRow("Sürüm ve cihaz", deviceName() + " • Android " + Build.VERSION.RELEASE, "HayalOS " + BuildConfig.VERSION_NAME) {}
        )
    } + batchShortcutRows(tab)

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxWidth < 620.dp
        val pageContent: @Composable () -> Unit = {
            SettingsList(rows, Modifier.fillMaxSize())
        }
        Column(Modifier.fillMaxSize().padding(horizontal = if (compact) 12.dp else 30.dp, vertical = if (compact) 12.dp else 18.dp)) {
            PageHeader("Ayarlar", "Her özellik kendi kategorisinde • tekil ayar yönetimi", onBack)
            if (compact) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().focusRestorer().focusGroup()) {
                    items(tabs.size) { index ->
                        val targetTab = index + 1
                        GlassButton(tabs[index], Icons.Rounded.Tune, selected = tab == targetTab) { tab = targetTab }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Box(Modifier.weight(1f).fillMaxWidth()) { pageContent() }
            } else {
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    Column(Modifier.width(188.dp).fillMaxHeight().verticalScroll(rememberScrollState()).focusRestorer().focusGroup(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        tabs.forEachIndexed { index, title ->
                            val targetTab = index + 1
                            GlassButton(title, Icons.Rounded.Tune, Modifier.fillMaxWidth(), selected = tab == targetTab) { tab = targetTab }
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Box(Modifier.weight(1f).fillMaxHeight()) { pageContent() }
                }
            }
        }
    }
}



@Composable
private fun GuideScreenshotCard(
    modifier: Modifier = Modifier,
    title: String,
    caption: String,
    assetName: String,
    imageHeight: androidx.compose.ui.unit.Dp
) {
    val context = LocalContext.current
    val screenshot = remember(assetName) {
        runCatching {
            context.assets.open("guide/$assetName").use { stream ->
                BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        }.getOrNull()
    }
    Panel(modifier, title) {
        if (screenshot != null) {
            Image(
                bitmap = screenshot,
                contentDescription = caption,
                modifier = Modifier.fillMaxWidth()
                    .height(imageHeight)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0C1420)),
                contentScale = ContentScale.Fit
            )
        } else {
            Text("Ekran görüntüsü henüz yüklenemedi.", color = Ink.muted, fontSize = 10.sp)
        }
        Text(caption, color = Ink.muted, fontSize = 10.sp)
    }
}

@Composable
fun HayalGuidePage(ui: UiCtx, onBack: () -> Unit) {
    val context = LocalContext.current
    val sections = listOf(
        "İlk kurulum ve gezinme" to listOf(
            "HayalOS'u Ayarlar → Sistem → Varsayılan ana ekran uygulaması bölümünden HOME uygulaması olarak seç.",
            "Kumandada HOME ana ekrana, OK/Enter seçime, BACK geri dönüşe gider. Menü tuşu hızlı kontrol merkezini açar.",
            "Hızlı Ayarlar paneli, etkinse genişletilmiş hava durumu kartını da gösterir. Kontrol Merkezi; Wi‑Fi, Bluetooth, ses, ekran, depolama, bildirimler, Rahatsız Etmeyin, RAM ve performans, TV girişleri ve kumanda ayarlarına hızlı erişim sağlar. Bazı işlemler Android sistem ayarlarına yönlendirir.",
            "Ayarlar ekranında özellikler kategorilere ayrılmıştır. Bir ayarı değiştirdiğinde ekrandaki yönergeyi izle; desteklenen tercihler otomatik kaydedilir."
        ),
        "Ayarlar kategorileri ve kullanım" to listOf(
            "Ayarlar ekranında TV kumandasıyla kategori listesine ilerle; OK/Enter seçer, BACK önceki ekrana döner. Dar ekranda kategori başlıkları yatay kaydırma şeridinde görünür.",
            "Görünüm: tema, panel/cam yoğunluğu, odak büyümesi, yazı ölçeği ve animasyon tercihlerini değiştir.",
            "Ana ekran: saat, tarih ve ana ekran görünümüne ait seçenekleri yönet.",
            "Widget'ler: Widget Studio, Namaz ve Kur'an kartları ile ilgili ayarları aç.",
            "Uygulamalar: Uygulama Merkezi'ne, kategori filtrelerine ve uygulama yönetimine geç.",
            "Dock: yatay/dikey yön, 1–3 satır, simge boyutu, etiket ve arka plan görünümünü ayarla.",
            "Akıllı sahneler: Sinema, Oyun, Gece, Minimal, Tasarruf, Çalışma, Aile, Haber ve finans, Spor, Müzik, Seyahat, Odak, Okuma, Sunum veya Varsayılan düzenlerinden birini uygula.",
            "Profiller ve güvenlik: Ana kullanıcı, Çocuk/Misafir profilleri, ebeveyn PIN'i ve cihaz güvenliği ayarlarını yönet.",
            "Kumanda: kumanda profili, özel tuş eşleme ve tuş test ekranını kullan.",
            "Ses ve medya: desteklenen ses profillerini, açılış sesini ve medya kontrollerini yönet.",
            "Bildirimler ve İzinler: HayalOS bildirimlerini incele; Android bildirim, konum, medya, kesin alarm ve erişim ayarlarına yönlendir.",
            "Güncellemeler: Update Center ile sürüm kontrolü ve APK indirme akışını aç.",
            "Yedekleme: desteklenen tercihleri JSON olarak dışa aktar veya geri yükle.",
            "Sistem: varsayılan HOME, modüler özellikler, Performance Lab ve kullanım kılavuzuna ulaş.",
            "IPTV / Akış: M3U/Xtream/JSON kaynaklarını yönet ve Canlı TV'yi başlat.",
            "Oyunlar: yerleşik Oyun Merkezi'ni ve uyumlu Bluetooth/USB oyun kumandası bilgisini aç.",
            "Bazı seçenekler Android sistem ayarlarına yönlendirir; izinler kullanıcı tarafından verilir ve üretici/Android sürümüne göre değişebilir."
        ),
        "Temalar, görünüm ve kişiselleştirme" to listOf(
            "Ayarlar → Görünüm bölümünden tema ve ana ekran görünümünü değiştir. Ana tema kataloğunda CINEMA, AURORA ve MOSAIC olmak üzere üç tema bulunur; her biri farklı renk, kart köşesi ve Dock karakteri sunar.",
            "Desteklenen görünüm seçeneklerinden cam yoğunluğu, odak büyümesi, yazı boyutu ve animasyonları cihazına göre ayarla.",
            "Dock ayarlarında yatay görünüm için tek, iki veya üç satırlı düzen seçebilirsin. Üç satırda simgeler ekran alanına uyacak şekilde küçültülür; dock yönü dikey seçildiğinde dikey raf kullanılır.",
            "Wallpaper Center ile duvar kâğıdını değiştir; Icon Studio üzerinden desteklenen uygulama simgelerini kişiselleştir.",
            "Güncel ana tema kataloğunda üç seçenek bulunur: CINEMA derin gece tonları ve mavi vurgu; AURORA zümrüt/soğuk renk vurguları ve yumuşak kartlar; MOSAIC sıcak kor tonları ve keskin geometrik kartlar sunar.",
            "Tema seçimi yalnızca arka plan rengini değil; kart köşelerini, renk vurgularını ve Dock karakterini de değiştirir. Widget ve yerleşim seçeneklerinin kapsamı seçili temaya göre farklılaşabilir."
        ),
        "Uygulamalar, favoriler ve kullanım geçmişi" to listOf(
            "Uygulamalar ekranında Favoriler, Son kullanılanlar, Medya, Oyun ve Sistem gibi sekmeleri kullan.",
            "Bir uygulamanın menüsünden veya uzun basma işleminden favoriye ekleme, gizleme, yeniden adlandırma ve uygulama bilgisi seçeneklerine ulaş.",
            "Hızlı Ayarlar veya Kontrol Merkezi içindeki Son uygulamalar kısayolu, en son açtığın uygulamaları zaman bilgisi ve açılış sayısıyla listeler. Uygulamayı seçerek yeniden açabilir, uzun basarak seçeneklerine ulaşabilirsin.",
            "Son uygulamalar ekranındaki Geçmişi temizle işlemi HayalOS kullanım sayaçlarını ve son açılış zamanlarını sıfırlar.",
            "Misafir oturumunda kişisel medya geçmişi ve son kullanılan uygulama geçmişi gösterilmez; misafir kullanımı için geçmiş kaydedilmez."
        ),
        "Oyun Merkezi" to listOf(
            "Ana gezinmedeki Oyunlar bölümünden veya Ayarlar → Oyunlar → Oyun Merkezi yolundan oyun listesini aç.",
            "2048 tek oyunculu bulmacadır: yön tuşlarıyla sayıları kaydırıp birleştir; dokunmatik kullanımda ekrandaki yön düğmelerini kullan. Sıfırla yeni oyun başlatır.",
            "XOX Arena iki kişiliktir: aynı ekranda X ve O sırayla boş kare seçer. Üç sembolü yatay, dikey veya çapraz dizen oyuncu kazanır.",
            "Dört Sırada iki kişiliktir: sütun seçerek taş bırak; yatay, dikey veya çapraz dört taşı birleştirmeye çalış.",
            "Hafıza Kartları tek oyunculudur: kartları açıp sekiz sembol çiftini bul. Yeni oyun kartları yeniden karıştırır.",
            "Oyunlar çevrim dışı çalışır. İki kişilik oyunlar aynı cihazda sırayla oynanır; çevrim içi çok oyunculu eşleştirme yoktur. Oyun ekranındaki Oyun seç veya BACK ile oyun listesine dön."
        ),
        "Widget Studio ve ana ekran kartları" to listOf(
            "Ayarlar → Widget'ler → Widget Studio bölümünden kullanılabilir kartları etkinleştir veya kaldır.",
            "Saat, hava durumu, namaz, Kur'an, medya, devam, haber, spor ve döviz gibi kartlar cihazda ve sürümde desteklenen içerikleri gösterir.",
            "Kart üzerinde uzun basarak sunulan düzenleme seçeneklerini aç. Desteklenen kartlarda boyut, görünüm ve yerleşim ayarlarını kullan; sürükleme davranışı kart ve cihaz arayüzüne göre değişebilir.",
            "Bir kartın gösterdiği içerik ilgili uygulamanın paylaştığı veriye, internet bağlantısına ve Android izinlerine bağlı olabilir."
        ),
        "Haber, spor ve bilgi akışları" to listOf(
            "Haber ve spor kartlarını ana ekranda kullan; genişletilmiş akış görünümünde mevcut haber ve karşılaşma listelerini incele.",
            "Desteklenen haber ve spor kayıtlarında kaynak tarafından sağlanan küçük resimler gösterilir. Görsel yoksa kart metin veya yer tutucu ile görüntülenebilir.",
            "Döviz ve diğer çevrimiçi bilgi kartları güncel veriyi internet üzerinden alır. Bağlantı yoksa son veri görünmeyebilir veya yenilenmeyebilir."
        ),
        "Namaz vakitleri, ezan ve Kur'an" to listOf(
            "Namaz ayarlarından şehrini seç. Widget'ın desteklediği günlük, haftalık veya aylık görünüm seçeneklerini kullan.",
            "Ezan için müezzin sesini seçip test et. Zamanında bildirim ve ses için bildirim ve kesin alarm izinlerini Android ayarlarından da etkinleştir.",
            "Cihaz yeniden başladığında veya saat ve saat dilimi değiştiğinde namaz bildirimleri yeniden planlanır; yine de cihazın pil ve arka plan kısıtlamaları çalışmayı etkileyebilir.",
            "Kur'an bölümünden sûre seç; Arapça metin ve Türkçe meal görünümünü kullan. Desteklenen widget görünümünde ayetler sırayla kayabilir; sesli okuma için internet ve ses akışı gerekebilir."
        ),
        "Kumanda, tuş eşleme ve kısayollar" to listOf(
            "Ayarlar → Kumanda bölümünden cihazına uygun kumanda profilini seç veya özel tuş eşlemesi oluştur.",
            "Tuş yakalama ekranında kumandadaki tuşa bas. Desteklenen tuşlarda kısa, uzun, çift ve üç kez basma için ayrı eylemler belirle. Üçlü basış, tek ve çift basışla çakışmaması için kısa bir algılama aralığı kullanır.",
            "OK/Enter ile seç, BACK ile geri dön. Tuş kodları ve renkli tuşların davranışı TV üreticisine ve kumanda modeline göre değişebilir."
        ),
        "Çocuk ve misafir profilleri, PIN ve gizlilik" to listOf(
            "Profil bölümünden ana kullanıcı, Çocuk veya Misafir kullanımına geçiş yap.",
            "Çocuk profilinde izin verilen uygulamaları belirle; izin listesinde olmayan uygulamalar çocuk görünümünde gösterilmez.",
            "PIN korumasını etkinleştir. Art arda hatalı PIN denemelerinde güvenlik için geçici bekleme uygulanabilir.",
            "Misafir profilinde kişisel medya geçmişi yüklenmez ve misafir oturumu medya geçmişini kalıcı olarak kaydetmez. Profil değiştirirken kişisel içeriklerin gizliliği için oturumu kapat."
        ),
        "Medya merkezi ve ses profilleri" to listOf(
            "Medya merkezi, Android'in desteklediği aktif MediaSession oturumlarından oynatma bilgisi ve kontrol seçenekleri sunar.",
            "Ses profillerinden Standart, Sinema, Gece, Diyalog veya Müzik seçeneklerini cihazının desteklediği biçimde kullan.",
            "Açılış sesi seçeneği kısa açılış efektini kontrol eder. Ses ve medya davranışı TV üreticisinin ses altyapısına bağlı olabilir."
        ),
        "Performans ve sistem araçları" to listOf(
            "Performance Lab ekranında RAM, uygulama belleği ve açılış süresi gibi mevcut tanılama bilgilerini incele.",
            "Normal veya Performans Tasarrufu profilini cihazının hız ve kaynak ihtiyacına göre seç. Ölçümler cihazın Android sürümüne göre değişebilir.",
            "İzin ve Erişim Merkezi'nden bildirim, konum, medya, dosya ve kesin alarm izinlerinin durumunu kontrol et.",
            "HDMI girişleri, güvenli ADB ve gelişmiş kumanda araçları yalnızca cihazın ve Android sürümünün desteklediği yeteneklerle çalışır."
        ),
        "Yedekleme ve geri yükleme" to listOf(
            "Ayarlar → Yedekleme bölümünden desteklenen tercihlerini JSON dosyasına aktar veya doğrulanmış bir yedeği geri yükle.",
            "Yedek; tema ve widget yerleşimleri, desteklenen kişiselleştirme ve uygulama tercihlerini içerebilir. Güvenlik nedeniyle ebeveyn PIN özeti yedeğe eklenmez.",
            "Özel simgeler ve duvar kâğıtları gibi bazı dosya izinleri başka cihaza geçişte yeniden istenebilir. Geri yükleme sonrasında uygulamayı yeniden başlatman gerekebilir."
        ),
        "Güncelleme Merkezi ve sürüm notları" to listOf(
            "Ayarlar → Güncellemeler bölümünden cihazın sürüm kanalına uygun imzalı HayalOS yayınlarını kontrol et.",
            "Güncelleme Merkezi'nde yeni özellikler, hata düzeltmeleri, performans ve tasarım değişiklikleri Türkçe açıklamalarla listelenir.",
            "Otomatik kontrol açıksa yeni uygun sürüm yayımlandığında bildirim alabilirsin. Bildirim izni kapalıysa Android bildirimi göstermeyebilir.",
            "APK kurulumu Android'in güvenli paket yükleyicisine gönderilir ve kullanıcı onayı gerektirir. Debug ve normal yayın kanalları birbirinin yerine kullanılamayabilir."
        ),
        "IPTV / Akış Merkezi: kaynak ekleme" to listOf(
            "Ayarlar → IPTV / Akış bölümünden Akış Merkezi'ni aç veya ana ekrandaki Canlı TV kısayolunu kullan. Kaynak ekle düğmesiyle yeni liste oluştur.",
            "M3U/M3U8 URL alanına http:// veya https:// adresini yaz. Dosya seç ile cihazdan M3U, M3U8, TXT veya ZIP dosyası içe aktarabilirsin.",
            "Xtream Codes için sunucu adresi, kullanıcı adı ve şifreyi gir. Sunucu yanıt veriyorsa canlı kanallar, filmler, diziler ve bölüm bilgileri alınır; dizi seçildiğinde bölüm listesi ayrıca yüklenir.",
            "JSON seçeneğinde bir JSON URL'si kullanabilir veya JSON metnini alana yapıştırabilirsin. Genel JSON listelerinde name/title ve url/stream_url/link gibi alanlar tanınır; desteklenmeyen özel API şemaları için dönüştürülmüş playlist gerekir.",
            "TXT listelerinde her satıra bir URL yazabilir veya Kanal adı|https://adres biçimini kullanabilirsin. ZIP dosyasında desteklenen ilk M3U, M3U8, JSON veya TXT listesi okunur.",
            "Kaynak ayarlarında XMLTV/EPG adresi, özel User-Agent, Referer, ek HTTP başlıkları ve zaman aşımı tanımlanabilir. Bu alanlar yalnızca ilgili yayın sağlayıcısı gerektiriyorsa doldurulmalıdır.",
            "EPG, M3U içindeki tvg-id ile XMLTV channel id değerini eşleştirir. Eşleşme bulunmazsa kanal adıyla eşleştirme yedeği denenir.",
            "HayalOS kanal, yayın aboneliği veya kullanıcı adı/şifre sağlamaz. Yalnızca erişim iznin olan kaynakları ekle; sağlayıcı ve ağ koşulları oynatmayı etkileyebilir."
        ),
        "Canlı TV oynatıcısı ve kumanda kullanımı" to listOf(
            "Kanalı veya filmi seçerek oynatıcıyı aç. Mobilde video alanına dokunmak, TV'de OK/Enter veya yön tuşları oynatıcı panelini açıp kapatır.",
            "Panel açıkken Canlı TV, Filmler, Diziler ve Bölümler arasında geçiş yapabilir; yatay kanal şeridinden başka bir yayın seçebilirsin.",
            "Mobilde video üzerinde sola/sağa kaydırma kanal veya listedeki içerik arasında geçiş yapar. Panel açıkken yatay kanal listesiyle de seçim yapılabilir.",
            "Ses artırma/azaltma, sessize alma, altyazı ve ses dili seçimleri oynatıcı panelindedir. Kalite seçenekleri yalnızca yayın ayrı görüntü izleri sunuyorsa kullanılabilir.",
            "YouTube watch, youtu.be, live, shorts ve embed video adresleri YouTube'un gömülü oynatıcısında açılır. Bu oynatma YouTube'un kendi IFrame API'sine, internet erişimine, bölge ve içerik izinlerine bağlıdır.",
            "Uzantısız Worker adreslerinde sunucu HLS veya DASH manifesti döndürürse akış türü MIME başlığı ve içerik başlangıcından algılanır. Worker HTML hata sayfası döndürürse liste biçimi hatası gösterilir.",
            "Oynatma başlamazsa önce aynı bağlantının cihazın tarayıcısında açılıp açılmadığını, kaynak User-Agent/Referer gerektirip gerektirmediğini ve URL'nin gerçek yayın adresi olup olmadığını kontrol et. YouTube sayfa URL'si doğrudan HLS akış URL'si değildir.",
            "Mevcut IPTV oynatıcı canlı yayın, VOD ve bölüm izlemeye odaklıdır; kendi DVR kayıt motoru, zaman kaydırmalı TV kaydı veya yayın sağlayıcısı sunmaz."
        ),
        "Sorun giderme ve geri bildirim" to listOf(
            "Bir widget boşsa internet bağlantısını, ilgili widget'ın etkin olduğunu ve gereken Android izinlerini kontrol et.",
            "Namaz bildirimi gelmiyorsa şehir, bildirim izni, kesin alarm izni ve cihazın pil tasarrufu kısıtlamalarını kontrol et.",
            "Görseller yüklenmiyorsa internet bağlantısını kontrol et; içerik kaynağında görsel bulunmayan kayıtlar metin olarak gösterilebilir.",
            "Sorun devam ederse İletişim ve Geri Bildirim bölümünden cihaz modelini, Android sürümünü, izlediğin adımları ve hata ekranını ilet."
        )
    )
    Column(Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PageHeader("HAYALOS • KULLANIM KILAVUZU", "Özellikler, ayarlar, gizlilik ve kumanda kullanımı", onBack)
        Panel(Modifier.fillMaxWidth(), "Hoş geldin") {
            Text("Bu kılavuz HayalOS'un güncel özelliklerini ve kullanım adımlarını açıklar. Yeni özellikler eklendikçe ve mevcut davranışlar değiştikçe ilgili başlıkların açıklamaları da sürümle birlikte güncellenir.", color = Ink.text, fontSize = 12.sp)
            Text("İpucu: TV kumandasında OK seçer, BACK geri döner, HOME ana ekrana gider. Menü tuşu hızlı kontrol merkezini açar.", color = LocalTheme.current.hues.a, fontSize = 10.sp)
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val screenshotWidth = if (maxWidth < 600.dp) maxWidth else 500.dp
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    GuideScreenshotCard(
                        modifier = Modifier.width(screenshotWidth),
                        title = "Gerçek ekran • Canlı TV",
                        caption = "HayalOS IPTV / Canlı TV ekranından alınmış uygulama görüntüsü.",
                        assetName = "iptv-canli-tv.webp",
                        imageHeight = 220.dp
                    )
                }
                item {
                    GuideScreenshotCard(
                        modifier = Modifier.width(screenshotWidth),
                        title = "Gerçek ekran • Güncelleme Merkezi",
                        caption = "Uygulama içindeki Güncelleme Merkezi ve sürüm notları ekranı.",
                        assetName = "guncelleme-merkezi.webp",
                        imageHeight = 320.dp
                    )
                }
                item {
                    GuideScreenshotCard(
                        modifier = Modifier.width(screenshotWidth),
                        title = "Gerçek ekran • Ana ekran",
                        caption = "Android TV emülatöründe çalışan HayalOS ana ekranı.",
                        assetName = "tv-ana-ekran.webp",
                        imageHeight = 220.dp
                    )
                }
                item {
                    GuideScreenshotCard(
                        modifier = Modifier.width(screenshotWidth),
                        title = "Gerçek ekran • Kontrol Merkezi",
                        caption = "Kumandayla açılan gerçek Kontrol Merkezi.",
                        assetName = "tv-kontrol-merkezi.webp",
                        imageHeight = 220.dp
                    )
                }
                item {
                    GuideScreenshotCard(
                        modifier = Modifier.width(screenshotWidth),
                        title = "Gerçek ekran • Ayarlar",
                        caption = "Ayar kategorilerinin Android TV arayüzündeki görünümü.",
                        assetName = "tv-ayarlar.webp",
                        imageHeight = 220.dp
                    )
                }
                item {
                    GuideScreenshotCard(
                        modifier = Modifier.width(screenshotWidth),
                        title = "Gerçek ekran • Uygulama Merkezi",
                        caption = "Cihaza kurulu uygulamaları listeleyen ekran.",
                        assetName = "tv-uygulamalar.webp",
                        imageHeight = 220.dp
                    )
                }
                item {
                    GuideScreenshotCard(
                        modifier = Modifier.width(screenshotWidth),
                        title = "Gerçek ekran • Favoriler",
                        caption = "İlk kurulumda henüz favori eklenmediğinde görünen durum.",
                        assetName = "tv-favoriler.webp",
                        imageHeight = 220.dp
                    )
                }
            }
        }
        Panel(Modifier.fillMaxWidth(), "Tam çevrim içi kılavuz") {
            Text("Bu bölüm uygulama içindeki hızlı başvuru alanıdır. Kurulumdan her menüye, ayar ekranlarına ve IPTV kullanımına kadar tam açıklama ve gerçek uygulama ekranları için kapsamlı GitHub el kitabını aç.", color = Ink.muted, fontSize = 10.sp)
            GlassButton("GitHub'da tam uygulama el kitabını aç", Icons.Rounded.OpenInNew) {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/yataypak/HayalOSLauncher/blob/4.2.0/docs/HAYALOS-TAM-UYGULAMA-REHBERI.md")))
                }.onFailure {
                    Toast.makeText(context, "Bağlantı açılamadı.", Toast.LENGTH_SHORT).show()
                }
            }
        }
        sections.forEachIndexed { index, section ->
            Panel(Modifier.fillMaxWidth(), "${index + 1}. ${section.first}") {
                section.second.forEachIndexed { itemIndex, instruction ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.Top) {
                        Text("${itemIndex + 1}.", color = LocalTheme.current.hues.a, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(24.dp))
                        Text(instruction, color = Ink.text, fontSize = 11.sp, modifier = Modifier.weight(1f))
                    }
                }
            }
            when (index) {
                0 -> {
                    GuideScreenshotCard(
                        modifier = Modifier.fillMaxWidth(),
                        title = "Gerçek ekran • Ana ekran",
                        caption = "HayalOS ana ekranı, Android TV yatay düzeninde.",
                        assetName = "tv-ana-ekran.webp",
                        imageHeight = 220.dp
                    )
                    GuideScreenshotCard(
                        modifier = Modifier.fillMaxWidth(),
                        title = "Gerçek ekran • Kontrol Merkezi",
                        caption = "MENU tuşuyla açılan hızlı kontrol alanı.",
                        assetName = "tv-kontrol-merkezi.webp",
                        imageHeight = 220.dp
                    )
                }
                1 -> GuideScreenshotCard(
                    modifier = Modifier.fillMaxWidth(),
                    title = "Gerçek ekran • Ayarlar",
                    caption = "Ayar kategorileri ve seçenek alanı.",
                    assetName = "tv-ayarlar.webp",
                    imageHeight = 220.dp
                )
                3 -> {
                    GuideScreenshotCard(
                        modifier = Modifier.fillMaxWidth(),
                        title = "Gerçek ekran • Uygulama Merkezi",
                        caption = "Android tarafından listelenen uygulamalar.",
                        assetName = "tv-uygulamalar.webp",
                        imageHeight = 220.dp
                    )
                    GuideScreenshotCard(
                        modifier = Modifier.fillMaxWidth(),
                        title = "Gerçek ekran • Favoriler",
                        caption = "Henüz favori eklenmemiş ilk kurulum görünümü.",
                        assetName = "tv-favoriler.webp",
                        imageHeight = 220.dp
                    )
                }
            }
        }
        Panel(Modifier.fillMaxWidth(), "Uyumluluk notu") {
            Text("Bazı özellikler Android sürümüne, TV üreticisine, kumanda modeline, internet bağlantısına veya kullanıcı tarafından verilen sistem izinlerine bağlıdır. Desteklenmeyen cihazlarda ilgili seçenek görünmeyebilir ya da sınırlı çalışabilir.", color = Ink.muted, fontSize = 10.sp)
        }
    }
}

@Composable
fun HayalAboutPage(onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PageHeader("HAKKIMIZDA", "HayalOS Launcher • Proje bilgileri", onBack)

        Panel(Modifier.fillMaxWidth(), "HAYALOS LAUNCHER") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                HLogo(76.dp)
                Column(Modifier.padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("HayalOS Launcher", color = Ink.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Sürüm ${BuildConfig.VERSION_NAME}", color = LocalTheme.current.hues.a, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text("Android TV ve Google TV için", color = Ink.muted, fontSize = 11.sp)
                }
            }
            Text(
                "HayalOS, televizyon kullanımını kumandayla daha kolay ve düzenli hâle getirmek için geliştirilen bir Android başlatıcı uygulamasıdır. Uygulamalarına, favorilerine ve temel sistem kontrollerine tek bir ana ekrandan ulaşmanı sağlar.",
                color = Ink.text,
                fontSize = 12.sp
            )
        }

        Panel(Modifier.fillMaxWidth(), "UYGULAMADA NELER VAR?") {
            listOf(
                "TV kumandasıyla gezinmeye uygun ana ekran ve odak yönetimi",
                "Yüklü uygulamaları görüntüleme ve uygulama merkezinden başlatma",
                "Favori uygulamalara hızlı erişim",
                "Kontrol Merkezi ve düzenlenebilir temel görünüm ayarları",
                "CINEMA, AURORA ve MOSAIC olmak üzere üç ana görünüm teması",
                "Desteklenen cihazlarda widget ve ana ekran kişiselleştirme seçenekleri"
            ).forEach { item ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text("•", color = LocalTheme.current.hues.a, fontSize = 15.sp, modifier = Modifier.padding(end = 9.dp))
                    Text(item, color = Ink.text, fontSize = 11.sp)
                }
            }
        }

        Panel(Modifier.fillMaxWidth(), "UYUMLULUK VE NOTLAR") {
            Text(
                "HayalOS, Android TV ve Google TV tabanlı cihazlar için tasarlanmıştır. Kullanılabilen işlevler cihazın Android sürümüne, üretici kısıtlamalarına ve verilen sistem izinlerine göre değişebilir. Bir özellik cihazında görünmüyorsa cihazın bu özelliği desteklememesi mümkün olabilir.",
                color = Ink.muted,
                fontSize = 11.sp
            )
        }

        Panel(Modifier.fillMaxWidth(), "AÇIK KAYNAK VE KATKI") {
            Text(
                "Projenin kaynak kodunu, sürüm geçmişini ve geliştirme çalışmalarını GitHub deposunda inceleyebilirsin. Hata bildirimi ve geliştirme önerileri için İletişim bölümündeki bağlantıyı kullan.",
                color = Ink.muted,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
fun HayalContactPage(onBack: () -> Unit) {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PageHeader("İLETİŞİM", "Öneri, hata bildirimi ve proje bağlantıları", onBack)
        Panel(Modifier.fillMaxWidth(), "Geri bildirim gönder") {
            Text("Bir hata bulduğunda cihaz modelini, Android sürümünü, hangi ekranda olduğunu ve tekrar etme adımlarını yaz. Ekran görüntüsü eklemek sorunun daha hızlı çözülmesini sağlar.", color = Ink.text, fontSize = 12.sp)
            GlassButton("GitHub hata bildirimi / öneri", Icons.Rounded.OpenInNew) { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/yataypak/HayalOSLauncher/issues/new"))) } }
            GlassButton("HayalOS kaynak kodu", Icons.Rounded.Code) { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/yataypak/HayalOSLauncher"))) } }
        }
        Panel(Modifier.fillMaxWidth(), "Bildirimde bulunurken") { Text("• Cihaz markası ve modeli\n• Android / Google TV sürümü\n• Sorunun görüldüğü tema veya ayar\n• Beklenen davranış ve gerçekleşen sonuç\n• Varsa hata mesajı ve ekran görüntüsü", color = Ink.muted, fontSize = 11.sp) }
    }
}