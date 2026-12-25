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
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.layout.RowScope
import app.hearth.ember.firelight.*
import app.hearth.ember.firelight.ember.*

/** The setup's steps as embers in the frame. The parts opened from the settings show none. */
private val SETUP_STEPS = listOf("Welcome", "Turn on", "Your buttons", "Tour, try it", "Done")

private fun setupIndex(step: SetupStep): Int = when (step) {
    SetupStep.WELCOME -> 0
    SetupStep.TURN_ON -> 1
    SetupStep.LAYOUT, SetupStep.HEARTH, SetupStep.CONFIRM, SetupStep.LETTER -> 2
    SetupStep.TOUR_TYPE, SetupStep.TOUR_SHORTCUTS, SetupStep.TOUR_EDIT, SetupStep.TRY -> 3
    SetupStep.READY -> 4
}

/** The setup of the first start: turn Ember on, a tour of the buttons, and a field to try them. Parts of it open from the settings too. */
@Composable
fun SetupScreen(a: SettingsActivity, step: SetupStep) {
    BackHandler(enabled = a.canGoBack) { a.back() }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 600.dp
        val side = if (wide) 28.dp else 20.dp
        val tall = maxHeight >= 330.dp
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (step) {
                    SetupStep.WELCOME -> Welcome(a)
                    SetupStep.TURN_ON -> TurnOn(a)
                    SetupStep.LAYOUT -> ChooseLayout(a)
                    SetupStep.HEARTH -> FollowHearth(a)
                    SetupStep.CONFIRM -> ConfirmButton(a)
                    SetupStep.LETTER -> ButtonLetter(a)
                    SetupStep.TOUR_TYPE -> Tour(a, 1, "Move and type", typeTour(a.look), wide, side)
                    SetupStep.TOUR_SHORTCUTS -> Tour(a, 2, "More buttons, less moving", shortcutTour, wide, side)
                    SetupStep.TOUR_EDIT -> EditTour(a, wide, side)
                    SetupStep.TRY -> TryIt(a, wide)
                    SetupStep.READY -> Ready(a)
                }
            }
            // while the keyboard is open (the window then gets shorter: adjustResize) it shows its own hints, and Try it needs the room
            if (step != SetupStep.TRY || tall) SetupHints(a, step)
        }
    }
}

// ---------------------------------------------------------------- the frame around every page

/** Ember's setup frame for [step]: the steps as embers in the setup, none in a part opened from the settings. */
@Composable
private fun Frame(
    a: SettingsActivity,
    step: SetupStep,
    title: String,
    text: String? = null,
    picture: (@Composable (Modifier) -> Unit)? = null,
    buttonsBeside: Boolean = false,
    content: @Composable ColumnScope.() -> Unit = {},
    buttons: @Composable RowScope.() -> Unit = {},
) {
    val fp = LocalFire.current
    // a part opened from the settings stays in the settings: their header, no setup panel (it would hold only the logo)
    if (a.fromSettings) Column(Modifier.fillMaxSize()) {
        // the settings' header: back to the settings (not on the confirm step, where A and B are answers)
        FireHeader(side = 28.dp) { EmberTitle(settingsPart(step), "Settings", canFocus = step != SetupStep.CONFIRM) { a.onBackPressedDispatcher.onBackPressed() } }
        EmberSetupFrame(fp, emptyList(), 0, title, Modifier.weight(1f), text = text, picture = picture, panel = false, buttonsBeside = buttonsBeside, content = content, buttons = buttons)
    } else EmberSetupFrame(
        fp, SETUP_STEPS, setupIndex(step), title,
        text = text, picture = picture, buttonsBeside = buttonsBeside, content = content, buttons = buttons,
    )
}

/** Where a part opened from the settings belongs, for the header's line. */
private fun settingsPart(step: SetupStep): String = when (step) {
    SetupStep.CONFIRM, SetupStep.LETTER -> "Controls"
    else -> "Try it"
}

/**
 * Back, a button like Next (B does the same). On the confirm step A and B are both answers, so there Back is for a
 * finger only and never takes the focus ([focusable] false).
 */
@Composable
private fun BackButton(a: SettingsActivity, focusable: Boolean = true) {
    if (a.canGoBack) Pill("Back", canFocus = focusable) { a.onBackPressedDispatcher.onBackPressed() }
}

