package app.hearth.ember

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import app.hearth.ember.firelight.*
import app.hearth.ember.firelight.ember.*

/** Only on the test branch: the new parts of kit 32. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h720dp-land-mdpi", application = android.app.Application::class)
class Kit32Test {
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

    private val counts = mapOf(FireApp.Hearth to 6, FireApp.Cauldron to 4, FireApp.Ember to 5, FireApp.Wildfire to 4, FireApp.Skewer to 4)

    @Composable
    private fun Logos(pal: FirePal, between: Float) = Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        counts.forEach { (app, n) -> Row(horizontalArrangement = Arrangement.spacedBy(30.dp)) {
            for (i in 0 until n) if (i + between <= n - 1) FireMark(app, pal, 124.dp, growth = FireGrowth(i + between, n))
        } }
    }

    @Test fun logos() = board("kit32_logos", firePal(FireMode.Dark)) { Logos(it, 0f) }
    @Test fun logosBetween() = board("kit32_logos_between", firePal(FireMode.Dark)) { Logos(it, 0.3f) }
    @Test fun logosLight() = board("kit32_logos_light", firePal(FireMode.Light)) { Logos(it, 0f) }
    @Test fun logosFive() = board("kit32_logos_five", firePal(FireMode.Dark, FireFlare)) { pal ->
        Column(Modifier.padding(12.dp)) { listOf(FireApp.Cauldron, FireApp.Wildfire, FireApp.Skewer).forEach { app -> Row { for (i in 0..4) FireMark(app, pal, 150.dp, growth = FireGrowth(i.toFloat(), 5)) } } }
    }

    /** Each step builds the frame anew, as Ember does: the logo has to go on from where it was. */
    @Test fun setupMoves() {
        var step by mutableIntStateOf(0)
        val names = listOf("Welcome", "From your console", "Folders", "Done")
        val pal = firePal(FireMode.Dark)
        rule.setContent { EmberFireType { FireBackdrop(pal) { key(step) {
            FireSetupFrame(FireApp.Skewer, pal, names, step, "Welcome to Skewer", text = "A sentence.", bar = step != 2, content = {}, buttons = { FireButton("Next", pal, true) })
        } } } }
        rule.waitForIdle(); shot("kit32_setup_0")
        rule.mainClock.autoAdvance = false
        step = 1
        repeat(3) { rule.mainClock.advanceTimeByFrame() }
        rule.mainClock.advanceTimeBy(160); shot("kit32_setup_1")
        rule.mainClock.advanceTimeBy(1200); shot("kit32_setup_2")
        rule.mainClock.autoAdvance = true
        step = 2; rule.waitForIdle(); shot("kit32_setup_3")
    }

    @Composable
    private fun Flare(pal: FirePal) = Column(Modifier.padding(28.dp).width(760.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FireSettingGroup("Flare", pal)
        FireSettingRow("Focused", pal, true, sub = "A line", ember = true) { FireSwitch(true, pal, onFocusFill = true) }
        FireSettingRow("On", pal, false, sub = "A line", ember = true) { FireSwitch(true, pal) }
        FireSettingRow("Downloading", pal, false, download = FireDownload(0.4f))
        FireQuickRow("Quick menu row", pal, true, icon = FireIcons.settings)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { FireButton("Cancel", pal, true); FireButton("Update", pal, false, style = FireButtonStyle.Accent) }
    }
    @Test fun flareDark() = board("kit32_flare_dark", firePal(FireMode.Dark, FireFlare)) { Flare(it) }
    @Test fun flareLight() = board("kit32_flare_light", firePal(FireMode.Light, FireFlare)) { Flare(it) }
    @Test fun flareAmoled() = board("kit32_flare_amoled", firePal(FireMode.Amoled, FireFlare)) { Flare(it) }

    @Test fun flareIsKnown() {
        listOf(0xFFFF7A1F, 0xFFB4510A, 0xFFFF4D1C, 0xFFC73C16).forEach { assertTrue(isFlare(Color(it))); assertEquals(firePal(FireMode.Dark, FireFlare), firePal(FireMode.Dark, Color(it))) }
        listOf(0xFFFFB454, 0xFFFFA24D, 0xFFFF6B6B, 0xFFFF8A3D).forEach { assertFalse(isFlare(Color(it))) }
    }

    @Test fun titles() = board("kit32_titles", firePal(FireMode.Dark)) { pal ->
        Column {
            listOf(700, 330, 250, 200).forEach { w -> FireHeader(Modifier.width(w.dp), side = 16.dp, right = { FireStatus("16:48", 82, pal) }) { FireScreenTitle("Players and saves", pal, sub = "Settings", onBack = {}) } }
            FireHeader(Modifier.width(330.dp), side = 16.dp) { FireScreenTitle("Hearth", pal, sub = "Settings", onBack = {}) }
        }
    }

    @Test fun changes() = board("kit32_changes", firePal(FireMode.Dark)) { pal -> FireScrim(pal) {
        FireChangesDialog("Hearth", "0.3.0-rc18", FireUpdateNotes((1..14).map { "Point $it, which says what is new in one sentence and sometimes needs a second line because it is long" }), pal, name = "Firelight")
    } }
    @Test fun changesNone() = board("kit32_changes_none", firePal(FireMode.Light)) { pal -> FireScrim(pal) { FireChangesDialog("Hearth", "0.3.0-rc18", null, pal) } }

    @Test fun growth() {
        assertEquals(listOf(1, 2, 3), (1..3).map { FireGrowth(0f, 4).stepOf(it, 3) })
        assertEquals(listOf(1, 3, 4), (1..3).map { FireGrowth(0f, 5).stepOf(it, 3) })
        assertEquals(listOf(2, 4), (1..2).map { FireGrowth(0f, 5).stepOf(it, 2) })
        for (n in 2..9) for (of in 2..3) { assertEquals(1f, FireGrowth(n - 1f, n).part(of, of)); assertEquals(1f, FireGrowth(n - 1f, n).flame, 0.001f); if (n > of) assertEquals(0f, FireGrowth(0f, n).part(1, of)) }
        for (n in 2..9) for (i in 0 until n) for (k in 1..3) assertTrue(FireGrowth(i.toFloat(), n).part(k, 3).let { it == 0f || it == 1f })
    }

    @Test fun letters() {
        assertEquals("A", FireLetters().confirm); assertEquals("B", FireLetters().back)
        assertEquals("B confirms", FireLetters.from(false, "B").value); assertEquals("A", FireLetters.from(false, "B").back)
        assertEquals("Y", FireLetters.from(false, "B").printed("X")); assertEquals("A confirms", FireLetters.from(true, "A").value)
        assertEquals("B", FireLetters.from(true, "B").confirm); assertEquals("Start", FireLetters.from(false, "B").printed("Start"))
        assertEquals("STEP 3 OF 5  \u00B7  1 OF 2", fireSetupCount(2, 5, 0, 2)); assertEquals(5, fireUpdateNotes((1..5).joinToString("\n") { "- p" + it }, most = 9).lines.size)
    }
}
