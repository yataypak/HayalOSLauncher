package com.hayalos.launcher

import android.content.Context
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

internal object HayBookTranslation {
    suspend fun prepareLanguages(codes:List<String>,onProgress:suspend (Int,Int,String)->Unit)=withContext(Dispatchers.IO){
        val sources=codes.distinct().filter{it!="tr"&&TranslateLanguage.fromLanguageTag(it)!=null}
        val failures=mutableListOf<String>()
        sources.forEachIndexed{i,code->
            coroutineContext.ensureActive()
            onProgress(i,sources.size,code)
            val client=Translation.getClient(TranslatorOptions.Builder().setSourceLanguage(code).setTargetLanguage(TranslateLanguage.TURKISH).build())
            try{Tasks.await(client.downloadModelIfNeeded(com.google.mlkit.common.model.DownloadConditions.Builder().requireWifi().build()))}
            catch(e:Exception){failures+=code}
            finally{client.close()}
        }
        onProgress(sources.size,sources.size,"")
        failures.toList()
    }

    suspend fun translate(ctx:Context,book:HayBookRecord,language:String,firstPage:Int=0,lastPage:Int=-1,onProgress:suspend (Int,Int)->Unit):HayBookRecord = withContext(Dispatchers.IO){
        val source=TranslateLanguage.fromLanguageTag(language.substringBefore('-'))?:error("Bu kaynak dil çevrimdışı çeviride desteklenmiyor.")
        require(source!=TranslateLanguage.TURKISH){"Kitap zaten Türkçe."}
        val content=HayBookLibrary.load(book)
        require(content.pages.isNotEmpty()){"Bu kitapta çıkarılabilir metin yok. Taranmış PDF ve çizgi romanlar için önce OCR gerekir."}
        val first=firstPage.coerceIn(0,content.pages.lastIndex)
        val last=if(lastPage<0)content.pages.lastIndex else lastPage.coerceIn(first,content.pages.lastIndex)
        val selected=content.pages.subList(first,last+1)
        val client=Translation.getClient(TranslatorOptions.Builder().setSourceLanguage(source).setTargetLanguage(TranslateLanguage.TURKISH).build())
        try{
            onProgress(0,selected.size)
            Tasks.await(client.downloadModelIfNeeded())
            val output=StringBuilder()
            output.append(book.title).append("\n").append(book.author).append("\n\nOtomatik Türkçe çeviri; kaynak baskı korunmuştur.\n\n")
            selected.forEachIndexed{i,page->
                coroutineContext.ensureActive()
                val translated=Tasks.await(client.translate(page))
                require(translated.isNotBlank()){"Çeviri boş döndü: "+(i+1)}
                output.append("Kaynak sayfa ").append(first+i+1).append("\n").append(translated).append("\n\n")
                onProgress(i+1,selected.size)
            }
            coroutineContext.ensureActive()
            HayBookLibrary.saveTranslation(ctx,book,output.toString(),first,if(first==0&&last==content.pages.lastIndex)-1 else last)
        }finally{client.close()}
    }
}
