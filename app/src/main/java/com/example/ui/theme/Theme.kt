package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class ThemeMode(val label: String, val shortLabel: String) {
    SYSTEM("Follow System", "System"),
    LIGHT("Light Mode", "Light"),
    DARK("Night Mode", "Night");

    companion object {
        fun fromRaw(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class ColorPalettePreset(
    val label: String,
    val swatchLight: Color,
    val swatchDark: Color
) {
    DYNAMIC("System", Color(0xFF475569), Color(0xFFCBD5E1)),
    RAINBOW("Rainbow", Color(0xFF7C3AED), Color(0xFFC4B5FD)),
    INDIGO("Highland", Color(0xFF3730A3), Color(0xFFA5B4FC)),
    TERRACOTTA("Rift", Terracotta, DarkTerracottaTertiary),
    OCEAN("Victoria", Color(0xFF155E75), Color(0xFF67E8F9)),
    EMERALD("Mt. Kenya", Color(0xFF166534), Color(0xFF86EFAC)),
    SAVANNAH("Savannah", SavannahTeal, DarkTealPrimary);

    companion object {
        fun fromRaw(raw: String?): ColorPalettePreset =
            entries.firstOrNull { it.name == raw } ?: DYNAMIC
    }
}

val LocalIsDarkTheme = compositionLocalOf { false }
val LocalRainbowHue = compositionLocalOf<Float?> { null }

// 1. Savannah Teal (Default signature palette)
private val SavannahLight = lightColorScheme(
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
    background = Color(0xFFF8F6F2),
    onBackground = InkPrimary,
    surface = LinenSurface,
    onSurface = InkPrimary,
    surfaceVariant = Color(0xFFF0ECE4),
    onSurfaceVariant = InkSecondary,
    outline = WarmOutline,
    outlineVariant = Color(0xFFE7E1D6),
    error = Color(0xFFB3261E),
    onError = Color.White
)

private val SavannahDark = darkColorScheme(
    primary = DarkTealPrimary,
    onPrimary = DarkOnTealPrimary,
    primaryContainer = DarkTealContainer,
    onPrimaryContainer = Color(0xFFC5F4EC),
    secondary = DarkOchreSecondary,
    onSecondary = Color(0xFF3E2400),
    secondaryContainer = Color(0xFF4A3107),
    onSecondaryContainer = Color(0xFFFDEBC8),
    tertiary = DarkTerracottaTertiary,
    onTertiary = Color(0xFF471808),
    tertiaryContainer = Color(0xFF6B2810),
    onTertiaryContainer = Color(0xFFFFDDD0),
    background = Color(0xFF0C1413),
    onBackground = DarkInkPrimary,
    surface = Color(0xFF131F1D),
    onSurface = DarkInkPrimary,
    surfaceVariant = Color(0xFF1C2C29),
    onSurfaceVariant = DarkInkSecondary,
    outline = DarkForestOutline,
    outlineVariant = Color(0xFF213430)
)

// 2. Lake Victoria (Ocean Blue / Teal)
private val OceanLight = lightColorScheme(
    primary = Color(0xFF155E75),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCFFAFE),
    onPrimaryContainer = Color(0xFF083344),
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = Color(0xFF0D9488),
    onTertiary = Color.White,
    background = Color(0xFFF5F8FA),
    onBackground = Color(0xFF0F1E26),
    surface = Color.White,
    onSurface = Color(0xFF0F1E26),
    surfaceVariant = Color(0xFFE9F0F4),
    onSurfaceVariant = Color(0xFF415560),
    outline = Color(0xFFCBD7DF),
    outlineVariant = Color(0xFFDFEAEE)
)

private val OceanDark = darkColorScheme(
    primary = Color(0xFF67E8F9),
    onPrimary = Color(0xFF083344),
    primaryContainer = Color(0xFF164E63),
    onPrimaryContainer = Color(0xFFCFFAFE),
    secondary = Color(0xFF7DD3FC),
    onSecondary = Color(0xFF082F49),
    secondaryContainer = Color(0xFF0C4A6E),
    onSecondaryContainer = Color(0xFFE0F2FE),
    tertiary = Color(0xFF5EEAD4),
    background = Color(0xFF0B1317),
    onBackground = Color(0xFFE8F3F7),
    surface = Color(0xFF121E24),
    onSurface = Color(0xFFE8F3F7),
    surfaceVariant = Color(0xFF1A2A32),
    onSurfaceVariant = Color(0xFFA8C1CB),
    outline = Color(0xFF28424D),
    outlineVariant = Color(0xFF1F343D)
)

// 3. Rift Terracotta (Warm Earth)
private val TerracottaLight = lightColorScheme(
    primary = Color(0xFFA84624),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFADDD2),
    onPrimaryContainer = Color(0xFF431606),
    secondary = Color(0xFF8C6239),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF5E6D3),
    onSecondaryContainer = Color(0xFF3A240E),
    tertiary = Color(0xFF2F6F5E),
    onTertiary = Color.White,
    background = Color(0xFFFAF6F2),
    onBackground = Color(0xFF261A15),
    surface = Color.White,
    onSurface = Color(0xFF261A15),
    surfaceVariant = Color(0xFFF3EAE3),
    onSurfaceVariant = Color(0xFF5D4B43),
    outline = Color(0xFFDDCEC5),
    outlineVariant = Color(0xFFEDE2DA)
)

