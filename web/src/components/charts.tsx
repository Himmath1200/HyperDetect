'use client';

import { useId, type ReactNode } from 'react';
import type { SpectralBand } from '@/lib/types';
import { useThemeColors } from '@/state/ThemeProvider';
import { EmptyState } from './ui';

/**
 * Data visualisation, all inline SVG so it stays crisp at any zoom and needs no
 * charting dependency.
 *
 * Colours come from the Spectra palette rather than a generic categorical
 * scheme: cyan is measured data, violet is the highlighted feature, salmon is
 * an alert. Keeping that mapping fixed across every chart is what lets a reader
 * glance at one and know what they are looking at.
 *
 * They arrive through `useThemeColors()` rather than as module constants: an
 * SVG presentation attribute cannot resolve a CSS variable, so each chart needs
 * the literal hex for whichever theme is active. The semantic mapping is
 * identical in both — only the values shift, deeper in the light theme where
 * neon on white would be unreadable.
 */

// ---------------------------------------------------------------------------
// Spectral signature
// ---------------------------------------------------------------------------

/**
 * Bars, not a line: each band is a discrete measurement, and a connecting line
 * would imply we sampled the continuum between them, which we did not.
 */
export function SpectralBarChart({
  bands,
  highlightNm,
  height = 160,
}: {
  bands: SpectralBand[];
  highlightNm?: number;
  height?: number;
}) {
  const C = useThemeColors();

  if (bands.length === 0) return <EmptyState>No spectral data</EmptyState>;

  const max = Math.max(0.001, ...bands.map((b) => b.reflectance));
  const slot = 100 / bands.length;
  const barWidth = slot * 0.72;

  const labelIndices = Array.from(
    new Set([0, Math.floor(bands.length / 2), bands.length - 1]),
  );

  return (
    <div>
      <svg
        viewBox={`0 0 100 ${height}`}
        preserveAspectRatio="none"
        className="w-full"
        style={{ height }}
        role="img"
        aria-label={`Spectral reflectance across ${bands.length} bands from ${bands[0].wavelengthNm} to ${bands[bands.length - 1].wavelengthNm} nanometres`}
      >
        {[0.25, 0.5, 0.75].map((fraction) => (
          <line
            key={fraction}
            x1={0}
            x2={100}
            y1={height * (1 - fraction)}
            y2={height * (1 - fraction)}
            stroke={C.grid}
            strokeWidth={1}
            vectorEffect="non-scaling-stroke"
          />
        ))}

        {bands.map((band, index) => {
          const barHeight = (band.reflectance / max) * height;
          const isPeak = highlightNm === band.wavelengthNm;
          return (
            <rect
              key={band.wavelengthNm}
              x={index * slot + (slot - barWidth) / 2}
              y={height - barHeight}
              width={barWidth}
              height={Math.max(1, barHeight)}
              rx={1}
              fill={isPeak ? C.violet : C.cyan}
              opacity={isPeak ? 1 : 0.85}
            />
          );
        })}
      </svg>

      <div className="mt-3 flex justify-between">
        {labelIndices.map((index) => (
          <span key={index} className="font-mono text-[10px] text-ink-faint">
            {bands[index].wavelengthNm}NM
          </span>
        ))}
      </div>
    </div>
  );
}

// ---------------------------------------------------------------------------
// Reflectance curves
// ---------------------------------------------------------------------------

export interface CurveSeries {
  label: string;
  points: number[];
  color: string;
  dashed?: boolean;
}

/**
 * Palette for callers that build their own `CurveSeries`. A hook, not a
 * constant, because the values differ per theme.
 */
export function useCurveColors() {
  const C = useThemeColors();
  return { CYAN: C.cyan, VIOLET: C.violet, ALERT: C.alert, OK: C.ok, FAINT: C.faint };
}

export function ReflectanceCurveChart({
  series,
  height = 180,
}: {
  series: CurveSeries[];
  height?: number;
}) {
  const C = useThemeColors();

  if (series.length === 0) return <EmptyState>No curves</EmptyState>;

  const toPath = (points: number[]) =>
    points
      .map((value, index) => {
        const x = (index / Math.max(1, points.length - 1)) * 100;
        const y = height * (1 - Math.min(1, Math.max(0, value)));
        return `${index === 0 ? 'M' : 'L'}${x.toFixed(2)},${y.toFixed(2)}`;
      })
      .join(' ');

  return (
    <div>
      <svg
        viewBox={`0 0 100 ${height}`}
        preserveAspectRatio="none"
        className="w-full"
        style={{ height }}
        role="img"
        aria-label={`Reflectance curves for ${series.map((s) => s.label).join(', ')}`}
      >
        {[1, 2, 3].map((i) => (
          <line
            key={`h${i}`}
            x1={0}
            x2={100}
            y1={(height * i) / 4}
            y2={(height * i) / 4}
            stroke={C.grid}
            strokeWidth={1}
            vectorEffect="non-scaling-stroke"
          />
        ))}
        {[1, 2, 3].map((i) => (
          <line
            key={`v${i}`}
            x1={(100 * i) / 4}
            x2={(100 * i) / 4}
            y1={0}
            y2={height}
            stroke={C.grid}
            strokeWidth={1}
            vectorEffect="non-scaling-stroke"
          />
        ))}

        {series.map((curve) => (
          <path
            key={curve.label}
            d={toPath(curve.points)}
            fill="none"
            stroke={curve.color}
            strokeWidth={2.5}
            strokeLinecap="round"
            strokeLinejoin="round"
            strokeDasharray={curve.dashed ? '6 5' : undefined}
            vectorEffect="non-scaling-stroke"
          />
        ))}
      </svg>

      <div className="mt-4 flex flex-wrap gap-4">
        {series.map((curve) => (
          <span key={curve.label} className="flex items-center gap-2 text-xs text-ink-soft">
            <span
              className="h-2 w-2 rounded-full"
              style={{ backgroundColor: curve.color }}
              aria-hidden
            />
            {curve.label}
          </span>
        ))}
      </div>
    </div>
  );
}

