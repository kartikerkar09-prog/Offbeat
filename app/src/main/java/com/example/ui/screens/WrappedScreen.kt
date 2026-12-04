package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.WrappedStats
import com.example.data.model.WrappedTimeRange
import com.example.ui.components.AlbumArtImage
import com.example.ui.components.OffbeatSpring
import com.example.ui.components.flowWaveFeedback
import com.example.ui.components.rgbFlowGlow
import com.example.ui.components.weightlessFloating
import com.example.ui.theme.OffbeatBlack
import com.example.ui.theme.OffbeatDivider
import com.example.ui.theme.OffbeatElevated
import com.example.ui.theme.OffbeatGray
import com.example.ui.theme.OffbeatGreen
import com.example.ui.theme.OffbeatSurface
import com.example.ui.theme.OffbeatWhite
import com.example.ui.theme.WrappedCardPalettes
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@Composable
fun WrappedScreen(
    stats: WrappedStats,
    selectedTimeRange: WrappedTimeRange,
    bottomPadding: PaddingValues,
    profileHandle: String = "guest",
    onTimeRangeChange: (WrappedTimeRange) -> Unit,
    onPlayPreviewSong: (String) -> Unit = {},
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showStorySlideshow by remember { mutableStateOf(false) }
    var isSavingImage by remember { mutableStateOf(false) }

    val savePoster: () -> Unit = {
        if (!isSavingImage) {
            isSavingImage = true
            scope.launch {
                val res = WrappedPosterExporter.savePosterToGallery(context, stats)
                isSavingImage = false
                res.onSuccess { path ->
                    onShowMessage("Saved Wrapped poster to $path")
                }.onFailure { err ->
                    onShowMessage("Could not save image: ${err.message}")
                }
            }
        }
    }

    val saveReceipt: () -> Unit = {
        if (!isSavingImage) {
            isSavingImage = true
            scope.launch {
                val res = WrappedPosterExporter.saveReceiptToGallery(context, stats, profileHandle)
                isSavingImage = false
                res.onSuccess { path ->
                    onShowMessage("Saved Listening Receipt to $path")
                }.onFailure { err ->
                    onShowMessage("Could not save receipt: ${err.message}")
                }
            }
        }
    }

    val shareReceipt: () -> Unit = {
        if (!isSavingImage) {
            isSavingImage = true
            scope.launch {
                val res = WrappedPosterExporter.shareListeningReceipt(context, stats, profileHandle)
                isSavingImage = false
                res.onSuccess { chooserIntent ->
                    runCatching { context.startActivity(chooserIntent) }
                        .onFailure { onShowMessage("No share app available") }
                }.onFailure { err ->
                    onShowMessage("Could not share receipt: ${err.message}")
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF1F0A3D), OffbeatBlack, OffbeatBlack),
                    endY = 850f,
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
            contentPadding = PaddingValues(
                top = 16.dp,
                bottom = bottomPadding.calculateBottomPadding() + 28.dp,
            ),
        ) {
            item(key = "wrapped_header", contentType = "header") {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = OffbeatGreen,
                            modifier = Modifier
                                .size(26.dp)
                                .weightlessFloating(
                                    itemKey = "wrapped_sparkle_icon",
                                    phaseIndex = 0,
                                    bobAmplitudeDp = 2.0.dp,
                                    driftAmplitudeDp = 1.0.dp,
                                    maxNudgeDp = 8.dp,
                                ),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "OffBeat Wrapped",
                            style = MaterialTheme.typography.headlineLarge,
                            color = OffbeatWhite,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Your local listening story, calculated completely on-device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OffbeatGray,
                    )
                }
            }

            item(key = "wrapped_ranges", contentType = "filter_row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(
                        items = WrappedTimeRange.entries,
                        key = { _, r -> r.name },
                        contentType = { _, _ -> "wrapped_range_chip" },
                    ) { idx, range ->
                        val selected = range == selectedTimeRange
                        val chipInteraction = remember { MutableInteractionSource() }
                        FilterChip(
                            selected = selected,
                            onClick = { onTimeRangeChange(range) },
                            interactionSource = chipInteraction,
                            label = {
                                Text(range.label, style = MaterialTheme.typography.labelLarge)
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
                                    phaseOffsetDeg = idx * 55f,
                                    isHighlighted = selected,
                                )
                                .flowWaveFeedback(chipInteraction, waveColor = if (selected) OffbeatWhite else OffbeatGreen)
                                .testTag("wrapped_range_${range.name.lowercase()}"),
                        )
                    }
                }
            }

            // Hero CTA card: Play Your OffBeat Wrapped
            item(key = "wrapped_hero", contentType = "hero_cta") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .rgbFlowGlow(
                            cornerRadius = 18.dp,
                            borderWidth = 1.8.dp,
                            glowAlpha = 0.85f,
                            auraAlpha = 0.28f,
                            isHighlighted = true,
                        ),
                    shape = RoundedCornerShape(18.dp),
                    color = Color.Transparent,
                ) {
                    Box(
                        modifier = Modifier
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF1DB954), Color(0xFF0E6837), Color(0xFF28104E)),
                                )
                            )
                            .padding(22.dp),
                    ) {
                        Column {
                            Text(
                                text = selectedTimeRange.label.uppercase(),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = OffbeatWhite.copy(alpha = 0.85f),
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (stats.hasData) {
                                    "Your ${stats.totalMinutes} minutes in sound"
                                } else {
                                    "Your listening story awaits"
                                },
                                style = MaterialTheme.typography.headlineMedium,
                                color = OffbeatWhite,
                            )
                            Spacer(Modifier.height(16.dp))
                            val playInteraction = remember { MutableInteractionSource() }
                            Button(
                                onClick = { showStorySlideshow = true },
                                enabled = stats.hasData,
                                interactionSource = playInteraction,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = OffbeatWhite,
                                    contentColor = OffbeatBlack,
                                    disabledContainerColor = OffbeatWhite.copy(alpha = 0.35f),
                                    disabledContentColor = OffbeatBlack.copy(alpha = 0.6f),
                                ),
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .flowWaveFeedback(playInteraction)
                                    .testTag("play_wrapped_story_button"),
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(id = R.string.play_your_wrapped),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
            }

            if (!stats.hasData) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        color = OffbeatSurface,
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "No plays recorded for ${selectedTimeRange.label}",
                                style = MaterialTheme.typography.titleLarge,
                                color = OffbeatWhite,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Listen to any local song for at least 30 seconds (or 50% of the track) to unlock your stats, top artists, streaks, and animated Wrapped slideshow.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = OffbeatGray,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            } else {
                // Quick stats grid
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatMiniCard(
                            label = "Minutes",
                            value = "%,d".format(stats.totalMinutes),
                            accent = OffbeatGreen,
                            phaseIndex = 0,
                            modifier = Modifier.weight(1f),
                        )
                        StatMiniCard(
                            label = "Plays",
                            value = "${stats.totalPlays}",
                            accent = Color(0xFFE8115B),
                            phaseIndex = 1,
                            modifier = Modifier.weight(1f),
                        )
                        StatMiniCard(
                            label = "Streak",
                            value = "${stats.longestStreakDays}d",
                            accent = Color(0xFF8400E7),
                            phaseIndex = 2,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                }

                // Habits row (icons float gently, card text stays steady)
                item(key = "wrapped_habits", contentType = "habits_row") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .rgbFlowGlow(
                                    cornerRadius = 12.dp,
                                    borderWidth = 1.5.dp,
                                    glowAlpha = 0.65f,
                                    auraAlpha = 0.20f,
                                    phaseOffsetDeg = 40f,
                                ),
                            color = OffbeatSurface,
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = Color(0xFFEA580C),
                                    modifier = Modifier.weightlessFloating(
                                        itemKey = "wrapped_habit_genre_icon",
                                        phaseIndex = 3,
                                        bobAmplitudeDp = 1.8.dp,
                                        driftAmplitudeDp = 0.9.dp,
                                        maxNudgeDp = 8.dp,
                                    ),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("Top Genre", style = MaterialTheme.typography.labelSmall, color = OffbeatGray)
                                    Text(
                                        stats.topGenre,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = OffbeatWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .rgbFlowGlow(
                                    cornerRadius = 12.dp,
                                    borderWidth = 1.5.dp,
                                    glowAlpha = 0.65f,
                                    auraAlpha = 0.20f,
                                    phaseOffsetDeg = 160f,
                                ),
                            color = OffbeatSurface,
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Schedule,
                                    contentDescription = null,
                                    tint = Color(0xFF0D73EC),
                                    modifier = Modifier.weightlessFloating(
                                        itemKey = "wrapped_habit_peak_icon",
                                        phaseIndex = 4,
                                        bobAmplitudeDp = 1.8.dp,
                                        driftAmplitudeDp = 0.9.dp,
                                        maxNudgeDp = 8.dp,
                                    ),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("Peak Time", style = MaterialTheme.typography.labelSmall, color = OffbeatGray)
                                    Text(
                                        stats.peakTimeOfDay,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = OffbeatWhite,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }

                // Top 5 Songs preview
                if (stats.topSongs.isNotEmpty()) {
                    item(key = "wrapped_top_songs_hdr", contentType = "section_title") {
                        Text(
                            text = "Top Songs",
                            style = MaterialTheme.typography.titleLarge,
                            color = OffbeatWhite,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        )
                    }
                    itemsIndexed(
                        items = stats.topSongs,
                        key = { idx, s -> "ws_${s.songId}_$idx" },
                        contentType = { _, _ -> "wrapped_top_song" },
                    ) { idx, song ->
                        val rank = idx + 1
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "$rank",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = OffbeatGreen,
                                modifier = Modifier.width(24.dp),
                            )
                            AlbumArtImage(
                                artworkPath = song.artworkPath,
                                contentDescription = song.title,
                                modifier = Modifier.size(46.dp),
                                cornerRadius = 4.dp,
                                decodeSizeDp = 52.dp,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = song.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = OffbeatWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = song.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OffbeatGray,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = "${song.playCount} plays",
                                style = MaterialTheme.typography.labelMedium,
                                color = OffbeatGray,
                            )
                        }
                    }
                }

                // Top Artists preview
                if (stats.topArtists.isNotEmpty()) {
                    item(key = "wrapped_top_artists_hdr", contentType = "section_title") {
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Top Artists",
                            style = MaterialTheme.typography.titleLarge,
                            color = OffbeatWhite,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        )
                    }
                    itemsIndexed(
                        items = stats.topArtists,
                        key = { idx, a -> "wa_${a.artist}_$idx" },
                        contentType = { _, _ -> "wrapped_top_artist" },
                    ) { idx, artist ->
                        val rank = idx + 1
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "$rank",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFFE8115B),
                                modifier = Modifier.width(24.dp),
                            )
                            AlbumArtImage(
                                artworkPath = artist.artworkPath,
                                contentDescription = artist.artist,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape),
                                cornerRadius = 22.dp,
                                decodeSizeDp = 52.dp,
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = artist.artist,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = OffbeatWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${artist.totalMinutes} min",
                                style = MaterialTheme.typography.labelMedium,
                                color = OffbeatGray,
                            )
                        }
                    }
                }

                // Save poster quick button
                item(key = "wrapped_save_btn", contentType = "action_button") {
                    Spacer(Modifier.height(20.dp))
                    val saveInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = savePoster,
                        enabled = !isSavingImage,
                        interactionSource = saveInteraction,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OffbeatElevated,
                            contentColor = OffbeatWhite,
                        ),
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(48.dp)
                            .rgbFlowGlow(
                                cornerRadius = 24.dp,
                                borderWidth = 1.5.dp,
                                glowAlpha = 0.72f,
                                auraAlpha = 0.22f,
                                phaseOffsetDeg = 220f,
                            )
                            .flowWaveFeedback(saveInteraction)
                            .testTag("save_wrapped_poster_button"),
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, tint = OffbeatGreen)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isSavingImage) "Saving Poster..." else stringResource(id = R.string.save_image_to_gallery),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }

    if (showStorySlideshow) {
        WrappedStorySlideshow(
            stats = stats,
            profileHandle = profileHandle,
            isSavingImage = isSavingImage,
            onPlayPreviewSong = onPlayPreviewSong,
            onSaveReceipt = saveReceipt,
            onShareReceipt = shareReceipt,
            onClose = { showStorySlideshow = false },
        )
    }
}

