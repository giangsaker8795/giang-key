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
import app.funput.funput.ime.shortcuts.ShortcutTextCommitter
import app.funput.funput.keyboard.ui.edit.PinnedShortcutTemplate
import app.funput.funput.shortcuts.model.DynamicShortcutText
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
    /** Bullet, numbered, checkbox and quote lists continue on Enter; same guard. */
    var listContinuationEnabled = true
    /** Auto-closed brackets, skip-over, empty-pair delete and selection wrap. */
    var smartPairsEnabled = true
    /** Vietnamese money shorthand, thousand separators and double-capital repair. */
    var smartNumbersEnabled = true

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
                if (wrapSelection(action.text)) return
                val pairAfter = smartPairsPlan(action.text)
                // Cleanup runs before the smart-quotes decision so a space it removes
                // ("“chào " + \") cannot make a closing quote look like an opening one.
                // It returns true only when the keystroke collapses into the mark
                // before the caret and nothing more should be typed.
                if (!cleanPunctuation(action.text)) {
                    val smartQuotes = smartQuotesPlan(action.text)
                    smartQuotes?.beforeTyping?.let(::applySmartQuotes)
                    typing.input(action.text, action.touch)
                    smartQuotes?.afterTyping?.let(::applySmartQuotes)
                    pairAfter?.let { applySmartPair(it, action.text) }
                }
            }
            KeyAction.Space -> {
                smartQuotesPlan(" ")?.beforeTyping?.let(::applySmartQuotes)
                smartNumberEdit()?.let(::applySmartQuotes)
                typing.input(" ")
            }
            KeyAction.Backspace -> backspace()
            KeyAction.Enter -> if (!smartListEnter(newLine = false)) typing.enter()
            KeyAction.NewLine -> if (!smartListEnter(newLine = true)) typing.newLine()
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
    /** Returns true when [text] collapses into the mark before the caret and is swallowed. */
    private fun cleanPunctuation(text: String): Boolean {
        if (!punctuationCleanupEnabled || !allowsDoubleSpacePeriod()) return false
        if (composition.isComposing) return false
        val typed = text.singleOrNull() ?: return false
        if (!typed.isLetter() && typed !in CleanupMarks) return false
        val current = connection() ?: return false
        if (!current.getSelectedText(0).isNullOrEmpty()) return false
        val before = current.getTextBeforeCursor(PunctuationLookback, 0)?.toString() ?: return false
        val after = current.getTextAfterCursor(1, 0)?.toString().orEmpty()
        if (after.firstOrNull()?.isLetterOrDigit() == true) return false
        when {
            PunctuationCleanupRule.shouldCollapseDuplicate(before, typed) -> return true
            PunctuationCleanupRule.shouldRemoveSpaceBefore(before, typed) ||
                PunctuationCleanupRule.shouldRemoveSpaceAfterOpening(before, typed) ->
                editor.execute(current, ImeEditCommand.DeleteSurrounding(1))
            PunctuationCleanupRule.shouldInsertSpaceBefore(before, typed) -> typing.input(" ")
        }
        return false
    }

    /**
     * Enter inside a list opens the next item, and Enter on an empty item removes its
     * marker instead of a newline. Only an Enter that would insert a newline counts:
     * where Enter sends, searches or confirms, the field's action always wins, while
     * the dedicated NewLine key continues the list even there. A selection, text after
     * the caret on the same line (no mid-line split) and fields the shared guard
     * excludes — passwords, email, web address, code and raw-key editors — are left
     * alone. A composing word commits through the ordinary Enter path first, so typo
     * correction and shortcut expansion still see its boundary; the marker is written
     * only once the editor confirms the newline really landed.
     */
    private fun smartListEnter(newLine: Boolean): Boolean {
        if (!listContinuationEnabled || !allowsDoubleSpacePeriod()) return false
        if (!newLine && enterCommand() != ImeEditCommand.CommitText("\n")) return false
        val current = connection() ?: return false
        if (!current.getSelectedText(0).isNullOrEmpty()) return false
        val after = current.getTextAfterCursor(1, 0)?.toString().orEmpty()
        if (after.isNotEmpty() && after != "\n") return false
        val shown = current.getTextBeforeCursor(ListLookback, 0)?.toString() ?: return false
        // Some hosts keep the composing word out of the document text; the line the
        // user sees still ends with it, so an item holding only that word is not empty.
        val before = if (composition.isComposing && !shown.endsWith(composition.composingText)) {
            shown + composition.composingText
        } else {
            shown
        }
        val plan = SmartListRule.plan(before, truncated = shown.length >= ListLookback)
            ?: return false
        when (plan) {
            is SmartListRule.Plan.RemoveMarker -> {
                // An empty item holds no composing word; if one is somehow live the
                // ordinary Enter commits it rather than deleting under it.
                if (composition.isComposing) return false
                editor.execute(current, ImeEditCommand.DeleteSurrounding(plan.deleteBefore))
                finish()
            }
            is SmartListRule.Plan.Continue -> {
                if (newLine) typing.newLine() else typing.enter()
                val now = connection()
                if (now != null && now.getTextBeforeCursor(1, 0)?.toString() == "\n") {
                    now.commitText(plan.nextMarker, CursorAfterText)
                }
                finish()
            }
        }
        return true
    }

    /** The pair repair owed after [text] is typed: write [closing], or step over it. */
    private data class SmartPairAfter(val closing: Char, val skipOver: Boolean)

    /**
     * Decides the smart-pair repair for a bracket keystroke. The bracket itself always
     * travels the ordinary typing path first — it is a word boundary, so a composing
     * Vietnamese word commits exactly as before — and only then is the partner written
     * with the caret left before it, or the duplicate closing bracket after the caret
     * removed. A selection (the wrap path owns it), a letter or digit right after the
     * caret for an opening bracket, and fields the shared guard excludes are left alone.
     */
    private fun smartPairsPlan(text: String): SmartPairAfter? {
        if (!smartPairsEnabled || !allowsDoubleSpacePeriod()) return null
        val typed = text.singleOrNull() ?: return null
        if (typed !in "()[]{}") return null
        val current = connection() ?: return null
        if (!current.getSelectedText(0).isNullOrEmpty()) return null
        val after = current.getTextAfterCursor(1, 0)?.toString().orEmpty()
        SmartPairsRule.autoClose(typed, after)?.let { return SmartPairAfter(it, skipOver = false) }
        if (SmartPairsRule.skipsOver(typed, after)) return SmartPairAfter(typed, skipOver = true)
        return null
    }

    /** Applies [pair] only while the editor still shows the typed bracket before the caret. */
    private fun applySmartPair(pair: SmartPairAfter, typedText: String) {
        val current = connection() ?: return
        if (!current.getSelectedText(0).isNullOrEmpty()) return
        if (current.getTextBeforeCursor(typedText.length, 0)?.toString() != typedText) return
        if (pair.skipOver) {
            // The keystroke wrote its own closing bracket; the one that was already
            // after the caret is the duplicate, so stepping over removes that one.
            if (current.getTextAfterCursor(1, 0)?.toString() == pair.closing.toString()) {
                current.deleteSurroundingText(0, 1)
            }
        } else {
            // newCursorPosition 0 leaves the caret at the start of the committed
            // closing bracket: between the pair, ready for the words inside it.
            current.commitText(pair.closing.toString(), CursorBeforeText)
        }
    }

    /**
     * Typing a bracket or a straight quote over a selection wraps it — curly quotes
     * for quotes — instead of replacing it. A composing word, an oversized selection
     * and fields the shared guard excludes keep the ordinary replace behaviour.
     */
    private fun wrapSelection(text: String): Boolean {
        if (!smartPairsEnabled || !allowsDoubleSpacePeriod()) return false
        if (composition.isComposing) return false
        val typed = text.singleOrNull() ?: return false
        val (opening, closing) = SmartPairsRule.wrap(typed) ?: return false
        val current = connection() ?: return false
        val selected = current.getSelectedText(0)?.toString().orEmpty()
        if (selected.isEmpty() || selected.length > MaxWrapLength) return false
        current.commitText("$opening$selected$closing", CursorAfterText)
        finish()
        return true
    }

    /** Backspace between an empty pair removes both halves in one edit. */
    private fun deleteEmptyPair(): Boolean {
        if (!smartPairsEnabled || !allowsDoubleSpacePeriod()) return false
        if (composition.isComposing) return false
        val current = connection() ?: return false
        val before = current.getTextBeforeCursor(1, 0)?.toString().orEmpty()
        val after = current.getTextAfterCursor(1, 0)?.toString().orEmpty()
        if (!SmartPairsRule.deletesEmptyPair(before, after)) return false
        current.beginBatchEdit()
        try {
            current.deleteSurroundingText(1, 1)
        } finally {
            current.endBatchEdit()
        }
        return true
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
            typed == ' ' -> (SmartQuotesRule.confirmsArrow(before)
                ?: SmartQuotesRule.confirmsFraction(before)
                ?: SmartQuotesRule.confirmsSmartSymbol(before))?.let { (suffix, replacement) ->
                SmartQuotesPlan(beforeTyping = SmartQuotesEdit(suffix, replacement))
            }
            SmartQuotesRule.restoresApostrophe(before, typed) ->
                SmartQuotesPlan(beforeTyping = SmartQuotesEdit("’", "'"))
            else -> null
        }
    }

    /**
     * The Vietnamese money/number or double-capital rewrite the Space being typed
     * confirms. Same guards as smart quotes: no selection, no mid-word caret, and
     * fields the shared guard excludes are never rewritten.
     */
    private fun smartNumberEdit(): SmartQuotesEdit? {
        if (!smartNumbersEnabled || !allowsDoubleSpacePeriod()) return null
        val current = connection() ?: return null
        if (!current.getSelectedText(0).isNullOrEmpty()) return null
        val after = current.getTextAfterCursor(1, 0)?.toString().orEmpty()
        if (after.firstOrNull()?.isLetterOrDigit() == true) return null
        val before = current.getTextBeforeCursor(PunctuationLookback, 0)?.toString() ?: return null
        return SmartNumberRule.confirms(before)?.let { (suffix, replacement) ->
            SmartQuotesEdit(suffix, replacement)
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

    private var shortcutLibrary = ShortcutLibrary(isEnabled = false)
    var onShortcutsReceived: (() -> Unit)? = null

    val pinnedShortcutTemplates: List<PinnedShortcutTemplate>
        get() = if (!mode.shortcutsAllowed || !shortcutLibrary.isEnabled) {
            emptyList()
        } else {
            shortcutLibrary.pinnedEntries.map {
                PinnedShortcutTemplate(it.trigger, it.expansion)
            }
        }

    fun receiveShortcuts(library: ShortcutLibrary) {
        shortcutLibrary = library
        val snapshot = if (mode.shortcutsAllowed) library else ShortcutLibrary(isEnabled = false)
        shortcutCoordinator.receive(snapshot)
        composition.setEnabled(usesVietnameseComposition)
        onShortcutsReceived?.invoke()
    }

    /** Inserts a pinned quick template; refused where shortcuts are refused. */
    fun insertPinnedShortcut(template: PinnedShortcutTemplate): Boolean {
        if (!mode.shortcutsAllowed || !shortcutLibrary.isEnabled) return false
        if (shortcutLibrary.pinnedEntries.none {
                it.trigger == template.trigger && it.expansion == template.expansion
            }
        ) return false
        finish()
        val current = connection() ?: return false
        return ShortcutTextCommitter.commit(
            current,
            DynamicShortcutText.expandWithCursor(template.expansion),
        )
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
        if (deleteEmptyPair()) return finish()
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
        const val ListLookback = 2048
        const val MaxWrapLength = 1000
        const val CursorAfterText = 1
        const val CursorBeforeText = 0
        val CleanupMarks =
            setOf('.', ',', '!', '?', ';', ':', '%', ')', ']', '}', '”', '’', '°', '"', '\'')
    }
}
