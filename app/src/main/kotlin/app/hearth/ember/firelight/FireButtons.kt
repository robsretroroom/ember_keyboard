package app.hearth.ember.firelight

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

// Firelight kit, part 9 of 25: buttons and list rows. Same file in all four apps, see FireSpec.kt.
// These only draw. They are never focusable themselves: the app puts its own focus handling in [modifier] and tells
// them whether they are [focused], so each app keeps exactly the focus behaviour it has today.

/** How a button looks when it is not focused. Focused, every button is filled with FirePal.focusFill. */
enum class FireButtonStyle {
    /** Over the app's own content. */
    Glass,
    /** Over the game, a web page, in the keyboard, in dialogs. */
    Solid,
    /** The main action of a dialog: Update, Continue, Remove. Orange; focused it keeps the orange and gets a cream ring. */
    Accent,
    /** The main action of the dialog that switches the device off, and nothing else: red, stays red when focused. */
    Danger,
    /** The main action of a page: Play, Resume, Next. Cream like focus; focused it gets the ring. */
    Primary,
    /** A quiet button inside a solid card or a dialog. */
    Quiet,
}

/** Touch only: a tap. Adds no focus, so a controller never lands on anything the app did not make focusable. */
internal fun Modifier.fireTap(label: String?, onTap: (() -> Unit)?): Modifier =
    if (onTap == null) this else this
        .pointerInput(onTap) { detectTapGestures { onTap() } }
        .semantics {
            role = Role.Button
            onClick(label) { onTap(); true }
        }

/** The one pill button of all four apps: 44 high, Dense focus. */
@Composable
fun FireButton(
    label: String,
    pal: FirePal,
    focused: Boolean,
    modifier: Modifier = Modifier,
    style: FireButtonStyle = FireButtonStyle.Glass,
    icon: List<String>? = null,
    animate: Boolean = true,
    /** 44; 48 for the big actions of a game page and the pause menu. */
    height: androidx.compose.ui.unit.Dp = 44.dp,
    onTap: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(50)
    val rest = when (style) {
        FireButtonStyle.Glass -> Modifier.fireGlass(pal, shape)
        FireButtonStyle.Solid -> Modifier.fireSolid(pal, shape)
        else -> Modifier.background(pal.text.copy(alpha = 0.08f), shape).border(1.dp, pal.line, shape)
    }
    val fill = when (style) {
        FireButtonStyle.Accent -> Modifier.background(pal.accent, shape)
        FireButtonStyle.Danger -> Modifier.background(if (focused) pal.dangerFocus else pal.danger, shape)
        FireButtonStyle.Primary -> Modifier.background(pal.focusFill, shape)
        else -> Modifier.fireFocusFill(focused, pal, shape, animate, rest)
    }
    val fg = when (style) {
        FireButtonStyle.Accent -> pal.onAccent
        FireButtonStyle.Danger -> pal.onDanger
        FireButtonStyle.Primary -> pal.onFocus
        else -> fireInk(focused, pal.onFocus, pal.text, animate)
    }
    // on the orange or red of a main action the ring is cream, so focus shows
    val ringPal = if (style == FireButtonStyle.Accent || style == FireButtonStyle.Danger) pal.copy(innerRing = pal.focusFill) else pal
    Row(
        modifier
            .fireFocus(focused, FireFocusKind.Dense, height / 2, ringPal, animate)
            .height(height)
            .clip(shape)
            .then(fill)
            .fireTap(label, onTap)
            .padding(horizontal = 22.dp),
        // stretched wide (Play on an upright page) the icon and label stay in the middle, as Hearth's buttons
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) FireIcon(icon, fg, size = 18.dp)
        BasicText(label, style = fireText(FireType.BUTTON, fg, FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** A round button with only an icon (Search, Close, the arrows of the find bar). [label] is what TalkBack says. */
@Composable
fun FireIconButton(
    icon: List<String>,
    label: String,
    pal: FirePal,
    focused: Boolean,
    modifier: Modifier = Modifier,
    style: FireButtonStyle = FireButtonStyle.Glass,
    animate: Boolean = true,
    onTap: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(50)
    val fill = Modifier.fireFocusFill(
        focused, pal, shape, animate,
        when (style) {
            FireButtonStyle.Solid -> Modifier.fireSolid(pal, shape)
            FireButtonStyle.Accent -> Modifier.background(pal.accent, shape)
            else -> Modifier.fireGlass(pal, shape)
        },
    )
    val fg = fireInk(focused, pal.onFocus, if (style == FireButtonStyle.Accent) pal.onAccent else pal.text, animate)
    Box(
        modifier
            .fireFocus(focused, FireFocusKind.Dense, 22.dp, pal, animate)
            .height(44.dp)
            .width(44.dp)
            .clip(shape)
            .then(fill)
            .fireTap(label, onTap),
        contentAlignment = Alignment.Center,
    ) { FireIcon(icon, fg, size = 18.dp, label = label) }
}

/**
 * The one list row of all four apps: menus, pickers, settings pages, search results, downloads. Dense focus.
 * [ember]: null for none, true for a lit ember (the current choice, on, done), false for a coal (off, missing).
 */
@Composable
fun FireRow(
    label: String,
    pal: FirePal,
    focused: Boolean,
    modifier: Modifier = Modifier,
    sub: String? = null,
    icon: List<String>? = null,
    ember: Boolean? = null,
    animate: Boolean = true,
    onTap: (() -> Unit)? = null,
    /** A picture at the left: a cover in search results, an app icon. */
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(FireSpec.ROW_RADIUS)
    val fg = fireInk(focused, pal.onFocus, pal.text, animate)
    val fgSub = fireInk(focused, pal.onFocusSub, pal.sub, animate)
    Row(
        modifier
            .fillMaxWidth()
            .fireFocus(focused, FireFocusKind.Dense, FireSpec.ROW_RADIUS, pal, animate)
            .heightIn(min = 48.dp)
            .clip(shape)
            .fireFocusFill(focused, pal, shape, animate)
            .fireTap(label, onTap)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (ember != null) FireEmberDot(ember, pal)
        leading?.invoke()
        if (icon != null) FireIcon(icon, fireInk(focused, pal.onFocusAccent, pal.text, animate), size = 20.dp)
        androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
            BasicText(label, Modifier.fireLongName(focused, animate), style = fireText(FireType.ROW, fg), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (sub != null) BasicText(sub, style = fireText(FireType.SMALL, fgSub), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (trailing != null) trailing()
    }
}
