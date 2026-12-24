package app.hearth.ember.firelight

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.BiasAlignment
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.platform.LocalDensity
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
    const val UPRIGHT_SHARE = 0.76f
    /** The height of the words under the cover of Showcase held upright ([FireGameWords]). */
    val WORDS = 180.dp
    /** The cover in the middle of Showcase held upright, by the width of the screen. */
    const val SHOWCASE_COVER = 0.7f
    /** The cover of a game page held upright, by the width of the screen. */
    const val UPRIGHT_COVER = 0.625f
    /** The room kept free for the text below that cover: name, status, four facts, three lines. */
    val UPRIGHT_TEXT = 280.dp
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
 * ([FireBanner]). With artwork and no need for the cover, pass [cover] null: the text gets
 * the room. Hints: A Play, X Options, Y Favorite, B Back.
 *
 * This is the page held sideways; its picture is a [FireBanner] on a plain FireBackdrop, and it is drawn in the palette [onArt]. Held upright it is [FireGameUpright] below the same header.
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
 * The wide picture of a game page held sideways: over the whole width from the very top, [FireBannerSpec.SHARE] of the
 * screen's height, in its own colours. It gets more and more transparent on its way down, without a visible start or
 * end, and is gone where the words are. Its colours shine on behind the words, very soft, and pass into the warm room
 * behind it all (a plain FireBackdrop). Both fades follow the name: [nameTop] is where it begins, as a share of the
 * screen's height. A name of two lines or a high logo takes them up, a low one never pulls them down.
 *
 * [picture] fills its box with ContentScale.Crop and [FireBannerSpec.ALIGN]. [glow] fills the screen with the bitmap of
 * [fireGlow], ContentScale.FillBounds and FilterQuality.High.
 */
@Composable
fun FireBanner(
    modifier: Modifier = Modifier,
    nameTop: () -> Float = { FireBannerSpec.NAME },
    glow: (@Composable BoxScope.() -> Unit)? = null,
    picture: @Composable BoxScope.() -> Unit,
) {
    fun name() = nameTop().coerceIn(0f, FireBannerSpec.NAME)
    Box(modifier.fillMaxSize()) {
        if (glow != null) Box(Modifier.fillMaxSize().fireMelt { y -> FireBannerSpec.GLOW * (1f - glide((y - name() - 0.142f) / 0.4f)) }, content = glow)
        Box(Modifier.fillMaxWidth().fillMaxHeight(FireBannerSpec.SHARE).fireMelt { y -> 1f - glide((y * FireBannerSpec.SHARE - name() + 0.396f) / 0.716f) }, content = picture)
    }
}

object FireBannerSpec {
    /** The picture's share of the screen's height. */
    const val SHARE = 0.778f
    /** Where the name begins at the lowest, as a share of the screen's height. */
    const val NAME = 0.458f
    /** How strongly the picture's colours shine on behind the words. */
    const val GLOW = 0.42f
    /** A picture that is not that wide loses more at the bottom than at the top, where the heads are. */
    val ALIGN: Alignment = BiasAlignment(0f, -0.5f)
}

/** From 0 to 1 without a visible start or end, gentle in the middle. */
private fun glide(t: Float): Float { val x = t.coerceIn(0f, 1f); return x * x * (3f - 2f * x) }

/** Lets the content fade from top to bottom: [strength] is how much of it stays at a height from 0 to 1. */
private fun Modifier.fireMelt(strength: (Float) -> Float): Modifier = this.drawWithContent {
    // a layer of its own, so the fade takes away the content and not what is behind it
    val canvas = drawContext.canvas
    canvas.saveLayer(Rect(0f, 0f, size.width, size.height), Paint())
    drawContent()
    val stops = Array(26) { i -> i / 25f to Color.Black.copy(alpha = strength(i / 25f)) }
    drawRect(Brush.verticalGradient(*stops), blendMode = BlendMode.DstIn)
    canvas.restore()
}

/**
 * The colours of the lower part of a [picture], blurred until no shape is left: a tiny bitmap that is drawn over the
 * whole screen ([FireBanner]'s glow). For a dark look ([dark]) very light colours come out darker and for a light one
 * very dark ones lighter, so the words on them stay readable. Needs a software bitmap; run it off the main thread.
 */
