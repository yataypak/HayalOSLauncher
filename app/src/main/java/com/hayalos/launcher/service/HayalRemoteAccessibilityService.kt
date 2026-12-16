package com.hayalos.launcher.service

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.view.accessibility.AccessibilityNodeInfo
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
            when (intent?.action) {
                ACTION_OPEN_RECENTS -> {
                    val opened = runCatching { performGlobalAction(GLOBAL_ACTION_RECENTS) }.getOrDefault(false)
                    if (!opened) Toast.makeText(this@HayalRemoteAccessibilityService, "Bu Android TV cihazı sistem uygulama pencerelerini göstermiyor.", Toast.LENGTH_LONG).show()
                }
                ACTION_INSERT_TEXT -> {
                    val text = intent.getStringExtra(EXTRA_TEXT).orEmpty().take(512)
                    val input = runCatching { rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT) }.getOrNull()
                    val inserted = input?.let { node ->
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
        if (!receiverRegistered) {
            val filter = IntentFilter().apply { addAction(ACTION_OPEN_RECENTS); addAction(ACTION_INSERT_TEXT) }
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
        const val ACTION_INSERT_TEXT = "com.hayalos.launcher.action.INSERT_REMOTE_TEXT"
        const val EXTRA_TEXT = "remote_text"
        @Volatile var connected: Boolean = false
            private set
    }
}
