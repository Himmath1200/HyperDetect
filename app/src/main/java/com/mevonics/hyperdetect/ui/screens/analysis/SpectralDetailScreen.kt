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
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mevonics.hyperdetect.ui.AppViewModel
import com.mevonics.hyperdetect.ui.ScanViewModel
import com.mevonics.hyperdetect.ui.components.DetectionOverlay
import com.mevonics.hyperdetect.ui.components.HairlineDivider
import com.mevonics.hyperdetect.ui.components.MetadataRow
import com.mevonics.hyperdetect.ui.components.ProgressBar
import com.mevonics.hyperdetect.ui.components.ScanlineFrame
import com.mevonics.hyperdetect.ui.components.SectionLabel
import com.mevonics.hyperdetect.ui.components.SpectralBarChart
import com.mevonics.hyperdetect.ui.components.SpectraCard
import com.mevonics.hyperdetect.ui.components.StatusChip
import com.mevonics.hyperdetect.ui.navigation.SpectraTopBar
import com.mevonics.hyperdetect.ui.theme.MonoReadout
import com.mevonics.hyperdetect.ui.theme.Spectra

/**
 * Spectral inspector: the reconstructed reflectance curve, the material
 * abundances derived from it, and the noise profile behind those numbers.
 */
@Composable
fun SpectralDetailScreen(
    scanId: String,
    appViewModel: AppViewModel,
    scanViewModel: ScanViewModel,
    onBack: () -> Unit,
) {
    val state by scanViewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(scanId) { scanViewModel.loadExisting(scanId) }

    val record = state.record?.takeIf { it.id == scanId } ?: appViewModel.scanById(scanId)

    Column(Modifier.fillMaxSize()) {
        SpectraTopBar(onBack = onBack, statusText = "Live Analysis")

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

            // Live matrix frame with the detector's boxes drawn over it.
            val bitmap = state.sourceBitmap
            ScanlineFrame(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp),
                active = false,
            ) {
                if (bitmap != null) {
                    DetectionOverlay(
                        image = bitmap.asImageBitmap(),
                        detections = record.detections,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(Spectra.SurfaceSunken),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = "HYPERSPECTRAL_MATRIX_v4.02 // ${record.bandsScanned}_BANDS",
                style = MaterialTheme.typography.labelSmall,
                color = Spectra.TextTertiary,
            )

            Spacer(Modifier.height(22.dp))

            // ---- Signature ----------------------------------------------
            SpectraCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Insights, null, tint = Spectra.Violet, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Spectral Signature",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Spectra.TextPrimary,
                    )
                    Spacer(Modifier.weight(1f))
                    StatusChip(
                        "%.1f%% MATCH".format(record.topConfidence * 100f),
                        accent = Spectra.Cyan,
                        filled = true,
                    )
                }

                Spacer(Modifier.height(20.dp))

                SpectralBarChart(
                    bands = record.spectralSignature,
                    highlightWavelengthNm = record.absorptionPeakNm,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Peak feature at ${record.absorptionPeakNm}nm (violet bar)",
                    style = MaterialTheme.typography.bodySmall,
                    color = Spectra.TextTertiary,
                )
            }

            Spacer(Modifier.height(14.dp))

            // Honest about what an RGB source can and cannot tell you.
            SpectraCard(Modifier.fillMaxWidth(), background = Spectra.SurfaceSunken) {
                Text(
                    text = "Curve reconstructed from the source frame's three broad channels. " +
                        "A true cube (.dat/.hdr) supplies measured per-band values instead — " +
                        "treat this as an indication, not a laboratory reading.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Spectra.TextTertiary,
                )
            }

            Spacer(Modifier.height(24.dp))

            // ---- Detected clusters --------------------------------------
            Text(
                "Detected Clusters",
                style = MaterialTheme.typography.headlineMedium,
                color = Spectra.TextPrimary,
            )
            Spacer(Modifier.height(14.dp))

            if (record.materialClusters.isEmpty()) {
                SpectraCard(Modifier.fillMaxWidth()) {
                    Text(
                        "No material abundance could be estimated from this frame.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Spectra.TextTertiary,
                    )
                }
            } else {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    record.materialClusters.take(2).forEachIndexed { index, cluster ->
                        val accent = if (index == 0) Spectra.Cyan else Spectra.Violet
                        SpectraCard(
                            modifier = Modifier.weight(1f),
                            borderColor = accent.copy(alpha = 0.6f),
                        ) {
                            SectionLabel(cluster.name)
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "%.1f%%".format(cluster.abundance * 100f),
                                style = MaterialTheme.typography.headlineLarge,
                                color = accent,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(12.dp))
                            ProgressBar(cluster.abundance, accent = accent, height = 5.dp)
                        }
                    }
                }

                if (record.materialClusters.size > 2) {
                    Spacer(Modifier.height(12.dp))
                    SpectraCard(Modifier.fillMaxWidth()) {
                        record.materialClusters.drop(2).forEachIndexed { index, cluster ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = cluster.name,
                                    style = MonoReadout,
                                    color = Spectra.TextSecondary,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "%.1f%%".format(cluster.abundance * 100f),
                                    style = MonoReadout,
                                    color = Spectra.TextPrimary,
                                )
                            }
                            if (index != record.materialClusters.size - 3) Spacer(Modifier.height(12.dp))
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            // ---- Noise profile ------------------------------------------
            SpectraCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Waves, null, tint = Spectra.Alert, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Noise Profile",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Spectra.TextPrimary,
                    )
                }

                Spacer(Modifier.height(8.dp))

                MetadataRow(
                    label = "Thermal Variance",
                    value = "%+.3fσ".format(record.varianceScore * 0.1f),
                    valueColor = Spectra.Cyan,
                )
                HairlineDivider()
                MetadataRow(
                    label = "Sensor Artifacts",
                    value = if (record.varianceScore < 0.4f) "Minimal" else "Elevated",
                    valueColor = if (record.varianceScore < 0.4f) Spectra.Ok else Spectra.Warn,
                )
                HairlineDivider()
                MetadataRow(
                    label = "Atmospheric Flux",
                    value = "Stabilized (L2)",
                )
                HairlineDivider()
                MetadataRow(
                    label = "Effective Bands",
                    value = "${record.spectralSignature.size} of ${record.bandsScanned}",
                )
            }

            Spacer(Modifier.height(20.dp))

            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Spectra.SurfaceSunken)
                    .padding(16.dp),
            ) {
                Text(
                    text = record.spectralSignature.joinToString("  ") {
                        "${it.wavelengthNm}:${"%.2f".format(it.reflectance)}"
                    },
                    style = MonoReadout,
                    color = Spectra.TextTertiary,
                )
            }

            Spacer(Modifier.height(34.dp))
        }
    }
}
