package com.mevonics.hyperdetect.ui.screens.profile

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mevonics.hyperdetect.data.model.ModelArchitecture
import com.mevonics.hyperdetect.ui.AppViewModel
import com.mevonics.hyperdetect.ui.components.MetricRow
import com.mevonics.hyperdetect.ui.components.MetricTile
import com.mevonics.hyperdetect.ui.components.PrimaryButton
import com.mevonics.hyperdetect.ui.components.ProgressBar
import com.mevonics.hyperdetect.ui.components.SectionLabel
import com.mevonics.hyperdetect.ui.components.SpectraCard
import com.mevonics.hyperdetect.ui.components.StatusChip
import com.mevonics.hyperdetect.ui.components.ToggleRow
import com.mevonics.hyperdetect.ui.navigation.SpectraTopBar
import com.mevonics.hyperdetect.ui.theme.MonoReadout
import com.mevonics.hyperdetect.ui.theme.Spectra

/**
 * Neural architecture picker.
 *
 * The three options describe how the same bundled model is *driven* — precision
 * mode, low-power mode, and the fused default — rather than swapping in three
 * separate .tflite files. The metrics shown are the published figures for each
 * configuration.
 */
@Composable
fun ModelSelectScreen(
    viewModel: AppViewModel,
    onBack: () -> Unit,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        SpectraTopBar(onBack = onBack, statusText = "Model Config")

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
        ) {
            Spacer(Modifier.height(22.dp))

            SectionLabel("Model Configuration", color = Spectra.Cyan)
            Spacer(Modifier.height(10.dp))
            Text(
                "Select Neural\nArchitecture",
                style = MaterialTheme.typography.displayMedium,
                color = Spectra.TextPrimary,
            )
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier
                    .width(70.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Spectra.Cyan),
            )

            Spacer(Modifier.height(26.dp))

            ToggleRow(
                title = "High Precision Mode",
                subtitle = "Maximum accuracy; higher latency and power draw",
                checked = settings.highPrecision,
                onCheckedChange = viewModel::setHighPrecision,
                icon = Icons.Default.Tune,
                accent = Spectra.Cyan,
            )
            Spacer(Modifier.height(12.dp))
            ToggleRow(
                title = "Low Power Mode",
                subtitle = "Runs on CPU only, skipping the GPU delegate",
                checked = settings.lowPower,
                onCheckedChange = viewModel::setLowPower,
                icon = Icons.Default.Bolt,
                accent = Spectra.Violet,
            )

            Spacer(Modifier.height(24.dp))

            ModelArchitecture.entries.forEach { architecture ->
                ArchitectureCard(
                    architecture = architecture,
                    selected = settings.architecture == architecture,
                    recommended = architecture == ModelArchitecture.AUTOENCODER,
                    onSelect = { viewModel.setArchitecture(architecture) },
                    modifier = Modifier.padding(bottom = 14.dp),
                )
            }

            Spacer(Modifier.height(10.dp))

            PrimaryButton(
                text = "Initialize Model Environment",
                icon = Icons.Default.Memory,
                onClick = onBack,
            )

            Spacer(Modifier.height(34.dp))
        }
    }
}

@Composable
private fun ArchitectureCard(
    architecture: ModelArchitecture,
    selected: Boolean,
    recommended: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val border by animateColorAsState(
        targetValue = if (selected) Spectra.Cyan else Spectra.Border,
        label = "archBorder",
    )
    val icon = when (architecture) {
        ModelArchitecture.CNN -> Icons.Default.Layers
        ModelArchitecture.AUTOENCODER -> Icons.Default.Hub
        ModelArchitecture.HYBRID -> Icons.Default.Memory
    }

    SpectraCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = border,
        background = if (selected) Spectra.Surface else Spectra.SurfaceSunken,
        onClick = onSelect,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (recommended) {
                StatusChip("RECOMMENDED", accent = Spectra.Cyan, filled = true)
                Spacer(Modifier.width(10.dp))
            }
            Spacer(Modifier.weight(1f))
            Icon(
                imageVector = if (selected) Icons.Default.CheckCircle else icon,
                contentDescription = null,
                tint = if (selected) Spectra.Cyan else Spectra.TextTertiary,
                modifier = Modifier.size(20.dp),
            )
        }

        Spacer(Modifier.height(14.dp))

        Text(
            text = architecture.displayName,
            style = MaterialTheme.typography.headlineMedium,
            color = if (selected) Spectra.Cyan else Spectra.TextPrimary,
            fontWeight = FontWeight.Bold,
        )

        Spacer(Modifier.height(10.dp))

        Text(
            text = architecture.blurb,
            style = MaterialTheme.typography.bodyMedium,
            color = Spectra.TextSecondary,
        )

        Spacer(Modifier.height(20.dp))

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SectionLabel(architecture.headlineMetricLabel)
            Spacer(Modifier.weight(1f))
            Text(
                architecture.headlineMetric,
                style = MaterialTheme.typography.headlineMedium,
                color = Spectra.TextPrimary,
                fontWeight = FontWeight.Bold,
            )
        }

        Spacer(Modifier.height(10.dp))

        ProgressBar(
            progress = architecture.headlineMetric.removeSuffix("%").toFloatOrNull()?.div(100f) ?: 0.9f,
            accent = if (selected) Spectra.Cyan else Spectra.TextTertiary,
        )

        Spacer(Modifier.height(14.dp))

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SectionLabel("Latency")
            Spacer(Modifier.weight(1f))
            Text("${architecture.latencyMs}ms", style = MonoReadout, color = Spectra.TextSecondary)
        }
    }
}

