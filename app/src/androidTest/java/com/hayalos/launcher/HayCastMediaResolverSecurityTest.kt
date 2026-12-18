package com.hayalos.launcher

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HayCastMediaResolverSecurityTest {

    @Test
    fun blocksLoopbackPrivateAndLinkLocalDestinations() {
        listOf(
            "http://127.0.0.1",
            "http://10.0.0.8",
            "http://172.16.0.1",
            "http://192.168.1.1",
            "http://169.254.169.254",
            "http://100.64.0.1",
            "http://[fc00::1]",
            "http://[fe80::1]",
            "http://[::ffff:127.0.0.1]",
            "http://[2001:db8::1]",
            "http://localhost",
            "http://router.local"
        ).forEach { url ->
            assertFalse("Private destination must be rejected: $url", HayCastMediaResolver.isPublicDestination(url))
        }
    }

    @Test
    fun allowsPublicIpv4Destinations() {
        assertTrue(HayCastMediaResolver.isPublicDestination("https://1.1.1.1"))
        assertTrue(HayCastMediaResolver.isPublicDestination("https://8.8.8.8"))
    }
    @Test
    fun recognizesPublicAudioAndVideoFilesButNotPageOrImageUrls() {
        listOf("https://8.8.8.8/music.mp3", "https://8.8.8.8/track.m4a",
            "https://8.8.8.8/live.aac", "https://8.8.8.8/radio.ogg",
            "https://8.8.8.8/voice.wav", "https://8.8.8.8/lossless.flac",
            "https://8.8.8.8/movie.mp4", "https://8.8.8.8/live.m3u8").forEach { url ->
            assertTrue("Supported public media must be recognized: $url", HayCastMediaResolver.isDirectVideo(url))
        }
        listOf("https://8.8.8.8/watch", "https://8.8.8.8/poster.jpg").forEach { url ->
            assertFalse("A page or image must not be treated as playable media: $url", HayCastMediaResolver.isDirectVideo(url))
        }
    }

}
