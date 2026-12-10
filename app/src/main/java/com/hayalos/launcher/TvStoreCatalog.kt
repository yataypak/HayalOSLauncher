package com.hayalos.launcher

import android.content.Context
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class TvStoreApk(
    val name: String,
    val abi: String,
    val url: String,
    val size: Long
)

data class TvStoreVersion(
    val tag: String,
    val date: String,
    val apks: List<TvStoreApk> = emptyList(),
    val notes: String = ""
) {
    fun compatibleApk(): TvStoreApk? {
        val byAbi = apks.associateBy { it.abi.lowercase(Locale.ROOT) }
        Build.SUPPORTED_ABIS.forEach { abi ->
            byAbi[abi.lowercase(Locale.ROOT)]?.let { return it }
        }
        return byAbi["universal"] ?: byAbi["any"]
    }
}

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
    val apks: List<TvStoreApk>,
    val versionCode: Long = 0L,
    val maker: String = "",
    val description: String = "",
    val license: String = "",
    val bannerUrl: String = "",
    val topics: List<String> = emptyList(),
    val releases: List<TvStoreVersion> = emptyList(),
    val minSdk: Int = 0
) {
    fun compatibleApk(): TvStoreApk? {
        val byAbi = apks.associateBy { it.abi.lowercase(Locale.ROOT) }
        Build.SUPPORTED_ABIS.forEach { abi ->
            byAbi[abi.lowercase(Locale.ROOT)]?.let { return it }
        }
        return byAbi["universal"] ?: byAbi["any"]
    }

    fun storeKind(): String {
        val markers = (topics + category + name + packageName + repo).map { it.lowercase(Locale.ROOT) }
        return when {
            markers.any { it.contains("launcher") || it.contains("home screen") } -> "Launcher"
            markers.any { it.contains("game") || it.contains("gaming") } -> "Oyun"
            else -> "Uygulama"
        }
    }
}

data class TvStoreGitHubFeedback(
    val author: String,
    val issueTitle: String,
    val body: String,
    val createdAt: String
)

data class TvStoreGitHubStats(
    val stars: Int,
    val downloads: Long,
    val feedback: List<TvStoreGitHubFeedback>
)

data class TvStoreSourcePreset(
    val id: String,
    val name: String,
    val description: String,
    val url: String,
    val catalogJson: Boolean
)

