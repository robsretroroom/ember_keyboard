package app.hearth.ember.firelight

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Firelight kit, part 22 of 25: the text field (search, Wildfire's address and find bar) and the search screen with the
// shared keys (Hearth, Cauldron, Wildfire). Same file in all four apps, see FireSpec.kt.

/**
 * A text field as a pill: [icon] at the left, what was typed (or [hint]), the accent caret while [focused], and [trailing]
 * at the right ("3 results"). The field only draws what it is given; the app keeps its own text handling.
 */
@Composable
fun FireField(
    text: String,
    hint: String,
    pal: FirePal,
    focused: Boolean,
    modifier: Modifier = Modifier,
    icon: List<String>? = FireIcons.search,
    height: Dp = 44.dp,
    textSize: Float = 16f,
    animate: Boolean = true,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier
            .height(height)
            .fireFocus(focused, FireFocusKind.Dense, height / 2, pal, animate)
            .clip(shape)
            .fireFocusFill(focused, pal, shape, animate, Modifier.fireGlass(pal, shape))
            .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) FireIcon(icon, fireInk(focused, pal.onFocusAccent, pal.text, animate), size = 18.dp, stroke = 2f)
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            val empty = text.isEmpty()
            BasicText(
                if (empty) hint else text,
                Modifier.weight(1f, fill = false),
                style = fireText(textSize.sp, if (empty) (fireInk(focused, pal.onFocusSub, pal.sub, animate)) else (fireInk(focused, pal.onFocus, pal.text, animate))),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (focused && !empty) Box(Modifier.padding(start = 1.dp).size(2.dp, (textSize + 6).dp).background(pal.onFocusAccent))
        }
        trailing?.invoke(this)
    }
}

/**
 * The shared search keys: [rows] (FireKeys.PLAIN or SHIFTED), then Shift, Space, Delete and Clear. [focused] is the
 * focused key as row and column (row FireKeys rows count for the bottom row), or null. [keyModifier] is where the app
 * wires each key's focus, by row and column.
 */
@Composable
fun FireKeyGrid(
    rows: List<String>,
    pal: FirePal,
    focused: Pair<Int, Int>?,
    modifier: Modifier = Modifier,
    key: Dp = 46.dp,
    gap: Dp = 5.dp,
    shift: Boolean = false,
    animate: Boolean = true,
    keyModifier: (Int, Int) -> Modifier = { _, _ -> Modifier },
    onKey: ((String) -> Unit)? = null,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
        rows.forEachIndexed { r, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                row.forEachIndexed { c, ch ->
                    FireKey(ch.toString(), pal, focused == (r to c), keyModifier(r, c), size = key, animate = animate, onTap = onKey?.let { { it(ch.toString()) } })
                }
            }
        }
        val width = key * 10 + gap * 9
        val r = rows.size
        val wide = listOf("Shift" to 1.4f, "Space" to 3f, "Delete" to 1.4f, "Clear" to 1.2f)
        val total = wide.sumOf { it.second.toDouble() }.toFloat()
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            wide.forEachIndexed { c, (label, w) ->
                FireKey(label, pal, focused == (r to c), keyModifier(r, c), size = key, width = (width - gap * 3) * (w / total), lit = label == "Shift" && shift, animate = animate, onTap = onKey?.let { { it(label) } })
            }
        }
    }
}

/**
 * The search screen of Hearth, Cauldron and Wildfire: the field in the header's place, the keys at the left and the
 * results beside them ([results], usually FireRows in a list), the bar at the bottom. [upright] puts the results under
 * the keys. With no controller on a narrow screen the app shows the phone's keyboard instead and passes [keys] false.
 */
@Composable
fun FireSearchScreen(
    app: FireApp,
    query: String,
    hint: String,
    count: String,
    pal: FirePal,
    modifier: Modifier = Modifier,
    keys: Boolean = true,
    upright: Boolean = false,
    headerRight: @Composable () -> Unit = {},
    keyGrid: @Composable () -> Unit,
    hints: List<FireHint> = listOf(FireHint("A", "Type"), FireHint("X", "Delete"), FireHint("Y", "Space"), FireHint("R1", "Results"), FireHint("B", "Back")),
    results: @Composable () -> Unit,
) {
    Column(modifier.fillMaxSize()) {
        FireHeader(right = { headerRight() }) {
            FireMark(app, pal, 30.dp, label = null)
            FireField(query, hint, pal, focused = false, modifier = Modifier.weight(1f, fill = false).width(640.dp), height = 42.dp)
        }
        val body: @Composable (Modifier) -> Unit = { m ->
            Column(m.fireGlass(pal, RoundedCornerShape(FireSpec.TILE_RADIUS)).padding(10.dp)) {
                BasicText(count.uppercase(), Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = fireCaps(pal.sub))
                results()
            }
        }
        if (upright || !keys) {
            Column(Modifier.weight(1f).padding(horizontal = 28.dp, vertical = FireSpec.EDGE), verticalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
                if (keys) keyGrid()
                body(Modifier.weight(1f).fillMaxWidth())
            }
        } else {
            Row(Modifier.weight(1f).padding(horizontal = 28.dp, vertical = FireSpec.EDGE), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                keyGrid()
                body(Modifier.weight(1f).fillMaxSize())
            }
        }
        FireBottomBar(pal, hints)
    }
}
