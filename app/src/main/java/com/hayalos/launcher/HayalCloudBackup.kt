package com.hayalos.launcher

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.work.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.security.KeyStore
import java.security.SecureRandom
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** User-selected Storage Access Framework directory; cloud sync belongs to its document provider. */
internal object HayalCloudBackup {
    private const val PREF = "hayalos_cloud_backup"
    private const val ALIAS = "hayalos_cloud_backup_secret_v1"
    private const val PERIODIC = "hayalos_cloud_backup_periodic"
    private const val MANUAL = "hayalos_cloud_backup_manual"
    private const val FORMAT = "HayalOS-encrypted-backup-v1"
    private const val MAX = 5 * 1024 * 1024
    const val MAX_FILE = 8 * 1024 * 1024
    private fun prefs(ctx:Context)=ctx.getSharedPreferences(PREF,Context.MODE_PRIVATE)
    private fun b64(bytes:ByteArray)=Base64.encodeToString(bytes,Base64.NO_WRAP)
    private fun un64(value:String)=Base64.decode(value,Base64.NO_WRAP)
    private fun key():SecretKey {
        val ks=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
        (ks.getKey(ALIAS,null) as? SecretKey)?.let{return it}
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore").apply{
            init(KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build())
        }.generateKey()
    }
    private fun wrap(password:String):String {
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE,key())
        return b64(cipher.iv)+":"+b64(cipher.doFinal(password.toByteArray(Charsets.UTF_8)))
    }
    private fun unwrap(value:String):String {
        val parts=value.split(':',limit=2);require(parts.size==2)
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,un64(parts[0])))
        return String(cipher.doFinal(un64(parts[1])),Charsets.UTF_8)
    }
    private fun derive(password:String,salt:ByteArray):SecretKey {
        val spec=PBEKeySpec(password.toCharArray(),salt,210000,256)
        return try{SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded,"AES")}finally{spec.clearPassword()}
    }
    private fun encrypt(data:String,password:String):String {
        val bytes=data.toByteArray(Charsets.UTF_8);require(bytes.size<=MAX){"Yedek 5 MB sınırını aşıyor."}
        val salt=ByteArray(16).also{SecureRandom().nextBytes(it)}
        val nonce=ByteArray(12).also{SecureRandom().nextBytes(it)}
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE,derive(password,salt),GCMParameterSpec(128,nonce))
        cipher.updateAAD(FORMAT.toByteArray(Charsets.UTF_8))
        return JSONObject().put("format",FORMAT).put("salt",b64(salt)).put("nonce",b64(nonce)).put("data",b64(cipher.doFinal(bytes))).toString()
    }
    fun encrypted(data:String)=runCatching{JSONObject(data).optString("format")==FORMAT}.getOrDefault(false)
    fun decrypt(data:String,password:String):String {
        require(data.length<=MAX_FILE)
        val root=JSONObject(data);require(root.getString("format")==FORMAT)
        val salt=un64(root.getString("salt"));val nonce=un64(root.getString("nonce"))
        require(salt.size==16&&nonce.size==12)
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE,derive(password,salt),GCMParameterSpec(128,nonce))
        cipher.updateAAD(FORMAT.toByteArray(Charsets.UTF_8))
        val decoded=cipher.doFinal(un64(root.getString("data")));require(decoded.size<=MAX)
        return String(decoded,Charsets.UTF_8)
    }
    fun readBounded(ctx:Context,uri:Uri):String {
        val stream=ctx.contentResolver.openInputStream(uri)?:error("Dosya okunamadı.")
        return stream.use{
            val out=java.io.ByteArrayOutputStream();val buffer=ByteArray(8192)
            while(true){val n=it.read(buffer);if(n<0)break;require(out.size()+n<=MAX_FILE){"Yedek dosyası çok büyük."};out.write(buffer,0,n)}
            out.toString("UTF-8")
        }
    }
    fun enabled(ctx:Context)=prefs(ctx).getBoolean("enabled",false)
    fun interval(ctx:Context)=prefs(ctx).getLong("days",1L).coerceIn(1L,7L)
    fun status(ctx:Context):String {
        val p=prefs(ctx);val last=p.getLong("last",0L)
        val time=if(last==0L)"Henüz başarılı yedek yok" else java.text.DateFormat.getDateTimeInstance().format(java.util.Date(last))
        return time+" • "+p.getString("status","Hazır").orEmpty()
    }
    fun history(ctx:Context)=prefs(ctx).getString("history","").orEmpty().lines().filter{it.isNotBlank()}
    @Synchronized fun configure(ctx:Context,uri:Uri,password:String) {
        require(password.length>=10){"En az 10 karakterli yedek parolası gerekli."}
        require(DocumentsContract.isTreeUri(uri))
        val secret=wrap(password)
        ctx.contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        require(ctx.contentResolver.persistedUriPermissions.any{it.uri==uri&&it.isWritePermission})
        val p=prefs(ctx)
        require(p.edit().putString("tree",uri.toString()).putString("secret",secret).putBoolean("enabled",true).putString("status","Planlandı").commit())
        schedule(ctx);now(ctx)
    }
    fun setInterval(ctx:Context) {
        prefs(ctx).edit().putLong("days",if(interval(ctx)==1L)7L else 1L).apply()
        if(enabled(ctx))schedule(ctx)
    }
    private fun schedule(ctx:Context) {
        val request=PeriodicWorkRequestBuilder<HayalCloudBackupWorker>(interval(ctx),TimeUnit.DAYS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(PERIODIC,ExistingPeriodicWorkPolicy.UPDATE,request)
    }
    fun now(ctx:Context) {
        if(!enabled(ctx))return
        WorkManager.getInstance(ctx).enqueueUniqueWork(MANUAL,ExistingWorkPolicy.KEEP,OneTimeWorkRequestBuilder<HayalCloudBackupWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build())
    }
    @Synchronized fun disable(ctx:Context) {
        val p=prefs(ctx);val uri=p.getString("tree",null)
        p.edit().putBoolean("enabled",false).remove("tree").remove("secret").putString("status","Kapalı").apply()
        WorkManager.getInstance(ctx).cancelUniqueWork(PERIODIC);WorkManager.getInstance(ctx).cancelUniqueWork(MANUAL)
        uri?.let{runCatching{ctx.contentResolver.releasePersistableUriPermission(Uri.parse(it),Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)}}
    }
    @Synchronized fun write(ctx:Context):Boolean {
        val p=prefs(ctx);if(!enabled(ctx))return true
        if(!HayalBackgroundTasks.tryStart("cloud_backup", TaskKind.BACKUP))return false
        var created:Uri?=null
        return try{
            val tree=Uri.parse(p.getString("tree","").orEmpty())
            val password=unwrap(p.getString("secret","").orEmpty())
            val opts=ctx.getSharedPreferences("hayalos_backup_options",Context.MODE_PRIVATE)
            val plain=HayalBackup.create(ctx,opts.getBoolean("include_widgets",true),opts.getBoolean("include_prayer",true),
                opts.getBoolean("include_feeds",true),opts.getBoolean("include_updates",true),opts.getBoolean("include_dock",true),
                opts.getBoolean("include_icons",true),opts.getBoolean("include_continue",true),opts.getBoolean("include_content_updates",true))
            val data=encrypt(plain,password)
            val date=java.text.SimpleDateFormat("yyyyMMdd-HHmmss",java.util.Locale.ROOT).format(java.util.Date())
            val name="HayalOS-"+date+"-"+java.util.UUID.randomUUID().toString().take(8)+".json"
            val parent=DocumentsContract.buildDocumentUriUsingTree(tree,DocumentsContract.getTreeDocumentId(tree))
            val doc=DocumentsContract.createDocument(ctx.contentResolver,parent,"application/json",name)?:error("Klasöre yazılamadı.")
            created=doc
            ctx.contentResolver.openOutputStream(doc,"w")?.bufferedWriter(Charsets.UTF_8)?.use{it.write(data)}?:error("Dosya yazılamadı.")
            // Verify the provider can read the complete authenticated file before reporting success.
            require(decrypt(readBounded(ctx,doc),password)==plain){"Yedek doğrulanamadı."}
            p.edit().putLong("last",System.currentTimeMillis()).putString("status","Şifreli dosya yazıldı ve doğrulandı")
                .putString("history",(listOf(name)+history(ctx)).take(20).joinToString("\n")).apply()
            true
        }catch(_:Exception){
            created?.let{runCatching{DocumentsContract.deleteDocument(ctx.contentResolver,it)}}
            p.edit().putString("status","Yedekleme başarısız; klasör erişimini ve depolamayı kontrol et.").apply()
            false
        }finally{
            HayalBackgroundTasks.finish("cloud_backup")
        }
    }
}
class HayalCloudBackupWorker(ctx:Context,params:WorkerParameters):CoroutineWorker(ctx,params) {
    override suspend fun doWork():Result=withContext(Dispatchers.IO){
        if(HayalCloudBackup.write(applicationContext))Result.success() else if(runAttemptCount<3)Result.retry() else Result.failure()
    }
}
