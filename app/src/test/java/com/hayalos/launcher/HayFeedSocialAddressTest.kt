package com.hayalos.launcher
import org.junit.Assert.*
import org.junit.Test

class HayFeedSocialAddressTest {
    @Test fun profileNormalization() {
        assertEquals("https://www.facebook.com/example",HayFeedSocialAddress.resolve("@example","Facebook"))
        assertEquals("https://www.facebook.com/example.news",HayFeedSocialAddress.resolve("example.news","Facebook"))
        assertEquals("https://mastodon.social/@example",HayFeedSocialAddress.resolve("@example@mastodon.social"))
        assertEquals("https://www.youtube.com/@example",HayFeedSocialAddress.resolve("example","YouTube"))
        assertEquals("https://bsky.app/profile/example.bsky.social",HayFeedSocialAddress.resolve("example.bsky.social","Bluesky"))
        assertEquals("https://mastodon.social/@example",HayFeedSocialAddress.resolve("@example@mastodon.social","Mastodon"))
        assertTrue(HayFeedSocialAddress.isPostFor("https://www.facebook.com/example","https://www.facebook.com/example/posts/123"))
        assertFalse(HayFeedSocialAddress.isPostFor("https://www.facebook.com/example","https://www.facebook.com/other/posts/123"))
        assertTrue(HayFeedSocialAddress.isDirectMedia("https://example.org/video.m3u8?token=abc"))
        assertFalse(HayFeedSocialAddress.isDirectMedia("https://example.org/"))
    }
}
