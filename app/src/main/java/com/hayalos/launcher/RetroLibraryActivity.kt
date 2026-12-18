package com.hayalos.launcher

import android.content.Intent
import android.content.Context
import android.app.AlertDialog
import android.net.Uri
import android.os.Bundle
import android.os.Build
import android.view.KeyEvent
import android.view.InputDevice
import android.view.MotionEvent
import android.view.Gravity
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.widget.FrameLayout
import android.widget.TextView
import android.content.pm.PackageManager
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.hayalos.components.api.GameSession
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.io.BufferedInputStream
import java.io.FileOutputStream
import java.util.zip.ZipInputStream
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object RetroCoreInstaller {
    private val slugs = mapOf(
        "libfceumm_libretro_android.so" to "fceumm",
        "libsnes9x_libretro_android.so" to "snes9x",
        "libgambatte_libretro_android.so" to "gambatte",
        "libmgba_libretro_android.so" to "mgba",
        "libgenesis_plus_gx_libretro_android.so" to "genesis_plus_gx",
        "libstella_libretro_android.so" to "stella",
        "libpcsx_rearmed_libretro_android.so" to "pcsx_rearmed",
        "libmupen64plus_next_gles2_libretro_android.so" to "mupen64plus_next_gles2",
        "libdesmume_libretro_android.so" to "desmume",
        "libppsspp_libretro_android.so" to "ppsspp"
    )

    suspend fun ensure(context: Context, coreFile: String): File = withContext(Dispatchers.IO) {
        val slug = slugs[coreFile] ?: error("Bu oyun çekirdeği desteklenmiyor: $coreFile")
        val abi = Build.SUPPORTED_ABIS.firstOrNull { it == "arm64-v8a" || it == "armeabi-v7a" }
            ?: error("Bu cihazın işlemci mimarisi henüz desteklenmiyor.")
        val target = File(context.filesDir, "retro/cores/$abi/$coreFile")
        if (target.isFile && target.length() > 64 * 1024L) return@withContext target
        target.parentFile?.mkdirs()
        val partial = File(target.parentFile, "$coreFile.part")
        partial.delete()
        val url = URL("https://buildbot.libretro.com/nightly/android/latest/$abi/${slug}_libretro_android.so.zip")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 120_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "HayalOS-Launcher")
        }
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                error("Oyun çekirdeği sunucusu HTTP ${connection.responseCode} yanıtı verdi.")
            }
            ZipInputStream(BufferedInputStream(connection.inputStream)).use { zip ->
                var entry = zip.nextEntry
                while (entry != null && (entry.isDirectory || !entry.name.endsWith(".so", ignoreCase = true))) {
                    entry = zip.nextEntry
                }
                if (entry == null) error("İndirilen oyun çekirdeği arşivinde .so dosyası bulunamadı.")
                FileOutputStream(partial).use { output -> zip.copyTo(output) }
            }
            if (!partial.isFile || partial.length() <= 64 * 1024L) {
                error("Oyun çekirdeği eksik veya bozuk indirildi.")
            }
            if (!partial.renameTo(target)) {
                partial.copyTo(target, overwrite = true)
                partial.delete()
            }
            target
        } catch (error: Throwable) {
            partial.delete()
            throw error
        } finally {
            connection.disconnect()
        }
    }
}

private object RetroCoreCatalog {
    private val cores = mapOf(
        "nes" to ("libfceumm_libretro_android.so" to "Nintendo NES"),
        "fds" to ("libfceumm_libretro_android.so" to "Nintendo Famicom Disk System"),
        "unf" to ("libfceumm_libretro_android.so" to "Nintendo NES"),
        "sfc" to ("libsnes9x_libretro_android.so" to "Super Nintendo"),
        "smc" to ("libsnes9x_libretro_android.so" to "Super Nintendo"),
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
        "bin" to ("libgenesis_plus_gx_libretro_android.so" to "Sega Mega Drive"),
        "sms" to ("libgenesis_plus_gx_libretro_android.so" to "Sega Master System"),
    )
    fun find(file: File): Pair<String, String>? {
        if (file.extension.equals("bin", ignoreCase = true)) {
            return when (file.parentFile?.name?.lowercase()) {
                "a26" -> "libstella_libretro_android.so" to "Atari 2600"
                "gba" -> "libmgba_libretro_android.so" to "Game Boy Advance"
                else -> cores["bin"]
            }
        }
        return cores[file.extension.lowercase()]
    }
}

