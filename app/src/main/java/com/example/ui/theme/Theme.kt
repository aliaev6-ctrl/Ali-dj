package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val JarvisColorScheme = darkColorScheme(
    primary = ArcCyan,
    onPrimary = VoidBlack,
    primaryContainer = ArcIndigo,
    onPrimaryContainer = ArcCyanGlow,
    secondary = ArcAzure,
    onSecondary = VoidBlack,
    secondaryContainer = HudSurfaceHighlight,
    onSecondaryContainer = IceWhite,
    tertiary = StarkAmber,
    onTertiary = VoidBlack,
    tertiaryContainer = StarkAmberSoft,
    onTertiaryContainer = StarkAmber,
    background = VoidBlack,
    onBackground = IceWhite,
    surface = DeepObsidian,
    onSurface = IceWhite,
    surfaceVariant = HudSurface,
    onSurfaceVariant = SteelMuted,
    surfaceContainerLowest = VoidBlack,
    surfaceContainerLow = DeepObsidian,
    surfaceContainer = HudSurface,
    surfaceContainerHigh = HudSurfaceElevated,
    surfaceContainerHighest = HudSurfaceHighlight,
    outline = HudBorder,
    outlineVariant = SlateDim,
    error = ReactorRed,
    onError = VoidBlack
)

val JarvisShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun JarvisTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = JarvisColorScheme,
        typography = JarvisTypography,
        shapes = JarvisShapes,
        content = content
    )
}
