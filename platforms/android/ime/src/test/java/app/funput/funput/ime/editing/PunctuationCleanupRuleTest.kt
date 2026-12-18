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
