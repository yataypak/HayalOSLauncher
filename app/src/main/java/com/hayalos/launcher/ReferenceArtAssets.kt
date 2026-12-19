package com.hayalos.launcher

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

// Atlas contains only cropped decorative fragments from the two user-supplied reference images.
// All content, navigation, text and application icons continue to be independently rendered.
@Composable
private fun rememberReferenceAtlas(): ImageBitmap {
    val context = LocalContext.current
    return remember(context) { BitmapFactory.decodeResource(context.resources, R.drawable.art_reference_atlas).asImageBitmap() }
}
private fun DrawScope.referenceFragment(atlas: ImageBitmap, sx: Int, sy: Int, sw: Int, sh: Int, x: Float, y: Float, w: Float, h: Float, opacity: Float = 1f) {
    if (w < 1f || h < 1f) return
    drawImage(atlas, srcOffset = IntOffset(sx,sy), srcSize = IntSize(sw,sh),
        dstOffset = IntOffset(x.roundToInt(),y.roundToInt()), dstSize = IntSize(w.roundToInt(),h.roundToInt()), alpha = opacity)
}

@Composable
internal fun ReferenceArtBackdrop(theme: AppTheme, modifier: Modifier = Modifier) {
    val atlas = rememberReferenceAtlas()
    Canvas(modifier.fillMaxSize()) {
        val w=size.width; val h=size.height
        if(theme.isParchmentTheme()) {
            drawRect(Color(0xFFF0DEB8))
            // Native reference paper, rather than procedural circle noise.
            referenceFragment(atlas,0,0,96,24,0f,0f,w,h)
            referenceFragment(atlas,0,24,128,28,w*.12f,h*.14f,w*.48f,h*.24f,.82f)
            drawRect(Brush.horizontalGradient(listOf(Color(0xFFB88C50).copy(alpha=.16f),Color.Transparent,Color.Transparent,Color(0xFFB88C50).copy(alpha=.18f))))
            for (right in listOf(false,true)) for (bottom in listOf(false,true)) {
                referenceFragment(atlas,160,0,24,24,if(right) w-w*.034f else 0f,if(bottom) h-h*.075f else 0f,w*.034f,h*.075f,.65f)
            }
        } else {
            drawRect(Color(0xFFF8F5EF))
            referenceFragment(atlas,128,0,30,64,0f,h*.69f,w*.079f,h*.31f,.94f)
            referenceFragment(atlas,0,64,224,80,w*.47f,0f,w*.53f,h*.49f,.93f)
            drawRect(Brush.verticalGradient(0f to Color.Transparent,.38f to Color.Transparent,.52f to Color(0xFFF8F5EF)),topLeft=Offset(w*.45f,0f),size=Size(w*.55f,h*.52f))
        }
    }
}

@Composable
internal fun ReferenceArtHero(theme: AppTheme, hasPoster: Boolean, modifier: Modifier = Modifier) {
    val atlas=rememberReferenceAtlas()
    Canvas(modifier.fillMaxSize()) {
        val w=size.width; val h=size.height
        if(theme.isParchmentTheme()) {
            if(!hasPoster) referenceFragment(atlas,224,64,96,80,w*.57f,0f,w*.43f,h)
            referenceFragment(atlas,0,24,128,28,0f,h*.64f,w*.42f,h*.36f,.80f)
            drawRect(Brush.horizontalGradient(0f to Color(0xFFF4E4C3),.25f to Color(0xFFF4E4C3).copy(alpha=.92f),.53f to Color.Transparent))
        } else {
            if(!hasPoster) referenceFragment(atlas,0,64,224,80,w*.39f,0f,w*.61f,h)
            else referenceFragment(atlas,0,64,224,80,w*.43f,0f,w*.57f,h,.19f)
            drawRect(Brush.horizontalGradient(0f to Color(0xFFF8F5EF),.31f to Color(0xFFF8F5EF),.57f to Color.Transparent))
            drawRect(Brush.verticalGradient(0f to Color.Transparent,.80f to Color.Transparent,1f to Color(0xFFF8F5EF)))
        }
    }
}

@Composable
internal fun ReferenceArtUnderline(theme: AppTheme, modifier: Modifier = Modifier) {
    val atlas=rememberReferenceAtlas()
    Canvas(modifier) {
        if(theme.isParchmentTheme()) referenceFragment(atlas,0,24,128,28,0f,0f,size.width,size.height,.9f)
        else referenceFragment(atlas,160,24,64,10,0f,0f,size.width,size.height)
    }
}

@Composable
internal fun ReferenceArtNavIcon(theme: AppTheme, index: Int, modifier: Modifier = Modifier, active: Boolean = false) {
    val context = LocalContext.current
    val atlas = remember(context) { BitmapFactory.decodeResource(context.resources, R.drawable.art_reference_nav).asImageBitmap() }
    Canvas(modifier) {
        if(index !in 0..5) return@Canvas
        referenceFragment(atlas,index*32,if(theme.isParchmentTheme()) 0 else 32,32,32,0f,0f,size.width,size.height,if(theme.isParchmentTheme() && !active) .86f else 1f)
    }
}
