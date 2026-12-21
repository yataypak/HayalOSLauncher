package com.hayalos.launcher

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import com.hayalos.launcher.service.HayalNotificationListener

/** Heads-up notification overlay designed for TV remote navigation and touch screens. */
@Composable
fun NotificationHeadsUp(ui: UiCtx, visible: Boolean) {
    val notificationContext = LocalContext.current
    val notificationPrefs = remember(notificationContext) {
        notificationContext.getSharedPreferences("hayalos_notifications", android.content.Context.MODE_PRIVATE)
    }
    var prefRevision by remember { mutableStateOf(0) }
    androidx.compose.runtime.DisposableEffect(notificationPrefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> prefRevision++ }
        notificationPrefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { notificationPrefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val headsUpEnabled = remember(prefRevision) { notificationPrefs.getBoolean("heads_up_enabled", true) }
    val showAppIcon = notificationPrefs.getBoolean("show_app_icon", true)
    val showBodyPreview = notificationPrefs.getBoolean("show_body_preview", true)
    val bodyMaxLines = notificationPrefs.getInt("body_max_lines", 2).coerceIn(1, 4)
    val cardOpacity = notificationPrefs.getInt("card_opacity", 95).coerceIn(65, 100) / 100f
    val cardPosition = notificationPrefs.getString("card_position", "top_end") ?: "top_end"
    val cardAlignment = when (cardPosition) {
        "top_start" -> Alignment.TopStart
        "bottom_start" -> Alignment.BottomStart
        "bottom_end" -> Alignment.BottomEnd
        else -> Alignment.TopEnd
    }
    val cardOuterPadding = when (cardPosition) {
        "bottom_start", "bottom_end" -> Modifier.padding(bottom = 20.dp)
        else -> Modifier.padding(top = 20.dp)
    }
    var current by remember { mutableStateOf<HayalNotificationListener.Companion.Notice?>(null) }
    var cursor by remember { mutableStateOf(HayalNotificationListener.latestEventId()) }
    var pending by remember { mutableStateOf(emptyList<HayalNotificationListener.Companion.Notice>()) }
    LaunchedEffect(Unit) {
        while (true) {
            val events = HayalNotificationListener.eventsAfter(cursor)
            if (events.isNotEmpty()) {
                cursor = events.last().id
                if (notificationPrefs.getBoolean("heads_up_enabled", true)) pending = (pending + events.map { it.notice }).takeLast(20)
            }
            if (!notificationPrefs.getBoolean("heads_up_enabled", true)) { current = null; pending = emptyList() }
            delay(200L)
        }
    }
    LaunchedEffect(visible, headsUpEnabled, current, pending) {
        if (visible && headsUpEnabled && current == null && pending.isNotEmpty()) {
            current = pending.first()
            pending = pending.drop(1)
        }
    }
    LaunchedEffect(current, visible) {
        val shown = current ?: return@LaunchedEffect
        if (!visible) return@LaunchedEffect
        delay(notificationPrefs.getInt("duration_seconds", 6).coerceIn(3, 15) * 1000L)
        if (current == shown) current = null
    }

    val notice = current
    if (!visible || !headsUpEnabled || notice == null) return

    val app = ui.apps.firstOrNull { it.pkg == notice.packageName }
    val theme = LocalTheme.current
    Box(Modifier.fillMaxSize()) {
        Row(
            Modifier.align(cardAlignment)
                .then(cardOuterPadding)
                .padding(horizontal = 22.dp)
                .widthIn(max = 430.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(if (theme.isArtReferenceTheme() || theme.isSignatureTheme()) homePanel(theme).copy(alpha = cardOpacity) else themeColor(Color(0xF21B2A40), theme).copy(alpha = cardOpacity))
                .border(1.dp, themeColor(Color(0x667FA8D8), LocalTheme.current).copy(alpha = cardOpacity), RoundedCornerShape(20.dp))
                .artFrame(theme).padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (showAppIcon) {
                if (app != null) {
                    if (notice.image != null) {
                        Image(notice.image.asImageBitmap(), null, Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)))
                    } else {
                        Image(app.icon, app.label, Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)))
                    }
                } else {
                    Box(
                        Modifier.size(38.dp).clip(RoundedCornerShape(10.dp))
                            .background(themeColor(Color(0x334D9CE8), LocalTheme.current)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Notifications, null, tint = themeColor(Color(0xFFB7D3FF), LocalTheme.current))
                    }
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    app?.label ?: notice.packageName,
                    color = themeColor(Color(0xFF9FC4F5), LocalTheme.current),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    notice.title,
                    color = if (theme.isArtReferenceTheme() || theme.isSignatureTheme()) homeInk(theme) else Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (showBodyPreview && notice.body.isNotBlank()) {
                    Text(
                        notice.body,
                        color = if (theme.isArtReferenceTheme()) homeMuted(theme) else themeColor(Color(0xFFD0D9E8), theme),
                        fontSize = 10.sp,
                        maxLines = bodyMaxLines,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            FocusBox(Modifier.size(30.dp), CircleShape, onClick = {
                current = null
            }) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Close, "Bildirimi kapat", tint = if (theme.isArtReferenceTheme() || theme.isSignatureTheme()) homeInk(theme) else Color.White, modifier = Modifier.size(15.dp))
                }
            }
            FocusBox(Modifier.size(34.dp), RoundedCornerShape(11.dp), onClick = {
                HayalNotificationListener.markRead(notice.key)
                val opened = HayalNotificationListener.openNotification(notice.key)
                if (!opened) {
                    val installed = app
                    if (installed != null) ui.open(installed) else ui.go("notif")
                }
                current = null
            }) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.OpenInNew, "Bildirimi aç", tint = themeColor(Color(0xFFB7D3FF), LocalTheme.current), modifier = Modifier.size(17.dp))
                }
            }
        }
    }
}
