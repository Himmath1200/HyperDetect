'use client';

import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from 'react';
import {
  GoogleAuthProvider,
  createUserWithEmailAndPassword,
  getRedirectResult,
  onAuthStateChanged,
  sendPasswordResetEmail,
  signInWithEmailAndPassword,
  signInWithRedirect,
  signOut,
  updateProfile,
  type User,
} from 'firebase/auth';
import { get, ref, set } from 'firebase/database';
import { firebaseAuth, firebaseRtdb } from '@/lib/firebase';
import { configurationWarning, isFirebaseConfigured } from '@/lib/config';
import * as store from '@/lib/scanStore';
import {
  DEFAULT_SETTINGS,
  type AppSettings,
  type OperatorProfile,
  type ScanRecord,
  type ScanStats,
} from '@/lib/types';

/**
 * Single app-wide store: who is signed in, active settings, and scan history.
 *
 * When Firebase is not configured the provider runs in **local mode** — a
 * session is kept in this browser only. That keeps every route reachable for a
 * demo or an offline machine, and the local session is flagged so the UI can say
 * so rather than pretending an account exists in the cloud.
 */

const SETTINGS_KEY = 'hyperdetect.settings.v1';
const LOCAL_PROFILE_KEY = 'hyperdetect.profile.v1';
const LOCAL_KEYRING_KEY = 'hyperdetect.keyring.v1';

interface AppContextValue {
  ready: boolean;
  profile: OperatorProfile | null;
  signedIn: boolean;
  cloudEnabled: boolean;
  warning: string | null;
  /** Set when a Google redirect sign-in the browser just returned from failed. */
  redirectError: string | null;

  /** Edits the signed-in operator's own record. Returns an error, or null. */
  updateOperatorProfile: (patch: Partial<OperatorProfile>) => Promise<string | null>;

  settings: AppSettings;
  updateSettings: (patch: Partial<AppSettings>) => void;

  scans: ScanRecord[];
  stats: ScanStats;
  saveScan: (record: ScanRecord) => Promise<ScanRecord>;
  deleteScan: (id: string) => Promise<void>;
  clearScans: () => void;
  scanById: (id: string) => ScanRecord | undefined;
  refreshScans: () => Promise<void>;

  signIn: (email: string, password: string) => Promise<string | null>;
  signInWithGoogle: () => Promise<string | null>;
  register: (
    fullName: string,
    email: string,
    password: string,
    organization: string,
  ) => Promise<string | null>;
  resetPassword: (email: string) => Promise<string | null>;
  logOut: () => Promise<void>;
}

const AppContext = createContext<AppContextValue | null>(null);

