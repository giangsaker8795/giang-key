package app.funput.funput.keyboard.rendering

/** The idle toolbar greeting Giang approved, chosen by local hour. */
internal object ToolbarGreeting {
    fun full(hour: Int): String = when (hour) {
        in 5..10 -> "Chúc buổi sáng vui vẻ. Anh Giảng"
        in 11..13 -> "Chúc buổi trưa vui vẻ. Anh Giảng"
        in 14..17 -> "Chúc buổi chiều vui vẻ. Anh Giảng"
        in 18..21 -> "Chúc buổi tối vui vẻ. Anh Giảng"
        else -> "Chúc ngủ ngon. Anh Giảng"
    }

    /** Narrow/one-handed fallback: keep the wish, drop the name before shrinking further. */
    fun compact(hour: Int): String = when (hour) {
        in 5..10 -> "Chúc buổi sáng vui vẻ"
        in 11..13 -> "Chúc buổi trưa vui vẻ"
        in 14..17 -> "Chúc buổi chiều vui vẻ"
        in 18..21 -> "Chúc buổi tối vui vẻ"
        else -> "Chúc ngủ ngon"
    }

    const val Emoji = "😘"
}
