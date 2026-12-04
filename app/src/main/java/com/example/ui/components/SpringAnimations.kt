package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.OffbeatGreen
import com.example.ui.theme.OffbeatWhite
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object OffbeatSpring {
    val BouncyFloat = spring<Float>(
        dampingRatio = 0.78f,
        stiffness = Spring.StiffnessVeryLow,
    )

    val BouncyIntOffset = spring<IntOffset>(
        dampingRatio = 0.78f,
        stiffness = Spring.StiffnessVeryLow,
    )

    val BouncyDp = spring<Dp>(
        dampingRatio = 0.78f,
        stiffness = Spring.StiffnessVeryLow,
    )

    val SnappyFloat = spring<Float>(
        dampingRatio = 0.84f,
        stiffness = Spring.StiffnessLow,
    )
}

/**
 * Applies GPU-accelerated gentle spring press compression (0.94f on press -> 1.0f smooth rebound).
 */
fun Modifier.springPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.94f,
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1.0f,
        animationSpec = OffbeatSpring.BouncyFloat,
        label = "springPressScale",
    )
    this.graphicsLayer {
        val s = scaleState.value
        scaleX = s
        scaleY = s
    }
}

/**
 * Clickable modifier paired with flowing highlight wave sweep, unhurried spring press dip (0.94f),
 * and ripple indication.
 */
fun Modifier.springClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.94f,
    role: Role? = null,
    onClick: () -> Unit,
): Modifier = this.flowClickable(
    enabled = enabled,
    pressedScale = pressedScale,
    waveColor = OffbeatGreen,
    role = role,
    onClick = onClick,
)

/**
 * GPU-accelerated slow staggered entrance animation for list items and cards.
 */
fun Modifier.staggeredEntrance(
    index: Int,
    maxStaggerIndex: Int = 10,
): Modifier = composed {
    var appeared by remember { mutableStateOf(false) }
    val clamped = index.coerceIn(0, maxStaggerIndex)
    LaunchedEffect(Unit) {
        if (clamped > 0) {
            kotlinx.coroutines.delay(clamped * 68L)
        }
        appeared = true
    }
    val alphaState = animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing),
        label = "staggerAlpha",
    )
    val offsetYState = animateFloatAsState(
        targetValue = if (appeared) 0f else 42f,
        animationSpec = OffbeatSpring.BouncyFloat,
        label = "staggerY",
    )
    val offsetXState = animateFloatAsState(
        targetValue = if (appeared) 0f else -22f,
        animationSpec = OffbeatSpring.BouncyFloat,
        label = "staggerX",
    )
    this.graphicsLayer {
        alpha = alphaState.value
        translationY = offsetYState.value
        translationX = offsetXState.value
    }
}

/**
 * Animated Heart (Like) button with slow expressive spring bounce (0.76 -> 1.36 -> 1.0),
 * expanding #1DB954 flow ripple rings, and floating mini-hearts & sparkles drifting upward.
 */
