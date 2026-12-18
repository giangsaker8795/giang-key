package app.funput.funput.keyboard.ui.speech

import android.content.Context
import app.funput.funput.keyboard.KeyboardSurfaceView
import app.funput.funput.keyboard.ui.FunputKeyboardCallbacks
import app.funput.funput.keyboard.ui.FunputKeyboardView
import app.funput.funput.keyboard.ui.KeyboardPanel
import app.funput.funput.keyboard.ui.R
import app.funput.funput.keyboard.utility.KeyboardVoiceWaveState

/**
 * Voice presentation lives in the toolbar row itself (mẫu B hologram): engaging
 * slides the small idle mic to the centre while it grows into the segmented ring,
 * wave bars both sides, ✕ left and ✓ right (no overlay panel, no separate strip,
 * no dark bar); disengaging shrinks it back into its idle slot. ✕/✓ are the
 * clipboard/emoji slots while engaged; tapping the centred mic stops and retracts.
 */
internal class KeyboardSpeechPanelBinding(
    private val context: Context,
    private val surface: KeyboardSurfaceView,
    private val callbacks: FunputKeyboardCallbacks,
    private val showLetters: () -> Unit,
) {
    private var engaged = false
    var state = SpeechPanelState()
        set(value) { field = value; push() }

    fun setEngaged(value: Boolean) {
        engaged = value
        push()
    }

    fun clear() {
        state = SpeechPanelState()
    }

    /** Microphone tapped while engaged: stop (keep text) and retract; error backs out. */
    fun micToggle() {
        if (!engaged) return
        when (state.stage) {
            SpeechPanelStage.LISTENING, SpeechPanelStage.PREPARING ->
                callbacks.dispatchSpeechAction(SpeechPanelAction.STOP)
            SpeechPanelStage.ERROR -> action(SpeechPanelAction.CANCEL)
            SpeechPanelStage.FINALIZING -> Unit
        }
    }

    /** ✓ slot (emoji position while engaged): stop, retry or open setup per stage. */
    fun primary() {
        if (!engaged) return
        speechStripPrimaryAction(state)?.let(::action)
    }

    /** ✕ slot (clipboard position while engaged): discard and retract. */
    fun cancel() = action(SpeechPanelAction.CANCEL)

    private fun action(action: SpeechPanelAction) {
        if (!engaged) return
        if (action == SpeechPanelAction.CANCEL) showLetters()
        else callbacks.dispatchSpeechAction(action)
    }

    private fun push() {
        surface.voiceWave = KeyboardVoiceWaveState(
            engaged = engaged,
            listening = state.stage == SpeechPanelStage.LISTENING,
            level = state.audioLevel,
            errorMessage = if (state.stage == SpeechPanelStage.ERROR) {
                state.message ?: context.getString(R.string.speech_panel_error_hint)
            } else null,
            primaryEnabled = speechStripPrimaryAction(state) != null,
        )
    }
}

/** Hosts route Back here before their normal navigation; no recognition starts here. */
fun FunputKeyboardView.cancelSpeechPanel(): Boolean {
    if (activePanel != KeyboardPanel.SPEECH) return false
    showLettersPanel()
    return true
}
