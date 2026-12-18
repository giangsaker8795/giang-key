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
    enum class Action { DELETE_WORD, DELETE_CHARACTER, DELETE_SENTENCE }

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
    private val deleteSentencePhrases = setOf(
        "xoá câu", "xóa câu", "xoá câu cuối", "xóa câu cuối",
        "xoá câu vừa rồi", "xóa câu vừa rồi",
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
        "mũi tên phải" to "\u2192",
        "mũi tên trái" to "\u2190",
        "mũi tên lên" to "\u2191",
        "mũi tên xuống" to "\u2193",
        "xăng ti mét vuông" to "cm\u00B2",
        "xăng-ti-mét vuông" to "cm\u00B2",
        "mi li mét vuông" to "mm\u00B2",
        "ki lô mét vuông" to "km\u00B2",
        "mét vuông" to "m\u00B2",
        "mét khối" to "m\u00B3",
        "nhỏ hơn hoặc bằng" to "\u2264",
        "lớn hơn hoặc bằng" to "\u2265",
        "cộng trừ" to "\u00B1",
        "xấp xỉ" to "\u2248",
        "mở ngoặc vuông" to "[",
        "đóng ngoặc vuông" to "]",
        "ngoặc vuông mở" to "[",
        "ngoặc vuông đóng" to "]",
        "mở ngoặc kép" to "\u201C",
        "đóng ngoặc kép" to "\u201D",
        "ngoặc kép mở" to "\u201C",
        "ngoặc kép đóng" to "\u201D",
        "mở ngoặc nhọn" to "<",
        "đóng ngoặc nhọn" to ">",
        "ngoặc nhọn mở" to "<",
        "ngoặc nhọn đóng" to ">",
        "mở ngoặc" to "(",
        "đóng ngoặc" to ")",
        "ngoặc mở" to "(",
        "ngoặc đóng" to ")",
        "độ c" to "\u00B0C",
        "độ f" to "\u00B0F",
        "dấu sao" to "*",
        "dấu ngã" to "~",
        "dấu mũ" to "^",
        "sổ dọc" to "|",
        "gạch ngang dài" to "\u2014",
        "dấu phần trăm" to "%",
        "dấu cộng" to "+",
        "dấu bằng" to "=",
        "dấu nhân" to "\u00D7",
        "dấu chia" to "\u00F7",
        "dấu thăng" to "#",
        "gạch ngang" to "-",
        "gạch chéo" to "/",
        "gạch dưới" to "_",
        "a còng" to "@",
        "xuống đoạn" to "\n\n",
        "đoạn mới" to "\n\n",
        "xuống dòng" to "\n",
        "dòng mới" to "\n",
    )

    fun apply(raw: String): Result {
        val trimmed = raw.trim()
        val command = trimmed.lowercase().trimEnd('.', '!', '?', ',', ';', ':').trim()
        if (command in deleteWordPhrases) return Result.Command(Action.DELETE_WORD)
        if (command in deleteCharacterPhrases) return Result.Command(Action.DELETE_CHARACTER)
        if (command in deleteSentencePhrases) return Result.Command(Action.DELETE_SENTENCE)
        var text = trimmed
        for ((phrase, replacement) in inlinePhrases) {
            text = replacePhrase(text, phrase, replacement)
        }
        // A number followed by the word for degrees is an angle: "90 độ" is 90°,
        // while the ordinary noun in "mức độ" has no digit before it and stays.
        text = text.replace(Regex("(?iu)(\\d) +độ(?![\\p{L}\\p{N}])"), "$1\u00B0")
        // A space the recogniser put before punctuation or a newline is not wanted.
        text = text.replace(Regex(" +([.,!?;:%\\])>\u201D\u00B0])"), "$1")
            .replace(Regex("([(\\[<\u201C]) +"), "$1")
            // "30 độ c" is "30°C": the degree sign already joined the number above,
            // and the unit letter joins the sign.
            .replace(Regex("(\u00B0) +([CF])"), "$1$2")
            // Arrows and the long dash stand between spaces: "a mũi tên phải b".
            .replace(Regex("([^\\s])([\u2190-\u2193\u2014\u2264\u2265\u00B1\u2248])"), "$1 $2")
            .replace(Regex("([\u2190-\u2193\u2014\u2264\u2265\u00B1\u2248])([^\\s])"), "$1 $2")
            // "a gạch ngang b" / "a gạch chéo b" / email and hashtag parts join directly.
            .replace(Regex(" +([-/]) +"), "$1")
            .replace(Regex(" +([@_]) +"), "$1")
            .replace(Regex("(#) +"), "$1")
            .replace(Regex(" +\n"), "\n")
            .replace(Regex("\n +"), "\n")
            // Only spaces/tabs: a standalone "xuống dòng" is exactly "\n" and
            // a plain trim() would delete the newline the user just asked for.
            .trim(' ', '\t')
        return Result.Text(capitalizeSentences(text))
    }

    /** Dictation often lower-cases the word after spoken punctuation or a new paragraph. */
    private fun capitalizeSentences(text: String): String {
        val chars = text.toCharArray()
        var capitalizeNext = false
        for (i in chars.indices) {
            val c = chars[i]
            if (capitalizeNext && c.isLetter()) {
                chars[i] = c.uppercaseChar()
                capitalizeNext = false
            } else if (c == '.' || c == '!' || c == '?' || c == '\n') {
                capitalizeNext = true
            } else if (!c.isWhitespace() && c !in "\u201C([<\u2190\u2191\u2192\u2193\u2014") {
                capitalizeNext = false
            }
        }
        return String(chars)
    }

    private fun replacePhrase(text: String, phrase: String, replacement: String): String {
        val pattern = Regex(
            "(?iu)(?<![\\p{L}\\p{N}])" + Regex.escape(phrase) + "(?![\\p{L}\\p{N}])",
        )
        return pattern.replace(text) { replacement }
    }
}
