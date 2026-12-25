@file:OptIn(ExperimentalFoundationApi::class)

package app.hearth.ember

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.composed
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.RowScope
import app.hearth.ember.firelight.*
import app.hearth.ember.firelight.ember.*

@Composable
fun EmberApp(a: SettingsActivity) {
    val look = a.look
    SideEffect { a.colorBars(look.pal) }
    // Firelight: the palette, the type and the warm room behind every screen (Ember has no artwork, and never uses glass's blur)
    ProvideFire(look.pal) {
        FireBackdrop(LocalFire.current) {
            Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                val step = a.step
                if (step != null) key(step) { SetupScreen(a, step) } else SettingsScreen(a)
                if (a.licences) LicencesPopup(a)
            }
        }
    }
}

// ---------------------------------------------------------------- building blocks

/**
 * When this element or anything inside it gets the controller focus, scroll it fully into view with a margin,
 * so the focus ring is never cut off. onFocus runs too (the first element of a list scrolls the list to its top).
 */
fun Modifier.reveal(onFocus: () -> Unit = {}): Modifier = composed {
    val req = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    var size by remember { mutableStateOf(IntSize.Zero) }
    val m = with(LocalDensity.current) { 14.dp.toPx() }
    this.bringIntoViewRequester(req).onSizeChanged { size = it }.onFocusChanged {
        if (it.hasFocus) {
            onFocus()
            scope.launch { runCatching { req.bringIntoView(Rect(-m, -m, size.width + m, size.height + m)) } }
        }
    }
}

/** Which end of a settings list a row is: its first focus stop scrolls the list to the very top, its last to the very bottom (FireScrollEnds). */
enum class ListEnd { None, First, Last }

/** The scroll of the settings page being shown, for [ListEnd]. */
val LocalPageScroll = androidx.compose.runtime.staticCompositionLocalOf<ScrollState?> { null }

/**
 * A focusable surface. Focus, clicks and scrolling into view are Ember's own and stay as they were; what it draws is
 * Firelight's ([fireItem]): Dense focus for rows, keys and buttons, Grow for cards. With [plain] it draws nothing and the
 * kit part inside draws itself, reading [LocalItemFocused]. On the cream of focus the content reads a dark palette.
 */
