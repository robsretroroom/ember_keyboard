package app.hearth.ember

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The setup of the first start: turn Ember on, a tour of the buttons, and a field to try them. Parts of it open from the settings too. */
@Composable
fun SetupScreen(a: SettingsActivity, step: SetupStep) {
    BackHandler(enabled = a.canGoBack) { a.back() }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 600.dp
        val side = if (wide) 28.dp else 20.dp
        Column(Modifier.fillMaxSize()) {
            if (step != SetupStep.WELCOME && step != SetupStep.READY) TopBar(step, wide, a.fromSettings, side)
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (step) {
                    SetupStep.WELCOME -> Welcome(a, wide)
                    SetupStep.TURN_ON -> TurnOn(a, wide, side)
                    SetupStep.HEARTH -> FollowHearth(a, wide, side)
                    SetupStep.CONFIRM -> ConfirmButton(a, wide, side)
                    SetupStep.LETTER -> ButtonLetter(a, wide, side)
                    SetupStep.TOUR_TYPE -> Tour(a, 1, "Move and type", typeTour(a.look), wide, side)
                    SetupStep.TOUR_SHORTCUTS -> Tour(a, 2, "More buttons, less moving", shortcutTour, wide, side)
                    SetupStep.TOUR_EDIT -> EditTour(a, wide, side)
                    SetupStep.TRY -> TryIt(a, wide, side)
                    SetupStep.READY -> Ready(a)
                }
            }
            // while the keyboard is open it shows its own hints, and the field needs the room
            if (step != SetupStep.TRY || WindowInsets.ime.getBottom(LocalDensity.current) == 0) SetupHints(a, step)
        }
    }
}

// ---------------------------------------------------------------- the frame around every page

@Composable
private fun TopBar(step: SetupStep, wide: Boolean, fromSettings: Boolean, side: Dp) {
    val stage = when (step) {
        SetupStep.WELCOME, SetupStep.TURN_ON, SetupStep.HEARTH -> 0
        SetupStep.TRY, SetupStep.READY -> 2
        else -> 1
    }
    Row(
        Modifier.fillMaxWidth().height(56.dp).padding(horizontal = side), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (wide) Arrangement.SpaceBetween else Arrangement.Center,
    ) {
        if (wide || fromSettings) Row(verticalAlignment = Alignment.CenterVertically) {
            Logo(32.dp)
            Spacer(Modifier.width(12.dp))
            T("Ember", size = 17.sp, weight = FontWeight.Bold)
        }
        if (!fromSettings) Progress(stage, if (wide) 26.dp else 12.dp)
    }
}

@Composable
private fun Progress(stage: Int, gap: Dp) {
    val p = LocalPal.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Turn on", "Tour", "Try it").forEachIndexed { i, name ->
            val reached = i <= stage
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Box(Modifier.size(20.dp).clip(RoundedCornerShape(50)).background(if (reached) p.accent else p.btn), contentAlignment = Alignment.Center) {
                    if (i < stage) EIcon(Ic.Check, p.onAccent, 13.dp)
                    else T("${i + 1}", size = 11.sp, weight = FontWeight.Bold, color = if (reached) p.onAccent else p.sub)
                }
                T(name, size = 13.sp, weight = FontWeight.SemiBold, color = if (i == stage) p.text else p.sub, maxLines = 1)
            }
            if (i < 2) Box(Modifier.size(gap, 2.dp).background(if (i < stage) p.accent else p.btn))
        }
    }
}

