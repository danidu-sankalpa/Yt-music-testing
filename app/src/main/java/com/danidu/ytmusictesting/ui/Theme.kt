package com.danidu.ytmusictesting

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** The palette: black base, sage green, cream and a touch of gold. */
object Ink {
    val Black = Color(0xFF050605)
    val Surface = Color(0xFF111412)
    val SurfaceHigh = Color(0xFF1A1E1B)
    val Mint = Color(0xFF7EF4D9)
    val MintDeep = Color(0xFF0E4D45)
    val Cream = Color(0xFFF2EFE6)
    val Muted = Color(0xFF9AA39D)
    val Gold = Color(0xFFF0C987)
    val Hairline = Color(0x1FFFFFFF)
}

private val base = Typography()

private val AppTypography = base.copy(
    headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.Bold, fontSize = 34.sp, letterSpacing = (-0.5).sp),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 22.sp),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    labelSmall = base.labelSmall.copy(letterSpacing = 2.sp),
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Ink.Mint,
            onPrimary = Ink.Black,
            secondary = Ink.Gold,
            background = Ink.Black,
            onBackground = Ink.Cream,
            surface = Ink.Surface,
            onSurface = Ink.Cream,
            surfaceVariant = Ink.SurfaceHigh,
            onSurfaceVariant = Ink.Muted,
        ),
        typography = AppTypography,
        content = content,
    )
}
