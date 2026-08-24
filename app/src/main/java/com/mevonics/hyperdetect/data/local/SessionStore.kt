package com.mevonics.hyperdetect.data.local

import android.content.Context
import android.content.SharedPreferences
import com.mevonics.hyperdetect.data.model.OperatorProfile
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

/**
 * On-device session cache.
 *
 * Two jobs: keep the last known [OperatorProfile] so a cold start renders
 * instantly, and hold a locally-generated UID for the offline mode used when
 * Firebase is not configured. Nothing secret is stored here — no password, no
 * token; Firebase Auth owns those.
 */
class SessionStore(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val localUid: String? get() = prefs.getString(KEY_LOCAL_UID, null)

    fun createLocalUid(): String {
        val existing = localUid
        if (existing != null) return existing
        val generated = "local-" + UUID.randomUUID().toString().take(12)
        prefs.edit().putString(KEY_LOCAL_UID, generated).apply()
        return generated
    }

    fun saveProfile(profile: OperatorProfile) {
        prefs.edit()
            .putString(KEY_PROFILE, json.encodeToString(profile))
            .putString(KEY_LOCAL_UID, profile.uid)
            .apply()
    }

    fun loadProfile(): OperatorProfile? {
        val raw = prefs.getString(KEY_PROFILE, null) ?: return null
        return runCatching { json.decodeFromString<OperatorProfile>(raw) }.getOrNull()
    }

    // ---- One-time flags ----------------------------------------------------

    var hasSeenOnboarding: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDED, false)
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDED, value).apply()

    var biometricEnabled: Boolean
        get() = prefs.getBoolean(KEY_BIOMETRIC, false)
        set(value) = prefs.edit().putBoolean(KEY_BIOMETRIC, value).apply()

    fun clear() {
        // Onboarding is a property of the install, not the session — keep it.
        val onboarded = hasSeenOnboarding
        prefs.edit().clear().putBoolean(KEY_ONBOARDED, onboarded).apply()
    }

    private companion object {
        const val FILE = "hyperdetect_session"
        const val KEY_PROFILE = "profile_json"
        const val KEY_LOCAL_UID = "local_uid"
        const val KEY_ONBOARDED = "seen_onboarding"
        const val KEY_BIOMETRIC = "biometric_enabled"
    }
}
