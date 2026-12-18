package app.funput.funput.ime.editing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SmartListRuleTest {
    private fun next(before: String): String? =
        (SmartListRule.plan(before) as? SmartListRule.Plan.Continue)?.nextMarker

    private fun removed(before: String): Int? =
        (SmartListRule.plan(before) as? SmartListRule.Plan.RemoveMarker)?.deleteBefore

    @Test
    fun `bullets repeat with their indent and spacing`() {
        assertEquals("- ", next("- mua bột"))
        assertEquals("* ", next("* mua bột"))
        assertEquals("+ ", next("+ mua bột"))
        assertEquals("• ", next("• mua bột"))
        assertEquals("  - ", next("  - mục con"))
        assertEquals("-  ", next("-  cách 2 khoảng"))
        assertEquals("- ", next("dòng trước\n- mua bột"))
    }

    @Test
    fun `checkboxes reopen unchecked`() {
        assertEquals("- [ ] ", next("- [ ] mua bột"))
        assertEquals("- [ ] ", next("- [x] mua bột"))
        assertEquals("- [ ] ", next("- [X] mua bột"))
        assertEquals("  * [ ] ", next("  * [x] mục con"))
    }

    @Test
    fun `numbers increment keeping width separator and indent`() {
        assertEquals("2. ", next("1. mua bột"))
        assertEquals("10. ", next("9. mua bột"))
        assertEquals("2) ", next("1) mua bột"))
        assertEquals("  04. ", next("  03. mục con"))
        assertEquals("010. ", next("009. mua bột"))
        assertEquals("100. ", next("99. mua bột"))
        assertEquals("2. ", next("1.mua bột"))
    }

    @Test
    fun `quotes repeat`() {
        assertEquals("> ", next("> trích dẫn"))
        assertEquals(">> ", next(">> trích lồng"))
        assertEquals(">", next(">trích dẫn"))
    }

    @Test
    fun `an empty item removes its marker`() {
        assertEquals(2, removed("- "))
        assertEquals(1, removed("-"))
        assertEquals(4, removed("  - "))
        assertEquals(6, removed("- [ ] "))
        assertEquals(5, removed("- [x]"))
        assertEquals(3, removed("3. "))
        assertEquals(2, removed("3."))
        assertEquals(2, removed("> "))
        assertEquals(2, removed("dòng trước\n- "))
    }

    @Test
    fun `ordinary lines and decimals are not lists`() {
        assertNull(SmartListRule.plan("xin chào"))
        assertNull(SmartListRule.plan(""))
        assertNull(SmartListRule.plan(null))
        assertNull(SmartListRule.plan("-mua bột"))
        assertNull(SmartListRule.plan("3.5 kg bột"))
        assertNull(SmartListRule.plan("1.000 đồng"))
        assertNull(SmartListRule.plan("v0.17.1"))
        assertNull(SmartListRule.plan("anh đi - mua bột"))
    }

    @Test
    fun `a truncated line start is never guessed`() {
        assertNull(SmartListRule.plan("- mua bột", truncated = true))
        assertEquals("- ", (SmartListRule.plan("x\n- mua bột", truncated = true)
            as SmartListRule.Plan.Continue).nextMarker)
    }
}
