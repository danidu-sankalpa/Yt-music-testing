package com.danidu.ytmusictesting

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Orange = Color(0xFFFF7A1A)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Orange,
            onPrimary = Color.Black,
            background = Color(0xFF0B0B0B),
            onBackground = Color.White,
            surface = Color(0xFF161616),
            onSurface = Color.White,
            surfaceVariant = Color(0xFF222222),
            onSurfaceVariant = Color(0xFFB5B5B5),
        ),
        content = content,
    )
}
