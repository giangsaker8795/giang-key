package app.funput.funput.ime.editing

import app.funput.funput.ime.editing.gestures.GestureDocument
import app.funput.funput.ime.editing.gestures.handler
import app.funput.funput.ime.nativebridge.EngineConfiguration
import app.funput.funput.ime.nativebridge.VietnameseEngine
import app.funput.funput.keyboard.model.KeyAction
import org.junit.Assert.assertEquals
import org.junit.Test

/** Smart quotes through the real key path, on the fake document the gesture tests use. */
class SmartQuotesHandlerTest {
    @Test
    fun straightQuotesCurlOpenAndClosed() {
        val document = GestureDocument("anh nói ")
        val handler = handler(document)
        handler.onKeyAction(KeyAction.Input("punctuation-quote", "\""))
        assertEquals("anh nói “", document.text)

        val closing = GestureDocument("anh nói “chào")
        handler(closing).onKeyAction(KeyAction.Input("punctuation-quote", "\""))
        assertEquals("anh nói “chào”", closing.text)

        val single = GestureDocument("anh nói ‘chào")
        handler(single).onKeyAction(KeyAction.Input("punctuation-apostrophe", "'"))
        assertEquals("anh nói ‘chào’", single.text)
    }

    @Test
    fun threeDotsBecomeAnEllipsisAndTheNextLetterKeepsItsSpace() {
        val document = GestureDocument("xong..")
        val handler = handler(document)
        handler.onKeyAction(KeyAction.Input("punctuation-period", "."))
        assertEquals("xong…", document.text)

        // The punctuation cleanup space "..." used to earn survives as "… ".
        handler.onKeyAction(KeyAction.Input("character-r", "r"))
        assertEquals("xong… r", document.text)
    }

    @Test
    fun aStandaloneDoubleHyphenBecomesAnEnDashOnTheConfirmingSpace() {
        val document = GestureDocument("anh đi --")
        handler(document).onKeyAction(KeyAction.Space)
        assertEquals("anh đi – ", document.text)

        val flag = GestureDocument("chạy --flag")
        handler(flag).onKeyAction(KeyAction.Space)
        assertEquals("chạy --flag ", flag.text)

        val attached = GestureDocument("anh đi--")
        handler(attached).onKeyAction(KeyAction.Space)
        assertEquals("anh đi-- ", attached.text)
    }

    @Test
    fun aStandaloneArrowAndFractionConvertOnTheConfirmingSpace() {
        val arrow = GestureDocument("bột ->")
        handler(arrow).onKeyAction(KeyAction.Space)
        assertEquals("bột → ", arrow.text)

        val glued = GestureDocument("a->")
        handler(glued).onKeyAction(KeyAction.Space)
        assertEquals("a-> ", glued.text)

        val fraction = GestureDocument("thêm 1/2")
        handler(fraction).onKeyAction(KeyAction.Space)
        assertEquals("thêm ½ ", fraction.text)

        val date = GestureDocument("ngày 18/12")
        handler(date).onKeyAction(KeyAction.Space)
        assertEquals("ngày 18/12 ", date.text)
    }

    @Test
    fun unitsDimensionsTimesAndSymbolsConvertOnTheConfirmingSpace() {
        val cases = listOf(
            "diện tích 5m2" to "diện tích 5m² ",
            "nóng 30oC" to "nóng 30°C ",
            "khổ 20x30" to "khổ 20×30 ",
            "lúc 7h30" to "lúc 7:30 ",
            "nhỏ <=" to "nhỏ ≤ ",
        )
        for ((before, after) in cases) {
            val document = GestureDocument(before)
            handler(document).onKeyAction(KeyAction.Space)
            assertEquals(after, document.text)
        }
    }

    @Test
    fun codesAndInvalidTimesStayExactlyAsTypedThroughTheHandler() {
        for (before in listOf("mã AB5m2", "màu 0x30", "lúc 24h30", "a<=")) {
            val document = GestureDocument(before)
            handler(document).onKeyAction(KeyAction.Space)
            assertEquals("$before ", document.text)
        }
    }

