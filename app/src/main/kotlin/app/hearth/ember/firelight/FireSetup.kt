package app.hearth.ember.firelight

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Firelight kit, part 14 of 26: the frame of every setup. Same file in all five apps, see FireSpec.kt.
// On the left a glass panel with the app's logo, whose flame grows with each step, and the steps as embers (done lit,
// the current one lit strongly, the rest coals); on the right "STEP n OF m", the title, a sentence, the step itself
// (often FireOptionCards, two per row), then Back and Next under it. Every step's button says "Next"; a step that can
// be skipped says "Skip" until all its tasks are done (fireSetupNext); only the last one has its own words. Tasks inside
// a step (FireOptionCard with task) are coals until done, then lit embers; the next one has brighter text, never a ring. B goes back; focus starts on the first option, or on Next. The frame only draws: the steps,
// what they do and their focus stay each app's own. Hints as Hearth's: A Select, and B Back from the second step on.

object FireSetupSpec {
    // Hearth's own setup: a 236 wide panel, a 124 logo, the title 28 and the text 16, the words in the middle
    val PANEL_WIDTH = 236.dp
    val LOGO = 124.dp
    /** The logo on a narrow screen, above the first step's title. */
    val LOGO_COMPACT = 64.dp
    /** The flame at the first step; it grows to full size at the last. */
    const val FLAME_START = 0.32f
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
    text: String? = null,
    /** A narrow screen (a phone held upright, 4:3), as Hearth's compactScreen: no panel at the left, less room beside the
     *  words, and the logo small ([FireSetupSpec.LOGO_COMPACT]) above the title of the first step only. */
    compact: Boolean = false,
    /** The flame size; the app may animate it between steps (with animations on). */
    flame: Float = fireSetupFlame(step, steps.size),
    /** As Hearth's own setup: A Select, and B Back from the second step on. */
    hints: List<FireHint> = if (step > 0) listOf(FireHint("A", "Select"), FireHint("B", "Back")) else listOf(FireHint("A", "Select")),
    /** The logo of an app the kit doesn't know (Skewer's own), grown by the flame size it is given. It fills the box it
     *  is drawn in: [FireSetupSpec.LOGO] in the panel, [FireSetupSpec.LOGO_COMPACT] on a narrow screen. Null draws
     *  [app]'s from the kit. */
    mark: (@Composable (flame: Float) -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
    buttons: @Composable RowScope.() -> Unit,
) {
    Column(modifier.fillMaxSize()) {
        Row(Modifier.weight(1f)) {
            if (!compact) Column(
                Modifier
                    .padding(start = FireSpec.EDGE, top = FireSpec.EDGE, bottom = FireSpec.EDGE)
                    .width(FireSetupSpec.PANEL_WIDTH)
                    .fillMaxHeight()
                    .fireGlass(pal, RoundedCornerShape(24.dp)),
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (mark != null) Box(Modifier.size(FireSetupSpec.LOGO), contentAlignment = Alignment.Center) { mark(flame) }
                else FireMark(app, pal, FireSetupSpec.LOGO, flame = flame)
                Column {
                    steps.forEachIndexed { i, s ->
                        Row(Modifier.height(22.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.width(10.dp), contentAlignment = Alignment.Center) {
                                FireEmberDot(i <= step, pal, size = if (i == step) 10.dp else 8.dp, strong = i == step)
                            }
                            BasicText(
                                s,
                                style = fireText(14f.spx(), when { i == step -> pal.text; i < step -> pal.sub; else -> pal.sub.copy(alpha = 0.55f) }, if (i == step) FontWeight.Bold else FontWeight.Medium),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            Column(
                Modifier.weight(1f).fillMaxHeight().widthIn(max = 760.dp).padding(horizontal = if (compact) 24.dp else 40.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            ) {
                BasicText("STEP ${step + 1} OF ${steps.size}", style = fireCaps(pal.accent))
                // without the panel: the logo small, above the title of the first step only (Hearth's own setup)
                if (compact && step == 0) {
                    if (mark != null) Box(Modifier.size(FireSetupSpec.LOGO_COMPACT), contentAlignment = Alignment.Center) { mark(flame) }
                    else FireMark(app, pal, FireSetupSpec.LOGO_COMPACT, flame = flame)
                }
                BasicText(title, style = fireTitle(28.sp, pal.text), maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (text != null) BasicText(text, Modifier.padding(top = 2.dp, bottom = 10.dp), style = fireText(16.sp, pal.sub, FontWeight.Normal).copy(lineHeight = 24.sp))
                content()
                Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, content = buttons)
            }
        }
        FireBottomBar(pal, hints)
    }
}

/** The words of a step's forward button: "Skip" while a step that can be skipped still has tasks to do, else "Next". */
fun fireSetupNext(skippable: Boolean, allDone: Boolean): String = if (skippable && !allDone) "Skip" else "Next"

/** A task inside a setup step, for [FireOptionCard]'s task: done (a lit ember) or not (a coal); [next] is the one to do now. */
data class FireSetupTask(val done: Boolean, val next: Boolean = false)

/**
 * A choice of a setup step: a title and a line under it. Grow focus. Two per row, FireSpec.GAP apart.
 * With [task] it is a task of the step: a coal before the title until it is done, then a lit ember. The next task has
 * brighter text than the others, never a ring: only the focus has a ring. [quiet] draws an alternative beside the tasks
 * ("Use root instead") as dim as a task that isn't next, without an ember.
 */
@Composable
fun FireOptionCard(title: String, sub: String, pal: FirePal, focused: Boolean, modifier: Modifier = Modifier, animate: Boolean = true, task: FireSetupTask? = null, quiet: Boolean = false, onTap: (() -> Unit)? = null) {
    // quiet: an alternative beside the tasks ("Use root instead"), no ember, as dim as a task that isn't next
    val dim = quiet || (task != null && !task.next)
    val shape = RoundedCornerShape(FireSpec.CARD_RADIUS)
    Column(
        modifier
            .fireFocus(focused, FireFocusKind.Grow, FireSpec.CARD_RADIUS, pal, animate)
            .clip(shape)
            .fireFocusFill(focused, pal, shape, animate, Modifier.fireGlass(pal, shape))
            .fireTap(title, onTap)
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (task != null) FireEmberDot(task.done, pal)
            BasicText(title, style = fireText(17f.spx(), fireInk(focused, pal.onFocus, if (dim) pal.sub else pal.text, animate), FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        BasicText(sub, style = fireText(FireType.SMALL, fireInk(focused, pal.onFocusSub, if (dim) pal.sub.copy(alpha = 0.75f) else pal.sub, animate)), maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
