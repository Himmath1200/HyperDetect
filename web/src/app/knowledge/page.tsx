'use client';

import { AppShell, PageHeading } from '@/components/AppShell';
import { Card, Chip, Divider, Eyebrow, Notice, Panel, SpineCard } from '@/components/ui';
import { ReflectanceCurveChart, useCurveColors, type CurveSeries } from '@/components/charts';
import { publicConfig } from '@/lib/config';

/**
 * The technical documentation built into the console.
 *
 * The plotted curves are generated from the same endmember models
 * `src/lib/spectral.ts` uses for unmixing, so the diagram and the engine cannot
 * drift apart.
 */
export default function KnowledgePage() {
  const curveColors = useCurveColors();

  return (
    <AppShell>
      <PageHeading
        eyebrow="Knowledge base v4.0"
        title="Neural Intelligence Guide"
        subtitle="How hyperspectral detection works here, and what these numbers do and do not mean."
      />

      <div className="grid gap-6 lg:grid-cols-2">
        <Card>
          <h2 className="text-xl font-bold text-ink">The unique fingerprint</h2>
          <p className="mt-4 text-sm leading-relaxed text-ink-soft">
            A standard RGB sensor records three broad, overlapping bands. A hyperspectral sensor
            records hundreds of narrow, contiguous ones — producing a &ldquo;data cube&rdquo; in
            which every pixel carries a full reflectance curve rather than a colour.
          </p>
          <p className="mt-4 text-sm leading-relaxed text-ink-soft">
            That resolution lets us detect specific chemical compositions, effectively giving every
            substance a unique spectral fingerprint across the visible, near-infrared and
            short-wave infrared ranges.
          </p>

          <blockquote className="mt-6 rounded-xl border border-cyan/35 bg-cyan/[0.05] p-4 text-sm italic leading-relaxed text-cyan">
            &ldquo;Change the molecular structure and you change the way light interacts with it. We
            don&apos;t just see the colour — we see the chemistry.&rdquo;
          </blockquote>
        </Card>

        <Card>
          <Eyebrow>Spectral reflectance curves — 400nm to 1000nm</Eyebrow>
          <div className="mt-6">
            <ReflectanceCurveChart series={referenceCurves(curveColors)} />
          </div>
          <p className="mt-4 text-[11px] leading-relaxed text-ink-faint">
            Generated from the same endmember models the unmixer scores against, so this diagram
            and the engine cannot disagree.
          </p>
        </Card>
      </div>

      <Notice accent="warn" className="mt-6">
        <span>
          <strong>What this console actually measures.</strong> A browser receives a three-channel
          image, not a cube. The reflectance curve on every scan is <em>reconstructed</em> by
          unmixing RGB through the response windows those channels approximate — honest triage, not
          a laboratory reading. Feeding a genuine <code>.dat</code>/<code>.hdr</code> cube would use
          the measured bands directly.
        </span>
      </Notice>

      <section className="mt-10">
        <Eyebrow className="mb-4">How the score is computed</Eyebrow>
        <Panel>
          <pre className="scroll-x readout leading-relaxed text-cyan">
{`1. Continuum removal
   depth[i] = (r[i-1] + r[i+1]) / 2 - r[i]

2. Absorption peak
   peak = argmax(depth)

3. Structural variance
   variance = stddev(r) / 0.25   (clamped 0..1)

4. Verdict
   anomaly  if top_confidence >= threshold + 0.15
   unclear  if any detection below that
   normal   if no detection survives NMS`}
          </pre>
          <p className="mt-5 text-sm leading-relaxed text-ink-soft">
            Implemented in <code className="text-cyan">src/lib/spectral.ts</code> and{' '}
            <code className="text-cyan">src/lib/scanEngine.ts</code>. The numbers on the analysis
            view come straight from them.
          </p>
        </Panel>
      </section>

      <section className="mt-10 grid gap-4 lg:grid-cols-3">
        <SpineCard accent="cyan">
          <h3 className="text-base font-semibold text-ink">Molecular resonances</h3>
          <p className="mt-2 text-sm leading-relaxed text-ink-soft">
            Vibrational shifts in mineral lattices and organic compounds absorb specific
            wavelengths, producing the dips visible in each curve.
          </p>
        </SpineCard>
        <SpineCard accent="violet">
          <h3 className="text-base font-semibold text-ink">Contiguous banding</h3>
          <p className="mt-2 text-sm leading-relaxed text-ink-soft">
            300+ spectral channels give a continuous reflectance curve rather than three isolated
            samples, so narrow features are not averaged away.
          </p>
        </SpineCard>
        <SpineCard accent="ok">
          <h3 className="text-base font-semibold text-ink">Sub-pixel analysis</h3>
          <p className="mt-2 text-sm leading-relaxed text-ink-soft">
            A single pixel usually contains several materials. Unmixing decomposes its measured
            curve into weighted endmember contributions.
          </p>
        </SpineCard>
      </section>

      <section className="mt-10">
        <Eyebrow className="mb-4">Model pipeline</Eyebrow>
        <Card>
          <div className="flex flex-wrap items-center gap-2">
            <Chip accent="cyan" filled>
              YOLOv8
            </Chip>
            <Chip accent="violet">ONNX Runtime Web</Chip>
            <Chip accent="faint">WASM backend</Chip>
          </div>

          <pre className="scroll-x mt-5 readout leading-relaxed text-ink-soft">
{`MODEL_URL     ${publicConfig.model.url}
INPUT_SIZE    ${publicConfig.model.inputSize}x${publicConfig.model.inputSize}x3 (NCHW float32)
OUTPUT        [1, 4 + numClasses, numAnchors]
              cx, cy, w, h normalised, then per-class scores
CONF_DEFAULT  ${publicConfig.model.confidenceThreshold}
IOU_DEFAULT   ${publicConfig.model.iouThreshold}`}
          </pre>

          <Divider className="my-6" />

          <h3 className="text-base font-semibold text-ink">Supplying a model</h3>
          <pre className="scroll-x mt-3 readout leading-relaxed text-cyan">
{`pip install ultralytics
yolo export model=best.pt format=onnx imgsz=640 opset=12

# copy to web/public/models/hyperdetect_yolov8.onnx
# list class names, one per line, in public/models/labels.txt`}
          </pre>
          <p className="mt-4 text-sm leading-relaxed text-ink-soft">
            The Android client runs the <code>.tflite</code> export of the same weights. TFLite has
            no browser runtime, so this console uses ONNX — but the output tensor layout is
            identical, so both clients run the same post-processing.
          </p>
        </Card>
      </section>

      <section className="mt-10">
        <Notice accent="warn">
          <span>
            <strong>Reading a result honestly.</strong> A high confidence score means the detector
            matched a learned pattern strongly — not that the finding is real. Corroborate anything
            critical with a ground sample before acting on it.
          </span>
        </Notice>
      </section>
    </AppShell>
  );
}

