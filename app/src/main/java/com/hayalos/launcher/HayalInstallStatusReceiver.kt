package com.hayalos.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.widget.Toast

class HayalInstallStatusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_INSTALL_STATUS) return

        val prefs = context.getSharedPreferences("hayalos_update", Context.MODE_PRIVATE)
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val legacyStatus = intent.getIntExtra(PackageInstaller.EXTRA_LEGACY_STATUS, Int.MIN_VALUE)
        val detail = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()
        prefs.edit()
            .putInt("install_status_code", status)
            .putInt("install_legacy_status", legacyStatus)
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
                saveState(prefs, "awaiting_confirmation", "Android kurulum onayı bekleniyor.")
                confirmation.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                runCatching { context.startActivity(confirmation) }.onFailure {
                    saveState(prefs, "confirmation_blocked", "Android kurulum ekranı açılamadı. HayalOS'a dönüp yeniden dene.")
                    Toast.makeText(context, "Android kurulum ekranı açılamadı. HayalOS'a dönüp yeniden dene.", Toast.LENGTH_LONG).show()
                }
            }

            PackageInstaller.STATUS_SUCCESS -> {
                saveState(prefs, "completed", "HayalOS güncellemesi başarıyla tamamlandı.")
                Toast.makeText(context, "HayalOS güncellemesi başarıyla tamamlandı.", Toast.LENGTH_LONG).show()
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
