package app.hearth.ember

import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.layout
import androidx.compose.runtime.CompositionLocalProvider
import app.hearth.ember.firelight.fireListFade
import androidx.compose.ui.semantics.selected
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
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.focus.focusProperties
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

/** Where [step] is among the setup's [steps] ([SettingsActivity.stepNames]). */
private fun setupIndex(step: SetupStep, steps: List<String>): Int = when (step) {
    // everything about Hearth is on the second page of the first step
    SetupStep.WELCOME, SetupStep.HEARTH -> 0
    SetupStep.TURN_ON -> 1
    SetupStep.LAYOUT, SetupStep.CONFIRM, SetupStep.LETTER -> 2
    SetupStep.LOOK -> 3
    SetupStep.TOUR_TYPE, SetupStep.TOUR_SHORTCUTS, SetupStep.TOUR_EDIT, SetupStep.TRY -> steps.lastIndex - 1
    SetupStep.READY -> steps.lastIndex
}

/** The setup of the first start: turn Ember on, a tour of the buttons, and a field to try them. Parts of it open from the settings too. */
@Composable
fun SetupScreen(a: SettingsActivity, step: SetupStep) {
    BackHandler(enabled = a.canGoBack) { a.back() }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 600.dp
        val hints = LocalHintsShown.current
        // without the hints the tour's card holds three buttons: it takes more of a narrow screen
        val side = if (wide) 28.dp else if (hints) 20.dp else FireSpec.EDGE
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
                    SetupStep.LOOK -> MakeItYours(a)
                    SetupStep.TOUR_TYPE -> Tour(a, 1, "Move and type", "The D-pad or the left stick moves between keys; hold to go faster.", typeTour(a.look), wide, side)
                    SetupStep.TOUR_SHORTCUTS -> ButtonsTour(a, wide, side)
                    SetupStep.TOUR_EDIT -> EditTour(a, wide, side)
                    SetupStep.TRY -> TryIt(a, wide)
                    SetupStep.READY -> Ready(a)
                }
            }
            // the steps' frames draw their own bar (the kit's FireSetupFrame); the tour's pages have it here
            if (step in TOUR && hints) FireBottomBar(LocalFire.current, setupHints(a, step), side = if (wide) 28.dp else FireSetupSpec.WORDS_COMPACT)
        }
    }
}

// ---------------------------------------------------------------- the frame around every page

internal val TOUR = setOf(SetupStep.TOUR_TYPE, SetupStep.TOUR_SHORTCUTS, SetupStep.TOUR_EDIT)

/**
 * The frame of a step: the kit's [FireSetupFrame] (Hearth's sizes, the steps as embers, the logo's sparks growing with
 * the steps, one large row of buttons and no hints), compact on a narrow screen. A part opened from the settings keeps the settings' header and has
 * no panel (it would hold only the logo). [picture] stands under the words, before the step.
 */
@Composable
private fun Frame(
    a: SettingsActivity,
    step: SetupStep,
    title: String,
    text: String? = null,
    picture: (@Composable (Modifier) -> Unit)? = null,
    /** The step keeps its own room above and below. */
    full: Boolean = false,
    /** The step scrolls by itself (the kit's [FireSetupRows]), so the title and the large buttons always stay in view. */
    own: Boolean = false,
    content: @Composable ColumnScope.() -> Unit = {},
    buttons: @Composable RowScope.() -> Unit = {},
) {
    val fp = LocalFire.current
    if (a.fromSettings) Column(Modifier.fillMaxSize()) {
        // the settings' header: back to the settings (not on the confirm step, where A and B are answers)
        FireHeader(side = 28.dp) { EmberTitle(settingsPart(step), "Settings", canFocus = step != SetupStep.CONFIRM) { a.onBackPressedDispatcher.onBackPressed() } }
        CompositionLocalProvider(LocalInFade provides true) { EmberSetupFrame(fp, title, Modifier.weight(1f), text = text, picture = picture, content = content, buttons = buttons) }
        if (LocalHintsShown.current) FireBottomBar(fp, setupHints(a, step))
    } else BoxWithConstraints(Modifier.fillMaxSize()) {
        // tick: Hearth may answer while the first step is on screen, and Match Hearth takes the step "Look" away
        val steps = a.tick.let { a.stepNames }
        val index = setupIndex(step, steps)
        val (page, pages) = a.tick.let { a.pageOf(step) }
        // the drawing takes the room the words leave it: as wide as they are, unless that is too high, and never smaller than it was
        val across = maxWidth - if (maxWidth < FireSpec.NARROW) FireSetupSpec.WORDS_COMPACT * 2 else FireSetupSpec.PANEL_WIDTH + FireSpec.EDGE + FireSetupSpec.WORDS * 2
        val high = maxHeight - 104.dp - 148.dp * LocalDensity.current.fontScale
        val drawing = minOf(across, high * (470f / 216f), 640.dp).coerceAtLeast(minOf(across, 300.dp))
        FireSetupFrame(
            FireApp.Ember, fp, steps, index, title, text = text, compact = maxWidth < FireSpec.NARROW, upright = heldUpright(),
            animate = LocalAnim.current, within = page.toFloat() / pages, count = fireSetupCount(index, steps.size, page, pages),
            content = {
                if (own) CompositionLocalProvider(LocalInFade provides true) { content() } else {
                // as Hearth does: the step's choices scroll when they don't fit, and the words above them stay
                // (6 of air inside, so a focused card's glow isn't cut at the scrolling box's edge)
                val scroll = rememberScrollState()
                Column(
                    // 12 wider at each side, so the fade's layer doesn't cut the glow of a focused card
                    Modifier.weight(1f, fill = false).widerBy(FireSpec.EDGE).fireListFade(scroll).verticalScroll(scroll).padding(horizontal = FireSpec.EDGE, vertical = if (full) 0.dp else 6.dp),
                    // two rows of cards stand 12 apart: each keeps 4 of air for its glow
                    verticalArrangement = Arrangement.spacedBy(if (full) 0.dp else CARD_ROWS - 8.dp),
                ) {
                    CompositionLocalProvider(LocalInFade provides true) {
                        picture?.invoke(Modifier.width(drawing))
                        content()
                    }
                }
                }
            },
            buttons = { SetupButtons(buttons) },
        )
    }
}

/** The setup's buttons in the kit's large row: each [Pill] is one of them. */
@Composable
private fun SetupButtons(buttons: @Composable RowScope.() -> Unit) = CompositionLocalProvider(LocalWideRow provides true) {
    // the row places what is in here itself; the scope is only what the buttons of the settings' pages need
    buttons(NoScope)
}

private object NoScope : RowScope {
    override fun Modifier.weight(weight: Float, fill: Boolean) = this
    override fun Modifier.align(alignment: Alignment.Vertical) = this
    override fun Modifier.alignBy(alignmentLine: androidx.compose.ui.layout.HorizontalAlignmentLine) = this
    override fun Modifier.alignByBaseline() = this
    override fun Modifier.alignBy(alignmentLineBlock: (androidx.compose.ui.layout.Measured) -> Int) = this
}

/** A narrow screen held upright, also while a keyboard takes some of the height. A tablet has room for the panel, upright too. */
@Composable
private fun heldUpright(): Boolean = LocalConfiguration.current.let { it.screenHeightDp > it.screenWidthDp && it.screenWidthDp.dp < FireSpec.NARROW }

