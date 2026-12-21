package com.hayalos.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemAccessAndRemoteTest {

    @Test
    fun systemAccessStateLabelsMatchTurkishUiContract() {
        assertEquals("Verildi", SystemAccessState.GRANTED.label)
        assertEquals("Verilmedi", SystemAccessState.DENIED.label)
        assertEquals("Cihaz tarafından desteklenmiyor", SystemAccessState.UNSUPPORTED.label)
    }

    @Test
    fun remoteTimingPolicyDefaultsAndClamping() {
        assertEquals(550L, RemoteTimingPolicy.DEFAULT_LONG_PRESS_MS)
        assertEquals(380L, RemoteTimingPolicy.DEFAULT_DOUBLE_PRESS_MS)
        assertEquals(650L, RemoteTimingPolicy.DEFAULT_MENU_DOUBLE_PRESS_MS)
        assertEquals(1200L, RemoteTimingPolicy.DEFAULT_BACK_ESCAPE_MS)

        assertEquals(350L, RemoteTimingPolicy.clampLongPress(100L))
        assertEquals(1800L, RemoteTimingPolicy.clampLongPress(5000L))
        assertEquals(200L, RemoteTimingPolicy.clampDoublePress(50L))
        assertEquals(900L, RemoteTimingPolicy.clampDoublePress(2000L))
        assertEquals(300L, RemoteTimingPolicy.clampMenuDoublePress(100L))
        assertEquals(1200L, RemoteTimingPolicy.clampMenuDoublePress(3000L))
        assertEquals(600L, RemoteTimingPolicy.clampBackEscape(100L))
        assertEquals(3000L, RemoteTimingPolicy.clampBackEscape(9000L))
    }

    @Test
    fun remoteTimingPolicyNextOptionCyclesSafely() {
        val options = RemoteTimingPolicy.LONG_PRESS_OPTIONS
        assertEquals(options.first(), RemoteTimingPolicy.nextOption(9999L, options))
        assertEquals(750L, RemoteTimingPolicy.nextOption(550L, options))
        assertEquals(options.first(), RemoteTimingPolicy.nextOption(options.last(), options))
    }

    @Test
    fun notificationStateStoreTracksReadUnreadMuteAndPruning() {
        val store = NotificationStateStore()
        val keys = listOf("a", "b", "b", "c", "")

        assertEquals(3, store.unreadCount(keys))
        assertFalse(store.isRead("a"))

        assertTrue(store.markRead("a"))
        assertTrue(store.isRead("a"))
        assertEquals(2, store.unreadCount(keys))

        store.markAllRead(listOf("a", "b", "c"))
        assertEquals(0, store.unreadCount(keys))

        store.removeKey("b")
        assertFalse(store.isRead("b"))
        assertEquals(1, store.unreadCount(keys))

        store.prune(setOf("a"))
        assertEquals(setOf("a"), store.readSnapshot())

        store.clearReadKeys()
        assertTrue(store.readSnapshot().isEmpty())

        assertFalse(store.isMuted("com.example.app"))
        assertTrue(store.toggleMute("com.example.app"))
        assertTrue(store.isMuted("com.example.app"))
        assertEquals(setOf("com.example.app"), store.mutedSnapshot())
        assertFalse(store.toggleMute("com.example.app"))
        assertFalse(store.isMuted("com.example.app"))
        assertFalse(store.toggleMute("   "))
    }
}
