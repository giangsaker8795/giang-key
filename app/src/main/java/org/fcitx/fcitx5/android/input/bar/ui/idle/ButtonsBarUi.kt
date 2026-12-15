/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2023 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.bar.ui.idle

import android.content.Context
import androidx.annotation.DrawableRes
import com.google.android.flexbox.AlignItems
import com.google.android.flexbox.FlexboxLayout
import com.google.android.flexbox.JustifyContent
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.input.bar.ui.ToolButton
import splitties.dimensions.dp
import splitties.views.dsl.core.Ui
import splitties.views.dsl.core.view

class ButtonsBarUi(override val ctx: Context, private val theme: Theme) : Ui {

    // Hàng chức năng nhanh cuộn ngang khi tràn (nút logo trái vẫn mở/thu hàng này,
    // nút ba chấm ở cuối vẫn mở bảng công cụ đầy đủ qua StatusAreaWindow).
    override val root = android.widget.HorizontalScrollView(ctx).apply {
        isHorizontalScrollBarEnabled = false
        overScrollMode = android.view.View.OVER_SCROLL_NEVER
        val flex = FlexboxLayout(ctx).apply {
            alignItems = AlignItems.CENTER
            justifyContent = JustifyContent.SPACE_AROUND
        }
        addView(
            flex,
            android.widget.FrameLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                android.view.ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        tag = flex
    }

    private val flexRoot: FlexboxLayout
        get() = root.tag as FlexboxLayout

    private fun toolButton(@DrawableRes icon: Int) = ToolButton(ctx, icon, theme).also {
        val size = ctx.dp(40)
        flexRoot.addView(it, FlexboxLayout.LayoutParams(size, size))
    }

    // Chế độ riêng tư kiểu ảnh mẫu: kính/mũ riêng tư ở đầu hàng công cụ.
    // Bật/tắt do IdleUi/KawaiiBar quyết định (ô mật khẩu/no-personalized-learning);
    // nút này chỉ là bề mặt hiển thị trong hàng chức năng nhanh.
    val privateButton = toolButton(R.drawable.ic_view_private).apply {
        contentDescription = ctx.getString(R.string.private_mode_button)
        visibility = android.view.View.GONE
    }

    val undoButton = toolButton(R.drawable.ic_baseline_undo_24).apply {
        contentDescription = ctx.getString(R.string.undo)
    }

    val redoButton = toolButton(R.drawable.ic_baseline_redo_24).apply {
        contentDescription = ctx.getString(R.string.redo)
    }

    val cursorMoveButton = toolButton(R.drawable.ic_cursor_move).apply {
        contentDescription = ctx.getString(R.string.text_editing)
    }

    val clipboardButton = toolButton(R.drawable.ic_clipboard).apply {
        contentDescription = ctx.getString(R.string.clipboard)
    }

    val moreButton = toolButton(R.drawable.ic_baseline_more_horiz_24).apply {
        contentDescription = ctx.getString(R.string.status_area)
    }

    fun setPrivateButtonVisible(visible: Boolean) {
        privateButton.visibility = if (visible) android.view.View.VISIBLE else android.view.View.GONE
    }

}
