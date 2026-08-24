'use client';

import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { useEffect, useState } from 'react';
import { useApp } from '@/state/AppProvider';
import { Button, DividerLabel, Field, GoogleButton, Notice } from '@/components/ui';
import { WarnIcon } from '@/components/AppShell';

export default function LoginPage() {
  const router = useRouter();
  const {
    signIn,
    signInWithGoogle,
    resetPassword,
    ready,
    signedIn,
    cloudEnabled,
    warning,
    redirectError,
  } = useApp();

  const [email, setEmail] = useState('');
  const [accessKey, setAccessKey] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [googleBusy, setGoogleBusy] = useState(false);

  useEffect(() => {
    if (ready && signedIn) router.replace('/dashboard');
  }, [ready, signedIn, router]);

  useEffect(() => {
    if (redirectError) setError(redirectError);
  }, [redirectError]);

  async function submit(event: React.FormEvent) {
    event.preventDefault();
    setBusy(true);
    setError(null);
    setNotice(null);

    const message = await signIn(email, accessKey);
    setBusy(false);
    if (message) setError(message);
    else router.replace('/dashboard');
  }

  async function google() {
    setGoogleBusy(true);
    setError(null);
    setNotice(null);

    const message = await signInWithGoogle();
    setGoogleBusy(false);
    if (message) setError(message);
    // No redirect here: a dismissed chooser reports no error and no session, so
    // onAuthStateChanged (via the effect above) is what actually navigates.
  }

  async function forgot() {
    setError(null);
    const message = await resetPassword(email);
    if (message) setError(message);
    else setNotice(`Reset link sent to ${email}.`);
  }

  return (
    <div className="relative flex min-h-screen items-center justify-center overflow-hidden bg-gateway-wash px-4 py-12">
      <div className="grid-backdrop absolute inset-0" aria-hidden />

      <div className="relative w-full max-w-md animate-rise-in">
        <div className="mb-10 text-center">
          <h1 className="text-4xl font-black tracking-tight text-cyan">SPECTRA_AI</h1>
          <p className="label-eyebrow mt-4 text-ink-soft">NEURAL GATEWAY ACCESS</p>
        </div>

        <form
          onSubmit={submit}
          className="rounded-3xl border border-edge bg-surface/75 p-7 backdrop-blur"
        >
          <GoogleButton
            onClick={google}
            loading={googleBusy}
            disabled={busy || !cloudEnabled}
            label="Continue with Google"
          />

          <DividerLabel className="my-6">Or Access Key</DividerLabel>

          <div className="flex flex-col gap-5">
            <Field
              label="Email Terminal"
              value={email}
              onChange={setEmail}
              type="email"
              autoComplete="email"
              placeholder="u.name@spectra.ai"
              disabled={busy || googleBusy}
            />
            <Field
              label="Access Key"
              value={accessKey}
              onChange={setAccessKey}
              type="password"
              autoComplete="current-password"
              placeholder="••••••••••••"
              disabled={busy || googleBusy}
            />
          </div>

          {error ? (
            <Notice accent="alert" className="mt-5">
              <WarnIcon className="h-4 w-4 shrink-0" />
              <span>{error}</span>
            </Notice>
          ) : null}

          {notice ? (
            <Notice accent="cyan" className="mt-5">
              <span>{notice}</span>
            </Notice>
          ) : null}

          <Button
            type="submit"
            gradient
            loading={busy}
            disabled={googleBusy}
            className="mt-7 w-full"
          >
            Initiate Uplink
          </Button>

          <button
            type="button"
            onClick={forgot}
            className="mt-5 w-full text-center label-eyebrow text-ink-faint transition-colors hover:text-ink-soft"
          >
            Forgot command protocol?
          </button>
        </form>

        <p className="mt-7 text-center text-sm text-ink-soft">
          New operator?{' '}
          <Link href="/register" className="font-semibold text-cyan underline underline-offset-4">
            Register Account
          </Link>
        </p>

        {warning ? (
          <Notice accent="warn" className="mt-8">
            <WarnIcon className="h-4 w-4 shrink-0" />
            <span>
              {warning} Sign-in still works — the session is kept in this browser only.
            </span>
          </Notice>
        ) : null}
      </div>
    </div>
  );
}
