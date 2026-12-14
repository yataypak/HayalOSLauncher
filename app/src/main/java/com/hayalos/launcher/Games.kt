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
    HayalGameInfo("2048", "2048", "Bulmaca", "1 oyuncu", "Sayıları birleştir, 2048'e ulaş.", "²⁰⁴⁸"),
    HayalGameInfo("tic", "XOX Arena", "Masa oyunu", "2 oyuncu", "Aynı ekranda sırayla X ve O.", "✕  ○"),
    HayalGameInfo("connect", "Dört Sırada", "Strateji", "2 oyuncu", "Dört taşı yatay, dikey veya çapraz diz.", "●"),
    HayalGameInfo("memory", "Hafıza Kartları", "Zihin", "1–4 oyuncu", "Eşleşen sembol çiftlerini bul.", "◈"),
    HayalGameInfo("chess", "Satranç", "Strateji", "2 oyuncu", "Klasik taş hareketleriyle rakibini mat etmeye çalış.", "♟"),
    HayalGameInfo("checkers", "Dama", "Strateji", "2 oyuncu", "Taşlarını ilerlet, rakip taşları al ve dama ol.", "◉"),
    HayalGameInfo("backgammon", "Tavla", "Masa Oyunu", "2 oyuncu", "Zarları kullan, pullarını topla ve rakibinden önce bitir.", "🎲"),
    HayalGameInfo("pisti", "Pişti", "Kart Oyunu", "2 oyuncu", "Yerdeki kartı eşleştir, pişti yap ve puanları topla.", "🂡"),
    HayalGameInfo("okey", "Okey", "Masa Oyunu", "4 oyuncu", "Taşları seri ve gruplar hâlinde dizerek elini tamamla.", "🀄"),
    HayalGameInfo("batak", "Batak", "Kart Oyunu", "4 oyuncu", "Kozunu seç, el tahmini yap ve kozlu elleri kazan.", "♠")
)

