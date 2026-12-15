@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
package com.hayalos.launcher

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.foundation.layout.Spacer
import kotlin.random.Random
import android.graphics.Bitmap
import android.graphics.Canvas
import android.widget.Toast
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.focusable
import kotlinx.coroutines.flow.asSharedFlow

internal object HayalGameRemoteInput {
    private val stream = kotlinx.coroutines.flow.MutableSharedFlow<String>(extraBufferCapacity = 64)
    val actions = stream.asSharedFlow()
    @Volatile var focusNavigation: Boolean = true
    fun emit(action: String) { stream.tryEmit(action) }
}

private data class HayalGameInfo(
    val id: String,
    val title: String,
    val category: String,
    val players: String,
    val description: String,
    val symbol: String
)

@Composable
fun GamesPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val screenWidth = LocalConfiguration.current.screenWidthDp
    val isTvLayout = screenWidth >= 760
    var selected by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("Hepsi") }
    var phoneRemoteUrl by rememberSaveable { mutableStateOf("") }
    var phoneRemoteQr by remember { mutableStateOf<Bitmap?>(null) }
    var phoneRemoteActive by rememberSaveable { mutableStateOf(false) }

    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { HayTvPhoneRemote.stop() }
    }
    androidx.compose.runtime.LaunchedEffect(phoneRemoteActive, selected) {
        if (phoneRemoteActive) {
            HayTvPhoneRemote.commands.collect { action ->
                when {
                    (action == "back" || action == "b") && selected.isNotBlank() -> selected = ""
                    action == "a" -> HayalGameRemoteInput.emit("ok")
                    else -> HayalGameRemoteInput.emit(action)
                }
            }
        }
    }
    BackHandler(enabled = selected.isNotBlank()) { selected = "" }

    val games = remember {
        listOf(
            HayalGameInfo("retro_library", "Retro Oyun Arşivi", "Retro", "1–4 oyuncu", "NES, SNES, Game Boy, Sega, PlayStation ve daha fazlası.", "🕹"),
            HayalGameInfo("pong_tv", "Pong Arena", "TV", "1 oyuncu + CPU", "Kumandayla raketi yönet, rekorunu geliştir.", "🏓"),
            HayalGameInfo("snake_tv", "Snake Arena", "TV", "1 oyuncu", "D-pad ile yön ver, hızlanan arenada hayatta kal.", "🐍"),
            HayalGameInfo("2048", "2048", "Arcade", "1 oyuncu", "Taşları birleştir, en yüksek skora ulaş.", "2048"),
            HayalGameInfo("tic", "XOX Düellosu", "Arcade", "2 oyuncu", "Aynı ekranda hızlı iki kişilik mücadele.", "✕"),
            HayalGameInfo("connect", "Dört Sırada", "Arcade", "2 oyuncu", "Dört taşı yatay, dikey veya çapraz sırala.", "●"),
            HayalGameInfo("memory", "Hafıza Kartları", "Arcade", "1–2 oyuncu", "Kartları eşleştir ve hafızanı test et.", "◈"),
            HayalGameInfo("chess", "Satranç", "Strateji", "2 oyuncu", "Klasik satranç; taşları kumandayla seç ve taşı.", "♟"),
            HayalGameInfo("checkers", "Dama", "Strateji", "2 oyuncu", "Taşlarını ilerlet, rakibin taşlarını topla.", "◉"),
            HayalGameInfo("backgammon", "Tavla", "Strateji", "2 oyuncu", "Zarını at, pullarını topla ve oyunu kazan.", "🎲")
        )
    }
    val categories = listOf("Hepsi", "TV", "Arcade", "Strateji", "Retro")
    val visible = games.filter { category == "Hepsi" || it.category == category }
    val horizontalPadding = if (screenWidth >= 1200) 34.dp else if (screenWidth >= 700) 24.dp else 14.dp
    val minCardWidth = if (screenWidth >= 1200) 250.dp else if (screenWidth >= 700) 205.dp else 148.dp

    if (phoneRemoteUrl.isNotBlank() && phoneRemoteQr != null) {
        androidx.compose.ui.window.Dialog(onDismissRequest = {
            phoneRemoteUrl = ""
            phoneRemoteQr = null
        }) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF111C2D)).padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("TELEFONU OYUN KUMANDASI YAP", color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp)
                Text("Telefon ve TV aynı Wi-Fi ağına bağlı olsun. QR kodu okut ve açılan kumandayı kullan.",
                    color = Color(0xFFB9C9DC), fontSize = 12.sp)
                Image(phoneRemoteQr!!.asImageBitmap(), contentDescription = "Telefon eşleştirme QR kodu",
                    modifier = Modifier.size(if (screenWidth >= 700) 230.dp else 190.dp))
                Text(phoneRemoteUrl, color = LocalTheme.current.hues.a, fontSize = 10.sp)
                FocusBox(Modifier.fillMaxWidth().height(44.dp), RoundedCornerShape(12.dp), onClick = {
                    phoneRemoteUrl = ""
                    phoneRemoteQr = null
                }) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("OYUNA DÖN", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (selected.isNotBlank()) {
        Box(Modifier.fillMaxSize()
            .background(themeColor(Color(0xFF080D18), LocalTheme.current))
            .padding(horizontal = horizontalPadding, vertical = 14.dp)) {
            when (selected) {
                "2048" -> Game2048 { selected = "" }
                "tic" -> GameTicTacToe { selected = "" }
                "connect" -> GameConnectFour { selected = "" }
                "memory" -> GameMemory { selected = "" }
                "chess" -> GameChess { selected = "" }
                "checkers" -> GameCheckers { selected = "" }
                "backgammon" -> GameBackgammon { selected = "" }
                "pong_tv" -> GamePongTv { selected = "" }
                "snake_tv" -> GameSnakeTv { selected = "" }
            }
        }
        return
    }

    val accent = LocalTheme.current.hues.a
    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF070D18), Color(0xFF101D31), Color(0xFF080E19))))
            .padding(horizontal = horizontalPadding, vertical = if (isTvLayout) 20.dp else 12.dp),
        verticalArrangement = Arrangement.spacedBy(if (isTvLayout) 16.dp else 10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("HAYALOS  /  PLAY", color = accent, fontSize = 9.sp,
                    fontWeight = FontWeight.Black, letterSpacing = 2.4.sp)
                Text("Oyun Kütüphanesi", color = Color.White,
                    fontSize = if (screenWidth >= 1200) 30.sp else if (isTvLayout) 25.sp else 21.sp,
                    fontWeight = FontWeight.Black)
                Text("Tek merkez. Yerel oyunlar, retro arşiv ve çok oyunculu eğlence.",
                    color = Color(0xFF9EADC2), fontSize = 10.sp, maxLines = 1)
            }
            FocusBox(Modifier.size(if (isTvLayout) 48.dp else 40.dp), RoundedCornerShape(14.dp),
                selected = phoneRemoteActive, onClick = {
                    if (phoneRemoteActive) {
                        HayTvPhoneRemote.stop()
                        phoneRemoteActive = false
                        phoneRemoteUrl = ""
                        phoneRemoteQr = null
                    } else {
                        runCatching {
                            val (url, _) = HayTvPhoneRemote.start()
                            phoneRemoteActive = true
                            phoneRemoteUrl = url
                            phoneRemoteQr = HayTvPhoneRemote.qrCode(url)
                        }.onFailure {
                            Toast.makeText(context, it.message ?: "Telefon bağlantısı başlatılamadı", Toast.LENGTH_LONG).show()
                        }
                    }
                }) {
                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp))
                    .background(if (phoneRemoteActive) accent.copy(alpha = .28f) else Color(0xFF1C2B42)),
                    contentAlignment = Alignment.Center) {
                    Text(if (phoneRemoteActive) "📱✓" else "📱", fontSize = 19.sp)
                }
            }
            FocusBox(Modifier.padding(start = 8.dp).size(if (isTvLayout) 48.dp else 40.dp),
                RoundedCornerShape(14.dp), onClick = onBack) { focused ->
                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp))
                    .background(if (focused) accent.copy(alpha = .24f) else Color(0xFF1C2B42))
                    .border(1.dp, if (focused) accent else Color.White.copy(alpha = .12f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center) {
                    Text("✕", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().height(if (isTvLayout) 150.dp else 116.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF163D4C), Color(0xFF26345A), Color(0xFF442C59))))
                .border(1.dp, accent.copy(alpha = .36f), RoundedCornerShape(20.dp))
                .padding(if (isTvLayout) 20.dp else 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("OYUN ZAMANI", color = Color(0xFF72E0D0), fontSize = 9.sp,
                    fontWeight = FontWeight.Black, letterSpacing = 1.8.sp)
                Text("Kumandayı al.\nOyuna dal.", color = Color.White,
                    fontSize = if (isTvLayout) 25.sp else 19.sp, fontWeight = FontWeight.Black,
                    lineHeight = if (isTvLayout) 27.sp else 21.sp)
                Text("TV kumandası • Gamepad • Telefon", color = Color(0xFFD2DDED), fontSize = 9.sp)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("🎮", fontSize = if (isTvLayout) 49.sp else 36.sp)
                FocusBox(Modifier.width(if (isTvLayout) 150.dp else 112.dp).height(34.dp),
                    RoundedCornerShape(10.dp), onClick = {
                        context.startActivity(android.content.Intent(context, RetroLibraryActivity::class.java))
                    }) { focused ->
                    Box(Modifier.fillMaxSize().background(
                        if (focused) Color(0xFF65D9C9) else Color.White.copy(alpha = .13f),
                        RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                        Text("RETRO ARŞİVİ", color = if (focused) Color(0xFF10212D) else Color.White,
                            fontSize = 9.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }

        if (isTvLayout) {
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.width(158.dp).fillMaxHeight()
                    .clip(RoundedCornerShape(18.dp)).background(Color(0xFF101C2D))
                    .padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("KATEGORİLER", color = Color(0xFF8193AA), fontSize = 8.sp,
                        fontWeight = FontWeight.Black, letterSpacing = 1.3.sp,
                        modifier = Modifier.padding(start = 8.dp, top = 5.dp, bottom = 4.dp))
                    categories.forEach { item ->
                        FocusBox(Modifier.fillMaxWidth().height(42.dp), RoundedCornerShape(11.dp),
                            selected = category == item, onClick = { category = item }) { focused ->
                            Row(Modifier.fillMaxSize().clip(RoundedCornerShape(11.dp))
                                .background(if (category == item || focused) accent.copy(alpha = .20f) else Color.Transparent)
                                .border(if (focused) 1.5.dp else 0.dp,
                                    if (focused) accent else Color.Transparent, RoundedCornerShape(11.dp))
                                .padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(when (item) {
                                    "Hepsi" -> "▦"
                                    "TV" -> "▣"
                                    "Arcade" -> "✦"
                                    "Strateji" -> "♟"
                                    else -> "🕹"
                                }, color = if (category == item || focused) accent else Color(0xFF9EADC2), fontSize = 14.sp)
                                Text(item, Modifier.padding(start = 9.dp), color = Color.White,
                                    fontSize = 11.sp, fontWeight = if (category == item) FontWeight.Bold else FontWeight.Medium)
                            }
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Text("HAYALOS ARCADE", color = Color(0xFF63758D), fontSize = 8.sp,
                        fontWeight = FontWeight.Bold, modifier = Modifier.padding(8.dp))
                }
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (category == "Hepsi") "TÜM OYUNLAR" else category.uppercase(),
                            color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 1.4.sp)
                        androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                        Text(visible.size.toString() + " OYUN", color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = minCardWidth),
                        modifier = Modifier.weight(1f).fillMaxWidth().focusRestorer(),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(visible, key = { it.id }) { game ->
                            HayalArcadeCard(game, isTvLayout, accent) {
                                if (game.id == "retro_library") {
                                    context.startActivity(android.content.Intent(context, RetroLibraryActivity::class.java))
                                } else selected = game.id
                            }
                        }
                    }
                }
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                categories.forEach { item ->
                    HayalCategoryChip(item, selected = category == item, onClick = { category = item })
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(if (category == "Hepsi") "TÜM OYUNLAR" else category.uppercase(),
                    color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
                androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                Text(visible.size.toString() + " OYUN", color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = minCardWidth),
                modifier = Modifier.weight(1f).fillMaxWidth().focusRestorer(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(visible, key = { it.id }) { game ->
                    HayalArcadeCard(game, false, accent) {
                        if (game.id == "retro_library") {
                            context.startActivity(android.content.Intent(context, RetroLibraryActivity::class.java))
                        } else selected = game.id
                    }
                }
            }
        }
    }
}

@Composable
private fun HayalArcadeCard(
    game: HayalGameInfo,
    tv: Boolean,
    themeAccent: Color,
    onClick: () -> Unit
) {
    val accent = when (game.category) {
        "TV" -> Color(0xFF59C9F5)
        "Arcade" -> Color(0xFF62D8C7)
        "Strateji" -> Color(0xFFFFC66D)
        else -> Color(0xFFB99AFF)
    }
    FocusBox(Modifier.fillMaxWidth().aspectRatio(if (tv) 1.72f else 1.16f),
        RoundedCornerShape(16.dp), onClick = onClick) { focused ->
        Row(Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp))
            .background(Brush.linearGradient(listOf(
                if (focused) accent.copy(alpha = .34f) else Color(0xFF1C2D45),
                Color(0xFF172338), Color(0xFF101827)
            )))
            .border(if (focused) 2.dp else 1.dp,
                if (focused) accent else Color.White.copy(alpha = .10f), RoundedCornerShape(16.dp))
            .padding(if (tv) 13.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (tv) 12.dp else 8.dp)
        ) {
            Box(Modifier.width(if (tv) 76.dp else 48.dp).fillMaxHeight()
                .clip(RoundedCornerShape(13.dp))
                .background(accent.copy(alpha = if (focused) .28f else .15f)),
                contentAlignment = Alignment.Center) {
                Text(game.symbol, color = accent,
                    fontSize = if (tv) 30.sp else 22.sp, fontWeight = FontWeight.Black)
            }
            Column(Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.Center) {
                Text(game.category.uppercase(), color = accent, fontSize = 7.sp,
                    fontWeight = FontWeight.Black, letterSpacing = 1.1.sp, maxLines = 1)
                Text(game.title, color = Color.White,
                    fontSize = if (tv) 14.sp else 11.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                Text(game.description, color = Color(0xFFB5C3D5),
                    fontSize = if (tv) 9.sp else 8.sp, maxLines = if (tv) 2 else 2, lineHeight = 10.sp)
                Text(game.players + "  •  OYNA", color = if (focused) Color.White else accent,
                    fontSize = 8.sp, fontWeight = FontWeight.Black, maxLines = 1)
            }
        }
    }
}

@Composable
private fun GameBoardHeader(title: String, status: String, onExit: () -> Unit) {
    val screenWidth = LocalConfiguration.current.screenWidthDp
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Ink.text, fontSize = if (screenWidth >= 1200) 28.sp else 19.sp, fontWeight = FontWeight.Bold)
            Text(status, color = Ink.muted, fontSize = if (screenWidth >= 1200) 13.sp else 10.sp)
        }
        GlassButton("Oyun seç", Icons.Rounded.GridView, onClick = onExit)
    }
}

