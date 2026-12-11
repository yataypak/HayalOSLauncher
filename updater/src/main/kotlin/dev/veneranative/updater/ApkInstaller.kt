package dev.veneranative.updater

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

sealed interface InstallResult {
    data object Launched : InstallResult
    data class Failure(val message: String) : InstallResult
}

/**
 * Hands a fully verified APK to Android's built-in package installer.
 *
 * The app owns release discovery, SHA-256 verification, package/version/signing-certificate
 * validation and download recovery. This class only performs the final, user-approved installer
 * hand-off through the manifest-declared FileProvider. No package is installed silently.
 */
internal class ApkInstaller(private val authority: String) {
    fun install(context: Context, apk: File): InstallResult {
        if (!apk.isFile || apk.length() <= 0L) {
            return InstallResult.Failure("Doğrulanmış APK dosyası bulunamadı veya boş.")
        }
        return try {
            val uri = FileProvider.getUriForFile(context, authority, apk)
            val intent = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, APK_MIME_TYPE)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(intent)
            InstallResult.Launched
        } catch (error: Exception) {
            InstallResult.Failure(error.message ?: error.javaClass.simpleName)
        }
    }

    private companion object {
        const val APK_MIME_TYPE = "application/vnd.android.package-archive"
    }
}
