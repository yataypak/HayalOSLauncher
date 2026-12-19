package com.hayalos.launcher

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first

/** Kullanıcı ayarlarının taşınabilir yedeği. PIN özeti ve tuzları bilerek dışarıda bırakılır. */
object HayalBackup {
    private const val FORMAT = 1
    private val protectedKeys = setOf("pin_hash", "pin_salt")
    private val appearancePreferenceFiles = listOf(
        "hayalos_unified_home",
        "hayalos_top_nav_buttons",
        "hayalos_top_menu_buttons",
        "hayalos_top_icon_appearance",
        "hayalos_theme_element_appearance",
        "hayalos_top_menu_frame",
        "hayalos_shelf_title_appearance",
        "hayalos_shelf_category_labels",
        "hayalos_weather_appearance",
        "hayalos_side_dock",
        "hayalos_news_ticker",
        "hayalos_remote_focus",
        "hayalos_notifications",
        "hayalos_settings_ui",
        "hayalos_network_privacy",
        "haytv_player",
        "haytv_multiview"
    )

    fun create(
        context: Context,
        includeWidgets: Boolean = true,
        includePrayer: Boolean = true,
        includeFeedSources: Boolean = true,
        includeUpdates: Boolean = true,
        includeDockAppearance: Boolean = true,
        includeIcons: Boolean = true,
        includeContinueMedia: Boolean = true,
        includeContentUpdates: Boolean = true
    ): String {
        val root = JSONObject()
            .put("application", "com.hayalos.launcher")
            .put("format", FORMAT)
            .put("createdAt", System.currentTimeMillis())
        val main = context.getSharedPreferences("hayalos_v2", Context.MODE_PRIVATE)
        val advanced = context.getSharedPreferences("hayalos_advanced", Context.MODE_PRIVATE)
        val widgets = context.getSharedPreferences("hayalos_widget_layout", Context.MODE_PRIVATE)
        val prayer = context.getSharedPreferences("hayalos_prayer", Context.MODE_PRIVATE)
        val feeds = context.getSharedPreferences("hayalos_feed_sources", Context.MODE_PRIVATE)
        val updates = context.getSharedPreferences("hayalos_update", Context.MODE_PRIVATE)
        val dockAppearance = context.getSharedPreferences("hayalos_dock_appearance", Context.MODE_PRIVATE)
        val icons = context.getSharedPreferences("hayalos_icons", Context.MODE_PRIVATE)
        val continueMedia = context.getSharedPreferences("hayalos_continue", Context.MODE_PRIVATE)
        val contentUpdates = context.getSharedPreferences("hayalos_content_updates", Context.MODE_PRIVATE)
        root.put("launcher", encode(main.all))
        root.put("advanced", encode(advanced.all.filterKeys { it !in protectedKeys }))
        if (includeWidgets) root.put("widgets", encode(widgets.all))
        if (includePrayer) root.put("prayer", encode(prayer.all))
        if (includeFeedSources) root.put("feedSources", encode(feeds.all))
        if (includeUpdates) root.put("updates", encode(updates.all))
        if (includeDockAppearance) root.put("dockAppearance", encode(dockAppearance.all))
        if (includeDockAppearance) {
            val appearance = JSONObject()
            appearancePreferenceFiles.forEach { name ->
                val values = context.getSharedPreferences(name, Context.MODE_PRIVATE).all
                if (values.isNotEmpty()) appearance.put(name, encode(values))
            }
            root.put("appearance", appearance)
        }
        if (includeIcons) root.put("icons", encode(icons.all))
        if (includeContinueMedia) root.put("continueMedia", encode(continueMedia.all))
        if (includeContentUpdates) root.put("contentUpdates", encode(contentUpdates.all.filterKeys { it != "last_check" }))
        val dataStoreValues = runBlocking(Dispatchers.IO) {
            HayalSettingsRepository(context).configValues().first()
        }
        root.put("dataStore", encode(dataStoreValues.filterKeys { it !in protectedKeys }))
        return root.toString(2)
    }

