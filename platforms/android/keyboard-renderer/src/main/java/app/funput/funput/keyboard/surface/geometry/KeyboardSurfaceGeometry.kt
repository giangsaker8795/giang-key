package app.funput.funput.keyboard.surface.geometry

import android.os.SystemClock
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
            if (value) collapseMenu()
            resolve()
            host.invalidate()
        }
    /** Sliding toolbar menu: tools emerge from the fixed menu key like the mic wave. */
    var menuExpanded = false
        private set
    private var menuReveal = 0f
    private var menuAnimationStart = 0L
    private var menuAnimationFrom = 0f
    private var menuAnimating = false

    fun toggleToolbarMenu() {
        menuExpanded = !menuExpanded
        menuAnimationFrom = menuReveal
        menuAnimationStart = SystemClock.uptimeMillis()
        if (!menuAnimating) {
            menuAnimating = true
            host.postOnAnimation(menuFrame)
        }
        host.invalidate()
    }

    fun cancelMenuAnimation() {
        menuAnimating = false
        host.removeCallbacks(menuFrame)
    }

    private fun collapseMenu() {
        menuExpanded = false
        menuReveal = 0f
        cancelMenuAnimation()
    }

    private val menuFrame = object : Runnable {
        override fun run() {
            if (!menuAnimating) return
            val target = if (menuExpanded) 1f else 0f
            val elapsed = (SystemClock.uptimeMillis() - menuAnimationStart).toFloat()
            val fraction = (elapsed / MenuAnimationMillis).coerceIn(0f, 1f)
            val eased = 1f - (1f - fraction) * (1f - fraction) * (1f - fraction)
            menuReveal = menuAnimationFrom + (target - menuAnimationFrom) * eased
            if (fraction >= 1f) {
                menuReveal = target
                menuAnimating = false
            }
            resolve()
            host.invalidate()
            if (menuAnimating) host.postOnAnimation(this)
        }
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

    private companion object {
        const val MenuAnimationMillis = 240f
    }

    fun resolve() {
        keyboard = layout().resolveGeometry(
            width = host.width,
            height = host.height,
            density = host.resources.displayMetrics.density,
            profile = profile(),
            // An open menu keeps its tools even while suggestions claim the band.
            showClipboard = clipboardKeyVisible && (utilitiesVisible() || menuExpanded),
            showEdit = editKeyVisible && (utilitiesVisible() || menuExpanded),
            showPlacement = placementKeyVisible && utilitiesVisible(),
            microphone = microphone.copy(visible = microphone.visible && microphoneAllowed()),
            arrangement = arrangement,
            voiceEngaged = voiceEngaged,
            menuReveal = menuReveal,
        )
        changed()
    }
}
