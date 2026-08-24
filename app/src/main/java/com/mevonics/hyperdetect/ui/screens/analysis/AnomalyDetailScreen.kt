package com.mevonics.hyperdetect.ui.screens.analysis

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
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mevonics.hyperdetect.data.model.ScanVerdict
import com.mevonics.hyperdetect.ui.AppViewModel
import com.mevonics.hyperdetect.ui.components.GhostButton
import com.mevonics.hyperdetect.ui.components.GradientPanel
import com.mevonics.hyperdetect.ui.components.HairlineDivider
import com.mevonics.hyperdetect.ui.components.MetadataRow
import com.mevonics.hyperdetect.ui.components.MetricRow
import com.mevonics.hyperdetect.ui.components.MetricTile
import com.mevonics.hyperdetect.ui.components.PrimaryButton
import com.mevonics.hyperdetect.ui.components.RingGauge
import com.mevonics.hyperdetect.ui.components.ScanlineFrame
import com.mevonics.hyperdetect.ui.components.SectionLabel
import com.mevonics.hyperdetect.ui.components.SpectraCard
import com.mevonics.hyperdetect.ui.components.GridBackdrop
import com.mevonics.hyperdetect.ui.components.StatusChip
import com.mevonics.hyperdetect.ui.navigation.SpectraTopBar
import com.mevonics.hyperdetect.ui.theme.MonoReadout
import com.mevonics.hyperdetect.ui.theme.Spectra
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Single-anomaly inspector: confidence index, deviation, status and the raw
 * acquisition metadata an analyst needs to trust or dismiss the finding.
 */
@Composable
fun AnomalyDetailScreen(
    scanId: String,
    appViewModel: AppViewModel,
    onBack: () -> Unit,
    onOpenSpectral: (String) -> Unit,
) {
    val record = appViewModel.scanById(scanId)

    Column(Modifier.fillMaxSize()) {
        SpectraTopBar(onBack = onBack, statusText = "Scanning Active")

        if (record == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Scan not found.", style = MonoReadout, color = Spectra.TextTertiary)
            }
            return@Column
        }

        val top = record.detections.maxByOrNull { it.confidence }
        val accent = when (record.scanVerdict) {
            ScanVerdict.ANOMALY -> Spectra.Alert
            ScanVerdict.INCONCLUSIVE -> Spectra.Warn
            ScanVerdict.NORMAL -> Spectra.Cyan
        }

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
        ) {
            Spacer(Modifier.height(18.dp))

            // Target acquisition frame
            SpectraCard(Modifier.fillMaxWidth(), contentPadding = 0.dp, background = Spectra.Void) {
                ScanlineFrame(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    accent = accent,
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        GridBackdrop(color = accent)
                        Box(
                            Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(50))
                                .background(accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier
                                    .size(16.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(accent),
                            )
                        }
                    }
                }

                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        SectionLabel("Target Acquisition")
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = record.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = Spectra.TextPrimary,
                        )
                    }
                    GhostButton(
                        text = "Compare",
                        icon = Icons.Default.Compare,
                        onClick = { onOpenSpectral(scanId) },
                        accent = Spectra.Cyan,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // Confidence index dial
            SpectraCard(Modifier.fillMaxWidth()) {
                SectionLabel("Confidence Index", modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(22.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    RingGauge(
                        progress = record.topConfidence,
                        modifier = Modifier.size(190.dp),
                        accent = accent,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "%.1f".format(record.topConfidence * 100f),
                                    style = MaterialTheme.typography.displayLarge,
                                    color = Spectra.TextPrimary,
                                )
                                Text(
                                    "%",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Spectra.TextSecondary,
                                    modifier = Modifier.padding(bottom = 8.dp),
                                )
                            }
                            Text(
                                text = confidenceBand(record.topConfidence),
                                style = MaterialTheme.typography.labelMedium,
                                color = Spectra.TextSecondary,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            Spacer(Modifier.height(16.dp))

            MetricRow {
                MetricTile(
                    modifier = Modifier.weight(1f),
                    label = "Anomaly Type",
                    value = top?.label?.replace('_', ' ')?.replaceFirstChar { it.uppercase() } ?: "None",
                    icon = Icons.Default.Science,
                    accent = Spectra.Violet,
                )
                MetricTile(
                    modifier = Modifier.weight(1f),
                    label = "Deviation",
                    value = "${record.absorptionPeakNm} nm",
                    icon = Icons.Default.Sensors,
                    accent = Spectra.Cyan,
                )
            }

            Spacer(Modifier.height(16.dp))

            StatusRow(record.scanVerdict, accent)

            Spacer(Modifier.height(18.dp))

            PrimaryButton(
                text = "Initiate Response",
                icon = Icons.Default.RocketLaunch,
                brush = Spectra.AccentSweep,
                onClick = { onOpenSpectral(scanId) },
            )

            Spacer(Modifier.height(26.dp))

            SectionLabel("Metadata")
            Spacer(Modifier.height(12.dp))

            SpectraCard(Modifier.fillMaxWidth()) {
                MetadataRow(
                    label = "GPS Coordinates",
                    value = record.geoTag?.format() ?: "Not tagged",
                    icon = Icons.Default.LocationOn,
                    valueColor = if (record.geoTag != null) Spectra.TextPrimary else Spectra.TextTertiary,
                )
                HairlineDivider()
                MetadataRow(
                    label = "Acquisition Timestamp",
                    value = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
                        .format(Date(record.createdAt)),
                )
                HairlineDivider()
                MetadataRow(
                    label = "Model",
                    value = "${record.architecture.displayName} // ${record.inferenceMs}ms",
                )
                HairlineDivider()
                MetadataRow(
                    label = "Bands Reconstructed",
                    value = "${record.bandsScanned} channels",
                    trailing = {
                        StatusChip(
                            if (record.synced) "SYNCED" else "LOCAL",
                            accent = if (record.synced) Spectra.Ok else Spectra.Violet,
                        )
                    },
                )
                HairlineDivider()
                MetadataRow(
                    label = "Variance Score",
                    value = "%.4f".format(record.varianceScore),
                    valueColor = accent,
                )
            }

            Spacer(Modifier.height(16.dp))

            GradientPanel(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Verified, null, tint = Spectra.Cyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Atmospheric correction: L2-PROCESSED",
                        style = MonoReadout,
                        color = Spectra.TextSecondary,
                    )
                }
            }

            Spacer(Modifier.height(34.dp))
        }
    }
}

@Composable
private fun StatusRow(verdict: ScanVerdict, accent: androidx.compose.ui.graphics.Color) {
    val (label, detail) = when (verdict) {
        ScanVerdict.ANOMALY -> "Critical Mitigation Required" to
            "Deviation exceeds the confident-detection band for this coordinate."
        ScanVerdict.INCONCLUSIVE -> "Re-scan Recommended" to
            "Signal is present but below the confident-detection band."
        ScanVerdict.NORMAL -> "Nominal Parameters" to
            "No deviation from the established baseline was observed."
    }

    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Spectra.Surface)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.PriorityHigh, null, tint = accent, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            SectionLabel("Status")
            Spacer(Modifier.height(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleLarge,
                color = Spectra.TextPrimary,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(5.dp))
            Text(detail, style = MaterialTheme.typography.bodySmall, color = Spectra.TextTertiary)
        }
    }
}

private fun confidenceBand(confidence: Float): String = when {
    confidence >= 0.9f -> "HIGH CERTAINTY"
    confidence >= 0.7f -> "MODERATE CERTAINTY"
    confidence >= 0.4f -> "LOW CERTAINTY"
    else -> "INSUFFICIENT EVIDENCE"
}