@Composable
fun AnimatedLikeHeartButton(
    isLiked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp,
    unlikedTint: Color = OffbeatWhite,
    testTagName: String = "like_button",
) {
    val heartScale = remember { Animatable(1.0f) }
    val burstProgress = remember { Animatable(0f) }
    val floatDriftProgress = remember { Animatable(0f) }
    val interactionSource = remember { MutableInteractionSource() }
    var previousLiked by remember { mutableStateOf(isLiked) }

    LaunchedEffect(isLiked) {
        if (isLiked && !previousLiked) {
            launch {
                heartScale.snapTo(0.76f)
                heartScale.animateTo(
                    targetValue = 1.36f,
                    animationSpec = spring(
                        dampingRatio = 0.85f,
                        stiffness = Spring.StiffnessLow,
                    ),
                )
                heartScale.animateTo(
                    targetValue = 1.0f,
                    animationSpec = OffbeatSpring.BouncyFloat,
                )
            }
            launch {
                burstProgress.snapTo(0.03f)
                burstProgress.animateTo(
                    targetValue = 1.0f,
                    animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                )
                burstProgress.snapTo(0f)
            }
            launch {
                floatDriftProgress.snapTo(0.02f)
                floatDriftProgress.animateTo(
                    targetValue = 1.0f,
                    animationSpec = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
                )
                floatDriftProgress.snapTo(0f)
            }
        } else if (!isLiked && previousLiked) {
            heartScale.snapTo(1.12f)
            heartScale.animateTo(1.0f, animationSpec = OffbeatSpring.BouncyFloat)
        }
        previousLiked = isLiked
    }

    Box(
        modifier = modifier.minimumInteractiveComponentSize(),
        contentAlignment = Alignment.Center,
    ) {
        if (burstProgress.value > 0f || floatDriftProgress.value > 0f) {
            val p = burstProgress.value
            val f = floatDriftProgress.value
            Canvas(modifier = Modifier.size(iconSize * 2.8f)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxR = size.minDimension * 0.46f

                // Expanding #1DB954 green flow ripple rings
                if (p > 0f && p < 1f) {
                    val ringAlpha = (1f - p).coerceIn(0f, 1f)
                    drawCircle(
                        color = OffbeatGreen.copy(alpha = ringAlpha * 0.72f),
                        radius = maxR * (0.28f + p * 0.72f),
                        center = center,
                        style = Stroke(width = (3.dp.toPx() * (1f - p * 0.65f)).coerceAtLeast(1f)),
                    )
                    drawCircle(
                        color = OffbeatGreen.copy(alpha = ringAlpha * 0.38f),
                        radius = maxR * (0.18f + p * 0.56f),
                        center = center,
                        style = Stroke(width = (1.8.dp.toPx() * (1f - p * 0.6f)).coerceAtLeast(0.8f)),
                    )

                    val particleCount = 8
                    for (i in 0 until particleCount) {
                        val angle = (i * (360f / particleCount)) * (PI / 180.0)
                        val dist = maxR * (0.35f + p * 0.65f)
                        val px = center.x + (cos(angle) * dist).toFloat()
                        val py = center.y + (sin(angle) * dist).toFloat()
                        drawCircle(
                            color = OffbeatGreen.copy(alpha = ringAlpha),
                            radius = (2.6.dp.toPx() * (1f - p * 0.5f)).coerceAtLeast(1f),
                            center = Offset(px, py),
                        )
                    }
                }

                // Floating mini-hearts & sparkle drift rising along gentle sine curves
                if (f > 0f && f < 1f) {
                    val driftAlpha = sin(f * PI).toFloat().coerceIn(0f, 1f)
                    val riseDist = maxR * 1.15f * f

                    val h1x = center.x - 10.dp.toPx() + sin(f * 2.2f * PI).toFloat() * 5.dp.toPx()
                    val h1y = center.y - 6.dp.toPx() - riseDist * 0.95f
                    drawMiniHeart(
                        center = Offset(h1x, h1y),
                        radius = 4.5.dp.toPx() * (0.85f + (1f - f) * 0.25f),
                        color = OffbeatGreen.copy(alpha = driftAlpha * 0.95f),
                        rotationDeg = -14f * (1f - f),
                    )

                    val h2x = center.x + 11.dp.toPx() - sin(f * 2.4f * PI).toFloat() * 6.dp.toPx()
                    val h2y = center.y - 4.dp.toPx() - riseDist * 0.78f
                    drawMiniHeart(
                        center = Offset(h2x, h2y),
                        radius = 3.8.dp.toPx(),
                        color = OffbeatWhite.copy(alpha = driftAlpha * 0.9f),
                        rotationDeg = 16f * (1f - f),
                    )

                    val sx = center.x + sin(f * 3f * PI).toFloat() * 3.5.dp.toPx()
                    val sy = center.y - 10.dp.toPx() - riseDist * 1.1f
                    drawCircle(
                        color = OffbeatGreen.copy(alpha = driftAlpha),
                        radius = 2.4.dp.toPx(),
                        center = Offset(sx, sy),
                    )
                }
            }
        }

        IconButton(
            onClick = onClick,
            interactionSource = interactionSource,
            modifier = Modifier
                .flowWaveFeedback(interactionSource, pressedScale = 0.88f, waveColor = OffbeatGreen)
                .testTag(testTagName),
        ) {
            Icon(
                imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                contentDescription = if (isLiked) "Unlike song" else "Like song",
                tint = if (isLiked) OffbeatGreen else unlikedTint,
                modifier = Modifier
                    .size(iconSize)
                    .graphicsLayer {
                        scaleX = heartScale.value
                        scaleY = heartScale.value
                    },
            )
        }
    }
}

private fun DrawScope.drawMiniHeart(
    center: Offset,
    radius: Float,
    color: Color,
    rotationDeg: Float,
) {
    withTransform({
        rotate(degrees = rotationDeg, pivot = center)
    }) {
        val path = Path().apply {
            val topY = center.y - radius * 0.2f
            val bottomY = center.y + radius * 0.95f
            moveTo(center.x, bottomY)
            cubicTo(
                center.x - radius * 1.25f, center.y + radius * 0.25f,
                center.x - radius * 1.15f, topY - radius * 0.85f,
                center.x, topY - radius * 0.1f,
            )
            cubicTo(
                center.x + radius * 1.15f, topY - radius * 0.85f,
                center.x + radius * 1.25f, center.y + radius * 0.25f,
                center.x, bottomY,
            )
            close()
        }
        drawPath(path = path, color = color)
    }
}
