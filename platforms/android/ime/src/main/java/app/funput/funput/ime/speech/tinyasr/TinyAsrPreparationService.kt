package app.funput.funput.ime.speech.tinyasr

import android.content.Context
import app.funput.funput.ime.speech.model.SpeechLocale
import app.funput.funput.ime.speech.preparation.OnDeviceSpeechPreparationService
import app.funput.funput.ime.speech.preparation.SpeechAvailability
import app.funput.funput.ime.speech.preparation.SpeechCapability
import app.funput.funput.ime.speech.preparation.SpeechDownloadEvent
import app.funput.funput.ime.speech.preparation.SpeechPreparationOperation
import app.funput.funput.ime.speech.preparation.SpeechPreparationService

/**
 * Vietnamese needs no preparation: the TinyASR model is bundled in the APK.
 * English keeps the platform preparation flow.
 */
internal class TinyAsrPreparationService(
    context: Context,
    private val delegate: SpeechPreparationService = OnDeviceSpeechPreparationService(context),
) : SpeechPreparationService {
    override fun invalidate(locale: SpeechLocale?) = delegate.invalidate(locale)

    override fun availability(): SpeechAvailability = SpeechAvailability.AVAILABLE

    override fun check(
        locale: SpeechLocale,
        listener: (SpeechCapability) -> Unit,
    ): SpeechPreparationOperation =
        if (locale == SpeechLocale.VI) ReadyOperation { listener(SpeechCapability.READY) }
        else delegate.check(locale, listener)

    override fun download(
        locale: SpeechLocale,
        listener: (SpeechDownloadEvent) -> Unit,
    ): SpeechPreparationOperation =
        if (locale == SpeechLocale.VI) ReadyOperation { listener(SpeechDownloadEvent.Success) }
        else delegate.download(locale, listener)

    private class ReadyOperation(private val deliver: () -> Unit) : SpeechPreparationOperation {
        @Volatile private var closed = false
        override fun start() {
            if (!closed) deliver()
        }
        override fun close() {
            closed = true
        }
    }
}
