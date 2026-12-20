package com.hayalos.launcher

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL
import kotlin.coroutines.coroutineContext

/** The publisher's documented 2.0.4 Turkish DFKI engine, not a browser link. */
internal object HayBookVoiceDownload {
    private const val version="2.0.4"
    suspend fun download(ctx:Context,onProgress:suspend (Int)->Unit):File=withContext(Dispatchers.IO){
        val abi=Build.SUPPORTED_ABIS.firstOrNull{it in listOf("arm64-v8a","armeabi-v7a","x86_64","x86")}
            ?:error("Bu cihaz mimarisi için Türkçe ses motoru bulunamadı.")
        val filename="sherpa-onnx-$version-$abi-tur-tts-engine-vits-piper-tr_TR-dfki-medium.apk"
        val url=URL("https://huggingface.co/csukuangfj2/sherpa-onnx-apk/resolve/main/tts-engine-new/$version/$filename")
        val target=File(File(ctx.cacheDir,"components").apply{mkdirs()},filename)
        val tmp=File(target.parentFile,filename+".part")
        val conn=url.openConnection() as java.net.HttpURLConnection
        conn.connectTimeout=20000;conn.readTimeout=40000;conn.instanceFollowRedirects=true
        try{
            require(conn.responseCode==200&&conn.url.protocol=="https"){"Ses paketi indirilemedi (HTTP "+conn.responseCode+")"}
            val total=conn.contentLengthLong
            require(total<250L*1024*1024){"Ses paketi çok büyük."}
            var count=0L;var last=-2
            conn.inputStream.use{input->tmp.outputStream().use{out->
                val buf=ByteArray(65536)
                while(true){coroutineContext.ensureActive();val n=input.read(buf);if(n<0)break;count+=n;require(count<=250L*1024*1024);out.write(buf,0,n)
                    val progress=if(total>0)(count*100/total).toInt().coerceIn(0,100) else -1
                    if(progress!=last){last=progress;onProgress(progress)}
                }
            }}
            require(count>0&&(total<0||total==count)){"Ses paketi eksik indirildi."}
            @Suppress("DEPRECATION")
            val info=ctx.packageManager.getPackageArchiveInfo(tmp.absolutePath,PackageManager.GET_SERVICES)
            require(info!=null&&info.packageName.startsWith("com.k2fsa.sherpa.onnx.tts.engine")){"Beklenen Sherpa Türkçe ses motoru doğrulanamadı."}
            require(info.services.orEmpty().any{it.permission=="android.permission.BIND_TEXT_SERVICE" || it.name.contains("Tts",true) || it.name.contains("Speech",true)}){"APK içinde ses hizmeti bulunamadı."}
            if(target.exists())target.delete()
            require(tmp.renameTo(target)){"Ses paketi kaydedilemedi."}
            target
        }finally{conn.disconnect();tmp.delete()}
    }
    fun install(ctx:Context,file:File){
        require(file.isFile)
        val uri=FileProvider.getUriForFile(ctx,ctx.packageName+".components",file)
        ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
