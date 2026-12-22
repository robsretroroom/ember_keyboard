package app.hearth.ember.firelight

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Firelight kit, part 24 of 24: the Starting screen of the handover from Hearth to Cauldron. Same file in all four
// apps, see FireSpec.kt. Hearth's and Cauldron's are laid out exactly the same on the same background, so when
// Cauldron opens nothing moves: only the logo changes, and Cauldron's loading line appears in the free room.

@Composable
fun FireStarting(app: FireApp, title: String, pal: FirePal, modifier: Modifier = Modifier, progress: Float? = null) {
    FireBackdrop(pal, modifier) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally) {
            FireMark(app, pal, 64.dp, label = null)
            BasicText("Starting", style = fireText(14f.spx(), pal.sub))
            BasicText(title, style = fireTitle(30.sp, pal.text), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Box(Modifier.height(24.dp), contentAlignment = Alignment.Center) {
                if (progress != null) FireBarTrack(progress, pal, pal.text.copy(alpha = 0.14f), Modifier.width(220.dp), height = 4.dp)
            }
        }
    }
}