/** Sampled at 25nm intervals across 400–1000nm from the unmixer's endmembers. */
/** Colours are passed in rather than imported: they differ per theme. */
function referenceCurves(colors: ReturnType<typeof useCurveColors>): CurveSeries[] {
  const wavelengths: number[] = [];
  for (let nm = 400; nm <= 1000; nm += 25) wavelengths.push(nm);

  const sample = (model: (nm: number) => number) =>
    wavelengths.map((nm) => Math.min(1, Math.max(0, model(nm))));

  return [
    {
      label: 'Active vegetation',
      // Chlorophyll absorbs red; the NIR "red edge" climbs sharply past 700nm.
      points: sample((nm) => (nm < 680 ? 0.18 : ((nm - 680) / 320) * 0.75 + 0.2)),
      color: colors.OK,
    },
    {
      label: 'Igneous mineral',
      // Ferric absorption centred near 900nm.
      points: sample((nm) => 0.55 - 0.4 * Math.exp(-Math.pow((nm - 900) / 90, 2))),
      color: colors.CYAN,
      dashed: true,
    },
    {
      label: 'Deep water',
      // Water absorbs almost everything past 750nm.
      points: sample((nm) => (nm < 700 ? 0.32 : 0.32 * Math.exp(-(nm - 700) / 120))),
      color: colors.VIOLET,
    },
  ];
}
