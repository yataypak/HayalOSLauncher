package com.hayalos.launcher

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.graphics.Bitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import fi.iki.elonen.NanoHTTPD
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.Inet4Address
import java.net.NetworkInterface
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.Collections
import java.util.UUID
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Short-lived, token-protected phone remote on the local network.
 * The server is started only after the user explicitly opens the pairing dialog.
 */
internal data class HayCastRemoteItem(val sourceId: String, val id: String, val title: String, val kind: String, val group: String)
internal data class HayCastPairingRequest(val id: String, val deviceName: String)
internal data class HayCastPairedDevice(val id: String, val deviceName: String, val scopes: Set<String>, val connectedAt: Long, val isRelay: Boolean)

internal object HayTvPhoneRemote {
    private val mutableCommands = MutableSharedFlow<String>(extraBufferCapacity = 32)
    val commands = mutableCommands.asSharedFlow()
    private val mutablePlayerCommands = MutableSharedFlow<String>(extraBufferCapacity = 32)
    val playerCommands = mutablePlayerCommands.asSharedFlow()
    internal fun forwardPlayerCommand(action: String): Boolean =
        mutablePlayerCommands.subscriptionCount.value > 0 && mutablePlayerCommands.tryEmit(action)
    private val mutableAppLaunchRequests = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val appLaunchRequests = mutableAppLaunchRequests.asSharedFlow()
    private val mutableCastRequests = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val castRequests = mutableCastRequests.asSharedFlow()
    private val mutableTextRequests = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val textRequests = mutableTextRequests.asSharedFlow()
    private val mutableContentRequests = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val contentRequests = mutableContentRequests.asSharedFlow()
    private val mutableScreenCaptureRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val screenCaptureRequests = mutableScreenCaptureRequests.asSharedFlow()
    private val mutablePairingRequests = MutableSharedFlow<HayCastPairingRequest>(extraBufferCapacity = 8)
    private val mutableRelaySignals = MutableSharedFlow<JSONObject>(extraBufferCapacity = 16)
    val relaySignals = mutableRelaySignals.asSharedFlow()

