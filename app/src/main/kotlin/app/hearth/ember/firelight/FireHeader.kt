package app.hearth.ember.firelight

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Firelight kit, part 18 of 25: the header of every screen and the tab row. Same file in all four apps, see FireSpec.kt.

/** The header, FireSpec.HEADER high, 28 from the sides: [left] takes the room, [right] sits at the end. */
@Composable
fun FireHeader(
    modifier: Modifier = Modifier,
    /** 28 from the sides; 16 on compact screens (4:3 handhelds, phones), as Hearth's sidePad(). */
    side: androidx.compose.ui.unit.Dp = 28.dp,
    right: @Composable RowScope.() -> Unit = {},
    left: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier.fillMaxWidth().height(FireSpec.HEADER).padding(horizontal = side),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically, content = left)
        right()
    }
}

/** The app's logo and a serif title: "Hearth", "Settings", "Search". */
@Composable
fun FireBrand(app: FireApp, title: String, pal: FirePal, modifier: Modifier = Modifier, sub: String? = null) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        FireMark(app, pal, if (app == FireApp.Ember) 30.dp else 34.dp, label = null)
        BasicText(title, style = fireTitle(FireType.SCREEN_TITLE, pal.text), maxLines = 1)
        if (sub != null) BasicText(sub, Modifier.padding(start = 6.dp), style = fireText(FireType.BODY, pal.sub), maxLines = 1)
    }
}

/**
 * The clock and the battery at the right of the header. [time] is already formatted the phone's way (12 or 24 hours:
 * android.text.format.DateFormat.getTimeFormat); [battery] in percent, or null on a device without one.
 */
@Composable
fun FireStatus(time: String, battery: Int?, pal: FirePal, modifier: Modifier = Modifier) {
    Row(modifier.padding(start = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicText(time, style = fireText(FireType.BODY, pal.text, FontWeight.SemiBold), maxLines = 1)
        if (battery != null) BasicText("$battery%", style = fireText(FireType.BODY, pal.sub), maxLines = 1)
    }
}

/** One entry of a tab row; [separator] draws the thin line between the groups (All, Favorites | SNES, GBA). */
data class FireTab(val label: String, val separator: Boolean = false)

/**
 * The tab row: a glass pill with the tabs, the quiet L1 and R1 badges at its ends. [active] is the shown tab; with
 * [focused] true it is the focused one too (Dense focus, cream). [tabModifier] is where the app puts its own focus
 * handling and taps for each tab.
 */
@Composable
fun FireTabs(
    tabs: List<FireTab>,
    active: Int,
    pal: FirePal,
    modifier: Modifier = Modifier,
    focused: Boolean = true,
    keys: Boolean = true,
    animate: Boolean = true,
    tabModifier: (Int) -> Modifier = { Modifier },
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (keys) FireHintKey("L1", pal, dim = true, size = FireSpec.HINT_KEY_COMPACT)
        Row(
            Modifier.height(46.dp).fireGlass(pal, RoundedCornerShape(50)).padding(horizontal = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { i, t ->
                if (t.separator) {
                    Box(Modifier.padding(horizontal = 6.dp).width(1.dp).height(20.dp).background(pal.line.copy(alpha = 0.9f)))
                } else {
                    val on = i == active
                    val shape = RoundedCornerShape(50)
                    Box(
                        tabModifier(i)
                            .fireFocus(on && focused, FireFocusKind.Dense, 18.dp, pal, animate)
                            .height(36.dp)
                            .clip(shape)
                            .then(if (on) Modifier.background(if (focused) pal.focusFill else pal.text.copy(alpha = 0.14f), shape) else Modifier)
                            .padding(horizontal = if (on) 14.dp else 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            t.label,
                            style = fireText(14.sp, if (on && focused) pal.onFocus else if (on) pal.text else pal.text.copy(alpha = 0.88f), if (on) FontWeight.SemiBold else FontWeight.Medium),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        if (keys) FireHintKey("R1", pal, dim = true, size = FireSpec.HINT_KEY_COMPACT)
    }
}
