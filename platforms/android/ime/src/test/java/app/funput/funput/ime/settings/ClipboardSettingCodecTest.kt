package app.funput.funput.ime.settings

import app.funput.funput.ime.clipboard.model.ClipboardExpiry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration

class ClipboardSettingCodecTest {
    @Test
    fun `giang key default is history off with 24 hour expiry`() {
        val defaults = ClipboardPreferences.Default
        assertFalse(defaults.enabled)
        assertFalse(defaults.captureSystemCopies)
        assertEquals(ClipboardExpiry.DAY, defaults.expiry)
        assertEquals(Duration.ofHours(24), defaults.expiry.duration)
        assertEquals(Duration.ofHours(24), ClipboardExpiry.Default.duration)
    }

    @Test
    fun `missing and invalid values use privacy first defaults`() {
        assertEquals(ClipboardPreferences.Default, ClipboardSettingCodec.decode(null, null))
        assertEquals(ClipboardExpiry.DAY, ClipboardSettingCodec.decode(true, "invalid").expiry)
        assertFalse(ClipboardSettingCodec.decode(null, "day").enabled)
        assertFalse(ClipboardSettingCodec.decode(true, "hour", null).captureSystemCopies)
    }

    @Test
    fun `enabled value and every expiry round trip`() {
        ClipboardExpiry.entries.forEach { expiry ->
            val decoded = ClipboardSettingCodec.decode(false, ClipboardSettingCodec.encode(expiry))
            assertFalse(decoded.enabled)
            assertEquals(expiry, decoded.expiry)
            assertFalse(decoded.captureSystemCopies)
        }
    }

    @Test
    fun `system copy capture flag round trips`() {
        assertTrue(ClipboardSettingCodec.decode(true, "day", true).captureSystemCopies)
        assertFalse(ClipboardSettingCodec.decode(true, "day", false).captureSystemCopies)
    }
}