/** Lays this out [by] wider at each side than its place, which stays as it is. */
private fun Modifier.widerBy(by: Dp): Modifier = this.layout { part, limits ->
    val e = by.roundToPx()
    val p = part.measure(limits.copy(minWidth = limits.minWidth + 2 * e, maxWidth = if (limits.hasBoundedWidth) limits.maxWidth + 2 * e else limits.maxWidth))
    layout(p.width - 2 * e, p.height) { p.place(-e, 0) }
}

/** Where a part opened from the settings belongs, for the header's line. */
private fun settingsPart(step: SetupStep): String = when (step) {
    SetupStep.CONFIRM, SetupStep.LETTER -> "Controls"
    else -> "Try it"
}

/**
 * Back, a button like Next (B does the same). On the confirm step A and B are both answers, so there Back is for a
 * finger only and never takes the focus ([focusable] false). [quiet]: beside the main button of a tour card.
 */
@Composable
private fun BackButton(a: SettingsActivity, focusable: Boolean = true, quiet: Boolean = false) {
    // the key that goes back stands in it while a controller is in use, but not where that key is an answer
    val key = a.look.letter(Pad.BACK).takeIf { focusable && a.tick.let { fireControllerInUse(a.prefs.controllerMode) } }
    if (a.canGoBack) Pill("Back", canFocus = focusable, back = true, key = key, quiet = quiet) { a.onBackPressedDispatcher.onBackPressed() }
}

/** The hints of the tour, and of a step opened from the settings: A Select and B Back; the tour adds Start Skip tour. Each also works as a tap. The setup itself has none. */
private fun setupHints(a: SettingsActivity, step: SetupStep): List<FireHint> = inOrder(a.look, hintsOf(a, step))

/** What A does on the tour's last card: its button and its hint say the same (the guide: only a last card names it). */
private const val TRY_IT = "Try it"

