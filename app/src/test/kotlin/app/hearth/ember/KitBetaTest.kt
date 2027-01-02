package app.hearth.ember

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
class KitBetaTest {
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
    private fun shot(name: String) = rule.onRoot().captureRoboImage("build/screens/beta_$name.png")
    private fun box(tag: String) = rule.onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot()
    private fun text(s: String): TextLayoutResult { val l = mutableListOf<TextLayoutResult>(); rule.onNodeWithText(s, useUnmergedTree = true).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(l); return l[0] }

    // ---- the accent

    @Test fun accentOnLight() {
        val hex = { c: Color -> "#%08X".format(c.toArgb()) }
        ACCENTS.forEach { (n, c) ->
            val own = fireAccent(FireMode.Light, c)
            println("BETA-ACCENT $n ${hex(c)} ${hex(own)} text ${hex(firePal(FireMode.Light, own).accentText)}")
            listOf(FireMode.Dark, FireMode.Amoled).forEach { m -> assertEquals(c, fireAccent(m, c)); assertEquals("$n stays on $m", firePal(m, c).accent, firePal(m, c).accentText) }
            val p = firePal(FireMode.Light, own)
            fun con(a: Color, b: Color): Float { val x = a.luminance() + 0.05f; val y = b.luminance() + 0.05f; return maxOf(x, y) / minOf(x, y) }
            assertTrue("$n can be read: ${con(p.accentText, p.bg)}", con(p.accentText, p.bg) >= 4.5f)
            // the palette itself never darkens: a colour that Hearth sent stays as it is
            if (n != "Flare") assertEquals(own, p.accent)
        }
        assertEquals(FireFlareLight, fireAccent(FireMode.Light, FireFlare))
        // sent by Hearth with 8 bits, it is still Flare
        assertEquals(FireFlareLight, firePal(FireMode.Light, Color(fireAccent(FireMode.Light, FireFlare).toArgb())).accent)
    }
    @Test fun caps() { rule.setContent { EmberFireType { Column(Modifier.background(pal(FireMode.Light).bg).padding(20.dp), Arrangement.spacedBy(10.dp)) {
        ACCENTS.chunked(3).forEach { r -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { r.forEach { (n, c) -> val p = pal(FireMode.Light, c); Column(Modifier.width(250.dp).background(p.bg).padding(10.dp), Arrangement.spacedBy(4.dp)) {
            BasicText("STEP 1 OF 4 $n".uppercase(), style = fireCaps(p.accentText)); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Box(Modifier.size(60.dp, 20.dp).background(p.accent)); FireEmberDot(true, p) } } } } } } } }; shot("caps") }

    // ---- Starting

    private fun starting(name: String, title: String) { rule.setContent { EmberFireType { FireStarting(FireApp.Cauldron, title, pal(FireMode.Light), loading = true, animate = false) } }; shot("starting_$name")
        val l = text(title); val n = rule.onNodeWithText(title, useUnmergedTree = true).getUnclippedBoundsInRoot(); val r = rule.onRoot().getUnclippedBoundsInRoot()
        assertEquals("in the middle", (r.right - r.left).value / 2, (n.left.value + n.right.value) / 2, 1f); assertTrue("clear of the edges", n.left >= 24.dp && n.right <= r.right - 24.dp)
        if (l.lineCount > 1) for (i in 0 until l.lineCount) assertEquals("line $i is centred", (r.right - r.left).value / 2, n.left.value + with(rule.density) { ((l.getLineLeft(i) + l.getLineRight(i)) / 2).toDp().value }, 1.5f) }
    private val long = "Dustline Rally: Championship Edition and the Long Road Home to the Sea"
    @Test fun startingShort() = starting("short", "Super Metroid")
    @Test fun startingLong() = starting("long", long)
    @Test @Config(qualifiers = UP) fun startingUp() = starting("up", long)
    @Test @Config(qualifiers = SQUARE) fun startingWord() = starting("word", "Unbreakablewordwithoutanyspacesatallinit")

    // ---- the menus

    /** A page of an app, with covers and words, so the glass has something behind it. */
    @Composable private fun Page(p: FirePal) = FireBackdrop(p) { Column(Modifier.fillMaxSize()) {
        FireHeader(side = 28.dp, right = { FireStatus("16:48", 82, p) }) { FireScreenTitle("Library", p, animate = false) }
        Column(Modifier.weight(1f).padding(horizontal = 28.dp), Arrangement.spacedBy(16.dp)) {
            listOf(0xFFD1568C, 0xFF3F7F8C, 0xFFC98A3C, 0xFFF4F0E8, 0xFF101010, 0xFF6E9A5B, 0xFF3344CC, 0xFFEE3322, 0xFF7744AA, 0xFF22AA66, 0xFFFFDD33, 0xFF553311).chunked(6).forEach { r ->
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(16.dp)) { r.forEachIndexed { i, c -> Column(Modifier.weight(1f).fillMaxHeight().background(Color(c), RoundedCornerShape(12.dp)).padding(10.dp), Arrangement.Bottom) { BasicText("Game $i", style = fireTitle(18.sp, Color.White)) } } } }
        }
        FireBottomBar(p, listOf(FireHint("A", "Open"), FireHint("X", "Options"), FireHint("Start", "Menu")), side = 28.dp)
    } }
    /** A page with a plain list in a panel, as Woodpile's folders. */
    @Composable private fun Files(p: FirePal) = FireBackdrop(p) { Column(Modifier.fillMaxSize()) {
        FireHeader(side = 28.dp, right = { FireStatus("16:48", 82, p) }) { FireScreenTitle("Downloads", p, animate = false) }
        Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 28.dp).fireGlass(p, RoundedCornerShape(24.dp)).padding(horizontal = 22.dp, vertical = 12.dp)) {
            listOf("Wallpapers" to "25 Dec", "Harbor at night.png" to "Today, 14:09", "Super Metroid.zip" to "Today, 12:00", "Manual G2.pdf" to "Today, 09:21", "Emulator 1.19.apk" to "Yesterday", "Speedrun.mp4" to "Yesterday", "Campfire.mp3" to "Yesterday").forEach { (n, t) ->
                Row(Modifier.weight(1f).fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) { BasicText(n, style = fireText(FireType.ROW, p.text)); BasicText(t, style = fireText(FireType.HINT, p.sub)) } } }
        FireBottomBar(p, listOf(FireHint("A", "Open"), FireHint("X", "Options"), FireHint("Start", "Menu")), side = 28.dp)
    } }
    private var files = false
    private val rows = listOf(Triple("Play", FireIcons.play, ""), Triple("Favorite", FireIcons.star, "Off"), Triple("How it plays", FireIcons.chip, "Snes9x"), Triple("Artwork and details", FireIcons.image, ""), Triple("Hide", FireIcons.close, ""))
    @Composable private fun ColumnScope.Rows(p: FirePal) = FireMenuRows(rows.size) { i -> val (l, icon, v) = rows[i]; FireRow(l, p, i == 0, icon = icon, animate = false, trailing = if (v.isEmpty()) null else ({ BasicText(v, style = fireText(FireType.HINT, if (i == 0) p.onFocusSub else p.sub)) })) }
    /** The page alone, as the still: drawn by the view that holds the menu, before the menu is there. */
    private fun menus(name: String, mode: FireMode, accent: Color = AMBER) {
        val p = pal(mode, accent); var open by mutableStateOf(false)
                rule.setContent { EmberFireType { CompositionLocalProvider(LocalFireBand provides false) { Box(Modifier.fillMaxSize()) { if (files) Files(p) else Page(p); if (open) {
            FireMenuScrim(p, null, null)
            FireMenuPanel("Menu", p, Modifier.align(Alignment.BottomEnd).padding(bottom = 56.dp).testTag("panel")) { Rows(p) }
            BoxWithConstraints(Modifier.fillMaxSize().padding(start = 12.dp, end = 12.dp, top = 68.dp, bottom = 68.dp)) {
                FirePopupMenu(p, Modifier.offset(16.dp, 0.dp).testTag("popup")) { BasicText("Super Metroid", Modifier.padding(start = 16.dp, top = 8.dp), style = fireTitle(FireType.MENU_TITLE, p.text)); BasicText("SNES · Played today", Modifier.padding(start = 16.dp, bottom = 8.dp), style = fireText(FireType.SMALL, p.sub)); Rows(p) }
            }
        } } } } }
        open = true; rule.waitForIdle(); shot("menus_$name")
    }
    @Test fun menusLight() = menus("light", FireMode.Light)
    @Test fun menusLightBlue() = menus("light_blue", FireMode.Light, Color(0xFF6AA9FF))
    @Test fun menusDark() = menus("dark", FireMode.Dark)
    @Test fun menusAmoled() = menus("amoled", FireMode.Amoled)
    @Test fun menusFlareLight() = menus("flare_light", FireMode.Light, FireFlare)
    @Test fun menusFlareDark() = menus("flare_dark", FireMode.Dark, FireFlare)
    @Test fun menusFilesFlare() { files = true; menus("files_flare", FireMode.Dark, FireFlare) }
    @Test fun menusFilesDark() { files = true; menus("files_dark", FireMode.Dark) }
    @Test fun menusFilesFlareLight() { files = true; menus("files_flare_light", FireMode.Light, FireFlare) }

    @Test fun popupPlace() {
        val room = Rect(12f, 68f, 818f, 399f); val menu = Size(300f, 280f)
        assertEquals("at its right", Offset(168f, 100f), firePopupPlace(Rect(40f, 100f, 148f, 240f), menu, room, 20f))
        assertEquals("at its left", Offset(380f, 100f), firePopupPlace(Rect(700f, 100f, 808f, 240f), menu, room, 20f))
        assertEquals("not below the room", 119f, firePopupPlace(Rect(40f, 300f, 148f, 390f), menu, room, 20f).y, 0.1f)
        assertEquals("no room at either side: the middle", Offset(50f, 68f + 65.5f), firePopupPlace(Rect(20f, 100f, 380f, 240f), menu, Rect(12f, 68f, 388f, 479f), 20f))
        assertEquals("nothing to stand beside", Offset(265f, 93.5f), firePopupPlace(null, menu, room, 20f))
        assertEquals("higher than the room: its top shows", 68f, firePopupPlace(null, Size(300f, 900f), room, 20f).y, 0.1f)
    }

    // ---- the preview of the theme

    private fun look(name: String, app: FireApp, theme: FireTheme, mode: FireMode = FireMode.Dark, accent: Color = AMBER) { val p = pal(mode, accent)
        rule.setContent { EmberFireType { CompositionLocalProvider(LocalFireBand provides false) { FireBackdrop(p) { FireSettingsPage(app, app.name, "Look and sound", fireSettingsTabs(emptyList()), 1, p, animate = false, about = { FireThemePanel(app, theme, accent, p, Modifier.testTag("panel")) }) {
            FireSettingGroup("Theme", p); FireTheme.entries.forEach { t -> FireSettingRow(t.word, p, t == theme, sub = t.sub, ember = t == FireTheme.Dark, animate = false) }
            FireSettingGroup("Sound and feel", p); FireSettingRow(FireSettingWords.SOUNDS, p, false, sub = FireSettingWords.SOUNDS_SUB); FireSettingRow(FireSettingWords.ANIMATIONS, p, false, sub = FireSettingWords.ANIMATIONS_SUB) } } } } }
        shot("look_$name"); val t = text(theme.about); assertFalse("the sentence is whole", t.hasVisualOverflow)
        val s = rule.onNodeWithText(theme.about, useUnmergedTree = true); val u = s.getUnclippedBoundsInRoot(); assertTrue("inside the panel", u.bottom <= box("panel").bottom - 16.dp); assertEquals("nothing of it is cut", (u.bottom - u.top).value, s.fetchSemanticsNode().boundsInRoot.height / rule.density.density, 1f) }
    @Test fun lookLight() = look("hearth_light", FireApp.Hearth, FireTheme.Light)
    @Test fun lookSystem() = look("cauldron_system", FireApp.Cauldron, FireTheme.System, FireMode.Light)
    @Test @Config(qualifiers = SIDE) fun lookLow() = look("low", FireApp.Woodpile, FireTheme.Amoled)
    @Test @Config(qualifiers = SIDE, fontScale = 1.3f) fun lookLowLarge() = look("low_large", FireApp.Roost, FireTheme.Dark)
    @Test @Config(fontScale = 1.3f) fun lookLarge() = look("large", FireApp.Skewer, FireTheme.Light)
    @Test @Config(qualifiers = "w840dp-h890dp-port-hdpi") fun pictures() = all("pictures", AMBER)
    @Test @Config(qualifiers = "w840dp-h890dp-port-hdpi") fun picturesBlue() = all("pictures_blue", Color(0xFF6AA9FF))
    @Test @Config(qualifiers = "w840dp-h890dp-port-hdpi") fun picturesFlare() = all("pictures_flare", FireFlare)
    private fun all(name: String, a: Color) { rule.setContent { EmberFireType { val p = pal(FireMode.Dark, a); Column(Modifier.fillMaxSize().background(p.bg).padding(14.dp), Arrangement.spacedBy(12.dp)) { FireApp.entries.forEach { app -> Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(14.dp)) { FireTheme.entries.forEach { Box(Modifier.weight(1f)) { FireThemePicture(app, it, a, p) } } } } } } }; shot(name) }

    // ---- small things

    @Test fun lockedTap() { var said = 0; var did = 0; rule.setContent { EmberFireType { val p = pal(FireMode.Dark); Column { FireSettingRow("Locked", p, false, Modifier.testTag("a"), sub = "Set in Hearth", locked = true, onTap = { did++ }, onLockedTap = { said++ }); FireSettingRow("Quiet", p, false, Modifier.testTag("b"), locked = true, onTap = { did++ }); FireSettingRow("Free", p, false, Modifier.testTag("c"), onTap = { did++ }, onLockedTap = { said++ }) } } }
        rule.onNodeWithTag("a").performTouchInput { click() }; rule.onNodeWithTag("b").performTouchInput { click() }; assertEquals(1, said); assertEquals(0, did); rule.onNodeWithTag("c").performTouchInput { click() }; assertEquals(1, said); assertEquals(1, did) }
    @Test fun tabsStayWhole() { val tabs = listOf("Favorites", "Recent", "SNES", "Game Boy Advance", "PlayStation", "Nintendo 64", "PSP").map { FireScrollTab(it, it, 12) }; var wide by mutableStateOf(520.dp); var on by mutableStateOf("PlayStation"); val st = androidx.compose.foundation.lazy.LazyListState()
        rule.setContent { EmberFireType { val p = pal(FireMode.Dark); Box(Modifier.background(p.bg).fillMaxSize().padding(20.dp)) { Box(Modifier.width(wide)) { FireScrollTabs(tabs, on, p, Modifier.testTag("row"), maxWidth = null, animate = false, state = st, item = { _, t, o -> FireScrollTabLabel(t, o, false, p, false, Modifier.testTag(t.id)) }) } } } }
        for (w in listOf(520.dp, 400.dp, 330.dp, 290.dp, 480.dp)) for (t in listOf("PlayStation", "SNES", "PSP", "Favorites")) { on = t; rule.waitForIdle(); wide = w; rule.waitForIdle(); wide = w - 60.dp; rule.waitForIdle()
            val u = box(t); val c = rule.onNodeWithTag(t, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot; println("BETA-TAB $t $w ${st.layoutInfo.viewportStartOffset} ${st.layoutInfo.viewportEndOffset} ${st.layoutInfo.visibleItemsInfo.map { it.key to (it.offset to it.size) }}"); assertEquals("$t whole at $w", (u.right - u.left).value, c.width / rule.density.density, 1f); if (t == "Favorites") assertFalse("at the very start, $w", st.canScrollBackward); if (t == "PSP") assertFalse("at the very end, $w", st.canScrollForward) }
        on = "Nintendo 64"; wide = 330.dp; rule.waitForIdle(); shot("tabs") }
    @Test fun tiles() { rule.setContent { EmberFireType { val p = pal(FireMode.Light); Row(Modifier.background(p.bg).padding(20.dp), Arrangement.spacedBy(24.dp)) { FireTile("PlayStation", "36 games", p, false, Modifier.size(140.dp, 110.dp), ember = true, animate = false); FireTile("PlayStation", "36 games", p, true, Modifier.size(140.dp, 110.dp), ember = true, animate = false, nameSize = 18.sp); FireContinueTile("Continue · SNES", "Super Metroid", "2 h ago", p, false, Modifier.size(260.dp, 130.dp), animate = false); Box(Modifier.size(60.dp)) { FireIcon(FireIcons.wildfire, p.text, size = 48.dp) } } } }; shot("tiles") }

    // ---- About this setting

    private val aboutText = "No internet access, and nothing you type is kept. Clipboard history, if you turn it on, stays in memory for an hour. Recent emoji stay on this device."
    private fun aboutPanel(high: Int, scale: Float, title: String, words: String, name: String?, button: Boolean = false): Pair<Boolean, Float> {
        var cut = false; FireAboutFit.cut = { _, _ -> cut = true }
        rule.setContent { EmberFireType { androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides Density(androidx.compose.ui.platform.LocalDensity.current.density, scale)) {
            val p = pal(FireMode.Dark); Box(Modifier.background(p.bg).padding(10.dp).height(high.dp)) { FireAboutPanel(title, words, p, Modifier.testTag("panel"), extra = if (button) ({ Box(Modifier.testTag("button").size(120.dp, 44.dp).background(p.accent)) }) else null) } } } }
        if (name != null) shot(name)
        FireAboutFit.cut = null
        val b = box("panel"); val t = rule.onNodeWithText(words, useUnmergedTree = true).getUnclippedBoundsInRoot()
        if (!cut) assertTrue("text inside: ${t.bottom} of ${b.bottom}", t.bottom <= b.bottom - 23.dp)
        if (button) assertTrue("button under the text", box("button").top >= t.bottom && box("button").bottom <= b.bottom - 23.dp)
        return cut to text(words).layoutInput.density.fontScale
    }
    @Test fun aboutNormal() { assertEquals(false to 1f, aboutPanel(349, 1f, "Private by design", aboutText, "about_normal")) }
    @Test fun aboutLarge() { val (cut, s) = aboutPanel(349, 1.3f, "Private by design", aboutText, "about_large"); println("BETA-ABOUT large $s"); assertFalse(cut); assertTrue(s in 1f..1.3f) }
    @Test fun aboutLargeShort() { assertEquals(false to 1.3f, aboutPanel(349, 1.3f, "Licences", "Everything this app is built with", "about_large_short")) }
    @Test fun aboutSmallest() { val r = aboutPanel(282, 1.3f, "Private by design", "Ember has no internet access and keeps nothing you type. Clipboard history stays in memory for an hour at most.", "about_smallest"); println("BETA-ABOUT smallest $r"); assertFalse(r.first) }
    @Test fun aboutTooLong() { assertTrue(aboutPanel(282, 1f, "Private by design", aboutText + " " + aboutText, null).first) }
    @Test fun aboutButton() { assertFalse(aboutPanel(349, 1.3f, "Notifications", "Ember has no internet access and keeps nothing you type.", "about_button", button = true).first) }
    /** The apps' own tests read the texts in this order and ask each whether it was cut. */
    @Test fun aboutOrder() {
        aboutPanel(282, 1f, "Private by design", aboutText + " " + aboutText, null, button = false)
        assertTrue(text(aboutText + " " + aboutText).didOverflowHeight)
    }
    @Test fun aboutOrderButton() {
        aboutPanel(349, 1f, "Notifications", "Short words.", null, button = true)
        val head = rule.onAllNodes(hasText("ABOUT THIS SETTING"), useUnmergedTree = true).fetchSemanticsNodes().single(); val all = head.parent!!.children
        assertEquals(listOf(0, 3), listOf(all.indexOfFirst { it.id == head.id }, all.indexOfFirst { androidx.compose.ui.semantics.SemanticsProperties.TestTag in it.config && it.config[androidx.compose.ui.semantics.SemanticsProperties.TestTag] == "button" }))
    }
    @Test fun aboutLongWord() { assertFalse(aboutPanel(349, 2f, "Notifications", "Short words.", "about_long_word").first); assertEquals(1, text("Notifications").lineCount) }

    @Test fun previewFits() {
        var scale by mutableStateOf(1f); var high by mutableStateOf(349); var theme by mutableStateOf(FireTheme.Light)
        rule.setContent { EmberFireType { androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides Density(androidx.compose.ui.platform.LocalDensity.current.density, scale)) {
            val p = pal(FireMode.Dark); Box(Modifier.background(p.bg).padding(10.dp).height(high.dp)) { FireThemePanel(FireApp.Ember, theme, AMBER, p, Modifier.testTag("panel")) } } } }
        val out = StringBuilder()
        for (h in listOf(349, 322, 282)) for (s in listOf(1f, 1.15f, 1.3f, 1.5f, 2f)) for (t in FireTheme.entries) {
            scale = s; high = h; theme = t; rule.waitForIdle()
            val head = text("PREVIEW \u00B7 " + t.word.uppercase()); val say = text(t.about)
            val b = rule.onNodeWithText(t.about, useUnmergedTree = true).getUnclippedBoundsInRoot().bottom; val pb = box("panel").bottom
if (head.getLineEnd(head.lineCount - 1, true) != head.layoutInput.text.length || head.didOverflowHeight || say.didOverflowHeight || b > pb - 17.dp || (s == 1f && head.lineCount != 1)) out.append("$h x$s ${t.word}: $b of $pb, lines ${head.lineCount}\n")
            if (h == 349 && s == 1.3f && t == FireTheme.System) shot("preview_large")
        }
        java.io.File("/tmp/preview.txt").writeText(out.toString().ifEmpty { "all fit" })
    }

    /** The first picture of a menu is already as high as it stays: it must not jump once its rows are measured. */
    private fun menuStands(count: Int, high: Int, second: Boolean, odd: Boolean = false): Pair<Float, Float> {
        rule.mainClock.autoAdvance = false
        val seen = mutableListOf<Float>()
        rule.setContent { EmberFireType { val p = pal(FireMode.Dark)
            Box(Modifier.size(600.dp, high.dp).background(p.bg), Alignment.BottomEnd) { FireMenuPanel("Menu", p, Modifier.testTag("menu").onGloballyPositionedY { seen += it }) {
                FireMenuRows(count) { r -> if (odd && r == 1) BoxWithConstraints { Box(Modifier.height(52.dp)) { BasicText("Row $r") } } else Column(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(8.dp)) { BasicText("Row $r"); if (second && r % 2 == 1) { BasicText("A second line"); BasicText("and a third") } } } } } } }
        rule.mainClock.advanceTimeByFrame(); val first = seen.first(); repeat(20) { rule.mainClock.advanceTimeByFrame() }; rule.mainClock.autoAdvance = true; rule.waitForIdle()
        println("BETA-MENU $count in $high: $seen"); return first to seen.last()
    }
    private fun Modifier.onGloballyPositionedY(f: (Float) -> Unit) = this.then(Modifier.onGloballyPositioned { f(it.size.height.toFloat()) })
    private fun stands(p: Pair<Float, Float>) = assertEquals("the menu moved", p.second, p.first, 0.5f)
    @Test fun menuLongStands() = stands(menuStands(9, 380, false))
    @Test fun menuSecondLinesStands() = stands(menuStands(9, 380, true))
    @Test fun menuShortStands() = stands(menuStands(3, 380, true))
    @Test fun menuLowStands() = stands(menuStands(12, 250, true))
    /** A row that can't tell its height beforehand must not break the menu. */
    @Test fun menuOddRowWorks() { val p = menuStands(9, 380, false, odd = true); assertTrue(p.second > 100f) }

    /** The list still goes to its very end, and its last row is whole there. */
    @Test fun menuScrollsToItsEnd() { val scroll = androidx.compose.foundation.ScrollState(0)
        rule.setContent { EmberFireType { val p = pal(FireMode.Dark); Box(Modifier.size(600.dp, 380.dp), Alignment.BottomEnd) { FireMenuPanel("Menu", p, Modifier.testTag("menu")) {
            FireMenuRows(9, scroll = scroll) { r -> Box(Modifier.testTag("row$r").fillMaxWidth().height(52.dp)) { BasicText("Row $r") } } } } } }
        rule.waitForIdle(); assertTrue(scroll.maxValue in 1..2000); rule.runOnIdle { kotlinx.coroutines.runBlocking { scroll.scrollTo(scroll.maxValue) } }; rule.waitForIdle()
        val m = box("menu"); val r = box("row8"); assertEquals("18 below the last row, and the menu 12 from the edge", (m.bottom - 30.dp).value, r.bottom.value, 1f); assertEquals(52f, (r.bottom - r.top).value, 1f); assertEquals(54f, (box("row8").top - box("row7").top).value, 1f) }

    // ---- beta: both menus are solid, in a window's colour

    @Test fun menusAreSolid() { val p = pal(FireMode.Light); rule.setContent { EmberFireType { Box(Modifier.fillMaxSize().background(Color.Red), Alignment.Center) { FirePopupMenu(p, Modifier.testTag("m")) { Box(Modifier.height(60.dp).fillMaxWidth()) } } } }
        rule.waitForIdle(); shot("solid"); val b = android.graphics.BitmapFactory.decodeFile("build/screens/beta_solid.png"); assertEquals(1f, p.solid.alpha, 0f); assertEquals(p.solid.toArgb(), b.getPixel(b.width / 2, b.height / 2)) }

    // ---- beta: the cards of the settings

    private val skewer = listOf(FireCardSpec(FireIcons.pad, "Game graphics", "Picture, speed"), FireCardSpec(FireIcons.chip, "Mods and cheats", "Import, order"), FireCardSpec(FireIcons.image, "Saves", "Players, amiibo"), FireCardSpec(FireIcons.home, "Hearth", "Folder, Match Hearth", mark = FireApp.Hearth))
    private val cauldron = listOf(FireCardSpec(FireIcons.image, "Library", "Folders, covers, order"), FireCardSpec(FireIcons.image, "Artwork", "Sources, accounts, keys"), FireCardSpec(FireIcons.play, "Playing", "Saves, picture, speed"), FireCardSpec(FireIcons.chip, "Cores and BIOS", "Cores, BIOS files"), FireCardSpec(FireIcons.home, "Hearth", "Folder, look, buttons", mark = FireApp.Hearth))
    private fun cards(name: String, app: FireApp, own: List<FireCardSpec>, mode: FireMode = FireMode.Light): Float {
        rule.setContent { EmberFireType { val p = pal(mode); FireBackdrop(p) { FireSettingsHome(app, app.name, own, p, 1, animate = false, headerRight = { FireStatus("16:48", 82, p) }, onBack = {}, cardModifier = { Modifier.testTag("card$it") }) } } }
        rule.waitForIdle(); shot("cards_$name"); val out = mutableListOf<String>()
        (own + FireSettingsBottomRow).forEachIndexed { i, c -> val b = box("card$i"); listOf(c.title, c.sub).forEach { w ->
            val n = rule.onNode(hasText(w) and hasAnyAncestor(hasTestTag("card$i")), useUnmergedTree = true); val t = n.getUnclippedBoundsInRoot(); val l = mutableListOf<TextLayoutResult>(); n.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(l)
            if (l[0].didOverflowHeight || l[0].isLineEllipsized(l[0].lineCount - 1) || t.bottom > b.bottom - 14.dp || t.right > b.right - 14.dp) out += "$w in $b: $t, lines ${l[0].lineCount}" } }
        println("BETA-CARDS $name ${box("card0").run { bottom - top }} $out"); assertTrue(out.toString(), out.isEmpty()); return box("card0").run { bottom - top }.value
    }
    @Test fun cardsWide() = assertEquals(138f, cards("wide", FireApp.Skewer, skewer), 0.7f)
    @Test fun cardsCauldron() = assertEquals(138f, cards("cauldron", FireApp.Cauldron, cauldron), 0.7f)
    @Test @Config(qualifiers = UP) fun cardsUp() = assertEquals(138f, cards("up", FireApp.Skewer, skewer), 0.7f)
    @Test @Config(qualifiers = UP) fun cardsUpCauldron() = assertEquals(138f, cards("up_cauldron", FireApp.Cauldron, cauldron), 0.7f)
    @Test @Config(qualifiers = CLASSIC) fun cardsClassic() = assertEquals(138f, cards("classic", FireApp.Skewer, skewer), 0.7f)
    @Test @Config(qualifiers = SQUARE) fun cardsSquare() = assertEquals(138f, cards("square", FireApp.Skewer, skewer), 0.7f)
    @Test @Config(qualifiers = UP, fontScale = 1.3f) fun cardsUpLarge() { assertTrue(cards("up_large", FireApp.Skewer, skewer) > 138f) }
    @Test @Config(qualifiers = UP, fontScale = 2f) fun cardsUpHuge() { cards("up_huge", FireApp.Cauldron, cauldron, FireMode.Dark) }
    @Test @Config(fontScale = 1.3f) fun cardsWideLarge() { cards("wide_large", FireApp.Skewer, skewer) }
    @Test @Config(qualifiers = SQUARE, fontScale = 1.3f) fun cardsSquareLarge() { cards("square_large", FireApp.Cauldron, cauldron, FireMode.Amoled) }
    @Test @Config(qualifiers = CLASSIC, fontScale = 1.3f) fun cardsClassicLarge() { cards("classic_large", FireApp.Cauldron, cauldron, FireMode.Dark) }

    // ---- beta: the first step of the setup on 4:3 and square

    private fun first(name: String, rows: Int, large: Boolean = false): Pair<Boolean, Int> { val scroll = androidx.compose.foundation.ScrollState(0)
        rule.setContent { EmberFireType { val p = pal(FireMode.Dark); FireBackdrop(p) {
            FireSetupFrame(FireApp.Cauldron, p, listOf("Welcome", "Games", "Artwork", "Done"), 0, "Welcome to Cauldron", true, false, text = "A few short steps, all changeable later in Settings.", animate = false, mark = { Box(Modifier.fillMaxSize().testTag("logo")) { FireMark(FireApp.Cauldron, p, FireSetupSpec.LOGO_COMPACT) } },
                content = { FireSetupRows(p, Modifier.weight(1f, fill = false).testTag("rows"), scroll) { listOf("Match Hearth" to "Theme, accent colour and sound volume come from Hearth", "Use Hearth's button layout" to "The same button confirms in both apps", "Connect Hearth's folder" to "Favorites, artwork keys and backups", "Confirm button" to "Press here, then press the button you use to confirm", "One more" to "So it can't fit").take(rows).forEachIndexed { i, (t, s) -> FireSettingRow(t, p, i == 0, sub = s, animate = false) } } },
                buttons = { FireWideButton("Next", p, false, main = true) }) } } }
        rule.waitForIdle(); shot("first_$name"); val there = rule.onNodeWithTag("logo", useUnmergedTree = true).isDisplayed(); println("BETA-FIRST $name logo $there scroll ${scroll.maxValue}"); return there to scroll.maxValue }
    @Test @Config(qualifiers = CLASSIC) fun firstShort() = assertEquals(true to 0, first("43_short", 2))
    @Test @Config(qualifiers = CLASSIC) fun firstFour() = assertEquals(false to 0, first("43_four", 4))
    @Test @Config(qualifiers = CLASSIC) fun firstFive() { val (l, s) = first("43_five", 5); assertFalse(l); assertTrue(s > 0) }
    @Test @Config(qualifiers = SQUARE) fun firstSquare() { assertFalse(first("square_four", 4).first) }
    @Test @Config(qualifiers = SQUARE) fun firstSquareShort() = assertEquals(true to 0, first("square_short", 1))
    @Test @Config(qualifiers = CLASSIC, fontScale = 1.3f) fun firstLarge() { assertFalse(first("43_large", 4).first) }
    @Test @Config(qualifiers = TINY) fun firstTiny() { first("tiny", 4) }

    // ---- beta: the sign for running work

    private fun sign(name: String, work: (FirePal) -> FireWorkNow?, mode: FireMode = FireMode.Dark, left: @Composable RowScope.(FirePal) -> Unit): Pair<Float, Float> { var on by mutableStateOf(false)
        rule.setContent { EmberFireType { val p = pal(mode); CompositionLocalProvider(LocalFireWork provides if (on) work(p) else null) { FireBackdrop(p) { Column(Modifier.fillMaxSize()) {
            FireHeader(side = if (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 640) 16.dp else 28.dp, right = { FireIconButton(FireIcons.search, "Search", p, false, Modifier.testTag("search")); if (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp > 450) FireStatus("16:48", 82, p) }) { Box(Modifier.testTag("left")) { Row { left(p) } } } } } } } }
        rule.waitForIdle(); val was = box("left"); val s = box("search"); on = true; rule.waitForIdle(); shot("sign_$name"); val now = box("left"); assertEquals("the search stays", s.left.value, box("search").left.value, 0.6f); assertEquals("the title begins where it did", was.left.value, now.left.value, 0.6f)
        val d = rule.onNode(hasContentDescription("Artwork", substring = true) or hasContentDescription("Looking", substring = true), useUnmergedTree = true).getUnclippedBoundsInRoot(); println("BETA-SIGN $name sign ${d.right - d.left}, left ${was.right - was.left} -> ${now.right - now.left}"); return (d.right - d.left).value to (was.right - was.left).value - (now.right - now.left).value }
    private val art = { p: FirePal -> FireWorkNow("Artwork 48 of 112", p, 48 / 112f, "Artwork 112 of 112", animate = false, onTap = {}) }
    private val look = { p: FirePal -> FireWorkNow("Looking for new games", p, animate = false) }
    @Test fun signHome() { val (w, lost) = sign("home", art) { p -> FireBrand(FireApp.Hearth, "Hearth", p) }; assertTrue(w > 120f); assertEquals(0f, lost, 0.6f) }
    @Test fun signSettings() { val (w, lost) = sign("settings", art, FireMode.Light) { p -> FireScreenTitle("Look and sound", p, sub = "Settings", onBack = {}, animate = false) }; assertTrue(w > 120f); assertEquals(0f, lost, 0.6f) }
    @Test fun signTabs() { val (w, _) = sign("tabs", art) { p -> FireTabs(listOf("Favorites", "Recent", "Game Boy Advance", "SNES", "PlayStation", "Nintendo 64", "Mega Drive").map { FireTab(it) }, 3, p, scrolls = true) }; assertTrue(w < 90f) }
    @Test @Config(qualifiers = CLASSIC) fun signClassic() { val (_, lost) = sign("43", art) { p -> FireScreenTitle("Accounts and controllers", p, sub = "Settings", onBack = {}, animate = false) }; println("BETA-LOST $lost") }
    @Test @Config(qualifiers = SQUARE) fun signSquare() { val (w, lost) = sign("square", art, FireMode.Amoled) { p -> FireScreenTitle("Look and sound", p, onBack = {}, animate = false) }; println("BETA-LOST square $lost $w") }
    /** The title is whole without the sign and not beside the percentage: then only the ember stands there. */
    @Test @Config(qualifiers = CLASSIC) fun signEmber() { val (w, lost) = sign("43_ember", art) { p -> FireScreenTitle("Library and covers", p, onBack = {}, animate = false, size = 36.sp) }; println("BETA-LOST ember $lost $w"); assertTrue(w < 30f); assertEquals(0f, lost, 0.6f) }
    @Test @Config(qualifiers = UP) fun signUp() { val (w, _) = sign("up", art) { p -> FireBrand(FireApp.Hearth, "Hearth", p) }; assertTrue(w < 90f) }
    @Test @Config(qualifiers = UP) fun signUpUnknown() { val (w, _) = sign("up_unknown", look) { p -> FireBrand(FireApp.Hearth, "Hearth", p) }; assertTrue(w < 30f) }
    @Test @Config(fontScale = 1.3f) fun signLarge() { val (_, lost) = sign("large", look) { p -> FireScreenTitle("Look and sound", p, sub = "Settings", onBack = {}, animate = false) }; assertTrue("only the word Settings goes", lost < 100f); assertEquals(false, text("Look and sound").isLineEllipsized(0)) }
    /** It counts up: the words change, nothing else moves, and the page's focus and state stay. */
    @Test fun signCounts() { var n by mutableStateOf(0); var made = 0
        rule.setContent { EmberFireType { val p = pal(FireMode.Dark); CompositionLocalProvider(LocalFireWork provides if (n == 0) null else FireWorkNow("Artwork $n of 112", p, n / 112f, "Artwork 112 of 112", animate = false)) { FireHeader(right = { FireStatus("16:48", 82, p) }) { remember { made++ }; FireBrand(FireApp.Hearth, "Hearth", p, Modifier.testTag("left")) } } } }
        val at = mutableSetOf<Float>(); for (k in listOf(1, 9, 10, 99, 100, 112)) { n = k; rule.waitForIdle(); val b = rule.onNodeWithContentDescription("Artwork $k of 112", useUnmergedTree = true).getUnclippedBoundsInRoot(); at += b.left.value }
        assertEquals("$at", 1, at.size); n = 0; rule.waitForIdle(); rule.onNodeWithContentDescription("Artwork", substring = true).assertDoesNotExist(); assertEquals("the title is never built anew", 1, made) }
    @Test fun signTap() { var t = 0; rule.setContent { EmberFireType { val p = pal(FireMode.Dark); CompositionLocalProvider(LocalFireWork provides FireWorkNow("Artwork 1 of 2", p, 0.5f, animate = false) { t++ }) { FireHeader(right = {}) { FireBrand(FireApp.Hearth, "Hearth", p) } } } }
        rule.onNodeWithContentDescription("Artwork 1 of 2", useUnmergedTree = true).performTouchInput { click() }; rule.waitForIdle(); assertEquals(1, t) }
}
