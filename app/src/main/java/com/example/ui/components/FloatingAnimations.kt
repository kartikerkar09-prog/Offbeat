package com.example.ui.components

import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.SweepGradient
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Holds State<Float> references rather than raw Floats so reading them inside
 * graphicsLayer { ... } and drawBehind { ... } skips Compose recomposition completely.
 */
@Stable
class FloatingClockState(
    val floatPhaseRad: State<Float>,
    val rgbAngleDeg: State<Float>,
    val isLowEndMode: State<Boolean>,
)

data class FloatingImpulse(
    val sourceKey: Any?,
    val sourceCenter: Offset,
    val dirX: Float,
    val dirY: Float,
    val strengthPx: Float,
)

@Stable
class FloatingSpaceController {
    private val positions = mutableMapOf<Any, Offset>()
    private val _impulses = MutableSharedFlow<FloatingImpulse>(extraBufferCapacity = 32)
    val impulses: SharedFlow<FloatingImpulse> = _impulses.asSharedFlow()

    fun registerPosition(key: Any, centerInRoot: Offset) {
        positions[key] = centerInRoot
    }

    fun unregister(key: Any) {
        positions.remove(key)
    }

    fun emitImpulse(
        sourceKey: Any?,
        sourceCenter: Offset,
        dirX: Float = 0f,
        dirY: Float = 0f,
        strengthPx: Float = 20f,
    ) {
        _impulses.tryEmit(
            FloatingImpulse(
                sourceKey = sourceKey,
                sourceCenter = sourceCenter,
                dirX = dirX,
                dirY = dirY,
                strengthPx = strengthPx,
            )
        )
    }
}

private val DefaultZeroFloatState = mutableFloatStateOf(0f)
private val DefaultLowEndFalseState = mutableStateOf(false)

val LocalFloatingClock = compositionLocalOf {
    FloatingClockState(
        floatPhaseRad = DefaultZeroFloatState,
        rgbAngleDeg = DefaultZeroFloatState,
        isLowEndMode = DefaultLowEndFalseState,
    )
}
val LocalFloatingSpace = compositionLocalOf<FloatingSpaceController?> { null }
val LocalLowEndMode = compositionLocalOf { false }

private val FloatRestSpring = spring<Float>(
    dampingRatio = Spring.DampingRatioMediumBouncy,
    stiffness = Spring.StiffnessLow,
)

private val FloatNudgeSpring = spring<Float>(
    dampingRatio = 0.74f,
    stiffness = Spring.StiffnessLow,
)

// Cyan -> Electric Blue -> Violet/Magenta -> Coral/Red -> Warm Amber -> Offbeat Green -> Cyan
private val RgbSpectrumColors = intArrayOf(
    0xFF00E5FF.toInt(),
    0xFF2979FF.toInt(),
    0xFFD500F9.toInt(),
    0xFFFF3D57.toInt(),
    0xFFFFB300.toInt(),
    0xFF1DB954.toInt(),
    0xFF00E5FF.toInt(),
)

@Composable
fun ProvideFloatingEnvironment(
    isLowEndMode: Boolean = false,
    content: @Composable () -> Unit,
) {
    val lowEndState = rememberUpdatedState(isLowEndMode)

    val floatPhaseState: State<Float>
    val rgbAngleState: State<Float>

    if (isLowEndMode) {
        floatPhaseState = remember { mutableFloatStateOf(0f) }
        rgbAngleState = remember { mutableFloatStateOf(0f) }
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "offbeatFloatingEnv")
        floatPhaseState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "globalFloatPhase",
        )
        rgbAngleState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 8200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "globalRgbAngle",
        )
    }

    val controller = remember { FloatingSpaceController() }
    val clockHolder = remember(floatPhaseState, rgbAngleState) {
        FloatingClockState(
            floatPhaseRad = floatPhaseState,
            rgbAngleDeg = rgbAngleState,
            isLowEndMode = lowEndState,
        )
    }

    CompositionLocalProvider(
        LocalFloatingClock provides clockHolder,
        LocalFloatingSpace provides controller,
        LocalLowEndMode provides isLowEndMode,
        content = content,
    )
}

