package com.hayalos.launcher

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.android.apksig.ApkVerifier
import com.hayalos.components.api.SpeechEngine
import dalvik.system.DexClassLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

internal enum class HayalComponent(val pkg: String, val title: String, val asset: String, val entry: String) {
    SPEECH("com.hayalos.launcher.component.speech", "Ses tanıma", "HayalOS-Ses-Tanima.apk", "com.hayalos.components.speech.VoskEngine")
}

internal object HayalComponents {
    private const val ABI_VERSION = 1L
    private val loaders = mutableMapOf<String, ClassLoader>()
    private val http = OkHttpClient.Builder().connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS).followSslRedirects(false).build()
    private fun version(info: android.content.pm.PackageInfo): Long =
        if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()

    fun isInstalled(context: Context, component: HayalComponent): Boolean = runCatching {
        val info = context.packageManager.getPackageInfo(component.pkg, 0)
        version(info) == ABI_VERSION &&
            context.packageManager.checkSignatures(context.packageName, component.pkg) == PackageManager.SIGNATURE_MATCH
    }.getOrDefault(false)

    @Synchronized private fun load(context: Context, component: HayalComponent): Any {
        check(isInstalled(context, component)) { "${component.title} bileşeni kurulu değil veya imzası uyumsuz." }
        val info = context.packageManager.getApplicationInfo(component.pkg, 0)
        val key = "${component.pkg}:${info.sourceDir}"
        val loader = loaders.getOrPut(key) {
            DexClassLoader(info.sourceDir, context.codeCacheDir.absolutePath, info.nativeLibraryDir, context.classLoader)
        }
        return Class.forName(component.entry, true, loader).getDeclaredConstructor().newInstance()
    }
    fun speech(context: Context): SpeechEngine = load(context, HayalComponent.SPEECH) as SpeechEngine

    fun openInstaller(context: Context, component: HayalComponent) {
        context.startActivity(Intent(context, ComponentInstallActivity::class.java)
            .putExtra("component", component.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun toHex(bytes: ByteArray): String = bytes.joinToString("") { "%02x".format(it) }

    private fun fingerprint(bytes: ByteArray): String = toHex(MessageDigest.getInstance("SHA-256").digest(bytes))

    @Suppress("DEPRECATION")
    private fun signerFingerprints(context: Context): Set<String> {
        val pm = context.packageManager
        val signatures = if (Build.VERSION.SDK_INT >= 28) {
            pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                .signingInfo?.apkContentsSigners
        } else pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES).signatures
        return signatures.orEmpty().map { fingerprint(it.toByteArray()) }.toSet()
    }

    internal fun isAbiCompatible(apkFile: File): Boolean = runCatching {
        val deviceAbis = Build.SUPPORTED_ABIS.toSet()
        if (deviceAbis.isEmpty()) return true
        val apkAbis = java.util.zip.ZipFile(apkFile).use { zip ->
            val entries = zip.entries()
            val found = mutableSetOf<String>()
            while (entries.hasMoreElements()) {
                val name = entries.nextElement().name
                if (name.startsWith("lib/") && name.endsWith(".so")) {
                    val abi = name.removePrefix("lib/").substringBefore('/')
                    if (abi.isNotBlank()) found.add(abi)
                }
            }
            found
        }
        apkAbis.isEmpty() || apkAbis.any { it in deviceAbis }
    }.getOrDefault(false)

    internal fun verifySha256(file: File, expectedHex: String): Boolean {
        val normalized = expectedHex.trim().lowercase()
        if (!normalized.matches(Regex("[0-9a-f]{64}")) || !file.isFile) return false
        return runCatching {
            val md = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buf = ByteArray(65536)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    md.update(buf, 0, n)
                }
            }
            toHex(md.digest()) == normalized
        }.getOrDefault(false)
    }

    internal fun isApiCompatible(minApi: Int, maxApi: Int = Int.MAX_VALUE, sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
        sdkInt in minApi..maxApi

    internal fun recordInstallHistory(context: Context, component: HayalComponent, outcome: String) {
        val prefs = context.getSharedPreferences("hayal_component_history", Context.MODE_PRIVATE)
        val entry = "${System.currentTimeMillis()}|${component.name}|${outcome.take(120)}"
        val existing = prefs.getString("entries", "").orEmpty().lines().filter { it.isNotBlank() }
        prefs.edit().putString("entries", (listOf(entry) + existing).take(20).joinToString("\n")).apply()
    }

    internal fun installHistory(context: Context): List<String> =
        context.getSharedPreferences("hayal_component_history", Context.MODE_PRIVATE)
            .getString("entries", "").orEmpty().lines().filter { it.isNotBlank() }

    internal fun openUninstaller(context: Context, component: HayalComponent): Boolean = runCatching {
        context.startActivity(
            Intent(Intent.ACTION_DELETE, Uri.parse("package:${component.pkg}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        true
    }.getOrDefault(false)

    suspend fun download(
        context: Context,
        component: HayalComponent,
        expectedSha256: String? = null,
        minApi: Int = 26,
        maxApi: Int = Int.MAX_VALUE,
        progress: (Long, Long) -> Unit
    ): File =
        withContext(Dispatchers.IO) {
            check(isApiCompatible(minApi, maxApi)) {
                "Bileşen Android ${Build.VERSION.SDK_INT} sürümüyle uyumlu değil (gerekli: $minApi–$maxApi)."
            }
            val taskId = "component_dl_${component.name}"
            check(HayalBackgroundTasks.tryStart(taskId, TaskKind.DOWNLOAD)) {
                "${component.title} indirmesi zaten sürüyor."
            }
            val tag = "hayalos-components-v1"
            val dir = File(context.cacheDir, "components").apply { mkdirs() }
            val file = File(dir, component.asset)
            val partial = File(dir, component.asset + ".part.apk")
            val url = "https://github.com/yataypak/HayalOSLauncher/releases/download/$tag/${component.asset}"
            partial.delete()
            try {
                http.newCall(Request.Builder().url(url).build()).execute().use { response ->
                    check(response.isSuccessful) { "Bileşen indirilemedi (HTTP ${response.code})." }
                    val body = response.body ?: error("Boş indirme yanıtı.")
                    val total = body.contentLength()
                    var bytes = 0L
                    body.byteStream().use { input ->
                        partial.outputStream().use { output ->
                            val buffer = ByteArray(65536)
                            while (true) {
                                coroutineContext.ensureActive()
                                val count = input.read(buffer)
                                if (count < 0) break
                                bytes += count
                                check(bytes <= 160L * 1024 * 1024) { "Bileşen boyutu sınırı aşıldı." }
                                output.write(buffer, 0, count)
                                progress(bytes, total)
                            }
                        }
                    }
                    if (total > 0) check(bytes == total) { "Bileşen eksik indirildi." }
                }
                if (!expectedSha256.isNullOrBlank()) {
                    check(verifySha256(partial, expectedSha256)) { "Bileşen SHA-256 doğrulaması başarısız." }
                }
                val verified = ApkVerifier.Builder(partial).build().verify()
                val expected = signerFingerprints(context)
                check(verified.isVerified && expected.isNotEmpty() &&
                    verified.signerCertificates.map { fingerprint(it.encoded) }.toSet() == expected) {
                    "Bileşen HayalOS imzasıyla eşleşmiyor."
                }
                val info = context.packageManager.getPackageArchiveInfo(partial.absolutePath, 0)
                    ?: error("Geçersiz bileşen APK'sı.")
                check(info.packageName == component.pkg && version(info) == ABI_VERSION) { "Bileşen paketi veya sürümü uyumsuz." }
                check(isAbiCompatible(partial)) { "Bileşen bu cihazın işlemci mimarisiyle (${Build.SUPPORTED_ABIS.firstOrNull().orEmpty()}) uyumlu değil." }
                file.delete()
                check(partial.renameTo(file)) { "Bileşen kaydedilemedi." }
                recordInstallHistory(context, component, "İndirildi ve doğrulandı")
                file
            } catch (e: Throwable) {
                recordInstallHistory(context, component, "Başarısız: ${e.message.orEmpty().take(80)}")
                throw e
            } finally {
                partial.delete()
                HayalBackgroundTasks.finish(taskId)
            }
        }
}

/** Distinct provider class to avoid manifest merging with the updater's provider. */
class HayalComponentFileProvider : FileProvider()

class ComponentInstallActivity : ComponentActivity() {
    private lateinit var component: HayalComponent
    private lateinit var status: TextView
    private lateinit var install: Button
    private lateinit var uninstall: Button
    private var downloading = false
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        component = runCatching { HayalComponent.valueOf(intent.getStringExtra("component").orEmpty()) }
            .getOrElse { finish(); return }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            val padding = (24 * resources.displayMetrics.density).toInt()
            setPadding(padding, padding, padding, padding)
            setBackgroundColor(0xFF07111F.toInt())
        }
        status = TextView(this).apply {
            textSize = 18f
            setTextColor(android.graphics.Color.WHITE)
            gravity = Gravity.CENTER
        }
        install = Button(this).apply {
            setOnClickListener { startInstall() }
        }
        uninstall = Button(this).apply {
            text = "Bileşeni kaldır"
            setOnClickListener {
                if (!HayalComponents.openUninstaller(this@ComponentInstallActivity, component)) {
                    status.text = "Android uygulama kaldırma ekranı açılamadı."
                } else {
                    HayalComponents.recordInstallHistory(this@ComponentInstallActivity, component, "Kaldırma istendi")
                }
            }
        }
        layout.addView(status)
        layout.addView(install)
        layout.addView(uninstall)
        layout.addView(Button(this).apply { text = "Kapat"; setOnClickListener { finish() } })
        setContentView(layout)
        refresh()
    }
    override fun onResume() {
        super.onResume()
        if (::status.isInitialized && !downloading) refresh()
    }
    private fun refresh() {
        val installed = HayalComponents.isInstalled(this, component)
        val lastHistory = HayalComponents.installHistory(this).firstOrNull()?.substringAfterLast('|')
        status.text = buildString {
            append(
                if (installed) "${component.title} kurulu. Özelliğe geri dönebilirsin."
                else "${component.title} isteğe bağlıdır. İnternet üzerinden imzalı bileşen APK'sı indirilir ve Android kurulum onayı istenir."
            )
            if (!lastHistory.isNullOrBlank()) append("\nSon kayıt: $lastHistory")
        }
        install.text = if (installed) "Tamam" else if (!packageManager.canRequestPackageInstalls()) "Kurulum izni ver" else "İndir ve kur"
        install.isEnabled = true
        uninstall.visibility = if (installed) android.view.View.VISIBLE else android.view.View.GONE
    }
    private fun startInstall() {
        if (HayalComponents.isInstalled(this, component)) { finish(); return }
        if (!packageManager.canRequestPackageInstalls()) {
            runCatching { startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName"))) }
                .onFailure { status.text = "Android ayarlarından HayalOS için uygulama yükleme izni ver." }
            return
        }
        downloading = true
        install.isEnabled = false
        lifecycleScope.launch {
            try {
                var last = -1L
                val file = HayalComponents.download(this@ComponentInstallActivity, component) { bytes, total ->
                    val percent = if (total > 0) bytes * 100 / total else bytes / 1048576
                    if (percent != last) {
                        last = percent
                        runOnUiThread { status.text = if (total > 0) "İndiriliyor: %$percent" else "İndiriliyor: $percent MB" }
                    }
                }
                val uri = FileProvider.getUriForFile(this@ComponentInstallActivity, "$packageName.components", file)
                startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
                HayalComponents.recordInstallHistory(this@ComponentInstallActivity, component, "Kurulum onayına gönderildi")
                status.text = "Android kurulum ekranında onayla."
            } catch (e: kotlinx.coroutines.CancellationException) {
                HayalComponents.recordInstallHistory(this@ComponentInstallActivity, component, "İndirme iptal edildi")
                throw e
            } catch (e: Throwable) {
                status.text = e.message ?: "Bileşen kurulamadı."
            } finally {
                downloading = false
                install.isEnabled = true
            }
        }
    }
}
