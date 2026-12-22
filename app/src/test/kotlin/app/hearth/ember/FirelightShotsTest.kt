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
import androidx.compose.ui.test.onRoot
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

    @Test fun realEditTools() = board("ember_real_edit") { _ ->
        val kb = app.hearth.ember.Kb().apply { layer = app.hearth.ember.Layer.EDIT; row = 1; col = 1 }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) { app.hearth.ember.KeyboardView(kb, onKey = { _, _ -> }, onHint = {}) }
    }

    /**
     * The real app, started as on a device with no data of its own yet, and drawn as it is. As screens move to Firelight,
     * these pictures show the real thing next to the boards. A screen that needs saved data or a device feature may draw
     * its first-run or empty state, or fail here: the picture step never stops the build.
     */
    private fun real(name: String, activity: Class<out android.app.Activity>) {
        val a = org.robolectric.Robolectric.buildActivity(activity).setup().get()
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(6))
        a.window.decorView.captureRoboImage("build/screens/$name.png")
    }

    @Test fun realSettings() = real("real_settings", app.hearth.ember.SettingsActivity::class.java)
}
