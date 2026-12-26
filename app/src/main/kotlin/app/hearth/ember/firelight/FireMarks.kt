package app.hearth.ember.firelight

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp

// Firelight kit, part 6 of 26: the five logos in Firelight's one-colour style (white on Dark and AMOLED, dark brown on
// Light), drawn from the same shapes as each app's own logo. Same file in all five apps, see FireSpec.kt.
// Each app's own animated logo (splash, setup, handover) keeps its own code and timing; it only takes its colours from
// FirePal.mark and markDim, and draws the flame with [fireFlame], whose heart is a real hole.

enum class FireApp { Hearth, Cauldron, Ember, Wildfire, Skewer }

/**
 * The palette for a logo that stands on the cream of focus (a focused card, row or button): the logo turns dark like the
 * text, its quiet parts like the second line; the focus colour shows through its holes. Pass it to [FireMark] there.
 */
fun FirePal.markOnFocus(): FirePal = copy(mark = onFocus, markDim = onFocusSub, markCut = focusFill)

/**
 * The palette for a logo that stands in place of an icon (the "Hearth" card in the other apps' settings, a "Connect
 * Hearth" row): the whole logo in [ink], the colour the icon would have there, at rest and with the focus. Pass it to [FireMark].
 */
fun FirePal.markAsIcon(ink: Color): FirePal = copy(mark = ink, markDim = ink.copy(alpha = ink.alpha * 0.6f))

/**
 * The logo of [app], [size] wide and high. [flame] grows the flame of all five logos in the setup, from 0 (cold) to 1. Ember's two
 * sparks fly off one after the other, Wildfire's three at the end. 1 is the whole logo; setup grows it step by step. [label] is read by screen readers; null when the name stands beside it.
 */
