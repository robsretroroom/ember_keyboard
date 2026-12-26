package app.hearth.ember.firelight

import androidx.compose.foundation.MarqueeAnimationMode
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import android.graphics.BlurMaskFilter
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.zIndex

// Firelight kit, part 3 of 26: focus. Same file in all five apps, see FireSpec.kt.

/** Which focus an item gets. See FireSpec for the numbers. */
enum class FireFocusKind {
    /** Tiles, cards and covers: grow up to FireSpec.GROW, a thin ring and a glow outside the item. Needs FireSpec.GAP around it. */
    Grow,
    /** Keys, list rows, tabs, menu rows, text fields, buttons in a row: a ring inside the item, nothing outside it. */
    Dense,
}

/** How far an item is into its focus, 0 to 1: FireSpec.FOCUS_MS in, FireSpec.FOCUS_OUT_MS out; at once without [animate]. */
@Composable
fun fireFocusShare(focused: Boolean, animate: Boolean): Float {
    val spec: AnimationSpec<Float> = if (animate) tween(if (focused) FireSpec.FOCUS_MS else FireSpec.FOCUS_OUT_MS) else snap()
    val t by animateFloatAsState(if (focused) 1f else 0f, spec, label = "fireFocus")
    return t
}

/** The colour of a text or an icon on an item that can have focus: [on] while it has it, [off] while not, fading with the item's fill. */
@Composable
fun fireInk(focused: Boolean, on: Color, off: Color, animate: Boolean = true): Color = fireMix(off, on, fireFocusShare(focused, animate))

/** [a] at 0, [b] at 1, exactly. */
fun fireMix(a: Color, b: Color, t: Float): Color = if (t <= 0f) a else if (t >= 1f) b else lerp(a, b, t)

/** The fill of an item that can have focus: [rest] (glass, solid, nothing) while it has none, FirePal.focusFill over it while it has, fading in between. */
fun Modifier.fireFocusFill(focused: Boolean, pal: FirePal, shape: Shape, animate: Boolean, rest: Modifier = Modifier): Modifier = composed {
    val t = fireFocusShare(focused, animate)
    when {
        t >= 1f -> background(pal.focusFill, shape)
        t <= 0f -> then(rest)
        else -> then(rest).background(pal.focusFill.copy(alpha = pal.focusFill.alpha * t), shape)
    }
}

/**
 * A name on one line that may be cut off with "…": while its item has focus it scrolls by, after a short wait, and
 * again after a pause of 2.5 seconds, so all of it can be read. Only with [animate]; a name that fits stays as it is. For names in lists, rows and tiles; a
 * large title that stands alone takes the whole width and a second line instead.
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.fireLongName(focused: Boolean, animate: Boolean): Modifier =
    if (focused && animate) this.basicMarquee(Int.MAX_VALUE, MarqueeAnimationMode.Immediately, 2500, 900) else this

/**
 * The Firelight focus of one item, the same in every app. Put it first in the item's modifier chain, before its clip and
 * background, so the glow stays outside the clip:
 *
 *     Modifier.fireFocus(focused, FireFocusKind.Grow, FireSpec.TILE_RADIUS, pal, animate).clip(shape)
 *         .fireFocusFill(focused, pal, shape, animate, Modifier.fireGlass(pal, shape))
 *
 * [fireFocusFill] fills the focused item with [FirePal.focusFill] and [fireInk] gives its text [FirePal.onFocus], both
 * fading together with this; this draws the rest:
 * - a focused item is drawn above its neighbours (zIndex), so the next tile in a grid cannot cover its glow;
 * - Grow: one uniform scale, so the longer side grows FireSpec.GROW and nothing is stretched; growing only with
 *   [animate] on, as in the apps today; then FireSpec.RING and FireSpec.GLOW outside the item;
 * - Dense: FireSpec.INNER_RING inside the item, drawn over its content.
 *
 * The whole effect stays within FireSpec.REACH of the item's edge. Lists and grids need FireSpec.EDGE of padding, or
 * they cut the glow of their first and last rows.
 */
fun Modifier.fireFocus(
    focused: Boolean,
    kind: FireFocusKind,
    corner: Dp,
    pal: FirePal,
    animate: Boolean,
    /** The item stays see-through while focused (a tile whose picture keeps its background): the glow is drawn only outside it, so it does not tint the inside. */
    seeThrough: Boolean = false,
): Modifier = composed {
    val t = fireFocusShare(focused, animate)
    // the outline of the item that lost focus is faint at once and gone before its fill, so no bare outline is left behind
    val k = if (focused) t else FireSpec.FOCUS_OUT_RING * t * t
    var size by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    val growPx = with(density) { FireSpec.GROW.toPx() }
    val glowPx = with(density) { FireSpec.GLOW.toPx() }
    val ringPx = with(density) { FireSpec.RING.toPx() }
    val innerPx = with(density) { FireSpec.INNER_RING.toPx() }
    val cornerPx = with(density) { corner.toPx() }
    val glowPaint = remember { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG) }
    val longer = maxOf(size.width, size.height).toFloat()
    val scale = if (kind == FireFocusKind.Grow && animate && longer > 0f) 1f + t * 2f * growPx / longer else 1f

    this
        .zIndex(if (focused) 1f else 0f)
        .onSizeChanged { size = it }
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .then(
            if (kind == FireFocusKind.Grow) {
                Modifier.drawBehind {
                    if (t <= 0f) return@drawBehind
                    val w = this.size.width
                    val h = this.size.height
                    // the glow: a blurred rounded shape the size of the item; the item's own fill covers its inner part
                    glowPaint.color = pal.glow.copy(alpha = pal.glow.alpha * k).toArgb()
                    glowPaint.maskFilter = BlurMaskFilter(glowPx, BlurMaskFilter.Blur.NORMAL)
                    val glow = { drawIntoCanvas { it.nativeCanvas.drawRoundRect(0f, 0f, w, h, cornerPx, cornerPx, glowPaint) } }
                    if (seeThrough) {
                        val inside = Path().apply { addRoundRect(RoundRect(0f, 0f, w, h, CornerRadius(cornerPx))) }
                        clipPath(inside, ClipOp.Difference) { glow() }
                    } else glow()
                    // the thin ring just outside the edge
                    val half = ringPx / 2f
                    drawRoundRect(
                        color = pal.ring.copy(alpha = pal.ring.alpha * k),
                        topLeft = Offset(-half, -half),
                        size = Size(w + ringPx, h + ringPx),
                        cornerRadius = CornerRadius(cornerPx + half),
                        style = Stroke(ringPx),
                    )
                }
            } else {
                Modifier.drawWithContent {
                    drawContent()
                    if (t <= 0f) return@drawWithContent
                    val half = innerPx / 2f
                    drawRoundRect(
                        color = pal.innerRing.copy(alpha = pal.innerRing.alpha * k),
                        topLeft = Offset(half, half),
                        size = Size(this.size.width - innerPx, this.size.height - innerPx),
                        cornerRadius = CornerRadius(maxOf(0f, cornerPx - half)),
                        style = Stroke(innerPx),
                    )
                }
            },
        )
}
