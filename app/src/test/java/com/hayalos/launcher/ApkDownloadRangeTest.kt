package com.hayalos.launcher

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApkDownloadRangeTest {
    @Test
    fun exactRangesAreAccepted() {
        assertTrue(HayalUpdateManager.matchesApkRange("bytes 0-0/100", 0, 0, 100))
        assertTrue(HayalUpdateManager.matchesApkRange("bytes 50-99/100", 50, 99, 100))
        assertTrue(HayalUpdateManager.matchesApkRange("bytes 0-49/100", 0, 49, 100))
    }

    @Test
    fun wrongOrUnknownRangesAreRejected() {
        assertFalse(HayalUpdateManager.matchesApkRange(null, 50, 99, 100))
        assertFalse(HayalUpdateManager.matchesApkRange("bytes 0-99/100", 50, 99, 100))
        assertFalse(HayalUpdateManager.matchesApkRange("bytes 50-98/100", 50, 99, 100))
        assertFalse(HayalUpdateManager.matchesApkRange("bytes 50-99/101", 50, 99, 100))
        assertFalse(HayalUpdateManager.matchesApkRange("bytes 50-99/*", 50, 99, 100))
    }
}
