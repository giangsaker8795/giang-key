/* SPDX-License-Identifier: LGPL-2.1-or-later
 * Giang Key — hàng gợi ý từ tiếp theo chạy hoàn toàn trên máy.
 * Chỉ hiện sau khi người dùng đã gõ xong một từ và bấm phím cách; không hiện
 * khi đang gõ dở Telex/preedit. Bấm gợi ý sẽ chèn từ kèm phím cách rồi gợi ý tiếp.
 */
package org.fcitx.fcitx5.android.input.candidates.nextword

import android.content.Context
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.cardview.widget.CardView
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.giang.GiangNextWordLearner
import org.fcitx.fcitx5.android.data.giang.GiangNextWords
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.input.dependency.context
import org.fcitx.fcitx5.android.input.dependency.inputMethodService
import org.fcitx.fcitx5.android.input.dependency.theme
import org.fcitx.fcitx5.android.input.dependency.UniqueViewComponent
import org.mechdancer.dependency.manager.must
import splitties.dimensions.dp
import splitties.views.dsl.core.lParams

class GiangNextWordComponent : UniqueViewComponent<GiangNextWordComponent, View>() {

    private val context by manager.context()
    private val service by manager.inputMethodService()
    private val theme by manager.theme()
    private val learner by lazy { GiangNextWordLearner(context) }

    private var lastPreviousWord: String = ""

    override val view: View by lazy {
        LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            visibility = View.GONE
            setPadding(dp(6), dp(4), dp(6), dp(4))
        }
    }

    fun showFor(previousWord: String) {
        val enabled = AppPrefs.getInstance().keyboard.giangNextWordSuggestions.getValue()
        val normalized = GiangNextWordLearner.normalize(previousWord)
        val container = view as? LinearLayout ?: return
        container.removeAllViews()
        if (!enabled || normalized.isEmpty()) {
            container.visibility = View.GONE
            lastPreviousWord = ""
            return
        }
        val base = GiangNextWords.suggestions(normalized, limit = 3)
        if (base.isEmpty()) {
            container.visibility = View.GONE
            lastPreviousWord = ""
            return
        }
        lastPreviousWord = normalized
        // Ưu tiên đã học: sắp lại theo số lần người dùng tự chọn cặp này trên máy.
        val ranked = base.sortedByDescending { learner.count(normalized, it) }
        ranked.forEach { word ->
            val chip = CardView(context).apply {
                radius = dp(16).toFloat()
                cardElevation = 0f
                setCardBackgroundColor(theme.keyBackgroundColor)
                setOnClickListener {
                    // Học cặp từ vừa chọn ngay trên máy, chèn từ kèm phím cách,
                    // rồi service sẽ tính lại gợi ý từ từ ngữ cảnh mới ở phím cách vừa chèn.
                    service.learnGiangNextWord(normalized, word)
                    service.commitText("$word ")
                    service.showGiangNextWordSuggestions()
                }
            }
            val label = TextView(context).apply {
                text = word
                textSize = 15f
                setTextColor(theme.keyTextColor)
                setPadding(dp(12), dp(8), dp(12), dp(8))
                isSingleLine = true
            }
            chip.addView(label)
            val chipParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            chipParams.setMargins(0, 0, (6f * context.resources.displayMetrics.density).toInt(), 0)
            container.addView(chip, chipParams)
        }
        container.visibility = View.VISIBLE
        // Chỉ báo chiều cao cần thiết cho khung chứa; không đo lại toàn bàn phím.
        container.requestLayout()
    }

    fun hide() {
        (view as? LinearLayout)?.removeAllViews()
        if (view.visibility == View.VISIBLE) view.visibility = View.GONE
        lastPreviousWord = ""
    }

    fun clearLearned() {
        learner.clear()
        if (lastPreviousWord.isNotEmpty()) showFor(lastPreviousWord)
    }

    companion object {
        fun previousWordFromBeforeCursor(before: CharSequence?): String {
            if (before.isNullOrEmpty()) return ""
            val text = before.toString()
            // Chỉ gợi ý ngay sau phím cách: văn bản phải kết thúc bằng đúng một khoảng trắng
            // sau một từ, không gợi ý giữa chừng khi đang gõ dở Telex/preedit.
            if (!text.endsWith(' ')) return ""
            val withoutSpace = text.dropLast(1)
            if (withoutSpace.isEmpty() || withoutSpace.endsWith(' ')) return ""
            val start = withoutSpace.indexOfLast { it.isWhitespace() } + 1
            return withoutSpace.substring(start)
        }

        /** Vị trí bắt đầu từ hiện tại (từ gần nhất trước con trỏ) để xóa một từ khi vuốt phím xóa. */
        fun wordStartBeforeCursor(before: CharSequence?): Int {
            if (before.isNullOrEmpty()) return 0
            val text = before.toString()
            var end = text.length
            while (end > 0 && text[end - 1].isWhitespace()) end--
            if (end == 0) return text.length
            var start = end
            while (start > 0 && !text[start - 1].isWhitespace()) start--
            return start.coerceAtMost(text.length)
        }
    }
}
