'use client';

import Link from 'next/link';
import { useState } from 'react';
import { AppShell, PageHeading } from '@/components/AppShell';
import {
  ChartIcon,
  ChatIcon,
  GridIcon,
  MailIcon,
  SparkIcon,
  UploadIcon,
  WhatsAppIcon,
} from '@/components/icons';
import { Card, Chip, Divider, Eyebrow, GhostButton, Panel, SpineCard } from '@/components/ui';
import { FeedbackDialog } from '@/components/FeedbackDialog';
import { SiteFooter } from '@/components/SiteFooter';
import { APP_VERSION, CONTACT_EMAIL, CONTACT_WHATSAPP, whatsappLink } from '@/lib/config';

/**
 * About us.
 *
 * Deliberately concrete: what the product does, what it runs on, and — the part
 * most "about" pages skip — where its answers actually come from and what they
 * are not. An operator who understands the pipeline reads the results correctly.
 */

const PIPELINE = [
  {
    icon: UploadIcon,
    title: 'Capture',
    body: 'A frame arrives from the browser, a phone camera or a stored cube. Optional per-channel contrast stretch normalises it before anything looks at it.',
  },
  {
    icon: GridIcon,
    title: 'Inference',
    body: 'A YOLOv8 model runs locally — ONNX Runtime in the browser, TFLite on Android. Nothing leaves the device on this path.',
  },
  {
    icon: ChartIcon,
    title: 'Spectral reconstruction',
    body: 'Reflectance per band, the absorption peak and material clusters are derived from the frame, then compared against a baseline for variance.',
  },
  {
    icon: SparkIcon,
    title: 'Interpretation',
    body: 'Gemini turns the numbers into a field report. It reads the measurements — it does not replace them, and its narrative is always labelled as machine-authored.',
  },
];

const PRINCIPLES = [
  {
    accent: 'cyan' as const,
    title: 'Local-first, always',
    body: 'Every scan is written to the device before any network call. A dropped connection costs you nothing, and the console stays fully navigable with no credentials at all.',
  },
  {
    accent: 'alert' as const,
    title: 'A result says where it came from',
    body: 'Trained weights, Gemini Vision and placeholder output are three different things, and the product never lets them look alike — on screen, in history and in exported PDFs.',
  },
  {
    accent: 'violet' as const,
    title: 'Your data stays yours',
    body: 'Scans sync only to your own account tree and only when you switch cloud sync on. The Gemini key lives on the server and never reaches your browser.',
  },
  {
    accent: 'warn' as const,
    title: 'Two clients, one product',
    body: 'The Android app and this console share a domain model and a design language, so a scan made on either reads identically on the other.',
  },
];

