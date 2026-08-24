'use client';

/**
 * Profile photo processing.
 *
 * There is no Cloud Storage in this project — the Realtime Database is the only
 * persistence layer — so an uploaded photo is stored inline as a `data:` URL on
 * the operator's own record, the same approach `scanStore` takes for imagery.
 *
 * That makes size the whole problem. A phone photo is 3–8MB, and pasting one of
 * those into a database node that gets read on every page load would be a real
 * cost. So the file never reaches storage at full size: it is centre-cropped to
 * a square, downscaled, and re-encoded until it fits a hard budget, all in the
 * browser before a single byte is written.
 */

/** Stored edge length. 256px covers the largest place the avatar is drawn. */
const EDGE = 256;

/** Hard ceiling on the encoded result. ~48KB keeps a profile read cheap. */
const MAX_BYTES = 48 * 1024;

/** Refuse absurd inputs before decoding, so a bad pick fails fast and clearly. */
const MAX_SOURCE_BYTES = 20 * 1024 * 1024;

const QUALITY_STEPS = [0.86, 0.74, 0.62, 0.5, 0.4];

export interface AvatarResult {
  dataUrl: string;
  bytes: number;
}

/** Thrown for anything the operator can fix by picking a different file. */
export class AvatarError extends Error {}

/** Rough decoded byte count for a base64 `data:` URL. */
function dataUrlBytes(dataUrl: string): number {
  const base64 = dataUrl.slice(dataUrl.indexOf(',') + 1);
  return Math.floor((base64.length * 3) / 4);
}

function loadImage(file: File): Promise<HTMLImageElement> {
  return new Promise((resolve, reject) => {
    const url = URL.createObjectURL(file);
    const image = new Image();
    image.onload = () => {
      // Revoke only after decode; releasing earlier races the load in Safari.
      URL.revokeObjectURL(url);
      resolve(image);
    };
    image.onerror = () => {
      URL.revokeObjectURL(url);
      reject(new AvatarError('That file could not be read as an image.'));
    };
    image.src = url;
  });
}

/**
 * Turns a picked file into a square avatar data URL.
 *
 * Centre-cropped rather than letterboxed: a face is almost always in the middle
 * of the frame, and bars around a circular avatar look broken.
 */
export async function fileToAvatar(file: File): Promise<AvatarResult> {
  if (!file.type.startsWith('image/')) {
    throw new AvatarError('Pick an image file — JPEG, PNG, WebP or GIF.');
  }
  if (file.size > MAX_SOURCE_BYTES) {
    throw new AvatarError('That image is over 20MB. Pick a smaller one.');
  }

  const image = await loadImage(file);
  const width = image.naturalWidth || image.width;
  const height = image.naturalHeight || image.height;
  if (!width || !height) throw new AvatarError('That image has no usable dimensions.');

  const canvas = document.createElement('canvas');
  canvas.width = EDGE;
  canvas.height = EDGE;
  const context = canvas.getContext('2d');
  if (!context) throw new AvatarError('This browser cannot process images.');

  context.imageSmoothingQuality = 'high';

  // Source square, centred on the shorter axis.
  const side = Math.min(width, height);
  const sx = (width - side) / 2;
  const sy = (height - side) / 2;

  // JPEG has no alpha, so a transparent PNG would encode onto black. Paint a
  // neutral ground first — it reads as intentional in both themes.
  context.fillStyle = '#141419';
  context.fillRect(0, 0, EDGE, EDGE);
  context.drawImage(image, sx, sy, side, side, 0, 0, EDGE, EDGE);

  for (const quality of QUALITY_STEPS) {
    const dataUrl = canvas.toDataURL('image/jpeg', quality);
    const bytes = dataUrlBytes(dataUrl);
    if (bytes <= MAX_BYTES) return { dataUrl, bytes };
  }

  // Everything above the floor was still too heavy — almost never reached at
  // 256px, but a synthetic image full of noise can do it. Take the smallest.
  const fallback = canvas.toDataURL('image/jpeg', 0.3);
  const bytes = dataUrlBytes(fallback);
  if (bytes > MAX_BYTES * 2) {
    throw new AvatarError('That image will not compress small enough. Try a simpler one.');
  }
  return { dataUrl: fallback, bytes };
}

/** Human-readable size, for the dialog's confirmation line. */
export function formatBytes(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`;
  return `${(bytes / 1024).toFixed(0)} KB`;
}
