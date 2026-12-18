package app.funput.funput.ime.editing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartQuotesRuleTest {
    @Test
    fun aQuoteOpensAtTheStartAfterSpaceAndAfterOpeningMarks() {
        assertEquals('“', SmartQuotesRule.curlyQuote("", '"'))
        assertEquals('“', SmartQuotesRule.curlyQuote("anh nói ", '"'))
        assertEquals('“', SmartQuotesRule.curlyQuote("anh nói\n", '"'))
        assertEquals('“', SmartQuotesRule.curlyQuote("anh nói:", '"'))
        assertEquals('“', SmartQuotesRule.curlyQuote("(", '"'))
        assertEquals('‘', SmartQuotesRule.curlyQuote("anh nói ", '\''))
        assertEquals('‘', SmartQuotesRule.curlyQuote("[", '\''))
        // Nested the other way round, each opens inside the other.
        assertEquals('‘', SmartQuotesRule.curlyQuote("“", '\''))
        assertEquals('“', SmartQuotesRule.curlyQuote("‘", '"'))
    }

    @Test
    fun aQuoteClosesAfterLettersDigitsAndClosingMarks() {
        assertEquals('”', SmartQuotesRule.curlyQuote("“chào", '"'))
        assertEquals('”', SmartQuotesRule.curlyQuote("“xong.", '"'))
        assertEquals('”', SmartQuotesRule.curlyQuote("“xong,", '"'))
        assertEquals('”', SmartQuotesRule.curlyQuote("màn hình 5", '"'))
        assertEquals('”', SmartQuotesRule.curlyQuote("(chào)", '"'))
        assertEquals('’', SmartQuotesRule.curlyQuote("‘chào", '\''))
        assertEquals('’', SmartQuotesRule.curlyQuote("năm 90", '\''))
        // An empty pair closes instead of opening a second quote.
        assertEquals('”', SmartQuotesRule.curlyQuote("“", '"'))
        assertEquals('’', SmartQuotesRule.curlyQuote("‘", '\''))
    }

    @Test
    fun aQuoteAfterMarkupOrInAnAddressStaysStraight() {
        assertNull(SmartQuotesRule.curlyQuote("href=", '"'))
        assertNull(SmartQuotesRule.curlyQuote("a <", '"'))
        assertNull(SmartQuotesRule.curlyQuote("_", '"'))
        assertNull(SmartQuotesRule.curlyQuote("gửi a@b", '"'))
        assertNull(SmartQuotesRule.curlyQuote("vào https://giang.pro.vn", '"'))
        assertNull(SmartQuotesRule.curlyQuote("mở thư mục a/b", '\''))
        assertNull(SmartQuotesRule.curlyQuote(null, '"'))
        assertNull(SmartQuotesRule.curlyQuote("chào", 'x'))
    }

    @Test
    fun threeDotsAfterALetterBecomeAnEllipsis() {
        assertTrue(SmartQuotesRule.completesEllipsis("xong.."))
        assertTrue(SmartQuotesRule.completesEllipsis("anh nói “chào”.."))
        assertTrue(SmartQuotesRule.completesEllipsis("(ghi chú).."))
    }

    @Test
    fun dotsThatAreNotProseEllipsisStay() {
        assertFalse(SmartQuotesRule.completesEllipsis("xong."))
        assertFalse(SmartQuotesRule.completesEllipsis("xong..."))
        assertFalse(SmartQuotesRule.completesEllipsis("giá 1.."))
        assertFalse(SmartQuotesRule.completesEllipsis("xong .."))
        assertFalse(SmartQuotesRule.completesEllipsis(".."))
        assertFalse(SmartQuotesRule.completesEllipsis("gửi a@b.."))
        assertFalse(SmartQuotesRule.completesEllipsis("vào https://giang.pro.vn.."))
        assertFalse(SmartQuotesRule.completesEllipsis(null))
    }

    @Test
    fun aStandaloneDoubleHyphenBetweenSpacesBecomesAnEnDash() {
        assertTrue(SmartQuotesRule.confirmsEnDash("anh đi --"))
        assertTrue(SmartQuotesRule.confirmsEnDash("xong. --"))
        assertTrue(SmartQuotesRule.confirmsEnDash("giá 50 --"))
    }

    @Test
    fun hyphensThatAreNotAProseDashStay() {
        // No space before the dash, a flag, a negative number, a third hyphen.
        assertFalse(SmartQuotesRule.confirmsEnDash("anh đi--"))
        assertFalse(SmartQuotesRule.confirmsEnDash("--"))
        assertFalse(SmartQuotesRule.confirmsEnDash("chạy --flag"))
        assertFalse(SmartQuotesRule.confirmsEnDash("nhiệt độ -"))
        assertFalse(SmartQuotesRule.confirmsEnDash("anh đi ---"))
        assertFalse(SmartQuotesRule.confirmsEnDash("anh đi  --"))
        assertFalse(SmartQuotesRule.confirmsEnDash("anh đi -"))
        assertFalse(SmartQuotesRule.confirmsEnDash(null))
    }

    @Test
    fun aLetterAfterACurlyApostropheRestoresTheStraightOne() {
        // "don't" and "l'amour" keep their straight apostrophe, decided by the letter
        // that follows the ’ the quote key wrote.
        assertTrue(SmartQuotesRule.restoresApostrophe("don’", 't'))
        assertTrue(SmartQuotesRule.restoresApostrophe("l’", 'a'))
        assertTrue(SmartQuotesRule.restoresApostrophe("90’", 's'))
    }

    @Test
    fun aClosingSingleQuoteIsNotRestored() {
        // An opening quote in the token says the ’ closes a quotation.
        assertFalse(SmartQuotesRule.restoresApostrophe("‘chào’", 'b'))
        assertFalse(SmartQuotesRule.restoresApostrophe("“don’", 't'))
        assertFalse(SmartQuotesRule.restoresApostrophe("don’", ' '))
        assertFalse(SmartQuotesRule.restoresApostrophe("chào", 'b'))
        assertFalse(SmartQuotesRule.restoresApostrophe(" ’", 'b'))
        assertFalse(SmartQuotesRule.restoresApostrophe(null, 'b'))
    }

    @Test
    fun aStandaloneArrowBecomesTheRealArrowOnTheConfirmingSpace() {
        assertEquals("->" to "→", SmartQuotesRule.confirmsArrow("bột ->"))
        assertEquals("<-" to "←", SmartQuotesRule.confirmsArrow("về <-"))
        assertEquals("=>" to "⇒", SmartQuotesRule.confirmsArrow("vậy =>"))
        assertEquals("->" to "→", SmartQuotesRule.confirmsArrow("->"))
    }

    @Test
    fun arrowsGluedToWordsOrFlagsStay() {
        assertNull(SmartQuotesRule.confirmsArrow("a->"))
        assertNull(SmartQuotesRule.confirmsArrow("x-->"))
        assertNull(SmartQuotesRule.confirmsArrow("chạy --"))
        assertNull(SmartQuotesRule.confirmsArrow(null))
    }

    @Test
    fun aCommonFractionBecomesOneGlyphOnTheConfirmingSpace() {
        assertEquals("1/2" to "½", SmartQuotesRule.confirmsFraction("thêm 1/2"))
        assertEquals("1/4" to "¼", SmartQuotesRule.confirmsFraction("1/4"))
        assertEquals("3/4" to "¾", SmartQuotesRule.confirmsFraction("còn 3/4"))
        assertEquals("1/3" to "⅓", SmartQuotesRule.confirmsFraction("(1/3"))
        assertEquals("2/3" to "⅔", SmartQuotesRule.confirmsFraction("được 2/3"))
        assertEquals("3/8" to "⅜", SmartQuotesRule.confirmsFraction("thêm 3/8"))
    }

    @Test
    fun datesAndLongerSlashTokensStay() {
        assertNull(SmartQuotesRule.confirmsFraction("ngày 18/12"))
        assertNull(SmartQuotesRule.confirmsFraction("11/2"))
        assertNull(SmartQuotesRule.confirmsFraction("tỉ lệ 5/2"))
        assertNull(SmartQuotesRule.confirmsFraction(null))
    }

    @Test
    fun unitsAndDegreesBecomeTheirGlyphsOnTheConfirmingSpace() {
        assertEquals("5m2" to "5m²", SmartQuotesRule.confirmsSmartSymbol("diện tích 5m2"))
        assertEquals("m3" to "m³", SmartQuotesRule.confirmsSmartSymbol("theo m3"))
        assertEquals("12cm3" to "12cm³", SmartQuotesRule.confirmsSmartSymbol("(12cm3"))
        assertEquals("30oC" to "30°C", SmartQuotesRule.confirmsSmartSymbol("nóng 30oC"))
        assertEquals("-5*F" to "-5°F", SmartQuotesRule.confirmsSmartSymbol("lạnh -5*F"))
    }

    @Test
    fun dimensionsAndClockTimesBecomeReadableOnTheConfirmingSpace() {
        assertEquals("20x30" to "20×30", SmartQuotesRule.confirmsSmartSymbol("khổ 20x30"))
        assertEquals("2,5x3x4" to "2,5×3×4", SmartQuotesRule.confirmsSmartSymbol("hộp 2,5x3x4"))
        assertEquals("7h30" to "7:30", SmartQuotesRule.confirmsSmartSymbol("lúc 7h30"))
        assertEquals("19g05p" to "19:05", SmartQuotesRule.confirmsSmartSymbol("lúc 19g05p"))
    }

    @Test
    fun standaloneSymbolsBecomeTheirGlyphsOnTheConfirmingSpace() {
        assertEquals("<=" to "≤", SmartQuotesRule.confirmsSmartSymbol("nhỏ <="))
        assertEquals("+-" to "±", SmartQuotesRule.confirmsSmartSymbol("sai số +-"))
        assertEquals("(tm)" to "™", SmartQuotesRule.confirmsSmartSymbol("Giang Key (tm)"))
        assertEquals("(c)" to "©", SmartQuotesRule.confirmsSmartSymbol("bản quyền (c)"))
        assertEquals("(TM)" to "™", SmartQuotesRule.confirmsSmartSymbol("Giang Key (TM)"))
        // Wrapped once more, only the symbol's own parenthesis is replaced.
        assertEquals("(tm)" to "™", SmartQuotesRule.confirmsSmartSymbol("xem ((tm)"))
        assertEquals("H2O" to "H₂O", SmartQuotesRule.confirmsSmartSymbol("nước H2O"))
    }

    @Test
    fun codesHexAndInvalidTimesStayExactlyAsTyped() {
        assertNull(SmartQuotesRule.confirmsSmartSymbol("mã AB5m2"))
        assertNull(SmartQuotesRule.confirmsSmartSymbol("màu 0x30"))
        assertNull(SmartQuotesRule.confirmsSmartSymbol("lúc 24h30"))
        assertNull(SmartQuotesRule.confirmsSmartSymbol("lúc 7h60"))
        assertNull(SmartQuotesRule.confirmsSmartSymbol("a<="))
        assertNull(SmartQuotesRule.confirmsSmartSymbol("mã x(tm)"))
        assertNull(SmartQuotesRule.confirmsSmartSymbol("gửi a@b"))
        assertNull(SmartQuotesRule.confirmsSmartSymbol(null))
    }
}
