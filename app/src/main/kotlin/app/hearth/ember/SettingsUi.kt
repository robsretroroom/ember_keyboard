@file:OptIn(ExperimentalFoundationApi::class)

package app.hearth.ember

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.platform.testTag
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalInputModeManager
import kotlinx.coroutines.flow.first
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
    // Firelight: the palette, the type and the warm room behind every screen (Ember has no artwork, and never uses glass's blur)
    ProvideFire(look.pal) {
        // tick: the setting "Controller" may have changed; a controller that is noticed or gone tells Compose itself
        val hints = a.tick.let { fireShowsHints(LocalConfiguration.current.screenWidthDp.dp, fireControllerInUse(a.prefs.controllerMode)) }
        CompositionLocalProvider(LocalTapSound provides a::tapSound, LocalBackButtons provides a.backButtons, LocalConfirmTap provides a.confirmTap, LocalOwnSound provides a.ownSound, LocalHintsShown provides hints, LocalFireBand provides false /* only the keyboard has the warm band */) {
            val step = a.step
            val fp = LocalFire.current
            // a window over the settings whose hints stand in the bar: its dimmed layer covers the whole screen, the bar and Android's own bars too
            val dimmed = a.tick.let { hints && step == null && windowHints(a) != null }
            SideEffect { a.colorBars(look.pal, if (dimmed) fp.scrim else null) }
            // clear of Android's bars, and on a phone held sideways of the camera (the kit's gap beside it)
            val clear = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical))
                .windowInsetsPadding(WindowInsets.systemBars.exclude(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal)).fireClearOfCamera()
            FireBackdrop(fp) {
                Box(clear) {
                    // the licences are a page over the settings, which stay there unseen, so their focus and scrolling stay too
                    if (step != null) key(step) { SetupScreen(a, step) } else Box(if (a.licences) Modifier.alpha(0f).clearAndSetSemantics { } else Modifier) { SettingsScreen(a) }
                    if (a.licences) LicencesScreen(a)
                }
                if (dimmed) FireScrim(fp, Modifier.pointerInput(Unit) { detectTapGestures { } })
                Box(clear) {
                    if (a.about) AboutEmber(a)
                    a.tick.let { a.pick }?.let { ChoiceList(a, it) }
                    Messages(a, step)
                }
            }
        }
    }
}

/** The message at the bottom ([SettingsActivity.message]): the kit's, 12 above the bar that is there, the hints or the setup's large buttons. */
@Composable
private fun BoxScope.Messages(a: SettingsActivity, step: SetupStep?) {
    val now = a.message ?: return
    val view = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.DisposableEffect(now) {
        val end = Runnable { if (a.message === now) a.message = null }
        view.postDelayed(end, 3000)
        onDispose { view.removeCallbacks(end) }
    }
    val large = step != null && !a.fromSettings && step !in TOUR
    val bar = if (large) FireWideSpec.EDGE + FireWideSpec.BUTTON else if (LocalHintsShown.current) FireSpec.BAR else 0.dp
    FireMessage(now.text, LocalFire.current, Modifier.align(Alignment.BottomCenter).padding(start = 16.dp, end = 16.dp, bottom = bar + 12.dp).testTag("message"), ok = now.ok)
}

// ---------------------------------------------------------------- building blocks

/** Whether the button hints show, see [SettingsActivity.hintsShown]. Without them the screens have no hint bar and no L1 and R1 keys. */
val LocalHintsShown = androidx.compose.runtime.staticCompositionLocalOf { true }

/** Plays a tap's sound ([SettingsActivity.tapSound]); silent when a button was pressed, which makes its own sound. */
val LocalTapSound = androidx.compose.runtime.staticCompositionLocalOf<(FireSound) -> Unit> { {} }

/** See [SettingsActivity.backButtons]. */
val LocalBackButtons = androidx.compose.runtime.staticCompositionLocalOf<androidx.compose.runtime.MutableIntState?> { null }

/**
 * What A does on the thing with the focus, for a finger on the hint "A Select". The finger itself takes the focus away (Android's touch
 * mode), so what had it when the finger came down counts, until that thing leaves the screen.
 */
class ConfirmTap {
    internal var now: (() -> Unit)? = null
    internal var touched: (() -> Unit)? = null
    fun fingerDown() { now?.let { touched = it } }
    fun tap() { touched?.invoke() }
}

/** See [SettingsActivity.confirmTap]; null in the keyboard, which has no such hints. */
val LocalConfirmTap = androidx.compose.runtime.staticCompositionLocalOf<ConfirmTap?> { null }

/** While [focused], a tap on the hint of the confirm button does [action]. The focus itself is not touched. */
@Composable
internal fun ConfirmDoes(focused: Boolean, action: () -> Unit) {
    val taps = LocalConfirmTap.current ?: return
    val latest by androidx.compose.runtime.rememberUpdatedState(action)
    val act = remember { { latest() } }
    androidx.compose.runtime.DisposableEffect(focused) {
        if (focused) taps.now = act
        onDispose { if (taps.now === act) taps.now = null }
    }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { if (taps.touched === act) taps.touched = null } }
}

/** Counts an element in [count] while [here] is true. */
@Composable
private fun CountWhile(count: androidx.compose.runtime.MutableIntState?, here: Boolean) {
    if (count != null) androidx.compose.runtime.DisposableEffect(count, here) {
        if (here) count.intValue += 1
        onDispose { if (here) count.intValue -= 1 }
    }
}

/**
 * When this element or anything inside it gets the controller focus, scroll it fully into view with a margin,
 * so the focus ring is never cut off. onFocus runs too (the first element of a list scrolls the list to its top).
 */
fun Modifier.reveal(air: Dp = 14.dp, onFocus: () -> Unit = {}): Modifier = composed {
    val req = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    var size by remember { mutableStateOf(IntSize.Zero) }
    val m = with(LocalDensity.current) { air.toPx() }
    this.bringIntoViewRequester(req).onSizeChanged { size = it }.onFocusChanged {
        if (it.hasFocus) {
            onFocus()
            scope.launch { runCatching { req.bringIntoView(Rect(-m, -m, size.width + m, size.height + m)) } }
        }
    }
}

/** Which end of a settings list a row is: its first focus stop scrolls the list to the very top, its last to the very bottom (FireScrollEnds). */
enum class ListEnd { None, First, Last }

/** Inside a list that fades out at its ends when it scrolls: what has the focus there keeps [FireSpec.LIST_AIR] free. The settings' pages have it through [LocalPageScroll]. */
val LocalInFade = androidx.compose.runtime.staticCompositionLocalOf { false }

