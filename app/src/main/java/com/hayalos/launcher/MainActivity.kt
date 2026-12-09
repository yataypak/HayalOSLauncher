package com.hayalos.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import android.os.SystemClock
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.hayalos.launcher.service.HayalNotificationListener
import com.hayalos.launcher.service.HayalRemoteAccessibilityService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val homeSignal = mutableIntStateOf(0)
    private val updateSignal = mutableIntStateOf(0)
    private val remoteShortcutSignal = mutableIntStateOf(0)
    private val remoteShortcutAction = mutableStateOf("")
    private val suMicrophonePermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        getSharedPreferences("hayalos_su_assistant", Context.MODE_PRIVATE)
            .edit().putBoolean("voice_allowed", granted).apply()
        if (!granted) Toast.makeText(this,
            "SU sesli komutları için mikrofon iznini Ayarlar bölümünden açabilirsin.",
            Toast.LENGTH_LONG).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // TV cihazlarında açılış sırasında izin penceresi bazı üretici arayüzlerinde
        // HOME başlatmasını kesebiliyor. Bildirim izni TV'de İzinler ekranından açılır.
        val isTvDevice = packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_LEANBACK)
        if (!isTvDevice && android.os.Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            runCatching { requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 4302) }
        }
        // Bazı TV üretici yazılımlarında alarm/servis API'leri beklenmeyen istisna döndürebilir.
        // Bu yardımcı servislerin hatası launcher'ın açılışını durdurmamalı.
        runCatching { PrayerReminderScheduler.scheduleNext(this) }
        runCatching { HayalUpdateManager.schedule(this) }
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val lastContentCheck = RemoteContentUpdates.lastCheck(applicationContext)
                if (System.currentTimeMillis() - lastContentCheck >= 6L * 60L * 60L * 1000L) {
                    runCatching { RemoteContentUpdates.checkAndInstall(applicationContext) }
                }
            } catch (cancel: kotlinx.coroutines.CancellationException) {
                throw cancel
            } catch (_: Exception) {
                // Uzak içerik denetimi başarısız olsa da uygulama açılışı etkilenmez.
            }
        }
        window.statusBarColor = android.graphics.Color.rgb(5, 6, 9)
        window.navigationBarColor = android.graphics.Color.rgb(5, 6, 9)
        setContent { HayalApp(homeSignal.intValue, updateSignal.intValue, remoteShortcutSignal.intValue, remoteShortcutAction.value) }
        // TV açılışında SU sesli komutları için mikrofon iznini kullanıcıdan iste.
        // İzin verilmesi tek başına mikrofonu dinlemeye başlatmaz; SU içindeki dinleme tercihi ayrıca açılır.
        if (isTvDevice && checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            lifecycleScope.launch {
                delay(1200L)
                if (!isFinishing && checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    runCatching { suMicrophonePermission.launch(android.Manifest.permission.RECORD_AUDIO) }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Android TV / Mi Box bazı üretici ROM'larında bildirim dinleyicisini uyku sonrası ayırabiliyor.
        runCatching { HayalNotificationListener.rebindIfAllowed(applicationContext) }
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL) AppCache.clear()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        when {
            intent.getBooleanExtra("open_update_center", false) -> updateSignal.intValue++
            intent.getBooleanExtra("open_apps", false) -> {
                remoteShortcutAction.value = "apps"
                remoteShortcutSignal.intValue++
            }
            intent.hasCategory(Intent.CATEGORY_HOME) -> homeSignal.intValue++
        }
    }
}