@Composable
private fun SetupHints(a: SettingsActivity, step: SetupStep) {
    val ok = a.look.letter(Pad.CONFIRM)
    val back = hint(a.look.letter(Pad.BACK), "Back") { a.onBackPressedDispatcher.onBackPressed() }
    HintBar(
        when (step) {
            SetupStep.WELCOME, SetupStep.TURN_ON, SetupStep.HEARTH -> listOf(hint("D-pad", "Move"), hint("A+B", "Choose"))
            SetupStep.CONFIRM -> listOf(hint("A+B", "Press the one you use"))
            SetupStep.LETTER -> listOf(hint("D-pad", "Move"), hint("Your button", "Choose"))
            SetupStep.TOUR_TYPE, SetupStep.TOUR_SHORTCUTS, SetupStep.TOUR_EDIT -> listOf(hint(ok, "Next"), back, hint("Start", "Skip tour"))
            SetupStep.TRY -> listOf(hint(ok, "Choose"), back, hint("Start", "Done"))
            SetupStep.READY -> listOf(hint(ok, "Choose"))
        },
    )
}

/** Text on the left and the controls on the right; below each other on an upright screen. */
@Composable
private fun Split(title: String, text: String, wide: Boolean, side: Dp, controls: @Composable ColumnScope.() -> Unit) {
    val p = LocalPal.current
    val words: @Composable () -> Unit = {
        T(title, size = 25.sp, weight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        T(text, size = 14.sp, color = p.sub, lineHeight = 20.sp)
    }
    if (wide) Row(Modifier.fillMaxSize().padding(horizontal = side), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
        Column(Modifier.weight(0.36f).verticalScroll(rememberScrollState()).padding(vertical = 14.dp)) { words() }
        Column(Modifier.weight(0.64f).verticalScroll(rememberScrollState()).padding(vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { controls() }
    } else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = side, vertical = 20.dp)) {
        words()
        Spacer(Modifier.height(20.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { controls() }
    }
}

/** The handheld beside the words and controls, or above them on an upright screen. */
@Composable
private fun WithHandheld(wide: Boolean, side: Dp, content: @Composable ColumnScope.() -> Unit) {
    if (wide) Row(Modifier.fillMaxSize().padding(horizontal = side), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(32.dp)) {
        HandheldPicture(setOf(Part.FACE), Modifier.weight(0.56f))
        Column(Modifier.weight(0.44f).verticalScroll(rememberScrollState()), content = content)
    } else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = side, vertical = 20.dp)) {
        HandheldPicture(setOf(Part.FACE), Modifier.fillMaxWidth())
        Spacer(Modifier.height(20.dp))
        content()
    }
}

@Composable
private fun rememberFirst(): FocusRequester {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
    return first
}

// ---------------------------------------------------------------- turn on

@Composable
private fun Welcome(a: SettingsActivity, wide: Boolean) {
    val p = LocalPal.current
    val first = rememberFirst()
    val words: @Composable ColumnScope.() -> Unit = {
        T("Type anywhere with your controller", size = 26.sp, weight = FontWeight.Bold)
        T("Setup has three short parts. First you turn Ember on, then you see what the buttons do, and then you try them.", size = 15.sp, color = p.sub, lineHeight = 22.sp)
        Progress(0, if (wide) 26.dp else 12.dp)
        T("Ember has no internet access, so nothing you type can leave your device.", size = 13.sp, color = p.sub, lineHeight = 18.sp)
        Pill("Get started", primary = true, focusRequester = first) { a.next() }
    }
    if (wide) Row(Modifier.fillMaxSize().padding(start = 20.dp, top = 20.dp, bottom = 4.dp)) {
        Column(Modifier.weight(0.36f).fillMaxHeight().clip(RoundedCornerShape(20.dp)).background(p.surface), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Logo(128.dp)
            Spacer(Modifier.height(16.dp))
            T("Ember", size = 26.sp, weight = FontWeight.Bold)
        }
        Box(Modifier.weight(0.64f).fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 40.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(18.dp), content = words)
        }
    } else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 40.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Logo(96.dp)
        words()
    }
}