/** What stays free around something with the focus: clear of the soft ends where the list has them. */
@Composable
fun focusAir(): Dp = if (LocalInFade.current || LocalPageScroll.current != null) FireSpec.LIST_AIR else 14.dp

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
    /** How much of the list stays in view around it: in a list that fades out at its ends more than the fade is high (24), so none of it lies in the fade. */
    air: Dp = focusAir(),
    onFocus: () -> Unit = {},
    plain: Boolean = false,
    kind: FireFocusKind = FireFocusKind.Dense,
    radius: Dp = 12.dp,
    end: ListEnd = ListEnd.None,
    /** What a tap on it sounds like; null where a tap does nothing. */
    tapSound: FireSound? = FireSound.Select,
    content: @Composable BoxScope.() -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val p = LocalPal.current
    val fp = LocalFire.current
    val animate = LocalAnim.current
    val tapped = LocalTapSound.current
    val share = fireFocusShare(focused && !plain, animate)
    ConfirmDoes(focused && enabled) { tapSound?.let(tapped); onClick() }
    // the ends of a list scroll it all the way (the kit's FireScrollEnds), in place of only bringing the row into view
    val scroll = LocalPageScroll.current
    if (end != ListEnd.None && scroll != null) FireScrollEnds(focused, end == ListEnd.First, end == ListEnd.Last, scroll, animate)
    val ends = end != ListEnd.None && scroll != null
    Box(
        modifier
            .then(if (reveal && !ends) Modifier.reveal(air, onFocus) else if (ends) Modifier.onFocusChanged { if (it.hasFocus) onFocus() } else Modifier)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged { focused = it.isFocused }
            .then(if (plain) Modifier else Modifier.fireItem(focused, kind, radius, if (bg == Color.Transparent) FireSurface.None else FireSurface.Solid, animate))
            // By touch Compose keeps the focus off everything that can be clicked, and it lands on Back instead. Where the hints
            // are hidden (a phone without a controller) it may start on the first row. What [modifier] says comes first.
            .then(if (LocalHintsShown.current) Modifier else Modifier.focusProperties { canFocus = true })
            .clickable(enabled = enabled, interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = { tapSound?.let(tapped); onClick() }),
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
    val tapped = LocalTapSound.current
    CountWhile(LocalBackButtons.current, focused)
    ConfirmDoes(focused) { tapped(FireSound.Back); onBack() }
    FireScreenTitle(
        title, LocalFire.current, sub = sub, onBack = { tapped(FireSound.Back); onBack() }, backFocused = focused, animate = LocalAnim.current,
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

/** Inside the setup's large row ([FireSetupBar]): a [Pill] is one of its large buttons. */
val LocalWideRow = androidx.compose.runtime.staticCompositionLocalOf { false }

/**
 * A button: the kit's pill ([FireButton]), or in the setup's large row its [FireWideButton], there with the controller's [key] that does the
 * same. [primary] is the page's main action, [quiet] one beside it, [back] one that leads back (it sounds like B). Ember's FocusBox keeps its focus and click.
 */
@Composable
fun Pill(
    label: String, primary: Boolean = false, enabled: Boolean = true, focusRequester: FocusRequester? = null, onFocus: () -> Unit = {},
    canFocus: Boolean = true, back: Boolean = false, key: String? = null, quiet: Boolean = false, onClick: () -> Unit,
) {
    val wide = LocalWideRow.current
    FocusBox(
        // a button for a finger alone (the setup's Back: B does it on the controller) never takes the controller's focus
        onClick, Modifier.focusProperties { this.canFocus = canFocus }.alpha(if (enabled) 1f else 0.5f), RoundedCornerShape(50),
        enabled = enabled, focusRequester = focusRequester, reveal = LocalInFade.current, onFocus = onFocus, plain = true,
        tapSound = if (back) FireSound.Back else FireSound.Select,
    ) {
        CountWhile(LocalBackButtons.current, back && LocalItemFocused.current)
        if (wide) FireWideButton(label, LocalFire.current, LocalItemFocused.current, main = primary, key = key, animate = LocalAnim.current)
        else FireButton(label, LocalFire.current, LocalItemFocused.current, style = if (primary) FireButtonStyle.Primary else if (quiet) FireButtonStyle.Quiet else FireButtonStyle.Glass, animate = LocalAnim.current)
    }
}

@Composable
fun RowText(title: String, desc: String?, modifier: Modifier = Modifier) {
    val p = LocalPal.current
    Column(modifier) {
        T(title, size = FireType.BODY, weight = FontWeight.SemiBold)
        if (!desc.isNullOrEmpty()) T(desc, size = FireType.SMALL, color = p.sub, lineHeight = 18.sp)
    }
}

/** What a tap with the finger on a row says that Hearth sets: the message of [SettingsActivity.hearthSetsThis]. A does nothing there. */
private val LocalHearthSets = androidx.compose.runtime.staticCompositionLocalOf<() -> Unit> { { } }

/** Shows the preview of a theme beside the rows in place of "About this setting"; null where there is no panel. */
private val LocalThemePreview = androidx.compose.runtime.staticCompositionLocalOf<((FireTheme) -> Unit)?> { null }

/** Where a settings page shows what the focused row does ("About this setting"); null where there is no room for it. */
val LocalAbout = androidx.compose.runtime.staticCompositionLocalOf<((String, String?) -> Unit)?> { null }

/**
 * How many rows with the focus A does nothing on (0 or 1), [SettingsActivity.deadRows]. While there is one, "A Select" is
 * not in the hint bar and A is silent: a hint is only there while its button does something (the guide, firelight_kit/FIRELIGHT.md, "Screen layout").
 */
val LocalDeadRows = androidx.compose.runtime.staticCompositionLocalOf<androidx.compose.runtime.MutableIntState?> { null }

/** 1 while the focused item makes its own sound, see [SettingsActivity.ownSound]. */
val LocalOwnSound = androidx.compose.runtime.staticCompositionLocalOf<androidx.compose.runtime.MutableIntState?> { null }

/** Counts [SettingsActivity.ownSound] while the item around this has the focus. */
@Composable
internal fun OwnSound() = CountWhile(LocalOwnSound.current, LocalItemFocused.current)

/** Inside a row's FocusBox: counts the row in [LocalDeadRows] while it has the focus and is [dead]. Focus itself is not touched. */
@Composable
private fun DeadRow(dead: Boolean) {
    CountWhile(LocalDeadRows.current, dead && LocalItemFocused.current)
}

/** The row that opened what just closed ([SettingsActivity.leftRow]): it asks for the focus. */
private val LocalLeftRow = androidx.compose.runtime.staticCompositionLocalOf<String?> { null }

/**
 * The focus back on the row that was left. After a finger nothing can have it (Android's touch mode), so the row gets it as soon as a
 * button is used.
 */
private suspend fun FocusRequester.comeBack(input: androidx.compose.ui.input.InputModeManager) {
    ask()
    if (input.inputMode == androidx.compose.ui.input.InputMode.Keyboard) return
    androidx.compose.runtime.snapshotFlow { input.inputMode }.first { it == androidx.compose.ui.input.InputMode.Keyboard }
    ask()
}

/** One setting as the kit draws it ([FireSettingRow]), in Ember's FocusBox. [acts] false: A does nothing here (plain information). */
@Composable
private fun SettingRow(
    title: String, desc: String?, onClick: () -> Unit, focusRequester: FocusRequester?, onFocus: () -> Unit, locked: Boolean = false,
    end: ListEnd = ListEnd.None, ember: Boolean? = null, aboutText: String? = null, acts: Boolean = true, /** Every line of [desc], where the kit's row would cut it. */ whole: Boolean = false,
    /** What it does makes a sound of its own when it is clear how it ends ([SettingsActivity.ownSound]). */ ownSound: Boolean = false, right: @Composable RowScope.(Boolean) -> Unit = {},
) {
    val about = LocalAbout.current
    val own = remember { FocusRequester() }
    val requester = focusRequester ?: own
    if (LocalLeftRow.current == title) {
        val input = LocalInputModeManager.current
        LaunchedEffect(Unit) { requester.comeBack(input) }
    }
    // a locked row ("Set in Hearth") stays a focus stop, greyed: A does nothing, only a tap with the finger says who sets it (onLockedTap)
    val hearthSets = LocalHearthSets.current
    FocusBox(
        { if (!locked) onClick() }, Modifier.fillMaxWidth(), focusRequester = requester,
        onFocus = { about?.invoke(title, aboutText ?: desc); onFocus() }, plain = true, end = end,
        tapSound = if (locked || !acts || ownSound) null else FireSound.Select,
    ) {
        val focused = LocalItemFocused.current
        DeadRow(locked || !acts)
        CountWhile(LocalOwnSound.current, ownSound && focused)
        // without "About this setting" beside the rows, a row is the only place where its text can be read: it shows all its lines
        if ((whole || about == null) && !desc.isNullOrEmpty() && ember == null && !locked) WholeWords(title, desc) { right(focused) }
        else FireSettingRow(title, LocalFire.current, focused, sub = desc?.takeIf { it.isNotEmpty() }, ember = ember, animate = LocalAnim.current, locked = locked, onLockedTap = hearthSets) { right(focused) }
    }
}

@Composable
fun ToggleRow(title: String, desc: String?, on: Boolean, focusRequester: FocusRequester? = null, onFocus: () -> Unit = {}, end: ListEnd = ListEnd.None, about: String? = null, whole: Boolean = false, onChange: (Boolean) -> Unit) {
    SettingRow(title, desc, { onChange(!on) }, focusRequester, onFocus, end = end, aboutText = about, whole = whole) { focused -> FireSwitch(on, LocalFire.current, onFocusFill = focused) }
}

@Composable
fun ActionRow(title: String, desc: String?, focusRequester: FocusRequester? = null, onFocus: () -> Unit = {}, locked: Boolean = false, value: String = "", end: ListEnd = ListEnd.None, about: String? = null, ownSound: Boolean = false, onClick: () -> Unit) {
    SettingRow(title, desc, onClick, focusRequester, onFocus, locked, end, aboutText = about, ownSound = ownSound) { focused ->
        // no arrow on a locked row: A opens nothing there
        if (!locked) FireSettingValue(value, LocalFire.current, focused, animate = LocalAnim.current)
    }
}

/** A row of plain information. It can still be focused, so the controller reaches every part of a list. */
@Composable
fun InfoRow(title: String, desc: String?, focusRequester: FocusRequester? = null, onFocus: () -> Unit = {}, end: ListEnd = ListEnd.None, about: String? = null) {
    SettingRow(title, desc, {}, focusRequester, onFocus, end = end, aboutText = about, acts = false) { }
}

/** A row's second text: beside "About this setting" one [short] line, the rest stands in the panel; without the panel [all] of it. */
@Composable
private fun line(short: String, all: String): String = if (LocalAbout.current != null) short else all

/** An [InfoRow] whose [text] is there to be read: the kit's row, which ends after two lines, drawn here with all of them. */
@Composable
private fun ReadRow(title: String, text: String, aboutText: String = text, end: ListEnd = ListEnd.None) {
    val about = LocalAbout.current
    FocusBox({}, Modifier.fillMaxWidth(), onFocus = { about?.invoke(title, aboutText) }, plain = true, end = end, tapSound = null) {
        DeadRow(true)
        WholeWords(title, text)
    }
}

/** The kit's setting row, drawn here with every line of its words. */
@Composable
private fun WholeWords(title: String, text: String, right: (@Composable RowScope.() -> Unit)? = null) {
        val fp = LocalFire.current
        val focused = LocalItemFocused.current
        val animate = LocalAnim.current
        val shape = RoundedCornerShape(FireSpec.ROW_RADIUS)
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp).fireFocus(focused, FireFocusKind.Dense, FireSpec.ROW_RADIUS, fp, animate).clip(shape)
                .fireFocusFill(focused, fp, shape, animate).padding(horizontal = 18.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                BasicText(title, style = fireText(FireType.ROW, fireInk(focused, fp.onFocus, fp.text, animate), FontWeight.SemiBold))
                BasicText(text, style = fireText(FireType.SMALL, fireInk(focused, fp.onFocusSub, fp.sub, animate)))
            }
            // as in the kit's row
            if (right != null) Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { right() }
        }
}

