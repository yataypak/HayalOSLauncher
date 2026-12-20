package com.hayalos.launcher

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HayTvPhoneRemotePermissionTest {

    @Test
    fun mapsCommandsToLeastPrivilegeScopes() {
        assertEquals("remote", HayTvPhoneRemote.requiredScopeForAction("up"))
        assertEquals("apps", HayTvPhoneRemote.requiredScopeForAction("apps"))
        assertEquals("apps", HayTvPhoneRemote.requiredScopeForAction("recent"))
        assertEquals("player", HayTvPhoneRemote.requiredScopeForAction("play_pause"))
        assertEquals("player", HayTvPhoneRemote.requiredScopeForAction("seek_forward"))
        assertEquals("player", HayTvPhoneRemote.requiredScopeForAction("channel_next"))
        assertEquals("player", HayTvPhoneRemote.requiredScopeForAction("item_prev"))
        assertEquals("player", HayTvPhoneRemote.requiredScopeForAction("subtitle_toggle"))
        assertEquals("player", HayTvPhoneRemote.requiredScopeForAction("audio_track"))
        assertEquals("player", HayTvPhoneRemote.requiredScopeForAction("sleep_timer"))
        assertEquals("remote", HayTvPhoneRemote.requiredScopeForAction("open_haytv"))
        assertEquals("remote", HayTvPhoneRemote.requiredScopeForAction("color_red"))
        assertEquals("remote", HayTvPhoneRemote.requiredScopeForAction("exit"))
        assertEquals("player", HayTvPhoneRemote.requiredScopeForAction("info"))
        assertEquals("player", HayTvPhoneRemote.requiredScopeForAction("favorite_toggle"))
        assertEquals("player", HayTvPhoneRemote.requiredScopeForAction("stop"))
        assertEquals("player", HayTvPhoneRemote.requiredScopeForAction("page_next"))
        assertEquals("player", HayTvPhoneRemote.requiredScopeForAction("subtitle_toggle"))
        assertEquals("player", HayTvPhoneRemote.requiredScopeForAction("audio_track"))
        assertEquals("player", HayTvPhoneRemote.requiredScopeForAction("sleep_timer"))
        assertEquals("remote", HayTvPhoneRemote.requiredScopeForAction("open_haytv"))
        assertEquals("remote", HayTvPhoneRemote.requiredScopeForAction("color_red"))
        assertEquals("remote", HayTvPhoneRemote.requiredScopeForAction("vol_up"))
        assertEquals("remote", HayTvPhoneRemote.requiredScopeForAction("vol_down"))
        assertEquals("player", HayTvPhoneRemote.requiredScopeForAction("mute"))
    }

    @Test
    fun numericKeysAndUnknownCommandsAreValidated() {
        for (digit in 0..9) {
            assertTrue(HayTvPhoneRemote.isAllowedRemoteAction("digit_$digit"))
            assertEquals("remote", HayTvPhoneRemote.requiredScopeForAction("digit_$digit"))
        }
        assertTrue(!HayTvPhoneRemote.isAllowedRemoteAction("digit_10"))
        assertTrue(!HayTvPhoneRemote.isAllowedRemoteAction("unknown"))
        assertTrue(HayTvPhoneRemote.isPlayerRemoteAction("sources"))
        assertTrue(!HayTvPhoneRemote.isPlayerRemoteAction("up"))
    }

    @Test
    fun expiresUnapprovedPairingSessionsAfterTwoMinutes() {
        val createdAt = 10_000L
        assertTrue(HayTvPhoneRemote.isPendingSessionExpired(createdAt, createdAt + 120_000L))
        assertTrue(!HayTvPhoneRemote.isPendingSessionExpired(createdAt, createdAt + 119_999L))
        assertTrue(!HayTvPhoneRemote.isPendingSessionExpired(createdAt + 1L, createdAt))
    }

    @Test
    fun ignoresUnknownPermissionScopes() {
        val safe = HayTvPhoneRemote.sanitizeApprovedScopes(
            setOf("remote", "screen", "unknown-admin", "execute")
        )
        assertEquals(setOf("remote", "screen"), safe)
        assertTrue("Unknown scopes must never be retained", safe.none { it.startsWith("unknown") || it == "execute" })
    }
}
