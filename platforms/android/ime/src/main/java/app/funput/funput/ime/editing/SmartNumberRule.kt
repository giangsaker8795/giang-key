package app.funput.funput.ime.editing

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Vietnamese money/number shorthand and a double-capital repair, confirmed by Space.
 *
 * Conservative whole-token rules: "50k" -> "50.000", "1tr5" -> "1.500.000",
 * "2tỷ" -> "2.000.000.000", a standalone integer of 5+ digits gets thousand
 * separators, and "HEllo"/"ĐƯờng" lose the accidental second capital. Leading
 * zeroes (phone numbers), years (4 digits), decimals, codes glued to letters,
 * addresses and all-caps acronyms are left exactly as typed.
 */
internal object SmartNumberRule {
    private val ThousandPattern = Regex("""^(\d+(?:[.,]\d+)?)(k|nghìn|nghin|ngàn|ngan)$""", RegexOption.IGNORE_CASE)
    private val MillionPattern = Regex("""^(\d+(?:[.,]\d+)?)tr(?:(\d{1,3}))?$""", RegexOption.IGNORE_CASE)
    private val BillionPattern = Regex("""^(\d+(?:[.,]\d+)?)(?:tỷ|ty)(?:(\d{1,3}))?$""", RegexOption.IGNORE_CASE)
    private val PlainIntegerPattern = Regex("""^[1-9]\d{4,11}$""")

    /** Suffix-to-replacement for the token the confirming Space completes, or null. */
    fun confirms(beforeCursor: CharSequence?): Pair<String, String>? {
        val before = beforeCursor?.toString().orEmpty()
        val token = before.takeLastWhile { !it.isWhitespace() }
        if (token.isEmpty() || token.any { it == '@' || it == '/' || it == '\\' }) return null
        val core = token.trimStart('(', '[', '{', '“', '‘', '«')
        if (core.isEmpty()) return null
        val replacement = money(core) ?: grouped(core) ?: doubleCapital(core) ?: return null
        return if (replacement == core) null else core to replacement
    }

    private fun money(token: String): String? {
        ThousandPattern.matchEntire(token)?.let { match ->
            return scaled(match.groupValues[1], 1_000L)
        }
        MillionPattern.matchEntire(token)?.let { match ->
            return scaledWithTail(match.groupValues[1], match.groupValues[2], 1_000_000L)
        }
        BillionPattern.matchEntire(token)?.let { match ->
            return scaledWithTail(match.groupValues[1], match.groupValues[2], 1_000_000_000L)
        }
        return null
    }

    private fun scaled(number: String, factor: Long): String? {
        val value = decimal(number)?.multiply(BigDecimal(factor)) ?: return null
        return wholeGrouped(value)
    }

    private fun scaledWithTail(number: String, tail: String, factor: Long): String? {
        if (tail.isNotEmpty() && (',' in number || '.' in number)) return null
        val base = decimal(number)?.multiply(BigDecimal(factor)) ?: return null
        val tailValue = if (tail.isEmpty()) {
            BigDecimal.ZERO
        } else {
            // 1tr5 = 1.500.000, 1tr25 = 1.250.000, 1tr250 = 1.250.000.
            BigDecimal(tail.padEnd(3, '0')).multiply(BigDecimal(factor / 1_000L))
        }
        return wholeGrouped(base.add(tailValue))
    }

    private fun decimal(number: String): BigDecimal? {
        if (number.startsWith("0") && number.length > 1 && number[1].isDigit()) return null
        return runCatching { BigDecimal(number.replace(',', '.')) }.getOrNull()
    }

    private fun wholeGrouped(value: BigDecimal): String? {
        val whole = runCatching {
            value.setScale(0, RoundingMode.UNNECESSARY).toLong()
        }.getOrNull() ?: return null
        if (whole <= 0L) return null
        return group(whole.toString())
    }

    private fun grouped(token: String): String? =
        if (PlainIntegerPattern.matches(token)) group(token) else null

    private fun group(digits: String): String =
        digits.reversed().chunked(3).joinToString(".").reversed()

    private fun doubleCapital(token: String): String? {
        if (token.length < 3 || !token.all { it.isLetter() }) return null
        if (!token[0].isUpperCase() || !token[1].isUpperCase()) return null
        if (!token.drop(2).all { it.isLowerCase() }) return null
        return token[0] + token.substring(1).lowercase()
    }
}
