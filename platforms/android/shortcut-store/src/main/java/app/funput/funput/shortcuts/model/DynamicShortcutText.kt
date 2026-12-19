package app.funput.funput.shortcuts.model

import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.IsoFields
import java.time.temporal.TemporalAdjusters

/**
 * Dynamic placeholders inside a shortcut expansion, filled at expansion time:
 * {ngay} 18/12/2026, {ngaythang} 18/12, {gio} 19:51, {gio12} 7:51 CH,
 * {ngaygio} 18/12/2026 19:51, {thu} Thứ 6, {thang} 12, {nam} 2026,
 * {tuan} the ISO week number, {buoi} sáng/chiều/tối, {chao} Chào buổi…,
 * {dautuan} Monday's date, {cuoituan} Sunday's date, and {homqua}/{qua} and
 * {ngaymai}/{mai} shift the date by one day.
 * {con-tro} marks where the caret lands after expansion; only the first marker counts.
 * {{ngay}} stays literal. An all-uppercase placeholder uppercases its value,
 * so the smart-case VN expansion keeps shouting. Unknown names stay as typed.
 */
data class ExpandedShortcutText(val text: String, val cursorOffset: Int? = null)

object DynamicShortcutText {
    const val CursorMarker = "{con-tro}"

    private const val LiteralCursorSentinel = "\uE000con-tro\uE001"
    private val placeholder = Regex("""\{\{([^{}]+)\}\}|\{([^{}]+)\}""")
    private val dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    private val dayMonthFormat = DateTimeFormatter.ofPattern("dd/MM")
    private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")

    fun hasPlaceholder(text: String): Boolean =
        placeholder.findAll(text).any { it.groupValues[2].isNotEmpty() && value(it.groupValues[2], null) != null }

    fun expand(text: String, now: LocalDateTime = LocalDateTime.now()): String =
        expandWithCursor(text, now).text

    fun expandWithCursor(
        text: String,
        now: LocalDateTime = LocalDateTime.now(),
    ): ExpandedShortcutText {
        if (!text.contains('{')) return ExpandedShortcutText(text)
        var cursorOffset: Int? = null
        val expanded = placeholder.replace(text) { match ->
            val literal = match.groupValues[1]
            if (literal.isNotEmpty()) {
                return@replace if (literal.equals("con-tro", ignoreCase = true)) {
                    LiteralCursorSentinel
                } else {
                    "{$literal}"
                }
            }
            val name = match.groupValues[2].trim()
            if (name.equals("con-tro", ignoreCase = true)) return@replace CursorMarker
            val value = value(name, now) ?: return@replace match.value
            if (name == name.uppercase() && name != name.lowercase()) value.uppercase() else value
        }
        val marker = expanded.indexOf(CursorMarker)
        if (marker < 0) {
            return ExpandedShortcutText(expanded.replace(LiteralCursorSentinel, CursorMarker))
        }
        cursorOffset = marker
        return ExpandedShortcutText(
            expanded.replace(CursorMarker, "")
                .replace(LiteralCursorSentinel, CursorMarker),
            cursorOffset,
        )
    }

    private fun value(name: String, now: LocalDateTime?): String? {
        val moment = now ?: LocalDateTime.now()
        return when (name.lowercase()) {
            "ngay" -> moment.format(dateFormat)
            "ngaythang" -> moment.format(dayMonthFormat)
            "gio" -> moment.format(timeFormat)
            "gio12" -> time12(moment)
            "ngaygio" -> "${moment.format(dateFormat)} ${moment.format(timeFormat)}"
            "thu" -> weekday(moment.dayOfWeek)
            "thang" -> moment.monthValue.toString()
            "nam" -> moment.year.toString()
            "tuan" -> moment.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR).toString()
            "buoi" -> dayPart(moment.hour)
            "chao" -> "Chào buổi ${dayPart(moment.hour)}"
            "dautuan" -> moment.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                .format(dateFormat)
            "cuoituan" -> moment.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
                .format(dateFormat)
            "homqua", "qua" -> moment.minusDays(1).format(dateFormat)
            "ngaymai", "mai" -> moment.plusDays(1).format(dateFormat)
            else -> null
        }
    }

    /** 11:10 SA in the morning, 11:10 CH from noon on, as written on a wall clock. */
    private fun time12(moment: LocalDateTime): String {
        val hour12 = when (val hour = moment.hour % 12) {
            0 -> 12
            else -> hour
        }
        val suffix = if (moment.hour < 12) "SA" else "CH"
        return "%d:%02d %s".format(hour12, moment.minute, suffix)
    }

    /** sáng before noon, chiều until 18:00, tối from 18:00 on. */
    private fun dayPart(hour: Int): String = when {
        hour < 12 -> "sáng"
        hour < 18 -> "chiều"
        else -> "tối"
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
