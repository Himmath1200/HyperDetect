import type { BoundingBox, MaterialCluster, SpectralBand } from './types';

/**
 * Derives a spectral signature, absorption peak and material abundances from an
 * image. Ported from the Android `SpectralAnalyzer`, and carries the same
 * caveat.
 *
 * **Stated plainly:** a real hyperspectral cube carries hundreds of contiguous
 * narrow bands. A JPEG or a webcam frame carries three broad, overlapping ones.
 * What this does is *reconstruct* a plausible 400–1000nm reflectance curve by
 * unmixing those three channels through the response windows they approximate,
 * then interpolating. It is a faithful visualisation of what the camera
 * actually captured — not a substitute for a real sensor. `analyzeCube()`
 * takes genuinely measured bands and skips reconstruction entirely.
 */

const WAVELENGTHS: number[] = [];
for (let nm = 400; nm <= 1000; nm += 25) WAVELENGTHS.push(nm);

/** Approximate centre wavelength each RGB channel is sensitive around. */
const BLUE_CENTER = 460;
const GREEN_CENTER = 540;
const RED_CENTER = 620;
const CHANNEL_SIGMA = 55;

/** Reference endmember signatures, normalised, used for abundance estimation. */
const ENDMEMBERS: Record<string, (nm: number) => number> = {
  // Chlorophyll dip in red, sharp NIR "red edge" climb.
  VEGETATION: (nm) => (nm < 680 ? 0.18 : Math.min(1, (nm - 680) / 320) * 0.75 + 0.2),
  // Carbonates read flat-bright inside the visible/NIR window.
  CARBONATE_A: (nm) => 0.45 + ((nm - 400) / 600) * 0.25,
  // Silicates: rising slope through the visible, plateau in NIR.
  SILICATE_X: (nm) => 0.25 + ((nm - 400) / 600) * 0.45,
  // Iron oxide: strong absorption around 900nm.
  FERRIC_OXIDE: (nm) => 0.55 - 0.4 * Math.exp(-Math.pow((nm - 900) / 90, 2)),
  // Water absorbs almost everything past 750nm.
  HYDRATED: (nm) => (nm < 700 ? 0.32 : 0.32 * Math.exp(-(nm - 700) / 120)),
};

export interface SpectralProfile {
  bands: SpectralBand[];
  absorptionPeakNm: number;
  varianceScore: number;
  clusters: MaterialCluster[];
}

const gaussian = (x: number, center: number) =>
  Math.exp(-Math.pow((x - center) / CHANNEL_SIGMA, 2));

/**
 * Reconstructs a signature from image pixels.
 *
 * @param region optional normalised rectangle — pass a detection box to profile
 *   only the flagged cluster rather than the whole frame.
 */
export function analyzeImageData(
  data: ImageData,
  region?: BoundingBox,
): SpectralProfile {
  const { meanR, meanG, meanB } = sampleMeanRgb(data, region);

  const bands: SpectralBand[] = WAVELENGTHS.map((nm) => {
    const wB = gaussian(nm, BLUE_CENTER);
    const wG = gaussian(nm, GREEN_CENTER);
    const wR = gaussian(nm, RED_CENTER);
    // Past ~700nm no channel has real support; extend the red channel with the
    // decaying NIR shoulder silicon sensors actually exhibit.
    const nirTail = nm > 700 ? 0.55 * Math.exp(-(nm - 700) / 260) : 0;
    const weightSum = wB + wG + wR + nirTail;

    const reflectance =
      weightSum <= 1e-4
        ? 0
        : (meanB * wB + meanG * wG + meanR * wR + meanR * nirTail) / weightSum;

    return { wavelengthNm: nm, reflectance: clamp01(reflectance) };
  });

  return buildProfile(bands);
}

/** Builds a profile from measured cube bands — no reconstruction. */
export function analyzeCube(bands: SpectralBand[]): SpectralProfile {
  return buildProfile(bands);
}

