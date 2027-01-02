package app.hearth.ember

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.abs

/** A key under a finger: its letter, and where the key lies in the keyboard's view, in pixels. */
data class Press(val label: String, val key: androidx.compose.ui.geometry.Rect)

/** What a key does. */
sealed interface Act {
    data class Text(val s: String) : Act
    data object Shift : Act
    data object Delete : Act
    data object Space : Act
    data object Enter : Act
    data object Symbols : Act
    /** The second page of symbols. */
    data object MoreSymbols : Act
    data object Letters : Act
    data object EditTools : Act
    data object CursorLeft : Act
    data object CursorRight : Act
    data object CursorUp : Act
    data object CursorDown : Act
    data object SelectToggle : Act
    data object Copy : Act
    data object Cut : Act
    data object Paste : Act
    data object SelectAll : Act
    data object WordLeft : Act
    data object WordRight : Act
    data object Undo : Act
    data object Redo : Act
    data object LineEnds : Act
    data object Emoji : Act
    /** One entry of the clipboard history, by its place in the list. */
    data class Clip(val index: Int) : Act
    data object FieldBack : Act
    data object FieldNext : Act
    data object Settings : Act
}

enum class KStyle { Normal, Mod, On, Accent }

enum class Ic { Shift, ShiftOn, CapsLock, Delete, Left, Right, Up, Down, Enter, Search, Next, Check, Edit, Copy, Cut, Paste, Undo, Redo, Lock, Settings }

/** One key. A key without an action is an empty gap of its width; its label, if it has one, is a quiet line there, which takes no focus and no touch. */
data class K(
    val label: String,
    val act: Act?,
    val w: Float = 1f,
    val icon: Ic? = null,
    val style: KStyle = KStyle.Normal,
    val description: String = label,
)

/** A key with a popup under a finger: one that types a single letter, digit or symbol. */
val K.hasPopup: Boolean get() = act is Act.Text && act.s.codePointCount(0, act.s.length) == 1

enum class Layer { LETTERS, SYMBOLS, MORE, EDIT, NUMBERS, EMOJI }
enum class ShiftState { OFF, AUTO, ONCE, LOCK }

/** The Enter key for the field being typed into: its label, icon and editor action (null types a new line). */
data class EnterInfo(val label: String, val icon: Ic, val action: Int?)

private fun gap(w: Float) = K("", null, w)

/** What stands beside the edit tools as long as the clipboard history is empty. */
const val CLIPS_EMPTY = "What you copy shows here"

/** The letters with accented variants, the German ones first. Hold a letter to choose one. */
private val variants = mapOf(
    'a' to "äàáâæãåā", 'c' to "çćč", 'e' to "éèêëēėę", 'i' to "íìîïīį", 'l' to "ł", 'n' to "ñń",
    'o' to "öóòôœøõō", 's' to "ßśš", 'u' to "üúùûū", 'y' to "ýÿ", 'z' to "žźż",
)

/** The variants of a letter, in the case of the letter; null when it has none. */
fun accentsOf(label: String): List<String>? {
    val c = label.singleOrNull() ?: return null
    val list = variants[c.lowercaseChar()] ?: return null
    // ß has no one-letter capital in most fonts' everyday use, so a capital S offers ẞ
    return list.map { v -> if (c.isUpperCase()) (if (v == 'ß') "ẞ" else v.uppercase()) else v.toString() }
}
/** The emoji panel: ten to a row, three rows in view. */
const val EMOJI_COLUMNS = 10
const val EMOJI_VISIBLE = 3

private fun chars(s: String) = s.map { K(it.toString(), Act.Text(it.toString())) }

/** The letter layouts: English QWERTY, German QWERTZ (ü, ö and ä on keys of their own) and French AZERTY. */
enum class LetterLayout(val title: String, val sub: String, val rows: List<String>, val half: Boolean) {
    QWERTY("QWERTY", "English", listOf("qwertyuiop", "asdfghjkl", "zxcvbnm"), true),
    QWERTZ("QWERTZ", "German, with ü, ö and ä", listOf("qwertzuiopü", "asdfghjklöä", "yxcvbnm"), false),
    AZERTY("AZERTY", "French", listOf("azertyuiop", "qsdfghjklm", "wxcvbn'"), false);

    companion object {
        /** The layout for a device's [language] ("de", "fr", ...), used until somebody chooses one. */
        fun forLanguage(language: String): LetterLayout = when (language) { "de" -> QWERTZ; "fr" -> AZERTY; else -> QWERTY }
        fun of(name: String): LetterLayout = entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: QWERTY
    }
}