@Composable
private fun StatMiniCard(
    label: String,
    value: String,
    accent: Color,
    phaseIndex: Int = 0,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .rgbFlowGlow(
                cornerRadius = 12.dp,
                borderWidth = 1.5.dp,
                glowAlpha = 0.65f,
                auraAlpha = 0.20f,
                phaseOffsetDeg = phaseIndex * 70f,
            ),
        color = OffbeatSurface,
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = accent,
                maxLines = 1,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = OffbeatGray,
            )
        }
    }
}

@Composable
private fun WrappedStorySlideshow(
    stats: WrappedStats,
    profileHandle: String,
    isSavingImage: Boolean,
    onPlayPreviewSong: (String) -> Unit,
    onSaveReceipt: () -> Unit,
    onShareReceipt: () -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)

    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val totalCards = 5
    var currentCard by remember { mutableIntStateOf(0) }
    var isPaused by remember { mutableStateOf(false) }
    val progressAnim = remember { Animatable(0f) }

    // 3D Card Deck interactive swipe offset
    val deckDragX = remember { Animatable(0f) }
    var dragVelX by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(currentCard, isPaused) {
        if (!isPaused) {
            progressAnim.snapTo(0f)
            progressAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 6500),
            )
            if (currentCard < totalCards - 1) {
                currentCard++
            }
        }
    }

    val palette = WrappedCardPalettes[currentCard % WrappedCardPalettes.size]

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(colors = listOf(palette.first, palette.second, OffbeatBlack))
            )
            .pointerInput(currentCard) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        isPaused = true
                        dragVelX = 0f
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        dragVelX = dragAmount
                        scope.launch {
                            deckDragX.snapTo((deckDragX.value + dragAmount).coerceIn(-460f, 460f))
                        }
                    },
                    onDragEnd = {
                        isPaused = false
                        scope.launch {
                            val x = deckDragX.value
                            if (x < -110f || dragVelX < -28f) {
                                if (currentCard < totalCards - 1) currentCard++ else onClose()
                            } else if (x > 110f || dragVelX > 28f) {
                                if (currentCard > 0) currentCard--
                            }
                            deckDragX.animateTo(0f, OffbeatSpring.BouncyFloat)
                        }
                    },
                    onDragCancel = {
                        isPaused = false
                        scope.launch { deckDragX.animateTo(0f, OffbeatSpring.BouncyFloat) }
                    },
                )
            }
            .pointerInput(currentCard) {
                detectTapGestures(
                    onPress = {
                        isPaused = true
                        tryAwaitRelease()
                        isPaused = false
                    },
                    onTap = { offset ->
                        if (offset.x < size.width * 0.35f) {
                            if (currentCard > 0) currentCard--
                        } else {
                            if (currentCard < totalCards - 1) currentCard++ else onClose()
                        }
                    },
                )
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("wrapped_story_overlay"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            // Segmented progress bars
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                for (i in 0 until totalCards) {
                    val fill = when {
                        i < currentCard -> 1f
                        i == currentCard -> progressAnim.value
                        else -> 0f
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.28f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight()
                                .graphicsLayer {
                                    transformOrigin = TransformOrigin(0f, 0.5f)
                                    scaleX = fill
                                }
                                .background(OffbeatWhite),
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "OFFBEAT WRAPPED • ${stats.timeRange.label.uppercase()}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = OffbeatWhite.copy(alpha = 0.85f),
                )
                val closeInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = onClose,
                    interactionSource = closeInteraction,
                    modifier = Modifier
                        .flowWaveFeedback(closeInteraction, pressedScale = 0.88f)
                        .testTag("wrapped_story_close"),
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Wrapped story", tint = OffbeatWhite)
                }
            }

            val dragPx = deckDragX.value
            val deckRotationY = (dragPx / 18f).coerceIn(-18f, 18f)
            val deckScale = (1f - abs(dragPx) / 2600f).coerceIn(0.92f, 1f)

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .graphicsLayer {
                        cameraDistance = 14f * density.density
                        translationX = dragPx * 0.55f
                        rotationY = deckRotationY
                        scaleX = deckScale
                        scaleY = deckScale
                    },
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = currentCard,
                    transitionSpec = {
                        val forward = targetState > initialState
                        ContentTransform(
                            targetContentEnter = slideInHorizontally(OffbeatSpring.BouncyIntOffset) {
                                if (forward) it / 2 else -it / 2
                            } + scaleIn(OffbeatSpring.BouncyFloat, initialScale = 0.88f) + fadeIn(tween(720)),
                            initialContentExit = slideOutHorizontally(OffbeatSpring.BouncyIntOffset) {
                                if (forward) -it / 2 else it / 2
                            } + scaleOut(OffbeatSpring.BouncyFloat, targetScale = 0.88f) + fadeOut(tween(540)),
                        )
                    },
                    label = "wrapped3DCardDeck",
                ) { index ->
                    when (index) {
                        0 -> StoryCardTotalTime(stats)
                        1 -> StoryCardTopFiveSongs(
                            stats = stats,
                            onPlayPreviewSong = onPlayPreviewSong,
                        )
                        2 -> StoryCardHolographicTopArtist(stats)
                        3 -> StoryCardGenresAndListeningAge(stats)
                        else -> StoryCardListeningReceipt(
                            stats = stats,
                            profileHandle = profileHandle,
                            isSavingImage = isSavingImage,
                            onSaveReceipt = onSaveReceipt,
                            onShareReceipt = onShareReceipt,
                        )
                    }
                }
            }

            Text(
                text = if (currentCard < totalCards - 1) "Tap edges or swipe to flip cards" else "Share or save your receipt",
                style = MaterialTheme.typography.labelSmall,
                color = OffbeatWhite.copy(alpha = 0.65f),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
            )
        }
    }
}

