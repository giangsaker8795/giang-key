package app.funput.funput.keyboard.ui.panel

import android.view.View
import app.funput.funput.keyboard.ui.speech.SpeechPanelAction
import app.funput.funput.keyboard.KeyboardSurfaceView
import app.funput.funput.keyboard.model.KeyboardLayoutMode
import app.funput.funput.keyboard.ui.EmojiPanelView
import app.funput.funput.keyboard.ui.KeyboardPanel
import app.funput.funput.keyboard.ui.KeyboardPanelController
import app.funput.funput.keyboard.ui.clipboard.ClipboardPanelView
import app.funput.funput.keyboard.ui.edit.EditPanelView
import app.funput.funput.keyboard.ui.edit.PinnedShortcutTemplate
import app.funput.funput.theme.KeyboardTheme

/** Owns panel presentation while the public keyboard view remains the host API. */
internal class KeyboardPanelCoordinator(
    private val keyboardSurface: KeyboardSurfaceView,
    private val createEmojiPanel: () -> EmojiPanelView,
    private val onSpeechAction: (SpeechPanelAction) -> Unit,
    private val onSpeechEngaged: (Boolean) -> Unit,
    private val clearSpeech: () -> Unit,
    private val createClipboardPanel: () -> ClipboardPanelView,
    private val createEditPanel: () -> EditPanelView,
    private val attachPanel: (View) -> Unit,
    private val onPanelChanging: (KeyboardPanel) -> Unit = {},
    private val onPanelChanged: (KeyboardPanel) -> Unit,
    private val syncSuggestions: () -> Unit,
) {
    private val state = KeyboardPanelController()
    private var speechEngaged = false
    private var emojiPanel: EmojiPanelView? = null
    private var clipboardPanel: ClipboardPanelView? = null
    private var editPanel: EditPanelView? = null

    val activePanel: KeyboardPanel get() = state.activePanel

    /** Plain-text target app (Facebook/Zalo/...): format tab dims span actions. */
    var editPlainTextApp: Boolean = false
        set(value) {
            field = value
            editPanel?.plainTextApp = value
        }
    var pinnedTemplates: List<PinnedShortcutTemplate> = emptyList()
        set(value) {
            field = value.take(8)
            editPanel?.pinnedTemplates = field
        }
    val loadedEmojiPanel: EmojiPanelView? get() = emojiPanel
    val loadedClipboardPanel: ClipboardPanelView? get() = clipboardPanel

    fun showSpeech() {
        if (activePanel != KeyboardPanel.SPEECH) onPanelChanging(KeyboardPanel.SPEECH)
        if (!state.show(KeyboardPanel.SPEECH)) return
        hideEmojiPanel()
        hideClipboardPanel()
        hideEditPanel()
        // No overlay: the wave slides out of the microphone inside the toolbar row
        // of the keyboard surface itself; the keyboard stays visible below it.
        keyboardSurface.visibility = View.VISIBLE
        speechEngaged = true
        onSpeechEngaged(true)
        syncSuggestions()
        onPanelChanged(KeyboardPanel.SPEECH)
    }

    fun showEmoji() {
        if (activePanel != KeyboardPanel.EMOJI) onPanelChanging(KeyboardPanel.EMOJI)
        if (!state.show(KeyboardPanel.EMOJI)) return
        val panel = emojiPanel ?: createEmojiPanel().also {
            emojiPanel = it
            attachPanel(it)
        }
        hideClipboardPanel()
        hideEditPanel()
        val speechClosed = hideSpeechPanel()
        keyboardSurface.visibility = View.GONE
        panel.visibility = View.VISIBLE
        notifyChanged(KeyboardPanel.EMOJI, speechClosed)
    }

    fun showClipboard() {
        if (activePanel != KeyboardPanel.CLIPBOARD) onPanelChanging(KeyboardPanel.CLIPBOARD)
        if (!state.show(KeyboardPanel.CLIPBOARD)) return
        val panel = clipboardPanel ?: createClipboardPanel().also {
            clipboardPanel = it
            attachPanel(it)
        }
        hideEmojiPanel()
        hideEditPanel()
        val speechClosed = hideSpeechPanel()
        keyboardSurface.visibility = View.GONE
        panel.visibility = View.VISIBLE
        syncSuggestions()
        notifyChanged(KeyboardPanel.CLIPBOARD, speechClosed)
    }

    fun showEdit() {
        if (activePanel != KeyboardPanel.EDIT) onPanelChanging(KeyboardPanel.EDIT)
        if (!state.show(KeyboardPanel.EDIT)) return
        val panel = editPanel ?: createEditPanel().also {
            editPanel = it
            attachPanel(it)
        }
        panel.plainTextApp = editPlainTextApp
        panel.pinnedTemplates = pinnedTemplates
        hideEmojiPanel()
        hideClipboardPanel()
        val speechClosed = hideSpeechPanel()
        keyboardSurface.visibility = View.GONE
        panel.visibility = View.VISIBLE
        syncSuggestions()
        notifyChanged(KeyboardPanel.EDIT, speechClosed)
    }

    fun showSymbols(mode: KeyboardLayoutMode) {
        onPanelChanging(KeyboardPanel.SYMBOLS)
        state.showSymbols(mode)
        hideEmojiPanel()
        hideClipboardPanel()
        hideEditPanel()
        val speechClosed = hideSpeechPanel()
        keyboardSurface.layoutMode = mode
        keyboardSurface.visibility = View.VISIBLE
        syncSuggestions()
        notifyChanged(KeyboardPanel.SYMBOLS, speechClosed)
    }

    fun showLetters() {
        if (activePanel != KeyboardPanel.LETTERS) onPanelChanging(KeyboardPanel.LETTERS)
        if (!state.show(KeyboardPanel.LETTERS)) return
        hideEmojiPanel()
        hideClipboardPanel()
        hideEditPanel()
        val speechClosed = hideSpeechPanel()
        keyboardSurface.layoutMode = KeyboardLayoutMode.LETTERS
        keyboardSurface.visibility = View.VISIBLE
        syncSuggestions()
        notifyChanged(KeyboardPanel.LETTERS, speechClosed)
    }

    fun updateTheme(theme: KeyboardTheme) {
        emojiPanel?.updateTheme(theme)
        clipboardPanel?.updateTheme(theme)
        editPanel?.updateTheme(theme)
    }

    private fun hideSpeechPanel(): Boolean {
        if (!speechEngaged) return false
        speechEngaged = false
        // Retract the wave into the microphone; toolbar icons fade back in.
        onSpeechEngaged(false)
        clearSpeech()
        return true
    }

    private fun notifyChanged(panel: KeyboardPanel, speechClosed: Boolean) {
        if (speechClosed) onSpeechAction(SpeechPanelAction.CANCEL)
        if (activePanel == panel) onPanelChanged(panel)
    }

    private fun hideEmojiPanel() {
        emojiPanel?.visibility = View.GONE
    }

    private fun hideClipboardPanel() {
        clipboardPanel?.let { it.visibility = View.GONE; it.reset() }
    }

    private fun hideEditPanel() {
        editPanel?.let { it.visibility = View.GONE; it.reset() }
    }
}
