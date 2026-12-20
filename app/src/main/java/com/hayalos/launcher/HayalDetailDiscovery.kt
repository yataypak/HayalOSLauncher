package com.hayalos.launcher

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.net.HttpURLConnection
import java.util.concurrent.ConcurrentHashMap

internal data class DetailYouTube(val id:String,val title:String,val channel:String,val language:String,val fullMovie:Boolean)
internal object HayalDetailDiscovery {
    private val translated=ConcurrentHashMap<String,String>()
    private val videos=ConcurrentHashMap<String,Pair<Long,List<DetailYouTube>>>()
    private fun prefs(ctx:Context)=ctx.getSharedPreferences("hayal_detail_discovery",Context.MODE_PRIVATE)
    fun apiKey(ctx:Context)=prefs(ctx).getString("youtube_key","").orEmpty()
    fun trustedChannels(ctx:Context)=prefs(ctx).getString("youtube_channels","").orEmpty()
    fun save(ctx:Context,key:String,channels:String){
        prefs(ctx).edit().putString("youtube_key",key.trim()).putString("youtube_channels",channels.trim()).apply();videos.clear()
    }
    private fun request(endpoint:String,params:Map<String,String>,key:String):JSONObject{
        val address="https://www.googleapis.com/youtube/v3/"+endpoint+"?"+(params+("key" to key)).entries.joinToString("&"){Uri.encode(it.key)+"="+Uri.encode(it.value)}
        val connection=URL(address).openConnection() as HttpURLConnection
        connection.connectTimeout=7000;connection.readTimeout=10000;connection.instanceFollowRedirects=false
        try{
            require(connection.responseCode==200)
            val body=connection.inputStream.bufferedReader().use{it.readText()}
            require(body.length<=2_000_000);return JSONObject(body)
        }finally{connection.disconnect()}
    }
    private fun rows(json:JSONObject):List<JSONObject>{
        val a=json.optJSONArray("items")?:return emptyList()
        return (0 until a.length()).mapNotNull{a.optJSONObject(it)}
    }
    private fun matchTitle(title:String,videoTitle:String):Boolean{
        val t=HayalMediaDetailMetadata.normalized(videoTitle)
        val aliases=(listOf(title,title.substringBefore("("))+Regex("\\(([^()]+)\\)").findAll(title).map{it.groupValues[1]}).map{HayalMediaDetailMetadata.normalized(it)}.filter{it.length>=3}
        return aliases.any{" $t ".contains(" $it ")}
    }
    suspend fun youtube(ctx:Context,title:String,originalTitle:String,year:String,kind:String):List<DetailYouTube> = withContext(Dispatchers.IO){
        val key=apiKey(ctx);if(key.isBlank())return@withContext emptyList()
        val channels=trustedChannels(ctx).split(Regex("[,\\s]+")).filter{it.matches(Regex("UC[A-Za-z0-9_-]{22}"))}.toSet()
        val cacheKey=listOf(title,originalTitle,year,kind,channels.sorted().joinToString(",")).joinToString("|")
        videos[cacheKey]?.takeIf{System.currentTimeMillis()-it.first<6*3600000L}?.let{return@withContext it.second}
        val common=mapOf("part" to "snippet","type" to "video","maxResults" to "12","videoEmbeddable" to "true","videoSyndicated" to "true","regionCode" to "TR")
        val terms=listOf(title,originalTitle).filter{it.isNotBlank()}.distinct()
        val aliases=terms.joinToString(" ")
        val results=mutableListOf<DetailYouTube>()
        fun search(term:String,lang:String,full:Boolean,channel:String=""){
            val items=rows(request("search",common+mapOf("q" to term,"relevanceLanguage" to lang,"videoDuration" to if(full)"long" else "short")+(if(channel.isNotBlank())mapOf("channelId" to channel)else emptyMap()),key))
            val ids=items.mapNotNull{it.optJSONObject("id")?.optString("videoId")?.takeIf{v->v.matches(Regex("[A-Za-z0-9_-]{11}"))}}
            if(ids.isEmpty())return
            val checked=rows(request("videos",mapOf("part" to "snippet,status,contentDetails","id" to ids.joinToString(",")),key))
            for(v in checked){
                val snippet=v.optJSONObject("snippet")?:continue
                val status=v.optJSONObject("status")?:continue
                if(!status.optBoolean("embeddable")||status.optString("privacyStatus")!="public")continue
                val name=snippet.optString("title")
                if(!terms.any{matchTitle(it,name)})continue
                val normalized=HayalMediaDetailMetadata.normalized(name)
                val trailer=normalized.contains("fragman")||normalized.contains("trailer")||normalized.contains("teaser")
                val channelId=snippet.optString("channelId")
                val duration=runCatching{java.time.Duration.parse(v.optJSONObject("contentDetails")?.optString("duration").orEmpty()).seconds}.getOrDefault(0L)
                if(full){
                    if(channelId !in channels||trailer||duration<2700||!(normalized.contains("full movie")||normalized.contains("tam film")||normalized.contains("tek parca")))continue
                    if(listOf("ozet","review","recap","reaction","inceleme").any{normalized.contains(it)})continue
                }else if(!trailer||duration !in 15L..600L)continue
                val language=snippet.optString("defaultAudioLanguage").ifBlank{if(normalized.contains("turkce")||normalized.contains("fragman"))"tr" else ""}
                results+=DetailYouTube(v.optString("id"),name,snippet.optString("channelTitle"),language,full)
            }
        }
        runCatching{search(title+" "+year+" Türkçe fragman","tr",false)}
        if(results.none{it.language.startsWith("tr")})runCatching{search(originalTitle.ifBlank{title}+" "+year+" official trailer","en",false)}
        if(kind=="movie")channels.take(4).forEach{channel->runCatching{search(title+" "+year+" full movie tam film","tr",true,channel)}}
        val out=results.distinctBy{it.id}.sortedByDescending{it.language.startsWith("tr")}
        if(videos.size>50)videos.clear()
        videos[cacheKey]=System.currentTimeMillis() to out
        out
    }
    suspend fun turkishSynopsis(text:String,language:String):String=withContext(Dispatchers.IO){
        if(text.isBlank()||language=="tr")return@withContext text
        if(language!="en")return@withContext ""
        translated[text]?.let{return@withContext it}
        val translator=com.google.mlkit.nl.translate.Translation.getClient(com.google.mlkit.nl.translate.TranslatorOptions.Builder().setSourceLanguage("en").setTargetLanguage("tr").build())
        try{
            com.google.android.gms.tasks.Tasks.await(translator.downloadModelIfNeeded(),30,java.util.concurrent.TimeUnit.SECONDS)
            val value=com.google.android.gms.tasks.Tasks.await(translator.translate(text.take(4000)),20,java.util.concurrent.TimeUnit.SECONDS)
            if(translated.size>100)translated.clear()
            translated[text]=value;value
        }catch(e:Exception){""}finally{translator.close()}
    }
    // One-shot verified public YouTube link. No direct video extraction or DRM bypass.
    @Volatile private var pending:Pair<String,String>?=null
    fun requestPlayback(id:String,title:String){require(id.matches(Regex("[A-Za-z0-9_-]{11}")));pending=("https://www.youtube.com/watch?v="+id) to title}
    @Synchronized fun consumePlayback():Pair<String,String>?=pending.also{pending=null}
}