function buildProfile(bands: SpectralBand[]): SpectralProfile {
  return {
    bands,
    absorptionPeakNm: findAbsorptionPeak(bands),
    varianceScore: spectralVariance(bands),
    clusters: unmix(bands),
  };
}

/**
 * The absorption peak is the band that dips furthest below the local continuum
 * — the strongest *feature*, not simply the darkest band.
 */
function findAbsorptionPeak(bands: SpectralBand[]): number {
  if (bands.length < 3) return bands[0]?.wavelengthNm ?? 0;
  let deepestIndex = 1;
  let deepestDepth = -Infinity;
  for (let i = 1; i < bands.length - 1; i++) {
    const continuum = (bands[i - 1].reflectance + bands[i + 1].reflectance) / 2;
    const depth = continuum - bands[i].reflectance;
    if (depth > deepestDepth) {
      deepestDepth = depth;
      deepestIndex = i;
    }
  }
  return bands[deepestIndex].wavelengthNm;
}

/**
 * Deviation from a flat "clean" baseline, normalised 0..1. High values mean the
 * curve has pronounced structure — what an anomalous material looks like next
 * to uniform background.
 */
function spectralVariance(bands: SpectralBand[]): number {
  if (bands.length === 0) return 0;
  const mean = bands.reduce((sum, b) => sum + b.reflectance, 0) / bands.length;
  const variance =
    bands.reduce((sum, b) => sum + Math.pow(b.reflectance - mean, 2), 0) / bands.length;
  // A standard deviation of ~0.25 across the curve is already very structured.
  return clamp01(Math.sqrt(variance) / 0.25);
}

/**
 * Estimates material abundance by scoring each endmember's agreement with the
 * measured curve, then normalising. A simple, explainable stand-in for full
 * constrained least-squares unmixing.
 */
function unmix(bands: SpectralBand[]): MaterialCluster[] {
  if (bands.length === 0) return [];

  const scores = Object.entries(ENDMEMBERS).map(([name, curve]) => {
    const error =
      bands.reduce((sum, b) => sum + Math.abs(b.reflectance - curve(b.wavelengthNm)), 0) /
      bands.length;
    return { name, score: Math.pow(clamp01(1 - error), 4) };
  });

  const total = scores.reduce((sum, s) => sum + s.score, 0);
  if (total <= 0) return [];

  return scores
    .map(({ name, score }) => ({ name, abundance: score / total }))
    .sort((a, b) => b.abundance - a.abundance)
    .slice(0, 4)
    .filter((c) => c.abundance > 0.05);
}

/** Mean linear RGB in 0..1 over the whole frame or `region`. */
function sampleMeanRgb(data: ImageData, region?: BoundingBox) {
  const x0 = Math.min(data.width - 1, Math.max(0, Math.round((region?.left ?? 0) * data.width)));
  const y0 = Math.min(data.height - 1, Math.max(0, Math.round((region?.top ?? 0) * data.height)));
  const x1 = Math.min(data.width, Math.max(x0 + 1, Math.round((region?.right ?? 1) * data.width)));
  const y1 = Math.min(data.height, Math.max(y0 + 1, Math.round((region?.bottom ?? 1) * data.height)));

  // Cap the sample at ~64x64 points; averaging every pixel of a 12MP frame buys
  // no accuracy and costs real time.
  const stepX = Math.max(1, Math.floor((x1 - x0) / 64));
  const stepY = Math.max(1, Math.floor((y1 - y0) / 64));

  let sumR = 0;
  let sumG = 0;
  let sumB = 0;
  let count = 0;

  for (let y = y0; y < y1; y += stepY) {
    for (let x = x0; x < x1; x += stepX) {
      const i = (y * data.width + x) * 4;
      sumR += data.data[i] / 255;
      sumG += data.data[i + 1] / 255;
      sumB += data.data[i + 2] / 255;
      count++;
    }
  }

  if (count === 0) return { meanR: 0, meanG: 0, meanB: 0 };
  return { meanR: sumR / count, meanG: sumG / count, meanB: sumB / count };
}

function clamp01(value: number): number {
  return Math.min(1, Math.max(0, value));
}
