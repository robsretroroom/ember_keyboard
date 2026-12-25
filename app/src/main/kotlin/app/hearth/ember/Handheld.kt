package app.hearth.ember

import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The parts of the handheld that the tour can light up. */
enum class Part { DPAD, STICK, FACE, L1, L2, R1, R2, SELECT, START }

private class P3(val x: Float, val y: Float, val z: Float = 0f)

/**
 * The tour's handheld, drawn at an angle: a slim device of no particular make, 440 units wide, that leans towards the
 * player. Its buttons carry no letters, because those differ between devices; the labels of the tour name them.
 */
/** The colours of the device: a dark one for dark themes, a light grey one with dark buttons for light themes. */
private class Shell(
    val back: List<Color>, val body: Color, val edge: Color, val shoulderSide: Color, val shoulderTop: Color,
    val side: Color, val cap: Color, val socket: Color, val stickRim: Color, val stickTop: Color, val stickDip: Color,
) {
    companion object {
        private fun ramp(a: Long, b: Long) = (0..8).map { i -> androidx.compose.ui.graphics.lerp(Color(a), Color(b), i / 8f) }
        val DARK = Shell(ramp(0xFF1E222A, 0xFF424955), Color(0xFF353B46), Color(0xFF5A616E), Color(0xFF15181D), Color(0xFF5B6371),
            Color(0xFF0E1013), Color(0xFF1C1F25), Color(0xFF14161A), Color(0xFF22262D), Color(0xFF454B57), Color(0xFF3A3F49))
        val LIGHT = Shell(ramp(0xFF8E949E, 0xFFC3C8D0), Color(0xFFD6DAE1), Color(0xFFA9AFB9), Color(0xFF8E949E), Color(0xFFEDEFF3),
            Color(0xFF15181C), Color(0xFF30353D), Color(0xFFB7BCC5), Color(0xFF22262D), Color(0xFF454B57), Color(0xFF3A3F49))

        /**
         * Firelight: the same device in the warm colours of [fp], each mixed from its background and text (no colour of
         * its own), so it follows the theme and the accent: dark on Dark and AMOLED, light with dark buttons on Light.
         */
        fun of(fp: app.hearth.ember.firelight.FirePal): Shell {
            val bg = fp.bg
            val ink = fp.text
            fun mix(t: Float) = androidx.compose.ui.graphics.lerp(bg, ink, t)
            fun deep(t: Float) = androidx.compose.ui.graphics.lerp(bg, Color.Black, t)
            return if (fp.mode != app.hearth.ember.firelight.FireMode.Light) Shell(
                (0..8).map { mix(0.07f + 0.13f * it / 8f) }, mix(0.17f), mix(0.32f), deep(0.25f), mix(0.32f),
                deep(0.45f), mix(0.07f), deep(0.15f), mix(0.11f), mix(0.25f), mix(0.19f),
            ) else Shell(
                (0..8).map { mix(0.38f - 0.2f * it / 8f) }, mix(0.12f), mix(0.28f), mix(0.38f), mix(0.04f),
                mix(0.92f), mix(0.80f), mix(0.24f), mix(0.86f), mix(0.70f), mix(0.76f),
            )
        }
    }
}

class Handheld(pitch: Float, private val k: Float, private val cx: Float, private val cy: Float) {
    private var sh = Shell.DARK
    private val s = sin(pitch * PI / 180).toFloat()
    private val c = cos(pitch * PI / 180).toFloat()

    private fun size(y: Float, z: Float) = 950f / (950f - (-y * s + z * c)) * k

    /** Where a point of the device is in the drawing. z goes from the front towards the player. */
    fun at(x: Float, y: Float, z: Float = 0f): Offset = size(y, z).let { q -> Offset(cx + x * q, cy + (y * c + z * s) * q) }

    private fun path(points: List<P3>) = Path().apply {
        points.forEachIndexed { i, p -> at(p.x, p.y, p.z).let { if (i == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) } }
        close()
    }

