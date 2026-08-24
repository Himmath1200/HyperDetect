package com.mevonics.hyperdetect.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

val SpectraShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private val SpectraColorScheme = darkColorScheme(
    primary = Spectra.Cyan,
    onPrimary = Spectra.TextOnAccent,
    primaryContainer = Spectra.CyanDim,
    onPrimaryContainer = Spectra.TextPrimary,

    secondary = Spectra.Violet,
    onSecondary = Spectra.TextPrimary,
    secondaryContainer = Spectra.VioletDeep,
    onSecondaryContainer = Spectra.TextPrimary,

    tertiary = Spectra.Ok,
    onTertiary = Spectra.TextOnAccent,

    background = Spectra.Abyss,
    onBackground = Spectra.TextPrimary,

    surface = Spectra.Surface,
    onSurface = Spectra.TextPrimary,
    surfaceVariant = Spectra.SurfaceRaised,
    onSurfaceVariant = Spectra.TextSecondary,

    error = Spectra.Alert,
    onError = Spectra.TextOnAccent,

    outline = Spectra.Border,
    outlineVariant = Spectra.BorderSoft,

    scrim = Spectra.Void,
)

@Composable
fun HyperDetectTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            // Edge-to-edge with light icons: the palette is dark everywhere, so this
            // never needs to flip.
            WindowCompat.setDecorFitsSystemWindows(window, false)
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = SpectraColorScheme,
        typography = SpectraTypography,
        shapes = SpectraShapes,
        content = content,
    )
}
