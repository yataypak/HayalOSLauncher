package com.hayalos.components.game

import android.content.Context
import android.view.View
import androidx.lifecycle.Lifecycle
import com.hayalos.components.api.GameEngine
import com.hayalos.components.api.GameSession
import com.swordfish.libretrodroid.GLRetroView
import com.swordfish.libretrodroid.GLRetroViewData
import com.swordfish.libretrodroid.ShaderConfig
import kotlinx.coroutines.flow.first

class RetroEngine : GameEngine {
    override fun create(context: Context, core: String, rom: String, saves: String, system: String, sram: ByteArray?): GameSession {
        val data = GLRetroViewData(context).apply {
            saveRAMState = sram
            coreFilePath = core
            gameFilePath = rom
            savesDirectory = saves
            systemDirectory = system
            shader = ShaderConfig.Sharp
            preferLowLatencyAudio = true
            rumbleEventsEnabled = true
        }
        val retro = GLRetroView(context, data)
        return object : GameSession {
            override val view: View get() = retro
            override fun attach(lifecycle: Lifecycle) { lifecycle.addObserver(retro) }
            override fun sendKeyEvent(action: Int, key: Int, port: Int) { retro.sendKeyEvent(action, key, port) }
            override fun sendDpad(x: Float, y: Float, port: Int) { retro.sendMotionEvent(GLRetroView.MOTION_SOURCE_DPAD, x, y, port) }
            override fun sendAnalog(x: Float, y: Float, port: Int) { retro.sendMotionEvent(GLRetroView.MOTION_SOURCE_ANALOG_LEFT, x, y, port) }
            override suspend fun restoreWhenReady(state: ByteArray) {
                retro.getGLRetroEvents().first { it == GLRetroView.GLRetroEvents.SurfaceCreated }
                retro.unserializeState(state)
            }
            override fun serializeState(): ByteArray = retro.serializeState()
            override fun serializeSRAM(): ByteArray = retro.serializeSRAM()
        }
    }
}
