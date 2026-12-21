package com.hayalos.launcher

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView

internal object CardPreviewCoordinator {
    private val activeToken = mutableStateOf<Any?>(null)
    fun claim(token: Any) { activeToken.value = token }
    fun release(token: Any) { if (activeToken.value === token) activeToken.value = null }
    fun isActive(token: Any): Boolean = activeToken.value === token
}

/**
 * Sessiz canlı kanal önizlemesi. Bu composable yalnızca kart odaktayken/üzerindeyken
 * oluşturulur; odak ayrılınca oynatıcı serbest bırakılır ve arka planda yayın sürmez.
 */
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
internal fun SilentLiveCardPreview(streamUrl: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val previewAllowed = remember(context) {
        HayalPerformancePolicy.allowPreview(
            HayalImageCache.currentBudget.profile,
            HayalDiagnostics.isSafeModeActive(context)
        )
    }
    if (!previewAllowed) return
    val token = remember(streamUrl) { Any() }
    LaunchedEffect(token) { CardPreviewCoordinator.claim(token) }
    DisposableEffect(token) { onDispose { CardPreviewCoordinator.release(token) } }
    if (CardPreviewCoordinator.isActive(token)) {
        var failed by remember(streamUrl) { mutableStateOf(false) }
        val player = remember(streamUrl) {
            ExoPlayer.Builder(context).build().apply {
                setAudioAttributes(androidx.media3.common.AudioAttributes.DEFAULT, false)
                volume = 0f
                repeatMode = Player.REPEAT_MODE_OFF
                addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) { failed = true }
                })
            }
        }
    
        LaunchedEffect(player, streamUrl) {
            failed = false
            player.volume = 0f
            player.setMediaItem(MediaItem.fromUri(streamUrl))
            player.prepare()
            player.playWhenReady = true
        }
    
        DisposableEffect(player) {
            onDispose {
                player.playWhenReady = false
                player.release()
            }
        }
    
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (failed) {
                Text("Canlı önizleme kullanılamıyor", color = Color.White, fontSize = 10.sp)
            } else {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { viewContext ->
                        PlayerView(viewContext).apply {
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                            setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                            this.player = null
                        }
                    },
                    update = { view ->
                        view.useController = false
                        view.player = player
                    }
                )
            }
        }
    }
}
