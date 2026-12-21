package com.hayalos.launcher

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
import android.speech.SpeechRecognizer
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import java.io.File
import java.lang.ref.WeakReference
import java.util.ArrayDeque
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs

/**
 * HayalOS merkezi performans profilleri.
 * Yalnızca ayar etiketi değildir: Coil önbelleğini, animasyon ölçeğini ve arka plan
 * yenileme aralıklarını doğrudan yönetir.
 */
enum class PerfProfile(val label: String) {
    LIGHT("Hafif"),
    BALANCED("Dengeli"),
    HIGH("Yüksek kalite")
}

data class PerfBudget(
    val profile: PerfProfile,
    val coilMemoryPercent: Double,
    val coilDiskCacheMb: Long,
    val animationScale: Float,
    val allowImageCrossfade: Boolean,
    val contentRefreshIntervalMs: Long,
    val maxFocusTransitions: Int
)

object HayalPerformancePolicy {
    private const val HOUR_MS = 3_600_000L

    fun resolveProfile(lite: Boolean, glass: Int, anim: Boolean, safeMode: Boolean): PerfProfile = when {
        safeMode || lite -> PerfProfile.LIGHT
        glass >= 2 && anim -> PerfProfile.HIGH
        else -> PerfProfile.BALANCED
    }

    fun budgetFor(
        profile: PerfProfile,
        isLowRamDevice: Boolean = false,
        safeMode: Boolean = false
    ): PerfBudget {
        if (safeMode) {
            return PerfBudget(
                profile = PerfProfile.LIGHT,
                coilMemoryPercent = 0.08,
                coilDiskCacheMb = 24L,
                animationScale = 0f,
                allowImageCrossfade = false,
                contentRefreshIntervalMs = 24L * HOUR_MS,
                maxFocusTransitions = 16
            )
        }
        val base = when (profile) {
            PerfProfile.LIGHT -> PerfBudget(
                profile = PerfProfile.LIGHT,
                coilMemoryPercent = 0.10,
                coilDiskCacheMb = 32L,
                animationScale = 0f,
                allowImageCrossfade = false,
                contentRefreshIntervalMs = 24L * HOUR_MS,
                maxFocusTransitions = 20
            )
            PerfProfile.BALANCED -> PerfBudget(
                profile = PerfProfile.BALANCED,
                coilMemoryPercent = 0.18,
                coilDiskCacheMb = 96L,
                animationScale = 0.85f,
                allowImageCrossfade = true,
                contentRefreshIntervalMs = 6L * HOUR_MS,
                maxFocusTransitions = 24
            )
            PerfProfile.HIGH -> PerfBudget(
                profile = PerfProfile.HIGH,
                coilMemoryPercent = 0.28,
                coilDiskCacheMb = 192L,
                animationScale = 1.0f,
                allowImageCrossfade = true,
                contentRefreshIntervalMs = 3L * HOUR_MS,
                maxFocusTransitions = 32
            )
        }
        return if (isLowRamDevice) {
            base.copy(
                coilMemoryPercent = (base.coilMemoryPercent * 0.6).coerceAtLeast(0.08),
                coilDiskCacheMb = (base.coilDiskCacheMb / 2L).coerceAtLeast(24L),
                allowImageCrossfade = false
            )
        } else {
            base
        }
    }

    /** Canlı/video kart önizlemelerini yalnızca Dengeli ve Yüksek kalite modlarında açar. */
    fun allowPreview(profile: PerfProfile, safeMode: Boolean = false): Boolean =
        !safeMode && profile != PerfProfile.LIGHT
}

/**
 * Merkezi Coil görsel önbellek yöneticisi.
 * Düşük RAM'li Mi Box / Mi Stick cihazlarda sınırsız bellek büyümesini önler ve
 * performans modu değiştiğinde gerçek önbellek sınırlarını günceller.
 */
internal object HayalImageCache {
    private const val DISK_DIR = "hayalos_image_cache"
    @Volatile var currentBudget: PerfBudget = HayalPerformancePolicy.budgetFor(PerfProfile.BALANCED)
        private set
    @Volatile private var loaderRef: ImageLoader? = null

    @Synchronized
    fun apply(context: Context, profile: PerfProfile, safeMode: Boolean = false): PerfBudget {
        val app = context.applicationContext
        val am = app.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val lowRam = am?.isLowRamDevice == true
        val budget = HayalPerformancePolicy.budgetFor(profile, lowRam, safeMode)
        if (loaderRef != null && currentBudget == budget) return budget
        val cacheDir = File(app.cacheDir, DISK_DIR)
        val loader = ImageLoader.Builder(app)
            .memoryCache {
                MemoryCache.Builder(app)
                    .maxSizePercent(budget.coilMemoryPercent)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir)
                    .maxSizeBytes(budget.coilDiskCacheMb * 1024L * 1024L)
                    .build()
            }
            .crossfade(budget.allowImageCrossfade)
            .allowHardware(!lowRam && !safeMode)
            .respectCacheHeaders(true)
            .build()
        loaderRef = loader
        currentBudget = budget
        Coil.setImageLoader(loader)
        return budget
    }

    fun memoryUsedBytes(): Long = loaderRef?.memoryCache?.size?.toLong() ?: 0L
    fun memoryMaxBytes(): Long = loaderRef?.memoryCache?.maxSize?.toLong() ?: 0L
    @OptIn(coil.annotation.ExperimentalCoilApi::class)
    fun diskUsedBytes(context: Context): Long =
        loaderRef?.diskCache?.size ?: directorySize(File(context.cacheDir, DISK_DIR))

    private fun directorySize(dir: File): Long = runCatching {
        if (!dir.exists()) return 0L
        dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }.getOrDefault(0L)

    fun clearMemory() {
        runCatching { loaderRef?.memoryCache?.clear() }
    }

    @OptIn(coil.annotation.ExperimentalCoilApi::class)
    fun clearAll(context: Context) {
        clearMemory()
        runCatching { loaderRef?.diskCache?.clear() }
        runCatching { File(context.cacheDir, DISK_DIR).deleteRecursively() }
    }
}

/**
 * Merkezi ekran sınıflandırma ve TV overscan güvenli boşluk politikası.
 */
