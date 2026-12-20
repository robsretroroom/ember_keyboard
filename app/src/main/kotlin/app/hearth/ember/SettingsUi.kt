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
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.getValue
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
    val tick = a.tick
    val look = a.look
    CompositionLocalProvider(LocalPal provides look.pal) {
        Box(Modifier.fillMaxSize().background(look.pal.bg).safeDrawingPadding()) {
            val enabled = remember(tick) { a.enabled() }
            val selected = remember(tick) { a.selected() }
            if (a.forceSetup || !a.prefs.setupDone || !enabled || !selected) SetupScreen(a, enabled, selected)
            else SettingsScreen(a)
            if (a.learning != null) LearnOverlay()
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
    return remember(scroll) { { scope.launch { scroll.animateScrollTo(0) } } }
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
            .then(if (elevated || focused) Modifier.shadow(if (focused) 6.dp else 1.5.dp, shape) else Modifier)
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
private fun RowText(title: String, desc: String?, modifier: Modifier = Modifier) {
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
fun ActionRow(title: String, desc: String?, focusRequester: FocusRequester? = null, onFocus: () -> Unit = {}, onClick: () -> Unit) {
    val p = LocalPal.current
    FocusBox(onClick, Modifier.fillMaxWidth().heightIn(min = 52.dp), focusRequester = focusRequester, onFocus = onFocus) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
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
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp).alpha(if (enabled) 1f else 0.5f), verticalAlignment = Alignment.CenterVertically) {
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

private fun hint(key: String, label: String, action: (() -> Unit)? = null): Triple<String, String, (() -> Unit)?> = Triple(key, label, action)

/** The bottom bar. A hint with an action is a controller stop too, with the same focus ring as every other control. */
@Composable
private fun HintBar(hints: List<Triple<String, String, (() -> Unit)?>>) {
    Row(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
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

@Composable
private fun LearnOverlay() {
    val p = LocalPal.current
    Box(Modifier.fillMaxSize().background(Color(0xB3000000)), contentAlignment = Alignment.Center) {
        Column(
            Modifier.shadow(12.dp, RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(p.surface).padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            T("Press the button you use to confirm", size = 18.sp, weight = FontWeight.Bold)
            T("The bottom or the right face button", size = 14.sp, color = p.sub)
        }
    }
}

// ---------------------------------------------------------------- setup

@Composable
private fun SetupScreen(a: SettingsActivity, enabled: Boolean, selected: Boolean) {
    val p = LocalPal.current
    val first = remember { FocusRequester() }
    BackHandler(enabled = a.forceSetup && enabled && selected) { a.forceSetup = false }
    LaunchedEffect(enabled, selected) { runCatching { first.requestFocus() } }
    val step = when { !enabled -> 0; !selected -> 1; else -> 2 }
    val scroll = rememberScrollState()
    val top = rememberToTop(scroll)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val panelW = maxWidth * 0.36f
        val wide = maxWidth > 640.dp
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.weight(1f)) {
                if (wide) {
                    Column(
                        Modifier.width(panelW).fillMaxHeight().background(p.surface),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                    ) {
                        Logo(128.dp)
                        Spacer(Modifier.height(18.dp))
                        T("Ember", size = 26.sp, weight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        T("Type anywhere with your controller", size = 14.sp, color = p.sub)
                        Spacer(Modifier.height(18.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            repeat(3) { i ->
                                Box(Modifier.size(if (i == step) 22.dp else 6.dp, 6.dp).clip(RoundedCornerShape(3.dp)).background(if (i == step) p.accent else p.btn))
                            }
                        }
                    }
                }
                Column(
                    Modifier.weight(1f).fillMaxHeight().verticalScroll(scroll).padding(horizontal = 32.dp, vertical = 26.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (!wide) Row(verticalAlignment = Alignment.CenterVertically) {
                        Logo(40.dp); Spacer(Modifier.width(10.dp)); T("Ember", size = 22.sp, weight = FontWeight.Bold)
                    }
                    T("Turn the keyboard on", size = 24.sp, weight = FontWeight.Bold)
                    T(
                        "Android asks you to do this once. Android will warn that a keyboard can see what you type. " +
                            "Ember has no internet access, so nothing you type can leave your device.",
                        size = 14.sp, color = p.sub, lineHeight = 20.sp,
                    )
                    // step 1 is the first stop of the list, whether it is a finished card or its buttons: it scrolls to the top
                    Step(1, "Enable Ember", if (enabled) "Done" else "Turn Ember on in Android’s keyboard list, or use root", enabled, step == 0, if (enabled) top else null) {
                        if (!enabled) {
                            Pill("Open settings", primary = true, focusRequester = first, onFocus = top) { a.openKeyboardSettings() }
                            Pill("Use root", onFocus = top) { a.useRoot() }
                        }
                    }
                    Step(2, "Make it your keyboard", if (selected) "Done" else "Pick Ember in the list Android shows", selected, step == 1, if (selected) ({}) else null) {
                        if (!selected) Pill("Choose keyboard", primary = enabled, enabled = enabled, focusRequester = if (step == 1) first else null) { a.showPicker() }
                    }
                    Step(3, "Try it", "Type a few letters to check your buttons", false, step == 2, if (step == 2) null else ({})) {
                        if (step == 2) Pill("Finish", primary = true) {
                            a.prefs.setupDone = true
                            a.forceSetup = false
                            a.refresh()
                        }
                    }
                    if (step == 2) TryField(first)
                }
            }
            HintBar(listOf(hint("A", "Choose"), hint("B", "Back") { a.onBackPressedDispatcher.onBackPressed() }))
        }
    }
}

/**
 * One setup step. A step without buttons is itself a focus stop (cardFocus is then its onFocus), so the controller
 * can always walk the whole list; a step with buttons scrolls fully into view when one of them is focused.
 */
@Composable
private fun Step(n: Int, title: String, desc: String, done: Boolean, current: Boolean, cardFocus: (() -> Unit)?, buttons: @Composable () -> Unit) {
    val p = LocalPal.current
    val shape = RoundedCornerShape(14.dp)
    val inner: @Composable () -> Unit = {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(30.dp).clip(RoundedCornerShape(50)).background(if (done) p.accent else p.btn), contentAlignment = Alignment.Center) {
                if (done) EIcon(Ic.Check, p.onAccent, 18.dp) else T("$n", size = 14.sp, weight = FontWeight.Bold)
            }
            Spacer(Modifier.width(14.dp))
            RowText(title, desc, Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { buttons() }
        }
    }
    val fade = Modifier.alpha(if (done || current) 1f else 0.62f)
    if (cardFocus != null) {
        FocusBox({}, Modifier.fillMaxWidth().then(fade), shape, onFocus = cardFocus) { inner() }
    } else {
        Box(
            Modifier.reveal().fillMaxWidth().shadow(1.5.dp, shape).clip(shape).background(p.surface)
                .then(if (current) Modifier.border(2.dp, p.accent.copy(alpha = 0.55f), shape) else Modifier).then(fade),
        ) { inner() }
    }
}

/**
 * The test field. A (the centre of the D-pad here) opens the keyboard again after B closed it,
 * and up and down always leave the field, so the setup can be continued.
 */
@Composable
private fun TryField(focusRequester: FocusRequester) {
    val p = LocalPal.current
    var text by remember { mutableStateOf("") }
    var focused by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val shape = RoundedCornerShape(12.dp)
    BasicTextField(
        text, { text = it },
        Modifier.reveal().fillMaxWidth().focusRequester(focusRequester).onFocusChanged { focused = it.isFocused }
            .onPreviewKeyEvent { e ->
                when (e.key) {
                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                        if (e.type == KeyEventType.KeyUp) keyboard?.show()
                        true
                    }
                    Key.DirectionUp -> { if (e.type == KeyEventType.KeyDown) focusManager.moveFocus(FocusDirection.Up); true }
                    Key.DirectionDown -> { if (e.type == KeyEventType.KeyDown) focusManager.moveFocus(FocusDirection.Down); true }
                    else -> false
                }
            },
        textStyle = TextStyle(color = p.text, fontSize = 18.sp),
        cursorBrush = SolidColor(p.accent),
        singleLine = true,
        decorationBox = { inner ->
            Box(
                Modifier.fillMaxWidth().height(48.dp).clip(shape).background(p.surface)
                    .border(2.dp, if (focused) p.accent else p.btn, shape).padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (text.isEmpty()) T("Press A here, then type", size = 16.sp, color = p.sub)
                inner()
            }
        },
    )
}

// ---------------------------------------------------------------- settings

@Composable
private fun SettingsScreen(a: SettingsActivity) {
    val p = LocalPal.current
    val first = remember { FocusRequester() }
    LaunchedEffect(a.tab) { runCatching { first.requestFocus() } }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth > 760.dp
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(start = 28.dp, end = 28.dp, top = 20.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Logo(34.dp)
                Spacer(Modifier.width(12.dp))
                T("Ember settings", size = 20.sp, weight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                // settings save as they change, so leaving is only "Done"
                Pill("Done", primary = true) { a.finish() }
            }
            Row(Modifier.padding(start = 28.dp, end = 28.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.tap { a.tab = (a.tab + SettingsActivity.TABS.size - 1) % SettingsActivity.TABS.size }) { Glyph("L1") }
                SettingsActivity.TABS.forEachIndexed { i, name ->
                    val on = i == a.tab
                    FocusBox({ a.tab = i }, Modifier.height(34.dp), RoundedCornerShape(50), bg = if (on) p.accent else Color.Transparent, elevated = false) {
                        T(name, Modifier.align(Alignment.Center).padding(horizontal = 14.dp), size = 14.sp, weight = FontWeight.SemiBold,
                            color = if (on) p.onAccent else p.sub, maxLines = 1)
                    }
                }
                Box(Modifier.tap { a.tab = (a.tab + 1) % SettingsActivity.TABS.size }) { Glyph("R1") }
            }
            Row(Modifier.weight(1f).padding(horizontal = 28.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                val scroll = remember(a.tab) { ScrollState(0) }
                val top = rememberToTop(scroll)
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(scroll).padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (a.tab) {
                        0 -> LookTab(a, first, top)
                        1 -> TypingTab(a, first, top)
                        2 -> ControllerTab(a, first, top)
                        3 -> FeelTab(a, first, top)
                        else -> AboutTab(a, first, top)
                    }
                }
                if (wide && a.tab == 0) Preview(a.prefs.keySize)
                if (wide && a.tab == 2) ButtonList()
            }
            HintBar(listOf(hint("A", "Change"), hint("B", "Back") { a.onBackPressedDispatcher.onBackPressed() }, hint("Start", "Done") { a.finish() }))
        }
    }
}

@Composable
private fun LookTab(a: SettingsActivity, first: FocusRequester, top: () -> Unit) {
    val pr = a.prefs
    val live = remember(a.tick) { HearthLink.read(a) }
    val backup = remember(a.tick) { HearthBackup.read(a, pr) }
    val fromHearth = pr.matchHearth && (live != null || backup != null)
    val desc = when {
        live != null -> "Uses Hearth’s theme and accent colour"
        backup != null -> "Uses Hearth’s colours from its backup of ${HearthBackup.label(backup.name)}"
        pr.hearthFolder.isNotEmpty() -> "No Hearth backup in that folder yet. Make one in Hearth’s settings, under Backup."
        else -> "Choose Hearth’s folder below, and Ember reads Hearth’s colours from its newest backup"
    }
    ToggleRow("Match Hearth", desc, pr.matchHearth, first, top) { pr.matchHearth = it; a.refresh() }
    ActionRow(
        "Hearth’s folder",
        if (pr.hearthFolder.isEmpty()) "Pick Documents/Hearth. Ember can read that folder and nothing else."
        else "Documents/Hearth is picked. A new backup in Hearth updates Ember’s colours.",
    ) { a.pickHearthFolder() }
    SegRow("Theme", null, listOf("Light", "Dark", "AMOLED"), pr.themeIndex, enabled = !fromHearth) { pr.themeIndex = it; a.refresh() }
    AccentRow(pr.accent, enabled = !fromHearth) { pr.accent = it; a.refresh() }
    SegRow("Key size", null, listOf("Small", "Medium", "Large"), pr.keySize) { pr.keySize = it; a.refresh() }
    ToggleRow("Show button hints", "The bar under the keys", pr.showHints) { pr.showHints = it; a.refresh() }
}

@Composable
private fun AccentRow(selected: Int, enabled: Boolean, onSelect: (Int) -> Unit) {
    val p = LocalPal.current
    Column(
        Modifier.reveal().fillMaxWidth().shadow(1.5.dp, RoundedCornerShape(12.dp)).clip(RoundedCornerShape(12.dp)).background(p.surface)
            .padding(horizontal = 12.dp, vertical = 10.dp).alpha(if (enabled) 1f else 0.5f),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            T("Accent", size = 15.sp, weight = FontWeight.SemiBold)
            Spacer(Modifier.width(10.dp))
            T(accentNames.getOrElse(selected) { "" }, size = 13.sp, color = p.sub)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            accentColors.forEachIndexed { i, c -> Swatch(c, i == selected, enabled) { onSelect(i) } }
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
    val pr = a.prefs
    ToggleRow("Capital letter at the start of a sentence", "Shift turns on by itself where a sentence begins", pr.autoCaps, first, top) { pr.autoCaps = it; a.refresh() }
    ToggleRow("Double space types a period", "Space twice after a word adds “. ”", pr.doubleSpace) { pr.doubleSpace = it; a.refresh() }
    InfoRow("Layout", "English, QWERTY. Symbols with R1, edit tools with Select.")
}

@Composable
private fun ControllerTab(a: SettingsActivity, first: FocusRequester, top: () -> Unit) {
    val pr = a.prefs
    val hearth = remember(a.tick) { HearthLink.read(a) ?: HearthBackup.read(a, pr)?.look }
    val desc = when (pr.buttonLayout) {
        1 -> "Switch layout: confirm is the right button"
        2 -> "Xbox layout: confirm is the bottom button"
        else -> if (hearth != null) "Same as Hearth: " + (if (hearth.nintendo) "Switch layout, confirm on the right" else "Xbox layout, confirm at the bottom")
        else "Hearth’s layout is unknown until you pick Hearth’s folder (Look tab): Xbox layout for now"
    }
    SegRow("Button layout", desc, listOf("Hearth", "Switch", "Xbox"), pr.buttonLayout, focusRequester = first, onFocus = top) { pr.buttonLayout = it; a.refresh() }
    ActionRow("Find my confirm button", "Press the button you use to confirm, and Ember sets the layout") {
        a.learning = { code ->
            pr.buttonLayout = if (code == KeyEvent.KEYCODE_BUTTON_B) 1 else 2
            a.learning = null
            a.refresh()
        }
    }
    ToggleRow("Hold X to keep deleting", null, pr.holdXRepeat) { pr.holdXRepeat = it; a.refresh() }
    ToggleRow("Left stick moves between keys", "Like the D-pad", pr.stickMoves) { pr.stickMoves = it; a.refresh() }
    ToggleRow("L2 / R2 move the cursor", "One letter at a time", pr.triggersCursor) { pr.triggersCursor = it; a.refresh() }
    ToggleRow("Start on the last key used", "Otherwise focus starts on G", pr.startLastKey) { pr.startLastKey = it; a.refresh() }
}

@Composable
private fun FeelTab(a: SettingsActivity, first: FocusRequester, top: () -> Unit) {
    val pr = a.prefs
    ToggleRow("Vibrate on each key", null, pr.haptics, first, top) { pr.haptics = it; a.refresh() }
    ToggleRow("Key click sound", "Uses Android’s keyboard sounds", pr.clickSound) { pr.clickSound = it; a.refresh() }
}

@Composable
private fun AboutTab(a: SettingsActivity, first: FocusRequester, top: () -> Unit) {
    InfoRow("Ember ${BuildConfig.VERSION_NAME}", "A controller-first keyboard in Hearth’s design. Source: github.com/robsretroroom/ember_keyboard", first, top)
    InfoRow(
        "Private by design",
        "Ember has no internet access. What you type stays on your device, and nothing is learned or saved from password fields.",
    )
    InfoRow("Licence", "GNU General Public License v3.0")
    ActionRow("Android keyboard list", "Turn keyboards on or off") { a.openKeyboardSettings() }
    ActionRow("Run setup again", null) { a.forceSetup = true }
}

@Composable
private fun Preview(keySize: Int) {
    val p = LocalPal.current
    Column(Modifier.width(300.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        T("PREVIEW", size = 11.sp, color = p.sub, weight = FontWeight.SemiBold)
        Column(Modifier.fillMaxWidth().shadow(1.5.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp)).background(p.surface).padding(10.dp)) {
            val rows = listOf(
                "qwert".map { K(it.toString(), Act.Space) },
                "asdfg".map { K(it.toString(), Act.Space) },
                listOf(K("", Act.Shift, 1.4f, Ic.Shift, KStyle.Mod), K("z", Act.Space), K("x", Act.Space), K("", Act.Delete, 1.4f, Ic.Delete, KStyle.Mod)),
                listOf(K("", Act.Space, 3f), K("Go", Act.Enter, 2f, null, KStyle.Accent)),
            )
            rows.forEachIndexed { r, keys ->
                Row(Modifier.fillMaxWidth()) {
                    keys.forEachIndexed { c, k -> KeyCap(k, r == 1 && c == 2, keyHeight(keySize), Modifier.weight(k.w)) {} }
                }
            }
        }
        T("Shown at the key size you chose. Theme and accent come from Hearth while Match Hearth is on; turn it off to pick your own.", size = 12.sp, color = p.sub, lineHeight = 17.sp)
    }
}

@Composable
private fun ButtonList() {
    val p = LocalPal.current
    val items = listOf(
        "A" to "Type the key", "X" to "Delete", "Y" to "Space", "B" to "Close the keyboard", "L1" to "Shift",
        "R1" to "Symbols", "L2 / R2" to "Move the cursor", "Select" to "Edit tools", "Start" to "Enter, Search, Next or Done",
    )
    Column(Modifier.width(300.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        T("BUTTONS", size = 11.sp, color = p.sub, weight = FontWeight.SemiBold)
        Column(
            Modifier.fillMaxWidth().shadow(1.5.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp)).background(p.surface).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items.forEach { (k, l) ->
                Row(verticalAlignment = Alignment.CenterVertically) { Glyph(k); Spacer(Modifier.width(10.dp)); T(l, size = 14.sp, weight = FontWeight.Medium) }
            }
        }
    }
}
