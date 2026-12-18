package app.funput.funput.ime.speech.commands

/**
 * Spoken Vietnamese commands applied to the final speech text before it is committed.
 *
 * Whole-utterance delete commands return an [Action] instead of text; punctuation and
 * newline phrases are replaced inline so "xin chào dấu chấm xuống dòng" commits as
 * "xin chào.\n". Matching is case-insensitive and tolerates a trailing full stop the
 * recogniser may add. Ordinary words that merely contain a phrase are untouched because
 * every phrase must stand alone between spaces or string edges.
 */
internal object SpeechVoiceCommands {
    enum class Action { DELETE_WORD, DELETE_CHARACTER }

    sealed interface Result {
        data class Text(val text: String) : Result
        data class Command(val action: Action) : Result
    }

    private val deleteWordPhrases = setOf(
        "xoá từ", "xóa từ", "xoá từ cuối", "xóa từ cuối", "xoá từ vừa rồi", "xóa từ vừa rồi",
    )
    private val deleteCharacterPhrases = setOf(
        "xoá ký tự", "xóa ký tự", "xoá chữ", "xóa chữ", "xoá một chữ", "xóa một chữ",
    )

    // Longest first so "dấu chấm than" wins over "dấu chấm", "chấm phẩy" over "dấu phẩy".
    private val inlinePhrases: List<Pair<String, String>> = listOf(
        "dấu chấm than" to "!",
        "dấu chấm hỏi" to "?",
        "dấu chấm phẩy" to ";",
        "chấm phẩy" to ";",
        "dấu ba chấm" to "...",
        "ba chấm" to "...",
        "dấu hai chấm" to ":",
        "hai chấm" to ":",
        "dấu chấm" to ".",
        "dấu phẩy" to ",",
        "dấu hỏi" to "?",
        "dấu than" to "!",
        "mở ngoặc" to "(",
        "đóng ngoặc" to ")",
        "gạch ngang" to "-",
        "gạch chéo" to "/",
        "xuống dòng" to "\n",
        "dòng mới" to "\n",
    )

    fun apply(raw: String): Result {
        val trimmed = raw.trim()
        val command = trimmed.lowercase().trimEnd('.', '!', '?', ',', ';', ':').trim()
        if (command in deleteWordPhrases) return Result.Command(Action.DELETE_WORD)
        if (command in deleteCharacterPhrases) return Result.Command(Action.DELETE_CHARACTER)
        var text = trimmed
        for ((phrase, replacement) in inlinePhrases) {
            text = replacePhrase(text, phrase, replacement)
        }
        // A space the recogniser put before punctuation or a newline is not wanted.
        text = text.replace(Regex(" +([.,!?;:%)])"), "$1")
            .replace(Regex("([(]) +"), "$1")
            // "a gạch ngang b" / "a gạch chéo b" join without spaces, like punctuation.
            .replace(Regex(" +([-/]) +"), "$1")
            .replace(Regex(" +\n"), "\n")
            .replace(Regex("\n +"), "\n")
        return Result.Text(text)
    }

    private fun replacePhrase(text: String, phrase: String, replacement: String): String {
        val pattern = Regex(
            "(?iu)(?<![\\p{L}\\p{N}])" + Regex.escape(phrase) + "(?![\\p{L}\\p{N}])",
        )
        return pattern.replace(text) { replacement }
    }
}
