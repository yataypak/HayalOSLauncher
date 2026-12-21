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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class TopIconAppearance(
    val shape: Int = 2,
    val color: Int = 0,
    val size: Int = 2,
    val ring: Boolean = false,
    val iconBackground: Boolean = false,
    val backgroundColor: Int = 0,
    val backgroundOpacity: Int = 2,
    val outline: Boolean = false,
    val outlineColor: Int = 0,
    val outlineWidth: Int = 1,
    val shadow: Boolean = false,
    val rotation: Int = 0,
    val iconStyle: Int = 0,
    val iconOnly: Boolean = false,
    val labelVisible: Boolean = true,
    val customLabel: String = "",
    val customGlyph: String = "",
    val horizontalPadding: Int = 2,
    val verticalPadding: Int = 2,
    val cornerRadius: Int = 0
)

object TopIconAppearancePrefs {
    private val cache = mutableStateMapOf<String, TopIconAppearance>()
    private val loaded = mutableSetOf<String>()
    val palette = listOf(
        Color(0xFFFFD36F), Color(0xFF75D8FF), Color(0xFFC5A2FF),
        Color(0xFF72DDAA), Color(0xFFFF9288), Color(0xFFFFFFFF),
        Color(0xFFFF6EAA), Color(0xFF8FA8FF), Color(0xFF65D6C4),
        Color(0xFFFFB86B)
    )
    private val scales = listOf(.62f, .76f, .88f, 1f, 1.14f, 1.28f, 1.42f)
    private val shapes = listOf<Shape>(
        CircleShape, RoundedCornerShape(10.dp), RoundedCornerShape(0.dp),
        CutCornerShape(7.dp), RoundedCornerShape(3.dp), RoundedCornerShape(18.dp)
    )
    fun get(context: Context, key: String): TopIconAppearance {
        if (loaded.add(key)) {
            val p = context.getSharedPreferences("hayalos_top_icon_appearance", Context.MODE_PRIVATE)
            cache[key] = TopIconAppearance(
                shape = (p.getInt("${key}_shape", 2).let { saved -> if (key == "prayer" && saved == 1 && !p.contains("${key}_shape")) 2 else saved }).coerceIn(0, shapes.lastIndex),
                color = p.getInt("${key}_color", 0).coerceIn(0, palette.size),
                size = p.getInt("${key}_size", 3).coerceIn(0, scales.lastIndex),
                ring = p.getBoolean("${key}_ring", false),
                iconBackground = p.getBoolean("${key}_iconBackground", false),
                backgroundColor = p.getInt("${key}_backgroundColor", 0).coerceIn(0, palette.size),
                backgroundOpacity = p.getInt("${key}_backgroundOpacity", 2).coerceIn(0, 5),
                outline = p.getBoolean("${key}_outline", false),
                outlineColor = p.getInt("${key}_outlineColor", 1).coerceIn(0, palette.size),
                outlineWidth = p.getInt("${key}_outlineWidth", 1).coerceIn(0, 4),
                shadow = p.getBoolean("${key}_shadow", false),
                rotation = p.getInt("${key}_rotation", 0).coerceIn(-180, 180),
                iconStyle = p.getInt("${key}_iconStyle", 0).coerceIn(0, 3),
                iconOnly = p.getBoolean("${key}_iconOnly", false),
                labelVisible = p.getBoolean("${key}_labelVisible", true),
                customLabel = p.getString("${key}_customLabel", "") ?: "",
                customGlyph = p.getString("${key}_customGlyph", "") ?: "",
                horizontalPadding = p.getInt("${key}_horizontalPadding", 2).coerceIn(0, 5),
                verticalPadding = p.getInt("${key}_verticalPadding", 2).coerceIn(0, 5),
                cornerRadius = p.getInt("${key}_cornerRadius", 0).coerceIn(0, 5)
            )
        }
        return cache[key] ?: TopIconAppearance()
    }
    fun set(context: Context, key: String, value: TopIconAppearance) {
        cache[key] = value
        context.getSharedPreferences("hayalos_top_icon_appearance", Context.MODE_PRIVATE).edit()
            .putInt("${key}_shape", value.shape).putInt("${key}_color", value.color)
            .putInt("${key}_size", value.size).putBoolean("${key}_ring", value.ring)
            .putBoolean("${key}_iconBackground", value.iconBackground)
            .putInt("${key}_backgroundColor", value.backgroundColor)
            .putInt("${key}_backgroundOpacity", value.backgroundOpacity)
            .putBoolean("${key}_outline", value.outline).putInt("${key}_outlineColor", value.outlineColor)
            .putInt("${key}_outlineWidth", value.outlineWidth).putBoolean("${key}_shadow", value.shadow)
            .putInt("${key}_rotation", value.rotation).putInt("${key}_iconStyle", value.iconStyle)
            .putBoolean("${key}_iconOnly", value.iconOnly).putBoolean("${key}_labelVisible", value.labelVisible)
            .putString("${key}_customLabel", value.customLabel).putString("${key}_customGlyph", value.customGlyph)
            .putInt("${key}_horizontalPadding", value.horizontalPadding)
            .putInt("${key}_verticalPadding", value.verticalPadding)
            .putInt("${key}_cornerRadius", value.cornerRadius).apply()
    }
    fun tint(context: Context, key: String, fallback: Color): Color {
        val index = get(context, key).color
        return if (index == 0) fallback else palette[index - 1]
    }
    fun background(context: Context, key: String, fallback: Color, focused: Boolean = false): Color {
        val a = get(context, key)
        if (!a.iconBackground && !a.ring) return Color.Transparent
        val base = if (a.backgroundColor == 0) fallback else palette[a.backgroundColor - 1]
        val alpha = listOf(.04f, .08f, .14f, .22f, .32f, .46f)[a.backgroundOpacity]
        return base.copy(alpha = if (focused) (alpha + .18f).coerceAtMost(.72f) else alpha)
    }
    fun outlineColor(context: Context, key: String, fallback: Color): Color {
        val index = get(context, key).outlineColor
        return if (index == 0) fallback else palette[index - 1]
    }
    fun scale(context: Context, key: String): Float = scales[get(context, key).size]
    fun ring(context: Context, key: String): Boolean = get(context, key).ring
    fun shape(context: Context, key: String): Shape {
        val a = get(context, key)
        return when (a.shape) {
            5 -> CircleShape
            4 -> RoundedCornerShape(listOf(4, 8, 12, 18, 24, 30)[a.cornerRadius].dp)
            else -> shapes[a.shape]
        }
    }
    fun reset(context: Context, key: String) = set(context, key, TopIconAppearance())
    fun clearCache() { cache.clear(); loaded.clear() }
}

