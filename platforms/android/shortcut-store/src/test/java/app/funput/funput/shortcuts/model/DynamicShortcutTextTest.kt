package app.funput.funput.shortcuts.model

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DynamicShortcutTextTest {
    private val friday = LocalDateTime.of(2026, 12, 18, 19, 51)

    @Test fun `date and time placeholders fill at expansion`() {
        assertEquals("18/12/2026", DynamicShortcutText.expand("{ngay}", friday))
        assertEquals("19:51", DynamicShortcutText.expand("{gio}", friday))
        assertEquals("18/12/2026 19:51", DynamicShortcutText.expand("{ngaygio}", friday))
    }

    @Test fun `weekday speaks Vietnamese`() {
        assertEquals("Thứ 6", DynamicShortcutText.expand("{thu}", friday))
        assertEquals(
            "Chủ nhật",
            DynamicShortcutText.expand("{thu}", LocalDateTime.of(2026, 12, 20, 8, 0)),
        )
    }

    @Test fun `yesterday and tomorrow shift the date`() {
        assertEquals("17/12/2026", DynamicShortcutText.expand("{homqua}", friday))
        assertEquals("19/12/2026", DynamicShortcutText.expand("{ngaymai}", friday))
    }

    @Test fun `placeholders sit inside a sentence`() {
        assertEquals(
            "Hôm nay Thứ 6, ngày 18/12/2026 lúc 19:51",
            DynamicShortcutText.expand("Hôm nay {thu}, ngày {ngay} lúc {gio}", friday),
        )
    }

    @Test fun `double braces stay literal and unknown names stay typed`() {
        assertEquals("{ngay}", DynamicShortcutText.expand("{{ngay}}", friday))
        assertEquals("{ten}", DynamicShortcutText.expand("{ten}", friday))
        assertEquals("không có ngoặc", DynamicShortcutText.expand("không có ngoặc", friday))
    }

    @Test fun `uppercase placeholder uppercases its value`() {
        assertEquals("THỨ 6", DynamicShortcutText.expand("{THU}", friday))
        assertEquals("18/12/2026", DynamicShortcutText.expand("{NGAY}", friday))
    }

    @Test fun `placeholder detection ignores literals and unknown names`() {
        assertTrue(DynamicShortcutText.hasPlaceholder("ngày {ngay}"))
        assertFalse(DynamicShortcutText.hasPlaceholder("{{ngay}}"))
        assertFalse(DynamicShortcutText.hasPlaceholder("{ten}"))
        assertFalse(DynamicShortcutText.hasPlaceholder("việt nam"))
    }
}
