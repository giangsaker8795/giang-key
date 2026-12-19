package app.funput.funput.keyboard.ui.kaomoji.panel

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.widget.LinearLayout
import app.funput.funput.keyboard.KeyboardHapticType
import app.funput.funput.keyboard.KeyboardHaptics
import app.funput.funput.keyboard.KeyboardSounds
import app.funput.funput.keyboard.model.KeyAction
import app.funput.funput.keyboard.ui.R
import app.funput.funput.keyboard.ui.kaomoji.browser.KaomojiBrowserView
import app.funput.funput.keyboard.ui.kaomoji.catalog.KaomojiCatalog
import app.funput.funput.keyboard.ui.kaomoji.catalog.KaomojiCatalogLoader
import app.funput.funput.keyboard.ui.kaomoji.catalog.KaomojiCategory
import app.funput.funput.keyboard.ui.kaomoji.catalog.KaomojiItem
import app.funput.funput.keyboard.ui.kaomoji.persistence.KaomojiRecentsStore
import app.funput.funput.keyboard.ui.panel.KeyboardPanelPalette
import app.funput.funput.keyboard.ui.panel.PanelToolbarIcon
import app.funput.funput.keyboard.ui.panel.PanelToolbarView
import app.funput.funput.theme.KeyboardTheme

internal class KaomojiPanelView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : LinearLayout(context, attrs) {
    var onKaomojiSelected: (String) -> Unit = {}
    var onLettersRequested: () -> Unit = {}
    var onEmojiRequested: () -> Unit = {}
    var onBackspaceRequested: (KeyAction) -> Unit = {}
    var hapticsEnabled: Boolean
        get() = isHapticFeedbackEnabled
        set(value) { isHapticFeedbackEnabled = value }
    var soundsEnabled: Boolean
        get() = isSoundEffectsEnabled
        set(value) { isSoundEffectsEnabled = value }
    private val toolbar = PanelToolbarView(
        context,
        context.getString(R.string.kaomoji_title),
        context.getString(R.string.kaomoji_subtitle),
        context.getString(R.string.kaomoji_return),
        context.getString(R.string.kaomoji_delete),
        context.getString(R.string.kaomoji_clear_recents),
        PanelToolbarIcon.KAOMOJI,
    )
    private val categories = KaomojiCategoryBarView(context)
    private val browser = KaomojiBrowserView(context)
    private val recents = KaomojiRecentsStore(context)
    private var catalog = KaomojiCatalog.Empty

    init {
        orientation = VERTICAL
        addView(toolbar, LayoutParams(LayoutParams.MATCH_PARENT, dp(54)))
        addView(categories, LayoutParams(LayoutParams.MATCH_PARENT, dp(38)))
        addView(browser, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
        wireActions()
        updateClearEnabled()
        KaomojiCatalogLoader.load(context) {
            catalog = it
            refreshBrowser()
        }
    }

    fun updateTheme(theme: KeyboardTheme) {
        val palette = KeyboardPanelPalette.from(theme)
        background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(palette.backgroundStart, palette.backgroundEnd),
        )
        toolbar.updatePalette(palette)
        categories.updatePalette(palette)
        browser.updatePalette(palette)
    }

    fun reset() {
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
            browser.scrollTo(KaomojiCategory.HAPPY)
            categories.setSelected(KaomojiCategory.HAPPY)
        }
        browser.onKaomojiSelected = ::select
        browser.onCategoryChanged = categories::setSelected
        categories.onCategoryRequested = browser::scrollTo
        categories.onEmojiRequested = {
            feedback(KeyboardHapticType.CONTROL)
            onEmojiRequested()
        }
    }

    private fun select(item: KaomojiItem) {
        feedback(KeyboardHapticType.KEY_PRESS)
        recents.record(item.text)
        updateClearEnabled()
        onKaomojiSelected(item.text)
        refreshBrowser()
    }

    private fun refreshBrowser() = browser.submit(catalog, recents.texts())

    private fun updateClearEnabled() = toolbar.updateClearEnabled(recents.texts().isNotEmpty())

    private fun feedback(type: KeyboardHapticType) {
        KeyboardHaptics.perform(this, type)
        KeyboardSounds.perform(this, type)
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
