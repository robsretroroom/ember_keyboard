package app.hearth.ember.firelight

import org.json.JSONObject

// The one Hearth folder: how every app of the suite spells it. Same file in all four apps and checked like the kit, see
// FireSpec.kt; the rules are in docs/FIRELIGHT.md, "The Hearth folder". Only names and the format of suite.json, nothing
// here touches a file, so it works with real paths (Hearth) and with document links (Cauldron).
//
//   <internal storage or SD card>/Hearth/
//     Roms/<platform>/   the games
//     Roms/bios/         BIOS files
//     Saves/             Cauldron's save backups: Cauldron creates and writes it
//     Backups/           each app's own backups, <app>-backup-*.json
//     Shared/            each app's own shared file, <app>-shared.json
//     suite.json         the marker

object HearthFolder {
    const val NAME = "Hearth"
    const val ROMS = "Roms"
    const val BIOS = "bios"
    const val SAVES = "Saves"
    const val BACKUPS = "Backups"
    const val SHARED = "Shared"
    const val MARKER = "suite.json"

    /** The format of suite.json. An app never rewrites a file with a higher one, but still uses the folder. */
    const val FORMAT = 1

    const val HEARTH_SHARED = "hearth-shared.json"
    const val CAULDRON_SHARED = "cauldron-shared.json"

    /** Where Hearth kept its backups and both apps their shared files before: Documents/Hearth. Still read, and written for a few versions. */
    const val OLD_PARENT = "Documents"

    /** Columns of Hearth's answer on content://<Hearth's package>.theme/current: the Hearth folder, and the folder of the games. Full paths, "" when there is none. */
    const val COLUMN_FOLDER = "folder"
    const val COLUMN_GAMES = "romRoot"

    /** The volume of the internal storage, as in Android's document links ("primary:Hearth/Roms"). An SD card has its own, such as "1234-5678". */
    const val PRIMARY = "primary"

    /** What the name of an app's backups starts with: "hearth-backup-". [app] is "hearth", "cauldron", "ember" or "wildfire". */
    fun backupPrefix(app: String) = "$app-backup-"

    /** Where the games are when they are not in Roms: a volume and the path on it, without slashes at the ends. */
    data class Games(val volume: String, val path: String) {
        /** The id of a document link to the folder: "primary:MyGames". */
        val documentId: String get() = "$volume:$path"
    }

    /** suite.json. [games] is null when they are in Roms. */
    data class Marker(val format: Int, val games: Games?)

    /** Whether a folder called [name] is a Hearth folder: it has the marker, or, from before there was one, a folder Roms. [has] tells whether something is in it. */
    fun isHearthFolder(name: String, has: (String) -> Boolean): Boolean = name.equals(NAME, true) && (has(MARKER) || has(ROMS))

    /** Null when [text] is no marker (broken, half-written, something else): then the app may write a new one. */
    fun read(text: String): Marker? = runCatching {
        val o = JSONObject(text)
        val format = o.getInt("format")
        val g = o.optJSONObject("games")
        val volume = g?.optString("volume").orEmpty()
        val path = g?.optString("path").orEmpty().trim('/')
        Marker(format, if (volume.isBlank() || path.isBlank()) null else Games(volume, path))
    }.getOrNull()

    /** The text of suite.json with [games]. Fields of [old] that this version does not know stay. Write it to a new file first and rename that. */
    fun write(games: Games?, old: String? = null): String {
        val o = old?.let { runCatching { JSONObject(it) }.getOrNull() } ?: JSONObject()
        o.put("format", FORMAT)
        if (games == null) o.remove("games") else o.put("games", JSONObject().put("volume", games.volume).put("path", games.path.trim('/')))
        return o.toString(2)
    }
}
