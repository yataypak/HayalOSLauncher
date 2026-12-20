package com.hayalos.launcher

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.json.JSONArray
import java.net.URL
import java.net.HttpURLConnection
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

internal data class DetailActor(val name:String,val role:String="",val image:String="")
internal data class DetailEpisode(val season:Int,val number:Int,val title:String,val image:String="",val description:String="")
internal data class DetailMetadata(
    val imdb:String="",val poster:String="",val backdrop:String="",val description:String="",
    val year:String="",val runtime:String="",val rating:String="",val genres:List<String> = emptyList(),
    val cast:List<DetailActor> = emptyList(),val trailer:String="",val episodes:List<DetailEpisode> = emptyList(),
    val attribution:String=""
)
internal object HayalMediaDetailMetadata {
    private val cache=ConcurrentHashMap<String,Pair<Long,DetailMetadata>>()
    private val imdbPattern=Regex("tt[0-9]{5,12}")
    fun imdbId(value:String)=imdbPattern.find(value)?.value.orEmpty()
    fun normalized(value:String):String=java.text.Normalizer.normalize(value.lowercase(Locale.ROOT).replace('ı','i'),java.text.Normalizer.Form.NFD).replace(Regex("\\p{M}+"),"").replace(Regex("[^a-z0-9]+")," ").trim()
    private fun aliases(value:String):Set<String>{
        val stripped=value.replace(Regex("\\s*\\((?:19|20)\\d{2}\\)\\s*$"),"")
        return (listOf(stripped, stripped.substringBeforeLast('(',stripped))+Regex("\\(([^()]+)\\)").findAll(stripped).map{it.groupValues[1]}).map{normalized(it)}.filter{it.length>2}.toSet()
    }
    fun sameTitle(a:String,b:String)=aliases(a).intersect(aliases(b)).isNotEmpty()
    fun compatibleYear(a:String,b:String):Boolean{
        val x=Regex("(?:19|20)\\d{2}").find(a)?.value
        val y=Regex("(?:19|20)\\d{2}").find(b)?.value
        return x==null||y==null||x==y
    }
    private fun json(address:String,token:String=""):JSONObject{
        val url=URL(address)
        require(url.protocol=="https"&&url.host in setOf("v3-cinemeta.strem.io","api.themoviedb.org","api.tvmaze.com"))
        val connection=url.openConnection() as HttpURLConnection
        connection.connectTimeout=7000;connection.readTimeout=10000;connection.instanceFollowRedirects=false
        connection.setRequestProperty("Accept","application/json")
        if(token.isNotBlank()&&url.host=="api.themoviedb.org")connection.setRequestProperty("Authorization","Bearer "+token)
        try{
            require(connection.responseCode==200){"Metadata HTTP "+connection.responseCode}
            val data=connection.inputStream.use{input->
                val out=java.io.ByteArrayOutputStream()
                val buf=ByteArray(16384)
                while(true){val n=input.read(buf);if(n<0)break;require(out.size()+n<=8_000_000);out.write(buf,0,n)}
                out.toString("UTF-8")
            }
            return JSONObject(data)
        }finally{connection.disconnect()}
    }
    private fun JSONObject.field(key:String)=optString(key).takeUnless{it=="null"}.orEmpty()
    private fun JSONArray?.strings():List<String> = if(this==null)emptyList() else (0 until length()).mapNotNull{optString(it).takeIf{s->s.isNotBlank()&&s!="null"}}
    private fun JSONArray?.objects():List<JSONObject> = if(this==null)emptyList() else (0 until length()).mapNotNull{optJSONObject(it)}
    private fun picture(value:String)=value.takeIf{it.startsWith("https://")}.orEmpty()
    private fun tmdbPicture(value:String,size:String)=if(value.startsWith("/"))"https://image.tmdb.org/t/p/"+size+value else ""
    fun token(ctx:Context)=ctx.getSharedPreferences("hayal_detail_metadata",Context.MODE_PRIVATE).getString("tmdb_read_token","").orEmpty()
    fun saveToken(ctx:Context,value:String){ctx.getSharedPreferences("hayal_detail_metadata",Context.MODE_PRIVATE).edit().putString("tmdb_read_token",value.trim()).apply();cache.clear()}
    suspend fun load(kind:String,title:String,year:String,knownId:String,token:String):DetailMetadata?=withContext(Dispatchers.IO){
        if(kind !in setOf("movie","series"))return@withContext null
        val key=listOf(kind,title,year,knownId,token.hashCode().toString()).joinToString("|")
        cache[key]?.takeIf{System.currentTimeMillis()-it.first<6*3600000L}?.let{return@withContext it.second}
        var id=imdbId(knownId)
        if(id.isBlank()){
            val queries=(Regex("\\(([^()]+)\\)").findAll(title).map{it.groupValues[1]}.toList()+title).distinct().take(3)
            for(query in queries){
                val results=runCatching{json("https://v3-cinemeta.strem.io/catalog/"+kind+"/top/search="+Uri.encode(query)+".json").optJSONArray("metas").objects()}.getOrDefault(emptyList())
                val matches=results.filter{sameTitle(title,it.field("name"))&&compatibleYear(year,it.field("releaseInfo").ifBlank{it.field("year")})}.map{imdbId(it.field("id"))}.filter{it.isNotBlank()}.distinct()
                if(matches.size==1){id=matches.first();break}
            }
        }
        if(id.isBlank())return@withContext null
        val meta=runCatching{json("https://v3-cinemeta.strem.io/meta/"+kind+"/"+id+".json").getJSONObject("meta")}.getOrNull()
        val trailer=meta?.optJSONArray("trailers").objects().firstNotNullOfOrNull{it.field("source").takeIf{s->s.matches(Regex("[A-Za-z0-9_-]{11}"))}}.orEmpty()
        val episodes=meta?.optJSONArray("videos").objects().mapNotNull{v->
            val season=v.optInt("season",-1);val number=v.optInt("episode",-1)
            if(season<0||number<1)null else DetailEpisode(season,number,v.field("title").ifBlank{v.field("name")},picture(v.field("thumbnail")),v.field("overview"))
        }.sortedWith(compareBy({it.season},{it.number})).distinctBy{it.season to it.number}
        var result=DetailMetadata(id,picture(meta?.field("poster").orEmpty()),picture(meta?.field("background").orEmpty()),meta?.field("description").orEmpty(),meta?.field("releaseInfo").orEmpty(),meta?.field("runtime").orEmpty(),meta?.field("imdbRating").orEmpty(),meta?.optJSONArray("genres").strings(),meta?.optJSONArray("cast").strings().map{DetailActor(it)},trailer,episodes,if(meta!=null)"Cinemeta / IMDb" else "")
        if(token.isNotBlank()){
            val enriched=runCatching{
                val type=if(kind=="series")"tv" else "movie"
                val found=json("https://api.themoviedb.org/3/find/"+id+"?external_source=imdb_id&language=tr-TR",token).optJSONArray(type+"_results").objects().singleOrNull()?:error("Eşleşme yok")
                val tmdbId=found.optInt("id");require(tmdbId>0)
                val detail=json("https://api.themoviedb.org/3/"+type+"/"+tmdbId+"?language=tr-TR&append_to_response=credits,videos",token)
                val actors=detail.optJSONObject("credits")?.optJSONArray("cast").objects().map{DetailActor(it.field("name"),it.field("character"),tmdbPicture(it.field("profile_path"),"w185"))}.filter{it.name.isNotBlank()}.take(50)
                val tmdbTrailer=detail.optJSONObject("videos")?.optJSONArray("results").objects().firstNotNullOfOrNull{v->v.field("key").takeIf{v.field("site")=="YouTube"&&v.field("type")=="Trailer"&&it.matches(Regex("[A-Za-z0-9_-]{11}"))}}.orEmpty()
                result.copy(
                    poster=tmdbPicture(detail.field("poster_path"),"w500").ifBlank{result.poster},
                    backdrop=tmdbPicture(detail.field("backdrop_path"),"w1280").ifBlank{result.backdrop},
                    description=detail.field("overview").ifBlank{result.description},
                    genres=detail.optJSONArray("genres").objects().map{it.field("name")}.filter{it.isNotBlank()}.ifEmpty{result.genres},
                    cast=actors.ifEmpty{result.cast},trailer=tmdbTrailer.ifBlank{result.trailer},
                    attribution=if(meta!=null)"Cinemeta / IMDb • TMDB" else "TMDB"
                )
            }.getOrNull()
            if(enriched!=null)result=enriched
        }
        if(kind=="series"&&result.cast.none{it.image.isNotBlank()}){
            val enriched=runCatching{
                val show=json("https://api.tvmaze.com/lookup/shows?imdb="+id)
                require(show.optJSONObject("externals")?.field("imdb")==id)
                val showId=show.optInt("id");require(showId>0)
                val detail=json("https://api.tvmaze.com/shows/"+showId+"?embed=cast")
                val cast=detail.optJSONObject("_embedded")?.optJSONArray("cast").objects().mapNotNull{credit->
                    val person=credit.optJSONObject("person")?:return@mapNotNull null
                    val name=person.field("name");if(name.isBlank())return@mapNotNull null
                    DetailActor(name,credit.optJSONObject("character")?.field("name").orEmpty(),picture(person.optJSONObject("image")?.field("medium").orEmpty()))
                }
                result.copy(poster=result.poster.ifBlank{picture(show.optJSONObject("image")?.field("original").orEmpty())},
                    description=result.description.ifBlank{org.jsoup.Jsoup.parse(show.field("summary")).text()},
                    cast=cast.ifEmpty{result.cast},attribution=listOf(result.attribution,"TVmaze").filter{it.isNotBlank()}.joinToString(" • "))
            }.getOrNull()
            if(enriched!=null)result=enriched
        }
        if(result.attribution.isBlank())return@withContext null
        if(cache.size>100)cache.clear()
        cache[key]=System.currentTimeMillis() to result
        result
    }
}
