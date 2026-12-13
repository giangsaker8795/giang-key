package org.fcitx.fcitx5.android.input.voice

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View
import kotlin.math.abs
import kotlin.math.sin

class GiangVoiceWaveView(ctx: Context) : View(ctx) {
    val paintPink = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 5f }
    val paintBlue = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 4f }
    val paintGold = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f }
    @Volatile private var levelValue: Float = 0f
    var level: Float
        get() = levelValue
        set(value) { levelValue = value.coerceIn(0f, 1f) }
    private var phase = 0f
    private val tick = object : Runnable {
        override fun run() { phase += 0.22f; invalidate(); postDelayed(this, 33L) }
    }
    override fun onAttachedToWindow() { super.onAttachedToWindow(); post(tick) }
    override fun onDetachedFromWindow() { removeCallbacks(tick); super.onDetachedFromWindow() }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val midY = height / 2f
        val amp = (height * 0.14f) + (level.coerceIn(0f, 1f) * height * 0.34f)
        drawWave(canvas, midY, amp, paintPink, 0.018f, 0f)
        drawWave(canvas, midY, amp * 0.72f, paintBlue, 0.028f, 1.7f)
        drawWave(canvas, midY, amp * 0.45f, paintGold, 0.042f, 3.1f)
    }
    private fun drawWave(canvas: Canvas, midY: Float, amp: Float, paint: Paint, freq: Float, off: Float) {
        val path = android.graphics.Path()
        var x = 0f
        while (x <= width.toFloat()) {
            val y = midY + sin(x * freq + phase + off) * amp * (0.35f + 0.65f * abs(sin(x * 0.004f + phase * 0.3f)))
            if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
            x += 6f
        }
        canvas.drawPath(path, paint)
    }
    fun updateLevel(v: Float) { level = v.coerceIn(0f, 1f) }
}
