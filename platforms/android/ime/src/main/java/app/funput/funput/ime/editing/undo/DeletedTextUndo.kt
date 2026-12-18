package app.funput.funput.ime.editing.undo

import android.view.inputmethod.InputConnection

/**
 * The last large deletion, kept only in memory so one tap can put it back.
 *
 * This is deliberately not clipboard history: nothing is persisted, copied to
 * the system clipboard, or included in config export. The surrounding anchors
 * are checked before restoring, so moving the caret elsewhere cannot make the
 * chip insert the deleted text into the wrong place.
 */
internal class DeletedTextUndo(
    private val allowed: () -> Boolean = { true },
) {
    var enabled = true
        set(value) {
            field = value
            if (!value) clear()
        }

    private var deleted: DeletedText? = null

    /** A compact label for the toolbar chip, or null when there is nothing to restore. */
    fun chipText(): String? = deleted?.let { preview(it.text) }

    /**
     * Remembers [text] after it has really been deleted. [beforeAnchor] and
     * [afterAnchor] are the text immediately around the deletion point.
     */
    fun capture(text: String, beforeAnchor: String, afterAnchor: String) {
        deleted = if (
            enabled && allowed() && text.isNotEmpty() && text.length <= MaxDeletedLength
        ) {
            DeletedText(
                text = text,
                beforeAnchor = beforeAnchor.takeLast(AnchorLength),
                afterAnchor = afterAnchor.take(AnchorLength),
            )
        } else {
            null
        }
    }

    fun clear() {
        deleted = null
    }

    /**
     * Restores the exact deleted text at the original deletion point.
     * Returns false, and forgets the deletion, when the caret has moved or a
     * selection is active.
     */
    fun undo(connection: InputConnection?): Boolean {
        val pending = deleted ?: return false
        if (connection == null || !enabled || !allowed()) {
            clear()
            return false
        }
        if (!connection.getSelectedText(0).isNullOrEmpty() || !anchorsMatch(connection, pending)) {
            clear()
            return false
        }
        val restored = connection.commitText(pending.text, CursorAfterText)
        if (restored) clear()
        return restored
    }

    private fun anchorsMatch(connection: InputConnection, pending: DeletedText): Boolean {
        val before = connection.getTextBeforeCursor(pending.beforeAnchor.length, 0)?.toString()
        val after = connection.getTextAfterCursor(pending.afterAnchor.length, 0)?.toString()
        // A host that will not expose its text leaves the chip armed; a host
        // that answers with different surroundings proves the caret moved.
        return (before == null || before == pending.beforeAnchor) &&
            (after == null || after == pending.afterAnchor)
    }

    private fun preview(text: String): String {
        val compact = text.replace(WhitespaceRun, " ").trim()
        if (compact.isEmpty()) {
            return if (text.any { it == '\n' || it == '\r' }) "xuống dòng" else "khoảng trắng"
        }
        return if (compact.length <= PreviewLength) compact
        else compact.take(PreviewLength - 1).trimEnd() + "…"
    }

    private data class DeletedText(
        val text: String,
        val beforeAnchor: String,
        val afterAnchor: String,
    )

    private companion object {
        const val CursorAfterText = 1
        const val AnchorLength = 16
        const val MaxDeletedLength = 512
        const val PreviewLength = 24
        val WhitespaceRun = Regex("\\s+")
    }
}
