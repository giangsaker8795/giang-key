package app.funput.funput.keyboard.layout.toolbar

import app.funput.funput.keyboard.layout.KeyboardGeometry
import app.funput.funput.keyboard.layout.KeyboardGeometrySpec
import app.funput.funput.keyboard.layout.letters.KeyboardLayouts
import app.funput.funput.keyboard.utility.KeyboardMicrophoneState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolbarSlotLayoutTest {
    private val microphone = KeyboardMicrophoneState(true, true, "Nhập bằng giọng nói")

    @Test
    fun `default arrangement matches the historical left mic right emoji layout`() {
        val bar = resolve(ToolbarArrangement.Default)
        val mic = requireNotNull(bar.microphoneKey).bounds
        val emoji = bar.emojiKey.bounds
        assertEquals(bar.bounds.left, mic.left, 0.01f)
        assertEquals(bar.bounds.right, emoji.right, 0.01f)
        assertTrue(mic.right <= requireNotNull(bar.placementKey).bounds.left)
        assertTrue(requireNotNull(bar.clipboardKey).bounds.right <= emoji.left)
    }

    @Test
    fun `swapping mic and emoji sides moves each to the opposite edge`() {
        val arrangement = ToolbarArrangement(
            leading = listOf(ToolbarSlot.EMOJI, ToolbarSlot.CLIPBOARD),
            trailing = listOf(ToolbarSlot.PLACEMENT, ToolbarSlot.MICROPHONE),
        )
        val bar = resolve(arrangement)
        assertEquals(bar.bounds.left, bar.emojiKey.bounds.left, 0.01f)
        assertEquals(bar.bounds.right, requireNotNull(bar.microphoneKey).bounds.right, 0.01f)
    }

    @Test
    fun `trailing list order is left to right on screen`() {
        val arrangement = ToolbarArrangement(
            leading = listOf(ToolbarSlot.MICROPHONE),
            trailing = listOf(ToolbarSlot.CLIPBOARD, ToolbarSlot.PLACEMENT, ToolbarSlot.EMOJI),
        )
        val bar = resolve(arrangement)
        val clipboard = requireNotNull(bar.clipboardKey).bounds
        val placement = requireNotNull(bar.placementKey).bounds
        val emoji = bar.emojiKey.bounds
        assertTrue(clipboard.right <= placement.left)
        assertTrue(placement.right <= emoji.left)
        assertEquals(bar.bounds.right, emoji.right, 0.01f)
    }

    @Test
    fun `optional utilities still yield on a narrow surface`() {
        val bar = resolve(ToolbarArrangement.Default, width = 120f)
        assertNull(bar.placementKey)
        assertNull(bar.clipboardKey)
        assertEquals(bar.bounds.left, requireNotNull(bar.microphoneKey).bounds.left, 0.01f)
        assertEquals(bar.bounds.right, bar.emojiKey.bounds.right, 0.01f)
    }

    @Test
    fun `voice engaged places cancel slot even when clipboard history is off`() {
        // Regression: clipboard defaults off, so the wave drew ✕ with no touch target.
        val bar = requireNotNull(
            KeyboardGeometry.resolve(
                KeyboardLayouts.telex, 360f, 260f, KeyboardGeometrySpec.fromDensity(1f),
                showClipboard = false, showPlacement = true, microphone = microphone,
                arrangement = ToolbarArrangement.Default, voiceEngaged = true,
            ).suggestionBar,
        )
        val cancel = requireNotNull(bar.clipboardKey)
        assertEquals("Huỷ nhập giọng nói", cancel.spec.accessibilityLabel)
        assertEquals("Dừng nhập giọng nói", bar.emojiKey.spec.accessibilityLabel)
        assertTrue(cancel.bounds.right <= bar.emojiKey.bounds.left)
        assertTrue(cancel.bounds.width > 0f)
    }

    @Test
    fun `voice engaged mẫu B puts cancel left microphone centre check right`() {
        val bar = requireNotNull(
            KeyboardGeometry.resolve(
                KeyboardLayouts.telex, 360f, 260f, KeyboardGeometrySpec.fromDensity(1f),
                showClipboard = false, showPlacement = true, microphone = microphone,
                arrangement = ToolbarArrangement.Default, voiceEngaged = true,
            ).suggestionBar,
        )
        val cancel = requireNotNull(bar.clipboardKey).bounds
        val mic = requireNotNull(bar.microphoneKey).bounds
        val check = bar.emojiKey.bounds
        assertEquals(bar.bounds.left, cancel.left, 0.01f)
        assertEquals(bar.bounds.right, check.right, 0.01f)
        assertEquals(bar.bounds.centerX, mic.centerX, 0.01f)
        assertTrue(cancel.right < mic.left)
        assertTrue(mic.right < check.left)
        // Placement yields entirely while the hologram owns the row.
        assertNull(bar.placementKey)
    }

    @Test
    fun `voice wave lives in the toolbar row without growing the keyboard`() {
        // Mẫu B: engaging voice must not add a separate strip or change the height;
        // mic, ✕ and ✓ all sit in the one toolbar row the wave slides out into.
        fun resolve(voiceEngaged: Boolean) = KeyboardGeometry.resolve(
            KeyboardLayouts.telex, 360f, 260f, KeyboardGeometrySpec.fromDensity(1f),
            showClipboard = false, showPlacement = true, microphone = microphone,
            arrangement = ToolbarArrangement.Default, voiceEngaged = voiceEngaged,
        )
        val idle = resolve(false)
        val engaged = resolve(true)
        assertEquals(idle.height, engaged.height, 0.01f)
        val idleBar = requireNotNull(idle.suggestionBar)
        val bar = requireNotNull(engaged.suggestionBar)
        assertEquals(idleBar.bounds, bar.bounds)
        assertEquals(
            idle.rows.first().first().bounds.top,
            engaged.rows.first().first().bounds.top,
            0.01f,
        )
        listOf(
            requireNotNull(bar.microphoneKey),
            requireNotNull(bar.clipboardKey),
            bar.emojiKey,
        ).forEach { slot ->
            assertEquals(bar.bounds.top, slot.bounds.top, 0.01f)
            assertEquals(bar.bounds.bottom, slot.bounds.bottom, 0.01f)
            assertTrue(slot.bounds.left >= bar.bounds.left)
            assertTrue(slot.bounds.right <= bar.bounds.right)
        }
        assertTrue(bar.suggestionsBounds.left >= bar.bounds.left)
        assertTrue(bar.suggestionsBounds.right <= bar.bounds.right)
        assertEquals(bar.bounds.top, bar.suggestionsBounds.top, 0.01f)
        assertEquals(bar.bounds.bottom, bar.suggestionsBounds.bottom, 0.01f)
    }

    @Test
    fun `voice cancel slot does not yield on a narrow surface`() {
        val bar = requireNotNull(
            KeyboardGeometry.resolve(
                KeyboardLayouts.telex, 120f, 260f, KeyboardGeometrySpec.fromDensity(1f),
                showClipboard = false, showPlacement = true, microphone = microphone,
                arrangement = ToolbarArrangement.Default, voiceEngaged = true,
            ).suggestionBar,
        )
        assertTrue(bar.clipboardKey != null)
    }

    private fun resolve(arrangement: ToolbarArrangement, width: Float = 360f) =
        requireNotNull(
            KeyboardGeometry.resolve(
                KeyboardLayouts.telex,
                width,
                260f,
                KeyboardGeometrySpec.fromDensity(1f),
                showClipboard = true,
                showPlacement = true,
                microphone = microphone,
                arrangement = arrangement,
            ).suggestionBar,
        )
}
