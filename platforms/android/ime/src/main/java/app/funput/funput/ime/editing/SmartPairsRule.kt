package app.funput.funput.ime.editing

/**
 * Smart bracket and quote pairs, decided from the text around the caret alone.
 *
 * Typing `(`, `[` or `{` writes its closing partner too and leaves the caret between
 * them; typing a closing bracket right before the same closing bracket steps over it
 * instead of doubling it; Backspace between an empty pair removes both halves; and
 * typing a bracket, a straight quote or a Markdown mark over a selection wraps
 * the selection (curly quotes for quotes). Mid-word editing is left alone: an opening bracket typed right
 * before a letter or digit gets no partner, because the word after it was not written
 * inside a pair. Fields the shared guard excludes never reach this rule.
 */
internal object SmartPairsRule {
    private val pairs = mapOf('(' to ')', '[' to ']', '{' to '}')
    private val wrapPairs = pairs + mapOf(
        '"' to '”', '\'' to '’', '*' to '*', '_' to '_', '~' to '~', '`' to '`',
    )
    private val wrapOpeners = mapOf('"' to '“', '\'' to '‘')
    private val emptyPairs = pairs + mapOf(
        '“' to '”', '‘' to '’', '"' to '"', '\'' to '\'',
        '*' to '*', '_' to '_', '~' to '~', '`' to '`',
    )

    /** The closing partner to write after the opening bracket [typed], or null. */
    fun autoClose(typed: Char, afterCursor: CharSequence?): Char? {
        val closing = pairs[typed] ?: return null
        val next = afterCursor?.firstOrNull()
        if (next != null && next.isLetterOrDigit()) return null
        return closing
    }

    /** Whether typing the closing bracket [typed] should step over the one after the caret. */
    fun skipsOver(typed: Char, afterCursor: CharSequence?): Boolean =
        typed in pairs.values && afterCursor?.firstOrNull() == typed

    /** The opening and closing marks wrapping a selection when [typed] is pressed, or null. */
    fun wrap(typed: Char): Pair<Char, Char>? {
        val closing = wrapPairs[typed] ?: return null
        return (wrapOpeners[typed] ?: typed) to closing
    }

    /** Whether Backspace sits between an empty pair and should remove both halves. */
    fun deletesEmptyPair(beforeCursor: CharSequence?, afterCursor: CharSequence?): Boolean {
        val opening = beforeCursor?.lastOrNull() ?: return false
        val closing = emptyPairs[opening] ?: return false
        return afterCursor?.firstOrNull() == closing
    }
}
