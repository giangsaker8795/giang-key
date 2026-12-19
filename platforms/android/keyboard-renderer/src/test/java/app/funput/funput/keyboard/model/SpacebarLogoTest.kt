package app.funput.funput.keyboard.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpacebarLogoTest {
    @Test
    fun defaultIsTheGMark() {
        assertEquals(SpacebarLogo.G, SpacebarLogo.Default)
        assertEquals("G", SpacebarLogo.Default.labelFor(KeyboardLanguage.VIETNAMESE))
        assertEquals("G", SpacebarLogo.Default.labelFor(KeyboardLanguage.ENGLISH))
    }

    @Test
    fun giangKeyShowsTheWordsInEitherLanguage() {
        assertEquals("Giang Key", SpacebarLogo.GIANG_KEY.labelFor(KeyboardLanguage.VIETNAMESE))
        assertEquals("Giang Key", SpacebarLogo.GIANG_KEY.labelFor(KeyboardLanguage.ENGLISH))
    }

    @Test
    fun languageFollowsTheCurrentLanguage() {
        assertEquals("Tiếng Việt", SpacebarLogo.LANGUAGE.labelFor(KeyboardLanguage.VIETNAMESE))
        assertEquals("Tiếng Anh", SpacebarLogo.LANGUAGE.labelFor(KeyboardLanguage.ENGLISH))
    }

    @Test
    fun blankShowsNothing() {
        assertNull(SpacebarLogo.BLANK.labelFor(KeyboardLanguage.VIETNAMESE))
        assertNull(SpacebarLogo.BLANK.labelFor(KeyboardLanguage.ENGLISH))
    }

    @Test
    fun customTextIsTrimmedToOneShortLine() {
        assertEquals(
            "Giang Pro VN",
            SpacebarLogo.CUSTOM.labelFor(KeyboardLanguage.VIETNAMESE, "  Giang\nPro   VN  "),
        )
        assertNull(SpacebarLogo.CUSTOM.labelFor(KeyboardLanguage.VIETNAMESE, "   "))
        assertEquals(
            "123456789012345678901234",
            SpacebarLogo.sanitizeCustomText("1234567890123456789012345"),
        )
    }

    @Test
    fun choicesAreExactlyTheFiveOfferedInSettings() {
        assertEquals(
            listOf(
                SpacebarLogo.G,
                SpacebarLogo.GIANG_KEY,
                SpacebarLogo.LANGUAGE,
                SpacebarLogo.BLANK,
                SpacebarLogo.CUSTOM,
            ),
            SpacebarLogo.entries,
        )
    }
}
