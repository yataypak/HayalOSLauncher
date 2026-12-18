package com.hayalos.launcher

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HayTvHomeIndexTest {
    @Test
    fun largeCatalogKeepsEveryEntryAndSupportsLastPage() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val index = HayTvHomeIndex.get(context)
        val id = "catalog-test-" + java.util.UUID.randomUUID()
        val source = IptvSource(id = id, name = "Test", type = "m3u", address = "https://example.invalid/list.m3u")
        try {
            index.replaceSource(source, (0..100_000).asSequence().map { n ->
                IptvEntry(id = "item-$n", name = "Item $n", streamUrl = "", group = "Test", kind = "live")
            })
            assertEquals(100_001L, index.count(id))
            assertEquals(100_001L, index.count(id, "live"))
            val last = index.page(sourceId = id, offset = 100_000, limit = 100)
            assertEquals(listOf("item-100000"), last.map { it.id })
            assertTrue(index.page(sourceId = id, offset = 100_001).isEmpty())
            index.replaceSource(source, sequenceOf(IptvEntry(id = "replacement", name = "New", streamUrl = "", group = "Test", kind = "movie")))
            assertEquals(1L, index.count(id))
            assertEquals(0L, index.count(id, "live"))
            assertEquals("replacement", index.page(sourceId = id).single().id)
        } finally {
            index.removeSource(id)
        }
    }
}
