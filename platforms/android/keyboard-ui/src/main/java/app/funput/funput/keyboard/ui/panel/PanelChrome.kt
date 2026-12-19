package app.funput.funput.keyboard.ui.panel

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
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

/**
 * Shared panel chrome (Giang demo duyệt 2026-12-19): icon chip + title/subtitle
 * header, glass cards and pill actions, all reading accent/surface/radius from
 * the theme palette so Graphite Glass Pro, Midnight Aurora and Carbon Neon stay
 * in sync without per-theme panel code.
 */
@Composable
internal fun PanelHeader(
    palette: KeyboardPanelPalette,
    title: String,
    subtitle: String,
    icon: @Composable (Color) -> Unit,
    onIconClick: (() -> Unit)? = null,
    iconDescription: String? = null,
    trailing: @Composable () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        val shape = RoundedCornerShape(palette.cornerRadiusDp.dp)
        Box(
            Modifier.size(36.dp)
                .background(Color(palette.accent).copy(alpha = 0.16f), shape)
                .border(1.dp, Color(palette.accent).copy(alpha = 0.45f), shape)
                .then(
                    if (onIconClick != null) {
                        Modifier
                            .semantics {
                                contentDescription = iconDescription ?: ""
                                role = Role.Button
                            }
                            .clickable(onClick = onIconClick)
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) { icon(Color(palette.readable(palette.accent, 3.0))) }
        Column(Modifier.padding(start = 10.dp).weight(1f)) {
            BasicText(
                title,
                style = TextStyle(
                    Color(palette.readable(palette.label)), 16.sp, fontWeight = FontWeight.SemiBold,
                ),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            BasicText(
                subtitle,
                style = TextStyle(Color(palette.readable(palette.secondaryLabel)), 11.5.sp),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        trailing()
    }
}

/** Clipboard glyph: rounded board with a clip, same stroke language as the toolbar icon. */
@Composable
internal fun ClipboardGlyph(color: Color, modifier: Modifier = Modifier.size(19.dp)) {
    Canvas(modifier) {
        val stroke = Stroke(1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color,
            topLeft = Offset(size.width * 0.20f, size.height * 0.14f),
            size = Size(size.width * 0.60f, size.height * 0.76f),
            cornerRadius = CornerRadius(3.dp.toPx()),
            style = stroke,
        )
        drawRoundRect(
            color,
            topLeft = Offset(size.width * 0.36f, size.height * 0.04f),
            size = Size(size.width * 0.28f, size.height * 0.18f),
            cornerRadius = CornerRadius(2.dp.toPx()),
            style = stroke,
        )
    }
}

/**
 * Edit glyph chosen by Giang (demo icon 1 · Con trỏ): an I-beam text cursor with
 * small left/right arrows — reads as "move/select text" at toolbar size.
 */
@Composable
internal fun EditCursorGlyph(color: Color, modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier) {
        val w = 2.dp.toPx()
        val stroke = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val cx = size.width / 2f
        // I-beam: top bar, stem, bottom bar.
        drawLine(color, Offset(cx - size.width * 0.16f, size.height * 0.12f),
            Offset(cx + size.width * 0.16f, size.height * 0.12f), w, StrokeCap.Round)
        drawLine(color, Offset(cx, size.height * 0.12f), Offset(cx, size.height * 0.88f), w, StrokeCap.Round)
        drawLine(color, Offset(cx - size.width * 0.16f, size.height * 0.88f),
            Offset(cx + size.width * 0.16f, size.height * 0.88f), w, StrokeCap.Round)
        // Side arrows pointing outward from the cursor.
        val cy = size.height / 2f
        val left = Path().apply {
            moveTo(size.width * 0.02f, cy)
            lineTo(size.width * 0.20f, cy - size.height * 0.13f)
            lineTo(size.width * 0.20f, cy + size.height * 0.13f)
            close()
        }
        val right = Path().apply {
            moveTo(size.width * 0.98f, cy)
            lineTo(size.width * 0.80f, cy - size.height * 0.13f)
            lineTo(size.width * 0.80f, cy + size.height * 0.13f)
            close()
        }
        drawPath(left, color, style = stroke)
        drawPath(right, color, style = stroke)
    }
}

/** Home/end-of-line glyphs: bar at the line edge with an arrow running into it. */
@Composable
internal fun LineEdgeGlyph(color: Color, toStart: Boolean, modifier: Modifier = Modifier.size(21.dp)) {
    Canvas(modifier) {
        val w = 2.dp.toPx()
        val stroke = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val cy = size.height / 2f
        val barX = if (toStart) size.width * 0.16f else size.width * 0.84f
        drawLine(color, Offset(barX, size.height * 0.16f), Offset(barX, size.height * 0.84f), w, StrokeCap.Round)
        val tipX = if (toStart) size.width * 0.34f else size.width * 0.66f
        val tailX = if (toStart) size.width * 0.88f else size.width * 0.12f
        drawLine(color, Offset(tailX, cy), Offset(tipX, cy), w, StrokeCap.Round)
        val head = Path().apply {
            moveTo(tipX, cy)
            lineTo(tipX + (if (toStart) size.width * 0.20f else -size.width * 0.20f), cy - size.height * 0.20f)
            moveTo(tipX, cy)
            lineTo(tipX + (if (toStart) size.width * 0.20f else -size.width * 0.20f), cy + size.height * 0.20f)
        }
        drawPath(head, color, style = stroke)
    }
}

/** Accent switch used by the clipboard header; state is announced to accessibility. */
@Composable
internal fun PanelSwitch(
    palette: KeyboardPanelPalette,
    checked: Boolean,
    description: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Box(
        Modifier.width(46.dp).height(26.dp)
            .background(
                if (checked) Color(palette.accent) else Color(palette.solidSurface(palette.searchSurface)),
                CircleShape,
            )
            .border(1.dp, Color(palette.accent).copy(alpha = if (checked) 0.9f else 0.35f), CircleShape)
            .semantics {
                contentDescription = description
                role = Role.Switch
                stateDescription = if (checked) "Bật" else "Tắt"
            }
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 3.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(
            Modifier.size(20.dp).background(
                if (checked) Color.White else Color(palette.readable(palette.secondaryLabel)),
                CircleShape,
            ),
        )
    }
}

/** Small ✕ close chip for panel headers. */
@Composable
internal fun PanelCloseButton(
    palette: KeyboardPanelPalette,
    description: String,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(palette.cornerRadiusDp.dp)
    Box(
        Modifier.size(32.dp)
            .background(Color(palette.solidSurface(palette.searchSurface)), shape)
            .border(1.dp, Color(palette.accent).copy(alpha = 0.25f), shape)
            .semantics { contentDescription = description; role = Role.Button }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            "✕",
            style = TextStyle(Color(palette.readable(palette.secondaryLabel)), 13.sp),
        )
    }
}

/** Bottom bar shared by both panels: ABC pill, hint text, optional trailing action. */
@Composable
internal fun PanelBottomBar(
    palette: KeyboardPanelPalette,
    returnDescription: String,
    hint: String,
    onReturn: () -> Unit,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        Modifier.fillMaxWidth().height(40.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val shape = RoundedCornerShape(palette.cornerRadiusDp.dp)
        Box(
            Modifier.height(36.dp)
                .background(Color(palette.solidSurface(palette.buttonSurface)), shape)
                .border(1.dp, Color(palette.accent).copy(alpha = 0.35f), shape)
                .semantics { contentDescription = returnDescription; role = Role.Button }
                .clickable(onClick = onReturn)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                "ABC",
                style = TextStyle(
                    Color(palette.readableOn(palette.buttonSurface, palette.label)),
                    13.sp, fontWeight = FontWeight.SemiBold,
                ),
            )
        }
        BasicText(
            hint,
            Modifier.weight(1f),
            style = TextStyle(Color(palette.readable(palette.secondaryLabel)), 11.5.sp),
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        trailing()
    }
}
