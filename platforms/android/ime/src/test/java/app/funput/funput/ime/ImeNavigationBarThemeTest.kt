package app.funput.funput.ime

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImeNavigationBarThemeTest {
    @Test
    fun `dark theme backgrounds keep light navigation icons`() {
        assertFalse(isLightNavigationBarColor(0xFF11181F.toInt()))
        assertFalse(isLightNavigationBarColor(0xFF070B24.toInt()))
        assertFalse(isLightNavigationBarColor(0xFF0A0A0B.toInt()))
    }

    @Test
    fun `light theme backgrounds switch to dark navigation icons`() {
        assertTrue(isLightNavigationBarColor(0xFFFFFFFF.toInt()))
        assertTrue(isLightNavigationBarColor(0xFFF4EFE6.toInt()))
    }
}
