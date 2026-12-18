package com.hayalos.launcher

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.hayalos.components.api.SpeechEngine
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import java.util.concurrent.Executors

/**
 * Offline Turkish speech captions captured through the device microphone.
 * This listens to nearby speaker audio; it does not capture protected player audio internally.
 */
internal class HayTvLiveCaptionEngine(context: Context) {
    private val appContext = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()
    @Volatile private var speech: SpeechEngine? = null
    @Volatile private var running = false
    @Volatile private var translator: Translator? = null
    @Volatile private var activeTarget = "en"

    fun start(
        targetLanguageTag: String,
        onPartial: (String) -> Unit,
        onCaption: (String) -> Unit,
        onTranslation: (String) -> Unit,
        onStatus: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        stop()
        running = true
        activeTarget = TranslateLanguage.fromLanguageTag(targetLanguageTag) ?: TranslateLanguage.ENGLISH
        worker.execute {
            try {
                main.post { onStatus("Türkçe konuşma modeli hazırlanıyor…") }
                val engine = HayalComponents.speech(appContext)
                speech = engine
                engine.prepare(appContext) { percent ->
                    main.post { if (running) onStatus("Türkçe ses modeli indiriliyor: %$percent") }
                }
                if (!running) return@execute
                val options = TranslatorOptions.Builder()
                    .setSourceLanguage(TranslateLanguage.TURKISH)
                    .setTargetLanguage(activeTarget)
                    .build()
                val client = Translation.getClient(options)
                translator = client
                client.downloadModelIfNeeded(DownloadConditions.Builder().build())
                    .addOnSuccessListener {
                        if (!running) return@addOnSuccessListener
                        onStatus("Canlı altyazı açık • Türkçe → ${targetLanguageTag.uppercase()}")
                        listen(onPartial, onCaption, onTranslation, onStatus, onError)
                    }
                    .addOnFailureListener { error ->
                        if (running) onError("Çeviri modeli indirilemedi: ${error.message ?: "bilinmeyen hata"}")
                    }
            } catch (error: Exception) {
                if (running) main.post { onError(error.message ?: "Ses modeli hazırlanamadı.") }
            }
        }
    }

    private fun listen(
        onPartial: (String) -> Unit,
        onCaption: (String) -> Unit,
        onTranslation: (String) -> Unit,
        onStatus: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (!running) return
        try {
            val engine = speech ?: error("Ses tanıma bileşeni kurulmadı.")
            engine.start(
                onPartialText = { text -> main.post { if (running) onPartial(text) } },
                onRecognized = { text ->
                    main.post {
                        if (!running) return@post
                        onCaption(text)
                        translator?.translate(text)
                            ?.addOnSuccessListener { translated ->
                                if (running && translated.isNotBlank()) onTranslation(translated)
                            }
                            ?.addOnFailureListener { error ->
                                if (running) onStatus("Altyazı hazır; çeviri yapılamadı: ${error.message ?: "ağ/model hatası"}")
                            }
                        main.postDelayed({
                            if (running) listen(onPartial, onCaption, onTranslation, onStatus, onError)
                        }, 250L)
                    }
                },
                onFailure = { message ->
                    main.post {
                        if (running) {
                            onStatus(message)
                            main.postDelayed({
                                if (running) listen(onPartial, onCaption, onTranslation, onStatus, onError)
                            }, 700L)
                        }
                    }
                }
            )
        } catch (error: Exception) {
            if (running) onError(error.message ?: "Mikrofon dinlemesi başlatılamadı.")
        }
    }

    fun stop() {
        running = false
        main.removeCallbacksAndMessages(null)
        runCatching { speech?.stop() }
        speech = null
        runCatching { translator?.close() }
        translator = null
    }
}
