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
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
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
import com.example.ui.theme.OffbeatElevated
import com.example.ui.theme.OffbeatGray
import com.example.ui.theme.OffbeatGreen
import com.example.ui.theme.OffbeatSurface
import com.example.ui.theme.OffbeatWhite
import com.example.ui.theme.WrappedCardPalettes
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun WrappedScreen(
    stats: WrappedStats,
    selectedTimeRange: WrappedTimeRange,
    bottomPadding: PaddingValues,
    onTimeRangeChange: (WrappedTimeRange) -> Unit,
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
            isSavingImage = isSavingImage,
            onSaveImage = savePoster,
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
    isSavingImage: Boolean,
    onSaveImage: () -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)

    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val totalCards = 6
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
                        1 -> StoryCardTopSong(stats)
                        2 -> StoryCardTopFiveSongs(stats)
                        3 -> StoryCardTopFiveArtists(stats)
                        4 -> StoryCardHabitsAndStreak(stats)
                        else -> StoryCardFinalSummary(
                            stats = stats,
                            isSavingImage = isSavingImage,
                            onSaveImage = onSaveImage,
                        )
                    }
                }
            }

            Text(
                text = if (currentCard < totalCards - 1) "Tap or swipe to flip cards" else "All caught up",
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
        Text(
            text = "You stayed off-grid with your sound for",
            style = MaterialTheme.typography.titleLarge,
            color = OffbeatWhite.copy(alpha = 0.9f),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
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
        Spacer(Modifier.height(28.dp))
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
private fun StoryCardTopSong(stats: WrappedStats) {
    val topSong = stats.topSongs.firstOrNull()
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(160)
        revealed = true
    }
    val scale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.72f,
        animationSpec = OffbeatSpring.BouncyFloat,
        label = "topSongReveal",
    )
    val animatedPlays by animateIntAsState(
        targetValue = if (revealed) (topSong?.playCount ?: 0) else 0,
        animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
        label = "topSongPlays",
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Your #1 Song",
            style = MaterialTheme.typography.headlineLarge,
            color = OffbeatWhite,
        )
        Spacer(Modifier.height(24.dp))
        AlbumArtImage(
            artworkPath = topSong?.artworkPath,
            contentDescription = topSong?.title,
            modifier = Modifier
                .size(220.dp)
                .weightlessFloating(
                    itemKey = "story_top_song_art",
                    phaseIndex = 1,
                    bobAmplitudeDp = 3.2.dp,
                    driftAmplitudeDp = 1.6.dp,
                    enableTouchNudge = false,
                )
                .rgbFlowGlow(
                    cornerRadius = 14.dp,
                    borderWidth = 2.0.dp,
                    glowAlpha = 0.88f,
                    auraAlpha = 0.34f,
                    isHighlighted = true,
                )
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
            cornerRadius = 14.dp,
            decodeSizeDp = 260.dp,
        )
        Spacer(Modifier.height(24.dp))
        Text(
            text = topSong?.title ?: "No song yet",
            style = MaterialTheme.typography.headlineMedium,
            color = OffbeatWhite,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = topSong?.artist ?: "",
            style = MaterialTheme.typography.titleMedium,
            color = OffbeatWhite.copy(alpha = 0.8f),
        )
        Spacer(Modifier.height(18.dp))
        Surface(
            color = Color.Black.copy(alpha = 0.35f),
            shape = CircleShape,
        ) {
            Text(
                text = "Played $animatedPlays times",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = OffbeatWhite,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun StoryCardTopFiveSongs(stats: WrappedStats) {
    var growBars by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(120)
        growBars = true
    }
    val maxPlays = stats.topSongs.maxOfOrNull { it.playCount }?.coerceAtLeast(1) ?: 1

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Your Top 5 Songs",
            style = MaterialTheme.typography.headlineLarge,
            color = OffbeatWhite,
        )
        Spacer(Modifier.height(6.dp))
        stats.topSongs.take(5).forEachIndexed { idx, song ->
            val ratio = (song.playCount.toFloat() / maxPlays.toFloat()).coerceIn(0.12f, 1f)
            val animatedRatio by animateFloatAsState(
                targetValue = if (growBars) ratio else 0f,
                animationSpec = OffbeatSpring.BouncyFloat,
                label = "songBar_$idx",
            )

            Surface(
                color = Color.Black.copy(alpha = 0.30f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .rgbFlowGlow(
                        cornerRadius = 12.dp,
                        borderWidth = 1.3.dp,
                        glowAlpha = 0.56f,
                        auraAlpha = 0.16f,
                        phaseOffsetDeg = idx * 60f,
                    ),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "#${idx + 1}",
                            style = MaterialTheme.typography.titleLarge,
                            color = OffbeatWhite,
                            modifier = Modifier.width(36.dp),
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
                                text = song.artist,
                                style = MaterialTheme.typography.bodySmall,
                                color = OffbeatWhite.copy(alpha = 0.75f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = "${song.playCount}x",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = OffbeatGreen,
                        )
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
private fun StoryCardTopFiveArtists(stats: WrappedStats) {
    var growBars by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(120)
        growBars = true
    }
    val maxMin = stats.topArtists.maxOfOrNull { it.totalMinutes }?.coerceAtLeast(1) ?: 1

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Your Top 5 Artists",
            style = MaterialTheme.typography.headlineLarge,
            color = OffbeatWhite,
        )
        Spacer(Modifier.height(6.dp))
        stats.topArtists.take(5).forEachIndexed { idx, artist ->
            val ratio = (artist.totalMinutes.toFloat() / maxMin.toFloat()).coerceIn(0.14f, 1f)
            val animatedRatio by animateFloatAsState(
                targetValue = if (growBars) ratio else 0f,
                animationSpec = OffbeatSpring.BouncyFloat,
                label = "artistBar_$idx",
            )

            Surface(
                color = Color.Black.copy(alpha = 0.30f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .rgbFlowGlow(
                        cornerRadius = 12.dp,
                        borderWidth = 1.3.dp,
                        glowAlpha = 0.56f,
                        auraAlpha = 0.16f,
                        phaseOffsetDeg = idx * 65f,
                    ),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "#${idx + 1}",
                            style = MaterialTheme.typography.titleLarge,
                            color = OffbeatWhite,
                            modifier = Modifier.width(36.dp),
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
                            style = MaterialTheme.typography.titleMedium,
                            color = OffbeatWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${artist.totalMinutes} min",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = OffbeatGreen,
                        )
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
private fun StoryCardHabitsAndStreak(stats: WrappedStats) {
    var triggered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(100)
        triggered = true
    }
    val animatedStreak by animateIntAsState(
        targetValue = if (triggered) stats.longestStreakDays else 0,
        animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
        label = "streakCounter",
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "Listening Habits & Streak",
            style = MaterialTheme.typography.headlineLarge,
            color = OffbeatWhite,
        )
        HabitBigBlock(label = "TOP GENRE", value = stats.topGenre)
        HabitBigBlock(label = "PEAK LISTENING TIME", value = stats.peakTimeOfDay)
        HabitBigBlock(
            label = "LONGEST DAILY STREAK",
            value = "$animatedStreak ${if (animatedStreak == 1) "day" else "days"} in a row",
        )
    }
}

@Composable
private fun HabitBigBlock(label: String, value: String) {
    Surface(
        color = Color.Black.copy(alpha = 0.32f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .rgbFlowGlow(
                cornerRadius = 16.dp,
                borderWidth = 1.5.dp,
                glowAlpha = 0.65f,
                auraAlpha = 0.20f,
                phaseOffsetDeg = (label.length * 40f) % 360f,
            ),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = OffbeatWhite.copy(alpha = 0.72f),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = OffbeatWhite,
            )
        }
    }
}

@Composable
private fun StoryCardFinalSummary(
    stats: WrappedStats,
    isSavingImage: Boolean,
    onSaveImage: () -> Unit,
) {
    val topSong = stats.topSongs.firstOrNull()
    val topArtist = stats.topArtists.firstOrNull()

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF141414),
            modifier = Modifier
                .fillMaxWidth()
                .rgbFlowGlow(
                    cornerRadius = 20.dp,
                    borderWidth = 2.0.dp,
                    glowAlpha = 0.88f,
                    auraAlpha = 0.30f,
                    isHighlighted = true,
                ),
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF134B2D), Color(0xFF141414), Color(0xFF230A44))
                        )
                    )
                    .padding(18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "OFFBEAT WRAPPED",
                        style = MaterialTheme.typography.labelLarge,
                        color = OffbeatGreen,
                    )
                    Text(
                        text = stats.timeRange.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = OffbeatGray,
                    )
                }

                Spacer(Modifier.height(14.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    AlbumArtImage(
                        artworkPath = topSong?.artworkPath,
                        contentDescription = null,
                        modifier = Modifier
                            .size(92.dp)
                            .weightlessFloating(
                                itemKey = "story_final_art",
                                phaseIndex = 0,
                                bobAmplitudeDp = 2.0.dp,
                                driftAmplitudeDp = 1.0.dp,
                                enableTouchNudge = false,
                            ),
                        cornerRadius = 10.dp,
                        decodeSizeDp = 120.dp,
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("MINUTES LISTENED", style = MaterialTheme.typography.labelSmall, color = OffbeatGray)
                        Text(
                            text = "%,d".format(stats.totalMinutes),
                            style = MaterialTheme.typography.headlineLarge,
                            color = OffbeatGreen,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text("TOP ARTIST", style = MaterialTheme.typography.labelSmall, color = OffbeatGray)
                        Text(
                            text = topArtist?.artist ?: "—",
                            style = MaterialTheme.typography.titleMedium,
                            color = OffbeatWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text("#1 SONG", style = MaterialTheme.typography.labelSmall, color = OffbeatGray)
                Text(
                    text = if (topSong != null) "${topSong.title} — ${topSong.artist}" else "—",
                    style = MaterialTheme.typography.titleMedium,
                    color = OffbeatWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(Modifier.height(12.dp))
                Text("TOP 5", style = MaterialTheme.typography.labelSmall, color = OffbeatGreen)
                Spacer(Modifier.height(4.dp))
                stats.topSongs.take(5).forEachIndexed { idx, song ->
                    Text(
                        text = "${idx + 1}. ${song.title} (${song.playCount})",
                        style = MaterialTheme.typography.bodySmall,
                        color = OffbeatWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        val saveInteraction = remember { MutableInteractionSource() }
        Button(
            onClick = onSaveImage,
            enabled = !isSavingImage,
            interactionSource = saveInteraction,
            colors = ButtonDefaults.buttonColors(
                containerColor = OffbeatGreen,
                contentColor = OffbeatBlack,
            ),
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .rgbFlowGlow(
                    cornerRadius = 25.dp,
                    borderWidth = 1.8.dp,
                    glowAlpha = 0.88f,
                    auraAlpha = 0.34f,
                    isHighlighted = true,
                )
                .flowWaveFeedback(saveInteraction, waveColor = OffbeatWhite)
                .testTag("story_save_image_button"),
        ) {
            Icon(Icons.Filled.Download, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (isSavingImage) "Saving..." else stringResource(id = R.string.save_image_to_gallery),
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
