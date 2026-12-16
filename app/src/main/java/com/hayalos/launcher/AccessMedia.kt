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
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.rounded.Palette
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
package com.hayalos.launcher


private fun granted(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

private fun accessibilityServiceEnabled(context: Context, service: Class<*>): Boolean {
    val expected = ComponentName(context, service)
    val enabled = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
    return enabled.split(':').any { raw -> ComponentName.unflattenFromString(raw)?.let { it == expected } == true }
}

private fun notificationListenerGranted(context: Context): Boolean {
    val expected = ComponentName(context, HayalNotificationListener::class.java)
    val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners").orEmpty()
    return enabled.split(':').any { raw ->
        ComponentName.unflattenFromString(raw)?.let { it == expected } == true
    }
}

private fun nearestCityFromLastLocation(context: Context): Int? = runCatching {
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

private fun mediaPermissions(): Array<String> = when {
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
private fun FirstRunSetupWizard(ui: UiCtx, onFinish: () -> Unit) {
    val ctx = LocalContext.current
    var step by remember { mutableIntStateOf(0) }
    var selectedThemeIndex by remember {
        mutableIntStateOf(ui.cfg.theme.intValue.coerceIn(0, Themes.lastIndex))
    }
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }
    val mediaLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }
    val microphoneLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val steps = listOf(
        "Temanı seç", "Bildirimler", "Konum ve hava durumu", "Dosyalar ve medya",
        "Mikrofon ve canlı altyazı", "Bildirim erişimi", "TV kumandası",
        "Ekran üstü gösterim", "Uygulama kullanım bilgisi", "Arka plan çalışması",
        "Zamanlanmış bildirimler", "Genel kullanım", "Gizlilik ve tamamla"
    )
    val explanations = listOf(
        "HayalOS'un görünümünü seç. Bir temaya dokunduğunda renkler, kartlar ve arka plan hemen uygulanır; kurulum adımları ilerlerken tema arka planda yüklenmiş olur. Seçimin kaydedilir ve cihaz yeniden başlatıldığında varsayılan tema olarak açılır.",
        "Bu izin HayalOS'un kendi güncelleme ve durum bildirimlerini gösterebilmesi içindir. Bildirim izni kapalı olsa da launcher çalışır; Android'in bildirim erişimi bundan ayrı bir ayardır.",
        "Konum yalnızca bulunduğun şehri otomatik seçmek ve yerel hava durumu bilgisini iyileştirmek için kullanılır. Arka plan konumu istenmez. İzin vermezsen şehri ayarlardan elle seçebilirsin.",
        "Fotoğraf, video ve müzik erişimi yalnızca dosya seçtiğinde kullanılır. Android'in izin penceresi açılır; desteklenen sürümlerde tüm depolama yerine seçtiğin medya türleri istenir. Dosya seçiciyle verdiğin erişimi dilediğinde geri alabilirsin.",
        "Mikrofon yalnızca HayTv içindeki canlı altyazı veya senin başlattığın ses yakalama özelliğinde kullanılır. Bu adımı atlayabilirsin; mikrofon izni tek başına kayıt başlatmaz.",
        "Bu özel erişim, yalnızca etkinleştirdiğin uygulama bildirimlerini ve desteklenen medya oturumlarını HayalOS içinde göstermek içindir. Android'in güvenlik ayarını açar; erişim tüm bildirim içeriğini okuyabileceğinden isteğe bağlıdır.",
        "Kumanda köprüsü veya desteklenen ana ekran yönlendirmesi gibi özellikler için Android'in Erişilebilirlik ayarı gerekir. Yalnızca kullanacağın işlev için aç. HayalOS'u varsayılan ana ekran yapmak ayrı bir sistem tercihidir.",
        "Ekran üstü gösterim yalnızca desteklenen yüzen kontroller ve mini araçlar için gereklidir. Kullanmayacaksan kapalı bırakabilirsin.",
        "Kullanım erişimi, desteklenen uygulama kullanım istatistiklerini ve son kullanılanlar bölümünü göstermek için kullanılır. İçerik veya parola okumaz; tamamen isteğe bağlıdır.",
        "Pil optimizasyonu muafiyeti, yalnızca arka planda sürdürülmesini istediğin bağlantı ve zamanlanmış işler için yararlı olabilir. TV üreticisinin pil yönetimi bu seçeneği göstermeyebilir.",
        "Kesin alarm erişimi, ezan/vakit ve zamanlanmış hatırlatmaların tam vaktinde çalışmasına yardımcı olur. Rahatsız Etmeyin erişimi ayrıca isteğe bağlıdır; ikisini de kullanmıyorsan açma.",
        "Ana ekran; üst menü, içerik rafları ve Dock alanlarından oluşur. Canlı TV kartları HayTv Player'ı açar; film ve dizi afişleri önce bilgi penceresini gösterir. Kumandada yön tuşları gezinir, OK seçer, Geri önce açık paneli kapatır.",
        "Kurulum tamamlandı. İzinleri istediğin zaman İzin ve Erişim Merkezi'nden yönetebilirsin. Hiçbir özel erişim gizlice açılmaz; Android'in sistem onayı her zaman sende kalır."
    )
    Column(
        Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("HAYALOS • KİŞİSEL KURULUM", color = LocalTheme.current.hues.a, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                Text(steps[step], color = Ink.text, fontSize = 25.sp, fontWeight = FontWeight.Black, maxLines = 1)
                Text("ADIM ${step + 1} / ${steps.size}", color = Ink.muted, fontSize = 9.sp)
            }
            GlassButton("Şimdi değil", Icons.Rounded.Settings) { onFinish() }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            steps.indices.forEach { index ->
                Box(
                    Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(8.dp))
                        .background(if (index <= step) LocalTheme.current.hues.a else Color.White.copy(alpha = .10f))
                )
            }
        }
        AnimatedContent(
            modifier = Modifier.fillMaxWidth().weight(1f),
            targetState = step,
            transitionSpec = {
                (fadeIn(tween(260)) + scaleIn(initialScale = .975f, animationSpec = tween(260))) togetherWith fadeOut(tween(180))
            },
            label = "hayalos_setup_step"
        ) { activeStep ->
            Panel(Modifier.fillMaxSize(), pad = 16.dp) {
                Text(
                    when (activeStep) {
                        0 -> "GÖRÜNÜMÜNÜ OLUŞTUR"
                        1 -> "BİLDİRİM İZNİ"
                        2 -> "KONUM İZNİ"
                        3 -> "MEDYA İZNİ"
                        4 -> "MİKROFON İZNİ"
                        5 -> "BİLDİRİM ERİŞİMİ"
                        6 -> "KUMANDA ERİŞİMİ"
                        7 -> "EKRAN ÜSTÜ İZNİ"
                        8 -> "KULLANIM ERİŞİMİ"
                        9 -> "ARKA PLAN İZNİ"
                        10 -> "ZAMANLANMIŞ İŞLER"
                        11 -> "HIZLI BAŞLANGIÇ"
                        else -> "KURULUM TAMAMLANDI"
                    },
                    color = LocalTheme.current.hues.a, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp
                )
                Spacer(Modifier.size(8.dp))
                Text(explanations[activeStep], color = Ink.text, fontSize = 13.sp, lineHeight = 20.sp)
                when (activeStep) {
                    0 -> {
                        Spacer(Modifier.size(10.dp))
                        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            itemsIndexed(Themes) { index, theme ->
                                val selected = selectedThemeIndex == index
                                FocusBox(
                                    Modifier.width(142.dp).height(106.dp),
                                    RoundedCornerShape(14.dp),
                                    selected = selected,
                                    onClick = {
                                        selectedThemeIndex = index
                                        ui.cfg.setInt("theme", ui.cfg.theme, index)
                                    }
                                ) { focused ->
                                    Column(
                                        Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp))
                                            .background(Brush.linearGradient(listOf(theme.panelFill, theme.hues.a.copy(alpha = .34f), theme.hues.b.copy(alpha = .48f))))
                                            .border(if (selected || focused) 2.dp else 1.dp, if (selected || focused) theme.hues.c else Color.White.copy(alpha = .16f), RoundedCornerShape(14.dp))
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            listOf(theme.hues.a, theme.hues.b, theme.hues.c).forEach { color ->
                                                Box(Modifier.weight(1f).height(7.dp).clip(RoundedCornerShape(6.dp)).background(color))
                                            }
                                        }
                                        Column {
                                            Text(theme.title, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black, maxLines = 1)
                                            Text(if (selected) "SEÇİLİ • VARSAYILAN" else theme.tagline, color = Color.White.copy(alpha = .82f), fontSize = 7.sp, maxLines = 2)
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.size(8.dp))
                        GlassButton("Seçili temayı varsayılan yap", Icons.Rounded.CheckCircle) {
                            ui.cfg.setInt("theme", ui.cfg.theme, selectedThemeIndex)
                        }
                        Text("Tema seçimi anında kaydedilir; yeniden başlatmada da korunur.", color = LocalTheme.current.hues.a, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                    }
                    1 -> GlassButton("Bildirim iznini iste", Icons.Rounded.Notifications) {
                        if (Build.VERSION.SDK_INT >= 33) notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        else runCatching { ctx.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)) }
                    }
                    2 -> GlassButton("Konum iznini iste", Icons.Rounded.LocationOn) {
                        locationLauncher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
                    }
                    3 -> GlassButton("Medya iznini iste", Icons.Rounded.FolderOpen) {
                        mediaLauncher.launch(mediaPermissions())
                    }
                    4 -> GlassButton("Mikrofon iznini iste", Icons.Rounded.Mic) {
                        microphoneLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                    5 -> GlassButton("Bildirim erişimi ayarlarını aç", Icons.Rounded.Notifications) {
                        runCatching { ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                            .onFailure { Toast.makeText(ctx, "Bu cihazda bildirim erişimi ayarı açılamadı.", Toast.LENGTH_LONG).show() }
                    }
                    6 -> {
                        GlassButton("Erişilebilirlik ayarlarını aç", Icons.Rounded.Accessibility) {
                            runCatching { ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                                .onFailure { Toast.makeText(ctx, "Erişilebilirlik ayarı açılamadı.", Toast.LENGTH_LONG).show() }
                        }
                        GlassButton("HayalOS'u varsayılan ana ekran yap", Icons.Rounded.Home) { requestHayalOsHomeRole(ctx) }
                    }
                    7 -> GlassButton("Ekran üstü gösterim iznini aç", Icons.Rounded.Settings) {
                        runCatching { ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}"))) }
                            .onFailure { Toast.makeText(ctx, "Bu cihazda ekran üstü ayarı açılamadı.", Toast.LENGTH_LONG).show() }
                    }
                    8 -> GlassButton("Kullanım erişimi ayarlarını aç", Icons.Rounded.Settings) {
                        runCatching { ctx.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
                            .onFailure { Toast.makeText(ctx, "Kullanım erişimi ayarı açılamadı.", Toast.LENGTH_LONG).show() }
                    }
                    9 -> GlassButton("Pil kısıtlamalarını yönet", Icons.Rounded.Settings) {
                        runCatching {
                            if (Build.VERSION.SDK_INT >= 23) ctx.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}")))
                            else ctx.startActivity(Intent(Settings.ACTION_SETTINGS))
                        }.onFailure { Toast.makeText(ctx, "Pil ayarı açılamadı.", Toast.LENGTH_LONG).show() }
                    }
                    10 -> {
                        GlassButton("Kesin alarm erişimi", Icons.Rounded.Settings) {
                            runCatching {
                                if (Build.VERSION.SDK_INT >= 31) ctx.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}")))
                                else ctx.startActivity(Intent(Settings.ACTION_SETTINGS))
                            }.onFailure { Toast.makeText(ctx, "Alarm ayarı açılamadı.", Toast.LENGTH_LONG).show() }
                        }
                        GlassButton("Rahatsız Etmeyin erişimi", Icons.Rounded.Settings) {
                            runCatching { ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) }
                                .onFailure { Toast.makeText(ctx, "Rahatsız Etmeyin ayarı açılamadı.", Toast.LENGTH_LONG).show() }
                        }
                    }
                    11 -> Text("Kumanda: yön tuşlarıyla gezin, OK ile seç, Geri ile bir önceki panele dön. Ana ekrandaki film/dizi afişleri ayrıntı ve oynatma seçeneklerini; TV kartları kanal ve EPG bilgilerini açar. HayTv Player içinde OK kontrolleri, Geri ise önce açık çekmeceyi kapatır.", color = Ink.text, fontSize = 12.sp, lineHeight = 19.sp)
                    else -> {
                        Text("HayalOS hazır. Seçtiğin tema kalıcı varsayılanın olarak kaydedildi.", color = LocalTheme.current.hues.a, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        GlassButton("İzin ve erişim merkezini aç", Icons.Rounded.Security) { ui.go("permissions") }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            GlassButton("Geri", Icons.Rounded.Settings) { if (step > 0) step-- }
            GlassButton(if (step == steps.lastIndex) "HayalOS'u kullanmaya başla" else "Devam et", Icons.Rounded.PlayArrow) {
                if (step < steps.lastIndex) step++ else onFinish()
            }
        }
    }
}

@Composable
fun ThemeInstallPage(ui: UiCtx, onBack: () -> Unit) {
    FirstRunSetupWizard(ui, onBack)
}

@Composable
fun PermissionCenterPage(ui: UiCtx, onBack: () -> Unit, firstRun: Boolean = false) {
    val ctx = LocalContext.current
    if (firstRun) {
        FirstRunSetupWizard(ui) {
            ctx.getSharedPreferences("hayalos_permission_onboarding", Context.MODE_PRIVATE)
                .edit().putBoolean("permission_setup_completed", true).putBoolean("permission_center_seen", true).apply()
            onBack()
        }
        return
    }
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

    val postNotif = Build.VERSION.SDK_INT < 33 || granted(ctx, Manifest.permission.POST_NOTIFICATIONS)
    val appNotificationsEnabled = Build.VERSION.SDK_INT < 24 || runCatching {
        (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager).areNotificationsEnabled()
    }.getOrDefault(false)
    val notificationChannelCount = if (Build.VERSION.SDK_INT >= 26) runCatching {
        (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager).notificationChannels.size
    }.getOrDefault(0) else 0
    val dndAllowed = Build.VERSION.SDK_INT < 23 || runCatching {
        (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager).isNotificationPolicyAccessGranted
    }.getOrDefault(false)
    val batteryExempt = Build.VERSION.SDK_INT < 23 || runCatching {
        (ctx.getSystemService(Context.POWER_SERVICE) as PowerManager).isIgnoringBatteryOptimizations(ctx.packageName)
    }.getOrDefault(false)
    val usageAccessAllowed = runCatching {
        val appOps = ctx.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, ctx.applicationInfo.uid, ctx.packageName) == AppOpsManager.MODE_ALLOWED
    }.getOrDefault(false)
    val microphone = granted(ctx, Manifest.permission.RECORD_AUDIO)
    val overlayAllowed = Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(ctx)
    val writeSettingsAllowed = Build.VERSION.SDK_INT < 23 || Settings.System.canWrite(ctx)
    val exactAlarmAllowed = Build.VERSION.SDK_INT < 31 || runCatching {
        (ctx.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager).canScheduleExactAlarms()
    }.getOrDefault(false)
    val listener = notificationListenerGranted(ctx)
    val listenerConnected = HayalNotificationListener.connected
    val remoteAccessibility = accessibilityServiceEnabled(ctx, HayalRemoteAccessibilityService::class.java)
    val fireTvAccessibility = accessibilityServiceEnabled(ctx, FireTvHomeRedirectService::class.java)
    val location = granted(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) || granted(ctx, Manifest.permission.ACCESS_FINE_LOCATION)
    val media = mediaPermissions().any { granted(ctx, it) }
    val allMedia = mediaPermissions().all { granted(ctx, it) }
    val h = LocalTheme.current.hues

    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PageHeader("İzin ve erişim merkezi", "İlk açılış izinleri ve tüm özel sistem erişimleri burada görüntülenir; her izni daha sonra değiştirebilirsin.", onBack)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (refresh > 0) "Son kontrol: güncel" else "İzin durumunu kontrol et", color = Ink.muted, fontSize = 10.sp)
            GlassButton("Yenile", Icons.Rounded.Settings) { refresh++ }
        }
        Panel(Modifier.fillMaxWidth(), "Bildirim sistemi") {
            Text("Android bildirim izni: " + if (postNotif) "Verildi" else "Gerekli", color = if (postNotif) h.a else Ink.muted, fontSize = 11.sp)
            Text("HayalOS uygulama bildirimleri: " + if (appNotificationsEnabled) "Açık" else "Kapalı", color = if (appNotificationsEnabled) h.a else Ink.muted, fontSize = 11.sp)
            Text("Tanımlı bildirim kategorisi: $notificationChannelCount", color = Ink.muted, fontSize = 10.sp)
            Text("Rahatsız Etmeyin erişimi: " + if (dndAllowed) "Açık" else "Kapalı", color = if (dndAllowed) h.a else Ink.muted, fontSize = 11.sp)
            Text("Bildirim dinleme izni: " + if (listener) "Açık" else "Kapalı", color = if (listener) h.a else Ink.muted, fontSize = 11.sp)
            Text("Canlı servis bağlantısı: " + if (listenerConnected) "Bağlı" else if (listener) "Yeniden bağlanması bekleniyor" else "İzin bekleniyor", color = if (listenerConnected) h.a else Ink.muted, fontSize = 11.sp)
            Text("Bildirim merkezi ve medya oturumları için Android'in özel Bildirim Erişimi izni gerekir. TV üreticisine göre ayar ekranının adı değişebilir.", color = Ink.muted, fontSize = 10.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (Build.VERSION.SDK_INT >= 33 && !postNotif) GlassButton("Bildirim izni", Icons.Rounded.Notifications) { notificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                GlassButton(if (listener) "Erişimi yönet" else "Bildirim erişimini aç", Icons.Rounded.Notifications) {
                    // Android 13+ dışarıdan yüklenen APK'larda önce kullanıcıya sistem uyarısını
                    // gösterir. Kullanıcı bu ekrandan HayalOS'a döndüğünde sonraki adımı anlat.
                    returningFromNotificationSettings = Build.VERSION.SDK_INT >= restrictionSdk() && !listener
                    val opened = runCatching {
                        ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    }.isSuccess
                    if (!opened) {
                        returningFromNotificationSettings = false
                        val fallbackOpened = runCatching {
                            ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName)))
                        }.isSuccess
                        if (!fallbackOpened) showRestrictedHelp = true
                    }
                }
                if (Build.VERSION.SDK_INT >= restrictionSdk() && !listener) GlassButton("Kısıtlı ayar adımları", Icons.Rounded.Settings) { showRestrictedHelp = true }
                GlassButton("Rahatsız Etmeyin erişimini yönet", Icons.Rounded.Settings) {
                    runCatching { ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) }
                        .onFailure { ctx.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)) }
                }
                GlassButton("Merkezi aç", Icons.Rounded.Notifications) { ui.go("notif") }
            }
        }
        Panel(Modifier.fillMaxWidth(), "HayTv canlı altyazı mikrofonu") {
            Text(if (microphone) "Mikrofon izni verildi" else "Canlı altyazıyı kullanmak için mikrofon izni bekleniyor",
                color = if (microphone) h.a else Ink.muted, fontSize = 11.sp)
            Text("Mikrofon yalnızca HayTv Player içinde canlı altyazı özelliğini sen etkinleştirdiğinde kullanılır. İzin vermek tek başına dinlemeyi başlatmaz.",
                color = Ink.muted, fontSize = 10.sp)
            GlassButton(if (microphone) "Uygulama izinlerini yönet" else "Mikrofon izni iste", Icons.Rounded.MusicNote) {
                if (!microphone) microphoneLauncher.launch(Manifest.permission.RECORD_AUDIO)
                else runCatching { ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName))) }
            }
        }
        Panel(Modifier.fillMaxWidth(), "Diğer özel sistem erişimleri") {
            Text("Bu izinler Android tarafından ayrı güvenlik ekranlarında yönetilir. HayalOS bunları kullanıcı onayı olmadan etkinleştiremez.",
                color = Ink.muted, fontSize = 10.sp)
            Text("Ekran üstünde gösterme: " + if (overlayAllowed) "Açık" else "Kapalı",
                color = if (overlayAllowed) h.a else Ink.muted, fontSize = 11.sp)
            GlassButton("Ekran üstü erişimini yönet", Icons.Rounded.Settings) {
                if (Build.VERSION.SDK_INT >= 23) runCatching {
                    ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}")))
                }.onFailure { runCatching { ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName))) } }
                else refresh++
            }
            Text("Kesin alarm: " + if (exactAlarmAllowed) "Açık" else "Kapalı",
                color = if (exactAlarmAllowed) h.a else Ink.muted, fontSize = 11.sp)
            if (Build.VERSION.SDK_INT >= 31) GlassButton("Kesin alarm erişimini yönet", Icons.Rounded.Settings) {
                runCatching { ctx.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}"))) }
                    .onFailure { runCatching { ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName))) } }
            }
            Text("Sistem ayarlarını değiştirme: " + if (writeSettingsAllowed) "Açık" else "Kapalı",
                color = if (writeSettingsAllowed) h.a else Ink.muted, fontSize = 11.sp)
            GlassButton("Sistem ayarları erişimini yönet", Icons.Rounded.Settings) {
                if (Build.VERSION.SDK_INT >= 23) runCatching {
                    ctx.startActivity(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${ctx.packageName}")))
                }.onFailure { runCatching { ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName))) } }
                else refresh++
            }
        }
        Panel(Modifier.fillMaxWidth(), "Erişilebilirlik hizmetleri") {
            Text("Sistem uygulama değiştirici: " + if (remoteAccessibility) "Açık" else "Kapalı", color = if (remoteAccessibility) h.a else Ink.muted, fontSize = 11.sp)
            Text("Fire TV ana ekran yönlendirme: " + if (fireTvAccessibility) "Açık" else "Kapalı", color = if (fireTvAccessibility) h.a else Ink.muted, fontSize = 11.sp)
            Text("Bu özel izin Android'in Erişilebilirlik ayarlarından kullanıcı tarafından etkinleştirilir. TV ve TV Box cihazlarında menü adı üreticiye göre değişebilir.", color = Ink.muted, fontSize = 10.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton("Erişilebilirlik ayarlarını aç", Icons.Rounded.Settings) {
                    runCatching { ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                        .onFailure { runCatching { ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName))) } }
                }
                GlassButton("Durumu yenile", Icons.Rounded.Settings) { refresh++ }
            }
        }
        Panel(Modifier.fillMaxWidth(), "Arka plan ve kullanım erişimi") {
            Text("Pil optimizasyonu istisnası: " + if (batteryExempt) "Etkin" else "Standart pil yönetimi", color = if (batteryExempt) h.a else Ink.muted, fontSize = 11.sp)
            Text("Android, arka plan işlemlerini pil tasarrufu için kısıtlayabilir. Bu ekran yalnızca sistem ayarını açar; istisnayı sen seçersin.", color = Ink.muted, fontSize = 10.sp)
            GlassButton("Pil optimizasyonu ayarlarını aç", Icons.Rounded.Settings) {
                runCatching { ctx.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
                    .onFailure { ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName))) }
            }
            Text("Uygulama kullanım erişimi: " + if (usageAccessAllowed) "Açık" else "Kapalı", color = if (usageAccessAllowed) h.a else Ink.muted, fontSize = 11.sp)
            Text("Son kullanılan uygulamalar ve kullanım istatistikleri için Android'in ayrı iznidir.", color = Ink.muted, fontSize = 10.sp)
            GlassButton("Kullanım erişimini yönet", Icons.Rounded.Settings) {
                runCatching { ctx.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
                    .onFailure { ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName))) }
            }
        }
        Panel(Modifier.fillMaxWidth(), "Konum erişimi") {
            Text(if (location) "Konum izni verildi" else "Konum izni henüz verilmedi", color = if (location) h.a else Ink.muted, fontSize = 11.sp)
            Text("Yalnızca hava durumu ve konuma bağlı yerel bilgiler için ön plan konumu kullanılır. Arka plan konumu istenmez.", color = Ink.muted, fontSize = 10.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton(if (location) "Konumdan şehir seç" else "Konum izni iste", Icons.Rounded.LocationOn) {
                    if (!location) locationLauncher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
                    else {
                        val nearest = nearestCityFromLastLocation(ctx)
                        if (nearest != null) ui.cfg.setInt("city", ui.cfg.city, nearest)
                        else Toast.makeText(ctx, "Son konum bulunamadı. Konum hizmetlerini açıp tekrar dene.", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
        if (!isTvDevice) {
        Panel(Modifier.fillMaxWidth(), "Medya ve galeri erişimi") {
            Text(if (allMedia) "Medya izinleri verildi" else if (media) "Kısmi medya erişimi var" else "Medya izni verilmedi", color = if (media) h.a else Ink.muted, fontSize = 11.sp)
            Text("Şu An Ne Çalıyor bilgisi bildirim erişimini kullanır. Galeri ve yerel medya dosyaları için Android sürümüne uygun fotoğraf, video ve ses izinleri ayrı istenir.", color = Ink.muted, fontSize = 10.sp)
            GlassButton("Medya izinlerini iste", Icons.Rounded.MusicNote) { mediaLauncher.launch(mediaPermissions()) }
            GlassButton("Medya merkezini aç", Icons.Rounded.PlayArrow) { ui.go("nowplaying") }
        }
        }
        Panel(Modifier.fillMaxWidth(), "Dosya ve klasör seçimi") {
            Text("Dosya erişimi, tüm depolamayı açan geniş bir izin yerine Android'in güvenli dosya seçicisiyle yapılır. Seçilen dosyaya kalıcı okuma izni alınır.", color = Ink.muted, fontSize = 10.sp)
            if (selectedFile.isNotBlank()) Text("Dosya: $selectedFile", color = h.a, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (selectedFolder.isNotBlank()) Text("Klasör: $selectedFolder", color = h.a, fontSize = 9.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton("Dosya seç", Icons.Rounded.FolderOpen) { fileLauncher.launch(arrayOf("*/*")) }
                GlassButton("Klasör seç", Icons.Rounded.FolderOpen) { folderLauncher.launch(null) }
            }
        }
        Panel(Modifier.fillMaxWidth(), "Uygulama izinleri") {
            Text("Android izin yöneticisinden tüm izinleri ve son erişimleri görüntüleyebilirsin.", color = Ink.muted, fontSize = 10.sp)
            GlassButton("HayalOS uygulama izinleri", Icons.Rounded.Settings) {
                runCatching { ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName))) }
            }
        }
    }
    if (showRestrictedHelp) AlertDialog(
        onDismissRequest = { showRestrictedHelp = false },
        title = { Text("Android kısıtlanmış ayarı") },
        text = { Text("Bu güvenlik uyarısı Android tarafından gösterilir; HayalOS bunu kendi başına kaldıramaz. Şimdi şu adımları uygula:\n\n1. ‘Uygulama bilgilerini aç’ düğmesine bas.\n2. HayalOS Uygulama bilgileri ekranında sağ üstteki ⋮ menüsünü aç ve ‘Kısıtlanmış ayarlara izin ver’ seçeneğini seç. Xiaomi/Redmi/POCO sürümünde bu seçenek görünmüyorsa sayfanın en altına kadar kaydır.\n3. Telefon PIN'i veya parmak iziyle onayla.\n4. HayalOS'a dön, ‘Bildirim erişimini aç’ düğmesine tekrar bas ve ‘HayalOS Bildirim Köprüsü’ erişimini etkinleştir.\n\n‘Kısıtlanmış ayarlara izin ver’ seçeneği görünmüyorsa bildirim erişimi ekranına dön, HayalOS anahtarına dokunup çıkan ‘Kısıtlanmış ayar’ uyarısında TAMAM'a bas; ardından bu adımları tekrar uygula. Android bu izni kullanıcı onayı olmadan açtırmaz.") },
        confirmButton = { TextButton(onClick = {
            showRestrictedHelp = false
            runCatching { ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName))) }
        }) { Text("Uygulama bilgilerini aç") } },
        dismissButton = { TextButton(onClick = { showRestrictedHelp = false }) { Text("Kapat") } }
    )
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