@Composable
private fun TurnOn(a: SettingsActivity, wide: Boolean, side: Dp) {
    val enabled = remember(a.tick) { a.enabled() }
    val selected = remember(a.tick) { a.selected() }
    val first = remember { FocusRequester() }
    LaunchedEffect(enabled, selected) { runCatching { first.requestFocus() } }
    val text = if (!enabled) "Android asks you to do this once. It will warn that a keyboard can see what you type. Ember has no internet access, so nothing you type can leave your device."
    else "One more step. The next page opens by itself once Ember is your keyboard."
    Split("Turn the keyboard on", text, wide, side) {
        Step(1, "Enable Ember", if (enabled) "Done" else "Turn Ember on in Android’s keyboard list, or use root", enabled, !enabled, if (enabled) ({}) else null) {
            if (!enabled) {
                Pill("Open settings", primary = true, focusRequester = first) { a.openKeyboardSettings() }
                Pill("Use root") { a.useRoot() }
            }
        }
        Step(2, "Make it your keyboard", if (selected) "Done" else "Pick Ember in the list Android shows", selected, enabled && !selected, if (selected) ({}) else null) {
            if (!selected) Pill("Choose keyboard", primary = enabled, enabled = enabled, focusRequester = if (enabled) first else null) { a.showPicker() }
        }
        if (enabled && selected) Pill("Next", primary = true, focusRequester = first) { a.next() }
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

@Composable
private fun FollowHearth(a: SettingsActivity, wide: Boolean, side: Dp) {
    val pr = a.prefs
    val first = rememberFirst()
    // read again after each change
    val match = remember(a.tick) { pr.matchHearth }
    val layout = remember(a.tick) { pr.hearthLayout }
    Split("Hearth is on this device", "Ember can follow it, so both look and work the same. You can change this later in the settings.", wide, side) {
        ToggleRow("Match Hearth", "Use Hearth’s theme and accent colour", match, first) { pr.matchHearth = it; a.refresh() }
        ToggleRow("Use Hearth’s button layout", "Confirm with the same button as in Hearth", layout) { pr.hearthLayout = it; a.refresh() }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) { Pill("Next", primary = true) { a.next() } }
    }
}

// ---------------------------------------------------------------- the confirm button

@Composable
private fun ConfirmButton(a: SettingsActivity, wide: Boolean, side: Dp) {
    val p = LocalPal.current
    WithHandheld(wide, side) {
        T("Press the button you use to confirm", size = 23.sp, weight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        T("It is one of these four.", size = 14.sp, color = p.sub)
        Spacer(Modifier.height(20.dp))
        // the buttons of this page all mean an answer, so this is for touch alone
        Pill(if (a.fromSettings) "Cancel" else "I only use touch") { a.onlyTouch() }
    }
}

@Composable
private fun ButtonLetter(a: SettingsActivity, wide: Boolean, side: Dp) {
    val p = LocalPal.current
    val now = a.look.letter(Pad.CONFIRM)
    val first = rememberFirst()
    WithHandheld(wide, side) {
        T("Which letter is on your confirm button?", size = 23.sp, weight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        T("Ember then shows the right letters in the tour and in the hints.", size = 14.sp, color = p.sub, lineHeight = 20.sp)
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (letter in listOf("A", "B")) {
                val on = letter == now
                FocusBox(
                    { a.chooseLetter(letter); a.next() }, Modifier.size(124.dp, 112.dp).semantics { contentDescription = letter },
                    RoundedCornerShape(18.dp), focusRequester = if (on) first else null,
                ) {
                    Box(Modifier.align(Alignment.Center).size(70.dp).clip(RoundedCornerShape(50)).background(if (on) p.accent else p.btn), contentAlignment = Alignment.Center) {
                        T(letter, size = 32.sp, weight = FontWeight.Bold, color = if (on) p.onAccent else p.text)
                    }
                }
            }
        }
        // the focus ring needs a little room
        Spacer(Modifier.height(8.dp))
    }
}

// ---------------------------------------------------------------- the tour

/** One button of the tour: where it is on the handheld, and what it does. */
private class Item(val keys: String, val title: String, val text: String = "")

private class TourPage(val lit: Set<Part>, val pitch: Float, val caps: Boolean, val items: List<Item>, val callouts: @Composable BoxScope.(Float, Float, Float) -> Unit)

private fun typeTour(l: Look): TourPage {
    val ok = l.letter(Pad.CONFIRM)
    val del = l.letter(Pad.X)
    val space = l.letter(Pad.Y)
    val close = l.letter(Pad.BACK)
    return TourPage(
        setOf(Part.DPAD, Part.STICK, Part.FACE), 32f, false,
        listOf(
            Item("D-pad", "Move between the keys", "Hold to go faster. The left stick works too"), Item(ok, "Type the key", "Hold it on a letter for ä, é and more"), Item(del, "Delete", "Hold it to keep deleting"),
            Item(space, "Space"), Item(close, "Close the keyboard"),
        ),
    ) { s, pitch, show -> TypeCallouts(s, pitch, show, ok, del, space, close) }
}

private val shortcutTour = TourPage(
    setOf(Part.L1, Part.L2, Part.R1, Part.R2, Part.SELECT, Part.START), 50f, true,
    listOf(
        Item("L1", "Capital letter", "Twice for caps lock"), Item("R1", "Symbols", "R1 again for letters"), Item("L2+R2", "Move the cursor", "One letter at a time"),
        Item("Select", "Edit tools", "On the next page"), Item("Start", "Enter", "Or Search, Go, Done"),
    ),
) { s, pitch, show -> ShortcutCallouts(s, pitch, show) }

@Composable
private fun TourTitle(n: Int, title: String) {
    T("TOUR $n OF 3", size = 11.sp, weight = FontWeight.Bold, color = LocalPal.current.accent)
    T(title, size = 23.sp, weight = FontWeight.Bold)
}

@Composable
private fun TourButtons(a: SettingsActivity, nextLabel: String, first: FocusRequester) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Pill("Skip tour") { a.skipTour() }
        Pill(nextLabel, primary = true, focusRequester = first) { a.next() }
    }
}

