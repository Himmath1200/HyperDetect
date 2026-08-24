package com.mevonics.hyperdetect.data.repository

import android.net.Uri
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.storage.FirebaseStorage
import com.mevonics.hyperdetect.core.Config
import com.mevonics.hyperdetect.core.Outcome
import com.mevonics.hyperdetect.data.local.LocalScanStore
import com.mevonics.hyperdetect.data.model.ScanRecord
import com.mevonics.hyperdetect.data.model.ScanVerdict
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Scan history, local-first.
 *
 * Writes always land on disk before any network attempt, so a scan is never lost
 * to a dropped connection. Cloud sync is best-effort and, when it fails, the
 * record simply stays `synced = false` and is retried on the next [syncPending].
 */
class ScanRepository(
    private val local: LocalScanStore,
    private val firestore: FirebaseFirestore? = runCatching { FirebaseFirestore.getInstance() }.getOrNull(),
    private val storage: FirebaseStorage? = runCatching { FirebaseStorage.getInstance() }.getOrNull(),
) {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val _scans = MutableStateFlow<List<ScanRecord>>(emptyList())
    val scans: StateFlow<List<ScanRecord>> = _scans.asStateFlow()

    private val cloudEnabled: Boolean get() = Config.isFirebaseConfigured && firestore != null

    suspend fun refresh(uid: String?): List<ScanRecord> {
        _scans.value = local.loadAll()
        if (cloudEnabled && !uid.isNullOrBlank()) {
            runCatching { fetchRemote(uid) }
                .getOrNull()
                ?.takeIf { it.isNotEmpty() }
                ?.let { _scans.value = local.upsertAll(it) }
        }
        return _scans.value
    }

    /** Persists locally and returns immediately; the caller may then [sync]. */
    suspend fun save(record: ScanRecord): ScanRecord {
        _scans.value = local.upsert(record)
        return record
    }

    fun findById(id: String): ScanRecord? = _scans.value.firstOrNull { it.id == id }

    suspend fun delete(id: String, uid: String?) {
        _scans.value = local.delete(id)
        if (cloudEnabled && !uid.isNullOrBlank()) {
            runCatching { firestore!!.collection(SCANS).document(id).delete().await() }
        }
    }

    suspend fun clearAll() {
        local.clear()
        _scans.value = emptyList()
    }

    suspend fun cacheSizeBytes(): Long = local.sizeBytes()

    /**
     * Uploads the source image to Storage, then writes the document to
     * Firestore. Returns the record updated with the remote URL and sync flag.
     */
    suspend fun sync(record: ScanRecord, uid: String): Outcome<ScanRecord> {
        if (!cloudEnabled) return Outcome.Failure("Firebase is not configured; the scan is stored locally.")

        return try {
            var updated = record.copy(ownerUid = uid)

            if (record.remoteImageUrl.isBlank() && record.localImageUri.isNotBlank() && storage != null) {
                val ref = storage.reference.child("scans/$uid/${record.id}.jpg")
                ref.putFile(Uri.parse(record.localImageUri)).await()
                updated = updated.copy(remoteImageUrl = ref.downloadUrl.await().toString())
            }

            updated = updated.copy(synced = true)
            firestore!!.collection(SCANS).document(record.id).set(updated.toMap()).await()
            _scans.value = local.upsert(updated)
            Outcome.Success(updated)
        } catch (t: Throwable) {
            Outcome.Failure(t.message ?: "Cloud sync failed; the scan is safe on this device.", t)
        }
    }

    /** Retries every record that has not reached the cloud yet. */
    suspend fun syncPending(uid: String): Int {
        if (!cloudEnabled) return 0
        val pending = _scans.value.filterNot { it.synced }
        var succeeded = 0
        pending.forEach { if (sync(it, uid).isSuccess) succeeded++ }
        return succeeded
    }

    // ---- Aggregates used by Home / Profile ---------------------------------

    fun stats(): ScanStats {
        val all = _scans.value
        val anomalies = all.count { it.scanVerdict == ScanVerdict.ANOMALY }
        val accuracy = all.mapNotNull { it.topConfidence.takeIf { c -> c > 0f } }
        return ScanStats(
            totalScans = all.size,
            anomaliesDetected = anomalies,
            averageConfidence = if (accuracy.isEmpty()) 0f else accuracy.average().toFloat(),
            criticalCount = all.count { it.scanVerdict == ScanVerdict.ANOMALY && it.topConfidence >= 0.9f },
        )
    }

    private suspend fun fetchRemote(uid: String): List<ScanRecord> {
        val snapshot = firestore!!.collection(SCANS)
            .whereEqualTo("ownerUid", uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(200)
            .get()
            .await()

        return snapshot.documents.mapNotNull { doc ->
            // Detections/bands are nested lists; round-tripping the whole document
            // through kotlinx JSON is simpler and safer than hand-mapping each field.
            runCatching {
                val payload = doc.get(PAYLOAD) as? String ?: return@runCatching null
                json.decodeFromString<ScanRecord>(payload).copy(synced = true)
            }.getOrNull()
        }
    }

    /**
     * Firestore document shape: queryable scalars at the top level plus the full
     * record as a JSON blob. Keeps queries cheap without writing a converter for
     * every nested type.
     */
    private fun ScanRecord.toMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "ownerUid" to ownerUid,
        "title" to title,
        "createdAt" to createdAt,
        "verdict" to verdict,
        "topConfidence" to topConfidence,
        "modelId" to modelId,
        "anomalyCount" to detections.size,
        "remoteImageUrl" to remoteImageUrl,
        "latitude" to geoTag?.latitude,
        "longitude" to geoTag?.longitude,
        PAYLOAD to json.encodeToString(this),
    )

    private companion object {
        const val SCANS = "scans"
        const val PAYLOAD = "payload"
    }
}

data class ScanStats(
    val totalScans: Int = 0,
    val anomaliesDetected: Int = 0,
    val averageConfidence: Float = 0f,
    val criticalCount: Int = 0,
)
