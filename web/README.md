# HyperDetect AI — Web Console

Browser client for the same hyperspectral anomaly-detection pipeline as the
Android app. Inference runs **in the browser** via ONNX Runtime Web; Gemini
reports are generated **server-side** so the API key never reaches a client.

Next.js 14 (App Router) · TypeScript · Tailwind · Firebase Web SDK.

---

## Quick start

```bash
cd web
npm install          # also copies the ONNX runtime into public/ort
npm run dev          # http://localhost:3000
```

The app is fully navigable with an unfilled `.env.local` — every missing
credential degrades a feature visibly instead of crashing (see §Degraded modes).

```bash
npm run build && npm start   # production
npm run typecheck            # tsc --noEmit
```

---

## Credentials — `web/.env.local`

Already present with placeholders. Restart the dev server after editing it.

The split matters:

| Prefix | Where it ends up | Use for |
|---|---|---|
| `NEXT_PUBLIC_*` | Inlined into the browser bundle — **public** | Firebase client config, model URL |
| everything else | Stays on the server | `GEMINI_API_KEY` |

```dotenv
# SERVER ONLY — never prefixed NEXT_PUBLIC_
GEMINI_API_KEY=PASTE_GEMINI_API_KEY_HERE
GEMINI_MODEL=gemini-2.0-flash

# Public client identifiers (Firebase console > Project settings > Your apps > Web)
NEXT_PUBLIC_FIREBASE_PROJECT_ID=hyperdetectai-46288
NEXT_PUBLIC_FIREBASE_API_KEY=PASTE_FIREBASE_WEB_API_KEY_HERE
NEXT_PUBLIC_FIREBASE_APP_ID=PASTE_FIREBASE_WEB_APP_ID_HERE
NEXT_PUBLIC_FIREBASE_MESSAGING_SENDER_ID=PASTE_SENDER_ID_HERE
NEXT_PUBLIC_FIREBASE_AUTH_DOMAIN=hyperdetectai-46288.firebaseapp.com
NEXT_PUBLIC_FIREBASE_DATABASE_URL=https://hyperdetectai-46288-default-rtdb.firebaseio.com
```

Register a **Web** app (not the Android one) in the Firebase console to get
these six values. The Android `google-services.json` will not work here.

> **Never put a service-account private key in this project.** Service accounts
> are server admin credentials that bypass every rule in `database.rules.json`. The
> values above are public client identifiers and are safe to ship.

---

## How detection actually works

There are three detection backends. The app picks the best one available and
**labels every result with which one ran**, so nobody has to guess how much to
trust a box.

| Backend | Needs | Confidence | Speed | Accuracy |
|---|---|---|---|---|
| **`onnx`** — trained YOLOv8 | A model in `public/models/` | Calibrated softmax | ~15ms, on-device | Best. Domain-specific, repeatable |
| **`gemini`** — Gemini Vision | Just `GEMINI_API_KEY` | **Self-reported by the model** | 1–3s, network | Good for triage. Not trained on your classes |
| **`demo`** — placeholders | Nothing | Meaningless | instant | None. Nothing looks at the pixels |

### Gemini Vision detection

Because a trained model is a large prerequisite — you need a labelled dataset
before you get a single real box — `POST /api/detect` runs Gemini over the frame
and returns bounding boxes. That gets you **real detection on real images with
nothing but an API key**.

#### Measured on a synthetic image with known ground truth

Three defects painted at known coordinates, then run through the live endpoint:

| Ground truth | Detected as | Box (x / y) | Δ |
|---|---|---|---|
| corrosion `x .67–.85  y .60–.83` | `corrosion_bloom` 0.90 | `.67–.85 / .59–.83` | ≤0.01 |
| moisture `x .09–.31  y .78–.97` | `moisture_ingress` 0.80 | `.09–.32 / .78–.97` | ≤0.01 |
| crack `x .11–.45  y .18–.52` | `structural_crack` ×2 | `.11–.51 / .20–.29`, `.35–.43 / .33–.50` | split along the branch |

All three found, none hallucinated, labels drawn from the project's own taxonomy.

#### Model choice and latency

`gemini-2.0-flash` was **retired by Google** during development — every call
returned 404. Measured replacements on this task:

| Model | Latency | Result |
|---|---|---|
| **`gemini-3.5-flash`** + `thinkingBudget: 0` | **2.6s** | All 3 defects, ground-truth boxes ← **in use** |
| `gemini-3.1-flash-lite` + `thinkingBudget: 0` | 10.3s | Same detections |
| `gemini-3.6-flash` | 45s | Same detections, but rejects `thinkingBudget: 0` |
| `gemini-2.5-flash` | — | Emitted malformed JSON against the schema |

Disabling extended thinking is a **17× speedup with no accuracy loss** — this is
perception, not deliberation.

To stop retirement breaking the app again,
[`gemini.server.ts`](src/lib/gemini.server.ts) retries down a fallback chain on
a 404/400 and reports which model actually answered. Credential errors (401/403)
do *not* retry, since no other model would fix them.

Be clear-eyed about the trade-off:

- The `confidence` value is the model's own estimate, **not a calibrated
  probability**. Two runs can disagree. Treat it as a rough ordering.
- It has no training on your anomaly taxonomy, so it finds what a general vision
  model finds — visible cracking, corrosion, staining, deformation — not the
  subtle spectral signatures a fine-tuned model exists for.
- It uploads the frame to Google. That is why it is a **toggle in Settings**
  (`Gemini Vision detection`) rather than a silent default.

The analysis view shows a cyan **GEMINI VISION** banner for these results, the
history row carries a `gemini` chip, and the report prompt is told to reflect
the extra uncertainty in its CONFIDENCE section.

### For genuine accuracy, train a model

Gemini Vision is the bridge, not the destination. Repeatable, domain-specific
accuracy needs weights trained on your data:

```bash
pip install ultralytics

# 1. Label a dataset (Roboflow, CVAT, Label Studio) in YOLO format
# 2. Train
yolo detect train data=dataset.yaml model=yolov8n.pt epochs=100 imgsz=640
# 3. Export for the browser
yolo export model=runs/detect/train/weights/best.pt format=onnx imgsz=640 opset=12
# 4. Copy to web/public/models/hyperdetect_yolov8.onnx
```

Once that file exists the ONNX backend takes precedence automatically — no code
or config change — and the banners disappear because the results no longer need
a caveat.

---

## The detection model

`public/models/` ships `labels.txt` but **no model** — that is yours to train.

```bash
pip install ultralytics
yolo export model=runs/detect/train/weights/best.pt format=onnx imgsz=640 opset=12
# -> copy to web/public/models/hyperdetect_yolov8.onnx
```

Then replace `public/models/labels.txt` with your real class names, one per
line, **in training order** — the line index must match the class index the
model emits.

### Why ONNX here and `.tflite` on Android

TensorFlow Lite has no browser runtime. Both clients use the same weights and
the same output layout — `[1, 4 + numClasses, numAnchors]`, normalised
`cx, cy, w, h` then per-class scores — so the letterboxing, NMS and coordinate
mapping are the same algorithm in both.

### Without a model

`src/lib/detector.ts` HEAD-checks the model URL. If it is absent the pipeline
falls back to `demoDetect`, which produces deterministic boxes seeded from the
image dimensions. Every affected view carries a **SIMULATED** banner, and the
Gemini prompt is told to say so in its summary.

---

## Architecture

```
src/
├── app/
│   ├── page.tsx              Gateway — resolves auth state, then routes
│   ├── login|register/       Auth
│   ├── dashboard/            Operator overview
│   ├── upload/               Ingest + live 4-stage pipeline
│   ├── analysis/[id]/        Results: wipe compare, spectra, AI report
│   ├── history/              Search + filter
│   ├── settings/             Profile, model params, credentials, data
│   ├── telemetry/            Real runtime diagnostics
│   ├── knowledge/            Technical documentation
│   ├── about/                About us — pipeline, principles, stack
│   └── api/report/route.ts   Server-side Gemini proxy
├── components/
│   ├── AppShell.tsx          Top nav bar, mobile menu + tabs
│   ├── ProfileMenu.tsx       Header avatar pop-up
│   ├── EditProfileDialog.tsx Profile edit modal
│   ├── FeedbackDialog.tsx    Feedback modal
│   ├── ThemeSwitch.tsx       Dark / Light / Normal pickers
│   ├── SiteFooter.tsx        About-page footer: links + contact
│   ├── icons.tsx             Shared inline icon set
│   └── ui · charts · scanVisuals
├── lib/
│   ├── config.ts             publicConfig / serverConfig split
│   ├── types.ts              Domain model, shared shape with Android
│   ├── detector.ts           ONNX Runtime Web + demo fallback
│   ├── spectral.ts           Reflectance reconstruction, unmixing
│   ├── heatmap.ts            Gaussian confidence field
│   ├── scanEngine.ts         The 4-stage pipeline
│   ├── avatar.ts             Crop + downscale a picked profile photo
│   ├── pdfReport.ts          Printable scan / history reports
│   ├── feedback.ts           Local-first operator feedback
│   ├── palette.ts            Both themes; the one colour source of truth
│   ├── firebase.ts           Lazy, null-safe SDK singletons
│   └── scanStore.ts          Local-first history + cloud sync
└── state/
    ├── AppProvider.tsx       Session, settings, scans
    └── ThemeProvider.tsx     Active theme, resolved from the stored choice
```

