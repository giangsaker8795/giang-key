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
            ringPaint.color = if (segment % 3 == 0) blend(accent(), Color.WHITE, 0.55f) else accent()
            ringPaint.alpha = if (key.active) 255 else 210
            canvas.drawArc(rect, -90f + segment * sweep, sweep * 0.62f, false, ringPaint)
        }
        // Glowing core.
        val coreRadius = radius * 0.68f
        corePaint.shader = RadialGradient(
            x, y, coreRadius,
            intArrayOf(blend(accent(), Color.WHITE, 0.85f), blend(accent(), Color.WHITE, 0.45f)), null, Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(x, y, coreRadius, corePaint)
        corePaint.shader = null
        // Mic glyph.
        glyphPaint.color = if (key.active) accent() else blend(accent(), Color.BLACK, 0.35f)
        glyphPaint.strokeWidth = coreRadius * 0.18f
        val unit = coreRadius * 0.66f
        rect.set(x - unit * 0.38f, y - unit, x + unit * 0.38f, y + unit * 0.3f)
        canvas.drawRoundRect(rect, unit * 0.38f, unit * 0.38f, glyphPaint)
        rect.set(x - unit * 0.7f, y - unit * 0.35f, x + unit * 0.7f, y + unit * 0.7f)
        canvas.drawArc(rect, 0f, 180f, false, glyphPaint)
        canvas.drawLine(x, y + unit * 0.7f, x, y + unit * 1.05f, glyphPaint)
        canvas.drawLine(x - unit * 0.4f, y + unit * 1.05f, x + unit * 0.4f, y + unit * 1.05f, glyphPaint)
    }

    /** Theme accent drives the hologram so mic B matches the chosen theme. */
    private fun accent(): Int = if (accentColor != 0) accentColor else FallbackBlue

    private companion object {
        const val Segments = 16
        val FallbackBlue: Int = Color.rgb(66, 165, 245)
    }
}

/** Mixes [color] toward [target] by [fraction] (0 = color, 1 = target), keeping alpha. */
private fun blend(color: Int, target: Int, fraction: Float): Int {
    fun channel(shift: Int): Int {
        val from = color shr shift and 0xFF
        val to = target shr shift and 0xFF
        return (from + (to - from) * fraction).toInt().coerceIn(0, 255)
    }
    return (color and 0xFF000000.toInt()) or (channel(16) shl 16) or
        (channel(8) shl 8) or channel(0)
}