    @Test
    fun anApostropheInsideAnEnglishWordStaysStraight() {
        val document = GestureDocument("don")
        val handler = handler(document)
        handler.onKeyAction(KeyAction.Input("punctuation-apostrophe", "'"))
        assertEquals("don’", document.text)

        // The following letter proves it was an apostrophe, not a closing quote.
        handler.onKeyAction(KeyAction.Input("character-t", "t"))
        assertEquals("don't", document.text)

        val quoted = GestureDocument("‘chào’")
        handler(quoted).onKeyAction(KeyAction.Input("character-b", "b"))
        assertEquals("‘chào’ b", quoted.text)
    }

    @Test
    fun turningTheSettingOffKeepsTextExactlyAsTyped() {
        val quote = GestureDocument("anh nói ")
        handler(quote).also { it.smartQuotesEnabled = false }
            .onKeyAction(KeyAction.Input("punctuation-quote", "\""))
        assertEquals("anh nói \"", quote.text)

        val dots = GestureDocument("xong..")
        handler(dots).also { it.smartQuotesEnabled = false }
            .onKeyAction(KeyAction.Input("punctuation-period", "."))
        assertEquals("xong...", dots.text)

        val dash = GestureDocument("anh đi --")
        handler(dash).also { it.smartQuotesEnabled = false }.onKeyAction(KeyAction.Space)
        assertEquals("anh đi -- ", dash.text)
    }

    @Test
    fun aFieldTheGuardExcludesIsNeverCurled() {
        // The shared double-space guard is what keeps passwords, email, web address,
        // code and raw-key fields out; here it simply says no.
        val document = GestureDocument("anh nói ")
        val handler = ImeKeyActionHandler(
            composition = AndroidCompositionSession(BufferEngine()),
            editor = InputConnectionEditor(),
            connection = { document.proxy },
            enterCommand = { ImeEditCommand.CommitText("\n") },
            allowsDoubleSpacePeriod = { false },
        ).also { it.start(allowComposition = false) }
        handler.onKeyAction(KeyAction.Input("punctuation-quote", "\""))
        assertEquals("anh nói \"", document.text)
    }

    @Test
    fun aSelectionIsWrappedInCurlyQuotesNotReplaced() {
        val document = GestureDocument("xin chào bạn")
        document.select(9, 12)
        handler(document).onKeyAction(KeyAction.Input("punctuation-quote", "\""))
        assertEquals("xin chào “bạn”", document.text)
    }

    @Test
    fun midWordEditingIsLeftAlone() {
        val document = GestureDocument("chàobạn")
        document.moveCursor(4)
        handler(document).onKeyAction(KeyAction.Input("punctuation-quote", "\""))
        assertEquals("chào\"bạn", document.text)

        val dash = GestureDocument("anh đi --bạn")
        dash.moveCursor(9)
        handler(dash).onKeyAction(KeyAction.Space)
        assertEquals("anh đi -- bạn", dash.text)
    }

    @Test
    fun aClosingQuoteAfterAComposingWordCurlsWithoutTouchingTheWord() {
        // The fake document does not render composing text, so the word stands in the
        // document as the editor would show it; the letter starts a real composition,
        // and the quote boundary commits it before the quote alone is rewritten.
        val document = GestureDocument("“chào")
        val handler = ImeKeyActionHandler(
            composition = AndroidCompositionSession(BufferEngine()),
            editor = InputConnectionEditor(),
            connection = { document.proxy },
            enterCommand = { ImeEditCommand.CommitText("\n") },
        ).also { it.start() }
        handler.onKeyAction(KeyAction.Input("character-x", "x"))
        handler.onKeyAction(KeyAction.Input("punctuation-quote", "\""))
        assertEquals("“chào”", document.text)
    }

    @Test
    fun aLetterJoiningACompositionRestoresNothing() {
        val document = GestureDocument("don’")
        val handler = ImeKeyActionHandler(
            composition = AndroidCompositionSession(BufferEngine()),
            editor = InputConnectionEditor(),
            connection = { document.proxy },
            enterCommand = { ImeEditCommand.CommitText("\n") },
        ).also { it.start() }
        // The digit starts a composition; the letter belongs to it, so the ’ before
        // the caret is not rewritten underneath the composing word.
        handler.onKeyAction(KeyAction.Input("digit-1", "1"))
        handler.onKeyAction(KeyAction.Input("character-t", "t"))
        assertEquals("don’", document.text)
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
