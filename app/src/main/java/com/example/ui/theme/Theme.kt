package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.data.AppFontScale
import com.example.data.AppThemeMode

@Immutable
data class OlaichuvadiColors(
    val hairline: Color,
    val accentTint: Color,
    val bindingCord: Color,
    val authenticSealBg: Color,
    val authenticSealText: Color,
    val grainLine: Color,
    val royalBlue: Color = JewelRoyalBlue,
    val deepPurple: Color = JewelDeepPurple,
    val magenta: Color = JewelMagenta,
    val rosePink: Color = JewelRosePink,
    val goldLeaf: Color = JewelGold,
    val goldBright: Color = JewelGoldBright,
    val emerald: Color = JewelEmerald,
    val screenGradientTop: Color = JewelLightBg,
    val screenGradientMid: Color = JewelLightBgMid,
    val screenGradientBottom: Color = JewelLightBgBottom,
    val dailyPalmTop: Color = JewelPalmLightTop,
    val dailyPalmMid: Color = JewelPalmLightMid,
    val dailyPalmBottom: Color = JewelPalmLightBottom,
    val dailyPalmInk: Color = JewelPalmInkLight,
    val dailyPalmSubInk: Color = JewelPalmSubInkLight,
    val isDark: Boolean = false
)

private val DefaultOlaichuvadiColors = OlaichuvadiColors(
    hairline = Color(0xFFDAB969),
    accentTint = JewelGoldCream,
    bindingCord = JewelMagenta,
    authenticSealBg = JewelEmeraldTint,
    authenticSealText = JewelEmerald,
    grainLine = Color(0x14B8860B),
    royalBlue = JewelRoyalBlue,
    deepPurple = JewelDeepPurple,
    magenta = JewelMagenta,
    rosePink = JewelMagentaBright,
    goldLeaf = JewelGold,
    goldBright = JewelGoldBright,
    emerald = JewelEmerald,
    screenGradientTop = JewelLightBg,
    screenGradientMid = JewelLightBgMid,
    screenGradientBottom = JewelLightBgBottom,
    dailyPalmTop = JewelPalmLightTop,
    dailyPalmMid = JewelPalmLightMid,
    dailyPalmBottom = JewelPalmLightBottom,
    dailyPalmInk = JewelPalmInkLight,
    dailyPalmSubInk = JewelPalmSubInkLight,
    isDark = false
)

private val DarkOlaichuvadiColors = OlaichuvadiColors(
    hairline = Color(0xFF7B5428),
    accentTint = Color(0xFF3E2D12),
    bindingCord = JewelRosePink,
    authenticSealBg = Color(0xFF104231),
    authenticSealText = JewelEmeraldBright,
    grainLine = Color(0x16F7C948),
    royalBlue = JewelRoyalBlueBright,
    deepPurple = Color(0xFF5D22A3),
    magenta = JewelMagentaBright,
    rosePink = JewelRosePink,
    goldLeaf = JewelGoldBright,
    goldBright = JewelGoldCream,
    emerald = JewelEmeraldBright,
    screenGradientTop = JewelMidnightPlum,
    screenGradientMid = Color(0xFF1E0E3A),
    screenGradientBottom = Color(0xFF280E36),
    dailyPalmTop = JewelPalmDarkTop,
    dailyPalmMid = JewelPalmDarkMid,
    dailyPalmBottom = JewelPalmDarkBottom,
    dailyPalmInk = JewelGoldCream,
    dailyPalmSubInk = Color(0xFFF0D49B),
    isDark = true
)

val LocalOlaichuvadiColors = staticCompositionLocalOf { DefaultOlaichuvadiColors }

private val NewModernColorScheme = lightColorScheme(
    primary = JewelMagenta,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = JewelRoseTint,
    onPrimaryContainer = Color(0xFF4A0624),
    secondary = JewelRoyalBlue,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE1E8FF),
    onSecondaryContainer = Color(0xFF0E1D5C),
    tertiary = JewelEmerald,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = JewelEmeraldTint,
    onTertiaryContainer = Color(0xFF043822),
    background = JewelLightBg,
    onBackground = JewelLightInk,
    surface = JewelLightSurface,
    onSurface = JewelLightInk,
    surfaceVariant = JewelLightSurfaceVariant,
    onSurfaceVariant = JewelLightMutedInk,
    outline = JewelLightOutline,
    outlineVariant = Color(0xFFECD9F5)
)

private val DarkModernColorScheme = darkColorScheme(
    primary = JewelMagentaBright,
    onPrimary = Color(0xFF3E001D),
    primaryContainer = Color(0xFF6B1040),
    onPrimaryContainer = Color(0xFFFFD9E6),
    secondary = JewelGoldBright,
    onSecondary = Color(0xFF382600),
    secondaryContainer = Color(0xFF4D3506),
    onSecondaryContainer = JewelGoldCream,
    tertiary = JewelEmeraldBright,
    onTertiary = Color(0xFF003823),
    tertiaryContainer = Color(0xFF0A4D36),
    onTertiaryContainer = Color(0xFFBFF5DB),
    background = JewelMidnightPlum,
    onBackground = JewelDarkInk,
    surface = JewelDarkSurface,
    onSurface = JewelDarkInk,
    surfaceVariant = JewelDarkSurfaceRaised,
    onSurfaceVariant = JewelDarkMutedInk,
    outline = JewelDarkOutline,
    outlineVariant = Color(0xFF3F2360)
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun KaadhalOlaichuvadiTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    fontScale: AppFontScale = AppFontScale.NORMAL,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDarkTheme) DarkModernColorScheme else NewModernColorScheme
    val olaColors = if (useDarkTheme) DarkOlaichuvadiColors else DefaultOlaichuvadiColors
    val currentDensity = LocalDensity.current
    val scaledDensity = Density(
        density = currentDensity.density,
        fontScale = (currentDensity.fontScale * fontScale.scaleFactor).coerceIn(0.75f, 2.2f)
    )

    CompositionLocalProvider(
        LocalOlaichuvadiColors provides olaColors,
        LocalDensity provides scaledDensity
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}

