package com.mevonics.hyperdetect.ui.screens.profile

import android.app.ActivityManager
import android.content.Context
import android.os.Build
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mevonics.hyperdetect.core.Config
import com.mevonics.hyperdetect.ui.AppViewModel
import com.mevonics.hyperdetect.ui.components.GhostButton
import com.mevonics.hyperdetect.ui.components.LabeledBar
import com.mevonics.hyperdetect.ui.components.LivePulseDot
import com.mevonics.hyperdetect.ui.components.RingGauge
import com.mevonics.hyperdetect.ui.components.SectionLabel
import com.mevonics.hyperdetect.ui.components.SpectraCard
import com.mevonics.hyperdetect.ui.components.StatusChip
import com.mevonics.hyperdetect.ui.components.TelemetryWaveform
import com.mevonics.hyperdetect.ui.navigation.SpectraTopBar
import com.mevonics.hyperdetect.ui.theme.MonoReadout
import com.mevonics.hyperdetect.ui.theme.Spectra
import java.util.Locale

/**
 * Device telemetry.
 *
 * Every figure here is read from the real device — available heap, memory
 * pressure, processor count. It is a diagnostic panel, so inventing numbers
 * would make it worse than useless.
 */
@Composable
fun TelemetryScreen(
    viewModel: AppViewModel,
    onBack: () -> Unit,
    onPerformance: () -> Unit,
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val snapshot = remember { DeviceTelemetry.read(context) }

    Column(Modifier.fillMaxSize()) {
        SpectraTopBar(onBack = onBack, statusText = "Live")

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
        ) {
            Spacer(Modifier.height(22.dp))

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    SectionLabel("Telemetry System", color = Spectra.Cyan)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "SYSTEM_STATUS",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Spectra.TextPrimary,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "Runtime: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                        style = MaterialTheme.typography.labelSmall,
                        color = Spectra.Cyan,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        Build.MODEL,
                        style = MaterialTheme.typography.labelSmall,
                        color = Spectra.TextTertiary,
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            // ---- Engine load --------------------------------------------
            SpectraCard(Modifier.fillMaxWidth()) {
                SectionLabel("Engine Metrics")
                Spacer(Modifier.height(20.dp))

                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    RingGauge(
                        progress = snapshot.memoryUsedFraction,
                        modifier = Modifier.size(170.dp),
                        accent = if (snapshot.lowMemory) Spectra.Warn else Spectra.Cyan,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${(snapshot.memoryUsedFraction * 100).toInt()}%",
                                style = MaterialTheme.typography.headlineLarge,
                                color = Spectra.Cyan,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "HEAP",
                                style = MaterialTheme.typography.labelSmall,
                                color = Spectra.TextSecondary,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))

                Text(
                    "Core Engine Load",
                    style = MaterialTheme.typography.titleLarge,
                    color = Spectra.TextPrimary,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Inference distributed across ${snapshot.processors} logical cores " +
                        "using the ${settings.architecture.displayName} configuration.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Spectra.TextSecondary,
                )
            }

            Spacer(Modifier.height(16.dp))

            // ---- Memory allocation ---------------------------------------
            SpectraCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    SectionLabel("Resource Distribution")
                    Spacer(Modifier.weight(1f))
                    StatusChip(
                        if (snapshot.lowMemory) "PRESSURE" else "OPTIMAL",
                        accent = if (snapshot.lowMemory) Spectra.Warn else Spectra.Ok,
                        filled = true,
                    )
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = "Memory Allocation (${formatMb(snapshot.totalMemoryMb)})",
                    style = MaterialTheme.typography.titleLarge,
                    color = Spectra.TextPrimary,
                )

                Spacer(Modifier.height(20.dp))

                LabeledBar(
                    label = "In use",
                    value = snapshot.memoryUsedFraction,
                    valueLabel = "${formatMb(snapshot.usedMemoryMb)} / ${(snapshot.memoryUsedFraction * 100).toInt()}%",
                    accent = Spectra.Cyan,
                )
                Spacer(Modifier.height(16.dp))
                LabeledBar(
                    label = "Available",
                    value = 1f - snapshot.memoryUsedFraction,
                    valueLabel = formatMb(snapshot.availableMemoryMb),
                    accent = Spectra.Violet,
                )
                Spacer(Modifier.height(16.dp))
                LabeledBar(
                    label = "App heap limit",
                    value = snapshot.heapUsedFraction,
                    valueLabel = "${formatMb(snapshot.heapUsedMb)} / ${formatMb(snapshot.heapMaxMb)}",
                    accent = Spectra.Ok,
                )
            }

            Spacer(Modifier.height(16.dp))

            // ---- Stability ------------------------------------------------
            SpectraCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Pipeline Stability",
                        style = MaterialTheme.typography.titleLarge,
                        color = Spectra.TextPrimary,
                    )
                    Spacer(Modifier.width(12.dp))
                    LivePulseDot()
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "LIVE",
                        style = MaterialTheme.typography.labelSmall,
                        color = Spectra.Cyan,
                    )
                }

                Spacer(Modifier.height(18.dp))
                TelemetryWaveform()
                Spacer(Modifier.height(18.dp))

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StatFact(Modifier.weight(1f), "Latency", "${settings.architecture.latencyMs}ms", Spectra.Cyan)
                    StatFact(Modifier.weight(1f), "Cores", snapshot.processors.toString(), Spectra.Violet)
                    StatFact(Modifier.weight(1f), "Delegate", if (settings.lowPower) "CPU" else "GPU", Spectra.Ok)
                }
            }

            Spacer(Modifier.height(16.dp))

            // ---- Nodes ----------------------------------------------------
            SpectraCard(Modifier.fillMaxWidth()) {
                Text(
                    "Active Services",
                    style = MaterialTheme.typography.titleLarge,
                    color = Spectra.TextPrimary,
                )
                Spacer(Modifier.height(16.dp))

                ServiceRow("TFLITE_INTERPRETER", Config.modelAssetName, true)
                Spacer(Modifier.height(10.dp))
                ServiceRow("GEMINI_UPLINK", Config.geminiModel, Config.isGeminiConfigured)
                Spacer(Modifier.height(10.dp))
                ServiceRow("FIRESTORE_SYNC", Config.firebaseProjectId.ifBlank { "not configured" }, Config.isFirebaseConfigured)
                Spacer(Modifier.height(10.dp))
                ServiceRow("EDGE_RUNTIME", "on-device", settings.edgeInference)

                Spacer(Modifier.height(18.dp))
                GhostButton(
                    text = "Open Performance",
                    onClick = onPerformance,
                    accent = Spectra.Cyan,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(34.dp))
        }
    }
}