@Composable
private fun Tour(a: SettingsActivity, n: Int, title: String, page: TourPage, wide: Boolean, side: Dp) {
    val first = rememberFirst()
    // between the first two pages the handheld tilts towards you, so the shoulder buttons come into view; the labels follow once it stands still
    val from = a.tourPitch ?: page.pitch
    val pitch = remember { Animatable(from) }
    val show = remember { Animatable(if (from == page.pitch) 1f else 0f) }
    LaunchedEffect(Unit) {
        a.tourPitch = page.pitch
        if (from != page.pitch) {
            pitch.animateTo(page.pitch, tween(550, easing = FastOutSlowInEasing))
            show.animateTo(1f, tween(200))
        }
    }
    if (wide) Column(Modifier.fillMaxSize().padding(horizontal = side)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { TourTitle(n, title) }
            TourButtons(a, "Next", first)
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val s = minOf(maxWidth / 780.dp, maxHeight / 296.dp, 1.15f)
            // the labels around the handheld need this much room; on a smaller screen they become a list
            if (s >= 0.92f) Box(Modifier.size(780.dp * s, 296.dp * s)) { page.callouts(this, s, pitch.value, show.value) }
            else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                HandheldPicture(page.lit, Modifier.weight(0.54f), pitch.value, page.caps)
                Column(Modifier.weight(0.46f).verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) { Items(page.items) }
            }
        }
    } else Column(Modifier.fillMaxSize().padding(horizontal = side)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 12.dp)) {
            HandheldPicture(page.lit, Modifier.fillMaxWidth(), pitch.value, page.caps)
            Spacer(Modifier.height(16.dp))
            TourTitle(n, title)
            Spacer(Modifier.height(12.dp))
            Items(page.items)
        }
        Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.CenterEnd) { TourButtons(a, "Next", first) }
    }
}

@Composable
private fun Items(items: List<Item>) {
    Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
        items.forEach { item ->
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.width(72.dp), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End)) { item.keys.split("+").forEach { Glyph(it) } }
                RowText(item.title, item.text)
            }
        }
    }
}

