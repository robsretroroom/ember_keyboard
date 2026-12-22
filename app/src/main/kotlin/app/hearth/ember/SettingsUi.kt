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
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun EmberApp(a: SettingsActivity) {
    val look = a.look
    SideEffect { a.colorBars(look.pal) }
    CompositionLocalProvider(LocalPal provides look.pal) {
        Box(Modifier.fillMaxSize().background(look.pal.bg).safeDrawingPadding()) {
            val step = a.step
            if (step != null) key(step) { SetupScreen(a, step) } else SettingsScreen(a)
            if (a.licences) LicencesPopup(a)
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

/** Scroll a list to its very top, for its first element. */
@Composable
fun rememberToTop(scroll: ScrollState): () -> Unit {
    val scope = rememberCoroutineScope()
    // a frame later, so it takes over from the scroll that brings the focused row into view, instead of both stopping halfway
    return remember(scroll) { { scope.launch { delay(32); scroll.animateScrollTo(0) } } }
}

/** A focusable surface: the accent ring shows the controller focus, as in Hearth. */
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
    content: @Composable BoxScope.() -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val p = LocalPal.current
    Box(
        modifier
            .then(if (reveal) Modifier.reveal(onFocus) else Modifier)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged { focused = it.isFocused }
            // a shadow under a see-through surface shows through it as a grey frame, so only solid surfaces get one
            .then(if ((elevated || focused) && bg.alpha == 1f) Modifier.shadow(if (focused) 6.dp else 1.5.dp, shape) else Modifier)
            .clip(shape).background(bg)
            .then(if (focused) Modifier.border(if (bg == p.accent) 3.dp else 2.dp, if (bg == p.accent) p.text else p.accent, shape) else Modifier)
            .clickable(enabled = enabled, interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        content = content,
    )
}

@Composable
fun Pill(label: String, primary: Boolean = false, enabled: Boolean = true, focusRequester: FocusRequester? = null, onFocus: () -> Unit = {}, onClick: () -> Unit) {
    val p = LocalPal.current
    FocusBox(
        onClick, Modifier.height(40.dp).alpha(if (enabled) 1f else 0.5f), RoundedCornerShape(50),
        bg = if (primary) p.accent else p.btn, enabled = enabled, focusRequester = focusRequester, reveal = false, onFocus = onFocus,
    ) {
        T(label, Modifier.align(Alignment.Center).padding(horizontal = 18.dp), size = 14.sp, weight = FontWeight.SemiBold,
            color = if (primary) p.onAccent else p.text, maxLines = 1)
    }
}

@Composable
private fun Toggle(on: Boolean) {
    val p = LocalPal.current
    Box(Modifier.size(46.dp, 26.dp).clip(RoundedCornerShape(50)).background(if (on) p.accent else p.btn)) {
        Box(
            Modifier.padding(3.dp).size(20.dp).align(if (on) Alignment.CenterEnd else Alignment.CenterStart)
                .clip(RoundedCornerShape(50)).background(if (on) p.onAccent else p.sub),
        )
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

@Composable
fun ToggleRow(title: String, desc: String?, on: Boolean, focusRequester: FocusRequester? = null, onFocus: () -> Unit = {}, onChange: (Boolean) -> Unit) {
    FocusBox({ onChange(!on) }, Modifier.fillMaxWidth().heightIn(min = 52.dp), focusRequester = focusRequester, onFocus = onFocus) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            RowText(title, desc, Modifier.weight(1f))
            Spacer(Modifier.width(16.dp))
            Toggle(on)
        }
    }
}

@Composable
fun ActionRow(title: String, desc: String?, focusRequester: FocusRequester? = null, onFocus: () -> Unit = {}, enabled: Boolean = true, onClick: () -> Unit) {
    val p = LocalPal.current
    FocusBox(onClick, Modifier.fillMaxWidth().heightIn(min = 52.dp), enabled = enabled, focusRequester = focusRequester, onFocus = onFocus) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp).alpha(if (enabled) 1f else 0.6f), verticalAlignment = Alignment.CenterVertically) {
            RowText(title, desc, Modifier.weight(1f))
            EIcon(Ic.Right, p.sub, 18.dp)
        }
    }
}

