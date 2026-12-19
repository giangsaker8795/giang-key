package app.funput.funput.ime.shortcuts

import android.view.inputmethod.InputConnection
import app.funput.funput.shortcuts.model.ExpandedShortcutText

/** Commits an expanded shortcut and leaves the caret at {con-tro} when present. */
internal object ShortcutTextCommitter {
    fun commit(connection: InputConnection, expanded: ExpandedShortcutText): Boolean {
        val offset = expanded.cursorOffset ?: return connection.commitText(expanded.text, 1)
        val safeOffset = offset.coerceIn(0, expanded.text.length)
        val prefix = expanded.text.substring(0, safeOffset)
        val suffix = expanded.text.substring(safeOffset)
        connection.beginBatchEdit()
        return try {
            if (prefix.isNotEmpty() && !connection.commitText(prefix, 1)) return false
            if (suffix.isEmpty()) true else connection.commitText(suffix, 0)
        } finally {
            connection.endBatchEdit()
        }
    }
}
