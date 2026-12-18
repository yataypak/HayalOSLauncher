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
import com.hayalos.components.api.GameEngine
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
    SPEECH("com.hayalos.launcher.component.speech", "Ses tanıma", "HayalOS-Ses-Tanima.apk", "com.hayalos.components.speech.VoskEngine"),
    GAME("com.hayalos.launcher.component.game", "Oyun motoru", "HayalOS-Oyun-Motoru.apk", "com.hayalos.components.game.RetroEngine")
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
    fun game(context: Context): GameEngine = load(context, HayalComponent.GAME) as GameEngine

    fun openInstaller(context: Context, component: HayalComponent) {
        context.startActivity(Intent(context, ComponentInstallActivity::class.java)
            .putExtra("component", component.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun fingerprint(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256")
        .digest(bytes).joinToString("") { "%02x".format(it) }

    @Suppress("DEPRECATION")
    private fun signerFingerprints(context: Context): Set<String> {
        val pm = context.packageManager
        val signatures = if (Build.VERSION.SDK_INT >= 28) {
            pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                .signingInfo?.apkContentsSigners
        } else pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES).signatures
        return signatures.orEmpty().map { fingerprint(it.toByteArray()) }.toSet()
    }

    suspend fun download(context: Context, component: HayalComponent, progress: (Long, Long) -> Unit): File =
        withContext(Dispatchers.IO) {
            val name = BuildConfig.VERSION_NAME
            val tag = when {
                name.matches(Regex("4\\.4\\.0-debug\\.\\d+")) -> "v$name"
                name.matches(Regex("4\\.4\\.0-ci\\.\\d+")) -> "v$name"
                else -> error("Bu geliştirme sürümü için imzalı bileşen yayımlanmamış.")
            }
            val dir = File(context.cacheDir, "components").apply { mkdirs() }
            val file = File(dir, component.asset)
            val partial = File(dir, component.asset + ".part")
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
                val verified = ApkVerifier.Builder(partial).build().verify()
                val expected = signerFingerprints(context)
                check(verified.isVerified && expected.isNotEmpty() &&
                    verified.signerCertificates.map { fingerprint(it.encoded) }.toSet() == expected) {
                    "Bileşen HayalOS imzasıyla eşleşmiyor."
                }
                val info = context.packageManager.getPackageArchiveInfo(partial.absolutePath, 0)
                    ?: error("Geçersiz bileşen APK'sı.")
                check(info.packageName == component.pkg && version(info) == ABI_VERSION) { "Bileşen paketi veya sürümü uyumsuz." }
                file.delete()
                check(partial.renameTo(file)) { "Bileşen kaydedilemedi." }
                file
            } finally {
                partial.delete()
            }
        }
}

class ComponentInstallActivity : ComponentActivity() {
    private lateinit var component: HayalComponent
    private lateinit var status: TextView
    private lateinit var install: Button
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
        layout.addView(status)
        layout.addView(install)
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
        status.text = if (installed) "${component.title} kurulu. Özelliğe geri dönebilirsin."
            else "${component.title} isteğe bağlıdır. İnternet üzerinden imzalı bileşen APK'sı indirilir ve Android kurulum onayı istenir."
        install.text = if (installed) "Tamam" else if (!packageManager.canRequestPackageInstalls()) "Kurulum izni ver" else "İndir ve kur"
        install.isEnabled = true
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
                status.text = "Android kurulum ekranında onayla."
            } catch (e: kotlinx.coroutines.CancellationException) {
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