private val TerracottaDark = darkColorScheme(
    primary = Color(0xFFF5A082),
    onPrimary = Color(0xFF4A1806),
    primaryContainer = Color(0xFF6B2810),
    onPrimaryContainer = Color(0xFFFFDDD0),
    secondary = Color(0xFFE2BE94),
    onSecondary = Color(0xFF3B2610),
    secondaryContainer = Color(0xFF52361A),
    onSecondaryContainer = Color(0xFFF8E7D2),
    tertiary = Color(0xFF7AD0B8),
    background = Color(0xFF16100D),
    onBackground = Color(0xFFF5EBE6),
    surface = Color(0xFF201814),
    onSurface = Color(0xFFF5EBE6),
    surfaceVariant = Color(0xFF2D221D),
    onSurfaceVariant = Color(0xFFCBB8AE),
    outline = Color(0xFF473730),
    outlineVariant = Color(0xFF382A24)
)

// 4. Highland Indigo
private val IndigoLight = lightColorScheme(
    primary = Color(0xFF3730A3),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E7FF),
    onPrimaryContainer = Color(0xFF1E1B4B),
    secondary = Color(0xFF4F46E5),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEEF2FF),
    onSecondaryContainer = Color(0xFF312E81),
    tertiary = Color(0xFF0F766E),
    onTertiary = Color.White,
    background = Color(0xFFF6F7FB),
    onBackground = Color(0xFF15172B),
    surface = Color.White,
    onSurface = Color(0xFF15172B),
    surfaceVariant = Color(0xFFECEEF6),
    onSurfaceVariant = Color(0xFF4A4E69),
    outline = Color(0xFFD0D4E4),
    outlineVariant = Color(0xFFE4E7F2)
)

private val IndigoDark = darkColorScheme(
    primary = Color(0xFFA5B4FC),
    onPrimary = Color(0xFF1E1B4B),
    primaryContainer = Color(0xFF312E81),
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = Color(0xFFC7D2FE),
    onSecondary = Color(0xFF1E1B4B),
    secondaryContainer = Color(0xFF282564),
    onSecondaryContainer = Color(0xFFE0E7FF),
    tertiary = Color(0xFF5EEAD4),
    background = Color(0xFF0D0E18),
    onBackground = Color(0xFFECEEFF),
    surface = Color(0xFF151726),
    onSurface = Color(0xFFECEEFF),
    surfaceVariant = Color(0xFF1F2236),
    onSurfaceVariant = Color(0xFFB3B8D4),
    outline = Color(0xFF313552),
    outlineVariant = Color(0xFF262942)
)

// 5. Mount Kenya Emerald
private val EmeraldLight = lightColorScheme(
    primary = Color(0xFF166534),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCFCE7),
    onPrimaryContainer = Color(0xFF052E16),
    secondary = Color(0xFF15803D),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFECFDF5),
    onSecondaryContainer = Color(0xFF14532D),
    tertiary = Color(0xFFB45309),
    onTertiary = Color.White,
    background = Color(0xFFF6F9F6),
    onBackground = Color(0xFF112117),
    surface = Color.White,
    onSurface = Color(0xFF112117),
    surfaceVariant = Color(0xFFE9F0EA),
    onSurfaceVariant = Color(0xFF425949),
    outline = Color(0xFFC9DACB),
    outlineVariant = Color(0xFFE0EAE1)
)

private val EmeraldDark = darkColorScheme(
    primary = Color(0xFF86EFAC),
    onPrimary = Color(0xFF052E16),
    primaryContainer = Color(0xFF14532D),
    onPrimaryContainer = Color(0xFFDCFCE7),
    secondary = Color(0xFF6EE7B7),
    onSecondary = Color(0xFF064E3B),
    secondaryContainer = Color(0xFF0D422A),
    onSecondaryContainer = Color(0xFFD1FAE5),
    tertiary = Color(0xFFFCD34D),
    background = Color(0xFF0B140E),
    onBackground = Color(0xFFEAF5EC),
    surface = Color(0xFF121F17),
    onSurface = Color(0xFFEAF5EC),
    surfaceVariant = Color(0xFF1B2C21),
    onSurfaceVariant = Color(0xFFABC4B2),
    outline = Color(0xFF2B4533),
    outlineVariant = Color(0xFF213627)
)

val ElimuShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

private fun wrapHue(h: Float): Float = ((h % 360f) + 360f) % 360f

