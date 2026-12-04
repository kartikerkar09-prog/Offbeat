package com.example.ui.components

import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.SweepGradient
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.GlowConfig
import com.example.data.model.GlowMode
import com.example.ui.theme.OffbeatGreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Holds State references rather than raw Floats so reading them inside
 * graphicsLayer { ... } and drawBehind/drawWithContent { ... } skips Compose recomposition completely.
 */
@Stable
class FloatingClockState(
    val floatPhaseRad: State<Float>,
    val rgbAngleDeg: State<Float>,
    val breathScale: State<Float>,
    val isLowEndMode: State<Boolean>,
    val glowConfig: State<GlowConfig>,
    val coverPrimaryColor: State<Color>,
    val coverSecondaryColor: State<Color>,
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
    private val groupBounds = mutableMapOf<String, MutableMap<Any, Rect>>()
    private val _impulses = MutableSharedFlow<FloatingImpulse>(extraBufferCapacity = 32)
    val impulses: SharedFlow<FloatingImpulse> = _impulses.asSharedFlow()

    fun registerPosition(key: Any, centerInRoot: Offset) {
        positions[key] = centerInRoot
    }

    fun registerBounds(group: String, key: Any, rectInRoot: Rect) {
        val map = groupBounds.getOrPut(group) { mutableMapOf() }
        map[key] = rectInRoot
    }

    fun unregister(key: Any, group: String? = null) {
        positions.remove(key)
        if (group != null) {
            groupBounds[group]?.remove(key)
        } else {
            groupBounds.values.forEach { it.remove(key) }
        }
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

    /**
     * Enforces strict sibling collision boundaries with a fixed [gapPx] spacing so dragging a Home card
     * bumps against adjacent cards, recoils the neighbor subtly, and stops firmly without overlapping.
     */
    fun clampTranslationWithCollision(
        group: String,
        selfKey: Any,
        selfRestRect: Rect,
        desiredDx: Float,
        desiredDy: Float,
        gapPx: Float,
        onBumpNeighbor: (neighborKey: Any, neighborCenter: Offset, pushX: Float, pushY: Float) -> Unit,
    ): Offset {
        val siblings = groupBounds[group] ?: return Offset(desiredDx, desiredDy)
        var cx = desiredDx
        var cy = desiredDy

        for ((otherKey, otherRect) in siblings) {
            if (otherKey == selfKey) continue

            // Check horizontal collision if vertical extents overlap (with gap margin)
            val vertOverlap = (selfRestRect.bottom + cy) > (otherRect.top - gapPx * 0.35f) &&
                (selfRestRect.top + cy) < (otherRect.bottom + gapPx * 0.35f)

            if (vertOverlap) {
                val movedLeft = selfRestRect.left + cx
                val movedRight = selfRestRect.right + cx
                // Initially to the left of sibling
                if (selfRestRect.center.x <= otherRect.center.x) {
                    val maxRight = otherRect.left - gapPx
                    if (movedRight > maxRight && selfRestRect.right <= otherRect.left) {
                        val overflow = movedRight - maxRight
                        cx = (maxRight - selfRestRect.right).coerceAtLeast(0f)
                        if (overflow > 1f) {
                            onBumpNeighbor(otherKey, otherRect.center, overflow.coerceAtMost(14f), 0f)
                        }
                    }
                } else {
                    val minLeft = otherRect.right + gapPx
                    if (movedLeft < minLeft && selfRestRect.left >= otherRect.right) {
                        val overflow = minLeft - movedLeft
                        cx = (minLeft - selfRestRect.left).coerceAtMost(0f)
                        if (overflow > 1f) {
                            onBumpNeighbor(otherKey, otherRect.center, -overflow.coerceAtMost(14f), 0f)
                        }
                    }
                }
            }

            // Check vertical collision if horizontal extents overlap (with gap margin)
            val horizOverlap = (selfRestRect.right + cx) > (otherRect.left - gapPx * 0.35f) &&
                (selfRestRect.left + cx) < (otherRect.right + gapPx * 0.35f)

            if (horizOverlap) {
                val movedTop = selfRestRect.top + cy
                val movedBottom = selfRestRect.bottom + cy
                if (selfRestRect.center.y <= otherRect.center.y) {
                    val maxBottom = otherRect.top - gapPx
                    if (movedBottom > maxBottom && selfRestRect.bottom <= otherRect.top) {
                        val overflow = movedBottom - maxBottom
                        cy = (maxBottom - selfRestRect.bottom).coerceAtLeast(0f)
                        if (overflow > 1f) {
                            onBumpNeighbor(otherKey, otherRect.center, 0f, overflow.coerceAtMost(14f))
                        }
                    }
                } else {
                    val minTop = otherRect.bottom + gapPx
                    if (movedTop < minTop && selfRestRect.top >= otherRect.bottom) {
                        val overflow = minTop - movedTop
                        cy = (minTop - selfRestRect.top).coerceAtMost(0f)
                        if (overflow > 1f) {
                            onBumpNeighbor(otherKey, otherRect.center, 0f, -overflow.coerceAtMost(14f))
                        }
                    }
                }
            }
        }
        return Offset(cx, cy)
    }
}

private val DefaultZeroFloatState = mutableFloatStateOf(0f)
private val DefaultOneFloatState = mutableFloatStateOf(1f)
private val DefaultLowEndFalseState = mutableStateOf(false)
private val DefaultGlowConfigState = mutableStateOf(GlowConfig())
private val DefaultColorGreenState = mutableStateOf(OffbeatGreen)
private val DefaultColorCyanState = mutableStateOf(Color(0xFF00F0FF))

val LocalFloatingClock = compositionLocalOf {
    FloatingClockState(
        floatPhaseRad = DefaultZeroFloatState,
        rgbAngleDeg = DefaultZeroFloatState,
        breathScale = DefaultOneFloatState,
        isLowEndMode = DefaultLowEndFalseState,
        glowConfig = DefaultGlowConfigState,
        coverPrimaryColor = DefaultColorGreenState,
        coverSecondaryColor = DefaultColorCyanState,
    )
}
val LocalFloatingSpace = compositionLocalOf<FloatingSpaceController?> { null }
val LocalLowEndMode = compositionLocalOf { false }
val LocalGlowConfig = compositionLocalOf { GlowConfig() }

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

/**
 * Provides global motion clock, glow configuration, and adaptive cover-art palette colors.
 * CRITICAL: Keeps an identical Composable slot tree whether [isLowEndMode] is true or false
 * so toggling Low-End Performance Mode at runtime NEVER mutates Compose slot tables or crashes.
 */
@Composable
fun ProvideFloatingEnvironment(
    isLowEndMode: Boolean = false,
    glowConfig: GlowConfig = GlowConfig(),
    coverPrimaryColor: Color = OffbeatGreen,
    coverSecondaryColor: Color = Color(0xFF00F0FF),
    content: @Composable () -> Unit,
) {
    val lowEndState = rememberUpdatedState(isLowEndMode)
    val glowConfigState = rememberUpdatedState(glowConfig)

    val animatedCoverPrimary = animateColorAsState(
        targetValue = coverPrimaryColor,
        animationSpec = tween(durationMillis = 650),
        label = "adaptiveGlowPrimary",
    )
    val animatedCoverSecondary = animateColorAsState(
        targetValue = coverSecondaryColor,
        animationSpec = tween(durationMillis = 650),
        label = "adaptiveGlowSecondary",
    )

    val floatPhaseState = remember { mutableFloatStateOf(0f) }
    val rgbAngleState = remember { mutableFloatStateOf(0f) }
    val breathScaleState = remember { mutableFloatStateOf(1f) }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        var elapsedPhase = 0f
        var elapsedRgb = 0f
        while (isActive) {
            if (lowEndState.value) {
                lastNanos = 0L
                delay(180L)
                continue
            }
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dtSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.06f)
                    elapsedPhase = (elapsedPhase + dtSec * ((2.0 * PI).toFloat() / 7.6f)) % (2.0 * PI).toFloat()
                    elapsedRgb = (elapsedRgb + dtSec * (360f / 8.2f)) % 360f
                    floatPhaseState.floatValue = elapsedPhase
                    rgbAngleState.floatValue = elapsedRgb
                    breathScaleState.floatValue = 0.90f + 0.14f * ((sin(elapsedPhase * 1.4f) + 1f) * 0.5f)
                }
                lastNanos = frameNanos
            }
        }
    }

    val controller = remember { FloatingSpaceController() }
    val clockHolder = remember {
        FloatingClockState(
            floatPhaseRad = floatPhaseState,
            rgbAngleDeg = rgbAngleState,
            breathScale = breathScaleState,
            isLowEndMode = lowEndState,
            glowConfig = glowConfigState,
            coverPrimaryColor = animatedCoverPrimary,
            coverSecondaryColor = animatedCoverSecondary,
        )
    }

    CompositionLocalProvider(
        LocalFloatingClock provides clockHolder,
        LocalFloatingSpace provides controller,
        LocalLowEndMode provides isLowEndMode,
        LocalGlowConfig provides glowConfig,
        content = content,
    )
}

