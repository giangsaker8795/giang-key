package app.funput.funput.ime.editing.gestures

import android.view.inputmethod.InputConnection
import app.funput.funput.ime.editing.AndroidCompositionSession
import app.funput.funput.ime.editing.ImeEditCommand
import app.funput.funput.ime.editing.ImeKeyActionHandler
import app.funput.funput.ime.editing.InputConnectionEditor
import app.funput.funput.ime.nativebridge.EngineConfiguration
import app.funput.funput.ime.nativebridge.VietnameseEngine
import app.funput.funput.keyboard.model.KeyAction
import java.lang.reflect.Proxy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ImeGestureEditorTest {
    @Test
    fun aSecondQuickSpaceBecomesAFullStop() {
        val document = GestureDocument("xin chao")
        spaceTwice(document)
        assertEquals("xin chao. ", document.text)
    }

    @Test
    fun disablingTheSettingResetsTheDoubleTapSequence() {
        val document = GestureDocument("xin chao")
        val handler = handler(document)
        handler.onKeyAction(KeyAction.Space)
        handler.smartGesturesEnabled = false
        handler.smartGesturesEnabled = true
        handler.onKeyAction(KeyAction.Space)
        assertEquals("xin chao  ", document.text)
    }

    @Test
    fun aKeyBetweenTheSpacesBreaksTheSequence() {
        val document = GestureDocument("xin")
        val handler = handler(document)
        handler.onKeyAction(KeyAction.Space)
        handler.onKeyAction(KeyAction.Input("character-a", "a"))
        handler.onKeyAction(KeyAction.Space)
        handler.onKeyAction(KeyAction.Space)
        assertEquals("xin a. ", document.text)
    }

    @Test
    fun nothingIsSubstitutedWhenTheSettingIsOff() {
        val document = GestureDocument("xin chao")
        val handler = handler(document)
        handler.smartGesturesEnabled = false
        spaceTwice(document, handler)
        assertEquals("xin chao  ", document.text)
    }

    @Test
    fun turningOffTheDoubleSpaceSettingKeepsTwoSpaces() {
        val document = GestureDocument("xin chao")
        val handler = handler(document)
        handler.doubleSpacePeriodEnabled = false
        spaceTwice(document, handler)
        assertEquals("xin chao  ", document.text)
    }

    @Test
    fun aDomainIsNotSubstituted() {
        val document = GestureDocument("giang.pro.vn")
        spaceTwice(document)
        assertEquals("giang.pro.vn  ", document.text)
    }

    @Test
    fun aPunctuatedEndingIsNotSubstitutedAgain() {
        val document = GestureDocument("xin chao. ")
        spaceTwice(document)
        assertEquals("xin chao.   ", document.text)
    }

    @Test
    fun finishResetsTheDoubleTapSequence() {
        val document = GestureDocument("xin chao")
        val handler = handler(document)
        handler.onKeyAction(KeyAction.Space)
        handler.finish()
        handler.start(allowComposition = false)
        handler.onKeyAction(KeyAction.Space)
        assertEquals("xin chao  ", document.text)
    }

    @Test
    fun aWordSwipeCanBeUndoneExactly() {
        val document = GestureDocument("xin chào ")
        val handler = handler(document)

        handler.onKeyAction(KeyAction.DeleteWord)

        assertEquals("xin ", document.text)
        assertEquals("chào", handler.deletedTextUndoChip())
        assertTrue(handler.undoDeletedText())
        assertEquals("xin chào ", document.text)
        assertNull(handler.deletedTextUndoChip())
    }

    @Test
    fun typingAfterAWordSwipeClearsTheUndoChip() {
        val document = GestureDocument("xin chào ")
        val handler = handler(document)
        handler.onKeyAction(KeyAction.DeleteWord)

        handler.onKeyAction(KeyAction.Input("character-a", "a"))

        assertNull(handler.deletedTextUndoChip())
    }

    @Test
    fun turningOffDeletedTextUndoKeepsNoChip() {
        val document = GestureDocument("xin chào ")
        val handler = handler(document)
        handler.deletedTextUndoEnabled = false

        handler.onKeyAction(KeyAction.DeleteWord)

        assertEquals("xin ", document.text)
        assertNull(handler.deletedTextUndoChip())
    }

    @Test
    fun deletingASelectionCanBeUndoneExactly() {
        val document = GestureDocument("xin chào bạn")
        val handler = handler(document)
        document.select(4, 8)

        handler.onKeyAction(KeyAction.Backspace)

        assertEquals("xin  bạn", document.text)
        assertEquals("chào", handler.deletedTextUndoChip())
        assertTrue(handler.undoDeletedText())
        assertEquals("xin chào bạn", document.text)
    }

    private fun spaceTwice(
        document: GestureDocument,
        handler: ImeKeyActionHandler = handler(document),
    ) {
        handler.onKeyAction(KeyAction.Space)
        handler.onKeyAction(KeyAction.Space)
    }
}

