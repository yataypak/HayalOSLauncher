package com.hayalos.launcher

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.runtime.*
import kotlinx.coroutines.*
import kotlin.math.*
import kotlin.random.Random

/** Generated PCM ambience: no microphone, no download, no copyrighted audio recordings. */
@Composable
internal fun UniverseSoundEffect(scene:Int,enabled:Boolean,volume:Float){
    var player by remember{mutableStateOf<AudioTrack?>(null)}
    LaunchedEffect(scene,enabled){
        if(!enabled)return@LaunchedEffect
        var track:AudioTrack?=null
        try{
            val samples=withContext(Dispatchers.Default){universeAmbientPcm(scene)}
            val created=AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setAudioFormat(AudioFormat.Builder().setSampleRate(22050).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(samples.size*2).build()
            track=created
            if(created.state!=AudioTrack.STATE_INITIALIZED)return@LaunchedEffect
            if(created.write(samples,0,samples.size)!=samples.size)return@LaunchedEffect
            if(created.setLoopPoints(0,samples.size,-1)!=AudioTrack.SUCCESS)return@LaunchedEffect
            created.setVolume(volume.coerceIn(0f,1f));player=created;created.play()
            awaitCancellation()
        }catch(c:CancellationException){throw c}catch(_:Exception){/* Unsupported audio output must not interrupt the visuals. */}
        finally{player=null;track?.let{runCatching{it.stop()};runCatching{it.release()}}}
    }
    LaunchedEffect(volume,player){runCatching{player?.setVolume(volume.coerceIn(0f,1f))}}
}
internal fun universeAmbientPcm(scene:Int,rate:Int=22050):ShortArray{
    val n=rate*6;val random=Random(1907+scene);var low=0.0;var lower=0.0;var crack=0.0
    return ShortArray(n){i->
        val t=i.toDouble()/rate;val noise=random.nextDouble(-1.0,1.0);low=.92*low+.08*noise;lower=.995*lower+.005*noise
        if(random.nextDouble()<.0007)crack=random.nextDouble(.15,.8)
        crack*=.985
        val signal=when(scene){
            0->lower*2.2+noise*crack*.50
            1->low*.45+sin(t*2*PI*95)*.018+sin(t*2*PI*140)*.012
            2->noise*.10+low*.7
            3->sin(t*2*PI*55)*.036+sin(t*2*PI*82.5)*.023+lower*.2
            4->low*.21+lower*.25
            5->lower*.45+sin(t*2*PI*110)*.012
            6->sin(t*2*PI*65)*.026+sin(t*2*PI*97.5)*.018+lower*.3
            else->(low*.5+lower*.9)*(.45+.4*sin(t*2*PI/6))
        }
        val fade=min(1.0,min(i.toDouble(),(n-1-i).toDouble())/(rate*.12))
        (signal.coerceIn(-.8,.8)*fade*28000).toInt().toShort()
    }
}
