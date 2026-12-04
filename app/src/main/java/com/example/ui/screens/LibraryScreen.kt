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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.TrackEntity
import com.example.data.model.AlbumSummary
import com.example.data.model.ArtistSummary
import com.example.data.model.PlaylistWithMeta
import com.example.ui.components.AlbumArtImage
import com.example.ui.components.LikedSongsArtwork
import com.example.ui.components.TrackRowItem
import com.example.ui.components.flowClickable
import com.example.ui.components.flowWaveFeedback
import com.example.ui.components.rgbFlowGlow
import com.example.ui.components.staggeredEntrance
import com.example.ui.components.weightlessFloating
import com.example.ui.theme.OffbeatBlack
import com.example.ui.theme.OffbeatElevated
import com.example.ui.theme.OffbeatGray
import com.example.ui.theme.OffbeatGreen
import com.example.ui.theme.OffbeatWhite
import com.example.ui.viewmodel.LibraryFilter

@Composable
fun LibraryScreen(
    selectedFilter: LibraryFilter,
    likedCount: Int,
    playlists: List<PlaylistWithMeta>,
    artists: List<ArtistSummary>,
    albums: List<AlbumSummary>,
    allTracks: List<TrackEntity>,
    currentTrackId: String?,
    bottomPadding: PaddingValues,
    onFilterChange: (LibraryFilter) -> Unit,
    onCreatePlaylistClick: () -> Unit,
    onLikedSongsClick: () -> Unit,
    onPlaylistClick: (PlaylistWithMeta) -> Unit,
    onRenamePlaylist: (PlaylistWithMeta) -> Unit,
    onDeletePlaylist: (PlaylistWithMeta) -> Unit,
    onArtistClick: (ArtistSummary) -> Unit,
    onAlbumClick: (AlbumSummary) -> Unit,
    onTrackClick: (TrackEntity, List<TrackEntity>) -> Unit,
    onTrackMoreClick: (TrackEntity) -> Unit,
    onTrackSwipeAddToQueue: (TrackEntity) -> Unit,
    onTrackSwipeToggleLike: (TrackEntity) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OffbeatBlack)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Your Library",
                style = MaterialTheme.typography.headlineLarge,
                color = OffbeatWhite,
            )
            val addInteraction = remember { MutableInteractionSource() }
            IconButton(
                onClick = onCreatePlaylistClick,
                interactionSource = addInteraction,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .weightlessFloating(
                        itemKey = "library_add_playlist",
                        phaseIndex = 0,
                        bobAmplitudeDp = 1.8.dp,
                        driftAmplitudeDp = 0.9.dp,
                        maxNudgeDp = 8.dp,
                    )
                    .rgbFlowGlow(cornerRadius = 24.dp, borderWidth = 1.3.dp, glowAlpha = 0.55f, auraAlpha = 0.18f)
                    .flowWaveFeedback(addInteraction, pressedScale = 0.88f)
                    .testTag("create_playlist_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Create playlist",
                    tint = OffbeatWhite,
                    modifier = Modifier.size(28.dp),
                )
            }
        }

        // Steady filter pills for crisp reading & reliable tapping
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(
                items = LibraryFilter.entries,
                key = { _, f -> f.name },
                contentType = { _, _ -> "library_filter_chip" },
            ) { idx, filter ->
                val selected = filter == selectedFilter
                val pillInteraction = remember { MutableInteractionSource() }
                FilterChip(
                    selected = selected,
                    onClick = { onFilterChange(filter) },
                    interactionSource = pillInteraction,
                    label = {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    },
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = OffbeatElevated,
                        labelColor = OffbeatWhite,
                        selectedContainerColor = OffbeatGreen,
                        selectedLabelColor = OffbeatBlack,
                    ),
                    border = null,
                    modifier = Modifier
                        .rgbFlowGlow(
                            cornerRadius = 20.dp,
                            borderWidth = 1.4.dp,
                            glowAlpha = if (selected) 0.85f else 0.40f,
                            auraAlpha = if (selected) 0.28f else 0.12f,
                            phaseOffsetDeg = idx * 45f,
                            isHighlighted = selected,
                        )
                        .flowWaveFeedback(pillInteraction, waveColor = if (selected) OffbeatWhite else OffbeatGreen)
                        .testTag("library_pill_${filter.name.lowercase()}"),
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 8.dp,
                bottom = bottomPadding.calculateBottomPadding() + 24.dp,
            ),
        ) {
            when (selectedFilter) {
                LibraryFilter.PLAYLISTS -> {
                    item(key = "pinned_liked_songs", contentType = "liked_songs_row") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .rgbFlowGlow(
                                    cornerRadius = 10.dp,
                                    borderWidth = 1.4.dp,
                                    glowAlpha = 0.68f,
                                    auraAlpha = 0.20f,
                                    isHighlighted = true,
                                )
                                .clip(RoundedCornerShape(10.dp))
                                .flowClickable(pressedScale = 0.94f, onClick = onLikedSongsClick)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("pinned_liked_songs_row"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            LikedSongsArtwork(
                                modifier = Modifier
                                    .size(58.dp)
                                    .weightlessFloating(
                                        itemKey = "lib_liked_songs_art",
                                        phaseIndex = 0,
                                        bobAmplitudeDp = 1.8.dp,
                                        driftAmplitudeDp = 0.9.dp,
                                        maxNudgeDp = 8.dp,
                                    )
                                    .rgbFlowGlow(cornerRadius = 8.dp, borderWidth = 1.2.dp, glowAlpha = 0.7f, auraAlpha = 0.20f),
                                cornerRadius = 8.dp,
                                iconSize = 26.dp,
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Liked Songs",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = OffbeatWhite,
                                )
                                Spacer(Modifier.height(3.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.PushPin,
                                        contentDescription = null,
                                        tint = OffbeatGreen,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Playlist • $likedCount ${if (likedCount == 1) "song" else "songs"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OffbeatGray,
                                    )
                                }
                            }
                        }
                    }

                    itemsIndexed(
                        items = playlists,
                        key = { _, p -> p.playlist.id },
                        contentType = { _, _ -> "playlist_row" },
                    ) { index, pl ->
                        PlaylistRow(
                            playlist = pl,
                            phaseIndex = index + 1,
                            onClick = { onPlaylistClick(pl) },
                            onRename = { onRenamePlaylist(pl) },
                            onDelete = { onDeletePlaylist(pl) },
                            modifier = Modifier.staggeredEntrance(index),
                        )
                    }
                }

                LibraryFilter.ARTISTS -> {
                    if (artists.isEmpty()) {
                        item(key = "empty_artists", contentType = "empty_hint") {
                            EmptyLibrarySectionHint("No artists found yet.")
                        }
                    } else {
                        itemsIndexed(
                            items = artists,
                            key = { _, a -> a.name },
                            contentType = { _, _ -> "artist_row" },
                        ) { index, artist ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .staggeredEntrance(index)
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                    .rgbFlowGlow(
                                        cornerRadius = 10.dp,
                                        borderWidth = 1.2.dp,
                                        glowAlpha = 0.46f,
                                        auraAlpha = 0.14f,
                                        phaseOffsetDeg = index * 32f,
                                    )
                                    .clip(RoundedCornerShape(10.dp))
                                    .flowClickable(pressedScale = 0.94f) { onArtistClick(artist) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(58.dp)
                                        .weightlessFloating(
                                            itemKey = "lib_artist_art_${artist.name}",
                                            phaseIndex = index,
                                            bobAmplitudeDp = 1.8.dp,
                                            driftAmplitudeDp = 0.9.dp,
                                            maxNudgeDp = 8.dp,
                                        )
                                        .rgbFlowGlow(cornerRadius = 29.dp, borderWidth = 1.3.dp, glowAlpha = 0.65f, auraAlpha = 0.18f),
                                ) {
                                    AlbumArtImage(
                                        artworkPath = artist.artworkPath,
                                        contentDescription = artist.name,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape),
                                        cornerRadius = 29.dp,
                                        decodeSizeDp = 64.dp,
                                    )
                                }
                                Spacer(Modifier.width(14.dp))
                                Column {
                                    Text(
                                        text = artist.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = OffbeatWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "Artist • ${artist.tracks.size} songs • ${artist.albumCount} albums",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OffbeatGray,
                                    )
                                }
                            }
                        }
                    }
                }

                LibraryFilter.ALBUMS -> {
                    if (albums.isEmpty()) {
                        item(key = "empty_albums", contentType = "empty_hint") {
                            EmptyLibrarySectionHint("No albums found yet.")
                        }
                    } else {
                        itemsIndexed(
                            items = albums,
                            key = { _, al -> "${al.name}_${al.artist}" },
                            contentType = { _, _ -> "album_row" },
                        ) { index, album ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .staggeredEntrance(index)
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                    .rgbFlowGlow(
                                        cornerRadius = 10.dp,
                                        borderWidth = 1.2.dp,
                                        glowAlpha = 0.48f,
                                        auraAlpha = 0.14f,
                                        phaseOffsetDeg = index * 32f,
                                    )
                                    .clip(RoundedCornerShape(10.dp))
                                    .flowClickable(pressedScale = 0.94f) { onAlbumClick(album) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(58.dp)
                                        .weightlessFloating(
                                            itemKey = "lib_album_art_${album.name}_${album.artist}",
                                            phaseIndex = index,
                                            bobAmplitudeDp = 1.8.dp,
                                            driftAmplitudeDp = 0.9.dp,
                                            maxNudgeDp = 8.dp,
                                        )
                                        .rgbFlowGlow(cornerRadius = 6.dp, borderWidth = 1.3.dp, glowAlpha = 0.65f, auraAlpha = 0.18f),
                                ) {
                                    AlbumArtImage(
                                        artworkPath = album.artworkPath,
                                        contentDescription = album.name,
                                        modifier = Modifier.fillMaxSize(),
                                        cornerRadius = 6.dp,
                                        decodeSizeDp = 64.dp,
                                    )
                                }
                                Spacer(Modifier.width(14.dp))
                                Column {
                                    Text(
                                        text = album.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = OffbeatWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "Album • ${album.artist} • ${album.tracks.size} songs",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OffbeatGray,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                LibraryFilter.DOWNLOADED_SONGS -> {
                    if (allTracks.isEmpty()) {
                        item(key = "empty_songs", contentType = "empty_hint") {
                            EmptyLibrarySectionHint("No local songs indexed yet.")
                        }
                    } else {
                        itemsIndexed(
                            items = allTracks,
                            key = { _, t -> t.id },
                            contentType = { _, _ -> "track_row" },
                        ) { index, track ->
                            TrackRowItem(
                                track = track,
                                isCurrentlyPlaying = track.id == currentTrackId,
                                onClick = { onTrackClick(track, allTracks) },
                                onMoreClick = { onTrackMoreClick(track) },
                                onSwipeAddToQueue = { onTrackSwipeAddToQueue(track) },
                                onSwipeToggleLike = { onTrackSwipeToggleLike(track) },
                                modifier = Modifier.staggeredEntrance(index),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistRow(
    playlist: PlaylistWithMeta,
    phaseIndex: Int,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .rgbFlowGlow(
                cornerRadius = 10.dp,
                borderWidth = 1.3.dp,
                glowAlpha = 0.54f,
                auraAlpha = 0.16f,
                phaseOffsetDeg = phaseIndex * 36f,
            )
            .clip(RoundedCornerShape(10.dp))
            .flowClickable(pressedScale = 0.94f, onClick = onClick)
            .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .weightlessFloating(
                    itemKey = "lib_playlist_art_${playlist.playlist.id}",
                    phaseIndex = phaseIndex,
                    bobAmplitudeDp = 1.8.dp,
                    driftAmplitudeDp = 0.9.dp,
                    maxNudgeDp = 8.dp,
                )
                .rgbFlowGlow(cornerRadius = 6.dp, borderWidth = 1.2.dp, glowAlpha = 0.65f, auraAlpha = 0.18f),
        ) {
            AlbumArtImage(
                artworkPath = playlist.coverArtworkPath,
                contentDescription = playlist.playlist.name,
                modifier = Modifier.fillMaxSize(),
                cornerRadius = 6.dp,
                decodeSizeDp = 64.dp,
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = playlist.playlist.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = OffbeatWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "Playlist • ${playlist.tracks.size} ${if (playlist.tracks.size == 1) "song" else "songs"}",
                style = MaterialTheme.typography.bodySmall,
                color = OffbeatGray,
            )
        }
        Box {
            IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = "Playlist options",
                    tint = OffbeatGray,
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                containerColor = OffbeatElevated,
            ) {
                DropdownMenuItem(
                    text = { Text("Rename playlist", color = OffbeatWhite) },
                    leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null, tint = OffbeatWhite) },
                    onClick = {
                        menuExpanded = false
                        onRename()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Delete playlist", color = OffbeatWhite) },
                    leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null, tint = OffbeatWhite) },
                    onClick = {
                        menuExpanded = false
                        onDelete()
                    },
                )
            }
        }
    }
}

@Composable
private fun EmptyLibrarySectionHint(message: String) {
    Text(
        text = message,
        style = MaterialTheme.typography.bodyLarge,
        color = OffbeatGray,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 28.dp),
    )
}
