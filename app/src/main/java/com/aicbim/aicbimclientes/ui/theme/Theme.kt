package com.aicbim.aicbimclientes.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val AicLightColorScheme = lightColorScheme(
    primary = AicNavy,
    onPrimary = Color.White,
    primaryContainer = AicTealSoft,
    onPrimaryContainer = AicNavy,
    secondary = AicTealDeep,
    onSecondary = Color.White,
    secondaryContainer = AicTealSoft,
    onSecondaryContainer = AicNavy,
    tertiary = AicSilver,
    onTertiary = AicNavy,
    background = AicBackground,
    onBackground = AicTextDark,
    surface = AicSurface,
    onSurface = AicTextDark,
    surfaceVariant = AicSurfaceSubtle,
    onSurfaceVariant = AicTextMuted,
    outline = AicBorderStrong,
    outlineVariant = AicBorder,
    error = AicCritical,
    onError = Color.White
)

@Composable
fun AICBIMClientesTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            // Barra de estado transparente para que el degradado cubra hasta el borde
            window.statusBarColor = Color.Transparent.toArgb()
            window.navigationBarColor = AicSurface.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }
    }

    MaterialTheme(
        colorScheme = AicLightColorScheme,
        typography = Typography,
        content = content
    )
}


@Composable
fun AicStatusBarIcons(darkIcons: Boolean) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        val window = (view.context as Activity).window
        SideEffect {
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = darkIcons
        }
        DisposableEffect(Unit) {
            onDispose {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
            }
        }
    }
}