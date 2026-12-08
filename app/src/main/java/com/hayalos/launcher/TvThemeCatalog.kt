package com.hayalos.launcher

import androidx.compose.ui.graphics.Color

/**
 * Ten TV background treatments aligned with the ten launcher themes.
 */
data class TvThemeGlow(val x: Float, val y: Float, val radius: Float, val color: Color)
data class TvThemeBackground(val id: String, val base: Color, val glows: List<TvThemeGlow>)

val TvThemeBackgrounds = listOf(
    TvThemeBackground("midnight", Color(0xFF101A20), listOf(
        TvThemeGlow(0.76f, 0.12f, 0.72f, Color(0xFF527F91)),
        TvThemeGlow(0.15f, 1.00f, 0.55f, Color(0xFF263F4B))
    )),
    TvThemeBackground("aurora", Color(0xFF11171D), listOf(
        TvThemeGlow(0.22f, 0.18f, 0.60f, Color(0xFF596773)),
        TvThemeGlow(0.78f, 0.28f, 0.55f, Color(0xFF303A43))
    )),
    TvThemeBackground("ember", Color(0xFF1B0A10), listOf(
        TvThemeGlow(0.12f, 0.88f, 0.70f, Color(0xFF8E1E39)),
        TvThemeGlow(0.72f, 0.22f, 0.50f, Color(0xFF4B1527))
    )),
    TvThemeBackground("mosaic-ruby", Color(0xFF21100D), listOf(
        TvThemeGlow(0.12f, 0.88f, 0.70f, Color(0xFFB94D50)),
        TvThemeGlow(0.72f, 0.22f, 0.50f, Color(0xFF632A2E))
    )),
    TvThemeBackground("mosaic-violet", Color(0xFF071A10), listOf(
        TvThemeGlow(0.12f, 0.88f, 0.70f, Color(0xFF176B43)),
        TvThemeGlow(0.72f, 0.22f, 0.50f, Color(0xFF103D2A))
    )),
    TvThemeBackground("horizon", Color(0xFF06151B), listOf(
        TvThemeGlow(0.12f, 0.88f, 0.70f, Color(0xFF135D6B)),
        TvThemeGlow(0.72f, 0.22f, 0.50f, Color(0xFF183B50))
    )),
    TvThemeBackground("atlas", Color(0xFF171107), listOf(
        TvThemeGlow(0.12f, 0.88f, 0.70f, Color(0xFF79501C)),
        TvThemeGlow(0.72f, 0.22f, 0.50f, Color(0xFF473014))
    )),
    TvThemeBackground("zen", Color(0xFF0A1710), listOf(
        TvThemeGlow(0.12f, 0.88f, 0.70f, Color(0xFF245B40)),
        TvThemeGlow(0.72f, 0.22f, 0.50f, Color(0xFF1A392B))
    )),
    TvThemeBackground("cinema", Color(0xFF160A07), listOf(
        TvThemeGlow(0.12f, 0.88f, 0.70f, Color(0xFF7A2C1A)),
        TvThemeGlow(0.72f, 0.22f, 0.50f, Color(0xFF3E1A18))
    )),
    TvThemeBackground("vatan", Color(0xFF08170D), listOf(
        TvThemeGlow(0.12f, 0.88f, 0.70f, Color(0xFF27623C)),
        TvThemeGlow(0.72f, 0.22f, 0.50f, Color(0xFF193D27))
    ))
)

fun tvThemeBackground(id: String): TvThemeBackground =
    TvThemeBackgrounds.firstOrNull { it.id == id } ?: TvThemeBackgrounds.first()