private fun polyline(at: List<Offset>) = Path().apply { at.forEachIndexed { i, o -> if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) } }

// The labels around the handheld. Every place is in the units of a 780 x 296 drawing, which s scales to the screen.

@Composable
private fun BoxScope.TypeCallouts(s: Float, pitch: Float, show: Float, ok: String, del: String, space: String, close: String) {
    val p = LocalPal.current
    val device = Handheld(pitch, 0.91f, 387f, 158f)
    val pad = device.at(-174f, -38f, 6f)
    val stick = device.at(-174f, 36f, 14f)
    val face = device.at(174f, -38f, 6f)
    val rows = List(4) { face.y - 66 + 44 * it }
    Canvas(Modifier.fillMaxSize().semantics { contentDescription = "A handheld with a line from each button to its label" }) {
        scale(s * density, s * density, Offset.Zero) {
            device.draw(this, setOf(Part.DPAD, Part.STICK, Part.FACE), p, false)
            fun line(at: List<Offset>) = drawPath(polyline(at), p.accent, alpha = show, style = Stroke(1.5f))
            for (o in listOf(pad, stick)) {
                line(listOf(Offset(176f, o.y), o))
                drawCircle(p.bg, 4f, o, alpha = show)
                drawCircle(p.accent, 4f, o, alpha = show, style = Stroke(2f))
            }
            drawOval(p.accent, Offset(face.x - 38, face.y - 34), Size(76f, 68f), alpha = show, style = Stroke(1.5f))
            line(listOf(Offset(602f, face.y), Offset(face.x + 38, face.y)))
            line(listOf(Offset(602f, rows.first() - 14), Offset(602f, rows.last() + 14)))
        }
    }
    Callout(s, show, true, pad.y, "D-pad", "Move", "Hold to go faster")
    Callout(s, show, true, stick.y, "Stick", "Move", "Tilt further for faster")
    Callout(s, show, false, rows[0], ok, "Type the key", "Hold for ä, é and more")
    Callout(s, show, false, rows[1], del, "Delete", "Hold to keep deleting")
    Callout(s, show, false, rows[2], space, "Space")
    Callout(s, show, false, rows[3], close, "Close the keyboard")
}

@Composable
private fun BoxScope.ShortcutCallouts(s: Float, pitch: Float, show: Float) {
    val p = LocalPal.current
    val device = Handheld(pitch, 0.91f, 390f, 158f)
    Canvas(Modifier.fillMaxSize().semantics { contentDescription = "A handheld from above, with a line from each button to its label" }) {
        scale(s * density, s * density, Offset.Zero) {
            device.draw(this, setOf(Part.L1, Part.L2, Part.R1, Part.R2, Part.SELECT, Part.START), p, true)
            fun line(at: List<Offset>) {
                drawPath(polyline(at), p.accent, alpha = show, style = Stroke(1.5f))
                drawCircle(p.bg, 4f, at.last(), alpha = show)
                drawCircle(p.accent, 4f, at.last(), alpha = show, style = Stroke(2f))
            }
            for ((sign, x) in listOf(-1f to 176f, 1f to 604f)) {
                val back = device.at(sign * 165, -95f, -30f)
                val front = device.at(sign * 198, -92f, -9.5f)
                val small = device.at(sign * 149, 73.5f, 4f)
                line(listOf(Offset(x, 36f), Offset(back.x, 36f), back))
                line(listOf(Offset(x, 98f), Offset(x - sign * 6, 98f), front))
                line(listOf(Offset(x, 256f), Offset(small.x, 256f), small))
            }
        }
    }
    Callout(s, show, true, 36f, "L2", "Cursor left")
    Callout(s, show, true, 98f, "L1", "Capital letter", "Twice for caps lock")
    Callout(s, show, true, 256f, "Select", "Edit tools", "On the next page")
    Callout(s, show, false, 36f, "R2", "Cursor right")
    Callout(s, show, false, 98f, "R1", "Symbols", "R1 again for letters")
    Callout(s, show, false, 256f, "Start", "Enter", "Or Search, Done")
}

