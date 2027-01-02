package app.hearth.ember

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Rect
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
import app.hearth.ember.firelight.ember.EmberKeyKind
import app.hearth.ember.firelight.ember.emberKeyStyle
import app.hearth.ember.firelight.ember.emberKeyWord
import app.hearth.ember.firelight.fireText
import kotlin.math.hypot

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

/** A key's height on [layer], with the 3 around it: the edit tools and the number pad have four rows, which share the height of the five letter rows, and so do the emoji's under their tabs. */
fun Kb.rowHeight(layer: Layer, row: Int, h: Dp): Dp = when {
    layer == Layer.EDIT && clipRows == 0 && row < 3 -> (h * 4) / 3
    layer == Layer.NUMBERS -> (h * 5) / 4
    layer == Layer.EMOJI -> (h * 5 - EMOJI_TABS) / 4
    else -> h
}

/** The emoji's groups over their keys, with the 6 under them. */
val EMOJI_TABS = 52.dp

/** [Kb.rowHeight] in whole pixels, so that the rows of every layer are together exactly as high as the five letter rows. [shown]: which of the rows in view it is. */
fun Kb.rowPixels(layer: Layer, row: Int, shown: Int, h: Dp, dense: Density): Int = with(dense) {
    val key = h.roundToPx()
    fun part(whole: Int, of: Int) = whole * (shown + 1) / of - whole * shown / of
    when {
        layer == Layer.EDIT && clipRows == 0 && row < 3 -> part(key * 4, 3)
        layer == Layer.NUMBERS -> part(key * 5, 4)
        layer == Layer.EMOJI -> part(key * 5 - EMOJI_TABS.roundToPx(), 4)
        else -> key
    }
}

/** A number pad as wide as the letters would have keys far too wide to read at a glance. */
val NUMBERS_WIDTH = 560.dp

/** The key as it looks in each of its states: Shift off, on and as caps lock, "Select" off and on. Every other key always looks the same. */
private fun K.states(): List<K> = when (act) {
    Act.Shift -> listOf(copy(icon = Ic.Shift, style = KStyle.Mod), copy(icon = Ic.ShiftOn, style = KStyle.On), copy(icon = Ic.CapsLock, style = KStyle.On))
    Act.SelectToggle -> listOf(copy(style = KStyle.Mod), copy(style = KStyle.On))
    else -> listOf(this)
}

/** The badges that stand on the keys, by row and column, and what the bar says instead for the buttons without one. [without]: the buttons whose key has no room for their badge. */
class Plan(val badges: Map<Pair<Int, Int>, EmberBadge>, val bar: List<Said>, val without: Set<Pad>)

/** At least this much is free between what is drawn of a key's own sign and its badge; with less the two would touch, and the bar says the button (Paul, 2 January). */
private val CLEAR = 2.dp

/** Measures keys and hints for [Plan]; one for a keyboard. */
class Rooms(private val measurer: TextMeasurer, private val dense: Density, /** The kit's text, for its font. */ private val style: TextStyle) {
    private fun width(text: String, size: Float, weight: FontWeight, grows: Boolean): Dp = with(dense) {
        measurer.measure(text, style.copy(fontSize = (if (grows) size else size / dense.fontScale).sp, fontWeight = weight), maxLines = 1, density = dense).size.width.toDp()
    }

    /** What is drawn of the sign on [k], a key [width] wide and [height] high without the 3 around it: its icon and every letter, each in a box of its own, in pixels. */
    private fun ink(k: K, width: Dp, height: Dp, small: Boolean, usual: Boolean): List<Rect> = with(dense) {
        val icon = k.icon?.takeIf { !small || k.label.isEmpty() }
        val (middle, line) = width.toPx() / 2 to height.toPx() / 2
        val side = KEY_ICON.toPx()
        fun drawn(left: Float) = icon?.let { inkOf(it) }?.let { Rect(left + side * it.left / 24, line + side * (it.top / 24 - 0.5f), left + side * it.right / 24, line + side * (it.bottom / 24 - 0.5f)) }
        if (k.label.isEmpty()) return listOfNotNull(drawn(middle - side / 2))
        val kind = if (k.style == KStyle.On || k.style == KStyle.Accent) EmberKeyKind.Enter else if (k.style == KStyle.Mod) EmberKeyKind.Mod else EmberKeyKind.Letter
        val before = if (icon == null) 0f else side + 6.dp.toPx()
        val word = emberKeyWord(measurer, k.label, emberKeyStyle(style, kind, k.w, small, false), (width.toPx() - before).toInt(), dense, if (small) 2 else 1, usual)
        val size = word.layoutInput.style.fontSize.toPx()
        val from = middle - (before + word.size.width) / 2
        listOfNotNull(drawn(from)) + k.label.indices.filter { k.label[it] != ' ' }.map { i ->
            val box = word.getBoundingBox(i)
            val base = line - word.size.height / 2f + word.getLineBaseline(word.getLineForOffset(i))
            val high = when (k.label[i]) { in "bdfhijkl" -> 0.75f; in "acegmnopqrsuvwxyz" -> 0.54f; 't' -> 0.66f; else -> 0.72f }
            Rect(from + before + box.left + size * 0.05f, base - size * high, from + before + box.right - size * 0.05f, base + size * if (k.label[i] in "gjpqy,") 0.21f else 0f)
        }
    }

