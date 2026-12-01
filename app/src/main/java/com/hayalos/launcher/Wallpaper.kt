package com.hayalos.launcher

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object WallpaperState {
    var uri by mutableStateOf<String?>(null)
        private set

    fun load(context: Context) {
        if (uri == null) uri = context.getSharedPreferences("hayalos_advanced", Context.MODE_PRIVATE).getString("wallpaper_uri", null)
    }

    fun set(context: Context, value: Uri?) {
        uri = value?.toString()
        context.getSharedPreferences("hayalos_advanced", Context.MODE_PRIVATE).edit()
            .putString("wallpaper_uri", uri).apply()
    }
}

@Composable
private fun rememberWallpaperBitmap(uri: String?): ImageBitmap? {
    val ctx = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(null, uri) {
        value = if (uri.isNullOrBlank()) null else withContext(Dispatchers.IO) {
            runCatching {
                ctx.contentResolver.openInputStream(Uri.parse(uri))?.use { input ->
                    BitmapFactory.decodeStream(input)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }
    return bitmap
}

/** Home sayfası arkasında, tema katmanının üstünde ve içeriklerin altında çizilir. */
@Composable
fun WallpaperLayer() {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { WallpaperState.load(ctx) }
    val image = rememberWallpaperBitmap(WallpaperState.uri)
    if (image != null) {
        Image(image, contentDescription = "Özel duvar kâğıdı", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alpha = 0.32f)
    }
}

@Composable
fun WallpaperCenterPage(ui: UiCtx, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var uri by remember { mutableStateOf(WallpaperState.uri) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked: Uri? ->
        if (picked != null) {
            runCatching { ctx.contentResolver.takePersistableUriPermission(picked, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            WallpaperState.set(ctx, picked)
            uri = picked.toString()
        }
    }
    val preview = rememberWallpaperBitmap(uri)
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PageHeader("Wallpaper Center", "Kendi görselini güvenli Android dosya seçicisiyle seç; ana ekran arka planında kullan.", onBack)
        Panel(Modifier.fillMaxWidth(), "Duvar kâğıdı önizlemesi") {
            if (preview != null) Image(preview, contentDescription = "Duvar kâğıdı önizlemesi", modifier = Modifier.fillMaxWidth().height(230.dp), contentScale = ContentScale.Crop)
            else Text("Henüz özel duvar kâğıdı seçilmedi. Tema arka planı kullanılmaya devam eder.", color = Ink.muted, fontSize = 11.sp)
            GlassButton("Galeriden görsel seç", Icons.Rounded.PhotoLibrary) { picker.launch(arrayOf("image/*")) }
            if (uri != null) GlassButton("Varsayılan temaya dön", Icons.Rounded.Delete) {
                WallpaperState.set(ctx, null)
                uri = null
            }
        }
        Panel(Modifier.fillMaxWidth(), "Gizlilik ve dosya erişimi") {
            Text("HayalOS tüm depolamayı taramaz. Yalnızca seçtiğin görsele okuma izni alır ve görsel URI'sini cihazında saklar. İzin kaldırılırsa tema arka planına geri döner.", color = Ink.muted, fontSize = 10.sp)
        }
    }
}
