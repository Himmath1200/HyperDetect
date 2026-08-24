'use client';

import { initializeApp, getApps, type FirebaseApp } from 'firebase/app';
import {
  getAuth,
  type Auth,
} from 'firebase/auth';
import { getDatabase, type Database } from 'firebase/database';
import { isFirebaseConfigured, publicConfig } from './config';

/**
 * Lazy Firebase singletons.
 *
 * Everything returns null when the project is not configured, so callers can
 * branch on that rather than the SDK throwing on first use. This is what keeps
 * the app fully navigable with an unfilled `.env.local`.
 *
 * Persistence is Realtime Database only — there is no Firestore and no Cloud
 * Storage in this project, so scan imagery lives in the database alongside the
 * records (see `scanStore`).
 */

let app: FirebaseApp | null = null;

function getFirebaseApp(): FirebaseApp | null {
  if (!isFirebaseConfigured()) return null;
  if (app) return app;

  const existing = getApps();
  app =
    existing.length > 0
      ? existing[0]
      : initializeApp({
          apiKey: publicConfig.firebase.apiKey,
          authDomain: publicConfig.firebase.authDomain,
          projectId: publicConfig.firebase.projectId,
          databaseURL: publicConfig.firebase.databaseURL,
          messagingSenderId: publicConfig.firebase.messagingSenderId,
          appId: publicConfig.firebase.appId,
        });
  return app;
}

export function firebaseAuth(): Auth | null {
  const instance = getFirebaseApp();
  return instance ? getAuth(instance) : null;
}

/** Realtime Database handle, or null when the project is not configured. */
export function firebaseRtdb(): Database | null {
  const instance = getFirebaseApp();
  return instance ? getDatabase(instance) : null;
}