private data class RetroReadyGame(
    val title: String,
    val fileName: String,
    val description: String,
    val downloadUrl: String,
    val coreFile: String = "libgenesis_plus_gx_libretro_android.so",
    val systemName: String = "Sega Mega Drive",
    val expectedBytes: Long = 131_072L
)

private object RetroReadyCatalog {
    const val source = "https://github.com/monteslu/retro-homebrew-games"
    const val license = "MIT"
    val games = listOf(
        RetroReadyGame("Tank Battle", "tank-battle.bin", "1–2 oyuncu • Tank savaşı", "https://github.com/monteslu/retro-homebrew-games/releases/download/build-26/tank-battle.bin"),
        RetroReadyGame("Battle 4Tris", "battle-4tris.bin", "1–2 oyuncu • Rekabetçi blok bulmacası", "https://github.com/monteslu/retro-homebrew-games/releases/download/build-26/battle-4tris.bin"),
        RetroReadyGame("Pong", "pong.bin", "1–2 oyuncu • Klasik masa tenisi", "https://github.com/monteslu/retro-homebrew-games/releases/download/build-26/pong.bin"),
        RetroReadyGame("Snake Arena", "snake.bin", "1–2 oyuncu • Yılan arenası", "https://github.com/monteslu/retro-homebrew-games/releases/download/build-26/snake.bin"),
        RetroReadyGame("Space Shooter", "space-shooter.bin", "1–2 oyuncu • Uzay çatışması", "https://github.com/monteslu/retro-homebrew-games/releases/download/build-26/space-shooter.bin"),
        RetroReadyGame("Breakout", "breakout.bin", "1 oyuncu • Tuğla kırma", "https://github.com/monteslu/retro-homebrew-games/releases/download/build-26/breakout.bin"),
        RetroReadyGame(
            "@rkanoid Modern",
            "rkanoid-modern.gba",
            "Game Boy Advance • 10 bölüm • MIT lisanslı modern sürüm",
            "https://raw.githubusercontent.com/benoror/gbadev/master/public/roms/%40rkanoid%20MODERN%20-%20RECOMPILED.gba",
            "libmgba_libretro_android.so",
            "Game Boy Advance",
            183_248L
        )
    )
}


private data class RetroHomebrewGame(
    val title: String,
    val fileName: String,
    val description: String,
    val developer: String,
    val year: String,
    val players: String,
    val systemId: String,
    val systemName: String,
    val coreFile: String,
    val downloadUrl: String,
    val coverUrl: String,
    val repository: String
)

private object RetroHomebrewCatalog {
    data class System(val id: String, val label: String, val repository: String, val core: String, val display: String)
    val systems = listOf(
        System("nes", "Nintendo Entertainment System", "nes-games", "libfceumm_libretro_android.so", "Nintendo NES"),
        System("snes", "Super Nintendo", "snes-games", "libsnes9x_libretro_android.so", "Super Nintendo"),
        System("gbc", "Game Boy / Game Boy Color", "gbc-games", "libgambatte_libretro_android.so", "Game Boy / Color"),
        System("gba", "Game Boy Advance", "gba-games", "libmgba_libretro_android.so", "Game Boy Advance"),
        System("md", "Sega Mega Drive", "md-games", "libgenesis_plus_gx_libretro_android.so", "Sega Mega Drive"),
        System("sms", "Sega Master System", "sms-games", "libgenesis_plus_gx_libretro_android.so", "Sega Master System"),
        System("a26", "Atari 2600", "atari2600-games", "libstella_libretro_android.so", "Atari 2600")
    )

