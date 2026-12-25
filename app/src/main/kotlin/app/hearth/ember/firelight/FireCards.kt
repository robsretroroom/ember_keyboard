package app.hearth.ember.firelight

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

// Firelight kit, part 20 of 25: settings as cards, the first page of Settings in all four apps. Same file in all four
// apps, see FireSpec.kt. Top row: what the app does (its own three cards). Bottom row: the same three in every app.
// A card opens its pages; L1 and R1 switch between them. Sounds, vibration and animations are under Look and sound.

/** One settings card: [icon] from FireIcons, a serif title, what is inside, and an optional [badge] with a lit ember ("Update"). */
/**
 * One settings card. [mark], where the app passes it, shows that app's own logo ([FireMark]) in place of the line
 * [icon], as on the "Hearth" card of the other apps; it turns dark with the text on focus.
 */
data class FireCardSpec(val icon: List<String>, val title: String, val sub: String, val badge: String? = null, val mark: FireApp? = null)

/** The bottom row, the same in all four apps. */
val FireSettingsBottomRow = listOf(
    FireCardSpec(FireIcons.theme, "Look and sound", "Theme, accent, Match Hearth, sounds, animations"),
    FireCardSpec(FireIcons.pad, "Controls", "Button layout, confirm button, controllers, vibration"),
    FireCardSpec(FireIcons.system, "System", "Backup and import, updates, licences, about"),
)

@Composable
fun FireCard(spec: FireCardSpec, pal: FirePal, focused: Boolean, modifier: Modifier = Modifier, animate: Boolean = true, onTap: (() -> Unit)? = null) {
    val shape = RoundedCornerShape(FireSpec.TILE_RADIUS)
    Box(
        modifier
            .fireFocus(focused, FireFocusKind.Grow, FireSpec.TILE_RADIUS, pal, animate)
            .clip(shape)
            .fireFocusFill(focused, pal, shape, animate, Modifier.fireGlass(pal, shape))
            .fireTap(spec.title, onTap)
            .padding(22.dp),
    ) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            if (spec.mark != null) FireMark(spec.mark, if (focused) pal.markOnFocus() else pal, 28.dp, label = null)
            else FireIcon(spec.icon, fireInk(focused, pal.onFocusAccent, pal.text, animate), size = 28.dp)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                BasicText(spec.title, style = fireTitle(FireType.CARD_TITLE, fireInk(focused, pal.onFocus, pal.text, animate)), maxLines = 1, overflow = TextOverflow.Ellipsis)
                BasicText(spec.sub, style = fireText(FireType.BODY, fireInk(focused, pal.onFocusSub, pal.sub, animate)), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        if (spec.badge != null) {
            Row(Modifier.align(Alignment.TopEnd), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                FireEmberDot(true, pal, size = 7.dp)
                BasicText(spec.badge, style = fireText(FireType.CAPS, fireInk(focused, pal.onFocusSub, pal.sub, animate), FontWeight.SemiBold), maxLines = 1)
            }
        }
    }
}

/**
 * The first page of Settings: the back button and "Settings" in the header, as Hearth's (clock and battery through headerRight), the app's own three cards on
 * top, the shared three below, and the hint bar. [focusedCard] is 0 to 5 (top row first) or -1; [cardModifier] is where
 * the app puts its own focus handling for each card.
 */
@Composable
fun FireSettingsHome(
    app: FireApp,
    appName: String,
    topRow: List<FireCardSpec>,
    pal: FirePal,
    focusedCard: Int,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    headerRight: @Composable () -> Unit = {},
    barLeft: @Composable () -> Unit = {},
    hints: List<FireHint> = listOf(FireHint("A", "Open"), FireHint("B", "Back"), FireHint("L1/R1", "Page")),
    cardModifier: (Int) -> Modifier = { Modifier },
    onCard: ((Int) -> Unit)? = null,
    onBack: (() -> Unit)? = null,
) {
    Column(modifier.fillMaxSize()) {
        FireHeader(right = { headerRight() }) { FireScreenTitle("Settings", pal, onBack = onBack, animate = animate) }
        Column(Modifier.weight(1f).padding(horizontal = 28.dp).padding(top = FireSpec.EDGE), verticalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
            listOf(topRow.take(3), FireSettingsBottomRow).forEachIndexed { r, row ->
                Row(Modifier.fillMaxWidth().height(196.dp), horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
                    row.forEachIndexed { c, spec ->
                        val i = r * 3 + c
                        FireCard(spec, pal, focusedCard == i, cardModifier(i).weight(1f).fillMaxSize(), animate, onCard?.let { { it(i) } })
                    }
                }
            }
        }
        FireBottomBar(pal, hints, left = { barLeft() })
    }
}