private fun buildRainbowColorScheme(hue: Float, darkTheme: Boolean): ColorScheme {
    val h1 = wrapHue(hue)
    val h2 = wrapHue(hue + 38f)
    val h3 = wrapHue(hue + 145f)
    return if (darkTheme) {
        darkColorScheme(
            primary = Color.hsl(h1, 0.72f, 0.72f),
            onPrimary = Color.hsl(h1, 0.55f, 0.12f),
            primaryContainer = Color.hsl(h1, 0.45f, 0.24f),
            onPrimaryContainer = Color.hsl(h1, 0.80f, 0.90f),
            secondary = Color.hsl(h2, 0.65f, 0.72f),
            onSecondary = Color.hsl(h2, 0.55f, 0.14f),
            secondaryContainer = Color.hsl(h2, 0.40f, 0.22f),
            onSecondaryContainer = Color.hsl(h2, 0.75f, 0.90f),
            tertiary = Color.hsl(h3, 0.62f, 0.70f),
            onTertiary = Color.hsl(h3, 0.50f, 0.14f),
            tertiaryContainer = Color.hsl(h3, 0.38f, 0.24f),
            onTertiaryContainer = Color.hsl(h3, 0.70f, 0.90f),
            background = Color.hsl(h1, 0.18f, 0.07f),
            onBackground = Color(0xFFF1F3F5),
            surface = Color.hsl(h1, 0.18f, 0.10f),
            onSurface = Color(0xFFF1F3F5),
            surfaceVariant = Color.hsl(h1, 0.18f, 0.16f),
            onSurfaceVariant = Color(0xFFC2C8D1),
            outline = Color.hsl(h1, 0.16f, 0.28f),
            outlineVariant = Color.hsl(h1, 0.14f, 0.20f)
        )
    } else {
        lightColorScheme(
            primary = Color.hsl(h1, 0.72f, 0.34f),
            onPrimary = Color.White,
            primaryContainer = Color.hsl(h1, 0.70f, 0.92f),
            onPrimaryContainer = Color.hsl(h1, 0.70f, 0.16f),
            secondary = Color.hsl(h2, 0.68f, 0.38f),
            onSecondary = Color.White,
            secondaryContainer = Color.hsl(h2, 0.65f, 0.92f),
            onSecondaryContainer = Color.hsl(h2, 0.65f, 0.18f),
            tertiary = Color.hsl(h3, 0.60f, 0.36f),
            onTertiary = Color.White,
            tertiaryContainer = Color.hsl(h3, 0.55f, 0.92f),
            onTertiaryContainer = Color.hsl(h3, 0.60f, 0.16f),
            background = Color.hsl(h1, 0.22f, 0.975f),
            onBackground = Color(0xFF171A21),
            surface = Color.White,
            onSurface = Color(0xFF171A21),
            surfaceVariant = Color.hsl(h1, 0.22f, 0.93f),
            onSurfaceVariant = Color(0xFF4D5462),
            outline = Color.hsl(h1, 0.16f, 0.78f),
            outlineVariant = Color.hsl(h1, 0.16f, 0.88f)
        )
    }
}

private fun resolveColorScheme(
    preset: ColorPalettePreset,
    darkTheme: Boolean,
    dynamicScheme: ColorScheme?,
    rainbowHue: Float
): ColorScheme = when (preset) {
    ColorPalettePreset.DYNAMIC -> dynamicScheme ?: if (darkTheme) IndigoDark else IndigoLight
    ColorPalettePreset.RAINBOW -> buildRainbowColorScheme(rainbowHue, darkTheme)
    ColorPalettePreset.SAVANNAH -> if (darkTheme) SavannahDark else SavannahLight
    ColorPalettePreset.OCEAN -> if (darkTheme) OceanDark else OceanLight
    ColorPalettePreset.TERRACOTTA -> if (darkTheme) TerracottaDark else TerracottaLight
    ColorPalettePreset.INDIGO -> if (darkTheme) IndigoDark else IndigoLight
    ColorPalettePreset.EMERALD -> if (darkTheme) EmeraldDark else EmeraldLight
}

@Composable
fun ElimuHubTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    colorPalette: ColorPalettePreset = ColorPalettePreset.DYNAMIC,
    rainbowAutoShift: Boolean = true,
    rainbowHue: Float = 200f,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val dynamicScheme = if (colorPalette == ColorPalettePreset.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else null

    val effectiveHue = if (colorPalette == ColorPalettePreset.RAINBOW && rainbowAutoShift) {
        val transition = rememberInfiniteTransition(label = "rainbow_hue_shift")
        val animated by transition.animateFloat(
            initialValue = rainbowHue,
            targetValue = rainbowHue + 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "rainbow_hue"
        )
        wrapHue(animated)
    } else {
        wrapHue(rainbowHue)
    }

    val colorScheme = resolveColorScheme(colorPalette, darkTheme, dynamicScheme, effectiveHue)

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

    CompositionLocalProvider(
        LocalIsDarkTheme provides darkTheme,
        LocalRainbowHue provides if (colorPalette == ColorPalettePreset.RAINBOW) effectiveHue else null
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ElimuTypography,
            shapes = ElimuShapes,
            content = content
        )
    }
}
