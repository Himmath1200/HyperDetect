/**
 * Inline icon set.
 *
 * Kept in its own module — rather than beside the shell that first needed them —
 * so a leaf component can reach for an icon without importing the shell and
 * closing an import cycle back on itself. `AppShell` re-exports these, so the
 * older `from '@/components/AppShell'` import sites still resolve.
 *
 * Drawn by hand at 24×24 so the product carries no icon dependency.
 */

export type IconProps = { className?: string };

export function GridIcon({ className }: IconProps) {
  return (
    <svg viewBox="0 0 24 24" fill="currentColor" className={className} aria-hidden>
      <rect x="3" y="3" width="7" height="7" rx="1.5" />
      <rect x="14" y="3" width="7" height="7" rx="1.5" />
      <rect x="3" y="14" width="7" height="7" rx="1.5" />
      <rect x="14" y="14" width="7" height="7" rx="1.5" />
    </svg>
  );
}

export function HomeIcon({ className }: IconProps) {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" className={className} aria-hidden>
      <rect x="2.5" y="5" width="19" height="13" rx="2.5" />
      <path d="M9 21h6" />
    </svg>
  );
}

export function UploadIcon({ className }: IconProps) {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" className={className} aria-hidden>
      <path d="M6 18a4 4 0 0 1-.7-7.94A5.5 5.5 0 0 1 16.5 8.5a3.5 3.5 0 0 1 1 6.86" strokeLinecap="round" />
      <path d="M12 12v8m0-8-3 3m3-3 3 3" strokeLinecap="round" strokeLinejoin="round" />
    </svg>
  );
}

export function ChartIcon({ className }: IconProps) {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" className={className} aria-hidden>
      <rect x="3" y="3" width="18" height="18" rx="2.5" />
      <path d="M8 16v-4m4 4V8m4 8v-6" strokeLinecap="round" />
    </svg>
  );
}

export function PersonIcon({ className }: IconProps) {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" className={className} aria-hidden>
      <circle cx="12" cy="9" r="3.2" />
      <path d="M5.5 19.5a6.8 6.8 0 0 1 13 0" strokeLinecap="round" />
      <circle cx="12" cy="12" r="9.2" />
    </svg>
  );
}

export function WarnIcon({ className }: IconProps) {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" className={className} aria-hidden>
      <path d="M12 3.5 22 20H2L12 3.5Z" strokeLinejoin="round" />
      <path d="M12 10v4m0 3h.01" strokeLinecap="round" />
    </svg>
  );
}

export function SparkIcon({ className }: IconProps) {
  return (
    <svg viewBox="0 0 24 24" fill="currentColor" className={className} aria-hidden>
      <path d="M12 2l1.9 5.6L19.5 9.5 13.9 11.4 12 17l-1.9-5.6L4.5 9.5l5.6-1.9L12 2Z" />
      <path d="M19 15l.9 2.6 2.6.9-2.6.9L19 22l-.9-2.6-2.6-.9 2.6-.9L19 15Z" />
    </svg>
  );
}

export function InfoIcon({ className }: IconProps) {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" className={className} aria-hidden>
      <circle cx="12" cy="12" r="9.2" />
      <path d="M12 11v5.5m0-9h.01" strokeLinecap="round" />
    </svg>
  );
}

/** Page-with-lines glyph used by the PDF export actions. */
export function DocumentIcon({ className }: IconProps) {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" className={className} aria-hidden>
      <path d="M14 2.8H7a2 2 0 0 0-2 2v14.4a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V7.8L14 2.8Z" strokeLinejoin="round" />
      <path d="M14 2.8v5h5M8.5 13h7M8.5 16.5h4.5" strokeLinecap="round" />
    </svg>
  );
}

/** Speech bubble, for the feedback entry points. */
export function ChatIcon({ className }: IconProps) {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" className={className} aria-hidden>
      <path
        d="M20.5 12.4c0 4-3.8 7.2-8.5 7.2a10 10 0 0 1-2.6-.34L4 21.2l1.5-3.7A6.8 6.8 0 0 1 3.5 12.4c0-4 3.8-7.2 8.5-7.2s8.5 3.2 8.5 7.2Z"
        strokeLinejoin="round"
      />
    </svg>
  );
}