@Composable
private fun SetupHints(a: SettingsActivity, step: SetupStep) {
    val ok = a.look.letter(Pad.CONFIRM)
    val back = hint(a.look.letter(Pad.BACK), "Back") { a.onBackPressedDispatcher.onBackPressed() }
    HintBar(
        when (step) {
            SetupStep.WELCOME, SetupStep.TURN_ON, SetupStep.LAYOUT, SetupStep.HEARTH -> listOf(hint("A/B", "Choose"), hint("D-pad", "Move"))
            SetupStep.CONFIRM -> listOf(hint("A/B", "Press the one you use"))
            SetupStep.LETTER -> listOf(hint("Your button", "Choose"), hint("D-pad", "Move"))
            SetupStep.TOUR_TYPE, SetupStep.TOUR_SHORTCUTS, SetupStep.TOUR_EDIT -> listOf(hint(ok, "Next"), back, hint("Start", "Skip tour") { a.skipTour() })
            SetupStep.TRY -> listOf(hint(ok, "Choose"), back, hint("Start", tryLabel(a, a.tryDone)) { a.next() })
            SetupStep.READY -> listOf(hint(ok, "Choose"))
        },
    )
}

@Composable
private fun rememberFirst(): FocusRequester {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.ask() }
    return first
}

/**
 * Asks for the focus until it is there. The frames lay their content out in a BoxWithConstraints, which composes it a
 * moment later, during layout: a first request can come before the button exists, so it is asked again each frame, for
 * up to half a second.
 */
private suspend fun FocusRequester.ask() {
    repeat(30) {
        if (runCatching { requestFocus() }.isSuccess) {
            // once more a few frames later: when the window only now gets its focus, Android may first give it to the top item
            repeat(3) { androidx.compose.runtime.withFrameNanos { } }
            runCatching { requestFocus() }
            return
        }
        androidx.compose.runtime.withFrameNanos { }
    }
}

// ---------------------------------------------------------------- turn on

@Composable
private fun Welcome(a: SettingsActivity) {
    val first = rememberFirst()
    Frame(
        a, SetupStep.WELCOME, "Type anywhere with your controller",
        "Setup has three short parts. First you turn Ember on, then you see what the buttons do, and then you try them.",
        content = { T("Ember has no internet access, so nothing you type can leave your device.", size = 13.sp, color = LocalPal.current.sub, lineHeight = 18.sp) },
    ) { Pill("Next", primary = true, focusRequester = first) { a.next() } }
}

@Composable
private fun TurnOn(a: SettingsActivity) {
    val enabled = remember(a.tick) { a.enabled() }
    val selected = remember(a.tick) { a.selected() }
    val first = remember { FocusRequester() }
    LaunchedEffect(enabled, selected) { first.ask() }
    val text = if (!enabled) "Android asks you to do this once. It will warn that a keyboard can see what you type. Ember has no internet access, so nothing you type can leave your device."
    else "One more step. The next page opens by itself once Ember is your keyboard."
    Frame(a, SetupStep.TURN_ON, "Turn the keyboard on", text, content = {
        Step("Enable Ember", if (enabled) "Done" else "Turn Ember on in Android’s keyboard list, or use root", enabled, !enabled, if (enabled) ({}) else null) {
            if (!enabled) {
                Pill("Open settings", primary = true, focusRequester = first) { a.openKeyboardSettings() }
                Pill("Use root") { a.useRoot() }
            }
        }
        Step("Make it your keyboard", if (selected) "Done" else "Pick Ember in the list Android shows", selected, enabled && !selected, if (selected) ({}) else null) {
            if (!selected) Pill("Choose keyboard", primary = enabled, enabled = enabled, focusRequester = if (enabled) first else null) { a.showPicker() }
        }
    }) {
        BackButton(a)
        if (enabled && selected) Pill("Next", primary = true, focusRequester = first) { a.next() }
    }
}

/**
 * One part of turning Ember on, with a lit ember once it is done and a coal before. A part without buttons is itself a
 * focus stop (cardFocus is then its onFocus), so the controller can always walk the whole list; a part with buttons
 * scrolls fully into view when one of them is focused.
 */