/**
 * Everything the keyboard shows and where the controller focus is.
 * The keys are rows of weighted keys; up and down go to the key whose centre is closest.
 */
class Kb {
    var layer by mutableStateOf(Layer.LETTERS)
    var shift by mutableStateOf(ShiftState.OFF)
    var row by mutableIntStateOf(2)
    var col by mutableIntStateOf(5)
    var selecting by mutableStateOf(false)
    var enter by mutableStateOf(EnterInfo("Enter", Ic.Enter, null))
    var password by mutableStateOf(false)
    var webField by mutableStateOf(false)
    /** Ordinary text, where a double space may type a period: no password, web or email address, or number. */
    var plainText by mutableStateOf(true)
    var triggersCursor by mutableStateOf(true)
    var look by mutableStateOf(Look(palette(ThemeMode.DARK, 0), confirmRight = false, lettersSwapped = false))
    var keySize by mutableIntStateOf(1)
    /** Whether things may move: off while Android's "Remove animations" is on. Read each time the keyboard opens. */
    var animate by mutableStateOf(true)
    /** Only in the tour, on a short screen: the keys are this high, whatever the key size. */
    var fitHeight by mutableStateOf<androidx.compose.ui.unit.Dp?>(null)
    var showHints by mutableStateOf(true)
    /** Only in the tour, which has no bar: the buttons stand on their keys all the same, also without a controller. */
    var badgesAlways by mutableStateOf(false)
    /** Whether the buttons stand on their keys: exactly while the hints show. An open letter's accents have the bar for themselves. */
    val badges: Boolean get() = (badgesAlways || showHints && !touch) && accents == null
    /** "Key popups" is on: the keyboard tells which letter a finger is on. */
    var popups by mutableStateOf(false)
    /** The keys under a finger that have a popup. */
    val pressed = androidx.compose.runtime.mutableStateListOf<Press>()
    /** Whether popups may show in this field: never where a password or a PIN is typed. Without them there is no room kept above the keys. */
    val popupsHere: Boolean get() = popups && !password
    /** The clear strip above the keyboard, in pixels, that a popup of the top row reaches into; it belongs to the app behind. */
    var strip = 0
    /** The screen is narrow (a phone held upright): the clipboard's entries stand in a row above the edit tools, and long labels are icons. */
    var narrow by mutableStateOf(false)
    /** Narrow and without a controller: the slim row with touch buttons in place of the hints. Decided when the keyboard opens. */
    var touch by mutableStateOf(false)
    var layout by mutableStateOf(LetterLayout.QWERTY)
    /** A phone number field: the number pad offers + and * instead of , and . */
    var phone by mutableStateOf(false)
    /** Up from the top row goes to the bottom one, and the other way round. */
    var wrapRows by mutableStateOf(true)

    /**
     * The clipboard history beside the edit tools, newest first, as words for the keys ("text · 2 min"); null when the
     * history is off. Only in memory, see EmberIme.
     */
    var clips by mutableStateOf<List<String>?>(null)

    /** How many rows stand above the edit tools: 1 for the clipboard's entries on a narrow screen, while there are any. */
    val clipRows: Int get() = if (narrow && !clips.isNullOrEmpty()) 1 else 0

    /** The emoji panel's groups (Recent first, when there are any), each with the emoji this device can draw; the open group; the first row in view. */
    var emojiGroups by mutableStateOf<List<Pair<String, List<String>>>>(emptyList())
    var emojiGroup by mutableIntStateOf(0)
    var emojiTop by mutableIntStateOf(0)

    /** Opens another group (L2/R2, or a tap on its tab), at its top. */
    fun emojiTab(to: Int) {
        if (emojiGroups.isEmpty()) return
        emojiGroup = (to + emojiGroups.size) % emojiGroups.size
        emojiTop = 0
        row = 0
        col = 0
    }

    /** Scrolls the emoji by a finger, by [d] rows. */
    fun emojiScroll(d: Int) {
        emojiTop = (emojiTop + d).coerceIn(0, maxOf(0, emojiRows() - EMOJI_VISIBLE))
    }

    private fun emojiRows(): Int = ((emojiGroups.getOrNull(emojiGroup)?.second?.size ?: 0) + EMOJI_COLUMNS - 1) / EMOJI_COLUMNS

