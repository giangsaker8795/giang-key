package app.funput.funput.keyboard.rendering

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import app.funput.funput.keyboard.layout.ResolvedKey
import app.funput.funput.keyboard.model.KeyboardLanguage
import app.funput.funput.keyboard.model.SpacebarLogo
import app.funput.funput.theme.KeyboardTheme
import kotlin.math.min

/** Draws the chosen spacebar logo and the bidirectional swipe affordances inside Spacebar. */
internal class SpacebarContentRenderer(private val metrics: RenderMetrics) {
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val chevronPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val chevronPath = Path()
    private val fontMetrics = Paint.FontMetrics()

    fun draw(
        canvas: Canvas,
        key: ResolvedKey,
        theme: KeyboardTheme,
        language: KeyboardLanguage,
        customLabel: String? = null,
        logo: SpacebarLogo = SpacebarLogo.Default,
        customLogoText: String = "",
    ) {
        val centerX = key.bounds.centerX
        val centerY = key.bounds.centerY
        // A panel-search label replaces the logo outright and drops the chevrons with it:
        // there is no language swipe to advertise while searching a panel.
        val label = customLabel ?: logo.labelFor(language, customLogoText)
        if (label != null) {
            val isMark = customLabel == null && logo == SpacebarLogo.G
            labelPaint.color = if (isMark) theme.accentColor else theme.secondaryLabelColor
            labelPaint.textSize = metrics.labelSp(if (isMark) MarkSizeSp else LabelSizeSp, theme)
            labelPaint.typeface = KeyLabelTypography.specialTypeface(theme)
            // Keep the centred text clear of the chevrons even on a narrow spacebar.
            labelPaint.shrinkToFit(label, key.bounds.width - metrics.dp(ChevronClearanceDp))
            labelPaint.getFontMetrics(fontMetrics)
            val baseline = centerY - (fontMetrics.ascent + fontMetrics.descent) / 2f
            canvas.drawText(label, centerX, baseline, labelPaint)
        }

        if (customLabel != null) return

        chevronPaint.color = (theme.secondaryLabelColor and 0x00FFFFFF) or ChevronAlpha
        val offset = min(key.bounds.width * 0.34f, metrics.dp(MaxChevronOffsetDp))
        val height = min(key.bounds.height * 0.22f, metrics.dp(MaxChevronHeightDp))
        drawFilledChevron(canvas, centerX - offset, centerY, height, pointsLeft = true)
        drawFilledChevron(canvas, centerX + offset, centerY, height, pointsLeft = false)
    }

    private fun drawFilledChevron(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        height: Float,
        pointsLeft: Boolean,
    ) {
        val halfHeight = height * 0.5f
        val width = height * ChevronWidthRatio
        val tipX = centerX + if (pointsLeft) -width * 0.5f else width * 0.5f
        val baseX = centerX + if (pointsLeft) width * 0.5f else -width * 0.5f
        chevronPath.reset()
        chevronPath.moveTo(tipX, centerY)
        chevronPath.lineTo(baseX, centerY - halfHeight)
        chevronPath.lineTo(baseX, centerY + halfHeight)
        chevronPath.close()
        canvas.drawPath(chevronPath, chevronPaint)
    }

    private companion object {
        const val LabelSizeSp = 12f
        const val MarkSizeSp = 17f
        const val ChevronClearanceDp = 96f
        const val MaxChevronOffsetDp = 68f
        const val MaxChevronHeightDp = 7f
        const val ChevronWidthRatio = 0.62f
        const val ChevronAlpha = 0x99000000.toInt()
    }
}
