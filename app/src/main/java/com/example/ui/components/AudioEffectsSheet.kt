package com.example.ui.components

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AudioEffectsConfig
import com.example.data.model.AudioEffectsUiState
import com.example.service.OffbeatAudioEngine
import com.example.ui.theme.OffbeatBlack
import com.example.ui.theme.OffbeatDivider
import com.example.ui.theme.OffbeatElevated
import com.example.ui.theme.OffbeatGray
import com.example.ui.theme.OffbeatGreen
import com.example.ui.theme.OffbeatSurface
import com.example.ui.theme.OffbeatWhite
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AudioEffectsSheet(
    uiState: AudioEffectsUiState,
    onConfigChanged: (AudioEffectsConfig) -> Unit,
    onSelectSleepMinutes: (Int) -> Unit,
    onSelectSleepEndOfTrack: () -> Unit,
    onCancelSleepTimer: () -> Unit,
    onVisualizerPermissionGranted: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) onVisualizerPermissionGranted()
    }

    fun currentConfig(): AudioEffectsConfig = AudioEffectsConfig(
        effectsEnabled = uiState.effectsEnabled,
        selectedPresetIndex = uiState.selectedPresetIndex,
        bandLevelsMb = uiState.bandLevelsMb,
        bassBoostStrength = uiState.bassBoostStrength,
        playbackSpeed = uiState.playbackSpeed,
        playbackPitch = uiState.playbackPitch,
        crossfadeSeconds = uiState.crossfadeSeconds,
    )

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
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Equalizer,
                        contentDescription = null,
                        tint = OffbeatGreen,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Sound, EQ & Sleep Timer",
                        style = MaterialTheme.typography.titleLarge,
                        color = OffbeatWhite,
                        fontWeight = FontWeight.Bold,
                    )
                }
                TextButton(
                    onClick = { onConfigChanged(AudioEffectsConfig()) },
                ) {
                    Text("Reset All", color = OffbeatGray)
                }
            }

            Spacer(Modifier.height(12.dp))

            // 1. Sleep Timer Section
            Surface(
                color = OffbeatElevated,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Nightlight,
                                contentDescription = null,
                                tint = OffbeatGreen,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Sleep Timer",
                                style = MaterialTheme.typography.titleSmall,
                                color = OffbeatWhite,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (uiState.sleepTimerLabel != "Off") {
                            Text(
                                text = uiState.sleepTimerLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = OffbeatGreen,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val timerOptions = listOf(0 to "Off", 15 to "15m", 30 to "30m", 45 to "45m", 60 to "60m")
                        timerOptions.forEach { (mins, label) ->
                            val selected = if (mins == 0) {
                                uiState.sleepTimerLabel == "Off"
                            } else {
                                !uiState.sleepTimerEndOfTrack && uiState.sleepTimerLabel != "Off" &&
                                    uiState.sleepTimerRemainingSec in ((mins - 1) * 60 + 1)..(mins * 60)
                            }
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    if (mins == 0) onCancelSleepTimer() else onSelectSleepMinutes(mins)
                                },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = OffbeatGreen,
                                    selectedLabelColor = OffbeatBlack,
                                    containerColor = OffbeatSurface,
                                    labelColor = OffbeatWhite,
                                ),
                                border = null,
                            )
                        }
                        FilterChip(
                            selected = uiState.sleepTimerEndOfTrack,
                            onClick = onSelectSleepEndOfTrack,
                            label = { Text("End of Track") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = OffbeatGreen,
                                selectedLabelColor = OffbeatBlack,
                                containerColor = OffbeatSurface,
                                labelColor = OffbeatWhite,
                            ),
                            border = null,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // 2. 5-Band Equalizer & Bass Boost
            Surface(
                color = OffbeatElevated,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "5-Band Equalizer & Bass Boost",
                                style = MaterialTheme.typography.titleSmall,
                                color = OffbeatWhite,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (uiState.equalizerSupported) "Studio DSP active on playback session" else "Hardware EQ unavailable on device",
                                style = MaterialTheme.typography.bodySmall,
                                color = OffbeatGray,
                            )
                        }
                        Switch(
                            checked = uiState.effectsEnabled,
                            onCheckedChange = { enabled ->
                                onConfigChanged(currentConfig().copy(effectsEnabled = enabled))
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = OffbeatBlack,
                                checkedTrackColor = OffbeatGreen,
                            ),
                            modifier = Modifier.testTag("eq_master_switch"),
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // EQ Presets Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OffbeatAudioEngine.EQ_PRESETS.forEachIndexed { index, preset ->
                            val selected = uiState.selectedPresetIndex == index
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onConfigChanged(
                                        currentConfig().copy(
                                            effectsEnabled = true,
                                            selectedPresetIndex = index,
                                            bandLevelsMb = preset.levelsMb,
                                            bassBoostStrength = preset.recommendedBass,
                                        )
                                    )
                                },
                                label = { Text(preset.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = OffbeatGreen,
                                    selectedLabelColor = OffbeatBlack,
                                    containerColor = OffbeatSurface,
                                    labelColor = OffbeatWhite,
                                ),
                                border = null,
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    val minMb = uiState.minBandLevelMb.toFloat()
                    val maxMb = uiState.maxBandLevelMb.toFloat().coerceAtLeast(minMb + 100f)

                    uiState.bandCenterFreqsHz.take(5).forEachIndexed { idx, freqHz ->
                        val bandLevel = uiState.bandLevelsMb.getOrElse(idx) { 0 }.toFloat()
                        val freqLabel = if (freqHz >= 1000) "${freqHz / 1000}kHz" else "${freqHz}Hz"
                        val dbLabel = "%+.1f dB".format(bandLevel / 100f)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = freqLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = OffbeatGray,
                                modifier = Modifier.width(54.dp),
                            )
                            Slider(
                                value = bandLevel.coerceIn(minMb, maxMb),
                                onValueChange = { nextVal ->
                                    val updatedBands = uiState.bandLevelsMb.toMutableList()
                                    while (updatedBands.size <= idx) updatedBands.add(0)
                                    updatedBands[idx] = nextVal.roundToInt()
                                    onConfigChanged(
                                        currentConfig().copy(
                                            effectsEnabled = true,
                                            selectedPresetIndex = -1,
                                            bandLevelsMb = updatedBands,
                                        )
                                    )
                                },
                                valueRange = minMb..maxMb,
                                colors = SliderDefaults.colors(
                                    thumbColor = OffbeatWhite,
                                    activeTrackColor = if (uiState.effectsEnabled) OffbeatGreen else OffbeatGray,
                                ),
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = dbLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = OffbeatWhite,
                                modifier = Modifier.width(58.dp),
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Bass Boost", style = MaterialTheme.typography.labelLarge, color = OffbeatWhite)
                        Text(
                            text = "${(uiState.bassBoostStrength / 10f).roundToInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = OffbeatGreen,
                        )
                    }
                    Slider(
                        value = uiState.bassBoostStrength.toFloat(),
                        onValueChange = { next ->
                            onConfigChanged(
                                currentConfig().copy(
                                    effectsEnabled = true,
                                    bassBoostStrength = next.roundToInt().coerceIn(0, 1000),
                                )
                            )
                        },
                        valueRange = 0f..1000f,
                        colors = SliderDefaults.colors(
                            thumbColor = OffbeatWhite,
                            activeTrackColor = if (uiState.effectsEnabled) OffbeatGreen else OffbeatGray,
                        ),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // 3. Playback Speed & Pitch
            Surface(
                color = OffbeatElevated,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Speed,
                                contentDescription = null,
                                tint = OffbeatGreen,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Speed & Pitch",
                                style = MaterialTheme.typography.titleSmall,
                                color = OffbeatWhite,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        TextButton(
                            onClick = {
                                onConfigChanged(
                                    currentConfig().copy(playbackSpeed = 1.0f, playbackPitch = 1.0f)
                                )
                            },
                        ) {
                            Text("1.0x Reset", color = OffbeatGreen)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val speedPresets = listOf(
                            Triple("Slowed 0.85x", 0.85f, 0.88f),
                            Triple("Normal 1.0x", 1.0f, 1.0f),
                            Triple("Sped Up 1.25x", 1.25f, 1.15f),
                        )
                        speedPresets.forEach { (label, sp, pt) ->
                            val selected = kotlin.math.abs(uiState.playbackSpeed - sp) < 0.02f &&
                                kotlin.math.abs(uiState.playbackPitch - pt) < 0.02f
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onConfigChanged(currentConfig().copy(playbackSpeed = sp, playbackPitch = pt))
                                },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = OffbeatGreen,
                                    selectedLabelColor = OffbeatBlack,
                                    containerColor = OffbeatSurface,
                                    labelColor = OffbeatWhite,
                                ),
                                border = null,
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Playback Speed", style = MaterialTheme.typography.bodySmall, color = OffbeatGray)
                        Text("%.2fx".format(uiState.playbackSpeed), style = MaterialTheme.typography.bodySmall, color = OffbeatWhite)
                    }
                    Slider(
                        value = uiState.playbackSpeed.coerceIn(0.75f, 1.50f),
                        onValueChange = { next ->
                            onConfigChanged(currentConfig().copy(playbackSpeed = (next * 20f).roundToInt() / 20f))
                        },
                        valueRange = 0.75f..1.50f,
                        colors = SliderDefaults.colors(thumbColor = OffbeatWhite, activeTrackColor = OffbeatGreen),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Pitch Shift", style = MaterialTheme.typography.bodySmall, color = OffbeatGray)
                        Text("%.2fx".format(uiState.playbackPitch), style = MaterialTheme.typography.bodySmall, color = OffbeatWhite)
                    }
                    Slider(
                        value = uiState.playbackPitch.coerceIn(0.75f, 1.50f),
                        onValueChange = { next ->
                            onConfigChanged(currentConfig().copy(playbackPitch = (next * 20f).roundToInt() / 20f))
                        },
                        valueRange = 0.75f..1.50f,
                        colors = SliderDefaults.colors(thumbColor = OffbeatWhite, activeTrackColor = OffbeatGreen),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // 4. Smooth Crossfade & Gapless + Live Visualizer
            Surface(
                color = OffbeatElevated,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Crossfade & Gapless", style = MaterialTheme.typography.titleSmall, color = OffbeatWhite, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (uiState.crossfadeSeconds == 0) "Gapless" else "${uiState.crossfadeSeconds}s blend",
                            style = MaterialTheme.typography.labelLarge,
                            color = OffbeatGreen,
                        )
                    }
                    Slider(
                        value = uiState.crossfadeSeconds.toFloat(),
                        onValueChange = { next ->
                            onConfigChanged(currentConfig().copy(crossfadeSeconds = next.roundToInt().coerceIn(0, 10)))
                        },
                        valueRange = 0f..10f,
                        steps = 9,
                        colors = SliderDefaults.colors(thumbColor = OffbeatWhite, activeTrackColor = OffbeatGreen),
                    )

                    HorizontalDivider(color = OffbeatDivider, modifier = Modifier.padding(vertical = 8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = OffbeatGreen, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Live Spectrum Visualizer", style = MaterialTheme.typography.labelLarge, color = OffbeatWhite)
                            }
                            Text(
                                text = if (uiState.hasHardwareVisualizer) {
                                    "Hardware FFT Audio Session Visualizer active"
                                } else {
                                    "Beat-synced spectrum active (optional Audio Session permission unlocks hardware FFT)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = OffbeatGray,
                            )
                        }
                        if (!uiState.hasHardwareVisualizer) {
                            Surface(
                                onClick = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                                color = OffbeatBlack,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, OffbeatGreen),
                            ) {
                                Text(
                                    text = "Unlock FFT",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = OffbeatGreen,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
