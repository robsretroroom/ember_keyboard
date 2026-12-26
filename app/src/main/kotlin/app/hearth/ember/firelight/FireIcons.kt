package app.hearth.ember.firelight

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Firelight kit, part 8 of 26: the shared icons, line icons on a 24 grid. Same file in all five apps, see FireSpec.kt.
// These are Hearth's icons; Cauldron's FlintIcons and Wildfire's Icons are copies of them and move here.

object FireIcons {
    val apps = listOf("M4 4h6.5v6.5H4z", "M13.5 4H20v6.5h-6.5z", "M4 13.5h6.5V20H4z", "M13.5 13.5H20V20h-6.5z")
    val settings = listOf("M4 7h9M17 7h3M4 17h3M11 17h9", "M13 7a2 2 0 1 0 4 0a2 2 0 1 0 -4 0", "M7 17a2 2 0 1 0 4 0a2 2 0 1 0 -4 0")
    val search = listOf("M4 11a7 7 0 1 0 14 0a7 7 0 1 0 -14 0", "M20 20l-4-4")
    val cards = listOf("M9 5h6a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H9a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z", "M3.5 8v8M20.5 8v8")
    val list = listOf("M4 6h16M4 12h16M4 18h16")
    val calendar = listOf("M6.5 5h11A2.5 2.5 0 0 1 20 7.5v10a2.5 2.5 0 0 1-2.5 2.5h-11A2.5 2.5 0 0 1 4 17.5v-10A2.5 2.5 0 0 1 6.5 5z", "M4 10h16M9 3v4M15 3v4")
    val tag = listOf("M4 12V5h7l9 9-7 7z", "M8.5 8.5h.01")
    val developer = listOf("M8 8l-4 4 4 4M16 8l4 4-4 4")
    val publisher = listOf("M4 20V9l8-5 8 5v11z", "M10 20v-6h4v6")
    val platform = listOf("M7 9h10a4 4 0 0 1 4 4v1a3 3 0 0 1-5.4 1.8L15 15H9l-.6.8A3 3 0 0 1 3 14v-1a4 4 0 0 1 4-4z", "M8 11.5v3M6.5 13h3", "M16 12.5h.01M18 13.5h.01")
    val plus = listOf("M12 5v14M5 12h14")
    val addPlatform = listOf("M5 12h14a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-3a2 2 0 0 1 2-2z", "M12 3v6M9 6h6")
    val star = listOf("M12 3.2l2.6 5.500 6 .8-4.400 4.200 1.100 6-5.300-2.900-5.300 2.900 1.100-6L3.400 9.500l6-.8z")
    val more = listOf("M5 12h.01M12 12h.01M19 12h.01")
    val layers = listOf("M12 4l8 4.5-8 4.5-8-4.5z", "M4 12.5l8 4.5 8-4.5", "M4 16.5l8 4.5 8-4.5")
    val close = listOf("M6 6l12 12M18 6L6 18")
    val back = listOf("M15 5l-7 7 7 7")
    val appsStack = listOf("M9 8.5A1.5 1.5 0 0 1 10.5 7h7A1.5 1.5 0 0 1 19 8.5v7a1.5 1.5 0 0 1-1.5 1.5h-7A1.5 1.5 0 0 1 9 15.5z", "M15 17v.5A1.5 1.5 0 0 1 13.5 19h-7A1.5 1.5 0 0 1 5 17.5v-7A1.5 1.5 0 0 1 6.5 9H7")
    val battery = listOf("M8.5 4h7a2 2 0 0 1 2 2v13a2 2 0 0 1-2 2h-7a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z", "M10 4V2.5h4V4")
    // the settings cards and menus
    val folder = listOf("M3 7h6l2 2h10v10H3z")
    val image = listOf("M4 5h16v14H4z", "M4 16l5-5 4 4 3-3 4 4", "M15 9h.01")
    val chip = listOf("M7 7h10v10H7z", "M10 3v4M14 3v4M10 17v4M14 17v4M3 10h4M3 14h4M17 10h4M17 14h4")
    val theme = listOf("M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18", "M12 3v18M12 8h6M12 13h8M12 18h5")
    val pad = listOf("M3 12a5 5 0 0 1 5-5h8a5 5 0 0 1 5 5v1a4 4 0 0 1-7 2.6L13 15h-2l-1 .6A4 4 0 0 1 3 13z", "M7 10v4M5 12h4M16 11h.01M18 13h.01")
    val system = listOf("M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18", "M12 11v6M12 7.5h.01")
    val play = listOf("M8 5l11 7-11 7z")
    val home = listOf("M4 11l8-7 8 7", "M6 10v10h12V10", "M10 20v-6h4v6")
    val keys = listOf("M3 7h18v10H3z", "M7 10h.01M10 10h.01M13 10h.01M16 10h.01M8 14h8")
    val cursor = listOf("M9 4h6M9 20h6M12 4v16")
    val shield = listOf("M12 3 5 6v5c0 5 3 8 7 10 4-2 7-5 7-10V6z")
    val globe = listOf("M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18", "M3 12h18", "M12 3c3.5 3.5 3.5 14.5 0 18M12 3c-3.5 3.5-3.5 14.5 0 18")
    val up = listOf("M5 15l7-7 7 7")
    val down = listOf("M5 9l7 7 7-7")
    val check = listOf("M5 12.5l4.5 4.5L19 7.5")
    // quick menus
    /** Always the quick menu, and nothing else: a screen with the panel open at the right. */
    val quickMenu = listOf("M5.5 4h13a2.5 2.5 0 0 1 2.5 2.5v11a2.5 2.5 0 0 1-2.5 2.5h-13a2.5 2.5 0 0 1-2.5-2.5v-11a2.5 2.5 0 0 1 2.5-2.5z", "M14 4v16", "M17.1 8.5a0.4 0.4 0 1 0 0.8 0a0.4 0.4 0 1 0 -0.8 0M17.1 12a0.4 0.4 0 1 0 0.8 0a0.4 0.4 0 1 0 -0.8 0M17.1 15.5a0.4 0.4 0 1 0 0.8 0a0.4 0.4 0 1 0 -0.8 0")
    /** The same where the panel comes from below: on a phone held upright. */
    val quickMenuUpright = listOf("M6.5 3h11a2.5 2.5 0 0 1 2.5 2.5v13a2.5 2.5 0 0 1-2.5 2.5h-11a2.5 2.5 0 0 1-2.5-2.5v-13a2.5 2.5 0 0 1 2.5-2.5z", "M4 14h16", "M8.1 17.5a0.4 0.4 0 1 0 0.8 0a0.4 0.4 0 1 0 -0.8 0M11.6 17.5a0.4 0.4 0 1 0 0.8 0a0.4 0.4 0 1 0 -0.8 0M15.1 17.5a0.4 0.4 0 1 0 0.8 0a0.4 0.4 0 1 0 -0.8 0")
    val sun = listOf("M12 8a4 4 0 1 0 0 8a4 4 0 1 0 0-8", "M12 2v2M12 20v2M2 12h2M20 12h2M5 5l1.4 1.4M17.6 17.6 19 19M5 19l1.4-1.4M17.6 6.4 19 5")
    val volume = listOf("M4 9.5h3.5L12 6v12l-4.5-3.5H4z", "M15.5 9a4 4 0 0 1 0 6M18 6.5a8 8 0 0 1 0 11")
    val mute = listOf("M4 9.5h3.5L12 6v12l-4.5-3.5H4z", "M16 9l5 6M21 9l-5 6")
    val wifi = listOf("M2 9a15 15 0 0 1 20 0M5 12.5a10 10 0 0 1 14 0M8.5 16a5 5 0 0 1 7 0M12 19.5h.01")
    val bluetooth = listOf("M7 7l10 10-5 5V2l5 5L7 17")
    val moon = listOf("M20 14.5A8 8 0 0 1 9.5 4a8 8 0 1 0 10.5 10.5z")
    val lock = listOf("M5 11h14v9H5z", "M8 11V8a4 4 0 0 1 8 0v3")
    val bolt = listOf("M13 2 4 14h7l-1 8 9-12h-7z")
    val bell = listOf("M6 9a6 6 0 0 1 12 0c0 6 2.5 7.5 2.5 7.5h-17S6 15 6 9", "M10 20a2 2 0 0 0 4 0")
    val grid = listOf("M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4zM14 14h6v6h-6z")
    val appsWindow = listOf("M4 8h16v12H4z", "M7 5h10")
    val activity = listOf("M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18", "M12 7v5l3 2")
    val hide = listOf("M3 12s3.5-6 9-6 9 6 9 6-3.5 6-9 6-9-6-9-6z", "M12 9a3 3 0 1 0 0 6a3 3 0 1 0 0-6", "M4 4l16 16")
    val mask = listOf("M3 10c3-4 15-4 18 0", "M7 11a3 3 0 1 0 0 6a3 3 0 1 0 0-6", "M17 11a3 3 0 1 0 0 6a3 3 0 1 0 0-6", "M10 14h4")
    // games
    val restart = listOf("M4 12a8 8 0 1 0 2.3-5.7", "M4 4v5h5")
    val camera = listOf("M4 8h3l2-3h6l2 3h3v11H4z", "M12 10a3.5 3.5 0 1 0 0 7a3.5 3.5 0 1 0 0-7")
    val fastForward = listOf("M4 6l8 6-8 6zM12 6l8 6-8 6z")
    val touch = listOf("M9 11V5a2 2 0 0 1 4 0v6M13 10a2 2 0 0 1 4 0v1M17 11a2 2 0 0 1 4 0v3a7 7 0 0 1-7 7h-1a7 7 0 0 1-6-3l-2.5-4a2 2 0 0 1 3.4-2L9 14")
    val display = listOf("M3 5h18v12H3z", "M8 21h8")
    // the browser
    val tabs = listOf("M7 3h13v15H7z", "M4 7v14h12")
    val sliders = listOf("M4 7h10M18 7h2M4 17h4M12 17h8M14 5v4M10 15v4")
    val page = listOf("M5 3h10l4 4v14H5z", "M14 3v5h5")
    val bookmark = listOf("M6 3h12v18l-6-4-6 4z")
    val zoom = listOf("M11 4a7 7 0 1 0 0 14a7 7 0 1 0 0-14", "M20 20l-3.5-3.5M8 11h6M11 8v6")
    val translate = listOf("M4 5h8M8 3v2M5 11c2 0 5-2 6-6M7 7c1 2 3 4 6 4", "M13 21l4-10 4 10M14.5 18h5")
}

/** One icon from [FireIcons]. [label] is what TalkBack says; leave it null when a word beside the icon says it. */
@Composable
fun FireIcon(paths: List<String>, color: Color, modifier: Modifier = Modifier, size: Dp = 20.dp, stroke: Float = 1.8f, filled: Boolean = false, label: String? = null) {
    val parsed = remember(paths) { paths.map { PathParser().parsePathString(it).toPath() } }
    val m = if (label != null) modifier.semantics { contentDescription = label } else modifier
    Canvas(m.size(size)) {
        val k = this.size.minDimension / 24f
        scale(k, k, pivot = Offset.Zero) {
            parsed.forEach {
                if (filled) drawPath(it, color)
                drawPath(it, color, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}
