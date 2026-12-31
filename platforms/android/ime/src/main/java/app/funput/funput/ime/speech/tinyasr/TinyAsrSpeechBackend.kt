package app.funput.funput.ime.speech.tinyasr

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import android.speech.SpeechRecognizer
import android.util.Log
import app.funput.funput.ime.speech.model.SpeechBackend
import app.funput.funput.ime.speech.model.SpeechEvent
import app.funput.funput.ime.speech.model.SpeechLocale
import app.funput.funput.ime.speech.model.SpeechRecording
import app.funput.funput.ime.speech.platform.PlatformSpeechBackend
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt

/**
 * TinyASR offline Vietnamese dictation (Giang Key 2026-12-31): the model
 * ships inside the APK, audio never leaves the device, partial text streams
 * into the field and the final pass carries punctuation. English keeps the
 * platform on-device recognizer.
 */
internal class TinyAsrSpeechBackend(
    private val context: Context,
    private val fallback: SpeechBackend = PlatformSpeechBackend(),
) : SpeechBackend {
    override fun open(locale: SpeechLocale, listener: (SpeechEvent) -> Unit): SpeechRecording =
        if (locale == SpeechLocale.VI) TinyAsrRecording(context, listener)
        else fallback.open(locale, listener)
}

private class TinyAsrRecording(
    private val context: Context,
    private val listener: (SpeechEvent) -> Unit,
) : SpeechRecording {
    private val main = Handler(Looper.getMainLooper())
    private val running = AtomicBoolean(false)
    private val closed = AtomicBoolean(false)
    @Volatile private var stopRequested = false
    private var thread: Thread? = null

    override fun start() {
        if (!running.compareAndSet(false, true)) return
        thread = Thread(::record, "tinyasr-dictation").apply {
            isDaemon = true
            start()
        }
    }

    override fun stop() {
        stopRequested = true
    }

    override fun cancel() {
        closed.set(true)
        stopRequested = true
    }

    override fun close() = cancel()

    private fun emit(event: SpeechEvent) {
        if (!closed.get()) main.post { if (!closed.get()) listener(event) }
    }

    @SuppressLint("MissingPermission")
    private fun record() {
        var handle = 0L
        var recorder: AudioRecord? = null
        try {
            if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                emit(SpeechEvent.Failure(SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS))
                return
            }
            if (!TinyAsrModels.ensureLoaded(context)) {
                Log.e(TAG, "model load failed")
                emit(SpeechEvent.Failure(ERR_LOAD))
                return
            }
            handle = TinyAsrNative.nativeSessionNew("vi")
            if (handle == 0L) {
                Log.e(TAG, "session new failed")
                emit(SpeechEvent.Failure(ERR_SESSION))
                return
            }
            val minBuffer = AudioRecord.getMinBufferSize(
                SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT,
            )
            recorder = AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                maxOf(minBuffer, CHUNK_BYTES * 4),
            )
            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                Log.e(TAG, "AudioRecord not initialized")
                emit(SpeechEvent.Failure(ERR_AUDIO))
                return
            }
            val transcript = TinyAsrTranscript()
            recorder.startRecording()
            emit(SpeechEvent.Ready)
            // Read in 40 ms slices so the toolbar wave reacts ~25x/second to
            // the real mic level (rc77, Giảng: sóng mạnh mẽ hơn), while
            // TinyASR still receives its 320 ms streaming chunks unchanged.
            val slice = ByteArray(SLICE_BYTES)
            val chunk = ByteArray(CHUNK_BYTES)
            var filled = 0
            while (!stopRequested && !closed.get()) {
                val read = recorder.read(slice, 0, slice.size)
                if (read <= 0) continue
                emit(SpeechEvent.AudioLevel(level(slice, read)))
                var offset = 0
                while (offset < read) {
                    val take = minOf(CHUNK_BYTES - filled, read - offset)
                    System.arraycopy(slice, offset, chunk, filled, take)
                    filled += take
                    offset += take
                    if (filled == CHUNK_BYTES) {
                        val text = transcript.apply(TinyAsrNative.nativePush(handle, chunk))
                        if (text.isNotEmpty()) emit(SpeechEvent.Partial(text))
                        filled = 0
                    }
                }
            }
            if (filled > 0 && !closed.get()) {
                val text = transcript.apply(
                    TinyAsrNative.nativePush(handle, chunk.copyOf(filled)),
                )
                if (text.isNotEmpty()) emit(SpeechEvent.Partial(text))
            }
            recorder.stop()
            if (!closed.get()) {
                val text = transcript.apply(TinyAsrNative.nativeFinish(handle)).trim()
                emit(
                    if (text.isEmpty()) SpeechEvent.Failure(SpeechRecognizer.ERROR_NO_MATCH)
                    else SpeechEvent.Final(text),
                )
            }
        } catch (_: SecurityException) {
            emit(SpeechEvent.Failure(SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS))
        } catch (e: Throwable) {
            // Includes UnsatisfiedLinkError from the native library: report a
            // stage code instead of dying silently on this thread (rc76).
            Log.e(TAG, "dictation failed", e)
            emit(SpeechEvent.Failure(ERR_EXCEPTION))
        } finally {
            runCatching { recorder?.release() }
            if (handle != 0L) runCatching { TinyAsrNative.nativeFree(handle) }
            running.set(false)
        }
    }

    private fun level(pcm16: ByteArray, length: Int): Float {
        var sum = 0.0
        var peak = 0.0
        var count = 0
        var i = 0
        while (i + 1 < length) {
            val sample = (pcm16[i].toInt() and 0xFF) or (pcm16[i + 1].toInt() shl 8)
            val value = sample.toShort() / 32768.0
            sum += value * value
            if (kotlin.math.abs(value) > peak) peak = kotlin.math.abs(value)
            count++
            i += 2
        }
        if (count == 0) return 0f
        // rc77: stronger display mapping — RMS+peak blend with soft
        // compression so normal speech drives the wave near full height
        // instead of idling at a third (display only, audio untouched).
        val rms = sqrt(sum / count)
        val mixed = rms * 0.75 + peak * 0.25
        return Math.pow((mixed * 5.5).coerceIn(0.0, 1.0), 0.55).toFloat()
    }

    private companion object {
        const val TAG = "GiangKeyTinyAsr"
        // Stage codes shown in the error pill (rc76) so a phone test pinpoints
        // the failing stage instead of one generic backend message.
        const val ERR_LOAD = 1001
        const val ERR_SESSION = 1002
        const val ERR_AUDIO = 1003
        const val ERR_EXCEPTION = 1004
        const val SAMPLE_RATE = 16_000
        // 320 ms of 16 kHz mono PCM16, TinyASR's streaming chunk.
        const val CHUNK_BYTES = SAMPLE_RATE * 2 * 320 / 1000
        // 40 ms read slices for a lively real-level wave (rc77).
        const val SLICE_BYTES = SAMPLE_RATE * 2 * 40 / 1000
    }
}

