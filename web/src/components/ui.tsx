'use client';

import { useEffect, useId, useRef, useState, type ReactNode } from 'react';

/**
 * Shared surfaces and controls.
 *
 * These mirror the Android app's `ui/components/` package so the two clients
 * read as one product: same radii, same hairline borders, same accent spine
 * encoding severity.
 */

type Accent = 'cyan' | 'violet' | 'alert' | 'warn' | 'ok' | 'faint';

const ACCENT_TEXT: Record<Accent, string> = {
  cyan: 'text-cyan',
  violet: 'text-violet',
  alert: 'text-alert',
  warn: 'text-warn',
  ok: 'text-ok',
  faint: 'text-ink-faint',
};

const ACCENT_BG: Record<Accent, string> = {
  cyan: 'bg-cyan',
  violet: 'bg-violet',
  alert: 'bg-alert',
  warn: 'bg-warn',
  ok: 'bg-ok',
  faint: 'bg-ink-faint',
};

const ACCENT_TINT: Record<Accent, string> = {
  cyan: 'bg-cyan/10',
  violet: 'bg-violet/10',
  alert: 'bg-alert/10',
  warn: 'bg-warn/10',
  ok: 'bg-ok/10',
  faint: 'bg-ink-faint/10',
};

const ACCENT_BORDER: Record<Accent, string> = {
  cyan: 'border-cyan/40',
  violet: 'border-violet/40',
  alert: 'border-alert/40',
  warn: 'border-warn/40',
  ok: 'border-ok/40',
  faint: 'border-edge',
};

export { ACCENT_TEXT, ACCENT_BG, ACCENT_TINT, ACCENT_BORDER };
export type { Accent };

// ---------------------------------------------------------------------------
// Surfaces
// ---------------------------------------------------------------------------

/** The workhorse container: raised dark panel with a hairline border. */
export function Card({
  children,
  className = '',
  onClick,
  accent,
}: {
  children: ReactNode;
  className?: string;
  onClick?: () => void;
  accent?: Accent;
}) {
  const interactive = onClick
    ? 'cursor-pointer transition-colors hover:border-cyan/40 text-left w-full'
    : '';
  const Tag = onClick ? 'button' : 'div';

  return (
    <Tag
      onClick={onClick}
      className={`rounded-2xl border bg-surface p-5 ${
        accent ? ACCENT_BORDER[accent] : 'border-edge'
      } ${interactive} ${className}`}
    >
      {children}
    </Tag>
  );
}

/**
 * Card with a coloured spine down its left edge — the pattern that encodes
 * severity at a glance (cyan nominal, salmon alert, violet model activity).
 */
export function SpineCard({
  accent,
  children,
  className = '',
  onClick,
}: {
  accent: Accent;
  children: ReactNode;
  className?: string;
  onClick?: () => void;
}) {
  const Tag = onClick ? 'button' : 'div';
  return (
    <Tag
      onClick={onClick}
      className={`flex overflow-hidden rounded-2xl border border-edge-soft bg-surface ${
        onClick ? 'w-full cursor-pointer text-left transition-colors hover:border-edge' : ''
      } ${className}`}
    >
      <span className={`w-[3px] shrink-0 ${ACCENT_BG[accent]}`} aria-hidden />
      <div className="min-w-0 flex-1 p-5">{children}</div>
    </Tag>
  );
}

/** Hero panel — one per view, or it stops reading as emphasis. */
export function Panel({ children, className = '' }: { children: ReactNode; className?: string }) {
  return (
    <div className={`rounded-2xl border border-edge bg-panel-wash p-6 ${className}`}>
      {children}
    </div>
  );
}

export function Eyebrow({
  children,
  accent = 'faint',
  className = '',
}: {
  children: ReactNode;
  accent?: Accent;
  className?: string;
}) {
  return <p className={`label-eyebrow ${ACCENT_TEXT[accent]} ${className}`}>{children}</p>;
}

