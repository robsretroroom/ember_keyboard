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

private val AMBER39 = Color(0xFFFFB454)
private const val W9 = "w833dp-h469dp-land-hdpi"
private const val T43 = "w622dp-h467dp-land-hdpi"
private const val UP9 = "w411dp-h830dp-port-hdpi"

/** Only on the test branch: the new parts of kit 39, and the finished pictures of the apps with them. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = W9, application = android.app.Application::class)
class Kit39Test {
    @get:Rule(order = 0)
    val register = object : org.junit.rules.TestWatcher() {
        override fun starting(description: org.junit.runner.Description) {
            val app = org.robolectric.RuntimeEnvironment.getApplication()
            org.robolectric.Shadows.shadowOf(app.packageManager).addActivityIfNotPresent(android.content.ComponentName(app, androidx.activity.ComponentActivity::class.java))
        }
    }
    @get:Rule(order = 1) val rule = createComposeRule()

    private fun board(name: String, pal: FirePal = firePal(FireMode.Dark, AMBER39), content: @Composable BoxScope.(FirePal) -> Unit) {
        rule.setContent { EmberFireType { CompositionLocalProvider(LocalFireBand provides false) { FireBackdrop(pal) { content(pal) } } } }
        rule.waitForIdle(); rule.onRoot().captureRoboImage("build/screens/k39_$name.png")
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

    @Composable private fun Setup(pal: FirePal, bar: Boolean, words: List<String> = listOf("Back", "Skip", "Next"), content: @Composable () -> Unit = { FireOptionCard("Dark", "The default", pal, true, Modifier.fillMaxWidth(), false) }) =
        FireSetupFrame(FireApp.Woodpile, pal, listOf("Welcome", "Files", "Look", "Done"), 1, "Make it yours", text = "You can change all of this later in Settings.", animate = false, bar = bar, compact = true, content = { content() },
            buttons = { words.forEach { FireButton(it, pal, false, Modifier.testTag(it).focusable(), style = if (it == words.last()) FireButtonStyle.Primary else FireButtonStyle.Glass) } })
    /** The same place in every step, whatever it holds, with and without hints; the focus stays. */
    private fun last(name: String, h: Float, keep: Boolean = true) {
        var bar by mutableStateOf(false); var long by mutableStateOf(false)
        rule.setContent { EmberFireType { val pal = firePal(FireMode.Dark, AMBER39); CompositionLocalProvider(LocalFireBand provides false) { FireBackdrop(pal) { Setup(pal, bar) { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { repeat(if (long) 3 else 1) { FireOptionCard("Dark", "The default", pal, it == 0, Modifier.fillMaxWidth(), false) } } } } } } }
        rule.onNodeWithTag("Next").requestFocus(); val at = box("Next"); val back = box("Back")
        assertTrue("in the last line, $at", at.top.value >= h - 56 && at.bottom.value <= h); assertEquals(24f, back.left.value, 0.6f)
        rule.onRoot().captureRoboImage("build/screens/k39_${name}_touch.png")
        long = true; rule.waitForIdle(); assertEquals("another step", at, box("Next"))
        bar = true; rule.waitForIdle(); assertEquals("with hints", at, box("Next")); if (keep) rule.onNodeWithTag("Next").assertIsFocused()
        rule.onRoot().captureRoboImage("build/screens/k39_$name.png")
    }
    @Test @Config(qualifiers = UP9) fun phone411() = last("setup_411", 830f)
    @Test @Config(qualifiers = "w360dp-h780dp-port-hdpi") fun phone360() = last("setup_360", 780f)
    @Test @Config(qualifiers = T43) fun four3() = last("setup_43", 467f)
    @Test @Config(qualifiers = "w360dp-h780dp-port-hdpi", fontScale = 1.3f) fun largest() { last("setup_360_large", 780f)
        listOf("Back", "Skip", "Next").forEach { val b = box(it); assertTrue("$it whole", (b.right - b.left).value > 60f && b.right.value <= 336.6f) } }
    /** With a keyboard open the frame only has what is above it. */
    @Test @Config(qualifiers = UP9) fun keyboard() { board("setup_keyboard") { pal -> Box(Modifier.fillMaxWidth().height(480.dp)) { Setup(pal, true) } }; assertTrue(box("Next").bottom.value <= 480f && box("Next").top.value >= 424f) }
    @Test fun stop() = board("stop") { pal -> Column(Modifier.align(Alignment.Center), Arrangement.spacedBy(20.dp)) { Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) { FireIcon(FireIcons.stop, pal.text, size = 96.dp, filled = true); FireIcon(FireIcons.stop, pal.text, size = 20.dp, filled = true); FireIcon(FireIcons.pause, pal.text, size = 20.dp) }
        Row(Modifier.background(pal.danger, RoundedCornerShape(16.dp)).padding(18.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { FireIcon(FireIcons.stop, pal.onDanger, filled = true); BasicText("Stop", style = fireText(FireType.ROW, pal.onDanger)) } } }
    @Test fun words() { assertEquals(39, FireSpec.VERSION); assertEquals("app.hearth.roost.CARD_SHOWS", FireGameCardSpec.SHOWS); assertEquals(5000L, FireGameCardSpec.WAIT_MS) }
}
