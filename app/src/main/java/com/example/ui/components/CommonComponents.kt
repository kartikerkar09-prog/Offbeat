package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.QueuePlayNext
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlin.math.roundToInt
import com.example.R
import com.example.data.db.TrackEntity
import com.example.data.model.PlaylistWithMeta
import com.example.data.remote.OnlineMusicClient
import com.example.service.PlaybackUiState
import com.example.ui.theme.LikedBlueEnd
import com.example.ui.theme.LikedPurpleStart
import com.example.ui.theme.OffbeatBlack
import com.example.ui.theme.OffbeatDeepBlack
import com.example.ui.theme.OffbeatDivider
import com.example.ui.theme.OffbeatElevated
import com.example.ui.theme.OffbeatGray
import com.example.ui.theme.OffbeatGreen
import com.example.ui.theme.OffbeatSurface
import com.example.ui.theme.OffbeatWhite
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun AlbumArtImage(
    artworkPath: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 6.dp,
    decodeSizeDp: Dp = 140.dp,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val isLowEnd = LocalLowEndMode.current
    val shape = RoundedCornerShape(cornerRadius)
    val targetPx = remember(decodeSizeDp, density.density) {
        with(density) { decodeSizeDp.roundToPx().coerceAtLeast(32) }
    }

    if (!artworkPath.isNullOrBlank()) {
        val modelData: Any = remember(artworkPath) {
            when {
                artworkPath.startsWith("https://", ignoreCase = true) -> artworkPath
                artworkPath.startsWith("http://", ignoreCase = true) ->
                    OnlineMusicClient.upgradeToHttps(artworkPath) ?: artworkPath
                artworkPath.startsWith("content://") || artworkPath.startsWith("file://") -> artworkPath
                else -> File(artworkPath)
            }
        }
        val request = remember(context, modelData, targetPx, isLowEnd) {
            ImageRequest.Builder(context)
                .data(modelData)
                .size(targetPx, targetPx)
                .crossfade(!isLowEnd)
                .allowRgb565(isLowEnd)
                .error(R.drawable.img_vinyl_placeholder)
                .placeholder(R.drawable.img_vinyl_placeholder)
                .build()
        }
        AsyncImage(
            model = request,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(shape),
        )
    } else {
        Image(
            painter = painterResource(id = R.drawable.img_vinyl_placeholder),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(shape),
        )
    }
}

