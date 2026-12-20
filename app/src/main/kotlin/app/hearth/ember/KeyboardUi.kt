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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The buttons of the controller, already mapped to Ember's meaning (CONFIRM is A in Hearth's words). */
enum class Pad { UP, DOWN, LEFT, RIGHT, CONFIRM, BACK, X, Y, L1, R1, L2, R2, SELECT, START, SETTINGS }

fun keyHeight(size: Int): Dp = when (size) { 0 -> 32.dp; 2 -> 42.dp; else -> 37.dp }

@Composable
fun KeyboardView(kb: Kb, onKey: (Int, Int) -> Unit, onHint: (Pad) -> Unit) {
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
                // the edit tools have four rows; they share the height of the five letter rows so the keyboard never jumps
                val editH = (h * 4) / 3
                rows.forEachIndexed { r, keys ->
                    val rowH = if (kb.layer == Layer.EDIT && r < 3) editH else h
                    Row(Modifier.fillMaxWidth()) {
                        keys.forEachIndexed { c, k ->
                            if (k.act == null) Spacer(Modifier.weight(k.w))
                            else KeyCap(k, r == kb.row && c == kb.col, rowH, Modifier.weight(k.w)) { onKey(r, c) }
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
    Row(Modifier.fillMaxWidth().height(38.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        // Ember's settings, by touch; with the controller they are in the edit tools (Select)
        Box(Modifier.size(32.dp).tap { onHint(Pad.SETTINGS) }, contentAlignment = Alignment.Center) { EIcon(Ic.Settings, p.sub, 18.dp) }
        Spacer(Modifier.size(4.dp))
        if (!narrow) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (kb.password) EIcon(Ic.Lock, p.accent, 13.dp) else Box(Modifier.size(8.dp).background(p.accent, RoundedCornerShape(3.dp)))
                Spacer(Modifier.size(8.dp))
                val chip = when {
                    kb.password -> "PASSWORD"
                    kb.layer == Layer.SYMBOLS -> "SYMBOLS"
                    kb.layer == Layer.EDIT -> if (kb.selecting) "EDIT TOOLS · SELECTING" else "EDIT TOOLS"
                    else -> "LETTERS"
                }
                T(chip, size = 11.sp, color = p.sub, weight = FontWeight.SemiBold, maxLines = 1)
            }
        }
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            val enter = kb.enter.label
            val hints: List<Triple<String, String, Pad>> = when (kb.layer) {
                Layer.EDIT -> listOf(
                    Triple("A", "Press", Pad.CONFIRM), Triple("X", "Delete", Pad.X), Triple("Y", "Select", Pad.Y),
                    Triple("B", "Letters", Pad.BACK), Triple("Select", "Edit tools", Pad.SELECT), Triple("Start", enter, Pad.START),
                )
                else -> listOf(
                    Triple("A", "Type", Pad.CONFIRM), Triple("X", "Delete", Pad.X), Triple("Y", "Space", Pad.Y),
                    Triple("B", "Close", Pad.BACK), Triple("L1", "Shift", Pad.L1),
                    Triple("R1", if (kb.layer == Layer.SYMBOLS) "ABC" else "?123", Pad.R1), Triple("Start", enter, Pad.START),
                )
            }
            val shown = if (narrow) hints.filter { it.first in setOf("A", "X", "Y", "B", "Start") } else hints
            shown.forEach { (key, label, pad) -> Hint(key, label) { onHint(pad) } }
        }
    }
}
