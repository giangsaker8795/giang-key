package app.funput.funput.keyboard.ui

import android.content.Context
import android.util.AttributeSet
import android.widget.FrameLayout
import app.funput.funput.keyboard.KeyboardClipboardHint
import app.funput.funput.keyboard.KeyboardHapticStrength
import app.funput.funput.keyboard.KeyboardSurfaceView
import app.funput.funput.keyboard.layout.KeyboardSizingProfile
import app.funput.funput.keyboard.model.KeyboardEditorMode
import app.funput.funput.keyboard.model.KeyboardEnterAction
import app.funput.funput.keyboard.model.KeyboardInputMethod
import app.funput.funput.keyboard.model.KeyboardLanguage
import app.funput.funput.keyboard.model.KeyboardLayoutMode
import app.funput.funput.keyboard.model.ShiftState
import app.funput.funput.keyboard.model.SpacebarLogo
import app.funput.funput.keyboard.model.ToolbarGreetingConfig
import app.funput.funput.keyboard.placement.KeyboardPlacementPreferences
import app.funput.funput.keyboard.suggestion.SuggestionChip
import app.funput.funput.keyboard.ui.clipboard.KeyboardClipboardEntry
import app.funput.funput.keyboard.ui.host.KeyboardHostMeasure
import app.funput.funput.keyboard.ui.edit.PinnedShortcutTemplate
import app.funput.funput.keyboard.ui.host.bindKeyboardToolbar
import app.funput.funput.keyboard.ui.localtext.LocalTextFields
import app.funput.funput.keyboard.ui.panel.FunputPanelFactory
import app.funput.funput.keyboard.ui.panel.KeyboardClipboardPanelState
import app.funput.funput.keyboard.ui.panel.KeyboardPanelCoordinator
import app.funput.funput.keyboard.ui.placement.KeyboardPlacementHostController
import app.funput.funput.keyboard.ui.speech.KeyboardSpeechPanelBinding
import app.funput.funput.theme.KeyboardTheme

