package app.hearth.ember.firelight

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.os.Build
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.max
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

// Firelight kit, part 18 of 25: the header of every screen and the tab row. Same file in all four apps, see FireSpec.kt.

/** The header, FireSpec.HEADER high, 28 from the sides: [left] takes the room, [right] sits at the end. */
@Composable
fun FireHeader(
    modifier: Modifier = Modifier,
    /** 28 from the sides; 16 on compact screens (4:3 handhelds, phones), as Hearth's sidePad(). */
    side: androidx.compose.ui.unit.Dp = 28.dp,
    right: @Composable RowScope.() -> Unit = {},
    left: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier.fillMaxWidth().height(FireSpec.HEADER).padding(horizontal = side),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically, content = left)
        right()
    }
}

/** The app's logo and a serif title: "Hearth", "Settings", "Search". */
@Composable
fun FireBrand(app: FireApp, title: String, pal: FirePal, modifier: Modifier = Modifier, sub: String? = null) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        FireMark(app, pal, if (app == FireApp.Ember) 30.dp else 34.dp, label = null)
        BasicText(title, style = fireTitle(FireType.SCREEN_TITLE, pal.text), maxLines = 1)
        if (sub != null) BasicText(sub, Modifier.padding(start = 6.dp), style = fireText(FireType.BODY, pal.sub), maxLines = 1)
    }
}

/**
 * A screen's title as Hearth draws it on its own screens (Settings and its pages): a round back button (44), the title
 * in the serif, and [sub] beside it, quieter and on its baseline ("Settings" beside a page's name). Without [onBack] no
 * button. As in Hearth the button is a focus stop like the header's other buttons: the app puts its focus handling in
 * [backModifier] and passes [backFocused]; B goes back too.
 */
@Composable
fun FireScreenTitle(title: String, pal: FirePal, modifier: Modifier = Modifier, sub: String? = null, onBack: (() -> Unit)? = null, backFocused: Boolean = false, backModifier: Modifier = Modifier, animate: Boolean = true) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) {
            FireIconButton(FireIcons.back, "Back", pal, focused = backFocused, backModifier, animate = animate, onTap = onBack)
            Spacer(Modifier.width(12.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Bottom) {
            BasicText(title, style = fireTitle(FireType.SCREEN_TITLE, pal.text), maxLines = 1)
            if (sub != null) BasicText(sub, Modifier.padding(bottom = 5.dp), style = fireText(FireType.BODY, pal.sub), maxLines = 1)
        }
    }
}

/**
 * The clock and the battery at the right of the header. [time] is already formatted the phone's way (12 or 24 hours:
 * android.text.format.DateFormat.getTimeFormat); [battery] in percent, or null on a device without one.
 */
