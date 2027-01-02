package com.sirisakboy.ecuobd2.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val CalmDarkColorScheme = darkColorScheme(
    primary = MbLavender,
    onPrimary = MbOnLavender,
    primaryContainer = MbSurfaceRaised,
    onPrimaryContainer = MbLavenderSoft,
    secondary = MbSky,
    onSecondary = MbOnLavender,
    secondaryContainer = MbSurfaceSunken,
    onSecondaryContainer = MbSky,
    tertiary = MbMint,
    onTertiary = MbOnLavender,
    background = MbBgTop,
    onBackground = MbText,
    surface = MbSurface,
    onSurface = MbText,
    surfaceVariant = MbSurfaceSunken,
    onSurfaceVariant = MbTextMuted,
    outline = MbLine,
    outlineVariant = MbLineStrong,
    error = MbPeach,
    onError = MbOnLavender
)

private val CalmShapes = Shapes(
    small = RoundedCornerShape(12.dp),   // Inputs
    medium = RoundedCornerShape(14.dp),  // Buttons
    large = RoundedCornerShape(20.dp),   // Cards
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun EcuObd2Theme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = MbBgTop.toArgb()
                window.navigationBarColor = MbBgBottom.toArgb()
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = CalmDarkColorScheme,
        typography = Typography,
        shapes = CalmShapes,
        content = content
    )
}
