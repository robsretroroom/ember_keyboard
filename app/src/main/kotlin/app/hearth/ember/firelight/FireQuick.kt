package app.hearth.ember.firelight

import kotlin.math.roundToInt
import kotlin.math.abs
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animate
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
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

// Firelight kit, part 21 of 26: the quick menus (Hearth's, Wildfire's) and the switches and sliders of settings.
// Same file in all five apps, see FireSpec.kt.

object FireQuickSpec {
    val PANEL_WIDTH = 450.dp

    // the movement: see FireQuickSlide
    /** All the way in or out, in milliseconds; a part of the way takes less, but at least [SLIDE_MIN]. */
    const val SLIDE = 260
    const val SLIDE_MIN = 120
    /** Let go past this share of the way, it closes. */
    const val LET_GO = 1f / 3f
    /** A flick, per second. */
    val FLICK = 600.dp
    /** How far the area to grab reaches past the panel's edge, and into it. */
    val GRAB = 24.dp
    val GRAB_IN = 24.dp
    val HANDLE_LONG = 36.dp
    val HANDLE_THIN = 3.dp
    /** From the panel's edge to the handle, held sideways and upright ([HANDLE_TOP]). */
    val HANDLE_EDGE = 11.dp
    val HANDLE_TOP = 12.dp
    /** The room on both sides of the content, held sideways: from the handle to it, and from it to a bar of round tabs beside it. */
    val ROOM = 18.dp
    /** Where the content starts: edge, handle, room. */
    val CONTENT_START = HANDLE_EDGE + HANDLE_THIN + ROOM
    /** Held upright, from the panel's top edge to the round tabs. */
    val TABS_TOP = 31.dp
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
    camera: androidx.compose.ui.unit.Dp = fireCameraEnd(),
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
            .padding(start = FireQuickSpec.CONTENT_START, end = 20.dp + camera, top = 18.dp, bottom = 18.dp),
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

/**
 * How far a quick menu is pushed aside: 0 fully open, 1 fully closed. It slides in from its edge and out again, and a
 * finger can pull it shut by its outer edge ([fireQuickPull], [FireQuickGrip]).
 *
 * **The focus waits for it.** It goes into the menu once [fullyOpen] is true and back to where it came from once
 * [closed] is true, never on the way. While the menu moves, the controller does nothing, except that Select or B turns
 * it around.
 */
@Stable
class FireQuickSlide {
    var away by mutableFloatStateOf(1f)
        internal set
    /** A finger holds it. */
    var held by mutableStateOf(false)
        internal set
    /** The way from open to closed, in pixels. */
    var reach = 1f
        internal set
    val closed: Boolean get() = away >= 1f && !held
    val fullyOpen: Boolean get() = away <= 0f && !held