/** Extracts the bundled TinyASR model once, then loads it natively. */
internal object TinyAsrModels {
    @Volatile private var loaded = false

    @Synchronized
    fun ensureLoaded(context: Context): Boolean {
        if (loaded) return true
        return runCatching {
            val dir = File(context.filesDir, "tinyasr").apply { mkdirs() }
            val asr = extract(context, "tinyasr/vi.tzf", File(dir, "vi.tzf"), ASR_BYTES)
            val vad = extract(context, "tinyasr/silero_vad.onnx", File(dir, "silero_vad.onnx"), VAD_BYTES)
            loaded = TinyAsrNative.nativeLoad(asr.absolutePath, vad.absolutePath)
            loaded
        }.getOrDefault(false)
    }

    private const val ASR_BYTES = 41_179_177L
    private const val VAD_BYTES = 2_204_103L

    private fun extract(context: Context, asset: String, target: File, bytes: Long): File {
        // Exact-size check: a truncated extract from an interrupted first run
        // must be redone, not trusted forever (rc76).
        if (target.length() == bytes) return target
        target.delete()
        val tmp = File(target.parentFile, target.name + ".tmp")
        tmp.delete()
        // Raw asset (not .gz): AAPT would silently decompress and rename
        // .gz assets, breaking the lookup. APK zip compression keeps the
        // download size about the same.
        context.assets.open(asset).use { input ->
            tmp.outputStream().use { output -> input.copyTo(output) }
        }
        check(tmp.length() == bytes) { "extracted $asset has ${tmp.length()} of $bytes bytes" }
        check(tmp.renameTo(target)) { "cannot move $asset into place" }
        return target
    }
}
