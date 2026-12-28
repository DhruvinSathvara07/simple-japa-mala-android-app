package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val JapmalaLightColorScheme = lightColorScheme(
    primary = TempleSaffron,
    onPrimary = Color.White,
    primaryContainer = WarmApricot,
    onPrimaryContainer = DeepSaffron,
    secondary = AntiqueBrass,
    onSecondary = Color.White,
    secondaryContainer = BrassLight,
    onSecondaryContainer = BrassDark,
    tertiary = SacredKumkum,
    onTertiary = Color.White,
    tertiaryContainer = KumkumSoft,
    onTertiaryContainer = SacredKumkum,
    background = IvoryCanvas,
    onBackground = EspressoInk,
    surface = CreamSurface,
    onSurface = EspressoInk,
    surfaceVariant = SandalwoodLight,
    onSurfaceVariant = WarmUmber,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = CreamSurface,
    surfaceContainer = SandalwoodLight,
    surfaceContainerHigh = SandalwoodMid,
    surfaceContainerHighest = SoftPeachTint,
    outline = SandalwoodBorder,
    outlineVariant = SandalwoodMid,
    error = SacredKumkum,
    onError = Color.White,
)

private val JapmalaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun JapmalaTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = JapmalaLightColorScheme,
        typography = JapmalaTypography,
        shapes = JapmalaShapes,
        content = content,
    )
}
