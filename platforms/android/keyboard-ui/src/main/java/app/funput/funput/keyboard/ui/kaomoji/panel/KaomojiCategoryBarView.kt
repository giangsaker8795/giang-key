package app.funput.funput.keyboard.ui.kaomoji.panel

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
import app.funput.funput.keyboard.ui.kaomoji.catalog.KaomojiCategory
import app.funput.funput.keyboard.ui.panel.KeyboardPanelComposeView
import app.funput.funput.keyboard.ui.panel.KeyboardPanelPalette
import app.funput.funput.keyboard.ui.panel.SmileGlyph

/** Category pills under the Kaomoji toolbar; no bottom ABC bar. */
internal class KaomojiCategoryBarView(context: Context) : KeyboardPanelComposeView(context) {
    var onEmojiRequested: () -> Unit = {}
    var onCategoryRequested: (KaomojiCategory) -> Unit = {}
    private var palette by mutableStateOf<KeyboardPanelPalette?>(null)
    private var selectedCategory by mutableStateOf(KaomojiCategory.HAPPY)

    init { setContent { Content() } }

    fun updatePalette(value: KeyboardPanelPalette) { palette = value }
    fun setSelected(value: KaomojiCategory) { selectedCategory = value }

    @Composable
    private fun Content() {
        val colors = palette ?: return
        Row(
            Modifier.fillMaxSize().padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val shape = RoundedCornerShape(colors.cornerRadiusDp.dp)
            Box(
                Modifier.width(40.dp).height(32.dp)
                    .background(Color(colors.solidSurface(colors.searchSurface)), shape)
                    .border(1.dp, Color(colors.accent).copy(alpha = 0.22f), shape)
                    .semantics {
                        contentDescription = "Smile"
                        role = Role.Button
                    }
                    .clickable(onClick = onEmojiRequested),
                contentAlignment = Alignment.Center,
            ) {
                SmileGlyph(Color(colors.readable(colors.accent, 3.0)))
            }
            LazyRow(
                Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(KaomojiCategory.entries, key = KaomojiCategory::name) { category ->
                    CategoryPill(category, colors, category == selectedCategory)
                }
            }
        }
    }

    @Composable
    private fun CategoryPill(category: KaomojiCategory, colors: KeyboardPanelPalette, active: Boolean) {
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
                .clickable { onCategoryRequested(category) }
                .padding(horizontal = 11.dp),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                category.label,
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
}