fun fireGlow(picture: Bitmap, dark: Boolean): Bitmap {
    val w = 64; val h = 36; val k = 4
    // the part of the picture that shows through behind the words, small first
    val small = Bitmap.createBitmap(w * k, h * k, Bitmap.Config.ARGB_8888)
    android.graphics.Canvas(small).drawBitmap(
        picture,
        android.graphics.Rect((picture.width * 0.1f).toInt(), (picture.height * 0.47f).toInt(), (picture.width * 0.9f).toInt().coerceAtLeast(1), (picture.height * 0.9f).toInt().coerceAtLeast(1)),
        android.graphics.Rect(0, 0, w * k, h * k), android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG),
    )
    val px = IntArray(w * k * h * k); small.getPixels(px, 0, w * k, 0, 0, w * k, h * k)
    val parts = Array(3) { FloatArray(w * h) }
    for (y in 0 until h * k) for (x in 0 until w * k) {
        val c = px[y * w * k + x]; val at = (y / k) * w + x / k
        for (p in 0..2) parts[p][at] += ((c shr (16 - 8 * p)) and 0xFF) / (255f * k * k)
    }
    for (p in parts) repeat(3) { soften(p, w, h) }
    val out = IntArray(w * h) { i ->
        val c = FloatArray(3) { parts[it][i] }
        val grey = 0.213f * c[0] + 0.715f * c[1] + 0.072f * c[2]
        for (p in 0..2) c[p] = (grey + (c[p] - grey) * 1.5f).coerceIn(0f, 1f)
        val light = 0.213f * c[0] + 0.715f * c[1] + 0.072f * c[2]
        if (dark && light > 0.7f) for (p in 0..2) c[p] *= 0.7f / light
        if (!dark && light < 0.4f) { val add = (0.4f - light) / (1f - light); for (p in 0..2) c[p] += (1f - c[p]) * add }
        fun v(p: Int) = (c[p] * 255f + 0.5f).toInt().coerceIn(0, 255)
        (0xFF shl 24) or (v(0) shl 16) or (v(1) shl 8) or v(2)
    }
    return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
}

/** One round of a plain blur, sideways and then downwards; three of them look like a soft one. */
private fun soften(p: FloatArray, w: Int, h: Int, r: Int = 4) {
    val t = FloatArray(p.size)
    for (y in 0 until h) for (x in 0 until w) { var s = 0f; for (d in -r..r) s += p[y * w + (x + d).coerceIn(0, w - 1)]; t[y * w + x] = s / (2 * r + 1) }
    for (y in 0 until h) for (x in 0 until w) { var s = 0f; for (d in -r..r) s += t[(y + d).coerceIn(0, h - 1) * w + x]; p[y * w + x] = s / (2 * r + 1) }
}

/**
 * The palette for what lies right on a sharp picture (a game page held sideways): denser glass, and on Light a darker
 * second text colour, so buttons and small words read on any picture.
 */
fun FirePal.onArt(): FirePal = copy(
    glass = if (mode == FireMode.Amoled) glass else glass.copy(alpha = 0.82f),
    sub = if (isDark) sub else tint(Color(0xFF6A4C3B)),
)

/** A label right on a sharp picture, in the glass of the round buttons: the platform's name, the clock with the battery. [pal] is [onArt]. */
@Composable
fun FireArtLabel(pal: FirePal, modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier.height(30.dp).background(pal.glass, RoundedCornerShape(50)).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically, content = content,
    )
}

/** The soft halo behind a game's name on the picture: a wide one and a close one. Text takes one shadow, so the name is drawn twice, the first time only for its halo. */
@Composable
fun fireHalos(pal: FirePal): Pair<Shadow, Shadow> = with(LocalDensity.current) {
    Shadow(pal.bg.copy(alpha = 0.75f), blurRadius = 16.dp.toPx()) to Shadow(pal.bg.copy(alpha = 0.45f), blurRadius = 4.5.dp.toPx())
}

/**
 * The words under the cover in the middle of Showcase held upright, which is the game's page there too: the dots with the
 * game's number, the name, when it was last played ([status]), its facts in [line], up to three lines of the [summary],
 * all centred. It is always [FireLogoSpec.WORDS] high, whatever a game has, so neither the cover above it nor the name
 * moves from game to game. A name of two lines takes its room from the summary.
 */
