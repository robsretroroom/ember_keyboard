package app.hearth.ember

import app.hearth.ember.firelight.ember.emberSideFade
import androidx.compose.foundation.border
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.clearAndSetSemantics
import app.hearth.ember.firelight.fireText
import kotlin.math.roundToInt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.hearth.ember.firelight.FireTab
import app.hearth.ember.firelight.FireTabs
import app.hearth.ember.firelight.FireSpec
import app.hearth.ember.firelight.FireHintKey
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.hearth.ember.firelight.FireApp
import app.hearth.ember.firelight.FireButton
import app.hearth.ember.firelight.FireEmberDot
import app.hearth.ember.firelight.FireHint
import app.hearth.ember.firelight.FireHintItem
import app.hearth.ember.firelight.FireIcon
import app.hearth.ember.firelight.FireIcons
import app.hearth.ember.firelight.FireMark
import app.hearth.ember.firelight.FirePal
import app.hearth.ember.firelight.fireCaps
import app.hearth.ember.firelight.FireButtonStyle
import app.hearth.ember.firelight.FireHintRow
import app.hearth.ember.firelight.fireClearOfCamera
import app.hearth.ember.firelight.fireSolid
import app.hearth.ember.firelight.ember.LocalAnim
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.only
import app.hearth.ember.firelight.fireTap
import app.hearth.ember.firelight.ember.EmberKey
import app.hearth.ember.firelight.ember.EmberKeyKind
import app.hearth.ember.firelight.ember.FireEmberKey
import app.hearth.ember.firelight.ember.LocalFire
import app.hearth.ember.firelight.ember.fire
import androidx.compose.foundation.text.BasicText

/** The buttons of the controller, already mapped to Ember's meaning (CONFIRM is A in Hearth's words). */
enum class Pad { UP, DOWN, LEFT, RIGHT, CONFIRM, BACK, X, Y, L1, R1, L2, R2, L3, R3, SELECT, START, SETTINGS, /** The touch button of the slim row: closes the keyboard from any layer. */ CLOSE }

/** A row's height with the 3 around each key: Firelight's keys are 46 high at the normal size, as on the canvas. */
fun keyHeight(size: Int): Dp = when (size) { 0 -> 44.dp; 2 -> 60.dp; else -> 52.dp }