/** Monospace status chip: `SECURE-RSA`, `250ms LATENCY`, `L2-PROCESSED`. */
export function Chip({
  children,
  accent = 'faint',
  filled = false,
}: {
  children: ReactNode;
  accent?: Accent;
  filled?: boolean;
}) {
  return (
    <span
      className={`inline-flex items-center rounded-md border px-2 py-1 font-mono text-[10px] uppercase tracking-wider ${
        ACCENT_BORDER[accent]
      } ${filled ? ACCENT_TINT[accent] : ''} ${ACCENT_TEXT[accent]}`}
    >
      {children}
    </span>
  );
}

/** The pulsing "live" dot — the only motion on most views, so it means something. */
export function PulseDot({ accent = 'cyan' }: { accent?: Accent }) {
  return (
    <span
      className={`inline-block h-2 w-2 shrink-0 rounded-full ${ACCENT_BG[accent]} animate-pulse-dot`}
      aria-hidden
    />
  );
}

export function Divider({ className = '' }: { className?: string }) {
  return <hr className={`border-0 border-t border-edge-soft ${className}`} />;
}

// ---------------------------------------------------------------------------
// Metrics
// ---------------------------------------------------------------------------

export function MetricTile({
  label,
  value,
  caption,
  accent = 'cyan',
  icon,
  className = '',
}: {
  label: string;
  value: ReactNode;
  caption?: string;
  accent?: Accent;
  icon?: ReactNode;
  className?: string;
}) {
  return (
    <Card className={className}>
      {icon ? (
        <div
          className={`mb-4 flex h-9 w-9 items-center justify-center rounded-xl ${ACCENT_TINT[accent]} ${ACCENT_TEXT[accent]}`}
        >
          {icon}
        </div>
      ) : null}
      <Eyebrow>{label}</Eyebrow>
      <p className={`mt-2 text-3xl font-bold tracking-tight ${ACCENT_TEXT[accent]}`}>{value}</p>
      {caption ? <p className="mt-2 text-xs text-ink-faint">{caption}</p> : null}
    </Card>
  );
}

/** Thin progress bar used in pipelines and abundance readouts. */
export function Meter({
  value,
  accent = 'cyan',
  className = '',
}: {
  value: number;
  accent?: Accent;
  className?: string;
}) {
  const pct = Math.min(100, Math.max(0, value * 100));
  return (
    <div
      className={`h-1.5 w-full overflow-hidden rounded-full bg-surface-raised ${className}`}
      role="progressbar"
      aria-valuenow={Math.round(pct)}
      aria-valuemin={0}
      aria-valuemax={100}
    >
      <div
        className={`h-full rounded-full transition-[width] duration-700 ${ACCENT_BG[accent]}`}
        style={{ width: `${pct}%` }}
      />
    </div>
  );
}

export function LabeledBar({
  label,
  value,
  valueLabel,
  accent = 'cyan',
}: {
  label: string;
  value: number;
  valueLabel: string;
  accent?: Accent;
}) {
  return (
    <div>
      <div className="flex items-center justify-between">
        <span className="label-eyebrow text-ink-soft">{label}</span>
        <span className={`readout ${ACCENT_TEXT[accent]}`}>{valueLabel}</span>
      </div>
      <Meter value={value} accent={accent} className="mt-2" />
    </div>
  );
}

// ---------------------------------------------------------------------------
// Controls
// ---------------------------------------------------------------------------

/** Primary call to action. At most one per view. */
export function Button({
  children,
  onClick,
  type = 'button',
  disabled = false,
  loading = false,
  gradient = false,
  className = '',
}: {
  children: ReactNode;
  onClick?: () => void;
  type?: 'button' | 'submit';
  disabled?: boolean;
  loading?: boolean;
  gradient?: boolean;
  className?: string;
}) {
  const inert = disabled || loading;
  return (
    <button
      type={type}
      onClick={onClick}
      disabled={inert}
      className={`inline-flex h-12 items-center justify-center gap-3 rounded-full px-7 text-sm font-bold uppercase tracking-[0.12em] transition-all ${
        inert
          ? 'cursor-not-allowed bg-surface-raised text-ink-faint'
          : `${gradient ? 'bg-accent-sweep' : 'bg-cyan'} text-ink-onAccent shadow-glow hover:brightness-110 active:scale-[0.99]`
      } ${className}`}
    >
      {loading ? (
        <span
          className="h-4 w-4 animate-spin rounded-full border-2 border-ink-onAccent/30 border-t-ink-onAccent"
          aria-hidden
        />
      ) : null}
      {children}
    </button>
  );
}

