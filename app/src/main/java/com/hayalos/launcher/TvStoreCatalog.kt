package com.hayalos.launcher

import android.content.Context
import android.os.Build
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class TvStoreApk(
    val name: String,
    val abi: String,
    val url: String,
    val size: Long
)

data class TvStoreCatalogApp(
    val id: String,
    val repo: String,
    val name: String,
    val packageName: String,
    val versionName: String,
    val summary: String,
    val category: String,
    val stars: Int,
    val downloads: Long,
    val iconUrl: String,
    val certificateSha256: String,
    val apks: List<TvStoreApk>
) {
    fun compatibleApk(): TvStoreApk? {
        val byAbi = apks.associateBy { it.abi.lowercase() }
        Build.SUPPORTED_ABIS.forEach { abi ->
            byAbi[abi.lowercase()]?.let { return it }
        }
        return byAbi["universal"] ?: byAbi["any"] ?: apks.firstOrNull()
    }
}

data class TvStoreSourcePreset(
    val id: String,
    val name: String,
    val description: String,
    val url: String,
    val catalogJson: Boolean
)

/** Yalnızca uygulama geliştiricilerinin yayınladığı APK'lara yönlendiren, açık katalog kaynakları. */
val TvStoreSourcePresets = listOf(
    TvStoreSourcePreset(
        "openshelf",
        "Open Shelf • Android TV",
        "TV desteği doğrulanmış açık kaynak uygulamalar; APK'lar proje GitHub sürümlerinden gelir.",
        "https://raw.githubusercontent.com/wingedpanther/openshelf/main/app/src/main/assets/catalog.json",
        true
    ),
    TvStoreSourcePreset(
        "openapk",
        "OpenAPK TV",
        "TV uygulamalarını GitHub sürümlerinden listeler; kaynak imzası kontrolü uygular.",
        "https://openapktv.com/en/apps",
        false
    ),
    TvStoreSourcePreset(
        "fdroid",
        "F-Droid",
        "Özgür ve açık kaynak Android uygulamaları için resmî depo.",
        "https://f-droid.org/repo/",
        false
    ),
    TvStoreSourcePreset(
        "izzy",
        "IzzyOnDroid",
        "Geliştirici kaynaklarından derlenen, imzalı F-Droid uyumlu açık kaynak depo kataloğu.",
        "https://apt.izzysoft.de/fdroid/repo/",
        false
    ),
    TvStoreSourcePreset(
        "foss-tv",
        "FOSS TV • Android TV deposu",
        "Android TV için özel olarak seçilmiş 56 özgür uygulamayı ve F-Droid depo projesini incele.",
        "https://github.com/Digitalito/foss-tv",
        false
    ),

)

object TvStoreCatalog {
    fun load(context: Context, url: String): List<TvStoreCatalogApp> {
        require(url.startsWith("https://", ignoreCase = true)) {
            "Uygulama kataloğu için güvenli HTTPS adresi kullan."
        }
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12000
            readTimeout = 30000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "HayalOS-TV-Store/1.0")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) error("Katalog sunucusu HTTP $code yanıtı verdi.")
            if (!connection.url.protocol.equals("https", true)) error("Katalog yönlendirmesi güvenli HTTPS dışına çıktı.")
            if (connection.contentLengthLong > 10L * 1024L * 1024L) error("Katalog dosyası 10 MB sınırını aşıyor.")
            val body = connection.inputStream.bufferedReader().use { reader ->
                val output = StringBuilder()
                val buffer = CharArray(8192)
                while (true) {
                    val count = reader.read(buffer)
                    if (count < 0) break
                    if (output.length + count > 10 * 1024 * 1024) error("Katalog dosyası 10 MB sınırını aşıyor.")
                    output.append(buffer, 0, count)
                }
                output.toString()
            }
            val json = runCatching { JSONObject(body) }.getOrElse { error("Bu adres geçerli bir JSON katalog değil. Doğrudan catalog.json adresi kullan.") }
            val apps = json.optJSONArray("apps") ?: error("Bu adres desteklenen uygulama kataloğu biçiminde değil.")
            val parsedApps = (0 until apps.length()).mapNotNull { index ->
                val item = apps.optJSONObject(index) ?: return@mapNotNull null
                val apkArray = item.optJSONArray("apks") ?: return@mapNotNull null
                val apks = (0 until apkArray.length()).mapNotNull { apkIndex ->
                    val apk = apkArray.optJSONObject(apkIndex) ?: return@mapNotNull null
                    val link = apk.optString("url")
                    if (!link.startsWith("https://", true)) return@mapNotNull null
                    TvStoreApk(
                        name = apk.optString("name"),
                        abi = apk.optString("abi", "any"),
                        url = link,
                        size = apk.optLong("size")
                    )
                }
                if (apks.isEmpty()) return@mapNotNull null
                val art = item.optJSONObject("art")
                TvStoreCatalogApp(
                    id = item.optString("id"),
                    repo = item.optString("repo"),
                    name = item.optString("name", "Adsız uygulama"),
                    packageName = item.optString("package"),
                    versionName = item.optString("versionName"),
                    summary = item.optString("note", item.optString("desc")),
                    category = item.optString("room", "Diğer"),
                    stars = item.optInt("stars"),
                    downloads = item.optLong("downloads"),
                    iconUrl = art?.optString("icon").orEmpty(),
                    certificateSha256 = item.optString("certSha256").lowercase(),
                    apks = apks
                )
            }.distinctBy { it.packageName.ifBlank { it.id }.lowercase() }
            if (parsedApps.isEmpty()) error("Bu katalogda desteklenen ve indirilebilir uygulama bulunamadı.")
            return parsedApps
        } finally {
            connection.disconnect()
        }
    }
}
