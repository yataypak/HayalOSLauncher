package com.hayalos.launcher

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class IptvParsingInstrumentationTest {

    @Test
    fun parsesM3uMetadataAndResolvesRelativeStreamUrls() {
        val playlist = """
            #EXTM3U
            #EXTINF:-1 tvg-id="channel.one" tvg-logo="https://img.example/logo.png" group-title="Haber",Kanal Bir
            streams/channel-one.m3u8
        """.trimIndent()

        val entries = IptvRepository.parsePlaylistForTest(
            playlist,
            "https://iptv.example/lists/turkey/main.m3u"
        )

        assertEquals(1, entries.size)
        assertEquals("Kanal Bir", entries.single().name)
        assertEquals("channel.one", entries.single().epgId)
        assertEquals("https://iptv.example/lists/turkey/streams/channel-one.m3u8", entries.single().streamUrl)
        assertEquals("https://img.example/logo.png", entries.single().logo)
    }

    @Test
    fun identifiesVodHlsManifestAsSingleMovieItem() {
        val manifest = """
            #EXTM3U
            #EXT-X-VERSION:3
            #EXT-X-TARGETDURATION:8
            #EXT-X-PLAYLIST-TYPE:VOD
            #EXTINF:8,
            segment-001.ts
            #EXT-X-ENDLIST
        """.trimIndent()

        val entries = IptvRepository.parsePlaylistForTest(
            manifest,
            "https://media.example/movie/index.m3u8"
        )

        assertEquals(1, entries.size)
        assertEquals("movie", entries.single().kind)
        assertEquals("https://media.example/movie/index.m3u8", entries.single().streamUrl)
    }

    @Test
    fun rejectsAnHlsManifestWithoutDirectHttpAddress() {
        val manifest = """
            #EXTM3U
            #EXT-X-TARGETDURATION:8
            #EXTINF:8,
            segment.ts
        """.trimIndent()

        val failure = runCatching {
            IptvRepository.parsePlaylistForTest(manifest)
        }.exceptionOrNull()

        assertTrue(failure is IllegalArgumentException)
    }

    @Test
    fun parsesXmltvProgramsWithSourceIdentityAndValidTimes() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <tv>
              <channel id="channel.one"><display-name>Kanal Bir</display-name></channel>
              <programme start="20261218090000 +0000" stop="20261218100000 +0000" channel="channel.one">
                <title>Sabah Haberleri</title>
              </programme>
              <programme start="20261218100000 +0000" stop="20261218093000 +0000" channel="channel.one">
                <title>Geçersiz Süre</title>
              </programme>
            </tv>
        """.trimIndent()

        val programs = IptvRepository.parseXmlTvPrograms(xml, "source-test")

        assertEquals(1, programs.size)
        assertEquals("Sabah Haberleri", programs.single().title)
        assertEquals("channel.one", programs.single().channelId)
        assertEquals("source-test", programs.single().sourceId)
        assertTrue(programs.single().endMillis > programs.single().startMillis)
    }

    @Test
    fun ignoresXmltvProgramWithoutTitleOrChannel() {
        val xml = """
            <tv>
              <programme start="20261218090000 +0000" stop="20261218100000 +0000" channel="">
                <title>Kanalsız</title>
              </programme>
              <programme start="20261218090000 +0000" stop="20261218100000 +0000" channel="channel.two">
              </programme>
            </tv>
        """.trimIndent()

        val programs = IptvRepository.parseXmlTvPrograms(xml, "source-test")

        assertFalse(programs.any { it.title == "Kanalsız" })
        assertTrue(programs.isEmpty())
    }

    @Test
    fun nexusEpgMatchesChannelIdsAndKeepsSourceId() {
        val channel = IptvEntry(
            id = "trt-1",
            name = "TRT 1",
            streamUrl = "https://stream.example/trt1.m3u8",
            epgId = "trt1"
        )
        val xml = """
            <tv>
              <channel id="trt1"><display-name>TRT 1</display-name></channel>
              <programme start="20261218090000 +0000" stop="20261218100000 +0000" channel="trt1">
                <title>Haber</title>
              </programme>
            </tv>
        """.trimIndent()

        val programs = IptvNexusCatalog.parseGuideForTest(xml, listOf(channel), "nexus-source")

        assertEquals(1, programs.size)
        assertEquals("trt1", programs.single().channelId)
        assertEquals("nexus-source", programs.single().sourceId)
    }

    @Test
    fun nexusEpgCanMatchByNormalizedChannelNameWhenIdsDiffer() {
        val channel = IptvEntry(
            id = "now-tv",
            name = "NOW HD",
            streamUrl = "https://stream.example/now.m3u8",
            epgId = "now"
        )
        val xml = """
            <tv>
              <channel id="provider-channel-42"><display-name>NOW TV HD</display-name></channel>
              <programme start="20261218100000 +0000" stop="20261218110000 +0000" channel="provider-channel-42">
                <title>Gündem</title>
              </programme>
            </tv>
        """.trimIndent()

        val programs = IptvNexusCatalog.parseGuideForTest(xml, listOf(channel), "user-source", matchByName = true)

        assertEquals(1, programs.size)
        assertEquals("now", programs.single().channelId)
        assertEquals("user-source", programs.single().sourceId)
    }

    @Test
    fun parsesLargeFlatJsonCatalogWithoutDroppingEntries() {
        val json = buildString {
            append('[')
            repeat(100_001) { i ->
                if (i > 0) append(',')
                append("{\"name\":\"Kanal ")
                append(i)
                append("\",\"type\":\"live\",\"url\":\"https://stream.example/live/")
                append(i)
                append(".m3u8\"}")
            }
            append(']')
        }
        val entries = IptvRepository.parsePlaylistForTest(json)
        assertEquals(100_001, entries.size)
        assertEquals("Kanal 100000", entries.last().name)
        assertEquals("https://stream.example/live/100000.m3u8", entries.last().streamUrl)
    }

    @Test
    fun rejectsTruncatedJsonWithoutReturningPartialCatalog() {
        val broken = "[{\"name\":\"Kanal\",\"url\":\"https://stream.example/live/1.m3u8\"},"
        assertTrue(runCatching { IptvRepository.parsePlaylistForTest(broken) }.isFailure)
    }

    @Test
    fun seriesWithUnnumberedEpisodeHasOneParentAndOnePlayableEpisode() {
        val json = """[{"name":"Örnek Dizi","kind":"series","url":"https://stream.example/series/sample.mp4"}]"""
        val entries = IptvRepository.parsePlaylistForTest(json)
        assertEquals(2, entries.size)
        assertEquals(1, entries.count { it.kind == "series" && it.streamUrl.isBlank() })
        assertEquals(1, entries.count { it.kind == "episode" && it.streamUrl.isNotBlank() })
    }

    @Test
    fun sourceCatalogCacheRoundTripsEncryptedStreamMetadata() {
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val sourceId = "instrumentation-cache-${System.nanoTime()}"
        val entry = IptvEntry(
            id = "cache-channel",
            name = "Önbellek Kanalı",
            streamUrl = "https://secure.example/live/index.m3u8",
            group = "Haber",
            kind = "live",
            epgId = "cache.epg",
            sourceId = sourceId
        )

        val entries = List(5001) { i -> entry.copy(id = "cache-channel-$i") }
        IptvVault.saveCatalogCache(context, sourceId, entries)
        val restored = IptvVault.loadCatalogCache(context, sourceId)

        assertEquals(5001, restored.size)
        assertEquals(entries.last().id, restored.last().id)
        assertEquals(entry.name, restored.last().name)
        assertEquals(entry.streamUrl, restored.last().streamUrl)
        assertEquals(sourceId, restored.last().sourceId)

        context.getSharedPreferences("hayalos_iptv_secure", android.content.Context.MODE_PRIVATE)
            .edit().remove("catalog_cache_" + sourceId.hashCode()).apply()
    }
}
