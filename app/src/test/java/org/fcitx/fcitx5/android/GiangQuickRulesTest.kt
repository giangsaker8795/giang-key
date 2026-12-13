/* SPDX-License-Identifier: LGPL-2.1-or-later
 * Giang Key — kiểm thử luật gõ nhanh thuần.
 */
package org.fcitx.fcitx5.android

import org.fcitx.fcitx5.android.data.giang.GiangQuickRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GiangQuickRulesTest {

    @Test
    fun advancedTelexEachRule() {
        assertEquals("ch", apply("c", 'c'))
        assertEquals("gi", apply("g", 'g'))
        assertEquals("kh", apply("k", 'k'))
        assertEquals("ng", apply("n", 'n'))
        assertEquals("qu", apply("q", 'q'))
        assertEquals("ph", apply("p", 'p'))
        assertEquals("th", apply("t", 't'))
        assertEquals("ươ", apply("u", 'u'))
        assertEquals("ach", apply("ac", 'c'))
    }

    @Test
    fun advancedTelexTypingMoreCancelsOrKeepsRaw() {
        // Sau khi đã thành "ch", gõ thêm "c" không biến đổi tiếp thành chuỗi khác.
        assertNull(GiangQuickRules.advancedTelexTransform("ch", 'c'))
        assertNull(GiangQuickRules.advancedTelexTransform("cc", 'x'))
        assertNull(GiangQuickRules.advancedTelexTransform("", 'C'))
        assertNull(GiangQuickRules.advancedTelexTransform("ab", '1'))
    }

    @Test
    fun consonantShortcutsStartAndEnd() {
        assertEquals("ph", GiangQuickRules.consonantShortcutTransform("", 'f', false)?.insertion)
        assertEquals("gi", GiangQuickRules.consonantShortcutTransform("", 'j', false)?.insertion)
        assertEquals("qu", GiangQuickRules.consonantShortcutTransform("", 'w', false)?.insertion)
        assertEquals("ng", GiangQuickRules.consonantShortcutTransform("sáng", 'g', true)?.insertion)
        assertEquals("nh", GiangQuickRules.consonantShortcutTransform("a", 'h', true)?.insertion)
        assertEquals("ch", GiangQuickRules.consonantShortcutTransform("sa", 'k', true)?.insertion)
        assertNull(GiangQuickRules.consonantShortcutTransform("a", 'g', false))
        assertNull(GiangQuickRules.consonantShortcutTransform("", 'x', false))
    }

    @Test
    fun cursorMoveUsesTwentyFourDpPerCharacter() {
        assertEquals(0, GiangQuickRules.cursorMoveCount(23f))
        assertEquals(1, GiangQuickRules.cursorMoveCount(24f))
        assertEquals(2, GiangQuickRules.cursorMoveCount(49f))
        assertEquals(-2, GiangQuickRules.cursorMoveCount(-49f))
        assertEquals(0, GiangQuickRules.cursorMoveCount(Float.NaN))
    }

    @Test
    fun backspaceSwipeThresholds() {
        assertEquals(GiangQuickRules.BackspaceSwipeAction.None, GiangQuickRules.backspaceSwipeAction(35f))
        assertEquals(GiangQuickRules.BackspaceSwipeAction.Word, GiangQuickRules.backspaceSwipeAction(36f))
        assertEquals(GiangQuickRules.BackspaceSwipeAction.Word, GiangQuickRules.backspaceSwipeAction(-95f))
        assertEquals(GiangQuickRules.BackspaceSwipeAction.Line, GiangQuickRules.backspaceSwipeAction(96f))
        assertEquals(GiangQuickRules.BackspaceSwipeAction.Line, GiangQuickRules.backspaceSwipeAction(-140f))
    }

    private fun apply(typed: String, next: Char): String {
        val t = GiangQuickRules.advancedTelexTransform(typed, next) ?: return typed + next
        return typed.dropLast(t.deleteCount) + t.insertion
    }
}
