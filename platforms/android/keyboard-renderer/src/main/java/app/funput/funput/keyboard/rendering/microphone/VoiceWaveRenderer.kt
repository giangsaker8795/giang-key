package app.funput.funput.keyboard.rendering.microphone

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.SystemClock
import android.text.TextPaint
import android.text.TextUtils
import app.funput.funput.keyboard.layout.KeyBounds
import app.funput.funput.keyboard.layout.ResolvedSuggestionBar
import app.funput.funput.keyboard.rendering.RenderMetrics
import app.funput.funput.keyboard.utility.KeyboardVoiceWaveState
import app.funput.funput.theme.KeyboardTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * Mẫu B AI hologram voice control drawn directly on the toolbar row — no separate
 * strip, no dark bar, no overlay: the keyboard background shows through exactly as
 * it does under the toolbar icons. Idle, the microphone is the small hologram icon
 * (see MicrophoneKeyIconRenderer), the same size as the other toolbar keys.
 * Engaging slides that same mic gradually to the centre of the row while it grows
 * into the double segmented ring; white/blue wave bars spread to both sides with
 * heights from the real recognizer level, ✕ sits flush left and ✓ flush right
 * (ToolbarGeometry places the touch targets there). Disengaging shrinks and slides
 * it back into its idle slot and the toolbar icons return.
 */
