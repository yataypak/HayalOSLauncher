package com.hayalos.launcher

import android.content.Context
import android.os.SystemClock
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.URL
import java.util.UUID
import java.util.zip.ZipInputStream

/**
 * Turkish offline speech input based on the Apache-2.0 Vosk Android engine and
 * the official vosk-model-small-tr-0.3 model.
 */
internal class SuVoskSpeech {
    companion object {
        private const val MODEL_URL = "https://alphacephei.com/vosk/models/vosk-model-small-tr-0.3.zip"
        private const val MODEL_FOLDER = "vosk-model-small-tr-0.3"
    }

    private var model: Model? = null
    private var recognizer: Recognizer? = null
    private var speechService: SpeechService? = null

    fun prepare(context: Context, onProgress: (Int) -> Unit = {}) {
        val root = File(context.filesDir, "su-vosk")
        val modelDir = File(root, MODEL_FOLDER)
        if (!File(modelDir, "am").isDirectory || !File(modelDir, "conf").isDirectory) {
            root.mkdirs()
            val archive = File(context.cacheDir, "su-vosk-tr.zip")
            val staging = File(context.filesDir, "su-vosk-staging")
            staging.deleteRecursively()
            archive.delete()
            val connection = URL(MODEL_URL).openConnection().apply {
                connectTimeout = 15000
                readTimeout = 60000
            }
            val total = connection.contentLengthLong
            BufferedInputStream(connection.getInputStream()).use { input ->
                FileOutputStream(archive).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var read: Int
                    var copied = 0L
                    while (input.read(buffer).also { read = it } >= 0) {
                        if (read == 0) continue
                        output.write(buffer, 0, read)
                        copied += read
                        if (total > 0) onProgress(((copied * 100) / total).toInt().coerceIn(0, 100))
                    }
                }
            }
            staging.mkdirs()
            ZipInputStream(BufferedInputStream(archive.inputStream())).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    val safeName = entry.name.replace('\\', '/')
                    val parts = safeName.split('/').filter { it.isNotBlank() }
                    if (parts.isEmpty() || parts.first() != MODEL_FOLDER) {
                        zip.closeEntry()
                        continue
                    }
                    val relative = parts.drop(1).joinToString(File.separator)
                    if (relative.isBlank()) {
                        zip.closeEntry()
                        continue
                    }
                    val outFile = File(staging, relative)
                    val canonicalRoot = staging.canonicalPath + File.separator
                    if (!outFile.canonicalPath.startsWith(canonicalRoot)) error("Model arşivinde geçersiz dosya yolu.")
                    if (entry.isDirectory) outFile.mkdirs() else {
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { output -> zip.copyTo(output) }
                    }
                    zip.closeEntry()
                }
            }
            archive.delete()
            val extracted = File(staging, "am").isDirectory && File(staging, "conf").isDirectory
            if (!extracted) {
                staging.deleteRecursively()
                error("Türkçe ses modeli arşivinden beklenen dosyalar çıkmadı.")
            }
            File(staging, "uuid").takeIf { !it.exists() }?.writeText(UUID.randomUUID().toString())
            modelDir.deleteRecursively()
            if (!staging.renameTo(modelDir)) {
                staging.copyRecursively(modelDir, overwrite = true)
                staging.deleteRecursively()
            }
        }
        if (model == null) model = Model(modelDir.absolutePath)
    }

    fun start(
        onPartialText: (String) -> Unit,
        onRecognized: (String) -> Unit,
        onFailure: (String) -> Unit
    ) {
        stopListening()
        val activeModel = model ?: error("Türkçe ses modeli henüz yüklenmedi.")
        val activeRecognizer = Recognizer(activeModel, 16000.0f)
        val activeService = SpeechService(activeRecognizer, 16000.0f)
        recognizer = activeRecognizer
        speechService = activeService
        var latest = ""
        var delivered = false

        fun finish(text: String) {
            if (delivered) return
            delivered = true
            stopListening()
            if (text.isBlank()) onFailure("Konuşma anlaşılamadı. Daha yakından ve net konuşmayı dene.")
            else onRecognized(text)
        }

        activeService.startListening(object : RecognitionListener {
            override fun onPartialResult(hypothesis: String) {
                val text = runCatching { JSONObject(hypothesis).optString("partial") }.getOrDefault("")
                if (text.isNotBlank()) {
                    latest = text
                    onPartialText(text)
                }
            }

            override fun onResult(hypothesis: String) {
                val text = runCatching { JSONObject(hypothesis).optString("text") }.getOrDefault("")
                if (text.isNotBlank()) finish(text)
            }

            override fun onFinalResult(hypothesis: String) {
                val text = runCatching { JSONObject(hypothesis).optString("text") }.getOrDefault("")
                finish(text.ifBlank { latest })
            }

            override fun onError(exception: Exception) {
                if (!delivered) {
                    delivered = true
                    stopListening()
                    onFailure(exception.message ?: "Mikrofon veya çevrimdışı ses tanıma hatası.")
                }
            }

            override fun onTimeout() {
                finish(latest)
            }
        }, 18000)
    }

    fun startWakeWord(
        onStatus: (String) -> Unit,
        onCommand: (String) -> Unit,
        onFailure: (String) -> Unit
    ) {
        stopListening()
        val activeModel = model ?: error("Türkçe ses modeli henüz yüklenmedi.")
        val activeRecognizer = Recognizer(activeModel, 16000.0f)
        val activeService = SpeechService(activeRecognizer, 16000.0f)
        recognizer = activeRecognizer
        speechService = activeService
        var awaitingCommand = false
        var lastHandledSegment = ""
        var lastHandledAt = 0L

        fun handleSegment(raw: String) {
            val normalized = raw.lowercase(java.util.Locale("tr", "TR"))
                .replace(Regex("[^a-z0-9çğıöşü ]"), " ")
                .replace(Regex("\\s+"), " ").trim()
            val now = SystemClock.elapsedRealtime()
            if (normalized.isBlank()) return
            if (normalized == lastHandledSegment && now - lastHandledAt < 1500L) return
            lastHandledSegment = normalized
            lastHandledAt = now
            if (awaitingCommand) {
                awaitingCommand = false
                if (normalized.isNotBlank()) onCommand(raw)
                else onStatus("SU dinlemede. Komutunu söyle.")
                return
            }
            val words = normalized.split(' ').filter { it.isNotBlank() }
            val wakeAt = words.indexOfFirst { it == "su" || it == "suu" }
            if (wakeAt < 0) return
            val command = words.drop(wakeAt + 1).joinToString(" ")
            if (command.isBlank()) {
                awaitingCommand = true
                onStatus("SU seni dinliyor. Komutunu söyle.")
            } else {
                onCommand(command)
            }
        }

        activeService.startListening(object : RecognitionListener {
            override fun onPartialResult(hypothesis: String) {
                val text = runCatching { JSONObject(hypothesis).optString("partial") }.getOrDefault("")
                val partial = text.lowercase(java.util.Locale("tr", "TR"))
                if (partial.contains("su") || partial.contains("hey")) {
                    onStatus("“Hey SU” çağrı sözcüğünü algılıyor…")
                }
            }

            override fun onResult(hypothesis: String) {
                val text = runCatching { JSONObject(hypothesis).optString("text") }.getOrDefault("")
                if (text.isNotBlank()) handleSegment(text)
            }

            override fun onFinalResult(hypothesis: String) {
                val text = runCatching { JSONObject(hypothesis).optString("text") }.getOrDefault("")
                if (text.isNotBlank()) handleSegment(text)
            }

            override fun onError(exception: Exception) {
                stopListening()
                onFailure(exception.message ?: "SU mikrofon dinlemesini sürdüremedi.")
            }

            override fun onTimeout() {
                onStatus("SU dinlemede.")
            }
        })
    }

    fun stopListeningOnly() = stopListening()

    fun stop() {
        stopListening()
        runCatching { model?.close() }
        model = null
    }

    private fun stopListening() {
        val service = speechService
        speechService = null
        if (service != null) {
            runCatching { service.stop() }
            runCatching { service.shutdown() }
        }
        val currentRecognizer = recognizer
        recognizer = null
        runCatching { currentRecognizer?.close() }
    }
}
