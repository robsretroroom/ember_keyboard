package app.hearth.ember.firelight

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Firelight kit, part 24 of 26: the Starting screen of the handover from Hearth to Cauldron or Skewer. Same file in all five
// apps, see FireSpec.kt. Hearth's and Cauldron's are laid out exactly the same on the same background, so when
// Cauldron opens nothing moves: only the logo changes, and Cauldron's loading line appears in the free room.
// Cauldron passes its moving logo as [mark] (Hearth's flame at first, then its pot). [loading] true shows the line with a
// moving light and no fill level (FireLoadingLine), for when nobody knows how far loading is; [progress] fills it to a
// known amount instead. Neither: no line (Hearth's side).
// Skewer opens on Hearth's picture too ([FireApp.Hearth], no line), then its own start screen grows out of it.

@Composable
fun FireStarting(app: FireApp, title: String, pal: FirePal, modifier: Modifier = Modifier, progress: Float? = null, mark: (@Composable () -> Unit)? = null, loading: Boolean = false, animate: Boolean = true) {
    FireBackdrop(pal, modifier) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally) {
            // an app's own moving logo takes exactly the same room, so the words stay where they are; it may draw beyond it
            Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) { if (mark != null) mark() else FireMark(app, pal, 64.dp, label = null) }
            BasicText("Starting", style = fireText(14f.spx(), pal.sub))
            BasicText(title, style = fireTitle(30.sp, pal.text), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Box(Modifier.height(24.dp), contentAlignment = Alignment.Center) {
                if (progress != null) FireBarTrack(progress, pal, pal.text.copy(alpha = 0.14f), Modifier.width(220.dp), height = 4.dp)
                else if (loading) FireLoadingLine(pal, Modifier.width(220.dp), animate = animate)
            }
        }
    }
}
