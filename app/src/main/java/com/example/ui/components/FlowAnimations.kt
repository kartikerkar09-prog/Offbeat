package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Indication
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.OffbeatElevated
import com.example.ui.theme.OffbeatGreen
import com.example.ui.theme.OffbeatWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Draws a slow, continuous diagonal flowing #1DB954 / translucent highlight wave sweep across
 * any surface whenever [interactionSource] receives a press/tap, paired with a gentle spring dip.
 */
fun Modifier.flowWaveFeedback(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.94f,
    waveColor: Color = OffbeatGreen,
): Modifier = composed {
    val waveProgress = remember { Animatable(0f) }

    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collectLatest { interaction ->
            if (interaction is PressInteraction.Press) {
                launch {
                    waveProgress.snapTo(0.01f)
                    waveProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 840, easing = FastOutSlowInEasing),
                    )
                    waveProgress.snapTo(0f)
                }
            }
        }
    }

    this
        .springPressScale(interactionSource = interactionSource, pressedScale = pressedScale)
        .drawWithContent {
            drawContent()
            val p = waveProgress.value
            if (p > 0f && p < 1f) {
                clipRect {
                    val w = size.width
                    val h = size.height
                    val bandWidth = (w * 0.54f).coerceAtLeast(64.dp.toPx())
                    val sweepCenterX = -bandWidth + (w + bandWidth * 2f) * p
                    val fade = sin(p * PI).toFloat().coerceIn(0f, 1f)

                    drawRect(
                        color = waveColor.copy(alpha = 0.12f * fade),
                        size = size,
                    )

                    val brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            waveColor.copy(alpha = 0.36f * fade),
                            Color.White.copy(alpha = 0.24f * fade),
                            waveColor.copy(alpha = 0.30f * fade),
                            Color.Transparent,
                        ),
                        start = Offset(sweepCenterX - bandWidth * 0.55f, 0f),
                        end = Offset(sweepCenterX + bandWidth * 0.55f, h),
                    )
                    drawRect(brush = brush, size = size)
                }
            }
        }
}

/**
 * Clickable modifier combining a slow flowing #1DB954/translucent wave highlight sweep with
 * a 0.94f gentle spring press dip and unhurried rebound.
 */
fun Modifier.flowClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.94f,
    waveColor: Color = OffbeatGreen,
    role: Role? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val indication: Indication = LocalIndication.current
    this
        .flowWaveFeedback(
            interactionSource = interactionSource,
            pressedScale = pressedScale,
            waveColor = waveColor,
        )
        .clickable(
            interactionSource = interactionSource,
            indication = indication,
            enabled = enabled,
            role = role,
            onClick = onClick,
        )
}

/**
 * Slow, unhurried cascading wave entrance modifier for Home screen cards and sections.
 * Moves along a curved arc (horizontal + vertical glide + subtle scale + smooth alpha).
 */
fun Modifier.flowCascadeEntrance(
    ready: Boolean,
    waveStep: Int,
    baseDelayMs: Long = 0L,
    stepDelayMs: Long = 95L,
    fromLeftOffset: Float = -54f,
    fromBottomOffset: Float = 72f,
): Modifier = composed {
    var shown by remember { mutableStateOf(false) }

    LaunchedEffect(ready) {
        if (ready && !shown) {
            val totalDelay = baseDelayMs + waveStep.coerceIn(0, 12) * stepDelayMs
            if (totalDelay > 0L) delay(totalDelay)
            shown = true
        }
    }

    val progressState = animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = OffbeatSpring.BouncyFloat,
        label = "flowCascade_$waveStep",
    )

    this.graphicsLayer {
        val progress = progressState.value
        val clampedAlpha = progress.coerceIn(0f, 1f)
        val arcLift = sin(clampedAlpha * PI).toFloat() * 18f
        alpha = clampedAlpha
        translationX = (1f - progress) * fromLeftOffset
        translationY = (1f - progress) * fromBottomOffset - arcLift
        val s = 0.90f + clampedAlpha * 0.10f
        scaleX = s
        scaleY = s
    }
}

/**
 * Slow expanding pulsing #1DB954 flow rings triggered whenever [triggerValue] changes
 * (e.g., Play/Pause state toggle or Play All tap).
 */
