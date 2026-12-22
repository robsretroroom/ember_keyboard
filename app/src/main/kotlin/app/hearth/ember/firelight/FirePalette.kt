package app.hearth.ember.firelight

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

// Firelight kit, part 2 of 24: the colours. Same file in all four apps, see FireSpec.kt.

/** The three looks of Firelight. The names match the theme values Hearth sends to the other apps: Dark, Light, AMOLED. */
enum class FireMode { Dark, Light, Amoled }

/** The default accent: the warm orange of the glow and the lit embers. */
val FireEmber = Color(0xFFFF8A3D)

/**
 * Every colour a Firelight screen uses. Screens take their colours from here and nowhere else, so Light can turn focus
 * around (dark focus on a light screen) without any screen knowing about it.
 */
data class FirePal(
    val mode: FireMode,
    /** Screen background, under the artwork and the warm light. */
    val bg: Color,
    /** Glass: tiles, panels and bars over the app's own content. Opaque in AMOLED. */
    val glass: Color,
    /** Solid panels: over the game, a web page, inside the keyboard, tour cards. Never see-through. */
    val solid: Color,
    /** Thin edge of glass and solid surfaces. */
    val line: Color,
    val text: Color,
    val sub: Color,
    /** Fill of the focused item: cream on Dark and AMOLED, dark brown on Light. */
    val focusFill: Color,
    val onFocus: Color,
    val onFocusSub: Color,
    /** Small capitals on a focused item, such as CONTINUE. */
    val onFocusAccent: Color,
    /** Thin ring around a focused growing item. */
    val ring: Color,
    /** Glow around a focused growing item. */
    val glow: Color,
    /** Ring inside a focused dense item. */
    val innerRing: Color,
    /** A lit ember: on, ready, done, the current step. */
    val ember: Color,
    /** The glow around a lit ember. */
    val emberGlow: Color,
    /** An unlit coal: off, missing, a step still to come. */
    val coal: Color,
    /** The primary action (Enter, Search, Go): filled with the accent. */
    val accent: Color,
    val onAccent: Color,
    /** The layer behind dialogs, menus and tours. Light on Light, dark on Dark and AMOLED. */
    val scrim: Color,
    /** The button badge of a hint (A, B, Start). */
    val hintKey: Color,
    val onHintKey: Color,
    /** Logos: the shape, the cut-out inside it (inner flame) and the quieter parts (mountains, pot legs). */
    val mark: Color,
    val markCut: Color,
    val markDim: Color,
    /** How strong the warm light from below is, 0 to 1. None on AMOLED. */
    val warmth: Float,
) {
    val isDark: Boolean get() = mode != FireMode.Light
}

/** The palette for [mode], with [accent] tinting the glow, the embers and the primary action. */
fun firePal(mode: FireMode, accent: Color = FireEmber): FirePal {
    val onAccent = if (accent.luminance() > 0.45f) Color(0xFF2A1208) else Color(0xFFFFF3E6)
    return when (mode) {
        FireMode.Dark -> FirePal(
            mode = mode,
            bg = Color(0xFF140B08),
            glass = Color(0x9E28140C),
            solid = Color(0xFF1F120C),
            line = Color(0x24FFC496),
            text = Color(0xFFFFF3E6),
            sub = Color(0xFFE8C9AE),
            focusFill = Color(0xFFFFF1E2),
            onFocus = Color(0xFF2A1208),
            onFocusSub = Color(0xFF7A5A48),
            onFocusAccent = Color(0xFFC2410C),
            ring = accent.copy(alpha = 0.6f),
            glow = accent.copy(alpha = 0.55f),
            innerRing = accent,
            ember = accent,
            emberGlow = accent.copy(alpha = 0.7f),
            coal = Color(0xFF5A4A42),
            accent = accent,
            onAccent = onAccent,
            scrim = Color(0x9E0E0603),
            hintKey = Color(0xFFFFE7CF),
            onHintKey = Color(0xFF3A1A08),
            mark = Color(0xFFFFF6EC),
            markCut = Color(0xFF3A1A0C),
            markDim = Color(0xFFD9BBA2),
            warmth = 0.30f,
        )
        FireMode.Light -> FirePal(
            mode = mode,
            bg = Color(0xFFF4EBE1),
            glass = Color(0x9EFFFAF4),
            solid = Color(0xFFFBF4EC),
            line = Color(0x24784628),
            text = Color(0xFF2A1A12),
            sub = Color(0xFF7A5A48),
            focusFill = Color(0xFF2A1610),
            onFocus = Color(0xFFFFF1E2),
            onFocusSub = Color(0xFFE8C9AE),
            onFocusAccent = Color(0xFFFF9A55),
            ring = accent.copy(alpha = 0.45f),
            glow = accent.copy(alpha = 0.5f),
            innerRing = accent,
            ember = accent,
            emberGlow = accent.copy(alpha = 0.55f),
            coal = Color(0xFFCBB8AA),
            accent = accent,
            onAccent = onAccent,
            scrim = Color(0x99F4EBE1),
            hintKey = Color(0xFF2A1610),
            onHintKey = Color(0xFFFFE7CF),
            mark = Color(0xFF2A1610),
            markCut = Color(0xFFF4EBE1),
            markDim = Color(0xFF7A5A48),
            warmth = 0.16f,
        )
        FireMode.Amoled -> FirePal(
            mode = mode,
            bg = Color(0xFF000000),
            glass = Color(0xFF0D0907),
            solid = Color(0xFF0D0907),
            line = Color(0x1AFFBE8C),
            text = Color(0xFFFFF3E6),
            sub = Color(0xFFE8C9AE),
            focusFill = Color(0xFFFFF1E2),
            onFocus = Color(0xFF2A1208),
            onFocusSub = Color(0xFF7A5A48),
            onFocusAccent = Color(0xFFC2410C),
            ring = accent.copy(alpha = 0.6f),
            glow = accent.copy(alpha = 0.55f),
            innerRing = accent,
            ember = accent,
            emberGlow = accent.copy(alpha = 0.7f),
            coal = Color(0xFF4A3C35),
            accent = accent,
            onAccent = onAccent,
            scrim = Color(0xB3000000),
            hintKey = Color(0xFFFFE7CF),
            onHintKey = Color(0xFF3A1A08),
            mark = Color(0xFFFFF6EC),
            markCut = Color(0xFF000000),
            markDim = Color(0xFFD9BBA2),
            warmth = 0f,
        )
    }
}

/**
 * The mode for a theme name as Hearth's theme interface sends it in its "mode" column ("light", "dark", "amoled" or
 * "system"), with its "isDark" column. "system" follows [isDark]. An unknown or missing name means Dark, so a newer
 * Hearth with a theme this copy does not know never breaks an older app.
 */
fun fireModeOf(name: String?, isDark: Boolean = true): FireMode = when (name?.trim()?.lowercase()) {
    "light" -> FireMode.Light
    "amoled" -> FireMode.Amoled
    "dark" -> FireMode.Dark
    "system" -> if (isDark) FireMode.Dark else FireMode.Light
    else -> FireMode.Dark
}
