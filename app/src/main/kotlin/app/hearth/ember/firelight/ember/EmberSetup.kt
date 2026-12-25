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
import app.hearth.ember.firelight.FireMark
import app.hearth.ember.firelight.FirePal
import app.hearth.ember.firelight.FireSetupSpec
import app.hearth.ember.firelight.FireSpec
import app.hearth.ember.firelight.FireType
import app.hearth.ember.firelight.fireCaps
import app.hearth.ember.firelight.fireGlass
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
    content: @Composable ColumnScope.() -> Unit = {},
    buttons: @Composable RowScope.() -> Unit = {},
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val wide = maxWidth >= 600.dp
        val roomy = maxHeight >= 600.dp
        val words: @Composable ColumnScope.() -> Unit = {
            if (steps.isNotEmpty()) BasicText("STEP ${step + 1} OF ${steps.size}", style = fireCaps(pal.accent))
            BasicText(title, style = fireTitle(if (roomy) 34.sp else 28.sp, pal.text), maxLines = 3, overflow = TextOverflow.Ellipsis)
            if (text != null) BasicText(text, style = fireText(FireType.BODY, pal.sub, FontWeight.Normal).copy(lineHeight = 22.sp))
        }
        if (wide) Row(Modifier.fillMaxSize()) {
            val panel: Dp = minOf(FireSetupSpec.PANEL_WIDTH, maxWidth * 0.3f)
            Column(
                Modifier.padding(start = FireSpec.EDGE, top = FireSpec.EDGE, bottom = FireSpec.EDGE).width(panel).fillMaxHeight()
                    .fireGlass(pal, RoundedCornerShape(24.dp)).verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                FireMark(FireApp.Ember, pal, if (roomy) FireSetupSpec.LOGO else 84.dp)
                if (steps.isNotEmpty()) StepList(steps, step, pal)
            }
            Column(
                Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())
                    .padding(start = if (roomy) 56.dp else 32.dp, end = if (roomy) 56.dp else 28.dp, top = if (roomy) 56.dp else 22.dp, bottom = 16.dp),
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
            }
        } else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FireMark(FireApp.Ember, pal, 40.dp, label = null)
                if (steps.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    steps.indices.forEach { i -> FireEmberDot(i <= step, pal, size = if (i == step) 10.dp else 8.dp, strong = i == step) }
                }
            }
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

/** The steps as embers: done and current lit, the current one strong and bold; those to come are coals. */
@Composable
private fun StepList(steps: List<String>, step: Int, pal: FirePal) {
    Column {
        steps.forEachIndexed { i, s ->
            Row(Modifier.height(24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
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
