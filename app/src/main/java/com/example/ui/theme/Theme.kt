package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val OffbeatDarkColorScheme = darkColorScheme(
    primary = OffbeatGreen,
    onPrimary = OffbeatBlack,
    primaryContainer = OffbeatGreenBright,
    onPrimaryContainer = OffbeatBlack,
    secondary = OffbeatWhite,
    onSecondary = OffbeatBlack,
    secondaryContainer = OffbeatElevated,
    onSecondaryContainer = OffbeatWhite,
    tertiary = LikedPurpleStart,
    onTertiary = OffbeatWhite,
    background = OffbeatBlack,
    onBackground = OffbeatWhite,
    surface = OffbeatSurface,
    onSurface = OffbeatWhite,
    surfaceVariant = OffbeatElevated,
    onSurfaceVariant = OffbeatGray,
    surfaceContainerLowest = OffbeatDeepBlack,
    surfaceContainerLow = OffbeatBlack,
    surfaceContainer = OffbeatSurface,
    surfaceContainerHigh = OffbeatElevated,
    surfaceContainerHighest = OffbeatElevatedHigh,
    outline = OffbeatDivider,
    outlineVariant = OffbeatMutedGray,
    error = OffbeatError,
    onError = OffbeatWhite,
)

private val OffbeatShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun OffbeatTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = OffbeatDarkColorScheme,
        typography = OffbeatTypography,
        shapes = OffbeatShapes,
        content = content,
    )
}
