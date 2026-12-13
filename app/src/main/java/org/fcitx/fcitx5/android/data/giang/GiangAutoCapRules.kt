/* SPDX-License-Identifier: LGPL-2.1-or-later
 * Giang Key — quyết định thuần cho tự viết hoa và double-space.
 *
 * Hàm thuần, không đọc Android/EditorInfo: tầng gọi sẽ loại trừ các ô
 * mật khẩu/email/URI/số trước, hàm này chỉ xét văn bản ngay trước con trỏ.
 */
package org.fcitx.fcitx5.android.data.giang

object GiangAutoCapRules {

    /** Đọc tối đa khoảng văn bản này trước con trỏ; đủ cho mọi kiểm tra dưới đây. */
    const val CONTEXT_LENGTH = 96

    /**
     * True khi cần viết hoa chữ cái sắp gõ:
     * - đầu ô / chỉ có khoảng trắng trước đó;
     * - đầu dòng mới (sau ký tự xuống dòng, kể cả có khoảng trắng);
     * - sau dấu kết câu . ! ? … rồi có khoảng trắng/xuống dòng.
     * Tên miền như giang.pro.vn không có khoảng trắng sau dấu chấm nên không kích hoạt.
     */
    fun shouldCapitalize(beforeCursor: CharSequence?): Boolean {
        if (beforeCursor.isNullOrEmpty()) return true
        val text = beforeCursor.toString()
        if (text.all { it.isWhitespace() }) return true

        // Token đang gõ chứa @ hoặc :// là email/URL: không viết hoa trong token.
        val lastBoundary = text.indexOfLast { it.isWhitespace() }
        val currentToken = if (lastBoundary >= 0) text.substring(lastBoundary + 1) else text
        if (currentToken.contains('@') || currentToken.contains("://")) return false

        val trimmedEnd = text.trimEnd()
        if (trimmedEnd.isEmpty()) return true
        if (trimmedEnd.endsWith('\n') || trimmedEnd.endsWith('\r')) return true
        // Sau xuống dòng có thể có khoảng trắng đệm (thụt đầu dòng): phần sau \n cuối chỉ là khoảng trắng.
        val lastNewline = trimmedEnd.lastIndexOf('\n')
        if (lastNewline >= 0 && trimmedEnd.substring(lastNewline + 1).all { it.isWhitespace() }) return true
        val lastCR = trimmedEnd.lastIndexOf('\r')
        if (lastCR >= 0 && trimmedEnd.substring(lastCR + 1).all { it.isWhitespace() }) return true
        val last = trimmedEnd.last()
        if (last == '.' || last == '!' || last == '?' || last == '…') {
            // Bắt buộc có khoảng trắng/xuống dòng sau dấu kết câu (phân biệt với tên miền/số thập phân).
            val afterPunct = text.length - trimmedEnd.length
            if (afterPunct > 0) return !isEllipsisOrAbbreviation(trimmedEnd)
            return false
        }
        return false
    }

    private fun isEllipsisOrAbbreviation(trimmedEnd: String): Boolean {
        // "..." hoặc "…": không coi là hết câu.
        if (trimmedEnd.endsWith("...") || trimmedEnd.endsWith('…')) return true
        return false
    }

    /**
     * Số ký tự cần xóa ngược từ đầu token hiện tại khi token vừa trở thành tên miền/web.
     * Ví dụ đầu dòng gõ liền "Giang" rồi "." -> token "Giang" ở đầu dòng là nhãn miền,
     * cần hạ chữ đầu thành "giang...". Chỉ trả số > 0 cho nhãn ASCII ở đầu dòng/đầu ô
     * hoặc ngay sau khoảng trắng, không đụng văn bản thường giữa câu đã có dấu tiếng Việt.
     */
    fun domainLeadingLowercaseCount(beforeCursor: CharSequence?): Int {
        if (beforeCursor.isNullOrEmpty()) return 0
        val text = beforeCursor.toString()
        val tokenStart = text.indexOfLast { it.isWhitespace() } + 1
        val token = text.substring(tokenStart)
        val dot = token.indexOf('.')
        if (dot <= 0) return 0
        val label = token.substring(0, dot)
        if (label.isEmpty() || !label.all { it.isLetter() && it.code < 128 }) return 0
        if (!label.first().isUpperCase()) return 0
        // Chỉ sửa khi nhãn nằm ở đầu ô/đầu dòng (trước token không còn ký tự không phải khoảng trắng).
        val prefix = text.substring(0, tokenStart)
        if (prefix.any { !it.isWhitespace() } && !prefix.endsWith('\n') && !prefix.endsWith('\r')) {
            // Sau khoảng trắng giữa câu cũng là đầu "từ" mới; trường hợp "Vào Giang.pro"
            // không phải yêu cầu bắt buộc, nhưng hạ 1 ký tự đầu nhãn vẫn giữ đúng tên miền.
            // Chỉ áp dụng khi toàn bộ prefix trước token là khoảng trắng/xuống dòng để bảo thủ.
            if (prefix.trim().isNotEmpty()) return 0
        }
        return 1
    }

    /**
     * True khi chuỗi commit " " thứ hai phải thành ". ":
     * văn bản trước con trỏ kết thúc đúng bằng một chữ cái rồi một khoảng trắng duy nhất.
     * Chốt theo text thay vì cửa sổ thời gian nên không phụ thuộc tốc độ gõ.
     */
    fun shouldConvertSecondSpace(beforeCursor: CharSequence?): Boolean {
        if (beforeCursor.isNullOrEmpty()) return false
        val text = beforeCursor.toString()
        if (!text.endsWith(' ')) return false
        val withoutTrailingSpace = text.dropLast(1)
        if (withoutTrailingSpace.isEmpty()) return false
        if (withoutTrailingSpace.endsWith(' ')) return false
        val prev = withoutTrailingSpace.last()
        if (!prev.isLetter()) return false
        // Không chuyển nếu token hiện tại có dạng email/URL (chứa @ hoặc ://).
        val tokenStart = withoutTrailingSpace.indexOfLast { it.isWhitespace() } + 1
        val token = withoutTrailingSpace.substring(tokenStart)
        if (token.contains('@') || token.contains("://")) return false
        return true
    }
}
