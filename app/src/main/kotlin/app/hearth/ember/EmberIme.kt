package app.hearth.ember

import android.content.res.Configuration
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.InputType
import android.view.HapticFeedbackConstants
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import kotlin.math.abs

/**
 * Ember, the keyboard. A controller drives a focus over the keys; touch works too.
 * While the keyboard is open it keeps every controller button to itself, so the app behind it does not move.
 */
class EmberIme : InputMethodService(), LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedState = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedState.savedStateRegistry

    private lateinit var prefs: Prefs
    private val kb = Kb()
    private var view: View? = null
    private val handler = Handler(Looper.getMainLooper())

    /**
     * Buttons whose press Ember took, with the press time, so their release is taken too, even after the keyboard
     * has closed. Without this the app underneath would get the release of B or Start and go back or act on it.
     */
    private val taken = HashMap<Int, Long>()
    private var lastShiftAt = 0L
    private var sawTriggerKeys = false

    override fun onCreate() {
        super.onCreate()
        savedState.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        prefs = Prefs(this)
        HearthTheme.addListener(hearthChanged)
    }

    private val hearthChanged: () -> Unit = { kb.look = resolveLook(prefs) }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // Android may have switched between light and dark
        if (isInputViewShown && (prefs.matchHearth || prefs.hearthLayout)) HearthTheme.refresh(this, prefs)
    }

    override fun onCreateInputView(): View {
        window.window?.decorView?.let { d ->
            d.setViewTreeLifecycleOwner(this)
            d.setViewTreeViewModelStoreOwner(this)
            d.setViewTreeSavedStateRegistryOwner(this)
        }
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        val v = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@EmberIme)
            setViewTreeViewModelStoreOwner(this@EmberIme)
            setViewTreeSavedStateRegistryOwner(this@EmberIme)
            setContent { KeyboardView(kb, onKey = { r, c -> kb.row = r; kb.col = c; kb.focused()?.act?.let(::perform) }, onHint = ::pad) }
        }
        view = v
        return v
    }

    // Show the keys even when Android thinks a hardware keyboard is there (some handhelds report their buttons as one),
    // and never switch to the full-screen text box in landscape: the field stays visible above the keys.
    override fun onEvaluateInputViewShown(): Boolean = true
    override fun onEvaluateFullscreenMode(): Boolean = false
    override fun onShowInputRequested(flags: Int, configChange: Boolean): Boolean = true

    override fun onStartInputView(info: EditorInfo, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        kb.look = resolveLook(prefs)
        if (prefs.matchHearth || prefs.hearthLayout) HearthTheme.show(this, this, prefs)
        kb.triggersCursor = prefs.triggersCursor
        kb.keySize = prefs.keySize
        kb.showHints = prefs.showHints
        readField(info)
        if (!restarting) {
            kb.selecting = false
            val cls = info.inputType and InputType.TYPE_MASK_CLASS
            kb.layer = if (cls == InputType.TYPE_CLASS_NUMBER || cls == InputType.TYPE_CLASS_PHONE) Layer.SYMBOLS else Layer.LETTERS
            kb.shift = ShiftState.OFF
            val last = prefs.lastKey.split(":").mapNotNull { it.toIntOrNull() }
            if (prefs.startLastKey && last.size == 2 && kb.layer == Layer.LETTERS) { kb.row = last[0]; kb.col = last[1]; kb.clampFocus() }
            else if (kb.layer == Layer.LETTERS) kb.focusLetter("g")
            else { kb.row = 1; kb.col = 4; kb.clampFocus() }
        }
        updateAutoCaps()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        stopStick()
        HearthTheme.hide(this, this)
        // only for "Start on the last key used", and never from a password field: the key could be its last character
        if (prefs.startLastKey && kb.layer == Layer.LETTERS && !kb.password) prefs.lastKey = "${kb.row}:${kb.col}"
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        HearthTheme.removeListener(hearthChanged)
        HearthTheme.hide(this, this)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        super.onDestroy()
    }

    override fun onUpdateSelection(oldSelStart: Int, oldSelEnd: Int, newSelStart: Int, newSelEnd: Int, candidatesStart: Int, candidatesEnd: Int) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        updateAutoCaps()
    }

    private fun readField(info: EditorInfo) {
        val cls = info.inputType and InputType.TYPE_MASK_CLASS
        val variation = info.inputType and InputType.TYPE_MASK_VARIATION
        kb.password = (cls == InputType.TYPE_CLASS_TEXT && variation in setOf(
            InputType.TYPE_TEXT_VARIATION_PASSWORD, InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD, InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
        )) || (cls == InputType.TYPE_CLASS_NUMBER && variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD)
        kb.webField = cls == InputType.TYPE_CLASS_TEXT && variation in setOf(
            InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS, InputType.TYPE_TEXT_VARIATION_URI,
        )
        kb.plainText = cls == InputType.TYPE_CLASS_TEXT && !kb.password && !kb.webField
        val action = info.imeOptions and EditorInfo.IME_MASK_ACTION
        val noAction = (info.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
        val multiLine = (info.inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0
        kb.enter = when {
            noAction || multiLine -> EnterInfo("Enter", Ic.Enter, null)
            action == EditorInfo.IME_ACTION_SEARCH -> EnterInfo("Search", Ic.Search, action)
            action == EditorInfo.IME_ACTION_GO -> EnterInfo("Go", Ic.Next, action)
            action == EditorInfo.IME_ACTION_SEND -> EnterInfo("Send", Ic.Next, action)
            action == EditorInfo.IME_ACTION_NEXT -> EnterInfo("Next", Ic.Next, action)
            action == EditorInfo.IME_ACTION_PREVIOUS -> EnterInfo("Back", Ic.Left, action)
            action == EditorInfo.IME_ACTION_DONE -> EnterInfo("Done", Ic.Check, action)
            else -> EnterInfo("Enter", Ic.Enter, null)
        }
    }

    // ---------------------------------------------------------------- controller

    private fun mapPad(code: Int): Pad? {
        val n = kb.look.confirmRight
        return when (code) {
            KeyEvent.KEYCODE_DPAD_UP -> Pad.UP
            KeyEvent.KEYCODE_DPAD_DOWN -> Pad.DOWN
            KeyEvent.KEYCODE_DPAD_LEFT -> Pad.LEFT
            KeyEvent.KEYCODE_DPAD_RIGHT -> Pad.RIGHT
            KeyEvent.KEYCODE_DPAD_CENTER -> Pad.CONFIRM
            KeyEvent.KEYCODE_BUTTON_A -> if (n) Pad.BACK else Pad.CONFIRM
            KeyEvent.KEYCODE_BUTTON_B -> if (n) Pad.CONFIRM else Pad.BACK
            KeyEvent.KEYCODE_BUTTON_X -> if (n) Pad.Y else Pad.X
            KeyEvent.KEYCODE_BUTTON_Y -> if (n) Pad.X else Pad.Y
            KeyEvent.KEYCODE_BUTTON_L1 -> Pad.L1
            KeyEvent.KEYCODE_BUTTON_R1 -> Pad.R1
            KeyEvent.KEYCODE_BUTTON_L2 -> Pad.L2
            KeyEvent.KEYCODE_BUTTON_R2 -> Pad.R2
            KeyEvent.KEYCODE_BUTTON_SELECT -> Pad.SELECT
            KeyEvent.KEYCODE_BUTTON_START -> Pad.START
            else -> null
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (!isInputViewShown) return super.onKeyDown(keyCode, event)
        val p = mapPad(keyCode) ?: return super.onKeyDown(keyCode, event)
        if (keyCode == KeyEvent.KEYCODE_BUTTON_L2 || keyCode == KeyEvent.KEYCODE_BUTTON_R2) sawTriggerKeys = true
        taken[keyCode] = event.downTime
        if (event.repeatCount > 0) {
            val repeats = p in setOf(Pad.UP, Pad.DOWN, Pad.LEFT, Pad.RIGHT) ||
                (p == Pad.X && prefs.holdXRepeat) ||
                ((p == Pad.L2 || p == Pad.R2) && prefs.triggersCursor)
            if (!repeats) return true
        }
        // B closes the keyboard when it is let go, so the whole press stays with Ember
        if (p != Pad.BACK || kb.layer == Layer.EDIT) pad(p)
        return true
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        val down = taken[keyCode]
        if (down != null && down == event.downTime) {
            taken.remove(keyCode)
            if (mapPad(keyCode) == Pad.BACK && kb.layer != Layer.EDIT && isInputViewShown) requestHideSelf(0)
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    /** What a button does, from the controller or from a tapped hint. */
    fun pad(p: Pad) {
        val edit = kb.layer == Layer.EDIT
        when (p) {
            Pad.UP -> kb.move(0, -1)
            Pad.DOWN -> kb.move(0, 1)
            Pad.LEFT -> kb.move(-1, 0)
            Pad.RIGHT -> kb.move(1, 0)
            Pad.CONFIRM -> kb.focused()?.act?.let(::perform)
            Pad.X -> perform(Act.Delete)
            Pad.Y -> perform(if (edit) Act.SelectToggle else Act.Space)
            Pad.BACK -> if (edit) perform(Act.Letters) else requestHideSelf(0)
            Pad.L1 -> if (!edit) perform(Act.Shift)
            Pad.R1 -> perform(if (kb.layer == Layer.SYMBOLS) Act.Letters else Act.Symbols)
            Pad.L2 -> if (prefs.triggersCursor) perform(Act.CursorLeft)
            Pad.R2 -> if (prefs.triggersCursor) perform(Act.CursorRight)
            Pad.SELECT -> perform(Act.EditTools)
            Pad.START -> perform(Act.Enter)
            Pad.SETTINGS -> perform(Act.Settings)
        }
    }

    // Sticks, hats and analog triggers come as motion events. Ember takes them while it is open.
    private var stickDir: Pad? = null
    private var ltDown = false
    private var rtDown = false
    private val repeatStick = object : Runnable {
        override fun run() {
            val d = stickDir ?: return
            pad(d)
            handler.postDelayed(this, 90)
        }
    }

    private fun stopStick() {
        stickDir = null
        handler.removeCallbacks(repeatStick)
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (!isInputViewShown) return super.onGenericMotionEvent(event)
        val joystick = (event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK ||
            (event.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
        if (!joystick || event.action != MotionEvent.ACTION_MOVE) return super.onGenericMotionEvent(event)

        val hx = event.getAxisValue(MotionEvent.AXIS_HAT_X)
        val hy = event.getAxisValue(MotionEvent.AXIS_HAT_Y)
        val sx = if (prefs.stickMoves) event.getAxisValue(MotionEvent.AXIS_X) else 0f
        val sy = if (prefs.stickMoves) event.getAxisValue(MotionEvent.AXIS_Y) else 0f
        val dir: Pad? = when {
            abs(hx) > 0.5f || abs(hy) > 0.5f -> if (abs(hx) > abs(hy)) (if (hx < 0) Pad.LEFT else Pad.RIGHT) else (if (hy < 0) Pad.UP else Pad.DOWN)
            abs(sx) > 0.6f || abs(sy) > 0.6f -> if (abs(sx) > abs(sy)) (if (sx < 0) Pad.LEFT else Pad.RIGHT) else (if (sy < 0) Pad.UP else Pad.DOWN)
            stickDir != null && (abs(sx) > 0.35f || abs(sy) > 0.35f) -> stickDir
            else -> null
        }
        if (dir != stickDir) {
            stopStick()
            if (dir != null) {
                stickDir = dir
                pad(dir)
                handler.postDelayed(repeatStick, 380)
            }
        }

        if (!sawTriggerKeys && prefs.triggersCursor) {
            val lt = maxOf(event.getAxisValue(MotionEvent.AXIS_LTRIGGER), event.getAxisValue(MotionEvent.AXIS_BRAKE))
            val rt = maxOf(event.getAxisValue(MotionEvent.AXIS_RTRIGGER), event.getAxisValue(MotionEvent.AXIS_GAS))
            if (lt > 0.6f && !ltDown) { ltDown = true; perform(Act.CursorLeft) } else if (lt < 0.3f) ltDown = false
            if (rt > 0.6f && !rtDown) { rtDown = true; perform(Act.CursorRight) } else if (rt < 0.3f) rtDown = false
        }
        return true
    }

    // ---------------------------------------------------------------- typing

    private fun feedback(a: Act) {
        val v = view ?: return
        if (prefs.haptics) v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        if (prefs.clickSound) {
            val am = getSystemService(AUDIO_SERVICE) as AudioManager
            val fx = when (a) {
                Act.Delete -> AudioManager.FX_KEYPRESS_DELETE
                Act.Space -> AudioManager.FX_KEYPRESS_SPACEBAR
                Act.Enter -> AudioManager.FX_KEYPRESS_RETURN
                else -> AudioManager.FX_KEYPRESS_STANDARD
            }
            am.playSoundEffect(fx, -1f)
        }
    }

    fun perform(a: Act) {
        if (a == Act.Settings) {
            requestHideSelf(0)
            startActivity(android.content.Intent(this, SettingsActivity::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        }
        val ic = currentInputConnection ?: return
        feedback(a)
        when (a) {
            is Act.Text -> {
                ic.commitText(a.s, 1)
                if (kb.shift == ShiftState.ONCE || kb.shift == ShiftState.AUTO) kb.shift = ShiftState.OFF
                updateAutoCaps()
            }
            Act.Space -> {
                if (prefs.doubleSpace && kb.plainText) {
                    val before = ic.getTextBeforeCursor(2, 0)?.toString() ?: ""
                    if (before.length == 2 && before[1] == ' ' && before[0].isLetterOrDigit()) {
                        ic.deleteSurroundingText(1, 0)
                        ic.commitText(". ", 1)
                        updateAutoCaps()
                        return
                    }
                }
                ic.commitText(" ", 1)
                updateAutoCaps()
            }
            Act.Delete -> {
                val sel = ic.getSelectedText(0)
                if (!sel.isNullOrEmpty()) ic.commitText("", 1) else sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
                updateAutoCaps()
            }
            Act.Enter -> {
                val action = kb.enter.action
                if (action != null) ic.performEditorAction(action) else sendKeyChar('\n')
            }
            Act.Shift -> {
                val now = SystemClock.uptimeMillis()
                kb.shift = when {
                    kb.shift == ShiftState.LOCK -> ShiftState.OFF
                    now - lastShiftAt < 400 && kb.shift == ShiftState.ONCE -> ShiftState.LOCK
                    kb.shift == ShiftState.OFF -> ShiftState.ONCE
                    else -> ShiftState.OFF
                }
                lastShiftAt = now
            }
            Act.Symbols -> { kb.layer = Layer.SYMBOLS; kb.clampFocus() }
            Act.Letters -> { kb.layer = Layer.LETTERS; kb.selecting = false; kb.clampFocus() }
            Act.EditTools -> {
                kb.layer = if (kb.layer == Layer.EDIT) Layer.LETTERS else Layer.EDIT
                if (kb.layer == Layer.EDIT) { kb.row = 1; kb.col = 2 } else kb.selecting = false
                kb.clampFocus()
            }
            Act.CursorLeft -> key(KeyEvent.KEYCODE_DPAD_LEFT, selectMeta())
            Act.CursorRight -> key(KeyEvent.KEYCODE_DPAD_RIGHT, selectMeta())
            Act.CursorUp -> key(KeyEvent.KEYCODE_DPAD_UP, selectMeta())
            Act.CursorDown -> key(KeyEvent.KEYCODE_DPAD_DOWN, selectMeta())
            Act.SelectToggle -> kb.selecting = !kb.selecting
            Act.Copy -> ic.performContextMenuAction(android.R.id.copy)
            Act.Cut -> ic.performContextMenuAction(android.R.id.cut)
            Act.Paste -> ic.performContextMenuAction(android.R.id.paste)
            Act.SelectAll -> ic.performContextMenuAction(android.R.id.selectAll)
            Act.WordLeft -> wordMove(-1)
            Act.WordRight -> wordMove(1)
            Act.Undo -> key(KeyEvent.KEYCODE_Z, KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON)
            Act.Redo -> key(KeyEvent.KEYCODE_Z, KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON or KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON)
            Act.LineEnds -> lineEnds()
            Act.Settings -> {} // handled above, before the text field is needed
        }
    }

    private fun selectMeta() = if (kb.selecting) KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON else 0

    private fun key(code: Int, meta: Int) {
        val ic = currentInputConnection ?: return
        val t = SystemClock.uptimeMillis()
        ic.sendKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_DOWN, code, 0, meta))
        ic.sendKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_UP, code, 0, meta))
    }

    /** Jump to the start of the previous word or the end of the next one; with Select on, the selection grows. */
    private fun wordMove(dir: Int) {
        val ic = currentInputConnection ?: return
        val et = ic.getExtractedText(ExtractedTextRequest(), 0)
        val text = et?.text?.toString()
        if (et == null || text == null) {
            key(if (dir < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON or selectMeta())
            return
        }
        val anchor = et.selectionStart.coerceIn(0, text.length)
        val end = et.selectionEnd.coerceIn(0, text.length)
        var i = if (kb.selecting) end else if (dir < 0) minOf(anchor, end) else maxOf(anchor, end)
        if (dir < 0) {
            while (i > 0 && !text[i - 1].isLetterOrDigit()) i--
            while (i > 0 && text[i - 1].isLetterOrDigit()) i--
        } else {
            while (i < text.length && !text[i].isLetterOrDigit()) i++
            while (i < text.length && text[i].isLetterOrDigit()) i++
        }
        val off = et.startOffset
        if (kb.selecting) ic.setSelection(off + anchor, off + i) else ic.setSelection(off + i, off + i)
    }

    /** Go to the end of the line, or to its start when the cursor is already at the end. */
    private fun lineEnds() {
        val ic = currentInputConnection ?: return
        val et = ic.getExtractedText(ExtractedTextRequest(), 0)
        val text = et?.text?.toString()
        if (et == null || text == null) { key(KeyEvent.KEYCODE_MOVE_END, selectMeta()); return }
        val anchor = et.selectionStart.coerceIn(0, text.length)
        val cur = et.selectionEnd.coerceIn(0, text.length)
        var lineEnd = cur
        while (lineEnd < text.length && text[lineEnd] != '\n') lineEnd++
        var lineStart = cur
        while (lineStart > 0 && text[lineStart - 1] != '\n') lineStart--
        val target = if (cur == lineEnd) lineStart else lineEnd
        val off = et.startOffset
        if (kb.selecting) ic.setSelection(off + anchor, off + target) else ic.setSelection(off + target, off + target)
    }

    private fun updateAutoCaps() {
        if (kb.shift == ShiftState.ONCE || kb.shift == ShiftState.LOCK) return
        val ic = currentInputConnection
        val info = currentInputEditorInfo
        if (ic == null || info == null || !prefs.autoCaps || kb.password ||
            (info.inputType and InputType.TYPE_MASK_CLASS) != InputType.TYPE_CLASS_TEXT
        ) {
            if (kb.shift == ShiftState.AUTO) kb.shift = ShiftState.OFF
            return
        }
        kb.shift = if (ic.getCursorCapsMode(info.inputType) != 0) ShiftState.AUTO else ShiftState.OFF
    }
}
