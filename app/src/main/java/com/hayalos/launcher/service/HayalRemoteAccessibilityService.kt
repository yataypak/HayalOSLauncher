package com.hayalos.launcher.service

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast

/**
 * Opens the device's own recent-task switcher. Android decides which task cards are exposed
 * and the user closes them with the physical remote; HayalOS never force-stops other packages.
 */
class HayalRemoteAccessibilityService : AccessibilityService() {

    private var receiverRegistered = false

    private val commandReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != ACTION_OPEN_RECENTS) return
            val opened = runCatching { performGlobalAction(GLOBAL_ACTION_RECENTS) }.getOrDefault(false)
            if (!opened) {
                Toast.makeText(
                    this@HayalRemoteAccessibilityService,
                    "Bu Android TV cihazı sistem uygulama pencerelerini göstermiyor.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        connected = true
        if (!receiverRegistered) {
            val filter = IntentFilter(ACTION_OPEN_RECENTS)
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(commandReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                registerReceiver(commandReceiver, filter)
            }
            receiverRegistered = true
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        connected = false
        if (receiverRegistered) {
            runCatching { unregisterReceiver(commandReceiver) }
            receiverRegistered = false
        }
        super.onDestroy()
    }

    companion object {
        const val ACTION_OPEN_RECENTS = "com.hayalos.launcher.action.OPEN_SYSTEM_RECENTS"
        @Volatile var connected: Boolean = false
            private set
    }
}
