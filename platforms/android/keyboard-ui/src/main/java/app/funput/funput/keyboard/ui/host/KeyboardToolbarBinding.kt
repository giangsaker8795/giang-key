package app.funput.funput.keyboard.ui.host

import app.funput.funput.keyboard.KeyboardSurfaceView
import app.funput.funput.keyboard.model.KeyboardEditorMode
import app.funput.funput.keyboard.ui.FunputKeyboardCallbacks

internal fun bindKeyboardToolbar(
    surface: KeyboardSurfaceView,
    callbacks: FunputKeyboardCallbacks,
    openEmoji: () -> Unit,
    openClipboard: () -> Unit,
    openEdit: () -> Unit = {},
    openPlacement: () -> Unit,
    speechEngaged: () -> Boolean = { false },
    onSpeechMicToggle: () -> Unit = {},
) {
    surface.callbacks.onEmojiRequested = openEmoji
    surface.callbacks.onClipboardPasteRequested = callbacks::dispatchClipboardPasteRequest
    surface.callbacks.onClipboardPanelRequested = openClipboard
    surface.callbacks.onEditPanelRequested = openEdit
    surface.callbacks.onPlacementEditorRequested = {
        callbacks.onPlacementEditorRequested?.invoke()
        openPlacement()
    }
    surface.callbacks.onSettingsRequested = callbacks::dispatchSettingsRequest
    surface.callbacks.onMicrophoneRequested = {
        if (speechEngaged()) {
            // Second tap on the microphone: stop and retract the wave into it.
            onSpeechMicToggle()
        } else if (surface.microphone.visible && surface.editorMode in listOf(
                KeyboardEditorMode.TEXT, KeyboardEditorMode.SEARCH, KeyboardEditorMode.URL)) {
            callbacks.dispatchSpeechRequest()
        }
    }
}
