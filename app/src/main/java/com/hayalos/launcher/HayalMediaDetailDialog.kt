package com.hayalos.launcher

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable private fun DetailButton(
    label:String,
    icon:ImageVector,
    modifier:Modifier=Modifier,
    selected:Boolean=false,
    primary:Boolean=false,
    focusKey:String="",
    contentId:String="",
    focusIndex:Int=-1,
    action:()->Unit
){
    val theme=LocalTheme.current;val accent=theme.hues.a
    FocusBox(
        modifier.heightIn(min=34.dp),
        RoundedCornerShape(9.dp),
        bareSurface=true,
        scaleOnFocus=false,
        focusKey=focusKey.ifBlank{buildStableFocusKey("detail_btn",label.ifBlank{icon.name})},
        contentId=contentId,
        focusIndex=focusIndex,
        onClick=action
    ){focused->
        Row(Modifier.fillMaxWidth().heightIn(min=34.dp).clip(RoundedCornerShape(9.dp))
            .background(Brush.verticalGradient(listOf(accent.copy(alpha=if(focused).66f else if(primary).45f else .17f),accent.copy(alpha=if(focused).35f else if(primary).23f else .06f))))
            .border(if(focused)2.dp else 1.dp,accent.copy(alpha=if(focused||selected)1f else .4f),RoundedCornerShape(9.dp)).padding(horizontal=8.dp,vertical=6.dp),
            horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically){
            Icon(icon,null,tint=homeInk(theme),modifier=Modifier.size(16.dp))
            if(label.isNotBlank()){Spacer(Modifier.width(5.dp));Text(label,color=homeInk(theme),fontSize=12.sp,fontWeight=FontWeight.SemiBold,maxLines=2,overflow=TextOverflow.Ellipsis)}
        }
    }
}
@Composable private fun DetailTag(label:String,gold:Boolean=false){
    val accent=if(gold)Color(0xFFFFD255) else LocalTheme.current.hues.a
    Text(label,color=if(gold)accent else homeInk(LocalTheme.current),fontSize=11.sp,fontWeight=FontWeight.SemiBold,
        modifier=Modifier.clip(RoundedCornerShape(5.dp)).background(accent.copy(alpha=.12f)).border(1.dp,accent.copy(alpha=.48f),RoundedCornerShape(5.dp)).padding(horizontal=7.dp,vertical=3.dp))
}
@Composable private fun DetailSection(title:String){
    Text(title,color=homeInk(LocalTheme.current),fontSize=14.sp,fontWeight=FontWeight.Bold)
}
@Composable private fun DetailTrackLine(title:String,values:List<String>?,checked:Boolean){
    val theme=LocalTheme.current
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){
        Text(title,color=homeMuted(theme),fontSize=11.sp,modifier=Modifier.width(91.dp))
        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(5.dp)){
            if(values.isNullOrEmpty())Text(if(checked)"Akışta bildirilmedi" else "Oynatma sırasında belirlenir",fontSize=11.sp,color=homeMuted(theme))
            else values.distinct().forEach{DetailTag(detailTurkishLabel(it))}
        }
    }
}
private fun detailTurkishLabel(value:String):String {
    val normalized=value.trim().lowercase(Locale.ROOT)
    return when(normalized){
        "action" -> "Aksiyon"; "adventure" -> "Macera"; "drama" -> "Dram"; "comedy" -> "Komedi"
        "science fiction","sci-fi","sci fi" -> "Bilim Kurgu"; "fantasy" -> "Fantastik"; "thriller" -> "Gerilim"
        "horror" -> "Korku"; "romance" -> "Romantik"; "crime" -> "Suç"; "mystery" -> "Gizem"
        "documentary" -> "Belgesel"; "animation" -> "Animasyon"; "family" -> "Aile"; "history" -> "Tarih"
        "war" -> "Savaş"; "western" -> "Vahşi Batı"; "biography" -> "Biyografi"; "music" -> "Müzik"
        "sport","sports" -> "Spor"; "reality" -> "Gerçek Yaşam"; "talk show" -> "Sohbet Programı"
        "prerelease" -> "Ön gösterim"; "subscription","flatrate" -> "Abonelik"; "rent" -> "Kiralama"; "buy" -> "Satın alma"; "free" -> "Ücretsiz"; "ads" -> "Reklamlı"
        else -> value.replace(Regex("""(?i)\bmin\b"""), "dk")
    }
}

private fun detailSourceKey(m:MosaicMediaEntry)=listOf(m.sourceId,m.sourceItemId.ifBlank{m.id},m.packageName,m.intentUri).joinToString("|")