/** Sun — the light theme. */
export function SunIcon({ className }: IconProps) {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" className={className} aria-hidden>
      <circle cx="12" cy="12" r="4" />
      <path
        d="M12 2.6v2.2M12 19.2v2.2M21.4 12h-2.2M4.8 12H2.6M18.6 5.4l-1.6 1.6M7 17l-1.6 1.6M18.6 18.6 17 17M7 7 5.4 5.4"
        strokeLinecap="round"
      />
    </svg>
  );
}

/** Moon — the dark theme. */
export function MoonIcon({ className }: IconProps) {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" className={className} aria-hidden>
      <path d="M20 13.4A8.2 8.2 0 0 1 10.6 4a8.2 8.2 0 1 0 9.4 9.4Z" strokeLinejoin="round" />
    </svg>
  );
}

/** Display — "normal", meaning whatever the operating system is set to. */
export function MonitorIcon({ className }: IconProps) {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" className={className} aria-hidden>
      <rect x="2.6" y="4" width="18.8" height="12.6" rx="2" />
      <path d="M9 20.4h6M12 16.6v3.8" strokeLinecap="round" />
    </svg>
  );
}

/** Envelope — the contact address. */
export function MailIcon({ className }: IconProps) {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" className={className} aria-hidden>
      <rect x="2.6" y="4.8" width="18.8" height="14.4" rx="2.4" />
      <path d="m3.4 7 7.5 5.4a2 2 0 0 0 2.2 0L20.6 7" strokeLinecap="round" />
    </svg>
  );
}

/**
 * WhatsApp's glyph — the handset-in-a-bubble, drawn as a single filled path so
 * it reads correctly at 16px. Inherits `currentColor` rather than carrying
 * WhatsApp's brand green, so it sits in both themes.
 */
export function WhatsAppIcon({ className }: IconProps) {
  return (
    <svg viewBox="0 0 24 24" fill="currentColor" className={className} aria-hidden>
      <path d="M12.04 2C6.6 2 2.18 6.42 2.18 11.86c0 1.74.46 3.44 1.32 4.94L2.1 22l5.35-1.4a9.86 9.86 0 0 0 4.59 1.17h.01c5.43 0 9.85-4.42 9.85-9.86 0-2.63-1.02-5.11-2.88-6.97A9.79 9.79 0 0 0 12.04 2Zm0 1.83c2.14 0 4.15.83 5.67 2.35a7.98 7.98 0 0 1 2.35 5.68c0 4.43-3.6 8.03-8.03 8.03a8.2 8.2 0 0 1-4.18-1.14l-.3-.18-3.1.81.83-3.02-.2-.31a8.15 8.15 0 0 1-1.25-4.36c0-4.42 3.6-8.02 8.03-8.02h.18Z" />
      <path d="M8.66 7.28c-.19-.42-.38-.43-.56-.44l-.48-.01c-.17 0-.44.06-.67.31-.23.25-.88.86-.88 2.1s.9 2.44 1.03 2.6c.13.17 1.74 2.79 4.3 3.8 2.13.84 2.56.67 3.03.63.46-.04 1.5-.61 1.71-1.21.21-.6.21-1.11.15-1.21-.06-.11-.23-.17-.48-.29-.25-.13-1.5-.74-1.73-.82-.23-.09-.4-.13-.57.12-.17.25-.65.82-.8.99-.14.17-.29.19-.54.06-.25-.12-1.07-.39-2.04-1.25-.75-.67-1.26-1.5-1.41-1.75-.15-.25-.02-.38.11-.51.11-.11.25-.29.38-.44.12-.15.16-.25.25-.42.08-.17.04-.32-.02-.44-.06-.13-.55-1.38-.78-1.88Z" />
    </svg>
  );
}
