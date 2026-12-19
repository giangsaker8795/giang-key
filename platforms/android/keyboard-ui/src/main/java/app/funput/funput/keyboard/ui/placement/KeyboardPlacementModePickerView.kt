package app.funput.funput.keyboard.ui.placement

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import app.funput.funput.keyboard.placement.KeyboardPlacementMode
import app.funput.funput.keyboard.ui.R
import app.funput.funput.keyboard.ui.panel.KeyboardPanelPalette
import app.funput.funput.theme.KeyboardTheme
import kotlin.math.roundToInt

/**
 * Liquid Glass mode chooser shown by the toolbar placement action.
 *
 * Approved demo (Giang, 2026-12-20): a bottom glass card with a 2x2 grid
 * (Thường / Trên cao / Một tay / Huỷ). In every cell the circular icon and
 * the two text lines share one horizontal row, the two lines together are
 * exactly the icon height, and the selected check sits on the title line.
 * Every colour comes from the panel palette, so Graphite/Aurora/Carbon stay
 * in sync with the keyboard behind it and no cell is clipped.
 */
internal class KeyboardPlacementModePickerView(context: Context) : FrameLayout(context) {
    private val density = resources.displayMetrics.density
    private val handle = View(context)
    private val title = TextView(context).apply {
        text = resources.getString(R.string.placement_choose_mode)
        textSize = 19f
        typeface = Typeface.DEFAULT_BOLD
    }
    private val subtitle = TextView(context).apply {
        text = resources.getString(R.string.placement_choose_mode_subtitle)
        textSize = 12f
    }
    private val choices = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val card = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        elevation = dp(10).toFloat()
        setPadding(dp(14), dp(8), dp(14), dp(10))
        addView(handle, LinearLayout.LayoutParams(dp(42), dp(4)).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            bottomMargin = dp(8)
        })
        addView(title, matchWrap())
        addView(subtitle, matchWrap().apply { topMargin = dp(1); bottomMargin = dp(10) })
        addView(choices, matchWrap())
    }
    private val rows = KeyboardPlacementMode.entries.associateWith(::createModeRow)
    private val cancelRow = createChoiceRow(
        iconText = "×",
        titleText = resources.getString(R.string.placement_cancel),
        descriptionText = resources.getString(R.string.placement_cancel_description),
    ) { onCancel() }
    private var selected = KeyboardPlacementMode.STANDARD
    private var palette: KeyboardPanelPalette? = null

    var onModeSelected: (KeyboardPlacementMode) -> Unit = {}
    var onCancel: () -> Unit = {}

    init {
        isClickable = true
        setBackgroundColor(Color.argb(110, 0, 0, 0))
        val cells = rows.values.toList() + cancelRow
        cells.chunked(2).forEachIndexed { rowIndex, pair ->
            val gridRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            pair.forEachIndexed { columnIndex, cell ->
                gridRow.addView(cell.root, LinearLayout.LayoutParams(0, dp(58), 1f).apply {
                    if (columnIndex == 0) marginEnd = dp(8)
                })
            }
            choices.addView(gridRow, matchWrap().apply {
                if (rowIndex == 0) bottomMargin = dp(8)
            })
        }
        addView(card, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM).apply {
            marginStart = dp(10)
            marginEnd = dp(10)
            bottomMargin = dp(8)
        })
        visibility = View.GONE
        applyColors()
    }

    fun render(mode: KeyboardPlacementMode) {
        selected = mode
        rows.forEach { (item, row) -> row.root.isSelected = item == selected }
        applyColors()
    }

    fun updateTheme(theme: KeyboardTheme) {
        palette = KeyboardPanelPalette.from(theme)
        applyColors()
    }

    private class ModeRow(
        val root: LinearLayout,
        val icon: TextView,
        val title: TextView,
        val description: TextView,
        val check: TextView,
    )

    private fun createModeRow(mode: KeyboardPlacementMode): ModeRow =
        createChoiceRow(
            iconText = mode.icon(),
            titleText = resources.getString(mode.labelRes()),
            descriptionText = resources.getString(mode.descriptionRes()),
        ) { onModeSelected(mode) }

    private fun createChoiceRow(
        iconText: String,
        titleText: String,
        descriptionText: String,
        onClick: () -> Unit,
    ): ModeRow {
        val icon = TextView(context).apply {
            text = iconText
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            includeFontPadding = false
        }
        val check = TextView(context).apply {
            text = "✓"
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            includeFontPadding = false
            visibility = View.INVISIBLE
        }
        val title = TextView(context).apply {
            text = titleText
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            includeFontPadding = false
            maxLines = 1
        }
        val titleRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(title, LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
            addView(check, LinearLayout.LayoutParams(dp(18), dp(18)))
        }
        val description = TextView(context).apply {
            text = descriptionText
            textSize = 10.5f
            includeFontPadding = false
            maxLines = 1
        }
        // Icon and the two text lines share one horizontal row; the text
        // block is exactly the 40dp icon height, centred beside it.
        val texts = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            addView(titleRow, matchWrap())
            addView(description, matchWrap().apply { topMargin = dp(3) })
        }
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(9), dp(9), dp(9), dp(9))
            isClickable = true
            isFocusable = true
            contentDescription = titleText
            addView(icon, LinearLayout.LayoutParams(dp(40), dp(40)))
            addView(texts, LinearLayout.LayoutParams(0, dp(40), 1f).apply {
                marginStart = dp(9)
            })
            setOnClickListener { onClick() }
        }
        return ModeRow(root, icon, title, description, check)
    }

    private fun applyColors() {
        val colors = palette
        val background = colors?.backgroundEnd ?: Color.rgb(24, 30, 38)
        val label = colors?.label ?: Color.WHITE
        val secondary = colors?.secondaryLabel ?: Color.LTGRAY
        val accent = colors?.accent ?: AdjustmentBlue
        val accentLabel = colors?.accentLabel ?: Color.WHITE
        val rowSurface = colors?.searchSurface ?: Color.argb(36, 255, 255, 255)
        val selectedSurface = colors?.buttonSurface ?: Color.argb(64, 56, 189, 248)
        val divider = colors?.divider ?: Color.argb(64, 255, 255, 255)

        card.background = glass(background, 26, accent.withAlpha(0.45f), 1f)
        handle.background = rounded(label.withAlpha(0.35f), 2)
        title.setTextColor(label)
        subtitle.setTextColor(secondary)
        cancelRow.root.background = glass(rowSurface, 18, divider, 1f)
        cancelRow.icon.background = circle(label.withAlpha(0.14f))
        cancelRow.icon.setTextColor(label)
        cancelRow.title.setTextColor(label)
        cancelRow.description.setTextColor(secondary)
        cancelRow.check.visibility = View.INVISIBLE

        rows.forEach { (mode, row) ->
            val active = mode == selected
            row.root.background = glass(
                if (active) selectedSurface else rowSurface,
                18,
                if (active) accent else divider,
                if (active) 1.5f else 1f,
            )
            row.icon.background = circle(if (active) accent else label.withAlpha(0.14f))
            row.icon.setTextColor(if (active) accentLabel else label)
            row.title.setTextColor(label)
            row.description.setTextColor(secondary)
            row.check.visibility = if (active) View.VISIBLE else View.INVISIBLE
            row.check.background = null
            row.check.setTextColor(accent)
        }
    }

    private fun KeyboardPlacementMode.labelRes() = when (this) {
        KeyboardPlacementMode.STANDARD -> R.string.placement_standard
        KeyboardPlacementMode.ELEVATED -> R.string.placement_elevated
        KeyboardPlacementMode.ONE_HANDED -> R.string.placement_one_handed
    }

    private fun KeyboardPlacementMode.descriptionRes() = when (this) {
        KeyboardPlacementMode.STANDARD -> R.string.placement_standard_description
        KeyboardPlacementMode.ELEVATED -> R.string.placement_elevated_description
        KeyboardPlacementMode.ONE_HANDED -> R.string.placement_one_handed_description
    }

    private fun KeyboardPlacementMode.icon() = when (this) {
        KeyboardPlacementMode.STANDARD -> "▦"
        KeyboardPlacementMode.ELEVATED -> "↑"
        KeyboardPlacementMode.ONE_HANDED -> "◧"
    }

    private fun glass(color: Int, radiusDp: Int, strokeColor: Int, strokeDp: Float) =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(radiusDp).toFloat()
            setColor(color)
            setStroke(dp(strokeDp).coerceAtLeast(1), strokeColor)
        }

    private fun rounded(color: Int, radiusDp: Int) = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dp(radiusDp).toFloat()
        setColor(color)
    }

    private fun circle(color: Int) = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(color)
    }

    private fun Int.withAlpha(fraction: Float): Int {
        val alpha = ((this ushr 24) * fraction).roundToInt().coerceIn(0, 255)
        return (this and 0x00FFFFFF) or (alpha shl 24)
    }

    private fun matchWrap() = LinearLayout.LayoutParams(
        LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT,
    )

    private fun dp(value: Int) = (value * density).roundToInt()
    private fun dp(value: Float) = (value * density).roundToInt()

    private companion object { const val AdjustmentBlue = -0xF28701 }
}