enum class ScreenScaleClass(val label: String) {
    PHONE_COMPACT("Telefon (kompakt)"),
    TABLET("Tablet"),
    TV_720P("TV 720p"),
    TV_1080P("TV 1080p"),
    TV_1440P("TV 1440p"),
    TV_4K("TV 4K / UHD")
}

data class DisplayScaleSpec(
    val scaleClass: ScreenScaleClass,
    val safeHorizontalPaddingDp: Int,
    val safeVerticalPaddingDp: Int,
    val cardScale: Float,
    val dialogMaxWidthDp: Int = 560,
    val dockHeightDp: Int = 64,
    val shelfHeaderSp: Float = 16f
)

object DisplayScalePolicy {
    fun resolve(widthPx: Int, heightPx: Int, isTvDevice: Boolean): DisplayScaleSpec {
        val longEdge = maxOf(widthPx, heightPx)
        val shortEdge = minOf(widthPx, heightPx)
        return when {
            isTvDevice && (longEdge >= 3800 || shortEdge >= 2100) ->
                DisplayScaleSpec(ScreenScaleClass.TV_4K, 48, 28, 1.08f, dialogMaxWidthDp = 680, dockHeightDp = 76, shelfHeaderSp = 18f)
            isTvDevice && (longEdge >= 2500 || shortEdge >= 1400) ->
                DisplayScaleSpec(ScreenScaleClass.TV_1440P, 40, 24, 1.04f, dialogMaxWidthDp = 620, dockHeightDp = 70, shelfHeaderSp = 17f)
            isTvDevice && (longEdge >= 1900 || shortEdge >= 1000) ->
                DisplayScaleSpec(ScreenScaleClass.TV_1080P, 32, 20, 1.0f, dialogMaxWidthDp = 560, dockHeightDp = 64, shelfHeaderSp = 16f)
            isTvDevice ->
                DisplayScaleSpec(ScreenScaleClass.TV_720P, 24, 16, 0.92f, dialogMaxWidthDp = 480, dockHeightDp = 56, shelfHeaderSp = 14f)
            shortEdge >= 1200 ->
                DisplayScaleSpec(ScreenScaleClass.TABLET, 20, 14, 1.0f, dialogMaxWidthDp = 560, dockHeightDp = 64, shelfHeaderSp = 16f)
            else ->
                DisplayScaleSpec(ScreenScaleClass.PHONE_COMPACT, 12, 10, 0.94f, dialogMaxWidthDp = 420, dockHeightDp = 54, shelfHeaderSp = 14f)
        }
    }
}

internal val LocalDisplayScale = compositionLocalOf {
    DisplayScalePolicy.resolve(1920, 1080, isTvDevice = true)
}

/** Bulunulan ekran veya bölümün kararlı odak alanı kimliği. */
internal val LocalFocusSection = compositionLocalOf { "app" }

/** Liste kaydırma konumu (LazyRow / LazyColumn / LazyGrid). */
data class ScrollAnchor(val index: Int = 0, val offset: Int = 0)

/** İçerik sayısına göre kaydırma konumunu güvenli biçimde sınırlar. */
fun clampScrollAnchor(anchor: ScrollAnchor, itemCount: Int): ScrollAnchor = when {
    itemCount <= 0 -> ScrollAnchor(0, 0)
    anchor.index >= itemCount -> ScrollAnchor(itemCount - 1, 0)
    anchor.index < 0 -> ScrollAnchor(0, 0)
    else -> ScrollAnchor(anchor.index, anchor.offset.coerceAtLeast(0))
}

/** Gerçek veri/içerik kimliklerinden kararlı, bölümden ayrılmış odak anahtarı üretir. */
fun buildStableFocusKey(prefix: String, id: String, contentId: String = ""): String {
    val cleanPrefix = prefix.trim().lowercase().replace(Regex("[^a-z0-9_]+"), "_").ifBlank { "item" }
    val cleanId = id.trim().replace(Regex("[^A-Za-z0-9._-]+"), "_")
    val cleanContent = contentId.trim().replace(Regex("[^A-Za-z0-9._-]+"), "_")
    return when {
        cleanContent.isNotBlank() && cleanId.isNotBlank() && cleanId != cleanContent -> "$cleanPrefix:$cleanId:$cleanContent"
        cleanId.isNotBlank() -> "$cleanPrefix:$cleanId"
        cleanContent.isNotBlank() -> "$cleanPrefix:$cleanContent"
        else -> cleanPrefix
    }
}

/** Geri yükleme işlemi sonucu (geliştirici HUD ve test doğrulaması için). */
enum class FocusRestoreResult(val label: String) {
    OK("Geri yüklendi"),
    FALLBACK_NEAREST("En yakın öğeye dönüldü"),
    CANCELED_BY_USER("Kullanıcı hareketi nedeniyle iptal"),
    MISSING_REQUESTER("Hedef ağaçta yok"),
    NOT_GRANTED("Odak isteği kabul edilmedi"),
    HIDDEN("Hedef görünür değil"),
    DISABLED("Hedef devre dışı"),
    EMPTY_LIST("Liste boş")
}

/** İç içe açılan dialogların ayrı ayrı odak dönüş çerçevesi. */
data class FocusRestoreFrame(
    val dialogId: String,
    val openerSection: String,
    val openerKey: String,
    val openerContentId: String = "",
    val openerIndex: Int = -1
)

/**
 * Saf Kotlin odak hafızası ve kaydırma konumu deposu:
 * içerik kimliğini ve son indeksi ayrı takip eder; kaldırılan veya yeniden sıralanan
 * listede gerçek içerik kimliğine veya en yakın geçerli öğeye döner.
 */
class FocusMemoryStore {
    private val lastBySection = LinkedHashMap<String, String>()
    private val lastContentBySection = LinkedHashMap<String, String>()
    private val lastIndexBySection = LinkedHashMap<String, Int>()
    private val scrollBySection = LinkedHashMap<String, ScrollAnchor>()

    @Synchronized
    fun remember(section: String, key: String, index: Int = -1, contentId: String = "") {
        if (section.isBlank() || key.isBlank()) return
        lastBySection[section] = key
        if (contentId.isNotBlank()) lastContentBySection[section] = contentId else lastContentBySection.remove(section)
        if (index >= 0) lastIndexBySection[section] = index else lastIndexBySection.remove(section)
    }

