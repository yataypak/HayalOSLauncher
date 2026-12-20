package com.hayalos.launcher
import org.junit.Assert.*
import org.junit.Test

class HayFeedSourceCatalogTest {
    @Test fun typedAddresses() {
        assertEquals("https://www.facebook.com/groups/example",HayFeedSourceCatalog.resolve("example","Facebook","Grup"))
        assertEquals("https://www.reddit.com/r/android",HayFeedSourceCatalog.resolve("android","Reddit","Topluluk"))
        assertEquals("https://www.youtube.com/watch?v=abcdefghijk",HayFeedSourceCatalog.resolve("abcdefghijk","YouTube","Video"))
        assertEquals("https://www.linkedin.com/company/example",HayFeedSourceCatalog.resolve("example","LinkedIn","Sayfa / şirket"))
        assertTrue(HayFeedSourceCatalog.resolve("teknoloji","Google Haberler","Arama konusu").contains("rss/search?q=teknoloji"))
        assertTrue(HayFeedSocialAddress.isPostFor("https://www.facebook.com/groups/test","https://www.facebook.com/groups/test/posts/123"))
        assertFalse(HayFeedSocialAddress.isPostFor("https://www.facebook.com/groups/test","https://www.facebook.com/groups/other/posts/123"))
    }
    @Test fun rejectedInputs() {
        assertTrue(runCatching{HayFeedSourceCatalog.resolve("random","Facebook","Gönderi / video")}.isFailure)
        assertTrue(runCatching{HayFeedSourceCatalog.resolve("file:///etc/passwd","Web sitesi","Bağlantı")}.isFailure)
    }
}