    /** The emoji of the open group in rows, then ABC, space, delete and Enter. A row ends in gaps where the group runs out. */
    private fun emoji(): List<List<K>> {
        val list = emojiGroups.getOrNull(emojiGroup)?.second.orEmpty()
        val grid = list.chunked(EMOJI_COLUMNS).map { r -> r.map { K(it, Act.Text(it), 1f, null, KStyle.Normal, it) } + List(EMOJI_COLUMNS - r.size) { gap(1f) } }
        return grid + listOf(listOf(
            K("ABC", Act.Letters, 1.5f, null, KStyle.Mod),
            K("", Act.Space, 5f, null, KStyle.Normal, "Space"),
            K("", Act.Delete, 1.5f, Ic.Delete, KStyle.Mod, "Delete"),
            enterKey(),
        ))
    }

    /** The accents of the held letter, shown in place of the number row, and the chosen one. */
    var accents by mutableStateOf<List<String>?>(null)
    var accentIndex by mutableIntStateOf(0)

    fun moveAccent(d: Int) {
        val list = accents ?: return
        accentIndex = (accentIndex + d + list.size) % list.size
    }

    fun rows(): List<List<K>> = rowsOf(layer)

    fun rowsOf(layer: Layer): List<List<K>> = when (layer) {
        Layer.LETTERS -> letters()
        Layer.SYMBOLS -> symbols()
        Layer.MORE -> moreSymbols()
        Layer.EDIT -> edit()
        Layer.NUMBERS -> numbers()
        Layer.EMOJI -> emoji()
    }

    /** A big pad for numbers and PINs. ?123 leads to the symbols, and from there ABC to the letters. */
    private fun numbers(): List<List<K>> {
        val del = K("", Act.Delete, 1f, Ic.Delete, KStyle.Mod, "Delete")
        return listOf(
            chars("123") + K("-", Act.Text("-"), 1f, null, KStyle.Mod),
            chars("456") + if (phone) K("+", Act.Text("+"), 1f, null, KStyle.Mod) else K(",", Act.Text(","), 1f, null, KStyle.Mod),
            chars("789") + del,
            listOf(K("?123", Act.Symbols, 1f, null, KStyle.Mod), K("0", Act.Text("0")),
                if (phone) K("*", Act.Text("*")) else K(".", Act.Text(".")), K(enter.label, Act.Enter, 1f, enter.icon, KStyle.Accent)),
        )
    }

    // a narrow screen has no room for the word beside the icon
    private fun enterKey() = K(if (narrow) "" else enter.label, Act.Enter, 2f, enter.icon, KStyle.Accent, enter.label)
    private fun editKey() = K("", Act.EditTools, 1f, Ic.Edit, KStyle.Mod, "Edit tools")
    private fun arrows() = listOf(
        K("", Act.CursorLeft, 1f, Ic.Left, KStyle.Mod, "Cursor left"),
        K("", Act.CursorRight, 1f, Ic.Right, KStyle.Mod, "Cursor right"),
    )

    private fun letters(): List<List<K>> {
        val upper = shift != ShiftState.OFF
        fun ls(s: String) = s.map { val c = if (upper) it.uppercaseChar() else it; K(c.toString(), Act.Text(c.toString())) }
        val shiftKey = when (shift) {
            ShiftState.OFF -> K("", Act.Shift, 1.5f, Ic.Shift, KStyle.Mod, "Shift")
            ShiftState.LOCK -> K("", Act.Shift, 1.5f, Ic.CapsLock, KStyle.On, "Caps lock")
            else -> K("", Act.Shift, 1.5f, Ic.ShiftOn, KStyle.On, "Shift")
        }
        val l = layout
        return listOf(
            chars("1234567890"),
            ls(l.rows[0]),
            // QWERTY's middle row is one key short, so it sits half a key in on each side
            if (l.half) listOf(gap(0.5f)) + ls(l.rows[1]) + gap(0.5f) else ls(l.rows[1]),
            listOf(shiftKey) + ls(l.rows[2]) + K("", Act.Delete, 1.5f, Ic.Delete, KStyle.Mod, "Delete"),
            listOf(
                K("?123", Act.Symbols, 1.5f, null, KStyle.Mod),
                editKey(),
                K(",", Act.Text(",")),
                K("", Act.Space, 4f, null, KStyle.Normal, "Space"),
                K(".", Act.Text(".")),
            ) + arrows() + enterKey(),
        )
    }

