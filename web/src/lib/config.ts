/**
 * Single read point for environment configuration.
 *
 * Split deliberately in two:
 *  - `publicConfig` is safe in the browser (NEXT_PUBLIC_*, inlined at build time).
 *  - `serverConfig` must only ever be imported from route handlers / server
 *    components. Importing it into a client component is a build error waiting
 *    to happen, which is the point — the Gemini key must not reach a browser.
 */

/**
 * Product version, shown in the header chip and stamped onto every feedback
 * report. Kept in step with `package.json` by hand — one string, one place.
 */
export const APP_VERSION = '4.0.2';

/**
 * Where operators reach a human. Shown on About and offered in the feedback
 * dialog as the route that does not depend on the database being reachable.
 */
export const CONTACT_EMAIL = 'regondamaruthi@gmail.com';

/**
 * WhatsApp contact.
 *
 * Two forms because they are used differently: `display` is what a human reads,
 * `e164` is digits only with the country code and no punctuation, which is the
 * only format wa.me accepts.
 */
export const CONTACT_WHATSAPP = {
  display: '+91 78938 90241',
  e164: '917893890241',
} as const;

/** Deep link that opens a WhatsApp chat with us, prefilled with a greeting. */
export function whatsappLink(message = `Hello, I'm using HyperDetect AI v${APP_VERSION}.`): string {
  return `https://wa.me/${CONTACT_WHATSAPP.e164}?text=${encodeURIComponent(message)}`;
}

const PLACEHOLDER = /^PASTE_|PLACEHOLDER/i;

function isReal(value: string | undefined): value is string {
  return !!value && value.trim().length > 0 && !PLACEHOLDER.test(value);
}

function num(value: string | undefined, fallback: number): number {
  const parsed = Number(value);
  return Number.isFinite(parsed) ? parsed : fallback;
}

// ---------------------------------------------------------------------------
// Browser-safe
// ---------------------------------------------------------------------------

export const publicConfig = {
  firebase: {
    projectId: process.env.NEXT_PUBLIC_FIREBASE_PROJECT_ID ?? '',
    apiKey: process.env.NEXT_PUBLIC_FIREBASE_API_KEY ?? '',
    appId: process.env.NEXT_PUBLIC_FIREBASE_APP_ID ?? '',
    messagingSenderId: process.env.NEXT_PUBLIC_FIREBASE_MESSAGING_SENDER_ID ?? '',
    authDomain: process.env.NEXT_PUBLIC_FIREBASE_AUTH_DOMAIN ?? '',
    // Required: the Realtime Database is the only persistence layer, so without
    // this url there is no cloud sync at all.
    databaseURL: process.env.NEXT_PUBLIC_FIREBASE_DATABASE_URL ?? '',
  },
  model: {
    url: process.env.NEXT_PUBLIC_MODEL_URL ?? '/models/hyperdetect_yolov8.onnx',
    inputSize: num(process.env.NEXT_PUBLIC_MODEL_INPUT_SIZE, 640),
    confidenceThreshold: num(process.env.NEXT_PUBLIC_CONFIDENCE_THRESHOLD, 0.4),
    iouThreshold: num(process.env.NEXT_PUBLIC_IOU_THRESHOLD, 0.45),
  },
} as const;

/**
 * True only when every field Firebase actually needs is real. A half-filled
 * config is treated as absent so the app degrades cleanly rather than throwing
 * on the first call.
 */
export function isFirebaseConfigured(): boolean {
  const f = publicConfig.firebase;
  return (
    isReal(f.projectId) &&
    isReal(f.apiKey) &&
    isReal(f.appId) &&
    isReal(f.authDomain) &&
    isReal(f.databaseURL) &&
    !f.projectId.includes('placeholder')
  );
}

/** Human-readable reason the app is degraded, or null when fully wired. */
export function configurationWarning(): string | null {
  if (!isFirebaseConfigured()) {
    return (
      'Firebase is not configured — sign-in and cloud sync are disabled, and ' +
      'scans stay in this browser only. Fill in NEXT_PUBLIC_FIREBASE_* in web/.env.local.'
    );
  }
  return null;
}

// ---------------------------------------------------------------------------
// Server-only
// ---------------------------------------------------------------------------

export const serverConfig = {
  geminiApiKey: process.env.GEMINI_API_KEY ?? '',
  geminiModel: process.env.GEMINI_MODEL ?? 'gemini-2.0-flash',
  get isGeminiConfigured() {
    return isReal(process.env.GEMINI_API_KEY);
  },
};

export { isReal };
