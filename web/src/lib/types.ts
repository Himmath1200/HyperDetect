/**
 * Domain types, kept structurally identical to the Android app's
 * `data/model/Models.kt` so a ScanRecord written by either client is readable
 * by the other through the same Firestore document.
 */

export interface BoundingBox {
  /** All four values are normalised 0..1 against the original image. */
  left: number;
  top: number;
  right: number;
  bottom: number;
}

export interface Detection {
  label: string;
  classIndex: number;
  confidence: number;
  box: BoundingBox;
}

export interface GeoTag {
  latitude: number;
  longitude: number;
  accuracyMeters: number;
}

export interface SpectralBand {
  wavelengthNm: number;
  reflectance: number;
}

export interface MaterialCluster {
  name: string;
  abundance: number;
}

export type ScanVerdict = 'NORMAL' | 'ANOMALY' | 'INCONCLUSIVE';

export type ModelArchitectureId = 'cnn' | 'autoencoder' | 'hybrid';

export interface ModelArchitecture {
  id: ModelArchitectureId;
  displayName: string;
  blurb: string;
  headlineMetricLabel: string;
  headlineMetric: string;
  latencyMs: number;
}

export const ARCHITECTURES: ModelArchitecture[] = [
  {
    id: 'cnn',
    displayName: 'CNN Model',
    blurb:
      'Optimized for spatial hierarchy and image pattern recognition. High-throughput visual processing.',
    headlineMetricLabel: 'ACCURACY',
    headlineMetric: '98.4%',
    latencyMs: 14,
  },
  {
    id: 'autoencoder',
    displayName: 'Autoencoder',
    blurb:
      'Unsupervised feature learning and dimensionality reduction. Ideal for anomaly detection.',
    headlineMetricLabel: 'EFFICIENCY',
    headlineMetric: '96.1%',
    latencyMs: 8,
  },
  {
    id: 'hybrid',
    displayName: 'Hybrid (CNN+AE)',
    blurb:
      'Fused architecture combining visual extraction with latent space optimization. Versatile performance.',
    headlineMetricLabel: 'PRECISION',
    headlineMetric: '99.2%',
    latencyMs: 22,
  },
];

export function architectureById(id: string | undefined): ModelArchitecture {
  return ARCHITECTURES.find((a) => a.id === id) ?? ARCHITECTURES[2];
}

export interface ScanRecord {
  id: string;
  ownerUid: string;
  title: string;
  /** Object URL or data URL in-browser; Storage URL once synced. */
  localImageUrl: string;
  remoteImageUrl: string;
  createdAt: number;
  verdict: ScanVerdict;
  detections: Detection[];
  topConfidence: number;
  modelId: ModelArchitectureId;
  inferenceMs: number;
  bandsScanned: number;
  geoTag: GeoTag | null;
  spectralSignature: SpectralBand[];
  materialClusters: MaterialCluster[];
  absorptionPeakNm: number;
  varianceScore: number;
  aiSummary: string;
  synced: boolean;
  /**
   * Which engine produced the detections:
   *   'onnx'   trained weights on-device, calibrated confidence
   *   'gemini' Gemini Vision, real perception but self-reported confidence
   *   'demo'   deterministic placeholders, no perception at all
   */
  backend: 'onnx' | 'gemini' | 'demo';
}

/** True when a record's boxes came from something that actually looked at pixels. */
export function isRealDetection(scan: Pick<ScanRecord, 'backend'>): boolean {
  return scan.backend !== 'demo';
}

/** Short, honest label for the engine behind a result. */
export function backendLabel(backend: ScanRecord['backend']): string {
  if (backend === 'onnx') return 'Trained model';
  if (backend === 'gemini') return 'Gemini Vision';
  return 'Simulated';
}

export interface OperatorProfile {
  uid: string;
  fullName: string;
  email: string;
  organization: string;
  role: string;
  credential: string;
  authLevel: number;
  /**
   * The operator's photo. Either a provider-hosted URL (Google sign-in) or a
   * `data:` URL for one uploaded here — the project has no Cloud Storage, so an
   * uploaded photo is downscaled and stored inline, the same way scan imagery is.
   */
  avatarUrl: string;
  /**
   * Survey domains the operator works in. Free-form, but seeded from
   * `INTEREST_OPTIONS` so the common ones stay spelled consistently.
   */
  interests: string[];
  createdAt: number;
}

