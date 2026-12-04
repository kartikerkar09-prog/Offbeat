package com.example.ui.components

import android.graphics.Color as AndroidColor
import android.graphics.ComposeShader
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.SweepGradient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.GlowColorHelpers
import com.example.data.model.GlowConfig
import com.example.data.model.GlowMode
import com.example.ui.theme.OffbeatBlack
import com.example.ui.theme.OffbeatDivider
import com.example.ui.theme.OffbeatElevated
import com.example.ui.theme.OffbeatError
import com.example.ui.theme.OffbeatGray
import com.example.ui.theme.OffbeatGreen
import com.example.ui.theme.OffbeatSurface
import com.example.ui.theme.OffbeatWhite
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GlowPickerSheet(
    glowConfig: GlowConfig,
    coverPrimaryColor: Color,
    coverSecondaryColor: Color,
    onGlowConfigChanged: (GlowConfig) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var editingSecondary by remember { mutableStateOf(false) }

    val activeArgb = if (editingSecondary && glowConfig.dualTone) {
        glowConfig.secondaryColorArgb
    } else {
        glowConfig.primaryColorArgb
    }

    val initialHsv = remember(activeArgb) {
        FloatArray(3).also { AndroidColor.colorToHSV(activeArgb, it) }
    }
    var hue by remember(activeArgb) { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember(activeArgb) { mutableFloatStateOf(initialHsv[1]) }
    var value by remember(activeArgb) { mutableFloatStateOf(initialHsv[2].coerceIn(0.25f, 1f)) }
    var hexInput by remember(activeArgb) { mutableStateOf(GlowColorHelpers.formatHexRgb(activeArgb)) }
    var hexError by remember { mutableStateOf<String?>(null) }

    fun emitUpdatedColor(newHue: Float, newSat: Float, newValue: Float) {
        val clampedVal = newValue.coerceIn(0.25f, 1f)
        val clampedSat = newSat.coerceIn(0f, 1f)
        val wrappedHue = ((newHue % 360f) + 360f) % 360f
        hue = wrappedHue
        sat = clampedSat
        value = clampedVal
        val argb = AndroidColor.HSVToColor(floatArrayOf(wrappedHue, clampedSat, clampedVal))
        hexInput = GlowColorHelpers.formatHexRgb(argb)
        hexError = null
        val updated = if (editingSecondary && glowConfig.dualTone) {
            glowConfig.copy(mode = GlowMode.CUSTOM_COLOR, secondaryColorArgb = argb)
        } else {
            glowConfig.copy(mode = GlowMode.CUSTOM_COLOR, primaryColorArgb = argb)
        }
        onGlowConfigChanged(updated)
    }

    fun applyRawArgb(argb: Int) {
        val hsv = FloatArray(3).also { AndroidColor.colorToHSV(argb, it) }
        hue = hsv[0]
        sat = hsv[1]
        value = hsv[2].coerceIn(0.25f, 1f)
        hexInput = GlowColorHelpers.formatHexRgb(argb)
        hexError = null
        val updated = if (editingSecondary && glowConfig.dualTone) {
            glowConfig.copy(mode = GlowMode.CUSTOM_COLOR, secondaryColorArgb = argb)
        } else {
            glowConfig.copy(mode = GlowMode.CUSTOM_COLOR, primaryColorArgb = argb)
        }
        onGlowConfigChanged(updated)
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = OffbeatGreen,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Glow & Lighting",
                        style = MaterialTheme.typography.titleLarge,
                        color = OffbeatWhite,
                        fontWeight = FontWeight.Bold,
                    )
                }
                TextButton(
                    onClick = {
                        onGlowConfigChanged(GlowConfig())
                        editingSecondary = false
                    },
                ) {
                    Text("Reset", color = OffbeatGray)
                }
            }

            Spacer(Modifier.height(12.dp))

            // Real-time glowing preview stage
            ProvideFloatingEnvironment(
                isLowEndMode = false,
                glowConfig = glowConfig,
                coverPrimaryColor = coverPrimaryColor,
                coverSecondaryColor = coverSecondaryColor,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(OffbeatBlack)
                        .padding(14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .rgbFlowGlow(
                                    cornerRadius = 31.dp,
                                    borderWidth = 2.6.dp,
                                    glowAlpha = 0.94f,
                                    auraAlpha = 0.40f,
                                    isHighlighted = true,
                                )
                                .clip(CircleShape)
                                .background(OffbeatElevated),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Palette,
                                contentDescription = "Live glow preview",
                                tint = OffbeatWhite,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = glowConfig.mode.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = OffbeatWhite,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = glowConfig.mode.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = OffbeatGray,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = "Lighting Mode",
                style = MaterialTheme.typography.labelLarge,
                color = OffbeatGray,
            )
            Spacer(Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GlowMode.entries.forEach { mode ->
                    val selected = glowConfig.mode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { onGlowConfigChanged(glowConfig.copy(mode = mode)) },
                        label = {
                            Text(
                                text = when (mode) {
                                    GlowMode.RAINBOW_RGB -> "Rainbow RGB"
                                    GlowMode.MATCH_COVER -> "Match Cover Art"
                                    GlowMode.CUSTOM_COLOR -> "Custom Color"
                                    GlowMode.OFF -> "Off"
                                },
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
                        modifier = Modifier.testTag("glow_mode_${mode.name}"),
                    )
                }
            }

            if (glowConfig.mode == GlowMode.CUSTOM_COLOR) {
                Spacer(Modifier.height(16.dp))

                // Dual-Tone Toggle + Primary/Secondary selector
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
                                    text = "Dual-Tone Flowing Gradient",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = OffbeatWhite,
                                )
                                Text(
                                    text = "Blend two custom shades around cards & vinyl",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OffbeatGray,
                                )
                            }
                            Switch(
                                checked = glowConfig.dualTone,
                                onCheckedChange = { enabled ->
                                    if (!enabled) editingSecondary = false
                                    onGlowConfigChanged(glowConfig.copy(dualTone = enabled))
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = OffbeatBlack,
                                    checkedTrackColor = OffbeatGreen,
                                ),
                            )
                        }

                        if (glowConfig.dualTone) {
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                DualToneSlotButton(
                                    label = "Color 1",
                                    color = Color(glowConfig.primaryColorArgb),
                                    selected = !editingSecondary,
                                    onClick = { editingSecondary = false },
                                    modifier = Modifier.weight(1f),
                                )
                                DualToneSlotButton(
                                    label = "Color 2",
                                    color = Color(glowConfig.secondaryColorArgb),
                                    selected = editingSecondary,
                                    onClick = { editingSecondary = true },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Interactive Hue / Saturation Color Wheel
                Text(
                    text = if (editingSecondary && glowConfig.dualTone) "Pick Secondary Hue & Saturation" else "Pick Hue & Saturation",
                    style = MaterialTheme.typography.labelLarge,
                    color = OffbeatGray,
                )
                Spacer(Modifier.height(10.dp))

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    HueSaturationColorWheel(
                        hue = hue,
                        saturation = sat,
                        brightness = value,
                        onColorChanged = { newHue, newSat ->
                            emitUpdatedColor(newHue, newSat, value)
                        },
                        modifier = Modifier
                            .size(210.dp)
                            .testTag("glow_color_wheel"),
                    )
                }

                Spacer(Modifier.height(14.dp))

                // Saturation & Brightness sliders
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Saturation", style = MaterialTheme.typography.bodySmall, color = OffbeatGray)
                    Text("${(sat * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = OffbeatWhite)
                }
                Slider(
                    value = sat,
                    onValueChange = { emitUpdatedColor(hue, it, value) },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = OffbeatWhite,
                        activeTrackColor = Color(activeArgb),
                    ),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Brightness", style = MaterialTheme.typography.bodySmall, color = OffbeatGray)
                    Text("${(value * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = OffbeatWhite)
                }
                Slider(
                    value = value,
                    onValueChange = { emitUpdatedColor(hue, sat, it) },
                    valueRange = 0.25f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = OffbeatWhite,
                        activeTrackColor = Color(activeArgb),
                    ),
                )

                Spacer(Modifier.height(10.dp))

                // Preset Swatches
                Text(
                    text = "Quick Presets",
                    style = MaterialTheme.typography.labelLarge,
                    color = OffbeatGray,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    GlowColorHelpers.PRESET_SWATCHES.forEach { swatch ->
                        val isMatch = (activeArgb and 0x00FFFFFF) == (swatch.argb and 0x00FFFFFF)
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color(swatch.argb))
                                .border(
                                    width = if (isMatch) 2.5.dp else 1.dp,
                                    color = if (isMatch) OffbeatWhite else OffbeatDivider,
                                    shape = CircleShape,
                                )
                                .clickable { applyRawArgb(swatch.argb) }
                                .testTag("glow_swatch_${swatch.name}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isMatch) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = swatch.name,
                                    tint = if (swatch.argb == 0xFFF8F9FA.toInt()) OffbeatBlack else OffbeatWhite,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Hex input (#RRGGBB)
                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { typed ->
                        val clean = typed.take(7)
                        hexInput = clean
                        val parsed = GlowColorHelpers.parseHexRgb(clean)
                        if (parsed != null) {
                            hexError = null
                            val hsv = FloatArray(3).also { AndroidColor.colorToHSV(parsed, it) }
                            hue = hsv[0]
                            sat = hsv[1]
                            value = hsv[2].coerceIn(0.25f, 1f)
                            val updated = if (editingSecondary && glowConfig.dualTone) {
                                glowConfig.copy(mode = GlowMode.CUSTOM_COLOR, secondaryColorArgb = parsed)
                            } else {
                                glowConfig.copy(mode = GlowMode.CUSTOM_COLOR, primaryColorArgb = parsed)
                            }
                            onGlowConfigChanged(updated)
                        } else if (clean.length >= 6) {
                            hexError = "Enter valid #RRGGBB hex color"
                        }
                    },
                    label = { Text("Hex Color (#RRGGBB)") },
                    singleLine = true,
                    isError = hexError != null,
                    supportingText = hexError?.let { msg -> { Text(msg, color = OffbeatError) } },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color(activeArgb))
                                .border(1.dp, OffbeatWhite.copy(alpha = 0.5f), CircleShape),
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = OffbeatGreen,
                        unfocusedBorderColor = OffbeatDivider,
                        focusedTextColor = OffbeatWhite,
                        unfocusedTextColor = OffbeatWhite,
                        focusedLabelColor = OffbeatGreen,
                        unfocusedLabelColor = OffbeatGray,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("glow_hex_input"),
                )
            }

            Spacer(Modifier.height(18.dp))

            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = OffbeatGreen,
                    contentColor = OffbeatBlack,
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("glow_picker_done_button"),
            ) {
                Text("Done", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun DualToneSlotButton(
    label: String,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        color = if (selected) OffbeatBlack else OffbeatSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) OffbeatGreen else OffbeatDivider,
        ),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(1.dp, OffbeatWhite.copy(alpha = 0.5f), CircleShape),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = OffbeatWhite,
            )
        }
    }
}

