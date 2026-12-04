package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.OffbeatBlack
import com.example.ui.theme.OffbeatDivider
import com.example.ui.theme.OffbeatElevated
import com.example.ui.theme.OffbeatGray
import com.example.ui.theme.OffbeatGreen
import com.example.ui.theme.OffbeatSurface
import com.example.ui.theme.OffbeatWhite
import java.io.File

data class PlaylistGradientPreset(
    val id: String,
    val name: String,
    val colors: List<Color>,
)

object PlaylistCoverPresets {
    val GRADIENTS: List<PlaylistGradientPreset> = listOf(
        PlaylistGradientPreset("emerald", "Emerald", listOf(Color(0xFF1DB954), Color(0xFF064E3B))),
        PlaylistGradientPreset("cyan", "Neon Cyan", listOf(Color(0xFF00F0FF), Color(0xFF1E3A8A))),
        PlaylistGradientPreset("violet", "Synth Violet", listOf(Color(0xFF9D4EDD), Color(0xFF3B0764))),
        PlaylistGradientPreset("crimson", "Crimson", listOf(Color(0xFFFF2A55), Color(0xFF581C87))),
        PlaylistGradientPreset("amber", "Sunset", listOf(Color(0xFFFFB703), Color(0xFF9A3412))),
        PlaylistGradientPreset("obsidian", "Obsidian", listOf(Color(0xFF4B5563), Color(0xFF111827))),
    )

    val BADGES: List<String> = listOf("🎧", "⚡", "🌙", "🔥", "💿", "🎹", "🌊", "✨", "🎸", "🚀")

    fun findGradient(id: String?): PlaylistGradientPreset {
        return GRADIENTS.firstOrNull { it.id == id } ?: GRADIENTS.first()
    }
}

@Composable
fun PlaylistArtwork(
    customCoverPath: String?,
    coverGradientId: String?,
    coverBadge: String?,
    fallbackTrackArtPath: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 8.dp,
    decodeSizeDp: Dp = 140.dp,
    badgeFontSizeSp: Float = 26f,
) {
    val hasValidPhoto = remember(customCoverPath) {
        !customCoverPath.isNullOrBlank() && File(customCoverPath).exists()
    }
    if (hasValidPhoto) {
        AlbumArtImage(
            artworkPath = customCoverPath,
            contentDescription = contentDescription,
            modifier = modifier,
            cornerRadius = cornerRadius,
            decodeSizeDp = decodeSizeDp,
        )
    } else if (!coverGradientId.isNullOrBlank()) {
        val preset = remember(coverGradientId) { PlaylistCoverPresets.findGradient(coverGradientId) }
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(cornerRadius))
                .background(Brush.linearGradient(colors = preset.colors)),
            contentAlignment = Alignment.Center,
        ) {
            if (!coverBadge.isNullOrBlank()) {
                Text(
                    text = coverBadge,
                    fontSize = badgeFontSizeSp.sp,
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.QueueMusic,
                    contentDescription = contentDescription,
                    tint = OffbeatWhite,
                    modifier = Modifier.size((badgeFontSizeSp + 4f).dp),
                )
            }
        }
    } else {
        AlbumArtImage(
            artworkPath = fallbackTrackArtPath,
            contentDescription = contentDescription,
            modifier = modifier,
            cornerRadius = cornerRadius,
            decodeSizeDp = decodeSizeDp,
        )
    }
}

