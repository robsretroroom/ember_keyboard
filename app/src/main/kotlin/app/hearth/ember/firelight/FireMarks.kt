package app.hearth.ember.firelight

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp

// Firelight kit, part 6 of 16: the four logos in Firelight's one-colour style (white on Dark and AMOLED, dark brown on
// Light), drawn from the same shapes as each app's own logo. Same file in all four apps, see FireSpec.kt.
// Each app's own animated logo (splash, setup, handover) keeps its own code and timing; it only takes its colours from
// FirePal.mark, markCut and markDim.

enum class FireApp { Hearth, Cauldron, Ember, Wildfire }

/**
 * The logo of [app], [size] wide and high. [flame] scales the flame of Hearth's and Cauldron's logos from 0 (cold) to 1
 * (the logo); setup grows it step by step. [label] is read by screen readers; null when the name stands beside it.
 */
@Composable
fun FireMark(app: FireApp, pal: FirePal, size: Dp, modifier: Modifier = Modifier, flame: Float = 1f, label: String? = app.name) {
    Canvas(modifier.size(size).then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier)) {
        when (app) {
            FireApp.Hearth -> grid(48f, 48f, 0f, 0f) { hearth(pal, flame) }
            FireApp.Cauldron -> grid(48f, 48f, 0f, 0f) { cauldron(pal, flame) }
            FireApp.Ember -> grid(66f, 70f, 18f, 12f) { ember(pal) }
            FireApp.Wildfire -> grid(88f, 76f, 10f, 18f) { wildfire(pal) }
        }
    }
}

private fun p(d: String): Path = PathParser().parsePathString(d).toPath()

/** Draws [block] in a grid of [gw] by [gh] units starting at [gx], [gy], fitted and centred in the canvas. */
private fun DrawScope.grid(gw: Float, gh: Float, gx: Float, gy: Float, block: DrawScope.() -> Unit) {
    val s = minOf(size.width / gw, size.height / gh)
    val ox = (size.width - gw * s) / 2f
    val oy = (size.height - gh * s) / 2f
    withTransform({
        translate(ox, oy)
        scale(s, s, pivot = Offset.Zero)
        translate(-gx, -gy)
    }) { block() }
}

private val flameOuter by lazy { p("M24,37c-4.4,0 -7,-2.8 -7,-6.4c0,-3 2,-5 3.7,-7c0.6,1.6 1.5,2.4 2.5,3c0,-3.2 1.6,-6.4 4,-8.6c0.4,4 4.8,6.2 4.8,12.2c0,3.8 -3,6.8 -8,6.8z") }
private val flameInner by lazy { p("M24,37c-2.2,0 -3.6,-1.4 -3.6,-3.2c0,-1.9 1.4,-3 2.2,-4.2c0.5,0.9 1.2,1.3 1.7,1.7c0.4,-1.4 1.3,-2.4 2,-3.3c0.9,2 1.3,3.2 1.3,4.8c0,2.4 -1.8,4.2 -3.6,4.2z") }
private val arch by lazy {
    listOf(
        "M7.000 21.100A17 17 0 0 1 9.322 13.423L12.670 15.625A13 13 0 0 0 11.000 21.100Z",
        "M10.311 11.920A17 17 0 0 1 16.450 6.769L18.037 10.448A13 13 0 0 0 13.659 14.122Z",
        "M17.825 5.412A17.7 17.7 0 0 1 30.175 5.412L28.032 10.380A12.3 12.3 0 0 0 19.968 10.380Z",
        "M31.550 6.769A17 17 0 0 1 37.689 11.920L34.341 14.122A13 13 0 0 0 29.963 10.448Z",
        "M38.678 13.423A17 17 0 0 1 41.000 21.100L37.000 21.100A13 13 0 0 0 35.330 15.625Z",
        "M7.000,22.900H11.000V31.550H7.000Z",
        "M37.000,22.900H41.000V31.550H37.000Z",
        "M7.000,33.350H11.000V42.000H7.000Z",
        "M37.000,33.350H41.000V42.000H37.000Z",
    ).map { p(it) }
}
private val potRim by lazy { p("M9 16h30v3H9z") }
private val potBody by lazy { p("M11 19h26c0 9-5 14-13 14s-13-5-13-14z") }
private val coal by lazy { p("M24,66 L31,47 L52,38 L74,46 L77,64 L58,76 L36,76 Z") }
private val coalHeart by lazy { p("M41,59 L46,50 L57,47 L64,55 L56,63 Z") }
private val fire by lazy { p("M34.26,81 L37.61,58.28 Q39.1,62.01 43.57,63.5 Q40.59,43.39 60.89,31.1 Q59.59,38.54 63.31,43.01 Q66.66,46.74 71.13,43.01 Q72.25,53.44 77.83,59.77 L67.41,81 Z") }
private val fireHeart by lazy { p("M42.46,67.97 L44.13,56.61 Q44.88,58.47 47.11,59.21 Q45.62,49.16 55.77,43.01 Q55.12,46.74 56.98,48.97 Q58.66,50.83 60.89,48.97 Q61.45,54.19 64.24,57.35 L59.03,67.97 Z") }
private val mountainsBack by lazy { listOf(p("M13.78,90.68 L30.54,58.28 L46.92,90.68 Z"), p("M59.03,90.68 L77.09,59.03 L94.41,90.68 Z")) }
private val mountainFront by lazy { p("M33.52,90.68 L51.58,50.83 L69.64,90.68 Z") }

