package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TerrafoldDarkScheme = darkColorScheme(
    primary = BurnishedGold,
    onPrimary = ObsidianVoid,
    primaryContainer = BurnishedGoldDim,
    onPrimaryContainer = ParchmentCream,
    secondary = ArcaneTeal,
    onSecondary = ObsidianVoid,
    secondaryContainer = ArcaneTealDeep,
    onSecondaryContainer = ParchmentCream,
    tertiary = HearthEmber,
    onTertiary = ObsidianVoid,
    background = ObsidianBg,
    onBackground = ParchmentCream,
    surface = CharcoalMoss,
    onSurface = ParchmentCream,
    surfaceVariant = ElevatedBasalt,
    onSurfaceVariant = SageMuted,
    outline = BasaltBorder,
    outlineVariant = BasaltBorderBright,
    error = AlertCrimson,
    onError = ParchmentCream
)

private val TerrafoldHighContrastScheme = TerrafoldDarkScheme.copy(
    background = HighContrastBg,
    surface = HighContrastSurface,
    surfaceVariant = ElevatedBasalt,
    primary = HighContrastAccent,
    onBackground = HighContrastText,
    onSurface = HighContrastText,
    onSurfaceVariant = ParchmentCream,
    outline = HighContrastAccent
)

val TerrafoldShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(18.dp)
)

@Composable
fun TerrafoldTheme(
    textScale: Float = 1.0f,
    highContrast: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (highContrast) TerrafoldHighContrastScheme else TerrafoldDarkScheme,
        typography = buildTerrafoldTypography(textScale),
        shapes = TerrafoldShapes,
        content = content
    )
}
