package com.hayalos.launcher.service

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.graphics.Bitmap
import android.hardware.HardwareBuffer
import android.view.Display
import android.view.View
import android.graphics.Path
import android.graphics.Rect
import android.accessibilityservice.GestureDescription
import java.io.ByteArrayOutputStream
import android.os.Bundle
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import com.hayalos.launcher.HayTvPhoneRemote
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect

/**
 * Opens the device's own recent-task switcher. Android decides which task cards are exposed
 * and supports explicitly requested, verified force-stop via the system Settings interface.
 */
class HayalRemoteAccessibilityService : AccessibilityService() {

    private val escapePrefs by lazy { getSharedPreferences("hayalos_remote_escape",Context.MODE_PRIVATE) }
    private var escapeFired=false
    private var escapeDownAt=0L
    private var escapePackage=""
    private var lastBackPackage=""
    private var lastBackAt=0L
    private var backCount=0
    private val routedMenuKeys=mutableMapOf<Pair<Int,Int>,Long>()
    private val escapeHandler=android.os.Handler(android.os.Looper.getMainLooper())
    private fun escapeEnabled()=escapePrefs.getBoolean("longBackHome",true)
    private fun externalPackage():String {
        val active=runCatching{rootInActiveWindow?.packageName?.toString()}.getOrNull().orEmpty().ifBlank{foregroundPackageName}
        return active.takeIf{it.isNotBlank()&&it!=packageName&&it!="android"&&it!="com.android.systemui"&&forceStopJob?.isActive!=true}.orEmpty()
    }
    private fun returnToHayalHome(){
        escapeFired=true;backCount=0;lastBackAt=0L
        val home=Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val defaultHome=packageManager.resolveActivity(home,android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
        val opened=if(defaultHome==packageName)runCatching{performGlobalAction(GLOBAL_ACTION_HOME)}.getOrDefault(false)else false
        if(!opened)runCatching{
            startActivity(Intent(this,com.hayalos.launcher.MainActivity::class.java).setAction(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
        }.onFailure{performGlobalAction(GLOBAL_ACTION_HOME)}
    }
    private val escapeHome=Runnable {
        if(escapeDownAt>0L&&!escapeFired&&escapeEnabled()&&escapePackage.isNotBlank()&&externalPackage()==escapePackage)returnToHayalHome()
    }
    private fun refreshEscapeFilter(){
        val info=serviceInfo?:return
        val flag=android.accessibilityservice.AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
        val desired=info.flags or flag
        if(info.flags!=desired){info.flags=desired;serviceInfo=info}
        if(!escapeEnabled()){escapeHandler.removeCallbacks(escapeHome);escapeDownAt=0L;backCount=0}
    }
    private val escapeListener=android.content.SharedPreferences.OnSharedPreferenceChangeListener{_,key->if(key=="longBackHome")refreshEscapeFilter()}
    override fun onKeyEvent(event:android.view.KeyEvent):Boolean{
        // Secondary route for physical MENU, only while HayalOS owns the focused window.
        if(com.hayalos.launcher.isHayalMenuKey(event)||event.keyCode==android.view.KeyEvent.KEYCODE_APP_SWITCH){
            val id=event.deviceId to event.keyCode
            if(event.action==android.view.KeyEvent.ACTION_UP&&routedMenuKeys[id]==event.downTime){
                routedMenuKeys.remove(id)
                com.hayalos.launcher.MainActivity.routeMenuFromAccessibility(event);return true
            }
            if(event.action==android.view.KeyEvent.ACTION_DOWN){
                if(routedMenuKeys[id]==event.downTime)return true
                if(event.repeatCount==0&&!event.isCanceled&&com.hayalos.launcher.MainActivity.routeMenuFromAccessibility(event)){routedMenuKeys[id]=event.downTime;return true}
            }
        }
        val isBack=com.hayalos.launcher.isHayalBackKey(event)
        if(isBack&&escapeEnabled()){
            when(event.action){
                android.view.KeyEvent.ACTION_DOWN->if(event.repeatCount==0){
                    escapeFired=false;escapeDownAt=android.os.SystemClock.elapsedRealtime()
                    escapePackage=externalPackage()
                    escapeHandler.removeCallbacks(escapeHome)
                    val backEscapeMs = com.hayalos.launcher.RemoteTimingPolicy.clampBackEscape(
                        escapePrefs.getLong("longBackHomeMs", com.hayalos.launcher.RemoteTimingPolicy.DEFAULT_BACK_ESCAPE_MS)
                    )
                    if(escapePackage.isNotBlank())escapeHandler.postDelayed(escapeHome,backEscapeMs)
                }
                android.view.KeyEvent.ACTION_UP->{
                    escapeHandler.removeCallbacks(escapeHome)
                    val now=android.os.SystemClock.elapsedRealtime()
                    if(!event.isCanceled&&!escapeFired&&escapeDownAt>0L&&escapePackage.isNotBlank()&&externalPackage()==escapePackage){
                        backCount=if(lastBackPackage==escapePackage&&now-lastBackAt in 1L..1800L)backCount+1 else 1
                        lastBackPackage=escapePackage;lastBackAt=now
                        if(backCount>=3)returnToHayalHome()
                    }else{backCount=0;lastBackAt=0L}
                    escapeDownAt=0L;escapePackage="";escapeFired=false
                }
            }
        }
        // Preserve ordinary BACK down and up events for the foreground app.
        return super.onKeyEvent(event)
    }
    private var forceStopJob: kotlinx.coroutines.Job? = null

    // Explicit user request only. Use the actual Settings UI, then verify FLAG_STOPPED.
    private fun isStopped(target:String):Boolean = runCatching {
        packageManager.getApplicationInfo(target,0).flags and android.content.pm.ApplicationInfo.FLAG_STOPPED != 0
    }.getOrDefault(false)

    private fun safeCloseTarget(target:String):Boolean {
        if(target.isBlank()||target==packageName||target=="android"||target=="com.android.systemui")return false
        val home=Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).let{packageManager.resolveActivity(it,android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName}
        val ime=android.provider.Settings.Secure.getString(contentResolver,android.provider.Settings.Secure.DEFAULT_INPUT_METHOD).orEmpty().substringBefore('/')
        val enabled=android.provider.Settings.Secure.getString(contentResolver,android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty().split(':').map{it.substringBefore('/')}
        return target!=home&&target!=ime&&target !in enabled
    }
    private fun nodeText(node:AccessibilityNodeInfo)=node.text?.toString().orEmpty().ifBlank{node.contentDescription?.toString().orEmpty()}.trim().lowercase(java.util.Locale.ROOT)
    private fun findStopNode(root:AccessibilityNodeInfo,match:(AccessibilityNodeInfo)->Boolean):AccessibilityNodeInfo?{
        val queue=java.util.ArrayDeque<AccessibilityNodeInfo>();queue.add(root);var visited=0
        while(queue.isNotEmpty()&&visited++<650){
            val n=queue.removeFirst()
            if(n.isVisibleToUser&&match(n))return n
            for(i in 0 until n.childCount)n.getChild(i)?.let{queue.add(it)}
        }
        return null
    }
    private fun clickStopNode(node:AccessibilityNodeInfo):Boolean{
        var current:AccessibilityNodeInfo?=node
        repeat(4){
            val n=current?:return false
            if(n.isEnabled&&n.isClickable&&n.performAction(AccessibilityNodeInfo.ACTION_CLICK))return true
            current=n.parent
        }
        return false
    }
    private fun startForceStop(target:String):Boolean{
        val scope=serviceScope?:return false
        if(forceStopJob?.isActive==true||!safeCloseTarget(target))return false
        val info=runCatching{packageManager.getApplicationInfo(target,0)}.getOrNull()?:return false
        val label=packageManager.getApplicationLabel(info).toString().trim().lowercase(java.util.Locale.ROOT)
        val settingsIntent=Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+target)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val settingsPackage=packageManager.resolveActivity(settingsIntent,android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName?:return false
        if(target==settingsPackage)return false
        if(isStopped(target)){Toast.makeText(this,"Uygulama zaten durdurulmuş.",Toast.LENGTH_SHORT).show();return true}
        forceStopJob=scope.launch{
            try{
                startActivity(settingsIntent)
                val forceWords=setOf("force stop","zorla durdur","durmaya zorla","zorla durdurma","durdurmaya zorla")
                var clicked=false
                repeat(28){
                    if(!clicked){
                        kotlinx.coroutines.delay(250)
                        val root=rootInActiveWindow
                        if(root?.packageName?.toString()==settingsPackage){
                            val targetShown=findStopNode(root){nodeText(it)==label||nodeText(it)==target}!=null
                            val button=findStopNode(root){nodeText(it) in forceWords}
                            if(targetShown&&button!=null)clicked=clickStopNode(button)
                        }
                    }
                }
                if(!clicked){Toast.makeText(this@HayalRemoteAccessibilityService,"Otomatik düğme bulunamadı. Zorla durdur seçeneğini elle kullan.",Toast.LENGTH_LONG).show();return@launch}
                var confirmed=false
                repeat(24){
                    if(!confirmed&&!isStopped(target)){
                        kotlinx.coroutines.delay(250)
                        val root=rootInActiveWindow
                        if(root?.packageName?.toString()==settingsPackage){
                            val warning=findStopNode(root){n->val t=nodeText(n);(t.contains("force stop")||t.contains("zorla durdur")||t.contains("durdurmaya zorla"))&&t !in forceWords}
                            val positive=findStopNode(root){n->n.isEnabled&&(n.viewIdResourceName=="android:id/button1"||nodeText(n) in setOf("ok","tamam","onayla"))}
                            if(warning!=null&&positive!=null)confirmed=clickStopNode(positive)
                        }
                    }
                }
                repeat(10){if(!isStopped(target))kotlinx.coroutines.delay(200)}
                if(isStopped(target)){
                    Toast.makeText(this@HayalRemoteAccessibilityService,"Uygulama durduruldu.",Toast.LENGTH_SHORT).show()
                    if(rootInActiveWindow?.packageName?.toString()==settingsPackage)performGlobalAction(GLOBAL_ACTION_BACK)
                }else Toast.makeText(this@HayalRemoteAccessibilityService,"Durdurma doğrulanamadı. Sistem ayarından kontrol et.",Toast.LENGTH_LONG).show()
            }catch(c:kotlinx.coroutines.CancellationException){throw c}
            catch(e:Exception){Toast.makeText(this@HayalRemoteAccessibilityService,"Uygulama kapatılamadı.",Toast.LENGTH_SHORT).show()}
        }
        return true
    }

    private var receiverRegistered = false
    private var serviceScope: CoroutineScope? = null
    @Volatile private var captureInProgress = false
    @Volatile private var passwordFieldFocused = false

    private val commandReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                ACTION_OPEN_RECENTS -> {
                    val opened = runCatching { performGlobalAction(GLOBAL_ACTION_RECENTS) }.getOrDefault(false)
                    if (!opened) Toast.makeText(this@HayalRemoteAccessibilityService, "Bu Android TV cihazı sistem uygulama pencerelerini göstermiyor.", Toast.LENGTH_LONG).show()
                }
                ACTION_DEVICE_HOME -> {
                    val opened = runCatching { performGlobalAction(GLOBAL_ACTION_HOME) }.getOrDefault(false)
                    if (!opened) Toast.makeText(this@HayalRemoteAccessibilityService, "Cihazın ana ekranı bu TV tarafından uzaktan açılamadı.", Toast.LENGTH_LONG).show()
                }
                ACTION_REMOTE_KEY -> {
                    handleRemoteKey(intent.getStringExtra(EXTRA_REMOTE_KEY).orEmpty())
                }
                ACTION_INSERT_TEXT -> {
                    val text = intent.getStringExtra(EXTRA_TEXT).orEmpty().take(512)
                    val input = runCatching { rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT) }.getOrNull()
                    val editableInput = input?.takeIf { it.isFocused && it.isEditable }
                    val inserted = editableInput?.let { node ->
                        runCatching {
                            node.performAction(
                                AccessibilityNodeInfo.ACTION_SET_TEXT,
                                Bundle().apply { putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text) }
                            )
                        }.getOrDefault(false)
                    } ?: false
                    if (!inserted) Toast.makeText(this@HayalRemoteAccessibilityService, "TV'de metin yazılabilecek bir alan seçili değil veya erişilebilirlik izni yok.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        connected = true
        com.hayalos.launcher.HayalPhysicalKeys.load(this)
        activeService = this
        escapePrefs.registerOnSharedPreferenceChangeListener(escapeListener)
        refreshEscapeFilter()
        serviceScope?.cancel()
        serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).also { scope ->
            scope.launch { HayTvPhoneRemote.screenCaptureRequests.collect { captureTvScreen() } }
            scope.launch { HayTvPhoneRemote.tapRequests.collect { performRemoteTap(it) } }
            scope.launch { HayTvPhoneRemote.swipeRequests.collect { performRemoteSwipe(it) } }
            scope.launch { HayTvPhoneRemote.powerRequests.collect {
                val shown = runCatching { performGlobalAction(GLOBAL_ACTION_POWER_DIALOG) }.getOrDefault(false)
                if (!shown) Toast.makeText(this@HayalRemoteAccessibilityService, "Bu TV güç menüsünü uzaktan açmayı desteklemiyor.", Toast.LENGTH_LONG).show()
            } }
        }
        if (!receiverRegistered) {
            val filter = IntentFilter().apply { addAction(ACTION_OPEN_RECENTS); addAction(ACTION_DEVICE_HOME); addAction(ACTION_INSERT_TEXT); addAction(ACTION_REMOTE_KEY) }
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(commandReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                registerReceiver(commandReceiver, filter)
            }
            receiverRegistered = true
        }
    }

    /** Best-effort navigation for the currently foreground external app. */
    private fun handleRemoteKey(action: String) {
        when (action) {
            "back", "b" -> runCatching { performGlobalAction(GLOBAL_ACTION_BACK) }
            "up", "down", "left", "right" -> {
                val direction = when (action) {
                    "up" -> View.FOCUS_UP
                    "down" -> View.FOCUS_DOWN
                    "left" -> View.FOCUS_LEFT
                    else -> View.FOCUS_RIGHT
                }
                val root = runCatching { rootInActiveWindow }.getOrNull() ?: return
                val current = runCatching {
                    root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
                        ?: root.findFocus(AccessibilityNodeInfo.FOCUS_ACCESSIBILITY)
                }.getOrNull()
                val next = runCatching {
                    (current ?: root).focusSearch(direction)
                }.getOrNull()
                if (next != null) {
                    val focused = runCatching { next.performAction(AccessibilityNodeInfo.ACTION_FOCUS) }.getOrDefault(false)
                    if (!focused) runCatching { next.performAction(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS) }
                    runCatching { next.recycle() }
                }
                runCatching { current?.recycle() }
                runCatching { root.recycle() }
            }
            "ok", "select", "a" -> {
                val root = runCatching { rootInActiveWindow }.getOrNull() ?: return
                val focused = runCatching {
                    root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
                        ?: root.findFocus(AccessibilityNodeInfo.FOCUS_ACCESSIBILITY)
                }.getOrNull()
                // Compose and Android TV often expose the focused label as a child of
                // the real clickable control. Walk only its ancestors, never another item.
                var target = focused
                var clicked = false
                repeat(8) {
                    val node = target ?: return@repeat
                    if (clicked) return@repeat
                    clicked = runCatching { node.isEnabled && node.performAction(AccessibilityNodeInfo.ACTION_CLICK) }.getOrDefault(false)
                    if (!clicked) {
                        val parent = runCatching { node.parent }.getOrNull()
                        if (node !== focused) runCatching { node.recycle() }
                        target = parent
                    }
                }
                if (target !== focused) runCatching { target?.recycle() }
                runCatching { focused?.recycle() }
                runCatching { root.recycle() }
            }
        }
    }

    private fun captureTvScreen() {
        refreshPasswordFocus()
        if (passwordFieldFocused) {
            HayTvPhoneRemote.publishScreenError("Gizlilik için parola alanı açıkken TV ekranı paylaşılmıyor.")
            return
        }
        if (captureInProgress) return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            HayTvPhoneRemote.publishScreenError("TV ekranını telefonda gösterme için Android 11 veya üzeri gerekir.")
            return
        }
        captureInProgress = true
        runCatching {
            takeScreenshot(Display.DEFAULT_DISPLAY, mainExecutor, object : AccessibilityService.TakeScreenshotCallback {
                override fun onSuccess(screenshot: AccessibilityService.ScreenshotResult) {
                    refreshPasswordFocus()
                    if (passwordFieldFocused) {
                        runCatching { screenshot.hardwareBuffer.close() }
                        HayTvPhoneRemote.publishScreenError("Gizlilik için parola alanı açıkken TV ekranı paylaşılmıyor.")
                        captureInProgress = false
                        return
                    }
                    try {
                        val hardwareBuffer: HardwareBuffer = screenshot.hardwareBuffer
                        val hardwareBitmap = Bitmap.wrapHardwareBuffer(hardwareBuffer, screenshot.colorSpace)
                        hardwareBuffer.close()
                        val softwareBitmap = hardwareBitmap?.copy(Bitmap.Config.ARGB_8888, false)
                        hardwareBitmap?.recycle()
                        if (softwareBitmap == null) {
                            HayTvPhoneRemote.publishScreenError("TV ekran görüntüsü dönüştürülemedi.")
                        } else {
                            val scaled = if (softwareBitmap.width > 960) {
                                val height = (softwareBitmap.height * (960f / softwareBitmap.width)).toInt().coerceAtLeast(1)
                                Bitmap.createScaledBitmap(softwareBitmap, 960, height, true)
                            } else softwareBitmap
                            ByteArrayOutputStream().use { output ->
                                scaled.compress(Bitmap.CompressFormat.JPEG, 62, output)
                                HayTvPhoneRemote.publishScreenSnapshot(output.toByteArray())
                            }
                            if (scaled !== softwareBitmap) scaled.recycle()
                            softwareBitmap.recycle()
                        }
                    } catch (_: Exception) {
                        HayTvPhoneRemote.publishScreenError("TV ekran görüntüsü işlenemedi.")
                    } finally {
                        captureInProgress = false
                    }
                }

                override fun onFailure(errorCode: Int) {
                    captureInProgress = false
                    HayTvPhoneRemote.publishScreenError(
                        if (errorCode == AccessibilityService.ERROR_TAKE_SCREENSHOT_SECURE_WINDOW) "Güvenli/DRM ekran Android tarafından gizlendi."
                        else "Ekran görüntüsü alınamadı. Erişilebilirlik hizmetini ve cihaz desteğini kontrol edin."
                    )
                }
            })
        }.onFailure {
            captureInProgress = false
            HayTvPhoneRemote.publishScreenError("Ekran paylaşımı başlatılamadı.")
        }
    }

    private fun performRemoteSwipe(raw: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return
        val parts = raw.split(',')
        if (parts.size < 5) return
        val values = parts.take(4).map { it.toFloatOrNull() ?: return }
        val nx1 = values[0].coerceIn(0f, 1f)
        val ny1 = values[1].coerceIn(0f, 1f)
        val nx2 = values[2].coerceIn(0f, 1f)
        val ny2 = values[3].coerceIn(0f, 1f)
        val duration = parts[4].toLongOrNull()?.coerceIn(100L, 1_200L) ?: 280L
        val metrics = resources.displayMetrics
        val width = metrics.widthPixels.toFloat()
        val height = metrics.heightPixels.toFloat()
        val path = Path().apply {
            moveTo(nx1 * width, ny1 * height)
            lineTo(nx2 * width, ny2 * height)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, duration))
            .build()
        runCatching { dispatchGesture(gesture, null, null) }
    }

