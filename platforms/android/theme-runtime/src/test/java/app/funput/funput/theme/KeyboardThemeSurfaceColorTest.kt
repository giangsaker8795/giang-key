package app.funput.funput.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardThemeSurfaceColorTest {
    private fun luminance(color: Int): Double {
        val red = color shr 16 and 0xFF
        val green = color shr 8 and 0xFF
        val blue = color and 0xFF
        return 0.2126 * red + 0.7152 * green + 0.0722 * blue
    }

    @Test
    fun `giang themes toolbar band is one step lighter than keyboard ground and bottom is not black`() {
        listOf(GraphiteAiKeyboardTheme, MidnightAuroraKeyboardTheme, CarbonNeonKeyboardTheme)
            .forEach { theme ->
                assertTrue(luminance(theme.toolbarSurfaceColor) > luminance(theme.backgroundEndColor))
                // One 8% step only: lighter, but not off-tone.
                assertTrue(luminance(theme.toolbarSurfaceColor) - luminance(theme.backgroundEndColor) < 22.0)
                assertEquals(theme.backgroundEndColor, theme.navigationSurfaceColor)
                assertNotEquals(0xFF000000.toInt(), theme.navigationSurfaceColor)
                // Panel/bottom ground must read as the theme colour, not near-black.
                assertTrue(luminance(theme.backgroundEndColor) > 18.0)
                assertTrue(luminance(theme.backgroundStartColor) > 28.0)
            }
    }
}
