package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ArtistProfileInfo
import com.example.ui.theme.OffbeatBlack
import com.example.ui.theme.OffbeatDivider
import com.example.ui.theme.OffbeatElevated
import com.example.ui.theme.OffbeatGray
import com.example.ui.theme.OffbeatGreen
import com.example.ui.theme.OffbeatSurface
import com.example.ui.theme.OffbeatWhite
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutArtistCard(
    profile: ArtistProfileInfo?,
    isLoading: Boolean,
    onToggleFollow: () -> Unit,
    onOpenArtistDetail: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var expanded by remember(profile?.name) { mutableStateOf(false) }

    Surface(
        color = OffbeatElevated,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onOpenArtistDetail != null) {
                    Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onOpenArtistDetail() }
                } else {
                    Modifier
                }
            )
            .testTag("about_artist_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "About the artist",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = OffbeatWhite,
                )
                if (profile != null) {
                    Surface(
                        color = Color(0xFF132E1D),
                        shape = CircleShape,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = null,
                                tint = OffbeatGreen,
                                modifier = Modifier.size(12.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = profile.sourceLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = OffbeatGreen,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            if (isLoading && profile == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(
                        color = OffbeatGreen,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "Loading artist biography & metadata...",
                        style = MaterialTheme.typography.bodySmall,
                        color = OffbeatGray,
                    )
                }
            } else if (profile != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .rgbFlowGlow(
                                cornerRadius = 31.dp,
                                borderWidth = 1.6.dp,
                                glowAlpha = 0.72f,
                                auraAlpha = 0.20f,
                                isHighlighted = profile.isFollowed,
                            ),
                    ) {
                        AlbumArtImage(
                            artworkPath = profile.imageUrl,
                            contentDescription = "${profile.name} portrait",
                            modifier = Modifier.size(62.dp),
                            cornerRadius = 31.dp,
                            decodeSizeDp = 72.dp,
                        )
                    }

                    Spacer(Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile.name,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = OffbeatWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val followersText = remember(profile.followersCount) {
                            if (profile.followersCount > 0) {
                                "${NumberFormat.getIntegerInstance(Locale.US).format(profile.followersCount)} followers"
                            } else {
                                profile.genre
                            }
                        }
                        Text(
                            text = followersText,
                            style = MaterialTheme.typography.bodySmall,
                            color = OffbeatGray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(Modifier.width(8.dp))

                    ArtistFollowPillButton(
                        isFollowed = profile.isFollowed,
                        onClick = onToggleFollow,
                        testTagName = "artist_follow_button",
                    )
                }

                Spacer(Modifier.height(12.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ArtistMetaChip(label = profile.genre)
                    ArtistMetaChip(label = profile.origin)
                    ArtistMetaChip(label = profile.activeYears)
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = profile.bio,
                    style = MaterialTheme.typography.bodyMedium,
                    color = OffbeatWhite.copy(alpha = 0.90f),
                    maxLines = if (expanded) 12 else 4,
                    overflow = TextOverflow.Ellipsis,
                )

                if (profile.bio.length > 160 || onOpenArtistDetail != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (profile.bio.length > 160) {
                            TextButton(
                                onClick = { expanded = !expanded },
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = if (expanded) "Show less" else "Read full bio",
                                    color = OffbeatGreen,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        } else {
                            Spacer(Modifier.width(1.dp))
                        }

                        if (onOpenArtistDetail != null) {
                            TextButton(
                                onClick = onOpenArtistDetail,
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = "Artist Profile",
                                    color = OffbeatGray,
                                    fontWeight = FontWeight.SemiBold,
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
fun ArtistFollowPillButton(
    isFollowed: Boolean,
    onClick: () -> Unit,
    testTagName: String = "artist_follow_button",
    modifier: Modifier = Modifier,
) {
    if (isFollowed) {
        OutlinedButton(
            onClick = onClick,
            shape = CircleShape,
            border = BorderStroke(1.dp, OffbeatGreen),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = OffbeatGreen.copy(alpha = 0.14f),
                contentColor = OffbeatGreen,
            ),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
            modifier = modifier
                .height(36.dp)
                .testTag(testTagName),
        ) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text("Following", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
        }
    } else {
        Button(
            onClick = onClick,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = OffbeatGreen,
                contentColor = OffbeatBlack,
            ),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
            modifier = modifier
                .height(36.dp)
                .testTag(testTagName),
        ) {
            Icon(
                imageVector = Icons.Filled.PersonAdd,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text("Follow", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold))
        }
    }
}

@Composable
private fun ArtistMetaChip(label: String) {
    if (label.isBlank()) return
    Surface(
        color = OffbeatSurface,
        shape = CircleShape,
        border = BorderStroke(1.dp, OffbeatDivider),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = OffbeatGray,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ArtistDetailModalSheet(
    artistName: String,
    profile: ArtistProfileInfo?,
    isLoading: Boolean,
    onToggleFollow: () -> Unit,
    onOpenArtistDiscography: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .rgbFlowGlow(
                            cornerRadius = 42.dp,
                            borderWidth = 2.dp,
                            glowAlpha = 0.85f,
                            auraAlpha = 0.25f,
                            isHighlighted = true,
                        ),
                ) {
                    AlbumArtImage(
                        artworkPath = profile?.imageUrl,
                        contentDescription = "$artistName photo",
                        modifier = Modifier.size(84.dp),
                        cornerRadius = 42.dp,
                        decodeSizeDp = 96.dp,
                    )
                }

                Spacer(Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = null,
                            tint = OffbeatGreen,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = profile?.sourceLabel ?: "Offbeat Artist",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = OffbeatGreen,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = profile?.name ?: artistName,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = OffbeatWhite,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            if (isLoading && profile == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(
                        color = OffbeatGreen,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "Fetching bio & artist facts...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OffbeatGray,
                    )
                }
            } else if (profile != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (profile.followersCount > 0) {
                        Text(
                            text = "${NumberFormat.getIntegerInstance(Locale.US).format(profile.followersCount)} listeners",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = OffbeatGray,
                        )
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }
                    ArtistFollowPillButton(
                        isFollowed = profile.isFollowed,
                        onClick = onToggleFollow,
                        testTagName = "artist_modal_follow_button",
                    )
                }

                Spacer(Modifier.height(12.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ArtistMetaChip(label = profile.genre)
                    ArtistMetaChip(label = profile.origin)
                    ArtistMetaChip(label = profile.activeYears)
                }

                Spacer(Modifier.height(14.dp))

                Surface(
                    color = OffbeatElevated,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = profile.bio,
                        style = MaterialTheme.typography.bodyMedium,
                        color = OffbeatWhite.copy(alpha = 0.92f),
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }

            if (onOpenArtistDiscography != null) {
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        onDismiss()
                        onOpenArtistDiscography()
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OffbeatGreen,
                        contentColor = OffbeatBlack,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("artist_modal_open_discography"),
                ) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("View Tracks in Library", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}