    private fun round(x0: Float, y0: Float, x1: Float, y1: Float, r: Float, z: Float = 0f, n: Int = 5): List<P3> {
        val corners = listOf(Triple(x1 - r, y0 + r, -90), Triple(x1 - r, y1 - r, 0), Triple(x0 + r, y1 - r, 90), Triple(x0 + r, y0 + r, 180))
        return corners.flatMap { (x, y, a) ->
            (0..n).map { i -> ((a + 90f * i / n) * PI / 180).let { P3(x + r * cos(it).toFloat(), y + r * sin(it).toFloat(), z) } }
        }
    }

    private fun circle(x: Float, y: Float, r: Float, z: Float = 0f) =
        (0 until 24).map { i -> (i * PI / 12).let { P3(x + r * cos(it).toFloat(), y + r * sin(it).toFloat(), z) } }

    private fun DrawScope.fill(points: List<P3>, color: Color, edge: Color? = null, edgeWidth: Float = 1.2f) {
        val path = path(points)
        drawPath(path, color)
        if (edge != null) drawPath(path, edge, style = Stroke(edgeWidth))
    }

    /** A button: its side, then its top. A lit side is the accent colour with a shadow over it. */
    private fun DrawScope.raised(height: Int, lit: Boolean, accent: Color, shape: (Float) -> List<P3>) {
        for (z in 0 until height step 2) {
            fill(shape(z.toFloat()), if (lit) accent else sh.side)
            if (lit) fill(shape(z.toFloat()), SHADE)
        }
        fill(shape(height.toFloat()), if (lit) accent else sh.cap)
    }

    private fun DrawScope.label(x: Float, y: Float, text: String, size: Float, color: Color) {
        val at = at(x, y)
        val q = size(y, 0f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = size
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            this.color = color.toArgb()
        }
        val m = Matrix().apply { setValues(floatArrayOf(q, 0f, at.x, 0f, q * (0.35f + 0.65f * c), at.y, 0f, 0f, 1f)) }
        drawIntoCanvas {
            val n = it.nativeCanvas
            n.save()
            n.concat(m)
            n.drawText(text, 0f, size * 0.35f, paint)
            n.restore()
        }
    }

    fun draw(scope: DrawScope, lit: Set<Part>, p: Pal, caps: Boolean, fp: app.hearth.ember.firelight.FirePal? = null) = with(scope) {
        sh = if (fp != null) Shell.of(fp) else if (p.dark) Shell.DARK else Shell.LIGHT
        // the body, from the back to the front
        for (i in 0..8) fill(round(-220f, -88f, 220f, 88f, 42f, -32f + 4 * i), sh.back[i])
        shoulder(Part.L2 in lit, p.accent, -200f, -130f, -40f, -19f, -95f)
        shoulder(Part.R2 in lit, p.accent, 130f, 200f, -40f, -19f, -95f)
        shoulder(Part.L1 in lit, p.accent, -208f, -112f, -16f, -3f, -92f)
        shoulder(Part.R1 in lit, p.accent, 112f, 208f, -16f, -3f, -92f)
        fill(round(-220f, -88f, 220f, 88f, 42f), sh.body, sh.edge)
        screen(p, caps)

        val cross = listOf(-7 to -22, 7 to -22, 7 to -7, 22 to -7, 22 to 7, 7 to 7, 7 to 22, -7 to 22, -7 to 7, -22 to 7, -22 to -7, -7 to -7)
        raised(6, Part.DPAD in lit, p.accent) { z -> cross.map { (x, y) -> P3(-174f + x, -38f + y, z) } }
        stick(-174f, Part.STICK in lit, p.accent)
        stick(174f, false, p.accent)
        for ((dx, dy) in listOf(0f to -21f, -21f to 0f, 21f to 0f, 0f to 21f))
            raised(6, Part.FACE in lit, p.accent) { z -> circle(174f + dx, -38f + dy, 11.5f, z) }
        for ((x, part) in listOf(-149f to Part.SELECT, 149f to Part.START))
            raised(4, part in lit, p.accent) { z -> round(x - 9, 70f, x + 9, 77f, 3.5f, z) }
    }

