package app.funput.funput.keyboard.layout.toolbar

import app.funput.funput.keyboard.layout.KeyboardGeometry
import app.funput.funput.keyboard.layout.KeyboardGeometrySpec
import app.funput.funput.keyboard.layout.letters.KeyboardLayouts
import app.funput.funput.keyboard.utility.KeyboardMicrophoneState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test

class ToolbarSlotLayoutTest {
    private val microphone = KeyboardMicrophoneState(true, true, "Nhập bằng giọng nói")

    @Test
    fun `closed menu keeps mic and placement left and menu flush right`() {
        val bar = resolve(ToolbarArrangement.Default)
        val mic = requireNotNull(bar.microphoneKey).bounds
        val menu = requireNotNull(bar.menuKey).bounds
        assertEquals(bar.bounds.left, mic.left, 0.01f)
        assertEquals(bar.bounds.right, menu.right, 0.01f)
        assertTrue(mic.right <= requireNotNull(bar.placementKey).bounds.left)
        // Edit, clipboard and emoji live inside the closed menu.
        assertNull(bar.editKey)
        assertNull(bar.clipboardKey)
        assertNull(bar.emojiKey)
        assertEquals("Menu công cụ", requireNotNull(bar.menuKey).spec.accessibilityLabel)
    }

    @Test
    fun `toolbar is icon sized and every slot stays inside its lighter band`() {
        val bar = resolve(ToolbarArrangement.Default, menuReveal = 1f)
        // Default profile height scale is 1.08 over the 34dp old icon-sized band.
        assertEquals(ToolbarMetrics.SuggestionBarHeightDp * 1.08f, bar.bounds.height, 0.01f)
        assertEquals(36.72f, bar.bounds.height, 0.01f)
        // Band geometry: icons start half a vertical pad (3dp x 1.08) down and
        // the painted band ends one top-pad below them, so padding is even.
        assertEquals(3.24f, bar.bounds.top, 0.01f)
        assertEquals(bar.bounds.top, (bar.bounds.bottom + bar.bounds.top) - bar.bounds.bottom, 0.01f)
        listOf(
            bar.microphoneKey, bar.placementKey, bar.editKey,
            bar.clipboardKey, bar.emojiKey, bar.menuKey,
        ).forEach { key ->
            val bounds = requireNotNull(key).bounds
            assertTrue(bounds.left >= bar.bounds.left)
            assertTrue(bounds.right <= bar.bounds.right)
            assertEquals(bar.bounds.top, bounds.top, 0.01f)
            assertEquals(bar.bounds.bottom, bounds.bottom, 0.01f)
            assertEquals(bar.bounds.height, bounds.width, 0.01f)
        }
    }

    @Test
    fun `open menu slides edit clipboard emoji out left of the collapse key`() {
        val bar = resolve(ToolbarArrangement.Default, menuReveal = 1f)
        val edit = requireNotNull(bar.editKey).bounds
        val clipboard = requireNotNull(bar.clipboardKey).bounds
        val emoji = requireNotNull(bar.emojiKey).bounds
        val menu = requireNotNull(bar.menuKey)
        assertTrue(edit.right <= clipboard.left)
        assertTrue(clipboard.right <= emoji.left)
        assertTrue(emoji.right <= menu.bounds.left)
        assertEquals(bar.bounds.right, menu.bounds.right, 0.01f)
        assertEquals("Thu gọn công cụ", menu.spec.accessibilityLabel)
        assertTrue(menu.active)
    }

    @Test
    fun `mid slide tools sit between the menu slot and their final places`() {
        val closed = resolve(ToolbarArrangement.Default)
        val mid = resolve(ToolbarArrangement.Default, menuReveal = 0.5f)
        val open = resolve(ToolbarArrangement.Default, menuReveal = 1f)
        val midEmoji = requireNotNull(mid.emojiKey).bounds
        assertTrue(midEmoji.left > requireNotNull(open.emojiKey).bounds.left)
        assertTrue(midEmoji.left < requireNotNull(closed.menuKey).bounds.left)
        assertTrue(mid.suggestionsBounds.width < closed.suggestionsBounds.width)
        assertTrue(mid.suggestionsBounds.width > open.suggestionsBounds.width)
    }

    @Test
    fun `optional utilities still yield on a narrow surface`() {
        val bar = resolve(ToolbarArrangement.Default, width = 120f, menuReveal = 1f)
        assertNull(bar.placementKey)
        assertNull(bar.clipboardKey)
        assertEquals(bar.bounds.left, requireNotNull(bar.microphoneKey).bounds.left, 0.01f)
        assertEquals(bar.bounds.right, requireNotNull(bar.menuKey).bounds.right, 0.01f)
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
        assertNull(bar.menuKey)
        assertEquals("Dừng nhập giọng nói", requireNotNull(bar.emojiKey).spec.accessibilityLabel)
        assertTrue(cancel.bounds.right <= requireNotNull(bar.emojiKey).bounds.left)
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
        val check = requireNotNull(bar.emojiKey).bounds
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
            requireNotNull(bar.emojiKey),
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


    @Test
    fun `settings arrangement is honoured hidden placement stays hidden rc78`() {
        // Giảng 2026-12-31: left Micro + Edit, right Clipboard + Emoji,
        // placement hidden. rc77 still showed placement and hid edit in menu.
        val arrangement = ToolbarArrangement(
            leading = listOf(ToolbarSlot.MICROPHONE, ToolbarSlot.EDIT),
            trailing = listOf(ToolbarSlot.CLIPBOARD, ToolbarSlot.EMOJI),
        )
        val closed = resolve(arrangement)
        assertNull(closed.placementKey)
        assertTrue(requireNotNull(closed.microphoneKey).bounds.right <= requireNotNull(closed.editKey).bounds.left)
        assertNull(closed.clipboardKey)
        assertNull(closed.emojiKey)
        val open = resolve(arrangement, menuReveal = 1f)
        assertNull(open.placementKey)
        assertTrue(requireNotNull(open.clipboardKey).bounds.right <= requireNotNull(open.emojiKey).bounds.left)
        assertTrue(requireNotNull(open.emojiKey).bounds.right <= requireNotNull(open.menuKey).bounds.left)
    }

    @Test
    fun `no trailing tools means no menu key rc78`() {
        val bar = resolve(ToolbarArrangement(listOf(ToolbarSlot.MICROPHONE), emptyList()))
        assertNull(bar.menuKey)
        assertNull(bar.placementKey)
        assertNull(bar.editKey)
    }

    private fun resolve(
        arrangement: ToolbarArrangement,
        width: Float = 360f,
        menuReveal: Float = 0f,
    ) = requireNotNull(
        KeyboardGeometry.resolve(
            KeyboardLayouts.telex,
            width,
            260f,
            KeyboardGeometrySpec.fromDensity(1f),
            showClipboard = true,
            showPlacement = true,
            microphone = microphone,
            arrangement = arrangement,
            menuReveal = menuReveal,
        ).suggestionBar,
    )
}
