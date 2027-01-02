package app.hearth.ember

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hearth.ember.firelight.FireSpec
import app.hearth.ember.firelight.FireType
import app.hearth.ember.firelight.ember.EmberBadge
import app.hearth.ember.firelight.ember.EmberBadgeSize
import app.hearth.ember.firelight.ember.EmberKeyKind
import app.hearth.ember.firelight.ember.emberKeyStyle
import app.hearth.ember.firelight.ember.emberKeyWord
import app.hearth.ember.firelight.fireText

// What the controller's buttons do right now, and where that is said: on the key that does the same, as a small quiet badge, or in the bar
// under the keys. Every button is said once. Whether a badge fits is worked out from the room on its key, never from the shape of the screen.

/** One button that does something now: the word for it in the bar, and what it does when a key may do the same (null: no key does). */
data class Said(val pad: Pad, val label: String, val act: Act? = null)

/** What the buttons do on [layer], in the order of the bar. [clip]: the focus is on an entry of the clipboard. */
fun Kb.says(layer: Layer = this.layer, clip: Boolean = focused()?.act is Act.Clip): List<Said> {
    val edit = layer == Layer.EDIT
    val symbols = layer == Layer.SYMBOLS || layer == Layer.MORE
    return buildList {
        add(Said(Pad.CONFIRM, if (clip) "Paste" else if (edit) "Press" else "Type"))
        add(if (clip) Said(Pad.X, "Remove") else Said(Pad.X, "Delete", Act.Delete))
        add(if (edit) Said(Pad.Y, "Select", Act.SelectToggle) else Said(Pad.Y, "Space", Act.Space))
        add(Said(Pad.BACK, if (clip) "Back" else if (edit) "Letters" else "Close"))
        // Shift changes nothing on the number pad and in the emoji, so L1 isn't named there; on the symbols it turns the page
        when (layer) {
            Layer.LETTERS -> add(Said(Pad.L1, "Shift", Act.Shift))
            Layer.SYMBOLS -> add(Said(Pad.L1, "More", Act.MoreSymbols))
            Layer.MORE -> add(Said(Pad.L1, "?123", Act.Symbols))
            else -> {}
        }
        add(if (symbols || layer == Layer.EMOJI) Said(Pad.R1, "ABC", Act.Letters) else Said(Pad.R1, "?123", Act.Symbols))
        // in the emoji L2 and R2 stand beside the groups they switch
        if (layer != Layer.EMOJI && triggersCursor) {
            add(Said(Pad.L2, "‹", Act.CursorLeft))
            add(Said(Pad.R2, "›", Act.CursorRight))
        }
        if (edit) {
            add(Said(Pad.L3, "‹ Field", Act.FieldBack))
            add(Said(Pad.R3, "Field ›", Act.FieldNext))
        }
        // in the edit tools Select leads back, as B does
        add(if (edit) Said(Pad.SELECT, "Letters", Act.Letters) else Said(Pad.SELECT, "Edit tools", Act.EditTools))
        add(Said(Pad.START, enter.label, Act.Enter))
    }
}

/** The letters printed on a button, as the badges and the bar show them. */
fun Look.printed(pad: Pad): String = when (pad) { Pad.START -> "Start"; Pad.SELECT -> "Select"; else -> letter(pad) }

/** A key's height on [layer], with the 3 around it: the edit tools and the number pad have four rows, which share the height of the five letter rows. */
fun Kb.rowHeight(layer: Layer, row: Int, h: Dp): Dp = when {
    layer == Layer.EDIT && clipRows == 0 && row < 3 -> (h * 4) / 3
    layer == Layer.NUMBERS -> (h * 5) / 4
    else -> h
}

/** A number pad as wide as the letters would have keys far too wide to read at a glance. */
val NUMBERS_WIDTH = 560.dp

/** The badges that stand on the keys, by row and column, and what the bar says instead for the buttons without one. */
class Plan(val badges: Map<Pair<Int, Int>, EmberBadge>, val bar: List<Said>)

/** Keys lower than this (with the 3 around them) have the smaller badges: the usual ones leave their signs no room. */
val LOW_KEYS = 45.5.dp

/** On keys lower than this (without the 3 around them; only the tour has them, the size "Small" is 38) a badge above the sign would push it onto the edge. */
private val BESIDE_KEYS = 37.5.dp

/** At least this much is free between "Select" in the tour and the badge above it (Paul, 2 January). */
private val SELECT_CLEAR = 5.dp

/** Measures keys and hints for [Plan]; one for a keyboard. */
class Rooms(private val measurer: TextMeasurer, private val dense: Density, /** The kit's text, for its font. */ private val style: TextStyle) {
    private fun width(text: String, size: Float, weight: FontWeight, grows: Boolean): Dp = with(dense) {
        measurer.measure(text, style.copy(fontSize = (if (grows) size else size / dense.fontScale).sp, fontWeight = weight), maxLines = 1, density = dense).size.width.toDp()
    }