/** Secondary action: outlined, quieter. */
export function GhostButton({
  children,
  onClick,
  accent = 'faint',
  className = '',
  type = 'button',
  disabled = false,
}: {
  children: ReactNode;
  onClick?: () => void;
  accent?: Accent;
  className?: string;
  type?: 'button' | 'submit';
  disabled?: boolean;
}) {
  return (
    <button
      type={type}
      onClick={onClick}
      disabled={disabled}
      className={`inline-flex h-11 items-center justify-center gap-2 rounded-full border px-5 text-xs font-semibold uppercase tracking-[0.14em] transition-colors ${
        ACCENT_BORDER[accent]
      } ${
        disabled
          ? 'cursor-not-allowed text-ink-faint opacity-50'
          : `${ACCENT_TEXT[accent]} hover:bg-ink/[0.05]`
      } ${className}`}
    >
      {children}
    </button>
  );
}

/**
 * Google's multicolour mark. Kept as literal brand hex rather than theme tokens —
 * Google's terms require the logo unaltered, so it does not follow our accents.
 */
export function GoogleMark({ className = 'h-5 w-5' }: { className?: string }) {
  return (
    <svg className={className} viewBox="0 0 48 48" aria-hidden focusable="false">
      <path
        fill="#4285F4"
        d="M45.12 24.5c0-1.56-.14-3.06-.4-4.5H24v8.51h11.84c-.51 2.75-2.06 5.08-4.39 6.64v5.52h7.11c4.16-3.83 6.56-9.47 6.56-16.17z"
      />
      <path
        fill="#34A853"
        d="M24 46c5.94 0 10.92-1.97 14.56-5.33l-7.11-5.52c-1.97 1.32-4.49 2.1-7.45 2.1-5.73 0-10.58-3.87-12.31-9.07H4.34v5.7C7.96 41.07 15.4 46 24 46z"
      />
      <path
        fill="#FBBC05"
        d="M11.69 28.18c-.44-1.32-.69-2.73-.69-4.18s.25-2.86.69-4.18v-5.7H4.34A21.99 21.99 0 0 0 2 24c0 3.55.85 6.91 2.34 9.88l7.35-5.7z"
      />
      <path
        fill="#EA4335"
        d="M24 10.75c3.23 0 6.13 1.11 8.41 3.29l6.31-6.31C34.91 4.18 29.93 2 24 2 15.4 2 7.96 6.93 4.34 14.12l7.35 5.7c1.73-5.2 6.58-9.07 12.31-9.07z"
      />
    </svg>
  );
}

/**
 * Federated sign-in button. Deliberately not the cyan primary — the form's own
 * submit stays the primary action, and a white pill is what users are trained to
 * recognise as "sign in with Google".
 */
export function GoogleButton({
  onClick,
  loading = false,
  disabled = false,
  label = 'Continue with Google',
  className = '',
}: {
  onClick: () => void;
  loading?: boolean;
  disabled?: boolean;
  label?: string;
  className?: string;
}) {
  const inert = disabled || loading;
  return (
    <button
      type="button"
      onClick={onClick}
      disabled={inert}
      className={`inline-flex h-12 w-full items-center justify-center gap-3 rounded-full border border-edge bg-white px-6 text-sm font-semibold text-[#1f1f1f] transition-all ${
        inert ? 'cursor-not-allowed opacity-50' : 'hover:brightness-95 active:scale-[0.99]'
      } ${className}`}
    >
      {loading ? (
        <span
          className="h-4 w-4 animate-spin rounded-full border-2 border-[#1f1f1f]/25 border-t-[#1f1f1f]"
          aria-hidden
        />
      ) : (
        <GoogleMark />
      )}
      {label}
    </button>
  );
}

