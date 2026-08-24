package com.mevonics.hyperdetect.data.local

import android.content.Context
import com.mevonics.hyperdetect.data.model.ScanRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Durable on-device scan history.
 *
 * This is the source of truth the UI reads from: Firestore syncs *into* it, so
 * history is instant and works with no connection. One JSON file rather than a
 * database — scan counts are in the hundreds, and a single atomic rewrite is
 * simpler to reason about than migrations.
 */
class LocalScanStore(context: Context) {

    private val file = File(context.filesDir, "scans.json")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = false }

    suspend fun loadAll(): List<ScanRecord> = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext emptyList()
        runCatching {
            json.decodeFromString<List<ScanRecord>>(file.readText())
        }.getOrElse {
            // A corrupt history file must never brick the app; start clean.
            file.delete()
            emptyList()
        }.sortedByDescending { it.createdAt }
    }

    suspend fun upsert(record: ScanRecord): List<ScanRecord> = withContext(Dispatchers.IO) {
        val merged = loadAll().filterNot { it.id == record.id } + record
        writeAll(merged)
        merged.sortedByDescending { it.createdAt }
    }

    suspend fun upsertAll(records: List<ScanRecord>): List<ScanRecord> = withContext(Dispatchers.IO) {
        val byId = loadAll().associateBy { it.id }.toMutableMap()
        records.forEach { byId[it.id] = it }
        val merged = byId.values.toList()
        writeAll(merged)
        merged.sortedByDescending { it.createdAt }
    }

    suspend fun delete(id: String): List<ScanRecord> = withContext(Dispatchers.IO) {
        val remaining = loadAll().filterNot { it.id == id }
        writeAll(remaining)
        remaining
    }

    suspend fun clear() = withContext(Dispatchers.IO) {
        file.delete()
        Unit
    }

    /** Approximate on-disk footprint, for the "Clear Cache" row in Settings. */
    suspend fun sizeBytes(): Long = withContext(Dispatchers.IO) {
        if (file.exists()) file.length() else 0L
    }

    private fun writeAll(records: List<ScanRecord>) {
        // Write-then-rename: a crash mid-write leaves the old file intact.
        val temp = File(file.parentFile, "${file.name}.tmp")
        temp.writeText(json.encodeToString(records.sortedByDescending { it.createdAt }))
        if (file.exists()) file.delete()
        temp.renameTo(file)
    }
}
