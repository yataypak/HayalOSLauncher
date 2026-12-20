package com.hayalos.launcher

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * En yeni yükleme tarihine göre YouTube fragmanını arar. Sonuçlar kısa süreli önbelleğe
 * alınır; her odak değişiminde yeniden ağ isteği yapılmaz.
 */
internal object HayalTrailerRepository {
    private const val PREFS = "hayalos_trailer_cache"
    private const val CACHE_MS = 6L * 60L * 60L * 1000L
    private const val MISS_CACHE_MS = 45L * 60L * 1000L

    fun findLatestTrailer(context: Context, title: String, kind: String): String? {
        val clean = title.trim().take(120)
        if (clean.length < 2) return null
        val key = "trailer_${kind}_${clean.lowercase(java.util.Locale.ROOT).hashCode()}"
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val savedAt = prefs.getLong(key + "_at", 0L)
        val cached = prefs.getString(key, null)
        if (cached != null && now - savedAt in 0..(if (cached == "!") MISS_CACHE_MS else CACHE_MS)) {
            return cached.takeUnless { it == "!" }
        }

        val query = if (kind == "series") "$clean official series trailer fragman" else "$clean official movie trailer fragman"
        val encoded = URLEncoder.encode(query, Charsets.UTF_8.name())
        val connection = (URL("https://www.youtube.com/results?search_query=$encoded&sp=CAI%3D").openConnection() as HttpURLConnection)
        val videoId = try {
            connection.connectTimeout = 6500
            connection.readTimeout = 8500
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120.0 Mobile Safari/537.36")
            connection.setRequestProperty("Accept-Language", "tr-TR,tr;q=0.9,en;q=0.7")
            if (connection.responseCode !in 200..299) null else {
                val html = connection.inputStream.bufferedReader().use { it.readText() }
                val idPattern = Regex("\"videoId\"\\s*:\\s*\"([A-Za-z0-9_-]{11})\"")
                idPattern.findAll(html).take(35).firstNotNullOfOrNull { match ->
                    val start = (match.range.first - 1200).coerceAtLeast(0)
                    val end = (match.range.last + 2200).coerceAtMost(html.length)
                    val contextText = html.substring(start, end)
                    if (contextText.contains("trailer", true) || contextText.contains("fragman", true) || contextText.contains("teaser", true)) {
                        match.groupValues[1]
                    } else null
                }
            }
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }

        runCatching {
            prefs.edit().putString(key, videoId ?: "!").putLong(key + "_at", now).apply()
        }
        return videoId
    }
}

/** Yalnızca kart odaktayken/üzerindeyken sessiz fragman oynatır; ayrılınca view serbest bırakılır. */
@Composable
internal fun SilentYouTubeTrailerPreview(videoId: String, modifier: Modifier = Modifier) {
    val token = remember(videoId) { Any() }
    androidx.compose.runtime.LaunchedEffect(token) { CardPreviewCoordinator.claim(token) }
    DisposableEffect(token) { onDispose { CardPreviewCoordinator.release(token) } }
    if (CardPreviewCoordinator.isActive(token)) {
        val lifecycleOwner = LocalLifecycleOwner.current
        val playerViewState = remember(videoId) { mutableStateOf<YouTubePlayerView?>(null) }
        val playerState = remember(videoId) { mutableStateOf<YouTubePlayer?>(null) }
    
        AndroidView(
            modifier = modifier,
            factory = { viewContext ->
                YouTubePlayerView(viewContext).apply {
                    enableAutomaticInitialization = false
                    isFocusable = false
                    isFocusableInTouchMode = false
                    keepScreenOn = false
                    lifecycleOwner.lifecycle.addObserver(this)
                    val options = IFramePlayerOptions.Builder(viewContext)
                        .controls(0)
                        .fullscreen(0)
                        .autoplay(0)
                        .build()
                    initialize(object : AbstractYouTubePlayerListener() {
                        override fun onReady(youTubePlayer: YouTubePlayer) {
                            playerState.value = youTubePlayer
                            youTubePlayer.mute()
                            youTubePlayer.loadVideo(videoId, 0f)
                        }

                        override fun onStateChange(youTubePlayer: YouTubePlayer, state: PlayerConstants.PlayerState) {
                            if (state == PlayerConstants.PlayerState.ENDED) {
                                youTubePlayer.seekTo(0f)
                                youTubePlayer.play()
                            }
                        }
                    }, options)
                    playerViewState.value = this
                }
            },
            update = { view ->
                view.isFocusable = false
                view.isFocusableInTouchMode = false
            }
        )
    
        DisposableEffect(playerViewState.value, lifecycleOwner) {
            val view = playerViewState.value
            onDispose {
                view?.let {
                    lifecycleOwner.lifecycle.removeObserver(it)
                    it.release()
                }
                playerState.value = null
            }
        }
    }
}