/**
 * Gentle, low-amplitude weightless floating motion & touch-nudge physics designed for icons,
 * album/folder/playlist cover cards, and badges—never causing readable text or lists to jitter.
 *
 * Reads all animated values exclusively inside graphicsLayer { ... } to avoid recomposition.
 */
fun Modifier.weightlessFloating(
    itemKey: Any,
    phaseIndex: Int = 0,
    bobAmplitudeDp: Dp = 2.4.dp,
    driftAmplitudeDp: Dp = 1.2.dp,
    tiltMaxDeg: Float = 0.9f,
    maxNudgeDp: Dp = 10.dp,
    enableTouchNudge: Boolean = true,
): Modifier = composed {
    val clock = LocalFloatingClock.current
    val space = LocalFloatingSpace.current
    val isLowEnd = LocalLowEndMode.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val bobPx = with(density) { bobAmplitudeDp.toPx() }
    val driftPx = with(density) { driftAmplitudeDp.toPx() }
    val maxNudgePx = with(density) { maxNudgeDp.toPx() }
    val impulseRadiusPx = with(density) { 260.dp.toPx() }
    val phaseOffset = remember(itemKey, phaseIndex) {
        (phaseIndex * 1.13f) + ((itemKey.hashCode() and 0xFF) * 0.025f)
    }

    val touchNudgeX = remember { Animatable(0f) }
    val touchNudgeY = remember { Animatable(0f) }
    val neighborX = remember { Animatable(0f) }
    val neighborY = remember { Animatable(0f) }
    var isTouched by remember { mutableStateOf(false) }

    val touchScaleState = animateFloatAsState(
        targetValue = if (isTouched) 1.025f else 1.0f,
        animationSpec = FloatRestSpring,
        label = "floatingTouchScale",
    )

    var centerInRoot by remember { mutableStateOf(Offset.Zero) }
    var hasPosition by remember { mutableStateOf(false) }

    DisposableEffect(space, itemKey) {
        onDispose {
            space?.unregister(itemKey)
        }
    }

    // Listen for nearby touch/nudge ripples from sibling floating items (skipped on low-end mode)
    LaunchedEffect(space, itemKey, isLowEnd) {
        if (isLowEnd) return@LaunchedEffect
        val controller = space ?: return@LaunchedEffect
        controller.impulses.collect { impulse ->
            if (impulse.sourceKey == itemKey || !hasPosition) return@collect
            val dx = centerInRoot.x - impulse.sourceCenter.x
            val dy = centerInRoot.y - impulse.sourceCenter.y
            val dist = hypot(dx, dy)
            if (dist in 4f..impulseRadiusPx) {
                val falloff = (1f - (dist / impulseRadiusPx)).let { it * it }
                val ux = dx / dist
                val uy = dy / dist
                val pushX = (ux * impulse.strengthPx + impulse.dirX * 0.30f) * falloff
                val pushY = (uy * impulse.strengthPx + impulse.dirY * 0.30f) * falloff
                launch {
                    neighborX.animateTo(
                        targetValue = pushX.coerceIn(-maxNudgePx, maxNudgePx),
                        animationSpec = FloatNudgeSpring,
                    )
                    neighborX.animateTo(0f, animationSpec = FloatRestSpring)
                }
                launch {
                    neighborY.animateTo(
                        targetValue = pushY.coerceIn(-maxNudgePx, maxNudgePx),
                        animationSpec = FloatNudgeSpring,
                    )
                    neighborY.animateTo(0f, animationSpec = FloatRestSpring)
                }
            }
        }
    }

    val trackingModifier = if (isLowEnd) {
        this
    } else {
        this.onGloballyPositioned { coords ->
            val pos = coords.positionInRoot()
            val c = Offset(
                x = pos.x + coords.size.width / 2f,
                y = pos.y + coords.size.height / 2f,
            )
            centerInRoot = c
            hasPosition = true
            space?.registerPosition(itemKey, c)
        }
    }

    val gestureModifier = if (enableTouchNudge && !isLowEnd) {
        trackingModifier.pointerInput(itemKey, maxNudgePx) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                isTouched = true
                var lastPos = down.position
                var accX = 0f
                var accY = with(density) { 3.dp.toPx() }
                var lastImpulseTimeMs = System.currentTimeMillis()

                scope.launch {
                    touchNudgeY.snapTo(accY)
                }
                if (hasPosition) {
                    space?.emitImpulse(
                        sourceKey = itemKey,
                        sourceCenter = centerInRoot,
                        strengthPx = with(density) { 16.dp.toPx() },
                    )
                }

                while (true) {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id }
                        ?: event.changes.firstOrNull()
                    if (change == null || !change.pressed) {
                        break
                    }
                    val curPos = change.position
                    val delta = curPos - lastPos
                    lastPos = curPos
                    if (delta.x != 0f || delta.y != 0f) {
                        accX = (accX + delta.x * 0.55f).coerceIn(-maxNudgePx, maxNudgePx)
                        accY = (accY + delta.y * 0.55f).coerceIn(-maxNudgePx, maxNudgePx)
                        scope.launch {
                            touchNudgeX.snapTo(accX)
                            touchNudgeY.snapTo(accY)
                        }
                        val now = System.currentTimeMillis()
                        if (hasPosition && now - lastImpulseTimeMs >= 110L) {
                            lastImpulseTimeMs = now
                            space?.emitImpulse(
                                sourceKey = itemKey,
                                sourceCenter = centerInRoot,
                                dirX = delta.x.coerceIn(-22f, 22f),
                                dirY = delta.y.coerceIn(-22f, 22f),
                                strengthPx = with(density) { 10.dp.toPx() },
                            )
                        }
                    }
                }

                isTouched = false
                scope.launch {
                    touchNudgeX.animateTo(0f, animationSpec = FloatRestSpring)
                }
                scope.launch {
                    touchNudgeY.animateTo(0f, animationSpec = FloatRestSpring)
                }
            }
        }
    } else {
        trackingModifier
    }

    gestureModifier.graphicsLayer {
        if (clock.isLowEndMode.value) return@graphicsLayer
        cameraDistance = 12f * density.density
        val phase = clock.floatPhaseRad.value + phaseOffset
        val ambientY = sin(phase) * bobPx
        val ambientX = cos(phase + 0.85f) * driftPx
        val ambientRotZ = sin(phase + 1.4f) * tiltMaxDeg
        val ambientTiltX = cos(phase + 0.5f) * (tiltMaxDeg * 0.8f)

        val nx = touchNudgeX.value + neighborX.value
        val ny = touchNudgeY.value + neighborY.value
        translationX = ambientX + nx
        translationY = ambientY + ny
        val normDenom = maxNudgePx.coerceAtLeast(1f)
        rotationZ = ambientRotZ + (touchNudgeX.value / normDenom) * 2.0f
        rotationY = (touchNudgeX.value / normDenom) * 5.5f
        rotationX = ambientTiltX - (touchNudgeY.value / normDenom) * 5.0f
        val s = touchScaleState.value
        scaleX = s
        scaleY = s
    }
}

