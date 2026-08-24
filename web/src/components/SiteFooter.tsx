'use client';

import Link from 'next/link';
import { GridIcon, MailIcon, WhatsAppIcon } from './icons';
import { APP_VERSION, CONTACT_EMAIL, CONTACT_WHATSAPP, whatsappLink } from '@/lib/config';

/**
 * Closing footer for the About page.
 *
 * Brand, quick links, and the two ways to reach a person. No postal address —
 * nobody posts a defect report, and a street on the page is one more fact that
 * can quietly go stale.
 *
 * The WhatsApp tile is a `wa.me` deep link, so a tap opens the chat directly:
 * the desktop app or web client on a computer, the app itself on a phone.
 */

const QUICK_LINKS = [
  { href: '/dashboard', label: 'Home' },
  { href: '/about', label: 'About us' },
  { href: '/upload', label: 'New scan' },
  { href: '/history', label: 'Scan history' },
  { href: '/knowledge', label: 'Knowledge base' },
] as const;

export function SiteFooter() {
  return (
    <footer className="mt-12 rounded-2xl border border-edge bg-panel-wash px-6 py-10 sm:px-8">
      <div className="grid gap-10 md:grid-cols-3">
        {/* ---- Brand ---- */}
        <div>
          <div className="flex items-center gap-2.5">
            <GridIcon className="h-6 w-6 text-cyan" />
            <span className="text-base font-black tracking-[0.12em] text-cyan">SPECTRA_AI</span>
          </div>
          <p className="mt-4 max-w-xs text-sm leading-relaxed text-ink-soft">
            Hyperspectral anomaly detection that runs where the frame is captured.
          </p>
        </div>

        {/* ---- Quick links ---- */}
        <nav aria-label="Footer">
          <p className="text-sm font-bold text-ink">Quick Links</p>
          <ul className="mt-4 flex flex-col gap-2.5">
            {QUICK_LINKS.map(({ href, label }) => (
              <li key={href}>
                <Link href={href} className="text-sm text-ink-soft transition-colors hover:text-cyan">
                  {label}
                </Link>
              </li>
            ))}
          </ul>
        </nav>

        {/* ---- Contact ---- */}
        <div>
          <p className="text-sm font-bold text-ink">Contact Info</p>

          <div className="mt-4 flex flex-col gap-3">
            <a
              href={`mailto:${CONTACT_EMAIL}?subject=${encodeURIComponent(
                `HyperDetect AI v${APP_VERSION} — enquiry`,
              )}`}
              className="group flex items-center gap-3 rounded-xl border border-edge bg-surface px-4 py-3 transition-colors hover:border-cyan/50"
            >
              <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-cyan/10 text-cyan">
                <MailIcon className="h-4 w-4" />
              </span>
              <span className="min-w-0">
                <span className="label-eyebrow block text-ink-soft">Email</span>
                <span className="mt-0.5 block truncate font-mono text-xs text-cyan">
                  {CONTACT_EMAIL}
                </span>
              </span>
            </a>

            <a
              href={whatsappLink()}
              target="_blank"
              // `noreferrer` as well as `noopener`: this leaves for a third-party
              // host, and it does not need to know which page sent the operator.
              rel="noopener noreferrer"
              className="group flex items-center gap-3 rounded-xl border border-edge bg-surface px-4 py-3 transition-colors hover:border-ok/50"
            >
              <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-ok/10 text-ok">
                <WhatsAppIcon className="h-[18px] w-[18px]" />
              </span>
              <span className="min-w-0">
                <span className="label-eyebrow block text-ink-soft">WhatsApp</span>
                <span className="mt-0.5 block truncate font-mono text-xs text-ok">
                  {CONTACT_WHATSAPP.display}
                </span>
              </span>
              <span className="ml-auto shrink-0 text-ink-faint transition-colors group-hover:text-ok">
                <ArrowOutIcon className="h-4 w-4" />
              </span>
            </a>
          </div>

          <p className="mt-3 text-[11px] leading-relaxed text-ink-faint">
            Tap WhatsApp to open a chat with us directly.
          </p>
        </div>
      </div>

      <div className="mt-10 border-t border-edge-soft pt-6">
        <p className="font-mono text-[10px] uppercase tracking-wider text-ink-faint">
          HyperDetect AI · v{APP_VERSION}
        </p>
      </div>
    </footer>
  );
}

/** Arrow leaving a box — this link opens somewhere else. */
function ArrowOutIcon({ className }: { className?: string }) {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" className={className} aria-hidden>
      <path d="M13.5 4.5H19.5V10.5M19.5 4.5 11 13" strokeLinecap="round" strokeLinejoin="round" />
      <path d="M18 14.5v3.5a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h3.5" strokeLinecap="round" />
    </svg>
  );
}
