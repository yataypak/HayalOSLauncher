package com.hayalos.launcher

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.material3.Text
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ThemeExtraWidgets(ui: UiCtx, theme: AppTheme) {
    val context = LocalContext.current
    LaunchedEffect(theme.id) { WidgetLayoutState.load(context, theme.id, defaultWidgetsForTheme(theme.id)) }
    var editingWidget by remember { mutableStateOf<String?>(null) }
    val visible = WidgetLayoutState.order.filter { WidgetLayoutState.isVisible(it) && widgetEnabled(ui.cfg, it) }
    if (visible.isEmpty()) {
        FocusBox(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 5.dp).height(52.dp),
            onLongClick = { ui.go("widgets") },
            onClick = { ui.go("widgets") }
        ) { focused ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("＋  Widget eklemek için seç veya kumandada basılı tut", color = if (focused) LocalTheme.current.hues.a else Ink.muted, fontSize = 10.sp)
            }
        }
        return
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 2.dp)) {
        LazyRow(
            Modifier.focusRestorer().focusGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(visible, key = { it }) { key ->
                val customWidth = WidgetLayoutState.width(key)
                val customHeight = WidgetLayoutState.height(key)
                val visibleWidgetKeys = visible.toSet()
                FocusBox(
                    Modifier.width(customWidth.dp).height(customHeight.dp)
                        .pointerInput(key, theme.id) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val longPress = awaitLongPressOrCancellation(down.id)
                                if (longPress != null) {
                                    var dragDistance = 0f
                                    var moved = false
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!change.pressed) break
                                        dragDistance += change.position.x - change.previousPosition.x
                                        if (abs(dragDistance) > 48.dp.toPx()) {
                                            WidgetLayoutState.moveVisible(context, theme.id, key, if (dragDistance > 0f) 1 else -1, visibleWidgetKeys)
                                            dragDistance = 0f
                                            moved = true
                                        }
                                        change.consume()
                                    }
                                    if (!moved) editingWidget = key
                                }
                            }
                        },
                    onLongClick = { editingWidget = key },
                    onClick = {}
                ) {
                    StudioWidget(key, ui, Modifier.fillMaxSize())
                }
            }
            item {
                FocusBox(
                    Modifier.width(160.dp).height(82.dp),
                    onLongClick = { ui.go("widgets") },
                    onClick = { ui.go("widgets") }
                ) { focused ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("＋  Widget ekle", color = if (focused) LocalTheme.current.hues.a else Ink.text, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
    editingWidget?.let { key ->
        WidgetEditDialog(key, ui, context, theme.id) { editingWidget = null }
    }
}

@Composable
fun HomeLayout(ui: UiCtx, theme: AppTheme) {
    if (ui.live.dockOrientation == DockOrientation.VERTICAL && ui.cfg.wDock.value) {
        Row(
            Modifier.fillMaxSize().padding(8.dp).focusGroup(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DockRail(ui, Modifier.width(70.dp).fillMaxHeight(), 42.dp)
            CompositionLocalProvider(LocalHideDock provides true) {
                ReferenceTvHome(ui, theme)
            }
        }
    } else {
        ReferenceTvHome(ui, theme)
    }
}

fun greeting(): String {
    val hour = SimpleDateFormat("H", Locale.US).format(Date()).toInt()
    return when {
        hour < 6 -> "İyi geceler"
        hour < 12 -> "Günaydın"
        hour < 18 -> "İyi günler"
        else -> "İyi akşamlar"
    }
}

const val noFav = "Henüz favori yok. Bir uygulamaya uzun bas veya Menü tuşuna bas."
const val noRecent = "Uygulama açtıkça burada görünür."
