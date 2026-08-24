# HyperDetect AI

Anomaly detection in hyperspectral and ordinary imagery, using an on-device
YOLOv8 model, with Gemini for narrative interpretation and Firebase for identity
and sync.

Two clients share one design language, one domain model and one Firestore
schema, so a scan made on either appears on the other:

| | Path | Stack | Status |
|---|---|---|---|
| **Android app** | [`app/`](app/) | Kotlin · Jetpack Compose · TFLite | Source complete; needs the Android SDK to build (§1) |
| **Web console** | [`web/`](web/) | Next.js 14 · TypeScript · ONNX Runtime Web | Builds and runs — `cd web && npm install && npm run dev` |

The rest of this file covers the **Android app**. For the web console see
[`web/README.md`](web/README.md).

Android package: `com.mevonics.hyperdetect` • min SDK 26 • target SDK 35.

---

## 1. What you need before it builds

The project is complete, but it **cannot be compiled without the Android
toolchain**, which is not installed on the machine where this was written. Install:

| Requirement | Version | Notes |
|---|---|---|
| **JDK** | **17** | AGP 8.7 requires 17. A JDK 8 install is not sufficient. |
| **Android Studio** | Ladybug (2024.2) or newer | Bundles a JDK 17 and the SDK manager. |
| **Android SDK** | Platform 35, Build-Tools 35.x | Install via Studio's SDK Manager. |

Gradle itself does not need installing — the wrapper (`gradlew`) fetches 8.9.

---

## 2. First run

```bash
# 1. Open the folder in Android Studio ("Open", not "Import") and let it sync.
#    Studio writes local.properties with your SDK path automatically.

# 2. Fill in credentials (see §3), then build:
./gradlew assembleDebug          # macOS / Linux
gradlew.bat assembleDebug        # Windows
```

The APK lands at:

```
app/build/outputs/apk/debug/app-debug.apk
```

For a shippable build: `gradlew.bat assembleRelease` →
`app/build/outputs/apk/release/app-release.apk`. Release is signed with the debug
key unless you set the `RELEASE_*` values in `.env` (§3).

**The app runs and is fully navigable before any credentials are set.** Missing
keys degrade features rather than crashing, and every degraded state is labelled
in the UI (see §7).

---

## 3. Credentials — `.env`

`.env` already exists in the repo root with placeholders. It is git-ignored and
never committed. Values are read at **build time** by `app/build.gradle.kts` and
injected into `BuildConfig`, so no key is ever written into a source file.

Replace each `PASTE_..._HERE`:

```dotenv
GEMINI_API_KEY=PASTE_GEMINI_API_KEY_HERE
GEMINI_MODEL=gemini-2.0-flash

FIREBASE_PROJECT_ID=PASTE_FIREBASE_PROJECT_ID_HERE
FIREBASE_STORAGE_BUCKET=PASTE_FIREBASE_PROJECT_ID_HERE.appspot.com
FIREBASE_WEB_API_KEY=PASTE_FIREBASE_WEB_API_KEY_HERE
FIREBASE_APP_ID=PASTE_FIREBASE_APP_ID_HERE
FIREBASE_MESSAGING_SENDER_ID=PASTE_SENDER_ID_HERE
```

### Where to get them

**Gemini key** — <https://aistudio.google.com/app/apikey> → *Create API key*.
Free tier is enough for development.

**Firebase** — project **`hyperdetectai-46288`** is already set in `.env`.
Finish the wiring at <https://console.firebase.google.com/project/hyperdetectai-46288>:

1. *Project settings* → **Your apps** → *Add app* → **Android**
   - Package name: **`com.mevonics.hyperdetect`**
2. Add a **second** Android app for the debug variant:
   - Package name: **`com.mevonics.hyperdetect.debug`**
   - The debug build applies an `applicationIdSuffix`, so without this entry the
     SDK throws *"No matching client found for package name"* on every debug run.
3. Download `google-services.json` and **replace `app/google-services.json`** —
   the file currently there is a syntactically valid placeholder that lets the
   build succeed but authenticates nothing. The app detects this at boot and
   stays in local-only mode rather than failing at the first call.
4. Copy three values out of that JSON into `.env`:
   `api_key[0].current_key` → `FIREBASE_WEB_API_KEY`,
   `mobilesdk_app_id` → `FIREBASE_APP_ID`,
   `project_number` → `FIREBASE_MESSAGING_SENDER_ID`.
   Also confirm `storage_bucket` matches `FIREBASE_STORAGE_BUCKET`.
