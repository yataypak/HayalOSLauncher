package com.hayalos.launcher

import androidx.compose.ui.graphics.Color

/** Yedi paletin her biri aynı ana ekran düzeninde kullanılır. */
data class TvThemeGlow(val x: Float, val y: Float, val radius: Float, val color: Color)
data class TvThemeBackground(val id: String, val base: Color, val glows: List<TvThemeGlow>)

val TvThemeBackgrounds = listOf(
    TvThemeBackground("midnight", Color(0xFF101A20), listOf(TvThemeGlow(0.76f, 0.12f, 0.72f, Color(0xFF527F91)), TvThemeGlow(0.15f, 1.00f, 0.55f, Color(0xFF263F4B)))),
    TvThemeBackground("aurora", Color(0xFF11171D), listOf(TvThemeGlow(0.22f, 0.18f, 0.60f, Color(0xFF596773)), TvThemeGlow(0.78f, 0.28f, 0.55f, Color(0xFF303A43)))),
    TvThemeBackground("ember", Color(0xFF071824), listOf(TvThemeGlow(0.12f, 0.88f, 0.70f, Color(0xFF1B658F)), TvThemeGlow(0.72f, 0.22f, 0.50f, Color(0xFF123B59)))),
    TvThemeBackground("mosaic-ruby", Color(0xFF160F25), listOf(TvThemeGlow(0.12f, 0.88f, 0.70f, Color(0xFF6544A5)), TvThemeGlow(0.72f, 0.22f, 0.50f, Color(0xFF352653)))),
    TvThemeBackground("mosaic-violet", Color(0xFF071A10), listOf(TvThemeGlow(0.12f, 0.88f, 0.70f, Color(0xFF176B55)), TvThemeGlow(0.72f, 0.22f, 0.50f, Color(0xFF103D32)))),
    TvThemeBackground("horizon", Color(0xFF1B0810), listOf(TvThemeGlow(0.12f, 0.88f, 0.70f, Color(0xFF8E2744)), TvThemeGlow(0.72f, 0.22f, 0.50f, Color(0xFF4B192B)))),
    TvThemeBackground("atlas", Color(0xFF06191B), listOf(TvThemeGlow(0.12f, 0.88f, 0.70f, Color(0xFF187C80)), TvThemeGlow(0.72f, 0.22f, 0.50f, Color(0xFF12484D)))),

    TvThemeBackground("hayal-reference-one", Color(0xFF050A13), listOf(TvThemeGlow(0.10f, 0.10f, 0.58f, Color(0xFF263D59)), TvThemeGlow(0.78f, 0.72f, 0.54f, Color(0xFF9A7840)))),
    TvThemeBackground("hayal-reference-two", Color(0xFF080D15), listOf(TvThemeGlow(0.80f, 0.14f, 0.58f, Color(0xFF35465B)), TvThemeGlow(0.18f, 0.90f, 0.55f, Color(0xFF786744)))),
    TvThemeBackground("hayal-nova", Color(0xFF070C15), listOf(TvThemeGlow(0.78f, 0.18f, 0.62f, Color(0xFF3C4C63)), TvThemeGlow(0.18f, 0.82f, 0.52f, Color(0xFF786744)))),
    TvThemeBackground("hayal-aether", Color(0xFF09121C), listOf(TvThemeGlow(0.20f, 0.14f, 0.62f, Color(0xFF456078)), TvThemeGlow(0.82f, 0.78f, 0.54f, Color(0xFF2D455B)))),
    TvThemeBackground("hayal-noir", Color(0xFF050607), listOf(TvThemeGlow(0.78f, 0.16f, 0.56f, Color(0xFF6A5634)), TvThemeGlow(0.18f, 0.86f, 0.50f, Color(0xFF29241B)))),
    TvThemeBackground("hayal-cinematic", Color(0xFF080B12), listOf(TvThemeGlow(0.76f, 0.18f, 0.62f, Color(0xFF3B4A61)), TvThemeGlow(0.16f, 0.82f, 0.52f, Color(0xFF786341)))),
    TvThemeBackground("hayal-glass", Color(0xFF0A121B), listOf(TvThemeGlow(0.16f, 0.18f, 0.60f, Color(0xFF435B70)), TvThemeGlow(0.84f, 0.80f, 0.56f, Color(0xFF30485C)))),
    TvThemeBackground("hayal-editorial", Color(0xFF0C0E12), listOf(TvThemeGlow(0.18f, 0.16f, 0.56f, Color(0xFF5B5144)), TvThemeGlow(0.82f, 0.82f, 0.50f, Color(0xFF3A3328)))),
    TvThemeBackground("hayal-horizon", Color(0xFF07101A), listOf(TvThemeGlow(0.82f, 0.18f, 0.60f, Color(0xFF344D67)), TvThemeGlow(0.14f, 0.84f, 0.52f, Color(0xFF34485A)))),
    TvThemeBackground("hayal-control", Color(0xFF090D11), listOf(TvThemeGlow(0.18f, 0.16f, 0.56f, Color(0xFF4B5558)), TvThemeGlow(0.82f, 0.82f, 0.50f, Color(0xFF29343A)))),

    // 30 temanın her biri için ayrı arka plan paleti ve ışık yerleşimi.
    TvThemeBackground("world-cosmos", Color(0xFF17102D), listOf(TvThemeGlow(0.78f, 0.16f, 0.64f, Color(0xFF8A6CFF)), TvThemeGlow(0.16f, 0.84f, 0.54f, Color(0xFF30236F)))),
    TvThemeBackground("world-wild-nature", Color(0xFF0B1B12), listOf(TvThemeGlow(0.78f, 0.16f, 0.64f, Color(0xFF8BCB78)), TvThemeGlow(0.16f, 0.84f, 0.54f, Color(0xFF28583B)))),
    TvThemeBackground("world-living", Color(0xFF21170F), listOf(TvThemeGlow(0.78f, 0.16f, 0.64f, Color(0xFFE5A76B)), TvThemeGlow(0.16f, 0.84f, 0.54f, Color(0xFF80512F)))),
    TvThemeBackground("world-nexus-tech", Color(0xFF071B23), listOf(TvThemeGlow(0.78f, 0.16f, 0.64f, Color(0xFF39D7E8)), TvThemeGlow(0.16f, 0.84f, 0.54f, Color(0xFF145A70)))),
    TvThemeBackground("world-ancient-world", Color(0xFF20170C), listOf(TvThemeGlow(0.78f, 0.16f, 0.64f, Color(0xFFC9A66B)), TvThemeGlow(0.16f, 0.84f, 0.54f, Color(0xFF76502D)))),
    TvThemeBackground("world-movie-studio", Color(0xFF210D12), listOf(TvThemeGlow(0.78f, 0.16f, 0.64f, Color(0xFFE85C54)), TvThemeGlow(0.16f, 0.84f, 0.54f, Color(0xFF702B32)))),
    TvThemeBackground("world-anime-world", Color(0xFF210D20), listOf(TvThemeGlow(0.78f, 0.16f, 0.64f, Color(0xFFF28CC8)), TvThemeGlow(0.16f, 0.84f, 0.54f, Color(0xFF743A78)))),
    TvThemeBackground("world-gameverse", Color(0xFF0C1428), listOf(TvThemeGlow(0.78f, 0.16f, 0.64f, Color(0xFF79A8FF)), TvThemeGlow(0.16f, 0.84f, 0.54f, Color(0xFF294A92)))),
    TvThemeBackground("world-art-gallery", Color(0xFF1E190E), listOf(TvThemeGlow(0.78f, 0.16f, 0.64f, Color(0xFFE2C47D)), TvThemeGlow(0.16f, 0.84f, 0.54f, Color(0xFF75613B)))),
    TvThemeBackground("world-love-story", Color(0xFF210E17), listOf(TvThemeGlow(0.78f, 0.16f, 0.64f, Color(0xFFF28AA4)), TvThemeGlow(0.16f, 0.84f, 0.54f, Color(0xFF873C59)))),
    TvThemeBackground("world-emotions", Color(0xFF171329), listOf(TvThemeGlow(0.78f, 0.16f, 0.64f, Color(0xFFA99AE8)), TvThemeGlow(0.16f, 0.84f, 0.54f, Color(0xFF514A82)))),
    TvThemeBackground("world-ocean-deep", Color(0xFF061A22), listOf(TvThemeGlow(0.78f, 0.16f, 0.64f, Color(0xFF48BBD0)), TvThemeGlow(0.16f, 0.84f, 0.54f, Color(0xFF155B70)))),
    TvThemeBackground("world-landscape", Color(0xFF1D170F), listOf(TvThemeGlow(0.78f, 0.16f, 0.64f, Color(0xFFD5A86D)), TvThemeGlow(0.16f, 0.84f, 0.54f, Color(0xFF6D583F)))),
    TvThemeBackground("world-four-seasons", Color(0xFF101C16), listOf(TvThemeGlow(0.78f, 0.16f, 0.64f, Color(0xFF8FC8A2)), TvThemeGlow(0.16f, 0.84f, 0.54f, Color(0xFF3F6655)))),
    TvThemeBackground("world-dreamscape", Color(0xFF18102C), listOf(TvThemeGlow(0.78f, 0.16f, 0.64f, Color(0xFFB69CFF)), TvThemeGlow(0.16f, 0.84f, 0.54f, Color(0xFF57458A)))),
    TvThemeBackground("world-cosmic-cinema", Color(0xFF100D27), listOf(TvThemeGlow(0.78f, 0.16f, 0.64f, Color(0xFFA58BFF)), TvThemeGlow(0.16f, 0.84f, 0.54f, Color(0xFF463B82)))),
    TvThemeBackground("world-forest-retreat", Color(0xFF0A1A11), listOf(TvThemeGlow(0.78f, 0.16f, 0.64f, Color(0xFF7FB88A)), TvThemeGlow(0.16f, 0.84f, 0.54f, Color(0xFF244D38)))),
    TvThemeBackground("world-future-city", Color(0xFF061720), listOf(TvThemeGlow(0.78f, 0.16f, 0.64f, Color(0xFF54C9D9)), TvThemeGlow(0.16f, 0.84f, 0.54f, Color(0xFF174D62)))),
    TvThemeBackground("world-imperial-history", Color(0xFF1B140B), listOf(TvThemeGlow(0.78f, 0.16f, 0.64f, Color(0xFFD5B47A)), TvThemeGlow(0.16f, 0.84f, 0.54f, Color(0xFF70512F)))),
    TvThemeBackground("world-anime-neon", Color(0xFF200A22), listOf(TvThemeGlow(0.78f, 0.16f, 0.64f, Color(0xFFF06BC8)), TvThemeGlow(0.16f, 0.84f, 0.54f, Color(0xFF692A78)))),
    TvThemeBackground("world-game-arena", Color(0xFF1F100B), listOf(TvThemeGlow(0.78f, 0.16f, 0.64f, Color(0xFFF28C58)), TvThemeGlow(0.16f, 0.84f, 0.54f, Color(0xFF743B2B)))),
    TvThemeBackground("world-cinema-noir", Color(0xFF090B0F), listOf(TvThemeGlow(0.78f, 0.16f, 0.64f, Color(0xFFB8BEC8)), TvThemeGlow(0.16f, 0.84f, 0.54f, Color(0xFF414852)))),
    TvThemeBackground("world-modern-art", Color(0xFF1D1018), listOf(TvThemeGlow(0.78f, 0.16f, 0.64f, Color(0xFFE6A2C4)), TvThemeGlow(0.16f, 0.84f, 0.54f, Color(0xFF75445D)))),
    TvThemeBackground("world-romance", Color(0xFF1D0D15), listOf(TvThemeGlow(0.78f, 0.16f, 0.64f, Color(0xFFD98FA7)), TvThemeGlow(0.16f, 0.84f, 0.54f, Color(0xFF713C50)))),
    TvThemeBackground("world-blue-planet", Color(0xFF07172A), listOf(TvThemeGlow(0.78f, 0.16f, 0.64f, Color(0xFF5DA9E8)), TvThemeGlow(0.16f, 0.84f, 0.54f, Color(0xFF234C78)))),
    TvThemeBackground("world-mountain-peak", Color(0xFF101820), listOf(TvThemeGlow(0.78f, 0.16f, 0.64f, Color(0xFFA6B9C7)), TvThemeGlow(0.16f, 0.84f, 0.54f, Color(0xFF465B6A)))),
    TvThemeBackground("world-autumn-mood", Color(0xFF1D120A), listOf(TvThemeGlow(0.78f, 0.16f, 0.64f, Color(0xFFD18A4D)), TvThemeGlow(0.16f, 0.84f, 0.54f, Color(0xFF75482A)))),
    TvThemeBackground("world-winter-aurora", Color(0xFF071522), listOf(TvThemeGlow(0.78f, 0.16f, 0.64f, Color(0xFF83C7D9)), TvThemeGlow(0.16f, 0.84f, 0.54f, Color(0xFF345B83)))),
    TvThemeBackground("world-spring-bloom", Color(0xFF101B0D), listOf(TvThemeGlow(0.78f, 0.16f, 0.64f, Color(0xFFA6CF8B)), TvThemeGlow(0.16f, 0.84f, 0.54f, Color(0xFF4D7545)))),
    TvThemeBackground("world-summer-escape", Color(0xFF1D1709), listOf(TvThemeGlow(0.78f, 0.16f, 0.64f, Color(0xFFE6B96C)), TvThemeGlow(0.16f, 0.84f, 0.54f, Color(0xFF79602F)))),
)
fun tvThemeBackground(id: String): TvThemeBackground = TvThemeBackgrounds.firstOrNull { it.id == id } ?: TvThemeBackgrounds.first()
