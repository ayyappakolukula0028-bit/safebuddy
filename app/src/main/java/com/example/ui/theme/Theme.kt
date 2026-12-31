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

private val SafeBuddyLightColorScheme = lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = PureWhite,
    primaryContainer = IceBlueContainer,
    onPrimaryContainer = CobaltDark,
    secondary = RoyalBlue,
    onSecondary = PureWhite,
    secondaryContainer = SoftBlueTint,
    onSecondaryContainer = CobaltPrimary,
    tertiary = SkyCyan,
    onTertiary = PureWhite,
    tertiaryContainer = Color(0xFFE0F2FE),
    onTertiaryContainer = Color(0xFF075985),
    background = MistBackground,
    onBackground = InkPrimary,
    surface = PureWhite,
    onSurface = InkPrimary,
    surfaceVariant = SoftBlueTint,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = Color(0xFFF8FBFF),
    surfaceContainer = SoftBlueTint,
    surfaceContainerHigh = Color(0xFFEBF3FC),
    surfaceContainerHighest = IceBlueContainer,
    outline = SlateOutline,
    outlineVariant = SlateOutlineVariant,
    error = UrgentRed,
    onError = PureWhite,
    errorContainer = UrgentRedBg,
    onErrorContainer = HighConcernFgLight,
)

private val SafeBuddyDarkColorScheme = darkColorScheme(
    primary = SkyPrimaryDark,
    onPrimary = Color(0xFF062542),
    primaryContainer = Color(0xFF143A61),
    onPrimaryContainer = LightBlueInkDark,
    secondary = Color(0xFF7DD3FC),
    onSecondary = Color(0xFF082F49),
    secondaryContainer = NavyCardDark,
    onSecondaryContainer = LightBlueInkDark,
    tertiary = Color(0xFF38BDF8),
    onTertiary = Color(0xFF06283D),
    background = NavySurfaceDark,
    onBackground = LightBlueInkDark,
    surface = NavyContainerDark,
    onSurface = LightBlueInkDark,
    surfaceVariant = NavyCardDark,
    onSurfaceVariant = MutedBlueInkDark,
    surfaceContainerLowest = Color(0xFF08101A),
    surfaceContainerLow = NavySurfaceDark,
    surfaceContainer = NavyContainerDark,
    surfaceContainerHigh = NavyCardDark,
    surfaceContainerHighest = Color(0xFF213750),
    outline = Color(0xFF344B66),
    outlineVariant = Color(0xFF24384F),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = HighConcernBgDark,
    onErrorContainer = HighConcernFgDark,
)

val SafeBuddyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SafeBuddyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    // Keep SafeBuddy AI's distinctive trustworthy blue-and-white identity consistent across devices
    val colorScheme = if (darkTheme) SafeBuddyDarkColorScheme else SafeBuddyLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SafeBuddyTypography,
        shapes = SafeBuddyShapes,
        content = content,
    )
}
