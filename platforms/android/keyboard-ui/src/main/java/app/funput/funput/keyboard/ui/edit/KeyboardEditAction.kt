package app.funput.funput.keyboard.ui.edit

/** One text-editing operation from the edit panel, executed on the real input field. */
enum class KeyboardEditAction {
    LEFT, RIGHT, UP, DOWN,
    EXTEND_LEFT, EXTEND_RIGHT, EXTEND_UP, EXTEND_DOWN,
    SELECT_ALL, COPY, CUT, PASTE, DELETE, ENTER, HOME, END,

    // Format tab (Giang 2026-12-19). Span actions only take effect in rich-text
    // apps; plain-text apps (Facebook/Zalo/Messenger) dim them in the panel and
    // the IME refuses them, so no Markdown asterisks ever leak into the text.
    BOLD, ITALIC, UNDERLINE, STRIKETHROUGH,
    SIZE_UP, SIZE_DOWN, CLEAR_FORMAT,
    ALIGN_LEFT, ALIGN_CENTER, ALIGN_RIGHT,
    COLOR_RED, COLOR_ORANGE, COLOR_GREEN, COLOR_BLUE,
    COLOR_PURPLE, COLOR_PINK, COLOR_BLACK,

    // Plain-text formatting that works in every app.
    BULLET_LIST, QUOTE, UPPERCASE,
    ;

    /** True for actions that need the target app to keep text spans. */
    val needsRichText: Boolean
        get() = this !in plainTextActions && ordinal >= BOLD.ordinal

    companion object {
        private val plainTextActions = setOf(BULLET_LIST, QUOTE, UPPERCASE)
    }
}