/** A row with a choice of a few options; each option is its own focus stop, as before. The chosen one is lit; focus is Dense. */
/**
 * A choice as Hearth's Look and sound has it: one row per option, the chosen one with a lit ember, the others with a
 * coal; each row its own focus stop, A chooses. [locked]: set in Hearth, so every row is greyed, says "Set in Hearth"
 * and A does nothing. [about] says what an option is, for "About this setting".
 */
@Composable
fun Choices(
    options: List<Pair<String, String?>>, selected: Int, locked: Boolean = false, focusRequester: FocusRequester? = null,
    first: Boolean = false, last: Boolean = false, about: (Int) -> String? = { null }, onFocus: (Int) -> Unit = {}, onSelect: (Int) -> Unit,
) {
    options.forEachIndexed { i, (name, sub) ->
        SettingRow(
            name, if (locked) SET_BY_HEARTH else sub, { onSelect(i) }, if (i == 0) focusRequester else null, { onFocus(i) }, locked = locked,
            end = if (i == 0 && first) ListEnd.First else if (i == options.lastIndex && last) ListEnd.Last else ListEnd.None,
            ember = i == selected, aboutText = about(i),
        )
    }
}

// ---------------------------------------------------------------- settings

/** The shared three cards, with what Ember really has under each (it has no backup, updates or controller list). */
val emberSharedCards: List<FireCardSpec> = FireSettingsBottomRow.zip(
    listOf("Theme, accent, keys", "Buttons, stick, triggers", "Version, privacy, licences"),
) { card, sub -> card.copy(sub = sub) }

