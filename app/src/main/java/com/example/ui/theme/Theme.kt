package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = GraphitePrimary,
    onPrimary = GraphiteOnPrimary,
    primaryContainer = GraphitePrimaryContainer,
    onPrimaryContainer = GraphiteOnPrimaryContainer,
    secondary = SlateSecondary,
    onSecondary = SlateOnSecondary,
    secondaryContainer = SlateSecondaryContainer,
    onSecondaryContainer = SlateOnSecondaryContainer,
    tertiary = CoolSlateTertiary,
    onTertiary = CoolSlateOnTertiary,
    tertiaryContainer = CoolSlateTertiaryContainer,
    onTertiaryContainer = CoolSlateOnTertiaryContainer,
    background = CoolAlabasterBackground,
    onBackground = InkOnSurface,
    surface = PureCardSurface,
    onSurface = InkOnSurface,
    surfaceVariant = SoftNeutralSurfaceVariant,
    onSurfaceVariant = MutedInkOnSurfaceVariant,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    outline = CrispOutline,
    outlineVariant = SubtleOutlineVariant,
    error = ErrorRed,
    errorContainer = ErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = GraphiteDarkPrimary,
    onPrimary = GraphiteDarkOnPrimary,
    primaryContainer = GraphiteDarkPrimaryContainer,
    onPrimaryContainer = GraphiteDarkOnPrimaryContainer,
    secondary = SlateDarkSecondary,
    onSecondary = SlateDarkOnSecondary,
    secondaryContainer = SlateDarkSecondaryContainer,
    onSecondaryContainer = SlateDarkOnSecondaryContainer,
    tertiary = SlateDarkSecondary,
    onTertiary = SlateDarkOnSecondary,
    tertiaryContainer = SlateDarkSecondaryContainer,
    onTertiaryContainer = SlateDarkOnSecondaryContainer,
    background = ObsidianBackground,
    onBackground = OffWhiteOnDark,
    surface = ObsidianSurface,
    onSurface = OffWhiteOnDark,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = MutedSlateOnDark,
    surfaceContainerLow = ObsidianSurfaceContainerLow,
    surfaceContainerHigh = ObsidianSurfaceContainerHigh,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = ErrorDark,
    errorContainer = ErrorContainerDark
)

val QrNhanhShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun QrNhanhTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = QrNhanhShapes,
        content = content
    )
}
