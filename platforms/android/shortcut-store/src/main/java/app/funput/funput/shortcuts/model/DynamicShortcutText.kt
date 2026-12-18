package app.funput.funput.shortcuts.model

import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Dynamic placeholders inside a shortcut expansion, filled at expansion time:
 * {ngay} 18/12/2026, {gio} 19:51, {ngaygio} 18/12/2026 19:51,
 * {thu} Thứ 6, {homqua} and {ngaymai} shift the date by one day.
 * {{ngay}} stays literal. An all-uppercase placeholder uppercases its value,
 * so the smart-case VN expansion keeps shouting. Unknown names stay as typed.
 */
object DynamicShortcutText {
    private val placeholder = Regex("""\{\{([^{}]+)\}\}|\{([^{}]+)\}""")
    private val dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")

    fun hasPlaceholder(text: String): Boolean =
        placeholder.findAll(text).any { it.groupValues[2].isNotEmpty() && value(it.groupValues[2], null) != null }

    fun expand(text: String, now: LocalDateTime = LocalDateTime.now()): String {
        if (!text.contains('{')) return text
        return placeholder.replace(text) { match ->
            val literal = match.groupValues[1]
            if (literal.isNotEmpty()) return@replace "{$literal}"
            val name = match.groupValues[2].trim()
            val value = value(name, now) ?: return@replace match.value
            if (name == name.uppercase() && name != name.lowercase()) value.uppercase() else value
        }
    }

    private fun value(name: String, now: LocalDateTime?): String? {
        val moment = now ?: LocalDateTime.now()
        return when (name.lowercase()) {
            "ngay" -> moment.format(dateFormat)
            "gio" -> moment.format(timeFormat)
            "ngaygio" -> "${moment.format(dateFormat)} ${moment.format(timeFormat)}"
            "thu" -> weekday(moment.dayOfWeek)
            "homqua" -> moment.minusDays(1).format(dateFormat)
            "ngaymai" -> moment.plusDays(1).format(dateFormat)
            else -> null
        }
    }

    private fun weekday(day: DayOfWeek): String = when (day) {
        DayOfWeek.MONDAY -> "Thứ 2"
        DayOfWeek.TUESDAY -> "Thứ 3"
        DayOfWeek.WEDNESDAY -> "Thứ 4"
        DayOfWeek.THURSDAY -> "Thứ 5"
        DayOfWeek.FRIDAY -> "Thứ 6"
        DayOfWeek.SATURDAY -> "Thứ 7"
        DayOfWeek.SUNDAY -> "Chủ nhật"
    }
}
