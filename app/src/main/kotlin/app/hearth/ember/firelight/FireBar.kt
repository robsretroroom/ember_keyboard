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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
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
 * Whether bottom bars draw their band. True unless an app sets it: Hearth (everywhere) and Cauldron (outside a running
 * game) provide false at their root, so the buttons and hints stand on the background. Over a game, a web page or
 * another app the band stays, because the hints have to be readable there.
 */
val LocalFireBand = staticCompositionLocalOf { true }

/**
 * The soft end of a scrolling list above a bar without a band, in place of a hard cut: the lowest FireSpec.EDGE fades
 * out. Leave FireSpec.EDGE of space after the last item, so an item at rest is never dimmed. Panels with their own edge
 * do not need it.
 */
fun Modifier.fireBarFade(): Modifier = this.drawWithContent {
    val h = FireSpec.EDGE.toPx()
    val canvas = drawContext.canvas
    // a layer of its own for the list, so the fade only takes away from the list and never from the background behind it
    canvas.saveLayer(Rect(0f, 0f, size.width, size.height), Paint())
    drawContent()
    drawRect(
        Brush.verticalGradient(0f to Color.Black, 1f to Color.Transparent, startY = size.height - h, endY = size.height),
        topLeft = Offset(0f, size.height - h),
        size = Size(size.width, h),
        blendMode = BlendMode.DstIn,
    )
    canvas.restore()
}

/**
 * For a list that scrolls up and down inside a panel: [fireSideFade] turned on its side. [above] and [below] say how many
 * pixels of the list lie beyond the top and the bottom edge; an edge fades out over [reach] as soon as there is more
 * there, fully once there is at least [reach] more.
 */
fun Modifier.fireEdgeFade(above: () -> Int, below: () -> Int, reach: Dp = 24.dp): Modifier = this.drawWithContent {
    val h = reach.toPx()
    val a = (above() / h).coerceIn(0f, 1f)
    val b = (below() / h).coerceIn(0f, 1f)
    if (a <= 0f && b <= 0f) { drawContent(); return@drawWithContent }
    val canvas = drawContext.canvas
    canvas.saveLayer(Rect(0f, 0f, size.width, size.height), Paint())
    drawContent()
    if (a > 0f) drawRect(
        Brush.verticalGradient(0f to Color.Black.copy(alpha = 1f - a), 1f to Color.Black, startY = 0f, endY = h),
        size = Size(size.width, h), blendMode = BlendMode.DstIn,
    )
    if (b > 0f) drawRect(
        Brush.verticalGradient(0f to Color.Black, 1f to Color.Black.copy(alpha = 1f - b), startY = size.height - h, endY = size.height),
        topLeft = Offset(0f, size.height - h), size = Size(size.width, h), blendMode = BlendMode.DstIn,
    )
    canvas.restore()
}

/**
 * For a row that scrolls sideways inside a fixed width, such as a tab bar: its content fades out over [reach] at each end
 * that continues. [start] and [end] run from 0 (nothing more there) to 1. Put it after the row's own background and
 * outline, so only the content fades.
 */
fun Modifier.fireSideFade(start: () -> Float, end: () -> Float, reach: Dp = 34.dp): Modifier = this.drawWithContent {
    val a = start()
    val b = end()
    if (a <= 0f && b <= 0f) { drawContent(); return@drawWithContent }
    val w = reach.toPx()
    val canvas = drawContext.canvas
    canvas.saveLayer(Rect(0f, 0f, size.width, size.height), Paint())
    drawContent()
    if (a > 0f) drawRect(
        Brush.horizontalGradient(0f to Color.Black.copy(alpha = 1f - a), 1f to Color.Black, startX = 0f, endX = w),
        size = Size(w, size.height), blendMode = BlendMode.DstIn,
    )
    if (b > 0f) drawRect(
        Brush.horizontalGradient(0f to Color.Black, 1f to Color.Black.copy(alpha = 1f - b), startX = size.width - w, endX = size.width),
        topLeft = Offset(size.width - w, 0f), size = Size(w, size.height), blendMode = BlendMode.DstIn,
    )
    canvas.restore()
}

/**
 * The bar at the bottom of every screen, FireSpec.BAR high: [left] for touch buttons (Apps, the view button, Search
 * settings), then the hints on the right (each drawn by [item]). With [band] it sits on a warm band with a thin warm line and a soft glow
 * above it; without, straight on the background (see [LocalFireBand] and [fireBarFade]).
 */
@Composable
fun FireBottomBar(
    pal: FirePal,
    hints: List<FireHint>,
    modifier: Modifier = Modifier,
    /** 28 from the sides; 16 on compact screens. */
    side: androidx.compose.ui.unit.Dp = 28.dp,
    band: Boolean = LocalFireBand.current,
    /**
     * How one hint is drawn: [FireHintItem] unless the app draws its own, the way Hearth does with [FireHintRow], for
     * example to give each hint its tour target or make its word tappable. The bar still places and drops the hints.
     */
    item: @Composable (FireHint) -> Unit = { FireHintItem(it, pal) },
    left: @Composable RowScope.() -> Unit = {},
) {
    val fill = pal.tint(when (pal.mode) {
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
                if (!band) return@drawBehind
                if (pal.mode != FireMode.Amoled) {
                    val h = 18.dp.toPx()
                    drawRect(
                        Brush.verticalGradient(0f to Color.Transparent, 1f to pal.tint(Color(0xFFFF7832)).copy(alpha = if (pal.isDark) 0.10f else 0.06f), startY = -h, endY = 0f),
                        topLeft = Offset(0f, -h),
                        size = Size(size.width, h),
                    )
                }
                drawRect(fill)
                drawRect(edge, size = Size(size.width, 1.dp.toPx()))
            }
            .padding(horizontal = side),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        left()
        Spacer(Modifier.weight(1f).width(20.dp))
        FireHintRow(hints, spacing = 20.dp, item = item)
    }
}
