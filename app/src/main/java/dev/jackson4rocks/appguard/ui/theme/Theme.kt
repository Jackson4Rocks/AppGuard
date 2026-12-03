package dev.jackson4rocks.appguard.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.jackson4rocks.appguard.data.AccentColor

private val Mint = Color(0xFF00D6A3)
private val MintDark = Color(0xFF003824)
private val MintContainer = Color(0xFF0A2A20)
private val Bg = Color(0xFF0A0A0A)
private val Surface = Color(0xFF121212)
private val SurfaceHigh = Color(0xFF1A1A1A)
private val TextPrimary = Color(0xFFFFFFFF)
private val TextSecondary = Color(0xFF888888)
private val Outline = Color(0xFF1A1A1A)

private val AppGuardShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun AppGuardTheme(
    accentColor: AccentColor = AccentColor.MINT,
    content: @Composable () -> Unit
) {
    val accent = Color(accentColor.argb)
    val colors = darkColorScheme(
        primary = accent,
        onPrimary = MintDark,
        primaryContainer = MintContainer,
        onPrimaryContainer = accent,
        secondary = accent,
        onSecondary = MintDark,
        secondaryContainer = SurfaceHigh,
        onSecondaryContainer = TextPrimary,
        tertiary = accent,
        onTertiary = MintDark,
        background = Bg,
        onBackground = TextPrimary,
        surface = Bg,
        onSurface = TextPrimary,
        surfaceVariant = SurfaceHigh,
        onSurfaceVariant = TextSecondary,
        error = Color(0xFFFF6B6B),
        onError = Color(0xFF1A0000),
        errorContainer = Color(0xFF4A0000),
        onErrorContainer = Color(0xFFFFB4A8),
        outline = Outline,
        outlineVariant = Outline,
        scrim = Color(0xFF000000),
        surfaceBright = SurfaceHigh,
        surfaceContainerLowest = Color(0xFF0D0D0D),
        surfaceContainerLow = Color(0xFF0F0F0F),
        surfaceContainer = Surface,
        surfaceContainerHigh = SurfaceHigh,
        surfaceContainerHighest = Color(0xFF222222),
        surfaceDim = Color(0xFF0D0D0D)
    )
    MaterialTheme(
        colorScheme = colors,
        shapes = AppGuardShapes,
        content = content
    )
}