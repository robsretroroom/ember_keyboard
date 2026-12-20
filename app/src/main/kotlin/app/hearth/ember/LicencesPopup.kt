package app.hearth.ember

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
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
    DisposableEffect(step) {
        a.licencesScroll = { dir, held ->
            scope.launch { if (held) list.scrollBy(dir * step / 2) else list.animateScrollBy(dir * step) }
        }
        onDispose { a.licencesScroll = null }
    }
    BoxWithConstraints(
        // the dark layer keeps touches away from the settings behind it
        Modifier.fillMaxSize().background(Color(0xB3000000)).pointerInput(Unit) { detectTapGestures { } }.padding(horizontal = 12.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        // the full height on a wide screen, a little less on an upright one
        val tall = if (maxHeight > maxWidth) 0.8f else 1f
        Column(
            Modifier.widthIn(max = 644.dp).fillMaxWidth().fillMaxHeight(tall)
                .shadow(12.dp, RoundedCornerShape(20.dp)).clip(RoundedCornerShape(20.dp)).background(p.surface)
                .padding(20.dp),
        ) {
            T("Licences", size = 22.sp, weight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            // the space between two paragraphs is one empty line of the text
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), list, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                items(texts) { T(it, Modifier.fillMaxWidth(), size = 13.sp, color = p.sub, lineHeight = 16.sp) }
            }
            Spacer(Modifier.height(12.dp))
            Pill("Close", primary = true, focusRequester = close) { a.licences = false }
        }
    }
}
