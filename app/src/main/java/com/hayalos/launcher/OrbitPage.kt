package com.hayalos.launcher

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

fun sceneMatches(scene: Scene, app: TvApp, fav: Set<String>): Boolean = when (scene) {
    Scene.ALL -> true
    Scene.FAV -> app.pkg in fav
    Scene.VIDEO -> app.kind == Kind.VIDEO
    Scene.GAME -> app.kind == Kind.GAME
    Scene.MUSIC -> app.kind == Kind.MUSIC
    Scene.TOOLS -> app.kind == Kind.TOOLS
}

/** Orbit: uygulamaların sonsuz yörüngede döndüğü dairesel gezinme. */
@Composable
fun OrbitPage(ui: UiCtx, scene: Scene, onScene: (Scene) -> Unit, turn: Int, onTurn: (Int) -> Unit, onBack: () -> Unit) {
    val cfg = ui.cfg; val store = ui.store
    val ctx = LocalContext.current
    val ring = ui.apps.filter { sceneMatches(scene, it, store.favorites) }
    val themeHues = LocalTheme.current.hues
    val hues = if (cfg.sceneColors.value && scene.hues != null) scene.hues else themeHues
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(150); try { fr.requestFocus() } catch (_: Exception) {} }
    val sel = if (ring.isEmpty()) null else ring[Math.floorMod(turn, ring.size)]
    val visible = intArrayOf(5, 7, 9)[cfg.orbitCount.intValue.coerceIn(0, 2)]
    val curve = intArrayOf(0, 8, 14)[cfg.curve.intValue.coerceIn(0, 2)]
    val iconDp = intArrayOf(84, 104, 124)[cfg.iconSize.intValue.coerceIn(0, 2)]

    CompositionLocalProvider(LocalHues provides hues) {
        Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp)) {
            PageHeader("Orbit", "Sol/Sağ: döndür • OK: aç • Aşağı: seçenekler", onBack)
            OrbitCarousel(
                apps = ring, turn = turn, onTurn = onTurn, onLaunch = ui.open,
                visible = visible, curveDp = curve, iconDp = iconDp, animate = cfg.anim.value,
                focusRequester = fr, modifier = Modifier.weight(1f).fillMaxWidth()
            )
            Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                if (sel != null) {
                    Column(Modifier.weight(1f)) {
                        Text(sel.label, color = Ink.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(sel.kind.label + " • " + (store.counts[sel.pkg] ?: 0) + " açılış", color = Ink.muted, fontSize = 10.sp)
                    }
                    val fav = sel.pkg in store.favorites
                    GlassButton("Aç", Icons.Rounded.PlayArrow) { ui.open(sel) }
                    Spacer(Modifier.width(6.dp))
                    GlassButton(if (fav) "Favoriden çıkar" else "Favori", if (fav) Icons.Rounded.Star else Icons.Rounded.StarBorder) { store.toggleFav(sel.pkg) }
                    Spacer(Modifier.width(6.dp))
                    GlassButton("Seçenekler", Icons.Rounded.Apps) { ui.sheet(sel) }
                    Spacer(Modifier.width(6.dp))
                    GlassButton("Bilgi", Icons.Rounded.Info) { appInfo(ctx, sel.pkg) }
                } else Text(if (scene == Scene.FAV) "Henüz favori yok." else "Bu sahnede uygulama yok.", color = Ink.muted, fontSize = 12.sp)
            }
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Scene.values().toList()) { s -> GlassButton(s.title, s.icon, selected = s == scene) { onScene(s) } }
            }
        }
    }
}
