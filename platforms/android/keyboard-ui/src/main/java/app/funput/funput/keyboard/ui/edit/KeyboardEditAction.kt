package app.funput.funput.keyboard.ui.edit

/** One text-editing operation from the edit panel, executed on the real input field. */
enum class KeyboardEditAction {
    LEFT, RIGHT, UP, DOWN,
    EXTEND_LEFT, EXTEND_RIGHT, EXTEND_UP, EXTEND_DOWN,
    SELECT_ALL, COPY, CUT, PASTE, DELETE, ENTER, HOME, END,
}
