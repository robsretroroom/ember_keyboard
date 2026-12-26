package app.hearth.ember.firelight

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

// Firelight kit, part 26 of 26: Skewer's logo and what is made of it: the progress of a build, the sign of a step, and the
// skewer standing beside a list. Same file in all five apps, see FireSpec.kt; only Skewer uses the parts. The logo itself is
// FireMark(FireApp.Skewer, ...); its flame is the family's (fireFlameOuter and fireFlameInner in FireMarks.kt).

private const val ROD = 12.5f

/** The flame of Skewer's logo, on its 48 grid. [amount] is its size (0 is none), [flicker] how much higher it burns than at rest (0.05 is a lot). */
private fun DrawScope.skewerFlame(pal: FirePal, amount: Float = 1f, flicker: Float = 0f) {
    if (amount <= 0f) return
    withTransform({
        translate(-3.6f, 4.45f)
        scale(1.15f, 1.15f, Offset.Zero)
        scale(amount * (1f - flicker * 0.6f), amount * (1f + flicker), Offset(24f, 37f))
    }) {
        drawPath(fireFlameOuter, pal.mark)
        drawPath(fireFlameInner, pal.markCut)
    }
}

private fun DrawScope.skewerRod(pal: FirePal) {
    drawLine(pal.markDim, Offset(6.5f, ROD), Offset(46.5f, ROD), 2.8f, StrokeCap.Round)
    drawCircle(pal.markDim, 2.7f, Offset(3.6f, ROD), style = Stroke(2.2f))
}

/** Skewer's logo on its 48 grid: three pieces on a skewer over the family's flame. Only the flame grows with [amount]. */
internal fun DrawScope.skewer(pal: FirePal, amount: Float) {
    skewerFlame(pal, amount)
    withTransform({ rotate(-14f, Offset(24f, ROD)) }) {
        skewerRod(pal)
        drawRoundRect(pal.mark, Offset(9.6f, 5.7f), Size(10f, 13.6f), CornerRadius(3f))
        drawCircle(pal.mark, 5.9f, Offset(26f, ROD))
        drawRoundRect(pal.mark, Offset(32.4f, 5.7f), Size(10f, 13.6f), CornerRadius(3f))
    }
}

/** Skewer's logo drawn into a canvas of one's own, filling its smaller side; everywhere else use [FireMark]. */
fun DrawScope.fireSkewerMark(pal: FirePal, flame: Float = 1f) = scale(size.minDimension / 48f, Offset.Zero) { skewer(pal, flame) }

/**
 * The logo as progress: each of its three pieces is a step, from 0 (still to come: an outline) to 1 (done: the logo's own
 * colour); between them the piece fills from below in the ember. [flicker] moves the flame while something runs, only with
 * animations on; 0 stands still.
 */
@Composable
fun FireSkewerProgress(steps: List<Float>, pal: FirePal, modifier: Modifier = Modifier, flicker: Float = 0f, label: String? = null) {
    Canvas(modifier.then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier)) {
        scale(size.minDimension / 48f, Offset.Zero) {
            skewerFlame(pal, flicker = flicker)
            withTransform({ rotate(-14f, Offset(24f, ROD)) }) {
                skewerRod(pal)
                piece(steps.getOrElse(0) { 0f }, pal, Rect(9.6f, 5.7f, 19.6f, 19.3f), 3f)
                piece(steps.getOrElse(1) { 0f }, pal, Rect(20.1f, 6.6f, 31.9f, 18.4f), 5.9f)
                piece(steps.getOrElse(2) { 0f }, pal, Rect(32.4f, 5.7f, 42.4f, 19.3f), 3f)
            }
        }
    }
}

private fun DrawScope.piece(done: Float, pal: FirePal, r: Rect, corner: Float) {
    val round = CornerRadius(corner)
    if (done >= 1f) { drawRoundRect(pal.mark, r.topLeft, r.size, round); return }
    val started = done > 0f
    drawRoundRect(if (started) pal.solid else pal.bg, r.topLeft, r.size, round)
    if (started) clipRect(r.left, r.bottom - r.height * done, r.right, r.bottom) { drawRoundRect(pal.ember, r.topLeft, r.size, round) }
    val s = 0.4f
    drawRoundRect(if (started) pal.ember else pal.coal, Offset(r.left + s / 2, r.top + s / 2), Size(r.width - s, r.height - s), CornerRadius(corner - s / 2), style = Stroke(s))
}

/** One piece of the skewer as the sign of a step in a list: [round] for the one in the middle. The same states as [FireSkewerProgress]. */
@Composable
fun FireSkewerPiece(done: Float, round: Boolean, pal: FirePal, modifier: Modifier = Modifier) {
    Canvas(modifier.size(26.dp, 30.dp)) {
        val k = size.height / 13.6f
        scale(k, Offset.Zero) {
            val w = size.width / k
            piece(done, pal, if (round) Rect(w / 2 - 5.9f, 0.9f, w / 2 + 5.9f, 12.7f) else Rect(w / 2 - 5f, 0f, w / 2 + 5f, 13.6f), if (round) 5.9f else 3f)
        }
    }
}

/** The measurements of the skewer that stands up beside a list. */
object FireSkewerRailSpec {
    val WIDTH = 28.dp
    /** Above the first row (the ring) and below the last (the flame). */
    val TOP = 14.dp
    val BOTTOM = 60.dp
}

/**
 * One row's part of the standing skewer: the rod through the whole height and the row's piece in the middle, a square and a
 * ball in turns. [first] draws the ring above it, [last] the tip and the flame below; [lit] is the chosen one, in the ember.
 * [gap] is the space between two rows, in pixels.
 */
fun DrawScope.fireSkewerRail(index: Int, first: Boolean, last: Boolean, lit: Boolean, gap: Float, pal: FirePal) {
    val u = size.width / 13.6f
    val x = size.width / 2
    val rod = 2.8f * u
    val top = if (first) -FireSkewerRailSpec.TOP.toPx() else -gap / 2 - 1f
    val bottom = if (last) size.height + 10.dp.toPx() else size.height + gap / 2 + 1f
    drawLine(pal.markDim, Offset(x, if (first) top + 5.4f * u else top), Offset(x, bottom), rod, if (last) StrokeCap.Round else StrokeCap.Butt)
    if (first) drawCircle(pal.markDim, 2.7f * u, Offset(x, top + 2.7f * u), style = Stroke(2.2f * u))
    val under = 6.dp.toPx()
    if (last) withTransform({
        translate(x - 24f * u * 1.15f, bottom + under - 18f * u * 1.15f)
        scale(u * 1.15f, u * 1.15f, Offset.Zero)
    }) { drawPath(fireFlameOuter, pal.mark); drawPath(fireFlameInner, pal.markCut) }
    val c: Color = if (lit) pal.ember else pal.mark
    val y = size.height / 2
    if (index % 2 == 0) drawRoundRect(c, Offset(0f, y - 5f * u), Size(size.width, 10f * u), CornerRadius(3f * u))
    else drawCircle(c, 5.9f * u, Offset(x, y))
}
