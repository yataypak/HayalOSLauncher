package com.hayalos.launcher

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.work.*
import kotlinx.coroutines.*
import java.util.concurrent.TimeUnit

/** Persistent, user-authorized, single HLS recording plan. Android may defer scheduled work. */
internal object HayTvScheduledRecording {
    private const val NAME="haytv_scheduled_recording_v1"
    private fun prefs(ctx:Context)=ctx.getSharedPreferences(NAME,Context.MODE_PRIVATE)
    fun status(ctx:Context)=prefs(ctx).getString("status","Planlanmış kayıt yok").orEmpty()
    fun active(ctx:Context):Boolean {
        val p=prefs(ctx);return p.getBoolean("active",false)&&p.getLong("end",0L)>System.currentTimeMillis()
    }
    @Synchronized fun schedule(ctx:Context,sourceId:String,itemId:String,title:String,start:Long,end:Long):Boolean {
        if(active(ctx)||sourceId.isBlank()||itemId.isBlank()||end-start !in 60000L..7200000L||end<=System.currentTimeMillis())return false
        val request=OneTimeWorkRequestBuilder<HayTvScheduledRecordingWorker>()
            .setInitialDelay((start-System.currentTimeMillis()).coerceAtLeast(0L),TimeUnit.MILLISECONDS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setInputData(workDataOf("source" to sourceId,"item" to itemId,"start" to start,"end" to end))
            .build()
        val p=prefs(ctx)
        if(!p.edit().putString("id",request.id.toString()).putLong("end",end).putBoolean("active",true)
                .putString("status","Planlandı: "+title.take(100)+" • "+java.text.DateFormat.getDateTimeInstance().format(java.util.Date(start))).commit())return false
        return try {
            WorkManager.getInstance(ctx).enqueueUniqueWork(NAME,ExistingWorkPolicy.REPLACE,request)
            true
        }catch(_:Exception){finish(ctx,request.id.toString(),"Kayıt planı oluşturulamadı");false}
    }
    @Synchronized fun cancel(ctx:Context){
        prefs(ctx).edit().putBoolean("active",false).remove("id").putString("status","Kayıt planı iptal edildi").apply()
        WorkManager.getInstance(ctx).cancelUniqueWork(NAME)
    }
    @Synchronized fun update(ctx:Context,id:String,message:String){
        if(prefs(ctx).getString("id","")==id)prefs(ctx).edit().putString("status",message).apply()
    }
    @Synchronized fun finish(ctx:Context,id:String,message:String){
        if(prefs(ctx).getString("id","")==id)prefs(ctx).edit().putBoolean("active",false).putString("status",message).apply()
    }
    fun owns(ctx:Context,id:String)=prefs(ctx).getString("id","")==id
}

class HayTvScheduledRecordingWorker(ctx:Context,params:WorkerParameters):CoroutineWorker(ctx,params){
    private fun foreground(title:String):ForegroundInfo{
        val manager=applicationContext.getSystemService(NotificationManager::class.java)
        val channel="haytv_recording"
        manager.createNotificationChannel(NotificationChannel(channel,"HayPlayer kayıtları",NotificationManager.IMPORTANCE_LOW))
        val cancel=WorkManager.getInstance(applicationContext).createCancelPendingIntent(id)
        val notification=Notification.Builder(applicationContext,channel)
            .setSmallIcon(android.R.drawable.ic_media_play).setContentTitle("HayPlayer • Zamanlı kayıt")
            .setContentText(title.take(120)).setOngoing(true)
            .addAction(Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(applicationContext,android.R.drawable.ic_menu_close_clear_cancel),"Kaydı iptal et",cancel).build()).build()
        return if(Build.VERSION.SDK_INT>=29)ForegroundInfo(7431,notification,ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)else ForegroundInfo(7431,notification)
    }
    override suspend fun doWork():Result=withContext(Dispatchers.IO){
        val ctx=applicationContext;val plan=id.toString()
        if(!HayTvScheduledRecording.owns(ctx,plan))return@withContext Result.failure()
        val sourceId=inputData.getString("source").orEmpty()
        val itemId=inputData.getString("item").orEmpty()
        val end=inputData.getLong("end",0L)
        var message="Kayıt tamamlandı; Kayıtlarım bölümünü kontrol et."
        try {
            require(end-System.currentTimeMillis()>=1000L){"Kayıt zamanı geçti."}
            val source=(IptvVault.load(ctx)+HAYALOS_BUILTIN_IPTV_SOURCES).firstOrNull{it.id==sourceId}?:error("Kayıt kaynağı artık mevcut değil.")
            require(source.type!="stalker"){"Oturum gerektiren portal kaydı arka planda desteklenmiyor."}
            require(sourceId+"|"+itemId !in ctx.getSharedPreferences("haytv_player",Context.MODE_PRIVATE).getStringSet("locked_channels",emptySet()).orEmpty()){"Kanal ebeveyn kilidiyle korunuyor."}
            setForeground(foreground("Yayın kaynağı hazırlanıyor"))
            val entry=loadHayTvEntries(ctx,source,preferCache=false).firstOrNull{it.id==itemId&&it.kind=="live"&&!hayRadioKind(it.kind,it.group,sourceId,source.type,it.streamUrl)}?:error("Canlı yayın bulunamadı.")
            val url=entry.streamUrl
            require(url.startsWith("http://",true)||url.startsWith("https://",true)){"HTTP(S) yayın gerekli."}
            require(source.type=="hls"||entry.versionLabel.equals("HLS",true)||url.substringBefore('?').endsWith(".m3u8",true)){"Yalnızca şifresiz HLS kaydı desteklenir."}
            require(HayTvScheduledRecording.owns(ctx,plan))
            val remaining=end-System.currentTimeMillis()
            require(remaining>=1000L){"Kayıt zamanı geçti."}
            val limit=((remaining+999L)/1000L).toInt().coerceIn(1,7200)
            setForeground(foreground(entry.name))
            HayTvScheduledRecording.update(ctx,plan,"Kayıt devam ediyor: "+entry.name.take(100))
            val before=HayTvRecordings.list(ctx).map{it.id}.toSet()
            val control=HayTvRecordingControl()
            coroutineScope{
                val timer=launch{delay(remaining);control.stopRequested=true}
                try{HayTvLocalTimeshift(ctx,url,source,maxWindowSeconds=limit,maxBytes=2L*1024*1024*1024,recordingTitle=entry.name,recordingControl=control).record{}}
                finally{timer.cancel()}
            }
            require(HayTvRecordings.list(ctx).any{it.id !in before}){"Kaydedilebilen yayın bölümü bulunamadı."}
            Result.success()
        }catch(cancel:CancellationException){message="Kayıt iptal edildi; varsa kaydedilen bölümler korunur.";throw cancel}
        catch(e:Exception){message="Kayıt durdu: "+(e.message?.takeIf{!it.contains("http",true)}?.take(140)?:"Yayın veya cihaz hatası");Result.failure()}
        finally{HayTvScheduledRecording.finish(ctx,plan,message)}
    }
}
