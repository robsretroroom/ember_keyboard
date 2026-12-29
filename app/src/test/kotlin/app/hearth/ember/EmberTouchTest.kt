package app.hearth.ember

import android.content.ComponentName
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import app.hearth.ember.firelight.FireControllerMode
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
        assertEquals("B", resolveLook(p).letter(Pad.CONFIRM))
        assertTrue(!p.hearthSetsLetter)
        p.hearthLetter = "A"
        assertTrue(p.hearthSetsLetter)
        assertEquals("A", resolveLook(p).letter(Pad.CONFIRM))
        assertEquals("X", resolveLook(p).letter(Pad.X))
        // Hearth's layout off: Ember's own again
        p.hearthLayout = false
        assertEquals("A", resolveLook(p).letter(Pad.CONFIRM))
        assertEquals("B", resolveLook(p).letter(Pad.BACK))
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
        a.runSetupAgain()
        assertEquals(SetupStep.WELCOME, a.step)
        a.back()
        assertNull(a.step)
        a.runSetupAgain()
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
}
