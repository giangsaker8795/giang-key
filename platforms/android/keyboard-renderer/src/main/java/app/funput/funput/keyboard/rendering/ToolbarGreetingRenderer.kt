package app.funput.funput.keyboard.rendering

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.SystemClock
import android.text.TextPaint
import androidx.core.graphics.withSave
import app.funput.funput.keyboard.layout.KeyBounds
import app.funput.funput.theme.KeyboardTheme
import app.funput.funput.theme.LocalKeyboardThemeCatalog
import java.util.Calendar
import kotlin.math.max
import kotlin.math.min

/**
 * Idle greeting in the free middle of the toolbar (Giang approved level 2,
 * 2026-12-20): handwriting B1 in soft cream blended with the theme mint,
 * glyphs stretched 48% taller so they fill the 34dp band without raising it.
 * It is centred in the gap between the icons, never the whole toolbar, and
 * fades away whenever suggestions, the sliding menu or the mic need the row.
 */
internal class ToolbarGreetingRenderer(private val metrics: RenderMetrics) {
    private val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("cursive", Typeface.NORMAL)
        textAlign = Paint.Align.LEFT
    }
    private val emojiPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.LEFT
    }
    private val underlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val fontMetrics = Paint.FontMetrics()
    private var theme: KeyboardTheme = LocalKeyboardThemeCatalog.defaultTheme.theme

    /** Crossfade position: 1 while idle, 0 while suggestions own the row. */
    var alpha = 0f
        private set
    private var lastFrameMs = 0L
    private var target = 0f

    val needsFrame: Boolean get() = alpha != target

    fun updateTheme(theme: KeyboardTheme) {
        this.theme = theme
    }

    fun reset() {
        alpha = 0f
        target = 0f
        lastFrameMs = 0L
    }

    /** Advances the crossfade toward [idle] and returns the new alpha. */
    fun advance(idle: Boolean, nowMs: Long = SystemClock.uptimeMillis()): Float {
        target = if (idle) 1f else 0f
        if (lastFrameMs == 0L) {
            lastFrameMs = nowMs
            return alpha
        }
        val elapsed = (nowMs - lastFrameMs).coerceAtLeast(0L)
        lastFrameMs = nowMs
        if (alpha == target || elapsed == 0L) return alpha
        val step = elapsed / FadeMillis
        alpha = if (target > alpha) min(target, alpha + step) else max(target, alpha - step)
        return alpha
    }

    fun draw(canvas: Canvas, bounds: KeyBounds, alpha: Float) {
        if (alpha <= 0.01f || bounds.width <= 0f) return
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val available = bounds.width - metrics.dp(HorizontalInsetDp * 2f)
        if (available <= 0f) return

        // Level 2 height: the base size is capped by the band, then the glyphs
        // are stretched vertically by 48% around the baseline.
        val baseSize = min(metrics.sp(BaseTextSizeSp), bounds.height * MaxBaseHeightRatio)
        val minSize = min(metrics.sp(MinTextSizeSp), baseSize)
        var text = ToolbarGreeting.full(hour)
        var size = fittedSize(text, baseSize, available)
        if (size < minSize) {
            // Narrow screen / one-handed: shorten first, then shrink.
            text = ToolbarGreeting.compact(hour)
            size = fittedSize(text, baseSize, available)
        }
        size = size.coerceAtLeast(minSize * AbsoluteMinRatio)

        textPaint.textSize = size
        emojiPaint.textSize = size * EmojiSizeRatio
        val gap = metrics.dp(EmojiGapDp)
        val textWidth = textPaint.measureText(text)
        val emojiWidth = emojiPaint.measureText(ToolbarGreeting.Emoji)
        val totalWidth = textWidth + gap + emojiWidth
        val startX = bounds.centerX - totalWidth / 2f

        val color = greetingColor()
        val paintAlpha = (alpha.coerceIn(0f, 1f) * GreetingAlpha * 255).toInt()
        textPaint.color = color
        textPaint.alpha = paintAlpha
        emojiPaint.alpha = (alpha.coerceIn(0f, 1f) * 255).toInt()

        textPaint.getFontMetrics(fontMetrics)
        val baseline = bounds.centerY -
            (fontMetrics.ascent + fontMetrics.descent) * HeightStretch / 2f
        canvas.withSave {
            scale(1f, HeightStretch, startX, baseline)
            drawText(text, startX, baseline, textPaint)
        }
        // The emoji keeps its own proportions; only the handwriting stretches.
        emojiPaint.getFontMetrics(fontMetrics)
        val emojiBaseline = bounds.centerY - (fontMetrics.ascent + fontMetrics.descent) / 2f
        canvas.drawText(ToolbarGreeting.Emoji, startX + textWidth + gap, emojiBaseline, emojiPaint)

        underlinePaint.color = color
        underlinePaint.alpha = (alpha.coerceIn(0f, 1f) * UnderlineAlpha * 255).toInt()
        underlinePaint.strokeWidth = metrics.dp(UnderlineWidthDp)
        val underlineY = min(bounds.bottom - metrics.dp(2f), baseline + metrics.dp(3.5f))
        canvas.drawLine(startX + metrics.dp(2f), underlineY, startX + textWidth - metrics.dp(2f), underlineY, underlinePaint)
    }

    /** Largest size at or below [baseSize] whose text plus emoji fits [available]. */
    private fun fittedSize(text: String, baseSize: Float, available: Float): Float {
        textPaint.textSize = baseSize
        emojiPaint.textSize = baseSize * EmojiSizeRatio
        val width = textPaint.measureText(text) + metrics.dp(EmojiGapDp) +
            emojiPaint.measureText(ToolbarGreeting.Emoji)
        if (width <= available || width <= 0f) return baseSize
        return baseSize * available / width
    }

    /**
     * B1 cream blended with the theme accent so it sits with the icons instead
     * of glowing over them; on a light toolbar the blend turns deep instead.
     */
    private fun greetingColor(): Int {
        val background = theme.toolbarSurfaceColor
        val luminance = (0.299 * Color.red(background) +
            0.587 * Color.green(background) +
            0.114 * Color.blue(background)) / 255.0
        return if (luminance < 0.5) {
            blend(blend(Cream, theme.accentColor, 0.35f), theme.labelColor, 0.25f)
        } else {
            blend(blend(DeepCream, theme.accentColor, 0.30f), theme.labelColor, 0.35f)
        }
    }

    private fun blend(from: Int, to: Int, fraction: Float): Int {
        fun channel(a: Int, b: Int) = (a + (b - a) * fraction).toInt().coerceIn(0, 255)
        return Color.rgb(
            channel(Color.red(from), Color.red(to)),
            channel(Color.green(from), Color.green(to)),
            channel(Color.blue(from), Color.blue(to)),
        )
    }

    private companion object {
        const val FadeMillis = 180f
        const val BaseTextSizeSp = 19f
        const val MinTextSizeSp = 13f
        const val AbsoluteMinRatio = 0.72f
        const val MaxBaseHeightRatio = 0.58f
        const val HeightStretch = 1.48f
        const val EmojiSizeRatio = 0.92f
        const val EmojiGapDp = 5f
        const val HorizontalInsetDp = 6f
        const val GreetingAlpha = 0.88f
        const val UnderlineAlpha = 0.38f
        const val UnderlineWidthDp = 0.8f
        val Cream: Int = Color.rgb(0xF3, 0xE5, 0xC3)
        val DeepCream: Int = Color.rgb(0x7A, 0x5A, 0x2E)
    }
}
