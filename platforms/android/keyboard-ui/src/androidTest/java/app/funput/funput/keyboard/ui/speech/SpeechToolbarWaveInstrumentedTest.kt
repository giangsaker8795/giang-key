package app.funput.funput.keyboard.ui.speech

import android.view.View
import app.funput.funput.keyboard.KeyboardSurfaceView
import app.funput.funput.keyboard.model.KeyboardEditorMode
import app.funput.funput.keyboard.suggestion.asSuggestionChips
import app.funput.funput.keyboard.ui.FunputKeyboardView
import app.funput.funput.keyboard.ui.KeyboardPanel
import app.funput.funput.keyboard.ui.support.childOfType
import app.funput.funput.keyboard.utility.KeyboardMicrophoneState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Mẫu B hologram voice: the hologram lives in the toolbar row itself. There is no
 * overlay panel and no separate strip — engaging slides the small idle mic to the
 * centre while it grows into the segmented ring, wave bars both sides, the
 * keyboard stays visible at the same height, ✕ left is the clipboard slot, ✓
 * right is the emoji slot, and tapping the centred mic again stops and retracts.
 *
 * Replaces the old SpeechPanel* instrumented tests, which asserted the deleted
 * overlay panel (SpeechPanelView, "Dừng"/"Huỷ" text buttons, speech orb).
 */
class SpeechToolbarWaveInstrumentedTest {

    @Test fun engagingKeepsKeyboardVisibleSameHeightAndStartsNothing() {
        SpeechWaveFixture().use { fixture ->
            val actions = mutableListOf<SpeechPanelAction>()
            fixture.update { keyboard ->
                keyboard.callbacks.onSpeechAction = actions::add
                val height = keyboard.measuredHeight
                val children = keyboard.childCount
                keyboard.speechPanelState = SpeechPanelState(
                    SpeechPanelStage.LISTENING, preview = "xin chào", audioLevel = 0.7f,
                )
                keyboard.showSpeechPanel()
                keyboard.showSpeechPanel()
                assertEquals(KeyboardPanel.SPEECH, keyboard.activePanel)
                assertEquals(height, keyboard.measuredHeight)
                assertEquals(children, keyboard.childCount)
                val surface = keyboard.surface()
                assertEquals(View.VISIBLE, surface.visibility)
                assertTrue(surface.voiceWave.engaged)
                assertTrue(surface.voiceWave.listening)
                assertEquals(0.7f, surface.voiceWave.level, 0.001f)
                assertTrue(surface.voiceWave.primaryEnabled)
                assertNull(surface.voiceWave.errorMessage)
            }
            assertTrue(actions.isEmpty())
        }
    }

    @Test fun cancelSlotDiscardsRetractsAndClearsPreview() {
        SpeechWaveFixture().use { fixture ->
            val actions = mutableListOf<SpeechPanelAction>()
            fixture.update { keyboard ->
                keyboard.callbacks.onSpeechAction = actions::add
                keyboard.speechPanelState = SpeechPanelState(
                    SpeechPanelStage.LISTENING, preview = "xin chào",
                )
                keyboard.showSpeechPanel()
                // ✕ occupies the clipboard toolbar slot while voice is engaged.
                keyboard.surface().callbacks.onClipboardPanelRequested?.invoke()
                assertEquals(KeyboardPanel.LETTERS, keyboard.activePanel)
                assertFalse(keyboard.surface().voiceWave.engaged)
                assertEquals("", keyboard.speechPanelState.preview)
                assertEquals(View.VISIBLE, keyboard.surface().visibility)
            }
            assertEquals(listOf(SpeechPanelAction.CANCEL), actions)
        }
    }

    @Test fun primarySlotAndMicToggleStopWhileListening() {
        SpeechWaveFixture().use { fixture ->
            val actions = mutableListOf<SpeechPanelAction>()
            fixture.update { keyboard ->
                keyboard.callbacks.onSpeechAction = actions::add
                keyboard.speechPanelState = SpeechPanelState(SpeechPanelStage.LISTENING)
                keyboard.showSpeechPanel()
                // ✓ occupies the emoji toolbar slot while voice is engaged.
                keyboard.surface().callbacks.onEmojiRequested?.invoke()
                assertEquals(KeyboardPanel.SPEECH, keyboard.activePanel)
                // Tapping the microphone again also stops (host retracts on final).
                keyboard.surface().callbacks.onMicrophoneRequested?.invoke()
                assertEquals(KeyboardPanel.SPEECH, keyboard.activePanel)
            }
            assertEquals(
                listOf(SpeechPanelAction.STOP, SpeechPanelAction.STOP),
                actions,
            )
        }
    }