/** Horizontal rule with a label in the gap — "or" between two auth paths. */
export function DividerLabel({ children, className = '' }: { children: ReactNode; className?: string }) {
  return (
    <div className={`flex items-center gap-4 ${className}`}>
      <span className="h-px flex-1 bg-edge-soft" aria-hidden />
      <span className="label-eyebrow text-ink-faint">{children}</span>
      <span className="h-px flex-1 bg-edge-soft" aria-hidden />
    </div>
  );
}

/**
 * Text input styled as a terminal field.
 *
 * A `type="password"` field gets a reveal toggle for free. Access keys here are
 * long and typed on field hardware, often one-handed — refusing to show what
 * was typed buys no security (the value is already in the DOM) and costs a
 * failed sign-in. The toggle never changes the value, only how it is rendered,
 * and it resets to hidden whenever the field is disabled.
 */
export function Field({
  label,
  value,
  onChange,
  type = 'text',
  placeholder,
  autoComplete,
  error,
  disabled = false,
}: {
  label: string;
  value: string;
  onChange: (value: string) => void;
  type?: string;
  placeholder?: string;
  autoComplete?: string;
  error?: string | null;
  disabled?: boolean;
}) {
  const id = `field-${label.replace(/\s+/g, '-').toLowerCase()}`;
  const [revealed, setRevealed] = useState(false);

  const isPassword = type === 'password';
  const shown = isPassword && revealed && !disabled;
  const inputType = isPassword ? (shown ? 'text' : 'password') : type;

  return (
    <div>
      <label htmlFor={id} className={`label-eyebrow ${error ? 'text-alert' : 'text-ink-soft'}`}>
        {label}
      </label>

      <div className="relative mt-2">
        <input
          id={id}
          type={inputType}
          value={value}
          disabled={disabled}
          autoComplete={autoComplete}
          placeholder={placeholder}
          onChange={(event) => onChange(event.target.value)}
          aria-invalid={!!error}
          className={`w-full rounded-xl border bg-surface-sunken py-3 pl-4 font-mono text-sm text-ink placeholder:text-ink-faint transition-colors focus:border-cyan disabled:opacity-60 ${
            isPassword ? 'pr-12' : 'pr-4'
          } ${error ? 'border-alert' : 'border-edge'}`}
        />

        {isPassword ? (
          <button
            type="button"
            onClick={() => setRevealed((current) => !current)}
            disabled={disabled}
            aria-label={shown ? 'Hide password' : 'Show password'}
            aria-pressed={shown}
            // Not in the tab order: it sits between the key field and the submit
            // button, and a Tab that lands here instead of on "sign in" is a
            // worse trade than a mouse-only affordance.
            tabIndex={-1}
            className="absolute inset-y-0 right-0 flex w-12 items-center justify-center rounded-r-xl text-ink-faint transition-colors hover:text-cyan disabled:opacity-40"
          >
            {shown ? <EyeOffIcon className="h-[18px] w-[18px]" /> : <EyeIcon className="h-[18px] w-[18px]" />}
          </button>
        ) : null}
      </div>

      {error ? <p className="mt-2 text-xs text-alert">{error}</p> : null}
    </div>
  );
}

/** Open eye — the field is hidden, clicking reveals it. */
function EyeIcon({ className }: { className?: string }) {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" className={className} aria-hidden>
      <path d="M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12Z" strokeLinejoin="round" />
      <circle cx="12" cy="12" r="3.2" />
    </svg>
  );
}

/** Struck-through eye — the field is visible, clicking hides it. */
function EyeOffIcon({ className }: { className?: string }) {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" className={className} aria-hidden>
      <path
        d="M9.9 5.8A8.9 8.9 0 0 1 12 5.5c6 0 9.5 6.5 9.5 6.5a17 17 0 0 1-3.3 4M6.4 7.7A16.6 16.6 0 0 0 2.5 12S6 18.5 12 18.5c1.5 0 2.8-.4 4-1"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path d="M9.8 9.9a3.2 3.2 0 0 0 4.4 4.4M3.5 3.5l17 17" strokeLinecap="round" />
    </svg>
  );
}

