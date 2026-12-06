package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PinForgeColorScheme = darkColorScheme(
    primary = AntiqueBrass,
    onPrimary = ObsidianVoid,
    primaryContainer = DeepBrass,
    onPrimaryContainer = BrightBrass,
    secondary = PlasmaCyan,
    onSecondary = ObsidianVoid,
    secondaryContainer = DeepCyan,
    onSecondaryContainer = PlasmaCyan,
    tertiary = NeonMagenta,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = ObsidianDeck,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = TextSecondary,
    outline = ObsidianBorder,
    error = MoltenCoral,
    onError = ObsidianVoid,
)

val PinForgeShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

@Composable
fun PinForgeTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = PinForgeColorScheme,
        typography = PinForgeTypography,
        shapes = PinForgeShapes,
        content = content,
    )
}
