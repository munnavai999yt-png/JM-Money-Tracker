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
    primary = EmeraldVibrant,
    onPrimary = ObsidianDeep,
    primaryContainer = EmeraldDarkContainer,
    onPrimaryContainer = EmeraldSoft,
    secondary = RoyalGold,
    onSecondary = ObsidianDeep,
    secondaryContainer = RoyalGoldDarkContainer,
    onSecondaryContainer = RoyalGoldLight,
    tertiary = Color(0xFF38BDF8),
    onTertiary = ObsidianDeep,
    background = ObsidianDeep,
    onBackground = OffWhiteText,
    surface = ObsidianSurface,
    onSurface = OffWhiteText,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = SlateTextDark,
    outline = ObsidianBorder,
    error = Color(0xFFF87171),
    onError = ObsidianDeep,
    errorContainer = CrimsonDarkContainer,
    onErrorContainer = CrimsonSoft
)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldSoft,
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = RoyalGold,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF78350F),
    tertiary = Color(0xFF0284C7),
    onTertiary = Color.White,
    background = IvoryBackground,
    onBackground = InkPrimary,
    surface = PureCardLight,
    onSurface = InkPrimary,
    surfaceVariant = SlateSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = Color(0xFFD0DBD8),
    error = CrimsonOverdue,
    onError = Color.White,
    errorContainer = CrimsonSoft,
    onErrorContainer = Color(0xFF7F1D1D)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun JMLedgerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
