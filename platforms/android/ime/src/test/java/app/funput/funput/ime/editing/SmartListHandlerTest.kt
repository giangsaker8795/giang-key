package app.funput.funput.ime.editing

import app.funput.funput.ime.editing.gestures.GestureDocument
import app.funput.funput.ime.editing.gestures.handler
import app.funput.funput.ime.nativebridge.EngineConfiguration
import app.funput.funput.ime.nativebridge.VietnameseEngine
import app.funput.funput.keyboard.model.KeyAction
import org.junit.Assert.assertEquals
import org.junit.Test

/** Smart list continuation through the real Enter path, on the gesture tests' document. */
class SmartListHandlerTest {
    @Test
    fun enterOpensTheNextItemOfEveryListKind() {
        val bullet = GestureDocument("- mua bột")
        handler(bullet).onKeyAction(KeyAction.Enter)
        assertEquals("- mua bột\n- ", bullet.text)

        val numbered = GestureDocument("9. mua bột")
        handler(numbered).onKeyAction(KeyAction.Enter)
        assertEquals("9. mua bột\n10. ", numbered.text)

        val checkbox = GestureDocument("- [x] mua bột")
        handler(checkbox).onKeyAction(KeyAction.Enter)
        assertEquals("- [x] mua bột\n- [ ] ", checkbox.text)

        val quote = GestureDocument("> trích dẫn")
        handler(quote).onKeyAction(KeyAction.Enter)
        assertEquals("> trích dẫn\n> ", quote.text)
    }

    @Test
    fun enterOnAnEmptyItemRemovesTheMarkerWithoutANewline() {
        val document = GestureDocument("- mua bột\n- ")
        handler(document).onKeyAction(KeyAction.Enter)
        assertEquals("- mua bột\n", document.text)

        val numbered = GestureDocument("1. mua\n2. ")
        handler(numbered).onKeyAction(KeyAction.Enter)
        assertEquals("1. mua\n", numbered.text)
    }

    @Test
    fun anEnterThatSendsNeverContinuesButNewLineDoes() {
        val sent = GestureDocument("- mua bột")
        sendHandler(sent).onKeyAction(KeyAction.Enter)
        assertEquals("- mua bột", sent.text)

        val broken = GestureDocument("- mua bột")
        sendHandler(broken).onKeyAction(KeyAction.NewLine)
        assertEquals("- mua bột\n- ", broken.text)
    }

    @Test
    fun aSelectionOrMidLineCaretKeepsTheOrdinaryEnter() {
        val selected = GestureDocument("- mua bột")
        selected.select(2, 5)
        handler(selected).onKeyAction(KeyAction.Enter)
        assertEquals("- \n bột", selected.text)

        val midLine = GestureDocument("- mua bột")
        midLine.moveCursor(5)
        handler(midLine).onKeyAction(KeyAction.Enter)
        assertEquals("- mua\n bột", midLine.text)
    }

    @Test
    fun turningTheSettingOffOrAGuardedFieldKeepsTheOrdinaryEnter() {
        val off = GestureDocument("- mua bột")
        handler(off).also { it.listContinuationEnabled = false }.onKeyAction(KeyAction.Enter)
        assertEquals("- mua bột\n", off.text)

        val guarded = GestureDocument("- mua bột")
        ImeKeyActionHandler(
            composition = AndroidCompositionSession(BufferEngine()),
            editor = InputConnectionEditor(),
            connection = { guarded.proxy },
            enterCommand = { ImeEditCommand.CommitText("\n") },
            allowsDoubleSpacePeriod = { false },
        ).also { it.start(allowComposition = false) }.onKeyAction(KeyAction.Enter)
        assertEquals("- mua bột\n", guarded.text)
    }

    @Test
    fun aComposingWordCommitsAndTheListStillContinues() {
        // The fake document does not render composing text, so the typed letter never
        // lands in it; what matters is the item is not mistaken for an empty one and
        // the marker follows the newline the ordinary Enter path committed.
        val document = GestureDocument("- mua")
        val handler = ImeKeyActionHandler(
            composition = AndroidCompositionSession(BufferEngine()),
            editor = InputConnectionEditor(),
            connection = { document.proxy },
            enterCommand = { ImeEditCommand.CommitText("\n") },
        ).also { it.start() }
        handler.onKeyAction(KeyAction.Input("character-x", "x"))
        handler.onKeyAction(KeyAction.Enter)
        assertEquals("- mua\n- ", document.text)
    }

    private fun sendHandler(document: GestureDocument) = ImeKeyActionHandler(
        composition = AndroidCompositionSession(BufferEngine()),
        editor = InputConnectionEditor(),
        connection = { document.proxy },
        enterCommand = { ImeEditCommand.PerformEditorAction(4) },
    ).also { it.start(allowComposition = false) }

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