internal class VoiceWaveRenderer(private val metrics: RenderMetrics) {
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG)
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

    /** 0 = mic idle in its slot, 1 = hologram centred and full size. */
    private var progress = 0f
    private var smoothedLevel = 0f
    private var phase = 0f
    private var lastFrameMs = 0L

    // Where the idle mic sits, captured while retracted, so engaging can slide the
    // hologram out of that exact spot and retracting can slide it back.
    private var idleCenterX = Float.NaN
    private var idleCenterY = Float.NaN
    private var idleRadius = 0f
    // Engaged ✕/✓ slots, kept through the retract so the glyphs fade in place
    // instead of jumping to their idle toolbar positions mid-animation.
    private var engagedCross: KeyBounds? = null
    private var engagedCheck: KeyBounds? = null

    /** Eased reveal shared by the hologram, the fading icons and ✕/✓. */
    val reveal: Float get() = progress * progress * (3f - 2f * progress)

    /** True while the surface must keep redrawing for the hologram. */
    val needsFrame: Boolean get() = state.engaged || progress > 0f

    fun updateTheme(theme: KeyboardTheme) { this.theme = theme }

    fun reset() {
        state = KeyboardVoiceWaveState()
        progress = 0f
        smoothedLevel = 0f
        lastFrameMs = 0L
        engagedCross = null
        engagedCheck = null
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
        // rc77: punchier attack, quicker decay — the wave snaps with each
        // syllable instead of floating (Giảng: sóng mạnh mẽ hơn).
        val rate = if (target > smoothedLevel) dt / 40f else dt / 170f
        smoothedLevel += (target - smoothedLevel) * rate.coerceIn(0f, 1f)
        phase += dt / 1400f * (2f * PI.toFloat())
        if (phase > 2f * PI.toFloat()) phase -= 2f * PI.toFloat()
    }

    fun draw(canvas: Canvas, bar: ResolvedSuggestionBar) {
        val theme = theme ?: return
        if (!state.engaged && progress <= 0f) {
            // Remember the idle slot for the next engage slide.
            bar.microphoneKey?.bounds?.let { mic ->
                idleCenterX = mic.centerX
                idleCenterY = mic.centerY
                idleRadius = minOf(mic.width, mic.height) * IdleRadiusFraction
            }
            engagedCross = null
            engagedCheck = null
            return
        }
        if (state.engaged) {
            engagedCross = bar.clipboardKey?.bounds
            engagedCheck = bar.emojiKey?.bounds
        }
        val crossSlot = engagedCross ?: bar.clipboardKey?.bounds
            ?: KeyBounds(bar.bounds.left, bar.bounds.top,
                bar.bounds.left + bar.bounds.height, bar.bounds.bottom)
        val checkSlot = engagedCheck ?: bar.emojiKey?.bounds ?: bar.menuKey?.bounds
            ?: KeyBounds(bar.bounds.right - bar.bounds.height, bar.bounds.top,
                bar.bounds.right, bar.bounds.bottom)
        val centerY = bar.bounds.centerY
        val targetX = bar.bounds.centerX
        val startX = if (idleCenterX.isNaN()) targetX else idleCenterX
        val centerX = startX + (targetX - startX) * reveal
        val fullRadius = bar.bounds.height * FullRadiusFraction
        val startRadius = if (idleRadius > 0f) idleRadius else fullRadius * 0.6f
        val radius = startRadius + (fullRadius - startRadius) * reveal

        drawWaveBars(canvas, bar, centerX, centerY, radius, crossSlot.right, checkSlot.left)
        drawHologram(canvas, centerX, centerY, radius)
        drawGlyph(canvas, crossSlot, check = false,
            color = theme.labelColor, alpha = reveal)
        drawGlyph(canvas, checkSlot, check = true, color = accent(),
            alpha = reveal * if (state.primaryEnabled) 1f else 0.35f)
        state.errorMessage?.let { drawError(canvas, bar, it, theme) }
    }

    /** White/blue bars spreading both ways from the ring, fading with distance. */
    private fun drawWaveBars(
        canvas: Canvas, bar: ResolvedSuggestionBar,
        centerX: Float, centerY: Float, radius: Float,
        leftLimit: Float, rightLimit: Float,
    ) {
        if (reveal <= 0f) return
        // rc77: taller, thicker, denser bars filling the toolbar row.
        val maxHalf = bar.bounds.height * 0.48f
        val step = metrics.dp(4.5f)
        barPaint.strokeWidth = metrics.dp(2.9f)
        for (side in intArrayOf(-1, 1)) {
            val limit = if (side < 0) leftLimit + metrics.dp(4f) else rightLimit - metrics.dp(4f)
            var distance = radius + metrics.dp(7f)
            var index = 0
            while (true) {
                val x = centerX + side * distance
                if (side < 0 && x < limit) break
                if (side > 0 && x > limit) break
                // Bars only exist as far as the reveal has spread from the ring.
                val spread = (distance - radius) / (bar.bounds.width / 2f)
                if (spread > reveal) break
                val envelope = (1f - spread * 0.45f).coerceIn(0.35f, 1f)
                val wave = 0.5f + 0.5f * sin(phase * 3.4f - index * 0.85f)
                val level = 0.10f + 0.90f * smoothedLevel.pow(0.6f)
                val half = maxHalf * envelope * level * (0.45f + 0.55f * wave)
                val fade = (1f - spread * 0.7f).coerceIn(0f, 1f)
                // Brighter/whiter as the real voice gets louder.
                val heat = (0.25f + 0.65f * smoothedLevel).coerceIn(0f, 1f)
                barPaint.color = if (index % 3 == 0) WaveWhite
                    else blend(accent(), Color.WHITE, heat)
                // Soft glow underlay, then the crisp bar on top.
                barPaint.strokeWidth = metrics.dp(5.5f)
                barPaint.alpha = (reveal * fade * (40f + 90f * smoothedLevel)).toInt()
                canvas.drawLine(x, centerY - half, x, centerY + half, barPaint)
                barPaint.strokeWidth = metrics.dp(2.9f)
                barPaint.alpha = (reveal * fade * 255f).toInt()
                canvas.drawLine(x, centerY - half, x, centerY + half, barPaint)
                distance += step
                index++
            }
        }
    }

    /** Double segmented ring + dotted ring + glowing core + mic glyph. */
    private fun drawHologram(canvas: Canvas, centerX: Float, centerY: Float, rawRadius: Float) {
        if (rawRadius <= 0f) return
        // rc77: ring pulses with the real voice level.
        val radius = rawRadius * (1f + 0.07f * smoothedLevel)
        // Soft halo behind the ring, brighter when speaking loudly.
        corePaint.shader = RadialGradient(
            centerX, centerY, radius * 1.55f,
            intArrayOf(withAlpha(accent(), (90 + 110 * smoothedLevel).toInt()),
                Color.TRANSPARENT), null, Shader.TileMode.CLAMP,
        )
        corePaint.alpha = (reveal * 255).toInt()
        canvas.drawCircle(centerX, centerY, radius * 1.55f, corePaint)
        corePaint.shader = null

        // Outer segmented ring, slowly rotating.
        drawSegments(
            canvas, centerX, centerY, radius,
            segments = OuterSegments, litFraction = 1f,
            rotation = phase * 0.35f, stroke = metrics.dp(2.4f),
            litColor = accent(), dimColor = blend(accent(), Color.WHITE, 0.55f), alpha = reveal,
        )
        // Dotted ring between the two segmented rings.
        ringPaint.color = WaveWhite
        ringPaint.alpha = (reveal * 170f).toInt()
        ringPaint.strokeWidth = metrics.dp(1.6f)
        for (dot in 0 until Dots) {
            val angle = phase * -0.2f + dot * 2f * PI.toFloat() / Dots
            val r = radius * 0.82f
            canvas.drawPoint(centerX + cos(angle) * r, centerY + sin(angle) * r, ringPaint)
        }
        // Inner segmented ring: segments light up with the real voice level.
        val lit = 0.18f + 0.82f * smoothedLevel
        drawSegments(
            canvas, centerX, centerY, radius * 0.68f,
            segments = InnerSegments, litFraction = lit,
            rotation = -PI.toFloat() / 2f, stroke = metrics.dp(3f),
            litColor = WaveWhite, dimColor = blend(accent(), Color.WHITE, 0.55f), alpha = reveal,
        )
        // Glowing core.
        corePaint.shader = RadialGradient(
            centerX, centerY, radius * 0.52f,
            intArrayOf(blend(accent(), Color.WHITE, 0.85f), blend(accent(), Color.WHITE, 0.45f)), null, Shader.TileMode.CLAMP,
        )
        corePaint.alpha = 255
        canvas.drawCircle(centerX, centerY, radius * 0.52f, corePaint)
        corePaint.shader = null
        drawMicGlyph(canvas, centerX, centerY, radius * 0.52f)
    }

    private fun drawSegments(
        canvas: Canvas, centerX: Float, centerY: Float, radius: Float,
        segments: Int, litFraction: Float, rotation: Float, stroke: Float,
        litColor: Int, dimColor: Int, alpha: Float,
    ) {
        ringPaint.strokeWidth = stroke
        val sweep = 360f / segments
        rect.set(centerX - radius, centerY - radius, centerX + radius, centerY + radius)
        val litCount = (segments * litFraction).toInt()
        for (segment in 0 until segments) {
            val litSegment = segment < litCount
            ringPaint.color = if (litSegment) litColor else dimColor
            ringPaint.alpha = (alpha * if (litSegment) 255f else 110f).toInt()
            val start = Math.toDegrees(rotation.toDouble()).toFloat() + segment * sweep
            canvas.drawArc(rect, start, sweep * 0.62f, false, ringPaint)
        }
    }

    private fun drawMicGlyph(canvas: Canvas, centerX: Float, centerY: Float, coreRadius: Float) {
        glyphPaint.color = blend(accent(), Color.BLACK, 0.35f)
        glyphPaint.alpha = 255
        glyphPaint.strokeWidth = coreRadius * 0.16f
        val unit = coreRadius * 0.62f
        rect.set(centerX - unit * 0.38f, centerY - unit, centerX + unit * 0.38f, centerY + unit * 0.3f)
        canvas.drawRoundRect(rect, unit * 0.38f, unit * 0.38f, glyphPaint)
        rect.set(centerX - unit * 0.7f, centerY - unit * 0.35f, centerX + unit * 0.7f, centerY + unit * 0.7f)
        canvas.drawArc(rect, 0f, 180f, false, glyphPaint)
        canvas.drawLine(centerX, centerY + unit * 0.7f, centerX, centerY + unit * 1.05f, glyphPaint)
        canvas.drawLine(
            centerX - unit * 0.4f, centerY + unit * 1.05f,
            centerX + unit * 0.4f, centerY + unit * 1.05f, glyphPaint,
        )
    }

    private fun drawGlyph(canvas: Canvas, slot: KeyBounds, check: Boolean, color: Int, alpha: Float) {
        if (alpha <= 0f) return
        // Glass disc behind ✕/✓, like the demo's glowing buttons.
        corePaint.shader = null
        corePaint.color = accent()
        corePaint.alpha = (alpha.coerceIn(0f, 1f) * 90f).toInt()
        val discRadius = minOf(slot.width, slot.height) * 0.34f
        canvas.drawCircle(slot.centerX, slot.centerY, discRadius, corePaint)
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
        canvas: Canvas, bar: ResolvedSuggestionBar, message: String, theme: KeyboardTheme,
    ) {
        if (reveal < 0.6f) return
        textPaint.textSize = metrics.sp(13f)
        textPaint.color = theme.labelColor
        textPaint.alpha = (reveal * 255).toInt()
        val available = bar.bounds.width * 0.62f
        if (available <= 0f) return
        val label = TextUtils.ellipsize(message, textPaint, available,
            TextUtils.TruncateAt.END).toString()
        val textWidth = textPaint.measureText(label)
        val centerX = bar.bounds.centerX
        val centerY = bar.bounds.centerY
        val pillHeight = metrics.dp(24f)
        rect.set(centerX - textWidth / 2f - metrics.dp(12f), centerY - pillHeight / 2f,
            centerX + textWidth / 2f + metrics.dp(12f), centerY + pillHeight / 2f)
        pillPaint.color = theme.backgroundEndColor
        pillPaint.alpha = (0.85f * reveal * 255).toInt()
        canvas.drawRoundRect(rect, pillHeight / 2f, pillHeight / 2f, pillPaint)
        val metricsFm = textPaint.fontMetrics
        canvas.drawText(label, centerX, centerY - (metricsFm.ascent + metricsFm.descent) / 2f, textPaint)
    }

    /** Theme accent drives the hologram so mic B matches the chosen theme. */
    private fun accent(): Int = theme?.accentColor?.takeIf { it != 0 } ?: RingBlue

    private companion object {
        const val SlideDurationMs = 420f
        const val OuterSegments = 28
        const val InnerSegments = 20
        const val Dots = 36
        const val IdleRadiusFraction = 0.33f
        const val FullRadiusFraction = 0.47f
        val RingBlue: Int = Color.rgb(66, 165, 245)
        val WaveWhite: Int = Color.rgb(255, 255, 255)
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

private fun withAlpha(color: Int, alpha: Int): Int =
    (alpha.coerceIn(0, 255) shl 24) or (color and 0x00FFFFFF)