@Composable
fun TopIconAppearanceDialog(
    iconKey: String,
    title: String,
    onDismiss: () -> Unit,
    onAdvanced: (() -> Unit)? = null
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val a = TopIconAppearancePrefs.get(context, iconKey)
    var iconGroup by remember(iconKey){mutableStateOf(0)}
    val colors = listOf("Otomatik", "Altın", "Buz mavisi", "Mor", "Yeşil", "Mercan", "Beyaz", "Pembe", "Mavi", "Turkuaz", "Turuncu")
    val colorValues = listOf(Color(0xFF9EACC0)) + TopIconAppearancePrefs.palette
    val sizes = listOf("Minik", "Çok küçük", "Küçük", "Normal", "Büyük", "Çok büyük", "Dev")
    val shapes = listOf("Daire", "Yuvarlak kare", "Dikdörtgen", "Kesik köşe", "Yumuşak kare", "Oval")
    val opacities = listOf(4, 8, 14, 22, 32, 46)
    @Composable fun toggle(label: String, value: Boolean, change: (Boolean) -> Unit) {
        FocusBox(Modifier.fillMaxWidth().size(36.dp), RoundedCornerShape(8.dp), selected = value, onClick = { change(!value) }) {
            Text("$label: ${if (value) "AÇIK" else "KAPALI"}", color = Color.White)
        }
    }
    @Composable fun stepper(label: String, value: Int, names: List<String>, change: (Int) -> Unit) {
        Text("$label: ${names[value.coerceIn(0, names.lastIndex)]}", color = Color(0xFFB8C7D9))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FocusBox(Modifier.weight(1f).size(32.dp), RoundedCornerShape(7.dp), onClick = { change((value - 1).coerceAtLeast(0)) }) { Text("−", color = Color.White) }
            FocusBox(Modifier.weight(1f).size(32.dp), RoundedCornerShape(7.dp), onClick = { change((value + 1).coerceAtMost(names.lastIndex)) }) { Text("+", color = Color.White) }
        }
    }
    @Composable fun colorPicker(label: String, selected: Int, change: (Int) -> Unit) {
        Text("$label • Seçili: ${colors.getOrElse(selected) { "Otomatik" }}", color = Color(0xFFB8C7D9), fontSize = 10.sp)
        colorValues.forEachIndexed { index, color ->
            if (index % 5 == 0) Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                colorValues.drop(index).take(5).forEachIndexed { offset, swatch ->
                    val swatchIndex = index + offset
                    FocusBox(Modifier.weight(1f).height(48.dp), RoundedCornerShape(8.dp), selected = selected == swatchIndex, onClick = { change(swatchIndex) }) {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Box(Modifier.size(19.dp).clip(CircleShape).background(swatch).border(if (selected == swatchIndex) 2.dp else 1.dp, Color.White.copy(alpha = .85f), CircleShape))
                            Text(if (swatchIndex == 0) "Otomatik" else colors.getOrElse(swatchIndex){"Renk "+swatchIndex}, color = Color.White, fontSize = 10.sp, maxLines = 2)
                        }
                    }
                }
            }
        }
    }
    HayalDialogFocusGuard("top_icon_appearance_$iconKey")
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxWidth(.92f).widthIn(max = 760.dp).heightIn(max = 820.dp).verticalScroll(rememberScrollState())
            .clip(RoundedCornerShape(18.dp)).background(Color(0xF0141D2C))
            .border(1.dp, Color(0x8875CFFF), RoundedCornerShape(18.dp)).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("$title • AYRINTILI İKON STÜDYOSU", color = Color.White)
            Text("Bu ayarlar yalnızca seçtiğin üst menü ikonuna uygulanır.", color = Color(0xFF9FB2C8))
            Text("CANLI ÖNİZLEME", color = Color(0xFF75D8FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            val iconPreviewShape = TopIconAppearancePrefs.shape(context, iconKey)
            val iconPreviewColor = if (a.backgroundColor == 0) Color(0xFF34465F) else TopIconAppearancePrefs.palette[(a.backgroundColor - 1).coerceIn(0, TopIconAppearancePrefs.palette.lastIndex)]
            Box(Modifier.fillMaxWidth().height(48.dp).clip(iconPreviewShape)
                .background(if (a.iconBackground) iconPreviewColor.copy(alpha = listOf(.04f, .08f, .14f, .22f, .32f, .46f)[a.backgroundOpacity.coerceIn(0, 5)]) else Color.Transparent)
                .border(if (a.outline) (a.outlineWidth + 1).dp else 0.dp, if (a.outline) TopIconAppearancePrefs.palette[(a.outlineColor - 1).coerceIn(0, TopIconAppearancePrefs.palette.lastIndex)] else Color.Transparent, iconPreviewShape), contentAlignment = Alignment.Center) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(a.customGlyph.ifBlank { "✦" }, color = TopIconAppearancePrefs.tint(context, iconKey, Color.White), fontSize = (12+a.size*3).sp)
                    if (!a.iconOnly && a.labelVisible) Text(a.customLabel.ifBlank { title }, color = Color.White, fontSize = 11.sp)
                }
            }
            listOf("Hazır tasarım","İkon ve boyut","Arka plan","Çerçeve","Başlık ve boşluk").withIndex().toList().chunked(3).forEach{row->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){row.forEach{(i,name)->FocusBox(Modifier.weight(1f).height(34.dp),RoundedCornerShape(7.dp),selected=iconGroup==i,onClick={iconGroup=i}){Text(name,color=Color.White,fontSize=10.sp,maxLines=2)}};repeat(3-row.size){Spacer(Modifier.weight(1f))}}}
            if(iconGroup==0){
            Text("HAZIR İKON TASARIMLARI", color = Color(0xFF75D8FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            listOf(
                "Cam" to a.copy(shape = 1, ring = true, iconBackground = true, backgroundColor = 3, backgroundOpacity = 3, outline = true, outlineColor = 2, outlineWidth = 1, shadow = true),
                "Neon" to a.copy(shape = 0, ring = true, iconBackground = true, backgroundColor = 6, backgroundOpacity = 4, outline = true, outlineColor = 6, outlineWidth = 2, shadow = true),
                "Minimal" to a.copy(shape = 2, ring = false, iconBackground = false, outline = false, shadow = false, color = 0),
                "Tema uyumlu" to TopIconAppearance()
            ).chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { (name, preset) ->
                        FocusBox(Modifier.weight(1f).height(46.dp), RoundedCornerShape(9.dp), onClick = { TopIconAppearancePrefs.set(context, iconKey, preset) }) {
                            Column(Modifier.fillMaxWidth().padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Box(Modifier.size(17.dp).clip(if (preset.shape == 0) CircleShape else RoundedCornerShape(6.dp))
                                    .background(TopIconAppearancePrefs.palette[(preset.backgroundColor - 1).coerceIn(0, TopIconAppearancePrefs.palette.lastIndex)]))
                                Text(name, color = Color.White, fontSize = 8.sp)
                            }
                        }
                    }
                }
            }
            }
            if(iconGroup==1){
            Text("İKON GÖRÜNÜMÜ", color = Color(0xFF75D8FF))
            stepper("İkon boyutu", a.size, sizes) { TopIconAppearancePrefs.set(context, iconKey, a.copy(size = it)) }
            stepper("İkon şekli", a.shape, shapes) { TopIconAppearancePrefs.set(context, iconKey, a.copy(shape = it)) }
            colorPicker("İkon rengi", a.color) { TopIconAppearancePrefs.set(context, iconKey, a.copy(color = it)) }
            stepper("Dönüş açısı", ((a.rotation + 180) / 15).coerceIn(0, 24), (0..24).map { "${it * 15 - 180}°" }) {
                TopIconAppearancePrefs.set(context, iconKey, a.copy(rotation = it * 15 - 180))
            }
            stepper("İkon stili", a.iconStyle, listOf("Dolu", "İnce", "Kalın", "Yumuşak")) { TopIconAppearancePrefs.set(context, iconKey, a.copy(iconStyle = it)) }
            toggle("Yalnızca ikon göster", a.iconOnly) { TopIconAppearancePrefs.set(context, iconKey, a.copy(iconOnly = it)) }
            }
            if(iconGroup==2){
            Text("ARKA PLAN VE HALKA", color = Color(0xFF75D8FF))
            toggle("İkon arka planı", a.iconBackground) { TopIconAppearancePrefs.set(context, iconKey, a.copy(iconBackground = it)) }
            toggle("Halka / renk diski", a.ring) { TopIconAppearancePrefs.set(context, iconKey, a.copy(ring = it)) }
            colorPicker("Arka plan rengi", a.backgroundColor) { TopIconAppearancePrefs.set(context, iconKey, a.copy(backgroundColor = it)) }
            stepper("Arka plan opaklığı", a.backgroundOpacity, opacities.map { "%$it" }) { TopIconAppearancePrefs.set(context, iconKey, a.copy(backgroundOpacity = it)) }
            }
            if(iconGroup==3){
            Text("ÇERÇEVE VE DERİNLİK", color = Color(0xFF75D8FF))
            toggle("İkon kenarlığı", a.outline) { TopIconAppearancePrefs.set(context, iconKey, a.copy(outline = it)) }
            colorPicker("Kenarlık rengi", a.outlineColor) { TopIconAppearancePrefs.set(context, iconKey, a.copy(outlineColor = it)) }
            stepper("Kenarlık kalınlığı", a.outlineWidth, listOf("Kapalı", "İnce", "Normal", "Kalın", "Çok kalın")) { TopIconAppearancePrefs.set(context, iconKey, a.copy(outlineWidth = it)) }
            toggle("Gölge efekti", a.shadow) { TopIconAppearancePrefs.set(context, iconKey, a.copy(shadow = it)) }
            }
            if(iconGroup==4){
            Text("BOŞLUK VE YAZI", color = Color(0xFF75D8FF))
            stepper("Yatay iç boşluk", a.horizontalPadding, listOf("0 dp", "2 dp", "4 dp", "6 dp", "8 dp", "10 dp")) { TopIconAppearancePrefs.set(context, iconKey, a.copy(horizontalPadding = it)) }
            stepper("Dikey iç boşluk", a.verticalPadding, listOf("0 dp", "2 dp", "4 dp", "6 dp", "8 dp", "10 dp")) { TopIconAppearancePrefs.set(context, iconKey, a.copy(verticalPadding = it)) }
            toggle("Başlık yazısını göster", a.labelVisible) { TopIconAppearancePrefs.set(context, iconKey, a.copy(labelVisible = it)) }
            OutlinedTextField(value = a.customLabel, onValueChange = { TopIconAppearancePrefs.set(context, iconKey, a.copy(customLabel = it.take(24))) },
                singleLine = true, label = { Text("Özel ikon adı / etiketi") })
            OutlinedTextField(value = a.customGlyph, onValueChange = { TopIconAppearancePrefs.set(context, iconKey, a.copy(customGlyph = it.take(4))) },
                singleLine = true, label = { Text("Özel sembol (emoji veya karakter)") })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                FocusBox(Modifier.weight(1f).size(36.dp), RoundedCornerShape(8.dp), onClick = { TopIconAppearancePrefs.reset(context, iconKey) }) { Text("Varsayılana dön", color = Color(0xFFB8C7D9)) }
                if (onAdvanced != null) FocusBox(Modifier.weight(1f).size(36.dp), RoundedCornerShape(8.dp), onClick = onAdvanced) { Text("Ek ayarlar", color = Color(0xFF75D8FF)) }
                FocusBox(Modifier.weight(1f).size(36.dp), RoundedCornerShape(8.dp), onClick = onDismiss) { Text("Tamam", color = Color.White) }
            }
        }
    }
}

