package app.hearth.ember

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.*
import app.hearth.ember.firelight.*
import app.hearth.ember.firelight.ember.*
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val WIDE = "w853dp-h480dp-land-hdpi"
private const val FOUR = "w640dp-h480dp-land-hdpi"
private const val SQUARE = "w480dp-h480dp-land-hdpi"
private const val SIDE = "w780dp-h360dp-land-hdpi"
private const val UP = "w411dp-h891dp-port-hdpi"
private const val TINY = "w480dp-h320dp-land-hdpi"
private const val THIN = "w320dp-h568dp-port-hdpi"

/** Only on the test branch: the parts of kit gamma. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = WIDE, application = android.app.Application::class)
class KitGammaTest {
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

    private fun pal(mode: FireMode = FireMode.Dark) = firePal(mode, fireAccent(mode, Color(0xFFFFB454)))
    private fun shot(name: String) = rule.onRoot().captureRoboImage("build/screens/gamma_$name.png")
    private fun at(tag: String) = rule.onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot()
    private fun shown(tag: String) = rule.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().any { it.layoutInfo.isPlaced }
    private fun sign() = rule.onNodeWithContentDescription("Artwork 48 of 112").getUnclippedBoundsInRoot()
    private fun bounds(tag: String) = at(tag)
    private val work = { p: FirePal, s: Float? -> FireWorkNow("Artwork 48 of 112", p, s, animate = false) { taps++ } }
    private var taps = 0

    // ---- the sign in the bar

    private val games = listOf("A" to "Play", "X" to "Options", "Y" to "Favorite", "B" to "Platforms", "Start" to "Menu")
    private val settings = listOf("L1/R1" to "Page", "A" to "Select", "B" to "Back")
    private val typing = listOf("L1" to "Shift", "A" to "Type", "B" to "Cancel", "Start" to "Done")
    private fun bar(name: String, hints: List<Pair<String, String>>, own: String?, mode: FireMode = FireMode.Dark, share: Float? = 48 / 112f, still: Boolean = true) {
        var on by mutableStateOf(false)
        rule.setContent { EmberFireType { val p = pal(mode); val narrow = LocalNarrow()
            CompositionLocalProvider(LocalFireBand provides false) { FireBackdrop(p) { Column(Modifier.fillMaxSize()) {
                val side = if (narrow) 16.dp else 28.dp
                FireHeader(side = side, right = { FireStatus("16:48", 82, p) }) { FireScreenTitle("Library", p, animate = false) }
                Spacer(Modifier.weight(1f))
                FireBottomBar(p, fireInOrder(hints.map { (k, w) -> FireHint(k, w) }), side = side, work = if (on) work(p, share) else null, workRoom = true,
                    item = { FireHintItem(it, p, Modifier.testTag(it.label)) }) { if (own != null) Box(Modifier.testTag("own")) { FireBarButton(own, FireIcons.appsStack, p, false, animate = false) } }
            } } } } }
        rule.waitForIdle()
        fun places() = (hints.map { it.second } + if (own != null) listOf("own") else emptyList()).filter(::shown).associateWith { at(it) }
        val before = places(); on = true; rule.waitForIdle(); val now = places(); shot("bar_$name")
        val s = sign()
        now.filter { it.key != "own" }.forEach { (k, r) -> assertTrue("$name: $k at ${r.left} is clear of the sign, which ends at ${s.right}", r.left >= s.right) }
        now["own"]?.let { assertTrue("$name: after the button", s.left >= it.right) }
        println("GAMMA $name gone ${before.keys - now.keys} moved ${now.filter { (k, r) -> before[k] != r }.keys} sign ${s.left}..${s.right}")
        if (still) { assertEquals("$name: nothing goes", before.keys, now.keys); assertEquals("$name: nothing moves", before, now) }
        rule.onNodeWithContentDescription("Artwork 48 of 112").performTouchInput { click() }; assertEquals("a finger", 1, taps)
    }
    @Composable private fun LocalNarrow() = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 640
    @Test fun barWide() = bar("wide", games, "Apps")
    @Test fun barLight() = bar("light", games, "Random", FireMode.Light)
    @Test fun barAmoled() = bar("amoled", games, "Random", FireMode.Amoled)
    @Test fun barNoNumber() = bar("no_number", games, "Apps", share = null)
    @Test fun barAlone() = bar("alone", settings, null)
    @Test @Config(qualifiers = FOUR) fun bar43() = bar("43", games - ("B" to "Platforms"), "Apps", still = false)
    @Test @Config(qualifiers = FOUR) fun bar43Long() = bar("43_long", games, "Random", still = false)
    @Test @Config(qualifiers = SQUARE) fun barSquare() = bar("square", listOf(games[0], games[1], games[4]), "Apps")
    @Test @Config(qualifiers = SQUARE) fun barSquareLong() = bar("square_long", listOf(games[0], games[1], games[4]), "Random", still = false)
    @Test @Config(qualifiers = SQUARE) fun barSquareAll() = bar("square_all", games, "Apps")
    @Test @Config(qualifiers = SQUARE) fun barSquareSettings() = bar("square_settings", settings, null)
    @Test @Config(qualifiers = SQUARE) fun barSquareTyping() = bar("square_typing", typing, null, still = false)
    @Test @Config(qualifiers = SIDE) fun barSide() = bar("side", games, "Apps", still = false)
    @Test @Config(qualifiers = TINY) fun barTiny() = bar("tiny", games, "Random", still = false)
    @Test @Config(qualifiers = "$SQUARE", fontScale = 1.3f) fun barSquareLarge() = bar("square_large", games, "Random", still = false)
    @Test @Config(qualifiers = WIDE, fontScale = 1.3f) fun barWideLarge() = bar("wide_large", games, "Random", still = false)

    /** It counts from 0 to 100 and is as wide the whole time. */
    @Test fun barCounts() { var n by mutableIntStateOf(0); rule.setContent { EmberFireType { val p = pal(); FireBottomBar(p, listOf(FireHint("A", "Play")), work = work(p, n / 100f)) } }
        val w = listOf(0, 9, 10, 43, 99, 100).map { n = it; rule.waitForIdle(); rule.onNodeWithText("$it%", useUnmergedTree = true).assertExists(); sign() }.toSet(); assertEquals("$w", 2, w.size) }

    // ---- the sign in the strip

    private fun strip(name: String, time: String = "16:48", camera: FireCamera? = null, battery: Int? = 82, share: Float? = 48 / 112f, percent: Boolean = true) {
        var on by mutableStateOf(false)
        rule.setContent { EmberFireType { val p = pal(); Column(Modifier.fillMaxSize().background(p.bg)) {
            Box { FireCameraStrip(time, battery, p, camera = camera, height = 32.dp, work = if (on) work(p, share) else null)
                if (camera != null) Box(Modifier.offset(camera.left, 4.dp).size(camera.right - camera.left, 24.dp).background(Color.Gray)) }
            FireHeader(side = 16.dp, right = { FireIconButton(FireIcons.search, "Search", p, false) }) { FireScreenTitle("Home and layout", p, onBack = {}, animate = false) }
        } } }
        rule.waitForIdle(); val t = rule.onNodeWithText(time, useUnmergedTree = true).getUnclippedBoundsInRoot(); on = true; rule.waitForIdle(); shot("strip_$name")
        assertEquals("the time stays", t, rule.onNodeWithText(time, useUnmergedTree = true).getUnclippedBoundsInRoot())
        val s = sign(); assertTrue("after the time", s.left >= t.right)
        println("GAMMA strip $name time ${t.left}..${t.right} sign ${s.left}..${s.right}")
        if (camera != null && camera.left > t.left) assertTrue("clear of the camera: ${s.right}, ${camera.left}", s.right <= camera.left)
        if (battery != null) assertTrue("clear of the battery", s.right < rule.onNodeWithText("$battery%", useUnmergedTree = true).getUnclippedBoundsInRoot().left)
        assertEquals("the percentage", percent && share != null, s.right - s.left > 32.dp)
        rule.onRoot().performTouchInput { click(Offset(t.left.toPx() + 4f, 16.dp.toPx())) }; assertEquals("a finger on the time", 1, taps)
    }
    private fun cam(l: Int, r: Int) = FireCamera(l.dp, r.dp)
    @Test @Config(qualifiers = UP) fun stripPlain() = strip("plain")
    @Test @Config(qualifiers = UP) fun strip12() = strip("12h", "12:48 PM")
    @Test @Config(qualifiers = UP) fun stripMiddle() = strip("middle", camera = cam(193, 218))
    @Test @Config(qualifiers = UP) fun stripMiddle12() = strip("middle_12h", "12:48 PM", cam(193, 218))
    @Test @Config(qualifiers = UP) fun stripLeft() = strip("left", camera = cam(16, 41))
    @Test @Config(qualifiers = UP) fun stripRight() = strip("right", camera = cam(360, 385))
    @Test @Config(qualifiers = UP) fun stripNear() = strip("near", "12:48 PM", cam(112, 137), percent = false)
    @Test @Config(qualifiers = UP) fun stripNoNumber() = strip("no_number", share = null)
    @Test @Config(qualifiers = UP, fontScale = 1.3f) fun stripLarge() = strip("large", "12:48 PM", cam(193, 218))
    @Test @Config(qualifiers = THIN, fontScale = 1.3f) fun stripThin() = strip("thin", "12:48 PM", cam(128, 152), percent = false)
    @Test @Config(qualifiers = UP) fun stripNoBattery() = strip("no_battery", battery = null)

    // ---- the pill

    private fun pill(name: String, mode: FireMode = FireMode.Dark) { rule.setContent { EmberFireType { val p = pal(mode); Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF2A4C66), Color(0xFFF0B070))))) {
        Column { FireHeader(side = 16.dp, right = { FireStatus("16:48", 82, p) }) { FireScreenTitle("Holiday.mkv", p, onBack = {}, animate = false) }; FireWorkPill(work(p, 0.43f), Modifier.padding(start = 16.dp)) } } } }
        rule.waitForIdle(); shot("pill_$name"); rule.onNodeWithContentDescription("Artwork 48 of 112").performTouchInput { click() }; assertEquals(1, taps) }
    @Test fun pillWide() = pill("wide")
    @Test @Config(qualifiers = SQUARE) fun pillLight() = pill("square_light", FireMode.Light)

    // ---- Share and Open with

    private fun icon(c: Long, round: Boolean = false) = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888).also { b -> android.graphics.Canvas(b).apply { val q = android.graphics.Paint(1).apply { color = c.toInt() }; if (round) drawCircle(48f, 48f, 48f, q) else drawRoundRect(4f, 4f, 92f, 92f, 24f, 24f, q); q.color = -1; drawCircle(48f, 48f, 18f, q) } }.asImageBitmap()
    private val line = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888).also { b -> android.graphics.Canvas(b).drawCircle(48f, 48f, 36f, android.graphics.Paint(1).apply { color = -1; style = android.graphics.Paint.Style.STROKE; strokeWidth = 8f }) }.asImageBitmap()
    private val names = listOf("Messages", "Gmail", "Bluetooth", "Nearby Share", "Save to Drive", "Telegram", "Syncthing", "Signal", "Notes", "Photos", "K-9 Mail", "Keep", "Firefox", "Element", "Chat", "Cloud backup for everybody and everything")
    private fun apps(n: Int) = (0 until n).map { FireShareApp(names[it % names.size], if (it == 3) line else icon(listOf(0xFF2E7D32, 0xFFC62828, 0xFF1565C0, 0xFF6A1B9A, 0xFFEF6C00)[it % 5], it % 2 == 0), it == 3) } + FireShareApp(FireShareWords.ANDROID, lines = FireIcons.more)
    private fun share(name: String, n: Int, focused: Int = 0, file: String = "Harbor at night.png", mode: FireMode = FireMode.Dark, glass: Boolean = false, columns: Int? = null, loading: Boolean = false) {
        var seen = 0
        FireStill.test = if (glass) FireTestStill(Bitmap.createBitmap(300, 200, Bitmap.Config.ARGB_8888).also { android.graphics.Canvas(it).apply { drawColor(0xFF223355.toInt()); drawRect(0f, 0f, 150f, 200f, android.graphics.Paint().apply { color = 0xFFCC5533.toInt() }) } }) else null
        val list = if (loading) apps(n).map { FireShareApp(it.name) } else apps(n); var f by mutableIntStateOf(0)
        try { rule.setContent { EmberFireType { val p = pal(mode); CompositionLocalProvider(LocalFireSeeThrough provides glass) { FireBackdrop(p) { Box(Modifier.fillMaxSize()) { FireScrim(p)
            seen = rememberFireShareColumns(list.map { it.name })
            FireShareCard(FireShareWords.SHARE, file, "Picture · 3.1 MB", p, list, f, seen, Modifier.align(Alignment.Center).testTag("card"), icon = FireIcons.image, glass = glass, animate = false, tileModifier = { Modifier.testTag("t$it") }) { taps = it + 1 } } } } } }
        rule.waitForIdle(); f = focused; rule.waitForIdle(); shot("share_$name") } finally { FireStill.test = null }
        println("GAMMA share $name columns $seen card ${at("card")}")
        if (columns != null) assertEquals("$name: in a row", columns, seen)
        val c = at("card"); val r = rule.onRoot().getUnclippedBoundsInRoot(); assertTrue("$name: on the screen", c.left >= 0.dp && c.right <= r.right && c.top >= 0.dp && c.bottom <= r.bottom)
        val high = (0..minOf(seen - 1, n)).map { at("t$it").let { b -> b.bottom - b.top } }.toSet(); assertEquals("$name: all equally high $high", 1, high.size)
        val t = at("t$focused"); assertTrue("$name: the focus is in view: $t in $c", t.top >= c.top && t.bottom <= c.bottom)
        rule.onNodeWithTag("t$focused").performTouchInput { click() }; assertEquals(focused + 1, taps)
    }
    private val longName = "Screenshot_2026-12-31-23-59-58-and-a-very-long-name-that-goes-on-and-on-until-nobody-reads-it-any-more-112403.png"
    @Test fun shareWide() = share("wide", 12, columns = 5)
    @Test fun shareLight() = share("light", 9, 3, mode = FireMode.Light)
    @Test fun shareAmoled() = share("amoled", 7, 1, mode = FireMode.Amoled)
    @Test fun shareGlass() = share("glass", 7, 1, glass = true)
    @Test fun shareNone() = share("only_android", 0)
    @Test fun shareOne() = share("one", 1, 1)
    @Test fun shareEnd() = share("end", 40, 40)
    @Test fun shareMiddle() = share("middle", 40, 17)
    @Test fun shareLong() = share("long", 16, 15, longName)
    @Test fun shareLoading() = share("loading", 7, loading = true)
    @Test @Config(qualifiers = FOUR) fun share43() = share("43", 12, 5, columns = 4)
    @Test @Config(qualifiers = SQUARE) fun shareSquare() = share("square", 12, 4, longName, columns = 4)
    @Test @Config(qualifiers = UP) fun shareUp() = share("up", 12, 4, longName, columns = 3)
    @Test @Config(qualifiers = SIDE) fun shareSide() = share("side", 12, 6, columns = 5)
    @Test @Config(qualifiers = TINY) fun shareTiny() = share("tiny", 12, 9, longName)
    @Test @Config(qualifiers = THIN, fontScale = 1.3f) fun shareThin() = share("thin_large", 12, 12)
    @Test @Config(qualifiers = WIDE, fontScale = 1.3f) fun shareLarge() = share("large", 12, 7)

    @Test fun quickParts() { var l = 0; rule.setContent { EmberFireType { val p = pal(); Column(Modifier.background(p.bg).padding(20.dp).width(360.dp), Arrangement.spacedBy(12.dp)) {
        FireQuickTabs(listOf(FireIcons.settings, FireIcons.image, FireIcons.star), listOf("a", "b", "c"), 1, p, onL1 = { l++ }, onR1 = { l += 10 }, onTab = { l += 100 }); FireQuickTabs(listOf(FireIcons.settings, FireIcons.image), listOf("d", "e"), 0, p, keys = false)
        FireMediaCard("Lo-fi beats", "Music", false, p) { } } } }; rule.waitForIdle(); shot("quick"); rule.onNodeWithText("L1", useUnmergedTree = true).performTouchInput { click() }; rule.onNodeWithText("R1", useUnmergedTree = true).performTouchInput { click() }; rule.onNodeWithContentDescription("c").performTouchInput { click() }; assertEquals(111, l) }

    // ---- both menus, on one line above the bar that stays

    private val some = listOf("Play", "Favorite", "How it plays", "Artwork and details", "Description", "Reset times played", "Hide this game")
    private fun menus(name: String, x: Boolean, rows: Int, item: androidx.compose.ui.geometry.Rect?, mode: FireMode = FireMode.Dark) { var places = emptyMap<String, androidx.compose.ui.geometry.Rect>()
        val p = pal(mode); var up by mutableStateOf(false); var opener: DpRect? = null
        rule.setContent { EmberFireType { CompositionLocalProvider(LocalFireBand provides false) { Box(Modifier.fillMaxSize()) {
            FireBackdrop(p) { Column(Modifier.fillMaxSize()) { FireHeader(right = { FireStatus("16:48", 82, p) }) { FireScreenTitle("Library", p, animate = false) }
                Row(Modifier.weight(1f).padding(horizontal = 28.dp), Arrangement.spacedBy(16.dp)) { repeat(5) { Box(Modifier.weight(1f).height(170.dp).background(listOf(Color(0xFF3A2050), Color(0xFF1F4038), Color(0xFF6A3018), Color(0xFF20304A), Color(0xFF5A2038))[it], androidx.compose.foundation.shape.RoundedCornerShape(14.dp))) } }
                FireBottomBar(p, games.map { (k, w) -> FireHint(k, w) }, side = if (LocalNarrow()) 16.dp else 28.dp, work = work(p, 0.43f), workRoom = true, item = { h -> FireHintItem(h, p, Modifier.testTag("h${h.key}")) }) { FireBarButton("Apps", FireIcons.appsStack, p, false, animate = false) } } }
            if (up) { val b = with(rule.density) { opener?.let { androidx.compose.ui.geometry.Rect(it.left.toPx(), it.top.toPx(), it.right.toPx() + 10.dp.toPx(), it.bottom.toPx()) } }
                FireMenuScrim(p, b, b?.let { androidx.compose.ui.geometry.Rect(it.left, it.top, it.left + with(rule.density) { (if (x) 40.dp else 48.dp).toPx() }, it.bottom) })
                val list: @Composable ColumnScope.() -> Unit = { FireMenuRows(rows) { i -> BoxWithConstraints { FireRow(some[i % some.size], p, i == 0, icon = FireIcons.play, animate = false) } } }
                if (!x) FireMenuPanel("Menu", p, Modifier.align(Alignment.BottomEnd).padding(top = FireSpec.HEADER - FireSpec.EDGE, bottom = FireMenuSpec.LOW - FireSpec.EDGE, end = 28.dp - FireSpec.EDGE).testTag("menu"), animate = false) { list() }
                else androidx.compose.ui.layout.Layout({ FirePopupMenu(p, Modifier.testTag("menu"), animate = false) { BasicText("EarthBound", Modifier.padding(16.dp, 8.dp), style = fireTitle(FireType.MENU_TITLE, p.text)); list() } }) { m, c ->
                    val low = c.maxHeight - FireMenuSpec.LOW.roundToPx(); val e = FireSpec.EDGE.roundToPx(); val q = m[0].measure(Constraints(maxWidth = c.maxWidth, maxHeight = low - FireSpec.HEADER.roundToPx()))
                    val o = firePopupPlace(item?.let { androidx.compose.ui.geometry.Rect(it.left * density, it.top * density, it.right * density, it.bottom * density) }, androidx.compose.ui.geometry.Size(q.width.toFloat(), q.height.toFloat()), androidx.compose.ui.geometry.Rect(e.toFloat(), FireSpec.HEADER.toPx(), (c.maxWidth - e).toFloat(), low.toFloat()), e.toFloat()); layout(c.maxWidth, c.maxHeight) { q.place(o.x.toInt(), o.y.toInt()) } } }
        } } } }
        rule.waitForIdle(); opener = (if (x) "hX" else "hStart").let { if (shown(it)) bounds(it) else null }; up = true; rule.waitForIdle(); shot("menu_$name")
        val m = at("menu"); val h = rule.onRoot().getUnclippedBoundsInRoot().bottom
        val low = if (x) m.bottom else m.bottom - FireSpec.EDGE
        println("GAMMA menu $name $m of $h"); assertEquals("$name: the lower edge", (h - FireMenuSpec.LOW).value, low.value, 1f); assertTrue("$name: below the header: ${m.top}", m.top >= FireSpec.HEADER - FireSpec.EDGE - 1.dp) }
    private val cover = androidx.compose.ui.geometry.Rect(350f, 56f, 496f, 226f)
    @Test fun menuStart() = menus("start", false, 5, null)
    @Test fun menuX() = menus("x", true, 7, cover)
    @Test fun menuXShort() = menus("x_short", true, 3, cover)
    @Test fun menuXLight() = menus("x_light", true, 7, cover, FireMode.Light)
    @Test @Config(qualifiers = SQUARE) fun menuXSquare() = menus("x_square", true, 7, androidx.compose.ui.geometry.Rect(16f, 60f, 464f, 110f))
    @Test @Config(qualifiers = TINY) fun menuXTiny() = menus("x_tiny", true, 7, null)
}