@Composable
private fun Callout(s: Float, show: Float, left: Boolean, y: Float, key: String, title: String, text: String = "") {
    val p = LocalPal.current
    val words: @Composable () -> Unit = {
        Column(horizontalAlignment = if (left) Alignment.End else Alignment.Start) {
            T(title, size = 15.sp, weight = FontWeight.SemiBold, maxLines = 1)
            if (text.isNotEmpty()) T(text, size = 12.sp, color = p.sub, maxLines = 1)
        }
    }
    Row(
        Modifier.offset((if (left) 0f else 612f).dp * s, y.dp * s - 25.dp).size(170.dp * s, 50.dp).alpha(show),
        horizontalArrangement = Arrangement.spacedBy(10.dp, if (left) Alignment.End else Alignment.Start), verticalAlignment = Alignment.CenterVertically,
    ) {
        if (left) words()
        AccentGlyph(key)
        if (!left) words()
    }
}

@Composable
private fun AccentGlyph(key: String) {
    val p = LocalPal.current
    when (key) {
        "D-pad" -> Canvas(Modifier.size(20.dp)) {
            val t = size.width * 0.32f
            drawRect(p.accent, Offset((size.width - t) / 2, 0f), Size(t, size.height))
            drawRect(p.accent, Offset(0f, (size.height - t) / 2), Size(size.width, t))
        }
        "Stick" -> Canvas(Modifier.size(22.dp)) {
            drawCircle(p.accent, size.width * 0.43f, style = Stroke(2.dp.toPx()))
            drawCircle(p.accent, size.width * 0.23f)
        }
        else -> Box(Modifier.height(22.dp).widthIn(min = 22.dp).clip(RoundedCornerShape(50)).background(p.accent).padding(horizontal = if (key.length == 1) 0.dp else 7.dp), contentAlignment = Alignment.Center) {
            T(key, size = 11.sp, weight = FontWeight.Bold, color = p.onAccent, maxLines = 1)
        }
    }
}

/** The edit tools themselves, with the words they are working on. */
@Composable
private fun EditTour(a: SettingsActivity, wide: Boolean, side: Dp) {
    val p = LocalPal.current
    val first = rememberFirst()
    val kb = remember {
        Kb().apply {
            layer = Layer.EDIT
            selecting = true
            showHints = false
            row = -1
        }
    }
    kb.look = a.look
    kb.keySize = a.prefs.keySize
    val words: @Composable () -> Unit = {
        Column {
            TourTitle(3, "Fix text with Select")
            Spacer(Modifier.height(6.dp))
            T("Press Select to open the edit tools. Select, copy, cut, paste, undo, jump by word, or move to the next field of a form (also L3 and R3). Select or ${a.look.letter(Pad.BACK)} brings the letters back.", size = 14.sp, color = p.sub, lineHeight = 20.sp)
        }
    }
    val sample: @Composable () -> Unit = {
        Box(Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(12.dp)).background(p.surface).border(1.dp, p.line, RoundedCornerShape(12.dp)).padding(horizontal = 14.dp), contentAlignment = Alignment.CenterStart) {
            Row {
                T("Meet me ", size = 16.sp)
                Box(Modifier.background(p.accent, RoundedCornerShape(3.dp))) { T("at eight", size = 16.sp, color = p.onAccent) }
            }
        }
    }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).padding(horizontal = side), contentAlignment = Alignment.Center) {
            if (wide) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                Box(Modifier.weight(0.58f).verticalScroll(rememberScrollState())) { words() }
                Column(Modifier.weight(0.42f), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    sample()
                    TourButtons(a, "Try it", first)
                }
            } else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                words()
                sample()
                TourButtons(a, "Try it", first)
            }
        }
        KeyboardView(kb, onKey = { _, _ -> }, onHint = {})
    }
}