    @Synchronized
    fun lastKey(section: String): String? = lastBySection[section]

    @Synchronized
    fun lastContentId(section: String): String? = lastContentBySection[section]

    @Synchronized
    fun lastIndex(section: String): Int = lastIndexBySection[section] ?: -1

    @Synchronized
    fun resolveRestoreKey(section: String, validKeys: List<String>): String? {
        if (validKeys.isEmpty()) return null
        val savedKey = lastBySection[section]
        if (savedKey != null && savedKey in validKeys) return savedKey
        val savedContent = lastContentBySection[section]
        if (!savedContent.isNullOrBlank()) {
            val contentMatch = validKeys.firstOrNull { it == savedContent || it.endsWith(":$savedContent") }
            if (contentMatch != null) return contentMatch
        }
        val savedIdx = lastIndexBySection[section] ?: 0
        return validKeys[savedIdx.coerceIn(0, validKeys.lastIndex)]
    }

    @Synchronized
    fun rememberScroll(section: String, index: Int, offset: Int) {
        if (section.isBlank() || index < 0) return
        scrollBySection[section] = ScrollAnchor(index.coerceAtLeast(0), offset.coerceAtLeast(0))
    }

    @Synchronized
    fun restoreScroll(section: String, itemCount: Int = -1): ScrollAnchor {
        val raw = scrollBySection[section] ?: ScrollAnchor()
        return if (itemCount >= 0) clampScrollAnchor(raw, itemCount) else raw
    }

    @Synchronized
    fun clearSection(section: String) {
        lastBySection.remove(section)
        lastContentBySection.remove(section)
        lastIndexBySection.remove(section)
        scrollBySection.remove(section)
    }

    @Synchronized
    fun snapshot(): Map<String, String> = lastBySection.toMap()
}

/**
 * İç içe dialog odak yığını (saf Kotlin, birim test edilebilir).
 * Her dialog yalnızca kendi çerçevesini çıkarır; alttaki dialogun odağı korunur.
 */
class DialogFocusStack {
    private val stack = ArrayDeque<FocusRestoreFrame>()
    private var rootFrame: FocusRestoreFrame? = null

    @Synchronized
    fun push(dialogId: String, openerSection: String, openerKey: String, openerContentId: String = "", openerIndex: Int = -1): FocusRestoreFrame {
        val frame = FocusRestoreFrame(dialogId, openerSection, openerKey, openerContentId, openerIndex)
        if (stack.isEmpty()) rootFrame = frame
        stack.removeAll { it.dialogId == dialogId }
        stack.addLast(frame)
        return frame
    }

    @Synchronized
    fun pop(dialogId: String): FocusRestoreFrame? {
        if (stack.isEmpty()) return null
        val target = stack.lastOrNull { it.dialogId == dialogId } ?: return null
        stack.remove(target)
        if (stack.isEmpty()) rootFrame = null
        return target
    }

    @Synchronized
    fun popForRestore(dialogId: String): FocusRestoreFrame? {
        val target = stack.lastOrNull { it.dialogId == dialogId } ?: return null
        val wasTop = stack.peekLast() === target
        val root = rootFrame
        stack.remove(target)
        if (stack.isEmpty()) {
            rootFrame = null
            return root?.takeIf { it.openerSection.isNotBlank() && it.openerKey.isNotBlank() } ?: target
        }
        return if (wasTop) target else null
    }

    @Synchronized
    fun peekRootFallback(): FocusRestoreFrame? = rootFrame

    @Synchronized
    fun top(): FocusRestoreFrame? = stack.peekLast()

    @Synchronized
    fun depth(): Int = stack.size

    @Synchronized
    fun clear() { stack.clear(); rootFrame = null }
}

/**
 * Bellek sızıntısız FocusRequester kayıt defteri (WeakReference + maxEntries + onDispose temizliği).
 */
class FocusRequesterRegistry<T : Any>(private val maxEntries: Int = 512) {
    class Entry<T : Any>(
        val section: String,
        val key: String,
        val contentId: String,
        val index: Int,
        val visible: Boolean,
        val enabled: Boolean,
        val ref: WeakReference<T>,
        var focused: Boolean = false
    )

    private val entries = LinkedHashMap<String, Entry<T>>()

    private fun composite(section: String, key: String) = "$section::$key"

    @Synchronized
    fun register(
        section: String,
        key: String,
        requester: T,
        contentId: String = "",
        index: Int = -1,
        visible: Boolean = true,
        enabled: Boolean = true
    ) {
        if (section.isBlank() || key.isBlank()) return
        pruneDeadLocked()
        val id = composite(section, key)
        val previous = entries.remove(id)
        val stillFocused = previous != null && previous.ref.get() === requester && previous.focused && visible && enabled
        entries[id] = Entry(section, key, contentId, index, visible, enabled, WeakReference(requester), stillFocused)
        while (entries.size > maxEntries) {
            val firstKey = entries.entries.firstOrNull()?.key ?: break
            entries.remove(firstKey)
        }
    }

    @Synchronized
    fun unregister(section: String, key: String, requester: T? = null) {
        val id = composite(section, key)
        val existing = entries[id] ?: return
        val alive = existing.ref.get()
        if (requester == null || alive == null || alive === requester) {
            entries.remove(id)
        }
    }

    @Synchronized
    fun lookup(section: String, key: String): Entry<T>? {
        val id = composite(section, key)
        val entry = entries[id] ?: return null
        if (entry.ref.get() == null) {
            entries.remove(id)
            return null
        }
        return entry
    }

    @Synchronized
    fun setFocused(section: String, key: String, requester: T, focused: Boolean) {
        val entry = entries[composite(section, key)] ?: return
        if (entry.ref.get() === requester) entry.focused = focused && entry.visible && entry.enabled
    }

    @Synchronized
    fun isFocused(section: String, key: String, requester: T): Boolean =
        entries[composite(section, key)]?.let { it.ref.get() === requester && it.focused && it.visible && it.enabled } == true

