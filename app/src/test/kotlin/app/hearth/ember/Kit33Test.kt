package app.hearth.ember

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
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

/** Only on the test branch: the new parts of kit 33. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h720dp-land-mdpi", application = android.app.Application::class)
class Kit33Test {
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

    @Composable
    private fun Cards(pal: FirePal, width: Int) = Column(Modifier.padding(24.dp).width(width.dp), verticalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
        val short = "Hearth folder" to "On internal storage"
        val long = "Create a Hearth folder on the SD card" to "Games, saves and backups in one place, and the other apps of the family find them there by themselves"
        listOf(short to long, long to short, short to short).forEachIndexed { r, (a, b) ->
            Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
                listOf(a, b).forEachIndexed { i, c ->
                    FireOptionCard(c.first, c.second, pal, r == 1 && i == 0, Modifier.weight(1f).fillMaxHeight().testTag("card$r$i"), false, task = if (r < 2) FireSetupTask(i == 0, i == 1) else null)
                }
            }
        }
    }

    private fun high(tag: String) = rule.onNodeWithTag(tag).fetchSemanticsNode().size.height

    @Test fun cardsPhone() {
        board("kit33_cards_phone", firePal(FireMode.Dark)) { Cards(it, 360) }
        for (r in 0..2) assertEquals(high("card${r}0"), high("card${r}1"))
        assertTrue(high("card00") > high("card20"))
    }
    @Test fun cardsWide() = board("kit33_cards_wide", firePal(FireMode.Light)) { Cards(it, 900) }

    @Test fun library() = board("kit33_library", firePal(FireMode.Dark)) { pal ->
        Column(Modifier.padding(28.dp).width(460.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FireQuickRow("Back to library", pal, true, icon = FireIcons.library)
            FireQuickRow("Back to library", pal, false, icon = FireIcons.library)
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) { listOf(20, 24, 48, 120).forEach { FireIcon(FireIcons.library, pal.text, size = it.dp) } }
        }
    }

    /** The light of the loading line stays inside the line, all the way across: beside it nothing is ever drawn. */
    @Test fun loadingLine() {
        val pal = firePal(FireMode.Dark, FireFlare)
        rule.mainClock.autoAdvance = false
        rule.setContent { Box(Modifier.size(600.dp, 60.dp).background(Color.Black).testTag("room"), contentAlignment = Alignment.Center) { FireLoadingLine(pal, Modifier.width(300.dp)) } }
        var seen = 0
        repeat(13) { n ->
            rule.mainClock.advanceTimeBy(100)
            val b = rule.onNodeWithTag("room").captureToImage().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)
            for (x in 0 until b.width) {
                val on = (0 until b.height).any { y -> b.getPixel(x, y) and 0xFFFFFF != 0 }
                if (on) seen++
                if (x < 149 || x > 450) assertEquals("light beside the line at $x, picture $n", false, on)
            }
        }
        assertTrue("the light was never seen", seen > 300)
    }

    /** In a window, with the light at its very start and end. */
    @Test fun loadingInDialog() {
        val pal = firePal(FireMode.Dark, FireFlare)
        rule.mainClock.autoAdvance = false
        rule.setContent { EmberFireType { FireBackdrop(pal) { FireScrim(pal) { FireDialogCard("Adding the kit", pal, content = { FireLoadingLine(pal) }, buttons = { FireButton("Cancel", pal, true) }) } } } }
        rule.mainClock.advanceTimeBy(200); shot("kit33_dialog_start")
        rule.mainClock.advanceTimeBy(900); shot("kit33_dialog_end")
    }

    @Test fun artworkFolder() {
        assertEquals("Backups/Artwork/hearth", HearthFolder.artwork("hearth"))
        assertEquals(33, FireSpec.VERSION)
    }
}