/** A card's line always stands on one line: on a narrow card, or with large letters, the longest of these that fits. The card's own line comes first. */
internal val shorterLines = mapOf(
    "Typing" to listOf("Letters, emoji", "Letters"), "Try it" to listOf("Try Ember"), "Hearth" to listOf("Look and buttons", "Its look"),
    "Look and sound" to listOf("Theme, accent", "Theme"), "Controls" to listOf("Buttons, stick", "Buttons"), "System" to listOf("Version, licences", "Version"),
)

/** [cards] with the lines that fit a card on a page [width] wide (the kit's measures: three cards beside each other, or two). */
@Composable
private fun fitting(cards: List<FireCardSpec>, width: Dp): List<FireCardSpec> {
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val style = fireText(FireType.BODY, LocalFire.current.sub)
    val density = LocalDensity.current
    val columns = if (width >= FireSettingsHomeSpec.WIDE) 3 else 2
    val card = (width - (if (width < FireSettingsHomeSpec.COMPACT) 16.dp else 28.dp) * 2 - FireSpec.GAP * (columns - 1)) / columns
    val room = with(density) { (card - if (card < 220.dp) 32.dp else 44.dp).toPx() } - 1f
    return cards.map { c ->
        val all = listOf(c.sub) + shorterLines[c.title].orEmpty()
        c.copy(sub = all.firstOrNull { measurer.measure(it, style, maxLines = 1, softWrap = false).size.width <= room } ?: all.last())
    }
}

/** The six cards of the first page, in order: Ember's three, then the three every app has. Each opens its page. */
val settingsCards: List<FireCardSpec> = EmberSettingsCards + emberSharedCards

/** The back button's focus for the kit's settings parts: a focus stop as Hearth's; A on it goes back, as B does. */
@Composable
private fun rememberBack(canFocus: Boolean, onBack: () -> Unit): Pair<Boolean, Modifier> {
    var focused by remember { mutableStateOf(false) }
    CountWhile(LocalBackButtons.current, focused)
    val tapped = LocalTapSound.current
    ConfirmDoes(focused) { tapped(FireSound.Back); onBack() }
    return focused to Modifier
        .focusProperties { this.canFocus = canFocus }
        .onFocusChanged { focused = it.isFocused }
        .onKeyEvent { e ->
            // the confirm button arrives as the centre of the D-pad (SettingsActivity.dispatchKeyEvent)
            if (e.key == Key.DirectionCenter || e.key == Key.Enter || e.key == Key.NumPadEnter) {
                if (e.type == KeyEventType.KeyUp) onBack()
                true
            } else false
        }
        .focusable()
}

/** [hints] in the order of every bar (the kit's fireInOrder), by what a button does: its printed letter may be another one. */
internal fun inOrder(look: Look, hints: List<FireHint>): List<FireHint> = fireInOrder(hints) {
    when (it.key) { look.letter(Pad.CONFIRM) -> "A"; look.letter(Pad.BACK) -> "B"; else -> it.key }
}

/** The hints of the window that is open over the settings; they stand where the page's stood, see [WindowBar]. Null: no window is open. */
private fun windowHints(a: SettingsActivity): List<FireHint>? {
    val ok = a.look.letter(Pad.CONFIRM)
    val list = a.pick
    return when {
        // Close is its only button
        a.about -> listOf(FireHint(ok, "Close", 0) { a.tapSound(FireSound.Back); a.about = false })
        list != null -> listOf(
            FireHint(ok, "Select", 0) { a.tapSound(if (list.at == list.cancel) FireSound.Back else FireSound.Select); list.close(list.at) },
            FireHint(a.look.letter(Pad.BACK), "Back", 3) { a.tapSound(FireSound.Back); list.close(list.cancel) },
        )
        else -> null
    }
}

/** The hints of the window that is open, bright on the dimmed layer, where the page's bar is; the page shows none meanwhile ([settingsHints]). */
@Composable
internal fun BoxScope.WindowBar(a: SettingsActivity) {
    if (!LocalHintsShown.current || a.step != null) return
    BoxWithConstraints(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
        FireBottomBar(LocalFire.current, inOrder(a.look, windowHints(a).orEmpty()), side = if (maxWidth >= 600.dp) 28.dp else 16.dp, band = false)
    }
}

/** The hints of the settings, with the controller's real letters; each also works as a tap. None while a window is open: its own stand there ([WindowBar]). [confirm] null: A does nothing right now, so it has no hint. [pages] is what L1 (-1) and R1 (1) do; null: there are none to change. */
private fun settingsHints(a: SettingsActivity, confirm: String?, pages: ((Int) -> Unit)?): List<FireHint> = if (windowHints(a) != null) emptyList() else inOrder(a.look, listOfNotNull(
    pages?.let { FireHint("L1/R1", "Page", 4, onFirst = { a.tapSound(FireSound.Tab); it(-1) }) { a.tapSound(FireSound.Tab); it(1) } },
    confirm?.let { FireHint(a.look.letter(Pad.CONFIRM), it, 0) { a.confirmTap.tap() } },
    FireHint(a.look.letter(Pad.BACK), "Back", 3) { a.tapBack() },
    FireHint("Start", "Close", 0) { a.tapSound(FireSound.Back); a.finish() },
))

/**
 * Ember's settings, in the kit's parts: the cards first ([FireSettingsHome]); A opens one, B goes back to them, L1 and R1
 * switch pages ([FireSettingsPage]). Hearth's header: the back button (a focus stop), "Settings" or the page's name with
 * "Settings" beside it; no clock, as Ember keeps Android's status bar. Focus, keys and scrolling stay Ember's.
 */
