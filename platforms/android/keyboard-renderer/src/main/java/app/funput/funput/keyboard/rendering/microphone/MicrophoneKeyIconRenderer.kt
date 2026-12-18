package app.funput.funput.keyboard.rendering.microphone

import app.funput.funput.keyboard.rendering.RenderMetrics

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import app.funput.funput.keyboard.layout.ResolvedKey
import app.funput.funput.theme.KeyboardTheme
import kotlin.math.min

/**
 * Idle microphone: the mẫu B AI hologram in miniature — light-blue glowing core,
 * segmented ring, blue mic glyph — sized like the other toolbar keys. Engaging
 * voice slides and grows this same hologram to the centre of the row (see
 * VoiceWaveRenderer), so the idle button already looks like the demo.
 */
internal class MicrophoneKeyIconRenderer(private val metrics: RenderMetrics) {
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val rect = RectF()
    private var accentColor = 0

    fun updateTheme(theme: KeyboardTheme) {
        accentColor = theme.accentColor
    }

    fun draw(canvas: Canvas, key: ResolvedKey) {
        val x = key.bounds.centerX
        val y = key.bounds.centerY
        // Same envelope as the neighbouring toolbar icons, ring included.
        val radius = min(min(key.bounds.width, key.bounds.height) * 0.33f, metrics.dp(15f))
        if (radius <= 0f) return
        // Segmented ring.
        ringPaint.strokeWidth = metrics.dp(1.8f)
        rect.set(x - radius, y - radius, x + radius, y + radius)
        val sweep = 360f / Segments
        for (segment in 0 until Segments) {
            ringPaint.color = if (segment % 3 == 0) RingDim else RingBlue
            ringPaint.alpha = if (key.active) 255 else 210
            canvas.drawArc(rect, -90f + segment * sweep, sweep * 0.62f, false, ringPaint)
        }
        // Glowing core.
        val coreRadius = radius * 0.68f
        corePaint.shader = RadialGradient(
            x, y, coreRadius,
            intArrayOf(CoreLight, CoreBlue), null, Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(x, y, coreRadius, corePaint)
        corePaint.shader = null
        // Mic glyph.
        glyphPaint.color = if (key.active) accentColor else MicBlue
        glyphPaint.strokeWidth = coreRadius * 0.18f
        val unit = coreRadius * 0.66f
        rect.set(x - unit * 0.38f, y - unit, x + unit * 0.38f, y + unit * 0.3f)
        canvas.drawRoundRect(rect, unit * 0.38f, unit * 0.38f, glyphPaint)
        rect.set(x - unit * 0.7f, y - unit * 0.35f, x + unit * 0.7f, y + unit * 0.7f)
        canvas.drawArc(rect, 0f, 180f, false, glyphPaint)
        canvas.drawLine(x, y + unit * 0.7f, x, y + unit * 1.05f, glyphPaint)
        canvas.drawLine(x - unit * 0.4f, y + unit * 1.05f, x + unit * 0.4f, y + unit * 1.05f, glyphPaint)
    }

    private companion object {
        const val Segments = 16
        val MicBlue: Int = Color.rgb(21, 101, 192)
        val RingBlue: Int = Color.rgb(66, 165, 245)
        val RingDim: Int = Color.rgb(144, 202, 249)
        val CoreLight: Int = Color.rgb(227, 242, 253)
        val CoreBlue: Int = Color.rgb(144, 202, 249)
    }
}
