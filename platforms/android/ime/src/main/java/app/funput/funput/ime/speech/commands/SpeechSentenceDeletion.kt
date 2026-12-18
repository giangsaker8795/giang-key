package app.funput.funput.ime.speech.commands

/**
 * How many UTF-16 units before the caret the spoken "xoá câu cuối" command removes.
 *
 * Only the last sentence goes: text up to and including the previous sentence
 * terminator (or paragraph break) stays, together with its punctuation. Trailing
 * spaces after the last sentence are removed with it, and so is the single space
 * that separated it from the previous sentence. Blank context deletes nothing.
 */
internal object SpeechSentenceDeletion {
    private const val Terminators = ".!?\u2026"

    fun spanBeforeCursor(context: String?): Int? {
        if (context.isNullOrBlank()) return null
        var end = context.length
        while (end > 0 && (context[end - 1] == ' ' || context[end - 1] == '\t')) end--
        if (end == 0) return null
        // Start of the last sentence: just after the previous terminator or newline,
        // skipping closing quotes/brackets and spaces that belong to that boundary.
        var start = 0
        var i = end - 2 // the final terminator, if any, belongs to the sentence being deleted
        while (i >= 0) {
            val c = context[i]
            if (c == '\n' || c in Terminators) {
                start = i + 1
                while (start < end && (context[start] == ' ' || context[start] == '\t' ||
                        context[start] in "\u201D\u2019)\]>")) start++
                break
            }
            i--
        }
        if (start >= end) return null
        // Also take the separating space before the sentence, but never a newline:
        // the paragraph break before it is the user's layout, not part of the sentence.
        var deleteFrom = start
        if (deleteFrom > 0 && context[deleteFrom - 1] == ' ') deleteFrom--
        return context.length - deleteFrom
    }
}
