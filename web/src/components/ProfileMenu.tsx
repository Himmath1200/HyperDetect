'use client';

import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { useEffect, useRef, useState, type ReactNode } from 'react';
import { InfoIcon, PersonIcon, SparkIcon } from './icons';
import { Chip } from './ui';
import { ThemeSwitch } from './ThemeSwitch';
import { EditProfileDialog } from './EditProfileDialog';
import { FeedbackDialog } from './FeedbackDialog';
import { useApp } from '@/state/AppProvider';

/**
 * The avatar pop-up in the header.
 *
 * Everything account-shaped lives here: who you are signed in as, the shortcut
 * into editing that, the reference pages, and sign-out. It is a popover rather
 * than another route because none of it is worth losing your place on the page
 * for — the operator is usually mid-analysis when they reach for it.
 */
export function ProfileMenu() {
  const router = useRouter();
  const { profile, cloudEnabled, logOut } = useApp();

  const [open, setOpen] = useState(false);
  const [editing, setEditing] = useState(false);
  const [feedback, setFeedback] = useState(false);
  const wrapper = useRef<HTMLDivElement>(null);

  // Close on an outside click or Escape. Pointerdown rather than click so the
  // menu is gone before whatever was clicked behind it reacts.
  useEffect(() => {
    if (!open) return;

    const onPointerDown = (event: PointerEvent) => {
      if (!wrapper.current?.contains(event.target as Node)) setOpen(false);
    };
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') setOpen(false);
    };

    document.addEventListener('pointerdown', onPointerDown);
    document.addEventListener('keydown', onKeyDown);
    return () => {
      document.removeEventListener('pointerdown', onPointerDown);
      document.removeEventListener('keydown', onKeyDown);
    };
  }, [open]);

  const initials = (profile?.fullName ?? '')
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0]?.toUpperCase())
    .join('');

  return (
    <>
      <div ref={wrapper} className="relative">
        <button
          type="button"
          onClick={() => setOpen((value) => !value)}
          aria-haspopup="menu"
          aria-expanded={open}
          aria-label="Account menu"
          className={`flex h-8 w-8 items-center justify-center overflow-hidden rounded-full border bg-surface-raised text-[11px] font-bold transition-colors ${
            open ? 'border-cyan text-cyan' : 'border-cyan/40 text-ink-soft hover:text-cyan'
          }`}
        >
          {profile?.avatarUrl ? (
            // eslint-disable-next-line @next/next/no-img-element -- provider-hosted
            // avatar; next/image would need a remote pattern per auth provider.
            <img src={profile.avatarUrl} alt="" className="h-full w-full object-cover" />
          ) : initials ? (
            initials
          ) : (
            <PersonIcon className="h-4 w-4" />
          )}
        </button>

        {open ? (
          <div
            role="menu"
            aria-label="Account"
            className="absolute right-0 top-11 z-40 w-72 overflow-hidden rounded-2xl border border-edge bg-surface shadow-2xl"
          >
            <div className="border-b border-edge-soft bg-panel-wash px-4 py-4">
              <p className="label-eyebrow text-cyan">{profile?.credential}</p>
              <p className="mt-1.5 truncate text-sm font-bold text-ink">{profile?.fullName}</p>
              <p className="truncate font-mono text-[10px] text-ink-faint">{profile?.email}</p>
              <div className="mt-3 flex flex-wrap gap-1.5">
                <Chip accent="faint">{profile?.role}</Chip>
                {cloudEnabled ? (
                  <Chip accent="ok">cloud</Chip>
                ) : (
                  <Chip accent="warn">local session</Chip>
                )}
              </div>
            </div>

            <div className="border-b border-edge-soft px-4 py-3">
              <p className="label-eyebrow text-ink-soft">Appearance</p>
              <ThemeSwitch className="mt-2.5" />
            </div>

            <div className="flex flex-col py-1.5">
              <MenuButton
                onClick={() => {
                  setOpen(false);
                  setEditing(true);
                }}
                icon={<PencilIcon className="h-4 w-4" />}
              >
                Edit profile
              </MenuButton>

              <MenuLink href="/settings" onNavigate={() => setOpen(false)} icon={<SlidersIcon className="h-4 w-4" />}>
                Settings
              </MenuLink>

              <MenuLink href="/about" onNavigate={() => setOpen(false)} icon={<InfoIcon className="h-4 w-4" />}>
                About us
              </MenuLink>

              <MenuButton
                onClick={() => {
                  setOpen(false);
                  setFeedback(true);
                }}
                icon={<SparkIcon className="h-4 w-4" />}
              >
                Send feedback
              </MenuButton>
            </div>

            <div className="border-t border-edge-soft py-1.5">
              <MenuButton
                accent="alert"
                icon={<ExitIcon className="h-4 w-4" />}
                onClick={async () => {
                  setOpen(false);
                  await logOut();
                  router.replace('/login');
                }}
              >
                Sign out
              </MenuButton>
            </div>
          </div>
        ) : null}
      </div>

      <EditProfileDialog open={editing} onClose={() => setEditing(false)} />
      <FeedbackDialog open={feedback} onClose={() => setFeedback(false)} />
    </>
  );
}

const ROW =
  'flex w-full items-center gap-3 px-4 py-2.5 text-left text-sm transition-colors hover:bg-ink/[0.06]';

function MenuButton({
  children,
  onClick,
  icon,
  accent = 'default',
}: {
  children: ReactNode;
  onClick: () => void;
  icon: ReactNode;
  accent?: 'default' | 'alert';
}) {
  return (
    <button
      type="button"
      role="menuitem"
      onClick={onClick}
      className={`${ROW} ${accent === 'alert' ? 'text-alert' : 'text-ink-soft hover:text-ink'}`}
    >
      <span className={accent === 'alert' ? 'text-alert' : 'text-ink-faint'}>{icon}</span>
      {children}
    </button>
  );
}

function MenuLink({
  children,
  href,
  icon,
  onNavigate,
}: {
  children: ReactNode;
  href: string;
  icon: ReactNode;
  onNavigate: () => void;
}) {
  return (
    <Link href={href} role="menuitem" onClick={onNavigate} className={`${ROW} text-ink-soft hover:text-ink`}>
      <span className="text-ink-faint">{icon}</span>
      {children}
    </Link>
  );
}

// ---------------------------------------------------------------------------
// Icons
// ---------------------------------------------------------------------------

function PencilIcon({ className }: { className?: string }) {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" className={className} aria-hidden>
      <path d="M4 20h4L19 9a2.1 2.1 0 0 0-3-3L5 17v3Z" strokeLinejoin="round" />
    </svg>
  );
}

function SlidersIcon({ className }: { className?: string }) {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" className={className} aria-hidden>
      <path d="M4 7h16M4 17h16" strokeLinecap="round" />
      <circle cx="10" cy="7" r="2.4" />
      <circle cx="16" cy="17" r="2.4" />
    </svg>
  );
}

function ExitIcon({ className }: { className?: string }) {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" className={className} aria-hidden>
      <path d="M15 4h3.5A1.5 1.5 0 0 1 20 5.5v13a1.5 1.5 0 0 1-1.5 1.5H15" strokeLinecap="round" />
      <path d="M11 8l-4 4 4 4M7 12h9" strokeLinecap="round" strokeLinejoin="round" />
    </svg>
  );
}
