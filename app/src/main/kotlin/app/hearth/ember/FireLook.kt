package app.hearth.ember

import androidx.compose.ui.graphics.Color
import app.hearth.ember.firelight.FireMode
import app.hearth.ember.firelight.FirePal
import app.hearth.ember.firelight.firePal

/**
 * Ember's look in Firelight: the theme (Light, Dark, AMOLED, or Hearth's when it matches Hearth) picks the Firelight
 * palette, and the chosen accent tints its glow, embers and Enter. Only the look comes from here; what the keys do,
 * which key has focus and how it moves stay in Ember's own code.
 */
fun Pal.fire(): FirePal = firePal(
    when {
        !dark -> FireMode.Light
        bg == Color.Black || bg == Color(0xFF000000) -> FireMode.Amoled
        else -> FireMode.Dark
    },
    accent,
)
