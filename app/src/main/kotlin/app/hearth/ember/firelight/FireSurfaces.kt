package app.hearth.ember.firelight

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Firelight kit, part 4 of 25: surfaces, the warm background and embers. Same file in all four apps, see FireSpec.kt.

/**
 * Glass: for tiles, panels and bars over content the app draws itself. Never over the game, a web page or inside the
 * keyboard: use [fireSolid] there. The softness comes from the blurred artwork in [FireBackdrop], one picture for the
 * whole screen; glass itself only tints, so a screen full of tiles costs nothing extra.
 */
fun Modifier.fireGlass(pal: FirePal, shape: Shape): Modifier =
    this.background(pal.glass, shape).border(1.dp, pal.line, shape)

/** Solid: over the game, a web page, inside the keyboard, and for tour cards. Never see-through, so text always reads. */
fun Modifier.fireSolid(pal: FirePal, shape: Shape): Modifier =
    this.background(pal.solid, shape).border(1.dp, pal.line, shape)

/**
 * The background of every Firelight screen: [FirePal.bg], optionally artwork behind it, and the warm light rising from
 * below. Nothing in it moves by itself.
 *
 * Always give it the whole screen (it fills its parent), never a part of one: the warm light is placed relative to its
 * own size, so Hearth's and Cauldron's Starting screens line up exactly at the handover only when both cover the full
 * screen.
 *
 * [art] is drawn as given. Blur it before, the way Hearth does: Coil's BlurTransformation with the Background blur
 * setting (0 to 30), never Modifier.blur, which left dark bands and edges on some devices. Pass 0 on a game's own page
 * held sideways, which shows its picture sharp.
 */
@Composable
fun FireBackdrop(
    pal: FirePal,
    modifier: Modifier = Modifier,
    art: (@Composable BoxScope.() -> Unit)? = null,
    /** A game's own page held sideways: [art] keeps its colours, without the dark top and the warm light. The page tones it down itself, only behind its words (FireSidewaysVeil). */
    clear: Boolean = false,
    content: @Composable BoxScope.() -> Unit = {},
) {
    Box(modifier.fillMaxSize().background(pal.bg)) {
        if (art != null) {
            Box(Modifier.fillMaxSize()) { art() }
            // the top of the artwork darkens, so the header always reads
            if (!clear) Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(0f to pal.bg.copy(alpha = 0.85f), 0.4f to Color.Transparent),
                ),
            )
        }
        if (pal.warmth > 0f && !(clear && art != null)) {
            Box(
                Modifier.fillMaxSize().drawBehind {
                    val w = size.width
                    val h = size.height
                    drawRect(
                        Brush.radialGradient(
                            0f to pal.tint(Color(0xFFE0702E)).copy(alpha = pal.warmth),
                            0.6f to pal.tint(Color(0xFF8A3A1A)).copy(alpha = pal.warmth / 3f),
                            1f to Color.Transparent,
                            center = Offset(w / 2f, h * 1.1f),
                            radius = maxOf(w, h) * 0.95f,
                        ),
                    )
                },
            )
        }
        content()
    }
}

/**
 * An ember: the one sign for on and off across the apps. Lit means on, ready, done or the current step; unlit (a grey
 * coal) means off, missing or still to come. [strong] is the current step of a setup or tour.
 */
@Composable
fun FireEmberDot(lit: Boolean, pal: FirePal, modifier: Modifier = Modifier, size: Dp = 8.dp, strong: Boolean = false) {
    Box(
        modifier.size(size).drawBehind {
            val r = this.size.minDimension / 2f
            if (lit) {
                drawCircle(pal.emberGlow.copy(alpha = pal.emberGlow.alpha * (if (strong) 0.6f else 0.35f)), r * (if (strong) 2.6f else 2f))
                drawCircle(pal.ember, r)
            } else {
                drawCircle(pal.coal, r)
            }
        },
    )
}
