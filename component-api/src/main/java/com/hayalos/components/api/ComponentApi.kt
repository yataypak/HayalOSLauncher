package com.hayalos.components.api

import android.content.Context
import android.view.View
import androidx.lifecycle.Lifecycle

/** Stable ABI v1, loaded from a separately installed, same-signer component APK. */
interface SpeechEngine {
    fun prepare(context: Context, onProgress: (Int) -> Unit)
    fun start(onPartialText: (String) -> Unit, onRecognized: (String) -> Unit, onFailure: (String) -> Unit)
    fun stop()
}

interface GameEngine {
    fun create(context: Context, core: String, rom: String, saves: String, system: String, sram: ByteArray?): GameSession
}

interface GameSession {
    val view: View
    fun attach(lifecycle: Lifecycle)
    fun sendKeyEvent(action: Int, key: Int, port: Int)
    fun sendDpad(x: Float, y: Float, port: Int)
    fun sendAnalog(x: Float, y: Float, port: Int)
    suspend fun restoreWhenReady(state: ByteArray)
    fun serializeState(): ByteArray
    fun serializeSRAM(): ByteArray
}
