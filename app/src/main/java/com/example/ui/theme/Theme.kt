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

private val LightColors = lightColorScheme(
    primary = Navy900,
    onPrimary = Color.White,
    primaryContainer = IceBlue,
    onPrimaryContainer = Navy900,
    secondary = RoyalBlue,
    onSecondary = Color.White,
    secondaryContainer = IceSurface,
    onSecondaryContainer = Navy800,
    tertiary = Gold600,
    onTertiary = Color.White,
    tertiaryContainer = GoldSoft,
    onTertiaryContainer = Color(0xFF4F3B00),
    background = SlateCanvasLight,
    onBackground = SlateTextPrimary,
    surface = SlateCardLight,
    onSurface = SlateTextPrimary,
    surfaceVariant = SlateMutedLight,
    onSurfaceVariant = SlateTextSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = SlateMutedLight,
    surfaceContainerHigh = Color(0xFFE7ECF3),
    surfaceContainerHighest = Color(0xFFDCE3EE),
    outline = Color(0xFF94A3B8),
    outlineVariant = SlateBorderLight,
    error = NegativeRed,
    onError = Color.White,
    errorContainer = NegativeRedContainer,
    onErrorContainer = Color(0xFF881337)
)

private val DarkColors = darkColorScheme(
    primary = SkyBlue,
    onPrimary = Navy950,
    primaryContainer = Navy800,
    onPrimaryContainer = IceBlue,
    secondary = Gold400,
    onSecondary = Navy950,
    secondaryContainer = Color(0xFF2B2410),
    onSecondaryContainer = GoldSoft,
    tertiary = PositiveGreenDark,
    onTertiary = Navy950,
    background = SlateCanvasDark,
    onBackground = SlateTextLight,
    surface = SlateCardDark,
    onSurface = SlateTextLight,
    surfaceVariant = SlateElevatedDark,
    onSurfaceVariant = SlateTextMutedDark,
    surfaceContainerLowest = SlateCanvasDark,
    surfaceContainerLow = SlateCardDark,
    surfaceContainer = SlateElevatedDark,
    surfaceContainerHigh = Color(0xFF1D3252),
    surfaceContainerHighest = Color(0xFF243B5A),
    outline = Color(0xFF64748B),
    outlineVariant = SlateBorderDark,
    error = NegativeRedDark,
    onError = Navy950,
    errorContainer = Color(0xFF4C0519),
    onErrorContainer = Color(0xFFFFCCD5)
)

val WealthVaultShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun WealthVaultTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = WealthVaultTypography,
        shapes = WealthVaultShapes,
        content = content
    )
}
