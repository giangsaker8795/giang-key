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
    ;

    /** The centred text for [language], or null when the spacebar centre stays empty. */
    fun labelFor(language: KeyboardLanguage): String? = when (this) {
        G -> "G"
        GIANG_KEY -> "Giang Key"
        LANGUAGE -> language.displayLabel
        BLANK -> null
    }

    companion object {
        /** Fresh installs and unreadable stored values land here. */
        val Default = G
    }
}
