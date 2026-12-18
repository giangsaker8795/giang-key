package app.funput.funput.ime.editing

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PunctuationCleanupRuleTest {
    @Test
    fun `a stray space before punctuation is removed`() {
        assertTrue(PunctuationCleanupRule.shouldRemoveSpaceBefore("xin chào ", '.'))
        assertTrue(PunctuationCleanupRule.shouldRemoveSpaceBefore("xin chào ", ','))
        assertTrue(PunctuationCleanupRule.shouldRemoveSpaceBefore("thật không ", '?'))
        assertTrue(PunctuationCleanupRule.shouldRemoveSpaceBefore("giá 50 ", '%'))
        assertTrue(PunctuationCleanupRule.shouldRemoveSpaceBefore("lúc 12 ", ':'))
        assertTrue(PunctuationCleanupRule.shouldRemoveSpaceBefore("(xin chào ", ')'))
        assertTrue(PunctuationCleanupRule.shouldRemoveSpaceBefore("[ghi chú ", ']'))
        assertTrue(PunctuationCleanupRule.shouldRemoveSpaceBefore("giảm 50% ", '.'))
    }

    @Test
    fun `spaces that are not stray stay`() {
        assertFalse(PunctuationCleanupRule.shouldRemoveSpaceBefore("xin chào  ", '.'))
        assertFalse(PunctuationCleanupRule.shouldRemoveSpaceBefore(" ", '.'))
        assertFalse(PunctuationCleanupRule.shouldRemoveSpaceBefore("", '.'))
        assertFalse(PunctuationCleanupRule.shouldRemoveSpaceBefore(null, '.'))
        assertFalse(PunctuationCleanupRule.shouldRemoveSpaceBefore("xin chào\n ", '.'))
        assertFalse(PunctuationCleanupRule.shouldRemoveSpaceBefore("( ", ')'))
        assertFalse(PunctuationCleanupRule.shouldRemoveSpaceBefore("xin chào. ", '!'))
        assertFalse(PunctuationCleanupRule.shouldRemoveSpaceBefore("xin chào ", 'a'))
    }

    @Test
    fun `address and link tokens keep their space`() {
        assertFalse(PunctuationCleanupRule.shouldRemoveSpaceBefore("gửi a@b.com ", '.'))
        assertFalse(PunctuationCleanupRule.shouldRemoveSpaceBefore("vào https://giang.pro.vn ", '.'))
        assertFalse(PunctuationCleanupRule.shouldRemoveSpaceBefore("mở thư mục a/b ", ','))
    }

    @Test
    fun `a letter after sentence punctuation gains its space`() {
        assertTrue(PunctuationCleanupRule.shouldInsertSpaceBefore("chào,", 'b'))
        assertTrue(PunctuationCleanupRule.shouldInsertSpaceBefore("chào;", 'b'))
        assertTrue(PunctuationCleanupRule.shouldInsertSpaceBefore("nói:", 'r'))
        assertTrue(PunctuationCleanupRule.shouldInsertSpaceBefore("thật không?", 'R'))
        assertTrue(PunctuationCleanupRule.shouldInsertSpaceBefore("hay quá!", 'C'))
        assertTrue(PunctuationCleanupRule.shouldInsertSpaceBefore("không?!", 'R'))
        assertTrue(PunctuationCleanupRule.shouldInsertSpaceBefore("gửi a@b.com,", 'c'))
    }

    @Test
    fun `queries entities ratios and bare marks gain no space`() {
        assertFalse(PunctuationCleanupRule.shouldInsertSpaceBefore("https://giang.pro.vn?", 'r'))
        assertFalse(PunctuationCleanupRule.shouldInsertSpaceBefore("giang.pro.vn?", 'r'))
        assertFalse(PunctuationCleanupRule.shouldInsertSpaceBefore("a@b?", 's'))
        assertFalse(PunctuationCleanupRule.shouldInsertSpaceBefore("&amp;", 'x'))
        assertFalse(PunctuationCleanupRule.shouldInsertSpaceBefore("tỉ lệ 1:", 'x'))
        assertFalse(PunctuationCleanupRule.shouldInsertSpaceBefore("key:value:", 'x'))
        assertFalse(PunctuationCleanupRule.shouldInsertSpaceBefore(",", 'b'))
        assertFalse(PunctuationCleanupRule.shouldInsertSpaceBefore("chào ,", 'b'))
        assertFalse(PunctuationCleanupRule.shouldInsertSpaceBefore("chào,", '1'))
        assertFalse(PunctuationCleanupRule.shouldInsertSpaceBefore("chào, ", 'b'))
        assertFalse(PunctuationCleanupRule.shouldInsertSpaceBefore(null, 'b'))
    }

    @Test
    fun `a clear sentence end gains its space`() {
        assertTrue(PunctuationCleanupRule.shouldInsertSpaceBefore("xong.", 'R'))
        assertTrue(PunctuationCleanupRule.shouldInsertSpaceBefore("xong rồi.", 'Đ'))
        assertTrue(PunctuationCleanupRule.shouldInsertSpaceBefore("xong...", 'r'))
        // The single … the smart-quotes rewrite leaves ends the sentence the same way.
        assertTrue(PunctuationCleanupRule.shouldInsertSpaceBefore("xong…", 'r'))
        assertFalse(PunctuationCleanupRule.shouldInsertSpaceBefore("gửi a@b…", 'c'))
        assertFalse(PunctuationCleanupRule.shouldInsertSpaceBefore("…", 'r'))
        assertTrue(PunctuationCleanupRule.shouldInsertSpaceBefore("(xong).", 'r'))
        assertTrue(PunctuationCleanupRule.shouldInsertSpaceBefore("xong!.", 'r'))
    }

    @Test
    fun `a space before a closing curly quote or degree sign is removed`() {
        assertTrue(PunctuationCleanupRule.shouldRemoveSpaceBefore("“chào ", '”'))
        assertTrue(PunctuationCleanupRule.shouldRemoveSpaceBefore("‘chào ", '’'))
        assertTrue(PunctuationCleanupRule.shouldRemoveSpaceBefore("30 ", '°'))
        // A straight quote closing an open curly pair earns the same removal; an
        // opening quote after a word keeps its word gap.
        assertTrue(PunctuationCleanupRule.shouldRemoveSpaceBefore("“chào ", '"'))
        assertFalse(PunctuationCleanupRule.shouldRemoveSpaceBefore("anh nói ", '"'))
        assertFalse(PunctuationCleanupRule.shouldRemoveSpaceBefore("“chào” ", '"'))
    }

    @Test
    fun `a space after an opening bracket or curly quote is removed before a letter`() {
        assertTrue(PunctuationCleanupRule.shouldRemoveSpaceAfterOpening("( ", 'c'))
        assertTrue(PunctuationCleanupRule.shouldRemoveSpaceAfterOpening("anh [ ", 'c'))
        assertTrue(PunctuationCleanupRule.shouldRemoveSpaceAfterOpening("“ ", 'c'))
        assertFalse(PunctuationCleanupRule.shouldRemoveSpaceAfterOpening("(  ", 'c'))
        assertFalse(PunctuationCleanupRule.shouldRemoveSpaceAfterOpening("anh ", 'c'))
        assertFalse(PunctuationCleanupRule.shouldRemoveSpaceAfterOpening("( ", '1'))
    }

    @Test
    fun `a letter after a closing bracket or curly quote gains its space`() {
        assertTrue(PunctuationCleanupRule.shouldInsertSpaceBefore("(chào)", 'b'))
        assertTrue(PunctuationCleanupRule.shouldInsertSpaceBefore("[ghi chú]", 'b'))
        assertTrue(PunctuationCleanupRule.shouldInsertSpaceBefore("“chào”", 'b'))
        assertTrue(PunctuationCleanupRule.shouldInsertSpaceBefore("‘chào’", 'b'))
        assertTrue(PunctuationCleanupRule.shouldInsertSpaceBefore("“xong.”", 'r'))
        assertFalse(PunctuationCleanupRule.shouldInsertSpaceBefore("don’", 't'))
        assertFalse(PunctuationCleanupRule.shouldInsertSpaceBefore("giang.pro.vn)", 'b'))
        assertFalse(PunctuationCleanupRule.shouldInsertSpaceBefore("a@b.vn)", 'c'))
        assertFalse(PunctuationCleanupRule.shouldInsertSpaceBefore("ten_file]", 'x'))
        assertFalse(PunctuationCleanupRule.shouldInsertSpaceBefore(")", 'b'))
    }

    @Test
    fun `a doubled comma or semicolon collapses`() {
        assertTrue(PunctuationCleanupRule.shouldCollapseDuplicate("chào,", ','))
        assertTrue(PunctuationCleanupRule.shouldCollapseDuplicate("chào;", ';'))
        assertFalse(PunctuationCleanupRule.shouldCollapseDuplicate("chào,", ';'))
        assertFalse(PunctuationCleanupRule.shouldCollapseDuplicate("chào", ','))
        assertFalse(PunctuationCleanupRule.shouldCollapseDuplicate(",", ','))
        assertFalse(PunctuationCleanupRule.shouldCollapseDuplicate("a@b,", ','))
        assertFalse(PunctuationCleanupRule.shouldCollapseDuplicate("chào.", '.'))
    }

    @Test
    fun `domains files versions decimals and abbreviations stay intact`() {
        assertFalse(PunctuationCleanupRule.shouldInsertSpaceBefore("giang.", 'p'))
        assertFalse(PunctuationCleanupRule.shouldInsertSpaceBefore("giang.pro.", 'v'))
        assertFalse(PunctuationCleanupRule.shouldInsertSpaceBefore("GiangKey.", 'a'))
        assertFalse(PunctuationCleanupRule.shouldInsertSpaceBefore("v0.17.", 'X'))
        assertFalse(PunctuationCleanupRule.shouldInsertSpaceBefore("3.", 'x'))
        assertFalse(PunctuationCleanupRule.shouldInsertSpaceBefore("xong.", 'r'))
        assertFalse(PunctuationCleanupRule.shouldInsertSpaceBefore("TP.", 'H'))
        assertFalse(PunctuationCleanupRule.shouldInsertSpaceBefore("UBND.", 'T'))
        assertFalse(PunctuationCleanupRule.shouldInsertSpaceBefore("A.", 'B'))
        assertFalse(PunctuationCleanupRule.shouldInsertSpaceBefore("a@b.", 'c'))
        assertFalse(PunctuationCleanupRule.shouldInsertSpaceBefore("thư mục a/b.", 'c'))
    }
}
