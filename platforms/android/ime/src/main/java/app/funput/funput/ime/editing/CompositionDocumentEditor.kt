package app.funput.funput.ime.editing

import android.view.inputmethod.InputConnection
import app.funput.funput.ime.editing.composition.CommittedSelectionTracker
import app.funput.funput.ime.editing.keyevent.KeyEventBufferWriter
import app.funput.funput.ime.editing.keyevent.KeyEventSinkCaret
import app.funput.funput.ime.shortcuts.ShortcutTextCommitter
import app.funput.funput.shortcuts.model.ExpandedShortcutText

/**
 * Applies the engine buffer without exposing host-specific behavior to the engine session.
 *
 * Most editors get Android composing text. Broken hosts get committed replacements because they
 * ignore or decorate composing regions incorrectly. Sandbox hosts get KeyEvents only.
 */
internal class CompositionDocumentEditor(
    private val composingTextFactory: (String) -> CharSequence,
    private val keyEventWriter: KeyEventBufferWriter = KeyEventBufferWriter(),
) {
    private val committedWriter = CommittedBufferWriter()
    private val selection = CommittedSelectionTracker()
    private val sinkCaret = KeyEventSinkCaret()

    fun update(
        connection: InputConnection,
        mode: CompositionRenderMode,
        previous: String,
        current: String,
    ): Boolean = if (mode.usesComposingSpans) {
        connection.setComposingText(composingTextFactory(current), CursorAfterText)
    } else {
        replaceBeforeCursor(connection, mode, previous, current)
    }

    fun finish(connection: InputConnection?, mode: CompositionRenderMode, active: Boolean) {
        if (active && mode.usesComposingSpans) connection?.finishComposingText()
    }

    fun commitBoundary(
        connection: InputConnection,
        mode: CompositionRenderMode,
        previous: String,
        replacement: String?,
        boundary: String,
        cursorOffset: Int? = null,
    ): Boolean = if (mode.usesComposingSpans) {
        if (replacement != null) {
            ShortcutTextCommitter.commit(
                connection,
                ExpandedShortcutText(replacement, cursorOffset),
            )
        }
        else {
            connection.finishComposingText()
            connection.commitText(boundary, CursorAfterText)
        }
    } else if (replacement != null) {
        val replaced = replaceBeforeCursor(connection, mode, previous, replacement)
        if (replaced && cursorOffset != null && !mode.writesKeyEvents) {
            moveCaretLeft(connection, replacement.length - cursorOffset.coerceIn(0, replacement.length))
        }
        replaced
    } else {
        replaceBeforeCursor(connection, mode, "", boundary)
    }

    fun acceptSuggestion(
        connection: InputConnection,
        mode: CompositionRenderMode,
        prefix: String,
        candidate: String,
    ): Boolean = if (mode.usesComposingSpans) {
        connection.commitText("$candidate ", CursorAfterText)
    } else {
        replaceBeforeCursor(connection, mode, prefix, "$candidate ")
    }

    fun reopenWord(
        connection: InputConnection,
        mode: CompositionRenderMode,
        word: String,
    ): Boolean = if (mode.usesComposingSpans) {
        if (!connection.deleteSurroundingText(word.length, 0)) return false
        if (connection.setComposingText(composingTextFactory(word), CursorAfterText)) return true
        connection.commitText(word, CursorAfterText)
        false
    } else true.also { selection.forget() }

    /** Replaces [previous], already committed right before the caret, with [replacement]. */
    fun replaceCommitted(
        connection: InputConnection,
        mode: CompositionRenderMode,
        previous: String,
        replacement: String,
    ): Boolean = if (mode.usesComposingSpans) {
        connection.beginBatchEdit()
        try {
            connection.deleteSurroundingText(previous.length, 0) &&
                connection.commitText(replacement, CursorAfterText)
        } finally {
            connection.endBatchEdit()
        }
    } else {
        replaceBeforeCursor(connection, mode, previous, replacement)
    }

    fun ownsSelection(
        connection: InputConnection?,
        mode: CompositionRenderMode,
        text: String,
        selectionStart: Int,
        selectionEnd: Int,
        composingEnd: Int,
    ): Boolean = when {
        mode.usesComposingSpans -> selectionStart == composingEnd && selectionEnd == composingEnd
        mode.writesKeyEvents -> sinkCaret.owns(selectionStart, selectionEnd)
        else -> selection.owns(connection, text, selectionStart, selectionEnd)
    }

    /** A new input session begins; carets remembered from the last one mean nothing now. */
    fun startInput() = sinkCaret.forget()

    private fun moveCaretLeft(connection: InputConnection, count: Int) {
        repeat(count.coerceAtLeast(0)) {
            connection.sendKeyEvent(android.view.KeyEvent(0, 0, android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_DPAD_LEFT, 0))
            connection.sendKeyEvent(android.view.KeyEvent(0, 0, android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_DPAD_LEFT, 0))
        }
    }

    private fun replaceBeforeCursor(
        connection: InputConnection,
        mode: CompositionRenderMode,
        previous: String,
        replacement: String,
    ): Boolean {
        if (mode.writesKeyEvents) return keyEventWriter.replace(connection, previous, replacement)
        selection.expect(previous, replacement)
        return committedWriter.replace(connection, previous, replacement, mode.deleteWithKeyEvents)
    }

    private companion object {
        const val CursorAfterText = 1
    }
}