    /** Closed or open at once, without the movement: for an entry that leads to another screen, and for a tour. */
    fun shut() { held = false; away = 1f }
    fun show() { held = false; away = 0f }
}

/** Moves [slide] to where [open] says, in about a quarter of a second, or at once without animations. Not while a finger holds it. */
@Composable
fun FireQuickMotion(slide: FireQuickSlide, open: Boolean, animate: Boolean, onOpened: () -> Unit = {}, onClosed: () -> Unit = {}) {
    val opened by rememberUpdatedState(onOpened)
    val shut by rememberUpdatedState(onClosed)
    LaunchedEffect(open, slide.held) {
        if (slide.held) return@LaunchedEffect
        val to = if (open) 0f else 1f
        if (animate && slide.away != to) {
            val ms = maxOf(FireQuickSpec.SLIDE_MIN, (FireQuickSpec.SLIDE * abs(to - slide.away)).toInt())
            animate(slide.away, to, animationSpec = tween(ms, easing = EaseOutCubic)) { v, _ -> slide.away = v }
        }
        slide.away = to
        if (open) opened() else shut()
    }
}

/** Puts the menu where [slide] says: to the right, or down with [upright]. Goes before the panel's own clip and background. */
fun Modifier.fireQuickPlace(slide: FireQuickSlide, upright: Boolean): Modifier = this.layout { m, c ->
    val p = m.measure(c)
    slide.reach = (if (upright) p.height else p.width).coerceAtLeast(1).toFloat()
    layout(p.width, p.height) {
        val by = (slide.away * slide.reach).roundToInt()
        if (upright) p.place(0, by) else p.place(by, 0)
    }
}

/**
 * A finger pulls the menu here: to the right, or down with [upright]. Taps go through. [onLetGo] says whether it should be
 * open then: a third of the way, or a quick flick, closes it. Only for the outer edge (and the row of tabs of an upright
 * menu), because sliders inside go sideways and lists up and down.
 */
fun Modifier.fireQuickPull(slide: FireQuickSlide, upright: Boolean, onLetGo: (open: Boolean) -> Unit): Modifier = this.pointerInput(slide, upright) {
    val speed = VelocityTracker()
    var way = 0f
    val begin = { speed.resetTracking(); way = 0f; slide.held = true }
    val end = {
        val v = speed.calculateVelocity().x
        val flick = FireQuickSpec.FLICK.toPx()
        onLetGo(if (v > flick) false else if (v < -flick) true else slide.away <= FireQuickSpec.LET_GO)
        slide.held = false
    }
    val move = { change: PointerInputChange, by: Float ->
        change.consume()
        way += by
        // the way of the finger, not its place on the menu: the menu moves along under it
        speed.addPosition(change.uptimeMillis, Offset(way, 0f))
        slide.away = (slide.away + by / slide.reach).coerceIn(0f, 1f)
    }
    if (upright) detectVerticalDragGestures({ begin() }, { end() }, { end() }, { c, by -> move(c, by) })
    else detectHorizontalDragGestures({ begin() }, { end() }, { end() }, { c, by -> move(c, by) })
}

/**
 * The outer edge of a quick menu, to pull it shut: a faint handle, and an area to grab that reaches past the edge on both
 * sides. Lies over the panel in a box that has [fireQuickPlace], so it moves along.
 */
@Composable
fun BoxScope.FireQuickGrip(slide: FireQuickSlide, upright: Boolean, pal: FirePal, onLetGo: (open: Boolean) -> Unit) {
    val out = FireQuickSpec.GRAB
    val pull = Modifier.fireQuickPull(slide, upright, onLetGo)
    // outside the panel a tap still closes the menu; inside, on the very edge, it does nothing
    if (upright) {
        Box(Modifier.align(Alignment.TopCenter).offset(y = -out).fillMaxWidth().height(out).then(pull))
    } else {
        Box(Modifier.align(Alignment.CenterStart).offset(x = -out).fillMaxHeight().width(out).then(pull))
        Box(Modifier.align(Alignment.CenterStart).fillMaxHeight().width(FireQuickSpec.GRAB_IN).then(pull).pointerInput(Unit) { detectTapGestures { } })
    }
    val long = FireQuickSpec.HANDLE_LONG
    val thin = FireQuickSpec.HANDLE_THIN
    Box(
        Modifier.align(if (upright) Alignment.TopCenter else Alignment.CenterStart)
            .padding(start = if (upright) 0.dp else FireQuickSpec.HANDLE_EDGE, top = if (upright) FireQuickSpec.HANDLE_TOP else 0.dp)
            .size(if (upright) long else thin, if (upright) thin else long)
            .background(pal.text.copy(alpha = if (slide.held) 0.45f else 0.2f), RoundedCornerShape(50)),
    )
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
            .fireFocusFill(focused, pal, shape, animate, Modifier.fireGlass(pal, shape))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FireIcon(icon, fireInk(focused, pal.onFocusAccent, pal.text, animate), size = 20.dp, stroke = 2f)
        Column(Modifier.weight(1f)) {
            Row {
                BasicText(label, Modifier.weight(1f), style = fireText(14f.spx(), fireInk(focused, pal.onFocus, pal.text, animate), FontWeight.SemiBold))
                BasicText("$percent%", style = fireText(14f.spx(), fireInk(focused, pal.onFocusSub, pal.sub, animate), FontWeight.SemiBold))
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
            .fireFocusFill(focused, pal, shape, animate, Modifier.fireGlass(pal, shape))
            .fireTap(label, onTap)
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FireIcon(icon, fireInk(focused, pal.onFocusAccent, if (on) pal.accent else pal.sub.copy(alpha = 0.75f), animate), size = 20.dp, stroke = 2f)
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            BasicText(label, style = fireText(14f.spx(), fireInk(focused, pal.onFocus, pal.text, animate), FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                FireEmberDot(on, pal, size = 6.dp)
                BasicText(sub, style = fireText(FireType.CAPS, fireInk(focused, pal.onFocusSub, pal.sub, animate)), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
    /** Only for switching the device off: the whole row red with white text. Focused it stays red, with the ring in the colour of focus. */
    danger: Boolean = false,
) {
    val shape = RoundedCornerShape(16.dp)
    val text = if (danger) pal.onDanger else fireInk(focused, pal.onFocus, pal.text, animate)
    val quiet = if (danger) pal.onDanger.copy(alpha = 0.88f) else fireInk(focused, pal.onFocusSub, pal.sub, animate)
    Row(
        modifier
            .fillMaxWidth()
            .height(if (sub != null) 58.dp else 52.dp)
            .fireFocus(focused, FireFocusKind.Dense, 16.dp, if (danger) pal.copy(innerRing = pal.focusFill) else pal, animate)
            .clip(shape)
            .then(if (danger) Modifier.background(if (focused) pal.dangerFocus else pal.danger, shape) else Modifier.fireFocusFill(focused, pal, shape, animate, Modifier.fireGlass(pal, shape)))
            .fireTap(label, onTap)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) leading()
        if (icon != null) FireIcon(icon, if (danger) pal.onDanger else fireInk(focused, pal.onFocusAccent, pal.text, animate), size = 18.dp, stroke = 2f)
        Column(Modifier.weight(1f)) {
            BasicText(label, Modifier.fireLongName(focused, animate), style = fireText(FireType.BUTTON, text, FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (sub != null) BasicText(sub, style = fireText(FireType.CAPS, quiet), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (ember != null) FireEmberDot(ember, pal)
        if (trailing != null) trailing() else BasicText(value, style = fireText(FireType.BUTTON, quiet), maxLines = 1)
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
            .fireFocusFill(focused, pal, shape, animate, Modifier.fireGlass(pal, shape))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(30.dp).clip(RoundedCornerShape(50)).background(Color(0xFF3E5A7A)), contentAlignment = Alignment.Center) {
            BasicText(from.take(1).uppercase(), style = fireText(13f.spx(), Color(0xFFFFF3E6), FontWeight.Bold))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row {
                BasicText(title, Modifier.weight(1f), style = fireText(14f.spx(), fireInk(focused, pal.onFocus, pal.text, animate), FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                BasicText(ago, style = fireText(FireType.CAPS, fireInk(focused, pal.onFocusSub, pal.sub, animate)), maxLines = 1)
            }
            BasicText(text, style = fireText(FireType.SMALL, fireInk(focused, pal.onFocusSub, pal.sub, animate)), maxLines = 2, overflow = TextOverflow.Ellipsis)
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
            .fireFocusFill(focused, pal, shape, animate, Modifier.fireGlass(pal, shape))
            .fireTap(label, onTap),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FireIcon(icon, fireInk(focused, pal.onFocusAccent, pal.text, animate), size = 22.dp, stroke = 2f)
        BasicText(label, style = fireText(13f.spx(), fireInk(focused, pal.onFocus, pal.text, animate), FontWeight.SemiBold), maxLines = 1)
    }
}

internal fun Float.spx() = androidx.compose.ui.unit.TextUnit(this, androidx.compose.ui.unit.TextUnitType.Sp)
