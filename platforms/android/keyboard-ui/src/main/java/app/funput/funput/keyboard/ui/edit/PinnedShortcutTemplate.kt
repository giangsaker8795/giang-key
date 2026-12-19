package app.funput.funput.keyboard.ui.edit

/** One pinned quick template shown in the edit panel; tapping inserts [expansion]. */
data class PinnedShortcutTemplate(
    val trigger: String,
    val expansion: String,
)
