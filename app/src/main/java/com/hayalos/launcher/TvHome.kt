package com.hayalos.launcher

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
 * TV ana ekranı: ortak içerik akışı, seçilen görsel stile göre farklı yüzey ve kart dili.
 * İlk beş tema mevcut görünümünü korur; dört yeni tema aşağıdaki stil yardımcılarını kullanır.
 */
private fun mosaicShape(theme: AppTheme, base: androidx.compose.ui.unit.Dp): androidx.compose.ui.graphics.Shape =
    when (theme.visualStyle) {
        1 -> RoundedCornerShape(maxOf(base, 12.dp))
        2 -> RoundedCornerShape(maxOf(base, 18.dp))
        3 -> RoundedCornerShape(minOf(base, 10.dp))
        4 -> CutCornerShape(7.dp)
        else -> RoundedCornerShape(base)
    }

private fun mosaicCardFill(theme: AppTheme, focused: Boolean): Color = when (theme.visualStyle) {
    1 -> if (focused) theme.hues.b.copy(alpha = 0.28f) else Color(0xAA1B2738)
    2 -> if (focused) Color(0x668FC4E2) else Color(0x335D7C93)
    3 -> if (focused) Color(0xFF3B4656) else Color(0xFF252C37)
    4 -> if (focused) Color(0x5530E5FF) else Color(0xCC071827)
    else -> if (focused) theme.hues.a.copy(alpha = 0.20f) else Color(0xAA1B2738)
}

private fun mosaicCardBorder(theme: AppTheme, focused: Boolean): Color = when (theme.visualStyle) {
    1 -> if (focused) theme.hues.a else theme.hues.b.copy(alpha = 0.44f)
    2 -> if (focused) Color(0xFFE7F7FF) else Color(0x88D2E7F4)
    3 -> if (focused) theme.hues.a else Color(0x334F5B6C)
    4 -> if (focused) Color(0xFF40E8FF) else theme.hues.a.copy(alpha = 0.55f)
    else -> if (focused) theme.hues.a else Color(0x55D5A62A)
}

private fun mosaicChipFill(theme: AppTheme, categoryColor: Color, selected: Boolean, focused: Boolean): Color =
    when (theme.visualStyle) {
        2 -> if (selected || focused) Color(0xB47BA9C7) else Color(0x557C95A8)
        3 -> if (selected || focused) theme.hues.a.copy(alpha = 0.28f) else Color(0xFF303744)
        4 -> if (selected || focused) theme.hues.a.copy(alpha = 0.28f) else Color(0xCC071A29)
        else -> if (selected || focused) categoryColor else categoryColor.copy(alpha = 0.86f)
    }

@Composable
fun ReferenceTvHome(ui: UiCtx, theme: AppTheme) {
    // The four reference concepts share the same content layout; visualStyle changes
    // their surfaces, depth, borders, focus language and lighting throughout the screen.
    MosaicTvHome(ui, theme)
}

