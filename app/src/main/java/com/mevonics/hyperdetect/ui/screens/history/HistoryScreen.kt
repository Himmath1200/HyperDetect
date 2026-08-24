package com.mevonics.hyperdetect.ui.screens.history

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.mevonics.hyperdetect.data.model.ScanRecord
import com.mevonics.hyperdetect.data.model.ScanVerdict
import com.mevonics.hyperdetect.ui.AppViewModel
import com.mevonics.hyperdetect.ui.components.FilterPill
import com.mevonics.hyperdetect.ui.components.SectionLabel
import com.mevonics.hyperdetect.ui.components.SpectraCard
import com.mevonics.hyperdetect.ui.components.StatusChip
import com.mevonics.hyperdetect.ui.navigation.SpectraTopBar
import com.mevonics.hyperdetect.ui.theme.MonoReadout
import com.mevonics.hyperdetect.ui.theme.Spectra
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class HistoryFilter(val label: String) {
    ALL("All Scans"),
    ANOMALIES("Anomalies"),
    NORMAL("Normal"),
}

/** Searchable, filterable list of past analyses. */
@Composable
fun HistoryScreen(
    viewModel: AppViewModel,
    onOpenScan: (String) -> Unit,
    onNotifications: () -> Unit,
    onProfile: () -> Unit,
) {
    val scans by viewModel.scans.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(HistoryFilter.ALL) }

    LaunchedEffect(Unit) { viewModel.refreshScans() }

    val visible = remember(scans, query, filter) {
        scans.filter { scan ->
            val matchesFilter = when (filter) {
                HistoryFilter.ALL -> true
                HistoryFilter.ANOMALIES -> scan.scanVerdict == ScanVerdict.ANOMALY
                HistoryFilter.NORMAL -> scan.scanVerdict == ScanVerdict.NORMAL
            }
            val matchesQuery = query.isBlank() ||
                scan.title.contains(query, ignoreCase = true) ||
                scan.detections.any { it.label.contains(query, ignoreCase = true) }
            matchesFilter && matchesQuery
        }
    }

    Column(Modifier.fillMaxSize()) {
        SpectraTopBar(avatarUrl = profile?.avatarUrl, onAvatarClick = onProfile)

        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
        ) {
            item {
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = {
                            Text("Search past scans…", style = MonoReadout, color = Spectra.TextTertiary)
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Search, null, tint = Spectra.TextTertiary, modifier = Modifier.size(18.dp))
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        textStyle = MonoReadout.copy(color = Spectra.TextPrimary),
                        keyboardOptions = KeyboardOptions.Default,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Spectra.Cyan,
                            unfocusedBorderColor = Spectra.Border,
                            focusedContainerColor = Spectra.Surface,
                            unfocusedContainerColor = Spectra.Surface,
                            cursorColor = Spectra.Cyan,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(12.dp))
                    Box(
                        Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Spectra.Surface)
                            .border(1.dp, Spectra.Border, RoundedCornerShape(14.dp))
                            .clickable(onClick = onNotifications),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Default.NotificationsNone,
                            contentDescription = "Notifications",
                            tint = Spectra.Cyan,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HistoryFilter.entries.forEach { entry ->
                        FilterPill(
                            text = entry.label,
                            selected = filter == entry,
                            onClick = { filter = entry },
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))
                SectionLabel("Recent Hyperspectral Analyses")
                Spacer(Modifier.height(14.dp))
            }

            if (visible.isEmpty()) {
                item {
                    SpectraCard(Modifier.fillMaxWidth()) {
                        Text(
                            text = if (scans.isEmpty()) {
                                "No scans yet. Run one from the Upload tab."
                            } else {
                                "No scans match this filter."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Spectra.TextTertiary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            } else {
                items(visible, key = { it.id }) { scan ->
                    ScanListItem(
                        scan = scan,
                        onClick = { onOpenScan(scan.id) },
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
            }

            item { Spacer(Modifier.height(30.dp)) }
        }
    }
}

/**
 * One row in the history list. Shared with Home's "recent" section so both
 * places stay identical when the row changes.
 */
@Composable
fun ScanListItem(
    scan: ScanRecord,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = when (scan.scanVerdict) {
        ScanVerdict.ANOMALY -> Spectra.Alert
        ScanVerdict.INCONCLUSIVE -> Spectra.Warn
        ScanVerdict.NORMAL -> Spectra.Cyan
    }

    SpectraCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = 12.dp,
        onClick = onClick,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Spectra.SurfaceSunken),
                contentAlignment = Alignment.Center,
            ) {
                if (scan.localImageUri.isNotBlank()) {
                    AsyncImage(
                        model = scan.remoteImageUrl.ifBlank { scan.localImageUri },
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                }
            }

            Spacer(Modifier.width(14.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    text = scan.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Spectra.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.US).format(Date(scan.createdAt)),
                    style = MaterialTheme.typography.labelSmall,
                    color = Spectra.TextTertiary,
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(7.dp)
                            .clip(RoundedCornerShape(50))
                            .background(accent),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when (scan.scanVerdict) {
                            ScanVerdict.ANOMALY -> "ANOMALY DETECTED"
                            ScanVerdict.INCONCLUSIVE -> "INCONCLUSIVE"
                            ScanVerdict.NORMAL -> "NORMAL PARAMETERS"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                    )
                }
            }

            Spacer(Modifier.width(10.dp))

            Column(horizontalAlignment = Alignment.End) {
                StatusChip(
                    text = "%.0f%%".format(scan.topConfidence * 100f),
                    accent = accent,
                    filled = true,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "ACCURACY",
                    style = MaterialTheme.typography.labelSmall,
                    color = Spectra.TextTertiary,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}
