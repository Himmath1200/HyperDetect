'use client';

import { usePathname } from 'next/navigation';
import { useEffect, useState } from 'react';
import { Button, Chip, Field, GhostButton, Modal, Notice, TextArea } from './ui';
import { WarnIcon } from './icons';
import { useApp } from '@/state/AppProvider';
import { submit, type FeedbackDraft } from '@/lib/feedback';
import { APP_VERSION, CONTACT_EMAIL } from '@/lib/config';
import { FEEDBACK_CATEGORIES, type FeedbackCategory } from '@/lib/types';

/**
 * "Send feedback" dialog.
 *
 * Reachable from the profile menu and from Settings. It captures the route and
 * the scan being viewed automatically, because the single most useful thing a
 * report can carry is where the operator was standing when they wrote it — and
 * nobody types that in by hand.
 */

const MAX_MESSAGE = 1200;

export function FeedbackDialog({
  open,
  onClose,
  scanId,
}: {
  open: boolean;
  onClose: () => void;
  scanId?: string;
}) {
  const { profile, cloudEnabled } = useApp();
  const pathname = usePathname();

  const [category, setCategory] = useState<FeedbackCategory>('bug');
  const [rating, setRating] = useState(0);
  const [message, setMessage] = useState('');
  const [email, setEmail] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [state, setState] = useState<'idle' | 'busy' | 'sent' | 'queued'>('idle');
  const [queuedReason, setQueuedReason] = useState<string | null>(null);

  // Reset on each open so a previous submission's thank-you never greets the
  // next one, and so the prefilled address follows a changed account.
  useEffect(() => {
    if (!open) return;
    setCategory('bug');
    setRating(0);
    setMessage('');
    setEmail(profile?.email ?? '');
    setError(null);
    setState('idle');
    setQueuedReason(null);
  }, [open, profile?.email]);

  async function send() {
    if (message.trim().length < 10) {
      setError('Tell us a little more — at least a sentence.');
      return;
    }

    setError(null);
    setState('busy');

    const draft: FeedbackDraft = {
      category,
      rating,
      message,
      email,
      name: profile?.fullName ?? '',
      scanId,
      route: pathname ?? '',
    };

    const result = await submit(draft, profile?.uid?.startsWith('local-') ? null : (profile?.uid ?? null));

    if (result.delivered) {
      setState('sent');
    } else {
      setQueuedReason(result.reason);
      setState('queued');
    }
  }

  const done = state === 'sent' || state === 'queued';

  return (
    <Modal
      open={open}
      onClose={onClose}
      eyebrow="Operator feedback"
      title={done ? 'Thanks — that helps' : 'Send feedback'}
      footer={
        done ? (
          <GhostButton accent="cyan" onClick={onClose}>
            Close
          </GhostButton>
        ) : (
          <>
            <GhostButton onClick={onClose}>Cancel</GhostButton>
            <Button onClick={send} loading={state === 'busy'} className="h-11 px-6">
              Send
            </Button>
          </>
        )
      }
    >
      {done ? (
        <div className="flex flex-col gap-4">
          <p className="text-sm leading-relaxed text-ink-soft">
            {state === 'sent'
              ? 'Your report reached the team. Detection-quality notes are the ones that change the model, so they are read first.'
              : 'Your report is saved in this browser and will be sent the next time a cloud session is available.'}
          </p>

          {state === 'queued' ? (
            <Notice accent="warn">
              <WarnIcon className="h-4 w-4 shrink-0" />
              <span>Not delivered yet — {queuedReason ?? 'no cloud session.'}</span>
            </Notice>
          ) : null}

          <p className="readout text-ink-faint">
            Filed under {FEEDBACK_CATEGORIES.find((c) => c.id === category)?.label}
            {scanId ? ` · scan ${scanId.slice(0, 8).toUpperCase()}` : ''}
          </p>

          <ContactLine />
        </div>
      ) : (
        <div className="flex flex-col gap-6">
          <div>
            <p className="label-eyebrow text-ink-soft">What is this about?</p>
            <div className="mt-3 flex flex-col gap-2">
              {FEEDBACK_CATEGORIES.map((entry) => {
                const selected = category === entry.id;
                return (
                  <button
                    key={entry.id}
                    type="button"
                    aria-pressed={selected}
                    onClick={() => setCategory(entry.id)}
                    className={`rounded-xl border px-4 py-3 text-left transition-colors ${
                      selected
                        ? 'border-cyan bg-cyan/[0.06]'
                        : 'border-edge bg-surface-sunken hover:border-edge'
                    }`}
                  >
                    <span className={`text-sm font-semibold ${selected ? 'text-cyan' : 'text-ink'}`}>
                      {entry.label}
                    </span>
                    <span className="mt-1 block text-xs text-ink-faint">{entry.hint}</span>
                  </button>
                );
              })}
            </div>
          </div>

          <StarRating value={rating} onChange={setRating} />

          <TextArea
            label="Your notes"
            value={message}
            onChange={setMessage}
            maxLength={MAX_MESSAGE}
            error={error}
            placeholder="What happened, what you expected, and anything we would need to reproduce it."
          />

          <Field
            label="Reply address (optional)"
            value={email}
            onChange={setEmail}
            type="email"
            autoComplete="email"
            placeholder="you@organisation.com"
          />

          <div className="rounded-xl border border-edge-soft bg-surface-sunken px-4 py-3">
            <p className="label-eyebrow text-ink-soft">Attached automatically</p>
            <div className="mt-3 flex flex-wrap gap-2">
              <Chip accent="faint">route {pathname}</Chip>
              {scanId ? <Chip accent="cyan">scan {scanId.slice(0, 8).toUpperCase()}</Chip> : null}
              <Chip accent="faint">app version</Chip>
              <Chip accent="faint">browser</Chip>
              {!cloudEnabled ? <Chip accent="warn">local queue</Chip> : null}
            </div>
            <p className="mt-3 text-[11px] leading-relaxed text-ink-faint">
              No imagery and no scan pixels are sent — only the identifier, so the team can look up
              the record you were viewing.
            </p>
          </div>

          <ContactLine />
        </div>
      )}
    </Modal>
  );
}

