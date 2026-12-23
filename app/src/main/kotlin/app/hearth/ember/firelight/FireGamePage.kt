package app.hearth.ember.firelight

import androidx.compose.ui.layout.Layout
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

// Firelight kit, part 23 of 25: a game's own page (Hearth and Cauldron) and the box of a game's logo. Same file in all
// four apps, see FireSpec.kt.

object FireLogoSpec {
    /** The logo box of a game page: as wide as the Play row. */
    val PAGE_W = 520.dp
    val PAGE_H = 120.dp
    /** The logo box of a game page held upright, centred: at most this wide and high, and at most [UPRIGHT_SHARE] of the screen's width. */
    val UPRIGHT_W = 420.dp
    val UPRIGHT_H = 130.dp
    /** The band of tinted glass it sits on, from edge to edge: the same height for every game. */
    val UPRIGHT_BAND = 174.dp
    const val UPRIGHT_SHARE = 0.76f
    /** The logo box of Cauldron's pause menu. */
    val PAUSE_W = 420.dp
    val PAUSE_H = 56.dp
    /** In the pause menu, a logo narrower than this many times its height would shrink to a small square: the title takes its place. */
    const val PAUSE_MIN_ASPECT = 2.5f
}

/**
 * The fixed box of a game's logo, anchored at the bottom left. It keeps its height with or without a logo, so nothing
 * below it moves. [logo] draws the picture filling the box with ContentScale.Fit and Alignment.BottomStart, trimmed of
 * its margins; [logoAspect] is its width by its height. Without a logo, or one narrower than [minAspect], the serif
 * [title] takes its place. [center] (a page held upright) puts it in the middle instead; the picture then uses
 * Alignment.Center.
 */
