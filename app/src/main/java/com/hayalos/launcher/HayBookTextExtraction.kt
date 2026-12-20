package com.hayalos.launcher

import android.content.Context
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.coroutineContext

/** Text extraction is opt-in: preserves the original PDF/CBZ and never uploads images. */
internal object HayBookTextExtraction {
    suspend fun pages(ctx:Context,book:HayBookRecord,allowLatinOcr:Boolean,onProgress:suspend (Int,Int)->Unit):List<String> = withContext(Dispatchers.IO) {
        val original=HayBookLibrary.load(book)
        if(original.pages.isNotEmpty())return@withContext original.pages
        require(book.format=="pdf"||book.format=="cbz"){"Bu dosyadan metin çıkarılamıyor."}
        val output=mutableListOf<String>()
        var recognized=0
        var size=0
        val recognizer=if(allowLatinOcr)TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)else null
        try {
            suspend fun append(index:Int,embedded:String) {
                coroutineContext.ensureActive()
                var text=embedded.trim()
                if(text.isBlank()&&recognizer!=null){
                    val bitmap=HayBookLibrary.image(book,original,index)?:error("Sayfa açılamadı: "+(index+1))
                    try{text=Tasks.await(recognizer.process(InputImage.fromBitmap(bitmap,0))).text.trim()}
                    finally{bitmap.recycle()}
                }
                if(text.isNotBlank())recognized++
                size+=text.toByteArray(Charsets.UTF_8).size
                require(size<=10*1024*1024){"Metin boyutu sınırı aşıldı; eksik kitap kaydedilmedi."}
                output+=HayBookLibrary.paginate("Sayfa "+(index+1)+"\n\n"+text.ifBlank{"[Bu sayfada metin tanınamadı.]"})
                onProgress(index+1,original.count)
            }
            if(book.format=="pdf"){
                PDFBoxResourceLoader.init(ctx.applicationContext)
                PDDocument.load(File(book.file),MemoryUsageSetting.setupTempFileOnly()).use{pdf->
                    val stripper=PDFTextStripper().apply{sortByPosition=true}
                    for(i in 0 until pdf.numberOfPages){
                        coroutineContext.ensureActive()
                        stripper.startPage=i+1;stripper.endPage=i+1
                        append(i,stripper.getText(pdf))
                    }
                }
            }else{
                require(allowLatinOcr){"Görsel kitap için Latin alfabesi OCR seçilmelidir."}
                for(i in 0 until original.count)append(i,"")
            }
            require(recognized>0){"Okunabilir metin bulunamadı. Görselin kalitesini ve yazı dilini kontrol et."}
            output
        }finally{recognizer?.close()}
    }

    suspend fun createReadableCopy(ctx:Context,book:HayBookRecord,onProgress:suspend (Int,Int)->Unit):HayBookRecord {
        val text=pages(ctx,book,true,onProgress).joinToString("\n\n")
        return withContext(Dispatchers.IO){HayBookLibrary.saveExtracted(ctx,book,text)}
    }
}
