package app.hearth.ember.firelight.ember

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hearth.ember.R
import app.hearth.ember.firelight.FireApp
import app.hearth.ember.firelight.FireCardSpec
import app.hearth.ember.firelight.FireEmberDot
import app.hearth.ember.firelight.FireFocusKind
import app.hearth.ember.firelight.FireFontScale
import app.hearth.ember.firelight.FireHint
import app.hearth.ember.firelight.FireHints
import app.hearth.ember.firelight.FireIcon
import app.hearth.ember.firelight.FireIcons
import app.hearth.ember.firelight.FireMark
import app.hearth.ember.firelight.FirePal
import app.hearth.ember.firelight.LocalFireSerif
import app.hearth.ember.firelight.fireCaps
import app.hearth.ember.firelight.fireFocus
import app.hearth.ember.firelight.fireFocusFill
import app.hearth.ember.firelight.fireInk
import app.hearth.ember.firelight.fireSolid
import app.hearth.ember.firelight.fireText

// Ember's own Firelight parts: the keyboard, drawn exactly as the canvas "Firelight — all four apps" shows it. Not shared
// with the other apps. Ember is always solid (nothing see-through under the keys). The keyboard only draws: Ember passes
// its layout, the focused key and its own key handling through keyModifier, so where focus goes stays as it is.

/** Fraunces, bundled (OFL), for the titles of Ember's settings. */
val EmberFraunces = FontFamily(
    Font(R.font.fraunces_medium, FontWeight.Medium),
    Font(R.font.fraunces_semibold, FontWeight.SemiBold),
)

/** Wrap Ember's settings and setup in this: titles in Fraunces, the font size followed up to 1.3. */
@Composable
fun EmberFireType(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalFireSerif provides EmberFraunces) { FireFontScale(content) }
}

/** Ember's own three settings cards (top row). */
val EmberSettingsCards = listOf(
    FireCardSpec(FireIcons.keys, "Typing", "Letters, accents, emoji"),
    FireCardSpec(FireIcons.play, "Try it", "A field to try Ember"),
    // a card that names another app shows that app's own logo (the guide)
    FireCardSpec(FireIcons.home, "Hearth", "Hearth\u2019s look and buttons", mark = FireApp.Hearth),
)

/** The kinds of key: a letter, a quieter function key (Shift, ?123, the arrows), the orange Enter, and an empty gap. */
enum class EmberKeyKind { Letter, Mod, Enter, Gap }

/** One key of a layout: its label, its width in key widths, its kind, and what TalkBack says when the label is a sign. */
data class EmberKey(val label: String, val weight: Float = 1f, val kind: EmberKeyKind = EmberKeyKind.Letter, val spoken: String? = null)

private fun letters(s: String) = s.map { EmberKey(it.toString()) }

/** The letters layer, as on the canvas. */
val EmberLetters: List<List<EmberKey>> = listOf(
    letters("1234567890"),
    letters("qwertyuiop"),
    listOf(EmberKey("", 0.5f, EmberKeyKind.Gap)) + letters("asdfghjkl") + listOf(EmberKey("", 0.5f, EmberKeyKind.Gap)),
    listOf(EmberKey("\u21E7", 1.5f, EmberKeyKind.Mod, "Shift")) + letters("zxcvbnm") + listOf(EmberKey("\u232B", 1.5f, EmberKeyKind.Mod, "Delete")),
    listOf(
        EmberKey("?123", 1.5f, EmberKeyKind.Mod), EmberKey("\u270E", 1f, EmberKeyKind.Mod, "Edit tools"), EmberKey(","),
        EmberKey("", 4f, EmberKeyKind.Letter, "Space"), EmberKey("."), EmberKey("\u2039", 1f, EmberKeyKind.Mod, "Cursor left"),
        EmberKey("\u203A", 1f, EmberKeyKind.Mod, "Cursor right"), EmberKey("Search", 2f, EmberKeyKind.Enter),
    ),
)