/** Labelled switch row: icon tile, title, subtitle, toggle. */
export function ToggleRow({
  title,
  subtitle,
  checked,
  onChange,
  accent = 'cyan',
  icon,
  disabled = false,
}: {
  title: string;
  subtitle: string;
  checked: boolean;
  onChange: (checked: boolean) => void;
  accent?: Accent;
  icon?: ReactNode;
  disabled?: boolean;
}) {
  return (
    <SpineCard accent={checked && !disabled ? accent : 'faint'} className="w-full">
      <div className="flex items-center gap-4">
        {icon ? (
          <div
            className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-xl ${
              checked ? ACCENT_TINT[accent] : 'bg-surface-raised'
            } ${checked ? ACCENT_TEXT[accent] : 'text-ink-faint'}`}
          >
            {icon}
          </div>
        ) : null}

        <div className="min-w-0 flex-1">
          <p className="text-sm font-medium text-ink">{title}</p>
          <p className="mt-1 text-xs text-ink-faint">{subtitle}</p>
        </div>

        <button
          type="button"
          role="switch"
          aria-checked={checked}
          aria-label={title}
          disabled={disabled}
          onClick={() => onChange(!checked)}
          className={`relative h-6 w-11 shrink-0 rounded-full border transition-colors ${
            checked ? `${ACCENT_BG[accent]} ${ACCENT_BORDER[accent]}` : 'border-edge bg-surface-raised'
          } ${disabled ? 'cursor-not-allowed opacity-50' : ''}`}
        >
          {/* The knob stays white in both themes; the drop shadow is what keeps
              it visible on the light theme's pale "off" track. */}
          <span
            className={`absolute top-0.5 h-4 w-4 rounded-full bg-white shadow-[0_1px_2px_rgba(0,0,0,0.35)] transition-transform ${
              checked ? 'translate-x-[22px]' : 'translate-x-1'
            }`}
          />
        </button>
      </div>
    </SpineCard>
  );
}

/** Multi-line input, styled to match `Field`. */
export function TextArea({
  label,
  value,
  onChange,
  placeholder,
  rows = 5,
  maxLength,
  error,
  disabled = false,
}: {
  label: string;
  value: string;
  onChange: (value: string) => void;
  placeholder?: string;
  rows?: number;
  maxLength?: number;
  error?: string | null;
  disabled?: boolean;
}) {
  const id = `area-${label.replace(/\s+/g, '-').toLowerCase()}`;
  return (
    <div>
      <div className="flex items-baseline justify-between gap-3">
        <label htmlFor={id} className={`label-eyebrow ${error ? 'text-alert' : 'text-ink-soft'}`}>
          {label}
        </label>
        {maxLength ? (
          <span className="readout text-ink-faint">
            {value.length}/{maxLength}
          </span>
        ) : null}
      </div>
      <textarea
        id={id}
        rows={rows}
        value={value}
        disabled={disabled}
        maxLength={maxLength}
        placeholder={placeholder}
        onChange={(event) => onChange(event.target.value)}
        aria-invalid={!!error}
        className={`mt-2 w-full resize-y rounded-xl border bg-surface-sunken px-4 py-3 text-sm leading-relaxed text-ink placeholder:text-ink-faint transition-colors focus:border-cyan disabled:opacity-60 ${
          error ? 'border-alert' : 'border-edge'
        }`}
      />
      {error ? <p className="mt-2 text-xs text-alert">{error}</p> : null}
    </div>
  );
}

// ---------------------------------------------------------------------------
// Overlays
// ---------------------------------------------------------------------------

/**
 * Centred modal dialog.
 *
 * The product avoids dialogs for anything the operator can read on the page —
 * `Notice` exists for that. This is for the deliberate detours: editing your own
 * profile, writing feedback. Escape and a backdrop click both close it, focus
 * moves inside on open, and the page behind is locked so a long form does not
 * scroll two things at once.
 */
export function Modal({
  open,
  onClose,
  title,
  eyebrow,
  children,
  footer,
  width = 'md',
}: {
  open: boolean;
  onClose: () => void;
  title: string;
  eyebrow?: string;
  children: ReactNode;
  footer?: ReactNode;
  width?: 'sm' | 'md' | 'lg';
}) {
  const panel = useRef<HTMLDivElement>(null);
  const titleId = useId();

  useEffect(() => {
    if (!open) return;

    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') onClose();
    };
    document.addEventListener('keydown', onKeyDown);

    const previous = document.body.style.overflow;
    document.body.style.overflow = 'hidden';

    // Move focus in, so the next Tab lands inside the dialog rather than on the
    // page behind it.
    const focusable = panel.current?.querySelector<HTMLElement>(
      'input, textarea, select, button, [href], [tabindex]:not([tabindex="-1"])',
    );
    focusable?.focus();

    return () => {
      document.removeEventListener('keydown', onKeyDown);
      document.body.style.overflow = previous;
    };
  }, [open, onClose]);

  if (!open) return null;

  const max = width === 'sm' ? 'max-w-md' : width === 'lg' ? 'max-w-3xl' : 'max-w-xl';

  return (
    <div
      className="fixed inset-0 z-50 flex items-end justify-center overflow-y-auto bg-abyss/80 p-0 backdrop-blur-sm sm:items-center sm:p-6"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget) onClose();
      }}
    >
      <div
        ref={panel}
        role="dialog"
        aria-modal="true"
        aria-labelledby={titleId}
        className={`w-full ${max} rounded-t-2xl border border-edge bg-surface shadow-2xl sm:rounded-2xl`}
      >
        <header className="flex items-start justify-between gap-4 border-b border-edge-soft px-6 py-5">
          <div className="min-w-0">
            {eyebrow ? <p className="label-eyebrow text-cyan">{eyebrow}</p> : null}
            <h2 id={titleId} className="mt-1 text-lg font-bold tracking-tight text-ink">
              {title}
            </h2>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close dialog"
            className="-mr-2 -mt-1 flex h-9 w-9 shrink-0 items-center justify-center rounded-full text-ink-faint transition-colors hover:bg-ink/[0.06] hover:text-ink"
          >
            <svg viewBox="0 0 24 24" className="h-4 w-4" fill="none" stroke="currentColor" strokeWidth="2" aria-hidden>
              <path d="M6 6l12 12M18 6L6 18" strokeLinecap="round" />
            </svg>
          </button>
        </header>

        <div className="max-h-[70vh] overflow-y-auto px-6 py-5">{children}</div>

        {footer ? (
          <footer className="flex flex-wrap justify-end gap-3 border-t border-edge-soft px-6 py-4">
            {footer}
          </footer>
        ) : null}
      </div>
    </div>
  );
}

/** Pill filter used by History. */
export function FilterPill({
  children,
  selected,
  onClick,
}: {
  children: ReactNode;
  selected: boolean;
  onClick: () => void;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      aria-pressed={selected}
      className={`rounded-full border px-5 py-2.5 text-sm transition-colors ${
        selected
          ? 'border-cyan bg-cyan/10 text-cyan'
          : 'border-edge bg-surface text-ink-soft hover:border-edge'
      }`}
    >
      {children}
    </button>
  );
}

/** Notice strip — never a dialog; the operator is often mid-task. */
export function Notice({
  children,
  accent = 'warn',
  className = '',
}: {
  children: ReactNode;
  accent?: Accent;
  className?: string;
}) {
  return (
    <div
      role="status"
      className={`flex items-start gap-3 rounded-xl border px-4 py-3 text-xs ${ACCENT_BORDER[accent]} ${ACCENT_TINT[accent]} ${ACCENT_TEXT[accent]} ${className}`}
    >
      {children}
    </div>
  );
}

export function EmptyState({ children }: { children: ReactNode }) {
  return (
    <div className="flex min-h-[120px] items-center justify-center rounded-xl bg-surface-sunken px-6 py-8 text-center readout text-ink-faint">
      {children}
    </div>
  );
}
