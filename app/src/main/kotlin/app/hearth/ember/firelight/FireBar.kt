package app.hearth.ember.firelight

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Firelight kit, part 17 of 25: the hint bar at the bottom of every screen and the button badges. Same file in all four
// apps, see FireSpec.kt.

/**
 * A button badge: "A", "Start", "L1". [dim] is the quiet badge beside tabs (L1 and R1 at the ends of a tab row).
 * Tapping it, where the app passes [onTap], sends the same as the button.
 */
@Composable
fun FireHintKey(
    key: String,
    pal: FirePal,
    modifier: Modifier = Modifier,
    dim: Boolean = false,
    onTap: (() -> Unit)? = null,
    /** [FireSpec.HINT_KEY] in hint bars; [FireSpec.HINT_KEY_COMPACT] inside Ember's keyboard. */
    size: Dp = FireSpec.HINT_KEY,
) {
    val bg = if (dim) pal.text.copy(alpha = 0.16f) else pal.hintKey
    val fg = if (dim) pal.text else pal.onHintKey
    val compact = size < FireSpec.HINT_KEY
    Box(
        modifier
            .heightIn(min = size)
            .widthIn(min = size)
            .clip(RoundedCornerShape(50))
            .background(bg)
            .fireTap(key, onTap)
            .padding(horizontal = if (compact) 8.dp else 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(key, style = fireText(if (compact || key.length > 2) FireType.CAPS else FireType.HINT, fg, FontWeight.Bold), maxLines = 1)
    }
}

/** One hint: its badge (or two, for "L1/R1") and its word. TalkBack reads "A, Open". */
@Composable
fun FireHintItem(hint: FireHint, pal: FirePal, modifier: Modifier = Modifier, keySize: Dp = FireSpec.HINT_KEY) {
    Row(
        modifier.clearAndSetSemantics { contentDescription = hint.key.replace("/", " or ") + ", " + hint.label },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            hint.key.split("/").forEach { FireHintKey(it, pal, onTap = hint.onClick, size = keySize) }
        }
        if (hint.label.isNotEmpty()) BasicText(hint.label, style = fireText(FireType.HINT, pal.tint(if (pal.isDark) Color(0xFFFFE7CF) else Color(0xFF4A3426))), maxLines = 1)
    }
}

/** The hints of a bar, measured, dropped by priority when they do not fit. */
@Composable
fun FireHints(hints: List<FireHint>, pal: FirePal, modifier: Modifier = Modifier, keySize: Dp = FireSpec.HINT_KEY) {
    FireHintRow(hints, modifier, spacing = 20.dp) { FireHintItem(it, pal, keySize = keySize) }
}

/**
 * The bar at the bottom of every screen, FireSpec.BAR high: [left] for touch buttons (Apps, the view button, Search
 * settings), then the hints on the right. It sits on a warm band with a thin warm line and a soft glow above it.
 */
@Composable
fun FireBottomBar(
    pal: FirePal,
    hints: List<FireHint>,
    modifier: Modifier = Modifier,
    /** 28 from the sides; 16 on compact screens. */
    side: androidx.compose.ui.unit.Dp = 28.dp,
    left: @Composable RowScope.() -> Unit = {},
) {
    val band = pal.tint(when (pal.mode) {
        FireMode.Dark -> Color(0x8C140804)
        FireMode.Light -> Color(0xBFFFF6EC)
        FireMode.Amoled -> Color.Black
    })
    val edge = pal.tint(when (pal.mode) {
        FireMode.Dark -> Color(0x38FFAA6E)
        FireMode.Light -> Color(0x38C25A28)
        FireMode.Amoled -> Color(0x24FFAA6E)
    })
    Row(
        modifier
            .fillMaxWidth()
            .height(FireSpec.BAR)
            .drawBehind {
                if (pal.mode != FireMode.Amoled) {
                    val h = 18.dp.toPx()
                    drawRect(
                        Brush.verticalGradient(0f to Color.Transparent, 1f to pal.tint(Color(0xFFFF7832)).copy(alpha = if (pal.isDark) 0.10f else 0.06f), startY = -h, endY = 0f),
                        topLeft = Offset(0f, -h),
                        size = Size(size.width, h),
                    )
                }
                drawRect(band)
                drawRect(edge, size = Size(size.width, 1.dp.toPx()))
            }
            .padding(horizontal = side),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        left()
        Spacer(Modifier.weight(1f).width(20.dp))
        FireHints(hints, pal)
    }
}