private fun hintsOf(a: SettingsActivity, step: SetupStep): List<FireHint> {
    val ok = a.look.letter(Pad.CONFIRM)
    val back = FireHint(a.look.letter(Pad.BACK), "Back", 3) { a.tapBack() }
    val select = FireHint(ok, "Select", 0) { a.confirmTap.tap() }
    return when (step) {
        // here A and B are both answers, and the title says so
        SetupStep.CONFIRM -> if (a.confirmAnswered) listOf(select, back) else emptyList()
        in TOUR -> listOf(FireHint(ok, if (step == SetupStep.TOUR_EDIT) TRY_IT else "Next", 0) { a.tapSound(FireSound.Select); a.next() }, back, FireHint("Start", "Skip tour", 0) { a.tapSound(FireSound.Back); a.skipTour() })
        else -> listOf(select, back)
    }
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
internal suspend fun FocusRequester.ask() {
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
    // on a narrow screen without a controller there is no button to ask for: the ordinary first step
    if (a.tick.let { a.confirmKnown } || !LocalHintsShown.current) Frame(
        a, SetupStep.WELCOME, "Type anywhere with your controller",
        "A keyboard for your controller that has no internet access, so nothing you type can leave your device.",
    ) { Pill("Next", primary = true, focusRequester = first) { a.next() } }
    // Ember doesn't know yet which button confirms: the press that starts the setup tells it (SettingsActivity.startWith).
    // Next is there for touch alone; the controller's A and B are the answer here, so it takes no focus.
    else Frame(
        a, SetupStep.WELCOME, "Type anywhere with your controller",
        "Ember has no internet access, so nothing you type can leave your device. To begin, press the button you use to confirm.",
        picture = { HandheldPicture(setOf(Part.FACE), it) },
    ) { Pill("Next", primary = true, canFocus = false) { a.next() } }
}

@Composable
private fun TurnOn(a: SettingsActivity) {
    val fp = LocalFire.current
    val enabled = remember(a.tick) { a.enabled() }
    val selected = remember(a.tick) { a.selected() }
    val first = remember { FocusRequester() }
    LaunchedEffect(enabled, selected) { first.ask() }
    val text = if (!enabled) "Android asks once. Ember has no internet access, so nothing you type leaves your device."
    else if (!selected) "One more step: make Ember your keyboard." else "Ember is on and is your keyboard."
    // the two tasks as option cards with an ember each (a coal until done); root is another way, not a task, so it has no ember.
    // The step can't be skipped and doesn't go on by itself: once both are done, Next shows and takes the focus.
    Frame(a, SetupStep.TURN_ON, "Turn the keyboard on", text, content = {
        val on = "Turn on Ember" to if (enabled) "Done" else "Android\u2019s keyboard list"
        val pick = "Make it your keyboard" to if (selected) "Done" else "Pick Ember in Android\u2019s list"
        val beside = cardsBeside(listOf(on, pick))
        CardRow(beside, {
            OptionCard(on.first, on.second, it, FireSetupTask(enabled, !enabled), if (!enabled) first else null, canFocus = !enabled) { a.openKeyboardSettings() }
        }, {
            OptionCard(pick.first, pick.second, it, FireSetupTask(selected, enabled && !selected), if (enabled && !selected) first else null, canFocus = enabled && !selected) { a.showPicker() }
        })
        if (!enabled) CardRow(beside, { OptionCard("Use root instead", "Without Android\u2019s list", it, quiet = true, ownSound = true) { a.useRoot() } }, null)
    }) {
        BackButton(a)
        if (enabled && selected) Pill("Next", primary = true, focusRequester = first) { a.next() }
        // Next will stand here
        else if (!heldUpright()) Spacer(Modifier)
    }
}

/** Between two rows of cards, in every shape; two cards beside each other stand [FireSpec.GAP] apart (the guide). */
private val CARD_ROWS = 12.dp

/**
 * Two option cards beside each other, equally high also when only one of them needs another line (the guide's rule). Not [beside]: one
 * under the other. Null leaves the place empty. Each card gets its place as a modifier. The cards stand flush with the words and the buttons; their glow reaches past the edge.
 */
@Composable
private fun CardRow(beside: Boolean, vararg cards: (@Composable (Modifier) -> Unit)?, padding: PaddingValues = PaddingValues(vertical = 4.dp)) {
    if (beside) Row(Modifier.fillMaxWidth().padding(padding).height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
        cards.forEach { card -> card?.invoke(Modifier.weight(1f).fillMaxHeight()) ?: Spacer(Modifier.weight(1f)) }
    } else Column(Modifier.fillMaxWidth().padding(padding), verticalArrangement = Arrangement.spacedBy(CARD_ROWS)) {
        cards.forEach { it?.invoke(Modifier.fillMaxWidth()) }
    }
}

/**
 * Whether these option cards (title and line, each with an ember) have room beside each other: on a narrow screen only while no word is
 * cut. The kit's card has 20 at each side, an ember of 8 with 10 beside it, two lines for the title and three under it.
 */
@Composable
private fun cardsBeside(cards: List<Pair<String, String>>): Boolean {
    val screen = LocalConfiguration.current.screenWidthDp.dp
    if (screen >= FireSpec.NARROW) return true
    // held upright one card per row, always
    if (heldUpright()) return false
    val measurer = rememberTextMeasurer()
    val card = (screen - FireSetupSpec.WORDS_COMPACT * 2 - FireSpec.GAP) / 2 - 40.dp
    val density = LocalDensity.current
    fun fits(text: String, style: TextStyle, room: Dp, lines: Int): Boolean {
        val px = with(density) { room.roundToPx() }
        val l = measurer.measure(text, style, constraints = Constraints(maxWidth = px))
        return l.lineCount <= lines && l.multiParagraph.intrinsics.minIntrinsicWidth <= px
    }
    val title = fireText(FireType.SETUP_CHOICE, LocalFire.current.text, FontWeight.SemiBold)
    val line = fireText(FireType.SMALL, LocalFire.current.text)
    return cards.all { (t, l) -> fits(t, title, card - 18.dp, 2) && fits(l, line, card, 3) }
}

/**
 * A setup choice or task: the kit's [FireOptionCard] (Grow focus) in Ember's focus handling. [task]: an ember before the
 * title (lit when done or chosen); [quiet]: another way beside the tasks, dimmed and without an ember.
 */
@Composable
private fun OptionCard(
    title: String, sub: String, modifier: Modifier = Modifier, task: FireSetupTask? = null, focusRequester: FocusRequester? = null,
    canFocus: Boolean = true, quiet: Boolean = false, ownSound: Boolean = false, onClick: () -> Unit,
) {
    FocusBox(
        { if (canFocus) onClick() }, modifier.focusProperties { this.canFocus = canFocus }, RoundedCornerShape(FireSpec.CARD_RADIUS),
        focusRequester = focusRequester, plain = true, tapSound = if (canFocus && !ownSound) FireSound.Select else null,
    ) {
        if (ownSound) OwnSound()
        FireOptionCard(title, sub, LocalFire.current, LocalItemFocused.current, Modifier.fillMaxSize(), LocalAnim.current, task = task, quiet = quiet)
    }
}

/** The letter layout, as option cards two to a row. Choosing one only lights its ember; Next goes on. */
@Composable
private fun ChooseLayout(a: SettingsActivity) {
    val fp = LocalFire.current
    val now = remember(a.tick) { a.prefs.letters }
    val first = rememberFirst()
    val text = if (remember { a.prefs.layout.isEmpty() }) "Chosen from the language of your device. Holding a letter still gives its accents."
    else "Holding a letter still gives its accents, on every layout. You can change this later in the settings."
    Frame(a, SetupStep.LAYOUT, "Which letters do you type with?", text, content = {
        val beside = cardsBeside(LetterLayout.entries.map { it.title to it.sub })
        LetterLayout.entries.chunked(2).forEach { row ->
            // the layout in use has a lit ember, the others a coal
            fun card(l: LetterLayout): @Composable (Modifier) -> Unit = { OptionCard(l.title, l.sub, it, FireSetupTask(l == now, next = true), if (l == now) first else null) { a.chooseLayout(l) } }
            CardRow(beside, card(row[0]), row.getOrNull(1)?.let { card(it) })
        }
    }) {
        BackButton(a)
        Pill("Next", primary = true) { a.next() }
    }
}

/**
 * Theme and accent, both chosen at once with A; the step starts on the theme in use. Only without Hearth or while Match Hearth
 * is off: with Match Hearth on and Hearth gone, a choice here turns it off, as in the settings.
 */
@Composable
private fun MakeItYours(a: SettingsActivity) {
    val fp = LocalFire.current
    val pr = a.prefs
    val theme = remember(a.tick) { pr.themeIndex }
    val accent = remember(a.tick) { pr.accent }
    val first = rememberFirst()
    var focused by remember { mutableIntStateOf(-1) }
    Frame(a, SetupStep.LOOK, "Make it yours", "You find both in Settings too.", full = true, content = {
        ThemeChoice(a, theme, first)
        BasicText(accentHeading(focused, accent, locked = false).uppercase(), Modifier.padding(start = 7.dp, end = 7.dp, top = 10.dp, bottom = 1.dp), style = fireCaps(fp.sub))
        AccentCircles(accent, locked = false, side = 0.dp, onFocus = { focused = it }) { pr.accent = it; pr.matchHearth = false; a.refresh() }
    }) {
        BackButton(a)
        Pill("Next", primary = true) { a.next() }
    }
}

/** The four themes side by side where all of them fit whole; else one row that opens them as a list, as in Wildfire's setup. */
@Composable
private fun ThemeChoice(a: SettingsActivity, chosen: Int, first: FocusRequester) = BoxWithConstraints(Modifier.fillMaxWidth()) {
    val words = androidx.compose.ui.text.rememberTextMeasurer()
    val style = fireText(FireType.BUTTON, LocalFire.current.text, FontWeight.SemiBold)
    // each as wide as when it is the chosen one, so a choice never changes what is there
    val wide = with(LocalDensity.current) { emberThemes.sumOf { words.measure(it.word, style, maxLines = 1).size.width + 1 }.toDp() } + 32.dp * emberThemes.size + 6.dp
    if (wide <= maxWidth) ThemeRow(chosen, first) { a.chooseTheme(it) }
    else {
        ActionRow("Theme", null, first, value = emberThemes[chosen.coerceIn(emberThemes.indices)].word) { a.openThemeList() }
        FocusAfter(a.themeList >= 0, first)
    }
}

/** The themes side by side in a glass pill, at the measurements Wildfire and Skewer use; the chosen one stands on the text's colour. Each is its own focus stop. */
@Composable
private fun ThemeRow(chosen: Int, first: FocusRequester, onChoose: (Int) -> Unit) {
    val fp = LocalFire.current
    val pill = RoundedCornerShape(50)
    Row(Modifier.fireGlass(fp, pill).padding(3.dp)) {
        emberThemes.map { it.word }.forEachIndexed { i, name ->
            FocusBox({ onChoose(i) }, Modifier.height(40.dp), pill, focusRequester = if (i == chosen) first else null, plain = true) {
                val on = LocalItemFocused.current
                Box(
                    Modifier.fillMaxHeight().fireFocus(on, FireFocusKind.Dense, 20.dp, fp, LocalAnim.current)
                        .fireFocusFill(on, fp, pill, LocalAnim.current, if (i == chosen) Modifier.background(fp.text.copy(alpha = 0.14f), pill) else Modifier)
                        .padding(horizontal = 16.dp).semantics { selected = i == chosen },
                    contentAlignment = Alignment.Center,
                ) { BasicText(name, style = fireText(FireType.BUTTON, fireInk(on, fp.onFocus, fp.text, LocalAnim.current), if (i == chosen) FontWeight.SemiBold else FontWeight.Medium), maxLines = 1) }
            }
        }
    }
}

@Composable
private fun FollowHearth(a: SettingsActivity) {
    val pr = a.prefs
    val first = rememberFirst()
    // read again after each change
    val match = remember(a.tick) { pr.matchHearth }
    val layout = remember(a.tick) { pr.hearthLayout }
    // on the smallest screens held sideways the rows need the room of the sentence
    val roomForText = LocalConfiguration.current.screenHeightDp.let { it >= 360 && it / LocalDensity.current.fontScale >= 300f }
    Frame(a, SetupStep.HEARTH, "Hearth is on this device", if (roomForText) "Ember can follow it, so both look and work the same. You can change this later in the settings." else null, own = true, content = {
        // the kit's box and words, the same in every app; where it doesn't fit, the box scrolls and the title stays
        // the kit's row ends after two lines; the narrowest phones with large letters need a third
        val whole = LocalConfiguration.current.screenWidthDp < 360 && LocalDensity.current.fontScale > 1.05f
        FireSetupRows(LocalFire.current, Modifier.weight(1f, fill = false), rememberScrollState()) {
            ToggleRow(FireHearthWords.MATCH, FireHearthWords.matchSub(volume = false), match, first, whole = whole) { pr.matchHearth = it; a.refresh() }
            ToggleRow(FireHearthWords.LAYOUT, FireHearthWords.LAYOUT_SUB, layout, whole = whole) { pr.hearthLayout = it; a.refresh() }
        }
    }) {
        BackButton(a)
        Pill("Next", primary = true) { a.next() }
    }
}

// ---------------------------------------------------------------- the confirm button

@Composable
private fun ConfirmButton(a: SettingsActivity) {
    if (!a.confirmAnswered) {
        // until the answer, the buttons of this page all mean an answer: pressing the button is the answer
        Frame(a, SetupStep.CONFIRM, "Press the button you use to confirm", "Then choose the letter on it.", picture = { HandheldPicture(setOf(Part.FACE), it) }) {
            // from the settings Cancel leads back: one button for it
            if (!a.fromSettings) BackButton(a, focusable = false)
            // for touch alone: A and B are both the answer, so nothing has the focus (from the settings Start cancels with a controller)
            Pill(if (a.fromSettings) "Cancel" else "I only use touch", canFocus = false, back = a.fromSettings) { a.onlyTouch() }
        }
    } else {
        // the answer is shown and the step waits for Next; the confirm button now selects and the other goes back
        val first = rememberFirst()
        val ok = a.look.letter(Pad.CONFIRM)
        val back = a.look.letter(Pad.BACK)
        Frame(a, SetupStep.CONFIRM, "Ember confirms with $ok", "And goes back with $back. To change it, go back and press the other one.", picture = { HandheldPicture(setOf(Part.FACE), it) }) {
            BackButton(a)
            Pill("Next", primary = true, focusRequester = first) { a.next() }
        }
    }
}

@Composable
private fun ButtonLetter(a: SettingsActivity) {
    val fp = LocalFire.current
    val now = a.look.letter(Pad.CONFIRM)
    val first = rememberFirst()
    Frame(
        a, SetupStep.LETTER, "Which letter is on that button?", "For the hints and the tour, so they show what is printed on your controller.",
        content = {
            // choosing one lights its ember; Next goes on
            val letters = listOf("A" to "The letter on it is A", "B" to "The letter on it is B")
            fun card(i: Int): @Composable (Modifier) -> Unit = { place ->
                val (letter, line) = letters[i]
                OptionCard(letter, line, place.semantics { contentDescription = letter }, FireSetupTask(letter == now, next = true), if (letter == now) first else null) { a.chooseLetter(letter) }
            }
            CardRow(cardsBeside(letters), card(0), card(1))
        },
    ) {
        BackButton(a)
        Pill(if (a.fromSettings) "Done" else "Next", primary = true) { a.next() }
    }
}

// ---------------------------------------------------------------- the tour

/** One button of the tour: where it is on the handheld, and what it does. */
private class Item(val keys: String, val title: String, val text: String = "")

/** [callouts]: the labels around the handheld, where there is room for them; null: always the list. */
private class TourPage(val lit: Set<Part>, val pitch: Float, val caps: Boolean, val items: List<Item>, val callouts: (@Composable BoxScope.(Float, Float, Float) -> Unit)?)

private fun typeTour(l: Look): TourPage {
    val ok = l.letter(Pad.CONFIRM)
    val close = l.letter(Pad.BACK)
    return TourPage(
        setOf(Part.DPAD, Part.STICK, Part.FACE), 32f, false,
        listOf(
            Item("D-pad", "Move", "$HOLD_MOVE. The left stick works too"), Item(ok, "Type the key", HOLD_TYPE), Item(close, "Close keyboard"),
        ),
    ) { s, pitch, show -> TypeCallouts(s, pitch, show, ok, close) }
}

// the same short words on the labels around the handheld and in the list; a label ends 24 before the frame (a test measures it)
private const val HOLD_MOVE = "Hold to go faster"
private const val HOLD_TYPE = "Hold for ä, é, ß"
private const val CAPS = "Twice: caps lock"
private const val LETTERS_AGAIN = "R1 again: letters"
private const val NEXT_PAGE = "See next page"
private const val ENTER_TOO = "Or Search, Done"

/** The second card as a list, where the keys would be too low for their buttons. */
private fun shortcutTour(l: Look) = TourPage(
    setOf(Part.L1, Part.L2, Part.R1, Part.R2, Part.SELECT, Part.START, Part.FACE), 50f, true,
    listOf(
        Item("L1", "Capital letter", CAPS), Item("R1", "Symbols", LETTERS_AGAIN), Item("L2+R2", "Cursor left, right", "One letter at a time"),
        Item("${l.letter(Pad.X)}+${l.letter(Pad.Y)}", "Delete, space", "Hold ${l.letter(Pad.X)} to repeat"),
        Item("Select", "Edit tools", NEXT_PAGE), Item("Start", "Enter", ENTER_TOO),
    ),
    null,
)

/**
 * The tour's buttons. Where the hints show, the bar has "Start Skip tour" and "B Back", so the card has only Next. Where they are hidden there
 * are buttons in their place: Back and Skip tour, both quiet, and Next at the far right (the guide's order). [fill]: the row has the whole width of its card.
 */
@Composable
private fun TourButtons(a: SettingsActivity, nextLabel: String, first: FocusRequester, fill: Boolean = false) {
    if (!LocalHintsShown.current) {
        androidx.compose.ui.layout.Layout(content = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                BackButton(a, quiet = true)
                Pill("Skip tour", back = true, quiet = true) { a.skipTour() }
            }
            Row { Pill(nextLabel, primary = true, focusRequester = first) { a.next() } }
        }) { m, c ->
            // where the three don't fit beside each other, Next has a line of its own, still at the right
            val next = m[1].measure(Constraints(maxWidth = c.maxWidth))
            val quiet = m[0].measure(Constraints(maxWidth = c.maxWidth))
            val gap = 6.dp.roundToPx()
            val all = quiet.width + gap + next.width
            val oneLine = all <= c.maxWidth
            val high = if (oneLine) maxOf(quiet.height, next.height) else quiet.height + gap + next.height
            val width = if (fill || !oneLine) c.maxWidth else all
            layout(width, high) {
                quiet.place(0, if (oneLine) (high - quiet.height) / 2 else 0)
                next.place(width - next.width, if (oneLine) (high - next.height) / 2 else quiet.height + gap)
            }
        }
        return
    }
    if (fill) Row(Modifier.fillMaxWidth(), Arrangement.End) { Pill(nextLabel, primary = true, focusRequester = first) { a.next() } }
    else Pill(nextLabel, primary = true, focusRequester = first) { a.next() }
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
private fun Tour(a: SettingsActivity, n: Int, title: String, text: String, page: TourPage, wide: Boolean, side: Dp) {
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
    BoxWithConstraints(Modifier.fillMaxSize().litBox(lit)) {
        // the kit's 400-wide card where there is room for it and the large picture under it (about 190 + 272 with the
        // labels); on a short screen, as the G2, the card in one row across the top (title, Skip tour, Next)
        val roomy = maxHeight >= 500.dp
        val stacked = !wide && !LocalHintsShown.current
        // what the page explains: the handheld with its labels, lit by the veil; the card stands above it
        Column(Modifier.fillMaxSize().padding(start = side, end = side, top = with(density) { cardH.toDp() } + 12.dp + FireSpec.EDGE, bottom = FireSpec.EDGE)) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = if (wide) Alignment.Center else Alignment.TopCenter) {
                val s = minOf(maxWidth / 780.dp, maxHeight / 296.dp, 1.15f)
                val room = maxHeight
                // the labels around the handheld need this much room, and the usual letters; else they become a list
                if (page.callouts != null && s >= 0.92f && density.fontScale <= 1.05f) Box(Modifier.size(780.dp * s, 296.dp * s).testTag("tour labels").litItem(lit)) { page.callouts(this, s, pitch.value, show.value) }
                else TourList(page, pitch.value, wide, room, Modifier.fillMaxWidth().testTag("tour list").litItem(lit))
            }
        }
        FireTourVeil(fp, lit.rect, 18.dp)
        if (roomy) FireTourCard(title, text, n - 1, 3, fp, Modifier.padding(start = side, end = side, top = FireSpec.EDGE).onSizeChanged { cardH = it.height }) {
            TourButtons(a, "Next", first, fill = true)
        } else EmberTourStrip(title, n - 1, 3, fp, Modifier.padding(start = side, end = side, top = FireSpec.EDGE).onSizeChanged { cardH = it.height }, stacked = stacked, small = maxHeight < 330.dp) {
            TourButtons(a, "Next", first, fill = stacked)
        }
    }
}

