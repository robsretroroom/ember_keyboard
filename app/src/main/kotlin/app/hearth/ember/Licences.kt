@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package app.hearth.ember

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.hearth.ember.firelight.*
import app.hearth.ember.firelight.ember.*
import kotlinx.coroutines.launch

/** The headings of the full texts in NOTICE.md, each on a line of its own. */
private const val APACHE = "APACHE LICENSE, VERSION 2.0"
private const val OFL = "SIL OPEN FONT LICENSE, VERSION 1.1"
private const val MIT = "MIT LICENSE"
private const val UNICODE = "UNICODE LICENSE"

/** The text under [heading] in the notices, up to the next heading. */
internal fun noticeText(notices: String, heading: String): String {
    val lines = notices.lines()
    val from = lines.indexOf(heading)
    require(from >= 0) { "$heading is not in NOTICE.md" }
    return lines.drop(from + 1).takeWhile { it !in listOf(APACHE, OFL, MIT, UNICODE) }.joinToString("\n").trim('\n')
}

/** A line made only of dashes or equals signs, with the empty lines around it. */
private val RULED_LINE = Regex("(?:[ \\t]*\\n)*^[ \\t]*(?:-{5,}|={5,})[ \\t]*$(?:\\n[ \\t]*$)*\\n?", RegexOption.MULTILINE)

/** A licence's text without its ruled lines: an empty line stands in their place. No word changes. */
internal fun withoutRuledLines(text: String): String = text.replace("\r\n", "\n").replace(RULED_LINE, "\n\n").trim('\n')

/**
 * Everything Ember is built with, Ember first: one row for each part, with its owner and full text. The texts are LICENSE and
 * NOTICE.md without their ruled lines (the kit joins the rest), which the build copies from the repo into the app; a new part goes into NOTICE.md and here (a test compares them).
 */
internal fun emberLicences(ctx: Context): List<FireLicence> {
    fun read(name: String) = ctx.assets.open(name).bufferedReader().use { it.readText() }
    val notices = read("NOTICE.md")
    val apache = noticeText(notices, APACHE)
    fun apache(name: String, owner: String) = FireLicence(name, "Apache License 2.0", owner, apache)
    return listOf(
        FireLicence("Ember", "GPL 3.0", "Copyright \u00A9 2026 Paul Ghimboasa", read("LICENSE")),
        apache("AndroidX and Jetpack Compose", "The Android Open Source Project"),
        apache("Kotlin", "JetBrains s.r.o. and contributors"),
        apache("kotlinx.coroutines", "JetBrains s.r.o. and contributors"),
        apache("JetBrains Annotations", "JetBrains s.r.o."),
        apache("Guava (ListenableFuture)", "The Guava Authors"),
        FireLicence("Fraunces", "SIL Open Font License 1.1", "Copyright 2020 The Fraunces Project Authors", noticeText(notices, OFL)),
        FireLicence("emoji-data", "MIT License", "Copyright \u00A9 2013 Cal Henderson", noticeText(notices, MIT)),
        FireLicence("Unicode data files", "Unicode License", "Copyright \u00A9 1991-2022 Unicode, Inc.", noticeText(notices, UNICODE)),
    ).map { FireLicence(it.name, it.licence, it.owner, withoutRuledLines(it.text)) }
}

/** Gives the activity the way to scroll [state] with the buttons, see [SettingsActivity.textScroll]. */
@Composable
private fun ScrollByButtons(a: SettingsActivity, state: ScrollState) {
    val scope = rememberCoroutineScope()
    val step = with(LocalDensity.current) { 96.dp.toPx() }
    val animate = LocalAnim.current
    DisposableEffect(state, step, animate) {
        val scroll: (Int, Boolean) -> Unit = { dir, held ->
            scope.launch { if (held) state.scrollBy(dir * step / 2) else if (animate) state.animateScrollBy(dir * step) else state.scrollBy(dir * step) }
        }
        a.textScroll = scroll
        onDispose { if (a.textScroll === scroll) a.textScroll = null }
    }
}

