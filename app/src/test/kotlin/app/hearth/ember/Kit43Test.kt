package app.hearth.ember

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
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

private const val W3 = "w833dp-h469dp-land-hdpi"
private const val T3 = "w622dp-h467dp-land-hdpi"
private const val SQ3 = "w480dp-h480dp-land-hdpi"
private const val SIDE3 = "w740dp-h360dp-land-hdpi"
private const val UPS3 = "w360dp-h640dp-port-hdpi"

/** Only on the test branch: the new parts of kit 43. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = W3, application = android.app.Application::class)
class Kit43Test {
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
        rule.waitForIdle(); shot(name)
    }
    private fun shot(name: String) = rule.onRoot().captureRoboImage("build/screens/k43_$name.png")
    private fun box(tag: String) = rule.onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot()
    private fun h(tag: String) = box(tag).let { (it.bottom - it.top).value }
    private fun w(tag: String) = box(tag).let { (it.right - it.left).value }
    /** Drawn in full: nothing of it lies outside what clips it. */
    private fun whole(tag: String) = rule.onNodeWithTag(tag, useUnmergedTree = true).let { n -> val u = n.getUnclippedBoundsInRoot(); assertEquals("$tag shows in full", (u.bottom - u.top).value, n.fetchSemanticsNode().boundsInRoot.height / rule.density.density, 1f) }
    private fun wholeText(s: String) { val l = mutableListOf<androidx.compose.ui.text.TextLayoutResult>(); rule.onNodeWithText(s, useUnmergedTree = true).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(l); assertFalse("$s is whole", (0 until l[0].lineCount).any { l[0].isLineEllipsized(it) }) }

    // ---- nothing goes through a tour

    @Test fun tourTakesTaps() {
        var behind = 0; var next = 0; var at by mutableStateOf<Rect?>(null); lateinit var list: androidx.compose.foundation.ScrollState
        board("tour") { pal ->
            list = rememberScrollState()
            Column(Modifier.fillMaxSize().testTag("page").verticalScroll(list).padding(24.dp)) { repeat(16) { i -> FireRow("Row $i", pal, false, Modifier.testTag("row$i").then(if (i == 1) Modifier.onGloballyPositioned { at = it.boundsInRoot() } else Modifier).clickable { behind++ }, animate = false) } }
            FireTourVeil(pal, at, FireSpec.ROW_RADIUS, hole = FireTourSpec.HOLE_ROW)
            FireTourCard("The second row", "It is lit, and only the button works.", 0, 3, pal, Modifier.align(Alignment.BottomEnd).padding(24.dp)) { Spacer(Modifier.weight(1f)); FireButton("Next", pal, true, Modifier.testTag("next"), style = FireButtonStyle.Accent, animate = false, onTap = { next++ }) }
        }
        rule.onNodeWithTag("page").performTouchInput { click(Offset(60f, 60f)) }            // the dark part
        rule.onNodeWithTag("page").performTouchInput { click(at!!.center) }                 // the lit row
        rule.onNodeWithTag("page").performTouchInput { swipeUp(startY = 500f, endY = 100f) }
        rule.waitForIdle()
        assertEquals("nothing behind the tour is pressed", 0, behind); assertEquals("nothing behind it scrolls", 0, list.value)
        rule.onNodeWithTag("next").performTouchInput { click() }; assertEquals("the card works", 1, next)
    }

    // ---- the window for a value

    private var slid = mutableListOf<Int>(); private var let = 0
    private fun slider(name: String, title: String = "Sound volume", value: Int = 60, on: Int = 0, light: Boolean = false, word: String? = null) = board("slider_$name", light) { pal ->
        var v by remember { mutableIntStateOf(value) }
        FireScrim(pal) { FireSliderDialog(title, v, 0, 100, 5, word ?: fireSliderWord(v, "%"), pal, Modifier.testTag("window"), on == 0, on == 1, on == 2, Modifier.testTag("bar"), animate = false, onSlide = { v = it; slid += it }, onLetGo = { let++ }) }
        FireBottomBar(pal, fireSliderHints(on == 0), Modifier.align(Alignment.BottomCenter))
    }
    @Test fun sliderWide() { slider("wide"); assertEquals(56f, h("bar"), 0.7f) }
    @Test fun sliderLight() = slider("light", on = 2, light = true)
    @Test fun sliderOff() = slider("off", value = 0, on = 1)
    @Test @Config(qualifiers = SQ3) fun sliderSquare() = slider("square", value = 100)
    @Test @Config(qualifiers = UPS3, fontScale = 1.3f) fun sliderPhone() { slider("phone", title = "A name for a value that is much too long for one line of a phone", word = "12 seconds"); whole("bar") }
    @Test fun sliderFinger() {
        slider("finger", on = 2)
        rule.onNodeWithTag("bar").performTouchInput { click(Offset(24.dp.toPx(), centerY)) }; assertEquals(0, slid.last()); assertEquals("heard once", 1, let)
        rule.onNodeWithTag("bar").performTouchInput { down(Offset(width * 0.3f, centerY)); moveTo(Offset(width * 0.5f, centerY)); moveTo(Offset(width * 0.99f, centerY)); up() }
        assertEquals(100, slid.last()); assertTrue("it follows the finger", slid.size > 2); assertTrue(slid.all { it % 5 == 0 }); assertEquals(2, let)
        rule.waitForIdle(); shot("slider_finger")
    }
    @Test fun sliderSteps() {
        assertEquals(60, fireSliderStep(0.61f, 0, 100, 5)); assertEquals(100, fireSliderStep(3f, 0, 100, 5)); assertEquals(0, fireSliderStep(-1f, 0, 100, 5)); assertEquals(30, fireSliderStep(1f, 0, 30, 1)); assertEquals(20, fireSliderStep(0f, 20, 90, 7)); assertEquals("the end counts too", 90, fireSliderStep(1f, 20, 90, 8))
        assertEquals("Off", fireSliderWord(0, "%")); assertEquals("5%", fireSliderWord(5, "%")); assertEquals("12", fireSliderWord(12))
    }

    // ---- the search on a low screen

    private fun search(name: String, wide: Int, high: Int, low: Boolean, shift: Boolean = false, count: Int = 5, empty: Boolean = false) {
        val a = wide.dp; val b = high.dp; assertEquals(low, fireSearchLow(a, b))
        val rows = fireSearchRows(a, b, shift); assertEquals(if (low) 4 else 5, rows.size)
        board("search_$name") { pal ->
            FireSearchScreen(
                FireApp.Hearth, "er", "Search", "$count found", pal, upright = fireSearchBelow(a, b), low = low, animate = false, side = if (high > wide || wide < 600) 16.dp else 28.dp,
                keyGrid = { FireKeyGrid(rows, pal, 1 to 2, Modifier.testTag("keys"), key = fireSearchKey(a), gap = FireKeys.GAP_SMALL, keyHeight = fireSearchKeyHeight(a, b), shift = shift, animate = false) },
                empty = if (empty) FireSearchEmpty("Nothing found", "Not in Downloads.", FireSearchButton("Search everywhere", "Everywhere", true, Modifier.testTag("button"))) else null,
            ) { val s = rememberScrollState(); Column(Modifier.fireListFade(s).verticalScroll(s), verticalArrangement = Arrangement.spacedBy(2.dp)) { repeat(count) { i -> FireRow("Chrono Trigger $i", pal, false, Modifier.testTag("r$i"), sub = "Super Nintendo", animate = false) } } }
        }
    }
    @Test @Config(qualifiers = SQ3) fun searchSquare() { search("square", 480, 480, true); listOf("r0", "r1", "r2").forEach { whole(it) } }
    @Test @Config(qualifiers = SQ3) fun searchSquareShift() = search("square_shift", 480, 480, true, shift = true, count = 1)
    @Test @Config(qualifiers = SQ3) fun searchSquareEmpty() { search("square_empty", 480, 480, true, empty = true); whole("button") }
    @Test @Config(qualifiers = SQ3, fontScale = 1.3f) fun searchSquareLarge() { search("square_large", 480, 480, true); whole("r0"); whole("r1") }
    @Test @Config(qualifiers = "w551dp-h480dp-land-hdpi") fun searchClassic() { search("classic", 551, 480, true); listOf("r0", "r1", "r2").forEach { whole(it) } }
    @Test @Config(qualifiers = UPS3) fun searchPhone() { search("phone", 360, 640, false); listOf("r0", "r1").forEach { whole(it) } }
    @Test @Config(qualifiers = T3) fun search43() = search("43", 622, 467, false)
    @Test fun searchKeys() {
        assertEquals("every row starts and ends the same way", FireKeys.PLAIN_LOW.map { it.length }, FireKeys.SHIFTED_LOW.map { it.length })
        assertEquals(FireKeys.KEY, fireSearchKeyHeight(833.dp, 469.dp)); assertTrue(fireSearchKeyHeight(480.dp, 480.dp) >= 24.dp); assertEquals(24.dp, fireSearchKeyHeight(400.dp, 420.dp))
    }

    // ---- a menu that goes on

    private fun menu(name: String, count: Int, cut: Boolean, popup: Boolean = false) {
        val names = listOf("Settings", "View", "Sort by", "Look for new games", "Platform settings", "Add platform", "Switch apps", "Free up space", "Trash", "New folder")
        board("menu_$name") { pal ->
            val rows = @Composable { s: ColumnScope -> with(s) { FireMenuRows(count) { i -> FireRow(names[i], pal, i == 0, Modifier.testTag("m$i"), animate = false) } } }
            if (popup) FirePopupMenu(pal, Modifier.align(Alignment.CenterEnd).padding(12.dp)) { rows(this) }
            else Box(Modifier.fillMaxSize().padding(top = FireSpec.HEADER, bottom = FireSpec.BAR), contentAlignment = Alignment.BottomEnd) { FireMenuPanel("Menu", pal) { rows(this) } }
        }
        val shares = (0 until count).map { rule.onNodeWithTag("m$it", useUnmergedTree = true) }.map { n -> n.fetchSemanticsNode().let { it.boundsInRoot.height / it.size.height } }.filter { it > 0f }
        val part = shares.filter { it < 0.98f }
        if (cut) assertTrue("one row is cut below its words: $shares", part.size == 1 && part[0] in 0.6f..0.8f) else assertTrue("$shares", part.isEmpty() && shares.size == count)
    }
    @Test fun menuLong() = menu("long", 10, true)
    @Test fun menuShort() = menu("short", 4, false)
    @Test fun menuNone() = menu("none", 0, false)
    @Test @Config(qualifiers = SIDE3) fun menuSide() = menu("side", 10, true)
    @Test @Config(qualifiers = SQ3) fun menuPopup() = menu("popup", 10, true, popup = true)

    // ---- Hearth's rows in the setup

    private fun hearth(name: String, light: Boolean = false, upright: Boolean = false, compact: Boolean = upright) = board("setup_$name", light) { pal ->
        FireSetupFrame(FireApp.Woodpile, pal, listOf("Welcome", "Files", "Look", "Done"), 0, "Welcome to Woodpile", compact = compact, upright = upright, text = "Your files, by the fire.", animate = false, content = {
            FireSetupRows(pal, Modifier.weight(1f, fill = false).testTag("rows"), scroll = rememberScrollState()) {
                FireSettingRow(FireHearthWords.MATCH, pal, true, sub = FireHearthWords.matchSub(), animate = false) { FireSwitch(true, pal, onFocusFill = true) }
                FireSettingRow(FireHearthWords.LAYOUT, pal, false, sub = FireHearthWords.LAYOUT_SUB, animate = false) { FireSwitch(false, pal) }
                FireSettingRow("Connect Hearth's folder", pal, false, Modifier.testTag("connect"), sub = "Its folder for backups and saves", mark = FireApp.Hearth, animate = false) { FireSettingValue("", pal, false) }
                FireSettingRow(FireHearthWords.CONFIRM, pal, false, sub = FireHearthWords.CONFIRM_SUB, animate = false)
            }
        }) { FireWideButton("Next", pal, false, Modifier.testTag("next"), main = true, animate = false) }
    }
    private fun clear() { val rows = rule.onNodeWithTag("rows", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot; val next = rule.onNodeWithTag("next", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot; assertTrue("$rows ends above $next", rows.bottom <= next.top) }
    @Test fun setupWide() { hearth("wide"); clear() }
    @Test fun setupLight() { hearth("light", light = true); clear() }
    @Test @Config(qualifiers = T3) fun setup43() { hearth("43", compact = true); clear() }
    @Test @Config(qualifiers = SQ3, fontScale = 1.3f) fun setupSquareLarge() { hearth("square_large", compact = true); clear() }
    @Test @Config(qualifiers = SIDE3) fun setupSide() { hearth("side"); clear() }
    @Test @Config(qualifiers = UPS3) fun setupPhone() { hearth("phone", upright = true); clear() }

    @Test fun setupBoxEnds() {
        assertEquals("all fit", 200, fireSetupRowsHeight(listOf(54, 54, 54), 2, 200)); assertEquals("just", 166, fireSetupRowsHeight(listOf(54, 54, 54), 2, 166))
        assertEquals("between two rows: into the second", 94, fireSetupRowsHeight(listOf(54, 54, 54), 2, 111)); assertEquals("words in view: as it is", 140, fireSetupRowsHeight(listOf(54, 54, 54), 2, 140))
    }

    // ---- small parts

    private val long = "Backup failed. The Hearth folder can't be written"
    private fun messages(name: String) = board("messages_$name") { pal ->
        Column(Modifier.align(Alignment.Center).padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
            FireMessage("Backup saved", pal, Modifier.testTag("short")); FireMessage(long, pal, Modifier.testTag("long"), ok = false); FireMessage(fireStillDownloading(0.52f), pal, ok = null)
            FireMessage("A message that is so long that not even two lines of a very narrow phone are enough for all of it, which no app should ever write", pal, ok = null)
        }
    }
    @Test fun messagesWide() { messages("wide"); assertEquals(44f, h("short"), 0.7f); assertEquals(44f, h("long"), 0.7f); wholeText(long) }
    @Test @Config(qualifiers = UPS3) fun messagesPhone() { messages("phone"); assertEquals(44f, h("short"), 0.7f); wholeText(long) }
    @Test fun words() { assertEquals("Still downloading, 52%", fireStillDownloading(0.52f)); assertEquals("Still downloading", fireStillDownloading(null)) }

    private fun tiles(name: String, wide: Int) = board("tiles_$name") { pal ->
        Column(Modifier.width(wide.dp).align(Alignment.Center), Arrangement.spacedBy(10.dp)) {
            listOf("Reload" to FireIcons.back, "Forward" to FireIcons.back, "Bookmark" to FireIcons.star, "Back" to FireIcons.back).chunked(2).forEach { r -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { r.forEach { (l, i) -> FireToggleTile(i, l, if (l == "Bookmark") "Not saved" else null, false, pal, l == "Reload", Modifier.weight(1f).testTag(l), animate = false) } } }
        }
    }
    @Test fun tilesWide() { tiles("wide", 350); listOf("Reload", "Forward", "Bookmark", "Back").forEach { assertEquals(it, 74f, h(it), 0.7f) } }

    @Test fun about() { board("about") { pal -> FireAboutPanel("Sound volume", "How loud the interface sounds are, on top of Android's media volume.", pal, Modifier.align(Alignment.TopEnd).padding(20.dp).testTag("panel")) }; assertEquals(244f, w("panel"), 0.7f) }

    @Test @Config(qualifiers = UPS3) fun field() {
        var t by mutableStateOf("")
        board("field_empty") { pal -> Column(Modifier.align(Alignment.Center).padding(16.dp), Arrangement.spacedBy(16.dp)) { FireTypeField(t, "Search your games by any part of their name", pal, { t = it }, Modifier.fillMaxWidth().testTag("one")); FireTypeField("", "Several lines, for a list of settings that is longer than one line of the phone", pal, {}, Modifier.fillMaxWidth(), lines = true) } }
        assertEquals(42f, h("one"), 0.7f); rule.onNodeWithTag("one").performTextInput("zelda"); assertEquals("zelda", t); rule.waitForIdle(); shot("field_typed")
    }

    /** A finger anywhere in the bar's height holds the hint, not only on its key. */
    @Test fun heldHint() {
        val seen = mutableListOf<String>()
        board("held") { pal ->
            val hints = listOf(FireHint("A", "Hold to unlock", onHold = { seen += "down" }, onLet = { seen += "up" }), FireHint("B", "Back") { seen += "back" })
            FireBottomBar(pal, hints, Modifier.align(Alignment.BottomCenter).testTag("bar"), item = { h -> if (h.onHold != null) FireHoldHint(h, { 0.6f }, pal, Modifier.testTag("hint")) else FireHintItem(h, pal) })
        }
        val bar = box("bar"); val hint = box("hint")
        rule.onRoot().performTouchInput { val p = Offset(((hint.left + hint.right) / 2).toPx(), (bar.bottom - 3.dp).toPx()); down(p); advanceEventTime(50); up() }
        assertEquals(listOf("down", "up"), seen)
        rule.onNodeWithTag("hint").performTouchInput { down(center); up() }; assertEquals("once, not twice", listOf("down", "up", "down", "up"), seen)
    }

    @Test fun logoSizes() {
        val wide = fireLogoSize(6f, 520.dp); val tall = fireLogoSize(0.7f, 520.dp)
        assertTrue("$wide $tall", wide.width <= 520.dp && wide.height >= 36.dp && tall.height <= 150.dp); assertEquals("its shape stays", 6f, wide.width / wide.height, 0.01f)
        val narrow = fireLogoSize(8f, 200.dp); assertEquals(200f, narrow.width.value, 0.1f); assertEquals(25f, narrow.height.value, 0.1f)
    }

    @Test fun startingWord() = board("starting") { pal -> FireStarting(FireApp.Skewer, "Super Mario 3D World", pal, progress = 0.4f, animate = false, word = "Preparing the graphics") }

    private val licence = FireLicence("AndroidX and Compose, with a name that is much too long for one line", "Apache License 2.0", "The Android Open Source Project", "Some text. ".repeat(80))
    @Test @Config(qualifiers = T3) fun licencePage() = board("licence_43") { pal -> FireLicencePage(licence, pal, animate = false, onBack = {}) }
    @Test @Config(qualifiers = UPS3) fun licencePhone() = board("licence_phone") { pal -> FireLicencePage(licence, pal, animate = false, onBack = {}) }
}
