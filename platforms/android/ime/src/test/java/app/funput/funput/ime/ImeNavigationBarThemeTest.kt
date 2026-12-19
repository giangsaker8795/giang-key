package app.funput.funput.ime

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImeNavigationBarThemeTest {
    @Test
    fun `dark theme backgrounds keep light navigation icons`() {
        assertFalse(isLightNavigationBarColor(0xFF142E3A.toInt()))
        assertFalse(isLightNavigationBarColor(0xFF1D1240.toInt()))
        assertFalse(isLightNavigationBarColor(0xFF102E24.toInt()))
    }

    @Test
    fun `light theme backgrounds switch to dark navigation icons`() {
        assertTrue(isLightNavigationBarColor(0xFFFFFFFF.toInt()))
        assertTrue(isLightNavigationBarColor(0xFFF4EFE6.toInt()))
    }
}
