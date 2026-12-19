package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

val LocalLiquidGlassPalette = staticCompositionLocalOf { LightLiquidGlassPalette }

object LiquidGlassTheme {
    val palette: LiquidGlassPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalLiquidGlassPalette.current
}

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
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun QrNhanhTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val glassPalette = if (darkTheme) DarkLiquidGlassPalette else LightLiquidGlassPalette

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = QrNhanhShapes
    ) {
        CompositionLocalProvider(
            LocalLiquidGlassPalette provides glassPalette,
            LocalContentColor provides colorScheme.onSurface
        ) {
            content()
        }
    }
}
