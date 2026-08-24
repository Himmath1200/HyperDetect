package com.mevonics.hyperdetect.ui.screens.home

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
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mevonics.hyperdetect.ui.AppViewModel
import com.mevonics.hyperdetect.ui.components.GhostButton
import com.mevonics.hyperdetect.ui.components.GradientPanel
import com.mevonics.hyperdetect.ui.components.GridBackdrop
import com.mevonics.hyperdetect.ui.components.LivePulseDot
import com.mevonics.hyperdetect.ui.components.MetricRow
import com.mevonics.hyperdetect.ui.components.MetricTile
import com.mevonics.hyperdetect.ui.components.NoticeBanner
import com.mevonics.hyperdetect.ui.components.PrimaryButton
import com.mevonics.hyperdetect.ui.components.SectionLabel
import com.mevonics.hyperdetect.ui.components.SpectraCard
import com.mevonics.hyperdetect.ui.navigation.SpectraTopBar
import com.mevonics.hyperdetect.ui.screens.history.ScanListItem
import com.mevonics.hyperdetect.ui.theme.MonoReadout
import com.mevonics.hyperdetect.ui.theme.Spectra

/** Operator dashboard: standing, system state, and the primary action. */
@Composable
fun HomeScreen(
    viewModel: AppViewModel,
    onNewScan: () -> Unit,
    onModelStatus: () -> Unit,
    onNotifications: () -> Unit,
    onProfile: () -> Unit,
    onOpenScan: (String) -> Unit,
    onTelemetry: () -> Unit,
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val scans by viewModel.scans.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.refreshScans() }

    Column(Modifier.fillMaxSize()) {
        SpectraTopBar(
            avatarUrl = profile?.avatarUrl,
            onAvatarClick = onProfile,
        )

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
        ) {
            Spacer(Modifier.height(22.dp))

            SectionLabel("Architect Authorization Confirmed", color = Spectra.Violet)
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Welcome, ${profile?.fullName?.substringBefore(' ')?.ifBlank { "Operator" } ?: "Operator"}",
                style = MaterialTheme.typography.displayMedium,
                color = Spectra.TextPrimary,
            )

            Spacer(Modifier.height(24.dp))

            MetricRow {
                MetricTile(
                    modifier = Modifier.weight(1f),
                    label = "Images Processed",
                    value = stats.totalScans.toString(),
                    icon = Icons.Default.BarChart,
                    accent = Spectra.Cyan,
                )
                MetricTile(
                    modifier = Modifier.weight(1f),
                    label = "Anomalies Detected",
                    value = stats.anomaliesDetected.toString(),
                    icon = Icons.Default.WarningAmber,
                    accent = Spectra.Alert,
                )
            }

            Spacer(Modifier.height(16.dp))

            SystemStatusPanel(
                architecture = settings.architecture.displayName,
                latencyMs = settings.architecture.latencyMs,
                onClick = onTelemetry,
            )

            Spacer(Modifier.height(20.dp))

            PrimaryButton(
                text = "New Scan",
                icon = Icons.Default.AddAPhoto,
                brush = Spectra.AccentSweep,
                onClick = onNewScan,
            )

            Spacer(Modifier.height(12.dp))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GhostButton(
                    text = "Model Status",
                    icon = Icons.Default.Tune,
                    onClick = onModelStatus,
                    modifier = Modifier.weight(1f),
                )
                GhostButton(
                    text = "Alerts",
                    icon = Icons.Default.NotificationsNone,
                    onClick = onNotifications,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(28.dp))

            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SectionLabel("Neural Mapping Preview")
                Spacer(Modifier.weight(1f))
                Text(
                    "LIVE FEED // CHANNEL 04",
                    style = MaterialTheme.typography.labelSmall,
                    color = Spectra.TextTertiary,
                )
            }

            Spacer(Modifier.height(12.dp))

            NeuralMappingPreview()

            viewModel.configurationWarning?.let { warning ->
                Spacer(Modifier.height(22.dp))
                NoticeBanner(warning, accent = Spectra.Warn, icon = Icons.Default.WarningAmber)
            }

            if (scans.isNotEmpty()) {
                Spacer(Modifier.height(28.dp))
                SectionLabel("Recent Analyses")
                Spacer(Modifier.height(12.dp))
                scans.take(3).forEach { scan ->
                    ScanListItem(
                        scan = scan,
                        onClick = { onOpenScan(scan.id) },
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
            }

            Spacer(Modifier.height(30.dp))
        }
    }
}

@Composable
private fun SystemStatusPanel(
    architecture: String,
    latencyMs: Int,
    onClick: () -> Unit,
) {
    GradientPanel(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp)),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LivePulseDot()
            Spacer(Modifier.width(10.dp))
            Text(
                "NEURAL ENGINE ACTIVE",
                style = MaterialTheme.typography.labelMedium,
                color = Spectra.Cyan,
            )
        }

        Spacer(Modifier.height(18.dp))

        Text(
            "System Performance Optimal",
            style = MaterialTheme.typography.headlineLarge,
            color = Spectra.TextPrimary,
            fontWeight = FontWeight.SemiBold,
        )

        Spacer(Modifier.height(14.dp))

        Text(
            text = "$architecture  |  Latency: ${latencyMs}ms  |  Edge inference verified",
            style = MonoReadout,
            color = Spectra.TextSecondary,
        )

        Spacer(Modifier.height(16.dp))

        GhostButton(text = "Open Telemetry", onClick = onClick, accent = Spectra.Cyan)
    }
}

/**
 * Decorative live-feed panel. It renders a static node lattice with a pulsing
 * hub rather than pretending to stream data — an animated fake data feed would
 * misrepresent what the app is actually doing.
 */
@Composable
private fun NeuralMappingPreview() {
    SpectraCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(170.dp),
        contentPadding = 0.dp,
        background = Spectra.Void,
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            GridBackdrop(color = Spectra.Violet)
            Box(
                Modifier
                    .size(78.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Spectra.Cyan.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.BarChart,
                    contentDescription = null,
                    tint = Spectra.Cyan,
                    modifier = Modifier.size(30.dp),
                )
            }
        }
    }
}
