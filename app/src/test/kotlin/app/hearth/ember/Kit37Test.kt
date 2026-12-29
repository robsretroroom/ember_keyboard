package app.hearth.ember

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.font.FontWeight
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

private const val WIDE = "w833dp-h469dp-land-hdpi"
private const val FOUR3 = "w622dp-h467dp-land-hdpi"
private const val PHONE = "w411dp-h830dp-port-hdpi"

/** Only on the test branch: the new parts of kit 37, and the finished pictures of the apps with them. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = WIDE, application = android.app.Application::class)
class Kit37Test {
    @get:Rule(order = 0)
    val register = object : org.junit.rules.TestWatcher() {
        override fun starting(description: org.junit.runner.Description) {
            val app = org.robolectric.RuntimeEnvironment.getApplication()
            org.robolectric.Shadows.shadowOf(app.packageManager).addActivityIfNotPresent(android.content.ComponentName(app, androidx.activity.ComponentActivity::class.java))
        }
    }

    @get:Rule(order = 1)
    val rule = createComposeRule()

    private fun board(name: String, pal: FirePal = firePal(FireMode.Dark), content: @Composable BoxScope.(FirePal) -> Unit) {
        rule.setContent { EmberFireType { CompositionLocalProvider(LocalFireBand provides false) { FireBackdrop(pal) { content(pal) } } } }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/screens/k37_$name.png")
    }
    private fun box(tag: String) = rule.onNodeWithTag(tag).getUnclippedBoundsInRoot()

    @Composable
    private fun Shot(name: String, scale: ContentScale = ContentScale.FillBounds) {
        val b = remember(name) { android.graphics.BitmapFactory.decodeStream(javaClass.classLoader!!.getResourceAsStream("k37/$name.png")).asImageBitmap() }
        Image(b, null, Modifier.fillMaxSize(), contentScale = scale, alignment = Alignment.TopCenter)
    }

    private fun hints(vararg h: Pair<String, String>) = fireInOrder(h.map { FireHint(it.first, it.second) })
    private val library = hints("L2/R2" to "Letter", "A" to "Play", "X" to "Options", "Y" to "Favorite", "Start" to "Menu")
    private val hearth = hints("A" to "Play", "X" to "Options", "Y" to "Favorite", "B" to "Systems", "Start" to "Menu")
    private val skewer = hints("L2/R2" to "Letter", "A" to "Open", "X" to "Options", "Y" to "Favorite", "Start" to "Menu")
    private val web = hints("A" to "Click", "B" to "Back", "X" to "Address", "Y" to "Bookmarks", "Select" to "Menu", "Start" to "Tabs")
    private val files = hints("A" to "Open", "X" to "Options", "Y" to "Search", "Start" to "Menu")

    private fun bar(name: String, shot: String, list: List<FireHint>, side: Int = 28, own: (@Composable (FirePal) -> Unit)? = null) = board(name) { pal ->
        Shot(shot)
        FireBottomBar(pal, list, Modifier.align(Alignment.BottomCenter), side = side.dp, item = { FireHintItem(it, pal, Modifier.testTag("hint-" + it.key)) }) { Box(Modifier.testTag("own")) { own?.invoke(pal) } }
    }

    @Test fun hearthWide() { bar("hearth_wide", "hearth_wide", hearth) { FireBarButton("Apps", FireIcons.appsStack, it, false) }
        assertEquals("the edge", 805f, box("hint-Start").right.value, 1f); assertEquals("the gap", 20f, box("hint-X").left.value - box("hint-A").right.value, 1f); assertEquals(28f, box("own").left.value, 0.6f)
        rule.onNodeWithContentDescription("Apps").assertExists() }
    @Test fun cauldronWide() = bar("cauldron_wide", "cauldron_wide", library) { FireBarButton("Random", FireIcons.random, it, false) }
    @Test fun skewerWide() = bar("skewer_wide", "skewer_wide", skewer) { FireBarButton("Builds", FireIcons.layers, it, false) }
    @Test fun skewerBuild() { bar("skewer_build", "skewer_wide", skewer) { FireBarButton("Builds", FireIcons.layers, it, false, work = FireWork.Working, progress = 0.62f, animate = false, onTap = { }) }
        rule.onNodeWithContentDescription("Builds, 62%").assertHasClickAction() }
    @Test fun wildfireWide() = bar("wildfire_wide", "wildfire_wide", web) { FireBarButton("Downloads", FireIcons.download, it, false, short = true) }
    @Test fun wildfireDownload() { bar("wildfire_download", "wildfire_wide", web) { FireBarButton("Downloads", FireIcons.download, it, false, short = true, work = FireWork.Working, progress = 0.4f, animate = false) }
        assertTrue("all six stay", box("hint-Select").left.value > box("hint-B").right.value) }
    @Test fun woodpileWide() = bar("woodpile_wide", "woodpile_wide", files) { FireBarButton("Trash", FireIcons.trash, it, false) }
    @Test fun woodpileFolder() = bar("woodpile_folder", "woodpile_folder", hints("L2/R2" to "Day", "A" to "Open", "X" to "Options", "Y" to "Mark", "Start" to "Menu", "B" to "Back")) { FireIconButton(FireIcons.grid, "View", it, false) }

    @Test fun settings() {
        var which by mutableStateOf("hearth")
        rule.setContent { EmberFireType { val pal = firePal(FireMode.Dark); CompositionLocalProvider(LocalFireBand provides false) { FireBackdrop(pal) {
            key(which) { Shot("${which}_set") }
            FireBottomBar(pal, hints("A" to if (which == "hearth" ) "Open" else "Select", "B" to "Back", "L1/R1" to "Page"), Modifier.align(Alignment.BottomCenter))
        } } } }
        listOf("hearth", "cauldron", "skewer", "wildfire", "woodpile").forEach { which = it; rule.waitForIdle(); rule.onRoot().captureRoboImage("build/screens/k37_${it}_set.png") }
    }

    // ---- 4:3 ----

    private val art = listOf(0xFF4B2A6B, 0xFF24503E, 0xFF8A4326, 0xFF2B4B78, 0xFF6B2744, 0xFF55521F, 0xFF1F5558, 0xFF7A3B2A).map { Color(it) }
    @Composable private fun Art(i: Int, m: Modifier) = Box(m.background(Brush.verticalGradient(listOf(art[i % art.size], Color(0xFF1B100B)))))

    @Composable
    private fun Library(app: FireApp, pal: FirePal, tabs: List<String>, on: Int, back: Boolean, right: @Composable () -> Unit = {}, own: @Composable () -> Unit, list: List<FireHint>) = Column(Modifier.fillMaxSize()) {
        FireHeader(side = 16.dp, right = { right(); FireIconButton(FireIcons.search, "Search", pal, false); FireStatus("16:48", 82, pal) }) {
            if (back) FireIconButton(FireIcons.back, "Back", pal, false) else FireMark(app, pal, 30.dp, label = null)
            FireTabs(tabs.map { FireTab(it, it) }, on, pal, focused = false, animate = false)
        }
        Column(Modifier.weight(1f).clipFade().padding(horizontal = 16.dp, vertical = 12.dp), Arrangement.spacedBy(24.dp)) {
            repeat(2) { r -> Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) { repeat(4) { c -> val n = r * 4 + c; FireCover(names[n], pal, n == 0, Modifier.weight(1f).aspectRatio(0.72f), animate = false, showTitle = n == 0) { Art(n, Modifier.fillMaxSize()) } } } }
        }
        FireBottomBar(pal, list, side = 16.dp, item = { FireHintItem(it, pal, Modifier.testTag("hint-" + it.key)) }) { Box(Modifier.testTag("own")) { own() } }
    }
    private fun Modifier.clipFade() = this.fireBarFade()
    private val names = listOf("EarthBound", "F-Zero", "Chrono Trigger", "Super Metroid", "Kirby Super Star", "Mega Man X", "Metal Slug", "Tetris")
    private fun gone(key: String) = rule.onNodeWithTag("hint-$key").let { n -> runCatching { n.fetchSemanticsNode().boundsInRoot.width == 0f || !n.fetchSemanticsNode().layoutInfo.isPlaced }.getOrDefault(true) }

    @Test @Config(qualifiers = FOUR3) fun hearth43() { board("hearth_43") { Library(FireApp.Hearth, it, listOf("Recent", "SNES", "PSX"), 1, true, own = { FireBarButton("Apps", FireIcons.appsStack, it, false) }, list = hearth) }
        assertTrue("Start stays", !gone("Start")); assertTrue("inside", box("hint-Start").right.value <= 607f); assertTrue(box("hint-A").left.value >= box("own").right.value + 19) }
    @Test @Config(qualifiers = FOUR3) fun cauldron43() { board("cauldron_43") { Library(FireApp.Cauldron, it, listOf("Recent", "SNES", "GBA"), 1, false, own = { FireBarButton("Random", FireIcons.random, it, false) }, list = library) }
        assertTrue("the letters give way", gone("L2/R2")); assertTrue(!gone("Y")) }
    @Test @Config(qualifiers = FOUR3) fun skewer43() = board("skewer_43") { Library(FireApp.Skewer, it, listOf("All", "Recent", "Ready"), 0, false, own = { FireBarButton("Builds", FireIcons.layers, it, false) }, list = skewer) }
    @Test @Config(qualifiers = FOUR3) fun skewer43Build() { board("skewer_43_build") { Library(FireApp.Skewer, it, listOf("All", "Recent", "Ready"), 0, false, own = { FireBarButton("Builds", FireIcons.layers, it, false, work = FireWork.Working, progress = 0.62f, animate = false) }, list = skewer) }
        assertTrue(!gone("Y")); assertTrue(box("hint-A").left.value >= box("own").right.value + 19) }
    @Test @Config(qualifiers = FOUR3) fun wildfire43() = bar("wildfire_43", "wildfire_43", web, side = 16)
    @Test @Config(qualifiers = FOUR3) fun woodpile43() = board("woodpile_43") { pal -> Column(Modifier.fillMaxSize()) {
        FireHeader(side = 16.dp, right = { FireIconButton(FireIcons.search, "Search", pal, false); FireStatus("16:48", 82, pal) }) { FireBrand(FireApp.Woodpile, "Woodpile", pal) }
        Row(Modifier.weight(1f).padding(horizontal = 16.dp, vertical = 12.dp), Arrangement.spacedBy(24.dp)) {
            FireContinueTile("LAST OPENED · SD CARD", "Downloads", "23 files · 3 new today", pal, true, Modifier.weight(1.1f).fillMaxHeight(), titleSize = 28f, animate = false)
            Column(Modifier.weight(1f), Arrangement.spacedBy(24.dp)) { FireTile("This device", "41 GB free of 128", pal, false, Modifier.fillMaxWidth().weight(1f), animate = false); FireTile("SD card", "212 GB free of 512", pal, false, Modifier.fillMaxWidth().weight(1f), animate = false) }
        }
        FireBottomBar(pal, files, side = 16.dp) { FireBarButton("Trash", FireIcons.trash, pal, false) }
    } }

    /** The word goes before a hint that always stays, and last the percent. */
    @Test @Config(qualifiers = "w300dp-h300dp-hdpi") fun tight() { board("tight") { pal -> Column(Modifier.align(Alignment.Center), Arrangement.spacedBy(8.dp)) {
        FireBottomBar(pal, skewer, Modifier.testTag("bar"), side = 16.dp, item = { FireHintItem(it, pal, Modifier.testTag("hint-" + it.key)) }) { FireBarButton("Builds", FireIcons.layers, pal, false, Modifier.testTag("one")) }
        FireBottomBar(pal, hints("A" to "Open", "Start" to "Menu"), side = 16.dp) { FireBarButton("Builds", FireIcons.layers, pal, false, Modifier.testTag("two"), work = FireWork.Working, progress = 0.62f, animate = false) }
    } }
        assertEquals("only the icon", 42f, (box("one").right - box("one").left).value, 0.6f); assertTrue(box("hint-A").left.value >= box("one").right.value + 11) }

    // ---- phones ----

    private fun phone(name: String, shot: String, first: FireTouchItem) = board(name) { pal ->
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth().fireBarFade()) { Shot(shot, ContentScale.FillWidth) }
            FireTouchBar(listOf(first, FireTouchItem("Search", FireIcons.search), FireTouchItem("Menu", FireIcons.more)), pal, animate = false, itemModifier = { Modifier.testTag("t$it") })
        }
    }.also { assertEquals(56f, (box("t0").bottom - box("t0").top).value, 0.6f); assertEquals((box("t0").right - box("t0").left).value, (box("t2").right - box("t2").left).value, 1f) }
    @Test @Config(qualifiers = PHONE) fun hearthPhone() = board("hearth_phone") { pal -> Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth()) { Shot("hearth_phone", ContentScale.FillWidth) }
        FireTouchBar(listOf(FireTouchItem("Apps", FireIcons.appsStack), FireTouchItem("Search", FireIcons.search), FireTouchItem("Menu", FireIcons.more)), pal, animate = false) } }
    @Test @Config(qualifiers = PHONE) fun cauldronPhone() { phone("cauldron_phone", "cauldron_phone", FireTouchItem("Random", FireIcons.random)) }
    @Test @Config(qualifiers = PHONE) fun skewerPhone() { phone("skewer_phone", "skewer_phone", FireTouchItem("Builds", FireIcons.layers)) }
    @Test @Config(qualifiers = PHONE) fun skewerPhoneBuild() { phone("skewer_phone_build", "skewer_phone", FireTouchItem("Builds", FireIcons.layers, FireWork.Working, 0.62f)) }

    // ---- the search ----

    private val games = listOf("Super Metroid" to "Super Nintendo", "Metal Slug" to "Neo Geo", "Mega Man X" to "Super Nintendo", "Metroid Fusion" to "Game Boy Advance")
    private val docs = listOf("Summer menu.pdf" to "SD card › Download · 1.2 MB", "Metroid notes.txt" to "This device › Documents · 4 KB", "memo.m4a" to "SD card › Music · 2.1 MB")

    @Composable
    private fun Search(app: FireApp, pal: FirePal, state: Int, upright: Boolean = false, side: Int = 28) {
        val file = app == FireApp.Woodpile
        val list = fireSearchOrder(if (file) docs else games.map { if (app == FireApp.Skewer) it.first to "Ready · Played 2 h ago" else it }, "me") { it.first }
        val open = if (app == FireApp.Skewer || file) "Open" else "Play"
        val key = when (state) { 1 -> 1 to 0; 2 -> 1 to 2; else -> null }
        val width = if (upright) 411.dp else if (side == 16) 622.dp else 833.dp
        FireSearchScreen(app, if (state == 1) "" else "me", if (file) "Search everywhere" else "Type a title", if (file) "${list.size} found" else "${list.size} games", pal, upright = upright, side = side.dp, animate = false,
            headerRight = { if (!upright) FireStatus("16:48", 82, pal) },
            keyGrid = { FireKeyGrid(FireKeys.PLAIN, pal, key, key = fireSearchKey(width), gap = if (width < 800.dp) FireKeys.GAP_SMALL else FireKeys.GAP, animate = false) },
            hints = fireSearchHints(state != 1, state != 1, state == 3, open), typing = key != null,
            empty = if (state == 1) FireSearchEmpty(if (file) "Search your files" else "Search your games", if (upright) "Pick letters above. Results show up here." else "Pick letters on the left. Results show up here.") else null,
        ) {
            list.forEachIndexed { i, (n, s) -> FireRow(n, pal, state == 3 && i == 1, sub = s, icon = if (file) FireIcons.document else null, animate = false, leading = if (file) null else ({ Art(i * 3 + 1, Modifier.size(34.dp, 44.dp).clip(RoundedCornerShape(8.dp))) })) }
        }
    }
    @Test fun search() {
        var app by mutableStateOf(FireApp.Hearth); var state by mutableStateOf(1)
        rule.setContent { EmberFireType { val pal = firePal(FireMode.Dark); CompositionLocalProvider(LocalFireBand provides false) { FireBackdrop(pal) { Search(app, pal, state) } } } }
        listOf(FireApp.Hearth, FireApp.Cauldron, FireApp.Skewer, FireApp.Woodpile).forEach { a -> (1..3).forEach { s -> app = a; state = s; rule.waitForIdle(); rule.onRoot().captureRoboImage("build/screens/k37_${a.name.lowercase()}_search_$s.png") } }
    }
    @Test @Config(qualifiers = FOUR3) fun search43() = board("search_43") { Search(FireApp.Cauldron, it, 2, side = 16) }
    @Test @Config(qualifiers = PHONE) fun searchUpright() = board("search_upright") { Search(FireApp.Skewer, it, 1, upright = true, side = 16) }

    @Test fun searchWords() {
        fun k(l: List<FireHint>) = l.joinToString(" ") { it.key + ":" + it.label }
        assertEquals("L1:Shift A:Type B:Back", k(fireSearchHints(false, false, false)))
        assertEquals("L1:Shift A:Type X:Delete Y:Space B:Back Select:Clear", k(fireSearchHints(true, false, false)))
        assertEquals("L1:Shift R1:Results A:Type X:Delete Y:Space B:Back Select:Clear", k(fireSearchHints(true, true, false)))
        assertEquals("L1:Keys A:Play X:Options B:Back", k(fireSearchHints(true, true, true, "Play")))
        val pressed = mutableListOf<String>(); fireSearchHints(true, true, false, tap = { pressed += it }).forEach { it.onClick!!() }; assertEquals("L1 R1 A X Y B Select", pressed.joinToString(" "))
        assertEquals(listOf("Mega Man X", "Metal Slug", "Metroid Fusion", "Super Metroid"), fireSearchOrder(games, " ME ") { it.first }.map { it.first })
        listOf(fireSearchHints(true, true, false), fireSearchHints(true, true, true)).forEach { assertEquals(it, fireInOrder(it)) }
        assertEquals("L2/R2 A X Y B Select Start", hints("Start" to "", "B" to "", "Select" to "", "Y" to "", "A" to "", "X" to "", "L2/R2" to "").joinToString(" ") { it.key })
        assertEquals("the letters printed the other way round", "B A", fireInOrder(listOf(FireHint("A", "Back"), FireHint("B", "Select"))) { if (it.key == "A") "B" else "A" }.joinToString(" ") { it.key })
        assertEquals(FireType.GAME_TITLE, fireGameTitle("Super Metroid")); assertEquals(FireType.GAME_TITLE_LONG, fireGameTitle("Dustline Rally: Championship Edition")); assertEquals(FireType.GAME_TITLE_COMPACT, fireGameTitle("Dustline Rally: Championship Edition", true))
        assertEquals(37, FireSpec.VERSION)
    }

    // ---- the window "View", the setup, the icons ----

    @Test fun view() { board("view") { pal -> FireScrim(pal) { FireViewWindow(FireView.entries, FireView.Showcase, 2, pal, animate = false) } } }
    @Test fun viewThree() { board("view_three") { pal -> FireScrim(pal) { FireViewWindow(FireView.entries.minus(FireView.Cards), FireView.Grid, 1, pal, animate = false) } } }
    @Test @Config(qualifiers = "w480dp-h260dp-land-hdpi") fun viewSmall() { board("view_small") { pal -> FireScrim(pal) { FireViewWindow(FireView.entries, FireView.Grid, 0, pal, animate = false) } } }

    @Composable
    private fun Setup(app: FireApp, pal: FirePal, compact: Boolean = true, bar: Boolean = true, words: List<String> = listOf("Back", "Skip", "Next")) =
        FireSetupFrame(app, pal, listOf("Welcome", "Files", "Extras", "Look", "Done"), 1, "Make it yours", text = "You can change all of this later in Settings.", animate = false, bar = bar, compact = compact,
            content = { Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) { FireOptionCard("Dark", "The default", pal, true, Modifier.weight(1f), false); FireOptionCard("Light", "Light background", pal, false, Modifier.weight(1f), false) } },
            buttons = { words.forEach { FireButton(it, pal, false, Modifier.testTag(it), style = if (it == words.last()) FireButtonStyle.Primary else FireButtonStyle.Glass) } })
    @Test @Config(qualifiers = FOUR3) fun setup43() { board("setup_43") { Setup(FireApp.Woodpile, it) }; assertTrue("in the last line", box("Next").top.value > 467 - 56); assertEquals(24f, box("Back").left.value, 0.6f) }
    @Test @Config(qualifiers = "w472dp-h411dp-land-hdpi") fun setupClassic() { board("setup_classic") { Setup(FireApp.Cauldron, it) }; assertTrue(box("Next").top.value > 411 - 56); assertTrue(box("Next").right.value < 448) }
    @Test @Config(qualifiers = FOUR3) fun setup43Touch() { board("setup_43_touch") { Setup(FireApp.Woodpile, it, bar = false) }; assertTrue("under the step", box("Next").bottom.value < 467 - 56) }
    @Test @Config(qualifiers = PHONE) fun setupPhone() { board("setup_phone") { Setup(FireApp.Woodpile, it) }; assertTrue(box("Next").bottom.value < 830 - 56) }
    @Test fun setupWide() { board("setup_wide") { Setup(FireApp.Ember, it, compact = false) }; assertEquals(288f, box("Back").left.value, 1f) }

    @Test fun icons() = board("icons") { pal -> Row(Modifier.align(Alignment.Center), Arrangement.spacedBy(28.dp)) {
        listOf(FireIcons.rows, FireIcons.showcase, FireIcons.random, FireIcons.download, FireIcons.trash, FireIcons.layers, FireIcons.appsStack).forEach { FireIcon(it, pal.text, size = 60.dp); FireIcon(it, pal.text) } } }

    @Test fun type() = board("type") { pal -> Column(Modifier.padding(24.dp), Arrangement.spacedBy(10.dp)) {
        BasicText("Super Metroid", style = fireTitle(fireGameTitle("Super Metroid"), pal.text)); BasicText("Dustline Rally: Championship Edition", style = fireTitle(fireGameTitle("Dustline Rally: Championship Edition"), pal.text))
        BasicText("Showcase name", style = fireTitle(FireType.SHOWCASE_TITLE, pal.text)); FireScreenTitle("Where Cauldron looks for games", pal, onBack = {}, size = FireType.SCREEN_TITLE_LONG, animate = false)
        BasicText("List, with the focus", style = fireTitle(FireType.LIST_NAME_FOCUSED, pal.text)); BasicText("List, without", style = fireText(FireType.LIST_NAME, pal.text)); BasicText("A title of a menu", style = fireTitle(FireType.MENU_TITLE, pal.text))
        BasicText("A row", style = fireText(FireType.ROW, pal.text, FontWeight.SemiBold)); BasicText("The quiet line under it", style = fireText(FireType.SMALL, pal.sub)) } }
}