@Composable
private fun SettingsScreen(a: SettingsActivity) {
    BackHandler(enabled = a.detail) { a.parkFocus(); a.detail = false }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val side = if (maxWidth >= 600.dp) 28.dp else 16.dp
        // "About this setting" beside the list: the panel doesn't scroll, so it is only there where every text fits (a test checks them all)
        val wide = maxWidth >= 800.dp && maxHeight >= 440.dp
        val fp = LocalFire.current
        val animate = LocalAnim.current
        val page = a.tab.coerceIn(0, settingsCards.lastIndex)
        // the back button is shut while a page is swapped, so the focus can't land on it on the way
        val (backFocused, backModifier) = rememberBack(!a.parking) { a.onBackPressedDispatcher.onBackPressed() }
        // on the cards both keys open the page that was open last
        val pages = { _: Int -> a.parkFocus(); a.detail = true }
        val ours = remember(a.tick) { a.enabled() && a.selected() }
        when {
            a.detail -> key(page) { SettingsPage(a, page, side, wide, backFocused, backModifier) }
            !ours && !a.settingsAnyway -> Column(Modifier.fillMaxSize()) {
                FireHeader(side = side) { FireScreenTitle("Settings", fp, onBack = { a.tapBack() }, backFocused = backFocused, backModifier = backModifier, animate = animate) }
                Box(Modifier.weight(1f).fillMaxWidth()) { NotYourKeyboard(a) }
                if (LocalHintsShown.current) FireBottomBar(fp, settingsHints(a, "Select", null), side = side)
            }
            else -> SettingsHome(a, page, maxWidth, backFocused, backModifier, settingsHints(a, "Open", pages))
        }
        // the unseen place for the focus while a page is swapped (see SettingsActivity.parkFocus); it takes no room
        Box(Modifier.size(1.dp).focusProperties { canFocus = a.parking }.focusRequester(a.focusPark).focusable())
    }
}

/** The first page: one card per page in the kit's scrolling grid, the one last opened focused. */
@Composable
private fun SettingsHome(a: SettingsActivity, page: Int, width: Dp, backFocused: Boolean, backModifier: Modifier, hints: List<FireHint>) {
    val fp = LocalFire.current
    val first = remember { FocusRequester() }
    // the grid is laid out a moment later (the kit's BoxWithConstraints): ask until the card is there
    LaunchedEffect(Unit) { first.ask() }
    var focusedCard by remember { mutableStateOf(-1) }
    var lastCard by remember { mutableStateOf(page) }
    val open = { i: Int -> a.parkFocus(); a.tab = i; a.detail = true }
    ConfirmDoes(focusedCard >= 0) { a.tapSound(FireSound.Select); open(lastCard) }
    FireSettingsHome(
        FireApp.Ember, "Ember", fitting(EmberSettingsCards, width), fp, focusedCard, bar = LocalHintsShown.current,
        animate = LocalAnim.current, hints = hints,
        cardModifier = { i ->
            Modifier
                // whole, and clear of the soft edge above the bar
                .reveal()
                .then(if (i == page) Modifier.focusRequester(first) else Modifier)
                .onFocusChanged { if (it.isFocused) { focusedCard = i; lastCard = i } else if (focusedCard == i) focusedCard = -1 }
                .onKeyEvent { e ->
                    if (e.key == Key.DirectionCenter || e.key == Key.Enter || e.key == Key.NumPadEnter) {
                        if (e.type == KeyEventType.KeyUp) open(i)
                        true
                    } else false
                }
                .focusable()
        },
        onCard = { a.tapSound(FireSound.Select); open(it) },
        onBack = { a.tapBack() }, backFocused = backFocused, backModifier = backModifier,
        shared = fitting(emberSharedCards, width),
    )
}

