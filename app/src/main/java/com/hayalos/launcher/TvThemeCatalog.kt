package com.hayalos.launcher

import androidx.compose.ui.graphics.Color

/** İlk beş paletin arka planları korunur; son dört kayıt yeni ana ekran stillerine aittir. */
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
    TvThemeBackground("ember", Color(0xFF071824), listOf(
        TvThemeGlow(0.12f, 0.88f, 0.70f, Color(0xFF1B658F)),
        TvThemeGlow(0.72f, 0.22f, 0.50f, Color(0xFF123B59))
    )),
    TvThemeBackground("mosaic-ruby", Color(0xFF160F25), listOf(
        TvThemeGlow(0.12f, 0.88f, 0.70f, Color(0xFF6544A5)),
        TvThemeGlow(0.72f, 0.22f, 0.50f, Color(0xFF352653))
    )),
    TvThemeBackground("mosaic-violet", Color(0xFF071A10), listOf(
        TvThemeGlow(0.12f, 0.88f, 0.70f, Color(0xFF176B55)),
        TvThemeGlow(0.72f, 0.22f, 0.50f, Color(0xFF103D32))
    )),
    TvThemeBackground("cinema-immersive", Color(0xFF080D17), listOf(
        TvThemeGlow(0.16f, 0.12f, 0.68f, Color(0xFF8F5C28)),
        TvThemeGlow(0.86f, 0.25f, 0.62f, Color(0xFF5B3542)),
        TvThemeGlow(0.48f, 0.92f, 0.50f, Color(0xFF26384D))
    )),
    TvThemeBackground("glass-neomorphic", Color(0xFF263A4B), listOf(
        TvThemeGlow(0.18f, 0.20f, 0.72f, Color(0xFF84B5D0)),
        TvThemeGlow(0.82f, 0.48f, 0.66f, Color(0xFF547B99)),
        TvThemeGlow(0.50f, 1.00f, 0.48f, Color(0xFFB8D3E2))
    )),
    TvThemeBackground("material-calm", Color(0xFF202630), listOf(
        TvThemeGlow(0.18f, 0.12f, 0.56f, Color(0xFF45566D)),
        TvThemeGlow(0.82f, 0.60f, 0.52f, Color(0xFF364456))
    )),
    TvThemeBackground("cyber-gaming", Color(0xFF030A16), listOf(
        TvThemeGlow(0.12f, 0.18f, 0.62f, Color(0xFF00AFCB)),
        TvThemeGlow(0.82f, 0.35f, 0.60f, Color(0xFF6E31C8)),
        TvThemeGlow(0.56f, 1.00f, 0.46f, Color(0xFF0C759C))
    ))
)

fun tvThemeBackground(id: String): TvThemeBackground =
    TvThemeBackgrounds.firstOrNull { it.id == id } ?: TvThemeBackgrounds.first()
