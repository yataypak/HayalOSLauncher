@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
package com.hayalos.launcher

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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

private data class HayalGameInfo(val id: String, val title: String, val category: String, val players: String, val description: String, val symbol: String)

@Composable
fun GamesPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val screenWidth = LocalConfiguration.current.screenWidthDp
    var selected by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("Hepsi") }
    BackHandler(enabled = selected.isNotBlank()) { selected = "" }

    val games = listOf(
        HayalGameInfo("2048", "2048", "Arcade", "1 oyuncu", "Sayıları birleştir, rekorunu kır.", "2048"),
        HayalGameInfo("tic", "XOX Arena", "Arcade", "2 oyuncu", "İki kişilik hızlı arena mücadelesi.", "✕"),
        HayalGameInfo("connect", "Dört Sırada", "Arcade", "2 oyuncu", "Dört taşı aynı çizgide birleştir.", "●"),
        HayalGameInfo("memory", "Hafıza Kartları", "Arcade", "1–2 oyuncu", "Eşleşen kartları bul ve hafızanı sına.", "◈"),
        HayalGameInfo("chess", "Satranç", "Strateji", "2 oyuncu", "Klasik satranç, kumanda ve gamepad kontrolü.", "♟"),
        HayalGameInfo("checkers", "Dama", "Strateji", "2 oyuncu", "Taşlarını ilerlet, rakibini mat et.", "◉"),
        HayalGameInfo("backgammon", "Tavla", "Strateji", "2 oyuncu", "Zarını at, pullarını topla.", "🎲"),
        HayalGameInfo("retro_redox", "RedoX Retro", "Retro", "Tek / çok oyuncu", "Klasik konsol ve arcade oyunları için retro merkez.", "👾"),
        HayalGameInfo("retro_lemuroid", "Lemuroid", "Retro", "Tek / çok oyuncu", "Çoklu konsol emülatörü ve gamepad desteği.", "🕹"),
        HayalGameInfo("retro_picoplay", "PicoPlay", "Retro", "1 oyuncu", "8-bit PICO tarzı oyun dünyası.", "🟪")
    )
    val categories = listOf("Hepsi", "Arcade", "Strateji", "Retro")
    val visible = games.filter { category == "Hepsi" || it.category == category }
    val horizontalPadding = if (screenWidth >= 1200) 34.dp else if (screenWidth >= 700) 24.dp else 14.dp
    val minCardWidth = if (screenWidth >= 1200) 250.dp else if (screenWidth >= 700) 205.dp else 148.dp

    if (selected.isNotBlank()) {
        Box(Modifier.fillMaxSize().background(themeColor(Color(0xFF080D18), LocalTheme.current)).padding(horizontal = horizontalPadding, vertical = 14.dp)) {
            when (selected) {
                "2048" -> Game2048 { selected = "" }
                "tic" -> GameTicTacToe { selected = "" }
                "connect" -> GameConnectFour { selected = "" }
                "memory" -> GameMemory { selected = "" }
                "chess" -> GameChess { selected = "" }
                "checkers" -> GameCheckers { selected = "" }
                "backgammon" -> GameBackgammon { selected = "" }
            }
        }
        return
    }

    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF080D18), Color(0xFF101A2B), Color(0xFF080D18))))
            .padding(horizontal = horizontalPadding, vertical = if (screenWidth >= 900) 22.dp else 12.dp),
        verticalArrangement = Arrangement.spacedBy(if (screenWidth >= 900) 18.dp else 12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("HAYALOS ARCADE", color = LocalTheme.current.hues.a,
                    fontSize = if (screenWidth >= 900) 12.sp else 9.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                Text("Oyun Merkezi", color = Color.White,
                    fontSize = if (screenWidth >= 1200) 32.sp else if (screenWidth >= 700) 27.sp else 22.sp,
                    fontWeight = FontWeight.Black)
                Text("Kumanda • Gamepad • Dokunmatik", color = Color(0xFF9BAAC0), fontSize = 10.sp)
            }
            FocusBox(Modifier.size(if (screenWidth >= 700) 48.dp else 40.dp), RoundedCornerShape(14.dp), onClick = onBack) { focused ->
                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp))
                    .background(if (focused) LocalTheme.current.hues.a.copy(alpha = .25f) else Color(0xFF1A2940))
                    .border(1.dp, if (focused) LocalTheme.current.hues.a else Color.White.copy(alpha = .12f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center) {
                    Text("✕", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Box(
            Modifier.fillMaxWidth().height(if (screenWidth >= 1200) 205.dp else if (screenWidth >= 700) 174.dp else 136.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF243C63), Color(0xFF482C68), Color(0xFF142C43))))
                .border(1.dp, LocalTheme.current.hues.a.copy(alpha = .38f), RoundedCornerShape(22.dp))
                .padding(if (screenWidth >= 700) 22.dp else 15.dp)
        ) {
            Column(Modifier.align(Alignment.CenterStart).fillMaxWidth(.78f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("OYUN MODU AÇIK", color = LocalTheme.current.hues.a, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.6.sp)
                Text("Eğlenceye\nhemen başla", color = Color.White,
                    fontSize = if (screenWidth >= 1200) 34.sp else if (screenWidth >= 700) 28.sp else 21.sp,
                    fontWeight = FontWeight.Black, lineHeight = if (screenWidth >= 700) 32.sp else 24.sp)
                Text("TV ekranına göre tasarlandı. Kumandanla seç, oynamaya başla.", color = Color(0xFFD3DCEC),
                    fontSize = if (screenWidth >= 700) 11.sp else 9.sp, maxLines = 2)
            }
            Text("🎮", Modifier.align(Alignment.CenterEnd), color = Color.White,
                fontSize = if (screenWidth >= 1200) 76.sp else if (screenWidth >= 700) 62.sp else 45.sp)
        }

        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).focusGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            categories.forEach { item ->
                HayalCategoryChip(item, selected = category == item, onClick = { category = item })
            }
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(if (category == "Hepsi") "TÜM OYUNLAR" else category.uppercase(),
                color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
            Spacer(Modifier.weight(1f))
            Text("${visible.size} OYUN", color = LocalTheme.current.hues.a, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }

        androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = minCardWidth),
            modifier = Modifier.weight(1f).fillMaxWidth().focusRestorer(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(visible, key = { it.id }) { game ->
                FocusBox(Modifier.fillMaxWidth().aspectRatio(if (screenWidth >= 900) 1.48f else 1.22f),
                    RoundedCornerShape(18.dp), onClick = {
                        when (game.id) {
                            "retro_redox" -> launchRetroCompanion(context, "io.github.byredoxxx.redoxgaming",
                                "https://github.com/ByReDoxXx/redox-gaming/releases")
                            "retro_lemuroid" -> launchRetroCompanion(context, "com.swordfish.lemuroid",
                                "https://f-droid.org/packages/com.swordfish.lemuroid/")
                            "retro_picoplay" -> launchRetroCompanion(context, "com.birth1mark.picoplay.full",
                                "https://github.com/birth1mark/picoplay-android/releases")
                            else -> selected = game.id
                        }
                    }) { focused ->
                    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp))
                        .background(Brush.linearGradient(listOf(
                            if (focused) LocalTheme.current.hues.a.copy(alpha = .34f) else Color(0xFF192B43),
                            Color(0xFF20233B), Color(0xFF111C2D)
                        )))
                        .border(if (focused) 2.dp else 1.dp,
                            if (focused) LocalTheme.current.hues.a else Color.White.copy(alpha = .10f), RoundedCornerShape(18.dp))
                        .padding(if (screenWidth >= 700) 16.dp else 11.dp)
                    ) {
                        Text(game.symbol, Modifier.align(Alignment.TopEnd), color = LocalTheme.current.hues.a,
                            fontSize = if (screenWidth >= 900) 43.sp else 32.sp, fontWeight = FontWeight.Black)
                        Column(Modifier.align(Alignment.BottomStart), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(game.category.uppercase(), color = LocalTheme.current.hues.a,
                                fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                            Text(game.title, color = Color.White,
                                fontSize = if (screenWidth >= 900) 18.sp else 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text(game.players, color = Color(0xFFB5C2D3), fontSize = 9.sp)
                            Text("BAŞLAT  →", color = if (focused) Color.White else LocalTheme.current.hues.a,
                                fontSize = 9.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
    }
}

private fun launchRetroCompanion(context: android.content.Context, packageName: String, fallbackUrl: String) {
    runCatching {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (launchIntent != null) {
            launchIntent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
        } else {
            val webIntent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(fallbackUrl))
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(webIntent)
        }
    }.onFailure {
        android.widget.Toast.makeText(context, "Retro uygulaması açılamadı.", android.widget.Toast.LENGTH_SHORT).show()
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
private fun Game2048(onExit: () -> Unit) {
    val context = LocalContext.current
    val fourTileChance = 10
    var board by remember { mutableStateOf(List(16) { if (it == 5) 2 else 0 }) }
    var score by remember { mutableStateOf(0) }
    fun move(direction: Int) {
        val (next, mergeScore) = move2048(board, direction, fourTileChance)
        if (next != board) { score += mergeScore; board = next }
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GameBoardHeader("2048", "Puan: $score  •  Ok tuşları veya ekrandaki yönler", onExit)
        Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth().weight(1f).background(themeColor(Color(0xFF182334), LocalTheme.current), RoundedCornerShape(18.dp)).padding(8.dp)
                .onPreviewKeyEvent { e ->
                    if (e.type == KeyEventType.KeyDown) when (e.key) {
                        Key.DirectionUp -> { move(0); true }
                        Key.DirectionRight -> { move(1); true }
                        Key.DirectionDown -> { move(2); true }
                        Key.DirectionLeft -> { move(3); true }
                        else -> false
                    } else false
                }) {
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