package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val MotherAIDarkColorScheme = darkColorScheme(
    primary = EmeraldGlow,
    onPrimary = MidnightBlack,
    primaryContainer = EmeraldMuted,
    onPrimaryContainer = SoftWhite,
    secondary = ChampagneGold,
    onSecondary = MidnightBlack,
    secondaryContainer = Color(0xFF2E2412),
    onSecondaryContainer = ChampagneGoldBright,
    tertiary = MetallicSilver,
    onTertiary = MidnightBlack,
    tertiaryContainer = Color(0xFF1A2A25),
    onTertiaryContainer = SoftWhite,
    background = MidnightBlack,
    onBackground = SoftWhite,
    surface = ObsidianEmerald,
    onSurface = SoftWhite,
    surfaceVariant = DeepEmeraldSurface,
    onSurfaceVariant = MetallicSilver,
    surfaceContainerLowest = MidnightBlack,
    surfaceContainerLow = ObsidianEmerald,
    surfaceContainer = DeepEmeraldSurface,
    surfaceContainerHigh = EmeraldCardGlass,
    surfaceContainerHighest = EmeraldElevatedGlass,
    outline = Color(0x4D94A3B8),
    outlineVariant = Color(0x26E5C17B),
    error = StatusAlert,
    onError = MidnightBlack,
    errorContainer = Color(0xFF3E121B),
    onErrorContainer = Color(0xFFFFD9DF)
)

private val MotherAILightColorScheme = lightColorScheme(
    primary = DeepEmeraldOnLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD1FAE5),
    onPrimaryContainer = Color(0xFF022C22),
    secondary = DeepGoldOnLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF451A03),
    tertiary = Color(0xFF475569),
    onTertiary = Color.White,
    background = LightMintBackground,
    onBackground = Color(0xFF091A14),
    surface = Color.White,
    onSurface = Color(0xFF091A14),
    surfaceVariant = Color(0xFFE2EFE9),
    onSurfaceVariant = Color(0xFF354A42),
    outline = Color(0x4D065F46),
    error = Color(0xFFBE123C),
    onError = Color.White
)

val MotherAIShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MotherAITheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) MotherAIDarkColorScheme else MotherAILightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = MotherAITypography,
        shapes = MotherAIShapes,
        content = content
    )
}
