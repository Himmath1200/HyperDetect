'use client';

import { useRouter } from 'next/navigation';
import { useCallback, useRef, useState } from 'react';
import { AppShell, PageHeading, UploadIcon, WarnIcon } from '@/components/AppShell';
import { Button, Card, Chip, Eyebrow, GhostButton, Notice } from '@/components/ui';
import { OrbitalLoader } from '@/components/charts';
import { Meter } from '@/components/ui';
import { useApp } from '@/state/AppProvider';
import { analyze, PIPELINE_STAGES, type PipelineStage, type ScanProgress } from '@/lib/scanEngine';

/**
 * Cube ingest and the live pipeline view.
 *
 * Upload and processing share one route because they are one continuous action:
 * bouncing to a separate URL mid-analysis would let a refresh discard work that
 * only exists in this tab's memory.
 */
export default function UploadPage() {
  const router = useRouter();
  const { settings, saveScan } = useApp();
  const inputRef = useRef<HTMLInputElement>(null);

  const [file, setFile] = useState<File | null>(null);
  const [previewUrl, setPreviewUrl] = useState<string | null>(null);
  const [dragging, setDragging] = useState(false);
  const [progress, setProgress] = useState<ScanProgress | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [running, setRunning] = useState(false);
  const abortRef = useRef<AbortController | null>(null);

  const accept = useCallback((incoming: File | null | undefined) => {
    if (!incoming) return;
    if (!incoming.type.startsWith('image/')) {
      setError('That file is not an image. Upload a JPEG or PNG frame.');
      return;
    }
    setError(null);
    setFile(incoming);
    setPreviewUrl((current) => {
      if (current) URL.revokeObjectURL(current);
      return URL.createObjectURL(incoming);
    });
  }, []);

  async function run() {
    if (!file || running) return;
    setRunning(true);
    setError(null);

    const controller = new AbortController();
    abortRef.current = controller;

    try {
      const output = await analyze(file, settings, setProgress, undefined, controller.signal);
      const saved = await saveScan(output.record);
      // Overlay imagery is large and lives only in this tab; stash it for the
      // analysis view rather than pushing it through localStorage.
      sessionStorage.setItem(
        `hyperdetect.overlay.${saved.id}`,
        JSON.stringify({ sourceUrl: output.sourceUrl, overlayUrl: output.overlayUrl }),
      );
      router.push(`/analysis/${saved.id}`);
    } catch (caught) {
      const cancelled = caught instanceof DOMException && caught.name === 'AbortError';
      if (!cancelled) {
        setError(caught instanceof Error ? caught.message : 'Analysis failed.');
      }
      setRunning(false);
      setProgress(null);
    } finally {
      abortRef.current = null;
    }
  }

  function cancel() {
    abortRef.current?.abort();
  }

  const completedStages = new Set<PipelineStage>();
  if (progress) {
    const activeIndex = PIPELINE_STAGES.findIndex((s) => s.id === progress.stage);
    PIPELINE_STAGES.slice(0, activeIndex).forEach((s) => completedStages.add(s.id));
  }

  return (
    <AppShell status={running ? 'Analysing' : undefined}>
      <PageHeading
        eyebrow="System / Core / Ingest"
        title="CUBE_UPLOAD"
        subtitle="Inference runs entirely in this browser. Frames are never uploaded unless cloud sync is enabled."
      />

      {running ? (
        <PipelineView progress={progress} completed={completedStages} onCancel={cancel} />
      ) : (
        <>
          <div
            onDragOver={(event) => {
              event.preventDefault();
              setDragging(true);
            }}
            onDragLeave={() => setDragging(false)}
            onDrop={(event) => {
              event.preventDefault();
              setDragging(false);
              accept(event.dataTransfer.files?.[0]);
            }}
            className={`rounded-2xl border-2 border-dashed p-8 transition-colors ${
              dragging ? 'border-cyan bg-cyan/[0.04]' : 'border-cyan/35 bg-surface-sunken'
            }`}
          >
            {previewUrl ? (
              <div className="flex flex-col items-center gap-5">
                {/* eslint-disable-next-line @next/next/no-img-element */}
                <img
                  src={previewUrl}
                  alt="Selected frame"
                  className="max-h-72 w-full rounded-xl object-contain"
                />
                <div className="flex flex-wrap justify-center gap-2">
                  <Chip accent="ok" filled>
                    ready
                  </Chip>
                  <Chip accent="cyan">{file?.name}</Chip>
                  <Chip accent="faint">
                    {file ? `${(file.size / 1_048_576).toFixed(1)} MB` : ''}
                  </Chip>
                </div>
                <div className="flex flex-wrap justify-center gap-3">
                  <Button gradient onClick={run}>
                    Run Analysis
                  </Button>
                  <GhostButton onClick={() => inputRef.current?.click()}>
                    Choose different
                  </GhostButton>
                </div>
              </div>
            ) : (
              <div className="flex flex-col items-center gap-5 py-6 text-center">
                <span className="flex h-16 w-16 items-center justify-center rounded-full bg-cyan/10 text-cyan">
                  <UploadIcon className="h-7 w-7" />
                </span>
                <div>
                  <p className="label-eyebrow text-ink">Hyperspectral drop</p>
                  <p className="mt-2 text-xs text-ink-faint">
                    Drag a frame here, or browse. JPEG and PNG.
                  </p>
                </div>
                <Button onClick={() => inputRef.current?.click()}>Select File</Button>
              </div>
            )}

            <input
              ref={inputRef}
              type="file"
              accept="image/*"
              className="sr-only"
              onChange={(event) => accept(event.target.files?.[0])}
            />
          </div>

          {error ? (
            <Notice accent="alert" className="mt-5">
              <WarnIcon className="h-4 w-4 shrink-0" />
              <span>{error}</span>
            </Notice>
          ) : null}

          <div className="mt-8 grid gap-4 sm:grid-cols-2">
            <Card>
              <Eyebrow>Active configuration</Eyebrow>
              <dl className="mt-4 flex flex-col gap-2.5 readout text-ink-soft">
                <Row term="Sensitivity" value={`${Math.round((1 - settings.confidenceThreshold) * 100)}%`} />
                <Row term="Confidence cutoff" value={settings.confidenceThreshold.toFixed(2)} />
                <Row term="IoU threshold" value={settings.iouThreshold.toFixed(2)} />
                <Row term="Auto-preprocessing" value={settings.autoPreprocessing ? 'on' : 'off'} />
                <Row term="GPS tagging" value={settings.geoTagging ? 'on' : 'off'} />
              </dl>
            </Card>

            <Card>
              <Eyebrow>Pipeline</Eyebrow>
              <ol className="mt-4 flex flex-col gap-2.5">
                {PIPELINE_STAGES.map((stage, index) => (
                  <li key={stage.id} className="flex items-center gap-3 readout text-ink-faint">
                    <span className="flex h-6 w-6 items-center justify-center rounded-md bg-surface-raised text-[10px] text-cyan">
                      {index + 1}
                    </span>
                    {stage.label}
                  </li>
                ))}
              </ol>
            </Card>
          </div>
        </>
      )}
    </AppShell>
  );
}

