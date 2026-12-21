package com.hayalos.launcher

import com.google.gson.Gson
import com.google.gson.JsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Doğrudan Google Drive API v3 (appDataFolder) yetkilendirme ve bağlantı durumu.
 * OAuth istemci kimliği veya erişim belirteci tanımlı olmadığında asla sahte başarı döndürmez.
 */
enum class DriveAuthState(val label: String) {
    NOT_CONFIGURED("Harici Google Cloud OAuth yapılandırması gerekli"),
    NEEDS_SIGN_IN("Google hesabı bağlı değil"),
    READY("Google Drive bağlantısı hazır"),
    EXPIRED("Oturum süresi doldu; yeniden yetkilendirme gerekli")
}

data class DriveBackupFile(
    val id: String,
    val name: String,
    val sizeBytes: Long,
    val modifiedTime: String
)

data class DriveApiConfig(
    val oauthClientId: String = "",
    val scope: String = "https://www.googleapis.com/auth/drive.appdata"
) {
    val isConfigured: Boolean get() = oauthClientId.isNotBlank()
}

/**
 * Resmi Google Drive API v3 REST istemcisi (appDataFolder kapsamı).
 * Mevcut HayalCloudBackup AES-GCM/PBKDF2 şifreli JSON çıktısını değiştirmeden taşır.
 * İstemci sırrı APK içine gömülmez.
 */
class HayalDriveClient(
    private val config: DriveApiConfig = DriveApiConfig(),
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
) {
    private val gson = Gson()
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    fun authState(accessToken: String?): DriveAuthState = when {
        !config.isConfigured -> DriveAuthState.NOT_CONFIGURED
        accessToken.isNullOrBlank() -> DriveAuthState.NEEDS_SIGN_IN
        else -> DriveAuthState.READY
    }

    /** Drive v3 files?spaces=appDataFolder JSON yanıtını güvenli biçimde ayrıştırır. */
    fun parseFilesJson(rawJson: String): List<DriveBackupFile> = runCatching {
        val root = gson.fromJson(rawJson, JsonObject::class.java) ?: return emptyList()
        val files = root.getAsJsonArray("files") ?: return emptyList()
        files.mapNotNull { el ->
            val obj = el.asJsonObject
            val id = obj.get("id")?.asString.orEmpty()
            val name = obj.get("name")?.asString.orEmpty()
            if (id.isBlank() || name.isBlank()) null
            else DriveBackupFile(
                id = id,
                name = name,
                sizeBytes = obj.get("size")?.asString?.toLongOrNull() ?: 0L,
                modifiedTime = obj.get("modifiedTime")?.asString.orEmpty()
            )
        }
    }.getOrDefault(emptyList())

    fun listBackups(accessToken: String?): Result<List<DriveBackupFile>> = runCatching {
        check(authState(accessToken) == DriveAuthState.READY) { authState(accessToken).label }
        val req = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&fields=files(id,name,size,modifiedTime)&orderBy=modifiedTime%20desc&pageSize=20")
            .header("Authorization", "Bearer $accessToken")
            .build()
        client.newCall(req).execute().use { resp ->
            if (resp.code == 401) throw IOException(DriveAuthState.EXPIRED.label)
            check(resp.isSuccessful) { "Google Drive listeleme başarısız (HTTP ${resp.code})." }
            parseFilesJson(resp.body?.string().orEmpty())
        }
    }

    fun uploadEncryptedBackup(
        accessToken: String?,
        fileName: String,
        encryptedJson: String
    ): Result<String> = runCatching {
        check(authState(accessToken) == DriveAuthState.READY) { authState(accessToken).label }
        require(encryptedJson.toByteArray(Charsets.UTF_8).size <= HayalCloudBackup.MAX_FILE) {
            "Yedek dosyası boyut sınırını aşıyor."
        }
        require(HayalCloudBackup.encrypted(encryptedJson)) {
            "Google Drive yüklemesi yalnızca şifreli yedek biçimini kabul eder."
        }
        val metadata = gson.toJson(mapOf("name" to fileName, "parents" to listOf("appDataFolder")))
        val body = MultipartBody.Builder()
            .setType("multipart/related".toMediaType())
            .addPart(metadata.toRequestBody(jsonMedia))
            .addPart(encryptedJson.toRequestBody(jsonMedia))
            .build()
        val req = Request.Builder()
            .url("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id")
            .header("Authorization", "Bearer $accessToken")
            .post(body)
            .build()
        client.newCall(req).execute().use { resp ->
            if (resp.code == 401) throw IOException(DriveAuthState.EXPIRED.label)
            check(resp.isSuccessful) { "Google Drive yüklemesi başarısız (HTTP ${resp.code})." }
            val obj = gson.fromJson(resp.body?.string().orEmpty(), JsonObject::class.java)
            obj?.get("id")?.asString?.takeIf { it.isNotBlank() } ?: error("Drive dosya kimliği alınamadı.")
        }
    }

    fun downloadBackup(accessToken: String?, fileId: String): Result<String> = runCatching {
        check(authState(accessToken) == DriveAuthState.READY) { authState(accessToken).label }
        require(fileId.matches(Regex("[A-Za-z0-9_-]{8,128}"))) { "Geçersiz Drive dosya kimliği." }
        val req = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files/$fileId?alt=media")
            .header("Authorization", "Bearer $accessToken")
            .build()
        client.newCall(req).execute().use { resp ->
            if (resp.code == 401) throw IOException(DriveAuthState.EXPIRED.label)
            check(resp.isSuccessful) { "Google Drive indirme başarısız (HTTP ${resp.code})." }
            val text = resp.body?.string().orEmpty()
            require(text.length <= HayalCloudBackup.MAX_FILE) { "İndirilen yedek boyut sınırını aşıyor." }
            text
        }
    }

    fun deleteBackup(accessToken: String?, fileId: String): Result<Boolean> = runCatching {
        check(authState(accessToken) == DriveAuthState.READY) { authState(accessToken).label }
        require(fileId.matches(Regex("[A-Za-z0-9_-]{8,128}"))) { "Geçersiz Drive dosya kimliği." }
        val req = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files/$fileId")
            .header("Authorization", "Bearer $accessToken")
            .delete()
            .build()
        client.newCall(req).execute().use { resp ->
            if (resp.code == 401) throw IOException(DriveAuthState.EXPIRED.label)
            check(resp.isSuccessful || resp.code == 204) { "Google Drive silme başarısız (HTTP ${resp.code})." }
            true
        }
    }

    /** Drive depolama kotasını güvenli biçimde ayrıştırır. */
    fun parseQuotaJson(rawJson: String): DriveStorageQuota? = runCatching {
        val root = gson.fromJson(rawJson, JsonObject::class.java) ?: return null
        val q = root.getAsJsonObject("storageQuota") ?: return null
        DriveStorageQuota(
            limitBytes = q.get("limit")?.asString?.toLongOrNull() ?: 0L,
            usageBytes = q.get("usage")?.asString?.toLongOrNull() ?: 0L
        )
    }.getOrNull()

    fun readQuota(accessToken: String?): Result<DriveStorageQuota> = runCatching {
        check(authState(accessToken) == DriveAuthState.READY) { authState(accessToken).label }
        val req = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/about?fields=storageQuota(limit,usage)")
            .header("Authorization", "Bearer $accessToken")
            .build()
        client.newCall(req).execute().use { resp ->
            if (resp.code == 401) throw IOException(DriveAuthState.EXPIRED.label)
            check(resp.isSuccessful) { "Google Drive kota bilgisi alınamadı (HTTP ${resp.code})." }
            parseQuotaJson(resp.body?.string().orEmpty()) ?: error("Kota yanıtı ayrıştırılamadı.")
        }
    }
}

