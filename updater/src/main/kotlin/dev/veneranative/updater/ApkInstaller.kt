package dev.veneranative.updater

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import java.io.File
import java.io.FileInputStream

sealed interface InstallResult {
    data object Launched : InstallResult
    data class Failure(val message: String) : InstallResult
}

/** Uses PackageInstaller sessions for consistent installation on phones and Android TV. */
internal class ApkInstaller(private val authority: String) {
    fun install(context: Context, apk: File): InstallResult {
        if (!apk.isFile || apk.length() <= 0L) return InstallResult.Failure("Downloaded APK is missing or empty.")
        return try {
            val installer = context.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
            params.setSize(apk.length())
            val id = installer.createSession(params)
            installer.openSession(id).use { session ->
                session.openWrite("hayalos-update.apk", 0, apk.length()).use { output ->
                    FileInputStream(apk).use { it.copyTo(output, 64 * 1024) }
                    session.fsync(output)
                }
                val callback = Intent().setClassName(context.packageName, "dev.veneranative.updater.InstallStatusReceiver")
                    .setAction(ACTION_INSTALL_STATUS).putExtra(PackageInstaller.EXTRA_SESSION_ID, id)
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                    (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0)
                val pending = PendingIntent.getBroadcast(context, id, callback, flags)
                session.commit(pending.intentSender)
            }
            InstallResult.Launched
        } catch (error: Exception) {
            InstallResult.Failure(error.message ?: error.javaClass.simpleName)
        }
    }
    companion object { const val ACTION_INSTALL_STATUS = "dev.veneranative.updater.ACTION_INSTALL_STATUS" }
}