@Composable
private fun GameTicTacToe(onExit: () -> Unit) {
    val cells = remember { mutableStateListOf<String>().apply { repeat(9) { add("") } } }
    var turn by remember { mutableStateOf("X") }
    var result by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GameBoardHeader("XOX Arena", if (result.isNotBlank()) result else "Sıra: $turn  •  İki oyuncu", onExit)
        Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(3) { row ->
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(3) { col ->
                        val index = row * 3 + col
                        FocusBox(Modifier.weight(1f).aspectRatio(1f), RoundedCornerShape(18.dp), onClick = {
                            if (cells[index].isBlank() && result.isBlank()) {
                                cells[index] = turn
                                val win = gameLineWinner(cells)
                                result = when { win.isNotBlank() -> "$win kazandı!"; cells.none { it.isBlank() } -> "Berabere!"; else -> "" }
                                turn = if (turn == "X") "O" else "X"
                            }
                        }) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(cells[index], color = if (cells[index] == "X") themeColor(Color(0xFF65D7FF), LocalTheme.current) else themeColor(Color(0xFFFF9DCE), LocalTheme.current), fontSize = 42.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
            }
        }
        GlassButton("Yeniden başlat", Icons.Rounded.SportsEsports) {
            for (i in cells.indices) cells[i] = ""
            turn = "X"; result = ""
        }
    }
}

