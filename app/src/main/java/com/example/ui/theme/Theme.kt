package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val TerminalDarkColorScheme = darkColorScheme(
    primary = GainEmerald,
    onPrimary = TerminalObsidian,
    primaryContainer = GainEmeraldContainer,
    onPrimaryContainer = GainEmerald,
    secondary = ExchangeCyan,
    onSecondary = TerminalObsidian,
    secondaryContainer = ExchangeCyanContainer,
    onSecondaryContainer = ExchangeCyan,
    tertiary = ReservesGold,
    onTertiary = TerminalObsidian,
    tertiaryContainer = ReservesGoldContainer,
    onTertiaryContainer = ReservesGold,
    error = LossCrimson,
    onError = TextPrimary,
    errorContainer = LossCrimsonContainer,
    onErrorContainer = LossCrimson,
    background = TerminalObsidian,
    onBackground = TextPrimary,
    surface = TerminalSurface,
    onSurface = TextPrimary,
    surfaceVariant = TerminalSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = TerminalBorder,
    outlineVariant = TerminalSurfaceHighlight
)

val TerminalShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun ReservaFxTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TerminalDarkColorScheme,
        typography = Typography,
        shapes = TerminalShapes,
        content = content
    )
}
