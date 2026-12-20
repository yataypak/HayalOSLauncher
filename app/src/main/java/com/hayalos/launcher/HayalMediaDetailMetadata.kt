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
internal data class DetailProvider(val name:String,val access:String,val logo:String="",val url:String="",val regionVerified:Boolean=false)
internal data class DetailMetadata(
    val imdb:String="",val poster:String="",val backdrop:String="",val description:String="",
    val year:String="",val runtime:String="",val rating:String="",val genres:List<String> = emptyList(),
    val cast:List<DetailActor> = emptyList(),val trailer:String="",val episodes:List<DetailEpisode> = emptyList(),
    val attribution:String="",val trailerLanguage:String="",val synopsisLanguage:String="",val originalTitle:String="",val turkishTitle:String="",val providers:List<DetailProvider> = emptyList(),val providerLink:String="",val collectionName:String="",val collectionFilms:List<String> = emptyList()
)
internal object HayalMediaDetailMetadata {
    private val cache=ConcurrentHashMap<String,Pair<Long,DetailMetadata>>()
    private val imdbPattern=Regex("tt[0-9]{5,12}")
    fun imdbId(value:String)=imdbPattern.find(value)?.value.orEmpty()
    fun normalized(value:String):String=java.text.Normalizer.normalize(value.lowercase(Locale.ROOT).replace('ı','i'),java.text.Normalizer.Form.NFD).replace(Regex("\\p{M}+"),"").replace(Regex("[^a-z0-9]+")," ").trim()
    internal fun cleanLookupTitle(value:String):String = value.trim()
        .replace(Regex("""(?i)^(?:S\s*\d+\s*[:.\- ]*\s*[BE]\s*\d+|\d+\.\s*sezon\s*\d+\.\s*bölüm)\s*[:.\- ]*"""), "")
        .replace(Regex("""(?i)\s+(?:izle|watch)\s*(?=\(|$)"""), " ")
        .trim()
    private fun aliases(value:String):Set<String>{
        val stripped=cleanLookupTitle(value).replace(Regex("\\s*\\((?:19|20)\\d{2}\\)\\s*$"),"")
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
        require(url.protocol=="https"&&url.host in setOf("v3-cinemeta.strem.io","api.themoviedb.org","api.tvmaze.com","query.wikidata.org","tr.wikipedia.org","en.wikipedia.org","www.wikidata.org","watchhub.strem.io"))
        val connection=url.openConnection() as HttpURLConnection
        connection.connectTimeout=7000;connection.readTimeout=10000;connection.instanceFollowRedirects=false
        connection.setRequestProperty("Accept","application/json")
        connection.setRequestProperty("User-Agent","HayalOSLauncher/1.0 (https://github.com/yataypak/HayalOSLauncher)")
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
    private fun claims(entity:JSONObject?,property:String)=entity?.optJSONObject("claims")?.optJSONArray(property).objects().mapNotNull{it.optJSONObject("mainsnak")?.optJSONObject("datavalue")?.opt("value")}
    private fun entityLabel(entity:JSONObject,language:String)=entity.optJSONObject("labels")?.optJSONObject(language)?.field("value").orEmpty()
    private fun entityBatch(ids:List<String>,props:String):List<JSONObject>{
        if(ids.isEmpty())return emptyList()
        val obj=json("https://www.wikidata.org/w/api.php?action=wbgetentities&format=json&ids="+Uri.encode(ids.joinToString("|"))+"&props="+Uri.encode(props)+"&languages=tr%7Cen&sitefilter=trwiki%7Cenwiki").optJSONObject("entities")?:return emptyList()
        return ids.mapNotNull{obj.optJSONObject(it)}
    }
    /** Keyless, exact IMDb -> film -> P161 actor identity -> P18 image, independent of the public SPARQL server. */
    suspend fun fillActorImages(imdb:String,cast:List<DetailActor>):List<DetailActor> = withContext(Dispatchers.IO){
        if(!imdb.matches(imdbPattern)||cast.isNotEmpty()&&cast.all{it.image.isNotBlank()})return@withContext cast
        runCatching{
            val search=json("https://www.wikidata.org/w/api.php?action=query&list=search&srnamespace=0&srlimit=5&format=json&srsearch="+Uri.encode("haswbstatement:P345="+imdb)).optJSONObject("query")?.optJSONArray("search").objects()
            val filmIds=search.map{it.field("title")}.filter{it.matches(Regex("Q[0-9]+"))}
            val film=entityBatch(filmIds,"claims").filter{imdb in claims(it,"P345")}.singleOrNull()?:return@runCatching cast
            val actorIds=claims(film,"P161").mapNotNull{(it as? JSONObject)?.field("id")?.takeIf{q->q.matches(Regex("Q[0-9]+"))}}.distinct().take(50)
            val actors=actorIds.chunked(25).flatMap{entityBatch(it,"claims|labels|aliases|sitelinks")}
            val found=actors.mapNotNull{actor->
                val en=entityLabel(actor,"en");val tr=entityLabel(actor,"tr")
                val name=en.ifBlank{tr};if(name.isBlank())return@mapNotNull null
                val aliases=listOf(en,tr)+listOf("en","tr").flatMap{lang->actor.optJSONObject("aliases")?.optJSONArray(lang).objects().map{it.field("value")}}
                val filename=claims(actor,"P18").filterIsInstance<String>().firstOrNull().orEmpty()
                val img=if(filename.isNotBlank())"https://commons.wikimedia.org/wiki/Special:FilePath/"+Uri.encode(filename)+"?width=220" else ""
                Triple(aliases,DetailActor(name,image=img),actor)
            }
            // If P18 is absent, only consult an article linked to that exact Wikidata actor.
            val images=found.map{(names,a,entity)->
                if(a.image.isNotBlank())names to a else{
                    val page=entity.optJSONObject("sitelinks")?.optJSONObject("enwiki")?.field("title").orEmpty()
                    val image=if(page.isBlank())"" else runCatching{
                        val result=json("https://en.wikipedia.org/w/api.php?action=query&prop=pageimages%7Cpageprops&piprop=thumbnail&pithumbsize=220&pilicense=free&format=json&formatversion=2&titles="+Uri.encode(page)).optJSONObject("query")?.optJSONArray("pages").objects().singleOrNull()
                        if(result?.optJSONObject("pageprops")?.field("wikibase_item")==entity.field("id"))picture(result?.optJSONObject("thumbnail")?.field("source").orEmpty())else ""
                    }.getOrDefault("")
                    names to a.copy(image=image)
                }
            }
            if(cast.isEmpty())images.map{it.second} else cast.map{a->
                if(a.image.isNotBlank())a else images.filter{(names,_)->names.any{normalized(it)==normalized(a.name)}}.singleOrNull()?.second?.let{a.copy(image=it.image)}?:a
            }
        }.getOrDefault(cast)
    }
    /** Official Stremio WatchHub provider links. The API does not attest Türkiye or season availability. */
    suspend fun watchHub(kind:String,imdb:String):List<DetailProvider> = withContext(Dispatchers.IO){
        if(!imdb.matches(imdbPattern)||kind !in setOf("movie","series"))return@withContext emptyList()
        runCatching{
            val id=if(kind=="series")imdb+":1:1" else imdb
            json("https://watchhub.strem.io/stream/"+kind+"/"+id+".json").optJSONArray("streams").objects().mapNotNull{row->
                val name=row.field("name");val link=row.field("externalUrl")
                val u=runCatching{Uri.parse(link)}.getOrNull()
                val host=u?.host.orEmpty().lowercase(Locale.ROOT)
                val approved=listOf("netflix.com","primevideo.com","amazon.com","amazon.com.tr","disneyplus.com","apple.com","max.com","hbomax.com","hulu.com","mubi.com","youtube.com","play.google.com","exxen.com","tabii.com","blutv.com","gain.tv","tvplus.com.tr","puhutv.com","rakuten.tv")
                if(name.isBlank()||u?.scheme!="https"||approved.none{host==it||host.endsWith("."+it)})null
                else DetailProvider(name,when(row.field("title").lowercase(Locale.ROOT)){"subscription"->"Abonelik";"rent"->"Kiralama";"buy"->"Satın alma";"free"->"Ücretsiz";else->"Yayın sayfası"},url=link)
            }.distinctBy{it.name+"|"+it.access}
        }.getOrDefault(emptyList())
    }
    fun token(ctx:Context)=ctx.getSharedPreferences("hayal_detail_metadata",Context.MODE_PRIVATE).getString("tmdb_read_token","").orEmpty()
    fun saveToken(ctx:Context,value:String){ctx.getSharedPreferences("hayal_detail_metadata",Context.MODE_PRIVATE).edit().putString("tmdb_read_token",value.trim()).apply();cache.clear()}
    suspend fun load(kind:String,title:String,year:String,knownId:String,token:String):DetailMetadata?=withContext(Dispatchers.IO){
        if(kind !in setOf("movie","series"))return@withContext null
        val key=listOf(kind,title,year,knownId,token.hashCode().toString()).joinToString("|")
        cache[key]?.takeIf{System.currentTimeMillis()-it.first<6*3600000L}?.let{return@withContext it.second}
        var id=imdbId(knownId)
        if(id.isBlank()){
            val queries=(Regex("\\(([^()]+)\\)").findAll(title).map{it.groupValues[1]}.toList()+cleanLookupTitle(title)+title).distinct().take(4)
            for(query in queries){
                val results=runCatching{json("https://v3-cinemeta.strem.io/catalog/"+kind+"/top/search="+Uri.encode(query)+".json").optJSONArray("metas").objects()}.getOrDefault(emptyList())
                val matches=results.filter{sameTitle(title,it.field("name"))&&compatibleYear(year,it.field("releaseInfo").ifBlank{it.field("year")})}.map{imdbId(it.field("id"))}.filter{it.isNotBlank()}.distinct()
                if(matches.size==1){id=matches.first();break}
            }
        }
        if(id.isBlank()&&token.isNotBlank()){
            val type=if(kind=="series")"tv" else "movie"
            val matches=runCatching{json("https://api.themoviedb.org/3/search/"+type+"?language=tr-TR&query="+Uri.encode(cleanLookupTitle(title)),token).optJSONArray("results").objects().filter{
                (sameTitle(title,it.field("title").ifBlank{it.field("name")})||sameTitle(title,it.field("original_title").ifBlank{it.field("original_name")}))&&compatibleYear(year,it.field("release_date").ifBlank{it.field("first_air_date")})
            }}.getOrDefault(emptyList())
            if(matches.size==1){id=runCatching{imdbId(json("https://api.themoviedb.org/3/"+type+"/"+matches.first().optInt("id")+"/external_ids",token).field("imdb_id"))}.getOrDefault("")}
        }
        if(id.isBlank()){
            // Turkish Wikipedia title lookup, accepted only when Wikidata confirms the title/year and IMDb identity.
            id=runCatching{
                val pages=json("https://tr.wikipedia.org/w/api.php?action=query&generator=search&gsrsearch="+Uri.encode(title)+"&gsrlimit=5&prop=pageprops&format=json&formatversion=2").optJSONObject("query")?.optJSONArray("pages").objects()
                val ids=pages.mapNotNull{page->
                    if(!sameTitle(title,page.field("title").substringBefore(" (")))return@mapNotNull null
                    val q=page.optJSONObject("pageprops")?.field("wikibase_item").orEmpty()
                    if(!q.matches(Regex("Q[0-9]+")))return@mapNotNull null
                    val entity=json("https://www.wikidata.org/wiki/Special:EntityData/"+q+".json").optJSONObject("entities")?.optJSONObject(q)?:return@mapNotNull null
                    val claims=entity.optJSONObject("claims")
                    val date=claims?.optJSONArray("P577").objects().firstOrNull()?.optJSONObject("mainsnak")?.optJSONObject("datavalue")?.optJSONObject("value")?.field("time").orEmpty()
                    if(!compatibleYear(year,date))return@mapNotNull null
                    claims?.optJSONArray("P345").objects().mapNotNull{it.optJSONObject("mainsnak")?.optJSONObject("datavalue")?.field("value")?.let(::imdbId)?.takeIf{it.isNotBlank()}}.singleOrNull()
                }.distinct()
                ids.singleOrNull().orEmpty()
            }.getOrDefault("")
        }
        if(id.isBlank())return@withContext null
        val meta=runCatching{json("https://v3-cinemeta.strem.io/meta/"+kind+"/"+id+".json").getJSONObject("meta")}.getOrNull()
        val trailer=meta?.optJSONArray("trailers").objects().firstNotNullOfOrNull{it.field("source").takeIf{s->s.matches(Regex("[A-Za-z0-9_-]{11}"))}}.orEmpty()
        val episodes=meta?.optJSONArray("videos").objects().mapNotNull{v->
            val season=v.optInt("season",-1);val number=v.optInt("episode",-1)
            if(season<0||number<1)null else DetailEpisode(season,number,v.field("title").ifBlank{v.field("name")},picture(v.field("thumbnail")),v.field("overview"))
        }.sortedWith(compareBy({it.season},{it.number})).distinctBy{it.season to it.number}
        var result=DetailMetadata(id,picture(meta?.field("poster").orEmpty()),picture(meta?.field("background").orEmpty()),meta?.field("description").orEmpty(),meta?.field("releaseInfo").orEmpty(),meta?.field("runtime").orEmpty(),meta?.field("imdbRating").orEmpty(),meta?.optJSONArray("genres").strings(),meta?.optJSONArray("cast").strings().map{DetailActor(it)},trailer,episodes,if(meta!=null)"Cinemeta / IMDb" else "",originalTitle=meta?.field("name").orEmpty(),synopsisLanguage=if(meta?.field("description").orEmpty().isNotBlank())"en" else "")
        if(token.isNotBlank()){
            val enriched=runCatching{
                val type=if(kind=="series")"tv" else "movie"
                val found=json("https://api.themoviedb.org/3/find/"+id+"?external_source=imdb_id&language=tr-TR",token).optJSONArray(type+"_results").objects().singleOrNull()?:error("Eşleşme yok")
                val tmdbId=found.optInt("id");require(tmdbId>0)
                val detail=json("https://api.themoviedb.org/3/"+type+"/"+tmdbId+"?language=tr-TR&append_to_response=credits,videos&include_video_language=tr,en,null",token)
                val actors=detail.optJSONObject("credits")?.optJSONArray("cast").objects().map{DetailActor(it.field("name"),it.field("character"),tmdbPicture(it.field("profile_path"),"w185"))}.filter{it.name.isNotBlank()}.take(50)
                val trailerRow=detail.optJSONObject("videos")?.optJSONArray("results").objects().filter{v->v.field("site")=="YouTube"&&v.field("type")=="Trailer"&&v.field("key").matches(Regex("[A-Za-z0-9_-]{11}"))}.sortedWith(compareByDescending<JSONObject>{it.field("iso_639_1")=="tr"}.thenByDescending{it.optBoolean("official")}).firstOrNull()
                val tmdbTrailer=trailerRow?.field("key").orEmpty()
                val availability=runCatching{json("https://api.themoviedb.org/3/"+type+"/"+tmdbId+"/watch/providers",token).optJSONObject("results")?.optJSONObject("TR")}.getOrNull()
                val providers=listOf("flatrate" to "Abonelik","free" to "Ücretsiz","ads" to "Reklamlı","rent" to "Kiralama","buy" to "Satın alma").flatMap{(key,label)->
                    availability?.optJSONArray(key).objects().map{DetailProvider(it.field("provider_name"),label,tmdbPicture(it.field("logo_path"),"w92"),regionVerified=true)}.filter{it.name.isNotBlank()}
                }.distinctBy{it.name+"|"+it.access}
                val collectionId=detail.optJSONObject("belongs_to_collection")?.optInt("id",0)?:0
                val collection=if(kind=="movie"&&collectionId>0)runCatching{json("https://api.themoviedb.org/3/collection/"+collectionId+"?language=tr-TR",token)}.getOrNull() else null
                result.copy(
                    collectionName=collection?.field("name").orEmpty(),
                    collectionFilms=collection?.optJSONArray("parts").objects().sortedBy{it.field("release_date")}.map{it.field("title").ifBlank{it.field("original_title")}}.filter{it.isNotBlank()},
                    providers=providers,providerLink=availability?.field("link").orEmpty().takeIf{it.startsWith("https://www.themoviedb.org/")}.orEmpty(),
                    poster=tmdbPicture(detail.field("poster_path"),"w500").ifBlank{result.poster},
                    backdrop=tmdbPicture(detail.field("backdrop_path"),"w1280").ifBlank{result.backdrop},
                    description=detail.field("overview").ifBlank{result.description},
                    genres=detail.optJSONArray("genres").objects().map{it.field("name")}.filter{it.isNotBlank()}.ifEmpty{result.genres},
                    cast=actors.ifEmpty{result.cast},trailer=tmdbTrailer.ifBlank{result.trailer},trailerLanguage=trailerRow?.field("iso_639_1").orEmpty(),
                    synopsisLanguage=if(detail.field("overview").isNotBlank())"tr" else result.synopsisLanguage,
                    turkishTitle=detail.field("title").ifBlank{detail.field("name")},originalTitle=detail.field("original_title").ifBlank{detail.field("original_name")}.ifBlank{result.originalTitle},
                    attribution=if(meta!=null)"Cinemeta / IMDb • TMDB" else "TMDB"
                )
            }.getOrNull()
            if(enriched!=null)result=enriched
        }
        if(kind=="series"&&(result.cast.isEmpty()||result.cast.any{it.image.isBlank()})){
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
        // IMDb-bound Wikidata entries provide open actor images and a Turkish article, without a TMDB key.
        if(result.synopsisLanguage!="tr"||result.cast.isEmpty()||result.cast.any{it.image.isBlank()}){
            val wikidata=runCatching{
                val sparql="SELECT ?film ?article ?actorLabel ?image WHERE { ?film wdt:P345 \""+id+"\" . OPTIONAL { ?article schema:about ?film ; schema:isPartOf <https://tr.wikipedia.org/> . } OPTIONAL { ?film wdt:P161 ?actor . OPTIONAL { ?actor wdt:P18 ?image . } } SERVICE wikibase:label { bd:serviceParam wikibase:language \"tr,en\" . } } LIMIT 80"
                json("https://query.wikidata.org/sparql?format=json&query="+Uri.encode(sparql)).optJSONObject("results")?.optJSONArray("bindings").objects()
            }.getOrDefault(emptyList())
            fun binding(row:JSONObject,key:String)=row.optJSONObject(key)?.field("value").orEmpty()
            val images=wikidata.mapNotNull{row->val name=binding(row,"actorLabel");val image=binding(row,"image").replaceFirst("http://commons.wikimedia.org/","https://commons.wikimedia.org/");if(name.isBlank()||name.matches(Regex("Q[0-9]+"))||!image.startsWith("https://commons.wikimedia.org/"))null else DetailActor(name,image=image+"?width=185")}.distinctBy{normalized(it.name)}
            val actors=if(result.cast.isEmpty())images else result.cast.map{actor->if(actor.image.isNotBlank())actor else images.firstOrNull{normalized(it.name)==normalized(actor.name)}?.let{actor.copy(image=it.image)}?:actor}
            val article=wikidata.map{binding(it,"article")}.firstOrNull{it.startsWith("https://tr.wikipedia.org/wiki/")}.orEmpty()
            val extract=if(article.isNotBlank()&&result.synopsisLanguage!="tr")runCatching{
                val page=Uri.decode(article.substringAfter("/wiki/")).replace('_',' ')
                json("https://tr.wikipedia.org/w/api.php?action=query&prop=extracts&exintro=1&explaintext=1&format=json&formatversion=2&titles="+Uri.encode(page)).optJSONObject("query")?.optJSONArray("pages").objects().firstOrNull()?.field("extract").orEmpty().take(1800)
            }.getOrDefault("") else ""
            if(images.isNotEmpty()||extract.isNotBlank())result=result.copy(cast=actors,description=extract.ifBlank{result.description},synopsisLanguage=if(extract.isNotBlank())"tr" else result.synopsisLanguage,attribution=listOf(result.attribution,if(images.isNotEmpty())"Wikidata / Wikimedia Commons" else "",if(extract.isNotBlank())"Türkçe Vikipedi (CC BY-SA)" else "").filter{it.isNotBlank()}.joinToString(" • "))
        }
        if(result.attribution.isBlank())return@withContext null
        if(cache.size>100)cache.clear()
        cache[key]=System.currentTimeMillis() to result
        result
    }
}
