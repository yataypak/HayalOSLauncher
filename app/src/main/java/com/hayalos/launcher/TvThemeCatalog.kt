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
    TvThemeBackground("orbit", Color(0xFF05050B), listOf(TvThemeGlow(0.50f, 0.46f, 0.72f, Color(0xFF8052C8)), TvThemeGlow(0.20f, 0.72f, 0.46f, Color(0xFF168F91)), TvThemeGlow(0.82f, 0.72f, 0.44f, Color(0xFFB57A52)))),
    TvThemeBackground("minimal-white", Color(0xFFF8F9FB), listOf(TvThemeGlow(0.15f, 0.12f, 0.40f, Color(0xFFE8EDF2)), TvThemeGlow(0.84f, 0.20f, 0.38f, Color(0xFFE7EBF0))))
)
fun tvThemeBackground(id: String): TvThemeBackground = TvThemeBackgrounds.firstOrNull { it.id == id } ?: TvThemeBackgrounds.first()
