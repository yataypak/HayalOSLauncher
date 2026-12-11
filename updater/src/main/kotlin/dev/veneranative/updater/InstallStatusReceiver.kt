package dev.veneranative.updater

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller

/** Stores Android's exact PackageInstaller result for diagnosis. */
class InstallStatusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ApkInstaller.ACTION_INSTALL_STATUS) return
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val detail = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()
        val prefs = context.getSharedPreferences("hayalos_update", Context.MODE_PRIVATE)
        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmation = if (android.os.Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java) else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                if (confirmation != null) {
                    confirmation.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { context.startActivity(confirmation) }
                }
                prefs.edit().putString("install_state", "awaiting_confirmation").putString("install_message", "Android kurulum onayı bekleniyor.").apply()
            }
            PackageInstaller.STATUS_SUCCESS -> prefs.edit().putString("install_state", "completed").putString("install_message", "HayalOS güncellemesi başarıyla kuruldu.").apply()
            else -> prefs.edit().putString("install_state", "failed").putString("install_message", "Android kurulum hatası ($status): ${detail.ifBlank { "Ayrıntı verilmedi." }}").apply()
        }
    }
}