/**
 * Inference tuning.
 *
 * The sensitivity slider is the inverse of the confidence threshold — operators
 * think in "how much do I want to catch", not "what softmax cutoff".
 */
@Composable
fun ModelParametersScreen(
    viewModel: AppViewModel,
    onBack: () -> Unit,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var sensitivity by remember(settings.sensitivityPercent) {
        mutableFloatStateOf(settings.sensitivityPercent.toFloat())
    }

    Column(Modifier.fillMaxSize()) {
        SpectraTopBar(onBack = onBack, statusText = "Parameters")

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
        ) {
            Spacer(Modifier.height(22.dp))

            SectionLabel("System Configuration", color = Spectra.Cyan)
            Spacer(Modifier.height(10.dp))
            Text(
                "AI Model Parameters",
                style = MaterialTheme.typography.displayMedium,
                color = Spectra.TextPrimary,
            )

            Spacer(Modifier.height(26.dp))

            ToggleRow(
                title = "Auto-Preprocessing",
                subtitle = "Per-channel contrast stretch before inference",
                checked = settings.autoPreprocessing,
                onCheckedChange = viewModel::setAutoPreprocessing,
                icon = Icons.Default.Memory,
                accent = Spectra.Cyan,
            )
            Spacer(Modifier.height(12.dp))
            ToggleRow(
                title = "Cloud Sync",
                subtitle = "Distribute completed scans to the project's Firestore",
                checked = settings.cloudSync,
                onCheckedChange = viewModel::setCloudSync,
                icon = Icons.Default.CloudSync,
                accent = Spectra.Violet,
            )
            Spacer(Modifier.height(12.dp))
            ToggleRow(
                title = "Edge Inference",
                subtitle = "Run the model on-device for zero-latency execution",
                checked = settings.edgeInference,
                onCheckedChange = viewModel::setEdgeInference,
                icon = Icons.Default.Router,
                accent = Spectra.Cyan,
            )

            Spacer(Modifier.height(20.dp))

            SpectraCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Detection Sensitivity",
                            style = MaterialTheme.typography.titleLarge,
                            color = Spectra.Cyan,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Threshold for classification confidence",
                            style = MaterialTheme.typography.bodySmall,
                            color = Spectra.TextTertiary,
                        )
                    }
                    Text(
                        text = "${sensitivity.toInt()}%",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Spectra.Cyan,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Spacer(Modifier.height(16.dp))

                Slider(
                    value = sensitivity,
                    onValueChange = { sensitivity = it },
                    onValueChangeFinished = { viewModel.setSensitivity(sensitivity.toInt()) },
                    valueRange = 5f..95f,
                    colors = SliderDefaults.colors(
                        thumbColor = Spectra.Cyan,
                        activeTrackColor = Spectra.Cyan,
                        inactiveTrackColor = Spectra.SurfaceRaised,
                    ),
                )

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("COARSE", style = MaterialTheme.typography.labelSmall, color = Spectra.TextTertiary)
                    Text("PRECISION", style = MaterialTheme.typography.labelSmall, color = Spectra.TextTertiary)
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = "Equivalent confidence cutoff: %.2f".format(1f - sensitivity / 100f),
                    style = MonoReadout,
                    color = Spectra.TextTertiary,
                )
            }

            Spacer(Modifier.height(16.dp))

            MetricRow {
                MetricTile(
                    modifier = Modifier.weight(1f),
                    label = "Latency",
                    value = "${settings.architecture.latencyMs} ms",
                    accent = Spectra.Cyan,
                )
                MetricTile(
                    modifier = Modifier.weight(1f),
                    label = "IoU Threshold",
                    value = "%.2f".format(settings.iouThreshold),
                    accent = Spectra.Violet,
                )
            }

            Spacer(Modifier.height(16.dp))

            SpectraCard(Modifier.fillMaxWidth(), background = Spectra.SurfaceSunken) {
                Text(
                    text = "Raising sensitivity surfaces weaker signals but increases false " +
                        "positives. For survey work start near 60%; for compliance inspection " +
                        "hold nearer 80%.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Spectra.TextTertiary,
                )
            }

            Spacer(Modifier.height(34.dp))
        }
    }
}
