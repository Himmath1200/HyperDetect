package com.mevonics.hyperdetect.ui.screens.analysis

import android.content.Intent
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mevonics.hyperdetect.core.ImageLoader
import com.mevonics.hyperdetect.data.model.ScanVerdict
import com.mevonics.hyperdetect.ui.AppViewModel
import com.mevonics.hyperdetect.ui.ReportState
import com.mevonics.hyperdetect.ui.ScanViewModel
import com.mevonics.hyperdetect.ui.components.AccentSpineCard
import com.mevonics.hyperdetect.ui.components.CompareSlider
import com.mevonics.hyperdetect.ui.components.GhostButton
import com.mevonics.hyperdetect.ui.components.LivePulseDot
import com.mevonics.hyperdetect.ui.components.MetricRow
import com.mevonics.hyperdetect.ui.components.MetricTile
import com.mevonics.hyperdetect.ui.components.NoticeBanner
import com.mevonics.hyperdetect.ui.components.PrimaryButton
import com.mevonics.hyperdetect.ui.components.ProgressBar
import com.mevonics.hyperdetect.ui.components.SectionLabel
import com.mevonics.hyperdetect.ui.components.SpectraCard
import com.mevonics.hyperdetect.ui.components.StatusChip
import com.mevonics.hyperdetect.ui.navigation.SpectraTopBar
import com.mevonics.hyperdetect.ui.theme.MonoReadout
import com.mevonics.hyperdetect.ui.theme.Spectra
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Results screen: the wipe comparison, headline certainty, and the AI report. */
@Composable
fun AnalysisScreen(
    scanId: String,
    appViewModel: AppViewModel,
    scanViewModel: ScanViewModel,
    onBack: () -> Unit,
    onOpenAnomaly: () -> Unit,
    onOpenSpectral: () -> Unit,
) {
    val state by scanViewModel.state.collectAsStateWithLifecycle()
    val settings by appViewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(scanId) { scanViewModel.loadExisting(scanId) }

    val record = state.record ?: appViewModel.scanById(scanId)

    Column(Modifier.fillMaxSize()) {
        SpectraTopBar(onBack = onBack, statusText = "Analysis")

        if (record == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Scan not found.", style = MonoReadout, color = Spectra.TextTertiary)
            }
            return@Column
        }

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
        ) {
            Spacer(Modifier.height(18.dp))

            if (state.simulated) {
                NoticeBanner(
                    message = "SIMULATED RESULT — no .tflite model is bundled, so detections are " +
                        "placeholders. See README §Model to add one.",
                    accent = Spectra.Warn,
                    icon = Icons.Default.WarningAmber,
                )
                Spacer(Modifier.height(16.dp))
            }

            val source = state.sourceBitmap
            val overlay = state.overlayBitmap
            if (source != null && overlay != null) {
                CompareSlider(
                    original = source.asImageBitmap(),
                    overlay = overlay.asImageBitmap(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp),
                )
            } else {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Spectra.SurfaceSunken),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = Spectra.Cyan, strokeWidth = 2.dp)
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatusChip("CONFIDENCE MAP", accent = Spectra.Cyan, filled = true)
                StatusChip(record.architecture.displayName, accent = Spectra.Violet)
                StatusChip("${record.inferenceMs}MS", accent = Spectra.TextTertiary)
            }

            Spacer(Modifier.height(24.dp))

            SummaryPanel(
                certainty = record.topConfidence,
                detectionCount = record.anomalyCount,
                verdict = record.scanVerdict,
                onGenerateReport = { scanViewModel.regenerateReport() },
                reportEnabled = settings.aiReports || appViewModel.configurationWarning == null,
            )

            Spacer(Modifier.height(16.dp))

            MetricRow {
                MetricTile(
                    modifier = Modifier.weight(1f),
                    label = "Absorption Peak",
                    value = "${record.absorptionPeakNm} nm",
                    accent = Spectra.Cyan,
                    caption = "Strongest spectral feature",
                )
                MetricTile(
                    modifier = Modifier.weight(1f),
                    label = "Variance Score",
                    value = "%.3f".format(record.varianceScore),
                    accent = Spectra.Violet,
                    caption = "Deviation from baseline",
                )
            }

            Spacer(Modifier.height(24.dp))

            SectionLabel("Detected Regions")
            Spacer(Modifier.height(12.dp))

            if (record.detections.isEmpty()) {
                SpectraCard(Modifier.fillMaxWidth()) {
                    Text(
                        "No anomalies exceeded the current sensitivity threshold. " +
                            "Raise sensitivity in Model Parameters to surface weaker signals.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Spectra.TextSecondary,
                    )
                }
            } else {
                record.detections.forEach { detection ->
                    val accent = when {
                        detection.confidence >= 0.85f -> Spectra.Alert
                        detection.confidence >= 0.6f -> Spectra.Cyan
                        else -> Spectra.Warn
                    }
                    AccentSpineCard(
                        accent = accent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        onClick = onOpenAnomaly,
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = detection.label.replace('_', ' ').uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Spectra.TextPrimary,
                                )
                                Spacer(Modifier.height(8.dp))
                                ProgressBar(detection.confidence, accent = accent, height = 4.dp)
                            }
                            Spacer(Modifier.width(16.dp))
                            Text(
                                text = "%.1f%%".format(detection.confidencePercent),
                                style = MaterialTheme.typography.titleLarge,
                                color = accent,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            AiReportPanel(
                reportState = state.reportState,
                existingSummary = record.aiSummary,
                onGenerate = { scanViewModel.regenerateReport() },
            )

            Spacer(Modifier.height(20.dp))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GhostButton(
                    text = "Spectral",
                    icon = Icons.Default.Science,
                    onClick = onOpenSpectral,
                    accent = Spectra.Cyan,
                    modifier = Modifier.weight(1f),
                )
                GhostButton(
                    text = "Export",
                    icon = Icons.Default.Share,
                    onClick = {
                        val bitmap = state.overlayBitmap ?: return@GhostButton
                        scope.launch {
                            val uri = ImageLoader.exportForSharing(context, bitmap, "hyperdetect_${record.id.take(8)}")
                                ?: return@launch
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "image/jpeg"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                putExtra(Intent.EXTRA_TEXT, record.aiSummary.ifBlank { record.title })
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(intent, "Export analysis"))
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(20.dp))

            SectionLabel("Signal Log")
            Spacer(Modifier.height(12.dp))
            SignalLog(record.createdAt, record.detections.size, record.bandsScanned)

            Spacer(Modifier.height(34.dp))
        }
    }
}