data class DriveStorageQuota(val limitBytes: Long, val usageBytes: Long) {
    val freeBytes: Long get() = (limitBytes - usageBytes).coerceAtLeast(0L)
}

/**
 * Resmi Google Cast / Chromecast hazırlık katmanı.
 * Receiver App ID tanımlanmadığında mevcut HayCast yerel/röle bağlantısı kullanılır.
 */
data class CastReadiness(
    val receiverAppIdConfigured: Boolean,
    val sdkBundled: Boolean,
    val statusLabel: String
) {
    val ready: Boolean get() = receiverAppIdConfigured && sdkBundled
}

object HayalCastProtocol {
    val supportedMediaMimeTypes: Set<String> = setOf(
        "video/mp4",
        "application/x-mpegURL",
        "application/vnd.apple.mpegurl",
        "application/dash+xml",
        "audio/mpeg",
        "audio/mp4"
    )

    fun readiness(receiverAppId: String = "", sdkBundled: Boolean = false): CastReadiness =
        if (receiverAppId.isNotBlank() && sdkBundled) {
            CastReadiness(true, true, "Google Cast hazır")
        } else {
            CastReadiness(
                receiverAppIdConfigured = receiverAppId.isNotBlank(),
                sdkBundled = sdkBundled,
                statusLabel = "Harici Cast Receiver ID / SDK yapılandırılmamış; HayCast yerel/röle bağlantısı etkin"
            )
        }
}
