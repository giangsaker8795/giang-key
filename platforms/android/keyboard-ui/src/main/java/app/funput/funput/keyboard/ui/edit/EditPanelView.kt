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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.funput.funput.keyboard.KeyboardHapticType
import app.funput.funput.keyboard.KeyboardHaptics
import app.funput.funput.keyboard.KeyboardSounds
import app.funput.funput.keyboard.ui.R
import app.funput.funput.keyboard.ui.panel.KeyboardPanelComposeView
import app.funput.funput.keyboard.ui.panel.KeyboardPanelPalette
import app.funput.funput.theme.KeyboardTheme

/**
 * Text-editing panel (cursor arrows, select, copy/cut/paste...). Glass rounded
 * cards on the panel palette, same radii/accents as the clipboard panel so the
 * Graphite AI look stays consistent across toolbar functions.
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
        Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Card(colors, Modifier.weight(1f)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Key(colors, "↑", stringResource(R.string.edit_up)) {
                            act(if (selecting) KeyboardEditAction.EXTEND_UP else KeyboardEditAction.UP)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Key(colors, "←", stringResource(R.string.edit_left)) {
                                act(if (selecting) KeyboardEditAction.EXTEND_LEFT else KeyboardEditAction.LEFT)
                            }
                            Key(colors, stringResource(R.string.edit_select),
                                stringResource(R.string.edit_select), active = selecting) {
                                feedback(); selecting = !selecting
                            }
                            Key(colors, "→", stringResource(R.string.edit_right)) {
                                act(if (selecting) KeyboardEditAction.EXTEND_RIGHT else KeyboardEditAction.RIGHT)
                            }
                        }
                        Key(colors, "↓", stringResource(R.string.edit_down)) {
                            act(if (selecting) KeyboardEditAction.EXTEND_DOWN else KeyboardEditAction.DOWN)
                        }
                    }
                }
                Card(colors, Modifier.weight(1f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Key(colors, stringResource(R.string.edit_select_all),
                                stringResource(R.string.edit_select_all), Modifier.weight(1f)) {
                                act(KeyboardEditAction.SELECT_ALL)
                            }
                            Key(colors, stringResource(R.string.edit_copy),
                                stringResource(R.string.edit_copy), Modifier.weight(1f)) {
                                act(KeyboardEditAction.COPY)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Key(colors, stringResource(R.string.edit_cut),
                                stringResource(R.string.edit_cut), Modifier.weight(1f)) {
                                act(KeyboardEditAction.CUT)
                            }
                            Key(colors, stringResource(R.string.edit_paste),
                                stringResource(R.string.edit_paste), Modifier.weight(1f)) {
                                act(KeyboardEditAction.PASTE)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Key(colors, "⌫", stringResource(R.string.edit_delete), Modifier.weight(1f)) {
                                act(KeyboardEditAction.DELETE)
                            }
                            Key(colors, "⏎", stringResource(R.string.edit_enter), Modifier.weight(1f)) {
                                act(KeyboardEditAction.ENTER)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Key(colors, stringResource(R.string.edit_home),
                                stringResource(R.string.edit_home), Modifier.weight(1f)) {
                                act(KeyboardEditAction.HOME)
                            }
                            Key(colors, stringResource(R.string.edit_end),
                                stringResource(R.string.edit_end), Modifier.weight(1f)) {
                                act(KeyboardEditAction.END)
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
                Key(colors, "ABC", stringResource(R.string.clipboard_return)) {
                    feedback(); onReturn()
                }
                BasicText(stringResource(R.string.edit_title),
                    Modifier.padding(start = 12.dp),
                    TextStyle(Color(colors.readable(colors.secondaryLabel)), 13.sp,
                        fontWeight = FontWeight.Medium))
            }
        }
    }

    @Composable
    private fun Card(colors: KeyboardPanelPalette, modifier: Modifier, content: @Composable () -> Unit) {
        Box(modifier.background(Color(colors.solidSurface(colors.buttonSurface)), RoundedCornerShape(14.dp))
            .border(1.dp, Color(colors.accent).copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .padding(10.dp), contentAlignment = Alignment.Center) { content() }
    }

    @Composable
    private fun Key(
        colors: KeyboardPanelPalette, label: String, description: String,
        modifier: Modifier = Modifier, active: Boolean = false, onClick: () -> Unit,
    ) {
        val shape = RoundedCornerShape(10.dp)
        Box(modifier.height(42.dp)
            .background(
                if (active) Color(colors.accent) else Color(colors.solidSurface(colors.searchSurface)),
                shape,
            )
            .border(1.dp, Color(colors.accent).copy(alpha = if (active) 0.9f else 0.25f), shape)
            .semantics { contentDescription = description }
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center) {
            BasicText(label, style = TextStyle(
                if (active) Color.White else Color(colors.readableOn(colors.searchSurface, colors.label)),
                14.sp, fontWeight = FontWeight.Medium,
            ))
        }
    }
}

private val app.funput.funput.theme.KeyboardThemeGradientDirection.androidOrientation
    get() = when (this) {
        app.funput.funput.theme.KeyboardThemeGradientDirection.HORIZONTAL -> GradientDrawable.Orientation.LEFT_RIGHT
        app.funput.funput.theme.KeyboardThemeGradientDirection.VERTICAL -> GradientDrawable.Orientation.TOP_BOTTOM
        app.funput.funput.theme.KeyboardThemeGradientDirection.DIAGONAL_DOWN -> GradientDrawable.Orientation.TL_BR
        app.funput.funput.theme.KeyboardThemeGradientDirection.DIAGONAL_UP -> GradientDrawable.Orientation.TR_BL
    }