// ---------------------------------------------------------------- try it

/** A field with Ember open and four small tasks. Nothing typed here is kept. */
@Composable
private fun TryIt(a: SettingsActivity, wide: Boolean, side: Dp) {
    val p = LocalPal.current
    val field = rememberFirst()
    var text by remember { mutableStateOf("") }
    var done by remember { mutableStateOf(emptySet<Int>()) }
    val l = a.look
    val tasks = listOf(l.letter(Pad.CONFIRM) to "Type a letter", "L1" to "Make a capital", l.letter(Pad.Y) to "Add a space", l.letter(Pad.X) to "Delete a letter")
    val current = tasks.indices.firstOrNull { it !in done }
    val change: (String) -> Unit = { new ->
        val now = done.toMutableSet()
        if (new.length < text.length) now += 3
        if (new.count { it.isLetterOrDigit() } > text.count { it.isLetterOrDigit() }) now += 0
        if (new.count { it.isUpperCase() } > text.count { it.isUpperCase() }) now += 1
        if (new.count { it == ' ' } > text.count { it == ' ' }) now += 2
        done = now
        text = new
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = side, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                T("Try it yourself", size = 22.sp, weight = FontWeight.Bold)
                T("Type anything. Nothing here is saved.", size = 13.sp, color = p.sub)
            }
            Spacer(Modifier.width(12.dp))
            Pill(if (a.fromSettings) "Done" else "Finish", primary = true) { a.next() }
        }
        TryField(text, change, field, l.letter(Pad.CONFIRM)) { a.next() }
        tasks.indices.chunked(if (wide) 4 else 2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { row.forEach { i -> Task(tasks[i].first, tasks[i].second, i in done, i == current) } }
        }
    }
}

@Composable
private fun Task(key: String, label: String, done: Boolean, current: Boolean) {
    val p = LocalPal.current
    val shape = RoundedCornerShape(50)
    Row(
        Modifier.height(34.dp).clip(shape).background(p.surface).then(if (current) Modifier.border(1.5.dp, p.accent, shape) else Modifier).padding(start = 8.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (done) Box(Modifier.size(22.dp).clip(shape).background(p.accent), contentAlignment = Alignment.Center) { EIcon(Ic.Check, p.onAccent, 14.dp) } else Glyph(key)
        T(label, size = 13.sp, weight = FontWeight.Medium, color = if (done) p.sub else p.text, maxLines = 1)
    }
}

/**
 * The field of "Try it". Confirm (the centre of the D-pad here) opens the keyboard again after it was closed,
 * and up and down always leave the field, so the setup can be continued.
 */
@Composable
private fun TryField(text: String, onChange: (String) -> Unit, focusRequester: FocusRequester, confirm: String, onDone: () -> Unit) {
    val p = LocalPal.current
    var focused by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val shape = RoundedCornerShape(12.dp)
    BasicTextField(
        text, onChange,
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
        // no automatic capitals, so "Make a capital" is really tried
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        decorationBox = { inner ->
            Box(
                Modifier.fillMaxWidth().height(48.dp).clip(shape).background(p.surface)
                    .border(2.dp, if (focused) p.accent else p.line, shape).padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (text.isEmpty()) T("Press $confirm here, then type", size = 16.sp, color = p.sub)
                inner()
            }
        },
    )
}

@Composable
private fun Ready(a: SettingsActivity) {
    val p = LocalPal.current
    val first = rememberFirst()
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Logo(84.dp)
            T("Ember is ready", size = 28.sp, weight = FontWeight.Bold)
            T(
                "Open any text field and Ember appears. From now on, the Ember icon opens the settings. You can take the tour again there, under About.",
                Modifier.widthIn(max = 470.dp), size = 15.sp, color = p.sub, lineHeight = 22.sp, align = TextAlign.Center,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Pill("Open settings") { a.openSettings() }
                Pill("Done", primary = true, focusRequester = first) { a.finish() }
            }
        }
    }
}
