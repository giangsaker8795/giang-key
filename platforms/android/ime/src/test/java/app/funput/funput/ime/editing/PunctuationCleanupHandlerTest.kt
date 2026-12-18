package app.funput.funput.ime.editing

import app.funput.funput.ime.editing.gestures.GestureDocument
import app.funput.funput.ime.editing.gestures.handler
import app.funput.funput.ime.nativebridge.EngineConfiguration
import app.funput.funput.ime.nativebridge.VietnameseEngine
import app.funput.funput.keyboard.model.KeyAction
import org.junit.Assert.assertEquals
import org.junit.Test

/** The cleanup through the real key path, on the fake document the gesture tests use. */
class PunctuationCleanupHandlerTest {
    @Test
    fun aStraySpaceBeforePunctuationIsRemoved() {
        val document = GestureDocument("xin chào ")
        handler(document).onKeyAction(KeyAction.Input("punctuation-period", "."))
        assertEquals("xin chào.", document.text)

        val percent = GestureDocument("giá 50 ")
        handler(percent).onKeyAction(KeyAction.Input("punctuation-percent", "%"))
        assertEquals("giá 50%", percent.text)
    }

    @Test
    fun aLetterAfterPunctuationGainsItsSpace() {
        val document = GestureDocument("chào,")
        handler(document).onKeyAction(KeyAction.Input("character-b", "b"))
        assertEquals("chào, b", document.text)

        val sentence = GestureDocument("xong.")
        handler(sentence).onKeyAction(KeyAction.Input("character-r", "R"))
        assertEquals("xong. R", sentence.text)
    }

    @Test
    fun domainsAndAbbreviationsAreTypedExactly() {
        val domain = GestureDocument("giang.pro.")
        handler(domain).onKeyAction(KeyAction.Input("character-v", "v"))
        assertEquals("giang.pro.v", domain.text)

        val abbreviation = GestureDocument("TP.")
        handler(abbreviation).onKeyAction(KeyAction.Input("character-h", "H"))
        assertEquals("TP.H", abbreviation.text)
    }

    @Test
    fun bracketAndQuoteSpacingIsRepaired() {
        val opening = GestureDocument("( ")
        handler(opening).onKeyAction(KeyAction.Input("character-c", "c"))
        assertEquals("(c", opening.text)

        val closing = GestureDocument("(chào)")
        handler(closing).onKeyAction(KeyAction.Input("character-b", "b"))
        assertEquals("(chào) b", closing.text)

        val quoted = GestureDocument("“chào ")
        handler(quoted).onKeyAction(KeyAction.Input("punctuation-quote", "\""))
        assertEquals("“chào”", quoted.text)

        val degree = GestureDocument("30 ")
        handler(degree).onKeyAction(KeyAction.Input("punctuation-degree", "°"))
        assertEquals("30°", degree.text)
    }

    @Test
    fun aDoubledCommaOrSemicolonIsSwallowed() {
        val comma = GestureDocument("chào,")
        val commaHandler = handler(comma)
        commaHandler.onKeyAction(KeyAction.Input("punctuation-comma", ","))
        assertEquals("chào,", comma.text)
        commaHandler.onKeyAction(KeyAction.Space)
        commaHandler.onKeyAction(KeyAction.Input("character-b", "b"))
        assertEquals("chào, b", comma.text)

        val semicolon = GestureDocument("chào;")
        handler(semicolon).onKeyAction(KeyAction.Input("punctuation-semicolon", ";"))
        assertEquals("chào;", semicolon.text)
    }

    @Test
    fun turningTheSettingOffKeepsTextExactlyAsTyped() {
        val document = GestureDocument("xin chào ")
        val handler = handler(document)
        handler.punctuationCleanupEnabled = false
        handler.onKeyAction(KeyAction.Input("punctuation-period", "."))
        assertEquals("xin chào .", document.text)

        val comma = GestureDocument("chào,")
        val commaHandler = handler(comma)
        commaHandler.punctuationCleanupEnabled = false
        commaHandler.onKeyAction(KeyAction.Input("character-b", "b"))
        assertEquals("chào,b", comma.text)
    }

    @Test
    fun aFieldTheGuardExcludesIsNeverCleaned() {
        // The shared double-space guard is what keeps passwords, email, web address,
        // code and raw-key fields out; here it simply says no.
        val document = GestureDocument("chào,")
        val handler = ImeKeyActionHandler(
            composition = AndroidCompositionSession(BufferEngine()),
            editor = InputConnectionEditor(),
            connection = { document.proxy },
            enterCommand = { ImeEditCommand.CommitText("\n") },
            allowsDoubleSpacePeriod = { false },
        ).also { it.start(allowComposition = false) }
        handler.onKeyAction(KeyAction.Input("character-b", "b"))
        assertEquals("chào,b", document.text)
    }

    @Test
    fun aSelectionIsReplacedNotCleaned() {
        val document = GestureDocument("xin chào bạn")
        document.select(9, 12)
        handler(document).onKeyAction(KeyAction.Input("punctuation-period", "."))
        assertEquals("xin chào .", document.text)
    }

    @Test
    fun midWordEditingGainsNoSpace() {
        val document = GestureDocument("chào,bạn")
        document.moveCursor(5)
        handler(document).onKeyAction(KeyAction.Input("character-x", "x"))
        assertEquals("chào,xbạn", document.text)
    }

    @Test
    fun aComposingWordIsNeverSplitByAnInsertedSpace() {
        val document = GestureDocument("chào,")
        val handler = ImeKeyActionHandler(
            composition = AndroidCompositionSession(BufferEngine()),
            editor = InputConnectionEditor(),
            connection = { document.proxy },
            enterCommand = { ImeEditCommand.CommitText("\n") },
        ).also { it.start() }
        // The digit starts a composition without earning a space; the letter after it
        // belongs to that composition, so no space may be written in between.
        handler.onKeyAction(KeyAction.Input("digit-1", "1"))
        handler.onKeyAction(KeyAction.Input("character-b", "b"))
        assertEquals("chào,", document.text)
    }

    /** An engine whose buffer simply accumulates, so composition state is real. */
    private class BufferEngine : VietnameseEngine {
        private var buffer = ""
        override fun process(codePoint: Int): String {
            buffer += codePoint.toChar()
            return buffer
        }
        override fun processBoundary(codePoint: Int): String? = null
        override fun backspace(): String = buffer.dropLast(1).also { buffer = it }
        override fun configure(configuration: EngineConfiguration) = Unit
        override fun adopt(word: String): Boolean = false
        override fun setEnabled(enabled: Boolean) = Unit
        override fun clear() { buffer = "" }
        override fun close() = Unit
    }
}
