package app.funput.funput.keyboard.ui.speech

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpeechStripActionTest {
    @Test fun listeningOffersStop() {
        assertEquals(SpeechPanelAction.STOP,
            speechStripPrimaryAction(SpeechPanelState(SpeechPanelStage.LISTENING)))
    }
    @Test fun errorPrefersSetupOverRetry() {
        assertEquals(SpeechPanelAction.OPEN_SETUP, speechStripPrimaryAction(
            SpeechPanelState(SpeechPanelStage.ERROR, canRetry = true, canOpenSetup = true)))
        assertEquals(SpeechPanelAction.RETRY, speechStripPrimaryAction(
            SpeechPanelState(SpeechPanelStage.ERROR, canRetry = true)))
    }
    @Test fun preparingAndFinalizingHaveNoPrimary() {
        assertNull(speechStripPrimaryAction(SpeechPanelState(SpeechPanelStage.PREPARING)))
        assertNull(speechStripPrimaryAction(SpeechPanelState(SpeechPanelStage.FINALIZING)))
    }
}
