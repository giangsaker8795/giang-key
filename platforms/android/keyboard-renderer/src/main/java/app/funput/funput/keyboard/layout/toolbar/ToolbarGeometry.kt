package app.funput.funput.keyboard.layout.toolbar

import app.funput.funput.keyboard.layout.KeyBounds
import app.funput.funput.keyboard.layout.KeyboardGeometrySpec
import app.funput.funput.keyboard.layout.ResolvedKey
import app.funput.funput.keyboard.layout.ResolvedSuggestionBar
import app.funput.funput.keyboard.model.KeyboardLayout
import app.funput.funput.keyboard.model.SuggestionBarSpec
import app.funput.funput.keyboard.utility.KeyboardMicrophoneState

/** Places toolbar slots from [ToolbarArrangement], yielding optional keys when the row is tight. */
internal object ToolbarGeometry {
    private const val TooNarrow = "Keyboard is too narrow for its required toolbar actions"

    fun resolve(
        layout: KeyboardLayout,
        width: Float,
        spec: KeyboardGeometrySpec,
        showClipboard: Boolean = false,
        showEdit: Boolean = true,
        showPlacement: Boolean = true,
        microphone: KeyboardMicrophoneState = KeyboardMicrophoneState(),
        arrangement: ToolbarArrangement = ToolbarArrangement.Default,
        voiceEngaged: Boolean = false,
        menuReveal: Float = 0f,
    ): ResolvedSuggestionBar? {
        val bar = layout.suggestionBar ?: return null
        // Half the vertical padding above the icons: the darker toolbar band is
        // painted from the surface top to one top-pad below the row, so icons
        // sit centred inside the band instead of crowding its top edge.
        val top = spec.verticalPadding / 2f
        val bottom = top + spec.suggestionBarHeight
        val cell = spec.suggestionBarHeight
        // Mẫu B hologram: while voice is engaged the row is ✕ flush left, the
        // microphone centred (its touch target; the ring grows around it), ✓ flush
        // right. Placement/system slots yield entirely so nothing else is tappable
        // under the wave. Same row, same height — no strip, no overlay.
        if (voiceEngaged && microphone.visible && bar.microphoneKey != null && bar.clipboardKey != null) {
            val leftEdge = spec.horizontalPadding
            val rightEdge = width - spec.horizontalPadding
            val cancel = KeyBounds(leftEdge, top, leftEdge + cell, bottom)
            val check = KeyBounds(rightEdge - cell, top, rightEdge, bottom)
            val micCenter = (leftEdge + rightEdge) / 2f
            val mic = KeyBounds(micCenter - cell / 2f, top, micCenter + cell / 2f, bottom)
            return ResolvedSuggestionBar(
                bounds = KeyBounds(leftEdge, top, rightEdge, bottom),
                suggestionsBounds = KeyBounds(cancel.right, top, check.left, bottom),
                systemInputMethodKey = null,
                clipboardKey = ResolvedKey(
                    requireNotNull(bar.clipboardKey).copy(accessibilityLabel = "Huỷ nhập giọng nói"), cancel),
                placementKey = null,
                emojiKey = ResolvedKey(
                    bar.emojiKey.copy(accessibilityLabel = "Dừng nhập giọng nói"), check),
                microphoneKey = ResolvedKey(
                    requireNotNull(bar.microphoneKey).copy(accessibilityLabel = microphone.accessibilityLabel),
                    mic, active = microphone.active),
                suggestionsEnabled = bar.suggestionsEnabled,
            )
        }
        // Liquid Glass toolbar (Giang approved 2026-12-19): microphone and placement stay
        // on the left; edit, clipboard and emoji live inside one fixed menu key flush
        // right and slide out of it when tapped, like the microphone wave. Closed, the
        // suggestion band keeps the freed width; open, the tools sit left of the menu
        // key, which turns into the collapse (✕) key in the same slot.
        val reveal = menuReveal.coerceIn(0f, 1f)
        val available = availableSlots(bar, showClipboard, showPlacement, microphone.visible, showEdit)
        // rc78: honour Settings exactly. Slots absent from the arrangement are
        // hidden by the user and must NOT be restored by normalize(); leading
        // slots render visibly on the left in order, trailing slots live in the
        // menu in order. (rc77 bug: hidden placement reappeared and side/order
        // edits had no visible effect.)
        val leadingSlots = arrangement.leading.filter { it in available }.distinct()
        val toolSlots = arrangement.trailing.filter { it in available && it !in leadingSlots }.distinct()
        val leftEdge = spec.horizontalPadding
        val rightEdge = width - spec.horizontalPadding
        val hasMenu = toolSlots.isNotEmpty()
        val menuBounds = if (hasMenu) KeyBounds(rightEdge - cell, top, rightEdge, bottom)
            else KeyBounds(rightEdge, top, rightEdge, bottom)
        require(menuBounds.left >= leftEdge) { TooNarrow }
        // Tools yield from the left of the group when the row cannot hold everything:
        // placement first, then edit, then clipboard; emoji and the menu never yield.
        var showPlacementKey = true
        var tools = toolSlots
        fun groupWidth() = (tools.size + 1) * cell + tools.size * spec.horizontalGap
        fun leadingWidth() = leadingSlots.count { it != ToolbarSlot.PLACEMENT || showPlacementKey }
            .let { if (it == 0) 0f else it * cell + (it - 1) * spec.horizontalGap }
        if (reveal > 0f) {
            if (leftEdge + leadingWidth() + spec.horizontalGap + groupWidth() > rightEdge && showPlacementKey) {
                showPlacementKey = false
            }
            for (yieldSlot in listOf(ToolbarSlot.EDIT, ToolbarSlot.CLIPBOARD)) {
                if (leftEdge + leadingWidth() + spec.horizontalGap + groupWidth() <= rightEdge) break
                tools = tools - yieldSlot
            }
        }
        val placed = linkedMapOf<ToolbarSlot, KeyBounds>()
        var left = leftEdge
        leadingSlots.forEach { slot ->
            if (slot == ToolbarSlot.PLACEMENT && !showPlacementKey) return@forEach
            val bounds = KeyBounds(left, top, left + cell, bottom)
            if (bounds.right > menuBounds.left && slot.yieldsWhenNarrow) return@forEach
            require(bounds.right <= menuBounds.left + 0.01f || !slot.yieldsWhenNarrow) { TooNarrow }
            placed[slot] = bounds
            left = bounds.right + spec.horizontalGap
        }
        // Host-owned system IME switcher sits left of the menu group when present.
        val systemBounds = bar.systemInputMethodKey?.let {
            val groupLeft = if (reveal > 0f) menuBounds.left - tools.size * (cell + spec.horizontalGap)
                else menuBounds.left
            val bounds = KeyBounds(groupLeft - spec.horizontalGap - cell, top, groupLeft - spec.horizontalGap, bottom)
            bounds.takeIf { it.left >= left }
        }
        if (reveal > 0f) {
            tools.forEachIndexed { index, slot ->
                val finalLeft = menuBounds.left - (tools.size - index) * (cell + spec.horizontalGap)
                val slidLeft = menuBounds.left + (finalLeft - menuBounds.left) * reveal
                placed[slot] = KeyBounds(slidLeft, top, slidLeft + cell, bottom)
            }
        }
        val suggestionsLeft = left.coerceAtMost(menuBounds.left)
        val closedRight = (systemBounds?.left ?: menuBounds.left) - spec.horizontalGap
        val openRight = (systemBounds?.left
            ?: (menuBounds.left - tools.size * (cell + spec.horizontalGap))) - spec.horizontalGap
        val suggestionsRight = (closedRight + (openRight - closedRight) * reveal)
            .coerceAtLeast(suggestionsLeft)
        val menuSpec = if (reveal > 0f) {
            bar.menuKey.copy(accessibilityLabel = "Thu gọn công cụ")
        } else {
            bar.menuKey
        }
        return ResolvedSuggestionBar(
            bounds = KeyBounds(leftEdge, top, rightEdge, bottom),
            suggestionsBounds = KeyBounds(suggestionsLeft, top, suggestionsRight, bottom),
            systemInputMethodKey = systemBounds?.let { ResolvedKey(requireNotNull(bar.systemInputMethodKey), it) },
            clipboardKey = placed[ToolbarSlot.CLIPBOARD]?.let {
                ResolvedKey(requireNotNull(bar.clipboardKey), it)
            },
            editKey = placed[ToolbarSlot.EDIT]?.let { ResolvedKey(requireNotNull(bar.editKey), it) },
            placementKey = placed[ToolbarSlot.PLACEMENT]?.let { ResolvedKey(bar.placementKey, it) },
            emojiKey = placed[ToolbarSlot.EMOJI]?.let { ResolvedKey(bar.emojiKey, it) },
            suggestionsEnabled = bar.suggestionsEnabled,
            microphoneKey = placed[ToolbarSlot.MICROPHONE]?.let {
                ResolvedKey(requireNotNull(bar.microphoneKey).copy(accessibilityLabel = microphone.accessibilityLabel), it, active = microphone.active)
            },
            menuKey = if (hasMenu) ResolvedKey(menuSpec, menuBounds, active = reveal > 0f) else null,
            menuReveal = reveal,
        )
    }

    private fun availableSlots(
        bar: SuggestionBarSpec, showClipboard: Boolean, showPlacement: Boolean, microphoneVisible: Boolean,
        showEdit: Boolean = true,
    ) = buildSet {
        add(ToolbarSlot.EMOJI)
        if (showEdit && bar.editKey != null) add(ToolbarSlot.EDIT)
        if (microphoneVisible && bar.microphoneKey != null) add(ToolbarSlot.MICROPHONE)
        if (showPlacement) add(ToolbarSlot.PLACEMENT)
        if (showClipboard && bar.clipboardKey != null) add(ToolbarSlot.CLIPBOARD)
    }

}
