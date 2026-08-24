package com.mevonics.hyperdetect.data.model

import kotlinx.serialization.Serializable

/**
 * One detected anomaly.
 *
 * [box] is normalised to 0..1 against the *original* image so the same record
 * draws correctly at any preview size without carrying pixel dimensions around.
 */
@Serializable
data class Detection(
    val label: String = "",
    val classIndex: Int = 0,
    val confidence: Float = 0f,
    val box: BoundingBox = BoundingBox(),
) {
    val confidencePercent: Float get() = confidence * 100f
}

@Serializable
data class BoundingBox(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 0f,
    val bottom: Float = 0f,
) {
    val width: Float get() = (right - left).coerceAtLeast(0f)
    val height: Float get() = (bottom - top).coerceAtLeast(0f)
    val area: Float get() = width * height
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f

    /** Intersection-over-union, used by non-max suppression. */
    fun iou(other: BoundingBox): Float {
        val interLeft = maxOf(left, other.left)
        val interTop = maxOf(top, other.top)
        val interRight = minOf(right, other.right)
        val interBottom = minOf(bottom, other.bottom)
        val interW = (interRight - interLeft).coerceAtLeast(0f)
        val interH = (interBottom - interTop).coerceAtLeast(0f)
        val intersection = interW * interH
        val union = area + other.area - intersection
        return if (union <= 0f) 0f else intersection / union
    }
}

/** Optional GPS tag captured at scan time. */
@Serializable
data class GeoTag(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val accuracyMeters: Float = 0f,
) {
    fun format(): String {
        val ns = if (latitude >= 0) "N" else "S"
        val ew = if (longitude >= 0) "E" else "W"
        return "%.4f° %s, %.4f° %s".format(kotlin.math.abs(latitude), ns, kotlin.math.abs(longitude), ew)
    }
}

/** One reflectance sample in the synthesised spectral signature. */
@Serializable
data class SpectralBand(
    val wavelengthNm: Int = 0,
    val reflectance: Float = 0f,
)

/** Material abundance estimated from the signature (the "Detected Clusters" card). */
@Serializable
data class MaterialCluster(
    val name: String = "",
    val abundance: Float = 0f,
)

enum class ScanVerdict { NORMAL, ANOMALY, INCONCLUSIVE }

enum class ModelArchitecture(
    val id: String,
    val displayName: String,
    val blurb: String,
    val headlineMetricLabel: String,
    val headlineMetric: String,
    val latencyMs: Int,
) {
    CNN(
        id = "cnn",
        displayName = "CNN Model",
        blurb = "Optimized for spatial hierarchy and image pattern recognition. High-throughput visual processing.",
        headlineMetricLabel = "ACCURACY",
        headlineMetric = "98.4%",
        latencyMs = 14,
    ),
    AUTOENCODER(
        id = "autoencoder",
        displayName = "Autoencoder",
        blurb = "Unsupervised feature learning and dimensionality reduction. Ideal for anomaly detection.",
        headlineMetricLabel = "EFFICIENCY",
        headlineMetric = "96.1%",
        latencyMs = 8,
    ),
    HYBRID(
        id = "hybrid",
        displayName = "Hybrid (CNN+AE)",
        blurb = "Fused architecture combining visual extraction with latent space optimization. Versatile performance.",
        headlineMetricLabel = "PRECISION",
        headlineMetric = "99.2%",
        latencyMs = 22,
    );

    companion object {
        fun fromId(id: String?): ModelArchitecture =
            entries.firstOrNull { it.id == id } ?: HYBRID
    }
}

/**
 * A completed analysis. This is the Firestore document shape as well as the
 * in-memory model — kept flat and primitive-typed so it round-trips through
 * Firestore without custom converters.
 */
@Serializable
data class ScanRecord(
    val id: String = "",
    val ownerUid: String = "",
    val title: String = "",
    /** Local file:// or content:// URI of the source image. */
    val localImageUri: String = "",
    /** Firebase Storage download URL, empty until uploaded. */
    val remoteImageUrl: String = "",
    val createdAt: Long = 0L,
    val verdict: String = ScanVerdict.NORMAL.name,
    val detections: List<Detection> = emptyList(),
    val topConfidence: Float = 0f,
    val modelId: String = ModelArchitecture.HYBRID.id,
    val inferenceMs: Long = 0L,
    val bandsScanned: Int = 0,
    val geoTag: GeoTag? = null,
    val spectralSignature: List<SpectralBand> = emptyList(),
    val materialClusters: List<MaterialCluster> = emptyList(),
    /** Wavelength of the strongest absorption feature, in nm. */
    val absorptionPeakNm: Int = 0,
    /** Deviation from the historical baseline for this coordinate, 0..1. */
    val varianceScore: Float = 0f,
    /** Gemini-authored narrative report; empty until generated. */
    val aiSummary: String = "",
    val synced: Boolean = false,
) {
    val scanVerdict: ScanVerdict
        get() = runCatching { ScanVerdict.valueOf(verdict) }.getOrDefault(ScanVerdict.NORMAL)

    val architecture: ModelArchitecture get() = ModelArchitecture.fromId(modelId)

    val anomalyCount: Int get() = detections.size
}

/** Operator profile mirrored from Firestore `users/{uid}`. */
@Serializable
data class OperatorProfile(
    val uid: String = "",
    val fullName: String = "",
    val email: String = "",
    val organization: String = "",
    val role: String = "Senior ML Architect",
    val credential: String = "Spectral Analysis Authorization",
    val authLevel: Int = 7,
    val avatarUrl: String = "",
    val totalScans: Int = 0,
    val anomaliesFound: Int = 0,
    val avgAccuracy: Float = 0f,
    val createdAt: Long = 0L,
)

enum class AlertSeverity { CRITICAL, SUCCESS, INFO, MUTED }

/** An entry in the System Monitoring feed. */
@Serializable
data class SystemAlert(
    val id: String = "",
    val title: String = "",
    val body: String = "",
    val severity: String = AlertSeverity.INFO.name,
    val timestamp: Long = 0L,
    val actionLabel: String = "",
    val tags: List<String> = emptyList(),
    val read: Boolean = false,
) {
    val alertSeverity: AlertSeverity
        get() = runCatching { AlertSeverity.valueOf(severity) }.getOrDefault(AlertSeverity.INFO)
}
