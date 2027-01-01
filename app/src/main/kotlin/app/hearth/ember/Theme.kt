package app.hearth.ember

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Hearth's palette, the same colours as in Hearth, so the keyboard looks like part of it. */
data class Pal(
    val bg: Color, val surface: Color, val surface2: Color,
    val text: Color, val sub: Color,
    val accent: Color, val onAccent: Color, val dark: Boolean,
    val btn: Color,
    /** Thin borders. */
    val line: Color,
)

// The accent is saved by its position in these lists: a new one only ever goes at the end.
val accentNames = listOf("Amber", "Mint", "Blue", "Violet", "Pink", "Red", "Orange", "Yellow", "Lime", "Cyan", "Grey", "Flare")
val accentColors = listOf(
    Color(0xFFFFB454), Color(0xFF7CE0C3), Color(0xFF6AA9FF), Color(0xFFA58BFF), Color(0xFFFF7EB6), Color(0xFFFF6B6B),
    Color(0xFFFFA24D), Color(0xFFF2D14B), Color(0xFFA6E05A), Color(0xFF4DD6E8), Color(0xFFC8CDD6),
    app.hearth.ember.firelight.FireFlare, // the kit knows this one by its colour and makes the surfaces grey
)

/** [mode] is one that can be drawn, see [ThemeMode.shown]. */
fun palette(mode: ThemeMode, accent: Int): Pal {
    val base = accentColors[accent.coerceIn(0, accentColors.size - 1)]
    return when (mode) {
        ThemeMode.LIGHT -> Pal(
            Color(0xFFF4F1EA), Color(0xFFFFFFFF), Color(0xFFDDD8CB), Color(0xFF1B1C1F), Color(0xFF5E6168),
            // the one place where Ember's own accent gets darker on Light; what Hearth sends is darkened already
            app.hearth.ember.firelight.fireAccent(app.hearth.ember.firelight.FireMode.Light, base), Color(0xFF1B1409), false, Color(0xFFE9E5DA), Color(0xFFDDD8CB),
        )
        ThemeMode.AMOLED -> Pal(
            Color(0xFF000000), Color(0xFF0B0C0E), Color(0xFF16181C), Color(0xFFF2F3F5), Color(0xFF8D919A),
            base, Color(0xFF1B1409), true, Color(0xFF16181C), Color(0xFF16181C),
        )
        ThemeMode.DARK, ThemeMode.SYSTEM -> Pal(
            Color(0xFF14161B), Color(0xFF1D2026), Color(0xFF2A2E36), Color(0xFFF2F3F5), Color(0xFF9AA0AA),
            base, Color(0xFF1B1409), true, Color(0xFF2A2E36), Color(0xFF2A2E36),
        )
    }
}

val LocalPal = staticCompositionLocalOf { palette(ThemeMode.DARK, 0) }

/** Hearth's coral and amber, used by the logo. */