internal fun handler(document: GestureDocument) = ImeKeyActionHandler(
    composition = AndroidCompositionSession(IdleEngine()),
    editor = InputConnectionEditor(),
    connection = { document.proxy },
    enterCommand = { ImeEditCommand.CommitText("\n") },
).also { it.start(allowComposition = false) }

internal class IdleEngine : VietnameseEngine {
    override fun process(codePoint: Int): String = ""
    override fun processBoundary(codePoint: Int): String? = null
    override fun backspace(): String = ""
    override fun configure(configuration: EngineConfiguration) = Unit
    override fun adopt(word: String): Boolean = false
    override fun setEnabled(enabled: Boolean) = Unit
    override fun clear() = Unit
    override fun close() = Unit
}

internal class GestureDocument(initial: String) {
    private val document = StringBuilder(initial)
    var cursor: Int = initial.length
        private set
    private var selectionStart = -1
    private var selectionEnd = -1

    private companion object {
        const val GraphemeLookback = 128
    }

    fun select(start: Int, end: Int) {
        selectionStart = start
        selectionEnd = end
        cursor = end
    }

    fun moveCursor(position: Int) {
        selectionStart = -1
        selectionEnd = -1
        cursor = position
    }

    /** How many key events the IME handed to the editor. Their contents cannot be read here:
     *  android.jar's KeyEvent getters throw in a JVM unit test. */
    var keyEventCount = 0
        private set
    val text: String get() = document.toString()
    val proxy: InputConnection = Proxy.newProxyInstance(
        InputConnection::class.java.classLoader,
        arrayOf(InputConnection::class.java),
    ) { _, method, arguments ->
        when (method.name) {
            "commitText" -> true.also {
                val value = arguments?.first().toString()
                // Android's newCursorPosition: >0 counts from the end of the text
                // (1 is right after it), <=0 from its start (0 is right before it).
                val newCursor = arguments?.getOrNull(1) as? Int ?: 1
                val start = if (selectionStart >= 0) selectionStart else cursor
                if (selectionStart >= 0) document.delete(selectionStart, selectionEnd)
                document.insert(start, value)
                cursor = if (newCursor > 0) {
                    start + value.length + newCursor - 1
                } else {
                    start + newCursor
                }
                selectionStart = -1
                selectionEnd = -1
            }
            "deleteSurroundingText" -> true.also {
                val before = arguments?.first() as Int
                val after = arguments?.getOrNull(1) as? Int ?: 0
                document.delete(cursor - before, cursor + after)
                cursor -= before
            }
            "deleteSurroundingTextInCodePoints" -> true.also {
                val before = arguments?.first() as Int
                val after = arguments?.getOrNull(1) as? Int ?: 0
                val start = document.offsetByCodePoints(cursor, -before)
                val end = document.offsetByCodePoints(cursor, after)
                document.delete(start, end)
                cursor = start
            }
            "getSelectedText" -> if (selectionStart >= 0) {
                document.substring(selectionStart, selectionEnd)
            } else {
                null
            }
            "getTextBeforeCursor" -> {
                // The grapheme lookback answers empty: BreakIterator is not usable on
                // the JVM, so ordinary Backspace takes the code-point delete path.
                if (arguments?.first() as Int == GraphemeLookback) ""
                else {
                    val base = if (selectionStart >= 0) selectionStart else cursor
                    document.substring((base - arguments.first() as Int).coerceAtLeast(0), base)
                }
            }
            "getTextAfterCursor" -> {
                val base = if (selectionEnd >= 0) selectionEnd else cursor
                document.substring(base, (base + arguments?.first() as Int).coerceAtMost(document.length))
            }
            "setSelection" -> true.also {
                cursor = arguments?.first() as Int
                selectionStart = -1
                selectionEnd = -1
            }
            "getExtractedText" -> null
            "sendKeyEvent" -> true.also { keyEventCount++ }
            "finishComposingText", "beginBatchEdit", "endBatchEdit" -> true
            else -> false
        }
    } as InputConnection
}
