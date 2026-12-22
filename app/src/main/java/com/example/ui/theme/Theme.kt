package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val SanctuaryDarkColorScheme = darkColorScheme(
    primary = ChampagneGold,
    onPrimary = NightVoid,
    primaryContainer = DeepIndigo,
    onPrimaryContainer = SoftMoonGold,
    secondary = EmeraldGlow,
    onSecondary = NightVoid,
    secondaryContainer = EmeraldDeep,
    onSecondaryContainer = EmeraldBright,
    tertiary = HealingRose,
    onTertiary = NightVoid,
    background = MidnightSapphire,
    onBackground = PearlWhite,
    surface = ObsidianSurface,
    onSurface = PearlWhite,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = MutedSilver,
    outline = GlassBorder,
    outlineVariant = SubtleBorder,
    error = SoftDanger,
    onError = NightVoid
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun WashHeartTheme(
    forceRtl: Boolean = true,
    content: @Composable () -> Unit
) {
    val direction = if (forceRtl) LayoutDirection.Rtl else LocalLayoutDirection.current
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        MaterialTheme(
            colorScheme = SanctuaryDarkColorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
