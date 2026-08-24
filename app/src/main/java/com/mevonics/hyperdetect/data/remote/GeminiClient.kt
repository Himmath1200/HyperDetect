package com.mevonics.hyperdetect.data.remote

import android.graphics.Bitmap
import android.util.Base64
import com.mevonics.hyperdetect.core.Config
import com.mevonics.hyperdetect.core.Outcome
import com.mevonics.hyperdetect.data.model.ScanRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

/**
 * Thin client over the Gemini `generateContent` REST endpoint.
 *
 * Deliberately hand-rolled rather than pulled from an SDK: the app needs exactly
 * one call shape (text + optional inline image), and this keeps the dependency
 * surface — and the APK — small.
 *
 * The API key is read from [Config], which sources it from `.env` at build time.
 * It is sent as the `x-goog-api-key` header rather than a query parameter so it
 * does not end up in request logs or proxy history.
 */
class GeminiClient(
    private val http: OkHttpClient = defaultHttpClient(),
) {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    /**
     * Asks Gemini to write the analyst-facing narrative for a completed scan.
     *
     * @param scan the finished analysis; its numbers are passed as facts so the
     *   model interprets rather than invents them.
     * @param preview optional downscaled frame; sending it lets the model
     *   describe what the anomaly physically looks like.
     */
    suspend fun generateScanReport(scan: ScanRecord, preview: Bitmap? = null): Outcome<String> {
        if (!Config.isGeminiConfigured) {
            return Outcome.Failure("GEMINI_API_KEY is not set in .env — AI reporting is disabled.")
        }
        return request(buildReportPrompt(scan), preview)
    }

    /** Free-form question against the knowledge base / support flow. */
    suspend fun ask(question: String, context: String = ""): Outcome<String> {
        if (!Config.isGeminiConfigured) {
            return Outcome.Failure("GEMINI_API_KEY is not set in .env — AI reporting is disabled.")
        }
        val prompt = buildString {
            appendLine(SYSTEM_PREAMBLE)
            if (context.isNotBlank()) {
                appendLine()
                appendLine("Context:")
                appendLine(context)
            }
            appendLine()
            appendLine("Question: $question")
        }
        return request(prompt, null)
    }

    private suspend fun request(prompt: String, image: Bitmap?): Outcome<String> =
        withContext(Dispatchers.IO) {
            try {
                val parts = buildList {
                    add(Part(text = prompt))
                    image?.let { add(Part(inlineData = InlineData(data = it.toBase64Jpeg()))) }
                }

                val payload = GenerateContentRequest(
                    contents = listOf(Content(parts = parts)),
                    generationConfig = GenerationConfig(
                        temperature = 0.35f,   // analytical, not creative
                        maxOutputTokens = 900,
                    ),
                )

                val url = Config.geminiBaseUrl.trimEnd('/') +
                    "/v1beta/models/${Config.geminiModel}:generateContent"

                val request = Request.Builder()
                    .url(url)
                    .addHeader("x-goog-api-key", Config.geminiApiKey)
                    .addHeader("Content-Type", "application/json")
                    .post(json.encodeToString(payload).toRequestBody(JSON_MEDIA))
                    .build()

                http.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        return@withContext Outcome.Failure(
                            "Gemini request failed (${response.code}): ${body.take(300)}"
                        )
                    }
                    val parsed = json.decodeFromString<GenerateContentResponse>(body)
                    val text = parsed.candidates
                        ?.firstOrNull()
                        ?.content
                        ?.parts
                        ?.mapNotNull { it.text }
                        ?.joinToString("\n")
                        ?.trim()
                        .orEmpty()

                    if (text.isEmpty()) {
                        Outcome.Failure("Gemini returned an empty response.")
                    } else {
                        Outcome.Success(text)
                    }
                }
            } catch (t: Throwable) {
                Outcome.Failure(t.message ?: "Could not reach the Gemini API.", t)
            }
        }

    private fun buildReportPrompt(scan: ScanRecord): String = buildString {
        appendLine(SYSTEM_PREAMBLE)
        appendLine()
        appendLine("Write a concise field report for the scan below. Use exactly these sections:")
        appendLine("SUMMARY — two sentences on what was found.")
        appendLine("INTERPRETATION — what the spectral evidence most likely indicates, with your reasoning.")
        appendLine("CONFIDENCE — how much weight to place on this result and why.")
        appendLine("RECOMMENDED ACTION — one or two concrete next steps.")
        appendLine()
        appendLine("Rules: no markdown headers or bullets, plain prose under each label.")
        appendLine("Do not invent measurements that are not listed. If the evidence is weak, say so.")
        appendLine()
        appendLine("--- SCAN DATA ---")
        appendLine("Title: ${scan.title}")
        appendLine("Verdict: ${scan.scanVerdict}")
        appendLine("Model: ${scan.architecture.displayName} (inference ${scan.inferenceMs}ms)")
        appendLine("Bands scanned: ${scan.bandsScanned}")
        appendLine("Absorption peak: ${scan.absorptionPeakNm}nm")
        appendLine("Variance score vs baseline: %.3f".format(scan.varianceScore))
        scan.geoTag?.let { appendLine("Location: ${it.format()}") }
        appendLine("Detections (${scan.detections.size}):")
        scan.detections.forEach {
            appendLine("  - ${it.label} @ %.1f%% confidence".format(it.confidencePercent))
        }
        if (scan.materialClusters.isNotEmpty()) {
            appendLine("Estimated material abundances:")
            scan.materialClusters.forEach {
                appendLine("  - ${it.name}: %.1f%%".format(it.abundance * 100f))
            }
        }
        if (scan.spectralSignature.isNotEmpty()) {
            appendLine("Reflectance curve (nm:value):")
            appendLine(scan.spectralSignature.joinToString(", ") {
                "${it.wavelengthNm}:%.2f".format(it.reflectance)
            })
        }
    }

    private fun Bitmap.toBase64Jpeg(quality: Int = 82): String {
        val stream = ByteArrayOutputStream()
        // Cap the long edge: Gemini does not need more, and the upload dominates latency.
        val maxEdge = 1024
        val scale = maxEdge.toFloat() / maxOf(width, height)
        val toEncode = if (scale < 1f) {
            Bitmap.createScaledBitmap(this, (width * scale).toInt(), (height * scale).toInt(), true)
        } else {
            this
        }
        toEncode.compress(Bitmap.CompressFormat.JPEG, quality, stream)
        if (toEncode !== this) toEncode.recycle()
        return Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
    }

    companion object {
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

        private const val SYSTEM_PREAMBLE =
            "You are the analysis engine inside HyperDetect AI, a hyperspectral " +
                "anomaly-detection tool used by field engineers. Write for a technical " +
                "reader. Be precise and measured; never overstate certainty."

        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }
}

// --- Wire format -----------------------------------------------------------

@Serializable
private data class GenerateContentRequest(
    val contents: List<Content>,
    val generationConfig: GenerationConfig? = null,
)

@Serializable
private data class Content(
    val parts: List<Part>,
    val role: String = "user",
)

@Serializable
private data class Part(
    val text: String? = null,
    @SerialName("inline_data") val inlineData: InlineData? = null,
)

@Serializable
private data class InlineData(
    @SerialName("mime_type") val mimeType: String = "image/jpeg",
    val data: String,
)

@Serializable
private data class GenerationConfig(
    val temperature: Float,
    val maxOutputTokens: Int,
)

@Serializable
private data class GenerateContentResponse(
    val candidates: List<Candidate>? = null,
)

@Serializable
private data class Candidate(
    val content: ResponseContent? = null,
    val finishReason: String? = null,
)

@Serializable
private data class ResponseContent(
    val parts: List<ResponsePart>? = null,
)

@Serializable
private data class ResponsePart(
    val text: String? = null,
)
