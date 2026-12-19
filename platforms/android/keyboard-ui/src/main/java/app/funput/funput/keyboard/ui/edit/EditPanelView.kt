package app.funput.funput.keyboard.ui.edit

import android.content.Context
import android.graphics.drawable.GradientDrawable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.funput.funput.keyboard.KeyboardHapticType
import app.funput.funput.keyboard.KeyboardHaptics
import app.funput.funput.keyboard.KeyboardSounds
import app.funput.funput.keyboard.ui.R
import app.funput.funput.keyboard.ui.panel.EditCursorGlyph
import app.funput.funput.keyboard.ui.panel.KeyboardPanelComposeView
import app.funput.funput.keyboard.ui.panel.KeyboardPanelPalette
import app.funput.funput.keyboard.ui.panel.LineEdgeGlyph
import app.funput.funput.keyboard.ui.panel.PanelBottomBar
import app.funput.funput.keyboard.ui.panel.PanelCloseButton
import app.funput.funput.keyboard.ui.panel.PanelHeader
import app.funput.funput.theme.KeyboardTheme

/**
 * Text-editing panel (cursor arrows, select, copy/cut/paste...), Giang demo
 * duyệt 2026-12-19: header with the cursor icon chip, arrow cluster with Chọn
 * in the middle, even action grid, ABC pill bottom bar. Đầu/Cuối are line-edge
 * icons (Giang 2026-12-19) with the words kept as accessibility labels.
 * Colours/radius come from the theme palette, in sync across A/B/C.
 */
internal class EditPanelView(context: Context) : KeyboardPanelComposeView(context) {
    var onAction: (KeyboardEditAction) -> Unit = {}
    var onReturn: () -> Unit = {}
    var hapticsEnabled: Boolean
        get() = isHapticFeedbackEnabled
        set(value) { isHapticFeedbackEnabled = value }
    var soundsEnabled: Boolean
        get() = isSoundEffectsEnabled
        set(value) { isSoundEffectsEnabled = value }
    private var palette by mutableStateOf<KeyboardPanelPalette?>(null)
    private var selecting by mutableStateOf(false)

    init { setContent { Content() } }

    fun updateTheme(theme: KeyboardTheme) {
        palette = KeyboardPanelPalette.from(theme)
        background = GradientDrawable(
            theme.backgroundGradientDirection.androidOrientation,
            intArrayOf(theme.backgroundStartColor, theme.backgroundEndColor),
        )
    }

    fun reset() { selecting = false }

    private fun act(action: KeyboardEditAction) {
        feedback()
        onAction(action)
    }

    private fun feedback() {
        KeyboardHaptics.perform(this, KeyboardHapticType.CONTROL)
        KeyboardSounds.perform(this, KeyboardHapticType.CONTROL)
    }

    @Composable
    private fun Content() {
        val colors = palette ?: return
        Column(
            Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PanelHeader(
                colors,
                stringResource(R.string.edit_title),
                stringResource(R.string.edit_subtitle),
                icon = { color -> EditCursorGlyph(color) },
            ) {
                PanelCloseButton(colors, stringResource(R.string.edit_close)) {
                    feedback(); onReturn()
                }
            }
            Row(
                Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Card(colors, Modifier.weight(1f)) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Key(colors, "↑", stringResource(R.string.edit_up), Modifier.width(56.dp)) {
                            act(if (selecting) KeyboardEditAction.EXTEND_UP else KeyboardEditAction.UP)
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Key(colors, "←", stringResource(R.string.edit_left), Modifier.width(48.dp)) {
                                act(if (selecting) KeyboardEditAction.EXTEND_LEFT else KeyboardEditAction.LEFT)
                            }
                            Key(
                                colors, stringResource(R.string.edit_select),
                                stringResource(R.string.edit_select),
                                Modifier.width(62.dp), active = selecting, toggle = true,
                            ) {
                                feedback(); selecting = !selecting
                            }
                            Key(colors, "→", stringResource(R.string.edit_right), Modifier.width(48.dp)) {
                                act(if (selecting) KeyboardEditAction.EXTEND_RIGHT else KeyboardEditAction.RIGHT)
                            }
                        }
                        Key(colors, "↓", stringResource(R.string.edit_down), Modifier.width(56.dp)) {
                            act(if (selecting) KeyboardEditAction.EXTEND_DOWN else KeyboardEditAction.DOWN)
                        }
                    }
                }
                Card(colors, Modifier.weight(1f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Key(
                                colors, stringResource(R.string.edit_select_all),
                                stringResource(R.string.edit_select_all), Modifier.weight(1f),
                            ) { act(KeyboardEditAction.SELECT_ALL) }
                            Key(
                                colors, stringResource(R.string.edit_copy),
                                stringResource(R.string.edit_copy), Modifier.weight(1f),
                                accentText = true,
                            ) { act(KeyboardEditAction.COPY) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Key(
                                colors, stringResource(R.string.edit_cut),
                                stringResource(R.string.edit_cut), Modifier.weight(1f),
                            ) { act(KeyboardEditAction.CUT) }
                            Key(
                                colors, stringResource(R.string.edit_paste),
                                stringResource(R.string.edit_paste), Modifier.weight(1f),
                                accentText = true,
                            ) { act(KeyboardEditAction.PASTE) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Key(colors, "⌫", stringResource(R.string.edit_delete), Modifier.weight(1f)) {
                                act(KeyboardEditAction.DELETE)
                            }
                            Key(
                                colors, stringResource(R.string.edit_enter),
                                stringResource(R.string.edit_enter), Modifier.weight(1f),
                            ) { act(KeyboardEditAction.ENTER) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IconKey(
                                colors, stringResource(R.string.edit_home),
                                KeyboardEditAction.HOME, Modifier.weight(1f),
                            ) { color -> LineEdgeGlyph(color, toStart = true) }
                            IconKey(
                                colors, stringResource(R.string.edit_end),
                                KeyboardEditAction.END, Modifier.weight(1f),
                            ) { color -> LineEdgeGlyph(color, toStart = false) }
                        }
                    }
                }
            }
            PanelBottomBar(
                colors,
                stringResource(R.string.clipboard_return),
                stringResource(R.string.edit_hint),
                { feedback(); onReturn() },
            )
        }
    }

