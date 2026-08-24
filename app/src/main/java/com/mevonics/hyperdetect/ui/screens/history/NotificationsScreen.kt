package com.mevonics.hyperdetect.ui.screens.history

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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mevonics.hyperdetect.data.model.AlertSeverity
import com.mevonics.hyperdetect.data.model.ScanVerdict
import com.mevonics.hyperdetect.data.model.SystemAlert
import com.mevonics.hyperdetect.ui.AppViewModel
import com.mevonics.hyperdetect.ui.components.AccentSpineCard
import com.mevonics.hyperdetect.ui.components.GhostButton
import com.mevonics.hyperdetect.ui.components.MetricRow
import com.mevonics.hyperdetect.ui.components.MetricTile
import com.mevonics.hyperdetect.ui.components.SectionLabel
import com.mevonics.hyperdetect.ui.components.SpectraCard
import com.mevonics.hyperdetect.ui.components.StatusChip
import com.mevonics.hyperdetect.ui.navigation.SpectraTopBar
import com.mevonics.hyperdetect.ui.theme.MonoReadout
import com.mevonics.hyperdetect.ui.theme.Spectra

/**
 * System monitoring feed.
 *
 * Entries are derived from real scan history — an anomaly-detected scan produces
 * an alert — plus genuine system facts (sync state, model availability). Nothing
 * here is invented telemetry.
 */
@Composable
fun NotificationsScreen(
    viewModel: AppViewModel,
    onBack: () -> Unit,
) {
    val scans by viewModel.scans.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    var dismissed by remember { mutableStateOf(setOf<String>()) }

    val alerts = remember(scans, dismissed) {
        buildAlerts(
            anomalyScans = scans.filter { it.scanVerdict == ScanVerdict.ANOMALY }.take(6),
            pendingSync = scans.count { !it.synced },
            configWarning = viewModel.configurationWarning,
        ).filterNot { dismissed.contains(it.id) }
    }

    Column(Modifier.fillMaxSize()) {
        SpectraTopBar(onBack = onBack, statusText = "Monitoring")

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
        ) {
            Spacer(Modifier.height(20.dp))

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    SectionLabel("System Monitoring", color = Spectra.Cyan)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Notification Center",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Spectra.TextPrimary,
                    )
                }
                GhostButton(
                    text = "Clear All",
                    icon = Icons.Default.DeleteSweep,
                    onClick = { dismissed = alerts.map { it.id }.toSet() + dismissed },
                )
            }

            Spacer(Modifier.height(22.dp))

            MetricRow {
                MetricTile(
                    modifier = Modifier.weight(1f),
                    label = "Active Alerts",
                    value = alerts.count { it.alertSeverity == AlertSeverity.CRITICAL }.toString(),
                    accent = Spectra.Alert,
                )
                MetricTile(
                    modifier = Modifier.weight(1f),
                    label = "Scans Logged",
                    value = stats.totalScans.toString(),
                    accent = Spectra.Cyan,
                )
            }

            Spacer(Modifier.height(22.dp))

            if (alerts.isEmpty()) {
                SpectraCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, null, tint = Spectra.Ok, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "All clear. No outstanding alerts.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Spectra.TextSecondary,
                        )
                    }
                }
            } else {
                alerts.forEach { alert ->
                    AlertCard(
                        alert = alert,
                        onDismiss = { dismissed = dismissed + alert.id },
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
            }

            Spacer(Modifier.height(30.dp))
        }
    }
}

@Composable
private fun AlertCard(
    alert: SystemAlert,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (accent: Color, icon: ImageVector) = when (alert.alertSeverity) {
        AlertSeverity.CRITICAL -> Spectra.Alert to Icons.Default.WarningAmber
        AlertSeverity.SUCCESS -> Spectra.Cyan to Icons.Default.CheckCircle
        AlertSeverity.INFO -> Spectra.Violet to Icons.Default.Info
        AlertSeverity.MUTED -> Spectra.TextTertiary to Icons.Default.CloudSync
    }

    AccentSpineCard(accent = accent, modifier = modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Box(
                Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
            }

            Spacer(Modifier.width(14.dp))

            Column(Modifier.weight(1f)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = alert.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = Spectra.TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = relativeTime(alert.timestamp),
                        style = MaterialTheme.typography.labelSmall,
                        color = Spectra.TextTertiary,
                    )
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    text = alert.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Spectra.TextSecondary,
                )

                if (alert.tags.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        alert.tags.forEach { StatusChip(it, accent = accent) }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GhostButton(text = "Dismiss", onClick = onDismiss, accent = Spectra.TextTertiary)
                    if (alert.actionLabel.isNotBlank()) {
                        Text(
                            text = alert.actionLabel,
                            style = MonoReadout,
                            color = accent,
                            modifier = Modifier.padding(top = 16.dp),
                        )
                    }
                }
            }
        }
    }
}

/** Turns real state into feed entries; no synthetic telemetry. */
private fun buildAlerts(
    anomalyScans: List<com.mevonics.hyperdetect.data.model.ScanRecord>,
    pendingSync: Int,
    configWarning: String?,
): List<SystemAlert> = buildList {
    anomalyScans.forEach { scan ->
        add(
            SystemAlert(
                id = "anomaly-${scan.id}",
                title = "Anomaly Detected — ${scan.title}",
                body = "The detector flagged ${scan.anomalyCount} region(s) at up to " +
                    "%.1f%% confidence. Absorption peak at ${scan.absorptionPeakNm}nm.".format(
                        scan.topConfidence * 100f
                    ),
                severity = AlertSeverity.CRITICAL.name,
                timestamp = scan.createdAt,
                actionLabel = "OPEN SCAN",
                tags = scan.detections.take(2).map { it.label },
            )
        )
    }

    if (pendingSync > 0) {
        add(
            SystemAlert(
                id = "sync-pending",
                title = "$pendingSync scan(s) awaiting cloud sync",
                body = "These records are safe on this device and will upload automatically " +
                    "once a connection and Firebase credentials are available.",
                severity = AlertSeverity.MUTED.name,
                timestamp = System.currentTimeMillis(),
            )
        )
    }

    configWarning?.let {
        add(
            SystemAlert(
                id = "config-warning",
                title = "Configuration incomplete",
                body = it,
                severity = AlertSeverity.INFO.name,
                timestamp = System.currentTimeMillis(),
                tags = listOf(".env", "google-services.json"),
            )
        )
    }
}.sortedByDescending { it.timestamp }

private fun relativeTime(timestamp: Long): String {
    val delta = System.currentTimeMillis() - timestamp
    val minutes = delta / 60_000
    val hours = minutes / 60
    val days = hours / 24
    return when {
        minutes < 1 -> "now"
        minutes < 60 -> "${minutes}m ago"
        hours < 24 -> "${hours}h ago"
        days < 7 -> "${days}d ago"
        else -> "${days / 7}w ago"
    }
}
