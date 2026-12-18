package app.funput.funput.shortcuts.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShortcutTriggerTest {
    @Test fun `triggers that can fire pass`() {
        for (trigger in listOf(
            "vn", "ct", "đc", "k2", "iOS", ";ct", ";;ct", "2k", "ct;", ";ct;", "[ct", "tr]", "“vn”",
        )) {
            assertNull(trigger, ShortcutTriggerRules.error(trigger))
            assertTrue(trigger, TextShortcut(trigger = trigger, expansion = "x").canSave)
        }
    }

    @Test fun `triggers that never fire are refused with a reason`() {
        val cases = mapOf(
            "" to ShortcutTriggerError.EMPTY,
            "c t" to ShortcutTriggerError.WHITESPACE,
            " vn" to ShortcutTriggerError.WHITESPACE,
            ";" to ShortcutTriggerError.NO_WORD,
            "500" to ShortcutTriggerError.NO_WORD,
            "x.y" to ShortcutTriggerError.INNER_SYMBOL,
            "a;b;" to ShortcutTriggerError.INNER_SYMBOL,
            ";;;;;;;;;ct" to ShortcutTriggerError.LONG_PREFIX,
            "ct;;" to ShortcutTriggerError.LONG_SUFFIX,
            "ct@" to ShortcutTriggerError.SILENT_SUFFIX,
            "ct/" to ShortcutTriggerError.SILENT_SUFFIX,
        )
        for ((trigger, error) in cases) {
            assertEquals(trigger, error, ShortcutTriggerRules.error(trigger))
            assertFalse(trigger, TextShortcut(trigger = trigger, expansion = "x").canSave)
        }
    }

    @Test fun `stored invalid trigger stays readable but cannot be saved again`() {
        val entry = TextShortcut(trigger = "x.y", expansion = "cũ")
        assertTrue(entry.isValid)
        assertFalse(entry.canSave)
        ShortcutLibrary(entries = listOf(entry)).validate()
    }

    @Test fun `case variants follow clean stored case only`() {
        assertTrue(ShortcutTriggerRules.isCaseVariant("tp", "TP"))
        assertTrue(ShortcutTriggerRules.isCaseVariant("Tp", "tp"))
        assertTrue(ShortcutTriggerRules.isCaseVariant(";ct", ";CT"))
        assertFalse(ShortcutTriggerRules.isCaseVariant("iOS", "ios"))
        assertFalse(ShortcutTriggerRules.isCaseVariant("ct", "cta"))
        assertFalse(ShortcutTriggerRules.isCaseVariant("ct", "ct"))
    }

    @Test fun `duplicate draft takes the next free trigger and a fresh identity`() {
        val first = TextShortcut(trigger = "vn", expansion = "việt nam")
        val second = TextShortcut(trigger = "vn2", expansion = "khác")
        val library = ShortcutLibrary(entries = listOf(first, second))

        val draft = library.duplicateDraft(first)

        assertEquals("vn3", draft.trigger)
        assertEquals(first.expansion, draft.expansion)
        assertNotEquals(first.id, draft.id)
        assertEquals(
            "ct2;",
            ShortcutTriggerRules.duplicateTrigger("ct;", setOf("ct;")),
        )
        assertEquals(
            "vn3",
            ShortcutTriggerRules.duplicateTrigger("vn2", setOf("vn2")),
        )
        // Copying an older invalid entry still lands on a trigger that can fire.
        assertEquals("xy2", ShortcutTriggerRules.duplicateTrigger("x.y", setOf("x.y")))
        assertEquals("ct2", ShortcutTriggerRules.duplicateTrigger("ct@", setOf("ct@")))
    }
}
