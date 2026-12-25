package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val StudioDarkColorScheme = darkColorScheme(
    primary = BrassGold,
    onPrimary = OnBrassGold,
    primaryContainer = BrassGoldContainer,
    onPrimaryContainer = BrassGoldBright,
    secondary = BlueprintCyan,
    onSecondary = OnBlueprintCyan,
    secondaryContainer = BlueprintCyanContainer,
    onSecondaryContainer = BlueprintCyan,
    tertiary = TerracottaWarm,
    onTertiary = ObsidianVoid,
    tertiaryContainer = TerracottaContainer,
    onTertiaryContainer = TerracottaWarm,
    background = ObsidianVoid,
    onBackground = TextPrimaryDark,
    surface = StudioSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = StudioSurfaceElevated,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = StudioSurface,
    surfaceContainer = StudioSurfaceElevated,
    surfaceContainerHigh = StudioSurfaceHighest,
    surfaceContainerHighest = StudioOutline,
    outline = StudioOutline,
    outlineVariant = StudioOutlineSubtle,
    error = DangerRed,
    onError = ObsidianVoid,
    errorContainer = DangerRedContainer,
    onErrorContainer = DangerRed
)

private val BlueprintLightColorScheme = lightColorScheme(
    primary = BlueprintBrass,
    onPrimary = BlueprintSurface,
    primaryContainer = BlueprintSurfaceAlt,
    onPrimaryContainer = BlueprintBrass,
    secondary = BlueprintAccentBlue,
    onSecondary = BlueprintSurface,
    secondaryContainer = BlueprintSurfaceAlt,
    onSecondaryContainer = BlueprintAccentBlue,
    tertiary = TerracottaWarm,
    onTertiary = BlueprintSurface,
    background = BlueprintPaper,
    onBackground = BlueprintInk,
    surface = BlueprintSurface,
    onSurface = BlueprintInk,
    surfaceVariant = BlueprintSurfaceAlt,
    onSurfaceVariant = BlueprintInkMuted,
    outline = BlueprintOutline,
    outlineVariant = BlueprintSurfaceAlt,
    error = DangerRed,
    onError = BlueprintSurface
)

val ArqShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun ArqStudioTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) StudioDarkColorScheme else BlueprintLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = ArqTypography,
        shapes = ArqShapes,
        content = content
    )
}
