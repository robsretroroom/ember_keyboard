package app.hearth.ember

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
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

/** Only on the test branch: the new parts of kit 36. A handheld has about 830 by 467 units. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w830dp-h467dp-land-hdpi", application = android.app.Application::class)
class Kit36Test {
    @get:Rule(order = 0)
    val register = object : org.junit.rules.TestWatcher() {
        override fun starting(description: org.junit.runner.Description) {
            val app = org.robolectric.RuntimeEnvironment.getApplication()
            org.robolectric.Shadows.shadowOf(app.packageManager).addActivityIfNotPresent(android.content.ComponentName(app, androidx.activity.ComponentActivity::class.java))
        }
    }

    @get:Rule(order = 1)
    val rule = createComposeRule()

    private fun board(name: String, pal: FirePal = firePal(FireMode.Dark), content: @Composable (FirePal) -> Unit) {
        rule.setContent { EmberFireType { FireBackdrop(pal) { content(pal) } } }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/screens/$name.png")
    }
    private fun box(tag: String) = rule.onNodeWithTag(tag).getUnclippedBoundsInRoot()
    private fun full(tag: String) = box(tag).let { assertEquals("$tag is as high as it should be", 44f, (it.bottom - it.top).value, 0.6f); it }

    @Composable
    private fun Setup(pal: FirePal, band: Boolean, bar: Boolean = true, words: List<String> = listOf("Back", "Next"), compact: Boolean = false, cards: Int = 3) = CompositionLocalProvider(LocalFireBand provides band) {
        FireSetupFrame(FireApp.Woodpile, pal, listOf("Welcome", "Files", "Extras", "Look", "Done"), 1, "Welcome to Woodpile", text = "Copy, move and unpack files, look at pictures, play music and videos.", animate = false, bar = bar, compact = compact,
            content = {
                val s = rememberScrollState()
                Column(Modifier.weight(1f, false).fireListFade(s).verticalScroll(s).padding(vertical = 8.dp), Arrangement.spacedBy(12.dp)) { repeat(cards) { FireSettingRow("Card $it", pal, it == 0, sub = "What it does", animate = false) { FireSettingValue("On", pal, it == 0) } } }
            },
            buttons = { words.forEach { FireButton(it, pal, false, Modifier.testTag(it)) } })
    }

    @Test fun setup() { board("kit36_setup") { Setup(it, false) }; val b = full("Back"); assertEquals(288f, b.left.value, 1f); assertTrue(b.top.value > 467 - 56) }
    @Test fun setupBand() = board("kit36_setup_band", firePal(FireMode.Light)) { Setup(it, true) }
    @Test fun setupTouch() { board("kit36_setup_touch") { Setup(it, false, bar = false) }; full("Next") }
    @Test fun setupWide() { board("kit36_setup_wide") { Setup(it, false, words = listOf("Back", "Show me how it works", "Open my games and start playing")) }; assertTrue(full("Open my games and start playing").right.value <= 830 - 27) }
    @Test @Config(qualifiers = "w411dp-h850dp-port-hdpi") fun setupUpright() { board("kit36_setup_upright") { Setup(it, false, compact = true) }; assertTrue(full("Next").bottom.value < 850 - 56) }

    @Composable
    private fun Window(pal: FirePal, text: String?, rows: Int) = FireScrim(pal) {
        FireDialogCard("Launch variant", pal, text = text, content = if (rows == 0) null else ({
            val s = rememberScrollState()
            Column(Modifier.weight(1f, false).fireListFade(s).verticalScroll(s)) { repeat(rows) { FireSettingRow("Variant $it", pal, it == 0, sub = "What it does", animate = false) { FireSettingValue("", pal, it == 0) } } }
        })) { FireButton("Cancel", pal, false, Modifier.testTag("Cancel")); FireButton("Close", pal, true, Modifier.testTag("Close"), animate = false) }
    }
    private fun window(name: String, text: String?, rows: Int) { board(name) { Window(it, text, rows) }; assertTrue(full("Close").bottom.value <= 467 - 12 - 21); full("Cancel") }
    @Test fun windowLong() = window("kit36_window_long", "How this game starts. It counts only for this game, and you can change it back at any time.", 12)
    @Test fun windowShort() = window("kit36_window_short", "How this game starts.", 2)
    @Test fun windowText() = window("kit36_window_text", "One long text that goes on and on. ".repeat(60), 0)
    @Test @Config(qualifiers = "w480dp-h320dp-land-hdpi") fun windowSmallest() { board("kit36_window_smallest") { Window(it, "How this game starts.", 12) }; full("Close") }

    @Test fun lists() = board("kit36_lists") { pal ->
        Row(Modifier.padding(20.dp).height(300.dp), Arrangement.spacedBy(20.dp)) {
            listOf(0, 5, 29).forEach { at -> val l = rememberLazyListState(at); LazyColumn(Modifier.weight(1f).fireListFade(l), l) { items(30) { BasicText("Row $it", Modifier.padding(8.dp), style = fireText(FireType.ROW, pal.text)) } } }
            listOf(0, 20, 59).forEach { at -> val l = rememberLazyGridState(at); LazyVerticalGrid(GridCells.Fixed(2), Modifier.weight(1f).fireListFade(l), l) { items(60) { BasicText("Tile $it", Modifier.padding(8.dp), style = fireText(FireType.ROW, pal.text)) } } }
        }
    }
    @Test fun licences() = board("kit36_licences") { pal -> FireLicences(FireApp.Woodpile, List(14) { FireLicence("Library $it", "Apache 2.0", "Its owner", "A long licence text. ".repeat(120)) }, 1, pal, animate = false) }

    @Test fun ember() = board("kit36_ember") { pal ->
        Column(Modifier.padding(60.dp), Arrangement.spacedBy(40.dp)) { FireWork.entries.forEach { w -> Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) { FireWorkEmber(w, pal, size = 30.dp, animate = false); FireWorkEmber(w, pal, animate = false); BasicText(w.name, style = fireText(FireType.ROW, pal.text)) } } }
    }

    @Test fun work() {
        var on by mutableStateOf(false); var bad by mutableStateOf(false); var now: FireWork? = null
        rule.mainClock.autoAdvance = false
        rule.setContent { now = rememberFireWork(on, bad) }
        fun after(ms: Long) = run { androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications(); rule.mainClock.advanceTimeBy(ms); rule.runOnIdle { now } }
        assertEquals(null, after(50))
        on = true; assertEquals(null, after(200)); on = false; assertEquals("quick work never shows", null, after(1000))
        on = true; assertEquals(FireWork.Working, after(500)); assertEquals(FireWork.Working, after(5000))
        on = false; assertEquals(FireWork.Done, after(500)); assertEquals(null, after(1000))
        on = true; after(500); bad = true; on = false; assertEquals(FireWork.Failed, after(500)); assertEquals(null, after(1000))
        bad = false; on = true; after(500); on = false; after(300); on = true; assertEquals("goes on at once", FireWork.Working, after(50)); assertEquals(FireWork.Working, after(2000))
        assertEquals(36, FireSpec.VERSION)
    }
}
