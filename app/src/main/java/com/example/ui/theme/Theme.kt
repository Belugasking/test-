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

private val DarkColorScheme = darkColorScheme(
    primary = AegeanSky,
    onPrimary = Color(0xFF05243A),
    primaryContainer = AegeanDeepContainer,
    onPrimaryContainer = AegeanBlueLight,
    secondary = OliveSage,
    onSecondary = Color(0xFF082914),
    secondaryContainer = OliveDeepContainer,
    onSecondaryContainer = OliveGroveLight,
    tertiary = TerracottaWarm,
    onTertiary = Color(0xFF3E1205),
    tertiaryContainer = TerracottaDeepContainer,
    onTertiaryContainer = TerracottaLight,
    background = CycladicNight,
    onBackground = LightInk,
    surface = SlateSurface,
    onSurface = LightInk,
    surfaceVariant = SlateVariant,
    onSurfaceVariant = MutedLightInk,
    outline = DarkOutline
)

private val LightColorScheme = lightColorScheme(
    primary = AegeanBlue,
    onPrimary = Color.White,
    primaryContainer = AegeanBlueLight,
    onPrimaryContainer = AegeanBlueDarkText,
    secondary = OliveGrove,
    onSecondary = Color.White,
    secondaryContainer = OliveGroveLight,
    onSecondaryContainer = OliveGroveDarkText,
    tertiary = Terracotta,
    onTertiary = Color.White,
    tertiaryContainer = TerracottaLight,
    onTertiaryContainer = TerracottaDarkText,
    background = LimestoneCream,
    onBackground = InkSlate,
    surface = CrispAlabaster,
    onSurface = InkSlate,
    surfaceVariant = WarmParchment,
    onSurfaceVariant = MutedSlate,
    outline = SandOutline
)

val KalathiShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun KalathiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = KalathiTypography,
        shapes = KalathiShapes,
        content = content
    )
}
