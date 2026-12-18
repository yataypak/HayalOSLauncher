package com.hayalos.launcher

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.security.SecureRandom
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Persistent, authenticated TV-side connection to the HayCast Cloudflare relay.
 * The TV secret is generated locally and stored encrypted by Android Keystore.
 */
internal object HayCastRelayClient {
    private const val WORKER_ORIGIN = "https://haycast-relay.hayalos-relay.workers.dev"
    private const val PREFS = "haycast_relay_identity"
    private val jsonType = "application/json; charset=utf-8".toMediaType()
    @Volatile private var http: OkHttpClient? = null
    @Volatile private var socket: WebSocket? = null
    @Volatile private var deviceId: String = ""
    @Volatile private var deviceSecret: String = ""
    @Volatile private var connected: Boolean = false
    @Volatile private var statusText: String = "İnternet rölesi başlatılmadı."
    @Volatile private var pairingUrl: String = ""
    @Volatile private var pairRequestHandler: ((String, String) -> Unit)? = null
    @Volatile private var rpcHandler: ((String, String, String, String, JSONObject, String) -> Unit)? = null

    @Synchronized
    fun start(
        context: Context,
        onPairRequest: (String, String) -> Unit,
        onRpc: (String, String, String, String, JSONObject, String) -> Unit
    ): String {
        stop()
        pairRequestHandler = onPairRequest
        rpcHandler = onRpc
        val identity = loadOrCreateIdentity(context.applicationContext)
        deviceId = identity.first
        deviceSecret = identity.second
        val client = OkHttpClient.Builder()
            .pingInterval(25, TimeUnit.SECONDS)
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .build()
        http = client
        val code = randomHex(24)
        val ready = CountDownLatch(1)
        var failure: String? = null
        val request = Request.Builder()
            .url("$WORKER_ORIGIN/v1/$deviceId/?role=tv")
            .header("Authorization", "Bearer $deviceSecret")
            .build()
        socket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                if (socket !== webSocket) {
                    webSocket.close(1000, "Superseded relay connection")
                    return
                }
                connected = true
                statusText = "Cloudflare TV bağlantısı kuruldu; eşleştirme kodu hazırlanıyor."
                try {
                    postJson("/pair/open", JSONObject().put("code", code))
                    pairingUrl = "$WORKER_ORIGIN/v1/$deviceId/?pairCode=$code"
                    statusText = "HTTPS rölesi hazır. Telefon ve tabletler ayrı ayrı eşleştirilebilir."
                } catch (error: Exception) {
                    failure = error.message ?: "Eşleştirme kodu açılamadı."
                    statusText = failure.orEmpty()
                    webSocket.close(1011, "Pair setup failed")
                    connected = false
                } finally {
                    ready.countDown()
                }
            }
            override fun onMessage(webSocket: WebSocket, text: String) {
                if (socket !== webSocket) return
                handleMessage(text)
            }
            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (socket !== webSocket) return
                connected = false
                pairingUrl = ""
                statusText = response?.let { "Cloudflare bağlantı hatası: HTTP ${it.code}" } ?: (t.message ?: "Cloudflare bağlantısı kesildi.")
                if (ready.count > 0) {
                    failure = statusText
                    ready.countDown()
                }
            }
            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (socket !== webSocket) return
                connected = false
                pairingUrl = ""
                statusText = "Cloudflare bağlantısı kapandı: $reason"
            }
        })
        if (!ready.await(15, TimeUnit.SECONDS)) {
            stop()
            throw IOException("Cloudflare rölesine 15 saniyede bağlanılamadı.")
        }
        if (!failure.isNullOrBlank() || !connected || pairingUrl.isBlank()) {
            val message = failure ?: statusText
            stop()
            throw IOException(message)
        }
        return pairingUrl
    }

    @Synchronized
    fun stop() {
        connected = false
        pairingUrl = ""
        socket?.close(1000, "TV relay stopped")
        socket = null
        http?.dispatcher?.executorService?.shutdown()
        http = null
        statusText = "İnternet rölesi kapalı."
        pairRequestHandler = null
        rpcHandler = null
    }

    fun isConnected(): Boolean = connected
    fun status(): String = statusText
    fun currentPairingUrl(): String = pairingUrl

    fun approvePairing(requestId: String, scopes: Set<String>): String? = runCatching {
        val response = postJson("/pair/approve", JSONObject()
            .put("requestId", requestId)
            .put("scopes", org.json.JSONArray().apply { scopes.forEach { put(it) } }))
        response.optString("deviceId").takeIf { it.matches(Regex("[a-f0-9]{64}")) }
    }.getOrNull()

    fun rejectPairing(requestId: String) {
        runCatching { postJson("/pair/reject", JSONObject().put("requestId", requestId)) }
    }

    fun revokeDevice(tokenHash: String) {
        if (!tokenHash.matches(Regex("[a-f0-9]{64}"))) return
        runCatching { postJson("/phone/revoke", JSONObject().put("tokenHash", tokenHash)) }
    }

    fun updateDeviceScopes(tokenHash: String, scopes: Set<String>): Boolean = runCatching {
        if (!tokenHash.matches(Regex("[a-f0-9]{64}")) || scopes.isEmpty()) throw IOException("Cihaz veya izin bilgisi geçersiz.")
        val response = postJson("/phone/scopes", JSONObject()
            .put("tokenHash", tokenHash)
            .put("scopes", org.json.JSONArray().apply { scopes.forEach { put(it) } }))
        response.optBoolean("ok")
    }.getOrDefault(false)

    fun getIceServers(): JSONArray = runCatching {
        val client = http ?: throw IOException("Cloudflare istemcisi hazır değil.")
        val request = Request.Builder()
            .url("$WORKER_ORIGIN/v1/$deviceId/ice-config")
            .header("Authorization", "Bearer $deviceSecret")
            .get()
            .build()
        val call = client.newCall(request)
        call.timeout().timeout(5, TimeUnit.SECONDS)
        call.execute().use { response ->
            if (!response.isSuccessful) throw IOException("ICE yapılandırması alınamadı: HTTP " + response.code)
            JSONObject(response.body?.string().orEmpty()).optJSONArray("iceServers") ?: JSONArray()
        }
    }.getOrElse { JSONArray() }

    fun listDevices(): JSONArray = runCatching {
        val client = http ?: throw IOException("Cloudflare istemcisi hazır değil.")
        val request = Request.Builder()
            .url("$WORKER_ORIGIN/v1/$deviceId/devices")
            .header("Authorization", "Bearer $deviceSecret")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("Eşleştirilmiş cihaz listesi alınamadı: HTTP " + response.code)
            JSONObject(response.body?.string().orEmpty()).optJSONArray("devices") ?: JSONArray()
        }
    }.getOrElse { JSONArray() }

    fun sendRpcResponse(payload: JSONObject): Boolean = socket?.send(payload.toString()) == true

    fun sendWebRtcSignal(phoneHash: String, kind: String, signal: JSONObject): Boolean {
        if (!phoneHash.matches(Regex("[a-f0-9]{64}")) || kind !in setOf("offer", "answer", "ice")) return false
        if (signal.toString().length > 240000) return false
        val payload = JSONObject()
            .put("type", "webrtc_signal")
            .put("phoneHash", phoneHash)
            .put("kind", kind)
            .put("signal", signal)
        return socket?.send(payload.toString()) == true
    }

    fun queuedBytes(): Long = socket?.queueSize() ?: 0L

    private fun handleMessage(raw: String) {
        val message = runCatching { JSONObject(raw) }.getOrNull() ?: return
        when (message.optString("type")) {
            "pair_request" -> {
                val requestId = message.optString("requestId")
                if (requestId.isNotBlank()) {
                    pairRequestHandler?.invoke(requestId, message.optString("deviceName", "Telefon / tablet"))
                }
            }
            "webrtc_signal" -> HayTvPhoneRemote.publishRelaySignal(message)
            "rpc" -> {
                val id = message.optString("id")
                val method = message.optString("method", "GET")
                val path = message.optString("path")
                val headers = message.optJSONObject("headers") ?: JSONObject()
                val body = message.optString("body")
                if (id.isNotBlank() && path.startsWith("/") && !path.startsWith("//")) {
                    val handler = rpcHandler
                    if (handler != null) Thread({ handler.invoke(id, message.optString("deviceId"), method, path, headers, body) }, "HayCast-Relay-RPC-${id.take(8)}").start()
                }
            }
        }
    }

    private fun postJson(path: String, body: JSONObject): JSONObject {
        val client = http ?: throw IOException("Cloudflare istemcisi hazır değil.")
        val request = Request.Builder()
            .url("$WORKER_ORIGIN/v1/$deviceId$path")
            .header("Authorization", "Bearer $deviceSecret")
            .post(body.toString().toRequestBody(jsonType))
            .build()
        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IOException("Cloudflare HTTP ${response.code}: ${raw.take(180)}")
            return JSONObject(raw)
        }
    }

    private fun loadOrCreateIdentity(context: Context): Pair<String, String> {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        val prefs = EncryptedSharedPreferences.create(
            context,
            PREFS,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
        var id = prefs.getString("device_id", null)
        var secret = prefs.getString("device_secret", null)
        if (id.isNullOrBlank() || secret.isNullOrBlank()) {
            id = randomHex(16)
            secret = randomHex(32)
            prefs.edit().putString("device_id", id).putString("device_secret", secret).apply()
        }
        return id!! to secret!!
    }

    private fun randomHex(size: Int): String {
        val bytes = ByteArray(size).also { SecureRandom().nextBytes(it) }
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
