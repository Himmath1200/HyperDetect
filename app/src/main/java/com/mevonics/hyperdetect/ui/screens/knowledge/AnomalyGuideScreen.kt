package com.mevonics.hyperdetect.ui.screens.knowledge

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.mevonics.hyperdetect.ui.components.CurveSeries
import com.mevonics.hyperdetect.ui.components.ReflectanceCurveChart
import com.mevonics.hyperdetect.ui.components.SectionLabel
import com.mevonics.hyperdetect.ui.components.SpectraCard
import com.mevonics.hyperdetect.ui.navigation.SpectraTopBar
import com.mevonics.hyperdetect.ui.theme.MonoReadout
import com.mevonics.hyperdetect.ui.theme.Spectra
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/**
 * Explains how the detector decides something is anomalous, using the two
 * curves it actually compares: a clean baseline and a deviating sample.
 */
@Composable
fun AnomalyGuideScreen(onBack: () -> Unit) {
    val baseline = remember { buildBaselineCurve() }
    val deviated = remember { buildDeviatedCurve() }

    Column(Modifier.fillMaxSize()) {
        SpectraTopBar(onBack = onBack)

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
        ) {
            Spacer(Modifier.height(22.dp))

            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .border(1.dp, Spectra.Cyan.copy(alpha = 0.4f), RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            ) {
                Text(
                    "TECHNICAL CONCEPT GUIDE",
                    style = MaterialTheme.typography.labelSmall,
                    color = Spectra.Cyan,
                )
            }

            Spacer(Modifier.height(18.dp))

            Text(
                "Anomaly Detection",
                style = MaterialTheme.typography.displayMedium,
                color = Spectra.TextPrimary,
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = "The core of the diagnostic: identifying spectral deviations that " +
                    "indicate material or structural change long before they become visible " +
                    "to the eye.",
                style = MaterialTheme.typography.bodyLarge,
                color = Spectra.TextSecondary,
            )

            Spacer(Modifier.height(28.dp))

            StageCard(
                index = "01",
                label = "Baseline",
                title = "Normal Patterns",
                body = "Models are trained on large volumes of clean spectral signatures to " +
                    "establish a mathematical baseline — the curve a healthy sample of this " +
                    "material should produce under these lighting conditions.",
                accent = Spectra.Cyan,
                icon = Icons.Default.Timeline,
                curves = listOf(
                    CurveSeries("Golden baseline", baseline, Spectra.Cyan),
                ),
            )

            Spacer(Modifier.height(16.dp))

            StageCard(
                index = "02",
                label = "Deviation",
                title = "Identifying Noise",
                body = "When new data arrives, the system flags outliers — irregular " +
                    "frequencies that break the established baseline. The magnitude of the " +
                    "break becomes the variance score shown on every scan.",
                accent = Spectra.Alert,
                icon = Icons.Default.WarningAmber,
                curves = listOf(
                    CurveSeries("Baseline", baseline, Spectra.TextTertiary, dashed = true),
                    CurveSeries("Observed", deviated, Spectra.Alert),
                ),
            )

            Spacer(Modifier.height(16.dp))

            SpectraCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Insights, null, tint = Spectra.Violet, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "How the score is computed",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Spectra.TextPrimary,
                    )
                }

                Spacer(Modifier.height(18.dp))

                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Spectra.Void)
                        .padding(16.dp),
                ) {
                    Text(
                        text = """
                            1. Continuum removal
                               depth[i] = (r[i-1] + r[i+1]) / 2 - r[i]

                            2. Absorption peak
                               peak = argmax(depth)

                            3. Structural variance
                               variance = stddev(r) / 0.25   (clamped 0..1)

                            4. Verdict
                               anomaly  if top_confidence >= threshold + 0.15
                               unclear  if any detection below that
                               normal   if no detection survives NMS
                        """.trimIndent(),
                        style = MonoReadout,
                        color = Spectra.Cyan,
                    )
                }

                Spacer(Modifier.height(16.dp))

                Text(
                    text = "Those four steps are implemented in SpectralAnalyzer and ScanEngine " +
                        "respectively — the numbers on the analysis screen come straight from them.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Spectra.TextSecondary,
                )
            }

            Spacer(Modifier.height(16.dp))

            SpectraCard(
                modifier = Modifier.fillMaxWidth(),
                background = Spectra.SurfaceSunken,
                borderColor = Spectra.Warn.copy(alpha = 0.4f),
            ) {
                SectionLabel("Reading the result honestly", color = Spectra.Warn)
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "A high confidence score means the detector matched a learned " +
                        "pattern strongly — not that the finding is real. Corroborate anything " +
                        "critical with a ground sample before acting on it.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Spectra.TextSecondary,
                )
            }

            Spacer(Modifier.height(34.dp))
        }
    }
}

@Composable
private fun StageCard(
    index: String,
    label: String,
    title: String,
    body: String,
    accent: androidx.compose.ui.graphics.Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    curves: List<CurveSeries>,
) {
    SpectraCard(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "$index / ${label.uppercase()}",
                style = MaterialTheme.typography.labelMedium,
                color = Spectra.TextTertiary,
            )
            Spacer(Modifier.weight(1f))
            Icon(icon, null, tint = accent, modifier = Modifier.size(19.dp))
        }

        Spacer(Modifier.height(16.dp))

        Text(title, style = MaterialTheme.typography.headlineMedium, color = Spectra.TextPrimary)
        Spacer(Modifier.height(12.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = Spectra.TextSecondary)

        Spacer(Modifier.height(20.dp))

        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Spectra.Void)
                .padding(14.dp),
        ) {
            ReflectanceCurveChart(series = curves, modifier = Modifier.fillMaxWidth())
        }
    }
}

/** A clean, gently sloping reference curve. */
private fun buildBaselineCurve(): List<Float> =
    (0..40).map { i -> 0.5f + sin(i / 6f) * 0.03f }

/** The same curve with a pronounced absorption feature injected. */
private fun buildDeviatedCurve(): List<Float> =
    (0..40).map { i ->
        val base = 0.5f + sin(i / 6f) * 0.03f
        // A deep, narrow dip around the two-thirds mark: what an anomaly looks like.
        base - 0.34f * exp(-((i - 26f) / 3.2f).pow(2))
    }
