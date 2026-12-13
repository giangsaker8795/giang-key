/* SPDX-License-Identifier: LGPL-2.1-or-later
 * Giang Key — sửa lỗi chính tả an toàn trên máy, chỉ chạm từ đã hoàn tất và luôn có thể hoàn tác.
 * Luật thuần không phụ thuộc Android để unit test toàn bộ trường hợp biên.
 */
package org.fcitx.fcitx5.android.data.giang

object GiangCorrectionRules {
    data class WordSpan(val start: Int, val end: Int, val text: String)

    // Chỉ sửa các lỗi gõ Telex/VNI thường gặp và một số lỗi lặp phím; key là dạng gõ thô đã bỏ dấu/ký thường.
    private val corrections = mapOf(
        "helo" to "hello",
        "heloo" to "hello",
        "sory" to "sorry",
        "thnak" to "thành",
        "hanhs" to "hành",
        "nghiepj" to "nghiệp",
        "cong viecj" to "công việc",
        "hoajc" to "hoặc",
        "dduocj" to "được",
        "khongg" to "không",
        "duocj" to "được",
        "nguoi2" to "người",
        "tiengs" to "tiếng",
        "vietj" to "việt",
        "namf" to "năm",
        "thang1" to "tháng",
        "sang1" to "sáng",
        "chieu2" to "chiều",
        "toi1" to "tối",
        "dem1" to "đêm",
        "moi1" to "mới",
        "cu3" to "cũ",
        "o3" to "ỏ",
        "a3" to "ả",
        "a1" to "á",
        "a2" to "à",
        "e1" to "é",
        "e2" to "è",
        "o1" to "ó",
        "o2" to "ò",
        "u1" to "ú",
        "u2" to "ù",
        "i1" to "í",
        "i2" to "ì",
        "y1" to "ý",
        "y2" to "ỳ"
    )

    fun lastWordSpan(text: CharSequence): WordSpan? {
        val s = text.toString()
        var end = s.length
        while (end > 0 && s[end - 1].isWhitespace()) end--
        if (end == 0) return null
        var start = end
        while (start > 0 && (s[start - 1].isLetterOrDigit() || s[start - 1] == '\'')) start--
        if (start == end) return null
        return WordSpan(start, end, s.substring(start, end))
    }

    fun isExcludedWord(word: String, personalWords: Set<String>): Boolean {
        if (word.isEmpty()) return true
        val lower = word.lowercase()
        if (lower in personalWords) return true
        if (word.contains('@') || word.contains("://") || word.contains("www.")) return true
        if (word.count { it == '.' } >= 1 && word.any { it.isDigit() }) return true
        if (word.all { it.isDigit() }) return true
        if (word.length > 1 && word.all { it.isUpperCase() || !it.isLetter() }) return true
        // Tên riêng/kỹ thuật chuỗi lẫn chữ+số giữ nguyên.
        if (word.any { it.isLetter() } && word.any { it.isDigit() }) return true
        return false
    }

    fun correctedWord(word: String, personalWords: Set<String> = emptySet()): String? {
        if (isExcludedWord(word, personalWords)) return null
        return corrections[word.lowercase()]
    }

    fun correctedSpan(text: CharSequence, personalWords: Set<String> = emptySet()): Pair<WordSpan, String>? {
        val span = lastWordSpan(text) ?: return null
        val corrected = correctedWord(span.text, personalWords) ?: return null
        if (corrected == span.text) return null
        return span to corrected
    }

    fun applyCorrection(text: String, span: WordSpan, corrected: String): String =
        text.replaceRange(span.start, span.end, corrected)
}
