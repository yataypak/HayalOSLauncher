package com.hayalos.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private data class ProOkeyTile(val id: Int, val color: Int, val number: Int, val fake: Boolean = false)
private val proOkeyColors = listOf(Color(0xFFD94B45), Color(0xFF278A62), Color(0xFF3979C8), Color(0xFF292D35))

private fun proOkeyDeck(): List<ProOkeyTile> =
    (0..3).flatMap { c -> (1..13).flatMap { n ->
        listOf(ProOkeyTile(c * 100 + n * 2, c, n), ProOkeyTile(c * 100 + n * 2 + 1, c, n))
    } } + listOf(ProOkeyTile(900, 4, 0, true), ProOkeyTile(901, 4, 0, true))

private fun proOkeySort(tiles: List<ProOkeyTile>) =
    tiles.sortedWith(compareBy<ProOkeyTile>({ it.color }, { it.number }, { it.id }))

@Composable
internal fun ProOkeyTable(onExit: () -> Unit) {
    val ivory = Color(0xFFF5EBD6)
    val wideLayout = LocalConfiguration.current.screenWidthDp >= 600
    var indicator by remember { mutableStateOf(proOkeyDeck().first { !it.fake }) }
    var okeyNumber by remember { mutableIntStateOf(1) }
    var deck by remember { mutableStateOf(emptyList<ProOkeyTile>()) }
    var hands by remember { mutableStateOf(List(4) { emptyList<ProOkeyTile>() }) }
    var discard by remember { mutableStateOf(emptyList<ProOkeyTile>()) }
    var current by remember { mutableIntStateOf(0) }
    var drawn by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var selected by remember { mutableIntStateOf(-1) }
    var round by remember { mutableIntStateOf(1) }
    var message by remember { mutableStateOf("İlk oyuncu bir taş atmalı.") }

    fun reset() {
        val shuffled = proOkeyDeck().shuffled()
        indicator = shuffled.first { !it.fake }
        okeyNumber = if (indicator.number == 13) 1 else indicator.number + 1
        val pool = shuffled.filterNot { it.id == indicator.id }
        hands = listOf(
            proOkeySort(pool.take(15)),
            proOkeySort(pool.drop(15).take(14)),
            proOkeySort(pool.drop(29).take(14)),
            proOkeySort(pool.drop(43).take(14))
        )
        discard = listOf(pool[57])
        deck = pool.drop(58)
        current = 0
        drawn = true
        busy = false
        selected = -1
        round = 1
        message = "Yeni el başladı • İlk oyuncu bir taş atmalı."
    }

    fun draw(player: Int, fromDiscard: Boolean): Boolean {
        if (fromDiscard && discard.isNotEmpty()) {
            val tile = discard.last()
            discard = discard.dropLast(1)
            hands = hands.toMutableList().also { it[player] = proOkeySort(it[player] + tile) }
            return true
        }
        val tile = deck.firstOrNull() ?: return false
        deck = deck.drop(1)
        hands = hands.toMutableList().also { it[player] = proOkeySort(it[player] + tile) }
        return true
    }

    fun discardTile(player: Int, index: Int) {
        val hand = hands[player]
        if (index !in hand.indices) return
        val tile = hand[index]
        hands = hands.toMutableList().also {
            it[player] = hand.toMutableList().also { row -> row.removeAt(index) }
        }
        discard = discard + tile
        selected = -1
        drawn = false
        current = (player + 1) % 4
        round++
        message = if (current == 0) "Sıra sende • Taş çek veya son atılanı al." else "Rakip hamlesi…"
    }

    LaunchedEffect(Unit) { reset() }

    LaunchedEffect(current, drawn, busy) {
        if (current != 0 && !drawn && !busy) {
            busy = true
            delay(450)
            val player = current
            val takeWaste = discard.isNotEmpty() && (0..99).random() < 30
            val gotTile = draw(player, takeWaste) || draw(player, !takeWaste)
            if (gotTile) {
                delay(500)
                val hand = hands[player]
                val index = hand.indices.minByOrNull { i ->
                    val tile = hand[i]
                    val pair = hand.count { it.color == tile.color && it.number == tile.number }
                    val neighbour = hand.count { it.color == tile.color && kotlin.math.abs(it.number - tile.number) <= 2 }
                    pair * 4 + neighbour * 2 +
                        if (tile.fake || (tile.color == indicator.color && tile.number == okeyNumber)) 100 else 0
                } ?: 0
                discardTile(player, index)
            } else {
                current = 0
                message = "Deste bitti • Yeni el başlat."
            }
            busy = false
        }
    }

    Column(
        Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF10251F), Color(0xFF06130F))))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("OKEY • GELENEKSEL MASA", color = Color(0xFFE8C98D), fontSize = 10.sp,
                    fontWeight = FontWeight.Black, letterSpacing = 1.1.sp)
                Text(message, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            Text("TUR " + round, color = Color(0xFFE8C98D), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
            GlassButton("Çık", Icons.Rounded.ArrowBack, onClick = onExit)
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            OkeyOpponentRack("RAKİP 1", hands[1].size, false, false)
        }
        if (wideLayout) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                OkeyOpponentRack("RAKİP 2", hands[2].size, true, false)
                OkeyCenterBoard(indicator, okeyNumber, discard.lastOrNull(), deck.size, ivory, Modifier.weight(1f).padding(horizontal = 7.dp))
                OkeyOpponentRack("RAKİP 3", hands[3].size, true, false)
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                OkeyOpponentRack("RAKİP 2", hands[2].size, true, false)
                OkeyOpponentRack("RAKİP 3", hands[3].size, true, false)
            }
            OkeyCenterBoard(indicator, okeyNumber, discard.lastOrNull(), deck.size, ivory, Modifier.fillMaxWidth())
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            OkeyOpponentRack("SEN", hands[0].size, false, current == 0)
        }

        Column(
            Modifier.fillMaxWidth().shadow(14.dp, RoundedCornerShape(13.dp))
                .clip(RoundedCornerShape(13.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFFAA7045), Color(0xFF704326), Color(0xFF402719))))
                .border(2.dp, Color(0xFFD1A16A), RoundedCornerShape(13.dp))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("AHŞAP ISTAKA", color = Color(0xFFFFE4B1), fontSize = 9.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.weight(1f))
                Text(hands[0].size.toString() + " TAŞ", color = Color(0xFFFFE4B1), fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                hands[0].forEachIndexed { index, tile ->
                    OkeyTileFace(tile, ivory, selected == index,
                        !tile.fake && tile.color == indicator.color && tile.number == okeyNumber) {
                        if (current == 0 && drawn && !busy) selected = index
                    }
                }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GlassButton("Taş çek", Icons.Rounded.Refresh) {
                    if (current == 0 && !drawn && !busy && draw(0, false)) {
                        drawn = true
                        message = "Taşını seç ve at."
                    }
                }
                GlassButton("Yerden al", Icons.Rounded.ArrowBack) {
                    if (current == 0 && !drawn && !busy && draw(0, true)) {
                        drawn = true
                        message = "Son atılan taşı aldın • Bir taş at."
                    }
                }
                GlassButton("Seçileni at", Icons.Rounded.SportsEsports) {
                    if (current == 0 && drawn && selected >= 0) discardTile(0, selected)
                    else message = "Önce taş çek, sonra ıstakadan atacağın taşı seç."
                }
                GlassButton("Yeni el", Icons.Rounded.Refresh) { reset() }
            }
        }
        Text("Kumanda: taş üzerinde gezin • OK ile seç • Seçileni at düğmesiyle ıstakadan çıkar",
            color = Color(0xFFB8C7D5), fontSize = 9.sp)
    }
}

