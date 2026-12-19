package app.funput.funput.keyboard.ui.emoji.panel

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.widget.FrameLayout
import android.widget.LinearLayout
import app.funput.funput.keyboard.KeyboardHapticType
import app.funput.funput.keyboard.KeyboardHaptics
import app.funput.funput.keyboard.KeyboardSounds
import app.funput.funput.keyboard.model.KeyAction
import app.funput.funput.keyboard.ui.R
import app.funput.funput.keyboard.ui.emoji.EmojiBrowserView
import app.funput.funput.keyboard.ui.emoji.EmojiCatalog
import app.funput.funput.keyboard.ui.emoji.EmojiCatalogLoader
import app.funput.funput.keyboard.ui.emoji.EmojiCategory
import app.funput.funput.keyboard.ui.emoji.EmojiCategoryBarView
import app.funput.funput.keyboard.ui.emoji.EmojiItem
import app.funput.funput.keyboard.ui.emoji.EmojiLoadingView
import app.funput.funput.keyboard.ui.emoji.EmojiRecentsStore
import app.funput.funput.keyboard.ui.emoji.search.EmojiSearchContentView
import app.funput.funput.keyboard.ui.emoji.search.EmojiSearchController
import app.funput.funput.keyboard.ui.emoji.search.EmojiSearchHeaderView
import app.funput.funput.keyboard.ui.emoji.search.EmojiSearchIndex
import app.funput.funput.keyboard.ui.emoji.search.EmojiSearchMode
import app.funput.funput.keyboard.ui.emoji.search.EmojiSearchState
import app.funput.funput.keyboard.ui.panel.KeyboardPanelPalette
import app.funput.funput.keyboard.ui.panel.PanelToolbarIcon
import app.funput.funput.keyboard.ui.panel.PanelToolbarView
import app.funput.funput.theme.KeyboardTheme

internal class EmojiBrowserPanelView(context: Context) : LinearLayout(context) {
    var onEmojiSelected: (String) -> Unit = {}
    var onLettersRequested: () -> Unit = {}
    var onKaomojiRequested: () -> Unit = {}
    var onBackspaceRequested: (KeyAction) -> Unit = {}
    var hapticsEnabled: Boolean
        get() = isHapticFeedbackEnabled
        set(value) {
            isHapticFeedbackEnabled = value
            search.updateFeedback(value, soundsEnabled)
        }
    var soundsEnabled: Boolean
        get() = isSoundEffectsEnabled
        set(value) {
            isSoundEffectsEnabled = value
            search.updateFeedback(hapticsEnabled, value)
        }
    private val toolbar = PanelToolbarView(
        context,
        context.getString(R.string.smile_title),
        context.getString(R.string.smile_subtitle),
        context.getString(R.string.smile_return),
        context.getString(R.string.smile_delete),
        context.getString(R.string.smile_clear_recents),
        PanelToolbarIcon.SMILE,
    )
    private val searchHeader = EmojiSearchHeaderView(context)
    private val categories = EmojiCategoryBarView(context)
    private val browser = EmojiBrowserView(context)
    private val search = EmojiSearchContentView(context)
    private val loading = EmojiLoadingView(context)
    private val content = FrameLayout(context)
    private val recents = EmojiRecentsStore(context)
    private var catalog = EmojiCatalog.Empty
    private var index = EmojiSearchIndex(emptyList())
    private lateinit var palette: KeyboardPanelPalette
    private val controller = EmojiSearchController(::renderSearch)
    var searchField by controller::field

    init {
        orientation = VERTICAL
        content.addView(browser, matchParent())
        content.addView(search, matchParent())
        content.addView(loading, matchParent())
        addView(toolbar, LayoutParams(LayoutParams.MATCH_PARENT, dp(54)))
        addView(searchHeader, LayoutParams(LayoutParams.MATCH_PARENT, dp(46)))
        addView(categories, LayoutParams(LayoutParams.MATCH_PARENT, dp(38)))
        addView(content, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
        wireActions()
        updateClearEnabled()
        EmojiCatalogLoader.load(context) { loaded ->
            catalog = loaded.catalog
            index = loaded.searchIndex
            if (catalog.emojis.isEmpty()) loading.showEmpty()
            loading.visibility = if (catalog.emojis.isEmpty()) VISIBLE else GONE
            refreshBrowser()
            renderSearch(controller.state)
        }
    }

    fun updateTheme(theme: KeyboardTheme) {
        palette = KeyboardPanelPalette.from(theme)
        background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(palette.backgroundStart, palette.backgroundEnd),
        )
        loading.updatePalette(palette)
        toolbar.updatePalette(palette)
        categories.updatePalette(palette)
        searchHeader.render(controller.state, palette)
        browser.updatePalette(palette)
        search.updateTheme(theme)
        renderSearch(controller.state)
    }

    fun reset() {
        controller.reset()
        browser.reset()
        updateClearEnabled()
    }

    private fun wireActions() {
        toolbar.onReturn = { feedback(KeyboardHapticType.CONTROL); onLettersRequested() }
        toolbar.onDelete = {
            feedback(KeyboardHapticType.DELETE)
            onBackspaceRequested(KeyAction.Backspace)
        }
        toolbar.onClearAll = {
            feedback(KeyboardHapticType.CONTROL)
            recents.clear()
            updateClearEnabled()
            refreshBrowser()
            browser.scrollTo(EmojiCategory.SMILEYS_PEOPLE)
            categories.setSelected(EmojiCategory.SMILEYS_PEOPLE)
        }
        categories.onSearchRequested = {
            feedback(KeyboardHapticType.CONTROL)
            controller.begin()
        }
        categories.onKaomojiRequested = {
            feedback(KeyboardHapticType.CONTROL)
            onKaomojiRequested()
        }
        categories.onCategoryRequested = browser::scrollTo
        searchHeader.onSearchRequested = controller::begin
        searchHeader.onClearRequested = controller::clear
        searchHeader.onCancelRequested = controller::cancel
        browser.onEmojiSelected = ::select
        browser.onCategoryChanged = categories::setSelected
        search.onEmojiSelected = { select(it, it.category) }
        search.onInput = controller::input
        search.onSpace = controller::space
        search.onBackspace = controller::backspace
        search.onDone = controller::done
        search.onCancel = controller::cancel
    }

    private fun select(item: EmojiItem, sourceCategory: EmojiCategory) {
        feedback(KeyboardHapticType.KEY_PRESS)
        if (EmojiRecentsStore.shouldRecord(sourceCategory)) {
            recents.record(item.glyph)
            updateClearEnabled()
            refreshBrowser()
        }
        onEmojiSelected(item.glyph)
    }

    private fun refreshBrowser() = browser.submit(catalog, recents.glyphs())

    private fun updateClearEnabled() = toolbar.updateClearEnabled(recents.glyphs().isNotEmpty())

    private fun renderSearch(state: EmojiSearchState) {
        if (!::palette.isInitialized) return
        val browsing = state.mode == EmojiSearchMode.BROWSING
        browser.visibility = if (browsing) VISIBLE else GONE
        search.visibility = if (browsing) GONE else VISIBLE
        toolbar.visibility = if (browsing) VISIBLE else GONE
        categories.visibility = if (browsing) VISIBLE else GONE
        searchHeader.visibility = if (browsing) GONE else VISIBLE
        searchHeader.render(state, palette)
        search.render(state, index.search(state.query), palette)
    }

    private fun feedback(type: KeyboardHapticType) {
        KeyboardHaptics.perform(this, type)
        KeyboardSounds.perform(this, type)
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun matchParent() = FrameLayout.LayoutParams(-1, -1)
}
