package app.funput.funput.keyboard.rendering

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import app.funput.funput.keyboard.layout.ResolvedKey
import app.funput.funput.theme.KeyboardTheme
import kotlin.math.min

/**
 * Edit toolbar icon chosen by Giang (2026-12-19, demo icon 1 · Con trỏ): an
 * I-beam text cursor with small left/right arrows, replacing the pencil.
 * Same stroke/size/colour language as the clipboard icon (Graphite AI).
 */
internal class EditKeyIconRenderer(private val metrics: RenderMetrics) {
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()

    fun updateTheme(theme: KeyboardTheme) {
        stroke.color = theme.specialLabelColor
        stroke.strokeWidth = metrics.dp(1.8f)
    }

    fun draw(canvas: Canvas, key: ResolvedKey) {
        val size = min(
            min(key.bounds.width, key.bounds.height) * IconSizeRatio,
            metrics.dp(MaxIconHeightDp),
        )
        val cx = key.bounds.centerX
        val cy = key.bounds.centerY
        val half = size / 2f
        val top = cy - half * 0.88f
        val bottom = cy + half * 0.88f
        val bar = half * 0.34f
        // I-beam: top bar, stem, bottom bar.
        canvas.drawLine(cx - bar, top, cx + bar, top, stroke)
        canvas.drawLine(cx, top, cx, bottom, stroke)
        canvas.drawLine(cx - bar, bottom, cx + bar, bottom, stroke)
        // Side arrows pointing outward from the cursor.
        val tip = half * 0.98f
        val base = half * 0.58f
        val wing = half * 0.30f
        path.reset()
        path.moveTo(cx - tip, cy)
        path.lineTo(cx - base, cy - wing)
        path.lineTo(cx - base, cy + wing)
        path.close()
        canvas.drawPath(path, stroke)
        path.reset()
        path.moveTo(cx + tip, cy)
        path.lineTo(cx + base, cy - wing)
        path.lineTo(cx + base, cy + wing)
        path.close()
        canvas.drawPath(path, stroke)
    }

    private companion object {
        const val IconSizeRatio = 0.46f
        const val MaxIconHeightDp = 20f
    }
}
