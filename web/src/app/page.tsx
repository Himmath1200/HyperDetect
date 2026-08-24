'use client';

import { useRouter } from 'next/navigation';
import { useEffect } from 'react';
import { useApp } from '@/state/AppProvider';
import { PulseDot } from '@/components/ui';

/**
 * Cold-start gateway.
 *
 * Holds until auth state resolves, then routes. The bar tracks real boot work
 * (session restore) rather than a timer, but we let it paint at least one frame
 * so a fast machine does not flash a blank screen.
 */
export default function GatewayPage() {
  const router = useRouter();
  const { ready, signedIn } = useApp();

  useEffect(() => {
    if (!ready) return;
    router.replace(signedIn ? '/dashboard' : '/login');
  }, [ready, signedIn, router]);

  return (
    <div className="relative flex min-h-screen items-center justify-center overflow-hidden bg-gateway-wash">
      <div className="grid-backdrop absolute inset-0" aria-hidden />

      <div className="relative flex flex-col items-center px-6 animate-rise-in">
        <div className="relative flex h-44 w-44 items-center justify-center">
          <span className="absolute inset-0 animate-pulse-dot rounded-full bg-cyan/20 blur-2xl" aria-hidden />
          <span className="absolute inset-4 rounded-full border border-ink-faint/40" aria-hidden />
          <span className="absolute inset-4 animate-spin-slow" aria-hidden>
            <span className="absolute right-0 top-1/2 h-2 w-2 -translate-y-1/2 rounded-full bg-ink" />
          </span>
          <div className="flex h-20 w-20 rotate-45 items-center justify-center rounded-3xl bg-accent-sweep">
            <svg viewBox="0 0 24 24" className="h-9 w-9 -rotate-45 text-void" fill="currentColor" aria-hidden>
              <circle cx="12" cy="12" r="3" />
              <circle cx="5" cy="6" r="2" />
              <circle cx="19" cy="6" r="2" />
              <circle cx="5" cy="18" r="2" />
              <circle cx="19" cy="18" r="2" />
              <path
                d="M12 12 5 6M12 12l7-6M12 12l-7 6M12 12l7 6"
                stroke="currentColor"
                strokeWidth="1.6"
                fill="none"
              />
            </svg>
          </div>
        </div>

        <h1 className="mt-12 text-2xl font-black tracking-[0.3em] text-cyan">SPECTRA_AI</h1>
        <p className="label-eyebrow mt-4 text-ink-soft">NEURAL INTELLIGENCE SYSTEM</p>

        <div className="mt-16 w-64">
          <div className="h-1 overflow-hidden rounded-full bg-surface-raised">
            <div
              className={`h-full rounded-full bg-accent-sweep transition-[width] duration-1000 ${
                ready ? 'w-full' : 'w-3/4'
              }`}
            />
          </div>
          <p className="mt-4 flex items-center justify-center gap-2 readout text-ink-faint">
            <PulseDot />
            {ready ? 'NODES SYNCHRONIZED' : 'SYNCHRONIZING NODES…'}
          </p>
        </div>
      </div>
    </div>
  );
}