@Composable
fun KeyboardView(kb: Kb, onKey: (Int, Int) -> Unit, onHint: (Pad) -> Unit, onHold: (Int, Int) -> Unit = { _, _ -> }, onAccent: (Int) -> Unit = {}, onRemoveClip: (Int) -> Unit = {}, /** False inside Ember's own screens, which keep clear of the camera themselves. */ camera: Boolean = true) {
    val p = kb.look.pal
    val fp = p.fire()
    val sheet = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    app.hearth.ember.firelight.ember.EmberFireType { CompositionLocalProvider(LocalPal provides p, LocalFire provides fp, LocalAnim provides kb.animate) {
        WithPopups(kb) { BoxWithConstraints(
            Modifier.fillMaxWidth()
                .clip(sheet)
                .background(fp.solid, sheet)
                .drawBehind { drawRect(fp.line, size = Size(size.width, 1.dp.toPx())) }
                // clear of Android's own bar, and on a phone held sideways of the camera
                .then(
                    if (!camera) Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    else Modifier.windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                        .windowInsetsPadding(WindowInsets.navigationBars.exclude(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal)).fireClearOfCamera(),
                ),
            contentAlignment = Alignment.TopCenter,
        ) {
            val narrow = maxWidth < app.hearth.ember.firelight.FireSpec.NARROW
            Column(
                Modifier.widthIn(max = 1000.dp).fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = 11.dp, bottom = if (kb.showHints && !kb.touch) 0.dp else 8.dp),
            ) {
                val rows = kb.rows()
                val h = kb.fitHeight ?: keyHeight(kb.keySize)
                // the buttons on their keys; the bar says what has no key, or no room on it
                val rooms = rememberRooms()
                val across = minOf(this@BoxWithConstraints.maxWidth, 1000.dp) - 20.dp
                val plan = if (kb.badges || kb.showHints && !kb.touch) rooms.plan(kb, kb.layer, kb.focused()?.act is Act.Clip, across, h) else null
                val badges = if (kb.badges) plan?.badges.orEmpty() else emptyMap()
                val pad = kb.layer == Layer.NUMBERS
                val accents = kb.accents
                val emoji = kb.layer == Layer.EMOJI
                val dense = androidx.compose.ui.platform.LocalDensity.current
                if (emoji) EmojiTabs(kb, keys = !kb.touch)
                rows.forEachIndexed { r, keys ->
                    // the emoji show three rows of the group and the bottom row; the rest scroll with the focus
                    val shown = !emoji || r == rows.lastIndex || r in kb.emojiTop until kb.emojiTop + EMOJI_VISIBLE
                    // a group shorter than three rows keeps the keyboard's height
                    if (emoji && r == rows.lastIndex) for (gone in maxOf(0, rows.size - 1 - kb.emojiTop) until EMOJI_VISIBLE) Spacer(Modifier.height(with(dense) { kb.rowPixels(kb.layer, r, gone, h, dense).toDp() }))
                    // the edit tools and the number pad have four rows; they share the height of the five letter rows, as the emoji do with their tabs, so the keyboard never jumps
                    val at = if (!emoji) r else if (r == rows.lastIndex) EMOJI_VISIBLE else r - kb.emojiTop
                    val rowH = with(dense) { kb.rowPixels(kb.layer, r, at, h, dense).toDp() }
                    // the accents of the held letter take the place of the number row. Written as if/else: a jump out of
                    // this loop (return@forEachIndexed) makes Compose crash when the row appears or goes away.
                    if (r == 0 && accents != null) key("accents") {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                            accents.forEachIndexed { i, v ->
                                FireKeyCap(K(v, Act.Text(v), 1f, null, KStyle.Normal), i == kb.accentIndex, rowH, Modifier.widthIn(min = 44.dp, max = 64.dp).weight(1f, fill = false)) { onAccent(i) }
                            }
                        }
                    } else if (shown) key(r) {
                    Row(
                        (if (pad) Modifier.widthIn(max = NUMBERS_WIDTH) else Modifier).fillMaxWidth().align(Alignment.CenterHorizontally)
                            // a finger scrolls the emoji up and down
                            .then(if (emoji && r < rows.lastIndex) Modifier.emojiDrag(kb, kb.rowHeight(Layer.EMOJI, 0, h)) else Modifier),
                    ) {
                        keys.forEachIndexed { c, k ->
                            if (k.act == null && k.label.isNotEmpty()) QuietLine(k.label, rowH, Modifier.weight(k.w))
                            else if (k.act == null) Spacer(Modifier.weight(k.w))
                            else if (k.act is Act.Clip && kb.clipRows > 0) ClipKey(k, r == kb.row && c == kb.col, rowH, Modifier.weight(k.w), { onKey(r, c) }) { onRemoveClip(k.act.index) }
                            else FireKeyCap(
                                k, accents == null && r == kb.row && c == kb.col, rowH, Modifier.weight(k.w),
                                small = kb.narrow && kb.layer == Layer.EDIT, usual = kb.narrow,
                                onHold = if (accentsOf(k.label) != null) ({ onHold(r, c) }) else null,
                                popups = if (!emoji && k.hasPopup) kb else null,
                                badge = badges[r to c],
                            ) { onKey(r, c) }
                        }
                    }
                    }
                }
                if (kb.showHints) { if (kb.touch) SlimRow(onHint) else if (plan != null) {
                    val bar = if (!narrow) emptyList() else rooms.lines(kb, plan.bar, across)
                    HintBar(kb, plan.bar, bar, if (narrow) rooms.rows(kb, across, h) else 0, onHint)
                } }
            }
        } }
    }
}
}

