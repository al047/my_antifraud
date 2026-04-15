package com.example.my_antifraud.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary          = Red500,
    onPrimary        = White,
    primaryContainer = Red200,
    onPrimaryContainer = Red700,
    secondary        = Red700,
    onSecondary      = White,
    background       = Cream,
    onBackground     = Red900,
    surface          = White,
    onSurface        = Red900,
    surfaceVariant   = Red50,
    onSurfaceVariant = Red700,
    error            = DangerRed,
    onError          = White,
)

private val DarkColorScheme = darkColorScheme(
    primary          = RedDark,
    onPrimary        = Red900,
    primaryContainer = Red700,
    onPrimaryContainer = Red50,
    secondary        = Red200,
    onSecondary      = Red900,
    background       = SurfaceDark,
    onBackground     = Red50,
    surface          = SurfaceDark,
    onSurface        = Red50,
    surfaceVariant   = Red900,
    onSurfaceVariant = Red200,
    error            = DangerRed,
    onError          = White,
)

@Composable
fun My_AntiFraudTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.primary.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography  = Typography,
        content     = content
    )
}