private fun gameLineWinner(cells: List<String>): String {
    val lines = listOf(
        listOf(0,1,2), listOf(3,4,5), listOf(6,7,8),
        listOf(0,3,6), listOf(1,4,7), listOf(2,5,8),
        listOf(0,4,8), listOf(2,4,6)
    )
    return lines.firstNotNullOfOrNull { line ->
        val v = cells[line[0]]
        if (v.isNotBlank() && line.all { cells[it] == v }) v else null
    }.orEmpty()
}

@Composable
private fun GameConnectFour(onExit: () -> Unit) {
    val cells = remember { mutableStateListOf<String>().apply { repeat(42) { add("") } } }
    var turn by remember { mutableStateOf("🔴") }
    var result by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GameBoardHeader("Dört Sırada", if (result.isNotBlank()) result else "Sıra: $turn  •  İki oyuncu", onExit)
        Column(Modifier.weight(1f).fillMaxWidth().background(themeColor(Color(0xFF173B72), LocalTheme.current), RoundedCornerShape(18.dp)).padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(6) { row ->
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    repeat(7) { col ->
                        val index = row * 7 + col
                        FocusBox(Modifier.weight(1f).aspectRatio(1f), RoundedCornerShape(50), onClick = {
                            if (result.isBlank()) {
                                val target = (5 downTo 0).firstOrNull { cells[it * 7 + col].isBlank() }
                                if (target != null) {
                                    cells[target * 7 + col] = turn
                                    val win = connectWinner(cells)
                                    if (win.isNotBlank()) result = "$win kazandı!" else if (cells.none { it.isBlank() }) result = "Berabere!"
                                    turn = if (turn == "🔴") "🟡" else "🔴"
                                }
                            }
                        }) {
                            Box(Modifier.fillMaxSize().background(themeColor(Color(0xFF0B1930), LocalTheme.current), RoundedCornerShape(50)), contentAlignment = Alignment.Center) {
                                Text(cells[index], fontSize = 18.sp)
                            }
                        }
                    }
                }
            }
        }
        GlassButton("Yeniden başlat", Icons.Rounded.Refresh) {
            for (i in cells.indices) cells[i] = ""
            turn = "🔴"; result = ""
        }
    }
}

private fun connectWinner(cells: List<String>): String {
    for (r in 0 until 6) for (c in 0 until 7) {
        val p = cells[r * 7 + c]
        if (p.isBlank()) continue
        for ((dr, dc) in listOf(0 to 1, 1 to 0, 1 to 1, 1 to -1)) {
            val points = (0..3).map { k -> (r + dr * k) to (c + dc * k) }
            if (points.all { (rr, cc) -> rr in 0..5 && cc in 0..6 && cells[rr * 7 + cc] == p }) return p
        }
    }
    return ""
}

private fun merge2048(input: List<Int>): List<Int> {
    val values = input.filter { it != 0 }
    val out = mutableListOf<Int>()
    var i = 0
    while (i < values.size) {
        if (i + 1 < values.size && values[i] == values[i + 1]) { out += values[i] * 2; i += 2 }
        else { out += values[i]; i++ }
    }
    return (out + List(4 - out.size) { 0 }).take(4)
}

private fun move2048(board: List<Int>, direction: Int, fourTileChance: Int = 10): Pair<List<Int>, Int> {
    val next = MutableList(16) { 0 }
    var mergeScore = 0
    for (line in 0 until 4) {
        val indexes = when (direction) {
            0 -> (0..3).map { it * 4 + line }
            1 -> (0..3).map { line * 4 + (3 - it) }
            2 -> (0..3).map { (3 - it) * 4 + line }
            else -> (0..3).map { line * 4 + it }
        }
        val source = indexes.map { board[it] }
        val merged = merge2048(source)
        mergeScore += merged.sum() - source.sum()
        indexes.forEachIndexed { i, index -> next[index] = merged[i] }
    }
    if (next == board) return board to 0
    val empty = next.indices.filter { next[it] == 0 }
    if (empty.isNotEmpty()) next[empty.random()] = if (Random.nextInt(100) < fourTileChance.coerceIn(0, 50)) 4 else 2
    return next to mergeScore
}