export function AppProvider({ children }: { children: ReactNode }) {
  const [ready, setReady] = useState(false);
  const [profile, setProfile] = useState<OperatorProfile | null>(null);
  const [settings, setSettings] = useState<AppSettings>(DEFAULT_SETTINGS);
  const [scans, setScans] = useState<ScanRecord[]>([]);
  const [redirectError, setRedirectError] = useState<string | null>(null);

  const cloudEnabled = isFirebaseConfigured();

  // ---- Boot --------------------------------------------------------------
  useEffect(() => {
    setSettings(readSettings());
    setScans(store.loadLocal());

    const auth = firebaseAuth();
    if (!auth) {
      setProfile(readLocalProfile());
      setReady(true);
      return;
    }

    // Picks up the Google sign-in the browser is returning from, if any.
    // onAuthStateChanged below fires with the resulting user regardless; this
    // is only here to surface a failure (declined consent, an account already
    // registered a different way, …) that would otherwise pass silently.
    getRedirectResult(auth).catch((error) => setRedirectError(authMessage(error)));

    const unsubscribe = onAuthStateChanged(auth, async (user) => {
      if (!user) {
        setProfile(null);
        setReady(true);
        return;
      }
      const loaded = await loadProfile(user);
      setProfile(loaded);
      setScans(await store.refresh(user.uid));
      setReady(true);
    });

    return unsubscribe;
  }, []);

  // ---- Profile -----------------------------------------------------------
  /**
   * Applies the edit locally first, then persists. The operator sees the change
   * immediately; a failed database write is reported rather than rolled back,
   * because silently reverting a field somebody just typed reads as a bug.
   */
  const updateOperatorProfile = useCallback(
    async (patch: Partial<OperatorProfile>): Promise<string | null> => {
      if (!profile) return 'No operator is signed in.';

      // uid and email are identity, not profile copy — they come from the auth
      // provider and must not be editable from a settings form.
      const { uid: _uid, email: _email, ...safe } = patch;
      const next: OperatorProfile = { ...profile, ...safe };
      setProfile(next);

      const auth = firebaseAuth();
      if (!auth?.currentUser) {
        writeLocalProfile(next);
        return null;
      }

      try {
        if (safe.fullName && safe.fullName !== profile.fullName) {
          await updateProfile(auth.currentUser, { displayName: safe.fullName });
        }
        const db = firebaseRtdb();
        if (db) await set(ref(db, `users/${next.uid}`), next);
        return null;
      } catch (error) {
        return error instanceof Error ? error.message : 'Could not save your profile.';
      }
    },
    [profile],
  );

  // ---- Settings ----------------------------------------------------------
  const updateSettings = useCallback((patch: Partial<AppSettings>) => {
    setSettings((current) => {
      const next = { ...current, ...patch };
      try {
        window.localStorage.setItem(SETTINGS_KEY, JSON.stringify(next));
      } catch {
        /* private browsing — settings simply do not persist */
      }
      return next;
    });
  }, []);

  // ---- Scans -------------------------------------------------------------
  const refreshScans = useCallback(async () => {
    setScans(await store.refresh(profile?.uid ?? null));
  }, [profile?.uid]);

  const saveScan = useCallback(
    async (record: ScanRecord) => {
      const owned = { ...record, ownerUid: profile?.uid ?? '' };
      setScans(store.upsertLocal(owned));

      if (settings.cloudSync && cloudEnabled && profile?.uid) {
        const result = await store.sync(owned, profile.uid);
        if (result.ok) {
          setScans(store.loadLocal());
          return result.record;
        }
      }
      return owned;
    },
    [cloudEnabled, profile?.uid, settings.cloudSync],
  );

  const deleteScan = useCallback(
    async (id: string) => {
      setScans(await store.remove(id, profile?.uid ?? null));
    },
    [profile?.uid],
  );

  const clearScans = useCallback(() => {
    store.clearLocal();
    setScans([]);
  }, []);

  const scanById = useCallback((id: string) => scans.find((s) => s.id === id), [scans]);

  // ---- Auth --------------------------------------------------------------
  const signIn = useCallback(
    async (email: string, password: string): Promise<string | null> => {
      const invalid = validate(email, password);
      if (invalid) return invalid;

      const auth = firebaseAuth();
      if (!auth) {
        // Local mode still checks the access key against the one this browser
        // recorded for the address. Without this an operator could sign into the
        // same email with any key they typed, which reads as a broken login.
        const known = await verifyLocalKey(email, password);
        if (!known) return 'Incorrect email or access key.';
        const local = localProfileFor(email);
        writeLocalProfile(local);
        setProfile(local);
        return null;
      }

      try {
        const credential = await signInWithEmailAndPassword(auth, email.trim(), password);
        setProfile(await loadProfile(credential.user));
        setScans(await store.refresh(credential.user.uid));
        return null;
      } catch (error) {
        return authMessage(error);
      }
    },
    [],
  );

  const signInWithGoogle = useCallback(async (): Promise<string | null> => {
    const auth = firebaseAuth();
    if (!auth) return 'Google sign-in needs Firebase to be configured.';

    const provider = new GoogleAuthProvider();
    // Always show the chooser. Without this Google silently reuses whichever
    // account the browser is already signed into, which is wrong on a shared
    // machine and impossible to recover from without clearing cookies.
    provider.setCustomParameters({ prompt: 'select_account' });

    // A full-page redirect, not a popup: `signInWithPopup` depends on the
    // popup being able to signal its opener when it's done, which browser
    // popup blockers, third-party-cookie partitioning and this app's own
    // Cross-Origin-Opener-Policy header (needed for ONNX's threaded WASM) can
    // all quietly break — the popup completes the Google auth but the app
    // never finds out, so nothing navigates. A redirect has none of that
    // window-to-window signalling to fail: `getRedirectResult` below and
    // `onAuthStateChanged` pick the session up once Google sends the browser
    // back, the same way it already worked as this code's own fallback.
    try {
      await signInWithRedirect(auth, provider);
      return null; // the page navigates away before this resolves
    } catch (error) {
      return authMessage(error);
    }
  }, []);

  const register = useCallback(
    async (
      fullName: string,
      email: string,
      password: string,
      organization: string,
    ): Promise<string | null> => {
      if (!fullName.trim()) return 'Identity designation is required.';
      const invalid = validate(email, password);
      if (invalid) return invalid;

      const auth = firebaseAuth();
      if (!auth) {
        if (await localKeyExists(email)) {
          return 'An operator is already registered with that email.';
        }
        await rememberLocalKey(email, password);
        const local = { ...localProfileFor(email), fullName, organization };
        writeLocalProfile(local);
        setProfile(local);
        return null;
      }

      try {
        const credential = await createUserWithEmailAndPassword(auth, email.trim(), password);
        await updateProfile(credential.user, { displayName: fullName });

        const created: OperatorProfile = {
          uid: credential.user.uid,
          fullName,
          email: email.trim(),
          organization,
          role: 'Senior ML Architect',
          credential: 'Spectral Analysis Authorization',
          authLevel: 7,
          avatarUrl: '',
          interests: [],
          createdAt: Date.now(),
        };

        const db = firebaseRtdb();
        if (db) await set(ref(db, `users/${credential.user.uid}`), created);

        setProfile(created);
        return null;
      } catch (error) {
        return authMessage(error);
      }
    },
    [],
  );

  const resetPassword = useCallback(async (email: string): Promise<string | null> => {
    if (!email.trim()) return 'Enter your email first.';
    const auth = firebaseAuth();
    if (!auth) return 'Password reset needs Firebase to be configured.';
    try {
      await sendPasswordResetEmail(auth, email.trim());
      return null;
    } catch (error) {
      return authMessage(error);
    }
  }, []);

  const logOut = useCallback(async () => {
    const auth = firebaseAuth();
    if (auth) await signOut(auth).catch(() => undefined);
    clearLocalProfile();
    setProfile(null);
  }, []);

  const stats = useMemo(() => store.computeStats(scans), [scans]);

  const value = useMemo<AppContextValue>(
    () => ({
      ready,
      profile,
      signedIn: profile !== null,
      cloudEnabled,
      warning: configurationWarning(),
      redirectError,
      updateOperatorProfile,
      settings,
      updateSettings,
      scans,
      stats,
      saveScan,
      deleteScan,
      clearScans,
      scanById,
      refreshScans,
      signIn,
      signInWithGoogle,
      register,
      resetPassword,
      logOut,
    }),
    [
      ready,
      profile,
      cloudEnabled,
      redirectError,
      updateOperatorProfile,
      settings,
      updateSettings,
      scans,
      stats,
      saveScan,
      deleteScan,
      clearScans,
      scanById,
      refreshScans,
      signIn,
      signInWithGoogle,
      register,
      resetPassword,
      logOut,
    ],
  );

  return <AppContext.Provider value={value}>{children}</AppContext.Provider>;
}

