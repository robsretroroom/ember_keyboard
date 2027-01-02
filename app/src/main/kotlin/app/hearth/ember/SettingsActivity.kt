package app.hearth.ember

import android.content.ComponentName
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import androidx.compose.ui.unit.dp
import app.hearth.ember.firelight.FIRE_LICENCES_WIDE
import app.hearth.ember.firelight.FireController
import app.hearth.ember.firelight.FireControllerMode
import app.hearth.ember.firelight.FireSounds
import app.hearth.ember.firelight.fireControllerInUse
import app.hearth.ember.firelight.fireShowsHints
import app.hearth.ember.firelight.ember.fire
import app.hearth.ember.firelight.FireSound
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.WindowInsetsCompat

/** The pages of the setup, in order. HEARTH only comes when Hearth answers, LOOK only while Hearth doesn't set the look. */
enum class SetupStep { WELCOME, TURN_ON, LAYOUT, HEARTH, CONFIRM, LETTER, LOOK, TOUR_TYPE, TOUR_SHORTCUTS, TOUR_EDIT, TRY, READY }

/** Ember's own screen: the setup on the first start, the settings from then on. Works with a controller like Hearth does. */
class SettingsActivity : ComponentActivity() {
    lateinit var prefs: Prefs

    /** Goes up whenever something outside Compose may have changed (Android's keyboard list, Hearth's answer). */
    var tick by mutableIntStateOf(0)
    /** The settings page last opened (0 to 5, as the cards), and whether it is open or the cards are shown. */
    private val page = mutableIntStateOf(0)
    var tab: Int
        get() = page.intValue
        set(to) { page.intValue = to; lastPage = to }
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

    /** Whether Try it is done (all four tasks, or without the button hints something typed): its button then says "Next" instead of "Skip". */
    var tryDone by mutableStateOf(false)

    fun parkFocus() {
        parking = true
        // by touch nothing has the focus and there is nothing to park
        window.decorView.post { runCatching { focusPark.requestFocus() } }
        window.decorView.postDelayed({ parking = false }, 300)
    }
    var look by mutableStateOf(Look(palette(ThemeMode.DARK, 0), false, false))

    /** The confirm button was asked on the first step (Ember didn't know it yet), so the later confirm step isn't needed. */
    var confirmAsked by mutableStateOf(false)

    /** The answer on the confirm step: which button was taken, shown until Next. */
    var confirmAnswered by mutableStateOf(false)

    /**
     * The row of the settings that opened a part of the setup (its title) and how far its page was scrolled: when that part closes, the
     * focus is on this row again. Null: nothing was left, a page starts on its first row.
     */
    var leftRow by mutableStateOf<String?>(null)
        private set
    var leftScroll = 0
        private set
    /** The scroll of the settings page being shown. */
    var pageScroll: androidx.compose.foundation.ScrollState? = null

    private fun leave(row: String) { leftRow = row; leftScroll = pageScroll?.value ?: 0 }

    /** The page is there again, with the focus on its way to [leftRow]. */
    fun cameBack() { leftRow = null }

    /** The page of the setup, or null for the settings. */
    var step by mutableStateOf<SetupStep?>(null)
        private set
    /** The tour or the confirm button was opened from the settings, and ends there. */
    var fromSettings by mutableStateOf(false)
        private set
    /** "Run the setup again" was chosen in the settings: the setup ends there, and Back on its first step leads there. */
    private var again by mutableStateOf(false)
    private var trail by mutableStateOf<List<SetupStep>>(emptyList())
    /** The tilt of the tour's handheld on the page before, so the next page can tilt it on from there. */
    var tourPitch: Float? = null
    private var wasReady = false

    /** The list of "Controller" is open: the row with the focus (3 is Cancel), or -1. It then takes every button, see controllerKey. */
    var controllerList by mutableIntStateOf(-1)
    /** The setup's list of themes, where they have no room side by side: as [controllerList], 4 is Cancel. */
    var themeList by mutableIntStateOf(-1)

