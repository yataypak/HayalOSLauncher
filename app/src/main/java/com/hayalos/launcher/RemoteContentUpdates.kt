package com.hayalos.launcher

import android.content.Context
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

data class RemoteContentResult(
    val manifestVersion: Int,
    val updatedFiles: Int,
    val unchangedFiles: Int,
    val message: String
)

/** Downloads verified non-code content. APK releases remain the only way to change executable code. */
object RemoteContentUpdates {
    private const val MANIFEST_URL = "https://raw.githubusercontent.com/yataypak/HayalOSLauncher/4.2.0/content/manifest.json"
    private const val FILE_BASE_URL = "https://raw.githubusercontent.com/yataypak/HayalOSLauncher/4.2.0/content/"
    private const val MAX_MANIFEST_BYTES = 256 * 1024
    private const val MAX_CONTENT_BYTES = 2 * 1024 * 1024
    private const val MAX_FILES = 12
    private val idPattern = Regex("[a-z0-9_]{1,48}")
    private val filePattern = Regex("[a-z0-9_-]{1,64}\\.json")
    private val hashPattern = Regex("[a-fA-F0-9]{64}")

    @Synchronized
    fun checkAndInstall(context: Context): RemoteContentResult {
        val manifestBytes = download(MANIFEST_URL, MAX_MANIFEST_BYTES)
        val manifest = JSONObject(manifestBytes.toString(Charsets.UTF_8))
        val version = manifest.optInt("version", -1)
        require(version >= 1) { "İçerik manifest sürümü geçersiz." }
        val entries = manifest.optJSONArray("files") ?: error("Manifest dosya listesi bulunamadı.")
        require(entries.length() in 1..MAX_FILES) { "Manifest dosya sayısı sınır dışında." }

        val directory = File(context.filesDir, "remote_content").apply { mkdirs() }
        var updated = 0
        var unchanged = 0
        val seenIds = mutableSetOf<String>()
        val seenFiles = mutableSetOf<String>()
        val stagedFiles = mutableListOf<Pair<File, File>>()
        try {
            // Validate and download every changed file before replacing any live content.
            // A bad later manifest entry must not leave the device with a half-updated catalog.
            for (index in 0 until entries.length()) {
                val item = entries.optJSONObject(index) ?: error("Manifest kaydı okunamadı.")
                val id = item.optString("id")
                val fileName = item.optString("file")
                val url = item.optString("url")
                val expectedSize = item.optLong("size", -1L)
                val expectedHash = item.optString("sha256")
                require(idPattern.matches(id)) { "İçerik kimliği geçersiz." }
                require(filePattern.matches(fileName)) { "İçerik dosya adı geçersiz." }
                require(seenIds.add(id) && seenFiles.add(fileName)) { "Manifest içinde yinelenen içerik kaydı var." }
                require(url == FILE_BASE_URL + fileName) { "İzin verilmeyen içerik adresi." }
                require(expectedSize in 1..MAX_CONTENT_BYTES.toLong()) { "İçerik boyutu sınır dışında." }
                require(hashPattern.matches(expectedHash)) { "İçerik SHA-256 değeri geçersiz." }

                val target = File(directory, "$id.json")
                if (target.isFile && target.length() == expectedSize && sha256(target.readBytes()).equals(expectedHash, true)) {
                    unchanged++
                    continue
                }

                val bytes = download(url, MAX_CONTENT_BYTES)
                require(bytes.size.toLong() == expectedSize) { "$fileName boyut doğrulaması başarısız." }
                require(sha256(bytes).equals(expectedHash, true)) { "$fileName SHA-256 doğrulaması başarısız." }
                // Catalogs are data-only JSON; reject malformed payloads before staging.
                JSONObject(bytes.toString(Charsets.UTF_8))
                val staged = File(directory, ".$id.stage")
                staged.writeBytes(bytes)
                stagedFiles += staged to target
            }

            // Only after the complete manifest and every payload pass validation do we publish.
            stagedFiles.forEach { (staged, target) ->
                try {
                    Files.move(staged.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
                } catch (_: Exception) {
                    Files.move(staged.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
                }
                updated++
            }
        } finally {
            stagedFiles.forEach { (staged, _) -> if (staged.exists()) staged.delete() }
        }

        context.getSharedPreferences("hayalos_content_updates", Context.MODE_PRIVATE).edit()
            .putInt("manifest_version", version)
            .putLong("last_check", System.currentTimeMillis())
            .apply()
        val summary = if (updated > 0) "$updated içerik dosyası güncellendi." else "İçerikler zaten güncel."
        return RemoteContentResult(version, updated, unchanged, summary)
    }

    fun readText(context: Context, id: String): String? {
        if (!idPattern.matches(id)) return null
        val file = File(File(context.filesDir, "remote_content"), "$id.json")
        if (!file.isFile || file.length() !in 1..MAX_CONTENT_BYTES.toLong()) return null
        return runCatching { file.readText(Charsets.UTF_8) }.getOrNull()
    }

    fun lastCheck(context: Context): Long =
        context.getSharedPreferences("hayalos_content_updates", Context.MODE_PRIVATE).getLong("last_check", 0L)

    private fun download(url: String, maxBytes: Int): ByteArray {
        var connection: HttpURLConnection? = null
        return try {
            require(url.startsWith("https://", ignoreCase = true)) { "İçerik kaynağı güvenli HTTPS olmalı." }
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 12000
                instanceFollowRedirects = false
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "HayalOS-ContentUpdater/1")
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("Accept-Encoding", "identity")
            }
            require(connection.responseCode == HttpURLConnection.HTTP_OK) { "İçerik sunucusuna ulaşılamadı (${connection.responseCode})." }
            val declared = connection.contentLengthLong
            require(declared <= maxBytes.toLong()) { "Sunucudan gelen dosya izin verilen boyutu aşıyor." }
            val output = ByteArrayOutputStream()
            connection.inputStream.use { input ->
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    require(total <= maxBytes) { "İndirilen dosya boyut sınırını aştı." }
                    output.write(buffer, 0, count)
                }
            }
            output.toByteArray()
        } finally {
            connection?.disconnect()
        }
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
