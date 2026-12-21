package com.hayalos.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemDiagnosticsAndCodecTest {

    @Test
    fun remoteTimingPolicyRepeatRateDefaultsAndClamping() {
        assertEquals(180L, RemoteTimingPolicy.DEFAULT_REPEAT_MS)
        assertEquals(listOf(100L, 140L, 180L, 250L, 350L), RemoteTimingPolicy.REPEAT_OPTIONS)
        assertEquals(80L, RemoteTimingPolicy.clampRepeatMs(20L))
        assertEquals(500L, RemoteTimingPolicy.clampRepeatMs(900L))
        assertEquals(250L, RemoteTimingPolicy.clampRepeatMs(250L))
    }

    @Test
    fun formatUsageDurationTurkishFormatsAllRanges() {
        assertEquals("kayıt yok", formatUsageDurationTurkish(0L))
        assertEquals("kayıt yok", formatUsageDurationTurkish(-500L))
        assertEquals("< 1 dk", formatUsageDurationTurkish(15_000L))
        assertEquals("5 dk", formatUsageDurationTurkish(5L * 60_000L))
        assertEquals("2 sa", formatUsageDurationTurkish(2L * 3_600_000L))
        assertEquals("1 sa 35 dk", formatUsageDurationTurkish(95L * 60_000L))
    }

    @Test
    fun redactSensitiveDiagnosticsScrubsSecretsAndPreservesNormalText() {
        val sample = """
            Hata: Sunucu bağlantısı koptu
            Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.abc.def
            URL: https://iptvUser:superSecret@stream.example.com:8080/live?username=ali&password=gizli123&token=tok999&api_key=k42
            JSON: {"apiKey":"my-json-secret","pairCode":"123456","model":"MiBox"}
        """.trimIndent()

        val redacted = redactSensitiveDiagnostics(sample)

        assertFalse(redacted.contains("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9"))
        assertFalse(redacted.contains("iptvUser:superSecret"))
        assertFalse(redacted.contains("gizli123"))
        assertFalse(redacted.contains("tok999"))
        assertFalse(redacted.contains("k42"))
        assertFalse(redacted.contains("my-json-secret"))
        assertFalse(redacted.contains("123456"))
        assertTrue(redacted.contains("[GİZLENDİ]"))
        assertTrue(redacted.contains("Hata: Sunucu bağlantısı koptu"))
        assertTrue(redacted.contains("\"model\":\"MiBox\""))
    }

    @Test
    fun remoteProfileCodecRoundTripsAndValidatesInput() {
        val original = RemoteProfileSnapshot(
            version = 1,
            profile = "mi_box",
            longPressMs = 750L,
            doublePressMs = 450L,
            menuDoublePressMs = 800L,
            backEscapeMs = 1500L,
            repeatMs = 140L,
            customLabels = mapOf("82" to "Menü", "invalid" to "Yoksay"),
            mappings = mapOf(
                "remote_82_short" to "hayal:all_apps",
                "bad_key" to "hayal:home"
            ),
            combos = mapOf(
                "remote_combo_24_25" to "hayal:settings",
                "not_a_combo" to "hayal:home"
            )
        )

        val encoded = RemoteProfileCodec.encode(original)
        val decoded = RemoteProfileCodec.decode(encoded).getOrThrow()

        assertEquals("mi_box", decoded.profile)
        assertEquals(750L, decoded.longPressMs)
        assertEquals(450L, decoded.doublePressMs)
        assertEquals(800L, decoded.menuDoublePressMs)
        assertEquals(1500L, decoded.backEscapeMs)
        assertEquals(140L, decoded.repeatMs)
        assertEquals(mapOf("82" to "Menü"), decoded.customLabels)
        assertEquals(mapOf("remote_82_short" to "hayal:all_apps"), decoded.mappings)
        assertEquals(mapOf("remote_combo_24_25" to "hayal:settings"), decoded.combos)
    }

    @Test
    fun remoteProfileCodecClampsOutOfRangeValuesAndRejectsMalformedJson() {
        val outOfRangeJson = """
            {"version":99,"profile":"","longPressMs":10,"doublePressMs":9999,"menuDoublePressMs":5,"backEscapeMs":99999,"repeatMs":1}
        """.trimIndent()
        val parsed = RemoteProfileCodec.decode(outOfRangeJson).getOrThrow()

        assertEquals(2, parsed.version)
        assertEquals("android_tv", parsed.profile)
        assertEquals(350L, parsed.longPressMs)
        assertEquals(900L, parsed.doublePressMs)
        assertEquals(300L, parsed.menuDoublePressMs)
        assertEquals(3000L, parsed.backEscapeMs)
        assertEquals(80L, parsed.repeatMs)

        assertTrue(RemoteProfileCodec.decode("not json").isFailure)
        assertTrue(RemoteProfileCodec.decode("[]").isFailure)
    }
}