### The pipeline

| Stage | What happens |
|---|---|
| **Data Ingestion** | Decode, bound to 1600px longest edge so a 108MP photo cannot OOM the tab |
| **Noise Reduction** | Per-channel contrast stretch |
| **CNN Analysis** | ONNX / Gemini Vision / demo detection, then spectral reconstruction over the region(s) actually flagged |
| **Heatmap Generation** | Gaussian field, screen-blended, ramped, composited |

Stages are real work units. Each progress callback fires when that step actually
completes, so a stall in inference stalls the UI rather than marching to 100%
over a stuck job.

Spectral reconstruction deliberately runs *after* detection, not before: it
profiles the union of whatever boxes got flagged rather than the whole frame.
Averaging an entire photo washes color out toward the same mid-tone regardless
of what's pictured, which made the reconstructed signature — and the material
clusters unmixed from it — read almost identically scan to scan. Reading only
the flagged pixels ties the result to what was actually found. A `NORMAL`
verdict (nothing detected) still falls back to profiling the full frame, since
there is no region to prefer.

**Cancelling a scan** — the Processing screen carries a **Cancel** button.
Cancelling doesn't just hide the progress UI; it aborts the underlying work via
an `AbortSignal` threaded through `scanEngine.analyze()` — including the
in-flight Gemini Vision network request, the slowest step — and drops you back
on the upload screen with the same file and preview still loaded, ready to
re-run or swap for a different image.

### An honest note on "hyperspectral"

A real cube carries hundreds of measured narrow bands. A browser receives a
three-channel image. `spectral.ts` **reconstructs** a plausible curve by
unmixing RGB through the response windows those channels approximate — useful
for triage, not a laboratory reading. The app states this on the analysis view
and in the Gemini prompt rather than hiding it. `analyzeCube()` takes genuinely
measured bands and skips reconstruction.

---

## Why ONNX Runtime is not bundled

Its package export map resolves either to an ESM file with top-level `import`
that the minifier rejects (`'import' cannot be used outside of module code` —
this fails `next build`), or to a bundle variant with 13MB of WASM inlined as
base64.

So `detector.ts` loads `/ort/ort.wasm.min.js` with a script tag at runtime and
reads `window.ort`. `scripts/copy-ort.mjs` places those assets in `public/ort/`
on `postinstall`. Nothing ORT-related enters the webpack graph, and the 13MB
kernel blob is fetched only by users who actually run a scan.

If in-browser inference reports the runtime is missing:

```bash
npm run copy-ort
```

---

## Degraded modes

| Missing | Behaviour | Where you see it |
|---|---|---|
| ONNX model | Deterministic placeholder detections | `SIMULATED RESULT` banner on Analysis |
| `GEMINI_API_KEY` | `/api/report` returns 503 with the reason | Settings → Credentials; report panel |
| Firebase config | Local-only session; scans stay in this browser | Banner on Login, Dashboard, Settings |
| Geolocation denied | Scan proceeds untagged | Metadata shows "Not tagged" |
| `public/ort/` empty | Falls back to demo detection | Telemetry → Active services |

---

## Data model

The web client persists to **Realtime Database only**. Note that the Android
client in `app/` is still on Firestore + Cloud Storage, so the two no longer
share a backend — a scan made on the phone does not appear here until the
Android side is migrated too (`ScanRepository.kt`).