private enum class CoverDesignMode(val label: String) {
    AUTO("Track Art"),
    GRADIENT("Gradient + Icon"),
    PHOTO("Custom Photo"),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlaylistEditorSheet(
    titleText: String,
    initialName: String,
    initialCustomCoverPath: String?,
    initialGradientId: String?,
    initialBadge: String?,
    fallbackTrackArtPath: String?,
    confirmButtonLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (
        name: String,
        customCoverPath: String?,
        coverGradientId: String?,
        coverBadge: String?,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(initialName) { mutableStateOf(initialName) }
    var customCoverPath by remember(initialCustomCoverPath) { mutableStateOf(initialCustomCoverPath) }
    var gradientId by remember(initialGradientId) {
        mutableStateOf(initialGradientId ?: PlaylistCoverPresets.GRADIENTS.first().id)
    }
    var badge by remember(initialBadge) {
        mutableStateOf(initialBadge ?: PlaylistCoverPresets.BADGES.first())
    }
    var mode by remember {
        mutableStateOf(
            when {
                !initialCustomCoverPath.isNullOrBlank() && File(initialCustomCoverPath).exists() -> CoverDesignMode.PHOTO
                !initialGradientId.isNullOrBlank() -> CoverDesignMode.GRADIENT
                else -> CoverDesignMode.AUTO
            }
        )
    }
    var pendingCropUri by remember { mutableStateOf<Uri?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            pendingCropUri = uri
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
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
                text = titleText,
                style = MaterialTheme.typography.titleLarge,
                color = OffbeatWhite,
                fontWeight = FontWeight.Bold,
            )

            Spacer(Modifier.height(14.dp))

            // Cover Preview + Name Field
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                val previewPhoto = if (mode == CoverDesignMode.PHOTO) customCoverPath else null
                val previewGrad = if (mode == CoverDesignMode.GRADIENT) gradientId else null
                val previewBadge = if (mode == CoverDesignMode.GRADIENT) badge else null
                PlaylistArtwork(
                    customCoverPath = previewPhoto,
                    coverGradientId = previewGrad,
                    coverBadge = previewBadge,
                    fallbackTrackArtPath = fallbackTrackArtPath,
                    contentDescription = "Playlist cover preview",
                    modifier = Modifier.size(86.dp),
                    cornerRadius = 12.dp,
                    decodeSizeDp = 120.dp,
                    badgeFontSizeSp = 32f,
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = OffbeatGreen,
                        unfocusedBorderColor = OffbeatDivider,
                        focusedTextColor = OffbeatWhite,
                        unfocusedTextColor = OffbeatWhite,
                        focusedLabelColor = OffbeatGreen,
                        unfocusedLabelColor = OffbeatGray,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("playlist_editor_name_input"),
                )
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = "Cover Style",
                style = MaterialTheme.typography.labelLarge,
                color = OffbeatGray,
            )
            Spacer(Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CoverDesignMode.entries.forEach { designMode ->
                    val selected = mode == designMode
                    FilterChip(
                        selected = selected,
                        onClick = { mode = designMode },
                        label = {
                            Text(
                                text = designMode.label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = OffbeatGreen,
                            selectedLabelColor = OffbeatBlack,
                            containerColor = OffbeatElevated,
                            labelColor = OffbeatWhite,
                        ),
                        border = null,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            when (mode) {
                CoverDesignMode.PHOTO -> {
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, OffbeatGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("playlist_pick_cover_photo"),
                    ) {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, tint = OffbeatGreen)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (!customCoverPath.isNullOrBlank()) "Change & Crop 1:1 Photo" else "Pick & Crop 1:1 Photo",
                            color = OffbeatWhite,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                CoverDesignMode.GRADIENT -> {
                    Text("Gradient", style = MaterialTheme.typography.bodySmall, color = OffbeatGray)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        PlaylistCoverPresets.GRADIENTS.forEach { preset ->
                            val isSelected = gradientId == preset.id
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(preset.colors))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) OffbeatWhite else OffbeatDivider,
                                        shape = CircleShape,
                                    )
                                    .clickable { gradientId = preset.id },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = preset.name,
                                        tint = OffbeatWhite,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Text("Badge Icon", style = MaterialTheme.typography.bodySmall, color = OffbeatGray)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PlaylistCoverPresets.BADGES.forEach { emoji ->
                            val isSelected = badge == emoji
                            Surface(
                                onClick = { badge = emoji },
                                color = if (isSelected) OffbeatGreen.copy(alpha = 0.25f) else OffbeatElevated,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) OffbeatGreen else OffbeatDivider,
                                ),
                            ) {
                                Box(
                                    modifier = Modifier.size(44.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(text = emoji, fontSize = 20.sp)
                                }
                            }
                        }
                    }
                }
                CoverDesignMode.AUTO -> {
                    Surface(
                        color = OffbeatElevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = OffbeatGreen)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Uses artwork from the first track added to this playlist.",
                                style = MaterialTheme.typography.bodySmall,
                                color = OffbeatGray,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isNotEmpty()) {
                        val finalPhoto = if (mode == CoverDesignMode.PHOTO) customCoverPath else null
                        val finalGrad = if (mode == CoverDesignMode.GRADIENT) gradientId else null
                        val finalBadge = if (mode == CoverDesignMode.GRADIENT) badge else null
                        onConfirm(trimmed, finalPhoto, finalGrad, finalBadge)
                    }
                },
                enabled = name.trim().isNotEmpty() && (mode != CoverDesignMode.PHOTO || !customCoverPath.isNullOrBlank()),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OffbeatGreen,
                    contentColor = OffbeatBlack,
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("playlist_editor_save_button"),
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(confirmButtonLabel, fontWeight = FontWeight.Bold)
            }
        }
    }

    val uriToCrop = pendingCropUri
    if (uriToCrop != null) {
        ImageCropperDialog(
            sourceUri = uriToCrop,
            cropShape = CropShape.SQUARE,
            outputDirName = "playlist_covers",
            title = "Crop Playlist Cover",
            onDismiss = { pendingCropUri = null },
            onCroppedFileSaved = { savedPath ->
                customCoverPath = savedPath
                mode = CoverDesignMode.PHOTO
                pendingCropUri = null
            },
        )
    }
}
