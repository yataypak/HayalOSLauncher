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

internal object HayalGamePrefs {
    private const val FILE = "hayalos_games"
    private fun prefs(context: android.content.Context) = context.getSharedPreferences(FILE, android.content.Context.MODE_PRIVATE)
    fun cardSize(context: android.content.Context) = prefs(context).getInt("card_size", 155).coerceIn(120, 220)
    fun setCardSize(context: android.content.Context, value: Int) { prefs(context).edit().putInt("card_size", value.coerceIn(120, 220)).apply() }
    fun showDescriptions(context: android.content.Context) = prefs(context).getBoolean("show_descriptions", true)
    fun setShowDescriptions(context: android.content.Context, value: Boolean) { prefs(context).edit().putBoolean("show_descriptions", value).apply() }
    fun showCategories(context: android.content.Context) = prefs(context).getBoolean("show_categories", true)
    fun setShowCategories(context: android.content.Context, value: Boolean) { prefs(context).edit().putBoolean("show_categories", value).apply() }
    fun showPlayerCount(context: android.content.Context) = prefs(context).getBoolean("show_player_count", true)
    fun setShowPlayerCount(context: android.content.Context, value: Boolean) { prefs(context).edit().putBoolean("show_player_count", value).apply() }
    fun memoryPairs(context: android.content.Context) = prefs(context).getInt("memory_pairs", 8).coerceIn(4, 8)
    fun setMemoryPairs(context: android.content.Context, value: Int) { prefs(context).edit().putInt("memory_pairs", value.coerceIn(4, 8)).apply() }
    fun fourTileChance(context: android.content.Context) = prefs(context).getInt("four_tile_chance", 10).coerceIn(0, 50)
    fun setFourTileChance(context: android.content.Context, value: Int) { prefs(context).edit().putInt("four_tile_chance", value.coerceIn(0, 50)).apply() }
    fun showInstalledGames(context: android.content.Context) = prefs(context).getBoolean("show_installed_games", true)
    fun setShowInstalledGames(context: android.content.Context, value: Boolean) { prefs(context).edit().putBoolean("show_installed_games", value).apply() }
    fun favoritesFirst(context: android.content.Context) = prefs(context).getBoolean("favorites_first", true)
    fun setFavoritesFirst(context: android.content.Context, value: Boolean) { prefs(context).edit().putBoolean("favorites_first", value).apply() }
    fun showSearch(context: android.content.Context) = prefs(context).getBoolean("show_search", true)
    fun setShowSearch(context: android.content.Context, value: Boolean) { prefs(context).edit().putBoolean("show_search", value).apply() }
    fun showLastPlayed(context: android.content.Context) = prefs(context).getBoolean("show_last_played", true)
    fun setShowLastPlayed(context: android.content.Context, value: Boolean) { prefs(context).edit().putBoolean("show_last_played", value).apply() }
    fun showControlTags(context: android.content.Context) = prefs(context).getBoolean("show_control_tags", true)
    fun setShowControlTags(context: android.content.Context, value: Boolean) { prefs(context).edit().putBoolean("show_control_tags", value).apply() }
    fun showHeroBanner(context: android.content.Context) = prefs(context).getBoolean("show_hero_banner", true)
    fun setShowHeroBanner(context: android.content.Context, value: Boolean) { prefs(context).edit().putBoolean("show_hero_banner", value).apply() }
    fun alphabeticalSort(context: android.content.Context) = prefs(context).getBoolean("alphabetical_sort", false)
    fun setAlphabeticalSort(context: android.content.Context, value: Boolean) { prefs(context).edit().putBoolean("alphabetical_sort", value).apply() }
    fun defaultCategory(context: android.content.Context) = prefs(context).getString("default_category", "Tümü") ?: "Tümü"
    fun setDefaultCategory(context: android.content.Context, value: String) { prefs(context).edit().putString("default_category", value).apply() }
}

private data class HayalGameInfo(val id: String, val title: String, val category: String, val players: String, val description: String, val symbol: String)
private data class HayalInstalledGame(val packageName: String, val title: String)

