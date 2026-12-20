package app.funput.funput.keyboard.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ToolbarGreetingConfigTest {
    @Test fun defaultPeriodsAndNight() {
        val config = ToolbarGreetingConfig.Default
        assertEquals("Chúc buổi sáng vui vẻ. Anh Giảng", config.render(5))
        assertEquals("Chúc buổi sáng vui vẻ. Anh Giảng", config.render(10))
        assertEquals("Chúc buổi trưa vui vẻ. Anh Giảng", config.render(11))
        assertEquals("Chúc buổi chiều vui vẻ. Anh Giảng", config.render(17))
        assertEquals("Chúc buổi tối vui vẻ. Anh Giảng", config.render(21))
        assertEquals("Chúc ngủ ngon. Anh Giảng", config.render(22))
        assertEquals("Chúc ngủ ngon. Anh Giảng", config.render(4))
    }

    @Test fun customVariablesAndName() {
        val config = ToolbarGreetingConfig(
            template = "Chào {buoi} nhé {ten}",
            nightTemplate = "Ngủ ngon {ten} {buoi}",
            name = "Bro",
            emoji = "",
        )
        assertEquals("Chào chiều nhé Bro", config.render(15))
        assertEquals("Ngủ ngon Bro", config.render(23))
        assertEquals(5, config.previews().size)
    }

    @Test fun compactAndSanitize() {
        assertEquals("Chúc buổi chiều vui vẻ", ToolbarGreetingConfig.Default.compact(15))
        assertEquals("Chúc ngủ ngon", ToolbarGreetingConfig.Default.compact(22))
        val clean = ToolbarGreetingConfig(template = "  A\n B  ", name = " ", emoji = "x")
            .sanitized()
        assertEquals("A B", clean.template)
        assertEquals("Giảng", clean.name)
        assertEquals("😘", clean.emoji)
    }
}