    fun restore(context: Context, source: String): Boolean {
        return runCatching {
            // Yedek dosyası bozuk veya beklenmedik büyüklükteyse hiçbir ayara dokunma.
            require(source.isNotBlank() && source.length <= 5 * 1024 * 1024) { "Yedek dosyası boş veya 5 MB sınırını aşıyor." }
            val root = JSONObject(source)
            require(root.optString("application") == "com.hayalos.launcher") { "Bu dosya HayalOS yedeği değil." }
            require(root.optInt("format", -1) == FORMAT) { "Yedek biçimi desteklenmiyor." }
            require(root.has("launcher") && root.has("advanced")) { "Yedek dosyasında zorunlu ayarlar eksik." }
            val launcher = decode(root.getJSONObject("launcher"))
            val advanced = decode(root.getJSONObject("advanced"))
            require(launcher.isNotEmpty()) { "Yedek dosyasında ana launcher ayarı bulunamadı." }
            val widgets = root.optJSONObject("widgets")?.let(::decode).orEmpty()
            val prayer = root.optJSONObject("prayer")?.let(::decode).orEmpty()
            val feeds = root.optJSONObject("feedSources")?.let(::decode).orEmpty()
            val updates = root.optJSONObject("updates")?.let(::decode).orEmpty()
            val dockAppearance = root.optJSONObject("dockAppearance")?.let(::decode).orEmpty()
            val appearance = root.optJSONObject("appearance")
            val icons = root.optJSONObject("icons")?.let(::decode).orEmpty()
            val continueMedia = root.optJSONObject("continueMedia")?.let(::decode).orEmpty()
            val contentUpdates = root.optJSONObject("contentUpdates")?.let(::decode).orEmpty()
            val dataStore = root.optJSONObject("dataStore")?.let(::decode).orEmpty()
            val mainPrefs = context.getSharedPreferences("hayalos_v2", Context.MODE_PRIVATE)
            val advancedPrefs = context.getSharedPreferences("hayalos_advanced", Context.MODE_PRIVATE)
            val widgetPrefs = context.getSharedPreferences("hayalos_widget_layout", Context.MODE_PRIVATE)
            val prayerPrefs = context.getSharedPreferences("hayalos_prayer", Context.MODE_PRIVATE)
            val feedPrefs = context.getSharedPreferences("hayalos_feed_sources", Context.MODE_PRIVATE)
            val updatePrefs = context.getSharedPreferences("hayalos_update", Context.MODE_PRIVATE)
            val dockAppearancePrefs = context.getSharedPreferences("hayalos_dock_appearance", Context.MODE_PRIVATE)
            val iconPrefs = context.getSharedPreferences("hayalos_icons", Context.MODE_PRIVATE)
            val continuePrefs = context.getSharedPreferences("hayalos_continue", Context.MODE_PRIVATE)
            val contentUpdatePrefs = context.getSharedPreferences("hayalos_content_updates", Context.MODE_PRIVATE)
            val mainEditor = mainPrefs.edit().clear()
            applyValues(mainEditor, launcher)
            val advancedEditor = advancedPrefs.edit()
            advancedPrefs.all.keys.filterNot { it in protectedKeys }.forEach { advancedEditor.remove(it) }
            applyValues(advancedEditor, advanced.filterKeys { it !in protectedKeys })
            val widgetEditor = if (root.has("widgets")) widgetPrefs.edit().clear() else widgetPrefs.edit()
            applyValues(widgetEditor, widgets)
            val prayerEditor = if (root.has("prayer")) prayerPrefs.edit().clear() else prayerPrefs.edit()
            applyValues(prayerEditor, prayer)
            val feedEditor = if (root.has("feedSources")) feedPrefs.edit().clear() else feedPrefs.edit()
            applyValues(feedEditor, feeds)
            val updateEditor = if (root.has("updates")) updatePrefs.edit().clear() else updatePrefs.edit()
            applyValues(updateEditor, updates)
            val dockAppearanceEditor = if (root.has("dockAppearance")) dockAppearancePrefs.edit().clear() else dockAppearancePrefs.edit()
            applyValues(dockAppearanceEditor, dockAppearance)
            val appearanceEditors = appearancePreferenceFiles.mapNotNull { name ->
                val values = appearance?.optJSONObject(name)?.let(::decode) ?: return@mapNotNull null
                name to context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear().also { applyValues(it, values) }
            }
            val iconEditor = if (root.has("icons")) iconPrefs.edit().clear() else iconPrefs.edit()
            applyValues(iconEditor, icons)
            val continueEditor = if (root.has("continueMedia")) continuePrefs.edit().clear() else continuePrefs.edit()
            applyValues(continueEditor, continueMedia)
            val contentUpdateEditor = if (root.has("contentUpdates")) contentUpdatePrefs.edit().clear() else contentUpdatePrefs.edit()
            applyValues(contentUpdateEditor, contentUpdates.filterKeys { it != "last_check" })
            // Local downloaded catalog files are not part of this JSON; force a fresh check on the restored device.
            contentUpdateEditor.remove("last_check")
            require(
                mainEditor.commit() && advancedEditor.commit() && widgetEditor.commit() &&
                    prayerEditor.commit() && feedEditor.commit() && updateEditor.commit() &&
                    dockAppearanceEditor.commit() && iconEditor.commit() && continueEditor.commit() && contentUpdateEditor.commit() &&
                    appearanceEditors.all { (_, editor) -> editor.commit() }
            )
            runBlocking(Dispatchers.IO) {
                HayalSettingsRepository(context).restoreConfigValues(
                    launcher + advanced.filterKeys { it !in protectedKeys } + dataStore.filterKeys { it !in protectedKeys }
                )
                syncLibrary(context, launcher)
            }
            true
        }.getOrDefault(false)
    }

