package app.funput.funput.ime.editing

/**
 * Smart list continuation, decided from the line before the caret alone.
 *
 * Enter at the end of a list item opens the next one: bullets (`-`, `*`, `+`, `•`)
 * repeat, checkboxes (`- [ ]`, `- [x]`) reopen unchecked, numbers (`1.`, `1)`)
 * increment keeping their indent, width and spacing, and quotes (`>`, `>>`) repeat.
 * Enter on an empty item removes its marker instead of opening another, which is how
 * every list editor lets the user step out of the list. Anything else is not a list.
 */
internal object SmartListRule {
    /** What Enter should do: delete [deleteBefore] chars, or open [nextMarker] after a newline. */
    sealed interface Plan {
        /** The next item's marker, written after the newline Enter inserts. */
        data class Continue(val nextMarker: String) : Plan

        /** An empty item: remove [deleteBefore] characters (the whole line) and no newline. */
        data class RemoveMarker(val deleteBefore: Int) : Plan
    }

    private val checkbox = Regex("""^([ \t]*)([-*+•])[ \t]+\[[ xX]]([ \t]*)(.*)$""")
    private val bullet = Regex("""^([ \t]*)([-*+•])([ \t]+)(.*)$""")
    private val numbered = Regex("""^([ \t]*)(\d{1,9})([.)])([ \t]*)(.*)$""")
    private val quote = Regex("""^([ \t]*)(>+)([ \t]?)(.*)$""")
    private val bareMarker = Regex("""^[ \t]*(?:[-*+•]|\d{1,9}[.)]|>+|- \[[ xX]])[ \t]*$""")

    /**
     * The plan for Enter with [beforeCursor] before the caret, or null to leave Enter
     * alone. [truncated] says the lookback may have cut the line's start off; a marker
     * found at a cut edge could be mid-sentence, so a truncated line with no newline
     * in it never counts as a list.
     */
    fun plan(beforeCursor: CharSequence?, truncated: Boolean = false): Plan? {
        val before = beforeCursor?.toString().orEmpty()
        val lineStart = before.lastIndexOf('\n') + 1
        if (lineStart == 0 && truncated) return null
        val line = before.substring(lineStart)
        if (line.isEmpty()) return null

        checkbox.matchEntire(line)?.let { match ->
            val (indent, bulletMark, spacing, content) = match.destructured
            if (content.isBlank()) return Plan.RemoveMarker(line.length)
            // A checked box reopens unchecked; the spacing after it is kept, with a
            // single space when the item was written tight against its box.
            return Plan.Continue("$indent$bulletMark [ ]${spacing.ifEmpty { " " }}")
        }
        numbered.matchEntire(line)?.let { match ->
            val (indent, digits, separator, spacing, content) = match.destructured
            // Tight against a digit it is a decimal or a thousand separator
            // ("3.5", "1.000"), not a list item.
            if (spacing.isEmpty() && content.firstOrNull()?.isDigit() == true) return null
            if (content.isBlank()) return Plan.RemoveMarker(line.length)
            val next = (digits.toLong() + 1).toString().padStart(digits.length, '0')
            return Plan.Continue("$indent$next$separator${spacing.ifEmpty { " " }}")
        }
        bullet.matchEntire(line)?.let { match ->
            val (indent, bulletMark, spacing, content) = match.destructured
            if (content.isBlank()) return Plan.RemoveMarker(line.length)
            return Plan.Continue("$indent$bulletMark$spacing")
        }
        quote.matchEntire(line)?.let { match ->
            val (indent, marks, spacing, content) = match.destructured
            if (content.isBlank()) return Plan.RemoveMarker(line.length)
            return Plan.Continue("$indent$marks$spacing")
        }
        // A marker with nothing after it at all ("-", "3.", ">", "- [ ]") is an empty
        // item whose Enter steps out of the list rather than opening a new one.
        if (bareMarker.matches(line)) return Plan.RemoveMarker(line.length)
        return null
    }
}