/** Scrolls a row of the kit's list into view while it has the focus, clear of the list's soft ends. */
private fun Modifier.showWhile(focused: Boolean): Modifier = composed {
    val req = remember { BringIntoViewRequester() }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val air = with(LocalDensity.current) { FireSpec.LIST_AIR.toPx() }
    LaunchedEffect(focused, size) {
        if (focused && size != IntSize.Zero) req.bringIntoView(Rect(0f, -air, size.width.toFloat(), size.height + air))
    }
    this.bringIntoViewRequester(req).onSizeChanged { size = it }
}

/**
 * The licences: the kit's page ([FireLicences]), below 760 wide with each text on a page of its own ([FireLicencePage]). The
 * buttons arrive through SettingsActivity.licencesKey, so the focus of the settings behind it stays on its row.
 */
@Composable
fun LicencesScreen(a: SettingsActivity) {
    val fp = LocalFire.current
    val animate = LocalAnim.current
    val bar = LocalHintsShown.current
    // read, so that a screen that is resized is drawn again
    val width = LocalConfiguration.current.screenWidthDp
    val narrow = a.licencesNarrow
    val side = if (width >= 600) 28.dp else 16.dp
    BackHandler { a.leaveLicences() }
    ScrollByButtons(a, a.licenceText)
    val scrolls = FireHint("L1/R1", "Scroll", 4) { a.textScroll?.invoke(1, false) }
    val back = FireHint(a.look.letter(Pad.BACK), "Back", 3) { a.tapBack() }
    fun confirm(what: String, tap: () -> Unit) = FireHint(a.look.letter(Pad.CONFIRM), what, 0, tap)
    val select = if (a.licenceBack) confirm("Select") { a.tapBack() } else null
    // it covers the settings, which stay behind it unseen: no touch gets through
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } }) {
        if (narrow && a.licenceOpen) FireLicencePage(
            a.licenceList[a.licence], fp, side = side, animate = animate, textScroll = a.licenceText, bar = bar,
            hints = inOrder(a.look, listOfNotNull(scrolls, select, back)), onBack = { a.tapBack() }, backFocused = a.licenceBack,
        ) else FireLicences(
            FireApp.Ember, a.licenceList, a.licence, fp, side = side, animate = animate, textScroll = a.licenceText, bar = bar, narrow = narrow,
            hints = inOrder(a.look, if (narrow) listOf(select ?: confirm("Open") { a.tapSound(FireSound.Select); a.openLicence() }, back) else listOfNotNull(scrolls, select, back)),
            onBack = { a.tapBack() }, backFocused = a.licenceBack,
            rowModifier = { i ->
                Modifier.showWhile(i == a.licence && !a.licenceBack).focusProperties { canFocus = false }
                    .clickable(interactionSource = null, indication = null) { a.tapSound(FireSound.Select); a.showLicence(i); if (narrow) a.openLicence() }
            },
        )
    }
}

/** The window behind "About Ember". Close has the focus; the buttons arrive through SettingsActivity.aboutKey. */
@Composable
fun AboutEmber(a: SettingsActivity) {
    val fp = LocalFire.current
    val scroll = rememberScrollState()
    BackHandler { a.about = false }
    ScrollByButtons(a, scroll)
    Box(Modifier.fillMaxSize()) {
        // the dimmed layer keeps touches away from the settings behind it; it ends above the bar, which holds the window's hints ([windowHints])
        FireScrim(fp, Modifier.padding(bottom = if (LocalHintsShown.current) FireSpec.BAR else 0.dp).pointerInput(Unit) { detectTapGestures { } })
        FireAboutDialog(
            FireApp.Ember, BuildConfig.VERSION_NAME, "A controller-first keyboard for Android handhelds.", fp,
            Modifier.align(Alignment.Center).padding(top = FireSpec.EDGE, bottom = (if (LocalHintsShown.current) FireSpec.BAR else 0.dp) + FireSpec.EDGE),
            scroll = scroll,
        ) {
            FireButton("Close", fp, true, Modifier.semantics(mergeDescendants = true) { }, animate = LocalAnim.current, height = 42.dp, onTap = { a.tapSound(FireSound.Back); a.about = false })
        }
    }
}
