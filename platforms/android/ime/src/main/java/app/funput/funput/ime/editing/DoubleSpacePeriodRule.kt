package app.funput.funput.ime.editing

/**
 * Whether a second space should become a full stop plus a space.
 *
 * [beforeCursor] is the text immediately before the caret after the first space
 * has already been committed, so a convertible sentence ends in exactly one
 * space following a letter or digit. Addresses and links are left alone: a
 * token containing `@`, `/`, or a dot between letters/digits is far more
 * likely to be an email, URL, or domain than the end of a sentence.
 */
internal object DoubleSpacePeriodRule {
    fun shouldConvert(beforeCursor: CharSequence?): Boolean {
        val before = beforeCursor?.toString().orEmpty()
        if (before.length < 2 || !before.endsWith(' ') || before.endsWith("  ")) return false
        val last = before[before.lastIndex - 1]
        if (!last.isLetterOrDigit()) return false
        val token = before.dropLast(1).takeLastWhile { !it.isWhitespace() }
        if (token.isEmpty() || '@' in token || '/' in token || '\\' in token) return false
        // A decimal number may end a sentence; a dotted word is a domain,
        // file name, or version and is left exactly as typed.
        if (token.all { it.isDigit() || it == '.' }) return true
        return '.' !in token
    }
}