    private fun symbols(): List<List<K>> = listOf(
        chars("1234567890"),
        chars("@#\$_&-+()/"),
        listOf(gap(0.5f)) + chars("*\"':;!?=%") + gap(0.5f),
        chars("~`|\\[]{}<>") + K("", Act.Delete, 1.5f, Ic.Delete, KStyle.Mod, "Delete"),
        listOf(
            K("ABC", Act.Letters, 1.5f, null, KStyle.Mod),
            editKey(),
            K("\u263A", Act.Emoji, 1f, null, KStyle.Mod, "Emoji"),
            K(",", Act.Text(",")),
            // it takes its room from the space bar alone, so every other key keeps its place
            K("More", Act.MoreSymbols, 1.3f, null, KStyle.Mod, "More symbols"),
            K("", Act.Space, 1.7f, null, KStyle.Normal, "Space"),
            dotKey(),
        ) + arrows() + enterKey(),
    )

    private fun dotKey() = if (webField) K(".com", Act.Text(".com"), 1.4f) else K(".", Act.Text("."))

    /**
     * The second page of symbols: what Ember's boards show and the first page has not. The numbers stay on top, and "?123" lies where
     * "More" is on the first page, so the same key goes there and back.
     */
    private fun moreSymbols(): List<List<K>> = listOf(
        chars("1234567890"),
        chars("\u20AC\u00A3\u00A5\u00A2\u00B0\u00A9\u00AE\u2122\u00A7\u00B6"),
        chars("\u2022\u2026\u2013\u2014\u00AB\u00BB\u201E\u201C\u201D\u2713"),
        chars("\u00D7\u00F7\u00B1\u2260\u221A\u03C0\u2206^\u00BF\u00A1") + K("", Act.Delete, 1.5f, Ic.Delete, KStyle.Mod, "Delete"),
        listOf(
            K("ABC", Act.Letters, 1.5f, null, KStyle.Mod),
            editKey(),
            K(",", Act.Text(",")),
            K("?123", Act.Symbols, 2.3f, null, KStyle.Mod, "First page of symbols"),
            K("", Act.Space, 1.7f, null, KStyle.Normal, "Space"),
            dotKey(),
        ) + arrows() + enterKey(),
    )

    private fun edit(): List<List<K>> {
        // on a narrow screen the middle of the arrows is wide enough for "Select", and the tools beside it are a little narrower
        val t = if (narrow) 2.07f else 2.2f
        val side = if (narrow) 0.9f else 1f
        val middle = if (narrow) 1.7f else 1f
        val air = if (narrow) 0.2f else 0.3f
        // with the history on, its entries stand at the right of the first three rows: right from the tools goes into them
        // (on a narrow screen they have a row of their own above the tools instead)
        val c = if (narrow) null else clips
        val entries = clips.orEmpty()
        val top = if (clipRows == 0) emptyList() else listOf(List(3) { i ->
            entries.getOrNull(i)?.let { K(it.substringBeforeLast("  \u00B7  "), Act.Clip(i), 1f, null, KStyle.Normal, "Paste: $it") } ?: gap(1f)
        })
        fun clip(i: Int): List<K> = when {
            c == null -> emptyList()
            i < c.size -> listOf(gap(0.3f), K(c[i], Act.Clip(i), 3.4f, null, KStyle.Normal, "Paste: ${c[i]}"))
            // nothing copied yet: the room stays free, so no key ever moves, and the middle row says what it is for
            else -> listOf(gap(0.3f), if (c.isEmpty() && i == 1) K(CLIPS_EMPTY, null, 3.4f) else gap(3.4f))
        }
        return top + listOf(
            listOf(gap(side), K("", Act.CursorUp, middle, Ic.Up, KStyle.Mod, "Cursor up"), gap(side), gap(air),
                K("Copy", Act.Copy, t, Ic.Copy), K("Cut", Act.Cut, t, Ic.Cut), K("Paste", Act.Paste, t, Ic.Paste)) + clip(0),
            listOf(K("", Act.CursorLeft, side, Ic.Left, KStyle.Mod, "Cursor left"),
                K("Select", Act.SelectToggle, middle, null, if (selecting) KStyle.On else KStyle.Mod),
                K("", Act.CursorRight, side, Ic.Right, KStyle.Mod, "Cursor right"), gap(air),
                K("Select all", Act.SelectAll, t), K("Word ‹", Act.WordLeft, t), K("Word ›", Act.WordRight, t)) + clip(1),
            listOf(gap(side), K("", Act.CursorDown, middle, Ic.Down, KStyle.Mod, "Cursor down"), gap(side), gap(air),
                K("Undo", Act.Undo, t, Ic.Undo), K("Redo", Act.Redo, t, Ic.Redo), K("Line start / end", Act.LineEnds, t)) + clip(2),
            listOf(K("ABC", Act.Letters, 1.5f, null, KStyle.Mod), K(if (narrow) "" else "Settings", Act.Settings, if (narrow) 1.2f else 1.8f, Ic.Settings, KStyle.Mod, "Settings"),
                // in a form these reach the other fields; the space bar stays on the letters
                K("‹ Field", Act.FieldBack, 1.6f, null, KStyle.Mod), K("Field ›", Act.FieldNext, 1.6f, null, KStyle.Mod),
                K("", Act.Delete, 1.5f, Ic.Delete, KStyle.Mod, "Delete"), enterKey()),
        )
    }

