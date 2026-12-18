package app.funput.funput.ime.editing

import android.view.inputmethod.InputConnection
import app.funput.funput.ime.editing.backspace.ImeBackspaceHandler
import app.funput.funput.ime.editing.gestures.ImeGestureEditor
import app.funput.funput.ime.editing.mode.ImeTypingMode
import app.funput.funput.ime.editing.typing.ImeTypingHandler
import app.funput.funput.ime.editing.typing.ImeTypingSession
import app.funput.funput.ime.shortcuts.ImeShortcutCoordinator
import app.funput.funput.ime.shortcuts.ImeShortcutSession
import app.funput.funput.keyboard.model.KeyAction
import app.funput.funput.keyboard.model.KeyboardLanguage
import app.funput.funput.shortcuts.model.ShortcutLibrary

/** Routes semantic keyboard actions through composition or direct editor commands. */
internal class ImeKeyActionHandler(
    private val composition: AndroidCompositionSession,
    private val editor: InputConnectionEditor,
    private val connection: () -> InputConnection?,
    private val enterCommand: () -> ImeEditCommand,
    private val shortcuts: ImeShortcutSession = ImeShortcutSession(composition.engine),
    private val rawKeyEditor: () -> Boolean = { false },
    private val allowsDoubleSpacePeriod: () -> Boolean = { true },
) {
    private val mode = ImeTypingMode()
    private val suggestions = ImeSuggestionSession(composition, connection)
    private val shortcutCoordinator = ImeShortcutCoordinator(composition, shortcuts, connection)
    private val gestures = ImeGestureEditor(
        composition, editor, connection, ::backspace,
    ) {
        shortcutCoordinator.finish()
        if (mode.suggestionsAllowed) suggestions.reset()
    }
    var smartGesturesEnabled: Boolean by gestures::enabled
    var doubleSpacePeriodEnabled: Boolean = true
    val typingSession = ImeTypingSession()
    private val typing = ImeTypingHandler(
        composition = composition,
        editor = editor,
        connection = connection,
        enterCommand = enterCommand,
        suggestions = suggestions,
        usesVietnameseComposition = { usesVietnameseComposition },
        usesEnglishShortcuts = { usesEnglishShortcuts },
        suggestionsAllowed = { mode.suggestionsAllowed },
        shortcuts = shortcuts,
        onTyping = typingSession::recordInput,
        inputTracked = { text -> shortcutCoordinator.track(text, usesVietnameseComposition) },
        finish = ::finish,
    )
    private val backspaceHandler = ImeBackspaceHandler(
        composition = composition,
        editor = editor,
        connection = connection,
        usesComposition = { usesVietnameseComposition },
        onCompositionChanged = suggestions::updateComposition,
        onCompositionCleared = { if (usesVietnameseComposition) suggestions.reset() },
        rawKeyEditor = rawKeyEditor,
    )

    val language: KeyboardLanguage get() = mode.language
    fun start(
        allowComposition: Boolean = true,
        allowSuggestions: Boolean = true,
        allowShortcuts: Boolean = true,
        renderMode: CompositionRenderMode = CompositionRenderMode.COMPOSING,
    ) {
        mode.configure(allowComposition, allowSuggestions, allowShortcuts)
        composition.reset()
        composition.setRenderMode(renderMode)
        composition.setEnabled(usesVietnameseComposition)
        shortcutCoordinator.finish()
        suggestions.reset()
        if (mode.suggestionsAllowed) suggestions.readContext()
        gestures.reset()
    }

    fun onKeyAction(action: KeyAction) {
        if (gestures.consume(action)) return
        when (action) {
            is KeyAction.Input -> typing.input(action.text, action.touch)
            KeyAction.Space -> if (!convertDoubleSpaceToPeriod()) typing.input(" ")
            KeyAction.Backspace -> backspace()
            KeyAction.Enter -> typing.enter()
            KeyAction.NewLine -> typing.newLine()
            is KeyAction.ToggleLanguage -> toggleLanguage(action.language)
            is KeyAction.Shift,
            is KeyAction.MoveCursor,
            KeyAction.DeleteWord,
            KeyAction.Symbols,
            KeyAction.MoreSymbols,
            KeyAction.Letters,
            KeyAction.SwitchInputMethod,
            -> Unit
        }
    }

    /**
     * A second space right after a finished word becomes ". " in place.
     * Voice text never passes through here, so Mẫu A dictation is untouched.
     */
    private fun convertDoubleSpaceToPeriod(): Boolean {
        if (!doubleSpacePeriodEnabled || !allowsDoubleSpacePeriod() || composition.isComposing) {
            return false
        }
        val current = connection() ?: return false
        if (!current.getSelectedText(0).isNullOrEmpty()) return false
        val before = current.getTextBeforeCursor(DoubleSpaceLookback, 0)
        if (!DoubleSpacePeriodRule.shouldConvert(before)) return false
        val converted = editor.execute(current, ImeEditCommand.DeleteSurrounding(1)) &&
            editor.execute(current, ImeEditCommand.CommitText(". "))
        if (converted) {
            shortcutCoordinator.finish()
            suggestions.reset()
        }
        return converted
    }

    fun onEmojiSelected(emoji: String) = typing.commitExternal(emoji)
    fun onClipboardSelected(text: String) = typing.commitExternal(text)
    fun commitVoiceText(text: String): Boolean = typing.commitVoice(text)
    fun previewVoiceText(text: String): Boolean = typing.previewVoice(text)
    fun clearVoicePreview(): Boolean = typing.clearVoicePreview()

    fun finish() {
        composition.finish(connection())
        shortcutCoordinator.finish()
        suggestions.reset()
        gestures.reset()
    }
    fun beginShortcutActivation() = shortcutCoordinator.beginActivation()

    fun receiveShortcuts(library: ShortcutLibrary) {
        val snapshot = if (mode.shortcutsAllowed) library else ShortcutLibrary(isEnabled = false)
        shortcutCoordinator.receive(snapshot)
        composition.setEnabled(usesVietnameseComposition)
    }

    /** Mirrors `onUpdateSelection`: the composing bounds are -1 when the editor has no region. */
    fun onSelectionChanged(newStart: Int, newEnd: Int, composingStart: Int, composingEnd: Int) {
        gestures.onSelectionChanged(newStart)
        val direct = !usesVietnameseComposition
        val disowned = !direct && composition.disownsSelection(connection(), newStart, newEnd, composingStart, composingEnd)
        if (direct) shortcutCoordinator.reconcile() else if (disowned) finish()
        if (mode.suggestionsAllowed) suggestions.reconcileSelection(direct, collapsed = newStart == newEnd)
    }
    fun takeSuggestionUpdate(): AuthoredSuggestionUpdate =
        if (mode.suggestionsAllowed) suggestions.takeUpdate() else AuthoredSuggestionUpdate.Empty

    fun acceptSuggestion(candidate: String, prefix: String): Boolean =
        mode.suggestionsAllowed && suggestions.accept(candidate, prefix, usesVietnameseComposition)

    private fun backspace() {
        // A range delete ends every word-level tracker, not just the composition.
        if (backspaceHandler.deleteSelection()) return finish()
        val direct = !usesVietnameseComposition
        backspaceHandler.perform()
        if (direct && mode.suggestionsAllowed) suggestions.backspaceDirect()
        shortcutCoordinator.backspace(usesEnglishShortcuts)
    }

    private fun toggleLanguage(value: KeyboardLanguage) {
        if (!mode.compositionAllowed) return
        finish()
        mode.selectLanguage(value)
        composition.setEnabled(usesVietnameseComposition)
        suggestions.reset()
    }

    private companion object {
        const val DoubleSpaceLookback = 128
    }

    private val usesVietnameseComposition: Boolean
        get() = mode.usesVietnameseComposition
    private val usesEnglishShortcuts: Boolean
        get() = mode.usesEnglishShortcuts(shortcutCoordinator.runsInEnglish)
}
