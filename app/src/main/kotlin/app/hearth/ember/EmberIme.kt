package app.hearth.ember

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import androidx.compose.ui.unit.dp
import app.hearth.ember.firelight.FireController
import app.hearth.ember.firelight.FireSound
import app.hearth.ember.firelight.FireSpec
import app.hearth.ember.firelight.fireControllerInUse
import app.hearth.ember.firelight.fireShowsHints
import app.hearth.ember.firelight.FireSounds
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
        lastConfig = Configuration(resources.configuration)
        FireSounds.init(this, FireSound.Key)
        FireController.start(this)
        HearthTheme.addListener(hearthChanged)
        (getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager).addPrimaryClipChangedListener(clipListener)
        // which emoji this device can draw: asked once, away from the screen's thread (an older Android draws fewer)
        Thread {
            val paint = android.graphics.Paint()
            val groups = EMOJI_GROUPS.map { (name, list) -> name to list.split(' ').filter { it.isNotEmpty() && paint.hasGlyph(it) } }.filter { it.second.isNotEmpty() }
            handler.post { drawable = groups; refreshEmoji() }
        }.start()
    }

    // ---------------------------------------------------------------- clipboard history

    /**
     * What was copied lately, newest first, with when: only in this process's memory, never written anywhere, gone
     * when the keyboard restarts, and each entry for an hour at most. Only while the switch is on, never while Ember is
     * in a password field, and never what an app marks as sensitive (a copied password, from Android 13 on).
     */
    private val copied = mutableListOf<Pair<String, Long>>()

    private val clipListener = android.content.ClipboardManager.OnPrimaryClipChangedListener {
        if (!prefs.clipHistory || kb.password) return@OnPrimaryClipChangedListener
        val cm = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
        val clip = try { cm.primaryClip } catch (_: Exception) { null } ?: return@OnPrimaryClipChangedListener
        if (clip.description?.extras?.getBoolean("android.content.extra.IS_SENSITIVE") == true) return@OnPrimaryClipChangedListener
        val text = clip.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()?.takeIf { it.isNotBlank() } ?: return@OnPrimaryClipChangedListener
        copied.removeAll { it.first == text }
        copied.add(0, text to SystemClock.elapsedRealtime())
        while (copied.size > CLIPS) copied.removeAt(copied.lastIndex)
        updateClips()
    }

    /** Drops what is older than an hour (or all of it, with the switch off) and shows the rest beside the edit tools. */
    private fun updateClips() {
        val now = SystemClock.elapsedRealtime()
        if (!prefs.clipHistory) copied.clear()
        copied.removeAll { now - it.second > CLIP_KEPT_MS }
        val rowsBefore = kb.clipRows
        kb.clips = if (!prefs.clipHistory) null else copied.map { (text, at) ->
            val min = ((now - at) / 60_000).toInt()
            text.replace('\n', ' ').trim().let { if (it.length > 40) it.take(40).trim() + "\u2026" else it } + "  \u00B7  " + if (min < 1) "now" else "$min min"
        }
        // on a narrow screen the entries' row above the tools comes or goes: the focus stays on its key
        if (kb.layer == Layer.EDIT) kb.row = (kb.row + kb.clipRows - rowsBefore).coerceAtLeast(0)
        kb.clampFocus()
    }

    /** Takes one entry out of the history. One that has just run out of its hour is gone already. */
    private fun removeClip(i: Int) {
        if (i in copied.indices) copied.removeAt(i)
        updateClips()
    }

    /** A key was tapped. While a letter's accents show, a tap on that letter only closes them. */
    internal fun tapKey(r: Int, c: Int) {
        val close = kb.accents != null && r == kb.row && c == kb.col
        kb.accents = null
        if (close) return
        kb.row = r
        kb.col = c
        kb.focused()?.act?.let(::perform)
    }

    private fun pasteClip(i: Int) {
        val text = copied.getOrNull(i)?.first ?: return
        currentInputConnection?.commitText(text, 1)
        updateAutoCaps()
    }

    /** The emoji groups with what this device can draw; Recent is put before them each time the panel opens. */
    private var drawable: List<Pair<String, List<String>>> = emptyList()

    private fun refreshEmoji() {
        val recent = prefs.recentEmoji.split(' ').filter { it.isNotEmpty() }
        val before = kb.emojiGroups.getOrNull(kb.emojiGroup)?.first
        kb.emojiGroups = (if (recent.isEmpty()) emptyList() else listOf("Recent" to recent)) + drawable
        kb.emojiGroup = kb.emojiGroups.indexOfFirst { it.first == before }.coerceAtLeast(0)
    }

    /** Opens the emoji, on Recent when there are any, at the top. */
    private fun openEmoji() {
        refreshEmoji()
        kb.layer = Layer.EMOJI
        kb.accents = null
        kb.emojiTab(0)
    }

    /** Keeps the last emoji typed, newest first, on this device only: no text, only the emoji. */
    private fun rememberEmoji(e: String) {
        val list = listOf(e) + prefs.recentEmoji.split(' ').filter { it.isNotEmpty() && it != e }
        prefs.recentEmoji = list.take(RECENT_EMOJI).joinToString(" ")
    }

    private val hearthChanged: () -> Unit = { kb.look = resolveLook(prefs, systemDark) }

    /** Whether the bar under the keys (hints or touch buttons) is settled: until the keyboard closes or the screen turns, so its height never changes while someone types. */
    private var barSettled = false

    override fun onWindowHidden() {
        super.onWindowHidden()
        barSettled = false
    }

    private var lastConfig: Configuration? = null
    /** When Android last switched between light and dark, and the field Ember was in ([fieldOf]). */
    private var switchedAt = Long.MIN_VALUE / 2
    private var field: Triple<String?, Int, Int>? = null
    private fun fieldOf(info: EditorInfo) = Triple(info.packageName, info.fieldId, info.inputType)

    override fun onConfigurationChanged(newConfig: Configuration) {
        val what = lastConfig?.diff(newConfig) ?: 0
        lastConfig = Configuration(newConfig)
        val switched = what and ActivityInfo.CONFIG_UI_MODE != 0
        // before super: it may open the keyboard again at once, see onStartInputView
        if (switched) switchedAt = SystemClock.uptimeMillis()
        // light or dark alone changes no height: what stands under the keys stays as it is
        if (!switched || what and SIZES != 0) barSettled = false
        super.onConfigurationChanged(newConfig)
        kb.look = resolveLook(prefs, systemDark)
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
            setContent {
                KeyboardView(
                    kb,
                    onKey = ::tapKey,
                    onHint = ::pad,
                    onHold = { r, c -> kb.row = r; kb.col = c; openAccents() },
                    onAccent = { i -> kb.accentIndex = i; typeAccent() },
                    onRemoveClip = ::removeClip,
                )
            }
        }
        view = v
        return v
    }

    /**
     * The clear strip above the keys is only there for the popups of the top row: for Android the keyboard starts under it.
     * So the app behind doesn't move up for it, and a touch there goes to the app (what lies above the visible edge isn't Ember's).
     */
    override fun onComputeInsets(outInsets: Insets) {
        super.onComputeInsets(outInsets)
        if (!isInputViewShown) return
        outInsets.contentTopInsets += kb.strip
        outInsets.visibleTopInsets += kb.strip
        outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_VISIBLE
    }

    // Show the keys even when Android thinks a hardware keyboard is there (some handhelds report their buttons as one),
    // and never switch to the full-screen text box in landscape: the field stays visible above the keys.
    override fun onEvaluateInputViewShown(): Boolean = true
    override fun onEvaluateFullscreenMode(): Boolean = false
    override fun onShowInputRequested(flags: Int, configChange: Boolean): Boolean = true

    override fun onStartInputView(info: EditorInfo, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        // Android switched between light and dark and opens the keyboard again in the same field (before Android 12 always, later when the app
        // behind starts again): the layer, the focus, Shift and open accents stay
        val goesOn = SystemClock.uptimeMillis() - switchedAt < SWITCH_MS && fieldOf(info) == field
        field = fieldOf(info)
        kb.look = resolveLook(prefs, systemDark)
        kb.animate = app.hearth.ember.firelight.ember.emberAnimate(this)
        if (prefs.matchHearth || prefs.hearthLayout) HearthTheme.show(this, this, prefs)
        kb.triggersCursor = prefs.triggersCursor
        kb.keySize = prefs.keySize
        kb.layout = prefs.letters
        kb.showHints = prefs.showHints
        kb.popups = prefs.keyPopups
        val width = resources.configuration.screenWidthDp.dp
        if (!barSettled) {
            barSettled = true
            kb.narrow = width < FireSpec.NARROW
            kb.touch = !fireShowsHints(width, fireControllerInUse(prefs.controllerMode))
        }
        kb.wrapRows = prefs.wrapRows
        if (!goesOn) kb.accents = null
        readField(info)
        updateClips()
        if (goesOn) return
        if (!restarting) {
            kb.selecting = false
            val cls = info.inputType and InputType.TYPE_MASK_CLASS
            kb.layer = if (cls == InputType.TYPE_CLASS_NUMBER || cls == InputType.TYPE_CLASS_PHONE) Layer.NUMBERS else Layer.LETTERS
            kb.shift = ShiftState.OFF
            val last = prefs.lastKey.split(":").mapNotNull { it.toIntOrNull() }
            if (prefs.startLastKey && last.size == 2 && kb.layer == Layer.LETTERS) { kb.row = last[0]; kb.col = last[1]; kb.clampFocus() }
            else if (kb.layer == Layer.LETTERS) kb.focusLetter("g")
            else if (kb.layer == Layer.NUMBERS) { kb.row = 1; kb.col = 1 } // on the 5, in the middle of the pad
            else { kb.row = 1; kb.col = 4; kb.clampFocus() }
        }
        updateAutoCaps()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        stopHold()
        handler.removeCallbacks(openHeld)
        heldKey = null
        kb.accents = null
        kb.pressed.clear()
        HearthTheme.hide(this, this)
        // only for "Start on the last key used", and never from a password field: the key could be its last character
        if (prefs.startLastKey && kb.layer == Layer.LETTERS && !kb.password) prefs.lastKey = "${kb.row}:${kb.col}"
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        (getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager).removePrimaryClipChangedListener(clipListener)
        copied.clear()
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
        kb.phone = cls == InputType.TYPE_CLASS_PHONE
        val action = info.imeOptions and EditorInfo.IME_MASK_ACTION
        val noAction = (info.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
        val multiLine = (info.inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0
        kb.enter = when {
            noAction || multiLine -> EnterInfo("Enter", Ic.Enter, null)
            action == EditorInfo.IME_ACTION_SEARCH -> EnterInfo("Search", Ic.Search, action)
            action == EditorInfo.IME_ACTION_GO -> EnterInfo("Go", Ic.Next, action)
            action == EditorInfo.IME_ACTION_SEND -> EnterInfo("Send", Ic.Next, action)
            // "Next" and "Back" only move between fields, which the field keys (L3, R3) do now; Enter sends the form,
            // as a real Enter key does in a browser. In an app that does not send forms it still moves to the next field.
            action == EditorInfo.IME_ACTION_NEXT || action == EditorInfo.IME_ACTION_PREVIOUS -> EnterInfo("Enter", Ic.Enter, null)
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
            KeyEvent.KEYCODE_BUTTON_THUMBL -> Pad.L3
            KeyEvent.KEYCODE_BUTTON_THUMBR -> Pad.R3
            else -> null
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        FireController.onKey(event)
        if (!isInputViewShown) return super.onKeyDown(keyCode, event)
        val p = mapPad(keyCode) ?: return super.onKeyDown(keyCode, event)
        if (keyCode == KeyEvent.KEYCODE_BUTTON_L2 || keyCode == KeyEvent.KEYCODE_BUTTON_R2) sawTriggerKeys = true
        if (event.repeatCount > 0 && taken[keyCode] != event.downTime) {
            // held since before Ember opened: the app got the press, so onKeyUp leaves it the release, and the repeats
            // go nowhere. Repeats that Android makes from a hat or stick (FALLBACK) say that direction is an old one.
            if ((event.flags and KeyEvent.FLAG_FALLBACK) != 0) heldBefore.oldRepeat()
            return true
        }
        if (event.repeatCount == 0) echoes -= keyCode
        // a press that Android made from a movement Ember has seen: it has moved for it already, or the push was the app's
        if (isDirection(mapPad(keyCode)) && event.repeatCount == 0 && (event.flags and KeyEvent.FLAG_FALLBACK) != 0 && event.eventTime <= movedAt) { echoes += keyCode; return true }
        taken[keyCode] = event.downTime
        // every press of B starts anew: what an earlier one did no longer counts
        if (p == Pad.BACK && event.repeatCount == 0) backIsDone = false
        val direction = isDirection(p)
        if (direction) {
            // Ember repeats the move itself, so holding can speed it up; Android's own repeats are left out
            if (event.repeatCount == 0) {
                startHold(p, 1f)
                stickHeld = false
                madeUp = (event.flags and KeyEvent.FLAG_FALLBACK) != 0
            }
            return true
        }
        if (kb.accents != null && p == Pad.BACK) {
            // closes the accents only; the release must not close the keyboard as well
            if (event.repeatCount == 0) { kb.accents = null; backIsDone = true }
            return true
        }
        if (p == Pad.CONFIRM && kb.accents == null) {
            if (event.repeatCount > 0) return true
            val k = kb.focused()
            if (k != null && accentsOf(k.label) != null) {
                // a letter with accents types when it is let go; held a little longer, it shows its accents instead
                heldKey = keyCode
                handler.postDelayed(openHeld, 400)
                return true
            }
        }
        if (event.repeatCount > 0) {
            val repeats = p in setOf(Pad.UP, Pad.DOWN, Pad.LEFT, Pad.RIGHT) ||
                (p == Pad.X && prefs.holdXRepeat) ||
                ((p == Pad.L2 || p == Pad.R2) && prefs.triggersCursor)
            if (!repeats) return true
        }
        // B closes the keyboard when it is let go, so the whole press stays with Ember. In the edit tools it goes back to the letters (or from an
        // entry to the tools) at once, and then the release must not close the keyboard as well
        if (p == Pad.BACK && kb.layer == Layer.EDIT) backIsDone = true
        if (p != Pad.BACK || kb.layer == Layer.EDIT) pad(p)
        return true
    }

    private fun isDirection(p: Pad?) = p == Pad.UP || p == Pad.DOWN || p == Pad.LEFT || p == Pad.RIGHT

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (echoes.remove(keyCode)) return true
        val down = taken[keyCode]
        val p = mapPad(keyCode)
        val direction = isDirection(p)
        // Android makes D-pad presses from a stick that the app was given (FALLBACK); their release has a downTime of its own
        if (down != null && (down == event.downTime || direction && (event.flags and KeyEvent.FLAG_FALLBACK) != 0)) {
            taken.remove(keyCode)
            // a stick that has taken over goes on until it is let go itself
            if (direction && p == held && !stickHeld) stopHold()
            if (heldKey == keyCode) {
                heldKey = null
                handler.removeCallbacks(openHeld)
                // let go before the accents showed: an ordinary press
                kb.focused()?.act?.let(::perform)
                return true
            }
            // a press that Android cancels closes nothing
            if (p == Pad.BACK && !backIsDone && !event.isCanceled && kb.layer != Layer.EDIT && isInputViewShown) hide()
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    // ---------------------------------------------------------------- accents

    /** For the tests: told each time Ember closes its keyboard. */
    internal var hidden: (() -> Unit)? = null
    private fun hide() { hidden?.invoke(); requestHideSelf(0) }

    private var heldKey: Int? = null
    /** The press of B that is going on has done its work already, when it went down: it closed the accents, or left the edit tools. */
    private var backIsDone = false
    private val openHeld = Runnable {
        heldKey = null
        openAccents()
    }

    private fun openAccents() {
        val list = kb.focused()?.let { accentsOf(it.label) } ?: return
        kb.accentIndex = 0
        kb.accents = list
        view?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }

    private fun typeAccent() {
        val v = kb.accents?.getOrNull(kb.accentIndex) ?: return
        kb.accents = null
        perform(Act.Text(v))
    }

    /** What a button does, from the controller or from a tapped hint. */
    fun pad(p: Pad) {
        if (kb.accents != null) {
            when (p) {
                Pad.LEFT -> kb.moveAccent(-1)
                Pad.RIGHT -> kb.moveAccent(1)
                Pad.CONFIRM -> typeAccent()
                Pad.UP, Pad.DOWN -> {}
                else -> { kb.accents = null; if (p != Pad.BACK) pad(p) }
            }
            return
        }
        val edit = kb.layer == Layer.EDIT
        val emoji = kb.layer == Layer.EMOJI
        val clip = kb.focused()?.act as? Act.Clip
        if (clip != null && (p == Pad.X || p == Pad.BACK)) {
            // an entry that has just run out of its hour is gone already: then there is nothing to remove
            if (p == Pad.X) { removeClip(clip.index) }
            // back to the tools: below the entries, or on the last one of the row
            else if (kb.clipRows > 0) { kb.row = 2; kb.col = 2 }
            else kb.col = kb.rows()[kb.row].indexOfLast { it.act != null && it.act !is Act.Clip }.coerceAtLeast(0)
            return
        }
        when (p) {
            Pad.UP -> kb.move(0, -1)
            Pad.DOWN -> kb.move(0, 1)
            Pad.LEFT -> kb.move(-1, 0)
            Pad.RIGHT -> kb.move(1, 0)
            Pad.CONFIRM -> kb.focused()?.act?.let(::perform)
            Pad.X -> perform(Act.Delete)
            Pad.Y -> perform(if (edit) Act.SelectToggle else Act.Space)
            Pad.BACK -> if (edit) perform(Act.Letters) else hide()
            Pad.L1 -> when {
                // the other page of symbols; Shift stays as it was on the letters
                kb.layer == Layer.SYMBOLS || kb.layer == Layer.MORE -> { feedback(Act.MoreSymbols); kb.turnInPlace() }
                !edit && !emoji -> perform(Act.Shift)
            }
            Pad.R1 -> perform(if (kb.layer == Layer.SYMBOLS || kb.layer == Layer.MORE || emoji) Act.Letters else Act.Symbols)
            // in the emoji L2 and R2 switch groups
            Pad.L2 -> if (emoji) kb.emojiTab(kb.emojiGroup - 1) else if (prefs.triggersCursor) perform(Act.CursorLeft)
            Pad.R2 -> if (emoji) kb.emojiTab(kb.emojiGroup + 1) else if (prefs.triggersCursor) perform(Act.CursorRight)
            Pad.L3 -> perform(Act.FieldBack)
            Pad.R3 -> perform(Act.FieldNext)
            Pad.SELECT -> perform(Act.EditTools)
            Pad.START -> perform(Act.Enter)
            Pad.SETTINGS -> perform(Act.Settings)
            Pad.CLOSE -> hide()
        }
    }

    /**
     * Moves to the next or previous field of a form. Where the app says it has one, Ember asks the app; otherwise
     * (browsers, for example) it presses Tab or Shift+Tab, which moves between fields everywhere.
     */
    private fun field(next: Boolean) {
        val ic = currentInputConnection ?: return
        val opts = currentInputEditorInfo?.imeOptions ?: 0
        val action = if (next) EditorInfo.IME_ACTION_NEXT else EditorInfo.IME_ACTION_PREVIOUS
        val flag = if (next) EditorInfo.IME_FLAG_NAVIGATE_NEXT else EditorInfo.IME_FLAG_NAVIGATE_PREVIOUS
        if ((opts and flag) != 0 || (opts and EditorInfo.IME_MASK_ACTION) == action) {
            ic.performEditorAction(action)
            return
        }
        val now = SystemClock.uptimeMillis()
        val meta = if (next) 0 else KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_TAB, 0, meta))
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_TAB, 0, meta))
    }

    // ---------------------------------------------------------------- moving

    // The direction being held (D-pad, hat or stick), since when, and how far the stick is tilted (1 for buttons).
    private var held: Pad? = null
    private var heldAt = 0L
    private var tilt = 1f
    private var ltDown = false
    private var rtDown = false
    private val repeatMove = object : Runnable {
        override fun run() {
            val d = held ?: return
            pad(d)
            handler.postDelayed(this, nextDelay())
        }
    }

    /**
     * The time to the next step. A slight tilt of the stick moves slowly and a full one fast; with "Speed up while
     * holding" every hold also gets faster, from the first step to its full speed in a little over a second.
     */
    private fun nextDelay(): Long {
        if (!prefs.speedUp) return 90L
        val base = 220f + (110f - 220f) * ((tilt - 0.6f) / 0.4f).coerceIn(0f, 1f)
        val faster = 1f - 0.6f * ((SystemClock.uptimeMillis() - heldAt) / 1200f).coerceIn(0f, 1f)
        return maxOf(40f, base * faster).toLong()
    }

    private fun startHold(p: Pad, t: Float) {
        stopHold()
        held = p
        tilt = t
        heldAt = SystemClock.uptimeMillis()
        pad(p)
        handler.postDelayed(repeatMove, 320)
    }

    private fun stopHold() {
        held = null
        handler.removeCallbacks(repeatMove)
    }

    // Sticks, hats and analog triggers come as motion events. Ember takes them while it is open, but the app also gets the
    // news that everything is at rest: a press from before Ember opened would never end for it otherwise.
    private var stickHeld = false
    /** The direction being held is a press that Android made from the stick or hat. */
    private var madeUp = false

    /**
     * Where the stick points. Held near a diagonal it wobbles between two directions: the one it has stays until the other is clearly stronger.
     */
    private fun stickDirection(x: Float, y: Float): Pad {
        val now = held.takeIf { stickHeld }
        val sideways = when (now) {
            Pad.LEFT, Pad.RIGHT -> abs(y) <= abs(x) * CLEARLY
            Pad.UP, Pad.DOWN -> abs(x) > abs(y) * CLEARLY
            else -> abs(x) > abs(y)
        }
        return if (sideways) (if (x < 0) Pad.LEFT else Pad.RIGHT) else (if (y < 0) Pad.UP else Pad.DOWN)
    }
    private val heldBefore = HeldBefore()

    override fun onWindowShown() {
        super.onWindowShown()
        heldBefore.opened(SystemClock.uptimeMillis())
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (!isInputViewShown) return super.onGenericMotionEvent(event)
        val joystick = (event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK ||
            (event.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
        if (!joystick || event.action != MotionEvent.ACTION_MOVE) return super.onGenericMotionEvent(event)

        // Android bundles quick movements into one event: each moment in it counts, in its order. Looking only at the last one, a push that was let go
        // within the event would seem never to have been there
        var mine = false
        for (i in 0 until event.historySize) if (moment(event.getHistoricalEventTime(i)) { event.getHistoricalAxisValue(it, i) } == Moment.Pushed) mine = true
        val last = moment(event.eventTime) { event.getAxisValue(it) }
        movedAt = event.eventTime
        // The app gets the news that everything is at rest, but not with a push of Ember's inside: Android reads that too, makes a D-pad press of it,
        // and the focus would move a second time
        return mine || last != Moment.Rest
    }

    /** When the last movement came that Ember has seen. */
    private var movedAt = Long.MIN_VALUE
    /** D-pad presses that Android made from a push Ember had already seen; their release goes nowhere either. */
    private val echoes = HashSet<Int>()

    /** What a moment of the sticks was: everything at rest, a little tilt, a push of Ember's (from here on Android makes a D-pad press of it), or a push from before Ember opened ([HeldBefore]). */
    private enum class Moment { Rest, Tilted, Pushed, Old }

    /** One moment of the sticks, hats and triggers, at [time], with [axis] telling where each one is. */
    private fun moment(time: Long, axis: (Int) -> Float): Moment {
        val hx = axis(MotionEvent.AXIS_HAT_X)
        val hy = axis(MotionEvent.AXIS_HAT_Y)
        val sx = if (prefs.stickMoves) axis(MotionEvent.AXIS_X) else 0f
        val sy = if (prefs.stickMoves) axis(MotionEvent.AXIS_Y) else 0f
        val hat = abs(hx) > 0.5f || abs(hy) > 0.5f
        val dir: Pad? = when {
            abs(hx) > 0.5f || abs(hy) > 0.5f -> if (abs(hx) > abs(hy)) (if (hx < 0) Pad.LEFT else Pad.RIGHT) else (if (hy < 0) Pad.UP else Pad.DOWN)
            abs(sx) > 0.6f || abs(sy) > 0.6f -> stickDirection(sx, sy)
            stickHeld && held != null && (abs(sx) > 0.35f || abs(sy) > 0.35f) -> held
            else -> null
        }
        val lt = maxOf(axis(MotionEvent.AXIS_LTRIGGER), axis(MotionEvent.AXIS_BRAKE))
        val rt = maxOf(axis(MotionEvent.AXIS_RTRIGGER), axis(MotionEvent.AXIS_GAS))
        val resting = HeldBefore.atRest(
            hx, hy, axis(MotionEvent.AXIS_X), axis(MotionEvent.AXIS_Y),
            axis(MotionEvent.AXIS_Z), axis(MotionEvent.AXIS_RZ), lt, rt,
        )
        val released = !hat && abs(sx) <= 0.35f && abs(sy) <= 0.35f && lt < 0.3f && rt < 0.3f
        if (heldBefore.ignores(dir != null || lt > 0.6f || rt > 0.6f, released, time)) return Moment.Old

        val t = if (hat) 1f else maxOf(abs(sx), abs(sy)).coerceAtMost(1f)
        if (dir != null) { if (dir == held) tilt = t else startHold(dir, t); stickHeld = true; madeUp = false }
        else if (stickHeld || madeUp && released) { stopHold(); stickHeld = false; madeUp = false }

        if (!sawTriggerKeys && prefs.triggersCursor) {
            if (lt > 0.6f && !ltDown) { ltDown = true; perform(Act.CursorLeft) } else if (lt < 0.3f) ltDown = false
            if (rt > 0.6f && !rtDown) { rtDown = true; perform(Act.CursorRight) } else if (rt < 0.3f) rtDown = false
        }
        return when {
            resting -> Moment.Rest
            maxOf(abs(hx), abs(hy), abs(axis(MotionEvent.AXIS_X)), abs(axis(MotionEvent.AXIS_Y))) >= 0.5f -> Moment.Pushed
            else -> Moment.Tilted
        }
    }

    // ---------------------------------------------------------------- typing

    private fun feedback(a: Act) {
        val v = view ?: return
        if (prefs.haptics) v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        if (prefs.clickSound) {
            // Firelight's key sounds, on the media volume (a handheld's volume keys often change only that one): as loud as
            // Android's media volume, or as Hearth's "Sound volume" with "Follow Hearth's Sound volume"
            FireSounds.volume = emberVolume(prefs)
            FireSounds.play(
                when (a) {
                    Act.Delete -> FireSound.KeyDelete
                    Act.Space -> FireSound.KeySpace
                    Act.Enter -> FireSound.KeyEnter
                    else -> FireSound.Key
                },
            )
        }
    }

    fun perform(a: Act) {
        if (a == Act.Settings) {
            hide()
            startActivity(android.content.Intent(this, SettingsActivity::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        }
        val ic = currentInputConnection ?: return
        feedback(a)
        when (a) {
            is Act.Text -> {
                ic.commitText(a.s, 1)
                if (kb.layer == Layer.EMOJI) rememberEmoji(a.s)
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
            Act.Symbols -> if (kb.layer == Layer.MORE) kb.turnPage(Layer.SYMBOLS) else { kb.layer = Layer.SYMBOLS; kb.accents = null; kb.clampFocus() }
            Act.MoreSymbols -> kb.turnPage(Layer.MORE)
            Act.Emoji -> openEmoji()
            is Act.Clip -> pasteClip(a.index)
            Act.Letters -> { kb.layer = Layer.LETTERS; kb.selecting = false; kb.clampFocus() }
            Act.EditTools -> {
                updateClips()
                kb.layer = if (kb.layer == Layer.EDIT) Layer.LETTERS else Layer.EDIT
                if (kb.layer == Layer.EDIT) { kb.row = 1 + kb.clipRows; kb.col = 2 } else kb.selecting = false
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
            Act.FieldNext -> field(true)
            Act.FieldBack -> field(false)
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

/** How many emoji Recent keeps. */
private const val RECENT_EMOJI = 30

/** The clipboard history keeps the last three copied, each for an hour. */
private const val CLIPS = 3
private const val CLIP_KEPT_MS = 60 * 60 * 1000L
/** How long after Android switched between light and dark the same field goes on where it was. */
private const val SWITCH_MS = 2000L
/** What changes the keyboard's size. */
private const val SIZES = ActivityInfo.CONFIG_ORIENTATION or ActivityInfo.CONFIG_SCREEN_SIZE or ActivityInfo.CONFIG_SMALLEST_SCREEN_SIZE or
    ActivityInfo.CONFIG_SCREEN_LAYOUT or ActivityInfo.CONFIG_DENSITY or ActivityInfo.CONFIG_FONT_SCALE

/** How much stronger the other axis of the stick has to be before the direction changes. */
private const val CLEARLY = 1.3f