    fun focused(): K? = rows().getOrNull(row)?.getOrNull(col)

    private fun center(r: List<K>, i: Int): Float {
        val total = r.sumOf { it.w.toDouble() }.toFloat()
        var before = 0f
        for (j in 0 until i) before += r[j].w
        return (before + r[i].w / 2f) / total
    }

    /** Move the focus; returns false when there is nowhere to go. */
    fun move(dx: Int, dy: Int): Boolean {
        val rs = rows()
        if (dy != 0) {
            val target = if (wrapRows) (row + dy + rs.size) % rs.size else row + dy
            if (target !in rs.indices || target == row) return false
            val x = center(rs[row], col.coerceIn(0, rs[row].size - 1))
            col = nearest(rs[target], x)
            row = target
            // the emoji scroll with the focus: three rows are in view, the bottom row always
            if (layer == Layer.EMOJI && row < rs.size - 1) {
                if (row < emojiTop) emojiTop = row
                if (row >= emojiTop + EMOJI_VISIBLE) emojiTop = row - EMOJI_VISIBLE + 1
            }
            return true
        }
        val r = rs[row]
        var c = col
        repeat(r.size) {
            c = (c + dx + r.size) % r.size
            if (r[c].act != null) { col = c; return true }
        }
        return false
    }

    private fun nearest(r: List<K>, x: Float): Int {
        var best = 0
        var bestD = Float.MAX_VALUE
        r.forEachIndexed { i, k ->
            if (k.act == null) return@forEachIndexed
            val d = abs(center(r, i) - x)
            if (d < bestD) { bestD = d; best = i }
        }
        return best
    }

    /** After the layer changes, keep the focus at about the same place, on a real key. */
    fun clampFocus() {
        val rs = rows()
        val oldRow = rs.getOrNull(row)
        row = row.coerceIn(0, rs.size - 1)
        val x = if (oldRow != null && col in oldRow.indices) center(oldRow, col) else 0.5f
        col = nearest(rs[row], x)
    }

    /** Turns to the other page of symbols ([to] is SYMBOLS or MORE), with the focus on the key that leads back. */
    fun turnPage(to: Layer) {
        layer = to
        accents = null
        val back = if (to == Layer.MORE) Act.Symbols else Act.MoreSymbols
        row = rows().lastIndex
        col = rows()[row].indexOfFirst { it.act == back }
    }

    /** Where the last [turnInPlace] came from: the key it led to, and the place on the row it was for. */
    private var turned: Pair<Triple<Layer, Int, Int>, Float>? = null

    /**
     * L1 on the symbols: the other page, with the focus in its place, in the same row on the key nearest to where it was. Pressed again without
     * a move between, it leads back to the very key it came from, although the bottom rows of the two pages have other keys.
     */
    fun turnInPlace() {
        val from = rows().getOrNull(row)?.takeIf { col in it.indices }
        val x = turned?.takeIf { it.first == Triple(layer, row, col) }?.second ?: from?.let { center(it, col) } ?: 0.5f
        layer = if (layer == Layer.MORE) Layer.SYMBOLS else Layer.MORE
        accents = null
        row = row.coerceIn(0, rows().lastIndex)
        col = nearest(rows()[row], x)
        turned = Triple(layer, row, col) to x
    }

    /** Focus the letters key with this label, such as "g". */
    fun focusLetter(label: String) {
        val rs = letters()
        rs.forEachIndexed { r, keys ->
            keys.forEachIndexed { c, k -> if (k.label.equals(label, ignoreCase = true) && k.act != null) { row = r; col = c; return } }
        }
    }
}
