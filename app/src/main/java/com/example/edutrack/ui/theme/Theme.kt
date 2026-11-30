package com.example.edutrack.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val LightScheme = lightColorScheme(
    primary = Color(0xFF5B3FE0),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE6DFFF),
    onPrimaryContainer = Color(0xFF1B0F63),
    secondary = Color(0xFF00897B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCDF7F0),
    onSecondaryContainer = Color(0xFF00403A),
    tertiary = Color(0xFFD97B00),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE7C2),
    onTertiaryContainer = Color(0xFF4A2A00),
    background = Aurora.Lavender,
    onBackground = Color(0xFF1B1730),
    surface = Color(0xFFFBF9FF),
    onSurface = Color(0xFF1B1730),
    surfaceVariant = Color(0xFFEAE5FA),
    onSurfaceVariant = Color(0xFF4B4565),
    outline = Color(0xFF7C7596),
    outlineVariant = Color(0xFFCFC8E8),
    error = Color(0xFFD7263D),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD9),
    onErrorContainer = Color(0xFF410006),
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFFB9A8FF),
    onPrimary = Color(0xFF2B1A8A),
    primaryContainer = Color(0xFF42309F),
    onPrimaryContainer = Color(0xFFE6DFFF),
    secondary = Color(0xFF5FE3D0),
    onSecondary = Color(0xFF00382F),
    secondaryContainer = Color(0xFF00544A),
    onSecondaryContainer = Color(0xFFCDF7F0),
    tertiary = Color(0xFFFFC46B),
    onTertiary = Color(0xFF442700),
    tertiaryContainer = Color(0xFF633A00),
    onTertiaryContainer = Color(0xFFFFE7C2),
    background = Aurora.Ink,
    onBackground = Color(0xFFE9E5FA),
    surface = Color(0xFF16122E),
    onSurface = Color(0xFFE9E5FA),
    surfaceVariant = Color(0xFF2A2547),
    onSurfaceVariant = Color(0xFFC9C3E3),
    outline = Color(0xFF938DB0),
    outlineVariant = Color(0xFF3B3560),
    error = Color(0xFFFF8A94),
    onError = Color(0xFF5C0012),
    errorContainer = Color(0xFF7D1426),
    onErrorContainer = Color(0xFFFFDAD9),
)

private val EduShapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(32.dp),
)

@Composable
fun EduTrackTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkScheme else LightScheme

    // Make status-bar icons readable on both themes.
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = Color.Transparent.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = EduTypography,
        shapes = EduShapes,
        content = content,
    )
}