    /** What [k] shows, measured from the middle of a key [room] wide: half its width, and where its ink begins and ends. */
    private class Sign(val half: Dp, val top: Dp, val bottom: Dp, /** The word, if it has one. */ val word: androidx.compose.ui.text.TextLayoutResult? = null)

    private fun sign(k: K, room: Dp, small: Boolean, usual: Boolean): Sign? {
        val icon = k.icon?.takeIf { !small || k.label.isEmpty() }
        val ink = icon?.let { inkOf(it) }
        val drawn = ink?.let { Sign(KEY_ICON / 2, KEY_ICON * (it.top / 24f - 0.5f), KEY_ICON * (it.bottom / 24f - 0.5f)) }
        if (k.label.isEmpty()) return drawn
        val kind = if (k.style == KStyle.On || k.style == KStyle.Accent) EmberKeyKind.Enter else if (k.style == KStyle.Mod) EmberKeyKind.Mod else EmberKeyKind.Letter
        val beside = if (drawn == null) 0.dp else KEY_ICON + 6.dp
        val word = with(dense) { emberKeyWord(measurer, k.label, emberKeyStyle(style, kind, k.w, small, false), (room - beside).roundToPx(), dense, if (small) 2 else 1, usual) }
        return with(dense) {
            val size = word.layoutInput.style.fontSize.toPx()
            val middle = word.size.height / 2f
            val top = (word.firstBaseline - size * 0.75f - middle).toDp()
            val bottom = (word.lastBaseline + (if (k.label.any { it in "gjpqy," }) size * 0.21f else 0f) - middle).toDp()
            Sign((beside + word.size.width.toDp()) / 2, minOf(top, drawn?.top ?: top), maxOf(bottom, drawn?.bottom ?: bottom), word)
        }
    }

    /** How far the letters of the word on a key [width] wide and [height] high are from [badge], [wide] across, above them: what is really drawn of each letter counts. */
    private fun between(sign: Sign, badge: EmberBadge, wide: Dp, width: Dp, height: Dp): Dp {
        val word = sign.word ?: return Dp.Infinity
        return with(dense) {
            val size = word.layoutInput.style.fontSize.toPx()
            val end = if (badge.middle) (width + wide) / 2 else width - badge.size.edge
            val (left, right) = (end - wide).toPx() to end.toPx()
            val under = (badge.size.edge + badge.size.height).toPx()
            val x = (width / 2 + sign.half).toPx() - word.size.width
            val y = (height / 2 + badge.down).toPx() - word.size.height / 2f
            word.layoutInput.text.text.indices.filter { word.layoutInput.text.text[it] != ' ' }.minOfOrNull { i ->
                val box = word.getBoundingBox(i)
                val high = when (word.layoutInput.text.text[i]) { in "bdfhkl" -> 0.74f; in "acegmnopqrsuvwxyz" -> 0.54f; 't' -> 0.66f; else -> 0.72f }
                val down = y + word.getLineBaseline(word.getLineForOffset(i)) - size * high - under
                val aside = maxOf(0f, left - (x + box.right - size * 0.05f), x + box.left + size * 0.05f - right)
                if (down <= 0f) aside else kotlin.math.hypot(aside, down)
            }?.toDp() ?: Dp.Infinity
        }
    }

    /** The badge [text] on [k], a key [width] wide and [height] high without the 3 around it; null where it has no room. */
    private fun badge(text: String, k: K, width: Dp, height: Dp, size: EmberBadgeSize, small: Boolean, usual: Boolean, clear: Dp): EmberBadge? {
        val wide = maxOf(size.height, width(text, size.letters, FontWeight.Bold, false) + size.air * 2)
        // clear of the ring that the focus draws inside a key
        if (wide + 7.dp > width || size.edge * 2 + size.height > height) return null
        val middle = wide > width * 0.6f
        val sign = sign(k, width, small, usual) ?: return EmberBadge(text, middle, 0.dp, size)
        // the tour's low keys: beside the sign, with 4 free at each side of both. The sign never gets smaller for it: without that room there is no badge
        if (height < BESIDE_KEYS) return if (sign.half * 2 + EmberBadge.BESIDE + wide + 8.dp <= width) EmberBadge(text, middle, 0.dp, size, beside = true) else null
        // nearer to the word than [clear] the badge goes, and the word stands in the middle
        fun clear(b: EmberBadge) = b.takeIf { clear == 0.dp || between(sign, it, wide, width, height) >= clear }
        val under = size.edge + size.height + size.gap
        // the sign's middle at its usual place, lower where it needs more, and its ink never nearer than 3 to the lower edge
        val most = height / 2 - 3.dp - sign.bottom
        val down = minOf(maxOf(size.middle - height / 2, under - height / 2 - sign.top, 0.dp), most)
        if (down >= 0.dp && height / 2 + sign.top + down >= under - 0.1.dp) return clear(EmberBadge(text, middle, down, size))
        // on a wide key the badge stands beside the sign, which keeps a little more air under it
        val beside = !middle && width / 2 - sign.half - size.edge - wide >= size.gap
        return if (beside) clear(EmberBadge(text, middle, minOf(size.middle - height / 2, most - 2.dp).coerceAtLeast(0.dp), size)) else null
    }

