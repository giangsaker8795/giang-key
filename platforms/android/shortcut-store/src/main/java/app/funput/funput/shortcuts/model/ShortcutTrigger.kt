package app.funput.funput.shortcuts.model

/** Why a gõ tắt trigger can never expand, mirroring `funput_core::shortcut::check_trigger`. */
enum class ShortcutTriggerError {
    EMPTY,
    WHITESPACE,
    NO_WORD,
    INNER_SYMBOL,
    LONG_PREFIX,
    LONG_SUFFIX,
    SILENT_SUFFIX,
}

/**
 * The trigger rules every Android surface shares with the Rust engine.
 *
 * The engine looks a trigger up word by word: symbols and digits may stand in front of the
 * word (`;ct`, `2k`) and one symbol may end it (`ct;`). Anything else would sit in the table
 * and never expand, so the editor refuses it before it is saved. `[` and `]` count as
 * letters, since Advanced Telex composes them into `ư` and `ơ`.
 */
object ShortcutTriggerRules {
    private const val MaxPrefix = 8

    /** The reason [trigger] can never fire, or null when it can. */
    fun error(trigger: String): ShortcutTriggerError? {
        if (trigger.isEmpty()) return ShortcutTriggerError.EMPTY
        if (trigger.any { it.isWhitespace() }) return ShortcutTriggerError.WHITESPACE
        val prefix = trigger.takeWhile { isSymbol(it) || it in '0'..'9' }.length
        val rest = trigger.substring(prefix)
        val word = rest.trimEnd { isSymbol(it) }
        val suffix = rest.substring(word.length)
        return when {
            word.isEmpty() -> ShortcutTriggerError.NO_WORD
            word.any { isSymbol(it) } -> ShortcutTriggerError.INNER_SYMBOL
            prefix > MaxPrefix -> ShortcutTriggerError.LONG_PREFIX
            suffix.length > 1 -> ShortcutTriggerError.LONG_SUFFIX
            suffix == "@" || suffix == "/" -> ShortcutTriggerError.SILENT_SUFFIX
            else -> null
        }
    }

    /**
     * Whether [a] and [b] are the same word in two clean cases (`tp`, `TP`). Both can fire,
     * each for its own spelling; mixed spellings (`iOS`) match exactly and are never variants.
     */
    fun isCaseVariant(a: String, b: String): Boolean =
        a != b && storedCase(a) != null && storedCase(b) != null && a.lowercase() == b.lowercase()

    /**
     * A fresh trigger for a copy of [trigger]: the next number after its stem (`vn` → `vn2`,
     * `vn2` → `vn3`, `ct;` → `ct2;`), skipping every trigger in [existing].
     */
    fun duplicateTrigger(trigger: String, existing: Set<String>): String {
        val rawSuffix = trigger.lastOrNull()?.takeIf { isSymbol(it) }?.toString().orEmpty()
        // A silent suffix would make every candidate invalid, so the copy drops it.
        val suffix = if (rawSuffix == "@" || rawSuffix == "/") "" else rawSuffix
        val stem = trigger.removeSuffix(rawSuffix)
        // An older stored trigger may itself be invalid; keep only the parts that can fire
        // so the copy always lands on a valid trigger instead of searching forever.
        val prefix = stem.takeWhile { isSymbol(it) || it in '0'..'9' }.take(MaxPrefix)
        val word = stem.drop(prefix.length)
            .filter { it.isLetterOrDigit() || it == '[' || it == ']' }
            .ifEmpty { "go" }
        val digits = word.takeLastWhile { it in '0'..'9' }
        val base = prefix + word.removeSuffix(digits).ifEmpty { "go" }
        var number = (digits.toIntOrNull() ?: 1) + 1
        while (true) {
            val candidate = "$base$number$suffix"
            if (candidate !in existing && error(candidate) == null) return candidate
            number += 1
        }
    }

    /** The clean case pattern of a stored trigger, or null for a mixed spelling. */
    private fun storedCase(trigger: String): Int? {
        val letters = trigger.filter { it.isLetter() }
        if (letters.isEmpty()) return null
        val first = letters.first()
        val rest = letters.drop(1)
        return when {
            first.isLowerCase() -> if (rest.all { it.isLowerCase() }) 0 else null
            rest.isNotEmpty() && rest.all { it.isUpperCase() } -> 2
            rest.all { it.isLowerCase() } -> 1
            else -> null
        }
    }

    /** An ASCII symbol that ends a word; `[` and `]` are letters under Advanced Telex. */
    private fun isSymbol(char: Char): Boolean =
        (char in '!'..'/' || char in ':'..'@' || char in '\\'..'`' || char in '{'..'~') &&
            char != ']'
}
