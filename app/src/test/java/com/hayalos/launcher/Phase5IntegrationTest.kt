package com.hayalos.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicBoolean

class Phase5IntegrationTest {

    @Test
    fun recordingTaskNeverExpiresAsStaleWhileRefreshDoes() {
        HayalBackgroundTasks.clearAll()
        try {
            val t0 = 1_000_000L
            assertTrue(HayalBackgroundTasks.tryStart("rec_1", TaskKind.RECORDING, nowMs = t0))
            assertTrue(HayalBackgroundTasks.tryStart("ref_1", TaskKind.REFRESH, nowMs = t0))

            // 2 saat sonra kayıt hâlâ geçerli ve yeni kayıt girişimi engellenmeli.
            val twoHoursLater = t0 + 2L * 3_600_000L
            assertFalse(HayalBackgroundTasks.isStale("rec_1", nowMs = twoHoursLater))
            assertFalse(HayalBackgroundTasks.tryStart("rec_1", TaskKind.RECORDING, nowMs = twoHoursLater))

            // Yenileme görevi ise 10 dk eşiğini geçtiği için bayat sayılıp yeniden başlatılabilmeli.
            assertTrue(HayalBackgroundTasks.isStale("ref_1", nowMs = twoHoursLater))
            assertTrue(HayalBackgroundTasks.tryStart("ref_1", TaskKind.REFRESH, nowMs = twoHoursLater))
        } finally {
            HayalBackgroundTasks.clearAll()
        }
    }

    @Test
    fun backgroundTaskCancelInvokesCallback() {
        HayalBackgroundTasks.clearAll()
        try {
            val canceled = AtomicBoolean(false)
            assertTrue(
                HayalBackgroundTasks.tryStart(
                    taskId = "dl_book",
                    kind = TaskKind.DOWNLOAD,
                    onCancel = { canceled.set(true) }
                )
            )
            assertTrue(HayalBackgroundTasks.cancel("dl_book"))
            assertTrue(canceled.get())
            assertFalse(HayalBackgroundTasks.isRunning("dl_book"))
            assertFalse(HayalBackgroundTasks.cancel("dl_book"))
        } finally {
            HayalBackgroundTasks.clearAll()
        }
    }

    @Test
    fun crashLoopPolicyDistinguishesRealCrashesAndPreventsSafeModeLoop() {
        // Android ApplicationExitInfo: 4=CRASH, 5=CRASH_NATIVE, 6=ANR, 7=INIT_FAILURE
        assertTrue(CrashLoopPolicy.isRealCrashExitReason(4))
        assertTrue(CrashLoopPolicy.isRealCrashExitReason(5))
        assertTrue(CrashLoopPolicy.isRealCrashExitReason(6))
        assertTrue(CrashLoopPolicy.isRealCrashExitReason(7))
        // Normal çıkış / kullanıcı / düşük RAM / izin değişikliği
        assertFalse(CrashLoopPolicy.isRealCrashExitReason(1))
        assertFalse(CrashLoopPolicy.isRealCrashExitReason(3))
        assertFalse(CrashLoopPolicy.isRealCrashExitReason(8))
        assertFalse(CrashLoopPolicy.isRealCrashExitReason(10))

        val now = 200_000L
        val threeCrashes = listOf(now - 50_000L, now - 25_000L, now - 5_000L)
        assertTrue(CrashLoopPolicy.canEnterSafeMode(threeCrashes, now, alreadyInSafeMode = false))
        assertFalse(CrashLoopPolicy.canEnterSafeMode(threeCrashes, now, alreadyInSafeMode = true))
    }

    @Test
    fun displayScaleMetricsScaleAcrossScreenClasses() {
        val phone = DisplayScalePolicy.resolve(1080, 2400, isTvDevice = false)
        val tablet = DisplayScalePolicy.resolve(1600, 2560, isTvDevice = false)
        val tv720 = DisplayScalePolicy.resolve(1280, 720, isTvDevice = true)
        val tv1080 = DisplayScalePolicy.resolve(1920, 1080, isTvDevice = true)
        val tv1440 = DisplayScalePolicy.resolve(2560, 1440, isTvDevice = true)
        val tv4k = DisplayScalePolicy.resolve(3840, 2160, isTvDevice = true)

        assertTrue(phone.dialogMaxWidthDp < tv1080.dialogMaxWidthDp)
        assertTrue(tv720.dockHeightDp < tv1080.dockHeightDp)
        assertTrue(tv1080.dockHeightDp < tv1440.dockHeightDp)
        assertTrue(tv1440.dockHeightDp < tv4k.dockHeightDp)
        assertTrue(tablet.safeHorizontalPaddingDp >= phone.safeHorizontalPaddingDp)
        assertTrue(tv4k.shelfHeaderSp > tv720.shelfHeaderSp)
    }

    @Test
    fun driveQuotaParserHandlesValidAndMalformedJson() {
        val client = HayalDriveClient()
        val ok = """{"storageQuota":{"limit":"16106127360","usage":"1073741824"}}"""
        val quota = client.parseQuotaJson(ok)
        assertEquals(16106127360L, quota?.limitBytes)
        assertEquals(1073741824L, quota?.usageBytes)
        assertEquals(15032385536L, quota?.freeBytes)

        assertNull(client.parseQuotaJson("not-json"))
        assertNull(client.parseQuotaJson("{}"))
        assertTrue(client.readQuota("tok").isFailure)
    }

    @Test
    fun castReadinessRemainsHonestAndSupportsCoreMimeTypes() {
        val unconfigured = HayalCastProtocol.readiness()
        assertFalse(unconfigured.ready)
        assertTrue(HayalCastProtocol.supportedMediaMimeTypes.contains("video/mp4"))
        assertTrue(HayalCastProtocol.supportedMediaMimeTypes.contains("application/x-mpegURL"))
        assertTrue(HayalCastProtocol.supportedMediaMimeTypes.contains("audio/mpeg"))
        assertTrue(HayalCastProtocol.readiness(receiverAppId = "ABCD1234", sdkBundled = true).ready)
    }
}
