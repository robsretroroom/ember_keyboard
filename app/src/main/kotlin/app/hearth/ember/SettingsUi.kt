package app.hearth.ember

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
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
    content: @Composable BoxScope.() -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val p = LocalPal.current
    Box(
        modifier
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged { focused = it.isFocused }
            .then(if (elevated || focused) Modifier.shadow(if (focused) 6.dp else 1.5.dp, shape) else Modifier)
            .clip(shape).background(bg)
            .then(if (focused) Modifier.border(2.dp, p.accent, shape) else Modifier)
            .clickable(enabled = enabled, interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        content = content,
    )
}

@Composable
fun Pill(label: String, primary: Boolean = false, enabled: Boolean = true, focusRequester: FocusRequester? = null, onClick: () -> Unit) {
    val p = LocalPal.current
    FocusBox(
        onClick, Modifier.height(40.dp).alpha(if (enabled) 1f else 0.5f), RoundedCornerShape(50),
        bg = if (primary) p.accent else p.btn, enabled = enabled, focusRequester = focusRequester,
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
fun ToggleRow(title: String, desc: String?, on: Boolean, focusRequester: FocusRequester? = null, onChange: (Boolean) -> Unit) {
    FocusBox({ onChange(!on) }, Modifier.fillMaxWidth().heightIn(min = 52.dp), focusRequester = focusRequester) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            RowText(title, desc, Modifier.weight(1f))
            Spacer(Modifier.width(16.dp))
            Toggle(on)
        }
    }
}

@Composable
fun ActionRow(title: String, desc: String?, focusRequester: FocusRequester? = null, onClick: () -> Unit) {
    val p = LocalPal.current
    FocusBox(onClick, Modifier.fillMaxWidth().heightIn(min = 52.dp), focusRequester = focusRequester) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            RowText(title, desc, Modifier.weight(1f))
            EIcon(Ic.Right, p.sub, 18.dp)
        }
    }
}

