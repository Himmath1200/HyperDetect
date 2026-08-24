package com.mevonics.hyperdetect

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import com.mevonics.hyperdetect.ui.navigation.HyperDetectNavHost
import com.mevonics.hyperdetect.ui.theme.HyperDetectTheme
import com.mevonics.hyperdetect.ui.theme.Spectra

/**
 * Single activity host.
 *
 * Extends [FragmentActivity] rather than ComponentActivity purely because
 * `androidx.biometric.BiometricPrompt` requires one to attach its dialog.
 */
class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { HyperDetectRoot() }
    }
}

@Composable
private fun HyperDetectRoot() {
    HyperDetectTheme {
        // A painted root prevents the system's default white from showing through
        // during transitions between chromeless and chromed destinations.
        Box(
            Modifier
                .fillMaxSize()
                .background(Spectra.Abyss),
        ) {
            HyperDetectNavHost()
        }
    }
}
