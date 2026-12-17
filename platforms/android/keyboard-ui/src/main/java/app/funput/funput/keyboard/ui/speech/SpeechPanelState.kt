package app.funput.funput.keyboard.ui.speech

import app.funput.funput.keyboard.model.KeyboardLanguage

/** Immutable presentation; this module has no dependency on speech/session implementations. */
data class SpeechPanelState(
    val stage: SpeechPanelStage = SpeechPanelStage.PREPARING,
    val language: KeyboardLanguage = KeyboardLanguage.VIETNAMESE,
    val preview: String = "",
    /** Real recognizer input level 0..1; the in-toolbar wave follows the voice. */
    val audioLevel: Float = 0f,
    val message: String? = null,
    val canRetry: Boolean = false,
    val canOpenSetup: Boolean = false,
)

enum class SpeechPanelStage { PREPARING, LISTENING, FINALIZING, ERROR }

enum class SpeechPanelAction { STOP, CANCEL, RETRY, OPEN_SETUP }

/** Primary strip action per stage; null while preparing/finalizing. */
internal fun speechStripPrimaryAction(state: SpeechPanelState): SpeechPanelAction? = when {
    state.stage == SpeechPanelStage.LISTENING -> SpeechPanelAction.STOP
    state.stage == SpeechPanelStage.ERROR && state.canOpenSetup -> SpeechPanelAction.OPEN_SETUP
    state.stage == SpeechPanelStage.ERROR && state.canRetry -> SpeechPanelAction.RETRY
    else -> null
}
