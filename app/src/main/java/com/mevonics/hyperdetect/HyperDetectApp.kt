package com.mevonics.hyperdetect

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import com.mevonics.hyperdetect.core.Config
import com.mevonics.hyperdetect.core.ServiceLocator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class HyperDetectApp : Application() {

    lateinit var services: ServiceLocator
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        services = ServiceLocator(this)

        initializeFirebase()

        // Warm the interpreter off the main thread so the first scan does not pay
        // the ~300ms model load.
        appScope.launch { services.detector.initialize() }
    }

    /**
     * Brings Firebase up and decides whether it is genuinely usable.
     *
     * The SDK will happily initialise from the placeholder `google-services.json`
     * — it is valid JSON — and then fail on every call. So rather than trusting
     * `.env`, we read back the options the SDK actually loaded and only mark
     * Firebase ready when they name a real project.
     */
    private fun initializeFirebase() {
        val app = runCatching { FirebaseApp.initializeApp(this) }.getOrNull()

        if (app == null) {
            Log.w(TAG, "No FirebaseApp — running local-only. See README §3.")
            Config.firebaseRuntimeReady = false
            return
        }

        val options = app.options
        Config.firebaseRuntimeReady = Config.looksLikeRealFirebaseOptions(
            projectId = options.projectId,
            apiKey = options.apiKey,
            appId = options.applicationId,
        )

        if (!Config.firebaseRuntimeReady) {
            Log.w(
                TAG,
                "google-services.json looks like the placeholder (projectId=${options.projectId}). " +
                    "Running local-only; see README §3.",
            )
            return
        }

        runCatching {
            FirebaseFirestore.getInstance().firestoreSettings = firestoreSettings {
                // Offline-first: the field device is frequently out of coverage.
                setLocalCacheSettings(persistentCacheSettings { })
            }
        }.onFailure {
            Log.e(TAG, "Firestore settings failed: ${it.message}")
        }
    }

    override fun onTerminate() {
        services.shutdown()
        super.onTerminate()
    }

    private companion object {
        const val TAG = "HyperDetectApp"
    }
}
