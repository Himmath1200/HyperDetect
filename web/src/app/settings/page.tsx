'use client';

import { useRouter } from 'next/navigation';
import { useEffect, useState } from 'react';
import Link from 'next/link';
import { AppShell, PageHeading, PersonIcon, SparkIcon, WarnIcon } from '@/components/AppShell';
import { ChatIcon, InfoIcon } from '@/components/icons';
import {
  Card,
  Chip,
  Divider,
  Eyebrow,
  GhostButton,
  MetricTile,
  Notice,
  ToggleRow,
} from '@/components/ui';
import { EditProfileDialog } from '@/components/EditProfileDialog';
import { ThemeChooser } from '@/components/ThemeSwitch';
import { FeedbackDialog } from '@/components/FeedbackDialog';
import { useApp } from '@/state/AppProvider';
import { ARCHITECTURES, type ModelArchitectureId } from '@/lib/types';
import { isFirebaseConfigured, publicConfig } from '@/lib/config';
import { localSizeBytes } from '@/lib/scanStore';
import { flushPending, pendingCount } from '@/lib/feedback';

/**
 * Profile, model parameters and data management on one page.
 *
 * The credentials block is deliberately explicit: an operator should see at a
 * glance whether Gemini and Firebase are wired up, rather than discovering it
 * when a feature silently does nothing.
 */
