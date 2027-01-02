package app.hearth.ember

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty
import app.hearth.ember.firelight.FireControllerMode

/** The theme is saved by its place here: a new one only ever goes at the end. */
enum class ThemeMode {
    LIGHT, DARK, AMOLED, SYSTEM;

    /** What is drawn: "Follow system" is Light or Dark, whichever Android shows ([dark]). */
    fun shown(dark: Boolean): ThemeMode = if (this != SYSTEM) this else if (dark) DARK else LIGHT
}

/** Whether Android shows its dark theme now. */
val Context.systemDark: Boolean get() = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

/** Ember's own settings. The keyboard reads them each time it opens, the settings screen writes them. */
class Prefs(ctx: Context) {
    private val language = ctx.applicationContext.resources.configuration.locales[0].language
    private val p: SharedPreferences = ctx.applicationContext.getSharedPreferences("ember", Context.MODE_PRIVATE)

    init {
        if (!p.contains("hearthLayout")) firstStartOf020()
        // up to 0.3.0-rc8 the layout was only saved when it was tapped: whoever has finished the setup keeps the one they have
        if (p.getBoolean("setupDone", false) && !p.contains("layout")) p.edit().putString("layout", LetterLayout.QWERTY.name).apply()
    }

    /**
     * Both Hearth switches are off on a new install. Up to 0.1.0-beta5 Ember followed Hearth unless told otherwise, so
     * who used it before keeps that, and the button layout they had.
     */
    private fun firstStartOf020() {
        val before = p.getBoolean("setupDone", false)
        val layout = p.getInt("buttonLayout", 0) // 0 the same as Hearth, 1 confirm on the right, 2 at the bottom
        p.edit()
            .putBoolean("matchHearth", p.getBoolean("matchHearth", before))
            .putBoolean("hearthLayout", before && layout == 0)
            .putBoolean("confirmRight", layout == 1)
            .putBoolean("lettersSwapped", layout == 1)
            .remove("buttonLayout")
            // "lastKey" was saved from every field, passwords too
            .remove("lastKey")
            .apply()
    }

    // Look
    /** Use Hearth's colours. Ember's own theme and accent stay saved. */
    var matchHearth by bool("matchHearth", false)
    var themeIndex by int("theme", 1)
    var accent by int("accent", 0)
    /** 0 small, 1 medium, 2 large */
    var keySize by int("keySize", 1)
    /** The chosen letter layout: QWERTY, QWERTZ or AZERTY (LetterLayout), or "" while nobody chose one. */
    var layout by str("layout", "")
    /** The letters in use: the chosen ones, else those for the device's language. */
    val letters: LetterLayout get() = if (layout.isNotEmpty()) LetterLayout.of(layout) else LetterLayout.forLanguage(language)
    /** The emoji typed last, newest first, separated by spaces: only emoji, never text. */
    var recentEmoji by str("recentEmoji", "")
    /** Clipboard history beside the edit tools: off at first. What is copied stays in memory only, for an hour. */
    var clipHistory by bool("clipHistory", false)
    var showHints by bool("showHints", true)
    /** "Key popups": the letter under a finger stands larger above its key. */
    var keyPopups by bool("keyPopups", true)

    // Typing
    var autoCaps by bool("autoCaps", true)
    var doubleSpace by bool("doubleSpace", true)

    // Controller
    /** Use Hearth's confirm button. Ember's own choice, confirmRight, stays saved. */
    var hearthLayout by bool("hearthLayout", false)
    /** Ember's own choice: KEYCODE_BUTTON_B confirms and A goes back, instead of the other way round. */
    var confirmRight by bool("confirmRight", false)
    /** The letters printed on the buttons are not the ones Android reports: A says B, X says Y, and the other way round. */
    var lettersSwapped by bool("lettersSwapped", false)
    var holdXRepeat by bool("holdXRepeat", true)
    /** "Controller": Auto, On or Off, by its place. Decides whether a narrow screen shows button hints or touch buttons. */
    private var controllerIndex by int("controllerMode", 0)
    var controllerMode: FireControllerMode
        get() = FireControllerMode.entries.getOrElse(controllerIndex) { FireControllerMode.Auto }
        set(v) { controllerIndex = v.ordinal }
    var stickMoves by bool("stickMoves", true)
    var triggersCursor by bool("triggersCursor", true)
    /** Holding the D-pad or the stick moves faster the longer it is held. */
    var speedUp by bool("speedUp", true)
    var wrapRows by bool("wrapRows", true)
    var startLastKey by bool("startLastKey", false)
    /** Where the focus was, as "row:column"; only kept while startLastKey is on, and never from a password field. */
    var lastKey by str("lastKeyPosition", "")