    @Composable
    private fun Card(
        colors: KeyboardPanelPalette,
        modifier: Modifier,
        content: @Composable () -> Unit,
    ) {
        val shape = RoundedCornerShape(colors.cornerRadiusDp.dp + 4.dp)
        Box(
            modifier.fillMaxSize()
                .background(Color(colors.cardSurface), shape)
                .border(1.dp, Color(colors.accent).copy(alpha = 0.28f), shape)
                .padding(10.dp),
            contentAlignment = Alignment.Center,
        ) { content() }
    }

    @Composable
    private fun Key(
        colors: KeyboardPanelPalette,
        label: String,
        description: String,
        modifier: Modifier = Modifier,
        active: Boolean = false,
        accentText: Boolean = false,
        toggle: Boolean = false,
        onClick: () -> Unit,
    ) {
        KeyBox(colors, description, modifier, active, toggle, onClick) {
            val color = when {
                active -> colors.readableOn(colors.accent, colors.accentLabel)
                accentText -> colors.readable(colors.accent, 3.0)
                else -> colors.readableOn(colors.searchSurface, colors.label)
            }
            BasicText(
                label,
                style = TextStyle(
                    Color(color), 14.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                ),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }

    /** Icon-only key (Đầu/Cuối); [description] stays as the accessibility label. */
    @Composable
    private fun IconKey(
        colors: KeyboardPanelPalette,
        description: String,
        action: KeyboardEditAction,
        modifier: Modifier = Modifier,
        glyph: @Composable (Color) -> Unit,
    ) {
        KeyBox(colors, description, modifier, active = false, toggle = false, onClick = { act(action) }) {
            glyph(Color(colors.readableOn(colors.searchSurface, colors.label)))
        }
    }

    @Composable
    private fun KeyBox(
        colors: KeyboardPanelPalette,
        description: String,
        modifier: Modifier,
        active: Boolean,
        toggle: Boolean,
        onClick: () -> Unit,
        content: @Composable () -> Unit,
    ) {
        val shape = RoundedCornerShape(colors.cornerRadiusDp.dp)
        Box(
            modifier.height(42.dp)
                .background(
                    if (active) Color(colors.accent)
                    else Color(colors.solidSurface(colors.searchSurface)),
                    shape,
                )
                .border(
                    1.dp,
                    Color(colors.accent).copy(alpha = if (active) 0.9f else 0.22f),
                    shape,
                )
                .semantics {
                    contentDescription = description
                    role = Role.Button
                    if (toggle) stateDescription = if (active) "Bật" else "Tắt"
                }
                .clickable(onClick = onClick)
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center,
        ) { content() }
    }
}

private val app.funput.funput.theme.KeyboardThemeGradientDirection.androidOrientation
    get() = when (this) {
        app.funput.funput.theme.KeyboardThemeGradientDirection.HORIZONTAL -> GradientDrawable.Orientation.LEFT_RIGHT
        app.funput.funput.theme.KeyboardThemeGradientDirection.VERTICAL -> GradientDrawable.Orientation.TOP_BOTTOM
        app.funput.funput.theme.KeyboardThemeGradientDirection.DIAGONAL_DOWN -> GradientDrawable.Orientation.TL_BR
        app.funput.funput.theme.KeyboardThemeGradientDirection.DIAGONAL_UP -> GradientDrawable.Orientation.TR_BL
    }
