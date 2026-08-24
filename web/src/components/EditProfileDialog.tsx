'use client';

import { useEffect, useRef, useState } from 'react';
import { Button, Chip, Field, GhostButton, Modal, Notice } from './ui';
import { PersonIcon, WarnIcon } from './icons';
import { useApp } from '@/state/AppProvider';
import { AvatarError, fileToAvatar, formatBytes } from '@/lib/avatar';
import { INTEREST_OPTIONS, MAX_INTERESTS } from '@/lib/types';

/**
 * Edit-profile pop-up.
 *
 * Photo, the fields an operator owns, and the survey domains they work in.
 * Email and uid stay read-only — they come from the auth provider, and letting
 * somebody retype the address in a profile form would desynchronise it from the
 * account they actually sign in with.
 *
 * Nothing is written until Save, including the photo: picking a file only
 * updates the preview, so backing out of the dialog really does back out.
 */
export function EditProfileDialog({ open, onClose }: { open: boolean; onClose: () => void }) {
  const { profile, updateOperatorProfile, cloudEnabled } = useApp();

  const [fullName, setFullName] = useState('');
  const [organization, setOrganization] = useState('');
  const [role, setRole] = useState('');
  const [credential, setCredential] = useState('');
  const [avatarUrl, setAvatarUrl] = useState('');
  const [avatarBytes, setAvatarBytes] = useState<number | null>(null);
  const [interests, setInterests] = useState<string[]>([]);
  const [customInterest, setCustomInterest] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [photoError, setPhotoError] = useState<string | null>(null);
  const [processing, setProcessing] = useState(false);
  const [saving, setSaving] = useState(false);

  const fileInput = useRef<HTMLInputElement>(null);

  useEffect(() => {
    if (!open || !profile) return;
    setFullName(profile.fullName);
    setOrganization(profile.organization);
    setRole(profile.role);
    setCredential(profile.credential);
    setAvatarUrl(profile.avatarUrl);
    setAvatarBytes(null);
    setInterests(profile.interests ?? []);
    setCustomInterest('');
    setError(null);
    setPhotoError(null);
    setProcessing(false);
    setSaving(false);
  }, [open, profile]);

  async function pickPhoto(file: File | undefined) {
    if (!file) return;
    setPhotoError(null);
    setProcessing(true);
    try {
      const result = await fileToAvatar(file);
      setAvatarUrl(result.dataUrl);
      setAvatarBytes(result.bytes);
    } catch (failure) {
      // An AvatarError is something the operator can act on; anything else is
      // ours and gets a generic line rather than a stack trace in the UI.
      setPhotoError(
        failure instanceof AvatarError ? failure.message : 'That image could not be processed.',
      );
    } finally {
      setProcessing(false);
      // Clear the input so re-picking the same file fires `change` again.
      if (fileInput.current) fileInput.current.value = '';
    }
  }

  function toggleInterest(value: string) {
    setInterests((current) =>
      current.includes(value)
        ? current.filter((entry) => entry !== value)
        : current.length >= MAX_INTERESTS
          ? current
          : [...current, value],
    );
  }

  function addCustomInterest() {
    const value = customInterest.trim();
    if (!value) return;
    // Case-insensitive match, so "water quality" does not join "Water quality".
    const exists = interests.some((entry) => entry.toLowerCase() === value.toLowerCase());
    if (exists || interests.length >= MAX_INTERESTS) {
      setCustomInterest('');
      return;
    }
    setInterests((current) => [...current, value.slice(0, 40)]);
    setCustomInterest('');
  }

  async function save() {
    if (!fullName.trim()) {
      setError('Identity designation is required.');
      return;
    }

    setError(null);
    setSaving(true);

    const failure = await updateOperatorProfile({
      fullName: fullName.trim(),
      organization: organization.trim(),
      role: role.trim() || 'Operator',
      credential: credential.trim() || 'Spectral Analysis Authorization',
      avatarUrl,
      interests,
    });

    setSaving(false);
    if (failure) {
      setError(failure);
      return;
    }
    onClose();
  }

  const full = interests.length >= MAX_INTERESTS;

  return (
    <Modal
      open={open}
      onClose={onClose}
      eyebrow="Operator record"
      title="Edit profile"
      footer={
        <>
          <GhostButton onClick={onClose}>Cancel</GhostButton>
          <Button onClick={save} loading={saving} disabled={processing} className="h-11 px-6">
            Save
          </Button>
        </>
      }
    >
      <div className="flex flex-col gap-6">
        {error ? (
          <Notice accent="alert">
            <WarnIcon className="h-4 w-4 shrink-0" />
            <span>{error}</span>
          </Notice>
        ) : null}

        {/* ---- Photo ---- */}
        <div>
          <p className="label-eyebrow text-ink-soft">Photo</p>

          <div className="mt-3 flex items-center gap-5">
            <span className="flex h-20 w-20 shrink-0 items-center justify-center overflow-hidden rounded-full border-2 border-cyan/40 bg-surface-raised text-ink-faint">
              {avatarUrl ? (
                // eslint-disable-next-line @next/next/no-img-element -- a data: or
                // provider-hosted URL; next/image would need a loader for both.
                <img src={avatarUrl} alt="" className="h-full w-full object-cover" />
              ) : (
                <PersonIcon className="h-9 w-9" />
              )}
            </span>

            <div className="min-w-0 flex-1">
              <div className="flex flex-wrap gap-2">
                <GhostButton
                  accent="cyan"
                  disabled={processing}
                  onClick={() => fileInput.current?.click()}
                >
                  {processing ? 'Processing…' : avatarUrl ? 'Change photo' : 'Upload photo'}
                </GhostButton>

                {avatarUrl ? (
                  <GhostButton
                    accent="alert"
                    disabled={processing}
                    onClick={() => {
                      setAvatarUrl('');
                      setAvatarBytes(null);
                      setPhotoError(null);
                    }}
                  >
                    Remove
                  </GhostButton>
                ) : null}
              </div>

              <p className="mt-2.5 text-[11px] leading-relaxed text-ink-faint">
                {avatarBytes !== null
                  ? `Cropped square and downscaled to 256px — ${formatBytes(avatarBytes)}. Not saved until you press Save.`
                  : 'JPEG, PNG, WebP or GIF. Centre-cropped to a square and downscaled in your browser before it is stored.'}
              </p>
            </div>
          </div>

          <input
            ref={fileInput}
            type="file"
            accept="image/*"
            className="hidden"
            onChange={(event) => void pickPhoto(event.target.files?.[0])}
          />

          {photoError ? (
            <Notice accent="warn" className="mt-3">
              <WarnIcon className="h-4 w-4 shrink-0" />
              <span>{photoError}</span>
            </Notice>
          ) : null}
        </div>

        {/* ---- Identity ---- */}
        <Field label="Identity designation" value={fullName} onChange={setFullName} autoComplete="name" />
        <Field
          label="Organisation"
          value={organization}
          onChange={setOrganization}
          autoComplete="organization"
          placeholder="Field unit or institution"
        />
        <Field label="Role" value={role} onChange={setRole} placeholder="Senior ML Architect" />
        <Field
          label="Credential"
          value={credential}
          onChange={setCredential}
          placeholder="Spectral Analysis Authorization"
        />

        {/* ---- Interests ---- */}
        <div>
          <div className="flex items-baseline justify-between gap-3">
            <p className="label-eyebrow text-ink-soft">Interests</p>
            <span className="readout text-ink-faint">
              {interests.length}/{MAX_INTERESTS}
            </span>
          </div>

          <p className="mt-2 text-[11px] leading-relaxed text-ink-faint">
            The survey domains you work in. Tap to choose, or type your own.
          </p>

          <div className="mt-3 flex flex-wrap gap-2">
            {INTEREST_OPTIONS.map((option) => {
              const selected = interests.includes(option);
              return (
                <button
                  key={option}
                  type="button"
                  aria-pressed={selected}
                  disabled={!selected && full}
                  onClick={() => toggleInterest(option)}
                  className={`rounded-full border px-3.5 py-1.5 text-xs transition-colors ${
                    selected
                      ? 'border-cyan bg-cyan/10 text-cyan'
                      : full
                        ? 'cursor-not-allowed border-edge text-ink-faint opacity-50'
                        : 'border-edge bg-surface-sunken text-ink-soft hover:border-cyan/40 hover:text-ink'
                  }`}
                >
                  {option}
                </button>
              );
            })}
          </div>

          {/* Anything the operator adds that is not in the suggested list. */}
          {interests.filter((entry) => !INTEREST_OPTIONS.includes(entry)).length > 0 ? (
            <div className="mt-3 flex flex-wrap gap-2">
              {interests
                .filter((entry) => !INTEREST_OPTIONS.includes(entry))
                .map((entry) => (
                  <button
                    key={entry}
                    type="button"
                    onClick={() => toggleInterest(entry)}
                    aria-label={`Remove ${entry}`}
                    className="inline-flex items-center gap-2 rounded-full border border-violet bg-violet/10 px-3.5 py-1.5 text-xs text-violet transition-colors hover:bg-violet/20"
                  >
                    {entry}
                    <svg viewBox="0 0 24 24" className="h-3 w-3" fill="none" stroke="currentColor" strokeWidth="2.4" aria-hidden>
                      <path d="M6 6l12 12M18 6L6 18" strokeLinecap="round" />
                    </svg>
                  </button>
                ))}
            </div>
          ) : null}

          <div className="mt-4 flex gap-2">
            <input
              type="text"
              value={customInterest}
              maxLength={40}
              disabled={full}
              placeholder={full ? `Limit of ${MAX_INTERESTS} reached` : 'Add your own…'}
              onChange={(event) => setCustomInterest(event.target.value)}
              onKeyDown={(event) => {
                // Enter adds the tag; without this it submits nothing and the
                // operator assumes the field is broken.
                if (event.key === 'Enter') {
                  event.preventDefault();
                  addCustomInterest();
                }
              }}
              aria-label="Add an interest"
              className="min-w-0 flex-1 rounded-xl border border-edge bg-surface-sunken px-4 py-2.5 text-sm text-ink placeholder:text-ink-faint transition-colors focus:border-cyan disabled:opacity-60"
            />
            <GhostButton onClick={addCustomInterest} disabled={full || !customInterest.trim()}>
              Add
            </GhostButton>
          </div>
        </div>

        {/* ---- Fixed by the account ---- */}
        <div className="rounded-xl border border-edge-soft bg-surface-sunken px-4 py-3">
          <p className="label-eyebrow text-ink-soft">Fixed by your account</p>
          <dl className="mt-3 flex flex-col gap-2 readout">
            <div className="flex items-center justify-between gap-4">
              <dt className="text-ink-faint">Email</dt>
              <dd className="truncate text-ink">{profile?.email || '—'}</dd>
            </div>
            <div className="flex items-center justify-between gap-4">
              <dt className="text-ink-faint">Operator ID</dt>
              <dd className="truncate text-ink">{profile?.uid.slice(0, 16) ?? '—'}</dd>
            </div>
            <div className="flex items-center justify-between gap-4">
              <dt className="text-ink-faint">Auth level</dt>
              <dd className="text-ink">{profile?.authLevel ?? '—'}</dd>
            </div>
          </dl>
        </div>

        {!cloudEnabled ? (
          <Notice accent="warn">
            <WarnIcon className="h-4 w-4 shrink-0" />
            <span>Local session — these edits stay in this browser and do not sync.</span>
          </Notice>
        ) : (
          <p className="text-[11px] leading-relaxed text-ink-faint">
            Your photo is stored on your own record in the database, not on a public URL.{' '}
            <Chip accent="faint">users/{profile?.uid.slice(0, 8)}…</Chip>
          </p>
        )}
      </div>
    </Modal>
  );
}
