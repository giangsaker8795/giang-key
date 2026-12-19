package app.funput.funput.keyboard.rendering

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import app.funput.funput.keyboard.layout.ResolvedKey
import app.funput.funput.theme.KeyboardTheme
import kotlin.math.min

/** Pencil diagonal, same stroke/size/colour language as the clipboard icon (Graphite AI). */
internal class EditKeyIconRenderer(private val metrics: RenderMetrics) {
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()

    fun updateTheme(theme: KeyboardTheme) {
        stroke.color = theme.specialLabelColor
        stroke.strokeWidth = metrics.dp(1.7f)
    }

    fun draw(canvas: Canvas, key: ResolvedKey) {
        val size = min(
            min(key.bounds.width, key.bounds.height) * IconSizeRatio,
            metrics.dp(MaxIconHeightDp),
        )
        val cx = key.bounds.centerX
        val cy = key.bounds.centerY
        val half = size / 2f
        val tipX = cx - half * 0.85f
        val tipY = cy + half * 0.85f
        val topX = cx + half * 0.55f
        val topY = cy - half * 0.85f
        val w = size * 0.30f
        path.reset()
        // Pencil body: tip -> lower edge -> cap -> upper edge -> tip.
        path.moveTo(tipX, tipY)
        path.lineTo(topX - w * 0.35f, topY + w)
        path.lineTo(topX + w * 0.65f, topY)
        path.lineTo(tipX + w, tipY - w * 0.35f)
        path.close()
        canvas.drawPath(path, stroke)
        // Cap line near the top.
        canvas.drawLine(
            topX - w * 0.05f, topY + w * 0.72f,
            topX + w * 0.95f, topY - w * 0.28f,
            stroke,
        )
    }

    private companion object {
        const val IconSizeRatio = 0.42f
        const val MaxIconHeightDp = 19f
    }
}