    @Synchronized
    fun resolveNearestCandidate(section: String, preferredKey: String, preferredContentId: String, preferredIndex: Int): Entry<T>? {
        val candidates = sectionEntries(section).filter { it.visible && it.enabled }
        return candidates.firstOrNull { it.key == preferredKey }
            ?: candidates.firstOrNull { preferredContentId.isNotBlank() && it.contentId == preferredContentId }
            ?: candidates.minWithOrNull(compareBy<Entry<T>> {
                if (it.index >= 0 && preferredIndex >= 0) kotlin.math.abs(it.index.toLong() - preferredIndex.toLong()) else Long.MAX_VALUE
            }.thenBy { it.index }.thenBy { it.key })
    }

    @Synchronized
    fun sectionEntries(section: String): List<Entry<T>> {
        pruneDeadLocked()
        return entries.values.filter { it.section == section }
    }

    @Synchronized
    fun size(): Int {
        pruneDeadLocked()
        return entries.size
    }

    private fun pruneDeadLocked() {
        val it = entries.entries.iterator()
        while (it.hasNext()) {
            if (it.next().value.ref.get() == null) it.remove()
        }
    }

    @Synchronized
    fun clear() = entries.clear()
}

/**
 * Yalnızca tek seferlik/modal/aç-kapa eylemlerini dedup eder.
 * Hızlı yön, ses, kanal, sarma ve rakam basışları ASLA bastırılmaz.
 */
fun isDiscreteDeduplicatedAction(action: String): Boolean = action in setOf(
    "menu", "home", "back", "recent", "settings", "apps", "search",
    "quick_settings", "favorite_toggle", "play_pause", "mute",
    "open_haytv", "open_hayapps", "open_haygame", "open_hayfeed", "open_haybook"
)

/**
 * Çift/çoklu tuş tetiklemesini engelleyen zaman pencereli dedup sınıfı.
 * MainActivity, Erişilebilirlik Servisi ve HayCast arasındaki aynı anlık tekrarları bastırır.
 */
class FocusKeyDeduplicator(private val defaultWindowMs: Long = 80L) {
    private val lastSeenMs = HashMap<String, Long>()

    @Synchronized
    fun shouldAccept(signature: String, nowMs: Long, windowMs: Long = defaultWindowMs): Boolean {
        if (signature.isBlank()) return true
        val prev = lastSeenMs[signature]
        if (prev != null && abs(nowMs - prev) in 0L until windowMs) return false
        if (lastSeenMs.size > 64) lastSeenMs.clear()
        lastSeenMs[signature] = nowMs
        return true
    }

    @Synchronized
    fun reset() {
        lastSeenMs.clear()
    }
}

/**
 * HayalOS merkezi odak hafızası, güvenli FocusRequester ve geliştirici teşhis halkası.
 */
internal object HayalFocusHub {
    val memory = FocusMemoryStore()
    val dialogStack = DialogFocusStack()
    val requesters = FocusRequesterRegistry<FocusRequester>(maxEntries = 512)
    val keyDeduplicator = FocusKeyDeduplicator(defaultWindowMs = 80L)
    val debugOverlayEnabled = mutableStateOf(false)
    val lastFocusedLabel = mutableStateOf("Yok")
    val previousFocusedLabel = mutableStateOf("Yok")
    val lastDirectionKey = mutableStateOf("-")
    val lastCommandSource = mutableStateOf("-")
    val lastKeyCode = mutableIntStateOf(0)
    val lastTransitionMs = mutableLongStateOf(0L)
    val blockedDuplicateCount = mutableIntStateOf(0)
    val dialogDepth = mutableIntStateOf(0)
    val lastRestoreTarget = mutableStateOf("-")
    val lastRestoreResult = mutableStateOf("-")
    val lastScrollSummary = mutableStateOf("-")
    val lastVisibleState = mutableStateOf(true)
    val revision = mutableIntStateOf(0)
    private val navEpoch = AtomicLong(0L)
    private val dialogEpoch = AtomicLong(0L)
    fun dialogGeneration(): Long = dialogEpoch.get()
    private val lazyRestorers = ConcurrentHashMap<String, (FocusRestoreFrame, Long, Long) -> Unit>()

    fun registerLazyRestorer(section: String, restore: (FocusRestoreFrame, Long, Long) -> Unit) {
        lazyRestorers[section] = restore
    }

    fun unregisterLazyRestorer(section: String, restore: (FocusRestoreFrame, Long, Long) -> Unit) {
        lazyRestorers.remove(section, restore)
    }

    fun dispatchRestore(frame: FocusRestoreFrame, epoch: Long, generation: Long) {
        if (userNavigationEpoch() != epoch || dialogGeneration() != generation) return
        val restore = lazyRestorers[frame.openerSection]
        if (restore != null) restore(frame, epoch, generation)
        else requestRestore(frame.openerSection, frame.openerKey, epoch)
    }
    private var lastFocusChangedAt = 0L
    private val transitions = ArrayDeque<String>(32)

    fun userNavigationEpoch(): Long = navEpoch.get()

    fun markUserNavigation() {
        navEpoch.incrementAndGet()
    }

