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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.funput.funput.keyboard.ui.R
import app.funput.funput.keyboard.ui.panel.KeyboardPanelPalette
import app.funput.funput.keyboard.ui.speech.visual.SpeechPanelStyle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin

/**
 * Giang Key voice row living IN the toolbar: same 34dp band, same background, mic in its
 * toolbar slot, a full-height gradient ribbon wave following the real voice level, the
 * partial transcript in real time, stop/cancel at the trailing end. It replaces the
 * toolbar contents in place; it is not a layer covering the toolbar, and the keyboard
 * stays visible below.
 */
@Composable
internal fun SpeechStripContent(
    state: SpeechPanelState,
    palette: KeyboardPanelPalette,
    style: SpeechPanelStyle,
    motionVisible: Boolean,
    onAction: (SpeechPanelAction) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().height(34.dp).padding(start = 4.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        MicGlyph(color = Color(palette.readable(palette.label)))
        Box(Modifier.weight(1f).height(34.dp), contentAlignment = Alignment.Center) {
            VoiceWave(
                level = state.audioLevel,
                active = state.stage == SpeechPanelStage.LISTENING && motionVisible,
                modifier = Modifier.fillMaxSize(),
            )
            val text = when {
                state.stage == SpeechPanelStage.ERROR -> state.message
                    ?: stringResource(R.string.speech_panel_error_hint)
                state.preview.isNotEmpty() -> state.preview
                else -> stringResource(when (state.stage) {
                    SpeechPanelStage.PREPARING -> R.string.speech_panel_preparing
                    SpeechPanelStage.LISTENING -> R.string.speech_panel_listening_hint
                    SpeechPanelStage.FINALIZING -> R.string.speech_panel_finalizing
                    SpeechPanelStage.ERROR -> R.string.speech_panel_error_hint
                })
            }
            BasicText(
                text,
                Modifier.clip(RoundedCornerShape(percent = 50))
                    .background(Color(palette.backgroundEnd).copy(alpha = 0.55f))
                    .padding(horizontal = 10.dp, vertical = 2.dp),
                TextStyle(
                    Color(palette.readable(palette.label)), 14.sp,
                    fontWeight = if (state.preview.isNotEmpty()) FontWeight.Medium
                    else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        speechStripPrimaryAction(state)?.let { action ->
            StripButton(
                label = stringResource(when (action) {
                    SpeechPanelAction.STOP -> R.string.speech_panel_stop
                    SpeechPanelAction.OPEN_SETUP -> R.string.speech_panel_setup
                    SpeechPanelAction.RETRY -> R.string.speech_panel_retry
                    SpeechPanelAction.CANCEL -> R.string.speech_panel_cancel
                }),
                primary = true, style = style,
            ) { onAction(action) }
        }
        StripButton(
            label = stringResource(
                if (state.stage == SpeechPanelStage.ERROR) R.string.speech_panel_back
                else R.string.speech_panel_cancel
            ),
            primary = false, style = style,
        ) { onAction(SpeechPanelAction.CANCEL) }
    }
}

/** Microphone in its toolbar slot, drawn to match the toolbar icon weight. */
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
 * Gradient ribbon wave like the reference image: pink, orange, yellow, green, cyan and
 * blue strands whose height follows the real recognizer level (fast attack, gentle
 * decay), tapering to a line at both ends. Idle keeps a low breathing line.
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
        val amplitude = size.height * 0.46f * (0.10f + 0.90f * smoothed.value.pow(0.7f))
        val brush = Brush.horizontalGradient(
            listOf(
                Color(0xFFFF2E88), Color(0xFFFF7A1A), Color(0xFFFFD60A),
                Color(0xFF35E065), Color(0xFF17C3E6), Color(0xFF2E7CF6),
            ),
        )
        val layers = 5
        val steps = 72
        for (layer in 0 until layers) {
            val spread = (layer - (layers - 1) / 2f) / layers
            val path = Path()
            for (step in 0..steps) {
                val fraction = step / steps.toFloat()
                val x = fraction * size.width
                val envelope = sin(PI * fraction).pow(0.65).toFloat()
                val wave = sin(fraction * 4.4f * PI.toFloat() + phase + spread * 2.4f) * 0.72f +
                    sin(fraction * 9.1f * PI.toFloat() - phase * 1.35f + spread * 3.6f) * 0.28f
                val y = size.height / 2f +
                    wave * amplitude * envelope * (1f - abs(spread) * 0.55f)
                if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, brush, alpha = 0.16f, style = Stroke(width = 5.5f, cap = StrokeCap.Round))
            drawPath(
                path, brush,
                alpha = 0.55f + 0.45f * (1f - abs(spread) * 2f),
                style = Stroke(width = 1.9f, cap = StrokeCap.Round),
            )
        }
    }
}

@Composable
private fun StripButton(label: String, primary: Boolean, style: SpeechPanelStyle, onClick: () -> Unit) {
    Box(
        Modifier.height(28.dp).clip(RoundedCornerShape(percent = 50))
            .background(Color(if (primary) style.primarySurface else style.secondarySurface))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            label,
            style = TextStyle(
                Color(if (primary) style.primaryLabel else style.secondaryLabel),
                13.sp, fontWeight = FontWeight.SemiBold,
            ),
            maxLines = 1,
        )
    }
}