/** How the list of a tour page stands: the drawing's width (0: none), the words' width, one or two columns, whether they stand below the drawing, and whether the second lines show. */
private class ListPlan(val picture: Int, val words: Int, val columns: Int, val below: Boolean, val gap: Int, val score: Float, val lines: Boolean = true)

/** A [ListPlan] with its last numbers: the distance of the rows and how high each one is. */
private class ListPlace(val plan: ListPlan, val gap: Int, val rows: List<Int>)

/**
 * The handheld and what its buttons do, as a list, on a screen too small for the labels around it. All of it shows at once in [room], because
 * nothing there can be scrolled: the list stands below the drawing or beside it, whichever leaves the larger drawing, and the rows
 * move closer together when they have to. On the smallest screens the drawing is left out, and only where even that is too much the second lines too.
 */
@Composable
private fun TourList(page: TourPage, pitch: Float, wide: Boolean, room: Dp, modifier: Modifier) {
    val items = page.items
    val density = LocalDensity.current
    // where everything stands is worked out once for a screen, not again in every frame while the handheld tilts
    val known = remember(items.map { it.keys + it.title + it.text }, wide, density.density, density.fontScale) { mutableMapOf<Pair<Int, Int>, ListPlace>() }
    androidx.compose.ui.layout.Layout(
        content = {
            HandheldPicture(page.lit, Modifier, pitch, page.caps)
            for (item in items) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { item.keys.split("+").forEach { Glyph(it) } }
                T(item.title, size = FireType.BODY, weight = FontWeight.SemiBold)
                if (item.text.isEmpty()) Spacer(Modifier) else T(item.text, size = FireType.SMALL, color = LocalPal.current.sub, lineHeight = 18.sp)
            }
        },
        modifier = modifier,
    ) { m, c ->
        val n = items.size
        val keys = List(n) { m[1 + 3 * it] }
        val titles = List(n) { m[2 + 3 * it] }
        val subs = List(n) { m[3 + 3 * it] }
        val ratio = 216f / 470f
        // to the frame: the space of the kit's licence page, 24 and on a narrow screen 18
        val side = (if (wide) 24.dp else 18.dp).roundToPx()
        val air = 12.dp.roundToPx()
        val between = 24.dp.roundToPx()
        val inner = c.maxWidth - 2 * side
        val high = room.roundToPx() - 2 * air
        val keyW = keys.maxOf { it.maxIntrinsicWidth(Constraints.Infinity) }
        fun split(columns: Int) = if (columns == 1) listOf(0 until n) else listOf(0 until (n + 1) / 2, (n + 1) / 2 until n)
        fun listHeight(rows: List<Int>, columns: Int, gap: Int) = split(columns).maxOf { part -> part.sumOf { rows[it] } + gap * (part.count() - 1) }
        fun work(): ListPlace {
            val titleW = titles.maxOf { it.maxIntrinsicWidth(Constraints.Infinity) }
            val fullW = maxOf(titleW, subs.maxOf { it.maxIntrinsicWidth(Constraints.Infinity) })
            val heights = mutableMapOf<Int, List<Int>>()
            fun titleRows(w: Int) = List(n) { i -> maxOf(keys[i].minIntrinsicHeight(Constraints.Infinity), titles[i].minIntrinsicHeight(w)) }
            fun rows(w: Int) = heights.getOrPut(w) { List(n) { i ->
                maxOf(keys[i].minIntrinsicHeight(Constraints.Infinity), titles[i].minIntrinsicHeight(w) + if (items[i].text.isEmpty()) 0 else subs[i].minIntrinsicHeight(w))
            } }
            val least = 100.dp.roundToPx()
            val plans = mutableListOf<ListPlan>()
            for (gap in listOf(13, 8, 4).map { it.dp.roundToPx() }) {
                val under = minOf(fullW, inner - keyW - air)
                if (under > 0) {
                    val w = minOf(inner, ((high - air - listHeight(rows(under), 1, gap)) / ratio).toInt())
                    if (w >= least) plans += ListPlan(w, under, 1, true, gap, w * (if (wide) 1f else 1.25f))
                }
                for (columns in 1..2) for (k in 0..6) {
                    val words = titleW + (fullW - titleW) * k / 6
                    val w = minOf(inner - between - columns * (keyW + air + words) - (columns - 1) * between, (high / ratio).toInt(), (inner * 0.56f).toInt())
                    // the same drawing with longer lines is the better one
                    if (w >= least && listHeight(rows(words), columns, gap) <= high) plans += ListPlan(w, words, columns, false, gap, w * (if (wide) 1.25f else 1f) * (if (columns == 1) 1f else 0.8f) + k * 0.01f)
                }
            }
            fun best(gap: Int, width: Int) = plans.filter { it.gap == gap.dp.roundToPx() && it.picture >= width.dp.roundToPx() }.maxByOrNull { it.score }
            val fits = best(13, 200) ?: best(8, 150) ?: plans.maxByOrNull { it.score }
            // no room for a drawing: the words alone, in one column or two; no word may break
            fun bare(): ListPlan {
                val word = (titles + subs).maxOf { it.minIntrinsicWidth(Constraints.Infinity) }
                for (lines in listOf(true, false)) for (gap in listOf(8, 4, 1).map { it.dp.roundToPx() }) for (columns in 1..2) {
                    val words = minOf(if (lines) fullW else titleW, (inner - (columns - 1) * between) / columns - keyW - air)
                    if (words >= word && listHeight(if (lines) rows(words) else titleRows(words), columns, gap) <= high) return ListPlan(0, words, columns, false, gap, 0f, lines)
                }
                return ListPlan(0, maxOf(1, minOf(titleW, inner - keyW - air)), 1, false, 0, 0f, false)
            }
            val plan = fits ?: bare()
            val rows = if (plan.lines) rows(plan.words) else titleRows(plan.words)
            // the rows take the room that is left, up to their usual distance
            val picture = if (plan.below) (plan.picture * ratio).toInt() + air else 0
            val spare = high - picture - listHeight(rows, plan.columns, 0)
            val gap = (spare / (split(plan.columns).maxOf { it.count() } - 1)).coerceIn(plan.gap, 13.dp.roundToPx())
            return ListPlace(plan, gap, rows)
        }
        val place = known.getOrPut(c.maxWidth to high) { work() }
        val plan = place.plan
        val gap = place.gap
        val pictureH = (plan.picture * ratio).toInt()
        val parts = split(plan.columns)
        val listH = listHeight(place.rows, plan.columns, gap)
        val height = if (plan.below) pictureH + air + listH else maxOf(pictureH, listH)
        val edge = ((room.roundToPx() - height) / 2).coerceIn(air, side)
        val listW = plan.columns * (keyW + air + plan.words) + (plan.columns - 1) * between
        val picture = m[0].measure(Constraints.fixed(plan.picture, pictureH))
        val placed = List(n) { i -> Triple(keys[i].measure(Constraints()), titles[i].measure(Constraints(maxWidth = plan.words)), if (plan.lines) subs[i].measure(Constraints(maxWidth = plan.words)) else null) }
        layout(c.maxWidth, height + 2 * edge) {
            val beside = if (plan.picture == 0) 0 else plan.picture + between
            val group = if (plan.below) maxOf(plan.picture, listW) else beside + listW
            val left = (c.maxWidth - group) / 2
            if (plan.picture > 0) picture.place(if (plan.below) (c.maxWidth - plan.picture) / 2 else left, edge + if (plan.below) 0 else (height - pictureH) / 2)
            val listX = if (plan.below) (c.maxWidth - listW) / 2 else left + beside
            parts.forEachIndexed { column, part ->
                var y = edge + if (plan.below) pictureH + air else (height - listH) / 2
                val x = listX + column * (keyW + air + plan.words + between)
                for (i in part) {
                    val (key, title, sub) = placed[i]
                    key.place(x + keyW - key.width, y)
                    title.place(x + keyW + air, y)
                    sub?.place(x + keyW + air, y + title.height)
                    y += place.rows[i] + gap
                }
            }
        }
    }
}

