package com.hayalos.launcher

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class LiveTvPluginRepository(
    val id: String,
    val name: String,
    val platform: String,
    val address: String,
    val shortCode: String,
    val description: String,
    val format: String = "",
    val providerCount: Int = 0
)

internal data class LiveTvPluginRepoInspection(
    val repository: LiveTvPluginRepository,
    val message: String,
    val discoveredRepositories: List<LiveTvPluginRepository> = emptyList()
)

/**
 * CloudStream/Nuvio depo kayıt ve manifest doğrulama katmanı.
 *
 * Bu sınıf yalnızca depo belgelerini keşfeder/doğrular ve cihazda saklar.
 * Sağlayıcı JavaScript veya CS3/DEX kodunu çalıştırmaz; bunun için ayrı,
 * lisansı ve güvenlik sınırları belirlenmiş çalışma zamanları gerekir.
 */
internal object LiveTvPluginRepositories {
    private const val PREFS = "hayalos_plugin_repositories"
    private const val KEY_REPOSITORIES = "saved_repositories"
    private const val MAX_DOCUMENT_BYTES = 4 * 1024 * 1024

    val featured: List<LiveTvPluginRepository> = listOf(
        LiveTvPluginRepository(
            "cloudstream-official", "CloudStream • Resmî depo", "CLOUDSTREAM",
            "https://raw.githubusercontent.com/recloudstream/extensions/master/repo.json",
            "cspr / 0094", "Resmî CloudStream eklenti listesi • builds/plugins.json"
        ),
        LiveTvPluginRepository(
            "cloudstream-index", "CloudStream • Topluluk dizini", "CLOUDSTREAM",
            "https://raw.githubusercontent.com/recloudstream/cs-repos/master/repos-db.json",
            "cs-repos", "GitHub ve GitLab dâhil topluluk depo adresleri dizini"
        ),
        LiveTvPluginRepository(
            "cloudstream-tr", "CloudStream • Türkçe", "CLOUDSTREAM",
            "https://raw.githubusercontent.com/Yek5353/cloudstream-extensions/main/repo.json",
            "Yek5353", "Türkçe film, dizi ve anime sağlayıcıları"
        ),
        LiveTvPluginRepository(
            "cloudstream-mega", "CloudStream • MegaRepo", "CLOUDSTREAM",
            "https://raw.githubusercontent.com/admknight/CloudstreamExtensions/master/repo.json",
            "admknight", "Geniş topluluk deposu • güncel eklenti listesi"
        ),
        LiveTvPluginRepository(
            "nuvio-tr", "Nuvio • PT Türkçe sağlayıcıları", "NUVIO JS",
            "https://raw.githubusercontent.com/ptmy53/nuvio-ptmy53/main/manifest.json",
            "ptnuvio-js", "Türkçe Nuvio JavaScript sağlayıcı manifesti"
        ),
        LiveTvPluginRepository(
            "nuvio-onrcv", "Nuvio • Türkçe sağlayıcılar", "NUVIO JS",
            "https://raw.githubusercontent.com/onrcvndev/nuvio-plugin-tr/main/manifest.json",
            "onrcvndev/nuvio-plugin-tr", "Bağımsız Türkçe Nuvio JavaScript sağlayıcıları"
        ),
        LiveTvPluginRepository(
            "nuvio-mo7", "Nuvio • Topluluk sağlayıcıları", "NUVIO JS",
            "https://raw.githubusercontent.com/mo7AmMeD64/nuvio-plugins/main/manifest.json",
            "mo7AmMeD64", "Bağımsız Nuvio JavaScript sağlayıcı deposu"
        ),
        LiveTvPluginRepository(
            "nuvio-vinicius", "Nuvio • Çoklu dil sağlayıcıları", "NUVIO JS",
            "https://raw.githubusercontent.com/viniciusss100/nuvio-plugins/main/manifest.json",
            "viniciusss100", "Topluluk tarafından paylaşılan çok dilli Nuvio sağlayıcı manifesti"
        ),
        LiveTvPluginRepository(
            "nuvio-cs3", "PT Nuvio • CloudStream CS3", "CLOUDSTREAM / CS3",
            "https://raw.githubusercontent.com/ptmy53/nuvio-ptmy53/main/repo.json",
            "ptnuvio", "Aynı topluluğun CloudStream uyumlu CS3 depo manifesti"
        ),
        LiveTvPluginRepository(
            "nuvio-cs3-list", "PT Nuvio • CS3 eklenti dizisi", "CLOUDSTREAM / CS3",
            "https://raw.githubusercontent.com/ptmy53/nuvio-ptmy53/main/plugins.json",
            "plugins.json", "CloudStream uyumlu derlenmiş CS3 eklenti listesi"
        )
    )