/** One page: the kit's page with the tabs (tapped, or L1 and R1), the settings in a glass panel, and what the focused one does beside them. */
@Composable
private fun SettingsPage(a: SettingsActivity, page: Int, side: Dp, wide: Boolean, backFocused: Boolean, backModifier: Modifier) {
    val fp = LocalFire.current
    val first = remember { FocusRequester() }
    // back from a part of the setup, the page is as it was left, with the focus on the row that opened it ([SettingRow] asks for it)
    val left = remember { a.leftRow }
    LaunchedEffect(Unit) { if (left == null) runCatching { first.requestFocus() } else a.cameBack() }
    var about by remember { mutableStateOf<Pair<String, String?>?>(null) }
    var preview by remember { mutableStateOf<FireTheme?>(null) }
    val go = { d: Int -> a.parkFocus(); a.tab = (page + d + settingsCards.size) % settingsCards.size }
    val scroll = remember { ScrollState(if (left == null) 0 else a.leftScroll) }
    SideEffect { a.pageScroll = scroll }
    val own = EmberSettingsCards.size
    FireSettingsPage(
        FireApp.Ember, "Ember", settingsCards[page].title, fireSettingsTabs(EmberSettingsCards, emberSharedCards), fireSettingsTabIndex(page, own), fp, bar = LocalHintsShown.current,
        side = side, animate = LocalAnim.current,
        hints = settingsHints(a, if (a.deadRows.intValue == 0) "Select" else null, go),
        tabModifier = { t ->
            val target = if (t < own) t else t - 1
            Modifier.pointerInput(target) { detectTapGestures { a.tapSound(FireSound.Tab); a.parkFocus(); a.tab = target } }
        },
        onBack = { a.tapBack() }, backFocused = backFocused, backModifier = backModifier,
        listState = scroll, keys = LocalHintsShown.current, onL1 = { a.tapSound(FireSound.Tab); go(-1) }, onR1 = { a.tapSound(FireSound.Tab); go(1) },
        about = if (wide) ({
            val now = about
            val theme = preview
            // Ember's accent as its list has it: the preview darkens it itself
            if (theme != null) FireThemePanel(FireApp.Ember, theme, accentColors[remember(a.tick) { a.prefs.accent }], fp)
            else FireAboutPanel(now?.first ?: settingsCards[page].title, now?.second ?: settingsCards[page].sub, fp)
        }) else null,
    ) {
        CompositionLocalProvider(LocalAbout provides if (wide) ({ t, d -> about = t to d; preview = null }) else null, LocalThemePreview provides if (wide) ({ preview = it }) else null,
            LocalHearthSets provides a::hearthSetsThis, LocalPageScroll provides scroll, LocalDeadRows provides a.deadRows, LocalLeftRow provides left) {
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
private fun Group(label: String, lock: Boolean = false) = FireSettingGroup(label, LocalFire.current, lock)

/** A row of keys at the chosen size and in the colours of the theme; it only shows, so no key has the focus look. */
@Composable
private fun Preview(keySize: Int) {
    val p = LocalPal.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)) {
        val keys = listOf(K("", Act.Shift, 1.4f, Ic.Shift, KStyle.Mod)) + "asdfghjk".map { K(it.toString(), Act.Space) } + K("Go", Act.Enter, 2f, null, KStyle.Accent)
        // no key looks focused here: only the focused row has the focus look
        keys.forEach { k -> FireKeyCap(k, false, keyHeight(keySize), Modifier.weight(k.w)) {} }
    }
}

/** The same in one short line, beside the panel. */
private val noHearthShort: String get() = if (HearthTheme.installed) "Update Hearth to use this" else "Hearth not found"

/** Under a Hearth switch that is on, when Hearth does not answer. */
private fun noHearth(what: String) =
    if (HearthTheme.installed) "Update Hearth to use this. It needs version 0.2.0 or newer." else "Hearth not found. Choosing $what below turns this off."

/** The kit's four themes, each at the place of its [ThemeMode], by which it is saved. */
internal val emberThemes = listOf(FireTheme.Light, FireTheme.Dark, FireTheme.Amoled, FireTheme.System)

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
    Preview(pr.keySize)
    val preview = LocalThemePreview.current
    Group("Theme")
    val theme = if (!locked || hearth == null) pr.themeIndex else when (hearth.mode) {
        "light" -> 0
        "dark" -> 1
        "amoled" -> 2
        else -> if (hearth.pal.dark) 1 else 0
    }
    Choices(
        emberThemes.map { it.word to it.sub }, theme, locked = locked, focusRequester = first, first = true,
        about = { if (locked) "Set in Hearth: Match Hearth is on, so Ember takes Hearth\u2019s theme. Turn Match Hearth off under Hearth to choose here." else null },
        // while Hearth sets the theme the panel stays "About this setting"
        onFocus = { i -> if (!locked) preview?.invoke(emberThemes[i]) },
    ) { a.chooseTheme(it) }
    val accent = if (!locked || hearth == null) pr.accent else accentNames.indexOfFirst { it.equals(hearth.accentName, ignoreCase = true) }
    AccentRow(accent, locked) {
        pr.accent = it
        pr.matchHearth = false
        a.refresh()
    }
    Group("Key size")
    Choices(listOf("Small" to null, "Medium" to "The default", "Large" to null), pr.keySize) { pr.keySize = it; a.refresh() }
    Group("Keys")
    ToggleRow("Show button hints", "On the keys, and in the bar under them", pr.showHints) { pr.showHints = it; a.refresh() }
    ToggleRow("Key popups", "The letter under your finger, larger above its key", pr.keyPopups) { pr.keyPopups = it; a.refresh() }
    Group("Sound and feel")
    // the settings', setup's and tour's sounds (the kit's table); A on the switch plays Select either way
    ToggleRow(FireSettingWords.SOUNDS, FireSettingWords.SOUNDS_SUB, pr.menuSounds) { pr.menuSounds = it; a.refresh() }
    ToggleRow("Key click sound", "The typing sounds of the keys", pr.clickSound) { pr.clickSound = it; a.refresh() }
    // only while Hearth is installed: as loud as its Sound volume; off, Android's media volume alone
    if (HearthTheme.installed) ToggleRow("Follow Hearth\u2019s Sound volume", "Off: Android\u2019s media volume", pr.followHearthVolume) { pr.followHearthVolume = it; a.refresh() }
    // the kit's word, and Ember's own line: here it is the keys
    ToggleRow(FireSettingWords.VIBRATION, "On each key", pr.haptics, end = ListEnd.Last) { pr.haptics = it; a.refresh() }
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
    val short = if (!match) "Off. Choose them under Look and sound" else if (missing) noHearthShort else desc
    Group("Hearth")
    ToggleRow("Match Hearth", line(short, desc), match, first, end = ListEnd.First, about = desc) { pr.matchHearth = it; a.refresh() }
    val follow = pr.hearthLayout
    // an answer without a confirm button leaves Ember's own choice in charge
    val silent = status == HearthTheme.Status.FOUND && pr.hearthConfirm.isEmpty()
    val layoutDesc = when {
        !follow -> "Off. Ember uses the confirm button you choose under Controls"
        missing -> noHearth("a confirm button")
        silent -> "This Hearth does not send its button layout, so Ember uses its own"
        else -> "If you change it in Hearth, Ember follows"
    }
    val layoutShort = if (!follow) "Off. Choose it under Controls" else if (missing) noHearthShort else if (silent) "Hearth does not send its button layout" else layoutDesc
    ToggleRow("Use Hearth’s button layout", line(layoutShort, layoutDesc), follow, end = ListEnd.Last, about = layoutDesc) { pr.hearthLayout = it; a.refresh() }
}

/** The field to try Ember, and the tour. */
@Composable
private fun TryTab(a: SettingsActivity, first: FocusRequester) {
    Group("Try it")
    ActionRow("Try Ember", "A field to type in. Nothing typed there is kept", first, end = ListEnd.First) { a.openFromSettings(SetupStep.TRY, "Try Ember") }
    ActionRow("Show the tour", TOUR_LINE, end = ListEnd.Last) { a.openFromSettings(SetupStep.TOUR_TYPE, "Show the tour") }
}

private const val SET_BY_HEARTH = "Set in Hearth"
private const val TOUR_LINE = "The buttons and the edit tools, with a field to try them"

/**
 * What stands over the accent colours: the name of the one with the focus ([focused], -1 for none), else of the chosen one.
 * While Hearth sets the colour ([locked]) it says that instead, whichever has the focus.
 */
internal fun accentHeading(focused: Int, chosen: Int, locked: Boolean): String {
    val name = accentNames.getOrNull(if (focused >= 0) focused else chosen)
    val says = if (locked) SET_BY_HEARTH else if (name == "Flare") "Flare, with grey surfaces" else name
    return "Accent colour" + (says?.let { "  \u00B7  $it" } ?: "")
}

/**
 * The accent in the settings: the heading, then the colours, each its own focus stop. [locked] (set in Hearth): a lock
 * beside the heading, the colours faded as the kit's locked rows, still focus stops, A does nothing.
 */
@Composable
private fun AccentRow(chosen: Int, locked: Boolean, onSelect: (Int) -> Unit) {
    var focused by remember { mutableIntStateOf(-1) }
    Group(accentHeading(focused, chosen, locked), lock = locked)
    AccentCircles(chosen, locked, side = 12.dp, Modifier.padding(bottom = 6.dp), onFocus = { focused = it }, onSelect = onSelect)
}

/** How the twelve colours stand: how many beside each other, the gap between all of them, and what is free at each side. */
internal data class CirclePlace(val columns: Int, val gap: Float, val side: Float)

/** A colour with the room for its focus ring: 38 and 7 around it. */
internal const val CIRCLE = 52f

/**
 * Two rows of six with a gap of 8; where the screen is too narrow the [side]s go first as far as needed and the gap down to 0. Where
 * not even that fits, three rows of four.
 */
internal fun circlePlace(width: Float, side: Float): CirclePlace {
    fun row(n: Int, gap: Float) = n * CIRCLE + (n - 1) * gap
    // half a unit less can be the screen's rounding
    if (width < row(6, 0f) - 0.5f) return CirclePlace(4, 8f, side.coerceAtMost((width - row(4, 8f)) / 2f).coerceAtLeast(0f))
    val at = side.coerceAtMost((width - row(6, 0f)) / 2f).coerceAtLeast(0f)
    return CirclePlace(6, ((width - 2 * at - row(6, 0f)) / 5f).coerceIn(0f, 8f), at)
}