    // Sound & feel
    var haptics by bool("haptics", true)
    var clickSound by bool("clickSound", false)

    /** "Interface sounds": Firelight's menu sounds in the settings, setup and tour. Saved under its first name, so nobody's choice is lost. */
    var menuSounds by bool("menuSounds", true)

    /** Ember's sounds as loud as Hearth's Sound volume (only while Hearth is installed); off: Android's media volume. */
    var followHearthVolume by bool("followHearthVolume", false)

    var setupDone by bool("setupDone", false)

    /** The last look Hearth sent (see HearthLook.save) and its confirm button: "bottom", "right" or "". */
    var hearthLook by str("hearthLook", "")
    var hearthConfirm by str("hearthConfirm", "")
    /** The letter printed on that button, as Hearth sent it: "A", "B", or "" (nobody answered there yet, or an older Hearth). */
    var hearthLetter by str("hearthLetter", "")

    /** Hearth's button layout is in use: Hearth is there and says which button confirms. */
    val hearthSetsConfirm: Boolean get() = hearthLayout && hearthConfirm.isNotEmpty() && HearthTheme.status != HearthTheme.Status.MISSING
    /** Hearth also says what is printed on it. Without that Ember's own letter counts, and can be changed. */
    val hearthSetsLetter: Boolean get() = hearthSetsConfirm && hearthLetter.isNotEmpty()

    /** Hearth's last "Sound volume" (0 to 100), or -1 when Hearth sent none. */
    var hearthVolume by int("hearthVolume", -1)

    /** The backup folder of 0.1.0-beta5, until OldHearthFolder has given it back. */
    var oldHearthFolder by str("hearthFolder", "")

    var theme: ThemeMode
        get() = ThemeMode.entries.getOrElse(themeIndex) { ThemeMode.DARK }
        set(v) { themeIndex = v.ordinal }

    private fun bool(k: String, d: Boolean) = object : ReadWriteProperty<Any?, Boolean> {
        override fun getValue(thisRef: Any?, property: KProperty<*>) = p.getBoolean(k, d)
        override fun setValue(thisRef: Any?, property: KProperty<*>, value: Boolean) { p.edit().putBoolean(k, value).apply() }
    }
    private fun int(k: String, d: Int) = object : ReadWriteProperty<Any?, Int> {
        override fun getValue(thisRef: Any?, property: KProperty<*>) = p.getInt(k, d)
        override fun setValue(thisRef: Any?, property: KProperty<*>, value: Int) { p.edit().putInt(k, value).apply() }
    }
    private fun str(k: String, d: String) = object : ReadWriteProperty<Any?, String> {
        override fun getValue(thisRef: Any?, property: KProperty<*>) = p.getString(k, d) ?: d
        override fun setValue(thisRef: Any?, property: KProperty<*>, value: String) { p.edit().putString(k, value).apply() }
    }
}

/** What the keyboard and the settings screen look like right now, which button confirms, and what is printed on the buttons. */
data class Look(val pal: Pal, val confirmRight: Boolean, val lettersSwapped: Boolean) {
    /** The letter printed on the button that does this. */
    fun letter(p: Pad): String {
        val code = when (p) {
            Pad.CONFIRM -> if (confirmRight) "B" else "A"
            Pad.BACK -> if (confirmRight) "A" else "B"
            Pad.X -> if (confirmRight) "Y" else "X"
            Pad.Y -> if (confirmRight) "X" else "Y"
            else -> return p.name
        }
        if (!lettersSwapped) return code
        return when (code) { "A" -> "B"; "B" -> "A"; "X" -> "Y"; else -> "X" }
    }
}

/** From Ember's settings alone, so it is quick; HearthTheme keeps what Hearth sent there. [dark]: Android shows its dark theme, for "Follow system" ([systemDark]). */
fun resolveLook(prefs: Prefs, dark: Boolean): Look {
    val pal = (if (prefs.matchHearth) HearthLook.load(prefs.hearthLook)?.pal else null) ?: palette(prefs.theme.shown(dark), prefs.accent)
    val right = when (if (prefs.hearthLayout) prefs.hearthConfirm else "") {
        "bottom" -> false
        "right" -> true
        else -> prefs.confirmRight
    }
    val swapped = if (prefs.hearthSetsLetter) prefs.hearthLetter != (if (right) "B" else "A") else prefs.lettersSwapped
    return Look(pal, right, swapped)
}

/**
 * How loud Ember's sounds are next to the media volume: Android's media volume alone (1), or, with "Follow Hearth's
 * Sound volume" on and Hearth installed, Hearth's Sound volume.
 */
fun emberVolume(prefs: Prefs): Float {
    val v = prefs.hearthVolume
    return if (prefs.followHearthVolume && HearthTheme.installed && v >= 0) v / 100f else 1f
}
