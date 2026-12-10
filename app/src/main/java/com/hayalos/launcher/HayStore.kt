package com.hayalos.launcher

import android.app.DownloadManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.os.Build
import android.graphics.Bitmap
import android.graphics.Canvas
import android.content.Context
import android.content.BroadcastReceiver
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Environment
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.io.DataOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

private data class HayStoreApp(
    val id: String,
    val packageName: String,
    val name: String,
    val summary: String,
    val description: String,
    val author: String,
    val status: String,
    val version: String,
    val iconPath: String,
    val categories: List<String>
)

private data class HayStoreApk(
    val id: String,
    val fileName: String,
    val versionName: String,
    val versionCode: Long,
    val status: String
)

private data class HayStoreDetail(
    val app: HayStoreApp,
    val apks: List<HayStoreApk>,
    val downloads: Int
)

private data class HayStoreReview(
    val rating: Int,
    val comment: String,
    val createdAt: Long
)

private data class HayStoreDownloadRow(val id: Long, val title: String, val status: Int, val reason: Int, val progress: Float, val downloadedBytes: Long, val totalBytes: Long, val installedVersion: Long?, val targetVersion: Long, val targetVersionName: String)

internal fun installedHayStoreVersionCode(context: Context, packageName: String): Long? = runCatching {
    if (packageName.isBlank()) return@runCatching null
    val info = if (Build.VERSION.SDK_INT >= 33) {
        context.packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(packageName, 0)
    }
    if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else {
        @Suppress("DEPRECATION")
        info.versionCode.toLong()
    }
}.getOrNull()

internal fun notifyHayStoreUpdates(context: Context, apps: List<TvStoreCatalogApp>) {
    if (apps.isEmpty()) return
    if (Build.VERSION.SDK_INT >= 33 &&
        ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) return
    val channelId = "haystore_app_updates"
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    if (Build.VERSION.SDK_INT >= 26) {
        manager.createNotificationChannel(NotificationChannel(
            channelId, "HayStore uygulama güncellemeleri", NotificationManager.IMPORTANCE_DEFAULT
        ).apply { description = "Yüklü uygulamalar için yeni sürüm bildirimleri" })
    }
    val prefs = context.getSharedPreferences("haystore_update_notices", Context.MODE_PRIVATE)
    val fresh = apps.filter { app ->
        app.versionCode > 0L && prefs.getLong(app.packageName, -1L) != app.versionCode
    }
    if (fresh.isEmpty()) return
    fresh.forEach { prefs.edit().putLong(it.packageName, it.versionCode).apply() }
    val openStore = PendingIntent.getActivity(
        context, 4412, Intent(context, MainActivity::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val lines = fresh.take(5).map { "${it.name} • v${it.versionName}" }
    val notification = NotificationCompat.Builder(context, channelId)
        .setSmallIcon(android.R.drawable.stat_sys_download_done)
        .setContentTitle(if (fresh.size == 1) "HayStore'de güncelleme hazır" else "${fresh.size} uygulama için güncelleme hazır")
        .setContentText(lines.firstOrNull() ?: "Yeni uygulama sürümleri yayınlandı.")
        .setStyle(NotificationCompat.InboxStyle().also { style -> lines.forEach(style::addLine) })
        .setContentIntent(openStore)
        .setAutoCancel(true)
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .build()
    NotificationManagerCompat.from(context).notify(4412, notification)
}

private fun loadHayStoreAppIcon(context: Context, appInfo: android.content.pm.ApplicationInfo): Bitmap? = runCatching {
    val drawable = context.packageManager.getApplicationIcon(appInfo)
    val width = drawable.intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(128) ?: 96
    val height = drawable.intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(128) ?: 96
    Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { bitmap ->
        drawable.setBounds(0, 0, width, height)
        drawable.draw(Canvas(bitmap))
    }
}.getOrNull()

private object HayStoreReviewStore {
    private fun key(packageName: String) = "local_reviews_" + packageName

    fun read(context: Context, packageName: String): List<HayStoreReview> {
        val raw = context.getSharedPreferences("haystore_reviews", Context.MODE_PRIVATE)
            .getString(key(packageName), "[]").orEmpty()
        val array = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            val rating = item.optInt("rating").coerceIn(1, 5)
            val comment = item.optString("comment").trim()
            if (comment.isBlank()) null else HayStoreReview(rating, comment, item.optLong("createdAt"))
        }
    }

    fun add(context: Context, packageName: String, rating: Int, comment: String): List<HayStoreReview> {
        val next = (read(context, packageName) + HayStoreReview(rating.coerceIn(1, 5), comment.trim(), System.currentTimeMillis()))
            .takeLast(40)
        val array = JSONArray()
        next.forEach { review ->
            array.put(JSONObject().put("rating", review.rating).put("comment", review.comment).put("createdAt", review.createdAt))
        }
        context.getSharedPreferences("haystore_reviews", Context.MODE_PRIVATE).edit()
            .putString(key(packageName), array.toString()).apply()
        return next
    }
}

private object HayStoreApi {
    private fun root(base: String) = base.trim().trimEnd('/').also {
        val parsed = runCatching { Uri.parse(it) }.getOrNull()
        require(parsed?.scheme.equals("https", true) && !parsed?.host.isNullOrBlank() &&
            parsed?.userInfo == null && parsed?.fragment == null) {
            "Mağaza hesabı ve indirmeler için geçerli, güvenli bir HTTPS sunucu adresi gir."
        }
    }

    private fun request(
        base: String,
        path: String,
        token: String = "",
        method: String = "GET",
        body: JSONObject? = null
    ): String {
        val connection = (URL(root(base) + "/api/v1" + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 12000
            readTimeout = 25000
            setRequestProperty("Accept", "application/json")
            if (token.isNotBlank()) setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
        }
        try {
            if (body != null) connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val response = (if (code in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val message = runCatching { JSONObject(response).optString("detail") }.getOrDefault("")
                error(message.ifBlank { "Mağaza sunucusu HTTP $code yanıtı verdi." })
            }
            return response
        } finally {
            connection.disconnect()
        }
    }

    private fun parseApp(json: JSONObject) = HayStoreApp(
        id = json.optString("id"),
        packageName = json.optString("package_name"),
        name = json.optString("name", "Adsız uygulama"),
        summary = json.optString("summary"),
        description = json.optString("description"),
        author = json.optString("author_name", json.optString("owner_username", "Geliştirici")),
        status = json.optString("status"),
        version = json.optString("suggested_version_name"),
        iconPath = json.optString("icon_path"),
        categories = (json.optJSONArray("categories") ?: JSONArray()).let { values ->
            (0 until values.length()).mapNotNull { values.optJSONObject(it)?.optString("name")?.takeIf(String::isNotBlank) }
        }
    )

    fun list(base: String, token: String, query: String): List<HayStoreApp> {
        val q = if (query.isBlank()) "" else "&q=" + java.net.URLEncoder.encode(query.trim(), "UTF-8")
        val body = request(base, "/apps?limit=100&offset=0$q", token)
        val array = JSONArray(body)
        return (0 until array.length()).mapNotNull { array.optJSONObject(it)?.let(::parseApp) }
    }

    fun detail(base: String, token: String, id: String): HayStoreDetail {
        val json = JSONObject(request(base, "/apps/$id", token))
        val app = parseApp(json)
        val apks = json.optJSONArray("apks") ?: JSONArray()
        val releases = (0 until apks.length()).mapNotNull { index ->
            apks.optJSONObject(index)?.let { apk ->
                HayStoreApk(
                    apk.optString("id"), apk.optString("file_name"),
                    apk.optString("version_name"), apk.optLong("version_code"),
                    apk.optString("status")
                )
            }
        }
        return HayStoreDetail(app, releases, json.optInt("download_count"))
    }

    fun login(base: String, email: String, password: String): Pair<String, String> {
        val body = JSONObject().put("email", email.trim()).put("password", password)
        val json = JSONObject(request(base, "/auth/login", method = "POST", body = body))
        if (json.optBoolean("mfa_required") || json.optBoolean("enrollment_required")) {
            error("Bu mağaza hesabı ek doğrulama istiyor. İlk sürümde MFA girişi desteklenmiyor; web mağazasından giriş yap.")
        }
        return json.optString("access_token") to json.optString("refresh_token")
    }

    fun signup(base: String, email: String, username: String, password: String): Pair<String, String> {
        val body = JSONObject().put("email", email.trim()).put("username", username.trim())
            .put("password", password).put("full_name", username.trim())
        val json = JSONObject(request(base, "/auth/signup", method = "POST", body = body))
        return json.optString("access_token") to json.optString("refresh_token")
    }

    fun myApps(base: String, token: String): List<HayStoreApp> {
        val array = JSONArray(request(base, "/me/apps", token))
        return (0 until array.length()).mapNotNull { array.optJSONObject(it)?.let(::parseApp) }
    }

    fun upload(
        context: Context,
        base: String,
        token: String,
        uri: Uri,
        name: String,
        summary: String
    ): String {
        require(token.isNotBlank()) { "Uygulama paylaşmak için önce giriş yap." }
        require(name.isNotBlank()) { "Uygulama adı boş olamaz." }
        val boundary = "HayStore-" + UUID.randomUUID().toString().replace("-", "")
        val connection = (URL(root(base) + "/api/v1/apps/with-apk").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20000
            readTimeout = 180000
            doOutput = true
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
        }
        val fileName = queryDisplayName(context, uri).ifBlank { "uygulama.apk" }
            .replace(Regex("[\\r\\n\\\"]"), "_")
        connection.setChunkedStreamingMode(64 * 1024)
        try {
            DataOutputStream(connection.outputStream).use { out ->
                fun field(key: String, value: String) {
                    out.writeBytes("--$boundary\r\n")
                    out.writeBytes("Content-Disposition: form-data; name=\"$key\"\r\n\r\n")
                    out.write(value.toByteArray(Charsets.UTF_8))
                    out.writeBytes("\r\n")
                }
                out.writeBytes("--$boundary\r\n")
                out.writeBytes("Content-Disposition: form-data; name=\"file\"; filename=\"$fileName\"\r\n")
                out.writeBytes("Content-Type: application/vnd.android.package-archive\r\n\r\n")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        out.write(buffer, 0, read)
                    }
                } ?: error("Seçilen APK dosyası okunamadı.")
                out.writeBytes("\r\n")
                field("name", name)
                field("summary", summary)
                field("visibility", "public")
                out.writeBytes("--$boundary--\r\n")
                out.flush()
            }
            val code = connection.responseCode
            val response = (if (code in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val message = runCatching { JSONObject(response).optString("detail") }.getOrDefault("")
                error(message.ifBlank { "APK yüklenemedi (HTTP $code)." })
            }
            return JSONObject(response).optString("status", "İnceleme bekliyor")
        } finally {
            connection.disconnect()
        }
    }

    fun downloadUrl(base: String, fileName: String): String {
        val safeName = fileName.substringAfterLast('/').substringAfterLast('\\')
        require(safeName.isNotBlank() && safeName != "." && safeName != ".." &&
            safeName.endsWith(".apk", ignoreCase = true)) {
            "Mağaza sunucusundan geçerli bir APK dosya adı alınamadı."
        }
        return root(base) + "/fdroid/repo/" + Uri.encode(safeName)
    }

    private fun queryDisplayName(context: Context, uri: Uri): String = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0).orEmpty() else ""
        }.orEmpty()
    }.getOrDefault("")
}

