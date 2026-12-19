package app.funput.funput.keyboard.ui.panel

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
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
    showReturnBadge: Boolean = false,
    trailing: @Composable () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        val shape = RoundedCornerShape(palette.cornerRadiusDp.dp)
        Box(Modifier.size(if (showReturnBadge) 42.dp else 36.dp)) {
            Box(
                Modifier.size(36.dp).align(Alignment.BottomStart)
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
            if (showReturnBadge) {
                Box(
                    Modifier.size(16.dp).align(Alignment.TopEnd)
                        .background(Color(palette.accent), CircleShape)
                        .border(1.dp, Color(palette.backgroundStart), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        "↩",
                        style = TextStyle(
                            Color(palette.readableOn(palette.accent, palette.accentLabel)),
                            9.sp, fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }
        }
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

/** Icon-only toolbar action used at the top of Clipboard and Smile panels. */
@Composable
internal fun PanelIconButton(
    palette: KeyboardPanelPalette,
    description: String,
    enabled: Boolean = true,
    danger: Boolean = false,
    onClick: () -> Unit,
    glyph: @Composable (Color) -> Unit,
) {
    val shape = RoundedCornerShape(palette.cornerRadiusDp.dp)
    val dangerColor = Color(0xFFFF6B6B)
    Box(
        Modifier.size(36.dp).alpha(if (enabled) 1f else 0.35f)
            .background(Color(palette.solidSurface(palette.searchSurface)), shape)
            .border(
                1.dp,
                if (danger) dangerColor.copy(alpha = 0.45f)
                else Color(palette.accent).copy(alpha = 0.25f),
                shape,
            )
            .semantics {
                contentDescription = description
                role = Role.Button
                if (!enabled) disabled()
            }
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        glyph(
            if (danger) dangerColor
            else Color(palette.readableOn(palette.searchSurface, palette.label)),
        )
    }
}

/** Backspace-key glyph: delete one character before the caret. */
@Composable
internal fun BackspaceGlyph(color: Color, modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier) {
        val stroke = Stroke(1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val outline = Path().apply {
            moveTo(size.width * 0.34f, size.height * 0.18f)
            lineTo(size.width * 0.88f, size.height * 0.18f)
            quadraticTo(size.width * 0.96f, size.height * 0.18f, size.width * 0.96f, size.height * 0.30f)
            lineTo(size.width * 0.96f, size.height * 0.70f)
            quadraticTo(size.width * 0.96f, size.height * 0.82f, size.width * 0.88f, size.height * 0.82f)
            lineTo(size.width * 0.34f, size.height * 0.82f)
            lineTo(size.width * 0.08f, size.height * 0.50f)
            close()
        }
        drawPath(outline, color, style = stroke)
        drawLine(color, Offset(size.width * 0.48f, size.height * 0.36f),
            Offset(size.width * 0.72f, size.height * 0.64f), 1.7.dp.toPx(), StrokeCap.Round)
        drawLine(color, Offset(size.width * 0.72f, size.height * 0.36f),
            Offset(size.width * 0.48f, size.height * 0.64f), 1.7.dp.toPx(), StrokeCap.Round)
    }
}

/** Trash glyph; [clearAll] adds the small × badge from the approved demo. */
@Composable
internal fun TrashGlyph(
    color: Color,
    clearAll: Boolean = false,
    modifier: Modifier = Modifier.size(19.dp),
) {
    Canvas(modifier) {
        val strokeWidth = 1.6.dp.toPx()
        val stroke = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(color, Offset(size.width * 0.18f, size.height * 0.24f),
            Offset(size.width * 0.82f, size.height * 0.24f), strokeWidth, StrokeCap.Round)
        drawLine(color, Offset(size.width * 0.38f, size.height * 0.24f),
            Offset(size.width * 0.42f, size.height * 0.10f), strokeWidth, StrokeCap.Round)
        drawLine(color, Offset(size.width * 0.62f, size.height * 0.24f),
            Offset(size.width * 0.58f, size.height * 0.10f), strokeWidth, StrokeCap.Round)
        drawLine(color, Offset(size.width * 0.42f, size.height * 0.10f),
            Offset(size.width * 0.58f, size.height * 0.10f), strokeWidth, StrokeCap.Round)
        val bin = Path().apply {
            moveTo(size.width * 0.26f, size.height * 0.30f)
            lineTo(size.width * 0.32f, size.height * 0.86f)
            quadraticTo(size.width * 0.33f, size.height * 0.92f, size.width * 0.40f, size.height * 0.92f)
            lineTo(size.width * 0.60f, size.height * 0.92f)
            quadraticTo(size.width * 0.67f, size.height * 0.92f, size.width * 0.68f, size.height * 0.86f)
            lineTo(size.width * 0.74f, size.height * 0.30f)
        }
        drawPath(bin, color, style = stroke)
        drawLine(color, Offset(size.width * 0.43f, size.height * 0.42f),
            Offset(size.width * 0.45f, size.height * 0.78f), strokeWidth, StrokeCap.Round)
        drawLine(color, Offset(size.width * 0.57f, size.height * 0.42f),
            Offset(size.width * 0.55f, size.height * 0.78f), strokeWidth, StrokeCap.Round)
        if (clearAll) {
            drawCircle(color, radius = size.minDimension * 0.16f,
                center = Offset(size.width * 0.84f, size.height * 0.14f))
            val badgeStroke = 1.2.dp.toPx()
            drawLine(Color.White, Offset(size.width * 0.78f, size.height * 0.08f),
                Offset(size.width * 0.90f, size.height * 0.20f), badgeStroke, StrokeCap.Round)
            drawLine(Color.White, Offset(size.width * 0.90f, size.height * 0.08f),
                Offset(size.width * 0.78f, size.height * 0.20f), badgeStroke, StrokeCap.Round)
        }
    }
}

/** Smile glyph for the emoji panel header. */
@Composable
internal fun SmileGlyph(color: Color, modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier) {
        val strokeWidth = 1.7.dp.toPx()
        val stroke = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawCircle(color, radius = size.minDimension * 0.40f, center = center, style = stroke)
        drawCircle(color, radius = 1.4.dp.toPx(),
            center = Offset(size.width * 0.36f, size.height * 0.40f))
        drawCircle(color, radius = 1.4.dp.toPx(),
            center = Offset(size.width * 0.64f, size.height * 0.40f))
        val mouth = Path().apply {
            moveTo(size.width * 0.32f, size.height * 0.60f)
            cubicTo(size.width * 0.40f, size.height * 0.76f,
                size.width * 0.60f, size.height * 0.76f,
                size.width * 0.68f, size.height * 0.60f)
        }
        drawPath(mouth, color, style = stroke)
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
