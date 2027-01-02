package app.hearth.ember

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun T(
    text: String,
    modifier: Modifier = Modifier,
    size: TextUnit = app.hearth.ember.firelight.FireType.BODY,
    color: Color = LocalPal.current.text,
    weight: FontWeight = FontWeight.Medium,
    lineHeight: TextUnit = TextUnit.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    align: TextAlign? = null,
) {
    BasicText(
        text, modifier,
        style = app.hearth.ember.firelight.fireText(size, color, weight).copy(lineHeight = lineHeight, textAlign = align ?: TextAlign.Unspecified),
        maxLines = maxLines, overflow = TextOverflow.Ellipsis,
    )
}

private val iconPaths = mapOf(
    Ic.Shift to "M12 4 4 12h4v7h8v-7h4z",
    Ic.ShiftOn to "M12 4 4 12h4v7h8v-7h4z",
    Ic.CapsLock to "M12 3 4 11h4v5h8v-5h4zM8 20h8",
    Ic.Delete to "M21 5H9l-6 7 6 7h12zM17 9l-6 6M11 9l6 6",
    Ic.Left to "M15 6l-6 6 6 6",
    Ic.Right to "M9 6l6 6-6 6",
    Ic.Up to "M6 15l6-6 6 6",
    Ic.Down to "M6 9l6 6 6-6",
    Ic.Enter to "M20 5v7H5M9 8l-4 4 4 4",
    Ic.Search to "M17 11a6 6 0 1 1-12 0a6 6 0 1 1 12 0M20 20l-4.5-4.5",
    Ic.Next to "M5 12h14M13 6l6 6-6 6",
    Ic.Check to "M5 12l5 5 9-10",
    // the text caret: the edit tools, and nothing else
    Ic.Edit to app.hearth.ember.firelight.FireIcons.cursor.joinToString(""),
    Ic.Copy to "M10 8h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2h-8a2 2 0 0 1-2-2v-8a2 2 0 0 1 2-2zM16 8V5a1 1 0 0 0-1-1H5a1 1 0 0 0-1 1v10a1 1 0 0 0 1 1h3",
    Ic.Cut to "M9 18a3 3 0 1 1-6 0a3 3 0 1 1 6 0M21 18a3 3 0 1 1-6 0a3 3 0 1 1 6 0M8 16L19 4M16 16L5 4",
    Ic.Paste to "M7 4h10a2 2 0 0 1 2 2v13a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2zM9 4h6v3H9z",
    Ic.Undo to "M9 14 4 9l5-5M4 9h11a5 5 0 0 1 0 10h-3",
    Ic.Redo to "M15 14l5-5-5-5M20 9H9a5 5 0 0 0 0 10h3",
    // the sliders are the sign of the settings everywhere
    Ic.Settings to app.hearth.ember.firelight.FireIcons.sliders.joinToString(""),
    Ic.Lock to "M7 11h10a2 2 0 0 1 2 2v6a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2v-6a2 2 0 0 1 2-2zM8 11V7a4 4 0 0 1 8 0v4",
)
private val parsed = HashMap<Ic, Path>()
private fun pathOf(ic: Ic): Path = parsed.getOrPut(ic) { PathParser().parsePathString(iconPaths.getValue(ic)).toPath() }

/** Where [ic] begins and ends on its 24-unit grid, with its stroke. */
fun inkOf(ic: Ic): androidx.compose.ui.geometry.Rect = pathOf(ic).getBounds().inflate(1f)

/** A line icon on Hearth's 24-unit grid. */
@Composable
fun EIcon(ic: Ic, color: Color, size: Dp = 20.dp, modifier: Modifier = Modifier) {
    val path = remember(ic) { pathOf(ic) }
    Canvas(modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, pivot = Offset.Zero) {
            if (ic == Ic.ShiftOn) drawPath(path, color, style = Fill)
            drawPath(path, color, style = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/**
 * Touch only: a tap runs onClick, but the element never takes the controller focus.
 * Hints, glyphs and keys use it, so the D-pad only ever lands on real controls.
 */
@Composable
fun Modifier.tap(onClick: () -> Unit): Modifier {
    val current by rememberUpdatedState(onClick)
    return this.pointerInput(Unit) { detectTapGestures { current() } }
}

/** Tap, and a long press for something else, such as the accents of a letter. */
@Composable
fun Modifier.tapOrHold(onClick: () -> Unit, onHold: () -> Unit): Modifier {
    val tap by rememberUpdatedState(onClick)
    val hold by rememberUpdatedState(onHold)
    return this.pointerInput(Unit) { detectTapGestures(onTap = { tap() }, onLongPress = { hold() }) }
}

/**
 * A letter's key: it types when the finger lifts, as [tap] and [tapOrHold] do. [onPress] hears when the finger comes (true)
 * and when it lifts, slides off or the key goes away (false).
 */
@Composable
fun Modifier.tapLetter(onPress: (Boolean) -> Unit, onClick: () -> Unit, onHold: (() -> Unit)?): Modifier {
    val press by rememberUpdatedState(onPress)
    val tap by rememberUpdatedState(onClick)
    val hold by rememberUpdatedState(onHold)
    return this.pointerInput(onHold == null) {
        detectTapGestures(
            onPress = { press(true); try { tryAwaitRelease() } finally { press(false) } },
            onLongPress = if (onHold == null) null else ({ hold?.invoke() }),
            onTap = { tap() },
        )
    }
}

/** Like tap, but it acts at once and repeats while the finger stays on it, for Delete. */
@Composable
fun Modifier.holdTap(onClick: () -> Unit): Modifier {
    val current by rememberUpdatedState(onClick)
    return this.pointerInput(Unit) {
        detectTapGestures(onPress = {
            coroutineScope {
                current()
                val repeat = launch {
                    delay(400)
                    while (true) { current(); delay(60) }
                }
                tryAwaitRelease()
                repeat.cancel()
            }
        })
    }
}

/** A controller button as Hearth draws it: a round glyph with a soft shadow. */
@Composable
fun Glyph(key: String) {
    // a button named in words (the tour's labels, the tasks): the kit's hint key, cream with dark letters, as in the bar
    app.hearth.ember.firelight.FireHintKey(key, app.hearth.ember.firelight.ember.LocalFire.current, size = 22.dp)
}

/** One hint of the bottom bar: the button, or several as "L1+R1", and what it does. Hints can be tapped too. TalkBack reads both as one: "A, Type". */
@Composable
fun Hint(key: String, label: String, tight: Boolean = false, compact: Boolean = false, onClick: (() -> Unit)? = null) {
    // Firelight: the hint keys and words of the kit's hint bar
    val fp = app.hearth.ember.firelight.ember.LocalFire.current
    val m = if (onClick != null) Modifier.clip(RoundedCornerShape(12.dp)).tap(onClick) else Modifier
    Row(m.semantics(mergeDescendants = true) { }.padding(horizontal = if (tight) 0.dp else 2.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (tight) 4.dp else 6.dp)) {
        key.split("+").forEach { app.hearth.ember.firelight.FireHintKey(it, fp, size = if (compact) app.hearth.ember.firelight.FireSpec.HINT_KEY_COMPACT else app.hearth.ember.firelight.FireSpec.HINT_KEY) }
        androidx.compose.foundation.text.BasicText(label, style = app.hearth.ember.firelight.fireText(if (compact) app.hearth.ember.firelight.FireType.SMALL else app.hearth.ember.firelight.FireType.HINT, fp.text, FontWeight.Medium), maxLines = 1)
    }
}