    fun read(context: Context): List<LiveTvPluginRepository> = runCatching {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_REPOSITORIES, "[]") ?: "[]"
        val json = JSONArray(raw)
        buildList {
            for (index in 0 until json.length()) {
                val item = json.optJSONObject(index) ?: continue
                val address = item.optString("address")
                if (address.isBlank()) continue
                add(
                    LiveTvPluginRepository(
                        id = item.optString("id").ifBlank { address.hashCode().toString() },
                        name = item.optString("name").ifBlank { address },
                        platform = item.optString("platform").ifBlank { "BİLİNMİYOR" },
                        address = address,
                        shortCode = item.optString("shortCode"),
                        description = item.optString("description"),
                        format = item.optString("format"),
                        providerCount = item.optInt("providerCount", 0)
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    fun save(context: Context, repository: LiveTvPluginRepository) {
        val merged = (read(context).filterNot { it.address.equals(repository.address, true) } +
            repository.copy(id = repository.id.ifBlank { UUID.randomUUID().toString() }))
            .takeLast(100)
        val json = JSONArray()
        merged.forEach { item ->
            json.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("platform", item.platform)
                    put("address", item.address)
                    put("shortCode", item.shortCode)
                    put("description", item.description)
                    put("format", item.format)
                    put("providerCount", item.providerCount)
                }
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_REPOSITORIES, json.toString()).apply()
    }

    fun remove(context: Context, id: String) {
        val json = JSONArray()
        read(context).filterNot { it.id == id }.forEach { item ->
            json.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("platform", item.platform)
                    put("address", item.address)
                    put("shortCode", item.shortCode)
                    put("description", item.description)
                    put("format", item.format)
                    put("providerCount", item.providerCount)
                }
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_REPOSITORIES, json.toString()).apply()
    }

    suspend fun inspect(input: String): LiveTvPluginRepoInspection = withContext(Dispatchers.IO) {
        val candidates = resolveCandidates(input)
        var lastError = "Depo bulunamadı. Tam GitHub/GitLab URL'si, manifest adresi veya kısa kod kullan."
        for (candidate in candidates.distinct()) {
            try {
                val document = fetchText(candidate)
                val parsed = inspectDocument(candidate, document)
                return@withContext parsed
            } catch (error: Exception) {
                lastError = error.message ?: lastError
            }
        }
        throw IllegalArgumentException(lastError)
    }

    private fun resolveCandidates(rawInput: String): List<String> {
        val input = rawInput.trim()
        require(input.isNotBlank()) { "Depo adresi veya kısa kod yaz." }
        require(input.length <= 2048) { "Depo adresi çok uzun." }

        val aliases = mapOf(
            "cspr" to featured.first { it.id == "cloudstream-official" }.address,
            "0094" to featured.first { it.id == "cloudstream-official" }.address,
            "ptnuvio" to featured.first { it.id == "nuvio-cs3" }.address,
            "ptnuvio-js" to featured.first { it.id == "nuvio-tr" }.address,
            "ptmy53" to featured.first { it.id == "nuvio-cs3" }.address,
            "admknight" to featured.first { it.id == "cloudstream-mega" }.address,
            "yek5353" to featured.first { it.id == "cloudstream-tr" }.address,
        )
        aliases[input.lowercase()]?.let { return listOf(it) }

        if (!input.contains("://") && input.count { it == '/' } == 1 &&
            input.split('/').all { it.matches(Regex("[A-Za-z0-9_.-]+")) }
        ) {
            val (owner, repository) = input.split('/')
            if (owner.equals("ptmy53", true) &&
                repository.equals("nuvio-plugins", true)
            ) {
                return listOf(
                    "https://raw.githubusercontent.com/ptmy53/nuvio-ptmy53/main/manifest.json",
                    "https://raw.githubusercontent.com/ptmy53/nuvio-ptmy53/main/repo.json"
                )
            }
            return githubCandidates(owner, repository)
        }

        if (!input.contains("://") && input.matches(Regex("[A-Za-z0-9_-]{3,40}"))) {
            return listOf(
                "https://cutt.ly/$input",
                "https://raw.githubusercontent.com/$input"
            )
        }

        val normalized = when {
            input.startsWith("cloudstreamrepo://", true) ->
                input.removePrefix("cloudstreamrepo://").let { "https://$it" }
            input.startsWith("github.com/", true) -> "https://$input"
            input.startsWith("gitlab.com/", true) -> "https://$input"
            else -> input
        }
        require(normalized.startsWith("https://", true)) {
            "Güvenlik için yalnızca HTTPS depo adresleri kabul edilir."
        }

        val githubBlob = Regex(
            "^https://github\\.com/([^/]+)/([^/]+)/blob/([^/]+)/(.+)$",
            RegexOption.IGNORE_CASE
        ).matchEntire(normalized)
        if (githubBlob != null) {
            val (owner, repo, branch, file) = githubBlob.destructured
            return listOf("https://raw.githubusercontent.com/$owner/$repo/$branch/$file")
        }

        val gitlabBlob = Regex(
            "^https://gitlab\\.com/(.+?)/-/blob/([^/]+)/(.+)$",
            RegexOption.IGNORE_CASE
        ).matchEntire(normalized)
        if (gitlabBlob != null) {
            val (project, branch, file) = gitlabBlob.destructured
            return listOf("https://gitlab.com/$project/-/raw/$branch/$file")
        }

        // Preserve direct raw and release-asset URLs; do not mistake them for a repository root.
        val gitlabRaw = Regex(
            "^https://gitlab\\.com/.+?/-/raw/[^/]+/.+$",
            RegexOption.IGNORE_CASE
        ).matches(normalized)
        val githubReleaseAsset = Regex(
            "^https://github\\.com/[^/]+/[^/]+/releases/download/.+$",
            RegexOption.IGNORE_CASE
        ).matches(normalized)
        if (gitlabRaw || githubReleaseAsset) return listOf(normalized)

        val uri = Uri.parse(normalized)
        val host = uri.host.orEmpty().lowercase()
        if (host == "github.com") {
            val parts = uri.pathSegments
            if (parts.size >= 2) return githubCandidates(parts[0], parts[1])
        }
        if (host == "gitlab.com") {
            val parts = uri.pathSegments
            if (parts.size >= 2 && parts.none { it == "-" }) {
                val project = parts.takeWhile { it != "-" }.joinToString("/")
                return gitlabCandidates(project)
            }
        }
        return listOf(normalized)
    }

    private fun githubCandidates(owner: String, repository: String): List<String> {
        val repo = repository.removeSuffix(".git")
        return listOf(
            "https://raw.githubusercontent.com/$owner/$repo/main/manifest.json",
            "https://raw.githubusercontent.com/$owner/$repo/main/repo.json",
            "https://raw.githubusercontent.com/$owner/$repo/main/plugins.json",
            "https://raw.githubusercontent.com/$owner/$repo/master/manifest.json",
            "https://raw.githubusercontent.com/$owner/$repo/master/repo.json",
            "https://raw.githubusercontent.com/$owner/$repo/master/plugins.json",
            "https://raw.githubusercontent.com/$owner/$repo/builds/repo.json",
            "https://raw.githubusercontent.com/$owner/$repo/builds/plugins.json"
        )
    }

    private fun gitlabCandidates(project: String): List<String> = listOf(
        "https://gitlab.com/$project/-/raw/main/manifest.json",
        "https://gitlab.com/$project/-/raw/main/repo.json",
        "https://gitlab.com/$project/-/raw/main/plugins.json",
        "https://gitlab.com/$project/-/raw/master/manifest.json",
        "https://gitlab.com/$project/-/raw/master/repo.json",
        "https://gitlab.com/$project/-/raw/master/plugins.json"
    )

    private fun fetchText(address: String): String {
        require(address.startsWith("https://", true)) { "Depo bağlantısı HTTPS olmalı." }
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 18_000
            instanceFollowRedirects = true
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json, text/plain, */*")
            setRequestProperty("User-Agent", "HayalOS-Launcher/4.4")
        }
        try {
            val code = connection.responseCode
            require(code in 200..299) { "HTTP $code: depo dosyası alınamadı." }
            val bytes = connection.inputStream.use { stream ->
                val output = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = stream.read(buffer)
                    if (read < 0) break
                    total += read
                    require(total <= MAX_DOCUMENT_BYTES) { "Depo belgesi 4 MB sınırını aşıyor." }
                    output.write(buffer, 0, read)
                }
                output.toByteArray()
            }
            return bytes.toString(Charsets.UTF_8).removePrefix("\uFEFF")
        } finally {
            connection.disconnect()
        }
    }

    private fun inspectDocument(address: String, raw: String): LiveTvPluginRepoInspection {
        val json = runCatching { JSONObject(raw) }.getOrNull()
        val array = runCatching { JSONArray(raw) }.getOrNull()
        require(json != null || array != null) { "Adres JSON depo belgesi döndürmedi." }

        val path = Uri.parse(address).lastPathSegment.orEmpty()
        val platform: String
        val format: String
        val count: Int
        val name: String
        val detail: String

        when {
            json?.has("scrapers") == true -> {
                platform = "NUVIO JS"
                format = "Nuvio manifest.json"
                count = json.optJSONArray("scrapers")?.length() ?: 0
                require(count > 0) { "Nuvio manifest dosyasında sağlayıcı bulunamadı." }
                name = json.optString("name").ifBlank { "Nuvio sağlayıcı deposu" }
                detail = "$count JavaScript sağlayıcı kaydı bulundu. Çalıştırmak için Nuvio uyumlu JS motoru gerekir."
            }
            json?.has("pluginLists") == true -> {
                platform = "CLOUDSTREAM / CS3"
                format = "CloudStream repo.json"
                count = json.optJSONArray("pluginLists")?.length() ?: 0
                require(count > 0) { "CloudStream repo.json içinde pluginLists bulunamadı." }
                name = json.optString("name").ifBlank { "CloudStream deposu" }
                detail = "$count eklenti listesi bağlantısı bulundu. CS3/DEX motoru gerekir."
            }
            json?.has("plugins") == true -> {
                platform = "CLOUDSTREAM"
                format = "CloudStream plugins.json"
                count = json.optJSONArray("plugins")?.length() ?: 0
                name = json.optString("name").ifBlank { "CloudStream eklenti dizini" }
                detail = "$count eklenti kaydı bulundu. CS3/DEX motoru gerekir."
            }
            json?.has("version") == true && json.has("scrapers") -> {
                platform = "NUVIO JS"
                format = "Nuvio manifest.json"
                count = json.optJSONArray("scrapers")?.length() ?: 0
                name = json.optString("name").ifBlank { "Nuvio sağlayıcı deposu" }
                detail = "$count JavaScript sağlayıcı kaydı bulundu."
            }
            array != null -> {
                platform = if (path.contains("repo", true) || path.contains("plugin", true))
                    "CLOUDSTREAM DİZİNİ" else "TOPLULUK DİZİNİ"
                format = "JSON listesi"
                count = array.length()
                name = "Topluluk depo dizini"
                detail = "$count kayıtlı depo/eklenti girdisi bulundu."
            }
            else -> throw IllegalArgumentException("Desteklenen CloudStream veya Nuvio depo biçimi tanınmadı.")
        }

        val discovered = if (array != null) {
            buildList {
                for (index in 0 until array.length()) {
                    val value = array.opt(index)
                    val entry = value as? JSONObject
                    val target = when (value) {
                        is String -> value
                        is JSONObject -> sequenceOf(
                            value.optString("url"),
                            value.optString("repoUrl"),
                            value.optString("manifest")
                        ).firstOrNull { it.startsWith("https://", true) }.orEmpty()
                        else -> ""
                    }.trim()
                    if (!target.startsWith("https://", true)) continue
                    val targetUri = Uri.parse(target)
                    val targetHost = targetUri.host.orEmpty()
                    val segments = targetUri.pathSegments
                    val tail = segments.lastOrNull().orEmpty()
                        .removeSuffix(".json").replace('-', ' ').replace('_', ' ')
                    val inferredName = when {
                        targetHost.equals("raw.githubusercontent.com", true) && segments.size >= 2 ->
                            "${segments[0]}/${segments[1]}"
                        targetHost.contains("gitlab", true) -> {
                            val projectParts = segments.takeWhile { it != "-" }
                            projectParts.joinToString("/").ifBlank { targetHost }
                        }
                        targetHost.contains("disroot", true) && segments.size >= 2 ->
                            "${segments[0]}/${segments[1]}"
                        else -> listOf(targetHost, tail).filter { it.isNotBlank() }.joinToString(" • ")
                    }
                    val title = entry?.optString("name")?.takeIf { it.isNotBlank() } ?: inferredName
                    add(
                        LiveTvPluginRepository(
                            id = "discovered-" + target.hashCode(),
                            name = title,
                            platform = if (targetHost.contains("gitlab", true)) "CLOUDSTREAM / GITLAB"
                                else "CLOUDSTREAM DEPOSU",
                            address = target,
                            shortCode = "",
                            description = "Topluluk depo dizininden bulundu. Doğrula düğmesiyle manifestini ayrı kaydedebilirsin.",
                            format = "repo.json",
                            providerCount = 0
                        )
                    )
                }
            }.distinctBy { it.address }
        } else {
            emptyList()
        }

        val repository = LiveTvPluginRepository(
            id = "repo-" + address.hashCode(),
            name = name,
            platform = platform,
            address = address,
            shortCode = "",
            description = detail,
            format = format,
            providerCount = count
        )
        return LiveTvPluginRepoInspection(repository, detail, discovered)
    }
}
