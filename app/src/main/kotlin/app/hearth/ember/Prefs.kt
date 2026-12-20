package app.hearth.ember

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.net.Uri
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

enum class ThemeMode { LIGHT, DARK, AMOLED }

/** Ember's own settings. The keyboard reads them each time it opens, the settings screen writes them. */
class Prefs(ctx: Context) {
    private val p: SharedPreferences = ctx.applicationContext.getSharedPreferences("ember", Context.MODE_PRIVATE)

    // Look
    var matchHearth by bool("matchHearth", true)
    var themeIndex by int("theme", 1)
    var accent by int("accent", 0)
    /** 0 small, 1 medium, 2 large */
    var keySize by int("keySize", 1)
    var showHints by bool("showHints", true)

    // Typing
    var autoCaps by bool("autoCaps", true)
    var doubleSpace by bool("doubleSpace", true)

    // Controller
    /** 0 the same as Hearth, 1 Switch layout (confirm on the right), 2 Xbox layout (confirm at the bottom) */
    var buttonLayout by int("buttonLayout", 0)
    var holdXRepeat by bool("holdXRepeat", true)
    var stickMoves by bool("stickMoves", true)
    var triggersCursor by bool("triggersCursor", true)
    var startLastKey by bool("startLastKey", false)
    var lastKey by str("lastKey", "")

    // Sound & feel
    var haptics by bool("haptics", true)
    var clickSound by bool("clickSound", false)

    var setupDone by bool("setupDone", false)

    /** The Documents/Hearth folder the player picked, as a document tree address; "" until picked. */
    var hearthFolder by str("hearthFolder", "")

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

/** Hearth's theme, accent and button layout, as Hearth shares them. */
data class HearthLook(val theme: ThemeMode, val accent: Int, val nintendo: Boolean)

/**
 * Hearth shares its look through a small read-only provider, content://app.hearth.home.ember/look,
 * with one row: theme (LIGHT, DARK, AMOLED or SYSTEM), accent (0 to 10) and nintendo (1 when confirm is the right button).
 * Older Hearth builds have no provider; then Ember uses its own settings.
 */
object HearthLink {
    const val PACKAGE = "app.hearth.home"
    private val uri: Uri = Uri.parse("content://app.hearth.home.ember/look")

    fun read(ctx: Context): HearthLook? = try {
        ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
            if (!c.moveToFirst()) null else {
                val theme = when (c.getString(c.getColumnIndexOrThrow("theme")).uppercase()) {
                    "LIGHT" -> ThemeMode.LIGHT
                    "AMOLED" -> ThemeMode.AMOLED
                    "SYSTEM" -> if (systemDark(ctx)) ThemeMode.DARK else ThemeMode.LIGHT
                    else -> ThemeMode.DARK
                }
                HearthLook(theme, c.getInt(c.getColumnIndexOrThrow("accent")), c.getInt(c.getColumnIndexOrThrow("nintendo")) != 0)
            }
        }
    } catch (_: Exception) {
        null
    }

    /** Hearth's release build, or its debug build from the rolling latest-debug release. */
    fun installed(ctx: Context): Boolean = listOf(PACKAGE, "$PACKAGE.debug").any {
        try {
            ctx.packageManager.getPackageInfo(it, 0)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun systemDark(ctx: Context) =
        (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
}

/** What the keyboard and the settings screen look like right now, and which button confirms. */
data class Look(val pal: Pal, val nintendo: Boolean, val fromHearth: Boolean)

fun resolveLook(ctx: Context, prefs: Prefs): Look {
    // Hearth itself when it can share its look, otherwise Hearth's newest backup
    val h = if (prefs.matchHearth || prefs.buttonLayout == 0) HearthLink.read(ctx) ?: HearthBackup.read(ctx, prefs)?.look else null
    val useHearthLook = prefs.matchHearth && h != null
    val theme = if (useHearthLook) h!!.theme else prefs.theme
    val accent = if (useHearthLook) h!!.accent else prefs.accent
    val nintendo = when (prefs.buttonLayout) {
        1 -> true
        2 -> false
        else -> h?.nintendo ?: false
    }
    return Look(palette(theme, accent), nintendo, useHearthLook)
}