    fun currentFocusPair(): Pair<String, String>? {
        val parts = lastFocusedLabel.value.split(':', limit = 2)
        return if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank() && lastFocusedLabel.value != "Yok") {
            parts[0] to parts[1]
        } else null
    }

    @Synchronized
    fun pushDialog(dialogId: String = "modal"): FocusRestoreFrame {
        val pair = currentFocusPair() ?: ("" to "")
        val contentId = if (pair.first.isNotBlank()) memory.lastContentId(pair.first).orEmpty() else ""
        val frame = dialogStack.push(dialogId, pair.first, pair.second, contentId, memory.lastIndex(pair.first))
        dialogEpoch.incrementAndGet()
        dialogDepth.intValue = dialogStack.depth()
        return frame
    }

    @Synchronized
    fun popDialog(dialogId: String = "modal"): FocusRestoreFrame? {
        val frame = dialogStack.pop(dialogId)
        if (frame != null) dialogEpoch.incrementAndGet()
        dialogDepth.intValue = dialogStack.depth()
        return frame
    }

    @Synchronized
    fun popDialogForRestore(dialogId: String): FocusRestoreFrame? {
        val before = dialogStack.depth()
        val frame = dialogStack.popForRestore(dialogId)
        if (dialogStack.depth() != before) dialogEpoch.incrementAndGet()
        dialogDepth.intValue = dialogStack.depth()
        return frame
    }

    fun registerRequester(
        section: String,
        key: String,
        requester: FocusRequester,
        contentId: String = "",
        index: Int = -1,
        visible: Boolean = true,
        enabled: Boolean = true
    ) {
        requesters.register(section, key, requester, contentId, index, visible, enabled)
    }

    fun unregisterRequester(section: String, key: String, requester: FocusRequester? = null) {
        requesters.unregister(section, key, requester)
    }

    /**
     * Gerçek FocusRequester kullanarak odak geri yükler.
     * Kullanıcı yön tuşuyla hareket etmeye başladıysa (epoch değiştiyse) isteği iptal eder.
     */
    fun requestRestore(
        section: String,
        key: String,
        expectedEpoch: Long = userNavigationEpoch(),
        fallbackToNearest: Boolean = true
    ): FocusRestoreResult {
        if (section.isBlank() || key.isBlank()) return FocusRestoreResult.EMPTY_LIST
        if (userNavigationEpoch() != expectedEpoch) {
            return recordRestore("$section:$key", FocusRestoreResult.CANCELED_BY_USER)
        }
        val direct = requesters.lookup(section, key)
        if (direct != null && direct.visible && direct.enabled) {
            val req = direct.ref.get()
            if (req != null) {
                // Compose 1.7 requestFocus() returns Unit. Only an actual focus event proves success.
                if (requesters.isFocused(section, key, req) ||
                    (req.safeRequest() && requesters.isFocused(section, key, req))) {
                    return recordRestore("$section:$key", FocusRestoreResult.OK)
                }
                return recordRestore("$section:$key", FocusRestoreResult.NOT_GRANTED)
            }
        }
        if (!fallbackToNearest) return recordRestore("$section:$key", when {
            direct != null && !direct.visible -> FocusRestoreResult.HIDDEN
            direct != null && !direct.enabled -> FocusRestoreResult.DISABLED
            else -> FocusRestoreResult.MISSING_REQUESTER
        })
        val candidates = requesters.sectionEntries(section).filter { it.visible && it.enabled && it.key != key }
        if (candidates.isEmpty()) return recordRestore("$section:$key", FocusRestoreResult.MISSING_REQUESTER)
        val savedContent = memory.lastContentId(section)
        val savedIndex = direct?.index?.takeIf { it >= 0 } ?: memory.lastIndex(section).coerceAtLeast(0)
        val fallback = candidates.firstOrNull { !savedContent.isNullOrBlank() && it.contentId == savedContent }
            ?: candidates.minWithOrNull(compareBy<FocusRequesterRegistry.Entry<FocusRequester>> {
                if (it.index >= 0) kotlin.math.abs(it.index.toLong() - savedIndex.toLong()) else Long.MAX_VALUE
            }.thenBy { it.index }.thenBy { it.key }) ?: return recordRestore("$section:$key", FocusRestoreResult.MISSING_REQUESTER)
        val req = fallback.ref.get()
        return if (req != null && (requesters.isFocused(section, fallback.key, req) ||
                (req.safeRequest() && requesters.isFocused(section, fallback.key, req)))) {
            recordRestore("$section:${fallback.key}", FocusRestoreResult.FALLBACK_NEAREST)
        } else {
            recordRestore("$section:$key", FocusRestoreResult.NOT_GRANTED)
        }
    }

    private fun recordRestore(target: String, result: FocusRestoreResult): FocusRestoreResult {
        if (debugOverlayEnabled.value) {
            lastRestoreTarget.value = target
            lastRestoreResult.value = result.label
        }
        return result
    }

    @Synchronized
    fun rememberItem(section: String, key: String, index: Int = -1, contentId: String = "", visible: Boolean = true) {
        val prev = memory.lastKey(section)
        val prevLabel = lastFocusedLabel.value
        memory.remember(section, key, index, contentId)
        val entry = "$section:$key"
        val now = SystemClock.elapsedRealtime()
        if (entry != prevLabel) {
            previousFocusedLabel.value = prevLabel
            if (lastFocusChangedAt > 0L) lastTransitionMs.longValue = (now - lastFocusChangedAt).coerceAtLeast(0L)
            lastFocusChangedAt = now
        }
        lastFocusedLabel.value = entry
        if (debugOverlayEnabled.value) lastVisibleState.value = visible
        if (prev != key) {
            val max = HayalImageCache.currentBudget.maxFocusTransitions
            while (transitions.size >= max) transitions.removeFirst()
            transitions.addLast(entry)
            revision.intValue++
        }
    }

    fun recordKeyEvent(source: String, keyCode: Int, directionLabel: String? = null) {
        if (directionLabel != null && (directionLabel.contains("Yukarı") || directionLabel.contains("Aşağı") ||
                directionLabel.contains("Sağ") || directionLabel.contains("Sol") ||
                directionLabel.startsWith("dpad_") || directionLabel == "up" || directionLabel == "down" ||
                directionLabel == "left" || directionLabel == "right")
        ) {
            markUserNavigation()
        }
        if (!debugOverlayEnabled.value) return
        lastCommandSource.value = source
        lastKeyCode.intValue = keyCode
        if (!directionLabel.isNullOrBlank()) lastDirectionKey.value = directionLabel
    }

    fun recordScroll(section: String, index: Int, offset: Int) {
        memory.rememberScroll(section, index, offset)
        if (debugOverlayEnabled.value) {
            lastScrollSummary.value = "$section #$index (${offset}px)"
        }
    }

    fun recordBlockedDuplicate() {
        blockedDuplicateCount.intValue++
    }

    fun restoreOrNearest(section: String, validKeys: List<String>): String? =
        memory.resolveRestoreKey(section, validKeys)

    @Synchronized
    fun recentTransitions(): List<String> = transitions.toList().asReversed()

    fun shouldAcceptKey(signature: String, windowMs: Long = 80L): Boolean {
        val accepted = keyDeduplicator.shouldAccept(signature, SystemClock.elapsedRealtime(), windowMs)
        if (!accepted) recordBlockedDuplicate()
        return accepted
    }
}

/** Kayıtlı ve kaldırıldığında otomatik temizlenen FocusRequester oluşturur. */
@Composable
internal fun rememberHayalFocusRequester(
    section: String,
    key: String,
    contentId: String = "",
    index: Int = -1,
    visible: Boolean = true,
    enabled: Boolean = true,
    existingRequester: FocusRequester? = null
): FocusRequester {
    val requester = remember(section, key, existingRequester) { existingRequester ?: FocusRequester() }
    DisposableEffect(section, key, contentId, index, visible, enabled, requester) {
        HayalFocusHub.registerRequester(section, key, requester, contentId, index, visible, enabled)
        onDispose { HayalFocusHub.unregisterRequester(section, key, requester) }
    }
    return requester
}

