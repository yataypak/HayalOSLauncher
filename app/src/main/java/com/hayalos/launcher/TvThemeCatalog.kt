package com.hayalos.launcher

import androidx.compose.ui.graphics.Color

/**
 * Eight background themes adapted from the MIT-licensed OddOmens/TVLauncher theme model.
 * Each theme is a dark base plus soft radial glows; the TV layout itself stays consistent.
 */
data class TvThemeGlow(val x: Float, val y: Float, val radius: Float, val color: Color)
data class TvThemeBackground(val id: String, val base: Color, val glows: List<TvThemeGlow>)

val TvThemeBackgrounds = listOf(
    TvThemeBackground("midnight", Color(0xFF06080E), listOf(
        TvThemeGlow(0.76f, 0.12f, 0.72f, Color(0xFF34508A)),
        TvThemeGlow(0.15f, 1.00f, 0.55f, Color(0xFF16203F))
    )),
    TvThemeBackground("aurora", Color(0xFF030E0E), listOf(
        TvThemeGlow(0.22f, 0.18f, 0.60f, Color(0xFF0E6B58)),
        TvThemeGlow(0.78f, 0.28f, 0.55f, Color(0xFF3A2A7C)),
        TvThemeGlow(0.55f, 0.95f, 0.50f, Color(0xFF0B3A4A))
    )),
    TvThemeBackground("ember", Color(0xFF0D0605), listOf(
        TvThemeGlow(0.12f, 0.88f, 0.70f, Color(0xFF8A2E12)),
        TvThemeGlow(0.72f, 0.22f, 0.50f, Color(0xFF5A1530)),
        TvThemeGlow(0.95f, 0.95f, 0.40f, Color(0xFF6B3A0E))
    )),
    TvThemeBackground("lagoon", Color(0xFF03101A), listOf(
        TvThemeGlow(0.82f, 0.80f, 0.65f, Color(0xFF0E6E8C)),
        TvThemeGlow(0.18f, 0.15f, 0.55f, Color(0xFF123E78))
    )),
    TvThemeBackground("orchid", Color(0xFF0D0611), listOf(
        TvThemeGlow(0.28f, 0.22f, 0.60f, Color(0xFF6A2A7E)),
        TvThemeGlow(0.85f, 0.78f, 0.55f, Color(0xFF8A2A5C))
    )),
    TvThemeBackground("forest", Color(0xFF040B06), listOf(
        TvThemeGlow(0.20f, 0.28f, 0.60f, Color(0xFF1F5A34)),
        TvThemeGlow(0.86f, 0.86f, 0.55f, Color(0xFF35501A))
    )),
    TvThemeBackground("sunset", Color(0xFF0A0716), listOf(
        TvThemeGlow(0.50f, 1.08f, 0.80f, Color(0xFFB2552A)),
        TvThemeGlow(0.14f, 0.18f, 0.50f, Color(0xFF2A1E5C)),
        TvThemeGlow(0.90f, 0.30f, 0.45f, Color(0xFF6E2450))
    )),
    TvThemeBackground("graphite", Color(0xFF0B0B0C), listOf(
        TvThemeGlow(0.70f, 0.08f, 0.75f, Color(0xFF3A3B3F)),
        TvThemeGlow(0.10f, 0.98f, 0.50f, Color(0xFF1C1C1F))
    ))
)

fun tvThemeBackground(id: String): TvThemeBackground =
    TvThemeBackgrounds.firstOrNull { it.id == id } ?: TvThemeBackgrounds.first()