// ---------------------------------------------------------------------------
// Trend
// ---------------------------------------------------------------------------

/** Smoothed trend with a gradient fill — the "confidence over time" card. */
export function TrendChart({ values, height = 150 }: { values: number[]; height?: number }) {
  const gradientId = useId();
  const C = useThemeColors();
  if (values.length < 2) return <EmptyState>Not enough samples to plot a trend</EmptyState>;

  const min = Math.min(...values);
  const max = Math.max(...values);
  const range = Math.max(0.0001, max - min);

  const pointAt = (index: number) => ({
    x: (index / (values.length - 1)) * 100,
    y: height * (1 - (values[index] - min) / range) * 0.82 + height * 0.09,
  });

  // Quadratic smoothing between midpoints avoids the overshoot naive cubic
  // interpolation produces on noisy series.
  let line = `M${pointAt(0).x},${pointAt(0).y}`;
  for (let i = 1; i < values.length; i++) {
    const previous = pointAt(i - 1);
    const current = pointAt(i);
    const midX = (previous.x + current.x) / 2;
    line += ` Q${previous.x},${previous.y} ${midX},${(previous.y + current.y) / 2}`;
    line += ` Q${current.x},${current.y} ${current.x},${current.y}`;
  }

  const fill = `${line} L100,${height} L0,${height} Z`;

  return (
    <svg
      viewBox={`0 0 100 ${height}`}
      preserveAspectRatio="none"
      className="w-full"
      style={{ height }}
      role="img"
      aria-label={`Trend of ${values.length} samples, from ${min.toFixed(2)} to ${max.toFixed(2)}`}
    >
      <defs>
        <linearGradient id={gradientId} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stopColor={C.cyan} stopOpacity={0.22} />
          <stop offset="100%" stopColor={C.cyan} stopOpacity={0} />
        </linearGradient>
      </defs>

      {[1, 2, 3].map((i) => (
        <line
          key={i}
          x1={0}
          x2={100}
          y1={(height * i) / 4}
          y2={(height * i) / 4}
          stroke={C.grid}
          strokeWidth={1}
          vectorEffect="non-scaling-stroke"
        />
      ))}

      <path d={fill} fill={`url(#${gradientId})`} />
      <path
        d={line}
        fill="none"
        stroke={C.cyan}
        strokeWidth={3}
        strokeLinecap="round"
        vectorEffect="non-scaling-stroke"
      />
    </svg>
  );
}

// ---------------------------------------------------------------------------
// Gauges and loaders
// ---------------------------------------------------------------------------

/**
 * Circular gauge — "Confidence Index", "Core Engine Load".
 * Sweeps from 12 o'clock so the reading is intuitive without a scale.
 */
export function RingGauge({
  value,
  size = 190,
  stroke = 12,
  color,
  children,
}: {
  value: number;
  size?: number;
  stroke?: number;
  color?: string;
  children?: ReactNode;
}) {
  const C = useThemeColors();
  const arc = color ?? C.cyan;
  const clamped = Math.min(1, Math.max(0, value));
  const radius = (size - stroke * 2) / 2;
  const circumference = 2 * Math.PI * radius;
  const center = size / 2;

  return (
    <div className="relative" style={{ width: size, height: size }}>
      <svg
        width={size}
        height={size}
        className="-rotate-90"
        role="img"
        aria-label={`${(clamped * 100).toFixed(1)} percent`}
      >
        <circle
          cx={center}
          cy={center}
          r={radius}
          fill="none"
          stroke={C.track}
          strokeWidth={stroke}
        />
        {/* Wide soft pass underneath produces the neon bloom without a filter. */}
        <circle
          cx={center}
          cy={center}
          r={radius}
          fill="none"
          stroke={arc}
          strokeOpacity={0.22}
          strokeWidth={stroke * 2.1}
          strokeLinecap="round"
          strokeDasharray={circumference}
          strokeDashoffset={circumference * (1 - clamped)}
          className="transition-[stroke-dashoffset] duration-1000"
        />
        <circle
          cx={center}
          cy={center}
          r={radius}
          fill="none"
          stroke={arc}
          strokeWidth={stroke}
          strokeLinecap="round"
          strokeDasharray={circumference}
          strokeDashoffset={circumference * (1 - clamped)}
          className="transition-[stroke-dashoffset] duration-1000"
        />
      </svg>
      <div className="absolute inset-0 flex flex-col items-center justify-center text-center">
        {children}
      </div>
    </div>
  );
}

