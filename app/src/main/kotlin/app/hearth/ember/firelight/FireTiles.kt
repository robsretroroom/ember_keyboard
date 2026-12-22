package app.hearth.ember.firelight

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

// Firelight kit, part 19 of 25: tiles and covers. Same file in all four apps, see FireSpec.kt.
// Tiles grow when focused (FireFocusKind.Grow): give them FireSpec.GAP between each other and FireSpec.EDGE to edges.

/**
 * A platform or collection tile: a serif name at the top, a small line at the bottom with an ember: [ember] true lit
 * (it has an emulator), false a coal ("No emulator yet"), null none (Recent, Favorites). Glass; cream when focused.
 */
@Composable
fun FireTile(
    name: String,
    sub: String,
    pal: FirePal,
    focused: Boolean,
    modifier: Modifier = Modifier,
    ember: Boolean? = null,
    animate: Boolean = true,
    onTap: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(FireSpec.TILE_RADIUS)
    Column(
        modifier
            .fireFocus(focused, FireFocusKind.Grow, FireSpec.TILE_RADIUS, pal, animate)
            .clip(shape)
            .then(if (focused) Modifier.background(pal.focusFill, shape) else Modifier.fireGlass(pal, shape))
            .fireTap(name, onTap)
            .padding(18.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        BasicText(name, style = fireTitle(22.sp, if (focused) pal.onFocus else pal.text, FontWeight.Medium), maxLines = 2, overflow = TextOverflow.Ellipsis)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (ember != null) FireEmberDot(ember, pal)
            BasicText(sub, style = fireText(FireType.SMALL, if (focused) pal.onFocusSub else pal.sub), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * The Continue tile: the last game, ready to go on. Small capitals ("CONTINUE · SNES"), the title large in the serif and
 * how long ago it was played. [cover], when given, sits at the left (Cauldron's library); [trailing] at the right.
 */
@Composable
fun FireContinueTile(
    caps: String,
    title: String,
    sub: String,
    pal: FirePal,
    focused: Boolean,
    modifier: Modifier = Modifier,
    titleSize: Float = 36f,
    animate: Boolean = true,
    onTap: (() -> Unit)? = null,
    cover: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val shape = RoundedCornerShape(FireSpec.TILE_RADIUS)
    Row(
        modifier
            .fireFocus(focused, FireFocusKind.Grow, FireSpec.TILE_RADIUS, pal, animate)
            .clip(shape)
            .then(if (focused) Modifier.background(pal.focusFill, shape) else Modifier.fireGlass(pal, shape))
            .fireTap(title, onTap)
            .padding(horizontal = if (cover != null) 12.dp else 22.dp, vertical = if (cover != null) 12.dp else 18.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        cover?.invoke()
        Column(
            Modifier.weight(1f).then(if (cover == null) Modifier.fillMaxSize() else Modifier),
            verticalArrangement = if (cover == null) Arrangement.SpaceBetween else Arrangement.spacedBy(4.dp),
        ) {
            BasicText(caps.uppercase(), style = fireCaps(if (focused) pal.onFocusAccent else pal.accent), maxLines = 1)
            BasicText(
                title,
                style = fireTitle(titleSize.sp, if (focused) pal.onFocus else pal.text).copy(lineHeight = titleSize.sp, letterSpacing = (-0.02).em),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            BasicText(sub, style = fireText(FireType.SMALL, if (focused) pal.onFocusSub else pal.sub), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        trailing?.invoke()
    }
}

/**
 * A game cover in a grid, 3 by 4: the picture ([art], the app loads it) with the title on a dark band at the bottom.
 * Without a picture, [FireMissingCover] takes its place.
 */
@Composable
fun FireCover(
    title: String,
    pal: FirePal,
    focused: Boolean,
    modifier: Modifier = Modifier,
    showTitle: Boolean = true,
    radius: Dp = 14.dp,
    animate: Boolean = true,
    onTap: (() -> Unit)? = null,
    art: (@Composable BoxScope.() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(radius)
    Box(
        modifier
            .fireFocus(focused, FireFocusKind.Grow, radius, pal, animate)
            .clip(shape)
            .fireTap(title, onTap),
    ) {
        if (art != null) art() else FireMissingCover(title, pal, Modifier.fillMaxSize(), showTitle = !showTitle)
        if (showTitle) {
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(pal.tint(Color(0xC7160A06))).padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 10.dp)) {
                BasicText(title, style = fireText(FireType.SMALL, pal.tint(Color(0xFFFFF3E6)), FontWeight.SemiBold), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** A game without a cover: a warm tile with the warm light from below and the name in the serif. */
@Composable
fun FireMissingCover(title: String, pal: FirePal, modifier: Modifier = Modifier, showTitle: Boolean = true) {
    Box(
        modifier
            .background(pal.solid)
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        0f to pal.tint(Color(0xFFE0702E)).copy(alpha = 0.45f),
                        0.5f to pal.tint(Color(0xFF8A3A1A)).copy(alpha = 0.18f),
                        1f to Color.Transparent,
                        center = Offset(size.width / 2f, size.height * 1.15f),
                        radius = maxOf(size.width, size.height) * 0.9f,
                    ),
                )
            }
            .padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (showTitle) BasicText(title, style = fireTitle(18.sp, pal.text, FontWeight.Medium), maxLines = 4, overflow = TextOverflow.Ellipsis)
    }
}