data class TopMenuFrameAppearance(
    val background: Boolean = true,
    val outline: Boolean = false,
    val radius: Int = 0,
    val opacity: Int = 2,
    val outlineWidth: Int = 1,
    val shape: Int = 0,
    val backgroundColor: Int = 0,
    val outlineColor: Int = 1,
    val gradientStyle: Int = 1,
    val shadow: Boolean = true,
    val glow: Boolean = false,
    val widthScale: Int = 4,
    val heightScale: Int = 2,
    val imageUri: String = "",
    val imageOverlay: Int = 2
)
object TopMenuFramePrefs {
    private const val FILE = "hayalos_top_menu_frame"
    private val cached = mutableStateOf<TopMenuFrameAppearance?>(null)
    fun get(context: Context): TopMenuFrameAppearance {
        cached.value?.let { return it }
        val p = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        return TopMenuFrameAppearance(
            background = p.getBoolean("background", true),
            outline = p.getBoolean("outline", false),
            radius = p.getInt("radius", 0).coerceIn(0, 4),
            opacity = p.getInt("opacity", 2).coerceIn(0, 4),
            outlineWidth = p.getInt("outlineWidth", 1).coerceIn(0, 3),
            shape = p.getInt("shape", 0).coerceIn(0, 5),
            backgroundColor = p.getInt("backgroundColor", 0).coerceIn(0, 10),
            outlineColor = p.getInt("outlineColor", 0).coerceIn(0, 10),
            gradientStyle = p.getInt("gradientStyle", 1).coerceIn(0, 4),
            shadow = p.getBoolean("shadow", true),
            glow = p.getBoolean("glow", false),
            widthScale = p.getInt("widthScale", 4).coerceIn(0, 4),
            heightScale = p.getInt("heightScale", 2).coerceIn(0, 4),
            imageUri = p.getString("imageUri", "") ?: "",
            imageOverlay = p.getInt("imageOverlay", 2).coerceIn(0, 4)
        ).also { cached.value = it }
    }
    fun set(context: Context, value: TopMenuFrameAppearance) {
        cached.value = value
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putBoolean("background", value.background).putBoolean("outline", value.outline)
            .putInt("radius", value.radius).putInt("opacity", value.opacity)
            .putInt("outlineWidth", value.outlineWidth).putInt("shape", value.shape)
            .putInt("backgroundColor", value.backgroundColor).putInt("outlineColor", value.outlineColor)
            .putInt("gradientStyle", value.gradientStyle).putBoolean("shadow", value.shadow)
            .putBoolean("glow", value.glow).putInt("widthScale", value.widthScale)
            .putInt("heightScale", value.heightScale).putString("imageUri", value.imageUri)
            .putInt("imageOverlay", value.imageOverlay).apply()
    }
    fun reset(context: Context) {
        cached.value = TopMenuFrameAppearance()
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().clear().apply()
    }
    fun clearCache() { cached.value = null }
}
@Composable
fun TopMenuFrameAppearanceDialog(onDismiss: () -> Unit, onPickImage: () -> Unit = {}) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val a = TopMenuFramePrefs.get(context)
    val colors = listOf(Color(0xFFFFD36F), Color(0xFF75D8FF), Color(0xFFC5A2FF),
        Color(0xFF72DDAA), Color(0xFFFF9288), Color(0xFFFF6EAA), Color(0xFF8FA8FF),
        Color(0xFF65D6C4), Color(0xFFFFB86B), Color(0xFFFFFFFF))
    val opacity = listOf(.04f, .10f, .16f, .23f, .32f)
    val shapeNames = listOf("Düz köşe", "Yuvarlak", "Yumuşak kapsül", "Tam kapsül", "Kesik köşe", "Oval")
    val gradientNames = listOf("Tek renk", "Yatay geçiş", "Dikey geçiş", "Aurora", "Cam efekti")
    @Composable fun stepper(label: String, value: Int, names: List<String>, change: (Int) -> Unit) {
        Text("$label: ${names[value.coerceIn(0, names.lastIndex)]}", color = Color(0xFFB8C7D9), fontSize = 10.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            FocusBox(Modifier.weight(1f).height(30.dp), RoundedCornerShape(7.dp), onClick = { change((value - 1).coerceAtLeast(0)) }) { Text("−", color = Color.White) }
            FocusBox(Modifier.weight(1f).height(30.dp), RoundedCornerShape(7.dp), onClick = { change((value + 1).coerceAtMost(names.lastIndex)) }) { Text("+", color = Color.White) }
        }
    }
    @Composable fun swatches(label: String, selected: Int, change: (Int) -> Unit) {
        val names = listOf("Altın", "Buz", "Mor", "Yeşil", "Mercan", "Pembe", "Mavi", "Turkuaz", "Turuncu", "Beyaz")
        Text("$label • Seçili: ${if (selected == 0) "Tema rengi" else names[selected - 1]}", color = Color(0xFFB8C7D9), fontSize = 10.sp)
        colors.chunked(5).forEachIndexed { rowIndex, rowColors ->
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                rowColors.forEachIndexed { columnIndex, color ->
                    val index = rowIndex * 5 + columnIndex + 1
                    FocusBox(Modifier.weight(1f).height(34.dp), RoundedCornerShape(8.dp), selected = selected == index, onClick = { change(index) }) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Box(Modifier.size(13.dp).clip(CircleShape).background(color))
                            Text(names[index - 1], color = Color.White, fontSize = 7.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
        FocusBox(Modifier.fillMaxWidth().height(30.dp), RoundedCornerShape(7.dp), selected = selected == 0, onClick = { change(0) }) {
            Text("Tema rengini kullan", color = Color.White, fontSize = 9.sp)
        }
    }
    @Composable fun toggle(label: String, value: Boolean, change: (Boolean) -> Unit) {
        FocusBox(Modifier.fillMaxWidth().height(32.dp), RoundedCornerShape(8.dp), selected = value, onClick = { change(!value) }) {
            Text("$label: ${if (value) "AÇIK" else "KAPALI"}", color = Color.White, fontSize = 10.sp)
        }
    }
    HayalDialogFocusGuard("top_menu_frame_appearance")
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxWidth(.94f).widthIn(max = 520.dp).heightIn(max = 720.dp).verticalScroll(rememberScrollState())
            .clip(RoundedCornerShape(18.dp)).background(Color(0xF0141D2C))
            .border(1.dp, Color(0x6675CFFF), RoundedCornerShape(18.dp)).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("ÜST MENÜ • ÇERÇEVE VE ARKA PLAN STÜDYOSU", color = Color.White, fontWeight = FontWeight.Black)
            Text("Dış halka, menü zemini ve çerçeve birbirinden bağımsız ayarlanır.", color = Color(0xFF9FB2C8), fontSize = 9.sp)
            Text("CANLI ÖNİZLEME", color = Color(0xFF75D8FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            val framePreviewShape = when (a.shape) { 0 -> RoundedCornerShape(0.dp); 1 -> RoundedCornerShape(listOf(0, 8, 16, 30, 40)[a.radius].dp); 2 -> RoundedCornerShape(22.dp); 3 -> RoundedCornerShape(50.dp); 4 -> CutCornerShape(12.dp); else -> CircleShape }
            val framePreviewColor = if (a.backgroundColor == 0) Color(0xFF34465F) else colors[(a.backgroundColor - 1).coerceIn(0, colors.lastIndex)]
            val framePreviewBorder = if (a.outlineColor == 0) Color(0xFF75D8FF) else colors[(a.outlineColor - 1).coerceIn(0, colors.lastIndex)]
            Box(Modifier.fillMaxWidth().height(48.dp).clip(framePreviewShape)
                .background(if (a.background) Brush.horizontalGradient(listOf(framePreviewColor.copy(alpha = opacity[a.opacity]), framePreviewBorder.copy(alpha = opacity[a.opacity]))) else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent)))
                .border(if (a.outline) (a.outlineWidth + 1).dp else 0.dp, if (a.outline) framePreviewBorder else Color.Transparent, framePreviewShape), contentAlignment = Alignment.Center) {
                Text("ÜST MENÜ  •  SAAT  •  HAVA  •  KISAYOLLAR", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Text("HAZIR GÖRÜNÜMLER", color = Color(0xFF75D8FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            listOf(
                "Aurora cam" to a.copy(background = true, outline = true, shape = 1, radius = 3, opacity = 3, gradientStyle = 3, shadow = true, glow = true, backgroundColor = 3, outlineColor = 2),
                "Gece neon" to a.copy(background = true, outline = true, shape = 2, radius = 2, opacity = 4, gradientStyle = 1, shadow = true, glow = true, backgroundColor = 3, outlineColor = 6),
                "Minimal düz" to a.copy(background = true, outline = false, shape = 0, radius = 0, opacity = 1, gradientStyle = 0, shadow = false, glow = false, backgroundColor = 10),
                "Tema uyumlu" to TopMenuFrameAppearance()
            ).chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    row.forEach { (name, preset) ->
                        FocusBox(Modifier.weight(1f).height(52.dp), RoundedCornerShape(10.dp), onClick = { TopMenuFramePrefs.set(context, preset) }) {
                            Column(Modifier.fillMaxWidth().padding(5.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(Modifier.fillMaxWidth(.8f).height(12.dp).clip(RoundedCornerShape(6.dp))
                                    .background(Brush.horizontalGradient(listOf(colors[(preset.backgroundColor - 1).coerceIn(0, colors.lastIndex)], colors[(preset.outlineColor - 1).coerceIn(0, colors.lastIndex)])))
                                    .border(1.dp, Color.White.copy(alpha = .65f), RoundedCornerShape(6.dp)))
                                Text(name, color = Color.White, fontSize = 8.sp)
                            }
                        }
                    }
                }
            }
            toggle("Menü arka planı", a.background) { TopMenuFramePrefs.set(context, a.copy(background = it)) }
            toggle("Dış halka / çerçeve", a.outline) { TopMenuFramePrefs.set(context, a.copy(outline = it)) }
            toggle("Çerçeve gölgesi", a.shadow) { TopMenuFramePrefs.set(context, a.copy(shadow = it)) }
            toggle("Dış parlama", a.glow) { TopMenuFramePrefs.set(context, a.copy(glow = it)) }
            stepper("Çerçeve şekli", a.shape, shapeNames) { TopMenuFramePrefs.set(context, a.copy(shape = it)) }
            stepper("Köşe yuvarlaklığı", a.radius, listOf("0 dp • Dikdörtgen", "8 dp", "16 dp", "30 dp", "40 dp")) { TopMenuFramePrefs.set(context, a.copy(radius = it)) }
            stepper("Arka plan stili", a.gradientStyle, gradientNames) { TopMenuFramePrefs.set(context, a.copy(gradientStyle = it)) }
            swatches("Arka plan rengi", a.backgroundColor) { TopMenuFramePrefs.set(context, a.copy(backgroundColor = it)) }
            swatches("Çerçeve rengi", a.outlineColor) { TopMenuFramePrefs.set(context, a.copy(outlineColor = it)) }
            stepper("Çerçeve kalınlığı", a.outlineWidth, listOf("İnce", "Normal", "Kalın", "Çok kalın")) { TopMenuFramePrefs.set(context, a.copy(outlineWidth = it)) }
            stepper("Arka plan opaklığı", a.opacity, opacity.map { "${(it * 100).toInt()}%" }) { TopMenuFramePrefs.set(context, a.copy(opacity = it)) }
            stepper("Menü genişliği", a.widthScale, listOf("80%", "85%", "90%", "95%", "100%")) { TopMenuFramePrefs.set(context, a.copy(widthScale = it)) }
            stepper("Menü yüksekliği", a.heightScale, listOf("90%", "95%", "100%", "110%", "120%")) { TopMenuFramePrefs.set(context, a.copy(heightScale = it)) }
            stepper("Görsel karartma", a.imageOverlay, listOf("Yok", "Hafif", "Orta", "Koyu", "Çok koyu")) { TopMenuFramePrefs.set(context, a.copy(imageOverlay = it)) }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FocusBox(Modifier.weight(1f).height(34.dp), RoundedCornerShape(8.dp), onClick = onPickImage) { Text("Arka plan görseli seç", color = Color(0xFF75D8FF), fontSize = 9.sp) }
                FocusBox(Modifier.weight(1f).height(34.dp), RoundedCornerShape(8.dp), onClick = { TopMenuFramePrefs.set(context, a.copy(imageUri = "")) }) { Text("Görseli kaldır", color = Color(0xFFB8C7D9), fontSize = 9.sp) }
            }
            if (a.imageUri.isNotBlank()) Text("Özel arka plan görseli seçili", color = Color(0xFF72DDAA), fontSize = 9.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FocusBox(Modifier.weight(1f).height(36.dp), RoundedCornerShape(8.dp), onClick = { TopMenuFramePrefs.reset(context) }) { Text("Varsayılana dön", color = Color(0xFFB8C7D9), fontSize = 9.sp) }
                FocusBox(Modifier.weight(1f).height(36.dp), RoundedCornerShape(8.dp), onClick = onDismiss) { Text("Tamam", color = Color.White) }
            }
        }
    }
}


data class ShelfTitleAppearance(
    val background: Boolean = true,
    val outline: Boolean = true,
    val iconBackground: Boolean = false,
    val radius: Int = 2,
    val opacity: Int = 2,
    val accent: Int = -1,
    val railWidth: Int = 2,
    val cardWidth: Int = 2,
    val cardHeight: Int = 2,
    val categoryHeight: Int = 2,
    val titleSize: Int = 2,
    val iconSize: Int = 2,
    val categoryTextSize: Int = 2,
    val titleTextColor: Int = 9,
    val categoryColor: Int = -1,
    val titleIcon: Int = -1,
    val showCategoryDots: Boolean = false,
    val iconColor: Int = 9,
    val categoryBackground: Boolean = true,
    val categoryOutline: Boolean = true,
    val categoryRadius: Int = 0,
    val cardRadius: Int = 2,
    val cardOverlay: Boolean = true,
    val cardOutline: Boolean = true,
    val cardTextSize: Int = 2,
    val cardGap: Int = 1,
    val titleOverride: String = "",
    val cardColor: Int = -1,
    val cardTextColor: Int = 9,
    val categoryTextColor: Int = 9,
    val fontFamily: Int = 0
)

object ShelfTitleAppearancePrefs {
    private const val FILE = "hayalos_shelf_title_appearance"
    private val cache = mutableStateMapOf<String, ShelfTitleAppearance>()
    private val loaded = mutableSetOf<String>()
    fun get(context: Context, key: String): ShelfTitleAppearance {
        if (loaded.add(key)) {
            val p = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            cache[key] = ShelfTitleAppearance(
                p.getBoolean("${key}_background", true),
                p.getBoolean("${key}_outline", true),
                p.getBoolean("${key}_iconBackground", false),
                p.getInt("${key}_radius", 2).coerceIn(0, 4),
                p.getInt("${key}_opacity", 2).coerceIn(0, 4),
                p.getInt("${key}_accent", -1).coerceIn(-1, 9),
                p.getInt("${key}_railWidth", 2).coerceIn(0, 4),
                p.getInt("${key}_cardWidth", 2).coerceIn(0, 4),
                p.getInt("${key}_cardHeight", 2).coerceIn(0, 4),
                p.getInt("${key}_categoryHeight", 2).coerceIn(0, 4),
                p.getInt("${key}_titleSize", 2).coerceIn(0, 4),
                p.getInt("${key}_iconSize", 2).coerceIn(0, 4),
                p.getInt("${key}_categoryTextSize", 2).coerceIn(0, 4),
                p.getInt("${key}_titleTextColor", 9).coerceIn(0, 9),
                p.getInt("${key}_categoryColor", -1).coerceIn(-1, 9),
                p.getInt("${key}_titleIcon", -1).coerceIn(-1, 7),
                p.getBoolean("${key}_showCategoryDots", false),
                p.getInt("${key}_iconColor", 9).coerceIn(0, 9),
                p.getBoolean("${key}_categoryBackground", true),
                p.getBoolean("${key}_categoryOutline", true),
                p.getInt("${key}_categoryRadius", 0).coerceIn(0, 4),
                p.getInt("${key}_cardRadius", 2).coerceIn(0, 4),
                p.getBoolean("${key}_cardOverlay", true),
                p.getBoolean("${key}_cardOutline", true),
                p.getInt("${key}_cardTextSize", 2).coerceIn(0, 4),
                p.getInt("${key}_cardGap", 1).coerceIn(0, 4),
                p.getString("${key}_titleOverride", "") ?: "",
                p.getInt("${key}_cardColor", -1).coerceIn(-1, 9),
                p.getInt("${key}_cardTextColor", 9).coerceIn(0, 9),
                p.getInt("${key}_categoryTextColor", 9).coerceIn(0, 9),
                p.getInt("${key}_fontFamily", 0).coerceIn(0, 4)
            )
        }
        return cache[key] ?: ShelfTitleAppearance()
    }
    fun set(context: Context, key: String, a: ShelfTitleAppearance) {
        cache[key] = a
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putBoolean("${key}_background", a.background)
            .putBoolean("${key}_outline", a.outline)
            .putBoolean("${key}_iconBackground", a.iconBackground)
            .putInt("${key}_radius", a.radius)
            .putInt("${key}_opacity", a.opacity)
            .putInt("${key}_accent", a.accent)
            .putInt("${key}_railWidth", a.railWidth)
            .putInt("${key}_cardWidth", a.cardWidth)
            .putInt("${key}_cardHeight", a.cardHeight)
            .putInt("${key}_categoryHeight", a.categoryHeight)
            .putInt("${key}_titleSize", a.titleSize)
            .putInt("${key}_iconSize", a.iconSize)
            .putInt("${key}_categoryTextSize", a.categoryTextSize)
            .putInt("${key}_titleTextColor", a.titleTextColor)
            .putInt("${key}_categoryColor", a.categoryColor)
            .putInt("${key}_titleIcon", a.titleIcon)
            .putBoolean("${key}_showCategoryDots", a.showCategoryDots)
            .putInt("${key}_iconColor", a.iconColor)
            .putBoolean("${key}_categoryBackground", a.categoryBackground)
            .putBoolean("${key}_categoryOutline", a.categoryOutline)
            .putInt("${key}_categoryRadius", a.categoryRadius)
            .putInt("${key}_cardRadius", a.cardRadius)
            .putBoolean("${key}_cardOverlay", a.cardOverlay)
            .putBoolean("${key}_cardOutline", a.cardOutline)
            .putInt("${key}_cardTextSize", a.cardTextSize)
            .putInt("${key}_cardGap", a.cardGap)
            .putString("${key}_titleOverride", a.titleOverride)
            .putInt("${key}_cardColor", a.cardColor)
            .putInt("${key}_cardTextColor", a.cardTextColor)
            .putInt("${key}_categoryTextColor", a.categoryTextColor)
            .putInt("${key}_fontFamily", a.fontFamily).apply()
    }
    fun reset(context: Context, key: String) {
        set(context, key, ShelfTitleAppearance())
    }
    fun clearCache() {
        cache.clear()
        loaded.clear()
    }
}

@Composable
fun ShelfTitleAppearanceDialog(
    shelfKey: String,
    title: String,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val a = ShelfTitleAppearancePrefs.get(context, shelfKey)
    var shelfGroup by remember(shelfKey){mutableStateOf(0)}
    val radii = listOf(4, 8, 12, 18, 24)
    val opacities = listOf(8, 14, 20, 28, 38)
    val swatches = listOf(
        Color(0xFFFFD36F), Color(0xFF75D8FF), Color(0xFFC5A2FF), Color(0xFF72DDAA),
        Color(0xFFFF9288), Color(0xFFFF6EAA), Color(0xFF8FA8FF), Color(0xFF65D6C4),
        Color(0xFFFFB86B), Color(0xFFE6EDF7)
    )
    HayalDialogFocusGuard("shelf_title_appearance_$shelfKey")
    Dialog(onDismissRequest = onDismiss, properties=DialogProperties(usePlatformDefaultWidth=false)) {
        Column(Modifier.fillMaxWidth(.94f).widthIn(max = 760.dp).heightIn(max=820.dp)
            .verticalScroll(rememberScrollState())
            .clip(RoundedCornerShape(18.dp)).background(Color(0xF0141D2C))
            .border(1.dp, Color(0x6675CFFF), RoundedCornerShape(18.dp))
            .padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("RAF VE KART GÖRÜNÜM STÜDYOSU", color = Color.White, fontWeight = FontWeight.Bold)
            Text("Önizleme, kategori etiketini ve içerik kartlarını birlikte gösterir. Ayarlar yalnızca bu raf türüne uygulanır.", color = Color(0xFF9FB2C8), fontSize = 9.sp)
            Text("CANLI ÖNİZLEME", color = Color(0xFF75D8FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            val shelfPreviewRadius = listOf(0, 4, 7, 12, 18)[a.cardRadius.coerceIn(0, 4)]
            val categoryPreviewRadius = listOf(0, 4, 8, 12, 18)[a.categoryRadius.coerceIn(0, 4)]
            Row(Modifier.fillMaxWidth().height(62.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(categoryPreviewRadius.dp)).background(swatches[(a.categoryColor.coerceAtLeast(0)).coerceIn(0, swatches.lastIndex)].copy(alpha = .8f)), contentAlignment = Alignment.Center) { Text("KATEGORİ", color = Color.White, fontSize = 9.sp) }
                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(shelfPreviewRadius.dp)).background(swatches[(a.cardColor.coerceAtLeast(0)).coerceIn(0, swatches.lastIndex)].copy(alpha = .65f)), contentAlignment = Alignment.Center) { Text("İÇERİK KARTI", color = Color.White, fontSize = 9.sp) }
            }
            listOf("Hazır tasarım","Başlık ve zemin","Boyut ve yazı","Köşeler ve kartlar","Renkler ve ikon").withIndex().toList().chunked(3).forEach{row->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){row.forEach{(i,name)->FocusBox(Modifier.weight(1f).height(34.dp),RoundedCornerShape(7.dp),selected=shelfGroup==i,onClick={shelfGroup=i}){Text(name,color=Color.White,fontSize=10.sp,maxLines=2)}};repeat(3-row.size){Spacer(Modifier.weight(1f))}}}
            if(shelfGroup==0){
            Text("HAZIR RAF TASARIMLARI", color = Color(0xFF75D8FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            listOf(
                "Cam / Aurora" to a.copy(background = true, outline = true, iconBackground = true, radius = 3, opacity = 3, accent = 2, categoryBackground = true, categoryOutline = true, cardOverlay = true, cardOutline = true, cardRadius = 3, categoryRadius = 3, cardColor = 2, categoryColor = 3, fontFamily = 0),
                "Neon renkli" to a.copy(background = true, outline = true, iconBackground = true, radius = 2, opacity = 4, accent = 5, categoryBackground = true, categoryOutline = true, cardOverlay = true, cardOutline = true, cardRadius = 2, categoryRadius = 2, cardColor = 5, categoryColor = 5, fontFamily = 1),
                "Minimal sade" to a.copy(background = false, outline = false, iconBackground = false, radius = 1, opacity = 1, accent = -1, categoryBackground = false, categoryOutline = false, cardOverlay = false, cardOutline = false, cardRadius = 1, categoryRadius = 1, cardColor = -1, categoryColor = -1, fontFamily = 0),
                "Klasik koyu" to ShelfTitleAppearance()
            ).chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    row.forEach { (name, preset) ->
                        FocusBox(Modifier.weight(1f).height(46.dp), RoundedCornerShape(9.dp), onClick = { ShelfTitleAppearancePrefs.set(context, shelfKey, preset) }) {
                            Column(Modifier.fillMaxWidth().padding(5.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Box(Modifier.fillMaxWidth(.8f).height(10.dp).clip(RoundedCornerShape(5.dp))
                                    .background(Brush.horizontalGradient(listOf(swatches[(preset.accent.coerceAtLeast(0))], swatches[(preset.cardColor.coerceAtLeast(0))]))))
                                Text(name, color = Color.White, fontSize = 8.sp)
                            }
                        }
                    }
                }
            }
            }
            if(shelfGroup==1){
            OutlinedTextField(
                value = a.titleOverride,
                onValueChange = { ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(titleOverride = it.take(28))) },
                singleLine = true,
                label = { Text("Raf başlığını yeniden adlandır") }
            )
            FocusBox(Modifier.fillMaxWidth().size(36.dp), RoundedCornerShape(8.dp),
                selected = a.background, onClick = {
                    ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(background = !a.background))
                }) { Text(if (a.background) "Başlık zemini: AÇIK" else "Başlık zemini: KAPALI", color = Color.White) }
            FocusBox(Modifier.fillMaxWidth().size(36.dp), RoundedCornerShape(8.dp),
                selected = a.outline, onClick = {
                    ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(outline = !a.outline))
                }) { Text(if (a.outline) "Dış çerçeve: AÇIK" else "Dış çerçeve: KAPALI", color = Color.White) }
            FocusBox(Modifier.fillMaxWidth().size(36.dp), RoundedCornerShape(8.dp),
                selected = a.iconBackground, onClick = {
                    ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(iconBackground = !a.iconBackground))
                }) { Text(if (a.iconBackground) "İkon arka planı: AÇIK" else "İkon arka planı: KAPALI", color = Color.White) }
            Text("Köşe yuvarlaklığı: ${radii[a.radius]} dp", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FocusBox(Modifier.weight(1f).size(32.dp), RoundedCornerShape(7.dp), onClick = {
                    ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(radius = (a.radius - 1).coerceAtLeast(0)))
                }) { Text("−", color = Color.White) }
                FocusBox(Modifier.weight(1f).size(32.dp), RoundedCornerShape(7.dp), onClick = {
                    ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(radius = (a.radius + 1).coerceAtMost(4)))
                }) { Text("+", color = Color.White) }
            }
            Text("Zemin opaklığı: ${opacities[a.opacity]}%", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FocusBox(Modifier.weight(1f).size(32.dp), RoundedCornerShape(7.dp), onClick = {
                    ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(opacity = (a.opacity - 1).coerceAtLeast(0)))
                }) { Text("−", color = Color.White) }
                FocusBox(Modifier.weight(1f).size(32.dp), RoundedCornerShape(7.dp), onClick = {
                    ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(opacity = (a.opacity + 1).coerceAtMost(4)))
                }) { Text("+", color = Color.White) }
            }
            }
            if(shelfGroup==2){
            val dimensions = listOf(0.75f, 0.88f, 1f, 1.14f, 1.28f)
            @Composable fun adjustRow(label: String, value: Int, update: (Int) -> Unit) {
                val labels = listOf("Çok küçük • %75", "Küçük • %88", "Normal • %100", "Büyük • %114", "Çok büyük • %128")
                Text("$label: ${labels[value.coerceIn(0, 4)]}", color = Color(0xFFB8C7D9))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FocusBox(Modifier.weight(1f).size(30.dp), RoundedCornerShape(7.dp), onClick = { update((value - 1).coerceAtLeast(0)) }) { Text("−", color = Color.White) }
                    FocusBox(Modifier.weight(1f).size(30.dp), RoundedCornerShape(7.dp), onClick = { update((value + 1).coerceAtMost(4)) }) { Text("+", color = Color.White) }
                }
            }
            adjustRow("Raf genişliği", a.railWidth) { ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(railWidth = it)) }
            adjustRow("Kart genişliği", a.cardWidth) { ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(cardWidth = it)) }
            adjustRow("Kart yüksekliği", a.cardHeight) { ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(cardHeight = it)) }
            adjustRow("Kategori şeridi yüksekliği", a.categoryHeight) { ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(categoryHeight = it)) }
            adjustRow("Başlık yazı boyutu", a.titleSize) { ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(titleSize = it)) }
            adjustRow("Raf ikonu boyutu", a.iconSize) { ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(iconSize = it)) }
            adjustRow("Kategori yazı boyutu", a.categoryTextSize) { ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(categoryTextSize = it)) }
            adjustRow("Kart başlık yazı boyutu", a.cardTextSize) { ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(cardTextSize = it)) }
            adjustRow("Kartlar arası boşluk", a.cardGap) { ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(cardGap = it)) }
            Text("YAZI TİPİ", color = Color(0xFF75D8FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text("Seçili: ${listOf("Varsayılan", "Sans", "Serif", "Mono", "El yazısı")[a.fontFamily]}", color = Color(0xFFB8C7D9), fontSize = 9.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("Varsayılan", "Sans", "Serif", "Mono", "El yazısı").forEachIndexed { index, name ->
                    FocusBox(Modifier.weight(1f).height(34.dp), RoundedCornerShape(7.dp), selected = a.fontFamily == index, onClick = {
                        ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(fontFamily = index))
                    }) { Text(name, color = Color.White, fontSize = 7.sp, fontFamily = listOf(FontFamily.Default, FontFamily.SansSerif, FontFamily.Serif, FontFamily.Monospace, FontFamily.Cursive)[index]) }
                }
            }
            
            }
            if(shelfGroup==3){
            @Composable fun radiusRow(label: String, value: Int, labels: List<String>, update: (Int) -> Unit) {
                Text("$label: ${labels[value.coerceIn(0, labels.lastIndex)]}", color = Color(0xFFB8C7D9), fontSize = 10.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FocusBox(Modifier.weight(1f).height(32.dp), RoundedCornerShape(7.dp), onClick = { update((value - 1).coerceAtLeast(0)) }) { Text("−", color = Color.White) }
                    FocusBox(Modifier.weight(1f).height(32.dp), RoundedCornerShape(7.dp), onClick = { update((value + 1).coerceAtMost(labels.lastIndex)) }) { Text("+", color = Color.White) }
                }
            }
            radiusRow("Kart köşe biçimi", a.cardRadius, listOf("Dikdörtgen • 0 dp", "Hafif • 4 dp", "Yumuşak • 7 dp", "Yuvarlak • 12 dp", "Belirgin • 18 dp")) { ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(cardRadius = it)) }
            radiusRow("Kategori köşe biçimi", a.categoryRadius, listOf("Dikdörtgen • 0 dp", "Hafif • 4 dp", "Yumuşak • 8 dp", "Yuvarlak • 12 dp", "Belirgin • 18 dp")) { ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(categoryRadius = it)) }
            FocusBox(Modifier.fillMaxWidth().size(34.dp), RoundedCornerShape(8.dp), selected = a.categoryBackground, onClick = {
                ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(categoryBackground = !a.categoryBackground))
            }) { Text(if (a.categoryBackground) "Kategori arka planı: AÇIK" else "Kategori arka planı: KAPALI", color = Color.White) }
            FocusBox(Modifier.fillMaxWidth().size(34.dp), RoundedCornerShape(8.dp), selected = a.categoryOutline, onClick = {
                ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(categoryOutline = !a.categoryOutline))
            }) { Text(if (a.categoryOutline) "Kategori çerçevesi: AÇIK" else "Kategori çerçevesi: KAPALI", color = Color.White) }
            FocusBox(Modifier.fillMaxWidth().size(34.dp), RoundedCornerShape(8.dp), selected = a.cardOverlay, onClick = {
                ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(cardOverlay = !a.cardOverlay))
            }) { Text(if (a.cardOverlay) "Kart görsel karartması: AÇIK" else "Kart görsel karartması: KAPALI", color = Color.White) }
            FocusBox(Modifier.fillMaxWidth().size(34.dp), RoundedCornerShape(8.dp), selected = a.cardOutline, onClick = {
                ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(cardOutline = !a.cardOutline))
            }) { Text(if (a.cardOutline) "Kart çerçevesi: AÇIK" else "Kart çerçevesi: KAPALI", color = Color.White) }
            FocusBox(Modifier.fillMaxWidth().size(34.dp), RoundedCornerShape(8.dp), selected = a.showCategoryDots, onClick = {
                ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(showCategoryDots = !a.showCategoryDots))
            }) { Text(if (a.showCategoryDots) "Kategori renk işaretleri: AÇIK" else "Kategori renk işaretleri: KAPALI", color = Color.White) }
            }
            if(shelfGroup==4){
            Text("Raf ikonu rengi", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                swatches.forEachIndexed { index, color ->
                    FocusBox(Modifier.weight(1f).size(24.dp), CircleShape, selected = a.iconColor == index, onClick = {
                        ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(iconColor = index))
                    }) { Box(Modifier.fillMaxSize().padding(3.dp).clip(CircleShape).background(color).border(1.dp,Color.White.copy(alpha=.6f),CircleShape)) }
                }
            }
                        Text("Raf başlık ikonu", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("Otomatik", "Film", "TV", "Dizi", "Yıldız", "Oynat", "Video", "Radyo").forEachIndexed { index, name ->
                    FocusBox(Modifier.weight(1f).size(30.dp), RoundedCornerShape(7.dp), selected = a.titleIcon == index - 1, onClick = {
                        ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(titleIcon = index - 1))
                    }) { Text(name, color = Color.White, fontSize = 8.sp) }
                }
            }
            Text("Kategori yazı rengi", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                swatches.forEachIndexed { index, color ->
                    FocusBox(Modifier.weight(1f).size(24.dp), CircleShape, selected = a.categoryTextColor == index, onClick = {
                        ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(categoryTextColor = index))
                    }) { Box(Modifier.fillMaxSize().padding(3.dp).clip(CircleShape).background(color).border(1.dp,Color.White.copy(alpha=.6f),CircleShape)) }
                }
            }
            Text("Kart başlık yazı rengi", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                swatches.forEachIndexed { index, color ->
                    FocusBox(Modifier.weight(1f).size(24.dp), CircleShape, selected = a.cardTextColor == index, onClick = {
                        ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(cardTextColor = index))
                    }) { Box(Modifier.fillMaxSize().padding(3.dp).clip(CircleShape).background(color).border(1.dp,Color.White.copy(alpha=.6f),CircleShape)) }
                }
            }
            Text("Kart arka plan / vurgu rengi", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                FocusBox(Modifier.weight(1f).size(24.dp), CircleShape, selected = a.cardColor == -1, onClick = {
                    ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(cardColor = -1))
                }) { Text("O", color = Color.White, fontSize = 9.sp) }
                swatches.forEachIndexed { index, color ->
                    FocusBox(Modifier.weight(1f).size(24.dp), CircleShape, selected = a.cardColor == index, onClick = {
                        ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(cardColor = index))
                    }) { Box(Modifier.fillMaxSize().padding(3.dp).clip(CircleShape).background(color).border(1.dp,Color.White.copy(alpha=.6f),CircleShape)) }
                }
            }
                        Text("Kategori şeridi rengi", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                FocusBox(Modifier.weight(1f).size(25.dp), CircleShape, selected = a.categoryColor == -1, onClick = {
                    ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(categoryColor = -1))
                }) { Text("O", color = Color.White, fontSize = 9.sp) }
                swatches.forEachIndexed { index, color ->
                    FocusBox(Modifier.weight(1f).size(25.dp), CircleShape, selected = a.categoryColor == index, onClick = {
                        ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(categoryColor = index))
                    }) { Box(Modifier.fillMaxSize().padding(3.dp).clip(CircleShape).background(color).border(1.dp,Color.White.copy(alpha=.6f),CircleShape)) }
                }
            }
            Text("Başlık yazı rengi", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                swatches.forEachIndexed { index, color ->
                    FocusBox(Modifier.weight(1f).size(26.dp), CircleShape, selected = a.titleTextColor == index, onClick = {
                        ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(titleTextColor = index))
                    }) { Box(Modifier.fillMaxSize().padding(3.dp).clip(CircleShape).background(color).border(1.dp,Color.White.copy(alpha=.6f),CircleShape)) }
                }
            }
            Text("Raf vurgu rengi", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                FocusBox(Modifier.weight(1f).size(26.dp), CircleShape, selected = a.accent == -1, onClick = {
                    ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(accent = -1))
                }) { Text("O", color = Color.White) }
                swatches.forEachIndexed { index, color ->
                    FocusBox(Modifier.weight(1f).size(26.dp), CircleShape, selected = a.accent == index, onClick = {
                        ShelfTitleAppearancePrefs.set(context, shelfKey, a.copy(accent = index))
                    }) { Box(Modifier.fillMaxSize().padding(3.dp).clip(CircleShape).background(color).border(1.dp,Color.White.copy(alpha=.6f),CircleShape)) }
                }
            }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FocusBox(Modifier.weight(1f).size(34.dp), RoundedCornerShape(8.dp), onClick = {
                    ShelfTitleAppearancePrefs.reset(context, shelfKey)
                }) { Text("Sıfırla", color = Color(0xFFB8C7D9)) }
                FocusBox(Modifier.weight(1f).size(34.dp), RoundedCornerShape(8.dp), onClick = onDismiss) {
                    Text("Tamam", color = Color.White)
                }
            }
        }
    }
}