/** HayStore içinde görüntülenen, doğrudan JSON uygulama kataloğu kaynakları. */
val TvStoreSourcePresets = listOf(
    TvStoreSourcePreset(
        "openshelf",
        "Open Shelf • Android TV",
        "Android TV uyumlu uygulamalar HayStore içinde listelenir ve mağaza ekranından indirilir.",
        "https://raw.githubusercontent.com/wingedpanther/openshelf/main/app/src/main/assets/catalog.json",
        true
    )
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
                val topicsArray = item.optJSONArray("topics") ?: JSONArray()
                val topics = (0 until topicsArray.length()).mapNotNull { topicsArray.optString(it).takeIf(String::isNotBlank) }
                val releasesArray = item.optJSONArray("releases") ?: JSONArray()
                val releases = (0 until releasesArray.length()).mapNotNull { releaseIndex ->
                    val release = releasesArray.optJSONObject(releaseIndex) ?: return@mapNotNull null
                    val tag = release.optString("tag").ifBlank { return@mapNotNull null }
                    val releaseApkArray = release.optJSONArray("apks") ?: JSONArray()
                    val releaseApks = (0 until releaseApkArray.length()).mapNotNull { apkIndex ->
                        val apk = releaseApkArray.optJSONObject(apkIndex) ?: return@mapNotNull null
                        val link = apk.optString("url")
                        val parsedLink = runCatching { android.net.Uri.parse(link) }.getOrNull()
                        if (parsedLink?.scheme?.equals("https", true) != true || parsedLink.host.isNullOrBlank() ||
                            parsedLink.userInfo != null || parsedLink.fragment != null) return@mapNotNull null
                        TvStoreApk(
                            apk.optString("name").ifBlank { apk.optString("fileName") },
                            apk.optString("abi", "any"), link, apk.optLong("size")
                        )
                    }
                    TvStoreVersion(tag, release.optString("date"), releaseApks,
                        release.optString("notes", release.optString("body")))
                }
                TvStoreCatalogApp(
                    id = item.optString("id"),
                    repo = item.optString("repo"),
                    name = item.optString("name", "Adsız uygulama"),
                    packageName = item.optString("package"),
                    versionName = item.optString("versionName", item.optString("version")),
                    summary = item.optString("note", item.optString("desc")),
                    category = item.optString("room", "Diğer"),
                    stars = item.optInt("stars"),
                    downloads = item.optLong("downloads"),
                    iconUrl = art?.optString("icon").orEmpty(),
                    certificateSha256 = item.optString("certSha256").lowercase(Locale.ROOT),
                    apks = apks,
                    versionCode = item.optLong("versionCode"),
                    maker = item.optString("maker"),
                    description = item.optString("desc", item.optString("note")),
                    license = item.optString("licence"),
                    bannerUrl = art?.optString("banner").orEmpty(),
                    topics = topics,
                    releases = releases,
                    minSdk = item.optInt("minSdk")
                )
            }.distinctBy { it.packageName.ifBlank { it.id }.lowercase(Locale.ROOT) }
            if (parsedApps.isEmpty()) error("Bu katalogda desteklenen ve indirilebilir uygulama bulunamadı.")
            return parsedApps
        } finally {
            connection.disconnect()
        }
    }

    /** Seçilen geliştiricinin gerçek GitHub sürümlerini ve APK varlıklarını getirir. */
    fun loadGitHubReleases(repo: String): List<TvStoreVersion> {
        if (!repo.matches(Regex("^[A-Za-z0-9_.-]{1,100}/[A-Za-z0-9_.-]{1,100}$"))) return emptyList()
        val body = githubGet("https://api.github.com/repos/$repo/releases?per_page=20") ?: return emptyList()
        val array = runCatching { JSONArray(body) }.getOrNull() ?: return emptyList()
        return (0 until array.length()).mapNotNull { index ->
            val release = array.optJSONObject(index) ?: return@mapNotNull null
            val tag = release.optString("tag_name").ifBlank { release.optString("name") }
            if (tag.isBlank()) return@mapNotNull null
            val assets = release.optJSONArray("assets") ?: JSONArray()
            val apks = (0 until assets.length()).mapNotNull { assetIndex ->
                val asset = assets.optJSONObject(assetIndex) ?: return@mapNotNull null
                val name = asset.optString("name")
                val url = asset.optString("browser_download_url")
                if (!name.endsWith(".apk", true) || !url.startsWith("https://", true)) return@mapNotNull null
                TvStoreApk(name, detectAbi(name), url, asset.optLong("size"))
            }
            TvStoreVersion(tag, release.optString("published_at").take(10), apks, release.optString("body"))
        }.filter { it.apks.isNotEmpty() }
    }

    /** GitHub deposunun yıldızlarını, yayın APK indirmelerini ve gerçek issue yorumlarını getirir. */
    fun loadGitHubStats(repo: String): TvStoreGitHubStats? {
        if (!repo.matches(Regex("^[A-Za-z0-9_.-]{1,100}/[A-Za-z0-9_.-]{1,100}$"))) return null
        val repository = githubGet("https://api.github.com/repos/$repo")?.let {
            runCatching { JSONObject(it) }.getOrNull()
        } ?: return null
        val stars = repository.optInt("stargazers_count")
        val releases = githubGet("https://api.github.com/repos/$repo/releases?per_page=100")
            ?.let { runCatching { JSONArray(it) }.getOrNull() }
        var downloads = 0L
        if (releases != null) {
            for (i in 0 until releases.length()) {
                val assets = releases.optJSONObject(i)?.optJSONArray("assets") ?: continue
                for (j in 0 until assets.length()) {
                    val asset = assets.optJSONObject(j) ?: continue
                    if (asset.optString("name").endsWith(".apk", true)) {
                        downloads += asset.optLong("download_count").coerceAtLeast(0L)
                    }
                }
            }
        }
        val issues = githubGet("https://api.github.com/repos/$repo/issues?state=all&per_page=20&sort=comments&direction=desc")
            ?.let { runCatching { JSONArray(it) }.getOrNull() }
        val feedback = mutableListOf<TvStoreGitHubFeedback>()
        if (issues != null) {
            for (i in 0 until issues.length()) {
                if (feedback.size >= 12) break
                val issue = issues.optJSONObject(i) ?: continue
                if (issue.has("pull_request")) continue
                val commentsUrl = issue.optString("comments_url")
                if (issue.optInt("comments") <= 0 || !commentsUrl.startsWith("https://api.github.com/repos/$repo/")) continue
                val comments = githubGet(commentsUrl)?.let { runCatching { JSONArray(it) }.getOrNull() } ?: continue
                for (j in 0 until comments.length()) {
                    if (feedback.size >= 12) break
                    val comment = comments.optJSONObject(j) ?: continue
                    val body = comment.optString("body").trim()
                    if (body.length < 3) continue
                    feedback += TvStoreGitHubFeedback(
                        author = comment.optJSONObject("user")?.optString("login").orEmpty().ifBlank { "GitHub kullanıcısı" },
                        issueTitle = issue.optString("title").ifBlank { "Geri bildirim" },
                        body = body.take(900),
                        createdAt = comment.optString("created_at").take(10)
                    )
                }
            }
        }
        return TvStoreGitHubStats(stars, downloads, feedback)
    }

    /** Açık kaynak depolarında yayınlanan ekran görüntülerini bulur; bulunamazsa boş döner. */
    fun loadScreenshots(repo: String): List<String> {
        if (!repo.matches(Regex("^[A-Za-z0-9_.-]{1,100}/[A-Za-z0-9_.-]{1,100}$"))) return emptyList()
        val roots = listOf(
            "fastlane/metadata/android/en-US/images",
            "metadata/en-US/images",
            "fastlane/metadata/android/tr-TR/images",
            "metadata/tr-TR/images"
        )
        for (root in roots) {
            val listing = githubGet("https://api.github.com/repos/$repo/contents/$root") ?: continue
            val entries = runCatching { JSONArray(listing) }.getOrNull() ?: continue
            val imageUrls = mutableListOf<String>()
            val folders = mutableListOf<String>()
            for (index in 0 until entries.length()) {
                val entry = entries.optJSONObject(index) ?: continue
                val name = entry.optString("name")
                val type = entry.optString("type")
                val download = entry.optString("download_url")
                if (type == "dir" && (name.contains("screenshot", true) || name.contains("tv", true))) {
                    folders += "$root/$name"
                } else if (type == "file" && isImageFile(name) && download.startsWith("https://", true)) {
                    imageUrls += download
                }
            }
            for (folder in folders.take(3)) {
                val nested = githubGet("https://api.github.com/repos/$repo/contents/$folder") ?: continue
                val images = runCatching { JSONArray(nested) }.getOrNull() ?: continue
                for (index in 0 until images.length()) {
                    val entry = images.optJSONObject(index) ?: continue
                    val name = entry.optString("name")
                    val download = entry.optString("download_url")
                    if (entry.optString("type") == "file" && isImageFile(name) && download.startsWith("https://", true)) {
                        imageUrls += download
                    }
                }
                if (imageUrls.size >= 10) break
            }
            if (imageUrls.isNotEmpty()) return imageUrls.distinct().take(10)
        }
        return emptyList()
    }

    private fun githubGet(address: String): String? {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            connectTimeout = 7000
            readTimeout = 10000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            setRequestProperty("User-Agent", "HayalOS-HayStore/1.0")
        }
        return try {
            val code = connection.responseCode
            if (code !in 200..299 || !connection.url.host.equals("api.github.com", true)) return null
            connection.inputStream.bufferedReader().use { it.readText().take(3 * 1024 * 1024) }
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }

    private fun detectAbi(fileName: String): String {
        val value = fileName.lowercase(Locale.ROOT)
        return when {
            value.contains("arm64") || value.contains("aarch64") -> "arm64-v8a"
            value.contains("armeabi") || value.contains("armv7") || value.contains("arm32") -> "armeabi-v7a"
            value.contains("x86_64") || value.contains("amd64") -> "x86_64"
            Regex("(^|[^a-z])x86([^_a-z0-9]|$)").containsMatchIn(value) -> "x86"
            else -> "universal"
        }
    }

    private fun isImageFile(name: String): Boolean =
        name.endsWith(".png", true) || name.endsWith(".jpg", true) ||
            name.endsWith(".jpeg", true) || name.endsWith(".webp", true)
}

