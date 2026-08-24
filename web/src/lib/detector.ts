import type { Detection } from './types';
import { iou } from './types';
import { publicConfig } from './config';

/**
 * In-browser YOLOv8 detector backed by ONNX Runtime Web.
 *
 * The Android client runs a `.tflite` export; TFLite has no browser runtime, so
 * the web console uses the ONNX export of the *same* weights:
 *
 *   yolo export model=best.pt format=onnx imgsz=640 opset=12
 *
 * The output tensor layout is identical either way — `[1, 4 + numClasses,
 * numAnchors]`, normalised `cx, cy, w, h` followed by per-class scores — so the
 * post-processing below mirrors `AnomalyDetector.parseOutput` exactly.
 *
 * If the model file is absent the detector reports `ready = false` rather than
 * throwing, and callers fall back to `demoDetect` so the app stays
 * demonstrable before a trained model is dropped in.
 */

/**
 * Which engine produced a set of boxes. Carried all the way to the UI so an
 * operator is never guessing how much to trust a result.
 */
export type DetectionBackend =
  /** Trained YOLOv8 weights running on-device. Calibrated confidence. */
  | 'onnx'
  /** Gemini Vision. Real perception, but self-reported confidence. */
  | 'gemini'
  /** Deterministic placeholders. No perception at all. */
  | 'demo';

export interface DetectionResult {
  detections: Detection[];
  inferenceMs: number;
  backend: DetectionBackend;
  /** Populated when a preferred backend failed and we fell back. */
  note?: string;
}

const MAX_DETECTIONS = 50;
/** YOLO's canonical letterbox fill. */
const PAD_FILL = 'rgb(114,114,114)';

/**
 * Minimal shape of the pieces of ONNX Runtime this module touches.
 *
 * Hand-written rather than `typeof import('onnxruntime-web')` because the
 * runtime is loaded via a script tag, never imported — see `loadOrt`.
 */
interface OrtRuntime {
  env: { wasm: { wasmPaths: string; numThreads: number; simd?: boolean } };
  Tensor: new (
    type: 'float32',
    data: Float32Array,
    dims: readonly number[],
  ) => unknown;
  InferenceSession: {
    create(
      path: string,
      options?: {
        executionProviders?: string[];
        graphOptimizationLevel?: string;
      },
    ): Promise<InferenceSessionLike>;
  };
}

interface InferenceSessionLike {
  inputNames: readonly string[];
  outputNames: readonly string[];
  run(
    feeds: Record<string, unknown>,
  ): Promise<Record<string, { data: Float32Array; dims: readonly number[] }>>;
}

declare global {
  interface Window {
    ort?: OrtRuntime;
  }
}

const ORT_SCRIPT_URL = '/ort/ort.wasm.min.js';

let ortPromise: Promise<OrtRuntime> | null = null;
let sessionPromise: Promise<InferenceSessionLike | null> | null = null;
let labels: string[] = [];
let initError: string | null = null;

/**
 * Loads the runtime from `/ort/` with a script tag, lazily.
 *
 * Not a webpack import: ONNX Runtime's export map resolves to either an ESM
 * file the minifier rejects, or a variant with 13MB of WASM inlined as base64.
 * Loading it as a plain script sidesteps both, and means the kernels are only
 * fetched by users who actually run a scan.
 */
function loadOrt(): Promise<OrtRuntime> {
  if (ortPromise) return ortPromise;

  ortPromise = new Promise<OrtRuntime>((resolve, reject) => {
    if (typeof window === 'undefined') {
      reject(new Error('ONNX Runtime is browser-only.'));
      return;
    }

    const configure = (ort: OrtRuntime) => {
      ort.env.wasm.wasmPaths = '/ort/';
      // One thread per core, capped — beyond four the gains flatten and each
      // worker costs another copy of the 13MB module.
      ort.env.wasm.numThreads = Math.min(4, navigator.hardwareConcurrency || 1);
      resolve(ort);
    };

    if (window.ort) {
      configure(window.ort);
      return;
    }

    const existing = document.querySelector<HTMLScriptElement>(
      `script[src="${ORT_SCRIPT_URL}"]`,
    );
    const script = existing ?? document.createElement('script');

    script.addEventListener('load', () => {
      if (window.ort) configure(window.ort);
      else reject(new Error('ONNX Runtime loaded but did not register itself.'));
    });
    script.addEventListener('error', () => {
      ortPromise = null; // allow a retry on the next scan
      reject(new Error(`Could not load ${ORT_SCRIPT_URL}. Run: npm run copy-ort`));
    });

    if (!existing) {
      script.src = ORT_SCRIPT_URL;
      script.async = true;
      document.head.appendChild(script);
    }
  });

  return ortPromise;
}