private fun polyline(at: List<Offset>) = Path().apply { at.forEachIndexed { i, o -> if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) } }

// The labels around the handheld. Every place is in the units of a 780 x 296 drawing, which s scales to the screen.

@Composable
private fun BoxScope.TypeCallouts(s: Float, pitch: Float, show: Float, ok: String, close: String) {
    val p = LocalPal.current
    val fp = LocalFire.current
    val device = Handheld(pitch, 0.91f, 387f, 158f)
    val pad = device.at(-174f, -38f, 6f)
    val stick = device.at(-174f, 36f, 14f)
    val face = device.at(174f, -38f, 6f)
    val rows = List(2) { face.y - 22 + 44 * it }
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
    Callout(s, show, true, pad.y, "D-pad", "Move", HOLD_MOVE)
    Callout(s, show, true, stick.y, "Stick", "Move", "Tilt to go faster")
    Callout(s, show, false, rows[0], ok, "Type the key", HOLD_TYPE)
    Callout(s, show, false, rows[1], close, "Close keyboard")
}

@Composable
private fun Callout(s: Float, show: Float, left: Boolean, y: Float, key: String, title: String, text: String = "") {
    val p = LocalPal.current
    val words: @Composable () -> Unit = {
        Column(horizontalAlignment = if (left) Alignment.End else Alignment.Start) {
            T(title, size = FireType.BODY, weight = FontWeight.SemiBold, maxLines = 1)
            if (text.isNotEmpty()) T(text, size = FireType.BYLINE, color = p.sub, maxLines = 1)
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
        // a button's badge is the kit's hint key (cream, dark letters), as in the bar; the D-pad and stick signs stay orange
        else -> Glyph(key)
    }
}

/** The edit tools themselves, with the words they are working on. */
@Composable
private fun EditTour(a: SettingsActivity, wide: Boolean, side: Dp) {
    val out = "Select or ${a.look.letter(Pad.BACK)} brings the letters back."
    KeysTour(
        a, wide, side, 3, "Fix text with Select", listOf("Copy, cut, paste, undo, jump by word or to the next field (also L3 and R3). $out", out, null), TRY_IT, "edit tools",
        start = { layer = Layer.EDIT; selecting = true }, highest = 46.dp, sample = true,
    )
}

/**
 * The letters with the controller's buttons on their keys. Where the keys would be too low for them, as on a phone held sideways, the buttons
 * stand in a list instead.
 */
@Composable
private fun ButtonsTour(a: SettingsActivity, wide: Boolean, side: Dp) {
    val short = "Press a button instead of moving to its key."
    KeysTour(
        a, wide, side, 2, "Buttons on the keys", listOf("$short L1 twice is caps lock, holding ${a.look.letter(Pad.X)} keeps deleting.", short), "Next", "letters",
        start = { enter = EnterInfo("Search", Ic.Search, null) }, highest = keyHeight(1), sample = false,
    ) { Tour(a, 2, "More buttons, less moving", "These buttons do the common jobs, so you rarely walk to a key.", shortcutTour(a.look), wide, side) }
}

/**
 * A tour card with the real keyboard, its buttons on their keys: the whole keyboard is lit, the card stands above it. On a short screen the keys
 * are at most [highest] high; where they get too low, the card takes the next of its [texts]. [instead]: what stands there when a button has no room
 * on its key even with the shortest text: this keyboard has no bar to name it in. Only "Select" may be missing, as the next card is about it (Paul, 2 January).
 */
@Composable
private fun KeysTour(
    a: SettingsActivity, wide: Boolean, side: Dp, n: Int, title: String, texts: List<String?>, nextLabel: String, tag: String,
    start: Kb.() -> Unit, highest: Dp, sample: Boolean, instead: (@Composable () -> Unit)? = null,
) {
    val fp = LocalFire.current
    val first = rememberFirst()
    val kb = remember {
        Kb().apply {
            showHints = false
            badgesAlways = true
            row = -1
            start()
        }
    }
    kb.look = a.look
    kb.animate = LocalAnim.current
    kb.triggersCursor = a.prefs.triggersCursor
    kb.layout = a.prefs.letters
    val words: @Composable (Modifier) -> Unit = { m ->
        Box(m.height(46.dp).fireSolid(fp, RoundedCornerShape(12.dp)).padding(horizontal = 14.dp), contentAlignment = Alignment.CenterStart) {
            Row {
                T("Meet me ", size = FireType.ROW)
                Box(Modifier.background(fp.accent, RoundedCornerShape(3.dp))) { T("at eight", size = FireType.ROW, color = fp.onAccent) }
            }
        }
    }
    val lit = remember { Lit() }
    val density = LocalDensity.current
    var cardH by remember { mutableIntStateOf(0) }
    val hints = LocalHintsShown.current
    BoxWithConstraints(Modifier.fillMaxSize().litBox(lit)) {
        // a screen with room has the tour card beside the field; a handheld's short screen the card in one row, so the keys stay clear
        val roomy = maxHeight >= 560.dp
        kb.keySize = if (instead != null) maxOf(1, a.prefs.keySize) else if (roomy) a.prefs.keySize else 0
        // the lit keyboard is as wide as the card above it and clear of every edge, so its frame and glow are seen whole
        // On a narrow screen it is drawn as it is at the screen's full width, with the usual letters, and made smaller as a whole: no word breaks that doesn't
        // break on the real one
        val small = if (wide) 1f else (maxWidth - side * 2) / maxOf(maxWidth, 380.dp)
        val across = (maxWidth - side * 2) / small
        kb.narrow = across < FireSpec.NARROW
        val inside = androidx.compose.ui.unit.Density(density.density * small, if (wide) density.fontScale else minOf(density.fontScale, 1f))
        val rooms = rememberRooms(inside)
        // what is left for it under the card. It has five rows (the edit rows count four thirds) and 21 around them; on a short screen the keys are
        // lower, and before they get too low for their words or their buttons the card says less
        val high = maxHeight
        fun keyRoom(card: Int) = ((high - with(density) { card.toDp() } - FireSpec.EDGE * 3) / small - 21.dp) / 5
        val most = if (roomy) keyHeight(kb.keySize) else highest
        fun missing(h: Dp) = h < 24.dp || (rooms.plan(kb, kb.layer, false, minOf(across, 1000.dp) - 20.dp, minOf(h, most)).without - Pad.SELECT).isNotEmpty()
        var less by remember(maxWidth, maxHeight, density.fontScale) { mutableIntStateOf(0) }
        if (instead != null && less > texts.lastIndex) {
            instead()
            return@BoxWithConstraints
        }
        var seen by remember { mutableStateOf(-1 to 0) }
        fun measured(card: Int) {
            cardH = card
            if (instead == null) { if (!roomy && less < texts.lastIndex && keyRoom(card) < 30.dp) less++ }
            // no shorter text helps a card with room, nor keys that are too low at their highest
            else if (missing(if (roomy) keyRoom(card) else most)) less = texts.size
            else if (!roomy && missing(keyRoom(card))) less++
        }
        // heard again for every text, also when the next one leaves the card as high as it was
        val now = less
        val heard = Modifier.layout { part, limits ->
            val card = part.measure(limits)
            if (seen != now to card.height) { seen = now to card.height; measured(card.height) }
            layout(card.width, card.height) { card.place(0, 0) }
        }
        kb.fitHeight = if (cardH == 0) null else keyRoom(cardH).coerceIn(24.dp, most)
        // on a short screen everything starts 12 under the one-row card, so the card never covers the keys
        Column(Modifier.fillMaxSize().padding(top = if (roomy) 0.dp else with(density) { cardH.toDp() } + FireSpec.EDGE * 2)) {
            // the words being edited, where there is room for them (a short screen may have none between the card and the keys)
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(horizontal = side, vertical = 8.dp)) {
                // beside the card, or between it and the keys: clear of both and of their glow, else they are left out
                if (!sample) Unit
                else if (roomy) { if (maxWidth * 0.6f >= FireTourSpec.CARD_WIDTH + 24.dp) words(Modifier.align(Alignment.TopEnd).fillMaxWidth(0.4f)) }
                else if (maxHeight >= 70.dp) words(Modifier.align(Alignment.CenterEnd).fillMaxWidth(if (wide) 0.4f else 1f))
            }
            Box(Modifier.padding(start = side, end = side, bottom = FireSpec.EDGE).testTag(tag).litItem(lit).clip(RoundedCornerShape(26.dp))) {
                CompositionLocalProvider(LocalDensity provides inside) { KeyboardView(kb, onKey = { _, _ -> }, onHint = {}, camera = false) }
            }
        }
        FireTourVeil(fp, lit.rect, 26.dp)
        if (roomy) FireTourCard(
            title, texts[0].orEmpty(), n - 1, 3, fp,
            Modifier.padding(start = side, end = side, top = FireSpec.EDGE).testTag("tour card").then(heard),
        ) { TourButtons(a, nextLabel, first, fill = true) }
        else EmberTourStrip(title, n - 1, 3, fp, Modifier.padding(start = side, end = side, top = FireSpec.EDGE).testTag("tour card").then(heard), text = texts[less], below = !wide || !hints, stacked = !wide && !hints, small = maxHeight < 330.dp) {
            TourButtons(a, nextLabel, first, fill = !wide && !hints)
        }
    }
}