export default function SettingsPage() {
  const router = useRouter();
  const { profile, settings, updateSettings, stats, clearScans, logOut, warning, cloudEnabled } =
    useApp();

  const [cacheBytes, setCacheBytes] = useState(0);
  const [geminiReady, setGeminiReady] = useState<boolean | null>(null);
  const [editing, setEditing] = useState(false);
  const [feedback, setFeedback] = useState(false);
  const [queued, setQueued] = useState(0);

  useEffect(() => {
    setCacheBytes(localSizeBytes());
  }, [stats.totalScans]);

  // The Gemini key is server-side, so the browser cannot inspect it directly —
  // ask the route whether it is configured instead of guessing.
  useEffect(() => {
    fetch('/api/report', { method: 'POST', body: '{}' })
      .then((response) => setGeminiReady(response.status !== 503))
      .catch(() => setGeminiReady(false));
  }, []);

  // Anything written while offline is retried once, quietly, on the page that
  // owns feedback — so a queued report is not stranded until the next submission.
  useEffect(() => {
    if (!profile?.uid || profile.uid.startsWith('local-')) {
      setQueued(pendingCount());
      return;
    }
    void flushPending(profile.uid).then(() => setQueued(pendingCount()));
  }, [profile?.uid, feedback]);

  const sensitivity = Math.round((1 - settings.confidenceThreshold) * 100);

  return (
    <AppShell>
      <PageHeading
        eyebrow="System configuration"
        title="Settings"
        subtitle="Configure your analysis interface and data protocols."
        actions={
          <GhostButton
            accent="alert"
            onClick={async () => {
              await logOut();
              router.replace('/login');
            }}
          >
            Sign Out
          </GhostButton>
        }
      />

      {warning ? (
        <Notice accent="warn" className="mb-6">
          <WarnIcon className="h-4 w-4 shrink-0" />
          <span>{warning}</span>
        </Notice>
      ) : null}

      <div className="grid gap-6 lg:grid-cols-[1fr_1.4fr]">
        <div className="flex flex-col gap-6">
          <Card>
            <div className="flex items-center gap-4">
              <span className="flex h-16 w-16 shrink-0 items-center justify-center overflow-hidden rounded-full border-2 border-cyan/50 bg-surface-raised text-ink-soft">
                {profile?.avatarUrl ? (
                  // eslint-disable-next-line @next/next/no-img-element -- a data:
                  // or provider-hosted URL; next/image needs a loader for both.
                  <img src={profile.avatarUrl} alt="" className="h-full w-full object-cover" />
                ) : (
                  <PersonIcon className="h-7 w-7" />
                )}
              </span>
              <div className="min-w-0">
                <p className="label-eyebrow text-cyan">{profile?.credential}</p>
                <p className="mt-1.5 truncate text-xl font-bold text-ink">{profile?.fullName}</p>
                <p className="truncate font-mono text-[11px] text-ink-faint">{profile?.email}</p>
              </div>
            </div>

            <div className="mt-5 flex flex-wrap gap-2">
              <Chip accent="faint">{profile?.role}</Chip>
              <Chip accent="cyan" filled>
                Auth level {profile?.authLevel}
              </Chip>
              {profile?.organization ? <Chip accent="faint">{profile.organization}</Chip> : null}
              {!cloudEnabled ? <Chip accent="warn">local session</Chip> : null}
            </div>

            <div className="mt-5">
              <p className="label-eyebrow text-ink-soft">Interests</p>
              {profile?.interests?.length ? (
                <div className="mt-2.5 flex flex-wrap gap-2">
                  {profile.interests.map((interest) => (
                    <Chip key={interest} accent="violet">
                      {interest}
                    </Chip>
                  ))}
                </div>
              ) : (
                <p className="mt-2 text-xs text-ink-faint">
                  None set. Add the survey domains you work in.
                </p>
              )}
            </div>

            <GhostButton accent="cyan" className="mt-5 w-full" onClick={() => setEditing(true)}>
              Edit profile
            </GhostButton>
          </Card>

          <div className="grid grid-cols-2 gap-4">
            <MetricTile label="Total scans" value={stats.totalScans} accent="cyan" />
            <MetricTile label="Anomalies" value={stats.anomaliesDetected} accent="alert" />
          </div>

          <Card>
            <Eyebrow accent="violet">Credentials</Eyebrow>
            <div className="mt-5 flex flex-col gap-4">
              <CredentialRow
                name="Gemini API"
                ok={geminiReady}
                detail={
                  geminiReady === null
                    ? 'checking…'
                    : geminiReady
                      ? 'server-side key active'
                      : 'GEMINI_API_KEY missing in .env.local'
                }
              />
              <Divider />
              <CredentialRow
                name="Firebase"
                ok={isFirebaseConfigured()}
                detail={
                  isFirebaseConfigured()
                    ? publicConfig.firebase.projectId
                    : 'NEXT_PUBLIC_FIREBASE_* not set'
                }
              />
              <Divider />
              <CredentialRow name="Detection model" ok={null} detail={publicConfig.model.url} />
            </div>

            <p className="mt-5 text-[11px] leading-relaxed text-ink-faint">
              The Gemini key lives only on the server and is added by{' '}
              <code className="text-cyan">/api/report</code>. It is never sent to this browser.
            </p>
          </Card>
        </div>

        <div className="flex flex-col gap-6">
          <Card>
            <Eyebrow accent="violet">Appearance</Eyebrow>
            <p className="mt-3 text-xs leading-relaxed text-ink-faint">
              Dark is built for low-light field work; light is easier in daylight and matches the
              exported PDF. Normal follows your operating system and changes with it.
            </p>
            <div className="mt-5">
              <ThemeChooser />
            </div>
          </Card>

          <Card>
            <Eyebrow accent="violet">Neural architecture</Eyebrow>
            <div className="mt-5 flex flex-col gap-3">
              {ARCHITECTURES.map((architecture) => {
                const selected = settings.architecture === architecture.id;
                return (
                  <button
                    key={architecture.id}
                    type="button"
                    onClick={() =>
                      updateSettings({ architecture: architecture.id as ModelArchitectureId })
                    }
                    aria-pressed={selected}
                    className={`rounded-2xl border p-4 text-left transition-colors ${
                      selected
                        ? 'border-cyan bg-cyan/[0.06]'
                        : 'border-edge bg-surface-sunken hover:border-edge'
                    }`}
                  >
                    <div className="flex items-center justify-between gap-3">
                      <span
                        className={`text-base font-bold ${selected ? 'text-cyan' : 'text-ink'}`}
                      >
                        {architecture.displayName}
                      </span>
                      <Chip accent={selected ? 'cyan' : 'faint'} filled={selected}>
                        {architecture.headlineMetric}
                      </Chip>
                    </div>
                    <p className="mt-2 text-xs leading-relaxed text-ink-soft">
                      {architecture.blurb}
                    </p>
                    <p className="mt-2 font-mono text-[10px] uppercase tracking-wider text-ink-faint">
                      {architecture.headlineMetricLabel} · {architecture.latencyMs}ms
                    </p>
                  </button>
                );
              })}
            </div>
          </Card>

          <Card>
            <div className="flex items-center justify-between">
              <Eyebrow accent="violet">Detection sensitivity</Eyebrow>
              <span className="text-2xl font-bold text-cyan">{sensitivity}%</span>
            </div>

            <input
              type="range"
              min={5}
              max={95}
              value={sensitivity}
              aria-label="Detection sensitivity"
              onChange={(event) =>
                updateSettings({ confidenceThreshold: 1 - Number(event.target.value) / 100 })
              }
              className="mt-5 w-full accent-cyan"
            />

            <div className="mt-2 flex justify-between font-mono text-[10px] uppercase tracking-wider text-ink-faint">
              <span>Coarse</span>
              <span>Precision</span>
            </div>

            <p className="mt-4 readout text-ink-faint">
              Equivalent confidence cutoff: {settings.confidenceThreshold.toFixed(2)}
            </p>
            <p className="mt-3 text-[11px] leading-relaxed text-ink-faint">
              Raising sensitivity surfaces weaker signals but increases false positives. For survey
              work start near 60%; for compliance inspection hold nearer 80%.
            </p>
          </Card>

          <div className="flex flex-col gap-3">
            <ToggleRow
              title="Auto-preprocessing"
              subtitle="Per-channel contrast stretch before inference"
              checked={settings.autoPreprocessing}
              onChange={(value) => updateSettings({ autoPreprocessing: value })}
              icon={<SparkIcon className="h-4 w-4" />}
            />
            <ToggleRow
              title="Cloud sync"
              subtitle={
                cloudEnabled
                  ? 'Upload completed scans to Firestore and Storage'
                  : 'Needs Firebase credentials in .env.local'
              }
              checked={settings.cloudSync && cloudEnabled}
              disabled={!cloudEnabled}
              accent="violet"
              onChange={(value) => updateSettings({ cloudSync: value })}
            />
            <ToggleRow
              title="Gemini Vision detection"
              subtitle="When no trained model is present, let Gemini find the anomalies. Uploads the frame to Google."
              checked={settings.geminiDetection}
              accent="violet"
              icon={<SparkIcon className="h-4 w-4" />}
              onChange={(value) => updateSettings({ geminiDetection: value })}
            />
            <ToggleRow
              title="AI reports"
              subtitle="Ask Gemini to interpret each completed scan"
              checked={settings.aiReports}
              accent="violet"
              onChange={(value) => updateSettings({ aiReports: value })}
            />
            <ToggleRow
              title="GPS tagging"
              subtitle="Attach a coordinate when the browser grants permission"
              checked={settings.geoTagging}
              onChange={(value) => updateSettings({ geoTagging: value })}
            />
          </div>

          <Card>
            <Eyebrow accent="violet">Data management</Eyebrow>
            <div className="mt-5 flex flex-wrap items-center justify-between gap-4">
              <div>
                <p className="text-sm text-ink">Clear local history</p>
                <p className="mt-1 readout text-ink-faint">
                  {(cacheBytes / 1024).toFixed(0)} KB in this browser
                </p>
              </div>
              <GhostButton
                accent="alert"
                onClick={() => {
                  clearScans();
                  setCacheBytes(0);
                }}
              >
                Clear
              </GhostButton>
            </div>
          </Card>

          <Card>
            <Eyebrow accent="violet">Feedback &amp; support</Eyebrow>
            <p className="mt-4 text-sm leading-relaxed text-ink-soft">
              Missed anomalies and false positives are what move the model. Send them with the scan
              you were looking at and they arrive with the context already attached.
            </p>

            {queued > 0 ? (
              <Notice accent="warn" className="mt-4">
                <WarnIcon className="h-4 w-4 shrink-0" />
                <span>
                  {queued} report{queued === 1 ? '' : 's'} queued in this browser — they send once a
                  cloud session is available.
                </span>
              </Notice>
            ) : null}

            <div className="mt-5 flex flex-wrap gap-3">
              <GhostButton accent="violet" onClick={() => setFeedback(true)}>
                <ChatIcon className="h-4 w-4" />
                Send feedback
              </GhostButton>
              <Link href="/about">
                <GhostButton>
                  <InfoIcon className="h-4 w-4" />
                  About us
                </GhostButton>
              </Link>
            </div>
          </Card>
        </div>
      </div>

      <EditProfileDialog open={editing} onClose={() => setEditing(false)} />
      <FeedbackDialog open={feedback} onClose={() => setFeedback(false)} />
    </AppShell>
  );
}

function CredentialRow({
  name,
  ok,
  detail,
}: {
  name: string;
  ok: boolean | null;
  detail: string;
}) {
  return (
    <div className="flex items-center justify-between gap-4">
      <div className="min-w-0">
        <p className="text-sm text-ink">{name}</p>
        <p className="mt-1 truncate readout text-ink-faint">{detail}</p>
      </div>
      <Chip accent={ok === null ? 'faint' : ok ? 'ok' : 'warn'} filled>
        {ok === null ? 'info' : ok ? 'configured' : 'missing'}
      </Chip>
    </div>
  );
}
