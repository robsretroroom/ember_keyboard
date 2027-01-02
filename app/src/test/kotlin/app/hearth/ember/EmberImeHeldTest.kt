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
    @get:org.junit.Rule(order = -1) val quick = QuickClock()
    @get:org.junit.Rule(order = -2) val fresh = FreshFrames()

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

    private fun pass(ms: Long) = Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))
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
        pass(1000)
        assertFalse("the app must hear that the D-pad was let go", motion(hatY = 0f))
        pass(1000)
        assertEquals(at, place())
    }

    @Test fun aPressInEmberMovesOnceAndStaysWithEmber() {
        val at = place()
        pass(1000)
        assertTrue("the press is Ember's alone", motion(hatY = 1f))
        assertNotEquals(at, place())
        val moved = place()
        pass(100)
        motion(hatY = 0f)
        pass(2000)
        assertEquals("nothing moves after it was let go", moved, place())
    }

    @Test fun holdingRepeatsUntilItIsLetGo() {
        pass(1000)
        val seen = mutableSetOf(place())
        for (x in listOf(false, true)) {
            seen.clear()
            if (x) motion(x = 1f) else motion(hatY = 1f)
            repeat(20) { pass(50); seen += place() }
            assertTrue("holding goes on moving: $seen", seen.size > 2)
            motion()
            val end = place()
            pass(2000)
            assertEquals(end, place())
        }
    }

    @Test fun aDirectionStillHeldWhenEmberOpensDoesNotMoveIt() {
        val at = place()
        pass(100)
        assertTrue(motion(hatY = 1f))
        pass(2000)
        motion(hatY = 1f, x = 0.1f)
        pass(1000)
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
        pass(1000)
        assertTrue(key(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN, before, 8, KeyEvent.FLAG_FALLBACK))
        motion(hatY = 1f)
        pass(1000)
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
        pass(1000)
        motion(hatY = 1f); motion()
        ime.onWindowShown()
        val at = place()
        pass(50)
        motion(hatY = 1f)
        pass(1000)
        assertEquals(at, place())
        motion()
    }

    // ---- 0.3.0-rc23: L1 turns the pages of the symbols

    private fun press(code: Int, held: Int = 0) {
        val at = SystemClock.uptimeMillis()
        key(KeyEvent.ACTION_DOWN, code, at)
        for (i in 1..held) { pass(50); key(KeyEvent.ACTION_DOWN, code, at, i) }
        key(KeyEvent.ACTION_UP, code, at)
    }
    private val l1 = KeyEvent.KEYCODE_BUTTON_L1
    /** The middle of the key at [col] of [row], as a part of the row's width. */
    private fun middle(layer: Layer, row: Int, col: Int): Float {
        val keys = Kb().apply { this.layer = layer }.rows()[row]
        return (keys.take(col).sumOf { it.w.toDouble() } + keys[col].w / 2).toFloat() / keys.sumOf { it.w.toDouble() }.toFloat()
    }

    /** There and back from every key of both pages: the same row, the nearest key, and back on the very key. */
    @Test fun l1TurnsThePageOfTheSymbolsFromEveryKey() {
        for (from in listOf(Layer.SYMBOLS, Layer.MORE)) {
            val to = if (from == Layer.SYMBOLS) Layer.MORE else Layer.SYMBOLS
            val rows = Kb().apply { layer = from }.rows()
            for (r in rows.indices) for (c in rows[r].indices) if (rows[r][c].act != null) {
                kb.layer = from; kb.row = r; kb.col = c
                press(l1)
                val what = "$from row $r, ${rows[r][c].label.ifEmpty { rows[r][c].description }}"
                assertEquals(what, to, kb.layer)
                assertEquals("$what: the same row", r, kb.row)
                val x = middle(from, r, c)
                val other = kb.rows()[r]
                assertTrue("$what: on a real key", other[kb.col].act != null)
                val best = other.indices.filter { other[it].act != null }.minOf { Math.abs(middle(to, r, it) - x) }
                assertEquals("$what: the nearest key", best, Math.abs(middle(to, r, kb.col) - x), 0.0001f)
                press(l1)
                assertEquals("$what: back", Triple(from, r, c), Triple(kb.layer, kb.row, kb.col))
            }
        }
    }

    /** After a move on the other page the focus stays near the new place, not the old one. */
    @Test fun l1AfterAMoveGoesFromTheNewPlace() {
        kb.layer = Layer.SYMBOLS; kb.row = 1; kb.col = 2
        press(l1)
        kb.move(1, 0); kb.move(1, 0)
        press(l1)
        assertEquals(Triple(Layer.SYMBOLS, 1, 4), Triple(kb.layer, kb.row, kb.col))
    }

    @Test fun l1TwiceQuicklyTurnsTwiceAndHeldItTurnsOnce() {
        for (shift in ShiftState.entries) {
            kb.layer = Layer.SYMBOLS; kb.shift = shift; kb.row = 1; kb.col = 3
            press(l1); pass(60); press(l1)
            assertEquals("twice quickly: there and back", Layer.SYMBOLS, kb.layer)
            assertEquals("no lock, and Shift stays as it was", shift, kb.shift)
            pass(1000)
            press(l1, held = 30)
            assertEquals("held down it turns once", Layer.MORE, kb.layer)
            assertEquals(shift, kb.shift)
            // by finger: the hint does what the button does
            ime.pad(Pad.L1)
            assertEquals(Layer.SYMBOLS, kb.layer)
            assertEquals(shift, kb.shift)
        }
    }

    /** L1 stays as it was on the number pad, in the emoji and in the edit tools, and R1 still opens the letters from both pages. */
    @Test fun l1ChangesNothingElsewhere() {
        for (layer in listOf(Layer.NUMBERS, Layer.EMOJI, Layer.EDIT, Layer.LETTERS)) {
            kb.layer = layer
            press(l1)
            assertEquals(layer, kb.layer)
        }
    }

    /** The keys "More" and "?123" still put the focus on the key that leads back. */
    @Test fun theKeysThatTurnThePageLeadBack() {
        kb.layer = Layer.SYMBOLS; kb.row = 1; kb.col = 3
        kb.turnPage(Layer.MORE)
        assertEquals(Act.Symbols, kb.focused()?.act)
        kb.turnPage(Layer.SYMBOLS)
        assertEquals(Act.MoreSymbols, kb.focused()?.act)
        press(l1)
        assertEquals("L1 from there", 4, kb.row)
    }

    /** A text field for Ember to type into; what it is told goes into [sent]. Without one the keys do nothing. */
    private fun connect(sent: MutableList<String>) {
        val connection = java.lang.reflect.Proxy.newProxyInstance(javaClass.classLoader, arrayOf(android.view.inputmethod.InputConnection::class.java)) { _, method, args ->
            if (!method.name.startsWith("get")) sent += method.name + args.orEmpty().map { a -> if (a is KeyEvent) "${a.action} ${a.keyCode} ${a.metaState}" else "$a" }
            when (method.returnType) { Boolean::class.javaPrimitiveType -> true; Int::class.javaPrimitiveType -> 0; else -> null }
        }
        InputMethodService::class.java.getDeclaredField("mInputConnection").apply { isAccessible = true }.set(ime, connection)
    }

    /** Every button that says what a key does, does what that key does: the same words sent to the app, and the same layer, Shift and selection after it. */
    @Test fun everyButtonDoesWhatItsKeyDoes() {
        val sent = mutableListOf<String>()
        connect(sent)
        var compared = 0
        for (layer in Layer.entries) for (shift in listOf(ShiftState.OFF, ShiftState.LOCK)) for (said in Kb().says(layer, false)) {
            val act = said.act ?: continue
            fun from(what: () -> Unit): List<Any> {
                pass(1000)
                sent.clear()
                kb.accents = null; kb.layer = layer; kb.shift = shift; kb.selecting = false; kb.row = 1; kb.col = 1
                what()
                return listOf(sent.toList(), kb.layer, kb.shift, kb.selecting)
            }
            val rows = Kb().apply { this.layer = layer }.rows()
            val r = rows.indexOfFirst { row -> row.any { it.act == act } }
            val button = from { ime.pad(said.pad) }
            val key = if (r >= 0) from { ime.tapKey(r, rows[r].indexOfFirst { it.act == act }) } else from { ime.perform(act) }
            assertEquals("$layer $shift ${said.pad} ${said.label}", key, button)
            assertTrue("$layer ${said.pad} does something", button != listOf(emptyList<String>(), layer, shift, false))
            compared++
        }
        assertTrue("$compared", compared > 60)
    }

    // ---- 0.3.0-rc24: the stick never moves on by itself

    private fun stick(x: Float, y: Float = 0f): Boolean {
        val now = SystemClock.uptimeMillis()
        val p = arrayOf(MotionEvent.PointerProperties().apply { id = 0 })
        val c = arrayOf(MotionEvent.PointerCoords().apply { setAxisValue(MotionEvent.AXIS_X, x); setAxisValue(MotionEvent.AXIS_Y, y) })
        return ime.onGenericMotionEvent(MotionEvent.obtain(now, now, MotionEvent.ACTION_MOVE, 1, p, c, 0, 0, 1f, 1f, 1, 0, InputDevice.SOURCE_JOYSTICK, 0))
    }
    /** How often the focus moves in [ms]. */
    private fun moves(ms: Long): Int { var n = 0; var at = place(); repeat((ms / 10).toInt()) { pass(10); if (place() != at) { n++; at = place() } }; return n }
    private val right = KeyEvent.KEYCODE_DPAD_RIGHT
    private fun now() = SystemClock.uptimeMillis()

    /** Android makes D-pad presses from the stick for an app that left it alone, and their release has another downTime than the press. */
    @Test fun aPressMadeFromTheStickEndsWithTheStick() {
        pass(1000)
        val made = KeyEvent.FLAG_FALLBACK
        // let go: the release alone, the stick at rest alone, both in either order
        for (way in listOf("release", "rest", "release, rest", "rest, release")) {
            kb.focusLetter("g")
            key(KeyEvent.ACTION_DOWN, right, now(), 0, made)
            assertTrue("$way: held, it goes on", moves(1000) > 2)
            for (step in way.split(", ")) if (step == "release") key(KeyEvent.ACTION_UP, right, now(), 0, made) else assertFalse("$way: the app hears that the stick is at rest", stick(0f))
            assertEquals("$way: nothing moves after it", 0, moves(5000))
        }
        // the stick itself comes to Ember meanwhile: it takes over, and the release of the made press doesn't stop it
        val at = now()
        key(KeyEvent.ACTION_DOWN, right, at, 0, made); stick(1f); key(KeyEvent.ACTION_UP, right, at, 0, made)
        assertTrue("the stick is still held", moves(1000) > 2)
        stick(0f)
        assertEquals(0, moves(5000))
    }

    /** A real D-pad press goes on until it is let go, also while the stick beside it is at rest and trembles. */
    @Test fun theDpadIsNotStoppedByTheStick() {
        pass(1000)
        val at = now()
        key(KeyEvent.ACTION_DOWN, right, at); stick(0.05f); stick(0f)
        assertTrue(moves(1000) > 2)
        key(KeyEvent.ACTION_UP, right, at)
        assertEquals(0, moves(5000))
        // pressed while the stick is held too, and let go first
        stick(0f, 1f); pass(100)
        val then = now()
        key(KeyEvent.ACTION_DOWN, right, then); pass(100); key(KeyEvent.ACTION_UP, right, then)
        stick(0f)
        assertEquals(0, moves(5000))
    }

    /** Held near a diagonal the stick trembles: it keeps its direction and its pace. A clear turn still changes the direction at once. */
    @Test fun theStickKeepsItsDirectionOnTheDiagonal() {
        pass(1000)
        for ((sx, sy) in listOf(1f to 1f, -1f to 1f, 1f to -1f, -1f to -1f)) {
            kb.focusLetter("g")
            stick(sx * 0.72f); val steady = moves(1000); stick(0f); pass(500)
            kb.focusLetter("g")
            var n = 0; var at = place()
            repeat(125) { i -> stick(sx * (0.72f + (i % 3 - 1) * 0.04f), sy * (0.72f - (i % 2) * 0.04f)); pass(8); if (place() != at) { n++; at = place() } }
            stick(0f); pass(500)
            assertTrue("$sx $sy: $n moves, held straight $steady", n in 2..steady + 2)
        }
        kb.focusLetter("g")
        stick(1f); pass(20)
        val row = kb.row
        stick(0.3f, 0.9f)
        assertEquals("a clear turn moves down at once", row + 1, kb.row)
        stick(0f)
    }

    /**
     * Android switches between light and dark while someone types: the keyboard follows at once, and its layer, focus, Shift, selecting and the accents
     * stay, also when Android opens it again in the same field. Another field starts afresh.
     */
    @Test fun androidSwitchesBetweenLightAndDark() {
        val prefs = Prefs(ime)
        val field = android.view.inputmethod.EditorInfo().apply { packageName = "app.one"; fieldId = 7; inputType = android.text.InputType.TYPE_CLASS_TEXT }
        fun config(night: Boolean) = android.content.res.Configuration(ime.resources.configuration).apply {
            uiMode = uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK.inv() or if (night) android.content.res.Configuration.UI_MODE_NIGHT_YES else android.content.res.Configuration.UI_MODE_NIGHT_NO
        }
        fun switch(night: Boolean) {
            val c = config(night)
            @Suppress("DEPRECATION") ime.resources.updateConfiguration(c, ime.resources.displayMetrics)
            ime.onConfigurationChanged(c)
        }
        fun state() = listOf(kb.layer, kb.row, kb.col, kb.shift, kb.selecting, kb.accents, kb.accentIndex, kb.touch, kb.narrow)
        val hearths = palette(ThemeMode.AMOLED, 4)
        try {
            switch(true)
            for (hearth in listOf(false, true)) for (saved in 0..3) for (layer in listOf(Layer.LETTERS, Layer.SYMBOLS, Layer.EDIT)) {
                prefs.themeIndex = saved; prefs.matchHearth = hearth; prefs.hearthLook = if (hearth) HearthLook(hearths, "amoled", "Pink").save() else ""
                pass(5000)
                ime.onStartInputView(field, false)
                kb.layer = layer; kb.row = 1; kb.col = 2; kb.clampFocus()
                if (layer == Layer.LETTERS) { kb.shift = ShiftState.LOCK; kb.accents = listOf("ä", "à"); kb.accentIndex = 1 }
                if (layer == Layer.EDIT) kb.selecting = true
                val before = state()
                for (night in listOf(false, true)) {
                    switch(night)
                    val at = "theme $saved, $layer, night $night, Hearth $hearth"
                    assertEquals(at, if (hearth) hearths else palette(ThemeMode.entries[saved].shown(night), prefs.accent), kb.look.pal)
                    assertEquals(at, before, state())
                    // as Android 8 to 11 do, and when the app behind starts again
                    ime.onStartInputView(field, false)
                    assertEquals("$at, opened again", before, state())
                }
                // another field, or the same one later, starts as always
                switch(false)
                ime.onStartInputView(android.view.inputmethod.EditorInfo().apply { packageName = "app.one"; fieldId = 8; inputType = field.inputType }, false)
                assertEquals(Layer.LETTERS, kb.layer); assertEquals(null, kb.accents); assertFalse(kb.selecting)
                kb.layer = Layer.EDIT
                switch(true); pass(3000)
                ime.onStartInputView(field, false)
                assertEquals(Layer.LETTERS, kb.layer)
            }
        } finally { prefs.themeIndex = 1; prefs.matchHearth = false; prefs.hearthLook = "" }
    }

    // ---- 0.3.0-rc32: one press of B does one thing

    private val b = KeyEvent.KEYCODE_BUTTON_B
    /** How often Ember closes its keyboard during [what]. */
    private fun closes(what: () -> Unit): Int { var n = 0; ime.hidden = { n++ }; try { what() } finally { ime.hidden = null }; return n }

    @Test fun bInTheEditToolsOnlyGoesBackToTheLetters() {
        connect(mutableListOf())
        for (held in listOf(0, 5)) {
            kb.layer = Layer.EDIT; kb.row = 1; kb.col = 4
            assertEquals("the keyboard stays", 0, closes { press(b, held) })
            assertEquals(Layer.LETTERS, kb.layer)
            assertEquals("the next press closes it, once", 1, closes { press(b, held) })
        }
        // from an entry of the clipboard: to the tools, to the letters, away
        kb.clips = listOf("one  \u00B7  2 min"); kb.layer = Layer.EDIT; kb.row = 0
        kb.col = kb.rows()[0].indexOfFirst { it.act is Act.Clip }
        assertEquals(0, closes { press(b) }); assertEquals(Layer.EDIT, kb.layer); assertTrue(kb.focused()?.act !is Act.Clip)
        assertEquals(0, closes { press(b) }); assertEquals(Layer.LETTERS, kb.layer)
        assertEquals(1, closes { press(b) })
    }

    @Test fun bClosesTheAccentsFirst() {
        kb.layer = Layer.LETTERS; kb.accents = listOf("\u00E4", "\u00E0")
        assertEquals(0, closes { press(b) }); assertEquals(null, kb.accents)
        assertEquals(1, closes { press(b) })
    }

    /** Down elsewhere and up here, or cancelled by Android: nothing closes, and the next press counts as always. */
    @Test fun bFromAnotherAppOrCancelledClosesNothing() {
        for (layer in listOf(Layer.LETTERS, Layer.SYMBOLS, Layer.EMOJI, Layer.NUMBERS, Layer.EDIT)) {
            kb.layer = layer; kb.row = 0; kb.col = 1
            val at = SystemClock.uptimeMillis()
            assertEquals("$layer", 0, closes { assertFalse("the app gets what it began", key(KeyEvent.ACTION_UP, b, at - 500)) })
            assertEquals(layer, kb.layer)
            if (layer == Layer.EDIT) continue
            assertEquals("$layer, cancelled", 0, closes { key(KeyEvent.ACTION_DOWN, b, at); key(KeyEvent.ACTION_UP, b, at, flags = KeyEvent.FLAG_CANCELED) })
            assertEquals("$layer, a real press", 1, closes { press(b) })
        }
    }

    // ---- 0.3.0-rc32, the second build: one push of the stick is one move, however Android bundles its movements

    /** One moment of the stick or of the D-pad as a hat. */
    private data class At(val x: Float = 0f, val y: Float = 0f, val hatX: Float = 0f, val hatY: Float = 0f)
    private val zero = At()

    /** What Android does with a movement, from its own source (ViewRootImpl, SyntheticJoystickHandler): the keyboard first; what it leaves alone becomes D-pad presses, read from every moment inside. */
    private inner class Android {
        private val states = mutableMapOf<Int, Int>()
        private fun send(action: Int, axis: Int, state: Int, time: Long) {
            val x = axis == MotionEvent.AXIS_X || axis == MotionEvent.AXIS_HAT_X
            val code = if (x) (if (state < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT) else if (state < 0) KeyEvent.KEYCODE_DPAD_UP else KeyEvent.KEYCODE_DPAD_DOWN
            val e = KeyEvent(time, time, action, code, 0, 0, 1, 0, KeyEvent.FLAG_FALLBACK, InputDevice.SOURCE_JOYSTICK)
            if (action == KeyEvent.ACTION_DOWN) ime.onKeyDown(code, e) else ime.onKeyUp(code, e)
        }
        /** The moments of one event, 8 milliseconds apart, the last one now. True: Ember kept it. */
        fun event(moments: List<At>): Boolean {
            val end = now()
            val times = moments.indices.map { end - (moments.lastIndex - it) * 8L }
            fun coords(a: At) = arrayOf(MotionEvent.PointerCoords().apply { setAxisValue(MotionEvent.AXIS_X, a.x); setAxisValue(MotionEvent.AXIS_Y, a.y); setAxisValue(MotionEvent.AXIS_HAT_X, a.hatX); setAxisValue(MotionEvent.AXIS_HAT_Y, a.hatY) })
            val e = MotionEvent.obtain(times[0], times[0], MotionEvent.ACTION_MOVE, 1, arrayOf(MotionEvent.PointerProperties().apply { id = 0 }), coords(moments[0]), 0, 0, 1f, 1f, 1, 0, InputDevice.SOURCE_JOYSTICK, 0)
            for (i in 1..moments.lastIndex) e.addBatch(times[i], coords(moments[i]), 0)
            assertEquals("bundled", moments.size - 1, e.historySize)
            val kept = ime.onGenericMotionEvent(e)
            if (kept) { for ((axis, state) in states) if (state != 0) send(KeyEvent.ACTION_UP, axis, state, end); states.clear() }
            else for ((i, m) in moments.withIndex()) for ((axis, v) in listOf(MotionEvent.AXIS_X to m.x, MotionEvent.AXIS_Y to m.y, MotionEvent.AXIS_HAT_X to m.hatX, MotionEvent.AXIS_HAT_Y to m.hatY)) {
                val old = states[axis] ?: 0
                val new = if (v >= 0.5f) 1 else if (v <= -0.5f) -1 else 0
                if (old == new) continue
                if (old != 0) send(KeyEvent.ACTION_UP, axis, old, times[i])
                if (new != 0) send(KeyEvent.ACTION_DOWN, axis, new, times[i])
                states[axis] = new
            }
            return kept
        }
    }
    /** How often the focus moves during [what]. */
    private fun steps(what: () -> Unit): Int { val seen = mutableListOf(place()); val end = { if (place() != seen.last()) seen += place() }; during = end; try { what(); end() } finally { during = {} }; return seen.size - 1 }
    private var during = {}

    @Test fun aBundledReleaseMovesNothing() {
        pass(1000)
        for (push in listOf(At(x = 1f), At(x = -1f), At(y = 1f), At(hatX = 1f), At(hatY = 1f))) {
            val android = Android()
            kb.focusLetter("g")
            fun part(f: Float) = At(push.x * f, push.y * f, push.hatX, push.hatY)
            assertEquals("$push: the push moves once", 1, steps { android.event(listOf(zero)); pass(16); during(); android.event(listOf(push)); during() })
            pass(60); android.event(listOf(push)); pass(40)
            assertEquals("$push: let go, all in one event", 0, steps { android.event(listOf(push, part(0.8f), part(0.4f), zero)); during(); pass(2000) })
        }
    }

    /** Pushed and let go within one event: that is one move too. */
    @Test fun aBundledFlickMovesOnce() {
        pass(1000)
        for (push in listOf(At(x = 1f), At(x = -1f), At(y = 1f), At(hatX = 1f), At(hatY = 1f))) {
            kb.focusLetter("g")
            assertEquals("$push", 1, steps { Android().event(listOf(zero, push, push, zero)); during(); pass(2000) })
        }
    }

    /** Forty pushes there and back, bundled at random: forty moves. */
    @Test fun everyPushIsOneMoveHoweverItIsBundled() {
        pass(1000)
        val chance = java.util.Random(7)
        for (most in 1..8) {
            val android = Android()
            kb.focusLetter("g")
            val n = steps {
                repeat(40) { i ->
                    val s = if (i % 2 == 0) 1f else -1f
                    val way = listOf(0f, 0.3f, 0.7f, 1f, 1f, 1f, 1f, 1f, 0.9f, 0.55f, 0.3f, 0.1f, 0f).map { At(x = it * s) }.toMutableList()
                    while (way.isNotEmpty()) { val part = way.take(1 + chance.nextInt(most)); repeat(part.size) { way.removeAt(0) }; pass(8L * part.size); android.event(part); during() }
                    pass(200); during()
                }
            }
            assertEquals("up to $most in one event", 40, n)
        }
    }

    /** What was held before Ember opened belongs to the app: it hears the release, and Ember doesn't move. */
    @Test fun aBundledReleaseOfAnOldPushReachesTheApp() {
        for (tilt in listOf(0.55f, 0.4f, 0.3f, 0.1f)) {
        ime.onWindowShown()
        val android = Android()
        assertEquals("$tilt", 0, steps {
            android.event(listOf(At(x = 1f))); during(); pass(400); android.event(listOf(At(x = 1f))); during(); pass(50)
            assertFalse("the app hears it", android.event(listOf(At(x = 1f), At(x = tilt), zero))); during(); pass(2000)
        })
        assertEquals("the next push is Ember's", 1, steps { android.event(listOf(At(x = 1f))); during(); pass(50); android.event(listOf(zero)); pass(1000) })
        }
    }

    @Test fun withTheStickOffABundledPushMovesNothing() {
        val prefs = Prefs(ime)
        prefs.stickMoves = false
        try { pass(1000); assertEquals(0, steps { val a = Android(); a.event(listOf(At(x = 1f))); during(); pass(50); a.event(listOf(At(x = 1f), zero)); during(); pass(1000) }) } finally { prefs.stickMoves = true }
    }
}