private fun loadInstalledGameIcon(context: android.content.Context, packageName: String): Bitmap? = runCatching {
    val drawable = context.packageManager.getApplicationIcon(packageName)
    val width = drawable.intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(128) ?: 96
    val height = drawable.intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(128) ?: 96
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, width, height)
    drawable.draw(canvas)
    bitmap
}.getOrNull()
private val hayalGames = listOf(
    HayalGameInfo("2048", "2048", "Arcade", "1 oyuncu", "Sayıları birleştir, 2048'e ulaş.", "²⁰⁴⁸"),
    HayalGameInfo("tic", "XOX Arena", "Arcade", "2 oyuncu", "Kumandayla hücre seç, üç sembolü sırala.", "✕  ○"),
    HayalGameInfo("connect", "Dört Sırada", "Arcade", "2 oyuncu", "Dört taşı yatay, dikey veya çapraz diz.", "●"),
    HayalGameInfo("memory", "Hafıza Kartları", "Arcade", "1–2 oyuncu", "Eşleşen sembol çiftlerini bul.", "◈"),
    HayalGameInfo("chess", "Satranç", "TV Klasikleri", "2 oyuncu", "Kumanda veya gamepad ile satranç oyna.", "♟"),
    HayalGameInfo("checkers", "Dama", "TV Klasikleri", "2 oyuncu", "Taşlarını ilerlet, rakip taşları al ve dama ol.", "◉"),
    HayalGameInfo("backgammon", "Tavla", "TV Klasikleri", "2 oyuncu", "Zarları kullan, pullarını topla ve rakibinden önce bitir.", "🎲"),
    HayalGameInfo("retro_redox", "RedoX Retro Merkezi", "Retro Konsol", "Tek / çok oyuncu", "Arcade, NES, SNES, Sega, Atari ve daha fazlası. Ayrı retro oyun uygulamasını aç.", "👾"),
    HayalGameInfo("retro_lemuroid", "Lemuroid Emülatör", "Retro Konsol", "Tek / çok oyuncu", "Birçok klasik konsol ve arcade sistemini gamepad ile çalıştır.", "🕹"),
    HayalGameInfo("retro_picoplay", "PicoPlay 8-Bit Arcade", "Retro Konsol", "1 oyuncu", "8-bit PICO-8 tarzı oyunlar, kartuş mağazası ve gamepad desteği.", "🟪")
)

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
                Text("Eğlenceye
hemen başla", color = Color.White,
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

private data class HayalCard(val rank: String, val suit: String) {
    val label: String get() = "$rank$suit"
}

@Composable
private fun GamePisti(onExit: () -> Unit) {
    val suits = listOf("♠", "♥", "♦", "♣")
    val ranks = listOf("A", "2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K")
    fun freshDeck() = ranks.flatMap { rank -> suits.map { suit -> HayalCard(rank, suit) } }.shuffled()
    val initialDeck = remember { freshDeck() }
    var handA by remember { mutableStateOf(initialDeck.take(4)) }
    var handB by remember { mutableStateOf(initialDeck.drop(4).take(4)) }
    var pile by remember { mutableStateOf(initialDeck.drop(8).take(4)) }
    var remaining by remember { mutableStateOf(initialDeck.drop(12)) }
    var turn by remember { mutableIntStateOf(0) }
    var scoreA by remember { mutableIntStateOf(0) }
    var scoreB by remember { mutableIntStateOf(0) }
    var lastTaker by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf("Açık oyuncunun sırası") }
    var finished by remember { mutableStateOf(false) }
    fun points(cards: List<HayalCard>): Int {
        var score = 0
        cards.forEach { card ->
            if (card.rank == "A" || card.rank == "J") score++
            if (card.rank == "2" && card.suit == "♣") score += 2
            if (card.rank == "10" && card.suit == "♦") score += 3
        }
        return score
    }
    fun playCard(index: Int) {
        if (finished || turn != 0) return
        if (index !in handA.indices) return
        val card = handA[index]
        handA = handA.toMutableList().also { it.removeAt(index) }
        val top = pile.lastOrNull()
        val capture = top != null && (top.rank == card.rank || card.rank == "J")
        if (capture) {
            val captured = pile + card
            val pisti = pile.size == 1 && top.rank == card.rank
            val extra = points(captured) + captured.size.coerceAtMost(26) / 10
            scoreA += extra + (if (pisti) 10 else 0)
            pile = emptyList()
            lastTaker = turn
            message = if (pisti) "PİŞTİ! +10 puan" else "Kartlar toplandı"
        } else {
            pile = pile + card
            message = "Kart ortaya bırakıldı"
        }
        turn = 1 - turn
        if (handB.isNotEmpty()) {
            val rival = handB.last()
            handB = handB.dropLast(1)
            val rivalTop = pile.lastOrNull()
            if (rivalTop != null && (rivalTop.rank == rival.rank || rival.rank == "J")) {
                val captured = pile + rival
                val pisti = pile.size == 1 && rivalTop.rank == rival.rank
                scoreB += points(captured) + (if (pisti) 10 else 0)
                pile = emptyList(); lastTaker = 1
                message = if (pisti) "Rakip pişti yaptı" else "Rakip kartları topladı"
            } else pile = pile + rival
            turn = 0
        }
        if (handA.isEmpty() && handB.isEmpty() && remaining.isNotEmpty()) {
            handA = remaining.take(4); handB = remaining.drop(4).take(4); remaining = remaining.drop(8)
        }
        if (handA.isEmpty() && handB.isEmpty() && remaining.isEmpty()) {
            if (pile.isNotEmpty()) {
                if (lastTaker == 0) scoreA += points(pile) else scoreB += points(pile)
                pile = emptyList()
            }
            finished = true
            message = if (scoreA > scoreB) "Açık oyuncu kazandı!" else if (scoreB > scoreA) "Koyu oyuncu kazandı!" else "Oyun berabere!"
        }
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GameBoardHeader("Pişti", message, onExit)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Açık: $scoreA puan", color = Color(0xFFE9DCC6), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text("Koyu: $scoreB puan", color = Color(0xFFB9C8D8), fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF14513F), Color(0xFF0B342C)))),
            contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Text("RAKİP • " + handB.size.toString() + " KART", color = Color.White.copy(alpha = .8f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    repeat(handB.size.coerceAtMost(8)) {
                        Box(Modifier.width(34.dp).height(48.dp).clip(RoundedCornerShape(5.dp))
                            .background(Color(0xFF263C5A)).border(1.dp, Color(0xFFD7C69F), RoundedCornerShape(5.dp)),
                            contentAlignment = Alignment.Center) {
                            Text("✦", color = Color(0xFFE5C77D), fontSize = 16.sp)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("ORTA", color = Color.White.copy(alpha = .55f), fontSize = 9.sp)
                    pile.takeLast(3).forEach { card ->
                        Box(Modifier.width(54.dp).height(76.dp).clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFF7F1E5)).border(1.dp, Color(0xFFBBAA8A), RoundedCornerShape(8.dp))
                            .padding(5.dp), contentAlignment = Alignment.Center) {
                            Text(card.label, color = if (card.suit == "♥" || card.suit == "♦") Color(0xFFC23F4D) else Color(0xFF1D2937),
                                fontSize = 18.sp, fontWeight = FontWeight.Black)
                        }
                    }
                    if (pile.isEmpty()) Text("Boş", color = Color.White.copy(alpha = .5f), fontSize = 11.sp)
                }
                Text(if (turn == 0) "SENİN SIRAN" else "RAKİP OYNUYOR", color = Color(0xFFE6CF91), fontSize = 11.sp, fontWeight = FontWeight.Black)
            }
        }
        Text("ELİNDEKİ KARTLAR • " + handA.size.toString(), color = LocalTheme.current.hues.a, fontSize = 9.sp, fontWeight = FontWeight.Black)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            handA.forEachIndexed { index, card ->
                FocusBox(Modifier.width(58.dp).height(82.dp), RoundedCornerShape(8.dp),
                    onClick = { if (turn == 0 && !finished) playCard(index) }) { focused ->
                    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp))
                        .background(if (focused) Color(0xFFFFE5A7) else Color(0xFFF7F1E5))
                        .border(if (focused) 2.dp else 1.dp, if (focused) LocalTheme.current.hues.a else Color(0xFFBBAA8A), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center) {
                        Text(card.label, color = if (card.suit == "♥" || card.suit == "♦") Color(0xFFC23F4D) else Color(0xFF1D2937),
                            fontSize = 20.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton("Yeni el", Icons.Rounded.Refresh) {
                val fresh = freshDeck()
                handA = fresh.take(4); handB = fresh.drop(4).take(4); pile = fresh.drop(8).take(4); remaining = fresh.drop(12)
                scoreA = 0; scoreB = 0; turn = 0; lastTaker = 0; finished = false; message = "Açık oyuncunun sırası"
            }
            Text("Kalan deste: " + remaining.size.toString(), color = Ink.muted, fontSize = 9.sp)
        }
    }
}

