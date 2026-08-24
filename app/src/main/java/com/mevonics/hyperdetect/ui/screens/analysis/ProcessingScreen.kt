package com.mevonics.hyperdetect.ui.screens.analysis

import android.net.Uri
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
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Memory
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mevonics.hyperdetect.domain.PipelineStage
import com.mevonics.hyperdetect.ui.AppViewModel
import com.mevonics.hyperdetect.ui.ScanViewModel
import com.mevonics.hyperdetect.ui.components.GhostButton
import com.mevonics.hyperdetect.ui.components.MetricRow
import com.mevonics.hyperdetect.ui.components.MetricTile
import com.mevonics.hyperdetect.ui.components.NoticeBanner
import com.mevonics.hyperdetect.ui.components.OrbitalLoader
import com.mevonics.hyperdetect.ui.components.ProgressBar
import com.mevonics.hyperdetect.ui.components.SectionLabel
import com.mevonics.hyperdetect.ui.components.SpectraCard
import com.mevonics.hyperdetect.ui.navigation.SpectraTopBar
import com.mevonics.hyperdetect.ui.theme.MonoReadout
import com.mevonics.hyperdetect.ui.theme.Spectra

/**
 * Live view of the four-stage analysis pipeline.
 *
 * Every stage state shown here comes from the engine's own emissions — nothing
 * is on a timer, so if inference stalls the UI stalls with it rather than
 * marching to 100% over a stuck job.
 */
@Composable
fun ProcessingScreen(
    imageUri: Uri,
    appViewModel: AppViewModel,
    scanViewModel: ScanViewModel,
    onComplete: (String) -> Unit,
    onCancel: () -> Unit,
) {
    val settings by appViewModel.settings.collectAsStateWithLifecycle()
    val state by scanViewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(imageUri) {
        scanViewModel.analyze(imageUri, settings)
    }

    LaunchedEffect(state.record?.id) {
        state.record?.id?.let { if (state.isComplete) onComplete(it) }
    }

    Column(Modifier.fillMaxSize()) {
        SpectraTopBar(onBack = onCancel, statusText = "Analysing")

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
        ) {
            Spacer(Modifier.height(34.dp))

            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                OrbitalLoader(
                    modifier = Modifier.size(230.dp),
                    progress = state.overallProgress,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${(state.overallProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.headlineLarge,
                            color = Spectra.Cyan,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (state.isRunning) "ANALYZING" else "COMPLETE",
                            style = MaterialTheme.typography.labelMedium,
                            color = Spectra.TextSecondary,
                        )
                    }
                }
            }

            Spacer(Modifier.height(32.dp))

            state.error?.let { message ->
                NoticeBanner(message, icon = Icons.Default.WarningAmber)
                Spacer(Modifier.height(16.dp))
                GhostButton(text = "Back to Upload", onClick = onCancel, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(30.dp))
                return@Column
            }

            SpectraCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Processing Pipeline",
                        style = MaterialTheme.typography.titleLarge,
                        color = Spectra.TextPrimary,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = state.record?.id?.take(8)?.uppercase() ?: "PENDING",
                        style = MaterialTheme.typography.labelSmall,
                        color = Spectra.Cyan,
                    )
                }

                Spacer(Modifier.height(20.dp))

                PipelineStage.entries.forEach { stage ->
                    val status = when {
                        state.completedStages.contains(stage) && state.stage != stage -> StageStatus.COMPLETE
                        state.stage == stage && state.isRunning -> StageStatus.ACTIVE
                        state.stage == stage && !state.isRunning -> StageStatus.COMPLETE
                        stage.ordinal < state.stage.ordinal -> StageStatus.COMPLETE
                        else -> StageStatus.PENDING
                    }
                    StageRow(
                        stage = stage,
                        status = status,
                        progress = when (status) {
                            StageStatus.COMPLETE -> 1f
                            StageStatus.ACTIVE -> state.overallProgress
                            StageStatus.PENDING -> 0f
                        },
                        modifier = Modifier.padding(bottom = 16.dp),
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            if (state.detail.isNotBlank()) {
                Text(
                    text = "> ${state.detail}",
                    style = MonoReadout,
                    color = Spectra.TextTertiary,
                )
                Spacer(Modifier.height(16.dp))
            }

            MetricRow {
                MetricTile(
                    modifier = Modifier.weight(1f),
                    label = "Bands Scanned",
                    value = "${state.record?.bandsScanned ?: 0}",
                    icon = Icons.Default.GridOn,
                )
                MetricTile(
                    modifier = Modifier.weight(1f),
                    label = "Inference",
                    value = "${state.record?.inferenceMs ?: 0} ms",
                    icon = Icons.Default.Memory,
                    accent = Spectra.Violet,
                )
            }

            Spacer(Modifier.height(30.dp))
        }
    }
}

private enum class StageStatus { PENDING, ACTIVE, COMPLETE }

@Composable
private fun StageRow(
    stage: PipelineStage,
    status: StageStatus,
    progress: Float,
    modifier: Modifier = Modifier,
) {
    val accent: Color = when (status) {
        StageStatus.COMPLETE -> Spectra.Cyan
        StageStatus.ACTIVE -> Spectra.Violet
        StageStatus.PENDING -> Spectra.TextTertiary
    }

    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = if (status == StageStatus.PENDING) 0.06f else 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = when (status) {
                    StageStatus.COMPLETE -> Icons.Default.CheckCircle
                    StageStatus.ACTIVE -> Icons.Default.Memory
                    StageStatus.PENDING -> Icons.Default.GridOn
                },
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(19.dp),
            )
        }

        Spacer(Modifier.width(14.dp))

        Column(Modifier.weight(1f)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stage.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (status == StageStatus.PENDING) Spectra.TextTertiary else Spectra.TextPrimary,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = when (status) {
                        StageStatus.COMPLETE -> "COMPLETE"
                        StageStatus.ACTIVE -> "${(progress * 100).toInt()}% ACTIVE"
                        StageStatus.PENDING -> "PENDING"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                )
            }
            Spacer(Modifier.height(8.dp))
            ProgressBar(progress = progress, accent = accent, height = 4.dp)
        }
    }
}