/**
 * Animated RGB-style flowing spectrum glow.
 * - Reads clock & alpha states strictly inside drawBehind/drawWithContent (zero recompositions).
 * - Automatically simplifies heavy multi-layer aura passes in Low-End Performance Mode.
 */
fun Modifier.rgbFlowGlow(
    cornerRadius: Dp = 10.dp,
    borderWidth: Dp = 1.6.dp,
    glowAlpha: Float = 0.68f,
    auraAlpha: Float = 0.22f,
    phaseOffsetDeg: Float = 0f,
    isHighlighted: Boolean = false,
): Modifier = composed {
    val clock = LocalFloatingClock.current
    val isLowEnd = LocalLowEndMode.current
    val boost = if (isHighlighted) 1.32f else 1.0f

    val rimAlphaState = animateFloatAsState(
        targetValue = (glowAlpha * boost).coerceIn(0f, 0.95f),
        animationSpec = FloatRestSpring,
        label = "rgbRimAlpha",
    )
    val softAuraAlphaState = animateFloatAsState(
        targetValue = (auraAlpha * boost).coerceIn(0f, 0.52f),
        animationSpec = FloatRestSpring,
        label = "rgbAuraAlpha",
    )

    if (isLowEnd) {
        val lowEndRimPaint = remember {
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                color = 0xFF1DB954.toInt()
            }
        }
        return@composed this.drawWithContent {
            drawContent()
            if (!isHighlighted || size.width <= 1f || size.height <= 1f) return@drawWithContent
            val borderPx = borderWidth.toPx()
            val inset = borderPx * 0.5f
            val cornerPx = (cornerRadius.toPx() - inset).coerceAtLeast(1f)
                .coerceAtMost((size.minDimension - borderPx) / 2f)
            lowEndRimPaint.strokeWidth = borderPx
            lowEndRimPaint.alpha = (rimAlphaState.value * 0.85f * 255f).toInt().coerceIn(0, 255)
            drawIntoCanvas { canvas ->
                canvas.nativeCanvas.drawRoundRect(
                    inset,
                    inset,
                    size.width - inset,
                    size.height - inset,
                    cornerPx,
                    cornerPx,
                    lowEndRimPaint,
                )
            }
        }
    }

    val matrix = remember { Matrix() }
    var cachedSize by remember { mutableStateOf(Size.Zero) }
    var cachedShader by remember { mutableStateOf<SweepGradient?>(null) }

    val auraOuterPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
    }
    val auraMidPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
    }
    val rimPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
    }

    fun ensureShader(w: Float, h: Float): SweepGradient {
        val current = cachedShader
        if (current != null && cachedSize.width == w && cachedSize.height == h) {
            return current
        }
        val created = SweepGradient(w / 2f, h / 2f, RgbSpectrumColors, null)
        cachedShader = created
        cachedSize = Size(w, h)
        return created
    }

    this
        .drawBehind {
            if (clock.isLowEndMode.value) return@drawBehind
            val softAlpha = softAuraAlphaState.value
            if (size.width <= 1f || size.height <= 1f || softAlpha <= 0.01f) return@drawBehind
            val angle = (clock.rgbAngleDeg.value + phaseOffsetDeg) % 360f
            val shader = ensureShader(size.width, size.height)
            matrix.setRotate(angle, size.width / 2f, size.height / 2f)
            shader.setLocalMatrix(matrix)

            val cornerPx = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
            val baseBorderPx = borderWidth.toPx()

            auraOuterPaint.shader = shader
            auraOuterPaint.strokeWidth = baseBorderPx + 9.dp.toPx()
            auraOuterPaint.alpha = (softAlpha * 0.40f * 255f).toInt().coerceIn(0, 255)

            auraMidPaint.shader = shader
            auraMidPaint.strokeWidth = baseBorderPx + 4.dp.toPx()
            auraMidPaint.alpha = (softAlpha * 0.82f * 255f).toInt().coerceIn(0, 255)

            drawIntoCanvas { canvas ->
                val native = canvas.nativeCanvas
                native.drawRoundRect(0f, 0f, size.width, size.height, cornerPx, cornerPx, auraOuterPaint)
                native.drawRoundRect(0f, 0f, size.width, size.height, cornerPx, cornerPx, auraMidPaint)
            }
        }
        .drawWithContent {
            drawContent()
            if (clock.isLowEndMode.value) return@drawWithContent
            val rimAlpha = rimAlphaState.value
            if (size.width <= 1f || size.height <= 1f || rimAlpha <= 0.01f) return@drawWithContent
            val angle = (clock.rgbAngleDeg.value + phaseOffsetDeg) % 360f
            val shader = ensureShader(size.width, size.height)
            matrix.setRotate(angle, size.width / 2f, size.height / 2f)
            shader.setLocalMatrix(matrix)

            val borderPx = (borderWidth * (if (isHighlighted) 1.25f else 1f)).toPx()
            val inset = borderPx * 0.5f
            val cornerPx = (cornerRadius.toPx() - inset).coerceAtLeast(1f)
                .coerceAtMost((size.minDimension - borderPx) / 2f)

            rimPaint.shader = shader
            rimPaint.strokeWidth = borderPx
            rimPaint.alpha = (rimAlpha * 255f).toInt().coerceIn(0, 255)

            drawIntoCanvas { canvas ->
                canvas.nativeCanvas.drawRoundRect(
                    inset,
                    inset,
                    size.width - inset,
                    size.height - inset,
                    cornerPx,
                    cornerPx,
                    rimPaint,
                )
            }
        }
}
