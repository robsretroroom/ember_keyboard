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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Firelight kit, part 16 of 16: tours. Same file in all four apps, see FireSpec.kt.
// A tour dims the screen except a hole FireSpec.EDGE larger than the item it explains; the item shows its own normal
// focus glow inside the hole, with no extra ring. Beside it, a solid card. Start skips the tour at any time and every
// card shows "Skip tour" in the hints. Which items a tour shows, and its focus, stay each app's own.

object FireTourSpec {
    val CARD_WIDTH = 420.dp
    /** How much larger the hole is than the item, on each side: room for the item's own glow. */
    val HOLE = FireSpec.EDGE
}

/** The dimmed layer of a tour, with a hole around [target] (in this layer's own coordinates, in pixels). */
@Composable
fun FireTourVeil(pal: FirePal, target: Rect?, corner: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
        drawRect(pal.scrim)
        if (target != null) {
            val m = FireTourSpec.HOLE.toPx()
            val r = corner.toPx() + m
            drawRoundRect(
                Color.Black,
                topLeft = Offset(target.left - m, target.top - m),
                size = Size(target.width + 2 * m, target.height + 2 * m),
                cornerRadius = CornerRadius(r),
                blendMode = BlendMode.Clear,
            )
        }
    }
}

/** The card of one tour step: embers for the steps, a serif title, the text, and the buttons (Back, Next). */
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
            .fireSolid(pal, RoundedCornerShape(FireSpec.CARD_RADIUS))
            .padding(24.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(count) { i -> FireEmberDot(i <= step, pal, strong = i == step) }
        }
        Spacer(Modifier.height(14.dp))
        BasicText(title, style = fireTitle(FireType.CARD_TITLE, pal.text))
        Spacer(Modifier.height(8.dp))
        BasicText(text, style = fireText(FireType.BODY, pal.sub))
        Row(
            Modifier.fillMaxWidth().padding(top = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
            content = buttons,
        )
    }
}
