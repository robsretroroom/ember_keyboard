package app.hearth.ember.firelight

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Firelight kit, part 13 of 25: the Start menu panel and the small menu next to an item. Same file in all four apps,
// see FireSpec.kt. Both only draw: what is in them, when they open (long-press, Options, Start) and where focus goes
// stay each app's own. Put FireRows in them.

object FireMenuSpec {
    val PANEL_WIDTH = 360.dp
    val POPUP_WIDTH = 300.dp
}

/**
 * The Start menu: a panel on the right, below the header, FireSpec.EDGE from it. It ends right below its last entry;
 * only a menu too long for the space between the header and the hint bar fills that space. Place it at the top end
 * (Alignment.TopEnd) of that space. Glass over the app's own screens; [overContent] true (over a game or a web page)
 * makes it solid.
 *
 * It sets a paneTitle: never put the click that closes the menu on this panel or on a box around it. The dimmed
 * layer that closes it is a box of its own behind the panel (see [FireScrim]).
 */
@Composable
fun FireMenuPanel(title: String?, pal: FirePal, modifier: Modifier = Modifier, overContent: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(FireSpec.TILE_RADIUS)
    Column(
        modifier
            .padding(FireSpec.EDGE)
            .width(FireMenuSpec.PANEL_WIDTH)
            // as high as its entries; the space it is given caps it, so a long menu fills that space and no more
            .wrapContentHeight(Alignment.Top, unbounded = false)
            // over the app's own screens a dark glass, opaque enough that the tiles behind do not show through
            .then(if (overContent || pal.mode == FireMode.Amoled) Modifier.fireSolid(pal, shape) else Modifier.background(pal.tint(if (pal.isDark) androidx.compose.ui.graphics.Color(0xF21E0F09) else androidx.compose.ui.graphics.Color(0xF5FBF4EC)), shape).border(1.dp, pal.line, shape))
            .semantics { if (title != null) paneTitle = title }
            .padding(horizontal = 12.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (title != null) BasicText(title, Modifier.padding(start = 16.dp, top = 4.dp, bottom = 12.dp), style = fireTitle(22.sp, pal.text))
        content()
    }
}

/** The small menu next to an item: always solid, list rows, focus on the first row (the app sets it). */
@Composable
fun FirePopupMenu(pal: FirePal, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .width(FireMenuSpec.POPUP_WIDTH)
            .fireSolid(pal, RoundedCornerShape(18.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        content = content,
    )
}
