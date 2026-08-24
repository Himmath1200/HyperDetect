package com.mevonics.hyperdetect.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Every navigable destination, as constants rather than scattered string
 * literals — a typo in a route is otherwise a runtime crash.
 */
object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val GATEWAY = "gateway"          // biometric unlock

    const val HOME = "home"
    const val UPLOAD = "upload"
    const val HISTORY = "history"
    const val PROFILE = "profile"

    const val PROCESSING = "processing"
    const val ANALYSIS = "analysis"
    const val ANOMALY = "anomaly"
    const val SPECTRAL = "spectral"

    const val NOTIFICATIONS = "notifications"
    const val SETTINGS = "settings"
    const val MODEL_SELECT = "model_select"
    const val MODEL_PARAMS = "model_params"
    const val TELEMETRY = "telemetry"
    const val PERFORMANCE = "performance"

    const val KNOWLEDGE = "knowledge"
    const val SDK_REFERENCE = "sdk_reference"
    const val PHYSICS = "physics"
    const val ANOMALY_GUIDE = "anomaly_guide"

    // -- Parameterised route builders ---------------------------------------
    const val ARG_SCAN_ID = "scanId"
    const val ARG_IMAGE_URI = "imageUri"

    const val PROCESSING_ROUTE = "$PROCESSING/{$ARG_IMAGE_URI}"
    const val ANALYSIS_ROUTE = "$ANALYSIS/{$ARG_SCAN_ID}"
    const val ANOMALY_ROUTE = "$ANOMALY/{$ARG_SCAN_ID}"
    const val SPECTRAL_ROUTE = "$SPECTRAL/{$ARG_SCAN_ID}"

    fun processing(encodedUri: String) = "$PROCESSING/$encodedUri"
    fun analysis(scanId: String) = "$ANALYSIS/$scanId"
    fun anomaly(scanId: String) = "$ANOMALY/$scanId"
    fun spectral(scanId: String) = "$SPECTRAL/$scanId"
}

/** The four bottom-bar tabs. */
enum class BottomTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    HOME(Routes.HOME, "HOME", Icons.Outlined.DesktopWindows),
    UPLOAD(Routes.UPLOAD, "UPLOAD", Icons.Outlined.CloudUpload),
    HISTORY(Routes.HISTORY, "HISTORY", Icons.Outlined.BarChart),
    PROFILE(Routes.PROFILE, "PROFILE", Icons.Outlined.AccountCircle);

    companion object {
        /**
         * Which tab should look selected for an arbitrary route. Detail screens
         * keep their parent tab lit rather than clearing the bar.
         */
        fun forRoute(route: String?): BottomTab? = when {
            route == null -> null
            route.startsWith(Routes.HOME) -> HOME
            route.startsWith(Routes.UPLOAD) || route.startsWith(Routes.PROCESSING) -> UPLOAD
            route.startsWith(Routes.HISTORY) ||
                route.startsWith(Routes.ANALYSIS) ||
                route.startsWith(Routes.ANOMALY) ||
                route.startsWith(Routes.SPECTRAL) ||
                route.startsWith(Routes.NOTIFICATIONS) ||
                route.startsWith(Routes.TELEMETRY) ||
                route.startsWith(Routes.PERFORMANCE) ||
                route.startsWith(Routes.MODEL_SELECT) ||
                route.startsWith(Routes.KNOWLEDGE) ||
                route.startsWith(Routes.PHYSICS) ||
                route.startsWith(Routes.ANOMALY_GUIDE) ||
                route.startsWith(Routes.SDK_REFERENCE) -> HISTORY
            route.startsWith(Routes.PROFILE) ||
                route.startsWith(Routes.SETTINGS) ||
                route.startsWith(Routes.MODEL_PARAMS) -> PROFILE
            else -> null
        }
    }
}

/** Routes that render full-bleed with no app chrome. */
val CHROMELESS_ROUTES = setOf(
    Routes.SPLASH,
    Routes.ONBOARDING,
    Routes.LOGIN,
    Routes.REGISTER,
    Routes.GATEWAY,
)