@Composable
private fun StoryCardTotalTime(stats: WrappedStats) {
    var trigger by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(80)
        trigger = true
    }
    val animatedMinutes by animateIntAsState(
        targetValue = if (trigger) stats.totalMinutes else 0,
        animationSpec = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
        label = "minutesCounter",
    )
    val hours = stats.totalMinutes / 60.0

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            color = OffbeatGreen.copy(alpha = 0.22f),
            shape = CircleShape,
            border = BorderStroke(1.dp, OffbeatGreen.copy(alpha = 0.65f)),
        ) {
            Text(
                text = "SOUND VIBE • ${stats.soundStatusVibe.uppercase()}",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = OffbeatGreen,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = "You stayed off-grid with your sound for",
            style = MaterialTheme.typography.titleLarge,
            color = OffbeatWhite.copy(alpha = 0.9f),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(22.dp))
        Text(
            text = "%,d".format(animatedMinutes),
            style = MaterialTheme.typography.displayLarge.copy(fontSize = 72.sp, lineHeight = 76.sp),
            color = OffbeatWhite,
        )
        Text(
            text = "minutes",
            style = MaterialTheme.typography.headlineLarge,
            color = OffbeatWhite.copy(alpha = 0.9f),
        )
        Spacer(Modifier.height(24.dp))
        Surface(
            color = Color.Black.copy(alpha = 0.35f),
            shape = CircleShape,
        ) {
            Text(
                text = "That's %.1f hours of nonstop music across %d songs".format(hours, stats.uniqueSongsCount),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = OffbeatWhite,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun StoryCardTopFiveSongs(
    stats: WrappedStats,
    onPlayPreviewSong: (String) -> Unit,
) {
    var growBars by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(120)
        growBars = true
    }
    val maxPlays = stats.topSongs.maxOfOrNull { it.playCount }?.coerceAtLeast(1) ?: 1

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "Your Top 5 Songs",
            style = MaterialTheme.typography.headlineLarge,
            color = OffbeatWhite,
        )
        Text(
            text = "Tap any song row to play a quick preview",
            style = MaterialTheme.typography.bodySmall,
            color = OffbeatWhite.copy(alpha = 0.72f),
        )
        Spacer(Modifier.height(4.dp))
        stats.topSongs.take(5).forEachIndexed { idx, song ->
            val ratio = (song.playCount.toFloat() / maxPlays.toFloat()).coerceIn(0.12f, 1f)
            val animatedRatio by animateFloatAsState(
                targetValue = if (growBars) ratio else 0f,
                animationSpec = OffbeatSpring.BouncyFloat,
                label = "songBar_$idx",
            )

            Surface(
                color = Color.Black.copy(alpha = 0.34f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .rgbFlowGlow(
                        cornerRadius = 12.dp,
                        borderWidth = 1.3.dp,
                        glowAlpha = 0.56f,
                        auraAlpha = 0.16f,
                        phaseOffsetDeg = idx * 60f,
                    )
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onPlayPreviewSong(song.songId) }
                    .testTag("wrapped_top_song_row_$idx"),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "#${idx + 1}",
                            style = MaterialTheme.typography.titleLarge,
                            color = OffbeatWhite,
                            modifier = Modifier.width(34.dp),
                        )
                        AlbumArtImage(
                            artworkPath = song.artworkPath,
                            contentDescription = song.title,
                            modifier = Modifier.size(44.dp),
                            cornerRadius = 6.dp,
                            decodeSizeDp = 52.dp,
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = song.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = OffbeatWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${song.artist} • ${song.playCount}x",
                                style = MaterialTheme.typography.bodySmall,
                                color = OffbeatWhite.copy(alpha = 0.75f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = { onPlayPreviewSong(song.songId) },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Play ${song.title}",
                                tint = OffbeatGreen,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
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
                                    scaleX = animatedRatio
                                }
                                .clip(CircleShape)
                                .background(OffbeatGreen),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StoryCardHolographicTopArtist(stats: WrappedStats) {
    val topArtist = stats.topArtists.firstOrNull()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val tiltX = remember { Animatable(0f) }
    val tiltY = remember { Animatable(0f) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Your #1 Artist",
            style = MaterialTheme.typography.headlineLarge,
            color = OffbeatWhite,
        )
        Text(
            text = "Tilt & drag the holographic card",
            style = MaterialTheme.typography.bodySmall,
            color = OffbeatWhite.copy(alpha = 0.72f),
        )
        Spacer(Modifier.height(18.dp))

        val shiftFrac = (tiltY.value / 16f).coerceIn(-1f, 1f)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF14181A),
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDrag = { change, dragAmount ->
                            change.consume()
                            scope.launch {
                                tiltY.snapTo((tiltY.value + dragAmount.x * 0.16f).coerceIn(-16f, 16f))
                                tiltX.snapTo((tiltX.value - dragAmount.y * 0.14f).coerceIn(-14f, 14f))
                            }
                        },
                        onDragEnd = {
                            scope.launch {
                                launch { tiltX.animateTo(0f, OffbeatSpring.BouncyFloat) }
                                launch { tiltY.animateTo(0f, OffbeatSpring.BouncyFloat) }
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                launch { tiltX.animateTo(0f, OffbeatSpring.BouncyFloat) }
                                launch { tiltY.animateTo(0f, OffbeatSpring.BouncyFloat) }
                            }
                        },
                    )
                }
                .graphicsLayer {
                    cameraDistance = 12f * density.density
                    rotationX = tiltX.value
                    rotationY = tiltY.value
                }
                .rgbFlowGlow(
                    cornerRadius = 22.dp,
                    borderWidth = 2.0.dp,
                    glowAlpha = 0.90f,
                    auraAlpha = 0.34f,
                    isHighlighted = true,
                ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF0E3A24),
                                Color(0xFF181818),
                                Color(0xFF28124B),
                            ),
                            start = Offset(0f + shiftFrac * 260f, 0f),
                            end = Offset(900f + shiftFrac * 260f, 1100f),
                        )
                    )
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xFF00F0FF).copy(alpha = 0.14f),
                                Color(0xFF1DB954).copy(alpha = 0.18f),
                                Color(0xFFD500F9).copy(alpha = 0.14f),
                                Color.Transparent,
                            ),
                            start = Offset(120f + shiftFrac * 340f, 0f),
                            end = Offset(620f + shiftFrac * 340f, 920f),
                        )
                    )
                    .padding(22.dp),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        color = OffbeatGreen.copy(alpha = 0.22f),
                        shape = CircleShape,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Verified, contentDescription = null, tint = OffbeatGreen, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = stats.topArtistFanTier.uppercase(),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = OffbeatGreen,
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    AlbumArtImage(
                        artworkPath = topArtist?.artworkPath,
                        contentDescription = topArtist?.artist ?: "Top Artist",
                        modifier = Modifier
                            .size(152.dp)
                            .clip(CircleShape)
                            .rgbFlowGlow(
                                cornerRadius = 76.dp,
                                borderWidth = 2.dp,
                                glowAlpha = 0.9f,
                                auraAlpha = 0.30f,
                                isHighlighted = true,
                            ),
                        cornerRadius = 76.dp,
                        decodeSizeDp = 200.dp,
                    )

                    Spacer(Modifier.height(16.dp))

                    Text(
                        text = topArtist?.artist ?: "Offbeat Artist",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = OffbeatWhite,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${topArtist?.totalMinutes ?: stats.totalMinutes} minutes • ${topArtist?.playCount ?: stats.totalPlays} plays",
                        style = MaterialTheme.typography.titleSmall,
                        color = OffbeatGreen,
                        fontWeight = FontWeight.Bold,
                    )
                    if (!stats.topArtistTopTrackTitle.isNullOrBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            color = Color.Black.copy(alpha = 0.36f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text(
                                text = "Most spun track: ${stats.topArtistTopTrackTitle}",
                                style = MaterialTheme.typography.bodySmall,
                                color = OffbeatWhite.copy(alpha = 0.88f),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StoryCardGenresAndListeningAge(stats: WrappedStats) {
    var grow by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(120)
        grow = true
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Surface(
            color = Color.Black.copy(alpha = 0.34f),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .rgbFlowGlow(
                    cornerRadius = 18.dp,
                    borderWidth = 1.6.dp,
                    glowAlpha = 0.78f,
                    auraAlpha = 0.24f,
                    isHighlighted = true,
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = OffbeatGreen,
                    shape = CircleShape,
                    modifier = Modifier.size(66.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${stats.listeningAge}",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = OffbeatBlack,
                        )
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "YOUR LISTENING AGE",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = OffbeatGreen,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = stats.listeningAgeReason,
                        style = MaterialTheme.typography.bodyMedium,
                        color = OffbeatWhite,
                    )
                }
            }
        }

        Text(
            text = "Top Genres Mix",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = OffbeatWhite,
        )

        val paletteColors = listOf(
            OffbeatGreen,
            Color(0xFF00F0FF),
            Color(0xFFD500F9),
            Color(0xFFFFB703),
            Color(0xFFFF2A55),
        )

        stats.genreBreakdown.take(5).forEachIndexed { idx, genreStat ->
            val ratio = (genreStat.percent / 100f).coerceIn(0.08f, 1f)
            val animatedBar by animateFloatAsState(
                targetValue = if (grow) ratio else 0f,
                animationSpec = OffbeatSpring.BouncyFloat,
                label = "genreBar_$idx",
            )
            val barColor = paletteColors[idx % paletteColors.size]
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = genreStat.genre,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = OffbeatWhite,
                    )
                    Text(
                        text = "${genreStat.percent}%",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = barColor,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                            .graphicsLayer {
                                transformOrigin = TransformOrigin(0f, 0.5f)
                                scaleX = animatedBar
                            }
                            .clip(CircleShape)
                            .background(barColor),
                    )
                }
            }
        }
    }
}

