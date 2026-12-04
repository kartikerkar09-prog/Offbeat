package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.TrackEntity
import com.example.data.model.ArtistProfileInfo
import com.example.data.model.AudioEffectsUiState
import com.example.data.scanner.LyricsResult
import com.example.service.PlaybackUiState
import com.example.service.RepeatMode
import com.example.ui.components.AboutArtistCard
import com.example.ui.components.AlbumArtImage
import com.example.ui.components.AnimatedLikeHeartButton
import com.example.ui.components.FlowPulseRings
import com.example.ui.components.LocalLowEndMode
import com.example.ui.components.OffbeatSpring
import com.example.ui.components.PaletteExtractor
import com.example.ui.components.blendDark
import com.example.ui.components.flowClickable
import com.example.ui.components.flowWaveFeedback
import com.example.ui.components.formatDuration
import com.example.ui.components.rgbFlowGlow
import com.example.ui.components.weightlessFloating
import com.example.ui.theme.OffbeatBlack
import com.example.ui.theme.OffbeatDivider
import com.example.ui.theme.OffbeatElevated
import com.example.ui.theme.OffbeatGray
import com.example.ui.theme.OffbeatGreen
import com.example.ui.theme.OffbeatSurface
import com.example.ui.theme.OffbeatWhite
import com.example.ui.viewmodel.LyricsUiState
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun NowPlayingScreen(
    playbackState: PlaybackUiState,
    lyricsState: LyricsUiState,
    skipDirection: Int = 1,
    audioEffectsState: AudioEffectsUiState = AudioEffectsUiState(),
    artistProfile: ArtistProfileInfo? = null,
    isLoadingArtistProfile: Boolean = false,
    onCollapse: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleLike: (TrackEntity) -> Unit,
    onOpenMenu: (TrackEntity) -> Unit,
    onJumpToQueueIndex: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onRefreshLyrics: (TrackEntity) -> Unit = {},
    onOpenAudioEffects: () -> Unit = {},
    onToggleFollowArtist: () -> Unit = {},
    onOpenArtistDetail: (String) -> Unit = {},
) {
    BackHandler(onBack = onCollapse)

    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val isLowEnd = LocalLowEndMode.current
    val track = playbackState.currentTrack

    var dominantColor by remember(track?.artworkPath) { mutableStateOf(OffbeatElevated) }
    LaunchedEffect(track?.artworkPath) {
        dominantColor = PaletteExtractor.extractDominantColor(track?.artworkPath, OffbeatElevated)
    }
    val animatedTopColor by animateColorAsState(
        targetValue = blendDark(dominantColor, OffbeatBlack, 0.25f),
        label = "nowPlayingBgTop",
    )
    val animatedMidColor by animateColorAsState(
        targetValue = blendDark(dominantColor, OffbeatBlack, 0.72f),
        label = "nowPlayingBgMid",
    )

    // Sheet vertical pull-to-collapse physics
    val sheetDragY = remember { Animatable(0f) }

    // 3D Album Card scale (1.04f when playing vs 0.96f when paused) & vinyl slide out
    val artScale by animateFloatAsState(
        targetValue = if (playbackState.isPlaying) 1.04f else 0.96f,
        animationSpec = OffbeatSpring.BouncyFloat,
        label = "artwork3DScale",
    )
    val vinylSlideProgress by animateFloatAsState(
        targetValue = if (playbackState.isPlaying) 1f else 0f,
        animationSpec = OffbeatSpring.BouncyFloat,
        label = "vinylSlideProgress",
    )

    // Continuous vinyl spin angle when playing (paused when inline lyrics open or low-end mode stops idle spinning)
    val vinylSpinAngle = remember { Animatable(0f) }
    var showLiveLyricsInline by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(playbackState.isPlaying, showLiveLyricsInline, isLowEnd) {
        while (isActive && playbackState.isPlaying && !showLiveLyricsInline && !isLowEnd) {
            val target = vinylSpinAngle.value + 360f
            vinylSpinAngle.animateTo(
                targetValue = target,
                animationSpec = tween(durationMillis = 4800, easing = LinearEasing),
            )
        }
    }

    // 3D Album Swipe & Tilt physics
    val artDragX = remember { Animatable(0f) }
    val artDragY = remember { Animatable(0f) }
    var lastDragVelX by remember { mutableFloatStateOf(0f) }

    // Shuffle & Repeat nudge rotation animations
    val shuffleRotation = remember { Animatable(0f) }
    val repeatRotation = remember { Animatable(0f) }

    // Continuous horizontal flow arc when skipping Next/Previous
    val trackSkipProgress = remember { Animatable(1f) }
    val progressFlowSweep = remember { Animatable(0f) }
    var lastTrackId by remember { mutableStateOf(track?.id) }
    var lastIndex by remember { mutableIntStateOf(playbackState.currentIndex) }
    var effectiveDir by remember { mutableIntStateOf(skipDirection) }
    var suppressNextArc by remember { mutableStateOf(false) }

    LaunchedEffect(track?.id) {
        val currentId = track?.id
        if (currentId != null && lastTrackId != null && currentId != lastTrackId) {
            effectiveDir = if (playbackState.currentIndex != lastIndex) {
                if (playbackState.currentIndex > lastIndex) 1 else -1
            } else {
                skipDirection
            }
            if (!suppressNextArc) {
                launch {
                    trackSkipProgress.snapTo(0f)
                    trackSkipProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing),
                    )
                }
            }
            suppressNextArc = false
            launch {
                progressFlowSweep.snapTo(0.01f)
                progressFlowSweep.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 920, easing = FastOutSlowInEasing),
                )
                progressFlowSweep.snapTo(0f)
            }
        }
        lastTrackId = currentId
        lastIndex = playbackState.currentIndex
    }

    var showRemainingTime by remember { mutableStateOf(true) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showLyricsSheet by remember { mutableStateOf(false) }

    val durationMs = playbackState.durationMs.coerceAtLeast(1L)
    val actualFraction = (playbackState.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    val animatedActualFraction by animateFloatAsState(
        targetValue = actualFraction,
        animationSpec = tween(durationMillis = 360, easing = LinearEasing),
        label = "nowPlayingProgressFlow",
    )
    val sliderFraction = if (isScrubbing) scrubFraction else animatedActualFraction
    val displayPosMs = if (isScrubbing) (scrubFraction * durationMs).toLong() else playbackState.positionMs

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = sheetDragY.value
                val shrink = (sheetDragY.value / 2400f).coerceIn(0f, 0.08f)
                scaleX = 1f - shrink
                scaleY = 1f - shrink
            }
            .background(
                Brush.verticalGradient(
                    colors = listOf(animatedTopColor, animatedMidColor, OffbeatBlack),
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (track == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No track selected", color = OffbeatGray)
            }
            return@Box
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar with pull-down-to-collapse gesture
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onVerticalDrag = { _, dragAmount ->
                                scope.launch {
                                    val next = (sheetDragY.value + dragAmount).coerceAtLeast(0f)
                                    sheetDragY.snapTo(next)
                                }
                            },
                            onDragEnd = {
                                scope.launch {
                                    if (sheetDragY.value > 220f) {
                                        onCollapse()
                                        sheetDragY.snapTo(0f)
                                    } else {
                                        sheetDragY.animateTo(0f, OffbeatSpring.BouncyFloat)
                                    }
                                }
                            },
                            onDragCancel = {
                                scope.launch { sheetDragY.animateTo(0f, OffbeatSpring.BouncyFloat) }
                            },
                        )
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val collapseInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = onCollapse,
                    interactionSource = collapseInteraction,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .weightlessFloating(
                            itemKey = "np_collapse",
                            phaseIndex = 0,
                            bobAmplitudeDp = 1.8.dp,
                            driftAmplitudeDp = 1.0.dp,
                            maxNudgeDp = 8.dp,
                        )
                        .rgbFlowGlow(
                            cornerRadius = 24.dp,
                            borderWidth = 1.2.dp,
                            glowAlpha = 0.40f,
                            auraAlpha = 0.14f,
                            phaseOffsetDeg = 15f,
                        )
                        .flowWaveFeedback(collapseInteraction, pressedScale = 0.88f)
                        .testTag("now_playing_collapse"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Collapse player",
                        tint = OffbeatWhite,
                        modifier = Modifier.size(32.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "PLAYING FROM ${playbackState.sourceLabel.uppercase()}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = OffbeatWhite.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }

                val menuInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = { onOpenMenu(track) },
                    interactionSource = menuInteraction,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .weightlessFloating(
                            itemKey = "np_menu",
                            phaseIndex = 1,
                            bobAmplitudeDp = 1.8.dp,
                            driftAmplitudeDp = 1.0.dp,
                            maxNudgeDp = 8.dp,
                        )
                        .rgbFlowGlow(
                            cornerRadius = 24.dp,
                            borderWidth = 1.2.dp,
                            glowAlpha = 0.40f,
                            auraAlpha = 0.14f,
                            phaseOffsetDeg = 60f,
                        )
                        .flowWaveFeedback(menuInteraction, pressedScale = 0.88f)
                        .testTag("now_playing_menu"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "Song options",
                        tint = OffbeatWhite,
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Compact Spotify-style segmented toggle: Artwork <-> Live Lyrics
            StageModeSwitchPill(
                showLyrics = showLiveLyricsInline,
                onSelectLyrics = { showLiveLyricsInline = it },
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Main Stage: Swaps smoothly between 3D Vinyl Album Stage and Spotify-Style Live Lyrics
            AnimatedContent(
                targetState = showLiveLyricsInline,
                transitionSpec = {
                    (fadeIn(tween(420)) + scaleIn(OffbeatSpring.BouncyFloat, initialScale = 0.94f)) togetherWith
                        (fadeOut(tween(300)) + scaleOut(OffbeatSpring.SnappyFloat, targetScale = 0.94f))
                },
                label = "nowPlayingMainStage",
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 360.dp)
                    .padding(horizontal = 8.dp)
                    .aspectRatio(1f),
            ) { isLyricsView ->
                if (!isLyricsView) {
                    // 3D Album Cover + Sliding Glossy Spinning Vinyl Disc
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp)
                            .weightlessFloating(
                                itemKey = "np_3d_stage_${track.id}",
                                phaseIndex = 2,
                                bobAmplitudeDp = 3.0.dp,
                                driftAmplitudeDp = 1.5.dp,
                                tiltMaxDeg = 1.0f,
                                enableTouchNudge = false,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        val maxSlidePx = with(density) { (maxWidth * 0.24f).toPx() }
                        val swipeThresholdPx = with(density) { 108.dp.toPx() }
                        val coverRatio = 1f - (vinylSlideProgress * 0.14f)

                        val dragX = artDragX.value
                        val dragY = artDragY.value
                        val skipP = trackSkipProgress.value.coerceIn(0f, 1f)
                        val arcXOffset = (1f - skipP) * effectiveDir * with(density) { 185.dp.toPx() }
                        val arcLiftY = -sin(skipP * PI).toFloat() * with(density) { 26.dp.toPx() }
                        val arcRotY = (1f - skipP) * effectiveDir * 16f

                        val tiltY = ((dragX / 14f) + arcRotY).coerceIn(-24f, 24f)
                        val tiltX = (-dragY / 16f).coerceIn(-14f, 14f)
                        val dragAlpha = (1f - (abs(dragX) / (swipeThresholdPx * 2.4f))).coerceIn(0.25f, 1f)
                        val swipeAlpha = dragAlpha * (0.28f + skipP * 0.72f)

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(track.id) {
                                    detectDragGestures(
                                        onDragStart = { lastDragVelX = 0f },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            lastDragVelX = dragAmount.x
                                            scope.launch {
                                                artDragX.snapTo((artDragX.value + dragAmount.x).coerceIn(-520f, 520f))
                                                artDragY.snapTo((artDragY.value + dragAmount.y * 0.55f).coerceIn(-160f, 160f))
                                            }
                                        },
                                        onDragEnd = {
                                            scope.launch {
                                                val x = artDragX.value
                                                if (x < -swipeThresholdPx || lastDragVelX < -32f) {
                                                    suppressNextArc = true
                                                    launch {
                                                        artDragX.animateTo(-620f, OffbeatSpring.SnappyFloat)
                                                        onSkipNext()
                                                        artDragX.snapTo(420f)
                                                        artDragX.animateTo(0f, OffbeatSpring.BouncyFloat)
                                                    }
                                                    launch { artDragY.animateTo(0f, OffbeatSpring.BouncyFloat) }
                                                } else if (x > swipeThresholdPx || lastDragVelX > 32f) {
                                                    suppressNextArc = true
                                                    launch {
                                                        artDragX.animateTo(620f, OffbeatSpring.SnappyFloat)
                                                        onSkipPrevious()
                                                        artDragX.snapTo(-420f)
                                                        artDragX.animateTo(0f, OffbeatSpring.BouncyFloat)
                                                    }
                                                    launch { artDragY.animateTo(0f, OffbeatSpring.BouncyFloat) }
                                                } else {
                                                    launch { artDragX.animateTo(0f, OffbeatSpring.BouncyFloat) }
                                                    launch { artDragY.animateTo(0f, OffbeatSpring.BouncyFloat) }
                                                }
                                            }
                                        },
                                        onDragCancel = {
                                            scope.launch {
                                                launch { artDragX.animateTo(0f, OffbeatSpring.BouncyFloat) }
                                                launch { artDragY.animateTo(0f, OffbeatSpring.BouncyFloat) }
                                            }
                                        },
                                    )
                                }
                                .graphicsLayer {
                                    cameraDistance = 12f * density.density
                                    translationX = dragX + arcXOffset
                                    translationY = dragY * 0.35f + arcLiftY
                                    rotationX = tiltX
                                    rotationY = tiltY
                                    scaleX = artScale
                                    scaleY = artScale
                                    alpha = swipeAlpha
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (!isLowEnd && playbackState.isPlaying) {
                                CircularVisualizerRing(
                                    bands = audioEffectsState.visualizerBands,
                                    accentColor = dominantColor,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            // Glossy spinning vinyl disc emerging from behind the cover
                            GlossyVinylDisc(
                                modifier = Modifier
                                    .fillMaxSize(coverRatio * 0.94f)
                                    .graphicsLayer {
                                        translationX = vinylSlideProgress * maxSlidePx
                                        rotationZ = vinylSpinAngle.value
                                        alpha = (0.35f + vinylSlideProgress * 0.65f)
                                    },
                            )

                            // Front 3D album cover with subtle shift left when vinyl slides out
                            Box(
                                modifier = Modifier
                                    .fillMaxSize(coverRatio)
                                    .graphicsLayer {
                                        translationX = -vinylSlideProgress * (maxSlidePx * 0.48f)
                                    }
                                    .rgbFlowGlow(
                                        cornerRadius = 12.dp,
                                        borderWidth = 2.0.dp,
                                        glowAlpha = if (playbackState.isPlaying) 0.90f else 0.52f,
                                        auraAlpha = if (playbackState.isPlaying) 0.32f else 0.14f,
                                        phaseOffsetDeg = 110f,
                                        isHighlighted = playbackState.isPlaying,
                                    )
                                    .shadow(
                                        elevation = if (playbackState.isPlaying) 22.dp else 10.dp,
                                        shape = RoundedCornerShape(12.dp),
                                        ambientColor = dominantColor,
                                        spotColor = Color.Black,
                                    ),
                            ) {
                                AlbumArtImage(
                                    artworkPath = track.artworkPath,
                                    contentDescription = "${track.title} album art",
                                    modifier = Modifier.fillMaxSize(),
                                    cornerRadius = 12.dp,
                                    decodeSizeDp = 320.dp,
                                )
                            }
                        }
                    }
                } else {
                    LiveLyricsStageCard(
                        track = track,
                        lyricsState = lyricsState,
                        currentPositionMs = playbackState.positionMs,
                        dominantColor = dominantColor,
                        onSeekTo = onSeekTo,
                        onRetryFetch = { onRefreshLyrics(track) },
                        onExpandFullSheet = { showLyricsSheet = true },
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("live_lyrics_inline_card"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Title + Artist (steady & readable; horizontal flow arc on track skip) + Animated Heart
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedContent(
                    targetState = track,
                    contentKey = { it.id },
                    transitionSpec = {
                        val dir = effectiveDir
                        (slideInHorizontally(OffbeatSpring.BouncyIntOffset) { w -> dir * (w * 0.45f).toInt() } +
                            slideInVertically(OffbeatSpring.BouncyIntOffset) { h -> -h / 3 } +
                            fadeIn(tween(720))) togetherWith
                            (slideOutHorizontally(tween(520)) { w -> -dir * (w * 0.45f).toInt() } +
                                fadeOut(tween(460)))
                    },
                    label = "nowPlayingTitleFlowArc",
                    modifier = Modifier.weight(1f),
                ) { animatedTrack ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = animatedTrack.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = OffbeatWhite,
                            maxLines = 1,
                            modifier = Modifier.basicMarquee(),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = animatedTrack.artist,
                            style = MaterialTheme.typography.bodyLarge,
                            color = OffbeatGray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onOpenArtistDetail(animatedTrack.artist) }
                                .padding(vertical = 2.dp)
                                .testTag("now_playing_artist_button"),
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                AnimatedLikeHeartButton(
                    isLiked = track.isLiked,
                    onClick = { onToggleLike(track) },
                    iconSize = 28.dp,
                    testTagName = "now_playing_like",
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Interactive seek slider with flowing green wave sweep on track change
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawWithContent {
                        drawContent()
                        val sw = progressFlowSweep.value
                        if (sw > 0f && sw < 1f) {
                            val w = size.width
                            val beamW = w * 0.36f
                            val cx = if (effectiveDir >= 0) {
                                -beamW + (w + beamW * 2f) * sw
                            } else {
                                w + beamW - (w + beamW * 2f) * sw
                            }
                            val fade = sin(sw * PI).toFloat()
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        OffbeatGreen.copy(alpha = 0.42f * fade),
                                        OffbeatWhite.copy(alpha = 0.28f * fade),
                                        Color.Transparent,
                                    ),
                                    startX = cx - beamW * 0.5f,
                                    endX = cx + beamW * 0.5f,
                                ),
                                topLeft = Offset(0f, size.height * 0.35f),
                                size = androidx.compose.ui.geometry.Size(w, size.height * 0.3f),
                            )
                        }
                    },
            ) {
                Slider(
                    value = sliderFraction,
                    onValueChange = { value ->
                        isScrubbing = true
                        scrubFraction = value
                    },
                    onValueChangeFinished = {
                        val targetMs = (scrubFraction * durationMs).toLong()
                        onSeekTo(targetMs)
                        isScrubbing = false
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = OffbeatWhite,
                        activeTrackColor = OffbeatWhite,
                        inactiveTrackColor = OffbeatWhite.copy(alpha = 0.24f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("now_playing_seek_slider"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatDuration(displayPosMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = OffbeatGray,
                )
                Text(
                    text = if (showRemainingTime) {
                        "-${formatDuration((durationMs - displayPosMs).coerceAtLeast(0L))}"
                    } else {
                        formatDuration(durationMs)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = OffbeatGray,
                    modifier = Modifier.clickable { showRemainingTime = !showRemainingTime },
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Controls row: Shuffle, Previous, Play/Pause Morph, Next, Repeat
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                ControlWithActiveDot(
                    active = playbackState.shuffleEnabled,
                    onClick = {
                        scope.launch {
                            shuffleRotation.snapTo(-22f)
                            shuffleRotation.animateTo(0f, OffbeatSpring.BouncyFloat)
                        }
                        onToggleShuffle()
                    },
                    testTag = "now_playing_shuffle",
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (playbackState.shuffleEnabled) OffbeatGreen else OffbeatWhite,
                        modifier = Modifier
                            .size(26.dp)
                            .graphicsLayer { rotationZ = shuffleRotation.value },
                    )
                }

                val prevInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = onSkipPrevious,
                    interactionSource = prevInteraction,
                    modifier = Modifier
                        .size(52.dp)
                        .weightlessFloating(
                            itemKey = "np_prev",
                            phaseIndex = 3,
                            bobAmplitudeDp = 2.0.dp,
                            driftAmplitudeDp = 1.0.dp,
                            maxNudgeDp = 8.dp,
                        )
                        .rgbFlowGlow(
                            cornerRadius = 26.dp,
                            borderWidth = 1.3.dp,
                            glowAlpha = 0.45f,
                            auraAlpha = 0.16f,
                            phaseOffsetDeg = 80f,
                        )
                        .flowWaveFeedback(prevInteraction, pressedScale = 0.88f)
                        .testTag("now_playing_previous"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipPrevious,
                        contentDescription = "Previous",
                        tint = OffbeatWhite,
                        modifier = Modifier.size(38.dp),
                    )
                }

                val playInteraction = remember { MutableInteractionSource() }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.weightlessFloating(
                        itemKey = "np_play_pause",
                        phaseIndex = 4,
                        bobAmplitudeDp = 2.4.dp,
                        driftAmplitudeDp = 1.2.dp,
                        maxNudgeDp = 10.dp,
                    ),
                ) {
                    FlowPulseRings(
                        triggerValue = playbackState.isPlaying,
                        ringSize = 104.dp,
                        ringColor = OffbeatGreen,
                    )
                    Surface(
                        onClick = onTogglePlayPause,
                        interactionSource = playInteraction,
                        shape = CircleShape,
                        color = OffbeatWhite,
                        contentColor = OffbeatBlack,
                        modifier = Modifier
                            .size(68.dp)
                            .rgbFlowGlow(
                                cornerRadius = 34.dp,
                                borderWidth = 2.0.dp,
                                glowAlpha = if (playbackState.isPlaying) 0.92f else 0.58f,
                                auraAlpha = if (playbackState.isPlaying) 0.34f else 0.16f,
                                phaseOffsetDeg = 140f,
                                isHighlighted = playbackState.isPlaying,
                            )
                            .flowWaveFeedback(playInteraction, pressedScale = 0.90f, waveColor = OffbeatGreen)
                            .testTag("now_playing_play_pause"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            AnimatedContent(
                                targetState = playbackState.isPlaying,
                                transitionSpec = {
                                    (scaleIn(OffbeatSpring.BouncyFloat) + fadeIn(tween(480))) togetherWith
                                        (scaleOut(OffbeatSpring.SnappyFloat) + fadeOut(tween(380)))
                                },
                                label = "nowPlayingPlayPauseMorph",
                            ) { playing ->
                                Icon(
                                    imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (playing) "Pause" else "Play",
                                    modifier = Modifier.size(38.dp),
                                )
                            }
                        }
                    }
                }

                val nextInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = onSkipNext,
                    interactionSource = nextInteraction,
                    modifier = Modifier
                        .size(52.dp)
                        .weightlessFloating(
                            itemKey = "np_next",
                            phaseIndex = 5,
                            bobAmplitudeDp = 2.0.dp,
                            driftAmplitudeDp = 1.0.dp,
                            maxNudgeDp = 8.dp,
                        )
                        .rgbFlowGlow(
                            cornerRadius = 26.dp,
                            borderWidth = 1.3.dp,
                            glowAlpha = 0.45f,
                            auraAlpha = 0.16f,
                            phaseOffsetDeg = 200f,
                        )
                        .flowWaveFeedback(nextInteraction, pressedScale = 0.88f)
                        .testTag("now_playing_next"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = "Next",
                        tint = OffbeatWhite,
                        modifier = Modifier.size(38.dp),
                    )
                }

                val repeatActive = playbackState.repeatMode != RepeatMode.OFF
                ControlWithActiveDot(
                    active = repeatActive,
                    onClick = {
                        scope.launch {
                            repeatRotation.snapTo(0f)
                            repeatRotation.animateTo(360f, OffbeatSpring.BouncyFloat)
                        }
                        onCycleRepeat()
                    },
                    testTag = "now_playing_repeat",
                ) {
                    Icon(
                        imageVector = if (playbackState.repeatMode == RepeatMode.ONE) {
                            Icons.Filled.RepeatOne
                        } else {
                            Icons.Filled.Repeat
                        },
                        contentDescription = "Repeat mode",
                        tint = if (repeatActive) OffbeatGreen else OffbeatWhite,
                        modifier = Modifier
                            .size(26.dp)
                            .graphicsLayer { rotationZ = repeatRotation.value },
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Bottom bar: Live Lyrics toggle, EQ/Timer, and Queue
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .rgbFlowGlow(
                            cornerRadius = 20.dp,
                            borderWidth = 1.4.dp,
                            glowAlpha = if (showLiveLyricsInline) 0.85f else 0.50f,
                            auraAlpha = if (showLiveLyricsInline) 0.28f else 0.14f,
                            phaseOffsetDeg = 45f,
                            isHighlighted = showLiveLyricsInline,
                        )
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (showLiveLyricsInline) OffbeatGreen.copy(alpha = 0.18f) else Color.Transparent
                        )
                        .flowClickable(pressedScale = 0.94f) {
                            showLiveLyricsInline = !showLiveLyricsInline
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("now_playing_lyrics_button"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lyrics,
                        contentDescription = "Live Lyrics",
                        tint = if (showLiveLyricsInline) OffbeatGreen else OffbeatWhite,
                        modifier = Modifier
                            .size(20.dp)
                            .weightlessFloating(
                                itemKey = "np_lyrics_icon",
                                phaseIndex = 6,
                                bobAmplitudeDp = 1.5.dp,
                                driftAmplitudeDp = 0.8.dp,
                                maxNudgeDp = 7.dp,
                            ),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (showLiveLyricsInline) "Hide Lyrics" else "Lyrics",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (showLiveLyricsInline) OffbeatGreen else OffbeatWhite,
                    )
                }

                val hasTimerOrFx = audioEffectsState.effectsEnabled || audioEffectsState.sleepTimerLabel != "Off"
                Row(
                    modifier = Modifier
                        .rgbFlowGlow(
                            cornerRadius = 20.dp,
                            borderWidth = 1.4.dp,
                            glowAlpha = if (hasTimerOrFx) 0.82f else 0.45f,
                            auraAlpha = if (hasTimerOrFx) 0.24f else 0.12f,
                            phaseOffsetDeg = 135f,
                            isHighlighted = hasTimerOrFx,
                        )
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (hasTimerOrFx) OffbeatGreen.copy(alpha = 0.15f) else Color.Transparent)
                        .flowClickable(pressedScale = 0.94f, onClick = onOpenAudioEffects)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("now_playing_effects_button"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Equalizer,
                        contentDescription = "Sound Effects and Sleep Timer",
                        tint = if (hasTimerOrFx) OffbeatGreen else OffbeatWhite,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (audioEffectsState.sleepTimerLabel != "Off") audioEffectsState.sleepTimerLabel else "EQ",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (hasTimerOrFx) OffbeatGreen else OffbeatWhite,
                    )
                }

                Row(
                    modifier = Modifier
                        .rgbFlowGlow(
                            cornerRadius = 20.dp,
                            borderWidth = 1.4.dp,
                            glowAlpha = 0.50f,
                            auraAlpha = 0.14f,
                            phaseOffsetDeg = 215f,
                        )
                        .clip(RoundedCornerShape(20.dp))
                        .flowClickable(pressedScale = 0.94f) { showQueueSheet = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("now_playing_queue_button"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                        contentDescription = "Queue",
                        tint = OffbeatWhite,
                        modifier = Modifier
                            .size(22.dp)
                            .weightlessFloating(
                                itemKey = "np_queue_icon",
                                phaseIndex = 7,
                                bobAmplitudeDp = 1.5.dp,
                                driftAmplitudeDp = 0.8.dp,
                                maxNudgeDp = 7.dp,
                            ),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Queue",
                        style = MaterialTheme.typography.labelLarge,
                        color = OffbeatWhite,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            AboutArtistCard(
                profile = artistProfile,
                isLoading = isLoadingArtistProfile,
                onToggleFollow = onToggleFollowArtist,
                onOpenArtistDetail = { onOpenArtistDetail(track.artist) },
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showQueueSheet) {
        QueueBottomSheet(
            playbackState = playbackState,
            onDismiss = { showQueueSheet = false },
            onJumpToIndex = onJumpToQueueIndex,
            onMoveItem = onMoveQueueItem,
            onRemoveItem = onRemoveQueueItem,
        )
    }

    if (showLyricsSheet && track != null) {
        LyricsBottomSheet(
            track = track,
            lyricsState = lyricsState,
            currentPositionMs = playbackState.positionMs,
            dominantColor = dominantColor,
            onSeekTo = onSeekTo,
            onRetryFetch = { onRefreshLyrics(track) },
            onDismiss = { showLyricsSheet = false },
        )
    }
}

@Composable
private fun StageModeSwitchPill(
    showLyrics: Boolean,
    onSelectLyrics: (Boolean) -> Unit,
) {
    Surface(
        color = Color.Black.copy(alpha = 0.36f),
        shape = CircleShape,
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StagePillTab(
                label = "Artwork",
                icon = Icons.Filled.MusicNote,
                selected = !showLyrics,
                onClick = { onSelectLyrics(false) },
                testTag = "stage_tab_artwork",
            )
            StagePillTab(
                label = "Live Lyrics",
                icon = Icons.Filled.Lyrics,
                selected = showLyrics,
                onClick = { onSelectLyrics(true) },
                testTag = "stage_tab_lyrics",
            )
        }
    }
}

@Composable
private fun StagePillTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) OffbeatGreen else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) OffbeatBlack else OffbeatWhite.copy(alpha = 0.78f),
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) OffbeatBlack else OffbeatWhite.copy(alpha = 0.78f),
        )
    }
}

@Composable
private fun LiveLyricsStageCard(
    track: TrackEntity,
    lyricsState: LyricsUiState,
    currentPositionMs: Long,
    dominantColor: Color,
    onSeekTo: (Long) -> Unit,
    onRetryFetch: () -> Unit,
    onExpandFullSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardBg = blendDark(dominantColor, Color(0xFF141414), 0.38f)

    Surface(
        modifier = modifier.rgbFlowGlow(
            cornerRadius = 18.dp,
            borderWidth = 1.6.dp,
            glowAlpha = 0.75f,
            auraAlpha = 0.24f,
            isHighlighted = true,
        ),
        color = cardBg,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val badgeText = when (lyricsState) {
                    LyricsUiState.Idle, LyricsUiState.Loading -> "FETCHING LYRICS..."
                    is LyricsUiState.Loaded -> when (val res = lyricsState.result) {
                        is LyricsResult.Loaded -> buildString {
                            append(if (res.isSynced) "LIVE SYNCED LYRICS" else "PLAIN LYRICS")
                            if (res.isCachedOffline) append(" • CACHED")
                        }
                        is LyricsResult.Unavailable -> {
                            if (res.isInstrumental) "INSTRUMENTAL" else "LYRICS UNAVAILABLE"
                        }
                    }
                }
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = OffbeatGreen,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onRetryFetch,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Refresh lyrics",
                        tint = OffbeatWhite.copy(alpha = 0.8f),
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(
                    onClick = onExpandFullSheet,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.OpenInFull,
                        contentDescription = "Expand lyrics sheet",
                        tint = OffbeatWhite.copy(alpha = 0.8f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            LyricsBodyContent(
                track = track,
                lyricsState = lyricsState,
                currentPositionMs = currentPositionMs,
                onSeekTo = onSeekTo,
                onRetryFetch = onRetryFetch,
                compact = true,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun LyricsBodyContent(
    track: TrackEntity,
    lyricsState: LyricsUiState,
    currentPositionMs: Long,
    onSeekTo: (Long) -> Unit,
    onRetryFetch: () -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val posState = rememberUpdatedState(currentPositionMs)

    when (lyricsState) {
        LyricsUiState.Idle, LyricsUiState.Loading -> {
            Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = OffbeatGreen)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Searching local tags & LRCLIB...",
                        style = MaterialTheme.typography.bodySmall,
                        color = OffbeatWhite.copy(alpha = 0.78f),
                    )
                }
            }
        }
        is LyricsUiState.Loaded -> {
            when (val result = lyricsState.result) {
                is LyricsResult.Unavailable -> {
                    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        ) {
                            Text(
                                text = when {
                                    result.isInstrumental -> "Instrumental / No lyrics"
                                    result.networkFailed -> "Could not reach LRCLIB online"
                                    else -> "Instrumental / No lyrics found"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = OffbeatWhite,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Checked local .lrc files, embedded ID3 tags, offline cache, and LRCLIB for \"${track.title}\".",
                                style = MaterialTheme.typography.bodySmall,
                                color = OffbeatWhite.copy(alpha = 0.75f),
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(14.dp))
                            OutlinedButton(
                                onClick = onRetryFetch,
                                shape = CircleShape,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = null,
                                    tint = OffbeatGreen,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Search Again", color = OffbeatWhite)
                            }
                        }
                    }
                }
                is LyricsResult.Loaded -> {
                    val activeIndex by remember(result) {
                        derivedStateOf {
                            if (result.isSynced) {
                                result.lines.indexOfLast { (it.timeMs ?: Long.MAX_VALUE) <= posState.value }
                            } else -1
                        }
                    }

                    LaunchedEffect(activeIndex, result) {
                        if (activeIndex >= 0 && !listState.isScrollInProgress) {
                            runCatching {
                                val viewportH = listState.layoutInfo.viewportSize.height
                                val centerOffset = if (viewportH > 0) -(viewportH / 3) else 0
                                listState.animateScrollToItem(
                                    index = activeIndex,
                                    scrollOffset = centerOffset,
                                )
                            }
                        }
                    }

                    Column(modifier = modifier.fillMaxSize()) {
                        if (!result.isSynced) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.28f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                            ) {
                                Text(
                                    text = "Synced lyrics unavailable — showing plain lyrics",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OffbeatWhite.copy(alpha = 0.8f),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }

                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 16.dp),
                        ) {
                            itemsIndexed(
                                items = result.lines,
                                key = { idx, line -> "${idx}_${line.timeMs ?: -1L}" },
                                contentType = { _, _ -> "lyric_line" },
                            ) { index, line ->
                                val isActive = result.isSynced && index == activeIndex
                                val isPast = result.isSynced && index < activeIndex
                                val textColor = when {
                                    !result.isSynced -> OffbeatWhite
                                    isActive -> OffbeatWhite
                                    isPast -> OffbeatWhite.copy(alpha = 0.42f)
                                    else -> OffbeatWhite.copy(alpha = 0.68f)
                                }
                                val lineStyle = if (compact) {
                                    MaterialTheme.typography.titleLarge.copy(
                                        fontSize = if (isActive) 21.sp else 18.sp,
                                        lineHeight = if (isActive) 28.sp else 24.sp,
                                        fontWeight = if (isActive || !result.isSynced) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    )
                                } else {
                                    MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = if (isActive || !result.isSynced) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (isActive) OffbeatGreen.copy(alpha = 0.16f) else Color.Transparent
                                        )
                                        .clickable(enabled = line.timeMs != null) {
                                            line.timeMs?.let { onSeekTo(it) }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (isActive) {
                                        Box(
                                            modifier = Modifier
                                                .width(3.dp)
                                                .height(20.dp)
                                                .clip(CircleShape)
                                                .background(OffbeatGreen),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    Text(
                                        text = line.text,
                                        style = lineStyle,
                                        color = textColor,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlossyVinylDisc(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        // Outer black vinyl disc
        drawCircle(
            color = Color(0xFF0C0C0C),
            radius = radius,
            center = center,
        )

        // Specular diagonal gloss highlight
        drawCircle(
            brush = Brush.sweepGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.14f),
                    Color.Transparent,
                    Color.White.copy(alpha = 0.08f),
                    Color.Transparent,
                    Color.White.copy(alpha = 0.14f),
                ),
                center = center,
            ),
            radius = radius * 0.96f,
            center = center,
        )

        // Concentric vinyl grooves
        for (i in 1..6) {
            val grooveR = radius * (0.42f + i * 0.085f)
            drawCircle(
                color = Color.White.copy(alpha = 0.07f),
                radius = grooveR,
                center = center,
                style = Stroke(width = 1.2.dp.toPx()),
            )
        }

        // Emerald green center label
        drawCircle(
            color = OffbeatGreen,
            radius = radius * 0.28f,
            center = center,
        )

        // Center spindle hole
        drawCircle(
            color = Color(0xFF121212),
            radius = radius * 0.065f,
            center = center,
        )
    }
}

@Composable
private fun ControlWithActiveDot(
    active: Boolean,
    onClick: () -> Unit,
    testTag: String,
    icon: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val dotScale by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = OffbeatSpring.BouncyFloat,
        label = "controlDotScale",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .weightlessFloating(
                itemKey = testTag,
                phaseIndex = if (active) 2 else 5,
                bobAmplitudeDp = 2.0.dp,
                driftAmplitudeDp = 1.0.dp,
                maxNudgeDp = 8.dp,
            )
            .testTag(testTag),
    ) {
        IconButton(
            onClick = onClick,
            interactionSource = interactionSource,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .rgbFlowGlow(
                    cornerRadius = 24.dp,
                    borderWidth = 1.3.dp,
                    glowAlpha = if (active) 0.85f else 0.34f,
                    auraAlpha = if (active) 0.26f else 0.10f,
                    phaseOffsetDeg = if (testTag.contains("shuffle")) 30f else 270f,
                    isHighlighted = active,
                )
                .flowWaveFeedback(interactionSource, pressedScale = 0.88f),
        ) {
            icon()
        }
        Box(
            modifier = Modifier
                .size(5.dp)
                .graphicsLayer {
                    scaleX = dotScale
                    scaleY = dotScale
                }
                .clip(CircleShape)
                .background(OffbeatGreen),
        )
    }
}

@Composable
private fun CircularVisualizerRing(
    bands: List<Float>,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val barCount = 24
    val safeBands = if (bands.isEmpty()) List(barCount) { 0.08f } else bands
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val innerR = size.minDimension * 0.435f
        val maxLen = size.minDimension * 0.085f
        val strokeW = 3.2.dp.toPx()

        for (i in 0 until barCount) {
            val mag = safeBands[i % safeBands.size].coerceIn(0.05f, 1f)
            val angleRad = ((i.toFloat() / barCount) * 2.0 * PI) - (PI / 2.0)
            val cosA = cos(angleRad).toFloat()
            val sinA = sin(angleRad).toFloat()
            val len = maxLen * (0.18f + mag * 0.82f)
            val start = Offset(cx + cosA * innerR, cy + sinA * innerR)
            val end = Offset(cx + cosA * (innerR + len), cy + sinA * (innerR + len))
            val color = lerp(OffbeatGreen, accentColor, (i % 6) / 5f).copy(alpha = 0.45f + mag * 0.50f)
            drawLine(
                color = color,
                start = start,
                end = end,
                strokeWidth = strokeW,
                cap = StrokeCap.Round,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QueueBottomSheet(
    playbackState: PlaybackUiState,
    onDismiss: () -> Unit,
    onJumpToIndex: (Int) -> Unit,
    onMoveItem: (Int, Int) -> Unit,
    onRemoveItem: (Int) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val stepHeightPx = with(density) { 56.dp.toPx() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = OffbeatSurface,
        contentColor = OffbeatWhite,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(480.dp)
                .padding(bottom = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Up Next Queue",
                    style = MaterialTheme.typography.titleLarge,
                    color = OffbeatWhite,
                )
                Text(
                    text = "Drag handle • Swipe to remove",
                    style = MaterialTheme.typography.labelSmall,
                    color = OffbeatGray,
                )
            }
            HorizontalDivider(color = OffbeatDivider)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 8.dp),
            ) {
                itemsIndexed(
                    items = playbackState.queue,
                    key = { idx, t -> "${t.id}_$idx" },
                    contentType = { _, _ -> "queue_item" },
                ) { index, item ->
                    val isCurrent = index == playbackState.currentIndex
                    val swipeX = remember(item.id, index) { Animatable(0f) }
                    var currentDragIdx by remember(index) { mutableIntStateOf(index) }
                    var accDragY by remember { mutableFloatStateOf(0f) }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                translationX = swipeX.value
                                alpha = (1f - (abs(swipeX.value) / 360f)).coerceIn(0.3f, 1f)
                            }
                            .then(
                                if (!isCurrent) {
                                    Modifier.pointerInput(item.id, index) {
                                        detectHorizontalDragGestures(
                                            onHorizontalDrag = { _, dragAmount ->
                                                scope.launch {
                                                    swipeX.snapTo((swipeX.value + dragAmount).coerceIn(-320f, 320f))
                                                }
                                            },
                                            onDragEnd = {
                                                scope.launch {
                                                    if (abs(swipeX.value) > 140f) {
                                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        onRemoveItem(index)
                                                    } else {
                                                        swipeX.animateTo(0f, OffbeatSpring.BouncyFloat)
                                                    }
                                                }
                                            },
                                            onDragCancel = {
                                                scope.launch { swipeX.animateTo(0f, OffbeatSpring.BouncyFloat) }
                                            },
                                        )
                                    }
                                } else {
                                    Modifier
                                }
                            )
                            .background(if (isCurrent) OffbeatElevated else Color.Transparent)
                            .flowClickable(pressedScale = 0.94f) { onJumpToIndex(index) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (!isCurrent) {
                            Icon(
                                imageVector = Icons.Filled.DragHandle,
                                contentDescription = "Drag to reorder",
                                tint = OffbeatGray,
                                modifier = Modifier
                                    .size(22.dp)
                                    .pointerInput(item.id, index, playbackState.queue.size) {
                                        detectVerticalDragGestures(
                                            onDragStart = {
                                                currentDragIdx = index
                                                accDragY = 0f
                                            },
                                            onVerticalDrag = { change, dragAmount ->
                                                change.consume()
                                                accDragY += dragAmount
                                                if (accDragY > stepHeightPx && currentDragIdx < playbackState.queue.lastIndex) {
                                                    val nextIdx = currentDragIdx + 1
                                                    if (nextIdx != playbackState.currentIndex) {
                                                        onMoveItem(currentDragIdx, nextIdx)
                                                        currentDragIdx = nextIdx
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    }
                                                    accDragY = 0f
                                                } else if (accDragY < -stepHeightPx && currentDragIdx > 0) {
                                                    val prevIdx = currentDragIdx - 1
                                                    if (prevIdx != playbackState.currentIndex) {
                                                        onMoveItem(currentDragIdx, prevIdx)
                                                        currentDragIdx = prevIdx
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    }
                                                    accDragY = 0f
                                                }
                                            },
                                        )
                                    },
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        AlbumArtImage(
                            artworkPath = item.artworkPath,
                            contentDescription = null,
                            modifier = Modifier.size(44.dp),
                            cornerRadius = 4.dp,
                            decodeSizeDp = 48.dp,
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isCurrent) OffbeatGreen else OffbeatWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = item.artist,
                                style = MaterialTheme.typography.bodySmall,
                                color = OffbeatGray,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (!isCurrent) {
                            IconButton(
                                onClick = { if (index > 0) onMoveItem(index, index - 1) },
                                enabled = index > 0,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ArrowUpward,
                                    contentDescription = "Move up",
                                    tint = OffbeatGray,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(
                                onClick = { if (index < playbackState.queue.lastIndex) onMoveItem(index, index + 1) },
                                enabled = index < playbackState.queue.lastIndex,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ArrowDownward,
                                    contentDescription = "Move down",
                                    tint = OffbeatGray,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(onClick = { onRemoveItem(index) }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Remove from queue",
                                    tint = OffbeatGray,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        } else {
                            Text(
                                text = "NOW",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = OffbeatGreen,
                                modifier = Modifier.padding(end = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LyricsBottomSheet(
    track: TrackEntity,
    lyricsState: LyricsUiState,
    currentPositionMs: Long,
    dominantColor: Color,
    onSeekTo: (Long) -> Unit,
    onRetryFetch: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetBg = blendDark(dominantColor, OffbeatBlack, 0.35f)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        contentColor = OffbeatWhite,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(540.dp)
                .padding(horizontal = 20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = OffbeatWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = OffbeatWhite.copy(alpha = 0.75f),
                    )
                }
                IconButton(onClick = onRetryFetch) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Refresh lyrics",
                        tint = OffbeatWhite,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            LyricsBodyContent(
                track = track,
                lyricsState = lyricsState,
                currentPositionMs = currentPositionMs,
                onSeekTo = onSeekTo,
                onRetryFetch = onRetryFetch,
                compact = false,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
