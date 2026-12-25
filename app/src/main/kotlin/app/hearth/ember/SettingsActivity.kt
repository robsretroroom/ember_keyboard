package app.hearth.ember

import android.content.ComponentName
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat

/** The pages of the setup, in order. HEARTH only comes when Hearth answers. */
enum class SetupStep { WELCOME, TURN_ON, LAYOUT, HEARTH, CONFIRM, LETTER, TOUR_TYPE, TOUR_SHORTCUTS, TOUR_EDIT, TRY, READY }

/** Ember's own screen: the setup on the first start, the settings from then on. Works with a controller like Hearth does. */
class SettingsActivity : ComponentActivity() {
    lateinit var prefs: Prefs

    /** Goes up whenever something outside Compose may have changed (Android's keyboard list, Hearth's answer). */
    var tick by mutableIntStateOf(0)
    /** The settings page last opened (0 to 5, as the cards), and whether it is open or the cards are shown. */
    var tab by mutableIntStateOf(0)
    var detail by mutableStateOf(false)
    /** "Show the settings" was chosen on "Ember is not your keyboard": the cards are shown for the rest of this visit. */
    var settingsAnyway by mutableStateOf(false)

    /**
     * An unseen place for the focus while a settings page is swapped for another (L1/R1, a tab, a card), and the header
     * kept shut meanwhile: else Android puts the focus on Done until the new page asks for it (Hearth: parkFocus).
     */
    val focusPark = androidx.compose.ui.focus.FocusRequester()
    var parking by mutableStateOf(false)
        private set

    /** Whether all four tasks of Try it are done: its button and the Start hint then say "Next" instead of "Skip". */
    var tryDone by mutableStateOf(false)

    fun parkFocus() {
        parking = true
        // by touch nothing has the focus and there is nothing to park
        window.decorView.post { runCatching { focusPark.requestFocus() } }
        window.decorView.postDelayed({ parking = false }, 300)
    }
    var look by mutableStateOf(Look(palette(ThemeMode.DARK, 0), false, false))

    /** The page of the setup, or null for the settings. */
    var step by mutableStateOf<SetupStep?>(null)
        private set
    /** The tour or the confirm button was opened from the settings, and ends there. */
    var fromSettings by mutableStateOf(false)
        private set
    private var trail by mutableStateOf<List<SetupStep>>(emptyList())
    /** The tilt of the tour's handheld on the page before, so the next page can tilt it on from there. */
    var tourPitch: Float? = null
    private var wasReady = false

    /** The Licences pop-up is open. It then takes every button, see licencesKey. */
    var licences by mutableStateOf(false)
    /** Scrolls the open pop-up: -1 up or 1 down, and whether the button is being held. */
    var licencesScroll: ((Int, Boolean) -> Unit)? = null
    /** Goes up with each button press in the pop-up, so its Close button takes the focus back after a touch. */
    var licencesPress by mutableIntStateOf(0)

    val imeId: String get() = ComponentName(this, EmberIme::class.java).flattenToShortString()

