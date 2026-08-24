import { serverConfig } from './config';

/**
 * Server-side Gemini transport, shared by `/api/detect` and `/api/report`.
 *
 * **Never import this from a client component** — it reads `GEMINI_API_KEY`.
 *
 * The one interesting thing it does is survive model retirement. Google removed
 * `gemini-2.0-flash` from under this app mid-development, and the failure mode
 * was a 404 on every call with nothing in the UI explaining why. So a 404 or 400
 * naming the configured model now transparently retries down a fallback chain,
 * and the model that actually answered is reported back to the caller.
 */

const API_ROOT = 'https://generativelanguage.googleapis.com/v1beta/models';

/**
 * Tried in order after the configured model. Ordered by measured behaviour on
 * this project's detection task, not by version number:
 *
 *   gemini-3.5-flash      2.6s with thinking disabled, boxes matched ground truth
 *   gemini-3.1-flash-lite 10s, same detections, cheaper
 *   gemini-3.6-flash      accurate but ~45s — it will not accept thinkingBudget 0
 *   gemini-flash-latest   moving alias, last resort
 */
const FALLBACK_MODELS = [
  'gemini-3.5-flash',
  'gemini-3.1-flash-lite',
  'gemini-3.6-flash',
  'gemini-flash-latest',
];

/** Models that reject `thinkingConfig.thinkingBudget = 0` with a 400. */
const NO_THINKING_CONTROL = new Set(['gemini-3.6-flash', 'gemini-flash-latest']);

export interface GeminiPart {
  text?: string;
  inline_data?: { mime_type: string; data: string };
}

export interface GeminiCallOptions {
  parts: GeminiPart[];
  temperature?: number;
  maxOutputTokens?: number;
  responseSchema?: unknown;
  /**
   * Disable extended reasoning. Detection and summarisation are perception and
   * formatting tasks; letting the model deliberate costs ~17x the latency for
   * no measurable gain here.
   */
  disableThinking?: boolean;
  signal?: AbortSignal;
}

export type GeminiResult =
  | { ok: true; text: string; model: string; elapsedMs: number }
  | { ok: false; error: string; status: number };

export async function callGemini(options: GeminiCallOptions): Promise<GeminiResult> {
  if (!serverConfig.isGeminiConfigured) {
    return {
      ok: false,
      status: 503,
      error: 'GEMINI_API_KEY is not set in web/.env.local.',
    };
  }

  const candidates = dedupe([serverConfig.geminiModel, ...FALLBACK_MODELS]);
  const started = Date.now();
  let lastError = 'No Gemini model responded.';
  let lastStatus = 502;

  for (const model of candidates) {
    const generationConfig: Record<string, unknown> = {
      temperature: options.temperature ?? 0.3,
      maxOutputTokens: options.maxOutputTokens ?? 1024,
    };

    if (options.responseSchema) {
      generationConfig.responseMimeType = 'application/json';
      generationConfig.responseSchema = options.responseSchema;
    }
    if (options.disableThinking && !NO_THINKING_CONTROL.has(model)) {
      generationConfig.thinkingConfig = { thinkingBudget: 0 };
    }

    try {
      const response = await fetch(`${API_ROOT}/${model}:generateContent`, {
        method: 'POST',
        signal: options.signal,
        headers: {
          // Header rather than query string, so the key never lands in a proxy
          // or access log.
          'x-goog-api-key': serverConfig.geminiApiKey,
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({
          contents: [{ role: 'user', parts: options.parts }],
          generationConfig,
        }),
      });

      const payload = await response.json();

      if (!response.ok) {
        lastStatus = response.status === 503 ? 503 : 502;
        lastError = payload?.error?.message ?? `Gemini returned HTTP ${response.status}.`;

        // Retired, unknown, or argument-rejecting model: try the next one.
        if (response.status === 404 || response.status === 400) continue;
        // 401/403 are credential problems — no other model will fix them.
        if (response.status === 401 || response.status === 403) {
          return { ok: false, status: 401, error: `Gemini rejected the API key: ${lastError}` };
        }
        continue;
      }

      const text: string = (payload?.candidates?.[0]?.content?.parts ?? [])
        .map((part: { text?: string }) => part.text ?? '')
        .join('')
        .trim();

      if (!text) {
        // A safety block or empty finish reason. Another model may do better.
        lastError =
          `Gemini returned no content (finishReason: ` +
          `${payload?.candidates?.[0]?.finishReason ?? 'unknown'}).`;
        continue;
      }

      return { ok: true, text, model, elapsedMs: Date.now() - started };
    } catch (error) {
      if (error instanceof Error && error.name === 'AbortError') {
        return { ok: false, status: 504, error: 'Gemini request timed out.' };
      }
      lastError = error instanceof Error ? error.message : 'Could not reach the Gemini API.';
    }
  }

  return { ok: false, status: lastStatus, error: lastError };
}

/** Splits a `data:image/jpeg;base64,…` URL into Gemini's inline_data shape. */
export function toInlineData(dataUrl: string | undefined, maxBase64 = 7_000_000) {
  if (!dataUrl?.startsWith('data:')) return null;
  const match = /^data:([^;]+);base64,(.*)$/.exec(dataUrl);
  if (!match) return null;
  // Beyond this the upload dominates latency and buys nothing.
  if (match[2].length > maxBase64) return null;
  return { mime_type: match[1], data: match[2] };
}

function dedupe(values: string[]): string[] {
  return [...new Set(values.filter((v) => v.trim().length > 0))];
}