/** Complete Funput keyboard UI, including panel navigation and host callbacks. */
class FunputKeyboardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {
    private val keyboardSurface = KeyboardSurfaceView(context)
    private val contentHost = FrameLayout(context)
    val callbacks = FunputKeyboardCallbacks()
    private val clipboardState = KeyboardClipboardPanelState(
        keyboardSurface, { editorMode }, { activePanel }, ::showLettersPanel,
    )
    val localTextFields = LocalTextFields()
    private val panelFactory = FunputPanelFactory(
        context, callbacks, { keyboardSurface.keyboardTheme },
        { keyboardSurface.isHapticFeedbackEnabled }, { keyboardSurface.isSoundEffectsEnabled },
        clipboardState, localTextFields, ::showLettersPanel,
    )
    private val speech = KeyboardSpeechPanelBinding(context, keyboardSurface, callbacks, ::showLettersPanel)
    private val panelCoordinator = KeyboardPanelCoordinator(
        keyboardSurface = keyboardSurface,
        onSpeechAction = callbacks::dispatchSpeechAction,
        onSpeechEngaged = speech::setEngaged,
        clearSpeech = speech::clear,
        createEmojiPanel = panelFactory::createEmoji,
        createClipboardPanel = panelFactory::createClipboard,
        createEditPanel = panelFactory::createEdit,
        attachPanel = { contentHost.addView(it, matchParentLayoutParams()) },
        onPanelChanging = callbacks::dispatchPanelChanging,
        onPanelChanged = callbacks::dispatchPanelChanged,
        syncSuggestions = ::syncSuggestions,
    )
    private val feedbackController = KeyboardFeedbackController(
        keyboardSurface, { panelCoordinator.loadedEmojiPanel }, { panelCoordinator.loadedClipboardPanel },
    )
    val activePanel: KeyboardPanel get() = panelCoordinator.activePanel
    var editPlainTextApp: Boolean by panelCoordinator::editPlainTextApp
    var pinnedShortcutTemplates: List<PinnedShortcutTemplate> by panelCoordinator::pinnedTemplates
    var shiftState: ShiftState by keyboardSurface::shiftState
    var inputMethod: KeyboardInputMethod by keyboardSurface::inputMethod
    var editorMode: KeyboardEditorMode get() = keyboardSurface.editorMode
        set(value) {
            keyboardSurface.editorMode = value
            clipboardState.editorModeChanged()
            // Edit key hidden in password/keypad fields, like clipboard.
            keyboardSurface.editKeyVisible = !value.isPassword && !value.usesKeypad
            if ((value.isPassword || value.usesKeypad) && activePanel == KeyboardPanel.EDIT) showLettersPanel()
        }
    var systemInputMethodSwitcherVisible: Boolean by keyboardSurface::systemInputMethodSwitcherVisible
    var microphone by keyboardSurface::microphone
    var speechPanelState by speech::state
    var placementKeyVisible: Boolean by keyboardSurface::placementKeyVisible
    var toolbarArrangement by keyboardSurface::toolbarArrangement
    var showsNumberRow: Boolean by keyboardSurface::showsNumberRow
    var spacebarLogo: SpacebarLogo by keyboardSurface::spacebarLogo
    var spacebarCustomText: String by keyboardSurface::spacebarCustomText
    var greetingConfig: ToolbarGreetingConfig by keyboardSurface::greetingConfig
    var suggestionBarEnabled: Boolean
        get() = keyboardSurface.suggestionBarEnabled
        set(value) {
            keyboardSurface.suggestionBarEnabled = value
            syncSuggestions()
        }
    var enterAction: KeyboardEnterAction by keyboardSurface::enterAction
    var breaksLineOnEnterHold: Boolean by keyboardSurface::breaksLineOnEnterHold
    var keyboardTheme: KeyboardTheme
        get() = keyboardSurface.keyboardTheme
        set(value) {
            keyboardSurface.keyboardTheme = value
            panelCoordinator.updateTheme(value)
            placement.updateTheme(value)
            setBackgroundColor(value.navigationSurfaceColor)
        }
    var keyboardThemeBackgroundImage by keyboardSurface::keyboardThemeBackgroundImage
    var sizingProfile: KeyboardSizingProfile by keyboardSurface::sizingProfile
    var suggestions: List<SuggestionChip> = emptyList()
        set(value) {
            field = value
            syncSuggestions()
        }
    var clipboardHint: KeyboardClipboardHint? by keyboardSurface::clipboardHint
    var clipboardPanelEnabled: Boolean by clipboardState::enabled
    var clipboardEntries: List<KeyboardClipboardEntry> by clipboardState::entries
    var clipboardHistoryLoading: Boolean by clipboardState::loading
    var clipboardHistoryEnabled: Boolean by clipboardState::historyEnabled
    var language: KeyboardLanguage by keyboardSurface::language
    var areSmartGesturesEnabled by keyboardSurface::areSmartGesturesEnabled
    var hapticsEnabled: Boolean by feedbackController::hapticsEnabled
    var hapticStrength: KeyboardHapticStrength? by feedbackController::hapticStrength
    var keyPreviewsEnabled: Boolean by feedbackController::keyPreviewsEnabled
    var sound by feedbackController::sound
    private val safeArea = KeyboardSafeAreaController(this)
    private val placement = KeyboardPlacementHostController(this, contentHost, safeArea, callbacks)
    private val hostMeasure = KeyboardHostMeasure(this, safeArea, placement)
    var placementPreferences: KeyboardPlacementPreferences by placement::preferences
    init { KeyboardComposeLifecycle.install(this)
        addView(contentHost, matchParentLayoutParams())
        contentHost.addView(keyboardSurface, matchParentLayoutParams())
        keyboardSurface.callbacks.onKeyAction = ::routeKeyAction
        callbacks.bindSuggestions(keyboardSurface.callbacks)
        // While voice is engaged the toolbar slots are the wave's own controls:
        // emoji position is ✓, clipboard position is ✕, placement is displaced,
        // and tapping the microphone again stops and retracts the wave.
        bindKeyboardToolbar(keyboardSurface, callbacks,
            openEmoji = { if (activePanel == KeyboardPanel.SPEECH) speech.primary()
                else openEmojiFromKeyboard() },
            openClipboard = { if (activePanel == KeyboardPanel.SPEECH) speech.cancel()
                else showClipboardPanel() },
            openEdit = { if (activePanel == KeyboardPanel.SPEECH) speech.cancel()
                else showEditPanel() },
            openPlacement = { if (activePanel != KeyboardPanel.SPEECH) placement.showPicker() },
            speechEngaged = { activePanel == KeyboardPanel.SPEECH },
            onSpeechMicToggle = speech::micToggle)
        setBackgroundColor(keyboardTheme.navigationSurfaceColor)
        safeArea.install()
    }

    fun showSpeechPanel(): Unit = panelCoordinator.showSpeech()
    fun showEmojiPanel(): Unit = panelCoordinator.showEmoji()
    fun showLettersPanel(): Unit = panelCoordinator.showLetters()
    fun showClipboardPanel() {
        if (!clipboardState.available() || activePanel == KeyboardPanel.CLIPBOARD) return
        panelCoordinator.showClipboard(); callbacks.dispatchClipboardPanelOpened()
    }
    fun showEditPanel() {
        if (editorMode.isPassword || editorMode.usesKeypad || activePanel == KeyboardPanel.EDIT) return
        panelCoordinator.showEdit()
    }
    fun showSymbolsPanel(mode: KeyboardLayoutMode = KeyboardLayoutMode.SYMBOLS_PRIMARY) =
        panelCoordinator.showSymbols(mode)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val size = hostMeasure.resolve(widthMeasureSpec, heightMeasureSpec,
            inputMethod, editorMode, sizingProfile, showsNumberRow)
        super.onMeasure(size.widthSpec, size.heightSpec)
    }

    private fun openEmojiFromKeyboard() {
        if (editorMode.isPassword) return
        showEmojiPanel(); callbacks.dispatchEmojiPanelOpened()
    }

    private fun syncSuggestions() {
        keyboardSurface.suggestions = suggestions.takeIf {
            activePanel == KeyboardPanel.LETTERS && suggestionBarEnabled
        }.orEmpty()
    }
    private fun matchParentLayoutParams() = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
}
