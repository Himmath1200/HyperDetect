package com.mevonics.hyperdetect.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mevonics.hyperdetect.HyperDetectApp
import com.mevonics.hyperdetect.core.Config
import com.mevonics.hyperdetect.core.Outcome
import com.mevonics.hyperdetect.data.local.AppSettings
import com.mevonics.hyperdetect.data.model.ModelArchitecture
import com.mevonics.hyperdetect.data.model.OperatorProfile
import com.mevonics.hyperdetect.data.model.ScanRecord
import com.mevonics.hyperdetect.data.repository.ScanStats
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Process-wide UI state: who is signed in, what settings are active, and the
 * scan history every screen reads from.
 *
 * Scoped to the Activity so the four tabs share one instance and switching tabs
 * never refetches.
 */
class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val services = (application as HyperDetectApp).services

    val settings: StateFlow<AppSettings> = services.settingsStore.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val profile: StateFlow<OperatorProfile?> = services.authRepository.profile

    val scans: StateFlow<List<ScanRecord>> = services.scanRepository.scans

    private val _stats = MutableStateFlow(ScanStats())
    val stats: StateFlow<ScanStats> = _stats.asStateFlow()

    private val _authState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    private val _bootState = MutableStateFlow<BootState>(BootState.Loading)
    val bootState: StateFlow<BootState> = _bootState.asStateFlow()

    val configurationWarning: String? get() = Config.configurationWarning

    val hasSeenOnboarding: Boolean get() = services.sessionStore.hasSeenOnboarding

    var biometricEnabled: Boolean
        get() = services.sessionStore.biometricEnabled
        set(value) { services.sessionStore.biometricEnabled = value }

    init {
        viewModelScope.launch {
            val restored = services.authRepository.restoreSession()
            if (restored != null) refreshScans()

            _bootState.value = when {
                !services.sessionStore.hasSeenOnboarding -> BootState.NeedsOnboarding
                restored == null -> BootState.NeedsAuth
                services.sessionStore.biometricEnabled -> BootState.NeedsBiometric
                else -> BootState.Ready
            }
        }
    }

    // ---- Auth --------------------------------------------------------------

    fun signIn(email: String, password: String) {
        _authState.value = AuthUiState.Working
        viewModelScope.launch {
            when (val result = services.authRepository.signIn(email, password)) {
                is Outcome.Success -> {
                    refreshScans()
                    _authState.value = AuthUiState.Authenticated
                }
                is Outcome.Failure -> _authState.value = AuthUiState.Error(result.message)
            }
        }
    }

    fun register(fullName: String, email: String, password: String, organization: String) {
        _authState.value = AuthUiState.Working
        viewModelScope.launch {
            when (val result = services.authRepository.register(fullName, email, password, organization)) {
                is Outcome.Success -> {
                    refreshScans()
                    _authState.value = AuthUiState.Authenticated
                }
                is Outcome.Failure -> _authState.value = AuthUiState.Error(result.message)
            }
        }
    }

    fun sendPasswordReset(email: String) {
        viewModelScope.launch {
            _authState.value = when (val result = services.authRepository.sendPasswordReset(email)) {
                is Outcome.Success -> AuthUiState.Message("Reset link sent to $email.")
                is Outcome.Failure -> AuthUiState.Error(result.message)
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            services.authRepository.signOut()
            _authState.value = AuthUiState.Idle
            _bootState.value = BootState.NeedsAuth
        }
    }

    fun clearAuthMessage() {
        if (_authState.value !is AuthUiState.Working) _authState.value = AuthUiState.Idle
    }

    fun completeOnboarding() {
        services.sessionStore.hasSeenOnboarding = true
    }

    fun markBiometricPassed() {
        _bootState.value = BootState.Ready
    }

    // ---- Scans -------------------------------------------------------------

    fun refreshScans() {
        viewModelScope.launch {
            services.scanRepository.refresh(services.authRepository.currentUid)
            _stats.value = services.scanRepository.stats()
        }
    }

    fun scanById(id: String): ScanRecord? = services.scanRepository.findById(id)

    fun deleteScan(id: String) {
        viewModelScope.launch {
            services.scanRepository.delete(id, services.authRepository.currentUid)
            _stats.value = services.scanRepository.stats()
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            services.scanRepository.clearAll()
            _stats.value = services.scanRepository.stats()
        }
    }

    suspend fun cacheSizeBytes(): Long = services.scanRepository.cacheSizeBytes()

    // ---- Settings ----------------------------------------------------------

    fun setArchitecture(architecture: ModelArchitecture) =
        viewModelScope.launch { services.settingsStore.setArchitecture(architecture) }

    fun setSensitivity(percent: Int) = viewModelScope.launch {
        // The slider reads as "sensitivity"; internally that is an inverted
        // confidence threshold — higher sensitivity means we accept weaker evidence.
        services.settingsStore.setConfidenceThreshold(1f - percent / 100f)
    }

    fun setAutoPreprocessing(enabled: Boolean) =
        viewModelScope.launch { services.settingsStore.setAutoPreprocessing(enabled) }

    fun setCloudSync(enabled: Boolean) =
        viewModelScope.launch { services.settingsStore.setCloudSync(enabled) }

    fun setEdgeInference(enabled: Boolean) =
        viewModelScope.launch { services.settingsStore.setEdgeInference(enabled) }

    fun setHighPrecision(enabled: Boolean) =
        viewModelScope.launch { services.settingsStore.setHighPrecision(enabled) }

    fun setLowPower(enabled: Boolean) =
        viewModelScope.launch { services.settingsStore.setLowPower(enabled) }

    fun setGeoTagging(enabled: Boolean) =
        viewModelScope.launch { services.settingsStore.setGeoTagging(enabled) }

    fun setAiReports(enabled: Boolean) =
        viewModelScope.launch { services.settingsStore.setAiReports(enabled) }

    fun updateProfile(profile: OperatorProfile) =
        viewModelScope.launch { services.authRepository.updateProfile(profile) }
}

sealed interface AuthUiState {
    data object Idle : AuthUiState
    data object Working : AuthUiState
    data object Authenticated : AuthUiState
    data class Message(val text: String) : AuthUiState
    data class Error(val message: String) : AuthUiState
}

/** Where the app should land after cold start. */
sealed interface BootState {
    data object Loading : BootState
    data object NeedsOnboarding : BootState
    data object NeedsAuth : BootState
    data object NeedsBiometric : BootState
    data object Ready : BootState
}
