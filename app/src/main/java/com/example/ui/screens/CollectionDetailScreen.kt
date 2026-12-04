package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.TrackEntity
import com.example.data.model.ArtistProfileInfo
import com.example.ui.components.AboutArtistCard
import com.example.ui.components.AlbumArtImage
import com.example.ui.components.ArtistFollowPillButton
import com.example.ui.components.FlowPulseRings
import com.example.ui.components.LikedSongsArtwork
import com.example.ui.components.PaletteExtractor
import com.example.ui.components.PlaylistArtwork
import com.example.ui.components.TrackRowItem
import com.example.ui.components.flowWaveFeedback
import com.example.ui.components.freeScreenDragSnapBack
import com.example.ui.components.rgbFlowGlow
import com.example.ui.components.staggeredEntrance
import com.example.ui.components.weightlessFloating
import com.example.ui.theme.LikedPurpleStart
import com.example.ui.theme.OffbeatBlack
import com.example.ui.theme.OffbeatElevated
import com.example.ui.theme.OffbeatGray
import com.example.ui.theme.OffbeatGreen
import com.example.ui.theme.OffbeatWhite

@Composable
fun CollectionDetailScreen(
    title: String,
    subtitle: String,
    artworkPath: String?,
    customCoverPath: String? = null,
    coverGradientId: String? = null,
    coverBadge: String? = null,
    isLikedCollection: Boolean = false,
    isPlaylistEditable: Boolean = false,
    showAboutArtistCard: Boolean = false,
    artistProfile: ArtistProfileInfo? = null,
    isLoadingArtistProfile: Boolean = false,
    accentOverride: Color? = null,
    tracks: List<TrackEntity>,
    currentTrackId: String?,
    bottomPadding: PaddingValues,
    onBack: () -> Unit,
    onPlayAll: (shuffle: Boolean) -> Unit,
    onTrackClick: (TrackEntity, Int) -> Unit,
    onTrackMoreClick: (TrackEntity) -> Unit,
    onTrackSwipeAddToQueue: ((TrackEntity) -> Unit)? = null,
    onTrackSwipeToggleLike: ((TrackEntity) -> Unit)? = null,
    onToggleFollowArtist: (() -> Unit)? = null,
    onRenamePlaylist: (() -> Unit)? = null,
    onDeletePlaylist: (() -> Unit)? = null,
    onMoveTrack: ((fromIndex: Int, toIndex: Int) -> Unit)? = null,
) {
    var dominantColor by remember(artworkPath, accentOverride, isLikedCollection) {
        mutableStateOf(
            accentOverride ?: if (isLikedCollection) LikedPurpleStart else OffbeatElevated
        )
    }

    LaunchedEffect(artworkPath) {
        if (accentOverride == null && !isLikedCollection && !artworkPath.isNullOrBlank()) {
            dominantColor = PaletteExtractor.extractDominantColor(artworkPath, OffbeatElevated)
        }
    }

    val listState = rememberLazyListState()
    val headerScrollOffset by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex == 0) {
                listState.firstVisibleItemScrollOffset.toFloat()
            } else 800f
        }
    }

    var reorderMode by remember { mutableStateOf(false) }
    var playPulseCount by remember { mutableStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OffbeatBlack),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomPadding.calculateBottomPadding() + 28.dp),
        ) {
            item(key = "detail_header", contentType = "detail_header") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    dominantColor.copy(alpha = 0.88f),
                                    OffbeatBlack,
                                )
                            )
                        )
                        .windowInsetsPadding(WindowInsets.statusBars),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val backInteraction = remember { MutableInteractionSource() }
                            IconButton(
                                onClick = onBack,
                                interactionSource = backInteraction,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .weightlessFloating(
                                        itemKey = "detail_back_btn",
                                        phaseIndex = 0,
                                        bobAmplitudeDp = 1.8.dp,
                                        driftAmplitudeDp = 1.0.dp,
                                        maxNudgeDp = 8.dp,
                                    )
                                    .rgbFlowGlow(
                                        cornerRadius = 24.dp,
                                        borderWidth = 1.2.dp,
                                        glowAlpha = 0.45f,
                                        auraAlpha = 0.16f,
                                    )
                                    .flowWaveFeedback(backInteraction, pressedScale = 0.88f)
                                    .testTag("detail_back_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = OffbeatWhite,
                                )
                            }

                            if (isPlaylistEditable) {
                                Row {
                                    if (tracks.size > 1 && onMoveTrack != null) {
                                        IconButton(onClick = { reorderMode = !reorderMode }) {
                                            Icon(
                                                imageVector = Icons.Filled.ArrowUpward,
                                                contentDescription = "Toggle reorder tracks",
                                                tint = if (reorderMode) OffbeatGreen else OffbeatWhite,
                                            )
                                        }
                                    }
                                    if (onRenamePlaylist != null) {
                                        IconButton(onClick = onRenamePlaylist) {
                                            Icon(
                                                imageVector = Icons.Filled.Edit,
                                                contentDescription = "Edit cover & name",
                                                tint = OffbeatWhite,
                                            )
                                        }
                                    }
                                    if (onDeletePlaylist != null) {
                                        IconButton(onClick = onDeletePlaylist) {
                                            Icon(
                                                imageVector = Icons.Filled.Delete,
                                                contentDescription = "Delete playlist",
                                                tint = OffbeatWhite,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Parallax header artwork
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .graphicsLayer {
                                    translationY = headerScrollOffset * 0.35f
                                    val artScale = (1f - headerScrollOffset / 1200f).coerceIn(0.76f, 1f)
                                    scaleX = artScale
                                    scaleY = artScale
                                    alpha = (1f - headerScrollOffset / 650f).coerceIn(0.15f, 1f)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .weightlessFloating(
                                        itemKey = "detail_hero_$title",
                                        phaseIndex = 1,
                                        bobAmplitudeDp = 3.2.dp,
                                        driftAmplitudeDp = 1.8.dp,
                                        tiltMaxDeg = 1.2f,
                                        maxNudgeDp = 12.dp,
                                    )
                                    .rgbFlowGlow(
                                        cornerRadius = 10.dp,
                                        borderWidth = 2.0.dp,
                                        glowAlpha = 0.86f,
                                        auraAlpha = 0.30f,
                                        phaseOffsetDeg = 45f,
                                        isHighlighted = true,
                                    ),
                            ) {
                                if (isLikedCollection) {
                                    LikedSongsArtwork(
                                        modifier = Modifier.size(196.dp),
                                        cornerRadius = 8.dp,
                                        iconSize = 72.dp,
                                    )
                                } else if (!customCoverPath.isNullOrBlank() || !coverGradientId.isNullOrBlank()) {
                                    PlaylistArtwork(
                                        customCoverPath = customCoverPath,
                                        coverGradientId = coverGradientId,
                                        coverBadge = coverBadge,
                                        fallbackTrackArtPath = artworkPath,
                                        contentDescription = title,
                                        modifier = Modifier.size(196.dp),
                                        cornerRadius = 8.dp,
                                        decodeSizeDp = 240.dp,
                                        badgeFontSizeSp = 54f,
                                    )
                                } else {
                                    AlbumArtImage(
                                        artworkPath = artworkPath,
                                        contentDescription = title,
                                        modifier = Modifier.size(196.dp),
                                        cornerRadius = 8.dp,
                                        decodeSizeDp = 240.dp,
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.headlineLarge,
                                color = OffbeatWhite,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = OffbeatGray,
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (showAboutArtistCard && artistProfile != null && onToggleFollowArtist != null) {
                                ArtistFollowPillButton(
                                    isFollowed = artistProfile.isFollowed,
                                    onClick = onToggleFollowArtist,
                                    testTagName = "artist_header_follow_button",
                                )
                            } else {
                                Spacer(Modifier.width(1.dp))
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val shuffleInteraction = remember { MutableInteractionSource() }
                                IconButton(
                                    onClick = {
                                        playPulseCount++
                                        onPlayAll(true)
                                    },
                                    enabled = tracks.isNotEmpty(),
                                    interactionSource = shuffleInteraction,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .freeScreenDragSnapBack(dragKey = "detail_shuffle_$title")
                                        .rgbFlowGlow(
                                            cornerRadius = 24.dp,
                                            borderWidth = 1.4.dp,
                                            glowAlpha = 0.56f,
                                            auraAlpha = 0.18f,
                                            phaseOffsetDeg = 90f,
                                        )
                                        .flowWaveFeedback(shuffleInteraction, pressedScale = 0.88f)
                                        .testTag("detail_shuffle_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Shuffle,
                                        contentDescription = "Shuffle play",
                                        tint = OffbeatGreen,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                val playInteraction = remember { MutableInteractionSource() }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.freeScreenDragSnapBack(dragKey = "detail_play_$title"),
                                ) {
                                FlowPulseRings(
                                    triggerValue = playPulseCount,
                                    ringSize = 78.dp,
                                    ringColor = OffbeatGreen,
                                )
                                FloatingActionButton(
                                    onClick = {
                                        if (tracks.isNotEmpty()) {
                                            playPulseCount++
                                            onPlayAll(false)
                                        }
                                    },
                                    interactionSource = playInteraction,
                                    containerColor = OffbeatGreen,
                                    contentColor = OffbeatBlack,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .rgbFlowGlow(
                                            cornerRadius = 27.dp,
                                            borderWidth = 2.0.dp,
                                            glowAlpha = 0.90f,
                                            auraAlpha = 0.36f,
                                            phaseOffsetDeg = 165f,
                                            isHighlighted = true,
                                        )
                                        .flowWaveFeedback(playInteraction, pressedScale = 0.90f, waveColor = OffbeatWhite)
                                        .testTag("detail_play_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = "Play all",
                                        modifier = Modifier.size(32.dp),
                                    )
                                }
                            }
                            }
                        }
                    }
                }
            }

            if (tracks.isEmpty()) {
                item(key = "detail_empty", contentType = "empty_hint") {
                    Text(
                        text = if (isLikedCollection) {
                            "Tap the heart icon on any song to add it here."
                        } else {
                            "No tracks in this collection yet. Use the ⋮ menu on any song to add it."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = OffbeatGray,
                        modifier = Modifier.padding(24.dp),
                    )
                }
            } else {
                itemsIndexed(
                    items = tracks,
                    key = { idx, t -> "${t.id}_$idx" },
                    contentType = { _, _ -> "detail_track" },
                ) { index, track ->
                    if (reorderMode && isPlaylistEditable && onMoveTrack != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .staggeredEntrance(index)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AlbumArtImage(
                                artworkPath = track.artworkPath,
                                contentDescription = null,
                                modifier = Modifier.size(44.dp),
                                cornerRadius = 4.dp,
                                decodeSizeDp = 48.dp,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = OffbeatWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = track.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OffbeatGray,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = { if (index > 0) onMoveTrack(index, index - 1) },
                                enabled = index > 0,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ArrowUpward,
                                    contentDescription = "Move up",
                                    tint = if (index > 0) OffbeatWhite else OffbeatGray.copy(alpha = 0.3f),
                                )
                            }
                            IconButton(
                                onClick = { if (index < tracks.lastIndex) onMoveTrack(index, index + 1) },
                                enabled = index < tracks.lastIndex,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ArrowDownward,
                                    contentDescription = "Move down",
                                    tint = if (index < tracks.lastIndex) OffbeatWhite else OffbeatGray.copy(alpha = 0.3f),
                                )
                            }
                        }
                    } else {
                        TrackRowItem(
                            track = track,
                            isCurrentlyPlaying = track.id == currentTrackId,
                            onClick = { onTrackClick(track, index) },
                            onMoreClick = { onTrackMoreClick(track) },
                            trackIndexLabel = if (!isLikedCollection && !isPlaylistEditable) "${index + 1}" else null,
                            onSwipeAddToQueue = onTrackSwipeAddToQueue?.let { cb -> { cb(track) } },
                            onSwipeToggleLike = onTrackSwipeToggleLike?.let { cb -> { cb(track) } },
                            modifier = Modifier.staggeredEntrance(index),
                        )
                    }
                }
            }

            if (showAboutArtistCard) {
                item(key = "artist_about_card", contentType = "about_artist") {
                    Spacer(Modifier.height(16.dp))
                    AboutArtistCard(
                        profile = artistProfile,
                        isLoading = isLoadingArtistProfile,
                        onToggleFollow = { onToggleFollowArtist?.invoke() },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
        }
    }
}
