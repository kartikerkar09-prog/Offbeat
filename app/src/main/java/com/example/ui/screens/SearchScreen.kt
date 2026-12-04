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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.db.TrackEntity
import com.example.data.model.AlbumSummary
import com.example.data.model.ArtistSummary
import com.example.data.model.GenreCategory
import com.example.data.model.PlaylistWithMeta
import com.example.ui.components.AlbumArtImage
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
import com.example.ui.theme.OffbeatMutedGray
import com.example.ui.theme.OffbeatWhite
import com.example.ui.viewmodel.SearchFilter

@Composable
fun SearchScreen(
    query: String,
    selectedFilter: SearchFilter,
    allTracks: List<TrackEntity>,
    artists: List<ArtistSummary>,
    albums: List<AlbumSummary>,
    playlists: List<PlaylistWithMeta>,
    genres: List<GenreCategory>,
    currentTrackId: String?,
    bottomPadding: PaddingValues,
    onQueryChange: (String) -> Unit,
    onFilterChange: (SearchFilter) -> Unit,
    onTrackClick: (TrackEntity, List<TrackEntity>) -> Unit,
    onTrackMoreClick: (TrackEntity) -> Unit,
    onTrackSwipeAddToQueue: (TrackEntity) -> Unit,
    onTrackSwipeToggleLike: (TrackEntity) -> Unit,
    onArtistClick: (ArtistSummary) -> Unit,
    onAlbumClick: (AlbumSummary) -> Unit,
    onPlaylistClick: (PlaylistWithMeta) -> Unit,
    onGenreClick: (GenreCategory) -> Unit,
) {
    val q = query.trim().lowercase()

    val filteredTracks = remember(q, allTracks) {
        if (q.isEmpty()) emptyList()
        else allTracks.filter {
            it.title.lowercase().contains(q) ||
                it.artist.lowercase().contains(q) ||
                it.album.lowercase().contains(q)
        }
    }
    val filteredArtists = remember(q, artists) {
        if (q.isEmpty()) emptyList()
        else artists.filter { it.name.lowercase().contains(q) }
    }
    val filteredAlbums = remember(q, albums) {
        if (q.isEmpty()) emptyList()
        else albums.filter {
            it.name.lowercase().contains(q) || it.artist.lowercase().contains(q)
        }
    }
    val filteredPlaylists = remember(q, playlists) {
        if (q.isEmpty()) emptyList()
        else playlists.filter { it.playlist.name.lowercase().contains(q) }
    }
    val genreRows = remember(genres) { genres.chunked(2) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OffbeatBlack)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        Text(
            text = "Search",
            style = MaterialTheme.typography.headlineLarge,
            color = OffbeatWhite,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp),
        )

        // Full-width white rounded search bar
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(48.dp),
            color = OffbeatWhite,
            shape = RoundedCornerShape(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = "Search",
                    tint = OffbeatBlack,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(id = R.string.search_hint),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = OffbeatMutedGray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleMedium.copy(color = OffbeatBlack),
                        cursorBrush = SolidColor(OffbeatGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_input"),
                    )
                }
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Clear search",
                            tint = OffbeatBlack,
                        )
                    }
                }
            }
        }

        // Steady filter chips (no floating jitter on chip text)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(
                items = SearchFilter.entries,
                key = { _, f -> f.name },
                contentType = { _, _ -> "search_chip" },
            ) { idx, filter ->
                val selected = filter == selectedFilter
                val chipInteraction = remember { MutableInteractionSource() }
                FilterChip(
                    selected = selected,
                    onClick = { onFilterChange(filter) },
                    interactionSource = chipInteraction,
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
                        .flowWaveFeedback(chipInteraction, waveColor = if (selected) OffbeatWhite else OffbeatGreen)
                        .testTag("search_chip_${filter.name.lowercase()}"),
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomPadding.calculateBottomPadding() + 24.dp),
        ) {
            if (q.isEmpty()) {
                item(key = "browse_all_title", contentType = "section_title") {
                    Text(
                        text = "Browse All",
                        style = MaterialTheme.typography.titleLarge,
                        color = OffbeatWhite,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
                if (genres.isEmpty()) {
                    item(key = "browse_empty_hint", contentType = "empty_hint") {
                        Text(
                            text = "Scan local music files to populate genre categories automatically.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OffbeatGray,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        )
                    }
                } else {
                    itemsIndexed(
                        items = genreRows,
                        key = { _, pair -> pair.joinToString("_") { it.genre } },
                        contentType = { _, _ -> "genre_row" },
                    ) { rowIndex, pair ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .staggeredEntrance(rowIndex)
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            pair.forEachIndexed { colIndex, category ->
                                val cardIdx = rowIndex * 2 + colIndex
                                GenreCategoryCard(
                                    category = category,
                                    phaseIndex = cardIdx,
                                    onClick = { onGenreClick(category) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else {
                val showSongs = selectedFilter == SearchFilter.ALL || selectedFilter == SearchFilter.SONGS
                val showArtists = selectedFilter == SearchFilter.ALL || selectedFilter == SearchFilter.ARTISTS
                val showAlbums = selectedFilter == SearchFilter.ALL || selectedFilter == SearchFilter.ALBUMS
                val showPlaylists = selectedFilter == SearchFilter.ALL || selectedFilter == SearchFilter.PLAYLISTS

                if (showArtists && filteredArtists.isNotEmpty()) {
                    item(key = "sec_artists", contentType = "section_title") { SearchSectionTitle("Artists") }
                    items(
                        items = filteredArtists,
                        key = { "artist_${it.name}" },
                        contentType = { "artist_row" },
                    ) { artist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .flowClickable(pressedScale = 0.94f) { onArtistClick(artist) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AlbumArtImage(
                                artworkPath = artist.artworkPath,
                                contentDescription = artist.name,
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape),
                                cornerRadius = 25.dp,
                                decodeSizeDp = 56.dp,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = artist.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = OffbeatWhite,
                                )
                                Text(
                                    text = "Artist • ${artist.tracks.size} songs",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OffbeatGray,
                                )
                            }
                        }
                    }
                }

                if (showAlbums && filteredAlbums.isNotEmpty()) {
                    item(key = "sec_albums", contentType = "section_title") { SearchSectionTitle("Albums") }
                    items(
                        items = filteredAlbums,
                        key = { "album_${it.name}_${it.artist}" },
                        contentType = { "album_row" },
                    ) { album ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .flowClickable(pressedScale = 0.94f) { onAlbumClick(album) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AlbumArtImage(
                                artworkPath = album.artworkPath,
                                contentDescription = album.name,
                                modifier = Modifier.size(50.dp),
                                cornerRadius = 6.dp,
                                decodeSizeDp = 56.dp,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = album.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = OffbeatWhite,
                                )
                                Text(
                                    text = "Album • ${album.artist}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OffbeatGray,
                                )
                            }
                        }
                    }
                }

                if (showPlaylists && filteredPlaylists.isNotEmpty()) {
                    item(key = "sec_playlists", contentType = "section_title") { SearchSectionTitle("Playlists") }
                    items(
                        items = filteredPlaylists,
                        key = { "pl_${it.playlist.id}" },
                        contentType = { "playlist_row" },
                    ) { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .flowClickable(pressedScale = 0.94f) { onPlaylistClick(pl) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AlbumArtImage(
                                artworkPath = pl.coverArtworkPath,
                                contentDescription = pl.playlist.name,
                                modifier = Modifier.size(50.dp),
                                cornerRadius = 6.dp,
                                decodeSizeDp = 56.dp,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = pl.playlist.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = OffbeatWhite,
                                )
                                Text(
                                    text = "Playlist • ${pl.tracks.size} songs",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OffbeatGray,
                                )
                            }
                        }
                    }
                }

                if (showSongs && filteredTracks.isNotEmpty()) {
                    item(key = "sec_songs", contentType = "section_title") { SearchSectionTitle("Songs") }
                    items(
                        items = filteredTracks,
                        key = { it.id },
                        contentType = { "track_row" },
                    ) { track ->
                        TrackRowItem(
                            track = track,
                            isCurrentlyPlaying = track.id == currentTrackId,
                            onClick = { onTrackClick(track, filteredTracks) },
                            onMoreClick = { onTrackMoreClick(track) },
                            onSwipeAddToQueue = { onTrackSwipeAddToQueue(track) },
                            onSwipeToggleLike = { onTrackSwipeToggleLike(track) },
                        )
                    }
                }

                val hasAnyMatch = (showSongs && filteredTracks.isNotEmpty()) ||
                    (showArtists && filteredArtists.isNotEmpty()) ||
                    (showAlbums && filteredAlbums.isNotEmpty()) ||
                    (showPlaylists && filteredPlaylists.isNotEmpty())

                if (!hasAnyMatch) {
                    item(key = "search_no_results", contentType = "empty_hint") {
                        Text(
                            text = "No results found for \"$query\" in your local library.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = OffbeatGray,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = OffbeatWhite,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
    )
}

@Composable
private fun GenreCategoryCard(
    category: GenreCategory,
    phaseIndex: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(98.dp)
            .rgbFlowGlow(
                cornerRadius = 10.dp,
                borderWidth = 1.5.dp,
                glowAlpha = 0.65f,
                auraAlpha = 0.22f,
                phaseOffsetDeg = phaseIndex * 36f,
            )
            .clip(RoundedCornerShape(10.dp))
            .flowClickable(pressedScale = 0.94f, waveColor = OffbeatWhite, onClick = onClick)
            .testTag("genre_card_${category.genre}"),
        color = category.color,
        shape = RoundedCornerShape(10.dp),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Only the decorative album badge floats inside the card so genre title stays steady
            AlbumArtImage(
                artworkPath = category.sampleArtworkPath,
                contentDescription = null,
                modifier = Modifier
                    .size(66.dp)
                    .align(Alignment.BottomEnd)
                    .offset(x = 12.dp, y = 8.dp)
                    .rotate(24f)
                    .weightlessFloating(
                        itemKey = "genre_badge_${category.genre}",
                        phaseIndex = phaseIndex,
                        bobAmplitudeDp = 2.0.dp,
                        driftAmplitudeDp = 1.0.dp,
                        tiltMaxDeg = 1.2f,
                        maxNudgeDp = 8.dp,
                    ),
                cornerRadius = 6.dp,
                decodeSizeDp = 72.dp,
            )
            Column(
                modifier = Modifier
                    .padding(12.dp)
                    .fillMaxWidth(0.75f),
            ) {
                Text(
                    text = category.genre,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = OffbeatWhite,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${category.tracks.size} tracks",
                    style = MaterialTheme.typography.labelSmall,
                    color = OffbeatWhite.copy(alpha = 0.8f),
                )
            }
        }
    }
}
