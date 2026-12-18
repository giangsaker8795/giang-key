package app.funput.funput.ui.settings.dictionary

import app.funput.funput.R
import app.funput.funput.ime.suggestions.dictionary.DictionaryEditOutcome
import app.funput.funput.ui.settings.dictionary.model.DictionaryWordDraft
import app.funput.funput.ui.settings.dictionary.model.addMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DictionaryPageRulesTest {
    @Test fun `a draft is one word of at most 32 letters`() {
        assertTrue(DictionaryWordDraft("  Funput ").canSave)
        assertEquals("funput", DictionaryWordDraft("Funput").suggestionPreview)
        assertEquals(R.string.dictionary_add_spaced, DictionaryWordDraft("hai từ").problem)
        // Counted in code points, as the engine counts: thirty-two marked letters still fit.
        assertTrue(DictionaryWordDraft("ệ".repeat(32)).canSave)
        assertEquals(R.string.dictionary_add_too_long, DictionaryWordDraft("ệ".repeat(33)).problem)
        assertFalse(DictionaryWordDraft("   ").canSave)
        assertNull(DictionaryWordDraft("").problem)
    }

    @Test fun `a pasted list splits, dedupes and keeps invalid entries apart`() {
        val draft = DictionaryWordDraft("Giảng\nPOCO, funput; FUNPUT\nhai từ\n" + "ệ".repeat(33))

        assertEquals(listOf("Giảng", "POCO", "funput"), draft.validWords)
        assertEquals(1, draft.duplicateCount)
        assertEquals(listOf("hai từ", "ệ".repeat(33)), draft.invalidWords)
        assertTrue(draft.canSave)
        assertNull(draft.problem)
        assertEquals("giảng, poco, funput", draft.suggestionPreview)
    }

    @Test fun `a pasted list is capped at one hundred entries`() {
        val draft = DictionaryWordDraft((1..101).joinToString("\n") { "tu$it" })

        assertEquals(R.string.dictionary_add_too_many, draft.problem)
        assertFalse(draft.canSave)
    }

    @Test fun `only an applied add closes the sheet`() {
        assertNull(DictionaryEditOutcome.APPLIED.addMessage())
        assertEquals(R.string.dictionary_add_unchanged, DictionaryEditOutcome.UNCHANGED.addMessage())
        assertEquals(R.string.dictionary_add_limit, DictionaryEditOutcome.LIMIT_REACHED.addMessage())
        assertEquals(R.string.dictionary_add_invalid, DictionaryEditOutcome.INVALID.addMessage())
    }
}
