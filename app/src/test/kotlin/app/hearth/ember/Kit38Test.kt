package app.hearth.ember

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.requestFocus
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

private val AMBER38 = Color(0xFFFFB454)
private const val W = "w833dp-h469dp-land-hdpi"
private const val S43 = "w622dp-h467dp-land-hdpi"
private const val UP = "w411dp-h830dp-port-hdpi"

/** Only on the test branch: the new parts of kit 38, and the finished pictures of the apps with them. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = W, application = android.app.Application::class)
class Kit38Test {
    @get:Rule(order = 0)
    val register = object : org.junit.rules.TestWatcher() {
        override fun starting(description: org.junit.runner.Description) {
            val app = org.robolectric.RuntimeEnvironment.getApplication()
            org.robolectric.Shadows.shadowOf(app.packageManager).addActivityIfNotPresent(android.content.ComponentName(app, androidx.activity.ComponentActivity::class.java))
        }
    }
    @get:Rule(order = 1) val rule = createComposeRule()

    private fun board(name: String, pal: FirePal = firePal(FireMode.Dark, AMBER38), content: @Composable BoxScope.(FirePal) -> Unit) {
        rule.setContent { EmberFireType { CompositionLocalProvider(LocalFireBand provides false) { FireBackdrop(pal) { content(pal) } } } }
        rule.waitForIdle(); rule.onRoot().captureRoboImage("build/screens/k38_$name.png")
    }
    private fun box(tag: String) = rule.onNodeWithTag(tag).getUnclippedBoundsInRoot()
    private fun shot(name: String): Bitmap = android.graphics.BitmapFactory.decodeStream(javaClass.classLoader!!.getResourceAsStream("k38/$name"))
    @Composable private fun Shot(name: String) { val b = remember(name) { shot(name).asImageBitmap() }; Image(b, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds) }
    /** Only what stands between the header and the bar of a real screen. */
    @Composable private fun Middle(name: String, w: Int, h: Int, from: Int = 56) { val b = remember(name) { shot(name) }
        val cut = remember(b) { val y = b.height * from / h; Bitmap.createBitmap(b, 0, y, b.width, b.height * (h - 56) / h - y) }
        Image(cut.asImageBitmap(), null, Modifier.offset(y = from.dp).size(w.dp, (h - 56 - from).dp), contentScale = ContentScale.FillBounds) }
    private fun hints(vararg h: Pair<String, String>) = fireInOrder(h.map { FireHint(it.first, it.second) })

    private val cover: Bitmap by lazy { val b = Bitmap.createBitmap(300, 450, Bitmap.Config.ARGB_8888); val c = android.graphics.Canvas(b); val p = android.graphics.Paint(1)
        c.drawColor(0xFF2B4A5C.toInt()); p.color = 0xFFC98A5A.toInt(); c.drawRect(0f, 100f, 300f, 300f, p); p.color = 0xFFFFE0A8.toInt(); c.drawCircle(240f, 120f, 70f, p); p.color = 0xFF5B4A5E.toInt()
        c.drawPath(android.graphics.Path().apply { moveTo(0f, 180f); lineTo(120f, 110f); lineTo(300f, 210f); lineTo(300f, 450f); lineTo(0f, 450f); close() }, p); p.color = 0xFF2F4A3E.toInt(); c.drawRect(0f, 310f, 300f, 450f, p); p.color = 0xFF1B2D28.toInt(); c.drawRect(0f, 390f, 300f, 450f, p); b }

    // ---- what is new or was wrong ----

    /** Kit 37 squeezed A until its word was gone and still counted it as fitting. */
    @Test @Config(qualifiers = "w330dp-h300dp-hdpi") fun hintsOrNone() {
        val seen = mutableStateMapOf<String, Int>()
        board("or_none") { pal -> Column { listOf(90, 200).forEach { w -> Box(Modifier.width(w.dp).height(56.dp).testTag("row$w")) { FireHintRow(hints("A" to "Select this one", "B" to "Back"), Modifier.testTag("in$w"), orNone = true) { FireHintItem(it, pal, Modifier.testTag("$w${it.key}")) } } } } }
        assertEquals("no room for the word: no hint at all", 0f, (box("in90").right - box("in90").left).value, 0.6f)
        assertTrue("room for A alone", (box("in200").right - box("in200").left).value > 120f); assertTrue(seen.isEmpty())
    }

    @Composable private fun Setup(pal: FirePal, bar: Boolean, compact: Boolean = true, app: FireApp = FireApp.Roost, step: Int = 1) = FireSetupFrame(app, pal, listOf("Welcome", "Access", "Lockscreen", "Ready"), step, "Make it yours", text = "You can change all of this later in Settings.", animate = false, bar = bar, compact = compact,
        content = { Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) { FireOptionCard("Dark", "The default", pal, true, Modifier.weight(1f), false); FireOptionCard("Light", "Light background", pal, false, Modifier.weight(1f), false) } },
        buttons = { listOf("Back", "Next").forEach { FireButton(it, pal, false, Modifier.testTag(it).focusable(), style = if (it == "Next") FireButtonStyle.Primary else FireButtonStyle.Glass) } })
    /** The first press on a controller brings the hints: the buttons stay where they are, and the focus with them. */
    @Test @Config(qualifiers = S43) fun setupKeepsItsButtons() {
        var bar by mutableStateOf(false)
        rule.setContent { EmberFireType { val pal = firePal(FireMode.Dark, AMBER38); CompositionLocalProvider(LocalFireBand provides false) { FireBackdrop(pal) { Setup(pal, bar) } } } }
        rule.onNodeWithTag("Next").requestFocus(); rule.onNodeWithTag("Next").assertIsFocused(); val before = box("Next")
        assertTrue("in the last line", before.top.value > 467 - 56); rule.onRoot().captureRoboImage("build/screens/k38_setup_43_touch.png")
        bar = true; rule.waitForIdle()
        rule.onNodeWithTag("Next").assertIsFocused(); assertEquals(before, box("Next")); rule.onRoot().captureRoboImage("build/screens/k38_setup_43.png")
    }
    @Test @Config(qualifiers = UP) fun setupPhone() { board("setup_phone") { Setup(it, true) }; assertTrue("under the step", box("Next").bottom.value < 830 - 56) }
    @Test fun setupWide() { board("setup_wide") { Setup(it, true, compact = false, step = 2) }; assertEquals(288f, box("Back").left.value, 1f) }

    @Test fun words() {
        fun k(l: List<FireHint>) = l.joinToString(" ") { it.key }
        assertEquals(38, FireSpec.VERSION); assertEquals(7, FireApp.entries.size)
        assertEquals("L1 A B", k(fireSearchHints(false, found = false, onResult = false)))
        assertEquals(-0.4f, fireClockLight(0), 0.001f); assertEquals(0.3f, fireClockLight(600), 0.001f); assertEquals(fireClockLight(100), fireClockLight(1300), 0.001f)
        // the splash sounds: all there, none too long, none too loud
        for (s in listOf(FireSound.SplashHearth, FireSound.SplashWildfire, FireSound.SplashCauldron, FireSound.SplashWoodpile, FireSound.SplashRoost)) { val x = FireSounds.render(s); val peak = x.maxOf { kotlin.math.abs(it) }
            var e = 0.0; for (v in x) e += v * v; println("K38SOUND $s ${x.size / 44100f} s peak $peak rms ${kotlin.math.sqrt(e / x.size)}"); assertTrue("$s", x.size <= 5.25 * 44100 && peak <= 0.851f) }
        assertEquals(0.38f, FireSounds.render(FireSound.SplashRoost).maxOf { kotlin.math.abs(it) }, 0.002f)
        val b = Bitmap.createBitmap(600, 300, Bitmap.Config.ARGB_8888); android.graphics.Canvas(b).apply { drawColor(0xFF000000.toInt()); drawRect(300f, 0f, 600f, 300f, android.graphics.Paint().apply { color = 0xFFFFFFFF.toInt() }) }
        val o = fireBlur(b, 12); assertEquals(600, o.width); assertEquals(300, o.height); val mid = o.getPixel(300, 150) and 0xFF; assertTrue("soft in the middle: $mid", mid in 90..165)
        assertEquals("no dark edge", 0xFF, o.getPixel(599, 150) and 0xFF); assertTrue(fireBlur(b, 0) === b)
    }

    @Test fun marks() = board("marks") { pal -> Column(Modifier.align(Alignment.Center), Arrangement.spacedBy(28.dp), Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) { FireApp.entries.forEach { FireMark(it, pal, 80.dp) } }
        Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) { repeat(4) { FireMark(FireApp.Roost, pal, 100.dp, growth = FireGrowth(it.toFloat(), 4)) }; FireRoosterMark(FireRooster.waking(0.5f), pal, 100.dp); FireRoosterMark(FireRooster.Awake, pal, 100.dp) }
        Row(Modifier.background(pal.focusFill, RoundedCornerShape(20.dp)).padding(16.dp), Arrangement.spacedBy(20.dp)) { FireMark(FireApp.Roost, pal.markOnFocus(), 40.dp); FireMark(FireApp.Roost, pal.markAsIcon(pal.onFocusAccent), 28.dp) } } }

    // ---- the lockscreen and the card ----

    @Composable private fun Lock(pal: FirePal, x: Float) { val glow = remember { fireGlow(cover, pal.isDark) }
        FireHoldLight(pal, { 0f }, { x }, glow)
        Column(Modifier.fillMaxSize()) {
            FireHeader(right = { FireStatus("21:47", 82, pal) }) { FireRoosterMark(FireRooster.waking(x), pal, 40.dp); Spacer(Modifier.weight(1f)) }
            Row(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 28.dp).padding(bottom = 12.dp), Arrangement.SpaceBetween, Alignment.Bottom) {
                FireClock("Tuesday, 29 December", listOf("Just past", "quarter", "to ten"), true, pal, Modifier.testTag("clock")); FireGameCard("Lantern Valley", "Today, 20:15", cover, false, pal, Modifier.testTag("card"), false) }
            FireBottomBar(pal, listOf(FireHint("A", "Hold to unlock", 0), FireHint("X", "Hold to play", 0)), item = { h -> FireHoldHint(h, { if (h.key == "X") x else 0f }, pal, Modifier.testTag("hold${h.key}")) }) } }
    @Test fun lock() { board("lock") { Lock(it, 0f) }; assertTrue(box("clock").right.value < box("card").left.value) }
    @Test fun lockHeld() = board("lock_held") { Lock(it, 0.75f) }
    @Test fun lockLight() = board("lock_light", firePal(FireMode.Light, AMBER38)) { Lock(it, 0.75f) }
    @Test fun starting() { rule.setContent { EmberFireType { FireStartingCard("Lantern Valley", cover, fireGlow(cover, true), firePal(FireMode.Dark, AMBER38), animate = false) } }; rule.waitForIdle(); rule.onRoot().captureRoboImage("build/screens/k38_starting.png") }
    @Test fun startingNote() { rule.setContent { EmberFireType { FireStartingCard("Dustline Rally: Championship Edition", null, null, firePal(FireMode.Amoled, AMBER38), note = "Preparing the game for the first start", animate = false) } }; rule.waitForIdle(); rule.onRoot().captureRoboImage("build/screens/k38_starting_note.png") }
    @Test fun embers() = board("embers") { pal -> Column(Modifier.align(Alignment.Center), Arrangement.spacedBy(20.dp)) { FirePressEmbers(3, 5, pal); FireLoadingLine(pal, Modifier.width(200.dp), byClock = true, animate = false) } }

    // ---- the finished pictures ----

    @Composable private fun TourBar(pal: FirePal, m: Modifier, own: @Composable () -> Unit = {}) = FireBottomBar(pal, hints("A" to "Next", "B" to "Back", "Start" to "Skip tour"), m, own = own)
    @Composable private fun FireBottomBar(pal: FirePal, h: List<FireHint>, m: Modifier, own: @Composable () -> Unit) = FireBottomBar(pal, h, m) { own() }
    @Test fun hearthTour() = board("fin_hearth") { pal -> Middle("hearth_list.png", 833, 469, 0); val d = LocalDensity.current.density
        fun r(l: Float, t: Float, rr: Float, b: Float) = Rect(l * d, t * d, rr * d, b * d)
        FireTourVeil(pal, r(28f, 68f, 805f, 128f), FireSpec.ROW_RADIUS, hole = FireTourSpec.HOLE_ROW)
        Box(Modifier.offset(236.dp, 150.dp)) { FireTourCard("Your platforms", "Each platform you add is listed on this screen with its game count. Open one to see its games.", 1, 5, pal, Modifier.width(360.dp)) { FireButton("Skip tour", pal, false, animate = false); FireButton("Next", pal, true, style = FireButtonStyle.Primary, animate = false) } }
        TourBar(pal, Modifier.align(Alignment.BottomCenter)) }

    @Composable private fun SkewerHead(pal: FirePal, tabs: List<String>, side: Int = 28) = FireHeader(side = side.dp, right = { FireIconButton(FireIcons.search, "Search", pal, false); FireStatus("16:48", 82, pal) }) {
        FireMark(FireApp.Skewer, pal, 36.dp, label = null); Spacer(Modifier.width(14.dp)); FireHintKey("L1", pal, dim = true, size = 28.dp); Spacer(Modifier.width(8.dp)); FireTabs(tabs.map { FireTab(it) }, 0, pal, focused = false, animate = false); Spacer(Modifier.width(8.dp)); FireHintKey("R1", pal, dim = true, size = 28.dp) }
    @Test fun skewerTour() = board("fin_skewer_tour") { pal -> Middle("skewer_home.jpg", 833, 469); SkewerHead(pal, listOf("All", "Favorites", "Recent", "Ready", "To build"))
        var at by remember { mutableStateOf<Rect?>(null) }
        TourBar(pal, Modifier.align(Alignment.BottomCenter)) { FireBarButton("Builds", FireIcons.layers, pal, false, Modifier.testTag("own"), animate = false) }
        val d = LocalDensity.current.density
        FireTourVeil(pal, Rect(28f * d, 420f * d, 126f * d, 462f * d), 21.dp)
        Box(Modifier.offset(28.dp, 190.dp)) { FireTourCard("Each game is built once", "That takes a few minutes, and you can play other games meanwhile. Builds shows what is being built and what waits.", 3, 6, pal) { FireButton("Skip tour", pal, false, animate = false); FireButton("Next", pal, true, style = FireButtonStyle.Primary, animate = false) } }
        TourBar(pal, Modifier.align(Alignment.BottomCenter)) { FireBarButton("Builds", FireIcons.layers, pal, false, animate = false) } }

    @Test @Config(qualifiers = S43) fun skewer43() { board("fin_skewer_43") { pal -> Middle("skewer_43.jpg", 622, 467, 176); Column { SkewerHead(pal, listOf("All", "Favorites", "Recent", "Ready"), 16)
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp).height(96.dp), Arrangement.spacedBy(24.dp)) {
            val shape = RoundedCornerShape(FireSpec.TILE_RADIUS)
            Row(Modifier.weight(230f).fillMaxHeight().fireFocus(true, FireFocusKind.Grow, FireSpec.TILE_RADIUS, pal, false).clip(shape).fireFocusFill(true, pal, shape, false, Modifier).padding(12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Box(Modifier.size(72.dp).clip(RoundedCornerShape(14.dp)).background(Brush.verticalGradient(listOf(Color(0xFF22485C), Color(0xFF12303C)))))
                Column(Modifier.weight(1f).testTag("name")) { BasicText("CONTINUE", style = fireCaps(pal.onFocusAccent), maxLines = 1); BasicText("Lanternfall", style = fireTitle(FireType.CARD_TITLE_NARROW, pal.onFocus), maxLines = 2) }
                FireIcon(FireIcons.play, pal.onFocusAccent, size = 18.dp) }
            listOf(Triple("UPDATE FOUND", "Copper Tides", "Update 1.3.0 found"), Triple("NEXT ON THE FIRE", "3 games waiting", "About 55 min in all")).forEach { (a, b, c) ->
                Column(Modifier.weight(165f).fillMaxHeight().fireGlass(pal, shape).padding(horizontal = 16.dp, vertical = 12.dp), Arrangement.SpaceBetween) { BasicText(a, style = fireCaps(pal.sub), maxLines = 1); Column { BasicText(b, style = fireTitle(FireType.CARD_TITLE_NARROW, pal.text), maxLines = 1); BasicText(c, style = fireText(FireType.SMALL, pal.sub), maxLines = 1) } } } } }
        FireBottomBar(pal, hints("A" to "Play", "X" to "Options", "Y" to "Favorite", "Start" to "Menu"), Modifier.align(Alignment.BottomCenter), side = 16.dp) { FireBarButton("Builds", FireIcons.layers, pal, false, work = FireWork.Done, progress = 0.62f, animate = false) } }
        assertTrue("the name has room", (box("name").right - box("name").left).value > 80) }

    @Test fun skewerSort() { board("fin_skewer_sort") { pal -> Middle("skewer_home.jpg", 833, 469); SkewerHead(pal, listOf("All", "Favorites", "Recent", "Ready", "To build"))
        Box(Modifier.fillMaxSize().background(pal.scrim)); Box(Modifier.fillMaxWidth().height((469 - 56).dp), Alignment.Center) { FireDialogCard("Sort by", pal, Modifier.testTag("w"), content = { Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { listOf("Last played", "A to Z", "Recently added", "Play time").forEachIndexed { i, n -> FireRow(n, pal, i == 0, ember = i == 0, animate = false) } } }, buttons = null) }
        FireBottomBar(pal, hints("A" to "Select", "B" to "Back"), Modifier.align(Alignment.BottomCenter)) {} }; assertTrue("above the bar", box("w").bottom.value <= 469 - 56) }

    @Test fun woodpileMenu() = board("fin_woodpile") { pal -> Middle("woodpile_home.png", 833, 469, 0); FireBottomBar(pal, hints("A" to "Open", "X" to "Options", "Y" to "Search", "Start" to "Menu"), Modifier.align(Alignment.BottomCenter)) { FireBarButton("Trash", FireIcons.trash, pal, false, animate = false) }
        FireMenuScrim(pal, null, null); Box(Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 56.dp)) { FireMenuPanel("Menu", pal) { listOf("Settings" to FireIcons.settings, "Search" to FireIcons.search, "Free up space" to FireIcons.biggest, "Trash" to FireIcons.trash).forEachIndexed { i, (n, ic) -> FireRow(n, pal, i == 0, icon = ic, animate = false) } } } }

    @Test fun wildfireMenu() = board("fin_wildfire") { pal -> Shot("wildfire_private.png"); Box(Modifier.fillMaxSize().background(pal.scrim))
        Column(Modifier.align(Alignment.CenterEnd).width(300.dp).fillMaxHeight().background(pal.bg).padding(start = 18.dp, end = 18.dp, top = 22.dp), Arrangement.spacedBy(8.dp)) {
            BasicText("This page", style = fireTitle(FireType.MENU_TITLE, pal.text)); BasicText("en.wikipedia.org · 23 blocked", style = fireText(FireType.SMALL, pal.sub))
            FireQuickRow("Settings", pal, false, icon = FireIcons.settings, animate = false)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { FireQuickRow("Reload", pal, true, Modifier.weight(1f), value = "", animate = false); FireQuickRow("Bookmark", pal, false, Modifier.weight(1f), value = "", animate = false) }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { FireQuickRow("Back", pal, false, Modifier.weight(1f), value = "", animate = false); FireQuickRow("Forward", pal, false, Modifier.weight(1f), value = "", animate = false) }
            FireQuickRow("Find in page", pal, false, icon = FireIcons.search, animate = false); FireQuickRow("Share", pal, false, icon = FireIcons.share, animate = false) } }

    @Test fun cauldronSplash() = board("fin_cauldron") { pal -> Column(Modifier.align(Alignment.Center), Arrangement.spacedBy(18.dp), Alignment.CenterHorizontally) { FireMark(FireApp.Cauldron, pal, 150.dp); BasicText("Cauldron", style = fireTitle(FireType.SPLASH_NAME, pal.text)) } }
    @Test fun emberSettings() = board("fin_ember") { pal -> FireSettingsHome(FireApp.Ember, "Ember", listOf(FireCardSpec(FireIcons.document, "Typing", "Letters, accents, emoji"), FireCardSpec(FireIcons.cursor, "Try it", "A field to try Ember"), FireCardSpec(FireIcons.apps, "Hearth", "Hearth’s look and buttons", mark = FireApp.Hearth)), pal, 0, animate = false, onBack = {}) }
}