@Composable
private fun OkeyCenterBoard(
    indicator: ProOkeyTile,
    okeyNumber: Int,
    lastDiscard: ProOkeyTile?,
    deckCount: Int,
    ivory: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier.shadow(12.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF176044), Color(0xFF0B382D), Color(0xFF08251D))))
            .border(2.dp, Color(0xFFB78B50), RoundedCornerShape(18.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("KEÇE MASA • OYUN ALANI", color = Color(0xFFE8C98D), fontSize = 8.sp, fontWeight = FontWeight.Black)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("GÖSTERGE", color = Color.White.copy(alpha = .7f), fontSize = 7.sp)
                OkeyTileFace(indicator, ivory, false, false)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("OKEY", color = Color(0xFFE8C98D), fontSize = 7.sp, fontWeight = FontWeight.Black)
                OkeyTileFace(ProOkeyTile(-1, indicator.color, okeyNumber), ivory, false, true)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("SON ATILAN", color = Color.White.copy(alpha = .7f), fontSize = 7.sp)
                if (lastDiscard != null) OkeyTileFace(lastDiscard, ivory, false, false)
                else Box(Modifier.width(34.dp).height(52.dp).border(1.dp, Color.White.copy(alpha = .25f), RoundedCornerShape(5.dp)))
            }
        }
        Text("KALAN TAŞ: " + deckCount, color = Color.White.copy(alpha = .75f), fontSize = 8.sp)
    }
}

