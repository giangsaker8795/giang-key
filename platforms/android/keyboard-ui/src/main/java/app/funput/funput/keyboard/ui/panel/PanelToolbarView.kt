package app.funput.funput.keyboard.ui.panel

import android.content.Context
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal enum class PanelToolbarIcon { SMILE, KAOMOJI }

/**
 * Top toolbar for Smile/Kaomoji: the top-left icon returns to letters, Xoá is
 * the only icon button on the right, and there is no bottom ABC bar.
 */
internal class PanelToolbarView(
    context: Context,
    private val title: String,
    private val subtitle: String,
    private val returnDescription: String,
    private val deleteDescription: String,
    private val icon: PanelToolbarIcon,
) : KeyboardPanelComposeView(context) {
    var onReturn: () -> Unit = {}
    var onDelete: () -> Unit = {}
    private var palette by mutableStateOf<KeyboardPanelPalette?>(null)

    init { setContent { Content() } }

    fun updatePalette(value: KeyboardPanelPalette) { palette = value }

    @Composable
    private fun Content() {
        val colors = palette ?: return
        Row(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 6.dp)) {
            PanelHeader(
                colors, title, subtitle,
                icon = { color ->
                    when (icon) {
                        PanelToolbarIcon.SMILE -> SmileGlyph(color)
                        PanelToolbarIcon.KAOMOJI -> KaomojiGlyph(color)
                    }
                },
                onIconClick = onReturn,
                iconDescription = returnDescription,
            ) {
                PanelIconButton(colors, deleteDescription, onClick = onDelete) { color ->
                    BackspaceGlyph(color)
                }
            }
        }
    }
}

@Composable
private fun KaomojiGlyph(color: Color) {
    androidx.compose.foundation.text.BasicText(
        "(^_^)",
        style = androidx.compose.ui.text.TextStyle(
            color, fontSize = 10.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
        ),
        maxLines = 1,
    )
}
