'use client';

import Link from 'next/link';
import { usePathname, useRouter } from 'next/navigation';
import { useEffect, type ReactNode } from 'react';
import { useApp } from '@/state/AppProvider';
import { Chip, PulseDot } from './ui';
import { ChartIcon, GridIcon, HomeIcon, PersonIcon, UploadIcon } from './icons';
import { ProfileMenu } from './ProfileMenu';
import { APP_VERSION } from '@/lib/config';

/**
 * Chrome for every signed-in route.
 *
 * A sidebar on desktop and a bottom tab bar on mobile — the same four
 * destinations as the Android client, so muscle memory transfers between them.
 */

const NAV = [
  { href: '/dashboard', label: 'Home', icon: HomeIcon },
  { href: '/upload', label: 'Upload', icon: UploadIcon },
  { href: '/history', label: 'History', icon: ChartIcon },
  { href: '/settings', label: 'Profile', icon: PersonIcon },
] as const;

const SECONDARY = [
  { href: '/telemetry', label: 'Telemetry' },
  { href: '/knowledge', label: 'Knowledge Base' },
  { href: '/about', label: 'About us' },
] as const;

export function AppShell({
  children,
  status,
}: {
  children: ReactNode;
  status?: string;
}) {
  const pathname = usePathname();
  const router = useRouter();
  const { ready, signedIn, profile } = useApp();

  // Route guard. Waits for `ready` so a signed-in operator is never bounced to
  // /login during the auth-state round trip on a hard refresh.
  useEffect(() => {
    if (ready && !signedIn) router.replace('/login');
  }, [ready, signedIn, router]);

  if (!ready) {
    return (
      <div className="flex min-h-screen items-center justify-center">
        <div className="flex items-center gap-3 readout text-ink-faint">
          <PulseDot />
          RESTORING SESSION…
        </div>
      </div>
    );
  }

  if (!signedIn) return null;

  const isActive = (href: string) => pathname === href || pathname.startsWith(`${href}/`);

  return (
    <div className="flex min-h-screen">
      {/* ---- Desktop sidebar ---- */}
      <aside className="sticky top-0 hidden h-screen w-60 shrink-0 flex-col border-r border-edge-soft bg-chrome px-4 py-6 lg:flex">
        <Link href="/dashboard" className="mb-8 flex items-center gap-2.5 px-2">
          <GridIcon className="h-5 w-5 text-cyan" />
          <span className="text-sm font-black tracking-[0.14em] text-cyan">SPECTRA_AI</span>
        </Link>

        <nav className="flex flex-col gap-1">
          {NAV.map(({ href, label, icon: Icon }) => (
            <Link
              key={href}
              href={href}
              aria-current={isActive(href) ? 'page' : undefined}
              className={`flex items-center gap-3 rounded-xl px-3 py-2.5 text-xs font-semibold uppercase tracking-[0.12em] transition-colors ${
                isActive(href)
                  ? 'bg-cyan/10 text-cyan'
                  : 'text-ink-faint hover:bg-ink/[0.05] hover:text-ink-soft'
              }`}
            >
              <Icon className="h-4 w-4" />
              {label}
            </Link>
          ))}
        </nav>

        <div className="mt-8 px-3">
          <p className="label-eyebrow">Reference</p>
          <nav className="mt-3 flex flex-col gap-1">
            {SECONDARY.map(({ href, label }) => (
              <Link
                key={href}
                href={href}
                className={`rounded-lg px-0 py-1.5 text-xs transition-colors ${
                  isActive(href) ? 'text-cyan' : 'text-ink-faint hover:text-ink-soft'
                }`}
              >
                {label}
              </Link>
            ))}
          </nav>
        </div>

        <div className="mt-auto rounded-xl border border-edge-soft bg-surface p-3">
          <p className="truncate text-xs font-medium text-ink">{profile?.fullName}</p>
          <p className="mt-1 truncate font-mono text-[10px] text-ink-faint">{profile?.email}</p>
        </div>
      </aside>

      {/* ---- Main column ---- */}
      <div className="flex min-w-0 flex-1 flex-col">
        <header className="sticky top-0 z-20 flex h-14 items-center gap-3 border-b border-edge-soft bg-chrome/95 px-4 backdrop-blur lg:px-8">
          <Link href="/dashboard" className="flex items-center gap-2 lg:hidden">
            <GridIcon className="h-5 w-5 text-cyan" />
            <span className="text-sm font-black tracking-[0.12em] text-cyan">SPECTRA_AI</span>
          </Link>

          {status ? (
            <span className="hidden items-center gap-2 rounded-full border border-cyan/35 px-3 py-1 sm:inline-flex">
              <PulseDot />
              <span className="font-mono text-[10px] uppercase tracking-wider text-cyan">
                {status}
              </span>
            </span>
          ) : null}

          <div className="ml-auto flex items-center gap-3">
            <Chip accent="faint">v{APP_VERSION}</Chip>
            <ProfileMenu />
          </div>
        </header>

        <main className="mx-auto w-full max-w-6xl flex-1 px-4 pb-28 pt-6 lg:px-8 lg:pb-12">
          {children}
        </main>

        {/* ---- Mobile bottom bar ---- */}
        <nav className="fixed inset-x-0 bottom-0 z-20 flex border-t border-edge-soft bg-chrome/95 backdrop-blur lg:hidden">
          {NAV.map(({ href, label, icon: Icon }) => (
            <Link
              key={href}
              href={href}
              aria-current={isActive(href) ? 'page' : undefined}
              className="flex flex-1 flex-col items-center gap-1 py-2.5"
            >
              <span
                className={`flex h-6 w-10 items-center justify-center rounded-lg ${
                  isActive(href) ? 'bg-cyan/10 text-cyan' : 'text-ink-faint'
                }`}
              >
                <Icon className="h-[18px] w-[18px]" />
              </span>
              <span
                className={`font-mono text-[9px] uppercase tracking-wider ${
                  isActive(href) ? 'text-cyan' : 'text-ink-faint'
                }`}
              >
                {label}
              </span>
            </Link>
          ))}
        </nav>
      </div>
    </div>
  );
}

/** Page heading with an eyebrow above it. */
export function PageHeading({
  eyebrow,
  title,
  subtitle,
  actions,
}: {
  eyebrow: string;
  title: string;
  subtitle?: string;
  actions?: ReactNode;
}) {
  return (
    <div className="mb-8 flex flex-wrap items-end justify-between gap-4">
      <div className="min-w-0">
        <p className="label-eyebrow text-cyan">{eyebrow}</p>
        <h1 className="mt-2 text-3xl font-black tracking-tight text-ink sm:text-4xl">{title}</h1>
        {subtitle ? <p className="mt-3 max-w-2xl text-sm text-ink-soft">{subtitle}</p> : null}
      </div>
      {actions ? <div className="flex flex-wrap gap-3">{actions}</div> : null}
    </div>
  );
}

// ---------------------------------------------------------------------------
// Icons
//
// These now live in `./icons` so leaf components (the profile pop-up, the
// dialogs) can use them without importing the shell. Re-exported here because
// every page already imports them from this module.
// ---------------------------------------------------------------------------

export {
  GridIcon,
  HomeIcon,
  UploadIcon,
  ChartIcon,
  PersonIcon,
  WarnIcon,
  SparkIcon,
  InfoIcon,
  DocumentIcon,
  ChatIcon,
  WhatsAppIcon,
} from './icons';
