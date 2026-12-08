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
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmation = if (Build.VERSION.SDK_INT >= 33) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                if (confirmation == null) {
                    prefs.edit().putString("install_state", "confirmation_missing")
                        .putString("install_message", "Android kurulum onayı açılamadı. Güncellemeyi yeniden başlat.").apply()
                    Toast.makeText(context, "Kurulum onayı açılamadı. Güncelleme Merkezi'nden yeniden dene.", Toast.LENGTH_LONG).show()
                    return
                }

                prefs.edit().putString("install_state", "awaiting_confirmation")
                    .putString("install_message", "Android'in kurulum onayı bekleniyor.").apply()
                confirmation.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                runCatching { context.startActivity(confirmation) }.onFailure {
                    prefs.edit().putString("install_state", "confirmation_blocked")
                        .putString("install_message", "Android kurulum ekranı açılamadı. HayalOS'a dönüp yeniden dene.").apply()
                    Toast.makeText(context, "Android kurulum ekranı açılamadı. HayalOS'a dönüp yeniden dene.", Toast.LENGTH_LONG).show()
                }
            }

            PackageInstaller.STATUS_SUCCESS -> {
                prefs.edit().putString("install_state", "completed")
                    .putString("install_message", "HayalOS güncellemesi başarıyla tamamlandı.").apply()
                Toast.makeText(context, "HayalOS güncellemesi başarıyla tamamlandı.", Toast.LENGTH_LONG).show()
            }

            else -> {
                val detail = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()
                val message = "Güncelleme tamamlanamadı." + if (detail.isNotBlank()) " $detail" else ""
                prefs.edit().putString("install_state", "failed").putString("install_message", message).apply()
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            }
        }
    }

    companion object {
        const val ACTION_INSTALL_STATUS = "com.hayalos.launcher.UPDATE_INSTALL_STATUS"
    }
}
