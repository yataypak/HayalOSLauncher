package com.hayalos.launcher

/**
 * HAYALOS LAUNCHER ana bölümlerinin tekil rota kataloğu.
 *
 * Ekran içerikleri kendi Compose dosyalarında kalır; bu katalog yalnızca
 * ana bölüm kimliğini ve geri gezinme politikasını merkezileştirir.
 */
enum class LauncherSection(
    val route: String,
    val title: String,
    val subtitle: String
) {
    HOME("home", "Ana Sayfa", "HAYALOS LAUNCHER"),
    SETTINGS("settings", "Ayarlar", "Launcher ve cihaz ayarları"),
    TV("iptv", "HayTV", "Canlı TV, IPTV, film ve diziler"),
    APPS("store", "HayApps", "Uygulama mağazası"),
    GAMES("games", "HayGame", "Oyun merkezi");

    companion object {
        fun fromRoute(route: String): LauncherSection? =
            values().firstOrNull { it.route == route }
    }
}

/** Ana bölümlerden ayrı açılan, geri tuşuyla kendi üst bölümüne dönen ekranlar. */
object LauncherNavigation {
    private val settingsRoutes = setOf(
        "keytest",
        "guide",
        "about",
        "contact",
        "update",
        "wallpaper",
        "permissions",
        "icons",
        "advanced",
        "advanced_remote",
        "advanced_security",
        "iptv_settings",
        "modules",
        "prayer_settings",
        "perf"
    )

    fun isSettingsChild(route: String): Boolean = route in settingsRoutes

    fun homeRoute(): String = LauncherSection.HOME.route
    fun settingsRoute(): String = LauncherSection.SETTINGS.route
    fun tvRoute(): String = LauncherSection.TV.route
    fun appsRoute(): String = LauncherSection.APPS.route
    fun gamesRoute(): String = LauncherSection.GAMES.route
}
