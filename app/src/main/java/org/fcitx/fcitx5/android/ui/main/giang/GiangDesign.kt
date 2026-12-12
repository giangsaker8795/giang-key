/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 */
package org.fcitx.fcitx5.android.ui.main.giang

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.appcompat.content.res.AppCompatResources
import androidx.appcompat.widget.AppCompatButton
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.view.ViewCompat
import org.fcitx.fcitx5.android.R

/** Android Views thuần; không yêu cầu theme Material hay thêm thư viện. */
class GiangDesign(val context: Context) {
    val dark = GiangPreferences.isDark(context.resources.configuration)
    val forest = Color.rgb(0x12, 0x29, 0x1E)
    val gold = Color.rgb(0xC9, 0xA2, 0x27)
    val cream = Color.rgb(0xF3, 0xEA, 0xD2)
    val background = if (dark) forest else Color.rgb(0xF7, 0xF1, 0xE3)
    val surface = if (dark) Color.rgb(0x1E, 0x46, 0x34) else Color.rgb(0xFF, 0xFD, 0xF6)
    val border = if (dark) Color.rgb(0x2E, 0x5A, 0x40) else Color.rgb(0xE3, 0xD5, 0xB8)
    val ink = if (dark) cream else Color.rgb(0x1E, 0x46, 0x34)
    val muted = if (dark) Color.rgb(0xD4, 0xD2, 0xB8) else Color.rgb(0x4D, 0x64, 0x50)
    val accent = if (dark) gold else ink
    val controlTint = ColorStateList(
        arrayOf(intArrayOf(-android.R.attr.state_enabled), intArrayOf(android.R.attr.state_checked), intArrayOf()),
        intArrayOf(muted, accent, muted)
    )

    fun dp(value: Int): Int = (value * context.resources.displayMetrics.density + 0.5f).toInt()

    fun shape(fill: Int, radius: Int = 18, stroke: Int? = null) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(radius).toFloat()
        stroke?.let { setStroke(dp(1), it) }
    }

    private fun ripple() = RippleDrawable(
        ColorStateList.valueOf(if (dark) 0x28C9A227 else 0x181E4634),
        shape(Color.TRANSPARENT, 12), shape(Color.WHITE, 12)
    )

    fun column() = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

    fun text(@StringRes label: Int, size: Float = 14f, color: Int = ink, serif: Boolean = false): AppCompatTextView =
        text(context.getString(label), size, color, serif)

    fun text(value: String, size: Float = 14f, color: Int = ink, serif: Boolean = false) =
        AppCompatTextView(context).apply {
            text = value
            textSize = size
            setTextColor(color)
            typeface = Typeface.create(if (serif) "serif" else "sans-serif", Typeface.NORMAL)
            setLineSpacing(dp(2).toFloat(), 1.08f)
        }

    fun icon(@DrawableRes drawable: Int, color: Int = accent) = ImageView(context).apply {
        setImageDrawable(AppCompatResources.getDrawable(context, drawable))
        imageTintList = ColorStateList.valueOf(color)
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun card(parent: LinearLayout, @DrawableRes drawable: Int, @StringRes title: Int): LinearLayout {
        val card = column().apply {
            background = shape(surface, 20, border)
            setPadding(dp(18), dp(18), dp(18), dp(14))
        }
        parent.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(14) })
        val header = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }
        header.addView(icon(drawable), LinearLayout.LayoutParams(dp(22), dp(22)).apply { marginEnd = dp(10) })
        val heading = text(title, 21f, serif = true)
        ViewCompat.setAccessibilityHeading(heading, true)
        header.addView(heading, LinearLayout.LayoutParams(0, -2, 1f))
        card.addView(header, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
        return card
    }

    fun note(parent: LinearLayout, @StringRes label: Int): TextView = text(label, color = muted).also {
        parent.addView(it, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
    }

    data class Action(val view: LinearLayout, val summary: TextView)

    fun action(parent: LinearLayout, @StringRes title: Int, @StringRes summary: Int, onClick: () -> Unit): Action =
        actionText(parent, context.getString(title), context.getString(summary), onClick)

    fun actionText(parent: LinearLayout, title: String, summary: String, onClick: () -> Unit): Action {
        val row = LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(64)
            background = ripple()
            setPadding(dp(6), dp(10), dp(6), dp(10))
            isFocusable = true
            setOnClickListener { onClick() }
        }
        val labels = column()
        labels.addView(text(title, 16f))
        val subtitle = text(summary, 13f, muted)
        labels.addView(subtitle, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(3) })
        row.addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(icon(R.drawable.ic_baseline_keyboard_arrow_right_24),
            LinearLayout.LayoutParams(dp(22), dp(22)).apply { marginStart = dp(8) })
        parent.addView(row, LinearLayout.LayoutParams(-1, -2))
        return Action(row, subtitle)
    }

    fun button(parent: LinearLayout, @StringRes title: Int, primary: Boolean = false, onClick: () -> Unit): AppCompatButton {
        val fill = if (primary) accent else surface
        val label = if (primary) { if (dark) forest else cream } else ink
        return AppCompatButton(context).apply {
            setText(title)
            isAllCaps = false
            textSize = 15f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(label)
            background = RippleDrawable(ColorStateList.valueOf(0x28C9A227),
                shape(fill, 12, if (primary) null else border), shape(Color.WHITE, 12))
            minimumHeight = dp(50)
            setPadding(dp(14), dp(10), dp(14), dp(10))
            setOnClickListener { onClick() }
            parent.addView(this, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, -2).apply {
                topMargin = dp(6)
                bottomMargin = dp(4)
            })
        }
    }
}
