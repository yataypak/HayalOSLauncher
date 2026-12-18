package com.hayalos.launcher

import android.content.Context
import fi.iki.elonen.NanoHTTPD
import org.json.JSONArray
import org.json.JSONObject
import java.net.Inet4Address
import java.net.NetworkInterface
import java.security.SecureRandom

/**
 * Local-network companion editor for Blank Studio.
 * The editor is only exposed after the user explicitly starts pairing.
 */
internal object BlankCanvasRemoteServer {
    private const val PREFS = "hayalos_blank_canvas_v1"
    private const val REMOTE_PREFS = "hayalos_blank_canvas_pairing"
    private const val PORT = 8765
    @Volatile private var server: NanoHTTPD? = null
    @Volatile private var activeToken: String = ""

    @Synchronized
    fun start(context: Context): String {
        if (server?.isAlive == true) {
            val ip = localIpv4() ?: return ""
            return "http://$ip:$PORT/?key=$activeToken"
        }
        val ip = localIpv4() ?: return ""
        val prefs = context.getSharedPreferences(REMOTE_PREFS, Context.MODE_PRIVATE)
        val token = prefs.getString("token", null) ?: ByteArray(24).also {
            SecureRandom().nextBytes(it)
        }.joinToString("") { byte -> "%02x".format(byte) }.also {
            prefs.edit().putString("token", it).apply()
        }
        activeToken = token
        val appContext = context.applicationContext
        val instance = object : NanoHTTPD(PORT) {
            override fun serve(session: IHTTPSession): Response {
                val supplied = session.parameters["key"]?.firstOrNull()
                    ?: session.headers["x-hayalos-key"].orEmpty()
                if (supplied != activeToken || activeToken.isBlank()) {
                    return NanoHTTPD.newFixedLengthResponse(NanoHTTPD.Response.Status.UNAUTHORIZED, "text/plain", "Eşleştirme kodu geçersiz.")
                }
                return try {
                    when {
                        session.method == Method.GET && session.uri == "/" ->
                            newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", editorPage())
                        session.method == Method.GET && session.uri == "/remote" ->
                            newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", remoteMappingPage())
                        session.method == Method.GET && session.uri == "/remote-map" ->
                            newFixedLengthResponse(Response.Status.OK, "application/json; charset=utf-8", readRemoteMappings(appContext).toString())
                        session.method == Method.POST && session.uri == "/remote-map" ->
                            saveRemoteMapping(session, appContext)
                        session.method == Method.GET && session.uri == "/state" ->
                            newFixedLengthResponse(Response.Status.OK, "application/json; charset=utf-8", readState(appContext).toString())
                        session.method == Method.GET && session.uri == "/apps" ->
                            newFixedLengthResponse(Response.Status.OK, "application/json; charset=utf-8", installedApps(appContext).toString())
                        session.method == Method.POST && session.uri == "/upload" -> uploadMedia(session, appContext)
                        session.method == Method.GET && session.uri == "/media" -> serveMedia(session, appContext)
                        session.method == Method.POST && session.uri == "/file-upload" -> uploadDocument(session, appContext)
                        session.method == Method.GET && session.uri == "/files" -> listTransferredFiles(appContext)
                        session.method == Method.GET && session.uri == "/file" -> serveTransferredFile(session, appContext)
                        session.method == Method.POST && session.uri == "/state" -> {
                            val files = HashMap<String, String>()
                            session.parseBody(files)
                            val raw = files["postData"].orEmpty()
                            if (raw.length > 512_000) {
                                newFixedLengthResponse(Response.Status.BAD_REQUEST, "text/plain", "İçerik çok büyük.")
                            } else {
                                val saved = writeState(appContext, JSONObject(raw))
                                newFixedLengthResponse(Response.Status.OK, "application/json; charset=utf-8", saved.toString())
                            }
                        }
                        else -> newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "Bulunamadı.")
                    }
                } catch (_: Exception) {
                    newFixedLengthResponse(Response.Status.BAD_REQUEST, "text/plain", "İstek işlenemedi.")
                }
            }
        }
        return try {
            instance.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false)
            server = instance
            "http://$ip:$PORT/?key=$token"
        } catch (_: Exception) {
            activeToken = ""
            ""
        }
    }

    @Synchronized
    fun stop() {
        server?.stop()
        server = null
        activeToken = ""
    }

    fun revision(context: Context): Long =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong("remote_revision", 0L)

    private fun localIpv4(): String? {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val addresses = interfaces.nextElement().inetAddresses
                while (addresses.hasMoreElements()) {
                    val address = addresses.nextElement()
                    if (address is Inet4Address && !address.isLoopbackAddress && address.isSiteLocalAddress) {
                        return address.hostAddress
                    }
                }
            }
            null
        } catch (_: Exception) { null }
    }

    private fun uploadMedia(session: NanoHTTPD.IHTTPSession, context: Context): NanoHTTPD.Response {
        val contentType = session.headers["content-type"].orEmpty().lowercase()
        if (!contentType.startsWith("multipart/form-data")) {
            return NanoHTTPD.newFixedLengthResponse(NanoHTTPD.Response.Status.BAD_REQUEST, "text/plain", "Dosya biçimi desteklenmiyor.")
        }
        val files = HashMap<String, String>()
        session.parseBody(files)
        val temp = files["media"] ?: return NanoHTTPD.newFixedLengthResponse(NanoHTTPD.Response.Status.BAD_REQUEST, "text/plain", "Dosya bulunamadı.")
        val source = java.io.File(temp)
        if (!source.isFile || source.length() !in 1..(20L * 1024L * 1024L)) {
            return NanoHTTPD.newFixedLengthResponse(NanoHTTPD.Response.Status.BAD_REQUEST, "text/plain", "Dosya 20 MB sınırını aşamaz.")
        }
        val mime = session.parms["media_type"].orEmpty().lowercase()
        if (!(mime.startsWith("image/") || mime.startsWith("video/"))) {
            return NanoHTTPD.newFixedLengthResponse(NanoHTTPD.Response.Status.BAD_REQUEST, "text/plain", "Yalnızca görsel ve video yüklenebilir.")
        }
        val extension = when (mime) {
            "image/png" -> "png"; "image/jpeg" -> "jpg"; "image/webp" -> "webp"; "image/gif" -> "gif"
            "video/mp4" -> "mp4"; "video/webm" -> "webm"; "video/quicktime" -> "mov"
            else -> return NanoHTTPD.newFixedLengthResponse(NanoHTTPD.Response.Status.BAD_REQUEST, "text/plain", "Dosya türü desteklenmiyor.")
        }
        val directory = java.io.File(context.filesDir, "blank-studio").apply { mkdirs() }
        val name = "media-" + System.currentTimeMillis() + "." + extension
        val destination = java.io.File(directory, name)
        source.copyTo(destination, overwrite = true)
        val uri = android.net.Uri.fromFile(destination).toString()
        return NanoHTTPD.newFixedLengthResponse(NanoHTTPD.Response.Status.OK, "application/json; charset=utf-8",
            JSONObject().put("uri", uri).put("name", name).toString())
    }

    private fun serveMedia(session: NanoHTTPD.IHTTPSession, context: Context): NanoHTTPD.Response {
        val name = session.parameters["name"]?.firstOrNull().orEmpty()
        if (!name.matches(Regex("media-[0-9]+\\.(png|jpg|webp|gif|mp4|webm|mov)"))) {
            return NanoHTTPD.newFixedLengthResponse(NanoHTTPD.Response.Status.BAD_REQUEST, "text/plain", "Dosya adı geçersiz.")
        }
        val file = java.io.File(java.io.File(context.filesDir, "blank-studio"), name)
        if (!file.isFile) return NanoHTTPD.newFixedLengthResponse(NanoHTTPD.Response.Status.NOT_FOUND, "text/plain", "Dosya bulunamadı.")
        val mime = when (file.extension) {
            "png" -> "image/png"; "jpg" -> "image/jpeg"; "webp" -> "image/webp"; "gif" -> "image/gif"
            "mp4" -> "video/mp4"; "webm" -> "video/webm"; else -> "video/quicktime"
        }
        return NanoHTTPD.newFixedLengthResponse(NanoHTTPD.Response.Status.OK, mime, java.io.FileInputStream(file), file.length())
    }

    private fun uploadDocument(session: NanoHTTPD.IHTTPSession, context: Context): NanoHTTPD.Response {
        val contentType = session.headers["content-type"].orEmpty().lowercase()
        if (!contentType.startsWith("multipart/form-data")) {
            return NanoHTTPD.newFixedLengthResponse(NanoHTTPD.Response.Status.BAD_REQUEST, "text/plain", "Dosya biçimi desteklenmiyor.")
        }
        val files = HashMap<String, String>()
        session.parseBody(files)
        val temp = files["file"] ?: return NanoHTTPD.newFixedLengthResponse(NanoHTTPD.Response.Status.BAD_REQUEST, "text/plain", "Dosya bulunamadı.")
        val source = java.io.File(temp)
        if (!source.isFile || source.length() !in 1..(50L * 1024L * 1024L)) {
            return NanoHTTPD.newFixedLengthResponse(NanoHTTPD.Response.Status.BAD_REQUEST, "text/plain", "Dosya 50 MB sınırını aşamaz.")
        }
        val mime = session.parms["file_type"].orEmpty().lowercase()
        val extension = when (mime) {
            "application/pdf" -> "pdf"
            "text/plain" -> "txt"
            "text/csv" -> "csv"
            "application/json" -> "json"
            "application/zip", "application/x-zip-compressed" -> "zip"
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> "docx"
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" -> "xlsx"
            "application/vnd.openxmlformats-officedocument.presentationml.presentation" -> "pptx"
            "audio/mpeg" -> "mp3"
            "audio/mp4", "audio/x-m4a" -> "m4a"
            "video/mp4" -> "mp4"
            "image/png" -> "png"
            "image/jpeg" -> "jpg"
            "image/webp" -> "webp"
            else -> return NanoHTTPD.newFixedLengthResponse(NanoHTTPD.Response.Status.BAD_REQUEST, "text/plain", "Bu dosya türü desteklenmiyor.")
        }
        val directory = java.io.File(context.filesDir, "phone-transfer").apply { mkdirs() }
        val suffix = java.util.UUID.randomUUID().toString().replace("-", "").take(8)
        val name = "transfer-${System.currentTimeMillis()}-$suffix.$extension"
        val destination = java.io.File(directory, name)
        source.copyTo(destination, overwrite = true)
        return NanoHTTPD.newFixedLengthResponse(NanoHTTPD.Response.Status.OK, "application/json; charset=utf-8",
            JSONObject().put("name", name).put("size", destination.length()).toString())
    }

    private fun listTransferredFiles(context: Context): NanoHTTPD.Response {
        val directory = java.io.File(context.filesDir, "phone-transfer")
        val files = JSONArray()
        directory.listFiles()?.filter { it.isFile && it.name.matches(Regex("transfer-[0-9]+-[a-f0-9]{8}\\.(pdf|txt|csv|json|zip|docx|xlsx|pptx|mp3|m4a|mp4|png|jpg|webp)")) }
            ?.sortedByDescending { it.lastModified() }?.take(100)?.forEach { file ->
                files.put(JSONObject().put("name", file.name).put("size", file.length()))
            }
        return NanoHTTPD.newFixedLengthResponse(NanoHTTPD.Response.Status.OK, "application/json; charset=utf-8", files.toString())
    }

    private fun serveTransferredFile(session: NanoHTTPD.IHTTPSession, context: Context): NanoHTTPD.Response {
        val name = session.parameters["name"]?.firstOrNull().orEmpty()
        if (!name.matches(Regex("transfer-[0-9]+-[a-f0-9]{8}\\.(pdf|txt|csv|json|zip|docx|xlsx|pptx|mp3|m4a|mp4|png|jpg|webp)"))) {
            return NanoHTTPD.newFixedLengthResponse(NanoHTTPD.Response.Status.BAD_REQUEST, "text/plain", "Dosya adı geçersiz.")
        }
        val directory = java.io.File(context.filesDir, "phone-transfer")
        val file = java.io.File(directory, name)
        if (!file.isFile || file.canonicalFile.parentFile != directory.canonicalFile) {
            return NanoHTTPD.newFixedLengthResponse(NanoHTTPD.Response.Status.NOT_FOUND, "text/plain", "Dosya bulunamadı.")
        }
        val mime = when (file.extension) {
            "pdf" -> "application/pdf"; "txt" -> "text/plain"; "csv" -> "text/csv"; "json" -> "application/json"
            "zip" -> "application/zip"; "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            "mp3" -> "audio/mpeg"; "m4a" -> "audio/mp4"; "mp4" -> "video/mp4"
            "png" -> "image/png"; "jpg" -> "image/jpeg"; else -> "image/webp"
        }
        return NanoHTTPD.newFixedLengthResponse(NanoHTTPD.Response.Status.OK, mime, java.io.FileInputStream(file), file.length()).apply {
            addHeader("Content-Disposition", "attachment; filename=\"$name\"")
        }
    }

    private fun installedApps(context: Context): JSONArray {
        val result = JSONArray()
        val manager = context.packageManager
        val intents = listOf(
            android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_LAUNCHER),
            android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory("android.intent.category.LEANBACK_LAUNCHER")
        )
        val activities = intents.flatMap { intent ->
            if (android.os.Build.VERSION.SDK_INT >= 33) {
                manager.queryIntentActivities(intent, android.content.pm.PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                manager.queryIntentActivities(intent, 0)
            }
        }
        activities.distinctBy { it.activityInfo.packageName }.forEach { info ->
            val pkg = info.activityInfo.packageName
            if (pkg != context.packageName) {
                val label = runCatching { info.loadLabel(manager).toString() }.getOrDefault(pkg)
                result.put(JSONObject().put("label", label.take(100)).put("package", pkg))
            }
        }
        return result
    }

    private fun remoteKeyOptions(): List<Pair<Int, String>> = listOf(
        android.view.KeyEvent.KEYCODE_F1 to "F1",
        android.view.KeyEvent.KEYCODE_F2 to "Netflix / Canlı TV (F2)",
        android.view.KeyEvent.KEYCODE_F3 to "Prime Video / YouTube (F3)",
        android.view.KeyEvent.KEYCODE_F4 to "F4",
        android.view.KeyEvent.KEYCODE_GUIDE to "Guide",
        android.view.KeyEvent.KEYCODE_INFO to "Info",
        android.view.KeyEvent.KEYCODE_PROG_RED to "Kırmızı tuş",
        android.view.KeyEvent.KEYCODE_PROG_GREEN to "Yeşil tuş",
        android.view.KeyEvent.KEYCODE_PROG_YELLOW to "Sarı tuş",
        android.view.KeyEvent.KEYCODE_PROG_BLUE to "Mavi tuş",
        android.view.KeyEvent.KEYCODE_TV to "TV tuşu",
        android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE to "Oynat / Duraklat",
        android.view.KeyEvent.KEYCODE_CHANNEL_UP to "Kanal +",
        android.view.KeyEvent.KEYCODE_CHANNEL_DOWN to "Kanal −"
    )

    private fun readRemoteMappings(context: Context): JSONObject {
        val prefs = AdvancedPrefs(context)
        val keys = JSONArray()
        remoteKeyOptions().forEach { (code, label) ->
            keys.put(JSONObject()
                .put("code", code).put("label", label)
                .put("short", prefs.remoteAction(code, false))
                .put("long", prefs.remoteAction(code, true))
                .put("double", prefs.remoteDoubleAction(code))
                .put("triple", prefs.remoteTripleAction(code)))
        }
        val actions = JSONArray()
        listOf(
            "none" to "Atama yok", "apps" to "Uygulama Merkezi", "haytv" to "Canlı TV • HayTv",
            "recent" to "Son uygulamalar", "home" to "Ana ekran", "settings" to "Ayarlar",
            "search" to "Arama", "favorites" to "Favoriler", "widgets" to "Widget Studio"
        ).forEach { actions.put(JSONObject().put("id", it.first).put("label", it.second)) }
        val installed = installedApps(context)
        for (index in 0 until installed.length()) {
            val app = installed.optJSONObject(index) ?: continue
            val pkg = app.optString("package").take(200)
            if (pkg.isNotBlank()) actions.put(JSONObject()
                .put("id", "app:" + pkg)
                .put("label", "Uygulama: " + app.optString("label", pkg).take(80)))
        }
        return JSONObject().put("keys", keys).put("actions", actions)
    }

    private fun saveRemoteMapping(session: NanoHTTPD.IHTTPSession, context: Context): NanoHTTPD.Response {
        val files = HashMap<String, String>()
        session.parseBody(files)
        val raw = files["postData"].orEmpty()
        if (raw.length > 16_000) {
            return NanoHTTPD.newFixedLengthResponse(NanoHTTPD.Response.Status.BAD_REQUEST, "text/plain", "İstek çok büyük.")
        }
        val request = JSONObject(raw)
        val code = request.optInt("keyCode", -1)
        val type = request.optString("pressType", "short")
        val action = request.optString("action", "none")
        if (remoteKeyOptions().none { it.first == code } || type !in setOf("short", "long", "double", "triple")) {
            return NanoHTTPD.newFixedLengthResponse(NanoHTTPD.Response.Status.BAD_REQUEST, "text/plain", "Tuş veya basış türü desteklenmiyor.")
        }
        val validActions = setOf("none", "apps", "haytv", "recent", "home", "settings", "search", "favorites", "widgets")
        val validPackageAction = action.startsWith("app:") && installedApps(context).let { apps ->
            (0 until apps.length()).any { apps.optJSONObject(it)?.optString("package") == action.removePrefix("app:") }
        }
        if (action !in validActions && !validPackageAction) {
            return NanoHTTPD.newFixedLengthResponse(NanoHTTPD.Response.Status.BAD_REQUEST, "text/plain", "Komut tanınmıyor.")
        }
        val prefs = AdvancedPrefs(context)
        when (type) {
            "short" -> prefs.setRemoteAction(code, action, false)
            "long" -> prefs.setRemoteAction(code, action, true)
            "double" -> prefs.setRemoteDoubleAction(code, action)
            "triple" -> prefs.setRemoteTripleAction(code, action)
        }
        return NanoHTTPD.newFixedLengthResponse(NanoHTTPD.Response.Status.OK, "application/json; charset=utf-8",
            JSONObject().put("saved", true).put("keyCode", code).put("pressType", type).put("action", action).toString())
    }

    private fun remoteMappingPage() = """
<!doctype html><html lang="tr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<meta name="theme-color" content="#090e19"><title>HayalOS • Kumanda Eşleştirme</title>
<style>
*{box-sizing:border-box}body{margin:0;background:#090e19;color:#eef4ff;font:15px system-ui,sans-serif}header{padding:16px;background:#101a2a;border-bottom:1px solid #293a53;font-weight:800}main{max-width:680px;margin:auto;padding:16px}.card{background:#111c2c;border:1px solid #2a3b54;border-radius:16px;padding:16px;margin:12px 0}label{display:block;color:#b9c8db;font-size:13px;margin:12px 0 6px}select{width:100%;padding:13px;border-radius:10px;background:#0b1422;color:white;border:1px solid #3b506c;font-size:15px}button{width:100%;padding:14px;border:0;border-radius:11px;background:#7657ff;color:white;font-weight:750;font-size:15px;margin-top:14px}.muted{color:#9eb0c7;font-size:13px;line-height:1.5}.status{margin-top:12px;color:#7ee0b2;min-height:20px}.mapping{padding:10px 0;border-top:1px solid #293a53;font-size:13px;color:#dce8f7}.mapping b{color:#fff}.steps{display:grid;grid-template-columns:1fr;gap:8px}.step{background:#19283d;border-radius:10px;padding:11px;color:#c8d7ea;font-size:13px}
</style></head><body><header>HAYALOS • KUMANDA TUŞ EŞLEŞTİRME</header><main>
<div class="card"><h2 style="margin:0 0 8px">Kumandanı kendine göre ayarla</h2><p class="muted">TV ile telefon eşleşti. Buradan kumandanın tanınan tuşlarına uygulama veya launcher işlemi atayabilirsin. Değişiklikler TV'ye kaydedilir.</p>
<div class="steps"><div class="step">1. Eşlemek istediğin fiziksel tuşu seç.</div><div class="step">2. Kısa, uzun veya çift basış türünü seç.</div><div class="step">3. Açılacak uygulamayı ya da işlemi seçip Kaydet'e bas.</div></div>
<label for="key">Kumanda tuşu</label><select id="key"></select>
<label for="press">Basış şekli</label><select id="press"><option value="short">Bir kez bas</option><option value="long">Basılı tut</option><option value="double">İki kez bas</option><option value="triple">Üç kez bas</option></select>
<label for="action">Yapılacak işlem</label><select id="action"></select>
<button id="save">Eşlemeyi Kaydet</button><div class="status" id="status"></div></div>
<div class="card"><h3 style="margin-top:0">Mevcut eşlemeler</h3><div id="mappings" class="muted">Yükleniyor…</div></div>
<p class="muted">Not: Menü tuşu sabittir: bir kez basınca Uygulama Merkezi, iki kez basınca Son Uygulamalar açılır. Üretici yazılımı bazı özel tuşları HayalOS'a hiç göndermeyebilir; böyle bir tuş bu listede görünmez ve eşlenemez.</p>
</main><script>
const token=new URLSearchParams(location.search).get('key')||'';
const api='/remote-map?key='+encodeURIComponent(token);
let data=null;
const keySelect=document.getElementById('key'),pressSelect=document.getElementById('press'),actionSelect=document.getElementById('action'),status=document.getElementById('status');
async function load(){const response=await fetch(api);if(!response.ok)throw new Error('TV bağlantısı doğrulanamadı. QR kodu yeniden okut.');data=await response.json();keySelect.innerHTML='';data.keys.forEach(k=>{const o=document.createElement('option');o.value=k.code;o.textContent=k.label;keySelect.appendChild(o)});actionSelect.innerHTML='';data.actions.forEach(a=>{const o=document.createElement('option');o.value=a.id;o.textContent=a.label;actionSelect.appendChild(o)});render();sync()}
function selectedKey(){return data.keys.find(k=>k.code===Number(keySelect.value))}
function sync(){const k=selectedKey();if(k)actionSelect.value=k[pressSelect.value]||'none'}
function render(){const box=document.getElementById('mappings');box.innerHTML='';data.keys.forEach(k=>{const row=document.createElement('div');row.className='mapping';const label=document.createElement('b');label.textContent=k.label+' · ';row.appendChild(label);const value=document.createElement('span');value.textContent='Kısa: '+nameOf(k.short)+' | Uzun: '+nameOf(k.long)+' | Çift: '+nameOf(k.double);row.appendChild(value);box.appendChild(row)})}
function nameOf(id){const a=data.actions.find(x=>x.id===id);return a?a.label:id}
keySelect.addEventListener('change',sync);pressSelect.addEventListener('change',sync);
document.getElementById('save').addEventListener('click',async()=>{status.textContent='Kaydediliyor…';try{const r=await fetch(api,{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({keyCode:Number(keySelect.value),pressType:pressSelect.value,action:actionSelect.value})});if(!r.ok)throw new Error(await r.text());const k=selectedKey();k[pressSelect.value]=actionSelect.value;render();status.textContent='Kaydedildi. TV kumandanı şimdi deneyebilirsin.'}catch(e){status.textContent=e.message||'Kaydedilemedi.'}});
load().catch(e=>status.textContent=e.message);
</script></body></html>
    """.trimIndent()

    private fun readState(context: Context): JSONObject {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return JSONObject()
            .put("items", JSONArray(p.getString("items", "[]")))
            .put("background", p.getInt("background", 0xFF080D17.toInt()))
            .put("backgroundUri", p.getString("background_uri", "") ?: "")
            .put("bgX", p.getFloat("bg_x", 0f))
            .put("bgY", p.getFloat("bg_y", 0f))
            .put("bgW", p.getFloat("bg_w", 1f))
            .put("bgH", p.getFloat("bg_h", 1f))
            .put("revision", p.getLong("remote_revision", 0L))
    }

    private fun writeState(context: Context, state: JSONObject): JSONObject {
        val incoming = state.optJSONArray("items") ?: JSONArray()
        require(incoming.length() <= 80) { "Çok fazla bileşen." }
        val clean = JSONArray()
        val allowedTypes = setOf("text", "button", "link", "clock", "weather", "prayer", "calendar",
            "app", "shortcut", "icon", "menu", "shelf", "widget", "image", "video", "custom")
        for (index in 0 until incoming.length()) {
            val item = incoming.optJSONObject(index) ?: continue
            val type = item.optString("type", "text").takeIf { it in allowedTypes } ?: "text"
            val normalized = JSONObject()
                .put("id", item.optString("id").take(80).ifBlank { "remote-$index" })
                .put("type", type)
                .put("title", item.optString("title", "Bileşen").take(100))
                .put("action", item.optString("action").take(2048))
                .put("mediaUri", item.optString("mediaUri").take(2048))
                .put("x", item.optDouble("x", .4).coerceIn(0.0, .94))
                .put("y", item.optDouble("y", .38).coerceIn(0.0, .94))
                .put("w", item.optDouble("w", .22).coerceIn(.08, .8))
                .put("h", item.optDouble("h", .15).coerceIn(.06, .6))
                .put("color", item.optLong("color", 0xFF17243A))
                .put("textColor", item.optLong("textColor", 0xFFFFFFFF))
                .put("fontSize", item.optDouble("fontSize", 15.0).coerceIn(8.0, 48.0))
                .put("opacity", item.optDouble("opacity", .88).coerceIn(.15, 1.0))
                .put("corner", item.optDouble("corner", 14.0).coerceIn(0.0, 36.0))
                .put("frameColor", item.optLong("frameColor", 0x558CB9E8))
                .put("frameWidth", item.optDouble("frameWidth", 1.0).coerceIn(0.0, 6.0))
                .put("shadow", item.optDouble("shadow", 0.0).coerceIn(0.0, 24.0))
                .put("htmlCode", item.optString("htmlCode", "").take(24000))
                .put("cssCode", item.optString("cssCode", "").take(24000))
                .put("jsCode", item.optString("jsCode", "").take(24000))
                .put("cardTitles", JSONArray().apply {
                    val titles = item.optJSONArray("cardTitles")
                    if (titles != null) for (cardIndex in 0 until minOf(titles.length(), 8)) {
                        val title = titles.optString(cardIndex).trim().take(100)
                        if (title.isNotBlank()) put(title)
                    }
                    if (length() == 0) { put("Öne çıkan"); put("Yeni içerik"); put("Favoriler"); put("Keşfet") }
                })
            clean.put(normalized)
        }
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val revision = p.getLong("remote_revision", 0L) + 1L
        p.edit()
            .putString("items", clean.toString())
            .putInt("background", state.optInt("background", 0xFF080D17.toInt()))
            .putString("background_uri", state.optString("backgroundUri", "").take(2048))
            .putFloat("bg_x", state.optDouble("bgX", 0.0).toFloat().coerceIn(0f, 1f))
            .putFloat("bg_y", state.optDouble("bgY", 0.0).toFloat().coerceIn(0f, 1f))
            .putFloat("bg_w", state.optDouble("bgW", 1.0).toFloat().coerceIn(.12f, 1f))
            .putFloat("bg_h", state.optDouble("bgH", 1.0).toFloat().coerceIn(.12f, 1f))
            .putLong("remote_revision", revision)
            .apply()
        return JSONObject().put("ok", true).put("revision", revision)
    }

    private fun editorPage() = """
<!doctype html><html lang="tr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no">
<meta name="theme-color" content="#090e19"><title>HayalOS • Boş Stüdyo</title>
<style>
*{box-sizing:border-box}body{margin:0;background:#090e19;color:#eef4ff;font:14px system-ui,sans-serif}header{position:sticky;top:0;background:#101a2a;padding:12px 14px;z-index:5;display:flex;justify-content:space-between;align-items:center;border-bottom:1px solid #293a53}header b{letter-spacing:.5px}button,select,input{font:inherit}button{border:0;border-radius:10px;background:#7657ff;color:white;padding:10px 13px;font-weight:650}main{padding:12px;max-width:900px;margin:auto}.stageWrap{background:#111c2c;border:1px solid #2a3b54;border-radius:16px;padding:8px}.stage{position:relative;width:100%;aspect-ratio:16/9;overflow:hidden;border-radius:10px;background:#080d17;touch-action:none}.node{position:absolute;display:flex;align-items:center;justify-content:center;text-align:center;overflow:visible;border:1px solid #70d8ff;border-radius:9px;padding:4px;touch-action:none;user-select:none;cursor:move;will-change:left,top,width,height}.node img,.node video,.node iframe{pointer-events:none}.node.sel{overflow:visible}.node.sel{outline:2px solid #70d8ff;z-index:4}.alignGuide{position:absolute;z-index:30;pointer-events:none;background:#ffd166;box-shadow:0 0 6px rgba(255,209,102,.8)}.alignGuide.v{top:0;bottom:0;width:1px}.alignGuide.h{left:0;right:0;height:1px}.resizeHandle{position:absolute;width:18px;height:18px;min-width:18px;padding:0;border:2px solid #08111f;border-radius:50%;background:#70d8ff;z-index:8;touch-action:none}.studioTabs{display:flex;gap:7px;overflow-x:auto;position:sticky;top:0;z-index:20;padding:8px;margin:8px 0;background:#0c1727;border:1px solid #2a3b54;border-radius:14px;scrollbar-width:thin}.studioTabs button{flex:0 0 auto;min-height:42px;padding:9px 13px;background:#1b2b42;border:1px solid #344b68;color:#dce9fa;border-radius:10px;font-weight:700}.studioTabs button.active,.studioTabs button:focus{background:#355b83;border-color:#78cfff;outline:2px solid #78cfff;outline-offset:1px}.panel[hidden]{display:none!important}.panel{scroll-margin-top:68px}.panel{margin-top:12px;padding:14px;border:1px solid #293a53;border-radius:15px;background:#111b2a}.grid{display:grid;grid-template-columns:1fr 1fr;gap:10px}label{display:flex;flex-direction:column;gap:5px;color:#b9c8db;font-size:12px}input,select{width:100%;min-width:0;background:#0b1422;color:#fff;border:1px solid #3b506c;border-radius:8px;padding:9px}input[type=range]{padding:0}input[type=color]{height:38px;padding:3px}.actions{display:flex;gap:8px;flex-wrap:wrap;margin-top:12px}.muted{color:#9eb0c7;font-size:12px}.row{display:flex;gap:8px;align-items:center}.row>*{flex:1}h3{font-size:15px;margin:0 0 12px}.status{color:#7ee0b2;font-size:12px}#items{display:flex;gap:7px;flex-wrap:wrap;margin:10px 0}#items button{background:#25364e;font-size:12px}#items button.active{background:#7657ff} .templateGrid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:8px;margin-top:10px;max-height:44vh;overflow-y:auto;overscroll-behavior:contain;padding:4px;scrollbar-width:thin}.templateCard{background:#17263b;border:1px solid #354b68;border-radius:12px;padding:9px;text-align:left;min-height:92px;color:#eef4ff}.templateCard.active{border:2px solid #70d8ff;background:#203754}.templateCard small{display:block;color:#a9bdd5;font-size:10px;margin-top:4px}.templatePreview{height:58px;display:block;position:relative;margin-bottom:7px;overflow:hidden;border-radius:7px;background:#0b1422;border:1px solid #30445f}.templatePreview i{position:absolute;display:block;border:1px solid #8bb9e8;border-radius:3px;background:linear-gradient(145deg,#536b91,#263b59);opacity:.92}.templateMeta{display:flex;justify-content:space-between;gap:6px;font-size:11px}.templateActions{display:flex;gap:7px;flex-wrap:wrap;margin-top:10px}@media(min-width:760px){main{display:grid;grid-template-columns:1.4fr 1fr;gap:14px;align-items:start}.stageWrap{grid-column:1}.tools{grid-column:2;grid-row:1 / span 3}.panel{margin-top:0}.stage{aspect-ratio:16/9}}
</style></head><body><header><b>HAYALOS · BOŞ STÜDYO</b><button type="button" onclick="location.href='/remote'+location.search">Kumanda Tuşları</button><span class="status" id="status">Bağlanıyor…</span></header>
<main><section class="stageWrap"><div class="row" style="margin:8px 0"><label>Önizleme ekranı<select id="aspect"><option value="16/9">TV · 16:9</option><option value="16/10">Tablet · 16:10</option><option value="4/3">Klasik ekran · 4:3</option><option value="9/16">Dikey · 9:16</option></select></label></div><div class="stage" id="stage"></div><p class="muted">Bu alan yerleşim önizlemesidir; gerçek widget verileri TV üzerinde kendi kaynaklarından çalışır.</p></section>
<section class="tools"><div id="studioTabs" class="studioTabs" role="tablist" aria-label="Tasarım bölümleri"><button type="button" data-tab="tasarim" class="active">Şablon & Yerleşim</button><button type="button" data-tab="ekle">Bileşenler</button><button type="button" data-tab="gorunum">Görünüm</button><button type="button" data-tab="arka">Arka Plan</button><button type="button" data-tab="gelismis">Gelişmiş</button></div><div class="panel"><h3>Bileşenler</h3><div id="items"></div><p class="muted">Çoklu seçim düğmesini açıp bileşenlere dokunarak birden fazla öğeyi seç. Shift + tık da desteklenir.</p><div class="actions" id="componentTools"><button id="multiSelectToggle" type="button" aria-pressed="false">Çoklu seçim: Kapalı</button><button id="gridToggle" type="button" aria-pressed="true">Izgara: Açık</button><button id="duplicateItem">Çoğalt</button><button id="layerUp">Öne al</button><button id="layerDown">Arkaya al</button><button id="alignLeft">Sola hizala</button><button id="alignCenter">Ortala yatay</button><button id="alignRight">Sağa hizala</button><button id="alignTop">Üste hizala</button><button id="alignMiddle">Ortala dikey</button><button id="alignBottom">Alta hizala</button><button id="distributeX">Yatay dağıt</button><button id="distributeY">Dikey dağıt</button></div><div class="row"><select id="newType"><option value="text">Metin</option><option value="button">Buton</option><option value="link">Bağlantı</option><option value="app">Uygulama</option><option value="shortcut">Kısayol</option><option value="icon">İkon</option><option value="menu">Menü</option><option value="image">Görsel</option><option value="video">Video</option><option value="widget">Araç / widget</option><option value="shelf">Raf / kart</option><option value="clock">Saat</option><option value="weather">Hava durumu</option><option value="prayer">Namaz</option><option value="calendar">Takvim</option><option value="custom">Kod bileşeni</option></select><button id="add">+ Ekle</button></div></div>
<div class="panel"><h3>Hazır şablon ekle</h3><p class="muted">Bileşen ekleme alanından 150 hazır launcher tasarımını kategoriye göre bul, önizle ve düzenleme alanına uygula.</p><div class="grid"><label>Şablon kategorisi<select id="addTemplateCategory"></select></label><label>Şablon ara<input id="addTemplateSearch" placeholder="Örn. Neon, Sinema, Minimal"></label></div><label>Seçili şablon<input id="addTemplateSelected" value="Şablon seçilmedi" readonly></label><p class="muted" id="addTemplateCount">150 hazır şablon</p><div id="addTemplateCards" class="templateGrid"></div><div class="templateActions"><button id="applyAddedTemplate">Seçili hazır şablonu ekle</button></div><p class="muted" id="addTemplateHint">Hazır tasarım mevcut yerleşimin yerine uygulanır; istersen önce mevcut düzenini kaydet.</p></div>
<div class="panel"><h3>150 Hazır Launcher Şablonu</h3><p class="muted">30 kategori, her grupta 5 farklı Android TV ana ekranı sunar. Menü, dock, uygulama alanı, içerik rafı, kart ve widget yerleşimleri hazır gelir; her parçayı ayrı ayrı değiştirebilirsin.</p><div class="grid"><label>Kategori<select id="templateCategory"><option value="all">Tüm kategoriler</option><option value="Doğa">Doğa</option><option value="Manzara">Manzara</option><option value="Sanat">Sanat</option><option value="Tablo">Tablo</option><option value="Tarih">Tarih</option><option value="Ülkeler">Ülkeler</option><option value="Takımlar">Takımlar</option><option value="Duygular">Duygular</option><option value="Müzik">Müzik</option><option value="Anime">Anime</option><option value="Sinema">Sinema</option><option value="Kültür">Kültür</option><option value="Standart">Standart</option><option value="Oyun">Oyun</option><option value="Bitkiler">Bitkiler</option><option value="Uzay">Uzay</option><option value="Mimari">Mimari</option><option value="Hayvanlar">Hayvanlar</option><option value="Bilim">Bilim</option><option value="Mevsimler">Mevsimler</option><option value="Neon">Neon</option><option value="Minimal">Minimal</option><option value="Lüks">Lüks</option><option value="Retro">Retro</option><option value="Okyanus">Okyanus</option><option value="Çöl">Çöl</option><option value="Aurora">Aurora</option><option value="Monokrom">Monokrom</option><option value="Kristal">Kristal</option><option value="Teknoloji">Teknoloji</option></select></label><label>Seçili şablon<input id="templateName" value="Şablon seçilmedi" readonly></label></div><div id="templateCards" class="templateGrid"></div><div class="templateActions"><button id="applyTemplate">Şablonu uygula</button><button id="slotApply" style="background:#245b78">Seçili yuvayı dönüştür</button></div><p class="muted" id="templateHint">Bir şablon seç. Ardından bir yuvayı seçip türünü değiştirerek kendi içeriğini yerleştir.</p></div>
<div class="panel"><h3>Uygulama / kısayol hedefi</h3><div class="row"><select id="appPicker"><option value="">Yüklü uygulama seç…</option></select><button id="chooseApp">Uygula</button></div><p class="muted">Seçilen uygulama TV cihazında kurulu olmalıdır.</p></div><div class="panel"><h3>Launcher bölümü seç</h3><div class="row"><select id="targetPicker"><option value="">Bölüm seç…</option><option value="home">Ana sayfa</option><option value="haytv">HayTv Player</option><option value="iptv">Canlı TV / IPTV</option><option value="store">HayStore</option><option value="games">Oyunlar</option><option value="search">Arama</option><option value="notif">Bildirimler</option><option value="settings">Ayarlar</option><option value="prayer_settings">Namaz ayarları</option><option value="nowplaying">Şimdi oynatılıyor</option></select><button id="chooseTarget">Uygula</button></div></div>
<div class="panel"><h3>Hazır ikon galerisi</h3><div id="iconGallery" class="actions"></div></div>
<div class="panel"><h3>Seçili bileşen</h3><div class="grid">
<label>Başlık<input id="title"></label><label>Tür<select id="type"><option>text</option><option>button</option><option>link</option><option>app</option><option>shortcut</option><option>icon</option><option>menu</option><option>image</option><option>video</option><option>widget</option><option>shelf</option><option>clock</option><option>weather</option><option>prayer</option><option>calendar</option><option>custom</option></select></label>
<label class="wide">Eylem / bağlantı / paket<input id="action" placeholder="https://… veya uygulama paketi"></label><label id="shelfCardsField" style="grid-column:1/-1" hidden>Raf kart başlıkları · her satır bir kart<textarea id="cardTitles" rows="4" placeholder="Öne çıkan&#10;Yeni içerik&#10;Favoriler&#10;Keşfet"></textarea></label>
<label>Sol konum<input id="x" type="range" min="0" max=".94" step=".01"></label><label>Üst konum<input id="y" type="range" min="0" max=".94" step=".01"></label>
<label>Genişlik<input id="w" type="range" min=".08" max=".8" step=".01"></label><label>Yükseklik<input id="h" type="range" min=".06" max=".6" step=".01"></label>
<label>Kart rengi<input id="color" type="color"></label><label>Yazı rengi<input id="textColor" type="color"></label>
<label>Çerçeve rengi<input id="frameColor" type="color"></label><label>Köşe yuvarlaklığı<input id="corner" type="range" min="0" max="36" step="1"></label>
<label>Çerçeve kalınlığı<input id="frameWidth" type="range" min="0" max="6" step=".5"></label><label>Gölge derinliği<input id="shadow" type="range" min="0" max="24" step="1"></label>
<label>Yazı boyutu<input id="fontSize" type="range" min="8" max="48" step="1"></label><label>Saydamlık<input id="opacity" type="range" min=".15" max="1" step=".05"></label>
</div><div class="actions"><button id="delete" style="background:#9c3446">Sil</button><button id="save">Kaydet</button></div></div>
<div class="panel"><h3>Özel bileşen kodu · HTML / CSS / JavaScript</h3><label>Hazır kod şablonu<select id="codeTemplate"><option value="">Şablon seç…</option><option value="clock">Dijital saat</option><option value="welcome">Karşılama kartı</option><option value="progress">İlerleme göstergesi</option><option value="weather">Hava durumu kartı</option></select></label>
<label>HTML<textarea id="htmlCode" rows="4" placeholder="<div>Merhaba HayalOS</div>"></textarea></label>
<label>CSS<textarea id="cssCode" rows="4" placeholder="body{color:white}"></textarea></label>
<label>JavaScript<textarea id="jsCode" rows="4" placeholder="document.querySelector('div')?.addEventListener('click',()=>{});"></textarea></label>
<p class="muted">Kod bileşeni izole önizlemede çalışır. Dosya erişimi ve dış ağ erişimi kapalıdır.</p></div>
<div class="panel"><h3>Arka plan medyası</h3><label>Yükleme hedefi<select id="mediaTarget"><option value="background">Arka plan medyası</option><option value="component">Seçili bileşen</option></select></label><label>Telefondan görsel / video yükle<input id="mediaUpload" type="file" accept="image/*,video/mp4,video/webm"></label><p class="muted">En fazla 20 MB. Arka plana veya seçili görsel/video bileşenine aktarılır.</p></div>
<div class="panel"><h3>Dosya aktarımı</h3><label>Telefondan TV'ye dosya gönder<input id="fileTransferInput" type="file" accept=".pdf,.txt,.csv,.json,.zip,.docx,.xlsx,.pptx,.mp3,.m4a,.mp4,.png,.jpg,.webp"></label><div class="actions"><button id="sendTransferFile" type="button">TV'ye gönder</button><button id="refreshTransferFiles" type="button" style="background:#29445f">Listeyi yenile</button></div><p class="muted">PDF, metin, tablo, sunum, ZIP, ses, video ve görsel dosyaları. Dosya başına 50 MB sınırı. Gönderilen dosyalar TV'den tekrar telefona indirilebilir.</p><div id="fileTransferStatus" class="status"></div><div id="fileTransferList" class="muted"></div></div>
<div class="panel"><h3>Arka plan</h3><div class="grid"><label>Renk<input id="bgColor" type="color"></label><label>Ölçü<select id="preset"><option value="full">Tam ekran</option><option value="wide">Dar alan</option><option value="half">Yarım alan</option></select></label><label>Genişlik<input id="bgW" type="range" min=".12" max="1" step=".01"></label><label>Yükseklik<input id="bgH" type="range" min=".12" max="1" step=".01"></label><label>Sol<input id="bgX" type="range" min="0" max=".88" step=".01"></label><label>Üst<input id="bgY" type="range" min="0" max=".88" step=".01"></label></div></div>
<p class="muted">Telefon ve TV aynı Wi‑Fi ağına bağlı olmalı. Değişiklikler TV ekranına otomatik aktarılır.</p></section></main>
<script>
const key=new URLSearchParams(location.search).get('key');let state=null,selected=null,selectedIds=new Set(),lastRev=-1,editing=false,saveTimer=null,multiSelectMode=false,gridEnabled=true;
function initStudioTabs(){
 const tabs=[...document.querySelectorAll('#studioTabs button')];
 const panels=[...document.querySelectorAll('.panel')];
 panels.forEach(panel=>{
  const heading=(panel.querySelector('h3')?.textContent||'').toLocaleLowerCase('tr-TR');
  let tab='ekle';
  if(heading.includes('şablon ekle'))tab='ekle';
  else if(heading.includes('şablon'))tab='tasarim';
  else if(heading.includes('seçili bileşen'))tab='gorunum';
  else if(heading.includes('arka plan'))tab='arka';
  else if(heading.includes('özel bileşen'))tab='gelismis';
  panel.dataset.studioTab=tab;
 });
 function activate(name){
  tabs.forEach(b=>{const on=b.dataset.tab===name;b.classList.toggle('active',on);b.setAttribute('aria-selected',String(on))});
  panels.forEach(p=>p.hidden=p.dataset.studioTab!==name);
 }
 tabs.forEach((b,index)=>{b.setAttribute('role','tab');b.onclick=()=>activate(b.dataset.tab);b.onkeydown=e=>{if(e.key!=='ArrowLeft'&&e.key!=='ArrowRight')return;e.preventDefault();const next=(index+(e.key==='ArrowRight'?1:-1)+tabs.length)%tabs.length;tabs[next].focus();activate(tabs[next].dataset.tab)}});
 activate('tasarim');
}
const $=id=>document.getElementById(id), clamp=(v,a,b)=>Math.max(a,Math.min(b,v));
const hex=n=>'#'+(Number(n)>>>0).toString(16).slice(-6).padStart(6,'0');
const num=(id)=>Number($(id).value);
function snapValue(v){return gridEnabled?clamp(Math.round(v/.025)*.025,0,1):v}
function clearGuides(){document.querySelectorAll('.alignGuide').forEach(g=>g.remove())}
function showGuides(item,movingIds){
 clearGuides();
 const others=state.items.filter(x=>!movingIds.includes(x.id));
 const xTargets=[0,.5,1],yTargets=[0,.5,1];
 others.forEach(x=>{xTargets.push(x.x,x.x+x.w/2,x.x+x.w);yTargets.push(x.y,x.y+x.h/2,x.y+x.h)});
 const xEdges=[item.x,item.x+item.w/2,item.x+item.w],yEdges=[item.y,item.y+item.h/2,item.y+item.h];
 const nearest=(edges,targets)=>{let best=null,delta=.008;edges.forEach(edge=>targets.forEach(target=>{const d=Math.abs(edge-target);if(d<delta){delta=d;best=target}}));return best};
 const vx=nearest(xEdges,xTargets),hy=nearest(yEdges,yTargets);
 if(vx!==null){const line=document.createElement('div');line.className='alignGuide v';line.style.left=(vx*100)+'%';$('stage').appendChild(line)}
 if(hy!==null){const line=document.createElement('div');line.className='alignGuide h';line.style.top=(hy*100)+'%';$('stage').appendChild(line)}
}
function updateGrid(){const stage=$('stage');stage.style.backgroundImage=gridEnabled?'linear-gradient(to right,rgba(112,216,255,.10) 1px,transparent 1px),linear-gradient(to bottom,rgba(112,216,255,.10) 1px,transparent 1px)':'';stage.style.backgroundSize=gridEnabled?'2.5% 2.5%':'';stage.style.backgroundColor=hex(state?.background??0xff080d17)}
async function api(method='GET'){const r=await fetch('/state?key='+encodeURIComponent(key),{method,headers:method==='POST'?{'Content-Type':'application/json'}:{},body:method==='POST'?JSON.stringify(state):undefined});if(!r.ok)throw Error('Bağlantı kesildi');return r.json()}
function draw(){const stage=$('stage');stage.innerHTML='';stage.style.background=hex(state.background);stage.style.aspectRatio=$('aspect').value;updateGrid();
if(state.backgroundUri){const name=state.backgroundUri.split('/').pop();const bg=document.createElement('div');bg.style.cssText='position:absolute;z-index:1;overflow:visible;border:1px dashed #70d8ff;background:transparent;left:'+(state.bgX*100)+'%;top:'+(state.bgY*100)+'%;width:'+(state.bgW*100)+'%;height:'+(state.bgH*100)+'%;touch-action:none';const media=name.match(/\\.(mp4|webm|mov)$/i)?document.createElement('video'):document.createElement('img');media.src='/media?key='+encodeURIComponent(key)+'&name='+encodeURIComponent(name);media.style.cssText='width:100%;height:100%;object-fit:cover;pointer-events:none';if(media.tagName==='VIDEO'){media.autoplay=true;media.loop=true;media.muted=true;media.playsInline=true}bg.appendChild(media);bg.onpointerdown=e=>{if(e.target!==bg)return;e.preventDefault();const sx=e.clientX,sy=e.clientY,ox=state.bgX,oy=state.bgY;const move=ev=>{state.bgX=clamp(ox+(ev.clientX-sx)/stage.clientWidth,0,1-state.bgW);state.bgY=clamp(oy+(ev.clientY-sy)/stage.clientHeight,0,1-state.bgH);draw();schedule()};const up=()=>{window.removeEventListener('pointermove',move);window.removeEventListener('pointerup',up)};window.addEventListener('pointermove',move);window.addEventListener('pointerup',up)};const corner=document.createElement('button');corner.className='resizeHandle';corner.style.cssText='position:absolute;right:-9px;bottom:-9px';corner.onpointerdown=e=>{e.preventDefault();e.stopPropagation();const sx=e.clientX,sy=e.clientY,ow=state.bgW,oh=state.bgH;const move=ev=>{state.bgW=clamp(ow+(ev.clientX-sx)/stage.clientWidth,.12,1-state.bgX);state.bgH=clamp(oh+(ev.clientY-sy)/stage.clientHeight,.12,1-state.bgY);draw();schedule()};const up=()=>{window.removeEventListener('pointermove',move);window.removeEventListener('pointerup',up)};window.addEventListener('pointermove',move);window.addEventListener('pointerup',up)};bg.appendChild(corner);stage.appendChild(bg)}
state.items.forEach(it=>{const n=document.createElement('div');n.className='node'+(it.id===selected?' sel':'');if((it.type==='image'||it.type==='video')&&it.mediaUri){const name=it.mediaUri.split('/').pop();const media=it.type==='video'?document.createElement('video'):document.createElement('img');media.src='/media?key='+encodeURIComponent(key)+'&name='+encodeURIComponent(name);media.style.cssText='width:100%;height:100%;object-fit:cover;pointer-events:none';if(it.type==='video'){media.autoplay=true;media.loop=true;media.muted=true;media.playsInline=true}n.appendChild(media)}else if(it.type==='custom'){const frame=document.createElement('iframe');frame.sandbox='allow-scripts';frame.style.cssText='width:100%;height:100%;border:0;pointer-events:none;background:transparent';frame.srcdoc='<style>'+ (it.cssCode||'') + '</style>' + (it.htmlCode||'') + '<script>' + (it.jsCode||'') + '<\\/script>';n.appendChild(frame)}else if(it.type==='clock'){n.textContent=new Date().toLocaleTimeString('tr-TR',{hour:'2-digit',minute:'2-digit'})}else if(it.type==='weather'){n.textContent='🌤️  Hava Durumu'}else if(it.type==='prayer'){n.textContent='🕌  Namaz Vakitleri'}else if(it.type==='calendar'){n.textContent='📅  '+new Date().toLocaleDateString('tr-TR')}else n.textContent=it.title||it.type;n.style.left=(it.x*100)+'%';n.style.top=(it.y*100)+'%';n.style.width=(it.w*100)+'%';n.style.height=(it.h*100)+'%';n.style.background=hex(it.color);n.style.color=hex(it.textColor);n.style.opacity=it.opacity;n.style.fontSize=Math.max(8,it.fontSize*.65)+'px';n.onpointerdown=e=>{if(e.target.closest('.resizeHandle'))return;e.preventDefault();if(!(multiSelectMode||e.shiftKey)||!selectedIds.has(it.id)){if(multiSelectMode||e.shiftKey)selectedIds.add(it.id);else selectedIds=new Set([it.id])}selected=it.id;editing=true;fill();list();const targets=selectedIds.has(it.id)?state.items.filter(x=>selectedIds.has(x.id)):[it];const sx=e.clientX,sy=e.clientY,origins=targets.map(x=>({id:x.id,x:x.x,y:x.y}));const move=ev=>{const dx=(ev.clientX-sx)/stage.clientWidth,dy=(ev.clientY-sy)/stage.clientHeight;targets.forEach(x=>{const o=origins.find(v=>v.id===x.id);x.x=clamp(snapValue(o.x+dx),0,1-x.w);x.y=clamp(snapValue(o.y+dy),0,1-x.h)});targets.forEach(x=>{const node=[...stage.children].find(el=>el.dataset.itemId===x.id);if(node){node.style.left=(x.x*100)+'%';node.style.top=(x.y*100)+'%'}});showGuides(it,targets.map(x=>x.id))};const up=()=>{window.removeEventListener('pointermove',move);window.removeEventListener('pointerup',up);clearGuides();draw();schedule()};window.addEventListener('pointermove',move,{passive:false});window.addEventListener('pointerup',up,{once:true})};n.dataset.itemId=it.id;
if(it.id===selected){[['nw',0,0],['ne',1,0],['sw',0,1],['se',1,1]].forEach(([corner,cx,cy])=>{const h=document.createElement('button');h.className='resizeHandle';h.textContent='';h.style.left=cx?'calc(100% - 9px)':'-9px';h.style.top=cy?'calc(100% - 9px)':'-9px';h.onpointerdown=e=>{e.preventDefault();e.stopPropagation();editing=true;const sx=e.clientX,sy=e.clientY,ox=it.x,oy=it.y,ow=it.w,oh=it.h;const move=ev=>{const dx=(ev.clientX-sx)/stage.clientWidth,dy=(ev.clientY-sy)/stage.clientHeight;let left=ox,top=oy,width=ow,height=oh;if(cx){width=clamp(ow+dx,.08,Math.min(.8,1-ox))}else{width=clamp(ow-dx,.08,Math.min(.8,ox+ow));left=ox+ow-width}if(cy){height=clamp(oh+dy,.06,Math.min(.6,1-oy))}else{height=clamp(oh-dy,.06,Math.min(.6,oy+oh));top=oy+oh-height}it.x=left;it.y=top;it.w=width;it.h=height;n.style.left=(left*100)+'%';n.style.top=(top*100)+'%';n.style.width=(width*100)+'%';n.style.height=(height*100)+'%'};const up=()=>{window.removeEventListener('pointermove',move);window.removeEventListener('pointerup',up);draw();schedule()};window.addEventListener('pointermove',move,{passive:false});window.addEventListener('pointerup',up,{once:true})};n.appendChild(h)})}
stage.appendChild(n)});list()}
function list(){$('items').innerHTML='';state.items.forEach(it=>{const b=document.createElement('button');b.textContent=(selectedIds.has(it.id)?'☑ ':'')+(it.title||it.type);b.className=it.id===selected?'active':'';b.onclick=e=>{if(e.shiftKey||multiSelectMode){selectedIds.has(it.id)?selectedIds.delete(it.id):selectedIds.add(it.id);selected=it.id}else{selected=it.id;selectedIds=new Set([it.id])}fill();list();draw()};$('items').appendChild(b)})}
function selectedItems(){return state.items.filter(it=>selectedIds.has(it.id))}
function commitLayout(){draw();list();fill();schedule()}
function duplicateSelected(){let targets=selectedItems();if(!targets.length&&selected){const one=state.items.find(x=>x.id===selected);if(one)targets=[one]}if(!targets.length)return;const copies=targets.map((it,i)=>({...JSON.parse(JSON.stringify(it)),id:'item-'+Date.now()+'-'+i,x:clamp(it.x+.025,0,1-it.w),y:clamp(it.y+.025,0,1-it.h),title:(it.title||it.type)+' kopya'}));state.items.push(...copies);selectedIds=new Set(copies.map(x=>x.id));selected=copies[0].id;commitLayout()}
function layerSelected(delta){const ids=selectedIds.size?selectedIds:new Set(selected?[selected]:[]);if(!ids.size)return;const moving=state.items.filter(x=>ids.has(x.id));state.items=state.items.filter(x=>!ids.has(x.id));if(delta>0)state.items.push(...moving);else state.items.unshift(...moving);commitLayout()}
function alignSelected(axis,mode){const a=selectedItems();if(a.length<2)return;const key=axis==='x'?'x':'y',size=axis==='x'?'w':'h',values=a.map(x=>x[key]),ends=a.map(x=>x[key]+x[size]);const target=mode==='start'?Math.min(...values):mode==='end'?Math.max(...ends):(Math.min(...values)+Math.max(...ends))/2;a.forEach(it=>{it[key]=clamp(mode==='start'?target:mode==='end'?target-it[size]:target-it[size]/2,0,1-it[size])});commitLayout()}
function distributeSelected(axis){const a=selectedItems().sort((x,y)=>x[axis]-y[axis]);if(a.length<3)return;const size=axis==='x'?'w':'h',first=a[0][axis],last=a[a.length-1][axis]+a[a.length-1][size],total=a.reduce((sum,it)=>sum+it[size],0),gap=Math.max(0,(last-first-total)/(a.length-1));let cursor=first;a.forEach(it=>{it[axis]=clamp(cursor,0,1-it[size]);cursor+=it[size]+gap});commitLayout()}
function fill(){const it=state.items.find(x=>x.id===selected);['title','type','action','x','y','w','h','fontSize','opacity','corner','frameWidth','shadow','frameColor'].forEach(id=>$(id).disabled=!it);if(it){['title','type','action','x','y','w','h','fontSize','opacity','corner','frameWidth','shadow'].forEach(id=>$(id).value=it[id]??'');$('color').value=hex(it.color);$('textColor').value=hex(it.textColor);$('frameColor').value=hex(it.frameColor??0x668bb9e8);['htmlCode','cssCode','jsCode'].forEach(id=>$(id).value=it[id]||'');$('shelfCardsField').hidden=it.type!=='shelf';$('cardTitles').value=(it.cardTitles||['Öne çıkan','Yeni içerik','Favoriler','Keşfet']).join('\n');$('cardTitles').disabled=it.type!=='shelf';if(it.type==='image'||it.type==='video')$('mediaTarget').value='component'}else{$('shelfCardsField').hidden=true;$('cardTitles').disabled=true}$('bgColor').value=hex(state.background);['bgX','bgY','bgW','bgH'].forEach(id=>$(id).value=state[id]??(id==='bgW'||id==='bgH'?1:0))}
function read(){const it=state.items.find(x=>x.id===selected);if(!it)return;editing=true;['title','type','action'].forEach(id=>it[id]=$(id).value);if(it.type==='shelf')it.cardTitles=$('cardTitles').value.split('\n').map(x=>x.trim()).filter(Boolean).slice(0,8);['x','y','w','h','fontSize','opacity','corner','frameWidth','shadow'].forEach(id=>it[id]=num(id));it.color=parseInt($('color').value.slice(1),16)|0xff000000;it.textColor=parseInt($('textColor').value.slice(1),16)|0xff000000;it.frameColor=parseInt($('frameColor').value.slice(1),16)|0xff000000;draw();schedule()}
$('multiSelectToggle').onclick=()=>{multiSelectMode=!multiSelectMode;if(multiSelectMode&&selected)selectedIds.add(selected);if(!multiSelectMode&&selected)selectedIds=new Set([selected]);$('multiSelectToggle').textContent='Çoklu seçim: '+(multiSelectMode?'Açık':'Kapalı');$('multiSelectToggle').setAttribute('aria-pressed',String(multiSelectMode));list();draw()};$('gridToggle').onclick=()=>{gridEnabled=!gridEnabled;$('gridToggle').textContent='Izgara: '+(gridEnabled?'Açık':'Kapalı');$('gridToggle').setAttribute('aria-pressed',String(gridEnabled));updateGrid()};$('duplicateItem').onclick=duplicateSelected;$('layerUp').onclick=()=>layerSelected(1);$('layerDown').onclick=()=>layerSelected(-1);$('alignLeft').onclick=()=>alignSelected('x','start');$('alignCenter').onclick=()=>alignSelected('x','center');$('alignRight').onclick=()=>alignSelected('x','end');$('alignTop').onclick=()=>alignSelected('y','start');$('alignMiddle').onclick=()=>alignSelected('y','center');$('alignBottom').onclick=()=>alignSelected('y','end');$('distributeX').onclick=()=>distributeSelected('x');$('distributeY').onclick=()=>distributeSelected('y');
function schedule(){clearTimeout(saveTimer);saveTimer=setTimeout(save,450)}
async function save(){try{const r=await api('POST');state.revision=r.revision;editing=false;$('status').textContent='TV ile eşitlendi';}catch(e){$('status').textContent='Bağlantı bekleniyor'}}
async function refresh(){try{const incoming=await api();if(incoming.revision!==lastRev){lastRev=incoming.revision;if(!editing){state=incoming;if(!selected||!state.items.some(x=>x.id===selected))selected=state.items[0]?.id||null;draw();fill()}$('status').textContent='Canlı bağlı'}}catch(e){$('status').textContent='Bağlantı bekleniyor'}}
['title','type','action','x','y','w','h','fontSize','opacity','color','textColor'].forEach(id=>$(id).addEventListener('input',read));$('cardTitles').addEventListener('input',read);['htmlCode','cssCode','jsCode'].forEach(id=>$(id).addEventListener('input',()=>{const it=state.items.find(x=>x.id===selected);if(it){editing=true;it[id]=$(id).value;schedule()}}));$('codeTemplate').onchange=()=>{const templates={
clock:{html:'<div class="clock"><div id="time">00:00</div><small id="date"></small></div>',css:'body{margin:0;color:#fff;font-family:system-ui}.clock{height:100%;display:flex;flex-direction:column;align-items:center;justify-content:center;background:linear-gradient(135deg,#243c5a,#101827);border-radius:16px}#time{font-size:clamp(24px,9vw,64px);font-weight:800}small{opacity:.8}',js:'function tick(){const d=new Date();document.getElementById("time").textContent=d.toLocaleTimeString("tr-TR",{hour:"2-digit",minute:"2-digit"});document.getElementById("date").textContent=d.toLocaleDateString("tr-TR",{weekday:"long",day:"numeric",month:"long"})}tick();setInterval(tick,1000);'},
welcome:{html:'<div class="card"><small>HAYALOS STÜDYO</small><h2>Merhaba!</h2><p>Kendi ana ekranını özgürce tasarla.</p></div>',css:'body{margin:0;color:white;font-family:system-ui}.card{height:100%;padding:18px;display:flex;flex-direction:column;justify-content:center;border-radius:16px;background:linear-gradient(135deg,#7357ff,#1c3150)}small{letter-spacing:2px;opacity:.8}h2{font-size:clamp(22px,7vw,42px);margin:8px 0}p{opacity:.85}',js:''},
progress:{html:'<div class="card"><b>İlerleme</b><div class="track"><i id="bar"></i></div><strong id="value">0%</strong></div>',css:'body{margin:0;color:white;font-family:system-ui}.card{height:100%;display:flex;flex-direction:column;justify-content:center;gap:12px;padding:16px;background:#17243a;border-radius:16px}.track{height:12px;background:#40516b;border-radius:9px;overflow:hidden}i{display:block;height:100%;width:0;background:#70d8ff;border-radius:9px}',js:'let value=0;setInterval(()=>{value=(value+1)%101;document.getElementById("bar").style.width=value+"%";document.getElementById("value").textContent=value+"%"},120);'},
weather:{html:'<div class="weather"><small>HAVA DURUMU</small><div class="temp">☀️ 22°</div><b>Güzel bir gün</b><small>Örnek tasarım · veriyi kendi API kodunla bağla</small></div>',css:'body{margin:0;color:white;font-family:system-ui}.weather{height:100%;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:8px;background:linear-gradient(145deg,#2679a8,#172b53);border-radius:16px}.temp{font-size:clamp(28px,10vw,58px);font-weight:800}small{opacity:.8;text-align:center}',js:''}
};const t=templates[$('codeTemplate').value];const it=state.items.find(x=>x.id===selected);if(t&&it){it.type='custom';it.htmlCode=t.html;it.cssCode=t.css;it.jsCode=t.js;it.title=$('codeTemplate').selectedOptions[0].textContent;fill();draw();schedule()}};
$('add').onclick=()=>{const type=$('newType').value;const it={id:'phone-'+Date.now(),type,title:({clock:'Saat',weather:'Hava Durumu',prayer:'Namaz',calendar:'Takvim',custom:'Özel Bileşen'})[type]||'Yeni '+type,action:'',mediaUri:'',htmlCode:'<div class="widget">Merhaba HayalOS!</div>',cssCode:'body{margin:0;background:transparent;color:white;font-family:sans-serif}.widget{padding:12px;border-radius:12px;background:#17243a;text-align:center}',jsCode:'',x:.35,y:.35,w:.28,h:.18,color:0xff17243a,textColor:0xffffffff,fontSize:15,opacity:.9,corner:14,frameColor:0x558cb9e8,frameWidth:1,shadow:0};state.items.push(it);selected=it.id;draw();fill();schedule()};
$('delete').onclick=()=>{state.items=state.items.filter(x=>x.id!==selected);selected=state.items[0]?.id||null;draw();fill();schedule()};
$('save').onclick=save;$('aspect').onchange=draw;setInterval(()=>{if(state&&state.items.some(x=>x.type==='clock'||x.type==='calendar'))draw()},15000);
$('chooseApp').onclick=()=>{const it=state.items.find(x=>x.id===selected);if(it&&$('appPicker').value){it.type='app';it.action=$('appPicker').value;it.title=$('appPicker').selectedOptions[0].textContent;fill();draw();schedule()}};
$('chooseTarget').onclick=()=>{const it=state.items.find(x=>x.id===selected);if(it&&$('targetPicker').value){it.type='link';it.action='page:'+$('targetPicker').value;it.title=$('targetPicker').selectedOptions[0].textContent;fill();draw();schedule()}};
const templateGroups=[{category:"Doğa",names:["Orman Sığınağı","Dağ Evi","Yeşil Vadi","Orman Yolu","Doğa Panoraması"],labels:["Günün manzarası","Doğa koleksiyonu","Keşfet","Hava durumu","Favori uygulamalar"],base:"#163c32",accent:"#72c99a"},
{category:"Manzara",names:["Sonsuz Ufuk","Deniz Kıyısı","Gün Batımı","Karlı Zirve","Gökyüzü"],labels:["Büyük manzara","Fotoğraf galerisi","Saat ve hava","Keşif rafı","Uygulamalar"],base:"#183b59",accent:"#65c8e8"},
{category:"Sanat",names:["Modern Galeri","Renk Patlaması","Soyut Doku","Sanat Evi","Renklerin Dansı"],labels:["Sanat vitrini","Koleksiyon","Sanatçılar","Galeri widget'ı","Kısayollar"],base:"#40294f",accent:"#d6a6ff"},
{category:"Tablo",names:["Klasik Müze","Yağlı Boya","Sulu Boya","İzlenimci Salon","Çerçeveli Eser"],labels:["Başyapıt","Sergi odası","Sanat koleksiyonu","Bilgi kartı","Alt raf"],base:"#49372c",accent:"#e7c18b"},
{category:"Tarih",names:["Antik Medeniyet","Osmanlı Esintisi","Roma Forumu","Mısır Gizemi","Tarih Atlası"],labels:["Tarih vitrini","Dönemler","Keşif kartı","Zaman çizelgesi","Koleksiyon"],base:"#49351f",accent:"#d9b36c"},
{category:"Ülkeler",names:["Dünya Atlası","Akdeniz","Japon Esintisi","İskandinav","Anadolu"],labels:["Ülke vitrini","Şehirler","Saatler","Kültür kartı","Gezi rafı"],base:"#203c56",accent:"#7bc5d8"},
{category:"Takımlar",names:["Stadyum Gecesi","Şampiyon","Tribün","Kulüp Renkleri","Maç Günü"],labels:["Takım vitrini","Maç merkezi","Lig tablosu","Son haberler","Favori takımlar"],base:"#202b4c",accent:"#ffca55"},
{category:"Duygular",names:["Huzur","Enerji","Romantik","Gece Sükûneti","Mutluluk"],labels:["Günün hissi","Renkli vitrin","Müzik seçkisi","Anı kartı","Kısayollar"],base:"#46324b",accent:"#e7a7c7"},
{category:"Müzik",names:["Vinil Lounge","Konser Sahnesi","Elektronik Beat","Caz Kulübü","Klasik Nota"],labels:["Şimdi çalıyor","Albümler","Sanatçılar","Müzik widget'ı","Çalma listeleri"],base:"#30264c",accent:"#ba9cff"},
{category:"Anime",names:["Anime Evreni","Neon Tokyo","Chibi Dünya","Manga Rafı","Fantastik Anime"],labels:["Öne çıkan seri","Karakterler","Bölümler","Anime koleksiyonu","Favoriler"],base:"#30244f",accent:"#ff83c8"},
{category:"Sinema",names:["Premiere","Karanlık Salon","Bilim Kurgu","Aksiyon Sahnesi","Fantastik Dünya"],labels:["Film vitrini","İzlemeye devam","Yeni filmler","Oyuncu kartı","Film rafı"],base:"#18243b",accent:"#e9b86a"},
{category:"Kültür",names:["Kültür Rotası","Gelenek","Mimari","Festivaller","Dünya Mirası"],labels:["Kültür vitrini","Etkinlikler","Gelenekler","Bilgi kartı","Keşfet"],base:"#34413d",accent:"#d7bd8a"},
{category:"Standart",names:["Modern Home","Klasik TV","Dengeli Launcher","Temiz Başlangıç","Günlük Kullanım"],labels:["Hoş geldin","Uygulamalar","Saat ve hava","Önerilenler","Favoriler"],base:"#26364b",accent:"#8db9e8"},
{category:"Oyun",names:["Arcade Arena","Neon Gamer","Konsol Merkezi","Retro Pixel","E-Spor Sahnesi"],labels:["Oyuncu profili","Öne çıkan oyun","Oyun kütüphanesi","Başarımlar","Son oynananlar"],base:"#20254b",accent:"#8c8cff"},
{category:"Bitkiler",names:["Botanik Bahçe","Tropik Yaprak","Çiçek Baharı","Sukulent","Zen Bahçesi"],labels:["Bitki vitrini","Türler","Bakım widget'ı","Fotoğraf rafı","Keşfet"],base:"#284337",accent:"#91d6a1"},
{category:"Uzay",names:["Galaksi","Nebula","Ay Üssü","Yıldız Haritası","Derin Uzay"],labels:["Uzay vitrini","Gezegenler","Gökyüzü saati","Keşif kartı","Galeri"],base:"#202448",accent:"#9baaff"},
{category:"Mimari",names:["Modern Villa","Tarihi Sokak","Gökdelen","Minimal Ev","Şehir Silüeti"],labels:["Mimari vitrin","Yapılar","Şehir rehberi","Bilgi kartı","Koleksiyon"],base:"#3d3d48",accent:"#c4b5fd"},
{category:"Hayvanlar",names:["Vahşi Yaşam","Safari","Okyanus","Kuş Cenneti","Evcil Dostlar"],labels:["Hayvan vitrini","Türler","Doğa bilgisi","Fotoğraf galerisi","Keşfet"],base:"#29404b",accent:"#8bd1c6"},
{category:"Bilim",names:["Bilim Merkezi","Teknoloji","Dijital Laboratuvar","Keşif","Gelecek"],labels:["Bilim vitrini","Keşifler","Veri kartları","Güncel bilgiler","Kütüphane"],base:"#233b4c",accent:"#73d5e6"},
{category:"Mevsimler",names:["İlkbahar","Yaz Esintisi","Sonbahar","Kış Masalı","Dört Mevsim"],labels:["Mevsim vitrini","Fotoğraflar","Hava durumu","Etkinlikler","Favoriler"],base:"#344337",accent:"#b7d98b"},
{category:"Neon",names:["Neon Horizon","Cyber Glow","Electric City","Neon Grid","Pulse Night"],labels:["Neon vitrin","Canlı uygulamalar","Hızlı erişim","Oyun rafı","Gece modu"],base:"#171b3d",accent:"#43e8ff"},
{category:"Minimal",names:["Pure Minimal","Soft White","Zen Minimal","Clean Slate","Quiet Home"],labels:["Minimal başlık","Öne çıkan","Kısayollar","Son içerikler","Alt raf"],base:"#252b35",accent:"#d6e2ef"},
{category:"Lüks",names:["Royal Gold","Black Diamond","Velvet Lounge","Golden Hour","Prestige"],labels:["Premium vitrin","Özel koleksiyon","Saat ve bilgi","Seçkin içerik","Favoriler"],base:"#29231f",accent:"#d9b56d"},
{category:"Retro",names:["Retro Wave","Pixel Lounge","80s Arcade","Classic TV","VHS Nights"],labels:["Retro başlık","Klasikler","Arşiv","Oyun köşesi","Favoriler"],base:"#392448",accent:"#ff9b75"},
{category:"Okyanus",names:["Deep Blue","Coral Bay","Aqua Flow","Blue Lagoon","Sea Glass"],labels:["Okyanus vitrini","Keşfet","Canlı bilgiler","İçerik rafı","Kısayollar"],base:"#123b50",accent:"#58d5d0"},
{category:"Çöl",names:["Desert Dusk","Sahara Gold","Canyon","Sandstone","Oasis"],labels:["Çöl manzarası","Keşif","Saat ve hava","Koleksiyon","Uygulamalar"],base:"#493421",accent:"#e8ad70"},
{category:"Aurora",names:["Aurora Borealis","Polar Lights","Northern Sky","Iridescent","Arctic Glow"],labels:["Aurora vitrini","Işıklar","Saat ve hava","Keşif rafı","Favoriler"],base:"#173b46",accent:"#83f0cf"},
{category:"Monokrom",names:["Mono Black","Graphite","Silver Line","Noir","Slate"],labels:["Monokrom başlık","Öne çıkan","Uygulamalar","İçerik rafı","Favoriler"],base:"#24272c",accent:"#c5ccd5"},
{category:"Kristal",names:["Crystal Blue","Glass Prism","Frosted Glass","Ice Palace","Prism Light"],labels:["Kristal vitrin","Cam kartlar","Bilgi widget'ı","İçerik rafı","Kısayollar"],base:"#20384d",accent:"#a6dcff"},
{category:"Teknoloji",names:["Tech Command","Smart Hub","Digital Core","Future OS","Control Deck"],labels:["Kontrol merkezi","Akıllı araçlar","Sistem durumu","Uygulamalar","Kısayollar"],base:"#182f3b",accent:"#55c6ee"}];
const makeSlot=(n,x,y,w,h,type)=>({n:n,x:clamp(x,0,.92),y:clamp(y,0,.92),w:clamp(w,.08,.96),h:clamp(h,.06,.92),type:type||'widget'});
const layoutFamilies=[l=>[makeSlot(l[0],.035,.04,.93,.09,'menu'),makeSlot(l[1],.035,.17,.60,.48,'image'),makeSlot(l[2],.67,.17,.295,.22,'widget'),makeSlot(l[3],.67,.43,.295,.22,'shelf'),makeSlot(l[4],.035,.72,.93,.23,'shelf')],
l=>[makeSlot(l[0],.03,.04,.20,.90,'menu'),makeSlot(l[1],.27,.06,.69,.40,'image'),makeSlot(l[2],.27,.51,.32,.18,'shelf'),makeSlot(l[3],.64,.51,.32,.18,'widget'),makeSlot(l[4],.27,.75,.69,.18,'shelf')],
l=>[makeSlot(l[0],.04,.04,.92,.10,'text'),makeSlot(l[1],.04,.20,.92,.38,'image'),makeSlot(l[2],.04,.64,.285,.25,'shelf'),makeSlot(l[3],.357,.64,.285,.25,'shelf'),makeSlot(l[4],.674,.64,.286,.25,'shelf')],
l=>[makeSlot(l[0],.04,.04,.92,.12,'menu'),makeSlot(l[1],.04,.22,.44,.62,'image'),makeSlot(l[2],.53,.22,.43,.18,'widget'),makeSlot(l[3],.53,.45,.43,.18,'shelf'),makeSlot(l[4],.53,.68,.43,.16,'button')],
l=>[makeSlot(l[0],.04,.04,.92,.09,'text'),makeSlot(l[1],.04,.18,.28,.66,'shelf'),makeSlot(l[2],.36,.18,.28,.66,'shelf'),makeSlot(l[3],.68,.18,.28,.30,'widget'),makeSlot(l[4],.68,.54,.28,.30,'menu')],
l=>[makeSlot(l[0],.04,.05,.43,.28,'clock'),makeSlot(l[1],.53,.05,.43,.28,'weather'),makeSlot(l[2],.04,.40,.43,.24,'prayer'),makeSlot(l[3],.53,.40,.43,.24,'calendar'),makeSlot(l[4],.04,.72,.92,.20,'shelf')],
l=>[makeSlot(l[0],.04,.04,.92,.08,'menu'),makeSlot(l[1],.04,.17,.92,.29,'shelf'),makeSlot(l[2],.04,.52,.44,.32,'image'),makeSlot(l[3],.52,.52,.44,.14,'widget'),makeSlot(l[4],.52,.70,.44,.14,'button')],
l=>[makeSlot(l[0],.25,.04,.50,.13,'text'),makeSlot(l[1],.04,.24,.28,.52,'image'),makeSlot(l[2],.36,.24,.28,.52,'image'),makeSlot(l[3],.68,.24,.28,.52,'image'),makeSlot(l[4],.04,.82,.92,.12,'shelf')],
l=>[makeSlot(l[0],.04,.04,.92,.12,'text'),makeSlot(l[1],.04,.22,.58,.52,'image'),makeSlot(l[2],.67,.22,.29,.22,'widget'),makeSlot(l[3],.67,.50,.29,.24,'button'),makeSlot(l[4],.04,.80,.92,.14,'shelf')],
l=>[makeSlot(l[0],.04,.04,.92,.08,'menu'),makeSlot(l[1],.04,.17,.44,.66,'image'),makeSlot(l[2],.53,.17,.43,.20,'shelf'),makeSlot(l[3],.53,.42,.43,.18,'shelf'),makeSlot(l[4],.53,.65,.43,.18,'widget')],
l=>[makeSlot(l[0],.04,.04,.92,.09,'menu'),makeSlot(l[1],.04,.18,.92,.42,'image'),makeSlot(l[2],.04,.65,.20,.22,'shelf'),makeSlot(l[3],.28,.65,.20,.22,'shelf'),makeSlot(l[4],.52,.65,.44,.22,'shelf')],
l=>[makeSlot(l[0],.04,.04,.18,.90,'menu'),makeSlot(l[1],.27,.05,.68,.25,'image'),makeSlot(l[2],.27,.36,.32,.22,'widget'),makeSlot(l[3],.64,.36,.31,.22,'calendar'),makeSlot(l[4],.27,.64,.68,.28,'shelf')],
l=>[makeSlot(l[0],.04,.04,.92,.10,'menu'),makeSlot(l[1],.04,.20,.22,.62,'app'),makeSlot(l[2],.30,.20,.22,.62,'app'),makeSlot(l[3],.56,.20,.18,.62,'app'),makeSlot(l[4],.78,.20,.18,.62,'app')],
l=>[makeSlot(l[0],.04,.04,.92,.10,'text'),makeSlot(l[1],.04,.19,.62,.44,'image'),makeSlot(l[2],.71,.19,.25,.20,'widget'),makeSlot(l[3],.71,.44,.25,.19,'shelf'),makeSlot(l[4],.04,.70,.92,.22,'shelf')],
l=>[makeSlot(l[0],.04,.04,.92,.08,'menu'),makeSlot(l[1],.04,.17,.92,.18,'shelf'),makeSlot(l[2],.04,.42,.28,.42,'image'),makeSlot(l[3],.36,.42,.28,.42,'image'),makeSlot(l[4],.68,.42,.28,.42,'image')],
l=>[makeSlot(l[0],.04,.04,.92,.10,'text'),makeSlot(l[1],.04,.19,.44,.64,'image'),makeSlot(l[2],.53,.19,.43,.18,'widget'),makeSlot(l[3],.53,.42,.43,.18,'shelf'),makeSlot(l[4],.53,.65,.43,.18,'button')],
l=>[makeSlot(l[0],.04,.04,.92,.08,'menu'),makeSlot(l[1],.04,.17,.28,.66,'shelf'),makeSlot(l[2],.36,.17,.60,.30,'image'),makeSlot(l[3],.36,.53,.28,.30,'widget'),makeSlot(l[4],.68,.53,.28,.30,'shelf')],
l=>[makeSlot(l[0],.04,.04,.92,.09,'text'),makeSlot(l[1],.04,.18,.92,.28,'image'),makeSlot(l[2],.04,.53,.20,.30,'widget'),makeSlot(l[3],.28,.53,.20,.30,'widget'),makeSlot(l[4],.52,.53,.44,.30,'shelf')],
l=>[makeSlot(l[0],.04,.04,.92,.10,'menu'),makeSlot(l[1],.04,.19,.44,.27,'widget'),makeSlot(l[2],.53,.19,.43,.27,'widget'),makeSlot(l[3],.04,.53,.44,.34,'shelf'),makeSlot(l[4],.53,.53,.43,.34,'shelf')],
l=>[makeSlot(l[0],.04,.04,.92,.08,'text'),makeSlot(l[1],.04,.17,.28,.66,'image'),makeSlot(l[2],.36,.17,.28,.66,'image'),makeSlot(l[3],.68,.17,.28,.30,'widget'),makeSlot(l[4],.68,.53,.28,.30,'shelf')]];
function buildLayout(groupIndex,variant){
 const group=templateGroups[groupIndex];
 const family=layoutFamilies[groupIndex]||layoutFamilies[groupIndex%layoutFamilies.length];
 const base=family(group.labels);
 const modes=[
  p=>({x:p.x,y:p.y,w:p.w,h:p.h}),
  p=>({x:1-p.x-p.w,y:p.y,w:p.w,h:p.h}),
  p=>({x:p.x,y:1-p.y-p.h,w:p.w,h:p.h}),
  p=>({x:p.x+(p.w*.07),y:p.y+(p.h*.07),w:p.w*.86,h:p.h*.86}),
  (p,i)=>({x:clamp(p.x+(i%2?.025:-.015),0,1-p.w*.94),y:clamp(p.y+(i%2?-.012:.018),0,1-p.h*.94),w:p.w*(i%2?.94:1.035),h:p.h*(i%2?1.04:.93)})
 ];
 return base.map((p,i)=>{const q=modes[variant](p,i);return makeSlot(p.n,clamp(q.x,0,1-q.w),clamp(q.y,0,1-q.h),q.w,q.h,p.type)});
}
const templates=templateGroups.flatMap((group,g)=>group.names.map((name,v)=>({id:'layout-'+g+'-'+v,name:name,category:group.category,palette:{base:group.base,accent:group.accent},slots:buildLayout(g,v)})));

let chosenTemplate=null;
function renderTemplateCards(hostId,categoryId){
 const host=$(hostId);if(!host)return;host.innerHTML='';
 const category=$(categoryId).value;
 const query=hostId==='addTemplateCards'?($('addTemplateSearch').value||'').trim().toLocaleLowerCase('tr-TR'):'';
 const filtered=templates.filter(t=>(category==='all'||t.category===category)&&(!query||(t.name+' '+t.category).toLocaleLowerCase('tr-TR').includes(query)));
 if(hostId==='addTemplateCards')$('addTemplateCount').textContent=filtered.length+' şablon bulundu · '+templates.length+' toplam';
 filtered.forEach(t=>{
  const b=document.createElement('button');b.type='button';b.className='templateCard'+(chosenTemplate?.id===t.id?' active':'');
  const preview=document.createElement('div');preview.className='templatePreview';
  t.slots.forEach((s,i)=>{const block=document.createElement('i');block.style.left=(s.x*100)+'%';block.style.top=(s.y*100)+'%';block.style.width=(s.w*100)+'%';block.style.height=(s.h*100)+'%';block.style.background=i===0?'linear-gradient(145deg,#8068d8,#405d88)':(i%2?'linear-gradient(145deg,#536b91,#263b59)':'linear-gradient(145deg,#347f8c,#263b59)');preview.appendChild(block)});
  const meta=document.createElement('div');meta.className='templateMeta';meta.innerHTML='<b>'+t.name+'</b><span>'+t.slots.length+' yuva</span>';
  const small=document.createElement('small');small.textContent=t.category+' · Düzen '+(templates.indexOf(t)+1);
  b.append(preview,meta,small);b.onclick=()=>{chosenTemplate=t;$('templateName').value=t.name;$('addTemplateSelected').value=t.name;renderTemplates()};
  host.appendChild(b);
 });
}
function renderTemplates(){
 renderTemplateCards('templateCards','templateCategory');
 renderTemplateCards('addTemplateCards','addTemplateCategory');
 if(chosenTemplate){$('templateName').value=chosenTemplate.name;$('addTemplateSelected').value=chosenTemplate.name}
}
$('templateCategory').onchange=renderTemplates;
$('addTemplateCategory').onchange=renderTemplates;
$('addTemplateSearch').oninput=renderTemplates;
$('templateCategory').querySelectorAll('option').forEach(option=>$('addTemplateCategory').appendChild(option.cloneNode(true)));
$('applyTemplate').onclick=()=>{
 if(!chosenTemplate){$('templateHint').textContent='Önce bir şablon seç.';return}
 if(state.items.length&&!confirm('Mevcut bileşenler bu şablonla değiştirilsin mi?'))return;
 const baseHex=chosenTemplate.palette.base,accentHex=chosenTemplate.palette.accent;const toArgb=(hex,alpha)=>{const n=parseInt(hex.replace('#',''),16);return ((alpha<<24)|(n&0xffffff))>>>0};state.items=chosenTemplate.slots.map((s,i)=>({id:'slot-'+chosenTemplate.id+'-'+i,type:s.type||'widget',title:'＋ '+s.n,action:'template-slot:'+s.n,mediaUri:'',htmlCode:'',cssCode:'',jsCode:'',x:s.x,y:s.y,w:s.w,h:s.h,color:toArgb(baseHex,238),textColor:0xfff5f7ff,fontSize:15,opacity:.96,corner:18,frameColor:toArgb(accentHex,190),frameWidth:2,shadow:12,accentColor:accentHex,motion:'soft-fade',focusScale:1.045}));
 selected=state.items[0]?.id||null;editing=true;draw();fill();schedule();
 $('templateHint').textContent=chosenTemplate.name+' uygulandı. Her yuvayı seçip türünü değiştir veya taşıyıp boyutlandır.';
if($('addTemplateHint'))$('addTemplateHint').textContent=chosenTemplate.name+' eklendi. Yuva bileşenlerini düzenleyebilirsin.';
};
$('applyAddedTemplate').onclick=()=>{
 if(!chosenTemplate){$('addTemplateHint').textContent='Önce bir hazır şablon seç.';return}
 $('applyTemplate').click();
};
$('slotApply').onclick=()=>{
 const it=state.items.find(x=>x.id===selected);if(!it)return;
 const type=$('newType').value;it.type=type;it.title='Yeni '+({app:'Uygulama',button:'Buton',link:'Bağlantı',icon:'İkon',shelf:'Raf',menu:'Menü',widget:'Widget',image:'Görsel',video:'Video',custom:'Kod bileşeni',text:'Metin',clock:'Saat',weather:'Hava durumu',prayer:'Namaz',calendar:'Takvim'}[type]||type);
 it.action='';if(type==='image'||type==='video')$('mediaTarget').value='component';editing=true;fill();draw();schedule();$('templateHint').textContent='Yuva '+it.title+' olarak ayarlandı. Başlık, hedef ve görünümü düzenleyebilirsin.';
};
const iconChoices=['🏠','📺','🎬','📡','🎵','🎮','⚙️','🔍','🔔','🌤️','🕌','📅','🕒','⭐','❤️','📁','🌐','🔗','📷','🎨','💡','🔋','📶','🌙','☀️','💬','📊','🗓️'];
function buildIconGallery(){iconChoices.forEach(glyph=>{const b=document.createElement('button');b.textContent=glyph;b.style.cssText='font-size:22px;padding:8px;background:#25364e';b.onclick=()=>{let it=state.items.find(x=>x.id===selected);if(!it){it={id:'phone-icon-'+Date.now(),type:'icon',title:glyph,action:'',mediaUri:'',x:.4,y:.4,w:.12,h:.12,color:0xff17243a,textColor:0xffffffff,fontSize:28,opacity:1,corner:12,frameColor:0,frameWidth:0,shadow:0};state.items.push(it);selected=it.id}else{it.type='icon';it.title=glyph;it.fontSize=28}fill();draw();schedule()};$('iconGallery').appendChild(b)})}

async function loadApps(){try{const apps=await (await fetch('/apps?key='+encodeURIComponent(key))).json();apps.sort((a,b)=>a.label.localeCompare(b.label,'tr'));apps.forEach(a=>{const o=document.createElement('option');o.value=a.package;o.textContent=a.label;$('appPicker').appendChild(o)})}catch(e){}}
$('mediaUpload').onchange=async()=>{const file=$('mediaUpload').files[0];if(!file)return;if(file.size>20*1024*1024){alert('Dosya 20 MB sınırını aşamaz.');return}try{const form=new FormData();form.append('media',file);form.append('media_type',file.type);const response=await fetch('/upload?key='+encodeURIComponent(key),{method:'POST',body:form});if(!response.ok)throw Error('Yükleme başarısız');const result=await response.json();if($('mediaTarget').value==='component'){const it=state.items.find(x=>x.id===selected);if(!it)throw Error('Önce bir bileşen seç');it.mediaUri=result.uri;it.type=file.type.startsWith('video/')?'video':'image';if(!it.title||it.title.startsWith('＋'))it.title=it.type==='video'?'Video':'Görsel';fill();draw();schedule();$('status').textContent='Medya bileşene aktarıldı'}else{state.backgroundUri=result.uri;state.bgX=0;state.bgY=0;state.bgW=1;state.bgH=1;draw();schedule();$('status').textContent='Arka plan TV’ye aktarıldı'}}catch(e){$('status').textContent='Medya yüklenemedi'}};
async function refreshTransferredFiles(){
 try{
  const response=await fetch('/files?key='+encodeURIComponent(key));
  if(!response.ok)throw Error('Liste alınamadı');
  const files=await response.json(),list=$('fileTransferList');list.replaceChildren();
  if(!files.length){list.textContent='Henüz aktarılmış dosya yok.';return}
  files.forEach(file=>{
   const row=document.createElement('div');row.style.cssText='display:flex;justify-content:space-between;gap:8px;align-items:center;padding:8px 0;border-bottom:1px solid #293a53';
   const label=document.createElement('span');label.textContent=file.name+' · '+(file.size/1024/1024).toFixed(1)+' MB';label.style.cssText='overflow-wrap:anywhere;flex:1';
   const link=document.createElement('a');link.href='/file?key='+encodeURIComponent(key)+'&name='+encodeURIComponent(file.name);link.textContent='İndir';link.style.cssText='color:#8bd5ff;font-weight:700';link.download=file.name;
   row.append(label,link);list.appendChild(row);
  });
 }catch(e){$('fileTransferList').textContent='Dosya listesi alınamadı.'}
}
$('sendTransferFile').onclick=async()=>{
 const file=$('fileTransferInput').files[0];if(!file){$('fileTransferStatus').textContent='Önce bir dosya seç.';return}
 if(file.size>50*1024*1024){$('fileTransferStatus').textContent='Dosya 50 MB sınırını aşıyor.';return}
 try{
  $('fileTransferStatus').textContent='Dosya TV’ye gönderiliyor…';
  const form=new FormData();form.append('file',file);form.append('file_type',file.type);
  const response=await fetch('/file-upload?key='+encodeURIComponent(key),{method:'POST',body:form});
  const result=await response.json();if(!response.ok)throw Error(result.error||'Yükleme başarısız');
  $('fileTransferStatus').textContent='Dosya TV’ye aktarıldı: '+result.name;
  $('fileTransferInput').value='';await refreshTransferredFiles();
 }catch(e){$('fileTransferStatus').textContent=e.message||'Dosya aktarımı başarısız.'}
};
$('refreshTransferFiles').onclick=refreshTransferredFiles;
$('bgColor').oninput=()=>{state.background=parseInt($('bgColor').value.slice(1),16)|0xff000000;draw();schedule()};
$('preset').onchange=()=>{const v=$('preset').value;Object.assign(state,v==='full'?{bgX:0,bgY:0,bgW:1,bgH:1}:v==='wide'?{bgX:.08,bgY:.12,bgW:.84,bgH:.76}:{bgX:.25,bgY:.25,bgW:.5,bgH:.5});fill();schedule()};
['bgX','bgY','bgW','bgH'].forEach(id=>$(id).oninput=()=>{state[id]=num(id);schedule()});
(async()=>{initStudioTabs();renderTemplates();buildIconGallery();await loadApps();await refresh();await refreshTransferredFiles();setInterval(refresh,1200);setInterval(refreshTransferredFiles,10000)})();
</script></body></html>
""".trimIndent()
}
