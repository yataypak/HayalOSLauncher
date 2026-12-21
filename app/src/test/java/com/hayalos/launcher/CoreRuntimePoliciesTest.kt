package com.hayalos.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreRuntimePoliciesTest {

    @Test
    fun performancePolicyResolvesProfilesAndBudgets() {
        assertEquals(PerfProfile.LIGHT, HayalPerformancePolicy.resolveProfile(lite = true, glass = 2, anim = true, safeMode = false))
        assertEquals(PerfProfile.LIGHT, HayalPerformancePolicy.resolveProfile(lite = false, glass = 2, anim = true, safeMode = true))
        assertEquals(PerfProfile.BALANCED, HayalPerformancePolicy.resolveProfile(lite = false, glass = 1, anim = true, safeMode = false))
        assertEquals(PerfProfile.HIGH, HayalPerformancePolicy.resolveProfile(lite = false, glass = 2, anim = true, safeMode = false))

        val light = HayalPerformancePolicy.budgetFor(PerfProfile.LIGHT)
        val balanced = HayalPerformancePolicy.budgetFor(PerfProfile.BALANCED)
        val high = HayalPerformancePolicy.budgetFor(PerfProfile.HIGH)
        assertTrue(light.coilMemoryPercent < balanced.coilMemoryPercent && balanced.coilMemoryPercent < high.coilMemoryPercent)
        assertTrue(light.coilDiskCacheMb < balanced.coilDiskCacheMb && balanced.coilDiskCacheMb < high.coilDiskCacheMb)
        assertEquals(0f, light.animationScale, 0.001f)
        assertFalse(light.allowImageCrossfade)
        assertTrue(high.allowImageCrossfade)

        val lowRamHigh = HayalPerformancePolicy.budgetFor(PerfProfile.HIGH, isLowRamDevice = true)
        assertTrue(lowRamHigh.coilDiskCacheMb < high.coilDiskCacheMb)
        assertFalse(lowRamHigh.allowImageCrossfade)

        val safe = HayalPerformancePolicy.budgetFor(PerfProfile.HIGH, safeMode = true)
        assertEquals(PerfProfile.LIGHT, safe.profile)
        assertEquals(0f, safe.animationScale, 0.001f)
        assertEquals(24L, safe.coilDiskCacheMb)
    }

    @Test
    fun displayScalePolicyClassifiesTvTabletAndPhone() {
        assertEquals(ScreenScaleClass.TV_4K, DisplayScalePolicy.resolve(3840, 2160, isTvDevice = true).scaleClass)
        assertEquals(ScreenScaleClass.TV_1440P, DisplayScalePolicy.resolve(2560, 1440, isTvDevice = true).scaleClass)
        assertEquals(ScreenScaleClass.TV_1080P, DisplayScalePolicy.resolve(1920, 1080, isTvDevice = true).scaleClass)
        assertEquals(ScreenScaleClass.TV_720P, DisplayScalePolicy.resolve(1280, 720, isTvDevice = true).scaleClass)
        assertEquals(ScreenScaleClass.TABLET, DisplayScalePolicy.resolve(1200, 1920, isTvDevice = false).scaleClass)
        assertEquals(ScreenScaleClass.PHONE_COMPACT, DisplayScalePolicy.resolve(1080, 2400, isTvDevice = false).scaleClass)
    }

    @Test
    fun focusMemoryStoreRestoresExactOrNearestValidItem() {
        val store = FocusMemoryStore()
        assertNull(store.resolveRestoreKey("movies", emptyList()))

        store.remember("movies", "m3", index = 2)
        assertEquals("m3", store.lastKey("movies"))
        assertEquals("m3", store.resolveRestoreKey("movies", listOf("m1", "m2", "m3", "m4")))
        // m3 kaldırılırsa kayıtlı indekse (2) göre en yakın geçerli öğe seçilir.
        assertEquals("m4", store.resolveRestoreKey("movies", listOf("m1", "m2", "m4")))
        assertEquals("m2", store.resolveRestoreKey("movies", listOf("m1", "m2")))

        store.clearSection("movies")
        assertNull(store.lastKey("movies"))
    }

    @Test
    fun focusKeyDeduplicatorSuppressesOnlyWithinWindow() {
        val dedup = FocusKeyDeduplicator(defaultWindowMs = 80L)
        assertTrue(dedup.shouldAccept("menu:82", nowMs = 1000L))
        assertFalse(dedup.shouldAccept("menu:82", nowMs = 1050L))
        assertTrue(dedup.shouldAccept("menu:82", nowMs = 1080L))
        assertTrue(dedup.shouldAccept("cast:up", nowMs = 1085L))
        dedup.reset()
        assertTrue(dedup.shouldAccept("menu:82", nowMs = 1085L))
    }

    @Test
    fun crashLoopPolicyTriggersOnlyOnRepeatedCrashesInsideWindow() {
        val now = 200_000L
        assertFalse(CrashLoopPolicy.shouldEnterSafeMode(listOf(now - 5_000L, now - 1_000L), now))
        assertTrue(CrashLoopPolicy.shouldEnterSafeMode(listOf(now - 90_000L, now - 30_000L, now), now))
        assertFalse(CrashLoopPolicy.shouldEnterSafeMode(listOf(now - 150_000L, now - 10_000L, now), now))

        val pruneNow = 2_000_000L
        val appended = CrashLoopPolicy.appendTimestamp("1000,1990000,1995000", pruneNow)
        assertEquals(listOf(1_990_000L, 1_995_000L, pruneNow), appended)
    }

    @Test
    fun backgroundTasksPreventConcurrentDuplicateExecution() {
        HayalBackgroundTasks.clearAll()
        assertTrue(HayalBackgroundTasks.tryStart("content_refresh", 10L))
        assertFalse(HayalBackgroundTasks.tryStart("content_refresh", 20L))
        assertTrue(HayalBackgroundTasks.tryStart("cloud_backup", 25L))
        assertEquals(listOf("cloud_backup", "content_refresh"), HayalBackgroundTasks.activeTasks())
        HayalBackgroundTasks.finish("content_refresh")
        assertFalse(HayalBackgroundTasks.isRunning("content_refresh"))
        assertTrue(HayalBackgroundTasks.tryStart("content_refresh", 30L))
        HayalBackgroundTasks.clearAll()
    }
}
