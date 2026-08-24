'use client';

import Link from 'next/link';
import { useParams } from 'next/navigation';
import { useEffect, useMemo, useState } from 'react';
import { AppShell, PageHeading, SparkIcon, WarnIcon } from '@/components/AppShell';
import { ChatIcon, DocumentIcon } from '@/components/icons';
import {
  Card,
  Chip,
  Divider,
  Eyebrow,
  GhostButton,
  Meter,
  MetricTile,
  Notice,
  Panel,
  PulseDot,
} from '@/components/ui';
import { RingGauge, SpectralBarChart } from '@/components/charts';
import { useThemeColors } from '@/state/ThemeProvider';
import { CompareSlider, DetectionOverlay } from '@/components/scanVisuals';
import { accentForVerdict, verdictLabel } from '@/components/ScanListItem';
import { useApp } from '@/state/AppProvider';
import { FeedbackDialog } from '@/components/FeedbackDialog';
import { fetchImage } from '@/lib/scanStore';
import { exportScanPdf } from '@/lib/pdfReport';
import { formatGeoTag, type ScanRecord } from '@/lib/types';

/** Results view: the wipe comparison, headline certainty, spectral detail, AI report. */
export default function AnalysisPage() {
  const params = useParams<{ id: string }>();
  const { scanById, saveScan, settings, scans, profile } = useApp();
  const themeColors = useThemeColors();

  const scan = scanById(params.id);
  const [imagery, setImagery] = useState<{ sourceUrl: string; overlayUrl: string } | null>(null);
  const [report, setReport] = useState<string>('');
  const [reportState, setReportState] = useState<'idle' | 'busy' | 'error'>('idle');
  const [reportError, setReportError] = useState<string | null>(null);
  const [exporting, setExporting] = useState(false);
  const [feedback, setFeedback] = useState(false);

  // Overlay imagery only exists in this tab's sessionStorage — it is too large
  // for localStorage and is cheap to re-derive, so its absence is not an error.
  useEffect(() => {
    if (!scan) return;
    const raw = sessionStorage.getItem(`hyperdetect.overlay.${scan.id}`);
    if (raw) {
      try {
        setImagery(JSON.parse(raw));
        return;
      } catch {
        /* fall through to the stored frame */
      }
    }

    const fallback = scan.remoteImageUrl || scan.localImageUrl;
    if (fallback) {
      setImagery({ sourceUrl: fallback, overlayUrl: fallback });
      return;
    }

    // Nothing in this browser — the scan was made on another device, so pull the
    // frame out of the database. Cheap to skip when the user never opens it.
    let cancelled = false;
    void fetchImage(profile?.uid ?? null, scan.id).then((remote) => {
      if (!cancelled && remote) setImagery({ sourceUrl: remote, overlayUrl: remote });
    });
    return () => {
      cancelled = true;
    };
  }, [scan, profile?.uid]);

  useEffect(() => {
    if (scan && !scan.aiSummary && settings.aiReports && reportState === 'idle') {
      void generate();
    }
    // Intentionally runs once per scan; `generate` is stable enough here.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [scan?.id]);

  async function generate() {
    if (!scan) return;
    setReportState('busy');
    setReportError(null);

    try {
      const response = await fetch('/api/report', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ scan, preview: imagery?.sourceUrl }),
      });
      const payload = await response.json();

      if (!response.ok) {
        setReportError(payload?.error ?? 'Report generation failed.');
        setReportState('error');
        return;
      }

      setReport(payload.text);
      setReportState('idle');
      await saveScan({ ...scan, aiSummary: payload.text });
    } catch (error) {
      setReportError(error instanceof Error ? error.message : 'Report generation failed.');
      setReportState('error');
    }
  }

  if (scans.length === 0 && !scan) {
    return (
      <AppShell>
        <Card>
          <p className="readout text-ink-faint">Loading scan…</p>
        </Card>
      </AppShell>
    );
  }

  if (!scan) {
    return (
      <AppShell>
        <Card>
          <p className="text-sm text-ink-soft">
            Scan not found. It may have been cleared from this browser.
          </p>
          <Link href="/history" className="mt-4 inline-block text-xs text-cyan underline">
            Back to history
          </Link>
        </Card>
      </AppShell>
    );
  }

  const accent = accentForVerdict(scan.verdict);
  const summary = report || scan.aiSummary;

  return (
    <AppShell status="Analysis">
      <PageHeading
        eyebrow={verdictLabel(scan.verdict)}
        title={scan.title}
        subtitle={new Date(scan.createdAt).toLocaleString()}
        actions={
          <>
            <GhostButton
              accent="cyan"
              disabled={exporting}
              onClick={async () => {
                setExporting(true);
                // The stored summary is the one the operator can see; `report`
                // holds a narrative generated this session that is not on the
                // record yet, so prefer it when present.
                await exportScanPdf(
                  { ...scan, aiSummary: report || scan.aiSummary },
                  { operator: profile?.fullName, preview: imagery?.overlayUrl ?? imagery?.sourceUrl },
                );
                setExporting(false);
              }}
            >
              <DocumentIcon className="h-4 w-4" />
              {exporting ? 'Preparing…' : 'Export PDF'}
            </GhostButton>
            <GhostButton accent="violet" onClick={() => setFeedback(true)}>
              <ChatIcon className="h-4 w-4" />
              Feedback
            </GhostButton>
            <Link href="/history">
              <GhostButton>Back to history</GhostButton>
            </Link>
          </>
        }
      />

      {scan.backend === 'demo' ? (
        <Notice accent="warn" className="mb-6">
          <WarnIcon className="h-4 w-4 shrink-0" />
          <span>
            <strong>SIMULATED RESULT</strong> — nothing looked at these pixels. No trained model is
            present and Gemini detection is unavailable, so these boxes are deterministic
            placeholders. Add a model to <code>web/public/models/</code>, or set{' '}
            <code>GEMINI_API_KEY</code> in <code>web/.env.local</code>.
          </span>
        </Notice>
      ) : scan.backend === 'gemini' ? (
        <Notice accent="cyan" className="mb-6">
          <SparkIcon className="h-4 w-4 shrink-0" />
          <span>
            <strong>GEMINI VISION</strong> — these boxes come from a general-purpose vision model,
            not weights trained on your anomaly classes. Confidence is the model&apos;s own estimate,
            not a calibrated score. Good for triage; train a YOLOv8 model for repeatable,
            domain-specific accuracy.
          </span>
        </Notice>
      ) : null}

      <div className="grid gap-6 lg:grid-cols-[1.4fr_1fr]">
        <div className="flex flex-col gap-6">
          {imagery ? (
            imagery.sourceUrl === imagery.overlayUrl ? (
              <DetectionOverlay
                src={imagery.sourceUrl}
                detections={scan.detections}
                className="aspect-video rounded-2xl border border-edge"
              />
            ) : (
              <CompareSlider
                originalSrc={imagery.sourceUrl}
                overlaySrc={imagery.overlayUrl}
                className="aspect-video"
              />
            )
          ) : (
            <Card>
              <p className="readout text-ink-faint">Frame not retained in this browser session.</p>
            </Card>
          )}

          <Card>
            <div className="flex items-baseline justify-between gap-4">
              <h2 className="text-xl font-black tracking-tight text-ink">ANALYSIS_SUMMARY</h2>
              <Chip accent={accent} filled>
                {verdictLabel(scan.verdict)}
              </Chip>
            </div>

            <div className="mt-6 flex items-end gap-4">
              <p
                className={`text-5xl font-black tracking-tight ${
                  accent === 'alert' ? 'text-alert' : accent === 'warn' ? 'text-warn' : 'text-cyan'
                }`}
              >
                {(scan.topConfidence * 100).toFixed(1)}%
              </p>
              <p className="label-eyebrow pb-2 text-ink-soft">
                detection
                <br />
                certainty
              </p>
            </div>

            <Meter value={scan.topConfidence} accent={accent} className="mt-5" />

            <div className="mt-6 grid grid-cols-2 gap-4 sm:grid-cols-4">
              <Fact label="Detections" value={String(scan.detections.length)} />
              <Fact label="Inference" value={`${scan.inferenceMs} ms`} />
              <Fact label="Bands" value={String(scan.bandsScanned)} />
              <Fact label="Peak" value={`${scan.absorptionPeakNm} nm`} />
            </div>
          </Card>

          <Card>
            <div className="flex items-center gap-3">
              <SparkIcon className="h-4 w-4 text-violet" />
              <Eyebrow accent="violet">Gemini field report</Eyebrow>
              {reportState === 'busy' ? <PulseDot accent="violet" /> : null}
            </div>

            <div className="mt-5">
              {reportState === 'busy' ? (
                <p className="text-sm text-ink-soft">Interpreting spectral evidence…</p>
              ) : reportState === 'error' ? (
                <>
                  <Notice accent="warn">
                    <WarnIcon className="h-4 w-4 shrink-0" />
                    <span>{reportError}</span>
                  </Notice>
                  <GhostButton accent="violet" className="mt-4" onClick={generate}>
                    Retry
                  </GhostButton>
                </>
              ) : summary ? (
                <p className="whitespace-pre-wrap text-sm leading-relaxed text-ink-soft">
                  {summary}
                </p>
              ) : (
                <>
                  <p className="text-sm text-ink-faint">
                    No AI narrative yet. Generate one to get an interpretation of these numbers.
                  </p>
                  <GhostButton accent="violet" className="mt-4" onClick={generate}>
                    Generate
                  </GhostButton>
                </>
              )}
            </div>
          </Card>
        </div>

        <div className="flex flex-col gap-6">
          <Card>
            <Eyebrow>Confidence index</Eyebrow>
            <div className="mt-5 flex justify-center">
              <RingGauge
                value={scan.topConfidence}
                size={180}
                color={
                  accent === 'alert'
                    ? themeColors.alert
                    : accent === 'warn'
                      ? themeColors.warn
                      : themeColors.cyan
                }
              >
                <p className="text-4xl font-black tracking-tight text-ink">
                  {(scan.topConfidence * 100).toFixed(1)}
                  <span className="text-lg text-ink-soft">%</span>
                </p>
                <p className="label-eyebrow mt-1 text-ink-soft">{band(scan.topConfidence)}</p>
              </RingGauge>
            </div>
          </Card>

          <div className="grid grid-cols-2 gap-4">
            <MetricTile
              label="Absorption peak"
              value={`${scan.absorptionPeakNm}`}
              caption="nanometres"
              accent="cyan"
            />
            <MetricTile
              label="Variance"
              value={scan.varianceScore.toFixed(3)}
              caption="vs baseline"
              accent="violet"
            />
          </div>

          <Card>
            <Eyebrow>Spectral signature</Eyebrow>
            <div className="mt-5">
              <SpectralBarChart bands={scan.spectralSignature} highlightNm={scan.absorptionPeakNm} />
            </div>
            <p className="mt-4 text-[11px] leading-relaxed text-ink-faint">
              Reconstructed from the frame&apos;s three broad RGB channels — an indication, not a
              laboratory reading. A true cube supplies measured per-band values instead.
            </p>
          </Card>

          <Panel>
            <Eyebrow>Metadata</Eyebrow>
            <dl className="mt-4 flex flex-col gap-3 readout">
              <MetaRow label="Scan ID" value={scan.id.slice(0, 8).toUpperCase()} />
              <Divider />
              <MetaRow
                label="Coordinates"
                value={scan.geoTag ? formatGeoTag(scan.geoTag) : 'Not tagged'}
              />
              <Divider />
              <MetaRow label="Model" value={scan.modelId} />
              <Divider />
              <MetaRow label="Sync" value={scan.synced ? 'Cloud' : 'Local only'} />
            </dl>
          </Panel>

          {scan.detections.length > 0 ? (
            <Card>
              <Eyebrow>Detected regions</Eyebrow>
              <ul className="mt-5 flex flex-col gap-4">
                {scan.detections.map((detection, index) => {
                  const tone =
                    detection.confidence >= 0.85
                      ? 'alert'
                      : detection.confidence >= 0.6
                        ? 'cyan'
                        : 'warn';
                  return (
                    <li key={`${detection.label}-${index}`}>
                      <div className="flex items-center justify-between gap-3">
                        <span className="truncate text-xs font-semibold uppercase tracking-wider text-ink">
                          {detection.label.replace(/_/g, ' ')}
                        </span>
                        <span
                          className={`text-sm font-bold ${
                            tone === 'alert'
                              ? 'text-alert'
                              : tone === 'warn'
                                ? 'text-warn'
                                : 'text-cyan'
                          }`}
                        >
                          {(detection.confidence * 100).toFixed(1)}%
                        </span>
                      </div>
                      <Meter value={detection.confidence} accent={tone} className="mt-2" />
                    </li>
                  );
                })}
              </ul>
            </Card>
          ) : (
            <Card>
              <p className="text-sm text-ink-soft">
                No anomalies exceeded the current sensitivity threshold. Raise sensitivity in
                Settings to surface weaker signals.
              </p>
            </Card>
          )}
        </div>
      </div>

      <FeedbackDialog open={feedback} onClose={() => setFeedback(false)} scanId={scan.id} />
    </AppShell>
  );
}

function Fact({ label, value }: { label: string; value: string }) {
  return (
    <div className="rounded-xl bg-surface-sunken p-3">
      <p className="font-mono text-[9px] uppercase tracking-wider text-ink-faint">{label}</p>
      <p className="mt-1.5 text-sm font-semibold text-ink">{value}</p>
    </div>
  );
}

function MetaRow({ label, value }: { label: string; value: string }) {
  return (
    <div className="flex items-center justify-between gap-4">
      <dt className="text-ink-faint">{label}</dt>
      <dd className="truncate text-ink">{value}</dd>
    </div>
  );
}

function band(confidence: ScanRecord['topConfidence']): string {
  if (confidence >= 0.9) return 'HIGH CERTAINTY';
  if (confidence >= 0.7) return 'MODERATE';
  if (confidence >= 0.4) return 'LOW CERTAINTY';
  return 'INSUFFICIENT';
}
