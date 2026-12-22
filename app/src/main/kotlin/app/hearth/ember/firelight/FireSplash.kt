package app.hearth.ember.firelight

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Firelight kit, part 15 of 24: the frame of the splash in Hearth, Cauldron and Wildfire. Same file in all four apps,
// see FireSpec.kt. Hearth's timing: 5.2 seconds; each app keeps its own logo animation inside the frame, on the same
// clock (0 to 100). A tap skips it; with animations off it is not shown.

object FireSplashSpec {
    const val TOTAL_MS = 5200
    val LOGO = 210.dp
    val GLOW = 420.dp
    /** When things happen, in percent of the splash. */
    const val GLOW_IN_FROM = 30f
    const val GLOW_IN_TO = 53f
    const val NAME_IN_FROM = 50f
    const val NAME_IN_TO = 59f
    const val BYLINE_IN_FROM = 58f
    const val BYLINE_IN_TO = 65f
    const val BYLINE_ALPHA = 0.85f
    const val FADE_FROM = 84f
    const val FADE_TO = 99f
    const val BACKGROUND_FADE_FROM = 90f
    const val BYLINE = "by Rob\u2019s Retro Room"
}

/** Position of [t] between [a] and [b], from 0 to 1. */
fun fireSeg(t: Float, a: Float, b: Float): Float = ((t - a) / (b - a)).coerceIn(0f, 1f)

/**
 * The splash frame at time [t] (0 to 100): the theme's background with the warm light, the accent glow, [logo] (the
 * app's own animation, FireSplashSpec.LOGO square), the name and the byline, all fading out together at the end.
 */
@Composable
fun FireSplashFrame(
    name: String,
    pal: FirePal,
    t: Float,
    modifier: Modifier = Modifier,
    logo: @Composable BoxScope.() -> Unit,
) {
    val s = FireSplashSpec
    val fade = 1f - fireSeg(t, s.FADE_FROM, s.FADE_TO)
    val glow = fireSeg(t, s.GLOW_IN_FROM, s.GLOW_IN_TO) * (1f - fireSeg(t, s.FADE_FROM, 100f))
    Box(modifier.fillMaxSize().alpha(1f - fireSeg(t, s.BACKGROUND_FADE_FROM, 100f))) {
        FireBackdrop(pal)
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(s.GLOW).alpha(glow).background(
                    Brush.radialGradient(listOf(pal.accent.copy(alpha = 0.25f), pal.accent.copy(alpha = 0.08f), Color.Transparent)),
                ),
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(s.LOGO).alpha(fade), contentAlignment = Alignment.Center, content = logo)
                Spacer(Modifier.height(8.dp))
                BasicText(name, Modifier.alpha(fireSeg(t, s.NAME_IN_FROM, s.NAME_IN_TO) * fade), style = fireTitle(FireType.SPLASH_NAME, pal.text))
                Spacer(Modifier.height(2.dp))
                BasicText(s.BYLINE, Modifier.alpha(fireSeg(t, s.BYLINE_IN_FROM, s.BYLINE_IN_TO) * s.BYLINE_ALPHA * fade), style = fireText(FireType.BYLINE, pal.sub))
            }
        }
    }
}
