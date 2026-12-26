package app.hearth.ember.firelight.ember

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.hearth.ember.firelight.FireFocusKind
import app.hearth.ember.firelight.FireMode
import app.hearth.ember.firelight.FirePal
import app.hearth.ember.firelight.fireFocus
import app.hearth.ember.firelight.fireGlass
import app.hearth.ember.firelight.firePal
import app.hearth.ember.firelight.fireSolid
import app.hearth.ember.Pal
import app.hearth.ember.LocalPal

/*
 * The bridge from Ember's own drawing parts to Firelight.
 *
 * Ember's screens are drawn by its own small kit: Ui.kt and SettingsUi.kt (FocusBox, Pill, ToggleRow, Hint). Those parts decide focus (focus requesters, onFocus,
 * long press, where focus goes) and that stays exactly as it is. Only what they draw moves to Firelight, through this
 * file:
 *
 *  1. Wrap the app's root once in [ProvideFire]: it gives every screen the Firelight palette ([LocalFire]) and type.
 *  2. In the app's own parts, replace the drawing (background, border, shadow, the focus ring) by [fireItem] and the
 *     text colours by [onItem] / [onItemSub]. Keep every focus and click modifier where it is, in the same order.
 *  3. Then move whole screens onto the layouts of Ember's kit, one at a time, as docs/FIRELIGHT-MOVE.md lists them.
 */

/** The Firelight palette for Ember's palette: its theme picks Dark, Light or AMOLED, and its accent tints the glow. */
fun Pal.fire(): FirePal = firePal(
    when {
        !dark -> FireMode.Light
        bg == Color.Black -> FireMode.Amoled
        else -> FireMode.Dark
    },
    accent,
)

/** The Firelight palette of the screen being drawn. */
val LocalFire = staticCompositionLocalOf { firePal(FireMode.Dark) }

/** Whether things may move: off when Android's "Remove animations" is on (Ember has no setting of its own). */
val LocalAnim = staticCompositionLocalOf { true }

/** Whether the item around this content has the controller focus (set by Ember's FocusBox), so kit parts inside can turn dark on the cream. */
val LocalItemFocused = staticCompositionLocalOf { false }

/**
 * Ember's own palette with Firelight's colours, so every part that still reads [LocalPal] (texts, the handheld drawing,
 * the keyboard preview) draws in Firelight's colours too. Nothing is written by hand: each colour comes from [fp].
 */
fun Pal.firelit(fp: FirePal): Pal = copy(
    bg = fp.bg, surface = fp.solid, surface2 = fp.glass, text = fp.text, sub = fp.sub,
    accent = fp.accent, onAccent = fp.onAccent, btn = fp.text.copy(alpha = 0.10f), line = fp.line,
)

/** The palette for text on the cream of focus: [share] is how far the focus has come (fireFocusShare), so the text fades with the fill. */
fun Pal.onFocus(fp: FirePal, share: Float): Pal =
    if (share <= 0f) this else copy(text = app.hearth.ember.firelight.fireMix(text, fp.onFocus, share), sub = app.hearth.ember.firelight.fireMix(sub, fp.onFocusSub, share))

/** True unless Android's "Remove animations" is on. */
fun emberAnimate(context: android.content.Context): Boolean =
    android.provider.Settings.Global.getFloat(context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f

/** Gives [content] the Firelight palette of [pal], Ember's palette in Firelight's colours, and Firelight's type (Fraunces for titles). */
@Composable
fun ProvideFire(pal: Pal = LocalPal.current, content: @Composable () -> Unit) {
    val fp = pal.fire()
    val animate = emberAnimate(androidx.compose.ui.platform.LocalContext.current)
    CompositionLocalProvider(LocalFire provides fp, LocalPal provides pal.firelit(fp), LocalAnim provides animate) { EmberFireType(content) }
}

/** What an item sits on when it is not focused. */
enum class FireSurface { Glass, Solid, None }

/**
 * Firelight's drawing of one focusable item, in place of the app's own background, border, shadow and ring: the focus
 * glow ([FireFocusKind.Grow] for tiles and cards, [FireFocusKind.Dense] for rows, keys, tabs and buttons), the cream
 * fill when [focused], and glass, solid or nothing otherwise. It draws only; it never takes or moves focus.
 */
@Composable
fun Modifier.fireItem(
    focused: Boolean,
    kind: FireFocusKind = FireFocusKind.Dense,
    radius: Dp = 12.dp,
    surface: FireSurface = FireSurface.Glass,
    animate: Boolean = true,
): Modifier {
    val pal = LocalFire.current
    val shape = RoundedCornerShape(radius)
    return this
        .fireFocus(focused, kind, radius, pal, animate)
        .clip(shape)
        .then(
            when {
                focused -> Modifier.background(pal.focusFill, shape)
                surface == FireSurface.Glass -> Modifier.fireGlass(pal, shape)
                surface == FireSurface.Solid -> Modifier.fireSolid(pal, shape)
                else -> Modifier
            },
        )
}

/** The text colour on an item drawn by [fireItem]. */
@Composable
fun onItem(focused: Boolean): Color = LocalFire.current.let { if (focused) it.onFocus else it.text }

/** The colour of a second line on an item drawn by [fireItem]. */
@Composable
fun onItemSub(focused: Boolean): Color = LocalFire.current.let { if (focused) it.onFocusSub else it.sub }

/**
 * A scrolling list's soft edges inside its panel ("Scrolling lists are clipped and faded"): where the list goes on above
 * or below, its content fades out over [reach], in its own layer, so only the list fades and never the panel behind it.
 * The vertical twin of the kit's fireSideFade.
 */
fun androidx.compose.ui.Modifier.emberEdgeFade(scroll: androidx.compose.foundation.ScrollState, reach: androidx.compose.ui.unit.Dp = 26.dp): androidx.compose.ui.Modifier =
    this.drawWithContent {
        val up = (scroll.value / reach.toPx()).coerceIn(0f, 1f)
        val down = ((scroll.maxValue - scroll.value) / reach.toPx()).coerceIn(0f, 1f)
        if (up <= 0f && down <= 0f) { drawContent(); return@drawWithContent }
        val h = reach.toPx()
        val canvas = drawContext.canvas
        canvas.saveLayer(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height), androidx.compose.ui.graphics.Paint())
        drawContent()
        if (up > 0f) drawRect(
            androidx.compose.ui.graphics.Brush.verticalGradient(0f to Color.Black.copy(alpha = 1f - up), 1f to Color.Black, startY = 0f, endY = h),
            size = androidx.compose.ui.geometry.Size(size.width, h), blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
        )
        if (down > 0f) drawRect(
            androidx.compose.ui.graphics.Brush.verticalGradient(0f to Color.Black, 1f to Color.Black.copy(alpha = 1f - down), startY = size.height - h, endY = size.height),
            topLeft = androidx.compose.ui.geometry.Offset(0f, size.height - h), size = androidx.compose.ui.geometry.Size(size.width, h),
            blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
        )
        canvas.restore()
    }
