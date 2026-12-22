package app.hearth.ember.firelight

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
 * [title] takes its place.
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
    logo: (@Composable BoxScope.() -> Unit)? = null,
) {
    Box(modifier.size(width, height), contentAlignment = Alignment.BottomStart) {
        if (logo != null && logoAspect != null && logoAspect >= minAspect) logo()
        else BasicText(
            title,
            style = fireTitle(titleSize.sp, pal.text).copy(lineHeight = (titleSize * 0.95f).sp, letterSpacing = (-0.03).em),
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

/** The cover of a game page: 300 by 400, rounded, on a deep shadow with a thin warm edge. */
@Composable
fun FireBigCover(pal: FirePal, modifier: Modifier = Modifier, art: @Composable BoxScope.() -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Box(modifier.size(300.dp, 400.dp).shadow(30.dp, shape).clip(shape).background(pal.solid), content = art)
}
