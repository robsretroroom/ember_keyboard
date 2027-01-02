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
 * The frame of a part of the setup that was opened from the settings: the serif title, a sentence, the step and its buttons under it, as large as a
 * handheld's own screen has room for. The settings' header stands above it. The frame only draws: focus, keys and what the buttons do stay Ember's.
 */
@Composable
fun EmberSetupFrame(
    pal: FirePal,
    title: String,
    modifier: Modifier = Modifier,
    text: String? = null,
    /** What stands beside the words on a wide screen (the handheld drawing), or above them on an upright one. */
    picture: (@Composable (Modifier) -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit = {},
    buttons: @Composable RowScope.() -> Unit = {},
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val scroll = rememberScrollState()
        val roomy = maxHeight >= 600.dp
        val words: @Composable ColumnScope.() -> Unit = {
            BasicText(title, style = fireTitle(FireType.SETUP_TITLE, pal.text), maxLines = 3, overflow = TextOverflow.Ellipsis)
            if (text != null) BasicText(text, style = fireText(FireType.BODY, pal.sub, FontWeight.Normal).copy(lineHeight = 22.sp))
        }
        if (maxWidth >= 600.dp) Column(
            Modifier.fillMaxSize().fireListFade(scroll).verticalScroll(scroll).padding(start = 28.dp, end = if (roomy) 56.dp else 28.dp, top = 12.dp, bottom = 16.dp),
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
                Buttons(buttons)
            }
        } else Column(Modifier.fillMaxSize().fireListFade(scroll).verticalScroll(scroll).padding(horizontal = 16.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            picture?.invoke(Modifier.fillMaxWidth())
            words()
            content()
            Buttons(buttons)
        }
    }
}

@Composable
private fun Buttons(buttons: @Composable RowScope.() -> Unit) {
    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, content = buttons)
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
                    style = fireText(FireType.SETUP_STEP, when { i == step -> pal.text; i < step -> pal.sub; else -> pal.sub.copy(alpha = 0.55f) }, if (i == step) FontWeight.Bold else FontWeight.Medium),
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
 * [below]: [text] stands under the row and has the whole width of the card. [stacked]: on a narrow screen three buttons have a line of their
 * own at the end, so the title is never cut.
 */
@Composable
fun EmberTourStrip(title: String, step: Int, count: Int, pal: FirePal, modifier: Modifier = Modifier, text: String? = null, below: Boolean = false, stacked: Boolean = false, /** The smallest screens: the title in the size of a narrow card. */ small: Boolean = false, buttons: @Composable RowScope.() -> Unit) {
    val words: @Composable (String) -> Unit = { BasicText(it, style = fireText(FireType.BODY, pal.sub, FontWeight.Normal).copy(lineHeight = 21.sp)) }
    Column(modifier.fillMaxWidth().fireSolidCard(pal).padding(horizontal = 22.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BasicText("${step + 1} OF $count", style = fireCaps(pal.accentText))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { repeat(count) { i -> FireEmberDot(i <= step, pal, size = 6.dp) } }
                }
                BasicText(title, style = fireTitle(if (small) FireType.CARD_TITLE_NARROW else FireType.CARD_TITLE, pal.text), maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (text != null && !below && !stacked) words(text)
            }
            if (!stacked) Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, content = buttons)
        }
        if (text != null && (below || stacked)) words(text)
        if (stacked) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, content = buttons)
    }
}

private fun Modifier.fireSolidCard(pal: FirePal): Modifier = fireSolid(pal, RoundedCornerShape(FireSpec.TILE_RADIUS))
