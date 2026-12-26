package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val ShajaraLightColorScheme = lightColorScheme(
    primary = NightNavy,
    onPrimary = PureWhite,
    primaryContainer = NightNavySoft,
    onPrimaryContainer = PureWhite,
    secondary = AntiqueGold,
    onSecondary = PureWhite,
    secondaryContainer = AntiqueGoldSoft,
    onSecondaryContainer = AntiqueGoldPressed,
    tertiary = MaleRingEmerald,
    onTertiary = PureWhite,
    background = ParchmentCream,
    onBackground = InkNavy,
    surface = PureWhite,
    onSurface = InkNavy,
    surfaceVariant = SandStone,
    onSurfaceVariant = MutedSlate,
    outline = HairlineWarm,
    outlineVariant = SandStoneDark,
    error = ErrorGarnet,
    onError = PureWhite,
)

private val ShajaraDarkColorScheme = darkColorScheme(
    primary = AntiqueGoldLight,
    onPrimary = NightNavyDeep,
    primaryContainer = NightNavySoft,
    onPrimaryContainer = DarkTextPrimary,
    secondary = AntiqueGoldLight,
    onSecondary = NightNavyDeep,
    secondaryContainer = Color(0xFF3E3012),
    onSecondaryContainer = Color(0xFFF3E2B5),
    tertiary = Color(0xFF4CA97F),
    onTertiary = NightNavyDeep,
    background = DarkBg,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    outlineVariant = Color(0xFF1F3850),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
)

val ShajaraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun ShajaraTheme(
    themeMode: String = "system",
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val colorScheme = if (darkTheme) ShajaraDarkColorScheme else ShajaraLightColorScheme

    // Force Arabic RTL layout direction cleanly throughout the entire app
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ShajaraTypography,
            shapes = ShajaraShapes,
            content = content,
        )
    }
}