/** The accent colours as round buttons, the same in the settings and the setup; the chosen one has the check mark. [onFocus]: which has the focus, -1 for none. */
@Composable
internal fun AccentCircles(chosen: Int, locked: Boolean, side: Dp, modifier: Modifier = Modifier, onFocus: (Int) -> Unit, onSelect: (Int) -> Unit) {
    val about = LocalAbout.current
    val text = if (locked) "Set in Hearth: Match Hearth is on, so Ember takes Hearth\u2019s accent. Turn Match Hearth off under Hearth to choose here."
    else "Tints the glow of the focused item, the embers and the main buttons. The whole look follows it."
    BoxWithConstraints(modifier.fillMaxWidth().onFocusChanged { if (!it.hasFocus) onFocus(-1) }) {
        val place = circlePlace(maxWidth.value, side.value)
        Column(Modifier.padding(horizontal = place.side.dp), verticalArrangement = Arrangement.spacedBy(place.gap.dp)) {
            accentColors.indices.chunked(place.columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(place.gap.dp)) {
                    row.forEach { i -> Swatch(i, i == chosen, locked, { about?.invoke("Accent colour", text); onFocus(i) }) { onSelect(i) } }
                }
            }
        }
    }
}

/** One accent colour, as in the other apps: 38 with 7 around it for the kit's Dense focus. [locked] fades it while it has no focus, A does nothing and a tap with the finger says who sets it. */
@Composable
private fun Swatch(i: Int, chosen: Boolean, locked: Boolean, onFocus: () -> Unit, onClick: () -> Unit) {
    val fp = LocalFire.current
    val round = RoundedCornerShape(50)
    val hearthSets = LocalHearthSets.current
    FocusBox({ if (!locked) onClick() }, Modifier.size(CIRCLE.dp), round, bg = Color.Transparent, reveal = true, air = FireSpec.LIST_AIR, onFocus = onFocus, radius = (CIRCLE / 2).dp, plain = true, tapSound = if (locked) null else FireSound.Select) {
        val focused = LocalItemFocused.current
        DeadRow(locked)
        Box(
            Modifier.fillMaxSize().then(if (locked) Modifier.fireTap(accentNames[i], hearthSets) else Modifier).fireFocus(focused, FireFocusKind.Dense, (CIRCLE / 2).dp, fp, LocalAnim.current).fireFocusFill(focused, fp, round, LocalAnim.current),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.alpha(if (locked && !focused) FireSpec.LOCKED_ALPHA else 1f).size(38.dp).clip(round).background(accentColors[i])
                    .semantics { contentDescription = accentNames[i]; selected = chosen },
                contentAlignment = Alignment.Center,
            ) { if (chosen) FireIcon(FireIcons.check, fp.onAccent, size = 20.dp, stroke = 3f) }
        }
    }
}

@Composable
private fun TypingTab(a: SettingsActivity, first: FocusRequester) {
    // the settings live outside Compose, and Compose skips a page whose inputs did not change: reading tick here redraws it after every change
    @Suppress("UNUSED_VARIABLE") val tick = a.tick
    val pr = a.prefs
    Group("Letters")
    val layout = pr.letters
    Choices(
        LetterLayout.entries.map { it.title to it.sub }, layout.ordinal, focusRequester = first, first = true,
        about = {
            when (LetterLayout.entries[it]) {
                LetterLayout.QWERTY -> "The letters as on English keyboards."
                LetterLayout.QWERTZ -> "The letters as on German keyboards, with \u00FC, \u00F6 and \u00E4 on keys of their own."
                LetterLayout.AZERTY -> "The letters as on French keyboards."
            } + " Every layout keeps its accents on held letters."
        },
    ) { pr.layout = LetterLayout.entries[it].name; a.refresh() }
    Group("Layout")
    val keys = "Symbols with R1, more of them with L1, emoji with \u263A on the symbols, edit tools with Select. Number fields get a number pad."
    // where no text stands beside the rows, this one shows all its lines
    if (LocalAbout.current != null) InfoRow("Keys", "Symbols with R1, edit tools with Select", about = keys) else ReadRow("Keys", keys)
    val accents = "Hold ${a.look.letter(Pad.CONFIRM)} on a letter, or touch and hold it, for ä, ö, ü, ß, é and more."
    InfoRow("Accents", line("Hold a letter for ä, ö, ü, ß, é and more", accents), about = accents)
    Group("Typing")
    ToggleRow("Capital letter at the start of a sentence", "Shift turns on by itself where a sentence begins", pr.autoCaps) { pr.autoCaps = it; a.refresh() }
    ToggleRow("Double space types a period", "Space twice after a word adds “. ”", pr.doubleSpace) { pr.doubleSpace = it; a.refresh() }
    Group("Clipboard")
    val clips = "The last three things you copy, beside the edit tools. Kept in memory on this device for an hour, never from password fields"
    ToggleRow("Clipboard history", line("The last three things you copy, for an hour", clips), pr.clipHistory, end = ListEnd.Last, about = clips) { pr.clipHistory = it; a.refresh() }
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
    // Hearth's letter counts only with its confirm button; without one (nobody answered there, an older Hearth) the rows stay free
    val letterLocked = locked && pr.hearthSetsLetter
    Group("Buttons")
    SettingRow(
        "Controller", "Shows button hints or touch buttons", { a.openControllerList() }, first, {}, end = ListEnd.First,
        aboutText = "Shows button hints or touch buttons on a narrow screen. On a wide screen the hints always stay.",
    ) { focused -> FireSettingValue(pr.controllerMode.name, LocalFire.current, focused, animate = LocalAnim.current) }
    FocusAfter(a.controllerList >= 0, first)
    // the value names the printed letter, as the hints do; no arrow on the locked row, where A opens nothing
    SettingRow(
        FireSettingWords.LAYOUT, if (locked) SET_BY_HEARTH else FireSettingWords.LAYOUT_SUB, { a.openFromSettings(SetupStep.CONFIRM, FireSettingWords.LAYOUT) }, null, {}, locked = locked,
        aboutText = if (locked) "Set in Hearth: \u201CUse Hearth\u2019s button layout\u201D is on, so Ember takes Hearth\u2019s button. Turn it off under Hearth to choose here."
            else "Which button confirms. Press the button you want to confirm with; the other one goes back.",
    ) { focused -> FireSettingValue("${l.letter(Pad.CONFIRM)} confirms", LocalFire.current, focused, opens = !locked, animate = LocalAnim.current) }
    // one row: A changes it to the other letter
    val letter = l.letter(Pad.CONFIRM)
    SettingRow(
        FireSettingWords.LETTER, if (letterLocked) SET_BY_HEARTH else FireSettingWords.LETTER_SUB, { a.chooseLetter(if (letter == "A") "B" else "A") }, null, {}, locked = letterLocked,
        aboutText =
            if (letterLocked) "Set in Hearth: \u201CUse Hearth\u2019s button layout\u201D is on, so the letter comes from Hearth too. Turn it off under Hearth to choose here."
            else "The letter printed on the button you confirm with, so the hints and the tour show what is on your controller. ${l.letter(Pad.CONFIRM)} changes it.",
    ) { focused -> FireSettingValue(letter, LocalFire.current, focused, opens = false, animate = LocalAnim.current) }
    Group("Deleting")
    ToggleRow("Hold ${l.letter(Pad.X)} to keep deleting", null, pr.holdXRepeat) { pr.holdXRepeat = it; a.refresh() }
    Group("Moving")
    ToggleRow("Left stick moves between keys", "Like the D-pad", pr.stickMoves) { pr.stickMoves = it; a.refresh() }
    ToggleRow("L2 and R2 move the cursor", "One letter at a time", pr.triggersCursor) { pr.triggersCursor = it; a.refresh() }
    val speed = "Holding the D-pad or the stick moves faster and faster. Off: always the same speed"
    ToggleRow("Speed up while holding", line("Off: always the same speed", speed), pr.speedUp, about = speed) { pr.speedUp = it; a.refresh() }
    ToggleRow("Wrap round at the top and bottom", "Up from the top row goes to the bottom one", pr.wrapRows) { pr.wrapRows = it; a.refresh() }
    ToggleRow("Start on the last key used", "Otherwise the focus starts on G", pr.startLastKey, end = ListEnd.Last) {
        pr.startLastKey = it
        if (!it) pr.lastKey = ""
        a.refresh()
    }
}

