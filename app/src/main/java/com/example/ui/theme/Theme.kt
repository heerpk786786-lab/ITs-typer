package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ItsTyperColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = TextWhite,
    primaryContainer = EmeraldDark,
    onPrimaryContainer = TextWhite,
    secondary = GoldAccent,
    onSecondary = DeepBlack,
    secondaryContainer = SurfaceElevated,
    onSecondaryContainer = GoldAccent,
    tertiary = EmeraldGlow,
    background = DeepBlack,
    onBackground = TextWhite,
    surface = SurfaceDark,
    onSurface = TextWhite,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextMuted,
    outline = BorderDark,
    error = ErrorRed,
    onError = TextWhite
)

private val ItsTyperShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ItsTyperTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ItsTyperColorScheme,
        typography = Typography,
        shapes = ItsTyperShapes,
        content = content
    )
}