/** A row that is not a control: plain information. */
@Composable
fun InfoRow(title: String, desc: String?) {
    val p = LocalPal.current
    Box(Modifier.fillMaxWidth().heightIn(min = 52.dp).shadow(1.5.dp, RoundedCornerShape(12.dp)).clip(RoundedCornerShape(12.dp)).background(p.surface)) {
        RowText(title, desc, Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
    }
}

/** A row with a choice of a few options; each option is its own focus stop. */
@Composable
fun SegRow(title: String, desc: String?, options: List<String>, selected: Int, enabled: Boolean = true, focusRequester: FocusRequester? = null, onSelect: (Int) -> Unit) {
    val p = LocalPal.current
    Box(Modifier.fillMaxWidth().heightIn(min = 52.dp).shadow(1.5.dp, RoundedCornerShape(12.dp)).clip(RoundedCornerShape(12.dp)).background(p.surface)) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp).alpha(if (enabled) 1f else 0.5f), verticalAlignment = Alignment.CenterVertically) {
            RowText(title, desc, Modifier.weight(1f))
            Spacer(Modifier.width(12.dp))
            Row(Modifier.clip(RoundedCornerShape(50)).background(p.btn).padding(3.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                options.forEachIndexed { i, o ->
                    val on = i == selected
                    FocusBox(
                        { onSelect(i) }, Modifier.height(30.dp), RoundedCornerShape(50), bg = if (on) p.accent else Color.Transparent,
                        elevated = false, enabled = enabled, focusRequester = if (i == 0) focusRequester else null,
                    ) {
                        T(o, Modifier.align(Alignment.Center).padding(horizontal = 12.dp), size = 13.sp, weight = FontWeight.SemiBold,
                            color = if (on) p.onAccent else p.sub, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun HintBar(hints: List<Pair<String, String>>, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
        hints.forEach { (k, l) -> Hint(k, l, if (k == "B") onBack else null); Spacer(Modifier.width(10.dp)) }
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
                    Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(horizontal = 32.dp, vertical = 26.dp),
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
                    Step(1, "Enable Ember", if (enabled) "Done" else "Turn Ember on in Android’s keyboard list, or use root", enabled, step == 0) {
                        if (!enabled) {
                            Pill("Open settings", primary = true, focusRequester = first) { a.openKeyboardSettings() }
                            Pill("Use root") { a.useRoot() }
                        }
                    }
                    Step(2, "Make it your keyboard", if (selected) "Done" else "Pick Ember in the list Android shows", selected, step == 1) {
                        if (!selected) Pill("Choose keyboard", primary = enabled, enabled = enabled, focusRequester = if (step == 1) first else null) { a.showPicker() }
                    }
                    Step(3, "Try it", "Type a few letters to check your buttons", false, step == 2) {
                        if (step == 2) Pill("Finish", primary = true) {
                            a.prefs.setupDone = true
                            a.forceSetup = false
                            a.refresh()
                        }
                    }
                    if (step == 2) TryField(first)
                }
            }
            HintBar(listOf("A" to "Choose", "B" to "Back")) { a.onBackPressedDispatcher.onBackPressed() }
        }
    }
}

@Composable
private fun Step(n: Int, title: String, desc: String, done: Boolean, current: Boolean, buttons: @Composable () -> Unit) {
    val p = LocalPal.current
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.fillMaxWidth().shadow(1.5.dp, shape).clip(shape).background(p.surface)
            .then(if (current) Modifier.border(2.dp, p.accent.copy(alpha = 0.55f), shape) else Modifier)
            .alpha(if (done || current) 1f else 0.62f)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(30.dp).clip(RoundedCornerShape(50)).background(if (done) p.accent else p.btn), contentAlignment = Alignment.Center) {
            if (done) EIcon(Ic.Check, p.onAccent, 18.dp) else T("$n", size = 14.sp, weight = FontWeight.Bold)
        }
        Spacer(Modifier.width(14.dp))
        RowText(title, desc, Modifier.weight(1f))
        Spacer(Modifier.width(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { buttons() }
    }
}

@Composable
private fun TryField(focusRequester: FocusRequester) {
    val p = LocalPal.current
    var text by remember { mutableStateOf("") }
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    BasicTextField(
        text, { text = it },
        Modifier.fillMaxWidth().focusRequester(focusRequester).onFocusChanged { focused = it.isFocused },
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
            }
            Row(Modifier.padding(start = 28.dp, end = 28.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.clickable(remember { MutableInteractionSource() }, null) { a.tab = (a.tab + SettingsActivity.TABS.size - 1) % SettingsActivity.TABS.size }) { Glyph("L1") }
                SettingsActivity.TABS.forEachIndexed { i, name ->
                    val on = i == a.tab
                    FocusBox({ a.tab = i }, Modifier.height(34.dp), RoundedCornerShape(50), bg = if (on) p.accent else Color.Transparent, elevated = false) {
                        T(name, Modifier.align(Alignment.Center).padding(horizontal = 14.dp), size = 14.sp, weight = FontWeight.SemiBold,
                            color = if (on) p.onAccent else p.sub, maxLines = 1)
                    }
                }
                Box(Modifier.clickable(remember { MutableInteractionSource() }, null) { a.tab = (a.tab + 1) % SettingsActivity.TABS.size }) { Glyph("R1") }
            }
            Row(Modifier.weight(1f).padding(horizontal = 28.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (a.tab) {
                        0 -> LookTab(a, first)
                        1 -> TypingTab(a, first)
                        2 -> ControllerTab(a, first)
                        3 -> FeelTab(a, first)
                        else -> AboutTab(a, first)
                    }
                }
                if (wide && a.tab == 0) Preview()
                if (wide && a.tab == 2) ButtonList()
            }
            HintBar(listOf("A" to "Change", "B" to "Back")) { a.onBackPressedDispatcher.onBackPressed() }
        }
    }
}

@Composable
private fun LookTab(a: SettingsActivity, first: FocusRequester) {
    val pr = a.prefs
    val hearth = remember(a.tick) { HearthLink.read(a) }
    val installed = remember(a.tick) { HearthLink.installed(a) }
    val fromHearth = pr.matchHearth && hearth != null
    val desc = when {
        hearth != null -> "Use Hearth’s theme and accent colour"
        installed -> "This Hearth can’t share its colours yet. Ember uses its own until Hearth is updated."
        else -> "Hearth isn’t installed, so Ember uses its own colours"
    }
    ToggleRow("Match Hearth", desc, pr.matchHearth, first) { pr.matchHearth = it; a.refresh() }
    SegRow("Theme", null, listOf("Light", "Dark", "AMOLED"), pr.themeIndex, enabled = !fromHearth) { pr.themeIndex = it; a.refresh() }
    AccentRow(pr.accent, enabled = !fromHearth) { pr.accent = it; a.refresh() }
    SegRow("Key size", null, listOf("Small", "Medium", "Large"), pr.keySize) { pr.keySize = it; a.refresh() }
    ToggleRow("Show button hints", "The bar under the keys", pr.showHints) { pr.showHints = it; a.refresh() }
}