    private fun performRemoteTap(raw: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return
        val parts = raw.split(',')
        val nx = parts.getOrNull(0)?.toFloatOrNull()?.coerceIn(0f, 1f) ?: return
        val ny = parts.getOrNull(1)?.toFloatOrNull()?.coerceIn(0f, 1f) ?: return
        val duration = parts.getOrNull(2)?.toLongOrNull()?.coerceIn(90L, 1_200L) ?: 90L
        val gestureType = parts.getOrNull(3) ?: "single"
        val metrics = resources.displayMetrics
        val x = (nx * metrics.widthPixels).coerceIn(1f, (metrics.widthPixels - 1).coerceAtLeast(1).toFloat())
        val y = (ny * metrics.heightPixels).coerceIn(1f, (metrics.heightPixels - 1).coerceAtLeast(1).toFloat())

        if (gestureType == "context" && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val root = runCatching { rootInActiveWindow }.getOrNull()
            val target = findNodeAt(root, x.toInt(), y.toInt())
            val contextClicked = target?.let { node ->
                val clicked = runCatching { node.performAction(16908348) }.getOrDefault(false)
                runCatching { node.recycle() }
                clicked
            } ?: false
            if (contextClicked) return
        }

        val holdDuration = if (gestureType == "context") 650L else duration
        fun tapPath() = Path().apply { moveTo(x, y) }
        val builder = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(tapPath(), 0L, holdDuration))
        if (gestureType == "double") {
            builder.addStroke(GestureDescription.StrokeDescription(tapPath(), holdDuration + 110L, holdDuration))
        }
        runCatching { dispatchGesture(builder.build(), null, null) }
    }

    private fun findNodeAt(
        node: AccessibilityNodeInfo?,
        x: Int,
        y: Int,
        depth: Int = 0
    ): AccessibilityNodeInfo? {
        if (node == null || depth > 18) return null
        val bounds = Rect()
        runCatching { node.getBoundsInScreen(bounds) }
        if (!bounds.contains(x, y)) return null
        for (index in node.childCount - 1 downTo 0) {
            val child = runCatching { node.getChild(index) }.getOrNull() ?: continue
            val match = findNodeAt(child, x, y, depth + 1)
            if (match != null) {
                if (match !== child) runCatching { child.recycle() }
                return match
            }
            runCatching { child.recycle() }
        }
        return runCatching { AccessibilityNodeInfo.obtain(node) }.getOrNull()
    }

    private fun refreshPasswordFocus() {
        val root = runCatching { rootInActiveWindow }.getOrNull()
        val focusedInput = runCatching {
            root?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
        }.getOrNull()
        // Keep the secure state if Android temporarily exposes no active window.
        // A live window with no focused input means the password field is no longer active.
        if (focusedInput != null) {
            passwordFieldFocused = focusedInput.isPassword
        } else if (root != null) {
            passwordFieldFocused = false
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || (event.eventType != AccessibilityEvent.TYPE_VIEW_FOCUSED &&
                    event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED)) return
        val node = runCatching { event.source }.getOrNull()
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            foregroundPackageName = event.packageName?.toString().orEmpty()
        } else if (node?.packageName != null) {
            foregroundPackageName = node.packageName.toString()
        }
        if (event.eventType == AccessibilityEvent.TYPE_VIEW_FOCUSED && node != null) {
            passwordFieldFocused = node.isPassword
        } else if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            refreshPasswordFocus()
        }
        val label = if (node?.isPassword == true) {
            "Parola alanı"
        } else {
            val text = node?.text?.toString().orEmpty().ifBlank { node?.contentDescription?.toString().orEmpty() }
            text.ifBlank { node?.className?.toString()?.substringAfterLast('.')?.take(48).orEmpty() }
        }
        HayTvPhoneRemote.publishRemoteFocus(label)
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        connected = false
        activeService = null
        forceStopJob?.cancel()
        escapeHandler.removeCallbacks(escapeHome)
        escapePrefs.unregisterOnSharedPreferenceChangeListener(escapeListener)
        serviceScope?.cancel()
        serviceScope = null
        if (receiverRegistered) {
            runCatching { unregisterReceiver(commandReceiver) }
            receiverRegistered = false
        }
        super.onDestroy()
    }

    companion object {
        @Volatile private var activeService:HayalRemoteAccessibilityService?=null
        fun requestForceStop(target:String):Boolean=activeService?.startForceStop(target)?:false
        const val ACTION_OPEN_RECENTS = "com.hayalos.launcher.action.OPEN_SYSTEM_RECENTS"
        const val ACTION_DEVICE_HOME = "com.hayalos.launcher.action.OPEN_DEVICE_HOME"
        const val ACTION_INSERT_TEXT = "com.hayalos.launcher.action.INSERT_REMOTE_TEXT"
        const val EXTRA_TEXT = "remote_text"
        const val ACTION_REMOTE_KEY = "com.hayalos.launcher.action.REMOTE_EXTERNAL_KEY"
        const val EXTRA_REMOTE_KEY = "remote_external_key"
        @Volatile var foregroundPackageName: String = ""
            private set
        @Volatile var connected: Boolean = false
            private set
    }
}
