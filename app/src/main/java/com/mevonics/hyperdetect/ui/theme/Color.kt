package com.mevonics.hyperdetect.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * SPECTRA_AI palette.
 *
 * The interface is a single committed dark "terminal" look — the mockups have no
 * light variant, so rather than fake one we keep one authoritative palette and
 * let the Settings screen switch density/contrast instead of hue.
 */
object Spectra {

    // ---- Ground ------------------------------------------------------------
    /** Deepest background, behind everything. */
    val Void = Color(0xFF07070B)
    /** Default screen background. */
    val Abyss = Color(0xFF0A0A0F)
    /** Chrome: top bar, bottom bar. Slightly blue-shifted from the body. */
    val Chrome = Color(0xFF0B0F17)

    // ---- Surfaces ----------------------------------------------------------
    val Surface = Color(0xFF141419)
    val SurfaceRaised = Color(0xFF1B1B22)
    val SurfaceSunken = Color(0xFF101014)
    val Border = Color(0xFF26262F)
    val BorderSoft = Color(0xFF1E1E26)

    // ---- Neon accents ------------------------------------------------------
    /** Primary accent. Used for active state, data, and the "live" pulse. */
    val Cyan = Color(0xFF22E6FF)
    val CyanDim = Color(0xFF0E7C8C)
    val CyanGlow = Color(0x3322E6FF)

    /** Secondary accent. Reserved for model/latent-space concepts. */
    val Violet = Color(0xFF8B5CF6)
    val VioletDeep = Color(0xFF6D28D9)
    val VioletGlow = Color(0x338B5CF6)

    // ---- Semantic ----------------------------------------------------------
    /** Anomaly / critical. Deliberately salmon, not fire-engine red — the mockups
     *  keep alerts readable against near-black without screaming. */
    val Alert = Color(0xFFF87171)
    val AlertDim = Color(0xFF7F2D2D)
    val Warn = Color(0xFFFBBF24)
    val Ok = Color(0xFF34D399)

    // ---- Text --------------------------------------------------------------
    val TextPrimary = Color(0xFFF4F6F8)
    val TextSecondary = Color(0xFF9AA3AE)
    val TextTertiary = Color(0xFF5F6773)
    val TextOnAccent = Color(0xFF04141A)

    // ---- Gradients ---------------------------------------------------------
    /** The signature cyan -> violet sweep used on primary CTAs. */
    val AccentSweep = Brush.horizontalGradient(listOf(Cyan, VioletDeep))
    val AccentSweepSoft = Brush.horizontalGradient(listOf(Cyan.copy(alpha = 0.85f), Violet))

    /** Page wash: a barely-there violet bloom at the top of scrolling screens. */
    val PageWash = Brush.verticalGradient(
        0f to Color(0xFF12101E),
        0.45f to Abyss,
        1f to Void,
    )

    /** Card wash used on "hero" panels so they lift off the flat background. */
    val PanelWash = Brush.verticalGradient(listOf(Color(0xFF17171F), Color(0xFF101016)))

    /** Behind the splash / auth screens. */
    val GatewayWash = Brush.radialGradient(
        colors = listOf(Color(0xFF0E2630), Color(0xFF0A0A12), Void),
        radius = 1400f,
    )

    /** Spectral ramp for heatmaps and the 400–1000nm charts. */
    val SpectralRamp = listOf(
        Color(0xFF3B1F7A),
        Color(0xFF1D4ED8),
        Color(0xFF06B6D4),
        Color(0xFF22C55E),
        Color(0xFFFACC15),
        Color(0xFFF97316),
        Color(0xFFEF4444),
    )
}
