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
}
