package com.icegps.multiclock.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val LightColors = lightColorScheme(
    primary = Color(0xFF1E4D6B),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF4E6070),
    background = Color(0xFFF6F4F1),
    surface = Color(0xFFF6F4F1),
    surfaceContainer = Color(0xFFE7E4DE),
    onSurface = Color(0xFF1C1B19),
    onSurfaceVariant = Color(0xFF5C5852),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9FCBE6),
    onPrimary = Color(0xFF00344A),
    secondary = Color(0xFFB7C8D4),
    background = Color(0xFF121417),
    surface = Color(0xFF121417),
    surfaceContainer = Color(0xFF2A3036),
    onSurface = Color(0xFFE6E1E5),
    onSurfaceVariant = Color(0xFFC6C2BC),
)

@Composable
fun MultiClockTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val colors = when {
        Build.VERSION.SDK_INT >= 31 && dark -> dynamicDarkColorScheme(context)
        Build.VERSION.SDK_INT >= 31 -> dynamicLightColorScheme(context)
        dark -> DarkColors
        else -> LightColors
    }
    MaterialTheme(colorScheme = colors, content = content)
}