function Row({ term, value }: { term: string; value: string }) {
  return (
    <div className="flex items-center justify-between gap-4">
      <dt className="text-ink-faint">{term}</dt>
      <dd className="text-ink">{value}</dd>
    </div>
  );
}

function PipelineView({
  progress,
  completed,
  onCancel,
}: {
  progress: ScanProgress | null;
  completed: Set<PipelineStage>;
  onCancel: () => void;
}) {
  const overall = progress?.overall ?? 0;

  return (
    <div className="flex flex-col items-center">
      <OrbitalLoader progress={overall}>
        <p className="text-3xl font-bold text-cyan">{Math.round(overall * 100)}%</p>
        <p className="label-eyebrow mt-1 text-ink-soft">Analyzing</p>
      </OrbitalLoader>

      <Card className="mt-10 w-full">
        <div className="flex items-center justify-between">
          <h2 className="text-lg font-semibold text-ink">Processing Pipeline</h2>
          <div className="flex items-center gap-2">
            <Chip accent="cyan">in-browser</Chip>
            <GhostButton accent="alert" onClick={onCancel}>
              Cancel
            </GhostButton>
          </div>
        </div>

        <div className="mt-6 flex flex-col gap-5">
          {PIPELINE_STAGES.map((stage) => {
            const isActive = progress?.stage === stage.id;
            const isDone = completed.has(stage.id);
            const accent = isDone ? 'cyan' : isActive ? 'violet' : 'faint';
            const value = isDone ? 1 : isActive ? overall : 0;

            return (
              <div key={stage.id}>
                <div className="flex items-center justify-between">
                  <span
                    className={`text-sm ${isDone || isActive ? 'text-ink' : 'text-ink-faint'}`}
                  >
                    {stage.label}
                  </span>
                  <span
                    className={`font-mono text-[10px] uppercase tracking-wider ${
                      isDone ? 'text-cyan' : isActive ? 'text-violet' : 'text-ink-faint'
                    }`}
                  >
                    {isDone ? 'complete' : isActive ? `${Math.round(overall * 100)}% active` : 'pending'}
                  </span>
                </div>
                <Meter value={value} accent={accent} className="mt-2" />
              </div>
            );
          })}
        </div>

        {progress?.detail ? (
          <p className="mt-6 readout text-ink-faint">&gt; {progress.detail}</p>
        ) : null}
      </Card>
    </div>
  );
}
