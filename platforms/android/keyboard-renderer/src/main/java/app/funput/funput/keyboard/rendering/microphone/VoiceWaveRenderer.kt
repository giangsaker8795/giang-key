package app.funput.funput.keyboard.rendering.microphone

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.os.SystemClock
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.graphics.withSave
import app.funput.funput.keyboard.layout.KeyBounds
import app.funput.funput.keyboard.layout.ResolvedSuggestionBar
import app.funput.funput.keyboard.rendering.RenderMetrics
import app.funput.funput.keyboard.utility.KeyboardVoiceWaveState
import app.funput.funput.theme.KeyboardTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin

/**
 * Silk-ribbon voice wave drawn directly on the toolbar row of the keyboard surface —
 * no separate strip, no background of its own: the keyboard background (gradient or
 * image) shows through exactly as it does under the toolbar icons. Engaging slides
 * the wave out of the microphone icon across the row while the other toolbar icons
 * fade and slide away (see KeyboardCanvasRenderer); disengaging retracts it back
 * into the microphone and the icons return. ✕/✓ fade in where the clipboard and
 * emoji icons were. Strand height follows the real recognizer level.
 */
internal class VoiceWaveRenderer(private val metrics: RenderMetrics) {
    private val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
    }
    private val path = Path()
    private val rect = RectF()
    private var theme: KeyboardTheme? = null

    var state: KeyboardVoiceWaveState = KeyboardVoiceWaveState()
        set(value) { field = value }

    /** 0 = fully retracted into the mic, 1 = wave fills the toolbar row. */
    private var progress = 0f
    private var smoothedLevel = 0f
    private var phase = 0f
    private var lastFrameMs = 0L

    /** Eased reveal shared by the wave, the fading icons and ✕/✓. */
    val reveal: Float get() = progress * progress * (3f - 2f * progress)

    /** True while the surface must keep redrawing for the wave. */
    val needsFrame: Boolean get() = state.engaged || progress > 0f

    fun updateTheme(theme: KeyboardTheme) { this.theme = theme }

    fun reset() {
        state = KeyboardVoiceWaveState()
        progress = 0f
        smoothedLevel = 0f
        lastFrameMs = 0L
    }

    /** Advances animation to now; call once per drawn frame before reading [reveal]. */
    fun advance() {
        val now = SystemClock.uptimeMillis()
        val dt = if (lastFrameMs == 0L) 16f else (now - lastFrameMs).coerceIn(0L, 64L).toFloat()
        lastFrameMs = now
        val step = dt / SlideDurationMs
        progress = if (state.engaged) (progress + step).coerceAtMost(1f)
        else (progress - step).coerceAtLeast(0f)
        val target = if (state.engaged && state.listening) state.level.coerceIn(0f, 1f) else 0f
        // Fast attack, gentle decay so the ribbon breathes with the voice.
        val rate = if (target > smoothedLevel) dt / 70f else dt / 260f
        smoothedLevel += (target - smoothedLevel) * rate.coerceIn(0f, 1f)
        phase += dt / 1100f * (2f * PI.toFloat())
        if (phase > 2f * PI.toFloat()) phase -= 2f * PI.toFloat()
    }

    fun draw(canvas: Canvas, bar: ResolvedSuggestionBar) {
        val theme = theme ?: return
        if (progress <= 0f) return
        val mic = bar.microphoneKey?.bounds
        val checkSlot = bar.emojiKey.bounds
        val crossSlot = bar.clipboardKey?.bounds
            ?: KeyBounds(checkSlot.left - checkSlot.width, checkSlot.top,
                checkSlot.left, checkSlot.bottom)
        val startX = mic?.centerX ?: bar.bounds.left
        // Wave travels from the microphone toward the ✕ slot, whichever side mic sits.
        val endX = if (startX <= crossSlot.centerX) crossSlot.left else crossSlot.right
        if (endX != startX) drawWave(canvas, bar, startX, endX)
        drawGlyph(canvas, crossSlot, check = false,
            color = theme.labelColor, alpha = reveal)
        drawGlyph(canvas, checkSlot, check = true, color = MicYellow,
            alpha = reveal * if (state.primaryEnabled) 1f else 0.35f)
        state.errorMessage?.let { drawError(canvas, bar, startX, endX, it, theme) }
    }

    private fun drawWave(canvas: Canvas, bar: ResolvedSuggestionBar, startX: Float, endX: Float) {
        val top = bar.bounds.top
        val height = bar.bounds.height
        val revealEdge = startX + (endX - startX) * reveal
        if (revealEdge == startX) return
        wavePaint.shader = LinearGradient(
            startX, 0f, endX, 0f,
            intArrayOf(
                Color.rgb(255, 46, 136), Color.rgb(255, 122, 26), Color.rgb(255, 214, 10),
                Color.rgb(53, 224, 101), Color.rgb(23, 195, 230), Color.rgb(46, 124, 246),
            ),
            null, Shader.TileMode.CLAMP,
        )
        val amplitude = height * 0.48f * (0.10f + 0.90f * smoothedLevel.pow(0.7f)) * reveal
        canvas.withSave {
            clipRect(minOf(startX, revealEdge), top, maxOf(startX, revealEdge), top + height)
            for (layer in 0 until Layers) {
                val spread = (layer - (Layers - 1) / 2f) / Layers
                path.reset()
                for (step in 0..Steps) {
                    val fraction = step / Steps.toFloat()
                    val x = startX + fraction * (endX - startX)
                    val envelope = 0.25f + 0.75f * sin(PI * fraction).pow(0.65).toFloat()
                    val wave = sin(fraction * 4.4f * PI.toFloat() + phase + spread * 2.4f) * 0.72f +
                        sin(fraction * 9.1f * PI.toFloat() - phase * 1.35f + spread * 3.6f) * 0.28f
                    val y = top + height / 2f +
                        wave * amplitude * envelope * (1f - abs(spread) * 0.55f)
                    if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                wavePaint.alpha = (0.14f * reveal * 255).toInt()
                wavePaint.strokeWidth = metrics.dp(2.4f)
                drawPath(path, wavePaint)
                wavePaint.alpha = ((0.5f + 0.5f * (1f - abs(spread) * 2f)) * reveal * 255).toInt()
                wavePaint.strokeWidth = metrics.dp(0.8f)
                drawPath(path, wavePaint)
            }
        }
        wavePaint.shader = null
    }

    private fun drawGlyph(canvas: Canvas, slot: KeyBounds, check: Boolean, color: Int, alpha: Float) {
        if (alpha <= 0f) return
        val size = minOf(slot.width, slot.height) * 0.42f
        val left = slot.centerX - size / 2f
        val top = slot.centerY - size / 2f
        glyphPaint.color = color
        glyphPaint.alpha = (alpha.coerceIn(0f, 1f) * 255).toInt()
        glyphPaint.strokeWidth = size * 0.14f
        path.reset()
        if (check) {
            path.moveTo(left + size * 0.08f, top + size * 0.55f)
            path.lineTo(left + size * 0.38f, top + size * 0.85f)
            path.lineTo(left + size * 0.94f, top + size * 0.16f)
            canvas.drawPath(path, glyphPaint)
        } else {
            canvas.drawLine(left + size * 0.18f, top + size * 0.18f,
                left + size * 0.82f, top + size * 0.82f, glyphPaint)
            canvas.drawLine(left + size * 0.82f, top + size * 0.18f,
                left + size * 0.18f, top + size * 0.82f, glyphPaint)
        }
    }

    private fun drawError(
        canvas: Canvas, bar: ResolvedSuggestionBar,
        startX: Float, endX: Float, message: String, theme: KeyboardTheme,
    ) {
        if (reveal < 0.6f || endX == startX) return
        textPaint.textSize = metrics.sp(13f)
        textPaint.color = theme.labelColor
        textPaint.alpha = (reveal * 255).toInt()
        val available = kotlin.math.abs(endX - startX) * 0.92f - metrics.dp(24f)
        if (available <= 0f) return
        val label = TextUtils.ellipsize(message, textPaint, available,
            TextUtils.TruncateAt.END).toString()
        val textWidth = textPaint.measureText(label)
        val centerX = (startX + endX) / 2f
        val centerY = bar.bounds.centerY
        val pillHeight = metrics.dp(24f)
        rect.set(centerX - textWidth / 2f - metrics.dp(12f), centerY - pillHeight / 2f,
            centerX + textWidth / 2f + metrics.dp(12f), centerY + pillHeight / 2f)
        pillPaint.color = theme.backgroundEndColor
        pillPaint.alpha = (0.72f * reveal * 255).toInt()
        canvas.drawRoundRect(rect, pillHeight / 2f, pillHeight / 2f, pillPaint)
        val metricsFm = textPaint.fontMetrics
        canvas.drawText(label, centerX, centerY - (metricsFm.ascent + metricsFm.descent) / 2f, textPaint)
    }

    private companion object {
        const val Layers = 7
        const val Steps = 96
        const val SlideDurationMs = 300f
        val MicYellow: Int = Color.rgb(255, 179, 0)
    }
}
