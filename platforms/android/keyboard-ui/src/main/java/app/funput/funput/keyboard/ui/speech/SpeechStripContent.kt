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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.funput.funput.keyboard.ui.R
import app.funput.funput.keyboard.ui.panel.KeyboardPanelPalette
import app.funput.funput.keyboard.ui.speech.visual.SpeechPanelStyle
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Giang Key voice strip: one toolbar-height row sliding in from the microphone
 * (leading) side. The keyboard stays visible underneath; only the toolbar row
 * is covered. Partial transcript updates in real time inside the strip.
 */
@Composable
internal fun SpeechStripContent(
    state: SpeechPanelState,
    palette: KeyboardPanelPalette,
    style: SpeechPanelStyle,
    motionVisible: Boolean,
    onAction: (SpeechPanelAction) -> Unit,
) {
    val slide = remember { Animatable(0f) }
    LaunchedEffect(Unit) { slide.animateTo(1f, tween(220)) }
    Row(
        Modifier.fillMaxSize()
            .offset { IntOffset(((slide.value - 1f) * 96.dp.toPx()).roundToInt(), 0) }
            .padding(start = 8.dp, end = 6.dp, top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Waveform(
            active = state.stage == SpeechPanelStage.LISTENING && motionVisible,
            color = Color(style.orbTint),
            modifier = Modifier.width(44.dp).height(34.dp),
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
            Modifier.weight(1f),
            TextStyle(
                Color(palette.readable(palette.label)), 14.sp,
                fontWeight = if (state.preview.isNotEmpty()) FontWeight.Medium else FontWeight.Normal,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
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

@Composable
private fun Waveform(active: Boolean, color: Color, modifier: Modifier) {
    val transition = rememberInfiniteTransition(label = "voice-wave")
    val phase by transition.animateFloat(
        initialValue = 0f, targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "voice-wave-phase",
    )
    Canvas(modifier) {
        val bars = 7
        val barWidth = size.width / (bars * 2 - 1)
        for (i in 0 until bars) {
            val level = if (active) {
                0.35f + 0.65f * kotlin.math.abs(sin(phase + i * 0.9f))
            } else 0.25f
            val barHeight = size.height * 0.72f * level
            drawRoundRect(
                color = color,
                topLeft = Offset(i * barWidth * 2, (size.height - barHeight) / 2),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2, barWidth / 2),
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
