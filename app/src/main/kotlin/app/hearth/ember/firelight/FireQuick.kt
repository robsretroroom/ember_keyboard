package app.hearth.ember.firelight

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Firelight kit, part 21 of 25: the quick menus (Hearth's, Wildfire's) and the switches and sliders of settings.
// Same file in all four apps, see FireSpec.kt.

object FireQuickSpec {
    val PANEL_WIDTH = 440.dp
}

/**
 * The quick menu: a panel at the right edge, the full height. Over the app's own screens it is dark glass; [overContent]
 * true (over a game or a web page) makes it solid. [title] in the serif, [status] at the right of the title.
 */
@Composable
fun FireQuickPanel(
    title: String,
    pal: FirePal,
    modifier: Modifier = Modifier,
    overContent: Boolean = false,
    mark: (@Composable () -> Unit)? = null,
    status: String? = null,
    /** The camera's space on the panel's side, when held sideways: the glass reaches the edge, the content keeps clear. */
    camera: androidx.compose.ui.unit.Dp = fireCameraSides().calculateEndPadding(androidx.compose.ui.platform.LocalLayoutDirection.current),
    content: @Composable ColumnScope.() -> Unit,
) {
    val fill = when {
        overContent || pal.mode == FireMode.Amoled -> pal.solid
        pal.mode == FireMode.Light -> pal.tint(Color(0xEBFBF4EC))
        else -> pal.tint(Color(0xDB1E0F09))
    }
    Column(
        modifier
            // wider by the camera's space, so the glass still reaches the screen's edge and the content keeps its size
            .width(FireQuickSpec.PANEL_WIDTH + camera)
            .fillMaxHeight()
            .background(fill)
            .drawBehind { drawRect(pal.line, size = androidx.compose.ui.geometry.Size(1.dp.toPx(), size.height)) }
            .padding(start = 20.dp, end = 20.dp + camera, top = 18.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            mark?.invoke()
            BasicText(title, Modifier.weight(1f), style = fireTitle(FireType.CARD_TITLE, pal.text), maxLines = 1)
            if (status != null) BasicText(status, style = fireText(14f.spx(), pal.sub, FontWeight.SemiBold), maxLines = 1)
        }
        content()
    }
}

/** The icon tabs at the top of a quick menu, with the quiet L1 and R1 badges at the ends. [labels] are read by TalkBack. */
@Composable
fun FireQuickTabs(icons: List<List<String>>, labels: List<String>, active: Int, pal: FirePal, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        FireHintKey("L1", pal, dim = true, size = FireSpec.HINT_KEY_COMPACT)
        icons.forEachIndexed { i, ic ->
            val on = i == active
            val shape = RoundedCornerShape(14.dp)
            Box(
                Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(shape)
                    .then(if (on) Modifier.background(pal.accent.copy(alpha = 0.22f), shape).border(1.dp, pal.accent.copy(alpha = 0.45f), shape) else Modifier)
                    .semantics { contentDescription = labels.getOrElse(i) { "" } },
                contentAlignment = Alignment.Center,
            ) { FireIcon(ic, if (on) pal.accent else pal.sub, size = 20.dp, stroke = 2f) }
        }
        FireHintKey("R1", pal, dim = true, size = FireSpec.HINT_KEY_COMPACT)
    }
}

/** A slider card of a quick menu (Brightness, Volume): icon, name, value in percent, and a glowing bar. Dense focus. */
@Composable
fun FireSliderCard(
    icon: List<String>,
    label: String,
    percent: Int,
    pal: FirePal,
    focused: Boolean,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier
            .fillMaxWidth()
            .fireFocus(focused, FireFocusKind.Dense, 18.dp, pal, animate)
            .clip(shape)
            .then(if (focused) Modifier.background(pal.focusFill, shape) else Modifier.fireGlass(pal, shape))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FireIcon(icon, if (focused) pal.onFocusAccent else pal.text, size = 20.dp, stroke = 2f)
        Column(Modifier.weight(1f)) {
            Row {
                BasicText(label, Modifier.weight(1f), style = fireText(14f.spx(), if (focused) pal.onFocus else pal.text, FontWeight.SemiBold))
                BasicText("$percent%", style = fireText(14f.spx(), if (focused) pal.onFocusSub else pal.sub, FontWeight.SemiBold))
            }
            Spacer(Modifier.height(10.dp))
            FireBarTrack(percent / 100f, pal, if (focused) pal.tint(Color(0xFFEAD3BE)) else pal.text.copy(alpha = 0.16f))
        }
    }
}

