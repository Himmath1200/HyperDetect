package com.mevonics.hyperdetect.ui.screens.upload

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Storage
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.mevonics.hyperdetect.core.ImageLoader
import com.mevonics.hyperdetect.ui.AppViewModel
import com.mevonics.hyperdetect.ui.components.GhostButton
import com.mevonics.hyperdetect.ui.components.MetricRow
import com.mevonics.hyperdetect.ui.components.MetricTile
import com.mevonics.hyperdetect.ui.components.NoticeBanner
import com.mevonics.hyperdetect.ui.components.PrimaryButton
import com.mevonics.hyperdetect.ui.components.SectionLabel
import com.mevonics.hyperdetect.ui.components.SpectraCard
import com.mevonics.hyperdetect.ui.components.StatusChip
import com.mevonics.hyperdetect.ui.navigation.SpectraTopBar
import com.mevonics.hyperdetect.ui.theme.MonoReadout
import com.mevonics.hyperdetect.ui.theme.Spectra
import java.util.Locale

/**
 * Cube ingest: pick from the gallery or capture a frame, then hand off to the
 * pipeline.
 *
 * Camera permission is requested only at the moment capture is tapped — asking
 * on screen entry for a feature the operator may not use is a common way to get
 * permanently denied.
 */
@Composable
fun UploadScreen(
    viewModel: AppViewModel,
    onAnalyze: (Uri) -> Unit,
    onProfile: () -> Unit,
) {
    val context = LocalContext.current
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val scans by viewModel.scans.collectAsStateWithLifecycle()

    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCaptureUri by remember { mutableStateOf<Uri?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            notice = null
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture(),
    ) { captured ->
        if (captured) {
            selectedUri = pendingCaptureUri
            notice = null
        } else {
            notice = "Capture cancelled."
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            val file = ImageLoader.newCaptureTarget(context)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            pendingCaptureUri = uri
            cameraLauncher.launch(uri)
        } else {
            notice = "Camera access is required to capture a scan."
        }
    }

    Column(Modifier.fillMaxSize()) {
        SpectraTopBar(avatarUrl = profile?.avatarUrl, onAvatarClick = onProfile)

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
        ) {
            Spacer(Modifier.height(22.dp))

            SectionLabel("System / Core / Ingest", color = Spectra.Cyan)
            Spacer(Modifier.height(8.dp))
            Text("CUBE_UPLOAD", style = MaterialTheme.typography.headlineMedium, color = Spectra.TextPrimary)
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier
                    .width(56.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Spectra.Cyan),
            )

            Spacer(Modifier.height(24.dp))

            DropZone(
                selectedUri = selectedUri,
                onPickImage = {
                    galleryLauncher.launch(
                        androidx.activity.result.PickVisualMediaRequest(
                            ActivityResultContracts.PickVisualMedia.ImageOnly,
                        )
                    )
                },
                onCapture = {
                    cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
                },
                onClear = { selectedUri = null },
            )

            notice?.let {
                Spacer(Modifier.height(14.dp))
                NoticeBanner(it, accent = Spectra.Warn, icon = Icons.Default.WarningAmber)
            }

            if (selectedUri != null) {
                Spacer(Modifier.height(18.dp))
                PrimaryButton(
                    text = "Run Analysis",
                    icon = Icons.Default.Insights,
                    brush = Spectra.AccentSweep,
                    onClick = { selectedUri?.let(onAnalyze) },
                )
            }

            Spacer(Modifier.height(22.dp))

            MetricRow {
                MetricTile(
                    modifier = Modifier.weight(1f),
                    label = "Available Storage",
                    value = remember { formatFreeSpace(context) },
                    icon = Icons.Default.Storage,
                )
                MetricTile(
                    modifier = Modifier.weight(1f),
                    label = "Band Processing",
                    value = "420 MHz",
                    icon = Icons.Default.Memory,
                    accent = Spectra.Violet,
                )
            }

            Spacer(Modifier.height(28.dp))

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SectionLabel("Recent_Syncs")
                Spacer(Modifier.weight(1f))
                Text(
                    text = "COUNT: ${scans.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Spectra.TextTertiary,
                )
            }

            Spacer(Modifier.height(12.dp))

            if (scans.isEmpty()) {
                SpectraCard(Modifier.fillMaxWidth()) {
                    Text(
                        text = "No cubes ingested yet. Upload or capture a frame to begin.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Spectra.TextTertiary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                scans.take(4).forEach { scan ->
                    SyncRow(
                        name = scan.title,
                        detail = "${scan.bandsScanned} bands • ${scan.inferenceMs}ms",
                        status = if (scan.synced) SyncStatus.SYNCED else SyncStatus.LOCAL,
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                }
            }

            Spacer(Modifier.height(30.dp))
        }
    }
}

@Composable
private fun DropZone(
    selectedUri: Uri?,
    onPickImage: () -> Unit,
    onCapture: () -> Unit,
    onClear: () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)

    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Spectra.SurfaceSunken)
            .border(1.dp, Spectra.Cyan.copy(alpha = 0.35f), shape)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (selectedUri != null) {
            AsyncImage(
                model = selectedUri,
                contentDescription = "Selected scan",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(12.dp)),
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatusChip("READY", accent = Spectra.Ok, filled = true)
                StatusChip("QUEUED FOR INFERENCE", accent = Spectra.Cyan)
            }
            Spacer(Modifier.height(16.dp))
            GhostButton(text = "Choose Different", onClick = onClear)
        } else {
            Box(
                Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Spectra.Cyan.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.CloudUpload,
                    contentDescription = null,
                    tint = Spectra.Cyan,
                    modifier = Modifier.size(34.dp),
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                "HYPERSPECTRAL DROP",
                style = MaterialTheme.typography.labelLarge,
                color = Spectra.TextPrimary,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "JPEG / PNG frames, or capture live from the sensor",
                style = MaterialTheme.typography.bodySmall,
                color = Spectra.TextTertiary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(22.dp))
            PrimaryButton(
                text = "Upload File",
                icon = Icons.Default.CloudUpload,
                onClick = onPickImage,
            )
            Spacer(Modifier.height(12.dp))
            GhostButton(
                text = "Capture Frame",
                icon = Icons.Default.CameraAlt,
                onClick = onCapture,
                accent = Spectra.Cyan,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private enum class SyncStatus(val label: String, val accent: Color, val icon: ImageVector) {
    SYNCED("SYNCED", Spectra.Ok, Icons.Default.CheckCircle),
    LOCAL("LOCAL ONLY", Spectra.Violet, Icons.Default.HourglassEmpty),
}

@Composable
private fun SyncRow(
    name: String,
    detail: String,
    status: SyncStatus,
    modifier: Modifier = Modifier,
) {
    com.mevonics.hyperdetect.ui.components.AccentSpineCard(
        accent = status.accent,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(status.accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(status.icon, null, tint = status.accent, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MonoReadout,
                    color = Spectra.TextPrimary,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
                Spacer(Modifier.height(4.dp))
                Text(detail, style = MaterialTheme.typography.bodySmall, color = Spectra.TextTertiary)
            }
            Spacer(Modifier.width(10.dp))
            StatusChip(status.label, accent = status.accent)
        }
    }
}

/** Free bytes on internal storage, as a human-readable string. */
private fun formatFreeSpace(context: android.content.Context): String {
    val free = context.filesDir.freeSpace
    val gb = free / 1_073_741_824.0
    return if (gb >= 1) {
        String.format(Locale.US, "%.1f GB", gb)
    } else {
        String.format(Locale.US, "%.0f MB", free / 1_048_576.0)
    }
}
