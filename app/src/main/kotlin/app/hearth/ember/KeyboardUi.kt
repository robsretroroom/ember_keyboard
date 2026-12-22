package app.hearth.ember

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The buttons of the controller, already mapped to Ember's meaning (CONFIRM is A in Hearth's words). */
enum class Pad { UP, DOWN, LEFT, RIGHT, CONFIRM, BACK, X, Y, L1, R1, L2, R2, L3, R3, SELECT, START, SETTINGS }

fun keyHeight(size: Int): Dp = when (size) { 0 -> 32.dp; 2 -> 42.dp; else -> 37.dp }

@Composable
fun KeyboardView(kb: Kb, onKey: (Int, Int) -> Unit, onHint: (Pad) -> Unit, onHold: (Int, Int) -> Unit = { _, _ -> }, onAccent: (Int) -> Unit = {}) {
    val p = kb.look.pal
    CompositionLocalProvider(LocalPal provides p) {
        BoxWithConstraints(
            Modifier.fillMaxWidth()
                .background(p.surface, RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentAlignment = Alignment.TopCenter,
        ) {
            val narrow = maxWidth < 600.dp
            Column(
                Modifier.widthIn(max = 940.dp).fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = if (kb.showHints) 0.dp else 8.dp),
            ) {
                val rows = kb.rows()
                val h = keyHeight(kb.keySize)
                // the edit tools and the number pad have four rows; they share the height of the five letter rows so the keyboard never jumps
                val editH = (h * 4) / 3
                val pad = kb.layer == Layer.NUMBERS
                val accents = kb.accents
                rows.forEachIndexed { r, keys ->
                    val rowH = when {
                        kb.layer == Layer.EDIT && r < 3 -> editH
                        pad -> (h * 5) / 4
                        else -> h
                    }
                    // the accents of the held letter take the place of the number row. Written as if/else: a jump out of
                    // this loop (return@forEachIndexed) makes Compose crash when the row appears or goes away.
                    if (r == 0 && accents != null) key("accents") {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                            accents.forEachIndexed { i, v ->
                                KeyCap(K(v, Act.Text(v), 1f, null, KStyle.On), i == kb.accentIndex, rowH, Modifier.widthIn(min = 44.dp, max = 64.dp).weight(1f, fill = false)) { onAccent(i) }
                            }
                        }
                    } else key(r) {
                    // a number pad as wide as the letters would have keys far too wide to read at a glance
                    Row((if (pad) Modifier.widthIn(max = 560.dp) else Modifier).fillMaxWidth().align(Alignment.CenterHorizontally)) {
                        keys.forEachIndexed { c, k ->
                            if (k.act == null) Spacer(Modifier.weight(k.w))
                            else KeyCap(
                                k, accents == null && r == kb.row && c == kb.col, rowH, Modifier.weight(k.w),
                                onHold = if (accentsOf(k.label) != null) ({ onHold(r, c) }) else null,
                            ) { onKey(r, c) }
                        }
                    }
                    }
                }
                if (kb.showHints) HintBar(kb, narrow, onHint)
            }
        }
    }
}

@Composable
private fun HintBar(kb: Kb, narrow: Boolean, onHint: (Pad) -> Unit) {
    val p = LocalPal.current
    val l = kb.look
    val edit = kb.layer == Layer.EDIT
    fun h(pad: Pad, label: String) = Triple(when (pad) { Pad.START -> "Start"; Pad.SELECT -> "Select"; else -> l.letter(pad) }, label, pad)
    if (kb.accents != null) {
        Row(Modifier.fillMaxWidth().height(38.dp).padding(horizontal = 6.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            Hint("D-pad", "Choose") { }
            Spacer(Modifier.size(6.dp))
            Hint(l.letter(Pad.CONFIRM), "Type") { onHint(Pad.CONFIRM) }
            Spacer(Modifier.size(6.dp))
            Hint(l.letter(Pad.BACK), "Cancel") { onHint(Pad.BACK) }
        }
        return
    }
    val face = if (edit) listOf(h(Pad.CONFIRM, "Press"), h(Pad.X, "Delete"), h(Pad.Y, "Select"), h(Pad.BACK, "Letters"))
    else listOf(h(Pad.CONFIRM, "Type"), h(Pad.X, "Delete"), h(Pad.Y, "Space"), h(Pad.BACK, "Close"))
    val shoulders = when {
        edit -> emptyList()
        kb.layer == Layer.NUMBERS -> listOf(h(Pad.R1, "?123"))
        else -> listOf(h(Pad.L1, "Shift"), h(Pad.R1, if (kb.layer == Layer.SYMBOLS) "ABC" else "?123"))
    }
    val start = h(Pad.START, kb.enter.label)

    if (narrow) {
        // an upright screen has no room for one long row, so the shoulder buttons get a row of their own
        val cursor = if (kb.triggersCursor) listOf(h(Pad.L2, "‹"), h(Pad.R2, "›")) else emptyList()
        Column(Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 2.dp, bottom = 4.dp)) {
            Row(Modifier.fillMaxWidth().height(32.dp), verticalAlignment = Alignment.CenterVertically) {
                SettingsGear(onHint)
                Spacer(Modifier.size(8.dp))
                Hints(face, Modifier.weight(1f), onHint)
            }
            Hints(shoulders + cursor + (if (edit) listOf(h(Pad.L3, "‹ Field"), h(Pad.R3, "Field ›"), h(Pad.SELECT, "Edit tools")) else emptyList()) + start, Modifier.fillMaxWidth().height(32.dp), onHint)
        }
        return
    }
    Row(Modifier.fillMaxWidth().height(38.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        SettingsGear(onHint)
        Spacer(Modifier.size(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (kb.password) EIcon(Ic.Lock, p.accent, 13.dp) else Box(Modifier.size(8.dp).background(p.accent, RoundedCornerShape(3.dp)))
            Spacer(Modifier.size(8.dp))
            val chip = when {
                kb.password -> "PASSWORD"
                kb.layer == Layer.SYMBOLS -> "SYMBOLS"
                edit -> if (kb.selecting) "EDIT TOOLS · SELECTING" else "EDIT TOOLS"
                else -> "LETTERS"
            }
            T(chip, size = 11.sp, color = p.sub, weight = FontWeight.SemiBold, maxLines = 1)
        }
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            val middle = if (edit) listOf(h(Pad.L3, "‹ Field"), h(Pad.R3, "Field ›"), h(Pad.SELECT, "Edit tools")) else shoulders
            (face + middle + start).forEach { (key, label, pad) -> Hint(key, label) { onHint(pad) } }
        }
    }
}

/** Ember's settings, by touch; with the controller they are in the edit tools (Select). */
@Composable
private fun SettingsGear(onHint: (Pad) -> Unit) {
    Box(Modifier.size(32.dp).tap { onHint(Pad.SETTINGS) }, contentAlignment = Alignment.Center) { EIcon(Ic.Settings, LocalPal.current.sub, 18.dp) }
}

@Composable
private fun Hints(hints: List<Triple<String, String, Pad>>, modifier: Modifier, onHint: (Pad) -> Unit) {
    Row(modifier, horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        hints.forEach { (key, label, pad) -> Hint(key, label, tight = true) { onHint(pad) } }
    }
}
