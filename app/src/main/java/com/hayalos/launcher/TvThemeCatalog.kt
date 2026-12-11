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
    TvThemeBackground("hayal-control", Color(0xFF090D11), listOf(TvThemeGlow(0.18f, 0.16f, 0.56f, Color(0xFF4B5558)), TvThemeGlow(0.82f, 0.82f, 0.50f, Color(0xFF29343A))))

)
fun tvThemeBackground(id: String): TvThemeBackground = TvThemeBackgrounds.firstOrNull { it.id == id } ?: TvThemeBackgrounds.first()