/**
 * The direct address, offered alongside the form. Email is the route that works
 * when the database does not, and the only one that can carry an attachment.
 */
function ContactLine() {
  return (
    <p className="text-[11px] leading-relaxed text-ink-faint">
      Need to attach a file, or prefer a reply thread? Write to{' '}
      <a
        href={`mailto:${CONTACT_EMAIL}?subject=${encodeURIComponent(
          `HyperDetect AI v${APP_VERSION} — feedback`,
        )}`}
        className="font-mono text-cyan underline underline-offset-2"
      >
        {CONTACT_EMAIL}
      </a>
      .
    </p>
  );
}

/** Five stars, clearable by clicking the current value again. */
function StarRating({ value, onChange }: { value: number; onChange: (value: number) => void }) {
  return (
    <div>
      <p className="label-eyebrow text-ink-soft">How is the console working for you?</p>
      <div className="mt-3 flex items-center gap-2" role="group" aria-label="Rating out of five">
        {[1, 2, 3, 4, 5].map((star) => {
          const filled = star <= value;
          return (
            <button
              key={star}
              type="button"
              aria-label={`${star} out of 5`}
              aria-pressed={filled}
              onClick={() => onChange(value === star ? 0 : star)}
              className={`transition-colors ${filled ? 'text-warn' : 'text-ink-faint hover:text-ink-soft'}`}
            >
              <svg viewBox="0 0 24 24" className="h-7 w-7" fill={filled ? 'currentColor' : 'none'} stroke="currentColor" strokeWidth="1.5" aria-hidden>
                <path
                  d="M12 3.5l2.6 5.6 6.1.8-4.5 4.2 1.2 6-5.4-3-5.4 3 1.2-6L3.3 9.9l6.1-.8L12 3.5Z"
                  strokeLinejoin="round"
                />
              </svg>
            </button>
          );
        })}
        <span className="ml-2 readout text-ink-faint">
          {value === 0 ? 'not rated' : `${value}/5`}
        </span>
      </div>
    </div>
  );
}
