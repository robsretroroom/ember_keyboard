package app.hearth.ember

import android.content.ComponentName
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.platform.testTag
import android.os.SystemClock
import android.view.MotionEvent
import androidx.compose.ui.graphics.toArgb
import app.hearth.ember.firelight.FireControllerMode
import app.hearth.ember.firelight.ember.fire
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What a finger does: the key popups, the clipboard's X, closing the accents, and the setup without a controller. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w390dp-h844dp-port-mdpi")
class EmberTouchTest {
    @get:org.junit.Rule(order = -1) val quick = QuickClock()
    @get:org.junit.Rule(order = -2) val fresh = FreshFrames()

    @get:Rule(order = 0)
    val register = object : org.junit.rules.TestWatcher() {
        override fun starting(description: org.junit.runner.Description) {
            val app = RuntimeEnvironment.getApplication()
            Shadows.shadowOf(app.packageManager).addActivityIfNotPresent(ComponentName(app, ComponentActivity::class.java))
        }
    }

    @get:Rule(order = 1)
    val rule = createComposeRule()

    /** Nobody has asked for Hearth yet. HearthTheme lives as long as the whole run, so an earlier test's answer ("not there") could still count, or come in between. */
    @org.junit.Before fun forgetHearth() {
        fun field(name: String) = HearthTheme.javaClass.getDeclaredField(name).apply { isAccessible = true }
        (field("io").get(HearthTheme) as java.util.concurrent.ExecutorService).submit { }.get()
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        field("status").set(HearthTheme, HearthTheme.Status.UNKNOWN)
        for (name in listOf("installed", "running", "again")) field(name).setBoolean(HearthTheme, false)
        // Ember remembers its last page until it is closed: each test starts Ember anew
        SettingsActivity.lastPage = 0
        RuntimeEnvironment.setFontScale(1f)
    }

    private fun edit(vararg c: String) = Kb().apply { narrow = true; layer = Layer.EDIT; clips = c.toList() }