/** A row of plain information. It can still be focused, so the controller reaches every part of a list. */
@Composable
fun InfoRow(title: String, desc: String?, focusRequester: FocusRequester? = null, onFocus: () -> Unit = {}) {
    FocusBox({}, Modifier.fillMaxWidth().heightIn(min = 52.dp), focusRequester = focusRequester, onFocus = onFocus) {
        RowText(title, desc, Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
    }
}

/** A row with a choice of a few options; each option is its own focus stop. */
@Composable
fun SegRow(title: String, desc: String?, options: List<String>, selected: Int, enabled: Boolean = true, focusRequester: FocusRequester? = null, onFocus: () -> Unit = {}, onSelect: (Int) -> Unit) {
    val p = LocalPal.current
    Box(Modifier.reveal(onFocus).fillMaxWidth().heightIn(min = 52.dp).shadow(1.5.dp, RoundedCornerShape(12.dp)).clip(RoundedCornerShape(12.dp)).background(p.surface)) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp).alpha(if (enabled) 1f else 0.6f), verticalAlignment = Alignment.CenterVertically) {
            RowText(title, desc, Modifier.weight(1f))
            Spacer(Modifier.width(12.dp))
            Row(Modifier.clip(RoundedCornerShape(50)).background(p.btn).padding(3.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                options.forEachIndexed { i, o ->
                    val on = i == selected
                    FocusBox(
                        { onSelect(i) }, Modifier.height(30.dp), RoundedCornerShape(50), bg = if (on) p.accent else Color.Transparent,
                        elevated = false, enabled = enabled, focusRequester = if (i == 0) focusRequester else null, reveal = false,
                    ) {
                        T(o, Modifier.align(Alignment.Center).padding(horizontal = 12.dp), size = 13.sp, weight = FontWeight.SemiBold,
                            color = if (on) p.onAccent else p.sub, maxLines = 1)
                    }
                }
            }
        }
    }
}

fun hint(key: String, label: String, action: (() -> Unit)? = null): Triple<String, String, (() -> Unit)?> = Triple(key, label, action)

/** The bottom bar. A hint with an action is a controller stop too, with the same focus ring as every other control. */
@Composable
fun HintBar(hints: List<Triple<String, String, (() -> Unit)?>>) {
    Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
        hints.forEach { (k, l, action) ->
            if (action != null) {
                FocusBox(action, shape = RoundedCornerShape(50), bg = Color.Transparent, elevated = false, reveal = false) {
                    Box(Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) { Hint(k, l) }
                }
            } else {
                Box(Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) { Hint(k, l) }
            }
            Spacer(Modifier.width(8.dp))
        }
    }
}

// ---------------------------------------------------------------- settings

@Composable
private fun SettingsScreen(a: SettingsActivity) {
    val first = remember { FocusRequester() }
    LaunchedEffect(a.tab) { runCatching { first.requestFocus() } }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 600.dp
        val side = if (wide) 28.dp else 20.dp
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(start = side, end = side, top = 14.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Logo(34.dp)
                Spacer(Modifier.width(12.dp))
                T("Settings", Modifier.weight(1f), size = 20.sp, weight = FontWeight.Bold, maxLines = 1)
                // settings save as they change, so leaving is only "Done"
                Pill("Done", primary = true) { a.finish() }
            }
            if (wide) {
                Row(Modifier.weight(1f).padding(horizontal = side), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    Column(Modifier.width(178.dp).fillMaxHeight().verticalScroll(rememberScrollState()).padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SettingsActivity.TABS.forEachIndexed { i, name -> SideTab(name, i == a.tab) { a.tab = i } }
                    }
                    Page(a, first, Modifier.weight(1f))
                }
            } else {
                // an upright screen: the pages in a row that scrolls sideways, the chosen one always in view
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = side, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SettingsActivity.TABS.forEachIndexed { i, name -> TopTab(name, i == a.tab) { a.tab = i } }
                }
                Page(a, first, Modifier.weight(1f).padding(horizontal = side))
            }
            val l = a.look
            val page = if (wide) listOf(hint("L1+R1", "Page")) else emptyList()
            HintBar(
                listOf(hint(l.letter(Pad.CONFIRM), "Choose"), hint(l.letter(Pad.BACK), "Back") { a.onBackPressedDispatcher.onBackPressed() }) +
                    page + hint("Start", "Done") { a.finish() },
            )
        }
    }
}