@Composable
private fun SummaryPanel(
    certainty: Float,
    detectionCount: Int,
    verdict: ScanVerdict,
    onGenerateReport: () -> Unit,
    reportEnabled: Boolean,
) {
    val accent = when (verdict) {
        ScanVerdict.ANOMALY -> Spectra.Alert
        ScanVerdict.INCONCLUSIVE -> Spectra.Warn
        ScanVerdict.NORMAL -> Spectra.Cyan
    }

    SpectraCard(Modifier.fillMaxWidth()) {
        Text(
            "ANALYSIS_SUMMARY",
            style = MaterialTheme.typography.headlineMedium,
            color = Spectra.TextPrimary,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = when (verdict) {
                ScanVerdict.ANOMALY -> "Deep-core spectral verification flagged deviations across the scanned clusters."
                ScanVerdict.INCONCLUSIVE -> "Weak signals present. Evidence is below the confident-detection band."
                ScanVerdict.NORMAL -> "All clusters fall inside nominal spectral parameters."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = Spectra.TextSecondary,
        )

        Spacer(Modifier.height(22.dp))

        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = "%.1f%%".format(certainty * 100f),
                style = MaterialTheme.typography.displayLarge,
                color = accent,
            )
            Spacer(Modifier.width(14.dp))
            Text(
                text = "DETECTION\nCERTAINTY",
                style = MaterialTheme.typography.labelMedium,
                color = Spectra.TextSecondary,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }

        Spacer(Modifier.height(14.dp))
        ProgressBar(certainty, accent = accent, height = 6.dp)
        Spacer(Modifier.height(20.dp))

        MetricRow {
            MetricTile(
                modifier = Modifier.weight(1f),
                label = "Detections",
                value = detectionCount.toString(),
                accent = accent,
            )
            MetricTile(
                modifier = Modifier.weight(1f),
                label = "Verdict",
                value = verdict.name,
                accent = accent,
            )
        }

        Spacer(Modifier.height(18.dp))

        PrimaryButton(
            text = "Generate Full Report",
            icon = Icons.Default.Description,
            enabled = reportEnabled,
            onClick = onGenerateReport,
        )
    }
}

