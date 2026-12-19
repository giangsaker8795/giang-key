package app.funput.funput.keyboard.model

/**
 * What the spacebar shows in its centre, chosen in Settings > Giao diện.
 *
 * The swipe chevrons either side stay whatever is picked: they are the affordance for
 * swiping to switch language, and no logo may cover them. [LANGUAGE] is the original
 * Funput behaviour (the current language's name); Giang Key defaults to the [G] mark.
 */
enum class SpacebarLogo {
    /** The single "G" mark. */
    G,

    /** The words "Giang Key". */
    GIANG_KEY,

    /** The current language's name, e.g. "Tiếng Việt" / "Tiếng Anh". */
    LANGUAGE,

    /** Nothing in the centre; only the swipe chevrons remain. */
    BLANK,

    /** Text entered by the user in Settings. */
    CUSTOM,
    ;

    /** The centred text for [language], or null when the spacebar centre stays empty. */
    fun labelFor(language: KeyboardLanguage, customText: String = ""): String? = when (this) {
        G -> "G"
        GIANG_KEY -> "Giang Key"
        LANGUAGE -> language.displayLabel
        BLANK -> null
        CUSTOM -> sanitizeCustomText(customText).ifBlank { null }
    }

    companion object {
        /** Fresh installs and unreadable stored values land here. */
        val Default = G

        /** Long enough for a name or short slogan without crowding the swipe chevrons. */
        const val MaxCustomTextLength = 24

        /** One centred line: control characters become spaces and excess text is dropped. */
        fun sanitizeCustomText(value: String): String {
            val normalized = value
                .map { char -> if (char.isWhitespace() || char.isISOControl()) ' ' else char }
                .joinToString("")
                .replace(Regex(" +"), " ")
                .trim()
            if (normalized.codePointCount(0, normalized.length) <= MaxCustomTextLength) {
                return normalized
            }
            return normalized
                .substring(0, normalized.offsetByCodePoints(0, MaxCustomTextLength))
                .trimEnd()
        }
    }
}
