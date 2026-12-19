package app.funput.funput.shortcuts.model

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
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

    @Test fun `day month, month, year and ISO week fill`() {
        assertEquals("18/12", DynamicShortcutText.expand("{ngaythang}", friday))
        assertEquals("12", DynamicShortcutText.expand("{thang}", friday))
        assertEquals("2026", DynamicShortcutText.expand("{nam}", friday))
        assertEquals("51", DynamicShortcutText.expand("{tuan}", friday))
        // 1/1/2027 is a Friday in ISO week 53 of 2026.
        assertEquals(
            "53",
            DynamicShortcutText.expand("{tuan}", LocalDateTime.of(2027, 1, 1, 8, 0)),
        )
    }

    @Test fun `twelve hour time, day part and greeting fill`() {
        assertEquals("7:51 CH", DynamicShortcutText.expand("{gio12}", friday))
        assertEquals(
            "11:10 SA",
            DynamicShortcutText.expand("{gio12}", LocalDateTime.of(2026, 12, 18, 11, 10)),
        )
        assertEquals(
            "11:10 CH",
            DynamicShortcutText.expand("{gio12}", LocalDateTime.of(2026, 12, 18, 23, 10)),
        )
        assertEquals(
            "12:05 SA",
            DynamicShortcutText.expand("{gio12}", LocalDateTime.of(2026, 12, 18, 0, 5)),
        )
        assertEquals(
            "12:05 CH",
            DynamicShortcutText.expand("{gio12}", LocalDateTime.of(2026, 12, 18, 12, 5)),
        )
        assertEquals("tối", DynamicShortcutText.expand("{buoi}", friday))
        assertEquals("Chào buổi tối", DynamicShortcutText.expand("{chao}", friday))
        assertEquals(
            "Chào buổi sáng",
            DynamicShortcutText.expand("{chao}", LocalDateTime.of(2026, 12, 18, 8, 0)),
        )
        assertEquals(
            "chiều",
            DynamicShortcutText.expand("{buoi}", LocalDateTime.of(2026, 12, 18, 15, 0)),
        )
    }

    @Test fun `week bounds and short aliases fill`() {
        assertEquals("14/12/2026", DynamicShortcutText.expand("{dautuan}", friday))
        assertEquals("20/12/2026", DynamicShortcutText.expand("{cuoituan}", friday))
        // On the bound itself the date is today, not a week away.
        assertEquals(
            "14/12/2026",
            DynamicShortcutText.expand("{dautuan}", LocalDateTime.of(2026, 12, 14, 8, 0)),
        )
        assertEquals(
            "20/12/2026",
            DynamicShortcutText.expand("{cuoituan}", LocalDateTime.of(2026, 12, 20, 8, 0)),
        )
        assertEquals("19/12/2026", DynamicShortcutText.expand("{mai}", friday))
        assertEquals("17/12/2026", DynamicShortcutText.expand("{qua}", friday))
    }

    @Test fun `double braces stay literal and unknown names stay typed`() {
        assertEquals("{ngay}", DynamicShortcutText.expand("{{ngay}}", friday))
        assertEquals("{ten}", DynamicShortcutText.expand("{ten}", friday))
        assertEquals("không có ngoặc", DynamicShortcutText.expand("không có ngoặc", friday))
    }

    @Test fun `uppercase placeholder uppercases its value`() {
        assertEquals("THỨ 6", DynamicShortcutText.expand("{THU}", friday))
        assertEquals("CHÀO BUỔI TỐI", DynamicShortcutText.expand("{CHAO}", friday))
        assertEquals("{chao}", DynamicShortcutText.expand("{{chao}}", friday))
        assertEquals("18/12/2026", DynamicShortcutText.expand("{NGAY}", friday))
    }

    @Test fun `placeholder detection ignores literals and unknown names`() {
        assertTrue(DynamicShortcutText.hasPlaceholder("ngày {ngay}"))
        assertTrue(DynamicShortcutText.hasPlaceholder("{chao} bạn"))
        assertTrue(DynamicShortcutText.hasPlaceholder("tuần {tuan}"))
        assertFalse(DynamicShortcutText.hasPlaceholder("{{ngay}}"))
        assertFalse(DynamicShortcutText.hasPlaceholder("{ten}"))
        assertFalse(DynamicShortcutText.hasPlaceholder("việt nam"))
    }

    @Test fun `cursor marker positions caret in multiline template`() {
        val expanded = DynamicShortcutText.expandWithCursor(
            "Chào {con-tro}\nGiảng {ngay}",
            friday,
        )
        assertEquals("Chào \nGiảng 18/12/2026", expanded.text)
        assertEquals(5, expanded.cursorOffset)
        assertEquals("{con-tro}", DynamicShortcutText.expand("{{con-tro}}", friday))
        val repeated = DynamicShortcutText.expandWithCursor("a{con-tro}b{con-tro}c", friday)
        assertEquals("abc", repeated.text)
        assertEquals(1, repeated.cursorOffset)
    }
}