    fun enabled(): Boolean = (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).enabledInputMethodList.any { it.id == imeId }
    fun selected(): Boolean = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD) == imeId
    private fun ready() = enabled() && selected()

    private val hearthChanged: () -> Unit = { refresh() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        if (savedInstanceState != null) {
            step = SetupStep.entries.getOrNull(savedInstanceState.getInt("step", -1))
            trail = savedInstanceState.getIntArray("trail").orEmpty().toList().mapNotNull { SetupStep.entries.getOrNull(it) }
            fromSettings = savedInstanceState.getBoolean("fromSettings")
            tab = savedInstanceState.getInt("tab")
            detail = savedInstanceState.getBoolean("detail")
            settingsAnyway = savedInstanceState.getBoolean("settingsAnyway")
            licences = savedInstanceState.getBoolean("licences")
        } else if (!prefs.setupDone) step = SetupStep.WELCOME
        HearthTheme.addListener(hearthChanged)
        refresh()
        setContent { EmberApp(this) }
    }

    private fun IntArray?.orEmpty(): IntArray = this ?: IntArray(0)

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("step", step?.ordinal ?: -1)
        outState.putIntArray("trail", trail.map { it.ordinal }.toIntArray())
        outState.putBoolean("fromSettings", fromSettings)
        outState.putInt("tab", tab)
        outState.putBoolean("detail", detail)
        outState.putBoolean("settingsAnyway", settingsAnyway)
        // a turn of the screen keeps the Licences pop-up open
        outState.putBoolean("licences", licences)
    }

    override fun onResume() {
        super.onResume()
        HearthTheme.show(this, this, prefs)
        refresh()
    }

    override fun onPause() {
        HearthTheme.hide(this, this)
        super.onPause()
    }

    override fun onDestroy() {
        HearthTheme.removeListener(hearthChanged)
        super.onDestroy()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // Android may have switched between light and dark
        HearthTheme.refresh(this, prefs)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        // the keyboard picker is a dialog over this screen: when it closes, check what was chosen
        if (hasFocus) refresh()
    }

    fun refresh() {
        look = resolveLook(prefs)
        tick++
        // as soon as Ember is the keyboard, the setup goes on by itself
        val ready = ready()
        if (step == SetupStep.TURN_ON && ready && !wasReady) next()
        wasReady = ready
    }

    /** The bars of the screen in the colours of the theme, with icons that can be read on them. */
    @Suppress("DEPRECATION")
    fun colorBars(pal: Pal) {
        window.statusBarColor = pal.bg.toArgb()
        window.navigationBarColor = pal.bg.toArgb()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !pal.dark
            isAppearanceLightNavigationBars = !pal.dark
        }
    }

    // ---------------------------------------------------------------- setup

    private fun go(to: SetupStep) {
        // back never stops at "Turn on" again once that is done
        step?.let { if (it != SetupStep.TURN_ON || !ready()) trail = trail + it }
        if (to == SetupStep.READY) prefs.setupDone = true
        step = to
    }

    fun next() {
        when (step) {
            SetupStep.WELCOME -> if (ready()) afterTurnOn() else go(SetupStep.TURN_ON)
            SetupStep.TURN_ON -> afterTurnOn()
            SetupStep.LAYOUT -> go(if (HearthTheme.status == HearthTheme.Status.FOUND) SetupStep.HEARTH else SetupStep.CONFIRM)
            // with Hearth's button layout there is no need to ask which button confirms, only what is printed on it
            SetupStep.HEARTH -> go(if (prefs.hearthLayout && prefs.hearthConfirm.isNotEmpty()) SetupStep.LETTER else SetupStep.CONFIRM)
            SetupStep.CONFIRM -> go(SetupStep.LETTER)
            SetupStep.LETTER -> if (fromSettings) openSettings() else go(SetupStep.TOUR_TYPE)
            SetupStep.TOUR_TYPE -> go(SetupStep.TOUR_SHORTCUTS)
            SetupStep.TOUR_SHORTCUTS -> go(SetupStep.TOUR_EDIT)
            SetupStep.TOUR_EDIT -> go(SetupStep.TRY)
            SetupStep.TRY -> if (fromSettings) openSettings() else go(SetupStep.READY)
            SetupStep.READY -> finish()
            null -> {}
        }
    }

    private fun afterTurnOn() = go(SetupStep.LAYOUT)

    fun chooseLayout(l: LetterLayout) {
        prefs.layout = l.name
        refresh()
        next()
    }

    val canGoBack: Boolean get() = step != null && (trail.isNotEmpty() || fromSettings)

    fun back() {
        val before = trail.lastOrNull()
        if (before == null) { if (fromSettings) openSettings(); return }
        trail = trail.dropLast(1)
        step = before
    }

    // skipping leaves out the practice field as well: from the settings it goes back there, in the setup on to the last page
    fun skipTour() = if (fromSettings) openSettings() else go(SetupStep.READY)

    /** For the setup without a controller. */
    fun onlyTouch() = if (fromSettings) openSettings() else go(SetupStep.TOUR_TYPE)

    fun openSettings() {
        trail = emptyList()
        fromSettings = false
        step = null
        refresh()
    }

    fun openFromSettings(part: SetupStep) {
        trail = emptyList()
        tourPitch = null
        fromSettings = true
        step = part
    }

    private fun chooseConfirm(right: Boolean) {
        prefs.confirmRight = right
        if (fromSettings) prefs.hearthLayout = false
        refresh()
        next()
    }

    fun chooseLetter(letter: String) {
        prefs.lettersSwapped = letter != (if (look.confirmRight) "B" else "A")
        refresh()
    }

    // ---------------------------------------------------------------- Android's keyboard list

    fun openKeyboardSettings() {
        try { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) } catch (_: Exception) {}
    }

    fun showPicker() {
        (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
    }

    /** With root, turn Ember on and make it the keyboard in one go. */
    fun useRoot() {
        Thread {
            val ok = try {
                val p = Runtime.getRuntime().exec(arrayOf("su", "-c", "ime enable $imeId && ime set $imeId"))
                p.waitFor() == 0
            } catch (_: Exception) {
                false
            }
            runOnUiThread {
                if (!ok) Toast.makeText(this, "Root access was not granted", Toast.LENGTH_SHORT).show()
                refresh()
            }
        }.start()
    }

    // ---------------------------------------------------------------- controller

    private var confirmDown = 0

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val code = event.keyCode
        val right = look.confirmRight
        val confirm = if (right) KeyEvent.KEYCODE_BUTTON_B else KeyEvent.KEYCODE_BUTTON_A
        val back = if (right) KeyEvent.KEYCODE_BUTTON_A else KeyEvent.KEYCODE_BUTTON_B
        if (licences) return licencesKey(event, confirm, back)
        val now = step
        val aOrB = code == KeyEvent.KEYCODE_BUTTON_A || code == KeyEvent.KEYCODE_BUTTON_B

        if (now == SetupStep.CONFIRM && aOrB) {
            // the whole press belongs to this page, so it counts when the button is let go
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) confirmDown = code
            if (event.action == KeyEvent.ACTION_UP && confirmDown == code) {
                confirmDown = 0
                chooseConfirm(code == KeyEvent.KEYCODE_BUTTON_B)
            }
            return true
        }
        // before Ember knows which button confirms, both do
        val both = now == SetupStep.WELCOME || now == SetupStep.TURN_ON || now == SetupStep.LAYOUT || now == SetupStep.HEARTH
        // the confirm button acts like the centre of the D-pad, which every focused control understands
        if (code == confirm || (both && aOrB)) return super.dispatchKeyEvent(
            KeyEvent(event.downTime, event.eventTime, event.action, KeyEvent.KEYCODE_DPAD_CENTER, event.repeatCount, event.metaState, event.deviceId, 0, event.flags, event.source),
        )
        when (code) {
            back -> {
                if (event.action == KeyEvent.ACTION_UP) onBackPressedDispatcher.onBackPressed()
                return true
            }
            // Start closes the settings from anywhere, like Done, and skips the tour
            KeyEvent.KEYCODE_BUTTON_START -> {
                if (event.action == KeyEvent.ACTION_UP) when (now) {
                    null -> finish()
                    SetupStep.TOUR_TYPE, SetupStep.TOUR_SHORTCUTS, SetupStep.TOUR_EDIT -> skipTour()
                    SetupStep.TRY -> next()
                    else -> {}
                }
                return true
            }
            KeyEvent.KEYCODE_BUTTON_L1, KeyEvent.KEYCODE_BUTTON_R1 -> {
                if (now == null && event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    // on a page they switch pages; on the cards they open the page that was open last
                    val d = if (code == KeyEvent.KEYCODE_BUTTON_L1) -1 else 1
                    parkFocus()
                    if (detail) tab = (tab + d + PAGES) % PAGES
                    detail = true
                }
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    /**
     * The buttons while the Licences pop-up is open: up and down scroll, confirm (Close has the focus) and back close it.
     * The rest do nothing, so Start and L1/R1 cannot change the settings behind it. Closing waits for the release,
     * so no part of the press reaches the settings.
     */
    private fun licencesKey(event: KeyEvent, confirm: Int, back: Int): Boolean {
        val down = event.action == KeyEvent.ACTION_DOWN
        when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> if (down) licencesScroll?.invoke(-1, event.repeatCount > 0)
            KeyEvent.KEYCODE_DPAD_DOWN -> if (down) licencesScroll?.invoke(1, event.repeatCount > 0)
            confirm, back, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER ->
                if (event.action == KeyEvent.ACTION_UP) licences = false
            else -> {
                // Android's own Back, the volume keys and so on keep working
                val ours = KeyEvent.isGamepadButton(event.keyCode) || event.keyCode == KeyEvent.KEYCODE_DPAD_LEFT ||
                    event.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT || event.keyCode == KeyEvent.KEYCODE_TAB
                if (!ours) return super.dispatchKeyEvent(event)
            }
        }
        if (down) licencesPress++
        return true
    }

    companion object {
        /** The settings pages: Typing, Try it, Hearth, Look and sound, Controls, System. */
        const val PAGES = 6
    }
}