@Composable
fun HayStorePage(onBack: () -> Unit) {
    val context = LocalContext.current
    val screenWidth = LocalConfiguration.current.screenWidthDp
    val tvLayout = screenWidth >= 900
    val prefs = remember(context) { context.getSharedPreferences("haystore", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    var server by rememberSaveable { mutableStateOf(prefs.getString("server", "").orEmpty()) }
    var token by remember { mutableStateOf(prefs.getString("access", "").orEmpty()) }
    var refreshToken by remember { mutableStateOf(prefs.getString("refresh", "").orEmpty()) }
    var email by rememberSaveable { mutableStateOf(prefs.getString("email", "").orEmpty()) }
    var username by rememberSaveable { mutableStateOf(prefs.getString("username", "").orEmpty()) }
    var password by rememberSaveable { mutableStateOf("") }
    var query by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("Tümü") }
    var appName by rememberSaveable { mutableStateOf("") }
    var appSummary by rememberSaveable { mutableStateOf("") }
    var apps by remember { mutableStateOf<List<HayStoreApp>>(emptyList()) }
    var myApps by remember { mutableStateOf<List<HayStoreApp>>(emptyList()) }
    var selected by remember { mutableStateOf<HayStoreDetail?>(null) }
    var uploadUri by remember { mutableStateOf<Uri?>(null) }
    var busy by remember { mutableStateOf(false) }
    var pendingDownloadId by remember { mutableLongStateOf(-1L) }
    var pendingDownloadSha by remember { mutableStateOf("") }
    var pendingDownloadApp by remember { mutableStateOf("") }
    var downloadRows by remember { mutableStateOf<List<HayStoreDownloadRow>>(emptyList()) }
    var catalogApps by remember { mutableStateOf<List<TvStoreCatalogApp>>(emptyList()) }
    var updateApps by remember { mutableStateOf<List<TvStoreCatalogApp>>(emptyList()) }
    var catalogQuery by rememberSaveable { mutableStateOf("") }
    var selectedTvCategory by rememberSaveable { mutableStateOf("Tümü") }
    var selectedQuickFilter by rememberSaveable { mutableStateOf("Tümü") }
    var catalogSort by rememberSaveable { mutableStateOf("Önerilen") }
    var catalogVisibleLimit by rememberSaveable { mutableIntStateOf(48) }
    var catalogSourceUrl by rememberSaveable { mutableStateOf(prefs.getString("tv_catalog_source", TvStoreSourcePresets.first().url).orEmpty()) }
    var savedCatalogSources by remember {
        mutableStateOf(prefs.getStringSet("tv_catalog_sources", setOf(TvStoreSourcePresets.first().url))?.toSet().orEmpty())
    }
    var customCatalogUrl by rememberSaveable { mutableStateOf("") }
    var catalogMessage by remember { mutableStateOf("TV uygulama kataloğu hazır.") }
    var catalogBusy by remember { mutableStateOf(false) }
    var selectedCatalogApp by remember { mutableStateOf<TvStoreCatalogApp?>(null) }
    var catalogVersions by remember { mutableStateOf<List<TvStoreVersion>>(emptyList()) }
    var catalogScreenshots by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedCatalogVersion by rememberSaveable { mutableStateOf("") }
    var catalogDetailsBusy by remember { mutableStateOf(false) }
    var githubStats by remember { mutableStateOf<TvStoreGitHubStats?>(null) }
    var reviewRating by rememberSaveable { mutableIntStateOf(0) }
    var reviewDraft by rememberSaveable { mutableStateOf("") }
    var storeReviews by remember { mutableStateOf<List<HayStoreReview>>(emptyList()) }
    var message by remember { mutableStateOf("HayStore kataloğu hazırlanıyor.") }
    var tab by rememberSaveable { mutableStateOf("TV Kataloğu") }
    var authMode by rememberSaveable { mutableStateOf("Giriş") }

    LaunchedEffect(context) {
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val downloadPrefs = context.getSharedPreferences("haystore_pending_downloads", Context.MODE_PRIVATE)
        while (true) {
            val rows = withContext(Dispatchers.IO) {
                val result = mutableListOf<HayStoreDownloadRow>()
                runCatching {
                    manager.query(DownloadManager.Query()).use { cursor ->
                        val idCol = cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_ID)
                        val titleCol = cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TITLE)
                        val statusCol = cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)
                        val reasonCol = cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON)
                        val doneCol = cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                        val totalCol = cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                        while (cursor.moveToNext()) {
                            val id = cursor.getLong(idCol)
                            val status = cursor.getInt(statusCol)
                            val done = cursor.getLong(doneCol).coerceAtLeast(0L)
                            val total = cursor.getLong(totalCol).coerceAtLeast(0L)
                            if (!downloadPrefs.contains("sha_$id") && !downloadPrefs.getBoolean("api_$id", false)) continue
                            val packageName = downloadPrefs.getString("package_$id", "").orEmpty()
                            val targetVersion = downloadPrefs.getLong("version_$id", 0L)
                            val installedVersion = if (status == DownloadManager.STATUS_SUCCESSFUL &&
                                packageName.isNotBlank() && targetVersion > 0L
                            ) installedHayStoreVersionCode(context, packageName) else null
                            result.add(HayStoreDownloadRow(
                                id, cursor.getString(titleCol).orEmpty(), status, cursor.getInt(reasonCol),
                                if (total > 0L) (done.toFloat() / total).coerceIn(0f, 1f) else 0f,
                                done, total, installedVersion, targetVersion,
                                downloadPrefs.getString("version_name_$id", "").orEmpty()
                            ))
                        }
                    }
                }
                result.sortedByDescending { it.id }
            }
            downloadRows = rows
            delay(2000L)
        }
    }

    val apkPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uploadUri = uri
        if (uri != null) runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    }

    fun loadTvCatalog(url: String = catalogSourceUrl) {
        val safeUrl = url.trim()
        val parsed = runCatching { Uri.parse(safeUrl) }.getOrNull()
        if (parsed?.scheme?.equals("https", true) != true || parsed.host.isNullOrBlank() ||
            parsed.userInfo != null || parsed.fragment != null) {
            catalogMessage = "Geçerli ve güvenli bir HTTPS katalog adresi gir."
            return
        }
        if (catalogBusy) {
            catalogMessage = "Önceki katalog isteği tamamlanıyor. Biraz sonra yeniden dene."
            return
        }
        catalogBusy = true
        catalogMessage = "TV uygulamaları yükleniyor…"
        scope.launch {
            try {
                val sourceCandidates = (savedCatalogSources + safeUrl)
                    .map { it.trim() }
                    .filter { it.startsWith("https://", true) }
                    .distinct()
                val sourceResults = withContext(Dispatchers.IO) {
                    sourceCandidates.mapNotNull { source ->
                        runCatching { source to TvStoreCatalog.load(context, source) }.getOrNull()
                    }
                }
                val result = sourceResults.flatMap { it.second }
                    .groupBy { it.packageName.ifBlank { it.id }.lowercase(java.util.Locale.ROOT) }
                    .values
                    .mapNotNull { candidates ->
                        candidates.maxWithOrNull(
                            compareBy<TvStoreCatalogApp> { it.versionCode }
                                .thenBy { it.releases.size }
                                .thenBy { it.apks.size }
                        )
                    }
                if (result.isEmpty()) error("Kayıtlı katalog kaynaklarından uygulama alınamadı. Kaynak adreslerini kontrol et.")
                val updates = result.filter { app ->
                    val installed = installedHayStoreVersionCode(context, app.packageName)
                    installed != null && app.versionCode > 0L && app.versionCode > installed
                }
                catalogApps = result
                updateApps = updates
                notifyHayStoreUpdates(context, updates)
                catalogSourceUrl = safeUrl
                val validatedSources = sourceResults.map { it.first }.toSet()
                // Keep previously saved sources even when temporarily offline; only add new sources after a successful parse.
                val updatedSources = savedCatalogSources + validatedSources
                savedCatalogSources = updatedSources
                prefs.edit().putString("tv_catalog_source", safeUrl)
                    .putStringSet("tv_catalog_sources", updatedSources).apply()
                val failedSources = sourceCandidates.size - sourceResults.size
                catalogMessage = "${result.size} uygulama, ${sourceResults.size} katalog kaynağından yüklendi." +
                    (if (failedSources > 0) " ${failedSources} kaynak yanıt vermedi." else "") +
                    " APK'lar geliştirici imzası kontrolünden geçer."
            } catch (e: Exception) {
                catalogMessage = e.message?.take(240) ?: "TV kataloğu alınamadı."
            } finally {
                catalogBusy = false
            }
        }
    }

    fun refreshCatalog() {
        if (server.isBlank()) { message = "Önce HayStore API sunucu adresini gir."; return }
        if (busy) return
        busy = true
        message = "Uygulamalar yükleniyor…"
        scope.launch {
            try {
                val result = withContext(Dispatchers.IO) { HayStoreApi.list(server, token, query) }
                apps = result
                message = if (result.isEmpty()) "Henüz yayınlanmış uygulama yok. İlk uygulamayı paylaşabilirsin." else "${result.size} uygulama bulundu."
                prefs.edit().putString("server", server.trim().trimEnd('/')).apply()
            } catch (e: Exception) {
                message = e.message ?: "Mağazaya bağlanılamadı."
            } finally { busy = false }
        }
    }

    LaunchedEffect(Unit) {
        val periodic = PeriodicWorkRequestBuilder<HayStoreUpdateWorker>(12, java.util.concurrent.TimeUnit.HOURS)
            .setConstraints(androidx.work.Constraints.Builder()
                .setRequiredNetworkType(androidx.work.NetworkType.CONNECTED)
                .build())
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "haystore_catalog_update_check", ExistingPeriodicWorkPolicy.KEEP, periodic
        )
        if (server.isNotBlank()) refreshCatalog()
        if (catalogApps.isEmpty()) loadTvCatalog()
    }

    LaunchedEffect(selectedCatalogApp?.repo) {
        val app = selectedCatalogApp ?: return@LaunchedEffect
        catalogDetailsBusy = true
        githubStats = null
        catalogVersions = app.releases
        catalogScreenshots = listOfNotNull(app.bannerUrl.takeIf { it.startsWith("https://") })
        try {
            val extras = withContext(Dispatchers.IO) {
                Triple(
                    TvStoreCatalog.loadGitHubReleases(app.repo),
                    TvStoreCatalog.loadScreenshots(app.repo),
                    TvStoreCatalog.loadGitHubStats(app.repo)
                )
            }
            if (selectedCatalogApp?.id == app.id) {
                if (extras.first.isNotEmpty()) catalogVersions = extras.first
                if (extras.second.isNotEmpty()) catalogScreenshots = extras.second
                githubStats = extras.third
                extras.third?.let { stats ->
                    val refreshed = app.copy(stars = stats.stars, downloads = stats.downloads)
                    selectedCatalogApp = refreshed
                    catalogApps = catalogApps.map { if (it.id == app.id) refreshed else it }
                }
            }
        } finally {
            if (selectedCatalogApp?.id == app.id) catalogDetailsBusy = false
        }
    }

    fun signInOrUp() {
        if (busy) return
        busy = true
        scope.launch {
            try {
                val pair = withContext(Dispatchers.IO) {
                    if (authMode == "Kayıt") HayStoreApi.signup(server, email, username, password)
                    else HayStoreApi.login(server, email, password)
                }
                token = pair.first
                refreshToken = pair.second
                prefs.edit().putString("access", token).putString("refresh", refreshToken)
                    .putString("email", email.trim()).putString("username", username.trim())
                    .putString("server", server.trimEnd('/')).apply()
                message = "Mağaza hesabına giriş yapıldı."
                tab = "Hesabım"
                myApps = withContext(Dispatchers.IO) { HayStoreApi.myApps(server, token) }
            } catch (e: Exception) { message = e.message ?: "Hesap işlemi başarısız." }
            finally { busy = false }
        }
    }

    fun openDetail(app: HayStoreApp) {
        if (busy) return
        busy = true
        scope.launch {
            try { selected = withContext(Dispatchers.IO) { HayStoreApi.detail(server, token, app.id) } }
            catch (e: Exception) { message = e.message ?: "Uygulama ayrıntıları alınamadı." }
            finally { busy = false }
        }
    }

    fun openCatalogDetail(app: TvStoreCatalogApp) {
        selectedCatalogApp = app
        selectedCatalogVersion = app.versionName.ifBlank { app.releases.firstOrNull()?.tag.orEmpty() }
        catalogVersions = app.releases
        catalogScreenshots = listOfNotNull(app.bannerUrl.takeIf { it.startsWith("https://") })
        storeReviews = HayStoreReviewStore.read(context, app.packageName)
        githubStats = null
        reviewRating = 0
        reviewDraft = ""
    }

    fun queueCatalogDownload(
        app: TvStoreCatalogApp,
        apk: TvStoreApk,
        targetVersionCode: Long = app.versionCode,
        targetVersionName: String = app.versionName
    ) {
        if (!app.packageName.matches(Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+$"))) {
            catalogMessage = "Uygulama paket adı eksik veya geçersiz; yanlış APK kurulmasını önlemek için indirme engellendi."
            return
        }
        if (app.minSdk > 0 && Build.VERSION.SDK_INT < app.minSdk) {
            catalogMessage = "Bu uygulama Android API ${app.minSdk} veya üzerini gerektiriyor. Cihaz API: ${Build.VERSION.SDK_INT}."
            return
        }
        val requestedAbi = apk.abi.lowercase(java.util.Locale.ROOT)
        val abiSupported = requestedAbi == "universal" || requestedAbi == "any" ||
            Build.SUPPORTED_ABIS.any { it.equals(requestedAbi, ignoreCase = true) }
        if (!abiSupported) {
            catalogMessage = "Seçilen APK cihazının işlemci mimarisiyle uyumlu değil (${apk.abi}). Uygun APK seçilmeden indirme başlatılmadı."
            return
        }
        if (!app.certificateSha256.matches(Regex("^[0-9a-fA-F]{64}$"))) {
            catalogMessage = "Geliştirici SHA-256 imza bilgisi eksik veya hatalı; güvenli kurulum için indirme engellendi."
            return
        }
        val downloadUri = runCatching { Uri.parse(apk.url) }.getOrNull()
        if (downloadUri?.scheme?.equals("https", true) != true || downloadUri.host.isNullOrBlank() ||
            downloadUri.userInfo != null || downloadUri.fragment != null) {
            catalogMessage = "APK indirme adresi güvenli bir HTTPS bağlantısı değil."
            return
        }
        runCatching {
            val fileName = apk.name.substringAfterLast('/').substringAfterLast('\\')
                .replace(Regex("[^A-Za-z0-9._-]"), "_")
                .ifBlank { "haystore-" + app.packageName + ".apk" }
            val request = DownloadManager.Request(downloadUri)
                .setTitle(app.name)
                .setDescription("HayStore • indirme sonrası geliştirici imzası kontrol edilecek")
                .setMimeType("application/vnd.android.package-archive")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, fileName)
            val downloadId = (context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
            context.getSharedPreferences("haystore_pending_downloads", Context.MODE_PRIVATE).edit()
                .putString("sha_$downloadId", app.certificateSha256)
                .putString("app_$downloadId", app.name)
                .putString("package_$downloadId", app.packageName)
                .putLong("version_$downloadId", targetVersionCode)
                .putString("version_name_$downloadId", targetVersionName)
                .putString("url_$downloadId", apk.url)
                .putString("apk_name_$downloadId", fileName)
                .apply()
            pendingDownloadId = downloadId
            catalogMessage = app.name + " indiriliyor. Kurulumdan önce imza doğrulanacak."
            tab = "İndirilenler"
        }.onFailure { catalogMessage = it.message ?: "İndirme başlatılamadı." }
    }

    fun submitCatalogReview() {
        val app = selectedCatalogApp ?: return
        val textValue = reviewDraft.trim()
        if (reviewRating !in 1..5) {
            catalogMessage = "Yorum göndermeden önce 1–5 yıldız arasında puan ver."
            return
        }
        if (textValue.length < 3) {
            catalogMessage = "Yorumunu en az 3 karakter olacak şekilde yaz."
            return
        }
        storeReviews = HayStoreReviewStore.add(context, app.packageName, reviewRating, textValue)
        reviewDraft = ""
        catalogMessage = "Değerlendirmen bu cihazda kaydedildi."
    }


    fun uploadSelected() {
        val uri = uploadUri
        if (uri == null) { message = "Önce paylaşacağın APK dosyasını seç."; return }
        if (token.isBlank()) { message = "Uygulama paylaşmak için mağaza hesabına giriş yap."; tab = "Hesabım"; return }
        if (busy) return
        busy = true
        message = "APK yükleniyor ve güvenlik kontrolünden geçiriliyor…"
        scope.launch {
            try {
                val result = withContext(Dispatchers.IO) { HayStoreApi.upload(context, server, token, uri, appName, appSummary) }
                message = "Uygulama gönderildi. Durum: $result. Yönetici onayından sonra mağazada yayınlanır."
                appName = ""; appSummary = ""; uploadUri = null
                myApps = withContext(Dispatchers.IO) { HayStoreApi.myApps(server, token) }
                tab = "Hesabım"
            } catch (e: Exception) { message = e.message ?: "APK yüklenemedi." }
            finally { busy = false }
        }
    }

    Row(Modifier.fillMaxSize().background(Color(0xFF080B16))) {
        if (tvLayout) {
            Column(
                Modifier.width(190.dp).fillMaxHeight()
                    .background(Brush.verticalGradient(listOf(Color(0xFF11152B), Color(0xFF0A1020))))
                    .padding(horizontal = 13.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(Modifier.fillMaxWidth().padding(start = 5.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(43.dp).clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF8B42FF), Color(0xFF176CFF)))),
                        contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Apps, null, tint = Color.White, modifier = Modifier.size(27.dp))
                    }
                    Spacer(Modifier.width(9.dp))
                    Column {
                        Text("HayStore", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Black)
                        Text("UYGULAMA MAĞAZASI", color = Color(0xFF9DA9C5), fontSize = 7.sp, letterSpacing = 1.sp)
                    }
                }
                val storeMenu = listOf(
                    Triple("Ana Sayfa", "TV Kataloğu", "⌂"),
                    Triple("Uygulamalar", "Uygulamalar", "▦"),
                    Triple("Oyunlar", "Oyunlar", "🎮"),
                    Triple("Launcherlar", "Launcherlar", "✦"),
                    Triple("Güncellemeler", "Güncellemeler", "↻"),
                    Triple("İndirme Yöneticisi", "İndirilenler", "⇩"),
                    Triple("Yüklü Uygulamalar", "Yüklüler", "▣"),
                    Triple("Kategoriler", "TV Kataloğu", "☷"),
                    Triple("Kaynaklar", "Kaynaklar", "☁"),
                    Triple("Keşfet", "Keşfet", "⌕"),
                    Triple("Hesabım", "Hesabım", "◉"),
                    Triple("Uygulama Paylaş", "Paylaş", "＋")
                )
                storeMenu.forEach { (label, value, glyph) ->
                    FocusBox(Modifier.fillMaxWidth().height(43.dp), RoundedCornerShape(12.dp),
                        selected = tab == value,
                        onClick = {
                            tab = value
                            selectedTvCategory = "Tümü"
                            selectedQuickFilter = "Tümü"
                            selectedCatalogApp = null
                        }) { focused ->
                        Row(Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))
                            .background(if (focused || tab == value)
                                Brush.horizontalGradient(listOf(Color(0xFF6339E8), Color(0xFF245BEA)))
                            else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent)))
                            .border(if (focused || tab == value) 1.dp else 1.dp,
                                if (focused || tab == value) Color(0xFF9B83FF) else Color.Transparent,
                                RoundedCornerShape(12.dp))
                            .padding(horizontal = 11.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text(glyph, color = if (focused || tab == value) Color.White else Color(0xFFAAB5D0),
                                fontSize = 19.sp, modifier = Modifier.width(29.dp))
                            Text(label, color = if (focused || tab == value) Color.White else Color(0xFFC1C9DC),
                                fontSize = 10.sp, fontWeight = if (focused || tab == value) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (value == "Güncellemeler" && updateApps.isNotEmpty()) {
                                Spacer(Modifier.weight(1f))
                                Box(Modifier.size(19.dp).clip(CircleShape).background(Color(0xFFFF4D75)),
                                    contentAlignment = Alignment.Center) {
                                    Text(updateApps.size.coerceAtMost(99).toString(), color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF34216C), Color(0xFF172A55))))
                    .padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("✦ HayalOS", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black)
                    Text("TV deneyimini keşfet.", color = Color(0xFFC4C9E8), fontSize = 8.sp)
                }
            }
        }
        Column(
            Modifier.weight(1f).fillMaxHeight()
                .background(themeColor(Color(0xFF080C14), LocalTheme.current)).verticalScroll(rememberScrollState())
                .padding(horizontal = if (screenWidth >= 1400) 30.dp else if (screenWidth >= 700) 22.dp else 14.dp,
                    vertical = if (tvLayout) 20.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (tvLayout) 15.dp else 11.dp)
        ) {
        HayalSectionHeader("HayStore", "Uygulama • Oyun • Launcher • Keşfet ve indir", onBack) {
            GlassButton(if (busy) "Bekle…" else "Yenile", Icons.Rounded.Refresh, onClick = { refreshCatalog() })
        }
        val featuredCatalogApp = catalogApps.maxByOrNull { it.stars }
        Box(Modifier.fillMaxWidth().height(if (screenWidth >= 1400) 268.dp else if (tvLayout) 228.dp else if (screenWidth >= 650) 184.dp else 148.dp).clip(RoundedCornerShape(18.dp))) {
            if (featuredCatalogApp?.bannerUrl?.startsWith("https://") == true) {
                AsyncImage(model = featuredCatalogApp.bannerUrl, contentDescription = featuredCatalogApp.name,
                    modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
            Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(
                listOf(Color(0xF20A1422), Color(0xDC17283B), Color(0xB51D1630))
            )))
            Row(Modifier.fillMaxSize().padding(if (screenWidth >= 1200) 28.dp else 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("HAYSTORE • KEŞFET", color = themeColor(Color(0xFFFFD36F), LocalTheme.current),
                        fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
                    Text(featuredCatalogApp?.name ?: "Uygulama, oyun ve launcher dünyası",
                        color = Color.White, fontSize = if (screenWidth >= 1200) 34.sp else if (tvLayout) 28.sp else 20.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(featuredCatalogApp?.let { it.maker.ifBlank { it.repo } + " • " + storeCategoryLabel(it.category) }
                        ?: "Keşfet • Kategoriler • Sürümler • Geliştirici bilgileri",
                        color = themeColor(Color(0xFFD0D9E6), LocalTheme.current), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    GlassButton("Uygulamaları keşfet", Icons.Rounded.Apps, onClick = {
                        if (featuredCatalogApp != null) openCatalogDetail(featuredCatalogApp) else tab = "TV Kataloğu"
                    })
                }
                if (featuredCatalogApp?.iconUrl?.startsWith("https://") == true) {
                    AsyncImage(model = featuredCatalogApp.iconUrl, contentDescription = featuredCatalogApp.name,
                        modifier = Modifier.size(if (screenWidth >= 1200) 112.dp else if (tvLayout) 88.dp else 68.dp).clip(RoundedCornerShape(20.dp)), contentScale = ContentScale.Crop)
                } else {
                    Icon(Icons.Rounded.Apps, null, tint = themeColor(Color(0xFFFFD36F), LocalTheme.current), modifier = Modifier.size(52.dp))
                }
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            listOf(
                Triple("Popüler", "Popüler", "★"),
                Triple("Uygulamalar", "Uygulamalar", "▦"),
                Triple("Film & Dizi", "Film & Dizi", "▣"),
                Triple("Canlı TV", "Canlı TV", "▤"),
                Triple("Oyunlar", "Oyunlar", "🎮"),
                Triple("Launcher", "Launcher", "✦"),
                Triple("Araçlar", "Araçlar", "⚙"),
                Triple("Eğitim", "Eğitim", "◇")
            ).forEachIndexed { index, item ->
                val tileColors = listOf(
                    listOf(Color(0xFF6B35E8), Color(0xFF3B55D9)),
                    listOf(Color(0xFF087EC8), Color(0xFF1649A8)),
                    listOf(Color(0xFF0A9E9A), Color(0xFF126C83)),
                    listOf(Color(0xFFB85B16), Color(0xFF8A351D)),
                    listOf(Color(0xFFBD287F), Color(0xFF772D9C)),
                    listOf(Color(0xFF6138D8), Color(0xFF342B8E)),
                    listOf(Color(0xFF167B9D), Color(0xFF14516E)),
                    listOf(Color(0xFF315BC5), Color(0xFF273B8C))
                )[index]
                FocusBox(Modifier.width(if (tvLayout) 126.dp else 94.dp).height(if (tvLayout) 76.dp else 62.dp),
                    RoundedCornerShape(13.dp), selected = selectedQuickFilter == item.second,
                    onClick = {
                        selectedQuickFilter = item.second
                        selectedTvCategory = "Tümü"
                        tab = when (item.second) {
                            "Oyunlar" -> "Oyunlar"
                            "Launcher" -> "Launcherlar"
                            else -> "TV Kataloğu"
                        }
                        if (item.second == "Popüler") catalogSort = "Popüler"
                        selectedCatalogApp = null
                    }) { focused ->
                    Column(Modifier.fillMaxSize().clip(RoundedCornerShape(13.dp))
                        .background(Brush.linearGradient(tileColors))
                        .border(if (focused) 2.dp else 1.dp, if (focused) Color.White else Color.White.copy(alpha=.12f), RoundedCornerShape(13.dp))
                        .padding(8.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        Text(item.third, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
                        Text(item.first, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        if (!tvLayout) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "Mağaza" to "TV Kataloğu", "Yüklüler" to "Yüklüler",
                    "Kaynaklar" to "Kaynaklar", "Güncellemeler" to "Güncellemeler",
                    "İndirilenler" to "İndirilenler", "Paylaş" to "Paylaş",
                    "Hesabım" to "Hesabım", "Keşfet" to "Keşfet"
                ).forEach { (label, value) ->
                    FocusBox(Modifier.height(36.dp), RoundedCornerShape(10.dp),
                        selected = tab == value, onClick = {
                            tab = value
                            selectedTvCategory = "Tümü"
                            selectedQuickFilter = "Tümü"
                            selectedCatalogApp = null
                        }) { focused ->
                        Box(Modifier.clip(RoundedCornerShape(10.dp))
                            .background(if (focused || tab == value) Color(0xFF4931A8) else Color(0xFF151C30))
                            .border(1.dp, if (focused || tab == value) Color(0xFF9B83FF) else Color.White.copy(alpha=.08f),
                                RoundedCornerShape(10.dp))
                            .padding(horizontal = 11.dp, vertical = 7.dp), contentAlignment = Alignment.Center) {
                            Text(label, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        if (server.isNotBlank()) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(themeColor(Color(0xFF121C29), LocalTheme.current)).padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(server, color = themeColor(Color(0xFF9DAFC4), LocalTheme.current), fontSize = 9.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Sunucuyu değiştir", color = themeColor(Color(0xFFFFD36F), LocalTheme.current), fontSize = 9.sp, modifier = Modifier.clickable { server = "" })
            }
        } else if (tab == "Keşfet" || tab == "Paylaş" || tab == "Hesabım") {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(themeColor(Color(0xFF121C29), LocalTheme.current)).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("HayStore topluluk sunucusu", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("Kullanıcı hesabı ve APK paylaşımı için uyumlu bir HayStore API sunucusu gerekir. TV Kataloğu sekmesi bağımsız hazır kaynakları kullanır.", color = themeColor(Color(0xFF9DAFC4), LocalTheme.current), fontSize = 10.sp)
                OutlinedTextField(value = server, onValueChange = { server = it }, modifier = Modifier.fillMaxWidth(),
                    label = { Text("HayStore API sunucu adresi") }, placeholder = { Text("https://magaza.ornek.com") }, singleLine = true,
                    colors = hayStoreFieldColors())
                GlassButton("Sunucuya bağlan", Icons.Rounded.Refresh, onClick = { refreshCatalog() })
            }
        }
        when (tab) {
                "Güncellemeler" -> {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                        .background(themeColor(Color(0xFF111C2A), LocalTheme.current))
                        .border(1.dp, Color.White.copy(alpha=.07f), RoundedCornerShape(18.dp))
                        .padding(15.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("UYGULAMA GÜNCELLEMELERİ", color=Color.White, fontSize=15.sp, fontWeight=FontWeight.Black)
                                Text("${updateApps.size} yüklü uygulama için yeni sürüm bulundu", color=themeColor(Color(0xFF9DAFC4), LocalTheme.current), fontSize=9.sp)
                            }
                            GlassButton("Kataloğu tara", Icons.Rounded.Refresh, onClick = { loadTvCatalog() })
                        }
                        if (updateApps.isEmpty()) {
                            Text("Şu anda katalogda yüklü uygulamalarından daha yeni bir sürüm görünmüyor. Yeni sürümler yayımlandığında HayStore bildirir.",
                                color=themeColor(Color(0xFF9DAFC4), LocalTheme.current), fontSize=11.sp)
                        } else updateApps.forEach { app ->
                            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp))
                                .background(themeColor(Color(0xFF192638), LocalTheme.current)).padding(10.dp),
                                verticalArrangement=Arrangement.spacedBy(7.dp)) {
                                HayStoreCatalogCard(app, false)
                                Row(verticalAlignment=Alignment.CenterVertically) {
                                    Text("Yüklü: ${installedHayStoreVersionCode(context, app.packageName) ?: 0}  →  Yeni: ${app.versionName}",
                                        color=themeColor(Color(0xFF9DAFC4), LocalTheme.current), fontSize=8.sp, modifier=Modifier.weight(1f))
                                    GlassButton("Güncelle", Icons.Rounded.Download, onClick = {
                                        openCatalogDetail(app)
                                        when {
                                            app.minSdk > 0 && Build.VERSION.SDK_INT < app.minSdk ->
                                                catalogMessage = "Bu güncelleme Android API ${app.minSdk} veya üzerini gerektiriyor."
                                            app.compatibleApk() == null ->
                                                catalogMessage = "Bu cihazın işlemci mimarisi için uygun APK bulunamadı."
                                            else -> app.compatibleApk()?.let { queueCatalogDownload(app, it) }
                                        }
                                    })
                                }
                            }
                        }
                    }
                }
                "İndirilenler" -> {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                        .background(themeColor(Color(0xFF111C2A), LocalTheme.current))
                        .border(1.dp, Color.White.copy(alpha=.07f), RoundedCornerShape(18.dp))
                        .padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Download, null, tint=themeColor(Color(0xFFFFD36F), LocalTheme.current), modifier=Modifier.size(22.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text("İndirme yöneticisi", color=Color.White, fontSize=15.sp, fontWeight=FontWeight.Black)
                                Text("${downloadRows.size} indirme • ilerleme ve durum", color=themeColor(Color(0xFF9DAFC4), LocalTheme.current), fontSize=9.sp)
                            }
                        }
                        if (downloadRows.isEmpty()) {
                            Text("Henüz indirme yok. Mağazadan bir uygulama seçip İndir'e bas.", color=themeColor(Color(0xFF9DAFC4), LocalTheme.current), fontSize=11.sp)
                        } else downloadRows.take(30).forEach { item ->
                            val pendingPrefs = context.getSharedPreferences("haystore_pending_downloads", Context.MODE_PRIVATE)
                            val expectedSha = pendingPrefs.getString("sha_${item.id}", "").orEmpty()
                            val apiDownload = pendingPrefs.getBoolean("api_${item.id}", false)
                            val alreadyInstalled = item.installedVersion != null && item.targetVersion > 0L &&
                                item.installedVersion >= item.targetVersion
                            val stateLabel = if (alreadyInstalled) "Yüklendi • v${item.targetVersionName}" else when(item.status) {
                                DownloadManager.STATUS_PENDING -> "Sırada"
                                DownloadManager.STATUS_RUNNING -> "İndiriliyor"
                                DownloadManager.STATUS_PAUSED -> "Duraklatıldı"
                                DownloadManager.STATUS_SUCCESSFUL -> "İndirme tamamlandı"
                                DownloadManager.STATUS_FAILED -> "Başarısız"
                                else -> "Hazırlanıyor"
                            }
                            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .background(themeColor(Color(0xFF192638), LocalTheme.current)).padding(11.dp),
                                verticalArrangement=Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment=Alignment.CenterVertically) {
                                    Text(item.title.ifBlank { "Uygulama" }, color=Color.White, fontSize=10.sp, fontWeight=FontWeight.Bold,
                                        modifier=Modifier.weight(1f), maxLines=1, overflow=TextOverflow.Ellipsis)
                                    Text(stateLabel, color=themeColor(Color(0xFFFFD36F), LocalTheme.current), fontSize=8.sp, fontWeight=FontWeight.Bold)
                                }
                                Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(99.dp)).background(Color.White.copy(alpha=.10f))) {
                                    Box(Modifier.fillMaxWidth(item.progress).height(6.dp).clip(RoundedCornerShape(99.dp))
                                        .background(Brush.horizontalGradient(listOf(themeColor(Color(0xFF48D7B0), LocalTheme.current), themeColor(Color(0xFFFFD36F), LocalTheme.current)))))
                                }
                                if (item.status == DownloadManager.STATUS_FAILED) {
                                    val failureText = when (item.reason) {
                                        DownloadManager.ERROR_CANNOT_RESUME -> "İndirme sürdürülemedi"
                                        DownloadManager.ERROR_DEVICE_NOT_FOUND -> "Depolama alanı bulunamadı"
                                        DownloadManager.ERROR_FILE_ALREADY_EXISTS -> "Dosya zaten mevcut"
                                        DownloadManager.ERROR_FILE_ERROR -> "Dosya yazma hatası"
                                        DownloadManager.ERROR_HTTP_DATA_ERROR -> "Ağ/veri aktarım hatası"
                                        DownloadManager.ERROR_INSUFFICIENT_SPACE -> "Depolama alanı yetersiz"
                                        DownloadManager.ERROR_TOO_MANY_REDIRECTS -> "Çok fazla yönlendirme"
                                        DownloadManager.ERROR_UNHANDLED_HTTP_CODE -> "Sunucu indirmeyi reddetti"
                                        DownloadManager.ERROR_UNKNOWN -> "Bilinmeyen indirme hatası"
                                        else -> "İndirme hatası (kod ${item.reason})"
                                    }
                                    Text(failureText, color = themeColor(Color(0xFFFF9A91), LocalTheme.current), fontSize = 8.sp)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(if(item.totalBytes>0L) "${item.downloadedBytes/1024/1024} / ${item.totalBytes/1024/1024} MB • ${(item.progress*100).toInt()}%" else "${item.downloadedBytes/1024/1024} MB",
                                        color=themeColor(Color(0xFF9DAFC4), LocalTheme.current), fontSize=8.sp,
                                        modifier = Modifier.weight(1f))
                                    if (item.status == DownloadManager.STATUS_SUCCESSFUL && (expectedSha.isNotBlank() || apiDownload) && !alreadyInstalled) {
                                        GlassButton("Kur", Icons.Rounded.Verified, onClick = {
                                            runCatching {
                                                val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                                                val uri = manager.getUriForDownloadedFile(item.id) ?: error("İndirilen APK bulunamadı.")
                                                val expectedPackage = pendingPrefs.getString("package_${item.id}", "").orEmpty()
                                                val expectedVersionName = pendingPrefs.getString("version_name_${item.id}", "").orEmpty()
                                                if (!verifyTvStoreApk(context, uri, expectedSha, expectedPackage, item.targetVersion, expectedVersionName)) {
                                                    manager.remove(item.id)
                                                    error("APK imzası doğrulanamadı; kurulum güvenlik nedeniyle engellendi.")
                                                }
                                                val installIntent = Intent(Intent.ACTION_VIEW).apply {
                                                    setDataAndType(uri, "application/vnd.android.package-archive")
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                                context.startActivity(installIntent)
                                                // Keep the verified APK record until the user clears it.
                                                // If Android's installer is cancelled, the user can retry from Download Manager.
                                                catalogMessage = if (apiDownload) "APK paket ve sürüm bilgileri doğrulandı. Android kurulum ekranı açıldı." else "APK imzası, paket adı ve sürümü doğrulandı. Android kurulum ekranı açıldı."
                                            }.onFailure { catalogMessage = it.message ?: "Kurulum başlatılamadı." }
                                        })
                                    }
                                    if (item.status == DownloadManager.STATUS_FAILED && pendingPrefs.getString("url_${item.id}", "").orEmpty().isNotBlank()) {
                                        GlassButton("Yeniden dene", Icons.Rounded.Refresh, onClick = {
                                            runCatching {
                                                val retryUrl = pendingPrefs.getString("url_${item.id}", "").orEmpty()
                                                val parsedRetry = Uri.parse(retryUrl)
                                                require(parsedRetry.scheme.equals("https", true) && !parsedRetry.host.isNullOrBlank() &&
                                                    parsedRetry.userInfo == null && parsedRetry.fragment == null) {
                                                    "Kayıtlı APK adresi güvenli değil; yeni katalogdan tekrar indir."
                                                }
                                                val retryName = pendingPrefs.getString("apk_name_${item.id}", "").orEmpty()
                                                    .ifBlank { "haystore-retry-${item.id}.apk" }
                                                val request = DownloadManager.Request(parsedRetry)
                                                    .setTitle(item.title.ifBlank { "HayStore uygulaması" })
                                                    .setDescription("HayStore • tekrar indiriliyor, kurulum öncesi imza doğrulanacak")
                                                    .setMimeType("application/vnd.android.package-archive")
                                                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                                    .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, retryName)
                                                val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                                                val newId = manager.enqueue(request)
                                                val editor = pendingPrefs.edit()
                                                listOf("sha_", "app_", "package_", "version_", "version_name_", "url_", "apk_name_", "api_").forEach { key ->
                                                    when (key) {
                                                        "version_" -> editor.putLong(key + newId, pendingPrefs.getLong(key + item.id, 0L))
                                                        "api_" -> editor.putBoolean(key + newId, pendingPrefs.getBoolean(key + item.id, false))
                                                        else -> editor.putString(key + newId, pendingPrefs.getString(key + item.id, "").orEmpty())
                                                    }
                                                }
                                                editor.apply()
                                                manager.remove(item.id)
                                                pendingPrefs.edit().remove("sha_${item.id}").remove("app_${item.id}")
                                                    .remove("package_${item.id}").remove("version_${item.id}")
                                                    .remove("version_name_${item.id}").remove("url_${item.id}")
                                                    .remove("apk_name_${item.id}").remove("api_${item.id}").apply()
                                                catalogMessage = "${item.title} yeniden indiriliyor."
                                            }.onFailure { catalogMessage = it.message ?: "İndirme yeniden başlatılamadı." }
                                        })
                                    }
                                    GlassButton(
                                        if (item.status == DownloadManager.STATUS_SUCCESSFUL || item.status == DownloadManager.STATUS_FAILED) "Temizle" else "İptal",
                                        Icons.Rounded.CloudOff,
                                        onClick = {
                                            runCatching {
                                                (context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).remove(item.id)
                                                pendingPrefs.edit().remove("sha_${item.id}").remove("app_${item.id}")
                                                    .remove("package_${item.id}").remove("version_${item.id}")
                                                    .remove("version_name_${item.id}").remove("url_${item.id}").remove("apk_name_${item.id}").remove("api_${item.id}").apply()
                                                catalogMessage = if (item.status == DownloadManager.STATUS_SUCCESSFUL) "İndirme geçmişi temizlendi." else "İndirme iptal edildi."
                                            }.onFailure { catalogMessage = it.message ?: "İndirme kaldırılamadı." }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                "TV Kataloğu", "Uygulamalar", "Oyunlar", "Launcherlar" -> {
                    val detailApp = selectedCatalogApp
                    if (detailApp != null) {
                        val availableVersions = catalogVersions.ifEmpty { detailApp.releases }
                        val chosenRelease = availableVersions.firstOrNull { it.tag.equals(selectedCatalogVersion, true) }
                        val currentVersionSelected = selectedCatalogVersion.removePrefix("v")
                            .equals(detailApp.versionName.removePrefix("v"), true) || selectedCatalogVersion.isBlank()
                        val deviceSdkCompatible = detailApp.minSdk <= 0 || Build.VERSION.SDK_INT >= detailApp.minSdk
                        val selectedApk = if (!deviceSdkCompatible) null else {
                            chosenRelease?.compatibleApk()
                                ?: if (currentVersionSelected) detailApp.compatibleApk() else null
                        }

                        GlassButton("Mağazaya dön", Icons.Rounded.ArrowBack, onClick = { selectedCatalogApp = null })
                        Box(Modifier.fillMaxWidth().height(if (screenWidth >= 1200) 236.dp else if (tvLayout) 200.dp else 150.dp).clip(RoundedCornerShape(20.dp))
                            .background(Brush.horizontalGradient(listOf(themeColor(Color(0xFF173B4C), LocalTheme.current),
                                themeColor(Color(0xFF20243C), LocalTheme.current), themeColor(Color(0xFF34233B), LocalTheme.current))))) {
                            if (detailApp.bannerUrl.startsWith("https://")) {
                                AsyncImage(model = detailApp.bannerUrl, contentDescription = detailApp.name,
                                    modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            }
                            Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(
                                listOf(Color(0xEE091522), Color(0xBA101B2B), Color(0x66101420))
                            )))
                            Row(Modifier.fillMaxSize().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(76.dp).clip(RoundedCornerShape(15.dp))
                                    .background(themeColor(Color(0xFF1B9B8A), LocalTheme.current))) {
                                    if (detailApp.iconUrl.startsWith("https://")) {
                                        AsyncImage(model = detailApp.iconUrl, contentDescription = detailApp.name,
                                            modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                    } else Text(detailApp.name.take(1).uppercase(), modifier = Modifier.align(Alignment.Center),
                                        color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Black)
                                }
                                Spacer(Modifier.width(13.dp))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(detailApp.name, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Black,
                                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(detailApp.summary, color = themeColor(Color(0xFFE0E7F0), LocalTheme.current),
                                        fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(detailApp.maker.ifBlank { detailApp.repo } + " • " + storeCategoryLabel(detailApp.category),
                                        color = themeColor(Color(0xFFFFD36F), LocalTheme.current), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "★ " + detailApp.stars + " GitHub yıldızı",
                                "↓ " + detailApp.downloads + " indirme",
                                "v" + detailApp.versionName,
                                detailApp.license.ifBlank { "Lisans bilgisi yok" }
                            ).forEach { value ->
                                Box(Modifier.clip(RoundedCornerShape(9.dp))
                                    .background(themeColor(Color(0xFF172333), LocalTheme.current))
                                    .padding(horizontal = 10.dp, vertical = 7.dp)) {
                                    Text(value, color = themeColor(Color(0xFFBBD8D0), LocalTheme.current), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Text("PAKET VE CİHAZ UYUMLULUĞU", color = themeColor(Color(0xFFFFD36F), LocalTheme.current),
                            fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                        Text(
                            detailApp.packageName.ifBlank { "Paket adı belirtilmemiş" } +
                                " • Minimum Android API " + (if (detailApp.minSdk > 0) detailApp.minSdk.toString() else "bilinmiyor"),
                            color = themeColor(Color(0xFFB7C7D9), LocalTheme.current), fontSize = 9.sp
                        )
                        Text("AÇIKLAMA", color = themeColor(Color(0xFFFFD36F), LocalTheme.current),
                            fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                        Text(detailApp.description.ifBlank { detailApp.summary.ifBlank { "Geliştirici açıklama eklememiş." } },
                            color = themeColor(Color(0xFFD0D9E6), LocalTheme.current), fontSize = 10.sp)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("GELİŞTİRİCİ", color = themeColor(Color(0xFFFFD36F), LocalTheme.current),
                                fontSize = 9.sp, fontWeight = FontWeight.Black)
                            Text(detailApp.maker.ifBlank { "Belirtilmemiş" }, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text("• " + detailApp.repo, color = themeColor(Color(0xFF9DAFC4), LocalTheme.current), fontSize = 8.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        GlassButton("Geliştirici deposunu aç", Icons.Rounded.Verified, onClick = {
                            if (detailApp.repo.matches(Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$"))) {
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/" + detailApp.repo))) }
                                    .onFailure { catalogMessage = "Geliştirici sayfası açılamadı." }
                            }
                        })

                        if (catalogScreenshots.isNotEmpty()) {
                            Text("UYGULAMA GÖRSELLERİ", color = themeColor(Color(0xFFFFD36F), LocalTheme.current),
                                fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                catalogScreenshots.forEachIndexed { index, imageUrl ->
                                    Box(Modifier.width(190.dp).height(108.dp).clip(RoundedCornerShape(10.dp))
                                        .background(themeColor(Color(0xFF172333), LocalTheme.current))) {
                                        AsyncImage(model = imageUrl, contentDescription = detailApp.name + " görsel " + (index + 1),
                                            modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                    }
                                }
                            }
                        } else if (catalogDetailsBusy) {
                            Text("Geliştirici görselleri aranıyor…", color = themeColor(Color(0xFF9DAFC4), LocalTheme.current), fontSize = 9.sp)
                        }

                        Text("SÜRÜM SEÇİMİ", color = themeColor(Color(0xFFFFD36F), LocalTheme.current),
                            fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                        if (catalogDetailsBusy) {
                            Text("Sürüm geçmişi yükleniyor…", color = themeColor(Color(0xFF9DAFC4), LocalTheme.current), fontSize = 9.sp)
                        }
                        if (availableVersions.isNotEmpty()) {
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                availableVersions.forEach { release ->
                                    FocusBox(Modifier.height(34.dp), RoundedCornerShape(9.dp),
                                        selected = selectedCatalogVersion.equals(release.tag, true),
                                        onClick = { selectedCatalogVersion = release.tag }) { focused ->
                                        Box(Modifier.clip(RoundedCornerShape(9.dp))
                                            .background(if (focused || selectedCatalogVersion.equals(release.tag, true))
                                                themeColor(Color(0xFF24465A), LocalTheme.current)
                                            else themeColor(Color(0xFF151F2C), LocalTheme.current))
                                            .padding(horizontal = 12.dp, vertical = 7.dp), contentAlignment = Alignment.Center) {
                                            Text(release.tag, color = if (focused || selectedCatalogVersion.equals(release.tag, true))
                                                themeColor(Color(0xFFFFD36F), LocalTheme.current)
                                            else themeColor(Color(0xFFB7C7D9), LocalTheme.current),
                                                fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        } else {
                            Text("Sürüm geçmişi bulunamadı. Güncel sürüm: " + detailApp.versionName,
                                color = themeColor(Color(0xFF9DAFC4), LocalTheme.current), fontSize = 9.sp)
                        }
                        if (chosenRelease?.date?.isNotBlank() == true) {
                            Text("Yayın tarihi: " + chosenRelease.date,
                                color = themeColor(Color(0xFF9DAFC4), LocalTheme.current), fontSize = 9.sp)
                        }
                        if (!chosenRelease?.notes.isNullOrBlank()) {
                            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp))
                                .background(themeColor(Color(0xFF141E2B), LocalTheme.current)).padding(11.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("BU SÜRÜMDEKİ YENİLİKLER", color = themeColor(Color(0xFFFFD36F), LocalTheme.current),
                                    fontSize = 9.sp, fontWeight = FontWeight.Black)
                                Text(chosenRelease?.notes.orEmpty().take(2400),
                                    color = themeColor(Color(0xFFD0D9E6), LocalTheme.current), fontSize = 9.sp)
                            }
                        }
                        if (selectedApk != null) {
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .background(themeColor(Color(0xFF142538), LocalTheme.current))
                                .padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("Cihazına uygun APK", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Text(selectedApk.abi + " • " + ((selectedApk.size / (1024 * 1024)).coerceAtLeast(1)) + " MB",
                                        color = themeColor(Color(0xFF9DAFC4), LocalTheme.current), fontSize = 8.sp)
                                }
                                GlassButton("İndir ve kur", Icons.Rounded.Download, onClick = {
                                    queueCatalogDownload(
                                        detailApp,
                                        selectedApk,
                                        if (currentVersionSelected) detailApp.versionCode else 0L,
                                        if (currentVersionSelected) detailApp.versionName else ""
                                    )
                                })
                            }
                        } else {
                            Text(
                                if (!deviceSdkCompatible) "Bu uygulama Android API ${detailApp.minSdk} veya üzerini gerektiriyor. Cihaz API: ${Build.VERSION.SDK_INT}."
                                else "Cihazının işlemci mimarisiyle uyumlu APK bulunamadı. Yanlış mimarideki dosya indirmeye sunulmaz.",
                                color = themeColor(Color(0xFFFFC46B), LocalTheme.current), fontSize = 9.sp
                            )
                        }
                        if (detailApp.apks.size > 1) {
                            Text("DİĞER APK İNDİRME SEÇENEKLERİ", color=themeColor(Color(0xFFFFD36F), LocalTheme.current),
                                fontSize=10.sp, fontWeight=FontWeight.Black, letterSpacing=1.sp)
                            detailApp.apks.forEach { variant ->
                                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                    .background(themeColor(Color(0xFF172333), LocalTheme.current)).padding(horizontal=10.dp, vertical=8.dp),
                                    verticalAlignment=Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f), verticalArrangement=Arrangement.spacedBy(2.dp)) {
                                        Text(variant.name.ifBlank { variant.abi }, color=Color.White, fontSize=9.sp, fontWeight=FontWeight.Bold)
                                        Text("${variant.abi} • ${(variant.size / (1024 * 1024)).coerceAtLeast(1)} MB",
                                            color=themeColor(Color(0xFF9DAFC4), LocalTheme.current), fontSize=8.sp)
                                    }
                                    GlassButton("İndir", Icons.Rounded.Download, onClick = { queueCatalogDownload(detailApp, variant) })
                                }
                            }
                        }
                        Text("İndirme sonrasında APK geliştirici sertifikası doğrulanır; imza uyuşmazsa kurulum durdurulur.",
                            color = themeColor(Color(0xFF91A4BA), LocalTheme.current), fontSize = 8.sp)

                        Text("GITHUB TOPLULUK VERİLERİ", color = themeColor(Color(0xFFFFD36F), LocalTheme.current),
                            fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                        val liveGithub = githubStats
                        if (liveGithub != null) {
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    "★ ${liveGithub.stars} GitHub yıldızı",
                                    "↓ ${liveGithub.downloads} APK indirmesi"
                                ).forEach { value ->
                                    Box(Modifier.clip(RoundedCornerShape(9.dp))
                                        .background(themeColor(Color(0xFF172333), LocalTheme.current))
                                        .padding(horizontal = 10.dp, vertical = 7.dp)) {
                                        Text(value, color = themeColor(Color(0xFFBBD8D0), LocalTheme.current), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Text("Yıldız sayısı GitHub topluluk ilgisini gösterir; 5 yıldızlı mağaza puanı değildir.",
                                color = themeColor(Color(0xFF91A4BA), LocalTheme.current), fontSize = 8.sp)
                            Text("GITHUB YORUMLARI", color = themeColor(Color(0xFFFFD36F), LocalTheme.current),
                                fontSize = 9.sp, fontWeight = FontWeight.Black)
                            if (liveGithub.feedback.isEmpty()) {
                                Text("Bu depoda herkese açık issue yorumu bulunamadı.",
                                    color = themeColor(Color(0xFF9DAFC4), LocalTheme.current), fontSize = 9.sp)
                            } else liveGithub.feedback.take(8).forEach { feedback ->
                                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                    .background(themeColor(Color(0xFF141E2B), LocalTheme.current)).padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(feedback.author + " • " + feedback.createdAt,
                                        color = themeColor(Color(0xFFFFD36F), LocalTheme.current), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                    Text(feedback.issueTitle, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    Text(feedback.body, color = themeColor(Color(0xFFD0D9E6), LocalTheme.current), fontSize = 9.sp,
                                        maxLines = 5, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        } else if (catalogDetailsBusy) {
                            Text("GitHub indirme ve topluluk verileri yükleniyor…",
                                color = themeColor(Color(0xFF9DAFC4), LocalTheme.current), fontSize = 9.sp)
                        } else {
                            Text("Bu uygulamanın GitHub deposundan doğrulanabilir istatistik alınamadı.",
                                color = themeColor(Color(0xFF9DAFC4), LocalTheme.current), fontSize = 9.sp)
                        }
                        Text("HAYSTORE KULLANICI PUANI VE YORUMU", color = themeColor(Color(0xFFFFD36F), LocalTheme.current),
                            fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                        if (storeReviews.isNotEmpty()) {
                            val averageRating = storeReviews.map { it.rating }.average()
                            Text(String.format(java.util.Locale.getDefault(), "%.1f / 5 • %d bu cihazdaki değerlendirme", averageRating, storeReviews.size),
                                color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        } else {
                            Text("HayStore hesabına bağlı ortak puanlama servisi bulunmadığından bu puanlar yalnızca bu cihazda tutulur.",
                                color = themeColor(Color(0xFF9DAFC4), LocalTheme.current), fontSize = 9.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            (1..5).forEach { value ->
                                FocusBox(Modifier.size(34.dp), RoundedCornerShape(8.dp),
                                    selected = reviewRating == value, onClick = { reviewRating = value }) { focused ->
                                    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp))
                                        .background(if (focused || reviewRating == value) themeColor(Color(0xFF604A20), LocalTheme.current)
                                            else themeColor(Color(0xFF172333), LocalTheme.current)),
                                        contentAlignment = Alignment.Center) {
                                        Text(if (value <= reviewRating) "★" else "☆",
                                            color = themeColor(Color(0xFFFFD36F), LocalTheme.current), fontSize = 19.sp)
                                    }
                                }
                            }
                        }
                        OutlinedTextField(value = reviewDraft, onValueChange = { reviewDraft = it },
                            modifier = Modifier.fillMaxWidth(), label = { Text("Yorumunu yaz") },
                            placeholder = { Text("Uygulama hakkındaki deneyimin…") }, minLines = 2, maxLines = 4,
                            colors = hayStoreFieldColors())
                        GlassButton("Puanı ve yorumu kaydet", Icons.Rounded.Verified, onClick = { submitCatalogReview() })
                        storeReviews.asReversed().take(5).forEach { review ->
                            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                .background(themeColor(Color(0xFF141E2B), LocalTheme.current)).padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("★".repeat(review.rating) + " • Bu cihaz", color = themeColor(Color(0xFFFFD36F), LocalTheme.current),
                                    fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text(review.comment, color = themeColor(Color(0xFFD0D9E6), LocalTheme.current), fontSize = 9.sp)
                            }
                        }
                    } else {
                            Text("Henüz bu cihazda değerlendirme yok. İlk puanı sen verebilirsin.",
                                color = themeColor(Color(0xFF9DAFC4), LocalTheme.current), fontSize = 9.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            (1..5).forEach { value ->
                                FocusBox(Modifier.size(34.dp), RoundedCornerShape(8.dp),
                                    selected = reviewRating == value, onClick = { reviewRating = value }) { focused ->
                                    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp))
                                        .background(if (focused || reviewRating == value) themeColor(Color(0xFF604A20), LocalTheme.current)
                                            else themeColor(Color(0xFF172333), LocalTheme.current)),
                                        contentAlignment = Alignment.Center) {
                                        Text(if (value <= reviewRating) "★" else "☆",
                                            color = themeColor(Color(0xFFFFD36F), LocalTheme.current), fontSize = 19.sp)
                                    }
                                }
                            }
                        }
                        OutlinedTextField(value = reviewDraft, onValueChange = { reviewDraft = it },
                            modifier = Modifier.fillMaxWidth(), label = { Text("Yorumunu yaz") },
                            placeholder = { Text("Uygulama hakkındaki deneyimin…") }, minLines = 2, maxLines = 4,
                            colors = hayStoreFieldColors())
                        GlassButton("Puanı ve yorumu kaydet", Icons.Rounded.Verified, onClick = { submitCatalogReview() })
                        storeReviews.asReversed().take(5).forEach { review ->
                            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                .background(themeColor(Color(0xFF141E2B), LocalTheme.current)).padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("★".repeat(review.rating) + " • Bu cihaz", color = themeColor(Color(0xFFFFD36F), LocalTheme.current),
                                    fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text(review.comment, color = themeColor(Color(0xFFD0D9E6), LocalTheme.current), fontSize = 9.sp)
                            }
                        }
                        Text("Not: Bu sürümde yorumlar cihazında saklanır. Herkese açık ortak puan ve yorum akışı için HayStore sunucusunda değerlendirme API'si gerekir.",
                            color = themeColor(Color(0xFF91A4BA), LocalTheme.current), fontSize = 8.sp)
                    } else {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(value = catalogQuery, onValueChange = { catalogQuery = it; catalogVisibleLimit = 48 },
                                modifier = Modifier.weight(1f), singleLine = true, label = { Text("Uygulama, oyun veya launcher ara") },
                                colors = hayStoreFieldColors())
                            Spacer(Modifier.width(8.dp))
                            GlassButton(if (catalogBusy) "Bekle…" else "Yenile", Icons.Rounded.Refresh, onClick = { loadTvCatalog() })
                        }
                        Text(catalogMessage, color = themeColor(Color(0xFF9DAFC4), LocalTheme.current), fontSize = 9.sp)

                        val scopedApps = when (tab) {
                            "Oyunlar" -> catalogApps.filter { it.storeKind() == "Oyun" }
                            "Launcherlar" -> catalogApps.filter { it.storeKind() == "Launcher" }
                            "Uygulamalar" -> catalogApps.filter { it.storeKind() == "Uygulama" }
                            else -> catalogApps
                        }.filter { app ->
                            val metadata = (app.category + " " + app.topics.joinToString(" ") + " " +
                                app.name + " " + app.summary).lowercase(java.util.Locale.ROOT)
                            when (selectedQuickFilter) {
                                "Uygulamalar" -> app.storeKind() == "Uygulama"
                                "Film & Dizi" -> listOf("film", "movie", "dizi", "series", "video", "stream", "vod", "sinema")
                                    .any { metadata.contains(it) }
                                "Canlı TV" -> listOf("iptv", "canlı tv", "live tv", "tv kanal", "channel", "m3u")
                                    .any { metadata.contains(it) }
                                "Araçlar" -> listOf("araç", "tool", "utility", "sistem", "system", "dosya", "file", "launcher tool")
                                    .any { metadata.contains(it) }
                                "Eğitim" -> listOf("eğitim", "education", "learn", "öğren", "kurs", "course", "school")
                                    .any { metadata.contains(it) }
                                else -> true
                            }
                        }
                        val catalogCategories = listOf("Tümü") + scopedApps.map { storeCategoryLabel(it.category) }
                            .distinct().sorted()
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            catalogCategories.forEach { category ->
                                FocusBox(Modifier.height(34.dp), RoundedCornerShape(10.dp),
                                    selected = selectedTvCategory == category,
                                    onClick = { selectedTvCategory = category; catalogVisibleLimit = 48 }) { focused ->
                                    Box(Modifier.clip(RoundedCornerShape(10.dp))
                                        .background(if (focused || selectedTvCategory == category)
                                            themeColor(Color(0xFF24465A), LocalTheme.current)
                                        else themeColor(Color(0xFF151F2C), LocalTheme.current))
                                        .padding(horizontal = 12.dp, vertical = 7.dp), contentAlignment = Alignment.Center) {
                                        Text(category, color = if (focused || selectedTvCategory == category)
                                            themeColor(Color(0xFFFFD36F), LocalTheme.current)
                                        else themeColor(Color(0xFFB7C7D9), LocalTheme.current),
                                            fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                }
                            }
                        }
                        val visibleCatalogApps = scopedApps.filter { app ->
                            (selectedTvCategory == "Tümü" || storeCategoryLabel(app.category).equals(selectedTvCategory, true)) &&
                                (catalogQuery.isBlank() || app.name.contains(catalogQuery, true) ||
                                    app.summary.contains(catalogQuery, true) || app.description.contains(catalogQuery, true) ||
                                    app.category.contains(catalogQuery, true) || app.packageName.contains(catalogQuery, true) ||
                                    app.maker.contains(catalogQuery, true) || app.topics.any { it.contains(catalogQuery, true) })
                        }.let { filtered ->
                            when (catalogSort) {
                                "İndirme" -> filtered.sortedByDescending { it.downloads }
                                "A-Z" -> filtered.sortedBy { it.name.lowercase(java.util.Locale.ROOT) }
                                "Popüler" -> filtered.sortedByDescending { it.stars }
                                else -> filtered.sortedWith(
                                    compareByDescending<TvStoreCatalogApp> { it.stars }
                                        .thenByDescending { it.downloads }
                                )
                            }
                        }

                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            listOf("Önerilen", "Popüler", "İndirme", "A-Z").forEach { sort ->
                                FocusBox(Modifier.height(32.dp), RoundedCornerShape(9.dp),
                                    selected = catalogSort == sort, onClick = { catalogSort = sort }) { focused ->
                                    Box(Modifier.clip(RoundedCornerShape(9.dp))
                                        .background(if (focused || catalogSort == sort)
                                            themeColor(Color(0xFF24465A), LocalTheme.current)
                                        else themeColor(Color(0xFF151F2C), LocalTheme.current))
                                        .padding(horizontal = 11.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center) {
                                        Text(sort, color = if (focused || catalogSort == sort)
                                            themeColor(Color(0xFFFFD36F), LocalTheme.current)
                                        else themeColor(Color(0xFFB7C7D9), LocalTheme.current),
                                            fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        if (tab == "TV Kataloğu" && catalogQuery.isBlank() && selectedTvCategory == "Tümü") {
                            HayStoreCatalogShelf("ÖNE ÇIKANLAR", visibleCatalogApps.take(10), { openCatalogDetail(it) })
                            HayStoreCatalogShelf("EN ÇOK İNDİRİLENLER",
                                visibleCatalogApps.sortedByDescending { it.downloads }.take(10), { openCatalogDetail(it) })
                            HayStoreCatalogShelf("POPÜLER OYUNLAR",
                                catalogApps.filter { it.storeKind() == "Oyun" }.sortedByDescending { it.stars }.take(10), { openCatalogDetail(it) })
                            HayStoreCatalogShelf("LAUNCHERLAR",
                                catalogApps.filter { it.storeKind() == "Launcher" }.sortedByDescending { it.stars }.take(10), { openCatalogDetail(it) })
                        }
                        Text(when (tab) {
                            "Oyunlar" -> "OYUNLAR"
                            "Launcherlar" -> "ANDROID LAUNCHERLARI"
                            "Uygulamalar" -> "UYGULAMALAR"
                            else -> "TÜM MAĞAZA"
                        }, color = themeColor(Color(0xFFFFD36F), LocalTheme.current),
                            fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                        val catalogColumns = if (screenWidth >= 1200) 3 else if (screenWidth >= 650) 2 else 1
                        visibleCatalogApps.take(catalogVisibleLimit).chunked(catalogColumns).forEach { appRow ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                appRow.forEach { app ->
                                    Box(Modifier.weight(1f)) {
                                        FocusBox(
                                            Modifier.fillMaxWidth().height(if (screenWidth >= 1200) 156.dp else if (tvLayout) 138.dp else 108.dp),
                                            RoundedCornerShape(14.dp),
                                            onClick = { openCatalogDetail(app) }
                                        ) { focused ->
                                            HayStoreCatalogCard(app, focused)
                                        }
                                    }
                                }
                                repeat(catalogColumns - appRow.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                        if (visibleCatalogApps.isEmpty()) {
                            Text("Bu kategori veya arama için uygulama bulunamadı.",
                                color = themeColor(Color(0xFF9DAFC4), LocalTheme.current), fontSize = 10.sp)
                        } else if (visibleCatalogApps.size > catalogVisibleLimit) {
                            Text(catalogVisibleLimit.toString() + " / " + visibleCatalogApps.size + " uygulama gösteriliyor.",
                                color = themeColor(Color(0xFF9DAFC4), LocalTheme.current), fontSize = 9.sp)
                            GlassButton("60 uygulama daha göster", Icons.Rounded.Apps, onClick = {
                                catalogVisibleLimit = (catalogVisibleLimit + 60).coerceAtMost(visibleCatalogApps.size)
                            })
                        } else {
                            Text("Toplam " + visibleCatalogApps.size + " kayıt listelendi.",
                                color = themeColor(Color(0xFF9DAFC4), LocalTheme.current), fontSize = 9.sp)
                        }
                    }
                }
                "Yüklüler" -> {
                    val installedApps = remember(context) {
                        runCatching {
                            val pm = context.packageManager
                            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                            pm.queryIntentActivities(intent, 0)
                                .distinctBy { it.activityInfo.packageName }
                                .filter { it.activityInfo.packageName != context.packageName }
                                .sortedBy { pm.getApplicationLabel(it.activityInfo.applicationInfo).toString().lowercase() }
                        }.getOrDefault(emptyList())
                    }
                    Text("CİHAZDA YÜKLÜ UYGULAMALAR", color = themeColor(Color(0xFFFFD36F), LocalTheme.current),
                        fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                    Text("${installedApps.size} uygulama • Açmak için kartı seç", color = themeColor(Color(0xFF9DAFC4), LocalTheme.current), fontSize = 9.sp)
                    if (installedApps.isEmpty()) {
                        Text("Cihazda listelenebilen uygulama bulunamadı.", color = themeColor(Color(0xFF9DAFC4), LocalTheme.current), fontSize = 11.sp)
                    } else {
                        installedApps.forEach { resolve ->
                            val appInfo = resolve.activityInfo.applicationInfo
                            val appLabel = context.packageManager.getApplicationLabel(appInfo).toString()
                            val version = runCatching {
                                context.packageManager.getPackageInfo(resolve.activityInfo.packageName, 0).versionName.orEmpty()
                            }.getOrDefault("")
                            val appIcon = remember(resolve.activityInfo.packageName) {
                                loadHayStoreAppIcon(context, appInfo)
                            }
                            FocusBox(Modifier.fillMaxWidth().height(if (screenWidth >= 1200) 78.dp else 64.dp),
                                RoundedCornerShape(13.dp), onClick = {
                                    runCatching {
                                        val launchIntent = context.packageManager.getLaunchIntentForPackage(resolve.activityInfo.packageName)
                                            ?: error("Bu uygulama için başlatma ekranı bulunamadı.")
                                        context.startActivity(launchIntent)
                                    }.onFailure {
                                        Toast.makeText(context, it.message ?: "Uygulama açılamadı.", Toast.LENGTH_SHORT).show()
                                    }
                                }) { focused ->
                                Row(Modifier.fillMaxSize().clip(RoundedCornerShape(13.dp))
                                    .background(if (focused) LocalTheme.current.hues.a.copy(alpha = .20f)
                                        else themeColor(Color(0xFF141E2B), LocalTheme.current))
                                    .border(if (focused) 2.dp else 1.dp,
                                        if (focused) LocalTheme.current.hues.a else themeColor(Color(0xFF26384A), LocalTheme.current),
                                        RoundedCornerShape(13.dp))
                                    .padding(horizontal = 13.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                                    Box(Modifier.size(if (screenWidth >= 1200) 52.dp else 42.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(themeColor(Color(0xFF203249), LocalTheme.current)),
                                        contentAlignment = Alignment.Center) {
                                        if (appIcon != null) {
                                            Image(bitmap = appIcon.asImageBitmap(), contentDescription = appLabel,
                                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)))
                                        } else {
                                            Icon(Icons.Rounded.Apps, null, tint = LocalTheme.current.hues.a,
                                                modifier = Modifier.size(22.dp))
                                        }
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(appLabel, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                        Text(resolve.activityInfo.packageName + if (version.isNotBlank()) " • v$version" else "",
                                            color = themeColor(Color(0xFF9DAFC4), LocalTheme.current), fontSize = 8.sp, maxLines = 1)
                                    }
                                    Text("AÇ  →", color = LocalTheme.current.hues.a, fontSize = 9.sp, fontWeight = FontWeight.Black)
                                    Text("YÖNET", color = LocalTheme.current.hues.a, fontSize = 8.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                runCatching {
                                                    context.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                        Uri.fromParts("package", resolve.activityInfo.packageName, null)))
                                                }.onFailure { message = "Uygulama ayarları açılamadı." }
                                            }.padding(horizontal = 8.dp, vertical = 9.dp))
                                }
                            }
                        }
                    }
                }
                "Kaynaklar" -> {
                    Text("HayStore katalog kaynakları", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text("Kaynaklar HayStore içinde görüntülenir. Harici mağaza veya tarayıcı açılmaz; uygulamaları bu ekrandan indirirsin.", color = themeColor(Color(0xFF9DAFC4), LocalTheme.current), fontSize = 9.sp)
                    TvStoreSourcePresets.forEach { source ->
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp))
                            .background(themeColor(Color(0xFF141E2B), LocalTheme.current)).border(1.dp, themeColor(Color(0xFF26384A), LocalTheme.current), RoundedCornerShape(13.dp))
                            .padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(source.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(source.description, color = themeColor(Color(0xFFA7B7C9), LocalTheme.current), fontSize = 9.sp)
                            Text(source.url, color = themeColor(Color(0xFF72D6B1), LocalTheme.current), fontSize = 8.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            GlassButton("HayStore içinde görüntüle", Icons.Rounded.Verified, onClick = {
                                catalogSourceUrl = source.url
                                tab = "TV Kataloğu"
                                loadTvCatalog(source.url)
                            })
                        }
                    }
                    if (savedCatalogSources.isNotEmpty()) {
                        Text("Eklediğin kaynaklar", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        savedCatalogSources.sorted().forEach { savedUrl ->
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                .background(themeColor(Color(0xFF101A27), LocalTheme.current)).padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Text(savedUrl, color = themeColor(Color(0xFF9DAFC4), LocalTheme.current), fontSize = 8.sp,
                                    modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                GlassButton("Aç", Icons.Rounded.Refresh, onClick = {
                                    catalogSourceUrl = savedUrl
                                    tab = "TV Kataloğu"
                                    loadTvCatalog(savedUrl)
                                })
                                GlassButton("Sil", Icons.Rounded.CloudOff, onClick = {
                                    val updated = savedCatalogSources - savedUrl
                                    savedCatalogSources = updated
                                    prefs.edit().putStringSet("tv_catalog_sources", updated).apply()
                                    if (catalogSourceUrl == savedUrl) catalogSourceUrl = TvStoreSourcePresets.first().url
                                    catalogMessage = "Kaynak listeden kaldırıldı."
                                })
                            }
                        }
                    }
                    Text("Yeni katalog kaynağı", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("Yalnızca desteklenen JSON uygulama katalogları eklenir. Kaynak doğrulanınca uygulamalar HayStore listesinde görünür; dış siteye yönlendirme yapılmaz.", color = themeColor(Color(0xFF9DAFC4), LocalTheme.current), fontSize = 9.sp)
                    OutlinedTextField(value = customCatalogUrl, onValueChange = { customCatalogUrl = it },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        label = { Text("HTTPS katalog JSON adresi") },
                        placeholder = { Text("https://ornek.com/catalog.json") },
                        colors = hayStoreFieldColors())
                    GlassButton("Kaynağı ekle ve doğrula", Icons.Rounded.Verified, onClick = {
                        val url = customCatalogUrl.trim()
                        val parsed = runCatching { Uri.parse(url) }.getOrNull()
                        if (parsed?.scheme.equals("https", true) && !parsed?.host.isNullOrBlank() && parsed?.userInfo == null && parsed?.fragment == null) {
                            catalogSourceUrl = url
                            tab = "TV Kataloğu"
                            loadTvCatalog(url)
                        } else catalogMessage = "Kaynak eklenemedi. Tam ve güvenli HTTPS catalog.json adresi gir."
                    })
                }
                "Keşfet" -> {
                    OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
                        singleLine = true, label = { Text("Mağazada uygulama ara") }, leadingIcon = { Icon(Icons.Rounded.Search, null) },
                        colors = hayStoreFieldColors())
                    GlassButton("Ara", Icons.Rounded.Search, onClick = { selectedCategory = "Tümü"; refreshCatalog() })
                    val categories = listOf("Tümü") + apps.flatMap { it.categories }.distinct().sorted().take(12)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        categories.forEach { category ->
                            FocusBox(Modifier.height(34.dp), RoundedCornerShape(10.dp),
                                selected = selectedCategory == category,
                                onClick = { selectedCategory = category }) { focused ->
                                Box(Modifier.clip(RoundedCornerShape(10.dp))
                                    .background(if (focused || selectedCategory == category) themeColor(Color(0xFF24465A), LocalTheme.current) else themeColor(Color(0xFF151F2C), LocalTheme.current))
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                    contentAlignment = Alignment.Center) {
                                    Text(category, color = if (focused || selectedCategory == category) themeColor(Color(0xFFFFD36F), LocalTheme.current) else themeColor(Color(0xFFB7C7D9), LocalTheme.current),
                                        fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }
                    }
                    if (selected != null) {
                        val detail = selected!!
                        GlassButton("Listeye dön", Icons.Rounded.ArrowBack, onClick = { selected = null })
                        storeAppCard(detail.app, detail.downloads, server)
                        Text(detail.app.description.ifBlank { detail.app.summary }, color = themeColor(Color(0xFFB8C7D9), LocalTheme.current), fontSize = 11.sp)
                        detail.apks.filter { it.status == "published" }.forEach { apk ->
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(themeColor(Color(0xFF172333), LocalTheme.current)).padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("Sürüm ${apk.versionName.ifBlank { apk.versionCode.toString() }}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    Text(apk.fileName, color = themeColor(Color(0xFF92A5BB), LocalTheme.current), fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                GlassButton("İndir", Icons.Rounded.Download, onClick = {
                                    runCatching {
                                        require(detail.app.packageName.matches(Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+$"))) {
                                            "Uygulamanın paket adı eksik veya geçersiz; güvenli kurulum başlatılamadı."
                                        }
                                        val url = HayStoreApi.downloadUrl(server, apk.fileName)
                                        val downloadUri = Uri.parse(url)
                                        require(downloadUri.scheme.equals("https", true) && !downloadUri.host.isNullOrBlank()) {
                                            "Mağaza indirme adresi güvenli HTTPS değil."
                                        }
                                        val fileName = apk.fileName.substringAfterLast('/').replace(Regex("[^A-Za-z0-9._-]"), "_")
                                            .ifBlank { "haystore-${detail.app.packageName}.apk" }
                                        val request = DownloadManager.Request(downloadUri)
                                            .setTitle(detail.app.name)
                                            .setDescription("HayStore • paket ve sürüm kontrolünden sonra kurulum")
                                            .setMimeType("application/vnd.android.package-archive")
                                            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                            .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, fileName)
                                        val id = (context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
                                        context.getSharedPreferences("haystore_pending_downloads", Context.MODE_PRIVATE).edit()
                                            .putBoolean("api_$id", true)
                                            .putString("app_$id", detail.app.name)
                                            .putString("package_$id", detail.app.packageName)
                                            .putLong("version_$id", apk.versionCode)
                                            .putString("version_name_$id", apk.versionName)
                                            .putString("url_$id", url)
                                            .putString("apk_name_$id", fileName)
                                            .apply()
                                        pendingDownloadId = id
                                        message = "${detail.app.name} indiriliyor. Tamamlanınca APK kimliği doğrulanıp Android kurulum ekranı açılacak."
                                        tab = "İndirilenler"
                                    }.onFailure { message = it.message ?: "İndirme başlatılamadı." }
                                })
                            }
                        }
                    } else {
                        apps.filter { selectedCategory == "Tümü" || selectedCategory in it.categories }.forEach { app ->
                            FocusBox(Modifier.fillMaxWidth(), RoundedCornerShape(14.dp), onClick = { openDetail(app) }) { focused ->
                                storeAppCard(app, null, server, focused)
                            }
                        }
                    }
                }
                "Paylaş" -> {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(themeColor(Color(0xFF121C29), LocalTheme.current)).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text("Uygulamanı mağazaya gönder", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text("APK dosyan sunucuya yüklenir, manifest bilgileri okunur ve yayınlanmadan önce mağaza yöneticisinin onayına gönderilir.", color = themeColor(Color(0xFF9DAFC4), LocalTheme.current), fontSize = 10.sp)
                        OutlinedTextField(value = appName, onValueChange = { appName = it }, modifier = Modifier.fillMaxWidth(),
                            label = { Text("Uygulama adı") }, singleLine = true, colors = hayStoreFieldColors())
                        OutlinedTextField(value = appSummary, onValueChange = { appSummary = it }, modifier = Modifier.fillMaxWidth(),
                            label = { Text("Kısa açıklama") }, colors = hayStoreFieldColors())
                        GlassButton(if (uploadUri == null) "APK dosyası seç" else "APK seçildi • değiştir", Icons.Rounded.UploadFile,
                            onClick = { apkPicker.launch(arrayOf("application/vnd.android.package-archive", "application/octet-stream")) })
                        GlassButton(if (busy) "Yükleniyor…" else "Mağazaya gönder", Icons.Rounded.UploadFile, onClick = { uploadSelected() })
                        if (token.isBlank()) Text("Yükleme için Hesabım sekmesinden giriş yapmalısın.", color = themeColor(Color(0xFFFFD36F), LocalTheme.current), fontSize = 10.sp)
                    }
                }
                else -> {
                    if (token.isBlank()) {
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(themeColor(Color(0xFF121C29), LocalTheme.current)).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("HayStore hesabı", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Giriş", "Kayıt").forEach { mode ->
                                    GlassButton(mode, Icons.Rounded.AccountCircle, selected = authMode == mode) { authMode = mode }
                                }
                            }
                            OutlinedTextField(value = email, onValueChange = { email = it }, modifier = Modifier.fillMaxWidth(),
                                label = { Text("E-posta") }, singleLine = true, colors = hayStoreFieldColors())
                            if (authMode == "Kayıt") OutlinedTextField(value = username, onValueChange = { username = it },
                                modifier = Modifier.fillMaxWidth(), label = { Text("Kullanıcı adı") }, singleLine = true, colors = hayStoreFieldColors())
                            OutlinedTextField(value = password, onValueChange = { password = it }, modifier = Modifier.fillMaxWidth(),
                                label = { Text("Şifre (en az 8 karakter)") }, singleLine = true,
                                visualTransformation = PasswordVisualTransformation(), colors = hayStoreFieldColors())
                            GlassButton(if (busy) "İşleniyor…" else if (authMode == "Kayıt") "Hesap oluştur" else "Giriş yap",
                                Icons.Rounded.AccountCircle, onClick = { signInOrUp() })
                        }
                    } else {
                        Text("Giriş yapıldı: $email", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        GlassButton("Yüklediğim uygulamalar", Icons.Rounded.Apps, onClick = {
                            if (!busy) scope.launch {
                                busy = true
                                try { myApps = withContext(Dispatchers.IO) { HayStoreApi.myApps(server, token) } }
                                catch (e: Exception) { message = e.message ?: "Hesap uygulamaları alınamadı." }
                                finally { busy = false }
                            }
                        })
                        myApps.forEach { app -> storeAppCard(app, null, server) }
                        GlassButton("Oturumu kapat", Icons.Rounded.AccountCircle, onClick = {
                            token = ""; refreshToken = ""; myApps = emptyList()
                            prefs.edit().remove("access").remove("refresh").apply()
                            message = "Mağaza oturumu kapatıldı."
                        })
                    }
                }
            }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(themeColor(Color(0xFF111A25), LocalTheme.current)).padding(11.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(if (server.isBlank()) Icons.Rounded.CloudOff else Icons.Rounded.Apps, null,
                tint = if (server.isBlank()) themeColor(Color(0xFFFFC46B), LocalTheme.current) else themeColor(Color(0xFF72D6B1), LocalTheme.current), modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(8.dp))
            Text(message, color = themeColor(Color(0xFFB7C7D9), LocalTheme.current), fontSize = 9.sp)
        }
        }
    }
}


class HayStoreDownloadReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != DownloadManager.ACTION_DOWNLOAD_COMPLETE) return
        val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
        if (id < 0L) return
        val pending = context.getSharedPreferences("haystore_pending_downloads", Context.MODE_PRIVATE)
        val expectedSha = pending.getString("sha_$id", "").orEmpty()
        val expectedPackage = pending.getString("package_$id", "").orEmpty()
        val expectedVersion = pending.getLong("version_$id", 0L)
        val expectedVersionName = pending.getString("version_name_$id", "").orEmpty()
        val apiDownload = pending.getBoolean("api_$id", false)
        val appName = pending.getString("app_$id", "Uygulama").orEmpty()
        if (expectedSha.isBlank() && !apiDownload) return
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val downloadStatus = runCatching {
            manager.query(DownloadManager.Query().setFilterById(id)).use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                else DownloadManager.STATUS_FAILED
            }
        }.getOrDefault(DownloadManager.STATUS_FAILED)
        // Keep retry metadata for network/storage failures; the download screen offers a retry action.
        if (downloadStatus == DownloadManager.STATUS_FAILED || downloadStatus == DownloadManager.STATUS_PAUSED) return
        if (downloadStatus != DownloadManager.STATUS_SUCCESSFUL) return
        val apkUri = runCatching { manager.getUriForDownloadedFile(id) }.getOrNull()
        if (apkUri == null || !runCatching { verifyTvStoreApk(context, apkUri, expectedSha, expectedPackage, expectedVersion, expectedVersionName) }.getOrDefault(false)) {
            manager.remove(id)
            pending.edit().remove("sha_$id").remove("app_$id").remove("package_$id").remove("version_$id").remove("version_name_$id").remove("url_$id").remove("apk_name_$id").remove("api_$id").apply()
            return
        }
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val channelId = "haystore_download_install"
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            notificationManager.createNotificationChannel(NotificationChannel(
                channelId, "HayStore indirmeleri", NotificationManager.IMPORTANCE_HIGH
            ).apply { description = "İndirilen uygulamaları doğrulayıp kurulum ekranını açar." })
        }
        val installPending = PendingIntent.getActivity(
            context, id.toInt(), installIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("$appName kuruluma hazır")
            .setContentText("İndirme tamamlandı; APK paket ve sürüm bilgileri kontrol edildi. Kurmak için seç.")
            .setContentIntent(installPending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(id.toInt(), notification) }
        // Keep verified APK metadata until the user explicitly clears the download.
        // This allows retrying installation if the Android package installer is cancelled.
    }
}

private fun verifyTvStoreApk(
    context: Context,
    uri: Uri,
    expectedSha256: String,
    expectedPackageName: String = "",
    expectedVersionCode: Long = 0L,
    expectedVersionName: String = ""
): Boolean {
    if (expectedSha256.isNotBlank() &&
        (expectedSha256.length != 64 || expectedSha256.any { it !in "0123456789abcdefABCDEF" })) return false
    if (expectedSha256.isBlank() &&
        (expectedPackageName.isBlank() || (expectedVersionCode <= 0L && expectedVersionName.isBlank()))) return false
    val temp = File.createTempFile("haystore-verify-", ".apk", context.cacheDir)
    try {
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(temp).use { output -> input.copyTo(output) }
        } ?: return false
        val flags = if (android.os.Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }
        val info = context.packageManager.getPackageArchiveInfo(temp.absolutePath, flags) ?: return false
        if (expectedPackageName.isNotBlank() && !info.packageName.equals(expectedPackageName, ignoreCase = false)) return false
        val actualVersionCode = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }
        if (expectedVersionCode > 0L && actualVersionCode != expectedVersionCode) return false
        if (expectedVersionName.isNotBlank() && !info.versionName.equals(expectedVersionName, ignoreCase = false)) return false
        val signatures = (if (android.os.Build.VERSION.SDK_INT >= 28) {
            info.signingInfo?.apkContentsSigners
        } else {
            @Suppress("DEPRECATION")
            info.signatures
        }) ?: return false
        return expectedSha256.isBlank() || signatures.any { signature ->
            val digest = MessageDigest.getInstance("SHA-256").digest(signature.toByteArray())
                .joinToString("") { byte -> "%02x".format(byte) }
            digest.equals(expectedSha256, ignoreCase = true)
        }
    } finally { temp.delete() }
}

@Composable
private fun storeAppCard(app: HayStoreApp, downloads: Int?, server: String, focused: Boolean = false) {
    Row(Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.CutCornerShape(12.dp))
        .background(if (focused) LocalTheme.current.hues.a.copy(alpha = .22f) else themeColor(Color(0xFF141E2B), LocalTheme.current))
        .border(1.dp, if (focused) LocalTheme.current.hues.a else LocalTheme.current.border1.copy(alpha = .72f), androidx.compose.foundation.shape.CutCornerShape(12.dp))
        .padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        val iconUrl = app.iconPath.takeIf { it.isNotBlank() }?.let {
            if (it.startsWith("https://") || it.startsWith("http://")) it
            else server.trimEnd('/') + "/" + it.trimStart('/')
        }
        Box(Modifier.size(42.dp).clip(androidx.compose.foundation.shape.CutCornerShape(8.dp))
            .background(Brush.linearGradient(listOf(themeColor(Color(0xFF1B9B8A), LocalTheme.current), themeColor(Color(0xFF5354A3), LocalTheme.current)))),
            contentAlignment = Alignment.Center) {
            Text(app.name.take(1).uppercase(), color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Black)
            if (iconUrl != null) AsyncImage(
                model = iconUrl,
                contentDescription = app.name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(app.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(app.summary.ifBlank { app.packageName }, color = themeColor(Color(0xFFA7B7C9), LocalTheme.current), fontSize = 9.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("${app.author.ifBlank { "Topluluk geliştiricisi" }} • ${app.version.ifBlank { "Sürüm bilgisi" }}", color = themeColor(Color(0xFF6FD8C0), LocalTheme.current), fontSize = 8.sp, maxLines = 1)
        }
        if (downloads != null) Text("$downloads indirme", color = themeColor(Color(0xFFFFD36F), LocalTheme.current), fontSize = 8.sp)
    }
}

@Composable
private fun HayStoreCatalogCard(app: TvStoreCatalogApp, focused: Boolean) {
    val screenWidth = LocalConfiguration.current.screenWidthDp
    val context = LocalContext.current
    val installedVersion = remember(app.packageName) {
        installedHayStoreVersionCode(context, app.packageName)
    }
    val hasUpdate = installedVersion != null && app.versionCode > 0L && app.versionCode > installedVersion
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
        .background(if (focused) LocalTheme.current.hues.a.copy(alpha = .20f) else themeColor(Color(0xFF141E2B), LocalTheme.current))
        .border(if (focused) 2.dp else 1.dp,
            if (focused) themeColor(Color(0xFFFFD36F), LocalTheme.current) else themeColor(Color(0xFF26384A), LocalTheme.current),
            RoundedCornerShape(14.dp))
        .padding(if (screenWidth >= 1200) 16.dp else 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(if (screenWidth >= 1200) 76.dp else if (screenWidth >= 700) 64.dp else 54.dp).clip(RoundedCornerShape(12.dp))
            .background(Brush.linearGradient(listOf(themeColor(Color(0xFF1B9B8A), LocalTheme.current),
                themeColor(Color(0xFF5354A3), LocalTheme.current))))) {
            Text(app.name.take(1).uppercase(), modifier = Modifier.align(Alignment.Center),
                color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
            if (app.iconUrl.startsWith("https://")) {
                AsyncImage(model = app.iconUrl, contentDescription = app.name,
                    modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(app.name, color = Color.White, fontSize = if (screenWidth >= 1200) 16.sp else 12.sp, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(app.summary.ifBlank { app.description }, color = themeColor(Color(0xFFA7B7C9), LocalTheme.current),
                fontSize = 9.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(app.maker.ifBlank { app.repo } + " • " + storeCategoryLabel(app.category),
                color = themeColor(Color(0xFF72D6B1), LocalTheme.current), fontSize = 8.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("★ " + app.stars + " GitHub yıldızı • v" + app.versionName,
                color = themeColor(Color(0xFFFFD36F), LocalTheme.current), fontSize = 8.sp, maxLines = 1)
            if (installedVersion != null) {
                Text(
                    if (hasUpdate) "● GÜNCELLEME VAR" else "● CİHAZDA YÜKLÜ",
                    color = if (hasUpdate) themeColor(Color(0xFFFFC46B), LocalTheme.current)
                        else themeColor(Color(0xFF72D6B1), LocalTheme.current),
                    fontSize = 8.sp, fontWeight = FontWeight.Black, maxLines = 1
                )
            }
        }
        Text("İNCELE", color = if (focused) themeColor(Color(0xFFFFD36F), LocalTheme.current)
            else themeColor(Color(0xFF9DAFC4), LocalTheme.current),
            fontSize = 8.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun HayStoreCatalogShelf(
    title: String,
    apps: List<TvStoreCatalogApp>,
    onSelect: (TvStoreCatalogApp) -> Unit
) {
    if (apps.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(title, color = themeColor(Color(0xFFFFD36F), LocalTheme.current),
            fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            apps.forEach { app ->
                FocusBox(Modifier.width(if (LocalConfiguration.current.screenWidthDp >= 1400) 292.dp else if (LocalConfiguration.current.screenWidthDp >= 900) 254.dp else if (LocalConfiguration.current.screenWidthDp >= 700) 210.dp else 174.dp).height(if (LocalConfiguration.current.screenWidthDp >= 1200) 184.dp else if (LocalConfiguration.current.screenWidthDp >= 900) 164.dp else 126.dp), RoundedCornerShape(12.dp),
                    onClick = { onSelect(app) }) { focused ->
                    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(themeColor(Color(0xFF1B3346), LocalTheme.current),
                            themeColor(Color(0xFF25213D), LocalTheme.current))))
                        .border(if (focused) 2.dp else 1.dp,
                            if (focused) themeColor(Color(0xFFFFD36F), LocalTheme.current) else Color.White.copy(alpha = .12f),
                            RoundedCornerShape(12.dp))) {
                        if (app.bannerUrl.startsWith("https://")) {
                            AsyncImage(model = app.bannerUrl, contentDescription = app.name,
                                modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        } else if (app.iconUrl.startsWith("https://")) {
                            AsyncImage(model = app.iconUrl, contentDescription = app.name,
                                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(38.dp).clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop)
                        }
                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0xEE08111D))
                        )))
                        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(9.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(app.name, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(app.maker.ifBlank { app.repo } + " • ★ " + app.stars,
                                color = themeColor(Color(0xFFC6D5E5), LocalTheme.current), fontSize = 8.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun hayStoreFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedContainerColor = themeColor(Color(0xFF1A2635), LocalTheme.current),
    unfocusedContainerColor = themeColor(Color(0xFF1A2635), LocalTheme.current),
    cursorColor = themeColor(Color(0xFFFFD36F), LocalTheme.current),
    focusedBorderColor = themeColor(Color(0xFFFFD36F), LocalTheme.current),
    unfocusedBorderColor = themeColor(Color(0xFF40536A), LocalTheme.current),
    focusedLabelColor = themeColor(Color(0xFFFFD36F), LocalTheme.current),
    unfocusedLabelColor = themeColor(Color(0xFF9DAFC4), LocalTheme.current),
    focusedPlaceholderColor = themeColor(Color(0xFF8295AB), LocalTheme.current),
    unfocusedPlaceholderColor = themeColor(Color(0xFF8295AB), LocalTheme.current)
)
