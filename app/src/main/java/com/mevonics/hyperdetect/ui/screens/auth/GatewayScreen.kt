package com.mevonics.hyperdetect.ui.screens.auth

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.mevonics.hyperdetect.ui.AppViewModel
import com.mevonics.hyperdetect.ui.components.GridBackdrop
import com.mevonics.hyperdetect.ui.components.NoticeBanner
import com.mevonics.hyperdetect.ui.components.PrimaryButton
import com.mevonics.hyperdetect.ui.components.SectionLabel
import com.mevonics.hyperdetect.ui.components.SpectraCard
import com.mevonics.hyperdetect.ui.theme.MonoReadout
import com.mevonics.hyperdetect.ui.theme.Spectra

/**
 * Biometric re-entry for an operator who is already signed in.
 *
 * The prompt fires automatically on entry — making the operator tap first is
 * pure friction when this is the only thing between them and the app.
 */
@Composable
fun GatewayScreen(
    viewModel: AppViewModel,
    onUnlocked: () -> Unit,
    onUseAccessKey: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    var error by remember { mutableStateOf<String?>(null) }
    var promptShown by remember { mutableStateOf(false) }

    fun launchPrompt() {
        val host = activity ?: run {
            error = "Biometric prompt could not attach to this screen."
            return
        }
        error = null
        BiometricGate.prompt(
            activity = host,
            onSuccess = { viewModel.markBiometricPassed(); onUnlocked() },
            onError = { error = it },
            onCancel = { error = "Authorization cancelled." },
        )
    }

    LaunchedEffect(Unit) {
        if (!promptShown) {
            promptShown = true
            launchPrompt()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Spectra.GatewayWash),
    ) {
        GridBackdrop()

        Column(
            Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            PulsingFingerprint(onClick = ::launchPrompt)

            Spacer(Modifier.height(26.dp))

            Text(
                text = "INITIALIZE BIOMETRIC LINK",
                style = MaterialTheme.typography.labelMedium,
                color = Spectra.TextSecondary,
            )

            Spacer(Modifier.height(46.dp))

            if (error != null) {
                NoticeBanner(error!!, icon = Icons.Default.WarningAmber)
                Spacer(Modifier.height(22.dp))
            }

            PrimaryButton(
                text = "Authorize Access",
                icon = Icons.Default.Login,
                onClick = ::launchPrompt,
            )

            Spacer(Modifier.height(20.dp))

            Text(
                text = "USE ACCESS KEY INSTEAD",
                style = MaterialTheme.typography.labelMedium,
                color = Spectra.TextTertiary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onUseAccessKey)
                    .padding(12.dp),
            )

            Spacer(Modifier.height(44.dp))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GatewayFact(
                    modifier = Modifier.weight(1f),
                    label = "SERVER_UPLINK",
                    value = if (viewModel.configurationWarning == null) "CLOUD_NODE_ACTIVE" else "LOCAL_ONLY",
                    icon = Icons.Default.Storage,
                )
                GatewayFact(
                    modifier = Modifier.weight(1f),
                    label = "ENCRYPTION",
                    value = "AES_256_GCM",
                    icon = Icons.Default.Shield,
                )
            }
        }

        Text(
            text = "SECURITY LEVEL 4 AUTHORIZATION REQUIRED",
            style = MaterialTheme.typography.labelSmall,
            color = Spectra.TextTertiary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 34.dp, start = 40.dp, end = 40.dp),
        )
    }
}

@Composable
private fun PulsingFingerprint(onClick: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "gateway")
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1700), RepeatMode.Reverse),
        label = "gatewayPulse",
    )

    Box(contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(210.dp)
                .scale(pulse)
                .clip(RoundedCornerShape(50))
                .background(Spectra.CyanGlow.copy(alpha = 0.10f)),
        )
        Box(
            Modifier
                .size(178.dp)
                .clip(RoundedCornerShape(50))
                .border(1.dp, Spectra.Cyan.copy(alpha = 0.5f), RoundedCornerShape(50))
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Default.Fingerprint,
                contentDescription = "Authenticate with biometrics",
                tint = Spectra.Cyan,
                modifier = Modifier.size(78.dp),
            )
        }
    }
}

@Composable
private fun GatewayFact(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
) {
    SpectraCard(modifier = modifier, background = Spectra.Surface.copy(alpha = 0.6f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Spectra.TextTertiary, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(8.dp))
            SectionLabel(label)
        }
        Spacer(Modifier.height(12.dp))
        Text(value, style = MonoReadout, color = Spectra.Cyan)
    }
}
