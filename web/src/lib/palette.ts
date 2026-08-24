/**
 * The Spectra palette, in both themes.
 *
 * This file is the single source of truth for colour. Tailwind reads the tokens
 * as `rgb(var(--c-*) / <alpha-value>)`, the CSS custom properties themselves are
 * emitted from here by `themeCss()` into a `<style>` tag in the document head,
 * and the SVG charts — which cannot resolve a CSS variable in a presentation
 * attribute — read the same hex values through `chartColors()`.
 *
 * One table, three consumers. Adding a colour in one place cannot drift from the
 * other two.
 *
 * The dark theme is the original instrument-panel palette, ported from the
 * Android app's `ui/theme/Color.kt`. The light theme is not a naive inversion:
 * the neon accents are dropped to deeper, saturated variants, because #22E6FF
 * on white is roughly 1.6:1 contrast and unreadable as a thin stroke or as text.
 */

export type ResolvedTheme = 'dark' | 'light';

/** The setting an operator picks. `system` follows the OS. */
export type ThemeMode = 'dark' | 'light' | 'system';

export const THEME_MODES: { id: ThemeMode; label: string; hint: string }[] = [
  { id: 'dark', label: 'Dark', hint: 'The instrument panel. Built for low-light field work.' },
  { id: 'light', label: 'Light', hint: 'Daylight and printing. Deeper accents, white ground.' },
  { id: 'system', label: 'Normal', hint: 'Follows your operating system and changes with it. Not the default — the console is a dark instrument panel unless you choose otherwise.' },
];

export interface Palette {
  void: string;
  abyss: string;
  chrome: string;

  surface: string;
  surfaceRaised: string;
  surfaceSunken: string;

  edge: string;
  edgeSoft: string;

  cyan: string;
  cyanDim: string;
  violet: string;
  violetDeep: string;

  alert: string;
  warn: string;
  ok: string;

  ink: string;
  inkSoft: string;
  inkFaint: string;
  inkOnAccent: string;

  gradAccentSweep: string;
  gradPanelWash: string;
  gradPageWash: string;
  gradGatewayWash: string;

  shadowGlow: string;
  shadowGlowViolet: string;
  shadowGlowAlert: string;
}

const DARK: Palette = {
  void: '#07070B',
  abyss: '#0A0A0F',
  chrome: '#0B0F17',

  surface: '#141419',
  surfaceRaised: '#1B1B22',
  surfaceSunken: '#101014',

  edge: '#26262F',
  edgeSoft: '#1E1E26',

  cyan: '#22E6FF',
  cyanDim: '#0E7C8C',
  violet: '#8B5CF6',
  violetDeep: '#6D28D9',

  alert: '#F87171',
  warn: '#FBBF24',
  ok: '#34D399',

  ink: '#F4F6F8',
  inkSoft: '#9AA3AE',
  inkFaint: '#5F6773',
  inkOnAccent: '#04141A',

  gradAccentSweep: 'linear-gradient(90deg, #22E6FF 0%, #6D28D9 100%)',
  gradPanelWash: 'linear-gradient(180deg, #17171F 0%, #101016 100%)',
  gradPageWash: 'linear-gradient(180deg, #12101E 0%, #0A0A0F 45%, #07070B 100%)',
  gradGatewayWash: 'radial-gradient(ellipse at 50% 35%, #0E2630 0%, #0A0A12 55%, #07070B 100%)',

  shadowGlow: '0 0 24px -4px rgba(34, 230, 255, 0.45)',
  shadowGlowViolet: '0 0 24px -4px rgba(139, 92, 246, 0.45)',
  shadowGlowAlert: '0 0 24px -4px rgba(248, 113, 113, 0.4)',
};

const LIGHT: Palette = {
  // The structural roles are unchanged — `void` is still the deepest ground and
  // `chrome` still frames the app — they simply invert in lightness.
  void: '#FFFFFF',
  abyss: '#F6F8FA',
  chrome: '#FFFFFF',

  surface: '#FFFFFF',
  surfaceRaised: '#EFF2F6',
  surfaceSunken: '#F3F6F9',

  edge: '#D5DBE3',
  edgeSoft: '#E6EAF0',

  // Deep teal rather than neon: same identity, readable on white.
  cyan: '#07778A',
  cyanDim: '#055764',
  violet: '#6D28D9',
  violetDeep: '#5B21B6',

  alert: '#C0323A',
  warn: '#9A5B08',
  ok: '#0F7A55',

  ink: '#0D1117',
  inkSoft: '#48525F',
  inkFaint: '#6F7B8A',
  // Accent fills are dark in this theme, so text on them goes white.
  inkOnAccent: '#FFFFFF',

  gradAccentSweep: 'linear-gradient(90deg, #07778A 0%, #6D28D9 100%)',
  gradPanelWash: 'linear-gradient(180deg, #FFFFFF 0%, #F1F4F8 100%)',
  gradPageWash: 'linear-gradient(180deg, #FFFFFF 0%, #F6F8FA 45%, #F1F4F8 100%)',
  gradGatewayWash: 'radial-gradient(ellipse at 50% 35%, #DFF1F4 0%, #F6F8FA 55%, #EEF1F6 100%)',

  // No neon bloom in daylight — it reads as a smudge. A grounded shadow instead.
  shadowGlow: '0 2px 14px -4px rgba(7, 119, 138, 0.45)',
  shadowGlowViolet: '0 2px 14px -4px rgba(109, 40, 217, 0.4)',
  shadowGlowAlert: '0 2px 14px -4px rgba(192, 50, 58, 0.35)',
};