@Composable
fun FireLogoBox(
    title: String,
    pal: FirePal,
    width: Dp,
    height: Dp,
    modifier: Modifier = Modifier,
    titleSize: Float = 68f,
    logoAspect: Float? = null,
    minAspect: Float = 0f,
    center: Boolean = false,
    logo: (@Composable BoxScope.() -> Unit)? = null,
) {
    val shown = logo != null && logoAspect != null && logoAspect >= minAspect
    // held upright nothing sits below that could move up, so a title is only as high as its lines
    val size = if (center && !shown) Modifier.width(width).heightIn(max = height) else Modifier.size(width, height)
    Box(modifier.then(size), contentAlignment = if (center) Alignment.Center else Alignment.BottomStart) {
        if (shown) logo?.invoke(this)
        else BasicText(
            title,
            style = fireTitle(titleSize.sp, pal.text).copy(lineHeight = (titleSize * 0.95f).sp, letterSpacing = (-0.03).em, textAlign = if (center) TextAlign.Center else TextAlign.Start),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** One fact under the logo: a small label and its value (Released 1994). */
data class FireFact(val label: String, val value: String)

/**
 * A game's page: the header (back, logo, what list it is in), the logo box, the facts, the summary, the buttons (Play,
 * Options, Favorite), a status line with an ember, and the cover at the right. The picture behind it is the app's, sharp
 * (FireBackdrop with the artwork unblurred). With artwork and no need for the cover, pass [cover] null: the text gets
 * the room. Hints: A Play, X Options, Y Favorite, B Back.
 *
 * This is the page held sideways; over its picture (FireBackdrop with clear = true) goes [FireSidewaysVeil]. Held upright it is [FireGameUpright] below the same header.
 */
@Composable
fun FireGamePage(
    app: FireApp,
    title: String,
    place: String,
    facts: List<FireFact>,
    summary: String?,
    status: String?,
    pal: FirePal,
    modifier: Modifier = Modifier,
    logoBox: @Composable () -> Unit = { FireLogoBox(title, pal, FireLogoSpec.PAGE_W, FireLogoSpec.PAGE_H) },
    back: @Composable () -> Unit,
    buttons: @Composable RowScope.() -> Unit,
    cover: (@Composable () -> Unit)?,
    headerRight: @Composable () -> Unit = {},
    hints: List<FireHint> = listOf(FireHint("A", "Play"), FireHint("X", "Options"), FireHint("Y", "Favorite"), FireHint("B", "Back")),
) {
    Column(modifier.fillMaxSize()) {
        FireHeader(right = { headerRight() }) {
            back()
            FireMark(app, pal, 30.dp, label = null)
            BasicText(place, style = fireText(14f.spx(), pal.sub, FontWeight.SemiBold), maxLines = 1)
        }
        Row(Modifier.weight(1f).padding(start = 56.dp, end = 56.dp, top = 40.dp), horizontalArrangement = Arrangement.spacedBy(56.dp)) {
            Box(Modifier.weight(1f)) {
            Column(Modifier.widthIn(max = if (cover != null) 620.dp else 1100.dp), verticalArrangement = Arrangement.spacedBy(22.dp)) {
                logoBox()
                Row(horizontalArrangement = Arrangement.spacedBy(36.dp)) {
                    facts.forEach { f ->
                        Column {
                            BasicText(f.label, style = fireText(FireType.CAPS, pal.sub), maxLines = 1)
                            Spacer(Modifier.height(2.dp))
                            BasicText(f.value, style = fireText(FireType.ROW, pal.text, FontWeight.SemiBold), maxLines = 1)
                        }
                    }
                }
                if (!summary.isNullOrBlank()) BasicText(summary, style = fireText(FireType.ROW, pal.text.copy(alpha = 0.92f), FontWeight.Normal).copy(lineHeight = 25.6.sp), maxLines = 4, overflow = TextOverflow.Ellipsis)
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, content = buttons)
                if (status != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        FireEmberDot(true, pal)
                        BasicText(status, style = fireText(FireType.SMALL, pal.sub), maxLines = 1)
                    }
                }
            }
            }
            if (cover != null) cover()
        }
        FireBottomBar(pal, hints)
    }
}

/**
 * The veil over the picture of a game page held upright: a strip behind the header, then clear, so the picture shows in
 * its own colours, and darker towards the bottom (lighter on Light), so the words read on any artwork.
 */
@Composable
fun FireUprightVeil(pal: FirePal, modifier: Modifier = Modifier) {
    val low = if (pal.isDark) 0.72f else 0.86f
    Box(
        modifier.fillMaxSize().background(
            Brush.verticalGradient(
                0f to pal.bg.copy(alpha = low), 0.06f to pal.bg.copy(alpha = low * 0.8f), 0.17f to pal.bg.copy(alpha = 0f),
                0.3f to pal.bg.copy(alpha = 0f), 0.64f to pal.bg.copy(alpha = low), 1f to pal.bg.copy(alpha = 0.97f),
            ),
        ),
    )
}

/**
 * The veil over the picture of a game page held sideways: only behind the words. A strip behind the header, one behind
 * the hints, and a soft corner behind the logo, the buttons and the facts at the bottom left; [wide] when a summary
 * reaches further to the right. Everything else keeps the picture's own colours.
 */
@Composable
fun FireSidewaysVeil(pal: FirePal, wide: Boolean, modifier: Modifier = Modifier) {
    val k = if (pal.isDark) 0.82f else 0.88f
    fun veil(a: Float) = pal.bg.copy(alpha = a)
    Canvas(modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(0f to veil(k - 0.08f), 0.10f to veil(k - 0.2f), 0.26f to veil(0f)))
        drawRect(Brush.verticalGradient((if (wide) 0.62f else 0.78f) to veil(0f), 1f to veil(k - 0.08f)))
        // the corner: a circle pulled wide around the bottom left
        val r = size.height * 0.8f
        val w = size.width * if (wide) 0.85f else 0.62f
        val corner = Offset(0f, size.height)
        withTransform({ scale(w / r, 1f, corner) }) {
            drawRect(Brush.radialGradient(0f to veil(k + 0.06f), (if (wide) 0.62f else 0.5f) to veil(k - 0.08f), 1f to veil(0f), center = corner, radius = r), size = size)
        }
    }
}

/**
 * A game's page held upright, below the header: the logo big in the middle, on a band of tinted glass from edge to edge
 * ([glass], over a picture), and above the buttons, centred, when it was last played ([status]), the facts and the
 * summary. The band is as high for every game and always sits at the same height, with or without the text; only when a
 * screen is too short for both it moves up, and when even that is not enough, everything above the buttons scrolls. The
 * buttons (Play as wide as it gets, the star, the menu) are near the thumb, at the same height as in Showcase. Without
 * artwork there is no band: [cover] stands above the name, drawn at the height it is given. Behind it all goes the
 * picture (FireBackdrop with clear = true) and [FireUprightVeil].
 *
 * [logoBox] gets the width and height of the logo box: a [FireLogoBox] with center = true.
 */