export function useApp(): AppContextValue {
  const context = useContext(AppContext);
  if (!context) throw new Error('useApp must be used inside <AppProvider>.');
  return context;
}

// ---------------------------------------------------------------------------
// Helpers
// ---------------------------------------------------------------------------

function readSettings(): AppSettings {
  if (typeof window === 'undefined') return DEFAULT_SETTINGS;
  try {
    const raw = window.localStorage.getItem(SETTINGS_KEY);
    if (!raw) return { ...DEFAULT_SETTINGS, cloudSync: isFirebaseConfigured() };
    return { ...DEFAULT_SETTINGS, ...(JSON.parse(raw) as Partial<AppSettings>) };
  } catch {
    return DEFAULT_SETTINGS;
  }
}

async function loadProfile(user: User): Promise<OperatorProfile> {
  const fallback: OperatorProfile = {
    uid: user.uid,
    fullName: user.displayName ?? user.email?.split('@')[0] ?? 'Operator',
    email: user.email ?? '',
    organization: '',
    role: 'Senior ML Architect',
    credential: 'Spectral Analysis Authorization',
    authLevel: 7,
    avatarUrl: user.photoURL ?? '',
    interests: [],
    createdAt: Date.now(),
  };

  const db = firebaseRtdb();
  if (!db) return fallback;

  try {
    const node = ref(db, `users/${user.uid}`);
    const snapshot = await get(node);
    if (snapshot.exists()) {
      const stored = snapshot.val() as Partial<OperatorProfile>;
      // RTDB stores an empty array as no key at all, and records written before
      // `interests` existed never had one — so normalise rather than trusting it.
      return { ...fallback, ...stored, interests: stored.interests ?? [] };
    }

    // No node yet. This is the normal path for a Google sign-in, which never
    // goes through /register — seed it so Profile and Settings have something to
    // read instead of falling back on every load.
    await set(node, fallback).catch(() => undefined);
    return fallback;
  } catch {
    return fallback;
  }
}

function localProfileFor(email: string): OperatorProfile {
  return {
    uid: `local-${email.trim().toLowerCase()}`,
    fullName: email.split('@')[0] || 'Operator',
    email: email.trim(),
    organization: '',
    role: 'Local Session',
    credential: 'Local Authorization',
    authLevel: 1,
    avatarUrl: '',
    interests: [],
    createdAt: Date.now(),
  };
}

function readLocalProfile(): OperatorProfile | null {
  if (typeof window === 'undefined') return null;
  try {
    const raw = window.localStorage.getItem(LOCAL_PROFILE_KEY);
    if (!raw) return null;
    const stored = JSON.parse(raw) as Partial<OperatorProfile>;
    return { ...stored, interests: stored.interests ?? [] } as OperatorProfile;
  } catch {
    return null;
  }
}