export const PALETTE: Record<ResolvedTheme, Palette> = { dark: DARK, light: LIGHT };

// ---------------------------------------------------------------------------
// CSS emission
// ---------------------------------------------------------------------------

/**
 * Maps a palette key to its custom-property name. Colours are emitted as
 * space-separated RGB channels so Tailwind's `/40` opacity modifiers keep
 * working through `rgb(var(--c-x) / <alpha-value>)`.
 */
const COLOR_VARS: [keyof Palette, string][] = [
  ['void', '--c-void'],
  ['abyss', '--c-abyss'],
  ['chrome', '--c-chrome'],
  ['surface', '--c-surface'],
  ['surfaceRaised', '--c-surface-raised'],
  ['surfaceSunken', '--c-surface-sunken'],
  ['edge', '--c-edge'],
  ['edgeSoft', '--c-edge-soft'],
  ['cyan', '--c-cyan'],
  ['cyanDim', '--c-cyan-dim'],
  ['violet', '--c-violet'],
  ['violetDeep', '--c-violet-deep'],
  ['alert', '--c-alert'],
  ['warn', '--c-warn'],
  ['ok', '--c-ok'],
  ['ink', '--c-ink'],
  ['inkSoft', '--c-ink-soft'],
  ['inkFaint', '--c-ink-faint'],
  ['inkOnAccent', '--c-ink-on-accent'],
];

const RAW_VARS: [keyof Palette, string][] = [
  ['gradAccentSweep', '--grad-accent-sweep'],
  ['gradPanelWash', '--grad-panel-wash'],
  ['gradPageWash', '--grad-page-wash'],
  ['gradGatewayWash', '--grad-gateway-wash'],
  ['shadowGlow', '--shadow-glow'],
  ['shadowGlowViolet', '--shadow-glow-violet'],
  ['shadowGlowAlert', '--shadow-glow-alert'],
];

/** `#22E6FF` to `34 230 255`. */
function channels(hex: string): string {
  const value = hex.replace('#', '');
  const int = parseInt(
    value.length === 3
      ? value
          .split('')
          .map((c) => c + c)
          .join('')
      : value,
    16,
  );
  return `${(int >> 16) & 255} ${(int >> 8) & 255} ${int & 255}`;
}

function block(selector: string, theme: ResolvedTheme): string {
  const palette = PALETTE[theme];
  const lines = [
    ...COLOR_VARS.map(([key, name]) => `${name}:${channels(palette[key])}`),
    ...RAW_VARS.map(([key, name]) => `${name}:${palette[key]}`),
    `color-scheme:${theme}`,
  ];
  return `${selector}{${lines.join(';')}}`;
}

/**
 * The full theme stylesheet, injected once in the document head.
 *
 * Dark is the bare `:root` default so a document with no `data-theme` — which
 * is what the server renders before the pre-paint script runs — is never
 * unstyled. `data-theme` is always resolved to an explicit `dark` or `light` by
 * the provider, so `system` needs no media query of its own here.
 */
export function themeCss(): string {
  return [block(':root', 'dark'), block(":root[data-theme='light']", 'light')].join('');
}

// ---------------------------------------------------------------------------
// Charts
// ---------------------------------------------------------------------------

/**
 * Hex values for inline SVG.
 *
 * SVG presentation attributes (`stroke="…"`, `fill="…"`) do not resolve
 * `var()`, so charts take their colours as literals for the active theme rather
 * than through the custom properties everything else uses.
 */
export interface ChartColors {
  cyan: string;
  violet: string;
  alert: string;
  warn: string;
  ok: string;
  grid: string;
  faint: string;
  track: string;
}

export function chartColors(theme: ResolvedTheme): ChartColors {
  const p = PALETTE[theme];
  return {
    cyan: p.cyan,
    violet: p.violet,
    alert: p.alert,
    warn: p.warn,
    ok: p.ok,
    grid: p.edgeSoft,
    faint: p.inkFaint,
    track: p.surfaceRaised,
  };
}

// ---------------------------------------------------------------------------
// Pre-paint
// ---------------------------------------------------------------------------

export const THEME_STORAGE_KEY = 'hyperdetect.theme.v1';

/**
 * Runs before first paint, from a blocking inline script.
 *
 * Without this the server-rendered dark document would flash before React
 * hydrated and applied a stored light preference. Deliberately tiny and
 * defensive — it runs before anything else on the page, so it must not throw
 * in a browser with storage disabled.
 */
export const THEME_BOOTSTRAP_SCRIPT = `(function(){try{
var m=localStorage.getItem('${THEME_STORAGE_KEY}')||'dark';
var d=m==='dark'||(m!=='light'&&window.matchMedia('(prefers-color-scheme: dark)').matches);
document.documentElement.setAttribute('data-theme',d?'dark':'light');
}catch(e){document.documentElement.setAttribute('data-theme','dark');}})();`;
