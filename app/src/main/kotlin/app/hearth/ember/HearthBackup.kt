package app.hearth.ember

import android.content.Context
import android.net.Uri
import android.os.SystemClock
import android.provider.DocumentsContract

/**
 * Reads Hearth's look from its newest backup in Documents/Hearth (hearth-backup-<date>.json).
 * Ember only sees the folder the player picked once, through Android's folder picker; it never asks for storage access.
 * Hearth writes its settings first, so the theme, accent and button layout sit at the start of the file:
 * Ember reads only that part, and only again when a newer backup appears.
 */
object HearthBackup {
    /** Where the picker opens: Documents/Hearth on the device's own storage. */
    val initialFolder: Uri = DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", "primary:Documents/Hearth")

    data class Found(val look: HearthLook, val name: String)

    private var lastCheck = 0L
    private var cached: Found? = null
    private var cachedFor: String? = null

    /** The newest backup's look, or null without a folder or a backup. Checked at most every few seconds. */
    fun read(ctx: Context, prefs: Prefs, force: Boolean = false): Found? {
        val folder = prefs.hearthFolder
        if (folder.isEmpty()) return null
        val now = SystemClock.elapsedRealtime()
        if (!force && folder == cachedFor && now - lastCheck < 5000) return cached
        lastCheck = now
        cachedFor = folder
        cached = try { scan(ctx, Uri.parse(folder)) } catch (_: Exception) { null }
        return cached
    }

    fun forget() {
        cached = null
        cachedFor = null
    }

    private var parsedName: String? = null
    private var parsedLook: HearthLook? = null

    private fun scan(ctx: Context, tree: Uri): Found? {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        var newestName: String? = null
        var newestId: String? = null
        ctx.contentResolver.query(
            children,
            arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME),
            null, null, null,
        )?.use { c ->
            while (c.moveToNext()) {
                val name = c.getString(1) ?: continue
                // the date in the name sorts the backups, newest last
                if (name.startsWith("hearth-backup-") && name.endsWith(".json") && (newestName == null || name > newestName!!)) {
                    newestName = name
                    newestId = c.getString(0)
                }
            }
        }
        val name = newestName ?: return null
        val id = newestId ?: return null
        if (name == parsedName && parsedLook != null) return Found(parsedLook!!, name)
        val head = ctx.contentResolver.openInputStream(DocumentsContract.buildDocumentUriUsingTree(tree, id))?.use { input ->
            val buf = ByteArray(64 * 1024)
            var n = 0
            while (n < buf.size) {
                val r = input.read(buf, n, buf.size - n)
                if (r <= 0) break
                n += r
            }
            String(buf, 0, n, Charsets.UTF_8)
        } ?: return null
        val look = parse(ctx, head) ?: return null
        parsedName = name
        parsedLook = look
        return Found(look, name)
    }

    private fun parse(ctx: Context, head: String): HearthLook? {
        val settings = head.indexOf("\"settings\"").takeIf { it >= 0 } ?: return null
        val part = head.substring(settings)
        val theme = Regex("\"theme\"\\s*:\\s*\"(\\w+)\"").find(part)?.groupValues?.get(1) ?: return null
        val accent = Regex("\"accent\"\\s*:\\s*(\\d+)").find(part)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val nintendo = Regex("\"nintendoLayout\"\\s*:\\s*(true|false)").find(part)?.groupValues?.get(1) == "true"
        val mode = when (theme.uppercase()) {
            "LIGHT" -> ThemeMode.LIGHT
            "AMOLED" -> ThemeMode.AMOLED
            "SYSTEM" -> if ((ctx.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                android.content.res.Configuration.UI_MODE_NIGHT_YES) ThemeMode.DARK else ThemeMode.LIGHT
            else -> ThemeMode.DARK
        }
        return HearthLook(mode, accent, nintendo)
    }

    /** "hearth-backup-20261220-143005.json" as "20 Dec 2026, 14:30". */
    fun label(name: String): String {
        val m = Regex("hearth-backup-(\\d{4})(\\d{2})(\\d{2})-(\\d{2})(\\d{2})").find(name) ?: return name
        val (y, mo, d, h, mi) = m.destructured
        val month = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec").getOrElse(mo.toInt() - 1) { mo }
        return "${d.toInt()} $month $y, $h:$mi"
    }
}
