package com.mevonics.hyperdetect.data.local

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mevonics.hyperdetect.core.Config
import com.mevonics.hyperdetect.data.model.ModelArchitecture
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "hyperdetect_settings")

/**
 * Everything the operator can tune from Settings / Model Parameters.
 * Backed by DataStore so reads are a cold [Flow] and writes are transactional.
 */
class SettingsStore(private val context: Context) {

    val settings: Flow<AppSettings> = context.dataStore.data.map { it.toSettings() }

    suspend fun setArchitecture(architecture: ModelArchitecture) =
        put(Keys.ARCHITECTURE, architecture.id)

    suspend fun setConfidenceThreshold(value: Float) =
        put(Keys.CONFIDENCE, value.coerceIn(0.05f, 0.95f))

    suspend fun setIouThreshold(value: Float) = put(Keys.IOU, value.coerceIn(0.1f, 0.9f))
    suspend fun setAutoPreprocessing(enabled: Boolean) = put(Keys.AUTO_PREPROCESS, enabled)
    suspend fun setCloudSync(enabled: Boolean) = put(Keys.CLOUD_SYNC, enabled)
    suspend fun setEdgeInference(enabled: Boolean) = put(Keys.EDGE_INFERENCE, enabled)
    suspend fun setHighPrecision(enabled: Boolean) = put(Keys.HIGH_PRECISION, enabled)
    suspend fun setLowPower(enabled: Boolean) = put(Keys.LOW_POWER, enabled)
    suspend fun setGeoTagging(enabled: Boolean) = put(Keys.GEO_TAGGING, enabled)
    suspend fun setAiReports(enabled: Boolean) = put(Keys.AI_REPORTS, enabled)

    private suspend fun <T> put(key: Preferences.Key<T>, value: T) {
        context.dataStore.edit { it[key] = value }
    }

    private fun Preferences.toSettings() = AppSettings(
        architecture = ModelArchitecture.fromId(this[Keys.ARCHITECTURE]),
        confidenceThreshold = this[Keys.CONFIDENCE] ?: Config.defaultConfidenceThreshold,
        iouThreshold = this[Keys.IOU] ?: Config.defaultIouThreshold,
        autoPreprocessing = this[Keys.AUTO_PREPROCESS] ?: true,
        cloudSync = this[Keys.CLOUD_SYNC] ?: Config.isFirebaseConfigured,
        edgeInference = this[Keys.EDGE_INFERENCE] ?: true,
        highPrecision = this[Keys.HIGH_PRECISION] ?: true,
        lowPower = this[Keys.LOW_POWER] ?: false,
        geoTagging = this[Keys.GEO_TAGGING] ?: true,
        aiReports = this[Keys.AI_REPORTS] ?: Config.isGeminiConfigured,
    )

    private object Keys {
        val ARCHITECTURE = stringPreferencesKey("architecture")
        val CONFIDENCE = floatPreferencesKey("confidence_threshold")
        val IOU = floatPreferencesKey("iou_threshold")
        val AUTO_PREPROCESS = booleanPreferencesKey("auto_preprocessing")
        val CLOUD_SYNC = booleanPreferencesKey("cloud_sync")
        val EDGE_INFERENCE = booleanPreferencesKey("edge_inference")
        val HIGH_PRECISION = booleanPreferencesKey("high_precision")
        val LOW_POWER = booleanPreferencesKey("low_power")
        val GEO_TAGGING = booleanPreferencesKey("geo_tagging")
        val AI_REPORTS = booleanPreferencesKey("ai_reports")
    }
}

data class AppSettings(
    val architecture: ModelArchitecture = ModelArchitecture.HYBRID,
    val confidenceThreshold: Float = Config.defaultConfidenceThreshold,
    val iouThreshold: Float = Config.defaultIouThreshold,
    val autoPreprocessing: Boolean = true,
    val cloudSync: Boolean = false,
    val edgeInference: Boolean = true,
    val highPrecision: Boolean = true,
    val lowPower: Boolean = false,
    val geoTagging: Boolean = true,
    val aiReports: Boolean = false,
) {
    /** Detection sensitivity as shown on the slider: high sensitivity = low threshold. */
    val sensitivityPercent: Int get() = ((1f - confidenceThreshold) * 100f).toInt()
}
