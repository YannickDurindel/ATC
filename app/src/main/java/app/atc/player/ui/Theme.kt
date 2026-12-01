package app.atc.player.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object Palette {
    val Bg = Color(0xFF0A101C)
    val Surface = Color(0xFF121B2E)
    val SurfaceHi = Color(0xFF1A2640)
    val Amber = Color(0xFFFFB020)
    val Text = Color(0xFFE6EDF7)
    val Muted = Color(0xFF8A99B3)
    val Live = Color(0xFF3DDC84)
    val Danger = Color(0xFFFF6B6B)
}

private val scheme = darkColorScheme(
    primary = Palette.Amber, onPrimary = Color(0xFF1A1200),
    background = Palette.Bg, onBackground = Palette.Text,
    surface = Palette.Surface, onSurface = Palette.Text,
    surfaceVariant = Palette.SurfaceHi, onSurfaceVariant = Palette.Muted,
    secondaryContainer = Palette.SurfaceHi, onSecondaryContainer = Palette.Text,
    outline = Color(0xFF2A3753),
)

private val type = Typography(
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 28.sp, letterSpacing = (-0.5).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    bodySmall = TextStyle(fontSize = 12.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 1.sp),
)

@Composable
fun AtcTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = type, content = content)
}