export function detectorError(): string | null {
  return initError;
}

export function classLabels(): string[] {
  return labels;
}

/**
 * Resolves to a session, or null when no model is available.
 * Safe to call repeatedly — the work happens once.
 */
export async function getSession(): Promise<InferenceSessionLike | null> {
  if (!sessionPromise) {
    sessionPromise = (async () => {
      try {
        labels = await loadLabels();

        const head = await fetch(publicConfig.model.url, { method: 'HEAD' });
        if (!head.ok) {
          initError = `No model at ${publicConfig.model.url} (HTTP ${head.status}).`;
          return null;
        }

        const ort = await loadOrt();
        const session = await ort.InferenceSession.create(publicConfig.model.url, {
          executionProviders: ['wasm'],
          graphOptimizationLevel: 'all',
        });
        initError = null;
        return session as unknown as InferenceSessionLike;
      } catch (error) {
        initError = error instanceof Error ? error.message : 'Could not load the ONNX model.';
        return null;
      }
    })();
  }
  return sessionPromise;
}

async function loadLabels(): Promise<string[]> {
  try {
    const response = await fetch('/models/labels.txt');
    if (!response.ok) return [];
    const text = await response.text();
    return text
      .split('\n')
      .map((line) => line.trim())
      .filter((line) => line.length > 0 && !line.startsWith('#'));
  } catch {
    return [];
  }
}

/**
 * Runs detection and returns results in original-image normalised coordinates.
 *
 * Backend precedence, best first:
 *   1. **ONNX** — trained weights, on-device, calibrated confidence, ~15ms.
 *   2. **Gemini Vision** — real perception with no trained model required, but
 *      self-reported confidence and a network round trip.
 *   3. **Demo** — deterministic placeholders so the flow stays demonstrable.
 *
 * Each step falls through to the next only when the one above is unavailable,
 * and the chosen backend is reported so the UI can label the result honestly.
 */
export async function detect(
  image: HTMLImageElement | HTMLCanvasElement,
  confidenceThreshold = publicConfig.model.confidenceThreshold,
  iouThreshold = publicConfig.model.iouThreshold,
  options: { allowGemini?: boolean; sourceDataUrl?: string; signal?: AbortSignal } = {},
): Promise<DetectionResult> {
  const session = await getSession();
  const width = image instanceof HTMLImageElement ? image.naturalWidth : image.width;
  const height = image instanceof HTMLImageElement ? image.naturalHeight : image.height;

  if (!session) {
    if (options.allowGemini !== false) {
      const viaGemini = await detectWithGemini(
        image,
        confidenceThreshold,
        options.sourceDataUrl,
        options.signal,
      );
      if (viaGemini) return viaGemini;
    }
    return { ...demoDetect(width, height, labels), note: initError ?? undefined };
  }

  const started = performance.now();
  const size = publicConfig.model.inputSize;
  const letterbox = computeLetterbox(width, height, size);
  const tensorData = preprocess(image, letterbox, size);

  const ort = await loadOrt();
  const input = new ort.Tensor('float32', tensorData, [1, 3, size, size]);
  const feeds: Record<string, unknown> = { [session.inputNames[0]]: input };

  const output = await session.run(feeds);
  const tensor = output[session.outputNames[0]];

  const raw = parseOutput(tensor.data, tensor.dims, confidenceThreshold);
  const kept = nonMaxSuppression(raw, iouThreshold);
  const mapped = kept.map((d) => ({ ...d, box: undoLetterbox(d.box, letterbox, size) }));

  return {
    detections: mapped,
    inferenceMs: Math.round(performance.now() - started),
    backend: 'onnx',
  };
}

// ---------------------------------------------------------------------------
// Gemini Vision backend
// ---------------------------------------------------------------------------

/** Longest edge sent to Gemini. Beyond this the upload dominates latency. */
const GEMINI_MAX_EDGE = 1024;

/**
 * Asks the server to run Gemini Vision over the frame.
 *
 * Returns null when Gemini is unavailable (no key, network failure, safety
 * block) so the caller can fall through to the demo generator. A null here is
 * an expected outcome, not an exception.
 */