    fun publishRelaySignal(message: JSONObject) {
        val phoneHash = message.optString("phoneHash")
        val kind = message.optString("kind")
        val signal = message.optJSONObject("signal") ?: return
        if (!phoneHash.matches(Regex("[a-f0-9]{64}")) || kind !in setOf("offer", "answer", "ice")) return
        mutableRelaySignals.tryEmit(JSONObject().put("phoneHash", phoneHash).put("kind", kind).put("signal", signal))
    }
    val pairingRequests = mutablePairingRequests.asSharedFlow()
    private val mutableTapRequests = MutableSharedFlow<String>(extraBufferCapacity = 8)
    private val mutablePowerRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 2)
    val tapRequests = mutableTapRequests.asSharedFlow()
    val powerRequests = mutablePowerRequests.asSharedFlow()
    private val mutableSwipeRequests = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val swipeRequests = mutableSwipeRequests.asSharedFlow()
    @Volatile private var screenSnapshot: ByteArray? = null
    @Volatile private var screenCaptureLatch: CountDownLatch? = null
    @Volatile private var screenError: String = ""
    @Volatile private var contentCatalog: List<HayCastRemoteItem> = emptyList()
    private const val CONTENT_PREFS = "haycast_remote_content_catalog"
    private const val CONTENT_KEY = "items_v1"
    @Volatile private var transferStore: HayCastFileTransferStore? = null

    @Volatile private var server: NanoHTTPD? = null
    @Volatile private var serverHostAddress: String = ""
    @Volatile private var activeConnectionUrl: String = ""
    @Volatile private var relayStartGeneration: Long = 0L
    @Volatile private var relayEnabled: Boolean = false
    @Volatile private var relayStatusText: String = "İnternet rölesi başlatılmadı."
    @Volatile private var accessToken: String = ""
    @Volatile private var sessionExpiresAt: Long = 0L
    @Volatile private var pairingPin: String = ""
    @Volatile private var pinFailures = 0
    fun currentPairingPin(): String = if(System.currentTimeMillis() <= sessionExpiresAt && pinFailures < 8) pairingPin else ""
    private data class BrowserDeviceSession(val id: String, val deviceName: String, val cookie: String, val createdAt: Long, val isRelay: Boolean = false, @field:Volatile var approved: Boolean = false, @field:Volatile var scopes: Set<String> = emptySet(), @field:Volatile var relayTokenHash: String? = null, @field:Volatile var processing: Boolean = false, var lastRemoteCommandAt: Long = -1000L)
    private val deviceSessions = java.util.concurrent.ConcurrentHashMap<String, BrowserDeviceSession>()
    private val transferOwners = java.util.concurrent.ConcurrentHashMap<String, String>()
    @Volatile private var lastCommandAt: Long = 0L
    @Volatile private var nowPlayingTitle: String = ""
    @Volatile private var nowPlayingKind: String = ""
    @Volatile private var nowPlayingProgram: String = ""
    @Volatile private var nowPlaying: Boolean = false
    @Volatile private var focusedElement: String = ""
    private const val SESSION_TTL_MS = 10 * 60 * 1000L
    private const val PENDING_SESSION_TTL_MS = 2 * 60 * 1000L
    private const val MAX_BROWSER_SESSIONS = 8
    private const val MAX_REQUEST_BODY_BYTES = 800 * 1024L
    private const val MAX_TRANSFER_CHUNK_BYTES = 512 * 1024

    @Synchronized
    fun configureTransferStore(cacheDirectory: File) {
        transferStore = HayCastFileTransferStore(File(cacheDirectory, "haycast-transfers"))
    }

    @Synchronized
    fun receivedMediaFiles(): List<File> = transferStore?.completedFiles().orEmpty()

    @Synchronized
    fun publishGeneratedMedia(file: File): File? =
        runCatching { transferStore?.importGeneratedFile(file) }.getOrNull()


    @Synchronized
    fun deleteReceivedMediaFile(fileName: String): Boolean =
        transferStore?.deleteCompletedFile(fileName) ?: false

    fun currentConnectionUrl(): String = activeConnectionUrl

    fun relayStatus(): String = relayStatusText

    fun currentBleConnectionUrl(): String = HayCastRelayClient.currentPairingUrl()

    @Synchronized
    fun start(context: Context? = null): Pair<String, String> {
        require(context==null||HayalSections.enabled(context,"cast")){"HayCast Ayarlar bölümünden kapatılmış."}
        stop()
        context?.applicationContext?.let { app ->
            configureTransferStore(app.getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS) ?: app.cacheDir)
            restoreContentCatalog(app)
        }
        val bytes = ByteArray(24).also { SecureRandom().nextBytes(it) }
        accessToken = bytes.joinToString("") { "%02x".format(it) }
        deviceSessions.clear()
        transferOwners.clear()
        val token = accessToken
        sessionExpiresAt = System.currentTimeMillis() + SESSION_TTL_MS
        pairingPin = SecureRandom().nextInt(100_000_000).toString().padStart(8, '0')
        pinFailures = 0
        val instance = object : NanoHTTPD("0.0.0.0", 0) {
            override fun serve(session: IHTTPSession): Response {
                val path = session.uri ?: "/"
                pruneBrowserSessions()
                if (session.method == Method.POST) {
                    // NanoHTTPD parseBody buffers request data; require a declared bounded length
                    // so chunked/unknown-length bodies cannot bypass the limit.
                    val requestBytes = session.headers["content-length"]?.toLongOrNull()
                    if (requestBytes == null) {
                        return newFixedLengthResponse(
                            Response.Status.LENGTH_REQUIRED,
                            "application/json",
                            JSONObject().put("ok", false).put("error", "POST isteğinde Content-Length zorunludur.").toString()
                        )
                    }
                    if (requestBytes <= 0L) {
                        return newFixedLengthResponse(
                            Response.Status.BAD_REQUEST,
                            "application/json",
                            JSONObject().put("ok", false).put("error", "İstek gövdesi boş veya geçersiz.").toString()
                        )
                    }
                    if (requestBytes > MAX_REQUEST_BODY_BYTES) {
                        return newFixedLengthResponse(
                            Response.Status.PAYLOAD_TOO_LARGE,
                            "application/json",
                            JSONObject().put("ok", false).put("error", "İstek boyutu sınırı aşıldı.").toString()
                        )
                    }
                }
                return when {
                    path == "/pair" && session.method == Method.GET -> {
                        if (!isExpectedHost(session)) newFixedLengthResponse(Response.Status.FORBIDDEN, "text/plain", "Geçersiz bağlantı.")
                        else newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", pinPairingPage()).apply {
                            addHeader("Cache-Control", "no-store")
                            addHeader("Referrer-Policy", "no-referrer")
                            addHeader("X-Frame-Options", "DENY")
                            addHeader("Content-Security-Policy", "default-src 'none'; style-src 'unsafe-inline'; script-src 'unsafe-inline'; connect-src 'self'; frame-ancestors 'none'; base-uri 'none'")
                        }
                    }
                    path == "/pair" && session.method == Method.POST -> {
                        if (!isExpectedHost(session) || !isSameOrigin(session) || (session.headers["content-length"]?.toLongOrNull() ?: 0L) !in 1L..512L) newFixedLengthResponse(Response.Status.FORBIDDEN, "application/json", "{\"ok\":false}")
                        else try {
                            val fields=HashMap<String,String>();session.parseBody(fields)
                            val pin=JSONObject(fields["postData"].orEmpty()).optString("pin")
                            val pairToken=verifyPairingPin(pin)
                            if(pairToken==null) newFixedLengthResponse(Response.Status.FORBIDDEN,"application/json",JSONObject().put("ok",false).put("error","PIN yanlış, kilitli veya süresi doldu. TV ekranını kontrol edin.").toString())
                            else newFixedLengthResponse(Response.Status.OK,"application/json",JSONObject().put("ok",true).put("path","/?token=$pairToken").toString()).apply {addHeader("Cache-Control","no-store");addHeader("Referrer-Policy","no-referrer")}
                        }catch(_:Exception){newFixedLengthResponse(Response.Status.BAD_REQUEST,"application/json","{\"ok\":false}")}
                    }
                    path == "/haycast" || path == "/haycast/" || path == "/haycast/index.html" ||
                        path == "/haycast/manifest.webmanifest" || path == "/haycast/sw.js" || path == "/haycast/icon.svg" -> {
                        // Static shell contains no device data. Pending sessions must load the same PWA to request approval.
                        if (!isExpectedHost(session) || session.method != Method.GET) {
                            newFixedLengthResponse(Response.Status.FORBIDDEN, "text/plain; charset=utf-8", "HayCast PWA için önce TV ile eşleşin ve izin verin.")
                        } else {
                            val assetName = when (path) {
                                "/haycast/manifest.webmanifest" -> "haycast/manifest.webmanifest"
                                "/haycast/sw.js" -> "haycast/sw.js"
                                "/haycast/icon.svg" -> "haycast/icon.svg"
                                else -> "haycast/index.html"
                            }
                            val mime = when {
                                assetName.endsWith(".webmanifest") -> "application/manifest+json; charset=utf-8"
                                assetName.endsWith(".js") -> "application/javascript; charset=utf-8"
                                assetName.endsWith(".svg") -> "image/svg+xml"
                                else -> "text/html; charset=utf-8"
                            }
                            val stream = runCatching { context?.applicationContext?.assets?.open(assetName) }.getOrNull()
                            if (stream == null) {
                                newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain; charset=utf-8", "HayCast PWA dosyası bulunamadı.")
                            } else {
                                newChunkedResponse(Response.Status.OK, mime, stream).apply {
                                    addHeader("Cache-Control", "no-store")
                                    addHeader("Service-Worker-Allowed", "/haycast/")
                                    addHeader("Content-Security-Policy", "default-src 'self'; img-src 'self' data: blob:; style-src 'self' 'unsafe-inline'; script-src 'self' 'unsafe-inline'; connect-src 'self'; base-uri 'none'; frame-ancestors 'none'")
                                    addHeader("X-Content-Type-Options", "nosniff")
                                    addHeader("X-Frame-Options", "DENY")
                                    addHeader("Referrer-Policy", "no-referrer")
                                }
                            }
                        }
                    }
                    path == "/" || path == "/legacy" -> {
                        if (!isExpectedHost(session) || !isTokenValid(session)) {
                            newFixedLengthResponse(Response.Status.GONE, "text/plain; charset=utf-8", "Eşleştirme kodunun süresi doldu. TV ekranından yeni QR kod oluşturun.")
                        } else {
                            val existingCookie = browserSessionCookie(session)
                            val existing = existingCookie?.let { deviceSessions[it] }
                            if (existing == null && deviceSessions.size >= MAX_BROWSER_SESSIONS) {
                                return newFixedLengthResponse(
                                    Response.Status.SERVICE_UNAVAILABLE,
                                    "text/plain; charset=utf-8",
                                    "HayCast için izin verilen eşzamanlı telefon sayısına ulaşıldı. TV'deki eşleşmeleri kapatıp yeniden deneyin."
                                )
                            }
                            val device = existing ?: run {
                                val bytes = ByteArray(24).also { SecureRandom().nextBytes(it) }
                                val cookie = bytes.joinToString("") { "%02x".format(it) }
                                val name = session.headers["user-agent"].orEmpty().take(100).ifBlank { "Telefon / tarayıcı" }
                                BrowserDeviceSession(cookie, name, cookie, System.currentTimeMillis()).also {
                                    deviceSessions[cookie] = it
                                    mutablePairingRequests.tryEmit(HayCastPairingRequest(cookie, name))
                                }
                            }
                            if (path == "/") {
                                newFixedLengthResponse(Response.Status.REDIRECT, "text/plain; charset=utf-8", "HayCast tam ekran kumanda açılıyor.").apply {
                                    addHeader("Location", "/haycast/?token=$token")
                                    if (existing == null) addHeader("Set-Cookie", "haycast_session=${device.cookie}; HttpOnly; SameSite=Strict; Path=/")
                                    addHeader("Cache-Control", "no-store")
                                    addHeader("Referrer-Policy", "no-referrer")
                                }
                            } else {
                                newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", remotePage(token)).apply {
                                    if (existing == null) addHeader("Set-Cookie", "haycast_session=${device.cookie}; HttpOnly; SameSite=Strict; Path=/")
                                    addHeader("Cache-Control", "no-store")
                                    addHeader("Content-Security-Policy", "default-src 'self'; img-src 'self' data: blob:; style-src 'self' 'unsafe-inline'; script-src 'self' 'unsafe-inline'; connect-src 'self'; base-uri 'none'; frame-ancestors 'none'")
                                    addHeader("X-Content-Type-Options", "nosniff")
                                    addHeader("X-Frame-Options", "DENY")
                                    addHeader("Referrer-Policy", "no-referrer")
                                }
                            }
                        }
                    }
                    path == "/installed-apps" && session.method == Method.GET -> {
                        if (!isExpectedHost(session) || !isAuthorized(session, SCOPE_APPS)) {
                            newFixedLengthResponse(Response.Status.FORBIDDEN, "application/json", "{\"ok\":false,\"error\":\"Uygulama listesi izni verilmedi.\"}")
                        } else {
                            val pm = context?.packageManager
                            if (pm == null) {
                                newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, "application/json", "{\"ok\":false,\"error\":\"Uygulama listesi alınamıyor.\"}")
                            } else {
                                val launchers = listOf(
                                    android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_LAUNCHER),
                                    android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_LEANBACK_LAUNCHER)
                                ).flatMap { intent -> pm.queryIntentActivities(intent, 0) }
                                    .mapNotNull { it.activityInfo?.applicationInfo }
                                    .filter { it.packageName != context?.packageName }
                                    .distinctBy { it.packageName }
                                    .map { app ->
                                        JSONObject()
                                            .put("packageName", app.packageName)
                                            .put("label", pm.getApplicationLabel(app).toString().take(80))
                                    }
                                    .sortedBy { it.optString("label").lowercase(java.util.Locale.ROOT) }
                                val items = JSONArray()
                                launchers.forEach { items.put(it) }
                                newFixedLengthResponse(Response.Status.OK, "application/json", JSONObject().put("ok", true).put("items", items).toString()).apply {
                                    addHeader("Cache-Control", "no-store")
                                }
                            }
                        }
                    }
                    path == "/launch-app" && session.method == Method.POST -> {
                        if (!isExpectedHost(session) || !isSameOrigin(session) || !isAuthorized(session, SCOPE_APPS)) {
                            newFixedLengthResponse(Response.Status.FORBIDDEN, "application/json", "{\"ok\":false,\"error\":\"Uygulama açma izni verilmedi.\"}")
                        } else if (!allowCommand()) {
                            newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, "application/json", "{\"ok\":false,\"error\":\"Çok hızlı komut gönderildi.\"}")
                        } else {
                            try {
                                val fields = HashMap<String, String>()
                                session.parseBody(fields)
                                val packageName = JSONObject(fields["postData"].orEmpty()).optString("packageName").trim()
                                val validPackage = packageName.matches(Regex("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+"))
                                val launchIntent = if (validPackage) context?.packageManager?.let { it.getLeanbackLaunchIntentForPackage(packageName) ?: it.getLaunchIntentForPackage(packageName) } else null
                                when {
                                    !validPackage -> newFixedLengthResponse(Response.Status.BAD_REQUEST, "application/json", "{\"ok\":false,\"error\":\"Geçersiz uygulama paketi.\"}")
                                    launchIntent == null -> newFixedLengthResponse(Response.Status.NOT_FOUND, "application/json", "{\"ok\":false,\"error\":\"Bu uygulama TV’de yüklü veya başlatılabilir değil.\"}")
                                    (mutableAppLaunchRequests.subscriptionCount.value == 0 || !mutableAppLaunchRequests.tryEmit(packageName)) -> newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, "application/json", "{\"ok\":false,\"error\":\"TV şu anda meşgul.\"}")
                                    else -> newFixedLengthResponse(Response.Status.OK, "application/json", "{\"ok\":true,\"message\":\"Uygulama TV’ye iletildi.\"}")
                                }
                            } catch (_: Exception) {
                                newFixedLengthResponse(Response.Status.BAD_REQUEST, "application/json", "{\"ok\":false,\"error\":\"Uygulama isteği okunamadı.\"}")
                            }
                        }
                    }
                    path == "/cast" && session.method == Method.POST -> {
                        if (!isExpectedHost(session) || !isSameOrigin(session) || !isAuthorized(session, SCOPE_MEDIA)) {
                            newFixedLengthResponse(Response.Status.FORBIDDEN, "application/json", "{\"ok\":false,\"error\":\"Eşleştirme doğrulanamadı.\"}")
                        } else if (!allowCommand()) {
                            newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, "application/json", "{\"ok\":false,\"error\":\"Çok hızlı istek gönderildi.\"}")
                        } else {
                            try {
                                val files = HashMap<String, String>()
                                session.parseBody(files)
                                val raw = JSONObject(files["postData"].orEmpty()).optString("url").trim()
                                val parsed = android.net.Uri.parse(raw)
                                val valid = raw.length <= 4096 && parsed.scheme?.lowercase() in setOf("http", "https") && !parsed.host.isNullOrBlank() && parsed.userInfo == null
                                if (!valid) {
                                    newFixedLengthResponse(Response.Status.BAD_REQUEST, "application/json", "{\"ok\":false,\"error\":\"Geçerli bir http/https bağlantısı girin.\"}")
                                } else if (!mutableCastRequests.tryEmit(parsed.toString())) {
                                    newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, "application/json", "{\"ok\":false,\"error\":\"TV şu anda meşgul. Tekrar deneyin.\"}")
                                } else {
                                    newFixedLengthResponse(Response.Status.OK, "application/json", "{\"ok\":true,\"message\":\"Bağlantı HayTv Player’a gönderildi.\"}")
                                }
                            } catch (_: Exception) {
                                newFixedLengthResponse(Response.Status.BAD_REQUEST, "application/json", "{\"ok\":false,\"error\":\"Bağlantı okunamadı.\"}")
                            }
                        }
                    }
                    path == "/transfer/status" && session.method == Method.GET -> {
                        if (!isExpectedHost(session) || !isAuthorized(session, SCOPE_MEDIA)) newFixedLengthResponse(Response.Status.FORBIDDEN, "application/json", "{\"ok\":false}")
                        else {
                            val store = transferStore
                            if (store == null) newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, "application/json", "{\"ok\":false,\"error\":\"Dosya aktarım alanı hazır değil.\"}")
                            else {
                                val active = org.json.JSONArray()
                                store.activeTransfers().forEach { item -> active.put(JSONObject().put("id", item.id).put("name", item.fileName).put("total", item.totalBytes).put("received", item.receivedBytes)) }
                                val completed = org.json.JSONArray()
                                store.completedFiles().forEach { file ->
                                    completed.put(JSONObject().put("id", file.name.substringBefore('-')).put("name", file.name.substringAfter('-')).put("bytes", file.length()))
                                }
                                newFixedLengthResponse(Response.Status.OK, "application/json", JSONObject().put("ok", true).put("active", active).put("completed", completed).toString()).apply { addHeader("Cache-Control", "no-store") }
                            }
                        }
                    }
                    path == "/transfer/delete" && session.method == Method.POST -> {
                        if (!isExpectedHost(session) || !isSameOrigin(session) || !isAuthorized(session, SCOPE_MEDIA)) {
                            newFixedLengthResponse(Response.Status.FORBIDDEN, "application/json", JSONObject().put("ok", false).put("error", "Dosya silme izni verilmedi.").toString())
                        } else if (!allowCommand()) {
                            newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, "application/json", JSONObject().put("ok", false).put("error", "Çok hızlı istek gönderildi.").toString())
                        } else try {
                            val fields = HashMap<String, String>()
                            session.parseBody(fields)
                            val id = JSONObject(fields["postData"].orEmpty()).optString("id")
                            val removed = (transferStore ?: throw IllegalStateException("Dosya aktarım alanı hazır değil.")).deleteCompletedFileById(id)
                            if (removed) newFixedLengthResponse(Response.Status.OK, "application/json", JSONObject().put("ok", true).put("deleted", true).toString())
                            else newFixedLengthResponse(Response.Status.NOT_FOUND, "application/json", JSONObject().put("ok", false).put("error", "Silinecek dosya bulunamadı.").toString())
                        } catch (error: Exception) {
                            newFixedLengthResponse(Response.Status.BAD_REQUEST, "application/json", JSONObject().put("ok", false).put("error", error.message ?: "Dosya silinemedi.").toString())
                        }
                    }
                    path == "/transfer/download" && session.method == Method.GET -> {
                        if (!isExpectedHost(session) || !isAuthorized(session, SCOPE_MEDIA)) {
                            newFixedLengthResponse(Response.Status.FORBIDDEN, "application/json", JSONObject().put("ok", false).put("error", "Dosya indirme izni verilmedi.").toString())
                        } else {
                            val id = session.parameters["id"]?.firstOrNull().orEmpty()
                            val file = transferStore?.completedFileById(id)
                            if (file == null) {
                                newFixedLengthResponse(Response.Status.NOT_FOUND, "application/json", JSONObject().put("ok", false).put("error", "İndirilecek dosya bulunamadı.").toString())
                            } else {
                                val encodedName = java.net.URLEncoder.encode(file.name.substringAfter('-'), Charsets.UTF_8.name()).replace("+", "%20")
                                val mime = java.net.URLConnection.guessContentTypeFromName(file.name) ?: "application/octet-stream"
                                newFixedLengthResponse(Response.Status.OK, mime, file.inputStream(), file.length()).apply {
                                    addHeader("Cache-Control", "no-store")
                                    addHeader("X-Content-Type-Options", "nosniff")
                                    addHeader("Content-Disposition", "attachment; filename=\"haycast-media\"; filename*=UTF-8''$encodedName")
                                }
                            }
                        }
                    }
                    path == "/transfer/start" && session.method == Method.POST -> {
                        if (!isExpectedHost(session) || !isSameOrigin(session) || !isAuthorized(session, SCOPE_MEDIA)) newFixedLengthResponse(Response.Status.FORBIDDEN, "application/json", "{\"ok\":false}")
                        else if (!allowCommand()) newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, "application/json", "{\"ok\":false,\"error\":\"Çok hızlı istek gönderildi.\"}")
                        else try {
                            val fields = HashMap<String, String>(); session.parseBody(fields)
                            val body = JSONObject(fields["postData"].orEmpty())
                            val store = transferStore ?: throw IllegalStateException("Dosya aktarım alanı hazır değil.")
                            val name = body.optString("name")
                            val type = body.optString("type", "application/octet-stream")
                            val size = body.optLong("size", -1L)
                            val sha256 = body.optString("sha256")
                            val resumeId = body.optString("resumeId")
                            val owner = browserDeviceSession(session)?.id.orEmpty()
                            val transfer = if (resumeId.isNotBlank()) {
                                require(transferOwners[resumeId] == owner && owner.isNotBlank()) { "Aktarım bu cihaz oturumuna ait değil." }
                                store.resumeById(resumeId, name, type, size, sha256) ?: throw IllegalArgumentException("Aktarım artık bulunamadı.")
                            } else store.findResumable(name, size, type, sha256) ?: store.begin(name, type, size, sha256)
                            transferOwners[transfer.id] = owner
                            newFixedLengthResponse(Response.Status.OK, "application/json", JSONObject().put("ok", true).put("id", transfer.id).put("offset", transfer.receivedBytes).put("integrity", transfer.sha256.isNotBlank()).toString())
                        } catch (error: Exception) { newFixedLengthResponse(Response.Status.BAD_REQUEST, "application/json", JSONObject().put("ok", false).put("error", error.message ?: "Aktarım başlatılamadı.").toString()) }
                    }
                    path == "/transfer/chunk" && session.method == Method.POST -> {
                        if (!isExpectedHost(session) || !isSameOrigin(session) || !isAuthorized(session, SCOPE_MEDIA)) newFixedLengthResponse(Response.Status.FORBIDDEN, "application/json", "{\"ok\":false}")
                        else if (!allowCommand()) newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, "application/json", "{\"ok\":false,\"error\":\"Çok hızlı istek gönderildi.\"}")
                        else try {
                            val fields = HashMap<String, String>(); session.parseBody(fields)
                            val body = JSONObject(fields["postData"].orEmpty())
                            val encoded = body.optString("data")
                            require(encoded.length <= 700_000) { "Aktarım parçası çok büyük." }
                            val bytes = android.util.Base64.decode(encoded, android.util.Base64.DEFAULT)
                            require(bytes.size in 1..MAX_TRANSFER_CHUNK_BYTES) { "Aktarım parçası boyutu geçersiz." }
                            val transfer = (transferStore ?: throw IllegalStateException("Dosya aktarım alanı hazır değil.")).append(body.optString("id"), body.optLong("offset", -1L), bytes)
                            newFixedLengthResponse(Response.Status.OK, "application/json", JSONObject().put("ok", true).put("received", transfer.receivedBytes).put("total", transfer.totalBytes).toString())
                        } catch (error: Exception) { newFixedLengthResponse(Response.Status.BAD_REQUEST, "application/json", JSONObject().put("ok", false).put("error", error.message ?: "Aktarım parçası reddedildi.").toString()) }
                    }
                    path == "/transfer/complete" && session.method == Method.POST -> {
                        if (!isExpectedHost(session) || !isSameOrigin(session) || !isAuthorized(session, SCOPE_MEDIA)) newFixedLengthResponse(Response.Status.FORBIDDEN, "application/json", "{\"ok\":false}")
                        else try {
                            val fields = HashMap<String, String>(); session.parseBody(fields)
                            val id = JSONObject(fields["postData"].orEmpty()).optString("id")
                            val file = (transferStore ?: throw IllegalStateException("Dosya aktarım alanı hazır değil.")).complete(id)
                            transferOwners.remove(id)
                            newFixedLengthResponse(Response.Status.OK, "application/json", JSONObject().put("ok", true).put("name", file.name.substringAfter('-')).put("bytes", file.length()).toString())
                        } catch (error: Exception) { newFixedLengthResponse(Response.Status.BAD_REQUEST, "application/json", JSONObject().put("ok", false).put("error", error.message ?: "Dosya tamamlanamadı.").toString()) }
                    }
                    path == "/transfer/cancel" && session.method == Method.POST -> {
                        if (!isExpectedHost(session) || !isSameOrigin(session) || !isAuthorized(session, SCOPE_MEDIA)) newFixedLengthResponse(Response.Status.FORBIDDEN, "application/json", "{\"ok\":false}")
                        else try {
                            val fields = HashMap<String, String>(); session.parseBody(fields)
                            val id = JSONObject(fields["postData"].orEmpty()).optString("id")
                            val removed = (transferStore ?: throw IllegalStateException("Dosya aktarım alanı hazır değil.")).cancel(id)
                            transferOwners.remove(id)
                            newFixedLengthResponse(Response.Status.OK, "application/json", JSONObject().put("ok", true).put("cancelled", removed).toString())
                        } catch (error: Exception) { newFixedLengthResponse(Response.Status.BAD_REQUEST, "application/json", JSONObject().put("ok", false).put("error", error.message ?: "Aktarım iptal edilemedi.").toString()) }
                    }
                    path == "/capture/status" && session.method == Method.GET -> {
                        if (!isExpectedHost(session) || !isAuthorized(session, SCOPE_SCREEN)) {
                            newFixedLengthResponse(Response.Status.FORBIDDEN, "application/json", JSONObject().put("ok", false).toString())
                        } else {
                            val appContext = context?.applicationContext
                            if (appContext == null) {
                                newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, "application/json", JSONObject().put("ok", false).put("error", "TV bağlamı kullanılamıyor.").toString())
                            } else {
                                newFixedLengthResponse(
                                    Response.Status.OK,
                                    "application/json",
                                    JSONObject()
                                        .put("ok", true)
                                        .put("recording", HayCastCaptureService.isRecording(appContext))
                                        .put("lastRecording", HayCastCaptureService.lastRecording(appContext).isNotBlank())
                                        .toString()
                                ).apply { addHeader("Cache-Control", "no-store") }
                            }
                        }
                    }
                    path == "/capture/start" && session.method == Method.POST -> {
                        if (!isExpectedHost(session) || !isSameOrigin(session) || !isAuthorized(session, SCOPE_SCREEN)) {
                            newFixedLengthResponse(Response.Status.FORBIDDEN, "application/json", JSONObject().put("ok", false).put("error", "Ekran kaydı izni verilmedi.").toString())
                        } else if (!allowCommand()) {
                            newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, "application/json", JSONObject().put("ok", false).put("error", "Çok hızlı komut gönderildi.").toString())
                        } else {
                            val appContext = context?.applicationContext
                            if (appContext == null) {
                                newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, "application/json", JSONObject().put("ok", false).put("error", "TV uygulama bağlamı kullanılamıyor.").toString())
                            } else if (HayCastCaptureService.isRecording(appContext)) {
                                newFixedLengthResponse(Response.Status.OK, "application/json", JSONObject().put("ok", true).put("recording", true).put("message", "Ekran kaydı zaten çalışıyor.").toString())
                            } else {
                                runCatching {
                                    appContext.startActivity(
                                        android.content.Intent(appContext, HayCastCapturePermissionActivity::class.java)
                                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }.fold(
                                    onSuccess = {
                                        newFixedLengthResponse(Response.Status.ACCEPTED, "application/json", JSONObject().put("ok", true).put("recording", false).put("consentRequired", true).put("message", "TV ekranında Android kayıt iznini onaylayın.").toString())
                                    },
                                    onFailure = { error ->
                                        newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, "application/json", JSONObject().put("ok", false).put("error", error.message ?: "TV kayıt izni ekranı açılamadı.").toString())
                                    }
                                )
                            }
                        }
                    }
                    path == "/capture/stop" && session.method == Method.POST -> {
                        if (!isExpectedHost(session) || !isSameOrigin(session) || !isAuthorized(session, SCOPE_SCREEN)) {
                            newFixedLengthResponse(Response.Status.FORBIDDEN, "application/json", JSONObject().put("ok", false).toString())
                        } else {
                            val appContext = context?.applicationContext
                            if (appContext == null) {
                                newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, "application/json", JSONObject().put("ok", false).put("error", "TV uygulama bağlamı kullanılamıyor.").toString())
                            } else {
                                HayCastCaptureService.stop(appContext)
                                newFixedLengthResponse(Response.Status.OK, "application/json", JSONObject().put("ok", true).put("message", "TV ekran kaydı durduruluyor. Kayıt dosyası aktarım listesine eklenecek.").toString())
                            }
                        }
                    }
                    path == "/screen" && session.method == Method.GET -> {
                        if (!isExpectedHost(session) || !isAuthorized(session, SCOPE_SCREEN)) {
                            newFixedLengthResponse(Response.Status.FORBIDDEN, "application/json", JSONObject().put("ok", false).toString())
                        } else if (mutableScreenCaptureRequests.subscriptionCount.value == 0) {
                            newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, "application/json", JSONObject().put("ok", false).put("error", "TV'de HayalOS Erişilebilirlik hizmetini etkinleştir.").toString())
                        } else {
                            val bytes = requestScreenSnapshot(timeoutMs = 2_200L)
                            if (bytes == null) {
                                newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, "application/json", JSONObject().put("ok", false).put("error", screenError.ifBlank { "TV ekran görüntüsü alınamadı. Erişilebilirlik hizmetini kontrol et." }).toString()).apply {
                                    addHeader("Cache-Control", "no-store")
                                }
                            } else {
                                newFixedLengthResponse(Response.Status.OK, "image/jpeg", bytes.inputStream(), bytes.size.toLong()).apply {
                                    addHeader("Cache-Control", "no-store, no-cache, must-revalidate")
                                }
                            }
                        }
                    }
                    path == "/content" && session.method == Method.GET -> {
                        if (!isExpectedHost(session) || !isAuthorized(session, SCOPE_CONTENT)) {
                            newFixedLengthResponse(Response.Status.FORBIDDEN, "application/json", JSONObject().put("ok", false).toString())
                        } else {
                            val items = org.json.JSONArray()
                            contentCatalog.forEach { item ->
                                items.put(JSONObject().put("sourceId", item.sourceId).put("id", item.id).put("title", item.title).put("kind", item.kind).put("group", item.group))
                            }
                            newFixedLengthResponse(Response.Status.OK, "application/json", JSONObject().put("items", items).toString()).apply {
                                addHeader("Cache-Control", "no-store")
                            }
                        }
                    }
                    path == "/swipe" && session.method == Method.POST -> {
                        if (!isExpectedHost(session) || !isSameOrigin(session) || !isAuthorized(session, SCOPE_REMOTE)) {
                            newFixedLengthResponse(Response.Status.FORBIDDEN, "application/json", JSONObject().put("ok", false).toString())
                        } else if (!allowCommand()) {
                            newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, "application/json", JSONObject().put("ok", false).put("error", "Çok hızlı istek gönderildi.").toString())
                        } else {
                            try {
                                val files = HashMap<String, String>()
                                session.parseBody(files)
                                val body = JSONObject(files["postData"].orEmpty())
                                val values = listOf("x1", "y1", "x2", "y2").map { body.optDouble(it, -1.0) }
                                val duration = body.optLong("duration", 280L).coerceIn(100L, 1_200L)
                                if (values.any { it !in 0.0..1.0 }) {
                                    newFixedLengthResponse(Response.Status.BAD_REQUEST, "application/json", JSONObject().put("ok", false).put("error", "Kaydırma koordinatı geçersiz.").toString())
                                } else if (mutableSwipeRequests.subscriptionCount.value == 0) {
                                    newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, "application/json", JSONObject().put("ok", false).put("error", "TV erişilebilirlik servisi bağlı değil.").toString())
                                } else if (!mutableSwipeRequests.tryEmit(values.joinToString(",") + ",$duration")) {
                                    newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, "application/json", JSONObject().put("ok", false).toString())
                                } else {
                                    newFixedLengthResponse(Response.Status.OK, "application/json", JSONObject().put("ok", true).toString())
                                }
                            } catch (_: Exception) {
                                newFixedLengthResponse(Response.Status.BAD_REQUEST, "application/json", JSONObject().put("ok", false).toString())
                            }
                        }
                    }
                    path == "/tap" && session.method == Method.POST -> {
                        if (!isExpectedHost(session) || !isSameOrigin(session) || !isAuthorized(session, SCOPE_REMOTE)) {
                            newFixedLengthResponse(Response.Status.FORBIDDEN, "application/json", JSONObject().put("ok", false).toString())
                        } else if (!allowCommand()) {
                            newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, "application/json", JSONObject().put("ok", false).put("error", "Çok hızlı istek gönderildi.").toString())
                        } else {
                            try {
                                val files = HashMap<String, String>()
                                session.parseBody(files)
                                val body = JSONObject(files["postData"].orEmpty())
                                val x = body.optDouble("x", -1.0)
                                val y = body.optDouble("y", -1.0)
                                val duration = body.optLong("duration", 90L).coerceIn(90L, 1_200L)
                                val gestureType = when {
                                    body.optBoolean("context", false) -> "context"
                                    body.optBoolean("double", false) -> "double"
                                    else -> "single"
                                }
                                if (x !in 0.0..1.0 || y !in 0.0..1.0) {
                                    newFixedLengthResponse(Response.Status.BAD_REQUEST, "application/json", JSONObject().put("ok", false).put("error", "Dokunma koordinatı geçersiz.").toString())
                                } else if (mutableTapRequests.subscriptionCount.value == 0) {
                                    newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, "application/json", JSONObject().put("ok", false).put("error", "TV erişilebilirlik servisi bağlı değil.").toString())
                                } else if (!mutableTapRequests.tryEmit("$x,$y,$duration,$gestureType")) {
                                    newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, "application/json", JSONObject().put("ok", false).put("error", "Dokunma komutu gönderilemedi.").toString())
                                } else {
                                    newFixedLengthResponse(Response.Status.OK, "application/json", JSONObject().put("ok", true).toString())
                                }
                            } catch (_: Exception) {
                                newFixedLengthResponse(Response.Status.BAD_REQUEST, "application/json", JSONObject().put("ok", false).toString())
                            }
                        }
                    }
                    path == "/play" && session.method == Method.POST -> {
                        if (!isExpectedHost(session) || !isSameOrigin(session) || !isAuthorized(session, SCOPE_CONTENT)) {
                            newFixedLengthResponse(Response.Status.FORBIDDEN, "application/json", JSONObject().put("ok", false).toString())
                        } else if (!allowCommand()) {
                            newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, "application/json", JSONObject().put("ok", false).put("error", "Çok hızlı istek gönderildi.").toString())
                        } else {
                            try {
                                val files = HashMap<String, String>()
                                session.parseBody(files)
                                val body = JSONObject(files["postData"].orEmpty())
                                val sourceId = body.optString("sourceId").take(180)
                                val entryId = body.optString("id").take(300)
                                val exists = contentCatalog.any { it.sourceId == sourceId && it.id == entryId }
                                if (!exists) {
                                    newFixedLengthResponse(Response.Status.NOT_FOUND, "application/json", JSONObject().put("ok", false).put("error", "İçerik artık TV'de bulunmuyor.").toString())
                                } else if (!mutableContentRequests.tryEmit("$sourceId|$entryId")) {
                                    newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, "application/json", JSONObject().put("ok", false).put("error", "TV şu anda meşgul.").toString())
                                } else {
                                    newFixedLengthResponse(Response.Status.OK, "application/json", JSONObject().put("ok", true).put("message", "Oynatma onayı TV'ye gönderildi.").toString())
                                }
                            } catch (_: Exception) {
                                newFixedLengthResponse(Response.Status.BAD_REQUEST, "application/json", JSONObject().put("ok", false).toString())
                            }
                        }
                    }
                    path == "/pairing-status" && session.method == Method.GET -> {
                        val device = browserDeviceSession(session)
                        if (!isExpectedHost(session) || !isTokenValid(session) || device == null) {
                            newFixedLengthResponse(Response.Status.FORBIDDEN, "application/json", JSONObject().put("ok", false).toString())
                        } else {
                            newFixedLengthResponse(Response.Status.OK, "application/json", JSONObject()
                                .put("approved", device.approved).put("pending", !device.approved)
                                .put("scopes", org.json.JSONArray().apply { device.scopes.sorted().forEach { put(it) } })
                                .toString()).apply { addHeader("Cache-Control", "no-store") }
                        }
                    }
                    path == "/status" && session.method == Method.GET -> {
                        if (!isExpectedHost(session) || !isAuthorized(session, SCOPE_PLAYER)) {
                            newFixedLengthResponse(Response.Status.FORBIDDEN, "application/json", JSONObject().put("ok", false).toString())
                        } else {
                            val snapshot = JSONObject()
                                .put("title", nowPlayingTitle)
                                .put("kind", nowPlayingKind)
                                .put("program", nowPlayingProgram)
                                .put("playing", nowPlaying)
                                .put("focusedElement", focusedElement)
                            newFixedLengthResponse(Response.Status.OK, "application/json", snapshot.toString()).apply {
                                addHeader("Cache-Control", "no-store")
                            }
                        }
                    }
                    path == "/disconnect" && session.method == Method.POST -> {
                        if (!isExpectedHost(session) || !isSameOrigin(session) || !isAuthorized(session)) {
                            newFixedLengthResponse(Response.Status.FORBIDDEN, "application/json", JSONObject().put("ok", false).toString())
                        } else {
                            revokeBrowserSession(session)
                            newFixedLengthResponse(Response.Status.OK, "application/json", JSONObject().put("ok", true).put("message", "Bağlantı sonlandırıldı.").toString())
                        }
                    }
                    path == "/text" && session.method == Method.POST -> {
                        if (!isExpectedHost(session) || !isSameOrigin(session) || !isAuthorized(session, SCOPE_REMOTE)) {
                            newFixedLengthResponse(Response.Status.FORBIDDEN, "application/json", JSONObject().put("ok", false).toString())
                        } else if (!allowCommand()) {
                            newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, "application/json", JSONObject().put("ok", false).put("error", "Çok hızlı istek gönderildi.").toString())
                        } else {
                            try {
                                val files = HashMap<String, String>()
                                session.parseBody(files)
                                val value = JSONObject(files["postData"].orEmpty()).optString("text").take(512)
                                if (value.isBlank() || value.any { it.code == 0 }) {
                                    newFixedLengthResponse(Response.Status.BAD_REQUEST, "application/json", JSONObject().put("ok", false).put("error", "Metin boş veya geçersiz.").toString())
                                } else if (mutableTextRequests.subscriptionCount.value == 0 || !mutableTextRequests.tryEmit(value)) {
                                    newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, "application/json", JSONObject().put("ok", false).put("error", "Metin gönderilemiyor.").toString())
                                } else {
                                    newFixedLengthResponse(Response.Status.OK, "application/json", JSONObject().put("ok", true).put("message", "Metin TV'ye iletildi.").toString())
                                }
                            } catch (_: Exception) {
                                newFixedLengthResponse(Response.Status.BAD_REQUEST, "application/json", JSONObject().put("ok", false).toString())
                            }
                        }
                    }
                    path == "/command" && session.method == Method.POST -> {
                        if (!isExpectedHost(session) || !isSameOrigin(session) || !isAuthorized(session)) {
                            newFixedLengthResponse(Response.Status.FORBIDDEN, "application/json", "{\"ok\":false,\"error\":\"TV eşleştirmesi veya izin geçersiz.\"}")
                        } else if (!allowRemoteCommand(session)) {
                            newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, "application/json", "{\"ok\":false,\"error\":\"Çok hızlı komut gönderildi.\"}")
                        } else {
                            try {
                                val files = HashMap<String, String>()
                                session.parseBody(files)
                                val body = files["postData"].orEmpty()
                                val action = JSONObject(body).optString("action")
                                val requiredScope = requiredScopeForAction(action)
                                if (!isAllowedRemoteAction(action)) {
                                    newFixedLengthResponse(Response.Status.BAD_REQUEST, "application/json", "{\"ok\":false}")
                                } else if (!isAuthorized(session, requiredScope)) {
                                    newFixedLengthResponse(Response.Status.FORBIDDEN, "application/json", "{\"ok\":false,\"error\":\"Bu kumanda izni TV'de verilmedi.\"}")
                                } else if (action == "power" && mutablePowerRequests.subscriptionCount.value == 0) {
                                    newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, "application/json", "{\"ok\":false,\"error\":\"TV erişilebilirlik servisi bağlı değil.\"}")
                                } else if (action == "power" && !mutablePowerRequests.tryEmit(Unit)) {
                                    newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, "application/json", "{\"ok\":false}")
                                } else if (action != "power" && (mutableCommands.subscriptionCount.value == 0 || !mutableCommands.tryEmit(action))) {
                                    newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, "application/json", "{\"ok\":false,\"error\":\"TV komut kuyruğu şu anda meşgul.\"}")
                                } else {
                                    newFixedLengthResponse(Response.Status.OK, "application/json", "{\"ok\":true}")
                                }
                            } catch (_: Exception) {
                                newFixedLengthResponse(Response.Status.BAD_REQUEST, "application/json", "{\"ok\":false}")
                            }
                        }
                    }
                    else -> newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "Not found")
                }
            }
        }
        instance.start(5_000, false)
        server = instance
        val ip = localIpv4Address(context) ?: run {
            stop()
            error("Wi-Fi veya Ethernet ağının yerel IPv4 adresi bulunamadı. VPN bağlantısını kapatıp aynı ağa bağlı olduğunu kontrol et.")
        }
        serverHostAddress = ip
        activeConnectionUrl = "http://$ip:${instance.listeningPort}/?token=$token"
        context?.applicationContext?.let { HayCastDiscovery.advertise(it, instance.listeningPort) }
        return activeConnectionUrl to token
    }

    // Single owner for manual/automatic relay start, stop and reconnect.
    @Synchronized
    fun enableRelay(context: Context) {
        if (server == null || relayEnabled) return
        relayEnabled = true
        val relayContext = context.applicationContext
            val generation = ++relayStartGeneration
            Thread({
                var retryDelayMs = 1_500L
                while (relayEnabled && generation == relayStartGeneration) {
                    if (HayCastRelayClient.isConnected()) {
                        try {
                            Thread.sleep(2_000L)
                        } catch (_: InterruptedException) {
                            return@Thread
                        }
                        continue
                    }
                    try {
                        relayStatusText = "Güvenli internet rölesine bağlanılıyor…"
                        HayCastRelayClient.start(relayContext, ::registerRelayPairing, ::handleRelayRpc)
                        if (generation != relayStartGeneration) {
                            return@Thread
                        }
                        restoreRelayDevices()
                        relayStatusText = "Güvenli internet rölesi hazır."
                        retryDelayMs = 1_500L
                    } catch (error: Exception) {
                        if (generation != relayStartGeneration) return@Thread
                        relayStatusText = "İnternet rölesi yeniden bağlanacak: ${error.message ?: "bağlantı hatası"}"
                        try {
                            Thread.sleep(retryDelayMs)
                        } catch (_: InterruptedException) {
                            return@Thread
                        }
                        retryDelayMs = (retryDelayMs * 2L).coerceAtMost(30_000L)
                    }
                }
            }, "HayCast-Relay-Supervisor").apply { isDaemon = true; start() }

    }

    @Synchronized
    fun disableRelay() {
        relayEnabled = false
        relayStartGeneration += 1L
        HayCastRelayClient.stop()
        HayCastBleBridge.stop()
        relayStatusText = "İnternet rölesi kapalı."
    }

    @Synchronized
    fun stop() {
        HayCastDiscovery.stopAdvertising()
        pairingPin = ""
        pinFailures = 0
        transferOwners.clear()
        disableRelay()
        runCatching { server?.stop() }
        server = null
        serverHostAddress = ""
        activeConnectionUrl = ""
        accessToken = ""
        sessionExpiresAt = 0L
        deviceSessions.clear()
        lastCommandAt = 0L
        screenSnapshot = null
        screenError = ""
        focusedElement = ""
        nowPlayingTitle = ""
        nowPlayingKind = ""
        nowPlayingProgram = ""
        nowPlaying = false
        contentCatalog = emptyList()
    }

    private fun requestScreenSnapshot(timeoutMs: Long): ByteArray? {
        if (mutableScreenCaptureRequests.subscriptionCount.value == 0) {
            screenError = "TV'de HayalOS Erişilebilirlik hizmetini etkinleştir."
            return null
        }
        val latch = CountDownLatch(1)
        screenCaptureLatch = latch
        screenSnapshot = null
        screenError = "TV ekran görüntüsü alınıyor…"
        if (!mutableScreenCaptureRequests.tryEmit(Unit)) {
            screenCaptureLatch = null
            screenError = "Ekran görüntüsü isteği kuyruğa alınamadı."
            return null
        }
        latch.await(timeoutMs, TimeUnit.MILLISECONDS)
        if (screenCaptureLatch === latch) screenCaptureLatch = null
        return screenSnapshot
    }

    fun publishScreenSnapshot(bytes: ByteArray) {
        if (bytes.isNotEmpty() && bytes.size <= 1_500_000) {
            screenSnapshot = bytes
            screenError = ""
        } else {
            screenError = "Ekran görüntüsü boyutu desteklenmiyor."
        }
        screenCaptureLatch?.countDown()
    }

    fun publishScreenError(message: String) {
        screenError = message.take(180)
        screenSnapshot = null
        screenCaptureLatch?.countDown()
    }

    fun updateContentCatalog(context: Context, items: List<HayCastRemoteItem>) {
        val normalized = items.asSequence()
            .filter { it.sourceId.isNotBlank() && it.id.isNotBlank() && it.title.isNotBlank() }
            .distinctBy { it.sourceId + "|" + it.id }
            .take(200)
            .toList()
        contentCatalog = normalized
        val json = JSONArray().apply {
            normalized.forEach { item ->
                put(JSONObject()
                    .put("sourceId", item.sourceId)
                    .put("id", item.id)
                    .put("title", item.title)
                    .put("kind", item.kind)
                    .put("group", item.group))
            }
        }
        context.applicationContext.getSharedPreferences(CONTENT_PREFS, Context.MODE_PRIVATE)
            .edit().putString(CONTENT_KEY, json.toString()).apply()
    }

    private fun restoreContentCatalog(context: Context) {
        val stored = runCatching {
            val raw = context.getSharedPreferences(CONTENT_PREFS, Context.MODE_PRIVATE)
                .getString(CONTENT_KEY, "[]") ?: "[]"
            val json = JSONArray(raw)
            buildList {
                for (index in 0 until json.length()) {
                    val item = json.optJSONObject(index) ?: continue
                    add(HayCastRemoteItem(
                        sourceId = item.optString("sourceId"),
                        id = item.optString("id"),
                        title = item.optString("title"),
                        kind = item.optString("kind"),
                        group = item.optString("group")
                    ))
                }
            }
        }.getOrDefault(emptyList())
        if (stored.isNotEmpty()) {
            contentCatalog = stored
            return
        }
        val cachedHomeItems = IptvHomeContentRepository.read(context).map {
            HayCastRemoteItem(it.sourceId, it.id, it.title, it.kind, it.group)
        }
        if (cachedHomeItems.isNotEmpty()) updateContentCatalog(context, cachedHomeItems)
    }

    fun updatePlayerStatus(title: String, kind: String, program: String, playing: Boolean) {
        nowPlayingTitle = title.take(180)
        nowPlayingKind = kind.take(24)
        nowPlayingProgram = program.take(180)
        nowPlaying = playing
    }

    fun publishRemoteFocus(label: String) {
        focusedElement = label.trim().take(100)
    }

    @Synchronized
    private fun revokeBrowserSession(session: NanoHTTPD.IHTTPSession) {
        browserDeviceSession(session)?.let { device ->
            deviceSessions.remove(device.id)
            if (device.isRelay) device.relayTokenHash?.let { hash ->
                Thread({ HayCastRelayClient.revokeDevice(hash) }, "HayCast-Relay-Disconnect").start()
            }
        }
    }

    @Synchronized
    private fun revokeAllSessions() {
        deviceSessions.clear()
    }

    @Synchronized
    private fun pruneBrowserSessions(now: Long = System.currentTimeMillis()) {
        deviceSessions.values
            .filter { device ->
                when {
                    device.approved && device.isRelay -> false
                    device.approved -> now - device.createdAt >= 24L * 60 * 60 * 1000
                    else -> isPendingSessionExpired(device.createdAt, now)
                }
            }
            .forEach { deviceSessions.remove(it.id, it) }
    }

    internal fun isPendingSessionExpired(createdAt: Long, now: Long): Boolean =
        now >= createdAt && now - createdAt >= PENDING_SESSION_TTL_MS

    private fun isExpectedHost(session: NanoHTTPD.IHTTPSession): Boolean {
        val port = server?.listeningPort ?: return false
        val expected = "${serverHostAddress}:$port"
        return session.headers["host"]?.equals(expected, ignoreCase = true) == true
    }

    private fun isSameOrigin(session: NanoHTTPD.IHTTPSession): Boolean {
        val host = session.headers["host"] ?: return false
        val origin = session.headers["origin"] ?: return false
        return origin.trimEnd('/').equals("http://$host", ignoreCase = true)
    }

    @Synchronized
    private fun allowRemoteCommand(session: NanoHTTPD.IHTTPSession): Boolean {
        val device = browserDeviceSession(session) ?: return false
        return synchronized(device) {
            val now = android.os.SystemClock.elapsedRealtime()
            if (now - device.lastRemoteCommandAt < 45L) false else {
                device.lastRemoteCommandAt = now
                true
            }
        }
    }

    @Synchronized private fun allowCommand(): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastCommandAt < 55L) return false
        lastCommandAt = now
        return true
    }

    private fun isTokenValid(session: NanoHTTPD.IHTTPSession): Boolean {
        val expected = accessToken
        val supplied = session.parameters["token"]?.firstOrNull().orEmpty()
        val device = browserDeviceSession(session)
        val relaySession = device?.isRelay == true && device.approved && !device.relayTokenHash.isNullOrBlank()
        val approvedLocal = device?.approved == true && !device.isRelay && System.currentTimeMillis() - device.createdAt < 24L * 60 * 60 * 1000
        if (expected.isBlank() || (!relaySession && !approvedLocal && System.currentTimeMillis() > sessionExpiresAt) || supplied.isBlank()) return false
        return MessageDigest.isEqual(
            supplied.toByteArray(Charsets.UTF_8),
            expected.toByteArray(Charsets.UTF_8)
        )
    }

    private fun browserSessionCookie(session: NanoHTTPD.IHTTPSession): String? = session.headers["cookie"].orEmpty()
        .split(';').map { it.trim() }.firstOrNull { it.startsWith("haycast_session=") }
        ?.substringAfter('=')?.takeIf { it.matches(Regex("[a-f0-9]{48}")) }

    private fun browserDeviceSession(session: NanoHTTPD.IHTTPSession): BrowserDeviceSession? {
        val cookie = browserSessionCookie(session) ?: return null
        return deviceSessions.values.firstOrNull { it.cookie == cookie }
    }

    private fun isAuthorized(session: NanoHTTPD.IHTTPSession, requiredScope: String? = null): Boolean {
        val device = browserDeviceSession(session) ?: return false
        return device.approved && isTokenValid(session) && (requiredScope == null || requiredScope in device.scopes)
    }

    internal fun isNativeGamepadAction(action: String): Boolean {
        if (action in NATIVE_GAMEPAD_ACTIONS) return true
        val parts = action.split('_')
        return parts.size == 4 && parts[0] == "axis" && parts[1] in setOf("l", "r") &&
            parts[2].toIntOrNull()?.let { it in -100..100 } == true &&
            parts[3].toIntOrNull()?.let { it in -100..100 } == true && action.length <= 20
    }

    internal fun isAllowedRemoteAction(action: String): Boolean = action in ALLOWED_ACTIONS ||
        (action.length == 7 && action.startsWith("digit_") && action.last() in '0'..'9') || isNativeGamepadAction(action)

    internal fun isPlayerRemoteAction(action: String): Boolean = action in PLAYER_ACTIONS

    internal fun requiredScopeForAction(action: String): String = when {
        action in PLAYER_ACTIONS -> SCOPE_PLAYER
        action in APP_ACTIONS -> SCOPE_APPS
        else -> SCOPE_REMOTE
    }

    internal fun sanitizeApprovedScopes(scopes: Set<String>): Set<String> = scopes.intersect(ALL_SCOPES)

    fun approvePairing(requestId: String, scopes: Set<String> = setOf(SCOPE_REMOTE)) {
        val device = deviceSessions[requestId] ?: return
        if (!device.approved && (device.isRelay || System.currentTimeMillis() <= sessionExpiresAt)) {
            device.scopes = sanitizeApprovedScopes(scopes)
            if (device.isRelay && device.scopes.isNotEmpty()) {
                device.processing = true
                Thread({
                    val tokenHash = HayCastRelayClient.approvePairing(requestId, device.scopes)
                    if (tokenHash.isNullOrBlank()) {
                        deviceSessions.remove(requestId)
                    } else {
                        device.relayTokenHash = tokenHash
                        device.approved = true
                    }
                    device.processing = false
                }, "HayCast-Relay-Approve").start()
            } else {
                device.approved = device.scopes.isNotEmpty()
            }
        }
    }

    fun rejectPairing(requestId: String) {
        val device = deviceSessions.remove(requestId)
        if (device?.isRelay == true) Thread({ HayCastRelayClient.rejectPairing(requestId) }, "HayCast-Relay-Reject").start()
    }

    fun registerRelayPairing(requestId: String, deviceName: String) {
        if (requestId.isBlank() || deviceSessions.containsKey(requestId)) return
        val bytes = ByteArray(24).also { SecureRandom().nextBytes(it) }
        val cookie = bytes.joinToString("") { "%02x".format(it) }
        val safeName = deviceName.trim().take(100).ifBlank { "Telefon / tablet" }
        deviceSessions[requestId] = BrowserDeviceSession(requestId, safeName, cookie, System.currentTimeMillis(), isRelay = true)
        mutablePairingRequests.tryEmit(HayCastPairingRequest(requestId, safeName))
    }

    fun pendingPairings(): List<HayCastPairingRequest> {
        val now = System.currentTimeMillis()
        return deviceSessions.values.filter { !it.approved && !it.processing && now - it.createdAt <= SESSION_TTL_MS }
            .sortedBy { it.createdAt }
            .map { HayCastPairingRequest(it.id, it.deviceName) }
    }

    fun pairedDevices(): List<HayCastPairedDevice> = deviceSessions.values
        .filter { it.approved && (it.isRelay || System.currentTimeMillis() - it.createdAt < 24L * 60 * 60 * 1000) }
        .sortedByDescending { it.createdAt }
        .map { HayCastPairedDevice(it.id, it.deviceName, it.scopes, it.createdAt, it.isRelay) }

    fun restoreRelayDevices() {
        val devices = HayCastRelayClient.listDevices()
        val now = System.currentTimeMillis()
        for (index in 0 until devices.length()) {
            val item = devices.optJSONObject(index) ?: continue
            val id = item.optString("id")
            if (!id.matches(Regex("[a-f0-9]{64}")) || item.optBoolean("revoked") || item.optLong("expires", 0L) <= now) continue
            val scopesJson = item.optJSONArray("scopes") ?: JSONArray()
            val scopes = buildSet {
                for (scopeIndex in 0 until scopesJson.length()) {
                    scopesJson.optString(scopeIndex).takeIf { it in ALL_SCOPES }?.let { add(it) }
                }
            }
            if (scopes.isEmpty()) continue
            deviceSessions.putIfAbsent(
                id,
                BrowserDeviceSession(
                    id = id,
                    deviceName = item.optString("name", "Telefon / tablet"),
                    cookie = UUID.randomUUID().toString().replace("-", ""),
                    createdAt = item.optLong("created", now),
                    isRelay = true,
                    approved = true,
                    scopes = scopes,
                    relayTokenHash = id
                )
            )
        }
    }

    fun revokePairedDevice(deviceId: String) {
        val device = deviceSessions.remove(deviceId)
        if (device?.isRelay == true) device.relayTokenHash?.let { hash ->
            Thread({ HayCastRelayClient.revokeDevice(hash) }, "HayCast-Relay-Revoke").start()
        }
    }

    fun updatePairedDeviceScopes(deviceId: String, scopes: Set<String>): Boolean {
        val device = deviceSessions[deviceId] ?: return false
        val cleanScopes = sanitizeApprovedScopes(scopes)
        if (cleanScopes.isEmpty()) return false
        if (device.isRelay) {
            val hash = device.relayTokenHash ?: device.id
            if (!HayCastRelayClient.updateDeviceScopes(hash, cleanScopes)) return false
        }
        device.scopes = cleanScopes
        return true
    }

    fun handleRelayRpc(id: String, deviceHash: String, method: String, path: String, headers: JSONObject, body: String) {
        val device = deviceSessions.values.firstOrNull { it.isRelay && it.approved && it.relayTokenHash == deviceHash }
        val port = server?.listeningPort
        if (device == null || port == null || accessToken.isBlank()) {
            HayCastRelayClient.sendRpcResponse(JSONObject().put("type", "rpc_response").put("id", id).put("status", 403).put("body", "TV cihaz izni bulunamadı."))
            return
        }
        runCatching {
            val incoming = android.net.Uri.parse("http://127.0.0.1:$port$path")
            val query = incoming.buildUpon().clearQuery()
            incoming.queryParameterNames.filterNot { it == "token" }.forEach { key ->
                incoming.getQueryParameters(key).forEach { value -> query.appendQueryParameter(key, value) }
            }
            query.appendQueryParameter("token", accessToken)
            val localUrl = query.build().toString()
            val expectedHost = "$serverHostAddress:$port"
            val builder = Request.Builder().url(localUrl)
                .header("Host", expectedHost)
                .header("Origin", "http://$expectedHost")
                .header("Cookie", "haycast_session=${device.cookie}")
            if (method.equals("POST", true)) {
                val mediaType = headers.optString("content-type", "application/json").toMediaTypeOrNull()
                builder.post(body.toRequestBody(mediaType))
            } else builder.get()
            val client = OkHttpClient.Builder()
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(0, TimeUnit.MILLISECONDS)
                .callTimeout(0, TimeUnit.MILLISECONDS)
                .build()
            client.newCall(builder.build()).execute().use { response ->
                val responseHeaders = JSONObject()
                    .put("content-type", response.header("Content-Type") ?: "application/octet-stream")
                response.header("Content-Disposition")?.let { responseHeaders.put("content-disposition", it) }
                response.header("Cache-Control")?.let { responseHeaders.put("cache-control", it) }
                response.header("Content-Range")?.let { responseHeaders.put("content-range", it) }
                if (!HayCastRelayClient.sendRpcResponse(JSONObject().put("type", "rpc_response_start").put("id", id)
                        .put("status", response.code).put("headers", responseHeaders).put("encoding", "base64"))) {
                    throw IOException("Cloudflare yanıt akışı başlatılamadı.")
                }
                val source = response.body?.source()
                if (source != null) {
                    val buffer = ByteArray(192 * 1024)
                    while (true) {
                        val count = source.read(buffer, 0, buffer.size)
                        if (count < 0) break
                        if (count == 0) continue
                        val chunk = android.util.Base64.encodeToString(buffer.copyOf(count), android.util.Base64.NO_WRAP)
                        if (!HayCastRelayClient.sendRpcResponse(JSONObject().put("type", "rpc_response_chunk").put("id", id).put("body", chunk))) {
                            throw IOException("Cloudflare dosya aktarım bağlantısı kesildi.")
                        }
                        while (HayCastRelayClient.queuedBytes() > 2L * 1024L * 1024L) Thread.sleep(8)
                    }
                }
                HayCastRelayClient.sendRpcResponse(JSONObject().put("type", "rpc_response_end").put("id", id))
            }
        }.onFailure { error ->
            HayCastRelayClient.sendRpcResponse(JSONObject().put("type", "rpc_response").put("id", id)
                .put("status", 502).put("body", error.message ?: "TV iç API isteği başarısız."))
        }
    }

    fun qrCode(value: String, size: Int = 420): Bitmap {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 2
        )
        val matrix = MultiFormatWriter().encode(value, BarcodeFormat.QR_CODE, size, size, hints)
        return Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).also { bitmap ->
            for (x in 0 until size) for (y in 0 until size) {
                bitmap.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
            }
        }
    }

    private fun localIpv4Address(context: Context?): String? = runCatching {
        // Önce Android'in Wi-Fi/Ethernet ağlarını kullan; VPN arayüzünün adresini QR'a koyma.
        val connectivity = context?.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val networkAddress = connectivity?.allNetworks
            ?.asSequence()
            ?.mapNotNull { network ->
                val capabilities = connectivity.getNetworkCapabilities(network) ?: return@mapNotNull null
                val isLan = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                    capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
                if (!isLan || capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) return@mapNotNull null
                connectivity.getLinkProperties(network)?.linkAddresses
                    ?.mapNotNull { it.address as? Inet4Address }
                    ?.firstOrNull { it.isSiteLocalAddress && !it.isLoopbackAddress && !it.isLinkLocalAddress }
                    ?.hostAddress
            }
            ?.firstOrNull()
        if (!networkAddress.isNullOrBlank()) return@runCatching networkAddress

        // Bazı TV ROM'ları LinkProperties döndürmez; arayüz adını önceliklendirerek güvenli geri dönüş yap.
        Collections.list(NetworkInterface.getNetworkInterfaces())
            .asSequence()
            .filter { it.isUp && !it.isLoopback }
            .filter { network ->
                val name = network.name.lowercase()
                !listOf("tun", "tap", "ppp", "rmnet", "dummy", "veth", "lo").any(name::startsWith)
            }
            .sortedBy { network ->
                val name = network.name.lowercase()
                when {
                    name.startsWith("wlan") || name.startsWith("wifi") -> 0
                    name.startsWith("eth") || name.startsWith("en") -> 1
                    name.startsWith("br") || name.startsWith("ap") -> 2
                    else -> 3
                }
            }
            .flatMap { Collections.list(it.inetAddresses).asSequence() }
            .filterIsInstance<Inet4Address>()
            .firstOrNull { it.isSiteLocalAddress && !it.isLoopbackAddress && !it.isLinkLocalAddress }
            ?.hostAddress
    }.getOrNull()

    @Synchronized
    private fun verifyPairingPin(pin:String):String? {
        val expected=currentPairingPin()
        if(expected.isBlank() || pinFailures>=8 || accessToken.isBlank())return null
        if(pin.matches(Regex("[0-9]{8}")) && MessageDigest.isEqual(pin.toByteArray(Charsets.UTF_8),expected.toByteArray(Charsets.UTF_8))) {
            // Still requires the existing, separate TV approval and per-device scopes.
            return accessToken
        }
        pinFailures++
        return null
    }

    private fun pinPairingPage():String = """
        <!doctype html><html lang="tr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>HayCast • Eşleştirme</title>
        <style>body{background:#142536;color:#e8eef2;font:16px system-ui;margin:24px}main{max-width:420px;margin:8vh auto;background:#1b2b3b;padding:24px;border-radius:12px}input,button{box-sizing:border-box;width:100%;padding:14px;margin:8px 0;border-radius:8px;font:inherit}button{background:#91cddc;color:#142536;border:0}</style></head>
        <body><main><h1>HayCast</h1><p>TV ekranındaki 8 haneli PIN'i girin. Ardından TV'den bağlantıyı onaylayın.</p><p>Yerel bağlantı HTTP kullanır. Yalnızca güvendiğiniz ağda kullanın.</p><form id="form"><input id="pin" type="text" inputmode="numeric" pattern="[0-9]{8}" maxlength="8" required autocomplete="off" placeholder="8 haneli PIN" aria-label="Eşleştirme PIN'i"><button id="submit">Eşleştir</button></form><p id="status" role="status"></p></main>
        <script>document.getElementById('form').addEventListener('submit',async e=>{e.preventDefault();const b=document.getElementById('submit'),s=document.getElementById('status');b.disabled=true;try{const r=await fetch('/pair',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({pin:document.getElementById('pin').value})});const d=await r.json();if(!r.ok||!d.ok||typeof d.path!=='string'||!d.path.startsWith('/?token='))throw Error(d.error||'Eşleştirme reddedildi.');location.replace(d.path)}catch(e){s.textContent=e.message||'Bağlantı kurulamadı.';b.disabled=false}})</script></body></html>
    """.trimIndent()

    private fun remotePage(token: String): String = """
        <!doctype html><html lang="tr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no">
        <meta name="theme-color" content="#10131b"><meta name="color-scheme" content="dark"><title>HayalOS · Telefon Kumandası</title>
        <style>
        *{box-sizing:border-box}body{margin:0;background:#090c12;color:#f5f6fa;font:15px system-ui,sans-serif;min-height:100vh}
        main{visibility:hidden;width:min(100%,560px);margin:auto;padding:16px 14px 28px}.head{display:flex;align-items:center;justify-content:space-between;gap:10px;padding:8px 2px 16px}
        h1{font-size:19px;margin:0;color:#d4b8ff}.sub{font-size:12px;color:#aab1bf;margin:4px 0 0}.pill{font-size:11px;border:1px solid #3b554a;border-radius:20px;padding:6px 10px;color:#8de0b1}
        nav{display:grid;grid-template-columns:repeat(5,1fr);gap:6px;margin:4px 0 14px}nav button{min-height:42px;font-size:12px;border-radius:12px;background:#1a202b;color:#aeb8c8;border:1px solid #2a3341}nav button.active{background:#35284b;color:#e8d8ff;border-color:#7554a0}
        section.panel{display:none;background:#141a24;border:1px solid #283342;border-radius:20px;padding:16px;margin-bottom:12px}section.panel.active{display:block}
        h2{font-size:15px;margin:0 0 12px;color:#d8c4ff}.pad{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:9px;max-width:330px;margin:16px auto}
        button{border:1px solid #343d4d;border-radius:15px;background:#252d3a;color:#fff;min-height:58px;font-size:20px;touch-action:manipulation;user-select:none}
        button:active{background:#68469b;transform:scale(.97)}button:disabled{opacity:.18}.wide{font-size:14px;min-height:48px}.media{display:grid;grid-template-columns:repeat(3,1fr);gap:8px}
        select{width:100%;min-height:44px;margin:8px 0;padding:10px;border:1px solid #4b5364;border-radius:12px;background:#0b1019;color:white;font-size:14px}.media button{font-size:13px;min-height:50px}.formrow input{width:100%;min-height:48px;margin:8px 0;padding:12px;border:1px solid #4b5364;border-radius:12px;background:#0b1019;color:white;font-size:15px}
        .formrow button{font-size:13px;padding:0 14px;background:#65449a}.setting{display:flex;align-items:center;gap:10px;padding:10px 2px;color:#aeb8c8;font-size:13px}.setting input{width:18px;height:18px;accent-color:#9b72d0}.hint,.status{font-size:12px;color:#aeb8c8;line-height:1.5}.status{min-height:22px;margin-top:12px}.divider{height:1px;background:#2a3341;margin:14px 0}
        .pairing{position:fixed;inset:0;z-index:99;display:grid;place-items:center;padding:22px;background:#070a12f2;text-align:center}.pairing[hidden]{display:none}.paircard{width:min(100%,380px);padding:24px;border:1px solid #66518a;border-radius:20px;background:#171a28}.paircard h2{font-size:18px}
        @media(min-width:500px){main{padding-top:24px}.pad{gap:12px}.pad button{min-height:68px}}
        </style></head><body><main>
        <header class="head"><div><h1>HAYALOS · HAYCAST</h1><p class="sub">TV telefon kontrol merkezi</p></div><span class="pill" id="connection">Bağlı</span></header>
        <nav role="tablist" aria-label="Kontrol bölümleri">
          <button class="active" role="tab" aria-selected="true" aria-controls="remote" data-tab="remote">Kumanda</button><button role="tab" aria-selected="false" aria-controls="screenPanel" data-tab="screenPanel">TV Ekranı</button><button role="tab" aria-selected="false" aria-controls="contentPanel" data-tab="contentPanel">İçerik</button><button role="tab" aria-selected="false" aria-controls="player" data-tab="player">Player</button><button role="tab" aria-selected="false" aria-controls="connectionPanel" data-tab="connectionPanel">Bağlantı</button>
        </nav>
        <p style="margin:0 0 12px"><a href="/haycast/?token=$token" style="display:block;padding:12px 14px;border:1px solid #7554a0;border-radius:12px;color:#e8d8ff;text-decoration:none;text-align:center">HayCast Gelişmiş Kontrol Merkezi ↗</a></p>
        <section class="panel active" role="tabpanel" id="remote"><h2>Dokunmatik kumanda</h2>
          <div class="pad">
            <button disabled aria-hidden="true"></button><button data-a="up" aria-label="Yukarı">▲</button><button disabled aria-hidden="true"></button>
            <button data-a="left" aria-label="Sol">◀</button><button data-a="ok" aria-label="Tamam">OK</button><button data-a="right" aria-label="Sağ">▶</button>
            <button data-a="back" class="wide">Geri</button><button data-a="down" aria-label="Aşağı">▼</button><button data-a="menu" class="wide">Menü</button>
          </div><div class="media">
            <button data-a="home">Ana Sayfa</button><button data-a="apps">Uygulamalar</button><button data-a="recent">Son Uygulamalar</button><button data-a="quick_settings">Hızlı Ayarlar</button><button data-a="select">Seç</button>
          </div><form id="textForm"><div class="formrow"><input id="remoteText" type="text" maxlength="512" autocomplete="off" placeholder="TV'deki seçili alana metin yaz"></div><button class="wide" type="submit" style="width:100%">Metni TV'ye gönder</button></form><p class="hint">Metin gönderimi için TV'de bir yazı alanı seçili olmalı ve HayalOS Erişilebilirlik izni açık olmalıdır.</p><p class="hint">Yön tuşları ve OK ile TV arayüzünde gezin. Telefon bağlantısı kesilse de fiziksel TV kumandası çalışır.</p><label class="setting"><input id="hapticToggle" type="checkbox"> Kumanda dokunuşlarında titreşim (destekleniyorsa)</label>
        </section>
        <section class="panel" role="tabpanel" id="player"><h2>Şimdi oynatılıyor</h2><div id="nowPlaying" class="hint">TV Player durumu bekleniyor…</div><div class="divider"></div><h2>Player kumandası</h2><div class="media">
          <button data-a="channel_prev">Önceki Kanal</button><button data-a="item_prev">Önceki İçerik</button><button data-a="play_pause">Oynat / Duraklat</button><button data-a="item_next">Sonraki İçerik</button><button data-a="channel_next">Sonraki Kanal</button>
          <button data-a="seek_back">−30 saniye</button><button data-a="seek_forward">+30 saniye</button><button data-a="mute">Sessiz</button>
          <button data-a="vol_down">Ses −</button><button data-a="vol_up">Ses +</button><button data-a="aspect">Görüntü</button>
          <button data-a="epg">EPG</button><button data-a="pip">Çoklu ekran</button><button data-a="sources">Kaynaklar</button>
          <button data-a="tools">Araçlar</button><button data-a="library">Kütüphane</button><button data-a="settings">Player ayarları</button>
          <button data-a="search">Player'da ara</button>
        </div><p class="hint">Komutlar TV'deki açık Player'a iletilir. Bu kumanda kendi başına kanal veya içerik seçmez.</p></section>
        <section class="panel" role="tabpanel" id="screenPanel"><h2>TV ekranı</h2><p class="hint">TV ekranının güvenli önizlemesi. Dokunarak seçim yap, kaydırarak listeleri hareket ettir. Görüntü yalnızca bu bölüm açıkken istenir; DRM veya güvenli pencereler Android tarafından gizlenebilir.</p>
          <img id="tvScreen" alt="TV ekran önizlemesi" style="display:block;width:100%;min-height:180px;max-height:60vh;object-fit:contain;touch-action:none;background:#05070b;border:1px solid #303a49;border-radius:14px">
          <div id="screenStatus" class="status">TV ekranı bekleniyor…</div><div class="media"><button id="toggleScreen" class="wide">Önizlemeyi duraklat</button><button id="refreshScreen" class="wide">Ekranı yenile</button></div></section>
        <section class="panel" role="tabpanel" id="contentPanel"><h2>TV içerik kütüphanesi</h2><p class="hint">TV'de yüklü kaynaklardan gelen kanal, film, dizi ve bölüm listesi. Bir içerik seçtiğinde TV ekranında oynatma onayı istenir.</p>
          <input id="contentSearch" type="search" placeholder="İçerik ara…" autocomplete="off"><select id="contentKind" aria-label="İçerik türü"><option value="">Tüm türler</option><option value="live">Canlı TV</option><option value="radio">Radyo</option><option value="movie">Filmler</option><option value="series">Diziler</option><option value="episode">Bölümler</option></select><div id="contentList" class="media" style="grid-template-columns:1fr">İçerikler yükleniyor…</div><button id="refreshContent" class="wide" style="width:100%;margin-top:10px">Listeyi yenile</button><div id="contentStatus" class="status"></div></section>
        <section class="panel" role="tabpanel" id="connectionPanel"><h2>Bağlantı bilgisi</h2><p class="hint">Bu kontrol oturumu geçicidir. QR kodu yenilendiğinde eski oturum kapanır. Telefon ve TV aynı yerel Wi-Fi ağında olmalıdır.</p><p class="hint" id="grantedPermissions">Verilen izinler bekleniyor…</p><div id="mediaTransfer" hidden><h3>Medya bağlantısı gönder</h3><input id="mediaUrl" type="url" inputmode="url" autocomplete="url" placeholder="https://…"><button class="wide" id="sendMediaUrl" style="width:100%">Player'a gönder</button><div class="divider"></div><h3>Dosya aktarım kuyruğu</h3><p class="hint">Video, ses ve görseller TV'nin özel alanına aktarılır. Tek dosya en fazla 512 MB. Player otomatik başlatılmaz.</p><input id="mediaFiles" type="file" accept="video/*,audio/*,image/*" multiple><button class="wide" id="sendFiles" style="width:100%">Seçilen dosyaları aktar</button><button class="wide" id="pauseFiles" style="width:100%" disabled>Aktarımı duraklat</button><button class="wide" id="cancelFiles" style="width:100%" disabled>Aktarımı iptal et</button><div id="transferProgress" class="status" aria-live="polite">Kuyruk boş.</div><div id="transferLibrary" class="hint"></div><p class="hint" id="mediaStatus">TV'de oynatma başlamadan önce ayrıca onay istenir.</p></div><button class="wide" id="disconnect" style="width:100%">Bağlantıyı kes</button><div id="connectionStatus" class="status"></div></section>
        <div id="status" class="status" role="status" aria-live="polite">Komut bekleniyor</div></main>
        <div id="pairingWait" class="pairing"><div class="paircard"><h2>TV'den bağlantı onayı bekleniyor</h2><p id="pairingMessage" class="hint">Telefon kontrolünü kullanabilmek için TV ekranındaki isteği onaylayın.</p></div></div>
        <script>
        const token=new URLSearchParams(location.search).get('token')||'';
        const status=document.getElementById('status');let paired=false;
        const hapticToggle=document.getElementById('hapticToggle');
        try{hapticToggle.checked=localStorage.getItem('haycast_haptics')==='1';}catch(e){}
        hapticToggle.addEventListener('change',()=>{try{localStorage.setItem('haycast_haptics',hapticToggle.checked?'1':'0');}catch(e){}});
        function haptic(){if(hapticToggle.checked&&'vibrate' in navigator)navigator.vibrate(12);}
        let pairingLoading=false,grantedScopes=new Set();
        function applyGrantedScopes(scopes){grantedScopes=new Set(scopes||[]);const scopeLabels={remote:'Temel kumanda',screen:'TV ekranı',apps:'Uygulamalar',player:'Player kontrolü',content:'İçerik seçimi',media:'Medya aktarımı'};document.getElementById('grantedPermissions').textContent='Verilen izinler: '+(Array.from(grantedScopes).map(s=>scopeLabels[s]).filter(Boolean).join(', ')||'Aktif izin yok');document.getElementById('mediaTransfer').hidden=!grantedScopes.has('media');const visibility={'screen':'screenPanel','content':'contentPanel','player':'player'};Object.entries(visibility).forEach(([scope,id])=>{const tab=document.querySelector('[data-tab="'+id+'"]');if(tab)tab.hidden=!grantedScopes.has(scope);});const remoteTab=document.querySelector('[data-tab="remote"]');if(remoteTab)remoteTab.hidden=!(grantedScopes.has('remote')||grantedScopes.has('apps'));const remoteAllowed=grantedScopes.has('remote');const screenImage=document.getElementById('tvScreen');if(screenImage)screenImage.style.pointerEvents=remoteAllowed?'auto':'none';const remotePanel=document.getElementById('remote');remotePanel.querySelector('.pad').hidden=!remoteAllowed;document.getElementById('textForm').hidden=!remoteAllowed;remotePanel.querySelector('.setting').hidden=!remoteAllowed;const playerActions=new Set(['epg','pip','sources','tools','library','settings','search','play_pause','prev','next','channel_prev','channel_next','item_prev','item_next','seek_back','seek_forward','aspect']);document.querySelectorAll('button[data-a]').forEach(b=>{const action=b.dataset.a;if(action==='apps'||action==='recent')b.hidden=!grantedScopes.has('apps');else if(playerActions.has(action))b.hidden=!grantedScopes.has('player');else b.hidden=!remoteAllowed;});}
        async function checkPairing(){if(document.hidden||pairingLoading)return;pairingLoading=true;try{const r=await fetch('/pairing-status?token='+encodeURIComponent(token),{cache:'no-store'});if(!r.ok)throw new Error('QR kodunun süresi doldu veya bağlantı kapatıldı.');const data=await r.json();paired=!!data.approved;if(paired&&!location.pathname.startsWith('/haycast/')){location.replace('/haycast/?token='+encodeURIComponent(token));return;}applyGrantedScopes(data.scopes||[]);document.getElementById('pairingWait').hidden=paired;document.getElementById('connection').textContent=paired?'Bağlı':'Onay bekleniyor';if(paired&&!window.contentLoaded){window.contentLoaded=true;if(grantedScopes.has('content'))refreshContent();if(grantedScopes.has('player'))refreshPlayerStatus();if(grantedScopes.has('media'))refreshTransferStatus();}}catch(e){paired=false;applyGrantedScopes([]);document.getElementById('connection').textContent='Bağlantı yok';document.getElementById('pairingWait').hidden=false;document.getElementById('pairingMessage').textContent=e.message;}finally{pairingLoading=false;}}
        checkPairing();setInterval(checkPairing,1200);
        const tabButtons=Array.from(document.querySelectorAll('[data-tab]'));
        function activateTab(button){tabButtons.forEach(x=>{const active=x===button;x.classList.toggle('active',active);x.setAttribute('aria-selected',active?'true':'false');x.tabIndex=active?0:-1;});document.querySelectorAll('.panel').forEach(x=>x.classList.toggle('active',x.id===button.dataset.tab));if(button.dataset.tab==='screenPanel')refreshScreen();if(button.dataset.tab==='contentPanel')refreshContent();if(button.dataset.tab==='player')refreshPlayerStatus();if(button.dataset.tab==='connectionPanel')refreshTransferStatus();}
        tabButtons.forEach((b,index)=>{b.addEventListener('click',()=>activateTab(b));b.addEventListener('keydown',e=>{let next=index;if(e.key==='ArrowRight')next=(index+1)%tabButtons.length;else if(e.key==='ArrowLeft')next=(index-1+tabButtons.length)%tabButtons.length;else if(e.key==='Home')next=0;else if(e.key==='End')next=tabButtons.length-1;else return;e.preventDefault();tabButtons[next].focus();activateTab(tabButtons[next]);});});
        async function post(path,data){const r=await fetch(path+'?token='+encodeURIComponent(token),{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify(data),cache:'no-store'});let result={};try{result=await r.json()}catch(e){}if(!r.ok)throw new Error(result.error||'İstek reddedildi');return result;}
        let transferCancelled=false,transferPaused=false,activeTransferId='';
         async function refreshTransferStatus(){if(!grantedScopes.has('media'))return;try{const r=await fetch('/transfer/status?token='+encodeURIComponent(token),{cache:'no-store'});if(!r.ok)return;const data=await r.json();const box=document.getElementById('transferLibrary');box.replaceChildren();if((data.active||[]).length){const heading=document.createElement('b');heading.textContent='Devam eden aktarımlar';box.appendChild(heading);(data.active||[]).forEach(x=>{const line=document.createElement('div');line.textContent=x.name+' · '+Math.round(x.received/Math.max(1,x.total)*100)+'%';box.appendChild(line);});}if((data.completed||[]).length){const heading=document.createElement('b');heading.textContent='TV’deki dosyalar · Telefona indir';heading.style.display='block';heading.style.marginTop='10px';box.appendChild(heading);(data.completed||[]).forEach(x=>{const link=document.createElement('a');link.href='/transfer/download?id='+encodeURIComponent(x.id)+'&token='+encodeURIComponent(token);link.textContent='⬇ '+x.name+' · '+Math.round(x.bytes/1048576)+' MB';link.style.display='block';link.style.color='#cbb1ff';link.style.padding='8px 0';link.setAttribute('download',x.name);box.appendChild(link);});}}catch(e){}}function bytesToBase64(bytes){let binary='';for(let i=0;i<bytes.length;i+=0x8000)binary+=String.fromCharCode(...bytes.subarray(i,i+0x8000));return btoa(binary);}
         document.getElementById('sendFiles').addEventListener('click',async()=>{const files=Array.from(document.getElementById('mediaFiles').files||[]);const out=document.getElementById('transferProgress');if(!files.length){out.textContent='Önce aktarılacak dosyaları seç.';return;}if(!window.confirm(files.length+' dosya TV\'ye aktarılacak. Devam edilsin mi?'))return;transferCancelled=false;transferPaused=false;document.getElementById('sendFiles').disabled=true;document.getElementById('pauseFiles').disabled=false;document.getElementById('cancelFiles').disabled=false;try{for(const file of files){if(transferCancelled||transferPaused)break;if(file.size<1||file.size>512*1024*1024)throw new Error(file.name+': Dosya 1 bayt–512 MB aralığında olmalı.');let sha256='';if(globalThis.crypto?.subtle&&file.size<=64*1024*1024){out.textContent='Dosya bütünlüğü hesaplanıyor…';sha256=Array.from(new Uint8Array(await crypto.subtle.digest('SHA-256',await file.arrayBuffer())),b=>b.toString(16).padStart(2,'0')).join('');}const started=await post('/transfer/start',{name:file.name,type:file.type||'application/octet-stream',size:file.size,sha256});activeTransferId=started.id;let offset=started.offset||0;while(offset<file.size&&!transferCancelled&&!transferPaused){const chunk=await file.slice(offset,Math.min(file.size,offset+512*1024)).arrayBuffer();const bytes=new Uint8Array(chunk);const result=await post('/transfer/chunk',{id:activeTransferId,offset,data:bytesToBase64(bytes)});offset=result.received;out.textContent=file.name+' · '+Math.floor(offset/file.size*100)+'%';}if(transferCancelled){await post('/transfer/cancel',{id:activeTransferId}).catch(()=>{});break;}if(transferPaused){out.textContent=file.name+' · Aktarım duraklatıldı. SHA-256 destekleniyorsa aynı dosyayı yeniden seçebilirsiniz.';activeTransferId='';break;}await post('/transfer/complete',{id:activeTransferId});out.textContent=file.name+' · TV\'ye aktarıldı';activeTransferId='';await refreshTransferStatus();}if(transferCancelled)out.textContent='Aktarım iptal edildi.';else if(transferPaused)out.textContent='Kuyruk duraklatıldı. Devam etmek için sıradaki dosyayı seçin.';else out.textContent='Seçilen dosyaların aktarımı tamamlandı.';}catch(e){out.textContent=transferCancelled?'Aktarım iptal edildi.':(e.message||'Bağlantı kesildi.')+' Yarım dosya TV’de tutuldu; SHA-256 desteklenmiyorsa yeni aktarım başlatmadan önce yarım dosyayı iptal edin.';}finally{document.getElementById('sendFiles').disabled=false;document.getElementById('pauseFiles').disabled=true;document.getElementById('cancelFiles').disabled=true;activeTransferId='';await refreshTransferStatus();}});
         document.getElementById('pauseFiles').addEventListener('click',()=>{transferPaused=true;document.getElementById('pauseFiles').disabled=true;document.getElementById('transferProgress').textContent='Mevcut parça tamamlanınca aktarım duraklatılacak…';});
         document.getElementById('cancelFiles').addEventListener('click',async()=>{transferCancelled=true;const id=activeTransferId;if(id)await post('/transfer/cancel',{id}).catch(()=>{});});
         document.getElementById('sendMediaUrl').addEventListener('click',async()=>{const out=document.getElementById('mediaStatus');let parsed;try{parsed=new URL(document.getElementById('mediaUrl').value.trim());if(!['http:','https:'].includes(parsed.protocol)||parsed.username||parsed.password)throw new Error('Yalnızca kullanıcı bilgisi içermeyen http/https adresleri desteklenir.');}catch(e){out.textContent=e.message||'Geçerli bir medya veya web adresi girin.';return;}if(!window.confirm('Bu site veya uygulama bağlantısı TV’ye gönderilecek. HayCast yalnızca açık video akışını arar; Player’da açmak için TV’de ayrıca onay istenir. Devam edilsin mi?'))return;out.textContent='Video kaynağı aranması için bağlantı TV’ye gönderiliyor…';try{const result=await post('/cast',{url:parsed.toString()});out.textContent=result.message||'TV onayı bekleniyor.';}catch(e){out.textContent=e.message||'Bağlantı gönderilemedi.';}});
        async function send(action){try{await post('/command',{action});status.textContent='Komut TV’ye iletildi';}catch(e){status.textContent=e.message||'TV bağlantısı kesildi';document.getElementById('connection').textContent='Bağlantı yok';}}
        let holdDelay=null,holdTimer=null,held=false;
        function stopHold(){if(holdDelay)clearTimeout(holdDelay);if(holdTimer)clearInterval(holdTimer);holdDelay=null;holdTimer=null;}
        document.querySelectorAll('button[data-a]').forEach(b=>{
          b.addEventListener('pointerdown',()=>{held=false;const action=b.dataset.a;stopHold();if(['up','down','left','right','vol_up','vol_down'].includes(action)){holdDelay=setTimeout(()=>{held=true;send(action);holdTimer=setInterval(()=>send(action),180);},380);}});
          b.addEventListener('pointerup',stopHold);b.addEventListener('pointercancel',stopHold);
          b.addEventListener('click',()=>{if(!held){haptic();send(b.dataset.a);}held=false;});
        });
        window.addEventListener('pointerup',stopHold);
        document.getElementById('textForm').addEventListener('submit',async e=>{e.preventDefault();const input=document.getElementById('remoteText');if(!input.value.trim())return;try{const result=await post('/text',{text:input.value});status.textContent=result.message||'Metin gönderildi';input.value='';}catch(err){status.textContent=err.message||'Metin gönderilemedi';}});
        let screenLoading=false,screenPaused=false,screenObjectUrl=null;
        document.getElementById('toggleScreen').addEventListener('click',()=>{screenPaused=!screenPaused;document.getElementById('toggleScreen').textContent=screenPaused?'Önizlemeyi sürdür':'Önizlemeyi duraklat';document.getElementById('screenStatus').textContent=screenPaused?'Ekran paylaşımı duraklatıldı. TV’den yeni görüntü alınmıyor.':'Ekran önizlemesi yeniden etkin.';if(!screenPaused)refreshScreen();});
        async function refreshScreen(){const panel=document.getElementById('screenPanel');if(document.hidden||screenPaused||!paired||!panel.classList.contains('active')||screenLoading)return;screenLoading=true;const out=document.getElementById('screenStatus');out.textContent='TV ekranı alınıyor…';try{const r=await fetch('/screen?token='+encodeURIComponent(token)+'&t='+Date.now(),{cache:'no-store'});if(!r.ok){let data={};try{data=await r.json()}catch(e){}throw new Error(data.error||'TV ekranı alınamadı.');}const blob=await r.blob();const nextUrl=URL.createObjectURL(blob);const previous=screenObjectUrl;screenObjectUrl=nextUrl;document.getElementById('tvScreen').src=nextUrl;if(previous)URL.revokeObjectURL(previous);out.textContent='Canlı ekran önizlemesi';}catch(e){out.textContent=e.message||'Ekran alınamadı.';}finally{screenLoading=false;}}
        document.getElementById('refreshScreen').addEventListener('click',refreshScreen);
        const tvScreen=document.getElementById('tvScreen');let screenPointer=null,screenSwipeConsumed=false;
        function screenPoint(clientX,clientY){const rect=tvScreen.getBoundingClientRect();if(!tvScreen.naturalWidth||!tvScreen.naturalHeight)return null;const scale=Math.min(rect.width/tvScreen.naturalWidth,rect.height/tvScreen.naturalHeight);const w=tvScreen.naturalWidth*scale,h=tvScreen.naturalHeight*scale,left=rect.left+(rect.width-w)/2,top=rect.top+(rect.height-h)/2;const x=(clientX-left)/w,y=(clientY-top)/h;return x<0||x>1||y<0||y>1?null:{x,y};}
        let pendingTap=null,tapTimer=null,screenTapConsumed=false;
        async function sendTap(point,duration=90){await post('/tap',{...point,duration});}
        tvScreen.addEventListener('pointerdown',e=>{if(!paired)return;const point=screenPoint(e.clientX,e.clientY);const doubleTapCandidate=!!(pendingTap&&Date.now()-pendingTap.time<320&&point&&Math.hypot((pendingTap.point.x-point.x)*tvScreen.naturalWidth,(pendingTap.point.y-point.y)*tvScreen.naturalHeight)<32);if(doubleTapCandidate){if(tapTimer)clearTimeout(tapTimer);tapTimer=null;}screenPointer={point,x:e.clientX,y:e.clientY,longPressed:false,doubleTapCandidate,holdTimer:null};screenPointer.holdTimer=setTimeout(async()=>{if(!screenPointer||!screenPointer.point)return;screenPointer.longPressed=true;screenTapConsumed=true;pendingTap=null;if(tapTimer){clearTimeout(tapTimer);tapTimer=null;}try{await sendTap(screenPointer.point,650);document.getElementById('screenStatus').textContent='Uzun basma TV’ye iletildi';}catch(err){document.getElementById('screenStatus').textContent=err.message||'Uzun basma gönderilemedi';}},520);try{tvScreen.setPointerCapture(e.pointerId);}catch(err){}});
        tvScreen.addEventListener('pointerup',async e=>{if(!screenPointer)return;const start=screenPointer;screenPointer=null;if(start.holdTimer)clearTimeout(start.holdTimer);if(start.longPressed)return;const end=screenPoint(e.clientX,e.clientY);if(!start.point||!end)return;const distance=Math.hypot(e.clientX-start.x,e.clientY-start.y);if(distance>=18){if(tapTimer){clearTimeout(tapTimer);tapTimer=null;pendingTap=null;}screenSwipeConsumed=true;try{await post('/swipe',{x1:start.point.x,y1:start.point.y,x2:end.x,y2:end.y,duration:280});document.getElementById('screenStatus').textContent='Kaydırma TV’ye iletildi';}catch(err){document.getElementById('screenStatus').textContent=err.message||'Kaydırma gönderilemedi';}return;}if(start.doubleTapCandidate&&pendingTap){const point=pendingTap.point;pendingTap=null;if(tapTimer){clearTimeout(tapTimer);tapTimer=null;}try{await sendTap(point);await new Promise(resolve=>setTimeout(resolve,150));await sendTap(point);document.getElementById('screenStatus').textContent='Çift dokunma TV’ye iletildi';}catch(err){document.getElementById('screenStatus').textContent=err.message||'Çift dokunma gönderilemedi';}return;}if(tapTimer)clearTimeout(tapTimer);pendingTap={point:end,time:Date.now()};tapTimer=setTimeout(async()=>{const queued=pendingTap;pendingTap=null;tapTimer=null;if(!queued)return;try{await sendTap(queued.point);document.getElementById('screenStatus').textContent='Dokunma TV’ye iletildi';}catch(err){document.getElementById('screenStatus').textContent=err.message||'Dokunma gönderilemedi';}},320);});
        tvScreen.addEventListener('pointercancel',()=>{if(screenPointer?.holdTimer)clearTimeout(screenPointer.holdTimer);screenPointer=null;});
        tvScreen.addEventListener('click',e=>{if(screenSwipeConsumed){screenSwipeConsumed=false;return;}if(screenTapConsumed){screenTapConsumed=false;e.preventDefault();}});
        setInterval(refreshScreen,2000);
        let contentItems=[],contentLoading=false;
        function renderContent(){const q=document.getElementById('contentSearch').value.trim().toLocaleLowerCase('tr');const kind=document.getElementById('contentKind').value;const list=document.getElementById('contentList');list.replaceChildren();const shown=contentItems.filter(x=>(!kind||x.kind===kind)&&(x.title+' '+x.kind+' '+x.group).toLocaleLowerCase('tr').includes(q));if(!shown.length){list.textContent='TV’de listelenecek içerik bulunamadı.';return;}shown.forEach(item=>{const b=document.createElement('button');b.className='wide';b.style.textAlign='left';b.style.padding='10px 12px';b.textContent=({live:'CANLI TV',radio:'RADYO',movie:'FİLM',series:'DİZİ',episode:'BÖLÜM'}[item.kind]||'İÇERİK')+' · '+item.title+(item.group?' — '+item.group:'');b.addEventListener('click',async()=>{if(!window.confirm('“'+item.title+'” içeriği TV’de açılsın mı? Mevcut oynatma değişebilir.'))return;const out=document.getElementById('contentStatus');out.textContent='TV’den onay bekleniyor…';try{const result=await post('/play',{sourceId:item.sourceId,id:item.id});out.textContent=result.message||'TV’ye iletildi';}catch(e){out.textContent=e.message||'İçerik gönderilemedi';}});list.appendChild(b);});}
        async function refreshContent(){if(contentLoading||document.hidden||!paired||!grantedScopes.has('content'))return;contentLoading=true;const out=document.getElementById('contentStatus');out.textContent='TV içerikleri alınıyor…';try{const r=await fetch('/content?token='+encodeURIComponent(token),{cache:'no-store'});if(!r.ok)throw new Error('TV içerik listesine erişilemiyor');const data=await r.json();contentItems=data.items||[];renderContent();out.textContent=contentItems.length+' içerik bulundu.';}catch(e){out.textContent=e.message;document.getElementById('contentList').textContent='TV içerikleri yüklenemedi.';}finally{contentLoading=false;}}
        document.getElementById('contentSearch').addEventListener('input',renderContent);
        document.getElementById('contentKind').addEventListener('change',renderContent);
        setInterval(()=>{if(paired&&!document.hidden&&document.getElementById('contentPanel').classList.contains('active'))refreshContent();},8000);
        document.getElementById('refreshContent').addEventListener('click',refreshContent);
        let playerStatusLoading=false;async function refreshPlayerStatus(){if(playerStatusLoading||document.hidden||!paired||!grantedScopes.has('player'))return;playerStatusLoading=true;try{const r=await fetch('/status?token='+encodeURIComponent(token),{cache:'no-store'});if(!r.ok)throw new Error('Bağlantı yok');const s=await r.json();const kind={live:'Canlı TV',movie:'Film',series:'Dizi',episode:'Bölüm',radio:'Radyo'}[s.kind]||s.kind||'Player';document.getElementById('nowPlaying').textContent=(s.title?(kind+' · '+s.title+(s.program?'\\n'+s.program:'')+' · '+(s.playing?'Oynatılıyor':'Duraklatıldı')):'TV’de aktif içerik bilgisi yok.')+(s.focusedElement?'\\nOdak: '+s.focusedElement:'');}catch(e){document.getElementById('nowPlaying').textContent='Player bilgisi alınamadı.';}finally{playerStatusLoading=false;}}
        setInterval(()=>{if(paired&&!document.hidden)refreshPlayerStatus();},3000);
        document.addEventListener('visibilitychange',()=>{if(!document.hidden){checkPairing();if(paired){if(grantedScopes.has('screen')&&document.getElementById('screenPanel').classList.contains('active'))refreshScreen();if(grantedScopes.has('content')&&document.getElementById('contentPanel').classList.contains('active'))refreshContent();if(grantedScopes.has('player'))refreshPlayerStatus();}}});
        document.getElementById('disconnect').addEventListener('click',async()=>{const out=document.getElementById('connectionStatus');try{await post('/disconnect',{});out.textContent='Bağlantı sonlandırıldı.';document.querySelectorAll('button').forEach(b=>b.disabled=true);document.getElementById('connection').textContent='Kesildi';}catch(e){out.textContent=e.message||'Bağlantı sonlandırılamadı.';}});
        </script></body></html>
    """.trimIndent()

    private const val SCOPE_REMOTE = "remote"
    private const val SCOPE_SCREEN = "screen"
    private const val SCOPE_APPS = "apps"
    private const val SCOPE_PLAYER = "player"
    private const val SCOPE_CONTENT = "content"
    private const val SCOPE_MEDIA = "media"
    private val ALL_SCOPES = setOf(SCOPE_REMOTE, SCOPE_SCREEN, SCOPE_APPS, SCOPE_PLAYER, SCOPE_CONTENT, SCOPE_MEDIA)
    private val APP_ACTIONS = setOf("apps", "recent", "open_hayapps", "open_haygame")
    private val PLAYER_ACTIONS = setOf("epg", "pip", "sources", "tools", "library", "settings", "search", "mute", "play_pause", "prev", "next", "channel_prev", "channel_next", "item_prev", "item_next", "seek_back", "seek_forward", "aspect", "subtitle_toggle", "audio_track", "sleep_timer", "speed", "quality", "lock_controls", "info", "favorite_toggle", "stop", "page_next", "page_prev")
    private val NATIVE_GAMEPAD_ACTIONS = setOf("gamepad_a", "gamepad_b", "gamepad_x", "gamepad_y", "gamepad_l1", "gamepad_r1", "gamepad_l2", "gamepad_r2", "gamepad_l3", "gamepad_r3", "gamepad_start", "gamepad_select", "gamepad_up", "gamepad_down", "gamepad_left", "gamepad_right")
    private val ALLOWED_ACTIONS = setOf("open_haybook", "book_read", "book_pause", "book_scroll_up", "book_scroll_down", "book_a", "book_b", "book_c", "book_d", "book_e", "book_next", "book_previous", "book_library", "up", "down", "left", "right", "ok", "back", "menu", "home", "device_home", "apps", "recent", "quick_settings", "power", "epg", "pip", "sources", "tools", "library", "settings", "search", "a", "b", "x", "y", "start", "select", "vol_up", "vol_down", "play_pause", "prev", "next", "channel_prev", "channel_next", "item_prev", "item_next", "seek_back", "seek_forward", "mute", "aspect", "subtitle_toggle", "audio_track", "sleep_timer", "speed", "quality", "lock_controls", "open_haytv", "open_hayapps", "open_haygame", "open_hayfeed", "color_red", "color_green", "color_yellow", "color_blue", "exit", "info", "favorite_toggle", "stop", "page_next", "page_prev")
}
