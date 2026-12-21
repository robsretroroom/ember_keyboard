package app.hearth.ember.firelight

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

// Firelight kit, part 14 of 16: the frame of every setup. Same file in all four apps, see FireSpec.kt.
// On the left a glass panel with the app's logo, whose flame grows with each step, and the steps as embers; on the
// right "STEP n OF m", the title, the step itself, then Back and Next at the bottom right. Every step's button says
// "Next"; only the last one has its own words. B goes back; focus starts on Next. The frame only draws: the steps,
// what they do and their focus stay each app's own.

object FireSetupSpec {
    val PANEL_WIDTH = 340.dp
    val LOGO = 120.dp
    /** The flame at the first step; it grows to full size at the last. */
    const val FLAME_START = 0.45f
}

/** How big the flame is at [step] (0 = the first) of [count]. */
fun fireSetupFlame(step: Int, count: Int): Float =
    if (count <= 1) 1f else FireSetupSpec.FLAME_START + (1f - FireSetupSpec.FLAME_START) * step.coerceIn(0, count - 1) / (count - 1)

@Composable
fun FireSetupFrame(
    app: FireApp,
    pal: FirePal,
    steps: List<String>,
    step: Int,
    title: String,
    modifier: Modifier = Modifier,
    /** The flame size; the app may animate it between steps (with animations on). */
    flame: Float = fireSetupFlame(step, steps.size),
    content: @Composable ColumnScope.() -> Unit,
    buttons: @Composable RowScope.() -> Unit,
) {
    Row(modifier.fillMaxSize().padding(FireSpec.EDGE), horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
        Column(
            Modifier
                .width(FireSetupSpec.PANEL_WIDTH)
                .fillMaxHeight()
                .fireGlass(pal, RoundedCornerShape(FireSpec.TILE_RADIUS))
                .padding(28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            FireMark(app, pal, FireSetupSpec.LOGO, flame = flame)
            Spacer(Modifier.height(10.dp))
            steps.forEachIndexed { i, s ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    FireEmberDot(i <= step, pal, strong = i == step)
                    BasicText(
                        s,
                        style = fireText(FireType.BODY, if (i <= step) pal.text else pal.sub, if (i == step) FontWeight.SemiBold else FontWeight.Medium),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight().padding(vertical = 16.dp, horizontal = 12.dp)) {
            BasicText("STEP ${step + 1} OF ${steps.size}", style = fireCaps(pal.accent))
            Spacer(Modifier.height(10.dp))
            BasicText(title, style = fireTitle(FireType.SCREEN_TITLE, pal.text), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(16.dp))
            Column(Modifier.weight(1f).fillMaxWidth(), content = content)
            Row(
                Modifier.fillMaxWidth().padding(top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
                content = buttons,
            )
        }
    }
}
