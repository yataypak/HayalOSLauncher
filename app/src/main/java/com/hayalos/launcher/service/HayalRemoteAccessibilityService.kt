package com.hayalos.launcher.service

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.accessibilityservice.AccessibilityServiceInfo
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast

/**
 * Opens the device's own recent-task switcher. Android decides which task cards are exposed
 * and the user closes them with the physical remote; HayalOS never force-stops other packages.
 */
class HayalRemoteAccessibilityService : AccessibilityService() {

    private var receiverRegistered = false
    private var homeKeyDownAt = 0L
    private var menuLastTapAt = 0L
    private val keyHandler = Handler(Looper.getMainLooper())
    private var pendingMenuAction: Runnable? = null

    private val commandReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                ACTION_OPEN_RECENTS -> {
                    val opened = runCatching { performGlobalAction(GLOBAL_ACTION_RECENTS) }.getOrDefault(false)
                    if (!opened) Toast.makeText(this@HayalRemoteAccessibilityService,
                        "Bu Android TV cihazı sistem uygulama pencerelerini göstermiyor.", Toast.LENGTH_LONG).show()
                }
                ACTION_OPEN_NOTIFICATIONS -> {
                    val opened = runCatching { performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS) }.getOrDefault(false)
                    if (!opened) Toast.makeText(this@HayalRemoteAccessibilityService,
                        "Bildirim perdesi bu cihazda açılamadı.", Toast.LENGTH_SHORT).show()
                }
                ACTION_OPEN_QUICK_SETTINGS -> {
                    val opened = runCatching { performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS) }.getOrDefault(false)
                    if (!opened) Toast.makeText(this@HayalRemoteAccessibilityService,
                        "Hızlı ayarlar bu cihazda açılamadı.", Toast.LENGTH_SHORT).show()
                }
                ACTION_TAKE_SCREENSHOT -> {
                    val taken = if (Build.VERSION.SDK_INT >= 28) {
                        runCatching { performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT) }.getOrDefault(false)
                    } else false
                    if (!taken) Toast.makeText(this@HayalRemoteAccessibilityService,
                        "Ekran görüntüsü bu Android sürümünde veya cihazda desteklenmiyor.", Toast.LENGTH_LONG).show()
                }
                else -> return
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        connected = true
        runCatching {
            serviceInfo = serviceInfo.apply {
                flags = flags or AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
            }
        }
        if (!receiverRegistered) {
            val filter = IntentFilter().apply { addAction(ACTION_OPEN_RECENTS); addAction(ACTION_TAKE_SCREENSHOT); addAction(ACTION_OPEN_NOTIFICATIONS); addAction(ACTION_OPEN_QUICK_SETTINGS) }
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(commandReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                registerReceiver(commandReceiver, filter)
            }
            receiverRegistered = true
        }
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_HOME) {
            return when (event.action) {
                KeyEvent.ACTION_DOWN -> {
                    if (event.repeatCount == 0) homeKeyDownAt = event.downTime
                    true
                }
                KeyEvent.ACTION_UP -> {
                    val heldFor = event.eventTime - (if (homeKeyDownAt > 0L) homeKeyDownAt else event.downTime)
                    homeKeyDownAt = 0L
                    if (heldFor >= 600L && Build.VERSION.SDK_INT >= 28) {
                        runCatching { performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT) }
                    } else {
                        runCatching { performGlobalAction(GLOBAL_ACTION_HOME) }
                    }
                    true
                }
                else -> true
            }
        }
        if (event.keyCode == KeyEvent.KEYCODE_MENU) {
            if (event.action == KeyEvent.ACTION_DOWN) return true
            if (event.action == KeyEvent.ACTION_UP) {
                val now = SystemClock.elapsedRealtime()
                if (menuLastTapAt > 0L && now - menuLastTapAt <= 430L) {
                    pendingMenuAction?.let(keyHandler::removeCallbacks)
                    pendingMenuAction = null
                    menuLastTapAt = 0L
                    runCatching { performGlobalAction(GLOBAL_ACTION_RECENTS) }
                } else {
                    menuLastTapAt = now
                    val action = Runnable {
                        if (menuLastTapAt == now) {
                            val launch = Intent(this, com.hayalos.launcher.MainActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                putExtra("open_apps", true)
                            }
                            runCatching { startActivity(launch) }
                            menuLastTapAt = 0L
                        }
                        pendingMenuAction = null
                    }
                    pendingMenuAction?.let(keyHandler::removeCallbacks)
                    pendingMenuAction = action
                    keyHandler.postDelayed(action, 440L)
                }
                return true
            }
            return true
        }
        return false
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        pendingMenuAction?.let(keyHandler::removeCallbacks)
        pendingMenuAction = null
        connected = false
        if (receiverRegistered) {
            runCatching { unregisterReceiver(commandReceiver) }
            receiverRegistered = false
        }
        super.onDestroy()
    }

    companion object {
        const val ACTION_OPEN_RECENTS = "com.hayalos.launcher.action.OPEN_SYSTEM_RECENTS"
        const val ACTION_TAKE_SCREENSHOT = "com.hayalos.launcher.action.TAKE_SCREENSHOT"
        const val ACTION_OPEN_NOTIFICATIONS = "com.hayalos.launcher.action.OPEN_NOTIFICATIONS"
        const val ACTION_OPEN_QUICK_SETTINGS = "com.hayalos.launcher.action.OPEN_QUICK_SETTINGS"
        @Volatile var connected: Boolean = false
            private set
    }
}
