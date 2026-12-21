package com.hayalos.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import android.os.SystemClock
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.runtime.withFrameNanos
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun isSettingsSubpage(page: String): Boolean = page in setOf(
    "keytest", "guide", "about", "contact", "update", "wallpaper", "icons","theme_settings",
    "advanced", "advanced_remote", "advanced_security", "setup",
    "modules", "phone_edit", "quran", "prayer_settings", "studio", "notif", "theme_install"
)

internal object HayalPhysicalKeys {
    private var menuBinding=""
    private var backBinding=""
    private fun signature(e:android.view.KeyEvent):String= listOf(e.device?.descriptor.orEmpty(),e.keyCode.toString(),e.scanCode.toString()).joinToString("|")
    fun load(ctx:Context){val p=ctx.getSharedPreferences("hayal_physical_keys",Context.MODE_PRIVATE);menuBinding=p.getString("menu","").orEmpty();backBinding=p.getString("back","").orEmpty()}
    fun save(ctx:Context,action:String,e:android.view.KeyEvent):Boolean{
        if(action !in setOf("menu","back")||e.keyCode in setOf(android.view.KeyEvent.KEYCODE_DPAD_UP,android.view.KeyEvent.KEYCODE_DPAD_DOWN,android.view.KeyEvent.KEYCODE_DPAD_LEFT,android.view.KeyEvent.KEYCODE_DPAD_RIGHT,android.view.KeyEvent.KEYCODE_DPAD_CENTER,android.view.KeyEvent.KEYCODE_ENTER,android.view.KeyEvent.KEYCODE_HOME,android.view.KeyEvent.KEYCODE_POWER,android.view.KeyEvent.KEYCODE_VOLUME_UP,android.view.KeyEvent.KEYCODE_VOLUME_DOWN))return false
        val value=signature(e);if(value==if(action=="menu")backBinding else menuBinding)return false
        ctx.getSharedPreferences("hayal_physical_keys",Context.MODE_PRIVATE).edit().putString(action,value).apply();load(ctx);return true
    }
    fun matches(action:String,event:android.view.KeyEvent):Boolean{val stored=if(action=="menu")menuBinding else backBinding;return stored.isNotBlank()&&stored==signature(event)}
    fun clear(ctx:Context){ctx.getSharedPreferences("hayal_physical_keys",Context.MODE_PRIVATE).edit().clear().apply();load(ctx)}
}
internal fun isHayalBackKey(e:android.view.KeyEvent):Boolean=e.keyCode in setOf(android.view.KeyEvent.KEYCODE_BACK,android.view.KeyEvent.KEYCODE_ESCAPE,android.view.KeyEvent.KEYCODE_BUTTON_B)||(e.keyCode==android.view.KeyEvent.KEYCODE_UNKNOWN&&e.scanCode==158)||HayalPhysicalKeys.matches("back",e)
internal fun isHayalMenuKey(event: android.view.KeyEvent): Boolean {
    val key=event.keyCode
    return HayalPhysicalKeys.matches("menu",event)||key==android.view.KeyEvent.KEYCODE_MENU || key==android.view.KeyEvent.KEYCODE_MEDIA_TOP_MENU || key==android.view.KeyEvent.KEYCODE_TV_CONTENTS_MENU || key==android.view.KeyEvent.KEYCODE_TV_MEDIA_CONTEXT_MENU ||
        ((key==android.view.KeyEvent.KEYCODE_UNKNOWN || (event.device?.vendorId==0x2717&&event.device?.productId==0x32b9)) && event.scanCode in setOf(127,139))
}

