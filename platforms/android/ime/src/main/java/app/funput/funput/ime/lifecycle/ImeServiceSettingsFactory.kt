package app.funput.funput.ime.lifecycle

import app.funput.funput.ime.ImeEditingSession
import app.funput.funput.ime.ImeSettingsController
import app.funput.funput.keyboard.ui.FunputKeyboardView

internal fun createServiceSettings(
    session: ImeEditingSession,
    view: () -> FunputKeyboardView?,
    invalidateSpeech: () -> Unit,
    updateView: () -> Unit,
): ImeSettingsController = ImeSettingsController(
    // Not `session.nativeEngine`: the tone style must pass through the same
    // seed-language wrapper as the VI/EN switch.
    engine = session.composer,
    onInputMethodChanged = { method ->
        invalidateSpeech()
        session.restartComposition(method, view())
    },
    onViewSettingsChanged = {
        invalidateSpeech()
        updateView()
    },
    onPersonalSuggestionsChanged = { preferences ->
        session.suggestionService.configure(preferences)
        session.typo.wordSource.applyResetToken(preferences.resetToken)
    },
    onAutoCapitalizeChanged = session.editorRuntime::setAutoCapitalizeEnabled,
    onDoubleSpacePeriodChanged = { session.actionHandler.doubleSpacePeriodEnabled = it },
    onDeletedTextUndoChanged = { session.actionHandler.deletedTextUndoEnabled = it },
    onPunctuationCleanupChanged = { session.actionHandler.punctuationCleanupEnabled = it },
    onSmartQuotesChanged = { session.actionHandler.smartQuotesEnabled = it },
    onListContinuationChanged = { session.actionHandler.listContinuationEnabled = it },
    onSmartPairsChanged = { session.actionHandler.smartPairsEnabled = it },
    onSmartNumbersChanged = { session.actionHandler.smartNumbersEnabled = it },
)
