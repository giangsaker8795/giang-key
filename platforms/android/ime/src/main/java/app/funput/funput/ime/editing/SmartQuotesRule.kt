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
 * - A standalone arrow confirmed by the space after it becomes the real arrow:
 *   "a -> b" →, "a <- b" ←, "a => b" ⇒. Glued to a word ("a->b") or a flag it stays.
 * - A common fraction confirmed by the space after it becomes one glyph:
 *   "1/2 " ½, "1/4 " ¼, "3/4 " ¾, "1/3 " ⅓, "2/3 " ⅔. Dates and longer slash
 *   tokens ("18/12", "1/2/2026") never do.
 * - Everyday units, dimensions, clock times and symbols confirmed by the space
 *   after them become their real glyphs: "5m2 " 5m², "30oC " 30°C, "20x30 "
 *   20×30, "7h30 " 7:30, "<= " ≤, "(tm) " ™. The whole token must match, so
 *   model codes, hex, invalid times and glued code keep their shape.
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
     * The standalone arrow the space being typed confirms ("a -> " earns →), as
     * suffix to replacement, or null. The arrow must stand alone between spaces
     * (or at the very start) so code and flags keep their shape.
     */
    fun confirmsArrow(beforeCursor: CharSequence?): Pair<String, String>? {
        val before = beforeCursor?.toString().orEmpty()
        val (suffix, arrow) = when {
            before.endsWith("->") -> "->" to "→"
            before.endsWith("<-") -> "<-" to "←"
            before.endsWith("=>") -> "=>" to "⇒"
            else -> return null
        }
        val preceding = before.dropLast(2).lastOrNull()
        if (preceding != null && !preceding.isWhitespace()) return null
        return suffix to arrow
    }

    /**
     * The common fraction the space being typed confirms ("thêm 1/2 " earns ½), as
     * suffix to replacement, or null. Only the five everyday fractions, standing
     * alone: a digit, dot or slash glued to either side means a date, a ratio in a
     * longer token or a path, and stays exactly as typed.
     */
    fun confirmsFraction(beforeCursor: CharSequence?): Pair<String, String>? {
        val before = beforeCursor?.toString().orEmpty()
        val fraction = Fractions.entries.firstOrNull { before.endsWith(it.key) } ?: return null
        val preceding = before.dropLast(fraction.key.length).lastOrNull()
        if (preceding != null && !preceding.isWhitespace() && preceding != '(') return null
        return fraction.key to fraction.value
    }

    private val Fractions = mapOf(
        "1/2" to "½", "1/4" to "¼", "3/4" to "¾", "1/3" to "⅓", "2/3" to "⅔",
        "1/5" to "⅕", "2/5" to "⅖", "3/5" to "⅗", "4/5" to "⅘",
        "1/6" to "⅙", "5/6" to "⅚", "1/8" to "⅛", "3/8" to "⅜",
        "5/8" to "⅝", "7/8" to "⅞",
    )

    private val StandaloneSymbols = mapOf(
        "<=" to "≤", ">=" to "≥", "!=" to "≠", "~=" to "≈", "+-" to "±",
        "(c)" to "©", "(r)" to "®", "(tm)" to "™", "<3" to "♥",
        "H2O" to "H₂O", "CO2" to "CO₂",
    )
    private val UnitPattern = Regex("""^(\d+(?:[.,]\d+)?)?(mm|cm|km|m)([23])$""")
    private val DegreePattern = Regex("""^(-?\d+(?:[.,]\d+)?)[oO*°]([CFcf])$""")
    private val DimensionPattern =
        Regex("""^\d+(?:[.,]\d+)?(?:[xX]\d+(?:[.,]\d+)?)+$""")
    private val ClockPattern = Regex("""^([01]?\d|2[0-3])[hHgG]([0-5]\d)p?$""")

    /**
     * The unit, dimension, clock time or symbol the space being typed confirms,
     * as suffix to replacement, or null. Only the final token is read, with one
     * opening mark allowed before it ("(5m2"), and the token must match whole.
     */
    fun confirmsSmartSymbol(beforeCursor: CharSequence?): Pair<String, String>? {
        val before = beforeCursor?.toString().orEmpty()
        val token = before.takeLastWhile { !it.isWhitespace() }
        if (token.isEmpty() || token.any { it == '@' || it == '\\' }) return null
        // "(tm)", "(c)" and "(r)" carry their own opening mark, so the whole
        // token is tried before any opening mark is stripped for "(5m2".
        StandaloneSymbols[token]?.let { return token to it }
        StandaloneSymbols[token.lowercase()]?.let { return token to it }

        val core = token.trimStart('(', '[', '{', '“', '‘', '«')
        if (core.isEmpty()) return null

        StandaloneSymbols[core]?.let { return core to it }
        StandaloneSymbols[core.lowercase()]?.let { return core to it }
        // Wrapped once more, "((tm)" or "[(tm)": the symbol keeps its own
        // parenthesis and only that suffix is replaced.
        if (core != token) {
            StandaloneSymbols["($core"]?.let { return "($core" to it }
            StandaloneSymbols["($core".lowercase()]?.let { return "($core" to it }
        }

        UnitPattern.matchEntire(core)?.let { match ->
            val (number, unit, power) = match.destructured
            val superscript = if (power == "2") "²" else "³"
            return core to "$number$unit$superscript"
        }
        DegreePattern.matchEntire(core)?.let { match ->
            val (number, scale) = match.destructured
            return core to "$number°${scale.uppercase()}"
        }
        ClockPattern.matchEntire(core)?.let { match ->
            val (hour, minute) = match.destructured
            return core to "${hour.toInt()}:$minute"
        }
        if (DimensionPattern.matches(core) &&
            !core.startsWith("0x") && !core.startsWith("0X")
        ) {
            return core to core.replace('x', '×').replace('X', '×')
        }
        return null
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