fun storeCategoryLabel(raw: String): String {
    val key = raw.trim().lowercase(Locale.ROOT).replace('_', ' ')
    return when (key) {
        "vpn & network", "vpn and network" -> "VPN ve Ağ"
        "files & downloads", "files and downloads" -> "Dosya ve İndirme"
        "streaming" -> "Yayın"
        "video" -> "Video"
        "reading" -> "Okuma"
        "games", "game" -> "Oyunlar"
        "internet" -> "İnternet"
        "security" -> "Güvenlik"
        "system" -> "Sistem"
        "multimedia" -> "Çoklu Ortam"
        "productivity" -> "Verimlilik"
        "communication" -> "İletişim"
        "social" -> "Sosyal"
        "navigation" -> "Navigasyon"
        "education" -> "Eğitim"
        "development" -> "Geliştirme"
        "connectivity" -> "Bağlantı"
        "personalization" -> "Kişiselleştirme"
        "science" -> "Bilim"
        "health" -> "Sağlık"
        "finance" -> "Finans"
        "shopping" -> "Alışveriş"
        "weather" -> "Hava Durumu"
        "news" -> "Haber"
        "launchers", "launcher" -> "Başlatıcılar"
        "games", "game" -> "Oyunlar"
        "tools", "utilities" -> "Araçlar"
        "ai", "artificial intelligence" -> "Yapay Zekâ"
        "video players", "video player" -> "Video Oynatıcıları"
        "chat & social", "chat and social" -> "Sohbet ve Sosyal"
        "browsers", "browser" -> "Tarayıcılar"
        "screensavers", "screen savers" -> "Ekran Koruyucular"
        "smart home" -> "Akıllı Ev"
        "app stores", "app store" -> "Uygulama Mağazaları"
        "photos", "photo" -> "Fotoğraf"
        "other", "others" -> "Diğer"
        "ai & machine learning", "machine learning" -> "Yapay Zekâ ve Makine Öğrenimi"
        "finance & business", "business" -> "Finans ve İş"
        "maps & navigation", "maps and navigation" -> "Harita ve Navigasyon"
        "customization", "personalisation" -> "Kişiselleştirme"
        else -> raw.trim().ifBlank { "Diğer" }
    }
}
