package app.hearth.ember.firelight

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.focus.focusProperties
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Firelight kit, part 25 of 26: the pages behind the settings cards, and the licences. Same file in all five apps, see
// FireSpec.kt. Header as Hearth's: a back button (a focus stop through the app's backModifier), the page's name in the serif and "Settings" beside it; the
// clock and battery at the right when the app shows them (headerRight: FireStatus; Ember keeps Android's status bar and
// shows none). Under it the pages as tabs with L1 and R1 (all of the app's own, a line, then Look and sound, Controls,
// System). Left: the settings in a glass panel, grouped under small
// capitals. Right: "About this setting", what the focused row does. A lit ember on a row is on or ready (update ready,
// connected); a coal is off or missing (not allowed, no emulator). Bar: Search settings; A Select, B Back, L1/R1 Page.

/** The pages as tabs: all of the app's own, a line, then the shared three. */
fun fireSettingsTabs(own: List<FireCardSpec>, shared: List<FireCardSpec> = FireSettingsBottomRow): List<FireTab> =
    own.map { FireTab(it.title) } + FireTab("", separator = true) + shared.map { FireTab(it.title) }

/** The index of a page in [fireSettingsTabs]: the line counts as an entry. [own] is how many pages the app has itself. */
fun fireSettingsTabIndex(page: Int, own: Int = 3): Int = if (page < own) page else page + 1

@Composable
fun FireSettingsPage(
    app: FireApp,
    appName: String,
    pageName: String,
    tabs: List<FireTab>,
    activeTab: Int,
    pal: FirePal,
    modifier: Modifier = Modifier,
    side: Dp = 28.dp,
    animate: Boolean = true,
    headerRight: @Composable () -> Unit = {},
    barLeft: @Composable RowScope.() -> Unit = {},
    hints: List<FireHint> = listOf(FireHint("A", "Select"), FireHint("B", "Back"), FireHint("L1/R1", "Page")),
    tabModifier: (Int) -> Modifier = { Modifier },
    /** The back button at the left of the header: a focus stop as in Hearth; the app puts its focus handling in
     *  [backModifier] and passes [backFocused]. */
    onBack: (() -> Unit)? = null,
    backFocused: Boolean = false,
    backModifier: Modifier = Modifier,
    /** The list's scroll position, so the app can scroll it to its ends ([FireScrollEnds]). */
    listState: ScrollState = rememberScrollState(),
    /** Taps on the L1 and R1 badges beside the tabs. */
    onL1: (() -> Unit)? = null,
    onR1: (() -> Unit)? = null,
    /** The panel at the right, usually a FireAboutPanel; null on narrow screens. */
    about: (@Composable () -> Unit)?,
    rows: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxSize()) {
        FireHeader(side = side, right = { headerRight() }) { FireScreenTitle(pageName, pal, sub = "Settings", onBack = onBack, backFocused = backFocused, backModifier = backModifier, animate = animate) }
        FireTabs(tabs, activeTab, pal, Modifier.padding(start = side, end = side, bottom = 6.dp), focused = false, animate = animate, tabModifier = tabModifier, onL1 = onL1, onR1 = onR1, scrolls = true)
        Row(Modifier.weight(1f).padding(start = side, end = side, top = 6.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
            Column(
                Modifier.weight(1f).fillMaxHeight().fireGlass(pal, RoundedCornerShape(FireSpec.TILE_RADIUS)).padding(8.dp)
                    .fireListFade(listState).verticalScroll(listState),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                content = rows,
            )
            about?.invoke()
        }
        FireBottomBar(pal, hints, side = side, left = barLeft)
    }
}

/**
 * The soft ends of a list that scrolls inside a panel: where more of it lies above or below, its edge fades out over
 * [reach] instead of being cut hard. At the very top or bottom nothing fades.
 */
fun Modifier.fireListFade(state: ScrollState, reach: Dp = 24.dp): Modifier = this.fireEdgeFade(
    above = { state.value },
    below = { state.maxValue - state.value },
    reach = reach,
)

/** A group's name above its rows, in small capitals. */
@Composable
fun FireSettingGroup(label: String, pal: FirePal) {
    BasicText(label.uppercase(), Modifier.padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 4.dp), style = fireCaps(pal.sub))
}

/**
 * One setting: its name, a line under it, and at the right [right] (FireSettingValue, FireSwitch, FireSwatches,
 * FireSettingBar). [ember]: a lit ember (on, ready, connected), a coal (off, not allowed, missing), or none. Dense focus.
 * The right part reads [focused] to turn dark on the cream.
 * [locked]: a row that can't be changed here ("Set in Hearth"): greyed, still a focus stop, and A does nothing.
 * [shown]: the row whose content stands beside the list while the focus is elsewhere: a quiet fill, as the open tab's.
 * [download]: what the row stands for is being downloaded (an update): the percentage takes the place of [right], with the
 * bar under it ([FireDownloading]).
 */
