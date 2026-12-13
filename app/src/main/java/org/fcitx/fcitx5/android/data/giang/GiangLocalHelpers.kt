/* SPDX-License-Identifier: LGPL-2.1-or-later
 * Giang Key — quy tắc thuần cho hồ sơ ngữ cảnh, lệnh giọng nói và chẩn đoán cục bộ.
 */
package org.fcitx.fcitx5.android.data.giang

import android.text.InputType

object GiangContextProfile {
    enum class Profile { Chat, Work, Sensitive, Code }

    fun classify(inputType: Int, imeOptions: Int): Profile {
        val typeClass = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        if (typeClass == InputType.TYPE_CLASS_NUMBER ||
            typeClass == InputType.TYPE_CLASS_PHONE ||
            typeClass == InputType.TYPE_CLASS_DATETIME ||
            variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS ||
            variation == InputType.TYPE_TEXT_VARIATION_URI ||
            imeOptions and android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING != 0
        ) return Profile.Sensitive
        if (typeClass == InputType.TYPE_CLASS_TEXT &&
            (variation == InputType.TYPE_TEXT_VARIATION_WEB_EDIT_TEXT ||
                variation == InputType.TYPE_TEXT_VARIATION_FILTER)
        ) return Profile.Work
        return Profile.Chat
    }

    fun allowsLearning(profile: Profile): Boolean = profile == Profile.Chat || profile == Profile.Work
    fun allowsNextWord(profile: Profile): Boolean = allowsLearning(profile)
}

object GiangVoiceCommands {
    private val punctuation = mapOf(
        "dấu chấm" to ".",
        "dấu phẩy" to ",",
        "dấu hỏi" to "?",
        "dấu than" to "!",
        "xuống dòng" to "\n",
        "mở ngoặc" to "(",
        "đóng ngoặc" to ")",
        "chấm phẩy" to ";",
        "hai chấm" to ":"
    )

    /** Thay cụm lệnh nói thành dấu câu trong câu vừa nhận dạng; không đổi nội dung còn lại. */
    fun applyPunctuationCommands(text: String): String {
        var result = text.trim()
        for ((spoken, symbol) in punctuation) {
            val regex = Regex("\\s*" + Regex.escape(spoken) + "\\s*", RegexOption.IGNORE_CASE)
            if (symbol == "\n") {
                result = result.replace(regex, "\n")
            } else if (symbol in listOf(".", ",", "?", "!", ";", ":")) {
                result = result.replace(regex, "$symbol ")
            } else {
                result = result.replace(regex, symbol)
            }
        }
        return result.replace(Regex(" +"), " ").trim()
    }

    fun isClearCommand(text: String): Boolean =
        text.trim().lowercase() in setOf("xóa đoạn vừa nghe", "xóa vừa nghe", "clear dictated text")

    fun isStopCommand(text: String): Boolean =
        text.trim().lowercase() in setOf("dừng", "dừng lại", "stop", "stop listening")
}

object GiangLocalDiagnostics {
    fun formatBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val units = arrayOf("KB", "MB", "GB")
        var value = bytes.toDouble()
        var unit = -1
        while (value >= 1024.0 && unit < units.lastIndex) {
            value /= 1024.0
            unit++
        }
        return String.format("%.1f %s", value, units[unit])
    }
}
