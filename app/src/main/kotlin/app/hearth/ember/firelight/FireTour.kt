package app.hearth.ember.firelight

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Firelight kit, part 16 of 26: tours. Same file in all five apps, see FireSpec.kt.
// A tour dims the screen except a hole FireSpec.EDGE larger than the item it explains. Because the real focus sits on the
// card's button meanwhile, the veil draws the focus glow and a thin ring round the item itself, only outside its edge, as
// Hearth's tour does. Beside it, a solid card. Start skips the tour at any time and every
// card shows "Skip tour" in the hints. Which items a tour shows, and its focus, stay each app's own.

object FireTourSpec {
    val CARD_WIDTH = 400.dp
    /** How much larger the hole is than the item, on each side: room for the item's own glow. */
    val HOLE = FireSpec.EDGE
}

/**
 * The dimmed layer of a tour, with a hole around [target] (in this layer's own coordinates, in pixels). [target] is the
 * bounds of the whole element the step names (the outermost focusable item), never a part inside it; [corner] its corners.
 */
@Composable
fun FireTourVeil(pal: FirePal, target: Rect?, corner: Dp, modifier: Modifier = Modifier) {
    val m = with(androidx.compose.ui.platform.LocalDensity.current) { FireTourSpec.HOLE.toPx() }
    val c = with(androidx.compose.ui.platform.LocalDensity.current) { corner.toPx() }
    if (target == null) FireTourVeil(pal, emptyList(), emptyList(), emptyList(), modifier)
    else FireTourVeil(pal, listOf(target), listOf(Rect(target.left - m, target.top - m, target.right + m, target.bottom + m)), listOf(c), modifier)
}

/**
 * Hearth's tour veil: a hole around each of [holes], and round each of [items] the focus glow and a thin ring, only outside
 * the item so it doesn't tint what is explained. [radii] are the items' own corners, in pixels.
 */
@Composable
fun FireTourVeil(pal: FirePal, items: List<Rect>, holes: List<Rect>, radii: List<Float>, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize()) {
        val veil = androidx.compose.ui.graphics.Path().apply {
            fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
            addRect(Rect(0f, 0f, size.width, size.height))
            holes.forEachIndexed { i, h -> addRoundRect(androidx.compose.ui.geometry.RoundRect(h, CornerRadius(radii[i] + (items[i].left - h.left).coerceAtLeast(0f)))) }
        }
        drawPath(veil, pal.scrim)
        items.forEachIndexed { i, r ->
            val edge = androidx.compose.ui.graphics.Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(r, CornerRadius(radii[i]))) }
            clipPath(edge, androidx.compose.ui.graphics.ClipOp.Difference) {
                val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = pal.glow.toArgb()
                    maskFilter = android.graphics.BlurMaskFilter(FireSpec.GLOW.toPx(), android.graphics.BlurMaskFilter.Blur.NORMAL)
                }
                drawIntoCanvas { it.nativeCanvas.drawRoundRect(r.left, r.top, r.right, r.bottom, radii[i], radii[i], paint) }
            }
            drawRoundRect(pal.ring, r.topLeft, r.size, CornerRadius(radii[i]), style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
        }
    }
}

/**
 * The card of one tour step: "2 OF 6" and the steps as embers, a serif title, the text, and the buttons (Skip tour, then
 * Next). 400 wide, solid. Start skips the tour at any time.
 */
@Composable
fun FireTourCard(
    title: String,
    text: String,
    step: Int,
    count: Int,
    pal: FirePal,
    modifier: Modifier = Modifier,
    buttons: @Composable RowScope.() -> Unit,
) {
    Column(
        modifier
            .widthIn(max = FireTourSpec.CARD_WIDTH)
            .fireSolid(pal, RoundedCornerShape(FireSpec.TILE_RADIUS))
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BasicText("${step + 1} OF $count", Modifier.weight(1f), style = fireCaps(pal.accent))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { repeat(count) { i -> FireEmberDot(i <= step, pal, size = 6.dp) } }
        }
        BasicText(title, style = fireTitle(26f.spx(), pal.text))
        BasicText(text, style = fireText(FireType.BODY, pal.sub, androidx.compose.ui.text.font.FontWeight.Normal).copy(lineHeight = 23.sp))
        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, content = buttons)
    }
}