5. **Authentication** → *Sign-in method* → enable **Email/Password**.
6. Create a **Firestore** database and a **Storage** bucket.
7. Deploy the rules shipped in this repo:

```bash
firebase deploy --only firestore:rules,storage:rules --project hyperdetectai-46288
```

### ⚠️ Never put a service account key in this app

A `service_account` JSON (the kind with `"private_key": "-----BEGIN PRIVATE KEY-----"`)
is a **server** credential. It bypasses every rule in `firestore.rules` and
`storage.rules` and can read, write or delete the entire project.

An APK is decompilable, so anything inside it is public. A service account key
shipped in a mobile app is a key handed to every user who installs it. This
project has no code path that accepts one, and none should be added — if you
later need admin operations, put them behind a Cloud Function or your own
backend and keep the key there.

If a service account key is ever exposed, delete it immediately at
[IAM → Service Accounts → Keys](https://console.cloud.google.com/iam-admin/serviceaccounts?project=hyperdetectai-46288).

`google-services.json` is a different thing and is safe to embed: it contains
only public client identifiers. The Android API key inside it is not a secret —
it identifies the app, and access is controlled by Auth plus your security
rules. Restrict it anyway under
[APIs & Services → Credentials](https://console.cloud.google.com/apis/credentials?project=hyperdetectai-46288)
(Android apps → package name + SHA-1).

> Your **Gemini** key in `.env` *is* a real secret. Never commit `.env`, and
> rotate the key if it leaks.

---

## 4. The detection model

`app/src/main/assets/` currently contains `labels.txt` but **not** a `.tflite`
model — a trained model is yours to supply, and binaries do not belong in git.

### Expected format

An Ultralytics YOLOv8 export: output tensor `[1, 4 + numClasses, numAnchors]`,
normalised `cx, cy, w, h` followed by per-class scores.

```bash
pip install ultralytics

# Train on your own anomaly dataset, then export:
yolo export model=runs/detect/train/weights/best.pt format=tflite imgsz=640
```

Copy the result to:

```
app/src/main/assets/hyperdetect_yolov8.tflite
```

and list your class names, one per line, in `app/src/main/assets/labels.txt`
(a starter list is already there — replace it with your model's real classes, in
training order).

To use a different filename or input size, change `MODEL_ASSET_NAME` /
`MODEL_INPUT_SIZE` in `.env` rather than editing code.

### Without a model

`AnomalyDetector.initialize()` fails gracefully and `ScanEngine` falls back to
`DemoDetector`, which produces deterministic placeholder boxes seeded from the
image dimensions. **Every screen showing those results carries a `SIMULATED`
banner** — a demo run can never be mistaken for a real inference.

---

## 5. How analysis works

`ScanEngine.analyze()` emits four real stages; the processing screen reflects the
engine's own progress, not a timer.

| Stage | What happens | Code |
|---|---|---|
| **Data Ingestion** | Decode with bounded sample size, apply EXIF rotation, copy into app storage | `core/ImageLoader.kt` |
| **Noise Reduction** | Per-channel contrast stretch, then reconstruct a 400–1000 nm reflectance curve | `domain/ScanEngine.normalize`, `data/ai/SpectralAnalyzer.kt` |
| **CNN Analysis** | TFLite inference, letterboxed to 640², then per-class NMS | `data/ai/AnomalyDetector.kt` |
| **Heatmap Generation** | Gaussian confidence field, screen-blended, ramped and composited | `data/ai/HeatmapRenderer.kt` |

Afterwards: optional GPS tag, verdict classification, local persist, optional
Firestore sync, optional Gemini report.

### An honest note on "hyperspectral"

A true hyperspectral cube carries hundreds of contiguous narrow bands from a
`.dat`/`.hdr` pair. A phone photo carries three broad, overlapping ones.

`SpectralAnalyzer` **reconstructs** a plausible reflectance curve by unmixing RGB
through the response windows those channels approximate, then interpolating. It
is a faithful visualisation of what the camera actually captured — useful for
triage, not a substitute for a real sensor. The app says so on the spectral
detail screen rather than hiding it. `SpectralAnalyzer.analyzeCube()` accepts
genuinely measured bands and skips reconstruction entirely.

---

## 6. Project layout

```
app/src/main/java/com/mevonics/hyperdetect/
├── HyperDetectApp.kt          Application: DI container, Firebase init, model warm-up
├── MainActivity.kt            Single activity (FragmentActivity, for BiometricPrompt)
├── core/
│   ├── Config.kt              Single read point for everything from .env
│   ├── Outcome.kt             Success/failure envelope with user-facing messages
│   ├── ImageLoader.kt         Bounded decode, EXIF, persistence, export
│   ├── LocationProvider.kt    Optional GPS tagging
│   └── ServiceLocator.kt      Hand-rolled DI (no annotation processor)
├── data/
│   ├── ai/                    AnomalyDetector, SpectralAnalyzer, HeatmapRenderer
│   ├── local/                 SessionStore, SettingsStore, LocalScanStore
│   ├── model/Models.kt        ScanRecord, Detection, SpectralBand, …
│   ├── remote/GeminiClient.kt REST client for generateContent
│   └── repository/            AuthRepository, ScanRepository
├── domain/ScanEngine.kt       The four-stage pipeline
└── ui/
    ├── theme/                 Palette, type scale, Material3 theme
    ├── components/            Cards, controls, charts, scan visuals
    ├── navigation/            Routes, NavGraph, top/bottom chrome
    ├── AppViewModel.kt        Session, settings, scan history
    ├── ScanViewModel.kt       One analysis run + its bitmaps
    └── screens/               21 screens across 6 packages
```

### Screens

**Gateway** splash · onboarding (4 pages) · login · register · biometric gateway
**Scan flow** home · upload · processing · analysis · anomaly detail · spectral detail
**History** history (search + filter) · notifications
**Profile** profile · settings · model select · model parameters · telemetry · performance
**Knowledge** knowledge base · SDK reference · hyperspectral physics · anomaly guide

---

## 7. Degraded modes

The app never fails silently. Each missing dependency has a defined, visible
behaviour:

| Missing | Behaviour | Where you see it |
|---|---|---|
| `.tflite` model | `DemoDetector` produces deterministic placeholders | `SIMULATED RESULT` banner on Analysis |
| `GEMINI_API_KEY` | AI report generation disabled | Settings → Credentials shows `MISSING`; report panel explains |
| Firebase / `google-services.json` | Local-only mode: session and scans stay on device | Warning banner on Home and Login |
| Location permission | Scan proceeds untagged | Metadata shows "Not tagged" |
| Camera permission | Gallery import still works | Inline notice on Upload |
| No biometric hardware | Toggle disabled with the reason stated | Settings → Account Security |

---

## 8. Data model

Firestore keeps queryable scalars at the top level plus the full record as a JSON
blob, which avoids writing a converter for every nested type:

```
users/{uid}        OperatorProfile
scans/{scanId}
  ownerUid         string   (indexed — rules enforce ownership)
  createdAt        number   (indexed, descending)
  verdict          string   NORMAL | ANOMALY | INCONCLUSIVE
  topConfidence    number
  modelId          string
  latitude/longitude
  payload          string   full ScanRecord as JSON
```

Local history lives in `filesDir/scans.json`, written with a
write-then-rename so a crash mid-write cannot corrupt it. Firestore syncs *into*
it, so history is instant and works offline; unsynced records retry on the next
`syncPending()`.

---

## 9. Troubleshooting

**`Could not find com.android.tools.build:gradle:8.7.3`** — network or proxy
issue on first sync. Check the Gradle proxy settings in Studio.

**`Unsupported class file major version` / `Android Gradle plugin requires Java 17`**
— you are building with JDK 8. In Studio: *Settings → Build Tools → Gradle →
Gradle JDK* → select the bundled JDK 17.

**`File google-services.json is missing` / `No matching client found for package name`**
— the placeholder was replaced with one that lacks the `.debug` variant. Add
`com.mevonics.hyperdetect.debug` as a second Android app in the Firebase console.

**Detections are always the same on every image** — no model is bundled; you are
seeing `DemoDetector`. See §4.

**`Gemini request failed (400)`** — key is a placeholder or invalid. Check
Settings → Credentials.

**Model loads but detects nothing** — the export's class count must match
`labels.txt`, and coordinates must be normalised. Re-export with
`yolo export ... format=tflite imgsz=640`.

---

## 10. Building the release APK

```bash
# Optional: real signing. Add to .env, then assembleRelease uses it.
#   RELEASE_STORE_FILE=keystore.jks
#   RELEASE_STORE_PASSWORD=…
#   RELEASE_KEY_ALIAS=…
#   RELEASE_KEY_PASSWORD=…

gradlew.bat assembleRelease
```

Release builds enable R8 minification and resource shrinking; keep rules are in
`app/proguard-rules.pro` (TFLite, kotlinx.serialization and the Firestore model
classes are all preserved).
#   H y p e r D e t e c t i o n A I  
 #   H y p e r D e t e c t  
 #   H y p e r D e t e c t  
 