/**
 * Gentle weightless floating motion & touch-nudge physics.
 * Never branches Compose slots or Modifier chains on [isLowEndMode], preventing toggle crashes.
 * When [collisionGroup] is specified (e.g. "home_cards"), dragging clamps cleanly at [gapDp]
 * against neighboring cards and emits subtle recoil impulses so cards never overlap.
 */
fun Modifier.weightlessFloating(
    itemKey: Any,
    phaseIndex: Int = 0,
    bobAmplitudeDp: Dp = 2.4.dp,
    driftAmplitudeDp: Dp = 1.2.dp,
    tiltMaxDeg: Float = 0.9f,
    maxNudgeDp: Dp = 10.dp,
    enableTouchNudge: Boolean = true,
    collisionGroup: String? = null,
    gapDp: Dp = 12.dp,
): Modifier = composed {
    val clock = LocalFloatingClock.current
    val space = LocalFloatingSpace.current
    val isLowEnd = LocalLowEndMode.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val bobPx = with(density) { bobAmplitudeDp.toPx() }
    val driftPx = with(density) { driftAmplitudeDp.toPx() }
    val maxNudgePx = with(density) { maxNudgeDp.toPx() }
    val gapPx = with(density) { gapDp.toPx() }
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
        targetValue = if (isTouched && !isLowEnd) 1.025f else 1.0f,
        animationSpec = FloatRestSpring,
        label = "floatingTouchScale",
    )

    var centerInRoot by remember { mutableStateOf(Offset.Zero) }
    var restRectInRoot by remember { mutableStateOf(Rect.Zero) }
    var hasPosition by remember { mutableStateOf(false) }

    // Settle offsets to zero cleanly whenever Low-End Mode turns on
    LaunchedEffect(isLowEnd) {
        if (isLowEnd) {
            isTouched = false
            touchNudgeX.snapTo(0f)
            touchNudgeY.snapTo(0f)
            neighborX.snapTo(0f)
            neighborY.snapTo(0f)
        }
    }

    DisposableEffect(space, itemKey, collisionGroup) {
        onDispose {
            space?.unregister(itemKey, collisionGroup)
        }
    }

    // Listen for nearby touch/nudge ripples from sibling floating items (constant slot, checks lowEnd dynamically)
    LaunchedEffect(space, itemKey) {
        val controller = space ?: return@LaunchedEffect
        controller.impulses.collect { impulse ->
            if (clock.isLowEndMode.value || impulse.sourceKey == itemKey || !hasPosition) return@collect
            val dx = centerInRoot.x - impulse.sourceCenter.x
            val dy = centerInRoot.y - impulse.sourceCenter.y
            val dist = hypot(dx, dy)
            if (dist in 4f..impulseRadiusPx) {
                val falloff = (1f - (dist / impulseRadiusPx)).let { it * it }
                val ux = dx / dist
                val uy = dy / dist
                val pushX = (ux * impulse.strengthPx + impulse.dirX * 0.45f) * falloff
                val pushY = (uy * impulse.strengthPx + impulse.dirY * 0.45f) * falloff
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

    this
        .onGloballyPositioned { coords ->
            if (clock.isLowEndMode.value) return@onGloballyPositioned
            val pos = coords.positionInRoot()
            val w = coords.size.width.toFloat()
            val h = coords.size.height.toFloat()
            val rect = Rect(
                left = pos.x - touchNudgeX.value - neighborX.value,
                top = pos.y - touchNudgeY.value - neighborY.value,
                right = pos.x - touchNudgeX.value - neighborX.value + w,
                bottom = pos.y - touchNudgeY.value - neighborY.value + h,
            )
            restRectInRoot = rect
            centerInRoot = rect.center
            hasPosition = true
            space?.registerPosition(itemKey, rect.center)
            if (collisionGroup != null) {
                space?.registerBounds(collisionGroup, itemKey, rect)
            }
        }
        .pointerInput(itemKey, maxNudgePx, enableTouchNudge, collisionGroup) {
            if (!enableTouchNudge) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                if (clock.isLowEndMode.value) return@awaitEachGesture

                isTouched = true
                var lastPos = down.position
                var accX = 0f
                var accY = with(density) { 2.dp.toPx() }
                var lastImpulseTimeMs = System.currentTimeMillis()

                scope.launch {
                    touchNudgeY.snapTo(accY)
                }
                if (hasPosition) {
                    space?.emitImpulse(
                        sourceKey = itemKey,
                        sourceCenter = centerInRoot,
                        strengthPx = with(density) { 14.dp.toPx() },
                    )
                }

                while (true) {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id }
                        ?: event.changes.firstOrNull()
                    if (change == null || !change.pressed) {
                        break
                    }
                    if (clock.isLowEndMode.value) break

                    val curPos = change.position
                    val delta = curPos - lastPos
                    lastPos = curPos
                    if (delta.x != 0f || delta.y != 0f) {
                        val rawX = (accX + delta.x * 0.55f).coerceIn(-maxNudgePx, maxNudgePx)
                        val rawY = (accY + delta.y * 0.55f).coerceIn(-maxNudgePx, maxNudgePx)

                        val clamped = if (collisionGroup != null && space != null && hasPosition) {
                            space.clampTranslationWithCollision(
                                group = collisionGroup,
                                selfKey = itemKey,
                                selfRestRect = restRectInRoot,
                                desiredDx = rawX,
                                desiredDy = rawY,
                                gapPx = gapPx,
                            ) { _, neighborCenter, bumpX, bumpY ->
                                val now = System.currentTimeMillis()
                                if (now - lastImpulseTimeMs >= 90L) {
                                    lastImpulseTimeMs = now
                                    space.emitImpulse(
                                        sourceKey = itemKey,
                                        sourceCenter = neighborCenter,
                                        dirX = bumpX * 1.4f,
                                        dirY = bumpY * 1.4f,
                                        strengthPx = with(density) { 12.dp.toPx() },
                                    )
                                }
                            }
                        } else {
                            Offset(rawX, rawY)
                        }

                        accX = clamped.x
                        accY = clamped.y
                        scope.launch {
                            touchNudgeX.snapTo(accX)
                            touchNudgeY.snapTo(accY)
                        }
                        val now = System.currentTimeMillis()
                        if (hasPosition && collisionGroup == null && now - lastImpulseTimeMs >= 110L) {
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
        .graphicsLayer {
            if (clock.isLowEndMode.value) {
                translationX = 0f
                translationY = 0f
                rotationZ = 0f
                rotationY = 0f
                rotationX = 0f
                scaleX = 1f
                scaleY = 1f
                return@graphicsLayer
            }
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
 * Unrestricted free-screen drag + spring snap-back modifier used for:
 * - Header Shuffle & Play buttons on detail screens
 * - Bottom Mini-Player bar (also supports optional upward pull-to-expand callback)
 */
fun Modifier.freeScreenDragSnapBack(
    dragKey: Any = Unit,
    onDragActiveChanged: ((Boolean) -> Unit)? = null,
    onDragOffsetChanged: ((Offset) -> Unit)? = null,
    onDragReleaseTrigger: ((Offset) -> Boolean)? = null,
): Modifier = composed {
    val scope = rememberCoroutineScope()
    val offsetX = remember(dragKey) { Animatable(0f) }
    val offsetY = remember(dragKey) { Animatable(0f) }
    var isDragging by remember { mutableStateOf(false) }

    val heldScale by animateFloatAsState(
        targetValue = if (isDragging) 1.05f else 1.0f,
        animationSpec = FloatRestSpring,
        label = "freeDragScale",
    )

    this
        .pointerInput(dragKey) {
            detectDragGestures(
                onDragStart = {
                    isDragging = true
                    onDragActiveChanged?.invoke(true)
                },
                onDrag = { change, dragAmount ->
                    change.consume()
                    scope.launch {
                        val nx = offsetX.value + dragAmount.x
                        val ny = offsetY.value + dragAmount.y
                        offsetX.snapTo(nx)
                        offsetY.snapTo(ny)
                        onDragOffsetChanged?.invoke(Offset(nx, ny))
                    }
                },
                onDragEnd = {
                    val releaseOffset = Offset(offsetX.value, offsetY.value)
                    val consumedByExpand = onDragReleaseTrigger?.invoke(releaseOffset) == true
                    isDragging = false
                    onDragActiveChanged?.invoke(false)
                    onDragOffsetChanged?.invoke(Offset.Zero)
                    scope.launch {
                        if (consumedByExpand) {
                            offsetX.snapTo(0f)
                            offsetY.snapTo(0f)
                        } else {
                            launch { offsetX.animateTo(0f, animationSpec = FloatRestSpring) }
                            launch { offsetY.animateTo(0f, animationSpec = FloatRestSpring) }
                        }
                    }
                },
                onDragCancel = {
                    isDragging = false
                    onDragActiveChanged?.invoke(false)
                    onDragOffsetChanged?.invoke(Offset.Zero)
                    scope.launch {
                        launch { offsetX.animateTo(0f, animationSpec = FloatRestSpring) }
                        launch { offsetY.animateTo(0f, animationSpec = FloatRestSpring) }
                    }
                },
            )
        }
        .graphicsLayer {
            translationX = offsetX.value
            translationY = offsetY.value
            scaleX = heldScale
            scaleY = heldScale
        }
}

/**
 * Animated flowing glow supporting:
 * - Flowing Rainbow RGB (default)
 * - Match Song Cover Art (adaptive smoothly cross-faded palette colors)
 * - Custom Solid / Dual-Tone Glow
 * - Off
 *
 * CRITICAL: Never branches Modifier chains on [isLowEndMode] — uses a constant drawBehind/drawWithContent
 * structure and evaluates low-end / glow mode dynamically inside the draw scopes.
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
    val boost = if (isHighlighted) 1.32f else 1.0f

    val rimAlphaState = animateFloatAsState(
        targetValue = (glowAlpha * boost).coerceIn(0f, 0.96f),
        animationSpec = FloatRestSpring,
        label = "rgbRimAlpha",
    )
    val softAuraAlphaState = animateFloatAsState(
        targetValue = (auraAlpha * boost).coerceIn(0f, 0.56f),
        animationSpec = FloatRestSpring,
        label = "rgbAuraAlpha",
    )

    val matrix = remember { Matrix() }
    var cachedSize by remember { mutableStateOf(Size.Zero) }
    var cachedSignature by remember { mutableIntStateOf(0) }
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
    val lowEndRimPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
    }

    fun resolveSweepColors(): IntArray? {
        val cfg = clock.glowConfig.value
        return when (cfg.mode) {
            GlowMode.OFF -> null
            GlowMode.RAINBOW_RGB -> RgbSpectrumColors
            GlowMode.MATCH_COVER -> {
                val c1 = clock.coverPrimaryColor.value.toArgb()
                val c2 = clock.coverSecondaryColor.value.toArgb()
                intArrayOf(c1, c2, c1, c2, c1)
            }
            GlowMode.CUSTOM_COLOR -> {
                val p = cfg.primaryColorArgb
                if (cfg.dualTone) {
                    val s = cfg.secondaryColorArgb
                    intArrayOf(p, s, p, s, p)
                } else {
                    val soft = blendArgbLight(p, 0.34f)
                    intArrayOf(p, soft, p, soft, p)
                }
            }
        }
    }

    fun ensureShader(w: Float, h: Float, colors: IntArray): SweepGradient {
        val sig = colors.contentHashCode()
        val current = cachedShader
        if (current != null && cachedSize.width == w && cachedSize.height == h && cachedSignature == sig) {
            return current
        }
        val created = SweepGradient(w / 2f, h / 2f, colors, null)
        cachedShader = created
        cachedSize = Size(w, h)
        cachedSignature = sig
        return created
    }

    this
        .drawBehind {
            if (clock.isLowEndMode.value) return@drawBehind
            val sweepColors = resolveSweepColors() ?: return@drawBehind
            val breath = clock.breathScale.value
            val softAlpha = (softAuraAlphaState.value * breath).coerceIn(0f, 0.72f)
            if (size.width <= 1f || size.height <= 1f || softAlpha <= 0.01f) return@drawBehind

            val angle = (clock.rgbAngleDeg.value + phaseOffsetDeg) % 360f
            val shader = ensureShader(size.width, size.height, sweepColors)
            matrix.setRotate(angle, size.width / 2f, size.height / 2f)
            shader.setLocalMatrix(matrix)

            val cornerPx = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
            val baseBorderPx = borderWidth.toPx()

            auraOuterPaint.shader = shader
            auraOuterPaint.strokeWidth = baseBorderPx + 9.dp.toPx()
            auraOuterPaint.alpha = (softAlpha * 0.42f * 255f).toInt().coerceIn(0, 255)

            auraMidPaint.shader = shader
            auraMidPaint.strokeWidth = baseBorderPx + 4.dp.toPx()
            auraMidPaint.alpha = (softAlpha * 0.84f * 255f).toInt().coerceIn(0, 255)

            drawIntoCanvas { canvas ->
                val native = canvas.nativeCanvas
                native.drawRoundRect(0f, 0f, size.width, size.height, cornerPx, cornerPx, auraOuterPaint)
                native.drawRoundRect(0f, 0f, size.width, size.height, cornerPx, cornerPx, auraMidPaint)
            }
        }
        .drawWithContent {
            drawContent()
            val cfg = clock.glowConfig.value
            if (cfg.mode == GlowMode.OFF) return@drawWithContent
            if (size.width <= 1f || size.height <= 1f) return@drawWithContent

            if (clock.isLowEndMode.value) {
                if (!isHighlighted) return@drawWithContent
                val borderPx = borderWidth.toPx()
                val inset = borderPx * 0.5f
                val cornerPx = (cornerRadius.toPx() - inset).coerceAtLeast(1f)
                    .coerceAtMost((size.minDimension - borderPx) / 2f)
                lowEndRimPaint.color = when (cfg.mode) {
                    GlowMode.MATCH_COVER -> clock.coverPrimaryColor.value.toArgb()
                    GlowMode.CUSTOM_COLOR -> cfg.primaryColorArgb
                    else -> 0xFF1DB954.toInt()
                }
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
                return@drawWithContent
            }

            val sweepColors = resolveSweepColors() ?: return@drawWithContent
            val rimAlpha = (rimAlphaState.value * clock.breathScale.value).coerceIn(0f, 0.98f)
            if (rimAlpha <= 0.01f) return@drawWithContent

            val angle = (clock.rgbAngleDeg.value + phaseOffsetDeg) % 360f
            val shader = ensureShader(size.width, size.height, sweepColors)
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

private fun blendArgbLight(argb: Int, whiteRatio: Float): Int {
    val a = (argb ushr 24) and 0xFF
    val r = ((argb ushr 16) and 0xFF)
    val g = ((argb ushr 8) and 0xFF)
    val b = (argb and 0xFF)
    val nr = (r + ((255 - r) * whiteRatio)).toInt().coerceIn(0, 255)
    val ng = (g + ((255 - g) * whiteRatio)).toInt().coerceIn(0, 255)
    val nb = (b + ((255 - b) * whiteRatio)).toInt().coerceIn(0, 255)
    return (a shl 24) or (nr shl 16) or (ng shl 8) or nb
}