/** The edit tools layer, as on the canvas. */
val EmberEditTools: List<List<EmberKey>> = run {
    val t = 2.2f
    val gap = EmberKey("", 1f, EmberKeyKind.Gap)
    val thin = EmberKey("", 0.3f, EmberKeyKind.Gap)
    listOf(
        listOf(gap, EmberKey("\u2191", 1f, EmberKeyKind.Mod, "Cursor up"), gap, thin, EmberKey("Copy", t), EmberKey("Cut", t), EmberKey("Paste", t)),
        listOf(EmberKey("\u2039", 1f, EmberKeyKind.Mod, "Cursor left"), EmberKey("Select", 1f, EmberKeyKind.Mod), EmberKey("\u203A", 1f, EmberKeyKind.Mod, "Cursor right"), thin, EmberKey("Select all", t), EmberKey("Word \u2039", t), EmberKey("Word \u203A", t)),
        listOf(gap, EmberKey("\u2193", 1f, EmberKeyKind.Mod, "Cursor down"), gap, thin, EmberKey("Undo", t), EmberKey("Redo", t), EmberKey("Line start / end", t)),
        listOf(EmberKey("ABC", 1.5f, EmberKeyKind.Mod), EmberKey("Settings", 1.8f, EmberKeyKind.Mod), EmberKey("", 3.2f, EmberKeyKind.Letter, "Space"), EmberKey("\u232B", 1.5f, EmberKeyKind.Mod, "Delete"), EmberKey("Go", 2f, EmberKeyKind.Enter)),
    )
}

/**
 * A controller's button on its key: the kit's quiet badge (FireHintKey with dim), smaller. Only a sign: it takes no touches, and TalkBack reads the
 * key as before. [middle]: at the top in the middle, where the key is narrow, else in the corner. [down]: how far the key's own sign makes room for it.
 * [beside]: on a low key, as the tour's: right after the sign, on its line, both together in the middle of the key.
 */
data class EmberBadge(val text: String, val middle: Boolean, val down: Dp, val size: EmberBadgeSize = EmberBadgeSize.Usual, val beside: Boolean = false) {
    companion object {
        /** Between a sign and the badge [beside] it. */
        val BESIDE = 4.dp
    }
}

/**
 * A badge's measures: its [height], its [letters], the [air] at each side of them, the [edge] to the key's top and right, the least [gap] to the key's
 * own sign, and where the [middle] of that sign is, from the top of the key. Low keys (the key size "Small") have the smaller one, or their signs would
 * stand on the lower edge.
 */
enum class EmberBadgeSize(val height: Dp, val letters: Float, val air: Dp, val edge: Dp, val gap: Dp, val middle: Dp) {
    Usual(16.dp, 11f, 5.dp, 4.dp, 3.dp, 30.5.dp),
    Low(14.dp, 10f, 4.dp, 3.dp, 2.dp, 25.5.dp),
}

/** [text], the kit's style, as the word on a key that isn't a letter has it. */
internal fun emberKeyStyle(text: TextStyle, kind: EmberKeyKind, weight: Float, small: Boolean, focused: Boolean): TextStyle =
    // one key wide holds "Select" only this small
    if (small) text.copy(fontSize = if (weight <= 1f) 10.sp else 12.5f.sp, fontWeight = FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center, lineHeight = 15.sp)
    else text.copy(fontSize = 15.sp, fontWeight = when { kind == EmberKeyKind.Enter -> FontWeight.Bold; focused || kind != EmberKeyKind.Letter -> FontWeight.SemiBold; else -> FontWeight.Medium })

