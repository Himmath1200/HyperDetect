/**
 * ONNX Runtime is deliberately **not** bundled.
 *
 * Its package export map carries a `node` condition resolving to an ESM file
 * with top-level `import`, which the minifier refuses ("'import' cannot be used
 * outside of module code") and which fails `next build`. The `default`
 * condition is no better — it points at the bundle variant with 13MB of WASM
 * inlined as base64.
 *
 * `src/lib/detector.ts` therefore loads `/ort/ort.wasm.min.js` with a script
 * tag at runtime and reads `window.ort`. Those assets are placed in `public/ort`
 * by `scripts/copy-ort.mjs` on postinstall. Nothing ORT-related enters the
 * webpack graph, so the build stays clean and the 13MB kernel blob is fetched
 * only by users who actually run a scan.
 */

/** @type {import('next').NextConfig} */
const nextConfig = {
  reactStrictMode: true,

  async headers() {
    return [
      {
        // ONNX Runtime's multi-threaded WASM backend needs SharedArrayBuffer,
        // which browsers only expose to cross-origin-isolated documents.
        // Without these two headers it silently falls back to single-threaded.
        //
        // COOP is `same-origin-allow-popups`, not the stricter `same-origin`:
        // Firebase's Google sign-in opens a popup and waits for it to report
        // back to this window. A strict `same-origin` COOP isolates the popup
        // from its opener, so the popup completes the Google auth but this tab
        // never finds out — sign-in silently hangs instead of reaching
        // /dashboard. `same-origin-allow-popups` keeps this document isolated
        // from other cross-origin *documents* while still letting a
        // same-origin opener talk to a popup it opened. The cost is
        // `crossOriginIsolated` stays false, so ONNX falls back to
        // single-threaded WASM — an acceptable trade against auth actually
        // working, and moot until a real model is bundled (see §"The
        // detection model" in the README).
        source: '/:path*',
        headers: [
          { key: 'Cross-Origin-Opener-Policy', value: 'same-origin-allow-popups' },
          { key: 'Cross-Origin-Embedder-Policy', value: 'credentialless' },
        ],
      },
      {
        // Model weights are content-addressed by filename; cache them hard.
        source: '/models/:path*',
        headers: [{ key: 'Cache-Control', value: 'public, max-age=31536000, immutable' }],
      },
    ];
  },
};

export default nextConfig;
