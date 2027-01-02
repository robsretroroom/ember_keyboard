package app.hearth.ember

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import app.hearth.ember.firelight.*
import app.hearth.ember.firelight.ember.*

/** Draws Ember's Firelight keyboard and settings with the canvas's sample data at 1280 by 720, to compare with the canvas. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h720dp-land-mdpi", application = android.app.Application::class)
class FirelightShotsTest {
    @get:org.junit.Rule(order = -1) val quick = QuickClock()
    @get:org.junit.Rule(order = -2) val fresh = FreshFrames()

    @get:Rule(order = 0)
    val register =
        object : org.junit.rules.TestWatcher() {
            override fun starting(description: org.junit.runner.Description) {
                val app = org.robolectric.RuntimeEnvironment.getApplication()
                org.robolectric.Shadows.shadowOf(app.packageManager).addActivityIfNotPresent(
                    android.content.ComponentName(app, androidx.activity.ComponentActivity::class.java),
                )
            }
        }

    @get:Rule(order = 1)
    val rule = createComposeRule()

    private fun board(name: String, content: @Composable (FirePal) -> Unit) {
        val pal = firePal(FireMode.Dark)
        rule.setContent { EmberFireType { FireBackdrop(pal) { content(pal) } } }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/screens/$name.png")
    }

    @Test fun letters() = board("ember_letters") { pal ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            FireEmberKeyboard(pal, EmberLetters, 1 to 3, "Letters", listOf(FireHint("A", "Type"), FireHint("X", "Delete"), FireHint("Y", "Space"), FireHint("B", "Close"), FireHint("L1", "Shift"), FireHint("R1", "?123"), FireHint("Start", "Search")))
        }
    }

    @Test fun edit() = board("ember_edit") { pal ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            FireEmberKeyboard(pal, EmberEditTools, 0 to 4, "Edit tools · selecting", listOf(FireHint("A", "Press"), FireHint("X", "Delete"), FireHint("Y", "Select"), FireHint("B", "Letters"), FireHint("Select", "Edit tools"), FireHint("Start", "Go")))
        }
    }

    @Test fun settings() = board("settings_ember") { pal ->
        FireSettingsHome(FireApp.Ember, "Ember", EmberSettingsCards, pal, 0, barLeft = { FireButton("Search settings", pal, false, height = 42.dp) })
    }

    @Test fun numbers() = board("ember_numbers") { pal ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            FireEmberKeyboard(pal, EmberNumbers, 1 to 4, "Numbers and symbols", listOf(FireHint("A", "Type"), FireHint("X", "Delete"), FireHint("Y", "Space"), FireHint("B", "Close"), FireHint("L1", "More"), FireHint("R1", "ABC"), FireHint("Start", "Search")))
        }
    }

    @Test fun symbols() = board("ember_symbols") { pal ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            FireEmberKeyboard(pal, EmberSymbols, 1 to 1, "More symbols", listOf(FireHint("A", "Type"), FireHint("X", "Delete"), FireHint("Y", "Space"), FireHint("B", "Close"), FireHint("L1", "?123"), FireHint("R1", "ABC"), FireHint("Start", "Search")))
        }
    }

    @Test fun accents() = board("ember_accents") { pal ->
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                FireEmberKeyboard(pal, EmberLetters, 2 to 1, "Letters · accents of a", listOf(FireHint("A", "Type"), FireHint("◀▶", "Choose"), FireHint("B", "Cancel")))
            }
            FireEmberAccents(EmberAccentsOf.getValue('a'), 3, pal, Modifier.padding(start = 120.dp, top = 300.dp))
        }
    }

    @Test fun setTyping() = board("set_typing") { pal ->
        FireSettingsPage(
            FireApp.Ember, "Ember", "Typing", fireSettingsTabs(EmberSettingsCards), fireSettingsTabIndex(0), pal,
            barLeft = { FireButton("Search settings", pal, false, height = 42.dp) },
            about = { FireAboutPanel("Language and layout", "Ember switches layout with L3. Each layout keeps its own accents.", pal) },
        ) {
            FireSettingGroup("Layout", pal)
            FireSettingRow("Language and layout", pal, true, sub = "English (US) · QWERTY") { FireSettingValue("Change", pal, true) }
            FireSettingRow("Number row", pal, false, sub = "Digits above the letters") { FireSwitch(true, pal) }
            FireSettingRow("Accents", pal, false, sub = "Hold a letter, or press Y on it") { FireSettingValue("Hold", pal, false) }
            FireSettingGroup("Typing", pal)
            FireSettingRow("Suggestions", pal, false, sub = "Off: Ember never learns what you type") { FireSwitch(false, pal) }
            FireSettingRow("Auto capital", pal, false, sub = "After a full stop") { FireSwitch(true, pal) }
        }
    }


    /** Ember's real keyboard, drawn by its own code with the kit, to compare with "Ember — Letters". */
    @Test fun realKeyboard() = board("ember_real_letters") { _ ->
        val kb = app.hearth.ember.Kb().apply { row = 1; col = 3; enter = app.hearth.ember.EnterInfo("Search", app.hearth.ember.Ic.Search, null) }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) { app.hearth.ember.KeyboardView(kb, onKey = { _, _ -> }, onHint = {}) }
    }

    // the other letter layouts: German QWERTZ and French AZERTY
    @Test fun realQwertz() = board("ember_real_qwertz") { _ ->
        val kb = app.hearth.ember.Kb().apply { row = 1; col = 3; layout = app.hearth.ember.LetterLayout.QWERTZ; enter = app.hearth.ember.EnterInfo("Search", app.hearth.ember.Ic.Search, null) }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) { app.hearth.ember.KeyboardView(kb, onKey = { _, _ -> }, onHint = {}) }
    }

    @Test fun realAzerty() = board("ember_real_azerty") { _ ->
        val kb = app.hearth.ember.Kb().apply { row = 1; col = 3; layout = app.hearth.ember.LetterLayout.AZERTY; enter = app.hearth.ember.EnterInfo("Search", app.hearth.ember.Ic.Search, null) }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) { app.hearth.ember.KeyboardView(kb, onKey = { _, _ -> }, onHint = {}) }
    }

    // the emoji: Recent first, then the groups; L2 and R2 at the ends of the tabs
    @Test fun realEmoji() = board("ember_real_emoji") { _ ->
        val kb = app.hearth.ember.Kb().apply {
            layer = app.hearth.ember.Layer.EMOJI
            emojiGroups = listOf("Recent" to "😀 😂 👍 🔥 🎮 🕹️ 👾 🏆 ❤️ ✨ 🎉 💯".split(' ')) + app.hearth.ember.EMOJI_GROUPS.map { (n, l) -> n to l.split(' ') }
            emojiGroup = 1
            row = 1; col = 2
            enter = app.hearth.ember.EnterInfo("Send", app.hearth.ember.Ic.Next, null)
        }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) { app.hearth.ember.KeyboardView(kb, onKey = { _, _ -> }, onHint = {}) }
    }

    // the clipboard history beside the edit tools, the second entry focused
    @Test fun realClipboard() = board("ember_real_clipboard") { _ ->
        val kb = app.hearth.ember.Kb().apply {
            layer = app.hearth.ember.Layer.EDIT
            clips = listOf("alex@example.com  ·  2 min", "https://retroachievements.org/game/1234  ·  12 min", "7E09C2:63  ·  58 min")
            row = 1; col = 8
        }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) { app.hearth.ember.KeyboardView(kb, onKey = { _, _ -> }, onHint = {}) }
    }

    @Test fun realSymbols() = board("ember_real_symbols") { _ ->
        val kb = app.hearth.ember.Kb().apply { layer = app.hearth.ember.Layer.SYMBOLS; row = 4; col = 2 }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) { app.hearth.ember.KeyboardView(kb, onKey = { _, _ -> }, onHint = {}) }
    }

    @Test fun realEditTools() = board("ember_real_edit") { _ ->
        val kb = app.hearth.ember.Kb().apply { layer = app.hearth.ember.Layer.EDIT; row = 1; col = 1 }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) { app.hearth.ember.KeyboardView(kb, onKey = { _, _ -> }, onHint = {}) }
    }

    /**
     * The real app, started as on a device with no data of its own yet, and drawn as it is. As screens move to Firelight,
     * these pictures show the real thing next to the boards. A screen that needs saved data or a device feature may draw
     * its first-run or empty state. A test that fails here fails the job.
     */
    private fun real(name: String, activity: Class<out android.app.Activity>) {
        val a = org.robolectric.Robolectric.buildActivity(activity).setup().get()
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(6))
        a.window.decorView.captureRoboImage("build/screens/$name.png")
    }

    @Test fun realSettings() = real("real_settings", app.hearth.ember.SettingsActivity::class.java)

    /**
     * Ember's own settings screen in a state. [prefs] is set before the screen opens (the setup counts as done unless it
     * says otherwise); [state] is the screen's saved state, so it opens straight in that state, as after a turn of the
     * screen: "step" (a SetupStep's ordinal, -1 for the settings), "tab", "detail", "settingsAnyway", "about", "licences".
     * [press]: buttons pressed once it is open.
     */
    private fun realEmber(name: String, prefs: (app.hearth.ember.Prefs) -> Unit = {}, press: List<android.view.KeyEvent> = emptyList(), touch: Boolean = false, then: (app.hearth.ember.SettingsActivity) -> Unit = {}, draw: (android.view.View) -> Unit = { it.captureRoboImage("build/screens/$name.png") }, state: android.os.Bundle.() -> Unit = {}) {
        // not called "app": that name would hide the package app.hearth.ember
        val ctx = org.robolectric.RuntimeEnvironment.getApplication()
        app.hearth.ember.Prefs(ctx).apply { setupDone = true; prefs(this) }
        // Ember remembers its last page until it is closed: each picture starts Ember anew
        app.hearth.ember.SettingsActivity.lastPage = 0
        val saved = android.os.Bundle().apply { putInt("step", -1); state() }
        // drawn as with a controller (not in touch mode), so the focused item shows: Compose's clickables take focus only then
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().setInTouchMode(touch)
        val open = org.robolectric.Robolectric.buildActivity(app.hearth.ember.SettingsActivity::class.java)
            .create(saved).start().postCreate(saved).resume().visible()
        val a = open.get()
        // what is measured after the first frame (the tour's lit element) changes state: let Compose apply it and draw again
        val looper = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
        repeat(3) {
            looper.idleFor(java.time.Duration.ofSeconds(2))
            androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
            runCatching { rule.waitForIdle() }
        }
        press.forEach { key ->
            a.dispatchKeyEvent(key)
            a.dispatchKeyEvent(android.view.KeyEvent.changeAction(key, android.view.KeyEvent.ACTION_UP))
            looper.idleFor(java.time.Duration.ofSeconds(2))
            androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
            runCatching { rule.waitForIdle() }
        }
        then(a)
        androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        looper.idleFor(java.time.Duration.ofMillis(300))
        runCatching { rule.waitForIdle() }
        draw(a.window.decorView)
        open.pause().stop().destroy()
    }

    /**
     * Draws [shot] as if Hearth were installed and had answered, so the rows it sets are locked ("Set in Hearth"). The
     * test has no Hearth to ask: its last answer is put in place, and Ember is kept from asking again meanwhile.
     */
    private fun withHearth(shot: () -> Unit) {
        val theme = app.hearth.ember.HearthTheme
        fun field(name: String) = theme.javaClass.getDeclaredField(name).apply { isAccessible = true }
        fun set(status: app.hearth.ember.HearthTheme.Status, there: Boolean) {
            field("status").set(theme, status)
            field("installed").setBoolean(theme, there)
            // a question that is still running: refresh() then only notes that it should ask again
            field("running").setBoolean(theme, there)
            field("again").setBoolean(theme, false)
        }
        // let a question of an earlier test end first, or its answer (no Hearth) would come in between
        (field("io").get(theme) as java.util.concurrent.ExecutorService).submit { }.get()
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        set(app.hearth.ember.HearthTheme.Status.FOUND, true)
        try { shot() } finally { set(app.hearth.ember.HearthTheme.Status.UNKNOWN, false) }
    }

    private fun key(code: Int, meta: Int = 0) = android.view.KeyEvent(0L, 0L, android.view.KeyEvent.ACTION_DOWN, code, 0, meta)

    /** Both Hearth switches on, with Hearth's dark theme and its confirm button at the bottom. */
    private val followHearth: (app.hearth.ember.Prefs) -> Unit = {
        it.matchHearth = true
        it.hearthLayout = true
        it.hearthLook = app.hearth.ember.HearthLook(app.hearth.ember.palette(app.hearth.ember.ThemeMode.DARK, 0), "dark", "Amber").save()
        it.hearthConfirm = "bottom"
        it.menuSounds = false
    }

    private fun page(n: Int): android.os.Bundle.() -> Unit = { putInt("tab", n); putBoolean("detail", true) }

    // the settings: the cards, and each page behind them
    @Test fun realSettingsHome() = realEmber("real_settings_home") { putBoolean("settingsAnyway", true) }
    // in the test Ember is neither on nor chosen, so the settings first show "Ember is turned off"
    @Test fun realNotYourKeyboard() = realEmber("real_not_your_keyboard")
    @Test fun realSetTyping() = realEmber("real_set_typing", state = page(0))
    @Test fun realSetTry() = realEmber("real_set_try", state = page(1))
    @Test fun realSetHearth() = realEmber("real_set_hearth", state = page(2))
    @Test fun realSetLook() = realEmber("real_set_look", state = page(3))
    @Test fun realSetControls() = realEmber("real_set_controls", state = page(4))
    @Test fun realSetSystem() = realEmber("real_set_system", state = page(5))

    // Try it opened from the settings: the settings header, no setup panel
    @Test fun realTryFromSettings() = realEmber("real_try_from_settings") {
        putInt("step", app.hearth.ember.SetupStep.TRY.ordinal)
        putBoolean("fromSettings", true)
    }

    // the licences
    @Test fun realLicences() = realEmber("real_licences") { page(5)(this); putBoolean("licences", true) }

    // the setup, step by step (a first start: the setup is not done yet), with Welcome behind each step
    private fun realSetup(name: String, step: app.hearth.ember.SetupStep, press: List<android.view.KeyEvent> = emptyList()) = realEmber(name, prefs = { it.setupDone = false }, press = press) {
        putInt("step", step.ordinal)
        if (step != app.hearth.ember.SetupStep.WELCOME) putIntArray("trail", intArrayOf(app.hearth.ember.SetupStep.WELCOME.ordinal))
    }
    @Test fun realSetupWelcome() = realSetup("real_setup_welcome", app.hearth.ember.SetupStep.WELCOME)
    @Test fun realSetupTurnOn() = realSetup("real_setup_turn_on", app.hearth.ember.SetupStep.TURN_ON)
    @Test fun realSetupLayout() = realSetup("real_setup_layout", app.hearth.ember.SetupStep.LAYOUT)
    @Test fun realSetupHearth() = realSetup("real_setup_hearth", app.hearth.ember.SetupStep.HEARTH)
    @Test fun realSetupConfirm() = realSetup("real_setup_confirm", app.hearth.ember.SetupStep.CONFIRM)
    @Test fun realSetupLetter() = realSetup("real_setup_letter", app.hearth.ember.SetupStep.LETTER)
    @Test fun realSetupTry() = realSetup("real_setup_try", app.hearth.ember.SetupStep.TRY)
    @Test fun realSetupReady() = realSetup("real_setup_ready", app.hearth.ember.SetupStep.READY)

    // the tour: the veil round the whole handheld drawing, then round the whole keyboard
    @Test fun realTourType() = realSetup("real_tour_type", app.hearth.ember.SetupStep.TOUR_TYPE)
    @Test fun realTourShortcuts() = realSetup("real_tour_shortcuts", app.hearth.ember.SetupStep.TOUR_SHORTCUTS)
    @Test fun realTourEdit() = realSetup("real_tour_edit", app.hearth.ember.SetupStep.TOUR_EDIT)

    // the same on a handheld's own screen (Retroid Pocket G2, about 830 by 467), where Ember is really used
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun realSettingsHomeHandheld() = realEmber("real_settings_home_handheld") { putBoolean("settingsAnyway", true) }
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun realSetLookHandheld() = realEmber("real_set_look_handheld", state = page(3))
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun realSetupTurnOnHandheld() = realSetup("real_setup_turn_on_handheld", app.hearth.ember.SetupStep.TURN_ON)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun realSetupLetterHandheld() = realSetup("real_setup_letter_handheld", app.hearth.ember.SetupStep.LETTER)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun realTourTypeHandheld() = realSetup("real_tour_type_handheld", app.hearth.ember.SetupStep.TOUR_TYPE)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun realTourEditHandheld() = realSetup("real_tour_edit_handheld", app.hearth.ember.SetupStep.TOUR_EDIT)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun realSetTypingHandheld() = realEmber("real_set_typing_handheld", state = page(0))
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun realSetControlsHandheld() = realEmber("real_set_controls_handheld", state = page(4))
    // a locked row ("Set in Hearth") with the focus: greyed, and no "A Select" in the bar; one row further down it is back
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun realSetLookLockedHandheld() = withHearth { realEmber("real_set_look_locked_handheld", followHearth, state = page(3)) }
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun realSetControlsLockedHandheld() = withHearth { realEmber("real_set_controls_locked_handheld", followHearth, press = listOf(key(android.view.KeyEvent.KEYCODE_DPAD_DOWN)), state = page(4)) }
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun realSetControlsAfterLockedHandheld() = withHearth {
        realEmber("real_set_controls_after_locked_handheld", followHearth, press = List(2) { key(android.view.KeyEvent.KEYCODE_DPAD_DOWN) }, state = page(4))
    }
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun realSetupWelcomeHandheld() = realSetup("real_setup_welcome_handheld", app.hearth.ember.SetupStep.WELCOME)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun realSetupLayoutHandheld() = realSetup("real_setup_layout_handheld", app.hearth.ember.SetupStep.LAYOUT)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun realSetupHearthHandheld() = realSetup("real_setup_hearth_handheld", app.hearth.ember.SetupStep.HEARTH)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun realSetupConfirmHandheld() = realSetup("real_setup_confirm_handheld", app.hearth.ember.SetupStep.CONFIRM)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun realSetupTryHandheld() = realSetup("real_setup_try_handheld", app.hearth.ember.SetupStep.TRY)
    // all four tasks done (a capital, a space, a deletion): "Next" in place of "Skip", with the same room above the bar
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun realSetupTryDoneHandheld() = realSetup(
        "real_setup_try_done_handheld", app.hearth.ember.SetupStep.TRY,
        listOf(key(android.view.KeyEvent.KEYCODE_H, android.view.KeyEvent.META_SHIFT_ON or android.view.KeyEvent.META_SHIFT_LEFT_ON), key(android.view.KeyEvent.KEYCODE_SPACE), key(android.view.KeyEvent.KEYCODE_DEL)),
    )
    // Android's status bar stays, so a handheld has about 24 less than its screen
    @Config(qualifiers = "w830dp-h443dp-land-mdpi")
    @Test fun realSetupTryStatusBarHandheld() = realSetup("real_setup_try_status_bar_handheld", app.hearth.ember.SetupStep.TRY)
    // opened from the settings: their header in place of the step line and the title, without and with the status bar
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun realTryFromSettingsHandheld() = tryFromSettings("real_try_from_settings_handheld")
    @Config(qualifiers = "w830dp-h443dp-land-mdpi")
    @Test fun realTryFromSettingsStatusBarHandheld() = tryFromSettings("real_try_from_settings_status_bar_handheld")
    private fun tryFromSettings(name: String) = realEmber(name) {
        putInt("step", app.hearth.ember.SetupStep.TRY.ordinal)
        putBoolean("fromSettings", true)
    }
    // the G2 with Ember open: about 160 of the window stay above the keys (adjustResize)
    @Config(qualifiers = "w830dp-h160dp-land-mdpi")
    @Test fun realSetupTryTypingHandheld() = realSetup("real_setup_try_typing_handheld", app.hearth.ember.SetupStep.TRY)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun realSetupReadyHandheld() = realSetup("real_setup_ready_handheld", app.hearth.ember.SetupStep.READY)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun realTourShortcutsHandheld() = realSetup("real_tour_shortcuts_handheld", app.hearth.ember.SetupStep.TOUR_SHORTCUTS)

    // the accent Flare: only the accent is colourful, everything else is grey (Light: off-white). No brown may be left.
    private val flare = app.hearth.ember.accentNames.indexOf("Flare")
    private fun flareApp(name: String, theme: app.hearth.ember.ThemeMode, setupDone: Boolean = true, state: android.os.Bundle.() -> Unit) =
        realEmber("flare_${theme.name.lowercase()}_$name", prefs = { it.theme = theme; it.accent = flare; it.setupDone = setupDone }, state = state)
    private fun flareKeys(name: String, theme: app.hearth.ember.ThemeMode, state: app.hearth.ember.Kb.() -> Unit) {
        val look = app.hearth.ember.Look(app.hearth.ember.palette(theme, flare), confirmRight = false, lettersSwapped = false)
        rule.setContent {
            EmberFireType {
                FireBackdrop(look.pal.fire()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                        app.hearth.ember.KeyboardView(app.hearth.ember.Kb().apply { this.look = look; state() }, onKey = { _, _ -> }, onHint = {})
                    }
                }
            }
        }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/screens/flare_${theme.name.lowercase()}_$name.png")
    }
    private fun flareHome(theme: app.hearth.ember.ThemeMode) = flareApp("settings_home", theme) { putBoolean("settingsAnyway", true) }
    private fun flareLook(theme: app.hearth.ember.ThemeMode) = flareApp("set_look", theme, state = page(3))
    private fun flareTry(theme: app.hearth.ember.ThemeMode) = flareApp("setup_try", theme, setupDone = false) { putInt("step", app.hearth.ember.SetupStep.TRY.ordinal) }
    private fun flareTour(theme: app.hearth.ember.ThemeMode) = flareApp("tour_type", theme, setupDone = false) { putInt("step", app.hearth.ember.SetupStep.TOUR_TYPE.ordinal) }
    private fun flareLetters(theme: app.hearth.ember.ThemeMode) = flareKeys("letters", theme) {
        row = 1; col = 3; enter = app.hearth.ember.EnterInfo("Search", app.hearth.ember.Ic.Search, null)
    }
    private fun flareClipboard(theme: app.hearth.ember.ThemeMode) = flareKeys("clipboard", theme) {
        layer = app.hearth.ember.Layer.EDIT
        clips = listOf("alex@example.com  ·  2 min", "7E09C2:63  ·  58 min")
        row = 1; col = 8
    }

    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun flareHomeDark() = flareHome(app.hearth.ember.ThemeMode.DARK)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun flareLookDark() = flareLook(app.hearth.ember.ThemeMode.DARK)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun flareTryDark() = flareTry(app.hearth.ember.ThemeMode.DARK)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun flareTourDark() = flareTour(app.hearth.ember.ThemeMode.DARK)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun flareLettersDark() = flareLetters(app.hearth.ember.ThemeMode.DARK)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun flareClipboardDark() = flareClipboard(app.hearth.ember.ThemeMode.DARK)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun flareHomeLight() = flareHome(app.hearth.ember.ThemeMode.LIGHT)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun flareLookLight() = flareLook(app.hearth.ember.ThemeMode.LIGHT)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun flareTryLight() = flareTry(app.hearth.ember.ThemeMode.LIGHT)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun flareTourLight() = flareTour(app.hearth.ember.ThemeMode.LIGHT)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun flareLettersLight() = flareLetters(app.hearth.ember.ThemeMode.LIGHT)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun flareClipboardLight() = flareClipboard(app.hearth.ember.ThemeMode.LIGHT)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun flareHomeAmoled() = flareHome(app.hearth.ember.ThemeMode.AMOLED)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun flareLookAmoled() = flareLook(app.hearth.ember.ThemeMode.AMOLED)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun flareTryAmoled() = flareTry(app.hearth.ember.ThemeMode.AMOLED)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun flareTourAmoled() = flareTour(app.hearth.ember.ThemeMode.AMOLED)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun flareLettersAmoled() = flareLetters(app.hearth.ember.ThemeMode.AMOLED)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun flareClipboardAmoled() = flareClipboard(app.hearth.ember.ThemeMode.AMOLED)

    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun realSetSystemHandheld() = realEmber("real_set_system_handheld", state = page(5))

    // a phone held upright without a controller: no hints, touch buttons in their place
    private fun phone(name: String, setupDone: Boolean = true, state: android.os.Bundle.() -> Unit) =
        realEmber("phone_$name", prefs = { it.setupDone = setupDone }, touch = true, state = state)
    private fun phoneStep(name: String, step: app.hearth.ember.SetupStep) = phone(name, setupDone = false) { putInt("step", step.ordinal); putIntArray("trail", intArrayOf(0)) }
    private fun phoneKeys(name: String, touch: Boolean, state: app.hearth.ember.Kb.() -> Unit) = board(name) { _ ->
        val kb = app.hearth.ember.Kb().apply { narrow = true; this.touch = touch; state() }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) { app.hearth.ember.KeyboardView(kb, onKey = { _, _ -> }, onHint = {}) }
    }
    private val phoneClips = listOf("alex@example.com  \u00B7  2 min", "https://retroachievements.org/game/1234  \u00B7  12 min", "7E09C2:63  \u00B7  58 min")

    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun phoneLetters() = phoneKeys("phone_letters", touch = true) { row = -1 }
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun phoneClipboard() = phoneKeys("phone_clipboard", touch = true) { layer = app.hearth.ember.Layer.EDIT; clips = phoneClips; row = -1 }
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun phoneClipboardController() = phoneKeys("phone_clipboard_controller", touch = false) { layer = app.hearth.ember.Layer.EDIT; clips = phoneClips; row = 0; col = 1 }
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun phoneHome() = phone("settings_home") { putBoolean("settingsAnyway", true) }
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun phoneControls() = phone("set_controls", state = page(4))
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun phoneSystem() = phone("set_system", state = page(5))
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun phoneLook() = phone("set_look", state = page(3))
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun phoneWelcome() = phone("setup_welcome", setupDone = false) { putInt("step", app.hearth.ember.SetupStep.WELCOME.ordinal) }
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun phoneTour() = phoneStep("tour_shortcuts", app.hearth.ember.SetupStep.TOUR_SHORTCUTS)
    // the narrowest usual phone, and the longest of the three buttons ("Try it")
    @Config(qualifiers = "w360dp-h780dp-port-mdpi")
    @Test fun phoneTourEdit() = phoneStep("tour_edit", app.hearth.ember.SetupStep.TOUR_EDIT)

    // Hearth sends the letter too: both are locked
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun realSetControlsLetterLockedHandheld() = withHearth {
        realEmber("real_set_controls_letter_locked_handheld", { followHearth(it); it.hearthLetter = "B" }, press = List(2) { key(android.view.KeyEvent.KEYCODE_DPAD_DOWN) }, state = page(4))
    }
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun realSetControllerListHandheld() = realEmber("real_set_controller_list_handheld", press = listOf(key(android.view.KeyEvent.KEYCODE_BUTTON_A)), state = page(4))
    // "Your keys" after the press on the first step, on a German device, and the page of Hearth on a phone
    @Config(qualifiers = "de-w830dp-h467dp-land-mdpi")
    @Test fun realSetupLayoutGermanHandheld() = realEmber("real_setup_layout_german_handheld", prefs = { it.setupDone = false; it.layout = "" }) {
        putInt("step", app.hearth.ember.SetupStep.LAYOUT.ordinal); putIntArray("trail", intArrayOf(0)); putBoolean("confirmAsked", true)
    }
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun phoneSetupHearth() = phoneStep("setup_hearth", app.hearth.ember.SetupStep.HEARTH)
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun phoneControllerList() = phone("controller_list") { page(4)(this); putInt("controllerList", 0) }

    // cards beside each other are equally high, also when only one of them needs another line
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun phoneSetupTurnOn() = phoneStep("setup_turn_on", app.hearth.ember.SetupStep.TURN_ON)
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun phoneSetupLayout() = phoneStep("setup_layout", app.hearth.ember.SetupStep.LAYOUT)
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun phoneSetupLetter() = realEmber("phone_setup_letter_controller", prefs = { it.setupDone = false; it.controllerMode = app.hearth.ember.firelight.FireControllerMode.On }) {
        putInt("step", app.hearth.ember.SetupStep.LETTER.ordinal); putIntArray("trail", intArrayOf(0))
    }
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun phoneSetupTry() = phoneStep("setup_try", app.hearth.ember.SetupStep.TRY)

    // ---- 0.3.0-rc11: the step "Look", the circles on narrow screens, Try it without buttons, the key popups

    private fun look(name: String, prefs: (app.hearth.ember.Prefs) -> Unit = {}, press: List<Int> = emptyList(), touch: Boolean = false) =
        realEmber(name, prefs = { it.setupDone = false; prefs(it) }, press = press.map { key(it) }, touch = touch) {
            putInt("step", app.hearth.ember.SetupStep.LOOK.ordinal); putIntArray("trail", intArrayOf(0))
        }
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun realSetupLookHandheld() = look("real_setup_look_handheld")
    // Android's status bar takes 24; the focus on Blue, Amber chosen
    @Config(qualifiers = "w830dp-h443dp-land-mdpi")
    @Test fun realSetupLookFocusHandheld() = look("real_setup_look_focus_handheld", press = listOf(android.view.KeyEvent.KEYCODE_DPAD_DOWN, android.view.KeyEvent.KEYCODE_DPAD_RIGHT))
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun flareSetupLook() = look("flare_dark_setup_look", { it.accent = flare })
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun squareSetupLook() = look("square_setup_look")
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun phoneSetupLook() = look("phone_setup_look", touch = true)
    @Config(qualifiers = "w360dp-h780dp-port-mdpi")
    @Test fun phoneSetupLook360() = look("phone_360_setup_look", press = List(1) { android.view.KeyEvent.KEYCODE_DPAD_DOWN } + List(2) { android.view.KeyEvent.KEYCODE_DPAD_LEFT }, touch = true)
    @Config(qualifiers = "w320dp-h640dp-port-mdpi")
    @Test fun phoneSetupLook320() = look("phone_320_setup_look", touch = true)
    // the settings' circles, with the first colour focused, so its ring at the edge of a phone is seen
    private fun circles(name: String, left: Int = 0) = realEmber(name, press = List(4) { key(android.view.KeyEvent.KEYCODE_DPAD_DOWN) } + List(left) { key(android.view.KeyEvent.KEYCODE_DPAD_LEFT) }, state = page(3))
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun realSetLookCircles() = circles("real_set_look_circles_handheld")
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun squareSetLookCircles() = circles("square_set_look_circles")
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun phoneSetLookCircles() = circles("phone_set_look_circles", 3)
    @Config(qualifiers = "w360dp-h780dp-port-mdpi")
    @Test fun phoneSetLookCircles360() = circles("phone_360_set_look_circles", 2)
    @Config(qualifiers = "w320dp-h640dp-port-mdpi")
    @Test fun phoneSetLookCircles320() = circles("phone_320_set_look_circles", 2)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun realSetLookCirclesLocked() = withHearth { realEmber("real_set_look_circles_locked_handheld", followHearth, press = List(4) { key(android.view.KeyEvent.KEYCODE_DPAD_DOWN) }, state = page(3)) }
    // "Key popups" under "Show button hints"
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun realSetLookPopups() = realEmber("real_set_look_popups_handheld", press = List(10) { key(android.view.KeyEvent.KEYCODE_DPAD_DOWN) }, state = page(3))

    // a row in the middle of a list that goes on: clear of the soft end below (above, going down) and above (here, going up again)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun realSetLookGoingUp() = realEmber("real_set_look_going_up_handheld", press = List(13) { key(android.view.KeyEvent.KEYCODE_DPAD_DOWN) } + List(5) { key(android.view.KeyEvent.KEYCODE_DPAD_UP) }, state = page(3))

    // the first step's words with the step "Look": the narrowest phones, and the G2 with Hearth's button layout (it needs no question)
    @Config(qualifiers = "w360dp-h780dp-port-mdpi")
    @Test fun phoneWelcome360() = phone("360_setup_welcome", setupDone = false) { putInt("step", app.hearth.ember.SetupStep.WELCOME.ordinal) }
    @Config(qualifiers = "w320dp-h640dp-port-mdpi")
    @Test fun phoneWelcome320() = phone("320_setup_welcome", setupDone = false) { putInt("step", app.hearth.ember.SetupStep.WELCOME.ordinal) }
    private fun knownWelcome(name: String, match: Boolean) = withHearth {
        realEmber(name, prefs = { followHearth(it); it.matchHearth = match; it.setupDone = false }) { putInt("step", app.hearth.ember.SetupStep.WELCOME.ordinal) }
    }
    @Config(qualifiers = "w830dp-h443dp-land-mdpi")
    @Test fun realSetupWelcomeKnown() = knownWelcome("real_setup_welcome_known_handheld", false)
    // Match Hearth is on: no "Look", and the words name three parts
    @Config(qualifiers = "w830dp-h443dp-land-mdpi")
    @Test fun realSetupWelcomeMatched() = knownWelcome("real_setup_welcome_matched_handheld", true)

    // ---- 0.3.0-rc12: windows and lists on small screens

    @Config(qualifiers = "w480dp-h320dp-land-mdpi")
    @Test fun smallLicences() = realEmber("small_licences") { page(5)(this); putBoolean("licences", true) }
    @Config(qualifiers = "w480dp-h320dp-land-mdpi")
    @Test fun smallControllerList() = realEmber("small_controller_list", prefs = { it.controllerMode = app.hearth.ember.firelight.FireControllerMode.On }, press = listOf(key(android.view.KeyEvent.KEYCODE_DPAD_DOWN))) { page(4)(this); putInt("controllerList", 0) }
    // a phone held sideways: the tour's labels are a list there
    @Config(qualifiers = "w640dp-h360dp-land-mdpi")
    @Test fun smallTour() = realEmber("small_tour_type", prefs = { it.setupDone = false }) { putInt("step", app.hearth.ember.SetupStep.TOUR_TYPE.ordinal); putIntArray("trail", intArrayOf(0)) }
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun phoneEmoji() = phoneKeys("phone_emoji", touch = true) {
        layer = app.hearth.ember.Layer.EMOJI
        emojiGroups = app.hearth.ember.EMOJI_GROUPS.map { (n, l) -> n to l.split(' ') }
        emojiGroup = 3
    }

    // ---- 0.3.0-rc13: the setup with a controller on 4:3 and on a phone

    private fun withController(name: String, step: app.hearth.ember.SetupStep) =
        realEmber(name, prefs = { it.setupDone = false; it.controllerMode = app.hearth.ember.firelight.FireControllerMode.On }) { putInt("step", step.ordinal); putIntArray("trail", intArrayOf(0)) }
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun squareSetupLookController() = withController("square_setup_look_controller", app.hearth.ember.SetupStep.LOOK)
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun squareSetupTryController() = withController("square_setup_try_controller", app.hearth.ember.SetupStep.TRY)
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun phoneSetupTryController() = withController("phone_setup_try_controller", app.hearth.ember.SetupStep.TRY)
    @Config(qualifiers = "w320dp-h640dp-port-mdpi")
    @Test fun phoneSystem320() = realEmber("phone_320_set_system", press = List(6) { key(android.view.KeyEvent.KEYCODE_DPAD_DOWN) }, state = page(5))

    // 0.3.0-rc16: the group About, its window, and the licences on the G2 and on narrow screens
    private fun downs(n: Int) = List(n) { key(android.view.KeyEvent.KEYCODE_DPAD_DOWN) }
    private val licences: android.os.Bundle.() -> Unit = { page(5)(this); putBoolean("licences", true) }
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun realSetSystemAbout() = realEmber("real_set_system_about_handheld", press = downs(3), state = page(5))
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun realSetLookSounds() = realEmber("real_set_look_sounds_handheld", press = downs(16), state = page(3))
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun realAbout() = realEmber("real_about_handheld") { page(5)(this); putBoolean("about", true) }
    @Config(qualifiers = "w480dp-h320dp-land-mdpi")
    @Test fun smallAbout() = realEmber("small_about") { page(5)(this); putBoolean("about", true) }
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun realLicencesHandheld() = realEmber("real_licences_handheld", press = downs(6), state = licences)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun realLicencesBack() = realEmber("real_licences_back_handheld", press = listOf(key(android.view.KeyEvent.KEYCODE_DPAD_UP)), state = licences)
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun phoneLicences() = phone("licences", state = licences)
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun phoneLicencesText() = phone("licences_text") { licences(this); putInt("licence", 6); putBoolean("licenceOpen", true) }
    // 0.3.0-rc20: Ember's own licence, with its longer owner line, on every shape where the text has a page of its own
    private val ownLicence: android.os.Bundle.() -> Unit = { licences(this); putInt("licence", 0); putBoolean("licenceOpen", true) }
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun ownLicence43() = realEmber("licences_own_43", state = ownLicence)
    @Config(qualifiers = "w480dp-h480dp-land-mdpi")
    @Test fun ownLicenceSquare() = realEmber("licences_own_square", state = ownLicence)
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun phoneOwnLicence() = phone("licences_own", state = ownLicence)

    // 0.3.0-rc14: Try it on 4:3 without a controller, its buttons in the last line too
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun squareSetupTry() = realEmber("square_setup_try", prefs = { it.setupDone = false }, touch = true) { putInt("step", app.hearth.ember.SetupStep.TRY.ordinal); putIntArray("trail", intArrayOf(0)) }

    // 0.3.0-rc17: every step with a controller on the G2 (by touch: the pictures "real_setup_…_handheld"), and a step with cards on every shape
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun controllerSetupWelcome() = withController("controller_setup_welcome_handheld", app.hearth.ember.SetupStep.WELCOME)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun controllerSetupHearth() = withController("controller_setup_hearth_handheld", app.hearth.ember.SetupStep.HEARTH)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun controllerSetupTurnOn() = withController("controller_setup_turn_on_handheld", app.hearth.ember.SetupStep.TURN_ON)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun controllerSetupLayout() = withController("controller_setup_layout_handheld", app.hearth.ember.SetupStep.LAYOUT)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun controllerSetupConfirm() = withController("controller_setup_confirm_handheld", app.hearth.ember.SetupStep.CONFIRM)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun controllerSetupLetter() = withController("controller_setup_letter_handheld", app.hearth.ember.SetupStep.LETTER)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun controllerSetupLook() = withController("controller_setup_look_handheld", app.hearth.ember.SetupStep.LOOK)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun controllerSetupTry() = withController("controller_setup_try_handheld", app.hearth.ember.SetupStep.TRY)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun controllerSetupReady() = withController("controller_setup_ready_handheld", app.hearth.ember.SetupStep.READY)
    private fun byTouch(name: String, step: app.hearth.ember.SetupStep) = realEmber(name, prefs = { it.setupDone = false }, touch = true) { putInt("step", step.ordinal); putIntArray("trail", intArrayOf(0)) }
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun cards43() = byTouch("cards_43", app.hearth.ember.SetupStep.LAYOUT)
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun cards43Controller() = withController("cards_43_controller", app.hearth.ember.SetupStep.LAYOUT)
    @Config(qualifiers = "w480dp-h480dp-land-mdpi")
    @Test fun cardsSquare() = byTouch("cards_square", app.hearth.ember.SetupStep.LAYOUT)
    @Config(qualifiers = "w480dp-h480dp-land-mdpi")
    @Test fun cardsSquareController() = withController("cards_square_controller", app.hearth.ember.SetupStep.LAYOUT)
    @Config(qualifiers = "w830dp-h411dp-land-mdpi")
    @Test fun cardsSideways() = byTouch("cards_sideways", app.hearth.ember.SetupStep.LAYOUT)
    @Config(qualifiers = "w830dp-h411dp-land-mdpi")
    @Test fun cardsSidewaysController() = withController("cards_sideways_controller", app.hearth.ember.SetupStep.LAYOUT)
    @Config(qualifiers = "w411dp-h830dp-port-mdpi")
    @Test fun cardsUpright() = byTouch("cards_upright", app.hearth.ember.SetupStep.LAYOUT)
    @Config(qualifiers = "w411dp-h830dp-port-mdpi")
    @Test fun cardsUprightController() = withController("cards_upright_controller", app.hearth.ember.SetupStep.LAYOUT)
    // the three buttons of the last step held upright, and the drawing there
    @Config(qualifiers = "w411dp-h830dp-port-mdpi")
    @Test fun uprightReady() = byTouch("upright_setup_ready", app.hearth.ember.SetupStep.READY)
    @Config(qualifiers = "w411dp-h830dp-port-mdpi")
    @Test fun uprightConfirmController() = withController("upright_setup_confirm_controller", app.hearth.ember.SetupStep.CONFIRM)

    // 0.3.0-rc19: the tour's cards on every shape: with a controller the hint "Start Skip tour", without the hints the button
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun tour43() = byTouch("tour_43", app.hearth.ember.SetupStep.TOUR_TYPE)
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun tour43Controller() = withController("tour_43_controller", app.hearth.ember.SetupStep.TOUR_TYPE)
    @Config(qualifiers = "w480dp-h480dp-land-mdpi")
    @Test fun tourSquare() = byTouch("tour_square", app.hearth.ember.SetupStep.TOUR_TYPE)
    @Config(qualifiers = "w480dp-h480dp-land-mdpi")
    @Test fun tourSquareController() = withController("tour_square_controller", app.hearth.ember.SetupStep.TOUR_TYPE)
    @Config(qualifiers = "w830dp-h411dp-land-mdpi")
    @Test fun tourSideways() = byTouch("tour_sideways", app.hearth.ember.SetupStep.TOUR_TYPE)
    @Config(qualifiers = "w830dp-h411dp-land-mdpi")
    @Test fun tourSidewaysController() = withController("tour_sideways_controller", app.hearth.ember.SetupStep.TOUR_TYPE)
    @Config(qualifiers = "w411dp-h830dp-port-mdpi")
    @Test fun tourUpright() = byTouch("tour_upright", app.hearth.ember.SetupStep.TOUR_TYPE)
    @Config(qualifiers = "w411dp-h830dp-port-mdpi")
    @Test fun tourUprightController() = withController("tour_upright_controller", app.hearth.ember.SetupStep.TOUR_TYPE)
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun tourEdit43Controller() = withController("tour_edit_43_controller", app.hearth.ember.SetupStep.TOUR_EDIT)
    @Config(qualifiers = "w411dp-h830dp-port-mdpi")
    @Test fun tourEditUpright() = byTouch("tour_edit_upright", app.hearth.ember.SetupStep.TOUR_EDIT)
    @Config(qualifiers = "w411dp-h830dp-port-mdpi")
    @Test fun tourUprightLarge() = try { org.robolectric.RuntimeEnvironment.setFontScale(1.3f); byTouch("tour_upright_large", app.hearth.ember.SetupStep.TOUR_TYPE) } finally { org.robolectric.RuntimeEnvironment.setFontScale(1f) }
    @Config(qualifiers = "w480dp-h480dp-land-mdpi")
    @Test fun tourSquareLarge() = try { org.robolectric.RuntimeEnvironment.setFontScale(1.3f); withController("tour_square_large_controller", app.hearth.ember.SetupStep.TOUR_TYPE) } finally { org.robolectric.RuntimeEnvironment.setFontScale(1f) }

    // 0.3.0-rc21: every card of the tour on every shape, by touch and with a controller, with the usual and with large letters
    // (from 600 wide the hints show by touch too: the same picture, so there it is drawn once)
    private fun big(shot: () -> Unit) = try { org.robolectric.RuntimeEnvironment.setFontScale(1.3f); shot() } finally { org.robolectric.RuntimeEnvironment.setFontScale(1f) }
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun cardTourG2LargeController() = big { withController("tour_g2_large_controller", app.hearth.ember.SetupStep.TOUR_TYPE) }
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun cardTourShortcutsG2LargeController() = big { withController("tour_shortcuts_g2_large_controller", app.hearth.ember.SetupStep.TOUR_SHORTCUTS) }
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun cardTourEditG2LargeController() = big { withController("tour_edit_g2_large_controller", app.hearth.ember.SetupStep.TOUR_EDIT) }
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun cardTour43Large() = big { byTouch("tour_43_large", app.hearth.ember.SetupStep.TOUR_TYPE) }
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun cardTour43LargeController() = big { withController("tour_43_large_controller", app.hearth.ember.SetupStep.TOUR_TYPE) }
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun cardTourShortcuts43() = byTouch("tour_shortcuts_43", app.hearth.ember.SetupStep.TOUR_SHORTCUTS)
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun cardTourShortcuts43Controller() = withController("tour_shortcuts_43_controller", app.hearth.ember.SetupStep.TOUR_SHORTCUTS)
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun cardTourShortcuts43Large() = big { byTouch("tour_shortcuts_43_large", app.hearth.ember.SetupStep.TOUR_SHORTCUTS) }
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun cardTourShortcuts43LargeController() = big { withController("tour_shortcuts_43_large_controller", app.hearth.ember.SetupStep.TOUR_SHORTCUTS) }
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun cardTourEdit43() = byTouch("tour_edit_43", app.hearth.ember.SetupStep.TOUR_EDIT)
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun cardTourEdit43Large() = big { byTouch("tour_edit_43_large", app.hearth.ember.SetupStep.TOUR_EDIT) }
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun cardTourEdit43LargeController() = big { withController("tour_edit_43_large_controller", app.hearth.ember.SetupStep.TOUR_EDIT) }
    @Config(qualifiers = "w480dp-h480dp-land-mdpi")
    @Test fun cardTourSquareLarge() = big { byTouch("tour_square_large", app.hearth.ember.SetupStep.TOUR_TYPE) }
    @Config(qualifiers = "w480dp-h480dp-land-mdpi")
    @Test fun cardTourShortcutsSquare() = byTouch("tour_shortcuts_square", app.hearth.ember.SetupStep.TOUR_SHORTCUTS)
    @Config(qualifiers = "w480dp-h480dp-land-mdpi")
    @Test fun cardTourShortcutsSquareController() = withController("tour_shortcuts_square_controller", app.hearth.ember.SetupStep.TOUR_SHORTCUTS)
    @Config(qualifiers = "w480dp-h480dp-land-mdpi")
    @Test fun cardTourShortcutsSquareLarge() = big { byTouch("tour_shortcuts_square_large", app.hearth.ember.SetupStep.TOUR_SHORTCUTS) }
    @Config(qualifiers = "w480dp-h480dp-land-mdpi")
    @Test fun cardTourShortcutsSquareLargeController() = big { withController("tour_shortcuts_square_large_controller", app.hearth.ember.SetupStep.TOUR_SHORTCUTS) }
    @Config(qualifiers = "w480dp-h480dp-land-mdpi")
    @Test fun cardTourEditSquare() = byTouch("tour_edit_square", app.hearth.ember.SetupStep.TOUR_EDIT)
    @Config(qualifiers = "w480dp-h480dp-land-mdpi")
    @Test fun cardTourEditSquareController() = withController("tour_edit_square_controller", app.hearth.ember.SetupStep.TOUR_EDIT)
    @Config(qualifiers = "w480dp-h480dp-land-mdpi")
    @Test fun cardTourEditSquareLarge() = big { byTouch("tour_edit_square_large", app.hearth.ember.SetupStep.TOUR_EDIT) }
    @Config(qualifiers = "w480dp-h480dp-land-mdpi")
    @Test fun cardTourEditSquareLargeController() = big { withController("tour_edit_square_large_controller", app.hearth.ember.SetupStep.TOUR_EDIT) }
    @Config(qualifiers = "w411dp-h830dp-port-mdpi")
    @Test fun cardTourUprightLargeController() = big { withController("tour_upright_large_controller", app.hearth.ember.SetupStep.TOUR_TYPE) }
    @Config(qualifiers = "w411dp-h830dp-port-mdpi")
    @Test fun cardTourShortcutsUpright() = byTouch("tour_shortcuts_upright", app.hearth.ember.SetupStep.TOUR_SHORTCUTS)
    @Config(qualifiers = "w411dp-h830dp-port-mdpi")
    @Test fun cardTourShortcutsUprightController() = withController("tour_shortcuts_upright_controller", app.hearth.ember.SetupStep.TOUR_SHORTCUTS)
    @Config(qualifiers = "w411dp-h830dp-port-mdpi")
    @Test fun cardTourShortcutsUprightLarge() = big { byTouch("tour_shortcuts_upright_large", app.hearth.ember.SetupStep.TOUR_SHORTCUTS) }
    @Config(qualifiers = "w411dp-h830dp-port-mdpi")
    @Test fun cardTourShortcutsUprightLargeController() = big { withController("tour_shortcuts_upright_large_controller", app.hearth.ember.SetupStep.TOUR_SHORTCUTS) }
    @Config(qualifiers = "w411dp-h830dp-port-mdpi")
    @Test fun cardTourEditUprightController() = withController("tour_edit_upright_controller", app.hearth.ember.SetupStep.TOUR_EDIT)
    @Config(qualifiers = "w411dp-h830dp-port-mdpi")
    @Test fun cardTourEditUprightLarge() = big { byTouch("tour_edit_upright_large", app.hearth.ember.SetupStep.TOUR_EDIT) }
    @Config(qualifiers = "w411dp-h830dp-port-mdpi")
    @Test fun cardTourEditUprightLargeController() = big { withController("tour_edit_upright_large_controller", app.hearth.ember.SetupStep.TOUR_EDIT) }
    @Config(qualifiers = "w830dp-h411dp-land-mdpi")
    @Test fun cardTourSidewaysLargeController() = big { withController("tour_sideways_large_controller", app.hearth.ember.SetupStep.TOUR_TYPE) }
    @Config(qualifiers = "w830dp-h411dp-land-mdpi")
    @Test fun cardTourShortcutsSidewaysController() = withController("tour_shortcuts_sideways_controller", app.hearth.ember.SetupStep.TOUR_SHORTCUTS)
    @Config(qualifiers = "w830dp-h411dp-land-mdpi")
    @Test fun cardTourShortcutsSidewaysLargeController() = big { withController("tour_shortcuts_sideways_large_controller", app.hearth.ember.SetupStep.TOUR_SHORTCUTS) }
    @Config(qualifiers = "w830dp-h411dp-land-mdpi")
    @Test fun cardTourEditSidewaysController() = withController("tour_edit_sideways_controller", app.hearth.ember.SetupStep.TOUR_EDIT)
    @Config(qualifiers = "w830dp-h411dp-land-mdpi")
    @Test fun cardTourEditSidewaysLargeController() = big { withController("tour_edit_sideways_large_controller", app.hearth.ember.SetupStep.TOUR_EDIT) }
    @Config(qualifiers = "w640dp-h360dp-land-mdpi")
    @Test fun cardTourShortcutsSmallController() = withController("tour_shortcuts_small_controller", app.hearth.ember.SetupStep.TOUR_SHORTCUTS)
    @Config(qualifiers = "w640dp-h360dp-land-mdpi")
    @Test fun cardTourEditSmallController() = withController("tour_edit_small_controller", app.hearth.ember.SetupStep.TOUR_EDIT)

    // 0.3.0-rc18: a tablet held upright has room for the panel, in "Try it yourself" too
    @Config(qualifiers = "w800dp-h1280dp-port-mdpi")
    @Test fun tabletTry() = byTouch("tablet_setup_try", app.hearth.ember.SetupStep.TRY)
    @Config(qualifiers = "w800dp-h1280dp-port-mdpi")
    @Test fun tabletTryController() = withController("tablet_setup_try_controller", app.hearth.ember.SetupStep.TRY)

    // 0.3.0-rc15: the narrowest phone with the largest text: the cards stand one under the other, so no word is cut
    private fun large(name: String, step: app.hearth.ember.SetupStep) = try {
        org.robolectric.RuntimeEnvironment.setFontScale(1.3f)
        withController(name, step)
    } finally { org.robolectric.RuntimeEnvironment.setFontScale(1f) }
    @Config(qualifiers = "w320dp-h640dp-port-mdpi")
    @Test fun phoneLargeTurnOn() = large("phone_320_setup_turn_on_large", app.hearth.ember.SetupStep.TURN_ON)
    @Config(qualifiers = "w320dp-h640dp-port-mdpi")
    @Test fun phoneLargeHearth() = large("phone_320_setup_hearth_large", app.hearth.ember.SetupStep.HEARTH)

    // a letter typed: "Next" in place of "Skip"; a letter from a keyboard is no controller, so the tasks stay away
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun phoneSetupTryTyped() = realEmber("phone_setup_try_typed", prefs = { it.setupDone = false }, press = listOf(key(android.view.KeyEvent.KEYCODE_H)), touch = true) {
        putInt("step", app.hearth.ember.SetupStep.TRY.ordinal); putIntArray("trail", intArrayOf(0))
    }

    /** A finger on the key [name], over an app with a field right above the keyboard. */
    private fun popup(shot: String, name: String, state: app.hearth.ember.Kb.() -> Unit = {}) {
        val kb = app.hearth.ember.Kb().apply { popups = true; row = -1; state() }
        rule.setContent {
            EmberFireType {
                Box(Modifier.fillMaxSize().background(Color(0xFFE8E6E1)), contentAlignment = Alignment.BottomCenter) { app.hearth.ember.KeyboardView(kb, onKey = { _, _ -> }, onHint = {}) }
            }
        }
        rule.waitForIdle()
        rule.onNodeWithContentDescription(name).performTouchInput { down(center) }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/screens/$shot.png")
    }
    private val upright: app.hearth.ember.Kb.() -> Unit = { narrow = true; touch = true }
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun phonePopup() = popup("phone_popup", "g", upright)
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun phonePopupTop() = popup("phone_popup_top", "5", upright)
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun phonePopupEdge() = popup("phone_popup_edge", "p", upright)
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun phonePopupPassword() = popup("phone_popup_password", "g") { upright(); password = true }
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun popupHandheld() = popup("popup_handheld", "5")
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun popupLargeHandheld() = popup("popup_large_handheld", "1") { keySize = 2 }
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun popupNumbersHandheld() = popup("popup_numbers_handheld", "2") { layer = app.hearth.ember.Layer.NUMBERS }
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun popupLightHandheld() = popup("popup_light_handheld", "g") { look = app.hearth.ember.Look(app.hearth.ember.palette(app.hearth.ember.ThemeMode.LIGHT, 0), confirmRight = false, lettersSwapped = false) }

    // ---- 0.3.0-rc22: kit 43. What this version changes, on every shape: 16:9, 4:3, square, a phone upright and sideways, also with large letters

    /** The real keyboard at [large] letters, with the bar and the sizes it has on a screen this wide. */
    private fun keysOn(name: String, narrow: Boolean, touch: Boolean = false, large: Boolean = false, state: app.hearth.ember.Kb.() -> Unit) {
        val kb = app.hearth.ember.Kb().apply { this.narrow = narrow; this.touch = touch; enter = app.hearth.ember.EnterInfo("Search", app.hearth.ember.Ic.Search, null); state() }
        rule.setContent {
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(1f, if (large) 1.3f else 1f)) {
                FireBackdrop(firePal(FireMode.Dark)) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) { app.hearth.ember.KeyboardView(kb, onKey = { _, _ -> }, onHint = {}) } }
            }
        }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/screens/$name.png")
    }
    private val lettersOn: app.hearth.ember.Kb.() -> Unit = { row = 1; col = 3 }
    private val symbolsOn: app.hearth.ember.Kb.() -> Unit = { layer = app.hearth.ember.Layer.SYMBOLS; row = 4; col = 4 }
    private val moreOn: app.hearth.ember.Kb.() -> Unit = { turnPage(app.hearth.ember.Layer.MORE) }
    private val editOn: app.hearth.ember.Kb.() -> Unit = { layer = app.hearth.ember.Layer.EDIT; row = 1; col = 1 }
    private val clipsOn: app.hearth.ember.Kb.() -> Unit = { layer = app.hearth.ember.Layer.EDIT; clips = phoneClips; row = 1; col = 8 }

    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun rc22LettersHandheld() = keysOn("rc22_letters_handheld", false, state = lettersOn)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun rc22SymbolsHandheld() = keysOn("rc22_symbols_handheld", false, state = symbolsOn)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun rc22MoreHandheld() = keysOn("rc22_more_handheld", false, state = moreOn)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun rc22EditHandheld() = keysOn("rc22_edit_handheld", false, state = editOn)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun rc22ClipboardHandheld() = keysOn("rc22_clipboard_handheld", false, state = clipsOn)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun rc22ClipboardHandheldLarge() = keysOn("rc22_clipboard_handheld_large", false, large = true, state = clipsOn)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun rc22LettersHandheldLarge() = keysOn("rc22_letters_handheld_large", false, large = true, state = lettersOn)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun rc22NumbersHandheld() = keysOn("rc22_numbers_handheld", false) { layer = app.hearth.ember.Layer.NUMBERS; row = 1; col = 1 }
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun rc22Letters43() = keysOn("rc22_letters_43", false, state = lettersOn)
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun rc22More43() = keysOn("rc22_more_43", false, state = moreOn)
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun rc22Clipboard43() = keysOn("rc22_clipboard_43", false, state = clipsOn)
    @Config(qualifiers = "w480dp-h480dp-land-mdpi")
    @Test fun rc22LettersSquare() = keysOn("rc22_letters_square", true, state = lettersOn)
    @Config(qualifiers = "w480dp-h480dp-land-mdpi")
    @Test fun rc22MoreSquare() = keysOn("rc22_more_square", true, state = moreOn)
    @Config(qualifiers = "w360dp-h780dp-port-mdpi")
    @Test fun rc22SymbolsPhone() = keysOn("rc22_symbols_phone", true, touch = true) { symbolsOn(); row = -1 }
    @Config(qualifiers = "w360dp-h780dp-port-mdpi")
    @Test fun rc22MorePhone() = keysOn("rc22_more_phone", true, touch = true) { moreOn(); row = -1 }
    @Config(qualifiers = "w360dp-h780dp-port-mdpi")
    @Test fun rc22MorePhoneLarge() = keysOn("rc22_more_phone_large_controller", true, large = true, state = moreOn)
    @Config(qualifiers = "w360dp-h780dp-port-mdpi")
    @Test fun rc22LettersPhoneLarge() = keysOn("rc22_letters_phone_large_controller", true, large = true, state = lettersOn)
    // the order's own picture: the edit tools of the real keyboard at 1.3 on 360 wide
    @Config(qualifiers = "w360dp-h780dp-port-mdpi")
    @Test fun rc22EditPhoneLarge() = keysOn("rc22_edit_phone_large", true, touch = true, large = true) { editOn(); row = -1 }
    @Config(qualifiers = "w360dp-h780dp-port-mdpi")
    @Test fun rc22EditPhoneLargeController() = keysOn("rc22_edit_phone_large_controller", true, large = true, state = editOn)
    @Config(qualifiers = "w830dp-h411dp-land-mdpi")
    @Test fun rc22MoreSideways() = keysOn("rc22_more_sideways", false, touch = true) { moreOn(); row = -1 }

    // Hearth's box on the first step
    private fun hearthStep(name: String) = withController(name, app.hearth.ember.SetupStep.HEARTH)
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun rc22Hearth43() = hearthStep("rc22_setup_hearth_43")
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun rc22Hearth43Large() = big { hearthStep("rc22_setup_hearth_43_large") }
    @Config(qualifiers = "w480dp-h480dp-land-mdpi")
    @Test fun rc22HearthSquare() = hearthStep("rc22_setup_hearth_square")
    @Config(qualifiers = "w480dp-h480dp-land-mdpi")
    @Test fun rc22HearthSquareLarge() = big { hearthStep("rc22_setup_hearth_square_large") }
    @Config(qualifiers = "w830dp-h411dp-land-mdpi")
    @Test fun rc22HearthSideways() = hearthStep("rc22_setup_hearth_sideways")
    @Config(qualifiers = "w480dp-h320dp-land-mdpi")
    @Test fun rc22HearthSmall() = hearthStep("rc22_setup_hearth_small")

    // the question for the confirm button: nothing has the focus
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun rc22Confirm43() = withController("rc22_setup_confirm_43", app.hearth.ember.SetupStep.CONFIRM)
    @Config(qualifiers = "w480dp-h480dp-land-mdpi")
    @Test fun rc22ConfirmSquare() = withController("rc22_setup_confirm_square", app.hearth.ember.SetupStep.CONFIRM)
    private fun fromSettings(name: String, step: app.hearth.ember.SetupStep, press: List<android.view.KeyEvent> = emptyList()) =
        realEmber(name, prefs = { it.controllerMode = app.hearth.ember.firelight.FireControllerMode.On }, press = press) { putInt("step", step.ordinal); putBoolean("fromSettings", true) }
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun rc22ConfirmFromSettings() = fromSettings("rc22_confirm_from_settings_handheld", app.hearth.ember.SetupStep.CONFIRM)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun rc22LetterFromSettings() = fromSettings("rc22_letter_from_settings_handheld", app.hearth.ember.SetupStep.LETTER)
    @Config(qualifiers = "w411dp-h830dp-port-mdpi")
    @Test fun rc22ConfirmFromSettingsUpright() = fromSettings("rc22_confirm_from_settings_upright", app.hearth.ember.SetupStep.CONFIRM)
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun rc22TryFromSettings43() = fromSettings("rc22_try_from_settings_43", app.hearth.ember.SetupStep.TRY)
    @Config(qualifiers = "w411dp-h830dp-port-mdpi")
    @Test fun rc22TryFromSettingsUpright() = fromSettings("rc22_try_from_settings_upright", app.hearth.ember.SetupStep.TRY)

    // the settings' cards and the row "Letter on the button"
    private fun homeOn(name: String) = realEmber(name, prefs = { it.controllerMode = app.hearth.ember.firelight.FireControllerMode.On }) { putBoolean("settingsAnyway", true) }
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun rc22Home43() = homeOn("rc22_home_43")
    @Config(qualifiers = "w480dp-h480dp-land-mdpi")
    @Test fun rc22HomeSquare() = homeOn("rc22_home_square")
    @Config(qualifiers = "w360dp-h780dp-port-mdpi")
    @Test fun rc22HomePhoneLarge() = big { homeOn("rc22_home_phone_large_controller") }
    @Config(qualifiers = "w830dp-h411dp-land-mdpi")
    @Test fun rc22HomeSideways() = homeOn("rc22_home_sideways")
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun rc22LetterRow() = realEmber("rc22_letter_row_handheld", press = downs(2), state = page(4))
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun rc22Clipboard() = realEmber("rc22_set_typing_end_handheld", press = downs(7), state = page(0))

    // the messages
    private fun message(name: String, text: String, hints: Boolean, setup: Boolean) {
        val mode = if (hints) app.hearth.ember.firelight.FireControllerMode.On else app.hearth.ember.firelight.FireControllerMode.Off
        realEmber(name, prefs = { it.controllerMode = mode; it.setupDone = !setup }, then = { it.message = app.hearth.ember.SettingsActivity.Message(text, false) }) {
            if (setup) { putInt("step", app.hearth.ember.SetupStep.TURN_ON.ordinal); putIntArray("trail", intArrayOf(0)) } else page(5)(this)
        }
    }
    private val noRoot = "No root access. Use Android\u2019s list instead."
    private val noBrowser = "No app opens web pages. Install a browser."
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun rc22MessageHandheld() = message("rc22_message_handheld", noBrowser, hints = true, setup = false)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun rc22MessageSetupHandheld() = message("rc22_message_setup_handheld", noRoot, hints = true, setup = true)
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun rc22Message43() = message("rc22_message_43", noBrowser, hints = true, setup = false)
    @Config(qualifiers = "w480dp-h480dp-land-mdpi")
    @Test fun rc22MessageSquare() = message("rc22_message_square", noRoot, hints = true, setup = true)
    @Config(qualifiers = "w360dp-h780dp-port-mdpi")
    @Test fun rc22MessagePhone() = message("rc22_message_phone", noBrowser, hints = false, setup = false)
    @Config(qualifiers = "w360dp-h780dp-port-mdpi")
    @Test fun rc22MessagePhoneLarge() = big { message("rc22_message_setup_phone_large", noRoot, hints = false, setup = true) }

    // the tour on the smallest screens: the words without the drawing
    @Config(qualifiers = "w480dp-h320dp-land-mdpi")
    @Test fun rc22TourSmallest() = withController("rc22_tour_480_controller", app.hearth.ember.SetupStep.TOUR_TYPE)
    @Config(qualifiers = "w480dp-h320dp-land-mdpi")
    @Test fun rc22TourSmallestTouch() = byTouch("rc22_tour_shortcuts_480", app.hearth.ember.SetupStep.TOUR_SHORTCUTS)
    @Config(qualifiers = "w480dp-h320dp-land-mdpi")
    @Test fun rc22TourSmallestEdit() = withController("rc22_tour_edit_480_controller", app.hearth.ember.SetupStep.TOUR_EDIT)
    @Config(qualifiers = "w320dp-h640dp-port-mdpi")
    @Test fun rc22TourNarrowest() = big { byTouch("rc22_tour_320_large", app.hearth.ember.SetupStep.TOUR_TYPE) }
    @Config(qualifiers = "w320dp-h640dp-port-mdpi")
    @Test fun rc22TourNarrowestShortcuts() = big { withController("rc22_tour_shortcuts_320_large_controller", app.hearth.ember.SetupStep.TOUR_SHORTCUTS) }

    // the windows, whose buttons are as high as the kit's now
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun rc22About43() = realEmber("rc22_about_43") { page(5)(this); putBoolean("about", true) }
    @Config(qualifiers = "w480dp-h480dp-land-mdpi")
    @Test fun rc22ListSquare() = realEmber("rc22_controller_list_square") { page(4)(this); putInt("controllerList", 0) }
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun rc22AboutPhone() = phone("about") { page(5)(this); putBoolean("about", true) }

    // 0.3.0-rc23: the buttons on their keys. One sheet for each shape and size of letters: every layer, the focus on a key with a button, the clipboard, an
    // entry of it, open accents, and the letters on AMOLED and Light
    private fun sheet(name: String, narrow: Boolean, large: Boolean = false, size: Int = 1) {
        fun kb(state: app.hearth.ember.Kb.() -> Unit) = app.hearth.ember.Kb().apply {
            this.narrow = narrow; keySize = size; enter = app.hearth.ember.EnterInfo("Search", app.hearth.ember.Ic.Search, null)
            emojiGroups = app.hearth.ember.EMOJI_GROUPS.map { (n, l) -> n to l.split(' ') }
            state()
        }
        fun look(mode: app.hearth.ember.ThemeMode) = app.hearth.ember.Look(app.hearth.ember.palette(mode, 0), confirmRight = false, lettersSwapped = false)
        val all = listOf(
            kb(lettersOn), kb { row = 3; col = 8 }, kb { shift = app.hearth.ember.ShiftState.LOCK; row = 4; col = 7 }, kb { lettersOn(); accents = app.hearth.ember.accentsOf("e") }, kb(symbolsOn), kb(moreOn),
            kb { layer = app.hearth.ember.Layer.NUMBERS; row = 1; col = 1 }, kb { layer = app.hearth.ember.Layer.EMOJI; row = 0; col = 0 },
            kb(editOn), kb { layer = app.hearth.ember.Layer.EDIT; clips = phoneClips; row = if (narrow) 2 else 1; col = 2 }, kb { layer = app.hearth.ember.Layer.EDIT; clips = phoneClips; row = if (narrow) 0 else 1; col = if (narrow) 0 else 8 },
            kb { lettersOn(); look = look(app.hearth.ember.ThemeMode.AMOLED) }, kb { row = 3; col = 8; look = look(app.hearth.ember.ThemeMode.LIGHT) },
        )
        rule.setContent {
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(1f, if (large) 1.3f else 1f)) {
                androidx.compose.foundation.layout.Column(Modifier.testTag("sheet")) { all.forEach { app.hearth.ember.KeyboardView(it, onKey = { _, _ -> }, onHint = {}) } }
            }
        }
        rule.waitForIdle()
        rule.onNodeWithTag("sheet").captureRoboImage("build/screens/$name.png")
    }
    @Config(qualifiers = "w830dp-h4600dp-port-mdpi")
    @Test fun rc23KeysHandheld() = sheet("rc23_keys_handheld", false)
    @Config(qualifiers = "w830dp-h4600dp-port-mdpi")
    @Test fun rc23KeysHandheldLarge() = sheet("rc23_keys_handheld_large", false, large = true)
    @Config(qualifiers = "w622dp-h4600dp-port-mdpi")
    @Test fun rc23Keys43() = sheet("rc23_keys_43", true)
    @Config(qualifiers = "w622dp-h4600dp-port-mdpi")
    @Test fun rc23Keys43Large() = sheet("rc23_keys_43_large", true, large = true)
    @Config(qualifiers = "w480dp-h4600dp-port-mdpi")
    @Test fun rc23KeysSquare() = sheet("rc23_keys_square", true)
    @Config(qualifiers = "w480dp-h4600dp-port-mdpi")
    @Test fun rc23KeysSquareLarge() = sheet("rc23_keys_square_large", true, large = true)
    @Config(qualifiers = "w360dp-h4600dp-port-mdpi")
    @Test fun rc23KeysPhone() = sheet("rc23_keys_phone", true)
    @Config(qualifiers = "w360dp-h4600dp-port-mdpi")
    @Test fun rc23KeysPhoneLarge() = sheet("rc23_keys_phone_large", true, large = true)
    @Config(qualifiers = "w411dp-h4600dp-port-mdpi")
    @Test fun rc23KeysPhoneWide() = sheet("rc23_keys_phone_wide", true)
    @Config(qualifiers = "w411dp-h4600dp-port-mdpi")
    @Test fun rc23KeysPhoneWideLarge() = sheet("rc23_keys_phone_wide_large", true, large = true)
    @Config(qualifiers = "w780dp-h4600dp-port-mdpi")
    @Test fun rc23KeysSideways() = sheet("rc23_keys_sideways", false)
    @Config(qualifiers = "w780dp-h4600dp-port-mdpi")
    @Test fun rc23KeysSidewaysLarge() = sheet("rc23_keys_sideways_large", false, large = true)
    // 0.3.0-rc24: the key size "Small" has smaller buttons on its keys
    @Config(qualifiers = "w830dp-h4600dp-port-mdpi")
    @Test fun rc24SmallHandheld() = sheet("rc24_small_keys_handheld", false, size = 0)
    @Config(qualifiers = "w830dp-h4600dp-port-mdpi")
    @Test fun rc24SmallHandheldLarge() = sheet("rc24_small_keys_handheld_large", false, large = true, size = 0)
    @Config(qualifiers = "w622dp-h4600dp-port-mdpi")
    @Test fun rc24Small43() = sheet("rc24_small_keys_43", true, size = 0)
    @Config(qualifiers = "w622dp-h4600dp-port-mdpi")
    @Test fun rc24Small43Large() = sheet("rc24_small_keys_43_large", true, large = true, size = 0)
    @Config(qualifiers = "w480dp-h4600dp-port-mdpi")
    @Test fun rc24SmallSquare() = sheet("rc24_small_keys_square", true, size = 0)
    @Config(qualifiers = "w480dp-h4600dp-port-mdpi")
    @Test fun rc24SmallSquareLarge() = sheet("rc24_small_keys_square_large", true, large = true, size = 0)
    @Config(qualifiers = "w360dp-h4600dp-port-mdpi")
    @Test fun rc24SmallPhone() = sheet("rc24_small_keys_phone", true, size = 0)
    @Config(qualifiers = "w360dp-h4600dp-port-mdpi")
    @Test fun rc24SmallPhoneLarge() = sheet("rc24_small_keys_phone_large", true, large = true, size = 0)
    // "Keys" shows all its lines where no text stands beside the rows
    @Config(qualifiers = "w360dp-h780dp-port-mdpi")
    @Test fun rc23TypingPhone() = phone("typing_keys", state = page(0))
    @Config(qualifiers = "w360dp-h780dp-port-mdpi")
    @Test fun rc23TypingPhoneLarge() = big { phone("typing_keys_large", state = page(0)) }

    // ---- 0.3.0-rc31: kit alpha

    /** All six pages of the settings on one sheet, three beside each other. */
    private fun pages(name: String, mode: app.hearth.ember.ThemeMode = app.hearth.ember.ThemeMode.DARK, large: Boolean = false) {
        if (large) org.robolectric.RuntimeEnvironment.setFontScale(1.3f)
        try {
            val all = (0 until app.hearth.ember.SettingsActivity.PAGES).map { n ->
                lateinit var one: android.graphics.Bitmap
                realEmber(name, prefs = { it.themeIndex = app.hearth.ember.emberThemes.indexOfFirst { t -> t.name.equals(mode.name, ignoreCase = true) }; it.controllerMode = app.hearth.ember.firelight.FireControllerMode.On }, draw = { v ->
                    one = android.graphics.Bitmap.createBitmap(v.width, v.height, android.graphics.Bitmap.Config.ARGB_8888).also { v.draw(android.graphics.Canvas(it)) }
                }, state = page(n))
                one
            }
            val (w, h) = all[0].width to all[0].height
            val sheet = android.graphics.Bitmap.createBitmap(w * 3 + 16, h * 2 + 8, android.graphics.Bitmap.Config.ARGB_8888)
            android.graphics.Canvas(sheet).apply { drawColor(android.graphics.Color.GRAY); all.forEachIndexed { i, b -> drawBitmap(b, (i % 3) * (w + 8f), (i / 3) * (h + 8f), null) } }
            sheet.captureRoboImage("build/screens/$name.png")
        } finally { org.robolectric.RuntimeEnvironment.setFontScale(1f); app.hearth.ember.Prefs(org.robolectric.RuntimeEnvironment.getApplication()).themeIndex = 1 }
    }
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun rc31PagesDarkHandheld() = pages("rc31_pages_dark_handheld", app.hearth.ember.ThemeMode.DARK)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun rc31PagesDarkHandheldLarge() = pages("rc31_pages_dark_handheld_large", app.hearth.ember.ThemeMode.DARK, large = true)
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun rc31PagesDark43() = pages("rc31_pages_dark_43", app.hearth.ember.ThemeMode.DARK)
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun rc31PagesDark43Large() = pages("rc31_pages_dark_43_large", app.hearth.ember.ThemeMode.DARK, large = true)
    @Config(qualifiers = "w480dp-h480dp-land-mdpi")
    @Test fun rc31PagesDarkSquare() = pages("rc31_pages_dark_square", app.hearth.ember.ThemeMode.DARK)
    @Config(qualifiers = "w480dp-h480dp-land-mdpi")
    @Test fun rc31PagesDarkSquareLarge() = pages("rc31_pages_dark_square_large", app.hearth.ember.ThemeMode.DARK, large = true)
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun rc31PagesDarkPhone() = pages("rc31_pages_dark_phone", app.hearth.ember.ThemeMode.DARK)
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun rc31PagesDarkPhoneLarge() = pages("rc31_pages_dark_phone_large", app.hearth.ember.ThemeMode.DARK, large = true)
    @Config(qualifiers = "w830dp-h411dp-land-mdpi")
    @Test fun rc31PagesDarkSideways() = pages("rc31_pages_dark_sideways", app.hearth.ember.ThemeMode.DARK)
    @Config(qualifiers = "w830dp-h411dp-land-mdpi")
    @Test fun rc31PagesDarkSidewaysLarge() = pages("rc31_pages_dark_sideways_large", app.hearth.ember.ThemeMode.DARK, large = true)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun rc31PagesLightHandheld() = pages("rc31_pages_light_handheld", app.hearth.ember.ThemeMode.LIGHT)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun rc31PagesLightHandheldLarge() = pages("rc31_pages_light_handheld_large", app.hearth.ember.ThemeMode.LIGHT, large = true)
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun rc31PagesLight43() = pages("rc31_pages_light_43", app.hearth.ember.ThemeMode.LIGHT)
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun rc31PagesLight43Large() = pages("rc31_pages_light_43_large", app.hearth.ember.ThemeMode.LIGHT, large = true)
    @Config(qualifiers = "w480dp-h480dp-land-mdpi")
    @Test fun rc31PagesLightSquare() = pages("rc31_pages_light_square", app.hearth.ember.ThemeMode.LIGHT)
    @Config(qualifiers = "w480dp-h480dp-land-mdpi")
    @Test fun rc31PagesLightSquareLarge() = pages("rc31_pages_light_square_large", app.hearth.ember.ThemeMode.LIGHT, large = true)
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun rc31PagesLightPhone() = pages("rc31_pages_light_phone", app.hearth.ember.ThemeMode.LIGHT)
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun rc31PagesLightPhoneLarge() = pages("rc31_pages_light_phone_large", app.hearth.ember.ThemeMode.LIGHT, large = true)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun rc31PagesAmoledHandheld() = pages("rc31_pages_amoled_handheld", app.hearth.ember.ThemeMode.AMOLED)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun rc31PagesAmoledHandheldLarge() = pages("rc31_pages_amoled_handheld_large", app.hearth.ember.ThemeMode.AMOLED, large = true)
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun rc31PagesAmoled43() = pages("rc31_pages_amoled_43", app.hearth.ember.ThemeMode.AMOLED)
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun rc31PagesAmoled43Large() = pages("rc31_pages_amoled_43_large", app.hearth.ember.ThemeMode.AMOLED, large = true)
    @Config(qualifiers = "w480dp-h480dp-land-mdpi")
    @Test fun rc31PagesAmoledSquare() = pages("rc31_pages_amoled_square", app.hearth.ember.ThemeMode.AMOLED)
    @Config(qualifiers = "w480dp-h480dp-land-mdpi")
    @Test fun rc31PagesAmoledSquareLarge() = pages("rc31_pages_amoled_square_large", app.hearth.ember.ThemeMode.AMOLED, large = true)
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun rc31PagesAmoledPhone() = pages("rc31_pages_amoled_phone", app.hearth.ember.ThemeMode.AMOLED)
    @Config(qualifiers = "w390dp-h844dp-port-mdpi")
    @Test fun rc31PagesAmoledPhoneLarge() = pages("rc31_pages_amoled_phone_large", app.hearth.ember.ThemeMode.AMOLED, large = true)

    // the previews: each theme with the focus, in another theme too, with another accent, and in the largest letters
    private fun preview(name: String, row: Int, scale: Float = 1f, prefs: (app.hearth.ember.Prefs) -> Unit = {}) {
        org.robolectric.RuntimeEnvironment.setFontScale(scale)
        try { realEmber(name, prefs, press = List(row) { key(android.view.KeyEvent.KEYCODE_DPAD_DOWN) }, state = page(3)) } finally { org.robolectric.RuntimeEnvironment.setFontScale(1f); app.hearth.ember.Prefs(org.robolectric.RuntimeEnvironment.getApplication()).also { it.themeIndex = 1; it.accent = 0 } }
    }
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun rc31PreviewLight() = preview("rc31_preview_light", 0)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun rc31PreviewDark() = preview("rc31_preview_dark_on_light", 1) { it.themeIndex = 0; it.accent = 1 }
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun rc31PreviewAmoled() = preview("rc31_preview_amoled_large", 2, 1.3f) { it.accent = flare }
    @Config(qualifiers = "w800dp-h440dp-land-mdpi")
    @Test fun rc31PreviewLargest() = preview("rc31_preview_light_largest", 0, 2f)

    // "Private by design" whole beside the rows, in large and the largest letters
    private fun private(name: String, scale: Float) {
        org.robolectric.RuntimeEnvironment.setFontScale(scale)
        try { realEmber(name, press = List(9) { key(android.view.KeyEvent.KEYCODE_DPAD_DOWN) }, state = page(5)) } finally { org.robolectric.RuntimeEnvironment.setFontScale(1f) }
    }
    @Config(qualifiers = "w830dp-h443dp-land-mdpi")
    @Test fun rc31PrivateLarge() = private("rc31_private_large", 1.3f)
    @Config(qualifiers = "w800dp-h440dp-land-mdpi")
    @Test fun rc31PrivateLargest() = private("rc31_private_largest", 2f)

    // a tap with the finger on a row that Hearth sets
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun rc31HearthSetsThis() = withHearth { realEmber("rc31_hearth_sets_this", { followHearth(it) }, then = { it.hearthSetsThis() }, state = page(3)) }

    // "Follow system": the settings' rows with the focus on it, the setup's step "Look" and its list, in every shape
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun rc31PreviewSystem() = preview("rc31_preview_system", 3)
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun rc31PreviewSystemLarge() = preview("rc31_preview_system_large", 3, 1.3f) { it.themeIndex = 3 }
    @Config(qualifiers = "w800dp-h440dp-land-mdpi")
    @Test fun rc31PreviewSystemLargest() = preview("rc31_preview_system_largest", 3, 2f)
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun rc31SystemRow43Large() = preview("rc31_system_row_43_large", 3, 1.3f)
    @Config(qualifiers = "w480dp-h480dp-land-mdpi")
    @Test fun rc31SystemRowSquareLarge() = preview("rc31_system_row_square_large", 3, 1.3f)
    @Config(qualifiers = "w830dp-h411dp-land-mdpi")
    @Test fun rc31SystemRowSidewaysLarge() = preview("rc31_system_row_sideways_large", 3, 1.3f)
    /** The step, with "Follow system" chosen, in normal and large letters, and the list where there is one: on one sheet. */
    private fun lookStep(name: String, mode: app.hearth.ember.ThemeMode = app.hearth.ember.ThemeMode.SYSTEM) {
        try {
            val all = listOf(1f, 1.3f).flatMap { scale -> listOf(-1, 3).mapNotNull { list ->
                var one: android.graphics.Bitmap? = null
                org.robolectric.RuntimeEnvironment.setFontScale(scale)
                realEmber(name, prefs = { it.setupDone = false; it.themeIndex = mode.ordinal; it.controllerMode = app.hearth.ember.firelight.FireControllerMode.On }, draw = { v ->
                    one = android.graphics.Bitmap.createBitmap(v.width, v.height, android.graphics.Bitmap.Config.ARGB_8888).also { v.draw(android.graphics.Canvas(it)) }
                }) { putInt("step", app.hearth.ember.SetupStep.LOOK.ordinal); putIntArray("trail", intArrayOf(0)); putInt("themeList", list) }
                one
            } }
            val (w, h) = all[0].width to all[0].height
            val sheet = android.graphics.Bitmap.createBitmap(w * 2 + 8, h * 2 + 8, android.graphics.Bitmap.Config.ARGB_8888)
            android.graphics.Canvas(sheet).apply { drawColor(android.graphics.Color.GRAY); all.forEachIndexed { i, b -> drawBitmap(b, (i % 2) * (w + 8f), (i / 2) * (h + 8f), null) } }
            sheet.captureRoboImage("build/screens/$name.png")
        } finally { org.robolectric.RuntimeEnvironment.setFontScale(1f); app.hearth.ember.Prefs(org.robolectric.RuntimeEnvironment.getApplication()).themeIndex = 1 }
    }
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun rc31LookStepHandheld() = lookStep("rc31_look_step_handheld")
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun rc31LookStep43() = lookStep("rc31_look_step_43")
    @Config(qualifiers = "w480dp-h480dp-land-mdpi")
    @Test fun rc31LookStepSquare() = lookStep("rc31_look_step_square")
    @Config(qualifiers = "w480dp-h320dp-land-mdpi")
    @Test fun rc31LookStepSmall() = lookStep("rc31_look_step_small")
    @Config(qualifiers = "w830dp-h411dp-land-mdpi")
    @Test fun rc31LookStepSideways() = lookStep("rc31_look_step_sideways")
    @Config(qualifiers = "w411dp-h830dp-port-mdpi")
    @Test fun rc31LookStepPhone() = lookStep("rc31_look_step_phone")
    @Config(qualifiers = "w360dp-h780dp-port-mdpi")
    @Test fun rc31LookStepPhone360() = lookStep("rc31_look_step_phone360")
    @Config(qualifiers = "w320dp-h640dp-port-mdpi")
    @Test fun rc31LookStepPhone320() = lookStep("rc31_look_step_phone320")

    // ---- 0.3.0-rc32: kit beta

    /** Several screens on one sheet, [across] beside each other. */
    private fun sheetOf(name: String, across: Int, draw: List<() -> android.graphics.Bitmap>) = try {
        val all = draw.map { it() }
        val (w, h) = all[0].width to all[0].height
        val sheet = android.graphics.Bitmap.createBitmap((w + 8) * across - 8, (h + 8) * ((all.size + across - 1) / across) - 8, android.graphics.Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(sheet).apply { drawColor(android.graphics.Color.GRAY); all.forEachIndexed { i, b -> drawBitmap(b, (i % across) * (w + 8f), (i / across) * (h + 8f), null) } }
        sheet.captureRoboImage("build/screens/$name.png")
    } finally { org.robolectric.RuntimeEnvironment.setFontScale(1f); app.hearth.ember.Prefs(org.robolectric.RuntimeEnvironment.getApplication()).themeIndex = 1 }
    private fun one(scale: Float, theme: app.hearth.ember.ThemeMode = app.hearth.ember.ThemeMode.DARK, setup: Boolean = false, press: List<android.view.KeyEvent> = emptyList(), state: android.os.Bundle.() -> Unit): () -> android.graphics.Bitmap = {
        lateinit var b: android.graphics.Bitmap
        org.robolectric.RuntimeEnvironment.setFontScale(scale)
        realEmber("", prefs = { it.setupDone = !setup; it.themeIndex = app.hearth.ember.emberThemes.indexOfFirst { t -> t.name.equals(theme.name, ignoreCase = true) }; it.controllerMode = app.hearth.ember.firelight.FireControllerMode.On }, press = press, draw = { v ->
            b = android.graphics.Bitmap.createBitmap(v.width, v.height, android.graphics.Bitmap.Config.ARGB_8888).also { v.draw(android.graphics.Canvas(it)) }
        }, state = state)
        b
    }

    // the dimmed layer covers the bar: both windows in the three themes, then with large letters
    private val aboutOpen: android.os.Bundle.() -> Unit = { page(5)(this); putBoolean("about", true) }
    private val listOpen: android.os.Bundle.() -> Unit = { page(4)(this); putInt("controllerList", 0) }
    private fun windows(name: String) = sheetOf(name, 2, listOf(app.hearth.ember.ThemeMode.DARK, app.hearth.ember.ThemeMode.LIGHT, app.hearth.ember.ThemeMode.AMOLED).flatMap { t -> listOf(one(1f, t, state = aboutOpen), one(1f, t, state = listOpen)) } + listOf(one(1.3f, state = aboutOpen), one(1.3f, state = listOpen)))
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun rc32WindowsHandheld() = windows("rc32_windows_handheld")
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun rc32Windows43() = windows("rc32_windows_43")
    @Config(qualifiers = "w480dp-h480dp-land-mdpi")
    @Test fun rc32WindowsSquare() = windows("rc32_windows_square")
    @Config(qualifiers = "w830dp-h411dp-land-mdpi")
    @Test fun rc32WindowsSideways() = windows("rc32_windows_sideways")
    @Config(qualifiers = "w411dp-h830dp-port-mdpi")
    @Test fun rc32WindowsPhone() = windows("rc32_windows_phone")

    // the settings' cards at 1.3 and with the largest letters: the first card with the focus, and the last one
    private fun homes(name: String, wide: Boolean) {
        val (r, d) = android.view.KeyEvent.KEYCODE_DPAD_RIGHT to android.view.KeyEvent.KEYCODE_DPAD_DOWN
        val last = (if (wide) listOf(r, r, d) else listOf(r, d, d)).map { key(it) }
        val home: android.os.Bundle.() -> Unit = { putBoolean("settingsAnyway", true) }
        sheetOf(name, 2, listOf(1.3f, 2f).flatMap { s -> listOf(one(s, state = home), one(s, press = last, state = home)) })
    }
    @Config(qualifiers = "w830dp-h467dp-land-mdpi")
    @Test fun rc32HomeHandheld() = homes("rc32_home_largest_handheld", true)
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun rc32Home43() = homes("rc32_home_largest_43", false)
    @Config(qualifiers = "w480dp-h480dp-land-mdpi")
    @Test fun rc32HomeSquare() = homes("rc32_home_largest_square", false)
    @Config(qualifiers = "w830dp-h411dp-land-mdpi")
    @Test fun rc32HomeSideways() = homes("rc32_home_largest_sideways", true)
    @Config(qualifiers = "w411dp-h830dp-port-mdpi")
    @Test fun rc32HomePhone() = homes("rc32_home_largest_phone", false)

    // the first step of the setup, where the small logo gives way: the welcome and Hearth's question, in three sizes of letters
    private fun first(name: String) = sheetOf(name, 2, listOf(1f, 1.3f, 2f).flatMap { s -> listOf(app.hearth.ember.SetupStep.WELCOME, app.hearth.ember.SetupStep.HEARTH).map { step -> one(s, setup = true) { putInt("step", step.ordinal) } } })
    @Config(qualifiers = "w622dp-h467dp-land-mdpi")
    @Test fun rc32First43() = first("rc32_first_step_43")
    @Config(qualifiers = "w480dp-h480dp-land-mdpi")
    @Test fun rc32FirstSquare() = first("rc32_first_step_square")
    @Config(qualifiers = "w960dp-h720dp-land-mdpi")
    @Test fun rc32First960() = first("rc32_first_step_960")

    // the edit tools with an empty clipboard history: normal, large letters, the key sizes "Small" and "Large", Light and AMOLED
    private fun empty(name: String) {
        fun kb(size: Int = 1, mode: app.hearth.ember.ThemeMode = app.hearth.ember.ThemeMode.DARK) = app.hearth.ember.Kb().apply {
            editOn(); clips = emptyList(); keySize = size; enter = app.hearth.ember.EnterInfo("Search", app.hearth.ember.Ic.Search, null)
            look = app.hearth.ember.Look(app.hearth.ember.palette(mode, 0), confirmRight = false, lettersSwapped = false)
        }
        val all = listOf(kb() to 1f, kb() to 1.3f, kb(0) to 1f, kb(0) to 1.3f, kb(2) to 1f, kb(mode = app.hearth.ember.ThemeMode.LIGHT) to 1f, kb(mode = app.hearth.ember.ThemeMode.AMOLED) to 1f)
        rule.setContent {
            Column(Modifier.testTag("sheet")) { all.forEach { (k, scale) ->
                androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(1f, scale)) { app.hearth.ember.KeyboardView(k, onKey = { _, _ -> }, onHint = {}) }
            } }
        }
        rule.waitForIdle()
        rule.onNodeWithTag("sheet").captureRoboImage("build/screens/$name.png")
    }
    @Config(qualifiers = "w830dp-h2600dp-port-mdpi")
    @Test fun rc32EmptyHandheld() = empty("rc32_empty_history_handheld")
    @Config(qualifiers = "w960dp-h2600dp-port-mdpi")
    @Test fun rc32Empty43() = empty("rc32_empty_history_43")
    @Config(qualifiers = "w740dp-h2600dp-port-mdpi")
    @Test fun rc32EmptySideways() = empty("rc32_empty_history_sideways")

    // ---- 0.3.0-rc33: every sign in the middle of its key, the smaller buttons: also at the key size "Large", and "Small" on a phone held sideways
    @Config(qualifiers = "w830dp-h5600dp-port-mdpi")
    @Test fun rc33LargeHandheld() = sheet("rc33_large_keys_handheld", false, size = 2)
    @Config(qualifiers = "w830dp-h5600dp-port-mdpi")
    @Test fun rc33LargeHandheldLarge() = sheet("rc33_large_keys_handheld_large", false, large = true, size = 2)
    @Config(qualifiers = "w411dp-h5600dp-port-mdpi")
    @Test fun rc33LargePhone() = sheet("rc33_large_keys_phone", true, size = 2)
    @Config(qualifiers = "w780dp-h4600dp-port-mdpi")
    @Test fun rc33SmallSideways() = sheet("rc33_small_keys_sideways", false, size = 0)
    @Config(qualifiers = "w780dp-h4600dp-port-mdpi")
    @Test fun rc33SmallSidewaysLarge() = sheet("rc33_small_keys_sideways_large", false, large = true, size = 0)
}