/**
 * Concentric counter-rotating rings behind the processing percentage. Two rings
 * at different speeds reads as "working" far better than a plain spinner; the
 * innermost ring shows real progress rather than spinning.
 */
export function OrbitalLoader({
  progress,
  size = 230,
  children,
}: {
  progress: number;
  size?: number;
  children?: ReactNode;
}) {
  const C = useThemeColors();
  const clamped = Math.min(1, Math.max(0, progress));
  const inner = size * 0.52;
  const radius = inner / 2 - 3;
  const circumference = 2 * Math.PI * radius;

  return (
    <div className="relative" style={{ width: size, height: size }}>
      <div
        className="absolute inset-0 animate-spin-slow rounded-full border-[3px] border-transparent"
        style={{ borderTopColor: C.violet, borderRightColor: `${C.violet}59` }}
        aria-hidden
      />
      <div
        className="absolute animate-spin-reverse rounded-full border-[3px] border-transparent"
        style={{
          inset: size * 0.11,
          borderTopColor: C.cyan,
          borderLeftColor: `${C.cyan}66`,
        }}
        aria-hidden
      />

      <svg
        className="absolute -rotate-90"
        style={{ inset: (size - inner) / 2, width: inner, height: inner }}
        width={inner}
        height={inner}
        role="img"
        aria-label={`Analysis ${(clamped * 100).toFixed(0)} percent complete`}
      >
        <circle
          cx={inner / 2}
          cy={inner / 2}
          r={radius}
          fill="none"
          stroke={C.cyan}
          strokeOpacity={0.2}
          strokeWidth={2}
        />
        <circle
          cx={inner / 2}
          cy={inner / 2}
          r={radius}
          fill="none"
          stroke={C.cyan}
          strokeWidth={3}
          strokeLinecap="round"
          strokeDasharray={circumference}
          strokeDashoffset={circumference * (1 - clamped)}
          className="transition-[stroke-dashoffset] duration-500"
        />
      </svg>

      <div className="absolute inset-0 flex flex-col items-center justify-center text-center">
        {children}
      </div>
    </div>
  );
}

/**
 * ECG-style trace for the stability panel. Purely a status indicator: it shows
 * the link is live, and is not plotted from measured samples.
 */
export function TelemetryWaveform({ height = 90 }: { height?: number }) {
  const C = useThemeColors();
  const mid = height / 2;
  const spikes = [0.9, 0.45, 1, 0.3];

  let path = `M0,${mid}`;
  const steps = 160;
  for (let i = 1; i <= steps; i++) {
    const t = i / steps;
    let y = mid + Math.sin(t * 14) * 1.6;
    spikes.forEach((amplitude, index) => {
      const center = (index + 1) / (spikes.length + 1);
      const distance = Math.abs(t - center);
      if (distance < 0.02) {
        y -= amplitude * mid * 0.8 * (1 - distance / 0.02) * Math.cos(distance * 120);
      }
    });
    path += ` L${(t * 100).toFixed(2)},${y.toFixed(2)}`;
  }

  return (
    <svg
      viewBox={`0 0 100 ${height}`}
      preserveAspectRatio="none"
      className="w-full"
      style={{ height }}
      aria-hidden
    >
      <path
        d={path}
        fill="none"
        stroke={C.cyan}
        strokeOpacity={0.25}
        strokeWidth={6}
        strokeLinecap="round"
        vectorEffect="non-scaling-stroke"
      />
      <path
        d={path}
        fill="none"
        stroke={C.cyan}
        strokeWidth={2}
        strokeLinecap="round"
        vectorEffect="non-scaling-stroke"
      />
    </svg>
  );
}

/**
 * Segmented step indicator. The active segment widens as well as changing
 * colour, so progress is legible without relying on hue.
 */
export function StepIndicator({
  count,
  activeIndex,
  onSelect,
}: {
  count: number;
  activeIndex: number;
  onSelect?: (index: number) => void;
}) {
  return (
    <div className="flex items-center gap-2">
      {Array.from({ length: count }).map((_, index) => {
        const active = index === activeIndex;
        const className = `h-2 rounded-full transition-all duration-300 ${
          active ? 'w-8 bg-cyan' : 'w-2 bg-surface-raised'
        }`;
        return onSelect ? (
          <button
            key={index}
            type="button"
            aria-label={`Go to step ${index + 1}`}
            aria-current={active}
            onClick={() => onSelect(index)}
            className={className}
          />
        ) : (
          <span key={index} className={className} aria-hidden />
        );
      })}
    </div>
  );
}
