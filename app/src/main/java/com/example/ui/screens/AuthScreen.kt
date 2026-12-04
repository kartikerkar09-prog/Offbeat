package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.preferences.UserProfile
import com.example.ui.components.CropShape
import com.example.ui.components.ImageCropperDialog
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.SonicPassBadge
import com.example.ui.components.flowWaveFeedback
import com.example.ui.components.profileTextFieldColors
import com.example.ui.components.rgbFlowGlow
import com.example.ui.components.weightlessFloating
import com.example.ui.theme.OffbeatBlack
import com.example.ui.theme.OffbeatElevated
import com.example.ui.theme.OffbeatGray
import com.example.ui.theme.OffbeatGreen
import com.example.ui.theme.OffbeatSurface
import com.example.ui.theme.OffbeatWhite

private enum class AuthTab(val label: String) {
    CREATE("Create Sonic Pass"),
    SIGN_IN("Sign In"),
}

@Composable
fun AuthScreen(
    isCurrentlyGuest: Boolean,
    guestAvatarPath: String?,
    savedProfiles: List<UserProfile>,
    authError: String?,
    onClearError: () -> Unit,
    onCreateSonicPass: (
        displayName: String,
        handle: String,
        password: String,
        preCroppedAvatarPath: String?,
        transferGuestData: Boolean,
    ) -> Unit,
    onSignInSonicPass: (
        handle: String,
        password: String,
        transferGuestData: Boolean,
    ) -> Unit,
    onBackToApp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBackToApp() }

    val nonGuestAccounts = remember(savedProfiles) { savedProfiles.filter { !it.isGuest } }
    var selectedTab by rememberSaveable {
        mutableStateOf(if (nonGuestAccounts.isNotEmpty()) AuthTab.SIGN_IN else AuthTab.CREATE)
    }

    var displayName by rememberSaveable { mutableStateOf("") }
    var handleInput by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var transferGuestData by rememberSaveable { mutableStateOf(isCurrentlyGuest) }
    var croppedAvatarPath by rememberSaveable { mutableStateOf<String?>(null) }
    var cropperSourceUri by remember { mutableStateOf<Uri?>(null) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                cropperSourceUri = uri
            }
        },
    )

    val submitAction = {
        val shouldTransfer = isCurrentlyGuest && transferGuestData
        if (selectedTab == AuthTab.CREATE) {
            onCreateSonicPass(displayName, handleInput, password, croppedAvatarPath, shouldTransfer)
        } else {
            onSignInSonicPass(handleInput, password, shouldTransfer)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF103820), OffbeatBlack, OffbeatBlack),
                    endY = 920f,
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = onBackToApp,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("auth_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Offbeat",
                        tint = OffbeatWhite,
                    )
                }
                SonicPassBadge(text = "SONIC PASS")
                Spacer(Modifier.width(48.dp))
            }

            Spacer(modifier = Modifier.height(6.dp))

            Box(
                modifier = Modifier
                    .weightlessFloating(
                        itemKey = "auth_logo",
                        phaseIndex = 0,
                        bobAmplitudeDp = 2.4.dp,
                        driftAmplitudeDp = 1.2.dp,
                        tiltMaxDeg = 1.0f,
                        maxNudgeDp = 10.dp,
                    )
                    .rgbFlowGlow(
                        cornerRadius = 20.dp,
                        borderWidth = 1.8.dp,
                        glowAlpha = 0.84f,
                        auraAlpha = 0.28f,
                        isHighlighted = true,
                    ),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_offbeat_foreground),
                    contentDescription = "Offbeat Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(68.dp)
                        .clip(RoundedCornerShape(20.dp)),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Offbeat Sonic Pass",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = OffbeatWhite,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Save playlists, likes, custom avatar & Wrapped stats locally across your Sonic Pass profiles",
                style = MaterialTheme.typography.bodySmall,
                color = OffbeatGray,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Spotify-dark Auth Card
            Surface(
                color = OffbeatSurface,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .rgbFlowGlow(
                        cornerRadius = 18.dp,
                        borderWidth = 1.2.dp,
                        glowAlpha = 0.45f,
                        auraAlpha = 0.14f,
                    ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Mode toggle pills: Create Sonic Pass | Sign In
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(OffbeatElevated)
                            .padding(4.dp),
                    ) {
                        AuthTab.entries.forEach { tab ->
                            val selected = tab == selectedTab
                            Surface(
                                color = if (selected) OffbeatGreen else Color.Transparent,
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .clickable {
                                        selectedTab = tab
                                        onClearError()
                                    }
                                    .testTag("auth_tab_${tab.name.lowercase()}"),
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) OffbeatBlack else OffbeatWhite,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 10.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Custom Profile Picture upload slot during Create Sonic Pass
                    AnimatedVisibility(visible = selectedTab == AuthTab.CREATE) {
                        val previewAvatarPath = croppedAvatarPath ?: if (isCurrentlyGuest && transferGuestData) {
                            guestAvatarPath
                        } else null

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(bottom = 12.dp),
                        ) {
                            Box(
                                modifier = Modifier.size(82.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                ProfileAvatar(
                                    avatarPath = previewAvatarPath,
                                    displayName = displayName.ifBlank { "S" },
                                    size = 76.dp,
                                    borderWidth = 2.dp,
                                    contentDescription = "Choose profile photo",
                                    modifier = Modifier
                                        .clickable {
                                            avatarPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }
                                        .testTag("auth_pick_avatar_button"),
                                )
                                Surface(
                                    color = OffbeatGreen,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(28.dp)
                                        .clickable {
                                            avatarPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.CameraAlt,
                                            contentDescription = "Upload photo",
                                            tint = OffbeatBlack,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = when {
                                    croppedAvatarPath != null -> "Cropped photo ready — tap to change"
                                    previewAvatarPath != null -> "Using Guest photo (tap to change)"
                                    else -> "Tap to add & crop profile picture (optional)"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = OffbeatGray,
                            )
                        }
                    }

                    // Saved Sonic Pass quick selector on Sign In tab
                    if (selectedTab == AuthTab.SIGN_IN && nonGuestAccounts.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                        ) {
                            Text(
                                text = "Saved Sonic Passes on device",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = OffbeatGray,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(vertical = 2.dp),
                            ) {
                                items(nonGuestAccounts, key = { it.id }) { saved ->
                                    Surface(
                                        color = OffbeatElevated,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable {
                                                onClearError()
                                                handleInput = saved.username
                                            }
                                            .testTag("auth_saved_chip_${saved.id}"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            ProfileAvatar(
                                                avatarPath = saved.avatarPath,
                                                displayName = saved.displayName,
                                                isGuest = false,
                                                size = 26.dp,
                                                borderWidth = 1.dp,
                                                showRgbRing = false,
                                            )
                                            Spacer(Modifier.width(7.dp))
                                            Text(
                                                text = "${saved.displayName} (@${saved.username})",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = OffbeatWhite,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (selectedTab == AuthTab.CREATE) {
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = {
                                displayName = it
                                onClearError()
                            },
                            singleLine = true,
                            label = { Text("Display Name") },
                            leadingIcon = {
                                Icon(Icons.Filled.Person, contentDescription = null, tint = OffbeatGray)
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            colors = profileTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_display_name_input"),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    OutlinedTextField(
                        value = handleInput,
                        onValueChange = {
                            handleInput = it
                            onClearError()
                        },
                        singleLine = true,
                        label = { Text("@handle or Email") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        colors = profileTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_username_input"),
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            onClearError()
                        },
                        singleLine = true,
                        label = { Text("Password") },
                        leadingIcon = {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = OffbeatGray)
                        },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showPassword) "Hide password" else "Show password",
                                    tint = OffbeatGray,
                                )
                            }
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { submitAction() }),
                        colors = profileTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_password_input"),
                    )

                    // Guest -> Sonic Pass Data Transfer Option (enabled by default when in Guest mode)
                    if (isCurrentlyGuest) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            color = OffbeatElevated,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { transferGuestData = !transferGuestData },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SwapHoriz,
                                    contentDescription = null,
                                    tint = OffbeatGreen,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Transfer Guest Data to Sonic Pass",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = OffbeatWhite,
                                    )
                                    Text(
                                        text = "Carries over playlists, liked songs, PFP, preferences & Wrapped stats",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OffbeatGray,
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Switch(
                                    checked = transferGuestData,
                                    onCheckedChange = { transferGuestData = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = OffbeatBlack,
                                        checkedTrackColor = OffbeatGreen,
                                        uncheckedThumbColor = OffbeatWhite,
                                        uncheckedTrackColor = Color(0xFF3E3E3E),
                                    ),
                                    modifier = Modifier.testTag("auth_transfer_guest_switch"),
                                )
                            }
                        }
                    }

                    if (!authError.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            color = Color(0xFF3E1919),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = authError,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = Color(0xFFFF8F8F),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    val submitInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = submitAction,
                        interactionSource = submitInteraction,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OffbeatGreen,
                            contentColor = OffbeatBlack,
                        ),
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .flowWaveFeedback(submitInteraction, waveColor = OffbeatWhite)
                            .testTag("auth_submit_button"),
                    ) {
                        Text(
                            text = if (selectedTab == AuthTab.CREATE) "Create Sonic Pass" else "Sign In to Sonic Pass",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val backInteraction = remember { MutableInteractionSource() }
            OutlinedButton(
                onClick = onBackToApp,
                interactionSource = backInteraction,
                shape = CircleShape,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = OffbeatWhite),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .flowWaveFeedback(backInteraction)
                    .testTag("auth_guest_button"),
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = OffbeatGreen)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isCurrentlyGuest) "Keep Listening as Guest" else "Back to Player",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }

    val uriToCrop = cropperSourceUri
    if (uriToCrop != null) {
        ImageCropperDialog(
            sourceUri = uriToCrop,
            cropShape = CropShape.CIRCLE,
            outputDirName = "avatars",
            title = "Crop Profile Photo",
            onDismiss = { cropperSourceUri = null },
            onCroppedFileSaved = { savedPath ->
                croppedAvatarPath = savedPath
                cropperSourceUri = null
            },
        )
    }
}