/** One rule in every theme: the key's own ink as a light veil, and turned round on the orange key ([enter]). It fades together with the key. */
@Composable
private fun BadgeSign(badge: EmberBadge, enter: Boolean, focused: Boolean, pal: FirePal, animate: Boolean, modifier: Modifier = Modifier) {
    val veil = fireInk(focused, pal.onFocus.copy(alpha = 0.14f), if (enter) pal.onAccent else pal.text.copy(alpha = 0.16f), animate)
    val ink = fireInk(focused, pal.onFocus, if (enter) pal.accent else pal.text, animate)
    Box(
        // never read out; the name is for the tests
        modifier.clearAndSetSemantics { testTag = "badge ${badge.text}" }
            .height(badge.size.height).widthIn(min = badge.size.height).background(veil, RoundedCornerShape(50)).padding(horizontal = badge.size.air),
        contentAlignment = Alignment.Center,
    ) { BasicText(badge.text, style = fireText((badge.size.letters / LocalDensity.current.fontScale).sp, ink, FontWeight.Bold), maxLines = 1, softWrap = false) }
}

/** One key. Dense focus: cream with the ring inside. */
@Composable
fun FireEmberKey(
    key: EmberKey,
    pal: FirePal,
    focused: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 46.dp,
    animate: Boolean = true,
    /** Ember's own icon for the key (Shift, Delete, Enter), drawn in the colour given, before the label. */
    icon: (@Composable (Color) -> Unit)? = null,
    /** On a narrow screen's edit tools: a smaller label, in two lines where it needs them. */
    small: Boolean = false,
    /** Room kept at the right for a button of its own (an entry's X): the label then starts at the left and ends in "…". */
    endRoom: Dp = 0.dp,
    /** What stands behind the label and is always whole (the time of an entry of the clipboard): the label ends in "…" before it. */
    tail: String? = null,
    /** On a narrow screen: a word keeps its usual size with Android's large letters, or it would not fit its key. */
    usual: Boolean = false,
    badge: EmberBadge? = null,
) {
    if (key.kind == EmberKeyKind.Gap) { Spacer(modifier.height(height)); return }
    val shape = RoundedCornerShape(12.dp)
    val bg = when {
        key.kind == EmberKeyKind.Enter -> pal.accent
        key.kind == EmberKeyKind.Mod -> pal.text.copy(alpha = 0.07f)
        else -> pal.text.copy(alpha = 0.13f)
    }
    // fill and letter fade together with the outline
    val fg = fireInk(
        focused, pal.onFocus,
        when {
            key.kind == EmberKeyKind.Enter -> pal.onAccent
            key.kind == EmberKeyKind.Mod -> pal.sub
            else -> pal.text
        },
        animate,
    )
    val letter = key.kind == EmberKeyKind.Letter
    Box(
        modifier
            .height(height)
            .fireFocus(focused, FireFocusKind.Dense, 12.dp, pal, animate)
            .clip(shape)
            .fireFocusFill(focused, pal, shape, animate, Modifier.background(bg, shape))
            .then(if (key.spoken != null) Modifier.semantics { contentDescription = key.spoken } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(EmberBadge.BESIDE), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.offset(y = badge?.down ?: 0.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                icon?.invoke(fg)
                if (endRoom > 0.dp) BasicText(
                    key.label, Modifier.fillMaxWidth().padding(start = 10.dp, end = endRoom),
                    style = fireText(12.5f.sp, fg, FontWeight.SemiBold), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
                else if (tail != null) {
                    val style = fireText(15.sp, fg, if (focused) FontWeight.SemiBold else FontWeight.Medium)
                    BasicText(key.label, Modifier.weight(1f, fill = false).padding(start = 10.dp), style = style, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    BasicText(tail, Modifier.padding(end = 10.dp), style = style, maxLines = 1)
                }
                else if (small && key.label.isNotEmpty()) KeyWord(
                    key.label, emberKeyStyle(fireText(15.sp, fg), key.kind, key.weight, true, focused),
                    lines = 2, usual = usual,
                )
                else if (key.label.isNotEmpty()) {
                    if (letter && key.label.length <= 2) BasicText(key.label, style = fireText(19.sp, fg, if (focused) FontWeight.SemiBold else FontWeight.Medium), maxLines = 1)
                    else KeyWord(key.label, emberKeyStyle(fireText(15.sp, fg), key.kind, key.weight, false, focused), lines = 1, usual = usual)
                }
            }
            if (badge?.beside == true) BadgeSign(badge, key.kind == EmberKeyKind.Enter, focused, pal, animate)
        }
        if (badge?.beside == false) BadgeSign(
            badge, key.kind == EmberKeyKind.Enter, focused, pal, animate,
            Modifier.align(if (badge.middle) Alignment.TopCenter else Alignment.TopEnd).padding(top = badge.size.edge, end = if (badge.middle) 0.dp else badge.size.edge),
        )
    }
}

/** A word on a key, always whole: where it doesn't fit, its letters get smaller until it does. [usual]: not larger than without Android's large letters. */
@Composable
private fun KeyWord(text: String, style: TextStyle, lines: Int, usual: Boolean) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(contentAlignment = Alignment.Center) {
        val fitting = remember(text, style, constraints.maxWidth, density.fontScale, usual, lines) { emberKeyWord(measurer, text, style, constraints.maxWidth, density, lines, usual).layoutInput.style }
        BasicText(text, style = fitting, maxLines = lines)
    }
}

/** [text] as [KeyWord] draws it in [width] pixels. */
internal fun emberKeyWord(measurer: androidx.compose.ui.text.TextMeasurer, text: String, style: TextStyle, width: Int, density: androidx.compose.ui.unit.Density, lines: Int, usual: Boolean): androidx.compose.ui.text.TextLayoutResult {
    val scale = density.fontScale
    // a little air beside the word, so it never touches the edge of its key
    val room = (width - with(density) { (if (width.toDp() < 44.dp) 4.dp else 8.dp).roundToPx() }).coerceAtLeast(1)
    fun sized(part: Float) = style.copy(fontSize = style.fontSize * part, lineHeight = if (style.lineHeight.isSp) style.lineHeight * part else style.lineHeight)
    fun measured(part: Float) = measurer.measure(text, sized(part), maxLines = lines, constraints = Constraints(maxWidth = room), density = density)
    fun fits(r: androidx.compose.ui.text.TextLayoutResult) = !r.hasVisualOverflow && r.multiParagraph.intrinsics.minIntrinsicWidth <= room
    var part = if (usual && scale > 1f) 1f / scale else 1f
    var now = measured(part)
    while (part > 0.4f && !fits(now)) { part -= 0.03f; now = measured(part) }
    return now
}

/**
 * The keyboard: a solid sheet with rounded top corners at the bottom of the screen, the keys centred, at most [width]
 * wide; under them Ember's logo, the settings button, the chip that says which layer is on ("LETTERS", "EDIT TOOLS ·
 * SELECTING") and the hints. [focused] is the focused key as row and column, or null.
 */
@Composable
fun FireEmberKeyboard(
    pal: FirePal,
    rows: List<List<EmberKey>>,
    focused: Pair<Int, Int>?,
    chip: String,
    hints: List<FireHint>,
    modifier: Modifier = Modifier,
    width: Dp = 1000.dp,
    animate: Boolean = true,
    keyModifier: (Int, Int) -> Modifier = { _, _ -> Modifier },
    settings: @Composable () -> Unit = {
        Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) { FireIcon(FireIcons.sliders, pal.sub.copy(alpha = 0.8f), size = 18.dp, stroke = 2f, label = "Ember settings") }
    },
) {
    val shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    Box(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(pal.solid, shape)
            .drawBehind { drawRect(pal.line, size = Size(size.width, 1.dp.toPx())) },
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.widthIn(max = width).fillMaxWidth().padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            rows.forEachIndexed { r, row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEachIndexed { c, k ->
                        FireEmberKey(k, pal, focused == (r to c), keyModifier(r, c).weight(k.weight), animate = animate)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().height(54.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                FireMark(FireApp.Ember, pal, 24.dp, label = null)
                settings()
                Row(
                    Modifier.height(28.dp).fireSolid(pal, RoundedCornerShape(50)).padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FireEmberDot(true, pal, size = 6.dp)
                    BasicText(chip.uppercase(), style = fireCaps(pal.text).copy(fontSize = 11.sp))
                }
                Spacer(Modifier.weight(1f))
                FireHints(hints, pal, keySize = app.hearth.ember.firelight.FireSpec.HINT_KEY_COMPACT)
            }
        }
    }
}

private fun syms(s: String) = s.map { EmberKey(it.toString()) }
private val EmberBottomRow = listOf(
    EmberKey("ABC", 1.5f, EmberKeyKind.Mod), EmberKey("\u270E", 1f, EmberKeyKind.Mod, "Edit tools"), EmberKey(","),
    EmberKey("", 4f, EmberKeyKind.Letter, "Space"), EmberKey("."), EmberKey("\u2039", 1f, EmberKeyKind.Mod, "Cursor left"),
    EmberKey("\u203A", 1f, EmberKeyKind.Mod, "Cursor right"), EmberKey("Search", 2f, EmberKeyKind.Enter),
)

/** The numbers and symbols layer (?123), as on the canvas. The last key of the bottom row is the field's Enter. */
val EmberNumbers: List<List<EmberKey>> = listOf(
    syms("1234567890"),
    syms("@#\$_&-+()/"),
    listOf(EmberKey("=\\<", 1.5f, EmberKeyKind.Mod, "More symbols")) + syms("*\"':;!?") + listOf(EmberKey("\u232B", 1.5f, EmberKeyKind.Mod, "Delete")),
    listOf(EmberKey("", 1f, EmberKeyKind.Gap)) + syms("%~|\u2022\u221A\u03C0") + listOf(EmberKey("", 1f, EmberKeyKind.Gap)),
    EmberBottomRow,
)

/** The more-symbols layer (=\<), as on the canvas. */
val EmberSymbols: List<List<EmberKey>> = listOf(
    syms("~`|\u2022\u221A\u03C0\u00F7\u00D7\u00B6\u2206"),
    syms("\u00A3\u20AC\u00A5^\u00B0={}\\"),
    listOf(EmberKey("?123", 1.5f, EmberKeyKind.Mod)) + syms("\u00A9\u00AE\u2122\u2713[]<>") + listOf(EmberKey("\u232B", 1.5f, EmberKeyKind.Mod, "Delete")),
    listOf(EmberKey("", 1f, EmberKeyKind.Gap)) + syms("\u00BF\u00A1\u00AB\u00BB\u201E\u201C\u201D") + listOf(EmberKey("", 1f, EmberKeyKind.Gap)),
    EmberBottomRow,
)

/** The accents of the common letters, in the order the bar shows them. */
val EmberAccentsOf: Map<Char, String> = mapOf(
    'a' to "\u00E0\u00E1\u00E2\u00E4\u00E6\u00E3\u00E5\u0101", 'e' to "\u00E8\u00E9\u00EA\u00EB\u0113\u0117\u0119",
    'i' to "\u00EE\u00EF\u00ED\u012B\u012F\u00EC", 'o' to "\u00F4\u00F6\u00F2\u00F3\u0153\u00F8\u014D\u00F5",
    'u' to "\u00FB\u00FC\u00F9\u00FA\u016B", 'c' to "\u00E7\u0107\u010D", 'n' to "\u00F1\u0144", 's' to "\u00DF\u015B\u0161", 'y' to "\u00FF", 'z' to "\u017E\u017A\u017C",
)

/**
 * The accents bar: a solid row of keys just above the keyboard, over the letter it belongs to. Left and right choose, A
 * types, B cancels. [focused] is the chosen accent.
 */
@Composable
fun FireEmberAccents(accents: String, focused: Int, pal: FirePal, modifier: Modifier = Modifier, animate: Boolean = true, keyModifier: (Int) -> Modifier = { Modifier }) {
    Row(
        modifier.clip(RoundedCornerShape(18.dp)).background(pal.solid).padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        accents.forEachIndexed { i, ch ->
            FireEmberKey(EmberKey(ch.toString()), pal, i == focused, keyModifier(i).size(52.dp, 48.dp), height = 48.dp, animate = animate)
        }
    }
}