    suspend fun syncLibrary(context: Context, values: Map<String, Any>) {
        val hasLibraryData = values.keys.any { key ->
            key in setOf("fav", "hidden", "dock", "app_widgets") ||
                key.startsWith("cnt.") || key.startsWith("last.") || key.startsWith("name.")
        }
        if (!hasLibraryData) return
        val favorites = (values["fav"] as? Set<*>)?.filterIsInstance<String>()?.toSet().orEmpty()
        val hidden = (values["hidden"] as? Set<*>)?.filterIsInstance<String>()?.toSet().orEmpty()
        val dock = (values["dock"] as? String).orEmpty().split(",").filter { it.isNotBlank() }
        val counts = values.filterKeys { it.startsWith("cnt.") }
        val last = values.filterKeys { it.startsWith("last.") }
        val names = values.filterKeys { it.startsWith("name.") }
        val packages = (favorites + hidden + dock +
            counts.keys.map { it.removePrefix("cnt.") } +
            last.keys.map { it.removePrefix("last.") } +
            names.keys.map { it.removePrefix("name.") }).toSet()
        val rows = packages.map { pkg ->
            AppUsageEntity(
                packageName = pkg,
                launchCount = counts["cnt.$pkg"] as? Int ?: 0,
                lastLaunched = last["last.$pkg"] as? Long ?: 0L,
                customName = names["name.$pkg"] as? String ?: "",
                favorite = pkg in favorites,
                hidden = pkg in hidden,
                dockPosition = dock.indexOf(pkg)
            )
        }
        val dao = HayalDatabase.get(context).appUsage()
        dao.clear()
        if (rows.isNotEmpty()) dao.upsertAll(rows)
    }

    private fun encode(values: Map<String, *>): JSONObject {
        val out = JSONObject()
        values.forEach { (key, value) ->
            when (value) {
                is String -> out.put(key, JSONObject().put("type", "string").put("value", value))
                is Boolean -> out.put(key, JSONObject().put("type", "boolean").put("value", value))
                is Int -> out.put(key, JSONObject().put("type", "int").put("value", value))
                is Long -> out.put(key, JSONObject().put("type", "long").put("value", value))
                is Float -> out.put(key, JSONObject().put("type", "float").put("value", value.toDouble()))
                is Set<*> -> out.put(key, JSONObject().put("type", "strings").put("value", JSONArray(value.filterIsInstance<String>())))
            }
        }
        return out
    }

    private fun decode(source: JSONObject): Map<String, Any> {
        val out = mutableMapOf<String, Any>()
        val keys = source.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val item = source.getJSONObject(key)
            when (item.getString("type")) {
                "string" -> out[key] = item.getString("value")
                "boolean" -> out[key] = item.getBoolean("value")
                "int" -> out[key] = item.getInt("value")
                "long" -> out[key] = item.getLong("value")
                "float" -> out[key] = item.getDouble("value").toFloat()
                "strings" -> {
                    val array = item.getJSONArray("value")
                    out[key] = (0 until array.length()).map { array.getString(it) }.toSet()
                }
            }
        }
        return out
    }

    private fun applyValues(editor: android.content.SharedPreferences.Editor, values: Map<String, Any>) {
        values.forEach { (key, value) ->
            when (value) {
                is String -> editor.putString(key, value)
                is Boolean -> editor.putBoolean(key, value)
                is Int -> editor.putInt(key, value)
                is Long -> editor.putLong(key, value)
                is Float -> editor.putFloat(key, value)
                is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toSet())
            }
        }
    }
}
