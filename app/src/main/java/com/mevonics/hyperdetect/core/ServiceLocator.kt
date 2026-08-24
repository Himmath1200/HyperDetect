package com.mevonics.hyperdetect.core

import android.content.Context
import com.mevonics.hyperdetect.data.ai.AnomalyDetector
import com.mevonics.hyperdetect.data.local.LocalScanStore
import com.mevonics.hyperdetect.data.local.SessionStore
import com.mevonics.hyperdetect.data.local.SettingsStore
import com.mevonics.hyperdetect.data.remote.GeminiClient
import com.mevonics.hyperdetect.data.repository.AuthRepository
import com.mevonics.hyperdetect.data.repository.ScanRepository
import com.mevonics.hyperdetect.domain.ScanEngine

/**
 * Hand-rolled dependency container.
 *
 * A DI framework would earn its keep in a multi-module app; here it would only
 * add an annotation processor and build time. Everything is a lazily-created
 * process singleton, constructed once from the Application.
 */
class ServiceLocator(context: Context) {

    private val appContext = context.applicationContext

    val sessionStore: SessionStore by lazy { SessionStore(appContext) }
    val settingsStore: SettingsStore by lazy { SettingsStore(appContext) }

    private val localScanStore: LocalScanStore by lazy { LocalScanStore(appContext) }

    val detector: AnomalyDetector by lazy { AnomalyDetector(appContext) }
    val locationProvider: LocationProvider by lazy { LocationProvider(appContext) }
    val geminiClient: GeminiClient by lazy { GeminiClient() }

    val authRepository: AuthRepository by lazy { AuthRepository(sessionStore) }
    val scanRepository: ScanRepository by lazy { ScanRepository(localScanStore) }

    val scanEngine: ScanEngine by lazy { ScanEngine(appContext, detector, locationProvider) }

    fun shutdown() {
        detector.close()
    }
}