private fun DrawScope.flame(pal: FirePal, amount: Float, dy: Float) {
    if (amount <= 0f) return
    translate(0f, dy) {
        scale(amount, amount, pivot = Offset(24f, 37f)) {
            drawPath(flameOuter, pal.mark)
            drawPath(flameInner, pal.markCut)
        }
    }
}

private fun DrawScope.hearth(pal: FirePal, amount: Float) {
    // the arch's tiles get a thin edge of their own colour, as in the app icon
    arch.forEach {
        drawPath(it, pal.mark)
        drawPath(it, pal.mark, style = Stroke(0.5f, join = StrokeJoin.Round))
    }
    flame(pal, amount, 0f)
}

private fun DrawScope.cauldron(pal: FirePal, amount: Float) {
    flame(pal, amount, 4f)
    drawLine(pal.markDim, Offset(15f, 31f), Offset(12f, 37f), 2.4f, StrokeCap.Round)
    drawLine(pal.markDim, Offset(33f, 31f), Offset(36f, 37f), 2.4f, StrokeCap.Round)
    drawPath(potRim, pal.markDim)
    drawPath(potBody, pal.mark)
    drawCircle(pal.mark, 2f, Offset(20f, 11f))
    drawCircle(pal.mark, 1.5f, Offset(27f, 8f))
    drawCircle(pal.mark, 1.1f, Offset(24f, 4f))
}

private fun DrawScope.ember(pal: FirePal) {
    drawPath(coal, pal.mark)
    drawPath(coalHeart, pal.markCut)
    drawCircle(pal.mark, 5f, Offset(66f, 27f))
    drawCircle(pal.mark, 3f, Offset(78f, 20f))
}

private fun DrawScope.wildfire(pal: FirePal) {
    drawPath(fire, pal.mark)
    drawPath(fireHeart, pal.markCut)
    mountainsBack.forEach { drawPath(it, pal.markDim) }
    drawPath(mountainFront, pal.markDim.copy(alpha = 0.8f))
    drawCircle(pal.mark, 1.3f, Offset(72.2f, 24.6f))
    drawCircle(pal.mark, 2.05f, Offset(78.6f, 31.8f))
    drawCircle(pal.mark, 1.3f, Offset(85.3f, 40.8f))
}
