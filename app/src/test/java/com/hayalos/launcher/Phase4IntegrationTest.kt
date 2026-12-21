package com.hayalos.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest

class Phase4IntegrationTest {

    @Test
    fun discreteDeduplicatedActionNeverSuppressesRapidDirectionalOrMediaKeys() {
        val rapidKeys = listOf(
            "up", "down", "left", "right", "ok", "vol_up", "vol_down",
            "channel_next", "channel_prev", "seek_forward", "seek_back",
            "digit_0", "digit_5", "axis_l_50_0"
        )
        rapidKeys.forEach { action ->
            assertFalse("Hızlı tuş bastırılmamalı: $action", isDiscreteDeduplicatedAction(action))
        }
        val discrete = listOf("menu", "home", "back", "recent", "settings", "apps", "search", "mute", "play_pause")
        discrete.forEach { action ->
            assertTrue("Yinelenen modal/toggle tuşu engellenmeli: $action", isDiscreteDeduplicatedAction(action))
        }
    }

    @Test
    fun focusMemoryStorePersistsAndClearsScrollAnchors() {
        val store = FocusMemoryStore()
        assertEquals(ScrollAnchor(0, 0), store.restoreScroll("tv_shelf"))

        store.rememberScroll("tv_shelf", index = 7, offset = 42)
        assertEquals(ScrollAnchor(7, 42), store.restoreScroll("tv_shelf"))

        store.clearSection("tv_shelf")
        assertEquals(ScrollAnchor(0, 0), store.restoreScroll("tv_shelf"))
    }

    @Test
    fun backgroundTasksAutoExpireStaleLocksAndSupportCancel() {
        HayalBackgroundTasks.clearAll()
        assertTrue(HayalBackgroundTasks.tryStart("cloud_backup", nowMs = 1_000L, staleAfterMs = 60_000L))
        assertFalse(HayalBackgroundTasks.tryStart("cloud_backup", nowMs = 20_000L, staleAfterMs = 60_000L))
        assertFalse(HayalBackgroundTasks.isStale("cloud_backup", nowMs = 20_000L, staleAfterMs = 60_000L))

        assertTrue(HayalBackgroundTasks.isStale("cloud_backup", nowMs = 62_000L, staleAfterMs = 60_000L))
        assertTrue(HayalBackgroundTasks.tryStart("cloud_backup", nowMs = 62_000L, staleAfterMs = 60_000L))

        HayalBackgroundTasks.cancel("cloud_backup")
        assertFalse(HayalBackgroundTasks.isRunning("cloud_backup"))
        HayalBackgroundTasks.clearAll()
    }

    @Test
    fun performancePolicyGatesLivePreviewsAppropriately() {
        assertFalse(HayalPerformancePolicy.allowPreview(PerfProfile.LIGHT, safeMode = false))
        assertFalse(HayalPerformancePolicy.allowPreview(PerfProfile.HIGH, safeMode = true))
        assertTrue(HayalPerformancePolicy.allowPreview(PerfProfile.BALANCED, safeMode = false))
        assertTrue(HayalPerformancePolicy.allowPreview(PerfProfile.HIGH, safeMode = false))
    }

    @Test
    fun driveClientNeverFakesAuthAndParsesAppDataJson() {
        val unconfigured = HayalDriveClient(DriveApiConfig())
        assertEquals(DriveAuthState.NOT_CONFIGURED, unconfigured.authState("fake-token"))
        assertTrue(unconfigured.listBackups("fake-token").isFailure)

        val configured = HayalDriveClient(DriveApiConfig(oauthClientId = "test-client-id.apps.googleusercontent.com"))
        assertEquals(DriveAuthState.NEEDS_SIGN_IN, configured.authState(""))
        assertEquals(DriveAuthState.READY, configured.authState("valid-looking-token"))

        val parsed = configured.parseFilesJson(
            """{"files":[{"id":"12345678abcd","name":"HayalOS-20261220.json","size":"2048","modifiedTime":"2026-12-20T12:00:00Z"},{"id":"","name":"bad"}]}"""
        )
        assertEquals(1, parsed.size)
        assertEquals("12345678abcd", parsed[0].id)
        assertEquals(2048L, parsed[0].sizeBytes)
        assertEquals(false, HayalCastProtocol.readiness().ready)
    }

    @Test
    fun redactSensitiveDiagnosticsScrubsOAuthSecretsAndUserPaths() {
        val sample = """
            oauth=ya29.abc&refresh_token=1//0gXYZ&client_secret=super-secret
            {"accessToken":"tok-1","refreshToken":"tok-2","clientSecret":"sec-3"}
            path=/data/user/0/com.hayalos.launcher/files/iptv_secret.json
            ext=/storage/emulated/0/Download/yedek.json
        """.trimIndent()
        val out = redactSensitiveDiagnostics(sample)
        assertFalse(out.contains("ya29.abc"))
        assertFalse(out.contains("1//0gXYZ"))
        assertFalse(out.contains("super-secret"))
        assertFalse(out.contains("tok-1"))
        assertFalse(out.contains("tok-2"))
        assertFalse(out.contains("sec-3"))
        assertFalse(out.contains("iptv_secret.json"))
        assertFalse(out.contains("yedek.json"))
        assertTrue(out.contains("[GİZLENDİ]"))
    }

    @Test
    fun componentSha256AndApiCompatibilityChecksWork() {
        val tmp = File.createTempFile("hayal_sha_test", ".bin")
        try {
            val content = "hayalos-component-integrity-test".toByteArray(Charsets.UTF_8)
            tmp.writeBytes(content)
            val expected = MessageDigest.getInstance("SHA-256")
                .digest(content)
                .joinToString("") { "%02x".format(it) }
            assertTrue(HayalComponents.verifySha256(tmp, expected))
            assertFalse(HayalComponents.verifySha256(tmp, "0".repeat(64)))
            assertFalse(HayalComponents.verifySha256(tmp, "not-a-sha256"))
        } finally {
            tmp.delete()
        }
        assertTrue(HayalComponents.isApiCompatible(minApi = 26, maxApi = 36, sdkInt = 33))
        assertFalse(HayalComponents.isApiCompatible(minApi = 29, maxApi = 36, sdkInt = 26))
        assertFalse(HayalComponents.isApiCompatible(minApi = 26, maxApi = 32, sdkInt = 34))
    }
}
