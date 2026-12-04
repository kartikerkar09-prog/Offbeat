package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.service.StartupSoundPlayer
import com.example.ui.theme.OffbeatBlack
import com.example.ui.theme.OffbeatGray
import com.example.ui.theme.OffbeatGreen
import com.example.ui.theme.OffbeatWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-screen 2.8-second OffBeat Startup Loading Screen featuring an assembled emblem formation:
 * 1) Curved #1DB954 vinyl arc segments fly in from distinct angles, rotating & bending into the vinyl ring.
 * 2) Slim green and glowing white audio-ribbon strands weave & spiral across the center into the off-center pulse wave.
 * 3) A breathing green glow ring expands outward, followed by the tagline & slow-moving #1DB954 flow progress bar.
 *
 * Reads all Animatable values inside graphicsLayer/Canvas/drawBehind lambdas to avoid per-frame recompositions.
 */
@Composable
fun OffbeatLoadingScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    shouldPlaySound: suspend () -> Boolean = { true },
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    val tileReveal = remember { Animatable(0f) }
    val arcFormation = remember { Animatable(0f) }
    val ribbonWeave = remember { Animatable(0f) }
    val lockGlow = remember { Animatable(0f) }
    val lightSweep = remember { Animatable(-0.25f) }
    val taglineGlide = remember { Animatable(0f) }
    val loadProgress = remember { Animatable(0f) }
    val barShimmer = remember { Animatable(0f) }
    val exitFade = remember { Animatable(0f) }

    val activeTrackRef = remember { arrayOfNulls<android.media.AudioTrack>(1) }

    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            StartupSoundPlayer.releaseQuietly(activeTrackRef[0])
            activeTrackRef[0] = null
        }
    }

    LaunchedEffect(Unit) {
        val gentleCurve = CubicBezierEasing(0.16f, 0.86f, 0.28f, 1.0f)

        launch {
            if (shouldPlaySound()) {
                activeTrackRef[0] = StartupSoundPlayer.playStartupChime(context)
            }
        }

        launch {
            tileReveal.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
            )
        }
        launch {
            arcFormation.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1350, easing = gentleCurve),
            )
        }
        launch {
            delay(460L)
            ribbonWeave.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1220, easing = gentleCurve),
            )
        }
        launch {
            delay(1480L)
            lockGlow.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1020, easing = FastOutSlowInEasing),
            )
        }
        launch {
            delay(1520L)
            lightSweep.animateTo(
                targetValue = 1.35f,
                animationSpec = tween(durationMillis = 900, easing = LinearEasing),
            )
        }
        launch {
            delay(1450L)
            taglineGlide.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 780, easing = FastOutSlowInEasing),
            )
        }
        launch {
            loadProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 2480, easing = FastOutSlowInEasing),
            )
        }
        launch {
            barShimmer.animateTo(
                targetValue = 2f,
                animationSpec = tween(durationMillis = 2500, easing = LinearEasing),
            )
        }

        // Hold briefly at 100%, then smoothly dissolve into Welcome/Home screen (~2.85s total)
        delay(2540L)
        exitFade.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        )
        StartupSoundPlayer.releaseQuietly(activeTrackRef[0])
        activeTrackRef[0] = null
        onFinished()
    }

    val statusText by remember {
        derivedStateOf {
            val p = loadProgress.value
            when {
                p < 0.44f -> "Tuning your off-grid library..."
                p < 0.84f -> "Preparing mixes & stats..."
                else -> "Ready to flow"
            }
        }
    }

    val glowRadiusPx = with(density) { 440.dp.toPx() }
    val taglineMaxTransPx = with(density) { 34.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                val exitVal = exitFade.value
                alpha = 1f - exitVal
                val s = 1f + exitVal * 0.04f
                scaleX = s
                scaleY = s
            }
            .background(OffbeatBlack)
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF143822).copy(alpha = 0.55f + lockGlow.value * 0.25f),
                            OffbeatBlack,
                            OffbeatBlack,
                        ),
                        radius = glowRadiusPx,
                    )
                )
            }
            .testTag("offbeat_loading_screen"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 32.dp),
        ) {
            AssembledOffbeatLogo(
                tileRevealProvider = { tileReveal.value },
                arcFormationProvider = { arcFormation.value },
                ribbonWeaveProvider = { ribbonWeave.value },
                lockGlowProvider = { lockGlow.value },
                lightSweepProvider = { lightSweep.value },
                modifier = Modifier.size(230.dp),
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    val textP = taglineGlide.value
                    translationY = (1f - textP) * taglineMaxTransPx
                    alpha = textP
                },
            ) {
                Text(
                    text = stringResource(id = R.string.app_name),
                    style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = OffbeatWhite,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(id = R.string.tagline),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                    color = OffbeatGreen,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(modifier = Modifier.height(34.dp))

            // Slow-moving #1DB954 flow progress bar / wave meter
            Box(
                modifier = Modifier
                    .width(216.dp)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(0f, 0.5f)
                            scaleX = loadProgress.value.coerceIn(0.02f, 1f)
                        }
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFF159142),
                                    OffbeatGreen,
                                    Color(0xFF53EA88),
                                )
                            )
                        )
                        .drawWithContent {
                            drawContent()
                            val shimmer = barShimmer.value % 1f
                            val w = size.width
                            val bw = 54.dp.toPx()
                            val cx = -bw + (w + bw * 2f) * shimmer
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.52f),
                                        Color.Transparent,
                                    ),
                                    startX = cx - bw * 0.5f,
                                    endX = cx + bw * 0.5f,
                                ),
                            )
                        },
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            AnimatedContent(
                targetState = statusText,
                transitionSpec = {
                    (slideInVertically(tween(420)) { it / 3 } + fadeIn(tween(420))) togetherWith
                        (slideOutVertically(tween(300)) { -it / 3 } + fadeOut(tween(300)))
                },
                label = "loadingStatusText",
            ) { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = OffbeatGray,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun AssembledOffbeatLogo(
    tileRevealProvider: () -> Float,
    arcFormationProvider: () -> Float,
    ribbonWeaveProvider: () -> Float,
    lockGlowProvider: () -> Float,
    lightSweepProvider: () -> Float,
    modifier: Modifier = Modifier,
) {
    val arcDefs = remember {
        listOf(
            ArcPiece(startDeg = 180f, startOffset = Offset(-92f, -72f), startRotDeg = -115f, curveLift = -22f),
            ArcPiece(startDeg = 270f, startOffset = Offset(96f, -66f), startRotDeg = 105f, curveLift = -20f),
            ArcPiece(startDeg = 0f, startOffset = Offset(86f, 84f), startRotDeg = -98f, curveLift = 22f),
            ArcPiece(startDeg = 90f, startOffset = Offset(-88f, 78f), startRotDeg = 112f, curveLift = 20f),
        )
    }
    val strandConfigs = remember {
        listOf(
            RibbonStrand(
                enterOffsetX = -110f,
                enterOffsetY = -36f,
                spiralAmp = 28f,
                phase = 0.0f,
                color = Color(0xFF63F293),
                strokeFactor = 0.025f,
                fadesOnSettle = true,
            ),
            RibbonStrand(
                enterOffsetX = 110f,
                enterOffsetY = 34f,
                spiralAmp = -26f,
                phase = PI.toFloat() * 0.65f,
                color = OffbeatWhite,
                strokeFactor = 0.028f,
                fadesOnSettle = true,
            ),
            RibbonStrand(
                enterOffsetX = -56f,
                enterOffsetY = 48f,
                spiralAmp = 18f,
                phase = PI.toFloat() * 0.3f,
                color = OffbeatGreen,
                strokeFactor = 0.046f,
                fadesOnSettle = false,
            ),
        )
    }
    val cutoutPath = remember { Path() }
    val strandPath = remember { Path() }
    val clipRoundedPath = remember { Path() }

    Canvas(modifier = modifier) {
        val tileReveal = tileRevealProvider()
        val arcFormation = arcFormationProvider()
        val ribbonWeave = ribbonWeaveProvider()
        val lockGlow = lockGlowProvider()
        val lightSweep = lightSweepProvider()

        val canvasW = size.width
        val canvasH = size.height
        val center = Offset(canvasW / 2f, canvasH / 2f)

        // Centered 124dp emblem footprint inside the 230dp assembly field
        val iconSide = canvasW * 0.54f
        val iconTopLeft = Offset(
            x = (canvasW - iconSide) / 2f,
            y = (canvasH - iconSide) / 2f,
        )
        val iconSize = Size(iconSide, iconSide)
        val corner = iconSide * 0.24f

        // Stage 3: Breathing green glow ring expanding once pieces lock together
        if (lockGlow > 0f) {
            val glowAlpha = sin(lockGlow * PI).toFloat().coerceIn(0f, 1f)
            drawCircle(
                color = OffbeatGreen.copy(alpha = glowAlpha * 0.55f),
                radius = iconSide * (0.48f + lockGlow * 0.36f),
                center = center,
                style = Stroke(width = 3.dp.toPx() * (1f - lockGlow * 0.45f)),
            )
            drawCircle(
                color = OffbeatGreen.copy(alpha = glowAlpha * 0.26f),
                radius = iconSide * (0.42f + lockGlow * 0.48f),
                center = center,
                style = Stroke(width = 1.8.dp.toPx()),
            )
        }

        // Matte charcoal rounded square (#121212) materializing beneath converging arcs
        val tileScale = 0.72f + tileReveal * 0.28f
        val tileAlpha = (tileReveal * 1.15f).coerceIn(0f, 1f)
        withTransform({
            scale(scaleX = tileScale, scaleY = tileScale, pivot = center)
        }) {
            drawRoundRect(
                color = OffbeatBlack.copy(alpha = tileAlpha),
                topLeft = iconTopLeft,
                size = iconSize,
                cornerRadius = CornerRadius(corner, corner),
            )
            drawRoundRect(
                color = OffbeatGreen.copy(alpha = 0.28f * tileAlpha + lockGlow * 0.25f),
                topLeft = iconTopLeft,
                size = iconSize,
                cornerRadius = CornerRadius(corner, corner),
                style = Stroke(width = 2.dp.toPx()),
            )
        }

        val discR = iconSide * 0.34f
        val discCenter = Offset(center.x - iconSide * 0.025f, center.y + iconSide * 0.015f)
        val ringStroke = iconSide * 0.11f

        // Stage 1: 4 Curved #1DB954 vinyl arc segments entering from different angles & bending into the ring
        val arcAlpha = (arcFormation * 1.6f).coerceIn(0f, 1f)
        val arcP = arcFormation.coerceIn(0f, 1f)
        val arcSin = sin(arcP * PI).toFloat()
        val sweepDeg = 52f + arcP * 40f
        val curR = discR * (1.28f - arcP * 0.28f)
        val grooveR = curR * 0.62f

        for (i in arcDefs.indices) {
            val piece = arcDefs[i]
            val arcLift = arcSin * piece.curveLift.dp.toPx()
            val curOffset = Offset(
                x = (1f - arcP) * piece.startOffset.x.dp.toPx(),
                y = (1f - arcP) * piece.startOffset.y.dp.toPx() + arcLift,
            )
            val curRot = (1f - arcP) * piece.startRotDeg
            val pieceCenter = discCenter + curOffset

            withTransform({
                rotate(degrees = curRot, pivot = pieceCenter)
            }) {
                drawArc(
                    color = OffbeatGreen.copy(alpha = arcAlpha),
                    startAngle = piece.startDeg,
                    sweepAngle = sweepDeg,
                    useCenter = false,
                    topLeft = Offset(pieceCenter.x - curR, pieceCenter.y - curR),
                    size = Size(curR * 2f, curR * 2f),
                    style = Stroke(width = ringStroke, cap = StrokeCap.Round),
                )
                drawArc(
                    color = OffbeatGreen.copy(alpha = 0.42f * arcAlpha),
                    startAngle = piece.startDeg + 4f,
                    sweepAngle = sweepDeg - 4f,
                    useCenter = false,
                    topLeft = Offset(pieceCenter.x - grooveR, pieceCenter.y - grooveR),
                    size = Size(grooveR * 2f, grooveR * 2f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }

        // Stage 2: Multiple slim green & glowing white audio-ribbon strands spiraling/weaving into the pulse wave
        if (ribbonWeave > 0f) {
            val wP = ribbonWeave.coerceIn(0f, 1f)
            val ribbonAlpha = (wP * 1.5f).coerceIn(0f, 1f)
            val cutoutAlpha = ((wP - 0.55f) / 0.45f).coerceIn(0f, 1f)

            val p0x = iconTopLeft.x + iconSide * 0.14f
            val p0y = iconTopLeft.y + iconSide * 0.66f
            val p1x = iconTopLeft.x + iconSide * 0.36f
            val p1y = iconTopLeft.y + iconSide * 0.56f
            val p2x = iconTopLeft.x + iconSide * 0.44f
            val p2y = iconTopLeft.y + iconSide * 0.34f
            val p3x = iconTopLeft.x + iconSide * 0.56f
            val p3y = iconTopLeft.y + iconSide * 0.70f
            val p4x = iconTopLeft.x + iconSide * 0.65f
            val p4y = iconTopLeft.y + iconSide * 0.42f
            val p5x = iconTopLeft.x + iconSide * 0.87f
            val p5y = iconTopLeft.y + iconSide * 0.32f

            if (cutoutAlpha > 0f) {
                cutoutPath.reset()
                cutoutPath.moveTo(p0x, p0y)
                cutoutPath.lineTo(p1x, p1y)
                cutoutPath.lineTo(p2x, p2y)
                cutoutPath.lineTo(p3x, p3y)
                cutoutPath.lineTo(p4x, p4y)
                cutoutPath.lineTo(p5x, p5y)
                drawPath(
                    path = cutoutPath,
                    color = OffbeatBlack.copy(alpha = cutoutAlpha),
                    style = Stroke(
                        width = iconSide * 0.11f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }

            drawCircle(
                color = OffbeatGreen.copy(alpha = ribbonAlpha),
                radius = iconSide * 0.055f * (0.4f + wP * 0.6f),
                center = discCenter,
            )

            val damp = 1f - wP
            val pointXs = floatArrayOf(p0x, p1x, p2x, p3x, p4x, p5x)
            val pointYs = floatArrayOf(p0y, p1y, p2y, p3y, p4y, p5y)

            for (sIdx in strandConfigs.indices) {
                val strand = strandConfigs[sIdx]
                val strandAlpha = if (strand.fadesOnSettle) {
                    ribbonAlpha * (1f - ((wP - 0.78f) / 0.22f).coerceIn(0f, 1f))
                } else {
                    ribbonAlpha
                }
                if (strandAlpha > 0.01f) {
                    strandPath.reset()
                    val spiralPx = strand.spiralAmp.dp.toPx() * damp
                    val enterPxX = strand.enterOffsetX.dp.toPx() * damp
                    val enterPxY = strand.enterOffsetY.dp.toPx() * damp
                    for (idx in pointXs.indices) {
                        val sx = cos(wP * 2.5f * PI + strand.phase + idx * 0.7f).toFloat() * spiralPx + enterPxX
                        val sy = sin(wP * 2.5f * PI + strand.phase + idx * 0.85f).toFloat() * spiralPx + enterPxY
                        val px = pointXs[idx] + sx
                        val py = pointYs[idx] + sy
                        if (idx == 0) strandPath.moveTo(px, py) else strandPath.lineTo(px, py)
                    }
                    drawPath(
                        path = strandPath,
                        color = strand.color.copy(alpha = strandAlpha),
                        style = Stroke(
                            width = iconSide * strand.strokeFactor,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                }
            }
        }

        // Stage 3b: Diagonal light shimmer sweep clipped cleanly to the rounded-square emblem
        if (lightSweep in -0.2f..1.35f) {
            clipRoundedPath.reset()
            clipRoundedPath.addRoundRect(
                RoundRect(
                    left = iconTopLeft.x,
                    top = iconTopLeft.y,
                    right = iconTopLeft.x + iconSide,
                    bottom = iconTopLeft.y + iconSide,
                    cornerRadius = CornerRadius(corner, corner),
                )
            )
            clipPath(clipRoundedPath) {
                val sweepW = iconSide * 0.48f
                val sweepX = iconTopLeft.x - sweepW + (iconSide + sweepW * 2f) * lightSweep
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            OffbeatGreen.copy(alpha = 0.24f),
                            Color.White.copy(alpha = 0.42f),
                            OffbeatGreen.copy(alpha = 0.24f),
                            Color.Transparent,
                        ),
                        start = Offset(sweepX - sweepW * 0.5f, iconTopLeft.y),
                        end = Offset(sweepX + sweepW * 0.5f, iconTopLeft.y + iconSide),
                    ),
                    topLeft = iconTopLeft,
                    size = iconSize,
                )
            }
        }
    }
}

private data class ArcPiece(
    val startDeg: Float,
    val startOffset: Offset,
    val startRotDeg: Float,
    val curveLift: Float,
)

private data class RibbonStrand(
    val enterOffsetX: Float,
    val enterOffsetY: Float,
    val spiralAmp: Float,
    val phase: Float,
    val color: Color,
    val strokeFactor: Float,
    val fadesOnSettle: Boolean,
)