@Composable
fun FireGameWords(
    title: String,
    /** The place of the game in its list, from 0, and how many there are. */
    at: Int,
    count: Int,
    status: String,
    line: String?,
    summary: String?,
    pal: FirePal,
    modifier: Modifier = Modifier,
    /** The ember of the status line: lit when the game was played. */
    lit: Boolean = true,
) {
    Column(modifier.fillMaxWidth().height(FireLogoSpec.WORDS), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.height(20.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            for (i in (at - 3).coerceAtLeast(0)..(at + 3).coerceAtMost(count - 1)) FireEmberDot(i == at, pal, size = if (i == at) 8.dp else 6.dp)
            BasicText("${at + 1} / $count", Modifier.padding(start = 8.dp), style = fireText(FireType.SMALL, pal.sub), maxLines = 1)
        }
        BasicText(
            title, Modifier.padding(top = 6.dp), maxLines = 2, overflow = TextOverflow.Ellipsis,
            style = fireTitle(26.sp, pal.text).copy(lineHeight = 30.sp, textAlign = TextAlign.Center),
        )
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            FireEmberDot(lit, pal)
            BasicText(status, style = fireText(FireType.SMALL, pal.sub), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (!line.isNullOrBlank()) BasicText(line, Modifier.padding(top = 8.dp), style = fireText(14.sp, pal.text, FontWeight.Medium).copy(textAlign = TextAlign.Center), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (!summary.isNullOrBlank()) BasicText(
            summary, Modifier.padding(top = 8.dp).weight(1f, fill = false), maxLines = 3, overflow = TextOverflow.Ellipsis,
            style = fireText(14.5f.sp, pal.text.copy(alpha = 0.88f), FontWeight.Normal).copy(lineHeight = 20.5f.sp, textAlign = TextAlign.Center),
        )
    }
}

/**
 * A game's page held upright, below the header: the [cover] in the middle, below it the name, when it was last played
 * ([status]), the facts and the summary, all centred as one group between the header and the buttons. The cover has the
 * same size for every game, with or without details ([FireLogoSpec.UPRIGHT_COVER] of the width); only on a screen too short for the
 * cover and all the text it is smaller, and then for every game. The buttons (Play as wide as it gets, the star, the
 * menu) are near the thumb, at the same height as in Showcase. A cover carries the game's logo already, so [logoBox] is
 * only drawn without one. Behind it goes the picture as everywhere else, blurred and toned down (FireBackdrop).
 *
 * [cover] fills what it is given. [logoBox] gets the width and height of the logo box: a [FireLogoBox] with center = true.
 */
@Composable
fun FireGameUpright(
    title: String,
    facts: List<FireFact>,
    summary: String?,
    status: String?,
    pal: FirePal,
    modifier: Modifier = Modifier,
    /** The ember of the status line: lit when the game was played. */
    lit: Boolean = true,
    /** As Showcase held upright, so the buttons stay in the same place when a game's page opens. */
    side: Dp = 20.dp,
    /** From the buttons to the bottom of the page. The default is where Play sits in Showcase, above its row of buttons; with a hint bar under the page it is less (14). */
    bottom: Dp = 96.dp,
    /** The cover's width by its height. */
    aspect: Float = 2f / 3f,
    cover: (@Composable (Modifier) -> Unit)?,
    logoBox: @Composable (Dp, Dp) -> Unit,
    buttons: @Composable RowScope.() -> Unit,
) {
    Column(modifier.fillMaxSize().padding(bottom = bottom)) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val room = maxHeight
            val logoW = minOf(maxWidth * FireLogoSpec.UPRIGHT_SHARE, FireLogoSpec.UPRIGHT_W)
            // sized for 2:3 and for all the text there can be, so it is the same whatever a game has
            val coverW = minOf(maxWidth * FireLogoSpec.UPRIGHT_COVER, (room - FireLogoSpec.UPRIGHT_TEXT).coerceAtLeast(120.dp) * (2f / 3f), 380.dp)
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = room).padding(horizontal = side),
                verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (cover != null) {
                    val shape = RoundedCornerShape(FireSpec.TILE_RADIUS)
                    cover(Modifier.size(coverW, coverW / aspect).shadow(16.dp, shape))
                    BasicText(
                        title, Modifier.padding(top = 20.dp), maxLines = 2, overflow = TextOverflow.Ellipsis,
                        style = fireTitle(30.sp, pal.text).copy(lineHeight = 34.sp, textAlign = TextAlign.Center),
                    )
                } else logoBox(logoW, FireLogoSpec.UPRIGHT_H)
                if (status != null) Row(Modifier.padding(top = if (cover != null) 12.dp else 24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FireEmberDot(lit, pal)
                    BasicText(status, style = fireText(FireType.SMALL, pal.sub), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                // four facts do not fit beside each other: two and two
                facts.chunked(if (facts.size == 4) 2 else 3).forEach { line ->
                    Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        line.forEach { f ->
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                BasicText(f.label, style = fireText(FireType.CAPS, pal.sub), maxLines = 1)
                                Spacer(Modifier.height(2.dp))
                                BasicText(f.value, style = fireText(FireType.ROW, pal.text, FontWeight.SemiBold).copy(textAlign = TextAlign.Center), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                if (!summary.isNullOrBlank()) BasicText(
                    summary, Modifier.padding(top = 14.dp, start = 8.dp, end = 8.dp),
                    style = fireText(15.sp, pal.text.copy(alpha = 0.88f), FontWeight.Normal).copy(lineHeight = 21.5.sp, textAlign = TextAlign.Center), maxLines = 3, overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(start = side, end = side, top = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, content = buttons)
    }
}

/** The cover of a game page: 300 by 400, rounded, on a deep shadow with a thin warm edge. */
@Composable
fun FireBigCover(pal: FirePal, modifier: Modifier = Modifier, art: @Composable BoxScope.() -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Box(modifier.size(300.dp, 400.dp).shadow(30.dp, shape).clip(shape).background(pal.solid), content = art)
}
