package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class OlaichuvadiColors(
    val hairline: Color,
    val accentTint: Color,
    val bindingCord: Color,
    val authenticSealBg: Color,
    val authenticSealText: Color,
    val grainLine: Color
)

private val DefaultOlaichuvadiColors = OlaichuvadiColors(
    hairline = ModernHairline,
    accentTint = ModernGoldTint,
    bindingCord = ModernCordAccent,
    authenticSealBg = ModernOliveTint,
    authenticSealText = ModernOliveSeal,
    grainLine = Color(0x138B6B36)
)

val LocalOlaichuvadiColors = staticCompositionLocalOf { DefaultOlaichuvadiColors }

private val NewModernColorScheme = lightColorScheme(
    primary = ModernCrimson,
    onPrimary = Color(0xFFFFF8EE),
    primaryContainer = ModernCrimsonTint,
    onPrimaryContainer = Color(0xFF3D0B07),
    secondary = ModernSaffronGold,
    onSecondary = Color(0xFFFFF9EE),
    secondaryContainer = ModernGoldTint,
    onSecondaryContainer = Color(0xFF3A2504),
    tertiary = ModernOliveSeal,
    onTertiary = Color(0xFFF6FAEE),
    tertiaryContainer = ModernOliveTint,
    onTertiaryContainer = Color(0xFF1A2910),
    background = ModernParchmentBg,
    onBackground = ModernTeakInk,
    surface = ModernScrollSurface,
    onSurface = ModernTeakInk,
    surfaceVariant = ModernWarmSand,
    onSurfaceVariant = ModernSepiaInk,
    outline = ModernHairline,
    outlineVariant = Color(0xFFE3D1A8)
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun KaadhalOlaichuvadiTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalOlaichuvadiColors provides DefaultOlaichuvadiColors) {
        MaterialTheme(
            colorScheme = NewModernColorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}
