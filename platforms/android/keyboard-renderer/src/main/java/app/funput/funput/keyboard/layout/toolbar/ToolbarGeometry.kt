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
    ): ResolvedSuggestionBar? {
        val bar = layout.suggestionBar ?: return null
        val top = spec.verticalPadding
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
        // While voice is engaged the clipboard slot is the wave's ✕ cancel control, so it
        // must exist as a touch target even when clipboard history is disabled (the default).
        val ordered = arrangement.normalize(availableSlots(bar, showClipboard || voiceEngaged, showPlacement, microphone.visible, showEdit && !voiceEngaged))
        val pending = (ordered.leading + ordered.trailing).toMutableList()
        val placed = linkedMapOf<ToolbarSlot, KeyBounds>()
        var left = spec.horizontalPadding
        var right = width - spec.horizontalPadding
        // Last trailing entry is flush right; list order stays left-to-right on screen.
        ordered.trailing.asReversed().forEachIndexed { index, slot ->
            placeTrailing(slot.yieldsWhenNarrow && !(voiceEngaged && slot == ToolbarSlot.CLIPBOARD), index == 0, cell, top, bottom, spec, left, right, reserve(pending, slot, cell, spec.horizontalGap, voiceEngaged))
                ?.let { placed[slot] = it; right = it.left; pending.remove(slot) }
        }
        // Host-owned system IME switcher sits left of the trailing group when present.
        val systemBounds = bar.systemInputMethodKey?.let {
            placeTrailing(true, false, cell, top, bottom, spec, left, right, reserveRequired(pending, cell, spec.horizontalGap, voiceEngaged))
                ?.also { right = it.left }
        }
        ordered.leading.forEach { slot ->
            placeLeading(slot, cell, top, bottom, spec, left, right, reserve(pending, slot, cell, spec.horizontalGap, voiceEngaged))
                ?.let { placed[slot] = it; left = it.right + spec.horizontalGap; pending.remove(slot) }
        }
        require(ToolbarSlot.EMOJI in placed) { TooNarrow }
        val suggestionsLeft = left.coerceAtMost(right)
        val suggestionsRight = (right - if (bar.suggestionsEnabled) spec.horizontalGap else 0f).coerceAtLeast(suggestionsLeft)
        return ResolvedSuggestionBar(
            bounds = KeyBounds(spec.horizontalPadding, top, width - spec.horizontalPadding, bottom),
            suggestionsBounds = KeyBounds(suggestionsLeft, top, suggestionsRight, bottom),
            systemInputMethodKey = systemBounds?.let { ResolvedKey(requireNotNull(bar.systemInputMethodKey), it) },
            clipboardKey = placed[ToolbarSlot.CLIPBOARD]?.let {
                val spec = requireNotNull(bar.clipboardKey)
                ResolvedKey(if (voiceEngaged) spec.copy(accessibilityLabel = "Huỷ nhập giọng nói") else spec, it)
            },
            editKey = placed[ToolbarSlot.EDIT]?.let { ResolvedKey(requireNotNull(bar.editKey), it) },
            placementKey = placed[ToolbarSlot.PLACEMENT]?.let { ResolvedKey(bar.placementKey, it) },
            emojiKey = ResolvedKey(
                if (voiceEngaged) bar.emojiKey.copy(accessibilityLabel = "Dừng nhập giọng nói") else bar.emojiKey,
                requireNotNull(placed[ToolbarSlot.EMOJI])),
            microphoneKey = placed[ToolbarSlot.MICROPHONE]?.let {
                ResolvedKey(requireNotNull(bar.microphoneKey).copy(accessibilityLabel = microphone.accessibilityLabel), it, active = microphone.active)
            },
            suggestionsEnabled = bar.suggestionsEnabled,
        )
    }

    private fun yields(slot: ToolbarSlot, voiceEngaged: Boolean) =
        slot.yieldsWhenNarrow && !(voiceEngaged && slot == ToolbarSlot.CLIPBOARD)

    private fun reserve(pending: List<ToolbarSlot>, slot: ToolbarSlot, cell: Float, gap: Float, voiceEngaged: Boolean) =
        if (yields(slot, voiceEngaged)) reserveRequired(pending.filter { it != slot }, cell, gap, voiceEngaged) else 0f

    private fun reserveRequired(pending: List<ToolbarSlot>, cell: Float, gap: Float, voiceEngaged: Boolean = false): Float {
        val n = pending.count { !yields(it, voiceEngaged) }
        return if (n == 0) 0f else n * cell + (n - 1).coerceAtLeast(0) * gap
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

    private fun placeLeading(
        slot: ToolbarSlot, cell: Float, top: Float, bottom: Float, spec: KeyboardGeometrySpec,
        leftAnchor: Float, rightAnchor: Float, reserve: Float,
    ): KeyBounds? {
        val bounds = KeyBounds(leftAnchor, top, leftAnchor + cell, bottom)
        val limit = rightAnchor - reserve
        if (bounds.right + spec.horizontalGap > limit && slot.yieldsWhenNarrow) return null
        require(bounds.right <= limit + 0.01f || !slot.yieldsWhenNarrow) { TooNarrow }
        return bounds.takeUnless { it.right > limit + 0.01f }
    }

    private fun placeTrailing(
        yields: Boolean, flush: Boolean, cell: Float, top: Float, bottom: Float, spec: KeyboardGeometrySpec,
        leftAnchor: Float, rightAnchor: Float, reserve: Float,
    ): KeyBounds? {
        val keyRight = rightAnchor - if (flush) 0f else spec.horizontalGap
        val bounds = KeyBounds(keyRight - cell, top, keyRight, bottom)
        val limit = leftAnchor + reserve
        if (bounds.left < limit + spec.horizontalGap && yields) return null
        require(bounds.left >= limit - 0.01f || !yields) { TooNarrow }
        return bounds.takeUnless { it.left < limit - 0.01f }
    }
}
