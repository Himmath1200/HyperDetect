package com.mevonics.hyperdetect.ui.screens.knowledge

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mevonics.hyperdetect.core.Config
import com.mevonics.hyperdetect.ui.components.GhostButton
import com.mevonics.hyperdetect.ui.components.SectionLabel
import com.mevonics.hyperdetect.ui.components.SpectraCard
import com.mevonics.hyperdetect.ui.components.StatusChip
import com.mevonics.hyperdetect.ui.navigation.SpectraTopBar
import com.mevonics.hyperdetect.ui.theme.MonoReadout
import com.mevonics.hyperdetect.ui.theme.Spectra

/**
 * Integration reference.
 *
 * The snippets describe *this* codebase's real entry points, so a developer can
 * paste them and have them work — a reference that documents an imaginary API
 * is worse than no reference.
 */
@Composable
fun SdkReferenceScreen(onBack: () -> Unit) {
    val context = LocalContext.current

    Column(Modifier.fillMaxSize()) {
        SpectraTopBar(onBack = onBack)

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
        ) {
            Spacer(Modifier.height(22.dp))

            SectionLabel("Knowledge Base", color = Spectra.Cyan)
            Spacer(Modifier.height(10.dp))
            Text(
                "SDK\nReference",
                style = MaterialTheme.typography.displayMedium,
                color = Spectra.TextPrimary,
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "HyperDetect exposes its analysis pipeline through a small Kotlin " +
                    "surface. Everything below is live API in this project.",
                style = MaterialTheme.typography.bodyLarge,
                color = Spectra.TextSecondary,
            )

            Spacer(Modifier.height(20.dp))

            SpectraCard(Modifier.fillMaxWidth(), background = Spectra.SurfaceSunken) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    SectionLabel("Current Build")
                    Spacer(Modifier.weight(1f))
                    StatusChip("v4.0.2", accent = Spectra.Cyan, filled = true)
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "model      ${Config.modelAssetName}\n" +
                        "input      ${Config.modelInputSize}²×3 float32\n" +
                        "gemini     ${Config.geminiModel}\n" +
                        "namespace  com.mevonics.hyperdetect",
                    style = MonoReadout,
                    color = Spectra.TextSecondary,
                )
            }

            Spacer(Modifier.height(26.dp))

            CodeBlock(
                filename = "run_analysis.kt",
                accent = Spectra.Cyan,
                code = """
                    // Run a full analysis and collect staged progress.
                    val services = (application as HyperDetectApp).services

                    services.scanEngine
                        .analyze(imageUri, settings)
                        .collect { progress ->
                            when (progress) {
                                is ScanProgress.Stage ->
                                    log("${'$'}{progress.stage} ${'$'}{progress.overall}")
                                is ScanProgress.Complete ->
                                    handle(progress.result.record)
                                is ScanProgress.Failed ->
                                    showError(progress.message)
                            }
                        }
                """.trimIndent(),
                onCopy = { context.copyToClipboard("run_analysis", it) },
            )

            CodeBlock(
                filename = "detector.kt",
                accent = Spectra.Violet,
                code = """
                    // Direct detector access, bypassing the pipeline.
                    val detector = AnomalyDetector(context)
                    detector.initialize(useGpu = true)

                    val result = detector.detect(
                        bitmap = frame,
                        confidenceThreshold = 0.40f,
                        iouThreshold = 0.45f,
                    )

                    result.detections.forEach { d ->
                        println("${'$'}{d.label} @ ${'$'}{d.confidencePercent}%")
                    }
                """.trimIndent(),
                onCopy = { context.copyToClipboard("detector", it) },
            )

            CodeBlock(
                filename = "spectral.kt",
                accent = Spectra.Ok,
                code = """
                    // Reconstruct a reflectance curve for a region of interest.
                    val profile = SpectralAnalyzer.analyze(
                        bitmap = frame,
                        region = detection.box,
                    )

                    profile.absorptionPeakNm   // strongest feature, in nm
                    profile.varianceScore      // 0..1 structural deviation
                    profile.clusters           // estimated material abundances
                """.trimIndent(),
                onCopy = { context.copyToClipboard("spectral", it) },
            )

            CodeBlock(
                filename = "gemini.kt",
                accent = Spectra.Cyan,
                code = """
                    // Ask Gemini to interpret a completed scan.
                    when (val outcome = services.geminiClient
                        .generateScanReport(record, preview)) {

                        is Outcome.Success -> render(outcome.value)
                        is Outcome.Failure -> showError(outcome.message)
                    }
                """.trimIndent(),
                onCopy = { context.copyToClipboard("gemini", it) },
            )

            CodeBlock(
                filename = "export_model.sh",
                accent = Spectra.Warn,
                code = """
                    # Produce the .tflite this app expects, from Ultralytics.
                    pip install ultralytics

                    yolo export \
                      model=runs/detect/train/weights/best.pt \
                      format=tflite \
                      imgsz=640

                    # Then copy to:
                    #   app/src/main/assets/${Config.modelAssetName}
                    # and list your class names, one per line, in labels.txt
                """.trimIndent(),
                onCopy = { context.copyToClipboard("export", it) },
            )

            Spacer(Modifier.height(10.dp))

            SpectraCard(Modifier.fillMaxWidth()) {
                SectionLabel("Firestore Schema")
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "users/{uid}          OperatorProfile\n" +
                        "scans/{scanId}       queryable scalars + `payload` JSON blob\n" +
                        "  .ownerUid          string   (indexed)\n" +
                        "  .createdAt         number   (indexed, desc)\n" +
                        "  .verdict           string\n" +
                        "  .topConfidence     number\n" +
                        "  .payload           string   full ScanRecord as JSON",
                    style = MonoReadout,
                    color = Spectra.TextSecondary,
                )
            }

            Spacer(Modifier.height(34.dp))
        }
    }
}

@Composable
private fun CodeBlock(
    filename: String,
    code: String,
    accent: Color,
    onCopy: (String) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 18.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Spectra.Void),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(Spectra.SurfaceSunken)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(Spectra.Alert, Spectra.Warn, Spectra.Ok).forEach { dot ->
                    Box(
                        Modifier
                            .size(9.dp)
                            .clip(RoundedCornerShape(50))
                            .background(dot.copy(alpha = 0.7f)),
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Text(filename, style = MonoReadout, color = Spectra.TextTertiary)
            Spacer(Modifier.weight(1f))
            GhostButton(
                text = "Copy",
                icon = Icons.Default.ContentCopy,
                onClick = { onCopy(code) },
                accent = accent,
            )
        }

        // Code must never wrap — horizontal scroll keeps indentation readable.
        Box(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            Text(text = code, style = MonoReadout, color = accent)
        }
    }
}

private fun Context.copyToClipboard(label: String, text: String) {
    val manager = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    manager.setPrimaryClip(ClipData.newPlainText(label, text))
}
