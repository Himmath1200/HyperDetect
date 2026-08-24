'use client';

import {
  architectureById,
  backendLabel,
  formatGeoTag,
  type ScanRecord,
  type ScanStats,
} from './types';

/**
 * Printable reports.
 *
 * Rendered as a self-contained HTML document and handed to the browser's own
 * print pipeline ("Save as PDF"), rather than pulled in through a PDF library.
 * Three reasons: the bundle gains nothing, the output stays selectable text
 * with real page breaks, and it works on an offline machine where `npm i`
 * cannot reach a registry.
 *
 * The document is deliberately dark-on-white — this is the one surface of the
 * product that leaves the screen, and the app's dark chrome wastes toner and
 * reads badly on paper.
 */

const INK = '#111827';
const MUTED = '#6B7280';
const RULE = '#E5E7EB';
const CYAN = '#0E7490';
const ALERT = '#B91C1C';
const WARN = '#B45309';

/** Verdict to print colour. The screen palette is too light for white paper. */
function verdictColor(verdict: ScanRecord['verdict']): string {
  if (verdict === 'ANOMALY') return ALERT;
  if (verdict === 'INCONCLUSIVE') return WARN;
  return CYAN;
}

function verdictText(verdict: ScanRecord['verdict']): string {
  if (verdict === 'ANOMALY') return 'ANOMALY DETECTED';
  if (verdict === 'INCONCLUSIVE') return 'INCONCLUSIVE';
  return 'NORMAL PARAMETERS';
}

