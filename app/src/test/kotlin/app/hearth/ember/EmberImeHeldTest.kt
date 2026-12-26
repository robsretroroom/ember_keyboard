package app.hearth.ember

import android.inputmethodservice.InputMethodService
import android.os.Looper
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.time.Duration

/** What Ember does with buttons, the D-pad (a hat, as on the Retroid) and the stick: pressed before it opened, and while it is open. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class EmberImeHeldTest {
    private lateinit var ime: EmberIme
    private lateinit var kb: Kb

    @Before fun open() {
        ime = Robolectric.buildService(EmberIme::class.java).create().get()
        kb = EmberIme::class.java.getDeclaredField("kb").apply { isAccessible = true }.get(ime) as Kb
        // on the screen, without Android's window around it
        InputMethodService::class.java.getDeclaredField("mDecorViewVisible").apply { isAccessible = true }.setBoolean(ime, true)
        assertTrue(ime.isInputViewShown)
        ime.onWindowShown()
    }

    private fun wait(ms: Long) = Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))
    private fun place() = kb.row to kb.col

    /** Sends a motion event; true: Ember kept it, false: the app gets it too. */
    private fun motion(hatY: Float = 0f, x: Float = 0f): Boolean {
        val now = SystemClock.uptimeMillis()
        val p = arrayOf(MotionEvent.PointerProperties().apply { id = 0 })
        val c = arrayOf(MotionEvent.PointerCoords().apply { setAxisValue(MotionEvent.AXIS_HAT_Y, hatY); setAxisValue(MotionEvent.AXIS_X, x) })
        return ime.onGenericMotionEvent(MotionEvent.obtain(now, now, MotionEvent.ACTION_MOVE, 1, p, c, 0, 0, 1f, 1f, 1, 0, InputDevice.SOURCE_JOYSTICK, 0))
    }

    private fun key(action: Int, code: Int, down: Long, repeat: Int = 0, flags: Int = 0): Boolean {
        val e = KeyEvent(down, SystemClock.uptimeMillis(), action, code, repeat, 0, 1, 0, flags, InputDevice.SOURCE_GAMEPAD)
        return if (action == KeyEvent.ACTION_DOWN) ime.onKeyDown(code, e) else ime.onKeyUp(code, e)
    }

    @Test fun releaseOfAnOldPressReachesTheApp() {
        val at = place()
        wait(1000)
        assertFalse("the app must hear that the D-pad was let go", motion(hatY = 0f))
        wait(1000)
        assertEquals(at, place())
    }

    @Test fun aPressInEmberMovesOnceAndStaysWithEmber() {
        val at = place()
        wait(1000)
        assertTrue("the press is Ember's alone", motion(hatY = 1f))
        assertNotEquals(at, place())
        val moved = place()
        wait(100)
        motion(hatY = 0f)
        wait(2000)
        assertEquals("nothing moves after it was let go", moved, place())
    }

    @Test fun holdingRepeatsUntilItIsLetGo() {
        wait(1000)
        val seen = mutableSetOf(place())
        for (x in listOf(false, true)) {
            seen.clear()
            if (x) motion(x = 1f) else motion(hatY = 1f)
            repeat(20) { wait(50); seen += place() }
            assertTrue("holding goes on moving: $seen", seen.size > 2)
            motion()
            val end = place()
            wait(2000)
            assertEquals(end, place())
        }
    }

    @Test fun aDirectionStillHeldWhenEmberOpensDoesNotMoveIt() {
        val at = place()
        wait(100)
        assertTrue(motion(hatY = 1f))
        wait(2000)
        motion(hatY = 1f, x = 0.1f)
        wait(1000)
        assertEquals(at, place())
        assertFalse(motion(hatY = 0f))
        // let go once: the next press is a new one, however soon
        motion(hatY = 1f)
        assertNotEquals(at, place())
        motion()
    }

    @Test fun androidsRepeatsGiveAnOldDirectionAway() {
        val at = place()
        val before = SystemClock.uptimeMillis() - 500
        wait(1000)
        assertTrue(key(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN, before, 8, KeyEvent.FLAG_FALLBACK))
        motion(hatY = 1f)
        wait(1000)
        assertEquals(at, place())
        assertFalse(motion(hatY = 0f))
        // a last repeat that was still on its way does not block the next press
        key(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN, before, 9, KeyEvent.FLAG_FALLBACK)
        motion(hatY = 1f)
        assertNotEquals(at, place())
        motion()
    }

    @Test fun aButtonFromBeforeStaysTheAppsAndANewOneIsEmbers() {
        val before = SystemClock.uptimeMillis() - 500
        for (code in listOf(KeyEvent.KEYCODE_BUTTON_X, KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_DOWN)) {
            val at = place()
            assertTrue("its repeats go nowhere", key(KeyEvent.ACTION_DOWN, code, before, 3))
            assertEquals(at, place())
            assertFalse("its release is the app's", key(KeyEvent.ACTION_UP, code, before))
        }
        val now = SystemClock.uptimeMillis()
        val at = place()
        assertTrue(key(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN, now))
        assertNotEquals(at, place())
        assertTrue("its release is Ember's", key(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_DOWN, now))
    }

    /** Opening again asks anew: what was let go last time doesn't count. */
    @Test fun everyOpeningStartsAfresh() {
        wait(1000)
        motion(hatY = 1f); motion()
        ime.onWindowShown()
        val at = place()
        wait(50)
        motion(hatY = 1f)
        wait(1000)
        assertEquals(at, place())
        motion()
    }
}
