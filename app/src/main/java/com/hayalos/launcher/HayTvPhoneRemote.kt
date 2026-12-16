package com.hayalos.launcher

import android.graphics.Bitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import fi.iki.elonen.NanoHTTPD
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.json.JSONObject
import java.net.Inet4Address
import java.net.NetworkInterface
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Collections

/**
 * Short-lived, token-protected phone remote on the local network.
 * The server is started only after the user explicitly opens the pairing dialog.
 */
internal object HayTvPhoneRemote {
    private val mutableCommands = MutableSharedFlow<String>(extraBufferCapacity = 32)
    val commands = mutableCommands.asSharedFlow()
    private val mutableCastRequests = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val castRequests = mutableCastRequests.asSharedFlow()

    @Volatile private var server: NanoHTTPD? = null
    @Volatile private var accessToken: String = ""
    @Volatile private var sessionExpiresAt: Long = 0L
    @Volatile private var lastCommandAt: Long = 0L
    private const val SESSION_TTL_MS = 10 * 60 * 1000L

    @Synchronized
    fun start(): Pair<String, String> {
        stop()
        val bytes = ByteArray(24).also { SecureRandom().nextBytes(it) }
        accessToken = bytes.joinToString("") { "%02x".format(it) }
        val token = accessToken
        sessionExpiresAt = System.currentTimeMillis() + SESSION_TTL_MS
        val instance = object : NanoHTTPD("0.0.0.0", 0) {
            override fun serve(session: IHTTPSession): Response {
                val path = session.uri ?: "/"
                return when {
                    path == "/" -> {
                        if (!isExpectedHost(session) || !isAuthorized(session)) {
                            newFixedLengthResponse(Response.Status.GONE, "text/plain; charset=utf-8", "Eşleştirme kodunun süresi doldu. TV ekranından yeni QR kod oluşturun.")
                        } else {
                            val html = remotePage(token)
                            newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", html)
                        }
                    }
                    path == "/cast" && session.method == Method.POST -> {
                        if (!isExpectedHost(session) || !isSameOrigin(session) || !isAuthorized(session)) {
                            newFixedLengthResponse(Response.Status.FORBIDDEN, "application/json", "{\"ok\":false,\"error\":\"Eşleştirme doğrulanamadı.\"}")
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
                    path == "/command" && session.method == Method.POST -> {
                        if (!isExpectedHost(session) || !isSameOrigin(session) || !isAuthorized(session)) {
                            newFixedLengthResponse(Response.Status.FORBIDDEN, "application/json", "{\"ok\":false}")
                        } else {
                            try {
                                val files = HashMap<String, String>()
                                session.parseBody(files)
                                val body = files["postData"].orEmpty()
                                val action = JSONObject(body).optString("action")
                                if (action !in ALLOWED_ACTIONS) {
                                    newFixedLengthResponse(Response.Status.BAD_REQUEST, "application/json", "{\"ok\":false}")
                                } else if (!allowCommand()) {
                                    newFixedLengthResponse(Response.Status.TOO_MANY_REQUESTS, "application/json", "{\"ok\":false,\"error\":\"Çok hızlı komut gönderildi.\"}")
                                } else {
                                    mutableCommands.tryEmit(action)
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
        val ip = localIpv4Address() ?: run {
            stop()
            error("TV cihazının yerel ağ IPv4 adresi bulunamadı.")
        }
        return "http://$ip:${instance.listeningPort}/?token=$token" to token
    }

    @Synchronized
    fun stop() {
        runCatching { server?.stop() }
        server = null
        accessToken = ""
        sessionExpiresAt = 0L
        lastCommandAt = 0L
    }

    private fun isExpectedHost(session: NanoHTTPD.IHTTPSession): Boolean {
        val port = server?.listeningPort ?: return false
        val expected = "${localIpv4Address()}:$port"
        return session.headers["host"]?.equals(expected, ignoreCase = true) == true
    }

    private fun isSameOrigin(session: NanoHTTPD.IHTTPSession): Boolean {
        val host = session.headers["host"] ?: return false
        val origin = session.headers["origin"] ?: return false
        return origin.trimEnd('/').equals("http://$host", ignoreCase = true)
    }

    @Synchronized
    private fun allowCommand(): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastCommandAt < 55L) return false
        lastCommandAt = now
        return true
    }

    private fun isAuthorized(session: NanoHTTPD.IHTTPSession): Boolean {
        val expected = accessToken
        val supplied = session.parameters["token"]?.firstOrNull().orEmpty()
        if (expected.isBlank() || System.currentTimeMillis() > sessionExpiresAt || supplied.isBlank()) return false
        return MessageDigest.isEqual(
            supplied.toByteArray(Charsets.UTF_8),
            expected.toByteArray(Charsets.UTF_8)
        )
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

    private fun localIpv4Address(): String? = runCatching {
        Collections.list(NetworkInterface.getNetworkInterfaces())
            .asSequence()
            .filter { it.isUp && !it.isLoopback }
            .flatMap { Collections.list(it.inetAddresses).asSequence() }
            .filterIsInstance<Inet4Address>()
            .firstOrNull { !it.isLoopbackAddress && it.isSiteLocalAddress }
            ?.hostAddress
    }.getOrNull()

    private fun remotePage(token: String): String = """
        <!doctype html><html lang="tr"><head><meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no">
        <meta name="theme-color" content="#11131e"><title>HayCast · Bağlantı Merkezi</title>
        <style>
        *{box-sizing:border-box}body{margin:0;background:#090b13;color:#fff;font:16px system-ui;display:grid;place-items:center;min-height:100vh}
        main{width:min(94vw,430px);padding:22px;background:#171a28;border:1px solid #38334c;border-radius:24px;text-align:center}
        h2{margin:0 0 6px;color:#c6a7ff}p{color:#aeb4c7;font-size:13px}
        .pad{display:grid;grid-template-columns:repeat(3,1fr);gap:12px;margin:24px auto;max-width:290px}
        button{border:0;border-radius:16px;background:#29243b;color:white;font-size:22px;min-height:64px;touch-action:manipulation}
        button:active{background:#754ac5;transform:scale(.97)}.wide{font-size:15px;min-height:54px}
        .status{font-size:12px;min-height:20px}.cast{margin:18px 0;padding:16px;text-align:left;background:#211d32;border:1px solid #59417b;border-radius:18px}.cast h3{margin:0;color:#c6a7ff;font-size:17px}.cast input{width:100%;min-height:50px;margin:10px 0;padding:12px;border:1px solid #65558a;border-radius:12px;background:#0d1020;color:white;font-size:15px}.cast button{width:100%;background:#7045b8;font-size:15px}
        </style></head><body><main><h2>HayCast · Bağlantı Merkezi</h2><p>Telefon ve TV aynı Wi-Fi ağında olmalı. Güvenlik için bu bağlantı 10 dakika geçerlidir.</p>
        <section class="cast"><h3>HayCast · Player’a yansıt</h3><p>Video sayfasının bağlantısını yapıştır. HayTv Player kaynağı analiz etmeyi denesin.</p><form id="castForm"><input id="castUrl" type="url" inputmode="url" autocomplete="url" placeholder="https://site.com/video" required><button class="wide" type="submit">Player’a gönder</button></form><div id="castStatus" class="status"></div></section>
        <div class="pad">
        <button disabled></button><button data-a="up">▲</button><button disabled></button>
        <button data-a="left">◀</button><button data-a="ok">OK</button><button data-a="right">▶</button>
        <button data-a="back" class="wide">Geri</button><button data-a="down">▼</button><button data-a="menu" class="wide">Menü</button>
        <div class="pad">
        <button data-a="y">Y</button><button data-a="x">X</button><button data-a="b">B</button>
        <button data-a="a">A</button><button data-a="select" class="wide">SELECT</button><button data-a="start" class="wide">START</button>
        </div><div class="pad">
        <button data-a="vol_down" class="wide">Ses −</button><button data-a="play_pause" class="wide">Oynat / Duraklat</button><button data-a="vol_up" class="wide">Ses +</button>
        </div><div class="pad">
        <button data-a="prev" class="wide">Önceki</button><button data-a="seek_back" class="wide">−30 sn</button><button data-a="seek_forward" class="wide">+30 sn</button>
        <button data-a="next" class="wide">Sonraki</button><button data-a="mute" class="wide">Sessiz</button><button data-a="aspect" class="wide">Görüntü</button>
        </div><div id="status" class="status">Bağlantı hazır</div></main>
        <script>
        const token=new URLSearchParams(location.search).get('token')||'';
        async function send(action){try{const r=await fetch('/command?token='+encodeURIComponent(token),{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({action})});document.getElementById('status').textContent=r.ok?'Komut gönderildi':'Bağlantı reddedildi';}catch(e){document.getElementById('status').textContent='TV bağlantısı kesildi';}}
        document.querySelectorAll('button[data-a]').forEach(b=>{b.addEventListener('click',()=>send(b.dataset.a));b.addEventListener('touchstart',e=>e.preventDefault(),{passive:false});});
        document.getElementById('castForm').addEventListener('submit',async e=>{e.preventDefault();const url=document.getElementById('castUrl').value.trim();const status=document.getElementById('castStatus');status.textContent='Bağlantı TV’ye gönderiliyor…';try{const r=await fetch('/cast?token='+encodeURIComponent(token),{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({url})});const data=await r.json();status.textContent=data.message||data.error||(r.ok?'Gönderildi':'Gönderilemedi');if(r.ok)document.getElementById('castUrl').value='';}catch(err){status.textContent='TV bağlantısı kesildi. Aynı Wi-Fi ağında olduğunuzu kontrol edin.';}});
        </script></body></html>
    """.trimIndent()

    private val ALLOWED_ACTIONS = setOf("up", "down", "left", "right", "ok", "back", "menu", "a", "b", "x", "y", "start", "select", "vol_up", "vol_down", "play_pause", "prev", "next", "seek_back", "seek_forward", "mute", "aspect")
}