/** Beş farklı raf düzeninde de ortak, kumandayla kullanılabilen üst gezinme. */
@Composable
private fun LegacyThemeHome(ui: UiCtx, content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().background(themeColor(Color(0xFF080B12), LocalTheme.current))) {
        val narrow = maxWidth < 760.dp
        val compact = maxHeight < 760.dp || narrow
        Column(Modifier.fillMaxSize().padding(horizontal = if (narrow) 6.dp else 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(Modifier.fillMaxWidth().height(if (compact) 44.dp else 52.dp).focusGroup(),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                HLogo(if (compact) 28.dp else 36.dp)
                HayalTopNavItem("ANA", Icons.Rounded.Home, compact = compact, ultraCompact = false, shortLabels = narrow, modifier = Modifier.weight(1f)) { ui.go("home") }
                HayalTopNavItem("CANLI TV", Icons.Rounded.LiveTv, compact = compact, shortLabels = narrow, modifier = Modifier.weight(1.1f)) { ui.go("iptv") }
                HayalTopNavItem("UYGULAMALAR", Icons.Rounded.Apps, compact = compact, shortLabels = narrow, modifier = Modifier.weight(1.2f)) { ui.goApps("Tümü") }
                HayalTopNavItem("HayStore", Icons.Rounded.ShoppingBag, compact = compact, shortLabels = narrow, modifier = Modifier.weight(1.05f)) { ui.go("store") }
                HayalTopNavItem("OYUN", Icons.Rounded.SportsEsports, compact = compact, shortLabels = narrow, modifier = Modifier.weight(.8f)) { ui.go("games") }
                HayalTopNavItem("AYARLAR", Icons.Rounded.Settings, compact = compact, shortLabels = narrow, modifier = Modifier.weight(.95f)) { ui.go("settings") }
                HayalTopNavItem("SU", Icons.Rounded.WaterDrop, compact = compact, suStyle = true, modifier = Modifier.weight(.75f)) { ui.go("su") }
                FocusBox(Modifier.size(if (compact) 36.dp else 44.dp), RoundedCornerShape(9.dp), onClick = { ui.go("search") }) { focused ->
                    Box(Modifier.fillMaxSize().background(if (focused) themeColor(Color(0xFF34445A), LocalTheme.current) else themeColor(Color(0x221FFFFFFF), LocalTheme.current), RoundedCornerShape(9.dp)),
                        contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Search, null, tint = if (focused) Color.White else themeColor(Color(0xFFD8E0EA), LocalTheme.current))
                    }
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) { content() }
        }
    }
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
                .background(if (focused) hues.a.copy(alpha = 0.18f) else themeColor(Color(0x99131F30), LocalTheme.current))
                .border(1.dp, if (focused) hues.a.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.10f), RoundedCornerShape(12.dp))
                .padding(horizontal = if (iconOnly) 0.dp else 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            leading(focused)
            if (!iconOnly) Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                Text(label, color = if (focused) hues.a else themeColor(Color(0xFF90A2B9), LocalTheme.current), fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(value, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun CompactFiveDayWeatherStrip(ui: UiCtx, width: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    val weather = ui.live.weather
    val days = weather?.days.orEmpty().take(5)
    FocusBox(Modifier.width(width).height(38.dp), RoundedCornerShape(10.dp), onClick = onClick) { focused ->
        Row(
            Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))
                .background(if (focused) Color(0x334FC7D8) else Color(0xAA22252A))
                .border(1.dp, if (focused) Color(0xFF72DDE0) else Color.White.copy(alpha = .13f), RoundedCornerShape(10.dp))
                .padding(horizontal = 3.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(1.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (days.isNotEmpty()) {
                days.forEach { day ->
                    Column(
                        Modifier.weight(1f).fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(day.label.take(3).uppercase(Locale("tr")), color = Color(0xFFBFC8D4), fontSize = 5.sp, maxLines = 1)
                        AnimatedWeatherGlyph(day.code, Color(0xFFFFD36F), Modifier.size(13.dp), windy = (weather?.wind ?: 0) >= 25)
                        Text("${day.max}°", color = Color.White, fontSize = 6.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            } else {
                if (weather != null) {
                    AnimatedWeatherGlyph(weather.code, Color(0xFFFFD36F), Modifier.size(17.dp), windy = (weather?.wind ?: 0) >= 25)
                    Column {
                        Text("HAVA", color = Color(0xFFBFC8D4), fontSize = 6.sp)
                        Text("${weather.temp}°C", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Text(if (ui.live.weatherFailed) "Hava verisi yok" else "Hava yükleniyor", color = Color.White, fontSize = 7.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun CompactStatusStrip(ui: UiCtx, compact: Boolean, narrow: Boolean = false, ultraCompact: Boolean = false) {
    var showQuickSettings by remember { mutableStateOf(false) }
    var showMarketDialog by remember { mutableStateOf(false) }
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
    if (showMarketDialog) MarketPulseDialog { showMarketDialog = false }
    if (showWeatherForecast) {
        Dialog(onDismissRequest = { showWeatherForecast = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Column(
                Modifier.fillMaxWidth(.90f).widthIn(max = 980.dp).clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(themeColor(Color(0xFF17283B), LocalTheme.current), themeColor(Color(0xFF101824), LocalTheme.current), themeColor(Color(0xFF172235), LocalTheme.current))))
                    .border(1.dp, themeColor(Color(0x66FFC857), LocalTheme.current), RoundedCornerShape(22.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("HAVA DURUMU", color = themeColor(Color(0xFFFFD36F), LocalTheme.current), fontSize = 14.sp, fontWeight = FontWeight.Black)
                        Text("${ui.city.name} • Günlük tahmin", color = themeColor(Color(0xFF9FB0C5), LocalTheme.current), fontSize = 9.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    FocusBox(Modifier.size(34.dp), RoundedCornerShape(10.dp), onClick = { showWeatherForecast = false }) { focused ->
                        Icon(Icons.Rounded.Close, "Kapat", tint = if (focused) themeColor(Color(0xFFFFD36F), LocalTheme.current) else Color.White, modifier = Modifier.size(18.dp))
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf(5, 15, 30).forEach { days ->
                        FocusBox(Modifier.weight(1f).height(34.dp), RoundedCornerShape(10.dp),
                            selected = selectedWeatherDays == days,
                            onClick = { selectedWeatherDays = days }) { focused ->
                            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))
                                .background(if (selectedWeatherDays == days) themeColor(Color(0x334FC7D8), LocalTheme.current) else Color.White.copy(alpha = .045f)),
                                contentAlignment = Alignment.Center) {
                                Text("$days GÜN", color = if (focused || selectedWeatherDays == days) themeColor(Color(0xFFFFD36F), LocalTheme.current) else themeColor(Color(0xFFD5E0ED), LocalTheme.current),
                                    fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                WeatherPanel(ui, Modifier.fillMaxWidth().height(if (selectedWeatherDays == 5) 188.dp else 218.dp),
                    forecast = true, forecastDays = selectedWeatherDays.coerceAtMost(15), editable = false)
                if (selectedWeatherDays == 30) {
                    Text("Bilgi: Ücretsiz hava durumu kaynağı günlük tahmini en fazla 15 gün için sağlıyor. 30 günlük görünümde yalnızca mevcut 15 günlük tahmin gösterilir; kalan günler için kesin veri üretilmez.",
                        color = themeColor(Color(0xFF9FB0C5), LocalTheme.current), fontSize = 9.sp)
                }
            }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (ultraCompact) 2.dp else 4.dp)) {
        CompactFiveDayWeatherStrip(
            ui,
            width = when { ultraCompact -> 27.dp; narrow -> 94.dp; compact -> 112.dp; else -> 122.dp },
            onClick = { showWeatherForecast = true }
        )
        CompactStatusChip(fxLabel, fxValue, widths[1], iconOnly = ultraCompact, onClick = { showMarketDialog = true }) { focused ->
            Text(when (fx?.title?.lowercase(Locale("tr", "TR"))) { "dolar" -> "$"; "euro" -> "€"; "sterlin" -> "£"; else -> fx?.title?.take(1) ?: "₺" }, color = hues.a, fontSize = if (ultraCompact) 13.sp else if (narrow) 17.sp else 20.sp, fontWeight = FontWeight.Bold)
        }
        CompactStatusChip("NAMAZ", prayerValue, widths[2], iconOnly = ultraCompact, onClick = { ui.go("prayer_settings") }) { focused ->
            Text("☪", color = hues.a, fontSize = if (ultraCompact) 14.sp else if (narrow) 17.sp else 20.sp, fontWeight = FontWeight.Bold)
        }
        FocusBox(Modifier.width(widths[3]).height(if (ultraCompact) 23.dp else 38.dp), RoundedCornerShape(10.dp),
            onClick = { ui.go("settings") }) { focused ->
            Column(
                Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))
                    .background(if (focused) Color(0x334FC7D8) else Color(0xAA22252A))
                    .border(1.dp, if (focused) Color(0xFFFFD36F) else Color.White.copy(alpha = .13f), RoundedCornerShape(10.dp)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(timeText, color = if (focused) Color(0xFFFFE39A) else Color.White,
                    fontSize = if (ultraCompact) 7.sp else if (narrow) 9.sp else 12.sp,
                    fontWeight = FontWeight.Black, maxLines = 1)
                if (!ultraCompact) Text("SAAT", color = Color(0xFFBFC8D4), fontSize = 6.sp, fontWeight = FontWeight.Bold)
            }
        }
        Column(
            Modifier.width(if (ultraCompact) 36.dp else 40.dp).height(if (ultraCompact) 25.dp else 38.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(1.dp), verticalAlignment = Alignment.CenterVertically) {
                DeviceQuickChip(Icons.Rounded.Wifi, "Wi-Fi", compact = narrow, ultraCompact = ultraCompact, tiny = true) { showQuickSettings = true }
                DeviceQuickChip(Icons.Rounded.VolumeUp, "Ses", compact = narrow, ultraCompact = ultraCompact, tiny = true) { showQuickSettings = true }
            }
            FocusBox(Modifier.size(if (ultraCompact) 19.dp else 21.dp), RoundedCornerShape(0.dp), onClick = { ui.go("notif") }) { focused ->
                Box(
                    Modifier.fillMaxSize()
                        .background(if (focused) hues.a.copy(alpha = 0.16f) else Color.Transparent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Notifications, null, tint = if (focused) Color.White else hues.a, modifier = Modifier.size(if (ultraCompact) 13.dp else 15.dp))
                    if (ui.live.notifCount > 0) {
                        Box(Modifier.align(Alignment.TopEnd).size(4.dp).clip(RoundedCornerShape(50)).background(themeColor(Color(0xFFFF5268), LocalTheme.current)))
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceQuickChip(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, compact: Boolean = false, ultraCompact: Boolean = false, tiny: Boolean = false, onClick: () -> Unit) {
    val hues = LocalTheme.current.hues
    FocusBox(Modifier.size(if (tiny) 19.dp else if (ultraCompact) 23.dp else if (compact) 27.dp else 34.dp), RoundedCornerShape(0.dp), onClick = onClick) { focused ->
        Box(Modifier.fillMaxSize().background(if (focused) hues.a.copy(alpha = .16f) else Color.Transparent), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, tint = if (focused) Color.White else hues.a, modifier = Modifier.size(if (tiny) 13.dp else if (ultraCompact) 15.dp else if (compact) 17.dp else 19.dp))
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
                Modifier.weight(1f).fillMaxHeight().padding(vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    Modifier.size(27.dp).clip(RoundedCornerShape(9.dp))
                        .background(if (active) hues.a.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.055f))
                        .border(1.dp, if (active) hues.a.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.075f), RoundedCornerShape(9.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null,
                        tint = if (active) hues.a else if (LocalTheme.current.light) themeColor(Color(0xFF455468), LocalTheme.current) else themeColor(Color(0xFFD5DFEC), LocalTheme.current),
                        modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.height(2.dp))
                Text(label, color = if (active) (if (LocalTheme.current.light) themeColor(Color(0xFF1C2938), LocalTheme.current) else Color.White) else if (LocalTheme.current.light) themeColor(Color(0xFF526174), LocalTheme.current) else themeColor(Color(0xFF9EACC0), LocalTheme.current),
                    fontSize = 6.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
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
                .background(themeColor(Color(0xFF172438), LocalTheme.current)).border(1.dp, hues.a.copy(alpha = .5f), RoundedCornerShape(20.dp))
                .padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Yan menü otomatik gizleme", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("Menü açıldıktan sonra ne zaman gizlensin?", color = themeColor(Color(0xFFB9C7DA), LocalTheme.current), fontSize = 10.sp)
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
                    .background(if (focused) hues.a.copy(alpha = .30f) else themeColor(Color(0xCC111C2B), LocalTheme.current))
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
            .background(if (LocalTheme.current.light) Brush.verticalGradient(listOf(themeColor(Color(0xFFF5F7FA), LocalTheme.current), themeColor(Color(0xFFE7EDF3), LocalTheme.current))) else Brush.verticalGradient(listOf(themeColor(Color(0xEE202D40), LocalTheme.current), themeColor(Color(0xE9111C2B), LocalTheme.current), themeColor(Color(0xD908111E), LocalTheme.current))))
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
            UbuntuDockAction("TÜMÜ", Icons.Rounded.GridView) { ui.goApps("Tümü") }
            // HayApp Center menüde hazırlanmış bir yer tutucudur; henüz etkin değildir.
            Box(
                Modifier.fillMaxWidth().height(42.dp).clip(RoundedCornerShape(13.dp))
                    .background(Color.White.copy(alpha = .035f))
                    .border(1.dp, Color.White.copy(alpha = .07f), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Icon(Icons.Rounded.Apps, null, tint = themeColor(Color(0xFF7F8DA1), LocalTheme.current).copy(alpha = .75f), modifier = Modifier.size(16.dp))
                    Text("HAYAPP CENTER", color = themeColor(Color(0xFF8997AA), LocalTheme.current), fontSize = 5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text("YAKINDA", color = themeColor(Color(0xFF68778B), LocalTheme.current), fontSize = 5.sp, maxLines = 1)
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
                        .background(if (focused) themeColor(Color(0xFF24364F), LocalTheme.current) else themeColor(Color(0xFF111D2E), LocalTheme.current))
                        .border(if (focused) 2.dp else 1.dp, if (focused) themeColor(Color(0xFFB7C8FF), LocalTheme.current) else themeColor(Color(0x557B9CC4), LocalTheme.current), RoundedCornerShape(12.dp))) {
                        if (app != null) Image(app.icon, app.label, Modifier.align(Alignment.Center).size(38.dp))
                        val artwork: Any? = item.artBitmap ?: item.artUri.takeIf { it.isNotBlank() }
                        if (artwork != null) AsyncImage(model = artwork, contentDescription = item.title, modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, themeColor(Color(0xF0000000), LocalTheme.current)))))
                        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(7.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            if (item.playing) Text("ŞİMDİ OYNATIYOR", color = themeColor(Color(0xFFFFD36F), LocalTheme.current), fontSize = 7.sp, fontWeight = FontWeight.Bold)
                            Text(item.title, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(item.appName, color = themeColor(Color(0xFFCAD6E8), LocalTheme.current), fontSize = 7.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                        .background(if (focused) themeColor(Color(0xFF24364F), LocalTheme.current) else themeColor(Color(0xFF111D2E), LocalTheme.current))
                        .border(if (focused) 2.dp else 1.dp, if (focused) themeColor(Color(0xFFB7C8FF), LocalTheme.current) else themeColor(Color(0x557B9CC4), LocalTheme.current), RoundedCornerShape(11.dp))) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(if (kind == "live") "CANLI TV" else "HAYALOS", color = themeColor(Color(0xFF9EACC0), LocalTheme.current), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                        if (entry.logo.isNotBlank()) {
                            AsyncImage(
                                model = entry.logo,
                                contentDescription = entry.title,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = if (poster) androidx.compose.ui.layout.ContentScale.Crop else androidx.compose.ui.layout.ContentScale.Fit
                            )
                        }
                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, themeColor(Color(0xF0000000), LocalTheme.current)))))
                        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(entry.title, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(entry.group.ifBlank { entry.sourceName }, color = themeColor(Color(0xFFCAD6E8), LocalTheme.current), fontSize = 7.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                color = themeColor(Color(0xFF9EACC0), LocalTheme.current),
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
                        color = themeColor(Color(0xFF9EACC0), LocalTheme.current),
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
                                    .background(if (focused) themeColor(Color(0xFF24364F), LocalTheme.current) else themeColor(Color(0xFF111D2E), LocalTheme.current))
                                    .border(
                                        if (focused) 2.dp else 1.dp,
                                        if (focused) themeColor(Color(0xFFB7C8FF), LocalTheme.current) else themeColor(Color(0x557B9CC4), LocalTheme.current),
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
                                        .background(Brush.verticalGradient(listOf(Color.Transparent, themeColor(Color(0xF0000000), LocalTheme.current))))
                                )
                                Column(
                                    Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(7.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    if (item.playing) {
                                        Text("ŞİMDİ OYNATIYOR", color = themeColor(Color(0xFFFFD36F), LocalTheme.current), fontSize = 7.sp, fontWeight = FontWeight.Bold)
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
                                        color = themeColor(Color(0xFFCAD6E8), LocalTheme.current),
                                        fontSize = 7.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (item.durationMs > 0L) {
                                        val progress = (item.positionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
                                        Box(
                                            Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(3.dp))
                                                .background(themeColor(Color(0x668B9AAF), LocalTheme.current))
                                        ) {
                                            Box(
                                                Modifier.fillMaxWidth(progress).height(3.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(themeColor(Color(0xFFFFD36F), LocalTheme.current))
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
                    color = themeColor(Color(0xFF788BA5), LocalTheme.current),
                    fontSize = 8.sp,
                    maxLines = 2
                )
            }
        } else if (ranked.isEmpty()) {
            Text(
                if (mobileMediaAccess) "Henüz içerik oynatılmadı. Bir TV uygulamasında video başlat; desteklenen medya oturumları burada görünecek."
                else "TV uygulamalarının tüm katalogları Android tarafından üçüncü taraf başlatıcılara açılmaz. Oynatma bilgileri için Bildirim Köprüsü erişimini etkinleştir.",
                color = themeColor(Color(0xFF9EACC0), LocalTheme.current),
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
                            .background(if (focused) themeColor(Color(0xFF24364F), LocalTheme.current) else themeColor(Color(0xFF111D2E), LocalTheme.current))
                            .border(if (focused) 2.dp else 1.dp, if (focused) themeColor(Color(0xFFB7C8FF), LocalTheme.current) else themeColor(Color(0x557B9CC4), LocalTheme.current), RoundedCornerShape(12.dp))) {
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
                            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, themeColor(Color(0xF0000000), LocalTheme.current)))))
                            Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(7.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(program.title, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(app?.label ?: program.packageName.substringAfterLast('.'), color = themeColor(Color(0xFFCAD6E8), LocalTheme.current), fontSize = 7.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                .background(Brush.verticalGradient(listOf(themeColor(Color(0xFF0B1528), LocalTheme.current), themeColor(Color(0xFF070D19), LocalTheme.current), themeColor(Color(0xFF030711), LocalTheme.current))))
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
                    Text("HayalOS TV deneyimine hoş geldin", color = themeColor(Color(0xFF9AAAC0), LocalTheme.current), fontSize = 8.sp)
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
                        .background(themeColor(Color(0x99101B2D), LocalTheme.current))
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
                        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(22.dp)).background(themeColor(Color(0xFF17263B), LocalTheme.current))) {
                            if (media?.art != null) {
                                Image(media.art, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                            } else {
                                if (featured != null) {
                                    Box(Modifier.align(Alignment.TopEnd).padding(16.dp).clip(RoundedCornerShape(12.dp)).background(themeColor(Color(0xAA101827), LocalTheme.current)).padding(8.dp)) {
                                        Text(featured.label, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(themeColor(Color(0xEE070B13), LocalTheme.current), themeColor(Color(0xB8070B13), LocalTheme.current), themeColor(Color(0x11070B13), LocalTheme.current)))))
                            Column(
                                Modifier.align(Alignment.CenterStart).fillMaxWidth(if (compact) .70f else .62f)
                                    .padding(if (compact) 16.dp else 26.dp),
                                verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 7.dp)
                            ) {
                                Text(if (media != null) "ŞİMDİ OYNATILIYOR" else "YÜKLÜ MEDYA UYGULAMALARI", color = themeColor(Color(0xFFFFD36F), LocalTheme.current), fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
                                Text(
                                    media?.title ?: featured?.label ?: "Medya uygulamalarını keşfet",
                                    color = Color.White, fontSize = if (compact) 24.sp else 36.sp,
                                    fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    media?.artist?.takeIf { it.isNotBlank() } ?: if (media != null) media.app else "Cihazındaki video platformları ve gerçek medya akışı.",
                                    color = themeColor(Color(0xFFE0E6F0), LocalTheme.current), fontSize = if (compact) 9.sp else 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis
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
                            Text("Tümünü Gör  →", color = themeColor(Color(0xFF9EACC0), LocalTheme.current), fontSize = 8.sp)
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
                                            .background(if (isFocused) themeColor(Color(0xFFF4F6FC), LocalTheme.current) else themeColor(Color(0xD916263C), LocalTheme.current), RoundedCornerShape(14.dp))
                                            .border(if (isFocused) 2.dp else 1.dp, if (isFocused) themeColor(Color(0xFFB7C8FF), LocalTheme.current) else themeColor(Color(0x557B9CC4), LocalTheme.current), RoundedCornerShape(14.dp)),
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
                            Text("${videoApps.size} uygulama", color = themeColor(Color(0xFF9EACC0), LocalTheme.current), fontSize = 8.sp)
                        }
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (videoApps.isEmpty()) item {
                                Text("Netflix, Prime Video, YouTube, Disney+, Exxen, Hulu, Stremio, TiviMate ve diğer yüklü video uygulamaları burada görünür.", color = themeColor(Color(0xFF9EACC0), LocalTheme.current), fontSize = 10.sp, modifier = Modifier.width(300.dp).padding(10.dp))
                            }
                            items(videoApps, key = { it.pkg }) { app ->
                                val latest = providerNotices.firstOrNull { it.packageName == app.pkg && (it.title.isNotBlank() || it.body.isNotBlank()) }
                                val currentMedia = media?.takeIf { it.packageName == app.pkg }
                                FocusBox(Modifier.width(if (compact) 124.dp else 160.dp).fillMaxHeight(), RoundedCornerShape(12.dp),
                                    onLongClick = { ui.sheet(app) }, onClick = { ui.open(app) }) { focused ->
                                    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))
                                        .background(if (focused) themeColor(Color(0xFFF4F6FC), LocalTheme.current) else themeColor(Color(0xD916263C), LocalTheme.current))
                                        .border(if (focused) 2.dp else 1.dp, if (focused) themeColor(Color(0xFFB7C8FF), LocalTheme.current) else themeColor(Color(0x557B9CC4), LocalTheme.current), RoundedCornerShape(12.dp))) {
                                        when {
                                            currentMedia?.art != null -> Image(currentMedia.art, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                                            latest?.image != null -> Image(latest.image.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                                            else -> Image(app.icon, app.label, Modifier.align(Alignment.Center).size(if (compact) 38.dp else 48.dp))
                                        }
                                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, themeColor(Color(0xE9000000), LocalTheme.current)))))
                                        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(8.dp)) {
                                            Text(app.label, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            val info = currentMedia?.title?.takeIf { it.isNotBlank() } ?: latest?.title?.takeIf { it.isNotBlank() }
                                            if (info != null) Text(info, color = themeColor(Color(0xFFE1E8F5), LocalTheme.current), fontSize = 8.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            else Text("Uygulamayı aç", color = themeColor(Color(0xFFB8C8FF), LocalTheme.current), fontSize = 7.sp)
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
                                Text("Spotify • YouTube Music ve diğerleri", color = themeColor(Color(0xFF9EACC0), LocalTheme.current), fontSize = 8.sp)
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(musicApps, key = { it.pkg }) { app ->
                                    FocusBox(Modifier.width(92.dp).height(54.dp), RoundedCornerShape(10.dp),
                                        onClick = { ui.open(app) }) { focused ->
                                        Row(Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))
                                            .background(if (focused) themeColor(Color(0xFFF4F6FC), LocalTheme.current) else themeColor(Color(0xD916263C), LocalTheme.current))
                                            .padding(7.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Image(app.icon, app.label, Modifier.size(28.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(app.label, color = if (focused) themeColor(Color(0xFF101827), LocalTheme.current) else Color.White, fontSize = 8.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
                listOf(themeColor(Color(0xFF111D30), LocalTheme.current), themeColor(Color(0xFF080D17), LocalTheme.current), themeColor(Color(0xFF050912), LocalTheme.current))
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
                        .background(Brush.linearGradient(listOf(theme.hues.a.copy(alpha = if (focused) 0.42f else 0.28f), themeColor(Color(0xFF172338), LocalTheme.current), themeColor(Color(0xFF080D17), LocalTheme.current))))) {
                        Column(Modifier.align(Alignment.CenterStart).fillMaxWidth(0.72f).padding(start = 22.dp, top = 15.dp, bottom = 15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("SİNEMA • ÖNE ÇIKAN", color = theme.hues.a, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                            Text(featured?.label ?: "İzleme dünyanı keşfet", color = Color.White, fontSize = if (compact) 24.sp else 32.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(ui.live.media?.title ?: "Uygulamalarına ve içeriklerine tek ekrandan ulaş.", color = themeColor(Color(0xFFD5DFEC), LocalTheme.current), fontSize = 10.sp, maxLines = 2)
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
                        .background(Brush.horizontalGradient(listOf(theme.hues.a.copy(alpha = if (focused) 0.38f else 0.24f), themeColor(Color(0xFF102622), LocalTheme.current), themeColor(Color(0xFF0A1418), LocalTheme.current))))) {
                        Column(Modifier.align(Alignment.CenterStart).fillMaxWidth(0.72f).padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("SANA ÖZEL", color = theme.hues.a, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(featured?.label ?: "Uygulamalarını keşfet", color = Color.White, fontSize = if (compact) 23.sp else 29.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(ui.live.media?.title ?: "Favorilerin, son açtıkların ve yayınların bir arada.", color = themeColor(Color(0xFFCBD5D1), LocalTheme.current), fontSize = 10.sp, maxLines = 2)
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
    val homeTheme = LocalTheme.current
    var continueItems by remember { mutableStateOf(emptyList<MosaicMediaEntry>()) }
    var movieItems by remember { mutableStateOf(emptyList<MosaicMediaEntry>()) }
    var seriesItems by remember { mutableStateOf(emptyList<MosaicMediaEntry>()) }
    var liveItems by remember { mutableStateOf(emptyList<MosaicMediaEntry>()) }
    var featuredIndex by remember { mutableIntStateOf(0) }
    var featuredFocused by remember { mutableStateOf(false) }
    var selectedMediaType by rememberSaveable { mutableStateOf("Trend") }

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
                // Ana sayfadaki Kanallar rafı yalnızca IPTV oynatıcısında favoriye alınan kanalları gösterir.
                val favoriteIds = IptvVault.favorites(context)
                val shownLive = allLive.filter { it.id in favoriteIds }
                continueItems = recent
                movieItems = movies
                seriesItems = series
                liveItems = shownLive.map { item ->
                    MosaicMediaEntry("iptv:" + item.sourceId + ":" + item.id, item.title,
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

    val featuredItems = remember(movieItems, seriesItems) {
        (movieItems + seriesItems)
            .distinctBy { it.title.trim().lowercase(Locale.ROOT) }
            .sortedByDescending { it.timestamp }
            .take(15)
    }
    val activeShelfEntries = remember(selectedMediaType, movieItems, seriesItems, liveItems) {
        when (selectedMediaType) {
            "Filmler" -> movieItems
            "Diziler" -> seriesItems
            "Canlı TV" -> liveItems
            else -> (movieItems + seriesItems)
                .distinctBy { it.title.trim().lowercase(Locale.ROOT) }
                .sortedByDescending { it.timestamp }
                .take(24)
        }
    }
    val activeShelfType = if (selectedMediaType == "Canlı TV") "live"
        else if (selectedMediaType == "Diziler") "series" else "movie"
    val activeShelfTitle = when (selectedMediaType) {
        "Filmler" -> "FİLMLER"
        "Diziler" -> "DİZİLER"
        "Canlı TV" -> "KANALLAR"
        else -> "TREND İÇERİKLER"
    }

    LaunchedEffect(featuredItems.size, featuredFocused) {
        if (featuredItems.size > 1 && !featuredFocused) {
            while (true) {
                delay(6_000L)
                featuredIndex = (featuredIndex + 1) % featuredItems.size
            }
        }
    }

    Column(
        modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 11.dp else 16.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().height(if (compact) 96.dp else 154.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            val featured = featuredItems.getOrNull(
                if (featuredItems.isEmpty()) 0 else featuredIndex.coerceIn(0, featuredItems.lastIndex)
            )
            FocusBox(
                Modifier.weight(if (homeTheme.visualStyle == 0) .92f else 1.28f).fillMaxHeight()
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown && featuredItems.size > 1) {
                            when (event.key) {
                                Key.DirectionLeft -> {
                                    featuredIndex = (featuredIndex - 1 + featuredItems.size) % featuredItems.size
                                    true
                                }
                                Key.DirectionRight -> {
                                    featuredIndex = (featuredIndex + 1) % featuredItems.size
                                    true
                                }
                                else -> false
                            }
                        } else false
                    }
                    .pointerInput(featuredItems.size) {
                        var dragDistance = 0f
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { _, amount -> dragDistance += amount },
                            onDragEnd = {
                                if (featuredItems.isNotEmpty() && kotlin.math.abs(dragDistance) > 42f) {
                                    featuredIndex = if (dragDistance < 0f)
                                        (featuredIndex + 1) % featuredItems.size
                                    else (featuredIndex - 1 + featuredItems.size) % featuredItems.size
                                }
                                dragDistance = 0f
                            },
                            onDragCancel = { dragDistance = 0f }
                        )
                    },
                mosaicShape(homeTheme, 15.dp),
                onClick = { openHomeMediaEntry(featured) }
            ) { focused ->
                SideEffect { featuredFocused = focused }
                val heroShape = mosaicShape(homeTheme, 13.dp)
                val heroSurface = when (homeTheme.visualStyle) {
                    1 -> Brush.linearGradient(listOf(Color(0xFF35251F), Color(0xFF17131A), Color(0xFF090D16)))
                    2 -> Brush.linearGradient(listOf(Color(0xA9D5E8F5), Color(0x886E8FA8), Color(0xAA344D62)))
                    3 -> Brush.verticalGradient(listOf(Color(0xFF343B47), Color(0xFF252C37), Color(0xFF1D232D)))
                    4 -> Brush.linearGradient(listOf(Color(0xFF092A3A), Color(0xFF071421), Color(0xFF160D2C)))
                    else -> Brush.linearGradient(listOf(accent.copy(alpha = .30f), Color(0xFF172338), Color(0xFF090F19)))
                }
                Box(Modifier.fillMaxSize()
                    .shadow(if (homeTheme.visualStyle == 2) 14.dp else if (homeTheme.visualStyle == 4) 9.dp else 0.dp, heroShape, clip = false)
                    .clip(heroShape)
                    .background(heroSurface)
                    .border(if (focused) 2.dp else if (homeTheme.visualStyle == 4) 1.5.dp else 1.dp,
                        if (homeTheme.visualStyle == 0) { if (focused) accent else Color.White.copy(alpha = .12f) }
                        else mosaicCardBorder(homeTheme, focused), heroShape)) {
                    if (featured?.artwork?.isNotBlank() == true) {
                        AsyncImage(model = featured.artwork, contentDescription = featured.title,
                            modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                    } else {
                        Icon(Icons.Rounded.Movie, null, tint = Color.White.copy(alpha = .16f),
                            modifier = Modifier.align(Alignment.Center).size(58.dp))
                    }
                    Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(
                        listOf(Color(0xF0080D16), Color(0xA8080D16), Color.Transparent)
                    )))
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                        listOf(Color.Transparent, Color(0xAA080D16), Color(0xEE080D16))
                    )))
                    Column(Modifier.align(Alignment.CenterStart).fillMaxWidth(.70f).padding(start = 12.dp, top = 7.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(featured?.title ?: "Filmleri keşfet", color = Color.White,
                            fontSize = if (compact) 13.sp else 17.sp, fontWeight = FontWeight.Black,
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("Tüm filmler  •  Ağ", color = Color(0xFFE8EAF0), fontSize = 8.sp, fontWeight = FontWeight.Medium)
                        Row(Modifier.padding(top = 2.dp).clip(mosaicShape(homeTheme, 7.dp))
                            .background(if (homeTheme.visualStyle == 2) Color(0x887C9DB3) else if (homeTheme.visualStyle == 4) Color(0xCC09243A) else Color(0xFF222633).copy(alpha = .92f))
                            .border(1.dp, if (homeTheme.visualStyle in 1..4) homeTheme.hues.a.copy(alpha = .55f) else Color.White.copy(alpha = .22f), mosaicShape(homeTheme, 7.dp))
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(13.dp))
                            Text("İzle", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    FocusBox(
                        Modifier.align(Alignment.CenterStart).padding(start = 7.dp).size(30.dp),
                        RoundedCornerShape(50),
                        onClick = { if (featuredItems.size > 1) featuredIndex = (featuredIndex - 1 + featuredItems.size) % featuredItems.size }
                    ) { arrowFocused ->
                        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(50))
                            .background(if (arrowFocused) accent.copy(alpha = .92f) else Color.Black.copy(alpha = .52f))
                            .border(1.dp, Color.White.copy(alpha = if (arrowFocused) .9f else .28f), RoundedCornerShape(50)),
                            contentAlignment = Alignment.Center) {
                            Text("‹", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    FocusBox(
                        Modifier.align(Alignment.CenterEnd).padding(end = 7.dp).size(30.dp),
                        RoundedCornerShape(50),
                        onClick = { if (featuredItems.size > 1) featuredIndex = (featuredIndex + 1) % featuredItems.size }
                    ) { arrowFocused ->
                        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(50))
                            .background(if (arrowFocused) accent.copy(alpha = .92f) else Color.Black.copy(alpha = .52f))
                            .border(1.dp, Color.White.copy(alpha = if (arrowFocused) .9f else .28f), RoundedCornerShape(50)),
                            contentAlignment = Alignment.Center) {
                            Text("›", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Row(Modifier.align(Alignment.BottomEnd).padding(start = 4.dp, end = 8.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(featuredItems.size.coerceAtLeast(1).coerceAtMost(15)) { dot ->
                            Box(Modifier.width(if (dot == featuredIndex % featuredItems.size.coerceAtLeast(1)) 13.dp else 4.dp)
                                .height(4.dp).clip(RoundedCornerShape(4.dp))
                                .background(if (dot == featuredIndex % featuredItems.size.coerceAtLeast(1)) Color.White else Color.White.copy(alpha = .42f)))
                        }
                        Text("${if (featuredItems.isEmpty()) 1 else featuredIndex % featuredItems.size + 1} / ${featuredItems.size.coerceAtLeast(1).coerceAtMost(15)}",
                            color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }

            Column(Modifier.weight(if (homeTheme.visualStyle == 0) 2.08f else 1.72f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.width(3.dp).height(13.dp).clip(RoundedCornerShape(2.dp)).background(if (homeTheme.visualStyle == 0) Color(0xFFFFC400) else accent))
                    Text("İZLEMEYE DEVAM ET", color = Color.White, fontSize = 8.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = .8.sp)
                }
                // Referans tasarımdaki gibi banner'ın yanında tek yatay devam et rafı.
                repeat(if (homeTheme.visualStyle == 0) 2 else 1) { row ->
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        repeat(3) { col ->
                            val item = continueItems.getOrNull(row * 3 + col)
                            if (item != null) {
                                FocusBox(Modifier.weight(1f).fillMaxHeight(), mosaicShape(homeTheme, 7.dp),
                                    onClick = {
                                        val launched = item.packageName.isNotBlank() && launchPkg(context, item.packageName)
                                        if (!launched) ui.go(if (item.kind == "media" || item.kind == "tv") "nowplaying" else "iptv")
                                    }) { focused ->
                                    Row(Modifier.fillMaxSize().clip(mosaicShape(homeTheme, 7.dp))
                                        .background(if (homeTheme.visualStyle == 0) { if (focused) accent.copy(alpha = .20f) else Color(0xAA1B2738) } else mosaicCardFill(homeTheme, focused))
                                        .border(if (focused) 2.dp else 1.dp,
                                            if (homeTheme.visualStyle == 0) { if (focused) accent else Color.White.copy(alpha = .10f) }
                                            else mosaicCardBorder(homeTheme, focused), mosaicShape(homeTheme, 7.dp))
                                        .padding(5.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Box(Modifier.fillMaxHeight().weight(.34f).clip(mosaicShape(homeTheme, 5.dp))
                                            .background(if (homeTheme.visualStyle == 2) Color(0x557A9BB3) else Color(0xFF26364A)), contentAlignment = Alignment.Center) {
                                            if (item.artwork.isNotBlank()) AsyncImage(model = item.artwork, contentDescription = item.title,
                                                modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                                            else Icon(Icons.Rounded.PlayArrow, null, tint = Color.White.copy(alpha = .65f), modifier = Modifier.size(20.dp))
                                        }
                                        Column(Modifier.weight(.66f).fillMaxHeight(), verticalArrangement = Arrangement.Center) {
                                            Text(item.title, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold,
                                                maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            Text(item.subtitle, color = Color(0xFFB8C5D5), fontSize = 6.sp,
                                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            val progress = if (item.durationMs > 0L) (item.positionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f) else 0f
                                            Box(Modifier.fillMaxWidth().padding(top = 4.dp).height(3.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = .20f))) {
                                                if (progress > 0f) Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(accent))
                                            }
                                            Text(if (progress > 0f) "Devam et" else "Devam et", color = accent, fontSize = 6.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                    }
                                }
                            } else if (homeTheme.visualStyle != 0) {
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

        if (homeTheme.visualStyle == 0) {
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
                }) { ui.go("iptv") }
        } else {
        Row(
            Modifier.fillMaxWidth().height(if (compact) 27.dp else 34.dp).focusGroup(),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf("Trend", "Filmler", "Diziler", "Canlı TV").forEach { kind ->
                val isSelected = selectedMediaType == kind
                val tabShape = when (homeTheme.visualStyle) {
                    1 -> RoundedCornerShape(6.dp)
                    2 -> RoundedCornerShape(50)
                    3 -> RoundedCornerShape(9.dp)
                    4 -> CutCornerShape(5.dp)
                    else -> RoundedCornerShape(7.dp)
                }
                FocusBox(
                    Modifier.weight(1f).fillMaxHeight(),
                    tabShape,
                    selected = isSelected,
                    onClick = { selectedMediaType = kind }
                ) { focused ->
                    Box(
                        Modifier.fillMaxSize().clip(tabShape)
                            .background(
                                when {
                                    isSelected || focused -> when (homeTheme.visualStyle) {
                                        1 -> Brush.verticalGradient(listOf(Color(0xFF6B4B26), Color(0xFF2D2118)))
                                        2 -> Brush.verticalGradient(listOf(Color(0xDDEAF5FC), Color(0x99B9D0DF)))
                                        3 -> Brush.verticalGradient(listOf(Color(0xFF465365), Color(0xFF303A49)))
                                        4 -> Brush.linearGradient(listOf(Color(0xCC087E9D), Color(0xCC43227D)))
                                        else -> Brush.linearGradient(listOf(accent.copy(alpha = .38f), accent.copy(alpha = .14f)))
                                    }
                                    homeTheme.visualStyle == 2 -> Brush.verticalGradient(listOf(Color(0x447E9FB5), Color(0x223B5369)))
                                    homeTheme.visualStyle == 3 -> Brush.verticalGradient(listOf(Color(0xFF2B323E), Color(0xFF242B35)))
                                    homeTheme.visualStyle == 4 -> Brush.linearGradient(listOf(Color(0xCC081C2C), Color(0xCC100D25)))
                                    else -> Brush.verticalGradient(listOf(Color(0x88151C29), Color(0xAA0B111C)))
                                }
                            )
                            .border(
                                if (focused) 2.dp else if (isSelected) 1.5.dp else 1.dp,
                                if (focused || isSelected) homeTheme.hues.a
                                else if (homeTheme.visualStyle == 2) Color.White.copy(alpha = .25f)
                                else Color.White.copy(alpha = .10f),
                                tabShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            kind.uppercase(Locale("tr", "TR")),
                            color = if (homeTheme.visualStyle == 2 && (focused || isSelected)) Color(0xFF183247) else Color.White,
                            fontSize = if (compact) 8.sp else 10.sp,
                            fontWeight = if (focused || isSelected) FontWeight.Black else FontWeight.SemiBold,
                            letterSpacing = if (homeTheme.visualStyle == 4) .9.sp else .3.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        MosaicContentShelf(
            activeShelfTitle, activeShelfEntries, compact, accent,
            categoryType = activeShelfType,
            onEntryClick = { item -> openHomeMediaEntry(item) }
        ) { openHomeMediaEntry(activeShelfEntries.firstOrNull()) }

        val referenceApps = if (ui.favorites.isNotEmpty()) ui.favorites else ui.recents
        if (ui.cfg.wRecent.value || ui.cfg.wFav.value) {
            AppRowPanel(
                ui,
                "UYGULAMA KAYNAKLARI",
                referenceApps,
                "Son kullanılan veya favoriye aldığın uygulamalar burada görünecek.",
                Modifier.fillMaxWidth().height(if (compact) 62.dp else 82.dp),
                if (compact) 25.dp else 32.dp
            )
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
        val slant = size.width * 0.18f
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

private val HayalMovieCategoryPalette = listOf(
    Color(0xFFE5C34D), Color(0xFF167FC0), Color(0xFF168DB5), Color(0xFF8736B5),
    Color(0xFFD83D52), Color(0xFFD94A8C), Color(0xFF148D83), Color(0xFFE27625),
    Color(0xFF354E9C), Color(0xFFC13A87), Color(0xFF244C83), Color(0xFFB62F48),
    Color(0xFF85733A), Color(0xFF398D83), Color(0xFF8A6A2A), Color(0xFFB45A35)
)
private val HayalSeriesCategoryPalette = listOf(
    Color(0xFFE5C34D), Color(0xFF167FC0), Color(0xFFD83D52), Color(0xFF8736B5),
    Color(0xFFD94A8C), Color(0xFFB62F48), Color(0xFF244C83), Color(0xFF148D83),
    Color(0xFFE27625), Color(0xFF354E9C), Color(0xFFC13A87), Color(0xFF398D83)
)
private val HayalChannelCategoryPalette = listOf(
    Color(0xFFE5C34D), Color(0xFF167FC0), Color(0xFFD83D52), Color(0xFF268E48),
    Color(0xFF168D83), Color(0xFF244C83), Color(0xFF8736B5), Color(0xFFE0A52E),
    Color(0xFFC13A87), Color(0xFFE27625), Color(0xFF6E4C9C), Color(0xFF398D83)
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
    val theme = LocalTheme.current
    if (theme.visualStyle == 0) {
        Box(
            Modifier.fillMaxWidth().padding(start = 31.dp, end = 2.dp).height(1.dp)
                .background(Brush.horizontalGradient(listOf(
                    Color.Transparent,
                    themeColor(Color(0x66B88618), theme),
                    themeColor(Color(0xFFFFD45A), theme),
                    themeColor(Color(0x66B88618), theme),
                    Color.Transparent
                )))
        )
    } else {
        val lineAccent = theme.hues.a
        val lineSoft = lineAccent.copy(alpha = when (theme.visualStyle) { 2 -> .34f; 3 -> .12f; else -> .42f })
        Box(
            Modifier.fillMaxWidth().padding(start = 31.dp, end = 2.dp).height(1.dp)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, lineSoft, lineAccent.copy(alpha = if (theme.visualStyle == 3) .24f else .88f), lineSoft, Color.Transparent)))
        )
    }
}

private fun turkishPosterKindLabel(rawKind: String): String {
    val key = rawKind.trim().lowercase(Locale.ROOT)
        .replace('-', '_').replace(' ', '_')
    return when {
        key in setOf("movie", "film", "movies", "feature", "feature_film") -> "FİLM"
        key in setOf("series", "tv_series", "show", "season", "episode", "tv_episode") -> "DİZİ"
        key in setOf("live", "channel", "channels", "tv", "live_tv") -> "KANAL"
        key.contains("documentary") || key == "doc" -> "BELGESEL"
        key.contains("animation") || key.contains("cartoon") || key == "anime" -> "ANİMASYON"
        key.contains("sport") -> "SPOR"
        key.contains("music") || key == "audio" || key == "song" -> "MÜZİK"
        key.contains("game") -> "OYUN"
        key.contains("news") -> "HABER"
        key.contains("kids") || key.contains("children") -> "ÇOCUK"
        key.contains("trailer") -> "FRAGMAN"
        key.contains("podcast") -> "PODCAST"
        key.contains("concert") -> "KONSER"
        key.contains("talk") -> "SÖYLEŞİ"
        key.contains("short") -> "KISA FİLM"
        key.isBlank() -> "DİĞER"
        else -> key.replace('_', ' ').uppercase(Locale("tr", "TR"))
    }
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
    if (LocalTheme.current.visualStyle == 0) {
        MosaicContentShelfLegacy(title, entries, compact, accent, categoryType, actionLabel, onEntryClick, onAction)
    } else {
        MosaicContentShelfReference(title, entries, compact, accent, categoryType, actionLabel, onEntryClick, onAction)
    }
}

@Composable
private fun MosaicContentShelfLegacy(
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
    val shelfAccent = when (categoryType) {
        "movie" -> Color(0xFFFFC85A)
        "series" -> Color(0xFF65DAD4)
        "live" -> Color(0xFFFFA66B)
        else -> accent
    }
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
    val shelfCardHeight = if (compact) 66.dp else 100.dp
    val shelfCategoryHeight = if (compact) 16.dp else 25.dp
    val shelfContentHeight = shelfCategoryHeight + 5.dp + shelfCardHeight
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.width(if (compact) 28.dp else 30.dp).height(shelfContentHeight)
                .clip(RoundedCornerShape(8.dp))
                .background(shelfAccent.copy(alpha = .075f))
                .border(1.dp, shelfAccent.copy(alpha = .42f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.foundation.Canvas(Modifier.align(Alignment.CenterStart).fillMaxHeight().width(2.dp)) {
                drawLine(shelfAccent.copy(alpha = .9f),
                    androidx.compose.ui.geometry.Offset(size.width / 2f, 0f),
                    androidx.compose.ui.geometry.Offset(size.width / 2f, size.height),
                    1.5.dp.toPx())
            }
            Text(title, modifier = Modifier.graphicsLayer { rotationZ = -90f },
                color = shelfAccent, fontSize = if (compact) 9.sp else 10.sp,
                fontWeight = FontWeight.Black, letterSpacing = 1.25.sp, maxLines = 1)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(Modifier.fillMaxWidth().height(shelfCategoryHeight), verticalAlignment = Alignment.CenterVertically) {
                LazyRow(
                    modifier = Modifier.weight(1f).fillMaxHeight().clipToBounds().focusGroup(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
            itemsIndexed(categories, key = { _, category -> "cat-$categoryType-$category" }) { index, category ->
                val selected = selectedCategory == category
                val palette = when (categoryType) {
                    "movie" -> HayalMovieCategoryPalette
                    "series" -> HayalSeriesCategoryPalette
                    "live" -> HayalChannelCategoryPalette
                    else -> HayalMovieCategoryPalette
                }
                val categoryColor = themeColor(palette[index % palette.size], LocalTheme.current)
                val categoryWidth = (category.length * (if (compact) 5.2f else 6.8f) +
                    (if (compact) 18f else 24f)).coerceIn(if (compact) 46f else 54f, if (compact) 108f else 132f)
                FocusBox(Modifier.height(if (compact) 16.dp else 24.dp).width(categoryWidth.dp),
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
                            fontSize = if (compact) 8.sp else 10.sp, fontWeight = if (selected || focused) FontWeight.Black else FontWeight.Bold,
                            maxLines = 1)
                    }
                }
            }
        }
            }
            if (actionLabel != null) {
                FocusBox(Modifier.height(21.dp).widthIn(min = 58.dp),
                    RoundedCornerShape(6.dp), onClick = onAction) { focused ->
                    Box(Modifier.fillMaxSize().background(themeColor(Color(0xFF171D28), LocalTheme.current), RoundedCornerShape(6.dp))
                        .border(1.dp, if (focused) themeColor(Color(0xFFFFC400), LocalTheme.current) else Color.White.copy(alpha = .16f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 5.dp), contentAlignment = Alignment.Center) {
                        Text(actionLabel, color = if (focused) themeColor(Color(0xFFFFC400), LocalTheme.current) else themeColor(Color(0xFFB9C7D9), LocalTheme.current), fontSize = 6.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        if (filteredEntries.isEmpty()) {
            Box(Modifier.fillMaxWidth().height(if (compact) 66.dp else 78.dp).clip(RoundedCornerShape(9.dp))
                .background(themeColor(Color(0x441B2738), LocalTheme.current)), contentAlignment = Alignment.CenterStart) {
                Text(if (entries.isEmpty() && categoryType == "live") "Favoriye eklediğin kanallar burada görünecek. Canlı TV bölümünden yıldız simgesiyle favori ekleyebilirsin." else if (entries.isEmpty()) "Bu bölümde henüz içerik yok. Kaynaklarını yenilediğinde içerikler burada görünecek." else "Bu kategoride henüz içerik bulunamadı. Diğer kategorileri veya Tümü'nü deneyebilirsin.",
                    Modifier.padding(horizontal = 12.dp), color = themeColor(Color(0xFF8F9DB0), LocalTheme.current), fontSize = 8.sp, maxLines = 2)
            }
        } else {
            LazyRow(state = posterRowState, modifier = Modifier.fillMaxWidth().clipToBounds(),
                horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                itemsIndexed(filteredEntries, key = { _, item -> item.id }) { index, item ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    FocusBox(Modifier.width(if (item.kind == "live") { if (compact) 128.dp else 178.dp } else { if (compact) 128.dp else 210.dp }).height(shelfCardHeight),
                        RoundedCornerShape(7.dp), onClick = { onEntryClick?.invoke(item) ?: onAction() }) { focused ->
                        if (focused) focusedPosterIndex = index else if (focusedPosterIndex == index) focusedPosterIndex = -1
                        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(7.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(themeColor(Color(0xFF1C2A3D), LocalTheme.current), themeColor(Color(0xFF080F1B), LocalTheme.current))
                                )
                            )
                            .border(
                                if (focused) 2.dp else 1.dp,
                                if (focused) themeColor(Color(0xFFFFD45A), LocalTheme.current) else themeColor(Color(0x55D5A62A), LocalTheme.current),
                                RoundedCornerShape(7.dp)
                            )) {
                            if (item.artwork.isNotBlank()) AsyncImage(model = item.artwork, contentDescription = item.title,
                                modifier = Modifier.fillMaxSize(), contentScale = if (item.kind == "live") androidx.compose.ui.layout.ContentScale.Fit else androidx.compose.ui.layout.ContentScale.Crop)
                            else Icon(if (item.kind == "live") Icons.Rounded.LiveTv else Icons.Rounded.Movie, null,
                                tint = Color.White.copy(alpha = .55f), modifier = Modifier.align(Alignment.Center).size(24.dp))
                            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, themeColor(Color(0xEE000000), LocalTheme.current)))))
                            Box(
                                Modifier.align(Alignment.TopStart).padding(5.dp)
                                    .background(Color(0xCC101820), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 5.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    turkishPosterKindLabel(item.kind),
                                    color = Color.White, fontSize = 6.sp, fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                            Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(6.dp)) {
                                Text(item.title, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold,
                                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(item.subtitle, color = themeColor(Color(0xFFCBD6E5), LocalTheme.current), fontSize = 6.sp,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    if (index < filteredEntries.lastIndex) {
                        Box(Modifier.width(1.dp).height(if (compact) 50.dp else 76.dp)
                            .background(themeColor(Color(0x66D5A62A), LocalTheme.current)))
                    }
                    }
                }
            }
        }
        }
    }
}


@Composable
private fun MosaicContentShelfReference(
    title: String,
    entries: List<MosaicMediaEntry>,
    compact: Boolean,
    accent: Color,
    categoryType: String,
    actionLabel: String? = null,
    onEntryClick: ((MosaicMediaEntry) -> Unit)? = null,
    onAction: () -> Unit
) {
    val theme = LocalTheme.current
    val categories = remember(categoryType) { mediaShelfCategories(categoryType) }
    val shelfAccent = if (theme.visualStyle in 1..4) theme.hues.a else when (categoryType) {
        "movie" -> Color(0xFFFFC85A)
        "series" -> Color(0xFF65DAD4)
        "live" -> Color(0xFFFFA66B)
        else -> accent
    }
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
    val shelfCardHeight = if (compact) 66.dp else 100.dp
    val shelfCategoryHeight = if (compact) 16.dp else 25.dp
    val shelfContentHeight = shelfCategoryHeight + 5.dp + shelfCardHeight
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(Modifier.fillMaxWidth().height(if (compact) 18.dp else 24.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Box(Modifier.width(if (compact) 3.dp else 4.dp).height(if (compact) 12.dp else 16.dp)
                .clip(RoundedCornerShape(3.dp)).background(shelfAccent))
            Text(title, color = shelfAccent, fontSize = if (compact) 9.sp else 11.sp,
                fontWeight = FontWeight.Black, letterSpacing = 1.2.sp, maxLines = 1)
            Spacer(Modifier.weight(1f))
            Text(when (theme.visualStyle) {
                1 -> "CINEMATIC"
                2 -> "GLASS"
                3 -> "MATERIAL"
                4 -> "CYBER"
                else -> ""
            }, color = shelfAccent.copy(alpha = .62f), fontSize = 7.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 1.sp, maxLines = 1)
        }
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(Modifier.fillMaxWidth().height(shelfCategoryHeight), verticalAlignment = Alignment.CenterVertically) {
                LazyRow(
                    modifier = Modifier.weight(1f).fillMaxHeight().clipToBounds().focusGroup(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
            itemsIndexed(categories, key = { _, category -> "cat-$categoryType-$category" }) { index, category ->
                val selected = selectedCategory == category
                val palette = when (categoryType) {
                    "movie" -> HayalMovieCategoryPalette
                    "series" -> HayalSeriesCategoryPalette
                    "live" -> HayalChannelCategoryPalette
                    else -> HayalMovieCategoryPalette
                }
                val categoryColor = themeColor(palette[index % palette.size], LocalTheme.current)
                val categoryWidth = (category.length * (if (compact) 5.2f else 6.8f) +
                    (if (compact) 18f else 24f)).coerceIn(if (compact) 46f else 54f, if (compact) 108f else 132f)
                val chipShape = when (theme.visualStyle) {
                    1 -> RoundedCornerShape(10.dp)
                    2 -> RoundedCornerShape(50)
                    3 -> RoundedCornerShape(8.dp)
                    4 -> CutCornerShape(5.dp)
                    else -> HayalCategoryRibbonShape()
                }
                FocusBox(Modifier.height(if (compact) 16.dp else 24.dp).width(categoryWidth.dp),
                    chipShape,
                    onClick = { selectedCategory = category }) { focused ->
                    val chipBorder = when {
                        focused || selected -> if (theme.visualStyle == 0) themeColor(Color(0xFFFFC400), theme) else shelfAccent
                        theme.visualStyle == 2 -> Color.White.copy(alpha = .24f)
                        theme.visualStyle == 3 -> Color.White.copy(alpha = .08f)
                        theme.visualStyle == 4 -> shelfAccent.copy(alpha = .58f)
                        else -> Color.White.copy(alpha = .24f)
                    }
                    Box(
                        Modifier.fillMaxSize().clip(chipShape)
                            .background(mosaicChipFill(theme, categoryColor, selected, focused))
                            .border(
                                if (focused) 2.dp else if (selected) 1.5.dp else .75.dp,
                                chipBorder,
                                chipShape
                            )
                            .padding(start = 7.dp, end = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(category, color = if (theme.visualStyle == 2 && (selected || focused)) Color(0xFF112638) else Color.White,
                            fontSize = if (compact) 8.sp else 10.sp, fontWeight = if (selected || focused) FontWeight.Black else FontWeight.Bold,
                            maxLines = 1)
                    }
                }
            }
        }
            }
            if (actionLabel != null) {
                FocusBox(Modifier.height(21.dp).widthIn(min = 58.dp),
                    mosaicShape(theme, 6.dp), onClick = onAction) { focused ->
                    val actionShape = mosaicShape(theme, 6.dp)
                    val actionFill = if (theme.visualStyle == 0) themeColor(Color(0xFF171D28), theme)
                        else mosaicCardFill(theme, focused)
                    val actionBorder = if (theme.visualStyle == 0) {
                        if (focused) themeColor(Color(0xFFFFC400), theme) else Color.White.copy(alpha = .16f)
                    } else mosaicCardBorder(theme, focused)
                    Box(Modifier.fillMaxSize().background(actionFill, actionShape)
                        .border(1.dp, actionBorder, actionShape)
                        .padding(horizontal = 5.dp), contentAlignment = Alignment.Center) {
                        Text(actionLabel, color = if (focused) {
                            if (theme.visualStyle == 0) themeColor(Color(0xFFFFC400), theme) else theme.hues.a
                        } else themeColor(Color(0xFFB9C7D9), theme), fontSize = 6.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        if (filteredEntries.isEmpty()) {
            Box(Modifier.fillMaxWidth().height(if (compact) 66.dp else 78.dp).clip(RoundedCornerShape(9.dp))
                .background(themeColor(Color(0x441B2738), LocalTheme.current)), contentAlignment = Alignment.CenterStart) {
                Text(if (entries.isEmpty() && categoryType == "live") "Favoriye eklediğin kanallar burada görünecek. Canlı TV bölümünden yıldız simgesiyle favori ekleyebilirsin." else if (entries.isEmpty()) "Bu bölümde henüz içerik yok. Kaynaklarını yenilediğinde içerikler burada görünecek." else "Bu kategoride henüz içerik bulunamadı. Diğer kategorileri veya Tümü'nü deneyebilirsin.",
                    Modifier.padding(horizontal = 12.dp), color = themeColor(Color(0xFF8F9DB0), LocalTheme.current), fontSize = 8.sp, maxLines = 2)
            }
        } else {
            LazyRow(state = posterRowState, modifier = Modifier.fillMaxWidth().clipToBounds(),
                horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                itemsIndexed(filteredEntries, key = { _, item -> item.id }) { index, item ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    val posterShape = mosaicShape(theme, 7.dp)
                    FocusBox(Modifier.width(if (item.kind == "live") { if (compact) 128.dp else 178.dp } else { if (compact) 128.dp else 210.dp }).height(shelfCardHeight),
                        posterShape, onClick = { onEntryClick?.invoke(item) ?: onAction() }) { focused ->
                        if (focused) focusedPosterIndex = index else if (focusedPosterIndex == index) focusedPosterIndex = -1
                        val posterBackground = when (theme.visualStyle) {
                            2 -> Brush.verticalGradient(listOf(Color(0xFF647F95), Color(0xFF344D63)))
                            3 -> Brush.verticalGradient(listOf(Color(0xFF343C49), Color(0xFF252C37)))
                            4 -> Brush.verticalGradient(listOf(Color(0xFF12324A), Color(0xFF071523)))
                            else -> Brush.verticalGradient(listOf(themeColor(Color(0xFF1C2A3D), theme), themeColor(Color(0xFF080F1B), theme)))
                        }
                        Box(Modifier.fillMaxSize().clip(posterShape)
                            .background(posterBackground)
                            .border(when { focused && theme.visualStyle == 4 -> 2.5.dp; focused -> 2.dp; else -> 1.dp },
                                if (theme.visualStyle == 0) {
                                    if (focused) themeColor(Color(0xFFFFD45A), theme) else themeColor(Color(0x55D5A62A), theme)
                                } else mosaicCardBorder(theme, focused), posterShape)) {
                            if (item.artwork.isNotBlank()) AsyncImage(model = item.artwork, contentDescription = item.title,
                                modifier = Modifier.fillMaxSize(), contentScale = if (item.kind == "live") androidx.compose.ui.layout.ContentScale.Fit else androidx.compose.ui.layout.ContentScale.Crop)
                            else Icon(if (item.kind == "live") Icons.Rounded.LiveTv else Icons.Rounded.Movie, null,
                                tint = Color.White.copy(alpha = .55f), modifier = Modifier.align(Alignment.Center).size(24.dp))
                            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, themeColor(Color(0xEE000000), LocalTheme.current)))))
                            Box(
                                Modifier.align(Alignment.TopStart).padding(5.dp)
                                    .background(Color(0xCC101820), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 5.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    turkishPosterKindLabel(item.kind),
                                    color = Color.White, fontSize = 6.sp, fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                            Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(6.dp)) {
                                Text(item.title, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold,
                                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(item.subtitle, color = themeColor(Color(0xFFCBD6E5), LocalTheme.current), fontSize = 6.sp,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    if (index < filteredEntries.lastIndex) {
                        Box(Modifier.width(1.dp).height(if (compact) 50.dp else 76.dp)
                            .background(shelfAccent.copy(alpha = if (theme.visualStyle == 3) .14f else .42f)))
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
    val currentTheme = LocalTheme.current
    val style = currentTheme.visualStyle
    val navShape = mosaicShape(currentTheme, 9.dp)
    val navAccent = if (style in 1..4) currentTheme.hues.a else themeColor(Color(0xFFFFD52E), currentTheme)
    val navSurface = when {
        suStyle -> Brush.linearGradient(listOf(Color(0xFF16464B), Color(0xFF1B5260), Color(0xFF20264B)))
        style == 2 -> Brush.linearGradient(listOf(Color(0x667E9FB5), Color(0x44718AA0)))
        style == 3 -> Brush.verticalGradient(listOf(Color(0xFF343B47), Color(0xFF2B323E)))
        style == 4 -> Brush.linearGradient(listOf(Color(0xCC0C2A3A), Color(0xCC11122B)))
        style == 1 -> Brush.verticalGradient(listOf(Color(0x442C3038), Color(0x22090D16)))
        else -> Brush.verticalGradient(listOf(Color(0x332C3A42), Color.Transparent))
    }
    val navOutline = when {
        suStyle -> Color(0xFF62E6D0)
        style == 2 -> Color.White.copy(alpha = 0.24f)
        style == 4 -> navAccent.copy(alpha = 0.65f)
        else -> Color.White.copy(alpha = .18f)
    }
    FocusBox(modifier.fillMaxWidth().height(if (ultraCompact) 34.dp else if (compact) 40.dp else 48.dp), navShape, onClick = onClick) { focused ->
        val active = selected || focused
        val focusedOutline = if (focused && style in 1..4) navAccent else navOutline
        Column(
            Modifier.fillMaxSize().clip(navShape)
                .background(
                    if (style == 0 && !suStyle) {
                        Brush.verticalGradient(listOf(
                            if (focused) Color(0x332C3A42) else Color(0x001A1712),
                            Color.Transparent
                        ))
                    } else navSurface
                )
                .border(
                    when {
                        style == 0 -> if (suStyle || focused) 1.dp else 0.dp
                        suStyle || focused -> 1.5.dp
                        style == 2 -> .75.dp
                        else -> 0.dp
                    },
                    focusedOutline, navShape
                )
                .padding(vertical = if (ultraCompact) 1.dp else if (compact) 2.dp else 3.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(Modifier.size(if (ultraCompact) 17.dp else if (compact) 20.dp else 23.dp), contentAlignment = Alignment.Center) {
                Icon(if (suStyle) Icons.Rounded.WaterDrop else icon, null,
                    tint = if (suStyle) themeColor(Color(0xFF79F0DC), currentTheme) else if (active) navAccent else themeColor(Color(0xFFE5E8ED), currentTheme),
                    modifier = Modifier.size(if (ultraCompact) 15.dp else if (compact) 17.dp else 20.dp))
                if (suStyle) Icon(Icons.Rounded.AutoAwesome, null, tint = themeColor(Color(0xFFFFD66B), LocalTheme.current),
                    modifier = Modifier.align(Alignment.TopEnd).size(if (ultraCompact) 8.dp else 10.dp))
            }
            val displayLabel = if (shortLabels) when (label) {
                "ANA SAYFA" -> "ANA"
                "UYGULAMALAR" -> "UYG."
                "HAYSTORE" -> "MAĞAZA"
                "AYARLAR" -> "AYAR"
                "CANLI TV" -> "TV"
                else -> label
            } else label
            Text(displayLabel, color = if (suStyle) Color(0xFF9FF5E7) else if (active) navAccent else Color.White.copy(alpha = .88f),
                fontSize = if (ultraCompact) 7.sp else if (compact) 9.5.sp else 11.sp,
                fontWeight = if (active || suStyle) FontWeight.Black else FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Clip)
            Box(Modifier.fillMaxWidth(if (active) .72f else 0f).height(2.dp)
                .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                .background(if (active) navAccent else Color.Transparent))
        }
    }
}

@Composable
private fun MosaicTvHome(ui: UiCtx, theme: AppTheme) {
    val c = ui.cfg
    val homeContext = LocalContext.current
    val homeBackground = when (theme.visualStyle) {
        1 -> Brush.linearGradient(listOf(Color(0xFF1B1820), Color(0xFF0A0D16), Color(0xFF17101B), Color(0xFF080D17)))
        2 -> Brush.linearGradient(listOf(Color(0xFF667D90), Color(0xFF40586C), Color(0xFF263C50), Color(0xFF182B3D)))
        3 -> Brush.verticalGradient(listOf(Color(0xFF292F39), Color(0xFF222832), Color(0xFF1B202A)))
        4 -> Brush.linearGradient(listOf(Color(0xFF030A15), Color(0xFF07182A), Color(0xFF030916), Color(0xFF100B24)))
        else -> Brush.linearGradient(
            listOf(
                themeColor(Color(0xFF242416), theme),
                themeColor(Color(0xFF111815), theme),
                themeColor(Color(0xFF080D13), theme),
                themeColor(Color(0xFF10131C), theme),
                themeColor(Color(0xFF260F16), theme)
            )
        )
    }
    val navShape = mosaicShape(theme, 30.dp)
    val navBrush = when (theme.visualStyle) {
        1 -> Brush.linearGradient(listOf(Color(0xE51B202B), Color(0xE00C1420)))
        2 -> Brush.linearGradient(listOf(Color(0xB7D2E1EC), Color(0x886F8BA1), Color(0xAA3D596F)))
        3 -> Brush.verticalGradient(listOf(Color(0xFF303743), Color(0xFF282F3A)))
        4 -> Brush.linearGradient(listOf(Color(0xF0081A2C), Color(0xF0040C1A)))
        else -> Brush.linearGradient(listOf(themeColor(Color(0xD91D201D), theme), themeColor(Color(0xD91D201D), theme)))
    }
    val navBorder = when (theme.visualStyle) {
        1 -> theme.hues.a.copy(alpha = 0.26f)
        2 -> Color.White.copy(alpha = 0.42f)
        3 -> Color.White.copy(alpha = 0.08f)
        4 -> theme.hues.a.copy(alpha = 0.82f)
        else -> Color.White.copy(alpha = 0.19f)
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(homeBackground)) {
        val narrow = maxWidth < 900.dp
        val ultraTiny = maxWidth < 500.dp
        val compact = maxHeight < 760.dp || narrow
        Column(Modifier.fillMaxSize().padding(horizontal = if (ultraTiny) 4.dp else if (narrow) 8.dp else 14.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth().height(if (ultraTiny) 42.dp else if (compact) 46.dp else 54.dp)
                .shadow(if (theme.visualStyle == 2) 12.dp else if (theme.visualStyle == 4) 8.dp else 0.dp, navShape, clip = false)
                .clip(navShape)
                .background(navBrush)
                .border(if (theme.visualStyle == 4) 1.5.dp else 1.dp, navBorder, navShape)
                .padding(horizontal = if (ultraTiny) 4.dp else 10.dp).focusGroup(),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (ultraTiny) 2.dp else 5.dp)) {
                if (theme.visualStyle == 0) {
                    HayalTopNavItem("ANA", Icons.Rounded.Home, selected = true, compact = compact, ultraCompact = ultraTiny, shortLabels = narrow, modifier = Modifier.weight(1f)) { ui.go("home") }
                    HayalTopNavItem("CANLI TV", Icons.Rounded.LiveTv, compact = compact, ultraCompact = ultraTiny, shortLabels = narrow, modifier = Modifier.weight(1.15f)) { ui.go("iptv") }
                    HayalTopNavItem("UYGULAMALAR", Icons.Rounded.Apps, compact = compact, ultraCompact = ultraTiny, shortLabels = narrow, modifier = Modifier.weight(1.3f)) { ui.goApps("Tümü") }
                    HayalTopNavItem("HayStore", Icons.Rounded.ShoppingBag, compact = compact, ultraCompact = ultraTiny, shortLabels = narrow, modifier = Modifier.weight(1.15f)) { ui.go("store") }
                    HayalTopNavItem("OYUN", Icons.Rounded.SportsEsports, compact = compact, ultraCompact = ultraTiny, shortLabels = narrow, modifier = Modifier.weight(.9f)) { ui.go("games") }
                    HayalTopNavItem("AYARLAR", Icons.Rounded.Settings, compact = compact, ultraCompact = ultraTiny, shortLabels = narrow, modifier = Modifier.weight(1.05f)) { ui.go("settings") }
                    FocusBox(Modifier.width(if (ultraTiny) 25.dp else if (compact) 76.dp else 112.dp)
                        .height(if (ultraTiny) 34.dp else 40.dp),
                        RoundedCornerShape(10.dp), onClick = { ui.go("su") }) { focused ->
                        Row(Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))
                            .background(themeColor(Color(0xAA22252A), theme)).border(1.dp, if (focused) theme.hues.a else Color.White.copy(alpha = .13f), RoundedCornerShape(10.dp))
                            .padding(horizontal = if (ultraTiny) 2.dp else 7.dp), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center) {
                            Icon(Icons.Rounded.Search, null, tint = if (focused) theme.hues.a else theme.hues.c,
                                modifier = Modifier.size(if (ultraTiny) 15.dp else 17.dp))
                            if (!ultraTiny) Text("Ara / SU", color = themeColor(Color(0xFFE6E0D5), theme), fontSize = if (compact) 8.sp else 9.sp, maxLines = 1)
                        }
                    }
                } else {
                    HLogo(if (ultraTiny) 25.dp else if (compact) 31.dp else 37.dp)
                    Spacer(Modifier.width(if (ultraTiny) 2.dp else 7.dp))
                    HayalTopNavItem("ANA SAYFA", Icons.Rounded.Home, selected = true, compact = compact, ultraCompact = ultraTiny, shortLabels = narrow, modifier = Modifier.weight(1f)) { ui.go("home") }
                    HayalTopNavItem("CANLI TV", Icons.Rounded.LiveTv, compact = compact, ultraCompact = ultraTiny, shortLabels = narrow, modifier = Modifier.weight(1.08f)) { ui.go("iptv") }
                    HayalTopNavItem("UYGULAMALAR", Icons.Rounded.Apps, compact = compact, ultraCompact = ultraTiny, shortLabels = narrow, modifier = Modifier.weight(1.18f)) { ui.goApps("Tümü") }
                    Spacer(Modifier.weight(.6f))
                    CompactStatusStrip(ui, compact = compact, narrow = narrow, ultraCompact = ultraTiny)
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                val showDock = c.wDock.value && !LocalHideDock.current
                val verticalDock = showDock && ui.live.dockOrientation == DockOrientation.VERTICAL
                MosaicMediaPanels(ui, compact, theme.hues.a,
                    Modifier.fillMaxSize().padding(
                        start = if (verticalDock) 66.dp else 0.dp,
                        bottom = if (showDock && !verticalDock) 64.dp else 0.dp
                    ))
                if (showDock && !verticalDock) {
                    DockBar(ui, Modifier.align(Alignment.BottomCenter)
                        .fillMaxWidth(.94f).height(58.dp), 36.dp, angledTiles = true)
                }
                if (verticalDock) {
                    DockRail(ui, Modifier.align(Alignment.CenterStart)
                        .width(58.dp).fillMaxHeight().padding(vertical = 10.dp), 38.dp)
                }
            }
        }
    }
}