/**
 * Her dialog için bağımsız LIFO odak yığını ve gerçek geri yükleme koruması.
 * Açılışta opsiyonel ilk öğeye odaklanır, kapanışta açan bileşene geri döner.
 */
@Composable
internal fun HayalDialogFocusGuard(
    dialogId: String,
    firstFocusRequester: FocusRequester? = null
) {
    DisposableEffect(dialogId) {
        HayalFocusHub.pushDialog(dialogId)
        onDispose {
            val popped = HayalFocusHub.popDialogForRestore(dialogId)
            if (popped != null && popped.openerSection.isNotBlank() && popped.openerKey.isNotBlank()) {
                val closeEpoch = HayalFocusHub.userNavigationEpoch()
                val closeGeneration = HayalFocusHub.dialogGeneration()
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                    // Yeni dialog açılırsa veya kullanıcı gezinirse eski istek geçersizdir.
                    if (HayalFocusHub.userNavigationEpoch() == closeEpoch &&
                        HayalFocusHub.dialogGeneration() == closeGeneration) {
                        HayalFocusHub.dispatchRestore(popped, closeEpoch, closeGeneration)
                    }
                }, 48L)
            }
        }
    }
    if (firstFocusRequester != null) {
        LaunchedEffect(dialogId, firstFocusRequester) {
            val epoch = HayalFocusHub.userNavigationEpoch()
            delay(80L)
            if (HayalFocusHub.userNavigationEpoch() == epoch) {
                firstFocusRequester.safeRequest()
            }
        }
    }
}

/** Resolve the original content before falling back to its nearest surviving index. */
internal fun resolveLazyFocusIndex(keys: List<String>, requestedKey: String, previousIndex: Int): Int {
    if (keys.isEmpty()) return -1
    val exact = keys.indexOf(requestedKey)
    return if (exact >= 0) exact else previousIndex.coerceIn(0, keys.lastIndex)
}

/** Each list owns its restoration job; disappearing lists cancel pending work. */
@Composable
internal fun BindHayalLazyFocusRestore(
    section: String,
    keys: List<String>,
    isVisible: (Int) -> Boolean,
    scrollTo: suspend (Int) -> Unit
) {
    val latestKeys = rememberUpdatedState(keys)
    val latestVisible = rememberUpdatedState(isVisible)
    val latestScroll = rememberUpdatedState(scrollTo)
    val scope = rememberCoroutineScope()
    DisposableEffect(section, scope) {
        var pending: Job? = null
        val restore: (FocusRestoreFrame, Long, Long) -> Unit = { frame, epoch, generation ->
            pending?.cancel()
            pending = scope.launch {
                fun valid() = HayalFocusHub.userNavigationEpoch() == epoch &&
                    HayalFocusHub.dialogGeneration() == generation
                if (!valid()) return@launch
                val initial = latestKeys.value
                val preferred = initial.firstOrNull { it == frame.openerKey } ?: initial.firstOrNull { frame.openerContentId.isNotBlank() && (it == frame.openerContentId || it.endsWith(":${frame.openerContentId}")) } ?: frame.openerKey
                val index = resolveLazyFocusIndex(initial, preferred, frame.openerIndex)
                if (index < 0) return@launch
                val target = initial[index]
                repeat(6) {
                    if (!valid()) return@launch
                    val currentIndex = latestKeys.value.indexOf(target)
                    if (currentIndex < 0) return@launch
                    if (!latestVisible.value(currentIndex)) {
                        try {
                            latestScroll.value(currentIndex)
                        } catch (cancelled: kotlinx.coroutines.CancellationException) {
                            throw cancelled
                        } catch (_: IndexOutOfBoundsException) {
                            return@launch
                        }
                    }
                    withFrameNanos { }
                    if (!valid()) return@launch
                    val result = HayalFocusHub.requestRestore(section, target, epoch, fallbackToNearest = false)
                    if (result == FocusRestoreResult.OK || result == FocusRestoreResult.CANCELED_BY_USER) return@launch
                    delay(32L)
                }
                // Do not jump to unrelated mounted content if the target is still unavailable.
            }
        }
        HayalFocusHub.registerLazyRestorer(section, restore)
        onDispose {
            pending?.cancel()
            HayalFocusHub.unregisterLazyRestorer(section, restore)
        }
    }
}

/** ScrollAnchor destekli LazyListState: indeks sınırlandırmalı geri yükleme ve yerleşim sonrası kayıt. */
@Composable
internal fun rememberHayalLazyListState(section: String, itemCount: Int = -1): LazyListState {
    val anchor = remember(section) { HayalFocusHub.memory.restoreScroll(section, if (itemCount == 0) -1 else itemCount) }
    val state = key(section) { rememberLazyListState(anchor.index, anchor.offset) }
    LaunchedEffect(section, state) {
        val epoch = HayalFocusHub.userNavigationEpoch()
        val count = snapshotFlow { state.layoutInfo.totalItemsCount }.first { it > 0 }
        val target = clampScrollAnchor(anchor, count)
        if (HayalFocusHub.userNavigationEpoch() == epoch && !state.isScrollInProgress &&
            (state.firstVisibleItemIndex != target.index || state.firstVisibleItemScrollOffset != target.offset)) {
            state.scrollToItem(target.index, target.offset)
        }
        snapshotFlow { Triple(state.isScrollInProgress, state.layoutInfo.totalItemsCount, state.firstVisibleItemIndex to state.firstVisibleItemScrollOffset) }
            .filter { !it.first && it.second > 0 }
            .distinctUntilChanged()
            .collect { (_, _, pos) -> HayalFocusHub.recordScroll(section, pos.first, pos.second) }
    }
    DisposableEffect(section, state) {
        onDispose {
            if (state.layoutInfo.totalItemsCount > 0) HayalFocusHub.recordScroll(section, state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset)
        }
    }
    return state
}

