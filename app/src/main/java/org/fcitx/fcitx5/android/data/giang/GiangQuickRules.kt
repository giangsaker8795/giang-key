/* SPDX-License-Identifier: LGPL-2.1-or-later
 * Giang Key — luật thuần cho hai tính năng gõ nhanh mới.
 *
 * Tranformer chạy ở tầng TextKeyboard trước khi một phím chữ được chuyển xuống
 * engine Fcitx/UniKey. Hàm này chỉ xét các ký tự ASCII vừa gõ trong từ hiện tại,
 * nên không sửa dấu tiếng Việt do UniKey tạo ra và luôn có thể hủy bằng phím xóa
 * khi người dùng gõ tiếp một ký tự không thuộc quy tắc.
 */
package org.fcitx.fcitx5.android.data.giang

data class GiangQuickTransform(
    val deleteCount: Int,
    val insertion: String
)

object GiangQuickRules {

    private val advancedTelex = mapOf(
        "cc" to "ch",
        "gg" to "gi",
        "kk" to "kh",
        "nn" to "ng",
        "qq" to "qu",
        "pp" to "ph",
        "tt" to "th",
        "uu" to "ươ"
    )

    /**
     * Telex nâng cao chỉ áp dụng với phím chữ thường vừa bấm.
     * [typedWord] là các phím ASCII đã gõ trong từ hiện tại, chưa gồm [nextChar].
     * Trả null nghĩa là giữ nguyên phím vừa bấm (kể cả khi gõ tiếp để hủy quy tắc:
     * ví dụ đã thành "ch" rồi gõ thêm "c" nữa thì giữ "chc", không biến đổi tiếp).
     */
    fun advancedTelexTransform(typedWord: String, nextChar: Char): GiangQuickTransform? {
        if (!nextChar.isLetter() || nextChar.isUpperCase()) return null
        if (typedWord.any { !it.isLetter() || it.code >= 128 }) return null
        val candidate = typedWord.lowercase() + nextChar.lowercase()
        val suffix = candidate.takeLast(2)
        val insertion = advancedTelex[suffix] ?: return null
        // Chỉ kích hoạt khi hai phím giống nhau tạo thành cụm: cc, gg, kk, nn, qq, pp, tt, uu.
        // Cụm xuất hiện ở cuối một từ dài hơn (ví dụ "acc") vẫn hợp lệ và xóa đúng 2 ký tự cuối.
        if (suffix[0] != suffix[1]) return null
        return GiangQuickTransform(deleteCount = 2, insertion = insertion)
    }

    /**
     * Gõ tắt phụ âm, mặc định tắt ở tầng gọi:
     * - đầu từ: f -> ph, j -> gi, w -> qu
     * - cuối từ: g -> ng, h -> nh, k -> ch, chỉ khi phím hiện tại kết thúc từ
     *   (khoảng trắng/dấu câu/xuống dòng) hoặc khi xóa ngược đã xác nhận biên từ.
     * Xung đột đã biết: với Telex chuẩn, "g" cuối từ có thể là dấu huyền trong
     * một số từ gõ dở; chế độ này chỉ bật theo lựa chọn riêng và không bật mặc định.
     */
    fun consonantShortcutTransform(
        typedWord: String,
        nextChar: Char,
        nextIsWordBoundary: Boolean
    ): GiangQuickTransform? {
        if (!nextChar.isLetter() || nextChar.isUpperCase()) return null
        // typedWord ở tầng gọi là các phím ASCII của từ hiện tại; không chứa dấu do UniKey tạo.
        // Test gọi thẳng với từ đã có dấu ("sáng") phải vẫn nhận diện được phần cuối.
        val lower = nextChar.lowercaseChar()
        if (typedWord.isEmpty()) {
            val insertion = when (lower) {
                'f' -> "ph"
                'j' -> "gi"
                'w' -> "qu"
                else -> null
            } ?: return null
            return GiangQuickTransform(deleteCount = 1, insertion = insertion)
        }
        if (!nextIsWordBoundary) return null
        val insertion = when (lower) {
            'g' -> "ng"
            'h' -> "nh"
            'k' -> "ch"
            else -> null
        } ?: return null
        return GiangQuickTransform(deleteCount = 1, insertion = insertion)
    }

    /** Số ký tự di chuyển con trỏ từ khoảng vuốt ngang, mỗi 24dp là một ký tự. */
    fun cursorMoveCount(deltaPx: Float, dpPerChar: Float = 24f): Int {
        if (!deltaPx.isFinite() || dpPerChar <= 0f) return 0
        return (deltaPx / dpPerChar).toInt()
    }

    enum class BackspaceSwipeAction { None, Word, Line }

    /**
     * Xác định hành động vuốt phím xóa theo dp tuyệt đối.
     * Dưới 36dp: không làm gì để tránh xóa nhầm. Từ 36dp đến trước 96dp: xóa một từ.
     * Từ 96dp trở lên: xóa cả dòng trước con trỏ.
     */
    fun backspaceSwipeAction(distanceDp: Float): BackspaceSwipeAction {
        val distance = kotlin.math.abs(distanceDp)
        return when {
            !distance.isFinite() || distance < BACKSPACE_WORD_THRESHOLD_DP -> BackspaceSwipeAction.None
            distance < BACKSPACE_LINE_THRESHOLD_DP -> BackspaceSwipeAction.Word
            else -> BackspaceSwipeAction.Line
        }
    }

    const val BACKSPACE_WORD_THRESHOLD_DP = 36f
    const val BACKSPACE_LINE_THRESHOLD_DP = 96f
    const val SPACE_CURSOR_DP_PER_CHAR = 24f
}