/** When what a row opened ([open]) closes, the focus is on that row, also after a turn of the screen. */
@Composable
internal fun FocusAfter(open: Boolean, row: FocusRequester) {
    var wasOpen by remember { mutableStateOf(false) }
    val input = LocalInputModeManager.current
    LaunchedEffect(open) {
        val closed = wasOpen && !open
        wasOpen = open
        if (closed) row.comeBack(input)
    }
}

@Composable
private fun AboutTab(a: SettingsActivity, first: FocusRequester) {
    // the settings live outside Compose, and Compose skips a page whose inputs did not change: reading tick here redraws it after every change
    @Suppress("UNUSED_VARIABLE") val tick = a.tick
    Group("Access")
    ActionRow("Android keyboard list", "Turn keyboards on or off", first, end = ListEnd.First) { a.openKeyboardSettings() }
    Group("Help")
    ActionRow("Show the tour", TOUR_LINE) { a.openFromSettings(SetupStep.TOUR_TYPE, "Show the tour") }
    ActionRow(FireSettingWords.SETUP, FireSettingWords.SETUP_SUB) { a.runSetupAgain(FireSettingWords.SETUP) }
    Group("About")
    val about = remember { FocusRequester() }
    val licences = remember { FocusRequester() }
    ActionRow(FireAboutWords.about(FireApp.Ember), FireAboutWords.version(BuildConfig.VERSION_NAME), about) { a.about = true }
    ActionRow(FireAboutWords.SOURCE, SettingsActivity.SOURCE_PAGE, about = "Opens Ember\u2019s page on GitHub in your browser.", ownSound = true) { a.openSource() }
    ActionRow(FireAboutWords.LICENCES, FireAboutWords.LICENCES_SUB, licences) { a.openLicences() }
    ReadRow(
        "Private by design",
        "No internet access, and nothing you type is kept. If on, clipboard history stays in memory for an hour. Recent emoji stay on this device.",
        end = ListEnd.Last,
    )
    FocusAfter(a.about, about)
    FocusAfter(a.licences, licences)
}

/**
 * A list of choices ([SettingsActivity.pick]: "Controller", and the setup's "Theme"): the kit's dialog with a row for each, the one in use
 * with a lit ember. The buttons arrive through SettingsActivity.pickKey, as with the licences, so the focus behind it stays on its row.
 */
@Composable
private fun ChoiceList(a: SettingsActivity, list: SettingsActivity.Pick) {
    val fp = LocalFire.current
    val anim = LocalAnim.current
    val close by androidx.compose.runtime.rememberUpdatedState(list.close)
    androidx.activity.compose.BackHandler { close(list.cancel) }
    val scroll = rememberScrollState()
    val air = with(LocalDensity.current) { FireSpec.LIST_AIR.toPx() }
    // on a flat screen the list scrolls: the choice with the focus stands clear of the soft edges, or in the middle
    var row by remember { mutableStateOf(0) }
    LaunchedEffect(list.at, row, scroll.viewportSize) {
        if (list.at !in 0 until list.cancel || row == 0 || scroll.viewportSize == 0) return@LaunchedEffect
        val by = fireAirScroll(list.at * row - scroll.value.toFloat(), row.toFloat(), scroll.viewportSize.toFloat(), air)
        if (anim) scroll.animateScrollBy(by) else scroll.scrollBy(by)
    }
    // over the settings the window ends above its hints, and the dimmed layer behind them covers the whole screen (EmberApp); the setup has no hints, its buttons are dimmed too
    val bar = if (LocalHintsShown.current && a.step == null) FireSpec.BAR else 0.dp
    Box(Modifier.fillMaxSize()) {
        // the dimmed layer keeps touches away from what is behind it
        if (bar == 0.dp) FireScrim(fp, Modifier.pointerInput(Unit) { detectTapGestures { } })
        FireDialogCard(
            list.title, fp, Modifier.align(Alignment.Center).padding(bottom = bar),
            content = {
                Column(Modifier.weight(1f, fill = false).fireListFade(scroll).verticalScroll(scroll)) { list.rows.forEachIndexed { i, (name, sub) ->
                    Box(Modifier.onSizeChanged { row = it.height }) { FireSettingRow(
                        name, fp, list.at == i, ember = i == list.now, animate = anim, sub = sub,
                        onTap = { a.tapSound(FireSound.Select); close(i) },
                    ) }
                } }
            },
        ) {
            FireButton("Cancel", fp, list.at == list.cancel, Modifier.semantics(mergeDescendants = true) { }, style = FireButtonStyle.Quiet, animate = anim, onTap = { a.tapSound(FireSound.Back); close(list.cancel) })
        }
        WindowBar(a)
    }
}