    /** The badge [text] on [k], a key [width] wide and [height] high without the 3 around it; null where it has no room, or would touch the key's own sign, which never moves for it. */
    private fun badge(text: String, k: K, width: Dp, height: Dp, small: Boolean, usual: Boolean): EmberBadge? = with(dense) {
        val wide = maxOf(EmberBadge.HEIGHT, width(text, EmberBadge.LETTERS, FontWeight.Bold, false) + EmberBadge.AIR * 2)
        if (wide + EmberBadge.EDGE * 2 > width || EmberBadge.EDGE * 2 + EmberBadge.HEIGHT > height) return null
        val middle = wide > width * 0.5f
        val right = (if (middle) (width + wide) / 2 else width - EmberBadge.EDGE).toPx()
        val (left, under) = right - wide.toPx() to (EmberBadge.EDGE + EmberBadge.HEIGHT).toPx()
        val free = ink(k, width, height, small, usual).minOfOrNull { hypot(maxOf(0f, left - it.right, it.left - right), maxOf(0f, it.top - under)) }
        if (free != null && free < CLEAR.toPx()) null else EmberBadge(text, middle)
    }

    /** Where everything is said on [layer] of a keyboard whose rows are [width] wide, with keys [h] high (and the 3 around them). [entries]: whether the clipboard's entries stand above the edit tools, which are lower then. */
    fun plan(kb: Kb, layer: Layer, clip: Boolean, width: Dp, h: Dp, entries: Boolean = kb.clipRows > 0): Plan {
        val rows = kb.rowsOf(layer)
        val across = if (layer == Layer.NUMBERS) minOf(width, NUMBERS_WIDTH) else width
        val says = kb.says(layer, clip)
        val found = mutableMapOf<Pad, Pair<Pair<Int, Int>, EmberBadge>>()
        val keys = mutableSetOf<Pad>()
        for (said in says) {
            val r = if (said.act == null) -1 else rows.indexOfFirst { row -> row.any { it.act == said.act } }
            if (r < 0) continue
            keys += said.pad
            val c = rows[r].indexOfFirst { it.act == said.act }
            val k = rows[r][c]
            val high = if (layer == Layer.EDIT) (if (!entries && r - kb.clipRows < 3) (h * 4) / 3 else h) else kb.rowHeight(layer, r, h)
            val keyW = across * (k.w / rows[r].sumOf { it.w.toDouble() }.toFloat()) - 6.dp
            // one answer for every state of the key, so no button moves into the bar and back, and the keyboard keeps its height (Paul, 2 January)
            val all = k.states().map { badge(kb.look.printed(said.pad), it, keyW, high - 6.dp, small = kb.narrow && layer == Layer.EDIT, usual = kb.narrow) }
            if (null !in all) all.first()?.let { found[said.pad] = (r to c) to it }
        }
        // left and right belong together: both on their keys, or both in the bar
        for ((a, b) in listOf(Pad.L2 to Pad.R2, Pad.L3 to Pad.R3)) if (a !in found || b !in found) { found -= a; found -= b }
        // one hint is enough for two buttons that do the same: in the edit tools B says it
        val bar = says.filter { it.pad !in found && !(layer == Layer.EDIT && it.pad == Pad.SELECT) }
        val badges = found.values.toMap()
        return Plan(badges, bar, without = keys - found.keys)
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

    /** How many rows a narrow bar has: as many as the fullest layer needs, so no key moves when a layer, an entry of the clipboard (also the first one) or the accents come. The number pad, which opens by itself, counts for itself. */
    fun rows(kb: Kb, width: Dp, h: Dp): Int {
        fun of(layer: Layer, clip: Boolean = false, entries: Boolean = false) = lines(kb, plan(kb, layer, clip, width, h, entries).bar, width).size
        if (kb.layer == Layer.NUMBERS) return of(Layer.NUMBERS)
        val rows = listOf(Layer.LETTERS, Layer.SYMBOLS, Layer.MORE, Layer.EMOJI, Layer.EDIT).maxOf { of(it) }
        // with the history off there are never any entries
        return if (kb.clips == null) rows else maxOf(rows, of(Layer.EDIT, entries = true), of(Layer.EDIT, clip = true, entries = true))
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
