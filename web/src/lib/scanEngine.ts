import { detect } from './detector';
import { analyzeImageData } from './spectral';
import { compositeHeatmap, renderHeatmap } from './heatmap';
import type { AppSettings, BoundingBox, Detection, GeoTag, ScanRecord, ScanVerdict } from './types';

/**
 * The four-stage analysis pipeline, mirroring the Android `ScanEngine`.
 *
 * Stages are real work units, not a decorative progress bar: each `onProgress`
 * call fires when that step actually completes, so a stall in inference stalls
 * the UI rather than marching to 100% over a stuck job.
 */

export type PipelineStage =
  | 'INGESTION'
  | 'NOISE_REDUCTION'
  | 'INFERENCE'
  | 'HEATMAP';

export const PIPELINE_STAGES: { id: PipelineStage; label: string }[] = [
  { id: 'INGESTION', label: 'Data Ingestion' },
  { id: 'NOISE_REDUCTION', label: 'Noise Reduction' },
  { id: 'INFERENCE', label: 'CNN Analysis' },
  { id: 'HEATMAP', label: 'Heatmap Generation' },
];

export interface ScanProgress {
  stage: PipelineStage;
  /** 0..1 across the whole pipeline. */
  overall: number;
  detail: string;
}

export interface ScanOutput {
  record: ScanRecord;
  /** Data URL of the preprocessed source frame. */
  sourceUrl: string;
  /** Data URL of source + heatmap composited. */
  overlayUrl: string;
}

/** Longest edge we ever hold in memory for analysis. */
const MAX_ANALYSIS_EDGE = 1600;

export async function analyze(
  file: File,
  settings: AppSettings,
  onProgress: (progress: ScanProgress) => void,
  title?: string,
  signal?: AbortSignal,
): Promise<ScanOutput> {
  const scanId = crypto.randomUUID();

  // ---- Stage 1: ingestion -------------------------------------------------
  onProgress({ stage: 'INGESTION', overall: 0.05, detail: 'Decoding source frame' });

  const image = await loadImage(file);
  throwIfAborted(signal);
  const { canvas, ctx } = drawToCanvas(image, MAX_ANALYSIS_EDGE);
  onProgress({
    stage: 'INGESTION',
    overall: 0.2,
    detail: `${canvas.width}×${canvas.height} loaded`,
  });

  // ---- Stage 2: preprocessing ----------------------------------------------
  onProgress({ stage: 'NOISE_REDUCTION', overall: 0.3, detail: 'Normalising radiance' });

  if (settings.autoPreprocessing) {
    contrastStretch(ctx, canvas.width, canvas.height);
  }
  const imageData = ctx.getImageData(0, 0, canvas.width, canvas.height);
  throwIfAborted(signal);

  onProgress({
    stage: 'NOISE_REDUCTION',
    overall: 0.45,
    detail: 'Frame normalised',
  });

  // ---- Stage 3: inference -------------------------------------------------
  onProgress({ stage: 'INFERENCE', overall: 0.5, detail: 'Loading detector' });

  const detection = await detect(
    canvas,
    settings.confidenceThreshold,
    settings.iouThreshold,
    { allowGemini: settings.geminiDetection, signal },
  );
  throwIfAborted(signal);

  const engineName =
    detection.backend === 'onnx'
      ? 'trained model'
      : detection.backend === 'gemini'
        ? 'Gemini Vision'
        : 'simulation';

  onProgress({
    stage: 'INFERENCE',
    overall: 0.8,
    detail: `${detection.detections.length} region(s) flagged by ${engineName} in ${detection.inferenceMs}ms`,
  });

  // Spectral signature and material clusters are read from the flagged
  // region(s) rather than the whole frame when there are any — the whole-frame
  // average washes out toward the same mid-tone regardless of what's in the
  // photo, which made "Detected clusters" look identical scan to scan. Profiling
  // the union of the actual boxes ties the result to what was actually flagged.
  const region = detection.detections.length > 0
    ? unionBox(detection.detections.map((d) => d.box))
    : undefined;
  const profile = analyzeImageData(imageData, region);

  onProgress({
    stage: 'INFERENCE',
    overall: 0.85,
    detail: `${profile.bands.length} bands reconstructed from ${
      region ? 'the flagged region' : 'the full frame'
    }`,
  });

  // ---- Stage 4: heatmap ---------------------------------------------------
  onProgress({ stage: 'HEATMAP', overall: 0.88, detail: 'Rendering confidence field' });

  const heatmap = renderHeatmap(detection.detections, canvas.width, canvas.height);
  const sourceUrl = canvas.toDataURL('image/jpeg', 0.9);
  const overlayUrl = heatmap
    ? compositeHeatmap(canvas, heatmap, canvas.width, canvas.height) ?? sourceUrl
    : sourceUrl;

  throwIfAborted(signal);
  const geoTag = settings.geoTagging ? await currentGeoTag() : null;

  const topConfidence = detection.detections.reduce(
    (max, d) => Math.max(max, d.confidence),
    0,
  );

  const record: ScanRecord = {
    id: scanId,
    ownerUid: '',
    title: title ?? defaultTitle(file),
    localImageUrl: sourceUrl,
    remoteImageUrl: '',
    createdAt: Date.now(),
    verdict: classify(detection.detections, topConfidence, settings.confidenceThreshold),
    detections: detection.detections,
    topConfidence,
    modelId: settings.architecture,
    inferenceMs: detection.inferenceMs,
    bandsScanned: profile.bands.length,
    geoTag,
    spectralSignature: profile.bands,
    materialClusters: profile.clusters,
    absorptionPeakNm: profile.absorptionPeakNm,
    varianceScore: profile.varianceScore,
    aiSummary: '',
    synced: false,
    backend: detection.backend,
  };

  onProgress({ stage: 'HEATMAP', overall: 1, detail: 'Analysis complete' });

  return { record, sourceUrl, overlayUrl };
}

