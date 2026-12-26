package app.hearth.ember.firelight

import androidx.compose.ui.unit.dp

// Firelight kit, part 1 of 26: the numbers.
// These 26 files (the drawing Fire*.kt files of this folder; with FireSounds.kt and HearthFolder.kt all listed in
// tools/check-firelight.sh) are the same in Hearth,
// Cauldron, Ember, Wildfire and Skewer; only the package line differs. Each app's own Firelight parts and screens live in the
// folder beside them (firelight/hearth, firelight/cauldron, firelight/ember, firelight/wildfire) and are not shared.
// Change the shared files in Hearth first, copy them to the other four apps
// unchanged and raise VERSION. tools/check-firelight.sh fails the build of an app whose copy differs from Hearth's
// (Skewer's build has no such check yet: compare there by hand).

/** The measurements of the Firelight design, shared by all five apps. */
object FireSpec {
    const val VERSION = 28

    // Focus of growing items: tiles, cards, covers.
    /** How far a focused growing item grows past its edge, at most, on each side. One uniform scale: the longer side grows this much, the shorter side a little less, so text is never stretched. */
    val GROW = 4.dp
    /** The thin ring just outside a focused growing item. */
    val RING = 1.dp
    /** How far the glow of a focused growing item reaches past its edge. */
    val GLOW = 8.dp

    // Focus of dense items: keys, list rows, tabs, menu rows, text fields, buttons in a row.
    /** The ring inside a focused dense item. Dense items do not grow and draw nothing outside themselves. */
    val INNER_RING = 2.dp

    /** The farthest any focus effect reaches past an item's edge: GROW + GLOW. */
    val REACH = 12.dp
    /** The space between growing items: twice REACH, so two neighbours' effects can never meet. */
    val GAP = 24.dp
    /** The least space between a growing item and the header, the hint bar or a screen edge. Also the padding of every grid and list, so a list does not cut the glow of its first or last row. */
    val EDGE = 12.dp

    /** Height of the header row and of the hint bar. */
    val HEADER = 56.dp
    val BAR = 56.dp

    /** A hint key of the hint bar: at least this wide and high, so it is a comfortable finger target (it can be tapped). */
    val HINT_KEY = 40.dp
    /** A hint key where room is short: inside Ember's keyboard. */
    val HINT_KEY_COMPACT = 28.dp

    val TILE_RADIUS = 22.dp
    val CARD_RADIUS = 20.dp
    val ROW_RADIUS = 16.dp
    val PILL_RADIUS = 999.dp

    /** How long focus takes to settle, with animations on. */
    /** How strong a row that can't be changed here ("Set in Hearth") is drawn; it still takes the focus. */
    const val LOCKED_ALPHA = 0.45f
    const val FOCUS_MS = 120
    /** How long the item that lost focus takes to fade back: its fill, its text and its outline together. */
    const val FOCUS_OUT_MS = 180
    /** How strong the outline and the glow of that item still are at once, next to a focused one. They fade faster than its fill, so no bare outline is left behind. */
    const val FOCUS_OUT_RING = 0.3f
}
