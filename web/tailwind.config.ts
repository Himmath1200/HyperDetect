import type { Config } from 'tailwindcss';

/**
 * The Spectra palette, wired to CSS custom properties.
 *
 * The values themselves live in `src/lib/palette.ts` and are emitted into the
 * document head as `--c-*` variables for the active theme. Tokens here are
 * `rgb(var(--c-x) / <alpha-value>)` so every existing opacity modifier —
 * `bg-cyan/10`, `border-edge/40` — keeps working while the underlying colour
 * swaps with the theme.
 *
 * The dark values are still the ones ported 1:1 from the Android app's
 * `ui/theme/Color.kt`, so the two clients stay visually identical.
 */

/** `token` -> `rgb(var(--token) / <alpha-value>)`. */
const c = (name: string) => `rgb(var(--c-${name}) / <alpha-value>)`;
const config: Config = {
  content: ['./src/**/*.{ts,tsx}'],
  theme: {
    extend: {
      colors: {
        void: c('void'),
        abyss: c('abyss'),
        chrome: c('chrome'),

        surface: {
          DEFAULT: c('surface'),
          raised: c('surface-raised'),
          sunken: c('surface-sunken'),
        },
        edge: {
          DEFAULT: c('edge'),
          soft: c('edge-soft'),
        },

        cyan: {
          DEFAULT: c('cyan'),
          dim: c('cyan-dim'),
        },
        violet: {
          DEFAULT: c('violet'),
          deep: c('violet-deep'),
        },

        alert: c('alert'),
        warn: c('warn'),
        ok: c('ok'),

        ink: {
          DEFAULT: c('ink'),
          soft: c('ink-soft'),
          faint: c('ink-faint'),
          onAccent: c('ink-on-accent'),
        },
      },

      fontFamily: {
        sans: ['var(--font-sans)', 'system-ui', 'sans-serif'],
        mono: ['var(--font-mono)', 'ui-monospace', 'monospace'],
      },

      backgroundImage: {
        'accent-sweep': 'var(--grad-accent-sweep)',
        'panel-wash': 'var(--grad-panel-wash)',
        'page-wash': 'var(--grad-page-wash)',
        'gateway-wash': 'var(--grad-gateway-wash)',
      },

      boxShadow: {
        // A neon bloom in the dark theme, a grounded shadow in the light one —
        // used sparingly on the single primary action per view either way.
        glow: 'var(--shadow-glow)',
        'glow-violet': 'var(--shadow-glow-violet)',
        'glow-alert': 'var(--shadow-glow-alert)',
      },

      keyframes: {
        pulseDot: {
          '0%, 100%': { opacity: '0.35' },
          '50%': { opacity: '1' },
        },
        scanline: {
          '0%': { transform: 'translateY(0%)' },
          '100%': { transform: 'translateY(100%)' },
        },
        spinSlow: {
          from: { transform: 'rotate(0deg)' },
          to: { transform: 'rotate(360deg)' },
        },
        spinReverse: {
          from: { transform: 'rotate(360deg)' },
          to: { transform: 'rotate(0deg)' },
        },
        riseIn: {
          from: { opacity: '0', transform: 'translateY(8px)' },
          to: { opacity: '1', transform: 'translateY(0)' },
        },
      },
      animation: {
        'pulse-dot': 'pulseDot 1.1s ease-in-out infinite',
        scanline: 'scanline 2.6s linear infinite',
        'spin-slow': 'spinSlow 5.2s linear infinite',
        'spin-reverse': 'spinReverse 3.6s linear infinite',
        'rise-in': 'riseIn 320ms ease-out both',
      },
    },
  },
  plugins: [],
};

export default config;
