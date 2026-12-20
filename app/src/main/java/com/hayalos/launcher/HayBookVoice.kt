package com.hayalos.launcher

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import java.text.Normalizer
import java.util.Locale

internal fun normalizeHayVoice(text:String):String =
    Normalizer.normalize(text.lowercase(Locale("tr","TR")).replace('ı','i'),Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"),"").replace(Regex("[^a-z0-9 ]")," ").replace(Regex("\\s+")," ").trim()

internal fun hayExamChoice(raw:String,options:List<String>):Int?{
    val text=normalizeHayVoice(raw)
    val aliases=listOf(setOf("a"),setOf("b","be"),setOf("c","ce"),setOf("d","de"),setOf("e"))
    for(i in 0 until minOf(options.size,aliases.size)){
        if(aliases[i].any{letter->text=="sik "+letter||text=="sikki "+letter||text==letter+" sikki"||text=="cevap "+letter+" sikki"||text=="sik "+letter+" cevabi"})return i
    }
    return null
}
internal fun hayExamNext(raw:String)=normalizeHayVoice(raw)=="sonraki soru"

internal class HayVoiceState {
    var enabled by mutableStateOf(false)
    var status by mutableStateOf("Mikrofon kapalı")
    var heard by mutableStateOf("")
    var listening by mutableStateOf(false)
    internal var retry by mutableIntStateOf(0)
    internal var failures=0
    internal var retryDelay=350L
    internal var permissionRequested=false
}

/** Only listens in the foreground after explicit user opt-in. Each utterance is a separate session. */
@Composable internal fun rememberHayVoice(
    allowed:Boolean,paused:Boolean,strictExam:Boolean=false,onCommand:(List<String>)->Boolean
):Pair<HayVoiceState,()->Unit>{
    val ctx=LocalContext.current
    val lifecycle=LocalLifecycleOwner.current.lifecycle
    val state=remember{HayVoiceState()}
    var foreground by remember{mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))}
    val callback by rememberUpdatedState(onCommand)
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted->
        state.permissionRequested=false
        state.enabled=granted
        state.status=if(granted)"Mikrofon hazırlanıyor" else "Mikrofon izni verilmedi"
        if(granted){state.failures=0;state.retry++}
    }
    DisposableEffect(lifecycle){
        val observer=LifecycleEventObserver{_,_->foreground=lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)}
        lifecycle.addObserver(observer);onDispose{lifecycle.removeObserver(observer)}
    }
    val canListen=state.enabled&&allowed&&foreground&&!paused
    LaunchedEffect(state.enabled,allowed,foreground,paused){
        if(state.enabled&&!canListen)state.status=if(paused)"Sesli okuma / medya bitince dinler" else "Mikrofon beklemede"
    }
    var recognizer by remember{mutableStateOf<SpeechRecognizer?>(null)}
    LaunchedEffect(canListen,state.retry){
        if(!canListen)return@LaunchedEffect
        if(ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
            state.enabled=false;state.status="Mikrofon izni gerekli";return@LaunchedEffect
        }
        if(!SpeechRecognizer.isRecognitionAvailable(ctx)){
            state.enabled=false;state.status="Cihazda konuşma tanıma hizmeti yok";return@LaunchedEffect
        }
        delay(state.retryDelay)
        if(!state.enabled)return@LaunchedEffect
        val engine=runCatching{SpeechRecognizer.createSpeechRecognizer(ctx)}.getOrElse{
            state.enabled=false;state.status="Ses tanıma başlatılamadı";return@LaunchedEffect
        }
        recognizer=engine
        var finished=false
        fun complete(wait:Long){
            if(finished)return
            finished=true;state.listening=false;state.retryDelay=wait
            if(state.enabled)state.retry++
        }
        engine.setRecognitionListener(object:RecognitionListener{
            override fun onReadyForSpeech(params:Bundle?){if(!finished){state.listening=true;state.status="Dinliyorum"}}
            override fun onBeginningOfSpeech(){if(!finished&&!strictExam)state.status="Komut alınıyor"}
            override fun onRmsChanged(rmsdB:Float){}
            override fun onBufferReceived(buffer:ByteArray?){}
            override fun onEndOfSpeech(){if(!finished){state.listening=false;if(!strictExam)state.status="Komut işleniyor"}}
            override fun onError(error:Int){
                if(finished)return
                state.listening=false
                if(error==SpeechRecognizer.ERROR_NO_MATCH||error==SpeechRecognizer.ERROR_SPEECH_TIMEOUT){
                    state.status="Dinlemeye hazır";state.failures=0;complete(600)
                }else{
                    state.failures++
                    state.status=when(error){
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS->"Mikrofon izni gerekli"
                        SpeechRecognizer.ERROR_NETWORK,SpeechRecognizer.ERROR_NETWORK_TIMEOUT->"Ses tanıma ağ bağlantısını kontrol et"
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY->"Mikrofon meşgul"
                        else->"Ses tanıma hatası ("+error+")"
                    }
                    if(error==SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS||state.failures>=4){state.enabled=false;finished=true}
                    else complete(1800L*state.failures)
                }
            }
            override fun onResults(results:Bundle?){
                if(finished)return
                val choices=results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                val accepted=callback(if(strictExam)choices.take(1) else choices)
                state.heard=if(accepted)choices.firstOrNull().orEmpty() else ""
                state.failures=0
                state.status=if(accepted)"Komut alındı" else if(strictExam)"Dinliyorum • Şık A–E / Sonraki soru" else "Komut anlaşılmadı"
                complete(450)
            }
            override fun onPartialResults(partialResults:Bundle?){}
            override fun onEvent(eventType:Int,params:Bundle?){}
        })
        try{
            engine.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply{
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE,"tr-TR")
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,if(strictExam)1 else 5)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,false)
            })
            state.status="Mikrofon hazırlanıyor"
            kotlinx.coroutines.awaitCancellation()
        }catch(c:kotlinx.coroutines.CancellationException){throw c}
        catch(e:Exception){state.status="Ses tanıma hizmeti başlatılamadı";state.enabled=false}
        finally{finished=true;state.listening=false;runCatching{engine.cancel()};runCatching{engine.destroy()};if(recognizer===engine)recognizer=null}
    }
    val toggle:()->Unit={
        if(state.enabled){state.enabled=false;state.status="Mikrofon kapalı";state.heard=""}
        else if(!state.permissionRequested){
            state.failures=0;state.retryDelay=200
            if(ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED){state.enabled=true;state.retry++}
            else{state.permissionRequested=true;permission.launch(Manifest.permission.RECORD_AUDIO)}
        }
    }
    return state to toggle
}
