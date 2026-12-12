package com.hayalos.launcher

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * SU local-model bridge.
 *
 * The interaction pattern is adapted from the open-source Jarvis Android assistant:
 * a provider-neutral conversation, explicit tool descriptions, and local execution of
 * model-requested actions. This implementation speaks Ollama's native /api/chat protocol
 * and deliberately accepts only private-network HTTP endpoints; no paid API key is used.
 */
internal object SuLocalAi {
    data class Decision(
        val reply: String,
        val action: String = "",
        val target: String = ""
    )

    fun isPrivateEndpoint(raw: String): Boolean = runCatching {
        val uri = URL(raw.trim().trimEnd('/'))
        if (uri.protocol != "http" || uri.userInfo != null || uri.query != null || uri.ref != null) return@runCatching false
        val host = uri.host.lowercase(Locale.ROOT)
        if (host == "localhost") return@runCatching true
        val octets = host.split('.').map { it.toIntOrNull() ?: return@runCatching false }
        if (octets.size != 4 || octets.any { it !in 0..255 }) return@runCatching false
        val a = octets[0]
        val b = octets[1]
        (a == 10) || (a == 127) || (a == 192 && b == 168) ||
            (a == 172 && b in 16..31)
    }.getOrDefault(false)

    fun testConnection(baseUrl: String, model: String): String {
        require(isPrivateEndpoint(baseUrl)) {
            "Güvenlik için yalnızca ev/yerel ağdaki Ollama adresi kullanılabilir (ör. http://192.168.1.20:11434)."
        }
        val root = baseUrl.trim().trimEnd('/')
        val connection = (URL("$root/api/tags").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 7000
            readTimeout = 10000
        }
        try {
            val code = connection.responseCode
            val body = (if (code in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) error("Ollama bağlantısı başarısız (HTTP $code).")
            val models = JSONObject(body).optJSONArray("models") ?: JSONArray()
            val found = (0 until models.length()).any { i ->
                val name = models.optJSONObject(i)?.optString("name").orEmpty()
                name == model || name.substringBefore(':') == model.substringBefore(':')
            }
            if (!found) error("Ollama'ya ulaşıldı ancak '$model' modeli kurulu değil. Önce Ollama'da modeli indirin.")
            return "Ollama bağlantısı başarılı. $model hazır."
        } finally {
            connection.disconnect()
        }
    }

    fun decide(
        baseUrl: String,
        model: String,
        prompt: String,
        appNames: List<String>,
        contentNames: List<String>
    ): Decision {
        require(isPrivateEndpoint(baseUrl)) {
            "SU için yerel Ollama adresini gir. Örnek: http://192.168.1.20:11434"
        }
        require(model.isNotBlank()) { "Ollama model adını gir." }

        val apps = appNames.distinct().take(100).joinToString(" • ")
        val contents = contentNames.distinct().take(100).joinToString(" • ")
        val system = """
            Sen HayalOS TV arayüzündeki SU adlı Türkçe akıllı asistansın.
            Kullanıcıyla doğal, kısa ve anlaşılır Türkçe konuş.
            HayalOS üzerinde işlem yaparken yalnızca aşağıdaki araçları kullan:
            open_app: yüklü uygulama açmak için. name alanına listedeki uygulama adını ver.
            open_tv_content: Android TV tarafından paylaşılan bir programı açmak için. title alanına listedeki tam adı ver.
            open_page: HayalOS sayfası açmak için; page yalnızca home, apps, settings, games veya store olabilir.
            open_system_settings: Wi-Fi, Bluetooth, ses, ekran, uygulamalar, bildirimler veya genel Android ayarlarını açmak için.
            open_app_settings: Yüklü bir uygulamanın Android uygulama bilgisi/izin ekranını açmak için; package alanında listelenen paket adını kullan.
            set_volume: Medya ses düzeyini yüzde 0-100 arasında ayarlamak için.
            Bir uygulama/içerik/sistem ayarı isteğinde uygun aracı çağır; yalnızca "açılıyor" diye yazıp aracı çağırmadan işlem yaptığını iddia etme.
            Wi-Fi ve Bluetooth gibi korumalı sistem anahtarlarını zorla değiştirmeye çalışma; yalnızca Android ayar ekranını aç.
            Listede bulunmayan içeriği varmış gibi gösterme. Belirsiz eşleşmede kullanıcıya netleştirici soru sor.
            Yüklü uygulamalar: $apps
            Android TV tarafından paylaşılan içerikler: $contents
            Araç gerektirmeyen sorulara bilgini kullanarak yanıt ver. Gerçek zamanlı bilgiye erişimin olmadığını gerektiğinde belirt.
            Sistem ayarlarını, satın alma/ödeme işlemlerini veya uygulama kaldırma gibi riskli işlemleri kullanıcı onayı olmadan yapma.
        """.trimIndent()

        val tools = JSONArray().apply {
            put(tool("open_app", "Cihazda yüklü bir uygulamayı aç.", obj("name" to prop("string", "Açılacak uygulamanın listedeki adı.")), "name"))
            put(tool("open_tv_content", "Android TV tarafından paylaşılan programı aç.", obj("title" to prop("string", "Katalogdaki içeriğin adı.")), "title"))
            put(tool("open_page", "HayalOS içinde bir sayfaya git.", obj("page" to JSONObject().put("type", "string").put("enum", JSONArray(listOf("home", "apps", "settings", "games", "store")))), "page"))
            put(tool("open_system_settings", "Android sistem ayarlarının ilgili bölümünü aç.", obj("section" to JSONObject().put("type", "string").put("enum", JSONArray(listOf("wifi", "bluetooth", "sound", "display", "apps", "notifications", "do_not_disturb", "all")))), "section"))
            put(tool("open_app_settings", "Yüklü uygulamanın Android uygulama bilgisi ve izinlerini aç.", obj("package" to prop("string", "Yüklü uygulamanın tam paket adı.")), "package"))
            put(tool("set_volume", "Medya ses düzeyini 0 ile 100 arasında ayarla.", obj("percent" to JSONObject().put("type", "integer").put("minimum", 0).put("maximum", 100)), "percent"))
        }

        val messages = JSONArray()
            .put(JSONObject().put("role", "system").put("content", system))
            .put(JSONObject().put("role", "user").put("content", prompt))
        val request = JSONObject()
            .put("model", model.trim())
            .put("stream", false)
            .put("messages", messages)
            .put("tools", tools)
            .put("options", JSONObject().put("temperature", 0.2).put("num_predict", 320))

        val response = postChat(baseUrl.trim().trimEnd('/') + "/api/chat", request)
        val message = response.optJSONObject("message") ?: error("Ollama geçerli bir yanıt döndürmedi.")
        val calls = message.optJSONArray("tool_calls")
        if (calls != null && calls.length() > 0) {
            val call = calls.optJSONObject(0) ?: error("Asistan komutu okunamadı.")
            val fn = call.optJSONObject("function") ?: error("Asistan araç çağrısı eksik.")
            val args = fn.optJSONObject("arguments") ?: runCatching {
                JSONObject(fn.optString("arguments", "{}"))
            }.getOrDefault(JSONObject())
            return when (fn.optString("name")) {
                "open_app" -> Decision("Uygulama açılıyor.", "open_app", args.optString("name"))
                "open_tv_content" -> Decision("İçerik açılıyor.", "open_tv_content", args.optString("title"))
                "open_page" -> Decision("Sayfa açılıyor.", "open_page", args.optString("page"))
                "open_system_settings" -> Decision("Android ayarları açılıyor.", "open_system_settings", args.optString("section"))
                "open_app_settings" -> Decision("Uygulama ayarları açılıyor.", "open_app_settings", args.optString("package"))
                "set_volume" -> Decision("Medya sesi ayarlanıyor.", "set_volume", args.optInt("percent", -1).toString())
                else -> Decision("Bu işlem SU tarafından desteklenmiyor.")
            }
        }
        return Decision(message.optString("content").ifBlank { "Şu anda yanıt oluşturamadım. Bir kez daha deneyebilir misin?" })
    }

    private fun postChat(endpoint: String, body: JSONObject): JSONObject {
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 8000
            readTimeout = 120000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }
        try {
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val response = (if (code in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val detail = runCatching { JSONObject(response).optString("error") }.getOrDefault("")
                error(detail.ifBlank { "Ollama isteği başarısız (HTTP $code)." })
            }
            return JSONObject(response)
        } finally {
            connection.disconnect()
        }
    }

    private fun prop(type: String, description: String) =
        JSONObject().put("type", type).put("description", description)

    private fun obj(vararg fields: Pair<String, JSONObject>) = JSONObject().apply {
        put("type", "object")
        put("properties", JSONObject().apply { fields.forEach { put(it.first, it.second) } })
        put("additionalProperties", false)
    }

    private fun tool(name: String, description: String, parameters: JSONObject, required: String) =
        JSONObject().put("type", "function").put(
            "function",
            JSONObject().put("name", name).put("description", description)
                .put("parameters", parameters.put("required", JSONArray().put(required)))
        )
}
