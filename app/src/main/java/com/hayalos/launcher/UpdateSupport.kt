package com.hayalos.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.widget.Toast

/**
 * Android paket yükleyicisinin oturum sonucunu alır.
 * Kurulumun son onayı ve sonucu Android tarafından yönetilir.
 */
class HayalInstallStatusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_INSTALL_STATUS) return
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val message = when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                if (confirm != null) {
                    confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { context.startActivity(confirm) }
                }
                "Güncelleme için Android kurulum onayı bekleniyor."
            }
            PackageInstaller.STATUS_SUCCESS -> "HayalOS güncellemesi başarıyla kuruldu."
            else -> "Güncelleme kurulamadı: " +
                (intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: "Android paket yükleyicisi işlemi tamamlayamadı.")
        }
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }

    companion object {
        const val ACTION_INSTALL_STATUS = "com.hayalos.launcher.INSTALL_STATUS"
    }
}

/** Otomatik kontrol tercihini kalıcı olarak saklar. */
object HayalUpdateNotifier {
    fun setAutomaticCheck(context: Context, enabled: Boolean) {
        context.getSharedPreferences("hayalos_update", Context.MODE_PRIVATE)
            .edit().putBoolean("auto_check", enabled).apply()
    }
}

/**
 * İçerik kataloğu için servis adresi projede tanımlı değil.
 * Gerçek bir kaynak olmadan başarılı güncelleme gösterilmesini önler.
 */
data class RemoteContentUpdateResult(val message: String)

object RemoteContentUpdates {
    fun lastCheck(context: Context): Long =
        context.getSharedPreferences("hayalos_content_updates", Context.MODE_PRIVATE)
            .getLong("last_check_time", 0L)

    fun checkAndInstall(context: Context): RemoteContentUpdateResult {
        context.getSharedPreferences("hayalos_content_updates", Context.MODE_PRIVATE)
            .edit().putLong("last_check_time", System.currentTimeMillis()).apply()
        return RemoteContentUpdateResult("İçerik kataloğu sunucusu henüz yapılandırılmadı; mevcut içerikler değiştirilmedi.")
    }
}