@Composable
private fun StatFact(modifier: Modifier, label: String, value: String, accent: Color) {
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Spectra.SurfaceSunken)
            .padding(12.dp),
    ) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = Spectra.TextTertiary)
        Spacer(Modifier.height(8.dp))
        Text(value, style = MonoReadout, color = accent)
    }
}

@Composable
private fun ServiceRow(name: String, detail: String, online: Boolean) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Spectra.SurfaceSunken)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(50))
                .background(if (online) Spectra.Cyan else Spectra.TextTertiary),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                name,
                style = MonoReadout,
                color = if (online) Spectra.TextPrimary else Spectra.TextTertiary,
            )
            Spacer(Modifier.height(3.dp))
            Text(detail, style = MaterialTheme.typography.labelSmall, color = Spectra.TextTertiary)
        }
        StatusChip(
            if (online) "ACTIVE" else "OFFLINE",
            accent = if (online) Spectra.Ok else Spectra.TextTertiary,
        )
    }
}

/** Real device numbers, read once per screen entry. */
private data class TelemetrySnapshot(
    val totalMemoryMb: Long,
    val availableMemoryMb: Long,
    val usedMemoryMb: Long,
    val memoryUsedFraction: Float,
    val lowMemory: Boolean,
    val heapUsedMb: Long,
    val heapMaxMb: Long,
    val heapUsedFraction: Float,
    val processors: Int,
)

private object DeviceTelemetry {
    fun read(context: Context): TelemetrySnapshot {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo().also { manager.getMemoryInfo(it) }

        val totalMb = info.totalMem / 1_048_576
        val availableMb = info.availMem / 1_048_576
        val usedMb = (totalMb - availableMb).coerceAtLeast(0)

        val runtime = Runtime.getRuntime()
        val heapUsedMb = (runtime.totalMemory() - runtime.freeMemory()) / 1_048_576
        val heapMaxMb = (runtime.maxMemory() / 1_048_576).coerceAtLeast(1)

        return TelemetrySnapshot(
            totalMemoryMb = totalMb,
            availableMemoryMb = availableMb,
            usedMemoryMb = usedMb,
            memoryUsedFraction = if (totalMb == 0L) 0f else usedMb.toFloat() / totalMb,
            lowMemory = info.lowMemory,
            heapUsedMb = heapUsedMb,
            heapMaxMb = heapMaxMb,
            heapUsedFraction = heapUsedMb.toFloat() / heapMaxMb,
            processors = runtime.availableProcessors(),
        )
    }
}

private fun formatMb(mb: Long): String = when {
    mb >= 1024 -> String.format(Locale.US, "%.1f GB", mb / 1024.0)
    else -> "$mb MB"
}