/** Gemini narrative, with explicit states for generating / failed / absent. */
@Composable
private fun AiReportPanel(
    reportState: ReportState,
    existingSummary: String,
    onGenerate: () -> Unit,
) {
    SpectraCard(Modifier.fillMaxWidth(), background = Spectra.SurfaceSunken) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.AutoAwesome, null, tint = Spectra.Violet, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            SectionLabel("Gemini Field Report", color = Spectra.Violet)
            Spacer(Modifier.weight(1f))
            if (reportState is ReportState.Generating) LivePulseDot(color = Spectra.Violet)
        }

        Spacer(Modifier.height(16.dp))

        when {
            reportState is ReportState.Generating -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Spectra.Violet,
                        strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "Interpreting spectral evidence…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Spectra.TextSecondary,
                    )
                }
            }

            reportState is ReportState.Failed -> {
                NoticeBanner(reportState.message, accent = Spectra.Warn, icon = Icons.Default.WarningAmber)
                Spacer(Modifier.height(14.dp))
                GhostButton(text = "Retry", icon = Icons.Default.Refresh, onClick = onGenerate)
            }

            reportState is ReportState.Ready -> {
                Text(
                    text = reportState.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Spectra.TextSecondary,
                )
            }

            existingSummary.isNotBlank() -> {
                Text(
                    text = existingSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Spectra.TextSecondary,
                )
            }

            else -> {
                Text(
                    "No AI narrative yet. Generate one to get an interpretation of these numbers.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Spectra.TextTertiary,
                )
                Spacer(Modifier.height(14.dp))
                GhostButton(text = "Generate", icon = Icons.Default.AutoAwesome, onClick = onGenerate)
            }
        }
    }
}

@Composable
private fun SignalLog(createdAt: Long, detections: Int, bands: Int) {
    val formatter = SimpleDateFormat("HH:mm:ss", Locale.US)
    val entries = listOf(
        Triple(formatter.format(Date(createdAt)), "Cube ingested and normalised", Spectra.Cyan),
        Triple(formatter.format(Date(createdAt + 400)), "$bands bands reconstructed", Spectra.TextTertiary),
        Triple(formatter.format(Date(createdAt + 900)), "$detections region(s) flagged by the detector", Spectra.Violet),
        Triple(formatter.format(Date(createdAt + 1200)), "Heatmap rendered (v2.4)", Spectra.Cyan),
    )

    SpectraCard(Modifier.fillMaxWidth(), background = Spectra.SurfaceSunken) {
        entries.forEachIndexed { index, (time, message, accent) ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .width(3.dp)
                        .height(28.dp)
                        .clip(RoundedCornerShape(50))
                        .background(accent),
                )
                Spacer(Modifier.width(12.dp))
                Text(time, style = MonoReadout, color = Spectra.TextTertiary)
                Spacer(Modifier.width(14.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = Spectra.TextSecondary,
                )
            }
            if (index != entries.lastIndex) Spacer(Modifier.height(12.dp))
        }
    }
}
