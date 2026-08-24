import type { Detection } from './types';
import { boxCenterX, boxCenterY, boxHeight, boxWidth } from './types';

/**
 * Renders the anomaly heatmap overlay shown beside the raw scan.
 *
 * The field is computed at a low resolution — a detection is a blob, not a
 * pixel-accurate mask — then scaled up with the canvas's own smoothing. Far
 * cheaper than evaluating a Gaussian per output pixel, and visually identical
 * once blurred.
 */

const FIELD = 96;

/** Colour ramp: transparent -> blue -> cyan -> magenta -> hot pink. */
const RAMP: Array<[number, number, number, number]> = [
  [20, 10, 60, 0],
  [30, 60, 200, 90],
  [0, 200, 255, 150],
  [160, 60, 240, 195],
  [255, 60, 180, 235],
];

/**
 * @param intensity global multiplier, wired to the "confidence map" toggle.
 * @returns a canvas the caller can draw, or null when there is nothing to show.
 */
export function renderHeatmap(
  detections: Detection[],
  width: number,
  height: number,
  intensity = 1,
): HTMLCanvasElement | null {
  if (typeof document === 'undefined') return null;

  const field = new Float32Array(FIELD * FIELD);

  for (const detection of detections) {
    const cx = boxCenterX(detection.box) * FIELD;
    const cy = boxCenterY(detection.box) * FIELD;
    // Sigma follows the box, so a wide detection produces a wide bloom.
    const sigmaX = Math.max(2, (boxWidth(detection.box) * FIELD) / 2);
    const sigmaY = Math.max(2, (boxHeight(detection.box) * FIELD) / 2);
    const peak = detection.confidence * intensity;

    for (let y = 0; y < FIELD; y++) {
      const dy = Math.pow((y - cy) / sigmaY, 2);
      if (dy > 18) continue; // beyond ~3 sigma the contribution is invisible
      for (let x = 0; x < FIELD; x++) {
        const dx = Math.pow((x - cx) / sigmaX, 2);
        if (dx + dy > 18) continue;
        const value = peak * Math.exp(-0.5 * (dx + dy));
        const i = y * FIELD + x;
        // Screen-blend overlapping blobs so two adjacent anomalies brighten
        // rather than clip at 1.0.
        field[i] = field[i] + value - field[i] * value;
      }
    }
  }

  const small = document.createElement('canvas');
  small.width = FIELD;
  small.height = FIELD;
  const smallCtx = small.getContext('2d');
  if (!smallCtx) return null;

  const image = smallCtx.createImageData(FIELD, FIELD);
  for (let i = 0; i < field.length; i++) {
    const [r, g, b, a] = sampleRamp(Math.min(1, Math.max(0, field[i])));
    image.data[i * 4] = r;
    image.data[i * 4 + 1] = g;
    image.data[i * 4 + 2] = b;
    image.data[i * 4 + 3] = a;
  }
  smallCtx.putImageData(image, 0, 0);

  const out = document.createElement('canvas');
  out.width = width;
  out.height = height;
  const ctx = out.getContext('2d');
  if (!ctx) return null;
  ctx.imageSmoothingEnabled = true;
  ctx.imageSmoothingQuality = 'high';
  ctx.drawImage(small, 0, 0, width, height);
  return out;
}

/** Composites the heatmap over the source frame and returns a data URL. */
export function compositeHeatmap(
  source: CanvasImageSource,
  heatmap: HTMLCanvasElement,
  width: number,
  height: number,
  alpha = 0.85,
): string | null {
  if (typeof document === 'undefined') return null;
  const canvas = document.createElement('canvas');
  canvas.width = width;
  canvas.height = height;
  const ctx = canvas.getContext('2d');
  if (!ctx) return null;

  ctx.drawImage(source, 0, 0, width, height);
  ctx.globalAlpha = Math.min(1, Math.max(0, alpha));
  ctx.drawImage(heatmap, 0, 0, width, height);
  ctx.globalAlpha = 1;
  return canvas.toDataURL('image/jpeg', 0.9);
}

function sampleRamp(t: number): [number, number, number, number] {
  if (t <= 0) return RAMP[0];
  const scaled = t * (RAMP.length - 1);
  const lower = Math.min(RAMP.length - 1, Math.floor(scaled));
  const upper = Math.min(RAMP.length - 1, lower + 1);
  const f = scaled - lower;
  const a = RAMP[lower];
  const b = RAMP[upper];
  return [
    Math.round(a[0] + (b[0] - a[0]) * f),
    Math.round(a[1] + (b[1] - a[1]) * f),
    Math.round(a[2] + (b[2] - a[2]) * f),
    Math.round(a[3] + (b[3] - a[3]) * f),
  ];
}
