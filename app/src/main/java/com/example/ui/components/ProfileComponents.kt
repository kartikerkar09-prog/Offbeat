package com.example.ui.components

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.preferences.UserProfile
import com.example.ui.theme.OffbeatBlack
import com.example.ui.theme.OffbeatDivider
import com.example.ui.theme.OffbeatElevated
import com.example.ui.theme.OffbeatGray
import com.example.ui.theme.OffbeatGreen
import com.example.ui.theme.OffbeatSurface
import com.example.ui.theme.OffbeatWhite
import java.io.File

@Composable
fun SonicPassBadge(
    text: String = "SONIC PASS",
    modifier: Modifier = Modifier,
) {
    Surface(
        color = Color(0xFF132E1D),
        shape = CircleShape,
        modifier = modifier.rgbFlowGlow(
            cornerRadius = 16.dp,
            borderWidth = 1.1.dp,
            glowAlpha = 0.85f,
            auraAlpha = 0.22f,
            isHighlighted = true,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.Verified,
                contentDescription = null,
                tint = OffbeatGreen,
                modifier = Modifier.size(13.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = OffbeatGreen,
            )
        }
    }
}

/**
 * Circular avatar supporting local file path or staged content Uri, with #1DB954 / RGB flowing border ring
 * and a clean Spotify-style monogram fallback when no custom photo is selected.
 */