function writeLocalProfile(profile: OperatorProfile) {
  try {
    window.localStorage.setItem(LOCAL_PROFILE_KEY, JSON.stringify(profile));
  } catch {
    /* ignore */
  }
}

function clearLocalProfile() {
  try {
    window.localStorage.removeItem(LOCAL_PROFILE_KEY);
  } catch {
    /* ignore */
  }
}

// ---------------------------------------------------------------------------
// Local-mode keyring
//
// Only used when Firebase is unconfigured. It exists so one email keeps one
// access key in offline mode rather than accepting whatever was typed. It is
// NOT a security boundary — there is no server to enforce anything here, and a
// digest in localStorage protects nothing from someone at this keyboard. Real
// credentials live in Firebase Auth.
// ---------------------------------------------------------------------------

function readKeyring(): Record<string, string> {
  try {
    const raw = window.localStorage.getItem(LOCAL_KEYRING_KEY);
    return raw ? (JSON.parse(raw) as Record<string, string>) : {};
  } catch {
    return {};
  }
}

function emailKey(email: string): string {
  return email.trim().toLowerCase();
}

/** SHA-256 where available; a weak mix on plain-HTTP origins where it is not. */
async function digest(email: string, password: string): Promise<string> {
  const seed = `${emailKey(email)}::${password}`;
  const subtle = globalThis.crypto?.subtle;
  if (subtle) {
    const bytes = await subtle.digest('SHA-256', new TextEncoder().encode(seed));
    return Array.from(new Uint8Array(bytes))
      .map((b) => b.toString(16).padStart(2, '0'))
      .join('');
  }
  let hash = 0x811c9dc5;
  for (let i = 0; i < seed.length; i += 1) {
    hash = Math.imul(hash ^ seed.charCodeAt(i), 0x01000193) >>> 0;
  }
  return `fnv-${hash.toString(16)}`;
}

async function localKeyExists(email: string): Promise<boolean> {
  return emailKey(email) in readKeyring();
}

async function rememberLocalKey(email: string, password: string): Promise<void> {
  try {
    const keyring = readKeyring();
    keyring[emailKey(email)] = await digest(email, password);
    window.localStorage.setItem(LOCAL_KEYRING_KEY, JSON.stringify(keyring));
  } catch {
    /* private browsing — the key simply is not remembered */
  }
}

/**
 * True when the key matches the one recorded for this address. An address this
 * browser has never seen is claimed on first use, so a fresh local demo does not
 * dead-end at a login it can never pass.
 */
async function verifyLocalKey(email: string, password: string): Promise<boolean> {
  const keyring = readKeyring();
  const known = keyring[emailKey(email)];
  if (!known) {
    await rememberLocalKey(email, password);
    return true;
  }
  return known === (await digest(email, password));
}

/** Returns an error message, or null when the input is acceptable. */
function validate(email: string, password: string): string | null {
  if (!email.trim()) return 'Email terminal is required.';
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) return 'That email address is not valid.';
  if (password.length < 8) return 'Access key must be at least 8 characters.';
  return null;
}

/** Turns a Firebase auth error into something a human can act on. */
function authMessage(error: unknown): string {
  const code = (error as { code?: string })?.code ?? '';
  switch (code) {
    case 'auth/email-already-in-use':
      return 'An operator is already registered with that email.';
    case 'auth/invalid-email':
      return 'That email address is not valid.';
    case 'auth/weak-password':
      return 'Access key is too weak. Use at least 8 characters.';
    case 'auth/user-not-found':
      return 'No operator registered with that email.';
    case 'auth/wrong-password':
    case 'auth/invalid-credential':
      return 'Incorrect email or access key.';
    case 'auth/too-many-requests':
      return 'Too many attempts. Wait a moment and try again.';
    case 'auth/network-request-failed':
      return 'Network unreachable. Check your connection.';
    case 'auth/operation-not-allowed':
      return 'That sign-in method is not enabled in the Firebase console.';
    case 'auth/unauthorized-domain':
      return `Google sign-in is blocked on ${
        typeof window === 'undefined' ? 'this domain' : window.location.hostname
      }. Add it under Firebase console > Authentication > Settings > Authorized domains.`;
    case 'auth/account-exists-with-different-credential':
      return 'That email is already registered with an access key. Sign in with the key, then link Google from Settings.';
    case 'auth/popup-blocked':
      return 'Your browser blocked the Google sign-in window. Allow popups for this site and try again.';
    default:
      return error instanceof Error ? error.message : 'Authentication failed.';
  }
}
