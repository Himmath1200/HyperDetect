'use client';

import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from 'react';
import {
  THEME_STORAGE_KEY,
  chartColors,
  type ChartColors,
  type ResolvedTheme,
  type ThemeMode,
} from '@/lib/palette';

/**
 * Theme state: dark, light, or normal (follow the operating system).
 *
 * The provider only ever writes an explicit `dark` or `light` onto
 * `<html data-theme>` — `system` is resolved here rather than in CSS, so every
 * consumer, including the SVG charts that need literal hex, can ask one
 * question and get one answer.
 *
 * A blocking script in the document head has already applied the stored choice
 * before first paint (see `THEME_BOOTSTRAP_SCRIPT`); this provider takes over
 * on hydration and keeps the two in step.
 */

interface ThemeContextValue {
  /** What the operator picked. */
  mode: ThemeMode;
  /** What that resolves to right now. */
  resolved: ResolvedTheme;
  setMode: (mode: ThemeMode) => void;
}

const ThemeContext = createContext<ThemeContextValue | null>(null);

const QUERY = '(prefers-color-scheme: dark)';

function systemTheme(): ResolvedTheme {
  if (typeof window === 'undefined') return 'dark';
  return window.matchMedia(QUERY).matches ? 'dark' : 'light';
}

/**
 * The stored choice, defaulting to dark.
 *
 * Deliberately not `system`: this console is a dark instrument panel, and an
 * operator on a light-themed OS should not have the whole product turn white
 * without ever asking for it. Light and Normal remain one tap away in Settings.
 */
function readMode(): ThemeMode {
  if (typeof window === 'undefined') return 'dark';
  try {
    const stored = window.localStorage.getItem(THEME_STORAGE_KEY);
    return stored === 'dark' || stored === 'light' || stored === 'system' ? stored : 'dark';
  } catch {
    return 'dark';
  }
}

export function ThemeProvider({ children }: { children: ReactNode }) {
  // Both start at the server-rendered default. The effect below corrects them
  // on mount, which is also when the DOM already carries the right attribute —
  // so there is no flash, only a state catch-up.
  const [mode, setModeState] = useState<ThemeMode>('dark');
  const [resolved, setResolved] = useState<ResolvedTheme>('dark');

  useEffect(() => {
    const stored = readMode();
    setModeState(stored);
    setResolved(stored === 'system' ? systemTheme() : stored);
  }, []);

  // Follow the OS while the choice is `system`, and stop following the moment
  // it is not — an operator who picked light means light, in any ambient state.
  useEffect(() => {
    if (mode !== 'system') return;
    const media = window.matchMedia(QUERY);
    const onChange = () => setResolved(media.matches ? 'dark' : 'light');
    media.addEventListener('change', onChange);
    return () => media.removeEventListener('change', onChange);
  }, [mode]);

  useEffect(() => {
    document.documentElement.setAttribute('data-theme', resolved);
  }, [resolved]);

  const setMode = useCallback((next: ThemeMode) => {
    setModeState(next);
    setResolved(next === 'system' ? systemTheme() : next);
    try {
      window.localStorage.setItem(THEME_STORAGE_KEY, next);
    } catch {
      /* private browsing — the choice holds for this session only */
    }
  }, []);

  const value = useMemo<ThemeContextValue>(
    () => ({ mode, resolved, setMode }),
    [mode, resolved, setMode],
  );

  return <ThemeContext.Provider value={value}>{children}</ThemeContext.Provider>;
}

export function useTheme(): ThemeContextValue {
  const context = useContext(ThemeContext);
  if (!context) throw new Error('useTheme must be used inside <ThemeProvider>.');
  return context;
}

/** Literal hex for the active theme, for inline SVG. */
export function useThemeColors(): ChartColors {
  return chartColors(useTheme().resolved);
}