    private fun DrawScope.shoulder(lit: Boolean, accent: Color, x0: Float, x1: Float, z0: Float, z1: Float, top: Float) {
        for (i in 0..7) {
            val y = -58f + (top + 58f) * i / 7
            val shape = round(x0, z0, x1, z1, 6.5f).map { P3(it.x, y, it.y) }
            if (i == 7) fill(shape, if (lit) accent else sh.shoulderTop)
            else {
                fill(shape, if (lit) accent else sh.shoulderSide)
                if (lit) fill(shape, SHADE)
            }
        }
    }

    private fun DrawScope.stick(x: Float, lit: Boolean, accent: Color) {
        fill(circle(x, 36f, 23f), sh.socket)
        for (z in 0 until 10 step 2) fill(circle(x, 36f, 11f, z.toFloat()), sh.side)
        for (z in listOf(10f, 12f)) {
            fill(circle(x, 36f, 16f, z), if (lit) accent else sh.stickRim)
            if (lit) fill(circle(x, 36f, 16f, z), SHADE)
        }
        fill(circle(x, 36f, 16f, 14f), if (lit) accent else sh.stickTop)
        fill(circle(x, 36f, 11f, 14f), if (lit) Color(0x24000000) else sh.stickDip)
    }

    /** Ember on the screen, in the colours of the theme. */
    private fun DrawScope.screen(p: Pal, caps: Boolean) {
        fill(round(-128f, -78f, 128f, 78f, 9f), Color(0xFF07080A))
        fill(round(-122f, -72f, 122f, 72f, 4f), p.bg)
        fill(round(-110f, -62f, -40f, -56f, 3f), p.btn)
        fill(round(-110f, -49f, 110f, -28f, 5f), p.surface, p.accent, 1f)
        label(-86f, -38.5f, if (caps) "HELLO" else "hello", 11f, p.text)
        fill(round(-122f, -20f, 122f, 72f, 6f), p.surface)
        val w = 23.2f
        fun key(x: Float, y: Float, width: Float, text: String, bg: Color = p.btn, fg: Color = p.text, ring: Boolean = false) {
            fill(round(x, y, x + width - 2.6f, y + 13.5f, 3f, 0f, 2), bg, if (ring) p.accent else null, 1.6f)
            if (text.isNotEmpty()) label(x + (width - 2.6f) / 2, y + 6.8f, text, 9f, fg)
        }
        fun t(ch: Char) = (if (caps) ch.uppercaseChar() else ch).toString()
        listOf("1234567890" to 0f, "qwertyuiop" to 0f, "asdfghjkl" to 0.5f).forEachIndexed { r, (row, off) ->
            row.forEachIndexed { i, ch -> key(-115 + (i + off) * w, -13f + r * 16, w, t(ch), ring = ch == 'g') }
        }
        key(-115f, 35f, w * 1.5f, "⇧", if (caps) p.accent else p.btn, if (caps) p.onAccent else p.sub)
        "zxcvbnm".forEachIndexed { i, ch -> key(-115 + (i + 1.5f) * w, 35f, w, t(ch)) }
        key(-115 + 8.5f * w, 35f, w * 1.5f, "⌫", fg = p.sub)
        key(-115f, 51f, w * 2, "?123", fg = p.sub)
        key(-115 + 2 * w, 51f, w * 6, "")
        key(-115 + 8 * w, 51f, w * 2, "Enter", p.accent, p.onAccent)
    }

    private companion object {
        val SHADE = Color(0x66000000)
    }
}

/** The handheld on its own, without labels. */
@Composable
fun HandheldPicture(lit: Set<Part>, modifier: Modifier = Modifier, pitch: Float = 30f, caps: Boolean = false) {
    val p = LocalPal.current
    val fp = app.hearth.ember.firelight.ember.LocalFire.current
    Canvas(modifier.aspectRatio(470f / 216f).semantics { contentDescription = "A handheld with Ember on its screen" }) {
        val device = Handheld(pitch, 1f, 235f, 115f)
        scale(size.width / 470f, size.width / 470f, Offset.Zero) { device.draw(this, lit, p, caps, fp) }
    }
}
