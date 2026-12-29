package app.hearth.ember.firelight.ember

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hearth.ember.firelight.FireApp
import app.hearth.ember.firelight.FireEmberDot
import app.hearth.ember.firelight.FireHint
import app.hearth.ember.firelight.FireHints
import app.hearth.ember.firelight.LocalFireBand
import app.hearth.ember.firelight.fireBarBand
import app.hearth.ember.firelight.fireListFade
import app.hearth.ember.firelight.FireMark
import app.hearth.ember.firelight.FirePal
import app.hearth.ember.firelight.FireSetupSpec
import app.hearth.ember.firelight.FireSpec
import app.hearth.ember.firelight.FireType
import app.hearth.ember.firelight.FireSetupLogo
import app.hearth.ember.firelight.fireCaps
import app.hearth.ember.firelight.fireGlass
import app.hearth.ember.firelight.fireSolid
import app.hearth.ember.firelight.fireText
import app.hearth.ember.firelight.fireTitle

/**
 * Ember's setup frame, built from the kit's parts as Hearth's is (FireSetupFrame's layout, sized to a handheld's own
 * screen, where the board's 1280 by 720 measures don't fit): a glass panel at the left with the logo and the steps as
 * embers (lit up to the current one), then "STEP n OF m", the serif title, a sentence, the step, and its buttons. On an
 * upright screen the panel becomes a row of embers above. With [steps] empty (a part opened from the settings) the
 * embers and the step line are left out. The frame only draws: focus, keys and what the buttons do stay Ember's.
 */
@Composable
fun EmberSetupFrame(
    pal: FirePal,
    steps: List<String>,
    step: Int,
    title: String,
    modifier: Modifier = Modifier,
    text: String? = null,
    /** What stands beside the words on a wide screen (the handheld drawing), or above them on an upright one. */
    picture: (@Composable (Modifier) -> Unit)? = null,
    /** False for a part opened from the settings: no panel at the left (it would hold nothing but the logo). */
    panel: Boolean = true,
    /** The buttons beside the title instead of under the step, so they stay in view while the keyboard is open (Try it). */
    buttonsBeside: Boolean = false,
    content: @Composable ColumnScope.() -> Unit = {},
    buttons: @Composable RowScope.() -> Unit = {},
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val scroll = rememberScrollState()
        val side = rememberScrollState()
        val wide = maxWidth >= 600.dp
        val roomy = maxHeight >= 600.dp
        // Hearth's own size: 236 wide, the logo 124
        val panelWidth: Dp = minOf(236.dp, maxWidth * 0.3f)
        val words: @Composable ColumnScope.() -> Unit = {
            if (steps.isNotEmpty()) BasicText("STEP ${step + 1} OF ${steps.size}", style = fireCaps(pal.accent))
            if (buttonsBeside) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BasicText(title, Modifier.weight(1f), style = fireTitle(28.sp, pal.text), maxLines = 2, overflow = TextOverflow.Ellipsis)
                buttons()
            } else BasicText(title, style = fireTitle(if (roomy) 34.sp else 28.sp, pal.text), maxLines = 3, overflow = TextOverflow.Ellipsis)
            if (text != null) BasicText(text, style = fireText(FireType.BODY, pal.sub, FontWeight.Normal).copy(lineHeight = 22.sp))
        }
        if (wide) Row(Modifier.fillMaxSize()) {
            if (panel) Column(
                Modifier.padding(start = FireSpec.EDGE, top = FireSpec.EDGE, bottom = FireSpec.EDGE).width(panelWidth).fillMaxHeight()
                    .fireGlass(pal, RoundedCornerShape(24.dp)).fireListFade(side).verticalScroll(side).padding(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                FireMark(FireApp.Ember, pal, 124.dp)
                if (steps.isNotEmpty()) StepList(steps, step, pal)
            }
            Column(
                Modifier.weight(1f).fillMaxHeight().fireListFade(scroll).verticalScroll(scroll)
                    .padding(start = if (!panel) 28.dp else if (roomy) 56.dp else 32.dp, end = if (roomy) 56.dp else 28.dp, top = if (!panel) 12.dp else if (roomy) 56.dp else 22.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (picture != null) Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
                    picture(Modifier.weight(0.5f))
                    Column(Modifier.weight(0.5f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        words()
                        content()
                        Buttons(buttons)
                    }
                } else {
                    words()
                    Column(Modifier.widthIn(max = 640.dp).padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
                    if (!buttonsBeside) Buttons(buttons)
                }
            }
        } else Column(Modifier.fillMaxSize().fireListFade(scroll).verticalScroll(scroll).padding(horizontal = 16.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (panel) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FireMark(FireApp.Ember, pal, 40.dp, label = null)
                if (steps.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    steps.indices.forEach { i -> FireEmberDot(i <= step, pal, size = if (i == step) 10.dp else 8.dp, strong = i == step) }
                }
            }
            picture?.invoke(Modifier.fillMaxWidth())
            words()
            content()
            if (!buttonsBeside) Buttons(buttons)
        }
    }
}

@Composable
private fun Buttons(buttons: @Composable RowScope.() -> Unit) {
    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, content = buttons)
}