/** ScrollAnchor destekli LazyGridState: indeks sınırlandırmalı ızgara kaydırma konumu. */
@Composable
internal fun rememberHayalLazyGridState(section: String, itemCount: Int = -1): LazyGridState {
    val anchor = remember(section) { HayalFocusHub.memory.restoreScroll(section, if (itemCount == 0) -1 else itemCount) }
    val state = key(section) { rememberLazyGridState(anchor.index, anchor.offset) }
    LaunchedEffect(section, state) {
        val epoch = HayalFocusHub.userNavigationEpoch()
        val count = snapshotFlow { state.layoutInfo.totalItemsCount }.first { it > 0 }
        val target = clampScrollAnchor(anchor, count)
        if (HayalFocusHub.userNavigationEpoch() == epoch && !state.isScrollInProgress &&
            (state.firstVisibleItemIndex != target.index || state.firstVisibleItemScrollOffset != target.offset)) {
            state.scrollToItem(target.index, target.offset)
        }
        snapshotFlow { Triple(state.isScrollInProgress, state.layoutInfo.totalItemsCount, state.firstVisibleItemIndex to state.firstVisibleItemScrollOffset) }
            .filter { !it.first && it.second > 0 }
            .distinctUntilChanged()
            .collect { (_, _, pos) -> HayalFocusHub.recordScroll(section, pos.first, pos.second) }
    }
    DisposableEffect(section, state) {
        onDispose {
            if (state.layoutInfo.totalItemsCount > 0) HayalFocusHub.recordScroll(section, state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset)
        }
    }
    return state
}

/** ScrollAnchor destekli klasik ScrollState (dikey/yatay kaydırılabilir alanlar). */
@Composable
internal fun rememberHayalScrollState(section: String): ScrollState {
    val savedOffset = remember(section) { HayalFocusHub.memory.restoreScroll(section).offset }
    val state = key(section) { rememberScrollState(savedOffset) }
    LaunchedEffect(section, state) {
        snapshotFlow { Triple(state.isScrollInProgress, state.maxValue, state.value) }
            .filter { !it.first && it.second in 1 until Int.MAX_VALUE }
            .distinctUntilChanged()
            .collect { (_, _, pos) -> HayalFocusHub.recordScroll(section, 0, pos) }
    }
    DisposableEffect(section, state) {
        onDispose { if (state.maxValue in 1 until Int.MAX_VALUE) HayalFocusHub.recordScroll(section, 0, state.value) }
    }
    return state
}

/** Compose 1.7: isteğin iletildiğini bildirir; başarı requesters.isFocused ile doğrulanır. */
internal fun FocusRequester.safeRequest(verifyFocus: (() -> Boolean)? = null): Boolean = runCatching {
    requestFocus()
    verifyFocus?.invoke() ?: true
}.getOrDefault(false)

/** Merkezi odak hafızasına kayıt bırakan yardımcı Modifier. */
internal fun Modifier.hayalRememberFocus(
    section: String,
    key: String,
    index: Int = -1,
    contentId: String = ""
): Modifier = onFocusChanged {
    if (it.isFocused) HayalFocusHub.rememberItem(section, key, index, contentId)
}

/**
 * Merkezi ses odağı koordinatörü (API 26+ AudioFocusRequest).
 * HayPlayer, HayBook TTS ve ezan/önizleme servislerinin aynı anda çakışmasını önler.
 */
internal object HayalAudioFocusCoordinator {
    enum class Owner { PLAYER, MULTIVIEW, HAYBOOK_TTS, HAYBOOK_AUDIO, HAYFEED_MEDIA, QURAN_AUDIO, ADHAN, PREVIEW, HAYCAST }

    private var activeOwner: Owner? = null
    private var activeRequest: AudioFocusRequest? = null
    private var activePauseCallback: (() -> Unit)? = null
    private var activeDuckCallback: ((Float) -> Unit)? = null
    private var audioManager: AudioManager? = null

    @Synchronized
    fun request(
        context: Context,
        owner: Owner,
        transient: Boolean = false,
        onPause: () -> Unit,
        onDuck: (Float) -> Unit = {}
    ): Boolean {
        val am = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        if (activeOwner != null && activeOwner != owner) {
            runCatching { activePauseCallback?.invoke() }
            abandonInternal(am)
        }
        val usage = when (owner) {
            Owner.HAYBOOK_TTS -> AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY
            Owner.ADHAN -> AudioAttributes.USAGE_ALARM
            else -> AudioAttributes.USAGE_MEDIA
        }
        val contentType = when (owner) {
            Owner.HAYBOOK_TTS -> AudioAttributes.CONTENT_TYPE_SPEECH
            else -> AudioAttributes.CONTENT_TYPE_MUSIC
        }
        val focusGain = if (transient) AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK else AudioManager.AUDIOFOCUS_GAIN
        val listener = AudioManager.OnAudioFocusChangeListener { change ->
            when (change) {
                AudioManager.AUDIOFOCUS_LOSS, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> onPause()
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> onDuck(0.25f)
                AudioManager.AUDIOFOCUS_GAIN -> onDuck(1.0f)
            }
        }
        val req = AudioFocusRequest.Builder(focusGain)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(usage)
                    .setContentType(contentType)
                    .build()
            )
            .setOnAudioFocusChangeListener(listener)
            .setWillPauseWhenDucked(owner == Owner.HAYBOOK_TTS)
            .build()
        val granted = runCatching { am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED }.getOrDefault(false)
        if (granted) {
            audioManager = am
            activeOwner = owner
            activeRequest = req
            activePauseCallback = onPause
            activeDuckCallback = onDuck
        }
        return granted
    }

    @Synchronized
    fun release(owner: Owner) {
        if (activeOwner != owner) return
        audioManager?.let { abandonInternal(it) }
    }

    @Synchronized
    fun currentOwner(): Owner? = activeOwner

    private fun abandonInternal(am: AudioManager) {
        activeRequest?.let { runCatching { am.abandonAudioFocusRequest(it) } }
        activeOwner = null
        activeRequest = null
        activePauseCallback = null
        activeDuckCallback = null
    }
}