async function detectWithGemini(
  image: HTMLImageElement | HTMLCanvasElement,
  minConfidence: number,
  sourceDataUrl?: string,
  signal?: AbortSignal,
): Promise<DetectionResult | null> {
  try {
    const dataUrl = sourceDataUrl ?? toDataUrl(image, GEMINI_MAX_EDGE);
    if (!dataUrl) return null;

    const started = performance.now();
    const response = await fetch('/api/detect', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        image: dataUrl,
        // Gemini self-reports confidence, so the app's threshold is applied
        // server-side against that estimate rather than a softmax score.
        minConfidence: Math.min(minConfidence, 0.5),
      }),
      signal,
    });

    if (!response.ok) return null;

    const payload = (await response.json()) as {
      detections?: Detection[];
      inferenceMs?: number;
      note?: string;
    };
    if (!Array.isArray(payload.detections)) return null;

    return {
      detections: payload.detections,
      inferenceMs: payload.inferenceMs ?? Math.round(performance.now() - started),
      backend: 'gemini',
      note: payload.note,
    };
  } catch (error) {
    // A user-triggered cancel must propagate and stop the pipeline, not be
    // swallowed as "Gemini unavailable" and silently fall through to demo.
    if (error instanceof DOMException && error.name === 'AbortError') throw error;
    return null;
  }
}

/** Re-encodes a frame as a bounded JPEG data URL for upload. */
function toDataUrl(
  image: HTMLImageElement | HTMLCanvasElement,
  maxEdge: number,
): string | null {
  if (typeof document === 'undefined') return null;

  const width = image instanceof HTMLImageElement ? image.naturalWidth : image.width;
  const height = image instanceof HTMLImageElement ? image.naturalHeight : image.height;
  const scale = Math.min(1, maxEdge / Math.max(width, height));

  const canvas = document.createElement('canvas');
  canvas.width = Math.max(1, Math.round(width * scale));
  canvas.height = Math.max(1, Math.round(height * scale));

  const ctx = canvas.getContext('2d');
  if (!ctx) return null;
  ctx.drawImage(image, 0, 0, canvas.width, canvas.height);
  return canvas.toDataURL('image/jpeg', 0.85);
}

// ---------------------------------------------------------------------------
// Pre / post processing
// ---------------------------------------------------------------------------

interface Letterbox {
  scaledWidth: number;
  scaledHeight: number;
  padX: number;
  padY: number;
}

function computeLetterbox(srcWidth: number, srcHeight: number, target: number): Letterbox {
  const ratio = Math.min(target / srcWidth, target / srcHeight);
  const scaledWidth = Math.max(1, Math.round(srcWidth * ratio));
  const scaledHeight = Math.max(1, Math.round(srcHeight * ratio));
  return {
    scaledWidth,
    scaledHeight,
    padX: Math.floor((target - scaledWidth) / 2),
    padY: Math.floor((target - scaledHeight) / 2),
  };
}

/** Aspect-preserving resize into a padded square, then NCHW float32 in 0..1. */
function preprocess(
  image: HTMLImageElement | HTMLCanvasElement,
  letterbox: Letterbox,
  size: number,
): Float32Array {
  const canvas = document.createElement('canvas');
  canvas.width = size;
  canvas.height = size;
  const ctx = canvas.getContext('2d', { willReadFrequently: true });
  if (!ctx) throw new Error('Canvas 2D context unavailable.');

  ctx.fillStyle = PAD_FILL;
  ctx.fillRect(0, 0, size, size);
  ctx.drawImage(image, letterbox.padX, letterbox.padY, letterbox.scaledWidth, letterbox.scaledHeight);

  const { data } = ctx.getImageData(0, 0, size, size);
  const pixels = size * size;
  const out = new Float32Array(pixels * 3);

  // NCHW: all reds, then all greens, then all blues.
  for (let i = 0; i < pixels; i++) {
    out[i] = data[i * 4] / 255;
    out[pixels + i] = data[i * 4 + 1] / 255;
    out[pixels * 2 + i] = data[i * 4 + 2] / 255;
  }
  return out;
}

/**
 * Walks the channel-major YOLOv8 output.
 *
 * `channel[0..3]` are cx/cy/w/h; `channel[4 + c]` is the score for class `c`.
 * For each anchor we keep only its best-scoring class.
 */