@Composable
private fun SideTab(name: String, on: Boolean, onClick: () -> Unit) {
    val p = LocalPal.current
    FocusBox(onClick, Modifier.fillMaxWidth().height(44.dp), bg = if (on) p.surface2 else Color.Transparent, elevated = false) {
        T(name, Modifier.align(Alignment.CenterStart).padding(horizontal = 16.dp), size = 15.sp, weight = FontWeight.Medium, color = if (on) p.accent else p.text, maxLines = 1)
    }
}

@Composable
private fun TopTab(name: String, on: Boolean, onClick: () -> Unit) {
    val p = LocalPal.current
    val req = remember { BringIntoViewRequester() }
    LaunchedEffect(on) { if (on) runCatching { req.bringIntoView() } }
    FocusBox(onClick, Modifier.height(40.dp).bringIntoViewRequester(req), RoundedCornerShape(50), bg = if (on) p.accent else p.surface, elevated = false) {
        T(name, Modifier.align(Alignment.Center).padding(horizontal = 15.dp), size = 14.sp, weight = FontWeight.SemiBold, color = if (on) p.onAccent else p.sub, maxLines = 1)
    }
}

@Composable
private fun Page(a: SettingsActivity, first: FocusRequester, modifier: Modifier) {
    val scroll = remember(a.tab) { ScrollState(0) }
    val top = rememberToTop(scroll)
    Column(modifier.fillMaxHeight().verticalScroll(scroll).padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (a.tab) {
            0 -> LookTab(a, first, top)
            1 -> TypingTab(a, first, top)
            2 -> ControllerTab(a, first, top)
            3 -> FeelTab(a, first, top)
            else -> AboutTab(a, first, top)
        }
    }
}

/** Shown while another keyboard is chosen: the settings stay open, and this leads back to Ember. */
@Composable
private fun NotYourKeyboard(a: SettingsActivity) {
    val p = LocalPal.current
    val on = remember(a.tick) { a.enabled() }
    if (on && remember(a.tick) { a.selected() }) return
    Row(
        Modifier.reveal().fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.surface2).border(1.dp, p.line, RoundedCornerShape(14.dp))
            .padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowText(
            if (on) "Ember is not your keyboard right now" else "Ember is turned off",
            if (on) "Another keyboard is chosen. Your settings are kept." else "Turn it on in Android’s keyboard list. Your settings are kept.", Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        if (on) Pill("Choose keyboard", primary = true) { a.showPicker() } else Pill("Open settings", primary = true) { a.openKeyboardSettings() }
    }
}

/** A row of keys at the chosen size and in the colours of the theme. */
@Composable
private fun Preview(keySize: Int) {
    val p = LocalPal.current
    Row(Modifier.fillMaxWidth().shadow(1.5.dp, RoundedCornerShape(14.dp)).clip(RoundedCornerShape(14.dp)).background(p.surface).padding(8.dp)) {
        val keys = listOf(K("", Act.Shift, 1.4f, Ic.Shift, KStyle.Mod)) + "asdfghjk".map { K(it.toString(), Act.Space) } + K("Go", Act.Enter, 2f, null, KStyle.Accent)
        keys.forEachIndexed { i, k -> FireKeyCap(k, i == 5, keyHeight(keySize), Modifier.weight(k.w)) {} }
    }
}

