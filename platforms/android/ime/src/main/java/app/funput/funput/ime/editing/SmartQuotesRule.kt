package app.funput.funput.ime.editing

/**
 * Smart quotes and friends, decided from the text before the caret alone.
 *
 * Conservative by design — anything that could be code, an address or a flag is left
 * exactly as typed, and every transform needs its full context before it fires:
 *
 * - A straight quote opens after the start of the text, whitespace or an opening mark
 *   ("nói: "chào"", "('chào')") and closes after a letter, digit or closing mark
 *   ("chào"", "xong.""). After anything else (`=`, `<`, `_`, …) it stays straight, so
 *   markup and comparisons keep their shape. A quote typed right after its own opening
 *   mark closes an empty pair instead of opening a second one.
 * - The apostrophe in a word like "don't" stays straight: the closing ’ written when
 *   the quote key is tapped is put back to ' the moment a letter follows it, unless an
 *   opening quote in the same token says the ’ really closes a quotation.
 * - Three dots become … only straight after a letter or closing mark: "xong..." earns
 *   it, "1..." and a spaced ". . ." do not.
 * - Two hyphens become – only as a standalone dash between spaces, confirmed by the
 *   space typed after them: "a -- b" earns it, "--flag", "-5", "a--b" and "a --b"
 *   never do.
 *
 * A token containing `@`, `/` or `\` is never touched, so emails, URLs and paths keep
 * every character as typed.
 */
internal object SmartQuotesRule {
    private val OpeningMarks = setOf('(', '[', '{', '«', '‹', '—', '–', '-', ';', ':')
    private val ClosingMarks = setOf(
        '.', ',', '!', '?', '%', ')', ']', '}', '…', '”', '’', '»', '›', '"', '\'',
    )

    /** The curly quote [typed] (`"` or `'`) should become, or null to keep it straight. */
    fun curlyQuote(beforeCursor: CharSequence?, typed: Char): Char? {
        val (opening, closing) = when (typed) {
            '"' -> '“' to '”'
            '\'' -> '‘' to '’'
            else -> return null
        }
        val before = beforeCursor?.toString() ?: return null
        if (before.takeLastWhile { !it.isWhitespace() }.any { it in AddressMarks }) return null
        val last = before.lastOrNull() ?: return opening
        return when {
            last.isWhitespace() || last in OpeningMarks -> opening
            // Nested the other way round: ‘" opens a double quote, “' a single one.
            last == if (typed == '"') '‘' else '“' -> opening
            last.isLetterOrDigit() || last in ClosingMarks -> closing
            // Right after its own opening mark the pair is empty and this closes it.
            last == opening -> closing
            else -> null
        }
    }

    /** Whether the dot being typed completes "..." after a letter, making it …. */
    fun completesEllipsis(beforeCursor: CharSequence?): Boolean {
        val before = beforeCursor?.toString().orEmpty()
        if (!before.endsWith("..") || before.endsWith("...")) return false
        val preceding = before.dropLast(2).lastOrNull() ?: return false
        if (!preceding.isLetter() && preceding !in setOf(')', ']', '}', '”', '’')) return false
        val token = before.takeLastWhile { !it.isWhitespace() }
        return token.none { it in AddressMarks }
    }

    /** Whether the space being typed confirms a standalone "--" dash, making it –. */
    fun confirmsEnDash(beforeCursor: CharSequence?): Boolean {
        val before = beforeCursor?.toString().orEmpty()
        if (!before.endsWith(" --")) return false
        // Exactly one space before the dash, and a word or sentence mark before that:
        // a line-start "-- ", a doubled space or a third hyphen is not prose dash.
        val preceding = before.dropLast(3).lastOrNull() ?: return false
        return preceding.isLetterOrDigit() ||
            preceding in setOf('.', '!', '?', ',', ';', ':', '%', ')', ']', '}', '…', '”', '’')
    }

    /**
     * Whether the letter being typed proves the ’ before the caret is an apostrophe
     * inside a word ("don’" + t), so it goes back to a straight ' before the letter.
     */
    fun restoresApostrophe(beforeCursor: CharSequence?, typed: Char): Boolean {
        if (!typed.isLetter()) return false
        val before = beforeCursor?.toString().orEmpty()
        if (!before.endsWith('’')) return false
        val preceding = before.dropLast(1).lastOrNull() ?: return false
        if (!preceding.isLetterOrDigit()) return false
        // An opening quote in the token means the ’ closes a quotation: “don’t” and
        // ‘chào’ keep their curly mark whatever letter follows.
        val token = before.takeLastWhile { !it.isWhitespace() }
        return '‘' !in token && '“' !in token
    }

    private val AddressMarks = setOf('@', '/', '\\')
}
