package app.funput.funput.ime.editing

/**
 * Smart punctuation cleanup, decided from the text before the caret alone.
 *
 * Two repairs, both conservative — anything that could be an email, URL, domain, file name,
 * version, decimal, time or abbreviation is left exactly as typed:
 *
 * - A space typed before punctuation is removed: "xin chào ." becomes "xin chào.",
 *   "giá 50 %" becomes "50%", "“chào ”" closes tight and "30 °" becomes "30°". Only a
 *   single space right after a letter, digit or closing mark is touched, never a space
 *   at a line start or after another space. The space after an opening bracket or curly
 *   quote goes the same way before a letter: "( chào" becomes "(chào".
 * - A comma or semicolon typed straight after the same mark collapses into it, so a
 *   doubled tap never leaves "chào,, bạn" behind.
 * - A letter typed straight after , ; : ! ? or … gains the missing space: "chào,bạn" becomes
 *   "chào, bạn". After a full stop the space is only added when the sentence clearly ended
 *   (an uppercase letter, an ellipsis, or a closing mark before the stop), so domains,
 *   versions and decimals such as "giang.pro.vn", "v0.17.1" and "3.5" stay intact, as do
 *   short all-uppercase abbreviations such as "TP.HCM". A letter straight after a closing
 *   bracket or curly quote gains the space too ("(chào)bạn" becomes "(chào) bạn"), unless
 *   the token looks like an address, a domain or code, or the ’ is an apostrophe.
 */
internal object PunctuationCleanupRule {
    private val SpaceRemovedBefore =
        setOf('.', ',', '!', '?', ';', ':', '%', ')', ']', '}', '”', '’', '»', '°')
    private val SpaceInsertedAfter = setOf(',', ';', ':', '!', '?')
    private val ClosingMarks = setOf(')', ']', '}', '"', '\'', '”', '’', '»', '%')
    private val OpeningMarks = setOf('(', '[', '{', '“', '‘', '«')
    private val ClosingBracketsAndQuotes = setOf(')', ']', '}', '”', '’', '»')
    private val SentenceMarks = setOf('.', ',', ';', ':', '!', '?', '…')

    /** Whether the single space before the caret should go before [typed] is written. */
    fun shouldRemoveSpaceBefore(beforeCursor: CharSequence?, typed: Char): Boolean {
        // A straight quote only earns the removal when it closes an open curly pair
        // ("“chào " + \" closes); before an opening quote the space is the word gap.
        if (typed == '"' || typed == '\'') return closesCurlyPair(beforeCursor, typed)
        if (typed !in SpaceRemovedBefore) return false
        val before = beforeCursor?.toString().orEmpty()
        if (before.length < 2 || !before.endsWith(' ') || before.endsWith("  ")) return false
        val preceding = before[before.lastIndex - 1]
        if (!preceding.isLetterOrDigit() && preceding !in ClosingMarks) return false
        // The mark would join an address or link token; leave those exactly as typed.
        val token = before.dropLast(1).takeLastWhile { !it.isWhitespace() }
        return token.none { it == '@' || it == '/' || it == '\\' }
    }

    /** Whether the single space after an opening bracket or curly quote should go. */
    fun shouldRemoveSpaceAfterOpening(beforeCursor: CharSequence?, typed: Char): Boolean {
        if (!typed.isLetter()) return false
        val before = beforeCursor?.toString().orEmpty()
        if (before.length < 2 || !before.endsWith(' ') || before.endsWith("  ")) return false
        return before[before.lastIndex - 1] in OpeningMarks
    }

    /** Whether [typed] repeats the comma or semicolon before the caret and collapses. */
    fun shouldCollapseDuplicate(beforeCursor: CharSequence?, typed: Char): Boolean {
        if (typed != ',' && typed != ';') return false
        val before = beforeCursor?.toString().orEmpty()
        if (!before.endsWith(typed)) return false
        val preceding = before.dropLast(1).lastOrNull() ?: return false
        if (!preceding.isLetterOrDigit() && preceding !in ClosingMarks) return false
        val token = before.takeLastWhile { !it.isWhitespace() }
        return token.none { it == '@' || it == '/' || it == '\\' }
    }

    private fun closesCurlyPair(beforeCursor: CharSequence?, typed: Char): Boolean {
        val before = beforeCursor?.toString().orEmpty()
        if (before.length < 2 || !before.endsWith(' ') || before.endsWith("  ")) return false
        val preceding = before[before.lastIndex - 1]
        if (!preceding.isLetterOrDigit() && preceding !in ClosingMarks) return false
        val (opening, closing) = if (typed == '"') '“' to '”' else '‘' to '’'
        return before.count { it == opening } > before.count { it == closing }
    }

