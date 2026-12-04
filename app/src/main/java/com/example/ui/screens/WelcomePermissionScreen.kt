package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.flowWaveFeedback
import com.example.ui.components.rgbFlowGlow
import com.example.ui.components.weightlessFloating
import com.example.ui.theme.OffbeatBlack
import com.example.ui.theme.OffbeatGray
import com.example.ui.theme.OffbeatGreen
import com.example.ui.theme.OffbeatWhite

@Composable
fun WelcomePermissionScreen(
    onRequestAudioPermission: () -> Unit,
    onPickMusicFolder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF103820),
                        OffbeatBlack,
                        OffbeatBlack,
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .weightlessFloating(
                        itemKey = "welcome_logo",
                        phaseIndex = 0,
                        bobAmplitudeDp = 3.2.dp,
                        driftAmplitudeDp = 1.8.dp,
                        tiltMaxDeg = 1.2f,
                        maxNudgeDp = 12.dp,
                    )
                    .rgbFlowGlow(
                        cornerRadius = 28.dp,
                        borderWidth = 2.2.dp,
                        glowAlpha = 0.90f,
                        auraAlpha = 0.34f,
                        isHighlighted = true,
                    ),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_offbeat_foreground),
                    contentDescription = "OffBeat Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(120.dp)
                        .clip(RoundedCornerShape(28.dp)),
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = stringResource(id = R.string.app_name),
                style = MaterialTheme.typography.displayLarge,
                color = OffbeatWhite,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(id = R.string.tagline),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                color = OffbeatGreen,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "OffBeat plays only the audio files stored locally on your device — MP3, FLAC, M4A, AAC, and WAV — with zero cloud tracking.",
                style = MaterialTheme.typography.bodyLarge,
                color = OffbeatGray,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(40.dp))

            val grantInteraction = remember { MutableInteractionSource() }
            Button(
                onClick = onRequestAudioPermission,
                interactionSource = grantInteraction,
                colors = ButtonDefaults.buttonColors(
                    containerColor = OffbeatGreen,
                    contentColor = OffbeatBlack,
                ),
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .rgbFlowGlow(
                        cornerRadius = 27.dp,
                        borderWidth = 1.8.dp,
                        glowAlpha = 0.88f,
                        auraAlpha = 0.30f,
                        phaseOffsetDeg = 90f,
                        isHighlighted = true,
                    )
                    .flowWaveFeedback(grantInteraction, waveColor = OffbeatWhite)
                    .testTag("grant_audio_permission_button"),
            ) {
                Icon(Icons.Filled.LibraryMusic, contentDescription = null)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(id = R.string.grant_audio_permission),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            val folderInteraction = remember { MutableInteractionSource() }
            OutlinedButton(
                onClick = onPickMusicFolder,
                interactionSource = folderInteraction,
                shape = CircleShape,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = OffbeatWhite),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .rgbFlowGlow(
                        cornerRadius = 26.dp,
                        borderWidth = 1.5.dp,
                        glowAlpha = 0.62f,
                        auraAlpha = 0.20f,
                        phaseOffsetDeg = 180f,
                    )
                    .flowWaveFeedback(folderInteraction)
                    .testTag("pick_music_folder_button"),
            ) {
                Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = OffbeatWhite)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(id = R.string.pick_music_folder),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}
