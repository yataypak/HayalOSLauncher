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
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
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
        runCatching { HayalUpdateNotifier.schedule(this) }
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
        setContent { HayalApp(homeSignal.intValue, updateSignal.intValue) }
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
        if (intent.getBooleanExtra("open_update_center", false)) updateSignal.intValue++
        else if (intent.hasCategory(Intent.CATEGORY_HOME)) homeSignal.intValue++
    }
}

@Composable
fun HayalApp(homeSignal: Int, updateSignal: Int) {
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
    LaunchedEffect(cfg.city.intValue, cfg.wWeather.value, cfg.moduleLifestyle.value) {
        live.weather = null; live.weatherFailed = false
        // Hava durumu ağı yalnızca Yaşam modülü ve widget etkinse çalışır.
        if (cfg.moduleLifestyle.value && cfg.wWeather.value) {
            delay(2200)
            while (cfg.moduleLifestyle.value && cfg.wWeather.value) {
                val w = try {
                    withContext(Dispatchers.IO) { fetchWeather(Cities[cfg.city.intValue.coerceIn(0, Cities.size - 1)]) }
                } catch (cancel: kotlinx.coroutines.CancellationException) {
                    throw cancel
                } catch (_: Exception) {
                    null
                }
                if (w != null) { live.weather = w; live.weatherFailed = false } else live.weatherFailed = true
                delay(if (w == null) 60_000L else 1_800_000L)
            }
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
    BackHandler(enabled = true) {
        when {
            // Kapatma sırası, aşağıdaki çizim sırasıyla aynı olmalı:
            // yeniden adlandırma > not düzenleme > hızlı ayarlar > uygulama menüsü.
            renaming != null -> renaming = null
            noteEdit -> noteEdit = false
            quick -> quick = false
            sheet != null -> sheet = null
            page == "perf" -> page = perfReturnPage
            LauncherNavigation.isSettingsChild(page) -> page = "settings"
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
                    "media_next" -> runCatching { ui.live.media?.controller?.transportControls?.skipToNext() }
                    "media_previous" -> runCatching { ui.live.media?.controller?.transportControls?.skipToPrevious() }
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
                if (e.type == KeyEventType.KeyDown && e.key == Key.Menu && native.repeatCount == 0 && page != "keytest") {
                    when {
                        renaming != null -> renaming = null
                        noteEdit -> noteEdit = false
                        quick -> quick = false
                        sheet != null -> sheet = null
                        page == "home" -> page = "control"
                        page == "control" -> page = "home"
                        // Diğer ekranlarda Menu tuşu FocusBox uzun basma davranışına ulaşabilsin.
                        else -> return@onPreviewKeyEvent false
                    }
                    true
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
                "advanced_security" -> AdvancedCenterPage(ui, apps, { page = "settings" }, 2)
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
    val motion = androidx.compose.animation.core.rememberInfiniteTransition()
    val pulse by motion.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.045f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(1050),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        )
    )
    val orbit by motion.animateFloat(
        initialValue = -9f,
        targetValue = 9f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(1900),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        )
    )
    val shimmer by motion.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(900),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        )
    )
    Box(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                listOf(Color(0xFF020611), Color(0xFF07172D), Color(0xFF020611))
            )
        ),
        contentAlignment = Alignment.Center
    ) {
        // Subtle cinematic light beams behind the brand mark.
        Box(
            Modifier.fillMaxSize().background(
                Brush.radialGradient(
                    listOf(Color(0x33218DFF), Color.Transparent),
                    radius = 760f
                )
            )
        )
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(142.dp)
                    .graphicsLayer {
                        scaleX = pulse
                        scaleY = pulse
                        rotationZ = orbit
                    }
                    .clip(RoundedCornerShape(38.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF123B70), Color(0xFF071329), Color(0xFF10213C))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier.size(116.dp).border(3.dp, Color(0xFFFFC247).copy(alpha = shimmer), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("H", color = Color(0xFFF1F6FF), fontSize = 88.sp, fontWeight = FontWeight.Black)
                    Text(
                        "▶",
                        modifier = Modifier.padding(start = 49.dp, top = 4.dp),
                        color = Color(0xFFFFC247),
                        fontSize = 31.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
            Spacer(Modifier.height(30.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("HAYAL", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Black, letterSpacing = 6.sp)
                Box(
                    modifier = Modifier.size(width = 34.dp, height = 42.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("O", color = Color(0xFFFFC247), fontSize = 34.sp, fontWeight = FontWeight.Black)
                    Text(
                        "▶",
                        color = Color(0xFF071329),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(start = 1.dp, top = 1.dp)
                    )
                }
                Text("S", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Black)
            }
            Text(
                "LAUNCHER",
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 7.sp
            )
            Spacer(Modifier.height(14.dp))
            Text(
                "Daha Fazlası İçin...",
                color = Color(0xFFB8CBE5),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.2.sp
            )
            Spacer(Modifier.height(30.dp))
            Box(
                Modifier.size(width = 112.dp, height = 3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF19304F))
            ) {
                Box(
                    Modifier.fillMaxSize(0.62f)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF168DFF), Color(0xFFFFB52E))
                            )
                        )
                        .graphicsLayer { alpha = shimmer }
                )
            }
        }
    }
}
