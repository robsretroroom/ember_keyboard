package app.hearth.ember

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import app.hearth.ember.firelight.*
import app.hearth.ember.firelight.ember.*

private const val W2 = "w833dp-h469dp-land-hdpi"
private const val T2 = "w622dp-h467dp-land-hdpi"
private const val SQ2 = "w480dp-h480dp-land-hdpi"
private const val SIDE2 = "w740dp-h360dp-land-hdpi"
private const val UP2 = "w411dp-h830dp-port-hdpi"
private const val UPS2 = "w360dp-h640dp-port-hdpi"

/** Only on the test branch: the new parts of kit 42. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = W2, application = android.app.Application::class)
class Kit42Test {
    @get:Rule(order = 0)
    val register = object : org.junit.rules.TestWatcher() {
        override fun starting(description: org.junit.runner.Description) {
            val app = org.robolectric.RuntimeEnvironment.getApplication()
            org.robolectric.Shadows.shadowOf(app.packageManager).addActivityIfNotPresent(android.content.ComponentName(app, androidx.activity.ComponentActivity::class.java))
        }
    }
    @get:Rule(order = 1) val rule = createComposeRule()

    private fun board(name: String, light: Boolean = false, content: @Composable BoxScope.(FirePal) -> Unit) {
        val pal = firePal(if (light) FireMode.Light else FireMode.Dark, Color(0xFFFFB454))
        rule.setContent { EmberFireType { CompositionLocalProvider(LocalFireBand provides false) { FireBackdrop(pal) { content(pal) } } } }
        rule.waitForIdle(); rule.onRoot().captureRoboImage("build/screens/k42_$name.png")
    }
    private fun box(tag: String) = rule.onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot()
    private fun w(tag: String) = box(tag).let { (it.right - it.left).value }
    private fun h(tag: String) = box(tag).let { (it.bottom - it.top).value }

    // ---- the menus' icons

    private fun menu(name: String, light: Boolean) = board("menu_$name", light) { pal ->
        FireMenuPanel("Menu", pal, Modifier.align(Alignment.BottomEnd)) {
            listOf(Triple("Settings", FireIcons.settings, ""), Triple("View", FireIcons.grid, "Grid"), Triple("Sort by", FireIcons.sortBy, "A to Z"), Triple("Look for new games", FireIcons.lookForGames, ""), Triple("Platform settings", FireIcons.pad, ""), Triple("Add platform", FireIcons.addPlatform, ""))
                .forEachIndexed { i, (l, icon, v) -> FireRow(l, pal, i == 2, icon = icon, animate = false, trailing = if (v.isEmpty()) null else ({ BasicText(v, style = fireText(FireType.HINT, if (i == 2) pal.onFocusSub else pal.sub)) })) }
        }
    }
    @Test fun menuDark() = menu("dark", false)
    @Test fun menuLight() = menu("light", true)

    // ---- the tiles of a quick menu

    private fun tiles(name: String, wide: Dp, light: Boolean = false) = board("tiles_$name", light) { pal ->
        Column(Modifier.width(wide).align(Alignment.Center).testTag("panel"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(listOf("Wi-Fi" to "Connected", "Bluetooth" to "On"), listOf("Do not disturb" to "Allow first", "Rotation lock" to "Off"), listOf("Theme" to "Follow system", "Keep awake" to "On"), listOf("A name that is far too long for any tile" to "A state that is far too long as well", "Unbreakablewordwithoutanyspaces" to "")).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { row.forEach { (l, s) -> FireToggleTile(FireIcons.moon, l, s, s == "On", pal, l == "Do not disturb", Modifier.weight(1f).testTag(l), animate = false) } }
            }
        }
    }
    private fun sameHigh(high: Float) = listOf("Wi-Fi", "Bluetooth", "Do not disturb", "Rotation lock", "Keep awake").forEach { assertEquals(it, high, h(it), 0.7f) }
    @Test fun tilesWide() { tiles("wide", 350.dp); sameHigh(74f) }
    /** As wide as the panel leaves them on 4:3. */
    @Test @Config(qualifiers = T2) fun tiles43() { tiles("43", 286.dp); sameHigh(74f) }
    @Test @Config(qualifiers = T2, fontScale = 1.3f) fun tiles43Large() { tiles("43_large", 286.dp); sameHigh(96.2f)
        // no word of ours is broken in two
        listOf("Wi-Fi", "Bluetooth", "Do not disturb", "Rotation lock", "Theme", "Keep awake").forEach { s ->
            val l = mutableListOf<androidx.compose.ui.text.TextLayoutResult>(); rule.onNodeWithText(s, useUnmergedTree = true).fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action!!.invoke(l)
            for (i in 0 until l[0].lineCount - 1) assertTrue("$s breaks between words", s[l[0].getLineEnd(i) - 1] == ' ' || s[l[0].getLineEnd(i)] == ' ')
        }
    }
    @Test @Config(qualifiers = UPS2) fun tilesPhone() { tiles("phone", 324.dp, light = true); sameHigh(74f) }
    /** The kit stops at 1.3 ([FireType.MAX_FONT_SCALE]). */
    @Test @Config(qualifiers = UPS2, fontScale = 1.5f) fun tilesPhoneLargest() { tiles("phone_largest", 324.dp); sameHigh(96.2f) }

    // ---- the empty search with a button

    /** As the four apps draw it: their own key size, and the results below where the kit says so. */
    private fun search(name: String, wide: Int, high: Int, words: String, keys: Boolean = true, folder: String = "Downloads", over: Boolean = false, results: Boolean = false) {
        val below = fireSearchBelow(wide.dp, high.dp)
        board("search_$name") { pal ->
            FireSearchScreen(
                FireApp.Woodpile, "zebra", "Search", "1 found", pal, keys = keys, upright = below, animate = false, side = if (high > wide || wide < 600) 16.dp else 28.dp,
                keyGrid = { FireKeyGrid(listOf("1234567890", "qwertyuiop", "asdfghjkl;", "zxcvbnm,./", "-=[]\\'`"), pal, null, key = minOf(fireSearchKey(wide.dp), ((high - 161).dp) / 6), gap = 3.dp, animate = false) },
                empty = if (results) null else FireSearchEmpty("Nothing found", "Not in $folder.", FireSearchButton("Search everywhere", "Everywhere", true, Modifier.testTag("button"))),
            ) { Box(Modifier.testTag("result")) { FireRow("Zebra crossing at night.png", pal, true, sub = "SD card, Pictures", icon = FireIcons.image, animate = false) } }
            if (over) FireScrim(pal) { FireDialogCard("Forget this search?", pal, text = "It goes from the list.") { FireButton("Cancel", pal, true, style = FireButtonStyle.Quiet, animate = false); FireButton("Forget", pal, false, style = FireButtonStyle.Accent, animate = false) } }
        }
        if (results) { assertTrue("a result has room: ${w("result")}", w("result") >= 160f); return }
        val r = rule.onRoot().getUnclippedBoundsInRoot(); val b = box("button")
        assertEquals("the button keeps its height", 44f, h("button"), 0.7f); assertTrue("inside the box: $b in $r", b.bottom <= r.bottom - FireSpec.BAR && b.left >= r.left && b.right <= r.right)
        // nothing of the words is cut
        val text = rule.onNodeWithText(words, useUnmergedTree = true).fetchSemanticsNode(); val l = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        text.config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action!!.invoke(l); assertFalse("$words is whole", l[0].isLineEllipsized(0))
        // and so is what it is about: the title and the sentence stand inside the box, above the bar
        listOf("Nothing found", "Not in $folder.").forEach { s -> val n = rule.onNodeWithText(s, useUnmergedTree = true); val u = n.getUnclippedBoundsInRoot(); val c = n.fetchSemanticsNode().boundsInRoot; assertEquals("$s shows in full", (u.bottom - u.top).value, c.height / rule.density.density, 1f) }
    }
    private val long = "Search everywhere"; private val short = "Everywhere"
    @Test fun searchWide() = search("wide", 833, 469, long)
    @Test fun searchWindow() = search("window", 833, 469, long, over = true)
    @Test @Config(qualifiers = T2) fun search43() = search("43", 622, 467, short)
    @Test @Config(qualifiers = T2, fontScale = 1.3f) fun search43Large() = search("43_large", 622, 467, short)
    @Test @Config(qualifiers = SQ2) fun searchSquare() = search("square", 480, 480, long)
    @Test @Config(qualifiers = SQ2, fontScale = 1.3f) fun searchSquareLarge() = search("square_large", 480, 480, short)
    @Test @Config(qualifiers = SQ2) fun searchSquareFound() = search("square_found", 480, 480, long, results = true)
    @Test @Config(qualifiers = SIDE2) fun searchLow() = search("low", 740, 360, long)
    @Test @Config(qualifiers = UP2) fun searchUpright() = search("upright", 411, 830, long)
    @Test @Config(qualifiers = UPS2, fontScale = 1.3f) fun searchSmallLarge() = search("small_large", 360, 640, long, folder = "A folder with a very long name that goes on and on and does not end where anyone would expect it")
    @Test @Config(qualifiers = UPS2) fun searchFinger() = search("finger", 360, 640, long, keys = false)
    @Test fun whereTheResultsStand() {
        assertFalse(fireSearchBelow(833.dp, 469.dp)); assertFalse(fireSearchBelow(622.dp, 467.dp)); assertFalse(fireSearchBelow(740.dp, 360.dp)); assertFalse("a square tablet", fireSearchBelow(800.dp, 800.dp))
        assertTrue(fireSearchBelow(480.dp, 480.dp)); assertTrue(fireSearchBelow(360.dp, 640.dp)); assertTrue("a tablet held upright", fireSearchBelow(800.dp, 1280.dp))
    }

    // ---- the large row with nothing in it

    @Test fun anEmptyRow() = board("row_empty") { pal ->
        Column(Modifier.fillMaxWidth()) {
            FireWideRow(Modifier.testTag("none")) { }
            FireWideRow(Modifier.testTag("most"), apart = FireWideApart.Middle, most = FireWideSpec.MOST) { }
            FireWideRow(Modifier.testTag("only"), end = { Box(Modifier.testTag("search")) { FireIconButton(FireIcons.search, "Search", pal, false, size = 56.dp, animate = false) } }) { }
        }
    }.also { assertEquals(0f, h("none"), 0.1f); assertEquals(0f, h("most"), 0.1f); assertEquals(56f, h("only"), 0.7f); assertEquals("at the right end", box("only").right.value, box("search").right.value, 0.7f) }

    // ---- a hint with two keys

    private fun taps(name: String, two: Boolean, hints: (MutableList<String>) -> List<FireHint>): List<String?> {
        val got = mutableListOf<String>()
        board("hints_$name") { pal -> Box(Modifier.align(Alignment.BottomCenter).testTag("bar")) { FireBottomBar(pal, hints(got)) } }
        val bar = box("bar"); val d = rule.density.density
        val rows = listOf(3f, 28f, 53f).map { y -> (0 until (bar.right - bar.left).value.toInt() step 8).map { x ->
            got.clear(); rule.onNodeWithTag("bar").performTouchInput { click(Offset(x * d, y * d)) }; rule.waitForIdle(); assertTrue("once at $x, $y: $got", got.size <= 1); got.firstOrNull() } }
        assertEquals("as high as the bar", rows[1], rows[0]); assertEquals(rows[1], rows[2])
        val hit = rows[1].dropWhile { it == null }.dropLastWhile { it == null }
        assertTrue("no gap: $hit", hit.none { it == null })
        return hit
    }
    @Test fun bothKeysOfAHint() {
        val hit = taps("two", true) { got -> listOf(FireHint("L1/R1", "Page", onFirst = { got += "L1" }, onClick = { got += "R1" }), FireHint("A", "Open") { got += "A" }, FireHint("B", "Back") { got += "B" }) }
        assertEquals(listOf("L1", "R1", "A", "B"), hit.filterNotNull().fold(listOf<String>()) { l, x -> if (l.lastOrNull() == x) l else l + x })
        assertTrue("L1 is a finger wide", hit.count { it == "L1" } * 8 >= 40)
    }
    @Test fun oneActionForBothKeys() {
        val hit = taps("one", false) { got -> listOf(FireHint("L1/R1", "Page") { got += "R1" }, FireHint("A", "Open") { got += "A" }) }
        assertEquals(setOf<String?>("R1", "A"), hit.toSet())
    }

    // ---- quiet buttons and the filled sign

    private val points = FireUpdateNotes(listOf("A new icon for sorting", "The search goes on everywhere", "Tiles with long names"))
    @Test fun windowUpdate() = board("window_update") { pal -> FireScrim(pal) { FireUpdateDialog(FireUpdate("Ember", "0.3.0-rc18", available = "0.3.0"), points, pal, updateFocused = false, laterFocused = false, animate = false) } }
    @Test fun windowUpdateFocus() = board("window_update_focus", light = true) { pal -> FireScrim(pal) { FireUpdateDialog(FireUpdate("Ember", "0.3.0-rc18", available = "0.3.0"), points, pal, laterFocused = true, animate = false) } }
    @Test fun windowChanges() = board("window_changes") { pal -> FireScrim(pal) { FireChangesDialog("Ember", "0.3.0", points, pal, closeFocused = false, animate = false) } }
    @Test fun play() = board("play") { pal ->
        Row(Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            FireButton("Play", pal, false, style = FireButtonStyle.Primary, icon = FireIcons.play, iconFilled = true, height = 48.dp, animate = false)
            FireButton("Continue", pal, true, style = FireButtonStyle.Primary, icon = FireIcons.play, iconFilled = true, height = 48.dp, animate = false)
        }
    }

    // ---- the card of Roost's lockscreen

    private fun card(name: String, light: Boolean = false) = board("card_$name", light) { pal ->
        Column(Modifier.align(Alignment.Center), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FireGameCard("Super Metroid", "Today, 21:12", null, false, pal, Modifier.testTag("last"), animate = false)
            FireGameCard("Super Metroid", "Today, 21:12", null, false, pal, Modifier.testTag("running"), animate = false, stillRunning = true)
        }
    }
    @Test fun cardDark() { card("dark"); rule.onNodeWithText("STILL RUNNING", useUnmergedTree = true).assertExists(); assertEquals("nothing moves", h("last"), h("running"), 0.1f); assertEquals("the time stands only on the first", 1, rule.onAllNodesWithText("Today, 21:12", useUnmergedTree = true).fetchSemanticsNodes().size) }
    @Test fun cardLight() = card("light", true)
    @Test fun cardStarting() { board("card_starting") { pal -> FireGameCard("Super Metroid", "Today", null, true, pal, Modifier.align(Alignment.Center), animate = false, stillRunning = true) }; rule.onNodeWithText("STARTING", useUnmergedTree = true).assertExists() }

    // ---- licences without drawn lines

    @Test fun licencesWithoutDrawnLines() {
        val raw = "====================\nMIT License\n-----------\n\nCopyright (c) 2026 Somebody\n\n--------------------\nPermission is granted, free of\ncharge - to any person -- who has a\ncopy.\n---\n| a | b |\n|-----|-----|\n- first\n- second\n====================\n"
        val out = fireLicenceText(raw)
        assertFalse(out, Regex("""(?m)^\s*(-{5,}|={5,})\s*$""").containsMatchIn(out))
        assertTrue(out, out.startsWith("MIT License\n\nCopyright (c) 2026 Somebody\n\nPermission is granted, free of charge - to any person -- who has a copy."))
        assertTrue("three dashes and a table stay: $out", "\n---\n" in out && "|-----|-----|" in out && "- first\n- second" in out)
        assertEquals("a finished text stays", out, fireLicenceText(out))
        assertEquals("no word changes", raw.split(Regex("""\s+""")).filter { it.any(Char::isLetterOrDigit) }, out.split(Regex("""\s+""")).filter { it.any(Char::isLetterOrDigit) })
        assertEquals("", fireLicenceText("")); assertEquals("", fireLicenceText("-----\n=====\n"))
    }
}