@Composable
fun LikedSongsArtwork(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 6.dp,
    iconSize: Dp = 24.dp,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.linearGradient(
                    colors = listOf(LikedPurpleStart, Color(0xFF5D46F8), LikedBlueEnd),
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.Favorite,
            contentDescription = "Liked Songs",
            tint = OffbeatWhite,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
fun TrackRowItem(
    track: TrackEntity,
    isCurrentlyPlaying: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
    showArtwork: Boolean = true,
    trackIndexLabel: String? = null,
    onSwipeAddToQueue: (() -> Unit)? = null,
    onSwipeToggleLike: (() -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val swipeThresholdPx = with(density) { 82.dp.toPx() }
    val maxRevealPx = with(density) { 126.dp.toPx() }
    val swipeOffsetX = remember { Animatable(0f) }

    val swipeModifier = if (onSwipeAddToQueue != null || onSwipeToggleLike != null) {
        Modifier.pointerInput(track.id, track.isLiked) {
            detectHorizontalDragGestures(
                onHorizontalDrag = { _, dragAmount ->
                    scope.launch {
                        val current = swipeOffsetX.value
                        val resistance = if (abs(current) > swipeThresholdPx) 0.42f else 1f
                        val next = (current + dragAmount * resistance)
                            .coerceIn(
                                if (onSwipeToggleLike != null) -maxRevealPx else 0f,
                                if (onSwipeAddToQueue != null) maxRevealPx else 0f,
                            )
                        swipeOffsetX.snapTo(next)
                    }
                },
                onDragEnd = {
                    scope.launch {
                        val offset = swipeOffsetX.value
                        if (offset >= swipeThresholdPx && onSwipeAddToQueue != null) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSwipeAddToQueue()
                        } else if (offset <= -swipeThresholdPx && onSwipeToggleLike != null) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSwipeToggleLike()
                        }
                        swipeOffsetX.animateTo(0f, animationSpec = OffbeatSpring.BouncyFloat)
                    }
                },
                onDragCancel = {
                    scope.launch {
                        swipeOffsetX.animateTo(0f, animationSpec = OffbeatSpring.BouncyFloat)
                    }
                },
            )
        }
    } else Modifier

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(swipeModifier),
    ) {
        // Rubber-band swipe action backdrop
        val offset = swipeOffsetX.value
        if (abs(offset) > 2f) {
            val isQueueReveal = offset > 0f
            val revealProgress = (abs(offset) / swipeThresholdPx).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        if (isQueueReveal) {
                            OffbeatGreen.copy(alpha = 0.25f + revealProgress * 0.65f)
                        } else {
                            LikedPurpleStart.copy(alpha = 0.25f + revealProgress * 0.65f)
                        }
                    )
                    .padding(horizontal = 20.dp),
                contentAlignment = if (isQueueReveal) Alignment.CenterStart else Alignment.CenterEnd,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.graphicsLayer {
                        val s = 0.8f + revealProgress * 0.25f
                        scaleX = s
                        scaleY = s
                        alpha = revealProgress
                    },
                ) {
                    if (isQueueReveal) {
                        Icon(
                            imageVector = Icons.Filled.QueuePlayNext,
                            contentDescription = null,
                            tint = OffbeatWhite,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Add to Queue",
                            style = MaterialTheme.typography.labelLarge,
                            color = OffbeatWhite,
                        )
                    } else {
                        Text(
                            text = if (track.isLiked) "Unlike" else "Like",
                            style = MaterialTheme.typography.labelLarge,
                            color = OffbeatWhite,
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = if (track.isLiked) Icons.Filled.FavoriteBorder else Icons.Filled.Favorite,
                            contentDescription = null,
                            tint = OffbeatGreen,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        // Foreground row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    translationX = swipeOffsetX.value
                }
                .background(OffbeatBlack)
                .springClickable(pressedScale = 0.96f, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (trackIndexLabel != null) {
                Text(
                    text = trackIndexLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isCurrentlyPlaying) OffbeatGreen else OffbeatGray,
                    modifier = Modifier.width(28.dp),
                )
            }

            if (showArtwork) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .rgbFlowGlow(
                            cornerRadius = 6.dp,
                            borderWidth = 1.3.dp,
                            glowAlpha = if (isCurrentlyPlaying) 0.90f else 0.34f,
                            auraAlpha = if (isCurrentlyPlaying) 0.28f else 0.08f,
                            phaseOffsetDeg = (track.id.hashCode() and 0xFF).toFloat(),
                            isHighlighted = isCurrentlyPlaying,
                        ),
                ) {
                    AlbumArtImage(
                        artworkPath = track.artworkPath,
                        contentDescription = "${track.title} album art",
                        modifier = Modifier.fillMaxSize(),
                        cornerRadius = 6.dp,
                        decodeSizeDp = 56.dp,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
            }

            Column(
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isCurrentlyPlaying) OffbeatGreen else OffbeatWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (track.isLiked) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = null,
                            tint = OffbeatGreen,
                            modifier = Modifier
                                .size(13.dp)
                                .padding(end = 4.dp),
                        )
                    }
                    Text(
                        text = "${track.artist} • ${formatDuration(track.durationMs)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = OffbeatGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            val moreInteraction = remember { MutableInteractionSource() }
            IconButton(
                onClick = onMoreClick,
                interactionSource = moreInteraction,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .flowWaveFeedback(moreInteraction, pressedScale = 0.88f)
                    .testTag("track_more_${track.id}"),
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = "Track options",
                    tint = OffbeatGray,
                )
            }
        }
    }
}

