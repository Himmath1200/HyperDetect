'use client';

import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { useEffect, useState } from 'react';
import { useApp } from '@/state/AppProvider';
import { Button, DividerLabel, Field, GoogleButton, Notice } from '@/components/ui';
import { WarnIcon } from '@/components/AppShell';

export default function RegisterPage() {
  const router = useRouter();
  const { register, signInWithGoogle, ready, signedIn, cloudEnabled, redirectError } = useApp();

  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [organization, setOrganization] = useState('');
  const [accessKey, setAccessKey] = useState('');
  const [error, setError] = useState<string | null>(null);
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

    const message = await register(fullName, email, accessKey, organization);
    setBusy(false);
    if (message) setError(message);
    else router.replace('/dashboard');
  }

  async function google() {
    setGoogleBusy(true);
    setError(null);

    // Google needs no separate registration step — first sign-in creates the
    // operator record, so this is the same call the login screen makes.
    const message = await signInWithGoogle();
    setGoogleBusy(false);
    if (message) setError(message);
    // A dismissed chooser reports neither error nor session, so the effect above
    // is what navigates — never route optimistically here.
  }

  return (
    <div className="relative flex min-h-screen items-center justify-center overflow-hidden bg-page-wash px-4 py-12">
      <div className="grid-backdrop absolute inset-0" aria-hidden />

      <div className="relative w-full max-w-md animate-rise-in">
        <form
          onSubmit={submit}
          className="rounded-3xl border border-edge bg-surface/80 p-7 backdrop-blur"
        >
          <p className="label-eyebrow text-cyan">Security Protocol 09-X</p>
          <h1 className="mt-3 text-4xl font-black leading-[1.05] tracking-tight text-ink">
            Operator
            <br />
            Registration
          </h1>

          <div className="mt-8">
            <GoogleButton
              onClick={google}
              loading={googleBusy}
              disabled={busy || !cloudEnabled}
              label="Sign up with Google"
            />
          </div>

          <DividerLabel className="my-6">Or Manual Enrolment</DividerLabel>

          <div className="flex flex-col gap-5">
            <Field
              label="Identity Designation"
              value={fullName}
              onChange={setFullName}
              autoComplete="name"
              placeholder="Full name"
              disabled={busy || googleBusy}
            />
            <Field
              label="Organization Node"
              value={email}
              onChange={setEmail}
              type="email"
              autoComplete="email"
              placeholder="name@corporation.ai"
              disabled={busy || googleBusy}
            />
            <Field
              label="Organization"
              value={organization}
              onChange={setOrganization}
              autoComplete="organization"
              placeholder="Optional"
              disabled={busy || googleBusy}
            />
            <Field
              label="Access Key"
              value={accessKey}
              onChange={setAccessKey}
              type="password"
              autoComplete="new-password"
              placeholder="Minimum 8 characters"
              disabled={busy || googleBusy}
            />
          </div>

          {error ? (
            <Notice accent="alert" className="mt-5">
              <WarnIcon className="h-4 w-4 shrink-0" />
              <span>{error}</span>
            </Notice>
          ) : null}

          <Button
            type="submit"
            gradient
            loading={busy}
            disabled={googleBusy}
            className="mt-7 w-full"
          >
            Register Account
          </Button>

          <p className="mt-6 text-center text-sm text-ink-soft">
            Already verified?{' '}
            <Link href="/login" className="font-semibold text-cyan underline underline-offset-4">
              Sign In
            </Link>
          </p>
        </form>

        <div className="mt-7 flex justify-center gap-6 label-eyebrow text-ink-faint">
          <span>Privacy Shield</span>
          <span>Operator Terms</span>
          <span>v4.0.2</span>
        </div>
      </div>
    </div>
  );
}
