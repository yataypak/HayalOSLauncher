package com.hayalos.launcher

import androidx.compose.ui.graphics.Color

/** Sade renk temaları ve illüstratif arka planlar için ortak katalog. */
data class TvThemeGlow(val x: Float, val y: Float, val radius: Float, val color: Color)
data class TvThemeBackground(val id: String, val base: Color, val glows: List<TvThemeGlow>, val scene: String = "none")

val TvThemeBackgrounds = listOf(
    // İlk yedi tema: geriye dönük uyumluluk için korunur.
    TvThemeBackground("midnight", Color(0xFF101A20), listOf(TvThemeGlow(0.76f, 0.12f, 0.72f, Color(0xFF527F91)), TvThemeGlow(0.15f, 1.00f, 0.55f, Color(0xFF263F4B)))),
    TvThemeBackground("aurora", Color(0xFF11171D), listOf(TvThemeGlow(0.22f, 0.18f, 0.60f, Color(0xFF596773)), TvThemeGlow(0.78f, 0.28f, 0.55f, Color(0xFF303A43)))),
    TvThemeBackground("ember", Color(0xFF071824), listOf(TvThemeGlow(0.12f, 0.88f, 0.70f, Color(0xFF1B658F)), TvThemeGlow(0.72f, 0.22f, 0.50f, Color(0xFF123B59)))),
    TvThemeBackground("mosaic-ruby", Color(0xFF160F25), listOf(TvThemeGlow(0.12f, 0.88f, 0.70f, Color(0xFF6544A5)), TvThemeGlow(0.72f, 0.22f, 0.50f, Color(0xFF352653)))),
    TvThemeBackground("mosaic-violet", Color(0xFF071A10), listOf(TvThemeGlow(0.12f, 0.88f, 0.70f, Color(0xFF176B55)), TvThemeGlow(0.72f, 0.22f, 0.50f, Color(0xFF103D32)))),
    TvThemeBackground("horizon", Color(0xFF1B0810), listOf(TvThemeGlow(0.12f, 0.88f, 0.70f, Color(0xFF8E2744)), TvThemeGlow(0.72f, 0.22f, 0.50f, Color(0xFF4B192B)))),
    TvThemeBackground("atlas", Color(0xFF06191B), listOf(TvThemeGlow(0.12f, 0.88f, 0.70f, Color(0xFF187C80)), TvThemeGlow(0.72f, 0.22f, 0.50f, Color(0xFF12484D)))),

    // SAFİR MAVİ
    TvThemeBackground("sapphire-calm", Color(0xFF0B1722), listOf(TvThemeGlow(0.78f, 0.2f, 0.60f, Color(0xFF365D7A)), TvThemeGlow(0.12f, 0.9f, 0.54f, Color(0xFF284B66)))),
    TvThemeBackground("cosmic-horizon", Color(0xFF080F20), listOf(TvThemeGlow(0.78f, 0.27f, 0.68f, Color(0xFF365D7A)), TvThemeGlow(0.17f, 0.86f, 0.56f, Color(0xFF253C68))), "cosmos"),
    TvThemeBackground("polar-aurora", Color(0xFF081A25), listOf(TvThemeGlow(0.28f, 0.24f, 0.70f, Color(0xFF376A79)), TvThemeGlow(0.82f, 0.68f, 0.60f, Color(0xFF2A586C))), "aurora"),
    TvThemeBackground("neon-future", Color(0xFF091522), listOf(TvThemeGlow(0.72f, 0.35f, 0.62f, Color(0xFF305E7B)), TvThemeGlow(0.16f, 0.9f, 0.52f, Color(0xFF243D63))), "future"),
    TvThemeBackground("moon-sky", Color(0xFF0A1422), listOf(TvThemeGlow(0.75f, 0.22f, 0.55f, Color(0xFF365575)), TvThemeGlow(0.18f, 0.82f, 0.45f, Color(0xFF273D5A))), "moon"),

    // AMETİST MOR
    TvThemeBackground("lavender-calm", Color(0xFF171225), listOf(TvThemeGlow(0.78f, 0.2f, 0.60f, Color(0xFF5F4E80)), TvThemeGlow(0.12f, 0.9f, 0.54f, Color(0xFF463A69)))),
    TvThemeBackground("mystic-circle", Color(0xFF171127), listOf(TvThemeGlow(0.72f, 0.45f, 0.65f, Color(0xFF5F4E80)), TvThemeGlow(0.18f, 0.88f, 0.48f, Color(0xFF49365F))), "mystic"),
    TvThemeBackground("fantasy-world", Color(0xFF151127), listOf(TvThemeGlow(0.78f, 0.25f, 0.58f, Color(0xFF654F88)), TvThemeGlow(0.16f, 0.88f, 0.58f, Color(0xFF40345E))), "fantasy"),
    TvThemeBackground("anime-dream", Color(0xFF151226), listOf(TvThemeGlow(0.78f, 0.28f, 0.60f, Color(0xFF665484)), TvThemeGlow(0.16f, 0.86f, 0.55f, Color(0xFF44365E))), "anime"),
    TvThemeBackground("enchanted-forest", Color(0xFF111522), listOf(TvThemeGlow(0.76f, 0.18f, 0.60f, Color(0xFF554777)), TvThemeGlow(0.14f, 0.9f, 0.58f, Color(0xFF2F4A4D))), "enchanted"),

    // ADAÇAYI YEŞİL
    TvThemeBackground("sage-calm", Color(0xFF0D1915), listOf(TvThemeGlow(0.78f, 0.2f, 0.60f, Color(0xFF3E6652)), TvThemeGlow(0.12f, 0.9f, 0.54f, Color(0xFF2E5144)))),
    TvThemeBackground("wildlife-heart", Color(0xFF0C1A14), listOf(TvThemeGlow(0.75f, 0.35f, 0.58f, Color(0xFF3E6652)), TvThemeGlow(0.14f, 0.9f, 0.60f, Color(0xFF315541))), "wildlife"),
    TvThemeBackground("mountain-lake", Color(0xFF0B1918), listOf(TvThemeGlow(0.75f, 0.3f, 0.62f, Color(0xFF3A6558)), TvThemeGlow(0.14f, 0.88f, 0.58f, Color(0xFF2D5954))), "mountains"),
    TvThemeBackground("ancient-temple", Color(0xFF171913), listOf(TvThemeGlow(0.76f, 0.25f, 0.60f, Color(0xFF5B6447)), TvThemeGlow(0.16f, 0.9f, 0.52f, Color(0xFF3D5640))), "ruins"),
    TvThemeBackground("city-stories", Color(0xFF101A17), listOf(TvThemeGlow(0.76f, 0.22f, 0.58f, Color(0xFF456855)), TvThemeGlow(0.14f, 0.9f, 0.54f, Color(0xFF2D5148))), "people"),

    // GÜL PEMBE
    TvThemeBackground("rose-calm", Color(0xFF1A1119), listOf(TvThemeGlow(0.78f, 0.2f, 0.60f, Color(0xFF74495A)), TvThemeGlow(0.12f, 0.9f, 0.54f, Color(0xFF57394D)))),
    TvThemeBackground("love-story", Color(0xFF1A1019), listOf(TvThemeGlow(0.76f, 0.24f, 0.58f, Color(0xFF74495A)), TvThemeGlow(0.14f, 0.88f, 0.56f, Color(0xFF5A3D52))), "love"),
    TvThemeBackground("cinema-night", Color(0xFF171018), listOf(TvThemeGlow(0.78f, 0.22f, 0.60f, Color(0xFF70485B)), TvThemeGlow(0.12f, 0.88f, 0.54f, Color(0xFF57334D))), "cinema"),
    TvThemeBackground("crimson-horror", Color(0xFF160D15), listOf(TvThemeGlow(0.75f, 0.24f, 0.60f, Color(0xFF744252)), TvThemeGlow(0.12f, 0.88f, 0.56f, Color(0xFF492738))), "horror"),
    TvThemeBackground("sakura-spring", Color(0xFF1B111B), listOf(TvThemeGlow(0.78f, 0.22f, 0.60f, Color(0xFF79516D)), TvThemeGlow(0.14f, 0.9f, 0.54f, Color(0xFF553C5B))), "sakura"),

    // KEHRİBAR
    TvThemeBackground("champagne-calm", Color(0xFF1B170F), listOf(TvThemeGlow(0.78f, 0.2f, 0.60f, Color(0xFF765C39)), TvThemeGlow(0.12f, 0.9f, 0.54f, Color(0xFF5A4830)))),
    TvThemeBackground("cartoon-world", Color(0xFF1B170F), listOf(TvThemeGlow(0.76f, 0.25f, 0.62f, Color(0xFF765C39)), TvThemeGlow(0.14f, 0.88f, 0.54f, Color(0xFF5D4831))), "cartoon"),
    TvThemeBackground("history-traces", Color(0xFF1B160F), listOf(TvThemeGlow(0.75f, 0.23f, 0.60f, Color(0xFF765C39)), TvThemeGlow(0.14f, 0.9f, 0.54f, Color(0xFF5B4730))), "history"),
    TvThemeBackground("game-arena", Color(0xFF17150F), listOf(TvThemeGlow(0.77f, 0.25f, 0.60f, Color(0xFF765C39)), TvThemeGlow(0.12f, 0.9f, 0.54f, Color(0xFF58472F))), "gaming"),
    TvThemeBackground("sunset-horizon", Color(0xFF1B130E), listOf(TvThemeGlow(0.76f, 0.25f, 0.62f, Color(0xFF765C39)), TvThemeGlow(0.14f, 0.88f, 0.54f, Color(0xFF61452E))), "sunset")
)

fun tvThemeBackground(id: String): TvThemeBackground =
    TvThemeBackgrounds.firstOrNull { it.id == id } ?: TvThemeBackgrounds.first()
