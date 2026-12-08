package com.hayalos.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.pm.PackageInstaller
import android.os.Build
import android.widget.Toast

class HayalInstallStatusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_INSTALL_STATUS) return

        val prefs = context.getSharedPreferences("hayalos_update", Context.MODE_PRIVATE)
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val detail = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()
        prefs.edit()
            .putInt("install_status_code", status)
            .putString("install_status_detail", detail)
            .apply()

        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmation = if (Build.VERSION.SDK_INT >= 33) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                if (confirmation == null) {
                    saveState(prefs, "confirmation_missing", "Android kurulum onayı açılamadı. Güncellemeyi yeniden başlat.")
                    Toast.makeText(context, "Kurulum onayı açılamadı. Güncelleme Merkezi'nden yeniden dene.", Toast.LENGTH_LONG).show()
                    return
                }
                // Onay Intent'ini sakla; TV'de bildirim gölgesi kullanılamadığında
                // Güncelleme Merkezi bu Intent'i kullanıcı etkileşimiyle açabilir.
                prefs.edit().putString("install_confirmation_intent", confirmation.toUri(Intent.URI_INTENT_SCHEME)).apply()
                saveState(prefs, "awaiting_confirmation", "Android kurulum onayı bekleniyor. Ekran açılmazsa Güncelleme Merkezi'ndeki kurulum düğmesine veya HayalOS bildirimine dokun.")
                confirmation.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)

                // Android arka plandan etkinlik açılışını engelleyebilir. Doğrudan açmayı
                // dene ve her durumda bildirimi sunarak güvenli bir onay yolu sağla.
                runCatching { context.startActivity(confirmation) }.onFailure {
                    saveState(prefs, "confirmation_blocked", "Android kurulum ekranı arka plandan açılamadı. Bildirim panelindeki HayalOS kurulum bildirimine dokun.")
                }
                runCatching {
                    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    val channelId = "hayalos_install_confirmation"
                    if (Build.VERSION.SDK_INT >= 26) {
                        manager.createNotificationChannel(NotificationChannel(channelId, "HayalOS kurulum onayı", NotificationManager.IMPORTANCE_HIGH).apply {
                            description = "Android uygulama güncellemesi için kurulum onayını açar."
                        })
                    }
                    val openConfirmation = PendingIntent.getActivity(context, 7300, confirmation, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(context, channelId) else {
                        @Suppress("DEPRECATION")
                        Notification.Builder(context)
                    }
                    val notification = builder
                        .setSmallIcon(android.R.drawable.stat_sys_download_done)
                        .setContentTitle("HayalOS güncellemesi hazır")
                        .setContentText("Kurulumu tamamlamak için Android onayına dokun.")
                        .setStyle(Notification.BigTextStyle().bigText("HayalOS güncellemesi indirildi. Bu bildirime dokunarak Android kurulum onayını aç ve Güncelle'yi seç."))
                        .setContentIntent(openConfirmation)
                        .setAutoCancel(true)
                        .setCategory(Notification.CATEGORY_PROGRESS)
                        .setPriority(Notification.PRIORITY_HIGH)
                        .build()
                    manager.notify(7300, notification)
                }.onFailure { error ->
                    saveState(prefs, "confirmation_blocked", "Kurulum bildirimi oluşturulamadı: " + (error.message ?: "bilinmeyen hata"))
                }
            }

            PackageInstaller.STATUS_SUCCESS -> {
                val installedVersion = runCatching {
                    val info = context.packageManager.getPackageInfo(context.packageName, 0)
                    if (Build.VERSION.SDK_INT >= 28) info.longVersionCode.toString() else {
                        @Suppress("DEPRECATION")
                        info.versionCode.toString()
                    }
                }.getOrDefault("bilinmiyor")
                prefs.edit().remove("install_confirmation_intent").apply()
                saveState(prefs, "completed", "HayalOS güncellemesi başarıyla kuruldu. Yüklü sürüm kodu: $installedVersion")
                Toast.makeText(context, "HayalOS güncellemesi kuruldu. Uygulama yeniden açılıyor.", Toast.LENGTH_LONG).show()

                // Paket Yükleyicisi başarı bildiriminden sonra ana ekranı yeniden açmayı dene.
                // Üretici kısıtlaması nedeniyle otomatik açılış engellenirse kurulum durumu yine kaydedilir.
                runCatching {
                    val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
                    launch?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    if (launch != null) context.startActivity(launch)
                    else saveState(prefs, "completed", "Güncelleme kuruldu. HayalOS'u uygulama listesinden açabilirsin.")
                }.onFailure {
                    saveState(prefs, "completed", "Güncelleme kuruldu. HayalOS'u ana ekrandan yeniden açabilirsin.")
                }
            }

            else -> {
                val reason = when (status) {
                    PackageInstaller.STATUS_FAILURE_BLOCKED -> "Android güvenlik politikası kurulumu engelledi."
                    PackageInstaller.STATUS_FAILURE_ABORTED -> "Kurulum Android tarafından iptal edildi."
                    PackageInstaller.STATUS_FAILURE_INVALID -> "İndirilen APK geçersiz veya bozuk."
                    PackageInstaller.STATUS_FAILURE_CONFLICT -> "Kurulu uygulamayla paket veya imza çakışması var."
                    PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> "APK bu cihazla veya kurulu uygulamanın imzasıyla uyumlu değil."
                    PackageInstaller.STATUS_FAILURE_STORAGE -> "Cihazda kurulum için yeterli depolama alanı yok."
                    PackageInstaller.STATUS_FAILURE_TIMEOUT -> "Android kurulum işlemi zaman aşımına uğradı."
                    else -> "Android kurulumu başarısız oldu (kod: $status)."
                }
                val message = reason + if (detail.isNotBlank()) " Ayrıntı: $detail" else ""
                prefs.edit().remove("install_confirmation_intent").apply()
                saveState(prefs, "failed", message)
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun saveState(prefs: android.content.SharedPreferences, state: String, message: String) {
        prefs.edit().putString("install_state", state).putString("install_message", message).apply()
    }

    companion object {
        const val ACTION_INSTALL_STATUS = "com.hayalos.launcher.UPDATE_INSTALL_STATUS"
    }
}
