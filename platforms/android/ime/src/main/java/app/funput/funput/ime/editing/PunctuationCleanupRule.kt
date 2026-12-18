package app.funput.funput.ime.editing

/**
 * Smart punctuation cleanup, decided from the text before the caret alone.
 *
 * Two repairs, both conservative — anything that could be an email, URL, domain, file name,
 * version, decimal, time or abbreviation is left exactly as typed:
 *
 * - A space typed before punctuation is removed: "xin chào ." becomes "xin chào." and
 *   "giá 50 %" becomes "50%". Only a single space right after a letter, digit or closing
 *   mark is touched, never a space at a line start or after another space.
 * - A letter typed straight after , ; : ! ? or … gains the missing space: "chào,bạn" becomes
 *   "chào, bạn". After a full stop the space is only added when the sentence clearly ended
 *   (an uppercase letter, an ellipsis, or a closing mark before the stop), so domains,
 *   versions and decimals such as "giang.pro.vn", "v0.17.1" and "3.5" stay intact, as do
 *   short all-uppercase abbreviations such as "TP.HCM".
 */
internal object PunctuationCleanupRule {
    private val SpaceRemovedBefore = setOf('.', ',', '!', '?', ';', ':', '%', ')', ']', '}')
    private val SpaceInsertedAfter = setOf(',', ';', ':', '!', '?')
    private val ClosingMarks = setOf(')', ']', '}', '"', '\'', '”', '’', '»', '%')

    /** Whether the single space before the caret should go before [typed] is written. */
    fun shouldRemoveSpaceBefore(beforeCursor: CharSequence?, typed: Char): Boolean {
        if (typed !in SpaceRemovedBefore) return false
        val before = beforeCursor?.toString().orEmpty()
        if (before.length < 2 || !before.endsWith(' ') || before.endsWith("  ")) return false
        val preceding = before[before.lastIndex - 1]
        if (!preceding.isLetterOrDigit() && preceding !in ClosingMarks) return false
        // The mark would join an address or link token; leave those exactly as typed.
        val token = before.dropLast(1).takeLastWhile { !it.isWhitespace() }
        return token.none { it == '@' || it == '/' || it == '\\' }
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
