package com.hayalos.launcher

import androidx.compose.ui.graphics.Color

/**
 * Three TV background treatments, aligned with the primary theme catalog.
 */
data class TvThemeGlow(val x: Float, val y: Float, val radius: Float, val color: Color)
data class TvThemeBackground(val id: String, val base: Color, val glows: List<TvThemeGlow>)

val TvThemeBackgrounds = listOf(
    TvThemeBackground("midnight", Color(0xFF090806), listOf(
        TvThemeGlow(0.76f, 0.12f, 0.72f, Color(0xFF70421E)),
        TvThemeGlow(0.15f, 1.00f, 0.55f, Color(0xFF3B2115))
    )),
    TvThemeBackground("aurora", Color(0xFF07121C), listOf(
        TvThemeGlow(0.22f, 0.18f, 0.60f, Color(0xFF145A83)),
        TvThemeGlow(0.78f, 0.28f, 0.55f, Color(0xFF123A56))
    )),
    TvThemeBackground("ember", Color(0xFF07140F), listOf(
        TvThemeGlow(0.12f, 0.88f, 0.70f, Color(0xFF176D4E)),
        TvThemeGlow(0.72f, 0.22f, 0.50f, Color(0xFF174C3A))
    )),
    TvThemeBackground("mosaic-ruby", Color(0xFF16090F), listOf(
        TvThemeGlow(0.12f, 0.88f, 0.70f, Color(0xFF76243C)),
        TvThemeGlow(0.72f, 0.22f, 0.50f, Color(0xFF451529))
    )),
    TvThemeBackground("mosaic-violet", Color(0xFF100B1B), listOf(
        TvThemeGlow(0.12f, 0.88f, 0.70f, Color(0xFF563B92)),
        TvThemeGlow(0.72f, 0.22f, 0.50f, Color(0xFF2C1B54))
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