object ShelfCategoryLabelPrefs {
    private const val FILE = "hayalos_shelf_category_labels"
    private fun key(shelf: String, original: String) = "${shelf}_${original.hashCode()}"
    fun get(context: Context, shelf: String, original: String): String =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(key(shelf, original), null)
            ?.takeIf { it.isNotBlank() } ?: original
    fun set(context: Context, shelf: String, original: String, value: String) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putString(key(shelf, original), value.trim()).apply()
    }
    fun reset(context: Context, shelf: String, original: String) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().remove(key(shelf, original)).apply()
    }
}

@Composable
fun ShelfCategoryRenameDialog(
    shelfKey: String,
    originalName: String,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    HayalDialogFocusGuard("shelf_cat_rename_${shelfKey}_${originalName}")
    var value by remember(originalName) {
        mutableStateOf(ShelfCategoryLabelPrefs.get(context, shelfKey, originalName))
    }
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth(.94f).widthIn(max = 400.dp)
            .clip(RoundedCornerShape(16.dp)).background(Color(0xF0141D2C))
            .border(1.dp, Color(0x6675CFFF), RoundedCornerShape(16.dp))
            .padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("KATEGORİ ADINI DÜZENLE", color = Color.White)
            OutlinedTextField(value = value, onValueChange = { value = it.take(32) },
                singleLine = true, label = { Text("Yeni kategori adı") })
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                FocusBox(Modifier.weight(1f).size(36.dp), RoundedCornerShape(8.dp), onClick = {
                    ShelfCategoryLabelPrefs.reset(context, shelfKey, originalName)
                    onDismiss()
                }) { Text("Varsayılana dön", color = Color(0xFFB8C7D9)) }
                FocusBox(Modifier.weight(1f).size(36.dp), RoundedCornerShape(8.dp), onClick = {
                    if (value.isNotBlank()) ShelfCategoryLabelPrefs.set(context, shelfKey, originalName, value)
                    onDismiss()
                }) { Text("Kaydet", color = Color.White) }
            }
        }
    }
}