function throwIfAborted(signal?: AbortSignal): void {
  if (signal?.aborted) throw new DOMException('Analysis cancelled', 'AbortError');
}

/** Smallest box enclosing every detection — the "flagged region" to profile. */
function unionBox(boxes: BoundingBox[]): BoundingBox {
  return boxes.reduce<BoundingBox>(
    (acc, b) => ({
      left: Math.min(acc.left, b.left),
      top: Math.min(acc.top, b.top),
      right: Math.max(acc.right, b.right),
      bottom: Math.max(acc.bottom, b.bottom),
    }),
    { left: 1, top: 1, right: 0, bottom: 0 },
  );
}

function classify(
  detections: Detection[],
  topConfidence: number,
  threshold: number,
): ScanVerdict {
  if (detections.length === 0) return 'NORMAL';
  return topConfidence >= threshold + 0.15 ? 'ANOMALY' : 'INCONCLUSIVE';
}

// ---------------------------------------------------------------------------
// Image handling
// ---------------------------------------------------------------------------

function loadImage(file: File): Promise<HTMLImageElement> {
  return new Promise((resolve, reject) => {
    const url = URL.createObjectURL(file);
    const image = new Image();
    image.onload = () => {
      URL.revokeObjectURL(url);
      resolve(image);
    };
    image.onerror = () => {
      URL.revokeObjectURL(url);
      reject(new Error('Could not decode that file. Try a JPEG or PNG.'));
    };
    image.src = url;
  });
}

/** Draws into a canvas bounded by `maxEdge`, so a 108MP photo cannot OOM the tab. */
function drawToCanvas(image: HTMLImageElement, maxEdge: number) {
  const longest = Math.max(image.naturalWidth, image.naturalHeight);
  const scale = longest > maxEdge ? maxEdge / longest : 1;

  const canvas = document.createElement('canvas');
  canvas.width = Math.max(1, Math.round(image.naturalWidth * scale));
  canvas.height = Math.max(1, Math.round(image.naturalHeight * scale));

  const ctx = canvas.getContext('2d', { willReadFrequently: true });
  if (!ctx) throw new Error('Canvas 2D context unavailable.');
  ctx.drawImage(image, 0, 0, canvas.width, canvas.height);

  return { canvas, ctx };
}

/**
 * Per-channel contrast stretch.
 *
 * Hyperspectral captures are frequently low-contrast because the sensor is
 * tuned for dynamic range, not for looking good. Stretching each channel to its
 * full range before inference measurably improves recall on faint features —
 * this is what the "Auto-Preprocessing" toggle controls.
 */
function contrastStretch(ctx: CanvasRenderingContext2D, width: number, height: number) {
  const image = ctx.getImageData(0, 0, width, height);
  const data = image.data;

  let minR = 255;
  let maxR = 0;
  let minG = 255;
  let maxG = 0;
  let minB = 255;
  let maxB = 0;

  // Sample rather than scan every pixel; the histogram converges fast.
  const step = Math.max(1, Math.floor(data.length / 4 / 20000)) * 4;
  for (let i = 0; i < data.length; i += step) {
    if (data[i] < minR) minR = data[i];
    if (data[i] > maxR) maxR = data[i];
    if (data[i + 1] < minG) minG = data[i + 1];
    if (data[i + 1] > maxG) maxG = data[i + 1];
    if (data[i + 2] < minB) minB = data[i + 2];
    if (data[i + 2] > maxB) maxB = data[i + 2];
  }

  const rangeR = Math.max(1, maxR - minR);
  const rangeG = Math.max(1, maxG - minG);
  const rangeB = Math.max(1, maxB - minB);

  // Already full-range: stretching would only add quantisation noise.
  if (rangeR > 230 && rangeG > 230 && rangeB > 230) return;

  for (let i = 0; i < data.length; i += 4) {
    data[i] = clampByte(((data[i] - minR) * 255) / rangeR);
    data[i + 1] = clampByte(((data[i + 1] - minG) * 255) / rangeG);
    data[i + 2] = clampByte(((data[i + 2] - minB) * 255) / rangeB);
  }
  ctx.putImageData(image, 0, 0);
}

const clampByte = (v: number) => Math.min(255, Math.max(0, Math.round(v)));

/**
 * Optional GPS tag.
 *
 * Never a blocker: if permission is denied, the fix times out, or the browser
 * has no geolocation, this resolves null and the scan proceeds untagged.
 */
function currentGeoTag(timeoutMs = 6000): Promise<GeoTag | null> {
  if (typeof navigator === 'undefined' || !navigator.geolocation) {
    return Promise.resolve(null);
  }
  return new Promise((resolve) => {
    const timer = setTimeout(() => resolve(null), timeoutMs);
    navigator.geolocation.getCurrentPosition(
      (position) => {
        clearTimeout(timer);
        resolve({
          latitude: position.coords.latitude,
          longitude: position.coords.longitude,
          accuracyMeters: position.coords.accuracy,
        });
      },
      () => {
        clearTimeout(timer);
        resolve(null);
      },
      { enableHighAccuracy: false, timeout: timeoutMs, maximumAge: 60_000 },
    );
  });
}

function defaultTitle(file: File): string {
  const base = file.name.replace(/\.[^.]+$/, '').trim();
  if (base.length > 0) return base;
  return `Field Scan ${new Date().toLocaleString('en-US', {
    month: 'short',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  })}`;
}