@Composable
fun ProfileAvatar(
    avatarPath: String?,
    displayName: String,
    isGuest: Boolean = false,
    pendingUri: Uri? = null,
    size: Dp = 40.dp,
    borderWidth: Dp = 1.8.dp,
    showRgbRing: Boolean = true,
    contentDescription: String = "Profile picture",
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val isLowEnd = LocalLowEndMode.current
    val targetPx = remember(size, density.density) {
        with(density) { (size + 12.dp).roundToPx().coerceAtLeast(48) }
    }

    val modelData: Any? = remember(pendingUri, avatarPath) {
        when {
            pendingUri != null -> pendingUri
            !avatarPath.isNullOrBlank() && File(avatarPath).exists() -> File(avatarPath)
            else -> null
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .then(
                if (showRgbRing) {
                    Modifier.rgbFlowGlow(
                        cornerRadius = size / 2f,
                        borderWidth = borderWidth,
                        glowAlpha = 0.85f,
                        auraAlpha = 0.24f,
                        isHighlighted = true,
                    )
                } else {
                    Modifier.border(borderWidth, OffbeatGreen, CircleShape)
                }
            )
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = if (isGuest) {
                        listOf(Color(0xFF284735), Color(0xFF1A2920))
                    } else {
                        listOf(Color(0xFF1DB954), Color(0xFF137C3A))
                    }
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (modelData != null) {
            val request = remember(context, modelData, targetPx, isLowEnd) {
                ImageRequest.Builder(context)
                    .data(modelData)
                    .size(targetPx, targetPx)
                    .crossfade(!isLowEnd)
                    .allowRgb565(isLowEnd)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            val initial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString()
            if (initial != null && !isGuest) {
                Text(
                    text = initial,
                    color = OffbeatBlack,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = (size.value * 0.42f).coerceIn(14f, 34f).sp,
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = contentDescription,
                    tint = if (isGuest) OffbeatGreen else OffbeatBlack,
                    modifier = Modifier.size(size * 0.54f),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileAccountSheet(
    profile: UserProfile,
    savedProfiles: List<UserProfile>,
    totalSongsCount: Int,
    playlistsCount: Int,
    likedCount: Int,
    isLowEndMode: Boolean,
    isStartupSoundEnabled: Boolean,
    glowModeLabel: String = "Flowing Rainbow RGB",
    onDismiss: () -> Unit,
    onPickAvatar: () -> Unit,
    onRemoveAvatar: () -> Unit,
    onUpdateProfileInfo: (displayName: String, bio: String) -> Unit,
    onOpenWrapped: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenGlowSettings: () -> Unit = {},
    onExportBackup: () -> Unit = {},
    onImportBackup: () -> Unit = {},
    onOpenSonicPassAuth: () -> Unit,
    onToggleLowEndMode: (Boolean) -> Unit,
    onToggleStartupSound: (Boolean) -> Unit,
    onReplayStartupSound: () -> Unit,
    onSwitchAccount: (targetProfile: UserProfile, password: String?) -> Unit,
    onLogoutToGuest: (resetGuestData: Boolean) -> Unit,
) {
    var isEditing by remember(profile.id) { mutableStateOf(false) }
    var draftName by remember(profile.id, profile.displayName) { mutableStateOf(profile.displayName) }
    var draftBio by remember(profile.id, profile.bio) { mutableStateOf(profile.bio) }
    var passwordPromptTarget by remember { mutableStateOf<UserProfile?>(null) }
    var showLogoutDialog by remember { mutableStateOf(false) }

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
            // Header row with editable avatar & Sonic Pass / Guest details
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(82.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    ProfileAvatar(
                        avatarPath = profile.avatarPath,
                        displayName = profile.displayName,
                        isGuest = profile.isGuest,
                        size = 76.dp,
                        borderWidth = 2.2.dp,
                        contentDescription = "${profile.displayName} avatar",
                        modifier = Modifier
                            .clickable { onPickAvatar() }
                            .testTag("profile_sheet_avatar"),
                    )
                    Surface(
                        color = OffbeatGreen,
                        shape = CircleShape,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(28.dp)
                            .clickable { onPickAvatar() }
                            .testTag("profile_edit_avatar_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = "Upload profile photo",
                                tint = OffbeatBlack,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = profile.displayName,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = OffbeatWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    if (profile.isGuest) {
                        Text(
                            text = "Guest Mode • Off-grid",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = OffbeatGreen,
                            maxLines = 1,
                        )
                    } else {
                        SonicPassBadge(text = "Sonic Pass • @${profile.username}")
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = profile.bio,
                        style = MaterialTheme.typography.bodySmall,
                        color = OffbeatGray,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(
                    onClick = { isEditing = !isEditing },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("profile_edit_toggle_button"),
                ) {
                    Icon(
                        imageVector = if (isEditing) Icons.Filled.Check else Icons.Filled.Edit,
                        contentDescription = if (isEditing) "Close edit" else "Edit profile",
                        tint = if (isEditing) OffbeatGreen else OffbeatWhite,
                    )
                }
            }

            if (profile.avatarPath != null) {
                Row(
                    modifier = Modifier.padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onPickAvatar,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text("Change Photo", color = OffbeatGreen, style = MaterialTheme.typography.labelMedium)
                    }
                    Text("•", color = OffbeatGray, modifier = Modifier.padding(horizontal = 4.dp))
                    TextButton(
                        onClick = onRemoveAvatar,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = null,
                            tint = OffbeatGray,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Remove", color = OffbeatGray, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            AnimatedVisibility(visible = isEditing) {
                Surface(
                    color = OffbeatElevated,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Edit Profile",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = OffbeatWhite,
                        )
                        OutlinedTextField(
                            value = draftName,
                            onValueChange = { draftName = it },
                            singleLine = true,
                            label = { Text("Display Name") },
                            colors = profileTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_edit_name_input"),
                        )
                        OutlinedTextField(
                            value = draftBio,
                            onValueChange = { draftBio = it },
                            maxLines = 2,
                            label = { Text("Bio / Status") },
                            colors = profileTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_edit_bio_input"),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(onClick = {
                                draftName = profile.displayName
                                draftBio = profile.bio
                                isEditing = false
                            }) {
                                Text("Cancel", color = OffbeatGray)
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    onUpdateProfileInfo(draftName, draftBio)
                                    isEditing = false
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = OffbeatGreen,
                                    contentColor = OffbeatBlack,
                                ),
                                shape = CircleShape,
                                modifier = Modifier.testTag("profile_save_info_button"),
                            ) {
                                Text("Save", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Guest upgrade / Sonic Pass prompt card
            if (profile.isGuest) {
                Spacer(modifier = Modifier.height(14.dp))
                val upgradeInteraction = remember { MutableInteractionSource() }
                Surface(
                    color = Color(0xFF153421),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .rgbFlowGlow(
                            cornerRadius = 14.dp,
                            borderWidth = 1.4.dp,
                            glowAlpha = 0.80f,
                            auraAlpha = 0.24f,
                            isHighlighted = true,
                        )
                        .clip(RoundedCornerShape(14.dp))
                        .flowWaveFeedback(upgradeInteraction, pressedScale = 0.97f)
                        .clickable(interactionSource = upgradeInteraction, indication = null) {
                            onDismiss()
                            onOpenSonicPassAuth()
                        }
                        .testTag("profile_upgrade_sonic_pass_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = null,
                            tint = OffbeatGreen,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Create or Sign In to Sonic Pass",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = OffbeatWhite,
                            )
                            Text(
                                text = "Transfer all Guest playlists, likes, PFP & Wrapped stats seamlessly",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFB3E6C4),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Library summary stats
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ProfileStatChip(
                    value = totalSongsCount.toString(),
                    label = "Songs",
                    modifier = Modifier.weight(1f),
                )
                ProfileStatChip(
                    value = playlistsCount.toString(),
                    label = "Playlists",
                    modifier = Modifier.weight(1f),
                )
                ProfileStatChip(
                    value = likedCount.toString(),
                    label = "Liked",
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Quick Wrapped shortcut card
            val wrappedInteraction = remember { MutableInteractionSource() }
            Surface(
                color = OffbeatElevated,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .flowWaveFeedback(wrappedInteraction, pressedScale = 0.97f)
                    .clickable(interactionSource = wrappedInteraction, indication = null) {
                        onDismiss()
                        onOpenWrapped()
                    }
                    .testTag("profile_open_wrapped_button"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = OffbeatGreen,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Offbeat Wrapped",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = OffbeatWhite,
                        )
                        Text(
                            text = "View your top tracks, artists, streak & story cards",
                            style = MaterialTheme.typography.bodySmall,
                            color = OffbeatGray,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // About Offbeat & Credits shortcut card
            val aboutInteraction = remember { MutableInteractionSource() }
            Surface(
                color = OffbeatElevated,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .flowWaveFeedback(aboutInteraction, pressedScale = 0.97f)
                    .clickable(interactionSource = aboutInteraction, indication = null) {
                        onDismiss()
                        onOpenAbout()
                    }
                    .testTag("profile_open_about_button"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = OffbeatGreen,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "About Offbeat & Credits",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = OffbeatWhite,
                        )
                        Text(
                            text = "App version, audio/lyrics sources & creator @sky_cool_guy",
                            style = MaterialTheme.typography.bodySmall,
                            color = OffbeatGray,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Glow & Lighting Customization shortcut
            val glowInteraction = remember { MutableInteractionSource() }
            Surface(
                color = OffbeatElevated,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .flowWaveFeedback(glowInteraction, pressedScale = 0.97f)
                    .clickable(interactionSource = glowInteraction, indication = null) {
                        onDismiss()
                        onOpenGlowSettings()
                    }
                    .testTag("profile_open_glow_button"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.ColorLens,
                        contentDescription = null,
                        tint = OffbeatGreen,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Glow & Lighting",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = OffbeatWhite,
                        )
                        Text(
                            text = glowModeLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = OffbeatGray,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Sonic Pass Export / Import Backup (.json)
            Surface(
                color = OffbeatElevated,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = "Sonic Pass Backup (.json)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = OffbeatWhite,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Export playlists, liked songs, followed artists & Wrapped stats or restore from JSON",
                        style = MaterialTheme.typography.bodySmall,
                        color = OffbeatGray,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onExportBackup,
                            shape = CircleShape,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = OffbeatWhite),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("profile_export_backup_button"),
                        ) {
                            Icon(Icons.Filled.Upload, contentDescription = null, tint = OffbeatGreen, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                        }
                        OutlinedButton(
                            onClick = onImportBackup,
                            shape = CircleShape,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = OffbeatWhite),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("profile_import_backup_button"),
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, tint = OffbeatGreen, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Startup Sound toggle + Replay
            Surface(
                color = OffbeatElevated,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Startup Sound",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = OffbeatWhite,
                        )
                        Text(
                            text = "Synthesized chime synced to logo assembly",
                            style = MaterialTheme.typography.bodySmall,
                            color = OffbeatGray,
                        )
                    }
                    IconButton(
                        onClick = onReplayStartupSound,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("profile_replay_chime_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VolumeUp,
                            contentDescription = "Replay startup sound",
                            tint = OffbeatGreen,
                        )
                    }
                    Switch(
                        checked = isStartupSoundEnabled,
                        onCheckedChange = onToggleStartupSound,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = OffbeatBlack,
                            checkedTrackColor = OffbeatGreen,
                            uncheckedThumbColor = OffbeatWhite,
                            uncheckedTrackColor = Color(0xFF3E3E3E),
                        ),
                        modifier = Modifier.testTag("profile_startup_sound_switch"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Low-End Performance Mode toggle
            Surface(
                color = OffbeatElevated,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleLowEndMode(!isLowEndMode) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Low-End Performance Mode",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = OffbeatWhite,
                        )
                        Text(
                            text = "Pause background float & heavy blur for smooth FPS",
                            style = MaterialTheme.typography.bodySmall,
                            color = OffbeatGray,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = isLowEndMode,
                        onCheckedChange = onToggleLowEndMode,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = OffbeatBlack,
                            checkedTrackColor = OffbeatGreen,
                            uncheckedThumbColor = OffbeatWhite,
                            uncheckedTrackColor = Color(0xFF3E3E3E),
                        ),
                        modifier = Modifier.testTag("profile_low_end_switch"),
                    )
                }
            }

            // Switch Local Sonic Pass / Guest Account Section
            val otherProfiles = savedProfiles.filter { it.id != profile.id }
            if (otherProfiles.isNotEmpty()) {
                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider(color = OffbeatDivider)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Switch Profile",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = OffbeatWhite,
                )
                Spacer(modifier = Modifier.height(8.dp))
                otherProfiles.forEach { other ->
                    Surface(
                        color = OffbeatElevated,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                if (other.isGuest) {
                                    onSwitchAccount(other, null)
                                    onDismiss()
                                } else {
                                    passwordPromptTarget = other
                                }
                            }
                            .testTag("switch_account_${other.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ProfileAvatar(
                                avatarPath = other.avatarPath,
                                displayName = other.displayName,
                                isGuest = other.isGuest,
                                size = 38.dp,
                                borderWidth = 1.4.dp,
                                showRgbRing = false,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = other.displayName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = OffbeatWhite,
                                )
                                Text(
                                    text = if (other.isGuest) "Guest Mode" else "Sonic Pass • @${other.username}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OffbeatGray,
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.SwapHoriz,
                                contentDescription = "Switch account",
                                tint = OffbeatGreen,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenSonicPassAuth()
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = OffbeatWhite),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("profile_add_account_button"),
                ) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (profile.isGuest) "Sonic Pass" else "Add / Sign In",
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                if (!profile.isGuest) {
                    Button(
                        onClick = { showLogoutDialog = true },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF2B2B2B),
                            contentColor = Color(0xFFFF7D7D),
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("profile_logout_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Log Out", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    passwordPromptTarget?.let { target ->
        var pwd by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { passwordPromptTarget = null },
            containerColor = OffbeatElevated,
            titleContentColor = OffbeatWhite,
            textContentColor = OffbeatGray,
            title = { Text("Unlock Sonic Pass") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter password for Sonic Pass @${target.username} to switch profiles.")
                    OutlinedTextField(
                        value = pwd,
                        onValueChange = { pwd = it },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        label = { Text("Password") },
                        colors = profileTextFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSwitchAccount(target, pwd)
                        passwordPromptTarget = null
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OffbeatGreen,
                        contentColor = OffbeatBlack,
                    ),
                ) {
                    Text("Switch", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { passwordPromptTarget = null }) {
                    Text("Cancel", color = OffbeatGray)
                }
            },
        )
    }

    if (showLogoutDialog) {
        var resetGuest by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = OffbeatElevated,
            titleContentColor = OffbeatWhite,
            textContentColor = OffbeatGray,
            title = { Text("Log out to Guest mode?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Your Sonic Pass (@${profile.username}) playlists, likes, PFP, and Wrapped stats remain saved safely on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OffbeatGray,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { resetGuest = !resetGuest }
                            .padding(vertical = 4.dp),
                    ) {
                        Checkbox(
                            checked = resetGuest,
                            onCheckedChange = { resetGuest = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = OffbeatGreen,
                                checkmarkColor = OffbeatBlack,
                                uncheckedColor = OffbeatGray,
                            ),
                        )
                        Text(
                            text = "Start Guest session fresh (clear Guest history)",
                            style = MaterialTheme.typography.bodySmall,
                            color = OffbeatWhite,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onDismiss()
                        onLogoutToGuest(resetGuest)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OffbeatGreen,
                        contentColor = OffbeatBlack,
                    ),
                    modifier = Modifier.testTag("confirm_logout_guest_button"),
                ) {
                    Text("Return to Guest", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Stay Signed In", color = OffbeatGray)
                }
            },
        )
    }
}

@Composable
private fun ProfileStatChip(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = OffbeatElevated,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = OffbeatGreen,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = OffbeatGray,
            )
        }
    }
}

@Composable
internal fun profileTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = OffbeatGreen,
    unfocusedBorderColor = Color(0xFF444444),
    focusedTextColor = OffbeatWhite,
    unfocusedTextColor = OffbeatWhite,
    focusedLabelColor = OffbeatGreen,
    unfocusedLabelColor = OffbeatGray,
    cursorColor = OffbeatGreen,
)
