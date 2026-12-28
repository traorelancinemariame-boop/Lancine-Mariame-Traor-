package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = ForestGreenPrimary,
    onPrimary = CreamOnPrimary,
    primaryContainer = SageContainer,
    onPrimaryContainer = DeepForestOnContainer,
    secondary = TerracottaSecondary,
    onSecondary = CreamOnSecondary,
    secondaryContainer = TerracottaContainer,
    onSecondaryContainer = DeepTerracottaOnContainer,
    tertiary = WarmGoldTertiary,
    onTertiary = CreamOnSecondary,
    tertiaryContainer = WarmGoldContainer,
    onTertiaryContainer = DeepGoldOnContainer,
    background = LimestoneBackground,
    onBackground = CharcoalInk,
    surface = AlabasterSurface,
    onSurface = CharcoalInk,
    surfaceVariant = TravertineSurfaceVariant,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLowest = AlabasterSurface,
    surfaceContainerLow = SurfaceContainerLow,
    surfaceContainer = SurfaceContainerLow,
    surfaceContainerHigh = SurfaceContainerHigh,
    surfaceContainerHighest = TravertineSurfaceVariant,
    outline = SandOutline,
    outlineVariant = SoftHairline,
    error = ErrorCrimson,
    onError = CreamOnSecondary,
    errorContainer = ErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    background = DarkBackground,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMuted,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurfaceLow,
    surfaceContainer = DarkSurfaceLow,
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = DarkSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkSurfaceHigh,
    error = DarkSecondary,
    onError = DarkOnSecondary
)

@Composable
fun CleDirectTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // Intentionally keep the curated French architectural editorial palette
    // instead of Android dynamic colors to maintain brand cohesion.
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = CleDirectTypography,
        shapes = CleDirectShapes,
        content = content
    )
}