@Composable
private fun GameChess(onExit: () -> Unit) {
    val board = remember {
        mutableStateListOf<Char>().apply {
            val rows = listOf("rnbqkbnr", "pppppppp", "........", "........", "........", "........", "PPPPPPPP", "RNBQKBNR")
            rows.forEach { row -> row.forEach { add(it) } }
        }
    }
    var whiteTurn by remember { mutableStateOf(true) }
    var selected by remember { mutableStateOf(-1) }
    var message by remember { mutableStateOf("Beyazın sırası") }
    fun pathClear(from: Int, to: Int, dc: Int, dr: Int): Boolean {
        val c0 = from % 8; val r0 = from / 8
        val c1 = to % 8; val r1 = to / 8
        var c = c0 + dc; var r = r0 + dr
        while (c != c1 || r != r1) {
            if (c !in 0..7 || r !in 0..7 || board[r * 8 + c] != '.') return false
            c += dc; r += dr
        }
        return true
    }
    fun legal(from: Int, to: Int): Boolean {
        if (from !in 0..63 || to !in 0..63 || from == to) return false
        val p = board[from]; val target = board[to]
        if (p == '.' || (p.isUpperCase() != whiteTurn) || target != '.' && target.isUpperCase() == p.isUpperCase()) return false
        val dc = (to % 8) - (from % 8); val dr = (to / 8) - (from / 8)
        val ac = kotlin.math.abs(dc); val ar = kotlin.math.abs(dr)
        return when (p.lowercaseChar()) {
            'p' -> {
                val dir = if (p.isUpperCase()) -1 else 1
                val start = if (p.isUpperCase()) 6 else 1
                if (dc == 0 && target == '.') (dr == dir || (from / 8 == start && dr == 2 * dir && board[(from / 8 + dir) * 8 + from % 8] == '.'))
                else ac == 1 && dr == dir && target != '.'
            }
            'n' -> ac * ar == 2 && ac + ar == 3
            'b' -> ac == ar && pathClear(from, to, if (dc > 0) 1 else -1, if (dr > 0) 1 else -1)
            'r' -> (dc == 0 || dr == 0) && pathClear(from, to, dc.compareTo(0), dr.compareTo(0))
            'q' -> ((ac == ar) || dc == 0 || dr == 0) && pathClear(from, to, dc.compareTo(0), dr.compareTo(0))
            'k' -> ac <= 1 && ar <= 1
            else -> false
        }
    }
    val symbols = mapOf('K' to "♔", 'Q' to "♕", 'R' to "♖", 'B' to "♗", 'N' to "♘", 'P' to "♙",
        'k' to "♚", 'q' to "♛", 'r' to "♜", 'b' to "♝", 'n' to "♞", 'p' to "♟")
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GameBoardHeader("Satranç", message + " • 2 oyuncu • Yerel", onExit)
        Column(Modifier.weight(1f).fillMaxWidth().aspectRatio(1f).background(themeColor(Color(0xFF172333), LocalTheme.current), RoundedCornerShape(14.dp)).padding(5.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)) {
            repeat(8) { row ->
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    repeat(8) { col ->
                        val index = row * 8 + col
                        val piece = board[index]
                        val light = (row + col) % 2 == 0
                        FocusBox(Modifier.weight(1f).aspectRatio(1f), RoundedCornerShape(3.dp),
                            selected = selected == index, onClick = {
                                if (selected < 0) {
                                    if (piece != '.' && piece.isUpperCase() == whiteTurn) selected = index
                                } else if (selected == index) {
                                    selected = -1
                                } else if (legal(selected, index)) {
                                    val moving = board[selected]
                                    board[index] = if (moving == 'P' && row == 0) 'Q' else if (moving == 'p' && row == 7) 'q' else moving
                                    board[selected] = '.'
                                    whiteTurn = !whiteTurn
                                    message = if (board.none { it == 'k' } || board.none { it == 'K' }) "Şah alındı! Oyun bitti" else if (whiteTurn) "Beyazın sırası" else "Siyahın sırası"
                                    selected = -1
                                } else {
                                    if (piece != '.' && piece.isUpperCase() == whiteTurn) selected = index
                                }
                            }) { focused ->
                            Box(Modifier.fillMaxSize().background(
                                when { selected == index -> LocalTheme.current.hues.a.copy(alpha = .65f)
                                    focused -> Color(0xFFB7C9D8)
                                    light -> Color(0xFFE6D8BD)
                                    else -> Color(0xFF78917E) }),
                                contentAlignment = Alignment.Center) {
                                Text(symbols[piece].orEmpty(), color = if (piece.isUpperCase()) Color(0xFFF8F5EC) else Color(0xFF17202B),
                                    fontSize = if (LocalConfiguration.current.screenWidthDp >= 900) 30.sp else 20.sp,
                                    fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton("Yeniden başlat", Icons.Rounded.Refresh) {
                val initial = listOf("rnbqkbnr", "pppppppp", "........", "........", "........", "........", "PPPPPPPP", "RNBQKBNR").joinToString("")
                initial.forEachIndexed { i, c -> board[i] = c }
                whiteTurn = true; selected = -1; message = "Beyazın sırası"
            }
            GlassButton("Seçimi temizle", Icons.Rounded.ArrowBack) { selected = -1 }
        }
        Text("Not: Bu ilk sürümde rok, geçerken alma ve şah tehdidi denetimi henüz yoktur.",
            color = Ink.muted, fontSize = 9.sp)
    }
}


@Composable
private fun GameCheckers(onExit: () -> Unit) {
    val board = remember {
        mutableStateListOf<String>().apply {
            repeat(8) { row -> repeat(8) { col ->
                add(when {
                    (row + col) % 2 == 0 -> ""
                    row < 3 -> "b"
                    row > 4 -> "w"
                    else -> ""
                })
            } }
        }
    }
    var whiteTurn by remember { mutableStateOf(true) }
    var selected by remember { mutableStateOf(-1) }
    var forcedFrom by remember { mutableIntStateOf(-1) }
    var message by remember { mutableStateOf("Açık taşların sırası") }
    var gameOver by remember { mutableStateOf(false) }
    val boardFocusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    androidx.compose.runtime.LaunchedEffect(Unit) { boardFocusRequester.requestFocus() }

    fun belongsTo(piece: String, white: Boolean) =
        piece.isNotEmpty() && (piece.first().lowercaseChar() == 'w') == white

    fun captureTargets(from: Int): List<Int> {
        if (from !in 0..63 || board[from].isEmpty()) return emptyList()
        val piece = board[from]
        val white = piece.first().lowercaseChar() == 'w'
        val king = piece.first().isUpperCase()
        val forward = if (white) -1 else 1
        val targets = mutableListOf<Int>()
        for (dr in listOf(-2, 2)) for (dc in listOf(-2, 2)) {
            if (!king && dr != 2 * forward) continue
            val row = from / 8 + dr
            val col = from % 8 + dc
            if (row !in 0..7 || col !in 0..7) continue
            val mid = (from / 8 + dr / 2) * 8 + (from % 8 + dc / 2)
            val to = row * 8 + col
            if (board[to].isEmpty() && board[mid].isNotEmpty() &&
                board[mid].first().lowercaseChar() != piece.first().lowercaseChar()) {
                targets.add(to)
            }
        }
        return targets
    }

    fun captureAvailable(white: Boolean): Boolean =
        board.indices.any { belongsTo(board[it], white) && captureTargets(it).isNotEmpty() }

    fun canMove(from: Int, to: Int): Boolean {
        if (from !in 0..63 || to !in 0..63 || board[to].isNotEmpty()) return false
        val piece = board[from]
        if (!belongsTo(piece, whiteTurn)) return false
        val dc = (to % 8) - (from % 8)
        val dr = (to / 8) - (from / 8)
        if (kotlin.math.abs(dc) != kotlin.math.abs(dr)) return false
        val forward = if (piece.first().lowercaseChar() == 'w') -1 else 1
        val king = piece.first().isUpperCase()
        if (kotlin.math.abs(dc) == 1) {
            return forcedFrom == -1 && !captureAvailable(whiteTurn) && (king || dr == forward)
        }
        if (kotlin.math.abs(dc) == 2) return to in captureTargets(from)
        return false
    }

    fun hasAnyMove(white: Boolean): Boolean {
        for (from in board.indices) {
            if (!belongsTo(board[from], white)) continue
            if (captureTargets(from).isNotEmpty()) return true
            val piece = board[from]
            val forward = if (white) -1 else 1
            val directions = if (piece.first().isUpperCase()) listOf(-1, 1) else listOf(forward)
            for (dr in directions) for (dc in listOf(-1, 1)) {
                val row = from / 8 + dr
                val col = from % 8 + dc
                if (row in 0..7 && col in 0..7 && board[row * 8 + col].isEmpty()) return true
            }
        }
        return false
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GameBoardHeader("Dama", "$message • 2 oyuncu • Yerel", onExit)
        Column(Modifier.weight(1f).fillMaxWidth().aspectRatio(1f).background(themeColor(Color(0xFF172333), LocalTheme.current), RoundedCornerShape(14.dp)).padding(5.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)) {
            repeat(8) { row ->
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    repeat(8) { col ->
                        val index = row * 8 + col
                        val piece = board[index]
                        val dark = (row + col) % 2 == 1
                        FocusBox(Modifier.weight(1f).aspectRatio(1f), RoundedCornerShape(3.dp),
                            selected = selected == index, onClick = {
                                if (gameOver) return@FocusBox
                                if (selected < 0) {
                                    if (belongsTo(piece, whiteTurn) &&
                                        (forcedFrom == index || (forcedFrom == -1 &&
                                            (!captureAvailable(whiteTurn) || captureTargets(index).isNotEmpty())))) {
                                        selected = index
                                    }
                                } else if (selected == index && forcedFrom == -1) {
                                    selected = -1
                                } else if (canMove(selected, index)) {
                                    val from = selected
                                    val dc = (index % 8) - (from % 8)
                                    val dr = (index / 8) - (from / 8)
                                    val wasCapture = kotlin.math.abs(dc) == 2
                                    var moved = board[from]
                                    if (wasCapture) board[(from / 8 + dr / 2) * 8 + (from % 8 + dc / 2)] = ""
                                    if (moved == "w" && index / 8 == 0) moved = "W"
                                    if (moved == "b" && index / 8 == 7) moved = "B"
                                    board[index] = moved
                                    board[from] = ""

                                    if (wasCapture && captureTargets(index).isNotEmpty()) {
                                        selected = index
                                        forcedFrom = index
                                        message = "Zincir alma! Aynı taşla devam et."
                                    } else {
                                        selected = -1
                                        forcedFrom = -1
                                        whiteTurn = !whiteTurn
                                        val nextSide = if (whiteTurn) "Açık" else "Koyu"
                                        val piecesRemain = board.any { belongsTo(it, whiteTurn) }
                                        if (!piecesRemain || !hasAnyMove(whiteTurn)) {
                                            gameOver = true
                                            message = if (whiteTurn) "Koyu taşlar kazandı!" else "Açık taşlar kazandı!"
                                        } else {
                                            message = "$nextSide taşların sırası"
                                        }
                                    }
                                } else if (forcedFrom == -1 && belongsTo(piece, whiteTurn) &&
                                    (!captureAvailable(whiteTurn) || captureTargets(index).isNotEmpty())) {
                                    selected = index
                                }
                            }) { focused ->
                            Box(Modifier.fillMaxSize().background(
                                when { selected == index -> LocalTheme.current.hues.a.copy(alpha = .65f)
                                    dark -> Color(0xFF78917E)
                                    else -> Color(0xFFE6D8BD) }),
                                contentAlignment = Alignment.Center) {
                                if (piece.isNotEmpty()) {
                                    Box(Modifier.fillMaxSize(.76f).clip(RoundedCornerShape(50))
                                        .background(if (piece.first().lowercaseChar() == 'w') Color(0xFFF5F1E8) else Color(0xFF202832))
                                        .border(if (piece.first().isUpperCase()) 3.dp else 1.dp,
                                            if (piece.first().isUpperCase()) LocalTheme.current.hues.a else Color.White.copy(alpha = .35f),
                                            RoundedCornerShape(50)),
                                        contentAlignment = Alignment.Center) {
                                        Text(if (piece.first().isUpperCase()) "♛" else "●",
                                            color = if (piece.first().lowercaseChar() == 'w') Color(0xFF263342) else Color.White,
                                            fontSize = if (LocalConfiguration.current.screenWidthDp >= 900) 24.sp else 16.sp,
                                            fontWeight = FontWeight.Black)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton("Yeniden başlat", Icons.Rounded.Refresh) {
                repeat(8) { row -> repeat(8) { col ->
                    board[row * 8 + col] = when {
                        (row + col) % 2 == 0 -> ""
                        row < 3 -> "b"
                        row > 4 -> "w"
                        else -> ""
                    }
                } }
                whiteTurn = true
                selected = -1
                forcedFrom = -1
                gameOver = false
                message = "Açık taşların sırası"
            }
            GlassButton("Seçimi temizle", Icons.Rounded.ArrowBack) {
                if (forcedFrom == -1) selected = -1
            }
        }
        Text("Alma zorunludur. Bir taş rakip taşı aldıktan sonra başka alma imkânı varsa aynı taşla devam eder.",
            color = Ink.muted, fontSize = 9.sp)
    }
}

@Composable
private fun GameBackgammon(onExit: () -> Unit) {
    val points = remember {
        mutableStateListOf<Int>().apply {
            repeat(24) { add(0) }
            this[0] = 2; this[11] = 5; this[16] = 3; this[18] = 5
            this[23] = -2; this[12] = -5; this[7] = -3; this[5] = -5
        }
    }
    var whiteTurn by remember { mutableStateOf(true) }
    var selectedPoint by remember { mutableIntStateOf(-1) }
    var dice by remember { mutableStateOf(emptyList<Int>()) }
    var used by remember { mutableStateOf(emptySet<Int>()) }
    var whiteBar by remember { mutableIntStateOf(0) }
    var blackBar by remember { mutableIntStateOf(0) }
    var whiteOff by remember { mutableIntStateOf(0) }
    var blackOff by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf("Zar at ve pullarını hareket ettir.") }
    val barCount = if (whiteTurn) whiteBar else blackBar
    val finished = whiteOff == 15 || blackOff == 15

    fun allHome(): Boolean {
        if (barCount > 0) return false
        return points.indices.all { i ->
            if (whiteTurn) points[i] <= 0 || i >= 18
            else points[i] >= 0 || i <= 5
        }
    }
    // -1 pul toplama, null geçersiz hedef.
    fun destination(from: Int, die: Int): Int? {
        if (from == -2) {
            if (barCount == 0) return null
            val entry = if (whiteTurn) die - 1 else 24 - die
            val target = points[entry]
            return if (if (whiteTurn) target < -1 else target > 1) null else entry
        }
        if (from !in 0..23 || barCount > 0) return null
        if (if (whiteTurn) points[from] <= 0 else points[from] >= 0) return null
        val raw = from + if (whiteTurn) die else -die
        if (raw in 0..23) {
            val target = points[raw]
            return if (if (whiteTurn) target < -1 else target > 1) null else raw
        }
        if (!allHome() || (if (whiteTurn) from !in 18..23 else from !in 0..5)) return null
        val fartherChecker = if (whiteTurn) (from + 1 until 24).any { points[it] > 0 }
            else (0 until from).any { points[it] < 0 }
        val exact = if (whiteTurn) raw == 24 else raw == -1
        return if (exact || !fartherChecker) -1 else null
    }
    fun hasLegalMove(): Boolean = dice.indices.any { d ->
        d !in used && if (barCount > 0) destination(-2, dice[d]) != null
        else points.indices.any { destination(it, dice[d]) != null }
    }
    fun rollDice() {
        if (finished || (dice.isNotEmpty() && used.size < dice.size)) return
        val a = (1..6).random()
        val b = (1..6).random()
        dice = if (a == b) listOf(a, a, a, a) else listOf(a, b)
        used = emptySet()
        selectedPoint = -1
        status = "Zarlar: " + a + " – " + b + ". Oynanabilir hamlelerini yap."
    }
    fun move(from: Int, to: Int, dieIndex: Int): Boolean {
        if (finished || dieIndex !in dice.indices || dieIndex in used) return false
        if (destination(from, dice[dieIndex]) != to) return false
        if (from == -2) {
            if (whiteTurn) whiteBar-- else blackBar--
        } else {
            points[from] = if (whiteTurn) points[from] - 1 else points[from] + 1
        }
        if (to == -1) {
            if (whiteTurn) whiteOff++ else blackOff++
        } else {
            val target = points[to]
            if (whiteTurn && target == -1) { points[to] = 0; blackBar++ }
            else if (!whiteTurn && target == 1) { points[to] = 0; whiteBar++ }
            points[to] = if (whiteTurn) points[to] + 1 else points[to] - 1
        }
        used = used + dieIndex
        selectedPoint = -1
        status = if (whiteOff == 15) "Açık oyuncu kazandı!"
            else if (blackOff == 15) "Koyu oyuncu kazandı!"
            else "Hamle yapıldı. Kalan zarı kullan."
        return true
    }
    fun finishTurn() {
        if (dice.isEmpty()) return
        if (used.size < dice.size && hasLegalMove()) {
            status = "Önce mümkün olan hamleleri yapmalısın."
            return
        }
        whiteTurn = !whiteTurn
        dice = emptyList(); used = emptySet(); selectedPoint = -1
        status = if (whiteTurn) "Açık oyuncunun sırası • Zar at." else "Koyu oyuncunun sırası • Zar at."
    }
    fun selectPoint(point: Int, count: Int) {
        if (finished || dice.isEmpty() || used.size == dice.size) return
        if (selectedPoint == -2) {
            val d = dice.indices.firstOrNull { it !in used && destination(-2, dice[it]) == point }
            if (d != null) move(-2, point, d)
        } else if (barCount > 0) {
            selectedPoint = -2
            status = "Önce bardaki pulunu oyuna sokmalısın."
            return
        } else if (selectedPoint == -1) {
            if ((whiteTurn && count > 0) || (!whiteTurn && count < 0)) selectedPoint = point
        } else if (selectedPoint == point) selectedPoint = -1
        else {
            val d = dice.indices.firstOrNull { it !in used && destination(selectedPoint, dice[it]) == point }
            if (d != null) move(selectedPoint, point, d)
            else if ((whiteTurn && count > 0) || (!whiteTurn && count < 0)) selectedPoint = point
        }
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        GameBoardHeader("Tavla", status, onExit)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("AÇIK • " + whiteOff + "/15", color = Color(0xFFE8DCC5), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                dice.forEachIndexed { i, die ->
                    Box(Modifier.size(31.dp).clip(RoundedCornerShape(8.dp))
                        .background(if (i in used) Color(0xFF526070) else Color(0xFFF2EBDD)), contentAlignment = Alignment.Center) {
                        Text(if (i in used) "✓" else die.toString(), color = Color(0xFF202B39), fontSize = 17.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
            Text("KOYU • " + blackOff + "/15", color = Color(0xFFB7C7D8), fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
            FocusBox(Modifier.weight(1f).height(34.dp), RoundedCornerShape(8.dp), selected = selectedPoint == -2,
                onClick = { if (barCount > 0 && dice.isNotEmpty()) { selectedPoint = -2; status = "Bardaki pul için giriş noktasını seç." } }) {
                Box(Modifier.fillMaxSize().background(Color(0xFF49372C), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    Text("BAR • Açık " + whiteBar + " / Koyu " + blackBar, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
            Box(Modifier.width(78.dp).height(34.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF49372C)), contentAlignment = Alignment.Center) {
                Text("TOPLANAN\n" + whiteOff + " : " + blackOff, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }
        Column(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFF67452F)).padding(7.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                (23 downTo 12).forEach { point ->
                    val count = points[point]
                    FocusBox(Modifier.weight(1f).fillMaxHeight(), RoundedCornerShape(5.dp), selected = selectedPoint == point,
                        onClick = { selectPoint(point, count) }) { focused ->
                        Column(Modifier.fillMaxSize().background(if (focused) Color(0xFFB9A06C) else if (point % 2 == 0) Color(0xFFB47B4D) else Color(0xFFDFC89B), RoundedCornerShape(5.dp)),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Top) {
                            Text((point + 1).toString(), color = Color(0xFF382719), fontSize = 8.sp)
                            repeat(kotlin.math.abs(count).coerceAtMost(5)) {
                                Box(Modifier.fillMaxWidth(.82f).weight(1f).clip(RoundedCornerShape(50))
                                    .background(if (count > 0) Color(0xFFF4E9D2) else Color(0xFF26313D))
                                    .border(1.dp, Color.Black.copy(alpha = .3f), RoundedCornerShape(50)))
                            }
                            if (kotlin.math.abs(count) > 5) Text(count.toString(), color = Color(0xFF382719), fontSize = 8.sp)
                        }
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(5.dp).background(Color(0xFF33271E)))
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                (0..11).forEach { point ->
                    val count = points[point]
                    FocusBox(Modifier.weight(1f).fillMaxHeight(), RoundedCornerShape(5.dp), selected = selectedPoint == point,
                        onClick = { selectPoint(point, count) }) { focused ->
                        Column(Modifier.fillMaxSize().background(if (focused) Color(0xFFB9A06C) else if (point % 2 == 0) Color(0xFFDFC89B) else Color(0xFFB47B4D), RoundedCornerShape(5.dp)),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                            if (kotlin.math.abs(count) > 5) Text(count.toString(), color = Color(0xFF382719), fontSize = 8.sp)
                            repeat(kotlin.math.abs(count).coerceAtMost(5)) {
                                Box(Modifier.fillMaxWidth(.82f).weight(1f).clip(RoundedCornerShape(50))
                                    .background(if (count > 0) Color(0xFFF4E9D2) else Color(0xFF26313D))
                                    .border(1.dp, Color.Black.copy(alpha = .3f), RoundedCornerShape(50)))
                            }
                            Text((point + 1).toString(), color = Color(0xFF382719), fontSize = 8.sp)
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GlassButton("Zar at", Icons.Rounded.Refresh) { rollDice() }
            GlassButton("Pulu topla", Icons.Rounded.ArrowBack) {
                if (selectedPoint in 0..23 && allHome()) {
                    val d = dice.indices.firstOrNull { it !in used && destination(selectedPoint, dice[it]) == -1 }
                    if (d != null) move(selectedPoint, -1, d) else status = "Bu pul için uygun toplama zarı yok."
                } else status = "Toplamak için tüm pulların ev bölgesinde olmalı."
            }
            GlassButton("Sırayı bitir", Icons.Rounded.SportsEsports) { finishTurn() }
            GlassButton("Yeni oyun", Icons.Rounded.Refresh) {
                repeat(24) { points[it] = 0 }
                points[0] = 2; points[11] = 5; points[16] = 3; points[18] = 5
                points[23] = -2; points[12] = -5; points[7] = -3; points[5] = -5
                whiteTurn = true; selectedPoint = -1; dice = emptyList(); used = emptySet()
                whiteBar = 0; blackBar = 0; whiteOff = 0; blackOff = 0
                status = "Zar at ve pullarını hareket ettir."
            }
        }
        Text("Bar önceliği • Tek pul kırma • Çift zar • Ev bölgesinde toplama • 15 pul tamamlayan kazanır",
            color = Ink.muted, fontSize = 9.sp)
    }
}

@Composable
private fun Game2048(onExit: () -> Unit) {
    androidx.compose.runtime.DisposableEffect(Unit) {
        HayalGameRemoteInput.focusNavigation = false
        onDispose { HayalGameRemoteInput.focusNavigation = true }
    }
    val context = LocalContext.current
    val fourTileChance = 10
    val boardFocusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    androidx.compose.runtime.LaunchedEffect(Unit) { boardFocusRequester.requestFocus() }
    var board by remember { mutableStateOf(List(16) { if (it == 5) 2 else 0 }) }
    var score by remember { mutableStateOf(0) }
    fun move(direction: Int) {
        val (next, mergeScore) = move2048(board, direction, fourTileChance)
        if (next != board) { score += mergeScore; board = next }
    }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        HayalGameRemoteInput.actions.collect { action ->
            when (action) {
                "up" -> move(0)
                "right" -> move(1)
                "down" -> move(2)
                "left" -> move(3)
                "ok" -> { board = List(16) { if (it == 5) 2 else 0 }; score = 0 }
            }
        }
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GameBoardHeader("2048", "Puan: $score  •  Ok tuşları veya ekrandaki yönler", onExit)
        Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth().weight(1f).background(themeColor(Color(0xFF182334), LocalTheme.current), RoundedCornerShape(18.dp)).padding(8.dp)
                .focusRequester(boardFocusRequester).onPreviewKeyEvent { e ->
                    if (e.type == KeyEventType.KeyDown) when (e.key) {
                        Key.DirectionUp -> { move(0); true }
                        Key.DirectionRight -> { move(1); true }
                        Key.DirectionDown -> { move(2); true }
                        Key.DirectionLeft -> { move(3); true }
                        else -> false
                    } else false
                }.focusable()) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(4) { r ->
                        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            repeat(4) { c ->
                                val value = board[r * 4 + c]
                                Box(Modifier.weight(1f).aspectRatio(1f).background(tileColor(value, LocalTheme.current), RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) {
                                    Text(if (value == 0) "" else value.toString(), color = if (value >= 8) Color.White else themeColor(Color(0xFF182334), LocalTheme.current), fontSize = 20.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GlassButton("←", Icons.Rounded.ArrowBack) { move(3) }
                GlassButton("↑", Icons.Rounded.ArrowBack) { move(0) }
                GlassButton("↓", Icons.Rounded.ArrowBack) { move(2) }
                GlassButton("→", Icons.Rounded.ArrowBack) { move(1) }
                GlassButton("Sıfırla", Icons.Rounded.Refresh) { board = List(16) { if (it == 5) 2 else 0 }; score = 0 }
            }
        }
    }
}

private fun tileColor(value: Int, theme: AppTheme): Color = when (value) {
    0 -> themeColor(Color(0xFF29384B), theme); 2 -> themeColor(Color(0xFFE8E4DA), theme); 4 -> themeColor(Color(0xFFE7D8B8), theme)
    8 -> themeColor(Color(0xFFF2B46C), theme); 16 -> themeColor(Color(0xFFF18B58), theme); 32 -> themeColor(Color(0xFFED704F), theme)
    64 -> themeColor(Color(0xFFE84C3D), theme); else -> themeColor(Color(0xFF8B6CE8), theme)
}

@Composable
private fun GameMemory(onExit: () -> Unit) {
    val context = LocalContext.current
    val pairCount = 8
    val symbols = remember(pairCount) { listOf("🍒", "🍋", "🍇", "🍉", "⭐", "🚀", "🎮", "⚽").take(pairCount).flatMap { listOf(it, it) }.shuffled() }
    val open = remember { mutableStateListOf<Int>() }
    val matched = remember { mutableStateListOf<Int>() }
    var activePlayer by remember { mutableIntStateOf(1) }
    var scoreOne by remember { mutableIntStateOf(0) }
    var scoreTwo by remember { mutableIntStateOf(0) }
    var resolvingMismatch by remember { mutableStateOf(false) }
    val mismatch = open.size == 2 && symbols[open[0]] != symbols[open[1]]
    androidx.compose.runtime.LaunchedEffect(mismatch) {
        if (mismatch) {
            resolvingMismatch = true
            kotlinx.coroutines.delay(900)
            open.clear()
            activePlayer = if (activePlayer == 1) 2 else 1
            resolvingMismatch = false
        }
    }
    val complete = matched.size == symbols.size
    val result = if (complete) when {
        scoreOne > scoreTwo -> "1. oyuncu kazandı!"
        scoreTwo > scoreOne -> "2. oyuncu kazandı!"
        else -> "Berabere!"
    } else "Sıra: Oyuncu $activePlayer"
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GameBoardHeader("Hafıza Kartları • 2 oyuncu", result, onExit)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Text("1. OYUNCU  •  $scoreOne", color = if (activePlayer == 1) LocalTheme.current.hues.a else Ink.muted,
                fontSize = 11.sp, fontWeight = FontWeight.Black)
            Text("2. OYUNCU  •  $scoreTwo", color = if (activePlayer == 2) LocalTheme.current.hues.a else Ink.muted,
                fontSize = 11.sp, fontWeight = FontWeight.Black)
        }
        Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            repeat((symbols.size + 3) / 4) { row ->
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    repeat(4) { col ->
                        val index = row * 4 + col
                        if (index < symbols.size) {
                            val shown = index in open || index in matched
                            FocusBox(Modifier.weight(1f).aspectRatio(1f), RoundedCornerShape(14.dp),
                                onClick = {
                                    if (!complete && !resolvingMismatch && !shown && open.size < 2) {
                                        open.add(index)
                                        if (open.size == 2 && symbols[open[0]] == symbols[open[1]]) {
                                            matched.addAll(open)
                                            if (activePlayer == 1) scoreOne++ else scoreTwo++
                                            open.clear()
                                        }
                                    }
                                }) { focused ->
                                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp))
                                    .background(when {
                                        shown -> Color(0xFF203D54)
                                        focused -> LocalTheme.current.hues.a.copy(alpha = .32f)
                                        else -> themeColor(Color(0xFF172638), LocalTheme.current)
                                    })
                                    .border(if (focused) 2.dp else 1.dp,
                                        if (focused) LocalTheme.current.hues.a else Color.White.copy(alpha = .12f),
                                        RoundedCornerShape(14.dp)),
                                    contentAlignment = Alignment.Center) {
                                    Text(if (shown) symbols[index] else "?", color = Color.White,
                                        fontSize = 27.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            Spacer(Modifier.weight(1f).aspectRatio(1f))
                        }
                    }
                }
            }
        }
        if (resolvingMismatch) {
            Text("Eşleşmedi • Sıra değişiyor…", color = Ink.muted, fontSize = 10.sp)
        }
        GlassButton("Yeni oyun", Icons.Rounded.Refresh) {
            open.clear()
            matched.clear()
            activePlayer = 1
            scoreOne = 0
            scoreTwo = 0
            resolvingMismatch = false
        }
    }
}

@Composable
private fun GamePongTv(onExit: () -> Unit) {
    androidx.compose.runtime.DisposableEffect(Unit) {
        HayalGameRemoteInput.focusNavigation = false
        onDispose { HayalGameRemoteInput.focusNavigation = true }
    }
    var ballX by remember { mutableStateOf(.5f) }
    var ballY by remember { mutableStateOf(.5f) }
    var velocityX by remember { mutableStateOf(.009f) }
    var velocityY by remember { mutableStateOf(.006f) }
    var playerY by remember { mutableStateOf(.5f) }
    var cpuY by remember { mutableStateOf(.5f) }
    var score by remember { mutableIntStateOf(0) }
    var misses by remember { mutableIntStateOf(0) }
    val boardFocusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    androidx.compose.runtime.LaunchedEffect(Unit) { boardFocusRequester.requestFocus() }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        HayalGameRemoteInput.actions.collect { action ->
            when (action) {
                "up" -> playerY = (playerY - .075f).coerceIn(.14f, .86f)
                "down" -> playerY = (playerY + .075f).coerceIn(.14f, .86f)
                "ok" -> { ballX=.5f; ballY=.5f; velocityX=.009f; velocityY=.006f; playerY=.5f; cpuY=.5f; score=0; misses=0 }
            }
        }
    }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(16)
            var x = ballX + velocityX
            var y = ballY + velocityY
            var vx = velocityX
            var vy = velocityY
            if (y < .025f || y > .975f) vy = -vy
            if (x < .075f && kotlin.math.abs(y - playerY) < .17f) {
                vx = kotlin.math.abs(vx) * 1.035f
                vy += (y - playerY) * .012f
            } else if (x < .025f) {
                misses++
                x = .5f; y = .5f; vx = .009f
            }
            if (x > .925f && kotlin.math.abs(y - cpuY) < .17f) vx = -kotlin.math.abs(vx)
            else if (x > .975f) {
                score++
                x = .5f; y = .5f; vx = -.009f
            }
            cpuY += (y - cpuY).coerceIn(-.0045f, .0045f)
            ballX = x.coerceIn(.02f, .98f)
            ballY = y.coerceIn(.02f, .98f)
            velocityX = vx.coerceIn(-.018f, .018f)
            velocityY = vy.coerceIn(-.014f, .014f)
        }
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GameBoardHeader("Pong TV", "Sayı: $score  •  Kaçan: $misses  •  Kumanda ↑ ↓", onExit)
        FocusBox(Modifier.fillMaxWidth().weight(1f).focusRequester(boardFocusRequester), RoundedCornerShape(18.dp), onClick = {}) { focused ->
            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF071521))
                .border(if (focused) 2.dp else 1.dp, if (focused) Color(0xFF63B8FF) else Color.White.copy(alpha=.12f), RoundedCornerShape(18.dp))
                .onPreviewKeyEvent { e ->
                    if (e.type != KeyEventType.KeyDown) false else when (e.key) {
                        Key.DirectionUp -> { playerY = (playerY - .075f).coerceIn(.14f, .86f); true }
                        Key.DirectionDown -> { playerY = (playerY + .075f).coerceIn(.14f, .86f); true }
                        else -> false
                    }
                }) {
                Canvas(Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    for (i in 0..12) drawRect(Color.White.copy(alpha=.10f), Offset(w*.5f-1f, h*i/13f), Size(2f, h/26f))
                    drawRoundRect(Color(0xFF63B8FF), Offset(w*.055f, h*(playerY-.14f)), Size(w*.025f, h*.28f), cornerRadius=androidx.compose.ui.geometry.CornerRadius(12f))
                    drawRoundRect(Color(0xFFFFC66D), Offset(w*.92f, h*(cpuY-.14f)), Size(w*.025f, h*.28f), cornerRadius=androidx.compose.ui.geometry.CornerRadius(12f))
                    drawCircle(Color.White, radius=size.minDimension*.022f, center=Offset(w*ballX, h*ballY))
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton("↑ Yukarı", Icons.Rounded.ArrowBack) { playerY = (playerY - .09f).coerceIn(.14f, .86f) }
            GlassButton("↓ Aşağı", Icons.Rounded.ArrowBack) { playerY = (playerY + .09f).coerceIn(.14f, .86f) }
            GlassButton("Yeniden başlat", Icons.Rounded.Refresh) {
                ballX=.5f; ballY=.5f; velocityX=.009f; velocityY=.006f
                playerY=.5f; cpuY=.5f; score=0; misses=0
            }
        }
        Text("Mavi raket senin • Altın raket rakip • Topu kaçırmadan karşıya gönder.",
            color = Ink.muted, fontSize = 9.sp)
    }
}

@Composable
private fun GameSnakeTv(onExit: () -> Unit) {
    androidx.compose.runtime.DisposableEffect(Unit) {
        HayalGameRemoteInput.focusNavigation = false
        onDispose { HayalGameRemoteInput.focusNavigation = true }
    }
    val cols = 20
    val rows = 12
    var snake by remember { mutableStateOf(listOf(105, 104, 103)) }
    var direction by remember { mutableIntStateOf(1) }
    var food by remember { mutableIntStateOf(147) }
    var score by remember { mutableIntStateOf(0) }
    var gameOver by remember { mutableStateOf(false) }
    val boardFocusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    androidx.compose.runtime.LaunchedEffect(Unit) { boardFocusRequester.requestFocus() }

    fun turn(next: Int) {
        if (next != -direction) direction = next
    }
    fun restart() {
        snake = listOf(105, 104, 103); direction = 1; food = 147; score = 0; gameOver = false
    }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        HayalGameRemoteInput.actions.collect { action ->
            when (action) {
                "up" -> turn(0)
                "right" -> turn(1)
                "down" -> turn(2)
                "left" -> turn(3)
                "ok" -> if (gameOver) restart()
            }
        }
    }
    androidx.compose.runtime.LaunchedEffect(gameOver) {
        while (!gameOver) {
            kotlinx.coroutines.delay(170)
            val head = snake.first()
            val x = head % cols
            val y = head / cols
            val nx = x + if (direction == 1) 1 else if (direction == 3) -1 else 0
            val ny = y + if (direction == 2) 1 else if (direction == 0) -1 else 0
            val next = ny * cols + nx
            val growing = next == food
            val body = if (growing) snake else snake.dropLast(1)
            if (nx !in 0 until cols || ny !in 0 until rows || next in body) {
                gameOver = true
            } else {
                snake = listOf(next) + body
                if (growing) {
                    score += 10
                    food = (0 until cols*rows).filter { it !in snake }.randomOrNull() ?: food
                }
            }
        }
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GameBoardHeader("Yılan TV", if (gameOver) "Oyun bitti • Puan: $score" else "Puan: $score  •  D-pad ile yön ver", onExit)
        FocusBox(Modifier.fillMaxWidth().weight(1f).focusRequester(boardFocusRequester), RoundedCornerShape(16.dp), onClick = {}) { focused ->
            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF071521))
                .border(if (focused) 2.dp else 1.dp, if (focused) Color(0xFF63B8FF) else Color.White.copy(alpha=.12f), RoundedCornerShape(16.dp))
                .onPreviewKeyEvent { e ->
                    if (e.type != KeyEventType.KeyDown || gameOver) false else when (e.key) {
                        Key.DirectionUp -> { turn(0); true }
                        Key.DirectionRight -> { turn(1); true }
                        Key.DirectionDown -> { turn(2); true }
                        Key.DirectionLeft -> { turn(3); true }
                        else -> false
                    }
                }) {
                Canvas(Modifier.fillMaxSize().padding(8.dp)) {
                    val cw = size.width / cols
                    val ch = size.height / rows
                    drawRect(Color(0xFF0D2230))
                    for (i in 0 until cols*rows) {
                        val x = (i % cols) * cw
                        val y = (i / cols) * ch
                        if (i == food) drawRoundRect(Color(0xFFFF6B6B), Offset(x+cw*.18f,y+ch*.18f), Size(cw*.64f,ch*.64f), cornerRadius=androidx.compose.ui.geometry.CornerRadius(cw*.25f))
                        if (i in snake) drawRoundRect(if (i == snake.firstOrNull()) Color(0xFF9EF07A) else Color(0xFF39B77A),
                            Offset(x+cw*.08f,y+ch*.08f), Size(cw*.84f,ch*.84f), cornerRadius=androidx.compose.ui.geometry.CornerRadius(cw*.2f))
                    }
                }
                if (gameOver) Text("OYUN BİTTİ", Modifier.align(Alignment.Center)
                    .background(Color(0xDD071521), RoundedCornerShape(12.dp)).padding(14.dp),
                    color=Color.White, fontWeight=FontWeight.Black, fontSize=24.sp)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton("Yeniden başlat", Icons.Rounded.Refresh) { restart() }
            GlassButton("↑", Icons.Rounded.ArrowBack) { turn(0) }
            GlassButton("←", Icons.Rounded.ArrowBack) { turn(3) }
            GlassButton("↓", Icons.Rounded.ArrowBack) { turn(2) }
            GlassButton("→", Icons.Rounded.ArrowBack) { turn(1) }
        }
        Text("Yemleri topla • Kendine ve duvarlara çarpma • Her yem 10 puan.",
            color = Ink.muted, fontSize = 9.sp)
    }
}