@Composable
private fun AccentRow(selected: Int, enabled: Boolean, onSelect: (Int) -> Unit) {
    val p = LocalPal.current
    Box(Modifier.fillMaxWidth().heightIn(min = 52.dp).shadow(1.5.dp, RoundedCornerShape(12.dp)).clip(RoundedCornerShape(12.dp)).background(p.surface)) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp).alpha(if (enabled) 1f else 0.5f), verticalAlignment = Alignment.CenterVertically) {
            RowText("Accent", accentNames.getOrElse(selected) { "" }, Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                accentColors.forEachIndexed { i, c ->
                    val shape = RoundedCornerShape(7.dp)
                    Box(Modifier.then(if (i == selected) Modifier.border(2.dp, p.text, RoundedCornerShape(9.dp)) else Modifier).padding(3.dp)) {
                        FocusBox({ onSelect(i) }, Modifier.size(22.dp), shape, bg = c, elevated = false, enabled = enabled) {}
                    }
                }
            }
        }
    }
}

@Composable
private fun TypingTab(a: SettingsActivity, first: FocusRequester) {
    val pr = a.prefs
    ToggleRow("Capital letter at the start of a sentence", "Shift turns on by itself where a sentence begins", pr.autoCaps, first) { pr.autoCaps = it; a.refresh() }
    ToggleRow("Double space types a period", "Space twice after a word adds “. ”", pr.doubleSpace) { pr.doubleSpace = it; a.refresh() }
    InfoRow("Layout", "English, QWERTY. Symbols with R1, edit tools with Select.")
}

@Composable
private fun ControllerTab(a: SettingsActivity, first: FocusRequester) {
    val pr = a.prefs
    val hearth = remember(a.tick) { HearthLink.read(a) }
    val desc = when (pr.buttonLayout) {
        1 -> "Switch layout: confirm is the right button"
        2 -> "Xbox layout: confirm is the bottom button"
        else -> if (hearth != null) "Same as Hearth: " + (if (hearth.nintendo) "Switch layout, confirm on the right" else "Xbox layout, confirm at the bottom")
        else "Hearth can’t share it yet: Xbox layout, confirm at the bottom"
    }
    SegRow("Button layout", desc, listOf("Hearth", "Switch", "Xbox"), pr.buttonLayout, focusRequester = first) { pr.buttonLayout = it; a.refresh() }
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
private fun FeelTab(a: SettingsActivity, first: FocusRequester) {
    val pr = a.prefs
    ToggleRow("Vibrate on each key", null, pr.haptics, first) { pr.haptics = it; a.refresh() }
    ToggleRow("Key click sound", "Uses Android’s keyboard sounds", pr.clickSound) { pr.clickSound = it; a.refresh() }
}

@Composable
private fun AboutTab(a: SettingsActivity, first: FocusRequester) {
    InfoRow("Ember ${BuildConfig.VERSION_NAME}", "A controller-first keyboard in Hearth’s design. Source: github.com/robsretroroom/ember_keyboard")
    InfoRow(
        "Private by design",
        "Ember has no internet access. What you type stays on your device, and nothing is learned or saved from password fields.",
    )
    InfoRow("Licence", "GNU General Public License v3.0")
    ActionRow("Android keyboard list", "Turn keyboards on or off", first) { a.openKeyboardSettings() }
    ActionRow("Run setup again", null) { a.forceSetup = true }
}

@Composable
private fun Preview() {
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
                    keys.forEachIndexed { c, k -> KeyCap(k, r == 1 && c == 2, 36.dp, Modifier.weight(k.w)) {} }
                }
            }
        }
        T("Theme and accent come from Hearth while Match Hearth is on. Turn it off to pick your own.", size = 12.sp, color = p.sub, lineHeight = 17.sp)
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
