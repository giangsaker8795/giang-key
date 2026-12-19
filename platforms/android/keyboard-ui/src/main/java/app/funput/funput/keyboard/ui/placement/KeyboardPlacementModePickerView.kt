package app.funput.funput.keyboard.ui.placement

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.Button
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
 * Approved demo (Giang, 2026-12-19): a bottom glass card, one full-width row per
 * mode with a circular icon, title and description; the selected row carries an
 * accent border and a filled ✓ badge, and Huỷ is its own quiet row underneath.
 * Every colour comes from the panel palette, so Graphite/Aurora/Carbon stay in
 * sync with the keyboard behind it. Height budget: card padding 18 + handle 12
 * + title/subtitle about 42 + 3 rows of 54 with 7 gaps (183) + cancel 42
 * + bottom margin 8 = about 305dp, inside the roughly 324dp keyboard frame,
 * so no row is clipped or pushed below the frame (Giang screenshot rc69).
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
    private val cancel = Button(context).apply {
        text = resources.getString(R.string.placement_cancel)
        isAllCaps = false
        textSize = 15f
        typeface = Typeface.DEFAULT_BOLD
        setOnClickListener { onCancel() }
    }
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
        addView(cancel, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, dp(42)).apply {
            topMargin = dp(2)
        })
    }
    private val rows = KeyboardPlacementMode.entries.associateWith(::createModeRow)
    private var selected = KeyboardPlacementMode.STANDARD
    private var palette: KeyboardPanelPalette? = null

    var onModeSelected: (KeyboardPlacementMode) -> Unit = {}
    var onCancel: () -> Unit = {}

    init {
        isClickable = true
        setBackgroundColor(Color.argb(110, 0, 0, 0))
        rows.values.forEach { row ->
            choices.addView(row.root, LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, dp(54),
            ).apply { bottomMargin = dp(7) })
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

    private fun createModeRow(mode: KeyboardPlacementMode): ModeRow {
        val icon = TextView(context).apply {
            text = mode.icon()
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            includeFontPadding = false
        }
        val title = TextView(context).apply {
            text = resources.getString(mode.labelRes())
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
        }
        val description = TextView(context).apply {
            text = resources.getString(mode.descriptionRes())
            textSize = 11.5f
        }
        val texts = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            addView(title, matchWrap())
            addView(description, matchWrap().apply { topMargin = dp(2) })
        }
        val check = TextView(context).apply {
            text = "✓"
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            includeFontPadding = false
        }
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(7), dp(12), dp(7))
            isClickable = true
            isFocusable = true
            contentDescription = resources.getString(mode.labelRes())
            addView(icon, LinearLayout.LayoutParams(dp(38), dp(38)))
            addView(texts, LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(12)
                marginEnd = dp(10)
            })
            addView(check, LinearLayout.LayoutParams(dp(26), dp(26)))
            setOnClickListener { onModeSelected(mode) }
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
        cancel.setTextColor(accent)
        cancel.background = glass(rowSurface, 16, divider, 1f)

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
            row.check.background = circle(accent)
            row.check.setTextColor(accentLabel)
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