/** Under a Hearth switch that is on, when Hearth does not answer. */
private fun noHearth(what: String) =
    if (HearthTheme.installed) "Update Hearth to use this. It needs version 0.2.0 or newer." else "Hearth not found. Choosing $what below turns this off."

@Composable
private fun LookTab(a: SettingsActivity, first: FocusRequester, top: () -> Unit) {
    // the settings live outside Compose, and Compose skips a page whose inputs did not change: reading tick here redraws it after every change
    @Suppress("UNUSED_VARIABLE") val tick = a.tick
    val pr = a.prefs
    val match = pr.matchHearth
    val missing = remember(a.tick) { HearthTheme.status == HearthTheme.Status.MISSING }
    // while Hearth sets the colours, show its choice, greyed out
    val locked = match && !missing
    val hearth = remember(a.tick) { HearthLook.load(pr.hearthLook) }
    NotYourKeyboard(a)
    Preview(pr.keySize)
    val desc = when {
        !match -> "Off. Ember uses the theme and accent you choose below"
        missing -> noHearth("a theme or accent")
        else -> "Ember follows Hearth’s theme and accent"
    }
    ToggleRow("Match Hearth", desc, match, first, top) { pr.matchHearth = it; a.refresh() }
    val theme = if (!locked || hearth == null) pr.themeIndex else when (hearth.mode) {
        "light" -> 0
        "dark" -> 1
        "amoled" -> 2
        else -> if (hearth.pal.dark) 1 else 0
    }
    SegRow("Theme", if (locked) SET_BY_HEARTH else null, listOf("Light", "Dark", "AMOLED"), theme, enabled = !locked) {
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
}

private const val SET_BY_HEARTH = "Set by Hearth"

@Composable
private fun AccentRow(selected: Int, desc: String, enabled: Boolean, onSelect: (Int) -> Unit) {
    val p = LocalPal.current
    Column(
        Modifier.reveal().fillMaxWidth().shadow(1.5.dp, RoundedCornerShape(12.dp)).clip(RoundedCornerShape(12.dp)).background(p.surface)
            .padding(horizontal = 12.dp, vertical = 10.dp).alpha(if (enabled) 1f else 0.6f),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            T("Accent", size = 15.sp, weight = FontWeight.SemiBold)
            Spacer(Modifier.width(10.dp))
            T(desc, size = 13.sp, color = p.sub)
        }
        BoxWithConstraints {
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

/** One accent colour. The chosen one is bigger, outlined and ticked; the focus ring sits around it with a gap. */
@Composable
private fun Swatch(c: Color, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val p = LocalPal.current
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(9.dp)
    Box(
        Modifier.size(34.dp)
            .onFocusChanged { focused = it.isFocused }
            .then(if (focused) Modifier.border(2.dp, p.accent, RoundedCornerShape(12.dp)) else Modifier)
            .clickable(enabled = enabled, interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(if (selected) 28.dp else 20.dp)
                .then(if (selected) Modifier.shadow(3.dp, shape) else Modifier)
                .clip(shape).background(c)
                .then(if (selected) Modifier.border(2.dp, p.text, shape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) EIcon(Ic.Check, Color(0xFF1B1409), 16.dp)
        }
    }
}

@Composable
private fun TypingTab(a: SettingsActivity, first: FocusRequester, top: () -> Unit) {
    // the settings live outside Compose, and Compose skips a page whose inputs did not change: reading tick here redraws it after every change
    @Suppress("UNUSED_VARIABLE") val tick = a.tick
    val pr = a.prefs
    ToggleRow("Capital letter at the start of a sentence", "Shift turns on by itself where a sentence begins", pr.autoCaps, first, top) { pr.autoCaps = it; a.refresh() }
    ToggleRow("Double space types a period", "Space twice after a word adds “. ”", pr.doubleSpace) { pr.doubleSpace = it; a.refresh() }
    InfoRow("Layout", "English, QWERTY. Symbols with R1, edit tools with Select. Number fields get a number pad.")
    InfoRow("Accents", "Hold ${a.look.letter(Pad.CONFIRM)} on a letter, or touch and hold it, for ä, ö, ü, ß, é and more.")
}

@Composable
private fun ControllerTab(a: SettingsActivity, first: FocusRequester, top: () -> Unit) {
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
    val desc = when {
        !follow -> "Off. Ember uses the confirm button you choose below"
        missing -> noHearth("a confirm button")
        silent -> "This Hearth does not send its button layout, so Ember uses its own"
        else -> "If you change it in Hearth, Ember follows"
    }
    ToggleRow("Use Hearth’s button layout", desc, follow, first, top) { pr.hearthLayout = it; a.refresh() }
    ActionRow("Confirm button", if (locked) SET_BY_HEARTH else "Press the button you want to confirm with", enabled = !locked) { a.openFromSettings(SetupStep.CONFIRM) }
    SegRow("Letter on your confirm button", "For the hints and the tour", listOf("A", "B"), if (l.letter(Pad.CONFIRM) == "A") 0 else 1) { a.chooseLetter(if (it == 0) "A" else "B") }
    ToggleRow("Hold ${l.letter(Pad.X)} to keep deleting", null, pr.holdXRepeat) { pr.holdXRepeat = it; a.refresh() }
    ToggleRow("Left stick moves between keys", "Like the D-pad", pr.stickMoves) { pr.stickMoves = it; a.refresh() }
    ToggleRow("L2 and R2 move the cursor", "One letter at a time", pr.triggersCursor) { pr.triggersCursor = it; a.refresh() }
    ToggleRow("Speed up while holding", "Holding the D-pad or the stick moves faster and faster. Off: always the same speed", pr.speedUp) { pr.speedUp = it; a.refresh() }
    ToggleRow("Wrap round at the top and bottom", "Up from the top row goes to the bottom one", pr.wrapRows) { pr.wrapRows = it; a.refresh() }
    ToggleRow("Start on the last key used", "Otherwise the focus starts on G", pr.startLastKey) {
        pr.startLastKey = it
        if (!it) pr.lastKey = ""
        a.refresh()
    }
}

@Composable
private fun FeelTab(a: SettingsActivity, first: FocusRequester, top: () -> Unit) {
    // the settings live outside Compose, and Compose skips a page whose inputs did not change: reading tick here redraws it after every change
    @Suppress("UNUSED_VARIABLE") val tick = a.tick
    val pr = a.prefs
    ToggleRow("Vibrate on each key", null, pr.haptics, first, top) { pr.haptics = it; a.refresh() }
    ToggleRow("Key click sound", "Uses Android’s keyboard sounds", pr.clickSound) { pr.clickSound = it; a.refresh() }
}

@Composable
private fun AboutTab(a: SettingsActivity, first: FocusRequester, top: () -> Unit) {
    // the settings live outside Compose, and Compose skips a page whose inputs did not change: reading tick here redraws it after every change
    @Suppress("UNUSED_VARIABLE") val tick = a.tick
    InfoRow("Ember ${BuildConfig.VERSION_NAME} \"${BuildConfig.UPDATE_NAME}\"", "A controller-first keyboard in Hearth’s design. Source: github.com/robsretroroom/ember_keyboard", first, top)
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
        "Ember has no internet access. What you type stays on your device, and nothing is learned or saved from password fields.",
    )
    ActionRow("Take the tour", "The buttons and the edit tools, with a field to try them") { a.openFromSettings(SetupStep.TOUR_TYPE) }
    ActionRow("Android keyboard list", "Turn keyboards on or off") { a.openKeyboardSettings() }
}
