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
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mevonics.hyperdetect.core.Config
import com.mevonics.hyperdetect.ui.components.AccentSpineCard
import com.mevonics.hyperdetect.ui.components.MetricRow
import com.mevonics.hyperdetect.ui.components.MetricTile
import com.mevonics.hyperdetect.ui.components.SectionLabel
import com.mevonics.hyperdetect.ui.components.SpectraCard
import com.mevonics.hyperdetect.ui.navigation.SpectraTopBar
import com.mevonics.hyperdetect.ui.theme.MonoReadout
import com.mevonics.hyperdetect.ui.theme.Spectra

/** Index for the technical documentation built into the app. */
@Composable
fun KnowledgeBaseScreen(
    onBack: () -> Unit,
    onSdkReference: () -> Unit,
    onPhysics: () -> Unit,
    onAnomalyGuide: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        SpectraTopBar(onBack = onBack)

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
        ) {
            Spacer(Modifier.height(22.dp))

            SectionLabel("Knowledge Base v4.0", color = Spectra.Cyan)
            Spacer(Modifier.height(10.dp))
            Text(
                "Neural\nIntelligence\nGuide",
                style = MaterialTheme.typography.displayMedium,
                color = Spectra.TextPrimary,
            )

            Spacer(Modifier.height(28.dp))

            SpectraCard(Modifier.fillMaxWidth()) {
                Text(
                    "About Hyperspectral Imaging",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Spectra.TextPrimary,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "A standard RGB sensor records three broad, overlapping bands. A " +
                        "hyperspectral sensor records hundreds of narrow, contiguous ones — " +
                        "producing a \"data cube\" in which every pixel carries a full " +
                        "reflectance curve rather than a colour.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Spectra.TextSecondary,
                )

                Spacer(Modifier.height(20.dp))

                MetricRow {
                    MetricTile(
                        modifier = Modifier.weight(1f),
                        label = "Resolution",
                        value = "0.5 nm",
                        accent = Spectra.Cyan,
                    )
                    MetricTile(
                        modifier = Modifier.weight(1f),
                        label = "Range",
                        value = "UV–IR",
                        accent = Spectra.Violet,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            SpectraCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Hub, null, tint = Spectra.Cyan, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "AI Model Logic",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Spectra.TextPrimary,
                    )
                }

                Spacer(Modifier.height(20.dp))

                LogicBlock(
                    icon = Icons.Default.Layers,
                    accent = Spectra.Violet,
                    title = "CNN Feature Extraction",
                    body = "Convolutional layers identify spatial patterns and textures within " +
                        "each spectral band simultaneously.",
                )
                Spacer(Modifier.height(14.dp))
                LogicBlock(
                    icon = Icons.Default.Hub,
                    accent = Spectra.Cyan,
                    title = "Autoencoder Compression",
                    body = "Large cubes are compressed into a latent space to isolate meaningful " +
                        "signatures from sensor noise.",
                )

                Spacer(Modifier.height(20.dp))

                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Spectra.Void)
                        .padding(16.dp),
                ) {
                    Text(
                        text = "MODEL_ASSET: ${Config.modelAssetName}\n" +
                            "INPUT_SIZE:  ${Config.modelInputSize}x${Config.modelInputSize}x3\n" +
                            "ARCHITECTURE: YOLOv8 detection head\n" +
                            "CONF_DEFAULT: ${Config.defaultConfidenceThreshold}\n" +
                            "IOU_DEFAULT:  ${Config.defaultIouThreshold}",
                        style = MonoReadout,
                        color = Spectra.Cyan,
                    )
                }
            }

            Spacer(Modifier.height(26.dp))

            SectionLabel("Modules")
            Spacer(Modifier.height(14.dp))

            ModuleCard(
                title = "Core Theory",
                subtitle = "Spectral unmixing and radiance calibration mathematics",
                icon = Icons.Default.Science,
                accent = Spectra.Cyan,
                onClick = onPhysics,
            )
            ModuleCard(
                title = "Anomaly Detection",
                subtitle = "How baselines are established and deviations flagged",
                icon = Icons.Default.Timeline,
                accent = Spectra.Alert,
                onClick = onAnomalyGuide,
            )
            ModuleCard(
                title = "SDK Reference",
                subtitle = "Python and Kotlin integration for hardware pipelines",
                icon = Icons.Default.Terminal,
                accent = Spectra.Violet,
                onClick = onSdkReference,
            )
            ModuleCard(
                title = "Hyperspectral Physics",
                subtitle = "Why every material has a unique spectral fingerprint",
                icon = Icons.Default.MenuBook,
                accent = Spectra.Ok,
                onClick = onPhysics,
            )

            Spacer(Modifier.height(34.dp))
        }
    }
}

@Composable
private fun LogicBlock(
    icon: ImageVector,
    accent: Color,
    title: String,
    body: String,
) {
    AccentSpineCard(accent = accent, modifier = Modifier.fillMaxWidth(), background = Spectra.SurfaceSunken) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(17.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge, color = Spectra.TextPrimary)
                Spacer(Modifier.height(6.dp))
                Text(body, style = MaterialTheme.typography.bodyMedium, color = Spectra.TextSecondary)
            }
        }
    }
}

@Composable
private fun ModuleCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
) {
    SpectraCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        contentPadding = 16.dp,
        onClick = onClick,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = Spectra.TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Spectra.TextTertiary)
            }
            Icon(
                Icons.Default.NorthEast,
                contentDescription = null,
                tint = Spectra.TextTertiary,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}
