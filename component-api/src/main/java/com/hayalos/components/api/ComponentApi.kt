package com.hayalos.components.api

import android.content.Context

/** Stable ABI v1, loaded from a separately installed, same-signer component APK. */
interface SpeechEngine {
    fun prepare(context: Context, onProgress: (Int) -> Unit)
    fun start(onPartialText: (String) -> Unit, onRecognized: (String) -> Unit, onFailure: (String) -> Unit)
    fun stop()
}
