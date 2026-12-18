package app.funput.funput.ime.speech.integration

import android.Manifest
import android.app.KeyguardManager
import android.content.pm.PackageManager
import android.inputmethodservice.InputMethodService
import android.os.PowerManager
import android.view.inputmethod.ExtractedTextRequest
import app.funput.funput.ime.ImeEditingSession
import app.funput.funput.ime.speech.editor.SpeechAnchorEnvironment
import app.funput.funput.ime.speech.editor.SpeechAnchorResolver
import app.funput.funput.ime.speech.editor.SpeechEditorTracker
import app.funput.funput.ime.speech.editor.SpeechSelection
import app.funput.funput.ime.speech.session.SpeechCancellation
import app.funput.funput.ime.speech.session.SpeechEditorAnchor
import app.funput.funput.ime.speech.commands.SpeechSentenceDeletion
import app.funput.funput.ime.speech.commands.SpeechVoiceCommands
import app.funput.funput.ime.speech.session.SpeechEditorGateway
import app.funput.funput.keyboard.model.KeyAction

/** Current connection is resolved per operation; wrapper identity never replaces the editor stamp. */
internal class ImeSpeechEditorGateway(
    private val service: InputMethodService,
    private val session: ImeEditingSession,
    private val tracker: SpeechEditorTracker,
) : SpeechEditorGateway, SpeechAnchorEnvironment {
    var visible = false
    private val resolver = SpeechAnchorResolver(tracker, this)

    fun invalidate() = resolver.cancel()
    fun selectionUpdated(): Boolean = resolver.selectionUpdated()

    fun permitted(): Boolean = service.checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED

    override fun available(): Boolean = foreground() && permitted()

    fun foreground(): Boolean = visible && service.isInputViewShown &&
        service.currentInputConnection != null &&
        service.getSystemService(PowerManager::class.java).isInteractive &&
        !service.getSystemService(KeyguardManager::class.java).isKeyguardLocked

    override fun finishComposition() {
        session.actionHandler.finish()
        session.suggestionService.finish()
    }

    override fun selection(): SpeechSelection? = service.currentInputConnection
        ?.getExtractedText(ExtractedTextRequest(), 0)?.let {
            if (it.selectionStart < 0 || it.selectionEnd < 0) null
            else SpeechSelection(it.startOffset + it.selectionStart, it.startOffset + it.selectionEnd)
        }

    override fun prepareAnchor(listener: (SpeechEditorAnchor?) -> Unit): SpeechCancellation = resolver.prepare(listener)

    override fun isValid(anchor: SpeechEditorAnchor): Boolean {
        if (!available() || !tracker.matches(anchor)) return false
        val observed = selection()
        if (observed != null) tracker.selectionChanged(observed.start, observed.end)
        return available() && tracker.matches(anchor)
    }

    override fun preview(anchor: SpeechEditorAnchor, text: String): Boolean {
        if (!isValid(anchor)) return false
        tracker.beginComposing(anchor, text)
        val shown = session.actionHandler.previewVoiceText(text)
        if (!shown) tracker.endComposing(anchor)
        return shown
    }

    override fun clearPreview(anchor: SpeechEditorAnchor): Boolean {
        val cleared = session.actionHandler.clearVoicePreview()
        tracker.endComposing(anchor)
        return cleared
    }

    override fun commit(anchor: SpeechEditorAnchor, text: String): Boolean {
        if (!isValid(anchor)) {
            clearPreview(anchor)
            return false
        }
        // Spoken commands: delete phrases act on the editor, punctuation/newline
        // phrases become the characters themselves before commit.
        when (val result = SpeechVoiceCommands.apply(text)) {
            is SpeechVoiceCommands.Result.Command -> {
                clearPreview(anchor)
                if (result.action == SpeechVoiceCommands.Action.DELETE_SENTENCE) {
                    deleteLastSentence()
                } else {
                    session.actionHandler.onKeyAction(
                        when (result.action) {
                            SpeechVoiceCommands.Action.DELETE_WORD -> KeyAction.DeleteWord
                            SpeechVoiceCommands.Action.DELETE_CHARACTER -> KeyAction.Backspace
                            SpeechVoiceCommands.Action.DELETE_SENTENCE -> KeyAction.Backspace
                        },
                    )
                }
                tracker.endComposing(anchor)
                return true
            }
            is SpeechVoiceCommands.Result.Text -> return commitText(anchor, result.text)
        }
    }

    /** "Xoá câu cuối": remove only the last sentence before the caret, never a selection. */
    private fun deleteLastSentence() {
        val connection = service.currentInputConnection ?: return
        if (!connection.getSelectedText(0).isNullOrEmpty()) return
        val context = connection.getTextBeforeCursor(SentenceLookback, 0)?.toString()
        val span = SpeechSentenceDeletion.spanBeforeCursor(context) ?: return
        if (connection.deleteSurroundingText(span, 0)) {
            session.editorRuntime.updateCapitalization(preserveCapsLock = false)
        }
    }

    private fun commitText(anchor: SpeechEditorAnchor, text: String): Boolean {
        // commitText replaces the composing preview in place.
        val committed = session.actionHandler.commitVoiceText(text)
        if (committed) {
            tracker.endComposing(anchor)
            session.editorRuntime.updateCapitalization(preserveCapsLock = false)
        } else {
            clearPreview(anchor)
        }
        return committed
    }
}

private const val SentenceLookback = 2_000
