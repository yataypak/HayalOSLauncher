package com.hayalos.launcher

import android.Manifest
import android.content.Intent
import android.app.AppOpsManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.OpenableColumns
import android.provider.Settings
import android.content.Context
import android.content.ComponentName
import com.hayalos.launcher.service.HayalNotificationListener
import com.hayalos.launcher.service.HayalRemoteAccessibilityService
import com.hayalos.launcher.service.FireTvHomeRedirectService
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.media.session.PlaybackState
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Accessibility
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

internal fun granted(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

internal fun accessibilityServiceEnabled(context: Context, service: Class<*>): Boolean {
    val expected = ComponentName(context, service)
    val enabled = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
    return enabled.split(':').any { raw -> ComponentName.unflattenFromString(raw)?.let { it == expected } == true }
}

internal fun notificationListenerGranted(context: Context): Boolean {
    val expected = ComponentName(context, HayalNotificationListener::class.java)
    val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners").orEmpty()
    return enabled.split(':').any { raw ->
        ComponentName.unflattenFromString(raw)?.let { it == expected } == true
    }
}

internal fun nearestCityFromLastLocation(context: Context): Int? = runCatching {
    val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    val location = manager.getProviders(true).mapNotNull { provider ->
        runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
    }.maxByOrNull { it.time } ?: return null
    Cities.indices.minByOrNull { index ->
        val city = Cities[index]
        val distance = FloatArray(1)
        Location.distanceBetween(location.latitude, location.longitude, city.lat, city.lon, distance)
        distance[0]
    }
}.getOrNull()

internal fun mediaPermissions(): Array<String> = when {
    Build.VERSION.SDK_INT >= 34 -> arrayOf(
        Manifest.permission.READ_MEDIA_AUDIO,
        Manifest.permission.READ_MEDIA_IMAGES,
        Manifest.permission.READ_MEDIA_VIDEO,
        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
    )
    Build.VERSION.SDK_INT >= 33 -> arrayOf(
        Manifest.permission.READ_MEDIA_AUDIO,
        Manifest.permission.READ_MEDIA_IMAGES,
        Manifest.permission.READ_MEDIA_VIDEO
    )
    else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
}

@Composable
fun PermissionCenterPage(ui: UiCtx, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    var showRestrictedHelp by remember { mutableStateOf(false) }
    var returningFromNotificationSettings by remember { mutableStateOf(false) }
    var selectedFile by remember { mutableStateOf("") }
    var selectedFolder by remember { mutableStateOf("") }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refresh++
                // Kullanıcı sistem ekranında kısıtlanmış ayar uyarısını gördükten sonra
                // HayalOS'a döndüğünde, sonraki zorunlu adımı otomatik göster.
                if (returningFromNotificationSettings) {
                    returningFromNotificationSettings = false
                    if (Build.VERSION.SDK_INT >= restrictionSdk() && !notificationListenerGranted(ctx)) {
                        showRestrictedHelp = true
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }
    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        refresh++
        if (grants.values.any { it }) {
            val nearest = nearestCityFromLastLocation(ctx)
            if (nearest != null) ui.cfg.setInt("city", ui.cfg.city, nearest)
            else Toast.makeText(ctx, "Konum izni verildi. Konum hizmetlerini açıp tekrar deneyebilirsin.", Toast.LENGTH_LONG).show()
        }
    }
    val mediaLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { refresh++ }
    val microphoneLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        refresh++
    }
    val isTvDevice = ctx.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK) ||
        ctx.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEVISION)
    val folderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            runCatching { ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION) }
            selectedFolder = uri.toString()
        }
    }
    val fileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching { ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            selectedFile = runCatching {
                ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else uri.lastPathSegment ?: "Seçilen dosya"
                } ?: (uri.lastPathSegment ?: "Seçilen dosya")
            }.getOrDefault("Seçilen dosya")
        }
    }

    val bluetoothSupported = remember(ctx) { isBluetoothSupported(ctx) }
    val micSupported = remember(ctx) { isMicrophoneSupported(ctx) }
    val locationSupported = remember(ctx) { isLocationSupported(ctx) }
    val cameraSupported = remember(ctx) { isCameraSupported(ctx) }
    val pipSupported = remember(ctx) { isPipSupported(ctx) }
    val deviceFamily = remember(ctx) { detectDeviceFamily(ctx) }
    val bluetoothLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { refresh++ }

    val postNotif = Build.VERSION.SDK_INT < 33 || granted(ctx, Manifest.permission.POST_NOTIFICATIONS)
    val appNotificationsEnabled = isNotificationsAllowed(ctx)
    val notificationChannelCount = if (Build.VERSION.SDK_INT >= 26) runCatching {
        (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager).notificationChannels.size
    }.getOrDefault(0) else 0
    val dndAllowed = isDndPolicyGranted(ctx)
    val batteryExempt = isBatteryOptimizationExempt(ctx)
    val usageAccessAllowed = isUsageAccessGranted(ctx)
    val microphone = granted(ctx, Manifest.permission.RECORD_AUDIO)
    val micState = when {
        !micSupported -> SystemAccessState.UNSUPPORTED
        microphone -> SystemAccessState.GRANTED
        else -> SystemAccessState.DENIED
    }
    val bluetoothState = when {
        !bluetoothSupported -> SystemAccessState.UNSUPPORTED
        Build.VERSION.SDK_INT < 31 -> SystemAccessState.GRANTED
        granted(ctx, Manifest.permission.BLUETOOTH_CONNECT) && granted(ctx, Manifest.permission.BLUETOOTH_ADVERTISE) -> SystemAccessState.GRANTED
        else -> SystemAccessState.DENIED
    }
    val networkConnected = isNetworkConnected(ctx)
    val installAllowed = runCatching { ctx.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
    val homeAvailable = isHomeRoleAvailable(ctx)
    val homeSelected = runCatching {
        ctx.packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName == ctx.packageName
    }.getOrDefault(false)
    val homeState = when {
        !homeAvailable -> SystemAccessState.UNSUPPORTED
        homeSelected -> SystemAccessState.GRANTED
        else -> SystemAccessState.DENIED
    }
    val overlayAllowed = Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(ctx)
    val writeSettingsAllowed = Build.VERSION.SDK_INT < 23 || Settings.System.canWrite(ctx)
    val exactAlarmAllowed = isExactAlarmAllowed(ctx)
    val listener = notificationListenerGranted(ctx)
    val listenerConnected = HayalNotificationListener.connected
    val remoteAccessibility = accessibilityServiceEnabled(ctx, HayalRemoteAccessibilityService::class.java)
    val fireTvAccessibility = accessibilityServiceEnabled(ctx, FireTvHomeRedirectService::class.java)
    val location = granted(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) || granted(ctx, Manifest.permission.ACCESS_FINE_LOCATION)
    val locationState = when {
        !locationSupported -> SystemAccessState.UNSUPPORTED
        location -> SystemAccessState.GRANTED
        else -> SystemAccessState.DENIED
    }
    val media = mediaPermissions().any { granted(ctx, it) }
    val allMedia = mediaPermissions().all { granted(ctx, it) }
    val h = LocalTheme.current.hues

    val permissionCategories = remember {
        listOf("Tümü", "Temel", "Bildirim", "Medya", "Kumanda", "Launcher", "Arka Plan", "HayCast", "HayPlayer", "HayBook", "Güncelleme")
    }
    var selectedCategory by remember { mutableStateOf("Tümü") }
    fun showCat(vararg cats: String): Boolean = selectedCategory == "Tümü" || selectedCategory in cats

    androidx.compose.runtime.CompositionLocalProvider(LocalFocusSection provides "permissions") {
    val categoryRailState = rememberHayalLazyListState("permissions_cats", permissionCategories.size)
    BindHayalLazyFocusRestore("permissions_cats", permissionCategories.map { "perm_cat:$it" },
        isVisible = { index -> categoryRailState.layoutInfo.visibleItemsInfo.any { it.index == index } },
        scrollTo = { index -> categoryRailState.scrollToItem(index) })
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp).verticalScroll(rememberHayalScrollState("permissions_$selectedCategory")), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PageHeader("İzin ve erişim merkezi", "$deviceFamily • Android ${Build.VERSION.RELEASE} • Gerçek Android API durumları", onBack)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (refresh > 0) "Son kontrol: güncel • Kategori: $selectedCategory" else "İzin durumunu kontrol et", color = Ink.muted, fontSize = 10.sp)
            GlassButton("Yeniden kontrol et", Icons.Rounded.Settings) { refresh++ }
        }
        LazyRow(state = categoryRailState, modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(permissionCategories.size, key = { permissionCategories[it] }) { idx ->
                val cat = permissionCategories[idx]
                GlassButton(cat, Icons.Rounded.Security, selected = selectedCategory == cat, focusSection = "permissions_cats", focusKey = "perm_cat", contentId = cat, focusIndex = idx) { selectedCategory = cat }
            }
        }
        if (showCat("Temel", "Launcher", "HayCast")) Panel(Modifier.fillMaxWidth(), "Ağ ve varsayılan ana ekran") {
            Text("İnternet ve yerel ağ bağlantısı: " + if (networkConnected) "Bağlı (Verildi)" else "Bağlantı yok", color = if (networkConnected) h.a else Ink.muted, fontSize = 11.sp)
            Text("İnternet normal bir Android iznidir; ayrı onay ekranı gerekmez. Bağlantı durumu gerçek ağ arayüzünden okunur.", color = Ink.muted, fontSize = 10.sp)
            Text("Varsayılan ana ekran (Home): ${homeState.label}", color = if (homeState == SystemAccessState.GRANTED) h.a else Ink.muted, fontSize = 11.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton("Ağ ayarları", Icons.Rounded.Settings) {
                    openSystemSettingsSafe(ctx, Settings.ACTION_WIFI_SETTINGS, extraActions = listOf(Settings.ACTION_WIRELESS_SETTINGS))
                }
                GlassButton("Varsayılan launcher", Icons.Rounded.Home) {
                    requestHayalOsHomeRole(ctx)
                }
            }
        }
        if (showCat("Bildirim", "Temel", "HayPlayer", "HayBook", "Güncelleme")) Panel(Modifier.fillMaxWidth(), "Bildirim sistemi") {
            Text("Android bildirim izni: " + if (postNotif) SystemAccessState.GRANTED.label else SystemAccessState.DENIED.label, color = if (postNotif) h.a else Ink.muted, fontSize = 11.sp)
            Text("HayalOS uygulama bildirimleri: " + if (appNotificationsEnabled) "Verildi" else "Verilmedi", color = if (appNotificationsEnabled) h.a else Ink.muted, fontSize = 11.sp)
            Text("Tanımlı bildirim kategorisi: $notificationChannelCount", color = Ink.muted, fontSize = 10.sp)
            Text("Rahatsız Etmeyin erişimi: " + if (dndAllowed) SystemAccessState.GRANTED.label else SystemAccessState.DENIED.label, color = if (dndAllowed) h.a else Ink.muted, fontSize = 11.sp)
            Text("Bildirim dinleme izni: " + if (listener) SystemAccessState.GRANTED.label else SystemAccessState.DENIED.label, color = if (listener) h.a else Ink.muted, fontSize = 11.sp)
            Text("Canlı servis bağlantısı: " + if (listenerConnected) "Bağlı" else if (listener) "Yeniden bağlanması bekleniyor" else "İzin bekleniyor", color = if (listenerConnected) h.a else Ink.muted, fontSize = 11.sp)
            Text("Bildirim merkezi ve medya oturumları için Android'in özel Bildirim Erişimi izni gerekir. TV üreticisine göre ayar ekranının adı değişebilir.", color = Ink.muted, fontSize = 10.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (Build.VERSION.SDK_INT >= 33 && !postNotif) GlassButton("Bildirim izni", Icons.Rounded.Notifications) {
                    runCatching { notificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                        .onFailure { openSystemSettingsSafe(ctx, Settings.ACTION_APP_NOTIFICATION_SETTINGS) }
                }
                GlassButton(if (listener) "Erişimi yönet" else "Bildirim erişimini aç", Icons.Rounded.Notifications) {
                    returningFromNotificationSettings = Build.VERSION.SDK_INT >= restrictionSdk() && !listener
                    val opened = openSystemSettingsSafe(
                        ctx,
                        Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS,
                        extraActions = listOf("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"),
                        helpOnFailure = "Bu cihaz bildirim erişimi ekranını sunmuyor. Cihaz ayarlarında Bildirim Erişimi menüsünü kontrol edin."
                    )
                    if (!opened) {
                        returningFromNotificationSettings = false
                        showRestrictedHelp = true
                    }
                }
                if (Build.VERSION.SDK_INT >= restrictionSdk() && !listener) GlassButton("Kısıtlı ayar adımları", Icons.Rounded.Settings) { showRestrictedHelp = true }
                GlassButton("Rahatsız Etmeyin erişimini yönet", Icons.Rounded.Settings) {
                    openSystemSettingsSafe(
                        ctx,
                        Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS,
                        extraActions = listOf(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    )
                }
                GlassButton("Merkezi aç", Icons.Rounded.Notifications) { ui.go("notif") }
            }
        }
        if (showCat("Kumanda", "HayCast", "Temel")) Panel(Modifier.fillMaxWidth(), "Bluetooth ve cihaz bağlantısı") {
            Text("Bluetooth / Yakındaki cihazlar: ${bluetoothState.label}", color = if (bluetoothState == SystemAccessState.GRANTED) h.a else Ink.muted, fontSize = 11.sp)
            Text("HayCast BLE keşfi ve Bluetooth kumanda bağlantıları için kullanılır.", color = Ink.muted, fontSize = 10.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (bluetoothSupported && Build.VERSION.SDK_INT >= 31 && bluetoothState != SystemAccessState.GRANTED) {
                    GlassButton("Bluetooth izni ver", Icons.Rounded.Settings) {
                        runCatching {
                            bluetoothLauncher.launch(arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_ADVERTISE))
                        }.onFailure { openSystemSettingsSafe(ctx, Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri = true) }
                    }
                }
                GlassButton("Bluetooth ayarları", Icons.Rounded.Settings) {
                    openSystemSettingsSafe(ctx, Settings.ACTION_BLUETOOTH_SETTINGS)
                }
            }
        }
        if (showCat("HayPlayer", "HayBook", "Kumanda", "Temel")) Panel(Modifier.fillMaxWidth(), "HayTv canlı altyazı mikrofonu") {
            Text("Mikrofon durumu: ${micState.label}", color = if (micState == SystemAccessState.GRANTED) h.a else Ink.muted, fontSize = 11.sp)
            Text("Mikrofon yalnızca HayTv Player canlı altyazı veya sesli komut/kitap özelliklerini başlattığında kullanılır. İzin vermek tek başına kayıt başlatmaz.",
                color = Ink.muted, fontSize = 10.sp)
            if (micSupported) {
                GlassButton(if (microphone) "Uygulama izinlerini yönet" else "Mikrofon izni iste", Icons.Rounded.MusicNote) {
                    if (!microphone) runCatching { microphoneLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                        .onFailure { openSystemSettingsSafe(ctx, Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri = true) }
                    else openSystemSettingsSafe(ctx, Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri = true)
                }
            }
        }
        if (showCat("Güncelleme", "HayCast", "HayPlayer", "Arka Plan", "Launcher")) Panel(Modifier.fillMaxWidth(), "Diğer özel sistem erişimleri") {
            Text("Bu izinler Android tarafından ayrı güvenlik ekranlarında yönetilir. HayalOS bunları kullanıcı onayı olmadan etkinleştiremez.",
                color = Ink.muted, fontSize = 10.sp)
            Text("APK yükleme (güncellemeler): " + if (installAllowed) SystemAccessState.GRANTED.label else SystemAccessState.DENIED.label,
                color = if (installAllowed) h.a else Ink.muted, fontSize = 11.sp)
            GlassButton("APK yükleme iznini yönet", Icons.Rounded.Settings) {
                openSystemSettingsSafe(ctx, Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, packageUri = true)
            }
            Text("Ekran üstünde gösterme: " + if (overlayAllowed) SystemAccessState.GRANTED.label else SystemAccessState.DENIED.label,
                color = if (overlayAllowed) h.a else Ink.muted, fontSize = 11.sp)
            GlassButton("Ekran üstü erişimini yönet", Icons.Rounded.Settings) {
                if (Build.VERSION.SDK_INT >= 23) openSystemSettingsSafe(ctx, Settings.ACTION_MANAGE_OVERLAY_PERMISSION, packageUri = true)
                else refresh++
            }
            Text("Kesin alarm (zamanlanmış yayın kaydı / namaz vakitleri): " + if (exactAlarmAllowed) SystemAccessState.GRANTED.label else SystemAccessState.DENIED.label,
                color = if (exactAlarmAllowed) h.a else Ink.muted, fontSize = 11.sp)
            if (Build.VERSION.SDK_INT >= 31) GlassButton("Kesin alarm erişimini yönet", Icons.Rounded.Settings) {
                openSystemSettingsSafe(ctx, Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, packageUri = true)
            }
            Text("Sistem ayarlarını değiştirme: " + if (writeSettingsAllowed) SystemAccessState.GRANTED.label else SystemAccessState.DENIED.label,
                color = if (writeSettingsAllowed) h.a else Ink.muted, fontSize = 11.sp)
            GlassButton("Sistem ayarları erişimini yönet", Icons.Rounded.Settings) {
                if (Build.VERSION.SDK_INT >= 23) openSystemSettingsSafe(ctx, Settings.ACTION_MANAGE_WRITE_SETTINGS, packageUri = true)
                else refresh++
            }
            Text("PiP (Resim içinde resim): " + if (pipSupported) SystemAccessState.GRANTED.label else SystemAccessState.UNSUPPORTED.label,
                color = if (pipSupported) h.a else Ink.muted, fontSize = 11.sp)
            Text("Kamera donanımı: " + if (cameraSupported) "Mevcut (isteğe bağlı, şu an istenmiyor)" else SystemAccessState.UNSUPPORTED.label,
                color = Ink.muted, fontSize = 10.sp)
            Text("Ekran paylaşımı (MediaProjection): Her oturumda Android'in canlı kullanıcı onay penceresi açılır.", color = Ink.muted, fontSize = 10.sp)
        }
        if (showCat("Kumanda", "Launcher", "HayCast")) Panel(Modifier.fillMaxWidth(), "Erişilebilirlik hizmetleri") {
            Text("Sistem uygulama değiştirici: " + if (remoteAccessibility) SystemAccessState.GRANTED.label else SystemAccessState.DENIED.label, color = if (remoteAccessibility) h.a else Ink.muted, fontSize = 11.sp)
            Text("Fire TV ana ekran yönlendirme: " + if (fireTvAccessibility) SystemAccessState.GRANTED.label else SystemAccessState.DENIED.label, color = if (fireTvAccessibility) h.a else Ink.muted, fontSize = 11.sp)
            Text("Bu özel izin Android'in Erişilebilirlik ayarlarından kullanıcı tarafından etkinleştirilir. TV ve TV Box cihazlarında menü adı üreticiye göre değişebilir.", color = Ink.muted, fontSize = 10.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton("Erişilebilirlik ayarlarını aç", Icons.Rounded.Settings) {
                    openSystemSettingsSafe(
                        ctx,
                        Settings.ACTION_ACCESSIBILITY_SETTINGS,
                        extraActions = listOf("com.amazon.device.settings.action.ACCESSIBILITY_SETTINGS"),
                        helpOnFailure = "Bu cihazda Erişilebilirlik ayar ekranı bulunamadı. Cihaz Ayarları > Erişilebilirlik yolunu kontrol edin."
                    )
                }
                GlassButton("Durumu yenile", Icons.Rounded.Settings) { refresh++ }
            }
        }
        if (showCat("Arka Plan", "Launcher", "Güncelleme", "HayPlayer")) Panel(Modifier.fillMaxWidth(), "Arka plan ve kullanım erişimi") {
            Text("Pil optimizasyonu istisnası: " + if (batteryExempt) SystemAccessState.GRANTED.label else SystemAccessState.DENIED.label, color = if (batteryExempt) h.a else Ink.muted, fontSize = 11.sp)
            Text("Android, arka plan işlemlerini pil tasarrufu için kısıtlayabilir. Bu ekran yalnızca sistem ayarını açar; istisnayı sen seçersin.", color = Ink.muted, fontSize = 10.sp)
            GlassButton("Pil optimizasyonu ayarlarını aç", Icons.Rounded.Settings) {
                openSystemSettingsSafe(ctx, Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            }
            Text("Uygulama kullanım erişimi: " + if (usageAccessAllowed) SystemAccessState.GRANTED.label else SystemAccessState.DENIED.label, color = if (usageAccessAllowed) h.a else Ink.muted, fontSize = 11.sp)
            Text("Son kullanılan uygulamalar ve kullanım istatistikleri için Android'in ayrı iznidir.", color = Ink.muted, fontSize = 10.sp)
            GlassButton("Kullanım erişimini yönet", Icons.Rounded.Settings) {
                openSystemSettingsSafe(ctx, Settings.ACTION_USAGE_ACCESS_SETTINGS)
            }
        }
        if (showCat("Temel")) Panel(Modifier.fillMaxWidth(), "Konum erişimi") {
            Text("Konum izni: ${locationState.label}", color = if (locationState == SystemAccessState.GRANTED) h.a else Ink.muted, fontSize = 11.sp)
            Text("Yalnızca hava durumu ve namaz vakitleri için ön plan konumu kullanılır. Arka plan konumu istenmez.", color = Ink.muted, fontSize = 10.sp)
            if (locationSupported) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassButton(if (location) "Konumdan şehir seç" else "Konum izni iste", Icons.Rounded.LocationOn) {
                        if (!location) runCatching { locationLauncher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)) }
                            .onFailure { openSystemSettingsSafe(ctx, Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri = true) }
                        else {
                            val nearest = nearestCityFromLastLocation(ctx)
                            if (nearest != null) ui.cfg.setInt("city", ui.cfg.city, nearest)
                            else Toast.makeText(ctx, "Son konum bulunamadı. Konum hizmetlerini açıp tekrar dene.", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
        }
        if (showCat("Medya", "HayPlayer", "HayBook", "HayCast")) Panel(Modifier.fillMaxWidth(), "Medya ve galeri erişimi") {
            Text(if (allMedia) SystemAccessState.GRANTED.label else if (media) "Kısmi erişim verildi" else SystemAccessState.DENIED.label, color = if (media) h.a else Ink.muted, fontSize = 11.sp)
            Text(
                if (isTvDevice) "TV cihazlarında yerel video/ses ve USB dosyaları için Android dosya seçicisi veya medya izinleri kullanılır."
                else "Şu An Ne Çalıyor bilgisi bildirim erişimini kullanır. Galeri ve yerel medya dosyaları için Android sürümüne uygun fotoğraf, video ve ses izinleri ayrı istenir.",
                color = Ink.muted, fontSize = 10.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton("Medya izinlerini iste", Icons.Rounded.MusicNote) {
                    runCatching { mediaLauncher.launch(mediaPermissions()) }
                        .onFailure { openSystemSettingsSafe(ctx, Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri = true) }
                }
                GlassButton("Medya merkezini aç", Icons.Rounded.PlayArrow) { ui.go("nowplaying") }
            }
        }
        if (showCat("Medya", "HayBook", "HayCast", "HayPlayer", "Güncelleme")) Panel(Modifier.fillMaxWidth(), "Dosya, USB ve klasör seçimi") {
            Text("Dosya ve USB erişimi, tüm depolamayı açan geniş bir izin yerine Android'in güvenli dosya seçicisiyle yapılır. Seçilen dosyaya kalıcı okuma izni alınır.", color = Ink.muted, fontSize = 10.sp)
            if (selectedFile.isNotBlank()) Text("Dosya: $selectedFile", color = h.a, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (selectedFolder.isNotBlank()) Text("Klasör: $selectedFolder", color = h.a, fontSize = 9.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton("Dosya seç", Icons.Rounded.FolderOpen) {
                    runCatching { fileLauncher.launch(arrayOf("*/*")) }
                        .onFailure { Toast.makeText(ctx, "Bu cihazda dosya seçici uygulaması bulunamadı.", Toast.LENGTH_LONG).show() }
                }
                GlassButton("Klasör seç", Icons.Rounded.FolderOpen) {
                    runCatching { folderLauncher.launch(null) }
                        .onFailure { Toast.makeText(ctx, "Bu cihazda klasör seçici uygulaması bulunamadı.", Toast.LENGTH_LONG).show() }
                }
            }
        }
        if (showCat("Temel", "Launcher", "Bildirim", "Medya", "Kumanda", "Arka Plan", "HayCast", "HayPlayer", "HayBook", "Güncelleme")) Panel(Modifier.fillMaxWidth(), "Uygulama izinleri") {
            Text("Android izin yöneticisinden tüm izinleri ve son erişimleri görüntüleyebilirsin.", color = Ink.muted, fontSize = 10.sp)
            GlassButton("HayalOS uygulama izinleri", Icons.Rounded.Settings) {
                openSystemSettingsSafe(ctx, Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri = true)
            }
        }
    }
    if (showRestrictedHelp) {
        HayalDialogFocusGuard("permissions_restricted_dialog")
        AlertDialog(
            onDismissRequest = { showRestrictedHelp = false },
            title = { Text("Android kısıtlanmış ayarı") },
            text = { Text("Bu güvenlik uyarısı Android tarafından gösterilir; HayalOS bunu kendi başına kaldıramaz. Şimdi şu adımları uygula:\n\n1. ‘Uygulama bilgilerini aç’ düğmesine bas.\n2. HayalOS Uygulama bilgileri ekranında sağ üstteki ⋮ menüsünü aç ve ‘Kısıtlanmış ayarlara izin ver’ seçeneğini seç. Xiaomi/Redmi/POCO sürümünde bu seçenek görünmüyorsa sayfanın en altına kadar kaydır.\n3. Telefon PIN'i veya parmak iziyle onayla.\n4. HayalOS'a dön, ‘Bildirim erişimini aç’ düğmesine tekrar bas ve ‘HayalOS Bildirim Köprüsü’ erişimini etkinleştir.\n\n‘Kısıtlanmış ayarlara izin ver’ seçeneği görünmüyorsa bildirim erişimi ekranına dön, HayalOS anahtarına dokunup çıkan ‘Kısıtlanmış ayar’ uyarısında TAMAM'a bas; ardından bu adımları tekrar uygula. Android bu izni kullanıcı onayı olmadan açtırmaz.") },
            confirmButton = { TextButton(onClick = {
                showRestrictedHelp = false
                openSystemSettingsSafe(
                    ctx,
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    packageUri = true,
                    helpOnFailure = "Uygulama bilgileri ekranı açılamadı. Cihaz Ayarları > Uygulamalar > HayalOS yolunu izleyin."
                )
            }) { Text("Uygulama bilgilerini aç") } },
            dismissButton = { TextButton(onClick = { showRestrictedHelp = false }) { Text("Kapat") } }
        )
    }
    }
}

private fun restrictionSdk(): Int = 33

@Composable
fun NowPlayingPage(ui: UiCtx, onBack: () -> Unit) {
    val h = LocalTheme.current.hues
    val media = ui.live.media
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PageHeader("Şu An Ne Çalıyor?", "Aktif medya oturumu • medya uygulamasının oynatma kontrolleri", onBack)
        if (!ui.live.mediaPermission) {
            Panel(Modifier.fillMaxWidth(), "Medya erişimi gerekli") {
                Text("Medya oturumlarını görmek ve kontrol etmek için HayalOS Bildirim Erişimi gerekir.", color = Ink.muted, fontSize = 12.sp)
                GlassButton("İzin ve erişim merkezini aç", Icons.Rounded.Notifications) { ui.go("permissions") }
            }
        } else if (media == null) {
            Panel(Modifier.fillMaxWidth(), "Aktif medya yok") {
                Text("Bir müzik veya video uygulamasında oynatmayı başlat. Desteklenen medya oturumu burada görünecek.", color = Ink.muted, fontSize = 12.sp)
                GlassButton("Bildirim merkezine git", Icons.Rounded.Notifications) { ui.go("notif") }
            }
        } else {
            Panel(Modifier.fillMaxWidth(), "Şimdi oynatılıyor") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.foundation.layout.Box(Modifier.size(112.dp)) {
                        if (media.art != null) androidx.compose.foundation.Image(media.art, null, Modifier.fillMaxSize())
                        else Icon(Icons.Rounded.MusicNote, null, tint = h.a, modifier = Modifier.align(Alignment.Center).size(70.dp))
                    }
                    Spacer(Modifier.width(18.dp))
                    Column(Modifier.weight(1f)) {
                        Text(media.title, color = Ink.text, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(media.artist.ifBlank { "Sanatçı bilgisi yok" }, color = h.a, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(media.app, color = Ink.muted, fontSize = 12.sp)
                        Text(if (media.playing) "Oynatılıyor" else "Duraklatıldı", color = Ink.muted, fontSize = 11.sp)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    GlassButton("Önceki", Icons.Rounded.SkipPrevious) { runCatching { media.controller.transportControls.skipToPrevious() } }
                    GlassButton(if (media.playing) "Duraklat" else "Oynat", if (media.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow) {
                        runCatching { if (media.playing) media.controller.transportControls.pause() else media.controller.transportControls.play() }
                    }
                    GlassButton("Sonraki", Icons.Rounded.SkipNext) { runCatching { media.controller.transportControls.skipToNext() } }
                }
            }
        }
        Panel(Modifier.fillMaxWidth(), "Medya kontrolü hakkında") {
            Text("Kontroller aktif medya uygulamasının MediaSession desteğine bağlıdır. Bazı TV uygulamaları sonraki/önceki parça veya duraklatma komutlarını desteklemeyebilir.", color = Ink.muted, fontSize = 10.sp)
        }
    }
}
