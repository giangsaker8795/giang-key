package app.funput.funput.keyboard.surface.geometry

import android.view.View
import app.funput.funput.keyboard.utility.KeyboardMicrophoneState
import app.funput.funput.keyboard.layout.KeyboardSizingProfile
import app.funput.funput.keyboard.layout.ResolvedKeyboard
import app.funput.funput.keyboard.layout.geometry.resolveGeometry
import app.funput.funput.keyboard.layout.toolbar.ToolbarArrangement
import app.funput.funput.keyboard.model.KeyboardLayout

/** Owns resolved geometry and utility visibility without transcript or session knowledge. */
internal class KeyboardSurfaceGeometry(
    private val host: View,
    private val layout: () -> KeyboardLayout,
    private val profile: () -> KeyboardSizingProfile,
    private val utilitiesVisible: () -> Boolean,
    private val microphoneAllowed: () -> Boolean,
    private val changed: () -> Unit,
) {
    var keyboard: ResolvedKeyboard? = null
        private set
    var microphone = KeyboardMicrophoneState()
        set(value) {
            if (field == value) return
            field = value
            resolve()
            host.invalidate()
        }
    var clipboardKeyVisible = false
        set(value) {
            if (field == value) return
            field = value
            resolve()
        }
    /** Edit key always on the toolbar; hidden only for password/keypad fields. */
    var editKeyVisible = true
        set(value) {
            if (field == value) return
            field = value
            resolve()
        }
    /** Voice engaged: the clipboard slot becomes the wave's ✕, so geometry must place it
     *  even when clipboard history is off, otherwise ✕ is drawn with no touch target. */
    var voiceEngaged = false
        set(value) {
            if (field == value) return
            field = value
            resolve()
            host.invalidate()
        }
    var placementKeyVisible = true
        set(value) {
            if (field == value) return
            field = value
            resolve()
            host.invalidate()
        }
    var arrangement = ToolbarArrangement.Default
        set(value) {
            if (field == value) return
            field = value
            resolve()
            host.invalidate()
        }

    fun resolve() {
        keyboard = layout().resolveGeometry(
            width = host.width,
            height = host.height,
            density = host.resources.displayMetrics.density,
            profile = profile(),
            showClipboard = clipboardKeyVisible && utilitiesVisible(),
            showEdit = editKeyVisible && utilitiesVisible(),
            showPlacement = placementKeyVisible && utilitiesVisible(),
            microphone = microphone.copy(visible = microphone.visible && microphoneAllowed()),
            arrangement = arrangement,
            voiceEngaged = voiceEngaged,
        )
        changed()
    }
}
