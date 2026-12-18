package app.funput.funput.ime.editing

import app.funput.funput.ime.editing.gestures.GestureDocument
import app.funput.funput.ime.editing.gestures.handler
import app.funput.funput.ime.nativebridge.EngineConfiguration
import app.funput.funput.ime.nativebridge.VietnameseEngine
import app.funput.funput.keyboard.model.KeyAction
import org.junit.Assert.assertEquals
import org.junit.Test

/** Smart pairs through the real key path, on the fake document the gesture tests use. */
class SmartPairsHandlerTest {
    @Test
    fun anOpeningBracketWritesItsPartnerAndLeavesTheCaretBetween() {
        val document = GestureDocument("anh nói ")
        val handler = handler(document)
        handler.onKeyAction(KeyAction.Input("punctuation-paren-open", "("))
        assertEquals("anh nói ()", document.text)
        assertEquals(9, document.cursor)

        // The words go inside, and typing the closing bracket steps over the partner.
        handler.onKeyAction(KeyAction.Input("character-a", "a"))
        handler.onKeyAction(KeyAction.Input("punctuation-paren-close", ")"))
        assertEquals("anh nói (a)", document.text)
        assertEquals(11, document.cursor)

        val square = GestureDocument("")
        handler(square).onKeyAction(KeyAction.Input("punctuation-bracket-open", "["))
        assertEquals("[]", square.text)
        assertEquals(1, square.cursor)
    }

    @Test
    fun aClosingBracketStepsOverItsTwinInsteadOfDoubling() {
        val document = GestureDocument("(chào)")
        document.moveCursor(5)
        handler(document).onKeyAction(KeyAction.Input("punctuation-paren-close", ")"))
        assertEquals("(chào)", document.text)
        assertEquals(6, document.cursor)
    }

    @Test
    fun backspaceBetweenAnEmptyPairRemovesBothHalves() {
        val document = GestureDocument("anh () bạn")
        document.moveCursor(5)
        handler(document).onKeyAction(KeyAction.Backspace)
        assertEquals("anh  bạn", document.text)
        assertEquals(4, document.cursor)

        val filled = GestureDocument("(x)")
        filled.moveCursor(2)
        handler(filled).onKeyAction(KeyAction.Backspace)
        assertEquals("()", filled.text)
    }

    @Test
    fun typingABracketOrQuoteOverASelectionWrapsIt() {
        val bracket = GestureDocument("xin chào bạn")
        bracket.select(9, 12)
        handler(bracket).onKeyAction(KeyAction.Input("punctuation-paren-open", "("))
        assertEquals("xin chào (bạn)", bracket.text)

        val quote = GestureDocument("xin chào bạn")
        quote.select(9, 12)
        handler(quote).onKeyAction(KeyAction.Input("punctuation-quote", "\""))
        assertEquals("xin chào “bạn”", quote.text)

        val single = GestureDocument("xin chào bạn")
        single.select(9, 12)
        handler(single).onKeyAction(KeyAction.Input("punctuation-apostrophe", "'"))
        assertEquals("xin chào ‘bạn’", single.text)
    }

    @Test
    fun midWordEditingGetsNoPartner() {
        val document = GestureDocument("chào")
        document.moveCursor(0)
        handler(document).onKeyAction(KeyAction.Input("punctuation-paren-open", "("))
        assertEquals("(chào", document.text)
    }

    @Test
    fun turningTheSettingOffKeepsTextExactlyAsTyped() {
        val document = GestureDocument("anh ")
        handler(document).also { it.smartPairsEnabled = false }
            .onKeyAction(KeyAction.Input("punctuation-paren-open", "("))
        assertEquals("anh (", document.text)

        val selected = GestureDocument("xin chào bạn")
        selected.select(9, 12)
        handler(selected).also { it.smartPairsEnabled = false }
            .onKeyAction(KeyAction.Input("punctuation-paren-open", "("))
        assertEquals("xin chào (", selected.text)
    }

    @Test
    fun aFieldTheGuardExcludesIsNeverPaired() {
        val document = GestureDocument("anh ")
        ImeKeyActionHandler(
            composition = AndroidCompositionSession(BufferEngine()),
            editor = InputConnectionEditor(),
            connection = { document.proxy },
            enterCommand = { ImeEditCommand.CommitText("\n") },
            allowsDoubleSpacePeriod = { false },
        ).also { it.start(allowComposition = false) }
            .onKeyAction(KeyAction.Input("punctuation-paren-open", "("))
        assertEquals("anh (", document.text)
    }

    @Test
    fun aComposingWordCommitsBeforeThePairRepair() {
        // The fake document does not render composing text; the letter starts a real
        // composition and the closing bracket boundary commits it before stepping over.
        val document = GestureDocument("(chào)")
        document.moveCursor(5)
        val handler = ImeKeyActionHandler(
            composition = AndroidCompositionSession(BufferEngine()),
            editor = InputConnectionEditor(),
            connection = { document.proxy },
            enterCommand = { ImeEditCommand.CommitText("\n") },
        ).also { it.start() }
        handler.onKeyAction(KeyAction.Input("character-x", "x"))
        handler.onKeyAction(KeyAction.Input("punctuation-paren-close", ")"))
        assertEquals("(chào)", document.text)
        assertEquals(6, document.cursor)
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