@Composable
fun FireMark(app: FireApp, pal: FirePal, size: Dp, modifier: Modifier = Modifier, flame: Float = 1f, label: String? = app.name) {
    Canvas(modifier.size(size).then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier)) {
        when (app) {
            FireApp.Hearth -> grid(48f, 48f, 0f, 0f) { hearth(pal, flame) }
            FireApp.Cauldron -> grid(48f, 48f, 0f, 0f) { cauldron(pal, flame) }
            FireApp.Ember -> grid(48f, 48f, 0f, 0f) { ember(pal, flame) }
            FireApp.Wildfire -> grid(48f, 48f, 0f, 0f) { wildfire(pal, flame) }
            FireApp.Skewer -> grid(48f, 48f, 0f, 0f) { skewer(pal, flame) } // in FireSkewer.kt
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

/** The family's flame, on a 48 grid: the same in all five logos. */
internal val fireFlameOuter by lazy { p("M24,37c-4.4,0 -7,-2.8 -7,-6.4c0,-3 2,-5 3.7,-7c0.6,1.6 1.5,2.4 2.5,3c0,-3.2 1.6,-6.4 4,-8.6c0.4,4 4.8,6.2 4.8,12.2c0,3.8 -3,6.8 -8,6.8z") }
internal val fireFlameInner by lazy { p("M24,37c-2.2,0 -3.6,-1.4 -3.6,-3.2c0,-1.9 1.4,-3 2.2,-4.2c0.5,0.9 1.2,1.3 1.7,1.7c0.4,-1.4 1.3,-2.4 2,-3.3c0.9,2 1.3,3.2 1.3,4.8c0,2.4 -1.8,4.2 -3.6,4.2z") }
/** The flame as it is drawn: its heart is a real hole, never painted, so whatever is behind the logo shows in it. */
internal val fireFlame by lazy {
    Path().apply {
        addPath(fireFlameOuter)
        addPath(fireFlameInner)
        fillType = PathFillType.EvenOdd
    }
}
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
/** The pot, 1.3 wider all round: the fire under it is not drawn here, which leaves a thin gap between the two. */
internal val fireCauldronGap by lazy { p("M9.69,17.7 9.7,19.48 9.72,19.95 9.74,20.42 9.81,21.33 9.86,21.78 9.99,22.65 10.06,23.08 10.24,23.91 10.46,24.72 10.71,25.5 10.99,26.25 11.15,26.62 11.49,27.33 11.67,27.67 12.06,28.33 12.27,28.65 12.71,29.27 12.94,29.57 13.18,29.85 13.69,30.4 13.95,30.67 14.5,31.16 15.08,31.63 15.69,32.05 16.01,32.25 16.66,32.63 17.34,32.96 18.04,33.26 18.4,33.39 19.14,33.63 19.9,33.84 20.68,34 21.08,34.07 21.89,34.18 22.72,34.26 23.57,34.3 24.43,34.3 25.28,34.26 26.11,34.18 26.92,34.07 27.72,33.93 28.49,33.74 29.23,33.52 29.96,33.26 30.66,32.96 31.34,32.63 31.99,32.25 32.31,32.05 32.92,31.63 33.5,31.16 34.05,30.67 34.31,30.4 34.82,29.85 35.29,29.27 35.52,28.97 35.94,28.33 36.14,28.01 36.51,27.33 36.85,26.62 37.15,25.88 37.29,25.5 37.54,24.72 37.76,23.91 37.94,23.08 38.08,22.22 38.14,21.78 38.23,20.88 38.28,19.95 38.3,19.48 38.31,17.7Z") }

// Ember's coals and Wildfire's pines, on the 48 grid. Each three times: whole; with the gap round the full flame cut out; and that gap.
private val coals by lazy { p("M17,43 17.51,42.98 17.96,42.91 18.35,42.79 18.69,42.62 18.84,42.52 19.09,42.29 19.29,42 19.37,41.84 19.49,41.49 19.55,41.09 19.56,40.87 19.54,40.4 19.4,39.6 17.6,33.8 17.49,33.48 17.36,33.19 17.11,32.8 16.93,32.58 16.71,32.39 16.48,32.22 16.23,32.08 15.95,31.97 15.65,31.89 15.33,31.83 14.8,31.8 9.5,32.1 9.08,32.15 8.49,32.28 7.97,32.49 7.49,32.77 7.08,33.12 6.72,33.54 6.51,33.86 6.25,34.4 6.1,34.8 4.8,39.8 4.76,40.55 4.77,40.78 4.82,41.2 4.93,41.58 5.09,41.91 5.3,42.2 5.42,42.33 5.71,42.55 5.87,42.64 6.22,42.8 6.63,42.91 6.86,42.95 7.34,42.99ZM26.96,42.98 27.39,42.88 27.64,42.78 27.84,42.66 28.02,42.5 28.15,42.33 28.25,42.12 28.31,41.89 28.34,41.49 28.31,41.2 28.2,40.7 27,37.1 26.84,36.77 26.65,36.49 26.36,36.18 26.03,35.94 25.65,35.79 25.23,35.71 23,35.7 22.66,35.72 22.45,35.76 22.16,35.86 21.97,35.94 21.72,36.11 21.49,36.32 21.35,36.49 21.16,36.77 21,37.1 19.8,40.7 19.69,41.2 19.66,41.49 19.67,41.76 19.75,42.12 19.91,42.42 20.16,42.66 20.36,42.78 20.74,42.92 21.2,43 26.8,43ZM40.91,42.98 41.37,42.91 41.78,42.8 42.13,42.64 42.29,42.55 42.58,42.33 42.81,42.06 42.91,41.91 43.07,41.58 43.17,41.2 43.23,40.78 43.24,40.55 43.2,39.8 41.9,34.8 41.75,34.4 41.58,34.03 41.28,33.54 41.05,33.25 40.79,32.99 40.51,32.77 40.2,32.57 39.86,32.41 39.51,32.28 39.12,32.19 38.5,32.1 33.2,31.8 33.02,31.8 32.51,31.86 32.05,31.97 31.64,32.15 31.4,32.3 31.18,32.48 30.98,32.69 30.72,33.05 30.58,33.33 30.45,33.64 28.6,39.6 28.46,40.4 28.44,40.87 28.47,41.29 28.56,41.67 28.63,41.84 28.71,42 28.91,42.29 29.16,42.52 29.31,42.62 29.65,42.79 30.04,42.91 30.49,42.98 30.74,42.99 40.4,43Z") }
private val coalsCut by lazy { p("M17.26,42.99 17.51,42.98 17.96,42.91 18.35,42.79 18.69,42.62 18.84,42.52 19.09,42.29 19.29,42 19.44,41.67 19.49,41.49 19.55,41.09 19.56,40.64 19.51,40.14 19.4,39.6 17.55,33.64 17.43,33.33 17.28,33.05 17.02,32.69 16.82,32.48 16.6,32.3 16.36,32.15 15.95,31.97 15.49,31.86 14.98,31.8 14.8,31.8 9.5,32.1 8.88,32.19 8.49,32.28 8.14,32.41 7.8,32.57 7.49,32.77 7.08,33.12 6.72,33.54 6.51,33.86 6.25,34.4 6.1,34.8 4.8,39.8 4.76,40.55 4.77,40.78 4.82,41.2 4.93,41.58 5.09,41.91 5.3,42.2 5.42,42.33 5.71,42.55 5.87,42.64 6.22,42.8 6.63,42.91 6.86,42.95 7.34,42.99ZM27.12,42.95 27.39,42.88 27.64,42.78 27.84,42.66 28.09,42.42 28.25,42.12 28.31,41.89 28.34,41.63 28.33,41.35 28.28,41.04 28.2,40.7 27,37.1 26.84,36.77 26.65,36.49 26.36,36.18 26.03,35.94 25.65,35.79 25.23,35.71 23,35.7 22.66,35.72 22.45,35.76 22.16,35.86 21.97,35.94 21.72,36.11 21.49,36.32 21.35,36.49 21.16,36.77 21,37.1 19.8,40.7 19.69,41.2 19.66,41.49 19.67,41.76 19.75,42.12 19.91,42.42 20.16,42.66 20.36,42.78 20.74,42.92 21.2,43 26.8,43ZM41.14,42.95 41.37,42.91 41.78,42.8 42.13,42.64 42.29,42.55 42.58,42.33 42.81,42.06 42.99,41.75 43.13,41.39 43.17,41.2 43.23,40.78 43.24,40.31 43.2,39.8 41.9,34.8 41.67,34.21 41.49,33.86 41.17,33.39 40.92,33.12 40.51,32.77 40.03,32.49 39.51,32.28 38.92,32.15 38.5,32.1 33.2,31.8 32.84,31.81 32.51,31.86 32.04,31.98 31.72,32.24 31.24,32.58 30.88,32.81 30.64,33.19 30.45,33.64 28.6,39.6 28.54,39.88 28.49,40.14 28.44,40.64 28.44,40.87 28.47,41.29 28.56,41.67 28.63,41.84 28.8,42.15 29.03,42.41 29.31,42.62 29.65,42.79 30.04,42.91 30.49,42.98 30.74,42.99 40.4,43Z") }
private val coalsGap by lazy { p("M21.9,17.35 21.53,16.73 21.05,15.68 20.87,15.46 20.64,15.28 20.39,15.15 20.11,15.07 19.82,15.05 19.54,15.09 19.26,15.19 19.02,15.34 18.81,15.54 16.91,17.78 16.08,18.87 15.33,20.02 14.71,21.23 14.34,22.19 14.09,23.08 13.99,23.58 13.86,24.7 13.87,25.89 13.93,26.52 14.03,27.14 14.17,27.75 14.35,28.34 14.57,28.92 14.82,29.48 15.11,30.02 15.44,30.53 16.13,31.42 16.63,31.93 17.51,32.67 18.12,33.07 19.17,33.63 19.87,33.91 21.08,34.27 21.85,34.43 22.56,34.52 23.29,34.58 24.8,34.58 25.69,34.51 27.17,34.28 27.99,34.07 29.3,33.62 30.03,33.29 30.65,32.95 31.24,32.58 31.79,32.18 32.31,31.74 32.79,31.28 33.24,30.78 33.64,30.26 33.96,29.8 34.29,29.23 34.58,28.64 34.82,28.03 35.03,27.4 35.21,26.66 35.32,26.01 35.38,25.33 35.4,24.66 35.37,23.74 35.27,22.7 35.15,21.88 34.96,21.01 34.7,20.11 34.15,18.65 33.8,17.88 33.1,16.57 32.37,15.39 30.97,13.22 30.38,12.22 30.13,11.73 29.72,10.77 29.58,10.29 29.32,8.98 29.2,8.73 29.04,8.51 28.83,8.32 28.59,8.18 28.33,8.09 28.05,8.05 27.77,8.07 27.51,8.14 27.26,8.26 27.04,8.43 26.25,9.21 25.15,10.47 24.49,11.37 23.91,12.27 23.1,13.78 22.46,15.32 22.14,16.33Z") }

/** Wildfire's two pines, the left one first; its splash grows them one after the other. */
internal val firePines by lazy { p("M10.68,16.18 10.4,16.1 10.12,16.18 9.91,16.37 4.54,24.82 4.45,25.11 4.52,25.41 4.73,25.62 5.02,25.7 6.16,25.7 2.6,32.15 2.53,32.43 2.61,32.72 2.82,32.92 3.1,33 4.69,33 0.88,39.43 0.8,39.72 0.88,40.01 1.09,40.22 1.38,40.3 8.19,40.3 8.19,42.6 8.27,42.89 8.48,43.1 8.77,43.18 12.03,43.18 12.32,43.1 12.53,42.89 12.61,42.6 12.61,40.3 19.42,40.3 19.71,40.22 19.92,40.01 20,39.72 19.92,39.43 16.11,33 17.7,33 17.98,32.92 18.19,32.72 18.27,32.43 18.2,32.15 14.64,25.7 15.78,25.7 16.07,25.62 16.28,25.41 16.35,25.11 16.26,24.82 10.89,16.37ZM37.88,16.18 37.6,16.1 37.32,16.18 37.11,16.37 31.74,24.82 31.65,25.11 31.72,25.41 31.93,25.62 32.22,25.7 33.36,25.7 29.8,32.15 29.73,32.43 29.81,32.72 30.02,32.92 30.3,33 31.89,33 28.08,39.43 28,39.72 28.08,40.01 28.29,40.22 28.58,40.3 35.39,40.3 35.39,42.6 35.47,42.89 35.68,43.1 35.97,43.18 39.23,43.18 39.52,43.1 39.73,42.89 39.81,42.6 39.81,40.3 46.62,40.3 46.91,40.22 47.12,40.01 47.2,39.72 47.12,39.43 43.31,33 44.9,33 45.18,32.92 45.39,32.72 45.47,32.43 45.4,32.15 41.84,25.7 42.98,25.7 43.27,25.62 43.48,25.41 43.55,25.11 43.46,24.82 38.09,16.37Z") }
private val pinesCut by lazy { p("M10.4,16.1 10.12,16.18 9.91,16.37 4.54,24.82 4.45,25.11 4.52,25.41 4.73,25.62 5.02,25.7 6.16,25.7 2.6,32.15 2.53,32.43 2.61,32.72 2.82,32.92 3.1,33 4.69,33 0.88,39.43 0.8,39.72 0.88,40.01 1.09,40.22 1.38,40.3 8.19,40.3 8.19,42.6 8.27,42.89 8.48,43.1 8.77,43.18 12.03,43.18 12.32,43.1 12.53,42.89 12.61,42.6 12.61,40.3 16.26,40.3 15.91,39.67 15.69,39.18 15.5,38.67 15.31,38.04 15.2,37.5 15.13,37.05 15.07,36.49 15.05,35.93 15.07,35.36 15.11,34.89 15.24,34.08 15.37,33.57 15.65,32.75 15.96,32.05 16.35,31.32 16.78,30.64 17.11,30.17 14.64,25.7 15.78,25.7 16.07,25.62 16.28,25.41 16.35,25.11 16.26,24.82 10.89,16.37 10.68,16.18ZM37.6,16.1 37.32,16.18 37.11,16.37 31.74,24.82 31.65,25.11 31.72,25.41 31.93,25.62 32.22,25.7 33.36,25.7 31.93,28.29 32.34,29.01 32.64,29.6 32.89,30.15 33.15,30.79 33.39,31.47 33.62,32.27 33.78,33.03 33.9,33.82 33.98,34.64 34,35.41 33.98,36.11 33.91,36.71 33.83,37.18 33.7,37.75 33.49,38.42 33.27,38.96 33.01,39.48 32.78,39.88 32.5,40.3 35.39,40.3 35.39,42.6 35.47,42.89 35.68,43.1 35.97,43.18 39.23,43.18 39.52,43.1 39.73,42.89 39.81,42.6 39.81,40.3 46.62,40.3 46.91,40.22 47.12,40.01 47.2,39.72 47.12,39.43 43.31,33 44.9,33 45.18,32.92 45.39,32.72 45.47,32.43 45.4,32.15 41.84,25.7 42.98,25.7 43.27,25.62 43.48,25.41 43.55,25.11 43.46,24.82 38.09,16.37 37.88,16.18Z") }
/** The gap round the full flame between the pines; for a smaller flame it is scaled round the flame's foot (24, [FIRE_PINES_FOOT]). */
internal val firePinesGap by lazy { p("M22.09,28.12 21.87,27.65 21.67,27.4 21.41,27.19 21.12,27.04 20.8,26.95 20.47,26.93 20.15,26.98 19.84,27.09 19.56,27.26 19.32,27.49 17.94,29.11 17.02,30.29 16.35,31.32 15.81,32.36 15.5,33.15 15.24,34.08 15.1,34.98 15.05,35.93 15.13,37.05 15.34,38.14 15.69,39.18 16.17,40.15 16.72,40.96 17.14,41.46 17.85,42.14 18.38,42.55 19.25,43.09 19.86,43.38 20.86,43.75 21.54,43.93 22.75,44.13 23.96,44.2 24.77,44.18 26.08,44.04 26.83,43.9 28,43.57 28.69,43.31 29.27,43.05 29.81,42.75 30.33,42.42 30.82,42.07 31.27,41.68 31.7,41.27 32.09,40.83 32.71,39.98 33.01,39.48 33.27,38.96 33.49,38.42 33.67,37.86 33.81,37.29 33.91,36.71 33.98,36.11 34,35.41 33.97,34.54 33.9,33.82 33.78,33.03 33.6,32.18 33.39,31.47 33.15,30.79 32.64,29.6 32.03,28.46 31.39,27.42 30.21,25.59 29.53,24.38 29.21,23.62 29.09,23.25 28.87,22.12 28.73,21.83 28.54,21.57 28.31,21.36 28.03,21.2 27.73,21.09 27.42,21.05 27.1,21.07 26.8,21.15 26.51,21.29 26.26,21.49 25.61,22.12 24.97,22.84 24.37,23.59 23.54,24.83 23.07,25.68 22.68,26.5 22.33,27.39Z") }
internal const val FIRE_PINES_FOOT = 42.6f

private fun DrawScope.flame(pal: FirePal, amount: Float, dy: Float, color: Color = pal.mark) {
    if (amount <= 0f) return
    translate(0f, dy) {
        scale(amount, amount, pivot = Offset(24f, 37f)) {
            drawPath(fireFlame, color)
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
    // the whole pot (rim, body, legs) and a small fire under it (60 % of Hearth's flame) in the logo's colour, with a thin
    // gap between them, a real hole, so they don't run together when small; the bubbles above in the quieter colour
    clipPath(fireCauldronGap, ClipOp.Difference) { flame(pal, amount * 0.6f, 4f) }
    drawLine(pal.mark, Offset(15f, 31f), Offset(12f, 37f), 2.4f, StrokeCap.Round)
    drawLine(pal.mark, Offset(33f, 31f), Offset(36f, 37f), 2.4f, StrokeCap.Round)
    drawPath(potRim, pal.mark)
    drawPath(potBody, pal.mark)
    drawCircle(pal.markDim, 2f, Offset(20f, 11f))
    drawCircle(pal.markDim, 1.5f, Offset(27f, 8f))
    drawCircle(pal.markDim, 1.1f, Offset(24f, 4f))
}

/** [shape] with a gap kept free round the flame that stands at [foot]: a real hole, so whatever is behind the logo shows in it. */
private fun DrawScope.held(shape: Path, cut: Path, gap: Path, foot: Float, amount: Float, color: Color) {
    val path = when {
        amount >= 1f -> cut
        amount <= 0f -> shape
        // while the flame grows, the gap grows with it, from the flame's foot
        else -> Path.combine(
            PathOperation.Difference, shape,
            Path().apply {
                addPath(gap)
                transform(Matrix().apply { translate(24f, foot); scale(amount, amount); translate(-24f, -foot) })
            },
        )
    }
    drawPath(path, color)
}

private fun DrawScope.ember(pal: FirePal, amount: Float) {
    // the bed of coals: three coals, Hearth's flame on them, two sparks
    held(coals, coalsCut, coalsGap, 33.2f, amount, pal.mark)
    flame(pal, 1.25f * amount, -3.8f)
    // in the setup the two sparks fly off one after the other: the big one from about half way, the small one at the end
    val big = ((amount - 0.45f) / 0.25f).coerceIn(0f, 1f)
    val small = ((amount - 0.75f) / 0.25f).coerceIn(0f, 1f)
    if (big > 0f) drawCircle(pal.markDim, 2.1f * big, Offset(33.6f, 12.4f))
    if (small > 0f) drawCircle(pal.markDim, 1.4f * small, Offset(38.2f, 6.4f))
}

private fun DrawScope.wildfire(pal: FirePal, amount: Float) {
    // the treeline: two pines, Hearth's flame between them, three sparks. In the setup the pines stand from the first step,
    // the flame grows like Hearth's and the sparks fly off at the end.
    held(firePines, pinesCut, firePinesGap, FIRE_PINES_FOOT, amount, pal.mark)
    flame(pal, 1.05f * amount, 5.6f)
    val e = ((amount - 0.8f) / 0.2f).coerceIn(0f, 1f)
    if (e > 0f) {
        drawCircle(pal.markDim, 1.7f * e, Offset(26.6f, 11.8f))
        drawCircle(pal.markDim, 1.1f * e, Offset(21.4f, 16f))
        drawCircle(pal.markDim, 1.1f * e, Offset(23f, 6.4f))
    }
}