@Composable
fun MiniPlayerBar(
    playbackState: PlaybackUiState,
    skipDirection: Int = 1,
    onTogglePlayPause: () -> Unit,
    onToggleLike: (TrackEntity) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = playbackState.currentTrack ?: return
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    var tintColor by remember(track.artworkPath) { mutableStateOf(OffbeatElevated) }
    LaunchedEffect(track.artworkPath) {
        val extracted = PaletteExtractor.extractDominantColor(track.artworkPath, OffbeatElevated)
        tintColor = blendDark(extracted, OffbeatElevated, 0.55f)
    }
    val animatedBg by animateColorAsState(targetValue = tintColor, label = "miniPlayerBg")

    val trackSwipeX = remember { Animatable(0f) }
    var dragVelocityX by remember { mutableFloatStateOf(0f) }

    val progressFlowSweep = remember { Animatable(0f) }
    var lastTrackId by remember { mutableStateOf<String?>(track.id) }
    var lastIndex by remember { mutableIntStateOf(playbackState.currentIndex) }
    var effectiveDir by remember { mutableIntStateOf(skipDirection) }

    LaunchedEffect(track.id) {
        if (lastTrackId != null && track.id != lastTrackId) {
            effectiveDir = if (playbackState.currentIndex != lastIndex) {
                if (playbackState.currentIndex > lastIndex) 1 else -1
            } else {
                skipDirection
            }
            progressFlowSweep.snapTo(0.01f)
            progressFlowSweep.animateTo(1f, tween(durationMillis = 880, easing = FastOutSlowInEasing))
            progressFlowSweep.snapTo(0f)
        }
        lastTrackId = track.id
        lastIndex = playbackState.currentIndex
    }

    val rawProgress = if (playbackState.durationMs > 0L) {
        (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val progress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 340, easing = LinearEasing),
        label = "miniPlayerProgressFlow",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .freeScreenDragSnapBack(
                dragKey = track.id,
                onDragReleaseTrigger = { offset ->
                    if (offset.y < -150f) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onOpenNowPlaying()
                        true
                    } else {
                        false
                    }
                },
            )
            .rgbFlowGlow(
                cornerRadius = 10.dp,
                borderWidth = 1.5.dp,
                glowAlpha = 0.68f,
                auraAlpha = 0.22f,
                isHighlighted = playbackState.isPlaying,
            )
            .clip(RoundedCornerShape(10.dp))
            .flowClickable(pressedScale = 0.96f, onClick = onOpenNowPlaying)
            .testTag("mini_player_bar"),
        color = animatedBg,
        shape = RoundedCornerShape(10.dp),
        tonalElevation = 6.dp,
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Swipeable & animated flow-arc art + title/artist track strip
                AnimatedContent(
                    targetState = track,
                    contentKey = { it.id },
                    transitionSpec = {
                        val dir = effectiveDir
                        (slideInHorizontally(OffbeatSpring.BouncyIntOffset) { w -> dir * (w * 0.45f).toInt() } +
                            slideInVertically(OffbeatSpring.BouncyIntOffset) { h -> -h / 4 } +
                            fadeIn(tween(680))) togetherWith
                            (slideOutHorizontally(tween(480)) { w -> -dir * (w * 0.45f).toInt() } +
                                fadeOut(tween(440)))
                    },
                    label = "miniPlayerTrackFlow",
                    modifier = Modifier
                        .weight(1f)
                        .pointerInput(track.id) {
                            detectHorizontalDragGestures(
                                onDragStart = { dragVelocityX = 0f },
                                onHorizontalDrag = { _, dragAmount ->
                                    dragVelocityX = dragAmount
                                    scope.launch {
                                        val next = (trackSwipeX.value + dragAmount).coerceIn(-220f, 220f)
                                        trackSwipeX.snapTo(next)
                                    }
                                },
                                onDragEnd = {
                                    scope.launch {
                                        val x = trackSwipeX.value
                                        if (x < -95f || dragVelocityX < -28f) {
                                            trackSwipeX.animateTo(-260f, OffbeatSpring.SnappyFloat)
                                            onSkipNext()
                                            trackSwipeX.snapTo(180f)
                                        } else if (x > 95f || dragVelocityX > 28f) {
                                            trackSwipeX.animateTo(260f, OffbeatSpring.SnappyFloat)
                                            onSkipPrevious()
                                            trackSwipeX.snapTo(-180f)
                                        }
                                        trackSwipeX.animateTo(0f, animationSpec = OffbeatSpring.BouncyFloat)
                                    }
                                },
                                onDragCancel = {
                                    scope.launch {
                                        trackSwipeX.animateTo(0f, animationSpec = OffbeatSpring.BouncyFloat)
                                    }
                                },
                            )
                        }
                        .graphicsLayer {
                            translationX = trackSwipeX.value
                            alpha = (1f - (abs(trackSwipeX.value) / 280f)).coerceIn(0.25f, 1f)
                        },
                ) { animatedTrack ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.size(42.dp),
                        ) {
                            AlbumArtImage(
                                artworkPath = animatedTrack.artworkPath,
                                contentDescription = "${animatedTrack.title} cover",
                                modifier = Modifier.fillMaxSize(),
                                cornerRadius = 4.dp,
                                decodeSizeDp = 52.dp,
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = animatedTrack.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = OffbeatWhite,
                                maxLines = 1,
                                modifier = Modifier.basicMarquee(),
                            )
                            Text(
                                text = animatedTrack.artist,
                                style = MaterialTheme.typography.bodySmall,
                                color = OffbeatGray,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                AnimatedLikeHeartButton(
                    isLiked = track.isLiked,
                    onClick = { onToggleLike(track) },
                    iconSize = 22.dp,
                    testTagName = "mini_player_like",
                )

                val playInteraction = remember { MutableInteractionSource() }
                Box(contentAlignment = Alignment.Center) {
                    FlowPulseRings(
                        triggerValue = playbackState.isPlaying,
                        ringSize = 52.dp,
                        ringColor = OffbeatGreen,
                    )
                    IconButton(
                        onClick = onTogglePlayPause,
                        interactionSource = playInteraction,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .flowWaveFeedback(playInteraction, pressedScale = 0.88f)
                            .testTag("mini_player_play_pause"),
                    ) {
                        AnimatedContent(
                            targetState = playbackState.isPlaying,
                            transitionSpec = {
                                (scaleIn(OffbeatSpring.BouncyFloat) + fadeIn(tween(480))) togetherWith
                                    (scaleOut(OffbeatSpring.SnappyFloat) + fadeOut(tween(380)))
                            },
                            label = "miniPlayPauseMorph",
                        ) { playing ->
                            Icon(
                                imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (playing) "Pause" else "Play",
                                tint = OffbeatWhite,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                }
            }

            // Thin green progress line at the very bottom edge with horizontal flow shimmer on skip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .height(2.dp)
                    .background(Color.White.copy(alpha = 0.18f))
                    .drawWithContent {
                        drawContent()
                        val sw = progressFlowSweep.value
                        if (sw > 0f && sw < 1f) {
                            val w = size.width
                            val beamW = w * 0.3f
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
                                        OffbeatGreen.copy(alpha = 0.9f * fade),
                                        Color.White.copy(alpha = 0.7f * fade),
                                        Color.Transparent,
                                    ),
                                    startX = cx - beamW * 0.5f,
                                    endX = cx + beamW * 0.5f,
                                ),
                            )
                        }
                    },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(0f, 0.5f)
                            scaleX = progress
                        }
                        .background(OffbeatGreen),
                )
            }
        }
    }
}