// ---------------------------------------------------------------- try it

/**
 * A field with Ember open and four small tasks. Nothing typed here is kept. With the keyboard closed it is a step like the
 * others (the kit's panel, the words, the tasks as option cards, Back and Skip in the last line). While the keyboard is open the window
 * gets shorter (adjustResize): then the panel, the sentence and the bar step aside, and a one-line title, the field with
 * Back and Skip beside it and the four tasks in one row stay above the keys. The field never changes its place in the
 * layout, so it keeps the focus (and the keyboard) when the rest changes around it.
 * The tasks are all about buttons: while the hints are hidden (a phone without a controller) there is only the field, and one
 * letter is enough for "Next". What was typed counts for the tasks too, should a controller be connected meanwhile.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class) // FlowRow
@Composable
private fun TryIt(a: SettingsActivity, wide: Boolean) {
    val fp = LocalFire.current
    val field = rememberFirst()
    var text by remember { mutableStateOf("") }
    var done by remember { mutableStateOf(emptySet<Int>()) }
    val l = a.look
    val tasks = listOf(
        Triple(l.letter(Pad.CONFIRM), "Type a letter", "${l.letter(Pad.CONFIRM)} on any key"),
        Triple("L1", "Make a capital", "L1, then a letter"),
        Triple(l.letter(Pad.Y), "Add a space", if (a.prefs.showHints) "${l.letter(Pad.Y)}, as on its key" else "${l.letter(Pad.Y)} anywhere"),
        Triple(l.letter(Pad.X), "Delete a letter", if (a.prefs.showHints) "${l.letter(Pad.X)}, as on its key" else "${l.letter(Pad.X)} anywhere"),
    )
    val current = tasks.indices.firstOrNull { it !in done }
    val buttonsToo = LocalHintsShown.current
    var typed by remember { mutableStateOf(false) }
    val ready = if (buttonsToo) done.size == tasks.size else typed
    val change: (String) -> Unit = { new ->
        val now = done.toMutableSet()
        if (new.length < text.length) now += 3
        if (new.count { it.isLetterOrDigit() } > text.count { it.isLetterOrDigit() }) now += 0
        if (new.count { it.isUpperCase() } > text.count { it.isUpperCase() }) now += 1
        if (new.count { it == ' ' } > text.count { it == ' ' }) now += 2
        done = now
        text = new
        if (new.isNotEmpty()) typed = true
    }
    LaunchedEffect(ready) { a.tryDone = ready }
    val steps = a.tick.let { a.stepNames }
    val index = setupIndex(SetupStep.TRY, steps)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // the keyboard is open: too little room for the whole step (the G2 keeps 140 to 160 above Ember's keys)
        val typing = maxHeight < 360.dp
        val panel = !typing && !a.fromSettings && maxWidth >= FireSpec.NARROW
        val upright = maxWidth < FireSpec.NARROW
        // Back and Skip stand in the last line on every screen, with and without hints, as in every step. Opened from the settings
        // they stand under the step, which then just fits a handheld: they keep 14 above the bar (the guide: at least 12), and
        // the gaps tighten a little more where Android's status bar takes some of the height.
        val oneLine = !typing && !a.fromSettings
        val roomy = maxHeight >= 500.dp || oneLine
        // the words begin where the kit's frame has them, and so do the hints' end and the buttons
        val edge = if (a.fromSettings) 28.dp else FireSetupSpec.WORDS_COMPACT
        val scroll = rememberScrollState()
        val squeeze = if (roomy) 0f else ((467f - maxHeight.value) / 24f).coerceIn(0f, 1f)
        val buttons: @Composable RowScope.() -> Unit = {
            BackButton(a)
            // only going on once it is done has the accent; Skip is a plain button. From the settings there is nothing to go on to: Back alone
            if (!a.fromSettings) Pill(fireSetupNext(skippable = true, allDone = ready), primary = ready) { a.next() }
        }
        Column(Modifier.fillMaxSize()) {
            if (a.fromSettings && !typing) FireHeader(side = 28.dp) { EmberTitle(settingsPart(SetupStep.TRY), "Settings") { a.onBackPressedDispatcher.onBackPressed() } }
            val words: @Composable (Modifier) -> Unit = { room -> CompositionLocalProvider(LocalInFade provides true) { Column(
                    room.fillMaxWidth().fireListFade(scroll).verticalScroll(scroll)
                        .padding(horizontal = if (typing) 20.dp else if (panel) FireSetupSpec.WORDS else edge)
                        .padding(top = if (typing) 10.dp else (14f - 8f * squeeze).dp, bottom = if (typing) 10.dp else 14.dp),
                    verticalArrangement = Arrangement.spacedBy(if (typing) 8.dp else (10f - 3f * squeeze).dp, if (typing) Alignment.Top else Alignment.CenterVertically),
                ) {
                    if (typing) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (!a.fromSettings) BasicText("STEP ${index + 1} OF ${steps.size}", style = fireCaps(fp.accentText))
                        BasicText("Try it yourself", style = fireTitle(FireType.CARD_TITLE_NARROW, fp.text), maxLines = 1)
                    } else {
                        if (!a.fromSettings) BasicText("STEP ${index + 1} OF ${steps.size}", style = fireCaps(fp.accentText))
                        // from the settings the header already says "Try it"
                        if (!a.fromSettings) BasicText("Try it yourself", style = fireTitle(FireType.SETUP_TITLE, fp.text), maxLines = 2)
                        BasicText("Type anything. Nothing here is saved.", Modifier.padding(top = 2.dp, bottom = if (roomy) 10.dp else (2f - 2f * squeeze).dp), style = fireText(FireType.SETUP_TEXT, fp.sub, FontWeight.Normal).copy(lineHeight = 24.sp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.weight(1f)) { TryField(text, change, field, if (typing && upright) "" /* the caret stands there, and the words have no room */ else if (buttonsToo) "Press ${l.letter(Pad.CONFIRM)} here, then type" else "Tap here, then type") { a.next() } }
                        if (typing) buttons()
                    }
                    if (!buttonsToo) Unit
                    else if (typing && upright) FlowRow(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        tasks.forEachIndexed { i, (key, label, _) -> Task(key, label, i in done, i == current) }
                    }
                    else if (typing) Row(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
                        tasks.forEachIndexed { i, (key, label, _) -> Task(key, label, i in done, i == current) }
                    } else {
                        // the tasks as the kit's task cards: a coal until done, then a lit ember; the next one brighter
                        val beside = cardsBeside(tasks.map { it.second to it.third })
                        fun card(i: Int): @Composable (Modifier) -> Unit = { FireOptionCard(tasks[i].second, tasks[i].third, fp, false, it, LocalAnim.current, task = FireSetupTask(i in done, i == current)) }
                        Column(verticalArrangement = Arrangement.spacedBy(CARD_ROWS)) {
                            tasks.indices.chunked(2).forEach { row -> CardRow(beside, card(row[0]), card(row[1]), padding = PaddingValues(0.dp)) }
                        }
                    }
                    if (!typing && !oneLine) Row(Modifier.padding(top = if (roomy) 14.dp else (6f - 4f * squeeze).dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, content = buttons)
                } } }
            // held upright: the logo and the embers at the top and the words above the buttons, as in every step
            if (heldUpright() && !a.fromSettings) FireSetupUpright(
                FireApp.Ember, fp, steps.size, index, Modifier.weight(1f), LocalAnim.current, words = { words(Modifier) },
                buttons = { if (oneLine) FireSetupBar(start = FireWideSpec.EDGE, upright = true) { SetupButtons(buttons) } },
            ) else Row(Modifier.weight(1f).fillMaxWidth()) {
                if (panel) EmberSetupPanel(fp, steps, index)
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    words(Modifier.weight(1f))
                    if (oneLine) FireSetupBar(start = if (panel) FireSetupSpec.WORDS else edge) { SetupButtons(buttons) }
                }
            }
            if (!oneLine && !typing && buttonsToo) FireBottomBar(fp, setupHints(a, SetupStep.TRY), side = edge)
        }
    }
}