    @Test fun preparingAndFinalizingDisablePrimary() {
        SpeechWaveFixture().use { fixture ->
            val actions = mutableListOf<SpeechPanelAction>()
            fixture.update { keyboard ->
                keyboard.callbacks.onSpeechAction = actions::add
                keyboard.showSpeechPanel()
                assertFalse(keyboard.surface().voiceWave.primaryEnabled)
                keyboard.surface().callbacks.onEmojiRequested?.invoke()
                keyboard.speechPanelState =
                    keyboard.speechPanelState.copy(stage = SpeechPanelStage.FINALIZING)
                assertFalse(keyboard.surface().voiceWave.primaryEnabled)
                assertFalse(keyboard.surface().voiceWave.listening)
                keyboard.surface().callbacks.onEmojiRequested?.invoke()
                keyboard.surface().callbacks.onMicrophoneRequested?.invoke()
            }
            assertTrue(actions.isEmpty())
        }
    }

    @Test fun errorShowsMessageInRowAndPrimaryPrefersSetupThenRetry() {
        SpeechWaveFixture().use { fixture ->
            val actions = mutableListOf<SpeechPanelAction>()
            fixture.update { keyboard ->
                keyboard.callbacks.onSpeechAction = actions::add
                keyboard.speechPanelState = SpeechPanelState(
                    SpeechPanelStage.ERROR,
                    message = "Thiếu model", canOpenSetup = true, canRetry = true,
                )
                keyboard.showSpeechPanel()
                assertEquals("Thiếu model", keyboard.surface().voiceWave.errorMessage)
                assertTrue(keyboard.surface().voiceWave.primaryEnabled)
                keyboard.surface().callbacks.onEmojiRequested?.invoke()
                keyboard.speechPanelState =
                    keyboard.speechPanelState.copy(canOpenSetup = false)
                keyboard.surface().callbacks.onEmojiRequested?.invoke()
                // Microphone in the error state backs out instead of stopping.
                keyboard.surface().callbacks.onMicrophoneRequested?.invoke()
                assertEquals(KeyboardPanel.LETTERS, keyboard.activePanel)
                assertFalse(keyboard.surface().voiceWave.engaged)
            }
            assertEquals(
                listOf(
                    SpeechPanelAction.OPEN_SETUP,
                    SpeechPanelAction.RETRY,
                    SpeechPanelAction.CANCEL,
                ),
                actions,
            )
        }
    }

    @Test fun backAndPanelNavigationCancelOnce() {
        SpeechWaveFixture().use { fixture ->
            val actions = mutableListOf<SpeechPanelAction>()
            fixture.update { keyboard ->
                keyboard.callbacks.onSpeechAction = actions::add
                keyboard.showSpeechPanel()
                assertTrue(keyboard.cancelSpeechPanel())
                assertFalse(keyboard.cancelSpeechPanel())
                keyboard.showSpeechPanel()
                keyboard.showSymbolsPanel()
                keyboard.showSpeechPanel()
                keyboard.showLettersPanel()
                assertEquals(View.VISIBLE, keyboard.surface().visibility)
                assertFalse(keyboard.surface().voiceWave.engaged)
            }
            assertEquals(
                listOf(
                    SpeechPanelAction.CANCEL,
                    SpeechPanelAction.CANCEL,
                    SpeechPanelAction.CANCEL,
                ),
                actions,
            )
        }
    }

    @Test fun micRequestsAreHostActionsAndSecureEditorsRemainBlocked() {
        SpeechWaveFixture().use { fixture ->
            fixture.update { keyboard ->
                var requests = 0
                keyboard.callbacks.onSpeechRequested = { requests++ }
                val surface = keyboard.surface()
                surface.callbacks.onMicrophoneRequested?.invoke()
                assertEquals(0, requests)
                keyboard.microphone = KeyboardMicrophoneState(visible = true)
                keyboard.suggestionBarEnabled = false
                keyboard.suggestions = listOf("xin", "chào").asSuggestionChips()
                surface.callbacks.onMicrophoneRequested?.invoke()
                assertEquals(1, requests)
                assertEquals(KeyboardPanel.LETTERS, keyboard.activePanel)
                listOf(
                    KeyboardEditorMode.PASSWORD, KeyboardEditorMode.PIN,
                    KeyboardEditorMode.EMAIL, KeyboardEditorMode.NUMBER,
                    KeyboardEditorMode.PHONE,
                ).forEach { mode ->
                    keyboard.editorMode = mode
                    surface.callbacks.onMicrophoneRequested?.invoke()
                }
                assertEquals(1, requests)
            }
        }
    }

    private fun FunputKeyboardView.surface() = childOfType<KeyboardSurfaceView>()
}
