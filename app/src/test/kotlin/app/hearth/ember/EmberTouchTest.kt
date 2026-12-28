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

/** What a finger does where the hints are hidden: the clipboard's X, closing the accents, and the setup without a controller. */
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
}
