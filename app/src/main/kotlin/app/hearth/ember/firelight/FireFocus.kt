package app.hearth.ember.firelight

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

// Firelight kit, part 3 of 24: focus. Same file in all four apps, see FireSpec.kt.

/** Which focus an item gets. See FireSpec for the numbers. */
enum class FireFocusKind {
    /** Tiles, cards and covers: grow up to FireSpec.GROW, a thin ring and a glow outside the item. Needs FireSpec.GAP around it. */
    Grow,
    /** Keys, list rows, tabs, menu rows, text fields, buttons in a row: a ring inside the item, nothing outside it. */
    Dense,
}

/**
 * The Firelight focus of one item, the same in every app. Put it first in the item's modifier chain, before its clip and
 * background, so the glow stays outside the clip:
 *
 *     Modifier.fireFocus(focused, FireFocusKind.Grow, FireSpec.TILE_RADIUS, pal, animate).clip(shape).background(fill)
 *
 * The caller fills the focused item with [FirePal.focusFill] and its text with [FirePal.onFocus]; this draws the rest:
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
): Modifier = composed {
    val spec: AnimationSpec<Float> = if (animate) tween(FireSpec.FOCUS_MS) else snap()
    val t by animateFloatAsState(if (focused) 1f else 0f, spec, label = "fireFocus")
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
                    glowPaint.color = pal.glow.copy(alpha = pal.glow.alpha * t).toArgb()
                    glowPaint.maskFilter = BlurMaskFilter(glowPx, BlurMaskFilter.Blur.NORMAL)
                    drawIntoCanvas { it.nativeCanvas.drawRoundRect(0f, 0f, w, h, cornerPx, cornerPx, glowPaint) }
                    // the thin ring just outside the edge
                    val half = ringPx / 2f
                    drawRoundRect(
                        color = pal.ring.copy(alpha = pal.ring.alpha * t),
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
                        color = pal.innerRing.copy(alpha = pal.innerRing.alpha * t),
                        topLeft = Offset(half, half),
                        size = Size(this.size.width - innerPx, this.size.height - innerPx),
                        cornerRadius = CornerRadius(maxOf(0f, cornerPx - half)),
                        style = Stroke(innerPx),
                    )
                }
            },
        )
}
