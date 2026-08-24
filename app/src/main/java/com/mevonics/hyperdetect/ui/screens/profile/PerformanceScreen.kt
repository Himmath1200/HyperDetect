package com.mevonics.hyperdetect.ui.screens.profile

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mevonics.hyperdetect.data.model.ScanRecord
import com.mevonics.hyperdetect.data.model.ScanVerdict
import com.mevonics.hyperdetect.ui.AppViewModel
import com.mevonics.hyperdetect.ui.components.LabeledBar
import com.mevonics.hyperdetect.ui.components.MetricRow
import com.mevonics.hyperdetect.ui.components.MetricTile
import com.mevonics.hyperdetect.ui.components.SectionLabel
import com.mevonics.hyperdetect.ui.components.SpectraCard
import com.mevonics.hyperdetect.ui.components.StatusChip
import com.mevonics.hyperdetect.ui.components.TrendChart
import com.mevonics.hyperdetect.ui.navigation.SpectraTopBar
import com.mevonics.hyperdetect.ui.theme.MonoReadout
import com.mevonics.hyperdetect.ui.theme.Spectra

/**
 * Model performance, computed from this device's own scan history.
 *
 * With no scans recorded there is nothing honest to plot, so the screen says so
 * instead of drawing a decorative curve.
 */
@Composable
fun PerformanceScreen(
    viewModel: AppViewModel,
    onBack: () -> Unit,
) {
    val scans by viewModel.scans.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val metrics = remember(scans) { PerformanceMetrics.from(scans) }

    Column(Modifier.fillMaxSize()) {
        SpectraTopBar(onBack = onBack, statusText = "Telemetry")

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
        ) {
            Spacer(Modifier.height(22.dp))

            SectionLabel("Real-Time Telemetry", color = Spectra.Cyan)
            Spacer(Modifier.height(8.dp))
            Text(
                "Neural Performance",
                style = MaterialTheme.typography.displayMedium,
                color = Spectra.TextPrimary,
            )

            Spacer(Modifier.height(24.dp))

            MetricRow {
                MetricTile(
                    modifier = Modifier.weight(1f),
                    label = "Avg. Latency",
                    value = if (metrics.sampleCount == 0) "—" else "${metrics.averageLatencyMs} ms",
                    icon = Icons.Default.Speed,
                    accent = Spectra.Cyan,
                    caption = "Measured across ${metrics.sampleCount} run(s)",
                )
                MetricTile(
                    modifier = Modifier.weight(1f),
                    label = "Mean Confidence",
                    value = if (metrics.sampleCount == 0) "—" else "%.2f".format(metrics.meanConfidence),
                    icon = Icons.Default.GpsFixed,
                    accent = Spectra.Violet,
                    caption = "Top detection per scan",
                )
            }

            Spacer(Modifier.height(18.dp))

            SpectraCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Confidence Over Time",
                            style = MaterialTheme.typography.titleLarge,
                            color = Spectra.TextPrimary,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Top-detection confidence, oldest to newest",
                            style = MaterialTheme.typography.bodySmall,
                            color = Spectra.TextTertiary,
                        )
                    }
                    StatusChip("${metrics.sampleCount} PTS", accent = Spectra.Cyan)
                }

                Spacer(Modifier.height(20.dp))

                if (metrics.confidenceSeries.size < 2) {
                    EmptyState("Run at least two scans to plot a trend.")
                } else {
                    TrendChart(values = metrics.confidenceSeries, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(12.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("OLDEST", style = MaterialTheme.typography.labelSmall, color = Spectra.TextTertiary)
                        Text("LATEST", style = MaterialTheme.typography.labelSmall, color = Spectra.TextTertiary)
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            SpectraCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Verdict Distribution",
                            style = MaterialTheme.typography.titleLarge,
                            color = Spectra.TextPrimary,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "By outcome classification",
                            style = MaterialTheme.typography.bodySmall,
                            color = Spectra.TextTertiary,
                        )
                    }
                    StatusChip(settings.architecture.displayName, accent = Spectra.Violet)
                }

                Spacer(Modifier.height(22.dp))

                if (metrics.sampleCount == 0) {
                    EmptyState("No scans recorded yet.")
                } else {
                    LabeledBar(
                        label = "Anomaly",
                        value = metrics.anomalyRate,
                        valueLabel = "%.1f%%".format(metrics.anomalyRate * 100f),
                        accent = Spectra.Alert,
                    )
                    Spacer(Modifier.height(16.dp))
                    LabeledBar(
                        label = "Normal",
                        value = metrics.normalRate,
                        valueLabel = "%.1f%%".format(metrics.normalRate * 100f),
                        accent = Spectra.Cyan,
                    )
                    Spacer(Modifier.height(16.dp))
                    LabeledBar(
                        label = "Inconclusive",
                        value = metrics.inconclusiveRate,
                        valueLabel = "%.1f%%".format(metrics.inconclusiveRate * 100f),
                        accent = Spectra.Warn,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            SpectraCard(Modifier.fillMaxWidth(), borderColor = Spectra.Cyan.copy(alpha = 0.5f)) {
                SectionLabel("Core Engine Status", color = Spectra.Cyan)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "${settings.architecture.displayName} • ${settings.architecture.headlineMetricLabel} " +
                        settings.architecture.headlineMetric,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Spectra.TextPrimary,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Sensitivity ${settings.sensitivityPercent}% • IoU %.2f • %s delegate".format(
                        settings.iouThreshold,
                        if (settings.lowPower) "CPU" else "GPU",
                    ),
                    style = MonoReadout,
                    color = Spectra.TextTertiary,
                )
            }

            Spacer(Modifier.height(34.dp))
        }
    }
}

@Composable
private fun EmptyState(message: String) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(110.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Spectra.SurfaceSunken),
        contentAlignment = Alignment.Center,
    ) {
        Text(message, style = MonoReadout, color = Spectra.TextTertiary)
    }
}

private data class PerformanceMetrics(
    val sampleCount: Int,
    val averageLatencyMs: Long,
    val meanConfidence: Float,
    val confidenceSeries: List<Float>,
    val anomalyRate: Float,
    val normalRate: Float,
    val inconclusiveRate: Float,
) {
    companion object {
        fun from(scans: List<ScanRecord>): PerformanceMetrics {
            if (scans.isEmpty()) {
                return PerformanceMetrics(0, 0, 0f, emptyList(), 0f, 0f, 0f)
            }
            val ordered = scans.sortedBy { it.createdAt }
            val total = ordered.size.toFloat()
            return PerformanceMetrics(
                sampleCount = ordered.size,
                averageLatencyMs = ordered.map { it.inferenceMs }.average().toLong(),
                meanConfidence = ordered.map { it.topConfidence }.average().toFloat(),
                confidenceSeries = ordered.map { it.topConfidence },
                anomalyRate = ordered.count { it.scanVerdict == ScanVerdict.ANOMALY } / total,
                normalRate = ordered.count { it.scanVerdict == ScanVerdict.NORMAL } / total,
                inconclusiveRate = ordered.count { it.scanVerdict == ScanVerdict.INCONCLUSIVE } / total,
            )
        }
    }
}
