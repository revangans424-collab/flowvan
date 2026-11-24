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
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalIsDarkGlass = staticCompositionLocalOf { true }

private val VanFlowDarkColorScheme = darkColorScheme(
    primary = CyanElectric,
    onPrimary = MidnightBlack,
    primaryContainer = CyanContainer,
    onPrimaryContainer = SlateTextPrimary,
    secondary = IndigoElectric,
    onSecondary = MidnightBlack,
    secondaryContainer = IndigoContainer,
    onSecondaryContainer = SlateTextPrimary,
    tertiary = EmeraldMint,
    onTertiary = MidnightBlack,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = SlateTextPrimary,
    background = MidnightBlack,
    onBackground = SlateTextPrimary,
    surface = ObsidianSurface,
    onSurface = SlateTextPrimary,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = SlateTextSecondary,
    surfaceContainerHigh = ObsidianCardElevated,
    outline = ObsidianOutline,
    error = RoseCoral,
    onError = MidnightBlack
)

private val VanFlowLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0x66BAE6FD),
    onPrimaryContainer = Color(0xFF0C4A6E),
    secondary = LightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0x66C7D2FE),
    onSecondaryContainer = Color(0xFF312E81),
    tertiary = LightTertiary,
    onTertiary = Color.White,
    tertiaryContainer = Color(0x66A7F3D0),
    onTertiaryContainer = Color(0xFF064E3B),
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = Color(0x66FFFFFF),
    error = Color(0xFFE11D48),
    onError = Color.White
)

// Organic Apple-inspired rounded corners
val VanFlowShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun VanFlowTheme(
    darkTheme: Boolean = true,
    useSystemTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val isDark = if (useSystemTheme) isSystemInDarkTheme() else darkTheme
    val colorScheme = if (isDark) VanFlowDarkColorScheme else VanFlowLightColorScheme

    CompositionLocalProvider(LocalIsDarkGlass provides isDark) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VanFlowTypography,
            shapes = VanFlowShapes
        ) {
            CompositionLocalProvider(
                LocalContentColor provides colorScheme.onBackground,
                content = content
            )
        }
    }
}
