package app.funput.funput.keyboard.ui.clipboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.funput.funput.keyboard.ui.R
import app.funput.funput.keyboard.ui.clipboard.row.ClipboardSwipeRow
import app.funput.funput.keyboard.ui.panel.BackspaceGlyph
import app.funput.funput.keyboard.ui.panel.ClipboardGlyph
import app.funput.funput.keyboard.ui.panel.KeyboardPanelPalette
import app.funput.funput.keyboard.ui.panel.PanelHeader
import app.funput.funput.keyboard.ui.panel.PanelIconButton
import app.funput.funput.keyboard.ui.panel.TrashGlyph
import java.time.Instant

/**
 * Clipboard panel, Giang demo duyệt 2026-12-19: no on/off switch and no bottom
 * ABC bar. The top-left icon returns to letters; Xoá/Xoá hết live in the top
 * toolbar. Entries are glass cards, pinned cards accent-edged with a GHIM badge.
 * All colours/radius come from the theme palette (A/B/C stay in sync).
 */
@Composable
internal fun ClipboardPanelContent(
    entries: List<KeyboardClipboardEntry>, loading: Boolean, historyEnabled: Boolean, now: Instant,
    palette: KeyboardPanelPalette, reset: Int,
    onSelect: (KeyboardClipboardEntry) -> Unit, onPin: (KeyboardClipboardEntry) -> Unit,
    onRemove: (KeyboardClipboardEntry) -> Unit, onClear: () -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onDelete: () -> Unit, onReturn: () -> Unit,
) {
    var revealedId by remember { mutableStateOf<java.util.UUID?>(null) }
    val listState = rememberLazyListState()
    LaunchedEffect(reset) { listState.scrollToItem(0); revealedId = null }
    LaunchedEffect(entries) {
        if (entries.none { it.id == revealedId }) revealedId = null
    }
    Column(
        Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PanelHeader(
            palette,
            stringResource(R.string.clipboard_title),
            stringResource(R.string.clipboard_subtitle),
            icon = { color -> ClipboardGlyph(color) },
            onIconClick = onReturn,
            iconDescription = stringResource(R.string.clipboard_return),
            showReturnBadge = true,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PanelIconButton(
                    palette, stringResource(R.string.clipboard_delete),
                    onClick = onDelete,
                ) { color -> BackspaceGlyph(color) }
                PanelIconButton(
                    palette, stringResource(R.string.clipboard_clear_all),
                    enabled = entries.isNotEmpty() && historyEnabled,
                    danger = true, onClick = onClear,
                ) { color -> TrashGlyph(color, clearAll = true) }
            }
        }
        Box(Modifier.weight(1f)) {
            when {
                !historyEnabled -> Disabled(palette) { onEnabledChange(true) }
                loading -> Empty(stringResource(R.string.clipboard_loading), null, palette)
                entries.isEmpty() -> Empty(
                    stringResource(R.string.clipboard_empty_title),
                    stringResource(R.string.clipboard_empty_detail), palette,
                )
                else -> LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    clipboardGroups(entries).forEach { group ->
                        stickyHeader(group.pinned) { Header(group.pinned, palette) }
                        items(group.entries.size, key = { group.entries[it].id }) { index ->
                            val entry = group.entries[index]
                            ClipboardSwipeRow(
                                entry, now, palette, revealedId == entry.id,
                                onReveal = { reveal ->
                                    revealedId = if (reveal) entry.id else revealedId.takeUnless { it == entry.id }
                                },
                                onSelect = { if (revealedId == null) onSelect(entry) else revealedId = null },
                                onPin = { onPin(entry) }, onRemove = { onRemove(entry) },
                                onPreview = {
                                    if (revealedId == null) onPin(entry) else revealedId = null
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(pinned: Boolean, palette: KeyboardPanelPalette) {
    BasicText(
        stringResource(if (pinned) R.string.clipboard_pinned else R.string.clipboard_recent),
        Modifier.fillMaxWidth().background(Color(palette.backgroundStart))
            .padding(start = 2.dp, top = 2.dp, bottom = 1.dp),
        TextStyle(Color(palette.readable(palette.secondaryLabel)), 11.5.sp, fontWeight = FontWeight.Medium),
    )
}

@Composable
private fun Empty(title: String, detail: String?, palette: KeyboardPanelPalette) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        BasicText(
            title, Modifier.fillMaxWidth(),
            TextStyle(
                Color(palette.readable(palette.label)), 15.sp,
                fontWeight = FontWeight.Medium, textAlign = TextAlign.Center,
            ),
        )
        detail?.let {
            BasicText(
                it, Modifier.fillMaxWidth().padding(top = 6.dp),
                TextStyle(
                    Color(palette.readable(palette.secondaryLabel)), 13.sp,
                    textAlign = TextAlign.Center,
                ),
            )
        }
    }
}

@Composable
private fun Disabled(palette: KeyboardPanelPalette, onEnable: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        BasicText(
            stringResource(R.string.clipboard_disabled_title), Modifier.fillMaxWidth(),
            TextStyle(
                Color(palette.readable(palette.label)), 15.sp,
                fontWeight = FontWeight.Medium, textAlign = TextAlign.Center,
            ),
        )
        BasicText(
            stringResource(R.string.clipboard_disabled_detail),
            Modifier.fillMaxWidth().padding(top = 6.dp),
            TextStyle(
                Color(palette.readable(palette.secondaryLabel)), 13.sp,
                textAlign = TextAlign.Center,
            ),
        )
        Box(
            Modifier.padding(top = 16.dp)
                .background(Color(palette.accent), RoundedCornerShape(20.dp))
                .clickable(onClick = onEnable)
                .padding(horizontal = 22.dp, vertical = 10.dp),
        ) {
            BasicText(
                stringResource(R.string.clipboard_enable),
                style = TextStyle(
                    Color(palette.readableOn(palette.accent, palette.accentLabel)),
                    14.sp, fontWeight = FontWeight.SemiBold,
                ),
            )
        }
    }
}
