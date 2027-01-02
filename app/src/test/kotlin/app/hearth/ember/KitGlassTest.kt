package app.hearth.ember

import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.unit.*
import app.hearth.ember.firelight.*
import app.hearth.ember.firelight.ember.*
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.*
import org.junit.Rule
import androidx.compose.foundation.Canvas
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val WIDE = "w833dp-h469dp-land-hdpi"
private const val CLASSIC = "w622dp-h467dp-land-hdpi"
private const val SQUARE = "w480dp-h480dp-land-hdpi"
private const val SIDE = "w740dp-h360dp-land-hdpi"
private const val UP = "w411dp-h830dp-port-hdpi"
private const val TINY = "w480dp-h320dp-land-hdpi"

private val AMBER = Color(0xFFFFB454)
private val ACCENTS = listOf("Amber" to 0xFFFFB454, "Mint" to 0xFF7CE0C3, "Blue" to 0xFF6AA9FF, "Violet" to 0xFFA58BFF, "Pink" to 0xFFFF7EB6, "Red" to 0xFFFF6B6B, "Orange" to 0xFFFFA24D, "Yellow" to 0xFFF2D14B, "Lime" to 0xFFA6E05A, "Cyan" to 0xFF4DD6E8, "Grey" to 0xFFC8CDD6, "Flare" to 0xFFFF7A1F).map { it.first to Color(it.second) }

