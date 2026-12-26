package app.hearth.ember.firelight

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

// Firelight kit, part 12 of 26: loading, downloads, messages, empty and error screens. Same file in all five apps, see FireSpec.kt.

object FireMessageSpec {
    /** How long a message stays. One at a time: a new one replaces the old. A message never takes focus. */
    const val SHOW_MS = 3000L
    /** Space between a message and the hint bar. */
    val ABOVE_BAR = FireSpec.EDGE
    val HEIGHT = 44.dp
}

/**
 * The loading line under the header, 3 high. With a known [progress] (0 to 1) it fills that far; without one it moves
 * across with animations on, and stands still at full width with them off. No spinners anywhere.
 */
@Composable
fun FireLoadingLine(pal: FirePal, modifier: Modifier = Modifier, progress: Float? = null, animate: Boolean = true) {
    val moving = progress == null && animate
    val x = if (moving) {
        rememberInfiniteTransition(label = "fireLoading").animateFloat(
            -0.4f, 1f, infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart), label = "fireLoadingX",
        ).value
    } else {
        0f
    }
    Canvas(modifier.fillMaxWidth().height(3.dp)) {
        val w = size.width
        val h = size.height
        when {
            progress != null -> drawRect(pal.accent, size = Size(w * progress.coerceIn(0f, 1f), h))
            moving -> drawRect(pal.accent, topLeft = Offset(w * x, 0f), size = Size(w * 0.4f, h))
            else -> drawRect(pal.accent.copy(alpha = 0.6f), size = Size(w, h))
        }
    }
}

/** A download that runs: how far it is, 0 to 1, or null while its size is not known. For [FireSettingRow]. */
data class FireDownload(val progress: Float?)

/** How far a download is, in words: "52%", without a space; nothing while the size is not known. "100%" only when it is all there. */
fun fireDownloadPercent(progress: Float?): String = if (progress == null) "" else "${(progress.coerceIn(0f, 1f) * 100f + 0.01f).toInt()}%"

/**
 * A download that runs, the same in every app: [text] (its name and the line under it) at the left, the percentage at the
 * right, and under both the bar, 4 high, filled as far as it is. While the size is not known ([progress] null) there is no
 * number and the bar's light moves across; without animations it stands still. It is the inside of a row: the row brings
 * its own focus, fill and padding, and an icon or ember in front of it.
 */
@Composable
fun FireDownloading(progress: Float?, pal: FirePal, focused: Boolean, modifier: Modifier = Modifier, animate: Boolean = true, text: @Composable () -> Unit) {
    val track = fireInk(focused, pal.onFocusSub.copy(alpha = 0.25f), pal.text.copy(alpha = 0.14f), animate)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { text() }
            if (progress != null) {
                BasicText(
                    fireDownloadPercent(progress), Modifier.widthIn(min = 40.dp),
                    style = fireText(FireType.BODY, fireInk(focused, pal.onFocusSub, pal.sub, animate), FontWeight.SemiBold).copy(textAlign = TextAlign.End), maxLines = 1,
                )
            }
        }
        if (progress != null) FireBarTrack(progress, pal, track, height = 4.dp)
        // as high as the filled one: the height set here wins over the line's own 3
        else FireLoadingLine(pal, Modifier.height(4.dp).clip(RoundedCornerShape(50)).background(track), animate = animate)
    }
}

/** A message at the bottom: one line on a solid pill. [ok]: a lit ember for done, a coal for failed, null for neither. */
@Composable
fun FireMessage(text: String, pal: FirePal, modifier: Modifier = Modifier, ok: Boolean? = true) {
    Row(
        modifier
            .height(FireMessageSpec.HEIGHT)
            .fireSolid(pal, RoundedCornerShape(50))
            .semantics { liveRegion = LiveRegionMode.Polite }
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (ok != null) FireEmberDot(ok, pal)
        BasicText(text, style = fireText(FireType.BODY, pal.text), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * A message that stands out, for a step the person has to finish themselves ("Press B again to close Cauldron"): one
 * line on the solid pill, with the accent ring and the focus glow round it, and [key] drawn inside the text as the hint
 * bar's light key in its compact size, between [before] and [after]. On touch the app passes no [key] and the words
 * alone ("Swipe back again to close Cauldron"). It never takes focus; the app shows it 12 above the hint bar and takes it
 * away after its time (3 seconds for closing). Leave FireSpec.REACH of room round it for the glow.
 */
@Composable
fun FireKeyMessage(before: String, pal: FirePal, modifier: Modifier = Modifier, key: String? = null, after: String = "") {
    val shape = RoundedCornerShape(50)
    Row(
        modifier
            .height(FireMessageSpec.HEIGHT)
            .fireFocus(true, FireFocusKind.Grow, FireMessageSpec.HEIGHT / 2, pal, animate = false)
            .fireSolid(pal, shape)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (before.isNotEmpty()) BasicText(before, style = fireText(FireType.BODY, pal.text), maxLines = 1)
        if (key != null) FireHintKey(key, pal, size = FireSpec.HINT_KEY_COMPACT)
        if (after.isNotEmpty()) BasicText(after, style = fireText(FireType.BODY, pal.text), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** The coal of an error screen. */
@Composable
fun FireCoal(pal: FirePal, modifier: Modifier = Modifier) = FireEmberDot(false, pal, modifier, size = 22.dp)

/**
 * An empty or error screen, centred: [mark] (the app's logo in FirePal.markDim at 0.45, or [FireCoal] for an error),
 * a serif title, one sentence, and the button that fixes it. The first button takes focus; the app sets it.
 * An error shows its raw message only behind a Details button, never here.
 */
@Composable
fun FireStateScreen(
    title: String,
    text: String,
    pal: FirePal,
    modifier: Modifier = Modifier,
    mark: @Composable () -> Unit,
    buttons: @Composable RowScope.() -> Unit,
) {
    Box(modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = FireSpec.EDGE), contentAlignment = Alignment.Center) {
        Column(Modifier.widthIn(max = 560.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            mark()
            Spacer(Modifier.height(20.dp))
            BasicText(title, style = fireTitle(FireType.STATE_TITLE, pal.text).copy(textAlign = TextAlign.Center), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(10.dp))
            BasicText(text, style = fireText(FireType.ROW, pal.sub).copy(textAlign = TextAlign.Center))
            Spacer(Modifier.height(28.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP), verticalAlignment = Alignment.CenterVertically, content = buttons)
        }
    }
}

/** The app's logo, dimmed, for empty screens and whole-screen loading. */
@Composable
fun FireDimMark(app: FireApp, pal: FirePal, modifier: Modifier = Modifier) {
    Box(modifier.alpha(0.45f)) { FireMark(app, pal, 72.dp, label = null) }
}
