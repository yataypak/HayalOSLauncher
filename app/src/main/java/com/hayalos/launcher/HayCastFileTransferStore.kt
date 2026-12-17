package com.hayalos.launcher

import java.io.File
import java.io.RandomAccessFile
import java.util.Properties
import java.util.UUID

/**
 * Private-cache staging area for HayCast uploads.
 *
 * Uploads are written in bounded chunks to .part files. A small private metadata
 * file makes an interrupted transfer resumable after the app process restarts.
 * Completed media remains in app-private storage and is never executed or installed.
 */
internal class HayCastFileTransferStore(
    private val root: File,
    private val maxFileBytes: Long = DEFAULT_MAX_FILE_BYTES,
    private val maxChunkBytes: Int = DEFAULT_MAX_CHUNK_BYTES,
    private val maxStoredBytes: Long = MAX_STORED_BYTES
) {
    data class Transfer(
        val id: String,
        val fileName: String,
        val mimeType: String,
        val totalBytes: Long,
        val receivedBytes: Long,
        val createdAt: Long
    ) {
        val isComplete: Boolean get() = receivedBytes == totalBytes
    }

    private data class Entry(
        val transfer: Transfer,
        val partFile: File,
        val metadataFile: File
    )

    private val entries = LinkedHashMap<String, Entry>()
    private val completedDirectory = File(root, "received")

    init {
        require(maxFileBytes > 0L)
        require(maxChunkBytes in 1..DEFAULT_MAX_CHUNK_BYTES)
        require(maxStoredBytes > 0L)
        root.mkdirs()
        completedDirectory.mkdirs()
        restoreInterruptedTransfers()
    }

    @Synchronized
    fun importGeneratedFile(source: File): File {
        require(source.isFile && source.length() in 1..maxFileBytes) { "Kayıt dosyası aktarım sınırının dışında." }
        val mime = when (source.extension.lowercase()) {
            "mp4" -> "video/mp4"
            "wav" -> "audio/wav"
            else -> "application/octet-stream"
        }
        val transfer = begin(source.name, mime, source.length())
        try {
            source.inputStream().use { input ->
                val buffer = ByteArray(maxChunkBytes.coerceAtMost(512 * 1024))
                var offset = 0L
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    if (count == 0) continue
                    append(transfer.id, offset, buffer.copyOf(count))
                    offset += count
                }
            }
            return complete(transfer.id)
        } catch (error: Exception) {
            cancel(transfer.id)
            throw error
        }
    }

    @Synchronized
    fun begin(fileName: String, mimeType: String, totalBytes: Long): Transfer {
        require(totalBytes in 1..maxFileBytes) { "Dosya boyutu izin verilen sınırın dışında." }
        require(entries.size < MAX_ACTIVE_TRANSFERS) { "Aynı anda en fazla $MAX_ACTIVE_TRANSFERS aktarım kuyruğa alınabilir." }
        val storedBytes = root.walkTopDown().filter { it.isFile && !it.name.endsWith(".meta") }.sumOf { it.length() }
        // Reserve the not-yet-uploaded portion of every active transfer as well as
        // the new file, so several empty/partial uploads cannot overbook private storage.
        val reservedBytes = entries.values.sumOf { entry ->
            (entry.transfer.totalBytes - entry.partFile.length()).coerceAtLeast(0L)
        }
        require(storedBytes + reservedBytes + totalBytes <= maxStoredBytes) { "HayCast özel depolama alanı dolu. Önce eski aktarımları temizleyin." }
        val safeName = sanitizeFileName(fileName)
        require(isSupportedMedia(safeName, mimeType)) { "Bu dosya türü HayCast aktarımında desteklenmiyor." }

        val id = UUID.randomUUID().toString().replace("-", "")
        val part = File(root, "$id.part")
        val metadata = File(root, "$id.meta")
        check(part.createNewFile()) { "Aktarım dosyası oluşturulamadı." }
        val transfer = Transfer(
            id = id,
            fileName = safeName,
            mimeType = mimeType.substringBefore(';').trim().lowercase().take(120),
            totalBytes = totalBytes,
            receivedBytes = 0L,
            createdAt = System.currentTimeMillis()
        )
        val entry = Entry(transfer, part, metadata)
        try {
            persist(entry)
            entries[id] = entry
            return transfer
        } catch (error: Exception) {
            part.delete()
            metadata.delete()
            throw error
        }
    }

    @Synchronized
    fun findResumable(fileName: String, totalBytes: Long, mimeType: String? = null): Transfer? {
        val safeName = runCatching { sanitizeFileName(fileName) }.getOrNull() ?: return null
        val normalizedMime = mimeType?.substringBefore(';')?.trim()?.lowercase()
        return entries.values.firstOrNull {
            it.transfer.fileName == safeName && it.transfer.totalBytes == totalBytes &&
                (normalizedMime == null || it.transfer.mimeType == normalizedMime) &&
                it.partFile.isFile && it.partFile.length() == it.transfer.receivedBytes
        }?.transfer
    }

    @Synchronized
    fun append(id: String, offset: Long, chunk: ByteArray): Transfer {
        val entry = entries[id] ?: throw IllegalArgumentException("Aktarım bulunamadı veya süresi doldu.")
        require(chunk.isNotEmpty() && chunk.size <= maxChunkBytes) { "Aktarım parçası boyutu geçersiz." }
        val currentLength = entry.partFile.length()
        require(offset == currentLength && offset == entry.transfer.receivedBytes) {
            "Aktarım konumu uyuşmuyor. Devam noktası: $currentLength"
        }
        require(currentLength + chunk.size <= entry.transfer.totalBytes) { "Dosya boyutu bildirilen sınırı aşıyor." }

        RandomAccessFile(entry.partFile, "rw").use { output ->
            output.seek(currentLength)
            output.write(chunk)
            output.fd.sync()
        }
        val updated = entry.copy(transfer = entry.transfer.copy(receivedBytes = entry.partFile.length()))
        try {
            persist(updated)
        } catch (error: Exception) {
            // Keep the data file and its durable metadata at the same offset.
            // Otherwise a failed metadata write would make this transfer impossible
            // to resume or append to safely.
            runCatching {
                RandomAccessFile(entry.partFile, "rw").use { rollback ->
                    rollback.setLength(currentLength)
                    rollback.fd.sync()
                }
            }.exceptionOrNull()?.let(error::addSuppressed)
            throw error
        }
        entries[id] = updated
        return updated.transfer
    }

    @Synchronized
    fun resumeOffset(id: String): Long =
        entries[id]?.let { entry ->
            val actual = entry.partFile.length()
            if (actual == entry.transfer.receivedBytes && actual <= entry.transfer.totalBytes) actual else 0L
        } ?: throw IllegalArgumentException("Aktarım bulunamadı veya süresi doldu.")

    @Synchronized
    fun complete(id: String): File {
        val entry = entries[id] ?: throw IllegalArgumentException("Aktarım bulunamadı veya süresi doldu.")
        val actualLength = entry.partFile.length()
        require(actualLength == entry.transfer.totalBytes && actualLength == entry.transfer.receivedBytes) {
            "Aktarım tamamlanmadı; ${entry.transfer.totalBytes - actualLength} bayt kaldı."
        }
        val destination = File(completedDirectory, "$id-${entry.transfer.fileName}")
        check(entry.partFile.renameTo(destination)) { "Tamamlanan dosya güvenli alana taşınamadı." }
        entry.metadataFile.delete()
        entries.remove(id)
        return destination
    }

    @Synchronized
    fun cancel(id: String): Boolean {
        val entry = entries.remove(id) ?: return false
        entry.partFile.delete()
        entry.metadataFile.delete()
        return true
    }

    @Synchronized
    fun completedFileById(id: String): File? {
        if (!id.matches(Regex("[a-f0-9]{32}"))) return null
        val rootPath = completedDirectory.canonicalFile
        val actual = completedFiles().firstOrNull { it.name.startsWith("$id-") } ?: return null
        return actual.takeIf { it.canonicalFile.parentFile == rootPath && it.isFile && it.name.startsWith("$id-") }
    }

    @Synchronized
    fun completedFiles(): List<File> = completedDirectory.listFiles { file -> file.isFile && !file.name.endsWith(".part") }
        .orEmpty().sortedByDescending { it.lastModified() }

    @Synchronized
    fun deleteCompletedFile(fileName: String): Boolean {
        val safeName = sanitizeFileName(fileName)
        val rootPath = completedDirectory.canonicalFile
        val target = completedFiles().firstOrNull { it.name == safeName || it.name.endsWith("-$safeName") }
            ?: return false
        require(target.canonicalFile.parentFile == rootPath) { "Dosya yolu geçersiz." }
        return target.delete()
    }

    @Synchronized
    fun deleteCompletedFileById(id: String): Boolean {
        if (!id.matches(Regex("[a-f0-9]{32}"))) return false
        val rootPath = completedDirectory.canonicalFile
        val target = completedFiles().firstOrNull { it.name.startsWith("$id-") } ?: return false
        require(target.canonicalFile.parentFile == rootPath) { "Dosya yolu geçersiz." }
        return target.delete()
    }

    @Synchronized
    fun activeTransfers(): List<Transfer> = entries.values
        .map { it.transfer.copy(receivedBytes = it.partFile.length()) }
        .sortedBy { it.createdAt }

    private fun persist(entry: Entry) {
        val properties = Properties().apply {
            setProperty("id", entry.transfer.id)
            setProperty("fileName", entry.transfer.fileName)
            setProperty("mimeType", entry.transfer.mimeType)
            setProperty("totalBytes", entry.transfer.totalBytes.toString())
            setProperty("receivedBytes", entry.partFile.length().toString())
            setProperty("createdAt", entry.transfer.createdAt.toString())
        }
        entry.metadataFile.outputStream().use { properties.store(it, "HayCast transfer metadata") }
    }

    private fun restoreInterruptedTransfers() {
        root.listFiles { file -> file.isFile && file.name.endsWith(".meta") }
            .orEmpty()
            .forEach { metadata ->
                runCatching {
                    val properties = Properties().apply { metadata.inputStream().use { input -> load(input) } }
                    val id = properties.getProperty("id").orEmpty()
                    require(id.matches(Regex("[a-f0-9]{32}")))
                    val name = sanitizeFileName(properties.getProperty("fileName").orEmpty())
                    val mime = properties.getProperty("mimeType").orEmpty().lowercase()
                    val total = properties.getProperty("totalBytes")?.toLongOrNull() ?: throw IllegalArgumentException("Aktarım boyutu metadata içinde geçersiz.")
                    val recorded = properties.getProperty("receivedBytes")?.toLongOrNull() ?: throw IllegalArgumentException("Aktarım konumu metadata içinde geçersiz.")
                    val created = properties.getProperty("createdAt")?.toLongOrNull() ?: throw IllegalArgumentException("Aktarım tarihi metadata içinde geçersiz.")
                    val part = File(root, "$id.part")
                    val actual = part.length()
                    require(total in 1..maxFileBytes && actual == recorded && actual <= total)
                    require(isSupportedMedia(name, mime) && part.isFile)
                    require(!entries.containsKey(id)) { "Yinelenen aktarım kimliği." }
                    require(entries.size < MAX_ACTIVE_TRANSFERS) { "Etkin aktarım sınırı aşıldı." }
                    // Do not count unprocessed .part files here: their metadata may
                    // still be waiting in this restore pass. Count completed media and
                    // already-accepted reservations, then reserve this candidate's full size.
                    val completedBytes = completedDirectory.listFiles { file -> file.isFile }
                        .orEmpty()
                        .sumOf { it.length() }
                    val acceptedBytes = entries.values.sumOf { it.transfer.totalBytes }
                    require(completedBytes + acceptedBytes + total <= maxStoredBytes) {
                        "Geri yüklenen aktarım depolama sınırını aşıyor."
                    }
                    val transfer = Transfer(id, name, mime, total, actual, created)
                    entries[id] = Entry(transfer, part, metadata)
                }.onFailure {
                    metadata.delete()
                    val id = metadata.name.removeSuffix(".meta")
                    if (id.matches(Regex("[a-f0-9]{32}"))) File(root, "$id.part").delete()
                }
            }

        // A crash or damaged metadata can leave a .part file with no valid
        // resumable entry. Remove those orphans so they cannot consume the
        // private transfer quota indefinitely.
        root.listFiles { file -> file.isFile && file.name.endsWith(".part") }
            .orEmpty()
            .forEach { part ->
                val id = part.name.removeSuffix(".part")
                if (id !in entries) part.delete()
            }
    }

    private fun sanitizeFileName(raw: String): String {
        val leaf = raw.replace('\\', '/').substringAfterLast('/').trim()
        val safe = leaf.replace(Regex("[^\\p{L}\\p{N}._ -]"), "_")
            .trim('.', ' ')
            .take(120)
        require(safe.isNotBlank() && safe != "." && safe != "..") { "Dosya adı geçersiz." }
        return safe
    }

    private fun isSupportedMedia(fileName: String, mimeType: String): Boolean {
        val extension = fileName.substringAfterLast('.', "").lowercase()
        val video = setOf("mp4", "m4v", "mkv", "webm", "mov", "avi", "ts", "mpeg", "mpg")
        val audio = setOf("mp3", "m4a", "aac", "ogg", "opus", "wav", "flac")
        val image = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")
        val expectedPrefix = when (extension) {
            in video -> "video/"
            in audio -> "audio/"
            in image -> "image/"
            else -> return false
        }
        val normalizedMime = mimeType.substringBefore(';').trim().lowercase()
        return normalizedMime == "application/octet-stream" || normalizedMime.startsWith(expectedPrefix)
    }

    companion object {
        const val DEFAULT_MAX_FILE_BYTES = 512L * 1024L * 1024L
        const val DEFAULT_MAX_CHUNK_BYTES = 1024 * 1024
        const val MAX_ACTIVE_TRANSFERS = 3
        const val MAX_STORED_BYTES = 1024L * 1024L * 1024L
    }
}
