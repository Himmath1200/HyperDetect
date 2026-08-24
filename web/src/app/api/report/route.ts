import { NextResponse } from 'next/server';
import { serverConfig } from '@/lib/config';
import { callGemini, toInlineData } from '@/lib/gemini.server';
import type { ScanRecord } from '@/lib/types';
import { formatGeoTag } from '@/lib/types';

/**
 * Server-side Gemini proxy.
 *
 * The browser posts a scan record here and gets prose back. The API key is read
 * from `process.env` inside this route handler and never crosses to the client —
 * which is strictly better than the mobile app, where the key has to be
 * compiled into the binary because there is no server in the loop.
 */

export const runtime = 'nodejs';
// Reports are per-scan and never reusable; caching them would be wrong.
export const dynamic = 'force-dynamic';

const SYSTEM_PREAMBLE =
  'You are the analysis engine inside HyperDetect AI, a hyperspectral ' +
  'anomaly-detection tool used by field engineers. Write for a technical ' +
  'reader. Be precise and measured; never overstate certainty.';

export async function POST(request: Request) {
  if (!serverConfig.isGeminiConfigured) {
    return NextResponse.json(
      { error: 'GEMINI_API_KEY is not set in web/.env.local — AI reporting is disabled.' },
      { status: 503 },
    );
  }

  let scan: ScanRecord;
  let previewDataUrl: string | undefined;

  try {
    const body = (await request.json()) as { scan: ScanRecord; preview?: string };
    scan = body.scan;
    previewDataUrl = body.preview;
    if (!scan || typeof scan.id !== 'string') throw new Error('missing scan');
  } catch {
    return NextResponse.json({ error: 'Malformed request body.' }, { status: 400 });
  }

  const parts: Array<Record<string, unknown>> = [{ text: buildPrompt(scan) }];
  const inline = toInlineData(previewDataUrl, 4_000_000);
  if (inline) parts.push({ inline_data: inline });

  const result = await callGemini({
    parts,
    temperature: 0.35, // analytical, not creative
    maxOutputTokens: 900,
    disableThinking: true,
  });

  if (!result.ok) {
    return NextResponse.json({ error: result.error }, { status: result.status });
  }

  return NextResponse.json({ text: result.text, model: result.model });
}

function buildPrompt(scan: ScanRecord): string {
  const lines: string[] = [
    SYSTEM_PREAMBLE,
    '',
    'Write a concise field report for the scan below. Use exactly these sections:',
    'SUMMARY — two sentences on what was found.',
    'INTERPRETATION — what the spectral evidence most likely indicates, with your reasoning.',
    'CONFIDENCE — how much weight to place on this result and why.',
    'RECOMMENDED ACTION — one or two concrete next steps.',
    '',
    'Rules: no markdown headers or bullets, plain prose under each label.',
    'Do not invent measurements that are not listed. If the evidence is weak, say so.',
    '',
    '--- SCAN DATA ---',
    `Title: ${scan.title}`,
    `Verdict: ${scan.verdict}`,
    `Inference time: ${scan.inferenceMs}ms`,
    `Bands scanned: ${scan.bandsScanned}`,
    `Absorption peak: ${scan.absorptionPeakNm}nm`,
    `Variance score vs baseline: ${scan.varianceScore.toFixed(3)}`,
  ];

  if (scan.backend === 'demo') {
    lines.push(
      'NOTE: these detections are SIMULATED placeholders — nothing analysed the ' +
        'image. Say so plainly in the SUMMARY and do not treat them as evidence.',
    );
  } else if (scan.backend === 'gemini') {
    lines.push(
      'NOTE: these detections came from a general-purpose vision model, not from ' +
        'weights trained on this anomaly taxonomy. The confidence values are the ' +
        "model's own estimates, not calibrated scores. Reflect that uncertainty in " +
        'the CONFIDENCE section.',
    );
  }

  if (scan.geoTag) lines.push(`Location: ${formatGeoTag(scan.geoTag)}`);

  lines.push(`Detections (${scan.detections.length}):`);
  scan.detections.forEach((d) => {
    lines.push(`  - ${d.label} @ ${(d.confidence * 100).toFixed(1)}% confidence`);
  });

  if (scan.materialClusters.length > 0) {
    lines.push('Estimated material abundances:');
    scan.materialClusters.forEach((c) => {
      lines.push(`  - ${c.name}: ${(c.abundance * 100).toFixed(1)}%`);
    });
  }

  if (scan.spectralSignature.length > 0) {
    lines.push('Reflectance curve (nm:value):');
    lines.push(
      scan.spectralSignature
        .map((b) => `${b.wavelengthNm}:${b.reflectance.toFixed(2)}`)
        .join(', '),
    );
    lines.push(
      'This curve was reconstructed from a three-channel RGB source, not measured ' +
        'by a hyperspectral sensor. Weight it accordingly.',
    );
  }

  return lines.join('\n');
}

