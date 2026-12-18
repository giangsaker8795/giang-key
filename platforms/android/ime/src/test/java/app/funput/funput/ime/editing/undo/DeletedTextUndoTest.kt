package app.funput.funput.ime.editing.undo

import android.view.inputmethod.InputConnection
import java.lang.reflect.Proxy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeletedTextUndoTest {
    @Test
    fun restoresTheExactDeletedTextIncludingWhitespace() {
        val editor = UndoEditor(before = "xin ", after = "bạn")
        val undo = DeletedTextUndo()
        undo.capture("chào\n", beforeAnchor = "xin ", afterAnchor = "bạn")

        assertEquals("chào", undo.chipText())
        assertTrue(undo.undo(editor.proxy))
        assertEquals("chào\n", editor.committed)
        assertNull(undo.chipText())
    }

    @Test
    fun movingTheCaretRefusesRestoreAndForgetsTheDeletion() {
        val editor = UndoEditor(before = "nơi khác ", after = "bạn")
        val undo = DeletedTextUndo()
        undo.capture("chào ", beforeAnchor = "xin ", afterAnchor = "bạn")

        assertFalse(undo.undo(editor.proxy))
        assertNull(editor.committed)
        assertNull(undo.chipText())
    }

    @Test
    fun sensitiveFieldsAndTheOffSettingNeverRetainDeletedText() {
        val sensitive = DeletedTextUndo { false }
        sensitive.capture("mật khẩu", beforeAnchor = "", afterAnchor = "")
        assertNull(sensitive.chipText())

        val disabled = DeletedTextUndo().apply { enabled = false }
        disabled.capture("chào", beforeAnchor = "", afterAnchor = "")
        assertNull(disabled.chipText())
    }

    @Test
    fun veryLongDeletionsAreNotRetained() {
        val undo = DeletedTextUndo()
        undo.capture("a".repeat(513), beforeAnchor = "", afterAnchor = "")
        assertNull(undo.chipText())
    }

    private class UndoEditor(
        private val before: String,
        private val after: String,
    ) {
        var committed: String? = null
            private set

        val proxy: InputConnection = Proxy.newProxyInstance(
            InputConnection::class.java.classLoader,
            arrayOf(InputConnection::class.java),
        ) { _, method, arguments ->
            when (method.name) {
                "getSelectedText" -> null
                "getTextBeforeCursor" -> before.takeLast(arguments?.first() as Int)
                "getTextAfterCursor" -> after.take(arguments?.first() as Int)
                "commitText" -> true.also { committed = arguments?.first().toString() }
                else -> false
            }
        } as InputConnection
    }
}
