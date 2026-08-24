'use client';

import { MonitorIcon, MoonIcon, SunIcon } from './icons';
import { useTheme } from '@/state/ThemeProvider';
import { THEME_MODES, type ThemeMode } from '@/lib/palette';

/**
 * Theme picker: Dark, Light, or Normal (follow the operating system).
 *
 * Three explicit choices rather than a two-state toggle. A toggle cannot say
 * "match my machine", which is the setting most operators actually want — and
 * it forces a guess about which state the icon represents.
 */

const ICONS: Record<ThemeMode, (props: { className?: string }) => JSX.Element> = {
  dark: MoonIcon,
  light: SunIcon,
  system: MonitorIcon,
};

/** Compact segmented control — for the profile pop-up and other tight rows. */
export function ThemeSwitch({ className = '' }: { className?: string }) {
  const { mode, setMode } = useTheme();

  return (
    <div
      role="radiogroup"
      aria-label="Colour theme"
      className={`flex gap-1 rounded-xl border border-edge bg-surface-sunken p-1 ${className}`}
    >
      {THEME_MODES.map(({ id, label }) => {
        const Icon = ICONS[id];
        const selected = mode === id;
        return (
          <button
            key={id}
            type="button"
            role="radio"
            aria-checked={selected}
            title={label}
            onClick={() => setMode(id)}
            className={`flex flex-1 items-center justify-center gap-1.5 rounded-lg px-2 py-1.5 text-[11px] font-semibold uppercase tracking-wider transition-colors ${
              selected
                ? 'bg-cyan/10 text-cyan'
                : 'text-ink-faint hover:bg-ink/[0.05] hover:text-ink-soft'
            }`}
          >
            <Icon className="h-3.5 w-3.5" />
            {label}
          </button>
        );
      })}
    </div>
  );
}

/**
 * Full-width picker with descriptions — for Settings, where there is room to
 * explain what "Normal" actually follows.
 */
export function ThemeChooser() {
  const { mode, resolved, setMode } = useTheme();

  return (
    <div className="flex flex-col gap-3">
      {THEME_MODES.map(({ id, label, hint }) => {
        const Icon = ICONS[id];
        const selected = mode === id;
        return (
          <button
            key={id}
            type="button"
            aria-pressed={selected}
            onClick={() => setMode(id)}
            className={`flex items-center gap-4 rounded-2xl border p-4 text-left transition-colors ${
              selected ? 'border-cyan bg-cyan/[0.06]' : 'border-edge bg-surface-sunken hover:border-edge'
            }`}
          >
            <span
              className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-xl ${
                selected ? 'bg-cyan/10 text-cyan' : 'bg-surface-raised text-ink-faint'
              }`}
            >
              <Icon className="h-5 w-5" />
            </span>

            <span className="min-w-0 flex-1">
              <span className={`block text-sm font-bold ${selected ? 'text-cyan' : 'text-ink'}`}>
                {label}
                {id === 'system' && selected ? (
                  <span className="ml-2 font-mono text-[10px] font-normal uppercase tracking-wider text-ink-faint">
                    currently {resolved}
                  </span>
                ) : null}
              </span>
              <span className="mt-1 block text-xs leading-relaxed text-ink-soft">{hint}</span>
            </span>
          </button>
        );
      })}
    </div>
  );
}
