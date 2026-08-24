'use client';

import { useCallback, useRef, useState, type ReactNode } from 'react';
import type { Detection } from '@/lib/types';
import { boxHeight, boxWidth } from '@/lib/types';
import { useThemeColors } from '@/state/ThemeProvider';

/**
 * Scan imagery: bounding-box overlay, before/after wipe, and the reticle frame.
 */

/**
 * Confidence drives hue: salmon for strong hits, cyan solid, amber marginal.
 *
 * These stay bright in both themes, deliberately. A box is drawn over arbitrary
 * imagery, not over an app surface — what it has to survive is the photograph
 * behind it, and a saturated stroke is the readable choice on a dark frame and
 * a blown-out one alike.
 */
function accentFor(confidence: number): string {
  if (confidence >= 0.85) return '#F87171';
  if (confidence >= 0.6) return '#22E6FF';
  return '#FBBF24';
}

/**
 * Draws detection boxes over an image.
 *
 * Boxes are in normalised coordinates, so this is resolution-independent: the
 * same record renders correctly in a 90px thumbnail and a full-width inspector.
 */
export function DetectionOverlay({
  src,
  detections,
  showLabels = true,
  className = '',
}: {
  src: string;
  detections: Detection[];
  showLabels?: boolean;
  className?: string;
}) {
  return (
    <div className={`relative overflow-hidden ${className}`}>
      {/* eslint-disable-next-line @next/next/no-img-element -- data: URLs from
          in-browser canvas work; next/image would need a loader for them. */}
      <img src={src} alt="Hyperspectral scan" className="h-full w-full object-cover" />

      <svg
        viewBox="0 0 100 100"
        preserveAspectRatio="none"
        className="pointer-events-none absolute inset-0 h-full w-full"
        aria-hidden
      >
        {detections.map((detection, index) => {
          const accent = accentFor(detection.confidence);
          const x = detection.box.left * 100;
          const y = detection.box.top * 100;
          const w = boxWidth(detection.box) * 100;
          const h = boxHeight(detection.box) * 100;
          const tick = Math.min(w, h) * 0.22;

          return (
            <g key={`${detection.label}-${index}`}>
              {/* Soft halo, then the crisp box: cheap neon without a blur pass. */}
              <rect
                x={x}
                y={y}
                width={w}
                height={h}
                fill="none"
                stroke={accent}
                strokeOpacity={0.18}
                strokeWidth={6}
                vectorEffect="non-scaling-stroke"
              />
              <rect
                x={x}
                y={y}
                width={w}
                height={h}
                fill="none"
                stroke={accent}
                strokeWidth={2}
                vectorEffect="non-scaling-stroke"
              />
              {/* Corner ticks read as a targeting reticle rather than a plain box. */}
              <path
                d={`M${x},${y + tick} L${x},${y} L${x + tick},${y}
                    M${x + w - tick},${y} L${x + w},${y} L${x + w},${y + tick}
                    M${x},${y + h - tick} L${x},${y + h} L${x + tick},${y + h}
                    M${x + w - tick},${y + h} L${x + w},${y + h} L${x + w},${y + h - tick}`}
                fill="none"
                stroke={accent}
                strokeWidth={3}
                strokeLinecap="round"
                vectorEffect="non-scaling-stroke"
              />
            </g>
          );
        })}
      </svg>

      {showLabels ? (
        <div className="pointer-events-none absolute inset-0">
          {detections.map((detection, index) => (
            <span
              key={`label-${detection.label}-${index}`}
              className="absolute -translate-y-full whitespace-nowrap px-1.5 py-0.5 font-mono text-[9px] font-bold uppercase text-ink-onAccent"
              style={{
                left: `${detection.box.left * 100}%`,
                top: `${detection.box.top * 100}%`,
                backgroundColor: accentFor(detection.confidence),
              }}
            >
              {detection.label.replace(/_/g, ' ')} {(detection.confidence * 100).toFixed(0)}%
            </span>
          ))}
        </div>
      ) : null}
    </div>
  );
}

/**
 * Draggable before/after wipe between the raw scan and its heatmap overlay.
 *
 * A wipe rather than a fade: seeing both at the same position is the only way to
 * judge whether a hot region actually lines up with a physical feature.
 */
