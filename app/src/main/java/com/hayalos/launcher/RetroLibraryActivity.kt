package com.hayalos.launcher

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import android.view.InputDevice
import android.view.MotionEvent
import android.view.Gravity
import android.view.View
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.TextView
import android.content.pm.PackageManager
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
import kotlinx.coroutines.flow.first
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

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
                "cue" to ("libpcsx_rearmed_libretro_android.so" to "PlayStation"),
        "chd" to ("libpcsx_rearmed_libretro_android.so" to "PlayStation"),
        "n64" to ("libmupen64plus_next_gles2_libretro_android.so" to "Nintendo 64"),
        "z64" to ("libmupen64plus_next_gles2_libretro_android.so" to "Nintendo 64"),
        "nds" to ("libdesmume_libretro_android.so" to "Nintendo DS"),
        "cso" to ("libppsspp_libretro_android.so" to "PSP"),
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
        val saveKey = rom.nameWithoutExtension.replace(Regex("[^A-Za-z0-9_-]"), "_") + "_" + Integer.toHexString(rom.absolutePath.hashCode())
        val sramFile = File(saves, "$saveKey.srm")
        val stateFile = File(saves, "$saveKey.state")
        val data = GLRetroViewData(this).apply {
            saveRAMState = sramFile.takeIf { it.exists() }?.readBytes()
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

        val root = FrameLayout(this)
        root.addView(retroView, FrameLayout.LayoutParams(-1, -1))
        if (packageManager.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)) {
            addTouchControls(root)
        }
        setContentView(root)

        if (stateFile.exists()) {
            lifecycleScope.launch {
                runCatching {
                    retroView.getGLRetroEvents().first { it == com.swordfish.libretrodroid.GLRetroEvents.SurfaceCreated }
                    retroView.unserializeState(stateFile.readBytes())
                }
            }
        }
    }

    private fun addTouchControls(root: FrameLayout) {
        fun button(label: String, keyCode: Int): TextView = TextView(this).apply {
            text = label
            textSize = 18f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(13), dp(9), dp(13), dp(9))
            background = GradientDrawable().apply {
                setColor(0xCC14263D.toInt())
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), 0x887FA6D8.toInt())
            }
            isClickable = true
            isFocusable = false
            setOnTouchListener { _, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> retroView.sendKeyEvent(KeyEvent.ACTION_DOWN, keyCode, 0)
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> retroView.sendKeyEvent(KeyEvent.ACTION_UP, keyCode, 0)
                }
                true
            }
        }
        fun row(vararg items: Pair<String, Int>): LinearLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            items.forEach { (label, code) ->
                addView(button(label, code), LinearLayout.LayoutParams(dp(48), dp(48)).apply {
                    setMargins(dp(3), dp(3), dp(3), dp(3))
                })
            }
        }
        val dpad = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            addView(row("▲" to KeyEvent.KEYCODE_DPAD_UP))
            addView(row("◀" to KeyEvent.KEYCODE_DPAD_LEFT, "●" to KeyEvent.KEYCODE_DPAD_CENTER, "▶" to KeyEvent.KEYCODE_DPAD_RIGHT))
            addView(row("▼" to KeyEvent.KEYCODE_DPAD_DOWN))
        }
        root.addView(dpad, FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.LEFT).apply {
            setMargins(dp(12), 0, 0, dp(12))
        })
        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            addView(row("Y" to KeyEvent.KEYCODE_BUTTON_Y, "X" to KeyEvent.KEYCODE_BUTTON_X))
            addView(row("B" to KeyEvent.KEYCODE_BUTTON_B, "A" to KeyEvent.KEYCODE_BUTTON_A))
            addView(row("−" to KeyEvent.KEYCODE_BUTTON_SELECT, "+" to KeyEvent.KEYCODE_BUTTON_START))
        }
        root.addView(actions, FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.RIGHT).apply {
            setMargins(0, 0, dp(12), dp(12))
        })
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onPause() {
        if (::retroView.isInitialized) {
            val romPath = intent.getStringExtra("rom_path")
            if (romPath != null) runCatching {
                val rom = File(romPath)
                val key = rom.nameWithoutExtension.replace(Regex("[^A-Za-z0-9_-]"), "_") + "_" + Integer.toHexString(rom.absolutePath.hashCode())
                val saves = File(filesDir, "retro/saves").apply { mkdirs() }
                File(saves, "$key.state").writeBytes(retroView.serializeState())
                File(saves, "$key.srm").writeBytes(retroView.serializeSRAM())
            }
        }
        super.onPause()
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
        if (::retroView.isInitialized && (event.isFromSource(InputDevice.SOURCE_JOYSTICK) || event.isFromSource(InputDevice.SOURCE_GAMEPAD))) {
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
