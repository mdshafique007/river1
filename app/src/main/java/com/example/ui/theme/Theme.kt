package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = FairwayGreen,
    onPrimary = Color.White,
    primaryContainer = FairwayGreenContainer,
    onPrimaryContainer = OnFairwayGreenContainer,
    secondary = BurnishedBrass,
    onSecondary = Color.White,
    secondaryContainer = BurnishedBrassContainer,
    onSecondaryContainer = OnBurnishedBrassContainer,
    tertiary = PuttingSage,
    onTertiary = Color.White,
    tertiaryContainer = PuttingSageContainer,
    onTertiaryContainer = OnPuttingSageContainer,
    background = AlabasterCanvas,
    onBackground = DeepInk,
    surface = WarmPaper,
    onSurface = DeepInk,
    surfaceVariant = ParchmentLow,
    onSurfaceVariant = MutedMoss,
    surfaceContainerLowest = WarmPaper,
    surfaceContainerLow = ParchmentLow,
    surfaceContainer = ParchmentHigh,
    surfaceContainerHigh = ParchmentHighest,
    surfaceContainerHighest = ParchmentHighest,
    outline = HairlineSage,
    outlineVariant = SubtleRule,
    error = AlertCrimson,
    onError = Color.White,
    errorContainer = AlertCrimsonContainer,
    onErrorContainer = OnAlertCrimsonContainer,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkFairwayPrimary,
    onPrimary = DarkOnFairwayPrimary,
    primaryContainer = DarkFairwayContainer,
    onPrimaryContainer = DarkOnFairwayContainer,
    secondary = DarkBrass,
    onSecondary = DarkOnBrass,
    secondaryContainer = DarkBrassContainer,
    onSecondaryContainer = DarkOnBrassContainer,
    tertiary = DarkSage,
    onTertiary = DarkOnSage,
    tertiaryContainer = DarkSageContainer,
    onTertiaryContainer = DarkOnSageContainer,
    background = DarkCanvas,
    onBackground = DarkInk,
    surface = DarkSurfaceLow,
    onSurface = DarkInk,
    surfaceVariant = DarkSurface,
    onSurfaceVariant = DarkMuted,
    surfaceContainerLowest = DarkCanvas,
    surfaceContainerLow = DarkSurfaceLow,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = DarkSurfaceHighest,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = DarkCrimson,
    onError = Color(0xFF420D0D),
    errorContainer = DarkCrimsonContainer,
    onErrorContainer = DarkOnCrimsonContainer,
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun TeeTimeSimTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
