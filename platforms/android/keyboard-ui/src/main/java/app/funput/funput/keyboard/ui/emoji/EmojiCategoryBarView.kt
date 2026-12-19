package app.funput.funput.keyboard.ui.emoji

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.funput.funput.keyboard.ui.R
import app.funput.funput.keyboard.ui.panel.KeyboardPanelComposeView
import app.funput.funput.keyboard.ui.panel.KeyboardPanelPalette

/**
 * Category pills directly under the Smile toolbar (approved demo). Search and
 * Kaomoji stay reachable here; there is no bottom ABC/backspace bar anymore.
 */
internal class EmojiCategoryBarView(context: Context) : KeyboardPanelComposeView(context) {
    var onSearchRequested: () -> Unit = {}
    var onKaomojiRequested: () -> Unit = {}
    var onCategoryRequested: (EmojiCategory) -> Unit = {}
    private var palette by mutableStateOf<KeyboardPanelPalette?>(null)
    private var selectedCategory by mutableStateOf(EmojiCategory.SMILEYS_PEOPLE)

    init { setContent { Content() } }

    fun updatePalette(value: KeyboardPanelPalette) { palette = value }
    fun setSelected(value: EmojiCategory) { selectedCategory = value }

    @Composable
    private fun Content() {
        val colors = palette ?: return
        Row(
            Modifier.fillMaxSize().padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            IconAction("⌕", stringResource(R.string.smile_search), colors, Modifier.width(38.dp)) {
                onSearchRequested()
            }
            IconAction("(^_^)", stringResource(R.string.smile_kaomoji), colors, Modifier.width(46.dp)) {
                onKaomojiRequested()
            }
            LazyRow(
                Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(EmojiCategory.entries, key = EmojiCategory::name) { category ->
                    CategoryPill(category, colors, category == selectedCategory) {
                        onCategoryRequested(category)
                    }
                }
            }
        }
    }

    @Composable
    private fun CategoryPill(
        category: EmojiCategory,
        colors: KeyboardPanelPalette,
        active: Boolean,
        clicked: () -> Unit,
    ) {
        val shape = RoundedCornerShape(50)
        Box(
            Modifier.height(30.dp)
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
                    contentDescription = category.label
                    role = Role.Button
                    selected = active
                }
                .clickable(onClick = clicked)
                .padding(horizontal = 11.dp),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                category.shortLabel,
                style = TextStyle(
                    color = Color(
                        if (active) colors.readableOn(colors.accent, colors.accentLabel)
                        else colors.readable(colors.secondaryLabel),
                    ),
                    fontSize = 12.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    textAlign = TextAlign.Center,
                ),
                maxLines = 1,
            )
        }
    }

    @Composable
    private fun IconAction(
        label: String,
        description: String,
        colors: KeyboardPanelPalette,
        modifier: Modifier,
        clicked: () -> Unit,
    ) {
        val shape = RoundedCornerShape(colors.cornerRadiusDp.dp)
        Box(
            modifier.height(32.dp)
                .background(Color(colors.solidSurface(colors.searchSurface)), shape)
                .border(1.dp, Color(colors.accent).copy(alpha = 0.22f), shape)
                .semantics { contentDescription = description; role = Role.Button }
                .clickable(onClick = clicked),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                label,
                style = TextStyle(
                    color = Color(colors.readable(colors.label)),
                    fontSize = if (label.length > 1) 11.sp else 17.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                ),
                maxLines = 1,
            )
        }
    }
}

private val EmojiCategory.shortLabel: String
    get() = when (this) {
        EmojiCategory.RECENT -> "Gần đây"
        EmojiCategory.SMILEYS_PEOPLE -> "Mặt cười"
        EmojiCategory.ANIMALS_NATURE -> "Động vật"
        EmojiCategory.FOOD_DRINK -> "Đồ ăn"
        EmojiCategory.ACTIVITIES -> "Hoạt động"
        EmojiCategory.TRAVEL_PLACES -> "Du lịch"
        EmojiCategory.OBJECTS -> "Đồ vật"
        EmojiCategory.SYMBOLS -> "Ký hiệu"
        EmojiCategory.FLAGS -> "Cờ"
    }
