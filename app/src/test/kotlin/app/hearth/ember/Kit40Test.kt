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

private val AMBER40 = Color(0xFFFFB454)
private const val W0 = "w833dp-h469dp-land-hdpi"
private const val T0 = "w622dp-h467dp-land-hdpi"
private const val UP0 = "w411dp-h830dp-port-hdpi"

/** Only on the test branch: the new parts of kit 40, and the finished pictures of the apps with them. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = W0, application = android.app.Application::class)
class Kit40Test {
    @get:Rule(order = 0)
    val register = object : org.junit.rules.TestWatcher() {
        override fun starting(description: org.junit.runner.Description) {
            val app = org.robolectric.RuntimeEnvironment.getApplication()
            org.robolectric.Shadows.shadowOf(app.packageManager).addActivityIfNotPresent(android.content.ComponentName(app, androidx.activity.ComponentActivity::class.java))
        }
    }
    @get:Rule(order = 1) val rule = createComposeRule()

    private fun board(name: String, pal: FirePal = firePal(FireMode.Dark, AMBER40), content: @Composable BoxScope.(FirePal) -> Unit) {
        rule.setContent { EmberFireType { CompositionLocalProvider(LocalFireBand provides false) { FireBackdrop(pal) { content(pal) } } } }
        rule.waitForIdle(); rule.onRoot().captureRoboImage("build/screens/k40_$name.png")
    }
    private fun box(tag: String) = rule.onNodeWithTag(tag).getUnclippedBoundsInRoot()
    private fun hints(vararg h: Pair<String, String>) = fireInOrder(h.map { FireHint(it.first, it.second) })
    private val long = "Keep the clipboard history after the device was restarted"
    private val file = "Screenshot_2026-12-30_the_whole_long_evening_in_Lanternfall-112403.png"
    private fun lic(n: String, l: String, o: String) = FireLicence(n, l, o, (1..14).joinToString("\n\n") { "$it. Permission is hereby granted, free of charge, to any person who has a copy of this software, to use, copy and change it, as long as this notice stays with every copy." })
    private val all = listOf(lic("Hearth", "GPL 3.0", "Copyright \u00A9 2026 Paul Ghimboasa"), lic("AndroidX and Jetpack Compose", "Apache License 2.0", "The Android Open Source Project"), lic("Coil", "Apache License 2.0", "Coil Contributors"),
        lic("Fraunces", "SIL Open Font License 1.1", "Copyright 2020 The Fraunces Project Authors"), lic("Bluetooth icon from Lucide", "ISC License", "Lucide Icons and Contributors"), lic("Public Suffix List", "Mozilla Public License 2.0", "Included in OkHttp"))
    private val based = mapOf(FireApp.Cauldron to listOf("Based on Lemuroid by Filippo Scognamiglio and contributors, with LibretroDroid and the libretro cores."), FireApp.Skewer to listOf("Based on Peanuts Native 0.2.3 by igawa6, davdxpx and contributors.", "Menu by davdxpx, design by Rob\u2019s Retro Room"))
    private val what = mapOf(FireApp.Hearth to "A calm home screen for your games.", FireApp.Cauldron to "The emulator for Hearth.", FireApp.Skewer to "Switch games, running natively on Android.", FireApp.Ember to "A keyboard for controllers.", FireApp.Wildfire to "A browser for controllers.", FireApp.Woodpile to "Files, archives, music and videos.", FireApp.Roost to "A calm lockscreen for handhelds.")
    @Composable private fun About(app: FireApp, pal: FirePal) = FireAboutDialog(app, "0.3.0", what.getValue(app), pal, Modifier.testTag("about"), based[app].orEmpty()) { FireButton("Close", pal, true, Modifier.testTag("Close"), FireButtonStyle.Accent, animate = false) }

    /** System in every app: the same groups, and "About" with its three rows at the end. */
    @Composable private fun BoxScope.System(pal: FirePal, side: Int, tail: Boolean, focus: String = FireAboutWords.about(FireApp.Hearth)) {
        @Composable fun row(t: String, sub: String? = null, v: String? = null, on: Boolean? = null) = FireSettingRow(t, pal, t == focus, Modifier.testTag(t), sub = sub, animate = false) { if (on != null) FireSwitch(on, pal, onFocusFill = t == focus) else FireSettingValue(v ?: "", pal, t == focus, animate = false) }
        Column(Modifier.fillMaxSize()) { FireHeader(side = side.dp) { FireScreenTitle("System", pal, sub = "Settings", onBack = {}) }
            Column(Modifier.weight(1f).padding(horizontal = side.dp).padding(bottom = 12.dp).fillMaxWidth().fireGlass(pal, RoundedCornerShape(FireSpec.TILE_RADIUS)).padding(8.dp).clipToBounds()) {
                if (!tail) { FireSettingGroup("Updates", pal); row("Check for updates", "Version 0.3.0", "Up to date"); row("Check automatically", "At most once a day", on = true); row("Include pre-releases", "Test versions count too", on = false); row("What changed", "In version 0.3.0"); FireSettingGroup("Access", pal); row("All files access", "Needed to read your ROM folders", "Allowed") }
                else { FireSettingGroup("Help", pal); row("Show the tour", "The cards from the first start"); row("Run the setup again", "Your settings stay as they are"); FireSettingGroup("About", pal)
                    row(FireAboutWords.about(FireApp.Hearth), FireAboutWords.version("0.3.0")); row(FireAboutWords.SOURCE, "github.com/robsretroroom/hearth_frontend"); row(FireAboutWords.LICENCES, FireAboutWords.LICENCES_SUB) } }
            FireBottomBar(pal, hints("A" to "Select", "B" to "Back"), side = side.dp) } }

    @Test fun systemUpdates() = board("system_updates") { System(it, 28, false, "Check for updates") }
    @Test fun systemAbout() = board("system_about") { System(it, 28, true) }
    @Test @Config(qualifiers = UP0) fun systemAboutPhone() = board("system_about_phone") { System(it, 16, true) }

    private fun about(app: FireApp, name: String, h: Float) { board("about_$name") { pal -> System(pal, 28, true); FireScrim(pal); Box(Modifier.align(Alignment.Center)) { About(app, pal) } }
        val c = box("Close"); val card = box("about"); assertTrue("Close inside, $c in $card", c.bottom <= card.bottom && c.bottom.value <= h && card.top.value >= 0f) }
    @Test fun aboutHearth() = about(FireApp.Hearth, "hearth", 469f)
    @Test fun aboutSkewer() = about(FireApp.Skewer, "skewer", 469f)
    @Test fun aboutCauldron() = about(FireApp.Cauldron, "cauldron", 469f)
    @Test @Config(qualifiers = "w480dp-h320dp-land-hdpi") fun aboutLow() = about(FireApp.Skewer, "skewer_low", 320f)
    @Test @Config(qualifiers = "w360dp-h780dp-port-hdpi", fontScale = 1.3f) fun aboutPhone() = about(FireApp.Cauldron, "cauldron_phone", 780f)

    private fun licences(name: String, side: Int) = board("licences_$name") { pal -> FireLicences(FireApp.Hearth, all, 3, pal, side = side.dp, animate = false, rowModifier = { Modifier.testTag("l$it") }, onBack = {}, hints = if (fireScreenWidth() < FIRE_LICENCES_WIDE) hints("A" to "Open", "B" to "Back") else hints("L1/R1" to "Scroll", "B" to "Back")) }
    @Test fun licencesWide() { licences("wide", 28); rule.onNodeWithTag("l3").assertExists(); assertTrue(box("l3").right.value < 400f) }
    @Test @Config(qualifiers = T0) fun licences43() { licences("43", 16); assertTrue("the list has the whole width", box("l3").right.value > 580f) }
    @Test @Config(qualifiers = UP0) fun licencesPhone() { licences("phone", 16); assertTrue("the list has the whole width", box("l3").right.value > 380f) }
    @Test @Config(qualifiers = UP0) fun licencePagePhone() = board("licence_page_phone") { FireLicencePage(all[3], it, animate = false, onBack = {}) }
    @Test @Config(qualifiers = T0) fun licencePage43() = board("licence_page_43") { FireLicencePage(all[3], it, animate = false, onBack = {}) }

    /** A long name takes a second line on a narrow screen and is cut on a wide one, also in a narrow panel there. */
    @Composable private fun BoxScope.Rows(pal: FirePal, w: Int) = Column(Modifier.align(Alignment.Center).width(w.dp).fireGlass(pal, RoundedCornerShape(FireSpec.TILE_RADIUS)).padding(8.dp)) {
        FireSettingRow(long, pal, true, Modifier.testTag("long"), sub = "It stays in memory for an hour", animate = false) { FireSwitch(true, pal, onFocusFill = true) }
        FireSettingRow(long, pal, false, Modifier.testTag("plain"), animate = false) { FireSettingValue("Off", pal, false, animate = false) }
        FireSettingRow("Vibration", pal, false, Modifier.testTag("short"), sub = "On each key", animate = false) { FireSwitch(false, pal) } }
    private fun tall(tag: String) = box(tag).let { (it.bottom - it.top).value }
    @Test @Config(qualifiers = UP0) fun rowsPhone() { board("rows_phone") { Rows(it, 379) }; assertTrue("two lines, ${tall("long")}", tall("long") > tall("short") + 12f); assertTrue("two lines without a line under it, ${tall("plain")}", tall("plain") > 53f) }
    @Test fun rowsWide() { board("rows_wide") { Rows(it, 379) }; assertEquals("one line", tall("short"), tall("long"), 0.6f); assertEquals(52f, tall("plain"), 1f) }
    @Test fun rowsSimulated() { board("rows_simulated") { p -> CompositionLocalProvider(LocalFireWidth provides 411.dp) { Rows(p, 379) } }; assertTrue(tall("long") > tall("short") + 12f) }

    @Composable private fun BoxScope.Titles(pal: FirePal, side: Int) = Column(Modifier.fillMaxSize()) {
        FireHeader(side = side.dp, right = { FireStatus("14:34", 88, pal) }) { FireScreenTitle(file, pal, Modifier.weight(1f, false), onBack = {}, fileName = true) }
        FireHeader(side = side.dp, right = { FireStatus("14:34", 88, pal) }) { FireScreenTitle(file, pal, Modifier.weight(1f, false), onBack = {}) }
        FireHeader(side = side.dp, right = { FireStatus("14:34", 88, pal) }) { FireScreenTitle("Trip.mkv", pal, Modifier.weight(1f, false), sub = "Videos", onBack = {}, fileName = true) } }
    @Test fun titles() { board("titles") { Titles(it, 28) }; rule.onNodeWithContentDescription(file).assertExists() }
    @Test @Config(qualifiers = UP0) fun titlesPhone() = board("titles_phone") { Titles(it, 16) }
    @Test fun shortNames() {
        for (room in 6..60) { val s = fireShortName(file) { it.length <= room }; assertTrue("$room: $s", s.length <= room && s.endsWith(".png") && "\u2026" in s) }
        assertEquals("Trip.mkv", fireShortName("Trip.mkv") { true }); assertEquals("abc", fireShortName("abc") { false })
        val smile = "a\uD83D\uDE00".repeat(20) + ".png"; for (room in 8..30) { val s = fireShortName(smile) { it.length <= room }; assertTrue("no half sign in $s", s.indices.none { i -> s[i].isHighSurrogate() && (i == s.lastIndex || !s[i + 1].isLowSurrogate()) || s[i].isLowSurrogate() && (i == 0 || !s[i - 1].isHighSurrogate()) }) }
        assertTrue(fireShortName("no ending at all but a very long name") { it.length <= 12 }.contains("\u2026"))
    }

    private fun state(name: String, title: String, text: String, button: String, mark: @Composable (FirePal) -> Unit, pal: FirePal = firePal(FireMode.Dark, AMBER40)) = board("state_$name", pal) { p -> FireStateScreen(title, text, p, mark = { mark(p) }) { FireButton(button, p, true, style = FireButtonStyle.Accent, animate = false) } }
    @Test fun trash() = state("trash", "The trash is empty", "Deleted files stay here for 30 days.", "Back", { FireDimIcon(FireIcons.trash, it) })
    @Test fun trashLight() = state("trash_light", "The trash is empty", "Deleted files stay here for 30 days.", "Back", { FireDimIcon(FireIcons.trash, it) }, firePal(FireMode.Light, AMBER40))
    @Test fun video() = state("video", "This video can\u2019t be played", "Neither this device nor Woodpile knows its format.", "Open with", { FireDimIcon(FireIcons.video, it) })
    @Test fun crash() = state("crash", "Wildfire stopped", "Something went wrong. Nothing was sent anywhere.", "Continue", { FireDimMark(FireApp.Wildfire, it) })

    @Test fun icons() = board("icons") { pal -> Column(Modifier.align(Alignment.Center).width(420.dp), Arrangement.spacedBy(34.dp), Alignment.CenterHorizontally) {
        FireQuickTabs(listOf(FireIcons.switches, FireIcons.pad, FireIcons.appsWindow, FireIcons.pulse, FireIcons.bell, FireIcons.jump), listOf("Quick settings", "This game", "Running apps", "Activity", "Notifications", "Shortcuts"), 0, pal)
        Row(horizontalArrangement = Arrangement.spacedBy(44.dp)) { listOf(FireIcons.switches, FireIcons.pulse, FireIcons.jump).forEach { FireIcon(it, pal.text, size = 64.dp, stroke = 2f) } } } }
    @Test fun words() { assertEquals(40, FireSpec.VERSION); assertEquals("About Roost", FireAboutWords.about(FireApp.Roost)); assertEquals("Version 0.3.0", FireAboutWords.version("0.3.0")) }
}