@Composable
fun FocusBox(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(12.dp),
    bg: Color = LocalPal.current.surface,
    elevated: Boolean = true,
    enabled: Boolean = true,
    focusRequester: FocusRequester? = null,
    reveal: Boolean = true,
    onFocus: () -> Unit = {},
    plain: Boolean = false,
    kind: FireFocusKind = FireFocusKind.Dense,
    radius: Dp = 12.dp,
    end: ListEnd = ListEnd.None,
    content: @Composable BoxScope.() -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val p = LocalPal.current
    val fp = LocalFire.current
    val animate = LocalAnim.current
    val share = fireFocusShare(focused && !plain, animate)
    // the ends of a list scroll it all the way (the kit's FireScrollEnds), in place of only bringing the row into view
    val scroll = LocalPageScroll.current
    if (end != ListEnd.None && scroll != null) FireScrollEnds(focused, end == ListEnd.First, end == ListEnd.Last, scroll, animate)
    val ends = end != ListEnd.None && scroll != null
    Box(
        modifier
            .then(if (reveal && !ends) Modifier.reveal(onFocus) else if (ends) Modifier.onFocusChanged { if (it.hasFocus) onFocus() } else Modifier)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged { focused = it.isFocused }
            .then(if (plain) Modifier else Modifier.fireItem(focused, kind, radius, if (bg == Color.Transparent) FireSurface.None else FireSurface.Solid, animate))
            .clickable(enabled = enabled, interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
    ) {
        CompositionLocalProvider(LocalItemFocused provides focused, LocalPal provides p.onFocus(fp, share)) { content() }
    }
}

/**
 * A screen's title as Hearth's header has it (the kit's [FireScreenTitle]): the round back button, [title] in the serif
 * and [sub] beside it. The back button is a focus stop as in Hearth (A on it goes back, as B does); [canFocus] false
 * keeps the controller off it (while a page is swapped, or where A and B are answers).
 */
@Composable
fun EmberTitle(title: String, sub: String?, canFocus: Boolean = true, onBack: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    FireScreenTitle(
        title, LocalFire.current, sub = sub, onBack = onBack, backFocused = focused, animate = LocalAnim.current,
        backModifier = Modifier
            .focusProperties { this.canFocus = canFocus }
            .onFocusChanged { focused = it.isFocused }
            .onKeyEvent { e ->
                // the confirm button arrives as the centre of the D-pad (SettingsActivity.dispatchKeyEvent)
                if (e.key == Key.DirectionCenter || e.key == Key.Enter || e.key == Key.NumPadEnter) {
                    if (e.type == KeyEventType.KeyUp) onBack()
                    true
                } else false
            }
            .focusable(),
    )
}

/** A button: the kit's pill ([FireButton]); [primary] is the page's main action. Ember's FocusBox keeps its focus and click. */
@Composable
fun Pill(label: String, primary: Boolean = false, enabled: Boolean = true, focusRequester: FocusRequester? = null, onFocus: () -> Unit = {}, canFocus: Boolean = true, onClick: () -> Unit) {
    FocusBox(
        // a button for a finger alone (the setup's Back: B does it on the controller) never takes the controller's focus
        onClick, Modifier.focusProperties { this.canFocus = canFocus }.alpha(if (enabled) 1f else 0.5f), RoundedCornerShape(50),
        enabled = enabled, focusRequester = focusRequester, reveal = false, onFocus = onFocus, plain = true,
    ) {
        FireButton(label, LocalFire.current, LocalItemFocused.current, style = if (primary) FireButtonStyle.Primary else FireButtonStyle.Glass, animate = LocalAnim.current, height = 42.dp)
    }
}

@Composable
fun RowText(title: String, desc: String?, modifier: Modifier = Modifier) {
    val p = LocalPal.current
    Column(modifier) {
        T(title, size = 15.sp, weight = FontWeight.SemiBold)
        if (!desc.isNullOrEmpty()) T(desc, size = 13.sp, color = p.sub, lineHeight = 18.sp)
    }
}

/** Where a settings page shows what the focused row does ("About this setting"); null where there is no room for it. */
val LocalAbout = androidx.compose.runtime.staticCompositionLocalOf<((String, String?) -> Unit)?> { null }

/** One setting as the kit draws it ([FireSettingRow]), in Ember's FocusBox. */
@Composable
private fun SettingRow(
    title: String, desc: String?, onClick: () -> Unit, focusRequester: FocusRequester?, onFocus: () -> Unit, locked: Boolean = false,
    end: ListEnd = ListEnd.None, right: @Composable RowScope.(Boolean) -> Unit,
) {
    val about = LocalAbout.current
    // a locked row ("Set in Hearth") stays a focus stop, greyed, and A does nothing there
    FocusBox(
        { if (!locked) onClick() }, Modifier.fillMaxWidth(), focusRequester = focusRequester,
        onFocus = { about?.invoke(title, desc); onFocus() }, plain = true, end = end,
    ) {
        val focused = LocalItemFocused.current
        FireSettingRow(title, LocalFire.current, focused, sub = desc?.takeIf { it.isNotEmpty() }, animate = LocalAnim.current, locked = locked) { right(focused) }
    }
}

@Composable
fun ToggleRow(title: String, desc: String?, on: Boolean, focusRequester: FocusRequester? = null, onFocus: () -> Unit = {}, end: ListEnd = ListEnd.None, onChange: (Boolean) -> Unit) {
    SettingRow(title, desc, { onChange(!on) }, focusRequester, onFocus, end = end) { focused -> FireSwitch(on, LocalFire.current, onFocusFill = focused) }
}

@Composable
fun ActionRow(title: String, desc: String?, focusRequester: FocusRequester? = null, onFocus: () -> Unit = {}, locked: Boolean = false, value: String = "", end: ListEnd = ListEnd.None, onClick: () -> Unit) {
    SettingRow(title, desc, onClick, focusRequester, onFocus, locked, end) { focused -> FireSettingValue(value, LocalFire.current, focused, animate = LocalAnim.current) }
}

/** A row of plain information. It can still be focused, so the controller reaches every part of a list. */
@Composable
fun InfoRow(title: String, desc: String?, focusRequester: FocusRequester? = null, onFocus: () -> Unit = {}, end: ListEnd = ListEnd.None) {
    SettingRow(title, desc, {}, focusRequester, onFocus, end = end) { }
}

/** A row with a choice of a few options; each option is its own focus stop, as before. The chosen one is lit; focus is Dense. */
@Composable
fun SegRow(title: String, desc: String?, options: List<String>, selected: Int, enabled: Boolean = true, focusRequester: FocusRequester? = null, onFocus: () -> Unit = {}, end: ListEnd = ListEnd.None, onSelect: (Int) -> Unit) {
    if (!enabled) {
        // set elsewhere (in Hearth): one greyed row with the value, still a focus stop
        SettingRow(title, desc, {}, focusRequester, onFocus, locked = true, end = end) { focused ->
            FireSettingValue(options.getOrElse(selected) { "" }, LocalFire.current, focused, animate = LocalAnim.current)
        }
        return
    }
    val fp = LocalFire.current
    val about = LocalAbout.current
    Box(Modifier.reveal { about?.invoke(title, desc); onFocus() }.fillMaxWidth().alpha(if (enabled) 1f else 0.6f)) {
        FireSettingRow(title, fp, false, sub = desc, animate = LocalAnim.current) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                options.forEachIndexed { i, o ->
                    val on = i == selected
                    FocusBox(
                        { onSelect(i) }, Modifier.height(34.dp), RoundedCornerShape(50), bg = Color.Transparent,
                        enabled = enabled, focusRequester = if (i == 0) focusRequester else null, reveal = false, radius = 17.dp, plain = true,
                        end = if (i == 0 && end == ListEnd.First) end else if (i == options.lastIndex && end == ListEnd.Last) end else ListEnd.None,
                    ) {
                        val focused = LocalItemFocused.current
                        val shape = RoundedCornerShape(50)
                        Box(
                            Modifier.height(34.dp).fireFocus(focused, FireFocusKind.Dense, 17.dp, fp, LocalAnim.current).clip(shape)
                                .fireFocusFill(focused, fp, shape, LocalAnim.current, if (on) Modifier.background(fp.text.copy(alpha = 0.14f), shape) else Modifier)
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                if (on) FireEmberDot(true, fp, size = 6.dp)
                                T(o, size = 13.sp, weight = FontWeight.SemiBold, color = fireInk(focused, fp.onFocus, if (on) fp.text else fp.sub, LocalAnim.current), maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

fun hint(key: String, label: String, action: (() -> Unit)? = null): Triple<String, String, (() -> Unit)?> = Triple(key, label, action)

/** The bottom bar: the kit's ([FireBottomBar]). Every hint can be tapped; the controller never stops on one. */
@Composable
fun HintBar(hints: List<Triple<String, String, (() -> Unit)?>>, side: Dp = 28.dp) {
    // on a narrow bar hints give way by their role, not by the printed letter (which may be swapped): the first (confirm)
    // and Start stay, the page keys go first
    FireBottomBar(
        LocalFire.current,
        hints.mapIndexed { i, (k, l, action) -> FireHint(k, l, if (i == 0 || k == "Start") 0 else if (k.startsWith("L1")) 4 else 3, action) },
        side = side,
    )
}

// ---------------------------------------------------------------- settings

/** The six cards of the first page, in order: Ember's three, then the three every app has. Each opens its page. */
val settingsCards: List<FireCardSpec> = EmberSettingsCards + FireSettingsBottomRow.zip(
    // the shared three, with what Ember really has under each (it has no backup, updates or controller list)
    listOf("Theme, accent, key size, vibration, key click", "Confirm button, moving, the stick and the triggers", "Version, privacy, licences, keyboards"),
) { card, sub -> card.copy(sub = sub) }

/** Ember's settings: the cards first; A opens one, B goes back to them, L1 and R1 switch pages. */
@Composable
private fun SettingsScreen(a: SettingsActivity) {
    BackHandler(enabled = a.detail) { a.parkFocus(); a.detail = false }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val side = if (maxWidth >= 600.dp) 28.dp else 16.dp
        val wide = maxWidth >= 800.dp
        val width = maxWidth
        Column(Modifier.fillMaxSize()) {
            val fp = LocalFire.current
            val page = a.tab.coerceIn(0, settingsCards.lastIndex)
            // Hearth's header (the kit's FireScreenTitle): the back button, a focus stop as Hearth's, then "Settings" on the
            // cards, the page's name with "Settings" beside it on a page. No clock: Ember keeps Android's status bar.
            // The back button is shut while a page is swapped, so the focus can't land on it on the way.
            FireHeader(side = side) {
                EmberTitle(if (a.detail) settingsCards[page].title else "Settings", if (a.detail) "Settings" else null, canFocus = !a.parking) {
                    a.onBackPressedDispatcher.onBackPressed()
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                // the unseen place for the focus while a page is swapped (see SettingsActivity.parkFocus); in this box it takes no room
                Box(Modifier.size(1.dp).focusProperties { canFocus = a.parking }.focusRequester(a.focusPark).focusable())
                val ours = remember(a.tick) { a.enabled() && a.selected() }
                when {
                    a.detail -> key(page) { SettingsPage(a, page, side, wide) }
                    !ours && !a.settingsAnyway -> NotYourKeyboard(a)
                    else -> SettingsHome(a, page, side, width)
                }
            }
            val l = a.look
            val pages = { a.parkFocus(); a.tab = (page + 1) % settingsCards.size; a.detail = true }
            HintBar(
                listOf(
                    hint(l.letter(Pad.CONFIRM), if (a.detail) "Select" else "Open"),
                    hint(l.letter(Pad.BACK), "Back") { a.onBackPressedDispatcher.onBackPressed() },
                    hint("L1/R1", "Page", pages),
                ),
                side,
            )
        }
    }
}

/** The first page: one card per page, the one last opened focused. */
@Composable
private fun SettingsHome(a: SettingsActivity, page: Int, side: Dp, width: Dp) {
    val fp = LocalFire.current
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
    val columns = if (width >= FireSettingsHomeSpec.WIDE) 3 else 2
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = side, vertical = FireSpec.EDGE),
        verticalArrangement = Arrangement.spacedBy(FireSpec.GAP),
    ) {
        settingsCards.indices.chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
                row.forEach { i ->
                    FocusBox(
                        { a.parkFocus(); a.tab = i; a.detail = true }, Modifier.weight(1f).height(FireSettingsHomeSpec.CARD_HEIGHT), RoundedCornerShape(FireSpec.TILE_RADIUS),
                        focusRequester = if (i == page) first else null, plain = true,
                    ) {
                        FireCard(settingsCards[i], fp, LocalItemFocused.current, Modifier.fillMaxSize(), LocalAnim.current)
                    }
                }
                // a last row that is not full keeps the cards' width
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** One page: the pages as tabs (tapped, or L1 and R1), the settings in a glass panel, and what the focused one does beside them. */
@Composable
private fun SettingsPage(a: SettingsActivity, page: Int, side: Dp, wide: Boolean) {
    val fp = LocalFire.current
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
    var about by remember { mutableStateOf<Pair<String, String?>?>(null) }
    Column(Modifier.fillMaxSize()) {
        val tabs = rememberScrollState()
        LaunchedEffect(page, tabs.maxValue) { if (tabs.maxValue in 1 until Int.MAX_VALUE) tabs.animateScrollTo(tabs.maxValue * page / settingsCards.lastIndex) }
        val go = { d: Int -> a.parkFocus(); a.tab = (page + d + settingsCards.size) % settingsCards.size }
        Row(Modifier.fillMaxWidth().padding(horizontal = side), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FireHintKey("L1", fp, dim = true, onTap = { go(-1) }, size = FireSpec.HINT_KEY_COMPACT)
            Box(Modifier.weight(1f, fill = false).clip(RoundedCornerShape(50)).horizontalScroll(tabs)) {
                FireTabs(fireSettingsTabs(EmberSettingsCards), fireSettingsTabIndex(page, EmberSettingsCards.size), fp, focused = false, keys = false, animate = LocalAnim.current, tabModifier = { t ->
                    val target = if (t < EmberSettingsCards.size) t else t - 1
                    Modifier.pointerInput(target) { detectTapGestures { a.parkFocus(); a.tab = target } }
                })
            }
            FireHintKey("R1", fp, dim = true, onTap = { go(1) }, size = FireSpec.HINT_KEY_COMPACT)
        }
        Row(Modifier.weight(1f).fillMaxWidth().padding(start = side, end = side, top = 10.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
            val shape = RoundedCornerShape(FireSpec.TILE_RADIUS)
            val scroll = remember { ScrollState(0) }
            CompositionLocalProvider(LocalAbout provides if (wide) ({ t, d -> about = t to d }) else null, LocalPageScroll provides scroll) {
                Column(
                    Modifier.weight(1f).fillMaxHeight().fireGlass(fp, shape).clip(shape).emberEdgeFade(scroll).verticalScroll(scroll)
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    when (page) {
                        0 -> TypingTab(a, first)
                        1 -> TryTab(a, first)
                        2 -> HearthTab(a, first)
                        3 -> LookTab(a, first)
                        4 -> ControllerTab(a, first)
                        else -> AboutTab(a, first)
                    }
                }
            }
            if (wide) {
                val now = about
                FireAboutPanel(now?.first ?: settingsCards[page].title, now?.second ?: settingsCards[page].sub, fp, Modifier.width(244.dp))
            }
        }
    }
}

/**
 * Shown in place of the cards while another keyboard is chosen or Ember is off: the kit's empty screen, with the button
 * that fixes it (focused) and one that shows the settings anyway. The settings are kept either way.
 */
@Composable
private fun NotYourKeyboard(a: SettingsActivity) {
    val fp = LocalFire.current
    val on = remember(a.tick) { a.enabled() }
    val fix = remember { FocusRequester() }
    LaunchedEffect(on) { runCatching { fix.requestFocus() } }
    FireStateScreen(
        if (on) "Ember is not your keyboard right now" else "Ember is turned off",
        if (on) "Another keyboard is chosen. Choose Ember again to type with it; your settings are kept."
        else "Turn it on in Android’s keyboard list. Your settings are kept.",
        fp,
        mark = { FireDimMark(FireApp.Ember, fp) },
    ) {
        if (on) Pill("Choose keyboard", primary = true, focusRequester = fix) { a.showPicker() }
        else Pill("Open keyboard list", primary = true, focusRequester = fix) { a.openKeyboardSettings() }
        Pill("Show the settings") { a.settingsAnyway = true }
    }
}

/** A group's name above its rows, in small capitals. */
@Composable
private fun Group(label: String) = FireSettingGroup(label, LocalFire.current)

/** A row of keys at the chosen size and in the colours of the theme. */
@Composable
private fun Preview(keySize: Int) {
    val p = LocalPal.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)) {
        val keys = listOf(K("", Act.Shift, 1.4f, Ic.Shift, KStyle.Mod)) + "asdfghjk".map { K(it.toString(), Act.Space) } + K("Go", Act.Enter, 2f, null, KStyle.Accent)
        keys.forEachIndexed { i, k -> FireKeyCap(k, i == 5, keyHeight(keySize), Modifier.weight(k.w)) {} }
    }
}

/** Under a Hearth switch that is on, when Hearth does not answer. */
private fun noHearth(what: String) =
    if (HearthTheme.installed) "Update Hearth to use this. It needs version 0.2.0 or newer." else "Hearth not found. Choosing $what below turns this off."

@Composable
private fun LookTab(a: SettingsActivity, first: FocusRequester) {
    // the settings live outside Compose, and Compose skips a page whose inputs did not change: reading tick here redraws it after every change
    @Suppress("UNUSED_VARIABLE") val tick = a.tick
    val pr = a.prefs
    val match = pr.matchHearth
    val missing = remember(a.tick) { HearthTheme.status == HearthTheme.Status.MISSING }
    // while Hearth sets the colours, show its choice, greyed out
    val locked = match && !missing
    val hearth = remember(a.tick) { HearthLook.load(pr.hearthLook) }
    Group("Look")
    Preview(pr.keySize)
    val theme = if (!locked || hearth == null) pr.themeIndex else when (hearth.mode) {
        "light" -> 0
        "dark" -> 1
        "amoled" -> 2
        else -> if (hearth.pal.dark) 1 else 0
    }
    SegRow("Theme", if (locked) SET_BY_HEARTH else null, listOf("Light", "Dark", "AMOLED"), theme, enabled = !locked, focusRequester = first, end = ListEnd.First) {
        pr.themeIndex = it
        pr.matchHearth = false
        a.refresh()
    }
    val accent = if (!locked || hearth == null) pr.accent else accentNames.indexOfFirst { it.equals(hearth.accentName, ignoreCase = true) }
    AccentRow(accent, if (locked) SET_BY_HEARTH else accentNames.getOrElse(accent) { "" }, enabled = !locked) {
        pr.accent = it
        pr.matchHearth = false
        a.refresh()
    }
    SegRow("Key size", null, listOf("Small", "Medium", "Large"), pr.keySize) { pr.keySize = it; a.refresh() }
    ToggleRow("Show button hints", "The bar under the keys", pr.showHints) { pr.showHints = it; a.refresh() }
    Group("Sound and feel")
    ToggleRow("Vibrate on each key", null, pr.haptics) { pr.haptics = it; a.refresh() }
    ToggleRow("Key click sound", "Firelight’s key sounds, as loud as Hearth’s Sound volume (60 % without Hearth)", pr.clickSound, end = ListEnd.Last) { pr.clickSound = it; a.refresh() }
}

/** Hearth's two switches: its colours, and its button layout. */
@Composable
private fun HearthTab(a: SettingsActivity, first: FocusRequester) {
    // the settings live outside Compose, and Compose skips a page whose inputs did not change: reading tick here redraws it after every change
    @Suppress("UNUSED_VARIABLE") val tick = a.tick
    val pr = a.prefs
    val status = remember(a.tick) { HearthTheme.status }
    val missing = status == HearthTheme.Status.MISSING
    val match = pr.matchHearth
    val desc = when {
        !match -> "Off. Ember uses the theme and accent you choose under Look and sound"
        missing -> noHearth("a theme or accent")
        else -> "Ember follows Hearth’s theme and accent"
    }
    Group("Hearth")
    ToggleRow("Match Hearth", desc, match, first, end = ListEnd.First) { pr.matchHearth = it; a.refresh() }
    val follow = pr.hearthLayout
    // an answer without a confirm button leaves Ember's own choice in charge
    val silent = status == HearthTheme.Status.FOUND && pr.hearthConfirm.isEmpty()
    val layoutDesc = when {
        !follow -> "Off. Ember uses the confirm button you choose under Controls"
        missing -> noHearth("a confirm button")
        silent -> "This Hearth does not send its button layout, so Ember uses its own"
        else -> "If you change it in Hearth, Ember follows"
    }
    ToggleRow("Use Hearth’s button layout", layoutDesc, follow, end = ListEnd.Last) { pr.hearthLayout = it; a.refresh() }
}

/** The field to try Ember, and the tour. */
@Composable
private fun TryTab(a: SettingsActivity, first: FocusRequester) {
    Group("Try it")
    ActionRow("Try Ember", "A field to type in. Nothing typed there is kept", first, end = ListEnd.First) { a.openFromSettings(SetupStep.TRY) }
    ActionRow("Take the tour", "The buttons and the edit tools, with a field to try them", end = ListEnd.Last) { a.openFromSettings(SetupStep.TOUR_TYPE) }
}

private const val SET_BY_HEARTH = "Set in Hearth"

@Composable
private fun AccentRow(selected: Int, desc: String, enabled: Boolean, onSelect: (Int) -> Unit) {
    if (!enabled) {
        // set in Hearth: one greyed row with the colour, still a focus stop
        SettingRow("Accent", desc, {}, null, {}, locked = true) {
            Box(Modifier.size(22.dp).clip(RoundedCornerShape(50)).background(accentColors.getOrElse(selected) { accentColors[0] }))
        }
        return
    }
    val fp = LocalFire.current
    val about = LocalAbout.current
    Column(Modifier.reveal { about?.invoke("Accent", "The colour of the glow, the embers and the main buttons. $desc") }.fillMaxWidth().alpha(if (enabled) 1f else 0.6f)) {
        FireSettingRow("Accent", fp, false, sub = desc, animate = LocalAnim.current)
        BoxWithConstraints(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 10.dp)) {
            // eleven colours in one row, or in two where the screen is too narrow
            val perRow = if (maxWidth >= 404.dp) accentColors.size else 6
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                accentColors.indices.chunked(perRow).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        row.forEach { i -> Swatch(accentColors[i], i == selected, enabled) { onSelect(i) } }
                    }
                }
            }
        }
    }
}

/** One accent colour, as the kit's swatches: round, the chosen one ringed and lit. Each is its own focus stop, with Dense focus. */
@Composable
private fun Swatch(c: Color, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val fp = LocalFire.current
    FocusBox({ onClick() }, Modifier.size(34.dp), RoundedCornerShape(50), bg = Color.Transparent, enabled = enabled, reveal = false, radius = 17.dp, plain = true) {
        val focused = LocalItemFocused.current
        Box(Modifier.fillMaxSize().fireFocus(focused, FireFocusKind.Dense, 17.dp, fp, LocalAnim.current), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(if (selected) 26.dp else 22.dp).clip(RoundedCornerShape(50)).background(c)
                    .then(if (selected) Modifier.border(2.dp, fp.text, RoundedCornerShape(50)) else Modifier),
            )
        }
    }
}

@Composable
private fun TypingTab(a: SettingsActivity, first: FocusRequester) {
    // the settings live outside Compose, and Compose skips a page whose inputs did not change: reading tick here redraws it after every change
    @Suppress("UNUSED_VARIABLE") val tick = a.tick
    val pr = a.prefs
    Group("Layout")
    val layout = LetterLayout.of(pr.layout)
    SegRow("Letters", layout.sub, LetterLayout.entries.map { it.title }, layout.ordinal, focusRequester = first, end = ListEnd.First) { pr.layout = LetterLayout.entries[it].name; a.refresh() }
    InfoRow("Keys", "Symbols with R1, emoji with \u263A on the symbols, edit tools with Select. Number fields get a number pad.")
    InfoRow("Accents", "Hold ${a.look.letter(Pad.CONFIRM)} on a letter, or touch and hold it, for ä, ö, ü, ß, é and more.")
    Group("Typing")
    ToggleRow("Capital letter at the start of a sentence", "Shift turns on by itself where a sentence begins", pr.autoCaps) { pr.autoCaps = it; a.refresh() }
    ToggleRow("Double space types a period", "Space twice after a word adds “. ”", pr.doubleSpace) { pr.doubleSpace = it; a.refresh() }
    Group("Clipboard")
    ToggleRow(
        "Clipboard history",
        "The last three things you copy, beside the edit tools. Kept in memory on this device for an hour, never from password fields",
        pr.clipHistory, end = ListEnd.Last,
    ) { pr.clipHistory = it; a.refresh() }
}

@Composable
private fun ControllerTab(a: SettingsActivity, first: FocusRequester) {
    // the settings live outside Compose, and Compose skips a page whose inputs did not change: reading tick here redraws it after every change
    @Suppress("UNUSED_VARIABLE") val tick = a.tick
    val pr = a.prefs
    val l = a.look
    val status = remember(a.tick) { HearthTheme.status }
    val follow = pr.hearthLayout
    val missing = status == HearthTheme.Status.MISSING
    // an answer without a confirm button leaves Ember's own choice in charge
    val silent = status == HearthTheme.Status.FOUND && pr.hearthConfirm.isEmpty()
    val locked = follow && !missing && !silent
    Group("Buttons")
    ActionRow("Confirm button", if (locked) SET_BY_HEARTH else "Press the button you want to confirm with", first, locked = locked, end = ListEnd.First) { a.openFromSettings(SetupStep.CONFIRM) }
    SegRow("Letter on your confirm button", "For the hints and the tour", listOf("A", "B"), if (l.letter(Pad.CONFIRM) == "A") 0 else 1) { a.chooseLetter(if (it == 0) "A" else "B") }
    ToggleRow("Hold ${l.letter(Pad.X)} to keep deleting", null, pr.holdXRepeat) { pr.holdXRepeat = it; a.refresh() }
    Group("Moving")
    ToggleRow("Left stick moves between keys", "Like the D-pad", pr.stickMoves) { pr.stickMoves = it; a.refresh() }
    ToggleRow("L2 and R2 move the cursor", "One letter at a time", pr.triggersCursor) { pr.triggersCursor = it; a.refresh() }
    ToggleRow("Speed up while holding", "Holding the D-pad or the stick moves faster and faster. Off: always the same speed", pr.speedUp) { pr.speedUp = it; a.refresh() }
    ToggleRow("Wrap round at the top and bottom", "Up from the top row goes to the bottom one", pr.wrapRows) { pr.wrapRows = it; a.refresh() }
    ToggleRow("Start on the last key used", "Otherwise the focus starts on G", pr.startLastKey, end = ListEnd.Last) {
        pr.startLastKey = it
        if (!it) pr.lastKey = ""
        a.refresh()
    }
}

@Composable
private fun AboutTab(a: SettingsActivity, first: FocusRequester) {
    // the settings live outside Compose, and Compose skips a page whose inputs did not change: reading tick here redraws it after every change
    @Suppress("UNUSED_VARIABLE") val tick = a.tick
    Group("About")
    InfoRow("Ember ${BuildConfig.VERSION_NAME} \"${BuildConfig.UPDATE_NAME}\"", "A controller-first keyboard in Hearth’s design. Source: github.com/robsretroroom/ember_keyboard", first, end = ListEnd.First)
    val licences = remember { FocusRequester() }
    ActionRow("Licences", "The full licence text and notices", licences) { a.licences = true }
    // when the pop-up closes, the focus goes back to its row
    var wasOpen by remember { mutableStateOf(false) }
    LaunchedEffect(a.licences) {
        if (wasOpen && !a.licences) runCatching { licences.requestFocus() }
        wasOpen = a.licences
    }
    InfoRow(
        "Private by design",
        "Ember has no internet access and keeps nothing you type. Clipboard history, if you turn it on, stays in memory for an hour. Recent emoji are kept on this device, never text.",
    )
    Group("Android")
    ActionRow("Android keyboard list", "Turn keyboards on or off", end = ListEnd.Last) { a.openKeyboardSettings() }
}
