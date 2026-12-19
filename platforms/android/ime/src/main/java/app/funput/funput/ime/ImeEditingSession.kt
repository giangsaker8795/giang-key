package app.funput.funput.ime

import android.util.Log
import android.view.KeyEvent
import android.view.inputmethod.InputConnection
import app.funput.funput.ime.clipboard.session.ImeClipboardSession
import app.funput.funput.ime.editing.AndroidCompositionSession
import app.funput.funput.ime.editing.EditorInfoPolicy
import app.funput.funput.ime.editing.ImeEditorRuntime
import app.funput.funput.ime.editing.ImeKeyActionHandler
import app.funput.funput.ime.editing.correction.TypoCorrectionParts
import app.funput.funput.ime.editing.correction.preview.CorrectionBarActions
import app.funput.funput.ime.editing.correction.preview.CorrectionPreviewer
import app.funput.funput.ime.editing.correction.report.TypoSessionReport
import app.funput.funput.ime.editing.layout.LetterPageReturn
import app.funput.funput.ime.editing.typing.forEditor
import app.funput.funput.ime.localtext.ImeLocalTextFields
import app.funput.funput.ime.nativebridge.NativeVietnameseEngine
import app.funput.funput.ime.settings.PersonalSuggestionSettings
import app.funput.funput.ime.shortcuts.undo.ShortcutUndo
import app.funput.funput.ime.suggestions.PersonalSuggestionService
import app.funput.funput.ime.suggestions.bar.SuggestionBarState
import app.funput.funput.ime.suggestions.dictionary.DictionaryEditKind
import app.funput.funput.keyboard.model.KeyAction
import app.funput.funput.keyboard.model.KeyboardInputMethod
import app.funput.funput.keyboard.model.SuggestionSelection
import app.funput.funput.keyboard.suggestion.SuggestionChipKind
import app.funput.funput.keyboard.ui.FunputKeyboardView
import app.funput.funput.keyboard.ui.edit.KeyboardEditAction

/**
 * Wires input collaborators together, leaving lifecycle and framework callbacks to the service.
 * Service dependencies arrive as lambdas.
 */
