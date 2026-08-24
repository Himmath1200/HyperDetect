package com.mevonics.hyperdetect.ui.screens.profile

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mevonics.hyperdetect.core.Config
import com.mevonics.hyperdetect.ui.AppViewModel
import com.mevonics.hyperdetect.ui.components.HairlineDivider
import com.mevonics.hyperdetect.ui.components.NoticeBanner
import com.mevonics.hyperdetect.ui.components.SectionLabel
import com.mevonics.hyperdetect.ui.components.SpectraCard
import com.mevonics.hyperdetect.ui.components.StatusChip
import com.mevonics.hyperdetect.ui.components.ToggleRow
import com.mevonics.hyperdetect.ui.navigation.SpectraTopBar
import com.mevonics.hyperdetect.ui.screens.auth.BiometricGate
import com.mevonics.hyperdetect.ui.theme.MonoReadout
import com.mevonics.hyperdetect.ui.theme.Spectra
import java.util.Locale

/**
 * Settings.
 *
 * The credential section is deliberately explicit: an operator should be able to
 * see at a glance whether Gemini and Firebase are wired up, rather than
 * discovering it when a feature silently does nothing.
 */
@Composable
fun SettingsScreen(
    viewModel: AppViewModel,
    onBack: () -> Unit,
    onModelParameters: () -> Unit,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var biometricOn by remember { mutableStateOf(viewModel.biometricEnabled) }
    var cacheBytes by remember { mutableLongStateOf(0L) }
    var cacheCleared by remember { mutableStateOf(false) }

    val biometricAvailable = remember { BiometricGate.isAvailable(context) }

    LaunchedEffect(cacheCleared) { cacheBytes = viewModel.cacheSizeBytes() }

    Column(Modifier.fillMaxSize()) {
        SpectraTopBar(onBack = onBack)

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
        ) {
            Spacer(Modifier.height(22.dp))

            Text("Settings", style = MaterialTheme.typography.displayMedium, color = Spectra.TextPrimary)
            Spacer(Modifier.height(10.dp))
            Text(
                "Configure your analysis interface and data protocols.",
                style = MaterialTheme.typography.bodyLarge,
                color = Spectra.TextSecondary,
            )

            Spacer(Modifier.height(28.dp))

            // ---- Credentials -------------------------------------------
            SectionLabel("Credentials", color = Spectra.Violet)
            Spacer(Modifier.height(12.dp))

            SpectraCard(Modifier.fillMaxWidth()) {
                CredentialRow(
                    name = "Gemini API",
                    configured = Config.isGeminiConfigured,
                    detail = if (Config.isGeminiConfigured) Config.geminiModel else "GEMINI_API_KEY missing in .env",
                )
                HairlineDivider()
                CredentialRow(
                    name = "Firebase",
                    configured = Config.isFirebaseConfigured,
                    detail = if (Config.isFirebaseConfigured) {
                        Config.firebaseProjectId
                    } else {
                        "Replace app/google-services.json"
                    },
                )
                HairlineDivider()
                CredentialRow(
                    name = "Detection Model",
                    configured = true,
                    detail = Config.modelAssetName,
                )
            }

            viewModel.configurationWarning?.let {
                Spacer(Modifier.height(12.dp))
                NoticeBanner(it, accent = Spectra.Warn, icon = Icons.Default.WarningAmber)
            }

            Spacer(Modifier.height(28.dp))

            // ---- Security ----------------------------------------------
            SectionLabel("Account Security", color = Spectra.Violet)
            Spacer(Modifier.height(12.dp))

            ToggleRow(
                title = "Biometrics",
                subtitle = if (biometricAvailable) {
                    "Require a biometric or device credential on launch"
                } else {
                    BiometricGate.unavailableReason(context) ?: "Unavailable on this device"
                },
                checked = biometricOn && biometricAvailable,
                onCheckedChange = {
                    if (biometricAvailable) {
                        biometricOn = it
                        viewModel.biometricEnabled = it
                    }
                },
                icon = Icons.Default.Fingerprint,
                accent = Spectra.Cyan,
            )

            Spacer(Modifier.height(12.dp))

            ActionRow(
                title = "Access Keys",
                subtitle = "Credentials live in .env and never in source control",
                icon = Icons.Default.VpnKey,
                accent = Spectra.Cyan,
                onClick = {},
            )

            Spacer(Modifier.height(28.dp))

            // ---- Analysis defaults --------------------------------------
            SectionLabel("Analysis", color = Spectra.Violet)
            Spacer(Modifier.height(12.dp))

            ToggleRow(
                title = "Cloud Sync",
                subtitle = "Upload scans to Firebase when a connection is available",
                checked = settings.cloudSync,
                onCheckedChange = viewModel::setCloudSync,
                icon = Icons.Default.CloudSync,
                accent = Spectra.Violet,
            )
            Spacer(Modifier.height(12.dp))
            ToggleRow(
                title = "AI Reports",
                subtitle = "Ask Gemini to interpret each completed scan",
                checked = settings.aiReports,
                onCheckedChange = viewModel::setAiReports,
                icon = Icons.Default.Memory,
                accent = Spectra.Violet,
            )
            Spacer(Modifier.height(12.dp))
            ToggleRow(
                title = "GPS Tagging",
                subtitle = "Attach a coordinate to each scan when permission is granted",
                checked = settings.geoTagging,
                onCheckedChange = viewModel::setGeoTagging,
                icon = Icons.Default.LocationOn,
                accent = Spectra.Cyan,
            )

            Spacer(Modifier.height(12.dp))

            ActionRow(
                title = "Model Parameters",
                subtitle = "Sensitivity, preprocessing and edge inference",
                icon = Icons.Default.Tune,
                accent = Spectra.Violet,
                onClick = onModelParameters,
            )

            Spacer(Modifier.height(28.dp))

            // ---- Data ---------------------------------------------------
            SectionLabel("Data Management", color = Spectra.Violet)
            Spacer(Modifier.height(12.dp))

            ActionRow(
                title = "Clear History",
                subtitle = "Release ${formatBytes(cacheBytes)} of local scan records",
                icon = Icons.Default.CleaningServices,
                accent = Spectra.Alert,
                onClick = {
                    viewModel.clearHistory()
                    cacheCleared = !cacheCleared
                },
            )
            ActionRow(
                title = "Export History",
                subtitle = "Scan records are stored as JSON in app storage",
                icon = Icons.Default.IosShare,
                accent = Spectra.Cyan,
                onClick = {},
            )

            Spacer(Modifier.height(30.dp))

            Text(
                text = "SPECTRA_AI v4.0.2  •  build ${com.mevonics.hyperdetect.BuildConfig.VERSION_CODE}",
                style = MonoReadout,
                color = Spectra.TextTertiary,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(34.dp))
        }
    }
}

@Composable
private fun CredentialRow(name: String, configured: Boolean, detail: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleMedium, color = Spectra.TextPrimary)
            Spacer(Modifier.height(4.dp))
            Text(detail, style = MonoReadout, color = Spectra.TextTertiary)
        }
        Spacer(Modifier.width(12.dp))
        StatusChip(
            text = if (configured) "CONFIGURED" else "MISSING",
            accent = if (configured) Spectra.Ok else Spectra.Warn,
            filled = true,
        )
    }
}

@Composable
private fun ActionRow(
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
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = Spectra.TextTertiary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1_048_576 -> String.format(Locale.US, "%.1f MB", bytes / 1_048_576.0)
    bytes >= 1024 -> String.format(Locale.US, "%.0f KB", bytes / 1024.0)
    else -> "$bytes B"
}
