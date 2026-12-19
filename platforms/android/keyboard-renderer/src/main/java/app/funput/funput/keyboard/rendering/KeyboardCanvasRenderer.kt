package app.funput.funput.keyboard.rendering

import app.funput.funput.keyboard.suggestion.SuggestionBand
import app.funput.funput.keyboard.suggestion.SuggestionChip
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import app.funput.funput.keyboard.interaction.PressedKeyState
import app.funput.funput.keyboard.KeyboardClipboardHint
import app.funput.funput.keyboard.layout.ResolvedKeyboard
import app.funput.funput.keyboard.layout.KeyboardSizingProfile
import app.funput.funput.keyboard.model.KeyboardEnterAction
import app.funput.funput.keyboard.model.KeyboardLanguage
import app.funput.funput.keyboard.model.ShiftState
import app.funput.funput.keyboard.model.SpacebarLogo
import app.funput.funput.theme.KeyboardKeySurfaceStyle
import app.funput.funput.theme.KeyboardTheme
import app.funput.funput.theme.KeyboardThemeBackgroundImage
import app.funput.funput.theme.LocalKeyboardThemeCatalog
import app.funput.funput.keyboard.popover.rendering.KeyPopupLayout
import app.funput.funput.keyboard.popover.rendering.KeyPopupRenderer
import app.funput.funput.keyboard.rendering.liquid.LiquidGlassBackdropPainter
import app.funput.funput.keyboard.interaction.KeyboardSurfaceInteraction
import app.funput.funput.keyboard.layout.ResolvedKey
import app.funput.funput.keyboard.model.KeyRole
import app.funput.funput.keyboard.rendering.microphone.VoiceWaveRenderer
import app.funput.funput.keyboard.utility.KeyboardVoiceWaveState
import androidx.core.graphics.withSave

/** Draws a fully resolved keyboard without owning Android view state. */
internal class KeyboardCanvasRenderer(resources: Resources) {
    private val metrics = RenderMetrics(resources)
    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val toolbarPillFill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val toolbarPillBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val toolbarPillRect = RectF()
    private val keyRenderer = KeyRenderer(metrics)
    private val keyPopupRenderer = KeyPopupRenderer(metrics)
    private val suggestionBarRenderer = SuggestionBarRenderer(metrics)
    private val backgroundImageRenderer = KeyboardBackgroundImageRenderer()
    private val liquidGlassBackdrop = LiquidGlassBackdropPainter()
    private val voiceWave = VoiceWaveRenderer(metrics)
    private var theme: KeyboardTheme = LocalKeyboardThemeCatalog.defaultTheme.theme

    var voiceWaveState: KeyboardVoiceWaveState
        get() = voiceWave.state
        set(value) { voiceWave.state = value }

    /** The spacebar centre logo picked in Settings; read on every frame, never cached in a layout. */
    var spacebarLogo: SpacebarLogo = SpacebarLogo.Default
    var spacebarCustomText: String = ""

    // Reused for every faded layer instead of allocating a RectF per key per frame.
    private val fadedBounds = RectF()

    /** True while the voice wave is engaged or still retracting into the microphone. */
    val voiceWaveNeedsFrame: Boolean get() = voiceWave.needsFrame

    fun resetVoiceWave() = voiceWave.reset()

    fun updateTheme(theme: KeyboardTheme, width: Int, height: Int) {
        this.theme = theme
        keyRenderer.updateTheme(theme, width, height)
        suggestionBarRenderer.updateTheme(theme)
        keyPopupRenderer.updateTheme(theme)
        voiceWave.updateTheme(theme)
        liquidGlassBackdrop.updateTheme(theme, width, height)
        if (width > 0 && height > 0) {
            if (theme.backgroundStartColor == theme.backgroundEndColor) {
                backgroundPaint.shader = null
                backgroundPaint.color = theme.backgroundStartColor
            } else {
                val direction = theme.backgroundGradientDirection
                backgroundPaint.shader = LinearGradient(
                    direction.startX * width,
                    direction.startY * height,
                    direction.endX * width,
                    direction.endY * height,
                    theme.backgroundStartColor,
                    theme.backgroundEndColor,
                    Shader.TileMode.CLAMP,
                )
            }
        }
    }

    fun updateSizing(profile: KeyboardSizingProfile) {
        metrics.updateLabelScale(profile.labelScale)
    }

