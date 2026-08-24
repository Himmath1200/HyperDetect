package com.mevonics.hyperdetect.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.mevonics.hyperdetect.ui.AppViewModel
import com.mevonics.hyperdetect.ui.components.GhostButton
import com.mevonics.hyperdetect.ui.components.MetricTile
import com.mevonics.hyperdetect.ui.components.ProgressBar
import com.mevonics.hyperdetect.ui.components.SectionLabel
import com.mevonics.hyperdetect.ui.components.SpectraCard
import com.mevonics.hyperdetect.ui.components.StatusChip
import com.mevonics.hyperdetect.ui.navigation.SpectraTopBar
import com.mevonics.hyperdetect.ui.theme.Spectra

/** Operator profile: standing, activity summary and configuration entry points. */
@Composable
fun ProfileScreen(
    viewModel: AppViewModel,
    onSettings: () -> Unit,
    onModelPreferences: () -> Unit,
    onKnowledgeBase: () -> Unit,
    onPerformance: () -> Unit,
    onSignOut: () -> Unit,
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        SpectraTopBar()

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
        ) {
            Spacer(Modifier.height(26.dp))

            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    Box(
                        Modifier
                            .size(112.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Spectra.SurfaceRaised)
                            .border(2.dp, Spectra.Cyan.copy(alpha = 0.55f), RoundedCornerShape(50)),
                        contentAlignment = Alignment.Center,
                    ) {
                        val avatar = profile?.avatarUrl
                        if (!avatar.isNullOrBlank()) {
                            AsyncImage(
                                model = avatar,
                                contentDescription = "Operator avatar",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(112.dp)
                                    .clip(RoundedCornerShape(50)),
                            )
                        } else {
                            Icon(
                                Icons.Default.Person,
                                contentDescription = null,
                                tint = Spectra.TextSecondary,
                                modifier = Modifier.size(52.dp),
                            )
                        }
                    }
                    Box(
                        Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Spectra.Cyan),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Default.Verified,
                            contentDescription = "Verified operator",
                            tint = Spectra.Void,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                Text(
                    text = profile?.credential ?: "Spectral Analysis Authorization",
                    style = MaterialTheme.typography.labelMedium,
                    color = Spectra.Cyan,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = profile?.fullName?.ifBlank { "Operator" } ?: "Operator",
                    style = MaterialTheme.typography.displayMedium,
                    color = Spectra.TextPrimary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(14.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatusChip(profile?.role ?: "Analyst", accent = Spectra.TextSecondary)
                    StatusChip("AUTH LEVEL ${profile?.authLevel ?: 1}", accent = Spectra.Cyan, filled = true)
                }

                if (!profile?.email.isNullOrBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = profile!!.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = Spectra.TextTertiary,
                    )
                }
            }

            Spacer(Modifier.height(30.dp))

            SectionLabel("Activity Summary")
            Spacer(Modifier.height(14.dp))

            MetricTile(
                modifier = Modifier.fillMaxWidth(),
                label = "Total Scans",
                value = stats.totalScans.toString(),
                icon = Icons.Default.Science,
                accent = Spectra.Cyan,
                caption = "Analyses run on this device",
            )
            Spacer(Modifier.height(12.dp))
            MetricTile(
                modifier = Modifier.fillMaxWidth(),
                label = "Anomalies Found",
                value = stats.anomaliesDetected.toString(),
                icon = Icons.Default.WarningAmber,
                accent = Spectra.Alert,
                caption = "Critical priority: ${stats.criticalCount}",
            )
            Spacer(Modifier.height(12.dp))

            SpectraCard(Modifier.fillMaxWidth()) {
                SectionLabel("Average Confidence")
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "%.1f%%".format(stats.averageConfidence * 100f),
                    style = MaterialTheme.typography.headlineLarge,
                    color = Spectra.Violet,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(14.dp))
                ProgressBar(stats.averageConfidence, accent = Spectra.Violet, height = 5.dp)
            }

            Spacer(Modifier.height(30.dp))

            SectionLabel("System Configuration")
            Spacer(Modifier.height(14.dp))

            ConfigRow(
                title = "Account Settings",
                subtitle = "Identity protocols, theme and data",
                icon = Icons.Default.ManageAccounts,
                accent = Spectra.Cyan,
                onClick = onSettings,
            )
            ConfigRow(
                title = "Model Preferences",
                subtitle = "Neural weights and inference thresholds",
                icon = Icons.Default.Tune,
                accent = Spectra.Violet,
                onClick = onModelPreferences,
            )
            ConfigRow(
                title = "Performance",
                subtitle = "Latency, F1 score and detection rate",
                icon = Icons.Default.Speed,
                accent = Spectra.Ok,
                onClick = onPerformance,
            )
            ConfigRow(
                title = "Knowledge Base",
                subtitle = "Core theory, SDK reference and guides",
                icon = Icons.Default.MenuBook,
                accent = Spectra.Cyan,
                onClick = onKnowledgeBase,
            )

            Spacer(Modifier.height(24.dp))

            GhostButton(
                text = "Sign Out",
                icon = Icons.Default.Logout,
                onClick = onSignOut,
                accent = Spectra.Alert,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(34.dp))
        }
    }
}

@Composable
private fun ConfigRow(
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
