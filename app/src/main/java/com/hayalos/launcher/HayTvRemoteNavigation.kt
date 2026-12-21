package com.hayalos.launcher

import android.os.SystemClock
import android.view.KeyEvent
import android.view.Window
import android.view.View
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider

/** Shared remote routing; no accessibility permission needed inside HayTv's own dialogs. */
internal object HayTvRemoteNavigation {
    fun keyCode(action: String): Int? = when (action) {
        "up" -> KeyEvent.KEYCODE_DPAD_UP
        "down" -> KeyEvent.KEYCODE_DPAD_DOWN
        "left" -> KeyEvent.KEYCODE_DPAD_LEFT
        "right" -> KeyEvent.KEYCODE_DPAD_RIGHT
        "ok", "select", "a" -> KeyEvent.KEYCODE_DPAD_CENTER
        "back", "b" -> KeyEvent.KEYCODE_BACK
        else -> if (action.length == 7 && action.startsWith("digit_") && action.last() in '0'..'9') KeyEvent.KEYCODE_0 + action.last().digitToInt() else null
    }
    fun canAssign(code: Int): Boolean = code > 0 && code !in setOf(
        KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_LEFT,
        KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER,
        KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_HOME, KeyEvent.KEYCODE_POWER,
        KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN, KeyEvent.KEYCODE_VOLUME_MUTE,
        KeyEvent.KEYCODE_MENU, KeyEvent.KEYCODE_APP_SWITCH, KeyEvent.KEYCODE_TV_POWER, KeyEvent.KEYCODE_SLEEP
    )
}

internal object HayTvRemoteDialogWindows {
    // Used only on the UI thread by the active player and Compose dialog lifecycles.
    private val windows = linkedSetOf<Window>()
    private val popups = linkedSetOf<View>()
    fun register(window: Window) { windows.add(window) }
    fun unregister(window: Window) { windows.remove(window) }
    fun registerPopup(view: View) { popups.add(view) }
    fun unregisterPopup(view: View) { popups.remove(view) }
    fun send(code: Int): Boolean {
        val popup = popups.toList().asReversed().firstOrNull { it.isAttachedToWindow && it.hasWindowFocus() }
        if (popup != null) {
            val now = SystemClock.uptimeMillis()
            popup.dispatchKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, code, 0))
            popup.dispatchKeyEvent(KeyEvent(now, SystemClock.uptimeMillis(), KeyEvent.ACTION_UP, code, 0))
            return true
        }
        val window = windows.toList().asReversed().firstOrNull { it.decorView.isAttachedToWindow && it.decorView.hasWindowFocus() } ?: return false
        val callback = window.callback ?: return false
        val now = SystemClock.uptimeMillis()
        callback.dispatchKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, code, 0))
        callback.dispatchKeyEvent(KeyEvent(now, SystemClock.uptimeMillis(), KeyEvent.ACTION_UP, code, 0))
        // An unhandled key must not fall through to the player behind the dialog.
        return true
    }
}

@Composable
private fun RegisterHayTvDialogWindow() {
    val view = LocalView.current
    DisposableEffect(view) {
        var parent = view.parent
        while (parent != null && parent !is DialogWindowProvider) parent = parent.parent
        val window = (parent as? DialogWindowProvider)?.window
        if (window != null) HayTvRemoteDialogWindows.register(window)
        onDispose { if (window != null) HayTvRemoteDialogWindows.unregister(window) }
    }
}

private fun Modifier.hayTvGamepadDialogKeys(): Modifier = onPreviewKeyEvent { event ->
    val native = event.nativeKeyEvent
    val code = when (native.keyCode) {
        KeyEvent.KEYCODE_BUTTON_A -> KeyEvent.KEYCODE_DPAD_CENTER
        KeyEvent.KEYCODE_BUTTON_B -> KeyEvent.KEYCODE_BACK
        else -> return@onPreviewKeyEvent false
    }
    if (native.action == KeyEvent.ACTION_DOWN && native.repeatCount == 0) HayTvRemoteDialogWindows.send(code)
    true
}

@Composable
internal fun HayTvDropdownMenu(expanded: Boolean, onDismissRequest: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismissRequest, modifier = Modifier.hayTvGamepadDialogKeys()) {
        val root = LocalView.current.rootView
        DisposableEffect(root) {
            HayTvRemoteDialogWindows.registerPopup(root)
            onDispose { HayTvRemoteDialogWindows.unregisterPopup(root) }
        }
        content()
    }
}

@Composable
internal fun HayTvAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    properties: DialogProperties = DialogProperties(),
    dialogId: String = ""
) {
    val resolvedId = dialogId.ifBlank { "haytv_alert_${Integer.toHexString(currentCompositeKeyHash)}" }
    HayalDialogFocusGuard(dialogId = resolvedId)
    CompositionLocalProvider(LocalFocusSection provides resolvedId) {
        AlertDialog(onDismissRequest = onDismissRequest, modifier = modifier.hayTvGamepadDialogKeys(),
            confirmButton = {
                RegisterHayTvDialogWindow()
                confirmButton()
            },
            dismissButton = dismissButton, icon = icon, title = title, text = text,
            containerColor = containerColor, properties = properties)
    }
}

@Composable
internal fun HayTvDialog(
    onDismissRequest: () -> Unit,
    properties: DialogProperties = DialogProperties(),
    dialogId: String = "",
    content: @Composable () -> Unit
) {
    val resolvedId = dialogId.ifBlank { "haytv_dialog_${Integer.toHexString(currentCompositeKeyHash)}" }
    Dialog(onDismissRequest = onDismissRequest, properties = properties) {
        HayalDialogFocusGuard(dialogId = resolvedId)
        RegisterHayTvDialogWindow()
        CompositionLocalProvider(LocalFocusSection provides resolvedId) {
            Box(Modifier.hayTvGamepadDialogKeys()) { content() }
        }
    }
}

@Composable
internal fun Modifier.hayTvFocusOutline(): Modifier {
    var focused by remember { mutableStateOf(false) }
    return this.onFocusChanged { focused = it.isFocused }
        .border(2.dp, if (focused) Color.White else Color.Transparent, RoundedCornerShape(9.dp))
}

@Composable
internal fun HayTvTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    content: @Composable RowScope.() -> Unit
) {
    TextButton(onClick = onClick, modifier = modifier.hayTvFocusOutline(), enabled = enabled,
        contentPadding = contentPadding, content = content)
}

@Composable
internal fun HayTvIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    IconButton(onClick = onClick, modifier = modifier.hayTvFocusOutline(), enabled = enabled, content = content)
}

@Composable
internal fun HayTvSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    colors: SliderColors = SliderDefaults.colors()
) {
    Slider(value = value, onValueChange = onValueChange, modifier = modifier.hayTvFocusOutline(),
        enabled = enabled, valueRange = valueRange, steps = steps, colors = colors)
}