@Composable
private fun StoryCardListeningReceipt(
    stats: WrappedStats,
    profileHandle: String,
    isSavingImage: Boolean,
    onSaveReceipt: () -> Unit,
    onShareReceipt: () -> Unit,
) {
    val dateLabel = remember {
        SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date())
    }
    val cleanHandle = "@${profileHandle.ifBlank { "guest" }}"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF151515),
            border = BorderStroke(1.5.dp, OffbeatGreen.copy(alpha = 0.72f)),
            modifier = Modifier
                .fillMaxWidth()
                .rgbFlowGlow(
                    cornerRadius = 18.dp,
                    borderWidth = 1.8.dp,
                    glowAlpha = 0.85f,
                    auraAlpha = 0.28f,
                    isHighlighted = true,
                ),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "OFFBEAT RECEIPT",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                        ),
                        color = OffbeatGreen,
                    )
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = OffbeatGray,
                    )
                }

                Spacer(Modifier.height(4.dp))
                Text(
                    text = "$cleanHandle • ${stats.timeRange.label} • ${stats.soundStatusVibe}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = OffbeatWhite.copy(alpha = 0.82f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = OffbeatDivider)
                Spacer(Modifier.height(10.dp))

                stats.topSongs.take(5).forEachIndexed { idx, song ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "0${idx + 1} ${song.title} — ${song.artist}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = OffbeatWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${song.playCount}x",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = OffbeatGreen,
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = OffbeatDivider)
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "TOTAL: ${stats.totalMinutes} MIN (${stats.uniqueSongsCount} TRACKS)",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = OffbeatWhite,
                    )
                    Text(
                        text = "AGE ${stats.listeningAge}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = OffbeatGreen,
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = onShareReceipt,
                enabled = !isSavingImage,
                colors = ButtonDefaults.buttonColors(
                    containerColor = OffbeatGreen,
                    contentColor = OffbeatBlack,
                ),
                shape = CircleShape,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("story_share_receipt_button"),
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share Receipt", fontWeight = FontWeight.Bold, maxLines = 1)
            }

            OutlinedButton(
                onClick = onSaveReceipt,
                enabled = !isSavingImage,
                shape = CircleShape,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = OffbeatWhite),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("story_save_image_button"),
            ) {
                Icon(Icons.Filled.Download, contentDescription = null, tint = OffbeatGreen, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isSavingImage) "Saving..." else "Save Receipt", fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}
