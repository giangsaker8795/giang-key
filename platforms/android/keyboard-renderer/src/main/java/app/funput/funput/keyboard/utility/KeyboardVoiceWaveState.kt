package app.funput.funput.keyboard.utility

/**
 * Mẫu B hologram living inside the toolbar row itself. [engaged] slides the small
 * idle microphone gradually to the centre while it grows into the segmented ring,
 * wave bars spreading both sides, ✕ left and ✓ right; clearing it shrinks and
 * slides it back into its idle slot and the toolbar icons return. [level] is the real
 * recognizer input level 0..1. [errorMessage] replaces the wave's centre with the
 * message while ✕/✓ stay in the row. [primaryEnabled] dims ✓ while preparing or
 * finalizing.
 */
data class KeyboardVoiceWaveState(
    val engaged: Boolean = false,
    val listening: Boolean = false,
    val level: Float = 0f,
    val errorMessage: String? = null,
    val primaryEnabled: Boolean = false,
)
