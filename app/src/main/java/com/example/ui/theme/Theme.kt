package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val WordoraLightColorScheme = lightColorScheme(
    primary = DarkBlue,
    onPrimary = OnDarkSurface,
    primaryContainer = SoftBlueTint,
    onPrimaryContainer = DarkBlue,
    secondary = PrimaryBlue,
    onSecondary = OnDarkSurface,
    secondaryContainer = SoftBlueSurface,
    onSecondaryContainer = PrimaryText,
    tertiary = SuccessText,
    onTertiary = OnDarkSurface,
    tertiaryContainer = SuccessBg,
    onTertiaryContainer = SuccessText,
    background = MainBackground,
    onBackground = PrimaryText,
    surface = CardBackground,
    onSurface = PrimaryText,
    surfaceVariant = SoftBlueSurface,
    onSurfaceVariant = Neutral40,
    outline = BorderSubtle,
    outlineVariant = Primary90,
)

val WordoraShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

object WordoraSpacing {
    val Xs = 4.dp
    val Sm = 8.dp
    val Md = 12.dp
    val Lg = 14.dp
    val ScreenX = 16.dp
    val SectionGap = 20.dp
    val TouchTarget = 48.dp
}

@Composable
fun WordoraTheme(
    content: @Composable () -> Unit,
) {
    // Light theme only as specified in the Wordora design specification.
    MaterialTheme(
        colorScheme = WordoraLightColorScheme,
        typography = WordoraTypography,
        shapes = WordoraShapes,
        content = content,
    )
}
