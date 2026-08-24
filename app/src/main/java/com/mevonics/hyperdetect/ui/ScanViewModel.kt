package com.mevonics.hyperdetect.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mevonics.hyperdetect.HyperDetectApp
import com.mevonics.hyperdetect.core.ImageLoader
import com.mevonics.hyperdetect.core.Outcome
import com.mevonics.hyperdetect.data.ai.HeatmapRenderer
import com.mevonics.hyperdetect.data.local.AppSettings
import com.mevonics.hyperdetect.data.model.ScanRecord
import com.mevonics.hyperdetect.domain.PipelineStage
import com.mevonics.hyperdetect.domain.ScanProgress
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Drives a single analysis run and holds the resulting imagery.
 *
 * Bitmaps live here rather than in [ScanRecord] so the record stays serialisable
 * and the (large) pixel buffers are released with the ViewModel.
 */
class ScanViewModel(application: Application) : AndroidViewModel(application) {

    private val services = (application as HyperDetectApp).services

    private val _state = MutableStateFlow(ScanUiState())
    val state: StateFlow<ScanUiState> = _state.asStateFlow()

    fun analyze(imageUri: Uri, settings: AppSettings) {
        if (_state.value.isRunning) return
        _state.value = ScanUiState(isRunning = true)

        viewModelScope.launch {
            services.scanEngine.analyze(imageUri, settings).collect { progress ->
                when (progress) {
                    is ScanProgress.Stage -> _state.value = _state.value.copy(
                        stage = progress.stage,
                        overallProgress = progress.overall,
                        detail = progress.detail,
                        completedStages = _state.value.completedStages + stagesBefore(progress.stage),
                    )

                    is ScanProgress.Failed -> _state.value = _state.value.copy(
                        isRunning = false,
                        error = progress.message,
                    )

                    is ScanProgress.Complete -> {
                        val output = progress.result
                        val saved = services.scanRepository.save(output.record)

                        _state.value = _state.value.copy(
                            isRunning = false,
                            overallProgress = 1f,
                            completedStages = PipelineStage.entries.toSet(),
                            record = saved,
                            sourceBitmap = output.sourceBitmap,
                            heatmapBitmap = output.heatmap,
                            overlayBitmap = HeatmapRenderer.composite(output.sourceBitmap, output.heatmap),
                            simulated = !output.modelBacked,
                        )

                        syncIfEnabled(saved, settings)
                        if (settings.aiReports) generateReport(saved, output.sourceBitmap)
                    }
                }
            }
        }
    }

    /** Loads imagery for a record opened from history (bitmaps are not persisted). */
    fun loadExisting(scanId: String) {
        val record = services.scanRepository.findById(scanId) ?: return
        if (_state.value.record?.id == scanId && _state.value.sourceBitmap != null) return

        _state.value = _state.value.copy(record = record, isRunning = false)
        viewModelScope.launch {
            val bitmap = ImageLoader.decode(getApplication(), Uri.parse(record.localImageUri))
                ?: return@launch
            val heatmap = HeatmapRenderer.render(record.detections, bitmap.width, bitmap.height)
            _state.value = _state.value.copy(
                sourceBitmap = bitmap,
                heatmapBitmap = heatmap,
                overlayBitmap = HeatmapRenderer.composite(bitmap, heatmap),
            )
        }
    }

    fun regenerateReport() {
        val record = _state.value.record ?: return
        generateReport(record, _state.value.sourceBitmap)
    }

    private fun generateReport(record: ScanRecord, preview: Bitmap?) {
        _state.value = _state.value.copy(reportState = ReportState.Generating)
        viewModelScope.launch {
            when (val result = services.geminiClient.generateScanReport(record, preview)) {
                is Outcome.Success -> {
                    val updated = record.copy(aiSummary = result.value)
                    services.scanRepository.save(updated)
                    _state.value = _state.value.copy(
                        record = updated,
                        reportState = ReportState.Ready(result.value),
                    )
                }
                is Outcome.Failure -> _state.value = _state.value.copy(
                    reportState = ReportState.Failed(result.message),
                )
            }
        }
    }

    private fun syncIfEnabled(record: ScanRecord, settings: AppSettings) {
        if (!settings.cloudSync) return
        val uid = services.authRepository.currentUid ?: return
        viewModelScope.launch {
            val result = services.scanRepository.sync(record, uid)
            if (result is Outcome.Success) {
                _state.value = _state.value.copy(record = result.value)
            }
        }
    }

    fun reset() {
        _state.value = ScanUiState()
    }

    private fun stagesBefore(stage: PipelineStage): Set<PipelineStage> =
        PipelineStage.entries.filter { it.ordinal < stage.ordinal }.toSet()
}

data class ScanUiState(
    val isRunning: Boolean = false,
    val stage: PipelineStage = PipelineStage.INGESTION,
    val overallProgress: Float = 0f,
    val detail: String = "",
    val completedStages: Set<PipelineStage> = emptySet(),
    val record: ScanRecord? = null,
    val sourceBitmap: Bitmap? = null,
    val heatmapBitmap: Bitmap? = null,
    val overlayBitmap: Bitmap? = null,
    /** True when no .tflite model was bundled and results came from the stand-in. */
    val simulated: Boolean = false,
    val reportState: ReportState = ReportState.Idle,
    val error: String? = null,
) {
    val isComplete: Boolean get() = record != null && !isRunning && error == null
}

sealed interface ReportState {
    data object Idle : ReportState
    data object Generating : ReportState
    data class Ready(val text: String) : ReportState
    data class Failed(val message: String) : ReportState
}