/** Words in an empty place between the keys ([CLIPS_EMPTY]). More than one line reaches into the rows above and below, which are empty there too. */
@Composable
private fun QuietLine(text: String, height: Dp, modifier: Modifier) {
    Box(modifier.height(height).wrapContentHeight(unbounded = true).padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
        BasicText(text, style = fireText(app.hearth.ember.firelight.FireType.SMALL, LocalFire.current.sub).copy(textAlign = androidx.compose.ui.text.style.TextAlign.Center))
    }
}

/** A popup's height above a key [key] high: 14 more than the key, never under 60, so it is larger than the key at every key size. */
private fun popupHeight(key: Dp): Dp = maxOf(key + 14.dp, 60.dp)

/** Between a popup and its key, and between a popup and the keyboard's sides. */
private val POPUP_GAP = 6.dp

/** Where the popups are measured from: the view with the keyboard and the clear strip above it. */
private val LocalPopupRoot = androidx.compose.runtime.staticCompositionLocalOf<() -> androidx.compose.ui.layout.LayoutCoordinates?> { { null } }

/**
 * The [keyboard] and the key popups over it. Where popups may show, a clear strip above the keyboard gives those of the top
 * row their room; it is there the whole time, so nothing moves when one comes. EmberIme tells Android that the keyboard
 * starts under it, so the app behind keeps its place and its touches. The strip never takes height from the keys.
 */
@Composable
private fun WithPopups(kb: Kb, keyboard: @Composable () -> Unit) {
    var root by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
    // the highest popup is the number pad's; its key lies 14 below the keyboard's edge, and 8 stay free over it for its shadow
    val wanted = if (kb.popupsHere) popupHeight((keyHeight(kb.keySize) * 5) / 4 - 6.dp) + POPUP_GAP - 14.dp + 8.dp else 0.dp
    CompositionLocalProvider(LocalPopupRoot provides { root }) {
        androidx.compose.ui.layout.Layout(
            { Box { keyboard() }; Popups(kb) },
            Modifier.onGloballyPositioned { root = it },
        ) { parts, limits ->
            val keys = parts[0].measure(limits.copy(minHeight = 0))
            val strip = if (limits.hasBoundedHeight) wanted.roundToPx().coerceAtMost(limits.maxHeight - keys.height).coerceAtLeast(0) else wanted.roundToPx()
            kb.strip = strip
            val over = parts[1].measure(androidx.compose.ui.unit.Constraints.fixed(keys.width, keys.height + strip))
            layout(keys.width, keys.height + strip) {
                keys.place(0, strip)
                over.place(0, 0)
            }
        }
    }
}

/** The letters under a finger, each larger above its key: a lighter surface with a thin accent edge, never the focus' light. It takes no touches and no focus. */
@Composable
private fun Popups(kb: Kb) {
    val fp = LocalFire.current
    val shape = RoundedCornerShape(12.dp)
    val fill = if (fp.isDark) app.hearth.ember.firelight.fireMix(fp.solid, fp.text, 0.25f) else fp.solid
    androidx.compose.ui.layout.Layout({
        // the accents of a held letter take its place
        if (kb.popupsHere && kb.accents == null) kb.pressed.forEach { press ->
            Box(
                Modifier.layoutId(press).shadow(6.dp, shape).background(fill, shape).border(1.dp, fp.accent, shape)
                    // the key itself is read out; this only repeats it
                    .clearAndSetSemantics { },
                contentAlignment = Alignment.Center,
            ) { BasicText(press.label, style = fireText(32.sp, fp.text, androidx.compose.ui.text.font.FontWeight.SemiBold), maxLines = 1) }
        }
    }) { parts, limits ->
        val gap = POPUP_GAP.roundToPx()
        val placed = parts.map { part ->
            val key = (part.layoutId as Press).key
            val w = (key.width.toDp() + 8.dp).coerceIn(54.dp, 84.dp).roundToPx()
            val h = popupHeight(key.height.toDp()).roundToPx()
            val x = (key.center.x - w / 2f).roundToInt().coerceAtMost(limits.maxWidth - gap - w).coerceAtLeast(gap)
            val y = (key.top.roundToInt() - gap - h).coerceAtLeast(0)
            Triple(part.measure(androidx.compose.ui.unit.Constraints.fixed(w, h)), x, y)
        }
        layout(limits.maxWidth, limits.maxHeight) { placed.forEach { (part, x, y) -> part.place(x, y) } }
    }
}

