package com.hayalos.launcher

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.os.Bundle

/**
 * Foreground hand-off for PackageInstaller callbacks.
 *
 * Android TV devices may reject Activity launches initiated by a background
 * BroadcastReceiver. PackageInstaller therefore targets this explicit Activity
 * directly; when user approval is required, this foreground Activity launches
 * the system-provided confirmation Intent.
 */
class HayalUpdateInstallActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleInstallStatus(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleInstallStatus(intent)
    }

    private fun handleInstallStatus(callback: Intent?) {
        if (callback?.action != ACTION_INSTALL_STATUS) {
            finish()
            return
        }

        val prefs = getSharedPreferences("hayalos_update", MODE_PRIVATE)
        val status = callback.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val detail = callback.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()
        prefs.edit()
            .putInt("install_status_code", status)
            .putString("install_status_detail", detail)
            .apply()

        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmation = if (Build.VERSION.SDK_INT >= 33) {
                    callback.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    callback.getParcelableExtra(Intent.EXTRA_INTENT)
                }

                if (confirmation == null) {
                    save(prefs, "confirmation_missing", "Android kurulum onayı alınamadı. Güncellemeyi yeniden başlat.")
                    finish()
                    return
                }

                prefs.edit()
                    .putString("install_confirmation_intent", confirmation.toUri(Intent.URI_INTENT_SCHEME))
                    .putString("install_state", "awaiting_confirmation")
                    .putString("install_message", "Android kurulum onayı açılıyor.")
                    .apply()

                confirmation.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                try {
                    startActivity(confirmation)
                } catch (error: Exception) {
                    save(prefs, "confirmation_blocked",
                        "Android kurulum ekranı açılamadı: ${error.message ?: "bilinmeyen hata"}. Güncelleme Merkezi'nden tekrar aç.")
                    runCatching { HayalUpdateManager.notifyInstallConfirmation(this, confirmation) }
                }
                finish()
            }

            PackageInstaller.STATUS_SUCCESS -> {
                prefs.edit().remove("install_confirmation_intent").apply()
                save(prefs, "completed", "HayalOS güncellemesi başarıyla kuruldu.")
                finish()
            }

            else -> {
                val reason = when (status) {
                    PackageInstaller.STATUS_FAILURE_BLOCKED -> "Android güvenlik politikası kurulumu engelledi."
                    PackageInstaller.STATUS_FAILURE_ABORTED -> "Kurulum iptal edildi."
                    PackageInstaller.STATUS_FAILURE_INVALID -> "APK geçersiz veya bozuk."
                    PackageInstaller.STATUS_FAILURE_CONFLICT -> "Paket veya imza çakışması oluştu."
                    PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> "APK cihazla veya kurulu sürümle uyumlu değil."
                    PackageInstaller.STATUS_FAILURE_STORAGE -> "Kurulum için yeterli depolama alanı yok."
                    PackageInstaller.STATUS_FAILURE_TIMEOUT -> "Android kurulum işlemi zaman aşımına uğradı."
                    else -> "Android kurulumu başarısız oldu (kod: $status)."
                }
                prefs.edit().remove("install_confirmation_intent").apply()
                save(prefs, "failed", reason + if (detail.isNotBlank()) " Ayrıntı: $detail" else "")
                finish()
            }
        }
    }

    private fun save(prefs: android.content.SharedPreferences, state: String, message: String) {
        prefs.edit().putString("install_state", state).putString("install_message", message).apply()
    }

    companion object {
        const val ACTION_INSTALL_STATUS = "com.hayalos.launcher.UPDATE_INSTALL_STATUS_V3"
    }
}