@Composable
fun HayalApp(homeSignal: Int, updateSignal: Int, remoteShortcutSignal: Int, remoteShortcutAction: String) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("hayalos_v2", Context.MODE_PRIVATE) }
    val settingsRepository = remember { HayalSettingsRepository(ctx) }
    val cfg = remember { Cfg(prefs, settingsRepository) }
    val store = remember { Store(prefs, ctx) }
    val advanced = remember { AdvancedPrefs(ctx) }
    val live = remember { Live() }
    val feedRepository = remember { HayalFeedRepository(ctx) }
    val theme = Themes[cfg.theme.intValue.coerceIn(0, Themes.size - 1)]
    LaunchedEffect(theme.id) {
        // Bozuk/uyumsuz bir widget tercihi uygulamanın açılışını durdurmasın.
        runCatching { WidgetLayoutState.load(ctx, theme.id, defaultWidgetsForTheme(theme.id)) }
    }
    // Keep each destination composition state while navigating between launcher pages.
    val pageStateHolder = androidx.compose.runtime.saveable.rememberSaveableStateHolder()

    // Uygulama listesi
    var tick by remember { mutableIntStateOf(0) }
    val rawApps by produceState(initialValue = emptyList<TvApp>(), tick) {
        val t0 = SystemClock.elapsedRealtime()
        try {
            loadAppsFlow(ctx, value.isEmpty()).collect { part ->
                if (Perf.firstAppsMs < 0) Perf.firstAppsMs = Perf.since()
                value = part
            }
        } catch (cancel: kotlinx.coroutines.CancellationException) {
            throw cancel
        } catch (_: Exception) {
            // Paket/ikon taraması başarısız olsa da boş uygulama listesiyle ana ekran açılır.
            value = emptyList()
        } finally {
            Perf.lastLoadMs = SystemClock.elapsedRealtime() - t0
            if (Perf.allAppsMs < 0) Perf.allAppsMs = Perf.since()
            Perf.appCount = value.size
        }
    }
    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) {
                val intent = i ?: return
                val pkg = intent.data?.schemeSpecificPart ?: return
                val replacing = intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)
                // Uygulama güncellemesinde REMOVED ve ADDED yayınları geçicidir.
                // Listeyi yalnızca son REPLACED yayınında yenile; normal kurma/kaldırmada
                // ise ilgili tek yayın yeterlidir.
                val shouldRefresh = when (intent.action) {
                    Intent.ACTION_PACKAGE_ADDED -> !replacing
                    Intent.ACTION_PACKAGE_REMOVED -> !replacing
                    Intent.ACTION_PACKAGE_REPLACED -> true
                    else -> false
                }
                if (shouldRefresh) {
                    AppCache.remove(pkg)
                    tick++
                }
            }
        }
        val f = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        // Paket yayıncısı kaydı başarısız olsa bile ana ekran çalışmaya devam etsin.
        val registered = runCatching { ctx.registerReceiver(receiver, f); true }.getOrDefault(false)
        onDispose { if (registered) runCatching { ctx.unregisterReceiver(receiver) } }
    }

    LaunchedEffect(settingsRepository, cfg) {
        try {
            settingsRepository.configValues().collect { values -> cfg.restoreFromDataStore(values) }
        } catch (cancel: kotlinx.coroutines.CancellationException) {
            throw cancel
        } catch (_: Exception) {
            // Bozuk/erişilemeyen ayar deposu ana ekranı çökertmemeli; yerel ayarlar kullanılmaya devam eder.
        }
    }
    LaunchedEffect(settingsRepository, theme.id) {
        try {
            settingsRepository.dockOrientation(theme.id).collect { live.dockOrientation = it }
        } catch (cancel: kotlinx.coroutines.CancellationException) {
            throw cancel
        } catch (_: Exception) {
            live.dockOrientation = DockOrientation.HORIZONTAL
        }
    }
    LaunchedEffect(
        feedRepository, cfg.feedRefreshMinutes.intValue,
        cfg.moduleNews.value, cfg.moduleSports.value
    ) {
        // Haber ve spor akışları döviz verisinin ilk yüklenmesini geciktirmesin.
        delay(1800)
        while (cfg.moduleNews.value || cfg.moduleSports.value) {
            try {
                if (cfg.moduleNews.value) {
                    live.newsFeed = withContext(Dispatchers.IO) { feedRepository.news(cfg.feedRefreshMinutes.intValue) }
                }
                if (cfg.moduleSports.value) {
                    live.sportsFeed = withContext(Dispatchers.IO) { feedRepository.sports(cfg.feedRefreshMinutes.intValue) }
                }
            } catch (cancel: kotlinx.coroutines.CancellationException) {
                throw cancel
            } catch (_: Exception) {
                // Ağ/RSS hataları ana ekranı etkilemez.
            }
            delay(cfg.feedRefreshMinutes.intValue.coerceIn(5, 60) * 60_000L)
        }
    }
    LaunchedEffect(feedRepository, cfg.feedRefreshMinutes.intValue, cfg.moduleFinance.value) {
        if (cfg.moduleFinance.value) {
            delay(900)
            while (cfg.moduleFinance.value) {
                try {
                    live.exchangeFeed = withContext(Dispatchers.IO) {
                        feedRepository.exchange(cfg.feedRefreshMinutes.intValue)
                    }
                } catch (cancel: kotlinx.coroutines.CancellationException) {
                    throw cancel
                } catch (_: Exception) {
                    live.exchangeFeed = FeedSnapshot(error = "Döviz verisi alınamadı; yeniden denenecek.")
                }
                delay(cfg.feedRefreshMinutes.intValue.coerceIn(5, 60) * 60_000L)
            }
        }
    }

    // Canlı veriler
    LaunchedEffect(Unit) {
        // İlk açılışta sistem servislerini sorgulamak yerine önce launcher arayüzünü göster.
        delay(1200)
        while (true) {
            try {
                live.stats = withContext(Dispatchers.Default) { readStats(ctx) }
                val b = readBattery(ctx); live.battery = b.first; live.charging = b.second
                live.usb = readUsb(ctx); live.bluetooth = readBluetooth(ctx)
                readVolume(ctx).let { live.volumePct = it.first; live.muted = it.second }
                live.notifCount = HayalNotificationListener.items.size
            } catch (cancel: kotlinx.coroutines.CancellationException) {
                throw cancel
            } catch (_: Exception) {
                // Üreticiye özel sistem API hataları bir sonraki ölçümde yeniden denenir.
            }
            delay(if (cfg.lite.value) 15_000L else 5000L)
        }
    }
    LaunchedEffect(cfg.city.intValue) {
        live.weather = null
        live.weatherFailed = false
        // Üst durum çubuğunda hava durumu her zaman görünür; widget kapalı olsa da veri yüklenir.
        delay(900)
        while (true) {
            val w = try {
                withContext(Dispatchers.IO) { fetchWeather(Cities[cfg.city.intValue.coerceIn(0, Cities.size - 1)]) }
            } catch (cancel: kotlinx.coroutines.CancellationException) {
                throw cancel
            } catch (_: Exception) {
                null
            }
            if (w != null) {
                live.weather = w
                live.weatherFailed = false
            } else {
                live.weatherFailed = true
            }
            // Ağ hatalarında daha sık yeniden dene; başarılı veriyi yarım saatte yenile.
            delay(if (w == null) 30_000L else 1_800_000L)
        }
    }

    // Gezinme durumu
    var page by remember { mutableStateOf("home") }
    var showBootAnimation by remember { mutableStateOf(false) }
    var perfReturnPage by remember { mutableStateOf("settings") }
    var appsTab by remember { mutableStateOf("Tümü") }
    var sheet by remember { mutableStateOf<TvApp?>(null) }
    var renaming by remember { mutableStateOf<TvApp?>(null) }
    var quick by remember { mutableStateOf(false) }
    var noteEdit by remember { mutableStateOf(false) }
    val remoteScope = rememberCoroutineScope()
    var pendingRemoteShorts by remember { mutableStateOf<Map<Int, Job>>(emptyMap()) }
    var lastRemoteTapAtByKey by remember { mutableStateOf<Map<Int, Long>>(emptyMap()) }
    var remoteTapCounts by remember { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    var remoteKeysDown by remember { mutableStateOf(setOf<Int>()) }
    var consumedRemoteComboKeys by remember { mutableStateOf(setOf<Int>()) }
    var menuDownAt by remember { mutableStateOf(0L) }
    var menuLastTapAt by remember { mutableStateOf(0L) }
    var pendingMenuAction by remember { mutableStateOf<Job?>(null) }


    LaunchedEffect(page, cfg.moduleMedia.value, cfg.wMedia.value, cfg.wContinue.value, advanced.profile) {
        // Medya oturumu sorgusunu ilk çizimden sonraya bırak.
        delay(1400)
        val saved = ctx.getSharedPreferences("hayalos_continue", 0)
        val guestSession = advanced.profile == HayalProfile.GUEST
        store.updateGuestMode(guestSession)
        // Misafir oturumunda önceki kullanıcının "Devam et" geçmişini gösterme
        // ve misafir oturumunda izlenen içeriği kalıcı geçmişe yazma.
        if (guestSession) {
            live.lastMedia = null
        } else {
            val savedTitle = saved.getString("title", "").orEmpty()
            if (savedTitle.isNotBlank() && live.lastMedia == null) {
                live.lastMedia = LastMediaInfo(savedTitle, saved.getString("artist", "").orEmpty(), saved.getString("app", "").orEmpty(), saved.getString("package", "").orEmpty())
            }
        }
        while (cfg.moduleMedia.value && (cfg.wMedia.value || cfg.wContinue.value || page == "nowplaying")) {
            val r = try {
                withContext(Dispatchers.Default) { readMedia(ctx) }
            } catch (cancel: kotlinx.coroutines.CancellationException) {
                throw cancel
            } catch (_: Exception) {
                // TV üreticilerinin MediaSession servisleri hata verse bile ana ekran açık kalır.
                false to null
            }
            live.mediaPermission = r.first
            live.media = r.second
            if (!guestSession) {
                r.second?.let { media ->
                    val last = LastMediaInfo(media.title, media.artist, media.app, media.packageName)
                    live.lastMedia = last
                    saved.edit().putString("title", last.title).putString("artist", last.artist).putString("app", last.app).putString("package", last.packageName).apply()
                }
            }
            delay(if (cfg.lite.value) 5000L else 2000L)
        }
    }

    LaunchedEffect(Unit) {
        // Ana ekran hazır olma süresini görsel animasyondan ayrı ölç.
        if (Perf.homeMs < 0) Perf.homeMs = Perf.since()
        // Animasyon isteğe bağlıdır; kapalıyken ilk karede doğrudan ana ekran gösterilir.
        if (advanced.bootSound) {
            runCatching {
                val bootTone = android.media.ToneGenerator(android.media.AudioManager.STREAM_MUSIC, 55)
                bootTone.startTone(android.media.ToneGenerator.TONE_PROP_ACK, 160)
                delay(180L)
                bootTone.release()
            }
        }
        if (advanced.bootAnimation) {
            showBootAnimation = true
            delay(1850L)
            showBootAnimation = false
        }
    }
    LaunchedEffect(page) {
        // Ekran değiştiğinde yarım kalan çoklu basış zamanlayıcılarını ve tuş durumlarını sıfırla.
        pendingRemoteShorts.values.forEach { it.cancel() }
        pendingRemoteShorts = emptyMap()
        lastRemoteTapAtByKey = emptyMap()
        remoteTapCounts = emptyMap()
        remoteKeysDown = emptySet()
        consumedRemoteComboKeys = emptySet()
    }
    LaunchedEffect(homeSignal) { if (homeSignal > 0) { page = "home"; sheet = null; renaming = null } }
    LaunchedEffect(updateSignal) { if (updateSignal > 0) { page = "update"; sheet = null; renaming = null } }
    LaunchedEffect(remoteShortcutSignal) {
        if (remoteShortcutSignal > 0) {
            when (remoteShortcutAction) {
                "apps" -> { appsTab = "Tümü"; page = "apps"; sheet = null }
            }
        }
    }
    BackHandler(enabled = page != "home" || renaming != null || noteEdit || quick || sheet != null) {
        when {
            // Kapatma sırası, aşağıdaki çizim sırasıyla aynı olmalı:
            // yeniden adlandırma > not düzenleme > hızlı ayarlar > uygulama menüsü.
            renaming != null -> renaming = null
            noteEdit -> noteEdit = false
            quick -> quick = false
            sheet != null -> sheet = null
            page == "perf" -> page = perfReturnPage
            page in setOf("keytest", "guide", "about", "contact", "update", "wallpaper", "permissions", "icons", "advanced", "advanced_remote", "advanced_security", "iptv_settings") -> page = "settings"
            page == "settings" -> page = "home"
            page != "home" -> page = "home"
        }
    }

    val apps = rawApps.map { a -> store.names[a.pkg]?.let { a.copy(label = it) } ?: a }
    val visibleApps = orderApps(apps.filter { it.pkg !in store.hidden && advanced.canLaunch(it.pkg) }, cfg, store)

    val open: (TvApp) -> Unit = { a ->
        if (!advanced.canLaunch(a.pkg)) {
            Toast.makeText(ctx, "Bu uygulama çocuk profili için izinli değil", Toast.LENGTH_SHORT).show()
        } else if (launchPkg(ctx, a.pkg)) {
            if (advanced.profile != HayalProfile.GUEST) store.recordLaunch(a.pkg)
        } else Toast.makeText(ctx, "Uygulama açılamadı", Toast.LENGTH_SHORT).show()
    }
    val ui = UiCtx(
        cfg, store, live, visibleApps, open, { sheet = it },
        { p -> if (p == "perf") perfReturnPage = page; page = p }, { tab -> appsTab = tab; page = "apps" }, { action -> openSys(ctx, action) },
        { quick = true }, { noteEdit = true },
        { AppCache.clear(); tick++ }
    )

    val dispatchRemoteAction: (String) -> Unit = { chosen ->
        if (chosen != "none") performRemoteAction(
            chosen,
            { page = it },
            { tab -> appsTab = tab; page = "apps" },
            { pkg -> ui.apps.firstOrNull { it.pkg == pkg }?.let { ui.open(it) } },
            { operation ->
                when (operation) {
                    "volume_up" -> (ctx.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager).adjustStreamVolume(android.media.AudioManager.STREAM_MUSIC, android.media.AudioManager.ADJUST_RAISE, 0)
                    "volume_down" -> (ctx.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager).adjustStreamVolume(android.media.AudioManager.STREAM_MUSIC, android.media.AudioManager.ADJUST_LOWER, 0)
                    "mute" -> (ctx.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager).adjustStreamVolume(android.media.AudioManager.STREAM_MUSIC, android.media.AudioManager.ADJUST_TOGGLE_MUTE, 0)
                    "media_play" -> runCatching { ui.live.media?.controller?.transportControls?.play() }
                    "media_pause" -> runCatching { ui.live.media?.controller?.transportControls?.pause() }
                    "media_stop" -> runCatching { ui.live.media?.controller?.transportControls?.stop() }
                    "media_next" -> runCatching { ui.live.media?.controller?.transportControls?.skipToNext() }
                    "media_previous" -> runCatching { ui.live.media?.controller?.transportControls?.skipToPrevious() }
                    "media_rewind" -> runCatching { ui.live.media?.controller?.transportControls?.rewind() }
                    "media_fast_forward" -> runCatching { ui.live.media?.controller?.transportControls?.fastForward() }
                    "screenshot" -> {
                        if (HayalRemoteAccessibilityService.connected) {
                            ctx.sendBroadcast(Intent(HayalRemoteAccessibilityService.ACTION_TAKE_SCREENSHOT).setPackage(ctx.packageName))
                        } else {
                            Toast.makeText(ctx, "Ekran görüntüsü için HayalOS erişilebilirlik iznini etkinleştir.", Toast.LENGTH_LONG).show()
                            runCatching { ctx.startActivity(Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                        }
                    }
                    "quick_settings" -> {
                        if (HayalRemoteAccessibilityService.connected) ctx.sendBroadcast(Intent(HayalRemoteAccessibilityService.ACTION_OPEN_QUICK_SETTINGS).setPackage(ctx.packageName))
                        else runCatching { ctx.startActivity(Intent(android.provider.Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    }
                    "notification_shade" -> {
                        if (HayalRemoteAccessibilityService.connected) ctx.sendBroadcast(Intent(HayalRemoteAccessibilityService.ACTION_OPEN_NOTIFICATIONS).setPackage(ctx.packageName))
                        else page = "notif"
                    }
                    "system_settings", "wifi_settings", "bluetooth_settings", "display_settings", "sound_settings",
                    "network_settings", "app_settings", "accessibility_settings", "storage_settings",
                    "date_settings", "language_settings", "keyboard_settings", "developer_settings" -> {
                        val action = when (operation) {
                            "wifi_settings" -> android.provider.Settings.ACTION_WIFI_SETTINGS
                            "bluetooth_settings" -> android.provider.Settings.ACTION_BLUETOOTH_SETTINGS
                            "display_settings" -> android.provider.Settings.ACTION_DISPLAY_SETTINGS
                            "sound_settings" -> android.provider.Settings.ACTION_SOUND_SETTINGS
                            "network_settings" -> android.provider.Settings.ACTION_WIRELESS_SETTINGS
                            "app_settings" -> android.provider.Settings.ACTION_APPLICATION_SETTINGS
                            "accessibility_settings" -> android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS
                            "storage_settings" -> android.provider.Settings.ACTION_INTERNAL_STORAGE_SETTINGS
                            "date_settings" -> android.provider.Settings.ACTION_DATE_SETTINGS
                            "language_settings" -> android.provider.Settings.ACTION_LOCALE_SETTINGS
                            "keyboard_settings" -> android.provider.Settings.ACTION_INPUT_METHOD_SETTINGS
                            "developer_settings" -> android.provider.Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS
                            else -> android.provider.Settings.ACTION_SETTINGS
                        }
                        runCatching { ctx.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            .onFailure { Toast.makeText(ctx, "Bu ayar cihazda desteklenmiyor.", Toast.LENGTH_SHORT).show() }
                    }
                    "player_play_pause", "player_volume_up", "player_volume_down", "player_mute",
                    "player_quality", "player_audio", "player_subtitles", "player_aspect", "player_favorite",
                    "player_mini", "player_fullscreen", "player_split", "player_switch_pane", "player_channels",
                    "player_next_channel", "player_prev_channel", "player_seek_back", "player_seek_forward" -> {
                        ctx.sendBroadcast(Intent(ACTION_REMOTE_PLAYER_COMMAND)
                            .setPackage(ctx.packageName).putExtra("command", operation))
                    }
                    "refresh_apps" -> tick++
                    "clear_cache" -> {
                        AppCache.clear()
                        Toast.makeText(ctx, "HayalOS önbelleği temizlendi.", Toast.LENGTH_SHORT).show()
                    }
                    "open_apps" -> {
                        if (HayalRemoteAccessibilityService.connected) {
                            runCatching {
                                ctx.sendBroadcast(
                                    android.content.Intent(HayalRemoteAccessibilityService.ACTION_OPEN_RECENTS)
                                        .setPackage(ctx.packageName)
                                )
                            }.onFailure {
                                page = "recent"
                                Toast.makeText(ctx, "Sistem uygulama değiştiricisi açılamadı.", Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            page = "recent"
                            Toast.makeText(ctx, "Gerçek açık pencere görünümü için İzinler > Erişilebilirlik bölümünden HayalOS Sistem Uygulama Değiştirici'ni etkinleştir.", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
        )
    }


    val dens = LocalDensity.current
    val densityFactors = floatArrayOf(0.92f, 1f, 1.08f)
    val density = Density(
        dens.density * densityFactors[cfg.interfaceScale.intValue.coerceIn(0, 2)],
        dens.fontScale * if (cfg.bigText.value) 1.2f else 1f
    )
    val glass = floatArrayOf(0.6f, 1f, 1.35f)[cfg.glass.intValue.coerceIn(0, 2)]
    val grow = floatArrayOf(1.03f, 1.06f, 1.10f)[cfg.focusGrow.intValue.coerceIn(0, 2)]

    CompositionLocalProvider(
        LocalDensity provides density, LocalTheme provides theme, LocalHues provides theme.hues,
        LocalGlass provides glass, LocalFocusGrow provides grow,
        LocalBrandName provides cfg.brandName.value, LocalBrandMark provides cfg.brandMark.value,
        LocalBrandTagline provides cfg.brandTagline.value, LocalUiCtx provides ui
    ) {
        Box(
            Modifier.fillMaxSize().onPreviewKeyEvent { e ->
                val native = e.nativeKeyEvent
                if (e.key == Key.Menu && page != "keytest") {
                    if (e.type == KeyEventType.KeyDown) {
                        if (native.repeatCount == 0) menuDownAt = native.downTime
                        true
                    } else if (e.type == KeyEventType.KeyUp) {
                        val now = SystemClock.elapsedRealtime()
                        when {
                            renaming != null -> { renaming = null; pendingMenuAction?.cancel() }
                            noteEdit -> { noteEdit = false; pendingMenuAction?.cancel() }
                            quick -> { quick = false; pendingMenuAction?.cancel() }
                            sheet != null -> { sheet = null; pendingMenuAction?.cancel() }
                            menuLastTapAt > 0L && now - menuLastTapAt <= 430L -> {
                                pendingMenuAction?.cancel()
                                pendingMenuAction = null
                                menuLastTapAt = 0L
                                if (HayalRemoteAccessibilityService.connected) {
                                    ctx.sendBroadcast(Intent(HayalRemoteAccessibilityService.ACTION_OPEN_RECENTS).setPackage(ctx.packageName))
                                } else {
                                    page = "recent"
                                    Toast.makeText(ctx, "Gerçek açık pencere ekranı için HayalOS Sistem Uygulama Değiştirici erişilebilirlik iznini etkinleştir.", Toast.LENGTH_LONG).show()
                                }
                            }
                            else -> {
                                menuLastTapAt = now
                                pendingMenuAction?.cancel()
                                pendingMenuAction = remoteScope.launch {
                                    delay(440L)
                                    if (menuLastTapAt == now) {
                                        appsTab = "Tümü"
                                        page = "apps"
                                        menuLastTapAt = 0L
                                    }
                                    pendingMenuAction = null
                                }
                            }
                        }
                        true
                    } else true
                } else if (native.keyCode == android.view.KeyEvent.KEYCODE_HOME && page != "keytest") {
                    if (e.type == KeyEventType.KeyDown) {
                        // Tuş olayı uygulamaya ulaşırsa kısa HOME ve uzun ekran görüntüsü
                        // ayrımını KEY_UP anında yap; sistem HOME kısayolunu engelleme.
                        true
                    } else if (e.type == KeyEventType.KeyUp) {
                        if (native.eventTime - native.downTime >= 600L) {
                            if (HayalRemoteAccessibilityService.connected) {
                                ctx.sendBroadcast(Intent(HayalRemoteAccessibilityService.ACTION_TAKE_SCREENSHOT).setPackage(ctx.packageName))
                            } else {
                                Toast.makeText(ctx, "Ekran görüntüsü için HayalOS erişilebilirlik iznini etkinleştir.", Toast.LENGTH_LONG).show()
                                runCatching { ctx.startActivity(Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                            }
                        } else {
                            page = "home"
                            sheet = null
                            quick = false
                        }
                        true
                    } else true
                // Kumanda ayarları ve tuş test ekranında tuşlar ekrana ulaşmalı;
                // aksi halde atanmış OK/Enter tuşları ayarları seçmeyi ve testi engeller.
                } else if (page !in setOf("keytest", "advanced", "advanced_remote", "advanced_security") &&
                    native.keyCode in advanced.mappedRemoteKeyCodes()) {
                    val code = native.keyCode
                    val shortAction = advanced.remoteAction(code, false)
                    val longAction = advanced.remoteAction(code, true)
                    val doubleAction = advanced.remoteDoubleAction(code)
                    val tripleAction = advanced.remoteTripleAction(code)
                    // Kombinasyon için tanımlanan tuşlar, tekil eylemleri olmasa da dinlenmelidir.
                    val hasComboMapping = advanced.remoteCombos().any { it.first == code || it.second == code }
                    val hasMapping = shortAction != "none" || longAction != "none" ||
                        doubleAction != "none" || tripleAction != "none" || hasComboMapping
                    // Yalnızca uzun basma atanmış OK/Enter gibi tuşların normal kısa basma
                    // davranışı (odaklı düğmeyi etkinleştirme) korunur.
                    val longOnlyMapping = longAction != "none" && shortAction == "none" &&
                        doubleAction == "none" && tripleAction == "none" && !hasComboMapping
                    if (longOnlyMapping) {
                        if (e.type == KeyEventType.KeyDown) false
                        else if (e.type == KeyEventType.KeyUp) {
                            val isLongPress = native.eventTime - native.downTime >= 550L
                            if (isLongPress) dispatchRemoteAction(longAction)
                            isLongPress
                        } else false
                    } else if (!hasMapping) false
                    else if (e.type == KeyEventType.KeyDown) {
                        if (code !in remoteKeysDown) {
                            remoteKeysDown = remoteKeysDown + code
                            val partner = remoteKeysDown.firstOrNull { other ->
                                other != code && advanced.remoteComboAction(other, code) != "none"
                            }
                            if (partner != null) {
                                consumedRemoteComboKeys = consumedRemoteComboKeys + partner + code
                                dispatchRemoteAction(advanced.remoteComboAction(partner, code))
                            }
                        }
                        true
                    } else if (e.type == KeyEventType.KeyUp && code !in remoteKeysDown && code !in consumedRemoteComboKeys) {
                        // Odak/ekran değişimi sonrası eşleşmeyen KEY_UP sahte komut çalıştırmasın.
                        false
                    } else if (code in consumedRemoteComboKeys) {
                        consumedRemoteComboKeys = consumedRemoteComboKeys - code
                        remoteKeysDown = remoteKeysDown - code
                        true
                    } else {
                        remoteKeysDown = remoteKeysDown - code
                        val longPress = native.eventTime - native.downTime >= 550L
                        if (longPress) {
                            pendingRemoteShorts[code]?.cancel()
                            pendingRemoteShorts = pendingRemoteShorts - code
                            lastRemoteTapAtByKey = lastRemoteTapAtByKey - code
                            remoteTapCounts = remoteTapCounts - code
                            dispatchRemoteAction(if (longAction != "none") longAction else shortAction)
                        } else if (tripleAction != "none") {
                            val now = SystemClock.elapsedRealtime()
                            val previousTap = lastRemoteTapAtByKey[code] ?: 0L
                            val count = if (previousTap > 0L && now - previousTap <= 520L) (remoteTapCounts[code] ?: 1) + 1 else 1
                            pendingRemoteShorts[code]?.cancel()
                            if (count >= 3) {
                                pendingRemoteShorts = pendingRemoteShorts - code
                                lastRemoteTapAtByKey = lastRemoteTapAtByKey - code
                                remoteTapCounts = remoteTapCounts - code
                                dispatchRemoteAction(tripleAction)
                            } else {
                                lastRemoteTapAtByKey = lastRemoteTapAtByKey + (code to now)
                                remoteTapCounts = remoteTapCounts + (code to count)
                                val job = remoteScope.launch {
                                    delay(520L)
                                    val taps = remoteTapCounts[code] ?: count
                                    dispatchRemoteAction(if (taps >= 2 && doubleAction != "none") doubleAction else shortAction)
                                    pendingRemoteShorts = pendingRemoteShorts - code
                                    lastRemoteTapAtByKey = lastRemoteTapAtByKey - code
                                    remoteTapCounts = remoteTapCounts - code
                                }
                                pendingRemoteShorts = pendingRemoteShorts + (code to job)
                            }
                        } else if (doubleAction != "none") {
                            val now = SystemClock.elapsedRealtime()
                            val previousTap = lastRemoteTapAtByKey[code] ?: 0L
                            if (previousTap > 0L && now - previousTap <= 380L) {
                                pendingRemoteShorts[code]?.cancel()
                                pendingRemoteShorts = pendingRemoteShorts - code
                                lastRemoteTapAtByKey = lastRemoteTapAtByKey - code
                                dispatchRemoteAction(doubleAction)
                            } else {
                                lastRemoteTapAtByKey = lastRemoteTapAtByKey + (code to now)
                                pendingRemoteShorts[code]?.cancel()
                                val job = remoteScope.launch {
                                    delay(380L)
                                    dispatchRemoteAction(shortAction)
                                    pendingRemoteShorts = pendingRemoteShorts - code
                                    lastRemoteTapAtByKey = lastRemoteTapAtByKey - code
                                }
                                pendingRemoteShorts = pendingRemoteShorts + (code to job)
                            }
                        } else dispatchRemoteAction(shortAction)
                        true
                    }
                } else false
            }
        ) {
            ThemeBackground(theme, cfg.anim.value, cfg.motionSpeed.intValue)
            WallpaperLayer()
            pageStateHolder.SaveableStateProvider(page) {
                when (page) {
                "apps" -> AppsPage(ui, visibleApps, appsTab) { page = "home" }
                "recent" -> RecentAppsPage(ui) { page = "home" }
                "control" -> ControlCenterPage(ui) { page = "home" }
                "settings" -> SettingsPage(ui, apps) { page = "home" }
                "su" -> SuAssistantPage(ui.apps, ui.open, { target -> page = target }) { page = "home" }
                "store" -> HayStorePage { page = "home" }
                "iptv" -> IptvPage(ui, onBack = { page = "home" })
                "games" -> GamesPage { page = "home" }
                "iptv_settings" -> IptvPage(ui, onBack = { page = "settings" }, settingsOnly = true)
                "modules" -> ModuleManagerPage(ui) { page = "settings" }
                "search" -> SearchPage(ui, visibleApps) { page = "home" }
                "notif" -> NotifPage(ui) { page = "home" }
                "nowplaying" -> NowPlayingPage(ui) { page = "home" }
                "permissions" -> PermissionCenterPage(ui) { page = "settings" }
                "wallpaper" -> WallpaperCenterPage(ui) { page = "settings" }
                "quran" -> QuranPage(ui) { page = "home" }
                "prayer_settings" -> PrayerSettingsPage { page = "settings" }
                "update" -> UpdateCenterPage(ui) { page = "settings" }
                "guide" -> HayalGuidePage(ui) { page = "settings" }
                "about" -> HayalAboutPage { page = "settings" }
                "contact" -> HayalContactPage { page = "settings" }
                "icons" -> IconStudioPage(ui, apps) { page = "settings" }
                "studio" -> StudioHome(ui) { page = "settings" }
                "perf" -> PerfLabPage(ui) { page = perfReturnPage }
                "advanced" -> AdvancedCenterPage(ui, apps, { page = "settings" }, 0)
                "advanced_remote" -> AdvancedCenterPage(ui, apps, { page = "settings" }, 1)
                "advanced_security" -> AdvancedCenterPage(ui, apps, { page = "settings" }, 3)
                "keytest" -> KeyTestPage { page = "settings" }
                    else -> HomeLayout(ui, theme)
                }
            }
            sheet?.let { app ->
                AppSheet(
                    app, store, { sheet = null },
                    { sheet = null; open(app) },
                    { sheet = null; renaming = app },
                    { appInfo(ctx, app.pkg); sheet = null },
                    { uninstall(ctx, app.pkg); sheet = null }
                )
            }
            if (quick) QuickSettingsDialog(ui) { quick = false }
            if (noteEdit) NoteDialog(cfg.note.value, { cfg.saveNote(it) }) { noteEdit = false }
            NotificationHeadsUp(ui, visible = page != "notif")
            renaming?.let { app ->
                RenameDialog(app, store, rawApps.firstOrNull { it.pkg == app.pkg }?.label ?: app.label) { renaming = null }
            }
            if (showBootAnimation) HayalBootScreenOverlay()
        }
    }
}
@Composable
private fun HayalBootScreenOverlay() {
    Box(
        modifier = Modifier.fillMaxSize().background(
            Brush.linearGradient(listOf(themeColor(Color(0xFF05070B), LocalTheme.current), themeColor(Color(0xFF102820), LocalTheme.current), themeColor(Color(0xFF080D16), LocalTheme.current)))
        ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier.size(124.dp).clip(RoundedCornerShape(34.dp)).background(
                    Brush.linearGradient(listOf(themeColor(Color(0xFF1D9A69), LocalTheme.current), themeColor(Color(0xFF1767A5), LocalTheme.current)))
                ),
                contentAlignment = Alignment.Center
            ) {
                Text("H", color = Color.White, fontSize = 66.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.height(26.dp))
            Text("HAYALOS", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = 5.sp)
            Spacer(Modifier.height(8.dp))
            Text("AKILLI TV DENEYİMİ", color = themeColor(Color(0xFFB7D8CA), LocalTheme.current), fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 2.sp)
        }
    }
}