private data class HayalOkeyTile(val color: Int, val number: Int, val serial: Int) {
    val text: String get() = if (number == 0) "★" else number.toString()
}

private fun canFinishOkey(hand: List<HayalOkeyTile>): Boolean {
    if (hand.size != 14) return false
    fun solve(left: List<HayalOkeyTile>): Boolean {
        if (left.isEmpty()) return true
        val first = left.first()
        val rest = left.drop(1)
        val sameNumber = rest.filter { it.number == first.number && it.color != first.color }
        for (i in sameNumber.indices) for (j in i + 1 until sameNumber.size) {
            val meld = listOf(first, sameNumber[i], sameNumber[j])
            if (solve(left.filterNot { it.serial in meld.map(HayalOkeyTile::serial) })) return true
        }
        val sameColor = left.filter { it.color == first.color && it.number > 0 }.sortedBy { it.number }
        for (start in (first.number - 2).coerceAtLeast(1)..first.number) {
            val run = (start..start + 2).mapNotNull { n -> sameColor.firstOrNull { it.number == n } }
            if (run.size == 3 && run.any { it.serial == first.serial } &&
                solve(left.filterNot { it.serial in run.map(HayalOkeyTile::serial) })) return true
        }
        return false
    }
    return solve(hand)
}

@Composable
private fun GameOkey(onExit: () -> Unit) {
    val tileColors = listOf(Color(0xFFE45D61), Color(0xFF3C9A72), Color(0xFF4D83D2), Color(0xFFE8E2D4))
    fun newDeck() = (0..3).flatMap { color -> (1..13).flatMap { number ->
        listOf(HayalOkeyTile(color, number, color * 100 + number * 2), HayalOkeyTile(color, number, color * 100 + number * 2 + 1))
    } }.shuffled()
    val startDeck = remember { newDeck() }
    var hand by remember { mutableStateOf(startDeck.take(14).sortedWith(compareBy({ it.color }, { it.number }))) }
    var deck by remember { mutableStateOf(startDeck.drop(14)) }
    var discard by remember { mutableStateOf(listOf(startDeck[14])) }
    var drawn by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Taş çek veya yerdeki son taşı al.") }
    var round by remember { mutableIntStateOf(1) }
    var selected by remember { mutableIntStateOf(-1) }
    var winner by remember { mutableStateOf(false) }
    fun draw(fromDiscard: Boolean) {
        if (drawn || winner) return
        if (fromDiscard && discard.isNotEmpty()) {
            hand = (hand + discard.last()).sortedWith(compareBy({ it.color }, { it.number }))
            discard = discard.dropLast(1)
        } else if (deck.isNotEmpty()) {
            hand = (hand + deck.first()).sortedWith(compareBy({ it.color }, { it.number }))
            deck = deck.drop(1)
        } else message = "Deste bitti."
        drawn = true
        message = "Bir taş seçip at."
    }
    fun discardTile(index: Int) {
        if (!drawn || index !in hand.indices || winner) return
        val tile = hand[index]
        hand = hand.toMutableList().also { it.removeAt(index) }
        discard = discard + tile
        drawn = false
        selected = -1
        if (canFinishOkey(hand)) {
            winner = true
            message = "Okey! Eli tamamladın."
        } else {
            round++
            repeat(3) {
                if (deck.isNotEmpty()) deck = deck.drop(1)
                if (deck.isNotEmpty()) {
                    discard = discard + deck.first()
                    deck = deck.drop(1)
                }
            }
            message = "Sıra sende. Taş çek veya yerdekini al."
        }
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GameBoardHeader("Okey • 4 kişilik masa", message, onExit)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("TUR $round", color = LocalTheme.current.hues.a, fontSize = 10.sp, fontWeight = FontWeight.Black)
            Text("Deste: " + deck.size.toString(), color = Ink.muted, fontSize = 10.sp)
            Text("Rakipler: 3", color = Ink.muted, fontSize = 10.sp)
        }
        Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF14513F), Color(0xFF0B342C)))),
            contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(15.dp)) {
                Text("RAKİP 1      •      14 TAŞ", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    repeat(7) { Box(Modifier.width(25.dp).height(36.dp).clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF263C5A)).border(1.dp, Color(0xFFE2CF9E), RoundedCornerShape(4.dp))) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("RAKİP 2", color = Color.White.copy(alpha = .75f), fontSize = 9.sp)
                        repeat(4) { Box(Modifier.padding(2.dp).width(22.dp).height(30.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF263C5A))) }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("ORTA TAŞ", color = Color.White.copy(alpha = .6f), fontSize = 8.sp)
                        val top = discard.lastOrNull()
                        if (top != null) Box(Modifier.width(54.dp).height(76.dp).clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFF7F1E5)).border(2.dp, Color(0xFFD9C28E), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center) {
                            Text(top.text, color = tileColors[top.color], fontSize = 25.sp, fontWeight = FontWeight.Black)
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("RAKİP 3", color = Color.White.copy(alpha = .75f), fontSize = 9.sp)
                        repeat(4) { Box(Modifier.padding(2.dp).width(22.dp).height(30.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF263C5A))) }
                    }
                }
                Text("SENİN SIRAN", color = Color(0xFFE6CF91), fontSize = 11.sp, fontWeight = FontWeight.Black)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton("Desteden çek", Icons.Rounded.Refresh) { draw(false) }
            GlassButton("Yerdekini al", Icons.Rounded.ArrowBack) { draw(true) }
            GlassButton("Okey kontrol", Icons.Rounded.SportsEsports) {
                if (canFinishOkey(hand)) { winner = true; message = "Okey! Eli tamamladın." }
                else message = "Henüz 14 taşlık geçerli seri/grup yok."
            }
        }
        Text("TAŞLARIN • " + hand.size.toString() + " / 14", color = LocalTheme.current.hues.a, fontSize = 9.sp, fontWeight = FontWeight.Black)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            hand.forEachIndexed { index, tile ->
                FocusBox(Modifier.width(34.dp).height(54.dp), RoundedCornerShape(5.dp),
                    selected = selected == index, onClick = {
                        if (drawn && !winner) {
                            selected = index
                            discardTile(index)
                        }
                    }) { focused ->
                    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(5.dp))
                        .background(if (focused) Color(0xFFFFE5A7) else Color(0xFFF7F1E5))
                        .border(if (focused) 2.dp else 1.dp, if (focused) LocalTheme.current.hues.a else Color(0xFFBBAA8A), RoundedCornerShape(5.dp)),
                        contentAlignment = Alignment.Center) {
                        Text(tile.text, color = tileColors[tile.color], fontSize = 17.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
        GlassButton("Yeni oyun", Icons.Rounded.Refresh) {
            val fresh = newDeck()
            hand = fresh.take(14).sortedWith(compareBy({ it.color }, { it.number }))
            deck = fresh.drop(14); discard = listOf(fresh[14]); drawn = false; winner = false; round = 1; selected = -1
            message = "Taş çek veya yerdeki son taşı al."
        }
    }
}

