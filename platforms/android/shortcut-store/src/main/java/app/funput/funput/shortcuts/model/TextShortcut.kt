package app.funput.funput.shortcuts.model

import java.util.UUID

/** A user-authored text replacement whose identity survives edits and reloads. */
data class TextShortcut(
    val id: UUID = UUID.randomUUID(),
    val trigger: String = "",
    val expansion: String = "",
    val pinned: Boolean = false,
) {
    /** Stored-data validity: an older file stays readable even if a trigger cannot fire. */
    val isValid: Boolean
        get() = trigger.isNotBlank() && expansion.isNotBlank()

    /** Why this trigger can never expand, or null when it can. */
    val triggerError: ShortcutTriggerError?
        get() = ShortcutTriggerRules.error(trigger)

    /** Whether the editor may save this entry as it stands. */
    val canSave: Boolean
        get() = expansion.isNotBlank() && triggerError == null
}