@Composable
private fun HueSaturationColorWheel(
    hue: Float,
    saturation: Float,
    brightness: Float,
    onColorChanged: (hue: Float, saturation: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val wheelPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    val dimPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    var cachedRadius by remember { mutableFloatStateOf(-1f) }

    fun updateFromPoint(pt: Offset, w: Float, h: Float) {
        val cx = w / 2f
        val cy = h / 2f
        val maxR = (minOf(w, h) / 2f).coerceAtLeast(1f)
        val dx = pt.x - cx
        val dy = pt.y - cy
        val dist = hypot(dx, dy).coerceAtMost(maxR)
        val angleDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
        val resolvedHue = ((angleDeg % 360f) + 360f) % 360f
        val resolvedSat = (dist / maxR).coerceIn(0f, 1f)
        onColorChanged(resolvedHue, resolvedSat)
    }

    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    updateFromPoint(offset, size.width.toFloat(), size.height.toFloat())
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    updateFromPoint(change.position, size.width.toFloat(), size.height.toFloat())
                }
            },
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = (size.minDimension / 2f) - 4.dp.toPx()
        if (radius <= 2f) return@Canvas

        if (cachedRadius != radius) {
            cachedRadius = radius
            val sweepColors = intArrayOf(
                AndroidColor.RED,
                AndroidColor.YELLOW,
                AndroidColor.GREEN,
                AndroidColor.CYAN,
                AndroidColor.BLUE,
                AndroidColor.MAGENTA,
                AndroidColor.RED,
            )
            val sweep = SweepGradient(cx, cy, sweepColors, null)
            val radial = RadialGradient(
                cx,
                cy,
                radius,
                AndroidColor.WHITE,
                0x00FFFFFF,
                Shader.TileMode.CLAMP,
            )
            wheelPaint.shader = ComposeShader(sweep, radial, PorterDuff.Mode.SRC_OVER)
        }

        drawIntoCanvas { canvas ->
            canvas.nativeCanvas.drawCircle(cx, cy, radius, wheelPaint)
            val darkAlpha = ((1f - brightness.coerceIn(0.25f, 1f)) * 220f).toInt().coerceIn(0, 200)
            if (darkAlpha > 0) {
                dimPaint.color = AndroidColor.argb(darkAlpha, 0, 0, 0)
                canvas.nativeCanvas.drawCircle(cx, cy, radius, dimPaint)
            }
        }

        val rad = Math.toRadians(hue.toDouble())
        val knobR = saturation.coerceIn(0f, 1f) * radius
        val knobCenter = Offset(
            x = cx + (cos(rad) * knobR).toFloat(),
            y = cy + (sin(rad) * knobR).toFloat(),
        )
        drawCircle(
            color = OffbeatBlack.copy(alpha = 0.6f),
            radius = 12.dp.toPx(),
            center = knobCenter,
        )
        drawCircle(
            color = Color(AndroidColor.HSVToColor(floatArrayOf(hue, saturation, brightness))),
            radius = 9.dp.toPx(),
            center = knobCenter,
        )
        drawCircle(
            color = OffbeatWhite,
            radius = 9.dp.toPx(),
            center = knobCenter,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.4.dp.toPx()),
        )
    }
}
