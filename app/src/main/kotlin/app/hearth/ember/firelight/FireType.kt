package app.hearth.ember.firelight

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

// Firelight kit, part 7 of 26: type. Same file in all five apps, see FireSpec.kt.

/** The serif for titles. Each app provides its bundled Fraunces here; without it, the system serif. */
val LocalFireSerif = staticCompositionLocalOf<FontFamily> { FontFamily.Serif }

/** The sans for everything else. */
val LocalFireSans = staticCompositionLocalOf<FontFamily> { FontFamily.Default }

/** Text sizes of every Firelight screen. */
object FireType {
    /** In an app that follows Android's font size setting: up to this much; above it, text stays at this size so layouts hold. */
    const val MAX_FONT_SCALE = 1.3f

    val SCREEN_TITLE = 30.sp
    val STATE_TITLE = 30.sp
    val DIALOG_TITLE = 24.sp
    val CARD_TITLE = 24.sp
    /** On a card too narrow for [CARD_TITLE]: two side by side on a phone held upright. */
    val CARD_TITLE_NARROW = 18.sp
    val SPLASH_NAME = 32.sp
    val ROW = 16.sp
    val BODY = 15.sp
    val BUTTON = 15.sp
    val HINT = 14.sp
    val SMALL = 13.sp
    val CAPS = 12.sp
    val BYLINE = 12.sp
}

/** A title in the serif. Titles get a minimum height, never a fixed one, and cut long text with "…". */
@Composable
fun fireTitle(size: TextUnit, color: Color, weight: FontWeight = FontWeight.SemiBold): TextStyle =
    TextStyle(fontFamily = LocalFireSerif.current, fontSize = size, fontWeight = weight, color = color, letterSpacing = (-0.01).em)

/** Everything that is not a title. */
@Composable
fun fireText(size: TextUnit, color: Color, weight: FontWeight = FontWeight.Medium): TextStyle =
    TextStyle(fontFamily = LocalFireSans.current, fontSize = size, fontWeight = weight, color = color)

/** Small capitals such as STEP 2 OF 4 or CONTINUE. */
@Composable
fun fireCaps(color: Color): TextStyle =
    TextStyle(fontFamily = LocalFireSans.current, fontSize = FireType.CAPS, fontWeight = FontWeight.Bold, color = color, letterSpacing = 0.1.em)

/**
 * Wrap an app's root in this: caps Android's font size setting at [FireType.MAX_FONT_SCALE]. It changes nothing in an app
 * that fixes its font scale at 1.0 (Hearth, Cauldron, Wildfire for now). See docs/FIRELIGHT.md, "Text size".
 */
@Composable
fun FireFontScale(content: @Composable () -> Unit) {
    val d = LocalDensity.current
    val capped = minOf(d.fontScale, FireType.MAX_FONT_SCALE)
    if (capped == d.fontScale) content() else CompositionLocalProvider(LocalDensity provides Density(d.density, capped), content = content)
}