    /** A list of choices in a window ([ChoiceList]): [at] is the row with the focus, after the last one comes Cancel; [now] is the choice in use. */
    class Pick(val title: String, val rows: List<Pair<String, String>>, val now: Int, val at: Int, val move: (Int) -> Unit, val close: (Int) -> Unit) { val cancel get() = rows.size }
    /** The list that is open, or null. It then takes every button, see [pickKey]. */
    val pick: Pick? get() = when {
        controllerList >= 0 -> Pick(
            "Controller", FireControllerMode.entries.map {
                it.name to when (it) {
                    FireControllerMode.Auto -> "Button hints while a controller is in use"
                    FireControllerMode.On -> "Always button hints"
                    FireControllerMode.Off -> "Touch buttons on a narrow screen"
                }
            }, prefs.controllerMode.ordinal, controllerList, { controllerList = it }, ::closeControllerList,
        )
        themeList >= 0 -> Pick("Theme", emberThemes.map { it.word to it.sub }, prefs.theme.ordinal, themeList, { themeList = it }, ::closeThemeList)
        else -> null
    }

    /** The window "About Ember" is open. It then takes every button, see aboutKey. */
    var about by mutableStateOf(false)

    /** The licences are open. They then take every button, see licencesKey. */
    var licences by mutableStateOf(false)
    /** The message at the bottom, for three seconds: what went wrong and what to do instead, see [say]. */
    var message by mutableStateOf<Message?>(null)
    /** One message; each is a new one, so the same words start their time again. [ok]: an ember for done, a coal for failed, null where it only explains. */
    class Message(val text: String, val ok: Boolean?)
    /** With an ember or a coal it chimes, in place of the sound of the press; one that only explains a press is silent, the press was heard. */
    private fun say(text: String, ok: Boolean?) {
        // never while Ember isn't on the screen
        if (ok != null && lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)) sound(FireSound.Notify)
        message = Message(text, ok)
    }
    /** A tap with the finger on a row that Hearth sets. */
    fun hearthSetsThis() = say("Hearth sets this. See Settings, Hearth", ok = null)

    /** The row in the licences, see [showLicence]. */
    var licence by mutableIntStateOf(0)
        private set
    /** On a narrow screen: the text of [licence] is open on its own page. */
    var licenceOpen by mutableStateOf(false)
        private set
    /** The focus is on the licences' back button. */
    var licenceBack by mutableStateOf(false)
        private set
    /** Where the text of [licence] is scrolled to; each text starts at its top. */
    var licenceText by mutableStateOf(androidx.compose.foundation.ScrollState(0))
        private set
    val licenceList by lazy { emberLicences(this) }
    /** Too narrow for a licence's text beside the list: measured as the kit does. */
    val licencesNarrow: Boolean get() = resources.displayMetrics.let { it.widthPixels / it.density } < FIRE_LICENCES_WIDE.value
    /** Scrolls the open text (a licence, or the window "About Ember"): -1 up or 1 down, and whether the button is being held. */
    var textScroll: ((Int, Boolean) -> Unit)? = null

    /** 1 while the focused settings row is one A does nothing on (locked by Hearth, or plain information), see LocalDeadRows. */
    val deadRows = mutableIntStateOf(0)

    /**
     * 1 while the focused thing can end in a message ("Source code", "Use root instead"): A and a tap on it are silent at first, and it makes the one
     * sound itself: Select when it worked, the chime when it didn't.
     */
    val ownSound = mutableIntStateOf(0)

    /** For the tests: every sound that is played. */
    internal var heard: ((FireSound) -> Unit)? = null
    /** For the tests: a computer's own "su" may wait for a password. */
    internal var su = "su"

    /** 1 while the focused button leads back (Back, Cancel, Close, Skip tour, the header's arrow): A on it plays Back. */
    val backButtons = mutableIntStateOf(0)

    /** The last thing used was a finger, not a button: only then a tap makes its own sound (a button already made one). */
    private var byTouch = false

    override fun dispatchTouchEvent(event: android.view.MotionEvent): Boolean {
        byTouch = true
        if (event.actionMasked == android.view.MotionEvent.ACTION_DOWN) confirmTap.fingerDown()
        return super.dispatchTouchEvent(event)
    }

    /** The sound of a tap, the same as the button's for that action. Call it before the action. */
    fun tapSound(s: FireSound) { if (byTouch) sound(s) }

    /** What A does on the thing with the focus; a tap on the hint "A Select" does the same. */
    val confirmTap = ConfirmTap()

    /** Back by a finger: the hint or the header's arrow. */
    fun tapBack() { tapSound(FireSound.Back); onBackPressedDispatcher.onBackPressed() }

    /** Whether the button hints show (the guide, "When hints show"): not on a narrow screen without a controller, where touch buttons do their work. */
    val hintsShown: Boolean get() = fireShowsHints(resources.configuration.screenWidthDp.dp, fireControllerInUse(prefs.controllerMode))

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
            leftRow = savedInstanceState.getString("leftRow")
            leftScroll = savedInstanceState.getInt("leftScroll")
            detail = savedInstanceState.getBoolean("detail")
            settingsAnyway = savedInstanceState.getBoolean("settingsAnyway")
            about = savedInstanceState.getBoolean("about")
            licences = savedInstanceState.getBoolean("licences")
            licence = savedInstanceState.getInt("licence")
            licenceOpen = savedInstanceState.getBoolean("licenceOpen")
            controllerList = savedInstanceState.getInt("controllerList", -1)
            themeList = savedInstanceState.getInt("themeList", -1)
            confirmAsked = savedInstanceState.getBoolean("confirmAsked")
            confirmAnswered = savedInstanceState.getBoolean("confirmAnswered")
            again = savedInstanceState.getBoolean("again")
        } else {
            tab = lastPage
            if (!prefs.setupDone) step = SetupStep.WELCOME
        }
        HearthTheme.addListener(hearthChanged)
        FireSounds.init(this)
        FireController.start(this)
        refresh()
        hideNavigation()
        setContent { EmberApp(this) }
    }

    private fun IntArray?.orEmpty(): IntArray = this ?: IntArray(0)

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("step", step?.ordinal ?: -1)
        outState.putIntArray("trail", trail.map { it.ordinal }.toIntArray())
        outState.putBoolean("fromSettings", fromSettings)
        outState.putInt("tab", tab)
        outState.putString("leftRow", leftRow)
        outState.putInt("leftScroll", leftScroll)
        outState.putBoolean("detail", detail)
        outState.putBoolean("settingsAnyway", settingsAnyway)
        // a turn of the screen keeps the licences open, and "About Ember"
        outState.putBoolean("about", about)
        outState.putBoolean("licences", licences)
        outState.putInt("licence", licence)
        outState.putBoolean("licenceOpen", licenceOpen)
        outState.putInt("controllerList", controllerList)
        outState.putInt("themeList", themeList)
        outState.putBoolean("confirmAsked", confirmAsked)
        outState.putBoolean("confirmAnswered", confirmAnswered)
        outState.putBoolean("again", again)
    }

    override fun onResume() {
        super.onResume()
        HearthTheme.show(this, this, prefs)
        refresh()
    }

    override fun onPause() {
        pressedHere.clear()
        HearthTheme.hide(this, this)
        super.onPause()
    }

    override fun onDestroy() {
        HearthTheme.removeListener(hearthChanged)
        super.onDestroy()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // Android may have switched between light and dark: "Follow system" goes with it at once, and Hearth is asked
        refresh()
        HearthTheme.refresh(this, prefs)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        // the keyboard picker is a dialog over this screen: when it closes, check what was chosen
        if (hasFocus) refresh()
    }

    fun refresh() {
        look = resolveLook(prefs, systemDark)
        startScreen()
        tick++
        // no step goes on by itself: once Ember is on and is the keyboard, Turn on shows Next
        wasReady = ready()
    }

    private var startMode: Pair<app.hearth.ember.firelight.FireMode, Boolean>? = null

    /**
     * Android's start screen for the next start, in the theme Ember shows now (Android keeps the choice; before Android 12
     * it is only the background colour). This window's own background goes with it, so nothing dark flashes before Light.
     */
    private fun startScreen() {
        val pal = look.pal.fire()
        // with "Follow system" Android chooses itself at the next start
        val follows = prefs.theme == ThemeMode.SYSTEM && !(prefs.matchHearth && HearthLook.load(prefs.hearthLook) != null)
        if (pal.mode to follows == startMode) return
        startMode = pal.mode to follows
        window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(pal.bg.toArgb()))
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            val theme = if (follows) R.style.EmberSystem else when (pal.mode) {
                app.hearth.ember.firelight.FireMode.Dark -> R.style.Ember
                app.hearth.ember.firelight.FireMode.Amoled -> R.style.EmberAmoled
                app.hearth.ember.firelight.FireMode.Light -> R.style.EmberLight
            }
            // only how the next start looks: never a reason to fail
            runCatching { splashScreen.setSplashScreenTheme(theme) }
        }
    }

    /**
     * Android's navigation strip is hidden, as in Hearth (a swipe from the bottom brings it back for a moment); the status
     * bar stays, so Android keeps showing the time and battery. The bottom bar then sits on the screen's edge, as the guide has it.
     */
    private fun hideNavigation() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.navigationBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    // ---------------------------------------------------------------- sounds

    /**
     * Firelight's menu sounds (the kit's table): Move when the focus moves, Edge where it can't go further, Tab for L1
     * and R1, Select for A, Back for B; a tap sounds like the button that does the same. Focus that jumps by itself is silent. Off with "Interface
     * sounds"; as loud as Android's media volume, or as Hearth's Sound volume with "Follow Hearth's Sound volume".
     */
    fun sound(s: FireSound) {
        if (!prefs.menuSounds) return
        heard?.invoke(s)
        FireSounds.volume = emberVolume(prefs)
        FireSounds.play(s)
    }

    /** The bars of the screen in the colours of the theme, with icons that can be read on them; under a window's dimmed layer as dark as the rest ([dim]). */
    @Suppress("DEPRECATION")
    fun colorBars(pal: Pal, dim: androidx.compose.ui.graphics.Color?) {
        val bar = (dim?.compositeOver(pal.bg) ?: pal.bg).toArgb()
        window.statusBarColor = bar
        window.navigationBarColor = bar
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !pal.dark
            isAppearanceLightNavigationBars = !pal.dark
        }
    }

    // ---------------------------------------------------------------- setup

    private fun go(to: SetupStep) {
        // back never stops at "Turn on" again once that is done
        step?.let { if (it != SetupStep.TURN_ON || !ready()) trail = trail + it }
        if (to == SetupStep.READY) {
            // the letters shown in the setup are now chosen, also when nobody tapped one
            prefs.layout = prefs.letters.name
            prefs.setupDone = true
        }
        step = to
    }

    fun next() {
        when (step) {
            SetupStep.WELCOME -> if (hearthHere) go(SetupStep.HEARTH) else afterWelcome()
            SetupStep.HEARTH -> afterWelcome()
            SetupStep.TURN_ON -> go(keyPages().first())
            SetupStep.CONFIRM -> { confirmAnswered = false; // from the settings too the letter is asked for after the press, unless Hearth sends it
                if (!fromSettings) go(keyPages().let { it[it.indexOf(SetupStep.CONFIRM) + 1] }) else if (prefs.hearthSetsLetter) openSettings() else go(SetupStep.LETTER) }
            SetupStep.LETTER -> if (fromSettings) openSettings() else go(SetupStep.LAYOUT)
            SetupStep.LAYOUT -> go(if (lookHere) SetupStep.LOOK else SetupStep.TOUR_TYPE)
            SetupStep.LOOK -> go(SetupStep.TOUR_TYPE)
            SetupStep.TOUR_TYPE -> go(SetupStep.TOUR_SHORTCUTS)
            SetupStep.TOUR_SHORTCUTS -> go(SetupStep.TOUR_EDIT)
            SetupStep.TOUR_EDIT -> go(SetupStep.TRY)
            SetupStep.TRY -> if (fromSettings) openSettings() else go(SetupStep.READY)
            SetupStep.READY -> if (again) openSettings() else finish()
            null -> {}
        }
    }

    private val hearthHere: Boolean get() = HearthTheme.status == HearthTheme.Status.FOUND

    /** The step "Look" is in the setup: without Hearth, or while Match Hearth is off. Its own page counts as long as it is open. */
    private val lookHere: Boolean get() = !(prefs.matchHearth && HearthTheme.status != HearthTheme.Status.MISSING) || step == SetupStep.LOOK

    /** The names of the setup's steps, for the panel and "STEP n OF m". */
    val stepNames: List<String> get() = listOfNotNull("Welcome", "Turn on", "Your keys", if (lookHere) "Look" else null, "Tour and try", "Done")

    private fun afterWelcome() = go(if (ready()) keyPages().first() else SetupStep.TURN_ON)

    /**
     * The pages of "Your keys": the confirm button only when nobody was asked on the first step (Next was tapped there) and
     * Hearth doesn't say, the letter on it unless Hearth sends it, and the letters to type with. On a narrow screen without
     * a controller there is nothing to ask about buttons.
     */
    private fun keyPages(): List<SetupStep> = buildList {
        if (hintsShown) {
            if (!confirmAsked && !prefs.hearthSetsConfirm) add(SetupStep.CONFIRM)
            if (!prefs.hearthSetsLetter) add(SetupStep.LETTER)
        }
        add(SetupStep.LAYOUT)
    }

    /** Where [s] is among the pages of its step, and how many there are: "STEP 1 OF 6 · 2 OF 2". */
    fun pageOf(s: SetupStep): Pair<Int, Int> = when (s) {
        SetupStep.WELCOME -> 0 to if (hearthHere) 2 else 1
        SetupStep.HEARTH -> 1 to 2
        SetupStep.CONFIRM, SetupStep.LETTER, SetupStep.LAYOUT -> keyPages().let { it.indexOf(s).coerceAtLeast(0) to it.size }
        else -> 0 to 1
    }

    /** Chooses the letters; Next goes on. */
    fun chooseLayout(l: LetterLayout) {
        prefs.layout = l.name
        refresh()
    }

    /** Ember knows the confirm button on the first step only with Hearth's button layout; otherwise the first step asks for it. */
    val confirmKnown: Boolean get() = prefs.hearthSetsConfirm && hearthHere

    val canGoBack: Boolean get() = step != null && (trail.isNotEmpty() || fromSettings || again)

    fun back() {
        if (step == SetupStep.CONFIRM) confirmAnswered = false
        val before = trail.lastOrNull()
        if (before == null) { if (fromSettings || again) openSettings(); return }
        trail = trail.dropLast(1)
        step = before
    }

    // skipping leaves out the practice field as well: from the settings it goes back there, in the setup on to the last page
    fun skipTour() = if (fromSettings) openSettings() else go(SetupStep.READY)

    /** For the setup without a controller: no question about buttons, straight on to the letters. */
    fun onlyTouch() = if (fromSettings) openSettings() else go(SetupStep.LAYOUT)

    fun openSettings() {
        trail = emptyList()
        fromSettings = false
        again = false
        step = null
        refresh()
    }

    /** Opens [part] of the setup from the settings' row [row], which has the focus again afterwards. */
    fun openFromSettings(part: SetupStep, row: String) {
        leave(row)
        trail = emptyList()
        tourPitch = null
        fromSettings = true
        step = part
    }

    /** The whole setup once more, from the settings. Every setting stays as it is; the choices show what is set now. */
    fun runSetupAgain(row: String) {
        leave(row)
        trail = emptyList()
        tourPitch = null
        fromSettings = false
        confirmAsked = false
        confirmAnswered = false
        again = true
        step = SetupStep.WELCOME
    }

    /** The confirm step's answer: taken and shown; Next goes on. */
    private fun chooseConfirm(right: Boolean) {
        prefs.confirmRight = right
        if (fromSettings) prefs.hearthLayout = false
        confirmAnswered = true
        refresh()
    }

    /** The first step's press: it sets the confirm button and starts the setup. */
    private fun startWith(right: Boolean) {
        prefs.confirmRight = right
        prefs.hearthLayout = false
        confirmAsked = true
        refresh()
        sound(FireSound.Select)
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
        // a device without root says so at once: then only the chime is heard. Where the answer takes longer the press is heard first
        val view = window.decorView
        val press = Runnable { sound(FireSound.Select) }
        view.postDelayed(press, 150)
        Thread {
            val ok = try {
                val p = Runtime.getRuntime().exec(arrayOf(su, "-c", "ime enable $imeId && ime set $imeId"))
                p.waitFor() == 0
            } catch (_: Exception) {
                false
            }
            runOnUiThread {
                if (!ok) { view.removeCallbacks(press); say("No root access. Use Android\u2019s list instead.", ok = false) }
                refresh()
            }
        }.start()
    }

    // ---------------------------------------------------------------- controller

    private var confirmDown = 0

    /** A, B and Start, while they are down and went down in Ember. Forgotten when Ember goes to the back. */
    private val pressedHere = HashSet<Int>()

    /**
     * Whether [event] belongs to a press that began in Ember. They all act when they are let go, so one that went down in another app, and is let go
     * here, must do nothing; nor does one that Android cancels.
     */
    private fun beganHere(event: KeyEvent): Boolean = when {
        event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0 -> { pressedHere += event.keyCode; true }
        event.action == KeyEvent.ACTION_UP -> pressedHere.remove(event.keyCode) && !event.isCanceled
        else -> event.keyCode in pressedHere
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        byTouch = false
        val hintsBefore = hintsShown
        FireController.onKey(event)
        val code = event.keyCode
        if ((code == KeyEvent.KEYCODE_BUTTON_A || code == KeyEvent.KEYCODE_BUTTON_B || code == KeyEvent.KEYCODE_BUTTON_START) && !beganHere(event)) return true
        val right = look.confirmRight
        val confirm = if (right) KeyEvent.KEYCODE_BUTTON_B else KeyEvent.KEYCODE_BUTTON_A
        val back = if (right) KeyEvent.KEYCODE_BUTTON_A else KeyEvent.KEYCODE_BUTTON_B
        if (about) return aboutKey(event, confirm, back)
        if (licences) return licencesKey(event, confirm, back)
        pick?.let { return pickKey(it, event, confirm, back) }
        val now = step
        val aOrB = code == KeyEvent.KEYCODE_BUTTON_A || code == KeyEvent.KEYCODE_BUTTON_B
        val press = event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0

        // the first step asks for the confirm button (unless Hearth's button layout gives it): the press that starts the
        // setup sets A and B, so from the second step on A selects and B goes back everywhere
        // the press that shows Ember there is a controller only brings up the question: nobody was asked for the button yet
        if (now == SetupStep.WELCOME && !confirmKnown && aOrB && !hintsBefore && hintsShown) { confirmDown = 0; return true }
        if (now == SetupStep.WELCOME && !confirmKnown && hintsShown && aOrB) {
            if (press) confirmDown = code
            if (event.action == KeyEvent.ACTION_UP && confirmDown == code) { confirmDown = 0; startWith(code == KeyEvent.KEYCODE_BUTTON_B) }
            return true
        }
        if (now == SetupStep.CONFIRM && aOrB && !confirmAnswered) {
            // the whole press belongs to this page, so it counts when the button is let go; then the step waits for Next
            if (press) confirmDown = code
            if (event.action == KeyEvent.ACTION_UP && confirmDown == code) {
                confirmDown = 0
                chooseConfirm(code == KeyEvent.KEYCODE_BUTTON_B)
                sound(FireSound.Select)
            }
            return true
        }
        // the confirm button acts like the centre of the D-pad, which every focused control understands
        if (code == confirm) {
            // silent on a row where it does nothing; a button that leads back sounds like B
            if (press && deadRows.intValue == 0 && ownSound.intValue == 0) sound(if (backButtons.intValue > 0) FireSound.Back else FireSound.Select)
            return super.dispatchKeyEvent(
                KeyEvent(event.downTime, event.eventTime, event.action, KeyEvent.KEYCODE_DPAD_CENTER, event.repeatCount, event.metaState, event.deviceId, 0, event.flags, event.source),
            )
        }
        when (code) {
            back -> {
                if (press) sound(FireSound.Back)
                if (event.action == KeyEvent.ACTION_UP) onBackPressedDispatcher.onBackPressed()
                return true
            }
            // Start closes the settings from anywhere, skips the tour, and cancels the question for the confirm button, where A and B are both the answer
            KeyEvent.KEYCODE_BUTTON_START -> {
                if (event.action == KeyEvent.ACTION_UP) when (now) {
                    null -> { sound(FireSound.Back); finish() }
                    SetupStep.TOUR_TYPE, SetupStep.TOUR_SHORTCUTS, SetupStep.TOUR_EDIT -> { sound(FireSound.Back); skipTour() }
                    SetupStep.CONFIRM -> if (fromSettings && !confirmAnswered) { sound(FireSound.Back); onlyTouch() }
                    else -> {}
                }
                return true
            }
            KeyEvent.KEYCODE_BUTTON_L1, KeyEvent.KEYCODE_BUTTON_R1 -> {
                if (now == null && press) {
                    // on a page they switch pages; on the cards they open the page that was open last
                    val d = if (code == KeyEvent.KEYCODE_BUTTON_L1) -1 else 1
                    sound(FireSound.Tab)
                    parkFocus()
                    if (detail) tab = (tab + d + PAGES) % PAGES
                    detail = true
                }
                return true
            }
            // moving: a tick when the focus moves, a soft bump where it can't go further
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                if (event.action != KeyEvent.ACTION_DOWN) return super.dispatchKeyEvent(event)
                val moved = super.dispatchKeyEvent(event)
                sound(if (moved) FireSound.Move else FireSound.Edge)
                return moved
            }
        }
        return super.dispatchKeyEvent(event)
    }

    /** Opens the list of "Controller", on the choice in use. */
    fun openControllerList() { controllerList = prefs.controllerMode.ordinal }

    /** Closes the list; [choice] is the row chosen in it, 3 (Cancel) changes nothing. */
    fun closeControllerList(choice: Int) {
        FireControllerMode.entries.getOrNull(choice)?.let { prefs.controllerMode = it }
        controllerList = -1
        refresh()
    }

    /** Opens the setup's list of themes, on the one in use. */
    fun openThemeList() { themeList = prefs.theme.ordinal }

    /** Closes it; [choice] is the row chosen in it, 4 (Cancel) changes nothing. */
    fun closeThemeList(choice: Int) {
        if (choice in emberThemes.indices) chooseTheme(choice)
        themeList = -1
    }

    /** A theme of Ember's own: Match Hearth goes off with it. */
    fun chooseTheme(i: Int) { prefs.themeIndex = i; prefs.matchHearth = false; refresh() }

    /**
     * The buttons while a list of choices is open ([pick]): up and down move in it, confirm chooses, back closes it. As with
     * the licences the rest do nothing, and closing waits for the release, so no part of the press reaches the settings.
     */
    private fun pickKey(list: Pick, event: KeyEvent, confirm: Int, back: Int): Boolean {
        val up = event.action == KeyEvent.ACTION_UP
        when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN -> if (!up) {
                val to = list.at + if (event.keyCode == KeyEvent.KEYCODE_DPAD_UP) -1 else 1
                if (to in 0..list.cancel) { list.move(to); sound(FireSound.Move) } else sound(FireSound.Edge)
            }
            confirm, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER ->
                if (up) { sound(if (list.at == list.cancel) FireSound.Back else FireSound.Select); list.close(list.at) }
            back -> if (up) { sound(FireSound.Back); list.close(list.cancel) }
            else -> return keptFromBehind(event)
        }
        return true
    }

    /** The buttons while "About Ember" is open: up and down scroll, confirm (Close has the focus) and back close it. */
    private fun aboutKey(event: KeyEvent, confirm: Int, back: Int): Boolean {
        val down = event.action == KeyEvent.ACTION_DOWN
        when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> if (down) textScroll?.invoke(-1, event.repeatCount > 0)
            KeyEvent.KEYCODE_DPAD_DOWN -> if (down) textScroll?.invoke(1, event.repeatCount > 0)
            confirm, back, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER ->
                if (!down) { sound(FireSound.Back); about = false }
            else -> return keptFromBehind(event)
        }
        return true
    }

    /** Opens the licences, on Ember's own. */
    fun openLicences() { licenceOpen = false; showLicence(0); licences = true }

    /** Puts the focus on row [i] of the licences; its text starts at the top. */
    fun showLicence(i: Int) { licence = i; licenceBack = false; licenceText = androidx.compose.foundation.ScrollState(0) }

    /** On a narrow screen: opens the text of the row with the focus. */
    fun openLicence() { licenceOpen = true }

    /** One step back: from a text's own page to the list, from the list to the settings. */
    fun leaveLicences() {
        if (licencesNarrow && licenceOpen) { licenceOpen = false; licenceBack = false } else licences = false
    }

    /**
     * The buttons while the licences are open: up and down move in the list (above its first row is the back button), L1 and R1
     * scroll the text beside it. On a narrow screen confirm opens a text on its own page, where up and down scroll too. The rest do
     * nothing, and confirm and back wait for the release, so no part of a press reaches the settings.
     */
    private fun licencesKey(event: KeyEvent, confirm: Int, back: Int): Boolean {
        val down = event.action == KeyEvent.ACTION_DOWN
        val held = event.repeatCount > 0
        val reading = licencesNarrow && licenceOpen
        when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> if (down) when {
                licenceBack -> sound(FireSound.Edge)
                // held, a text stops at its top; the next press goes on to the back button
                reading && (licenceText.canScrollBackward || held) -> textScroll?.invoke(-1, held)
                reading || licence == 0 -> { licenceBack = true; sound(FireSound.Move) }
                else -> { showLicence(licence - 1); sound(FireSound.Move) }
            }
            KeyEvent.KEYCODE_DPAD_DOWN -> if (down) when {
                licenceBack -> { licenceBack = false; sound(FireSound.Move) }
                reading -> textScroll?.invoke(1, held)
                licence == licenceList.lastIndex -> sound(FireSound.Edge)
                else -> { showLicence(licence + 1); sound(FireSound.Move) }
            }
            KeyEvent.KEYCODE_BUTTON_L1 -> if (down && (reading || !licencesNarrow)) textScroll?.invoke(-1, held)
            KeyEvent.KEYCODE_BUTTON_R1 -> if (down && (reading || !licencesNarrow)) textScroll?.invoke(1, held)
            confirm, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> if (!down) when {
                licenceBack -> { sound(FireSound.Back); leaveLicences() }
                licencesNarrow && !reading -> { sound(FireSound.Select); openLicence() }
            }
            back -> if (!down) { sound(FireSound.Back); leaveLicences() }
            else -> return keptFromBehind(event)
        }
        return true
    }

    /** A button that does nothing over the settings; Android's own Back, the volume keys and so on keep working. */
    private fun keptFromBehind(event: KeyEvent): Boolean {
        val ours = KeyEvent.isGamepadButton(event.keyCode) || event.keyCode == KeyEvent.KEYCODE_DPAD_LEFT ||
            event.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT || event.keyCode == KeyEvent.KEYCODE_TAB
        return ours || super.dispatchKeyEvent(event)
    }

    // ---------------------------------------------------------------- the page on GitHub

    /** Opens Ember's page in the browser; Ember itself has no internet permission. */
    fun openSource() {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://$SOURCE_PAGE")))
            sound(FireSound.Select)
        } catch (_: Exception) {
            say("No app opens web pages. Install a browser.", ok = false)
        }
    }

    companion object {
        /** The page that was open last, for the card that has the focus when the settings open. Only in memory: after a new start it is the first one. */
        internal var lastPage = 0
        /** The settings pages: Typing, Try it, Hearth, Look and sound, Controls, System. */
        const val PAGES = 6
        /** Ember's page on GitHub, as the row "Source code" shows it. */
        const val SOURCE_PAGE = "github.com/robsretroroom/ember_keyboard"
    }
}
