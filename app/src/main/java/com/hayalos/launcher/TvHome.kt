package com.hayalos.launcher

import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.hayalos.launcher.service.HayalNotificationListener
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * One consistent 16:9 TV home, replacing the old collection of phone-like theme layouts.
 * Navigation, spotlight, app rails, widgets and dock follow the remote-first TV Launcher pattern.
 */
@Composable
fun ReferenceTvHome(ui: UiCtx, theme: AppTheme) {
    // Ana ekranın tüm TV temalarında tek referans tasarımını kullan.
    MosaicTvHome(ui, theme)
}

@Composable
private fun CompactStatusChip(
    label: String,
    value: String,
    width: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    iconOnly: Boolean = false,
    leading: @Composable (Boolean) -> Unit
) {
    val hues = LocalTheme.current.hues
    FocusBox(Modifier.width(width).height(if (iconOnly) 18.dp else 38.dp), RoundedCornerShape(12.dp), onClick = onClick) { focused ->
        Row(
            Modifier.fillMaxSize()
                .clip(RoundedCornerShape(12.dp))
                .background(if (focused) hues.a.copy(alpha = 0.18f) else Color(0x99131F30))
                .border(1.dp, if (focused) hues.a.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.10f), RoundedCornerShape(12.dp))
                .padding(horizontal = if (iconOnly) 0.dp else 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            leading(focused)
            if (!iconOnly) Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                Text(label, color = if (focused) hues.a else Color(0xFF90A2B9), fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(value, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun CompactStatusStrip(ui: UiCtx, compact: Boolean, narrow: Boolean = false, ultraCompact: Boolean = false) {
    var showQuickSettings by remember { mutableStateOf(false) }
    val hues = LocalTheme.current.hues
    val context = LocalContext.current
    val now = rememberNow(1000L)
    val weather = ui.live.weather
    val fxItems = ui.live.exchangeFeed.items
    var fxIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(fxItems) {
        fxIndex = 0
        if (fxItems.size > 1) {
            while (true) {
                delay(3500L)
                fxIndex = (fxIndex + 1) % fxItems.size
            }
        }
    }
    val fx = fxItems.getOrNull(fxIndex)
    val fxLabel = fx?.title?.take(if (narrow) 6 else 10) ?: "PİYASA"
    val prayerCity = remember(context) { Cities[PrayerPrefs.city(context)] }
    val nextPrayer = remember(now, prayerCity) { Prayer.next(prayerCity, now) }
    val timeText = remember(now) { SimpleDateFormat("HH:mm", Locale("tr")).format(Date(now)) }
    val dateText = remember(now) { SimpleDateFormat("dd MMM", Locale("tr")).format(Date(now)) }
    val weatherValue = weather?.let { "${it.temp}°C" } ?: if (ui.live.weatherFailed) "Veri yok" else "Bekleniyor"
    val fxValue = fx?.detail?.takeIf { it.isNotBlank() }?.take(if (narrow) 6 else 13)
        ?: fx?.title?.takeIf { it.isNotBlank() }?.take(if (narrow) 6 else 13)
        ?: if (!ui.cfg.moduleFinance.value || !ui.cfg.wExchange.value) "Kapalı"
        else if (ui.live.exchangeFeed.error != null) "Veri yok" else "Yükleniyor"
    val prayerValue = nextPrayer?.let {
        if (narrow) Prayer.fmt(it.millis) else "${it.name} ${Prayer.fmt(it.millis)}"
    } ?: "Vakit bilgisi yok"
    var showWeatherForecast by remember { mutableStateOf(false) }
    var selectedWeatherDays by rememberSaveable { mutableIntStateOf(5) }
    val widths = when {
        ultraCompact -> listOf(23.dp, 23.dp, 25.dp, 24.dp)
        narrow -> listOf(43.dp, 45.dp, 54.dp, 43.dp)
        compact -> listOf(62.dp, 66.dp, 82.dp, 66.dp)
        else -> listOf(76.dp, 82.dp, 98.dp, 78.dp)
    }
    if (showQuickSettings) QuickSettingsDialog(ui) { showQuickSettings = false }
    if (showWeatherForecast) {
        Dialog(onDismissRequest = { showWeatherForecast = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Column(
                Modifier.fillMaxWidth(.90f).widthIn(max = 980.dp).clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF17283B), Color(0xFF101824), Color(0xFF172235))))
                    .border(1.dp, Color(0x66FFC857), RoundedCornerShape(22.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("HAVA DURUMU", color = Color(0xFFFFD36F), fontSize = 14.sp, fontWeight = FontWeight.Black)
                        Text("${ui.city.name} • Günlük tahmin", color = Color(0xFF9FB0C5), fontSize = 9.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    FocusBox(Modifier.size(34.dp), RoundedCornerShape(10.dp), onClick = { showWeatherForecast = false }) { focused ->
                        Icon(Icons.Rounded.Close, "Kapat", tint = if (focused) Color(0xFFFFD36F) else Color.White, modifier = Modifier.size(18.dp))
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf(5, 15, 30).forEach { days ->
                        FocusBox(Modifier.weight(1f).height(34.dp), RoundedCornerShape(10.dp),
                            selected = selectedWeatherDays == days,
                            onClick = { selectedWeatherDays = days }) { focused ->
                            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))
                                .background(if (selectedWeatherDays == days) Color(0x334FC7D8) else Color.White.copy(alpha = .045f)),
                                contentAlignment = Alignment.Center) {
                                Text("$days GÜN", color = if (focused || selectedWeatherDays == days) Color(0xFFFFD36F) else Color(0xFFD5E0ED),
                                    fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                WeatherPanel(ui, Modifier.fillMaxWidth().height(if (selectedWeatherDays == 5) 188.dp else 218.dp),
                    forecast = true, forecastDays = selectedWeatherDays.coerceAtMost(15), editable = false)
                if (selectedWeatherDays == 30) {
                    Text("Bilgi: Ücretsiz hava durumu kaynağı günlük tahmini en fazla 15 gün için sağlıyor. 30 günlük görünümde yalnızca mevcut 15 günlük tahmin gösterilir; kalan günler için kesin veri üretilmez.",
                        color = Color(0xFF9FB0C5), fontSize = 9.sp)
                }
            }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (ultraCompact) 2.dp else 4.dp)) {
        CompactStatusChip("HAVA", weatherValue, widths[0], iconOnly = ultraCompact, onClick = { showWeatherForecast = true }) { focused ->
            if (weather != null) AnimatedWeatherGlyph(weather.code, if (focused) hues.a else Color(0xFF8CD8FF),
                Modifier.size(if (ultraCompact) 16.dp else if (narrow) 19.dp else 22.dp), windy = weather.wind >= 25)
            else Text("°", color = if (focused) hues.a else Color(0xFF8CD8FF), fontSize = if (ultraCompact) 14.sp else if (narrow) 17.sp else 21.sp, fontWeight = FontWeight.Light)
        }
        CompactStatusChip(fxLabel, fxValue, widths[1], iconOnly = ultraCompact, onClick = { ui.go("control") }) { focused ->
            Text(fx?.title?.take(1) ?: "₺", color = if (focused) hues.a else Color(0xFF8CE0B5), fontSize = if (ultraCompact) 13.sp else if (narrow) 17.sp else 20.sp, fontWeight = FontWeight.Bold)
        }
        CompactStatusChip("NAMAZ", prayerValue, widths[2], iconOnly = ultraCompact, onClick = { ui.go("prayer_settings") }) { focused ->
            Text("☪", color = if (focused) hues.a else Color(0xFFFFD58A), fontSize = if (ultraCompact) 14.sp else if (narrow) 17.sp else 20.sp, fontWeight = FontWeight.Bold)
        }
        CompactStatusChip("SAAT", dateText, widths[3], iconOnly = ultraCompact, onClick = { ui.go("settings") }) { focused ->
            Text(if (ultraCompact) timeText.take(2) else timeText, color = if (focused) hues.a else Color.White, fontSize = if (ultraCompact) 7.sp else if (narrow) 10.sp else 12.sp, fontWeight = FontWeight.Bold)
        }
        DeviceQuickChip(Icons.Rounded.Wifi, "Wi-Fi", compact = narrow, ultraCompact = ultraCompact) { showQuickSettings = true }
        DeviceQuickChip(Icons.Rounded.Bluetooth, "Bluetooth", compact = narrow, ultraCompact = ultraCompact) { showQuickSettings = true }
        DeviceQuickChip(Icons.Rounded.VolumeUp, "Ses", compact = narrow, ultraCompact = ultraCompact) { showQuickSettings = true }
        FocusBox(Modifier.size(if (ultraCompact) 23.dp else if (narrow) 27.dp else 38.dp), RoundedCornerShape(12.dp), onClick = { ui.go("notif") }) { focused ->
            Box(
                Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))
                    .background(if (focused) hues.a.copy(alpha = 0.18f) else Color(0x99131F30))
                    .border(1.dp, if (focused) hues.a.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.10f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Notifications, null, tint = if (focused) hues.a else Color.White, modifier = Modifier.size(if (ultraCompact) 14.dp else if (narrow) 17.dp else 20.dp))
                if (ui.live.notifCount > 0) {
                    Box(Modifier.align(Alignment.TopEnd).padding(if (ultraCompact) 1.dp else 3.dp).size(if (ultraCompact) 5.dp else 11.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFFFF5268)), contentAlignment = Alignment.Center) {
                        if (!ultraCompact) Text(if (ui.live.notifCount > 9) "9+" else ui.live.notifCount.toString(), color = Color.White, fontSize = 6.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceQuickChip(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, compact: Boolean = false, ultraCompact: Boolean = false, onClick: () -> Unit) {
    val hues = LocalTheme.current.hues
    FocusBox(Modifier.size(if (ultraCompact) 23.dp else if (compact) 27.dp else 34.dp), RoundedCornerShape(10.dp), onClick = onClick) { focused ->
        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)).background(if (focused) hues.a.copy(alpha = .22f) else Color(0x99131F30)).border(1.dp, if (focused) hues.a else Color.White.copy(alpha = .12f), RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, tint = if (focused) hues.a else Color.White, modifier = Modifier.size(if (ultraCompact) 14.dp else if (compact) 16.dp else 19.dp))
        }
    }
}

@Composable
private fun UbuntuDockAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean = false,
    onClick: () -> Unit
) {
    val hues = LocalTheme.current.hues
    FocusBox(Modifier.fillMaxWidth().height(42.dp), RoundedCornerShape(13.dp), onClick = onClick) { focused ->
        val active = selected || focused
        Row(
            Modifier.fillMaxSize()
                .clip(RoundedCornerShape(13.dp))
                .background(if (active) hues.a.copy(alpha = 0.17f) else Color.Transparent)
                .border(1.dp, if (active) hues.a.copy(alpha = 0.48f) else Color.Transparent, RoundedCornerShape(13.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.width(3.dp).fillMaxHeight().clip(RoundedCornerShape(4.dp))
                .background(if (active) hues.a else Color.Transparent))
            Column(
                Modifier.weight(1f).fillMaxHeight().padding(vertical = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(icon, null, tint = if (active) hues.a else if (LocalTheme.current.light) Color(0xFF455468) else Color(0xFFD5DFEC), modifier = Modifier.size(17.dp))
                Text(label, color = if (active) (if (LocalTheme.current.light) Color(0xFF1C2938) else Color.White) else if (LocalTheme.current.light) Color(0xFF526174) else Color(0xFF9EACC0), fontSize = 6.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
            }
        }
    }
}

@Composable
private fun UbuntuSideDock(ui: UiCtx, modifier: Modifier = Modifier) {
    val hues = LocalTheme.current.hues
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("hayalos_side_dock", android.content.Context.MODE_PRIVATE) }
    var hidden by rememberSaveable { mutableStateOf(false) }
    val reopenMenuFocus = remember { FocusRequester() }
    var showTimer by rememberSaveable { mutableStateOf(false) }
    var autoHideSeconds by remember { mutableIntStateOf(prefs.getInt("autoHideSeconds", 0).coerceIn(0, 300)) }

    LaunchedEffect(hidden, autoHideSeconds) {
        if (hidden) {
            // Menü kapatıldığında odak kaybolmasın; kumanda ile tekrar açılacak
            // dar menü düğmesine otomatik odaklan.
            delay(80L)
            runCatching { reopenMenuFocus.requestFocus() }
        } else if (autoHideSeconds > 0) {
            delay(autoHideSeconds * 1000L)
            hidden = true
        }
    }

    if (showTimer) {
        Dialog(onDismissRequest = { showTimer = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Column(Modifier.width(310.dp).clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF172438)).border(1.dp, hues.a.copy(alpha = .5f), RoundedCornerShape(20.dp))
                .padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Yan menü otomatik gizleme", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("Menü açıldıktan sonra ne zaman gizlensin?", color = Color(0xFFB9C7DA), fontSize = 10.sp)
                listOf(0 to "Kapalı • Elle gizle", 15 to "15 saniye", 30 to "30 saniye", 60 to "1 dakika", 300 to "5 dakika").forEach { (seconds, label) ->
                    FocusBox(Modifier.fillMaxWidth().height(36.dp), RoundedCornerShape(10.dp), onClick = {
                        prefs.edit().putInt("autoHideSeconds", seconds).apply()
                        autoHideSeconds = seconds
                        showTimer = false
                    }) { focused ->
                        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))
                            .background(if (focused) hues.a.copy(alpha = .22f) else Color.White.copy(alpha = .05f))
                            .padding(horizontal = 10.dp), contentAlignment = Alignment.CenterStart) {
                            Text(label, color = Color.White, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }

    if (hidden) {
        // 22 dp'lik küçük tutamak TV'de odağa tekrar ulaşmayı zorlaştırıyordu.
        // Tam boy, geniş ve otomatik odaklanan açma alanı kumanda erişimini korur.
        FocusBox(
            Modifier.padding(start = 2.dp).width(42.dp).fillMaxHeight()
                .focusRequester(reopenMenuFocus),
            RoundedCornerShape(topEnd = 14.dp, bottomEnd = 14.dp),
            onClick = { hidden = false }
        ) { focused ->
            Column(
                Modifier.fillMaxSize().clip(RoundedCornerShape(topEnd = 14.dp, bottomEnd = 14.dp))
                    .background(if (focused) hues.a.copy(alpha = .30f) else Color(0xCC111C2B))
                    .border(1.dp, if (focused) hues.a else hues.a.copy(alpha = .38f), RoundedCornerShape(topEnd = 14.dp, bottomEnd = 14.dp)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.Menu, "Yan menüyü göster", tint = Color.White, modifier = Modifier.size(19.dp))
                Text("MENÜ", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Bold)
            }
        }
    } else {
        Column(modifier.width(82.dp).fillMaxHeight()
            .clip(RoundedCornerShape(22.dp))
            .background(if (LocalTheme.current.light) Brush.verticalGradient(listOf(Color(0xFFF5F7FA), Color(0xFFE7EDF3))) else Brush.verticalGradient(listOf(Color(0xEE202D40), Color(0xE9111C2B), Color(0xD908111E))))
            .border(1.dp, hues.a.copy(alpha = 0.32f), RoundedCornerShape(22.dp))
            .padding(horizontal = 6.dp, vertical = 9.dp).focusGroup(),
            verticalArrangement = Arrangement.spacedBy(5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center) {
                HLogo(30.dp)
                FocusBox(Modifier.size(22.dp), RoundedCornerShape(7.dp), onClick = { hidden = true },
                    onLongClick = { showTimer = true }) { focused ->
                    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(7.dp))
                        .background(if (focused) hues.a.copy(alpha = .25f) else Color.White.copy(alpha = .06f)),
                        contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, "Yan menüyü gizle • Uzun bas: süre ayarı",
                            tint = Color.White, modifier = Modifier.size(13.dp))
                    }
                }
            }
            UbuntuDockAction("ANA", Icons.Rounded.Home, selected = true) { ui.go("home") }
            UbuntuDockAction("CANLI TV", Icons.Rounded.LiveTv) { ui.go("iptv") }
            UbuntuDockAction("UYGULAMALAR", Icons.Rounded.Apps) { ui.goApps("Tümü") }
            // HayApp Center menüde hazırlanmış bir yer tutucudur; henüz etkin değildir.
            Box(
                Modifier.fillMaxWidth().height(42.dp).clip(RoundedCornerShape(13.dp))
                    .background(Color.White.copy(alpha = .035f))
                    .border(1.dp, Color.White.copy(alpha = .07f), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Icon(Icons.Rounded.Apps, null, tint = Color(0xFF7F8DA1).copy(alpha = .75f), modifier = Modifier.size(16.dp))
                    Text("HAYAPP CENTER", color = Color(0xFF8997AA), fontSize = 5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text("YAKINDA", color = Color(0xFF68778B), fontSize = 5.sp, maxLines = 1)
                }
            }
            UbuntuDockAction("OYUN", Icons.Rounded.SportsEsports) { ui.go("games") }
            Spacer(Modifier.weight(1f))
            UbuntuDockAction("AYAR", Icons.Rounded.Settings) { ui.go("settings") }
        }
    }
}


@Composable
private fun ActiveMediaRail(ui: UiCtx, mediaItems: List<MobileMediaContent>, compact: Boolean) {
    val context = LocalContext.current
    // Farklı medya uygulamaları aynı içerik kimliğini kullanabilir.
    // Kart kimliğini paket + içerik kimliğiyle oluştur ve listeyi tekilleştir.
    val uniqueMediaItems = mediaItems.distinctBy { it.packageName + "|" + it.id }
    if (uniqueMediaItems.isEmpty()) return
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text("ŞU AN İZLENENLER VE SON OYNATILANLAR", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            items(uniqueMediaItems, key = { "active-${it.packageName}-${it.id}" }) { item ->
                val app = ui.apps.firstOrNull { it.pkg == item.packageName }
                FocusBox(
                    Modifier.width(if (compact) 104.dp else 124.dp).height(if (compact) 132.dp else 150.dp),
                    RoundedCornerShape(12.dp),
                    onClick = {
                        if (app != null) ui.open(app) else runCatching {
                            launchPkg(context, item.packageName)
                        }
                    }
                ) { focused ->
                    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))
                        .background(if (focused) Color(0xFF24364F) else Color(0xFF111D2E))
                        .border(if (focused) 2.dp else 1.dp, if (focused) Color(0xFFB7C8FF) else Color(0x557B9CC4), RoundedCornerShape(12.dp))) {
                        if (app != null) Image(app.icon, app.label, Modifier.align(Alignment.Center).size(38.dp))
                        val artwork: Any? = item.artBitmap ?: item.artUri.takeIf { it.isNotBlank() }
                        if (artwork != null) AsyncImage(model = artwork, contentDescription = item.title, modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xF0000000)))))
                        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(7.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            if (item.playing) Text("ŞİMDİ OYNATIYOR", color = Color(0xFFFFD36F), fontSize = 7.sp, fontWeight = FontWeight.Bold)
                            Text(item.title, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(item.appName, color = Color(0xFFCAD6E8), fontSize = 7.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

/**
 * HayalOS TV — tek, kumanda odaklı ana ekran mimarisi.
 * Eski tema ekranlarından bağımsız yeni yerleşim: geniş spotlight,
 * sağ hızlı erişim paneli ve altta uygulama rafı.
 */
@Composable
private fun IptvCatalogRail(
    ui: UiCtx,
    catalog: List<IptvHomeItem>,
    kind: String,
    heading: String,
    compact: Boolean
) {
    // Bazı IPTV listeleri aynı kanal/film kimliğini birden fazla kez yayınlayabilir.
    // LazyRow anahtarları benzersiz olmalı; aksi halde Compose çalışma anında çöker.
    val entries = catalog.asSequence()
        .filter { it.kind == kind }
        .distinctBy { it.sourceId + "|" + it.id }
        .take(15)
        .toList()
    if (entries.isEmpty()) return
    val poster = kind == "movie" || kind == "series"
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(heading, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            items(entries, key = { "iptv-${it.sourceId}-${it.id}" }) { entry ->
                FocusBox(
                    Modifier.width(if (poster) if (compact) 76.dp else 88.dp else if (compact) 94.dp else 108.dp)
                        .height(if (poster) if (compact) 92.dp else 106.dp else if (compact) 66.dp else 76.dp),
                    RoundedCornerShape(11.dp),
                    onClick = { ui.go("iptv") }
                ) { focused ->
                    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(11.dp))
                        .background(if (focused) Color(0xFF24364F) else Color(0xFF111D2E))
                        .border(if (focused) 2.dp else 1.dp, if (focused) Color(0xFFB7C8FF) else Color(0x557B9CC4), RoundedCornerShape(11.dp))) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(if (kind == "live") "CANLI TV" else "HAYALOS", color = Color(0xFF9EACC0), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                        if (entry.logo.isNotBlank()) {
                            AsyncImage(
                                model = entry.logo,
                                contentDescription = entry.title,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = if (poster) androidx.compose.ui.layout.ContentScale.Crop else androidx.compose.ui.layout.ContentScale.Fit
                            )
                        }
                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xF0000000)))))
                        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(entry.title, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(entry.group.ifBlank { entry.sourceName }, color = Color(0xFFCAD6E8), fontSize = 7.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PublishedContentRail(ui: UiCtx, compact: Boolean) {
    val context = LocalContext.current
    val mobile = !context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
    var programs by remember { mutableStateOf(emptyList<TvContentItem>()) }
    var mobileItems by remember { mutableStateOf(emptyList<MobileMediaContent>()) }
    var iptvCatalog by remember { mutableStateOf(emptyList<IptvHomeItem>()) }
    var posterOverrides by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var permissionGranted by remember { mutableStateOf(false) }
    var mobileMediaAccess by remember { mutableStateOf(false) }
    LaunchedEffect(context, mobile) {
        // Ana ekranın ilk karesi çizildikten sonra içerik kaynaklarını tara.
        delay(650L)
        // Üretici TV yazılımı bildirim köprüsünü ayırmış olabilir.
        // Kullanıcı erişimi önceden verdiyse medya oturumlarını okumadan önce yeniden bağlanmayı iste.
        HayalNotificationListener.rebindIfAllowed(context)
        while (true) {
            try {
            if (mobile) {
                runCatching {
                    withContext(Dispatchers.IO) { MobileMediaContentRepository.refresh(context) }
                }.getOrNull()?.let { snapshot ->
                    mobileMediaAccess = snapshot.listenerAccess
                    // Medya uygulaması launcher kataloğunda görünmese bile Android'in yayınladığı oturumu göster.
                    mobileItems = snapshot.items
                }
                programs = emptyList()
                permissionGranted = false
            } else {
                // TV Provider erişimi çoğu üretici cihazında sistem-imzalı izin gerektirir.
                // Bu nedenle aktif medya oturumlarını da oku.
                permissionGranted = runCatching {
                    context.checkSelfPermission("android.permission.READ_TV_LISTINGS") == PackageManager.PERMISSION_GRANTED
                }.getOrDefault(false)
                runCatching {
                    withContext(Dispatchers.IO) { MobileMediaContentRepository.refresh(context) }
                }.getOrNull()?.let { snapshot ->
                    mobileMediaAccess = snapshot.listenerAccess
                    mobileItems = snapshot.items
                }
                programs = if (permissionGranted) runCatching {
                    withContext(Dispatchers.IO) { TvContentRepository.readPublishedPrograms(context) }
                }.getOrDefault(emptyList()) else emptyList()
            }
            // Bozuk/erişilemeyen IPTV önbelleği ana ekranın Compose görevini düşürmemeli.
            iptvCatalog = runCatching {
                withContext(Dispatchers.IO) { IptvHomeContentRepository.read(context) }
            }.getOrDefault(emptyList())
            } catch (cancel: kotlinx.coroutines.CancellationException) {
                throw cancel
            } catch (_: Exception) {
                // Bir üretici medya servisi veya bozuk kaynak kaydı ana ekranı çökertmesin.
            }
            delay(if (mobile) 6_000L else 20_000L)
        }
    }

    // Bazı TV Provider uygulamaları farklı satırlara aynı içerik kimliğini verebilir.
    // LazyRow için kimlikleri tekilleştir; yinelenen anahtar Compose çökmesine yol açabilir.
    val ranked = programs.distinctBy { it.id }.sortedWith(
        compareByDescending<TvContentItem> { ui.store.counts[it.packageName] ?: 0 }
            .thenByDescending { it.lastEngagement }
    ).take(15)
    // Medya sağlayıcıları aynı kimliği birden fazla kez döndürebilir.
    // LazyRow anahtar çakışmasını önlemek için sıralamadan önce tekilleştir.
    val recentMobile = mobileItems.distinctBy { it.id }.sortedWith(
        compareByDescending<MobileMediaContent> { it.playing }
            .thenByDescending { it.lastPlayedAt }
    ).take(15)

    // TV uygulamaları poster paylaşmadığında oynatılan başlık için herkese açık mağaza
    // görseli ara. Sonuçlar yerel önbelleğe alınır; ana ekran çizimini bekletmez.
    LaunchedEffect(
        context,
        ranked.map { "${it.id}|${it.title}|${it.posterUri}" },
        recentMobile.map { "${it.id}|${it.title}|${it.artUri}" }
    ) {
        try {
            val requests = buildList {
                ranked.filter { it.posterUri.isBlank() }.forEach { add("tv:${it.id}" to it.title) }
                recentMobile.filter { item ->
                    item.artUri.isBlank() && ui.apps.any { it.pkg == item.packageName && it.kind == Kind.VIDEO }
                }.forEach { add("media:${it.id}" to it.title) }
            }.distinctBy { it.second.trim().lowercase(Locale.ROOT) }.take(15)
            val resolved = withContext(Dispatchers.IO) {
                requests.mapNotNull { (key, title) ->
                    runCatching { HayalPosterRepository.findPoster(context, title) }
                        .getOrNull()?.let { key to it }
                }.toMap()
            }
            if (resolved.isNotEmpty()) posterOverrides = posterOverrides + resolved
        } catch (cancel: kotlinx.coroutines.CancellationException) {
            throw cancel
        } catch (_: Exception) {
            // Poster servisi erişilemezse mevcut gerçek medya kartları gösterilmeye devam eder.
        }
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (mobile) "UYGULAMALARINDAN SON İÇERİKLER" else "UYGULAMALARINDAN İÇERİKLER",
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp
            )
            Spacer(Modifier.weight(1f))
            Text(
                when {
                    mobile && recentMobile.isNotEmpty() -> "${recentMobile.size} kayıt"
                    mobile && mobileMediaAccess -> "Oynatma bekleniyor"
                    mobile -> "Medya erişimi gerekli"
                    permissionGranted -> "${ranked.size} içerik"
                    recentMobile.isNotEmpty() -> "${recentMobile.size} oynatma"
                    mobileMediaAccess -> "Oynatma bekleniyor"
                    else -> "Medya erişimi gerekli"
                },
                color = Color(0xFF9EACC0),
                fontSize = 8.sp
            )
        }

        if (mobile || (ranked.isEmpty() && recentMobile.isNotEmpty())) {
            if (recentMobile.isEmpty()) {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        if (mobileMediaAccess) {
                            if (mobile) "Bir video veya müzik uygulamasında içerik oynat. Uygulama Android medya oturumu ya da medya bildirimi yayınladığında son içerik burada görünür."
                            else "Bir TV uygulamasında video oynat. Uygulama Android medya oturumu veya medya bildirimi yayınladığında içerik burada görünür."
                        } else {
                            "İzlenen içerikleri ve uygulamaların paylaştığı kapakları göstermek için HayalOS Bildirim Köprüsü erişimini aç."
                        },
                        color = Color(0xFF9EACC0),
                        fontSize = 9.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!mobileMediaAccess) {
                        GlassButton("Medya erişimini aç", Icons.Rounded.Notifications) {
                            ui.go("notif")
                        }
                    }
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    items(recentMobile, key = { it.id }) { item ->
                        val app = ui.apps.firstOrNull { it.pkg == item.packageName }
                        FocusBox(
                            Modifier.width(if (compact) 128.dp else 154.dp)
                                .height(if (compact) 156.dp else 184.dp),
                            RoundedCornerShape(12.dp),
                            onClick = {
                                if (app != null) ui.open(app) else {
                                    runCatching {
                                        launchPkg(context, item.packageName)
                                    }
                                }
                            }
                        ) { focused ->
                            Box(
                                Modifier.fillMaxSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (focused) Color(0xFF24364F) else Color(0xFF111D2E))
                                    .border(
                                        if (focused) 2.dp else 1.dp,
                                        if (focused) Color(0xFFB7C8FF) else Color(0x557B9CC4),
                                        RoundedCornerShape(12.dp)
                                    )
                            ) {
                                val artwork: Any? = item.artBitmap
                                    ?: posterOverrides["media:${item.id}"]
                                    ?: item.artUri.takeIf { it.isNotBlank() }
                                // Uzak kapak adresi açılamazsa uygulama simgesi altta kalır.
                                if (app != null) {
                                    Image(
                                        app.icon,
                                        app.label,
                                        Modifier.align(Alignment.Center).size(38.dp)
                                    )
                                }
                                if (artwork != null) {
                                    AsyncImage(
                                        model = artwork,
                                        contentDescription = item.title,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                    )
                                }
                                Box(
                                    Modifier.fillMaxSize()
                                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xF0000000))))
                                )
                                Column(
                                    Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(7.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    if (item.playing) {
                                        Text("ŞİMDİ OYNATIYOR", color = Color(0xFFFFD36F), fontSize = 7.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Text(
                                        item.title,
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        item.appName,
                                        color = Color(0xFFCAD6E8),
                                        fontSize = 7.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (item.durationMs > 0L) {
                                        val progress = (item.positionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
                                        Box(
                                            Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(3.dp))
                                                .background(Color(0x668B9AAF))
                                        ) {
                                            Box(
                                                Modifier.fillMaxWidth(progress).height(3.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(Color(0xFFFFD36F))
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Text(
                    "Gösterilenler uygulamaların Android'e verdiği oynatma bilgisidir; tam film/dizi kataloğu değildir.",
                    color = Color(0xFF788BA5),
                    fontSize = 8.sp,
                    maxLines = 2
                )
            }
        } else if (ranked.isEmpty()) {
            Text(
                if (mobileMediaAccess) "Henüz içerik oynatılmadı. Bir TV uygulamasında video başlat; desteklenen medya oturumları burada görünecek."
                else "TV uygulamalarının tüm katalogları Android tarafından üçüncü taraf başlatıcılara açılmaz. Oynatma bilgileri için Bildirim Köprüsü erişimini etkinleştir.",
                color = Color(0xFF9EACC0),
                fontSize = 9.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)
            )
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                items(ranked, key = { it.id }) { program ->
                    val app = ui.apps.firstOrNull { it.pkg == program.packageName }
                    FocusBox(
                        Modifier.width(if (compact) 116.dp else 142.dp).height(if (compact) 142.dp else 170.dp),
                        RoundedCornerShape(12.dp),
                        onClick = {
                            val launched = runCatching {
                                if (program.intentUri.isBlank()) error("Bu içerik için doğrudan açma bağlantısı yok.")
                                val intent = Intent.parseUri(program.intentUri, Intent.URI_INTENT_SCHEME)
                                context.startActivity(intent)
                            }.isSuccess
                            if (!launched) {
                                if (app != null) ui.open(app)
                                else runCatching {
                                    launchPkg(context, program.packageName)
                                }
                            }
                        }
                    ) { focused ->
                        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))
                            .background(if (focused) Color(0xFF24364F) else Color(0xFF111D2E))
                            .border(if (focused) 2.dp else 1.dp, if (focused) Color(0xFFB7C8FF) else Color(0x557B9CC4), RoundedCornerShape(12.dp))) {
                            // Poster yüklenemezse boş kart yerine uygulama simgesi görünür.
                            if (app != null) {
                                Image(app.icon, app.label, Modifier.align(Alignment.Center).size(34.dp))
                            }
                            if (program.posterUri.isNotBlank()) {
                                AsyncImage(
                                    model = posterOverrides["tv:${program.id}"] ?: program.posterUri,
                                    contentDescription = program.title,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                )
                            }
                            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xF0000000)))))
                            Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(7.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(program.title, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(app?.label ?: program.packageName.substringAfterLast('.'), color = Color(0xFFCAD6E8), fontSize = 7.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
        IptvCatalogRail(ui, iptvCatalog, "movie", "FİLM KÜTÜPHANESİ", compact)
        IptvCatalogRail(ui, iptvCatalog, "series", "DİZİ KÜTÜPHANESİ", compact)
        IptvCatalogRail(ui, iptvCatalog, "live", "CANLI TV KANALLARI", compact)
    }
}

@Composable
private fun HayalTvHome(ui: UiCtx, theme: AppTheme) {
    val context = LocalContext.current
    val apps = (ui.favorites + ui.top + ui.recents + ui.apps).distinctBy { it.pkg }.take(12)
    val featured = ui.top.firstOrNull() ?: ui.favorites.firstOrNull() ?: ui.apps.firstOrNull()
    val media = ui.live.media
    val videoApps = ui.apps.filter { it.kind == Kind.VIDEO }
        .sortedWith(compareByDescending<TvApp> { ui.store.counts[it.pkg] ?: 0 }.thenByDescending { ui.store.last[it.pkg] ?: 0L })
    val musicApps = ui.apps.filter { it.kind == Kind.MUSIC }
        .sortedWith(compareByDescending<TvApp> { ui.store.counts[it.pkg] ?: 0 }.thenByDescending { ui.store.last[it.pkg] ?: 0L })
    var noticeTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { noticeTick++; delay(2500L) } }
    val providerNotices = remember(noticeTick) { HayalNotificationListener.items.toList() }
    

    var mobileNavVisible by rememberSaveable { mutableStateOf(true) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxHeight < 760.dp
        val mobile = maxWidth < 600.dp
        val headerHeight = if (compact) 48.dp else 62.dp
        val navWidth = if (mobile) 116.dp else if (compact) 132.dp else 166.dp
        Column(
            Modifier.fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF0B1528), Color(0xFF070D19), Color(0xFF030711))))
                .padding(horizontal = if (compact) 12.dp else 20.dp, vertical = if (compact) 6.dp else 10.dp)
        ) {
            // Üst durum çubuğu: logo, saat/tarih, namaz ve Kur'an kısayolu.
            Row(
                Modifier.fillMaxWidth().height(headerHeight).padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (mobile && !mobileNavVisible) {
                    GlassButton("Menü", Icons.Rounded.Menu, Modifier.height(32.dp)) { mobileNavVisible = true }
                    Spacer(Modifier.width(6.dp))
                }
                Spacer(Modifier.width(4.dp))
                if (widgetEnabled(ui.cfg, "clock")) ClockBlock(ui, if (compact) 25.sp else 32.sp, dateSize = if (compact) 8.sp else 10.sp)
                Spacer(Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(greeting(), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    Text("HayalOS TV deneyimine hoş geldin", color = Color(0xFF9AAAC0), fontSize = 8.sp)
                }
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.width(10.dp))
                StatusIcons(ui)
                Spacer(Modifier.width(7.dp))
            }

            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 16.dp)) {
                // Solda sabit TV gezinme menüsü.
                if (!mobile || mobileNavVisible) Column(
                    Modifier.width(navWidth).fillMaxHeight()
                        .clip(RoundedCornerShape(19.dp))
                        .background(Color(0x99101B2D))
                        .padding(horizontal = 8.dp, vertical = if (compact) 8.dp else 12.dp)
                        .focusGroup(),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 9.dp)
                ) {
                    Box(Modifier.fillMaxWidth().height(if (compact) 44.dp else 52.dp), contentAlignment = Alignment.Center) {
                        HLogo(if (compact) 32.dp else 38.dp)
                    }
                    GlassButton("Ana Ekran", Icons.Rounded.Home, Modifier.fillMaxWidth().height(if (compact) 38.dp else 46.dp), selected = true) { ui.go("home") }
                    GlassButton("Canlı TV", Icons.Rounded.LiveTv, Modifier.fillMaxWidth().height(if (compact) 38.dp else 46.dp)) { ui.go("iptv") }
                    GlassButton("Oyunlar", Icons.Rounded.SportsEsports, Modifier.fillMaxWidth().height(if (compact) 38.dp else 46.dp)) { ui.go("games") }
                    GlassButton("Uygulamalar", Icons.Rounded.Apps, Modifier.fillMaxWidth().height(if (compact) 38.dp else 46.dp)) { ui.goApps("Tümü") }
                    GlassButton("Favoriler", Icons.Rounded.Star, Modifier.fillMaxWidth().height(if (compact) 38.dp else 46.dp)) { ui.goApps("Favoriler") }
                    Spacer(Modifier.weight(1f))
                    GlassButton("Ayarlar", Icons.Rounded.Settings, Modifier.fillMaxWidth().height(if (compact) 38.dp else 46.dp)) { ui.go("settings") }
                    if (mobile) {
                        GlassButton("Menüyü kapat", Icons.Rounded.Close, Modifier.fillMaxWidth().height(34.dp)) { mobileNavVisible = false }
                    }
                }

                Column(
                    Modifier.weight(1f).fillMaxHeight().focusGroup(),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 9.dp)
                ) {
                    // Sinematik ana afiş: medya oturumu varsa gerçek albüm/film görseli kullanılır.
                    FocusBox(
                        Modifier.fillMaxWidth().weight(1.55f),
                        RoundedCornerShape(22.dp),
                        onClick = {
                            val playingApp = media?.let { m -> ui.apps.firstOrNull { it.pkg == m.packageName } }
                            if (playingApp != null) ui.open(playingApp)
                            else if (featured != null) ui.open(featured)
                            else ui.goApps("Tümü")
                        }
                    ) { focused ->
                        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(22.dp)).background(Color(0xFF17263B))) {
                            if (media?.art != null) {
                                Image(media.art, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                            } else {
                                if (featured != null) {
                                    Box(Modifier.align(Alignment.TopEnd).padding(16.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xAA101827)).padding(8.dp)) {
                                        Text(featured.label, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color(0xEE070B13), Color(0xB8070B13), Color(0x11070B13)))))
                            Column(
                                Modifier.align(Alignment.CenterStart).fillMaxWidth(if (compact) .70f else .62f)
                                    .padding(if (compact) 16.dp else 26.dp),
                                verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 7.dp)
                            ) {
                                Text(if (media != null) "ŞİMDİ OYNATILIYOR" else "YÜKLÜ MEDYA UYGULAMALARI", color = Color(0xFFFFD36F), fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
                                Text(
                                    media?.title ?: featured?.label ?: "Medya uygulamalarını keşfet",
                                    color = Color.White, fontSize = if (compact) 24.sp else 36.sp,
                                    fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    media?.artist?.takeIf { it.isNotBlank() } ?: if (media != null) media.app else "Cihazındaki video platformları ve gerçek medya akışı.",
                                    color = Color(0xFFE0E6F0), fontSize = if (compact) 9.sp else 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    GlassButton(if (media?.playing == true) "Devam Et" else "Şimdi Aç", Icons.Rounded.PlayArrow, Modifier.height(if (compact) 32.dp else 38.dp)) {
                                        val playingApp = media?.let { m -> ui.apps.firstOrNull { it.pkg == m.packageName } }
                                        if (playingApp != null) ui.open(playingApp) else if (featured != null) ui.open(featured) else ui.goApps("Tümü")
                                    }
                                }
                            }
                        }
                    }

                    // Netflix/YouTube/Prime gibi uygulamaların Android TV'ye yayınladığı gerçek poster akışı.
                    PublishedContentRail(ui, compact)

                    // Uygulama kartları: geniş, yatay ve kumanda odağı belirgin.
                    Column(Modifier.fillMaxWidth().height(if (compact) 82.dp else 104.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("★  ÖNE ÇIKAN UYGULAMALAR", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.weight(1f))
                            Text("Tümünü Gör  →", color = Color(0xFF9EACC0), fontSize = 8.sp)
                        }
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 10.dp)) {
                            items(apps.take(8), key = { it.pkg }) { app ->
                                FocusBox(
                                    Modifier.width(if (compact) 88.dp else 112.dp).height(if (compact) 62.dp else 82.dp),
                                    RoundedCornerShape(14.dp),
                                    onLongClick = { ui.sheet(app) },
                                    onClick = { ui.open(app) }
                                ) { isFocused ->
                                    Box(
                                        Modifier.fillMaxSize()
                                            .background(if (isFocused) Color(0xFFF4F6FC) else Color(0xD916263C), RoundedCornerShape(14.dp))
                                            .border(if (isFocused) 2.dp else 1.dp, if (isFocused) Color(0xFFB7C8FF) else Color(0x557B9CC4), RoundedCornerShape(14.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Image(app.icon, app.label, Modifier.size(if (compact) 34.dp else 46.dp))
                                    }
                                }
                            }
                        }
                    }

                    // Cihazdaki gerçek video uygulamaları: kullanım sıklığı ui.top sıralamasından gelir.
                    Column(Modifier.fillMaxWidth().weight(if (compact) .52f else .62f)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("▣  CİHAZINDAKİ FİLM & TV UYGULAMALARI", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.weight(1f))
                            Text("${videoApps.size} uygulama", color = Color(0xFF9EACC0), fontSize = 8.sp)
                        }
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (videoApps.isEmpty()) item {
                                Text("Netflix, Prime Video, YouTube, Disney+, Exxen, Hulu, Stremio, TiviMate ve diğer yüklü video uygulamaları burada görünür.", color = Color(0xFF9EACC0), fontSize = 10.sp, modifier = Modifier.width(300.dp).padding(10.dp))
                            }
                            items(videoApps, key = { it.pkg }) { app ->
                                val latest = providerNotices.firstOrNull { it.packageName == app.pkg && (it.title.isNotBlank() || it.body.isNotBlank()) }
                                val currentMedia = media?.takeIf { it.packageName == app.pkg }
                                FocusBox(Modifier.width(if (compact) 124.dp else 160.dp).fillMaxHeight(), RoundedCornerShape(12.dp),
                                    onLongClick = { ui.sheet(app) }, onClick = { ui.open(app) }) { focused ->
                                    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))
                                        .background(if (focused) Color(0xFFF4F6FC) else Color(0xD916263C))
                                        .border(if (focused) 2.dp else 1.dp, if (focused) Color(0xFFB7C8FF) else Color(0x557B9CC4), RoundedCornerShape(12.dp))) {
                                        when {
                                            currentMedia?.art != null -> Image(currentMedia.art, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                                            latest?.image != null -> Image(latest.image.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                                            else -> Image(app.icon, app.label, Modifier.align(Alignment.Center).size(if (compact) 38.dp else 48.dp))
                                        }
                                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xE9000000)))))
                                        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(8.dp)) {
                                            Text(app.label, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            val info = currentMedia?.title?.takeIf { it.isNotBlank() } ?: latest?.title?.takeIf { it.isNotBlank() }
                                            if (info != null) Text(info, color = Color(0xFFE1E8F5), fontSize = 8.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            else Text("Uygulamayı aç", color = Color(0xFFB8C8FF), fontSize = 7.sp)
                                        }
                                    }
                                }
                            }
                        }
                        if (musicApps.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("♫  MÜZİK UYGULAMALARI", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.weight(1f))
                                Text("Spotify • YouTube Music ve diğerleri", color = Color(0xFF9EACC0), fontSize = 8.sp)
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(musicApps, key = { it.pkg }) { app ->
                                    FocusBox(Modifier.width(92.dp).height(54.dp), RoundedCornerShape(10.dp),
                                        onClick = { ui.open(app) }) { focused ->
                                        Row(Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))
                                            .background(if (focused) Color(0xFFF4F6FC) else Color(0xD916263C))
                                            .padding(7.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Image(app.icon, app.label, Modifier.size(28.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(app.label, color = if (focused) Color(0xFF101827) else Color.White, fontSize = 8.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }

                }
            }

            ThemeExtraWidgets(ui, theme, compact)

            if (ui.cfg.wDock.value && !LocalHideDock.current) {
                Box(Modifier.fillMaxWidth().height(if (compact) 42.dp else 50.dp), contentAlignment = Alignment.Center) {
                    DockBar(ui, Modifier.fillMaxWidth(.52f).height(if (compact) 40.dp else 48.dp), if (compact) 28.dp else 34.dp)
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
    BoxWithConstraints(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                listOf(Color(0xFF111D30), Color(0xFF080D17), Color(0xFF050912))
            )
        )
    ) {
        val narrow = maxWidth < 620.dp
        val compact = maxHeight < 760.dp || narrow
        Row(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            UbuntuSideDock(ui)
            Column(Modifier.weight(1f).fillMaxHeight().focusGroup(), verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 9.dp)) {
                Row(Modifier.fillMaxWidth().height(if (compact) 42.dp else 50.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text("HAYALOS CINEMA", color = theme.hues.a, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Text(greeting() + " • Sinematik ana ekran", color = Ink.muted, fontSize = 8.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    if (!narrow) CompactStatusStrip(ui, compact)
                    Spacer(Modifier.width(5.dp))
                    }
                if (narrow) Row(Modifier.fillMaxWidth().height(38.dp), verticalAlignment = Alignment.CenterVertically) {
                    CompactStatusStrip(ui, compact = true, narrow = true)
                }
                FocusBox(Modifier.fillMaxWidth().height(if (compact) 164.dp else 214.dp), RoundedCornerShape(24.dp), onClick = { if (featured != null) ui.open(featured) else ui.goApps("Tümü") }) { focused ->
                    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(listOf(theme.hues.a.copy(alpha = if (focused) 0.42f else 0.28f), Color(0xFF172338), Color(0xFF080D17))))) {
                        Column(Modifier.align(Alignment.CenterStart).fillMaxWidth(0.72f).padding(start = 22.dp, top = 15.dp, bottom = 15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("SİNEMA • ÖNE ÇIKAN", color = theme.hues.a, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                            Text(featured?.label ?: "İzleme dünyanı keşfet", color = Color.White, fontSize = if (compact) 24.sp else 32.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(ui.live.media?.title ?: "Uygulamalarına ve içeriklerine tek ekrandan ulaş.", color = Color(0xFFD5DFEC), fontSize = 10.sp, maxLines = 2)
                            Text("OK  •  Başlat", color = theme.hues.a, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        if (featured != null) {
                            Box(Modifier.align(Alignment.CenterEnd).padding(end = 28.dp).size(if (compact) 82.dp else 116.dp)
                                .clip(RoundedCornerShape(22.dp)).background(Color.White.copy(alpha = 0.08f)), contentAlignment = Alignment.Center) {
                                Image(featured.icon, featured.label, Modifier.size(if (compact) 64.dp else 92.dp))
                            }
                        }
                    }
                }
                PublishedContentRail(ui, compact)
                AppRowPanel(ui, "UYGULAMALARIN", apps, "Yüklü uygulama bulunamadı.", Modifier.fillMaxWidth().height(if (compact) 92.dp else 116.dp),
                    size = if (compact) 48.dp else 60.dp, action = "Tümünü gör", onAction = { ui.goApps("Tümü") })
                ThemeExtraWidgets(ui, theme, compact)
                if (c.wDock.value && ui.live.dockOrientation != DockOrientation.VERTICAL && !LocalHideDock.current) {
                    DockBar(ui, Modifier.fillMaxWidth().height(if (compact) 54.dp else 60.dp), if (compact) 42.dp else 48.dp)
                }
            }
        }
    }
}

@Composable
private fun AuroraTvHome(ui: UiCtx, theme: AppTheme) {
    val c = ui.cfg
    val apps = (ui.favorites + ui.top + ui.recents + ui.apps).distinctBy { it.pkg }.take(24)
    val featured = ui.top.firstOrNull() ?: ui.favorites.firstOrNull() ?: ui.apps.firstOrNull()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val narrow = maxWidth < 620.dp
        val compact = maxHeight < 760.dp || narrow
        Row(Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            UbuntuSideDock(ui)
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth().height(if (compact) 40.dp else 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("AURORA • KEŞFET", color = theme.hues.a, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Text(greeting() + " • Sana özel akış", color = Ink.muted, fontSize = 8.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    if (!narrow) CompactStatusStrip(ui, compact)
                    Spacer(Modifier.width(5.dp))
                    }
                if (narrow) Row(Modifier.fillMaxWidth().height(38.dp), verticalAlignment = Alignment.CenterVertically) {
                    CompactStatusStrip(ui, compact = true, narrow = true)
                }
                FocusBox(Modifier.fillMaxWidth().height(if (compact) 154.dp else 196.dp), RoundedCornerShape(26.dp), onClick = { if (featured != null) ui.open(featured) else ui.goApps("Tümü") }) { focused ->
                    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(26.dp))
                        .background(Brush.horizontalGradient(listOf(theme.hues.a.copy(alpha = if (focused) 0.38f else 0.24f), Color(0xFF102622), Color(0xFF0A1418))))) {
                        Column(Modifier.align(Alignment.CenterStart).fillMaxWidth(0.72f).padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("SANA ÖZEL", color = theme.hues.a, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(featured?.label ?: "Uygulamalarını keşfet", color = Color.White, fontSize = if (compact) 23.sp else 29.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(ui.live.media?.title ?: "Favorilerin, son açtıkların ve yayınların bir arada.", color = Color(0xFFCBD5D1), fontSize = 10.sp, maxLines = 2)
                            Text("OK  •  Başlat", color = theme.hues.a, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        if (featured != null) Image(featured.icon, featured.label, Modifier.align(Alignment.CenterEnd).padding(end = 24.dp).size(if (compact) 78.dp else 104.dp))
                    }
                }
                PublishedContentRail(ui, compact)
                AppRowPanel(ui, "HIZLI ERİŞİM", apps, "Yüklü uygulama bulunamadı.", Modifier.fillMaxWidth().height(if (compact) 86.dp else 108.dp),
                    size = if (compact) 46.dp else 54.dp, action = "Tümü", onAction = { ui.goApps("Tümü") })
                ThemeExtraWidgets(ui, theme, compact)
                if (c.wDock.value && ui.live.dockOrientation != DockOrientation.VERTICAL && !LocalHideDock.current) {
                    DockBar(ui, Modifier.fillMaxWidth().height(58.dp), 46.dp)
                }
            }
        }
    }
}


private data class MosaicMediaEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val artwork: String,
    val packageName: String,
    val kind: String,
    val timestamp: Long,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val intentUri: String = "",
    val sourceId: String = "",
    val sourceItemId: String = ""
)

@Composable
private fun MosaicMediaPanels(ui: UiCtx, compact: Boolean, accent: Color, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var continueItems by remember { mutableStateOf(emptyList<MosaicMediaEntry>()) }
    var movieItems by remember { mutableStateOf(emptyList<MosaicMediaEntry>()) }
    var seriesItems by remember { mutableStateOf(emptyList<MosaicMediaEntry>()) }
    var liveItems by remember { mutableStateOf(emptyList<MosaicMediaEntry>()) }
    var liveChannels by remember { mutableStateOf(emptyList<IptvHomeItem>()) }
    var selectedLiveIds by remember { mutableStateOf<Set<String>?>(null) }
    var showLiveEditor by remember { mutableStateOf(false) }
    var featuredIndex by remember { mutableIntStateOf(0) }
    val featuredItems = movieItems.ifEmpty { seriesItems }.ifEmpty { continueItems }

    LaunchedEffect(featuredItems) {
        featuredIndex = 0
        if (featuredItems.size > 1) {
            while (true) {
                delay(6_000L)
                featuredIndex = (featuredIndex + 1) % minOf(featuredItems.size, 15)
            }
        }
    }

    LaunchedEffect(context) {
        delay(500L)
        while (true) {
            try {
                val snapshot = withContext(Dispatchers.IO) {
                    val mobile = runCatching { MobileMediaContentRepository.refresh(context) }.getOrNull()
                    val tv = runCatching {
                        if (context.checkSelfPermission("android.permission.READ_TV_LISTINGS") == PackageManager.PERMISSION_GRANTED) {
                            TvContentRepository.readPublishedPrograms(context)
                        } else emptyList()
                    }.getOrDefault(emptyList())
                    val iptv = runCatching { IptvHomeContentRepository.read(context) }.getOrDefault(emptyList())
                    Triple(mobile?.items.orEmpty(), tv, iptv)
                }
                val recent = buildList {
                    snapshot.first.filter { MediaCardFeedPreferences.includes(context, it.packageName) }.forEach { item ->
                        add(MosaicMediaEntry("media:${item.packageName}:${item.id}", item.title, item.appName,
                            item.artUri, item.packageName, "media", item.lastPlayedAt, item.positionMs, item.durationMs))
                    }
                    snapshot.second.filter { MediaCardFeedPreferences.includes(context, it.packageName) }.forEach { item ->
                        add(MosaicMediaEntry("tv:${item.id}", item.title,
                            item.description.ifBlank { item.packageName.substringAfterLast('.') },
                            item.posterUri, item.packageName, "tv", item.lastEngagement, intentUri = item.intentUri))
                    }
                }.distinctBy { it.id }.sortedByDescending { it.timestamp }.take(15)

                fun catalog(kind: String): List<MosaicMediaEntry> {
                    val bySource = snapshot.third.asSequence()
                        .filter { it.kind == kind && it.title.isNotBlank() }
                        .distinctBy { it.sourceId + "|" + it.id }
                        .groupBy { it.sourceId.ifBlank { it.sourceName } }
                        .toSortedMap()
                    val queues = bySource.mapValues { (_, entries) -> entries.takeLast(16).asReversed() }
                    return buildList {
                        val rounds = queues.values.maxOfOrNull { it.size } ?: 0
                        for (round in 0 until rounds) {
                            queues.values.forEach { entries ->
                                entries.getOrNull(round)?.let { item ->
                                    add(MosaicMediaEntry(
                                        id = "iptv:${item.sourceId}:${item.id}",
                                        title = item.title,
                                        subtitle = item.group.ifBlank { item.sourceName },
                                        artwork = item.logo,
                                        packageName = "",
                                        kind = item.kind,
                                        timestamp = 0L,
                                        sourceId = item.sourceId,
                                        sourceItemId = item.id
                                    ))
                                }
                            }
                        }
                    }.take(24)
                }

                val publishedMovies = snapshot.second.filter { MediaCardFeedPreferences.includes(context, it.packageName) && it.contentType == "movie" }.map { item ->
                    MosaicMediaEntry("tv:${item.id}", item.title,
                        item.genres.ifBlank { item.packageName.substringAfterLast('.') },
                        item.posterUri, item.packageName, "tv", item.lastEngagement, intentUri = item.intentUri)
                }
                val publishedSeries = snapshot.second.filter { MediaCardFeedPreferences.includes(context, it.packageName) && it.contentType == "series" }.map { item ->
                    MosaicMediaEntry("tv:${item.id}", item.title,
                        item.genres.ifBlank { item.packageName.substringAfterLast('.') },
                        item.posterUri, item.packageName, "tv", item.lastEngagement, intentUri = item.intentUri)
                }
                val movies = (catalog("movie") + publishedMovies)
                    .distinctBy { it.title.trim().lowercase(Locale.ROOT) }
                    .sortedByDescending { it.timestamp }.take(15)
                val series = (catalog("series") + publishedSeries)
                    .distinctBy { it.title.trim().lowercase(Locale.ROOT) }
                    .sortedByDescending { it.timestamp }.take(36)
                val allLive = snapshot.third.filter { it.kind == "live" && it.title.isNotBlank() }
                    .distinctBy { it.sourceId + "|" + it.id }
                val chosen = IptvHomeContentRepository.selectedHomeLiveChannels(context)
                val filteredLive = if (chosen.isNullOrEmpty()) allLive else allLive.filter { (it.sourceId + "|" + it.id) in chosen }
                val shownLive = if (filteredLive.isEmpty()) allLive.take(1) else filteredLive
                val effectiveLiveSelection = if (chosen.isNullOrEmpty()) null
                    else if (filteredLive.isEmpty() && shownLive.isNotEmpty()) setOf(shownLive.first().sourceId + "|" + shownLive.first().id)
                    else chosen
                if (effectiveLiveSelection != chosen) {
                    IptvHomeContentRepository.saveHomeLiveChannels(context, effectiveLiveSelection.orEmpty())
                }
                continueItems = recent
                movieItems = movies
                seriesItems = series
                liveChannels = allLive
                selectedLiveIds = effectiveLiveSelection
                liveItems = shownLive.map { item ->
                    MosaicMediaEntry("iptv:${item.sourceId}:${item.id}", item.title,
                        item.group.ifBlank { item.sourceName }, item.logo, "", "live", 0L,
                        sourceId = item.sourceId, sourceItemId = item.id)
                }

                val missing = (recent + movies.take(3) + series.take(3))
                    .filter { it.artwork.isBlank() && it.kind in setOf("movie", "series", "media", "tv") }
                    .distinctBy { it.id }.take(4)
                val posters = withContext(Dispatchers.IO) {
                    missing.mapNotNull { item ->
                        runCatching { HayalPosterRepository.findPoster(context, item.title) }
                            .getOrNull()?.let { item.id to it }
                    }.toMap()
                }
                if (posters.isNotEmpty()) {
                    continueItems = continueItems.map { it.copy(artwork = it.artwork.ifBlank { posters[it.id].orEmpty() }) }
                    movieItems = movieItems.map { it.copy(artwork = it.artwork.ifBlank { posters[it.id].orEmpty() }) }
                    seriesItems = seriesItems.map { it.copy(artwork = it.artwork.ifBlank { posters[it.id].orEmpty() }) }
                }
            } catch (cancel: kotlinx.coroutines.CancellationException) {
                throw cancel
            } catch (_: Exception) {
                // Kaynak güncellemesi başarısız olsa da ana ekran çalışmaya devam eder.
            }
            delay(30_000L)
        }
    }

    fun openHomeMediaEntry(item: MosaicMediaEntry?) {
        if (item == null) { ui.go("iptv"); return }
        if (item.sourceId.isNotBlank() && item.sourceItemId.isNotBlank()) {
            IptvHomeContentRepository.requestOpen(context, item.sourceId, item.sourceItemId)
            ui.go("iptv")
        } else openMosaicContent(context, item)
    }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().height(if (compact) 129.dp else 157.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            val featured = featuredItems.getOrNull(featuredIndex) ?: featuredItems.firstOrNull()
            FocusBox(
                Modifier.weight(.92f).fillMaxHeight(),
                RoundedCornerShape(15.dp),
                onClick = { openHomeMediaEntry(featured) }
            ) { focused ->
                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(13.dp))
                    .background(Brush.linearGradient(listOf(accent.copy(alpha = .30f), Color(0xFF172338), Color(0xFF090F19))))
                    .border(if (focused) 2.dp else 1.dp, if (focused) accent else Color.White.copy(alpha = .12f), RoundedCornerShape(13.dp))) {
                    if (featured?.artwork?.isNotBlank() == true) {
                        AsyncImage(model = featured.artwork, contentDescription = featured.title,
                            modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                    } else {
                        Icon(Icons.Rounded.Movie, null, tint = Color.White.copy(alpha = .16f),
                            modifier = Modifier.align(Alignment.Center).size(58.dp))
                    }
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xEE080D16)))))
                    Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("♛", color = Color(0xFFFFC928), fontSize = 13.sp, fontWeight = FontWeight.Black)
                            Text("ÖNE ÇIKAN", color = Color(0xFFFFD45A), fontSize = 8.sp, fontWeight = FontWeight.Black)
                        }
                        Text(featured?.title ?: "Öne çıkan içerik", color = Color.White,
                            fontSize = if (compact) 13.sp else 16.sp, fontWeight = FontWeight.Black,
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (featured?.subtitle?.isNotBlank() == true) {
                            Text(featured.subtitle, color = Color(0xFFE0E9F8), fontSize = 8.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Row(Modifier.padding(top = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FocusBox(Modifier.height(27.dp).width(68.dp), RoundedCornerShape(18.dp), onClick = { openHomeMediaEntry(featured) }) { focusedAction ->
                                Row(Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp))
                                    .background(if (focusedAction) Color(0xFF258BFF) else Color(0xFF1648C9))
                                    .border(1.dp, Color(0xFF36B7FF), RoundedCornerShape(18.dp)),
                                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                    Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(13.dp))
                                    Text("İzle", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Black)
                                }
                            }
                            FocusBox(Modifier.height(27.dp).width(78.dp), RoundedCornerShape(18.dp), onClick = { openHomeMediaEntry(featured) }) { focusedAction ->
                                Row(Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp))
                                    .background(if (focusedAction) Color(0x664F83B8) else Color(0xAA111D30))
                                    .border(1.dp, Color.White.copy(alpha = .20f), RoundedCornerShape(18.dp)),
                                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                    Icon(Icons.Rounded.Info, null, tint = Color.White, modifier = Modifier.size(12.dp))
                                    Text("Detaylar", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Row(
                            Modifier.fillMaxWidth().padding(top = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            repeat(minOf(featuredItems.size, 5)) { dot ->
                                Box(Modifier.size(if (dot == featuredIndex % 5) 12.dp else 5.dp, 5.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (dot == featuredIndex % 5) Color.White else Color.White.copy(alpha = .38f)))
                            }
                            Spacer(Modifier.weight(1f))
                            FocusBox(Modifier.size(20.dp), RoundedCornerShape(50),
                                onClick = { if (featuredItems.isNotEmpty()) featuredIndex = (featuredIndex - 1 + featuredItems.size) % featuredItems.size }) { focusedArrow ->
                                Icon(Icons.Rounded.ChevronLeft, null, tint = if (focusedArrow) Color(0xFF49B9FF) else Color.White, modifier = Modifier.size(16.dp))
                            }
                            FocusBox(Modifier.size(20.dp), RoundedCornerShape(50),
                                onClick = { if (featuredItems.isNotEmpty()) featuredIndex = (featuredIndex + 1) % featuredItems.size }) { focusedArrow ->
                                Icon(Icons.Rounded.ChevronRight, null, tint = if (focusedArrow) Color(0xFF49B9FF) else Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            Column(Modifier.weight(1.28f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.width(3.dp).height(13.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFFFFC400)))
                    Text("İZLEMEYE DEVAM ET", color = Color.White, fontSize = 8.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = .8.sp)
                }
                repeat(2) { row ->
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(3) { col ->
                            val item = continueItems.getOrNull(row * 3 + col)
                            if (item != null) {
                                FocusBox(Modifier.weight(1f).fillMaxHeight(), RoundedCornerShape(7.dp),
                                    onClick = {
                                        val launched = item.packageName.isNotBlank() && launchPkg(context, item.packageName)
                                        if (!launched) ui.go(if (item.kind == "media" || item.kind == "tv") "nowplaying" else "iptv")
                                    }) { focused ->
                                    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(7.dp))
                                        .background(if (focused) accent.copy(alpha = .24f) else Color(0xAA1B2738))
                                        .border(if (focused) 2.dp else 1.dp, if (focused) accent else Color.White.copy(alpha = .10f), RoundedCornerShape(8.dp))) {
                                        if (item.artwork.isNotBlank()) AsyncImage(model = item.artwork, contentDescription = item.title,
                                            modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                                        else Icon(Icons.Rounded.PlayArrow, null, tint = Color.White.copy(alpha = .6f),
                                            modifier = Modifier.align(Alignment.Center).size(22.dp))
                                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xF0000000)))))
                                        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(5.dp)) {
                                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                                Text(item.title, Modifier.weight(1f), color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Bold,
                                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                val percent = if (item.durationMs > 0L) (item.positionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f) else 0f
                                                Text("%" + (percent * 100).toInt(), color = Color.White, fontSize = 6.sp, fontWeight = FontWeight.Bold)
                                            }
                                            val progress = if (item.durationMs > 0L) (item.positionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f) else 0f
                                            if (progress > 0f) {
                                                Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = .28f))) {
                                                    Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(accent))
                                                }
                                            }
                                            Text(if (progress > 0f) "Kaldığın yerden devam et" else "Devam et", color = accent, fontSize = 6.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                    }
                                }
                            } else {
                                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(8.dp))
                                    .background(Color(0x551B2738)), contentAlignment = Alignment.Center) {
                                    Text("Son izlenen içerik", color = Color(0xFF8190A4), fontSize = 7.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        MosaicContentShelf("FİLMLER", movieItems, compact, accent, categoryType = "movie",
            onEntryClick = { item -> openHomeMediaEntry(item) }) { openHomeMediaEntry(movieItems.firstOrNull()) }
        MosaicShelfDivider()
        MosaicContentShelf("DİZİLER", seriesItems, compact, accent, categoryType = "series",
            onEntryClick = { item -> openHomeMediaEntry(item) }) { openHomeMediaEntry(seriesItems.firstOrNull()) }
        MosaicShelfDivider()
        MosaicContentShelf("KANALLAR", liveItems, compact, accent, categoryType = "live",
            onEntryClick = { item ->
                if (item.sourceId.isNotBlank() && item.sourceItemId.isNotBlank()) {
                    IptvHomeContentRepository.requestOpen(context, item.sourceId, item.sourceItemId)
                    ui.go("iptv")
                } else ui.go("iptv")
            }) {
            showLiveEditor = true
        }
    }

    if (showLiveEditor) {
        Dialog(onDismissRequest = { showLiveEditor = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Column(
                Modifier.fillMaxWidth(.78f).heightIn(max = 520.dp).clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF111D2D)).border(1.dp, accent.copy(alpha = .65f), RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("ANA SAYFA KANALLARINI DÜZENLE", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Black)
                Text("Seçtiğin kanallar Canlı Kanallar Rafı'nda gösterilir. İlk kullanımda tüm kanallar açıktır.",
                    color = Color(0xFFAFBDD0), fontSize = 9.sp)
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    liveChannels.forEach { channel ->
                        val channelKey = channel.sourceId + "|" + channel.id
                        val current = selectedLiveIds ?: liveChannels.map { it.sourceId + "|" + it.id }.toSet()
                        val checked = channelKey in current
                        FocusBox(Modifier.fillMaxWidth().height(38.dp), RoundedCornerShape(8.dp),
                            onClick = {
                                val updated = current.toMutableSet().apply {
                                    if (checked) remove(channelKey) else add(channelKey)
                                }
                                val effective = if (updated.isEmpty()) {
                                    liveChannels.map { it.sourceId + "|" + it.id }.toSet()
                                } else updated
                                selectedLiveIds = if (updated.isEmpty()) null else effective
                                IptvHomeContentRepository.saveHomeLiveChannels(context, updated)
                                liveItems = liveChannels.filter { (it.sourceId + "|" + it.id) in effective }.map {
                                    MosaicMediaEntry("iptv:${it.sourceId}:${it.id}", it.title,
                                        it.group.ifBlank { it.sourceName }, it.logo, "", "live", 0L,
                                        sourceId = it.sourceId, sourceItemId = it.id)
                                }
                            }) { focused ->
                            Row(Modifier.fillMaxSize().padding(horizontal = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(if (checked) "✓" else "○", color = if (checked || focused) accent else Color(0xFF9AA9BC), fontSize = 14.sp)
                                Text(channel.title, Modifier.weight(1f).padding(start = 9.dp), color = Color.White,
                                    fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(channel.sourceName, color = Color(0xFF8797AC), fontSize = 7.sp, maxLines = 1)
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FocusBox(Modifier.weight(1f).height(38.dp), RoundedCornerShape(9.dp),
                        onClick = {
                            val all = liveChannels.map { it.sourceId + "|" + it.id }.toSet()
                            selectedLiveIds = all
                            IptvHomeContentRepository.saveHomeLiveChannels(context, all)
                            liveItems = liveChannels.map { MosaicMediaEntry("iptv:${it.sourceId}:${it.id}", it.title,
                                it.group.ifBlank { it.sourceName }, it.logo, "", "live", 0L,
                                sourceId = it.sourceId, sourceItemId = it.id) }
                        }) { focused ->
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("TÜMÜNÜ EKLE", color = if (focused) accent else Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    FocusBox(Modifier.weight(1f).height(38.dp), RoundedCornerShape(9.dp), onClick = { showLiveEditor = false }) { focused ->
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("BİTTİ", color = if (focused) accent else Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

private class HayalCategoryRibbonShape : androidx.compose.ui.graphics.Shape {
    override fun createOutline(
        size: androidx.compose.ui.geometry.Size,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection,
        density: androidx.compose.ui.unit.Density
    ): androidx.compose.ui.graphics.Outline {
        val slant = size.width * 0.14f
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(slant, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width - slant, size.height)
            lineTo(0f, size.height)
            close()
        }
        return androidx.compose.ui.graphics.Outline.Generic(path)
    }
}

private val HayalCategoryPalette = listOf(
    Color(0xFFFFC400), Color(0xFF0879E8), Color(0xFF39A935), Color(0xFFF07816),
    Color(0xFF8128C8), Color(0xFFE52E70), Color(0xFF0B9BAA), Color(0xFFD51F25),
    Color(0xFF5D36C8), Color(0xFF268E48), Color(0xFF1668B7), Color(0xFF7C249F),
    Color(0xFFE46B12), Color(0xFFB58B19), Color(0xFF198C80), Color(0xFFBD3159)
)

private fun mediaShelfCategories(type: String): List<String> = when (type) {
    "movie" -> listOf("Tümü", "Aksiyon", "Macera", "Komedi", "Dram", "Romantik", "Gerilim", "Korku", "Bilim Kurgu", "Fantastik", "Polisiye", "Suç", "Savaş", "Tarih", "Biyografi", "Belgesel", "Aile", "Çocuk", "Animasyon", "Anime")
    "series" -> listOf("Tümü", "Aksiyon", "Dram", "Komedi", "Romantik", "Suç", "Polisiye", "Gerilim", "Korku", "Bilim Kurgu", "Fantastik", "Macera", "Tarih", "Belgesel", "Animasyon", "Anime")
    else -> listOf("Tümü", "Ulusal", "Haber", "Spor", "Belgesel", "Sinema", "Dizi", "Çocuk", "Müzik", "Eğlence", "Yaşam", "Eğitim", "Ekonomi", "Uluslararası", "Yerel")
}

private fun mediaShelfMatches(item: MosaicMediaEntry, type: String, category: String): Boolean {
    val group = item.subtitle.trim().lowercase(Locale.ROOT)
    val title = item.title.trim().lowercase(Locale.ROOT)
    val terms = when (category) {
        "Aksiyon" -> listOf("action", "aksiyon")
        "Macera" -> listOf("adventure", "macera")
        "Komedi" -> listOf("comedy", "komedi", "sitcom")
        "Dram" -> listOf("drama", "dram")
        "Romantik" -> listOf("romance", "romantik", "romant")
        "Gerilim" -> listOf("thriller", "gerilim", "suspense")
        "Korku" -> listOf("horror", "korku")
        "Bilim Kurgu" -> listOf("science fiction", "sci-fi", "scifi", "bilim kurgu")
        "Fantastik" -> listOf("fantasy", "fantastik")
        "Polisiye" -> listOf("detective", "polisiye", "mystery", "gizem")
        "Suç" -> listOf("crime", "suç")
        "Savaş" -> listOf("war", "savaş")
        "Tarih" -> listOf("history", "historical", "tarih")
        "Biyografi" -> listOf("biography", "biographical", "biyografi")
        "Belgesel" -> listOf("documentary", "belgesel", "docu")
        "Aile" -> listOf("family", "aile")
        "Çocuk" -> listOf("kids", "children", "çocuk")
        "Animasyon" -> listOf("animation", "animated", "animasyon")
        "Anime" -> listOf("anime")
        "Ulusal" -> listOf("ulusal", "national", "genel", "ulke", "ülke")
        "Haber" -> listOf("haber", "news")
        "Spor" -> listOf("spor", "sport", "football", "futbol", "basket")
        "Sinema" -> listOf("sinema", "movie", "film", "cinema")
        "Dizi" -> listOf("dizi", "series")
        "Müzik" -> listOf("müzik", "music", "klip")
        "Eğlence" -> listOf("eğlence", "entertainment", "show")
        "Yaşam" -> listOf("yaşam", "life", "lifestyle")
        "Eğitim" -> listOf("eğitim", "education")
        "Ekonomi" -> listOf("ekonomi", "finance", "business")
        "Uluslararası" -> listOf("international", "uluslararası", "world", "dünya")
        "Yerel" -> listOf("yerel", "local", "bölgesel")
        else -> emptyList()
    }
    // Kategori bilgisi olmayan kayıtları tahmin ederek yanlış rafa taşımayız.
    val metadata = if (group.isNotBlank()) group else ""
    if (metadata.isBlank()) return false
    return terms.any { term -> metadata.contains(term) } ||
        (type == "live" && category == "Ulusal" && (metadata == "tv" || metadata == "general"))
}


private fun openMosaicContent(context: android.content.Context, item: MosaicMediaEntry) {
    val intent = runCatching {
        item.intentUri.takeIf { it.isNotBlank() }?.let {
            android.content.Intent.parseUri(it, android.content.Intent.URI_INTENT_SCHEME)
        }
    }.getOrNull()
    if (intent != null) {
        val launched = runCatching { context.startActivity(intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
        if (launched) return
    }
    if (item.packageName.isNotBlank()) {
        launchPkg(context, item.packageName)
    }
}

@Composable
private fun MosaicShelfDivider() {
    Box(
        Modifier.fillMaxWidth().padding(start = 31.dp, end = 2.dp).height(1.dp)
            .background(Brush.horizontalGradient(listOf(Color.Transparent, Color(0x66B88618), Color(0xFFFFD45A), Color(0x66B88618), Color.Transparent)))
    )
}

@Composable
private fun MosaicContentShelf(
    title: String,
    entries: List<MosaicMediaEntry>,
    compact: Boolean,
    accent: Color,
    categoryType: String,
    actionLabel: String? = null,
    onEntryClick: ((MosaicMediaEntry) -> Unit)? = null,
    onAction: () -> Unit
) {
    val categories = remember(categoryType) { mediaShelfCategories(categoryType) }
    var selectedCategory by rememberSaveable(categoryType) { mutableStateOf("Tümü") }
    val filteredEntries = remember(entries, selectedCategory, categoryType) {
        if (selectedCategory == "Tümü") entries
        else entries.filter { mediaShelfMatches(it, categoryType, selectedCategory) }
    }
    val posterRowState = rememberLazyListState()
    var focusedPosterIndex by remember(categoryType) { mutableIntStateOf(-1) }
    LaunchedEffect(filteredEntries.size, focusedPosterIndex) {
        if (filteredEntries.size > 1 && focusedPosterIndex < 0) {
            while (true) {
                delay(5_500L)
                if (focusedPosterIndex < 0 && !posterRowState.isScrollInProgress) {
                    val next = (posterRowState.firstVisibleItemIndex + 1) % filteredEntries.size
                    posterRowState.animateScrollToItem(next)
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Top) {
        Box(
            Modifier.width(if (compact) 42.dp else 52.dp).height(if (compact) 94.dp else 108.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF101827))
                .border(1.dp, Color(0x66FFC400), RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.foundation.Canvas(Modifier.fillMaxHeight().width(1.dp)) {
                drawLine(Color(0xFFFFC400).copy(alpha = .48f),
                    androidx.compose.ui.geometry.Offset(size.width / 2f, 0f),
                    androidx.compose.ui.geometry.Offset(size.width / 2f, size.height),
                    1.dp.toPx())
            }
            Icon(
                when (title) {
                    "FİLMLER" -> Icons.Rounded.Movie
                    "DİZİLER" -> Icons.Rounded.LiveTv
                    else -> Icons.Rounded.LiveTv
                },
                contentDescription = title,
                tint = Color(0xFFFFD45A),
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp).size(19.dp)
            )
            Text(title, modifier = Modifier.align(Alignment.Center).padding(top = 13.dp).graphicsLayer { rotationZ = -90f },
                color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Black,
                letterSpacing = 1.2.sp, maxLines = 1)
            Text("${filteredEntries.size}", modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 5.dp),
                color = Color(0xFFFFD65C), fontSize = 7.sp, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(Modifier.fillMaxWidth().height(25.dp), verticalAlignment = Alignment.CenterVertically) {
                LazyRow(
                    modifier = Modifier.weight(1f).fillMaxHeight().focusGroup(),
                    horizontalArrangement = Arrangement.spacedBy(0.dp)
                ) {
            itemsIndexed(categories, key = { _, category -> "cat-$categoryType-$category" }) { index, category ->
                val selected = selectedCategory == category
                val categoryColor = HayalCategoryPalette[index % HayalCategoryPalette.size]
                FocusBox(Modifier.height(24.dp).widthIn(min = 50.dp, max = 108.dp),
                    HayalCategoryRibbonShape(),
                    onClick = { selectedCategory = category }) { focused ->
                    Box(
                        Modifier.fillMaxSize().clip(HayalCategoryRibbonShape())
                            .background(
                                if (selected || focused) categoryColor
                                else categoryColor.copy(alpha = .86f)
                            )
                            .border(
                                if (focused) 2.dp else if (selected) 1.5.dp else .5.dp,
                                if (focused) Color.White else Color.White.copy(alpha = .24f),
                                HayalCategoryRibbonShape()
                            )
                            .padding(start = 7.dp, end = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(category, color = Color.White,
                            fontSize = if (compact) 9.sp else 10.sp, fontWeight = if (selected || focused) FontWeight.Black else FontWeight.Bold,
                            maxLines = 1)
                    }
                }
            }
        }
            }
            if (actionLabel != null) {
                FocusBox(Modifier.height(21.dp).widthIn(min = 58.dp),
                    RoundedCornerShape(6.dp), onClick = onAction) { focused ->
                    Box(Modifier.fillMaxSize().background(Color(0xFF171D28), RoundedCornerShape(6.dp))
                        .border(1.dp, if (focused) Color(0xFFFFC400) else Color.White.copy(alpha = .16f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 5.dp), contentAlignment = Alignment.Center) {
                        Text(actionLabel, color = if (focused) Color(0xFFFFC400) else Color(0xFFB9C7D9), fontSize = 6.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        if (filteredEntries.isEmpty()) {
            Box(Modifier.fillMaxWidth().height(if (compact) 66.dp else 78.dp).clip(RoundedCornerShape(9.dp))
                .background(Color(0x441B2738)), contentAlignment = Alignment.CenterStart) {
                Text(if (entries.isEmpty()) "Bu bölümde henüz içerik yok. Kaynaklarını yenilediğinde içerikler burada görünecek." else "Bu kategoride henüz içerik bulunamadı. Diğer kategorileri veya Tümü'nü deneyebilirsin.",
                    Modifier.padding(horizontal = 12.dp), color = Color(0xFF8F9DB0), fontSize = 8.sp, maxLines = 2)
            }
        } else {
            LazyRow(state = posterRowState, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(filteredEntries, key = { _, item -> item.id }) { index, item ->
                    FocusBox(Modifier.width(if (item.kind == "live") { if (compact) 96.dp else 124.dp } else { if (compact) 136.dp else 172.dp }).height(if (item.kind == "live") { if (compact) 54.dp else 68.dp } else { if (compact) 72.dp else 88.dp }),
                        RoundedCornerShape(7.dp), onClick = { onEntryClick?.invoke(item) ?: onAction() }) { focused ->
                        if (focused) focusedPosterIndex = index else if (focusedPosterIndex == index) focusedPosterIndex = -1
                        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(7.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF1C2A3D), Color(0xFF080F1B))
                                )
                            )
                            .border(
                                if (focused) 2.dp else 1.dp,
                                if (focused) Color(0xFFFFD45A) else Color(0x55D5A62A),
                                RoundedCornerShape(7.dp)
                            )) {
                            if (item.artwork.isNotBlank()) AsyncImage(model = item.artwork, contentDescription = item.title,
                                modifier = Modifier.fillMaxSize(), contentScale = if (item.kind == "live") androidx.compose.ui.layout.ContentScale.Fit else androidx.compose.ui.layout.ContentScale.Crop)
                            else Icon(if (item.kind == "live") Icons.Rounded.LiveTv else Icons.Rounded.Movie, null,
                                tint = Color.White.copy(alpha = .55f), modifier = Modifier.align(Alignment.Center).size(24.dp))
                            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xEE000000)))))
                            Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(6.dp)) {
                                Text(item.title, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold,
                                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(item.subtitle, color = Color(0xFFCBD6E5), fontSize = 6.sp,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun HayalTopNavItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean = false,
    compact: Boolean = false,
    ultraCompact: Boolean = false,
    shortLabels: Boolean = false,
    suStyle: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    FocusBox(modifier.fillMaxWidth().height(if (ultraCompact) 34.dp else if (compact) 40.dp else 48.dp), androidx.compose.foundation.shape.CutCornerShape(9.dp), onClick = onClick) { focused ->
        val active = selected || focused
        Column(
            Modifier.fillMaxSize().clip(androidx.compose.foundation.shape.CutCornerShape(9.dp))
                .background(if (suStyle) Brush.linearGradient(listOf(Color(0xFF123B42), Color(0xFF174B58), Color(0xFF20264B))) else if (active) Brush.verticalGradient(listOf(Color(0xFF126FFF), Color(0xFF073A9C))) else Brush.verticalGradient(listOf(Color(0x221A1712), Color.Transparent)))
                .border(if (active || suStyle) 1.4.dp else .6.dp, if (suStyle) Color(0xFF62E6D0) else if (active) Color(0xFF25B8FF) else Color.White.copy(alpha = .10f), androidx.compose.foundation.shape.CutCornerShape(9.dp))
                .padding(vertical = if (ultraCompact) 1.dp else if (compact) 2.dp else 4.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(Modifier.size(if (ultraCompact) 17.dp else if (compact) 20.dp else 23.dp), contentAlignment = Alignment.Center) {
                Icon(if (suStyle) Icons.Rounded.WaterDrop else icon, null,
                    tint = if (suStyle) Color(0xFF79F0DC) else if (active) Color(0xFFEAF8FF) else Color(0xFFE5E8ED),
                    modifier = Modifier.size(if (ultraCompact) 15.dp else if (compact) 17.dp else 20.dp))
                if (suStyle) Icon(Icons.Rounded.AutoAwesome, null, tint = Color(0xFFFFD66B),
                    modifier = Modifier.align(Alignment.TopEnd).size(if (ultraCompact) 8.dp else 10.dp))
            }
            val displayLabel = if (shortLabels) when (label) {
                "UYGULAMALAR" -> "UYG."
                "HAYSTORE" -> "MAĞAZA"
                "AYARLAR" -> "AYAR"
                "CANLI TV" -> "TV"
                else -> label
            } else label
            Text(displayLabel, color = if (suStyle) Color(0xFF9FF5E7) else if (active) Color(0xFFEAF8FF) else Color.White,
                fontSize = if (ultraCompact) 7.sp else if (compact) 9.5.sp else 11.sp,
                fontWeight = if (active || suStyle) FontWeight.Black else FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Clip)
        }
    }
}

@Composable
private fun MosaicTvHome(ui: UiCtx, theme: AppTheme) {
    BoxWithConstraints(
        Modifier.fillMaxSize().background(
            Brush.linearGradient(
                listOf(Color(0xFF020817), Color(0xFF07152D), Color(0xFF08051B), Color(0xFF020817))
            )
        )
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0x553B5BFF), Color(0x003B5BFF))),
                radius = size.width * .42f,
                center = androidx.compose.ui.geometry.Offset(size.width * .98f, size.height * .30f)
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0x443A1B9D), Color(0x003A1B9D))),
                radius = size.width * .34f,
                center = androidx.compose.ui.geometry.Offset(size.width * .03f, size.height * .82f)
            )
            for (i in 0 until 90) {
                val x = (i * 97.3f % size.width)
                val y = (i * 53.7f % size.height)
                val radius = if (i % 9 == 0) 1.5f else .65f
                drawCircle(Color(0x99B9D8FF), radius, androidx.compose.ui.geometry.Offset(x, y))
            }
        }
        val narrow = maxWidth < 760.dp
        val ultraTiny = maxWidth < 500.dp
        val compact = maxHeight < 760.dp || narrow
        Column(
            Modifier.fillMaxSize().padding(horizontal = if (ultraTiny) 5.dp else if (narrow) 8.dp else 14.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().height(if (ultraTiny) 42.dp else if (compact) 46.dp else 54.dp).focusGroup(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (ultraTiny) 2.dp else 5.dp)
            ) {
                HLogo(if (ultraTiny) 25.dp else if (compact) 31.dp else 40.dp)
                Column(Modifier.widthIn(min = 54.dp, max = 92.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    Text("PRIZMAOS", color = Color.White, fontSize = if (compact) 9.sp else 12.sp, fontWeight = FontWeight.Black, maxLines = 1)
                    Text("LAUNCHER", color = Color(0xFF91A8D0), fontSize = 6.sp, letterSpacing = 1.8.sp, maxLines = 1)
                }
                HayalTopNavItem("ANA", Icons.Rounded.Home, selected = true, compact = compact, ultraCompact = ultraTiny, shortLabels = narrow, modifier = Modifier.weight(.82f)) { ui.go("home") }
                HayalTopNavItem("CANLI TV", Icons.Rounded.LiveTv, compact = compact, ultraCompact = ultraTiny, shortLabels = narrow, modifier = Modifier.weight(.95f)) { ui.go("iptv") }
                HayalTopNavItem("UYGULAMALAR", Icons.Rounded.Apps, compact = compact, ultraCompact = ultraTiny, shortLabels = narrow, modifier = Modifier.weight(1.12f)) { ui.goApps("Tümü") }
                HayalTopNavItem("HAYSTORE", Icons.Rounded.Star, compact = compact, ultraCompact = ultraTiny, shortLabels = narrow, modifier = Modifier.weight(.92f)) { ui.go("store") }
                HayalTopNavItem("OYUN", Icons.Rounded.SportsEsports, compact = compact, ultraCompact = ultraTiny, shortLabels = narrow, modifier = Modifier.weight(.72f)) { ui.go("games") }
                HayalTopNavItem("AYARLAR", Icons.Rounded.Settings, compact = compact, ultraCompact = ultraTiny, shortLabels = narrow, modifier = Modifier.weight(.85f)) { ui.go("settings") }
                FocusBox(
                    Modifier.width(if (ultraTiny) 28.dp else if (compact) 52.dp else 78.dp).height(if (ultraTiny) 34.dp else 40.dp),
                    RoundedCornerShape(10.dp), onClick = { ui.go("search") }
                ) { focused ->
                    Row(
                        Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))
                            .background(Color(0xCC101B32))
                            .border(1.dp, if (focused) Color(0xFF20A7FF) else Color(0x553C6EAE), RoundedCornerShape(10.dp))
                            .padding(horizontal = 5.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.Search, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        if (!ultraTiny) Text("Ara...", color = Color(0xFFD5E2F8), fontSize = 8.sp, maxLines = 1)
                    }
                }
                FocusBox(
                    Modifier.size(if (ultraTiny) 25.dp else if (compact) 30.dp else 38.dp),
                    RoundedCornerShape(50), onClick = { ui.go("su") }
                ) { focused ->
                    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(50))
                        .background(Brush.radialGradient(listOf(Color(0xFF2C86FF), Color(0xFF19105E))))
                        .border(1.dp, if (focused) Color.White else Color(0xFF6B62FF), RoundedCornerShape(50)),
                        contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Mic, "SU sesli asistan", tint = Color.White,
                            modifier = Modifier.size(if (ultraTiny) 14.dp else 19.dp))
                    }
                }
                CompactStatusStrip(ui, compact = compact, narrow = narrow, ultraCompact = ultraTiny)
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                MosaicMediaPanels(
                    ui, compact, Color(0xFF168DFF),
                    Modifier.fillMaxSize().padding(bottom = if (ultraTiny) 52.dp else 60.dp)
                )
                ReferenceQuickDock(ui, Modifier.align(Alignment.BottomCenter).fillMaxWidth(.98f).height(if (compact) 48.dp else 58.dp), compact)
            }
        }
    }
}

@Composable
private fun ReferenceQuickDock(ui: UiCtx, modifier: Modifier = Modifier, compact: Boolean) {
    val quickApps = (ui.favorites + ui.top + ui.recents + ui.apps)
        .filter { app ->
            val label = app.label.lowercase(Locale.ROOT).replace(" ", "")
            listOf("youtube", "netflix", "disney+", "disneyplus", "primevideo", "amazonprimevideo", "blutv", "exxen")
                .any { label.contains(it.replace(" ", "")) }
        }
        .distinctBy { it.pkg }
        .sortedBy { app ->
            val label = app.label.lowercase(Locale.ROOT)
            listOf("youtube", "netflix", "disney", "prime video", "amazon", "blutv", "exxen")
                .indexOfFirst { label.contains(it) }.let { if (it < 0) Int.MAX_VALUE else it }
        }
        .take(6)
    Row(
        modifier.clip(RoundedCornerShape(22.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xEE07142A), Color(0xF20B1830), Color(0xEE160B35))))
            .border(1.dp, Color(0xAA168DFF), RoundedCornerShape(22.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        FocusBox(Modifier.width(if (compact) 100.dp else 126.dp).fillMaxHeight(), RoundedCornerShape(18.dp), onClick = { ui.goApps("Tümü") }) { focused ->
            Row(
                Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp))
                    .background(if (focused) Color(0xFF075CCB) else Color(0xFF063B86))
                    .border(1.dp, Color(0xFF21B4FF), RoundedCornerShape(18.dp)).padding(horizontal = 7.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(17.dp))
                Text("Hızlı Erişim", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
        quickApps.forEach { app ->
            FocusBox(Modifier.weight(1f).fillMaxHeight(), RoundedCornerShape(12.dp), onClick = { ui.open(app) }) { focused ->
                Column(
                    Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))
                        .background(if (focused) Color(0x443AA8FF) else Color.Transparent)
                        .border(if (focused) 1.5.dp else .5.dp, if (focused) Color(0xFF36B7FF) else Color(0x334D79B8), RoundedCornerShape(12.dp))
                        .padding(3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                ) {
                    Image(app.icon, app.label, Modifier.size(if (compact) 21.dp else 27.dp))
                    Text(app.label, color = Color.White, fontSize = 7.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        FocusBox(Modifier.width(if (compact) 82.dp else 104.dp).fillMaxHeight(), RoundedCornerShape(14.dp), onClick = { ui.goApps("Tümü") }) { focused ->
            Row(
                Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp))
                    .background(if (focused) Color(0x332C9CFF) else Color(0x66121D32))
                    .border(1.dp, Color(0x664C8CCB), RoundedCornerShape(14.dp)),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.Apps, null, tint = Color.White, modifier = Modifier.size(15.dp))
                Text("Uygulamalar", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Bold)
            }
        }
        FocusBox(Modifier.width(if (compact) 92.dp else 116.dp).fillMaxHeight(), RoundedCornerShape(18.dp), onClick = { ui.goApps("Tümü") }) { focused ->
            Row(
                Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp))
                    .background(if (focused) Color(0xFF5314A4) else Color(0xFF351078))
                    .border(1.dp, Color(0xFF9A55FF), RoundedCornerShape(18.dp)).padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.Apps, null, tint = Color.White, modifier = Modifier.size(16.dp))
                Text("Tüm Uygulamalar", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

@Composable
private fun HLogo(logoSize: androidx.compose.ui.unit.Dp) {
    Canvas(Modifier.size(logoSize)) {
        val w = size.width
        val h = size.height
        val outer = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * .12f, h * .08f)
            lineTo(w * .88f, h * .50f)
            lineTo(w * .12f, h * .92f)
            close()
        }
        drawPath(outer, Brush.linearGradient(listOf(Color(0xFF20D5FF), Color(0xFF315CFF), Color(0xFFB42BFF))))
        val orange = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * .12f, h * .08f)
            lineTo(w * .48f, h * .50f)
            lineTo(w * .12f, h * .69f)
            close()
        }
        drawPath(orange, Color(0xFFFF9D24))
        val cyan = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * .12f, h * .31f)
            lineTo(w * .48f, h * .50f)
            lineTo(w * .12f, h * .69f)
            close()
        }
        drawPath(cyan, Color(0xFF12C9F5))
        val inner = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * .36f, h * .50f)
            lineTo(w * .67f, h * .50f)
            lineTo(w * .36f, h * .67f)
            close()
        }
        drawPath(inner, Color(0xFF08152D))
    }
}