@Composable
fun FireStatus(time: String, battery: Int?, pal: FirePal, modifier: Modifier = Modifier) {
    Row(modifier.padding(start = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicText(time, style = fireText(FireType.BODY, pal.text, FontWeight.SemiBold), maxLines = 1)
        if (battery != null) BasicText("$battery%", style = fireText(FireType.BODY, pal.sub), maxLines = 1)
    }
}

/** One entry of a tab row; [separator] draws the thin line between the groups (All, Favorites | SNES, GBA). */
data class FireTab(val label: String, val separator: Boolean = false)

/**
 * The tab row: a glass pill with the tabs, the quiet L1 and R1 badges at its ends. [active] is the shown tab; with
 * [focused] true it is the focused one too (Dense focus, cream). [tabModifier] is where the app puts its own focus
 * handling and taps for each tab.
 */
@Composable
fun FireTabs(
    tabs: List<FireTab>,
    active: Int,
    pal: FirePal,
    modifier: Modifier = Modifier,
    focused: Boolean = true,
    keys: Boolean = true,
    animate: Boolean = true,
    tabModifier: (Int) -> Modifier = { Modifier },
    /** What a tap on the L1 and R1 badges does (the same as the buttons); they never take the controller's focus. */
    onL1: (() -> Unit)? = null,
    onR1: (() -> Unit)? = null,
    /** True where the row may be wider than its room (Settings with many pages). Not inside a row that already scrolls
     *  sideways (Hearth's own settings wrap it in one): two scrolling rows inside each other don't work. */
    scrolls: Boolean = false,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (keys) FireTabKey("L1", pal, onL1)
        // more tabs than fit (Settings with many pages): the row scrolls, keeps the shown tab in view, and an end where
        // more tabs lie fades out, as Hearth's platform tabs do
        val scroll = rememberScrollState()
        LaunchedEffect(active, scroll.maxValue) {
            if (scroll.maxValue in 1 until Int.MAX_VALUE && tabs.size > 1) {
                val to = scroll.maxValue * active / (tabs.size - 1)
                if (animate) scroll.animateScrollTo(to) else scroll.scrollTo(to)
            }
        }
        val soft = with(LocalDensity.current) { 12.dp.toPx() }
        Row(
            (if (scrolls) Modifier.weight(1f, fill = false)
                .fireSideFade({ (scroll.value / soft).coerceIn(0f, 1f) }, { ((scroll.maxValue - scroll.value) / soft).coerceIn(0f, 1f) })
                .clip(RoundedCornerShape(50)).horizontalScroll(scroll) else Modifier)
                .height(46.dp).fireGlass(pal, RoundedCornerShape(50)).padding(horizontal = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { i, t ->
                if (t.separator) {
                    Box(Modifier.padding(horizontal = 6.dp).width(1.dp).height(20.dp).background(pal.line.copy(alpha = 0.9f)))
                } else {
                    val on = i == active
                    val shape = RoundedCornerShape(50)
                    Box(
                        tabModifier(i)
                            .fireFocus(on && focused, FireFocusKind.Dense, 18.dp, pal, animate)
                            .height(36.dp)
                            .clip(shape)
                            .fireFocusFill(on && focused, pal, shape, animate, if (on) Modifier.background(pal.text.copy(alpha = 0.14f), shape) else Modifier)
                            .padding(horizontal = if (on) 14.dp else 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            t.label,
                            style = fireText(14.sp, fireInk(on && focused, pal.onFocus, if (on) pal.text else pal.text.copy(alpha = 0.88f), animate), if (on) FontWeight.SemiBold else FontWeight.Medium),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        if (keys) FireTabKey("R1", pal, onR1)
    }
}

/** Where the camera sits in the top edge of a screen held upright: from [left] to [right], measured from the left. */
data class FireCamera(val left: Dp, val right: Dp)

/**
 * The camera of this phone as the system reports it (the cutout in the top edge), or null when there is none or the
 * screen is not held upright. Android 9 and later; older phones have no cutout to report.
 */
@Composable
fun rememberFireCamera(): FireCamera? {
    if (Build.VERSION.SDK_INT < 28) return null
    val view = LocalView.current
    val density = LocalDensity.current
    val rect = view.rootWindowInsets?.displayCutout?.boundingRects?.firstOrNull { it.top <= 0 && it.width() < view.width } ?: return null
    return remember(rect, density) { with(density) { FireCamera(rect.left.toDp(), rect.right.toDp()) } }
}

/**
 * The strip beside the camera on a screen held upright, the same in every app that is used on a phone: the time at
 * the left and the battery at the right, in the free space beside the camera. Everything else starts below it, so put
 * it first in the screen's column, in place of the system's status bar. It is as high as the camera's cutout (at least
 * the status bar). When the camera sits in a corner, the time or the battery moves aside so it is never under it.
 * [height] and [camera] come from the phone; give them only in pictures and tests.
 */
@Composable
fun FireCameraStrip(
    time: String,
    battery: Int?,
    pal: FirePal,
    modifier: Modifier = Modifier,
    side: Dp = 16.dp,
    camera: FireCamera? = rememberFireCamera(),
    height: Dp? = null,
) {
    val insets = WindowInsets.displayCutout.union(WindowInsets.statusBars)
    val density = LocalDensity.current
    val h = height ?: max(24.dp, with(density) { insets.getTop(density).toDp() })
    BoxWithConstraints(modifier.fillMaxWidth().height(h)) {
        val gap = 8.dp
        // a camera in the left or right quarter pushes the time or the battery past it; one in the middle leaves both
        val start = if (camera != null && camera.left < maxWidth / 4) camera.right + gap else side
        val end = if (camera != null && camera.right > maxWidth * 3 / 4) maxWidth - camera.left + gap else side
        BasicText(
            time,
            Modifier.align(Alignment.CenterStart).padding(start = start),
            style = fireText(FireType.SMALL, pal.text, FontWeight.SemiBold),
            maxLines = 1,
        )
        if (battery != null) BasicText(
            "$battery%",
            Modifier.align(Alignment.CenterEnd).padding(end = end),
            style = fireText(FireType.SMALL, pal.sub, FontWeight.SemiBold),
            maxLines = 1,
        )
    }
}

/** The small gap between the camera and what moves in beside it. */
val FIRE_CAMERA_GAP = 8.dp

/**
 * How far a screen held sideways moves in at the left and the right to keep clear of a camera in the display: the
 * space Android reports for the cutout on that side, plus [FIRE_CAMERA_GAP]; zero on a side without one. A device
 * without a cutout (a handheld like the Retroid, a phone with the camera above the screen) gets zero on both sides, so
 * nothing changes there. Turn the phone round and the space moves to the other side by itself.
 */
@Composable
fun fireCameraSides(): PaddingValues {
    val density = LocalDensity.current
    val dir = LocalLayoutDirection.current
    val cut = WindowInsets.displayCutout
    val left = cut.getLeft(density, dir)
    val right = cut.getRight(density, dir)
    return with(density) {
        PaddingValues(
            start = if ((if (dir == LayoutDirection.Ltr) left else right) > 0) (if (dir == LayoutDirection.Ltr) left else right).toDp() + FIRE_CAMERA_GAP else 0.dp,
            end = if ((if (dir == LayoutDirection.Ltr) right else left) > 0) (if (dir == LayoutDirection.Ltr) right else left).toDp() + FIRE_CAMERA_GAP else 0.dp,
        )
    }
}

/**
 * Keeps a screen held sideways clear of the camera: put it once on the column that holds the header, the content and
 * the bottom bar (never on the background), so all three move in together and their edges still line up. Floating
 * cards such as the Start menu sit inside that column and move in with it. Panels that reach the edge of the screen
 * (the quick menu) do not take it: they take [sides] themselves, see [FireQuickPanel].
 */
@Composable
fun Modifier.fireClearOfCamera(sides: PaddingValues = fireCameraSides()): Modifier = this.padding(sides)

/** The camera's space at the end (right) of a screen held sideways, with the gap; zero without one. */
@Composable
fun fireCameraEnd(): Dp = fireCameraSides().calculateEndPadding(LocalLayoutDirection.current)


/**
 * One tab of [FireScrollTabs]: [id] is the app's own key, [count] the number of games where the app shows one (system
 * tabs; Favorites and Recent show none), [lineBefore] puts the thin line before it (between Recent and the systems).
 */
data class FireScrollTab(val id: String, val label: String, val count: Int? = null, val lineBefore: Boolean = false)

/** The measurements of the scrolling tab row. */
object FireScrollTabsSpec {
    /** The widest the row gets held sideways: Favorites, Recent and three systems. */
    val MAX_WIDTH = 384.dp
    /** How far the tabs fade out at an end that goes on. */
    val FADE = 34.dp
}

/**
 * The scrolling tab row of Hearth and Cauldron (Favorites, Recent, then each system), taken from Hearth's platform
 * tabs: a glass pill at most [maxWidth] wide (null: as wide as the room) that scrolls, fades out only at an end that goes
 * on, and moves just far enough that the [active] tab stands clear of the fade. The quiet L1 and R1 badges at its ends
 * can be tapped ([onL1], [onR1]) but never take the controller's focus, like every hint key.
 *
 * The row only draws and scrolls. Focus, taps, holding a tab and sounds stay the app's own: [item] draws each tab, and
 * the app puts its own focus box around [FireScrollTabLabel] there. [state] is the app's, so it can keep the place
 * between screens and steer focus with it.
 */
@Composable
fun FireScrollTabs(
    tabs: List<FireScrollTab>,
    active: String,
    pal: FirePal,
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    maxWidth: Dp? = FireScrollTabsSpec.MAX_WIDTH,
    keys: Boolean = true,
    animate: Boolean = true,
    onL1: (() -> Unit)? = null,
    onR1: (() -> Unit)? = null,
    item: @Composable (index: Int, tab: FireScrollTab, on: Boolean) -> Unit = { _, t, on -> FireScrollTabLabel(t, on, false, pal, animate) },
) {
    val at = tabs.indexOfFirst { it.id == active }
    val fadePx = with(LocalDensity.current) { FireScrollTabsSpec.FADE.toPx() }
    // moves only as far as needed: the open tab always stands clear of the faded ends
    LaunchedEffect(at, tabs.size) {
        if (at < 0) return@LaunchedEffect
        snapshotFlow { state.layoutInfo.visibleItemsInfo.isNotEmpty() }.first { it }
        if (state.layoutInfo.visibleItemsInfo.none { it.index == at }) state.scrollToItem(at)
        val info = state.layoutInfo
        val shown = info.visibleItemsInfo.find { it.index == at } ?: return@LaunchedEffect
        val start = shown.offset - (if (at > 0) fadePx else 0f) - info.viewportStartOffset
        val end = shown.offset + shown.size + (if (at < tabs.lastIndex) fadePx else 0f) - info.viewportEndOffset
        val by = if (start < 0) start else if (end > 0) end else 0f
        if (by != 0f) { if (animate) state.animateScrollBy(by) else state.scrollBy(by) }
    }
    val fadeStart by animateFloatAsState(if (state.canScrollBackward) 1f else 0f, tween(if (animate) 160 else 0), label = "tabsStart")
    val fadeEnd by animateFloatAsState(if (state.canScrollForward) 1f else 0f, tween(if (animate) 160 else 0), label = "tabsEnd")
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (keys) { FireTabKey("L1", pal, onL1); Spacer(Modifier.width(2.dp)) }
        val shape = RoundedCornerShape(50)
        LazyRow(
            Modifier.weight(1f, fill = false).then(if (maxWidth != null) Modifier.widthIn(max = maxWidth) else Modifier).height(46.dp)
                .fireGlass(pal, shape).clip(shape).fireSideFade({ fadeStart }, { fadeEnd }, FireScrollTabsSpec.FADE),
            state = state,
            contentPadding = PaddingValues(horizontal = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            itemsIndexed(tabs, key = { _, t -> t.id }) { i, t ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (t.lineBefore) Box(Modifier.padding(horizontal = 6.dp).width(1.dp).height(20.dp).background(pal.line))
                    item(i, t, t.id == active)
                }
            }
        }
        if (keys) { Spacer(Modifier.width(2.dp)); FireTabKey("R1", pal, onR1) }
    }
}

/**
 * What one tab of [FireScrollTabs] shows: its name, and its count in the quieter colour. [on] is the open tab (a soft
 * fill, semibold), [focused] the tab with the controller's focus (cream; the app draws the focus around it).
 */
@Composable
fun FireScrollTabLabel(tab: FireScrollTab, on: Boolean, focused: Boolean, pal: FirePal, animate: Boolean = true, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier.height(36.dp).clip(shape)
            .fireFocusFill(focused, pal, shape, animate, if (on) Modifier.background(pal.text.copy(alpha = 0.14f), shape) else Modifier)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(tab.label, style = fireText(15.sp, fireInk(focused, pal.onFocus, pal.text, animate), if (on) FontWeight.SemiBold else FontWeight.Medium), maxLines = 1)
        if (tab.count != null) {
            Spacer(Modifier.width(6.dp))
            BasicText(tab.count.toString(), style = fireText(13.sp, fireInk(focused, pal.onFocusSub, pal.sub, animate), FontWeight.Medium), maxLines = 1)
        }
    }
}


/** The quiet L1 or R1 badge beside a tab row, in a touch area of [FireSpec.HINT_KEY] on each side, as Hearth's. It never takes focus. */
@Composable
private fun FireTabKey(key: String, pal: FirePal, onTap: (() -> Unit)?) {
    Box(Modifier.heightIn(min = FireSpec.HINT_KEY).widthIn(min = FireSpec.HINT_KEY).fireTap(key, onTap), contentAlignment = Alignment.Center) {
        FireHintKey(key, pal, dim = true, size = FireSpec.HINT_KEY_COMPACT)
    }
}