/**
 * One task of Try it while the keyboard is open, in one line: its ember (a coal until done, then lit), its button and its
 * words. The next one to do has brighter text than the others, never a ring: only the focus has a ring.
 */
@Composable
private fun Task(key: String, label: String, done: Boolean, next: Boolean) {
    val fp = LocalFire.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FireEmberDot(done, fp)
        Glyph(key)
        BasicText(label, style = fireText(FireType.SMALL, if (next) fp.text else fp.sub, if (next) FontWeight.SemiBold else FontWeight.Medium), maxLines = 1)
    }
}

/**
 * The field of "Try it". Confirm (the centre of the D-pad here) opens the keyboard again after it was closed,
 * and up and down always leave the field, so the setup can be continued.
 */
@Composable
private fun TryField(text: String, onChange: (String) -> Unit, focusRequester: FocusRequester, hint: String, onDone: () -> Unit) {
    val p = LocalPal.current
    var focused by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val shape = RoundedCornerShape(12.dp)
    ConfirmDoes(focused) { keyboard?.show() }
    BasicTextField(
        text, onChange,
        Modifier.reveal(focusAir()).fillMaxWidth().focusRequester(focusRequester).onFocusChanged { focused = it.isFocused }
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
        textStyle = fireText(FireType.ROW, p.text),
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
                if (text.isEmpty()) T(hint, size = FireType.ROW, color = p.sub)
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
        "Open any text field and Ember appears. The sliders on the keyboard open the settings; the tour is there again under Try it.",
    ) {
        BackButton(a)
        Pill("Open settings") { a.openSettings() }
        Pill("Done", primary = true, focusRequester = first) { a.next() }
    }
}
