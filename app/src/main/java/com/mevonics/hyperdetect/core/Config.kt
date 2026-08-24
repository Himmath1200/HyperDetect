package com.mevonics.hyperdetect.core

import com.mevonics.hyperdetect.BuildConfig

/**
 * Single read point for everything injected from `.env` at build time.
 *
 * Placeholders are treated as "not configured" rather than as values, so a fresh
 * clone runs end-to-end in offline/demo mode instead of throwing on first use.
 */
object Config {

    private fun String.isRealValue(): Boolean =
        isNotBlank() && !startsWith("PASTE_") && !contains("PLACEHOLDER", ignoreCase = true)

    val geminiApiKey: String = BuildConfig.GEMINI_API_KEY
    val geminiModel: String = BuildConfig.GEMINI_MODEL
    val geminiBaseUrl: String = BuildConfig.GEMINI_BASE_URL

    val firebaseProjectId: String = BuildConfig.FIREBASE_PROJECT_ID
    val firebaseStorageBucket: String = BuildConfig.FIREBASE_STORAGE_BUCKET

    val modelAssetName: String = BuildConfig.MODEL_ASSET_NAME
    val labelsAssetName: String = BuildConfig.LABELS_ASSET_NAME
    val modelInputSize: Int = BuildConfig.MODEL_INPUT_SIZE
    val defaultConfidenceThreshold: Float = BuildConfig.DEFAULT_CONFIDENCE_THRESHOLD
    val defaultIouThreshold: Float = BuildConfig.DEFAULT_IOU_THRESHOLD

    /** True once a real Gemini key is present in `.env`. */
    val isGeminiConfigured: Boolean get() = geminiApiKey.isRealValue()

    /**
     * Set by [com.mevonics.hyperdetect.HyperDetectApp] after inspecting the
     * `FirebaseOptions` the SDK actually loaded from `app/google-services.json`.
     *
     * This exists because `.env` and `google-services.json` are two separate
     * files that can disagree: filling in the project id while leaving the
     * placeholder JSON in place would otherwise make the app claim Firebase
     * works and then fail at every call. The runtime options are the truth.
     */
    @Volatile
    var firebaseRuntimeReady: Boolean = false
        internal set

    /** True only when `.env` **and** the loaded `google-services.json` are real. */
    val isFirebaseConfigured: Boolean
        get() = firebaseProjectId.isRealValue() && firebaseRuntimeReady

    /** Which half is missing — used to write an actionable warning. */
    private val firebaseEnvOnly: Boolean
        get() = firebaseProjectId.isRealValue() && !firebaseRuntimeReady

    /**
     * Human-readable reason the app is running degraded, or null when fully wired.
     * Surfaced in Settings so a missing key is never a silent failure.
     */
    val configurationWarning: String?
        get() = when {
            !isGeminiConfigured && firebaseEnvOnly ->
                "GEMINI_API_KEY is not set, and app/google-services.json is still the " +
                    "placeholder — download the real one from the Firebase console."
            firebaseEnvOnly ->
                "app/google-services.json is still the placeholder. Download the real " +
                    "file for project $firebaseProjectId — scans stay on this device until then."
            !isGeminiConfigured && !isFirebaseConfigured ->
                "Gemini and Firebase credentials are not set. Fill in .env and app/google-services.json."
            !isGeminiConfigured ->
                "GEMINI_API_KEY is not set in .env — AI report generation is disabled."
            !isFirebaseConfigured ->
                "Firebase is not configured — scans are stored locally only."
            else -> null
        }

    /**
     * Rejects the shipped placeholder so a half-finished setup is caught at boot
     * rather than at the first network call.
     */
    internal fun looksLikeRealFirebaseOptions(projectId: String?, apiKey: String?, appId: String?): Boolean {
        if (projectId.isNullOrBlank() || apiKey.isNullOrBlank() || appId.isNullOrBlank()) return false
        if (projectId.contains("placeholder", ignoreCase = true)) return false
        if (apiKey.contains("PLACEHOLDER", ignoreCase = true)) return false
        // The placeholder app id is all zeroes/ones after the project number.
        if (appId.startsWith("1:000000000000:")) return false
        // A real .env should also name the same project as the JSON.
        return !firebaseProjectId.isRealValue() || projectId == firebaseProjectId
    }
}
