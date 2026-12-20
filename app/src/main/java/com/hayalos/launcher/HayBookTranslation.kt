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
    suspend fun translate(ctx:Context,book:HayBookRecord,language:String,onProgress:suspend (Int,Int)->Unit):HayBookRecord = withContext(Dispatchers.IO){
        val source=TranslateLanguage.fromLanguageTag(language.substringBefore('-'))?:error("Bu kaynak dil çevrimdışı çeviride desteklenmiyor.")
        require(source!=TranslateLanguage.TURKISH){"Kitap zaten Türkçe."}
        val content=HayBookLibrary.load(book)
        require(content.pages.isNotEmpty()){"Bu kitapta çıkarılabilir metin yok. Taranmış PDF ve çizgi romanlar için önce OCR gerekir."}
        val client=Translation.getClient(TranslatorOptions.Builder().setSourceLanguage(source).setTargetLanguage(TranslateLanguage.TURKISH).build())
        try{
            onProgress(0,content.pages.size)
            Tasks.await(client.downloadModelIfNeeded())
            val output=StringBuilder()
            output.append(book.title).append("\n").append(book.author).append("\n\nOtomatik Türkçe çeviri; kaynak baskı korunmuştur.\n\n")
            content.pages.forEachIndexed{i,page->
                coroutineContext.ensureActive()
                val translated=Tasks.await(client.translate(page))
                require(translated.isNotBlank()){"Çeviri boş döndü: "+(i+1)}
                output.append(translated).append("\n\n")
                onProgress(i+1,content.pages.size)
            }
            coroutineContext.ensureActive()
            HayBookLibrary.saveTranslation(ctx,book,output.toString())
        }finally{client.close()}
    }
}
