import { NextResponse } from 'next/server';
import { serverConfig } from '@/lib/config';
import { callGemini, toInlineData } from '@/lib/gemini.server';
import type { Detection } from '@/lib/types';

/**
 * Gemini Vision detection backend.
 *
 * This exists because a trained YOLOv8 model is a big prerequisite — you have to
 * collect and label a dataset before you get a single real box. Gemini can
 * locate and name things in an image today, with nothing but an API key, so it
 * fills the gap between "no model" and "trained model".
 *
 * **It is not equivalent to a trained detector, and the app never claims it is:**
 *
 *  - The `confidence` value is the model's own estimate, not a calibrated
 *    softmax score. Two runs can disagree. Treat it as a rough ordering, not a
 *    probability.
 *  - It has no domain-specific training on your anomaly classes, so it finds
 *    what a general vision model finds — visible defects, discolouration,
 *    structural irregularity — not the subtle spectral signatures a fine-tuned
 *    model is for.
 *  - It costs a network round trip per scan (~1-3s) versus ~15ms on-device.
 *
 * Results are tagged `backend: 'gemini'` all the way to the UI so an operator
 * always knows which engine produced the boxes.
 */

export const runtime = 'nodejs';
export const dynamic = 'force-dynamic';

/**
 * Gemini returns boxes as `[ymin, xmin, ymax, xmax]` normalised to 0–1000.
 * Constraining the response with a schema is what makes this reliable enough to
 * parse without defensive string surgery.
 */
const RESPONSE_SCHEMA = {
  type: 'ARRAY',
  items: {
    type: 'OBJECT',
    properties: {
      box_2d: {
        type: 'ARRAY',
        items: { type: 'INTEGER' },
        description: '[ymin, xmin, ymax, xmax] normalised 0-1000',
      },
      label: {
        type: 'STRING',
        description: 'snake_case anomaly class',
      },
      confidence: {
        type: 'NUMBER',
        description: 'Your own certainty this is a genuine anomaly, 0.0 to 1.0',
      },
      reason: {
        type: 'STRING',
        description: 'One short clause on the visual evidence',
      },
    },
    required: ['box_2d', 'label', 'confidence'],
  },
} as const;

const PROMPT = `You are the detection stage of HyperDetect AI, an anomaly-detection
tool for infrastructure and terrain imagery.

Find every region in this image that shows a likely defect, anomaly or material
irregularity. Look for: cracking, corrosion, spalling, staining, moisture
ingress, thermal or colour discontinuity, vegetation stress, surface deformation,
foreign objects, and anything structurally out of place.

For each region return:
  box_2d      [ymin, xmin, ymax, xmax], normalised 0-1000
  label       a snake_case class name, e.g. structural_crack, corrosion_bloom,
              moisture_ingress, thermal_hotspot, vegetation_stress,
              surface_deformation, spectral_shift, debris
  confidence  YOUR OWN certainty this is a genuine anomaly and not normal
              texture, shadow or expected wear. Be strict. Use below 0.5 when
              unsure. Do not inflate.
  reason      one short clause naming the visual evidence

Rules:
- Bound each region tightly. Do not return one box covering the whole image.
- Return at most 12 regions, the most significant first.
- If the image shows nothing anomalous, return an empty array. An empty result
  is a valid and useful answer — do not invent findings.`;

export async function POST(request: Request) {
  if (!serverConfig.isGeminiConfigured) {
    return NextResponse.json(
      {
        error:
          'GEMINI_API_KEY is not set in web/.env.local — Gemini detection is unavailable.',
      },
      { status: 503 },
    );
  }

  let imageDataUrl: string;
  let minConfidence = 0.3;

  try {
    const body = (await request.json()) as { image?: string; minConfidence?: number };
    if (!body.image?.startsWith('data:')) throw new Error('missing image');
    imageDataUrl = body.image;
    if (typeof body.minConfidence === 'number') minConfidence = body.minConfidence;
  } catch {
    return NextResponse.json(
      { error: 'Expected { image: "data:image/...;base64,..." }.' },
      { status: 400 },
    );
  }

  const inline = toInlineData(imageDataUrl);
  if (!inline) {
    return NextResponse.json({ error: 'Unsupported or oversized image.' }, { status: 400 });
  }

  const result = await callGemini({
    parts: [{ text: PROMPT }, { inline_data: inline }],
    // Detection is perception, not creativity.
    temperature: 0.1,
    maxOutputTokens: 2048,
    responseSchema: RESPONSE_SCHEMA,
    // Measured: 2.6s with thinking off vs 45s with it on, same boxes.
    disableThinking: true,
  });

  if (!result.ok) {
    return NextResponse.json({ error: result.error }, { status: result.status });
  }

  return NextResponse.json({
    detections: parseDetections(result.text, minConfidence),
    inferenceMs: result.elapsedMs,
    model: result.model,
  });
}

interface GeminiBox {
  box_2d: number[];
  label: string;
  confidence: number;
  reason?: string;
}

/**
 * Converts Gemini's `[ymin, xmin, ymax, xmax]` 0–1000 boxes into the app's
 * normalised 0–1 `{left, top, right, bottom}`.
 */
function parseDetections(raw: string, minConfidence: number): Detection[] {
  let parsed: unknown;
  try {
    parsed = JSON.parse(raw);
  } catch {
    // The schema makes this rare, but a truncated response is still possible.
    const match = raw.match(/\[[\s\S]*\]/);
    if (!match) return [];
    try {
      parsed = JSON.parse(match[0]);
    } catch {
      return [];
    }
  }

  if (!Array.isArray(parsed)) return [];

  const labels = new Map<string, number>();

  return (parsed as GeminiBox[])
    .map((entry): Detection | null => {
      const box = entry?.box_2d;
      if (!Array.isArray(box) || box.length !== 4) return null;

      const [ymin, xmin, ymax, xmax] = box.map((v) => Number(v));
      if ([ymin, xmin, ymax, xmax].some((v) => !Number.isFinite(v))) return null;

      const left = clamp01(Math.min(xmin, xmax) / 1000);
      const top = clamp01(Math.min(ymin, ymax) / 1000);
      const right = clamp01(Math.max(xmin, xmax) / 1000);
      const bottom = clamp01(Math.max(ymin, ymax) / 1000);

      // Degenerate or whole-image boxes carry no information.
      const width = right - left;
      const height = bottom - top;
      if (width < 0.01 || height < 0.01) return null;
      if (width > 0.97 && height > 0.97) return null;

      const confidence = clamp01(Number(entry.confidence));
      if (!Number.isFinite(confidence) || confidence < minConfidence) return null;

      const label = String(entry.label ?? 'anomaly')
        .trim()
        .toLowerCase()
        .replace(/[^a-z0-9]+/g, '_')
        .replace(/^_|_$/g, '') || 'anomaly';

      // Stable per-label index, so the overlay colours group sensibly.
      if (!labels.has(label)) labels.set(label, labels.size);

      return {
        label,
        classIndex: labels.get(label)!,
        confidence,
        box: { left, top, right, bottom },
      };
    })
    .filter((d): d is Detection => d !== null)
    .sort((a, b) => b.confidence - a.confidence)
    .slice(0, 12);
}

const clamp01 = (v: number) => Math.min(1, Math.max(0, v));
