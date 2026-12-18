package app.funput.funput.ime.editing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartPairsRuleTest {
    @Test
    fun `opening brackets earn their closing partner`() {
        assertEquals(')', SmartPairsRule.autoClose('(', ""))
        assertEquals(']', SmartPairsRule.autoClose('[', ""))
        assertEquals('}', SmartPairsRule.autoClose('{', ""))
        assertEquals(')', SmartPairsRule.autoClose('(', " bạn"))
        assertEquals(')', SmartPairsRule.autoClose('(', ")"))
        assertNull(SmartPairsRule.autoClose(')', ""))
        assertNull(SmartPairsRule.autoClose('"', ""))
    }

    @Test
    fun `no partner is written into the middle of a word`() {
        assertNull(SmartPairsRule.autoClose('(', "chào"))
        assertNull(SmartPairsRule.autoClose('[', "1"))
    }

    @Test
    fun `a closing bracket steps over its twin`() {
        assertTrue(SmartPairsRule.skipsOver(')', ") bạn"))
        assertTrue(SmartPairsRule.skipsOver(']', "]"))
        assertTrue(SmartPairsRule.skipsOver('}', "}"))
        assertFalse(SmartPairsRule.skipsOver(')', "]"))
        assertFalse(SmartPairsRule.skipsOver(')', ""))
        assertFalse(SmartPairsRule.skipsOver('(', "("))
    }

    @Test
    fun `brackets and straight quotes wrap a selection`() {
        assertEquals('(' to ')', SmartPairsRule.wrap('('))
        assertEquals('[' to ']', SmartPairsRule.wrap('['))
        assertEquals('{' to '}', SmartPairsRule.wrap('{'))
        assertEquals('“' to '”', SmartPairsRule.wrap('"'))
        assertEquals('‘' to '’', SmartPairsRule.wrap('\''))
        assertNull(SmartPairsRule.wrap(')'))
        assertNull(SmartPairsRule.wrap('a'))
    }

    @Test
    fun `backspace between an empty pair takes both halves`() {
        assertTrue(SmartPairsRule.deletesEmptyPair("anh (", ") bạn"))
        assertTrue(SmartPairsRule.deletesEmptyPair("[", "]"))
        assertTrue(SmartPairsRule.deletesEmptyPair("{", "}"))
        assertTrue(SmartPairsRule.deletesEmptyPair("“", "”"))
        assertTrue(SmartPairsRule.deletesEmptyPair("‘", "’"))
        assertFalse(SmartPairsRule.deletesEmptyPair("(chào", ")"))
        assertFalse(SmartPairsRule.deletesEmptyPair("(", "chào)"))
        assertFalse(SmartPairsRule.deletesEmptyPair("", ")"))
        assertFalse(SmartPairsRule.deletesEmptyPair("(", ""))
    }
}
