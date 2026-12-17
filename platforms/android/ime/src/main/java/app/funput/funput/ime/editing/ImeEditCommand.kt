package app.funput.funput.ime.editing

/** Editor operation independent from Android's input-connection lifecycle. */
internal sealed interface ImeEditCommand {
    data class CommitText(val text: String) : ImeEditCommand {
        init {
            require(text.isNotEmpty()) { "Committed text must not be empty" }
        }
    }

    /** Live voice preview in the input field; replaced by the final commit. */
    data class SetComposingText(val text: String) : ImeEditCommand

    /** Remove the voice preview without committing it (cancel/error). */
    data object ClearComposingText : ImeEditCommand

    data object DeleteBackward : ImeEditCommand

    /** Backspace as a key press, for editors that keep no text for [DeleteBackward] to edit. */
    data object PressDeleteKey : ImeEditCommand
    data class DeleteSurrounding(val beforeLength: Int) : ImeEditCommand {
        init {
            require(beforeLength > 0) { "Deleted span must be positive" }
        }
    }
    data class PerformEditorAction(val actionId: Int) : ImeEditCommand
}
