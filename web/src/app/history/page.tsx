'use client';

import { useEffect, useMemo, useState } from 'react';
import { AppShell, PageHeading } from '@/components/AppShell';
import { DocumentIcon } from '@/components/icons';
import { Card, Eyebrow, FilterPill, GhostButton, MetricTile } from '@/components/ui';
import { ScanListItem } from '@/components/ScanListItem';
import { useApp } from '@/state/AppProvider';
import { computeStats } from '@/lib/scanStore';
import { exportHistoryPdf } from '@/lib/pdfReport';

type Filter = 'ALL' | 'ANOMALY' | 'NORMAL';

const FILTERS: { id: Filter; label: string }[] = [
  { id: 'ALL', label: 'All Scans' },
  { id: 'ANOMALY', label: 'Anomalies' },
  { id: 'NORMAL', label: 'Normal' },
];

export default function HistoryPage() {
  const { scans, stats, refreshScans, profile } = useApp();
  const [query, setQuery] = useState('');
  const [filter, setFilter] = useState<Filter>('ALL');
  const [exporting, setExporting] = useState(false);

  useEffect(() => {
    void refreshScans();
  }, [refreshScans]);

  const visible = useMemo(() => {
    const needle = query.trim().toLowerCase();
    return scans.filter((scan) => {
      const matchesFilter =
        filter === 'ALL' ||
        (filter === 'ANOMALY' && scan.verdict === 'ANOMALY') ||
        (filter === 'NORMAL' && scan.verdict === 'NORMAL');

      const matchesQuery =
        needle.length === 0 ||
        scan.title.toLowerCase().includes(needle) ||
        scan.detections.some((d) => d.label.toLowerCase().includes(needle));

      return matchesFilter && matchesQuery;
    });
  }, [scans, query, filter]);

  return (
    <AppShell>
      <PageHeading
        eyebrow="Archive"
        title="Scan History"
        subtitle="Every analysis run on this device, plus anything synced from the Android client."
        actions={
          <GhostButton
            accent="cyan"
            disabled={exporting || visible.length === 0}
            onClick={async () => {
              setExporting(true);
              // Exports what is on screen, not the whole archive — the filter
              // and the search box are how an operator scopes a report.
              await exportHistoryPdf(visible, computeStats(visible), {
                operator: profile?.fullName,
                scopeLabel: scopeLabel(filter, query, visible.length),
              });
              setExporting(false);
            }}
          >
            <DocumentIcon className="h-4 w-4" />
            {exporting ? 'Preparing…' : 'Export PDF'}
          </GhostButton>
        }
      />

      <div className="grid gap-4 sm:grid-cols-3">
        <MetricTile label="Total scans" value={stats.totalScans} accent="cyan" />
        <MetricTile label="Anomalies" value={stats.anomaliesDetected} accent="alert" />
        <MetricTile
          label="Mean confidence"
          value={stats.totalScans === 0 ? '—' : `${(stats.averageConfidence * 100).toFixed(1)}%`}
          accent="violet"
        />
      </div>

      <div className="mt-8 flex flex-col gap-4 sm:flex-row sm:items-center">
        <label className="relative flex-1">
          <span className="sr-only">Search past scans</span>
          <input
            type="search"
            value={query}
            onChange={(event) => setQuery(event.target.value)}
            placeholder="Search past scans…"
            className="w-full rounded-xl border border-edge bg-surface px-4 py-3 font-mono text-sm text-ink placeholder:text-ink-faint focus:border-cyan"
          />
        </label>

        <div className="flex flex-wrap gap-2">
          {FILTERS.map((entry) => (
            <FilterPill
              key={entry.id}
              selected={filter === entry.id}
              onClick={() => setFilter(entry.id)}
            >
              {entry.label}
            </FilterPill>
          ))}
        </div>
      </div>

      <section className="mt-8">
        <Eyebrow className="mb-4">
          Recent hyperspectral analyses ({visible.length})
        </Eyebrow>

        {visible.length === 0 ? (
          <Card>
            <p className="py-6 text-center text-sm text-ink-faint">
              {scans.length === 0
                ? 'No scans yet. Run one from the Upload tab.'
                : 'No scans match this filter.'}
            </p>
          </Card>
        ) : (
          <div className="flex flex-col gap-3">
            {visible.map((scan) => (
              <ScanListItem key={scan.id} scan={scan} />
            ))}
          </div>
        )}
      </section>
    </AppShell>
  );
}

/** Human-readable description of what a filtered export actually contains. */
function scopeLabel(filter: Filter, query: string, count: number): string {
  const scope = FILTERS.find((entry) => entry.id === filter)?.label ?? 'All Scans';
  const needle = query.trim();
  return needle
    ? `${count} of ${scope.toLowerCase()} matching "${needle}"`
    : `${count} record(s) · ${scope.toLowerCase()}`;
}