/**
 * The last line of Try it held sideways, as the kit's setup frame has it in every other step: the [buttons], starting under the words, and
 * the hints at the right, which give way when both don't fit. The kit keeps its own (FireSetupBar) to itself.
 */
@Composable
fun EmberSetupBar(pal: FirePal, hints: List<FireHint>, buttons: @Composable RowScope.() -> Unit) {
    androidx.compose.ui.layout.Layout(
        contents = listOf<@Composable () -> Unit>(
            { Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, content = buttons) },
            { FireHints(hints, pal) },
        ),
        modifier = Modifier.fillMaxWidth().height(FireSpec.BAR).fireBarBand(pal, LocalFireBand.current),
    ) { (left, right), c ->
        val edge = 28.dp.roundToPx()
        val b = left.map { it.measure(androidx.compose.ui.unit.Constraints(maxWidth = (c.maxWidth - 2 * edge).coerceAtLeast(0), maxHeight = c.maxHeight)) }
        val width = b.maxOfOrNull { it.width } ?: 0
        val x = minOf((FireSpec.EDGE + FireSetupSpec.PANEL_WIDTH + FireSetupSpec.WORDS).roundToPx(), c.maxWidth - edge - width)
        val h = right.map { it.measure(androidx.compose.ui.unit.Constraints(maxHeight = c.maxHeight)) }
        val fits = x + width + 20.dp.roundToPx() + (h.maxOfOrNull { it.width } ?: 0) + edge <= c.maxWidth
        layout(c.maxWidth, c.maxHeight) {
            b.forEach { it.place(x, (c.maxHeight - it.height) / 2) }
            if (fits) h.forEach { it.place(c.maxWidth - edge - it.width, (c.maxHeight - it.height) / 2) }
        }
    }
}

/**
 * The setup's panel as the kit's [app.hearth.ember.firelight.FireSetupFrame] draws it (236 wide, the logo 124, which
 * grows with the steps, the steps as embers), for Try it, whose field must keep its place (and so its focus) while the keyboard opens
 * and the panel steps aside.
 */
@Composable
fun EmberSetupPanel(pal: FirePal, steps: List<String>, step: Int, modifier: Modifier = Modifier) {
    Column(
        modifier.padding(start = FireSpec.EDGE, top = FireSpec.EDGE, bottom = FireSpec.EDGE).width(FireSetupSpec.PANEL_WIDTH).fillMaxHeight()
            .fireGlass(pal, RoundedCornerShape(24.dp)),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FireSetupLogo(FireApp.Ember, pal, step, steps.size, animate = LocalAnim.current)
        StepList(steps, step, pal, 22.dp)
    }
}

/** The steps as embers: done and current lit, the current one strong and bold; those to come are coals. */
@Composable
private fun StepList(steps: List<String>, step: Int, pal: FirePal, rowHeight: Dp = 24.dp) {
    Column {
        steps.forEachIndexed { i, s ->
            Row(Modifier.height(rowHeight), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(10.dp), contentAlignment = Alignment.Center) { FireEmberDot(i <= step, pal, size = if (i == step) 10.dp else 8.dp, strong = i == step) }
                BasicText(
                    s,
                    style = fireText(14.sp, when { i == step -> pal.text; i < step -> pal.sub; else -> pal.sub.copy(alpha = 0.55f) }, if (i == step) FontWeight.Bold else FontWeight.Medium),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * The card of a tour step laid out in one row, for Ember's first two tour pages, where the handheld drawing needs the
 * whole width below it: "1 OF 3" with the steps as embers and the serif title at the left, the buttons at the right.
 * The same parts as [app.hearth.ember.firelight.FireTourCard] (solid, caps, embers, title), only in a row.
 */
@Composable
fun EmberTourStrip(title: String, step: Int, count: Int, pal: FirePal, modifier: Modifier = Modifier, text: String? = null, buttons: @Composable RowScope.() -> Unit) {
    Row(
        modifier.fillMaxWidth().fireSolidCard(pal).padding(horizontal = 22.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BasicText("${step + 1} OF $count", style = fireCaps(pal.accent))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { repeat(count) { i -> FireEmberDot(i <= step, pal, size = 6.dp) } }
            }
            BasicText(title, style = fireTitle(24.sp, pal.text), maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (text != null) BasicText(text, style = fireText(FireType.BODY, pal.sub, FontWeight.Normal).copy(lineHeight = 21.sp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, content = buttons)
    }
}

private fun Modifier.fireSolidCard(pal: FirePal): Modifier = fireSolid(pal, RoundedCornerShape(FireSpec.TILE_RADIUS))
