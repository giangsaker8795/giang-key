package org.fcitx.fcitx5.android.input.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.giang.GiangContextProfile
import org.fcitx.fcitx5.android.data.giang.GiangVoiceCommands
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.input.FcitxInputMethodService
import java.util.Locale

class GiangVoiceStrip(
    context: Context,
    private val service: FcitxInputMethodService,
    private val onClose: () -> Unit
) : LinearLayout(context) {
    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var listening = false
    private var stoppingSilently = false
    private var committedText = ""
    private var partialText = ""
    private var lastFinalText = ""
    private var silenceRunnable: Runnable? = null
    private val prefs = AppPrefs.getInstance().keyboard

    private val backButton = ImageButton(context).apply {
        setImageResource(R.drawable.ic_baseline_arrow_back_24)
        contentDescription = context.getString(R.string.giang_voice_back)
        background = null
        isFocusable = true
    }
    private val languageButton = TextView(context).apply {
        textSize = 12f
        setTextColor(Color.parseColor("#4D6450"))
        isSingleLine = true
    }
    private val waveView = GiangVoiceWaveView(context).apply {
        paintPink.color = Color.parseColor("#FF2E88")
        paintBlue.color = Color.parseColor("#22D3EE")
        paintGold.color = Color.parseColor("#C9A227")
    }
    private val micButton = ImageButton(context).apply {
        setImageResource(R.drawable.ic_baseline_keyboard_voice_24)
        contentDescription = context.getString(R.string.giang_voice_title)
        background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.parseColor("#1E4634")) }
        setColorFilter(Color.WHITE)
        isFocusable = true
    }
    private val openSettingsButton = Button(context).apply {
        visibility = View.GONE
        setText(R.string.giang_mic_open_settings)
    }

    init {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setBackgroundColor(Color.parseColor("#FFFDF6"))
        val pad = (8f * resources.displayMetrics.density).toInt()
        setPadding(pad, pad / 2, pad, pad / 2)
        val density = resources.displayMetrics.density
        fun px(dp: Float) = (dp * density).toInt()
        addView(backButton, LayoutParams(px(40f), px(40f)))
        val middle = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        middle.addView(waveView, LayoutParams(LayoutParams.MATCH_PARENT, px(34f)))
        middle.addView(languageButton, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        middle.addView(openSettingsButton, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { gravity = Gravity.CENTER_HORIZONTAL })
        addView(middle, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = px(4f); marginEnd = px(4f) })
        addView(micButton, LayoutParams(px(44f), px(44f)))
        backButton.setOnClickListener { stopAndClose() }
        micButton.setOnClickListener { stopAndClose() }
        languageButton.setOnClickListener { cycleLanguage() }
        languageButton.isFocusable = true
        openSettingsButton.setOnClickListener {
            runCatching {
                context.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.fromParts("package", context.packageName, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
        visibility = View.GONE
        contentDescription = context.getString(R.string.giang_voice_title)
    }

    private val rescheduleSilence = Runnable { stopAndClose() }

    fun show() {
        visibility = View.VISIBLE
        committedText = ""
        partialText = ""
        lastFinalText = ""
        updateLanguageLabel()
        openSettingsButton.visibility = View.GONE
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            updateLanguageLabel(R.string.giang_mic_denied)
            openSettingsButton.visibility = View.VISIBLE
            service.requestGiangVoicePermission { startListening() }
            return
        }
        startListening()
    }

    fun hide() {
        cancelSilenceTimer()
        stopListeningInternal()
        if (committedText.isNotEmpty()) finishComposingInternal()
        visibility = View.GONE
    }

    private fun startListening() {
        if (listening) return
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            showError(R.string.giang_mic_unavailable)
            return
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            showError(R.string.giang_mic_denied)
            service.requestGiangVoicePermission { startListening() }
            return
        }
        val profile = GiangContextProfile.classify(service.currentInputEditorInfo.inputType, service.currentInputEditorInfo.imeOptions)
        if (!GiangContextProfile.allowsLearning(profile)) {
            showError(R.string.giang_mic_unavailable)
            return
        }
        if (recognizer == null) recognizer = SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
        recognizer?.setRecognitionListener(listener)
        val mode = prefs.giangVoiceLanguage.getValue()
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
            recognizer?.startListening(intent)
            listening = true
            vibrateShort(18); beepShort()
            updateLanguageLabel(R.string.giang_mic_listening)
            scheduleSilenceTimer()
        } catch (_: Exception) {
            showError(R.string.giang_mic_unavailable)
        }
    }

    private fun listenerForLog(): String = "voice-strip"

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) { handler.post { updateLanguageLabel(R.string.giang_mic_listening) } }
        override fun onBeginningOfSpeech() { listening = true; vibrateShort(12); scheduleSilenceTimer() }
        override fun onRmsChanged(rmsdB: Float) {
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            handler.post { waveView.updateLevel(normalized); if (normalized > 0.08f) scheduleSilenceTimer() }
        }
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() { listening = false; handler.post { waveView.updateLevel(0f) } }
        override fun onError(error: Int) {
            listening = false
            handler.post {
                waveView.updateLevel(0f)
                cancelSilenceTimer()
                if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS || error == SpeechRecognizer.ERROR_CLIENT) {
                    showError(R.string.giang_mic_denied)
                    service.requestGiangVoicePermission { startListening() }
                } else {
                    showError(R.string.giang_mic_unavailable)
                }
            }
        }
        override fun onResults(results: Bundle?) {
            val raw = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
            if (GiangVoiceCommands.isStopCommand(raw)) { handler.post { stopAndClose() }; return }
            if (GiangVoiceCommands.isClearCommand(raw)) { handler.post { clearCommitted(); startListening() }; return }
            val transformed = if (prefs.giangVoicePunctuationCommands.getValue()) {
                GiangVoiceCommands.applyPunctuationCommands(raw)
            } else {
                raw.trim()
            }
            if (transformed.isNotBlank()) {
                val toAppend = when {
                    transformed == lastFinalText -> ""
                    transformed.startsWith(lastFinalText) -> transformed.removePrefix(lastFinalText)
                    else -> transformed
                }
                if (toAppend.isNotEmpty()) appendCommitted(toAppend)
                lastFinalText = transformed
            }
            listening = false
            handler.post { waveView.updateLevel(0f) }
            if (!stoppingSilently) startListening()
        }
        override fun onPartialResults(partialResults: Bundle?) {
            val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
            if (text.isNotBlank()) {
                partialText = if (prefs.giangVoicePunctuationCommands.getValue()) {
                    GiangVoiceCommands.applyPunctuationCommands(text)
                } else {
                    text.trim()
                }
                handler.post { setComposingForPreview(partialText) }
                scheduleSilenceTimer()
            }
        }
        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private fun appendCommitted(text: String) {
        val needsSpace = committedText.isNotEmpty() && !committedText.endsWith(' ') && !committedText.endsWith('\n') && text.isNotEmpty() && !text.startsWith(' ')
        val value = if (needsSpace) " $text" else text
        committedText += value
        setComposingForPreview(partialText)
    }

    private fun setComposingForPreview(text: String, append: Boolean = false) {
        val ic = service.currentInputConnection ?: return
        val preview = when {
            append -> committedText
            committedText.isEmpty() -> text
            text.isEmpty() -> committedText
            else -> committedText + text
        }
        ic.beginBatchEdit()
        try {
            ic.setComposingText(preview, 1)
        } finally { ic.endBatchEdit() }
    }

    private fun finishComposingInternal() {
        val ic = service.currentInputConnection ?: return
        var finalText = committedText
        if (prefs.giangVoiceAutoPeriod.getValue() && finalText.isNotBlank()) {
            val trimmed = finalText.trimEnd()
            if (trimmed.isNotEmpty() && trimmed.last() !in ".?!…\n") finalText = "$trimmed. "
        }
        ic.beginBatchEdit()
        try {
            // composing hiện tại chính là finalText đã hiển thị dần; chỉ chốt nó,
            // không commit lại để tránh nhân đôi chữ trong khung nhập.
            ic.setComposingText(finalText, 1)
            ic.finishComposingText()
            committedText = finalText
            partialText = ""
        } finally { ic.endBatchEdit() }
    }

    private fun clearCommitted() {
        val ic = service.currentInputConnection ?: return
        val total = committedText.length + partialText.length
        if (total > 0) {
            ic.beginBatchEdit()
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) ic.deleteSurroundingTextInCodePoints(total, 0) else ic.deleteSurroundingText(total, 0)
            } finally { ic.endBatchEdit() }
        }
        committedText = ""; partialText = ""; lastFinalText = ""
        handler.post { waveView.updateLevel(0f) }
    }

    private fun stopListeningInternal() {
        stoppingSilently = true
        try { recognizer?.stopListening() } catch (_: Exception) {}
        try { recognizer?.cancel() } catch (_: Exception) {}
        listening = false
        handler.post { waveView.updateLevel(0f) }
    }

    private fun stopAndClose() {
        cancelSilenceTimer()
        stopListeningInternal()
        if (committedText.isNotEmpty()) finishComposingInternal()
        vibrateShort(22); beepShort()
        stoppingSilently = false
        onClose()
    }

    private fun scheduleSilenceTimer() {
        val delay = if (prefs.giangLightMode.getValue()) 2500L else 2000L
        handler.removeCallbacks(rescheduleSilence)
        handler.postDelayed(rescheduleSilence, delay)
    }

    private fun cancelSilenceTimer() {
        handler.removeCallbacks(rescheduleSilence)
    }

    private fun vibrateShort(ms: Long) {
        if (!prefs.giangVoiceHaptic.getValue()) return
        try {
            val vibrator = context.getSystemService(android.content.Context.VIBRATOR_SERVICE) as? Vibrator ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE)) else @Suppress("DEPRECATION") vibrator.vibrate(ms)
        } catch (_: Exception) {}
    }

    private fun beepShort() {
        if (!prefs.giangVoiceBeep.getValue()) return
        try {
            val tone = android.media.ToneGenerator(android.media.AudioManager.STREAM_MUSIC, 60)
            tone.startTone(android.media.ToneGenerator.TONE_PROP_BEEP, 90)
            handler.postDelayed({ tone.release() }, 160)
        } catch (_: Exception) {}
    }

    private fun showError(@StringRes resId: Int) {
        handler.post {
            updateLanguageLabel(resId)
            openSettingsButton.visibility = if (resId == R.string.giang_mic_denied) View.VISIBLE else View.GONE
            waveView.updateLevel(0f)
        }
    }

    private fun cycleLanguage() {
        val current = prefs.giangVoiceLanguage.getValue()
        val next = when (current) { "vi" -> "en"; "en" -> "auto"; else -> "vi" }
        prefs.giangVoiceLanguage.setValue(next)
        updateLanguageLabel()
        if (listening) { stopListeningInternal(); startListening() }
    }

    private fun updateLanguageLabel(overrideRes: Int? = null) {
        val lang = when (prefs.giangVoiceLanguage.getValue()) {
            "vi" -> context.getString(R.string.giang_voice_vi)
            "en" -> context.getString(R.string.giang_voice_en)
            else -> context.getString(R.string.giang_voice_auto)
        }
        languageButton.text = if (overrideRes != null) "${context.getString(overrideRes)} · $lang" else context.getString(R.string.giang_mic_listening, lang)
        languageButton.contentDescription = languageButton.text.toString()
    }
}