    @Test fun theXRemovesAndNeverPastes() {
        // the entry with the focus: its key is lifted, the X must still be on top
        val kb = edit("one", "two", "three").apply { row = 0; col = 1 }
        val pasted = mutableListOf<Int>()
        val removed = mutableListOf<Int>()
        rule.setContent {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                KeyboardView(kb, onKey = { _, c -> pasted += c }, onHint = {}, onRemoveClip = { removed += it })
            }
        }
        rule.onNodeWithContentDescription("Remove two").performTouchInput { click() }
        rule.waitForIdle()
        assertEquals(listOf(1), removed)
        assertEquals(emptyList<Int>(), pasted)
        // beside the X, 40 from its middle: the entry itself
        rule.onNodeWithContentDescription("Remove two").performTouchInput { click(center.copy(x = center.x - 40f)) }
        rule.waitForIdle()
        assertEquals(listOf(1), pasted)
    }

    @Test fun theControllerReachesEveryEntryAndTheTools() {
        val kb = edit("one", "two").apply { row = 1; col = 1 }
        kb.move(0, -1)
        assertTrue(kb.focused()?.act is Act.Clip)
        kb.move(1, 0)
        assertTrue(kb.focused()?.act is Act.Clip)
        kb.move(0, 1)
        assertEquals(1, kb.row)
        // without entries the tools have their old four rows
        assertEquals(4, edit().rows().size)
    }

    @Test fun aTapOnTheHeldLetterOnlyClosesItsAccents() {
        val ime = Robolectric.buildService(EmberIme::class.java).create().get()
        val kb = EmberIme::class.java.getDeclaredField("kb").apply { isAccessible = true }.get(ime) as Kb
        kb.focusLetter("a")
        val at = kb.row to kb.col
        kb.accents = accentsOf("a")
        ime.tapKey(at.first, at.second)
        assertNull(kb.accents)
        assertEquals(at, kb.row to kb.col)
        // another key closes them too, and is pressed
        kb.accents = accentsOf("a")
        ime.tapKey(0, 0)
        assertNull(kb.accents)
        assertEquals(0 to 0, kb.row to kb.col)
    }

    private fun activity(step: SetupStep, mode: FireControllerMode = FireControllerMode.Auto): SettingsActivity {
        Prefs(RuntimeEnvironment.getApplication()).controllerMode = mode
        val saved = Bundle().apply { putInt("step", step.ordinal) }
        return Robolectric.buildActivity(SettingsActivity::class.java).create(saved).start().postCreate(saved).resume().get()
    }

    @Test fun withoutAControllerTheSetupAsksNothingAboutButtons() {
        val a = activity(SetupStep.TURN_ON)
        a.next()
        assertEquals(SetupStep.LAYOUT, a.step)
        assertEquals(0 to 1, a.pageOf(SetupStep.LAYOUT))
        a.next()
        assertEquals(SetupStep.LOOK, a.step)
        a.next()
        assertEquals(SetupStep.TOUR_TYPE, a.step)
    }

    @Test fun nextTappedOnTheFirstStepBringsTheQuestionLater() {
        val a = activity(SetupStep.TURN_ON, FireControllerMode.On)
        a.next()
        assertEquals(SetupStep.CONFIRM, a.step)
        assertEquals(0 to 3, a.pageOf(SetupStep.CONFIRM))
        a.next()
        assertEquals(SetupStep.LETTER, a.step)
        a.next()
        assertEquals(SetupStep.LAYOUT, a.step)
        assertEquals(2 to 3, a.pageOf(SetupStep.LAYOUT))
        a.back()
        a.back()
        a.onlyTouch()
        assertEquals(SetupStep.LAYOUT, a.step)
    }

    @Test fun askedOnTheFirstStepOnlyTheLetterIsLeft() {
        val a = activity(SetupStep.TURN_ON, FireControllerMode.On)
        a.confirmAsked = true
        a.next()
        assertEquals(SetupStep.LETTER, a.step)
        assertEquals(0 to 2, a.pageOf(SetupStep.LETTER))
    }

    @Test fun hearthsLetterCountsOnlyWhenItSendsOne() {
        val p = Prefs(RuntimeEnvironment.getApplication())
        p.hearthLayout = true
        p.hearthConfirm = "right"
        p.lettersSwapped = false
        assertEquals("B", resolveLook(p, dark = true).letter(Pad.CONFIRM))
        assertTrue(!p.hearthSetsLetter)
        p.hearthLetter = "A"
        assertTrue(p.hearthSetsLetter)
        assertEquals("A", resolveLook(p, dark = true).letter(Pad.CONFIRM))
        assertEquals("X", resolveLook(p, dark = true).letter(Pad.X))
        // Hearth's layout off: Ember's own again
        p.hearthLayout = false
        assertEquals("A", resolveLook(p, dark = true).letter(Pad.CONFIRM))
        assertEquals("B", resolveLook(p, dark = true).letter(Pad.BACK))
    }

    @Config(qualifiers = "de-w390dp-h844dp-port-mdpi")
    @Test fun aNewInstallTakesTheLettersOfTheLanguage() {
        val p = Prefs(RuntimeEnvironment.getApplication())
        assertEquals(LetterLayout.QWERTZ, p.letters)
        assertEquals("", p.layout)
        val a = activity(SetupStep.TOUR_TYPE)
        a.skipTour()
        assertEquals("QWERTZ", p.layout)
    }

    @Config(qualifiers = "de-w390dp-h844dp-port-mdpi")
    @Test fun anUpdateKeepsTheLettersOfAFinishedSetup() {
        val ctx = RuntimeEnvironment.getApplication()
        ctx.getSharedPreferences("ember", 0).edit().putBoolean("setupDone", true).putBoolean("hearthLayout", false).commit()
        assertEquals(LetterLayout.QWERTY, Prefs(ctx).letters)
    }

    @Test fun theSetupRunAgainLeadsBackToTheSettings() {
        val a = activity(SetupStep.LAYOUT)
        a.openSettings()
        a.runSetupAgain("Run the setup again")
        assertEquals(SetupStep.WELCOME, a.step)
        a.back()
        assertNull(a.step)
        a.runSetupAgain("Run the setup again")
        a.skipTour()
        assertEquals(SetupStep.READY, a.step)
        a.next()
        assertNull(a.step)
        assertTrue(!a.isFinishing)
    }

    // ---- the key popups

    private fun keys(kb: Kb, typed: MutableList<String> = mutableListOf()): Kb {
        rule.setContent {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                KeyboardView(kb, onKey = { r, c -> typed += kb.rows()[r][c].label }, onHint = {}, onHold = { r, c -> kb.row = r; kb.col = c; kb.accents = accentsOf(kb.rows()[r][c].label) })
            }
        }
        rule.waitForIdle()
        return kb
    }
    private fun down(name: String) = rule.onNodeWithContentDescription(name).performTouchInput { down(center) }.also { rule.waitForIdle() }
    private fun up(name: String) = rule.onNodeWithContentDescription(name).performTouchInput { up() }.also { rule.waitForIdle() }
    private fun shown(kb: Kb) = if (kb.popupsHere && kb.accents == null) kb.pressed.map { it.label } else emptyList()

    @Test fun aLetterShowsUntilTheFingerLiftsAndIsTypedOnce() {
        val typed = mutableListOf<String>()
        val kb = keys(Kb().apply { popups = true }, typed)
        down("g")
        assertEquals(listOf("g"), shown(kb))
        assertEquals(emptyList<String>(), typed)
        up("g")
        assertEquals(emptyList<String>(), shown(kb))
        assertEquals(listOf("g"), typed)
        // slid off: it goes, and nothing is typed, as before
        down("h")
        rule.onNodeWithContentDescription("h").performTouchInput { moveTo(center.copy(y = center.y + 400f)); up() }
        rule.waitForIdle()
        assertEquals(emptyList<String>(), shown(kb))
        assertEquals(listOf("g"), typed)
    }

    @Test fun onlyLettersDigitsAndSymbolsHaveAPopup() {
        val kb = keys(Kb().apply { popups = true; webField = true })
        for (name in listOf("Shift", "Space", "Delete")) { down(name); assertEquals(name, emptyList<String>(), shown(kb)); up(name) }
        fun have(l: Layer) = Kb().apply { layer = l; webField = true }.rows().flatten().filter { it.hasPopup }.map { it.label }
        assertTrue(have(Layer.LETTERS).containsAll("1234567890qwertyuiopasdfghjklzxcvbnm".map { it.toString() }))
        assertTrue(".com" !in have(Layer.LETTERS) + have(Layer.SYMBOLS))
        assertTrue(have(Layer.NUMBERS).containsAll("1234567890".map { it.toString() }))
        assertEquals(emptyList<String>(), have(Layer.EDIT))
    }

    @Test fun theAccentsOfAHeldLetterTakeItsPopupAway() {
        val kb = keys(Kb().apply { popups = true })
        down("a")
        assertEquals(listOf("a"), shown(kb))
        rule.mainClock.advanceTimeBy(1000)
        rule.waitForIdle()
        assertTrue(kb.accents != null)
        assertEquals(emptyList<String>(), shown(kb))
    }

    @Test fun aPasswordFieldAndTheSwitchLeaveNoPopupAndNoStrip() {
        val kb = keys(Kb().apply { popups = true })
        assertTrue(kb.strip > 0)
        kb.password = true
        rule.waitForIdle()
        assertEquals(0, kb.strip)
        down("g"); assertEquals(emptyList<Press>(), kb.pressed.toList()); up("g")
        kb.password = false
        rule.waitForIdle()
        assertTrue(kb.strip > 0)
        kb.popups = false
        rule.waitForIdle()
        assertEquals(0, kb.strip)
        down("g"); assertEquals(emptyList<Press>(), kb.pressed.toList()); up("g")
    }

    /** The keys stay where they are with and without the strip: it only lies above them. */
    @Test fun theStripNeverMovesTheKeys() {
        val kb = keys(Kb().apply { popups = true })
        fun place() = rule.onNodeWithContentDescription("g").fetchSemanticsNode().boundsInRoot
        val with = place()
        kb.password = true
        rule.waitForIdle()
        assertEquals(with, place())
    }

    // a screen with hardly any room above the keys: the strip gets what is left, the keys keep their height
    @Config(qualifiers = "w640dp-h330dp-land-mdpi")
    @Test fun theStripTakesNothingFromTheKeys() {
        val kb = keys(Kb().apply { popups = true })
        val high = rule.onNodeWithContentDescription("g").fetchSemanticsNode().boundsInRoot
        assertTrue("strip ${kb.strip}", kb.strip in 0..40)
        kb.popups = false
        rule.waitForIdle()
        assertEquals(high, rule.onNodeWithContentDescription("g").fetchSemanticsNode().boundsInRoot)
    }

    /** What Android is told: the keyboard, for the app's place and for touches, starts under the strip. */
    @Test fun androidHearsThatTheKeyboardStartsUnderTheStrip() {
        val ime = Robolectric.buildService(EmberIme::class.java).create().get()
        val kb = EmberIme::class.java.getDeclaredField("kb").apply { isAccessible = true }.get(ime) as Kb
        fun insets() = android.inputmethodservice.InputMethodService.Insets().also { ime.onComputeInsets(it) }
        // hidden: nothing is added
        kb.strip = 73
        val hidden = insets()
        kb.strip = 0
        assertEquals(insets().contentTopInsets, hidden.contentTopInsets)
        // on the screen, without Android's window around it
        android.inputmethodservice.InputMethodService::class.java.getDeclaredField("mDecorViewVisible").apply { isAccessible = true }.setBoolean(ime, true)
        assertTrue(ime.isInputViewShown)
        kb.strip = 0
        val plain = insets()
        kb.strip = 73
        val strip = insets()
        assertEquals(plain.contentTopInsets + 73, strip.contentTopInsets)
        assertEquals(plain.visibleTopInsets + 73, strip.visibleTopInsets)
        assertEquals(android.inputmethodservice.InputMethodService.Insets.TOUCHABLE_INSETS_VISIBLE, strip.touchableInsets)
    }

    // ---- the accent colours and the step "Look"

    @Test fun theHeadingNamesTheColourWithTheFocus() {
        val flare = accentNames.indexOf("Flare")
        assertEquals("Accent colour  \u00B7  Amber", accentHeading(-1, 0, false))
        assertEquals("Accent colour  \u00B7  Blue", accentHeading(2, 0, false))
        assertEquals("Accent colour  \u00B7  Flare, with grey surfaces", accentHeading(flare, 0, false))
        assertEquals("Accent colour  \u00B7  Flare, with grey surfaces", accentHeading(-1, flare, false))
        assertEquals("Accent colour  \u00B7  Set in Hearth", accentHeading(2, 0, true))
    }

    @Test fun theCirclesMoveCloserThenStandInThreeRows() {
        // the G2, then the setup (24 at each side) and the settings (12 of their own at each side) on phones
        assertEquals(CirclePlace(6, 8f, 12f), circlePlace(476f, 12f))
        assertEquals(CirclePlace(6, 6f, 0f), circlePlace(342f, 0f))
        assertEquals(CirclePlace(6, 1.2f, 12f), circlePlace(342f, 12f))
        assertEquals(CirclePlace(6, 0f, 0f), circlePlace(312f, 0f))
        assertEquals(CirclePlace(6, 0f, 0f), circlePlace(312f, 12f))
        assertEquals(CirclePlace(4, 8f, 0f), circlePlace(311f, 0f))
        assertEquals(CirclePlace(4, 8f, 12f), circlePlace(272f, 12f))
        for (w in 232..600) for (s in listOf(0f, 12f)) circlePlace(w.toFloat(), s).let {
            assertTrue("$w $it", 2 * it.side + it.columns * CIRCLE + (it.columns - 1) * it.gap <= w + 0.5f && it.side >= 0f)
        }
    }

    @Test fun theStepLookFollowsMatchHearth() {
        val theme = HearthTheme.javaClass.getDeclaredField("status").apply { isAccessible = true }
        val before = theme.get(HearthTheme)
        val a = activity(SetupStep.LAYOUT)
        try {
            assertEquals(listOf("Welcome", "Turn on", "Your keys", "Look", "Tour and try", "Done"), a.stepNames)
            theme.set(HearthTheme, HearthTheme.Status.FOUND)
            a.prefs.matchHearth = true
            assertEquals(5, a.stepNames.size)
            a.next()
            assertEquals(SetupStep.TOUR_TYPE, a.step)
            a.back()
            // Hearth is gone: the step is there although Match Hearth is still on
            theme.set(HearthTheme, HearthTheme.Status.MISSING)
            assertEquals(6, a.stepNames.size)
            a.next()
            assertEquals(SetupStep.LOOK, a.step)
        } finally { theme.set(HearthTheme, before); a.prefs.matchHearth = false }
    }

    // ---- windows, lists and texts on small screens

    private val main = java.io.File("src/main/kotlin")
    private fun sources() = main.walk().filter { it.extension == "kt" }.toList().also { assertTrue("the source is there", it.size > 5) }

    /** Ember's settings in a state of its own, as after a turn of the screen. */
    private fun screen(prefs: (Prefs) -> Unit = {}, state: Bundle.() -> Unit): SettingsActivity {
        // as with a controller: Compose's clickables take the focus only then
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().setInTouchMode(false)
        Prefs(RuntimeEnvironment.getApplication()).also { it.setupDone = true; prefs(it) }
        val saved = Bundle().apply { putBoolean("settingsAnyway", true); putInt("step", -1); state() }
        val made = Robolectric.buildActivity(SettingsActivity::class.java).create(saved).start().postCreate(saved).resume().visible()
        away = { made.pause(); settle(); made.resume(); settle() }
        close = { made.pause().stop().destroy(); isOpen = false; settle() }
        isOpen = true
        return made.get().also { settle() }
    }
    /** Takes the last [screen] away, so its texts and its focus are gone too. */
    private var close = { }
    /** Ember goes to the back and comes to the front again. */
    private var away = { }
    private var pause = 1000L
    /** Without any screen Compose's own wait would take two seconds each time. */
    private var isOpen = true
    private fun settle() { Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(pause)); if (isOpen) rule.waitForIdle() }
    private fun SettingsActivity.press(code: Int) {
        for (action in listOf(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.ACTION_UP)) dispatchKeyEvent(android.view.KeyEvent(0L, 0L, action, code, 0))
        settle()
    }
    private fun texts(node: androidx.compose.ui.semantics.SemanticsNode): List<String> =
        node.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text).orEmpty().map { it.text } + node.children.flatMap { texts(it) }
    /** The words on what has the focus; empty when nothing has it. */
    private fun focused(): List<String> =
        rule.onAllNodes(androidx.compose.ui.test.isFocused(), useUnmergedTree = true).fetchSemanticsNodes().lastOrNull()?.let { n ->
            texts(n) + n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription).orEmpty() + "at ${n.boundsInRoot}"
        }.orEmpty()

    /** Every window opens on a very small screen with its button at its full height, above the hints. */
    private fun windows() {
        for ((state, button) in listOf<Pair<Bundle.() -> Unit, String>>(
            { b: Bundle -> b.putInt("tab", 5); b.putBoolean("detail", true); b.putBoolean("about", true) } to "Close",
            { b: Bundle -> b.putInt("tab", 4); b.putBoolean("detail", true); b.putInt("controllerList", 0) } to "Cancel",
            { b: Bundle -> b.putInt("step", SetupStep.LOOK.ordinal); b.putIntArray("trail", intArrayOf(0)); b.putInt("themeList", 0) } to "Cancel",
        )) {
            val a = screen(state = state)
            val node = rule.onAllNodes(androidx.compose.ui.test.hasText(button)).fetchSemanticsNodes().single()
            val limit = RuntimeEnvironment.getApplication().resources.configuration.screenHeightDp - (if (a.hintsShown) 56f else 0f)
            assertEquals("$button is as high as it should be", 44f, node.size.height.toFloat(), 0.6f)
            assertTrue("$button is on the screen: ${node.boundsInRoot} of $limit", node.boundsInRoot.height > 43f && node.boundsInRoot.bottom <= limit)
            close()
        }
    }
    @Config(qualifiers = "w480dp-h320dp-land-mdpi")
    @Test fun everyWindowKeepsItsButtonsOnAFlatScreen() = windows()
    @Config(qualifiers = "w320dp-h480dp-port-mdpi")
    @Test fun everyWindowKeepsItsButtonsOnANarrowScreen() = windows()
    /** A new window has to be added to [windows]. */
    @Test fun allWindowsAreTested() = assertEquals(2, sources().sumOf { f -> f.readLines().count { ("FireDialogCard(" in it || "FireAboutDialog(" in it) && !it.trim().startsWith("*") } })

    /** In the controller's list the choice with the focus is seen whole, clear of the soft edges. */
    @Config(qualifiers = "w480dp-h320dp-land-mdpi")
    @Test fun theChoiceWithTheFocusIsSeenWhole() {
        val a = screen { putInt("tab", 4); putBoolean("detail", true); putInt("controllerList", 0) }
        for (sub in listOf("Button hints while a controller is in use", "Always button hints", "Touch buttons on a narrow screen")) {
            val n = rule.onAllNodes(androidx.compose.ui.test.hasText(sub), useUnmergedTree = true).fetchSemanticsNodes().last()
            assertEquals("$sub ${n.boundsInRoot}", n.size.height.toFloat(), n.boundsInRoot.height, 0.6f)
            a.press(android.view.KeyEvent.KEYCODE_DPAD_DOWN)
        }
    }

    /** Lists that scroll without a soft edge, each with its reason. */
    private val hardEdges = emptyMap<String, String>()
    @Test fun everyListThatScrollsFades() {
        val scrolls = Regex("""\b(verticalScroll|horizontalScroll|LazyColumn|LazyRow|LazyVerticalGrid|LazyHorizontalGrid|HorizontalPager|VerticalPager)\(""")
        val fades = Regex("""\b(fireListFade|fireEdgeFade|fireSideFade|emberSideFade)\(""")
        var found = 0
        for (f in sources()) f.readLines().forEachIndexed { i, line ->
            if (scrolls.containsMatchIn(line) && !line.trim().startsWith("import") && !line.trim().startsWith("*")) {
                found++
                assertTrue("${f.name}:${i + 1} scrolls without a fade on the same line", fades.containsMatchIn(line) || hardEdges.keys.any { it in line })
            }
        }
        assertTrue("the test finds the lists: $found", found >= 6)
    }

    /** "About this setting": every text a row can bring fits, on the smallest screen with the panel. */
    @Config(qualifiers = "w800dp-h440dp-land-mdpi")
    @Test fun everyTextAboutASettingFits() {
        fun set(status: HearthTheme.Status, there: Boolean) {
            fun field(name: String) = HearthTheme.javaClass.getDeclaredField(name).apply { isAccessible = true }
            field("status").set(HearthTheme, status); field("installed").setBoolean(HearthTheme, there); field("running").setBoolean(HearthTheme, true)
        }
        val follow: (Prefs) -> Unit = { it.matchHearth = true; it.hearthLayout = true; it.hearthConfirm = "bottom"; it.hearthLetter = "B" }
        val states = listOf<Triple<HearthTheme.Status, Boolean, (Prefs) -> Unit>>(
            Triple(HearthTheme.Status.MISSING, false) { },
            Triple(HearthTheme.Status.MISSING, false, follow),
            Triple(HearthTheme.Status.MISSING, true, follow),
            Triple(HearthTheme.Status.FOUND, true, follow),
            Triple(HearthTheme.Status.FOUND, true) { follow(it); it.hearthConfirm = "" },
        )
        val bad = sortedSetOf<String>()
        val seen = mutableSetOf<String>()
        val previews = mutableSetOf<String>()
        try {
            // the kit names every text that doesn't fit, also the title and the line of a page before a row has the focus
            app.hearth.ember.firelight.FireAboutFit.cut = { title, text -> bad += "${text.length}: $title: $text" }
            // in normal letters, and in large and the largest ones
            for (scale in listOf(1f, 1.3f, 2f)) for ((status, there, prefs) in states) for (page in settingsCards.indices) {
                RuntimeEnvironment.setFontScale(scale)
                set(status, there)
                val a = screen(prefs) { putInt("tab", page); putBoolean("detail", true) }
                var before = emptyList<String>()
                for (i in 0..40) {
                    val head = rule.onAllNodes(androidx.compose.ui.test.hasText("ABOUT THIS SETTING"), useUnmergedTree = true).fetchSemanticsNodes().singleOrNull()
                    if (head != null) head.parent!!.children.let { all -> seen += texts(all[all.indexOfFirst { it.id == head.id } + 2]) }
                    else {
                        // a theme with the focus: its preview, whole
                        val name = rule.onAllNodes(androidx.compose.ui.test.hasText("PREVIEW", substring = true), useUnmergedTree = true).fetchSemanticsNodes().single()
                        previews += texts(name)
                        for (n in name.parent!!.children) if (texts(n).isNotEmpty() && (cutOrBroken(n) || !whole(n))) bad += "$scale: ${texts(n)}"
                    }
                    val now = focused()
                    if (now == before) break
                    before = now
                    a.press(android.view.KeyEvent.KEYCODE_DPAD_DOWN)
                }
                close()
            }
        } finally {
            app.hearth.ember.firelight.FireAboutFit.cut = null
            set(HearthTheme.Status.UNKNOWN, false); forgetHearth(); Prefs(RuntimeEnvironment.getApplication()).also { it.matchHearth = false; it.hearthLayout = false; it.hearthConfirm = ""; it.hearthLetter = "" }
        }
        println("ABOUT: ${seen.size} texts, longest ${seen.sortedByDescending { it.length }.take(8).map { "${it.length} $it" }}")
        assertEquals("texts that don't fit", "", bad.joinToString("\n"))
        assertEquals(setOf("PREVIEW \u00B7 LIGHT", "PREVIEW \u00B7 DARK", "PREVIEW \u00B7 AMOLED", "PREVIEW \u00B7 FOLLOW SYSTEM"), previews)
        assertTrue("the test sees the texts: ${seen.size} $seen", seen.size > 28)
        assertTrue("about 140 characters at most: ${seen.filter { it.length > 145 }}", seen.none { it.length > 145 })
    }

    // ---- the setup held sideways: down leads to the buttons, up leads back

    private val forward = listOf("Back", "Next", "Skip", "Done", "Open settings")
    private fun downAndUp(prefs: (Prefs) -> Unit = {}) {
        // not the first step: it has no choices, and there A and B are both answers
        for (step in listOf(SetupStep.HEARTH, SetupStep.TURN_ON, SetupStep.LAYOUT, SetupStep.CONFIRM, SetupStep.LETTER, SetupStep.LOOK, SetupStep.TRY, SetupStep.READY)) {
            val a = screen({ it.setupDone = false; prefs(it) }) { putInt("step", step.ordinal); putIntArray("trail", intArrayOf(0)) }
            fun onButton() = focused().any { it in forward }
            val start = focused()
            val way = mutableListOf(start)
            for (i in 0..12) { if (onButton()) break; a.press(android.view.KeyEvent.KEYCODE_DPAD_DOWN); way += focused() }
            println("SETUP $step: $way")
            if (step != SetupStep.CONFIRM) assertTrue("$step: down leads to the buttons, $way", onButton())
            // a step that starts on its own choices: up from every button leads back to them
            if (way.size > 1 && onButton()) for (side in listOf(null, android.view.KeyEvent.KEYCODE_DPAD_RIGHT, android.view.KeyEvent.KEYCODE_DPAD_LEFT)) {
                if (side != null) a.press(side)
                assertTrue("$step: still on a button, ${focused()}", onButton())
                a.press(android.view.KeyEvent.KEYCODE_DPAD_UP)
                assertTrue("$step: up leads back to the step, ${focused()}", focused().isNotEmpty() && !onButton())
                for (i in 0..12) { if (onButton()) break; a.press(android.view.KeyEvent.KEYCODE_DPAD_DOWN) }
            }
            close()
        }
    }
    @Config(qualifiers = "w830dp-h443dp-land-mdpi")
    @Test fun downLeadsToTheButtonsAndUpBack() = downAndUp()
    @Config(qualifiers = "w640dp-h360dp-land-mdpi")
    @Test fun downLeadsToTheButtonsAndUpBackOnASmallScreen() = downAndUp()
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun downLeadsToTheButtonsAndUpBackOn4To3() = downAndUp { it.controllerMode = app.hearth.ember.firelight.FireControllerMode.On }
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun downLeadsToTheButtonsAndUpBackOnAPhone() = downAndUp { it.controllerMode = app.hearth.ember.firelight.FireControllerMode.On }

    /** L and R keys, A, X, Y, B, Select, Start: by what a button does, also where its letter is another one. */
    @Test fun theHintsStandInTheOrderOfEveryBar() {
        fun order(swapped: Boolean) = Look(palette(ThemeMode.DARK, 0), confirmRight = false, lettersSwapped = swapped).let { l ->
            inOrder(l, listOf("Start", l.letter(Pad.BACK), l.letter(Pad.CONFIRM), "L1/R1").map { app.hearth.ember.firelight.FireHint(it, it) }).map { it.key }
        }
        assertEquals(listOf("L1/R1", "A", "B", "Start"), order(false))
        assertEquals(listOf("L1/R1", "B", "A", "Start"), order(true))
    }

    /** On 4:3 without hints: with the focus on the last button, a controller's first press brings the hints, and the button stays where it is, focus and all. */
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun theFirstPressOnAControllerMovesNoButton() {
        val inUse = app.hearth.ember.firelight.FireController.javaClass.getDeclaredMethod("setInUse", Boolean::class.javaPrimitiveType).apply { isAccessible = true }
        fun noticed(on: Boolean) { inUse.invoke(app.hearth.ember.firelight.FireController, on); settle() }
        try {
            for ((step, button) in listOf(SetupStep.LAYOUT to "Next", SetupStep.LOOK to "Next", SetupStep.TRY to "Skip")) {
                noticed(false)
                val a = screen({ it.setupDone = false; it.controllerMode = FireControllerMode.Auto }) { putInt("step", step.ordinal); putIntArray("trail", intArrayOf(0)) }
                for (i in 0..12) { if (focused().any { it in forward }) break; a.press(android.view.KeyEvent.KEYCODE_DPAD_DOWN) }
                if (button !in focused()) a.press(android.view.KeyEvent.KEYCODE_DPAD_RIGHT)
                val before = focused()
                assertTrue("$step: on $button, $before", button in before)
                fun hints() = rule.onAllNodes(androidx.compose.ui.test.hasText("Select"), useUnmergedTree = true).fetchSemanticsNodes().size
                noticed(true)
                assertEquals("$step: the setup has no hints", 0, hints())
                assertEquals("$step: same button, same place, still the focus", before, focused())
                close()
            }
        } finally { noticed(false) }
    }

    /**
     * The setup's last line on a phone held upright, at three widths, with the normal and the largest text, without and with a controller: no word on the
     * screen is cut, the buttons stand whole in one line at the same height in every step, clear of Android's own bar, and an open
     * keyboard or a controller's first press doesn't take the focus.
     */
    private fun lastLine(width: Int, height: Int) {
        val inUse = app.hearth.ember.firelight.FireController.javaClass.getDeclaredMethod("setInUse", Boolean::class.javaPrimitiveType).apply { isAccessible = true }
        fun noticed(on: Boolean) { inUse.invoke(app.hearth.ember.firelight.FireController, on); settle() }
        val androidsBar = 48
        val wrong = mutableListOf<String>()
        isOpen = false
        pause = 120L // many screens, so without animations
        android.provider.Settings.Global.putFloat(RuntimeEnvironment.getApplication().contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        try {
            for (scale in listOf(1f, 1.3f)) for (controller in listOf(false, true)) {
                RuntimeEnvironment.setFontScale(scale)
                val lines = mutableSetOf<Float>()
                for (step in listOf(SetupStep.WELCOME, SetupStep.HEARTH, SetupStep.TURN_ON, SetupStep.LAYOUT, SetupStep.CONFIRM, SetupStep.LETTER, SetupStep.LOOK, SetupStep.TRY, SetupStep.READY)) {
                    val at = "$width, text $scale, controller $controller, $step"
                    noticed(controller)
                    val a = screen({ it.setupDone = false; it.controllerMode = FireControllerMode.Auto }) { putInt("step", step.ordinal); if (step != SetupStep.WELCOME) putIntArray("trail", intArrayOf(0)) }
                    /* the keyboard, as adjustResize gives it to the window: the room at the bottom that isn't the app's */
                    fun bars(bottom: Int) {
                        val insets = androidx.core.view.WindowInsetsCompat.Builder()
                            .setInsets(androidx.core.view.WindowInsetsCompat.Type.statusBars(), androidx.core.graphics.Insets.of(0, 24, 0, 0))
                            .setInsets(androidx.core.view.WindowInsetsCompat.Type.navigationBars(), androidx.core.graphics.Insets.of(0, 0, 0, bottom)).build()
                        a.window.decorView.dispatchApplyWindowInsets(insets.toWindowInsets()!!)
                        settle()
                    }
                    bars(androidsBar)
                    fun check(bottom: Int, what: String) {
                        val buttons = rule.onAllNodes(androidx.compose.ui.test.hasClickAction()).fetchSemanticsNodes().filter { n -> texts(n).any { it in forward || it == "I only use touch" } }
                        if (buttons.isEmpty()) wrong += "$what: no buttons"
                        for (b in buttons) {
                            val r = b.boundsInWindow
                            if (r.left < 0f || r.right > width || r.bottom > bottom || r.height < 41f) wrong += "$what: ${texts(b)} at $r"
                        }
                        // the last step's third button gets a line of its own above where the words don't fit
                        val line = buttons.filterNot { b -> "Open settings" in texts(b) }
                        if (line.map { it.boundsInWindow.center.y }.toSet().size > 1) wrong += "$what: not in one line"
                        for (n in rule.onAllNodes(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes()) {
                            val l = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
                            n.config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action!!(l)
                            val t = l.singleOrNull() ?: continue
                            val button = buttons.any { b -> texts(b) == texts(n) }
                            val word = t.multiParagraph.intrinsics.minIntrinsicWidth > n.size.width + 1
                            if (word || t.didOverflowHeight || (0 until t.lineCount).any { t.isLineEllipsized(it) } || (button && t.lineCount > 1)) wrong += "$what: cut: ${texts(n)} ${n.boundsInWindow.width} wide, ${t.lineCount} lines, whole ${t.multiParagraph.intrinsics.maxIntrinsicWidth}"
                        }
                        if (what == at) lines += line.first().boundsInWindow.center.y
                    }
                    check(height - androidsBar, at)
                    if (step == SetupStep.TRY) {
                        fun typing() = rule.onAllNodes(androidx.compose.ui.test.isFocused() and androidx.compose.ui.test.hasSetTextAction()).fetchSemanticsNodes().size
                        assertEquals("$at: the field has the focus", 1, typing())
                        bars(280)
                        check(height - 280, "$at, keyboard open")
                        assertEquals("$at, keyboard open: the field keeps the focus", 1, typing())
                    } else if (!controller && step != SetupStep.WELCOME) {
                        for (i in 0..12) { if (focused().any { it in forward }) break; a.press(android.view.KeyEvent.KEYCODE_DPAD_DOWN) }
                        // the key in "Back" comes with the first press; it is all that may change
                        fun still() = focused().filter { it != "B" }
                        val before = still()
                        assertTrue("$at: on a button, $before", step == SetupStep.CONFIRM || before.any { it in forward })
                        noticed(true)
                        assertEquals("$at: the first press moves nothing", before, still())
                    }
                    close()
                }
                println("LAST LINE $width $scale $controller: $lines")
                if (lines.size != 1) wrong += "$width, text $scale, controller $controller: the line stands at $lines"
            }
        } finally { noticed(false); RuntimeEnvironment.setFontScale(1f) }
        assertTrue(wrong.joinToString("\n"), wrong.isEmpty())
    }
    @Config(qualifiers = "w320dp-h640dp-port-mdpi")
    @Test fun theSetupsLastLineOnAPhone320() = lastLine(320, 640)
    @Config(qualifiers = "w360dp-h740dp-port-mdpi")
    @Test fun theSetupsLastLineOnAPhone360() = lastLine(360, 740)
    @Config(qualifiers = "w411dp-h891dp-port-mdpi")
    @Test fun theSetupsLastLineOnAPhone411() = lastLine(411, 891)

    // ---- 0.3.0-rc16: About, the licences, no word cut in the settings on a phone

    /** "Private by design" is there to be read: on the narrowest phone all of it is. No row of System is cut there either. */
    @Config(qualifiers = "w320dp-h640dp-port-mdpi")
    @Test fun systemShowsWhole() {
        screen { putInt("tab", 5); putBoolean("detail", true) }
        val all = rule.onAllNodes(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes()
        val words = mutableListOf<String>()
        for (n in all) {
            val l = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
            n.config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action!!(l)
            val t = l.single()
            words += t.layoutInput.text.text
            assertTrue("cut: ${words.last()}", !t.didOverflowHeight && (0 until t.lineCount).none { t.isLineEllipsized(it) })
        }
        for (w in listOf("Android keyboard list", "Show the tour", "Run the setup again", "About Ember", "Source code", "Licences", "Private by design")) assertTrue("$w in $words", w in words)
        assertTrue("$words", words.any { it.startsWith("No internet access") })
        // in the guide's order
        assertEquals(listOf("ACCESS", "HELP", "ABOUT"), words.map { it.uppercase() }.filter { it in listOf("ACCESS", "HELP", "ABOUT") })
        close()
    }

    private val up = android.view.KeyEvent.KEYCODE_DPAD_UP
    private val down = android.view.KeyEvent.KEYCODE_DPAD_DOWN
    private val confirm = android.view.KeyEvent.KEYCODE_BUTTON_A
    private val back = android.view.KeyEvent.KEYCODE_BUTTON_B

    /** From the first row of System down to the row [name]. */
    private fun SettingsActivity.goTo(name: String) {
        for (i in 0..12) { if (focused().any { it == name }) return; press(down) }
        throw AssertionError("$name never has the focus: ${focused()}")
    }

    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun theLicencesWithAController() {
        val a = screen({ it.controllerMode = FireControllerMode.On }) { putInt("tab", 5); putBoolean("detail", true) }
        a.goTo("Licences")
        a.press(confirm)
        assertTrue("open", a.licences && !a.licencesNarrow)
        assertEquals(0, a.licence)
        a.press(android.view.KeyEvent.KEYCODE_BUTTON_R1)
        assertTrue("R1 scrolls", a.licenceText.value > 0)
        a.press(android.view.KeyEvent.KEYCODE_BUTTON_L1)
        assertEquals("L1 scrolls back", 0, a.licenceText.value)
        a.press(confirm)
        assertTrue("confirm on a row does nothing here", a.licences && !a.licenceOpen)
        // every row, seen whole when it has the focus
        for (i in 1..a.licenceList.lastIndex) {
            a.press(down)
            assertEquals(i, a.licence)
            assertEquals("each text starts at its top", 0, a.licenceText.value)
            val name = a.licenceList[i].name
            val n = rule.onAllNodes(androidx.compose.ui.test.hasText(name), useUnmergedTree = true).fetchSemanticsNodes().first()
            assertEquals("$name is seen whole: ${n.boundsInRoot}", n.size.height.toFloat(), n.boundsInRoot.height, 0.6f)
        }
        a.press(down)
        assertEquals("the last row is the end", a.licenceList.lastIndex, a.licence)
        repeat(a.licenceList.size) { a.press(up) }
        assertTrue("above the first row is the back button", a.licenceBack)
        a.press(down)
        assertTrue("and down leads back", !a.licenceBack && a.licence == 0)
        a.press(back)
        assertTrue("closed", !a.licences && a.detail)
        assertTrue("the focus is on its row: ${focused()}", "Licences" in focused())
        close()
    }

    @Config(qualifiers = "w480dp-h320dp-land-mdpi")
    @Test fun theLicencesOnANarrowScreen() {
        val a = screen({ it.controllerMode = FireControllerMode.On }) { putInt("tab", 5); putBoolean("detail", true) }
        a.goTo("Licences")
        a.press(confirm)
        assertTrue(a.licences && a.licencesNarrow && !a.licenceOpen)
        a.press(down)
        a.press(confirm)
        assertTrue("the text has its own page", a.licenceOpen && a.licence == 1)
        a.press(down)
        assertTrue("down scrolls", a.licenceText.value > 0)
        a.press(up)
        a.press(up)
        assertTrue("above the text is the back button", a.licenceBack)
        a.press(confirm)
        assertTrue("which leads to the list", a.licences && !a.licenceOpen && a.licence == 1 && !a.licenceBack)
        a.press(confirm)
        a.press(back)
        assertTrue("as B does", a.licences && !a.licenceOpen)
        a.press(back)
        assertTrue("then to the settings", !a.licences && a.detail && "Licences" in focused())
        close()
    }

    /** By touch, on a phone without a controller: a row opens its text, and the header's button leads back. */
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun theLicencesByTouch() {
        val a = screen({ it.controllerMode = FireControllerMode.Off }) { putInt("tab", 5); putBoolean("detail", true); putBoolean("licences", true) }
        rule.onNode(androidx.compose.ui.test.hasText("Fraunces") and androidx.compose.ui.test.hasClickAction()).performTouchInput { click() }
        settle()
        assertTrue(a.licenceOpen && a.licenceList[a.licence].name == "Fraunces")
        a.onBackPressedDispatcher.onBackPressed(); settle()
        assertTrue(a.licences && !a.licenceOpen)
        a.onBackPressedDispatcher.onBackPressed(); settle()
        assertTrue(!a.licences && a.detail)
        close()
    }

    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun aboutEmberOpensAndCloses() {
        val a = screen({ it.controllerMode = FireControllerMode.On }) { putInt("tab", 5); putBoolean("detail", true) }
        a.goTo("About Ember")
        for (button in listOf(confirm, back)) {
            a.press(confirm)
            assertTrue(a.about)
            a.press(android.view.KeyEvent.KEYCODE_BUTTON_R1)
            assertEquals("nothing behind it moves", 5, a.tab)
            a.press(button)
            assertTrue(!a.about && "About Ember" in focused())
        }
        a.goTo("Source code")
        a.press(confirm)
        val opened = Shadows.shadowOf(a).nextStartedActivity
        assertEquals(android.content.Intent.ACTION_VIEW, opened.action)
        assertEquals("https://github.com/robsretroroom/ember_keyboard", opened.dataString)
        close()
    }

    /** Every part has its owner and its own full text, and the page and NOTICE.md name the same ones. */
    @Test fun everyLicenceIsWhole() {
        val all = emberLicences(RuntimeEnvironment.getApplication()).associateBy { it.name }
        fun has(name: String, vararg words: String) = words.forEach { assertTrue("$name: $it", it in all.getValue(name).text) }
        has("Ember", "GNU GENERAL PUBLIC LICENSE", "END OF TERMS AND CONDITIONS", "why-not-lgpl.html")
        for (n in listOf("AndroidX and Jetpack Compose", "Kotlin", "kotlinx.coroutines", "JetBrains Annotations", "Guava (ListenableFuture)")) has(n, "1. Definitions.", "END OF TERMS AND CONDITIONS", "limitations under the License.")
        has("Fraunces", "The Fraunces Project Authors", "PREAMBLE", "OTHER DEALINGS IN THE FONT SOFTWARE.")
        has("emoji-data", "Cal Henderson", "Permission is hereby granted", "THE USE OR OTHER DEALINGS IN THE SOFTWARE.")
        has("Unicode data files", "1991-2022 Unicode, Inc.", "Permission is hereby granted", "authorization of the copyright holder.")
        assertTrue("one text never runs into the next", all.values.none { l -> listOf("MIT LICENSE", "UNICODE LICENSE", "APACHE LICENSE, VERSION 2.0").any { it in l.text } })
        val notices = java.io.File("../NOTICE.md").readText().substringAfter("THIRD-PARTY SOFTWARE").substringBefore("APACHE LICENSE, VERSION 2.0")
        assertEquals("a part in NOTICE.md is missing here, or the other way round", notices.lines().count { it.startsWith("- ") } + 2, all.size) // Kotlin and its coroutines share a line there; Ember has none
        for (l in all.values) assertTrue(l.name, l.owner.isNotBlank() && l.licence.isNotBlank())
        // without lines made only of dashes or equals signs, and with every word of the original, in its order
        // (as the kit shows it: it leaves those lines out and joins the others)
        fun shown(l: app.hearth.ember.firelight.FireLicence) = app.hearth.ember.firelight.fireLicenceText(l.text)
        for (l in all.values) assertTrue(l.name, shown(l).lines().none { Regex("\\s*(-{5,}|={5,})\\s*").matches(it) })
        fun wordsOf(text: String) = text.split(Regex("\\s+")).filter { it.isNotEmpty() && !Regex("-{5,}|={5,}").matches(it) }
        val file = java.io.File("../NOTICE.md").readText()
        for ((name, heading) in listOf("Kotlin" to "APACHE LICENSE, VERSION 2.0", "Fraunces" to "SIL OPEN FONT LICENSE, VERSION 1.1", "emoji-data" to "MIT LICENSE", "Unicode data files" to "UNICODE LICENSE"))
            assertEquals(name, wordsOf(noticeText(file, heading)), wordsOf(shown(all.getValue(name))))
        assertEquals("Ember", wordsOf(java.io.File("../LICENSE").readText()), wordsOf(shown(all.getValue("Ember"))))
    }

    /** Ember's own licence names its owner in the kit's words, as every Firelight app, and NOTICE.md names the same one. */
    @Test fun theOwnLicenceNamesTheOwner() {
        val owner = app.hearth.ember.firelight.FireAboutWords.COPYRIGHT
        val own = emberLicences(RuntimeEnvironment.getApplication()).first()
        assertEquals("Ember", own.name)
        assertEquals(owner, own.owner)
        assertEquals(owner.replace("\u00A9", "(C)").replace("\u2019", "'"), java.io.File("../NOTICE.md").readLines()[1])
    }

    @Test fun onlyRuledLinesLeaveALicence() {
        val text = { t: String -> app.hearth.ember.firelight.fireLicenceText(t) }
        assertEquals("a\n\nTitle\n\nb", text("a\n\n\n-----\nTitle\n=======\n\nb"))
        assertEquals("a\n\nb", text("a\n  ----------  \nb"))
        for (kept in listOf("a\n----\nb", "a\n----- b\nc", "a -----\nb")) assertTrue(kept, "-" in text(kept))
    }

    // ---- 0.3.0-rc17: the hints by touch, a window's own hints

    private val hintKeys = listOf("A", "B", "L1", "R1", "Start")
    private fun words() = rule.onAllNodes(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.Text), useUnmergedTree = true).fetchSemanticsNodes()
        .filter { it.layoutInfo.isPlaced } // the kit measures some hints a second time, unseen
    /** The words in the bar at the bottom, 56 high, without the keys. */
    private fun bar(height: Int = 467) = words().filter { it.boundsInRoot.top >= height - 56 }.sortedBy { it.boundsInRoot.left }.flatMap { texts(it) }.filter { it !in hintKeys }

    /** A finger on the hint [label], [y] from the top of the bar. The whole window is touched, as a hand does it. */
    private fun SettingsActivity.tapHint(label: String, y: Float, height: Int = 467) {
        val n = words().last { label in texts(it) && it.boundsInRoot.top >= height - 56 }
        val x = n.boundsInWindow.center.x
        val t = android.os.SystemClock.uptimeMillis()
        for ((what, at) in listOf(android.view.MotionEvent.ACTION_DOWN to t, android.view.MotionEvent.ACTION_UP to t + 40)) {
            val e = android.view.MotionEvent.obtain(t, at, what, x, height - 56f + y, 0)
            dispatchTouchEvent(e); e.recycle()
        }
        settle()
    }

    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun aWindowShowsItsOwnHints() {
        val a = screen({ it.controllerMode = FireControllerMode.On }) { putInt("tab", 5); putBoolean("detail", true) }
        assertEquals(listOf("Page", "Select", "Back", "Close"), bar())
        a.goTo("About Ember")
        a.press(confirm)
        assertEquals(listOf("Close"), bar())
        for (y in listOf(3f, 28f, 53f)) {
            a.about = true; settle()
            a.tapHint("Close", y)
            assertTrue("closed at $y, and nothing behind it moved", !a.about && a.detail && a.tab == 5)
        }
        assertEquals(listOf("Page", "Select", "Back", "Close"), bar())
        a.tapHint("Close", 28f)
        assertTrue("Start Close closes the settings", a.isFinishing)
        close()
    }

    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun theControllerListShowsItsOwnHints() {
        val a = screen({ it.controllerMode = FireControllerMode.On }) { putInt("tab", 4); putBoolean("detail", true); putInt("controllerList", 1) }
        assertEquals(listOf("Select", "Back"), bar())
        a.tapHint("Back", 3f)
        assertTrue("Back changes nothing", a.controllerList < 0 && a.detail && a.prefs.controllerMode == FireControllerMode.On)
        a.openControllerList(); settle()
        a.press(up)
        a.tapHint("Select", 53f)
        assertTrue("Select takes the row with the focus", a.controllerList < 0 && a.prefs.controllerMode == FireControllerMode.Auto)
        close()
    }

    /** Every hint in the settings does by touch what its button does, all over the height of the bar. */
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun everyHintWorksByTouch() {
        val a = screen({ it.controllerMode = FireControllerMode.On }) { putInt("tab", 3); putBoolean("detail", true) }
        a.goTo("Interface sounds")
        val before = a.prefs.menuSounds
        a.tapHint("Select", 3f)
        assertEquals("A Select switches the row with the focus", !before, a.prefs.menuSounds)
        a.tapHint("Select", 53f)
        assertEquals("and again", before, a.prefs.menuSounds)
        a.tapHint("Page", 3f)
        assertEquals("the next page", 4, a.tab)
        a.tapHint("Back", 53f)
        assertTrue("back to the cards", !a.detail)
        close()
    }

    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun openOnTheCardsWorksByTouch() {
        val a = screen({ it.controllerMode = FireControllerMode.On }) { putBoolean("settingsAnyway", true) }
        a.press(android.view.KeyEvent.KEYCODE_DPAD_RIGHT)
        a.tapHint("Open", 3f)
        assertTrue("the card that had the focus is open", a.detail && a.tab == 1)
        close()
    }

    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun theTourAndTryItFromTheSettingsWorkByTouch() {
        var a = screen({ it.controllerMode = FireControllerMode.On }) { putInt("step", SetupStep.TOUR_TYPE.ordinal); putBoolean("fromSettings", true) }
        a.tapHint("Next", 3f)
        assertEquals(SetupStep.TOUR_SHORTCUTS, a.step)
        close()
        a = screen({ it.controllerMode = FireControllerMode.On }) { putInt("step", SetupStep.CONFIRM.ordinal); putBoolean("fromSettings", true) }
        assertEquals("A and B are answers here: no hint", emptyList<String>(), bar())
        a.press(confirm)
        assertEquals(listOf("Select", "Back"), bar())
        a.tapHint("Select", 3f)
        assertEquals("Next has the focus, and the letter is asked for", SetupStep.LETTER, a.step)
        a.press(back)
        assertTrue("back to the question", a.step == SetupStep.CONFIRM && !a.confirmAnswered)
        a.press(confirm)
        a.press(confirm)
        assertEquals(SetupStep.LETTER, a.step)
        for (i in 0..4) { if ("Done" in focused()) break; a.press(down) }
        for (i in 0..2) { if ("Done" in focused()) break; a.press(android.view.KeyEvent.KEYCODE_DPAD_RIGHT) }
        a.press(confirm)
        assertNull("Done leads back to the settings", a.step)
        close()
    }

    /** "Next" at the same place in every step on a wide screen, alone and beside "Back"; no hint anywhere; B stands in "Back". */
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun theSetupsButtonsOnAWideScreen() {
        val places = mutableSetOf<Pair<Int, Int>>()
        for (step in listOf(SetupStep.WELCOME, SetupStep.HEARTH, SetupStep.TURN_ON, SetupStep.LAYOUT, SetupStep.CONFIRM, SetupStep.LETTER, SetupStep.LOOK, SetupStep.TRY, SetupStep.READY)) {
            screen({ it.setupDone = false; it.controllerMode = FireControllerMode.On }) { putInt("step", step.ordinal); if (step != SetupStep.WELCOME) putIntArray("trail", intArrayOf(0)) }
            val said = words().flatMap { texts(it) }
            assertTrue("$step: no hints, $said", said.none { it in listOf("Select", "Press the one you use", "Press the one you use to confirm") })
            val buttons = rule.onAllNodes(androidx.compose.ui.test.hasClickAction()).fetchSemanticsNodes()
            val go = buttons.lastOrNull { n -> texts(n).any { it in forward || it == "I only use touch" } }
            if (step == SetupStep.TURN_ON) assertTrue("nothing to go on with yet: ${go?.let { texts(it) }}", go == null || "Back" in texts(go)) else places += go!!.boundsInRoot.let { Math.round(it.right) to Math.round(it.bottom) }
            val back = buttons.firstOrNull { "Back" in texts(it) }
            if (step == SetupStep.WELCOME) assertNull(back) else assertTrue("$step: Back stands left of Next", back!!.boundsInRoot.right < 790f - back.size.width)
            val key = words().count { "B" in texts(it) && it.boundsInRoot.top > 380 }
            close()
            // not on the first step, and not where B is an answer
            assertEquals("$step: the key in Back", if (step == SetupStep.WELCOME || step == SetupStep.CONFIRM) 0 else 1, key)
        }
        assertEquals("$places", 1, places.size)
    }

    // ---- 0.3.0-rc19: kit 42

    private val r1 = android.view.KeyEvent.KEYCODE_BUTTON_R1
    private val l1 = android.view.KeyEvent.KEYCODE_BUTTON_L1
    private val start = android.view.KeyEvent.KEYCODE_BUTTON_START
    /** Android's own back, as its gesture and its button send it. */
    private val gesture = android.view.KeyEvent.KEYCODE_BACK
    private val on: (Prefs) -> Unit = { it.controllerMode = FireControllerMode.On }
    private fun page(p: Int): Bundle.() -> Unit = { putInt("tab", p); putBoolean("detail", true) }

    /** The settings as the keyboard's Ember icon opens them: without anything of an earlier visit but what Ember remembers itself. */
    private fun visit(): SettingsActivity {
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().setInTouchMode(false)
        Prefs(RuntimeEnvironment.getApplication()).also { it.setupDone = true; on(it) }
        val made = Robolectric.buildActivity(SettingsActivity::class.java).create().start().postCreate(null).resume().visible()
        close = { made.pause().stop().destroy(); isOpen = false; settle() }
        isOpen = true
        return made.get().also { settle(); it.settingsAnyway = true; settle() }
    }

    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun theSettingsOpenOnTheCardOfTheLastPage() {
        fun card(name: String) = assertTrue("$name has the focus: ${focused()}", name in focused())
        var a = visit()
        card("Typing")
        a.press(android.view.KeyEvent.KEYCODE_DPAD_RIGHT)
        a.press(confirm)
        assertEquals(1, a.tab)
        a.press(r1)
        a.press(back)
        assertTrue(!a.detail)
        card("Hearth") // R1 led there
        close()
        a = visit()
        card("Hearth") // also after the settings were closed
        a.press(l1)
        assertTrue("L1 on the cards opens that page", a.detail && a.tab == 2)
        a.press(l1)
        a.press(l1)
        a.press(gesture)
        card("Typing")
        a.press(r1)
        assertTrue("and so does R1", a.detail && a.tab == 0)
        rule.onAllNodes(androidx.compose.ui.test.hasText("Controls"), useUnmergedTree = true)[0].performTouchInput { click() }
        settle()
        assertEquals("a tap on a tab", 4, a.tab)
        a.press(back)
        card("Controls")
        close()
        a = visit()
        card("Controls")
        // a card that only had the focus was not open
        a.press(android.view.KeyEvent.KEYCODE_DPAD_RIGHT)
        card("System")
        close()
        visit()
        card("Controls")
        close()
        // a new start of Ember: nothing was saved
        assertTrue(RuntimeEnvironment.getApplication().getSharedPreferences("ember", 0).all.keys.none { "page" in it.lowercase() || "tab" in it.lowercase() })
    }

    @Test fun everyCardIsSeenWholeWhenTheSettingsOpenOnIt() {
        for (shape in shapes) for (p in 0 until SettingsActivity.PAGES) {
            RuntimeEnvironment.setQualifiers(shape)
            SettingsActivity.lastPage = p
            val a = visit()
            val n = rule.onAllNodes(androidx.compose.ui.test.isFocused(), useUnmergedTree = true).fetchSemanticsNodes().last()
            assertTrue("$shape: ${texts(n)}", settingsCards[p].title in texts(n))
            assertEquals("$shape: ${settingsCards[p].title} is seen whole, ${n.boundsInRoot}", n.size.height.toFloat(), n.boundsInRoot.height, 1f)
            assertTrue(!a.detail)
            close()
        }
    }

    /** One step back each time, by B and by Android's back, and from the cards the settings close at once, without a question. */
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun bAndAndroidsBackDoTheSame() {
        for (key in listOf(back, gesture)) {
            val a = screen(on) { page(5)(this); putBoolean("licences", true) }
            a.press(key)
            assertTrue("$key closes the licences", !a.licences && a.detail)
            a.about = true; settle()
            a.press(key)
            assertTrue("$key closes the window", !a.about && a.detail)
            a.tab = 4; settle()
            a.openControllerList(); settle()
            a.press(key)
            assertTrue("$key closes the list", a.controllerList < 0 && a.detail && a.prefs.controllerMode == FireControllerMode.On)
            a.press(key)
            assertTrue("$key leads to the cards", !a.detail && !a.isFinishing)
            a.press(key)
            assertTrue("$key closes the settings at once", a.isFinishing)
            close()
        }
    }

    private val shapes = listOf("w830dp-h467dp-land-mdpi", "w622dp-h467dp-land-mdpi", "w480dp-h480dp-land-mdpi", "w411dp-h830dp-port-mdpi", "w830dp-h411dp-land-mdpi", "w320dp-h640dp-port-mdpi")

    /** Whatever a row opened: afterwards the focus is on that row, and the row is seen whole. */
    @Test fun theFocusComesBackToTheRowThatWasLeft() {
        val rows = listOf(1 to "Try Ember", 1 to "Show the tour", 4 to "Controller", 4 to "Button layout", 5 to "Show the tour", 5 to "Run the setup again", 5 to "About Ember", 5 to "Licences")
        for (shape in shapes) {
            RuntimeEnvironment.setQualifiers(shape)
            for ((p, row) in rows) {
                val a = screen(on, page(p))
                a.goTo(row)
                a.press(confirm)
                assertTrue("$shape: $row opened something", a.step != null || a.about || a.licences || a.controllerList >= 0)
                a.press(gesture)
                assertTrue("$shape: back on the page of $row", a.step == null && !a.about && !a.licences && a.controllerList < 0 && a.detail && a.tab == p)
                assertTrue("$shape: $row has the focus: ${focused()}", row in focused())
                val n = rule.onAllNodes(androidx.compose.ui.test.isFocused(), useUnmergedTree = true).fetchSemanticsNodes().last()
                assertEquals("$shape: $row is seen whole", n.size.height.toFloat(), n.boundsInRoot.height, 1f)
                // another page starts on its first row, as always
                a.press(r1)
                a.press(l1)
                val first = mapOf(1 to "Try Ember", 4 to "Controller", 5 to "Android keyboard list").getValue(p)
                assertTrue("$shape: a page opens on its first row: ${focused()}", first in focused())
                close()
            }
        }
    }

    /** Start ends the tour on every card, also after going back a card, and the page behind gets nothing of the press. */
    @Test fun startOnlyEndsTheTour() {
        val tour = listOf(SetupStep.TOUR_TYPE, SetupStep.TOUR_SHORTCUTS, SetupStep.TOUR_EDIT)
        for (shape in shapes) {
            RuntimeEnvironment.setQualifiers(shape)
            // the first, the second, the third card; then the first and the second after going back
            for ((next, backs) in listOf(0 to 0, 1 to 0, 2 to 0, 1 to 1, 2 to 1, 2 to 2)) {
                val a = screen(on, page(5))
                a.goTo("Show the tour")
                a.press(confirm)
                repeat(next) { a.press(confirm) }
                repeat(backs) { a.press(back) }
                assertEquals("$shape", tour[next - backs], a.step)
                a.press(start)
                assertTrue("$shape: the tour is over and nothing else happened", a.step == null && a.detail && a.tab == 5 && !a.isFinishing)
                assertTrue("$shape: ${focused()}", "Show the tour" in focused())
                close()
            }
        }
        // in the setup it leads to the last step, as "Skip tour" does
        val a = screen({ on(it); it.setupDone = false }) { putInt("step", SetupStep.TOUR_SHORTCUTS.ordinal); putIntArray("trail", intArrayOf(0)) }
        a.press(start)
        assertTrue(a.step == SetupStep.READY && !a.isFinishing)
        close()
    }

    /** "Skip tour" once on every card: with a controller the hint in the bar, by touch the button on the card. Never both. */
    @Test fun skipTourIsThereOnceOnEveryCard() {
        for (shape in shapes) for (scale in listOf(1f, 1.3f)) for (mode in listOf(FireControllerMode.On, FireControllerMode.Off)) for (step in listOf(SetupStep.TOUR_TYPE, SetupStep.TOUR_SHORTCUTS, SetupStep.TOUR_EDIT)) {
            RuntimeEnvironment.setQualifiers(shape)
            RuntimeEnvironment.setFontScale(scale)
            val a = screen({ it.controllerMode = mode; it.setupDone = false }) { putInt("step", step.ordinal); putIntArray("trail", intArrayOf(0)) }
            val what = "$shape $scale $mode $step"
            val skip = words().filter { "Skip tour" in texts(it) }
            assertEquals(what, 1, skip.size)
            val high = a.resources.displayMetrics.heightPixels
            val inBar = skip.single().boundsInRoot.top >= high - 56
            assertEquals("$what: a hint where the hints show, else a button", a.hintsShown, inBar)
            assertEquals("$what: its key stands beside it", a.hintsShown, words().any { "Start" in texts(it) && Math.abs(it.boundsInRoot.center.y - skip.single().boundsInRoot.center.y) < 12f }) // the list of the second card has a "Start" of its own
            assertTrue("$what: whole", skip.single().boundsInRoot.let { it.left >= 0 && it.right <= a.resources.displayMetrics.widthPixels })
            assertTrue("$what: the main button has the focus: ${focused()}", !a.hintsShown || focused().any { it == "Next" || it == "Try it" })
            close()
        }
    }

    // ---- 0.3.0-rc21: the tour's cards on every shape

    /** [check] on a card of the tour in every shape, with and without a controller, with the usual and with large letters. All that is wrong comes at once. */
    private fun everyTourCard(steps: List<SetupStep>, check: (SettingsActivity, SetupStep, (String) -> Unit) -> Unit) {
        val wrong = mutableListOf<String>()
        for (shape in shapes + "w360dp-h780dp-port-mdpi" + "w480dp-h320dp-land-mdpi") for (scale in listOf(1f, 1.3f)) for (mode in listOf(FireControllerMode.On, FireControllerMode.Off)) for (step in steps) {
            RuntimeEnvironment.setQualifiers(shape)
            RuntimeEnvironment.setFontScale(scale)
            val a = screen({ it.controllerMode = mode; it.setupDone = false }) { putInt("step", step.ordinal); putIntArray("trail", intArrayOf(0)) }
            check(a, step) { wrong += "$shape $scale $mode $step: $it" }
            for (n in words()) if (cutOrBroken(n)) wrong += "$shape $scale $mode $step: a word is cut or broken in ${texts(n)}"
            close()
        }
        assertTrue(wrong.joinToString("\n", "\n"), wrong.isEmpty())
    }
    /** Whether a text is cut off (its last lines, or with dots), or a word goes on in the next line. */
    private fun cutOrBroken(n: androidx.compose.ui.semantics.SemanticsNode): Boolean {
        val found = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        n.config.getOrNull(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult)?.action?.invoke(found)
        return found.any { r -> r.multiParagraph.didExceedMaxLines || (0 until r.lineCount).any { r.getLineRight(it) - r.getLineLeft(it) > r.size.width + 1f } || (1 until r.lineCount).any { !r.layoutInput.text[r.getLineStart(it) - 1].isWhitespace() } }
    }
    private fun whole(n: androidx.compose.ui.semantics.SemanticsNode) = Math.abs(n.boundsInRoot.width - n.size.width) < 1f && Math.abs(n.boundsInRoot.height - n.size.height) < 1f

    /** Every button and every word of the first two cards shows at once: a controller has nothing to scroll them with. And a list keeps 18 or 24 to its frame. */
    @Test fun theTourShowsEveryButtonWithoutScrolling() = everyTourCard(listOf(SetupStep.TOUR_TYPE, SetupStep.TOUR_SHORTCUTS)) { a, step, wrong ->
        val all = words()
        val width = a.resources.displayMetrics.widthPixels
        val bottom = a.resources.displayMetrics.heightPixels - if (a.hintsShown) 56 else 0
        for (n in all) if (!whole(n)) wrong("${texts(n)} is cut off: ${n.boundsInRoot} of ${n.size}")
        val names = if (step == SetupStep.TOUR_TYPE) listOf("Move", "Type the key", "Close keyboard") else listOf("Capital letter", "Symbols", "Cursor left, right", "Delete, space", "Edit tools", "Enter")
        // the second card: the real letters with every button that has room on its key
        if (step == SetupStep.TOUR_SHORTCUTS && all.none { "More buttons, less moving" in texts(it) }) {
            if (all.none { "Buttons on the keys" in texts(it) }) wrong("the title is missing")
            // every button but "Select", which the next card is about: as soon as another one has no room, the list stands there
            val there = badges().map { it.first }
            if (there.toSet() - "Select" != setOf("L1", "R1", "L2", "R2", "X", "Y", "Start")) wrong("only $there")
            println("TOUR2 ${width}x${a.resources.displayMetrics.heightPixels} ${a.resources.configuration.fontScale} ${a.hintsShown}: the keyboard, Select ${"Select" in there}, ${all.flatMap { texts(it) }.filter { "instead" in it }}")
            return@everyTourCard
        }
        if (step == SetupStep.TOUR_SHORTCUTS) println("TOUR2 ${width}x${a.resources.displayMetrics.heightPixels} ${a.resources.configuration.fontScale} ${a.hintsShown}: the list")
        val list = all.filter { n -> texts(n).any { it in names } }
        val labels = rule.onAllNodes(androidx.compose.ui.test.hasTestTag("tour labels"), useUnmergedTree = true).fetchSemanticsNodes().singleOrNull()
        if (labels != null) {
            // a label ends 24 before the frame
            val frame = labels.boundsInRoot
            fun below(n: androidx.compose.ui.semantics.SemanticsNode): List<androidx.compose.ui.semantics.SemanticsNode> = n.children.flatMap { listOf(it) + below(it) }
            for (n in below(labels)) if (texts(n).isNotEmpty() && (n.boundsInRoot.left < frame.left + 23.5f || n.boundsInRoot.right > frame.right - 23.5f)) wrong("${texts(n)} is too near the frame: ${n.boundsInRoot} in $frame")
            // the labels around the handheld
            for (name in names) if (all.none { name in texts(it) }) wrong("$name is missing")
        } else {
            for (name in names) if (all.none { name in texts(it) }) wrong("$name is missing")
            val edge = if (width >= 600) 28 + 24 else (if (a.hintsShown) 20 else 12) + 18
            for (n in list) if (n.boundsInRoot.right > width - edge + 1f) wrong("${texts(n)} is too near the frame: ${n.boundsInRoot} of $width")
            for (n in list) if (n.boundsInRoot.bottom > bottom - 24 + 1f) wrong("${texts(n)} is too low: ${n.boundsInRoot} of $bottom")
        }
    }

    /** The hint of A says what the button on the card says: "Next", and "Try it" on the last card. */
    @Test fun theHintOfAConfirmsWhatTheTourCardSays() = everyTourCard(listOf(SetupStep.TOUR_TYPE, SetupStep.TOUR_SHORTCUTS, SetupStep.TOUR_EDIT)) { a, step, wrong ->
        val label = if (step == SetupStep.TOUR_EDIT) "Try it" else "Next"
        val high = a.resources.displayMetrics.heightPixels
        val said = words().filter { n -> texts(n).any { it == "Next" || it == "Try it" } }
        if (said.any { label !in texts(it) } || said.size != (if (a.hintsShown) 2 else 1)) wrong("${said.map { texts(it) }}")
        if (a.hintsShown && said.count { it.boundsInRoot.top >= high - 56 } != 1) wrong("the bar doesn't say $label")
    }

    /** The lit keyboard of the last card is as wide as the card, 12 clear of it and of the bottom, and nothing of it is cut off. */
    @Test fun theKeyboardsOfTheTourAreClearOfTheScreensEdge() = everyTourCard(listOf(SetupStep.TOUR_SHORTCUTS, SetupStep.TOUR_EDIT)) { a, step, wrong ->
        if (words().any { "More buttons, less moving" in texts(it) }) return@everyTourCard // the list
        fun at(tag: String) = rule.onAllNodes(androidx.compose.ui.test.hasTestTag(tag), useUnmergedTree = true).fetchSemanticsNodes().single().boundsInRoot
        val tools = at(if (step == SetupStep.TOUR_EDIT) "edit tools" else "letters")
        val card = at("tour card")
        val width = a.resources.displayMetrics.widthPixels
        val bottom = a.resources.displayMetrics.heightPixels - if (a.hintsShown) 56 else 0
        val side = if (width >= 600) 28f else if (a.hintsShown) 20f else 12f
        if (Math.abs(tools.left - side) > 1f || Math.abs(width - tools.right - side) > 1f) wrong("at the sides: $tools of $width")
        if (Math.abs(bottom - tools.bottom - 12f) > 1f) wrong("at the bottom: $tools of $bottom")
        if (tools.top < card.bottom + 11f) wrong("the card $card is on the keys $tools")
        // a word that made room for its button may lose the empty end of its line at the key's edge, never a letter
        fun seen(n: androidx.compose.ui.semantics.SemanticsNode) = Math.abs(n.boundsInRoot.width - n.size.width) < 1f && n.size.height - n.boundsInRoot.height < 1f + n.size.height * 0.15f
        for (n in words()) if (!seen(n) && "Meet me " !in texts(n) && "at eight" !in texts(n)) wrong("${texts(n)} is cut off: ${n.boundsInRoot} of ${n.size}")
        for (name in if (step == SetupStep.TOUR_EDIT) listOf("Copy", "Cut", "Paste", "Select all", "Undo", "Redo", "ABC") else listOf("1", "q", "a", "z", "?123")) if (words().none { name in texts(it) }) wrong("$name is missing")
    }

    /** Rows of cards 12 apart, two cards beside each other 24, in every shape. */
    @Test fun theCardsOfTheSetupStandTheSameEverywhere() {
        val cards = mapOf(
            SetupStep.TURN_ON to listOf("Turn on Ember", "Make it your keyboard", "Use root instead"),
            SetupStep.LAYOUT to LetterLayout.entries.map { it.title }, SetupStep.LETTER to listOf("The letter on it is A", "The letter on it is B"),
        )
        for (shape in shapes) for (scale in listOf(1f, 1.3f)) for ((step, names) in cards) {
            RuntimeEnvironment.setQualifiers(shape)
            RuntimeEnvironment.setFontScale(scale)
            screen({ on(it); it.setupDone = false }) { putInt("step", step.ordinal); putIntArray("trail", intArrayOf(0)) }
            val at = names.map { name -> rule.onAllNodes(androidx.compose.ui.test.hasClickAction()).fetchSemanticsNodes().first { name in texts(it) } }
                .map { n -> androidx.compose.ui.geometry.Rect(n.positionInRoot, androidx.compose.ui.geometry.Size(n.size.width.toFloat(), n.size.height.toFloat())) }
            for ((one, two) in at.zipWithNext()) {
                if (Math.abs(one.top - two.top) < 1f) assertEquals("$shape $scale $step beside", 24f, two.left - one.right, 1f)
                else assertEquals("$shape $scale $step below", 12f, two.top - at.filter { it.top <= one.top + 1f }.maxOf { it.bottom }, 1f)
            }
            close()
        }
    }

    /** A finger on L1 does what L1 does, and on R1 what R1 does. */
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun eachKeyOfAHintHasItsOwnTap() {
        val a = screen(on, page(3))
        for (y in listOf(3f, 28f, 53f)) {
            a.tapHint("L1", y); assertEquals("L1 at $y", 2, a.tab)
            a.tapHint("R1", y); assertEquals("R1 at $y", 3, a.tab)
            a.tapHint("Page", y); assertEquals("the word at $y", 4, a.tab)
            a.tapHint("L1", y); assertEquals(3, a.tab)
        }
        a.press(back)
        a.tapHint("R1", 3f)
        assertTrue("on the cards both open the last page", a.detail && a.tab == 3)
        a.press(back)
        a.tapHint("L1", 28f)
        assertTrue(a.detail && a.tab == 3)
        a.tab = 5; a.openLicences(); settle()
        a.tapHint("R1", 3f)
        val far = a.licenceText.value
        assertTrue("R1 scrolls down", far > 0)
        a.tapHint("L1", 28f)
        assertEquals("L1 scrolls up", 0, a.licenceText.value)
        a.tapHint("Scroll", 53f)
        assertEquals("the word does what R1 does", far, a.licenceText.value)
        close()
    }

    @Config(qualifiers = "w480dp-h320dp-land-mdpi")
    @Test fun openInTheLicencesWorksByTouch() {
        val a = screen(on) { page(5)(this); putBoolean("licences", true); putInt("licence", 6) }
        a.tapHint("Open", 3f, 320)
        assertTrue(a.licenceOpen && a.licence == 6)
        a.tapHint("R1", 3f, 320)
        assertTrue(a.licenceText.value > 0)
        a.tapHint("L1", 3f, 320)
        assertEquals(0, a.licenceText.value)
        a.tapHint("Back", 3f, 320)
        assertTrue(a.licences && !a.licenceOpen)
        close()
    }

    /** A window opened by a finger, with the focus on another row: the hint "A" presses only what is in the window. */
    @Test fun theHintAStaysInTheWindow() {
        for (shape in shapes) {
            RuntimeEnvironment.setQualifiers(shape)
            val high = Regex("h(\\d+)dp").find(shape)!!.groupValues[1].toInt()
            val a = screen(on, page(4))
            a.goTo("Controller"); a.press(down); a.press(up) // the row is in view, and had the focus
            a.press(down)
            assertTrue("$shape: ${focused()}", "Button layout" in focused())
            a.touchRow("Controller")
            assertTrue("$shape: the list is open", a.controllerList >= 0)
            a.tapHint("Select", 28f, high)
            assertTrue("$shape: the list closed, and the row behind it did nothing", a.controllerList < 0 && a.step == null && a.detail)
            assertTrue("$shape: the row that opened it has the focus: ${focused()}", "Controller" in focused())
            a.tab = 5; settle()
            a.goTo("Source code")
            a.touchRow("About Ember")
            assertTrue("$shape: the window is open", a.about)
            a.tapHint("Close", 28f, high)
            assertTrue("$shape: closed", !a.about && a.detail && a.tab == 5)
            assertNull("$shape: Source code was not pressed", Shadows.shadowOf(a).nextStartedActivity)
            assertTrue("$shape: ${focused()}", "About Ember" in focused())
            close()
        }
    }

    /** A finger on a row of the settings. */
    private fun SettingsActivity.touchRow(name: String) {
        val n = words().last { name in texts(it) && it.boundsInWindow.height > 0 }
        val t = android.os.SystemClock.uptimeMillis()
        for ((what, at) in listOf(android.view.MotionEvent.ACTION_DOWN to t, android.view.MotionEvent.ACTION_UP to t + 40)) {
            val e = android.view.MotionEvent.obtain(t, at, what, n.boundsInWindow.center.x, n.boundsInWindow.center.y, 0)
            dispatchTouchEvent(e); e.recycle()
        }
        settle()
    }

    /** By a finger nothing has the focus while the hints show; the first button after a window brings it back to the row that was left. */
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun afterAFingerTheFocusComesBackWithTheFirstButton() {
        val a = screen(on, page(5))
        // Android tells the window so with the first touch, and again with the first button
        val touch = { on: Boolean ->
            androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().setInTouchMode(on)
            android.view.ViewTreeObserver::class.java.getDeclaredMethod("dispatchOnTouchModeChanged", Boolean::class.javaPrimitiveType).apply { isAccessible = true }
                .invoke(a.window.decorView.viewTreeObserver, on)
            settle()
        }
        a.goTo("Source code")
        touch(true)
        a.touchRow("About Ember")
        assertTrue(a.about)
        a.tapHint("Close", 28f)
        assertTrue("no row can have it yet: ${focused()}", "About Ember" !in focused() && "Source code" !in focused())
        touch(false)
        assertTrue("${focused()}", "About Ember" in focused())
        close()
    }

    // ---- 0.3.0-rc22: kit 43

    /** Ember's own windows: no button in them, on a tour's card or in a tip has the glass look. Glass is for pages and the setup. */
    @Test fun noButtonOfAWindowOrACardIsGlass() {
        // the source: every button inside a window says its style, and it is the accent or the quiet one
        var windows = 0
        for (f in sources()) {
            val text = f.readText()
            for (m in Regex("""(FireDialogCard|FireAboutDialog|FireTourCard|EmberTourStrip|FireSliderDialog|FireTipCard)\(""").findAll(text)) {
                val line = text.substring(text.lastIndexOf('\n', m.range.first) + 1, m.range.first)
                if ("fun " in line || "*" in line || "import" in line) continue
                windows++
                // to the end of the function that draws it
                val body = text.substring(m.range.first, text.indexOf("\n}\n", m.range.first).let { if (it < 0) text.length else it })
                assertTrue("${f.name}: ${m.value} asks for glass", "FireButtonStyle.Glass" !in body && "FireButtonStyle.Solid" !in body)
                for (b in Regex("""FireButton\(.*""").findAll(body)) assertTrue("${f.name}: a button without its style: ${b.value}", "FireButtonStyle.Quiet" in b.value || "FireButtonStyle.Accent" in b.value || "FireButtonStyle.Primary" in b.value)
                for (b in Regex("""Pill\(.*""").findAll(body)) assertTrue("${f.name}: a button without its style: ${b.value}", "primary = true" in b.value || "quiet = " in b.value)
            }
        }
        assertEquals("the windows and the cards of the tour: the list of Controller, About Ember, and two cards drawn in two shapes", 6, windows)
        val setup = java.io.File(main, "app/hearth/ember/Setup.kt").readText()
        val tour = setup.substring(setup.indexOf("private fun TourButtons(")).substringBefore("\n}\n")
        for (b in Regex("""(Pill|BackButton)\(.*""").findAll(tour)) assertTrue("a button on the tour's card without its style: ${b.value}", "primary = true" in b.value || "quiet = true" in b.value)
    }

    /** A finger anywhere in the window, in its pixels. */
    private fun SettingsActivity.tapAt(x: Float, y: Float) {
        val t = android.os.SystemClock.uptimeMillis()
        for ((what, at) in listOf(android.view.MotionEvent.ACTION_DOWN to t, android.view.MotionEvent.ACTION_UP to t + 40)) {
            val e = android.view.MotionEvent.obtain(t, at, what, x, y, 0)
            dispatchTouchEvent(e); e.recycle()
        }
        settle()
    }

    /** During the tour only its own buttons and hints do something: a tap beside the card, and one on what is lit, does nothing. */
    @Test fun theTourTakesEveryFinger() {
        for (shape in shapes) for (mode in listOf(FireControllerMode.On, FireControllerMode.Off)) for (step in listOf(SetupStep.TOUR_TYPE, SetupStep.TOUR_SHORTCUTS, SetupStep.TOUR_EDIT)) {
            RuntimeEnvironment.setQualifiers(shape)
            val what = "$shape $mode $step"
            val state: Bundle.() -> Unit = { putInt("step", step.ordinal); putIntArray("trail", intArrayOf(0)) }
            var a = screen({ it.controllerMode = mode; it.setupDone = false }, state)
            val wide = a.resources.displayMetrics.widthPixels.toFloat()
            val high = a.resources.displayMetrics.heightPixels.toFloat()
            val before = words().flatMap { texts(it) }
            val limit = if (a.hintsShown) high - 60 else high - 4
            fun button(name: String) = words().first { name in texts(it) && (!a.hintsShown || it.boundsInRoot.top < high - 56) }.boundsInWindow.center
            val main = if (step == SetupStep.TOUR_EDIT) "Try it" else "Next"
            // in the corners, and all over what is lit, below the card
            val card = button(main).y + 60
            for (at in listOf(4f to 4f, wide - 4 to 4f, 4f to limit, wide - 4 to limit) + listOf(0.2f, 0.5f, 0.8f).flatMap { x -> listOf(0.3f, 0.7f).map { y -> wide * x to card + (limit - card) * y } }) {
                a.tapAt(at.first, at.second)
                assertTrue("$what: a tap at $at does nothing", a.step == step && before == words().flatMap { texts(it) })
            }
            button(main).let { a.tapAt(it.x, it.y) }
            assertEquals("$what: $main works by finger", SetupStep.entries[step.ordinal + 1], a.step)
            close()
            a = screen({ it.controllerMode = mode; it.setupDone = false }, state)
            if (a.hintsShown) a.tapHint("Skip tour", 28f, high.toInt()) else button("Skip tour").let { a.tapAt(it.x, it.y) }
            assertEquals("$what: Skip tour works by finger", SetupStep.READY, a.step)
            close()
            a = screen({ it.controllerMode = mode; it.setupDone = false }, state)
            // the narrowest phone has no room for the hint of B, as the kit's bar decides
            if (words().none { "Back" in texts(it) }) { assertTrue(what, shape.startsWith("w320")); close(); continue }
            if (a.hintsShown) a.tapHint("Back", 28f, high.toInt()) else button("Back").let { a.tapAt(it.x, it.y) }
            assertEquals("$what: Back works by finger", SetupStep.WELCOME, a.step)
            close()
        }
    }

    /** The second page of symbols: what the order names and what the boards show, there and back with the same key, and the first page stays as it was. */
    @Test fun theSecondPageOfSymbols() {
        fun of(l: Layer) = Kb().apply { layer = l }.rows()
        val first = of(Layer.SYMBOLS)
        val second = of(Layer.MORE)
        val said = second.flatten().map { it.label }
        for (c in "\u20AC\u00A3\u00A5\u00A2\u00B0\u00A9\u00AE\u2122\u00A7\u00B6\u2022\u2026\u2013\u2014\u00AB\u00BB\u00D7\u00F7\u00B1\u2260") assertTrue("$c is there", c.toString() in said)
        val all = said + first.flatten().map { it.label }
        for (k in (app.hearth.ember.firelight.ember.EmberSymbols + app.hearth.ember.firelight.ember.EmberNumbers).flatten()) if (k.label.length == 1 && k.label !in "\u232B\u270E\u2039\u203A") assertTrue("${k.label} of the boards is there", k.label in all)
        assertEquals("no sign twice", said.filter { it.length == 1 && it !in "0123456789,." }.size, (said.filter { it.length == 1 && it !in "0123456789,." } - first.flatten().map { it.label }.toSet()).toSet().size)
        assertEquals("as many rows", first.size, second.size)
        for (i in first.indices) assertEquals("row $i is as wide", if (i == 2) 10.0 else first[i].sumOf { it.w.toDouble() }, second[i].sumOf { it.w.toDouble() }, 0.01)
        // with the controller: a focus stop like every key; by finger the same key is tapped
        val kb = Kb().apply { layer = Layer.SYMBOLS }
        kb.row = 4; kb.col = kb.rows()[4].indexOfFirst { it.label == "," }
        assertTrue(kb.move(1, 0))
        assertEquals("right of the comma", Act.MoreSymbols, kb.focused()?.act)
        kb.turnPage(Layer.MORE)
        assertEquals("the same key leads back", Act.Symbols, kb.focused()?.act)
        kb.turnPage(Layer.SYMBOLS)
        assertEquals("and there again", Act.MoreSymbols, kb.focused()?.act)
        assertTrue(second[4].any { it.act == Act.Letters })
    }

    /** The bar of the keyboard: the layer's name, and only hints whose button does something there. */
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun theKeyboardsBarSaysWhatIsThere() {
        val kb = keys(Kb().apply { row = 1; col = 3 })
        val want = mapOf(
            // since rc23 the other buttons stand on their keys
            Layer.LETTERS to listOf("LETTERS", "Type", "Close"),
            Layer.SYMBOLS to listOf("SYMBOLS", "Type", "Close"),
            Layer.MORE to listOf("MORE SYMBOLS", "Type", "Close"),
            Layer.NUMBERS to listOf("NUMBERS", "Type", "Space", "Close", "\u2039", "\u203A", "Edit tools"),
            Layer.EDIT to listOf("EDIT TOOLS", "Press", "Letters", "?123"),
        )
        for ((layer, bar) in want) {
            kb.layer = layer; rule.waitForIdle()
            val now = words().filter { it.boundsInRoot.top > 467 - 40 }.sortedBy { it.boundsInRoot.left }.flatMap { texts(it) }.filter { it !in listOf("A", "B", "X", "Y", "L1", "R1", "L2", "R2", "L3", "R3", "Select", "Start") }
            assertEquals("$layer", bar, now)
        }
        // key and word are read as one
        kb.layer = Layer.LETTERS; rule.waitForIdle()
        assertEquals(1, rule.onAllNodes(androidx.compose.ui.test.hasText("A") and androidx.compose.ui.test.hasText("Type")).fetchSemanticsNodes().size)
    }

    /** No word on a key is cut, on a phone with large letters and everywhere else. */
    @Config(qualifiers = "w1280dp-h720dp-land-mdpi")
    @Test fun noWordOnAKeyIsCut() {
        val kb = Kb()
        val size = androidx.compose.runtime.mutableStateOf(360 to 1f)
        rule.setContent {
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(1f, size.value.second)) {
                Box(Modifier.width(size.value.first.dp)) { KeyboardView(kb, onKey = { _, _ -> }, onHint = {}) }
            }
        }
        val bad = mutableListOf<String>()
        for (shape in listOf(320, 360, 411, 480, 622, 830)) for (scale in listOf(1f, 1.3f)) for (touch in listOf(true, false)) {
            size.value = shape to scale
            kb.narrow = shape < 600
            kb.touch = touch && kb.narrow
            for (layer in listOf(Layer.LETTERS, Layer.SYMBOLS, Layer.MORE, Layer.NUMBERS, Layer.EDIT)) for (clips in if (layer == Layer.EDIT) listOf(null, listOf("a long entry of the clipboard that has no room  \u00B7  12 min")) else listOf(null)) {
                kb.layer = layer; kb.clips = clips; kb.row = -1
                rule.waitForIdle()
                for (n in words()) if (cutOrBroken(n) && texts(n).none { it.startsWith("a long entry") }) bad += "$shape $scale $touch $layer: ${texts(n)}"
                if (clips != null && !kb.narrow && words().none { n -> texts(n).any { it.endsWith("12 min") } }) bad += "$shape $scale: the time of an entry is gone"
            }
        }
        assertTrue(bad.joinToString("\n", "\n"), bad.isEmpty())
    }

    /** On the cards of the settings no line is cut, in any shape and with large letters. */
    @Test fun noLineOfACardIsCut() {
        val bad = mutableListOf<String>()
        for (shape in shapes + "w360dp-h780dp-port-mdpi" + "w390dp-h844dp-port-mdpi") for (scale in listOf(1f, 1.3f)) {
            RuntimeEnvironment.setQualifiers(shape)
            RuntimeEnvironment.setFontScale(scale)
            screen { }
            val all = words()
            for (c in settingsCards) {
                if (all.any { c.title in texts(it) && cutOrBroken(it) }) bad += "$shape $scale: ${c.title}"
                val n = all.firstOrNull { t -> texts(t).any { it == c.sub || it in shorterLines.getValue(c.title) } }
                if (n == null || cutOrBroken(n)) bad += "$shape $scale: ${n?.let { texts(it) }} of ${c.title}"
            }
            close()
        }
        assertTrue(bad.joinToString("\n", "\n"), bad.isEmpty())
    }

    /** Beside "About this setting" a row's second text is one line; "Private by design" is there to be read and is not one of them. */
    @Config(qualifiers = "w800dp-h467dp-land-mdpi")
    @Test fun secondTextsAreOneLineBesideThePanel() {
        val bad = sortedSetOf<String>()
        for (follow in listOf(false, true)) for (page in settingsCards.indices) {
            val a = screen({ it.matchHearth = follow; it.hearthLayout = follow }, page(page))
            // beside a theme's row the panel is its preview
            val panel = rule.onAllNodes(androidx.compose.ui.test.hasText("ABOUT THIS SETTING") or androidx.compose.ui.test.hasText("PREVIEW ", substring = true), useUnmergedTree = true).fetchSemanticsNodes().single().boundsInRoot.left
            for (i in 0..25) {
                for (n in words()) {
                    val l = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
                    n.config.getOrNull(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult)?.action?.invoke(l)
                    val t = l.singleOrNull() ?: continue
                    if (n.boundsInRoot.left < panel - 30 && t.lineCount > 1 && !t.layoutInput.text.text.startsWith("No internet access")) bad += t.layoutInput.text.text
                }
                a.press(down)
            }
            close()
        }
        Prefs(RuntimeEnvironment.getApplication()).also { it.matchHearth = false; it.hearthLayout = false }
        assertEquals("", bad.joinToString("\n"))
    }

    /** While the confirm button is learned nothing has the focus; Start cancels the question from the settings, and does nothing in the setup and in Try it. */
    @Test fun nothingHasTheFocusWhileTheButtonIsLearned() {
        for (shape in shapes) for (settings in listOf(true, false)) {
            RuntimeEnvironment.setQualifiers(shape)
            val a = screen({ on(it); it.setupDone = settings }) { putInt("step", SetupStep.CONFIRM.ordinal); putBoolean("fromSettings", settings); if (!settings) putIntArray("trail", intArrayOf(0)) }
            fun none(at: String) = assertTrue("$shape $settings $at: ${focused()}", focused().none { it in listOf("Cancel", "I only use touch", "Back", "Next") })
            none("at first")
            for (key in listOf(down, android.view.KeyEvent.KEYCODE_DPAD_RIGHT, up)) { a.press(key); none("after $key") }
            a.press(start)
            if (settings) assertNull("$shape: Start cancels", a.step) else assertEquals("$shape: Start does nothing in the setup", SetupStep.CONFIRM, a.step)
            close()
        }
        val a = screen(on) { putInt("step", SetupStep.TRY.ordinal); putBoolean("fromSettings", true) }
        a.press(start)
        assertEquals("Start does nothing in Try it", SetupStep.TRY, a.step)
        assertTrue("Back alone", words().flatMap { texts(it) }.none { it in listOf("Skip", "Done", "Next") })
        close()
    }

    /** The first step with Hearth: the title and the large buttons are in view whole, whatever the box has to scroll. */
    @Test fun hearthsRowsNeverPushTheTitleAway() {
        for (shape in shapes + "w480dp-h320dp-land-mdpi" + "w640dp-h360dp-land-mdpi") for (scale in listOf(1f, 1.3f)) {
            RuntimeEnvironment.setQualifiers(shape)
            RuntimeEnvironment.setFontScale(scale)
            val a = screen({ on(it); it.setupDone = false }) { putInt("step", SetupStep.HEARTH.ordinal); putIntArray("trail", intArrayOf(0)) }
            val high = a.resources.displayMetrics.heightPixels
            for (name in listOf("Hearth is on this device", "Next", "Back")) {
                val n = words().first { name in texts(it) }
                assertTrue("$shape $scale: $name is whole: ${n.boundsInRoot} of ${n.size}", whole(n) && n.boundsInRoot.top >= 0 && n.boundsInRoot.bottom <= high)
            }
            assertTrue("$shape $scale", words().any { "Match Hearth" in texts(it) })
            close()
        }
    }

    /** Ember's own message, never Android's: 12 above the bar that is there, whole, gone after three seconds. */
    @Test fun aMessageStandsAboveTheBar() {
        assertTrue("no message of Android's own", sources().none { "Toast" in it.readText() })
        for (shape in shapes) for (scale in listOf(1f, 1.3f)) for (mode in listOf(FireControllerMode.On, FireControllerMode.Off)) for ((step, text) in listOf(null to "No app opens web pages. Install a browser.", SetupStep.TURN_ON to "No root access. Use Android\u2019s list instead.")) {
            RuntimeEnvironment.setQualifiers(shape)
            RuntimeEnvironment.setFontScale(scale)
            val a = screen({ it.controllerMode = mode; it.setupDone = step == null }) { if (step == null) page(5)(this) else { putInt("step", step.ordinal); putIntArray("trail", intArrayOf(0)) } }
            val what = "$shape $scale $mode $step"
            a.message = SettingsActivity.Message(text, false)
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(300)); rule.waitForIdle()
            val n = words().single { text in texts(it) }
            assertTrue("$what: whole", whole(n) && !cutOrBroken(n))
            val box = rule.onAllNodes(androidx.compose.ui.test.hasTestTag("message"), useUnmergedTree = true).fetchSemanticsNodes().single()
            val high = a.resources.displayMetrics.heightPixels
            val bar = if (step != null) 72f else if (a.hintsShown) 56f else 0f
            assertEquals("$what: 12 above the bar", high - bar - 12, box.boundsInRoot.bottom, 1f)
            assertTrue("$what: at the sides", n.boundsInRoot.left >= 16 && n.boundsInRoot.right <= a.resources.displayMetrics.widthPixels - 16)
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(4)); rule.waitForIdle()
            assertNull("$what: gone", a.message)
            close()
        }
    }

    /** Nothing in the keyboard is glass, and nothing of the look from before Firelight is left. */
    @Test fun theKeyboardIsSolid() {
        for (name in listOf("KeyboardUi.kt", "firelight/ember/EmberFire.kt")) assertTrue(name, "fireGlass" !in java.io.File(main, "app/hearth/ember/$name").readText())
        assertTrue(sources().none { Regex("""fun KeyCap\(""").containsMatchIn(it.readText()) })
    }

    // ---- 0.3.0-rc23: the pages of the symbols, and every word of the settings

    /** All sizes a keyboard has: [check] with its width, key size, letters and buttons. */
    private fun everyKeyboard(kb: Kb, check: (String, Int) -> Unit) {
        val size = androidx.compose.runtime.mutableStateOf(830 to 1f)
        rule.setContent {
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(1f, size.value.second)) {
                Box(Modifier.width(size.value.first.dp).testTag("keyboard")) { KeyboardView(kb, onKey = { _, _ -> }, onHint = { }) }
            }
        }
        for (shape in listOf(320, 360, 411, 480, 622, 830, 1280)) for (scale in listOf(1f, 1.3f)) for (keys in 0..2) for (swapped in listOf(false, true)) {
            size.value = shape to scale
            kb.narrow = shape < 640; kb.keySize = keys
            kb.look = Look(palette(ThemeMode.DARK, 0), confirmRight = swapped, lettersSwapped = false)
            check("$shape wide, letters $scale, keys $keys, swapped $swapped", shape)
        }
    }
    private val entries = listOf("one  \u00B7  1 min", "two  \u00B7  2 min", "three  \u00B7  3 min")
    /** Each layer with the focus on an ordinary key, and the edit tools with the clipboard, also on an entry of it. */
    private fun Kb.everyLayer(check: (String) -> Unit) {
        for ((l, c, on) in Layer.entries.map { Triple(it, null, false) } + Triple(Layer.EDIT, entries, false) + Triple(Layer.EDIT, entries, true)) {
            layer = l; clips = c; row = 2; col = 2; clampFocus()
            if (on) { row = if (clipRows > 0) 0 else 1; col = rows()[row].indexOfFirst { it.act is Act.Clip } }
            rule.waitForIdle()
            check("$l, clipboard $c, on an entry $on")
        }
    }
    private fun badges() = rule.onAllNodes(androidx.compose.ui.test.SemanticsMatcher("a badge") { n -> n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.TestTag)?.startsWith("badge ") == true }, useUnmergedTree = true)
        .fetchSemanticsNodes().map { it.config[androidx.compose.ui.semantics.SemanticsProperties.TestTag].removePrefix("badge ") to it.boundsInRoot }
    /** The screen as it is drawn. */
    private fun drawn(): android.graphics.Bitmap {
        val view = (rule.onRoot().fetchSemanticsNode().root as androidx.compose.ui.platform.ViewRootForTest).view
        return android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888).also { view.draw(android.graphics.Canvas(it)) }
    }
    private fun emoji() = EMOJI_GROUPS.map { (n, l) -> n to l.split(' ') }

    /** Every button that does something is said once, on its key or in the bar, with its printed letter, and a badge keeps clear of the key's sign and edge. */
    @Config(qualifiers = "w1280dp-h720dp-land-mdpi")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test fun everyButtonIsSaidOnce() {
        val kb = Kb().apply { enter = EnterInfo("Search", Ic.Search, null); emojiGroups = emoji() }
        val wrong = mutableListOf<String>()
        everyKeyboard(kb) { size, width -> kb.everyLayer { at ->
            val what = "$size, $at"
            val picture = drawn()
            val keys = mutableListOf<String>()
            // the key with the focus has its ring inside
            val sheet = rule.onNode(androidx.compose.ui.test.hasTestTag("keyboard")).fetchSemanticsNode().boundsInRoot
            val rows = kb.rows()
            val across = (minOf(sheet.width, 1000f) - 20f).let { if (kb.layer == Layer.NUMBERS) minOf(it, 560f) else it }
            val part = across / rows[kb.row].sumOf { it.w.toDouble() }.toFloat()
            val from = (sheet.width - across) / 2 + part * rows[kb.row].take(kb.col).sumOf { it.w.toDouble() }.toFloat()
            val focus = androidx.compose.ui.geometry.Rect(from, 0f, from + part * rows[kb.row][kb.col].w, 2000f)
            for ((name, place) in badges()) {
                keys += name
                // on a real key: the picture shows one even colour around the badge, neither the key's sign nor its edge
                val seen = mutableSetOf<Int>()
                // the badge is 2 from the key's edge, where that ring is: there only its left and its lower edge are looked at, where the sign is (Paul, 2 January)
                val ring = place.overlaps(focus)
                val (l, t) = Math.floor(place.left.toDouble()).toInt() - 1 to Math.floor(place.top.toDouble()).toInt() - 1
                val (r, b) = Math.ceil(place.right.toDouble()).toInt() to Math.ceil(place.bottom.toDouble()).toInt()
                for (x in l + 7..r - 7) { if (!ring) seen += picture.getPixel(x, t); seen += picture.getPixel(x, b) }
                for (y in t + 7..b - 7) { if (!ring || l > focus.left + 3) seen += picture.getPixel(l, y); if (!ring) seen += picture.getPixel(r, y) }
                if (seen.size != 1) wrong += "$what: $name touches something, ${seen.size} colours around it at $place"
            }
            val hints = kb.says().map { it.pad to it.label }.filter { (pad, label) ->
                rule.onAllNodes(androidx.compose.ui.test.hasText(kb.look.printed(pad), ignoreCase = false) and androidx.compose.ui.test.hasText(label)).fetchSemanticsNodes()
                    .any { n -> n.layoutInfo.isPlaced && texts(n) == listOf(kb.look.printed(pad), label) && n.boundsInRoot.left >= 0 && n.boundsInRoot.right <= width }
            }.map { kb.look.printed(it.first) }
            for (said in kb.says()) {
                val name = kb.look.printed(said.pad)
                val times = keys.count { it == name } + hints.count { it == name }
                // in the edit tools B says what Select does too
                if (times != 1 && !(kb.layer == Layer.EDIT && said.pad == Pad.SELECT && times == 0)) wrong += "$what: $name ${said.label} is said $times times"
            }
            if (keys.size != keys.toSet().size) wrong += "$what: $keys"
        } }
        assertTrue("${wrong.size}\n" + wrong.take(60).joinToString("\n"), wrong.isEmpty())
    }

    /** The badges come and go without moving a key: with the hints off, by touch, while the accents show, and on an entry of the clipboard. */
    @Config(qualifiers = "w1280dp-h720dp-land-mdpi")
    @Test fun theBadgesMoveNoKey() {
        val kb = Kb().apply { emojiGroups = emoji() }
        fun keys() = kb.rows().flatten().filter { it.description.length > 1 && it.act != null }.map { it.description }.distinct().mapNotNull { d ->
            rule.onAllNodes(androidx.compose.ui.test.hasContentDescription(d), useUnmergedTree = true).fetchSemanticsNodes().firstOrNull()?.let { d to it.boundsInRoot }
        }.toMap()
        fun height() = rule.onNode(androidx.compose.ui.test.hasTestTag("keyboard")).fetchSemanticsNode().size.height
        everyKeyboard(kb) { what, _ ->
            kb.showHints = true; kb.touch = false; kb.clips = null; kb.layer = Layer.LETTERS; kb.row = 1; kb.col = 2
            rule.waitForIdle()
            assertTrue(what, badges().isNotEmpty())
            val (before, high) = keys() to height()
            kb.accents = listOf("\u00E9", "\u00E8"); rule.waitForIdle()
            assertEquals("$what: no badge with the accents open", 0, badges().size)
            assertEquals(what, before, keys()); assertEquals(what, high, height())
            kb.accents = null; kb.showHints = false; rule.waitForIdle()
            assertEquals("$what: off with the button hints", 0, badges().size)
            assertEquals(what, before, keys())
            if (kb.narrow) { kb.showHints = true; kb.touch = true; rule.waitForIdle(); assertEquals("$what: gone with a finger", 0, badges().size); assertEquals(what, before, keys()) }
            kb.showHints = true; kb.touch = false
            for (l in listOf(Layer.SYMBOLS, Layer.MORE, Layer.EDIT)) { kb.layer = l; rule.waitForIdle(); assertEquals("$what $l: the keyboard keeps its height", high.toFloat(), height().toFloat(), 1f) /* the edit tools' thirds round */ }
            kb.clips = entries; rule.waitForIdle()
            val edit = height()
            val tools = keys()
            kb.row = if (kb.clipRows > 0) 0 else 1; kb.col = kb.rows()[kb.row].indexOfFirst { it.act is Act.Clip }; rule.waitForIdle()
            assertEquals("$what: on an entry", edit, height()); assertEquals(what, tools, keys())
            assertTrue("$what: X removes the entry now", kb.look.printed(Pad.X) !in badges().map { it.first })
        }
    }

    /** A tap on a badge is a tap on its key, and TalkBack hears the key alone. */
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun aBadgeIsOnlyASign() {
        val typed = mutableListOf<String>()
        val kb = Kb()
        rule.setContent { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) { KeyboardView(kb, onKey = { r, c -> typed += kb.rows()[r][c].description }, onHint = { typed += "hint $it" }) } }
        rule.waitForIdle()
        val all = badges()
        assertEquals(listOf("L1", "R1", "L2", "R2", "X", "Y", "Select", "Start").sorted(), all.map { it.first }.sorted())
        for ((name, place) in all) { rule.onRoot().performTouchInput { click(place.center) }; rule.waitForIdle() }
        val want = mapOf("L1" to "Shift", "R1" to "?123", "L2" to "Cursor left", "R2" to "Cursor right", "X" to "Delete", "Y" to "Space", "Select" to "Edit tools", "Start" to "Enter")
        assertEquals(all.map { want[it.first] }, typed)
        for (name in listOf("Shift", "Space", "Delete", "Edit tools")) assertEquals(name, emptyList<String>(), texts(rule.onNode(androidx.compose.ui.test.hasContentDescription(name)).fetchSemanticsNode()))
    }

    /** Every row of every settings page, in every shape and with large letters: no text is cut, and no word is broken. */
    @Test fun noTextInTheSettingsIsCut() {
        val bad = mutableListOf<String>()
        for (shape in shapes + "w360dp-h780dp-port-mdpi" + "w390dp-h844dp-port-mdpi" + "w480dp-h320dp-land-mdpi" + "w800dp-h1280dp-port-mdpi") for (scale in listOf(1f, 1.3f)) for (p in 0 until SettingsActivity.PAGES) {
            RuntimeEnvironment.setQualifiers(shape)
            RuntimeEnvironment.setFontScale(scale)
            screen(on, page(p))
            // an address has no spaces, so it goes on in the next line where it must; it is still whole
            for (n in words()) if (cutOrBroken(n) && texts(n) != listOf(SettingsActivity.SOURCE_PAGE)) bad += "$shape $scale ${settingsCards[p].title}: ${texts(n)}"
            close()
        }
        assertTrue(bad.joinToString("\n", "\n"), bad.isEmpty())
    }

    /** "Select" in the edit tools can be read on a phone: its letters are as large as those of the tools beside it. */
    @Config(qualifiers = "w1280dp-h720dp-land-mdpi")
    @Test fun selectIsAsLargeAsTheOtherTools() {
        val kb = Kb().apply { narrow = true; layer = Layer.EDIT; row = -1 }
        val size = androidx.compose.runtime.mutableStateOf(360 to 1f)
        rule.setContent {
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(1f, size.value.second)) {
                Box(Modifier.width(size.value.first.dp)) { KeyboardView(kb, onKey = { _, _ -> }, onHint = {}) }
            }
        }
        for (shape in listOf(320, 360, 411, 480)) for (scale in listOf(1f, 1.3f)) for (touch in listOf(true, false)) {
            size.value = shape to scale; kb.touch = touch
            rule.waitForIdle()
            // the words on the keys, not those of the bar under them
            val last = words().filter { "ABC" in texts(it) }.minOf { it.boundsInRoot.top }
            // the largest: "Select" is also the small badge over "ABC"
            fun high(label: String): Int = words().filter { label in texts(it) && it.boundsInRoot.bottom <= last }.maxOf { it.size.height }
            assertTrue("$shape $scale $touch: Select ${high("Select")}, Copy ${high("Copy")}", high("Select") >= high("Copy") - 2)
        }
    }

    // ---- 0.3.0-rc31: kit alpha

    /** Ember's own accents on Light are the same twelve as in every app, darkened once; a colour that Hearth sends is darkened already and stays as it came. */
    @Test fun theAccentsOnLightAreTheSameInEveryApp() {
        val want = listOf(0xB7803A, 0x57A08B, 0x4A78B7, 0x7562B7, 0xB75982, 0xB74B4B, 0xB77335, 0xAE9533, 0x76A03E, 0x3599A6, 0x8F9299, 0xB4510A)
        fun near(what: String, want: Int, c: androidx.compose.ui.graphics.Color) {
            val got = c.toArgb() and 0xFFFFFF
            for (shift in listOf(16, 8, 0)) assertTrue("$what: ${Integer.toHexString(got)}, not ${Integer.toHexString(want)}", Math.abs((got shr shift and 0xFF) - (want shr shift and 0xFF)) <= 1)
        }
        for (i in accentColors.indices) {
            val light = palette(ThemeMode.LIGHT, i).fire()
            near(accentNames[i], want[i], light.accent)
            for (mode in listOf(ThemeMode.DARK, ThemeMode.AMOLED)) near("${accentNames[i]} $mode", accentColors[i].toArgb() and 0xFFFFFF, palette(mode, i).fire().accent)
            // the same colour from Hearth, as it is sent and saved
            val sent = HearthLook.load(HearthLook(palette(ThemeMode.LIGHT, i), "light", accentNames[i]).save())!!
            near("${accentNames[i]} from Hearth", want[i], sent.pal.fire().accent)
            // small text in it can be read
            fun high(c: androidx.compose.ui.graphics.Color) = androidx.core.graphics.ColorUtils.calculateContrast(c.toArgb(), light.bg.toArgb())
            assertTrue("${accentNames[i]} as small text: ${high(light.accentText)}", high(light.accentText) >= 4.5)
            assertTrue("Flare has grey surfaces, also on Light", light.neutral == (accentNames[i] == "Flare"))
        }
        for (f in sources()) assertTrue("${f.name} draws small text in accentText", Regex("fireCaps\\(\\w+\\.accent\\)") !in f.readText())
    }

    private val said get() = "Hearth sets this. See Settings, Hearth"

    /** A tap with the finger on a row that Hearth sets says so, without a sound; A does nothing there, is silent and has no hint. Nothing changes. */
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun aRowThatHearthSetsSaysSo() {
        fun field(name: String) = HearthTheme.javaClass.getDeclaredField(name).apply { isAccessible = true }
        val rows = listOf(3 to "Light", 3 to "AMOLED", 3 to "Mint", 4 to "Button layout", 4 to "Letter on the button")
        try {
            for ((page, name) in rows) for (tap in listOf(false, true)) {
                field("status").set(HearthTheme, HearthTheme.Status.FOUND); field("installed").setBoolean(HearthTheme, true); field("running").setBoolean(HearthTheme, true)
                val a = screen({ on(it); it.matchHearth = true; it.hearthLayout = true; it.hearthConfirm = "bottom"; it.hearthLetter = "B"; it.hearthLook = HearthLook(palette(ThemeMode.DARK, 0), "dark", "Amber").save() }, page(page))
                val sounds = mutableListOf<app.hearth.ember.firelight.FireSound>()
                val before = listOf(a.prefs.themeIndex, a.prefs.accent, a.prefs.matchHearth, a.look.letter(Pad.CONFIRM))
                val matcher = androidx.compose.ui.test.hasText(name) or androidx.compose.ui.test.hasContentDescription(name)
                for (i in 0..30) { if (focused().any { it == name } || rule.onAllNodes(matcher and androidx.compose.ui.test.isFocused()).fetchSemanticsNodes().isNotEmpty() || name == "Mint" && focusedColour() == name) break; a.press(if (name == "Mint" && focusedColour() != null) android.view.KeyEvent.KEYCODE_DPAD_RIGHT else down) }
                assertEquals("$name: no hint for A", 0, rule.onAllNodes(androidx.compose.ui.test.hasText("Select")).fetchSemanticsNodes().count { it.layoutInfo.isPlaced })
                a.heard = { sounds += it }
                if (tap) {
                    val at = rule.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().first().boundsInRoot.center
                    val now = SystemClock.uptimeMillis()
                    for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) a.dispatchTouchEvent(MotionEvent.obtain(now, now, action, at.x, at.y, 0))
                    settle()
                } else a.press(confirm)
                assertEquals("$name, tapped $tap", if (tap) said else null, a.message?.text)
                assertNull("$name: neither ember nor coal", a.message?.ok)
                assertEquals("$name, tapped $tap: silent", emptyList<app.hearth.ember.firelight.FireSound>(), sounds)
                assertEquals("$name: nothing changed", before, listOf(a.prefs.themeIndex, a.prefs.accent, a.prefs.matchHearth, a.look.letter(Pad.CONFIRM)))
                close()
            }
        } finally { field("status").set(HearthTheme, HearthTheme.Status.UNKNOWN); forgetHearth(); Prefs(RuntimeEnvironment.getApplication()).also { it.matchHearth = false; it.hearthLayout = false; it.hearthConfirm = ""; it.hearthLetter = "" } }
    }
    /** The accent colour that has the focus, by the heading over them. */
    private fun focusedColour(): String? = rule.onAllNodes(androidx.compose.ui.test.isFocused()).fetchSemanticsNodes().firstOrNull()?.let { n ->
        fun names(x: androidx.compose.ui.semantics.SemanticsNode): List<String> = x.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription).orEmpty() + x.children.flatMap { names(it) }
        names(n).firstOrNull { it in accentNames }
    }

    /** A message that something didn't work chimes in place of the sound of the press, never with it, and never while Ember isn't on the screen. */
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun theChimeIsForNews() {
        val sounds = mutableListOf<app.hearth.ember.firelight.FireSound>()
        val chime = app.hearth.ember.firelight.FireSound.Notify
        val select = app.hearth.ember.firelight.FireSound.Select
        fun wait() { repeat(20) { Thread.sleep(10); Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(20)) } }
        // "Source code" without a browser
        Shadows.shadowOf(RuntimeEnvironment.getApplication()).checkActivities(true)
        screen(on, page(5)).also { a ->
            a.goTo("Source code"); a.heard = { sounds += it }
            a.press(confirm); wait()
            assertEquals("No app opens web pages. Install a browser.", a.message?.text)
            assertEquals(listOf(chime), sounds)
            close(); sounds.clear()
        }
        // and with one: the sound of the press
        Shadows.shadowOf(RuntimeEnvironment.getApplication()).checkActivities(false)
        screen(on, page(5)).also { a ->
            a.goTo("Source code"); a.heard = { sounds += it }
            a.press(confirm); wait()
            assertEquals(listOf(select), sounds)
            assertNull(a.message)
            close(); sounds.clear()
        }
        // "Use root instead" on a device without root
        screen({ it.setupDone = false; it.controllerMode = FireControllerMode.On }) { putInt("step", SetupStep.TURN_ON.ordinal); putIntArray("trail", intArrayOf(0)) }.also { a ->
            for (i in 0..6) { if ("Use root instead" in focused()) break; a.press(down) }
            assertTrue("${focused()}", "Use root instead" in focused())
            a.heard = { sounds += it }; a.su = "no-su-here"
            a.dispatchKeyEvent(android.view.KeyEvent(0L, 0L, android.view.KeyEvent.ACTION_DOWN, confirm, 0)); a.dispatchKeyEvent(android.view.KeyEvent(0L, 0L, android.view.KeyEvent.ACTION_UP, confirm, 0))
            for (i in 0..200) { if (a.message != null) break; Thread.sleep(10); Shadows.shadowOf(android.os.Looper.getMainLooper()).idle() }
            assertEquals("No root access. Use Android\u2019s list instead.", a.message?.text)
            wait()
            assertEquals(listOf(chime), sounds)
            close(); sounds.clear()
        }
        // the answer comes after Ember left the screen
        val made = Robolectric.buildActivity(SettingsActivity::class.java).create().start().postCreate(null).resume().visible()
        made.pause().stop()
        made.get().heard = { sounds += it }; made.get().su = "no-su-here"
        made.get().useRoot()
        for (i in 0..200) { if (made.get().message != null) break; Thread.sleep(10); Shadows.shadowOf(android.os.Looper.getMainLooper()).idle() }
        assertEquals("No root access. Use Android\u2019s list instead.", made.get().message?.text)
        assertEquals("silent behind another app", emptyList<app.hearth.ember.firelight.FireSound>(), sounds)
        made.destroy()
    }

    /** With the focus on a theme the panel shows its preview; on any other row, and while Hearth sets the theme, "About this setting". Without a panel there is no preview. */
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun thePreviewStandsBesideTheThemes() {
        fun shown(text: String) = rule.onAllNodes(androidx.compose.ui.test.hasText(text, substring = true), useUnmergedTree = true).fetchSemanticsNodes().size
        val a = screen(on, page(3))
        for (name in listOf("LIGHT", "DARK", "AMOLED", "FOLLOW SYSTEM")) {
            assertEquals(name, 1, shown("PREVIEW \u00B7 $name")); assertEquals(0, shown("ABOUT THIS SETTING"))
            a.press(down)
        }
        assertEquals("on the accents", 1, shown("ABOUT THIS SETTING")); assertEquals(0, shown("PREVIEW"))
        a.press(up)
        assertEquals("and back", 1, shown("PREVIEW \u00B7 FOLLOW SYSTEM"))
        close()
        RuntimeEnvironment.setQualifiers("w622dp-h467dp-land-mdpi")
        screen(on, page(3))
        assertEquals(0, shown("PREVIEW"))
        close()
    }

    /** "Clear all" in the recent apps stops an app, and Android then takes another keyboard: Ember's settings stay out of that list. */
    @Test fun theSettingsStayOutOfTheRecentApps() {
        val app = RuntimeEnvironment.getApplication()
        val info = app.packageManager.getActivityInfo(ComponentName(app, SettingsActivity::class.java), 0)
        assertTrue(info.flags and android.content.pm.ActivityInfo.FLAG_EXCLUDE_FROM_RECENTS != 0)
    }

    /** The tour's keyboards, however low their keys: a badge touches neither the key's sign nor its edge, and no word gets smaller or leaves its place for it. */
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test fun theBadgesOfTheToursKeyboards() = everyTourCard(listOf(SetupStep.TOUR_SHORTCUTS, SetupStep.TOUR_EDIT)) { a, step, wrong ->
        val small = a.resources.displayMetrics.widthPixels < 640
        val picture = drawn()
        for ((name, place) in badges()) {
            val seen = mutableSetOf<Int>()
            val (l, t) = Math.floor(place.left.toDouble()).toInt() - 1 to Math.floor(place.top.toDouble()).toInt() - 1
            val (r, b) = Math.ceil(place.right.toDouble()).toInt() to Math.ceil(place.bottom.toDouble()).toInt()
            val round = (place.height / 2).toInt() + 1
            // a phone draws the keyboard smaller, so the 2 to the key's edge are less than two pixels there: then only the side of the sign is looked at
            val whole = place.height > 11.5f
            for (x in l + round..r - round) { if (whole) seen += picture.getPixel(x, t); seen += picture.getPixel(x, b) }
            if (whole) for (y in t + round..b - round) { seen += picture.getPixel(l, y); seen += picture.getPixel(r, y) }
            if (seen.size > 1) wrong("$name touches something: ${seen.map { Integer.toHexString(it) }} at $place")
        }
        if (step == SetupStep.TOUR_EDIT) {
            fun letters(label: String): Float? = words().firstOrNull { texts(it) == listOf(label) }?.let { n ->
                val l = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
                n.config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action!!(l)
                l.single().layoutInput.style.fontSize.value
            }
            val copy = letters("Copy")!!
            for (label in listOf("Select", "ABC", "\u2039 Field", "Field \u203A")) letters(label)?.let { if (it < copy - 0.01f) wrong("$label is $it, Copy $copy") }
            println("TOUR ${a.resources.displayMetrics.widthPixels}x${a.resources.displayMetrics.heightPixels} ${a.resources.configuration.fontScale} small $small: ${badges().map { it.first }}")
        }
    }

    // ---- "Follow system"

    private fun night(on: Boolean) = RuntimeEnvironment.setQualifiers(if (on) "+night" else "+notnight")
    /** Android switches between light and dark while [this] is open: the manifest keeps the activity, which is only told. */
    private fun SettingsActivity.switched(dark: Boolean) {
        night(dark)
        val c = android.content.res.Configuration(RuntimeEnvironment.getApplication().resources.configuration)
        @Suppress("DEPRECATION") resources.updateConfiguration(c, resources.displayMetrics)
        onConfigurationChanged(c)
        settle()
    }

    /** Everyone keeps the theme they have, "Dark" is the default, and only "Follow system" goes with Android. */
    @Test fun everySavedThemeKeepsItsMeaning() {
        val app = RuntimeEnvironment.getApplication()
        val raw = app.getSharedPreferences("ember", android.content.Context.MODE_PRIVATE)
        raw.edit().remove("theme").commit()
        assertEquals(ThemeMode.DARK, Prefs(app).theme)
        assertEquals(listOf("Light", "Dark", "AMOLED", "Follow system"), emberThemes.map { it.word })
        assertEquals(ThemeMode.entries.size, emberThemes.size)
        val want = mapOf(0 to (ThemeMode.LIGHT to ThemeMode.LIGHT), 1 to (ThemeMode.DARK to ThemeMode.DARK), 2 to (ThemeMode.AMOLED to ThemeMode.AMOLED), 3 to (ThemeMode.LIGHT to ThemeMode.DARK), 9 to (ThemeMode.DARK to ThemeMode.DARK))
        try {
            for ((saved, shown) in want) for (accent in listOf(0, 11)) {
                raw.edit().putInt("theme", saved).putInt("accent", accent).commit()
                val p = Prefs(app)
                assertEquals("$saved, Android light", palette(shown.first, accent), resolveLook(p, dark = false).pal)
                assertEquals("$saved, Android dark", palette(shown.second, accent), resolveLook(p, dark = true).pal)
                // Match Hearth without an answer ever: Ember's own; with one: Hearth's, whatever Android shows
                p.matchHearth = true; p.hearthLook = ""
                assertEquals(palette(shown.first, accent), resolveLook(p, dark = false).pal)
                val hearths = palette(ThemeMode.AMOLED, 4)
                p.hearthLook = HearthLook(hearths, "amoled", "Pink").save()
                for (dark in listOf(false, true)) assertEquals(hearths, resolveLook(p, dark).pal)
                p.matchHearth = false; p.hearthLook = ""
            }
        } finally { raw.edit().remove("theme").remove("accent").commit() }
    }

    /** Android's start screen for "Follow system" is Light or Dark by itself, also when Ember wasn't open at the switch. */
    @Test fun theStartScreenFollowsToo() {
        try {
            for ((dark, colour) in listOf(true to R.color.bg, false to R.color.bg_light, true to R.color.bg)) {
                night(dark)
                val app = RuntimeEnvironment.getApplication()
                val own = app.resources.newTheme().apply { applyStyle(R.style.EmberSystem, true) }.obtainStyledAttributes(intArrayOf(android.R.attr.windowBackground, android.R.attr.windowSplashScreenBackground))
                for (i in 0..1) assertEquals("dark $dark, $i", app.getColor(colour), own.getColor(i, 0))
            }
        } finally { night(false) }
    }

    /** Android switches while the settings or the setup are open: they follow at once, and page, row and focus stay. */
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun theOpenSettingsFollowAndroid() {
        val look = HearthLook(palette(ThemeMode.AMOLED, 4), "amoled", "Pink").save()
        try {
            for (hearth in listOf(false, true)) for (saved in 0..3) for (place in listOf(page(3), page(4), { b: Bundle -> b.putInt("step", SetupStep.LAYOUT.ordinal); b.putIntArray("trail", intArrayOf(0)) })) {
                night(true)
                val a = screen({ on(it); it.themeIndex = saved; it.matchHearth = hearth; it.hearthLook = if (hearth) look else "" }, place)
                a.press(down); a.press(down)
                val before = focused()
                assertTrue("something has the focus", before.isNotEmpty())
                for (dark in listOf(false, true, false)) {
                    a.switched(dark)
                    val want = if (hearth) palette(ThemeMode.AMOLED, 4) else palette(ThemeMode.entries[saved].shown(dark), 0)
                    assertEquals("theme $saved, dark $dark, Hearth $hearth", want, a.look.pal)
                    assertEquals("the focus stays", before, focused())
                }
                close()
            }
        } finally { night(false); Prefs(RuntimeEnvironment.getApplication()).also { it.themeIndex = 1; it.matchHearth = false; it.hearthLook = "" } }
    }

    /** The setup's themes: side by side only where all four are whole; else one row that opens the list, with the focus back on it. */
    @Test fun theFourThemesInTheSetup() {
        val side = mutableListOf<String>()
        try {
            for (shape in shapes + listOf("w480dp-h320dp-land-mdpi", "w360dp-h780dp-port-mdpi", "w390dp-h844dp-port-mdpi")) for (scale in listOf(1f, 1.3f, 2f)) for (saved in 0..3) {
                RuntimeEnvironment.setQualifiers(shape); RuntimeEnvironment.setFontScale(scale)
                val at = "$shape $scale $saved"
                val a = screen({ on(it); it.setupDone = false; it.themeIndex = saved }) { putInt("step", SetupStep.LOOK.ordinal); putIntArray("trail", intArrayOf(0)) }
                val names = emberThemes.map { it.word }
                val there = words().filter { n -> texts(n).any { it in names } }
                assertTrue("$at: the focus starts on the theme in use, ${focused()}", names[saved] in focused())
                for (n in there) assertTrue("$at: ${texts(n)} is whole", !cutOrBroken(n) && whole(n))
                if (there.size == 4) {
                    if (saved == 0) side += "$shape $scale"
                    for (i in saved..2) a.press(android.view.KeyEvent.KEYCODE_DPAD_RIGHT)
                    a.press(confirm)
                    assertEquals("$at: the last one", 3, a.prefs.themeIndex)
                } else {
                    assertEquals("$at: one row", listOf(names[saved]), there.flatMap { texts(it) })
                    val sounds = mutableListOf<app.hearth.ember.firelight.FireSound>()
                    a.press(confirm)
                    assertEquals("$at: the list opens on the one in use", saved, a.themeList)
                    assertTrue("$at: no hints in the setup", words().flatMap { texts(it) }.none { it == "Select" })
                    a.press(back)
                    assertTrue("$at: B changes nothing and stays on the step", a.themeList < 0 && a.prefs.themeIndex == saved && a.step == SetupStep.LOOK)
                    assertTrue("$at: the focus is back, ${focused()}", "Theme" in focused())
                    a.press(confirm)
                    a.heard = { sounds += it }
                    for (i in saved..2) a.press(down)
                    val last = rule.onAllNodes(androidx.compose.ui.test.hasText("Switches with Android"), useUnmergedTree = true).fetchSemanticsNodes().single()
                    assertTrue("$at: the row with the focus is seen whole", !cutOrBroken(last) && whole(last))
                    a.press(confirm)
                    assertTrue("$at: chosen", a.themeList < 0 && a.prefs.themeIndex == 3 && a.step == SetupStep.LOOK)
                    assertEquals("$at: one press, one sound", List(3 - saved) { app.hearth.ember.firelight.FireSound.Move } + app.hearth.ember.firelight.FireSound.Select, sounds)
                    assertTrue("$at: the focus is back on the row, ${focused()}", "Theme" in focused() && "Follow system" in focused())
                }
                val scroll = rule.onAllNodes(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange), useUnmergedTree = true).fetchSemanticsNodes().maxOfOrNull { it.config[androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange].maxValue() }
                if (saved == 0) println("LOOKSTEP $shape $scale: ${there.size}, scrolls $scroll")
                close()
            }
        } finally { RuntimeEnvironment.setFontScale(1f); Prefs(RuntimeEnvironment.getApplication()).themeIndex = 1 }
        assertTrue("side by side on the G2: $side", "w830dp-h467dp-land-mdpi 1.0" in side)
    }

    // ---- 0.3.0-rc32

    /** A, B and Start act when they are let go: only when they went down in Ember too, and not when Android cancels the press. */
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun aPressCountsOnlyWhenItBeganHere() {
        val start = android.view.KeyEvent.KEYCODE_BUTTON_START
        fun setup(step: SetupStep, asked: Boolean = true): Bundle.() -> Unit = { putInt("step", step.ordinal); putIntArray("trail", intArrayOf(0)); putBoolean("confirmAsked", asked) }
        val places = listOf<Pair<String, Bundle.() -> Unit>>(
            "home" to { }, "a page" to page(0), "about" to { page(5)(this); putBoolean("about", true) }, "the licences" to { page(5)(this); putBoolean("licences", true) },
            "the list" to { page(4)(this); putInt("controllerList", 0) }, "welcome" to { putInt("step", SetupStep.WELCOME.ordinal) },
            "the question" to setup(SetupStep.CONFIRM, false), "your keys" to setup(SetupStep.LAYOUT), "look" to setup(SetupStep.LOOK), "the themes" to { setup(SetupStep.LOOK)(this); putInt("themeList", 0) },
            "the tour" to setup(SetupStep.TOUR_TYPE),
        )
        for ((name, place) in places) for (code in listOf(confirm, back, start)) {
            val a = screen(on, place)
            fun send(action: Int, repeat: Int = 0, flags: Int = 0) { a.dispatchKeyEvent(android.view.KeyEvent(0L, 0L, action, code, repeat, 0, 1, 0, flags)); settle() }
            fun now() = listOf(a.step, a.tab, a.detail, a.about, a.licences, a.controllerList, a.themeList, a.isFinishing, a.prefs.layout, a.prefs.themeIndex, a.prefs.confirmRight, focused())
            val (d, u) = android.view.KeyEvent.ACTION_DOWN to android.view.KeyEvent.ACTION_UP
            val before = now()
            val what = "$name, ${android.view.KeyEvent.keyCodeToString(code)}"
            send(u); assertEquals("$what: let go here", before, now())
            send(d, 3); send(d, 4); send(u); assertEquals("$what: held since before, then let go here", before, now())
            send(d); send(u, flags = android.view.KeyEvent.FLAG_CANCELED); assertEquals("$what: cancelled", before, now())
            send(d); away(); send(u); assertEquals("$what: let go elsewhere, forgotten", before.dropLast(1), now().dropLast(1))
            close()
        }
        // and a press that is whole does what it always did
        screen(on, page(0)).also { a -> a.press(back); assertTrue(!a.detail); a.press(back); assertTrue("B closes the settings", a.isFinishing); close() }
        screen(on, page(0)).also { a -> a.press(start); assertTrue("Start too", a.isFinishing); close() }
        screen(on) { }.also { a -> a.press(confirm); assertTrue("A opens a card", a.detail); close() }
    }

    /** Behind a window with hints the dimmed layer covers the whole screen; in the bar only the window's own hints stand, and a finger beside them does nothing. */
    @Test fun theBarBehindAWindow() {
        try {
            for (shape in shapes) for (scale in listOf(1f, 1.3f)) {
                RuntimeEnvironment.setQualifiers(shape); RuntimeEnvironment.setFontScale(scale)
                for ((place, want) in listOf<Pair<Bundle.() -> Unit, List<String>>>(
                    { b: Bundle -> page(5)(b); b.putBoolean("about", true) } to listOf("Close"),
                    { b: Bundle -> page(4)(b); b.putInt("controllerList", 0) } to listOf("Select", "Back"),
                )) {
                    val a = screen(on, place)
                    val high = a.resources.displayMetrics.heightPixels
                    assertEquals("$shape $scale", want, bar(high))
                    for (w in listOf("Page", "Start")) assertTrue("$shape $scale: the page's hint $w is gone", words().none { w in texts(it) })
                    a.tapAt(8f, high - 28f)
                    assertTrue("$shape $scale: beside the hints nothing happens", a.about || a.controllerList >= 0)
                    a.tapHint(want.last(), 28f, high)
                    assertTrue("$shape $scale: the hint closes the window", !a.about && a.controllerList < 0 && a.detail)
                    close()
                }
            }
        } finally { RuntimeEnvironment.setFontScale(1f) }
    }

    /** "Clipboard history" is on and nothing was copied: a quiet line beside the edit tools. No key moves, the focus goes as before, and a narrow screen has none. */
    @Config(qualifiers = "w1280dp-h720dp-land-mdpi")
    @Test fun theEmptyClipboardHistory() {
        val kb = Kb().apply { layer = Layer.EDIT; row = 1; col = 1 }
        val size = androidx.compose.runtime.mutableStateOf(830 to 1f)
        rule.setContent {
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(1f, size.value.second)) {
                Box(Modifier.width(size.value.first.dp)) { KeyboardView(kb, onKey = { _, _ -> }, onHint = {}) }
            }
        }
        fun line() = words().filter { CLIPS_EMPTY in texts(it) }
        fun keysAt() = listOf("Select", "Paste", "Word \u203A", "Line start / end", "ABC").map { w -> words().filter { w in texts(it) }.map { it.boundsInRoot } }
        for (width in listOf(640, 740, 830, 960, 1280)) for (scale in listOf(1f, 1.3f, 2f)) for (key in 0..2) {
            size.value = width to scale; kb.keySize = key
            val at = "$width $scale $key"
            kb.narrow = false
            kb.clips = listOf("x  \u00B7  now"); rule.waitForIdle()
            val keys = keysAt(); assertTrue("$at: gone with the first entry", line().isEmpty())
            kb.clips = emptyList(); rule.waitForIdle()
            assertEquals("$at: no key moves", keys, keysAt())
            val n = line().single(); val b = n.boundsInRoot
            assertTrue("$at: whole", !cutOrBroken(n) && whole(n))
            val right = words().filter { "Line start / end" in texts(it) || "Word \u203A" in texts(it) || "Paste" in texts(it) }.maxOf { it.boundsInRoot.right }
            assertTrue("$at: clear of the keys: $b, $right", b.left > right && b.right <= width - 10f && b.top >= 8f)
            assertTrue("$at: above the last row", b.bottom < words().first { "ABC" in texts(it) }.boundsInRoot.top)
            assertEquals("$at: no touch", 0, rule.onAllNodes(androidx.compose.ui.test.hasText(CLIPS_EMPTY) and androidx.compose.ui.test.hasClickAction()).fetchSemanticsNodes().size)
            for (r in 0..3) for (c in kb.rows()[r].indices) if (kb.rows()[r][c].act != null) for ((dx, dy) in listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)) {
                kb.row = r; kb.col = c; kb.move(dx, dy); assertTrue("$at: never the focus", kb.focused()?.act != null)
            }
            kb.row = 1; kb.col = 1
            kb.clips = null; rule.waitForIdle(); assertTrue("$at: none with the history off", line().isEmpty())
        }
        size.value = 411 to 1f; kb.narrow = true; kb.clips = emptyList(); rule.waitForIdle()
        assertTrue("narrow: none", line().isEmpty())
    }

    /** The first page of the settings with the largest letters: no name and no line is cut, and each card with the focus is seen whole. */
    @Test fun theCardsWithTheLargestLetters() {
        val wrong = mutableListOf<String>()
        try {
            for (shape in shapes + listOf("w480dp-h320dp-land-mdpi", "w360dp-h780dp-port-mdpi")) for (scale in listOf(1f, 1.3f, 2f)) {
                RuntimeEnvironment.setQualifiers(shape); RuntimeEnvironment.setFontScale(scale)
                val a = screen(on) { }
                val wide = a.resources.configuration.screenWidthDp >= 800
                val bottom = a.resources.displayMetrics.heightPixels - 56
                val right = android.view.KeyEvent.KEYCODE_DPAD_RIGHT; val left = android.view.KeyEvent.KEYCODE_DPAD_LEFT
                val seen = mutableSetOf<String>()
                fun look() {
                    val n = rule.onAllNodes(androidx.compose.ui.test.isFocused(), useUnmergedTree = true).fetchSemanticsNodes().last()
                    val name = texts(n).firstOrNull().orEmpty(); seen += name
                    // the lowest 12 above the bar fade out
                    if (!whole(n) || n.boundsInRoot.bottom > bottom - 11.5f) wrong += "$shape $scale: $name is not seen whole: ${n.boundsInRoot} of ${n.size}"
                    fun each(x: androidx.compose.ui.semantics.SemanticsNode) { if (cutOrBroken(x)) wrong += "$shape $scale: cut: ${texts(x)}"; x.children.forEach { each(it) } }
                    each(n)
                }
                look()
                for (k in if (wide) listOf(right, right, down, left, left) else listOf(right, down, left, down, right)) { a.press(k); look() }
                if (seen != settingsCards.map { it.title }.toSet()) wrong += "$shape $scale: only $seen"
                close()
            }
        } finally { RuntimeEnvironment.setFontScale(1f) }
        assertTrue(wrong.joinToString("\n"), wrong.isEmpty())
    }

    // ---- 0.3.0-rc33: every sign in the middle of its key

    /** With and without the buttons on the keys the picture is the same, but for the badges themselves: on every layer, key size and width, with normal and large letters. */
    @Config(qualifiers = "w1280dp-h720dp-land-mdpi")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test fun noSignMovesForABadge() {
        val kb = Kb().apply { enter = EnterInfo("Search", Ic.Search, null); emojiGroups = emoji(); showHints = false }
        val wrong = mutableListOf<String>()
        everyKeyboard(kb) { size, _ -> if (kb.look.confirmRight) return@everyKeyboard; kb.everyLayer { at ->
            kb.badgesAlways = true; rule.waitForIdle()
            val with = drawn()
            val places = badges().map { it.second.inflate(1f) }
            kb.badgesAlways = false; rule.waitForIdle()
            val without = drawn()
            if (badges().isNotEmpty()) wrong += "$size, $at: still a badge"
            val (w, h) = with.width to with.height
            val one = IntArray(w * h).also { with.getPixels(it, 0, w, 0, 0, w, h) }
            val two = IntArray(w * h).also { without.getPixels(it, 0, w, 0, 0, w, h) }
            val moved = one.indices.firstOrNull { i -> one[i] != two[i] && places.none { it.contains(androidx.compose.ui.geometry.Offset(i % w + 0.5f, i / w + 0.5f)) } }
            if (moved != null) wrong += "$size, $at: another picture at ${moved % w}, ${moved / w}"
        } }
        assertTrue("${wrong.size}\n" + wrong.take(40).joinToString("\n"), wrong.isEmpty())
    }

    /**
     * The keyboard never changes its height while somebody types, and a button never moves between its key and the bar: with Shift off, on and as
     * caps lock, with "Select" on and off, and on every layer but the number pad, in every size and with all letter layouts.
     */
    @Config(qualifiers = "w1280dp-h720dp-land-mdpi")
    @Test fun theKeyboardKeepsItsHeightAndItsButtonsTheirPlace() {
        val kb = Kb().apply { enter = EnterInfo("Search", Ic.Search, null); emojiGroups = emoji() }
        val wrong = mutableListOf<String>()
        var looked = 0
        fun high() = rule.onNode(androidx.compose.ui.test.hasTestTag("keyboard")).fetchSemanticsNode().boundsInRoot.height
        everyKeyboard(kb) { size, _ -> for (layout in LetterLayout.entries) {
            kb.layout = layout; kb.shift = ShiftState.OFF; kb.selecting = false
            val heights = mutableMapOf<String, Float>()
            fun states(name: String, all: List<Pair<String, () -> Unit>>) {
                val said = all.map { (state, go) -> go(); kb.clampFocus(); rule.waitForIdle(); looked++; heights["$name $state"] = high(); state to badges().map { it.first to it.second }.toSet() }
                for ((state, b) in said) if (b != said.first().second) wrong += "$size, $layout, $name: ${said.first().first} ${said.first().second.map { it.first }}, $state ${b.map { it.first }}"
            }
            kb.layer = Layer.LETTERS; kb.clips = null; kb.row = 2; kb.col = 2
            states("letters", ShiftState.entries.map { it.name to { kb.shift = it } })
            kb.shift = ShiftState.OFF
            for (c in listOf(null, entries)) {
                kb.layer = Layer.EDIT; kb.clips = c; kb.row = 2; kb.col = 2
                states("edit tools ${c?.size}", listOf(false, true).map { "selecting $it" to { kb.selecting = it } })
                kb.selecting = false
            }
            kb.clips = null
            for (l in listOf(Layer.SYMBOLS, Layer.MORE, Layer.EMOJI)) { kb.layer = l; kb.row = 2; kb.col = 2; states(l.name, listOf("" to {})) }
            // the entries of the clipboard have a row of their own on a narrow screen: those tools count for themselves
            val typing = heights.filterKeys { "edit tools 3" !in it }
            if (typing.values.distinct().size > 1) wrong += "$size, $layout: $typing"
            if (heights.filterKeys { "edit tools 3" in it }.values.distinct().size > 1) wrong += "$size, $layout: $heights"
        } }
        println("HEIGHTS looked at $looked keyboards")
        assertTrue("${wrong.size}\n" + wrong.take(40).joinToString("\n"), wrong.isEmpty())
    }

    /** A comma and a point stand in the middle of their keys by what is drawn of them. */
    @Config(qualifiers = "w1280dp-h720dp-land-mdpi")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test fun commaAndPointStandInTheMiddle() {
        val kb = Kb().apply { enter = EnterInfo("Search", Ic.Search, null); showHints = false }
        val wrong = mutableListOf<String>()
        fun node(label: String) = rule.onAllNodes(androidx.compose.ui.test.hasText(label), useUnmergedTree = true).fetchSemanticsNodes().singleOrNull { texts(it) == listOf(label) }?.boundsInRoot
        everyKeyboard(kb) { size, _ -> if (kb.look.confirmRight) return@everyKeyboard
            for ((layer, mates) in listOf(Layer.LETTERS to ("?123" to "?123"), Layer.SYMBOLS to ("ABC" to "ABC"), Layer.MORE to ("ABC" to "ABC"), Layer.NUMBERS to ("5" to "0"))) {
                kb.layer = layer; kb.row = 1; kb.col = 1; kb.clampFocus(); rule.waitForIdle()
                val picture = drawn()
                for ((sign, mate) in listOf("," to mates.first, "." to mates.second)) {
                    val at = node(sign) ?: continue
                    val middle = node(mate)?.center?.y ?: continue
                    val (l, r) = at.left.toInt() - 2 to at.right.toInt() + 2
                    val ground = picture.getPixel(l, middle.toInt())
                    fun far(a: Int) = listOf(0, 8, 16).maxOf { Math.abs((a shr it and 255) - (ground shr it and 255)) }
                    val rows = (middle.toInt() - 14..middle.toInt() + 14).filter { y -> (l..r).any { far(picture.getPixel(it, y)) > 60 } }
                    if (rows.isEmpty()) wrong += "$size $layer: no $sign" else {
                        val ink = (rows.first() + rows.last() + 1) / 2f
                        if (Math.abs(ink - middle) > 1.1f) wrong += "$size $layer: $sign at $ink, the middle is $middle"
                    }
                }
            }
        }
        assertTrue("${wrong.size}\n" + wrong.take(40).joinToString("\n"), wrong.isEmpty())
    }
}
