package app.hearth.ember.firelight

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Firelight kit, part 10 of 25: the on-screen keys of search in Hearth, Cauldron and Wildfire. Same file in all four
// apps, see FireSpec.kt. The keys only draw; each app keeps its own key handling and focus (Hearth's: X deletes,
// Y types a space, L1 shifts, Select clears).

object FireKeys {
    /** A full QWERTY: letters, digits and every symbol, each with its shifted partner. Hearth's rows. */
    val PLAIN = listOf("1234567890", "qwertyuiop", "asdfghjkl;", "zxcvbnm,./", "-=[]\\'`")
    val SHIFTED = listOf("!@#$%^&*()", "QWERTYUIOP", "ASDFGHJKL:", "ZXCVBNM<>?", "_+{}|\"~")

    /** Key size and gap from 800 wide; below that, the small ones (the Retroid Classic and 4:3 handhelds). */
    val KEY = 33.dp
    val GAP = 3.dp
    val KEY_SMALL = 30.dp
    val GAP_SMALL = 2.dp
    val RADIUS = 8.dp
}

/** One key. [width] for the wide ones (Space, Delete, Shift). Dense focus. */
@Composable
fun FireKey(
    label: String,
    pal: FirePal,
    focused: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = FireKeys.KEY,
    width: Dp = size,
    lit: Boolean = false,
    animate: Boolean = true,
    onTap: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(FireKeys.RADIUS)
    val fill = when {
        focused -> pal.focusFill
        lit -> pal.accent
        else -> pal.solid.copy(alpha = 0.72f)
    }
    val fg = when {
        focused -> pal.onFocus
        lit -> pal.onAccent
        else -> pal.text
    }
    Box(
        modifier
            .fireFocus(focused, FireFocusKind.Dense, FireKeys.RADIUS, pal, animate)
            .size(width, size)
            .clip(shape)
            .background(fill, shape)
            .then(if (focused || lit) Modifier else Modifier.border(1.dp, pal.line, shape))
            .fireTap(label, onTap),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(label, style = fireText(if (label.length > 1) FireType.SMALL else FireType.ROW, fg, FontWeight.SemiBold), maxLines = 1)
    }
}
