package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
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

private const val CREATOR_NAME = "sky_cool_guy"
private const val CREATOR_INSTAGRAM_HANDLE = "@sky_cool_guy"
private const val CREATOR_INSTAGRAM_URL = "https://www.instagram.com/sky_cool_guy/"

@Composable
fun AboutOffbeatScreen(
    isLowEndMode: Boolean,
    isSystemLowEnd: Boolean,
    bottomPadding: PaddingValues,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val appVersionInfo = remember(context) {
        val pkgInfo = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0)
        }.getOrNull()
        val versionName = pkgInfo?.versionName ?: BuildConfig.VERSION_NAME
        val versionCode = if (pkgInfo != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.versionCode.toLong()
            }
        } else {
            BuildConfig.VERSION_CODE.toLong()
        }
        versionName to versionCode
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF173624), OffbeatBlack, OffbeatBlack),
                    endY = 780f,
                )
            ),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
            contentPadding = PaddingValues(
                top = 8.dp,
                bottom = bottomPadding.calculateBottomPadding() + 28.dp,
            ),
        ) {
            item(key = "about_top_bar") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("about_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = OffbeatWhite,
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "About Offbeat",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = OffbeatWhite,
                    )
                }
            }

            // Hero Header Card
            item(key = "about_hero") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .weightlessFloating(
                                itemKey = "about_emblem",
                                phaseIndex = 1,
                                bobAmplitudeDp = 2.6.dp,
                                driftAmplitudeDp = 1.4.dp,
                                tiltMaxDeg = 1.0f,
                                maxNudgeDp = 10.dp,
                            )
                            .rgbFlowGlow(
                                cornerRadius = 26.dp,
                                borderWidth = 2.0.dp,
                                glowAlpha = 0.88f,
                                auraAlpha = 0.30f,
                                isHighlighted = true,
                            ),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_offbeat_foreground),
                            contentDescription = "Offbeat App Emblem",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(92.dp)
                                .clip(RoundedCornerShape(26.dp)),
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Offbeat",
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = OffbeatWhite,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(id = R.string.tagline),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                        color = OffbeatGreen,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            // Credits Section (Creator: sky_cool_guy / @sky_cool_guy)
            item(key = "about_credits") {
                Surface(
                    color = Color(0xFF162C1E),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .rgbFlowGlow(
                            cornerRadius = 18.dp,
                            borderWidth = 1.8.dp,
                            glowAlpha = 0.86f,
                            auraAlpha = 0.28f,
                            isHighlighted = true,
                        )
                        .testTag("about_credits_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = OffbeatGreen,
                                modifier = Modifier
                                    .size(20.dp)
                                    .weightlessFloating(
                                        itemKey = "credits_sparkle",
                                        phaseIndex = 2,
                                        bobAmplitudeDp = 1.8.dp,
                                        driftAmplitudeDp = 0.9.dp,
                                        maxNudgeDp = 6.dp,
                                    ),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "CREATOR & CREDITS",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = OffbeatGreen,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Created by $CREATOR_NAME",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = OffbeatWhite,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            color = OffbeatBlack.copy(alpha = 0.55f),
                            shape = CircleShape,
                        ) {
                            Text(
                                text = "Instagram • $CREATOR_INSTAGRAM_HANDLE",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = OffbeatGreen,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            val copyInteraction = remember { MutableInteractionSource() }
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(CREATOR_INSTAGRAM_HANDLE))
                                    onShowMessage("Copied $CREATOR_INSTAGRAM_HANDLE to clipboard")
                                },
                                interactionSource = copyInteraction,
                                shape = CircleShape,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = OffbeatWhite),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .flowWaveFeedback(copyInteraction)
                                    .testTag("about_copy_instagram_button"),
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Copy Handle", fontWeight = FontWeight.Bold, maxLines = 1)
                            }

                            val openIgInteraction = remember { MutableInteractionSource() }
                            Button(
                                onClick = {
                                    val opened = runCatching {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(CREATOR_INSTAGRAM_URL)).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        context.startActivity(intent)
                                    }.isSuccess
                                    if (!opened) {
                                        clipboard.setText(AnnotatedString(CREATOR_INSTAGRAM_HANDLE))
                                        onShowMessage("Instagram/browser unavailable — copied $CREATOR_INSTAGRAM_HANDLE")
                                    }
                                },
                                interactionSource = openIgInteraction,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = OffbeatGreen,
                                    contentColor = OffbeatBlack,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .flowWaveFeedback(openIgInteraction, waveColor = OffbeatWhite)
                                    .testTag("about_open_instagram_button"),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Instagram", fontWeight = FontWeight.ExtraBold, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // App Info Section
            item(key = "about_app_info") {
                Spacer(Modifier.height(10.dp))
                SectionLabel("APP INFO")
                Surface(
                    color = OffbeatSurface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        AboutKeyValueRow(
                            icon = Icons.Filled.Info,
                            label = "App Name",
                            value = "Offbeat",
                        )
                        HorizontalDivider(color = OffbeatDivider, modifier = Modifier.padding(vertical = 10.dp))
                        AboutKeyValueRow(
                            icon = Icons.Filled.GraphicEq,
                            label = "Tagline",
                            value = stringResource(id = R.string.tagline),
                        )
                        HorizontalDivider(color = OffbeatDivider, modifier = Modifier.padding(vertical = 10.dp))
                        AboutKeyValueRow(
                            icon = Icons.Filled.AudioFile,
                            label = "Version",
                            value = "${appVersionInfo.first} (Code ${appVersionInfo.second})",
                        )
                        HorizontalDivider(color = OffbeatDivider, modifier = Modifier.padding(vertical = 10.dp))
                        AboutKeyValueRow(
                            icon = Icons.Filled.Speed,
                            label = "Low-End Performance Mode",
                            value = when {
                                isLowEndMode && isSystemLowEnd -> "Active (Auto-detected + Enabled)"
                                isLowEndMode -> "Active (Manual Override)"
                                else -> "Off (Full Motion & RGB Glow)"
                            },
                            valueColor = if (isLowEndMode) OffbeatGreen else OffbeatWhite,
                        )
                    }
                }
            }

            // Audio & Lyrics Sources
            item(key = "about_sources") {
                Spacer(Modifier.height(18.dp))
                SectionLabel("AUDIO & LYRICS SOURCES")
                Surface(
                    color = OffbeatSurface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        SourceCreditRow(
                            icon = Icons.Filled.FolderOpen,
                            title = "Local MediaStore & Storage (SAF)",
                            detail = "Offline device audio scanning (MP3, FLAC, M4A, AAC, WAV) & embedded ID3 tags",
                        )
                        HorizontalDivider(color = OffbeatDivider, modifier = Modifier.padding(vertical = 10.dp))
                        SourceCreditRow(
                            icon = Icons.Filled.AudioFile,
                            title = "Free To Use Music",
                            detail = "Open-licensed offline demo & ambient catalog",
                        )
                        HorizontalDivider(color = OffbeatDivider, modifier = Modifier.padding(vertical = 10.dp))
                        SourceCreditRow(
                            icon = Icons.Filled.Radio,
                            title = "Radio Browser",
                            detail = "Community-maintained open internet radio directory",
                        )
                        HorizontalDivider(color = OffbeatDivider, modifier = Modifier.padding(vertical = 10.dp))
                        SourceCreditRow(
                            icon = Icons.Filled.Lyrics,
                            title = "LRCLIB (lrclib.net)",
                            detail = "Free & open synced LRC and plain lyrics lookup with local offline caching",
                        )
                    }
                }
            }

            // Licenses / Open Info
            item(key = "about_licenses") {
                Spacer(Modifier.height(18.dp))
                SectionLabel("LICENSES & OPEN INFO")
                Surface(
                    color = OffbeatElevated,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "100% Free, Offline-First Architecture",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = OffbeatWhite,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Offbeat runs locally with zero paid cloud servers, ads, or account tracking. Sonic Pass profiles, passwords (salted PBKDF2-HMAC-SHA256), playlists, avatars, cached lyrics, and Wrapped history stay stored privately on your device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = OffbeatGray,
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Built with open Android & Kotlin libraries: Jetpack Compose, Material 3, AndroidX Media3 (ExoPlayer), Room, DataStore, Navigation Compose, Coil, Palette, and Kotlinx Serialization.",
                            style = MaterialTheme.typography.bodySmall,
                            color = OffbeatGray,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
        color = OffbeatGray,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
    )
}

@Composable
private fun AboutKeyValueRow(
    icon: ImageVector,
    label: String,
    value: String,
    valueColor: Color = OffbeatWhite,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = OffbeatGreen,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = OffbeatGray,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = valueColor,
            )
        }
    }
}

@Composable
private fun SourceCreditRow(
    icon: ImageVector,
    title: String,
    detail: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = OffbeatGreen,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = OffbeatWhite,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = OffbeatGray,
            )
        }
    }
}
