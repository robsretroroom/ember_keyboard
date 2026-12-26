package app.hearth.ember.firelight

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.foundation.layout.height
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

// Firelight kit, part 19 of 26: tiles and covers. Same file in all five apps, see FireSpec.kt.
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
            .fireFocusFill(focused, pal, shape, animate, Modifier.fireGlass(pal, shape))
            .fireTap(name, onTap)
            .padding(18.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        BasicText(name, style = fireTitle(22.sp, fireInk(focused, pal.onFocus, pal.text, animate), FontWeight.Medium), maxLines = 2, overflow = TextOverflow.Ellipsis)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (ember != null) FireEmberDot(ember, pal)
            BasicText(sub, style = fireText(FireType.SMALL, fireInk(focused, pal.onFocusSub, pal.sub, animate)), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
            .fireFocusFill(focused, pal, shape, animate, Modifier.fireGlass(pal, shape))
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
            BasicText(caps.uppercase(), style = fireCaps(fireInk(focused, pal.onFocusAccent, pal.accent, animate)), maxLines = 1)
            BasicText(
                title,
                style = fireTitle(titleSize.sp, fireInk(focused, pal.onFocus, pal.text, animate)).copy(lineHeight = titleSize.sp, letterSpacing = (-0.02).em),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            BasicText(sub, style = fireText(FireType.SMALL, fireInk(focused, pal.onFocusSub, pal.sub, animate)), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        trailing?.invoke()
    }
}

object FireIconTileSpec {
    /** The bar with the name; with a second line it is [BAR_TWO]. */
    val BAR = 34.dp
    val BAR_TWO = 52.dp
    /** How much the bar stands out from its tile while it has no focus. */
    const val BAR_SHADE = 0.08f
}

/**
 * A tile with an icon or a [picture] over a bar with the name, as the Continue card: an app, a running app, a site. The
 * picture always keeps its own background; focused, only the bar turns to the colour of focus. A one-colour icon in the
 * bar ([leading]) flips with the text (see [fireLightOutline]), a coloured one stays as it is. Give the tile its whole
 * height in [modifier]; the bar takes its part of it. A name that is too long scrolls by. Grow focus.
 * [picked] makes it a choice among tiles (Cauldron's button styles): the name and [sub] stand at the left, and the chosen
 * tile has a lit ember at the right end of the bar, as the current choice in a picker; null keeps the bar as it was (centred).
 */
@Composable
fun FireIconTile(
    label: String,
    pal: FirePal,
    focused: Boolean,
    modifier: Modifier = Modifier,
    sub: String? = null,
    radius: Dp = 18.dp,
    animate: Boolean = true,
    onTap: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    picked: Boolean? = null,
    picture: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    val start = leading != null || picked != null
    Column(
        modifier
            .fireFocus(focused, FireFocusKind.Grow, radius, pal, animate, seeThrough = true)
            .clip(shape)
            .fireGlass(pal, shape)
            .fireTap(label, onTap),
    ) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center, content = picture)
        Row(
            Modifier
                .fillMaxWidth()
                .height(if (sub != null) FireIconTileSpec.BAR_TWO else FireIconTileSpec.BAR)
                .fireFocusFill(focused, pal, RectangleShape, animate, Modifier.background(pal.text.copy(alpha = FireIconTileSpec.BAR_SHADE)))
                .padding(horizontal = if (start) 12.dp else 8.dp),
            horizontalArrangement = if (start) Arrangement.spacedBy(10.dp) else Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leading?.invoke()
            Column(if (start) Modifier.weight(1f) else Modifier) {
                BasicText(
                    label, Modifier.fireLongName(focused, animate),
                    style = fireText(if (sub != null) FireType.BODY else FireType.SMALL, fireInk(focused, pal.onFocus, pal.text, animate), if (sub != null) FontWeight.SemiBold else FontWeight.Medium),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                if (sub != null) BasicText(sub, style = fireText(FireType.CAPS, fireInk(focused, pal.onFocusSub, pal.sub, animate)), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (picked == true) FireEmberDot(true, pal)
        }
    }
}

/**
 * True for a one-colour icon that has to flip with the text, such as the white line icons of some icon packs: at least a
 * fifth of the icon is see-through and nine in ten of the visible pixels are white or very light grey. Coloured icons and
 * icons on a white tile never count: they stay as they are. Read it once, away from the main thread, and keep it.
 */
fun fireLightOutline(bmp: android.graphics.Bitmap): Boolean = runCatching {
    val b = if (bmp.config == android.graphics.Bitmap.Config.HARDWARE) bmp.copy(android.graphics.Bitmap.Config.ARGB_8888, false) else bmp
    val w = b.width
    val h = b.height
    val px = IntArray(w * h)
    b.getPixels(px, 0, w, 0, 0, w, h)
    var clear = 0
    var seen = 0
    var light = 0
    for (c in px) {
        val a = (c ushr 24) and 255
        if (a < 40) { clear++; continue }
        seen++
        val r = (c shr 16) and 255
        val g = (c shr 8) and 255
        val bl = c and 255
        if (minOf(r, g, bl) >= 200 && maxOf(r, g, bl) - minOf(r, g, bl) <= 30) light++
    }
    seen > 0 && clear * 5 >= px.size && light * 10 >= seen * 9
}.getOrDefault(false)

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

/**
 * A picture to choose from (covers, backgrounds, logos). [picked] is the one in use: a check mark on the accent at the top
 * right, apart from the focus, which is the frame around the tile. [note] lies over it for a moment ("Saving…"). Give it its
 * size in [modifier]. The window it stands in stays open after a choice. Grow focus.
 */
@Composable
fun FirePictureTile(
    pal: FirePal,
    focused: Boolean,
    picked: Boolean,
    modifier: Modifier = Modifier,
    note: String? = null,
    radius: Dp = 12.dp,
    animate: Boolean = true,
    picture: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    Box(modifier.fireFocus(focused, FireFocusKind.Grow, radius, pal, animate)) {
        Box(Modifier.fillMaxSize().clip(shape).background(pal.text.copy(alpha = 0.08f))) {
            picture()
            if (note != null) Box(Modifier.fillMaxSize().background(pal.solid.copy(alpha = 0.72f)), contentAlignment = Alignment.Center) {
                BasicText(note, style = fireText(FireType.SMALL, pal.text, FontWeight.SemiBold), maxLines = 1)
            }
        }
        if (picked) Box(
            // the ring in the window's own colour keeps it apart from a bright picture
            Modifier.align(Alignment.TopEnd).padding(5.dp).size(30.dp).background(pal.solid, CircleShape).padding(3.dp).background(pal.accent, CircleShape),
            contentAlignment = Alignment.Center,
        ) { FireIcon(FireIcons.check, pal.onAccent, size = 16.dp, stroke = 3f) }
    }
}