function parseOutput(
  data: Float32Array,
  dims: readonly number[],
  threshold: number,
): Detection[] {
  const channels = dims[1] ?? 84;
  const anchors = dims[2] ?? 8400;
  const numClasses = Math.max(1, channels - 4);
  const results: Detection[] = [];

  const at = (channel: number, anchor: number) => data[channel * anchors + anchor];

  for (let anchor = 0; anchor < anchors; anchor++) {
    let bestClass = -1;
    let bestScore = 0;
    for (let c = 0; c < numClasses; c++) {
      const score = at(4 + c, anchor);
      if (score > bestScore) {
        bestScore = score;
        bestClass = c;
      }
    }
    if (bestClass < 0 || bestScore < threshold) continue;

    const cx = at(0, anchor);
    const cy = at(1, anchor);
    const w = at(2, anchor);
    const h = at(3, anchor);

    results.push({
      label: labels[bestClass] ?? `class_${bestClass}`,
      classIndex: bestClass,
      confidence: bestScore,
      box: {
        left: clamp01(cx - w / 2),
        top: clamp01(cy - h / 2),
        right: clamp01(cx + w / 2),
        bottom: clamp01(cy + h / 2),
      },
    });
  }
  return results;
}

/** Greedy per-class non-max suppression. */
function nonMaxSuppression(detections: Detection[], iouThreshold: number): Detection[] {
  if (detections.length === 0) return [];

  const byClass = new Map<number, Detection[]>();
  for (const detection of detections) {
    const bucket = byClass.get(detection.classIndex);
    if (bucket) bucket.push(detection);
    else byClass.set(detection.classIndex, [detection]);
  }

  const kept: Detection[] = [];
  byClass.forEach((group) => {
    const candidates = [...group].sort((a, b) => b.confidence - a.confidence);
    while (candidates.length > 0) {
      const best = candidates.shift()!;
      kept.push(best);
      for (let i = candidates.length - 1; i >= 0; i--) {
        if (iou(candidates[i].box, best.box) > iouThreshold) candidates.splice(i, 1);
      }
    }
  });

  return kept.sort((a, b) => b.confidence - a.confidence).slice(0, MAX_DETECTIONS);
}

function undoLetterbox(
  box: Detection['box'],
  letterbox: Letterbox,
  target: number,
): Detection['box'] {
  const padXNorm = letterbox.padX / target;
  const padYNorm = letterbox.padY / target;
  const scaleX = letterbox.scaledWidth / target;
  const scaleY = letterbox.scaledHeight / target;

  const unpadX = (v: number) => clamp01((v - padXNorm) / scaleX);
  const unpadY = (v: number) => clamp01((v - padYNorm) / scaleY);

  return {
    left: unpadX(box.left),
    top: unpadY(box.top),
    right: unpadX(box.right),
    bottom: unpadY(box.bottom),
  };
}

const clamp01 = (v: number) => Math.min(1, Math.max(0, v));

// ---------------------------------------------------------------------------
// Demo fallback
// ---------------------------------------------------------------------------

const DEFAULT_LABELS = [
  'structural_crack',
  'corrosion_bloom',
  'thermal_hotspot',
  'spectral_shift',
];

/**
 * Deterministic pseudo-detections used when no model is available.
 *
 * Seeded from the image dimensions so the same picture always yields the same
 * result — a demo that reshuffles on every open reads as broken. These carry
 * `backend: 'demo'`, and the UI badges them SIMULATED so a demo run is never
 * mistaken for a real inference.
 */
export function demoDetect(
  width: number,
  height: number,
  availableLabels: string[] = [],
): DetectionResult {
  const pool = availableLabels.length > 0 ? availableLabels : DEFAULT_LABELS;
  const random = mulberry32(width * 31 + height * 17);
  const count = 1 + Math.floor(random() * 3);

  const detections: Detection[] = [];
  for (let i = 0; i < count; i++) {
    const w = 0.12 + random() * 0.22;
    const h = 0.12 + random() * 0.22;
    const left = random() * (1 - w);
    const top = random() * (1 - h);
    const classIndex = Math.floor(random() * pool.length);
    detections.push({
      label: pool[classIndex] ?? `anomaly_${i}`,
      classIndex,
      confidence: 0.72 + random() * 0.26,
      box: { left, top, right: left + w, bottom: top + h },
    });
  }

  return {
    detections: detections.sort((a, b) => b.confidence - a.confidence),
    inferenceMs: 12 + Math.floor(random() * 20),
    backend: 'demo',
  };
}

/** Small, fast, seedable PRNG — deterministic across browsers. */
function mulberry32(seed: number) {
  let a = seed >>> 0;
  return () => {
    a |= 0;
    a = (a + 0x6d2b79f5) | 0;
    let t = Math.imul(a ^ (a >>> 15), 1 | a);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}