@Composable
fun FlowPulseRings(
    triggerValue: Any?,
    modifier: Modifier = Modifier,
    ringSize: Dp = 84.dp,
    ringColor: Color = OffbeatGreen,
) {
    val ring1 = remember { Animatable(0f) }
    val ring2 = remember { Animatable(0f) }
    var initialized by remember { mutableStateOf(false) }

    LaunchedEffect(triggerValue) {
        if (!initialized) {
            initialized = true
            return@LaunchedEffect
        }
        launch {
            ring1.snapTo(0.02f)
            ring1.animateTo(1f, tween(durationMillis = 980, easing = FastOutSlowInEasing))
            ring1.snapTo(0f)
        }
        launch {
            delay(170L)
            ring2.snapTo(0.02f)
            ring2.animateTo(1f, tween(durationMillis = 1080, easing = FastOutSlowInEasing))
            ring2.snapTo(0f)
        }
    }

    Canvas(modifier = modifier.size(ringSize)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val baseR = size.minDimension * 0.28f
        val maxExpand = size.minDimension * 0.24f

        val p1 = ring1.value
        if (p1 > 0f && p1 < 1f) {
            val alpha1 = (1f - p1).coerceIn(0f, 1f)
            drawCircle(
                color = ringColor.copy(alpha = alpha1 * 0.72f),
                radius = baseR + maxExpand * p1,
                center = center,
                style = Stroke(width = (3.5.dp.toPx() * (1f - p1 * 0.65f)).coerceAtLeast(1f)),
            )
        }

        val p2 = ring2.value
        if (p2 > 0f && p2 < 1f) {
            val alpha2 = (1f - p2).coerceIn(0f, 1f)
            drawCircle(
                color = ringColor.copy(alpha = alpha2 * 0.45f),
                radius = baseR + maxExpand * 1.18f * p2,
                center = center,
                style = Stroke(width = (2.2.dp.toPx() * (1f - p2 * 0.65f)).coerceAtLeast(1f)),
            )
        }
    }
}

/**
 * Floating green-accented Flow action confirmation pill (e.g. Added to Queue, Liked, Added to Playlist)
 * that glides in slowly along an upward arc with a light sweep.
 */
@Composable
fun FlowActionConfirmationBanner(
    message: String?,
    modifier: Modifier = Modifier,
) {
    val visible = !message.isNullOrBlank()
    val enterAnim = remember { Animatable(0f) }
    val sweepAnim = remember { Animatable(-0.2f) }

    LaunchedEffect(message) {
        if (visible) {
            launch {
                enterAnim.snapTo(0f)
                enterAnim.animateTo(1f, OffbeatSpring.BouncyFloat)
            }
            launch {
                sweepAnim.snapTo(-0.2f)
                sweepAnim.animateTo(1.3f, tween(durationMillis = 860, easing = FastOutSlowInEasing))
            }
        } else {
            enterAnim.animateTo(0f, tween(durationMillis = 360, easing = FastOutSlowInEasing))
        }
    }

    if (visible || enterAnim.value > 0.02f) {
        val p = enterAnim.value
        val sweep = sweepAnim.value
        Surface(
            modifier = modifier
                .graphicsLayer {
                    alpha = p.coerceIn(0f, 1f)
                    translationY = (1f - p) * 36f
                    val s = 0.90f + p * 0.10f
                    scaleX = s
                    scaleY = s
                },
            shape = CircleShape,
            color = OffbeatElevated,
            tonalElevation = 8.dp,
            shadowElevation = 10.dp,
        ) {
            Box(
                modifier = Modifier
                    .drawWithContent {
                        drawContent()
                        if (sweep in 0f..1.25f) {
                            val w = size.width
                            val bw = w * 0.40f
                            val cx = -bw + (w + bw * 2f) * sweep
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        OffbeatGreen.copy(alpha = 0.28f),
                                        Color.Transparent,
                                    ),
                                    start = Offset(cx - bw * 0.5f, 0f),
                                    end = Offset(cx + bw * 0.5f, size.height),
                                ),
                            )
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = OffbeatGreen,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = message.orEmpty(),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = OffbeatWhite,
                        maxLines = 2,
                    )
                }
            }
        }
    }
}