    fun load(system: System): List<RetroHomebrewGame> {
        val xmlUrl = URL("https://raw.githubusercontent.com/retrobrews/${system.repository}/master/gamelist.xml")
        val connection = (xmlUrl.openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 25000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "HayalOS-Launcher")
        }
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) error("Katalog HTTP ${connection.responseCode}")
            val parser = android.util.Xml.newPullParser()
            val games = mutableListOf<RetroHomebrewGame>()
            connection.inputStream.use { input ->
                parser.setInput(input, "UTF-8")
                var event = parser.eventType
                var inGame = false
                val fields = mutableMapOf<String, String>()
                while (event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
                    when (event) {
                        org.xmlpull.v1.XmlPullParser.START_TAG -> {
                            when (parser.name) {
                                "game" -> { inGame = true; fields.clear() }
                                else -> if (inGame && parser.name in setOf("path", "name", "desc", "developer", "releasedate", "players", "image")) {
                                    val key = parser.name
                                    fields[key] = runCatching { parser.nextText() }.getOrDefault("")
                                }
                            }
                        }
                        org.xmlpull.v1.XmlPullParser.END_TAG -> if (parser.name == "game" && inGame) {
                            val path = fields["path"].orEmpty().trim().removePrefix("./")
                            val ext = path.substringAfterLast('.', "").lowercase()
                            val accepted = when (system.id) {
                                "nes" -> ext in setOf("nes", "fds", "unf")
                                "snes" -> ext in setOf("sfc", "smc")
                                "gbc" -> ext == "gb" || ext == "gbc"
                                "gba" -> ext == "gba" || ext == "bin"
                                "md" -> ext in setOf("bin", "gen", "md", "smd")
                                "sms" -> ext == "sms"
                                "a26" -> ext == "a26" || ext == "bin"
                                else -> false
                            }
                            if (path.isNotBlank() && !path.contains("..") && accepted) {
                                val encoded = path.split("/").joinToString("/") { java.net.URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
                                val image = fields["image"].orEmpty().trim().removePrefix("./")
                                val imageEncoded = image.split("/").joinToString("/") { java.net.URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
                                val date = fields["releasedate"].orEmpty()
                                games.add(RetroHomebrewGame(
                                    title = fields["name"]?.trim().takeUnless { it.isNullOrBlank() } ?: File(path).nameWithoutExtension,
                                    fileName = File(path).name,
                                    description = fields["desc"].orEmpty().trim(),
                                    developer = fields["developer"].orEmpty().trim(),
                                    year = date.take(4).takeIf { it.length == 4 && it.all(Char::isDigit) }.orEmpty(),
                                    players = fields["players"].orEmpty().trim(),
                                    systemId = system.id,
                                    systemName = system.display,
                                    coreFile = system.core,
                                    downloadUrl = "https://raw.githubusercontent.com/retrobrews/${system.repository}/master/$encoded",
                                    coverUrl = if (image.isBlank()) "" else "https://raw.githubusercontent.com/retrobrews/${system.repository}/master/$imageEncoded",
                                    repository = system.repository
                                ))
                            }
                            inGame = false
                        }
                    }
                    event = parser.next()
                }
            }
            return games.distinctBy { it.fileName }.sortedBy { it.title.lowercase() }
        } finally {
            connection.disconnect()
        }
    }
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
        root.addView(Button(this).apply {
            text = "✨  Ücretsiz oyun mağazası  •  7 konsol kataloğu"
            setOnClickListener { showHomebrewSystemPicker() }
        })
        root.addView(Button(this).apply {
            text = "🎮  Hazır hızlı oyun paketi  •  ${RetroReadyCatalog.games.size} oyun"
            setOnClickListener { showReadyCatalog() }
        })
        root.addView(TextView(this).apply {
            text = "Hazır katalog: Sega Mega Drive + Game Boy Advance • lisansı doğrulanmış homebrew oyunlar"
            textSize = 12f
            setTextColor(0xFF9DB5D2.toInt())
            setPadding(0, 0, 0, 10)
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


    private fun showHomebrewSystemPicker() {
        val systems = RetroHomebrewCatalog.systems
        AlertDialog.Builder(this)
            .setTitle("HayalOS Arcade • Konsol seç")
            .setItems(systems.map { it.label }.toTypedArray()) { _, index ->
                loadHomebrewSystem(systems[index])
            }
            .setNegativeButton("Kapat", null)
            .show()
    }

    private fun loadHomebrewSystem(system: RetroHomebrewCatalog.System) {
        Toast.makeText(this, "${system.label} kataloğu yükleniyor…", Toast.LENGTH_SHORT).show()
        lifecycleScope.launch {
            val result = runCatching { withContext(Dispatchers.IO) { RetroHomebrewCatalog.load(system) } }
            result.onFailure {
                Toast.makeText(this@RetroLibraryActivity, "Katalog açılamadı: ${it.message}", Toast.LENGTH_LONG).show()
            }
            renderHomebrewStore(system, result.getOrDefault(emptyList()))
        }
    }

    private fun renderHomebrewStore(system: RetroHomebrewCatalog.System, games: List<RetroHomebrewGame>) {
        val density = resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(16), dp(22), dp(16))
            setBackgroundColor(0xFF07111F.toInt())
            isFocusableInTouchMode = true
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val heading = TextView(this).apply {
            text = "HAYALOS ARCADE"
            textSize = 23f
            setTextColor(Color.WHITE)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            letterSpacing = 0.08f
        }
        header.addView(heading, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(Button(this).apply {
            text = "KONSOL DEĞİŞTİR"
            setOnClickListener { showHomebrewSystemPicker() }
        })
        root.addView(header)
        root.addView(TextView(this).apply {
            text = "${system.label}  •  ${games.size} katalog kaydı"
            textSize = 14f
            setTextColor(0xFF9DB5D2.toInt())
            setPadding(0, dp(5), 0, dp(12))
        })
        val search = android.widget.EditText(this).apply {
            hint = "Oyun ara…"
            setSingleLine(true)
            textSize = 16f
            setTextColor(Color.WHITE)
            setHintTextColor(0xFF8EA3BC.toInt())
            setPadding(dp(14), dp(8), dp(14), dp(8))
            background = GradientDrawable().apply {
                setColor(0xFF14243A.toInt())
                cornerRadius = dp(12).toFloat()
                setStroke(dp(1), 0xFF294666.toInt())
            }
        }
        root.addView(search, LinearLayout.LayoutParams(-1, dp(48)).apply { bottomMargin = dp(12) })
        val scroll = android.widget.ScrollView(this).apply { isFillViewport = true }
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val filtered = games.toMutableList()
        val coverViews = mutableMapOf<String, android.widget.ImageView>()
        var coverLoadJob: kotlinx.coroutines.Job? = null
        fun drawCards(query: String) {
            coverLoadJob?.cancel()
            coverViews.clear()
            content.removeAllViews()
            filtered.clear()
            filtered.addAll(games.filter {
                query.isBlank() || it.title.contains(query, true) ||
                    it.developer.contains(query, true) || it.description.contains(query, true)
            })
            if (filtered.isEmpty()) {
                content.addView(TextView(this).apply {
                    text = "Aramana uygun oyun bulunamadı."
                    textSize = 17f
                    setTextColor(0xFFB9C9DC.toInt())
                    setPadding(dp(12), dp(24), dp(12), dp(24))
                })
                return
            }
            val columns = if (resources.configuration.smallestScreenWidthDp >= 600) 3 else 2
            filtered.chunked(columns).forEach { rowGames ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.TOP
                }
                rowGames.forEach { game ->
                    val card = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER_VERTICAL
                        isClickable = true
                        isFocusable = true
                        setPadding(dp(14), dp(13), dp(14), dp(13))
                        background = GradientDrawable(
                            GradientDrawable.Orientation.TL_BR,
                            intArrayOf(0xFF1A3150.toInt(), 0xFF102238.toInt())
                        ).apply {
                            cornerRadius = dp(14).toFloat()
                            setStroke(dp(1), 0xFF315477.toInt())
                        }
                        setOnClickListener { showHomebrewGameDetails(game) }
                    }
                    val cover = android.widget.ImageView(this).apply {
                        layoutParams = LinearLayout.LayoutParams(-1, dp(70))
                        scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
                        setBackgroundColor(0xFF0A1728.toInt())
                        contentDescription = game.title
                    }
                    if (game.coverUrl.isNotBlank()) coverViews[game.coverUrl] = cover
                    card.addView(cover)
                    card.addView(TextView(this).apply {
                        text = if (game.coverUrl.isBlank()) "🎮  HOME BREW" else " "
                        textSize = 10f
                        setTextColor(0xFFFFD27A.toInt())
                        setPadding(0, dp(4), 0, dp(4))
                    })
                    card.addView(TextView(this).apply {
                        text = game.title
                        textSize = 16f
                        typeface = android.graphics.Typeface.DEFAULT_BOLD
                        setTextColor(Color.WHITE)
                        maxLines = 2
                    })
                    card.addView(TextView(this).apply {
                        text = buildString {
                            append(game.systemName)
                            if (game.players.isNotBlank()) append(" • ${game.players} oyuncu")
                            if (game.year.isNotBlank()) append(" • ${game.year}")
                        }
                        textSize = 11f
                        setTextColor(0xFF9FB8D5.toInt())
                        setPadding(0, dp(5), 0, dp(8))
                        maxLines = 2
                    })
                    card.addView(TextView(this).apply {
                        text = "DETAYLAR  ›"
                        textSize = 11f
                        typeface = android.graphics.Typeface.DEFAULT_BOLD
                        setTextColor(0xFFFFD27A.toInt())
                    })
                    row.addView(card, LinearLayout.LayoutParams(0, dp(224), 1f).apply {
                        setMargins(dp(4), dp(4), dp(4), dp(8))
                    })
                }
                if (rowGames.size < columns) {
                    repeat(columns - rowGames.size) {
                        row.addView(android.view.View(this), LinearLayout.LayoutParams(0, 1, 1f))
                    }
                }
                content.addView(row)
            }
            coverLoadJob = lifecycleScope.launch {
                // İlk 24 kapak kontrollü yüklenir; arama değişince önceki iş iptal edilir.
                filtered.filter { it.coverUrl.isNotBlank() }.take(24).forEach { game ->
                    val bitmap = runCatching {
                        withContext(Dispatchers.IO) {
                            val connection = (URL(game.coverUrl).openConnection() as HttpURLConnection).apply {
                                connectTimeout = 7000
                                readTimeout = 9000
                                instanceFollowRedirects = true
                                setRequestProperty("User-Agent", "HayalOS-Launcher")
                            }
                            try {
                                if (connection.responseCode != HttpURLConnection.HTTP_OK) null
                                else connection.inputStream.use { android.graphics.BitmapFactory.decodeStream(it) }
                            } finally {
                                connection.disconnect()
                            }
                        }
                    }.getOrNull()
                    if (bitmap != null) coverViews[game.coverUrl]?.setImageBitmap(bitmap)
                }
            }
        }
        drawCards("")
        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                drawCards(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: android.text.Editable?) = Unit
        })
        root.addView(Button(this).apply {
            text = "‹  OYUN KÜTÜPHANESİNE DÖN"
            setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(-1, dp(48)).apply { topMargin = dp(10) })
        setContentView(root)
        root.requestFocus()
    }

    private fun showHomebrewGameDetails(game: RetroHomebrewGame) {
        val details = buildString {
            append(game.systemName)
            if (game.developer.isNotBlank()) append("\nGeliştirici: ").append(game.developer)
            if (game.year.isNotBlank()) append("\nYıl: ").append(game.year)
            if (game.players.isNotBlank()) append("\nOyuncu: ").append(game.players)
            if (game.description.isNotBlank()) append("\n\n").append(game.description)
            append("\n\nKaynak: Retrobrews / ").append(game.repository)
            append("\nPaylaşım izni: Kaynak kataloğunun homebrew paylaşım onayı.")
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 8, 18, 8)
            setBackgroundColor(0xFF101A2B.toInt())
        }
        val cover = android.widget.ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, (190 * resources.displayMetrics.density).toInt())
            scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
            setBackgroundColor(0xFF080D18.toInt())
        }
        content.addView(cover)
        content.addView(TextView(this).apply {
            text = details
            textSize = 14f
            setTextColor(0xFFE4ECF7.toInt())
            setPadding(0, (12 * resources.displayMetrics.density).toInt(), 0, (4 * resources.displayMetrics.density).toInt())
        })
        AlertDialog.Builder(this)
            .setTitle(game.title)
            .setView(content)
            .setPositiveButton("İndir ve oyna") { _, _ -> downloadHomebrewAndPlay(game) }
            .setNegativeButton("Geri", null)
            .show()
        if (game.coverUrl.isNotBlank()) {
            lifecycleScope.launch {
                val bitmap = runCatching {
                    withContext(Dispatchers.IO) {
                        val connection = (URL(game.coverUrl).openConnection() as HttpURLConnection).apply {
                            connectTimeout = 10000
                            readTimeout = 15000
                            instanceFollowRedirects = true
                        }
                        try { connection.inputStream.use { android.graphics.BitmapFactory.decodeStream(it) } }
                        finally { connection.disconnect() }
                    }
                }.getOrNull()
                if (bitmap != null && !isFinishing) cover.setImageBitmap(bitmap)
            }
        }
    }

    private fun downloadHomebrewAndPlay(game: RetroHomebrewGame) {
        val progress = android.app.ProgressDialog(this).apply {
            setTitle(game.title)
            setMessage("Oyun indiriliyor…")
            setProgressStyle(android.app.ProgressDialog.STYLE_HORIZONTAL)
            setCancelable(false)
            isIndeterminate = true
            show()
        }
        lifecycleScope.launch {
            runCatching {
                val target = withContext(Dispatchers.IO) {
                    val dir = File(filesDir, "retro/roms/${game.systemId}").apply { mkdirs() }
                    val safeName = game.fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
                    val file = File(dir, safeName)
                    val partial = File(dir, safeName + ".part")
                    partial.delete()
                    val connection = (URL(game.downloadUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 20000
                        readTimeout = 45000
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", "HayalOS-Launcher")
                    }
                    try {
                        if (connection.responseCode != HttpURLConnection.HTTP_OK) error("HTTP ${connection.responseCode}")
                        val expected = connection.contentLengthLong
                        withContext(Dispatchers.Main) {
                            if (expected > 0L && expected <= Int.MAX_VALUE) {
                                progress.isIndeterminate = false
                                progress.max = expected.toInt()
                            }
                        }
                        connection.inputStream.use { input ->
                            partial.outputStream().use { output ->
                                val buffer = ByteArray(32 * 1024)
                                var total = 0L
                                var lastUiUpdate = 0L
                                while (true) {
                                    val count = input.read(buffer)
                                    if (count < 0) break
                                    total += count
                                    if (total > 64L * 1024L * 1024L) error("Oyun dosyası 64 MB sınırını aşıyor.")
                                    output.write(buffer, 0, count)
                                    if (total - lastUiUpdate >= 256L * 1024L) {
                                        lastUiUpdate = total
                                        withContext(Dispatchers.Main) {
                                            if (expected > 0L && expected <= Int.MAX_VALUE) progress.progress = total.coerceAtMost(expected).toInt()
                                            else progress.setMessage("İndirilen: ${total / 1024} KB")
                                        }
                                    }
                                }
                                withContext(Dispatchers.Main) {
                                    if (expected > 0L && expected <= Int.MAX_VALUE) progress.progress = total.toInt()
                                    else progress.setMessage("İndirme tamamlandı, dosya doğrulanıyor…")
                                }
                            }
                        }
                        if (partial.length() < 1024L) error("İndirilen dosya geçersiz veya eksik.")
                        if (file.exists()) file.delete()
                        if (!partial.renameTo(file)) error("Dosya oyun kütüphanesine taşınamadı.")
                    } finally {
                        connection.disconnect()
                        partial.delete()
                    }
                    file
                }
                saveReadyGame(target)
                getSharedPreferences("hayalos_retro_library", MODE_PRIVATE).edit()
                    .putStringSet("rom_paths", paths.toSet()).apply()
                refresh()
                progress.dismiss()
                startActivity(Intent(this@RetroLibraryActivity, RetroGameActivity::class.java)
                    .putExtra("rom_path", target.absolutePath)
                    .putExtra("core_file", game.coreFile))
            }.onFailure {
                progress.dismiss()
                Toast.makeText(this@RetroLibraryActivity, "Oyun indirilemedi: ${it.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun showReadyCatalog() {
        val labels = RetroReadyCatalog.games.map { "${it.title}  •  ${it.description}" }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Ücretsiz Retro Oyun Kataloğu")
            .setItems(labels) { _, index -> downloadAndPlay(RetroReadyCatalog.games[index]) }
            .setPositiveButton("Tüm ${RetroReadyCatalog.games.size} oyunu içe aktar", null)
            .setNegativeButton("Kapat", null)
            .create().apply {
                setOnShowListener {
                    getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        dismiss()
                        importAllReadyGames()
                    }
                }
                show()
            }
    }

    private suspend fun downloadReadyGame(game: RetroReadyGame): File {
        val target = File(File(filesDir, "retro/roms").apply { mkdirs() }, game.fileName)
        if (target.exists() && target.length() != game.expectedBytes) target.delete()
        if (!target.exists()) {
            withContext(Dispatchers.IO) {
                val partial = File(target.parentFile, target.name + ".part")
                partial.delete()
                val connection = (URL(game.downloadUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 20_000
                    readTimeout = 30_000
                    instanceFollowRedirects = true
                    requestMethod = "GET"
                }
                try {
                    connection.connect()
                    if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                        error("İndirme sunucusu HTTP ${connection.responseCode} yanıtı verdi.")
                    }
                    connection.inputStream.use { input ->
                        partial.outputStream().use { output -> input.copyTo(output) }
                    }
                    if (partial.length() != game.expectedBytes) {
                        error("Oyun dosyası doğrulanamadı (beklenen ${game.expectedBytes} bayt, gelen ${partial.length()} bayt).")
                    }
                    if (!partial.renameTo(target)) error("İndirilen oyun kütüphaneye taşınamadı.")
                } finally {
                    connection.disconnect()
                    partial.delete()
                }
            }
        }
        return target
    }

    private fun saveReadyGame(target: File) {
        if (paths.none { it == target.absolutePath }) paths.add(target.absolutePath)
    }

    private fun importAllReadyGames() {
        lifecycleScope.launch {
            var imported = 0
            for (game in RetroReadyCatalog.games) {
                runCatching { downloadReadyGame(game) }
                    .onSuccess { saveReadyGame(it); imported++ }
                    .onFailure { error ->
                        Toast.makeText(this@RetroLibraryActivity,
                            "${game.title} indirilemedi: ${error.message ?: "Bağlantı hatası"}",
                            Toast.LENGTH_LONG).show()
                    }
            }
            getSharedPreferences("hayalos_retro_library", MODE_PRIVATE).edit()
                .putStringSet("rom_paths", paths.toSet()).apply()
            refresh()
            Toast.makeText(this@RetroLibraryActivity,
                "$imported / ${RetroReadyCatalog.games.size} oyun kütüphaneye eklendi.",
                Toast.LENGTH_LONG).show()
        }
        Toast.makeText(this, "${RetroReadyCatalog.games.size} oyun sırayla indiriliyor…", Toast.LENGTH_SHORT).show()
    }

    private fun downloadAndPlay(game: RetroReadyGame) {
        lifecycleScope.launch {
            runCatching {
                val target = downloadReadyGame(game)
                saveReadyGame(target)
                getSharedPreferences("hayalos_retro_library", MODE_PRIVATE).edit()
                    .putStringSet("rom_paths", paths.toSet()).apply()
                refresh()
                startActivity(Intent(this@RetroLibraryActivity, RetroGameActivity::class.java)
                    .putExtra("rom_path", target.absolutePath)
                    .putExtra("core_file", game.coreFile))
            }.onFailure {
                Toast.makeText(this@RetroLibraryActivity, "Oyun indirilemedi: ${it.message ?: "Bağlantıyı kontrol et."}", Toast.LENGTH_LONG).show()
            }
        }
        Toast.makeText(this, "${game.title} indiriliyor…", Toast.LENGTH_SHORT).show()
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
    private lateinit var retroView: GameSession

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val path = intent.getStringExtra("rom_path") ?: run { finish(); return }
        val core = intent.getStringExtra("core_file") ?: run { finish(); return }
        val rom = File(path)
        if (!rom.exists()) { finish(); return }
        if (!HayalComponents.isInstalled(this, HayalComponent.GAME)) {
            val panel = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(28), dp(28), dp(28), dp(28))
                setBackgroundColor(0xFF07111F.toInt())
            }
            panel.addView(TextView(this).apply {
                text = "Oyun motoru isteğe bağlıdır. Kurmak ister misin?"
                textSize = 18f
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
            })
            panel.addView(Button(this).apply {
                text = "Oyun motorunu indir"
                setOnClickListener { HayalComponents.openInstaller(this@RetroGameActivity, HayalComponent.GAME) }
            })
            panel.addView(Button(this).apply {
                text = "Kurulduysa oyunu aç"
                setOnClickListener { recreate() }
            })
            panel.addView(Button(this).apply {
                text = "Vazgeç"
                setOnClickListener { finish() }
            })
            setContentView(panel)
            return
        }
        window.decorView.systemUiVisibility = 4 or 1024 or 4096 or 512
        val loading = TextView(this).apply {
            text = "HayalOS Arcade\n\nBu oyun için gerekli küçük konsol bileşeni ilk kullanımda indiriliyor…"
            textSize = 18f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(28), dp(28), dp(28))
            setBackgroundColor(0xFF07111F.toInt())
        }
        setContentView(loading)

        lifecycleScope.launch {
            val installedCore = runCatching {
                RetroCoreInstaller.ensure(this@RetroGameActivity, core)
            }.getOrElse { error ->
                val panel = LinearLayout(this@RetroGameActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(28), dp(28), dp(28), dp(28))
                    setBackgroundColor(0xFF07111F.toInt())
                }
                panel.addView(TextView(this@RetroGameActivity).apply {
                    text = "Oyun bileşeni indirilemedi\n\n${error.message ?: "Bağlantıyı kontrol edip tekrar dene."}"
                    textSize = 16f
                    setTextColor(Color.WHITE)
                    gravity = Gravity.CENTER
                })
                panel.addView(Button(this@RetroGameActivity).apply {
                    text = "Tekrar dene"
                    setOnClickListener { recreate() }
                })
                panel.addView(Button(this@RetroGameActivity).apply {
                    text = "Kapat"
                    setOnClickListener { finish() }
                })
                setContentView(panel)
                return@launch
            }
            if (isFinishing || isDestroyed) return@launch

            val saves = File(filesDir, "retro/saves").apply { mkdirs() }
            val system = File(filesDir, "retro/system").apply { mkdirs() }
            val saveKey = rom.nameWithoutExtension.replace(Regex("[^A-Za-z0-9_-]"), "_") + "_" + Integer.toHexString(rom.absolutePath.hashCode())
            val sramFile = File(saves, "$saveKey.srm")
            val stateFile = File(saves, "$saveKey.state")
            val engine = runCatching {
                HayalComponents.game(this@RetroGameActivity).create(
                    this@RetroGameActivity, installedCore.absolutePath, rom.absolutePath,
                    saves.absolutePath, system.absolutePath, sramFile.takeIf { it.exists() }?.readBytes()
                )
            }.getOrElse { error ->
                Toast.makeText(this@RetroGameActivity, "Oyun motoru açılamadı: ${error.message}", Toast.LENGTH_LONG).show()
                finish()
                return@launch
            }
            retroView = engine
            retroView.attach(lifecycle)
            val root = FrameLayout(this@RetroGameActivity)
            root.addView(retroView.view, FrameLayout.LayoutParams(-1, -1))
            if (packageManager.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)) {
                addTouchControls(root)
            }
            setContentView(root)

            lifecycleScope.launch {
                HayalGameRemoteInput.actions.collect { action ->
                    if (action == "retro_back") {
                        finish()
                    } else {
                        val keyCode = when (action) {
                            "up" -> KeyEvent.KEYCODE_DPAD_UP
                            "down" -> KeyEvent.KEYCODE_DPAD_DOWN
                            "left" -> KeyEvent.KEYCODE_DPAD_LEFT
                            "right" -> KeyEvent.KEYCODE_DPAD_RIGHT
                            "ok", "a" -> KeyEvent.KEYCODE_BUTTON_A
                            "b" -> KeyEvent.KEYCODE_BUTTON_B
                            "x" -> KeyEvent.KEYCODE_BUTTON_X
                            "y" -> KeyEvent.KEYCODE_BUTTON_Y
                            "start", "menu" -> KeyEvent.KEYCODE_BUTTON_START
                            "select", "play_pause" -> KeyEvent.KEYCODE_BUTTON_SELECT
                            else -> null
                        }
                        if (keyCode != null) {
                            retroView.sendKeyEvent(KeyEvent.ACTION_DOWN, keyCode, 0)
                            retroView.sendKeyEvent(KeyEvent.ACTION_UP, keyCode, 0)
                        }
                    }
                }
            }

            if (stateFile.exists()) {
                lifecycleScope.launch {
                    runCatching {
                        retroView.restoreWhenReady(stateFile.readBytes())
                    }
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
            retroView.sendDpad(
                event.getAxisValue(MotionEvent.AXIS_HAT_X), event.getAxisValue(MotionEvent.AXIS_HAT_Y), port)
            retroView.sendAnalog(
                event.getAxisValue(MotionEvent.AXIS_X), event.getAxisValue(MotionEvent.AXIS_Y), port)
            return true
        }
        return super.dispatchGenericMotionEvent(event)
    }
}
