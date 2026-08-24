'use client';

import { push, ref, set } from 'firebase/database';
import { firebaseRtdb } from './firebase';
import { APP_VERSION, isFirebaseConfigured } from './config';
import type { FeedbackEntry } from './types';

/**
 * Operator feedback, local-first like scan history.
 *
 * Every submission is written to this browser before any network attempt, so a
 * dropped connection never eats what somebody took the trouble to type. Cloud
 * writes land under `feedback/{uid}/{entryId}`, which is the only tree an
 * authenticated operator may append to without being able to read anyone
 * else's (see `database.rules.json`).
 *
 * With Firebase unconfigured the queue simply stays local and the UI says so —
 * that is honest, and better than a thank-you for a message nobody receives.
 */

const STORAGE_KEY = 'hyperdetect.feedback.v1';
const NODE = 'feedback';

export interface FeedbackDraft {
  category: FeedbackEntry['category'];
  rating: number;
  message: string;
  email: string;
  name: string;
  scanId?: string;
  route?: string;
}

// ---------------------------------------------------------------------------
// Local
// ---------------------------------------------------------------------------

export function loadLocal(): FeedbackEntry[] {
  if (typeof window === 'undefined') return [];
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY);
    if (!raw) return [];
    return (JSON.parse(raw) as FeedbackEntry[]).sort((a, b) => b.createdAt - a.createdAt);
  } catch {
    // Corrupt history must never block a new submission.
    window.localStorage.removeItem(STORAGE_KEY);
    return [];
  }
}

function writeLocal(entries: FeedbackEntry[]) {
  try {
    // Keep the tail bounded; this is a courtesy log, not an archive.
    const trimmed = entries.sort((a, b) => b.createdAt - a.createdAt).slice(0, 50);
    window.localStorage.setItem(STORAGE_KEY, JSON.stringify(trimmed));
  } catch {
    /* private browsing — the entry lives only for this session */
  }
}

function upsertLocal(entry: FeedbackEntry): FeedbackEntry[] {
  const merged = [...loadLocal().filter((e) => e.id !== entry.id), entry];
  writeLocal(merged);
  return merged;
}

export function clearLocal() {
  try {
    window.localStorage.removeItem(STORAGE_KEY);
  } catch {
    /* ignore */
  }
}

/** How many submissions are still waiting for a cloud write. */
export function pendingCount(): number {
  return loadLocal().filter((entry) => !entry.synced).length;
}

// ---------------------------------------------------------------------------
// Submit
// ---------------------------------------------------------------------------

export interface SubmitResult {
  entry: FeedbackEntry;
  /** True when it reached the database; false when it is queued locally. */
  delivered: boolean;
  /** Why delivery did not happen, for the UI to relay verbatim. */
  reason: string | null;
}

export async function submit(draft: FeedbackDraft, uid: string | null): Promise<SubmitResult> {
  const entry: FeedbackEntry = {
    id: `fb-${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 8)}`,
    ownerUid: uid ?? '',
    name: draft.name.trim(),
    email: draft.email.trim(),
    category: draft.category,
    rating: Math.max(0, Math.min(5, Math.round(draft.rating))),
    message: draft.message.trim(),
    scanId: draft.scanId ?? '',
    route: draft.route ?? '',
    appVersion: APP_VERSION,
    userAgent: typeof navigator === 'undefined' ? '' : navigator.userAgent.slice(0, 240),
    createdAt: Date.now(),
    synced: false,
  };

  upsertLocal(entry);

  if (!isFirebaseConfigured()) {
    return { entry, delivered: false, reason: 'Firebase is not configured on this build.' };
  }
  if (!uid) {
    return { entry, delivered: false, reason: 'This is a local session with no cloud account.' };
  }

  const db = firebaseRtdb();
  if (!db) {
    return { entry, delivered: false, reason: 'The database is unreachable from this browser.' };
  }

  try {
    // push() for the server-assigned, collision-free key; the local id travels
    // inside the record so the two views of the same entry stay matchable.
    const node = push(ref(db, `${NODE}/${uid}`));
    await set(node, entry);
    const delivered = { ...entry, synced: true };
    upsertLocal(delivered);
    return { entry: delivered, delivered: true, reason: null };
  } catch (error) {
    return {
      entry,
      delivered: false,
      reason: error instanceof Error ? error.message : 'The database rejected the write.',
    };
  }
}

/** Retries everything still queued. Returns how many made it through. */
export async function flushPending(uid: string | null): Promise<number> {
  const pending = loadLocal().filter((entry) => !entry.synced);
  if (pending.length === 0 || !uid || !isFirebaseConfigured()) return 0;

  const db = firebaseRtdb();
  if (!db) return 0;

  let sent = 0;
  for (const entry of pending) {
    try {
      const node = push(ref(db, `${NODE}/${uid}`));
      await set(node, { ...entry, ownerUid: uid, synced: true });
      upsertLocal({ ...entry, ownerUid: uid, synced: true });
      sent += 1;
    } catch {
      // Still offline or still rejected — leave it queued and stop trying, so a
      // rules failure does not turn into a loop of doomed writes.
      break;
    }
  }
  return sent;
}
