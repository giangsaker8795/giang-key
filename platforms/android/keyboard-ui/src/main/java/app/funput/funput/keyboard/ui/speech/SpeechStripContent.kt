package app.funput.funput.keyboard.ui.speech

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.funput.funput.keyboard.ui.R
import app.funput.funput.keyboard.ui.panel.KeyboardPanelPalette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin

/**
 * Mẫu A: silk-ribbon wave flowing across the whole toolbar band itself — same place,
 * same height and same background as the toolbar it replaces, never a separate black
 * strip laid over the keyboard. Yellow mic on the left, icon-only ✕/✓ on the right,
 * no Dừng/Huỷ text buttons and no transcript pill: the words run straight into the
 * input field as composing text while the wave follows the real voice level.
 */
@Composable
internal fun SpeechStripContent(
    state: SpeechPanelState,
    palette: KeyboardPanelPalette,
    motionVisible: Boolean,
    onAction: (SpeechPanelAction) -> Unit,
) {
    Box(Modifier.fillMaxWidth().height(44.dp).padding(top = 6.dp)) {
        VoiceWave(
            level = state.audioLevel,
            active = state.stage == SpeechPanelStage.LISTENING && motionVisible,
            modifier = Modifier.fillMaxWidth().height(34.dp),
        )
        Row(
            Modifier.fillMaxWidth().height(34.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MicGlyph(color = MicYellow)
            Spacer(Modifier.weight(1f))
            val primary = speechStripPrimaryAction(state)
            IconAction(
                glyph = Glyph.CROSS,
                description = stringResource(
                    if (state.stage == SpeechPanelStage.ERROR) R.string.speech_panel_back
                    else R.string.speech_panel_cancel
                ),
                color = Color(palette.readable(palette.label)),
                enabled = true,
            ) { onAction(SpeechPanelAction.CANCEL) }
            IconAction(
                glyph = Glyph.CHECK,
                description = stringResource(when (primary) {
                    SpeechPanelAction.OPEN_SETUP -> R.string.speech_panel_setup
                    SpeechPanelAction.RETRY -> R.string.speech_panel_retry
                    else -> R.string.speech_panel_stop
                }),
                color = MicYellow,
                enabled = primary != null,
            ) { primary?.let(onAction) }
        }
        if (state.stage == SpeechPanelStage.ERROR) {
            BasicText(
                state.message ?: stringResource(R.string.speech_panel_error_hint),
                Modifier.align(Alignment.Center)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(Color(palette.backgroundEnd).copy(alpha = 0.72f))
                    .padding(horizontal = 12.dp, vertical = 3.dp),
                TextStyle(
                    Color(palette.readable(palette.label)), 13.sp,
                    fontWeight = FontWeight.Medium, textAlign = TextAlign.Center,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val MicYellow = Color(0xFFFFB300)

private enum class Glyph { CROSS, CHECK }

/** Icon-only ✕/✓ in a full toolbar slot; the words stay in the accessibility label. */
@Composable
private fun IconAction(
    glyph: Glyph,
    description: String,
    color: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        Modifier.size(34.dp)
            .alpha(if (enabled) 1f else 0.35f)
            .semantics { contentDescription = description }
            .clickable(role = Role.Button, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(18.dp)) {
            val stroke = Stroke(width = size.minDimension * 0.14f, cap = StrokeCap.Round)
            when (glyph) {
                Glyph.CROSS -> {
                    drawLine(color, Offset(size.width * 0.18f, size.height * 0.18f),
                        Offset(size.width * 0.82f, size.height * 0.82f),
                        strokeWidth = stroke.width, cap = StrokeCap.Round)
                    drawLine(color, Offset(size.width * 0.82f, size.height * 0.18f),
                        Offset(size.width * 0.18f, size.height * 0.82f),
                        strokeWidth = stroke.width, cap = StrokeCap.Round)
                }
                Glyph.CHECK -> {
                    val path = Path().apply {
                        moveTo(size.width * 0.08f, size.height * 0.55f)
                        lineTo(size.width * 0.38f, size.height * 0.85f)
                        lineTo(size.width * 0.94f, size.height * 0.16f)
                    }
                    drawPath(path, color, style = stroke)
                }
            }
        }
    }
}

/** Yellow microphone in its toolbar slot, drawn to match the toolbar icon weight. */
@Composable
private fun MicGlyph(color: Color) {
    Canvas(Modifier.size(34.dp).padding(7.dp)) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.34f, h * 0.04f),
            size = Size(w * 0.32f, h * 0.52f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
        )
        drawArc(
            color = color,
            startAngle = 0f, sweepAngle = 180f, useCenter = false,
            topLeft = Offset(w * 0.14f, h * 0.18f),
            size = Size(w * 0.72f, h * 0.62f),
            style = Stroke(width = w * 0.11f, cap = StrokeCap.Round),
        )
        drawLine(
            color = color,
            start = Offset(w * 0.5f, h * 0.82f), end = Offset(w * 0.5f, h * 0.98f),
            strokeWidth = w * 0.11f, cap = StrokeCap.Round,
        )
    }
}

/**
 * Silk-ribbon wave across the full toolbar width: pink, orange, yellow, green, cyan
 * and blue strands whose height follows the real recognizer level (fast attack, gentle
 * decay), flowing edge to edge behind the mic and ✕/✓. Idle keeps a low breathing line.
 */
@Composable
private fun VoiceWave(level: Float, active: Boolean, modifier: Modifier) {
    val smoothed = remember { Animatable(0f) }
    LaunchedEffect(level, active) {
        val target = if (active) level.coerceIn(0f, 1f) else 0f
        smoothed.animateTo(target, tween(if (target > smoothed.value) 70 else 260))
    }
    val transition = rememberInfiniteTransition(label = "voice-ribbon")
    val phase by transition.animateFloat(
        initialValue = 0f, targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
        label = "voice-ribbon-phase",
    )
    Canvas(modifier) {
        val amplitude = size.height * 0.48f * (0.10f + 0.90f * smoothed.value.pow(0.7f))
        val brush = Brush.horizontalGradient(
            listOf(
                Color(0xFFFF2E88), Color(0xFFFF7A1A), Color(0xFFFFD60A),
                Color(0xFF35E065), Color(0xFF17C3E6), Color(0xFF2E7CF6),
            ),
        )
        val layers = 7
        val steps = 96
        for (layer in 0 until layers) {
            val spread = (layer - (layers - 1) / 2f) / layers
            val path = Path()
            for (step in 0..steps) {
                val fraction = step / steps.toFloat()
                val x = fraction * size.width
                val envelope = 0.25f + 0.75f * sin(PI * fraction).pow(0.65).toFloat()
                val wave = sin(fraction * 4.4f * PI.toFloat() + phase + spread * 2.4f) * 0.72f +
                    sin(fraction * 9.1f * PI.toFloat() - phase * 1.35f + spread * 3.6f) * 0.28f
                val y = size.height / 2f +
                    wave * amplitude * envelope * (1f - abs(spread) * 0.55f)
                if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, brush, alpha = 0.14f, style = Stroke(width = 6f, cap = StrokeCap.Round))
            drawPath(
                path, brush,
                alpha = 0.5f + 0.5f * (1f - abs(spread) * 2f),
                style = Stroke(width = 1.8f, cap = StrokeCap.Round),
            )
        }
    }
}
