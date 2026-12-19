package app.funput.funput.shortcuts.model

import app.funput.funput.shortcuts.persistence.ShortcutsStorageError
import java.util.UUID

/** Versioned standalone document shared by the app and input method. */
data class ShortcutLibrary(
    val entries: List<TextShortcut> = emptyList(),
    val isEnabled: Boolean = true,
    val smartCase: Boolean = true,
    val inEnglish: Boolean = true,
    /** Show the list A–Z by trigger instead of in the order entries were added. */
    val sortAlphabetically: Boolean = false,
    val schemaVersion: Int = CurrentSchemaVersion,
) {
    val pinnedEntries: List<TextShortcut> get() = entries.filter { it.pinned }.take(MaxPinned)

    fun canPin(entry: TextShortcut): Boolean =
        entry.pinned || entries.count { it.pinned && it.id != entry.id } < MaxPinned

    fun isDuplicate(entry: TextShortcut): Boolean =
        entries.any { it.id != entry.id && it.trigger == entry.trigger }

    /** The stored entry [entry] differs from only by letter case, if there is one. */
    fun caseVariant(entry: TextShortcut): TextShortcut? = entries.firstOrNull {
        it.id != entry.id && ShortcutTriggerRules.isCaseVariant(it.trigger, entry.trigger)
    }

    /** An unsaved copy of [entry] under the next free trigger, ready to edit and save. */
    fun duplicateDraft(entry: TextShortcut): TextShortcut = entry.copy(
        id = UUID.randomUUID(),
        trigger = ShortcutTriggerRules.duplicateTrigger(
            entry.trigger,
            entries.map { it.trigger }.toSet(),
        ),
    )

    fun validate() {
        if (schemaVersion != CurrentSchemaVersion) throw ShortcutsStorageError.UnsupportedVersion
        val ids = HashSet<UUID>()
        val triggers = HashSet<String>()
        if (entries.count { it.pinned } > MaxPinned) throw ShortcutsStorageError.InvalidData
        entries.forEach { entry ->
            if (!entry.isValid || !ids.add(entry.id)) throw ShortcutsStorageError.InvalidData
            if (!triggers.add(entry.trigger)) throw ShortcutsStorageError.DuplicateTrigger
        }
    }

    companion object {
        const val CurrentSchemaVersion = 1
        const val MaxPinned = 8
    }
}