    fun draw(
        canvas: Canvas,
        width: Int,
        height: Int,
        keyboard: ResolvedKeyboard,
        backgroundImage: KeyboardThemeBackgroundImage?,
        backgroundBitmap: Bitmap?,
        suggestions: List<SuggestionChip>,
        clipboardHint: KeyboardClipboardHint?,
        pressedKeys: PressedKeyState,
        shiftState: ShiftState,
        language: KeyboardLanguage,
        enterAction: KeyboardEnterAction,
        showsKeyPreviews: Boolean,
    ) {
        voiceWave.advance()
        val reveal = voiceWave.reveal
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), backgroundPaint)
        liquidGlassBackdrop.draw(canvas, width, height)
        backgroundImageRenderer.draw(canvas, backgroundBitmap, backgroundImage, width, height)
        val interaction = pressedKeys as? KeyboardSurfaceInteraction
        keyboard.suggestionBar?.let { bar ->
            drawToolbarPill(canvas, bar.bounds)
            if (bar.suggestionsEnabled && reveal < 1f) {
                // A long press swaps the candidates for the word's actions until it closes.
                val segments = interaction?.suggestionActionSegments(keyboard)?.takeIf { it.isNotEmpty() }
                    ?: SuggestionBand.chips(suggestions, bar.suggestionsBounds)
                // Suggestions yield the toolbar row to the voice wave as it slides out.
                drawFaded(canvas, reveal, bar.suggestionsBounds.let {
                    fadedBounds.apply { set(it.left, it.top, it.right, it.bottom) }
                }) {
                    suggestionBarRenderer.draw(canvas, bar.suggestionsBounds, segments, pressedKeys)
                }
            }
        }
        val clipboardOfferActive = clipboardHint != null
        fun drawKey(key: ResolvedKey) = keyRenderer.draw(
            canvas, key, theme, pressedKeys.isPressed(key.spec.id), shiftState, language,
            enterAction, clipboardOfferActive, spacebarLogo, spacebarCustomText,
        )
        // Toolbar icons the wave pushes away fade and slide right as it leaves the mic;
        // the microphone itself stays put — the wave is part of its own toolbar row.
        // Plain loops, no filter{}: this runs on every frame (each keystroke, and every
        // animation frame while the voice wave is out), so it must not allocate lists.
        for (key in keyboard.keys) {
            if (key.spec.role !in DisplacedToolbarRoles) continue
            // Menu tools are drawn below with their slide fade, except while the voice
            // wave owns the row and clipboard/emoji are its ✕/✓ controls.
            if (key.spec.role in MenuToolRoles && reveal <= 0f) continue
            if (reveal <= 0f) drawKey(key) else if (reveal < 1f) {
                canvas.withSave {
                    translate(reveal * key.bounds.width * 0.7f, 0f)
                    fadedBounds.set(key.bounds.left, key.bounds.top, key.bounds.right, key.bounds.bottom)
                    drawFaded(canvas, reveal, fadedBounds) { drawKey(key) }
                }
            }
        }
        keyboard.suggestionBar?.let { voiceWave.draw(canvas, it) }
        val menuReveal = keyboard.suggestionBar?.menuReveal ?: 0f
        for (key in keyboard.keys) {
            if (key.spec.role in DisplacedToolbarRoles &&
                !(key.spec.role in MenuToolRoles && reveal <= 0f)) continue
            // While the hologram slides/grows the voice renderer draws the mic
            // itself; the static toolbar mic would double-draw at its slot.
            if (key.spec.role == KeyRole.MICROPHONE && reveal > 0f) continue
            // Menu tools fade in as they slide out of the menu key.
            if (key.spec.role in MenuToolRoles && menuReveal > 0f && menuReveal < 1f) {
                fadedBounds.set(key.bounds.left, key.bounds.top, key.bounds.right, key.bounds.bottom)
                drawAlpha(canvas, menuReveal, fadedBounds) { drawKey(key) }
            } else {
                drawKey(key)
            }
        }
        val alternatePreview = interaction?.alternatePreview
        keyboard.keys.forEach { key ->
            if (alternatePreview == null && pressedKeys.isPressed(key.spec.id) &&
                KeyPopupLayout.isEligible(key, showsKeyPreviews)) {
                keyPopupRenderer.draw(canvas, key, width.toFloat(), theme, shiftState)
            }
        }
    }

    /** Draws [block] at alpha 1 - [reveal]; plain draw when the wave is fully retracted. */
    private inline fun drawFaded(canvas: Canvas, reveal: Float, bounds: RectF, block: () -> Unit) {
        if (reveal <= 0f) { block(); return }
        drawAlpha(canvas, 1f - reveal, bounds, block)
    }

    private inline fun drawAlpha(canvas: Canvas, alpha: Float, bounds: RectF, block: () -> Unit) {
        val layer = canvas.saveLayerAlpha(bounds, (alpha.coerceIn(0f, 1f) * 255).toInt())
        block()
        canvas.restoreToCount(layer)
    }

    /**
     * The toolbar is its own Liquid Glass pill, sitting just above the key block with a
     * small separating slit, so it reads as a floating control bar rather than another
     * key row (demo Giang approved 2026-12-19).
     */
    private fun drawToolbarPill(canvas: Canvas, bounds: app.funput.funput.keyboard.layout.KeyBounds) {
        if (theme.keySurfaceStyle == KeyboardKeySurfaceStyle.FLAT) return
        // Keep the whole pill, border included, inside the toolbar bounds:
        // expanding it made the bar look taller than the icons it carries.
        toolbarPillBorder.strokeWidth = metrics.dp(1f)
        val inset = toolbarPillBorder.strokeWidth / 2f
        toolbarPillRect.set(bounds.left + inset, bounds.top + inset, bounds.right - inset, bounds.bottom - inset)
        val radius = toolbarPillRect.height() / 2f
        toolbarPillFill.color = (theme.accentColor and 0x00FFFFFF) or (0x0F shl 24)
        canvas.drawRoundRect(toolbarPillRect, radius, radius, toolbarPillFill)
        toolbarPillBorder.color = (theme.accentColor and 0x00FFFFFF) or (0x42 shl 24)
        canvas.drawRoundRect(toolbarPillRect, radius, radius, toolbarPillBorder)
    }

    private companion object {
        val DisplacedToolbarRoles = setOf(
            KeyRole.PLACEMENT, KeyRole.CLIPBOARD, KeyRole.EDIT, KeyRole.EMOJI, KeyRole.SYSTEM_INPUT_METHOD,
        )
        val MenuToolRoles = setOf(KeyRole.EDIT, KeyRole.CLIPBOARD, KeyRole.EMOJI)
    }
}
