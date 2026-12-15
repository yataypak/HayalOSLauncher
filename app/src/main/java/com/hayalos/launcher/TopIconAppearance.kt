package com.hayalos.launcher

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.unit.dp

data class TopIconAppearance(val shape: Int = 1, val color: Int = 0, val size: Int = 2)

object TopIconAppearancePrefs {
    private val cache = mutableStateMapOf<String, TopIconAppearance>()
    private val loaded = mutableSetOf<String>()
    private val palette = listOf(
        Color(0xFFFFD36F), Color(0xFF75D8FF), Color(0xFFC5A2FF),
        Color(0xFF72DDAA), Color(0xFFFF9288), Color(0xFFFFFFFF),
        Color(0xFFFF6EAA), Color(0xFF8FA8FF)
    )
    private val scales = listOf(.72f, .86f, 1f, 1.14f, 1.28f)

    fun get(context: Context, key: String): TopIconAppearance {
        if (loaded.add(key)) {
            val p = context.getSharedPreferences("hayalos_top_icon_appearance", Context.MODE_PRIVATE)
            cache[key] = TopIconAppearance(
                p.getInt("${key}_shape", 1).coerceIn(0, 3),
                p.getInt("${key}_color", 0).coerceIn(0, palette.size),
                p.getInt("${key}_size", 2).coerceIn(0, scales.lastIndex)
            )
        }
        return cache[key] ?: TopIconAppearance()
    }

    fun set(context: Context, key: String, value: TopIconAppearance) {
        cache[key] = value
        context.getSharedPreferences("hayalos_top_icon_appearance", Context.MODE_PRIVATE).edit()
            .putInt("${key}_shape", value.shape)
            .putInt("${key}_color", value.color)
            .putInt("${key}_size", value.size)
            .apply()
    }

    fun tint(context: Context, key: String, fallback: Color): Color {
        val color = get(context, key).color
        return if (color == 0) fallback else palette[color - 1]
    }

    fun scale(context: Context, key: String): Float = scales[get(context, key).size]

    fun shape(context: Context, key: String): Shape = when (get(context, key).shape) {
        0 -> CircleShape
        1 -> RoundedCornerShape(10.dp)
        2 -> RoundedCornerShape(2.dp)
        else -> CutCornerShape(7.dp)
    }

    fun reset(context: Context, key: String) = set(context, key, TopIconAppearance())
}

@Composable
fun TopIconAppearanceDialog(
    iconKey: String,
    title: String,
    onDismiss: () -> Unit,
    onAdvanced: (() -> Unit)? = null
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val appearance = TopIconAppearancePrefs.get(context, iconKey)
    val shapeNames = listOf("Daire", "Yuvarlak", "Kare", "Kesik")
    val colorNames = listOf("Otomatik", "Altın", "Buz", "Mor", "Yeşil", "Mercan", "Beyaz", "Pembe", "Mavi")
    val sizeNames = listOf("Çok küçük", "Küçük", "Normal", "Büyük", "Çok büyük")
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth(.94f).widthIn(max = 430.dp).clip(RoundedCornerShape(18.dp))
                .background(Color(0xF0141D2C))
                .border(1.dp, Color(0x6675CFFF), RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("$title İKON AYARLARI", color = Color.White, fontSize = androidx.compose.ui.unit.TextUnit.Unspecified)
            Text("Şekil", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                shapeNames.forEachIndexed { index, name ->
                    FocusBox(Modifier.weight(1f).size(54.dp), TopIconAppearancePrefs.shape(context, iconKey).let { if (index == 0) CircleShape else RoundedCornerShape(8.dp) },
                        selected = appearance.shape == index, onClick = {
                            TopIconAppearancePrefs.set(context, iconKey, appearance.copy(shape = index))
                        }) { focused ->
                        Box(Modifier.fillMaxWidth().padding(4.dp).background(if (focused || appearance.shape == index) Color(0x334FC7D8) else Color.Transparent), contentAlignment = Alignment.Center) {
                            Text(name, color = Color.White)
                        }
                    }
                }
            }
            Text("Renk", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                colorNames.forEachIndexed { index, name ->
                    val swatch = if (index == 0) Color(0xFF9EACC0) else listOf(
                        Color(0xFFFFD36F), Color(0xFF75D8FF), Color(0xFFC5A2FF),
                        Color(0xFF72DDAA), Color(0xFFFF9288), Color.White,
                        Color(0xFFFF6EAA), Color(0xFF8FA8FF)
                    )[index - 1]
                    FocusBox(Modifier.weight(1f).size(27.dp), CircleShape, selected = appearance.color == index, onClick = {
                        TopIconAppearancePrefs.set(context, iconKey, appearance.copy(color = index))
                    }) { focused ->
                        Box(Modifier.fillMaxWidth().padding(3.dp).clip(CircleShape).background(swatch)
                            .border(if (focused || appearance.color == index) 2.dp else 0.dp, Color.White, CircleShape))
                    }
                }
            }
            Text("Boyut: ${sizeNames[appearance.size]}", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FocusBox(Modifier.weight(1f).size(34.dp), RoundedCornerShape(8.dp), onClick = {
                    TopIconAppearancePrefs.set(context, iconKey, appearance.copy(size = (appearance.size - 1).coerceAtLeast(0)))
                }) { Text("−", color = Color.White) }
                FocusBox(Modifier.weight(1f).size(34.dp), RoundedCornerShape(8.dp), onClick = {
                    TopIconAppearancePrefs.set(context, iconKey, appearance.copy(size = (appearance.size + 1).coerceAtMost(4)))
                }) { Text("+", color = Color.White) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                FocusBox(Modifier.weight(1f).size(34.dp), RoundedCornerShape(8.dp), onClick = { TopIconAppearancePrefs.reset(context, iconKey) }) {
                    Text("Sıfırla", color = Color(0xFFB8C7D9))
                }
                if (onAdvanced != null) {
                    FocusBox(Modifier.weight(1f).size(34.dp), RoundedCornerShape(8.dp), onClick = onAdvanced) {
                        Text("Gelişmiş", color = Color(0xFF75D8FF))
                    }
                }
                FocusBox(Modifier.weight(1f).size(34.dp), RoundedCornerShape(8.dp), onClick = onDismiss) {
                    Text("Tamam", color = Color.White)
                }
            }
        }
    }
}