@Composable
fun FireGameUpright(
    facts: List<FireFact>,
    summary: String?,
    status: String?,
    pal: FirePal,
    modifier: Modifier = Modifier,
    /** The ember of the status line: lit when the game was played. */
    lit: Boolean = true,
    /** The band behind the logo or the name: over a picture. */
    glass: Boolean = true,
    /** As Showcase held upright, so the buttons stay in the same place when a game's page opens. */
    side: Dp = 20.dp,
    /** From the buttons to the bottom of the page. The default is where Play sits in Showcase, above its row of buttons; with a hint bar under the page it is less (14). */
    bottom: Dp = 96.dp,
    logoBox: @Composable (Dp, Dp) -> Unit,
    cover: (@Composable (Dp) -> Unit)? = null,
    buttons: @Composable RowScope.() -> Unit,
) {
    Column(modifier.fillMaxSize().padding(bottom = bottom)) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val room = maxHeight
            val logoW = minOf(maxWidth * FireLogoSpec.UPRIGHT_SHARE, FireLogoSpec.UPRIGHT_W)
            Layout(
                content = {
                    // the logo or the name, on its band
                    if (cover != null) Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        cover((room * 0.42f).coerceIn(150.dp, 340.dp))
                        Spacer(Modifier.height(12.dp))
                        logoBox(logoW, FireLogoSpec.UPRIGHT_H)
                    } else Box(
                        Modifier.fillMaxWidth().height(FireLogoSpec.UPRIGHT_BAND).then(if (glass) Modifier.fireBand(pal) else Modifier),
                        contentAlignment = Alignment.Center,
                    ) { logoBox(logoW, FireLogoSpec.UPRIGHT_H) }
                    // the text, right above the buttons
                    Column(Modifier.fillMaxWidth().padding(horizontal = side), horizontalAlignment = Alignment.CenterHorizontally) {
                        if (status != null) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                FireEmberDot(lit, pal)
                                BasicText(status, style = fireText(FireType.SMALL, pal.sub), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        // four facts do not fit beside each other: two and two
                        facts.chunked(if (facts.size == 4) 2 else 3).forEach { line ->
                            Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                line.forEach { f ->
                                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                        BasicText(f.label, style = fireText(FireType.CAPS, pal.sub), maxLines = 1)
                                        Spacer(Modifier.height(2.dp))
                                        BasicText(f.value, style = fireText(FireType.ROW, pal.text, FontWeight.SemiBold).copy(textAlign = TextAlign.Center), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                        if (!summary.isNullOrBlank()) BasicText(
                            summary, Modifier.padding(top = 16.dp, start = 8.dp, end = 8.dp),
                            style = fireText(15.sp, pal.text.copy(alpha = 0.88f), FontWeight.Normal).copy(lineHeight = 21.5.sp, textAlign = TextAlign.Center), maxLines = 3, overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            ) { parts, c ->
                val loose = c.copy(minWidth = 0, minHeight = 0)
                val name = parts[0].measure(loose)
                val text = parts[1].measure(loose)
                val gap = 20.dp.roundToPx()
                val h = maxOf(room.roundToPx(), name.height + gap + text.height)
                // the middle of what is left with only the status line, so a longer text does not move it
                val middle = (room.roundToPx() - 40.dp.roundToPx() - name.height) / 2
                layout(c.maxWidth, h) {
                    name.place((c.maxWidth - name.width) / 2, minOf(middle, h - text.height - gap - name.height).coerceAtLeast(0))
                    text.place((c.maxWidth - text.width) / 2, h - text.height)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(start = side, end = side, top = 24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, content = buttons)
    }
}

/** A band of the tiles' tinted glass across the screen, see-through in every mode, with a thin line above and below. */
private fun Modifier.fireBand(pal: FirePal): Modifier = this
    .background(pal.glass.copy(alpha = 0.62f))
    .drawBehind {
        val w = 1.dp.toPx()
        drawRect(pal.line, size = Size(size.width, w))
        drawRect(pal.line, topLeft = Offset(0f, size.height - w), size = Size(size.width, w))
    }

/** The cover of a game page: 300 by 400, rounded, on a deep shadow with a thin warm edge. */
@Composable
fun FireBigCover(pal: FirePal, modifier: Modifier = Modifier, art: @Composable BoxScope.() -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Box(modifier.size(300.dp, 400.dp).shadow(30.dp, shape).clip(shape).background(pal.solid), content = art)
}
