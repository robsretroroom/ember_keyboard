package app.hearth.ember

private val linkLine = Regex("""\s*([A-Z][A-Za-z ]*: )?<?https?://\S+""")
private val copyrightLine = Regex("""\bCopyright (\([cC]\)|\[)""")

/** A title is centred in the licence files with a deep indent. */
private fun isTitle(line: String) = line.length - line.trimStart().length >= 18

/** Lines that stay on their own, whatever is above or below them. */
private fun standsAlone(line: String) = line.isBlank() || isTitle(line) || linkLine.matches(line) || copyrightLine.containsMatchIn(line)

/**
 * Splits a licence or notices file into paragraphs and joins the fixed lines of each one, so the text fills any width.
 * Titles, list entries, links and copyright lines keep their line breaks. Only line breaks and the spaces around them change, never a word.
 */
internal fun licenceParagraphs(text: String): List<String> = text.trimEnd().split("\n\n").map { block ->
    val lines = block.split("\n")
    buildString {
        lines.forEachIndexed { i, line ->
            if (i == 0) append(line.trimEnd())
            else if (standsAlone(line) || standsAlone(lines[i - 1]) || line.trimStart().startsWith("- ")) append('\n').append(line.trimEnd())
            else append(' ').append(line.trim())
        }
    }
}
