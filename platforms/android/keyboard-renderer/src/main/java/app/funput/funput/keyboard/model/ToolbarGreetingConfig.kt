package app.funput.funput.keyboard.model

/**
 * Idle toolbar greeting Giang approved at standout level 2 (2026-12-20).
 * The daytime template may contain {buoi} and {ten}; after 22:00 the
 * separate night template is used and {buoi} is not substituted.
 */
data class ToolbarGreetingConfig(
    val enabled: Boolean = true,
    val template: String = DefaultTemplate,
    val nightTemplate: String = DefaultNightTemplate,
    val name: String = DefaultName,
    val emoji: String = DefaultEmoji,
) {
    fun sanitized(): ToolbarGreetingConfig = copy(
        template = sanitize(template, MaxTemplateLength).ifBlank { DefaultTemplate },
        nightTemplate = sanitize(nightTemplate, MaxTemplateLength).ifBlank { DefaultNightTemplate },
        name = sanitize(name, MaxNameLength).ifBlank { DefaultName },
        emoji = EmojiOptions.firstOrNull { it == emoji.trim() } ?: DefaultEmoji,
    )

    fun render(hour: Int): String {
        val clean = sanitized()
        val period = periodFor(hour)
        val source = if (period == null) clean.nightTemplate else clean.template
        return source
            .replace(PeriodVariable, period.orEmpty())
            .replace(NameVariable, clean.name)
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /** Narrow fallback: drop a trailing ". Anh <name>" before shrinking further. */
    fun compact(hour: Int): String {
        val full = render(hour)
        val cleanName = sanitized().name
        val suffix = Regex("[.\\s]*Anh\\s+" + Regex.escape(cleanName) + "\\s*$")
        return full.replace(suffix, "").trim().ifBlank { full }
    }

    fun previews(): List<Pair<String, String>> = listOf(
        "05:00–10:59" to render(9),
        "11:00–13:59" to render(12),
        "14:00–17:59" to render(15),
        "18:00–21:59" to render(19),
        "22:00–04:59" to render(22),
    )

    companion object {
        const val DefaultTemplate = "Chúc buổi {buoi} vui vẻ. Anh {ten}"
        const val DefaultNightTemplate = "Chúc ngủ ngon. Anh {ten}"
        const val DefaultName = "Giảng"
        const val DefaultEmoji = "😘"
        const val PeriodVariable = "{buoi}"
        const val NameVariable = "{ten}"
        const val MaxTemplateLength = 80
        const val MaxNameLength = 24
        val EmojiOptions = listOf("😘", "😙", "❤️", "🌸", "")
        val Default = ToolbarGreetingConfig()

        fun periodFor(hour: Int): String? = when (hour) {
            in 5..10 -> "sáng"
            in 11..13 -> "trưa"
            in 14..17 -> "chiều"
            in 18..21 -> "tối"
            else -> null
        }

        fun sanitize(value: String, maxLength: Int): String {
            val oneLine = value.map { char ->
                if (char.isWhitespace() || char.isISOControl()) ' ' else char
            }.joinToString("").replace(Regex("\\s+"), " ").trim()
            if (oneLine.codePointCount(0, oneLine.length) <= maxLength) return oneLine
            return oneLine.substring(0, oneLine.offsetByCodePoints(0, maxLength)).trim()
        }
    }
}
