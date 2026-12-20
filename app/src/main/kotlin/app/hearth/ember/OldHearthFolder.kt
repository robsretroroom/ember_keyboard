package app.hearth.ember

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract

/**
 * Up to 0.1.0-beta5 Ember read Hearth's look from the backups in a folder the player picked. Hearth now tells Ember
 * directly, so this runs once after the update: it keeps the last look and button layout, then gives the folder back.
 */
object OldHearthFolder {
    fun takeOver(ctx: Context, prefs: Prefs) {
        val folder = prefs.oldHearthFolder
        if (folder.isEmpty()) return
        val tree = Uri.parse(folder)
        try {
            newestBackup(ctx, tree)?.let { keep(it, prefs) }
        } catch (_: Exception) {
            // the folder or the backup is gone: Ember's own settings apply
        }
        try { ctx.contentResolver.releasePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
        prefs.oldHearthFolder = ""
    }

    /** The start of the newest backup, where Hearth writes its settings. */
    private fun newestBackup(ctx: Context, tree: Uri): String? {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        var newest: Pair<String, String>? = null
        ctx.contentResolver.query(
            children, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_DOCUMENT_ID), null, null, null,
        )?.use { c ->
            while (c.moveToNext()) {
                val name = c.getString(0) ?: continue
                // the date in the name sorts the backups, newest last
                if (name.startsWith("hearth-backup-") && name.endsWith(".json") && name > (newest?.first ?: "")) newest = name to c.getString(1)
            }
        }
        val id = newest?.second ?: return null
        return ctx.contentResolver.openInputStream(DocumentsContract.buildDocumentUriUsingTree(tree, id))?.use { input ->
            val buf = ByteArray(64 * 1024)
            var n = 0
            while (n < buf.size) {
                val r = input.read(buf, n, buf.size - n)
                if (r <= 0) break
                n += r
            }
            String(buf, 0, n, Charsets.UTF_8)
        }
    }

    private fun keep(head: String, prefs: Prefs) {
        val part = head.indexOf("\"settings\"").takeIf { it >= 0 }?.let { head.substring(it) } ?: return
        fun value(name: String) = Regex("\"$name\"\\s*:\\s*\"?(\\w+)").find(part)?.groupValues?.get(1)
        val mode = value("theme")?.lowercase() ?: return
        val theme = when (mode) { "light" -> ThemeMode.LIGHT; "amoled" -> ThemeMode.AMOLED; else -> ThemeMode.DARK }
        val accent = value("accent")?.toIntOrNull()?.takeIf { it in accentNames.indices } ?: 0
        if (prefs.hearthLook.isEmpty()) prefs.hearthLook = HearthLook(palette(theme, accent), mode, accentNames[accent]).save()
        if (prefs.hearthLayout && prefs.hearthConfirm.isEmpty()) {
            val right = value("nintendoLayout") == "true"
            prefs.hearthConfirm = if (right) "right" else "bottom"
            prefs.confirmRight = right
            // Ember called the confirm button A until now
            prefs.lettersSwapped = right
        }
    }
}
