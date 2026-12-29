package app.hearth.ember

import app.hearth.ember.firelight.fireListFade
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/** The notices, then the licence, with three empty lines between them. The build copies both files from the repo into the app. */
private fun licenceTexts(ctx: Context): List<String> {
    fun read(name: String) = ctx.assets.open(name).bufferedReader().use { it.readText() }.trimEnd()
    return licenceParagraphs(read("NOTICE.md") + "\n\n\n\n" + read("LICENSE"))
}

/**
 * The licence texts, over the settings. The title and Close stay in place while the text scrolls, by touch or with
 * up and down. It looks the same in Hearth, Cauldron and Ember. The controller buttons arrive through SettingsActivity.licencesKey.
 */
@Composable
fun LicencesPopup(a: SettingsActivity) {
    val p = LocalPal.current
    val texts = remember { licenceTexts(a) }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val step = with(LocalDensity.current) { 96.dp.toPx() }
    val close = remember { FocusRequester() }
    BackHandler { a.licences = false }
    LaunchedEffect(a.licencesPress) { runCatching { close.requestFocus() } }
    val animate = app.hearth.ember.firelight.ember.LocalAnim.current
    DisposableEffect(step, animate) {
        a.licencesScroll = { dir, held ->
            scope.launch { if (held) list.scrollBy(dir * step / 2) else if (animate) list.animateScrollBy(dir * step) else list.scrollBy(dir * step) }
        }
        onDispose { a.licencesScroll = null }
    }
    val fp = app.hearth.ember.firelight.ember.LocalFire.current
    Box(Modifier.fillMaxSize()) {
        // the dimmed layer keeps touches away from the settings behind it; it is a box of its own, beside the card (see FireScrim)
        app.hearth.ember.firelight.FireScrim(fp, Modifier.pointerInput(Unit) { detectTapGestures { } })
        // Firelight's dialog for long texts: 640 wide, the text scrolling inside. Overlays stop above the hint bar (the guide's
        // first rule): from 12 under the screen's top to 12 above the bar
        app.hearth.ember.firelight.FireDialogCard(
            "Licences", fp, Modifier.align(Alignment.Center).padding(top = app.hearth.ember.firelight.FireSpec.EDGE, bottom = (if (LocalHintsShown.current) app.hearth.ember.firelight.FireSpec.BAR else 0.dp) + app.hearth.ember.firelight.FireSpec.EDGE).fillMaxHeight(),
            maxWidth = app.hearth.ember.firelight.FireDialogSpec.WIDE, buttonsTop = 16.dp,
            content = {
                // the space between two paragraphs is one empty line of the text
                LazyColumn(Modifier.weight(1f, fill = false).fillMaxWidth().fireListFade(list), list, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    items(texts) { T(it, Modifier.fillMaxWidth(), size = app.hearth.ember.firelight.FireType.SMALL, color = p.sub, lineHeight = 17.sp) }
                }
            },
        ) {
            Pill("Close", primary = true, focusRequester = close, back = true) { a.licences = false }
        }
    }
}
