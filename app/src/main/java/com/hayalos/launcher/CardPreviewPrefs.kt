package com.hayalos.launcher

import android.content.Context

/** Persistent controls for card previews; preview playback remains muted by design. */
internal class CardPreviewPrefs(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("hayalos_card_previews", Context.MODE_PRIVATE)

    fun trailersEnabled(): Boolean = prefs.getBoolean("trailers_enabled", true)
    fun liveEnabled(): Boolean = prefs.getBoolean("live_enabled", true)
    fun lowDataMode(): Boolean = prefs.getBoolean("low_data", false)
    fun delayMs(): Long = prefs.getLong("delay_ms", 500L).coerceIn(250L, 2_000L)

    fun setTrailersEnabled(value: Boolean) { prefs.edit().putBoolean("trailers_enabled", value).apply() }
    fun setLiveEnabled(value: Boolean) { prefs.edit().putBoolean("live_enabled", value).apply() }
    fun setLowDataMode(value: Boolean) { prefs.edit().putBoolean("low_data", value).apply() }

    fun cycleDelay(): Long {
        val options = listOf(350L, 500L, 800L, 1_200L, 1_600L)
        val current = delayMs()
        val next = options[(options.indexOf(current).coerceAtLeast(-1) + 1) % options.size]
        prefs.edit().putLong("delay_ms", next).apply()
        return next
    }
}