@Composable
private fun Step(title: String, desc: String, done: Boolean, current: Boolean, cardFocus: (() -> Unit)?, buttons: @Composable () -> Unit) {
    val fp = LocalFire.current
    val shape = RoundedCornerShape(FireSpec.ROW_RADIUS)
    val inner: @Composable () -> Unit = {
        Row(Modifier.padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            FireEmberDot(done, fp, size = 10.dp, strong = done)
            Spacer(Modifier.width(14.dp))
            RowText(title, desc, Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { buttons() }
        }
    }
    val fade = Modifier.alpha(if (done || current) 1f else 0.62f)
    if (cardFocus != null) {
        FocusBox({}, Modifier.fillMaxWidth().then(fade), shape, onFocus = cardFocus, radius = FireSpec.ROW_RADIUS) { inner() }
    } else {
        Box(Modifier.reveal().fillMaxWidth().fireGlass(fp, shape).then(fade)) { inner() }
    }
}

/** The letter layout, as option cards two to a row. Choosing one answers the question and goes on; Next keeps the one in use. */
@Composable
private fun ChooseLayout(a: SettingsActivity) {
    val fp = LocalFire.current
    val now = remember(a.tick) { LetterLayout.of(a.prefs.layout) }
    val first = rememberFirst()
    Frame(a, SetupStep.LAYOUT, "Which letters do you type with?", "Holding a letter still gives its accents, on every layout. You can change this later in the settings.", content = {
        LetterLayout.entries.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
                row.forEach { l ->
                    FocusBox(
                        { a.chooseLayout(l) }, Modifier.weight(1f), RoundedCornerShape(FireSpec.CARD_RADIUS),
                        focusRequester = if (l == now) first else null, plain = true,
                    ) {
                        FireOptionCard(l.title, if (l == now) "In use \u00B7 ${l.sub}" else l.sub, fp, LocalItemFocused.current, Modifier.fillMaxWidth(), LocalAnim.current)
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }) {
        BackButton(a)
        Pill("Next", primary = true) { a.next() }
    }
}

@Composable
private fun FollowHearth(a: SettingsActivity) {
    val pr = a.prefs
    val first = rememberFirst()
    // read again after each change
    val match = remember(a.tick) { pr.matchHearth }
    val layout = remember(a.tick) { pr.hearthLayout }
    Frame(a, SetupStep.HEARTH, "Hearth is on this device", "Ember can follow it, so both look and work the same. You can change this later in the settings.", content = {
        ToggleRow("Match Hearth", "Use Hearth’s theme and accent colour", match, first) { pr.matchHearth = it; a.refresh() }
        ToggleRow("Use Hearth’s button layout", "Confirm with the same button as in Hearth", layout) { pr.hearthLayout = it; a.refresh() }
    }) {
        BackButton(a)
        Pill("Next", primary = true) { a.next() }
    }
}

// ---------------------------------------------------------------- the confirm button

@Composable
private fun ConfirmButton(a: SettingsActivity) {
    // the buttons of this page all mean an answer, so it has no Next: pressing the button is the answer
    Frame(a, SetupStep.CONFIRM, "Press the button you use to confirm", "It is one of these four.", picture = { HandheldPicture(setOf(Part.FACE), it) }) {
        BackButton(a, focusable = false)
        // for touch alone
        Pill(if (a.fromSettings) "Cancel" else "I only use touch") { a.onlyTouch() }
    }
}

@Composable
private fun ButtonLetter(a: SettingsActivity) {
    val fp = LocalFire.current
    val now = a.look.letter(Pad.CONFIRM)
    val first = rememberFirst()
    Frame(
        a, SetupStep.LETTER, "Which letter is on your confirm button?", "Ember then shows the right letters in the tour and in the hints.",
        picture = { HandheldPicture(setOf(Part.FACE), it) },
        content = {
            Row(Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
                for (letter in listOf("A", "B")) {
                    val on = letter == now
                    // choosing one answers the question and goes on, as before
                    FocusBox(
                        { a.chooseLetter(letter); a.next() }, Modifier.size(110.dp, 96.dp).semantics { contentDescription = letter },
                        RoundedCornerShape(FireSpec.CARD_RADIUS), focusRequester = if (on) first else null, kind = FireFocusKind.Grow, radius = FireSpec.CARD_RADIUS,
                    ) {
                        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            T(letter, size = 34.sp, weight = FontWeight.Bold)
                            FireEmberDot(on, fp, size = 8.dp)
                        }
                    }
                }
            }
        },
    ) {
        BackButton(a)
        Pill("Next", primary = true) { a.next() }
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
private fun TourButtons(a: SettingsActivity, nextLabel: String, first: FocusRequester) {
    Pill("Skip tour") { a.skipTour() }
    Pill(nextLabel, primary = true, focusRequester = first) { a.next() }
}

/**
 * Where an element lies within the tour's own box, in pixels, for the veil's hole: measured on the outermost element the
 * step names, never a part inside it.
 */
private class Lit {
    var box by mutableStateOf(Offset.Zero)
    var item by mutableStateOf<Rect?>(null)
    val rect: Rect? get() = item?.translate(-box.x, -box.y)
}

private fun Modifier.litBox(l: Lit) = onGloballyPositioned { l.box = it.boundsInRoot().topLeft }
private fun Modifier.litItem(l: Lit) = onGloballyPositioned { l.item = it.boundsInRoot() }

@Composable
private fun Tour(a: SettingsActivity, n: Int, title: String, page: TourPage, wide: Boolean, side: Dp) {
    val first = rememberFirst()
    val fp = LocalFire.current
    // between the first two pages the handheld tilts towards you, so the shoulder buttons come into view; the labels follow once it stands still
    val from = a.tourPitch ?: page.pitch
    val pitch = remember { Animatable(from) }
    val show = remember { Animatable(if (from == page.pitch) 1f else 0f) }
    val animate = LocalAnim.current
    LaunchedEffect(Unit) {
        a.tourPitch = page.pitch
        if (from != page.pitch) {
            // without animations (Android's "Remove animations") the tour shows its end state at once
            if (animate) {
                pitch.animateTo(page.pitch, tween(550, easing = FastOutSlowInEasing))
                show.animateTo(1f, tween(200))
            } else {
                pitch.snapTo(page.pitch)
                show.snapTo(1f)
            }
        }
    }
    val lit = remember { Lit() }
    var cardH by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    Box(Modifier.fillMaxSize().litBox(lit)) {
        // what the page explains: the handheld with its labels, lit by the veil; the card stands above it
        Column(Modifier.fillMaxSize().padding(start = side, end = side, top = with(density) { cardH.toDp() } + 12.dp + FireSpec.EDGE, bottom = FireSpec.EDGE)) {
            if (wide) BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val s = minOf(maxWidth / 780.dp, maxHeight / 296.dp, 1.15f)
                // the labels around the handheld need this much room; on a smaller screen they become a list
                if (s >= 0.92f) Box(Modifier.size(780.dp * s, 296.dp * s).litItem(lit)) { page.callouts(this, s, pitch.value, show.value) }
                else Row(Modifier.litItem(lit), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    HandheldPicture(page.lit, Modifier.weight(0.54f), pitch.value, page.caps)
                    Column(Modifier.weight(0.46f).verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) { Items(page.items) }
                }
            } else Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Column(Modifier.litItem(lit)) {
                    HandheldPicture(page.lit, Modifier.fillMaxWidth(), pitch.value, page.caps)
                    Spacer(Modifier.height(16.dp))
                    Items(page.items)
                }
            }
        }
        FireTourVeil(fp, lit.rect, 18.dp)
        EmberTourStrip(title, n - 1, 3, fp, Modifier.padding(start = side, end = side, top = FireSpec.EDGE).onSizeChanged { cardH = it.height }) {
            TourButtons(a, "Next", first)
        }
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
    val fp = LocalFire.current
    val device = Handheld(pitch, 0.91f, 387f, 158f)
    val pad = device.at(-174f, -38f, 6f)
    val stick = device.at(-174f, 36f, 14f)
    val face = device.at(174f, -38f, 6f)
    val rows = List(4) { face.y - 66 + 44 * it }
    Canvas(Modifier.fillMaxSize().semantics { contentDescription = "A handheld with a line from each button to its label" }) {
        scale(s * density, s * density, Offset.Zero) {
            device.draw(this, setOf(Part.DPAD, Part.STICK, Part.FACE), p, false, fp)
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
    val fp = LocalFire.current
    val device = Handheld(pitch, 0.91f, 390f, 158f)
    Canvas(Modifier.fillMaxSize().semantics { contentDescription = "A handheld from above, with a line from each button to its label" }) {
        scale(s * density, s * density, Offset.Zero) {
            device.draw(this, setOf(Part.L1, Part.L2, Part.R1, Part.R2, Part.SELECT, Part.START), p, true, fp)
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

/** The edit tools themselves, with the words they are working on: the whole keyboard is lit, the card stands above it. */
@Composable
private fun EditTour(a: SettingsActivity, wide: Boolean, side: Dp) {
    val fp = LocalFire.current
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
    val sample: @Composable (Modifier) -> Unit = { m ->
        Box(m.height(46.dp).fireSolid(fp, RoundedCornerShape(12.dp)).padding(horizontal = 14.dp), contentAlignment = Alignment.CenterStart) {
            Row {
                T("Meet me ", size = 16.sp)
                Box(Modifier.background(fp.accent, RoundedCornerShape(3.dp))) { T("at eight", size = 16.sp, color = fp.onAccent) }
            }
        }
    }
    val lit = remember { Lit() }
    val text = "Press Select to open the edit tools. Select, copy, cut, paste, undo, jump by word, or move to the next field of a form (also L3 and R3). Select or ${a.look.letter(Pad.BACK)} brings the letters back."
    BoxWithConstraints(Modifier.fillMaxSize().litBox(lit)) {
        // a screen with room has the tour card beside the field; a handheld's short screen the card in one row, so the keys stay clear
        val roomy = maxHeight >= 560.dp
        kb.keySize = if (roomy) a.prefs.keySize else 0
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = side, vertical = 8.dp)) {
                sample(Modifier.align(if (roomy) Alignment.TopEnd else Alignment.BottomEnd).fillMaxWidth(if (wide) 0.4f else 1f))
            }
            Box(Modifier.litItem(lit)) { KeyboardView(kb, onKey = { _, _ -> }, onHint = {}) }
        }
        FireTourVeil(fp, lit.rect, 26.dp)
        if (roomy) FireTourCard(
            "Fix text with Select", text, 2, 3, fp,
            Modifier.padding(start = side, end = side, top = FireSpec.EDGE).then(if (wide) Modifier.fillMaxWidth(0.55f) else Modifier.fillMaxWidth()),
        ) { TourButtons(a, "Try it", first) }
        else EmberTourStrip("Fix text with Select", 2, 3, fp, Modifier.padding(start = side, end = side, top = FireSpec.EDGE), text = text) {
            TourButtons(a, "Try it", first)
        }
    }
}

// ---------------------------------------------------------------- try it

/** Try it's forward button: "Skip" until all four tasks are done (the kit's fireSetupNext), then "Next", or "Done" from the settings. */
private fun tryLabel(a: SettingsActivity, allDone: Boolean): String =
    if (a.fromSettings && allDone) "Done" else fireSetupNext(skippable = true, allDone = allDone)

/** A field with Ember open and four small tasks. Nothing typed here is kept. The buttons stand beside the title, so all of it stays above the keyboard. */
@Composable
private fun TryIt(a: SettingsActivity, wide: Boolean) {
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
        a.tryDone = now.size == tasks.size
    }
    LaunchedEffect(Unit) { a.tryDone = false }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // the window gets shorter while the keyboard is open (adjustResize): then the sentence gives its room to the tasks
        val typing = maxHeight < 330.dp
        Frame(a, SetupStep.TRY, "Try it yourself", if (typing) null else "Type anything. Nothing here is saved.", buttonsBeside = true, content = {
            TryField(text, change, field, l.letter(Pad.CONFIRM)) { a.next() }
            tasks.indices.chunked(if (wide) 4 else 2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { row.forEach { i -> Task(tasks[i].first, tasks[i].second, i in done, i == current) } }
            }
        }) {
            BackButton(a)
            Pill(tryLabel(a, done.size == tasks.size), primary = true) { a.next() }
        }
    }
}

/**
 * One task of Try it, as the kit's setup tasks: a coal until it is done, then a lit ember, then its button and its words.
 * The next one to do has brighter text than the others, never a ring: only the focus has a ring.
 */
@Composable
private fun Task(key: String, label: String, done: Boolean, next: Boolean) {
    val p = LocalPal.current
    val fp = LocalFire.current
    val shape = RoundedCornerShape(50)
    Row(
        Modifier.height(36.dp).fireGlass(fp, shape).padding(start = 14.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        FireEmberDot(done, fp)
        Glyph(key)
        T(label, size = 13.sp, weight = if (next) FontWeight.SemiBold else FontWeight.Medium, color = if (next) p.text else p.sub, maxLines = 1)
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
                Modifier.fillMaxWidth().height(48.dp).fireFocus(focused, FireFocusKind.Dense, 12.dp, LocalFire.current, LocalAnim.current)
                    .fireSolid(LocalFire.current, shape).padding(horizontal = 16.dp),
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
    val first = rememberFirst()
    Frame(
        a, SetupStep.READY, "Ember is ready",
        "Open any text field and Ember appears. From now on, the Ember icon opens the settings. You can take the tour again there, under Try it.",
    ) {
        Pill("Open settings") { a.openSettings() }
        Pill("Done", primary = true, focusRequester = first) { a.finish() }
    }
}