enum class MainNavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    SEARCH("Search", Icons.Filled.Search, Icons.Outlined.Search, "nav_search"),
    LIBRARY("Your Library", Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic, "nav_library"),
    WRAPPED("Wrapped", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_wrapped"),
}

@Composable
fun OffbeatBottomNavBar(
    selectedTab: MainNavTab,
    onSelectTab: (MainNavTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        OffbeatBlack.copy(alpha = 0.88f),
                        OffbeatDeepBlack.copy(alpha = 0.98f),
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 6.dp),
        ) {
            val density = LocalDensity.current
            val tabCount = MainNavTab.entries.size
            val tabWidth = maxWidth / tabCount
            val pillWidth = (tabWidth - 12.dp).coerceAtLeast(48.dp)
            val selectedIndex = MainNavTab.entries.indexOf(selectedTab).coerceAtLeast(0)
            val targetOffsetPx = with(density) {
                (tabWidth * selectedIndex + (tabWidth - pillWidth) / 2f).toPx()
            }
            val pillOffsetPx by animateFloatAsState(
                targetValue = targetOffsetPx,
                animationSpec = OffbeatSpring.BouncyFloat,
                label = "bottomNavPillOffset",
            )
            val pillTopPx = remember(density.density) { with(density) { 6.dp.roundToPx() } }

            // Gliding subtle #1DB954 + RGB rim active pill indicator
            Box(
                modifier = Modifier
                    .offset { IntOffset(pillOffsetPx.roundToInt(), pillTopPx) }
                    .width(pillWidth)
                    .height(30.dp)
                    .rgbFlowGlow(
                        cornerRadius = 15.dp,
                        borderWidth = 1.2.dp,
                        glowAlpha = 0.68f,
                        auraAlpha = 0.24f,
                        isHighlighted = true,
                    )
                    .clip(CircleShape)
                    .background(OffbeatGreen.copy(alpha = 0.16f)),
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MainNavTab.entries.forEach { tab ->
                    val selected = tab == selectedTab
                    val iconBounce by animateFloatAsState(
                        targetValue = if (selected) 1.14f else 1.0f,
                        animationSpec = OffbeatSpring.BouncyFloat,
                        label = "navIconBounce_${tab.name}",
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .flowClickable(pressedScale = 0.92f) { onSelectTab(tab) }
                            .padding(vertical = 6.dp)
                            .testTag(tab.testTag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                            tint = if (selected) OffbeatGreen else OffbeatGray,
                            modifier = Modifier
                                .size(24.dp)
                                .graphicsLayer {
                                    scaleX = iconBounce
                                    scaleY = iconBounce
                                },
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) OffbeatWhite else OffbeatGray,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackOptionsBottomSheet(
    track: TrackEntity,
    onDismiss: () -> Unit,
    onToggleLike: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onGoToAlbum: () -> Unit,
    onGoToArtist: () -> Unit,
    onShowSongInfo: () -> Unit,
    extraRemoveFromPlaylist: (() -> Unit)? = null,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = OffbeatSurface,
        contentColor = OffbeatWhite,
    ) {
        Column(modifier = Modifier.padding(bottom = 24.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AlbumArtImage(
                    artworkPath = track.artworkPath,
                    contentDescription = null,
                    modifier = Modifier.size(52.dp),
                    cornerRadius = 6.dp,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = OffbeatWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${track.artist} • ${track.album}",
                        style = MaterialTheme.typography.bodySmall,
                        color = OffbeatGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            HorizontalDivider(color = OffbeatDivider)
            Spacer(modifier = Modifier.height(4.dp))

            SheetActionItem(
                icon = if (track.isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                iconTint = if (track.isLiked) OffbeatGreen else OffbeatWhite,
                label = if (track.isLiked) "Liked" else "Like",
                onClick = {
                    onToggleLike()
                    onDismiss()
                },
            )
            SheetActionItem(
                icon = Icons.Filled.PlaylistAdd,
                label = "Add to playlist",
                onClick = {
                    onDismiss()
                    onAddToPlaylist()
                },
            )
            if (extraRemoveFromPlaylist != null) {
                SheetActionItem(
                    icon = Icons.AutoMirrored.Filled.QueueMusic,
                    label = "Remove from this playlist",
                    onClick = {
                        extraRemoveFromPlaylist()
                        onDismiss()
                    },
                )
            }
            SheetActionItem(
                icon = Icons.Filled.QueuePlayNext,
                label = "Play next",
                onClick = {
                    onPlayNext()
                    onDismiss()
                },
            )
            SheetActionItem(
                icon = Icons.AutoMirrored.Filled.QueueMusic,
                label = "Add to queue",
                onClick = {
                    onAddToQueue()
                    onDismiss()
                },
            )
            SheetActionItem(
                icon = Icons.Outlined.Album,
                label = "Go to album",
                onClick = {
                    onDismiss()
                    onGoToAlbum()
                },
            )
            SheetActionItem(
                icon = Icons.Filled.Person,
                label = "Go to artist",
                onClick = {
                    onDismiss()
                    onGoToArtist()
                },
            )
            SheetActionItem(
                icon = Icons.Filled.Info,
                label = "Song info",
                onClick = {
                    onDismiss()
                    onShowSongInfo()
                },
            )
        }
    }
}

@Composable
private fun SheetActionItem(
    icon: ImageVector,
    label: String,
    iconTint: Color = OffbeatWhite,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .springClickable(pressedScale = 0.97f, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = iconTint,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = OffbeatWhite,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistSheet(
    playlists: List<PlaylistWithMeta>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (PlaylistWithMeta) -> Unit,
    onCreateNewPlaylist: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = OffbeatSurface,
        contentColor = OffbeatWhite,
    ) {
        Column(modifier = Modifier.padding(bottom = 24.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Add to playlist",
                    style = MaterialTheme.typography.titleLarge,
                    color = OffbeatWhite,
                )
                TextButton(onClick = onCreateNewPlaylist) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = OffbeatGreen)
                    Spacer(Modifier.width(4.dp))
                    Text("New playlist", color = OffbeatGreen)
                }
            }
            if (playlists.isEmpty()) {
                Text(
                    text = "No playlists yet. Tap \"New playlist\" to create one.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = OffbeatGray,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                )
            } else {
                LazyColumn(modifier = Modifier.height(280.dp)) {
                    items(
                        items = playlists,
                        key = { it.playlist.id },
                        contentType = { "playlist_option" },
                    ) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .springClickable(pressedScale = 0.96f) {
                                    onSelectPlaylist(item)
                                    onDismiss()
                                }
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PlaylistArtwork(
                                customCoverPath = item.playlist.customCoverPath,
                                coverGradientId = item.playlist.coverGradientId,
                                coverBadge = item.playlist.coverBadge,
                                fallbackTrackArtPath = item.tracks.firstOrNull { !it.artworkPath.isNullOrBlank() }?.artworkPath,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                cornerRadius = 6.dp,
                                decodeSizeDp = 52.dp,
                                badgeFontSizeSp = 20f,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = item.playlist.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = OffbeatWhite,
                                )
                                Text(
                                    text = "${item.tracks.size} songs",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OffbeatGray,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CreateOrRenamePlaylistDialog(
    title: String,
    initialName: String = "",
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = OffbeatElevated,
        titleContentColor = OffbeatWhite,
        textContentColor = OffbeatWhite,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                placeholder = { Text("Give your playlist a name", color = OffbeatGray) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = OffbeatGreen,
                    unfocusedBorderColor = OffbeatGray,
                    focusedTextColor = OffbeatWhite,
                    unfocusedTextColor = OffbeatWhite,
                    cursorColor = OffbeatGreen,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("playlist_name_input"),
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onConfirm(name.trim())
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = OffbeatGreen,
                    contentColor = OffbeatBlack,
                ),
                modifier = Modifier.testTag("playlist_dialog_confirm"),
            ) {
                Text(confirmLabel, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = OffbeatGray)
            }
        },
    )
}

@Composable
fun SongInfoDialog(
    track: TrackEntity,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = OffbeatElevated,
        titleContentColor = OffbeatWhite,
        textContentColor = OffbeatGray,
        title = {
            Text(track.title, style = MaterialTheme.typography.titleLarge, color = OffbeatWhite)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                InfoRow("Artist", track.artist)
                InfoRow("Album", track.album)
                InfoRow("Genre", track.genre)
                InfoRow("Duration", formatDuration(track.durationMs))
                if (track.trackNumber > 0) InfoRow("Track #", track.trackNumber.toString())
                if (track.bitrateKbps > 0) InfoRow("Bitrate", "${track.bitrateKbps} kbps")
                if (!track.mimeType.isNullOrBlank()) InfoRow("Format", track.mimeType)
                if (track.fileSizeBytes > 0) {
                    val mb = track.fileSizeBytes / (1024.0 * 1024.0)
                    InfoRow("Size", "%.2f MB".format(mb))
                }
                if (!track.filePath.isNullOrBlank()) InfoRow("Location", track.filePath)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = OffbeatGreen, fontWeight = FontWeight.Bold)
            }
        },
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "$label: ",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = OffbeatWhite,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = OffbeatGray,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
    totalTracks: Int,
    safFolders: Set<String>,
    isScanning: Boolean,
    isDemoModeActive: Boolean,
    isLowEndMode: Boolean,
    isSystemLowEnd: Boolean,
    isStartupSoundEnabled: Boolean,
    glowModeLabel: String = "Flowing Rainbow RGB",
    sleepTimerLabel: String = "Off",
    onDismiss: () -> Unit,
    onRescanClick: () -> Unit,
    onPickFolderClick: () -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onToggleLowEndMode: (Boolean) -> Unit,
    onToggleStartupSound: (Boolean) -> Unit,
    onReplayStartupSound: () -> Unit,
    onOpenGlowSettings: () -> Unit = {},
    onOpenAudioEffects: () -> Unit = {},
    onExportBackup: () -> Unit = {},
    onImportBackup: () -> Unit = {},
    onOpenAboutClick: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = OffbeatSurface,
        contentColor = OffbeatWhite,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = "OffBeat Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = OffbeatWhite,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "$totalTracks audio tracks indexed • ${if (isDemoModeActive) "Demo Mode active" else "100% offline"}",
                style = MaterialTheme.typography.bodyMedium,
                color = OffbeatGray,
            )
            Spacer(modifier = Modifier.height(18.dp))

            SettingsActionCard(
                icon = Icons.Filled.ColorLens,
                title = "Glow & Lighting",
                subtitle = glowModeLabel,
                testTag = "settings_glow_button",
                onClick = {
                    onDismiss()
                    onOpenGlowSettings()
                },
            )

            Spacer(modifier = Modifier.height(10.dp))

            SettingsActionCard(
                icon = Icons.Filled.Tune,
                title = "Sound, EQ & Sleep Timer",
                subtitle = if (sleepTimerLabel == "Off") {
                    "5-band equalizer, bass boost, speed & sleep timer"
                } else {
                    "Sleep timer: $sleepTimerLabel"
                },
                testTag = "settings_audio_effects_button",
                onClick = {
                    onDismiss()
                    onOpenAudioEffects()
                },
            )

            Spacer(modifier = Modifier.height(10.dp))

            SettingsToggleRow(
                title = "Demo Mode / Try Sample Tracks",
                subtitle = "6 offline sample tracks, 2 playlists, synced lyrics & sample Wrapped stats",
                checked = isDemoModeActive,
                onCheckedChange = onToggleDemoMode,
                testTag = "settings_demo_mode_switch",
            )

            Spacer(modifier = Modifier.height(10.dp))

            SettingsToggleRow(
                title = "Startup Sound",
                subtitle = "Synthesized chime synced to logo assembly (respects silent mode)",
                checked = isStartupSoundEnabled,
                onCheckedChange = onToggleStartupSound,
                testTag = "settings_startup_sound_switch",
                trailingAction = {
                    TextButton(
                        onClick = onReplayStartupSound,
                        modifier = Modifier.testTag("settings_replay_startup_sound_button"),
                    ) {
                        Text("Replay", color = OffbeatGreen, fontWeight = FontWeight.Bold)
                    }
                },
            )

            Spacer(modifier = Modifier.height(10.dp))

            SettingsToggleRow(
                title = "Low-End Performance Mode",
                subtitle = if (isSystemLowEnd) {
                    "Auto-detected low-RAM / battery saver — disables heavy float & RGB aura"
                } else {
                    "Disables infinite float & multi-layer RGB blur for smoother FPS"
                },
                checked = isLowEndMode,
                onCheckedChange = onToggleLowEndMode,
                testTag = "settings_low_end_switch",
            )

            Spacer(modifier = Modifier.height(18.dp))

            val rescanInteraction = remember { MutableInteractionSource() }
            Button(
                onClick = onRescanClick,
                enabled = !isScanning,
                interactionSource = rescanInteraction,
                colors = ButtonDefaults.buttonColors(
                    containerColor = OffbeatGreen,
                    contentColor = OffbeatBlack,
                ),
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .flowWaveFeedback(rescanInteraction, waveColor = OffbeatWhite)
                    .testTag("rescan_local_files_button"),
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isScanning) "Scanning Local Files..." else "Rescan Local Files",
                    fontWeight = FontWeight.Bold,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            val pickInteraction = remember { MutableInteractionSource() }
            OutlinedButton(
                onClick = onPickFolderClick,
                interactionSource = pickInteraction,
                shape = CircleShape,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = OffbeatWhite),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .flowWaveFeedback(pickInteraction)
                    .testTag("settings_pick_folder_button"),
            ) {
                Icon(Icons.Filled.FolderOpen, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (safFolders.isEmpty()) "Add a Music Folder" else "Add Another Music Folder (${safFolders.size} linked)",
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onExportBackup,
                    shape = CircleShape,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = OffbeatWhite),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("settings_export_backup_button"),
                ) {
                    Icon(Icons.Filled.Upload, contentDescription = null, tint = OffbeatGreen, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export JSON", fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onImportBackup,
                    shape = CircleShape,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = OffbeatWhite),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("settings_import_backup_button"),
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, tint = OffbeatGreen, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import JSON", fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val aboutInteraction = remember { MutableInteractionSource() }
            OutlinedButton(
                onClick = {
                    onDismiss()
                    onOpenAboutClick()
                },
                interactionSource = aboutInteraction,
                shape = CircleShape,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = OffbeatWhite),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .flowWaveFeedback(aboutInteraction)
                    .testTag("settings_about_offbeat_button"),
            ) {
                Icon(Icons.Filled.Info, contentDescription = null, tint = OffbeatGreen)
                Spacer(Modifier.width(8.dp))
                Text("About Offbeat & Credits", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun SettingsActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        color = OffbeatElevated,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = OffbeatGreen,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = OffbeatWhite,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = OffbeatGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    trailingAction: (@Composable () -> Unit)? = null,
) {
    Surface(
        color = OffbeatElevated,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onCheckedChange(!checked) }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = OffbeatWhite,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = OffbeatGray,
                )
            }
            if (trailingAction != null) {
                Spacer(modifier = Modifier.width(4.dp))
                trailingAction()
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = OffbeatBlack,
                    checkedTrackColor = OffbeatGreen,
                    uncheckedThumbColor = OffbeatWhite,
                    uncheckedTrackColor = Color(0xFF3E3E3E),
                ),
                modifier = Modifier.testTag(testTag),
            )
        }
    }
}

fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%d:%02d".format(min, sec)
}

fun blendDark(color: Color, base: Color, ratio: Float): Color {
    val r = color.red * (1f - ratio) + base.red * ratio
    val g = color.green * (1f - ratio) + base.green * ratio
    val b = color.blue * (1f - ratio) + base.blue * ratio
    return Color(r, g, b, 1f)
}
