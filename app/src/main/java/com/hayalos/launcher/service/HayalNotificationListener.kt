package com.hayalos.launcher.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import java.util.concurrent.CopyOnWriteArrayList

/** İsteğe bağlı bildirim köprüsü. Kullanıcı Android ayarlarında açıkça erişim vermelidir. */
class HayalNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        instance = this
        try { activeNotifications?.forEach { add(it) } } catch (_: Exception) {}
    }

    override fun onListenerDisconnected() { instance = null }

    override fun onNotificationPosted(sbn: StatusBarNotification?) { sbn?.let { add(it) } }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn?.let { item -> items.removeAll { it.key == item.key } }
    }

    private fun add(sbn: StatusBarNotification) {
        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(android.app.Notification.EXTRA_TITLE)?.toString().orEmpty()
        val body = extras.getCharSequence(android.app.Notification.EXTRA_TEXT)?.toString().orEmpty()
        if (title.isBlank() && body.isBlank()) return
        items.removeAll { it.key == sbn.key }
        items.add(0, Notice(sbn.key, title, body, sbn.packageName, sbn.postTime))
        while (items.size > 60) items.removeAt(items.lastIndex)
    }

    companion object {
        data class Notice(val key: String, val title: String, val body: String, val packageName: String, val time: Long)
        val items = CopyOnWriteArrayList<Notice>()
        @Volatile var instance: HayalNotificationListener? = null

        /** Yalnızca launcher listesini ve sistem bildirimlerini temizler (izin varsa). */
        fun clearAll() {
            try { instance?.cancelAllNotifications() } catch (_: Exception) {}
            items.clear()
        }
    }
}
