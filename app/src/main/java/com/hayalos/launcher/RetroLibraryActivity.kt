package com.hayalos.launcher

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.Gravity
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.swordfish.libretrodroid.GLRetroView
import com.swordfish.libretrodroid.GLRetroViewData
import com.swordfish.libretrodroid.ShaderConfig
import java.io.File

private object RetroCoreCatalog {
    private val cores = mapOf(
        "nes" to ("libfceumm_libretro_android.so" to "Nintendo NES"),
        "sfc" to ("libsnes9x_libretro_android.so" to "Super Nintendo"),
        "smc" to ("libsnes9x_libretro_android.so" to "Super Nintendo"),
        "gb" to ("libgambatte_libretro_android.so" to "Game Boy"),
        "gbc" to ("libgambatte_libretro_android.so" to "Game Boy Color"),
        "gba" to ("libmgba_libretro_android.so" to "Game Boy Advance"),
        "gen" to ("libgenesis_plus_gx_libretro_android.so" to "Sega"),
        "md" to ("libgenesis_plus_gx_libretro_android.so" to "Sega"),
        "a26" to ("libstella_libretro_android.so" to "Atari 2600"),
        "iso" to ("libpcsx_rearmed_libretro_android.so" to "PlayStation"),
        "cue" to ("libpcsx_rearmed_libretro_android.so" to "PlayStation"),
        "chd" to ("libpcsx_rearmed_libretro_android.so" to "PlayStation"),
        "n64" to ("libmupen64plus_next_gles2_libretro_android.so" to "Nintendo 64"),
        "z64" to ("libmupen64plus_next_libretro_android.so" to "Nintendo 64"),
        "nds" to ("libdesmume_libretro_android.so" to "Nintendo DS"),
        "cso" to ("libppsspp_libretro_android.so" to "PSP"),
        "zip" to ("libfceumm_libretro_android.so" to "NES / Arcade")
    )
    fun find(file: File): Pair<String, String>? = cores[file.extension.lowercase()]
}

class RetroLibraryActivity : ComponentActivity() {
    private val paths = mutableListOf<String>()
    private lateinit var list: ListView
    private lateinit var adapter: ArrayAdapter<String>

    private val picker = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        uris.forEach { importRom(it) }
        refresh()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("hayalos_retro_library", MODE_PRIVATE)
        paths.addAll(prefs.getStringSet("rom_paths", emptySet()).orEmpty().filter { File(it).exists() })
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 22, 28, 18)
            setBackgroundColor(android.graphics.Color.rgb(8, 17, 31))
        }
        root.addView(TextView(this).apply {
            text = "HAYALOS ARCADE  •  RETRO OYUN KÜTÜPHANESİ"
            textSize = 21f
            setTextColor(android.graphics.Color.WHITE)
            setPadding(0, 0, 0, 16)
        })
        root.addView(Button(this).apply {
            text = "＋  Oyun dosyası ekle"
            setOnClickListener { picker.launch(arrayOf("*/*")) }
        })
        list = ListView(this)
        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, mutableListOf())
        list.adapter = adapter
        list.setOnItemClickListener { _, _, position, _ ->
            val path = paths.getOrNull(position) ?: return@setOnItemClickListener
            val file = File(path)
            val core = RetroCoreCatalog.find(file)
            if (core == null) {
                Toast.makeText(this, "Bu oyun biçimi henüz desteklenmiyor.", Toast.LENGTH_SHORT).show()
            } else {
                startActivity(Intent(this, RetroGameActivity::class.java)
                    .putExtra("rom_path", path).putExtra("core_file", core.first))
            }
        }
        root.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(Button(this).apply { text = "Kapat"; setOnClickListener { finish() } })
        setContentView(root)
        refresh()
    }

    private fun importRom(uri: Uri) {
        runCatching {
            val name = contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && index >= 0) cursor.getString(index) else null
            } ?: "retro_game.rom"
            val safe = name.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val dir = File(filesDir, "retro/roms").apply { mkdirs() }
            val target = File(dir, safe)
            contentResolver.openInputStream(uri)!!.use { input -> target.outputStream().use(input::copyTo) }
            if (paths.none { it == target.absolutePath }) paths.add(target.absolutePath)
            getSharedPreferences("hayalos_retro_library", MODE_PRIVATE).edit()
                .putStringSet("rom_paths", paths.toSet()).apply()
        }.onFailure {
            Toast.makeText(this, "Oyun dosyası içe aktarılamadı.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun refresh() {
        if (!::adapter.isInitialized) return
        adapter.clear()
        paths.forEach { path ->
            val file = File(path)
            val system = RetroCoreCatalog.find(file)?.second ?: "Desteklenmeyen biçim"
            adapter.add(file.name + "\n" + system + "   •   OYNA")
        }
    }
}

class RetroGameActivity : ComponentActivity() {
    private lateinit var retroView: GLRetroView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val path = intent.getStringExtra("rom_path") ?: run { finish(); return }
        val core = intent.getStringExtra("core_file") ?: run { finish(); return }
        val rom = File(path)
        if (!rom.exists()) { finish(); return }
        window.decorView.systemUiVisibility = 4 or 1024 or 4096 or 512
        val saves = File(filesDir, "retro/saves").apply { mkdirs() }
        val system = File(filesDir, "retro/system").apply { mkdirs() }
        val data = GLRetroViewData(this).apply {
            coreFilePath = core
            gameFilePath = rom.absolutePath
            savesDirectory = saves.absolutePath
            systemDirectory = system.absolutePath
            shader = ShaderConfig.Sharp
            preferLowLatencyAudio = true
            rumbleEventsEnabled = true
        }
        retroView = GLRetroView(this, data)
        lifecycle.addObserver(retroView)
        setContentView(retroView)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (!::retroView.isInitialized) return super.dispatchKeyEvent(event)
        if (event.keyCode == KeyEvent.KEYCODE_BACK) {
            if (event.action == KeyEvent.ACTION_UP) finish()
            return true
        }
        val port = ((event.device?.controllerNumber ?: 1) - 1).coerceIn(0, 3)
        val key = when (event.keyCode) {
            KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> KeyEvent.KEYCODE_BUTTON_B
            KeyEvent.KEYCODE_BUTTON_B -> KeyEvent.KEYCODE_BUTTON_A
            KeyEvent.KEYCODE_BUTTON_X -> KeyEvent.KEYCODE_BUTTON_Y
            KeyEvent.KEYCODE_BUTTON_Y -> KeyEvent.KEYCODE_BUTTON_X
            else -> event.keyCode
        }
        if (event.action == KeyEvent.ACTION_DOWN || event.action == KeyEvent.ACTION_UP) {
            retroView.sendKeyEvent(event.action, key, port)
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        if (::retroView.isInitialized && (event.source and (MotionEvent.SOURCE_JOYSTICK or MotionEvent.SOURCE_GAMEPAD)) != 0) {
            val port = ((event.device?.controllerNumber ?: 1) - 1).coerceIn(0, 3)
            retroView.sendMotionEvent(GLRetroView.MOTION_SOURCE_DPAD,
                event.getAxisValue(MotionEvent.AXIS_HAT_X), event.getAxisValue(MotionEvent.AXIS_HAT_Y), port)
            retroView.sendMotionEvent(GLRetroView.MOTION_SOURCE_ANALOG_LEFT,
                event.getAxisValue(MotionEvent.AXIS_X), event.getAxisValue(MotionEvent.AXIS_Y), port)
            return true
        }
        return super.dispatchGenericMotionEvent(event)
    }
}