@Composable
fun FireSettingRow(
    title: String,
    pal: FirePal,
    focused: Boolean,
    modifier: Modifier = Modifier,
    sub: String? = null,
    ember: Boolean? = null,
    animate: Boolean = true,
    locked: Boolean = false,
    onTap: (() -> Unit)? = null,
    shown: Boolean = false,
    download: FireDownload? = null,
    right: @Composable RowScope.() -> Unit = {},
) {
    val shape = RoundedCornerShape(FireSpec.ROW_RADIUS)
    val grey = if (locked) Modifier.alpha(FireSpec.LOCKED_ALPHA) else Modifier
    Row(
        modifier
            .fillMaxWidth()
            // as Hearth's own rows: 52, and 54 with a line under the title
            .heightIn(min = 52.dp)
            .fireFocus(focused, FireFocusKind.Dense, FireSpec.ROW_RADIUS, pal, animate)
            .clip(shape)
            .fireFocusFill(focused, pal, shape, animate, if (shown) Modifier.background(pal.text.copy(alpha = 0.14f), shape) else Modifier)
            .fireTap(title, if (locked) ({}) else onTap)
            .padding(horizontal = 18.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (ember != null) FireEmberDot(ember, pal, grey)
        if (download != null) {
            FireDownloading(download.progress, pal, focused, Modifier.weight(1f).then(grey), animate) { SettingWords(title, sub, pal, focused, animate) }
        } else {
            SettingWords(title, sub, pal, focused, animate, Modifier.weight(1f).then(grey))
            Row(grey, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, content = right)
        }
    }
}

/** A setting's name and the line under it. */
@Composable
private fun SettingWords(title: String, sub: String?, pal: FirePal, focused: Boolean, animate: Boolean, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        BasicText(title, style = fireText(FireType.ROW, fireInk(focused, pal.onFocus, pal.text, animate), FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (sub != null) BasicText(sub, style = fireText(FireType.SMALL, fireInk(focused, pal.onFocusSub, pal.sub, animate)), maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * The ends of a list: when the first focus stop of a list gets the focus, the list scrolls to its very top, and the last
 * one to its very bottom, so a heading, preview or note beyond them is seen too. Call it inside each row with that row's
 * [focused]; [first] and [last] say whether it is the list's first or last focus stop. Without animations it jumps.
 */
@Composable
fun FireScrollEnds(focused: Boolean, first: Boolean, last: Boolean, state: ScrollState, animate: Boolean = true) {
    LaunchedEffect(focused, first, last) {
        if (!focused) return@LaunchedEffect
        if (first) { if (animate) state.animateScrollTo(0) else state.scrollTo(0) }
        else if (last) { if (animate) state.animateScrollTo(state.maxValue) else state.scrollTo(state.maxValue) }
    }
}

/** [FireScrollEnds] for a lazy list. */
@Composable
fun FireScrollEnds(focused: Boolean, first: Boolean, last: Boolean, state: LazyListState, animate: Boolean = true) {
    LaunchedEffect(focused, first, last) {
        if (!focused) return@LaunchedEffect
        if (first) { if (animate) state.animateScrollToItem(0) else state.scrollToItem(0) }
        else if (last) {
            val end = (state.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
            if (animate) state.animateScrollToItem(end) else state.scrollToItem(end)
            if (animate) state.animateScrollBy(100_000f) else state.scrollBy(100_000f)
        }
    }
}

/**
 * What a setting is set to, with › when it opens a choice. [ember] stands right before the word: lit for something the player
 * entered that is in use now (an API key: "Set"). Without it ("Not set", "Not accepted") there is no ember at all.
 */
@Composable
fun FireSettingValue(text: String, pal: FirePal, focused: Boolean, opens: Boolean = true, animate: Boolean = true, ember: Boolean? = null) {
    if (ember != null) FireEmberDot(ember, pal)
    val c = fireInk(focused, pal.onFocusSub, pal.sub, animate)
    if (text.isNotEmpty()) BasicText(text, style = fireText(FireType.BODY, c), maxLines = 1)
    if (opens) BasicText("\u203A", style = fireText(18.sp, c))
}

/** The accent colours to choose from; the chosen one ringed. */
@Composable
fun FireSwatches(colors: List<Color>, active: Int, pal: FirePal) {
    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        colors.forEachIndexed { i, c ->
            Box(
                Modifier.size(22.dp).clip(RoundedCornerShape(50)).background(c)
                    .then(if (i == active) Modifier.border(2.dp, pal.onFocus, RoundedCornerShape(50)) else Modifier),
            )
        }
    }
}

/** A value on a bar (Background blur 15, Vibration 60%). */
@Composable
fun FireSettingBar(fraction: Float, label: String, pal: FirePal, focused: Boolean, animate: Boolean = true) {
    FireBarTrack(fraction, pal, if (focused) pal.onFocusSub.copy(alpha = 0.25f) else pal.text.copy(alpha = 0.16f), Modifier.width(160.dp))
    BasicText(label, Modifier.width(40.dp), style = fireText(14.sp, fireInk(focused, pal.onFocusSub, pal.sub, animate), FontWeight.SemiBold).copy(textAlign = androidx.compose.ui.text.style.TextAlign.End), maxLines = 1)
}

/** "About this setting": what the focused row does, and sometimes its main button ([extra]). 380 wide. */
@Composable
fun FireAboutPanel(
    title: String,
    text: String,
    pal: FirePal,
    modifier: Modifier = Modifier,
    /** Solid over a game (Cauldron's pages in the game); glass over the app's own screens. */
    solid: Boolean = false,
    extra: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(FireSpec.TILE_RADIUS)
    Column(
        modifier.width(380.dp).fillMaxHeight().then(if (solid) Modifier.fireSolid(pal, shape) else Modifier.fireGlass(pal, shape)).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BasicText("ABOUT THIS SETTING", style = fireCaps(pal.sub))
        BasicText(title, style = fireTitle(FireType.CARD_TITLE, pal.text))
        BasicText(text, style = fireText(FireType.BODY, pal.sub).copy(lineHeight = 24.sp))
        extra?.invoke(this)
    }
}

/** One licence: what it covers and which licence it is. */
data class FireLicence(val name: String, val licence: String, val owner: String, val text: String)

/**
 * The licences page: the list at the left, the full text of the focused one at the right (solid, so long text reads
 * well). [focused] is the focused licence; [rowModifier] wires the app's focus. [textScroll] is the app's: L1 and R1
 * scroll the text with it (the app moves it, the kit only shows it). [sub] is the line beside the title; [onBack], where
 * the app passes it, puts a back button before the title for a finger (it never takes the controller's focus).
 */
@Composable
fun FireLicences(
    app: FireApp,
    licences: List<FireLicence>,
    focused: Int,
    pal: FirePal,
    modifier: Modifier = Modifier,
    side: Dp = 28.dp,
    animate: Boolean = true,
    headerRight: @Composable () -> Unit = {},
    rowModifier: (Int) -> Modifier = { Modifier },
    hints: List<FireHint> = listOf(FireHint("A", "Open"), FireHint("L1/R1", "Scroll"), FireHint("B", "Back")),
    sub: String = "Settings",
    textScroll: ScrollState = rememberScrollState(),
    onBack: (() -> Unit)? = null,
    /** The back button for a finger only unless the app makes it a focus stop, as on its settings pages: then pass its
     *  focus handling here and [backFocused]. */
    backFocused: Boolean = false,
    backModifier: Modifier = Modifier.focusProperties { canFocus = false },
    /** Whether the list has the focus. Without it (the focus is on the back button) the row of the shown licence is quiet. */
    listFocused: Boolean = !backFocused,
) {
    Column(modifier.fillMaxSize()) {
        FireHeader(side = side, right = { headerRight() }) {
            FireScreenTitle("Licences", pal, sub = sub, onBack = onBack, backFocused = backFocused, backModifier = backModifier, animate = animate)
        }
        Row(Modifier.weight(1f).padding(start = side, end = side, top = 6.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
            Column(
                Modifier.weight(1f).fillMaxHeight().fireGlass(pal, RoundedCornerShape(FireSpec.TILE_RADIUS)).padding(8.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                licences.forEachIndexed { i, l ->
                    val on = i == focused && listFocused
                    FireSettingRow(l.name, pal, on, rowModifier(i), sub = l.licence, animate = animate, shown = i == focused) { FireSettingValue("", pal, on) }
                }
            }
            val l = licences.getOrNull(focused)
            if (l != null) {
                Column(
                    Modifier.width(520.dp).fillMaxHeight().fireSolid(pal, RoundedCornerShape(FireSpec.TILE_RADIUS)).padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    BasicText(l.name, style = fireTitle(FireType.CARD_TITLE, pal.text))
                    BasicText(l.owner, style = fireText(FireType.SMALL, pal.sub))
                    BasicText(l.text, Modifier.weight(1f).verticalScroll(textScroll), style = fireText(14.sp, pal.text.copy(alpha = 0.92f), FontWeight.Normal).copy(lineHeight = 23.sp))
                }
            }
        }
        FireBottomBar(pal, hints, side = side)
    }
}