@Composable
private fun GameBatak(onExit: () -> Unit) {
    val suits = listOf("♠", "♥", "♦", "♣")
    val ranks = listOf("2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K", "A")
    fun freshDeck() = suits.flatMap { suit -> ranks.map { rank -> HayalCard(rank, suit) } }.shuffled()
    val initial = remember { freshDeck() }
    var hands by remember { mutableStateOf((0..3).map { p -> initial.drop(p * 13).take(13) }) }
    var trick by remember { mutableStateOf(emptyList<Pair<Int, HayalCard>>()) }
    var tricksWon by remember { mutableStateOf(listOf(0, 0, 0, 0)) }
    var bid by remember { mutableIntStateOf(0) }
    var trump by remember { mutableStateOf("♠") }
    var message by remember { mutableStateOf("Önce kozunu seç ve el tahminini yap.") }
    var finished by remember { mutableStateOf(false) }
    fun rankValue(card: HayalCard) = ranks.indexOf(card.rank) + 2
    fun playCard(index: Int) {
        if (bid == 0 || finished || index !in hands[0].indices) return
        val playerHand = hands[0]
        val card = playerHand[index]
        val ledSuit = trick.firstOrNull()?.second?.suit
        if (ledSuit != null && playerHand.any { it.suit == ledSuit } && card.suit != ledSuit) {
            message = "Yerde açılan renkten oynamalısın."
            return
        }
        var nextHands = hands.toMutableList()
        nextHands[0] = playerHand.toMutableList().also { it.removeAt(index) }
        var nextTrick = trick + (0 to card)
        for (player in 1..3) {
            val hand = nextHands[player]
            val lead = nextTrick.first().second.suit
            val options = hand.filter { it.suit == lead }.ifEmpty { hand }
            if (options.isNotEmpty()) {
                val botCard = options.random()
                nextHands[player] = hand.toMutableList().also { it.remove(botCard) }
                nextTrick = nextTrick + (player to botCard)
            }
        }
        hands = nextHands
        val led = nextTrick.first().second.suit
        val winner = nextTrick.maxWithOrNull(compareBy<Pair<Int, HayalCard>>(
            { if (it.second.suit == trump) 2 else if (it.second.suit == led) 1 else 0 },
            { rankValue(it.second) }
        ))?.first ?: 0
        tricksWon = tricksWon.toMutableList().also { it[winner] = it[winner] + 1 }
        trick = emptyList()
        if (hands.all { it.isEmpty() }) {
            finished = true
            val userScore = if (tricksWon[0] >= bid) tricksWon[0] * 10 else -bid * 10
            message = "El bitti • Sen: " + tricksWon[0].toString() + " el • Puan: " + userScore.toString()
        } else message = "Eli Oyuncu " + (winner + 1).toString() + " aldı. Sıradaki el için kartını seç."
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GameBoardHeader("Batak • 4 kişilik masa", message, onExit)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Sen: " + tricksWon[0].toString() + " el", color = LocalTheme.current.hues.a, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text("Rakip 1: " + tricksWon[1] + " • Rakip 2: " + tricksWon[2] + " • Rakip 3: " + tricksWon[3],
                color = Ink.muted, fontSize = 9.sp)
        }
        if (bid == 0) {
            Text("KOZ SEÇ", color = LocalTheme.current.hues.a, fontSize = 9.sp, fontWeight = FontWeight.Black)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                suits.forEach { suit ->
                    GlassButton("Koz $suit", Icons.Rounded.SportsEsports) { trump = suit }
                }
            }
            Text("EL TAHMİNİ", color = LocalTheme.current.hues.a, fontSize = 9.sp, fontWeight = FontWeight.Black)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (5..8).forEach { value ->
                    GlassButton("$value el", Icons.Rounded.Refresh) {
                        bid = value
                        message = "Koz $trump • $bid el tahmin ettin. Kartını seç."
                    }
                }
            }
        } else {
            Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(18.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF14513F), Color(0xFF0B342C)))),
                contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("RAKİPLER • " + hands[1].size + " / " + hands[2].size + " / " + hands[3].size + " KART", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        repeat(6) { Box(Modifier.width(25.dp).height(36.dp).clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF263C5A)).border(1.dp, Color(0xFFE2CF9E), RoundedCornerShape(4.dp))) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("KOZ $trump", color = Color(0xFFE6CF91), fontSize = 12.sp, fontWeight = FontWeight.Black)
                        trick.forEach { (_, card) ->
                            Box(Modifier.width(48.dp).height(68.dp).clip(RoundedCornerShape(7.dp))
                                .background(Color(0xFFF7F1E5)).border(1.dp, Color(0xFFBBAA8A), RoundedCornerShape(7.dp)),
                                contentAlignment = Alignment.Center) {
                                Text(card.label, color = if (card.suit == "♥" || card.suit == "♦") Color(0xFFC23F4D) else Color(0xFF1D2937),
                                    fontSize = 18.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                    Text("TAHMİNİN: $bid EL", color = Color.White.copy(alpha = .85f), fontSize = 10.sp)
                }
            }
            Text("ELİNDEKİ KARTLAR • " + hands[0].size, color = LocalTheme.current.hues.a, fontSize = 9.sp, fontWeight = FontWeight.Black)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                hands[0].forEachIndexed { index, card ->
                    FocusBox(Modifier.width(48.dp).height(72.dp), RoundedCornerShape(7.dp), onClick = { playCard(index) }) { focused ->
                        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(7.dp))
                            .background(if (focused) Color(0xFFFFE5A7) else Color(0xFFF7F1E5))
                            .border(if (focused) 2.dp else 1.dp, if (focused) LocalTheme.current.hues.a else Color(0xFFBBAA8A), RoundedCornerShape(7.dp)),
                            contentAlignment = Alignment.Center) {
                            Text(card.label, color = if (card.suit == "♥" || card.suit == "♦") Color(0xFFC23F4D) else Color(0xFF1D2937),
                                fontSize = 17.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
        GlassButton("Yeni dağıtım", Icons.Rounded.Refresh) {
            val fresh = freshDeck()
            hands = (0..3).map { p -> fresh.drop(p * 13).take(13) }
            trick = emptyList(); tricksWon = listOf(0, 0, 0, 0); bid = 0; trump = "♠"
            finished = false; message = "Önce kozunu seç ve el tahminini yap."
        }
    }
}

@Composable
private fun Game2048(onExit: () -> Unit) {
    val context = LocalContext.current
    val fourTileChance = HayalGamePrefs.fourTileChance(context)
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
    val pairCount = HayalGamePrefs.memoryPairs(context)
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