/** The bar of a slider: the track and the filled part in the accent, with a soft glow. */
@Composable
fun FireBarTrack(fraction: Float, pal: FirePal, track: Color, modifier: Modifier = Modifier, height: Dp = 6.dp) {
    BoxWithConstraints(modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(50)).background(track)) {
        Box(Modifier.width(maxWidth * fraction.coerceIn(0f, 1f)).fillMaxHeight().clip(RoundedCornerShape(50)).background(pal.accent))
    }
}

/** An on/off tile of a quick menu (Wi-Fi, Bluetooth): icon, name, and a line with a lit ember (on) or a coal (off). Grow focus. */
@Composable
fun FireToggleTile(
    icon: List<String>,
    label: String,
    sub: String,
    on: Boolean,
    pal: FirePal,
    focused: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 74.dp,
    animate: Boolean = true,
    onTap: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier
            .height(height)
            .fireFocus(focused, FireFocusKind.Grow, 18.dp, pal, animate)
            .clip(shape)
            .then(if (focused) Modifier.background(pal.focusFill, shape) else Modifier.fireGlass(pal, shape))
            .fireTap(label, onTap)
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FireIcon(icon, if (focused) pal.onFocusAccent else if (on) pal.accent else pal.sub.copy(alpha = 0.75f), size = 20.dp, stroke = 2f)
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            BasicText(label, style = fireText(14f.spx(), if (focused) pal.onFocus else pal.text, FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                FireEmberDot(on, pal, size = 6.dp)
                BasicText(sub, style = fireText(FireType.CAPS, if (focused) pal.onFocusSub else pal.sub), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** A row of a quick menu: icon, name, and what it is set to (or "›"). Dense focus. */
@Composable
fun FireQuickRow(
    label: String,
    pal: FirePal,
    focused: Boolean,
    modifier: Modifier = Modifier,
    icon: List<String>? = null,
    value: String = "\u203A",
    ember: Boolean? = null,
    animate: Boolean = true,
    onTap: (() -> Unit)? = null,
    /** A second line under the name. */
    sub: String? = null,
    /** In place of [value]: a FireSwitch, a small button. */
    trailing: (@Composable () -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier
            .fillMaxWidth()
            .height(if (sub != null) 58.dp else 52.dp)
            .fireFocus(focused, FireFocusKind.Dense, 16.dp, pal, animate)
            .clip(shape)
            .then(if (focused) Modifier.background(pal.focusFill, shape) else Modifier.fireGlass(pal, shape))
            .fireTap(label, onTap)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) leading()
        if (icon != null) FireIcon(icon, if (focused) pal.onFocusAccent else pal.text, size = 18.dp, stroke = 2f)
        Column(Modifier.weight(1f)) {
            BasicText(label, style = fireText(FireType.BUTTON, if (focused) pal.onFocus else pal.text, FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (sub != null) BasicText(sub, style = fireText(FireType.CAPS, if (focused) pal.onFocusSub else pal.sub), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (ember != null) FireEmberDot(ember, pal)
        if (trailing != null) trailing() else BasicText(value, style = fireText(FireType.BUTTON, if (focused) pal.onFocusSub else pal.sub), maxLines = 1)
    }
}

/** The switch at the end of a settings row: a lit track with a cream knob when on, a coal track when off. */
@Composable
fun FireSwitch(on: Boolean, pal: FirePal, modifier: Modifier = Modifier, onFocusFill: Boolean = false) {
    val track = if (on) pal.accent else if (onFocusFill) pal.onFocusSub.copy(alpha = 0.35f) else pal.coal
    Box(modifier.size(44.dp, 26.dp).clip(RoundedCornerShape(50)).background(track).padding(3.dp), contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart) {
        Box(Modifier.size(20.dp).clip(RoundedCornerShape(50)).background(if (on) pal.onAccent else pal.text.copy(alpha = 0.85f)))
    }
}

/** A value with − and + on each side (Zoom 100%). The two buttons only draw; the app wires them. */
@Composable
fun FireStepper(value: String, pal: FirePal, modifier: Modifier = Modifier, minusModifier: Modifier = Modifier, plusModifier: Modifier = Modifier, minusFocused: Boolean = false, plusFocused: Boolean = false) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        FireIconButton(listOf("M6 12h12"), "Less", pal, minusFocused, minusModifier)
        BasicText(value, Modifier.width(56.dp), style = fireText(FireType.BUTTON, pal.text, FontWeight.SemiBold).copy(textAlign = androidx.compose.ui.text.style.TextAlign.Center), maxLines = 1)
        FireIconButton(FireIcons.plus, "More", pal, plusFocused, plusModifier)
    }
}

/** A card of a quick menu that shows a state: a name and a value, a line under it, and a bar when it is going on. */
@Composable
fun FireInfoCard(title: String, value: String?, pal: FirePal, modifier: Modifier = Modifier, sub: String? = null, fraction: Float? = null, solid: Boolean = false) {
    val shape = RoundedCornerShape(18.dp)
    Column(modifier.fillMaxWidth().then(if (solid) Modifier.fireSolid(pal, shape) else Modifier.fireGlass(pal, shape)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row {
            BasicText(title, Modifier.weight(1f), style = fireText(14f.spx(), pal.text, FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (value != null) BasicText(value, style = fireText(14f.spx(), pal.sub, FontWeight.SemiBold), maxLines = 1)
        }
        if (sub != null) BasicText(sub, style = fireText(FireType.CAPS, pal.sub), maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (fraction != null) FireBarTrack(fraction, pal, pal.text.copy(alpha = 0.16f), Modifier.padding(top = 6.dp))
    }
}

/** The game a quick menu is about: its cover ([art]), title and where and when it was played. */
@Composable
fun FireGameCard(title: String, sub: String, pal: FirePal, modifier: Modifier = Modifier, art: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit) {
    Row(modifier.fillMaxWidth().fireGlass(pal, RoundedCornerShape(18.dp)).padding(14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(48.dp, 64.dp).clip(RoundedCornerShape(8.dp)), content = art)
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            BasicText(title, style = fireText(FireType.ROW, pal.text, FontWeight.SemiBold), maxLines = 2, overflow = TextOverflow.Ellipsis)
            BasicText(sub, style = fireText(FireType.CAPS, pal.sub), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** What is playing: its picture, title and app, and back, play or pause, next. [focused]: 0 to 2 for the buttons, or -1. */
@Composable
fun FireMediaCard(
    title: String,
    sub: String,
    playing: Boolean,
    pal: FirePal,
    modifier: Modifier = Modifier,
    focused: Int = -1,
    buttonModifier: (Int) -> Modifier = { Modifier },
    art: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth().fireGlass(pal, RoundedCornerShape(18.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)), content = art)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                BasicText(title, style = fireText(FireType.BODY, pal.text, FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                BasicText(sub, style = fireText(FireType.CAPS, pal.sub), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)) {
            val icons = listOf(listOf("M6 6v12", "M18 6l-9 6 9 6z"), if (playing) listOf("M8 5v14", "M16 5v14") else FireIcons.play, listOf("M18 6v12", "M6 6l9 6-9 6z"))
            val names = listOf("Back", if (playing) "Pause" else "Play", "Next")
            icons.forEachIndexed { i, ic -> FireIconButton(ic, names[i], pal, focused == i, buttonModifier(i)) }
        }
    }
}

/** A notification: who or what it is from (its first letter in a circle), its title, its text, and how long ago. */
@Composable
fun FireNoticeRow(from: String, title: String, text: String, ago: String, pal: FirePal, focused: Boolean, modifier: Modifier = Modifier, animate: Boolean = true) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier.fillMaxWidth()
            .fireFocus(focused, FireFocusKind.Dense, 18.dp, pal, animate)
            .clip(shape)
            .then(if (focused) Modifier.background(pal.focusFill, shape) else Modifier.fireGlass(pal, shape))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(30.dp).clip(RoundedCornerShape(50)).background(Color(0xFF3E5A7A)), contentAlignment = Alignment.Center) {
            BasicText(from.take(1).uppercase(), style = fireText(13f.spx(), Color(0xFFFFF3E6), FontWeight.Bold))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row {
                BasicText(title, Modifier.weight(1f), style = fireText(14f.spx(), if (focused) pal.onFocus else pal.text, FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                BasicText(ago, style = fireText(FireType.CAPS, if (focused) pal.onFocusSub else pal.sub), maxLines = 1)
            }
            BasicText(text, style = fireText(FireType.SMALL, if (focused) pal.onFocusSub else pal.sub), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** A shortcut of a quick menu: an icon over its name, three to a row. Grow focus. */
@Composable
fun FireShortcutTile(label: String, icon: List<String>, pal: FirePal, focused: Boolean, modifier: Modifier = Modifier, animate: Boolean = true, onTap: (() -> Unit)? = null) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier.height(84.dp)
            .fireFocus(focused, FireFocusKind.Grow, 18.dp, pal, animate)
            .clip(shape)
            .then(if (focused) Modifier.background(pal.focusFill, shape) else Modifier.fireGlass(pal, shape))
            .fireTap(label, onTap),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FireIcon(icon, if (focused) pal.onFocusAccent else pal.text, size = 22.dp, stroke = 2f)
        BasicText(label, style = fireText(13f.spx(), if (focused) pal.onFocus else pal.text, FontWeight.SemiBold), maxLines = 1)
    }
}

internal fun Float.spx() = androidx.compose.ui.unit.TextUnit(this, androidx.compose.ui.unit.TextUnitType.Sp)