@Composable internal fun HayalMediaDetailDialog(media:MosaicMediaEntry,onDismiss:()->Unit,onPlay:(MosaicMediaEntry)->Unit){
    val ctx=LocalContext.current;val theme=LocalTheme.current;val accent=theme.hues.a
    val live=media.kind=="live";val isSeries=media.kind=="series"
    val mainFocus=remember(media.id){FocusRequester()}
    val headerFocus=remember(media.id){FocusRequester()}
    val detailFocusSection = "media_detail_${media.sourceId}_${media.id}"
    HayalDialogFocusGuard(detailFocusSection, firstFocusRequester = headerFocus)
    val guideFocus=remember(media.id){FocusRequester()}
    val prefs=remember(ctx){ctx.getSharedPreferences("hayal_media_detail_lists",Context.MODE_PRIVATE)}
    var token by remember{mutableStateOf(HayalMediaDetailMetadata.token(ctx))}
    var tokenDialog by remember{mutableStateOf(false)}
    var tokenInput by remember{mutableStateOf("")}
    var metadata by remember(media.id){mutableStateOf<DetailMetadata?>(null)}
    var lookupDone by remember(media.id){mutableStateOf(false)}
    var extraActors by remember(media.id){mutableStateOf<List<DetailActor>>(emptyList())}
    var extraProviders by remember(media.id){mutableStateOf<List<DetailProvider>>(emptyList())}
    var actorImagesLoading by remember(media.id){mutableStateOf(false)}
    var trailerId by remember(media.id){mutableStateOf("")}
    var trailerLanguage by remember(media.id){mutableStateOf("")}
    var trailerPlaying by remember(media.id){mutableStateOf(false)}
    var trailerError by remember(media.id){mutableStateOf("")}
    var trailerFullscreen by remember(media.id){mutableStateOf(false)}
    var trailerSecond by remember(media.id,trailerId){mutableFloatStateOf(0f)}
    var trailerRunning by remember(media.id,trailerId){mutableStateOf(false)}
    var trailerAttempt by remember(media.id,trailerId){mutableIntStateOf(0)}
    var trailerStarted by remember(media.id,trailerId,trailerAttempt){mutableStateOf(false)}
    val trailerFocus=remember(media.id){FocusRequester()}
    var trailerPlayer by remember(media.id){mutableStateOf<com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer?>(null)}
    var translatedSynopsis by remember(media.id){mutableStateOf("")}
    var discoveredVideos by remember(media.id){mutableStateOf<List<DetailYouTube>>(emptyList())}
    var discoveryRevision by remember{mutableIntStateOf(0)}
    var discoveryLoading by remember(media.id){mutableStateOf(false)}
    var youtubeSettings by remember{mutableStateOf(false)}
    var youtubeKey by remember{mutableStateOf(HayalDetailDiscovery.apiKey(ctx))}
    var youtubeChannels by remember{mutableStateOf(HayalDetailDiscovery.trustedChannels(ctx))}
    var showEpisodes by remember(media.id){mutableStateOf(false)}
    var season by remember(media.id){mutableIntStateOf(1)}
    var showCast by remember(media.id){mutableStateOf(false)}
    var synopsis by remember(media.id){mutableStateOf(false)}
    var sources by remember(media.id){mutableStateOf(listOf(media))}
    var chosen by remember(media.id){mutableStateOf(media)}
    var channel by remember(media.id){mutableStateOf<IptvEntry?>(null)}
    var guide by remember(media.id){mutableStateOf<List<IptvProgram>>(emptyList())}
    var epgLoading by remember(media.id){mutableStateOf(false)}
    var now by remember{mutableLongStateOf(System.currentTimeMillis())}
    var day by remember(media.id){mutableIntStateOf(0)}
    var program by remember(media.id){mutableStateOf<IptvProgram?>(null)}
    var sourceDialog by remember{mutableStateOf(false)}
    var infoDialog by remember{mutableStateOf(false)}
    val listKey=media.kind+"|"+media.id
    var favorite by remember(media.id){mutableStateOf(if(live)IptvVault.isFavorite(IptvVault.favorites(ctx),media.sourceItemId.ifBlank{media.id},media.sourceId) else prefs.getBoolean("fav."+listKey,false))}
    var watchlist by remember(media.id){mutableStateOf(prefs.getBoolean("watch."+listKey,false))}
    fun toggleFavorite(){
        favorite=!favorite
        if(live)IptvVault.toggleFavorite(ctx,media.sourceItemId.ifBlank{media.id},media.sourceId)
        else prefs.edit().putBoolean("fav."+listKey,favorite).apply()
    }
    LaunchedEffect(media.id,token){
        if(!live&&media.kind in setOf("movie","series")){
            lookupDone=false
            metadata=HayalMediaDetailMetadata.load(media.kind,media.title,media.releaseYear,media.imdbId.ifBlank{media.sourceItemId.ifBlank{media.id}},token)
            lookupDone=true
            val preferred=metadata?.trailer.orEmpty()
            val preferredLanguage=metadata?.trailerLanguage.orEmpty()
            if(!trailerPlaying&&(trailerId.isBlank()||(preferred.isNotBlank()&&preferredLanguage=="tr"))){trailerId=preferred;trailerLanguage=preferredLanguage}
            if(trailerId.isBlank()){
                val fallback=withContext(Dispatchers.IO){runCatching{HayalTrailerRepository.findLatestTrailer(ctx,media.title,media.kind)}.getOrNull()}.orEmpty()
                if(trailerId.isBlank())trailerId=fallback
            }
        }
    }
    LaunchedEffect(media.id,metadata?.imdb,metadata?.cast){
        val details=metadata?:return@LaunchedEffect
        actorImagesLoading=true
        try{extraActors=HayalMediaDetailMetadata.fillActorImages(details.imdb,details.cast)}finally{actorImagesLoading=false}
    }
    LaunchedEffect(media.id,metadata?.imdb){
        val imdb=metadata?.imdb.orEmpty().ifBlank{HayalMediaDetailMetadata.imdbId(media.imdbId)}
        extraProviders=HayalMediaDetailMetadata.watchHub(media.kind,imdb)
    }
    LaunchedEffect(media.id,metadata?.description,metadata?.synopsisLanguage){
        translatedSynopsis=""
        val details=metadata?:return@LaunchedEffect
        if(details.synopsisLanguage!="tr"&&details.description.isNotBlank())translatedSynopsis=HayalDetailDiscovery.turkishSynopsis(details.description,details.synopsisLanguage)
    }
    LaunchedEffect(media.id,metadata?.imdb,metadata?.trailer,metadata?.originalTitle,metadata?.turkishTitle,discoveryRevision){
        if(live)return@LaunchedEffect
        discoveryLoading=true
        try{
            val found=HayalDetailDiscovery.youtube(ctx,metadata?.turkishTitle.orEmpty().ifBlank{media.title},metadata?.originalTitle.orEmpty(),metadata?.year.orEmpty().ifBlank{media.releaseYear},media.kind)
            discoveredVideos=found
            val trailer=found.firstOrNull{!it.fullMovie&&it.language.startsWith("tr")}?:found.firstOrNull{!it.fullMovie}
            if(!trailerPlaying&&trailer!=null&&(trailerLanguage!="tr"||trailerId.isBlank())){trailerPlaying=false;trailerId=trailer.id;trailerLanguage=trailer.language}
        }finally{discoveryLoading=false}
    }
    var catalogScanning by remember(media.id){mutableStateOf(false)}
    var catalogScanRevision by remember(media.id){mutableIntStateOf(0)}
    LaunchedEffect(media.id,metadata?.imdb,metadata?.originalTitle,metadata?.turkishTitle,catalogScanRevision){
        val imdb=metadata?.imdb.orEmpty().ifBlank{HayalMediaDetailMetadata.imdbId(media.imdbId)}
        val titles=listOf(media.title,metadata?.originalTitle.orEmpty(),metadata?.turkishTitle.orEmpty()).filter{it.isNotBlank()}
        val year=metadata?.year.orEmpty().ifBlank{media.releaseYear}
        suspend fun scan()=withContext(Dispatchers.IO){
            HayTvHomeIndex.get(ctx).matchDetails(media.kind,titles,year,imdb).map{item->
                media.copy(id=item.id,title=item.title,sourceId=item.sourceId,sourceItemId=item.id,sourceName=item.sourceName,subtitle=item.group,artwork=item.logo,
                    description=item.description,genres=item.genre,rating=item.rating,releaseYear=item.releaseYear,imdbId=item.imdbId,cast=item.cast,
                    packageName="",intentUri="",streamUrl="")
            }
        }
        val initial=if(media.sourceId.isNotBlank()&&media.sourceId!="builtin-stremio-cinemeta"&&media.sourceItemId.isNotBlank())listOf(media)
            else if(media.intentUri.isNotBlank()||media.packageName.isNotBlank())listOf(media.copy(sourceId="",sourceItemId="")) else emptyList()
        fun show(matches:List<MosaicMediaEntry>){
            sources=(initial+matches).distinctBy(::detailSourceKey).ifEmpty{listOf(media)}
            if(sources.none{detailSourceKey(it)==detailSourceKey(chosen)})chosen=sources.first()
        }
        val local=scan();show(local)
        if(!live&&(local.isEmpty()||catalogScanRevision>0)){
            catalogScanning=true
            try{
                kotlinx.coroutines.withTimeoutOrNull(35000L){IptvHomeContentRepository.refreshCatalogsIfStale(ctx)}
                show(scan())
            }finally{catalogScanning=false}
        }
    }
    LaunchedEffect(chosen.sourceId,chosen.sourceItemId,live){
        channel=null;guide=emptyList()
        if(!live||chosen.sourceId.isBlank())return@LaunchedEffect
        epgLoading=true
        try{
            val loaded=withContext(Dispatchers.IO){
                val source=(HAYALOS_BUILTIN_IPTV_SOURCES+IptvVault.load(ctx)).distinctBy{it.id}.firstOrNull{it.id==chosen.sourceId}
                    ?:return@withContext null
                val entry=runCatching{loadHayTvEntries(ctx,source,preferCache=true)}.getOrDefault(emptyList()).firstOrNull{it.id==chosen.sourceItemId}
                val data=runCatching{loadHayTvEpg(source)}.getOrDefault(emptyList())
                entry to data
            }
            channel=loaded?.first;guide=loaded?.second.orEmpty()
        }finally{epgLoading=false}
    }
    LaunchedEffect(live){if(live)while(true){now=System.currentTimeMillis();delay(15000)}}
    LaunchedEffect(media.id){withFrameNanos{};runCatching{headerFocus.requestFocus()}}
    val keys=listOf(channel?.epgId.orEmpty(),channel?.id.orEmpty(),chosen.sourceItemId,chosen.title).filter{it.isNotBlank()}.map{HayalMediaDetailMetadata.normalized(it)}.toSet()
    val matched=guide.filter{HayalMediaDetailMetadata.normalized(it.channelId) in keys&&(it.sourceId.isBlank()||it.sourceId==chosen.sourceId)}.sortedBy{it.startMillis}.distinctBy{it.startMillis to it.title}
    val current=matched.firstOrNull{it.startMillis<=now&&it.endMillis>now}
    val next=matched.firstOrNull{it.startMillis>now}
    val timeFormat=remember{SimpleDateFormat("HH:mm",Locale("tr","TR"))}
    val dateFormat=remember{SimpleDateFormat("dd MMM HH:mm",Locale("tr","TR"))}
    var tracks by remember(chosen.sourceId,chosen.sourceItemId){mutableStateOf(HayTvStreamLanguageCache.read(ctx,chosen.sourceId,chosen.sourceItemId.ifBlank{chosen.id}))}
    var trackChecking by remember(chosen.sourceId,chosen.sourceItemId){mutableStateOf(false)}
    var trackAttempted by remember(chosen.sourceId,chosen.sourceItemId){mutableStateOf(false)}
    var trackRevision by remember(chosen.sourceId,chosen.sourceItemId){mutableIntStateOf(0)}
    LaunchedEffect(chosen.sourceId,chosen.sourceItemId,trackRevision){
        if(!live&&chosen.kind=="movie"&&chosen.sourceId.isNotBlank()&&chosen.sourceId!="builtin-stremio-cinemeta"&&(tracks==null||trackRevision>0)){
            trackChecking=true
            try{
                val found=HayalDetailDiscovery.probeTracks(ctx,chosen.sourceId,chosen.sourceItemId.ifBlank{chosen.id})
                if(found!=null)tracks=found
            }catch(c:kotlinx.coroutines.CancellationException){throw c}catch(_:Exception){}
            finally{trackChecking=false;trackAttempted=true}
        }
    }
    val title=media.title
    val poster=metadata?.poster.orEmpty().ifBlank{media.artwork.ifBlank{chosen.artwork}}
    val actors=extraActors.ifEmpty{metadata?.cast.orEmpty()}.ifEmpty{media.cast.split(',').map{it.trim()}.filter{it.isNotBlank()}.map{DetailActor(it)}}
    val description=translatedSynopsis.ifBlank{metadata?.description.orEmpty().ifBlank{media.description.ifBlank{chosen.description}}}
    fun play(){onDismiss();onPlay(chosen)}
    fun playYouTube(v:DetailYouTube){HayalDetailDiscovery.requestPlayback(v.id,v.title);onDismiss();onPlay(media.copy(sourceId="",sourceItemId="",streamUrl="https://www.youtube.com/watch?v="+v.id,packageName="",intentUri="",sourceName="YouTube"))}
    fun openUrl(url:String){runCatching{ctx.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))}.onFailure{android.widget.Toast.makeText(ctx,"Bağlantı açılamadı",android.widget.Toast.LENGTH_SHORT).show()}}
    fun startTrailer(fullscreen:Boolean=false){
        if(trailerId.isBlank())return
        trailerError="";trailerPlayer=null;trailerAttempt++;trailerStarted=false
        trailerPlaying=true
        if(fullscreen)trailerFullscreen=true
    }
    LaunchedEffect(trailerPlaying,trailerAttempt,trailerFullscreen,trailerId){
        if(trailerPlaying&&trailerError.isBlank()&&!trailerStarted){
            delay(15000L)
            if(!trailerStarted&&trailerError.isBlank())trailerError="Oynatma başlatılamadı; bağlantı veya YouTube gömme iznini kontrol et."
        }
    }
    @Composable fun trailerSurface(modifier:Modifier,fullscreen:Boolean){
        val initialSecond=remember(trailerId,fullscreen){trailerSecond}
        val initialPlay=remember(trailerId,fullscreen,trailerAttempt){true}
        FocusBox(modifier,RoundedCornerShape(9.dp),bareSurface=true,scaleOnFocus=false,onClick={
            if(!trailerPlaying){startTrailer()}
            else if(trailerError.isNotBlank()){startTrailer(fullscreen=true)}
            else if(trailerRunning)trailerPlayer?.pause() else trailerPlayer?.play()
        },onLongClick={if(trailerPlaying){trailerFullscreen=!fullscreen}}){focused->
            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(9.dp)).background(Color.Black).border(if(focused)2.dp else 1.dp,if(focused)accent else Color.Transparent,RoundedCornerShape(9.dp)),contentAlignment=Alignment.Center){
                if(trailerPlaying&&trailerError.isBlank()){
                    key(trailerId,fullscreen,trailerAttempt){YouTubeStreamSurface(videoId=trailerId,autoPlay=initialPlay,onPlayerReady={trailerPlayer=it},onPlayerError={trailerError=it},onTap={},onPlayingChanged={trailerRunning=it;if(it)trailerStarted=true},onCurrentSecond={trailerSecond=it},embeddedTrailer=true,startSecond=initialSecond,onFullscreenRequest={trailerFullscreen=!fullscreen})}
                }else{
                    AsyncImage("https://i.ytimg.com/vi/"+trailerId+"/hqdefault.jpg","Fragman",Modifier.fillMaxSize(),contentScale=ContentScale.Fit)
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha=.30f)),contentAlignment=Alignment.Center){Icon(if(trailerError.isBlank())Icons.Rounded.PlayArrow else Icons.Rounded.Refresh,"Fragmanı oynat",tint=Color.White,modifier=Modifier.size(38.dp))}
                }
            }
        }
    }
    @Composable fun trailerPanel(modifier:Modifier){
        Column(modifier,verticalArrangement=Arrangement.spacedBy(3.dp)){
            DetailSection("Fragman")
            if(trailerId.isNotBlank()){
                if(!trailerFullscreen)trailerSurface(Modifier.fillMaxWidth().aspectRatio(16f/9f).focusRequester(trailerFocus),false)
                else Box(Modifier.fillMaxWidth().aspectRatio(16f/9f).background(Color.Black),contentAlignment=Alignment.Center){Text("Tam ekran",color=Color.White)}
                DetailButton(if(trailerError.isNotBlank())"Tekrar dene" else if(trailerRunning)"Duraklat" else "Fragmanı oynat",Icons.Rounded.SmartDisplay,Modifier.fillMaxWidth()){
                    if(trailerRunning&&trailerError.isBlank())trailerPlayer?.pause()
                    else if(trailerPlaying&&trailerError.isBlank()&&trailerStarted)trailerPlayer?.play()
                    else startTrailer(fullscreen=trailerError.isNotBlank())
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
                    DetailButton("Tam ekran",Icons.Rounded.Fullscreen,Modifier.weight(1f)){startTrailer(fullscreen=true)}
                    DetailButton("YouTube",Icons.Rounded.PlayArrow,Modifier.weight(1f)){openUrl("https://www.youtube.com/watch?v="+trailerId)}
                }
                Text(if(trailerLanguage.startsWith("tr"))"Türkçe" else if(trailerLanguage.isNotBlank())Locale.forLanguageTag(trailerLanguage).getDisplayLanguage(Locale("tr","TR")) else "Dil doğrulanmadı",color=homeMuted(theme),fontSize=10.sp)
                if(trailerError.isNotBlank())Text("Fragman: "+trailerError,color=homeMuted(theme),fontSize=10.sp)
            }else Text(if(lookupDone)"Fragman bulunamadı" else "Fragman aranıyor…",fontSize=11.sp,color=homeMuted(theme))
        }
    }
    @Composable fun sourceCards(){
        DetailSection("İzleme kaynakları ("+sources.size+")")
        if(!live)DetailButton(if(catalogScanning)"Kaynaklar taranıyor…" else "Kaynakları yeniden tara",Icons.Rounded.Refresh,Modifier.width(190.dp),focusKey="detail_rescan"){if(!catalogScanning)catalogScanRevision++}
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).focusGroup(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            sources.forEachIndexed{srcIdx,item->
                val active=detailSourceKey(item)==detailSourceKey(chosen)
                DetailButton(detailTurkishLabel(item.sourceName.ifBlank{item.subtitle.ifBlank{"Kaynak"}}),if(active)Icons.Rounded.CheckCircle else Icons.Rounded.PlayArrow,Modifier.width(156.dp),selected=active,focusKey="detail_source",contentId=detailSourceKey(item),focusIndex=srcIdx){chosen=item}
            }
        }
    }
    @Composable fun actorCards(all:Boolean){
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).focusGroup(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            actors.take(if(all)50 else 12).forEachIndexed{actorIdx,actor->
                FocusBox(Modifier.width(166.dp).height(66.dp),RoundedCornerShape(9.dp),bareSurface=true,scaleOnFocus=false,focusKey="detail_actor",contentId=actor.name,focusIndex=actorIdx,onClick={showCast=true}){focused->
                Row(Modifier.fillMaxSize().clip(RoundedCornerShape(9.dp)).background(accent.copy(alpha=if(focused).25f else .10f)).border(if(focused)2.dp else 1.dp,accent.copy(alpha=if(focused)1f else .25f),RoundedCornerShape(9.dp)).padding(5.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){
                    Box(Modifier.width(43.dp).fillMaxHeight().clip(RoundedCornerShape(6.dp)).background(Color.Black.copy(alpha=.35f)),contentAlignment=Alignment.Center){
                        if(actor.image.isNotBlank())AsyncImage(actor.image,actor.name,Modifier.fillMaxSize(),contentScale=ContentScale.Fit) else Icon(Icons.Rounded.Person,null,tint=homeMuted(theme))
                    }
                    Column(Modifier.weight(1f)){Text(actor.name,color=homeInk(theme),fontSize=12.sp,fontWeight=FontWeight.Bold,maxLines=2,overflow=TextOverflow.Ellipsis);if(actor.role.isNotBlank())Text(actor.role,color=homeMuted(theme),fontSize=10.sp,maxLines=2,overflow=TextOverflow.Ellipsis)}
                }
                }
            }
        }
    }
    Dialog(onDismissRequest=onDismiss,properties=DialogProperties(usePlatformDefaultWidth=false)){
        CompositionLocalProvider(LocalFocusSection provides detailFocusSection) {
        BoxWithConstraints(Modifier.fillMaxSize(.97f).clip(RoundedCornerShape(18.dp)).background(homeBackgroundBrush(theme)).border(1.5.dp,accent.copy(alpha=.8f),RoundedCornerShape(18.dp)).padding(10.dp)){
            val wide=maxWidth>=610.dp
            val posterWidth=(maxWidth*.18f).coerceIn(100.dp,175.dp)
            val trailerWidth=(maxWidth*.32f).coerceIn(200.dp,320.dp)
            if(!live&&metadata?.backdrop?.isNotBlank()==true){
                AsyncImage(metadata?.backdrop,null,Modifier.fillMaxWidth().height(maxHeight*.46f),contentScale=ContentScale.Crop)
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xB30A1423),Color(0xEA071322),Color(0xFF091524)))))
            }
            Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(8.dp)){
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    Icon(Icons.Rounded.PlayArrow,null,tint=accent,modifier=Modifier.size(22.dp))
                    Text("HayalOS  /  "+if(live)"Kanal detayı" else if(isSeries)"Dizi detayı" else "Film detayı",color=homeInk(theme),fontSize=14.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f),maxLines=1)
                    DetailButton(if(!wide)"" else if(favorite)"Favoride" else "Favori",if(favorite)Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,Modifier.width(if(wide)96.dp else 38.dp).focusRequester(headerFocus),selected=favorite,focusKey="detail_favorite",contentId=media.id){toggleFavorite()}
                    if(!live)DetailButton(if(!wide)"" else if(watchlist)"Listede" else "İzleme listesi",Icons.Rounded.Bookmark,Modifier.width(if(wide)112.dp else 38.dp),selected=watchlist,focusKey="detail_watchlist",contentId=media.id){watchlist=!watchlist;prefs.edit().putBoolean("watch."+listKey,watchlist).apply()}
                    DetailButton("",Icons.Rounded.Info,Modifier.width(38.dp),focusKey="detail_info",contentId=media.id){infoDialog=true}
                    DetailButton("",Icons.Rounded.Close,Modifier.width(38.dp),focusKey="detail_close",contentId=media.id){onDismiss()}
                }
                if(live){
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        Box(Modifier.size(66.dp).clip(RoundedCornerShape(10.dp)).background(accent.copy(alpha=.12f)).border(1.dp,accent.copy(alpha=.6f),RoundedCornerShape(10.dp)).padding(5.dp),contentAlignment=Alignment.Center){
                            if(poster.isNotBlank())AsyncImage(poster,title,Modifier.fillMaxSize(),contentScale=ContentScale.Fit)else Icon(Icons.Rounded.LiveTv,null,tint=accent)
                        }
                        Column(Modifier.weight(1f)){Text(title,color=homeInk(theme),fontSize=20.sp,fontWeight=FontWeight.Black,maxLines=2);Text(chosen.sourceName.ifBlank{chosen.subtitle},color=homeMuted(theme),fontSize=12.sp,maxLines=1)}
                        if(wide)DetailButton("EPG",Icons.Rounded.DateRange,Modifier.width(68.dp),focusKey="detail_epg_jump"){guideFocus.safeRequest()}
                        DetailButton(if(wide)"Kaynak" else "",Icons.Rounded.SwapHoriz,Modifier.width(if(wide)94.dp else 37.dp)){sourceDialog=true}
                        DetailButton(if(wide)"Kaydet" else "",Icons.Rounded.FiberManualRecord,Modifier.width(if(wide)90.dp else 37.dp)){
                            if(chosen.sourceId.isNotBlank()&&chosen.sourceItemId.isNotBlank()){
                                ctx.getSharedPreferences("hayal_detail_record",Context.MODE_PRIVATE).edit().putString("source",chosen.sourceId).putString("item",chosen.sourceItemId).putLong("at",System.currentTimeMillis()).apply()
                                play()
                            }
                        }
                    }
                    @Composable fun currentPanel(mod:Modifier){
                        Column(mod.clip(RoundedCornerShape(12.dp)).background(accent.copy(alpha=.075f)).border(1.dp,accent.copy(alpha=.32f),RoundedCornerShape(12.dp)).padding(10.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(9.dp)){
                            DetailTag(if(current!=null)"● Şimdi yayında" else "Yayın bilgisi")
                            Text(current?.title?:"Şu an için EPG kaydı yok",color=homeInk(theme),fontSize=20.sp,fontWeight=FontWeight.Bold)
                            current?.let{p->
                                val progress=((now-p.startMillis).toFloat()/(p.endMillis-p.startMillis).coerceAtLeast(1)).coerceIn(0f,1f)
                                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){Text(timeFormat.format(Date(p.startMillis)),fontSize=11.sp,color=homeInk(theme));LinearProgressIndicator(progress={progress},modifier=Modifier.weight(1f),color=accent);Text(timeFormat.format(Date(p.endMillis)),fontSize=11.sp,color=homeInk(theme))}
                            }
                            current?.category?.takeIf{it.isNotBlank()}?.let{DetailTag(it)}
                            current?.description?.takeIf{it.isNotBlank()}?.let{Text(it,color=homeInk(theme),fontSize=13.sp,lineHeight=18.sp)}
                            Text("Sonraki: "+(next?.title?:"Bilinmiyor"),color=homeMuted(theme),fontSize=12.sp)
                            DetailTrackLine("Ses",tracks?.audio,tracks?.checked==true)
                            DetailTrackLine("Altyazı",tracks?.subtitles,tracks?.checked==true)
                            Text("Kaynak: "+chosen.sourceName.ifBlank{chosen.subtitle},color=homeMuted(theme),fontSize=11.sp)
                            DetailButton("İzle",Icons.Rounded.PlayArrow,Modifier.fillMaxWidth().focusRequester(mainFocus),primary=true){play()}
                        }
                    }
                    @Composable fun guidePanel(mod:Modifier){
                        Column(mod.clip(RoundedCornerShape(12.dp)).background(accent.copy(alpha=.07f)).border(1.dp,accent.copy(alpha=.3f),RoundedCornerShape(12.dp)).padding(8.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
                            Row(verticalAlignment=Alignment.CenterVertically){Text("Yayın akışı (EPG)",color=homeInk(theme),fontSize=15.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f));DetailButton(if(day==0)"Bugün" else "Yarın",Icons.Rounded.DateRange,Modifier.width(92.dp).focusRequester(guideFocus)){day=1-day}}
                            val cal=java.util.Calendar.getInstance().apply{timeInMillis=now;set(java.util.Calendar.HOUR_OF_DAY,0);set(java.util.Calendar.MINUTE,0);set(java.util.Calendar.SECOND,0);set(java.util.Calendar.MILLISECOND,0);add(java.util.Calendar.DATE,day)}
                            val from=cal.timeInMillis;cal.add(java.util.Calendar.DATE,1);val until=cal.timeInMillis
                            val rows=matched.filter{it.endMillis>maxOf(from,now)&&it.startMillis<until}
                            if(epgLoading)Text("Yayın akışı yükleniyor…",color=homeMuted(theme),fontSize=12.sp)
                            else if(rows.isEmpty())Text("Bu kaynakta bu gün için yayın akışı bulunamadı.",color=homeMuted(theme),fontSize=12.sp)
                            Column(Modifier.weight(1f,false).verticalScroll(rememberScrollState()).focusGroup(),verticalArrangement=Arrangement.spacedBy(4.dp)){
                                rows.take(100).forEachIndexed{epgIdx,p->
                                    FocusBox(Modifier.fillMaxWidth().heightIn(min=32.dp),RoundedCornerShape(6.dp),bareSurface=true,scaleOnFocus=false,focusKey="detail_epg_${p.startMillis}",contentId="${p.startMillis}|${p.title}",focusIndex=epgIdx,onClick={program=p}){focused->
                                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(accent.copy(alpha=if(focused).35f else if(p==current).2f else .04f)).border(if(focused)2.dp else 0.dp,accent,RoundedCornerShape(6.dp)).padding(7.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){
                                            Text(timeFormat.format(Date(p.startMillis))+" – "+timeFormat.format(Date(p.endMillis)),color=homeMuted(theme),fontSize=11.sp,modifier=Modifier.width(91.dp))
                                            if(p==current||p==next)DetailTag(if(p==current)"Şimdi" else "Sonraki")
                                            Text(p.title,color=homeInk(theme),fontSize=12.sp,modifier=Modifier.weight(1f),maxLines=2)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if(wide)Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){currentPanel(Modifier.weight(.95f).fillMaxHeight());guidePanel(Modifier.weight(1.05f).fillMaxHeight())}
                    else Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(7.dp)){currentPanel(Modifier.fillMaxWidth().heightIn(max=340.dp));guidePanel(Modifier.fillMaxWidth().height(340.dp))}
                }else{
                    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.Top){
                            Box(Modifier.width(if(wide)posterWidth else 105.dp).aspectRatio(2f/3f).clip(RoundedCornerShape(12.dp)).background(Color.Black.copy(alpha=.45f)).border(1.dp,accent.copy(alpha=.65f),RoundedCornerShape(12.dp)),contentAlignment=Alignment.Center){
                                if(poster.isNotBlank())AsyncImage(poster,title,Modifier.fillMaxSize(),contentScale=ContentScale.Fit)else Icon(Icons.Rounded.Movie,null,tint=accent,modifier=Modifier.size(40.dp))
                            }
                            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(7.dp)){
                                Text(title,color=homeInk(theme),fontSize=if(wide)24.sp else 18.sp,fontWeight=FontWeight.Black,maxLines=3)
                                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                                    val rating=metadata?.rating.orEmpty()
                                    if(rating.isNotBlank())DetailTag("IMDb "+rating+"/10",true)
                                    else if(media.rating.isNotBlank())DetailTag("Kaynak puanı "+media.rating)
                                    listOf(metadata?.year.orEmpty().ifBlank{media.releaseYear},metadata?.runtime.orEmpty()).filter{it.isNotBlank()}.forEach{DetailTag(detailTurkishLabel(it))}
                                    metadata?.genres.orEmpty().ifEmpty{media.genres.split(',').filter{it.isNotBlank()}}.forEach{DetailTag(detailTurkishLabel(it))}
                                }
                                if(!isSeries&&metadata?.collectionFilms.orEmpty().isNotEmpty()){
                                    Text(metadata?.collectionName.orEmpty()+" • "+metadata?.collectionFilms.orEmpty().size+" film",color=homeMuted(theme),fontSize=11.sp)
                                }
                                if(isSeries){
                                    val episodes = metadata?.episodes.orEmpty()
                                    val seasons = episodes.map{it.season}.filter{it>0}.distinct().size
                                    Text(if(episodes.isEmpty()) "Sezon ve bölüm sayısı doğrulanamadı" else "$seasons sezon • ${episodes.size} katalog bölümü",color=homeMuted(theme),fontSize=11.sp)
                                }
                                Text(description.ifBlank{if(lookupDone)"Konu bilgisi bulunamadı." else "İçerik bilgileri yükleniyor…"},color=homeInk(theme),fontSize=13.sp,lineHeight=18.sp,maxLines=if(wide)4 else 5,overflow=TextOverflow.Ellipsis)
                                if(description.length>170)DetailButton("Konunun tamamı",Icons.Rounded.Info,Modifier.width(155.dp)){synopsis=true}
                                if(!wide)trailerPanel(Modifier.fillMaxWidth())
                                DetailButton(if(chosen.intentUri.startsWith("https://www.justwatch.com/"))"Yayın yerini ara" else "Seçili kaynaktan oynat",Icons.Rounded.PlayArrow,Modifier.fillMaxWidth().focusRequester(mainFocus),primary=true){play()}
                                if(isSeries)DetailButton("Bölümler",Icons.Rounded.List,Modifier.fillMaxWidth()){showEpisodes=true}
                                DetailTrackLine("Dil / ses",tracks?.audio,tracks?.checked==true)
                                DetailTrackLine("Altyazı",tracks?.subtitles,tracks?.checked==true)
                                if(trackChecking)Text("Seçili kaynağın ses ve altyazı izleri denetleniyor…",fontSize=10.sp,color=homeMuted(theme))
                                else if(trackAttempted&&tracks==null)Text("Bu kaynakta dil izleri önceden okunamadı; oynatıcıda kontrol edilecek.",fontSize=10.sp,color=homeMuted(theme))
                                sourceCards()
                            }
                            if(wide)trailerPanel(Modifier.width(trailerWidth))
                        }
                        if(!isSeries&&metadata?.collectionFilms.orEmpty().isNotEmpty()){
                            DetailSection("Film serisi")
                            metadata?.collectionFilms.orEmpty().forEachIndexed{index,name->Text((index+1).toString()+". "+name,color=homeInk(theme),fontSize=12.sp)}
                        }
                        val providers=(metadata?.providers.orEmpty()+extraProviders).groupBy{HayalMediaDetailMetadata.normalized(it.name)+"|"+it.access}.values.map{group->
                            val local=group.firstOrNull{it.regionVerified}?:group.first()
                            local.copy(url=local.url.ifBlank{group.firstOrNull{it.url.isNotBlank()}?.url.orEmpty()})
                        }
                        DetailSection("Nerede izlenir?")
                        if(providers.isNotEmpty()){
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).focusGroup(),horizontalArrangement=Arrangement.spacedBy(7.dp)){
                                providers.forEach{provider->
                                    val uri=provider.url.ifBlank{metadata?.providerLink.orEmpty()}
                                    DetailButton(provider.name+" • "+detailTurkishLabel(provider.access)+if(provider.regionVerified)" • TR" else "",Icons.Rounded.PlayArrow,Modifier.width(180.dp)){if(uri.isNotBlank())openUrl(uri)}
                                }
                            }
                            Text("TMDB / JustWatch: TR işaretli sonuçlar Türkiye kataloğuna aittir. WatchHub bağlantılarında ülke ve bölüm erişimi ayrıca kontrol edilir.",fontSize=10.sp,color=homeMuted(theme))
                        }else Text("Platform bilgisi henüz doğrulanamadı.",color=homeMuted(theme),fontSize=11.sp)
                        val searchTitle=metadata?.turkishTitle.orEmpty().ifBlank{title}
                        DetailButton("Türkiye platformlarında ara",Icons.Rounded.Search,Modifier.fillMaxWidth()){openUrl("https://www.justwatch.com/tr/arama?q="+Uri.encode(searchTitle))}
                        if(!isSeries){
                            DetailSection("Sinema ve seanslar")
                            DetailButton("Güncel vizyon / şehir seç",Icons.Rounded.Movie,Modifier.fillMaxWidth()){openUrl("https://biletinial.com/tr-tr/sinema/")}
                            DetailButton("Film ve sinema seansları",Icons.Rounded.DateRange,Modifier.fillMaxWidth()){openUrl("https://www.beyazperde.com/sinemalar/")}
                            Text("Salon ve seans bilgisi canlı bilet sağlayıcısından kontrol edilir; film vizyonda varsayılmaz.",color=homeMuted(theme),fontSize=10.sp)
                        }
                        val fullMovies=discoveredVideos.filter{it.fullMovie}
                        if(fullMovies.isNotEmpty()){
                            DetailSection("YouTube • Tam film seçenekleri")
                            fullMovies.forEach{v->DetailButton(v.title+" • "+v.channel,Icons.Rounded.PlayArrow,Modifier.fillMaxWidth()){playYouTube(v)}}
                        }
                        if(translatedSynopsis.isNotBlank())Text("Konu: otomatik Türkçe çeviri",fontSize=10.sp,color=homeMuted(theme))
                        Row(verticalAlignment=Alignment.CenterVertically){Text("Oyuncular",color=homeInk(theme),fontSize=15.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f));if(actors.isNotEmpty())DetailButton("Tüm kadro",Icons.Rounded.People,Modifier.width(112.dp)){showCast=true}}
                        if(actors.isEmpty())Text("Oyuncu bilgisi bulunamadı.",fontSize=12.sp,color=homeMuted(theme))else actorCards(false)
                        if(actorImagesLoading)Text("Eksik oyuncu görselleri Wikimedia üzerinden aranıyor…",fontSize=10.sp,color=homeMuted(theme)) else if(actors.any{it.image.isBlank()})Text("Bazı oyuncuların doğrulanmış fotoğrafı bulunamadı.",fontSize=10.sp,color=homeMuted(theme))
                        if(metadata?.attribution?.isNotBlank()==true)Text("Bilgi: "+metadata?.attribution,fontSize=10.sp,color=homeMuted(theme))
                    }
                }
            }
        }
    }
    }
    if(trailerFullscreen){
        HayalDialogFocusGuard("${detailFocusSection}_trailer")
        Dialog(onDismissRequest={trailerFullscreen=false},properties=DialogProperties(usePlatformDefaultWidth=false)){
        CompositionLocalProvider(LocalFocusSection provides "${detailFocusSection}_trailer") {
        val fullFocus=remember{FocusRequester()}
        LaunchedEffect(Unit){withFrameNanos{};runCatching{fullFocus.requestFocus()}}
        Box(Modifier.fillMaxSize().background(Color.Black),contentAlignment=Alignment.Center){
            Column(Modifier.fillMaxSize(),horizontalAlignment=Alignment.CenterHorizontally){
                Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center){trailerSurface(Modifier.fillMaxSize().focusRequester(fullFocus),true)}
                if(trailerError.isNotBlank())Text("Fragman: "+trailerError,color=Color.White,fontSize=12.sp)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    DetailButton("Tekrar dene",Icons.Rounded.Refresh,Modifier.weight(1f)){startTrailer(fullscreen=true)}
                    DetailButton("YouTube'da aç",Icons.Rounded.PlayArrow,Modifier.weight(1f)){openUrl("https://www.youtube.com/watch?v="+trailerId)}
                    DetailButton("Kapat",Icons.Rounded.Close,Modifier.weight(1f)){trailerFullscreen=false}
                }
            }
        }
    }
    }
    }
    LaunchedEffect(trailerFullscreen){if(!trailerFullscreen&&trailerPlaying){withFrameNanos{};runCatching{trailerFocus.requestFocus()}}}
    if(sourceDialog)AlertDialog(onDismissRequest={sourceDialog=false},title={Text("Yayın kaynağı")},text={Column(Modifier.heightIn(max=360.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){sources.forEach{item->DetailButton(detailTurkishLabel(item.sourceName.ifBlank{item.subtitle.ifBlank{"Kaynak"}}),Icons.Rounded.PlayArrow,Modifier.fillMaxWidth(),selected=detailSourceKey(item)==detailSourceKey(chosen)){chosen=item;sourceDialog=false}}}},confirmButton={TextButton(onClick={sourceDialog=false}){Text("Kapat")}})
    program?.let{p->AlertDialog(onDismissRequest={program=null},title={Text(p.title)},text={Column(Modifier.heightIn(max=300.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(7.dp)){Text(dateFormat.format(Date(p.startMillis))+" – "+dateFormat.format(Date(p.endMillis)));if(p.category.isNotBlank())Text(p.category);Text(p.description.ifBlank{"Program açıklaması kaynakta bulunmuyor."})}},confirmButton={TextButton(onClick={program=null}){Text("Kapat")}})}
    if(synopsis)AlertDialog(onDismissRequest={synopsis=false},title={Text(title)},text={Column(Modifier.heightIn(max=350.dp).verticalScroll(rememberScrollState())){Text(description)}},confirmButton={TextButton(onClick={synopsis=false}){Text("Kapat")}})
    if(showCast)AlertDialog(onDismissRequest={showCast=false},title={Text("Oyuncu kadrosu")},text={Column(Modifier.heightIn(max=360.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(7.dp)){actors.chunked(2).forEach{row->Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){row.forEach{a->Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically){if(a.image.isNotBlank())AsyncImage(a.image,a.name,Modifier.size(48.dp),contentScale=ContentScale.Fit);Column{Text(a.name,fontWeight=FontWeight.Bold);Text(a.role,fontSize=11.sp)}}};if(row.size==1)Spacer(Modifier.weight(1f))}}}},confirmButton={TextButton(onClick={showCast=false}){Text("Kapat")}})
    if(showEpisodes)AlertDialog(onDismissRequest={showEpisodes=false},title={Text("Sezon ve bölümler")},text={Column(Modifier.heightIn(max=360.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
        val episodes=metadata?.episodes.orEmpty()
        if(episodes.isEmpty())Text("Bu katalogda bölüm bilgisi bulunamadı. Oynatıcıdaki kaynak bölüm listesini kullan.")
        else{
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(5.dp)){episodes.map{it.season}.distinct().forEach{n->DetailButton("Sezon "+n,Icons.Rounded.List,Modifier.width(100.dp),selected=season==n){season=n}}}
            episodes.filter{it.season==season}.forEach{e->Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){if(e.image.isNotBlank())AsyncImage(e.image,e.title,Modifier.width(84.dp).height(48.dp),contentScale=ContentScale.Fit);Column{Text(e.number.toString()+". "+e.title,fontWeight=FontWeight.Bold);if(e.description.isNotBlank())Text(e.description,maxLines=2,overflow=TextOverflow.Ellipsis,fontSize=11.sp)}}}
        }
    }},confirmButton={TextButton(onClick={showEpisodes=false;play()}){Text("Oynatıcıda bölüm seç")}},dismissButton={TextButton(onClick={showEpisodes=false}){Text("Kapat")}})
    if(infoDialog)AlertDialog(onDismissRequest={infoDialog=false},title={Text("İçerik bilgisi")},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
        Text("Katalog ve EPG bilgileri seçilen kaynaktan alınır. Ses ve altyazı yalnızca oynatıcı tarafından doğrulanmışsa gösterilir.")
        if(metadata?.attribution?.contains("TVmaze")==true)DetailButton("TVmaze • CC BY-SA",Icons.Rounded.Info,Modifier.fillMaxWidth()){openUrl("https://www.tvmaze.com/")}
        if(metadata?.attribution?.contains("TMDB")==true)Text("This product uses the TMDB API but is not endorsed or certified by TMDB.",fontSize=10.sp)
        if(!live){val id=metadata?.imdb.orEmpty().ifBlank{HayalMediaDetailMetadata.imdbId(media.imdbId)};if(id.isNotBlank())DetailButton("IMDb sayfası",Icons.Rounded.Info,Modifier.fillMaxWidth()){openUrl("https://www.imdb.com/title/"+id+"/")};DetailButton("TMDB erişimini ayarla",Icons.Rounded.Settings,Modifier.fillMaxWidth()){infoDialog=false;tokenInput=token;tokenDialog=true};DetailButton("YouTube kaynak taramasını ayarla",Icons.Rounded.Settings,Modifier.fillMaxWidth()){infoDialog=false;youtubeSettings=true}}
    }},confirmButton={TextButton(onClick={infoDialog=false}){Text("Kapat")}})
    if(tokenDialog)AlertDialog(onDismissRequest={tokenDialog=false},title={Text("TMDB • Türkçe bilgi ve oyuncu fotoğrafları")},text={Column(verticalArrangement=Arrangement.spacedBy(6.dp)){Text("Kendi TMDB API Read Access Token değerini gir. Anahtar yalnızca bu cihazda saklanır; Cinemeta anahtarsız çalışır.");HayalGatedTextField(tokenInput,{tokenInput=it.trim()},singleLine=true,visualTransformation=PasswordVisualTransformation(),label={Text("Read Access Token")})}},confirmButton={TextButton(onClick={HayalMediaDetailMetadata.saveToken(ctx,tokenInput);token=tokenInput;tokenDialog=false}){Text("Kaydet")}},dismissButton={TextButton(onClick={tokenDialog=false}){Text("Vazgeç")}})
    if(youtubeSettings)AlertDialog(onDismissRequest={youtubeSettings=false},title={Text("YouTube kaynak taraması")},text={Column(Modifier.heightIn(max=350.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
        Text("YouTube Data API anahtarı ile gömülebilir Türkçe fragmanlar aranır. Tam film araması yalnız yayın hakkına sahip olduğunu doğruladığın kanal kimliklerinde yapılır.")
        HayalGatedTextField(youtubeKey,{youtubeKey=it.trim()},singleLine=true,visualTransformation=PasswordVisualTransformation(),label={Text("YouTube API anahtarı")})
        HayalGatedTextField(youtubeChannels,{youtubeChannels=it},label={Text("İzinli kanal kimlikleri (UC…)")},maxLines=3)
    }},confirmButton={TextButton(onClick={HayalDetailDiscovery.save(ctx,youtubeKey,youtubeChannels);youtubeSettings=false;discoveryRevision++}){Text("Kaydet ve tara")}},dismissButton={TextButton(onClick={youtubeSettings=false}){Text("Vazgeç")}})

}
