package app.hearth.ember

import android.content.Context
import android.content.res.Configuration
import android.database.ContentObserver
import android.database.Cursor
import android.net.Uri
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import java.util.concurrent.Executors

/** What Hearth last sent: its colours, the names of its theme and accent, and which button confirms ("" when it did not say). */
data class HearthLook(val pal: Pal, val mode: String, val accentName: String) {
    /** One line for Ember's settings, so the last look can be drawn at once the next time. */
    fun save(): String = listOf(
        mode, accentName, if (pal.dark) "1" else "0",
        pal.bg.hex(), pal.surface.hex(), pal.surface2.hex(), pal.text.hex(), pal.sub.hex(), pal.line.hex(), pal.accent.hex(), pal.onAccent.hex(), pal.btn.hex(),
    ).joinToString("|")

    companion object {
        fun load(s: String): HearthLook? = try {
            val f = s.split("|")
            if (f.size != 12) null else {
                val c = f.drop(3).map { readColor(it) }
                HearthLook(Pal(c[0], c[1], c[2], c[3], c[4], c[6], c[7], f[2] == "1", c[8], c[5]), f[0], f[1])
            }
        } catch (_: Exception) {
            null
        }
    }
}

private fun Color.hex(): String = "#%08X".format(toArgb())

/** "#AARRGGBB", and nothing else. */
private fun readColor(s: String): Color {
    require(s.length == 9 && s[0] == '#')
    return Color(s.substring(1).toLong(16))
}

/**
 * Follows Hearth's theme and button layout (Hearth 0.2.0 or newer). Hearth sets them, Ember only reads them, through
 * Hearth's read-only provider. The question is always asked on another thread and the last answer is kept in Ember's
 * settings, so neither the keyboard nor the settings ever wait for Hearth.
 */
object HearthTheme {
    enum class Status { UNKNOWN, FOUND, MISSING }

    private val uri: Uri = Uri.parse("content://${BuildConfig.HEARTH_PACKAGE}.theme/current")
    private val io = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    // everything below is only touched on the main thread
    var status = Status.UNKNOWN
        private set
    /** Hearth is there, but too old to answer. */
    var installed = false
        private set
    private val listeners = mutableSetOf<() -> Unit>()
    private val visible = mutableSetOf<Any>()
    private var observing = false
    private var running = false
    private var again = false

    fun addListener(l: () -> Unit) { listeners += l }
    fun removeListener(l: () -> Unit) { listeners -= l }

    /** The keyboard or the settings are on screen: ask Hearth now, and follow its changes until hide(). */
    fun show(owner: Any, ctx: Context, prefs: Prefs) {
        visible += owner
        refresh(ctx, prefs)
    }

    fun hide(owner: Any, ctx: Context) {
        visible -= owner
        if (visible.isEmpty() && observing) {
            observing = false
            observer?.let { o -> runCatching { ctx.applicationContext.contentResolver.unregisterContentObserver(o) } }
            observer = null
        }
    }

    fun refresh(ctx: Context, prefs: Prefs) {
        if (running) { again = true; return }
        running = true
        val app = ctx.applicationContext
        val dark = (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        io.execute {
            runCatching { OldHearthFolder.takeOver(app, prefs) }
            val answer = ask(app, dark)
            val there = answer != null || isInstalled(app)
            main.post {
                running = false
                status = if (answer != null) Status.FOUND else Status.MISSING
                installed = there
                if (answer != null) {
                    prefs.hearthLook = answer.look.save()
                    prefs.hearthConfirm = answer.confirm
                    prefs.hearthLetter = answer.letter
                    prefs.hearthVolume = answer.volume ?: -1
                    observe(app, prefs)
                }
                listeners.toList().forEach { it() }
                if (again) { again = false; refresh(ctx, prefs) }
            }
        }
    }

    private var observer: ContentObserver? = null

    private fun observe(app: Context, prefs: Prefs) {
        if (observing || visible.isEmpty()) return
        val o = object : ContentObserver(main) {
            override fun onChange(selfChange: Boolean) = refresh(app, prefs)
        }
        try {
            app.contentResolver.registerContentObserver(uri, true, o)
            observer = o
            observing = true
        } catch (_: Exception) {
            // since Android 8 this can fail when the provider is not there (any more); the next answer tries again
        }
    }

    /** Hearth's look, its confirm button, the letter on it ("" when Hearth doesn't say) and its sound volume (0 to 100, null from an older Hearth). */
    private class Answer(val look: HearthLook, val confirm: String, val letter: String, val volume: Int?)

    /** Hearth's answer, or null when there is no usable one. */
    private fun ask(app: Context, dark: Boolean): Answer? {
        val cancel = CancellationSignal()
        val stop = Runnable { cancel.cancel() }
        main.postDelayed(stop, 3000)
        return try {
            val q = uri.buildUpon().appendQueryParameter("dark", if (dark) "1" else "0").build()
            app.contentResolver.query(q, null, null, null, null, cancel)?.use { c -> if (c.moveToFirst()) read(c) else null }
        } catch (_: Exception) {
            null
        } finally {
            main.removeCallbacks(stop)
        }
    }

    private fun read(c: Cursor): Answer? {
        fun text(name: String): String? = c.getColumnIndex(name).takeIf { it >= 0 }?.let { c.getString(it) }
        fun color(name: String): Color = readColor(requireNotNull(text(name)))
        if ((text("format")?.toIntOrNull() ?: 0) < 1) return null
        val pal = Pal(
            color("bg"), color("surface"), color("surface2"), color("text"), color("sub"), color("accent"), color("onAccent"),
            text("isDark") == "1", color("btn"), color("line"),
        )
        // the names go into one saved line, which is split at "|"
        val look = HearthLook(pal, text("mode").orEmpty().replace("|", ""), text("accentName").orEmpty().replace("|", ""))
        val confirm = text("confirm").orEmpty().takeIf { it == "bottom" || it == "right" }.orEmpty()
        // Hearth's "Sound volume", which Ember's key sounds follow (the column came with Hearth 0.3.0)
        val volume = text("soundVolume")?.toIntOrNull()?.coerceIn(0, 100)
        // what is printed on that button (the column came with Hearth's kit 32; empty while nobody answered there)
        val letter = text("confirmLetter").orEmpty().takeIf { it == "A" || it == "B" }.orEmpty()
        return Answer(look, confirm, letter, volume)
    }

    private fun isInstalled(app: Context): Boolean = try {
        app.packageManager.getPackageInfo(BuildConfig.HEARTH_PACKAGE, 0)
        true
    } catch (_: Exception) {
        false
    }
}
