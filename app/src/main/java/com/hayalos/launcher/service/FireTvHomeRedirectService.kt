package com.hayalos.launcher.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import com.hayalos.launcher.MainActivity

/**
 * Optional Fire TV helper. Fire OS protects Amazon HOME, so this can only
 * redirect after the Amazon launcher becomes visible; it cannot replace it.
 * The user must explicitly enable this service in Accessibility settings.
 */
class FireTvHomeRedirectService : AccessibilityService() {
    private var lastLaunchAt = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return

        val packageName = event.packageName?.toString() ?: return
        if (!isAmazonHomePackage(packageName)) return

        val className = event.className?.toString()?.lowercase().orEmpty()
        if (className.isNotBlank() && !className.contains("home") && !className.contains("launcher")) return

        val now = SystemClock.elapsedRealtime()
        if (now - lastLaunchAt < 2500L) return
        lastLaunchAt = now

        runCatching {
            val launch = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            startActivity(launch)
        }
    }

    private fun isAmazonHomePackage(name: String): Boolean {
        return name == "com.amazon.tv.launcher" ||
            name == "com.amazon.firetv.launcher" ||
            name == "com.amazon.tv.leanbacklauncher"
    }

    override fun onInterrupt() = Unit
}
