'use client';

import Link from 'next/link';
import type { ScanRecord } from '@/lib/types';
import { Chip, type Accent } from './ui';

/**
 * One row in the history list, shared with the dashboard's "recent" section so
 * both stay identical when the row changes.
 */

export function accentForVerdict(verdict: ScanRecord['verdict']): Accent {
  if (verdict === 'ANOMALY') return 'alert';
  if (verdict === 'INCONCLUSIVE') return 'warn';
  return 'cyan';
}

export function verdictLabel(verdict: ScanRecord['verdict']): string {
  if (verdict === 'ANOMALY') return 'ANOMALY DETECTED';
  if (verdict === 'INCONCLUSIVE') return 'INCONCLUSIVE';
  return 'NORMAL PARAMETERS';
}

const DOT: Record<Accent, string> = {
  cyan: 'bg-cyan',
  violet: 'bg-violet',
  alert: 'bg-alert',
  warn: 'bg-warn',
  ok: 'bg-ok',
  faint: 'bg-ink-faint',
};

export function ScanListItem({ scan }: { scan: ScanRecord }) {
  const accent = accentForVerdict(scan.verdict);
  const thumbnail = scan.remoteImageUrl || scan.localImageUrl;

  return (
    <Link
      href={`/analysis/${scan.id}`}
      className="flex items-center gap-4 rounded-2xl border border-edge bg-surface p-3 transition-colors hover:border-cyan/40"
    >
      <div className="h-16 w-16 shrink-0 overflow-hidden rounded-xl bg-surface-sunken">
        {thumbnail ? (
          // eslint-disable-next-line @next/next/no-img-element -- data: URLs from
          // in-browser canvas; next/image would need a custom loader for them.
          <img src={thumbnail} alt="" className="h-full w-full object-cover" />
        ) : null}
      </div>

      <div className="min-w-0 flex-1">
        <p className="truncate text-sm font-semibold text-ink">{scan.title}</p>
        <p className="mt-1 font-mono text-[10px] uppercase tracking-wider text-ink-faint">
          {new Date(scan.createdAt).toLocaleString('en-US', {
            month: 'short',
            day: '2-digit',
            year: 'numeric',
            hour: '2-digit',
            minute: '2-digit',
          })}
        </p>
        <p className="mt-2 flex items-center gap-2 font-mono text-[10px] uppercase tracking-wider">
          <span className={`h-1.5 w-1.5 rounded-full ${DOT[accent]}`} aria-hidden />
          <span className={accent === 'alert' ? 'text-alert' : accent === 'warn' ? 'text-warn' : 'text-cyan'}>
            {verdictLabel(scan.verdict)}
          </span>
          {scan.backend === 'demo' ? (
            <Chip accent="warn">simulated</Chip>
          ) : scan.backend === 'gemini' ? (
            <Chip accent="violet">gemini</Chip>
          ) : null}
        </p>
      </div>

      <div className="shrink-0 text-right">
        <Chip accent={accent} filled>
          {(scan.topConfidence * 100).toFixed(0)}%
        </Chip>
        <p className="mt-1.5 font-mono text-[9px] uppercase tracking-wider text-ink-faint">
          confidence
        </p>
      </div>
    </Link>
  );
}
