package app.funput.funput.ime.editing

import android.view.inputmethod.InputConnection
import app.funput.funput.ime.editing.backspace.ImeBackspaceHandler
import app.funput.funput.ime.editing.gestures.ImeGestureEditor
import app.funput.funput.ime.editing.mode.ImeTypingMode
import app.funput.funput.ime.editing.typing.ImeTypingHandler
import app.funput.funput.ime.editing.typing.ImeTypingSession
import app.funput.funput.ime.editing.undo.DeletedTextUndo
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
    allowsDeletedTextUndo: () -> Boolean = { true },
) {
    private val deletedTextUndo = DeletedTextUndo(allowsDeletedTextUndo)
    private val mode = ImeTypingMode()
    private val suggestions = ImeSuggestionSession(composition, connection)
    private val shortcutCoordinator = ImeShortcutCoordinator(composition, shortcuts, connection)
    private val gestures = ImeGestureEditor(
        composition, editor, connection, ::backspace,
        onSuggestionsCleared = {
            shortcutCoordinator.finish()
            if (mode.suggestionsAllowed) suggestions.reset()
        },
        allowsDoubleSpacePeriod = allowsDoubleSpacePeriod,
        onWordDeleted = deletedTextUndo::capture,
    )
    var smartGesturesEnabled: Boolean by gestures::enabled
    var doubleSpacePeriodEnabled: Boolean by gestures::doubleSpacePeriodEnabled
    var deletedTextUndoEnabled: Boolean by deletedTextUndo::enabled
    /** Smart punctuation cleanup; the field guard is the double-space one, shared on purpose. */
    var punctuationCleanupEnabled = true
    /** Smart curly quotes, ellipsis and en dash; same shared field guard. */
    var smartQuotesEnabled = true

    /** The deleted text a toolbar chip would restore, or null when the beat is over. */
    fun deletedTextUndoChip(): String? = deletedTextUndo.chipText()

    fun undoDeletedText(): Boolean {
        val restored = deletedTextUndo.undo(connection())
        if (restored) finish()
        return restored
    }

    fun clearDeletedTextUndo() = deletedTextUndo.clear()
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
        onSelectionDeleted = deletedTextUndo::capture,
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
        deletedTextUndo.clear()
    }

    fun onKeyAction(action: KeyAction) {
        // Typing or moving on ends the undo beat. Page switches do not: the
        // chip lives in the toolbar and stays reachable from symbol pages.
        when (action) {
            is KeyAction.Input,
            KeyAction.Space,
            KeyAction.Enter,
            KeyAction.NewLine,
            is KeyAction.ToggleLanguage,
            is KeyAction.MoveCursor,
            -> deletedTextUndo.clear()
            else -> Unit
        }
        if (gestures.consume(action)) return
        when (action) {
            is KeyAction.Input -> {
                val smartQuotes = smartQuotesPlan(action.text)
                smartQuotes?.beforeTyping?.let(::applySmartQuotes)
                cleanPunctuation(action.text)
                typing.input(action.text, action.touch)
                smartQuotes?.afterTyping?.let(::applySmartQuotes)
            }
            KeyAction.Space -> {
                smartQuotesPlan(" ")?.beforeTyping?.let(::applySmartQuotes)
                typing.input(" ")
            }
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
     * Repairs the space around punctuation before [text] is typed: removes the stray space
     * in "xin chào ." or writes the missing one in "chào,bạn", which then travels the
     * ordinary typing path so suggestions and shortcuts see it like any typed space.
     *
     * Only a single safe character outside any composition is touched. While a Vietnamese
     * word is composing the caret text is the composition, not the sentence, so the letter
     * joins the word exactly as before. A selection, a letter or digit right after the
     * caret (mid-word editing), and fields the shared guard excludes — passwords, email,
     * web address, code and raw-key editors — are all left alone.
     */
    private fun cleanPunctuation(text: String) {
        if (!punctuationCleanupEnabled || !allowsDoubleSpacePeriod()) return
        if (composition.isComposing) return
        val typed = text.singleOrNull() ?: return
        if (!typed.isLetter() && typed !in setOf('.', ',', '!', '?', ';', ':', '%', ')', ']', '}')) return
        val current = connection() ?: return
        if (!current.getSelectedText(0).isNullOrEmpty()) return
        val before = current.getTextBeforeCursor(PunctuationLookback, 0)?.toString() ?: return
        val after = current.getTextAfterCursor(1, 0)?.toString().orEmpty()
        if (after.firstOrNull()?.isLetterOrDigit() == true) return
        when {
            PunctuationCleanupRule.shouldRemoveSpaceBefore(before, typed) ->
                editor.execute(current, ImeEditCommand.DeleteSurrounding(1))
            PunctuationCleanupRule.shouldInsertSpaceBefore(before, typed) -> typing.input(" ")
        }
    }

    /** A smart-quotes rewrite: [suffix] before the caret becomes [replacement]. */
    private data class SmartQuotesEdit(val suffix: String, val replacement: String)

    /** The rewrites around one keystroke; at most one side is ever set. */
    private data class SmartQuotesPlan(
        val beforeTyping: SmartQuotesEdit? = null,
        val afterTyping: SmartQuotesEdit? = null,
    )

    /**
     * Decides the smart-quotes rewrite for [text], if any. The typed character itself
     * always travels the ordinary typing path first — a quote or dot is a word boundary,
     * so a composing Vietnamese word commits exactly as before, shortcuts and typo
     * correction included — and only then is the committed suffix rewritten, once the
     * editor confirms it still sits before the caret. The composing word is never
     * touched. The two rewrites that must land before the keystroke are the en dash,
     * confirmed by the space being typed, and the apostrophe in "don't", restored by
     * the letter being typed; neither can fire while a word is composing.
     *
     * A selection, a letter or digit right after the caret (mid-word editing), and
     * fields the shared guard excludes — passwords, email, web address, code and
     * raw-key editors — are all left alone, as is any editor that withholds its text.
     */
    private fun smartQuotesPlan(text: String): SmartQuotesPlan? {
        if (!smartQuotesEnabled || !allowsDoubleSpacePeriod()) return null
        val typed = text.singleOrNull() ?: return null
        if (typed !in setOf('"', '\'', '.', ' ') && !typed.isLetter()) return null
        // A letter joins the composing word; only boundary characters may rewrite.
        if (typed.isLetter() && composition.isComposing) return null
        val current = connection() ?: return null
        if (!current.getSelectedText(0).isNullOrEmpty()) return null
        val before = current.getTextBeforeCursor(PunctuationLookback, 0)?.toString() ?: return null
        val after = current.getTextAfterCursor(1, 0)?.toString().orEmpty()
        if (after.firstOrNull()?.isLetterOrDigit() == true) return null
        return when {
            typed == '"' || typed == '\'' -> SmartQuotesRule.curlyQuote(before, typed)?.let { curly ->
                SmartQuotesPlan(afterTyping = SmartQuotesEdit(typed.toString(), curly.toString()))
            }
            typed == '.' && SmartQuotesRule.completesEllipsis(before) ->
                SmartQuotesPlan(afterTyping = SmartQuotesEdit("...", "…"))
            typed == ' ' && SmartQuotesRule.confirmsEnDash(before) ->
                SmartQuotesPlan(beforeTyping = SmartQuotesEdit("--", "–"))
            SmartQuotesRule.restoresApostrophe(before, typed) ->
                SmartQuotesPlan(beforeTyping = SmartQuotesEdit("’", "'"))
            else -> null
        }
    }

    /** Applies [edit] only while the editor still shows its suffix before the caret. */
    private fun applySmartQuotes(edit: SmartQuotesEdit) {
        val current = connection() ?: return
        val shown = current.getTextBeforeCursor(edit.suffix.length, 0)?.toString()
        if (shown == edit.suffix) composition.replaceCommitted(current, edit.suffix, edit.replacement)
    }

    fun onEmojiSelected(emoji: String) {
        deletedTextUndo.clear()
        typing.commitExternal(emoji)
    }

    fun onClipboardSelected(text: String) {
        deletedTextUndo.clear()
        typing.commitExternal(text)
    }

    fun commitVoiceText(text: String): Boolean {
        deletedTextUndo.clear()
        return typing.commitVoice(text)
    }

    fun previewVoiceText(text: String): Boolean {
        deletedTextUndo.clear()
        return typing.previewVoice(text)
    }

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
        // Ordinary Backspace is the user moving on from the last large deletion.
        deletedTextUndo.clear()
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

    private val usesVietnameseComposition: Boolean
        get() = mode.usesVietnameseComposition
    private val usesEnglishShortcuts: Boolean
        get() = mode.usesEnglishShortcuts(shortcutCoordinator.runsInEnglish)

    private companion object {
        const val PunctuationLookback = 256
    }
}
