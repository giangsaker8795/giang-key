package app.funput.funput.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Test

class KeyboardThemeCatalogTest {
    @Test
    fun localCatalogContainsBuiltInThemesInDisplayOrder() {
        assertEquals(
            listOf(
                KeyboardThemeId.GraphiteAi,
                KeyboardThemeId.MidnightAurora,
                KeyboardThemeId.CarbonNeon,
                KeyboardThemeId.LiquidGlass,
                KeyboardThemeId.Dark,
                KeyboardThemeId.Light,
                KeyboardThemeId.GlassDark,
                KeyboardThemeId.GlassLight,
                KeyboardThemeId.Slate,
                KeyboardThemeId.Blossom,
                KeyboardThemeId.Orchid,
            ),
            LocalKeyboardThemeCatalog.themes.map(KeyboardThemeDescriptor::id),
        )
        assertEquals(
            List(11) { KeyboardThemeOrigin.BUILT_IN },
            LocalKeyboardThemeCatalog.themes.map(KeyboardThemeDescriptor::origin),
        )
    }

    @Test
    fun localCatalogUsesGraphiteAiAsDefault() {
        assertEquals(KeyboardThemeId.GraphiteAi, LocalKeyboardThemeCatalog.defaultTheme.id)
        assertSame(KeyboardThemes.GraphiteAi, LocalKeyboardThemeCatalog.defaultTheme.theme)
    }

    @Test
    fun bundledThemesShareTheIosKeyShape() {
        LocalKeyboardThemeCatalog.themes.forEach { descriptor ->
            if (descriptor.id in setOf(
                    KeyboardThemeId.GraphiteAi,
                    KeyboardThemeId.MidnightAurora,
                    KeyboardThemeId.CarbonNeon,
                )
            ) {
                // Giang's 3 demo themes (2026-12-19) are deliberately glass rounded
                // keys with an accent edge, unlike the iOS-shape presets.
                assertEquals(
                    when (descriptor.id) {
                        KeyboardThemeId.MidnightAurora -> 12f
                        KeyboardThemeId.CarbonNeon -> 8f
                        else -> 10f
                    },
                    descriptor.theme.keyCornerRadiusDp, 0f,
                )
                assertEquals(1f, descriptor.theme.keyBorderWidthDp, 0f)
            } else {
                assertEquals(6f, descriptor.theme.keyCornerRadiusDp, 0f)
                assertEquals(0f, descriptor.theme.keyBorderWidthDp, 0f)
                assertEquals(0, descriptor.theme.keyBorderColor ushr 24)
            }
            // A preset that insets its keycaps draws smaller keys than every other preset.
            assertEquals(0f, descriptor.theme.keycapInsetDp, 0f)
        }
    }

    @Test
    fun resolveReturnsKnownThemeAndFallsBackForUnknownTheme() {
        assertSame(
            KeyboardThemes.Paper,
            LocalKeyboardThemeCatalog.resolve(KeyboardThemeId.Light).theme,
        )
        assertSame(
            KeyboardThemes.GraphiteAi,
            LocalKeyboardThemeCatalog.resolve(KeyboardThemeId.of("future-theme")).theme,
        )
        assertSame(
            KeyboardThemes.GlassDark,
            LocalKeyboardThemeCatalog.resolve(KeyboardThemeId.GlassDark).theme,
        )
        assertSame(
            KeyboardThemes.GlassLight,
            LocalKeyboardThemeCatalog.resolve(KeyboardThemeId.GlassLight).theme,
        )
        assertSame(
            KeyboardThemes.MidnightAurora,
            LocalKeyboardThemeCatalog.resolve(KeyboardThemeId.MidnightAurora).theme,
        )
        assertSame(
            KeyboardThemes.CarbonNeon,
            LocalKeyboardThemeCatalog.resolve(KeyboardThemeId.CarbonNeon).theme,
        )
        assertSame(
            KeyboardThemes.LiquidGlass,
            LocalKeyboardThemeCatalog.resolve(KeyboardThemeId.LiquidGlass).theme,
        )
        assertSame(
            KeyboardThemes.Slate,
            LocalKeyboardThemeCatalog.resolve(KeyboardThemeId.Slate).theme,
        )
        assertSame(
            KeyboardThemes.Blossom,
            LocalKeyboardThemeCatalog.resolve(KeyboardThemeId.Blossom).theme,
        )
        assertSame(
            KeyboardThemes.Orchid,
            LocalKeyboardThemeCatalog.resolve(KeyboardThemeId.Orchid).theme,
        )
    }

    @Test
    fun catalogRejectsDuplicateIdentifiers() {
        val theme = LocalKeyboardThemeCatalog.defaultTheme

        assertThrows(IllegalArgumentException::class.java) {
            KeyboardThemeCatalog(
                themes = listOf(theme, theme.copy(name = "Duplicate")),
                defaultThemeId = theme.id,
            )
        }
    }

    @Test
    fun catalogRequiresItsDefaultThemeToBePresent() {
        assertThrows(IllegalArgumentException::class.java) {
            KeyboardThemeCatalog(
                themes = listOf(LocalKeyboardThemeCatalog.defaultTheme),
                defaultThemeId = KeyboardThemeId.Light,
            )
        }
    }
}
