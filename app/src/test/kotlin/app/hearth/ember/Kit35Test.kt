package app.hearth.ember

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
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
import kotlin.math.abs
import kotlin.math.sqrt

/** Only on the test branch: the new parts of kit 35. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h720dp-land-mdpi", application = android.app.Application::class)
class Kit35Test {
    @get:Rule(order = 0)
    val register = object : org.junit.rules.TestWatcher() {
        override fun starting(description: org.junit.runner.Description) {
            val app = org.robolectric.RuntimeEnvironment.getApplication()
            org.robolectric.Shadows.shadowOf(app.packageManager).addActivityIfNotPresent(android.content.ComponentName(app, androidx.activity.ComponentActivity::class.java))
        }
    }

    @get:Rule(order = 1)
    val rule = createComposeRule()

    private fun board(name: String, pal: FirePal, content: @Composable (FirePal) -> Unit) {
        rule.setContent { EmberFireType { FireBackdrop(pal) { content(pal) } } }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/screens/$name.png")
    }

    @Composable
    private fun Logos(pal: FirePal) = Column(Modifier.padding(40.dp), verticalArrangement = Arrangement.spacedBy(30.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(30.dp), verticalAlignment = Alignment.CenterVertically) { FireApp.entries.forEach { FireMark(it, pal, 124.dp) } }
        Row(horizontalArrangement = Arrangement.spacedBy(30.dp), verticalAlignment = Alignment.CenterVertically) { listOf(210, 64, 34, 24, 20).forEach { FireMark(FireApp.Woodpile, pal, it.dp) }
            Box(Modifier.background(pal.focusFill).padding(20.dp)) { FireMark(FireApp.Woodpile, pal.markOnFocus(), 64.dp) } }
    }

    @Test fun logosDark() = board("kit35_logos_dark", firePal(FireMode.Dark)) { Logos(it) }
    @Test fun logosLight() = board("kit35_logos_light", firePal(FireMode.Light)) { Logos(it) }

    @Test fun growth() = board("kit35_growth", firePal(FireMode.Dark)) { pal ->
        Column(Modifier.padding(30.dp), verticalArrangement = Arrangement.spacedBy(30.dp)) {
            for (n in listOf(5, 4)) Row(horizontalArrangement = Arrangement.spacedBy(40.dp)) { repeat(n) { FireMark(FireApp.Woodpile, pal, 160.dp, growth = FireGrowth(it.toFloat(), n)) } }
            Row(horizontalArrangement = Arrangement.spacedBy(40.dp)) { listOf(0.1f, 0.25f, 0.5f, 1.15f, 1.4f, 2.3f).forEach { FireMark(FireApp.Woodpile, pal, 160.dp, growth = FireGrowth(it, 5)) } }
        }
    }

    @Test fun setup() = board("kit35_setup", firePal(FireMode.Dark)) { pal ->
        FireSetupFrame(FireApp.Woodpile, pal, listOf("Welcome", "Files", "Extras", "Look", "Done"), 2, "A few extras", text = "All optional. You find them in Settings too.", animate = false,
            content = { FireOptionCard("Notifications", "Long copies, and buttons for your music", pal, true, animate = false, task = FireSetupTask(false, true)) }, buttons = { FireButton("Back", pal, false); FireButton("Skip", pal, false) })
    }

    @Test fun icons() = board("kit35_icons", firePal(FireMode.Dark)) { pal ->
        val i = FireIcons
        val all = listOf("archive" to i.archive, "video" to i.video, "music" to i.music, "document" to i.document, "app" to i.app, "save" to i.save, "trash" to i.trash, "copy" to i.copy, "move" to i.move, "rename" to i.rename,
            "share" to i.share, "openWith" to i.openWith, "biggest" to i.biggest, "root" to i.root, "key" to i.key, "forward" to i.forward, "pause" to i.pause, "next" to i.next, "previous" to i.previous)
        assertEquals(19, all.size)
        Column(Modifier.padding(30.dp), verticalArrangement = Arrangement.spacedBy(30.dp)) {
            all.chunked(7).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) { row.forEach { (n, p) -> Column(Modifier.width(140.dp), horizontalAlignment = Alignment.CenterHorizontally) { FireIcon(p, pal.text, size = 90.dp); FireIcon(p, pal.text); BasicText(n, style = fireText(FireType.BODY, pal.sub)) } } } }
        }
    }

    private val long = "https://www.example.com/a/very/long/address/that/does/not/fit/into/the/field/and/ends/here"

    @Composable
    private fun Fields(pal: FirePal) = Column(Modifier.padding(30.dp).width(460.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        FireField(long, "Search", pal, false)
        FireField(long, "Search", pal, false, typing = true)
        FireField("Zel", "Search", pal, false, typing = true)
        FireField("", "Search your games", pal, false, typing = true)
        FireField("", "Search your games", pal, false)
        FireField(long, "Search", pal, true, animate = false)
        FireField(long, "Search", pal, true, animate = false, typing = true)
        FireField(long, "Search", pal, false, typing = true, trailing = { BasicText("3 results", style = fireText(FireType.SMALL, pal.sub)) })
        FireField("Zel", "Search", pal, false, icon = null, typing = true)
    }

    @Test fun fieldsDark() = board("kit35_fields_dark", firePal(FireMode.Dark)) { Fields(it) }
    @Test fun fieldsLight() = board("kit35_fields_light", firePal(FireMode.Light, FireFlare)) { Fields(it) }

    @Test fun air() {
        val room = 270f; val air = FireSpec.LIST_AIR.value; val fade = FireSpec.LIST_FADE.value
        assertEquals(26f, air); assertEquals(24f, fade); assertEquals(35, FireSpec.VERSION)
        for (size in listOf(40f, 60f, 200f)) for (at in -300..600 step 7) {
            val after = at - fireAirScroll(at.toFloat(), size, room, air)
            assertTrue("$size at $at", after >= fade && after + size <= room - fade)
        }
        assertEquals("already clear", 0f, fireAirScroll(100f, 60f, room, air), 0f)
        assertEquals("the middle", 10f, 90f - fireAirScroll(90f, 250f, room, air), 0f)
        assertEquals("its start", 0f, 90f - fireAirScroll(90f, 400f, room, air), 0f)
        assertEquals("woodpile-backup-", HearthFolder.backupPrefix("woodpile"))
    }

    /** The loudness of every 100 ms, to compare with the sound Paul chose. */
    @Test fun sound() {
        val x = FireSounds.render(FireSound.SplashWoodpile)
        assertEquals(0.47f, x.maxOf { abs(it) }, 0.002f)
        println("WOODSOUND " + x.toList().chunked(4410).joinToString(",") { c -> "%.4f".format(java.util.Locale.US, sqrt(c.sumOf { v -> (v * v).toDouble() } / 4410)) })
    }
}
