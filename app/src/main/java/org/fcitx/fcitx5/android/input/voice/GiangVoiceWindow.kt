package org.fcitx.fcitx5.android.input.voice
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.input.FcitxInputMethodService
import org.fcitx.fcitx5.android.input.dependency.inputMethodService
import org.fcitx.fcitx5.android.input.keyboard.KeyboardWindow
import org.fcitx.fcitx5.android.input.wm.InputWindow
import org.fcitx.fcitx5.android.input.wm.InputWindowManager
import org.mechdancer.dependency.manager.must
import splitties.dimensions.dp
import java.util.Locale

class GiangVoiceWindow : InputWindow.ExtendedInputWindow<GiangVoiceWindow>() {
    private val service: FcitxInputMethodService by manager.inputMethodService()
    private val windowManager: InputWindowManager by manager.must()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var listening = false
    private var dictatedText = ""
    private lateinit var waveView: GiangVoiceWaveView
    private lateinit var statusView: TextView
    private lateinit var partialView: TextView

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) { setStatus(R.string.giang_mic_listening) }
        override fun onBeginningOfSpeech() { listening = true }
        override fun onRmsChanged(rmsdB: Float) {
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            mainHandler.post { waveView.updateLevel(normalized) }
        }
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() { listening = false }
        override fun onError(error: Int) {
            listening = false
            mainHandler.post { waveView.updateLevel(0f); setStatus(if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) R.string.giang_mic_denied else R.string.giang_mic_unavailable) }
        }
        override fun onResults(results: Bundle?) {
            val rawBest = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
            if (org.fcitx.fcitx5.android.data.giang.GiangVoiceCommands.isStopCommand(rawBest)) {
                listening = false
                mainHandler.post { waveView.updateLevel(0f) }
                return
            }
            if (org.fcitx.fcitx5.android.data.giang.GiangVoiceCommands.isClearCommand(rawBest)) {
                mainHandler.post { clearDictated() }
                return
            }
            val best = org.fcitx.fcitx5.android.data.giang.GiangVoiceCommands.applyPunctuationCommands(rawBest)
            if (best.isNotBlank()) {
                // Chỉ giữ văn bản để hiển thị/xóa; không commit ở đây vì insertDictated()
                // mới là điểm chèn một lần, tránh trùng nội dung khi nhận dạng lặp lại.
                dictatedText = if (dictatedText.isBlank()) best else "$dictatedText $best"
            }
            listening = false
            mainHandler.post { waveView.updateLevel(0f); partialView.text = dictatedText; startListening() }
        }
        override fun onPartialResults(partialResults: Bundle?) {
            val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
            if (text.isNotBlank()) mainHandler.post { partialView.text = text }
        }
        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    override fun onCreateView(): View {
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            setBackgroundColor(Color.parseColor("#FFFDF6"))
        }
        statusView = TextView(context).apply { textSize = 16f; setTextColor(Color.parseColor("#1E4634")) }
        partialView = TextView(context).apply { textSize = 18f; setTextColor(Color.parseColor("#12291E")); minimumHeight = dp(28) }
        waveView = GiangVoiceWaveView(context).apply {
            setBackgroundColor(Color.parseColor("#12291E"))
        }
        waveView.paintPink.color = Color.parseColor("#FF2E88")
        waveView.paintBlue.color = Color.parseColor("#22D3EE")
        waveView.paintGold.color = Color.parseColor("#C9A227")
        root.addView(statusView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        root.addView(partialView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        root.addView(
            waveView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (72f * context.resources.displayMetrics.density).toInt()
            )
        )
        val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        row.addView(button(R.string.giang_mic_stop) { stopListening() })
        row.addView(button(R.string.giang_mic_cancel) { cancelListening(); closeToKeyboard() })
        row.addView(button(R.string.giang_mic_clear) { clearDictated() })
        row.addView(button(R.string.giang_mic_insert) { insertDictated() })
        root.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        return root
    }

    private fun button(resId: Int, block: () -> Unit): Button =
        Button(context).apply {
            setText(resId)
            setOnClickListener { block() }
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
        }

    override fun onAttached() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            service.requestGiangVoicePermission { startListening() }
            setStatus(R.string.giang_mic_denied)
            return
        }
        startListening()
    }

    override fun onDetached() { stopListening() }
    override val title: String get() = context.getString(R.string.giang_voice_title)

    private fun setStatus(resId: Int) { mainHandler.post { statusView.text = context.getString(resId) } }

    private fun startListening() {
        if (listening) return
        if (!SpeechRecognizer.isRecognitionAvailable(context)) { setStatus(R.string.giang_mic_unavailable); return }
        if (recognizer == null) recognizer = SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
        recognizer?.setRecognitionListener(listener)
        val mode = AppPrefs.getInstance().keyboard.giangVoiceLanguage.getValue()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            when (mode) {
                "vi" -> putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
                "en" -> putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.ENGLISH.toString())
                else -> {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toString())
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "vi-VN")
                }
            }
        }
        try {
            recognizer?.startListening(intent); listening = true; setStatus(R.string.giang_mic_listening)
        } catch (_: Exception) { setStatus(R.string.giang_mic_unavailable) }
    }

    private fun stopListening() {
        try { recognizer?.stopListening() } catch (_: Exception) {}
        listening = false
        if (::waveView.isInitialized) waveView.updateLevel(0f)
    }

    private fun cancelListening() {
        try { recognizer?.cancel() } catch (_: Exception) {}
        listening = false
        dictatedText = ""
        if (::partialView.isInitialized) partialView.text = ""
    }

    private fun clearDictated() {
        cancelListening()
        val count = dictatedText.length
        if (count > 0) {
            val ic = service.currentInputConnection
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) ic?.deleteSurroundingTextInCodePoints(count, 0) else ic?.deleteSurroundingText(count, 0)
        }
        dictatedText = ""
        if (::partialView.isInitialized) partialView.text = ""
        service.hideGiangNextWordSuggestions()
    }

    private fun insertDictated() {
        if (dictatedText.isNotBlank()) service.commitText(dictatedText)
        closeToKeyboard()
    }

    private fun closeToKeyboard() {
        cancelListening()
        windowManager.attachWindow(KeyboardWindow)
    }

    companion object {
        const val REQUEST_RECORD_AUDIO = 4101
    }
}