    /** Where everything is said on [layer] of a keyboard whose rows are [width] wide, with keys [h] high (and the 3 around them). */
    fun plan(kb: Kb, layer: Layer, clip: Boolean, width: Dp, h: Dp): Plan {
        val rows = kb.rowsOf(layer)
        val across = if (layer == Layer.NUMBERS) minOf(width, NUMBERS_WIDTH) else width
        // one size for a whole keyboard
        val size = if (h < LOW_KEYS) EmberBadgeSize.Low else EmberBadgeSize.Usual
        val says = kb.says(layer, clip)
        val found = mutableMapOf<Pad, Pair<Pair<Int, Int>, EmberBadge>>()
        for (said in says) {
            val r = if (said.act == null) -1 else rows.indexOfFirst { row -> row.any { it.act == said.act } }
            if (r < 0) continue
            val c = rows[r].indexOfFirst { it.act == said.act }
            val k = rows[r][c]
            val keyW = across * (k.w / rows[r].sumOf { it.w.toDouble() }.toFloat()) - 6.dp
            badge(kb.look.printed(said.pad), k, keyW, kb.rowHeight(layer, r, h) - 6.dp, size, small = kb.narrow && layer == Layer.EDIT, usual = kb.narrow, clear = if (kb.badgesAlways && k.act == Act.SelectToggle) SELECT_CLEAR else 0.dp)?.let { found[said.pad] = (r to c) to it }
        }
        // left and right belong together: both on their keys, or both in the bar
        for ((a, b) in listOf(Pad.L2 to Pad.R2, Pad.L3 to Pad.R3)) if (a !in found || b !in found) { found -= a; found -= b }
        // one hint is enough for two buttons that do the same: in the edit tools B says it
        val bar = says.filter { it.pad !in found && !(layer == Layer.EDIT && it.pad == Pad.SELECT) }
        val badges = found.values.toMap()
        return Plan(badges, bar)
    }

    private fun hintWidth(kb: Kb, said: Said): Dp =
        maxOf(FireSpec.HINT_KEY_COMPACT, width(kb.look.printed(said.pad), FireType.CAPS.value, FontWeight.Bold, true) + 16.dp) + 4.dp + width(said.label, FireType.SMALL.value, FontWeight.Medium, true)

    /**
     * The hints of a narrow bar in one row of [width] or in two, the first one shorter by the settings button. What the hands' four buttons do stays
     * in the first row where that fits.
     */
    fun lines(kb: Kb, bar: List<Said>, width: Dp): List<List<Said>> {
        val inner = width - 12.dp
        val first = inner - 42.dp
        fun fits(part: List<Said>, room: Dp) = part.fold(0.dp) { sum, it -> sum + hintWidth(kb, it) } + 6.dp * maxOf(0, part.size - 1) <= room
        if (fits(bar, first)) return listOf(bar)
        val face = bar.count { it.pad in FACE }
        val at = bar.indices.filter { fits(bar.take(it), first) && fits(bar.drop(it), inner) }.minByOrNull { kotlin.math.abs(it - face) }
        if (at != null) return listOf(bar.take(at), bar.drop(at))
        // the narrowest phones with large letters and small keys: as many rows as it takes
        val lines = mutableListOf(mutableListOf<Said>())
        for (said in bar) if (lines.last().isEmpty() || fits(lines.last() + said, if (lines.size == 1) first else inner)) lines.last() += said else lines += mutableListOf(said)
        return lines
    }

    /** How many rows a narrow bar has: as many as the fullest layer needs, so no key moves when a layer, an entry or the accents come. The number pad, which opens by itself, counts for itself. */
    fun rows(kb: Kb, width: Dp, h: Dp): Int {
        val bars = if (kb.layer == Layer.NUMBERS) listOf(Layer.NUMBERS to false)
        else listOf(Layer.LETTERS, Layer.SYMBOLS, Layer.MORE, Layer.EMOJI, Layer.EDIT).map { it to false } + (Layer.EDIT to true)
        return bars.maxOf { (layer, clip) -> lines(kb, plan(kb, layer, clip, width, h).bar, width).size }
    }
}

private val FACE = setOf(Pad.CONFIRM, Pad.X, Pad.Y, Pad.BACK)

/** The icon on a key. */
val KEY_ICON = 18.dp

@Composable
fun rememberRooms(dense: Density = LocalDensity.current): Rooms {
    val measurer = rememberTextMeasurer(64)
    val style = fireText(FireType.SMALL, androidx.compose.ui.graphics.Color.White)
    return remember(measurer, dense.density, dense.fontScale, style) { Rooms(measurer, dense, style) }
}
