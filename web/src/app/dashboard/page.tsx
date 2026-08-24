'use client';

import Link from 'next/link';
import { useEffect } from 'react';
import { AppShell, PageHeading, SparkIcon, WarnIcon } from '@/components/AppShell';
import { Card, Chip, Eyebrow, GhostButton, MetricTile, Notice, Panel, PulseDot } from '@/components/ui';
import { ScanListItem } from '@/components/ScanListItem';
import { useApp } from '@/state/AppProvider';
import { architectureById } from '@/lib/types';

export default function DashboardPage() {
  const { profile, stats, scans, settings, warning, refreshScans } = useApp();
  const architecture = architectureById(settings.architecture);

  useEffect(() => {
    void refreshScans();
  }, [refreshScans]);

  const firstName = profile?.fullName?.split(' ')[0] || 'Operator';

  return (
    <AppShell status="Neural gateway active">
      <PageHeading
        eyebrow="Architect authorization confirmed"
        title={`Welcome, ${firstName}`}
        actions={
          <>
            <Link href="/upload">
              <span className="inline-flex h-12 items-center justify-center gap-3 rounded-full bg-accent-sweep px-7 text-sm font-bold uppercase tracking-[0.12em] text-ink-onAccent shadow-glow transition-all hover:brightness-110">
                New Scan
              </span>
            </Link>
            <Link href="/telemetry">
              <GhostButton accent="cyan">Model Status</GhostButton>
            </Link>
          </>
        }
      />

      {warning ? (
        <Notice accent="warn" className="mb-6">
          <WarnIcon className="h-4 w-4 shrink-0" />
          <span>{warning}</span>
        </Notice>
      ) : null}

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <MetricTile label="Images Processed" value={stats.totalScans} accent="cyan" />
        <MetricTile label="Anomalies Detected" value={stats.anomaliesDetected} accent="alert" />
        <MetricTile
          label="Critical Priority"
          value={stats.criticalCount}
          accent="warn"
          caption="Confidence ≥ 90%"
        />
        <MetricTile
          label="Mean Confidence"
          value={stats.totalScans === 0 ? '—' : `${(stats.averageConfidence * 100).toFixed(1)}%`}
          accent="violet"
          caption="Top detection per scan"
        />
      </div>

      <Panel className="mt-6">
        <div className="flex items-center gap-3">
          <PulseDot />
          <Eyebrow accent="cyan">Neural engine active</Eyebrow>
        </div>

        <h2 className="mt-5 text-2xl font-semibold text-ink">System Performance Optimal</h2>

        <p className="mt-4 readout text-ink-soft">
          {architecture.displayName} &nbsp;|&nbsp; Latency: {architecture.latencyMs}ms &nbsp;|&nbsp;
          Sensitivity: {Math.round((1 - settings.confidenceThreshold) * 100)}% &nbsp;|&nbsp;
          Inference: in-browser
        </p>

        <div className="mt-5 flex flex-wrap gap-2">
          <Chip accent="cyan" filled>
            {architecture.headlineMetricLabel} {architecture.headlineMetric}
          </Chip>
          <Chip accent="violet">IoU {settings.iouThreshold.toFixed(2)}</Chip>
          <Chip accent={settings.cloudSync ? 'ok' : 'faint'}>
            {settings.cloudSync ? 'Cloud sync on' : 'Local only'}
          </Chip>
          <Chip accent={settings.aiReports ? 'ok' : 'faint'}>
            {settings.aiReports ? 'AI reports on' : 'AI reports off'}
          </Chip>
        </div>
      </Panel>

      <section className="mt-10">
        <div className="mb-4 flex items-center justify-between">
          <Eyebrow>Recent analyses</Eyebrow>
          <Link href="/history" className="text-xs text-cyan underline underline-offset-4">
            View all
          </Link>
        </div>

        {scans.length === 0 ? (
          <Card>
            <div className="flex flex-col items-center gap-4 py-6 text-center">
              <SparkIcon className="h-8 w-8 text-cyan" />
              <p className="text-sm text-ink-soft">
                No scans yet. Upload a frame to run the pipeline end to end.
              </p>
              <Link href="/upload">
                <GhostButton accent="cyan">Go to Upload</GhostButton>
              </Link>
            </div>
          </Card>
        ) : (
          <div className="flex flex-col gap-3">
            {scans.slice(0, 4).map((scan) => (
              <ScanListItem key={scan.id} scan={scan} />
            ))}
          </div>
        )}
      </section>
    </AppShell>
  );
}
