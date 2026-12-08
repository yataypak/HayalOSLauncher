package com.hayalos.launcher

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.os.Build
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object IconOverrides {
    val uris = mutableStateMapOf<String, String>()
    private var loaded = false

    fun load(context: Context) {
        if (loaded) return
        context.getSharedPreferences("hayalos_icons", Context.MODE_PRIVATE).all.forEach { (key, value) ->
            if (key.startsWith("icon.") && value is String) uris[key.removePrefix("icon.")] = value
        }
        loaded = true
    }

    fun set(context: Context, pkg: String, uri: Uri?) {
        if (uri == null) uris.remove(pkg) else uris[pkg] = uri.toString()
        val edit = context.getSharedPreferences("hayalos_icons", Context.MODE_PRIVATE).edit()
        if (uri == null) edit.remove("icon.$pkg") else edit.putString("icon.$pkg", uri.toString())
        edit.apply()
    }
}

@Composable
fun rememberAppIcon(app: TvApp, foregroundOnly: Boolean = false): ImageBitmap {
    val context = LocalContext.current
    LaunchedEffect(Unit) { IconOverrides.load(context) }
    val uri = IconOverrides.uris[app.pkg]
    val custom by produceState<ImageBitmap?>(null, uri) {
        value = if (uri.isNullOrBlank()) null else withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(Uri.parse(uri))?.use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
            }.getOrNull()
        }
    }
    val foreground by produceState<ImageBitmap?>(null, app.pkg, foregroundOnly) {
        value = if (!foregroundOnly || Build.VERSION.SDK_INT < 26) null else withContext(Dispatchers.IO) {
            runCatching {
                val adaptive = context.packageManager.getApplicationIcon(app.pkg) as? AdaptiveIconDrawable
                val drawable = adaptive?.foreground ?: return@runCatching null
                val bitmap = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                drawable.setBounds(0, 0, 128, 128)
                drawable.draw(canvas)
                bitmap.asImageBitmap()
            }.getOrNull()
        }
    }
    return custom ?: foreground ?: app.icon
}

@Composable
fun IconStudioPage(ui: UiCtx, all: List<TvApp>, onBack: () -> Unit) {
    val context = LocalContext.current
    var pendingPackage by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var customOnly by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        val pkg = pendingPackage
        if (uri != null && pkg != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            IconOverrides.set(context, pkg, uri)
        }
        pendingPackage = null
    }
    LaunchedEffect(Unit) { IconOverrides.load(context) }
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp)) {
        PageHeader("Icon Studio", "Uygulama simgelerini kendi görsellerinle değiştir • yalnızca seçilen dosyaya erişilir", onBack)
        OutlinedTextField(
            value = query, onValueChange = { query = it }, singleLine = true,
            modifier = Modifier.fillMaxWidth(0.65f),
            placeholder = { Text("Uygulama ara…") },
            leadingIcon = { androidx.compose.material3.Icon(Icons.Rounded.Search, null) },
            trailingIcon = { if (query.isNotEmpty()) androidx.compose.material3.IconButton(onClick = { query = "" }) { androidx.compose.material3.Icon(Icons.Rounded.Close, null) } },
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Ink.text, unfocusedTextColor = Ink.text, focusedBorderColor = LocalTheme.current.hues.a, unfocusedBorderColor = Ink.line, cursorColor = LocalTheme.current.hues.a)
        )
        val visibleApps = all.distinctBy { it.pkg }
            .filter { (!customOnly || IconOverrides.uris.containsKey(it.pkg)) && (query.isBlank() || it.label.contains(query.trim(), ignoreCase = true) || it.pkg.contains(query.trim(), ignoreCase = true)) }
            .sortedWith(compareBy<TvApp> { if (IconOverrides.uris.containsKey(it.pkg)) 0 else 1 }.thenBy { it.label.lowercase() })
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${visibleApps.size} uygulama", color = Ink.muted, fontSize = 10.sp)
            GlassButton(if (customOnly) "Tümünü göster" else "Özel simgeler", Icons.Rounded.Image, selected = customOnly) { customOnly = !customOnly }
        }
        LazyColumn(Modifier.weight(1f).focusGroup(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(visibleApps, key = { it.pkg }) { app ->
                Panel(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(rememberAppIcon(app), app.label, Modifier.size(42.dp))
                        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                            Text(app.label, color = Ink.text, fontSize = 12.sp)
                            Text(app.pkg, color = Ink.muted, fontSize = 8.sp)
                        }
                        GlassButton("Simge seç", Icons.Rounded.PhotoLibrary) {
                            pendingPackage = app.pkg
                            picker.launch(arrayOf("image/*"))
                        }
                        if (IconOverrides.uris.containsKey(app.pkg)) GlassButton("Sıfırla", Icons.Rounded.Delete) {
                            IconOverrides.set(context, app.pkg, null)
                        }
                    }
                }
            }
        }
    }
}
