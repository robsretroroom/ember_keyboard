package app.hearth.ember.firelight

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Firelight kit, part 5 of 16: the hint row. Same file in all four apps, see FireSpec.kt.

/**
 * One controller hint: [key] as the badge shows it ("A", "Start", "L2/R2"), [label] its word, and [priority] which
 * hints go first when the bar is too narrow: 0 always stays, higher numbers go first. [firePriority] gives the usual
 * order; pass your own where a screen needs another.
 */
data class FireHint(val key: String, val label: String, val priority: Int = firePriority(key), val onClick: (() -> Unit)? = null)

/**
 * The order in which hints are dropped on a narrow bar, the same in all apps: Select first, then L1, R1, B, Y, X.
 * A and Start always stay. It goes by the role of the button, so apps that swap the confirm button (Nintendo layout)
 * should pass the role's key ("A" for confirm), not the printed letter.
 */
fun firePriority(key: String): Int = when (key) {
    "A", "Start" -> 0
    "X" -> 1
    "Y" -> 2
    "B" -> 3
    "R1", "R2", "L2/R2" -> 4
    "L1", "L2" -> 5
    "Select" -> 6
    else -> 3
}

/**
 * A row of hints that measures them, instead of guessing their width from the number of letters: it drops the hints
 * with the highest [FireHint.priority] until the rest fit the width it is given, and keeps their order. So a larger
 * font, another language or wider badges can never push the hints into the buttons beside them.
 *
 * [item] draws one hint (badge and word); it should be a single row.
 */
@Composable
fun FireHintRow(
    hints: List<FireHint>,
    modifier: Modifier = Modifier,
    spacing: Dp = 18.dp,
    item: @Composable (FireHint) -> Unit,
) {
    SubcomposeLayout(modifier) { constraints ->
        val gap = spacing.roundToPx()
        val loose = Constraints(maxWidth = constraints.maxWidth, maxHeight = constraints.maxHeight)
        val slots = hints.mapIndexed { i, h -> subcompose(i) { Box { item(h) } }.map { it.measure(loose) } }
        val widths = slots.map { s -> s.sumOf { it.width } }
        val keep = hints.indices.toMutableList()
        fun total(): Int = keep.sumOf { widths[it] } + gap * maxOf(0, keep.size - 1)
        while (keep.isNotEmpty() && total() > constraints.maxWidth) {
            val drop = keep.maxByOrNull { hints[it].priority } ?: break
            if (hints[drop].priority <= 0) break
            keep.removeAt(keep.indexOf(drop))
        }
        val height = keep.maxOfOrNull { i -> slots[i].maxOfOrNull { it.height } ?: 0 } ?: 0
        val width = minOf(total(), constraints.maxWidth)
        layout(maxOf(width, constraints.minWidth), maxOf(height, constraints.minHeight)) {
            var x = 0
            keep.forEach { i ->
                slots[i].forEach { p ->
                    p.place(x, (height - p.height) / 2)
                    x += p.width
                }
                x += gap
            }
        }
    }
}
