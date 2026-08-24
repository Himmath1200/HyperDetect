import { copyFileSync, existsSync, mkdirSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

/**
 * Copies the ONNX Runtime Web browser build into `public/ort/`.
 *
 * The runtime is loaded at *runtime* via a `<script>` tag rather than imported
 * through webpack — see `src/lib/detector.ts` for why. That means these files
 * must be served as static assets, and it makes the step reproducible after a
 * fresh clone instead of something a human has to remember.
 *
 * Only the wasm-only, non-bundled variant is copied:
 *   - `ort.wasm.min.js`  IIFE that assigns `window.ort`; ~50KB.
 *   - `ort-wasm-simd-threaded.{wasm,mjs}`  the actual kernels, fetched lazily
 *     from `ort.env.wasm.wasmPaths`.
 *
 * The `.bundle.` variants inline the 13MB WASM as base64, and the WebGPU
 * (`jsep`) build is another 26MB — neither is wanted when the detector requests
 * the `wasm` execution provider.
 */

const here = dirname(fileURLToPath(import.meta.url));
const source = join(here, '..', 'node_modules', 'onnxruntime-web', 'dist');
const target = join(here, '..', 'public', 'ort');

const FILES = [
  'ort.wasm.min.js',
  'ort-wasm-simd-threaded.wasm',
  'ort-wasm-simd-threaded.mjs',
];

if (!existsSync(source)) {
  console.warn('[copy-ort] onnxruntime-web is not installed yet; skipping.');
  process.exit(0);
}

mkdirSync(target, { recursive: true });

let copied = 0;
for (const file of FILES) {
  const from = join(source, file);
  if (!existsSync(from)) {
    console.warn(`[copy-ort] missing ${file} — in-browser inference will not start.`);
    continue;
  }
  copyFileSync(from, join(target, file));
  copied += 1;
}

console.log(`[copy-ort] ${copied}/${FILES.length} runtime file(s) ready in public/ort/`);
