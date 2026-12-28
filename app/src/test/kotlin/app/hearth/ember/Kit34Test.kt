package app.hearth.ember

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import app.hearth.ember.firelight.*
import app.hearth.ember.firelight.ember.*

/** Only on the test branch: the new parts of kit 34. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h720dp-land-mdpi", application = android.app.Application::class)
class Kit34Test {
    @get:Rule(order = 0)
    val register = object : org.junit.rules.TestWatcher() {
        override fun starting(description: org.junit.runner.Description) {
            val app = org.robolectric.RuntimeEnvironment.getApplication()
            org.robolectric.Shadows.shadowOf(app.packageManager).addActivityIfNotPresent(
                android.content.ComponentName(app, androidx.activity.ComponentActivity::class.java),
            )
        }
    }

    @get:Rule(order = 1)
    val rule = createComposeRule()

    private fun shot(name: String) { rule.onRoot().captureRoboImage("build/screens/$name.png") }

    private fun board(name: String, pal: FirePal, content: @Composable (FirePal) -> Unit) {
        rule.setContent { EmberFireType { FireBackdrop(pal) { content(pal) } } }
        rule.waitForIdle()
        shot(name)
    }

    private val many = listOf("DM_ONE=1", "DM_TWO=2", "DM_THREE=3", "DM_FOUR=4", "DM_FONT=/storage/emulated/0/Skewer/fonts/a very long name of a font.ttf", "DM_SIX=6", "DM_SEVEN=7", "DM_EIGHT=8", "DM_LAST=").joinToString("\n")

    @Composable
    private fun Entry(pal: FirePal, lines: FireLines, shift: Boolean = false, enter: Boolean = true) = Row(Modifier.padding(28.dp), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
        FireKeyGrid(if (shift) FireKeys.SHIFTED else FireKeys.PLAIN, pal, 4 to 7, key = FireKeys.KEY, gap = FireKeys.GAP, shift = shift, enter = enter)
        FireLinesField(lines, "Notes", pal, false, Modifier.weight(1f).testTag("field"))
    }

    @Test fun end() = board("kit34_end", firePal(FireMode.Dark)) { Entry(it, FireLines(many)) }
    @Test fun start() = board("kit34_start", firePal(FireMode.Light)) { Entry(it, FireLines(many, 3), shift = true) }
    @Test fun middle() = board("kit34_middle", firePal(FireMode.Amoled, FireFlare)) { Entry(it, FireLines(many, 70)) }
    @Test fun newLine() = board("kit34_new_line", firePal(FireMode.Dark)) { Entry(it, FireLines("One\n")) }
    @Test fun empty() = board("kit34_empty", firePal(FireMode.Dark)) { Entry(it, FireLines(""), enter = false) }
    @Test fun focused() = board("kit34_focused", firePal(FireMode.Dark)) { FireLinesField(FireLines("am start -n pkg/.Activity -e ROM {file.path} ".repeat(4).trim()), "", it, true, Modifier.padding(40.dp).width(520.dp), height = 120.dp) }

    @Test fun typing() {
        assertEquals(FireLines("a\nb", 2), FireLines("ab", 1).type("\n"))
        assertEquals(FireLines("b", 0), FireLines("ab", 1).delete())
        assertEquals(FireLines("ab", 0), FireLines("ab", 0).delete())
        assertEquals(FireLines("ab", 0), FireLines("ab", 0).move(-1))
        assertEquals(FireLines("ab", 2), FireLines("ab").move(1))
        val fire = "\uD83D\uDD25"
        assertEquals(FireLines("x", 1), FireLines("x$fire").delete())
        assertEquals(1, FireLines("x$fire").move(-1).caret)
        assertEquals(34, FireSpec.VERSION)
    }

    /** A finger puts the caret where it taps, also after the field has scrolled. */
    @Test fun place() {
        var at = -1
        rule.setContent { EmberFireType { FireLinesField(FireLines(many), "", firePal(FireMode.Dark), false, Modifier.width(500.dp).testTag("field"), onPlace = { at = it }) } }
        rule.waitForIdle()
        rule.onNodeWithTag("field").performTouchInput { click(androidx.compose.ui.geometry.Offset(400f, 150f)) }
        rule.waitForIdle()
        assertTrue("caret at $at", at > many.indexOf("DM_SIX"))
    }
}