class MainActivity : ComponentActivity() {
    internal var launcherMenuHandler: ((android.view.KeyEvent) -> Boolean)? = null
    private val handledMenuKeys=mutableSetOf<Pair<Int,Int>>()
    private val menuPressLedger=PhysicalPressLedger()
    internal var keyDiagnosticsActive=false
    private val backKeysDown=mutableMapOf<Pair<Int,Int>,Long>()
    companion object {
        private var focusedActivity:java.lang.ref.WeakReference<MainActivity>?=null
        internal fun routeMenuFromAccessibility(event:android.view.KeyEvent):Boolean =
            focusedActivity?.get()?.takeIf{it.hasWindowFocus()}?.routeLauncherMenu(event)==true
    }
    private fun routeLauncherMenu(event:android.view.KeyEvent):Boolean{
        if(keyDiagnosticsActive || (!isHayalMenuKey(event)&&event.keyCode!=android.view.KeyEvent.KEYCODE_APP_SWITCH))return false
        val id=event.deviceId to event.keyCode
        val duplicate=menuPressLedger.wasHandled(event.deviceId,event.keyCode,event.scanCode,event.downTime)
        if(event.action==android.view.KeyEvent.ACTION_UP){
            if(!duplicate)return false
            handledMenuKeys.remove(id)
            return true
        }
        if(event.action!=android.view.KeyEvent.ACTION_DOWN)return false
        if(duplicate)return true
        if(event.repeatCount>0||event.isCanceled)return false
        if(launcherMenuHandler?.invoke(event)!=true)return false
        menuPressLedger.remember(event.deviceId,event.keyCode,event.scanCode,event.downTime)
        handledMenuKeys.add(id)
        return true
    }
    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        if(keyDiagnosticsActive)return super.dispatchKeyEvent(event)
        if(routeLauncherMenu(event))return true
        val menu=isHayalMenuKey(event)
        val backFallback=isHayalBackKey(event)&&event.keyCode!=android.view.KeyEvent.KEYCODE_BACK
        if(!keyDiagnosticsActive&&(event.keyCode==android.view.KeyEvent.KEYCODE_BACK||backFallback)){
            val key=event.deviceId to event.keyCode
            if(event.action==android.view.KeyEvent.ACTION_DOWN){
                if(event.repeatCount==0&&!event.isCanceled)backKeysDown[key]=event.downTime
                return true
            }
            if(event.action==android.view.KeyEvent.ACTION_UP){
                val started=backKeysDown.remove(key)
                if(started==event.downTime&&!event.isCanceled)onBackPressedDispatcher.onBackPressed()
                return true
            }
        }
        if((menu&&event.keyCode!=android.view.KeyEvent.KEYCODE_MENU)||backFallback){
            val normalized=android.view.KeyEvent(event.downTime,event.eventTime,event.action,if(backFallback)android.view.KeyEvent.KEYCODE_BACK else android.view.KeyEvent.KEYCODE_MENU,event.repeatCount,event.metaState,event.deviceId,event.scanCode,event.flags,event.source)
            return super.dispatchKeyEvent(normalized)
        }
        if(!keyDiagnosticsActive && event.action==android.view.KeyEvent.ACTION_DOWN && event.repeatCount==0){
            val dir = when(event.keyCode){
                android.view.KeyEvent.KEYCODE_DPAD_UP -> "Yukarı"
                android.view.KeyEvent.KEYCODE_DPAD_DOWN -> "Aşağı"
                android.view.KeyEvent.KEYCODE_DPAD_LEFT -> "Sol"
                android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> "Sağ"
                else -> null
            }
            HayalFocusHub.recordKeyEvent("Fiziksel", event.keyCode, dir)
        }
        return super.dispatchKeyEvent(event)
    }

    // Only the active HayTv page registers this listener. Other launcher pages retain Android input handling.
    internal var hayTvJoystickHandler: ((android.view.MotionEvent) -> Boolean)? = null
    internal var bookJoystickHandler: ((android.view.MotionEvent) -> Boolean)? = null

    private val remotePadHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val remotePadAxes = FloatArray(4)
    private val releaseLeftPad = Runnable { remotePadAxes[0] = 0f; remotePadAxes[1] = 0f; dispatchRemotePadAxes() }
    private val releaseRightPad = Runnable { remotePadAxes[2] = 0f; remotePadAxes[3] = 0f; dispatchRemotePadAxes() }

    private fun dispatchRemotePadAxes() {
        if (!hasWindowFocus()) return
        val properties = android.view.MotionEvent.PointerProperties().apply {
            id = 0
            toolType = android.view.MotionEvent.TOOL_TYPE_UNKNOWN
        }
        val coordinates = android.view.MotionEvent.PointerCoords().apply {
            x = remotePadAxes[0]
            y = remotePadAxes[1]
            setAxisValue(android.view.MotionEvent.AXIS_Z, remotePadAxes[2])
            setAxisValue(android.view.MotionEvent.AXIS_RZ, remotePadAxes[3])
        }
        val now = android.os.SystemClock.uptimeMillis()
        val event = android.view.MotionEvent.obtain(
            now, now, android.view.MotionEvent.ACTION_MOVE, 1, arrayOf(properties), arrayOf(coordinates),
            0, 0, 1f, 1f, 0, 0, android.view.InputDevice.SOURCE_JOYSTICK, 0
        )
        try { dispatchGenericMotionEvent(event) } finally { event.recycle() }
    }

    internal fun dispatchNativeRemoteGamepad(action: String) {
        if (!hasWindowFocus() || !HayTvPhoneRemote.isNativeGamepadAction(action)) return
        if (action.startsWith("axis_")) {
            val parts = action.split('_')
            val offset = if (parts[1] == "l") 0 else 2
            remotePadAxes[offset] = parts[2].toInt() / 100f
            remotePadAxes[offset + 1] = parts[3].toInt() / 100f
            val reset = if (offset == 0) releaseLeftPad else releaseRightPad
            remotePadHandler.removeCallbacks(reset)
            remotePadHandler.postDelayed(reset, 750L)
            dispatchRemotePadAxes()
            return
        }
        val keyCode = when (action) {
            "gamepad_a" -> android.view.KeyEvent.KEYCODE_BUTTON_A
            "gamepad_b" -> android.view.KeyEvent.KEYCODE_BUTTON_B
            "gamepad_x" -> android.view.KeyEvent.KEYCODE_BUTTON_X
            "gamepad_y" -> android.view.KeyEvent.KEYCODE_BUTTON_Y
            "gamepad_l1" -> android.view.KeyEvent.KEYCODE_BUTTON_L1
            "gamepad_r1" -> android.view.KeyEvent.KEYCODE_BUTTON_R1
            "gamepad_l2" -> android.view.KeyEvent.KEYCODE_BUTTON_L2
            "gamepad_r2" -> android.view.KeyEvent.KEYCODE_BUTTON_R2
            "gamepad_l3" -> android.view.KeyEvent.KEYCODE_BUTTON_THUMBL
            "gamepad_r3" -> android.view.KeyEvent.KEYCODE_BUTTON_THUMBR
            "gamepad_start" -> android.view.KeyEvent.KEYCODE_BUTTON_START
            "gamepad_select" -> android.view.KeyEvent.KEYCODE_BUTTON_SELECT
            "gamepad_up" -> android.view.KeyEvent.KEYCODE_DPAD_UP
            "gamepad_down" -> android.view.KeyEvent.KEYCODE_DPAD_DOWN
            "gamepad_left" -> android.view.KeyEvent.KEYCODE_DPAD_LEFT
            "gamepad_right" -> android.view.KeyEvent.KEYCODE_DPAD_RIGHT
            else -> return
        }
        val now = android.os.SystemClock.uptimeMillis()
        for (eventAction in listOf(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.ACTION_UP)) {
            dispatchKeyEvent(android.view.KeyEvent(now, now, eventAction, keyCode, 0, 0, 0, 0, 0, android.view.InputDevice.SOURCE_GAMEPAD))
        }
    }

    override fun dispatchGenericMotionEvent(event: android.view.MotionEvent): Boolean {
        if (event.actionMasked == android.view.MotionEvent.ACTION_MOVE &&
            (event.source and android.view.InputDevice.SOURCE_JOYSTICK) == android.view.InputDevice.SOURCE_JOYSTICK &&
            (bookJoystickHandler?.invoke(event) == true || hayTvJoystickHandler?.invoke(event) == true)) return true
        return super.dispatchGenericMotionEvent(event)
    }

    private val homeSignal = mutableIntStateOf(0)
    private val updateSignal = mutableIntStateOf(0)
    private val incomingMediaSignal = mutableIntStateOf(0)
    private val incomingMediaUrl = mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        HayalPhysicalKeys.load(this)
        runCatching { HayalDiagnostics.installCrashHandler(applicationContext) }
        val safeModeAtBoot = runCatching { HayalDiagnostics.isSafeModeActive(applicationContext) }.getOrDefault(false)
        val initialPerfPrefs = getSharedPreferences("hayalos_v2", Context.MODE_PRIVATE)
        val initialProfile = HayalPerformancePolicy.resolveProfile(
            lite = initialPerfPrefs.getBoolean("lite", false),
            glass = initialPerfPrefs.getInt("glass", 1),
            anim = initialPerfPrefs.getBoolean("anim", true),
            safeMode = safeModeAtBoot
        )
        val initialBudget = runCatching { HayalImageCache.apply(applicationContext, initialProfile, safeModeAtBoot) }
            .getOrElse { HayalPerformancePolicy.budgetFor(initialProfile, safeMode = safeModeAtBoot) }
        // Remove only the obsolete HayalOS DNS preference file. Android's own DNS setting belongs to the user.
        runCatching { deleteSharedPreferences("hayalos_network_privacy") }
        // Bazı TV üretici yazılımlarında alarm/servis API'leri beklenmeyen istisna döndürebilir.
        // Bu yardımcı servislerin hatası launcher'ın açılışını durdurmamalı.
        runCatching { PrayerReminderScheduler.scheduleNext(this) }
        runCatching { HayalUpdateManager.schedule(this) }
        // Güncelleme kontrolü ağ aç/kapa olaylarına bağlanmaz; kullanıcı isteği ve zamanlanmış kontrol kullanılır.
        lifecycleScope.launch(Dispatchers.IO) {
            if (!HayalBackgroundTasks.tryStart("content_refresh")) return@launch
            try {
                val lastContentCheck = RemoteContentUpdates.lastCheck(applicationContext)
                if (System.currentTimeMillis() - lastContentCheck >= initialBudget.contentRefreshIntervalMs) {
                    runCatching { RemoteContentUpdates.checkAndInstall(applicationContext) }
                }
            } catch (cancel: kotlinx.coroutines.CancellationException) {
                throw cancel
            } catch (_: Exception) {
                // Uzak içerik denetimi başarısız olsa da uygulama açılışı etkilenmez.
            } finally {
                HayalBackgroundTasks.finish("content_refresh")
            }
        }
        applyLauncherFullscreen()
        window.statusBarColor = android.graphics.Color.rgb(5, 6, 9)
        window.navigationBarColor = android.graphics.Color.rgb(5, 6, 9)
        handleIncomingMediaIntent(intent)
        setContent { HayalApp(homeSignal.intValue, updateSignal.intValue, incomingMediaSignal.intValue, incomingMediaUrl.value) }
        // İlk kurulum izinleri, otomatik sistem pencereleriyle kesilmez; açıklamalı sihirbazdan kullanıcı seçer.
    }

    override fun onDestroy() {
        // HayCast sunucusu ekran/ayar sayfasından ayrılırken kapanmamalı.
        // Bağlantı yalnızca HayCast merkezindeki "Bağlantıyı Kapat" veya QR yenileme ile sonlandırılır.
        super.onDestroy()
    }

    private fun applyLauncherFullscreen() {
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
        androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) { focusedActivity=java.lang.ref.WeakReference(this); applyLauncherFullscreen() }
        else { if(focusedActivity?.get()===this)focusedActivity=null;handledMenuKeys.clear();backKeysDown.clear();menuPressLedger.clear() }
    }

    override fun onResume() {
        super.onResume()
        applyLauncherFullscreen()
        // Android TV / Mi Box bazı üretici ROM'larında bildirim dinleyicisini uyku sonrası ayırabiliyor.
        runCatching { HayalNotificationListener.rebindIfAllowed(applicationContext) }
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN ||
            level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE) {
            HayalImageCache.clearMemory()
        }
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL) {
            AppCache.clear()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingMediaIntent(intent)
        if (intent.getBooleanExtra("open_update_center", false)) updateSignal.intValue++
        else if (intent.hasCategory(Intent.CATEGORY_HOME)) homeSignal.intValue++
    }

    private fun handleIncomingMediaIntent(source: Intent?) {
        if (source == null) return
        val extraStream = if (android.os.Build.VERSION.SDK_INT >= 33) {
            source.getParcelableExtra(Intent.EXTRA_STREAM, android.net.Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            source.getParcelableExtra(Intent.EXTRA_STREAM) as? android.net.Uri
        }
        val clipUri = runCatching {
            source.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
        }.getOrNull()
        val sharedUri = extraStream ?: source.data ?: clipUri
        fun validWebUrl(raw: String?): String? {
            val uri = raw?.let { runCatching { android.net.Uri.parse(it) }.getOrNull() } ?: return null
            return raw.takeIf { uri.scheme in setOf("http", "https") && !uri.host.isNullOrBlank() }
        }
        val sharedWebUrl = validWebUrl(source.dataString) ?: validWebUrl(sharedUri?.toString())
        val textWebUrl = source.getStringExtra(Intent.EXTRA_TEXT)?.let { sharedText ->
            Regex("""https?://[^\s<>"']+""", RegexOption.IGNORE_CASE)
                .find(sharedText)?.value?.trimEnd('.', ',', ')', ']', '}', '!', '?')
        }?.let(::validWebUrl)
        val acceptedContentUri = sharedUri?.takeIf { uri ->
            val hasReadGrant = source.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0
            val mime = (source.type ?: runCatching { contentResolver.getType(uri) }.getOrNull())
                .orEmpty().substringBefore(';').trim().lowercase()
            val isPlayableMime = mime.startsWith("video/") || mime.startsWith("audio/") ||
                mime in setOf(
                    "application/vnd.apple.mpegurl",
                    "application/x-mpegurl",
                    "application/dash+xml"
                )
            uri.scheme == "content" && hasReadGrant && (isPlayableMime || HayBookLibrary.isBookUri(this,uri))
        }
        if (acceptedContentUri != null &&
            source.flags and Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION != 0
        ) {
            runCatching {
                contentResolver.takePersistableUriPermission(
                    acceptedContentUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
        // If a sender includes both a file and descriptive text with a URL, prefer the file.
        val accepted = acceptedContentUri?.toString() ?: sharedWebUrl ?: textWebUrl ?: return
        incomingMediaUrl.value = accepted
        incomingMediaSignal.intValue++
    }
}

internal fun dispatchPhoneRemoteKey(context: Context, keyCode: Int) {
    var current: Context? = context
    while (current != null) {
        if (current is android.app.Activity) {
            val down=android.os.SystemClock.uptimeMillis()
            current.dispatchKeyEvent(android.view.KeyEvent(down,down,android.view.KeyEvent.ACTION_DOWN,keyCode,0,0,-1,0,0,android.view.InputDevice.SOURCE_KEYBOARD))
            current.dispatchKeyEvent(android.view.KeyEvent(down,android.os.SystemClock.uptimeMillis(),android.view.KeyEvent.ACTION_UP,keyCode,0,0,-1,0,0,android.view.InputDevice.SOURCE_KEYBOARD))
            return
        }
        current = (current as? android.content.ContextWrapper)?.baseContext
    }
}

@Composable
fun HayalApp(homeSignal: Int, updateSignal: Int, incomingMediaSignal: Int, incomingMediaUrl: String) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("hayalos_v2", Context.MODE_PRIVATE) }
    val settingsRepository = remember { HayalSettingsRepository(ctx) }
    val cfg = remember { Cfg(prefs, settingsRepository) }
    val store = remember { Store(prefs, ctx) }
    val advanced = remember { AdvancedPrefs.get(ctx) }
    val live = remember { Live() }
    // Tek zamanlayıcı sahibi: ekran değişse de çalışan launcher oturumu boyunca alarm sürer.
    val timerEnd = live.timerEnd
    LaunchedEffect(timerEnd) {
        if (timerEnd > 0L) {
            val remaining = timerEnd - System.currentTimeMillis()
            if (remaining > 0L) delay(remaining)
            if (live.timerEnd == timerEnd) {
                live.timerEnd = 0L
                runCatching {
                    val alarmTone = android.media.ToneGenerator(android.media.AudioManager.STREAM_ALARM, 100)
                    val toneStarted = alarmTone.startTone(android.media.ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 1_500)
                    if (toneStarted) {
                        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ alarmTone.release() }, 1_600L)
                    } else {
                        alarmTone.release()
                    }
                }
                android.widget.Toast.makeText(ctx, "Zamanlayıcı doldu", android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }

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
        val registered = runCatching {
            // Package change actions originate from Android's package manager.
            if (Build.VERSION.SDK_INT >= 33) {
                ctx.registerReceiver(receiver, f, Context.RECEIVER_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                ctx.registerReceiver(receiver, f)
            }
            true
        }.getOrDefault(false)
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
    // Her veri kaynağı kendi yenileme döngüsünde çalışır; bir RSS hatası diğer akışı durdurmaz.
    LaunchedEffect(feedRepository, cfg.feedRefreshMinutes.intValue, cfg.moduleNews.value) {
        delay(1800)
        while (cfg.moduleNews.value) {
            try {
                live.newsFeed = withContext(Dispatchers.IO) { feedRepository.news(cfg.feedRefreshMinutes.intValue) }
            } catch (cancel: kotlinx.coroutines.CancellationException) {
                throw cancel
            } catch (_: Exception) {
                live.newsFeed = live.newsFeed.copy(error = "Haber kaynağına erişilemedi; yeniden denenecek.")
            }
            delay(cfg.feedRefreshMinutes.intValue.coerceIn(5, 60) * 60_000L)
        }
    }
    LaunchedEffect(feedRepository, cfg.feedRefreshMinutes.intValue, cfg.moduleSports.value) {
        delay(1800)
        while (cfg.moduleSports.value) {
            try {
                live.sportsFeed = withContext(Dispatchers.IO) { feedRepository.sports(cfg.feedRefreshMinutes.intValue) }
            } catch (cancel: kotlinx.coroutines.CancellationException) {
                throw cancel
            } catch (_: Exception) {
                live.sportsFeed = live.sportsFeed.copy(error = "Spor kaynağına erişilemedi; yeniden denenecek.")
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
                    live.exchangeFeed = live.exchangeFeed.copy(error = "Döviz verisi alınamadı; yeniden denenecek.")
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
                live.notifCount = HayalNotificationListener.unreadCount()
                if (!HayalNotificationListener.connected) HayalNotificationListener.rebindIfAllowed(ctx)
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

    // İlk açılışta izin merkezini göster; özel erişimler Android'in kendi onay ekranlarından açılır.
    val permissionOnboardingPrefs = remember(ctx) {
        ctx.getSharedPreferences("hayalos_permission_onboarding", Context.MODE_PRIVATE)
    }
    val needsInitialSetup = remember {
        !isHayalSetupComplete(permissionOnboardingPrefs)
    }
    var setupReturnPage by remember { mutableStateOf(if (needsInitialSetup) "home" else "settings") }
    var permissionReturnPage by remember { mutableStateOf("settings") }
    // İlk kurulum ve normal izin merkezi ayrı sayfalardır.
    var page by remember { mutableStateOf(if (needsInitialSetup) "setup" else "home") }
    var pendingSharedMedia by remember { mutableStateOf("") }
    var pendingBookUri by remember { mutableStateOf("") }
    var pendingCastConfirmation by remember { mutableStateOf("") }
    var showBootAnimation by remember { mutableStateOf(false) }
    var showSafeModeDialog by remember { mutableStateOf(HayalDiagnostics.isSafeModeActive(ctx)) }
    val safeModeActive = remember(showSafeModeDialog) { HayalDiagnostics.isSafeModeActive(ctx) }
    LaunchedEffect(cfg.lite.value, cfg.glass.intValue, cfg.anim.value, safeModeActive) {
        val profile = HayalPerformancePolicy.resolveProfile(cfg.lite.value, cfg.glass.intValue, cfg.anim.value, safeModeActive)
        HayalImageCache.apply(ctx, profile, safeModeActive)
    }
    var perfReturnPage by remember { mutableStateOf("settings") }
    var recentReturnPage by remember { mutableStateOf("home") }
    var settingsSubpageReturnPage by remember { mutableStateOf("home") }
    var appsTab by remember { mutableStateOf("Tümü") }
    var sheet by remember { mutableStateOf<TvApp?>(null) }
    var appearanceTarget by remember { mutableStateOf<TvApp?>(null) }
    var renaming by remember { mutableStateOf<TvApp?>(null) }
    var quick by remember { mutableStateOf(false) }
    var noteEdit by remember { mutableStateOf(false) }
    val remoteScope = rememberCoroutineScope()
    var pendingRemoteShorts by remember { mutableStateOf<Map<Int, Job>>(emptyMap()) }
    var lastRemoteTapAtByKey by remember { mutableStateOf<Map<Int, Long>>(emptyMap()) }
    var remoteTapCounts by remember { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    var remoteKeysDown by remember { mutableStateOf(setOf<Int>()) }
    var consumedRemoteComboKeys by remember { mutableStateOf(setOf<Int>()) }
    var lastMenuTapAt by remember { mutableLongStateOf(0L) }
    var lastMenuSource by remember { mutableStateOf("") }
    fun clearMenuSequence() { lastMenuTapAt=0L; lastMenuSource="" }
    fun handleLauncherMenu(appSwitch:Boolean, source:String, now:Long) {
        HayalFocusHub.markUserNavigation()
        when {
            renaming!=null -> { renaming=null;clearMenuSequence() }
            appearanceTarget!=null -> { appearanceTarget=null;clearMenuSequence() }
            noteEdit -> { noteEdit=false;clearMenuSequence() }
            quick -> { quick=false;clearMenuSequence() }
            sheet!=null -> { sheet=null;clearMenuSequence() }
            else -> when(launcherMenuDestination(page,now,lastMenuTapAt,lastMenuSource==source,advanced.remoteMenuDoublePressMs(),appSwitch)){
                LauncherMenuDestination.APPS -> { appsTab="Tümü";page="apps";lastMenuTapAt=now;lastMenuSource=source }
                LauncherMenuDestination.HOME -> { page="home";clearMenuSequence() }
                LauncherMenuDestination.RECENT -> { if(page!="recent"){recentReturnPage=if(page=="apps"&&!appSwitch)"home" else page;page="recent"};clearMenuSequence() }
                LauncherMenuDestination.RETURN -> {page=recentReturnPage;clearMenuSequence()}
            }
        }
    }


    LaunchedEffect(page, cfg.moduleMedia.value, cfg.wMedia.value, cfg.wContinue.value, advanced.profile,HayalSections.enabled(ctx,"player")) {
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
        while (HayalSections.enabled(ctx,"player")&&cfg.moduleMedia.value && (cfg.wMedia.value || cfg.wContinue.value || page == "nowplaying")) {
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
        if (advanced.bootAnimation && !safeModeActive) {
            showBootAnimation = true
            delay(1850L)
            showBootAnimation = false
        }
        // Çökmeden 30 sn çalışan normal açılışlarda eski zaman damgalarını temizle (ayarları silmez).
        if (!safeModeActive) {
            delay(30_000L)
            HayalDiagnostics.markCleanStart(ctx)
        }
    }
    LaunchedEffect(page) {
        HayalFocusHub.markUserNavigation()
        if(page!="apps")clearMenuSequence()
        // Ekran değiştiğinde yarım kalan çoklu basış zamanlayıcılarını ve tuş durumlarını sıfırla.
        pendingRemoteShorts.values.forEach { it.cancel() }
        pendingRemoteShorts = emptyMap()
        lastRemoteTapAtByKey = emptyMap()
        remoteTapCounts = emptyMap()
        remoteKeysDown = emptySet()
        consumedRemoteComboKeys = emptySet()
    }
    LaunchedEffect(homeSignal) { if (homeSignal > 0) { page = "home"; sheet = null; renaming = null } }
    LaunchedEffect(Unit) {
        var lastConsentPhone = ""
        var lastConsentAt = 0L
        HayTvPhoneRemote.relaySignals.collect { event ->
            if(!HayalSections.enabled(ctx,"cast"))return@collect
            val signal = event.optJSONObject("signal") ?: return@collect
            val phoneHash = event.optString("phoneHash")
            if (!phoneHash.matches(Regex("[a-f0-9]{64}"))) return@collect
            if (HayCastPhoneShareActivity.isActiveFor(phoneHash)) {
                HayCastPhoneShareActivity.deliverSignal(event)
                return@collect
            }
            if (event.optString("kind") == "offer" && signal.optString("type") == "offer") {
                if (HayCastWebRtcCaptureService.isStreaming(ctx) || HayCastPhoneShareActivity.isActive()) {
                    HayCastRelayClient.sendWebRtcSignal(phoneHash, "ice", org.json.JSONObject().put("type", "stream_busy"))
                } else {
                    runCatching { HayCastPhoneShareActivity.open(ctx, phoneHash, signal) }
                        .onFailure { HayCastRelayClient.sendWebRtcSignal(phoneHash, "ice", org.json.JSONObject().put("type", "permission_prompt_unavailable")) }
                }
                return@collect
            }
            if (event.optString("kind") != "ice" || signal.optString("type") != "viewer_ready") return@collect
            if (HayCastWebRtcCaptureService.isStreaming(ctx)) {
                val active = HayCastWebRtcCaptureService.activePhoneHash(ctx)
                if (active == phoneHash) return@collect
                HayCastRelayClient.sendWebRtcSignal(phoneHash, "ice", org.json.JSONObject().put("type", "stream_busy"))
                return@collect
            }
            val now = System.currentTimeMillis()
            if (lastConsentPhone == phoneHash && now - lastConsentAt < 8000L) return@collect
            lastConsentPhone = phoneHash
            lastConsentAt = now
            runCatching {
                HayCastCapturePermissionActivity.requestLiveStreamConsent(ctx, phoneHash)
            }.onFailure {
                HayCastRelayClient.sendWebRtcSignal(phoneHash, "ice", org.json.JSONObject().put("type", "permission_prompt_unavailable"))
                Toast.makeText(ctx, "Canlı ekran aktarımı için TV'de ekran izni penceresi açılamadı.", Toast.LENGTH_LONG).show()
            }
        }
    }
    var pendingHayCastActions by remember { mutableStateOf<List<String>>(emptyList()) }
    fun enqueueHayCastPlayerAction(action: String) {
        if (pendingHayCastActions.size >= 16) {
            Toast.makeText(ctx, "HayCast komut kuyruğu dolu; tekrar dene.", Toast.LENGTH_SHORT).show()
            return
        }
        pendingHayCastActions = pendingHayCastActions + action
    }
    LaunchedEffect(page) {
        if (page != "haytv") {
            pendingHayCastActions = emptyList()
            return@LaunchedEffect
        }
        while (true) {
            val pending = androidx.compose.runtime.snapshotFlow { pendingHayCastActions.firstOrNull() }
                .first { it != null } ?: continue
            var delivered = false
            for (attempt in 0 until 20) {
                if (HayTvPhoneRemote.forwardPlayerCommand(pending)) {
                    delivered = true
                    break
                }
                delay(75)
            }
            pendingHayCastActions = pendingHayCastActions.drop(1)
            if (!delivered) Toast.makeText(ctx, "HayTv henüz hazır değil. Komutu yeniden gönder.", Toast.LENGTH_SHORT).show()
        }
    }
    LaunchedEffect(Unit) {
        HayTvPhoneRemote.commands.collect { action ->
            if(!HayalSections.enabled(ctx,"cast"))return@collect
            if(action !in setOf("menu","back") && isDiscreteDeduplicatedAction(action) && !HayalFocusHub.shouldAcceptKey("cast:$action", 75L))return@collect
            HayalFocusHub.recordKeyEvent("HayCast", 0, action)
            val externalNavigation = action in setOf("up", "down", "left", "right", "ok", "select", "a", "back", "b") &&
                HayalRemoteAccessibilityService.connected &&
                HayalRemoteAccessibilityService.foregroundPackageName.isNotBlank() &&
                HayalRemoteAccessibilityService.foregroundPackageName != ctx.packageName
            if (HayTvPhoneRemote.isNativeGamepadAction(action)) {
                var owner: Context? = ctx
                while (owner != null && owner !is MainActivity) owner = (owner as? android.content.ContextWrapper)?.baseContext
                (owner as? MainActivity)?.dispatchNativeRemoteGamepad(action)
            } else if (externalNavigation) {
                ctx.sendBroadcast(
                    Intent(HayalRemoteAccessibilityService.ACTION_REMOTE_KEY)
                        .setPackage(ctx.packageName)
                        .putExtra(HayalRemoteAccessibilityService.EXTRA_REMOTE_KEY, action)
                )
            } else if (action == "recent") {
                if (HayalRemoteAccessibilityService.connected) {
                    ctx.sendBroadcast(
                        Intent(HayalRemoteAccessibilityService.ACTION_OPEN_RECENTS).setPackage(ctx.packageName)
                    )
                } else { recentReturnPage = "home"; page = "recent" }
            } else if (action == "device_home") {
                if (HayalRemoteAccessibilityService.connected) {
                    ctx.sendBroadcast(
                        Intent(HayalRemoteAccessibilityService.ACTION_DEVICE_HOME).setPackage(ctx.packageName)
                    )
                } else {
                    Toast.makeText(ctx, "Cihaz ana ekranı için HayalOS Erişilebilirlik hizmetini TV ayarlarından etkinleştir.", Toast.LENGTH_LONG).show()
                }
            } else if (action in setOf("open_haytv", "open_hayapps", "open_haygame", "open_hayfeed")) {
                when (action) {
                    "open_haytv" -> page = "haytv"
                    "open_hayapps" -> { appsTab = "Tümü"; page = "apps" }
                    "open_haygame" -> { appsTab = "Oyun"; page = "apps" }
                    "open_hayfeed" -> page = "hayfeed"
                }
                sheet = null; renaming = null; quick = false
            } else if (action == "home" || action == "exit") {
                pendingSharedMedia = ""; page = "home"; sheet = null; renaming = null; quick = false
            } else if (action == "apps") {
                pendingSharedMedia = ""; appsTab = "Tümü"; page = "apps"; sheet = null; renaming = null; quick = false
            } else if (action == "quick_settings") {
                quick = true
            } else if (action == "vol_up" || action == "vol_down") {
                (ctx.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager)?.adjustStreamVolume(
                    android.media.AudioManager.STREAM_MUSIC,
                    if (action == "vol_up") android.media.AudioManager.ADJUST_RAISE else android.media.AudioManager.ADJUST_LOWER, 0
                )
            } else if (page == "haytv") {
                if (action != "open_haytv") enqueueHayCastPlayerAction(action)
            } else {
                when (action) {
                    "home" -> { page = "home"; sheet = null; renaming = null; quick = false }
                    "open_haytv", "color_red" -> { page = "haytv"; sheet = null; renaming = null; quick = false }
                    "sources", "epg", "tools", "library" -> {
                        if(page in setOf("hayfeed","haylife","haybook") && action in setOf("tools","library")) dispatchPhoneRemoteKey(ctx,android.view.KeyEvent.KEYCODE_MENU)
                        else { enqueueHayCastPlayerAction(action); page = "haytv"; sheet = null; renaming = null; quick = false }
                    }
                    "exit" -> { page = "home"; sheet = null; renaming = null; quick = false }
                    "color_green" -> { appsTab = "Tümü"; page = "apps"; sheet = null; renaming = null; quick = false }
                    "color_yellow" -> { page = "search"; quick = false }
                    "color_blue" -> { page = "settings"; quick = false }
                    "apps" -> { appsTab = "Tümü"; page = "apps"; sheet = null; renaming = null; quick = false }
                    "settings" -> { page = "settings"; quick = false }
                    "search" -> { page = "search"; quick = false }
                    "back", "b" -> dispatchPhoneRemoteKey(ctx, android.view.KeyEvent.KEYCODE_BACK)
                    "menu", "start" -> handleLauncherMenu(false,"HayCast",SystemClock.uptimeMillis())
                    "quick_settings" -> quick = true
                    "up" -> dispatchPhoneRemoteKey(ctx, android.view.KeyEvent.KEYCODE_DPAD_UP)
                    "down" -> dispatchPhoneRemoteKey(ctx, android.view.KeyEvent.KEYCODE_DPAD_DOWN)
                    "left" -> dispatchPhoneRemoteKey(ctx, android.view.KeyEvent.KEYCODE_DPAD_LEFT)
                    "right" -> dispatchPhoneRemoteKey(ctx, android.view.KeyEvent.KEYCODE_DPAD_RIGHT)
                    "ok", "select", "a" -> dispatchPhoneRemoteKey(ctx, android.view.KeyEvent.KEYCODE_DPAD_CENTER)
                    "vol_up" -> (ctx.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager)?.adjustStreamVolume(android.media.AudioManager.STREAM_MUSIC, android.media.AudioManager.ADJUST_RAISE, 0)
                    "vol_down" -> (ctx.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager)?.adjustStreamVolume(android.media.AudioManager.STREAM_MUSIC, android.media.AudioManager.ADJUST_LOWER, 0)
                    "mute" -> (ctx.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager)?.adjustStreamVolume(android.media.AudioManager.STREAM_MUSIC, android.media.AudioManager.ADJUST_TOGGLE_MUTE, 0)
                    "x", "y" -> dispatchPhoneRemoteKey(ctx, if (action == "x") android.view.KeyEvent.KEYCODE_BUTTON_X else android.view.KeyEvent.KEYCODE_BUTTON_Y)
                    "open_haybook" -> { page = "haybook"; sheet = null; renaming = null; quick = false }
                    "book_read", "book_pause", "book_scroll_up", "book_scroll_down", "book_a", "book_b", "book_c", "book_d", "book_e", "book_next", "book_previous", "book_library" -> {
                        if(page in setOf("haybook","hayfeed","haylife")){
                            val keys=listOf("book_read","book_pause","book_scroll_up","book_scroll_down","book_a","book_b","book_c","book_d","book_e","book_next","book_previous","book_library")
                            dispatchPhoneRemoteKey(ctx,android.view.KeyEvent.KEYCODE_F1+keys.indexOf(action))
                        }else Toast.makeText(ctx,"Önce HayBook'u aç.",Toast.LENGTH_SHORT).show()
                    }
                    "page_next", "page_prev" -> if(page in setOf("haybook","hayfeed","haylife")) dispatchPhoneRemoteKey(ctx,if(action=="page_next")android.view.KeyEvent.KEYCODE_PAGE_DOWN else android.view.KeyEvent.KEYCODE_PAGE_UP) else if(page=="haytv")enqueueHayCastPlayerAction(action)
                    "play_pause", "stop", "seek_back", "seek_forward", "prev", "next", "item_prev", "item_next" -> {
                        val code = when (action) {
                            "play_pause" -> android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
                            "stop" -> android.view.KeyEvent.KEYCODE_MEDIA_STOP
                            "seek_back" -> android.view.KeyEvent.KEYCODE_MEDIA_REWIND
                            "seek_forward" -> android.view.KeyEvent.KEYCODE_MEDIA_FAST_FORWARD
                            "prev", "item_prev" -> android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS
                            else -> android.view.KeyEvent.KEYCODE_MEDIA_NEXT
                        }
                        if (page in setOf("hayfeed","haylife","haybook")) {
                            dispatchPhoneRemoteKey(ctx,code)
                            return@collect
                        }
                        val audio = ctx.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
                        audio?.dispatchMediaKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, code))
                        audio?.dispatchMediaKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, code))
                    }
                    else -> when {
                        action.startsWith("digit_") -> action.lastOrNull()?.digitToIntOrNull()?.let { dispatchPhoneRemoteKey(ctx, android.view.KeyEvent.KEYCODE_0 + it) }
                        HayTvPhoneRemote.isPlayerRemoteAction(action) -> { enqueueHayCastPlayerAction(action); page = "haytv"; sheet = null; renaming = null; quick = false }
                        else -> Toast.makeText(ctx, "Bu komut bu ekranda desteklenmiyor.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }
    LaunchedEffect(Unit) {
        HayTvPhoneRemote.appLaunchRequests.collect { packageName ->
            val launchIntent = runCatching { ctx.packageManager.getLeanbackLaunchIntentForPackage(packageName) ?: ctx.packageManager.getLaunchIntentForPackage(packageName) }.getOrNull()
            if (launchIntent == null) {
                Toast.makeText(ctx, "Bu uygulama artık başlatılamıyor.", Toast.LENGTH_SHORT).show()
            } else {
                runCatching {
                    ctx.startActivity(launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }.onFailure {
                    Toast.makeText(ctx, "Uygulama açılamadı: ${it.message ?: packageName}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    LaunchedEffect(Unit) {
        HayTvPhoneRemote.textRequests.collect { remoteText ->
            if (HayalRemoteAccessibilityService.connected) {
                ctx.sendBroadcast(
                    Intent(HayalRemoteAccessibilityService.ACTION_INSERT_TEXT)
                        .setPackage(ctx.packageName)
                        .putExtra(HayalRemoteAccessibilityService.EXTRA_TEXT, remoteText)
                )
            } else {
                Toast.makeText(ctx, "Telefondan metin yazmak için HayalOS Erişilebilirlik hizmetini etkinleştir.", Toast.LENGTH_LONG).show()
                page = "permissions"
            }
        }
    }
    LaunchedEffect(Unit) {
        HayTvPhoneRemote.castRequests.collect { sharedUrl ->
            if (pendingCastConfirmation.isNotBlank()) {
                Toast.makeText(ctx, "Önce TV'deki bekleyen HayCast isteğini yanıtlayın.", Toast.LENGTH_LONG).show()
                return@collect
            }
            // Web sayfasından yalnızca açıkça sunulan HTML5 medya adreslerini çöz.
            // DRM lisanslarını, uygulama içi özel API'leri veya korumalı oynatıcıları aşmaya çalışma.
            val mediaUrl = withContext(kotlinx.coroutines.Dispatchers.IO) {
                HayCastMediaResolver.resolve(sharedUrl)
            }
            if (mediaUrl != null) {
                pendingCastConfirmation = mediaUrl
            } else {
                android.widget.Toast.makeText(
                    ctx,
                    "Bu sayfada doğrudan oynatılabilir medya bulunamadı. DRM veya kapalı uygulama içerikleri desteklenmeyebilir.",
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
        }
    }
    LaunchedEffect(Unit) {
        HayTvPhoneRemote.contentRequests.collect { key ->
            val sourceId = key.substringBefore("|")
            val itemId = key.substringAfter("|", "")
            if (sourceId.isBlank() || itemId.isBlank()) return@collect
            // Player zaten açıksa kendi isteği dinler; kapalıysa güvenli metadata
            // deposuna bırakıp Player sayfasını aç. Yayın URL'si burada saklanmaz.
            if (page != "haytv") {
                IptvHomeContentRepository.requestOpen(ctx, sourceId, itemId)
                pendingSharedMedia = ""
                page = "haytv"
            }
        }
    }
    LaunchedEffect(incomingMediaSignal) {
        if (incomingMediaSignal > 0 && (incomingMediaUrl.startsWith("http://", ignoreCase = true) || incomingMediaUrl.startsWith("https://", ignoreCase = true) || incomingMediaUrl.startsWith("content://", ignoreCase = true))) {
            if (incomingMediaUrl.startsWith("content://") && HayBookLibrary.isBookUri(ctx,android.net.Uri.parse(incomingMediaUrl))) { pendingBookUri=incomingMediaUrl;page="haybook" } else { pendingSharedMedia = incomingMediaUrl;page="haytv" }
        }
    }
    LaunchedEffect(updateSignal) { if (updateSignal > 0) { settingsSubpageReturnPage = page; page = "update"; sheet = null; renaming = null } }
    BackHandler(enabled = true) {
        clearMenuSequence()
        HayalFocusHub.markUserNavigation()
        when {
            // Kapatma sırası, aşağıdaki çizim sırasıyla aynı olmalı:
            // yeniden adlandırma > not düzenleme > hızlı ayarlar > uygulama menüsü.
            renaming != null -> renaming = null
            appearanceTarget != null -> appearanceTarget = null
            noteEdit -> noteEdit = false
            quick -> quick = false
            sheet != null -> sheet = null
            page == "perf" -> page = perfReturnPage
            page == "recent" -> page = recentReturnPage
            page == "permissions" -> page = permissionReturnPage
            page == "setup" -> page = setupReturnPage
            isSettingsSubpage(page) -> page = settingsSubpageReturnPage
            page == "settings" -> page = "home"
            page != "home" -> page = "home"
        }
    }

    val pageEnabled=HayalSections.pageEnabled(ctx,page)
    LaunchedEffect(page,pageEnabled){
        if(!pageEnabled){pendingSharedMedia="";pendingBookUri="";page="home";Toast.makeText(ctx,"Bu bölüm kapalı. Ayarlar > Modüler özellik yönetimi ile açabilirsin.",Toast.LENGTH_SHORT).show()}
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
        { p ->
            if (!HayalSections.pageEnabled(ctx,p)) {Toast.makeText(ctx,"Bu bölüm kapalı. Ayarlardan etkinleştir.",Toast.LENGTH_SHORT).show()}
            else {
            if (p == "perf") perfReturnPage = page
            if (p == "recent") recentReturnPage = page
            if (isSettingsSubpage(p)) settingsSubpageReturnPage = page
            if (p == "permissions") permissionReturnPage = page
            if (p == "setup" && page != "setup") {
                setupReturnPage = page
                pageStateHolder.removeState("setup")
            }
            page = when (p) { "store", "haylife" -> "hayfeed"; "games" -> "haycast"; else -> p }
            }
        }, { tab -> appsTab = tab; page = "apps" }, { action -> openSys(ctx, action) },
        { quick = true }, { noteEdit = true },
        { AppCache.clear(); tick++ }
    )

    val dispatchRemoteAction: (String) -> Unit = { chosen ->
        if (chosen != "none") performRemoteAction(
            chosen,
            { page = it },
            { tab -> appsTab = tab; page = "apps" },
            { pkg ->
                if (!advanced.canLaunch(pkg)) {
                    Toast.makeText(ctx, "Bu uygulama mevcut profilde engellenmiş.", Toast.LENGTH_SHORT).show()
                } else {
                    val pm = ctx.packageManager
                    val launchIntent = runCatching { pm.getLeanbackLaunchIntentForPackage(pkg) }.getOrNull()
                        ?: runCatching { pm.getLaunchIntentForPackage(pkg) }.getOrNull()
                    if (launchIntent != null) runCatching {
                        ctx.startActivity(launchIntent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                    }.onFailure {
                        Toast.makeText(ctx, "Uygulama açılamadı: $pkg", Toast.LENGTH_SHORT).show()
                    } else Toast.makeText(ctx, "Uygulama bu cihazda bulunamadı: $pkg", Toast.LENGTH_SHORT).show()
                }
            },
            { operation ->
                if (page == "haytv" && operation in setOf(
                    "volume_up", "volume_down", "mute", "media_toggle", "media_play",
                    "media_pause", "media_stop", "media_rewind", "media_fast_forward",
                    "media_next", "media_previous"
                )) {
                    HayTvRemoteActionBus.dispatch(operation)
                } else when (operation) {
                    "volume_up" -> (ctx.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager).adjustStreamVolume(android.media.AudioManager.STREAM_MUSIC, android.media.AudioManager.ADJUST_RAISE, 0)
                    "volume_down" -> (ctx.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager).adjustStreamVolume(android.media.AudioManager.STREAM_MUSIC, android.media.AudioManager.ADJUST_LOWER, 0)
                    "mute" -> (ctx.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager).adjustStreamVolume(android.media.AudioManager.STREAM_MUSIC, android.media.AudioManager.ADJUST_TOGGLE_MUTE, 0)
                    "media_toggle" -> runCatching {
                        val controller = ui.live.media?.controller ?: return@runCatching
                        val state = controller.playbackState?.state
                        if (state == 3 || state == 6) controller.transportControls?.pause()
                        else controller.transportControls?.play()
                    }
                    "media_play" -> runCatching { ui.live.media?.controller?.transportControls?.play() }
                    "media_pause" -> runCatching { ui.live.media?.controller?.transportControls?.pause() }
                    "media_stop" -> runCatching { ui.live.media?.controller?.transportControls?.stop() }
                    "media_rewind" -> runCatching { ui.live.media?.controller?.transportControls?.rewind() }
                    "media_fast_forward" -> runCatching { ui.live.media?.controller?.transportControls?.fastForward() }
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
                                recentReturnPage = "home"
                                page = "recent"
                                Toast.makeText(ctx, "Sistem uygulama değiştiricisi açılamadı.", Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            recentReturnPage = "home"
                            page = "recent"
                            Toast.makeText(ctx, "Gerçek açık pencere görünümü için İzinler > Erişilebilirlik bölümünden HayalOS Sistem Uygulama Değiştirici'ni etkinleştir.", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
        )
    }


    // Activity-level routing still works when no Compose child currently holds focus.
    val menuActivity = remember(ctx) {
        var owner: Context? = ctx
        while(owner != null && owner !is MainActivity) owner=(owner as? android.content.ContextWrapper)?.baseContext
        owner as? MainActivity
    }
    val menuHandler = rememberUpdatedState<(android.view.KeyEvent)->Boolean>({ event ->
        val appSwitch=event.keyCode==android.view.KeyEvent.KEYCODE_APP_SWITCH
        if(page=="keytest" || (page=="haytv"&&HayTvRemoteActionBus.capturingKey)) false
        else {
            if(event.action==android.view.KeyEvent.ACTION_DOWN && event.repeatCount==0 && !event.isCanceled){
                handleLauncherMenu(appSwitch,"physical:${event.deviceId}:${event.keyCode}:${event.scanCode}",event.eventTime)
            }
            true
        }
    })
    LaunchedEffect(page,menuActivity){menuActivity?.keyDiagnosticsActive=page=="keytest"}
    DisposableEffect(menuActivity){
        menuActivity?.launcherMenuHandler={event->menuHandler.value(event)}
        onDispose{menuActivity?.launcherMenuHandler=null;menuActivity?.keyDiagnosticsActive=false}
    }
    val dens = LocalDensity.current
    val densityFactors = floatArrayOf(0.92f, 1f, 1.08f)
    val density = Density(
        dens.density * densityFactors[cfg.interfaceScale.intValue.coerceIn(0, 2)],
        dens.fontScale * if (cfg.bigText.value) 1.2f else 1f
    )
    val displayScale = remember(ctx) {
        val dm = ctx.resources.displayMetrics
        val fam = detectDeviceFamily(ctx)
        val isTv = ctx.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_LEANBACK) ||
            fam.contains("TV", ignoreCase = true) || fam.contains("Mi Box", ignoreCase = true)
        DisplayScalePolicy.resolve(dm.widthPixels, dm.heightPixels, isTv)
    }
    val glass = floatArrayOf(0.6f, 1f, 1.35f)[cfg.glass.intValue.coerceIn(0, 2)]
    val grow = floatArrayOf(1.03f, 1.06f, 1.10f)[cfg.focusGrow.intValue.coerceIn(0, 2)]
    val localNavigationPage = page in setOf("settings","theme_settings","modules","home", "apps", "recent", "haytv", "hayfeed", "haylife", "haybook", "keytest", "advanced", "advanced_remote", "advanced_security")
    val remoteLongOnlyKeys = if (localNavigationPage) emptySet()
        else advanced.mappedRemoteKeyCodes().filter { code ->
            (isRemoteConfirmKey(code) && advanced.remoteAction(code, true) != "none") || (advanced.remoteAction(code, false) == "none" &&
                advanced.remoteAction(code, true) != "none" &&
                advanced.remoteDoubleAction(code) == "none" &&
                advanced.remoteTripleAction(code) == "none" &&
                advanced.remoteCombos().none { it.first == code || it.second == code })
        }.toSet()

    CompositionLocalProvider(
        LocalDensity provides density, LocalTheme provides theme, LocalHues provides theme.hues,
        LocalGlass provides glass, LocalFocusGrow provides grow,
        LocalDisplayScale provides displayScale,
        LocalFocusSection provides page,
        LocalRemoteLongPressKeys provides remoteLongOnlyKeys,
        LocalBrandName provides cfg.brandName.value, LocalBrandMark provides cfg.brandMark.value,
        LocalBrandTagline provides cfg.brandTagline.value, LocalUiCtx provides ui
    ) {
        ArtMaterialScope(theme, video = page == "haytv") {
        val focusManager = LocalFocusManager.current
        val television = (LocalConfiguration.current.uiMode and android.content.res.Configuration.UI_MODE_TYPE_MASK) == android.content.res.Configuration.UI_MODE_TYPE_TELEVISION || ctx.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_LEANBACK)
        val windowFocused = LocalWindowInfo.current.isWindowFocused
        LaunchedEffect(windowFocused) {
            if(!windowFocused){
                clearMenuSequence()
                pendingRemoteShorts.values.forEach { it.cancel() }
                pendingRemoteShorts=emptyMap();lastRemoteTapAtByKey=emptyMap();remoteTapCounts=emptyMap()
                remoteKeysDown=emptySet();consumedRemoteComboKeys=emptySet()
                HayalFocusHub.markUserNavigation()
            }
        }
        var pageHasFocus by remember(page) { mutableStateOf(false) }
        val overlayOpen = sheet != null || appearanceTarget != null || renaming != null || quick || noteEdit || pendingCastConfirmation.isNotBlank() || showBootAnimation
        // Recover once on screen/window entry, never steal focus during a directional transition.
        LaunchedEffect(page, windowFocused, overlayOpen, television) {
            if (television && windowFocused && !overlayOpen) {
                withFrameNanos {}
                if (!pageHasFocus) runCatching { focusManager.moveFocus(FocusDirection.Next) }
            }
        }
        Box(
            Modifier.fillMaxSize().onPreviewKeyEvent { e ->
                val native = e.nativeKeyEvent
                val isPhysicalMenuKey = isHayalMenuKey(native) || e.key == Key.Menu
                val isPhysicalAppSwitchKey = native.keyCode == android.view.KeyEvent.KEYCODE_APP_SWITCH
                if (e.type == KeyEventType.KeyDown && native.repeatCount == 0 && page != "keytest" &&
                    (isPhysicalMenuKey || isPhysicalAppSwitchKey)) {
                    // One policy for Activity, accessibility and Compose fallback.
                    menuHandler.value(native)
                // Kumanda ayarları ve tuş test ekranında tuşlar ekrana ulaşmalı;
                // aksi halde atanmış OK/Enter tuşları ayarları seçmeyi ve testi engeller.
                } else if (page in setOf("hayfeed","haylife","haybook") && (native.keyCode in android.view.KeyEvent.KEYCODE_F1..android.view.KeyEvent.KEYCODE_F12 || native.keyCode == android.view.KeyEvent.KEYCODE_VOICE_ASSIST)) {
                    false
                } else if (page in setOf("hayfeed","haylife","haybook") && native.keyCode in setOf(android.view.KeyEvent.KEYCODE_PAGE_UP,android.view.KeyEvent.KEYCODE_PAGE_DOWN,android.view.KeyEvent.KEYCODE_BUTTON_L1,android.view.KeyEvent.KEYCODE_BUTTON_R1,android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS,android.view.KeyEvent.KEYCODE_MEDIA_NEXT,android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,android.view.KeyEvent.KEYCODE_MEDIA_STOP,android.view.KeyEvent.KEYCODE_MEDIA_REWIND,android.view.KeyEvent.KEYCODE_MEDIA_FAST_FORWARD,android.view.KeyEvent.KEYCODE_MENU)) {
                    false // HayBook owns reader and media keys; global mappings must not intercept them.
                } else if (page in setOf("hayfeed","haylife","haybook") && native.keyCode in setOf(android.view.KeyEvent.KEYCODE_DPAD_UP,android.view.KeyEvent.KEYCODE_DPAD_DOWN,android.view.KeyEvent.KEYCODE_DPAD_LEFT,android.view.KeyEvent.KEYCODE_DPAD_RIGHT,android.view.KeyEvent.KEYCODE_DPAD_CENTER,android.view.KeyEvent.KEYCODE_ENTER,android.view.KeyEvent.KEYCODE_BACK,android.view.KeyEvent.KEYCODE_BUTTON_A,android.view.KeyEvent.KEYCODE_BUTTON_B,android.view.KeyEvent.KEYCODE_BUTTON_START,android.view.KeyEvent.KEYCODE_BUTTON_X,android.view.KeyEvent.KEYCODE_BUTTON_Y)) {
                    false // Keep essential in-section navigation local; global Home and app-switch still work.
                } else if (native.keyCode in setOf(android.view.KeyEvent.KEYCODE_DPAD_UP,android.view.KeyEvent.KEYCODE_DPAD_DOWN,android.view.KeyEvent.KEYCODE_DPAD_LEFT,android.view.KeyEvent.KEYCODE_DPAD_RIGHT)) {
                    false // Directions always reach Compose or the local player immediately; never wait for custom tap mappings.
                } else if (native.keyCode==android.view.KeyEvent.KEYCODE_BACK || native.keyCode==android.view.KeyEvent.KEYCODE_ESCAPE) {
                    false // Back is owned by Android and the active screen, never by delayed shortcut mappings.
                } else if (isRemoteConfirmKey(native.keyCode)) {
                    // OK/A/Enter must reach the focused item. Only a dedicated long shortcut is permitted.
                    val longAction = advanced.remoteAction(native.keyCode, true)
                    if (!localNavigationPage && longAction != "none" && e.type == KeyEventType.KeyUp && !native.isCanceled && native.eventTime - native.downTime >= advanced.remoteLongPressMs()) {
                        dispatchRemoteAction(longAction)
                        true
                    } else false
                } else if (page !in setOf("keytest", "advanced", "advanced_remote", "advanced_security") &&
                    !(page == "haytv" && HayTvRemoteActionBus.capturingKey) &&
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
                    if (e.type == KeyEventType.KeyUp && native.isCanceled) {
                        pendingRemoteShorts[code]?.cancel()
                        pendingRemoteShorts = pendingRemoteShorts - code
                        lastRemoteTapAtByKey = lastRemoteTapAtByKey - code
                        remoteTapCounts = remoteTapCounts - code
                        remoteKeysDown = remoteKeysDown - code
                        consumedRemoteComboKeys = consumedRemoteComboKeys - code
                        true
                    } else if (longOnlyMapping) {
                        if (e.type == KeyEventType.KeyDown) false
                        else if (e.type == KeyEventType.KeyUp) {
                            val isLongPress = native.eventTime - native.downTime >= advanced.remoteLongPressMs()
                            if (isLongPress) dispatchRemoteAction(longAction)
                            isLongPress
                        } else false
                    } else if (!hasMapping) false
                    else if (e.type == KeyEventType.KeyDown) {
                        if (native.repeatCount == 0 && code !in remoteKeysDown) {
                            remoteKeysDown = remoteKeysDown + code
                            val partner = remoteKeysDown.firstOrNull { other ->
                                other != code && other !in consumedRemoteComboKeys && advanced.remoteComboAction(other, code) != "none"
                            }
                            if (partner != null) {
                                consumedRemoteComboKeys = consumedRemoteComboKeys + partner + code
                                for (member in listOf(partner,code)) {
                                    pendingRemoteShorts[member]?.cancel()
                                    pendingRemoteShorts = pendingRemoteShorts - member
                                    lastRemoteTapAtByKey = lastRemoteTapAtByKey - member
                                    remoteTapCounts = remoteTapCounts - member
                                }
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
                        val longPress = native.eventTime - native.downTime >= advanced.remoteLongPressMs()
                        val doubleWindowMs = advanced.remoteDoublePressMs()
                        val tripleWindowMs = (doubleWindowMs + 140L).coerceIn(360L, 1050L)
                        if (longPress) {
                            pendingRemoteShorts[code]?.cancel()
                            pendingRemoteShorts = pendingRemoteShorts - code
                            lastRemoteTapAtByKey = lastRemoteTapAtByKey - code
                            remoteTapCounts = remoteTapCounts - code
                            dispatchRemoteAction(if (longAction != "none") longAction else shortAction)
                        } else if (tripleAction != "none") {
                            val now = SystemClock.elapsedRealtime()
                            val previousTap = lastRemoteTapAtByKey[code] ?: 0L
                            val count = if (previousTap > 0L && now - previousTap <= tripleWindowMs) (remoteTapCounts[code] ?: 1) + 1 else 1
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
                                    delay(tripleWindowMs)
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
                            if (previousTap > 0L && now - previousTap <= doubleWindowMs) {
                                pendingRemoteShorts[code]?.cancel()
                                pendingRemoteShorts = pendingRemoteShorts - code
                                lastRemoteTapAtByKey = lastRemoteTapAtByKey - code
                                dispatchRemoteAction(doubleAction)
                            } else {
                                lastRemoteTapAtByKey = lastRemoteTapAtByKey + (code to now)
                                pendingRemoteShorts[code]?.cancel()
                                val job = remoteScope.launch {
                                    delay(doubleWindowMs)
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
            ThemeBackground(theme, cfg.anim.value && !safeModeActive && !cfg.lite.value, cfg.motionSpeed.intValue)
            WallpaperLayer()
            Box(Modifier.fillMaxSize().onFocusChanged { pageHasFocus = it.hasFocus }.focusGroup()) {
            pageStateHolder.SaveableStateProvider(page) {
                when (if(pageEnabled)page else "home") {
                "apps" -> HayalCenterShell(ui, "apps") { AppsPage(ui, apps.filter { advanced.canLaunch(it.pkg) }, appsTab) { page = "home" } }
                "recent" -> RecentAppsPage(ui) { page = recentReturnPage }
                "control" -> ControlCenterPage(ui) { page = "home" }
                "settings" -> HayalCenterShell(ui, "settings") { SettingsPage(ui, apps) { page = "home" } }
                "theme_settings" -> HayalCenterShell(ui,"settings"){SettingsPage(ui,apps,initialAppearance=true){page="apps"}}
                "phone_edit", "haycast" -> HayalCenterShell(ui, "haycast") {
                    PhoneEditCenterPage(
                        onBack = { page = if (page == "phone_edit") settingsSubpageReturnPage else "home" },
                        onOpenMedia = { uri -> if(uri.startsWith("content://") && HayBookLibrary.isBookUri(ctx,android.net.Uri.parse(uri))) { pendingBookUri=uri;page="haybook" } else { pendingSharedMedia=uri;page="haytv" } }
                    )
                }
                "hayfeed", "haylife", "haybook" -> HayBookPage(initialUri = pendingBookUri, onBack = { pendingBookUri = ""; page = "home" })
                "iptv" -> IptvPage(ui, onBack = { page = "home" })
                "iptv_settings" -> IptvPage(ui, onBack = { page = "home" })
                "modules" -> ModuleManagerPage(ui) { page = settingsSubpageReturnPage }
                "search" -> HayalCenterShell(ui, "search") { SearchPage(ui, visibleApps) { page = "home" } }
                "notif" -> HayalCenterShell(ui, "notif") { NotifPage(ui) { page = "settings" } }
                "nowplaying" -> NowPlayingPage(ui) { page = "home" }
                "haytv" -> HayTvPlayerPage(
                    onBack = { pendingSharedMedia = ""; page = "home" },
                    initialStreamUrl = pendingSharedMedia,
                    onOpenApps = { pendingSharedMedia = ""; appsTab = "Tümü"; page = "apps" },
                    onOpenHayCast = { page = "haycast" }
                )
                "permissions" -> PermissionCenterPage(ui, onBack = { page = permissionReturnPage })
                "setup" -> HayalSetupPage(ui, onFinish = { page = setupReturnPage }, onExit = { page = setupReturnPage })
                "theme_install" -> ThemeInstallPage(ui) { page = "settings" }
                "wallpaper" -> WallpaperCenterPage(ui) { page = "settings" }
                "quran" -> QuranPage(ui) { page = settingsSubpageReturnPage }
                "prayer_settings" -> PrayerSettingsPage { page = settingsSubpageReturnPage }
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
            }
            sheet?.let { app ->
                AppSheet(
                    app, store, { sheet = null },
                    { sheet = null; open(app) },
                    { sheet = null; renaming = app },
                    { appInfo(ctx, app.pkg); sheet = null },
                    { uninstall(ctx, app.pkg); sheet = null },
                    { appearanceTarget = app; sheet = null }
                )
            }
            appearanceTarget?.let { target ->
                ThemeElementAppearanceDialog(
                    themeId = LocalTheme.current.id,
                    elementId = "app.${target.pkg}",
                    title = target.label,
                    onDismiss = { appearanceTarget = null }
                )
            }
            if (pendingCastConfirmation.isNotBlank()) {
                HayalDialogFocusGuard("cast_confirmation_dialog")
                AlertDialog(
                    onDismissRequest = { pendingCastConfirmation = "" },
                    title = { Text("HayCast • Player'a yansıt") },
                    text = { Text("Telefondan bir site veya uygulama bağlantısı geldi. HayCast açık video akışını buldu. Video HayTv Player'da açılacak ve mevcut oynatmayı değiştirebilir. Devam edilsin mi?") },
                    confirmButton = {
                        TextButton(onClick = {
                            pendingSharedMedia = pendingCastConfirmation
                            pendingCastConfirmation = ""
                            page = "haytv"
                        }) { Text("Player'a yansıt") }
                    },
                    dismissButton = {
                        TextButton(onClick = { pendingCastConfirmation = "" }) { Text("Vazgeç") }
                    }
                )
            }
            if (quick) QuickSettingsDialog(ui) { quick = false }
            if (noteEdit) NoteDialog(cfg.note.value, { cfg.saveNote(it) }) { noteEdit = false }
            NotificationHeadsUp(ui, visible = page != "notif")
            renaming?.let { app ->
                RenameDialog(app, store, rawApps.firstOrNull { it.pkg == app.pkg }?.label ?: app.label) { renaming = null }
            }
            if (showSafeModeDialog && safeModeActive) {
                HayalDialogFocusGuard("safe_mode_dialog")
                AlertDialog(
                    onDismissRequest = { showSafeModeDialog = false },
                    title = { Text("Güvenli Başlangıç Modu") },
                    text = { Text("HayalOS art arda çökme algıladı. Kullanıcı ayarların ve verilerin silinmeden animasyonlar geçici olarak azaltıldı. Teşhis ekranını açabilir, normal moda dönebilir veya sistem launcher'ına geçebilirsin.") },
                    confirmButton = {
                        TextButton(onClick = {
                            HayalDiagnostics.exitSafeMode(ctx)
                            showSafeModeDialog = false
                        }) { Text("Normal moda dön") }
                    },
                    dismissButton = {
                        androidx.compose.foundation.layout.Row {
                            TextButton(onClick = {
                                showSafeModeDialog = false
                                perfReturnPage = "home"
                                page = "perf"
                            }) { Text("Teşhis") }
                            TextButton(onClick = {
                                showSafeModeDialog = false
                                openSystemSettingsSafe(
                                    context = ctx,
                                    primaryAction = android.provider.Settings.ACTION_HOME_SETTINGS,
                                    extraActions = listOf(android.provider.Settings.ACTION_SETTINGS),
                                    helpOnFailure = "Ana ekran ayarları açılamadı."
                                )
                            }) { Text("Sistem launcher") }
                        }
                    }
                )
            }
            if (HayalFocusHub.debugOverlayEnabled.value) {
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                        .background(Color(0xDD0B1320), androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        "Odak: ${HayalFocusHub.lastFocusedLabel.value} ← ${HayalFocusHub.previousFocusedLabel.value}\n" +
                            "Yön: ${HayalFocusHub.lastDirectionKey.value} • Tuş: ${HayalFocusHub.lastKeyCode.intValue} (${HayalFocusHub.lastCommandSource.value}) • ${HayalFocusHub.lastTransitionMs.longValue} ms\n" +
                            "Geri yükleme: ${HayalFocusHub.lastRestoreTarget.value} (${HayalFocusHub.lastRestoreResult.value})\n" +
                            "Kaydırma: ${HayalFocusHub.lastScrollSummary.value} • Dialog: ${HayalFocusHub.dialogDepth.intValue} • Görünür: ${if (HayalFocusHub.lastVisibleState.value) "evet" else "hayır"}\n" +
                            "Engellenen çift: ${HayalFocusHub.blockedDuplicateCount.intValue} • Mod: ${HayalImageCache.currentBudget.profile.label} • ${displayScale.scaleClass.label}",
                        color = Color(0xFF9DE6FF),
                        fontSize = 9.sp,
                        lineHeight = 12.sp
                    )
                }
            }
            if (showBootAnimation) HayalBootScreenOverlay()
        }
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
            // Açılış ekranı uygulama simgesiyle aynı marka işaretini kullanır.
            HLogo(124.dp)
            Spacer(Modifier.height(26.dp))
            Text("HAYALOS", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = 5.sp)
            Spacer(Modifier.height(8.dp))
            Text("AKILLI TV DENEYİMİ", color = themeColor(Color(0xFFB7D8CA), LocalTheme.current), fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 2.sp)
        }
    }
}