/** Only on the test branch: the parts of kit alpha and beta. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = WIDE, application = android.app.Application::class)
class KitGlassTest {
    @get:Rule(order = -2) val fresh = FreshFrames()
    @get:Rule(order = -1) val quick = QuickClock()
    @get:Rule(order = 0)
    val register = object : org.junit.rules.TestWatcher() {
        override fun starting(description: org.junit.runner.Description) {
            val app = org.robolectric.RuntimeEnvironment.getApplication()
            org.robolectric.Shadows.shadowOf(app.packageManager).addActivityIfNotPresent(android.content.ComponentName(app, androidx.activity.ComponentActivity::class.java))
        }
    }
    @get:Rule(order = 1) val rule = createComposeRule()

    private fun pal(mode: FireMode, accent: Color = AMBER) = firePal(mode, fireAccent(mode, accent))
    private fun shot(name: String) = rule.onRoot().captureRoboImage("build/screens/glass_$name.png")
    private fun box(tag: String) = rule.onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot()
    private fun text(s: String): TextLayoutResult { val l = mutableListOf<TextLayoutResult>(); rule.onNodeWithText(s, useUnmergedTree = true).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(l); return l[0] }


    private fun androidx.compose.ui.graphics.drawscope.DrawScope.scene(n: Int) { val sky = listOf(0xFF16324F to 0xFFE08A4A, 0xFF3A1F5D to 0xFFE0567A, 0xFF0F4C4A to 0xFF9AD27A, 0xFF7A1F1F to 0xFFF2B84B, 0xFF1C2F7A to 0xFF7FC8F0, 0xFFEDE6D6 to 0xFFB9D4E8, 0xFF10121A to 0xFF4A3F8C, 0xFF5A2A0E to 0xFFFFD36B)[n % 8]
        drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(sky.first), Color(sky.second))))
        drawCircle(Color(0xFFFFF0C8).copy(alpha = 0.9f), size.minDimension * 0.16f, Offset(size.width * (0.25f + 0.1f * (n % 5)), size.height * 0.34f))
        val hill = androidx.compose.ui.graphics.Path().apply { moveTo(0f, size.height * 0.72f); quadraticBezierTo(size.width * 0.3f, size.height * (0.45f + 0.04f * (n % 4)), size.width * 0.6f, size.height * 0.75f); quadraticBezierTo(size.width * 0.8f, size.height * 0.85f, size.width, size.height * 0.6f); lineTo(size.width, size.height); lineTo(0f, size.height); close() }
        drawPath(hill, Color(listOf(0xFF1D3B2A, 0xFF241334, 0xFF0B2C2A, 0xFF3A0F0F, 0xFF12204F, 0xFF6F8F5A, 0xFF05060A, 0xFF2E1406)[n % 8])) }
    private val names = listOf("Lanternfall", "Ashen Crown", "Copper Tides", "Dustline Rally", "Mooncart", "Snowbound", "Night Ferry", "Brasshollow", "Sunward", "Tin Harbor", "Glasswing", "Old Orchard")
    @Composable private fun Library(p: FirePal) = FireBackdrop(p) { Column(Modifier.fillMaxSize()) {
        FireHeader(side = 28.dp, right = { FireIconButton(FireIcons.search, "Search", p, false); FireStatus("16:48", 82, p) }) { FireBrand(FireApp.Hearth, "Hearth", p) }
        Column(Modifier.weight(1f).padding(horizontal = 28.dp, vertical = 6.dp), Arrangement.spacedBy(16.dp)) { (0..11).chunked(6).forEach { r -> Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(16.dp)) { r.forEach { i ->
            Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(14.dp))) { androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) { scene(i) }; BasicText(names[i], Modifier.align(Alignment.BottomStart).padding(10.dp), style = fireText(FireType.SMALL, Color.White)) } } } } }
        FireBottomBar(p, listOf(FireHint("A", "Open"), FireHint("X", "Options"), FireHint("Start", "Menu")), side = 28.dp) } }
    @Composable private fun Game() = androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) { scene(4); for (i in 0..11) drawRect(Color(if (i % 2 == 0) 0xFFD9A441 else 0xFF8B5A2B), Offset(size.width * i / 12f, size.height * 0.86f), Size(size.width / 12f, size.height * 0.14f)); for (i in 0..3) drawRect(Color(0xFFF04A3A), Offset(size.width * (0.52f + i * 0.11f), size.height * (0.5f - 0.07f * (i % 2))), Size(size.width * 0.05f, size.height * 0.08f)) }
    @Composable private fun ColumnScope.R(p: FirePal, l: List<Triple<String, List<String>, String>>) = FireMenuRows(l.size) { i -> val (n, icon, v) = l[i]; FireRow(n, p, i == 0, icon = icon, animate = false, trailing = if (v.isEmpty()) null else ({ BasicText(v, style = fireText(FireType.HINT, if (i == 0) p.onFocusSub else p.sub)) })) }

    private fun all(name: String, mode: FireMode, accent: Color) { val p = pal(mode, accent); var what by mutableStateOf("page"); var on by mutableStateOf(false)
        rule.setContent { EmberFireType { CompositionLocalProvider(LocalFireBand provides false, LocalFireSeeThrough provides on) { Box(Modifier.fillMaxSize()) { if (what.startsWith("game")) Game() else Library(p)
            when (what) {
                "start" -> { FireMenuScrim(p, null, null); FireMenuPanel("Menu", p, Modifier.align(Alignment.BottomEnd).padding(bottom = 56.dp)) { R(p, listOf(Triple("Settings", FireIcons.sliders, ""), Triple("View", FireIcons.image, "Grid"), Triple("Sort by", FireIcons.chip, "A to Z"), Triple("Look for new games", FireIcons.search, ""))) } }
                "x" -> { FireMenuScrim(p, null, null); FirePopupMenu(p, Modifier.offset(168.dp, 74.dp)) { BasicText("Lanternfall", Modifier.padding(start = 16.dp, top = 8.dp), style = fireTitle(FireType.MENU_TITLE, p.text)); BasicText("SNES · Played today", Modifier.padding(start = 16.dp, bottom = 8.dp), style = fireText(FireType.SMALL, p.sub)); R(p, listOf(Triple("Play", FireIcons.play, ""), Triple("Favorite", FireIcons.star, "Off"), Triple("How it plays", FireIcons.chip, "Snes9x"), Triple("Artwork and details", FireIcons.image, ""))) } }
                "window" -> FireScrim(p) { FireDialogCard("Artwork and details", p, maxWidth = 460.dp, glass = true, content = { listOf(Triple("Change artwork", "Cover, background and logo", FireIcons.image), Triple("Download again", "Replaces artwork, details or both", FireIcons.search), Triple("Change name", "The right name finds better artwork", FireIcons.chip)).forEachIndexed { i, (a, b, c) -> FireRow(a, p, i == 0, sub = b, icon = c, animate = false) } }, buttons = null) }
                "quick", "gamequick" -> Box(Modifier.align(Alignment.CenterEnd)) { FireQuickPanel("Quick menu", p, status = "16:48  82%", overContent = what == "gamequick") {
                    FireQuickTabs(listOf(FireIcons.sliders, FireIcons.image, FireIcons.chip), listOf("Quick", "Activity", "Apps"), 0, p); FireSliderCard(FireIcons.image, "Brightness", 62, p, true, animate = false); FireSliderCard(FireIcons.play, "Volume", 40, p, false, animate = false)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { FireToggleTile(FireIcons.star, "Wi-Fi", "On", true, p, false, Modifier.weight(1f), animate = false); FireToggleTile(FireIcons.pad, "Bluetooth", "Off", false, p, false, Modifier.weight(1f), animate = false) } } }
            } } } } }
        fun still(w: String): android.graphics.Bitmap { what = w; on = false; rule.waitForIdle(); shot("${name}_$w"); return android.graphics.BitmapFactory.decodeFile("build/screens/glass_${name}_$w.png") }
        for ((page, list, part) in listOf(Triple("page", listOf("start", "x", "window", "quick"), 0.82f), Triple("game", listOf("gamequick"), 0.90f))) { FireStill.test = FireTestStill(still(page))
            list.forEach { w -> on = false; what = w; rule.waitForIdle(); shot("${name}_${w}_off"); what = page; rule.waitForIdle(); on = true; what = w; rule.waitForIdle(); shot("${name}_${w}_on"); what = page; rule.waitForIdle() } }
        FireStill.test = null }
    @Test fun dark() = all("dark", FireMode.Dark, AMBER)
    @Test fun light() = all("light", FireMode.Light, AMBER)
    @Test fun flare() = all("flare", FireMode.Dark, FireFlare)
    @Test fun amoled() = all("amoled", FireMode.Amoled, AMBER)

    private fun pic(n: String): android.graphics.Bitmap { shot(n); return android.graphics.BitmapFactory.decodeFile("build/screens/glass_$n.png") }
    /** Left red, right blue: what shines through says where it comes from. */
    @Composable private fun Halves() = Canvas(Modifier.fillMaxSize()) { drawRect(Color.Red, size = Size(size.width / 2, size.height)); drawRect(Color.Blue, Offset(size.width / 2, 0f), Size(size.width / 2, size.height)) }
    private fun red(c: Int) = android.graphics.Color.red(c); private fun blue(c: Int) = android.graphics.Color.blue(c)
    private fun halves(w: Int, h: Int) = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888).also { b -> val c = android.graphics.Canvas(b); c.drawColor(android.graphics.Color.RED); c.drawRect(w / 2f, 0f, w.toFloat(), h.toFloat(), android.graphics.Paint().apply { color = android.graphics.Color.BLUE }) }

    /** Off, on AMOLED, over a page without a picture of it, and for a question: nothing shines through, in any part of it. */
    @Test fun solidWhereItHasToBe() {
        var case by mutableStateOf(0)
        val cases = listOf("off" to FireMode.Dark, "amoled" to FireMode.Amoled, "question" to FireMode.Dark, "nothing" to FireMode.Light, "on" to FireMode.Dark)
        rule.setContent { EmberFireType { val (w, m) = cases[case]; val p = pal(m); CompositionLocalProvider(LocalFireSeeThrough provides (w != "off")) { Box(Modifier.fillMaxSize(), Alignment.Center) { Halves()
            if (w == "question") FireDialogCard("Remove?", p, Modifier.testTag("it"), maxWidth = 460.dp, content = { Spacer(Modifier.height(90.dp)) }, buttons = null)
            else FireMenuPanel(null, p, Modifier.testTag("it")) { Spacer(Modifier.height(160.dp)) } } } } }
        val px = { v: Dp -> with(rule.density) { v.roundToPx() } }
        cases.forEachIndexed { i, (w, m) ->
            FireStill.test = if (w == "nothing") FireTestStill(null) else FireTestStill(halves(400, 225)); case = i; rule.waitForIdle(); val b = pic("solid_$w"); val at = box("it"); val y = px(at.bottom) - px(FireSpec.EDGE + 12.dp)
            val l = b.getPixel(px(at.left + FireSpec.EDGE + 24.dp), y); val r = b.getPixel(px(at.right - FireSpec.EDGE - 24.dp), y)
            if (w == "on") { assertTrue("red shines on the left", red(l) > red(r) + 20); assertTrue("blue on the right", blue(r) > blue(l) + 20) }
            else { assertEquals(w, pal(m).solid.toArgb(), l); assertEquals(w, pal(m).solid.toArgb(), r) } }
        FireStill.test = null }

    /** The still stands still while the quick menu slides: the seam between red and blue stays in the middle of the screen. */
    @Test @Config(qualifiers = UP) fun theStillStandsWhileItSlides() {
        val slide = FireQuickSlide(); var s by mutableStateOf(false)
        FireStill.test = FireTestStill(halves(308, 622)); val p = pal(FireMode.Dark)
        rule.setContent { EmberFireType { CompositionLocalProvider(LocalFireSeeThrough provides true) { Box(Modifier.fillMaxSize()) { Halves()
            FireQuickMotion(slide, s, false)
            Box(Modifier.align(Alignment.CenterEnd).fireQuickPlace(slide, false)) { FireQuickPanel("", p, camera = 0.dp) { } } } } } }
        fun seam(b: android.graphics.Bitmap): Int { val y = b.height * 3 / 4; val from = b.width - 1 - 2; var best = 0; var at = 0; for (x in (b.width / 2 - 60)..(b.width / 2 + 60)) { val d = blue(b.getPixel(minOf(x + 8, from), y)) - blue(b.getPixel(x - 8, y)); if (d > best) { best = d; at = x } }; return at }
        s = true; rule.waitForIdle(); val open = pic("slide_open"); val first = seam(open)
        assertTrue("$first of ${open.width}", kotlin.math.abs(first - open.width / 2) <= 12)
        rule.runOnIdle { slide.javaClass.methods.first { it.name.startsWith("setAway") }.invoke(slide, 0.2f) }; rule.waitForIdle(); val part = pic("slide_part")
        // the same place on the screen has the same colour, wherever the panel is, as long as it covers it
        val y = part.height * 3 / 4; val x = part.width - 40
        assertEquals(open.getPixel(x, y), part.getPixel(x, y)); assertTrue(kotlin.math.abs(seam(part) - first) <= 2); FireStill.test = null }

    /** What opens from a menu takes its still over; a later menu takes a new one; another theme too. */
    @Test fun oneStillForMenuAndWindow() {
        FireStill.test = null; lateinit var view: android.view.View
        rule.setContent { view = androidx.compose.ui.platform.LocalView.current; Box(Modifier.fillMaxSize()) }
        rule.runOnIdle { val dark = Color.Black; val n = FireStills.taken
            val menu = FireStills.enter(view, dark, null)!!; assertEquals(n + 1, FireStills.taken)
            FireStills.leave(menu); val window = FireStills.enter(view, dark, null); assertSame(menu, window); assertEquals(n + 1, FireStills.taken)
            assertNull("another theme while it is open", FireStills.enter(view, Color.White, null)); FireStills.leave(window!!); val light = FireStills.enter(view, Color.White, null)!!; assertNotSame(menu, light); FireStills.leave(light)
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(400))
            val later = FireStills.enter(view, dark, null)!!; assertNotSame(menu, later); assertNull(menu.image); FireStills.leave(later) } }

    /** A list, then a solid window for a good while, then the list again: one still from before the first, kept by [FireStillKeep]. Without it a second one. When all is closed the next one is new. */
    @Test fun theStillIsKept() {
        FireStill.test = null; val p = pal(FireMode.Dark); var keep by mutableStateOf(true); var see by mutableStateOf(true); var w by mutableStateOf("")
        rule.setContent { EmberFireType { CompositionLocalProvider(LocalFireSeeThrough provides see) { Box(Modifier.fillMaxSize(), Alignment.Center) { Halves()
            if (w != "" && keep) FireStillKeep(p)
            if (w == "list") FireDialogCard("", p, glass = true, content = { Spacer(Modifier.height(90.dp)) }, buttons = null) else if (w == "solid") FireDialogCard("", p, content = { Spacer(Modifier.height(90.dp)) }, buttons = null) } } } }
        fun pass() { rule.waitForIdle(); org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(600)); rule.waitForIdle() }
        fun round(): Int { val n = FireStills.taken; listOf("list", "solid", "list", "solid", "list").forEach { w = it; pass() }; w = ""; pass(); return FireStills.taken - n }
        pass(); assertEquals(1, round()); assertEquals("the next time a new one", 1, round())
        keep = false; assertEquals("without it", 3, round())
        keep = true; see = false; assertEquals("the switch off", 0, round())
        // a solid window first: the list after it has the page from before
        see = true; val n = FireStills.taken; w = "solid"; pass(); w = "list"; pass(); w = ""; pass(); assertEquals(1, FireStills.taken - n) }

    /** Over a page that the app doesn't draw: without a picture of it solid, with one its picture is asked for once, and one that never answers changes nothing. */
    @Test fun overAPage() {
        FireStill.test = null; var asked = 0; var content by mutableStateOf<FireContent?>(null); var open by mutableStateOf(true); var list by mutableStateOf(false); val p = pal(FireMode.Dark)
        rule.setContent { EmberFireType { CompositionLocalProvider(LocalFireSeeThrough provides true, LocalFireContent provides content) { Box(Modifier.fillMaxSize(), Alignment.Center) { Halves()
            if (open && list) FireDialogCard("", p, Modifier.testTag("it"), glass = true, overContent = true, animate = false, content = { Spacer(Modifier.height(160.dp)) }, buttons = null) else if (open) FireMenuPanel(null, p, Modifier.testTag("it"), overContent = true, animate = false) { Spacer(Modifier.height(160.dp)) } } } } }
        rule.waitForIdle(); val n = FireStills.taken; val b = pic("page_none"); assertEquals(p.solid.toArgb(), b.getPixel(b.width / 2, b.height / 2)); assertEquals(0, asked)
        list = true; rule.waitForIdle(); val e = pic("page_list"); assertEquals(p.solid.toArgb(), e.getPixel(e.width / 2, e.height / 2)); assertEquals(n, FireStills.taken); list = false
        open = false; rule.waitForIdle(); content = FireContent({ android.graphics.Rect(0, 60, 1249, 703) }) { asked++ }; open = true; rule.waitForIdle()
        assertEquals(n + 1, FireStills.taken); val c = pic("page_silent"); assertEquals(p.solid.toArgb(), c.getPixel(c.width / 2, c.height / 2)) }

    /** The row in "Look and sound" with its second line, whole with the largest letters. */
    @Test @Config(qualifiers = UP) fun theRow() {
        listOf(FireSettingWords.SEE_THROUGH_SUB, FireSettingWords.SEE_THROUGH_AMOLED).forEach { assertTrue(it, it.length <= 36) }
        val p = pal(FireMode.Dark)
        rule.setContent { EmberFireType { val d = androidx.compose.ui.platform.LocalDensity.current; CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides Density(d.density, 1.3f)) { FireBackdrop(p) { Column(Modifier.padding(16.dp)) {
            FireRow(FireSettingWords.SEE_THROUGH, p, true, sub = FireSettingWords.SEE_THROUGH_SUB, animate = false, trailing = { FireSwitch(true, p, onFocusFill = true) }) } } } } }
        for (t in listOf(FireSettingWords.SEE_THROUGH, FireSettingWords.SEE_THROUGH_SUB)) { assertEquals(t, 1, text(t).lineCount); assertFalse(t, text(t).isLineEllipsized(0)) }; shot("row") }
}