export default function AboutPage() {
  const [feedback, setFeedback] = useState(false);

  return (
    <AppShell>
      <PageHeading
        eyebrow="About us"
        title="HyperDetect AI"
        subtitle="Anomaly detection for hyperspectral and ordinary imagery — on-device inference, spectral reconstruction, and field reports an operator can act on."
        actions={
          <GhostButton accent="violet" onClick={() => setFeedback(true)}>
            <ChatIcon className="h-4 w-4" />
            Send feedback
          </GhostButton>
        }
      />

      <Panel className="mb-8">
        <div className="flex flex-wrap items-center gap-3">
          <Chip accent="cyan" filled>
            SPECTRA_AI console
          </Chip>
          <Chip accent="faint">v{APP_VERSION}</Chip>
        </div>

        <p className="mt-5 max-w-3xl text-sm leading-relaxed text-ink-soft">
          Hyperspectral instruments see what a camera cannot — the reflectance of a surface across
          bands the eye never resolves. The hard part was never the sensor; it was turning a cube of
          numbers into something a person in the field can decide on. HyperDetect closes that gap:
          detection runs where the frame is captured, the spectral evidence is reconstructed and
          plotted beside it, and an AI narrative explains the reading without ever standing in for
          it.
        </p>

        <p className="mt-4 max-w-3xl text-sm leading-relaxed text-ink-soft">
          It is built for survey work, compliance inspection and materials triage — anywhere a
          judgement has to be made on-site, often without a reliable network.
        </p>
      </Panel>

      <section className="mb-10">
        <Eyebrow accent="violet" className="mb-4">
          How a scan works
        </Eyebrow>
        <div className="grid gap-4 sm:grid-cols-2">
          {PIPELINE.map((step, index) => {
            const Icon = step.icon;
            return (
              <Card key={step.title}>
                <div className="flex items-start gap-4">
                  <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-cyan/10 text-cyan">
                    <Icon className="h-5 w-5" />
                  </span>
                  <div className="min-w-0">
                    <p className="font-mono text-[10px] uppercase tracking-wider text-ink-faint">
                      Stage {index + 1}
                    </p>
                    <p className="mt-1 text-sm font-bold text-ink">{step.title}</p>
                    <p className="mt-2 text-xs leading-relaxed text-ink-soft">{step.body}</p>
                  </div>
                </div>
              </Card>
            );
          })}
        </div>
      </section>

      <section className="mb-10">
        <Eyebrow accent="violet" className="mb-4">
          What we hold to
        </Eyebrow>
        <div className="grid gap-3 lg:grid-cols-2">
          {PRINCIPLES.map((principle) => (
            <SpineCard key={principle.title} accent={principle.accent}>
              <p className="text-sm font-bold text-ink">{principle.title}</p>
              <p className="mt-2 text-xs leading-relaxed text-ink-soft">{principle.body}</p>
            </SpineCard>
          ))}
        </div>
      </section>

      <div className="grid gap-6 lg:grid-cols-2">
        <Card>
          <Eyebrow accent="violet">Built with</Eyebrow>
          <dl className="mt-5 flex flex-col gap-3 readout">
            <StackRow label="Web console" value="Next.js 14 · TypeScript · Tailwind" />
            <Divider />
            <StackRow label="Android client" value="Kotlin · Jetpack Compose" />
            <Divider />
            <StackRow label="Inference" value="YOLOv8 — ONNX Runtime Web / TFLite" />
            <Divider />
            <StackRow label="Interpretation" value="Google Gemini" />
            <Divider />
            <StackRow label="Identity & sync" value="Firebase Auth · Realtime Database" />
          </dl>
          <p className="mt-5 text-[11px] leading-relaxed text-ink-faint">
            Every dependency here degrades rather than breaks. Missing credentials disable a
            feature and say so; they never take the console down with them.
          </p>
        </Card>

        <div className="flex flex-col gap-6">
          <Card>
            <Eyebrow accent="violet">Contact us</Eyebrow>
            <p className="mt-4 text-sm leading-relaxed text-ink-soft">
              Detection-quality reports are the ones that change the model, so they reach the team
              first. Tell us what it missed, what it invented, and what you were looking at.
            </p>

            <a
              href={`mailto:${CONTACT_EMAIL}?subject=${encodeURIComponent(
                `HyperDetect AI v${APP_VERSION} — enquiry`,
              )}`}
              className="mt-5 flex items-center gap-3 rounded-xl border border-edge bg-surface-sunken px-4 py-3 transition-colors hover:border-cyan/40"
            >
              <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-cyan/10 text-cyan">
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
              rel="noopener noreferrer"
              className="mt-3 flex items-center gap-3 rounded-xl border border-edge bg-surface-sunken px-4 py-3 transition-colors hover:border-ok/50"
            >
              <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-ok/10 text-ok">
                <WhatsAppIcon className="h-[18px] w-[18px]" />
              </span>
              <span className="min-w-0">
                <span className="label-eyebrow block text-ink-soft">WhatsApp</span>
                <span className="mt-0.5 block truncate font-mono text-xs text-ok">
                  {CONTACT_WHATSAPP.display}
                </span>
              </span>
            </a>

            <div className="mt-5 flex flex-wrap gap-3">
              <GhostButton accent="cyan" onClick={() => setFeedback(true)}>
                <ChatIcon className="h-4 w-4" />
                Send feedback
              </GhostButton>
              <Link href="/knowledge">
                <GhostButton>Knowledge base</GhostButton>
              </Link>
            </div>

            <p className="mt-4 text-[11px] leading-relaxed text-ink-faint">
              The in-app form carries your route and scan id automatically. Email is the better
              route for anything that needs an attachment or a reply thread.
            </p>
          </Card>

          <Card>
            <Eyebrow>Release</Eyebrow>
            <dl className="mt-5 flex flex-col gap-3 readout">
              <StackRow label="Console version" value={`v${APP_VERSION}`} />
              <Divider />
              <StackRow label="Android package" value="com.mevonics.hyperdetect" />
              <Divider />
              <StackRow label="Contact" value={CONTACT_EMAIL} />
              <Divider />
              <StackRow label="WhatsApp" value={CONTACT_WHATSAPP.display} />
            </dl>
          </Card>
        </div>
      </div>

      <SiteFooter />

      <FeedbackDialog open={feedback} onClose={() => setFeedback(false)} />
    </AppShell>
  );
}

function StackRow({ label, value }: { label: string; value: string }) {
  return (
    <div className="flex items-center justify-between gap-4">
      <dt className="text-ink-faint">{label}</dt>
      <dd className="truncate text-right text-ink">{value}</dd>
    </div>
  );
}
