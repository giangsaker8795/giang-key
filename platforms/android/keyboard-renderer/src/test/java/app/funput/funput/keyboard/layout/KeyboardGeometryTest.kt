package app.funput.funput.keyboard.layout

import app.funput.funput.keyboard.KeyboardDimensions
import app.funput.funput.keyboard.layout.letters.KeyboardLayouts
import app.funput.funput.keyboard.layout.letters.qwertyLayout
import app.funput.funput.keyboard.model.KeyboardInputMethod
import app.funput.funput.keyboard.model.KeyboardLayoutMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardGeometryTest {
    private val spec = KeyboardGeometrySpec(
        horizontalPadding = 21f,
        verticalPadding = 24f,
        horizontalGap = 0f,
        verticalGap = 0f,
        horizontalGapRatio = 0.11f,
        verticalGapRatio = 0.16f,
        keyAspectRatio = 0.75f,
        suggestionBarHeight = 126f,
        suggestionBarGap = 18f,
    )

    @Test
    fun everyKeyStaysInsideKeyboardBounds() {
        KeyboardInputMethod.entries.forEach { inputMethod ->
            val keyboard = resolve(inputMethod)

            keyboard.keys.forEach { key ->
                assertTrue(key.bounds.left >= 0f)
                assertTrue(key.bounds.top >= 0f)
                assertTrue(key.bounds.right <= keyboard.width)
                assertTrue(key.bounds.bottom <= keyboard.height)
                assertTrue(key.bounds.width > 0f)
                assertTrue(key.bounds.height > 0f)
                assertTrue(key.hitBounds.left >= 0f)
                assertTrue(key.hitBounds.top >= 0f)
                assertTrue(key.hitBounds.right <= keyboard.width)
                assertTrue(key.hitBounds.bottom <= keyboard.height)
                assertTrue(key.hitBounds.width > 0f)
                assertTrue(key.hitBounds.height > 0f)
            }
        }
    }

    @Test
    fun keysNeverOverlapWithinARow() {
        KeyboardInputMethod.entries.forEach { inputMethod ->
            resolve(inputMethod).rows.forEach { row ->
                row.zipWithNext().forEach { (left, right) ->
                    assertTrue(left.bounds.right < right.bounds.left)
                }
            }
        }
    }

    @Test
    fun homeRowIsCenteredWithHalfUnitInsets() {
        val keyboard = resolve(KeyboardInputMethod.TELEX)
        val topRow = keyboard.rows[1]
        val homeRow = keyboard.rows[2]

        assertTrue(homeRow.first().bounds.left > topRow.first().bounds.left)
        assertTrue(homeRow.last().bounds.right < topRow.last().bounds.right)
    }

    @Test
    fun hitTestingReturnsResolvedKey() {
        val keyboard = resolve(KeyboardInputMethod.TELEX)
        val space = keyboard.keys.first { key -> key.spec.id == "space" }
        val firstCharacter = keyboard.rows.first().first()

        assertEquals(space, keyboard.keyAt(space.bounds.centerX, space.bounds.centerY))
        assertNotNull(keyboard.keyAt(firstCharacter.bounds.centerX, firstCharacter.bounds.centerY))
    }

    @Test
    fun suggestionBarPlacesMenuAtTheRightEdgeWithEmojiInside() {
        val layout = qwertyLayout(
            id = "test-suggestions",
            inputMethod = KeyboardInputMethod.TELEX,
            actionKeys = KeyboardLayouts.telex.rows.last().keys,
            showSuggestionBar = true,
        ).copy(
            suggestionBar = requireNotNull(KeyboardLayouts.telex.suggestionBar).copy(
                suggestionsEnabled = true,
            ),
        )
        val keyboard = KeyboardGeometry.resolve(
            layout = layout,
            width = 1080f,
            height = 726f,
            spec = spec,
        )
        val suggestionBar = requireNotNull(keyboard.suggestionBar)

        assertEquals("toolbar-menu", requireNotNull(suggestionBar.menuKey).spec.id)
        assertNull(suggestionBar.emojiKey)
        // Keyboard mode (and voice, when shown) precede the suggestions, which start after them.
        val placement = requireNotNull(suggestionBar.placementKey)
        assertEquals(keyboard.rows.first().first().bounds.left, placement.bounds.left, 0.01f)
        assertTrue(suggestionBar.suggestionsBounds.left >= placement.bounds.right)
        assertTrue(suggestionBar.suggestionsBounds.right < requireNotNull(suggestionBar.menuKey).bounds.left)
        val menu = requireNotNull(suggestionBar.menuKey)
        assertEquals(menu, keyboard.keyAt(menu.bounds.centerX, menu.bounds.centerY))
    }

    /**
     * No bottom overflow at narrow widths: the panel height measured for the width, the
     * toolbar strip included, must contain every key with the bottom padding intact, at
     * every sizing scale. 330dp is the narrow phone width this keyboard is checked at.
     */
    @Test
    fun narrowWidthsNeverOverflowTheBottom() {
        val profiles = listOf(
            KeyboardSizingProfile.scaled(KeyboardSizingProfile.MinScale),
            KeyboardSizingProfile.Default,
            KeyboardSizingProfile.scaled(KeyboardSizingProfile.MaxScale),
        )
        for (widthDp in listOf(280f, 320f, 330f, 360f)) {
            for (profile in profiles) {
                for (showsNumberRow in listOf(true, false)) {
                    val spec = KeyboardGeometrySpec.fromProfile(1f, profile)
                    val heightDp = KeyboardDimensions.recommendedHeightDp(
                        KeyboardInputMethod.TELEX,
                        profile = profile,
                        widthDp = widthDp,
                        showsNumberRow = showsNumberRow,
                    )
                    val layout = KeyboardLayoutResolver.resolve(
                        inputMethod = KeyboardInputMethod.TELEX,
                        mode = KeyboardLayoutMode.LETTERS,
                        showsNumberRow = showsNumberRow,
                    )
                    val keyboard = KeyboardGeometry.resolve(
                        layout = layout,
                        width = widthDp,
                        height = heightDp,
                        spec = spec,
                    )
                    val where = "width=$widthDp scale=${profile.heightScale} numberRow=$showsNumberRow"
                    keyboard.keys.forEach { key ->
                        assertTrue("$where ${key.spec.id} left", key.bounds.left >= 0f)
                        assertTrue("$where ${key.spec.id} right", key.bounds.right <= widthDp + 0.5f)
                        assertTrue(
                            "$where ${key.spec.id} bottom ${key.bounds.bottom} of $heightDp",
                            key.bounds.bottom <= heightDp - spec.verticalPadding + 0.5f,
                        )
                        assertTrue("$where ${key.spec.id} hit bottom", key.hitBounds.bottom <= heightDp + 0.5f)
                    }
                    keyboard.suggestionBar?.let { bar ->
                        assertTrue("$where toolbar top", bar.bounds.top >= 0f)
                        assertTrue(
                            "$where toolbar above rows",
                            bar.bounds.bottom <= keyboard.rows.first().first().bounds.top + 0.5f,
                        )
                    }
                }
            }
        }
    }

    private fun resolve(inputMethod: KeyboardInputMethod): ResolvedKeyboard = KeyboardGeometry.resolve(
        layout = KeyboardLayouts.forInputMethod(inputMethod),
        width = 1080f,
        height = KeyboardDimensions.recommendedHeightDp(inputMethod) * (1080f / KeyboardDimensions.DefaultWidthDp),
        spec = spec,
    )

}
