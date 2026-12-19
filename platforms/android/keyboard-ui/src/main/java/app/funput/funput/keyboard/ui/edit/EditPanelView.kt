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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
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
    var onPinnedTemplate: (PinnedShortcutTemplate) -> Unit = {}
    var pinnedTemplates by mutableStateOf<List<PinnedShortcutTemplate>>(emptyList())
    var onReturn: () -> Unit = {}
    var hapticsEnabled: Boolean
        get() = isHapticFeedbackEnabled
        set(value) { isHapticFeedbackEnabled = value }
    var soundsEnabled: Boolean
        get() = isSoundEffectsEnabled
        set(value) { isSoundEffectsEnabled = value }
    private var palette by mutableStateOf<KeyboardPanelPalette?>(null)
    private var selecting by mutableStateOf(false)
    private var tab by mutableStateOf(0)

    /** True in Facebook/Zalo/Messenger-like apps that drop text spans. */
    var plainTextApp by mutableStateOf(false)

    init { setContent { Content() } }

    fun updateTheme(theme: KeyboardTheme) {
        palette = KeyboardPanelPalette.from(theme)
        background = GradientDrawable(
            theme.backgroundGradientDirection.androidOrientation,
            intArrayOf(theme.backgroundStartColor, theme.backgroundEndColor),
        )
    }

    fun reset() { selecting = false; tab = 0 }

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
                onIconClick = { feedback(); onReturn() },
                iconDescription = stringResource(R.string.edit_return_abc),
            ) {
                PanelCloseButton(colors, stringResource(R.string.edit_close)) {
                    feedback(); onReturn()
                }
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Key(
                    colors, stringResource(R.string.edit_tab_edit),
                    stringResource(R.string.edit_tab_edit), Modifier.weight(1f),
                    active = tab == 0, toggle = true,
                ) { feedback(); tab = 0 }
                Key(
                    colors, stringResource(R.string.edit_tab_format),
                    stringResource(R.string.edit_tab_format), Modifier.weight(1f),
                    active = tab == 1, toggle = true,
                ) { feedback(); tab = 1 }
                Key(
                    colors, stringResource(R.string.edit_tab_templates),
                    stringResource(R.string.edit_tab_templates), Modifier.weight(1f),
                    active = tab == 2, toggle = true,
                ) { feedback(); tab = 2 }
            }
            if (tab == 2) {
                TemplatesContent(colors, Modifier.fillMaxWidth().weight(1f))
            } else if (tab == 1) {
                FormatContent(colors, Modifier.fillMaxWidth().weight(1f))
            } else Row(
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
        }
    }

    /** Pinned quick templates: tap to insert, max 8 from Settings → Gõ tắt. */
    @Composable
    private fun TemplatesContent(colors: KeyboardPanelPalette, modifier: Modifier) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (pinnedTemplates.isEmpty()) {
                BasicText(
                    stringResource(R.string.edit_templates_empty),
                    style = TextStyle(Color(colors.readable(colors.secondaryLabel)), 13.sp),
                )
            } else {
                pinnedTemplates.take(8).chunked(2).forEach { rowTemplates ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowTemplates.forEach { template ->
                            Key(
                                colors,
                                "📌 " + template.trigger,
                                template.expansion.replace('\n', ' '),
                                Modifier.weight(1f),
                            ) {
                                feedback()
                                onPinnedTemplate(template)
                            }
                        }
                        if (rowTemplates.size == 1) Box(Modifier.weight(1f)) {}
                    }
                }
                BasicText(
                    stringResource(R.string.edit_templates_hint),
                    style = TextStyle(Color(colors.readable(colors.secondaryLabel)), 11.5.sp),
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    /** Format tab: span formatting for rich-text apps, plain-text tools everywhere. */
    @Composable
    private fun FormatContent(colors: KeyboardPanelPalette, modifier: Modifier) {
        val rich = !plainTextApp
        Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Key(colors, "B", stringResource(R.string.format_bold), Modifier.weight(1f),
                    enabled = rich) { act(KeyboardEditAction.BOLD) }
                Key(colors, "I", stringResource(R.string.format_italic), Modifier.weight(1f),
                    enabled = rich, fontStyle = FontStyle.Italic) { act(KeyboardEditAction.ITALIC) }
                Key(colors, "U", stringResource(R.string.format_underline), Modifier.weight(1f),
                    enabled = rich, textDecoration = TextDecoration.Underline) {
                    act(KeyboardEditAction.UNDERLINE)
                }
                Key(colors, "S", stringResource(R.string.format_strikethrough), Modifier.weight(1f),
                    enabled = rich, textDecoration = TextDecoration.LineThrough) {
                    act(KeyboardEditAction.STRIKETHROUGH)
                }
                Key(colors, "A-", stringResource(R.string.format_size_down), Modifier.weight(1f),
                    enabled = rich) { act(KeyboardEditAction.SIZE_DOWN) }
                Key(colors, "A+", stringResource(R.string.format_size_up), Modifier.weight(1f),
                    enabled = rich) { act(KeyboardEditAction.SIZE_UP) }
                Key(colors, "Tx", stringResource(R.string.format_clear), Modifier.weight(1f),
                    enabled = rich) { act(KeyboardEditAction.CLEAR_FORMAT) }
            }
            Row(
                Modifier.fillMaxWidth().height(42.dp)
                    .background(
                        Color(colors.solidSurface(colors.searchSurface)),
                        RoundedCornerShape(colors.cornerRadiusDp.dp),
                    )
                    .border(
                        1.dp, Color(colors.accent).copy(alpha = 0.22f),
                        RoundedCornerShape(colors.cornerRadiusDp.dp),
                    )
                    .alpha(if (rich) 1f else 0.35f)
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val swatches = listOf(
                    0xFFE53935 to KeyboardEditAction.COLOR_RED,
                    0xFFFB8C00 to KeyboardEditAction.COLOR_ORANGE,
                    0xFF43A047 to KeyboardEditAction.COLOR_GREEN,
                    0xFF1E88E5 to KeyboardEditAction.COLOR_BLUE,
                    0xFF8E24AA to KeyboardEditAction.COLOR_PURPLE,
                    0xFFD81B60 to KeyboardEditAction.COLOR_PINK,
                    0xFF212121 to KeyboardEditAction.COLOR_BLACK,
                )
                swatches.forEach { (argb, action) ->
                    Box(
                        Modifier.width(30.dp).height(30.dp)
                            .background(Color(argb), RoundedCornerShape(15.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(15.dp))
                            .semantics {
                                contentDescription = "Màu chữ"
                                role = Role.Button
                            }
                            .clickable(enabled = rich) { act(action) },
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Key(colors, "≡←", stringResource(R.string.format_align_left), Modifier.weight(1f),
                    enabled = rich) { act(KeyboardEditAction.ALIGN_LEFT) }
                Key(colors, "≡", stringResource(R.string.format_align_center), Modifier.weight(1f),
                    enabled = rich) { act(KeyboardEditAction.ALIGN_CENTER) }
                Key(colors, "→≡", stringResource(R.string.format_align_right), Modifier.weight(1f),
                    enabled = rich) { act(KeyboardEditAction.ALIGN_RIGHT) }
                Key(colors, "• Danh sách", stringResource(R.string.format_bullet),
                    Modifier.weight(1.6f)) { act(KeyboardEditAction.BULLET_LIST) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Key(colors, "> Trích dẫn", stringResource(R.string.format_quote),
                    Modifier.weight(1f)) { act(KeyboardEditAction.QUOTE) }
                Key(colors, "HOA", stringResource(R.string.format_uppercase),
                    Modifier.weight(1f)) { act(KeyboardEditAction.UPPERCASE) }
            }
            BasicText(
                stringResource(
                    if (rich) R.string.format_hint else R.string.format_plain_app,
                ),
                style = TextStyle(Color(colors.readable(colors.secondaryLabel)), 11.5.sp),
                maxLines = 2, overflow = TextOverflow.Ellipsis,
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
        enabled: Boolean = true,
        fontStyle: FontStyle = FontStyle.Normal,
        textDecoration: TextDecoration? = null,
        onClick: () -> Unit,
    ) {
        KeyBox(colors, description, modifier, active, toggle, enabled, onClick) {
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
                    fontStyle = fontStyle,
                    textDecoration = textDecoration,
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
        KeyBox(colors, description, modifier, active = false, toggle = false, enabled = true, onClick = { act(action) }) {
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
        enabled: Boolean,
        onClick: () -> Unit,
        content: @Composable () -> Unit,
    ) {
        val shape = RoundedCornerShape(colors.cornerRadiusDp.dp)
        Box(
            modifier.height(42.dp).alpha(if (enabled) 1f else 0.35f)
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
                .clickable(enabled = enabled, onClick = onClick)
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
