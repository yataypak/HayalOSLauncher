package com.hayalos.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.parser.Parser
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.util.zip.ZipFile

internal data class HayBookRecord(val id:String,val title:String,val author:String,val format:String,val file:String,val cover:String="",val origin:String="")
internal data class HayBookPosition(val page:Int=0,val offset:Int=0,val audio:Long=0)
internal data class HayBookNote(val page:Int,val offset:Int,val text:String)
internal data class HayBookContent(val pages:List<String> = emptyList(),val pdfCount:Int=0,val images:List<String> = emptyList()){
    val count get()=if(pages.isNotEmpty())pages.size else if(pdfCount>0)pdfCount else images.size
}
internal data class HayBookCatalog(val id:Int,val title:String,val author:String,val category:String="Dünya klasikleri",val language:String="en",val year:Int=0,val wikiPage:String="")
internal val hayBookCatalog=listOf(HayBookCatalog(1342,"Aşk ve Gurur","Jane Austen"),HayBookCatalog(2554,"Suç ve Ceza","Fyodor Dostoyevski"),HayBookCatalog(84,"Frankenstein","Mary Shelley"),HayBookCatalog(11,"Alice Harikalar Diyarında","Lewis Carroll"),HayBookCatalog(164,"Denizler Altında Yirmi Bin Fersah","Jules Verne"),HayBookCatalog(135,"Sefiller","Victor Hugo"),HayBookCatalog(910,"Beyaz Diş","Jack London"),HayBookCatalog(98,"İki Şehrin Hikâyesi","Charles Dickens"))
internal object HayBookLibrary{
    private val audioTypes=setOf("mp3","m4a","aac","ogg","opus","wav","flac")
    private val bookTypes=setOf("pdf","epub","txt","fb2","cbz","html","htm","xhtml","md","markdown","docx")
    private const val LIMIT=150L*1024*1024
    private const val TEXT_LIMIT=12*1024*1024
    private fun root(c:Context)=File(c.filesDir,"haybook").apply{mkdirs()}
    private fun prefs(c:Context)=c.getSharedPreferences("haybook_library_v1",Context.MODE_PRIVATE)
    fun isAudio(b:HayBookRecord)=b.format in audioTypes
    private fun name(c:Context,u:Uri)=runCatching{c.contentResolver.query(u,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)?.use{if(it.moveToFirst())it.getString(0)else null}}.getOrNull()?:u.lastPathSegment.orEmpty()
    fun isBookUri(c:Context,u:Uri):Boolean=name(c,u).substringAfterLast('.',"").lowercase() in bookTypes || runCatching{c.contentResolver.getType(u)}.getOrNull() in setOf("application/pdf","application/epub+zip","text/plain","application/x-fictionbook+xml","application/vnd.comicbook+zip","text/html","application/xhtml+xml","text/markdown","application/vnd.openxmlformats-officedocument.wordprocessingml.document")
    fun books(c:Context):List<HayBookRecord> = runCatching{val a=JSONArray(prefs(c).getString("books","[]"));(0 until a.length()).map{val j=a.getJSONObject(it);HayBookRecord(j.getString("id"),j.getString("title"),j.optString("author"),j.getString("format"),j.getString("file"),j.optString("cover"),j.optString("origin"))}.filter{File(it.file).isFile}}.getOrDefault(emptyList())
    @Synchronized private fun add(c:Context,b:HayBookRecord){val a=JSONArray();(books(c).filterNot{it.id==b.id}+b).forEach{a.put(JSONObject().put("id",it.id).put("title",it.title).put("author",it.author).put("format",it.format).put("file",it.file).put("cover",it.cover).put("origin",it.origin))};prefs(c).edit().putString("books",a.toString()).apply()}
    fun position(c:Context,id:String)=HayBookPosition(prefs(c).getInt("page_"+id,0),prefs(c).getInt("offset_"+id,0),prefs(c).getLong("audio_"+id,0))
    fun savePosition(c:Context,id:String,p:HayBookPosition){prefs(c).edit().putInt("page_"+id,p.page).putInt("offset_"+id,p.offset).putLong("audio_"+id,p.audio).putString("last",id).apply()}
    fun noteOpened(c:Context,id:String){if(id.isBlank())return;val p=prefs(c);p.edit().putInt("opens_"+id,p.getInt("opens_"+id,0)+1).putLong("opened_"+id,System.currentTimeMillis()).apply()}
    fun openCount(c:Context,id:String)=prefs(c).getInt("opens_"+id,0)
    fun openedAt(c:Context,id:String)=prefs(c).getLong("opened_"+id,0L)
    fun last(c:Context)=prefs(c).getString("last","").orEmpty()
    fun favorites(c:Context)=prefs(c).getStringSet("favorites",emptySet()).orEmpty().toSet()
    fun favorites(c:Context,ids:Set<String>){prefs(c).edit().putStringSet("favorites",ids.toSet()).apply()}
    fun marks(c:Context,id:String):List<HayBookPosition> = runCatching{val a=JSONArray(prefs(c).getString("marks_"+id,"[]"));(0 until a.length()).map{val j=a.getJSONObject(it);HayBookPosition(j.optInt("p"),j.optInt("o"),j.optLong("a"))}}.getOrDefault(emptyList())
    fun marks(c:Context,id:String,values:List<HayBookPosition>){val a=JSONArray();values.forEach{a.put(JSONObject().put("p",it.page).put("o",it.offset).put("a",it.audio))};prefs(c).edit().putString("marks_"+id,a.toString()).apply()}
    fun notes(c:Context,id:String):List<HayBookNote> = runCatching{val a=JSONArray(prefs(c).getString("notes_"+id,"[]"));(0 until a.length()).map{val j=a.getJSONObject(it);HayBookNote(j.optInt("p"),j.optInt("o"),j.getString("t"))}}.getOrDefault(emptyList())
    fun notes(c:Context,id:String,values:List<HayBookNote>){val a=JSONArray();values.forEach{a.put(JSONObject().put("p",it.page).put("o",it.offset).put("t",it.text))};prefs(c).edit().putString("notes_"+id,a.toString()).apply()}
    private fun copy(input:InputStream,max:Long,out:java.io.OutputStream){val buf=ByteArray(16384);var count=0L;while(true){val n=input.read(buf);if(n<0)break;count+=n;require(count<=max){"Dosya boyutu sınırı aşıldı."};out.write(buf,0,n)}}
    private fun read(input:InputStream,max:Int=TEXT_LIMIT):ByteArray=input.use{val out=java.io.ByteArrayOutputStream();copy(it,max.toLong(),out);out.toByteArray()}
    private fun xml(bytes:ByteArray)=Jsoup.parse(bytes.inputStream(),null,"",Parser.xmlParser())
    private fun safeZipPath(base:String,href:String):String{
        val uri=java.net.URI(href.substringBefore('#').substringBefore('?'));val decoded=uri.path.orEmpty()
        require(!uri.isAbsolute&&decoded.isNotBlank()&&!decoded.startsWith("/")&&!decoded.contains('\\'))
        val parts=ArrayDeque<String>();(base.substringBeforeLast('/',"").split('/')+decoded.split('/')).forEach{when(it){"","."->Unit;".."->{require(parts.isNotEmpty());parts.removeLast()};else->parts.addLast(it)}}
        return parts.joinToString("/")
    }
    private fun zipRead(z:ZipFile,path:String,max:Int=TEXT_LIMIT):ByteArray{val e=z.getEntry(path)?:error("Kitap bölümü bulunamadı.");require(!e.isDirectory&&e.size<=max);return read(z.getInputStream(e),max)}
    internal fun paginate(raw:String,limit:Int=1050):List<String>{
        require(limit>=10);val text=raw.replace("\r\n","\n").replace('\r','\n').trim();val result=mutableListOf<String>();var start=0
        while(start<text.length){var end=(start+limit).coerceAtMost(text.length);if(end<text.length){val split=text.lastIndexOfAny(charArrayOf(' ','\n','\t'),end);if(split>start+limit/2)end=split;if(end>start&&Character.isHighSurrogate(text[end-1]))end--};if(end<=start)end=start+1;val chunk=text.substring(start,end).trim();if(chunk.isNotEmpty())result.add(chunk);start=end;while(start<text.length&&text[start].isWhitespace())start++}
        return result
    }
    private fun epub(file:File,cover:File?=null):Triple<String,String,List<String>> = ZipFile(file).use{z->
        require(z.size()<=15000);val opf=xml(zipRead(z,"META-INF/container.xml",256000)).getElementsByTag("rootfile").firstOrNull()?.attr("full-path").orEmpty();require(opf.isNotBlank())
        val doc=xml(zipRead(z,opf,2_000_000));val title=doc.getElementsByTag("dc:title").firstOrNull()?.text().orEmpty();val author=doc.getElementsByTag("dc:creator").firstOrNull()?.text().orEmpty()
        val manifest=doc.getElementsByTag("item").associateBy{it.attr("id")};val pages=mutableListOf<String>();var count=0
        val spine=doc.getElementsByTag("itemref");require(spine.size<=1500){"Kitap bölüm sınırı aşıldı; eksik kitap kaydedilmedi."};spine.forEach{ref->val item=manifest[ref.attr("idref")]?:error("Eksik EPUB bölümü");val html=Jsoup.parse(String(zipRead(z,safeZipPath(opf,item.attr("href")),2_000_000),Charsets.UTF_8));html.select("script,style,nav,iframe").remove();val paragraphs=html.select("h1,h2,h3,h4,p,li,blockquote").map{it.text()}.filter{it.isNotBlank()};val text=if(paragraphs.isEmpty())html.body().text()else paragraphs.joinToString("\n\n");count+=text.length;require(count<=TEXT_LIMIT);pages+=paginate(text)}
        if(cover!=null)runCatching{val id=doc.getElementsByTag("meta").firstOrNull{it.attr("name")=="cover"}?.attr("content");val item=manifest.values.firstOrNull{it.attr("properties").split(' ').contains("cover-image")}?:id?.let{manifest[it]};if(item!=null)decode(zipRead(z,safeZipPath(opf,item.attr("href")),5_000_000),800)?.let{bmp->cover.outputStream().use{bmp.compress(Bitmap.CompressFormat.JPEG,82,it)};bmp.recycle()}}
        Triple(title,author,pages)
    }
    private fun fb2(file:File):Triple<String,String,List<String>>{val doc=xml(read(file.inputStream()));return Triple(doc.getElementsByTag("book-title").firstOrNull()?.text().orEmpty(),doc.getElementsByTag("author").firstOrNull()?.text().orEmpty(),paginate(doc.getElementsByTag("body").flatMap{it.getElementsByTag("p")}.joinToString("\n\n"){it.text()}))}
    private fun htmlText(file:File):String{
        val doc=Jsoup.parse(file,"UTF-8")
        doc.select("script,style,iframe,nav,object,embed").remove()
        val blocks=doc.select("h1,h2,h3,h4,p,li,blockquote,pre").filter{e->e.children().none{it.tagName() in setOf("p","li","blockquote","pre")}}
        return blocks.map{it.text()}.filter{it.isNotBlank()}.joinToString("\n\n").ifBlank{doc.body().text()}
    }
    private fun docxText(file:File):String=ZipFile(file).use{z->
        val doc=xml(zipRead(z,"word/document.xml"))
        doc.getElementsByTag("w:p").joinToString("\n\n"){p->p.getElementsByTag("w:t").joinToString(""){it.text()}}
    }
    fun load(b:HayBookRecord):HayBookContent{val f=File(b.file);return when(b.format){
        "pdf"->PdfRenderer(ParcelFileDescriptor.open(f,ParcelFileDescriptor.MODE_READ_ONLY)).use{HayBookContent(pdfCount=it.pageCount)}
        "epub"->HayBookContent(epub(f).third)
        "fb2"->HayBookContent(fb2(f).third)
        "txt"->{val raw=String(read(f.inputStream()),Charsets.UTF_8).removePrefix("\uFEFF");HayBookContent(if(b.origin.startsWith("Tanzil Quran Text")||b.origin.startsWith("Elmalılı meal"))versePages(raw)else paginate(raw))}
        "html","htm","xhtml"->HayBookContent(paginate(htmlText(f)))
        "md","markdown"->HayBookContent(paginate(String(read(f.inputStream()),Charsets.UTF_8)))
        "docx"->HayBookContent(paginate(docxText(f)))
        "cbz"->ZipFile(f).use{z->require(z.size()<=15000);HayBookContent(images=z.entries().asSequence().filter{!it.isDirectory&&it.name.substringAfterLast('.').lowercase() in setOf("jpg","jpeg","png","webp")}.map{it.name}.sortedBy{it.replace(Regex("\\d+")){m->m.value.padStart(12,'0')}}.toList())}
        else->HayBookContent()
    }}
    private fun decode(bytes:ByteArray,max:Int):Bitmap?{val o=BitmapFactory.Options().apply{inJustDecodeBounds=true};BitmapFactory.decodeByteArray(bytes,0,bytes.size,o);if(o.outWidth<=0||o.outHeight<=0)return null;var s=1;while(o.outWidth/s>max||o.outHeight/s>max)s*=2;return BitmapFactory.decodeByteArray(bytes,0,bytes.size,BitmapFactory.Options().apply{inSampleSize=s;inPreferredConfig=Bitmap.Config.ARGB_8888})}
    fun image(b:HayBookRecord,content:HayBookContent,index:Int):Bitmap?{if(index !in 0 until content.count)return null;return when(b.format){
        "pdf"->PdfRenderer(ParcelFileDescriptor.open(File(b.file),ParcelFileDescriptor.MODE_READ_ONLY)).use{r->r.openPage(index).use{p->val s=1600f/maxOf(p.width,p.height);Bitmap.createBitmap((p.width*s).toInt().coerceAtLeast(1),(p.height*s).toInt().coerceAtLeast(1),Bitmap.Config.ARGB_8888).apply{eraseColor(android.graphics.Color.WHITE);p.render(this,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)}}}
        "cbz"->ZipFile(File(b.file)).use{decode(zipRead(it,content.images[index],20_000_000),1600)}
        else->null
    }}
    private fun ingest(c:Context,name:String,format:String,origin:String,input:InputStream,authorHint:String=""):HayBookRecord{
        require(format in bookTypes+audioTypes){"Desteklenenler: PDF, EPUB, TXT, FB2, CBZ, HTML, Markdown, DOCX ve ses dosyaları. DRM/MOBI/AZW/DOC/CBR için önce açık biçime dönüştür."}
        val id=UUID.randomUUID().toString();val f=File(root(c),id+"."+format);val cover=File(root(c),id+".jpg")
        try{input.use{f.outputStream().use{out->copy(it,LIMIT,out)}};var title=name.substringBeforeLast('.',name);var author=authorHint
            val meta=when(format){"epub"->epub(f,cover);"fb2"->fb2(f);else->null};if(meta!=null){title=meta.first.ifBlank{title};author=meta.second.ifBlank{author}}
            val b=HayBookRecord(id,title.take(160),author.take(100),format,f.absolutePath,cover.takeIf{it.isFile}?.absolutePath.orEmpty(),origin)
            if(!isAudio(b)){val content=load(b);require(content.count>0){"Okunabilir sayfa bulunamadı."};if(!cover.exists()&&format in setOf("pdf","cbz"))runCatching{image(b,content,0)?.let{bmp->cover.outputStream().use{bmp.compress(Bitmap.CompressFormat.JPEG,78,it)};bmp.recycle()}}}
            return b.copy(cover=cover.takeIf{it.isFile}?.absolutePath.orEmpty()).also{add(c,it)}
        }catch(e:Throwable){f.delete();cover.delete();throw e}
    }
    fun tags(c:Context,id:String):HayBookTags {
        val p=prefs(c);val b=books(c).firstOrNull{it.id==id};val inferred=if(b?.origin?.startsWith("Storybooks") == true || b?.origin?.startsWith("Ehliyet") == true || id=="haybook_sample")"Türkçe" else if(b?.origin?.startsWith("Gutenberg")==true){when(b.origin.substringAfter(" • ","en")){"tr"->"Türkçe";"en"->"İngilizce";"ar"->"Arapça";"de"->"Almanca";"fr"->"Fransızca";"es"->"İspanyolca";else->"Diğer"}}else "Belirtilmemiş"
        return HayBookTags(p.getString("age_"+id,"Belirtilmemiş").orEmpty(),p.getString("language_"+id,inferred).orEmpty(),p.getString("genre_"+id,if(b!=null&&isAudio(b))"Sesli kitap" else if(b?.origin?.startsWith("Ehliyet")==true)"Ders ve sınav" else "Belirtilmemiş").orEmpty())
    }
    fun tags(c:Context,id:String,v:HayBookTags){prefs(c).edit().putString("age_"+id,v.age).putString("language_"+id,v.language).putString("genre_"+id,v.genre).apply()}
    fun createAuthored(c:Context,title:String,author:String,genre:String,body:String):HayBookRecord {
        require(title.isNotBlank()&&body.isNotBlank()&&body.length<=100000)
        val record=ingest(c,title.trim()+".txt","txt","HayBook Yazar",body.byteInputStream(Charsets.UTF_8),author.trim())
        tags(c,record.id,HayBookTags("Belirtilmemiş","Türkçe",genre.takeIf{it in hayBookGenres}?:"Diğer"))
        return record
    }
    private fun versePages(raw:String):List<String>{
        val rows=raw.lineSequence().filter{it.isNotBlank()}.toList()
        val pages=mutableListOf<String>();val buffer=StringBuilder()
        var chapter=""
        for(row in rows){
            val nextChapter=if(row.matches(Regex("[0-9]+\\|[0-9]+\\|.+")))row.substringBefore('|') else ""
            if(buffer.isNotEmpty()&&(buffer.length+row.length>1050||chapter!=nextChapter)){pages.add(buffer.toString());buffer.clear()}
            if(buffer.isNotEmpty())buffer.append("\n\n")
            buffer.append(row);chapter=nextChapter
        }
        if(buffer.isNotEmpty())pages.add(buffer.toString())
        return pages
    }
    fun downloadElmalili(c:Context):HayBookRecord{
        val origin="Elmalılı meal • Tanzil / fawazahmed0"
        books(c).firstOrNull{it.origin==origin}?.let{return it}
        val url=URL("https://raw.githubusercontent.com/fawazahmed0/quran-api/93e6f64925ae76273520d636fcaaf061129f2316/editions/tur-elmalilihamdiya.json")
        val conn=url.openConnection() as HttpURLConnection;conn.connectTimeout=10000;conn.readTimeout=25000;conn.instanceFollowRedirects=false
        try{
            require(conn.responseCode==200){"Meal kaynağı HTTP "+conn.responseCode}
            val data=JSONObject(String(read(conn.inputStream,6_000_000),Charsets.UTF_8)).getJSONArray("quran")
            require(data.length()==6236)
            val seen=mutableSetOf<Pair<Int,Int>>()
            val rows=(0 until data.length()).map{i->val row=data.getJSONObject(i);val chapter=row.getInt("chapter");val verse=row.getInt("verse");val text=row.getString("text");require(chapter in 1..114&&verse>0&&text.isNotBlank()&&seen.add(chapter to verse));Triple(chapter,verse,text)}
            require(rows.first().first==1&&rows.first().second==1&&rows.last().first==114&&rows.last().second==6&&rows.map{it.first}.distinct().size==114)
            require(rows.zipWithNext().all{(a,b)->(a.first==b.first&&b.second==a.second+1)||(b.first==a.first+1&&b.second==1)})
            val body=rows.joinToString("\n"){(chapter,verse,text)->"$chapter|$verse|$text"}+"\n\nElmalılı Muhammed Hamdi Yazır (1878–1942) • Hak Dini Kur’an Dili meal metni. Dijital kaynak: Tanzil / fawazahmed0 quran-api tur-elmalilihamdiya (sadeleştirilmemiş olarak listelenen sürüm; matbu baskı karşılaştırması ayrıca gerekir). Türkiye'de özgün metin kamu malı; modern sadeleştirmeler dahil değildir.\nhttps://tanzil.net/trans/\nhttps://github.com/fawazahmed0/quran-api"
            val record=ingest(c,"Kur’an-ı Kerim • Elmalılı Türkçe meal.txt","txt",origin,body.byteInputStream(),"Elmalılı Muhammed Hamdi Yazır")
            tags(c,record.id,HayBookTags("Belirtilmemiş","Türkçe","Din"));return record
        }finally{conn.disconnect()}
    }
    fun downloadQuran(c:Context):HayBookRecord {
        val origin="Tanzil Quran Text (Uthmani 1.1) • https://tanzil.net/"
        books(c).firstOrNull{it.origin==origin}?.let{return it}
        val url=URL("https://raw.githubusercontent.com/acfatah/tanzil/052b515f3a24dfacbe4cafc3b89f0681a447f462/data/quran-uthmani.txt")
        val conn=url.openConnection() as HttpURLConnection;conn.connectTimeout=10000;conn.readTimeout=25000;conn.instanceFollowRedirects=false
        try{
            require(conn.responseCode==200){"Tanzil kaynağı HTTP "+conn.responseCode}
            val bytes=read(conn.inputStream,3_000_000)
            val text=String(bytes,Charsets.UTF_8)
            val verses=text.lineSequence().filter{it.matches(Regex("[0-9]+\\|[0-9]+\\|.+"))}.toList()
            require(verses.size==6236&&verses.first().startsWith("1|1|")&&verses.last().startsWith("114|6|")){"Kur'an veri bütünlüğü kontrolü başarısız."}
            val notice=c.assets.open("haybook/TANZIL_NOTICE.txt").bufferedReader().use{it.readText()}
            val exact=bytes+("\n\n"+notice).toByteArray(Charsets.UTF_8)
            val record=ingest(c,"Kur’an-ı Kerim • Arapça asıl.txt","txt",origin,exact.inputStream(),"Tanzil Project")
            tags(c,record.id,HayBookTags("Belirtilmemiş","Arapça","Din"))
            return record
        }finally{conn.disconnect()}
    }
    fun childBook(c:Context,s:ChildStory):HayBookRecord {
        require(s.text.isNotBlank())
        val origin="Storybooks #"+s.id
        val book=books(c).firstOrNull{it.origin==origin}?:ingest(c,s.title+".txt","txt",origin,s.text.byteInputStream(),s.author)
        tags(c,book.id,HayBookTags(s.age,"Türkçe",s.category));return book
    }
    fun exportTransfer(c:Context,b:HayBookRecord,u:Uri){
        val pos=position(c,b.id);val tag=tags(c,b.id)
        val meta=JSONObject().put("version",1).put("title",b.title).put("author",b.author).put("format",b.format).put("origin",b.origin).put("page",pos.page).put("offset",pos.offset).put("audio",pos.audio).put("age",tag.age).put("language",tag.language).put("genre",tag.genre)
        val marksArray=JSONArray();marks(c,b.id).take(2000).forEach{marksArray.put(JSONObject().put("p",it.page).put("o",it.offset).put("a",it.audio))}
        val notesArray=JSONArray();notes(c,b.id).take(1000).forEach{notesArray.put(JSONObject().put("p",it.page).put("o",it.offset).put("t",it.text.take(2000)))}
        meta.put("marks",marksArray).put("notes",notesArray).put("favorite",b.id in favorites(c))
        val bytes=meta.toString().toByteArray(Charsets.UTF_8);require(bytes.size<=4_000_000){"Notlar çok büyük."}
        val out=c.contentResolver.openOutputStream(u,"w")?:error("Aktarım dosyası açılamadı.")
        java.util.zip.ZipOutputStream(out).use{z->
            z.putNextEntry(java.util.zip.ZipEntry("haybook.json"));z.write(bytes);z.closeEntry()
            z.putNextEntry(java.util.zip.ZipEntry("book."+b.format));File(b.file).inputStream().use{copy(it,LIMIT,z)};z.closeEntry()
        }
    }
    fun importTransfer(c:Context,u:Uri):HayBookRecord{
        val input=c.contentResolver.openInputStream(u)?:error("Aktarım dosyası açılamadı.")
        return java.util.zip.ZipInputStream(input).use{z->
            require(z.nextEntry?.name=="haybook.json"){"Geçerli HayBook aktarımı değil."}
            val out=java.io.ByteArrayOutputStream();copy(z,4_000_000,out);val meta=JSONObject(out.toString("UTF-8"));z.closeEntry()
            require(meta.optInt("version")==1){"Aktarım sürümü desteklenmiyor."}
            val format=meta.optString("format");require(format in bookTypes+audioTypes)
            require(z.nextEntry?.name=="book."+format){"Kitap dosyası eksik."}
            val title=meta.optString("title","Kitap").take(160);val author=meta.optString("author").take(100)
            val nonClosing=object:java.io.FilterInputStream(z){override fun close(){}}
            val original=meta.optString("origin");val restoredOrigin=if(original.startsWith("Tanzil Quran Text")||original.startsWith("Elmalılı meal"))original.take(200)else "HayBook aktarımı";val record=ingest(c,title+"."+format,format,restoredOrigin,nonClosing,author)
            z.closeEntry()
            val total=if(isAudio(record))0 else load(record).count
            fun page(v:Int)=v.coerceIn(0,(total-1).coerceAtLeast(0))
            fun positionOf(v:JSONObject)=HayBookPosition(page(v.optInt("p")),v.optInt("o").coerceIn(0,12_000_000),v.optLong("a").coerceAtLeast(0))
            savePosition(c,record.id,HayBookPosition(page(meta.optInt("page")),meta.optInt("offset").coerceIn(0,12_000_000),meta.optLong("audio").coerceAtLeast(0)))
            val ma=meta.optJSONArray("marks")?:JSONArray();marks(c,record.id,(0 until minOf(ma.length(),2000)).mapNotNull{ma.optJSONObject(it)?.let(::positionOf)})
            val na=meta.optJSONArray("notes")?:JSONArray();notes(c,record.id,(0 until minOf(na.length(),1000)).mapNotNull{na.optJSONObject(it)?.let{n->HayBookNote(page(n.optInt("p")),n.optInt("o").coerceIn(0,12_000_000),n.optString("t").take(2000))}})
            tags(c,record.id,HayBookTags(meta.optString("age").takeIf{it in hayBookAges}?:"Belirtilmemiş",meta.optString("language").takeIf{it in hayBookLanguages}?:"Belirtilmemiş",meta.optString("genre").takeIf{it in hayBookGenres}?:"Belirtilmemiş"))
            if(meta.optBoolean("favorite"))favorites(c,favorites(c)+record.id)
            record
        }
    }
    fun importBook(c:Context,u:Uri):HayBookRecord{val n=name(c,u);if(n.endsWith(".haybook",true))return importTransfer(c,u);val ext=n.substringAfterLast('.',"").lowercase();val format=if(ext in bookTypes+audioTypes)ext else when(c.contentResolver.getType(u)){"application/pdf"->"pdf";"application/epub+zip"->"epub";"text/plain"->"txt";"application/x-fictionbook+xml"->"fb2";"application/vnd.comicbook+zip"->"cbz";"text/html"->"html";"application/xhtml+xml"->"xhtml";"text/markdown"->"md";"application/vnd.openxmlformats-officedocument.wordprocessingml.document"->"docx";"audio/mpeg"->"mp3";"audio/mp4"->"m4a";else->ext};return ingest(c,n,format,"Yerel dosya",c.contentResolver.openInputStream(u)?:error("Dosya açılamadı."))}
    fun downloadDrivingPdf(c:Context,source:DrivingSource):HayBookRecord{
        require(drivingOfficialUrl(source.url)&&URL(source.url).path.endsWith(".pdf",true)&&!URL(source.url).host.endsWith("kgm.gov.tr")){"Resmî PDF bağlantısı gerekli."}
        val origin="Ehliyet kaynağı • "+source.url
        books(c).firstOrNull{it.origin==origin}?.let{return it}
        val conn=URL(source.url).openConnection() as HttpURLConnection
        conn.connectTimeout=10000;conn.readTimeout=25000;conn.instanceFollowRedirects=false;conn.setRequestProperty("User-Agent","HayalOS HayBook/1.0")
        try{require(conn.responseCode==200){"Belge kaynağı HTTP "+conn.responseCode};require(conn.contentType.orEmpty().contains("pdf",true)||conn.contentType.orEmpty().contains("octet-stream",true)){"Kaynak PDF döndürmedi."};return ingest(c,source.title+".pdf","pdf",origin,conn.inputStream,"Resmî eğitim kaynağı")}finally{conn.disconnect()}
    }
    fun downloadTurkishStory(c:Context,title:String):HayBookRecord{
        require(title in listOf("Falaka","Diyet","Forsa","Yalnız Efe","And")){"Desteklenmeyen eser"}
        return downloadWiki(c,HayBookCatalog(-200-title.hashCode().ushr(1),title,"Ömer Seyfettin","Türkçe hikâye","tr",0,title))
    }
    fun catalogOrigin(b:HayBookCatalog)=if(b.wikiPage.isNotBlank())"Vikikaynak • "+b.wikiPage else "Gutenberg #"+b.id+" • "+b.language
    fun installed(c:Context,b:HayBookCatalog):HayBookRecord?=books(c).firstOrNull{it.origin==catalogOrigin(b)||(b.wikiPage.isBlank()&&it.origin=="Gutenberg #"+b.id)}
    fun coverUrl(b:HayBookCatalog):String?=if(b.wikiPage.isNotBlank())null else "https://www.gutenberg.org/cache/epub/"+b.id+"/pg"+b.id+".cover.medium.jpg"
    private fun openBookConnection(address:String):HttpURLConnection{
        var url=URL(address)
        repeat(6){
            require(url.protocol=="https"&&url.userInfo==null){"Yalnız güvenli HTTPS kitap bağlantıları kabul edilir."}
            val conn=url.openConnection() as HttpURLConnection
            conn.connectTimeout=15000;conn.readTimeout=45000;conn.instanceFollowRedirects=false
            conn.setRequestProperty("User-Agent","HayalOS HayBook/1.0 (https://github.com/yataypak/HayalOSLauncher)")
            val status=conn.responseCode
            if(status in setOf(301,302,303,307,308)){
                val loc=conn.getHeaderField("Location");conn.disconnect();require(!loc.isNullOrBlank()){"Geçersiz yönlendirme"};url=URL(url,loc)
            }else if(status==200)return conn
            else{conn.disconnect();error("Kitap kaynağı HTTP "+status)}
        }
        error("Çok fazla yönlendirme")
    }
    fun importUrl(c:Context,address:String):HayBookRecord{
        val conn=openBookConnection(address.trim())
        try{
            val mime=conn.contentType.orEmpty().substringBefore(';').lowercase()
            val name=runCatching{java.net.URLDecoder.decode(conn.url.path.substringAfterLast('/'),"UTF-8")}.getOrDefault("Kitap").ifBlank{"Kitap"}
            val ext=name.substringAfterLast('.', "").lowercase()
            val format=if(ext in bookTypes+audioTypes)ext else when(mime){
                "application/pdf"->"pdf";"application/epub+zip"->"epub";"text/plain"->"txt";"text/html"->"html";"application/xhtml+xml"->"xhtml";"text/markdown"->"md";"application/x-fictionbook+xml"->"fb2";"application/vnd.openxmlformats-officedocument.wordprocessingml.document"->"docx";"audio/mpeg"->"mp3";else->error("Doğrudan kitap dosyası bağlantısı gerekli: "+mime)
            }
            return ingest(c,if(ext==format)name else name+"."+format,format,"Kullanıcı HTTPS bağlantısı",conn.inputStream)
        }finally{conn.disconnect()}
    }
    fun downloadWiki(c:Context,b:HayBookCatalog):HayBookRecord{
        installed(c,b)?.let{return it}
        val encoded=java.net.URLEncoder.encode(b.wikiPage,"UTF-8")
        val conn=openBookConnection("https://ws-export.wmcloud.org/?lang=tr&format=epub-3&page="+encoded)
        try{
            val bytes=read(conn.inputStream,40_000_000)
            require(bytes.size>1000&&bytes[0]==80.toByte()&&bytes[1]==75.toByte()){"Tam EPUB dosyası alınamadı"}
            val record=ingest(c,b.title+".epub","epub",catalogOrigin(b),bytes.inputStream(),b.author)
            val minimum=runCatching{val plan=JSONArray(c.assets.open("haybook/starter_plan.json").bufferedReader().use{it.readText()});(0 until plan.length()).map{plan.getJSONObject(it)}.firstOrNull{it.optString("wikiPage")==b.wikiPage}?.optInt("minChars",3000)?:3000}.getOrDefault(3000)
            if(load(record).pages.sumOf{it.length}<minimum){removeRecord(c,record);error("Kaynak kısa veya eksik metin içeriyor.")}
            tags(c,record.id,HayBookTags("Belirtilmemiş","Türkçe",b.category))
            return record
        }finally{conn.disconnect()}
    }
    @Synchronized private fun removeRecord(c:Context,b:HayBookRecord){
        val a=JSONArray();books(c).filterNot{it.id==b.id}.forEach{a.put(JSONObject().put("id",it.id).put("title",it.title).put("author",it.author).put("format",it.format).put("file",it.file).put("cover",it.cover).put("origin",it.origin))}
        prefs(c).edit().putString("books",a.toString()).putStringSet("favorites",favorites(c)-b.id).apply()
        File(b.file).delete();if(b.cover.isNotBlank())File(b.cover).delete()
    }
    fun removeDemoBooks(c:Context){books(c).filter{it.id=="haybook_sample"||it.origin.startsWith("HayBook özgün kısa masal")}.forEach{removeRecord(c,it)}}
    fun installBundled(c:Context):Int{
        val a=runCatching{JSONArray(c.assets.open("haybook/starter/manifest.json").bufferedReader().use{it.readText()})}.getOrElse{return 0}
        var count=0
        for(i in 0 until a.length()){
            val j=a.getJSONObject(i);val id=j.getInt("id")
            val b=HayBookCatalog(id,j.getString("title"),j.getString("author"),j.getString("category"),j.optString("language","en"),0,j.optString("wikiPage"))
            if(installed(c,b)!=null){count++;continue}
            runCatching{
                val file=j.getString("file");require(file.matches(Regex("[A-Za-z0-9_.-]+")))
                val bytes=c.assets.open("haybook/starter/"+file).use{read(it,40_000_000)}
                val digest=java.security.MessageDigest.getInstance("SHA-256").digest(bytes).joinToString(""){"%02x".format(it)}
                require(digest==j.getString("sha256")){"Hazır kitap bütünlük hatası"}
                val format=file.substringAfterLast('.')
                val record=ingest(c,b.title+"."+format,format,catalogOrigin(b),bytes.inputStream(),b.author)
                tags(c,record.id,HayBookTags("Belirtilmemiş",if(b.language=="tr")"Türkçe" else "İngilizce",b.category))
                count++
            }
        }
        return count
    }
    fun saveExtracted(c:Context,original:HayBookRecord,text:String):HayBookRecord{
        val origin="HayBook çıkarılmış metin • "+original.id
        books(c).firstOrNull{it.origin==origin}?.let{return it}
        val note="Metin çıkarımı / Latin OCR. Özgün dosya korunmuştur; tanınamayan sayfalar işaretlenmiştir.\n\n"
        val record=ingest(c,original.title+" (Okunabilir metin).txt","txt",origin,(note+text).byteInputStream(Charsets.UTF_8),original.author)
        tags(c,record.id,tags(c,original.id));return record
    }
    fun saveTranslation(c:Context,original:HayBookRecord,text:String,first:Int=0,last:Int=-1):HayBookRecord{
        val range=if(last<0)"" else " • "+(first+1)+"-"+(last+1)
        val origin="HayBook otomatik Türkçe çeviri • "+original.id+range
        books(c).firstOrNull{it.origin==origin}?.let{return it}
        val suffix=if(range.isBlank())"Türkçe çeviri" else "Türkçe çeviri, sayfa "+(first+1)+"-"+(last+1)
        val record=ingest(c,original.title+" ("+suffix+").txt","txt",origin,text.byteInputStream(Charsets.UTF_8),original.author)
        val t=tags(c,original.id);tags(c,record.id,t.copy(language="Türkçe"));return record
    }
    fun turkishEdition(c:Context,original:HayBookRecord):HayBookRecord?{
        if(original.origin.startsWith("Tanzil Quran Text"))return books(c).firstOrNull{it.origin.startsWith("Elmalılı meal")}
        fun normalized(v:String)=normalizeHayVoice(v.replace(Regex("\\s*\\((Türkçe|İngilizce|[a-z]{2,3})\\)\\s*$",RegexOption.IGNORE_CASE),""))
        val title=normalized(original.title);val author=normalized(original.author)
        return books(c).firstOrNull{it.id!=original.id&&tags(c,it.id).language=="Türkçe"&&!it.origin.startsWith("HayBook otomatik Türkçe çeviri")&&title.isNotBlank()&&author.isNotBlank()&&normalized(it.title)==title&&normalized(it.author)==author}
            ?:books(c).firstOrNull{it.origin=="HayBook otomatik Türkçe çeviri • "+original.id}
    }
    fun turkishCatalogEdition(c:Context,original:HayBookRecord,catalog:List<HayBookCatalog>):HayBookCatalog?{
        val source=catalog.firstOrNull{catalogOrigin(it)==original.origin||original.origin=="Gutenberg #"+it.id}
        fun norm(v:String)=normalizeHayVoice(v.replace(Regex("\\s*\\((Türkçe|İngilizce|[a-z]{2,3})\\)\\s*$",RegexOption.IGNORE_CASE),""))
        val title=norm(source?.title?:original.title);val author=norm(source?.author?:original.author)
        if(title.isBlank()||author.isBlank())return null
        return catalog.firstOrNull{it.language=="tr"&&norm(it.title)==title&&norm(it.author)==author}
    }
    fun download(c:Context,b:HayBookCatalog):HayBookRecord{if(b.wikiPage.isNotBlank())return downloadWiki(c,b);val origin="Gutenberg #"+b.id+" • "+b.language;books(c).firstOrNull{it.origin==origin || it.origin=="Gutenberg #"+b.id}?.let{return it};val url=URL("https://www.gutenberg.org/cache/epub/"+b.id+"/pg"+b.id+".txt");val conn=url.openConnection() as HttpURLConnection;conn.connectTimeout=10000;conn.readTimeout=20000;conn.instanceFollowRedirects=false;conn.setRequestProperty("User-Agent","HayalOS HayBook/1.0");try{require(conn.responseCode==200){"Kitap kaynağı HTTP "+conn.responseCode};val record=ingest(c,b.title+(if(b.language=="tr")" (Türkçe).txt" else if(b.language=="en")" (İngilizce).txt" else " ("+b.language+").txt"),"txt",origin,read(conn.inputStream).let{bytes->val raw=String(bytes,Charsets.UTF_8);require(raw.contains(Regex("\\*\\*\\* END OF (THE |THIS )?PROJECT GUTENBERG",RegexOption.IGNORE_CASE))&&raw.length>3000){"Eksik veya geçersiz Gutenberg metni"};bytes.inputStream()},b.author);tags(c,record.id,HayBookTags("Belirtilmemiş",if(b.language=="tr")"Türkçe" else if(b.language=="en")"İngilizce" else "Diğer",b.category));return runCatching{val cover=File(root(c),record.id+".jpg");val imageUrl=URL("https://www.gutenberg.org/cache/epub/"+b.id+"/pg"+b.id+".cover.medium.jpg");val imageConn=imageUrl.openConnection() as HttpURLConnection;imageConn.connectTimeout=6000;imageConn.readTimeout=8000;imageConn.instanceFollowRedirects=false;try{require(imageConn.responseCode==200);val bmp=decode(read(imageConn.inputStream,2_000_000),800)?:error("Kapak okunamadı");try{cover.outputStream().use{bmp.compress(Bitmap.CompressFormat.JPEG,85,it)}}finally{bmp.recycle()};record.copy(cover=cover.absolutePath).also{add(c,it)}}finally{imageConn.disconnect()}}.getOrDefault(record)}finally{conn.disconnect()}}
    @Synchronized fun ensureStarterStories(c:Context){
        val stories=listOf(
            Triple("Minik Tilki ve Yıldız","HayBook • Özgün kısa masal","Minik tilki her akşam gökyüzündeki en parlak yıldızı selamlardı. Bir gece bulutlar yıldızı saklayınca onun kaybolduğunu sandı. Bilge baykuş, yıldızın bulutların ardında olduğunu anlattı. Tilki sabırla bekledi. Rüzgâr bulutları uzaklaştırınca yıldız yeniden parladı. O gece tilki, göremediğimiz şeylerin her zaman kaybolmadığını öğrendi."),
            Triple("Kayıp Renkler Bahçesi","HayBook • Özgün kısa masal","Bir sabah bahçedeki çiçekler renklerini kaybetmiş gibi solgun görünüyordu. Elif, toprağın kuru olduğunu fark etti. Arkadaşlarıyla birlikte çiçekleri suladı, dökülen yaprakları temizledi ve tohum ekti. Günler sonra bahçe kırmızı, sarı ve mor çiçeklerle doldu. Elif, güzelliklerin küçük ama düzenli emeklerle büyüdüğünü anladı."),
            Triple("Uykucu Bulut","HayBook • Özgün kısa masal","Küçük bir bulut bütün gün gökyüzünde dolaşmıştı. Akşam olunca ay ona yumuşacık bir ışık gönderdi. Bulut, rüzgâra artık dinlenmek istediğini söyledi. Rüzgâr usulca esti, bulut tepenin ardına süzüldü. Aşağıdaki çocuklar gözlerini kapatırken bulut da yıldızların yanında uykuya daldı."),
            Triple("Deniz Fenerinin Dostları","HayBook • Özgün kısa masal","Kıyıdaki deniz feneri, bir gece sis yüzünden görünmeyen küçük tekneye yol gösterdi. Teknedeki kardeşler ışığı takip ederek güvenli limana ulaştı. Ertesi gün fenerin bekçisine teşekkür etmek için bir resim yaptılar. Bekçi gülümsedi: Işığın görevi yol göstermektir, dedi. Kardeşler de birbirlerine yardım ettiklerinde küçük birer deniz feneri olabileceklerini düşündüler."),
            Triple("Sabırlı Tohum","HayBook • Özgün kısa masal","Zeynep bir saksıya küçücük bir tohum ekti. Her sabah toprağa bakıyor ama hiçbir şey göremiyordu. Dedesi ona köklerin önce toprağın altında büyüdüğünü anlattı. Zeynep suyunu verdi, ışığını kontrol etti ve bekledi. Bir sabah iki yeşil yaprak belirdi. Zeynep sevindi. O günden sonra öğrenmenin de bir tohum gibi zaman istediğini hiç unutmadı.")
        )
        val existing=books(c).map{it.origin}.toSet()
        stories.forEachIndexed{i,(title,author,body)->
            val origin="HayBook özgün kısa masal #"+(i+1)
            if(origin !in existing){
                val record=ingest(c,title+".txt","txt",origin,(title+"\n\n"+body+"\n\nSON").byteInputStream(),author)
                tags(c,record.id,HayBookTags("Belirtilmemiş","Türkçe","Çocuk ve masal"))
            }
        }
    }
    @Synchronized fun ensureSample(c:Context):HayBookRecord{books(c).firstOrNull{it.id=="haybook_sample"}?.let{return it};val f=File(root(c),"sample.txt");f.writeText("""İstanbul'da Bir Sabah

Bölüm 1 • Şehrin Uyanışı

İstanbul, her sabah olduğu gibi o gün de usulca uyanıyordu. Boğaz'ın üzerinden yükselen ince sis, şehrin siluetini yumuşak bir örtü gibi sararken martıların sesleri sokaklara yeniden hayat veriyordu.

Ali, pencerenin önünde bir süre sessizce durdu. Karşı kıyıdan yükselen güneş, suların üzerinde altın bir yol açıyordu. Sokağa çıktığında taş kaldırımların ıslak parıltısı dikkatini çekti. Fırından yayılan taze ekmek kokusuna çayın sıcak buharı karışıyordu.

Bölüm 2 • Vapur Yolculuğu

İskeleye yürürken cebindeki küçük defteri çıkardı. Dünkü notunun yanına bugünün tarihini ekledi. Vapurun güvertesinde rüzgâr sayfaların kenarını hafifçe kaldırdı. Deniz ile gökyüzü arasında uzanan bu kısa yolculuk onun için şehrin en güzel armağanlarından biriydi.

Karşı kıyıya yaklaştıkça eski binalar, kubbeler ve dar sokaklar daha belirgin hâle geldi. Ali her birinin içinde anlatılmayı bekleyen bir hikâye olduğunu düşündü.

Bölüm 3 • Yeni Bir Sayfa

Kütüphanenin kapısını açtığında ahşap rafların tanıdık kokusu onu karşıladı. Pencereden gelen ışık kitapların sırtlarına vuruyordu. Sessizce bir kitap seçip okuma köşesine geçti.

Bazen bir yolculuk için uzaklara gitmek gerekmiyordu. Bir kitabın yaprağını çevirmek, yeni bir dünyanın kapısını açmak için yeterliydi.

HayBook için oluşturulmuş özgün örnek öykü.""");return HayBookRecord("haybook_sample","İstanbul'da Bir Sabah","HayBook • Özgün örnek","txt",f.absolutePath,origin="HayBook örnek metni").also{add(c,it)}}
}
