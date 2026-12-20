package app.funput.funput.keyboard.rendering

import org.junit.Assert.assertEquals
import org.junit.Test

class ToolbarGreetingTest {
    @Test fun `greeting follows the approved hour bands`() {
        assertEquals("Chúc buổi sáng vui vẻ. Anh Giảng", ToolbarGreeting.full(5))
        assertEquals("Chúc buổi sáng vui vẻ. Anh Giảng", ToolbarGreeting.full(10))
        assertEquals("Chúc buổi trưa vui vẻ. Anh Giảng", ToolbarGreeting.full(11))
        assertEquals("Chúc buổi trưa vui vẻ. Anh Giảng", ToolbarGreeting.full(13))
        assertEquals("Chúc buổi chiều vui vẻ. Anh Giảng", ToolbarGreeting.full(14))
        assertEquals("Chúc buổi chiều vui vẻ. Anh Giảng", ToolbarGreeting.full(17))
        assertEquals("Chúc buổi tối vui vẻ. Anh Giảng", ToolbarGreeting.full(18))
        assertEquals("Chúc buổi tối vui vẻ. Anh Giảng", ToolbarGreeting.full(21))
        assertEquals("Chúc ngủ ngon. Anh Giảng", ToolbarGreeting.full(22))
        assertEquals("Chúc ngủ ngon. Anh Giảng", ToolbarGreeting.full(23))
        assertEquals("Chúc ngủ ngon. Anh Giảng", ToolbarGreeting.full(0))
        assertEquals("Chúc ngủ ngon. Anh Giảng", ToolbarGreeting.full(4))
    }

    @Test fun `compact greeting drops the name for narrow toolbars`() {
        assertEquals("Chúc buổi sáng vui vẻ", ToolbarGreeting.compact(9))
        assertEquals("Chúc buổi chiều vui vẻ", ToolbarGreeting.compact(15))
        assertEquals("Chúc ngủ ngon", ToolbarGreeting.compact(22))
    }
}