@Composable
fun GamesPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val screenWidth = LocalConfiguration.current.screenWidthDp
    val installedGames = remember(context) {
        runCatching {
            val pm = context.packageManager
            val launcherIntent = android.content.Intent(android.content.Intent.ACTION_MAIN)
                .addCategory(android.content.Intent.CATEGORY_LAUNCHER)
            pm.queryIntentActivities(launcherIntent, 0)
                .mapNotNull { resolve ->
                    val app = resolve.activityInfo.applicationInfo
                    if (android.os.Build.VERSION.SDK_INT >= 26 && app.category == android.content.pm.ApplicationInfo.CATEGORY_GAME) {
                        HayalInstalledGame(resolve.activityInfo.packageName, pm.getApplicationLabel(app).toString())
                    } else null
                }
                .distinctBy { it.packageName }
                .sortedBy { it.title.lowercase() }
        }.getOrDefault(emptyList())
    }
    val cardSize = HayalGamePrefs.cardSize(context)
    val showDescriptions = HayalGamePrefs.showDescriptions(context)
    val showCategories = HayalGamePrefs.showCategories(context)
    val showPlayerCount = HayalGamePrefs.showPlayerCount(context)
    val showInstalledGames = HayalGamePrefs.showInstalledGames(context)
    val favoritesFirst = HayalGamePrefs.favoritesFirst(context)
    val showSearch = HayalGamePrefs.showSearch(context)
    val showLastPlayed = HayalGamePrefs.showLastPlayed(context)
    val showControlTags = HayalGamePrefs.showControlTags(context)
    val showHeroBanner = HayalGamePrefs.showHeroBanner(context)
    val alphabeticalSort = HayalGamePrefs.alphabeticalSort(context)
    var selected by rememberSaveable { mutableStateOf("") }
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(HayalGamePrefs.defaultCategory(context)) }
    val gamePrefs = remember(context) { context.getSharedPreferences("hayal_games", android.content.Context.MODE_PRIVATE) }
    var favoriteGames by remember { mutableStateOf(gamePrefs.getStringSet("favorite_games", emptySet())?.toSet().orEmpty()) }
    var lastPlayedGameId by remember { mutableStateOf(gamePrefs.getString("last_played_game", "").orEmpty()) }
    val lastPlayedGame = hayalGames.firstOrNull { it.id == lastPlayedGameId }
    BackHandler(enabled = selected.isNotBlank()) { selected = "" }
    val categories = listOf("Tümü", "Favoriler") + hayalGames.map { it.category }.distinct()
    val visibleGames = hayalGames.filter { game ->
        (category == "Tümü" || (category == "Favoriler" && game.id in favoriteGames) || game.category == category) &&
            (query.isBlank() || game.title.contains(query, true) ||
                game.description.contains(query, true) || game.category.contains(query, true))
    }.let { filtered ->
        val sorted = if (alphabeticalSort) filtered.sortedBy { it.title.lowercase() } else filtered
        if (favoritesFirst) sorted.sortedByDescending { it.id in favoriteGames } else sorted
    }
    val horizontalPadding = if (screenWidth >= 1000) 36.dp else if (screenWidth >= 600) 24.dp else 14.dp
    val minCardWidth = when {
        screenWidth >= 1400 -> maxOf(cardSize, 270).dp
        screenWidth >= 900 -> maxOf(cardSize, 220).dp
        else -> cardSize.dp
    }
    Column(
        Modifier.fillMaxSize().background(themeColor(Color(0xFF080C14), LocalTheme.current))
            .padding(horizontal = horizontalPadding, vertical = if (screenWidth >= 900) 22.dp else 12.dp),
        verticalArrangement = Arrangement.spacedBy(if (screenWidth >= 900) 16.dp else 10.dp)
    ) {
        GameBoardHeader(
            if (selected.isBlank()) "Oyun Merkezi" else "Oyun Alanı",
            if (selected.isBlank()) "Kütüphanen • Kategoriler • Kumanda ve gamepad desteği"
            else "Tam ekran oyun deneyimi • Kumanda veya dokunmatik kontrol",
            onExit = { if (selected.isNotBlank()) selected = "" else onBack() }
        )
        if (selected.isBlank()) {
            if (showHeroBanner) Box(
                Modifier.fillMaxWidth().height(if (screenWidth >= 1400) 244.dp else if (screenWidth >= 1000) 204.dp else if (screenWidth >= 600) 154.dp else 124.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.horizontalGradient(listOf(
                        LocalTheme.current.hues.a.copy(alpha = .32f),
                        themeColor(Color(0xFF1B2940), LocalTheme.current),
                        themeColor(Color(0xFF25203B), LocalTheme.current)
                    )))
                    .border(1.dp, LocalTheme.current.hues.a.copy(alpha = .28f), RoundedCornerShape(20.dp))
                    .padding(if (screenWidth >= 900) 22.dp else 14.dp)
            ) {
                Column(Modifier.align(Alignment.CenterStart), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("HAYALOS • OYUNLAR", color = LocalTheme.current.hues.a,
                        fontSize = if (screenWidth >= 900) 12.sp else 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.4.sp)
                    Text("Oyun keyfi burada başlar", color = Color.White,
                        fontSize = if (screenWidth >= 1200) 36.sp else if (screenWidth >= 900) 29.sp else 20.sp, fontWeight = FontWeight.Black)
                    Text("Tek oyunculu ve iki oyunculu oyunları keşfet.",
                        color = themeColor(Color(0xFFD0D9E6), LocalTheme.current), fontSize = 10.sp)
                }
            }
            if (showSearch) OutlinedTextField(
                value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
                singleLine = true, label = { Text("Oyun ara") },
                placeholder = { Text("Oyun adı veya kategori") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                    focusedContainerColor = themeColor(Color(0xFF141E2B), LocalTheme.current),
                    unfocusedContainerColor = themeColor(Color(0xFF141E2B), LocalTheme.current),
                    focusedBorderColor = LocalTheme.current.hues.a,
                    unfocusedBorderColor = themeColor(Color(0xFF40536A), LocalTheme.current)
                )
            )
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).focusRestorer().focusGroup(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                categories.forEach { item ->
                    HayalCategoryChip(item, selected = category == item, onClick = { category = item })
                }
            }
            if (showControlTags) Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                GameTag("KUMANDA")
                GameTag("DOKUNMATİK")
                GameTag("GAMEPAD")
                GameTag("${visibleGames.size} OYUN")
            }
            if (showInstalledGames && installedGames.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("CİHAZDA YÜKLÜ OYUNLAR", color = LocalTheme.current.hues.a,
                            fontSize = if (screenWidth >= 1200) 14.sp else 10.sp,
                            fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                        Spacer(Modifier.weight(1f))
                        Text("${installedGames.size} oyun", color = Ink.muted, fontSize = 9.sp)
                    }
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        installedGames.forEach { game ->
                            FocusBox(Modifier.height(if (screenWidth >= 900) 76.dp else 62.dp),
                                RoundedCornerShape(13.dp), onClick = {
                                    runCatching {
                                        val launchIntent = context.packageManager.getLaunchIntentForPackage(game.packageName)
                                            ?: error("Bu oyun için başlatma ekranı bulunamadı.")
                                        context.startActivity(launchIntent)
                                    }.onFailure {
                                        Toast.makeText(context, it.message ?: "Oyun açılamadı.", Toast.LENGTH_SHORT).show()
                                    }
                                }) { focused ->
                                Row(Modifier.clip(RoundedCornerShape(13.dp))
                                    .background(if (focused) LocalTheme.current.hues.a.copy(alpha = .22f)
                                        else themeColor(Color(0xFF142235), LocalTheme.current))
                                    .border(if (focused) 2.dp else 1.dp,
                                        if (focused) LocalTheme.current.hues.a else Color.White.copy(alpha = .10f),
                                        RoundedCornerShape(13.dp))
                                    .padding(horizontal = 13.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                    val gameIcon = remember(game.packageName) { loadInstalledGameIcon(context, game.packageName) }
                                    Box(Modifier.size(if (screenWidth >= 900) 46.dp else 38.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(themeColor(Color(0xFF26384E), LocalTheme.current)),
                                        contentAlignment = Alignment.Center) {
                                        if (gameIcon != null) {
                                            Image(bitmap = gameIcon.asImageBitmap(), contentDescription = game.title,
                                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(9.dp)))
                                        } else {
                                            androidx.compose.material3.Icon(Icons.Rounded.SportsEsports, null,
                                                tint = LocalTheme.current.hues.a, modifier = Modifier.size(22.dp))
                                        }
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(game.title, color = Color.White, fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold, maxLines = 1)
                                        Text("AÇ  →", color = LocalTheme.current.hues.a,
                                            fontSize = 8.sp, fontWeight = FontWeight.Black)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (showLastPlayed && lastPlayedGame != null) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("SON OYNANAN", color = LocalTheme.current.hues.a,
                        fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                    FocusBox(Modifier.fillMaxWidth().height(58.dp), RoundedCornerShape(12.dp),
                        onClick = { selected = lastPlayedGame.id }) { focused ->
                        Row(Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))
                            .background(if (focused) LocalTheme.current.hues.a.copy(alpha = .20f) else themeColor(Color(0xFF142235), LocalTheme.current))
                            .border(if (focused) 2.dp else 1.dp,
                                if (focused) LocalTheme.current.hues.a else Color.White.copy(alpha = .10f),
                                RoundedCornerShape(12.dp))
                            .padding(horizontal = 13.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(lastPlayedGame.symbol, color = LocalTheme.current.hues.a, fontSize = 20.sp)
                            Column(Modifier.weight(1f)) {
                                Text(lastPlayedGame.title, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("Son oynadığın oyunu yeniden aç", color = Ink.muted, fontSize = 8.sp)
                            }
                            Text("DEVAM ET  →", color = LocalTheme.current.hues.a, fontSize = 8.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
            if (visibleGames.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("Bu aramada oyun bulunamadı.", color = Ink.muted, fontSize = 13.sp)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = minCardWidth),
                    modifier = Modifier.weight(1f).fillMaxWidth().focusRestorer(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(visibleGames, key = { it.id }) { game ->
                        FocusBox(Modifier.fillMaxWidth().aspectRatio(if (screenWidth >= 1200) 1.34f else if (screenWidth >= 900) 1.42f else 1.28f),
                            RoundedCornerShape(18.dp), onClick = {
                                selected = game.id
                                lastPlayedGameId = game.id
                                gamePrefs.edit().putString("last_played_game", game.id).apply()
                            }) { focused ->
                            Box(
                                Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp))
                                    .background(Brush.linearGradient(listOf(
                                        if (focused) LocalTheme.current.hues.a.copy(alpha = .34f) else themeColor(Color(0xFF17283B), LocalTheme.current),
                                        themeColor(Color(0xFF24213A), LocalTheme.current)
                                    )))
                                    .border(if (focused) 2.dp else 1.dp,
                                        if (focused) LocalTheme.current.hues.a else Color.White.copy(alpha = .10f),
                                        RoundedCornerShape(18.dp))
                                    .padding(if (screenWidth >= 900) 18.dp else 13.dp)
                            ) {
                                Text(game.symbol, modifier = Modifier.align(Alignment.TopEnd).padding(top = 42.dp),
                                    color = LocalTheme.current.hues.a, fontSize = if (screenWidth >= 1200) 58.sp else if (screenWidth >= 900) 48.sp else 32.sp,
                                    fontWeight = FontWeight.Black)
                                FocusBox(Modifier.align(Alignment.TopEnd).size(34.dp), RoundedCornerShape(10.dp),
                                    selected = game.id in favoriteGames, onClick = {
                                        favoriteGames = if (game.id in favoriteGames) favoriteGames - game.id else favoriteGames + game.id
                                        gamePrefs.edit().putStringSet("favorite_games", favoriteGames).apply()
                                    }) { focused ->
                                    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))
                                        .background(if (focused || game.id in favoriteGames) LocalTheme.current.hues.a.copy(alpha = .24f) else Color.Black.copy(alpha = .22f))
                                        .border(1.dp, if (focused) Color.White else LocalTheme.current.hues.a.copy(alpha = .42f), RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center) {
                                        Text(if (game.id in favoriteGames) "★" else "☆",
                                            color = if (game.id in favoriteGames) LocalTheme.current.hues.a else Color.White,
                                            fontSize = 19.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Column(Modifier.align(Alignment.BottomStart), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (showCategories) Text(game.category.uppercase(), color = LocalTheme.current.hues.a,
                                        fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = .8.sp)
                                    Text(game.title, color = Color.White,
                                        fontSize = if (screenWidth >= 900) 19.sp else 15.sp, fontWeight = FontWeight.Bold)
                                    if (showPlayerCount) {
                                        Text(game.players, color = Ink.muted, fontSize = 9.sp)
                                    }
                                    if (showDescriptions) Text(game.description, color = Ink.muted,
                                        fontSize = 10.sp, maxLines = 2)
                                    Text("OYNA  →", color = LocalTheme.current.hues.a,
                                        fontSize = 9.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (selected) {
                    "2048" -> Game2048 { selected = "" }
                    "tic" -> GameTicTacToe { selected = "" }
                    "connect" -> GameConnectFour { selected = "" }
                    "memory" -> GameMemory { selected = "" }
                    "chess" -> GameChess { selected = "" }
                    "checkers" -> GameCheckers { selected = "" }
                    "backgammon" -> GameBackgammon { selected = "" }
                    "pisti" -> GamePisti { selected = "" }
                    "okey" -> ProOkeyTable { selected = "" }
                    "batak" -> GameBatak { selected = "" }
                }
            }
        }
    }
}
@Composable
private fun GameTag(label: String) {
    Box(Modifier.clip(androidx.compose.foundation.shape.CutCornerShape(6.dp))
        .background(LocalTheme.current.hues.a.copy(alpha = .14f))
        .border(1.dp, LocalTheme.current.hues.a.copy(alpha = .52f), androidx.compose.foundation.shape.CutCornerShape(6.dp))
        .padding(horizontal = 10.dp, vertical = 6.dp)) {
        Text(label, color = LocalTheme.current.hues.a, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = .45.sp)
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