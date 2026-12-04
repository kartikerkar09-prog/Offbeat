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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AlbumSummary
import com.example.data.model.DailyMix
import com.example.data.model.QuickAccessItem
import com.example.data.preferences.UserProfile
import com.example.ui.components.AlbumArtImage
import com.example.ui.components.LikedSongsArtwork
import com.example.ui.components.PlaylistArtwork
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.flowCascadeEntrance
import com.example.ui.components.flowClickable
import com.example.ui.components.flowWaveFeedback
import com.example.ui.components.rgbFlowGlow
import com.example.ui.components.weightlessFloating
import com.example.ui.theme.OffbeatBlack
import com.example.ui.theme.OffbeatElevated
import com.example.ui.theme.OffbeatGray
import com.example.ui.theme.OffbeatGreen
import com.example.ui.theme.OffbeatSurface
import com.example.ui.theme.OffbeatWhite
import java.util.Calendar

@Composable
fun HomeScreen(
    introReady: Boolean,
    activeProfile: UserProfile?,
    quickAccessItems: List<QuickAccessItem>,
    recentlyPlayedAlbums: List<AlbumSummary>,
    dailyMixes: List<DailyMix>,
    smartMixes: List<DailyMix> = emptyList(),
    totalTracksCount: Int,
    isScanning: Boolean,
    hasMediaPermission: Boolean,
    isDemoModeActive: Boolean,
    bottomPadding: PaddingValues,
    onOpenProfile: () -> Unit,
    onOpenSonicPassAuth: () -> Unit,
    onOpenSettings: () -> Unit,
    onQuickAccessClick: (QuickAccessItem) -> Unit,
    onAlbumClick: (AlbumSummary) -> Unit,
    onDailyMixClick: (DailyMix) -> Unit,
    onPickMusicFolder: () -> Unit,
    onRescanClick: () -> Unit,
    onRequestAudioPermission: () -> Unit,
    onTryDemoModeClick: () -> Unit,
) {
    var sonicPassBannerDismissed by rememberSaveable { mutableStateOf(false) }
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF1F3B2B), OffbeatBlack, OffbeatBlack),
                    endY = 720f,
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
            contentPadding = PaddingValues(
                top = 12.dp,
                bottom = bottomPadding.calculateBottomPadding() + 24.dp,
            ),
        ) {
            item(key = "home_header", contentType = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .flowCascadeEntrance(ready = introReady, waveStep = 0, stepDelayMs = 80L)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        val avatarInteraction = remember { MutableInteractionSource() }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .weightlessFloating(
                                    itemKey = "home_profile_avatar",
                                    phaseIndex = 2,
                                    bobAmplitudeDp = 1.6.dp,
                                    driftAmplitudeDp = 0.8.dp,
                                    maxNudgeDp = 8.dp,
                                )
                                .flowWaveFeedback(avatarInteraction, pressedScale = 0.90f)
                                .testTag("home_profile_avatar_button"),
                        ) {
                            ProfileAvatar(
                                avatarPath = activeProfile?.avatarPath,
                                displayName = activeProfile?.displayName ?: "OffBeat",
                                isGuest = activeProfile?.isGuest == true,
                                size = 40.dp,
                                borderWidth = 1.6.dp,
                                contentDescription = "Open profile",
                                modifier = Modifier.flowClickable(pressedScale = 0.92f, onClick = onOpenProfile),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = OffbeatWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    val settingsInteraction = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = onOpenSettings,
                        interactionSource = settingsInteraction,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .weightlessFloating(
                                itemKey = "home_settings_gear",
                                phaseIndex = 0,
                                bobAmplitudeDp = 1.8.dp,
                                driftAmplitudeDp = 1.0.dp,
                                maxNudgeDp = 8.dp,
                            )
                            .rgbFlowGlow(cornerRadius = 24.dp, borderWidth = 1.3.dp, glowAlpha = 0.55f, auraAlpha = 0.18f)
                            .flowWaveFeedback(settingsInteraction, pressedScale = 0.88f)
                            .testTag("home_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Settings",
                            tint = OffbeatWhite,
                        )
                    }
                }
            }

            if (isScanning) {
                item(key = "home_scanning_bar", contentType = "progress") {
                    LinearProgressIndicator(
                        color = OffbeatGreen,
                        trackColor = OffbeatElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                }
            }

            if (introReady && (!hasMediaPermission || isDemoModeActive)) {
                item(key = "home_local_demo_banner", contentType = "status_banner") {
                    HomeStatusBanner(
                        hasMediaPermission = hasMediaPermission,
                        isDemoModeActive = isDemoModeActive,
                        onScanLocalMusic = onRequestAudioPermission,
                        onOpenSettings = onOpenSettings,
                    )
                }
            }

            if (introReady && activeProfile?.isGuest == true && !sonicPassBannerDismissed) {
                item(key = "home_sonic_pass_banner", contentType = "sonic_pass_banner") {
                    SonicPassGuestBanner(
                        onCreateOrSignIn = onOpenSonicPassAuth,
                        onDismiss = { sonicPassBannerDismissed = true },
                    )
                }
            }

            if (totalTracksCount == 0 && !isScanning) {
                item(key = "home_empty_library", contentType = "empty_card") {
                    EmptyLibraryCard(
                        introReady = introReady,
                        isDemoModeActive = isDemoModeActive,
                        onPickMusicFolder = onPickMusicFolder,
                        onRescanClick = onRescanClick,
                        onTryDemoModeClick = onTryDemoModeClick,
                    )
                }
            } else {
                // Quick-Access 2-column grid (up to 6 items)
                if (quickAccessItems.isNotEmpty()) {
                    item(key = "home_quick_access", contentType = "quick_access_grid") {
                        Spacer(modifier = Modifier.height(6.dp))
                        QuickAccessGrid(
                            introReady = introReady,
                            items = quickAccessItems,
                            onItemClick = onQuickAccessClick,
                        )
                    }
                }

                // Jump Back In / Recently Played
                if (recentlyPlayedAlbums.isNotEmpty()) {
                    item(key = "home_jump_back_in", contentType = "carousel_section") {
                        Spacer(modifier = Modifier.height(24.dp))
                        SectionHeader(
                            title = "Jump Back In",
                            modifier = Modifier.flowCascadeEntrance(
                                ready = introReady,
                                waveStep = 0,
                                baseDelayMs = 460L,
                            ),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            itemsIndexed(
                                items = recentlyPlayedAlbums,
                                key = { _, it -> "${it.name}_${it.artist}" },
                                contentType = { _, _ -> "album_card" },
                            ) { idx, album ->
                                SquareMediaCard(
                                    itemKey = "jump_${album.name}_${album.artist}",
                                    phaseIndex = idx + 6,
                                    title = album.name,
                                    subtitle = album.artist,
                                    artworkPath = album.artworkPath,
                                    onClick = { onAlbumClick(album) },
                                    modifier = Modifier.flowCascadeEntrance(
                                        ready = introReady,
                                        waveStep = idx,
                                        baseDelayMs = 500L,
                                        stepDelayMs = 95L,
                                        fromLeftOffset = 64f,
                                        fromBottomOffset = 48f,
                                    ),
                                )
                            }
                        }
                    }
                }

                // Made For You (Auto-Generated Mixes)
                if (dailyMixes.isNotEmpty()) {
                    item(key = "home_made_for_you", contentType = "carousel_section") {
                        Spacer(modifier = Modifier.height(26.dp))
                        SectionHeader(
                            title = "Made For You",
                            modifier = Modifier.flowCascadeEntrance(
                                ready = introReady,
                                waveStep = 0,
                                baseDelayMs = 760L,
                            ),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            itemsIndexed(
                                items = dailyMixes,
                                key = { _, it -> it.id },
                                contentType = { _, _ -> "daily_mix_card" },
                            ) { idx, mix ->
                                DailyMixCard(
                                    mix = mix,
                                    phaseIndex = idx + 14,
                                    onClick = { onDailyMixClick(mix) },
                                    modifier = Modifier.flowCascadeEntrance(
                                        ready = introReady,
                                        waveStep = idx,
                                        baseDelayMs = 800L,
                                        stepDelayMs = 95L,
                                        fromLeftOffset = 64f,
                                        fromBottomOffset = 48f,
                                    ),
                                )
                            }
                        }
                    }
                }

                // Smart Mixes (On Repeat, Recently Added, Forgotten Favorites, Late Night Chill)
                if (smartMixes.isNotEmpty()) {
                    item(key = "home_smart_mixes", contentType = "carousel_section") {
                        Spacer(modifier = Modifier.height(26.dp))
                        SectionHeader(
                            title = "Smart Mixes",
                            modifier = Modifier.flowCascadeEntrance(
                                ready = introReady,
                                waveStep = 0,
                                baseDelayMs = 880L,
                            ),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            itemsIndexed(
                                items = smartMixes,
                                key = { _, it -> it.id },
                                contentType = { _, _ -> "smart_mix_card" },
                            ) { idx, mix ->
                                DailyMixCard(
                                    mix = mix,
                                    phaseIndex = idx + 20,
                                    onClick = { onDailyMixClick(mix) },
                                    modifier = Modifier.flowCascadeEntrance(
                                        ready = introReady,
                                        waveStep = idx,
                                        baseDelayMs = 920L,
                                        stepDelayMs = 95L,
                                        fromLeftOffset = 64f,
                                        fromBottomOffset = 48f,
                                    ),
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
private fun HomeStatusBanner(
    hasMediaPermission: Boolean,
    isDemoModeActive: Boolean,
    onScanLocalMusic: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .rgbFlowGlow(
                cornerRadius = 12.dp,
                borderWidth = 1.2.dp,
                glowAlpha = 0.56f,
                auraAlpha = 0.16f,
                isHighlighted = isDemoModeActive,
            ),
        color = OffbeatElevated.copy(alpha = 0.90f),
        shape = RoundedCornerShape(12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (isDemoModeActive) Icons.Filled.AutoAwesome else Icons.Filled.MusicNote,
                contentDescription = null,
                tint = OffbeatGreen,
                modifier = Modifier
                    .size(20.dp)
                    .weightlessFloating(
                        itemKey = "home_banner_icon",
                        phaseIndex = 1,
                        bobAmplitudeDp = 1.5.dp,
                        driftAmplitudeDp = 0.8.dp,
                        maxNudgeDp = 6.dp,
                    ),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isDemoModeActive) "Demo Mode Active" else "Local Music Access",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = OffbeatWhite,
                )
                Text(
                    text = if (!hasMediaPermission) {
                        "Grant audio access to also load songs from your phone"
                    } else {
                        "Sample tracks loaded — manage Demo Mode in Settings"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = OffbeatGray,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            if (!hasMediaPermission) {
                Button(
                    onClick = onScanLocalMusic,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OffbeatGreen,
                        contentColor = OffbeatBlack,
                    ),
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(36.dp)
                        .testTag("home_scan_local_music_button"),
                ) {
                    Text(
                        text = "Scan Local Music",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
            } else {
                TextButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("home_manage_demo_button"),
                ) {
                    Text("Settings", color = OffbeatGreen, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SonicPassGuestBanner(
    onCreateOrSignIn: () -> Unit,
    onDismiss: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .rgbFlowGlow(
                cornerRadius = 12.dp,
                borderWidth = 1.1.dp,
                glowAlpha = 0.50f,
                auraAlpha = 0.14f,
            ),
        color = Color(0xFF162A1E),
        shape = RoundedCornerShape(12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.Verified,
                contentDescription = null,
                tint = OffbeatGreen,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Listening as Guest",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = OffbeatWhite,
                )
                Text(
                    text = "Create or sign into a Sonic Pass anytime",
                    style = MaterialTheme.typography.bodySmall,
                    color = OffbeatGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(6.dp))
            Button(
                onClick = onCreateOrSignIn,
                colors = ButtonDefaults.buttonColors(
                    containerColor = OffbeatGreen,
                    contentColor = OffbeatBlack,
                ),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier
                    .height(32.dp)
                    .testTag("home_sonic_pass_cta"),
            ) {
                Text(
                    text = "Sonic Pass",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("home_dismiss_sonic_pass_banner"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Dismiss Sonic Pass prompt",
                    tint = OffbeatGray,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun QuickAccessGrid(
    introReady: Boolean,
    items: List<QuickAccessItem>,
    onItemClick: (QuickAccessItem) -> Unit,
) {
    val rows = remember(items) { items.chunked(2) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        rows.forEachIndexed { rowIdx, pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                pair.forEachIndexed { colIdx, item ->
                    val qaIndex = rowIdx * 2 + colIdx
                    QuickAccessTile(
                        item = item,
                        phaseIndex = qaIndex,
                        onClick = { onItemClick(item) },
                        modifier = Modifier
                            .weight(1f)
                            .flowCascadeEntrance(
                                ready = introReady,
                                waveStep = qaIndex,
                                baseDelayMs = 110L,
                                stepDelayMs = 88L,
                                fromLeftOffset = if (colIdx == 0) -42f else 42f,
                                fromBottomOffset = 58f,
                            ),
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun QuickAccessTile(
    item: QuickAccessItem,
    phaseIndex: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(56.dp)
            .weightlessFloating(
                itemKey = "qa_card_${item.id}",
                phaseIndex = phaseIndex,
                bobAmplitudeDp = 1.6.dp,
                driftAmplitudeDp = 0.8.dp,
                tiltMaxDeg = 0.7f,
                maxNudgeDp = 10.dp,
                collisionGroup = "home_cards",
                gapDp = 12.dp,
            )
            .rgbFlowGlow(
                cornerRadius = 8.dp,
                borderWidth = 1.4.dp,
                glowAlpha = 0.56f,
                auraAlpha = 0.18f,
                phaseOffsetDeg = phaseIndex * 45f,
            )
            .clip(RoundedCornerShape(8.dp))
            .flowClickable(pressedScale = 0.94f, onClick = onClick)
            .testTag("quick_access_${item.id}"),
        color = OffbeatElevated.copy(alpha = 0.88f),
        shape = RoundedCornerShape(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val artMod = Modifier.size(56.dp)
            when (item) {
                is QuickAccessItem.LikedSongs -> LikedSongsArtwork(
                    modifier = artMod,
                    cornerRadius = 0.dp,
                    iconSize = 22.dp,
                )
                is QuickAccessItem.AlbumShortcut -> AlbumArtImage(
                    artworkPath = item.album.artworkPath,
                    contentDescription = item.title,
                    modifier = artMod,
                    cornerRadius = 0.dp,
                    decodeSizeDp = 64.dp,
                )
                is QuickAccessItem.PlaylistShortcut -> PlaylistArtwork(
                    customCoverPath = item.playlistWithMeta.playlist.customCoverPath,
                    coverGradientId = item.playlistWithMeta.playlist.coverGradientId,
                    coverBadge = item.playlistWithMeta.playlist.coverBadge,
                    fallbackTrackArtPath = item.playlistWithMeta.tracks.firstOrNull { !it.artworkPath.isNullOrBlank() }?.artworkPath,
                    contentDescription = item.title,
                    modifier = artMod,
                    cornerRadius = 0.dp,
                    decodeSizeDp = 64.dp,
                    badgeFontSizeSp = 20f,
                )
            }
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = OffbeatWhite,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp),
            )
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.headlineMedium,
        color = OffbeatWhite,
        modifier = modifier.padding(horizontal = 16.dp),
    )
}

@Composable
private fun SquareMediaCard(
    itemKey: String,
    phaseIndex: Int,
    title: String,
    subtitle: String,
    artworkPath: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(140.dp)
            .weightlessFloating(
                itemKey = itemKey,
                phaseIndex = phaseIndex,
                bobAmplitudeDp = 2.4.dp,
                driftAmplitudeDp = 1.2.dp,
                tiltMaxDeg = 1.0f,
                maxNudgeDp = 10.dp,
                collisionGroup = "home_cards",
                gapDp = 12.dp,
            )
            .clip(RoundedCornerShape(8.dp))
            .flowClickable(pressedScale = 0.94f, onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .size(140.dp)
                .rgbFlowGlow(
                    cornerRadius = 8.dp,
                    borderWidth = 1.5.dp,
                    glowAlpha = 0.65f,
                    auraAlpha = 0.22f,
                    phaseOffsetDeg = phaseIndex * 38f,
                ),
        ) {
            AlbumArtImage(
                artworkPath = artworkPath,
                contentDescription = title,
                modifier = Modifier.fillMaxSize(),
                cornerRadius = 8.dp,
                decodeSizeDp = 160.dp,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = OffbeatWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = OffbeatGray,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DailyMixCard(
    mix: DailyMix,
    phaseIndex: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(148.dp)
            .weightlessFloating(
                itemKey = "mix_${mix.id}",
                phaseIndex = phaseIndex,
                bobAmplitudeDp = 2.6.dp,
                driftAmplitudeDp = 1.2.dp,
                tiltMaxDeg = 1.0f,
                maxNudgeDp = 10.dp,
                collisionGroup = "home_cards",
                gapDp = 12.dp,
            )
            .clip(RoundedCornerShape(10.dp))
            .flowClickable(pressedScale = 0.94f, onClick = onClick)
            .testTag("daily_mix_${mix.id}"),
    ) {
        Box(
            modifier = Modifier
                .size(148.dp)
                .rgbFlowGlow(
                    cornerRadius = 10.dp,
                    borderWidth = 1.6.dp,
                    glowAlpha = 0.70f,
                    auraAlpha = 0.24f,
                    phaseOffsetDeg = phaseIndex * 42f,
                )
                .clip(RoundedCornerShape(10.dp)),
        ) {
            AlbumArtImage(
                artworkPath = mix.coverArtworkPath,
                contentDescription = mix.title,
                modifier = Modifier.fillMaxSize(),
                cornerRadius = 8.dp,
                decodeSizeDp = 160.dp,
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, mix.accentColor.copy(alpha = 0.85f)),
                            startY = 120f,
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(10.dp),
            ) {
                Surface(
                    color = mix.accentColor,
                    shape = RoundedCornerShape(4.dp),
                ) {
                    Text(
                        text = mix.title.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = OffbeatWhite,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(5.dp)
                    .background(mix.accentColor),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = mix.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = OffbeatWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = mix.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = OffbeatGray,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun EmptyLibraryCard(
    introReady: Boolean,
    isDemoModeActive: Boolean,
    onPickMusicFolder: () -> Unit,
    onRescanClick: () -> Unit,
    onTryDemoModeClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .flowCascadeEntrance(ready = introReady, waveStep = 1, baseDelayMs = 80L)
            .padding(16.dp)
            .rgbFlowGlow(cornerRadius = 16.dp, borderWidth = 1.6.dp, glowAlpha = 0.65f, auraAlpha = 0.22f),
        color = OffbeatSurface,
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Filled.LibraryMusic,
                contentDescription = null,
                tint = OffbeatGreen,
                modifier = Modifier
                    .size(48.dp)
                    .weightlessFloating(
                        itemKey = "empty_library_icon",
                        phaseIndex = 1,
                        bobAmplitudeDp = 2.4.dp,
                        driftAmplitudeDp = 1.2.dp,
                        maxNudgeDp = 10.dp,
                    ),
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "No audio tracks loaded yet",
                style = MaterialTheme.typography.headlineMedium,
                color = OffbeatWhite,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Scan a folder on your device for MP3, FLAC, M4A, AAC, or WAV files, or try built-in Demo Tracks right away.",
                style = MaterialTheme.typography.bodyMedium,
                color = OffbeatGray,
                textAlign = TextAlign.Center,
            )
            if (!isDemoModeActive) {
                Spacer(modifier = Modifier.height(18.dp))
                val demoInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = onTryDemoModeClick,
                    interactionSource = demoInteraction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OffbeatGreen,
                        contentColor = OffbeatBlack,
                    ),
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .flowWaveFeedback(demoInteraction, waveColor = OffbeatWhite)
                        .testTag("empty_try_demo_button"),
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Try Sample Tracks (Demo Mode)", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            val pickInteraction = remember { MutableInteractionSource() }
            OutlinedButton(
                onClick = onPickMusicFolder,
                interactionSource = pickInteraction,
                shape = CircleShape,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = OffbeatWhite),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .flowWaveFeedback(pickInteraction),
            ) {
                Icon(Icons.Filled.FolderOpen, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Pick a Music Folder", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(10.dp))
            val rescanInteraction = remember { MutableInteractionSource() }
            OutlinedButton(
                onClick = onRescanClick,
                interactionSource = rescanInteraction,
                shape = CircleShape,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = OffbeatWhite),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .flowWaveFeedback(rescanInteraction),
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Rescan Device", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