```
users/{uid}                 OperatorProfile — incl. avatarUrl (data: URL for an
                            uploaded photo) and interests[]
scans/{uid}/{scanId}        ownerUid · createdAt · verdict · topConfidence
                            · anomalyCount · hasImage · latitude · longitude
                            · payload  (full ScanRecord as JSON, no imagery)
scanImages/{uid}/{scanId}   the frame as a data: URL
feedback/{uid}/{entryId}    FeedbackEntry — category · rating · message
                            · route · scanId · appVersion · userAgent
```

Ownership is the path itself — RTDB cannot filter a flat list by a field the way
Firestore can, so every record sits under its owner's uid.

Imagery lives in the sibling `scanImages` tree rather than inside the record.
The history list reads only `scans/{uid}`, so opening it does not pull down
every frame ever captured; `fetchImage()` retrieves one on demand when a scan
detail page has no local copy. Local history lives in `localStorage` and
survives a dropped connection — cloud sync is best-effort and retried.

Rules live in the repo root: `database.rules.json`. The `.indexOn: ["createdAt"]`
there is what keeps `orderByChild('createdAt')` server-side.

---

## Profile photos

There is no Cloud Storage in this project, so an uploaded photo is stored inline
on the operator's own record as a `data:` URL — the same approach `scanStore`
takes for scan imagery. That makes size the whole problem: a phone photo is
3–8MB, and a node that large would be re-read on every page load.

`lib/avatar.ts` therefore never lets the original reach the database. In the
browser it centre-crops to a square (a face is almost always mid-frame, and bars
around a circular avatar look broken), downscales to 256px, then steps JPEG
quality down until the result fits a 48KB budget. `database.rules.json` caps
`avatarUrl` at 200KB as a backstop, and each `interests` entry at 40 characters.

Nothing is written until Save — picking a file only updates the preview, so
cancelling the dialog really does cancel.

---

## Theming

Three choices, in Settings → Appearance and in the profile pop-up: **Dark**,
**Light**, and **Normal** (follow the operating system).

`lib/palette.ts` is the single source of truth for colour, and it feeds three
consumers so they cannot drift apart:

1. **Tailwind** — every token is `rgb(var(--c-x) / <alpha-value>)`, so existing
   opacity modifiers (`bg-cyan/10`, `border-edge/40`) keep working while the
   underlying colour swaps.
2. **The document** — `themeCss()` emits the `--c-*` custom properties into a
   `<style>` in the head, keyed on `:root` (dark) and `:root[data-theme='light']`.
3. **The charts** — an SVG presentation attribute cannot resolve `var()`, so
   `useThemeColors()` hands inline SVG the literal hex for the active theme.

`ThemeProvider` always writes an explicit `dark` or `light` onto
`<html data-theme>`; `system` is resolved in JavaScript, not in a media query,
so every consumer asks one question and gets one answer. A blocking inline
script applies the stored choice before first paint, which is why a light-theme
operator never sees a dark flash on reload — and why `<html>` carries
`suppressHydrationWarning`.