export function CompareSlider({
  originalSrc,
  overlaySrc,
  leftLabel = 'ORIGINAL SCAN',
  rightLabel = 'ANOMALY HEATMAP',
  className = '',
}: {
  originalSrc: string;
  overlaySrc: string;
  leftLabel?: string;
  rightLabel?: string;
  className?: string;
}) {
  const [position, setPosition] = useState(50);
  const containerRef = useRef<HTMLDivElement>(null);

  const moveTo = useCallback((clientX: number) => {
    const rect = containerRef.current?.getBoundingClientRect();
    if (!rect || rect.width === 0) return;
    const next = ((clientX - rect.left) / rect.width) * 100;
    setPosition(Math.min(96, Math.max(4, next)));
  }, []);

  const onPointerDown = (event: React.PointerEvent<HTMLDivElement>) => {
    event.currentTarget.setPointerCapture(event.pointerId);
    moveTo(event.clientX);
  };

  const onPointerMove = (event: React.PointerEvent<HTMLDivElement>) => {
    if (event.buttons === 0) return;
    moveTo(event.clientX);
  };

  return (
    <div
      ref={containerRef}
      onPointerDown={onPointerDown}
      onPointerMove={onPointerMove}
      className={`relative touch-none select-none overflow-hidden rounded-2xl border border-edge ${className}`}
    >
      {/* eslint-disable-next-line @next/next/no-img-element */}
      <img src={overlaySrc} alt={rightLabel} className="h-full w-full object-cover" />

      <div
        className="absolute inset-0 overflow-hidden"
        style={{ clipPath: `inset(0 ${100 - position}% 0 0)` }}
      >
        {/* eslint-disable-next-line @next/next/no-img-element */}
        <img src={originalSrc} alt={leftLabel} className="h-full w-full object-cover" />
      </div>

      <div
        className="pointer-events-none absolute inset-y-0 w-0.5 bg-cyan shadow-glow"
        style={{ left: `${position}%` }}
        aria-hidden
      />

      {/* Keyboard-operable handle — dragging alone would exclude keyboard users. */}
      <input
        type="range"
        min={4}
        max={96}
        value={position}
        aria-label="Compare original scan against heatmap overlay"
        onChange={(event) => setPosition(Number(event.target.value))}
        className="absolute inset-x-0 bottom-3 mx-auto w-2/3 cursor-ew-resize accent-cyan"
      />

      <span className="absolute left-3 top-3 rounded-md bg-void/75 px-2 py-1 font-mono text-[9px] tracking-wider text-cyan">
        {leftLabel}
      </span>
      <span className="absolute right-3 top-3 rounded-md bg-void/75 px-2 py-1 font-mono text-[9px] tracking-wider text-cyan">
        {rightLabel}
      </span>
    </div>
  );
}

/**
 * Reticle frame with an optional sweeping scanline, used on live-analysis
 * panels to show the pipeline is actively working on the frame.
 */
export function ScanlineFrame({
  children,
  active = true,
  accent,
  className = '',
}: {
  children: ReactNode;
  active?: boolean;
  accent?: string;
  className?: string;
}) {
  // The reticle sits on an app surface rather than on imagery, so unlike the
  // detection boxes it has to follow the theme.
  const themed = useThemeColors();
  const stroke = accent ?? themed.cyan;

  return (
    <div className={`relative overflow-hidden rounded-2xl bg-void ${className}`}>
      {children}

      <svg
        viewBox="0 0 100 100"
        preserveAspectRatio="none"
        className="pointer-events-none absolute inset-0 h-full w-full"
        aria-hidden
      >
        {[1, 2].map((i) => (
          <g key={i}>
            <line
              x1={(100 * i) / 3}
              x2={(100 * i) / 3}
              y1={0}
              y2={100}
              stroke={stroke}
              strokeOpacity={0.12}
              strokeWidth={1}
              vectorEffect="non-scaling-stroke"
            />
            <line
              x1={0}
              x2={100}
              y1={(100 * i) / 3}
              y2={(100 * i) / 3}
              stroke={stroke}
              strokeOpacity={0.12}
              strokeWidth={1}
              vectorEffect="non-scaling-stroke"
            />
          </g>
        ))}
        <path
          d="M2,12 L2,2 L12,2 M88,2 L98,2 L98,12 M2,88 L2,98 L12,98 M88,98 L98,98 L98,88"
          fill="none"
          stroke={stroke}
          strokeWidth={3}
          strokeLinecap="round"
          vectorEffect="non-scaling-stroke"
        />
      </svg>

      {active ? (
        <div
          className="pointer-events-none absolute inset-x-0 top-0 h-8 animate-scanline"
          style={{
            background: `linear-gradient(180deg, transparent, ${stroke}44, ${stroke})`,
          }}
          aria-hidden
        />
      ) : null}
    </div>
  );
}
