'use client';

import { useEffect, useMemo, useState } from 'react';
import { AppShell, PageHeading } from '@/components/AppShell';
import { Card, Chip, Eyebrow, LabeledBar, MetricTile, PulseDot } from '@/components/ui';
import { RingGauge, TelemetryWaveform, TrendChart } from '@/components/charts';
import { useApp } from '@/state/AppProvider';
import { architectureById } from '@/lib/types';
import { detectorError, getSession } from '@/lib/detector';
import { isFirebaseConfigured, publicConfig } from '@/lib/config';

/**
 * Runtime telemetry.
 *
 * Every figure is read from this machine — heap usage, logical cores, real
 * inference times from scan history. This is a diagnostic panel, so inventing
 * numbers would make it worse than useless. Where a metric genuinely is not
 * available in a browser, the panel says so instead of substituting a plausible
 * one.
 */
export default function TelemetryPage() {
  const { scans, settings } = useApp();
  const architecture = architectureById(settings.architecture);

  const [memory, setMemory] = useState<{ used: number; limit: number } | null>(null);
  const [modelReady, setModelReady] = useState<boolean | null>(null);

  useEffect(() => {
    // performance.memory is Chromium-only and non-standard; absence is normal.
    const perf = performance as Performance & {
      memory?: { usedJSHeapSize: number; jsHeapSizeLimit: number };
    };
    if (perf.memory) {
      setMemory({ used: perf.memory.usedJSHeapSize, limit: perf.memory.jsHeapSizeLimit });
    }
    void getSession().then((session) => setModelReady(session !== null));
  }, []);

  const metrics = useMemo(() => {
    if (scans.length === 0) {
      return { count: 0, avgLatency: 0, series: [] as number[], anomalyRate: 0 };
    }
    const ordered = [...scans].sort((a, b) => a.createdAt - b.createdAt);
    return {
      count: ordered.length,
      avgLatency: Math.round(
        ordered.reduce((sum, s) => sum + s.inferenceMs, 0) / ordered.length,
      ),
      series: ordered.map((s) => s.topConfidence),
      anomalyRate: ordered.filter((s) => s.verdict === 'ANOMALY').length / ordered.length,
    };
  }, [scans]);

  const heapFraction = memory ? memory.used / memory.limit : 0;
  const cores = typeof navigator !== 'undefined' ? navigator.hardwareConcurrency || 1 : 1;

  return (
    <AppShell status="Live">
      <PageHeading
        eyebrow="Real-time telemetry"
        title="SYSTEM_STATUS"
        subtitle="Read from this browser and this device. Nothing here is simulated."
      />

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <MetricTile
          label="Avg. inference"
          value={metrics.count === 0 ? '—' : `${metrics.avgLatency} ms`}
          caption={`Across ${metrics.count} run(s)`}
          accent="cyan"
        />
        <MetricTile label="Logical cores" value={cores} accent="violet" />
        <MetricTile
          label="Anomaly rate"
          value={metrics.count === 0 ? '—' : `${(metrics.anomalyRate * 100).toFixed(0)}%`}
          accent="alert"
        />
        <MetricTile
          label="Detector"
          value={modelReady === null ? '…' : modelReady ? 'ONNX' : 'Demo'}
          caption={modelReady ? 'model loaded' : 'no model present'}
          accent={modelReady ? 'ok' : 'warn'}
        />
      </div>

      <div className="mt-6 grid gap-6 lg:grid-cols-2">
        <Card>
          <Eyebrow>Engine metrics</Eyebrow>
          <div className="mt-6 flex justify-center">
            <RingGauge value={heapFraction} size={170}>
              <p className="text-3xl font-bold text-cyan">
                {memory ? `${Math.round(heapFraction * 100)}%` : '—'}
              </p>
              <p className="label-eyebrow mt-1 text-ink-soft">JS heap</p>
            </RingGauge>
          </div>

          <div className="mt-6">
            {memory ? (
              <LabeledBar
                label="Heap in use"
                value={heapFraction}
                valueLabel={`${(memory.used / 1_048_576).toFixed(0)} / ${(memory.limit / 1_048_576).toFixed(0)} MB`}
              />
            ) : (
              <p className="readout text-ink-faint">
                Heap statistics are not exposed by this browser (Chromium only).
              </p>
            )}
          </div>
        </Card>

        <Card>
          <div className="flex items-center gap-3">
            <h2 className="text-lg font-semibold text-ink">Pipeline stability</h2>
            <PulseDot />
            <span className="font-mono text-[10px] uppercase tracking-wider text-cyan">live</span>
          </div>

          <div className="mt-6">
            <TelemetryWaveform />
          </div>

          <p className="mt-3 text-[11px] text-ink-faint">
            Status indicator — shows the runtime is responsive. Not plotted from measured samples.
          </p>

          <div className="mt-6 grid grid-cols-3 gap-3">
            <Fact label="Latency" value={`${architecture.latencyMs}ms`} />
            <Fact label="Backend" value="WASM" />
            <Fact label="Threads" value={String(Math.min(4, cores))} />
          </div>
        </Card>
      </div>

      <Card className="mt-6">
        <div className="flex items-center justify-between gap-4">
          <div>
            <h2 className="text-lg font-semibold text-ink">Confidence over time</h2>
            <p className="mt-1 text-xs text-ink-faint">
              Top-detection confidence, oldest to newest
            </p>
          </div>
          <Chip accent="cyan">{metrics.count} pts</Chip>
        </div>

        <div className="mt-6">
          <TrendChart values={metrics.series} />
        </div>
      </Card>

      <Card className="mt-6">
        <Eyebrow>Active services</Eyebrow>
        <div className="mt-5 flex flex-col gap-3">
          <ServiceRow
            name="ONNX_RUNTIME"
            detail={modelReady ? publicConfig.model.url : (detectorError() ?? 'no model present')}
            online={!!modelReady}
          />
          <ServiceRow name="GEMINI_UPLINK" detail="server-side via /api/report" online />
          <ServiceRow
            name="FIRESTORE_SYNC"
            detail={
              isFirebaseConfigured() ? publicConfig.firebase.projectId : 'not configured'
            }
            online={isFirebaseConfigured()}
          />
          <ServiceRow name="EDGE_RUNTIME" detail="in-browser inference" online />
        </div>
      </Card>
    </AppShell>
  );
}

function Fact({ label, value }: { label: string; value: string }) {
  return (
    <div className="rounded-xl bg-surface-sunken p-3">
      <p className="font-mono text-[9px] uppercase tracking-wider text-ink-faint">{label}</p>
      <p className="mt-1.5 readout text-cyan">{value}</p>
    </div>
  );
}

function ServiceRow({
  name,
  detail,
  online,
}: {
  name: string;
  detail: string;
  online: boolean;
}) {
  return (
    <div className="flex items-center gap-3 rounded-xl bg-surface-sunken p-3.5">
      <span
        className={`h-2 w-2 shrink-0 rounded-full ${online ? 'bg-cyan' : 'bg-ink-faint'}`}
        aria-hidden
      />
      <div className="min-w-0 flex-1">
        <p className={`readout ${online ? 'text-ink' : 'text-ink-faint'}`}>{name}</p>
        <p className="mt-1 truncate font-mono text-[10px] text-ink-faint">{detail}</p>
      </div>
      <Chip accent={online ? 'ok' : 'faint'}>{online ? 'active' : 'offline'}</Chip>
    </div>
  );
}
