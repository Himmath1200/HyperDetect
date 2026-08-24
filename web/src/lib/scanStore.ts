'use client';

import {
  get,
  limitToLast,
  orderByChild,
  query,
  ref,
  remove as removeNode,
  set,
} from 'firebase/database';
import { firebaseRtdb } from './firebase';
import { isFirebaseConfigured } from './config';
import type { ScanRecord, ScanStats } from './types';

/**
 * Scan history, local-first.
 *
 * Writes land in localStorage before any network attempt, so a scan survives a
 * dropped connection or a closed tab. Cloud sync is best-effort; a failed
 * upload leaves `synced: false` and is retried by `syncPending`.
 *
 * The database node shape matches the Android client exactly — queryable
 * scalars at the top level plus the full record as a JSON blob — so scans made
 * on a phone appear here and vice versa.
 *
 * Layout:
 *   scans/{uid}/{scanId}       record metadata + `payload` JSON, no imagery
 *   scanImages/{uid}/{scanId}  the frame as a data URL, fetched on demand
 *
 * Imagery is kept in a sibling tree on purpose: the history list reads only
 * `scans/{uid}`, so opening it does not pull down every frame ever captured.
 */

const STORAGE_KEY = 'hyperdetect.scans.v1';
const SCANS = 'scans';
const IMAGES = 'scanImages';
const PAYLOAD = 'payload';

// ---------------------------------------------------------------------------
// Local
// ---------------------------------------------------------------------------

export function loadLocal(): ScanRecord[] {
  if (typeof window === 'undefined') return [];
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw) as ScanRecord[];
    return parsed.sort((a, b) => b.createdAt - a.createdAt);
  } catch {
    // A corrupt history must never brick the app; start clean.
    window.localStorage.removeItem(STORAGE_KEY);
    return [];
  }
}

function writeLocal(records: ScanRecord[]) {
  if (typeof window === 'undefined') return;
  try {
    window.localStorage.setItem(
      STORAGE_KEY,
      JSON.stringify(records.sort((a, b) => b.createdAt - a.createdAt)),
    );
  } catch {
    // Quota exceeded — data URLs are large. Drop the oldest images rather than
    // losing the records themselves.
    const trimmed = records.map((record, index) =>
      index > 8 ? { ...record, localImageUrl: '' } : record,
    );
    try {
      window.localStorage.setItem(STORAGE_KEY, JSON.stringify(trimmed));
    } catch {
      /* give up silently; the in-memory list is still correct for this session */
    }
  }
}

export function upsertLocal(record: ScanRecord): ScanRecord[] {
  const merged = [...loadLocal().filter((r) => r.id !== record.id), record];
  writeLocal(merged);
  return merged.sort((a, b) => b.createdAt - a.createdAt);
}

export function deleteLocal(id: string): ScanRecord[] {
  const remaining = loadLocal().filter((r) => r.id !== id);
  writeLocal(remaining);
  return remaining;
}

export function clearLocal(): void {
  if (typeof window === 'undefined') return;
  window.localStorage.removeItem(STORAGE_KEY);
}

/** Approximate on-disk footprint, for the "Clear cache" row in Settings. */
export function localSizeBytes(): number {
  if (typeof window === 'undefined') return 0;
  return (window.localStorage.getItem(STORAGE_KEY) ?? '').length;
}

// ---------------------------------------------------------------------------
// Cloud
// ---------------------------------------------------------------------------

export async function fetchRemote(uid: string): Promise<ScanRecord[]> {
  const db = firebaseRtdb();
  if (!db || !isFirebaseConfigured() || !uid) return [];

  try {
    // `orderByChild` needs the matching `.indexOn` in database.rules.json;
    // without it the SDK still works but sorts client-side over the whole node.
    const snapshot = await get(
      query(ref(db, `${SCANS}/${uid}`), orderByChild('createdAt'), limitToLast(200)),
    );
    if (!snapshot.exists()) return [];

    const records: ScanRecord[] = [];
    snapshot.forEach((child) => {
      const payload = child.child(PAYLOAD).val();
      if (typeof payload === 'string') {
        try {
          records.push({ ...(JSON.parse(payload) as ScanRecord), synced: true });
        } catch {
          /* one corrupt node must not lose the rest of the history */
        }
      }
      // Returning true would cancel the walk.
      return false;
    });

    return records.sort((a, b) => b.createdAt - a.createdAt);
  } catch {
    return [];
  }
}