The light theme is not an inversion. The neon accents drop to deeper variants
(#22E6FF becomes #07778A) because bright cyan on white is about 1.6:1 contrast
and unreadable as a thin stroke or as text. Detection boxes are the deliberate
exception: they are drawn over arbitrary photography, not over an app surface,
so they stay saturated in both themes.

---

## Exporting a PDF

Analysis and History both carry an **Export PDF** action. `lib/pdfReport.ts`
builds a self-contained, light-on-white HTML document and hands it to the
browser's own print pipeline through a hidden iframe — an iframe rather than
`window.open` because popup blockers kill the second window, and the operator's
click would silently do nothing.

No PDF library is involved. The bundle gains nothing, the output stays
selectable text with real page breaks, and it works on a machine that cannot
reach an npm registry. "Save as PDF" in the print dialog names the file from the
document title.

- **Analysis** exports one scan: verdict, measurements, the frame, every
  detected region with normalised box coordinates, the spectral signature,
  material clusters, and the Gemini narrative when one exists. Material
  clusters are computed for every scan and still ship in this export even
  though the live analysis view no longer surfaces them as their own card —
  the on-screen read was judged not worth the space; the underlying data
  wasn't.
- **History** exports what is currently on screen — the filter and the search
  box are how an operator scopes a report — with a summary block on top.

A `demo` or `gemini` backed scan prints a **Provenance** block saying so. A
printed report outlives the screen it came from, so a placeholder result has to
declare itself on the page itself.

---

## Feedback

The profile pop-up, Settings and About all open the same feedback dialog. It
captures the current route and, when opened from a scan, that scan's id — the
most useful thing a report can carry is where the operator was standing when
they wrote it, and nobody types that in by hand. No imagery is sent.

`lib/feedback.ts` is local-first like scan history: the entry is written to
`localStorage` before any network call, then pushed to `feedback/{uid}`. With
Firebase unconfigured, or in a local session, it stays queued and the dialog
says so rather than thanking you for a message nobody receives. Settings retries
the queue on load and shows how many are waiting.

The direct address — `regondamaruthi@gmail.com`, defined once as `CONTACT_EMAIL`
in `lib/config.ts` — is offered alongside the form on About and inside the
dialog. It is the route that still works when the database does not, and the
only one that can carry an attachment.

WhatsApp sits beside it: `CONTACT_WHATSAPP` holds the number in two forms
(`display` for humans, `e164` digits-only because that is all `wa.me` accepts),
and `whatsappLink()` builds the deep link. Tapping the logo opens a chat
directly — the app on a phone, web or desktop on a computer. Both appear in the
About page's contact card and again in `SiteFooter`, which closes that page with
brand, quick links and contact info. No postal address: nobody posts a defect
report, and a street on the page is one more fact that can go stale.

---

## Cross-origin isolation

`next.config.mjs` sets `Cross-Origin-Opener-Policy: same-origin-allow-popups`
and `Cross-Origin-Embedder-Policy: credentialless`. ONNX Runtime's
multi-threaded WASM backend needs `SharedArrayBuffer`, which browsers only
expose to cross-origin-isolated documents. Without these headers inference
still works but silently drops to a single thread.

COOP is the `-allow-popups` variant, not the stricter `same-origin`, on
purpose. `same-origin` isolates a popup from the window that opened it —
harmless for ONNX, but it broke Firebase's Google sign-in popup: the popup
completed the Google auth fine, but couldn't signal back to the app, so
nothing ever navigated to `/dashboard`. `same-origin-allow-popups` keeps this
document isolated from other cross-origin *documents* while still letting a
same-origin opener talk to a popup it opened. The cost is `crossOriginIsolated`
now reads `false`, so ONNX falls back to single-threaded WASM — moot until a
real model is bundled (§"The detection model"), and a clear trade against
sign-in actually working.

Google sign-in itself goes through `signInWithRedirect`, not
`signInWithPopup`, for the same underlying reason: a popup has to signal its
opener when it finishes, and that channel is exactly what browser popup
blockers, third-party-cookie partitioning, and COOP can all independently cut.
A full-page redirect has no such channel to break — `getRedirectResult` and
`onAuthStateChanged` in `AppProvider.tsx` pick the session up once Google
sends the browser back, and any failure (declined consent, an email already
registered a different way) surfaces as a real error instead of a silent
non-navigation.

If you later embed third-party iframes or images that lack CORP headers, they
will be blocked — relax `credentialless` only with that trade-off in mind.

---

## Troubleshooting

**`EPERM: operation not permitted, open '.next/trace'`** — a dev server is still
running and holding the file. Stop it before `npm run build`.

**Blank page, console shows `window.ort is undefined`** — run `npm run copy-ort`.

**`auth/operation-not-allowed` on sign-in** — enable Email/Password (and, for
Google sign-in, Google) in Firebase console → Authentication → Sign-in method.

**Google sign-in redirects to Google and back but never reaches `/dashboard`**
— check that the domain you're on is listed under Firebase console →
Authentication → Settings → Authorized domains (`localhost` is included by
default for local dev). If you changed `next.config.mjs`'s headers, confirm
`Cross-Origin-Opener-Policy` is `same-origin-allow-popups`, not `same-origin` —
see "Cross-origin isolation" above for why the stricter value breaks this flow.
A tab that was already open before a header change needs a hard refresh; COOP
is fixed per document at load time.

**Scan history vanished** — it lives in `localStorage` per browser profile.
Enable cloud sync in Settings to persist it across devices.
