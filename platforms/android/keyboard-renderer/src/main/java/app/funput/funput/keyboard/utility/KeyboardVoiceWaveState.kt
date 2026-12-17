package app.funput.funput.keyboard.utility

/**
 * Voice wave living inside the toolbar row itself. [engaged] slides the wave out of
 * the microphone icon (pushing the other toolbar icons away); clearing it retracts
 * the wave back into the microphone and the icons return. [level] is the real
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
