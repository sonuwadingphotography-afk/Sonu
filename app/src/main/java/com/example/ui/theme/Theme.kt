package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val StudioDarkColorScheme = darkColorScheme(
    primary = ChampagneGold,
    onPrimary = DeepGoldOnPrimary,
    primaryContainer = BronzeGlow,
    onPrimaryContainer = BurnishedGold,
    secondary = CocoaSecondary,
    onSecondary = AntiqueCream,
    secondaryContainer = WalnutElevated,
    onSecondaryContainer = AntiqueCream,
    tertiary = BurnishedGold,
    onTertiary = DeepGoldOnPrimary,
    background = EspressoBackground,
    onBackground = AntiqueCream,
    surface = WalnutPanel,
    onSurface = AntiqueCream,
    surfaceVariant = WalnutElevated,
    onSurfaceVariant = WarmTaupe,
    surfaceContainerLowest = EspressoDeep,
    surfaceContainerLow = EspressoBackground,
    surfaceContainer = WalnutPanel,
    surfaceContainerHigh = WalnutElevated,
    surfaceContainerHighest = CocoaSecondary,
    outline = GoldBorderInput,
    outlineVariant = GoldBorderSubtle,
    error = SoftError,
    onError = OnSoftError,
)

val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SonuPhotographyTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = StudioDarkColorScheme,
        typography = Typography,
        shapes = StudioShapes,
        content = content,
    )
}

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit,
) {
    SonuPhotographyTheme(content = content)
}
