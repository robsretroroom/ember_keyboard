package app.hearth.ember.firelight

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

// Firelight kit, part 11 of 25: dialogs and the dimmed layer behind them. Same file in all four apps, see FireSpec.kt.
// A dialog is solid everywhere. Buttons go at the bottom right: Cancel first, then the main action (FireButtonStyle.Accent).
// B always cancels. Focus starts on the main action, and on Cancel when the action deletes something; the app sets it.

object FireDialogSpec {
    val MAX_WIDTH = 560.dp
    val PADDING = 28.dp
    val BUTTON_GAP = 12.dp
}

/**
 * The dimmed layer behind dialogs, menus and tours: dark on Dark and AMOLED, light on Light. [content] is laid out on
 * it, centred.
 *
 * Never put the click that closes a dialog or menu on this layer when the dialog or menu is inside it, nor on any box
 * around [FireDialogCard] or [FireMenuPanel]: both set a paneTitle, and Compose then crashes ("merge function called on
 * unmergeable property PaneTitle"). Put the clickable dimmed layer behind the panel as a box of its own:
 *
 *     Box(Modifier.fillMaxSize()) {
 *         FireScrim(pal, Modifier.clickable(onClick = close))   // its own box, nothing inside
 *         FireDialogCard(…, Modifier.align(Alignment.Center))   // beside it, not in it
 *     }
 */
@Composable
fun FireScrim(pal: FirePal, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit = {}) {
    Box(modifier.fillMaxSize().background(pal.scrim), contentAlignment = Alignment.Center, content = content)
}

/** The one dialog card. Pickers put FireRows in [content]; sliders and text fields go there too. */
@Composable
fun FireDialogCard(
    title: String,
    pal: FirePal,
    modifier: Modifier = Modifier,
    text: String? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null,
    buttons: @Composable RowScope.() -> Unit,
) {
    Column(
        modifier
            .padding(FireSpec.EDGE)
            .widthIn(max = FireDialogSpec.MAX_WIDTH)
            .fireSolid(pal, RoundedCornerShape(FireSpec.CARD_RADIUS))
            .semantics { paneTitle = title }
            .padding(FireDialogSpec.PADDING),
    ) {
        BasicText(title, style = fireTitle(FireType.DIALOG_TITLE, pal.text), maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (text != null) {
            Spacer(Modifier.height(10.dp))
            BasicText(text, style = fireText(FireType.BODY, pal.sub))
        }
        if (content != null) {
            Spacer(Modifier.height(16.dp))
            content()
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(FireDialogSpec.BUTTON_GAP, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
            content = buttons,
        )
    }
}