internal class ImeEditingSession(
    val nativeEngine: NativeVietnameseEngine,
    val typo: TypoCorrectionParts,
    private val composition: AndroidCompositionSession,
    private val bar: SuggestionBarState,
    private val connection: () -> InputConnection?,
    val editorRuntime: ImeEditorRuntime,
    val actionHandler: ImeKeyActionHandler,
    val suggestionService: PersonalSuggestionService,
    val suggestionSettings: PersonalSuggestionSettings,
    val clipboard: ImeClipboardSession,
    val letterReturn: LetterPageReturn,
) {
    val composer get() = composition.engine // through the seed-language wrapper
    private val localText = ImeLocalTextFields(nativeEngine) { actionHandler.language }
    private val previewer = CorrectionPreviewer(typo.corrections)
    private val shortcutUndo = ShortcutUndo(composition, connection)
    private val correctionBar = CorrectionBarActions(composition, connection) { dispatch(KeyAction.Space) }
    private val typoReport = TypoSessionReport(typo.corrections) { Log.i("FunputTypo", it) }

    /** One key, from the soft keyboard or a hardware one, and everything it updates. */
    fun dispatch(action: KeyAction) {
        actionHandler.onKeyAction(action.forEditor(editorRuntime.policy))
        suggestionService.consume(actionHandler.takeSuggestionUpdate())
        refreshBars()
    }

    /** A tap on the bar, routed by what the slot does. */
    fun select(selection: SuggestionSelection) {
        when (selection.kind) {
            SuggestionChipKind.CORRECTION_TYPED -> correctionBar.refuse(selection.text)
            SuggestionChipKind.CORRECTION_CANDIDATE -> correctionBar.accept(selection.text)
            SuggestionChipKind.CORRECTION_UNDO -> correctionBar.undo()
            SuggestionChipKind.SHORTCUT_UNDO -> shortcutUndo.undo()
            SuggestionChipKind.DELETED_UNDO -> actionHandler.undoDeletedText()
            SuggestionChipKind.SUGGESTION -> bar.personalSelection(selection)?.let { picked ->
                if (!editorRuntime.selectCompletion(picked, actionHandler::finish)) {
                    suggestionService.select(picked, actionHandler)
                }
            }
        }
        refreshBars()
    }

    /** Whether a long press on the slot may block or forget the word: only the store's own words. */
    fun canEdit(selection: SuggestionSelection): Boolean =
        selection.kind == SuggestionChipKind.SUGGESTION &&
            bar.personalSelection(selection)?.let(suggestionService::isEditable) == true

    fun edit(selection: SuggestionSelection, kind: DictionaryEditKind) {
        if (selection.kind != SuggestionChipKind.SUGGESTION) return
        bar.personalSelection(selection)?.let { suggestionService.edit(it, kind) }
    }

    private fun refreshBars() {
        bar.showCorrection(previewer.compute(composition.composingText))
        bar.showShortcut(shortcutUndo.chipText())
        bar.showDeleted(actionHandler.deletedTextUndoChip())
    }

    fun startActionHandler() {
        actionHandler.start(
            allowComposition = editorRuntime.policy.editorMode.supportsVietnameseComposition,
            allowSuggestions = editorRuntime.policy.allowsPersonalSuggestions,
            allowShortcuts = editorRuntime.policy.allowsShortcuts,
            renderMode = editorRuntime.policy.compositionRenderMode,
        )
    }

    fun startInputView(policy: EditorInfoPolicy) {
        actionHandler.typingSession.begin()
        clipboard.start(policy.editorMode)
    }

    /** Ends the current input without tearing down the engine. */
    fun finishInput() {
        actionHandler.clearDeletedTextUndo()
        actionHandler.typingSession.end()
        clipboard.stop()
        actionHandler.finish()
        editorRuntime.finish()
        suggestionService.finish()
        refreshBars()
    }

    fun finishInputView() {
        actionHandler.clearDeletedTextUndo()
        actionHandler.typingSession.end()
        clipboard.stop()
    }

    fun bindPanels(view: FunputKeyboardView) {
        clipboard.attach(view)
        localText.attach(view)
        view.callbacks.onEditActionRequested = ::performEditAction
    }

    /** Edit-panel operations on the real input field; never in password/keypad fields. */
    fun performEditAction(action: KeyboardEditAction) {
        val mode = editorRuntime.policy.editorMode
        if (mode.isPassword || mode.usesKeypad) return
        actionHandler.finish()
        val ic = connection() ?: return
        fun key(code: Int, shift: Boolean = false) {
            val meta = if (shift) KeyEvent.META_SHIFT_ON else 0
            ic.sendKeyEvent(KeyEvent(0, 0, KeyEvent.ACTION_DOWN, code, 0, meta))
            ic.sendKeyEvent(KeyEvent(0, 0, KeyEvent.ACTION_UP, code, 0, meta))
        }
        when (action) {
            KeyboardEditAction.LEFT -> key(KeyEvent.KEYCODE_DPAD_LEFT)
            KeyboardEditAction.RIGHT -> key(KeyEvent.KEYCODE_DPAD_RIGHT)
            KeyboardEditAction.UP -> key(KeyEvent.KEYCODE_DPAD_UP)
            KeyboardEditAction.DOWN -> key(KeyEvent.KEYCODE_DPAD_DOWN)
            KeyboardEditAction.EXTEND_LEFT -> key(KeyEvent.KEYCODE_DPAD_LEFT, shift = true)
            KeyboardEditAction.EXTEND_RIGHT -> key(KeyEvent.KEYCODE_DPAD_RIGHT, shift = true)
            KeyboardEditAction.EXTEND_UP -> key(KeyEvent.KEYCODE_DPAD_UP, shift = true)
            KeyboardEditAction.EXTEND_DOWN -> key(KeyEvent.KEYCODE_DPAD_DOWN, shift = true)
            KeyboardEditAction.SELECT_ALL -> ic.performContextMenuAction(android.R.id.selectAll)
            KeyboardEditAction.COPY -> ic.performContextMenuAction(android.R.id.copy)
            KeyboardEditAction.CUT -> ic.performContextMenuAction(android.R.id.cut)
            KeyboardEditAction.PASTE -> ic.performContextMenuAction(android.R.id.paste)
            KeyboardEditAction.DELETE -> key(KeyEvent.KEYCODE_DEL)
            KeyboardEditAction.ENTER -> key(KeyEvent.KEYCODE_ENTER)
            KeyboardEditAction.HOME -> key(KeyEvent.KEYCODE_MOVE_HOME)
            KeyboardEditAction.END -> key(KeyEvent.KEYCODE_MOVE_END)
        }
    }

    fun restartComposition(method: KeyboardInputMethod, view: FunputKeyboardView?) {
        actionHandler.finish()
        startActionHandler()
        suggestionService.start(editorRuntime.policy)
        view?.inputMethod = method
    }

    fun windowHidden() {
        actionHandler.clearDeletedTextUndo()
        actionHandler.typingSession.end()
        clipboard.stop()
        suggestionService.flush()
        typoReport.report()
    }

    fun close() {
        clipboard.close()
        suggestionService.close()
        typo.wordSource.close()
    }

    /** Only once the framework is done with input: closed engines refuse every call. */
    fun closeEngines() {
        nativeEngine.close()
        localText.close()
    }
}