/** The bar under the keys: what has no badge on a key ([says]; on a narrow screen in [lines], of which [rows] have their room the whole time). */
@Composable
private fun HintBar(kb: Kb, says: List<Said>, lines: List<List<Said>>, rows: Int, onHint: (Pad) -> Unit) {
    val fp = LocalFire.current
    val l = kb.look
    val narrow = rows > 0
    if (kb.accents != null) {
        Row(Modifier.fillMaxWidth().height(if (narrow) 32.dp * rows + 6.dp else 38.dp).padding(horizontal = 6.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            Hint("D-pad", "Choose", compact = true) { }
            Spacer(Modifier.size(6.dp))
            Hint(l.letter(Pad.CONFIRM), "Type", compact = true) { onHint(Pad.CONFIRM) }
            Spacer(Modifier.size(6.dp))
            Hint(l.letter(Pad.BACK), "Cancel", compact = true) { onHint(Pad.BACK) }
        }
        return
    }
    if (narrow) {
        Column(Modifier.fillMaxWidth().height(32.dp * rows + 6.dp).padding(start = 6.dp, end = 6.dp, top = 2.dp, bottom = 4.dp)) {
            Row(Modifier.fillMaxWidth().height(32.dp), verticalAlignment = Alignment.CenterVertically) {
                SettingsGear(onHint)
                Spacer(Modifier.size(8.dp))
                Hints(lines.first(), l, Modifier.weight(1f), onHint)
            }
            for (line in lines.drop(1)) Hints(line, l, Modifier.fillMaxWidth().height(32.dp), onHint)
        }
        return
    }
    val edit = kb.layer == Layer.EDIT
    Row(Modifier.fillMaxWidth().height(38.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        FireMark(FireApp.Ember, fp, 24.dp, label = null)
        Spacer(Modifier.size(8.dp))
        SettingsGear(onHint)
        Spacer(Modifier.size(8.dp))
        Row(
            Modifier.height(28.dp).fireSolid(fp, RoundedCornerShape(50)).padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (kb.password) EIcon(Ic.Lock, fp.accent, 13.dp) else FireEmberDot(true, fp, size = 6.dp)
            val chip = when {
                kb.password -> "PASSWORD"
                kb.layer == Layer.NUMBERS -> "NUMBERS"
                kb.layer == Layer.SYMBOLS -> "SYMBOLS"
                kb.layer == Layer.MORE -> "MORE SYMBOLS"
                kb.layer == Layer.EMOJI -> "EMOJI"
                edit -> if (kb.selecting) "EDIT TOOLS · SELECTING" else "EDIT TOOLS"
                else -> "LETTERS"
            }
            BasicText(chip, style = fireCaps(fp.text).copy(fontSize = 11.sp), maxLines = 1)
        }
        // the gaps close first, then a hint goes that isn't needed most (the kit's row)
        Box(Modifier.weight(1f).padding(start = 8.dp), contentAlignment = Alignment.CenterEnd) {
            FireHintRow(says.map { FireHint(l.printed(it.pad), it.label, it.pad.priority) { onHint(it.pad) } }, spacing = 14.dp, least = 4.dp) { Hint(it.key, it.label, tight = says.size > 6, compact = true, onClick = it.onClick) }
        }
    }
}

/** Ember's settings, by touch; with the controller they are in the edit tools (Select). */
@Composable
private fun SettingsGear(onHint: (Pad) -> Unit, size: Dp = 34.dp) {
    val fp = LocalFire.current
    Box(Modifier.size(size).tap { onHint(Pad.SETTINGS) }, contentAlignment = Alignment.Center) { FireIcon(FireIcons.sliders, fp.sub.copy(alpha = 0.8f), size = 18.dp, stroke = 2f, label = "Ember settings") }
}

/** In place of the hints on a narrow screen without a controller: Ember's settings, and Close, which a finger has no other button for. */
@Composable
private fun SlimRow(onHint: (Pad) -> Unit) {
    Row(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        SettingsGear(onHint, 48.dp)
        Spacer(Modifier.weight(1f))
        // the whole height of the row can be touched
        Box(Modifier.height(48.dp).tap { onHint(Pad.CLOSE) }, contentAlignment = Alignment.Center) {
            FireButton("Close", LocalFire.current, false, style = FireButtonStyle.Solid, icon = FireIcons.down, height = 36.dp)
        }
    }
}

/**
 * An entry of the clipboard on a narrow screen: a tap pastes it, a tap on its X (44 wide and as high as the key) removes it.
 * The X is for a finger alone; the controller stops on the entry and has its own button for it.
 */
@Composable
private fun ClipKey(k: K, focused: Boolean, height: Dp, modifier: Modifier, onPaste: () -> Unit, onRemove: () -> Unit) {
    val fp = LocalFire.current
    Box(modifier) {
        FireKeyCap(k, focused, height, Modifier.fillMaxWidth(), endRoom = 38.dp, onClick = onPaste)
        // the kit lifts the focused key above its neighbours: the X stays above it, or a tap on it would paste
        Box(Modifier.zIndex(2f).align(Alignment.CenterEnd).width(44.dp).height(height).tap(onRemove), contentAlignment = Alignment.Center) {
            FireIcon(FireIcons.close, if (focused) fp.onFocusSub else fp.sub, size = 14.dp, stroke = 2.6f, label = "Remove ${k.label}")
        }
    }
}

/** One row of a narrow bar: at its right end, closer together where they have to be. */
@Composable
private fun Hints(hints: List<Said>, look: Look, modifier: Modifier, onHint: (Pad) -> Unit) {
    androidx.compose.ui.layout.Layout({ hints.forEach { Hint(look.printed(it.pad), it.label, tight = true, compact = true) { onHint(it.pad) } } }, modifier) { parts, c ->
        val all = parts.map { it.measure(androidx.compose.ui.unit.Constraints(maxHeight = c.maxHeight)) }
        val keep = all.indices.toMutableList()
        fun free() = c.maxWidth - keep.sumOf { all[it].width }
        // where they don't fit, the one that is needed least goes, as in every bar
        while (keep.size > 1 && free() < 6.dp.roundToPx() * (keep.size - 1)) {
            val least = keep.maxByOrNull { hints[it].pad.priority } ?: break
            if (hints[least].pad.priority == 0) break
            keep.remove(least)
        }
        layout(c.maxWidth, c.maxHeight) {
            val gap = if (keep.size < 2) 0f else (free().toFloat() / (keep.size - 1)).coerceAtMost(14.dp.toPx())
            var x = free() - gap * (keep.size - 1)
            keep.forEach { i -> all[i].place(x.roundToInt(), (c.maxHeight - all[i].height) / 2); x += all[i].width + gap }
        }
    }
}

/** The order in which hints leave a full bar: the kit's firePriority, by what a button does. */
private val Pad.priority: Int get() = app.hearth.ember.firelight.firePriority(when (this) { Pad.CONFIRM -> "A"; Pad.BACK -> "B"; Pad.START -> "Start"; Pad.SELECT -> "Select"; else -> name })


/**
 * A key in Firelight: the kit's key ([FireEmberKey]) with Ember's own touch handling (tap, hold, repeating delete) and
 * its icons. [focused] comes from Ember's own row and column, as before. [popups]: the key has a popup under a finger.
 */
@Composable
fun FireKeyCap(k: K, focused: Boolean, height: Dp, modifier: Modifier = Modifier, small: Boolean = false, endRoom: Dp = 0.dp, usual: Boolean = false, onHold: (() -> Unit)? = null, popups: Kb? = null, badge: app.hearth.ember.firelight.ember.EmberBadge? = null, onClick: () -> Unit) {
    val fp = LocalFire.current
    var place by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
    var press by remember { mutableStateOf<Press?>(null) }
    val root = LocalPopupRoot.current
    val kind = when (k.style) { KStyle.On, KStyle.Accent -> EmberKeyKind.Enter; KStyle.Mod -> EmberKeyKind.Mod; else -> EmberKeyKind.Letter }
    val touch = when {
        k.act == Act.Delete -> Modifier.holdTap(onClick)
        popups != null -> Modifier.onGloballyPositioned { place = it }.tapLetter({ down ->
            press?.let { popups.pressed.remove(it) }
            press = null
            val at = place
            val from = root()
            if (down && popups.popupsHere && at?.isAttached == true && from?.isAttached == true) press = Press(k.label, from.localBoundingBoxOf(at)).also { popups.pressed += it }
        }, onClick, onHold)
        onHold != null -> Modifier.tapOrHold(onClick, onHold)
        else -> Modifier.tap(onClick)
    }
    // an entry of the clipboard on a wide screen: its time stands whole behind the text
    val timed = k.act is Act.Clip && endRoom == 0.dp && CLIP_TIME in k.label
    FireEmberKey(
        EmberKey(if (timed) k.label.substringBeforeLast(CLIP_TIME) else k.label, k.w, kind, k.description),
        fp, focused,
        modifier.padding(3.dp).then(touch),
        height = height - 6.dp,
        // small: the label alone, on a key too narrow for both
        icon = k.icon?.takeIf { !small || k.label.isEmpty() }?.let { ic -> { c -> EIcon(ic, c, KEY_ICON) } },
        small = small, endRoom = endRoom, usual = usual, animate = LocalAnim.current, badge = badge,
        tail = if (timed) "\u00B7  " + k.label.substringAfterLast(CLIP_TIME) else null,
    )
}

/** Between the text of an entry of the clipboard and its time, see EmberIme. */
private const val CLIP_TIME = "  \u00B7  "

/** The emoji groups as tabs: L2 and R2 at the ends (they can be tapped), each tab tapped to open it. Never a controller stop. */
@Composable
private fun EmojiTabs(kb: Kb, keys: Boolean) {
    val fp = LocalFire.current
    val scroll = rememberScrollState()
    val animate = app.hearth.ember.firelight.ember.LocalAnim.current
    LaunchedEffect(kb.emojiGroup, scroll.maxValue) {
        if (scroll.maxValue in 1 until Int.MAX_VALUE && kb.emojiGroups.size > 1) {
            val to = scroll.maxValue * kb.emojiGroup / (kb.emojiGroups.size - 1)
            if (animate) scroll.animateScrollTo(to) else scroll.scrollTo(to)
        }
    }
    Row(Modifier.fillMaxWidth().height(EMOJI_TABS).padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (keys) FireHintKey("L2", fp, dim = true, onTap = { kb.emojiTab(kb.emojiGroup - 1) }, size = FireSpec.HINT_KEY_COMPACT)
        Box(Modifier.weight(1f, fill = false).clip(RoundedCornerShape(50)).emberSideFade(scroll).horizontalScroll(scroll)) {
            // solid, as everything in the keyboard: the kit draws its tabs on the palette's glass
            FireTabs(kb.emojiGroups.map { FireTab(it.first) }, kb.emojiGroup, fp.copy(glass = fp.solid), focused = false, keys = false, animate = animate, tabModifier = { i ->
                Modifier.pointerInput(i) { detectTapGestures { kb.emojiTab(i) } }
            })
        }
        if (keys) FireHintKey("R2", fp, dim = true, onTap = { kb.emojiTab(kb.emojiGroup + 1) }, size = FireSpec.HINT_KEY_COMPACT)
    }
}

/** A drag up or down over the emoji scrolls them a row for each key's height. */
private fun Modifier.emojiDrag(kb: Kb, row: Dp): Modifier = pointerInput(kb) {
    var moved = 0f
    detectVerticalDragGestures(onDragStart = { moved = 0f }) { _, dy ->
        moved += dy
        val step = row.toPx()
        while (moved <= -step) { kb.emojiScroll(1); moved += step }
        while (moved >= step) { kb.emojiScroll(-1); moved -= step }
    }
}
