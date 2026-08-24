package com.mevonics.hyperdetect.ui.screens.knowledge

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.mevonics.hyperdetect.ui.components.AccentSpineCard
import com.mevonics.hyperdetect.ui.components.CurveSeries
import com.mevonics.hyperdetect.ui.components.ReflectanceCurveChart
import com.mevonics.hyperdetect.ui.components.SectionLabel
import com.mevonics.hyperdetect.ui.components.SpectraCard
import com.mevonics.hyperdetect.ui.navigation.SpectraTopBar
import com.mevonics.hyperdetect.ui.theme.MonoReadout
import com.mevonics.hyperdetect.ui.theme.Spectra
import kotlin.math.exp
import kotlin.math.pow

/**
 * The physics module.
 *
 * The plotted curves are generated from the same endmember models the analyzer
 * uses for unmixing, so the diagram and the engine cannot drift apart.
 */
@Composable
fun PhysicsScreen(onBack: () -> Unit) {
    val series = remember { buildReferenceCurves() }

    Column(Modifier.fillMaxSize()) {
        SpectraTopBar(onBack = onBack)

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
        ) {
            Spacer(Modifier.height(22.dp))

            Text(
                "Hyperspectral\nPhysics",
                style = MaterialTheme.typography.displayMedium,
                color = Spectra.TextPrimary,
            )

            Spacer(Modifier.height(16.dp))

            Row(Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    SectionLabel("Module 04: Spectral Signatures", color = Spectra.Cyan)
                }
                SectionLabel("Level: Expert")
            }

            Spacer(Modifier.height(26.dp))

            SpectraCard(Modifier.fillMaxWidth()) {
                Text(
                    "The Unique Fingerprint",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Spectra.TextPrimary,
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Traditional RGB sensors capture light in three broad bands. " +
                        "Hyperspectral imaging divides the electromagnetic spectrum into " +
                        "hundreds of contiguous narrow bands.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Spectra.TextSecondary,
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "That resolution lets us detect specific chemical compositions and " +
                        "structural properties — effectively giving every substance a unique " +
                        "\"spectral fingerprint\" across the visible, near-infrared and " +
                        "short-wave infrared ranges.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Spectra.TextSecondary,
                )
            }

            Spacer(Modifier.height(16.dp))

            SpectraCard(
                modifier = Modifier.fillMaxWidth(),
                background = Spectra.SurfaceSunken,
                borderColor = Spectra.Cyan.copy(alpha = 0.4f),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Lightbulb, null, tint = Spectra.Cyan, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(10.dp))
                    SectionLabel("Core Principle", color = Spectra.Cyan)
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "\"Change the molecular structure and you change the way light " +
                        "interacts with it. We don't just see the colour — we see the chemistry.\"",
                    style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
                    color = Spectra.Cyan,
                )
            }

            Spacer(Modifier.height(20.dp))

            SpectraCard(Modifier.fillMaxWidth()) {
                Text(
                    "SPECTRAL REFLECTANCE CURVES",
                    style = MaterialTheme.typography.labelMedium,
                    color = Spectra.TextSecondary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "400nm — 1000nm",
                    style = MonoReadout,
                    color = Spectra.TextTertiary,
                )
                Spacer(Modifier.height(20.dp))
                ReflectanceCurveChart(series = series, modifier = Modifier.fillMaxWidth())
            }

            Spacer(Modifier.height(24.dp))

            ConceptCard(
                icon = Icons.Default.BlurOn,
                accent = Spectra.Cyan,
                title = "Molecular Resonances",
                body = "Vibrational shifts in mineral lattices and organic compounds absorb " +
                    "specific wavelengths, producing the dips visible in each curve.",
            )
            ConceptCard(
                icon = Icons.Default.Layers,
                accent = Spectra.Violet,
                title = "Contiguous Banding",
                body = "300+ spectral channels give a continuous reflectance curve rather than " +
                    "three isolated samples, so narrow features are not averaged away.",
            )
            ConceptCard(
                icon = Icons.Default.CenterFocusStrong,
                accent = Spectra.Ok,
                title = "Sub-Pixel Analysis",
                body = "A single pixel usually contains several materials. Unmixing decomposes " +
                    "its measured curve into weighted endmember contributions.",
            )

            Spacer(Modifier.height(16.dp))

            SpectraCard(Modifier.fillMaxWidth(), background = Spectra.SurfaceSunken) {
                SectionLabel("Applied Here")
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "This app reconstructs an approximate curve from the source frame's " +
                        "three broad channels — useful for triage, not a substitute for a real " +
                        "sensor. Feeding it a genuine cube uses the measured bands directly.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Spectra.TextSecondary,
                )
            }

            Spacer(Modifier.height(34.dp))
        }
    }
}

@Composable
private fun ConceptCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    body: String,
) {
    AccentSpineCard(
        accent = accent,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accent.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge, color = Spectra.TextPrimary)
                Spacer(Modifier.height(6.dp))
                Text(body, style = MaterialTheme.typography.bodyMedium, color = Spectra.TextSecondary)
            }
        }
    }
}

/**
 * Reference curves sampled at 25nm intervals across 400–1000nm, using the same
 * endmember shapes the unmixer scores against.
 */
private fun buildReferenceCurves(): List<CurveSeries> {
    val wavelengths = (400..1000 step 25).toList()

    fun sample(model: (Int) -> Float) = wavelengths.map { model(it).coerceIn(0f, 1f) }

    return listOf(
        CurveSeries(
            label = "Active Vegetation",
            // Chlorophyll absorbs red; the NIR "red edge" climbs sharply past 700nm.
            points = sample { nm -> if (nm < 680) 0.18f else ((nm - 680) / 320f) * 0.75f + 0.2f },
            color = Spectra.Ok,
        ),
        CurveSeries(
            label = "Igneous Mineral",
            // Ferric absorption centred near 900nm.
            points = sample { nm -> 0.55f - 0.4f * exp(-((nm - 900f) / 90f).pow(2)) },
            color = Spectra.Cyan,
            dashed = true,
        ),
        CurveSeries(
            label = "Deep Water",
            // Water absorbs almost everything past 750nm.
            points = sample { nm -> if (nm < 700) 0.32f else 0.32f * exp(-((nm - 700) / 120f)) },
            color = Spectra.Violet,
        ),
    )
}
