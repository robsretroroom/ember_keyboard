package app.hearth.ember

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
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

private val AMBER41 = Color(0xFFFFB454)
private const val W1 = "w833dp-h469dp-land-hdpi"
private const val T1 = "w622dp-h467dp-land-hdpi"
private const val SQ1 = "w480dp-h480dp-land-hdpi"
private const val SIDE1 = "w830dp-h411dp-land-hdpi"
private const val UP1 = "w411dp-h830dp-port-hdpi"
private const val UPS1 = "w360dp-h640dp-port-hdpi"

/** Only on the test branch: the new parts of kit 41. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = W1, application = android.app.Application::class)
class Kit41Test {
    @get:Rule(order = 0)
    val register = object : org.junit.rules.TestWatcher() {
        override fun starting(description: org.junit.runner.Description) {
            val app = org.robolectric.RuntimeEnvironment.getApplication()
            org.robolectric.Shadows.shadowOf(app.packageManager).addActivityIfNotPresent(android.content.ComponentName(app, androidx.activity.ComponentActivity::class.java))
        }
    }
    @get:Rule(order = 1) val rule = createComposeRule()

    private fun board(name: String, pal: FirePal = firePal(FireMode.Dark, AMBER41), content: @Composable BoxScope.(FirePal) -> Unit) {
        rule.setContent { EmberFireType { CompositionLocalProvider(LocalFireBand provides false) { FireBackdrop(pal) { content(pal) } } } }
        rule.waitForIdle(); rule.onRoot().captureRoboImage("build/screens/k41_$name.png")
    }
    private fun box(tag: String) = rule.onNodeWithTag(tag).getUnclippedBoundsInRoot()
    private fun w(tag: String) = box(tag).let { (it.right - it.left).value }
    private fun h(tag: String) = box(tag).let { (it.bottom - it.top).value }

    // ---- the setup's frame, as the other apps use it

    private val four = listOf("Welcome", "Your folder", "Make it yours", "Ready")
    private fun setup(name: String, app: FireApp, step: Int, compact: Boolean, upright: Boolean, title: String, text: String, cards: List<Pair<String, String>> = emptyList(), buttons: List<String>, key: String? = null, focus: String? = null, light: Boolean = false) =
        board("setup_$name", firePal(if (light) FireMode.Light else FireMode.Dark, AMBER41)) { pal ->
            FireSetupFrame(app, pal, four, step, title, compact, upright, text = text, animate = false, content = {
                if (cards.isNotEmpty()) Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).testTag("cards"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    cards.forEachIndexed { i, (t, s) -> FireOptionCard(t, s, pal, t == focus, Modifier.fillMaxWidth().testTag("card$i"), false, task = FireSetupTask(i == 0, i == 0)) }
                }
            }) { buttons.forEachIndexed { i, b -> FireWideButton(b, pal, b == focus, Modifier.testTag(b), main = i == buttons.lastIndex, key = key.takeIf { b == "Back" }, animate = false) } }
        }
    private val last = listOf("Back", "Use as home app", "Start Hearth")
    private fun lastStep(name: String, compact: Boolean, upright: Boolean, key: String? = null, focus: String? = null, light: Boolean = false) =
        setup(name, FireApp.Hearth, 3, compact, upright, "Hearth is ready", "Your games are here. You find all of it again in the settings.", buttons = last, key = key, focus = focus, light = light)
    private fun oneRow() { assertEquals(w("Back"), w("Start Hearth"), 1f); assertEquals(w("Back"), w("Use as home app"), 1f); last.forEach { assertEquals(56f, h(it), 0.7f) }
        assertEquals(box("Back").top.value, box("Use as home app").top.value, 0.7f); assertEquals(8f, box("Use as home app").left.value - box("Back").right.value, 1f) }

    @Test fun lastWide() { lastStep("last_wide", false, false, "B", "Start Hearth"); oneRow() }
    @Test @Config(qualifiers = T1) fun last43() { lastStep("last_43", true, false, "B", "Start Hearth"); oneRow() }
    @Test @Config(qualifiers = SQ1) fun lastSquare() { lastStep("last_square", true, false, "B", "Back"); oneRow() }
    @Test @Config(qualifiers = SIDE1) fun lastSideways() { lastStep("last_sideways", false, false, light = true); oneRow() }
    @Test @Config(qualifiers = UP1) fun lastUpright() { lastStep("last_upright", true, true); assertTrue("its own row above", box("Use as home app").bottom < box("Back").top); assertEquals("16 from the edge", 16f, box("Back").left.value, 1f); assertEquals(814f, box("Back").bottom.value, 1f) }
    @Test @Config(qualifiers = UPS1, fontScale = 1.3f) fun lastUprightLarge() { lastStep("last_upright_large", true, true)
        assertTrue("its own row above", box("Use as home app").bottom < box("Back").top); assertEquals(box("Back").top.value, box("Start Hearth").top.value, 0.7f); assertEquals(328f, w("Use as home app"), 1f) }

    private val cards = listOf("Pick your folder" to "Games stay where they are", "Bring over your saves" to "From another version of the app", "Start without a folder" to "You can pick one later")
    private fun cardStep(name: String, compact: Boolean, upright: Boolean) = setup(name, FireApp.Cauldron, 1, compact, upright, "Where are your games?", "The app reads this folder and nothing else.", cards, listOf("Back", "Next"))
    @Test @Config(qualifiers = UP1) fun cardsUpright() { cardStep("cards_upright", true, true); assertTrue(box("card2").bottom < box("Back").top) }
    /** The logo gives way first; the step scrolls only when nothing else is left, and never lies on the buttons. */
    @Test @Config(qualifiers = UPS1) fun cardsUprightSmall() { cardStep("cards_upright_small", true, true); assertTrue(box("cards").bottom < box("Back").top) }
    @Test @Config(qualifiers = "w320dp-h480dp-port-hdpi", fontScale = 1.3f) fun cardsUprightLeast() { cardStep("cards_upright_least", true, true); assertTrue(box("cards").bottom < box("Back").top && box("Back").bottom.value <= 480f) }
    @Test @Config(qualifiers = UP1) fun firstUpright() = setup("first_upright", FireApp.Wildfire, 0, true, true, "Welcome to Wildfire", "A calm browser for your handheld.", buttons = listOf("Next"))

    /** Next stands at the same place alone and beside Back; a button is never wider than half the row, or than 320. */
    private fun place(name: String, compact: Boolean, buttons: List<String>) = setup(name, FireApp.Ember, 1, compact, false, "Turn it on", "One button, or two.", buttons = buttons)
    @Test fun nextAloneWide() { place("next_alone", false, listOf("Next")); assertEquals(793f, box("Next").right.value, 1f); assertEquals(248.5f, w("Next"), 1.5f) }
    @Test fun nextAndBackWide() { place("next_and_back", false, listOf("Back", "Next")); assertEquals(793f, box("Next").right.value, 1f); assertEquals(248.5f, w("Next"), 1.5f) }
    @Test @Config(qualifiers = "w1280dp-h720dp-land-mdpi") fun nextAndBackBig() { place("next_and_back_big", false, listOf("Back", "Next")); assertEquals(1240f, box("Next").right.value, 1f); assertEquals(320f, w("Next"), 1f); assertEquals(320f, w("Back"), 1f) }

    // ---- the actions at the bottom of a page

    private fun actions(name: String, labels: List<Pair<String, List<String>?>>, main: Boolean, search: Boolean = false) = board("actions_$name") { pal ->
        FireWideRow(Modifier.align(Alignment.BottomCenter).padding(start = FireWideSpec.EDGE, end = FireWideSpec.EDGE, top = FireWideSpec.TOP, bottom = FireWideSpec.EDGE), end = if (search) { { Box(Modifier.testTag("search")) { FireIconButton(FireIcons.search, "Search", pal, false, size = 56.dp) } } } else null) {
            labels.forEachIndexed { i, (l, icon) -> FireWideButton(l, pal, false, Modifier.testTag(l), main = main && i == labels.lastIndex, icon = icon, animate = false) } } }
    @Test @Config(qualifiers = UP1) fun actionsIcons() { actions("icons", listOf("Copy" to FireIcons.copy, "Move" to FireIcons.move, "Delete" to FireIcons.trash), false, search = true)
        assertEquals(56f, w("search"), 1f); assertEquals(395f, box("search").right.value, 1f); assertEquals(w("Copy"), w("Delete"), 1f) }
    @Test @Config(qualifiers = UP1) fun actionsTwo() { actions("two", listOf("Cancel" to null, "Bring over" to null), true); assertEquals(w("Cancel"), w("Bring over"), 1f) }
    @Test @Config(qualifiers = UPS1) fun actionsLong() { actions("long", listOf("Leave out" to null, "Choose a folder" to null, "Bring over 12 saved games" to null), true)
        assertTrue("the main one below", box("Bring over 12 saved games").top > box("Leave out").bottom); assertEquals(328f, w("Bring over 12 saved games"), 1f) }

    // ---- a hint's touch area

    @Test fun aHintIsAsHighAsTheBar() {
        val taps = mutableListOf<String>()
        board("bar") { pal -> Box(Modifier.align(Alignment.BottomCenter).testTag("bar")) { FireBottomBar(pal, fireInOrder(listOf("A" to "Select", "B" to "Back", "X" to "Search").map { (k, l) -> FireHint(k, l) { taps += l } })) } }
        val bar = box("bar"); val high = (bar.bottom - bar.top).value
        val density = rule.density.density
        // across the bar, near its upper edge, in the middle and near its lower edge: the same hint each time, and no gap between two hints
        val rows = listOf(3f, high / 2, high - 3f).map { y -> (0 until (bar.right - bar.left).value.toInt() step 6).map { x ->
            taps.clear(); rule.onNodeWithTag("bar").performTouchInput { click(Offset(x * density, y * density)) }; rule.waitForIdle(); assertTrue("once at $x, $y: $taps", taps.size <= 1); taps.firstOrNull() } }
        assertEquals(rows[1], rows[0]); assertEquals(rows[1], rows[2])
        val hit = rows[1].dropWhile { it == null }.dropLastWhile { it == null }
        assertTrue("no gap: $hit", hit.none { it == null }); assertEquals(setOf("Select", "Back", "Search"), hit.toSet())
    }

    // ---- licences

    @Test fun licencesFillAnyWidth() {
        val raw = "MIT License\n\nCopyright (c) 2026 Somebody\n\nPermission is hereby granted, free of\ncharge, to any person who has a\ncopy.\n\n  1. First thing\n     goes on.\n  2. Second thing."
        val out = fireLicenceText(raw)
        assertTrue(out, out.contains("granted, free of charge, to any person who has a copy.")); assertTrue(out, out.contains("\nCopyright (c) 2026 Somebody\n"))
        assertTrue(out, out.contains("First thing goes on.\n")); assertEquals("a joined text stays", out, fireLicenceText(out))
        assertEquals(raw.filterNot { it.isWhitespace() }, out.filterNot { it.isWhitespace() })
    }
}