/**
 * Reads a synced frame back out of `scanImages`. Returns '' when there is none,
 * which is the normal case for a scan whose image never left its origin browser.
 */
export async function fetchImage(uid: string | null, id: string): Promise<string> {
  const db = firebaseRtdb();
  if (!db || !isFirebaseConfigured() || !uid) return '';

  try {
    const value = (await get(ref(db, `${IMAGES}/${uid}/${id}`))).val();
    return typeof value === 'string' ? value : '';
  } catch {
    return '';
  }
}

/** Merges cloud records into local storage and returns the union. */
export async function refresh(uid: string | null): Promise<ScanRecord[]> {
  const local = loadLocal();
  if (!uid) return local;

  const remote = await fetchRemote(uid);
  if (remote.length === 0) return local;

  const byId = new Map(local.map((r) => [r.id, r]));
  remote.forEach((incoming) => {
    // The remote copy carries no imagery. Keep whatever this browser already
    // holds rather than blanking a thumbnail that is sitting right there.
    const existing = byId.get(incoming.id);
    byId.set(incoming.id, {
      ...incoming,
      localImageUrl: existing?.localImageUrl || incoming.localImageUrl,
    });
  });

  const merged = [...byId.values()];
  writeLocal(merged);
  return merged.sort((a, b) => b.createdAt - a.createdAt);
}

/**
 * Writes the record to `scans/{uid}/{id}` and, when the frame is still a data
 * URL held in this browser, mirrors it into `scanImages/{uid}/{id}`.
 */
export async function sync(
  record: ScanRecord,
  uid: string,
): Promise<{ ok: true; record: ScanRecord } | { ok: false; message: string }> {
  const db = firebaseRtdb();
  if (!db || !isFirebaseConfigured()) {
    return { ok: false, message: 'Firebase is not configured; the scan is stored in this browser.' };
  }

  try {
    const updated: ScanRecord = { ...record, ownerUid: uid, synced: true };
    const image = updated.localImageUrl.startsWith('data:') ? updated.localImageUrl : '';

    await set(ref(db, `${SCANS}/${uid}/${record.id}`), {
      id: updated.id,
      ownerUid: uid,
      title: updated.title,
      createdAt: updated.createdAt,
      verdict: updated.verdict,
      topConfidence: updated.topConfidence,
      modelId: updated.modelId,
      anomalyCount: updated.detections.length,
      hasImage: image !== '',
      latitude: updated.geoTag?.latitude ?? null,
      longitude: updated.geoTag?.longitude ?? null,
      // Imagery lives in the sibling tree so that listing history stays cheap.
      [PAYLOAD]: JSON.stringify({ ...updated, localImageUrl: '', remoteImageUrl: '' }),
    });

    if (image) {
      // Best-effort: a rejected image write must not undo a good record write.
      await set(ref(db, `${IMAGES}/${uid}/${record.id}`), image).catch(() => undefined);
    }

    upsertLocal(updated);
    return { ok: true, record: updated };
  } catch (error) {
    return {
      ok: false,
      message:
        error instanceof Error
          ? error.message
          : 'Cloud sync failed; the scan is safe in this browser.',
    };
  }
}

export async function remove(id: string, uid: string | null): Promise<ScanRecord[]> {
  const remaining = deleteLocal(id);
  const db = firebaseRtdb();
  if (db && uid && isFirebaseConfigured()) {
    try {
      await Promise.all([
        removeNode(ref(db, `${SCANS}/${uid}/${id}`)),
        removeNode(ref(db, `${IMAGES}/${uid}/${id}`)),
      ]);
    } catch {
      /* the local delete already succeeded */
    }
  }
  return remaining;
}

// ---------------------------------------------------------------------------
// Aggregates
// ---------------------------------------------------------------------------

export function computeStats(scans: ScanRecord[]): ScanStats {
  const anomalies = scans.filter((s) => s.verdict === 'ANOMALY');
  const confidences = scans.map((s) => s.topConfidence).filter((c) => c > 0);
  return {
    totalScans: scans.length,
    anomaliesDetected: anomalies.length,
    averageConfidence:
      confidences.length === 0
        ? 0
        : confidences.reduce((sum, c) => sum + c, 0) / confidences.length,
    criticalCount: anomalies.filter((s) => s.topConfidence >= 0.9).length,
  };
}
