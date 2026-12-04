// filepath: app/src/main/java/com/onemusic/app/ui/theme/Color.kt
package com.onemusic.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color

private val darkColorScheme = darkColorScheme(
    primary = Color(0xFF669DF6),
    secondary = Color(0xFFCC48C4),
    background = Color(0xFF121212),
    surface = Color(0xFF1E1E1E)
)

private val lightColorScheme = lightColorScheme(
    primary = Color(0xFF669DF6),
    secondary = Color(0xFFCC48C4),
    background = Color(0xFFF5F5F5),
    surface = Color(Color.White)
)

@Composable
fun ColorScheme(useDynamicColor: Boolean = true): androidx.compose.material3.ColorScheme {
    val colorScheme = when {
        useDynamicColor && isSystemInDarkTheme() -> dynamicDarkColorScheme()
        useDynamicColor -> dynamicLightColorScheme()
        else -> if (isSystemInDarkTheme()) darkColorScheme else lightColorScheme
    }
    SideEffect {
        // no-op placeholder to keep signature meaningful
    }
    return colorScheme
}
