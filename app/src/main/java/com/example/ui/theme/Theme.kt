package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class HydrationExtendedColors(
    val waterWaveFront: Color,
    val waterWaveBack: Color,
    val waterTrack: Color,
    val bottleGlassTint: Color,
    val bottleStroke: Color,
    val goalMetAccent: Color,
    val streakBadge: Color,
    val secretPinkBackground: Color,
    val onSecretPink: Color,
    val secretPinkAccent: Color
)

private val LightHydrationColors = HydrationExtendedColors(
    waterWaveFront = WaterWaveFrontLight,
    waterWaveBack = WaterWaveBackLight,
    waterTrack = WaterTrackLight,
    bottleGlassTint = BottleGlassTintLight,
    bottleStroke = BottleStrokeLight,
    goalMetAccent = GoalMetAccentLight,
    streakBadge = StreakBadgeLight,
    secretPinkBackground = SecretPinkBackgroundLight,
    onSecretPink = OnSecretPinkLight,
    secretPinkAccent = SecretPinkAccentLight
)

private val DarkHydrationColors = HydrationExtendedColors(
    waterWaveFront = WaterWaveFrontDark,
    waterWaveBack = WaterWaveBackDark,
    waterTrack = WaterTrackDark,
    bottleGlassTint = BottleGlassTintDark,
    bottleStroke = BottleStrokeDark,
    goalMetAccent = GoalMetAccentDark,
    streakBadge = StreakBadgeDark,
    secretPinkBackground = SecretPinkBackgroundDark,
    onSecretPink = OnSecretPinkDark,
    secretPinkAccent = SecretPinkAccentDark
)

val LocalHydrationColors = staticCompositionLocalOf { LightHydrationColors }

private val LightColorScheme = lightColorScheme(
    primary = SagePrimaryLight,
    onPrimary = OnSagePrimaryLight,
    primaryContainer = SagePrimaryContainerLight,
    onPrimaryContainer = OnSagePrimaryContainerLight,
    secondary = SlateSecondaryLight,
    onSecondary = OnSlateSecondaryLight,
    secondaryContainer = SlateSecondaryContainerLight,
    onSecondaryContainer = OnSlateSecondaryContainerLight,
    tertiary = MineralAquaTertiaryLight,
    onTertiary = OnMineralAquaTertiaryLight,
    tertiaryContainer = MineralAquaContainerLight,
    onTertiaryContainer = OnMineralAquaContainerLight,
    background = BackgroundAlabasterLight,
    onBackground = OnBackgroundSlateLight,
    surface = SurfaceStoneLight,
    onSurface = OnSurfaceSlateLight,
    surfaceVariant = SurfaceVariantMistLight,
    onSurfaceVariant = OnSurfaceVariantSlateLight,
    outline = OutlineStoneLight,
    outlineVariant = OutlineVariantMistLight,
    error = ErrorTerracottaLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = SagePrimaryDark,
    onPrimary = OnSagePrimaryDark,
    primaryContainer = SagePrimaryContainerDark,
    onPrimaryContainer = OnSagePrimaryContainerDark,
    secondary = SlateSecondaryDark,
    onSecondary = OnSlateSecondaryDark,
    secondaryContainer = SlateSecondaryContainerDark,
    onSecondaryContainer = OnSlateSecondaryContainerDark,
    tertiary = MineralAquaTertiaryDark,
    onTertiary = OnMineralAquaTertiaryDark,
    tertiaryContainer = MineralAquaContainerDark,
    onTertiaryContainer = OnMineralAquaContainerDark,
    background = BackgroundCharcoalDark,
    onBackground = OnBackgroundMistDark,
    surface = SurfaceSlateDark,
    onSurface = OnSurfaceMistDark,
    surfaceVariant = SurfaceVariantDeepSageDark,
    onSurfaceVariant = OnSurfaceVariantSageDark,
    outline = OutlineSlateDark,
    outlineVariant = OutlineVariantDeepDark,
    error = ErrorTerracottaDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark
)

val DewdropShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun DewdropTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkHydrationColors else LightHydrationColors

    CompositionLocalProvider(LocalHydrationColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DewdropTypography,
            shapes = DewdropShapes,
            content = content
        )
    }
}
