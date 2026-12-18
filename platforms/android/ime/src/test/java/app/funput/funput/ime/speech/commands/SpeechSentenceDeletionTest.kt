package app.funput.funput.ime.speech.commands

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpeechSentenceDeletionTest {
    private fun remaining(context: String): String {
        val span = SpeechSentenceDeletion.spanBeforeCursor(context) ?: return context
        return context.dropLast(span)
    }

    @Test
    fun onlyTheLastSentenceGoes() {
        assertEquals("Câu 1.", remaining("Câu 1. Câu 2."))
        assertEquals("Câu 1.", remaining("Câu 1. Câu 2. "))
        assertEquals("Ổn không?", remaining("Ổn không? Rất ổn!"))
        assertEquals("", remaining("Chỉ 1 câu chưa có dấu"))
        assertEquals("Đoạn 1\n", remaining("Đoạn 1\nCâu cuối"))
        assertEquals("Anh nói \u201Cngon.\u201D", remaining("Anh nói \u201Cngon.\u201D Câu sau."))
    }

    @Test
    fun blankContextDeletesNothing() {
        assertNull(SpeechSentenceDeletion.spanBeforeCursor(null))
        assertNull(SpeechSentenceDeletion.spanBeforeCursor(""))
        assertNull(SpeechSentenceDeletion.spanBeforeCursor("   "))
    }
}
