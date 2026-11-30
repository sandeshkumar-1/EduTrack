package com.example.edutrack.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * "Midnight Aurora" colour grading.
 *
 * Deep ink-indigo and electric violet carry the brand, an aurora-teal accent signals
 * progress/success, and a warm amber highlights streaks and goals. The three colours
 * are also blended into a diagonal gradient used for hero surfaces.
 */
object Aurora {
    val Violet = Color(0xFF6C4DFF)
    val Indigo = Color(0xFF2A1B8F)
    val Ink = Color(0xFF0E0B24)
    val Teal = Color(0xFF00BFA6)
    val Mint = Color(0xFF7CF2E1)
    val Amber = Color(0xFFFFB347)
    val Coral = Color(0xFFFF6B81)
    val Lavender = Color(0xFFF4F1FF)

    /** Hero gradient: violet -> indigo -> teal. */
    val HeroBrush = Brush.linearGradient(
        colors = listOf(Color(0xFF7B5CFF), Color(0xFF3A2AB8), Color(0xFF008F8C)),
    )

    /** Soft gradient for progress bars. */
    val ProgressBrush = Brush.horizontalGradient(listOf(Violet, Teal))
}

/** Colour tags a user can attach to a subject (stored as ARGB hex strings in Room). */
val SubjectPalette: List<Color> = listOf(
    Color(0xFF6C4DFF), // violet
    Color(0xFF00BFA6), // teal
    Color(0xFFFF6B81), // coral
    Color(0xFFFFB347), // amber
    Color(0xFF3D9BFF), // sky
    Color(0xFF9BDB4D), // lime
    Color(0xFFE056FD), // orchid
    Color(0xFFFF8A4C), // tangerine
)

fun Color.toHex(): String = "#%06X".format(0xFFFFFF and this.toArgbInt())

private fun Color.toArgbInt(): Int =
    android.graphics.Color.argb(
        (alpha * 255).toInt(), (red * 255).toInt(), (green * 255).toInt(), (blue * 255).toInt()
    )

/** Parses "#RRGGBB"; falls back to the primary violet if the string is malformed. */
fun parseColorTag(hex: String): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (e: IllegalArgumentException) {
    Aurora.Violet
}
