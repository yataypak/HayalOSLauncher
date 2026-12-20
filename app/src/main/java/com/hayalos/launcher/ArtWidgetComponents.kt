package com.hayalos.launcher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

/** Real widget-specific artwork, drawn independently of the old Mosaic icon set. */
@Composable
internal fun ArtWeatherGlyph(theme: AppTheme, code: Int, modifier: Modifier = Modifier, windy: Boolean = false) {
    val gold = theme.isParchmentTheme()
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val unit = size.minDimension
        val sunny = code == 0 || code == 1
        val rain = code in setOf(51,53,55,56,57,61,63,65,66,67,80,81,82,95,96,99)
        val snow = code in setOf(71,73,75,77,85,86)
        val sun = if(gold) Color(0xFFC79439) else Color(0xFFD2A052)
        val shade = if(gold) Color(0xFFAA895D) else Color(0xFF739AA9)
        val ink = homeInk(theme)
        if(sunny || code == 2) {
            val c = Offset(w * if(sunny) .50f else .37f,h*.42f)
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE5A2),sun, sun.copy(alpha=.7f)),c,unit*.22f),unit*.22f,c)
            for(i in 0..7) {
                val a=i*Math.PI/4
                val d=Offset(cos(a).toFloat(),sin(a).toFloat())
                drawLine(sun,c+d*(unit*.28f),c+d*(unit*.37f),unit*.036f,StrokeCap.Round)
            }
        }
        if(!sunny) {
            val cloud=Path().apply {
                moveTo(w*.15f,h*.65f); cubicTo(w*.08f,h*.45f,w*.30f,h*.35f,w*.39f,h*.46f)
                cubicTo(w*.39f,h*.17f,w*.73f,h*.19f,w*.76f,h*.44f)
                cubicTo(w*.98f,h*.43f,w*.99f,h*.72f,w*.80f,h*.72f)
                lineTo(w*.29f,h*.72f); quadraticTo(w*.17f,h*.72f,w*.15f,h*.65f); close()
            }
            drawPath(cloud,Brush.verticalGradient(listOf(if(gold) Color(0xFFFFF3D6) else Color(0xFFF5F5EF),shade.copy(alpha=.80f))))
            drawPath(cloud,shade,style=Stroke(unit*.024f))
        }
        if(rain) for(i in 0..3) {
            val x=w*(.30f+i*.14f)
            drawLine(if(gold) ink.copy(alpha=.7f) else Color(0xFF367B93),Offset(x,h*.78f),Offset(x-w*.045f,h*.94f),unit*.032f,StrokeCap.Round)
        }
        if(snow) for(i in 0..3) drawCircle(shade,unit*.035f,Offset(w*(.30f+i*.13f),h*.86f))
        if(windy || code in setOf(45,48)) drawLine(shade,Offset(w*.13f,h*.90f),Offset(w*.87f,h*.90f),unit*.025f,StrokeCap.Round)
    }
}

@Composable
internal fun ArtPrayerGlyph(theme: AppTheme, modifier: Modifier = Modifier) {
    val gold=theme.isParchmentTheme()
    Canvas(modifier) {
        val w=size.width; val h=size.height
        val u=size.minDimension
        val ink=if(gold) Color(0xFF80501D) else Color(0xFF174A68)
        if(gold) {
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF1C8),Color(0xFFE2B973),Color(0xFFB07B34))),u*.48f,center)
            drawCircle(Color(0xFF9E6929),u*.44f,center,style=Stroke(u*.027f))
        } else {
            drawCircle(Brush.radialGradient(listOf(Color(0xFF7BAEBA).copy(alpha=.48f),Color.Transparent)),u*.49f,center)
        }
        val mosque=Path().apply {
            moveTo(w*.29f,h*.76f); lineTo(w*.29f,h*.54f)
            quadraticTo(w*.29f,h*.39f,w*.50f,h*.28f); quadraticTo(w*.71f,h*.39f,w*.71f,h*.54f)
            lineTo(w*.71f,h*.76f); close()
        }
        if(gold) drawPath(mosque,ink) else drawPath(mosque,ink,style=Stroke(u*.045f))
        for(x in listOf(.19f,.81f)) {
            drawLine(ink,Offset(w*x,h*.76f),Offset(w*x,h*.30f),u*.045f,StrokeCap.Round)
            drawLine(ink,Offset(w*(x-.055f),h*.39f),Offset(w*(x+.055f),h*.39f),u*.032f)
            drawCircle(ink,u*.027f,Offset(w*x,h*.27f))
        }
        drawLine(ink,Offset(w*.14f,h*.77f),Offset(w*.86f,h*.77f),u*.038f,StrokeCap.Round)
        drawCircle(ink,u*.077f,Offset(w*.50f,h*.19f),style=Stroke(u*.022f))
    }
}

/** Surface geometry is different for each theme; caller keeps the existing real actions. */
internal fun Modifier.artUtilitySurface(theme: AppTheme, focused: Boolean = false, framed: Boolean = true): Modifier {
    val shape=RoundedCornerShape(if(theme.isParchmentTheme()) 8.dp else 14.dp)
    return clip(shape).then(
        if(theme.isParchmentTheme()) Modifier.background(hayalSurfaceBrush(theme,focused)).border(.7.dp,hayalOutline(theme,focused),shape).artFrame(theme,focused)
        else if(focused || framed) Modifier.background(if(focused) Color(0xFFDCE8E9) else Color(0xFFFAF7F1).copy(alpha=.78f)).border(if(focused) 1.dp else .5.dp,hayalOutline(theme,focused),shape)
        else Modifier
    )
}

@Composable
internal fun ArtClockFace(theme: AppTheme, time: String, date: String?, large: Boolean, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
        Text(time,color=homeInk(theme),fontFamily=artTitleFont(theme),fontWeight=FontWeight.Normal,fontSize=if(large) 30.sp else 19.sp,lineHeight=if(large) 32.sp else 20.sp,maxLines=1,softWrap=false)
        if(!date.isNullOrBlank()) Text(date,color=homeMuted(theme),fontSize=if(large) 10.sp else 7.sp,maxLines=1,softWrap=false)
        if(large) ReferenceArtUnderline(theme,Modifier.width(74.dp).height(6.dp))
    }
}
