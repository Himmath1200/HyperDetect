import type { Metadata, Viewport } from 'next';
import './globals.css';
import { AppProvider } from '@/state/AppProvider';
import { ThemeProvider } from '@/state/ThemeProvider';
import { PALETTE, THEME_BOOTSTRAP_SCRIPT, themeCss } from '@/lib/palette';

export const metadata: Metadata = {
  title: 'SPECTRA_AI — HyperDetect',
  description:
    'Hyperspectral anomaly detection. On-device inference, spectral reconstruction and AI-authored field reports.',
  applicationName: 'HyperDetect AI',
};

export const viewport: Viewport = {
  // One per scheme, so the browser chrome matches the page in both themes.
  themeColor: [
    { media: '(prefers-color-scheme: dark)', color: PALETTE.dark.void },
    { media: '(prefers-color-scheme: light)', color: PALETTE.light.abyss },
  ],
  width: 'device-width',
  initialScale: 1,
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    // `suppressHydrationWarning` because the bootstrap script sets `data-theme`
    // on this element before React sees it — an intended difference between the
    // server markup and the hydrated DOM, not a bug to be reported.
    <html lang="en" suppressHydrationWarning>
      <head>
        {/* The palette itself, emitted from one TypeScript source of truth. */}
        <style id="spectra-theme" dangerouslySetInnerHTML={{ __html: themeCss() }} />
        {/* Blocking, and deliberately first: applies the stored choice before
            the first paint, so a light-theme operator never sees a dark flash. */}
        <script dangerouslySetInnerHTML={{ __html: THEME_BOOTSTRAP_SCRIPT }} />
      </head>
      <body>
        <ThemeProvider>
          <AppProvider>{children}</AppProvider>
        </ThemeProvider>
      </body>
    </html>
  );
}