enum class TaskKind(val staleAfterMs: Long, val maxRetries: Int, val label: String) {
    REFRESH(10L * 60_000L, 2, "Yenileme"),
    BACKUP(20L * 60_000L, 3, "Yedekleme"),
    UPDATE(15L * 60_000L, 2, "Güncelleme"),
    DOWNLOAD(60L * 60_000L, 3, "İndirme"),
    RECORDING(Long.MAX_VALUE / 4L, 0, "Kayıt"),
    CLEANUP(5L * 60_000L, 1, "Temizlik")
}

data class ActiveTaskInfo(
    val taskId: String,
    val kind: TaskKind,
    val startedAtMs: Long,
    val cancelAction: (() -> Unit)? = null
)

/**
 * Merkezi arka plan görev koordinatörü: görev türüne göre eşzamanlılık ve bayat kilit süresi uygular.
 * Aktif kayıt (RECORDING) görevleri 15 dakikalık bayat kilit nedeniyle asla düşürülmez.
 */
object HayalBackgroundTasks {
    const val DEFAULT_STALE_AFTER_MS = 15L * 60_000L
    private val running = ConcurrentHashMap<String, ActiveTaskInfo>()
    private val initialized = AtomicBoolean(false)

    fun tryStart(
        taskId: String,
        nowMs: Long = System.currentTimeMillis(),
        staleAfterMs: Long = DEFAULT_STALE_AFTER_MS
    ): Boolean = tryStart(taskId, TaskKind.REFRESH, nowMs, staleAfterMs, null)

    fun tryStart(
        taskId: String,
        kind: TaskKind,
        nowMs: Long = System.currentTimeMillis(),
        staleAfterMs: Long = kind.staleAfterMs,
        onCancel: (() -> Unit)? = null
    ): Boolean {
        initialized.set(true)
        val existing = running[taskId]
        val effectiveStale = if (existing?.kind == TaskKind.RECORDING) TaskKind.RECORDING.staleAfterMs else staleAfterMs
        if (existing != null && nowMs - existing.startedAtMs >= effectiveStale) {
            running.remove(taskId, existing)
        }
        return running.putIfAbsent(taskId, ActiveTaskInfo(taskId, kind, nowMs, onCancel)) == null
    }

    fun finish(taskId: String) {
        running.remove(taskId)
    }

    fun cancel(taskId: String): Boolean {
        val removed = running.remove(taskId) ?: return false
        runCatching { removed.cancelAction?.invoke() }
        return true
    }

    fun isRunning(taskId: String): Boolean = running.containsKey(taskId)

    fun isStale(
        taskId: String,
        nowMs: Long = System.currentTimeMillis(),
        staleAfterMs: Long = DEFAULT_STALE_AFTER_MS
    ): Boolean {
        val entry = running[taskId] ?: return false
        if (entry.kind == TaskKind.RECORDING) return false
        val limit = if (staleAfterMs == DEFAULT_STALE_AFTER_MS) entry.kind.staleAfterMs else staleAfterMs
        return nowMs - entry.startedAtMs >= limit
    }

    fun activeTasks(): List<String> = running.keys.toList().sorted()

    fun activeTaskInfos(): List<ActiveTaskInfo> = running.values.sortedBy { it.taskId }

    fun clearAll() {
        running.clear()
    }
}

/**
 * Çökme döngüsü / Güvenli Başlangıç karar motoru (saf Kotlin, kullanıcı verisi silmez).
 */
object CrashLoopPolicy {
    const val MAX_CRASHES_IN_WINDOW = 3
    const val WINDOW_MS = 120_000L

    /** Android ApplicationExitInfo neden kodlarında yalnızca gerçek çökmeleri ayırır. */
    fun isRealCrashExitReason(reason: Int): Boolean = reason in setOf(4, 5, 6, 7)

    /** Güvenli modun kendi içinde tekrar çökme döngüsü açmasını engeller. */
    fun canEnterSafeMode(timestampsMs: List<Long>, nowMs: Long, alreadyInSafeMode: Boolean): Boolean =
        !alreadyInSafeMode && shouldEnterSafeMode(timestampsMs, nowMs)

    fun shouldEnterSafeMode(timestampsMs: List<Long>, nowMs: Long): Boolean {
        val recent = timestampsMs.filter { nowMs - it in 0L..WINDOW_MS }
        return recent.size >= MAX_CRASHES_IN_WINDOW
    }

    fun appendTimestamp(existingCsv: String, nowMs: Long, keepMax: Int = 6): List<Long> {
        val parsed = existingCsv.split(',')
            .mapNotNull { it.trim().toLongOrNull() }
            .filter { nowMs - it in 0L..(WINDOW_MS * 10L) }
        return (parsed + nowMs).takeLast(keepMax)
    }
}

/**
 * Gerçek Android API tabanlı dış entegrasyon ve bileşen yetenek özeti.
 * Yapılandırılmamış OAuth / Cast SDK için asla sahte bağlantı göstermez.
 */
data class ExternalIntegrationSnapshot(
    val playServicesInstalled: Boolean,
    val driveDirectOAuthConfigured: Boolean,
    val driveBackupSafEnabled: Boolean,
    val castSdkBundled: Boolean,
    val speechRecognitionAvailable: Boolean,
    val voskComponentInstalled: Boolean,
    val primaryAbi: String
)

internal fun readExternalIntegrations(context: Context): ExternalIntegrationSnapshot {
    val pm = context.packageManager
    val gmsInstalled = runCatching {
        pm.getPackageInfo("com.google.android.gms", 0)
        true
    }.getOrDefault(false)
    val speechAvailable = runCatching {
        SpeechRecognizer.isRecognitionAvailable(context)
    }.getOrDefault(false)
    val voskInstalled = runCatching {
        HayalComponents.isInstalled(context, HayalComponent.SPEECH)
    }.getOrDefault(false)
    val abi = Build.SUPPORTED_ABIS.firstOrNull().orEmpty().ifBlank { "bilinmiyor" }
    return ExternalIntegrationSnapshot(
        playServicesInstalled = gmsInstalled,
        driveDirectOAuthConfigured = false, // Google Cloud OAuth istemci kimliği projede tanımlı değil.
        driveBackupSafEnabled = HayalCloudBackup.enabled(context),
        castSdkBundled = false, // Resmi Cast SDK + Receiver App ID bu yapıda gömülü değil; HayCast kullanılıyor.
        speechRecognitionAvailable = speechAvailable,
        voskComponentInstalled = voskInstalled,
        primaryAbi = abi
    )
}
