package app.funput.funput.ime.speech.editor

import app.funput.funput.ime.speech.session.SpeechEditorAnchor

internal data class SpeechEditorStamp(val generation: Long, val invalidation: Long)
internal data class SpeechSelection(val start: Int, val end: Int)

/** Seed from EditorInfo. Revisions never roll back when a caret moves away and returns. */
internal class SpeechEditorTracker {
    private var generation = 0L
    private var revision = 0L
    private var invalidation = 0L
    private var selection = SpeechSelection(-1, -1)
    private var allowed = false
    var selectionPending = false
        private set

    // Mẫu A composing preview: our own writes move the caret to the preview end.
    // Those echoes are expected and must not cancel the session or void the anchor.
    private var composingAnchor: SpeechEditorAnchor? = null
    private var composingMaxLength = 0
    private var expectedSelection: SpeechSelection? = null

    fun startInput(eligible: Boolean, selectionStart: Int, selectionEnd: Int) {
        generation++
        invalidate()
        allowed = eligible
        selection = SpeechSelection(selectionStart, selectionEnd)
        selectionPending = false
    }

    fun selectionChanged(selectionStart: Int, selectionEnd: Int): Boolean {
        selectionPending = false
        val next = SpeechSelection(selectionStart, selectionEnd)
        if (next == expectedSelection) {
            selection = next
            if (composingAnchor == null) expectedSelection = null
            return false
        }
        // Lagging echoes of earlier preview lengths land inside the composing span.
        val composing = composingAnchor
        if (composing != null && next.start == next.end &&
            next.start in composing.caret..composing.caret + composingMaxLength
        ) {
            selection = next
            return false
        }
        if (selection == next) return false
        selection = next
        composingAnchor = null
        composingMaxLength = 0
        expectedSelection = null
        revision++
        return true
    }

    fun beginComposing(anchor: SpeechEditorAnchor, text: String) {
        if (composingAnchor != anchor) composingMaxLength = 0
        composingAnchor = anchor
        composingMaxLength = maxOf(composingMaxLength, text.length)
        val caret = anchor.caret + text.length
        expectedSelection = SpeechSelection(caret, caret)
    }

    fun endComposing(anchor: SpeechEditorAnchor) {
        composingAnchor = null
        composingMaxLength = 0
        expectedSelection = SpeechSelection(anchor.caret, anchor.caret)
    }

    fun invalidate(expectSelection: Boolean = false) {
        revision++
        invalidation++
        composingAnchor = null
        composingMaxLength = 0
        expectedSelection = null
        if (expectSelection) selectionPending = true
    }

    fun stamp() = SpeechEditorStamp(generation, invalidation)
    fun matches(stamp: SpeechEditorStamp) = stamp() == stamp

    fun anchor(): SpeechEditorAnchor? = if (allowed && selection.start >= 0 && selection.start == selection.end) {
        SpeechEditorAnchor(generation, revision, selection.start)
    } else null

    fun matches(anchor: SpeechEditorAnchor): Boolean {
        if (selectionPending || !allowed) return false
        if (anchor.generation != generation || anchor.revision != revision) return false
        return selection == SpeechSelection(anchor.caret, anchor.caret) ||
            (composingAnchor == anchor && selection.start == selection.end &&
                selection.start in anchor.caret..anchor.caret + composingMaxLength)
    }
}
