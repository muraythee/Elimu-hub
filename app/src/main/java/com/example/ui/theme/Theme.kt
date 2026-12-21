package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = SavannahTeal,
    onPrimary = Color.White,
    primaryContainer = SavannahTealContainer,
    onPrimaryContainer = OnSavannahTealContainer,
    secondary = RiftOchre,
    onSecondary = Color.White,
    secondaryContainer = RiftOchreContainer,
    onSecondaryContainer = OnRiftOchreContainer,
    tertiary = Terracotta,
    onTertiary = Color.White,
    tertiaryContainer = TerracottaContainer,
    onTertiaryContainer = OnTerracottaContainer,
    background = ParchmentBackground,
    onBackground = InkPrimary,
    surface = LinenSurface,
    onSurface = InkPrimary,
    surfaceVariant = SandSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = WarmOutline,
    outlineVariant = WarmOutlineVariant,
    error = Color(0xFFB3261E),
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkTealPrimary,
    onPrimary = DarkOnTealPrimary,
    primaryContainer = DarkTealContainer,
    onPrimaryContainer = Color(0xFFC5F4EC),
    secondary = DarkOchreSecondary,
    onSecondary = Color(0xFF3E2400),
    secondaryContainer = Color(0xFF563704),
    onSecondaryContainer = Color(0xFFFDEBC8),
    tertiary = DarkTerracottaTertiary,
    onTertiary = Color(0xFF471808),
    tertiaryContainer = Color(0xFF6B2810),
    onTertiaryContainer = Color(0xFFFFDDD0),
    background = DarkForestBackground,
    onBackground = DarkInkPrimary,
    surface = DarkForestSurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkForestSurfaceVariant,
    onSurfaceVariant = DarkInkSecondary,
    outline = DarkForestOutline,
    outlineVariant = Color(0xFF213632)
)

val ElimuShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ElimuHubTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ElimuTypography,
        shapes = ElimuShapes,
        content = content
    )
}