@Composable
private fun OkeyOpponentRack(name: String, count: Int, compact: Boolean, active: Boolean) {
    Row(
        Modifier.clip(RoundedCornerShape(9.dp))
            .background(if (active) Color(0xFF806035).copy(alpha = .45f) else Color(0xFF142A22))
            .border(1.dp, if (active) Color(0xFFE8C98D) else Color.White.copy(alpha = .13f), RoundedCornerShape(9.dp))
            .padding(horizontal = 7.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(name, color = if (active) Color(0xFFE8C98D) else Color(0xFFB8C7D5), fontSize = 7.sp, fontWeight = FontWeight.Black)
        repeat(count.coerceIn(0, 15)) {
            Box(Modifier.width(if (compact) 6.dp else 9.dp).height(if (compact) 17.dp else 22.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF607B99), Color(0xFF172D45))))
                .border(1.dp, Color(0xFFD5BD8B), RoundedCornerShape(3.dp)))
        }
        Text(count.toString(), color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun OkeyTileFace(
    tile: ProOkeyTile,
    ivory: Color,
    selected: Boolean,
    isOkey: Boolean,
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(5.dp)
    val face = Brush.verticalGradient(
        if (selected) listOf(Color(0xFFFFF7DE), Color(0xFFE9D3A2))
        else listOf(Color(0xFFFFFEF7), ivory, Color(0xFFE2D0B0))
    )
    val modifier = Modifier.width(34.dp).height(52.dp).shadow(if (selected) 7.dp else 3.dp, shape)
        .clip(shape).background(face)
        .border(if (selected) 2.dp else 1.dp,
            if (selected) Color(0xFFFFD16B) else Color(0xFFB9A889), shape)
    if (onClick != null) {
        FocusBox(modifier, shape, selected = selected, onClick = onClick) { focused ->
            Box(Modifier.fillMaxSize().background(if (focused) Color(0xFFFFE9AE) else Color.Transparent),
                contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (tile.fake) "★" else tile.number.toString(),
                        color = if (tile.fake) Color(0xFFB28A42) else proOkeyColors[tile.color],
                        fontSize = 21.sp, fontWeight = FontWeight.Black)
                    if (isOkey) Text("OKEY", color = Color(0xFF9B6B22), fontSize = 5.sp, fontWeight = FontWeight.Black)
                    if (tile.fake) Text("SAHTE", color = Color(0xFF8A795D), fontSize = 5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    } else {
        Box(modifier, contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (tile.fake) "★" else tile.number.toString(),
                    color = if (tile.fake) Color(0xFFB28A42) else proOkeyColors[tile.color],
                    fontSize = 21.sp, fontWeight = FontWeight.Black)
                if (isOkey) Text("OKEY", color = Color(0xFF9B6B22), fontSize = 5.sp, fontWeight = FontWeight.Black)
                if (tile.fake) Text("SAHTE", color = Color(0xFF8A795D), fontSize = 5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
