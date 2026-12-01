package com.hayalos.launcher.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.CopyOnWriteArrayList

/** İsteğe bağlı bildirim köprüsü. Kullanıcı Android ayarlarında açıkça erişim vermelidir. */
class HayalNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        instance = this
        restore(this)
        try { activeNotifications?.forEach { add(it) } } catch (_: Exception) {}
    }

    override fun onListenerDisconnected() { instance = null }

    override fun onNotificationPosted(sbn: StatusBarNotification?) { sbn?.let { add(it) } }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn?.let { item -> items.removeAll { it.key == item.key }; persist() }
    }

    private fun add(sbn: StatusBarNotification) {
        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(android.app.Notification.EXTRA_TITLE)?.toString().orEmpty()
        val body = extras.getCharSequence(android.app.Notification.EXTRA_TEXT)?.toString().orEmpty()
        if (title.isBlank() && body.isBlank()) return
        items.removeAll { it.key == sbn.key }
        items.add(0, Notice(sbn.key, title, body, sbn.packageName, sbn.postTime))
        while (items.size > 60) items.removeAt(items.lastIndex)
        persist()
    }

    companion object {
        data class Notice(val key: String, val title: String, val body: String, val packageName: String, val time: Long)
        val items = CopyOnWriteArrayList<Notice>()
        @Volatile var instance: HayalNotificationListener? = null
        private const val PREFS = "hayalos_notifications"
        private const val KEY_ITEMS = "active_items"

        fun restore(context: android.content.Context) {
            if (items.isNotEmpty()) return
            runCatching {
                val raw = context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE).getString(KEY_ITEMS, "[]") ?: "[]"
                val json = JSONArray(raw)
                for (i in 0 until json.length()) {
                    val o = json.getJSONObject(i)
                    items.add(Notice(o.optString("key"), o.optString("title"), o.optString("body"), o.optString("package"), o.optLong("time")))
                }
            }
        }

        private fun persist() {
            val service = instance ?: return
            runCatching {
                val json = JSONArray()
                items.take(60).forEach { n ->
                    json.put(JSONObject().put("key", n.key).put("title", n.title).put("body", n.body).put("package", n.packageName).put("time", n.time))
                }
                service.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE).edit().putString(KEY_ITEMS, json.toString()).apply()
            }
        }

        /** Yalnızca launcher listesini ve sistem bildirimlerini temizler (izin varsa). */
        fun clearAll() {
            try { instance?.cancelAllNotifications() } catch (_: Exception) {}
            items.clear()
            instance?.let { service ->
                service.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE).edit().remove(KEY_ITEMS).apply()
            }
        }
    }
}
