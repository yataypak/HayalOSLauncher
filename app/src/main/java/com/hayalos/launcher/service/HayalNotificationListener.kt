package com.hayalos.launcher.service

import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.app.Notification
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import androidx.core.graphics.drawable.toBitmap
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Android TV / Google TV bildirim köprüsü.
 * Kullanıcı erişimi sistem ayarlarından açıkça verir; servis yalnızca görünen bildirimleri okur.
 */
class HayalNotificationListener : NotificationListenerService() {

    override fun onCreate() {
        super.onCreate()
        appContext = applicationContext
        restore(applicationContext)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        connected = true
        lastError = ""
        restore(applicationContext)
        runCatching {
            activeNotifications?.sortedBy { it.postTime }?.forEach { add(it, announce = false) }
        }.onFailure { lastError = it.message.orEmpty() }
        persist(applicationContext)
    }

    override fun onListenerDisconnected() {
        connected = false
        instance = null
        super.onListenerDisconnected()
        // Android TV üretici yazılımları servisi zaman zaman ayırabiliyor; kullanıcı izni
        // hâlâ açıksa sistemin tekrar bağlanmasını iste.
        if (Build.VERSION.SDK_INT >= 24) {
            runCatching { requestRebind(ComponentName(this, HayalNotificationListener::class.java)) }
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn?.let { add(it) }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn?.let { item ->
            items.removeAll { it.key == item.key }
            stateStore.removeKey(item.key)
            persist(applicationContext)
        }
    }

    private fun add(sbn: StatusBarNotification, announce: Boolean = true) {
        val notification = sbn.notification ?: return
        val extras = notification.extras ?: android.os.Bundle.EMPTY
        val title = (
            extras.getCharSequence(Notification.EXTRA_TITLE)
                ?: extras.getCharSequence(Notification.EXTRA_TITLE_BIG)
            )?.toString()?.trim().orEmpty()
        val lines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            ?.map { it.toString().trim() }?.filter { it.isNotBlank() }?.joinToString(" • ").orEmpty()
        val body = (
            extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
                ?: extras.getCharSequence(Notification.EXTRA_TEXT)
                ?: extras.getCharSequence(Notification.EXTRA_SUB_TEXT)
            )?.toString()?.trim().orEmpty().ifBlank { lines }
        val mediaPlayback = notification.category == Notification.CATEGORY_TRANSPORT ||
            extras.containsKey("android.mediaSession")
        val appName = runCatching { applicationContext.packageManager.getApplicationLabel(applicationContext.packageManager.getApplicationInfo(sbn.packageName, 0)).toString() }.getOrDefault(sbn.packageName)
        val displayTitle = title.ifBlank { appName }
        val displayBody = body.ifBlank { notification.tickerText?.toString().orEmpty() }

        @Suppress("DEPRECATION")
        val image = runCatching {
            val picture = extras.get(Notification.EXTRA_PICTURE) as? Bitmap
            val largeIcon = extras.get(Notification.EXTRA_LARGE_ICON) ?: extras.get(Notification.EXTRA_LARGE_ICON_BIG)
            val largeBitmap = when (largeIcon) {
                is Bitmap -> largeIcon
                is Icon -> largeIcon.loadDrawable(applicationContext)?.toBitmap(320, 180)
                else -> null
            }
            val source = picture ?: largeBitmap
            source?.let { bitmap ->
                val scale = minOf(1f, 480f / maxOf(bitmap.width, bitmap.height).toFloat())
                if (scale < 1f) Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * scale).toInt().coerceAtLeast(1),
                    (bitmap.height * scale).toInt().coerceAtLeast(1),
                    true
                ) else bitmap
            }
        }.getOrNull()
        val previous = items.firstOrNull { it.key == sbn.key }
        val changed = previous == null || previous.title != displayTitle || previous.body != displayBody || previous.time != sbn.postTime
        val notice = Notice(sbn.key, displayTitle, displayBody, sbn.packageName, sbn.postTime, image, mediaPlayback)
        storeNotice(notice)
        if (changed) stateStore.removeKey(notice.key)
        if (announce && changed && !mediaPlayback && !stateStore.isMuted(sbn.packageName)) publishEvent(notice)
        persist(applicationContext)
    }

    companion object {
        data class Notice(
            val key: String,
            val title: String,
            val body: String,
            val packageName: String,
            val time: Long,
            val image: Bitmap? = null,
            val isMediaPlayback: Boolean = false
        )

        private const val PREFS = "hayalos_notifications"
        private const val KEY_ITEMS = "active_items"
        private const val KEY_READ_KEYS = "read_keys"
        private const val KEY_MUTED_PACKAGES = "muted_packages"
        private const val MAX_ITEMS = 60

        private val stateStore = com.hayalos.launcher.NotificationStateStore()
        @Volatile private var stateLoaded = false
        val items = CopyOnWriteArrayList<Notice>()
        data class NoticeEvent(val id: Long, val notice: Notice)
        private val eventSequence = java.util.concurrent.atomic.AtomicLong(0)
        private val eventHistory = CopyOnWriteArrayList<NoticeEvent>()
        fun latestEventId(): Long = eventSequence.get()
        fun eventsAfter(id: Long): List<NoticeEvent> = eventHistory.filter { it.id > id }.sortedBy { it.id }
        fun isRead(key: String): Boolean = stateStore.isRead(key)
        fun markRead(key: String) {
            if (stateStore.markRead(key)) persistState()
        }
        fun markAllRead() {
            if (stateStore.markAllRead(items.map { it.key })) persistState()
        }
        fun unreadCount(): Int = stateStore.unreadCount(items.map { it.key })
        fun isMuted(pkg: String): Boolean = stateStore.isMuted(pkg)
        fun toggleMute(pkg: String): Boolean {
            val muted = stateStore.toggleMute(pkg)
            persistState()
            return muted
        }
        @Synchronized private fun publishEvent(notice: Notice) {
            eventHistory.add(NoticeEvent(eventSequence.incrementAndGet(), notice))
            while (eventHistory.size > MAX_ITEMS) eventHistory.removeAt(0)
        }
        @Synchronized private fun storeNotice(notice: Notice) {
            items.removeAll { it.key == notice.key }
            items.add(0, notice)
            while (items.size > MAX_ITEMS) items.removeAt(items.lastIndex)
        }
        fun testInApp(context: Context) {
            appContext = context.applicationContext
            ensureStateLoaded(appContext)
            val now = System.currentTimeMillis()
            val notice = Notice("hayalos-test:$now", "HayalOS bildirim testi", "Uygulama içi bildirim sistemi çalışıyor.", context.packageName, now)
            storeNotice(notice)
            if (!stateStore.isMuted(context.packageName)) publishEvent(notice)
            persist()
        }
        fun accessAllowed(context: Context): Boolean = runCatching {
            val component = ComponentName(context, HayalNotificationListener::class.java)
            if (Build.VERSION.SDK_INT >= 27) (context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager).isNotificationListenerAccessGranted(component)
            else Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners").orEmpty().split(':').any { ComponentName.unflattenFromString(it) == component }
        }.getOrDefault(false)
        @Volatile var instance: HayalNotificationListener? = null
            private set
        @Volatile var connected: Boolean = false
            private set
        @Volatile var lastError: String = ""
            private set
        @Volatile private var appContext: Context? = null
        @Volatile private var lastRebindAttempt = -30_000L

        /** Kullanıcı erişimi daha önce açtıysa TV/Mi Box üretici yazılımı servisi ayırdığında yeniden bağlanmayı ister. */
        @Synchronized fun rebindIfAllowed(context: Context) {
            if (Build.VERSION.SDK_INT < 24 || connected || !accessAllowed(context)) return
            val now = android.os.SystemClock.elapsedRealtime()
            if (now - lastRebindAttempt < 15_000L) return
            lastRebindAttempt = now
            val component = ComponentName(context, HayalNotificationListener::class.java)
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ).orEmpty().split(':').any { ComponentName.unflattenFromString(it) == component }
            if (enabled || accessAllowed(context)) runCatching { NotificationListenerService.requestRebind(component) }
        }

        @Synchronized private fun ensureStateLoaded(context: Context?) {
            if (stateLoaded) return
            val safeContext = context?.applicationContext ?: return
            runCatching {
                val prefs = safeContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                val savedRead = prefs.getStringSet(KEY_READ_KEYS, emptySet()).orEmpty().toSet()
                val savedMuted = prefs.getStringSet(KEY_MUTED_PACKAGES, emptySet()).orEmpty().toSet()
                stateStore.markAllRead(savedRead)
                savedMuted.forEach { pkg -> if (!stateStore.isMuted(pkg)) stateStore.toggleMute(pkg) }
                stateLoaded = true
            }.onFailure { lastError = it.message.orEmpty() }
        }

        private fun persistState(context: Context? = appContext) {
            val safeContext = context?.applicationContext ?: return
            runCatching {
                safeContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putStringSet(KEY_READ_KEYS, HashSet(stateStore.readSnapshot()))
                    .putStringSet(KEY_MUTED_PACKAGES, HashSet(stateStore.mutedSnapshot()))
                    .apply()
            }.onFailure { lastError = it.message.orEmpty() }
        }

        @Synchronized fun restore(context: Context) {
            appContext = context.applicationContext
            ensureStateLoaded(appContext)
            if (items.isNotEmpty()) return
            runCatching {
                val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .getString(KEY_ITEMS, "[]") ?: "[]"
                val json = JSONArray(raw)
                for (i in 0 until json.length()) {
                    val o = json.optJSONObject(i) ?: continue
                    val key = o.optString("key")
                    if (key.isBlank()) continue
                    items.add(
                        Notice(
                            key,
                            o.optString("title"),
                            o.optString("body"),
                            o.optString("package"),
                            o.optLong("time"),
                            null,
                            o.optBoolean("mediaPlayback", false)
                        )
                    )
                }
            }.onFailure { lastError = it.message.orEmpty() }
        }

        private fun persist(context: Context? = appContext) {
            val safeContext = context?.applicationContext ?: return
            runCatching {
                stateStore.prune(items.map { it.key }.toSet())
                val json = JSONArray()
                items.take(MAX_ITEMS).forEach { notice ->
                    json.put(
                        JSONObject()
                            .put("key", notice.key)
                            .put("title", notice.title)
                            .put("body", notice.body)
                            .put("package", notice.packageName)
                            .put("time", notice.time)
                            .put("mediaPlayback", notice.isMediaPlayback)
                    )
                }
                safeContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_ITEMS, json.toString())
                    .putStringSet(KEY_READ_KEYS, HashSet(stateStore.readSnapshot()))
                    .putStringSet(KEY_MUTED_PACKAGES, HashSet(stateStore.mutedSnapshot()))
                    .apply()
            }.onFailure { lastError = it.message.orEmpty() }
        }

        /** Bildirim kartının kendi açma eylemini çalıştırır; saklanan eski kartlarda false döner. */
        fun openNotification(key: String): Boolean {
            val service = instance ?: return false
            return runCatching {
                val active = service.activeNotifications?.firstOrNull { it.key == key } ?: return false
                val pendingIntent = active.notification.contentIntent ?: return false
                pendingIntent.send()
                markRead(key)
                true
            }.getOrDefault(false)
        }

        /** Only explicit, current notification actions; never fabricate a reply or reaction. */
        data class FeedAction(val index: Int, val title: String, val reply: Boolean)
        private fun currentNotification(key: String, pkg: String): StatusBarNotification? =
            runCatching { instance?.activeNotifications?.firstOrNull { it.key == key && it.packageName == pkg } }.getOrNull()

        /** Messaging sources are opt-in and limited to currently active notifications.
         * Do not restore dismissed messages from the general notification history. */
        fun activeFeedMessages(context: Context, packages: Set<String>): List<Notice> {
            if (packages.isEmpty() || !accessAllowed(context)) return emptyList()
            return runCatching {
                val active = instance?.activeNotifications.orEmpty().filter { sbn ->
                    sbn.packageName in packages &&
                        (sbn.notification.category == Notification.CATEGORY_MESSAGE ||
                            sbn.notification.actions.orEmpty().any { action -> action.remoteInputs.orEmpty().any { it.allowFreeFormInput } }) &&
                        (sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY) == 0
                }.associateBy { it.key }
                items.filter { notice -> active[notice.key]?.let { it.packageName == notice.packageName && it.postTime == notice.time } == true && !notice.isMediaPlayback }
            }.getOrDefault(emptyList())
        }

        fun feedActions(context: Context, key: String, pkg: String, timestamp: Long): List<FeedAction> {
            if (!accessAllowed(context)) return emptyList()
            val notification = currentNotification(key, pkg)?.takeIf { it.postTime == timestamp }?.notification ?: return emptyList()
            return notification.actions.orEmpty().mapIndexedNotNull { index, action ->
                if (action.actionIntent == null) return@mapIndexedNotNull null
                val inputs = action.remoteInputs.orEmpty()
                if (inputs.isNotEmpty() && (inputs.size != 1 || !inputs[0].allowFreeFormInput)) return@mapIndexedNotNull null
                // Expose only direct text reply and reactions expressly supplied by the source.
                val semantic = if (Build.VERSION.SDK_INT >= 28) action.semanticAction else 0
                if (inputs.isEmpty() && semantic !in setOf(Notification.Action.SEMANTIC_ACTION_THUMBS_UP, Notification.Action.SEMANTIC_ACTION_THUMBS_DOWN)) return@mapIndexedNotNull null
                FeedAction(index, action.title?.toString().orEmpty().ifBlank { if (inputs.isNotEmpty()) "Yanıtla" else "Tepki ver" }, inputs.isNotEmpty())
            }
        }

        fun sendFeedAction(context: Context, key: String, pkg: String, timestamp: Long, chosen: FeedAction, message: String): Boolean = runCatching {
            if (!feedActions(context, key, pkg, timestamp).contains(chosen)) return false
            val notification = currentNotification(key, pkg)?.takeIf { it.postTime == timestamp }?.notification ?: return false
            val action = notification.actions?.getOrNull(chosen.index) ?: return false
            val pending = action.actionIntent ?: return false
            if (pending.creatorPackage != pkg) return false
            if (chosen.reply) {
                val inputs = action.remoteInputs ?: return false
                val input = inputs.singleOrNull()?.takeIf { it.allowFreeFormInput } ?: return false
                val body = message.trim().take(4000)
                if (body.isBlank()) return false
                val intent = android.content.Intent()
                val results = android.os.Bundle().apply { putCharSequence(input.resultKey, body) }
                android.app.RemoteInput.addResultsToIntent(inputs, intent, results)
                pending.send(context, 0, intent)
            } else pending.send()
            true
        }.getOrDefault(false)

        /** Tek bildirimi HayalOS geçmişinden ve izin varsa Android bildirim çekmecesinden kaldırır. */
        fun dismiss(key: String): Boolean {
            val existed = items.any { it.key == key }
            instance?.let { service -> runCatching { service.cancelNotification(key) } }
            items.removeAll { it.key == key }
            stateStore.removeKey(key)
            persist()
            return existed
        }

        /** HayalOS listesini temizler; Android'in sistem bildirimlerini topluca silmez. */
        fun clearAll() {
            items.clear()
            stateStore.clearReadKeys()
            persist()
        }
    }
}
