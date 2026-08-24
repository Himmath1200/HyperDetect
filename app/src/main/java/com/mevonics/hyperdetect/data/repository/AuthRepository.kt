package com.mevonics.hyperdetect.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.mevonics.hyperdetect.core.Config
import com.mevonics.hyperdetect.core.Outcome
import com.mevonics.hyperdetect.data.local.SessionStore
import com.mevonics.hyperdetect.data.model.OperatorProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

/**
 * Operator identity: registration, sign-in, and the mirrored Firestore profile.
 *
 * When Firebase is not configured the repository runs in **local mode** — the
 * session is kept on-device only. That keeps the whole app navigable for a demo
 * or an offline field device, and every local session is flagged so the UI can
 * say so rather than pretending an account exists in the cloud.
 */
class AuthRepository(
    private val sessionStore: SessionStore,
    private val auth: FirebaseAuth? = runCatching { FirebaseAuth.getInstance() }.getOrNull(),
    private val firestore: FirebaseFirestore? = runCatching { FirebaseFirestore.getInstance() }.getOrNull(),
) {

    private val _profile = MutableStateFlow<OperatorProfile?>(null)
    val profile: StateFlow<OperatorProfile?> = _profile.asStateFlow()

    private val cloudEnabled: Boolean get() = Config.isFirebaseConfigured && auth != null

    val currentUid: String?
        get() = if (cloudEnabled) auth?.currentUser?.uid else sessionStore.localUid

    val isSignedIn: Boolean get() = currentUid != null

    /** Restores the cached profile on cold start so the UI never flashes empty. */
    suspend fun restoreSession(): OperatorProfile? {
        val cached = sessionStore.loadProfile()
        if (cached != null) _profile.value = cached

        if (cloudEnabled) {
            val uid = auth?.currentUser?.uid ?: return _profile.value
            fetchProfile(uid).successOrNull?.let {
                _profile.value = it
                sessionStore.saveProfile(it)
            }
        }
        return _profile.value
    }

    suspend fun register(
        fullName: String,
        email: String,
        password: String,
        organization: String = "",
    ): Outcome<OperatorProfile> {
        validateCredentials(email, password)?.let { return Outcome.Failure(it) }
        if (fullName.isBlank()) return Outcome.Failure("Identity designation is required.")

        if (!cloudEnabled) {
            val local = OperatorProfile(
                uid = sessionStore.createLocalUid(),
                fullName = fullName,
                email = email,
                organization = organization,
                createdAt = System.currentTimeMillis(),
            )
            sessionStore.saveProfile(local)
            _profile.value = local
            return Outcome.Success(local)
        }

        return try {
            val result = auth!!.createUserWithEmailAndPassword(email.trim(), password).await()
            val user = result.user ?: return Outcome.Failure("Registration succeeded but no user was returned.")

            user.updateProfile(userProfileChangeRequest { displayName = fullName }).await()

            val profile = OperatorProfile(
                uid = user.uid,
                fullName = fullName,
                email = email.trim(),
                organization = organization,
                createdAt = System.currentTimeMillis(),
            )
            firestore?.collection(USERS)?.document(user.uid)?.set(profile.toMap())?.await()
            sessionStore.saveProfile(profile)
            _profile.value = profile
            Outcome.Success(profile)
        } catch (e: FirebaseAuthWeakPasswordException) {
            Outcome.Failure("Access key is too weak. Use at least 8 characters.")
        } catch (e: FirebaseAuthUserCollisionException) {
            Outcome.Failure("An operator is already registered with that email.")
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Outcome.Failure("That email address is not valid.")
        } catch (t: Throwable) {
            Outcome.Failure(t.message ?: "Registration failed.", t)
        }
    }

    suspend fun signIn(email: String, password: String): Outcome<OperatorProfile> {
        validateCredentials(email, password)?.let { return Outcome.Failure(it) }

        if (!cloudEnabled) {
            val cached = sessionStore.loadProfile()
            val local = cached?.copy(email = email.trim())
                ?: OperatorProfile(
                    uid = sessionStore.createLocalUid(),
                    fullName = email.substringBefore('@'),
                    email = email.trim(),
                    createdAt = System.currentTimeMillis(),
                )
            sessionStore.saveProfile(local)
            _profile.value = local
            return Outcome.Success(local)
        }

        return try {
            val result = auth!!.signInWithEmailAndPassword(email.trim(), password).await()
            val uid = result.user?.uid ?: return Outcome.Failure("Sign-in returned no user.")

            val profile = fetchProfile(uid).successOrNull ?: OperatorProfile(
                uid = uid,
                fullName = result.user?.displayName.orEmpty(),
                email = email.trim(),
                createdAt = System.currentTimeMillis(),
            )
            sessionStore.saveProfile(profile)
            _profile.value = profile
            Outcome.Success(profile)
        } catch (e: FirebaseAuthInvalidUserException) {
            Outcome.Failure("No operator registered with that email.")
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Outcome.Failure("Incorrect access key.")
        } catch (t: Throwable) {
            Outcome.Failure(t.message ?: "Sign-in failed.", t)
        }
    }

    suspend fun sendPasswordReset(email: String): Outcome<Unit> {
        if (email.isBlank()) return Outcome.Failure("Enter your email first.")
        if (!cloudEnabled) return Outcome.Failure("Password reset needs Firebase to be configured.")
        return try {
            auth!!.sendPasswordResetEmail(email.trim()).await()
            Outcome.Success(Unit)
        } catch (t: Throwable) {
            Outcome.Failure(t.message ?: "Could not send the reset email.", t)
        }
    }

    suspend fun updateProfile(update: OperatorProfile): Outcome<OperatorProfile> {
        sessionStore.saveProfile(update)
        _profile.value = update
        if (cloudEnabled && update.uid.isNotBlank()) {
            runCatching {
                firestore?.collection(USERS)?.document(update.uid)
                    ?.set(update.toMap(), com.google.firebase.firestore.SetOptions.merge())?.await()
            }
        }
        return Outcome.Success(update)
    }

    suspend fun signOut() {
        if (cloudEnabled) runCatching { auth?.signOut() }
        sessionStore.clear()
        _profile.value = null
    }

    private suspend fun fetchProfile(uid: String): Outcome<OperatorProfile> = try {
        val snapshot = firestore?.collection(USERS)?.document(uid)?.get()?.await()
        val profile = snapshot?.toObject(OperatorProfile::class.java)
        if (profile == null) Outcome.Failure("Profile not found.") else Outcome.Success(profile)
    } catch (t: Throwable) {
        Outcome.Failure(t.message ?: "Could not load the profile.", t)
    }

    /** Returns an error message, or null when the input is acceptable. */
    private fun validateCredentials(email: String, password: String): String? = when {
        email.isBlank() -> "Email terminal is required."
        !android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() ->
            "That email address is not valid."
        password.length < 8 -> "Access key must be at least 8 characters."
        else -> null
    }

    private fun OperatorProfile.toMap(): Map<String, Any?> = mapOf(
        "uid" to uid,
        "fullName" to fullName,
        "email" to email,
        "organization" to organization,
        "role" to role,
        "credential" to credential,
        "authLevel" to authLevel,
        "avatarUrl" to avatarUrl,
        "totalScans" to totalScans,
        "anomaliesFound" to anomaliesFound,
        "avgAccuracy" to avgAccuracy,
        "createdAt" to createdAt,
    )

    private companion object {
        const val USERS = "users"
    }
}