/** Suggested interests. Not a closed set — the dialog accepts anything typed. */
export const INTEREST_OPTIONS: string[] = [
  'Mineral exploration',
  'Vegetation & crop health',
  'Water quality',
  'Environmental compliance',
  'Infrastructure inspection',
  'Food & agriculture',
  'Defence & security',
  'Medical imaging',
  'Research & teaching',
  'Model training',
];

/** Upper bound on stored interests, so one profile cannot grow without limit. */
export const MAX_INTERESTS = 8;

export interface ScanStats {
  totalScans: number;
  anomaliesDetected: number;
  averageConfidence: number;
  criticalCount: number;
}

export interface AppSettings {
  architecture: ModelArchitectureId;
  confidenceThreshold: number;
  iouThreshold: number;
  autoPreprocessing: boolean;
  cloudSync: boolean;
  aiReports: boolean;
  geoTagging: boolean;
  highPrecision: boolean;
  /**
   * Use Gemini Vision for detection when no trained model is present.
   *
   * This uploads the frame to Google, so it is a visible, revocable choice
   * rather than a silent default. Off means unmodelled scans stay simulated.
   */
  geminiDetection: boolean;
}

export const DEFAULT_SETTINGS: AppSettings = {
  architecture: 'hybrid',
  confidenceThreshold: 0.4,
  iouThreshold: 0.45,
  autoPreprocessing: true,
  cloudSync: false,
  aiReports: true,
  geoTagging: true,
  highPrecision: true,
  geminiDetection: true,
};

// ---------------------------------------------------------------------------
// Feedback
// ---------------------------------------------------------------------------

export type FeedbackCategory = 'bug' | 'accuracy' | 'feature' | 'praise' | 'other';

export const FEEDBACK_CATEGORIES: { id: FeedbackCategory; label: string; hint: string }[] = [
  { id: 'bug', label: 'Something broke', hint: 'A crash, a blank screen, a control that does nothing' },
  { id: 'accuracy', label: 'Detection quality', hint: 'Missed anomalies, false positives, wrong classes' },
  { id: 'feature', label: 'Feature request', hint: 'Something the console should be able to do' },
  { id: 'praise', label: 'What works well', hint: 'Worth knowing what not to change' },
  { id: 'other', label: 'Anything else', hint: 'General notes for the team' },
];

export interface FeedbackEntry {
  id: string;
  ownerUid: string;
  name: string;
  email: string;
  category: FeedbackCategory;
  /** 1–5 stars, or 0 when the operator did not rate. */
  rating: number;
  message: string;
  /** Scan the operator was looking at, when the dialog was opened from one. */
  scanId: string;
  /** Route the dialog was opened from — cheap triage context. */
  route: string;
  appVersion: string;
  userAgent: string;
  createdAt: number;
  /** False when it is still queued in this browser only. */
  synced: boolean;
}

// ---------------------------------------------------------------------------
// Geometry helpers
// ---------------------------------------------------------------------------

export const boxWidth = (b: BoundingBox) => Math.max(0, b.right - b.left);
export const boxHeight = (b: BoundingBox) => Math.max(0, b.bottom - b.top);
export const boxArea = (b: BoundingBox) => boxWidth(b) * boxHeight(b);
export const boxCenterX = (b: BoundingBox) => (b.left + b.right) / 2;
export const boxCenterY = (b: BoundingBox) => (b.top + b.bottom) / 2;

/** Intersection-over-union, used by non-max suppression. */
export function iou(a: BoundingBox, b: BoundingBox): number {
  const left = Math.max(a.left, b.left);
  const top = Math.max(a.top, b.top);
  const right = Math.min(a.right, b.right);
  const bottom = Math.min(a.bottom, b.bottom);
  const intersection = Math.max(0, right - left) * Math.max(0, bottom - top);
  const union = boxArea(a) + boxArea(b) - intersection;
  return union <= 0 ? 0 : intersection / union;
}

export function formatGeoTag(tag: GeoTag): string {
  const ns = tag.latitude >= 0 ? 'N' : 'S';
  const ew = tag.longitude >= 0 ? 'E' : 'W';
  return `${Math.abs(tag.latitude).toFixed(4)}° ${ns}, ${Math.abs(tag.longitude).toFixed(4)}° ${ew}`;
}