/** Escapes text destined for the report body. */
function esc(value: unknown): string {
  return String(value ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function stamp(millis: number): string {
  return new Date(millis).toLocaleString(undefined, {
    year: 'numeric',
    month: 'short',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  });
}

const STYLES = `
  @page { size: A4; margin: 16mm 14mm; }
  * { box-sizing: border-box; -webkit-print-color-adjust: exact; print-color-adjust: exact; }
  body {
    margin: 0;
    font: 11px/1.55 ui-sans-serif, system-ui, -apple-system, 'Segoe UI', Roboto, sans-serif;
    color: ${INK};
    background: #fff;
  }
  h1 { margin: 0; font-size: 21px; letter-spacing: -0.01em; }
  h2 { margin: 0 0 8px; font-size: 12px; text-transform: uppercase; letter-spacing: 0.14em; color: ${MUTED}; }
  .mono { font-family: ui-monospace, 'SFMono-Regular', Consolas, monospace; }
  .masthead { display: flex; justify-content: space-between; align-items: flex-start;
              border-bottom: 2px solid ${INK}; padding-bottom: 10px; margin-bottom: 18px; }
  .brand { font-size: 12px; font-weight: 800; letter-spacing: 0.18em; color: ${CYAN}; }
  .eyebrow { font-size: 9px; text-transform: uppercase; letter-spacing: 0.16em; color: ${MUTED}; }
  .right { text-align: right; }
  section { margin-bottom: 18px; page-break-inside: avoid; }
  .grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 8px; }
  .tile { border: 1px solid ${RULE}; border-radius: 6px; padding: 8px 10px; }
  .tile .v { font-size: 15px; font-weight: 700; margin-top: 2px; }
  .verdict { display: inline-block; border: 1.5px solid currentColor; border-radius: 999px;
             padding: 3px 12px; font-size: 10px; font-weight: 800; letter-spacing: 0.1em; }
  table { width: 100%; border-collapse: collapse; }
  th { text-align: left; font-size: 9px; text-transform: uppercase; letter-spacing: 0.12em;
       color: ${MUTED}; border-bottom: 1px solid ${INK}; padding: 0 6px 5px 0; }
  td { padding: 6px 6px 6px 0; border-bottom: 1px solid ${RULE}; vertical-align: top; }
  td.num { text-align: right; font-family: ui-monospace, Consolas, monospace; }
  .bar { height: 6px; background: ${RULE}; border-radius: 3px; overflow: hidden; }
  .bar > i { display: block; height: 100%; background: ${CYAN}; }
  .spectra { display: flex; align-items: flex-end; gap: 2px; height: 72px;
             border-bottom: 1px solid ${RULE}; padding-top: 4px; }
  .spectra > i { flex: 1; background: ${CYAN}; border-radius: 1px 1px 0 0; min-height: 1px; }
  .spectra > i.peak { background: ${ALERT}; }
  .prose { white-space: pre-wrap; font-size: 11px; line-height: 1.65; }
  .frame { max-width: 100%; max-height: 260px; border: 1px solid ${RULE}; border-radius: 6px; }
  footer { margin-top: 22px; border-top: 1px solid ${RULE}; padding-top: 8px;
           font-size: 9px; color: ${MUTED}; display: flex; justify-content: space-between; }
  .note { font-size: 9.5px; color: ${MUTED}; margin-top: 6px; }
`;

function masthead(title: string, subtitle: string, operator: string): string {
  return `
    <div class="masthead">
      <div>
        <div class="brand">SPECTRA_AI &middot; HYPERDETECT</div>
        <h1>${esc(title)}</h1>
        <div class="eyebrow" style="margin-top:4px">${esc(subtitle)}</div>
      </div>
      <div class="right">
        <div class="eyebrow">Prepared for</div>
        <div class="mono" style="font-size:10px;margin-top:3px">${esc(operator)}</div>
        <div class="eyebrow" style="margin-top:8px">Generated</div>
        <div class="mono" style="font-size:10px;margin-top:3px">${esc(stamp(Date.now()))}</div>
      </div>
    </div>`;
}

function tile(label: string, value: string): string {
  return `<div class="tile"><div class="eyebrow">${esc(label)}</div><div class="v">${esc(
    value,
  )}</div></div>`;
}

// ---------------------------------------------------------------------------
// Single-scan report
// ---------------------------------------------------------------------------

/** Full HTML document for one analysis. `preview` is an optional frame data URL. */
export function scanReportHtml(
  scan: ScanRecord,
  options: { operator?: string; preview?: string | null } = {},
): string {
  const operator = options.operator || 'Unassigned operator';
  const color = verdictColor(scan.verdict);
  const architecture = architectureById(scan.modelId);

  const peak = Math.max(1e-6, ...scan.spectralSignature.map((b) => b.reflectance));
  const spectra = scan.spectralSignature
    .map((band) => {
      const height = Math.round((band.reflectance / peak) * 100);
      const isPeak = Math.abs(band.wavelengthNm - scan.absorptionPeakNm) < 1;
      return `<i class="${isPeak ? 'peak' : ''}" style="height:${height}%"></i>`;
    })
    .join('');

  const detections = scan.detections.length
    ? scan.detections
        .map((detection, index) => {
          const b = detection.box;
          return `<tr>
            <td class="num">${index + 1}</td>
            <td>${esc(detection.label.replace(/_/g, ' ').toUpperCase())}</td>
            <td class="num">${(detection.confidence * 100).toFixed(1)}%</td>
            <td class="num">${b.left.toFixed(3)}, ${b.top.toFixed(3)}</td>
            <td class="num">${(b.right - b.left).toFixed(3)} &times; ${(b.bottom - b.top).toFixed(
              3,
            )}</td>
          </tr>`;
        })
        .join('')
    : `<tr><td colspan="5" style="color:${MUTED}">No regions exceeded the configured confidence threshold.</td></tr>`;

  const clusters = scan.materialClusters.length
    ? `<section>
        <h2>Material clusters</h2>
        ${scan.materialClusters
          .map(
            (cluster) => `
          <div style="margin-bottom:8px">
            <div style="display:flex;justify-content:space-between;font-size:10px">
              <span>${esc(cluster.name)}</span>
              <span class="mono">${(cluster.abundance * 100).toFixed(1)}%</span>
            </div>
            <div class="bar" style="margin-top:3px"><i style="width:${Math.round(
              Math.min(1, cluster.abundance) * 100,
            )}%"></i></div>
          </div>`,
          )
          .join('')}
      </section>`
    : '';

  // Provenance is not optional garnish. A printed report outlives the screen it
  // came from, so a placeholder result has to say so on the page itself.
  const provenance =
    scan.backend === 'demo'
      ? `<section><h2>Provenance</h2><p class="prose" style="color:${ALERT}"><strong>SIMULATED RESULT.</strong> No trained model was present and Gemini detection was unavailable, so the regions below are deterministic placeholders. This document is not evidence of a physical finding.</p></section>`
      : scan.backend === 'gemini'
        ? `<section><h2>Provenance</h2><p class="prose" style="color:${WARN}"><strong>GEMINI VISION.</strong> Regions come from a general-purpose vision model rather than weights trained on these anomaly classes. Confidence is the model&rsquo;s own estimate, not a calibrated score.</p></section>`
        : '';

  const firstBand = scan.spectralSignature[0]?.wavelengthNm ?? '&mdash;';
  const lastBand =
    scan.spectralSignature[scan.spectralSignature.length - 1]?.wavelengthNm ?? '&mdash;';

  return `<!doctype html><html lang="en"><head><meta charset="utf-8">
    <title>${esc(scan.title)} &mdash; HyperDetect report</title><style>${STYLES}</style></head><body>
    ${masthead(
      scan.title,
      `Scan ${scan.id.slice(0, 8).toUpperCase()} · captured ${stamp(scan.createdAt)}`,
      operator,
    )}

    <section>
      <span class="verdict" style="color:${color}">${verdictText(scan.verdict)}</span>
      <div style="margin-top:10px;font-size:30px;font-weight:800;color:${color}">
        ${(scan.topConfidence * 100).toFixed(1)}%
        <span style="font-size:10px;font-weight:600;color:${MUTED};letter-spacing:0.12em">
          DETECTION CERTAINTY
        </span>
      </div>
      <div class="bar" style="margin-top:8px"><i style="width:${(scan.topConfidence * 100).toFixed(
        1,
      )}%;background:${color}"></i></div>
    </section>

    ${provenance}

    <section>
      <h2>Measurements</h2>
      <div class="grid">
        ${tile('Detections', String(scan.detections.length))}
        ${tile('Inference', `${scan.inferenceMs} ms`)}
        ${tile('Bands scanned', String(scan.bandsScanned))}
        ${tile('Absorption peak', `${scan.absorptionPeakNm} nm`)}
        ${tile('Variance', scan.varianceScore.toFixed(3))}
        ${tile('Architecture', architecture.displayName)}
        ${tile('Engine', backendLabel(scan.backend))}
        ${tile('Sync', scan.synced ? 'Cloud' : 'Local only')}
      </div>
      <p class="note">Coordinates: ${
        scan.geoTag ? esc(formatGeoTag(scan.geoTag)) : 'not tagged'
      } &middot; Model id: ${esc(scan.modelId)}</p>
    </section>

    ${
      options.preview
        ? `<section><h2>Captured frame</h2><img class="frame" src="${esc(
            options.preview,
          )}" alt="Analysed frame"></section>`
        : ''
    }

    <section>
      <h2>Detected regions</h2>
      <table>
        <thead><tr><th style="width:24px">#</th><th>Class</th><th class="num">Confidence</th>
        <th class="num">Origin (x, y)</th><th class="num">Size (w &times; h)</th></tr></thead>
        <tbody>${detections}</tbody>
      </table>
      <p class="note">Box coordinates are normalised 0&ndash;1 against the original frame.</p>
    </section>

    <section>
      <h2>Spectral signature</h2>
      <div class="spectra">${spectra}</div>
      <p class="note">
        ${scan.spectralSignature.length} bands &middot; ${firstBand}&ndash;${lastBand} nm &middot;
        absorption peak marked in red. Reconstructed from three broad RGB channels &mdash; an
        indication, not a laboratory reading.
      </p>
    </section>

    ${clusters}

    ${
      scan.aiSummary
        ? `<section><h2>Gemini field report</h2><p class="prose">${esc(scan.aiSummary)}</p>
           <p class="note">Machine-authored interpretation. Verify against the measurements above before acting on it.</p></section>`
        : ''
    }

    <footer><span>SPECTRA_AI &middot; HyperDetect AI</span><span class="mono">${esc(
      scan.id,
    )}</span></footer>
  </body></html>`;
}

// ---------------------------------------------------------------------------
// History summary report
// ---------------------------------------------------------------------------

/** Full HTML document summarising a set of scans. */
export function historyReportHtml(
  scans: ScanRecord[],
  stats: ScanStats,
  options: { operator?: string; scopeLabel?: string } = {},
): string {
  const operator = options.operator || 'Unassigned operator';

  const rows = scans.length
    ? scans
        .map(
          (scan) => `<tr>
        <td class="mono" style="font-size:9px">${esc(scan.id.slice(0, 8).toUpperCase())}</td>
        <td>${esc(scan.title)}</td>
        <td class="mono" style="font-size:9px">${esc(stamp(scan.createdAt))}</td>
        <td style="color:${verdictColor(scan.verdict)};font-weight:700">${esc(scan.verdict)}</td>
        <td class="num">${scan.detections.length}</td>
        <td class="num">${(scan.topConfidence * 100).toFixed(1)}%</td>
        <td>${esc(backendLabel(scan.backend))}</td>
      </tr>`,
        )
        .join('')
    : `<tr><td colspan="7" style="color:${MUTED}">No scans in this selection.</td></tr>`;

  return `<!doctype html><html lang="en"><head><meta charset="utf-8">
    <title>Scan history &mdash; HyperDetect report</title><style>${STYLES}</style></head><body>
    ${masthead('Scan History', options.scopeLabel ?? `${scans.length} analyses`, operator)}

    <section>
      <h2>Summary</h2>
      <div class="grid">
        ${tile('Total scans', String(stats.totalScans))}
        ${tile('Anomalies', String(stats.anomaliesDetected))}
        ${tile(
          'Mean confidence',
          stats.totalScans === 0 ? '—' : `${(stats.averageConfidence * 100).toFixed(1)}%`,
        )}
        ${tile('Critical', String(stats.criticalCount))}
      </div>
    </section>

    <section>
      <h2>Analyses</h2>
      <table>
        <thead><tr><th>ID</th><th>Title</th><th>Captured</th><th>Verdict</th>
        <th class="num">Regions</th><th class="num">Top conf.</th><th>Engine</th></tr></thead>
        <tbody>${rows}</tbody>
      </table>
      <p class="note">Rows marked <em>Simulated</em> carry placeholder regions and no perception.</p>
    </section>

    <footer><span>SPECTRA_AI &middot; HyperDetect AI</span><span class="mono">${
      scans.length
    } record(s)</span></footer>
  </body></html>`;
}

// ---------------------------------------------------------------------------
// Delivery
// ---------------------------------------------------------------------------

/**
 * Prints an HTML document through a hidden iframe.
 *
 * An iframe rather than `window.open` on purpose — popup blockers kill the
 * second window in most browsers, and the operator's click would silently do
 * nothing. The frame is removed once the print dialog closes; `afterprint`
 * does not fire everywhere, so a timer backs it up.
 */
export function printDocument(html: string, filename: string): Promise<void> {
  return new Promise((resolve) => {
    if (typeof document === 'undefined') {
      resolve();
      return;
    }

    const frame = document.createElement('iframe');
    frame.setAttribute('aria-hidden', 'true');
    frame.style.cssText = 'position:fixed;right:0;bottom:0;width:0;height:0;border:0;opacity:0;';
    document.body.appendChild(frame);

    let settled = false;
    const cleanup = () => {
      if (settled) return;
      settled = true;
      // Give the print dialog time to take its snapshot before the DOM goes.
      window.setTimeout(() => frame.remove(), 1000);
      resolve();
    };

    frame.onload = () => {
      const view = frame.contentWindow;
      if (!view) {
        cleanup();
        return;
      }
      // The suggested filename in "Save as PDF" comes from the document title.
      view.document.title = filename;
      view.addEventListener('afterprint', cleanup);
      try {
        view.focus();
        view.print();
      } catch {
        /* printing unavailable (some embedded webviews) — drop the frame */
      }
      window.setTimeout(cleanup, 60_000);
    };

    frame.srcdoc = html;
  });
}

/** Turns a title into something safe for a download filename. */
function slugify(value: string, fallback: string): string {
  const slug = value
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-+|-+$/g, '')
    .slice(0, 48);
  return slug || fallback;
}

/** Build and print a single-scan report. */
export function exportScanPdf(
  scan: ScanRecord,
  options: { operator?: string; preview?: string | null } = {},
): Promise<void> {
  return printDocument(
    scanReportHtml(scan, options),
    `hyperdetect-${slugify(scan.title, 'scan')}-${scan.id.slice(0, 8)}`,
  );
}

/** Build and print a history summary. */
export function exportHistoryPdf(
  scans: ScanRecord[],
  stats: ScanStats,
  options: { operator?: string; scopeLabel?: string } = {},
): Promise<void> {
  const day = new Date().toISOString().slice(0, 10);
  return printDocument(historyReportHtml(scans, stats, options), `hyperdetect-history-${day}`);
}