    /** Whether a space should be written before the letter [typed]. */
    fun shouldInsertSpaceBefore(beforeCursor: CharSequence?, typed: Char): Boolean {
        if (!typed.isLetter()) return false
        val before = beforeCursor?.toString().orEmpty()
        val last = before.lastOrNull() ?: return false
        if (last == '.') return insertAfterPeriod(before, typed)
        // The ellipsis the smart-quotes rewrite leaves behind ends a sentence exactly
        // as "..." did, so the next letter earns its space the same way.
        if (last == '…') {
            val token = before.takeLastWhile { !it.isWhitespace() }
            if (token.any { it == '@' || it == '/' || it == '\\' }) return false
            val preceding = before.dropLast(1).lastOrNull() ?: return false
            return preceding.isLetterOrDigit() || preceding in ClosingMarks
        }
        if (last in ClosingBracketsAndQuotes) return insertAfterClosing(before, last)
        if (last !in SpaceInsertedAfter) return false
        val token = before.takeLastWhile { !it.isWhitespace() }
        if (token.any { it == '/' || it == '\\' }) return false
        // A query, parameter or entity is not a sentence: "a@b?x", "site.vn;x", "&amp;x".
        if ('@' in token && last in setOf(';', ':', '?')) return false
        if (last == ';' && '&' in token) return false
        if (last in setOf(';', ':', '?') && '.' in token.dropLast(1)) return false
        if (last == ':' && token.dropLast(1).contains(':')) return false
        // A ratio or time fragment ("1:x") keeps its shape; prose lists keep theirs too
        // only where the mark itself says so, which a colon after digits does not.
        if (last == ':' && token.dropLast(1).all { it.isDigit() }) return false
        val core = before.trimEnd(',', ';', ':', '!', '?')
        val preceding = core.lastOrNull() ?: return false
        return preceding.isLetterOrDigit() || preceding in ClosingMarks
    }

    private fun insertAfterClosing(before: String, last: Char): Boolean {
        val token = before.takeLastWhile { !it.isWhitespace() }
        // An address, domain, path or code token keeps its shape: "a@b.vn)x",
        // "giang.pro.vn)b", "ten_file]x" and "x=(1)y" are not prose spacing.
        if (token.any { it == '@' || it == '/' || it == '\\' || it == '_' || it == '=' }) {
            return false
        }
        // A dot deeper in the token is a domain, version or abbreviation; a dot right
        // before the closing mark is the sentence inside it ("“xong.”rồi").
        val core = token.dropLast(1)
        if ('.' in core.removeSuffix(".")) return false
        // The ’ in "don’t" is an apostrophe, not a closing quote: no opening quote
        // in the token means the letter belongs to the same word.
        if (last == '’' && '‘' !in token && '“' !in token) return false
        val preceding = before.dropLast(1).lastOrNull() ?: return false
        return preceding.isLetterOrDigit() || preceding in ClosingMarks ||
            preceding in OpeningMarks || preceding in SentenceMarks
    }

    private fun insertAfterPeriod(before: String, typed: Char): Boolean {
        val token = before.takeLastWhile { !it.isWhitespace() }
        if (token.any { it == '@' || it == '/' || it == '\\' }) return false
        // An ellipsis is a clear sentence end whatever case follows: "xong...rồi".
        if (before.endsWith("..")) {
            val preceding = before.trimEnd('.').lastOrNull() ?: return false
            return preceding.isLetterOrDigit() || preceding in ClosingMarks
        }
        val core = token.dropLast(1)
        if (core.isEmpty() || '.' in core || core.any { it.isDigit() }) return false
        val preceding = core.last()
        // "(xong).rồi" and "xong!.rồi" ended clearly even before a lowercase letter.
        if (preceding in ClosingMarks || preceding == '!' || preceding == '?') return true
        if (!preceding.isLetter()) return false
        // Initials and short all-uppercase abbreviations: "A.B", "TP.HCM", "UBND.TP".
        if (core.length == 1) return false
        val letters = core.filter { it.isLetter() }
        if (letters.length <= 4 && letters.all { it.isUpperCase() }) return false
        // A lowercase letter after one stop is as likely a domain or file ("giang.vn",
        // "GiangKey.apk") as a new sentence, so only an uppercase letter earns the space.
        return typed.isUpperCase()
    }
}
